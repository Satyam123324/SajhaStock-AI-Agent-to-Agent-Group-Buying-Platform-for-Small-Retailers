package com.sajhastock.service;

import com.sajhastock.dto.PoolDtos.*;
import com.sajhastock.entity.Order;
import com.sajhastock.entity.Pool;
import com.sajhastock.entity.Shop;
import com.sajhastock.enums.NotificationType;
import com.sajhastock.enums.OrderStatus;
import com.sajhastock.enums.PoolStatus;
import com.sajhastock.repository.OrderRepository;
import com.sajhastock.repository.PoolRepository;
import com.sajhastock.util.ApiException;
import com.sajhastock.util.GeoUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Real-time order pooling: matches each incoming order to a nearby open pool for the same product
 * (or opens a new one), keeps the pool's geographic centroid and aggregate volume up to date, and
 * automatically kicks off agent-to-agent negotiation once the discount threshold is reached.
 */
@Service
public class PoolingService {

    private final PoolRepository poolRepository;
    private final OrderRepository orderRepository;
    private final NegotiationService negotiationService;
    private final NotificationService notificationService;

    @Value("${sajhastock.pooling.default-discount-threshold}")
    private double defaultThreshold;

    @Value("${sajhastock.pooling.max-pool-radius-km}")
    private double maxRadiusKm;

    @Value("${sajhastock.pooling.pool-window-minutes}")
    private long windowMinutes;

    public PoolingService(PoolRepository poolRepository, OrderRepository orderRepository,
                          @Lazy NegotiationService negotiationService,
                          NotificationService notificationService) {
        this.poolRepository = poolRepository;
        this.orderRepository = orderRepository;
        this.negotiationService = negotiationService;
        this.notificationService = notificationService;
    }

    /**
     * Finds the best open pool for this order's product within radius of the shop, or creates a new
     * one, then adds the order. If the pool crosses its threshold, negotiation starts automatically.
     */
    @Transactional
    public void matchOrderIntoPool(Order order) {
        Shop shop = order.getShop();
        Long productId = order.getProduct().getId();

        Pool pool = poolRepository.findByProductIdAndStatus(productId, PoolStatus.OPEN).stream()
                .filter(p -> withinRadius(p, shop))
                .min((a, b) -> Double.compare(distance(a, shop), distance(b, shop)))
                .orElse(null);

        boolean newlyCreated = false;
        if (pool == null) {
            pool = new Pool(order.getProduct(), defaultThreshold,
                    Instant.now().plus(windowMinutes, ChronoUnit.MINUTES));
            pool.setCentroidLatitude(shop.getLatitude());
            pool.setCentroidLongitude(shop.getLongitude());
            pool = poolRepository.save(pool);
            newlyCreated = true;
        }

        order.setPool(pool);
        order.setStatus(OrderStatus.POOLED);
        orderRepository.save(order);

        recalcPool(pool);

        notificationService.notify(shop.getOwner(), NotificationType.POOL_UPDATE,
                (newlyCreated ? "Started a new pool for " : "Joined a pool for ")
                        + order.getProduct().getName() + ". "
                        + String.format("%.0f/%.0f units toward a bulk discount.",
                        pool.getTotalQuantity(), pool.getDiscountThreshold()),
                "/pools/" + pool.getId());

        if (pool.getTotalQuantity() >= pool.getDiscountThreshold()
                && pool.getStatus() == PoolStatus.OPEN) {
            pool.setStatus(PoolStatus.THRESHOLD_MET);
            poolRepository.save(pool);
            // Auto-negotiate the moment the threshold is met.
            negotiationService.runForPool(pool.getId());
        }
    }

    /** Removes an order from its pool (opt-out) and recalculates aggregates. */
    @Transactional
    public void removeOrderFromPool(Order order) {
        Pool pool = order.getPool();
        if (pool == null) return;
        if (pool.getStatus().ordinal() >= PoolStatus.CONFIRMED.ordinal()) {
            throw ApiException.badRequest("Cannot leave a pool after its deal is confirmed");
        }
        order.setPool(null);
        order.setStatus(OrderStatus.PENDING_POOL);
        orderRepository.save(order);
        recalcPool(pool);
    }

    /** Recompute a pool's total quantity and geographic centroid from its active orders. */
    private void recalcPool(Pool pool) {
        List<Order> active = orderRepository.findByPoolId(pool.getId()).stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED && o.getPool() != null)
                .toList();
        double total = active.stream().mapToDouble(Order::getQuantity).sum();
        double latSum = active.stream().mapToDouble(o -> o.getShop().getLatitude()).sum();
        double lngSum = active.stream().mapToDouble(o -> o.getShop().getLongitude()).sum();
        pool.setTotalQuantity(total);
        if (!active.isEmpty()) {
            pool.setCentroidLatitude(latSum / active.size());
            pool.setCentroidLongitude(lngSum / active.size());
        }
        if (active.isEmpty() && pool.getStatus() == PoolStatus.OPEN) {
            pool.setStatus(PoolStatus.CANCELLED);
        }
        poolRepository.save(pool);
    }

    private boolean withinRadius(Pool pool, Shop shop) {
        // Shops or pools without coordinates (0,0) always match — keeps demos frictionless.
        if ((shop.getLatitude() == 0 && shop.getLongitude() == 0)
                || (pool.getCentroidLatitude() == 0 && pool.getCentroidLongitude() == 0)) {
            return true;
        }
        return distance(pool, shop) <= maxRadiusKm;
    }

    private double distance(Pool pool, Shop shop) {
        return GeoUtil.distanceKm(pool.getCentroidLatitude(), pool.getCentroidLongitude(),
                shop.getLatitude(), shop.getLongitude());
    }

    /**
     * Every minute, force-negotiate pools whose collection window has closed — even below
     * threshold — so orders don't wait forever. Pools with a single tiny order simply expire.
     */
    @Scheduled(fixedDelay = 60_000)
    @Transactional
    public void closeExpiredPools() {
        List<Pool> expired = poolRepository.findByStatusAndClosesAtBefore(PoolStatus.OPEN, Instant.now());
        for (Pool pool : expired) {
            if (pool.getTotalQuantity() > 0) {
                pool.setStatus(PoolStatus.THRESHOLD_MET);
                poolRepository.save(pool);
                try {
                    negotiationService.runForPool(pool.getId());
                } catch (Exception ignored) {
                    // leave pool for retry next cycle
                }
            } else {
                pool.setStatus(PoolStatus.EXPIRED);
                poolRepository.save(pool);
            }
        }
    }

    // ---- Read / DTO ----

    @Transactional(readOnly = true)
    public List<PoolDto> listAll() {
        return poolRepository.findAllByOrderByCreatedAtDesc().stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public PoolDto get(Long id) {
        return toDto(poolRepository.findById(id).orElseThrow(() -> ApiException.notFound("Pool")));
    }

    /** Manually trigger negotiation for a pool that has met its threshold (admin/demo control). */
    @Transactional
    public NegotiationResultDto forceNegotiate(Long poolId) {
        return negotiationService.runForPool(poolId);
    }

    public PoolDto toDto(Pool pool) {
        List<Order> orders = orderRepository.findByPoolId(pool.getId()).stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .toList();
        List<PoolMemberDto> members = orders.stream()
                .map(o -> new PoolMemberDto(o.getShop().getId(), o.getShop().getName(),
                        o.getQuantity(), o.getShop().getTrustScore(), o.getShop().getTrustTier().name()))
                .toList();
        double progress = pool.getDiscountThreshold() > 0
                ? Math.min(100.0, pool.getTotalQuantity() / pool.getDiscountThreshold() * 100.0) : 0;
        return new PoolDto(
                pool.getId(), pool.getProduct().getName(), pool.getProduct().getBaseUnit(),
                pool.getStatus().name(), pool.getTotalQuantity(), pool.getDiscountThreshold(),
                round2(progress), members.size(), pool.getCentroidLatitude(), pool.getCentroidLongitude(),
                pool.getClosesAt(),
                pool.getAwardedWholesaler() != null ? pool.getAwardedWholesaler().getName() : null,
                pool.getBaseUnitPrice(), pool.getAgreedUnitPrice(), pool.getDiscountPct(),
                pool.getTotalSavings(), pool.getCreatedAt(), members);
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
