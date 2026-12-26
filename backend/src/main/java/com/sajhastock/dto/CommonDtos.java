package com.sajhastock.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public class CommonDtos {

    public record MessageResponse(String message) {}

    public record ProductDto(
            Long id,
            String name,
            String category,
            String unit,
            double indicativeRetailPrice
    ) {}

    public record WholesalerDto(
            Long id,
            String name,
            String city,
            double rating,
            double serviceRadiusKm,
            double aggressiveness,
            List<WholesalerProductDto> catalog
    ) {}

    public record WholesalerProductDto(
            Long id,
            String productName,
            String unit,
            double basePricePerUnit,
            double maxDiscountPct
    ) {}

    public record NotificationDto(
            Long id,
            String type,
            String message,
            String channel,
            boolean read,
            String link,
            Instant createdAt
    ) {}

    public record DeliveryDto(
            Long id,
            Long poolId,
            String productName,
            String status,
            String partnerName,
            Instant scheduledAt,
            Instant deliveredAt,
            String proofRef,
            String notes
    ) {}

    public record PlatformAnalyticsDto(
            long totalShops,
            long totalWholesalers,
            long totalOrders,
            long totalPools,
            double poolFormationRate,      // fraction of pools that reached a confirmed deal
            double avgDiscountPct,
            double totalSavings,
            double wholesalerParticipationRate,
            Map<String, Long> trustDistribution,
            Map<String, Double> savingsByProduct,
            List<RegionalDemandDto> regionalDemand
    ) {}

    public record RegionalDemandDto(String city, long orderCount, double totalQuantity) {}

    public record ShopDashboardDto(
            Long shopId,
            String shopName,
            long activeOrders,
            long poolsJoined,
            double totalSavings,
            double trustScore,
            String trustTier,
            String tierLabel,
            double commitmentLimit,
            List<OrderDtos.OrderDto> recentOrders
    ) {}
}
