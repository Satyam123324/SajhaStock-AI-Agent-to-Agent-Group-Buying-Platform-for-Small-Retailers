package com.sajhastock.service;

import com.sajhastock.dto.PaymentDtos.*;
import com.sajhastock.entity.*;
import com.sajhastock.enums.InvoiceStatus;
import com.sajhastock.enums.NotificationType;
import com.sajhastock.enums.OrderStatus;
import com.sajhastock.enums.PaymentStatus;
import com.sajhastock.repository.*;
import com.sajhastock.util.ApiException;
import com.razorpay.RazorpayClient;
import com.razorpay.Utils;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Split-payment orchestration via Razorpay UPI collect.
 *
 * <p>Each shop pays its own line of a pooled invoice. When live Razorpay credentials are present
 * the service creates a real Razorpay Order and verifies the checkout signature server-side. When
 * credentials are absent it runs in <strong>MOCK mode</strong>: deterministic identifiers are
 * generated so the entire flow is demonstrable end-to-end without touching a live gateway. This is
 * the module most relevant to a payments internship, so both paths are implemented explicitly.
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentRepository paymentRepository;
    private final InvoiceLineRepository invoiceLineRepository;
    private final InvoiceRepository invoiceRepository;
    private final OrderRepository orderRepository;
    private final PoolRepository poolRepository;
    private final ShopRepository shopRepository;
    private final TrustScoreService trustScoreService;
    private final NotificationService notificationService;

    @Value("${sajhastock.razorpay.key-id}")
    private String keyId;
    @Value("${sajhastock.razorpay.key-secret}")
    private String keySecret;
    @Value("${sajhastock.razorpay.webhook-secret}")
    private String webhookSecret;
    @Value("${sajhastock.razorpay.currency}")
    private String currency;

    public PaymentService(PaymentRepository paymentRepository, InvoiceLineRepository invoiceLineRepository,
                          InvoiceRepository invoiceRepository, OrderRepository orderRepository,
                          PoolRepository poolRepository, ShopRepository shopRepository,
                          TrustScoreService trustScoreService, NotificationService notificationService) {
        this.paymentRepository = paymentRepository;
        this.invoiceLineRepository = invoiceLineRepository;
        this.invoiceRepository = invoiceRepository;
        this.orderRepository = orderRepository;
        this.poolRepository = poolRepository;
        this.shopRepository = shopRepository;
        this.trustScoreService = trustScoreService;
        this.notificationService = notificationService;
    }

    private boolean isMock() {
        return keyId == null || keyId.isBlank() || keySecret == null || keySecret.isBlank();
    }

    /**
     * Creates (or returns the existing) payment for one invoice line and returns a checkout session
     * the frontend can hand to Razorpay Checkout — or simulate, in mock mode.
     */
    @Transactional
    public CheckoutSessionDto createCheckout(Long userId, Long invoiceLineId) {
        Shop shop = shopRepository.findByOwnerId(userId)
                .orElseThrow(() -> ApiException.forbidden("Only shop owners can pay"));
        InvoiceLine line = invoiceLineRepository.findById(invoiceLineId)
                .orElseThrow(() -> ApiException.notFound("Invoice line"));
        if (!line.getShop().getId().equals(shop.getId())) {
            throw ApiException.forbidden("This invoice line does not belong to your shop");
        }

        Payment payment = paymentRepository.findByInvoiceLineId(invoiceLineId).orElse(null);
        if (payment != null && payment.getStatus() == PaymentStatus.PAID) {
            throw ApiException.badRequest("This split has already been paid");
        }

        long amountPaise = Math.round(line.getAmount() * 100);
        String receipt = "sajha_line_" + line.getId();

        String razorpayOrderId;
        boolean mock = isMock();
        if (mock) {
            razorpayOrderId = "order_MOCK" + UUID.randomUUID().toString().replace("-", "").substring(0, 14);
        } else {
            razorpayOrderId = createRazorpayOrder(amountPaise, receipt);
        }

        if (payment == null) {
            payment = new Payment(line, shop, line.getAmount());
        }
        payment.setRazorpayOrderId(razorpayOrderId);
        payment.setUpiCollectRef("upi_collect_" + receipt);
        payment.setStatus(PaymentStatus.PENDING);
        payment.setMock(mock);
        paymentRepository.save(payment);

        notificationService.notify(shop.getOwner(), NotificationType.PAYMENT_REMINDER,
                String.format("Pay your share of ₹%.2f for %s via UPI to confirm the pooled order.",
                        line.getAmount(), line.getOrder().getProduct().getName()),
                "/payments");

        return new CheckoutSessionDto(payment.getId(), razorpayOrderId, line.getAmount(), amountPaise,
                currency, mock ? "rzp_test_MOCKKEY" : keyId, mock, shop.getName(),
                line.getOrder().getProduct().getName());
    }

    private String createRazorpayOrder(long amountPaise, String receipt) {
        try {
            RazorpayClient client = new RazorpayClient(keyId, keySecret);
            JSONObject req = new JSONObject();
            req.put("amount", amountPaise);
            req.put("currency", currency);
            req.put("receipt", receipt);
            req.put("payment_capture", 1);
            com.razorpay.Order rzpOrder = client.orders.create(req);
            return rzpOrder.get("id");
        } catch (Exception e) {
            log.error("Razorpay order creation failed", e);
            throw new ApiException(org.springframework.http.HttpStatus.BAD_GATEWAY,
                    "Could not create Razorpay order: " + e.getMessage());
        }
    }

    /**
     * Verifies the Razorpay checkout signature (or accepts the mock callback) and marks the split paid.
     */
    @Transactional
    public PaymentDto verify(Long userId, VerifyPaymentRequest req) {
        Payment payment = paymentRepository.findByRazorpayOrderId(req.razorpayOrderId())
                .orElseThrow(() -> ApiException.notFound("Payment"));
        if (!payment.getShop().getOwner().getId().equals(userId)) {
            throw ApiException.forbidden("Not your payment");
        }

        boolean ok;
        if (payment.isMock()) {
            ok = true; // no live signature to verify in mock mode
        } else {
            ok = verifySignature(req);
        }
        if (!ok) {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepository.save(payment);
            throw ApiException.badRequest("Payment signature verification failed");
        }

        payment.setRazorpayPaymentId(req.razorpayPaymentId());
        markPaid(payment);
        return toDto(payment);
    }

    private boolean verifySignature(VerifyPaymentRequest req) {
        try {
            JSONObject options = new JSONObject();
            options.put("razorpay_order_id", req.razorpayOrderId());
            options.put("razorpay_payment_id", req.razorpayPaymentId());
            options.put("razorpay_signature", req.razorpaySignature());
            return Utils.verifyPaymentSignature(options, keySecret);
        } catch (Exception e) {
            log.warn("Signature verification error", e);
            return false;
        }
    }

    /**
     * Mock/demo shortcut: mark a pending payment as paid without a gateway round-trip. Only allowed
     * for payments created in mock mode.
     */
    @Transactional
    public PaymentDto simulatePaid(Long userId, Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> ApiException.notFound("Payment"));
        if (!payment.getShop().getOwner().getId().equals(userId)) {
            throw ApiException.forbidden("Not your payment");
        }
        if (!payment.isMock()) {
            throw ApiException.badRequest("Live payments must be completed through Razorpay checkout");
        }
        payment.setRazorpayPaymentId("pay_MOCK" + UUID.randomUUID().toString().replace("-", "").substring(0, 14));
        markPaid(payment);
        return toDto(payment);
    }

    private void markPaid(Payment payment) {
        payment.setStatus(PaymentStatus.PAID);
        payment.setPaidAt(Instant.now());
        paymentRepository.save(payment);

        Order order = payment.getInvoiceLine().getOrder();
        order.setStatus(OrderStatus.PAID);
        orderRepository.save(order);

        // Reward the shop's trust score for paying on time.
        trustScoreService.onPaymentOnTime(payment.getShop());
        notificationService.notify(payment.getShop().getOwner(), NotificationType.PAYMENT_REMINDER,
                String.format("Payment of ₹%.2f received. Thank you! Your trust score improved.",
                        payment.getAmount()), "/payments");

        // If every line in the invoice is paid, advance the invoice + pool.
        Invoice invoice = payment.getInvoiceLine().getInvoice();
        boolean allPaid = invoice.getLines().stream().allMatch(l ->
                paymentRepository.findByInvoiceLineId(l.getId())
                        .map(p -> p.getStatus() == PaymentStatus.PAID).orElse(false));
        invoice.setStatus(allPaid ? InvoiceStatus.PAID : InvoiceStatus.PARTIALLY_PAID);
        invoiceRepository.save(invoice);
    }

    /** Razorpay webhook receiver — verifies signature then reconciles the payment. */
    @Transactional
    public void handleWebhook(String payload, String signature) {
        if (webhookSecret != null && !webhookSecret.isBlank()) {
            try {
                if (!Utils.verifyWebhookSignature(payload, signature, webhookSecret)) {
                    throw ApiException.badRequest("Invalid webhook signature");
                }
            } catch (Exception e) {
                throw ApiException.badRequest("Webhook verification failed: " + e.getMessage());
            }
        }
        try {
            JSONObject body = new JSONObject(payload);
            String event = body.optString("event");
            if ("payment.captured".equals(event)) {
                JSONObject entity = body.getJSONObject("payload").getJSONObject("payment")
                        .getJSONObject("entity");
                String orderId = entity.optString("order_id");
                paymentRepository.findByRazorpayOrderId(orderId).ifPresent(p -> {
                    if (p.getStatus() != PaymentStatus.PAID) {
                        p.setRazorpayPaymentId(entity.optString("id"));
                        markPaid(p);
                    }
                });
            }
        } catch (Exception e) {
            log.error("Failed to process webhook", e);
        }
    }

    @Transactional(readOnly = true)
    public List<PaymentDto> listForShop(Long userId) {
        Shop shop = shopRepository.findByOwnerId(userId)
                .orElseThrow(() -> ApiException.forbidden("Only shop owners have payments"));
        return paymentRepository.findByShopIdOrderByCreatedAtDesc(shop.getId()).stream()
                .map(this::toDto).toList();
    }

    public PaymentDto toDto(Payment p) {
        return new PaymentDto(p.getId(), p.getShop().getId(), p.getShop().getName(), p.getAmount(),
                p.getStatus().name(), p.getRazorpayOrderId(), p.getRazorpayPaymentId(),
                p.getUpiCollectRef(), p.isMock(), p.getPaidAt(), p.getCreatedAt());
    }
}
