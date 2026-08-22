package com.sajhastock.controller;

import com.sajhastock.dto.PaymentDtos.*;
import com.sajhastock.security.AppUserDetails;
import com.sajhastock.service.InvoiceService;
import com.sajhastock.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;
    private final InvoiceService invoiceService;

    public PaymentController(PaymentService paymentService, InvoiceService invoiceService) {
        this.paymentService = paymentService;
        this.invoiceService = invoiceService;
    }

    /** Shop initiates payment of one invoice line → returns a Razorpay checkout session (or mock). */
    @PostMapping("/checkout/{invoiceLineId}")
    public CheckoutSessionDto checkout(@AuthenticationPrincipal AppUserDetails me,
                                       @PathVariable Long invoiceLineId) {
        return paymentService.createCheckout(me.getUser().getId(), invoiceLineId);
    }

    /** Frontend callback after Razorpay checkout succeeds — verified server-side. */
    @PostMapping("/verify")
    public PaymentDto verify(@AuthenticationPrincipal AppUserDetails me,
                             @RequestBody VerifyPaymentRequest req) {
        return paymentService.verify(me.getUser().getId(), req);
    }

    /** Mock-mode completion (no live gateway) — used by the demo checkout. */
    @PostMapping("/{paymentId}/simulate")
    public PaymentDto simulate(@AuthenticationPrincipal AppUserDetails me, @PathVariable Long paymentId) {
        return paymentService.simulatePaid(me.getUser().getId(), paymentId);
    }

    @GetMapping("/mine")
    public List<PaymentDto> mine(@AuthenticationPrincipal AppUserDetails me) {
        return paymentService.listForShop(me.getUser().getId());
    }

    /** Public Razorpay webhook endpoint (signature-verified inside the service). */
    @PostMapping("/webhook")
    public ResponseEntity<String> webhook(@RequestBody String payload,
                                          @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) {
        paymentService.handleWebhook(payload, signature);
        return ResponseEntity.ok("ok");
    }

    /** The consolidated split invoice for a pool. */
    @GetMapping("/invoice/pool/{poolId}")
    public InvoiceDto invoiceForPool(@PathVariable Long poolId) {
        return invoiceService.getForPool(poolId);
    }
}
