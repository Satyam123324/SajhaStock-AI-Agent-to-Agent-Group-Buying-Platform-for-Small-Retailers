package com.sajhastock.service;

import com.sajhastock.dto.CommonDtos.*;
import com.sajhastock.dto.OrderDtos.OrderDto;
import com.sajhastock.entity.*;
import com.sajhastock.enums.OrderStatus;
import com.sajhastock.enums.PoolStatus;
import com.sajhastock.repository.*;
import com.sajhastock.util.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Read-only analytics for the admin dashboard and per-shop dashboards.
 */
@Service
public class AnalyticsService {

    private final ShopRepository shopRepository;
    private final WholesalerRepository wholesalerRepository;
    private final OrderRepository orderRepository;
    private final PoolRepository poolRepository;
    private final TrustScoreService trustScoreService;
    private final OrderService orderService;

    public AnalyticsService(ShopRepository shopRepository, WholesalerRepository wholesalerRepository,
                            OrderRepository orderRepository, PoolRepository poolRepository,
                            TrustScoreService trustScoreService, OrderService orderService) {
        this.shopRepository = shopRepository;
        this.wholesalerRepository = wholesalerRepository;
        this.orderRepository = orderRepository;
        this.poolRepository = poolRepository;
        this.trustScoreService = trustScoreService;
        this.orderService = orderService;
    }

    @Transactional(readOnly = true)
    public PlatformAnalyticsDto platformAnalytics() {
        List<Pool> pools = poolRepository.findAll();
        List<Shop> shops = shopRepository.findAll();

        long confirmedPools = pools.stream()
                .filter(p -> p.getStatus().ordinal() >= PoolStatus.CONFIRMED.ordinal()
                        && p.getStatus() != PoolStatus.EXPIRED && p.getStatus() != PoolStatus.CANCELLED)
                .count();
        double poolFormationRate = pools.isEmpty() ? 0 : (double) confirmedPools / pools.size();

        List<Pool> withDeal = pools.stream()
                .filter(p -> p.getDiscountPct() != null).toList();
        double avgDiscount = withDeal.isEmpty() ? 0 :
                withDeal.stream().mapToDouble(Pool::getDiscountPct).average().orElse(0);

        double totalSavings = pools.stream()
                .filter(p -> p.getTotalSavings() != null)
                .mapToDouble(Pool::getTotalSavings).sum();

        long totalWholesalers = wholesalerRepository.count();
        long participatingWholesalers = pools.stream()
                .filter(p -> p.getAwardedWholesaler() != null)
                .map(p -> p.getAwardedWholesaler().getId())
                .distinct().count();
        double participationRate = totalWholesalers == 0 ? 0 :
                (double) participatingWholesalers / totalWholesalers;

        Map<String, Long> trustDistribution = shops.stream()
                .collect(Collectors.groupingBy(s -> s.getTrustTier().name(), Collectors.counting()));

        Map<String, Double> savingsByProduct = pools.stream()
                .filter(p -> p.getTotalSavings() != null && p.getTotalSavings() > 0)
                .collect(Collectors.groupingBy(p -> p.getProduct().getName(),
                        Collectors.summingDouble(Pool::getTotalSavings)));

        List<RegionalDemandDto> regional = orderRepository.findAll().stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .collect(Collectors.groupingBy(o ->
                        o.getShop().getCity() != null ? o.getShop().getCity() : "Unknown"))
                .entrySet().stream()
                .map(e -> new RegionalDemandDto(e.getKey(), e.getValue().size(),
                        round2(e.getValue().stream().mapToDouble(Order::getQuantity).sum())))
                .sorted(Comparator.comparingLong(RegionalDemandDto::orderCount).reversed())
                .toList();

        return new PlatformAnalyticsDto(
                shopRepository.count(), totalWholesalers, orderRepository.count(), pools.size(),
                round2(poolFormationRate), round2(avgDiscount), round2(totalSavings),
                round2(participationRate), trustDistribution, savingsByProduct, regional);
    }

    @Transactional(readOnly = true)
    public ShopDashboardDto shopDashboard(Long userId) {
        Shop shop = shopRepository.findByOwnerId(userId)
                .orElseThrow(() -> ApiException.forbidden("Only shop owners have a shop dashboard"));
        List<Order> orders = orderRepository.findByShopIdOrderByCreatedAtDesc(shop.getId());

        long activeOrders = orders.stream()
                .filter(o -> o.getStatus() != OrderStatus.FULFILLED && o.getStatus() != OrderStatus.CANCELLED)
                .count();
        long poolsJoined = orders.stream()
                .filter(o -> o.getPool() != null)
                .map(o -> o.getPool().getId()).distinct().count();
        double totalSavings = orders.stream()
                .filter(o -> o.getConfirmedUnitPrice() != null && o.getStatus() != OrderStatus.CANCELLED)
                .mapToDouble(o -> Math.max(0,
                        o.getProduct().getIndicativeRetailPrice() - o.getConfirmedUnitPrice()) * o.getQuantity())
                .sum();

        List<OrderDto> recent = orders.stream().limit(6).map(orderService::toDto).toList();

        return new ShopDashboardDto(shop.getId(), shop.getName(), activeOrders, poolsJoined,
                round2(totalSavings), shop.getTrustScore(), shop.getTrustTier().name(),
                shop.getTrustTier().getLabel(), trustScoreService.commitmentLimit(shop), recent);
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
