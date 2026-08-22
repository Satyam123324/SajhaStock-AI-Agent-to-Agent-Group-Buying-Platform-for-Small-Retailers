package com.sajhastock.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

import java.time.Instant;

public class OrderDtos {

    /** Structured order creation (text intake / manual entry). */
    public record CreateOrderRequest(
            @NotBlank String productName,
            @Positive double quantity,
            String unit,
            Integer neededByDays,
            String notes
    ) {}

    /**
     * Voice/vernacular intake: a free-form transcript such as
     * "50 kilo cheeni aur 20 litre tel" that the NLP parser turns into structured lines.
     */
    public record VoiceOrderRequest(
            @NotBlank String transcript,
            Integer neededByDays
    ) {}

    /** One structured line parsed from a voice transcript, previewed before confirmation. */
    public record ParsedLine(
            String productName,
            String matchedProduct,
            double quantity,
            String unit,
            boolean recognized
    ) {}

    public record VoiceParseResponse(
            String transcript,
            java.util.List<ParsedLine> lines
    ) {}

    public record OrderDto(
            Long id,
            Long shopId,
            String shopName,
            String productName,
            String category,
            String unit,
            double quantity,
            String status,
            String source,
            String rawInput,
            Long poolId,
            Double confirmedUnitPrice,
            Double lineTotal,
            Instant neededBy,
            Instant createdAt
    ) {}

    public record CreateTemplateRequest(
            @NotBlank String label,
            @NotBlank String productName,
            @Positive double quantity,
            Integer cadenceDays
    ) {}

    public record TemplateDto(
            Long id,
            String label,
            String productName,
            String unit,
            double quantity,
            int cadenceDays
    ) {}
}
