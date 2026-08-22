package com.sajhastock.dto;

import java.time.Instant;
import java.util.List;

public class PoolDtos {

    public record PoolMemberDto(
            Long shopId,
            String shopName,
            double quantity,
            double trustScore,
            String trustTier
    ) {}

    public record PoolDto(
            Long id,
            String productName,
            String unit,
            String status,
            double totalQuantity,
            double discountThreshold,
            double progressPct,
            int memberCount,
            double centroidLatitude,
            double centroidLongitude,
            Instant closesAt,
            String awardedWholesalerName,
            Double baseUnitPrice,
            Double agreedUnitPrice,
            Double discountPct,
            Double totalSavings,
            Instant createdAt,
            List<PoolMemberDto> members
    ) {}

    public record NegotiationMessageDto(
            int roundNo,
            String actor,
            double proposedUnitPrice,
            double proposedDiscountPct,
            String rationale
    ) {}

    public record NegotiationDto(
            Long id,
            Long poolId,
            String wholesalerName,
            String status,
            double baseUnitPrice,
            Double finalUnitPrice,
            Double finalDiscountPct,
            int rounds,
            List<NegotiationMessageDto> messages
    ) {}

    /** Result of running the negotiation engine for a pool: the winning deal + all bids. */
    public record NegotiationResultDto(
            Long poolId,
            String status,
            String awardedWholesalerName,
            Double agreedUnitPrice,
            Double discountPct,
            Double totalSavings,
            List<NegotiationDto> negotiations
    ) {}
}
