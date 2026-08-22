package com.sajhastock.dto;

import java.time.Instant;
import java.util.List;

public class PaymentDtos {

    public record PaymentDto(
            Long id,
            Long shopId,
            String shopName,
            double amount,
            String status,
            String razorpayOrderId,
            String razorpayPaymentId,
            String upiCollectRef,
            boolean mock,
            Instant paidAt,
            Instant createdAt
    ) {}

    public record InvoiceLineDto(
            Long id,
            Long shopId,
            String shopName,
            double quantity,
            double unitPrice,
            double amount,
            double savings,
            PaymentDto payment
    ) {}

    public record InvoiceDto(
            Long id,
            Long poolId,
            String productName,
            String unit,
            String wholesalerName,
            double totalAmount,
            double totalSavings,
            String status,
            Instant createdAt,
            List<InvoiceLineDto> lines
    ) {}

    /** Payload the frontend uses to open the Razorpay checkout (or simulate it in mock mode). */
    public record CheckoutSessionDto(
            Long paymentId,
            String razorpayOrderId,
            double amount,
            long amountPaise,
            String currency,
            String keyId,
            boolean mock,
            String shopName,
            String productName
    ) {}

    /** Client callback after Razorpay checkout completes, verified server-side. */
    public record VerifyPaymentRequest(
            String razorpayOrderId,
            String razorpayPaymentId,
            String razorpaySignature
    ) {}
}
