package com.sajhastock.entity;

import com.sajhastock.enums.PaymentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * A per-shop split payment, orchestrated as a Razorpay order / UPI collect request.
 * In MOCK mode (no Razorpay keys) the gateway identifiers are simulated deterministically.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "payments")
public class Payment extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_line_id", unique = true)
    private InvoiceLine invoiceLine;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id")
    private Shop shop;

    @Column(nullable = false)
    private double amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.CREATED;

    private String razorpayOrderId;
    private String razorpayPaymentId;
    private String upiCollectRef;

    /** true if created while running without live Razorpay credentials. */
    private boolean mock = false;

    private Instant paidAt;

    public Payment(InvoiceLine invoiceLine, Shop shop, double amount) {
        this.invoiceLine = invoiceLine;
        this.shop = shop;
        this.amount = amount;
    }
}
