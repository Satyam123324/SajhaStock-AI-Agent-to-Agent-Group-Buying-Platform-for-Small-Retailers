package com.sajhastock.dto;

import java.time.Instant;
import java.util.List;

public class TrustDtos {

    public record TrustEventDto(
            double delta,
            double newScore,
            String reason,
            Instant createdAt
    ) {}

    public record TrustDto(
            Long shopId,
            String shopName,
            double trustScore,
            String trustTier,
            String tierLabel,
            double commitmentMultiplier,
            double commitmentLimit,
            int fulfilledOrders,
            int defaultedOrders,
            int disputes,
            List<TrustEventDto> history
    ) {}
}
