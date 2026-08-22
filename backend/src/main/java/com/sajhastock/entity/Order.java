package com.sajhastock.entity;

import com.sajhastock.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * A single shop's restocking order for one product. Created via text or (simulated) voice
 * intake, then matched into a Pool.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "orders")
public class Order extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id")
    private Shop shop;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(nullable = false)
    private double quantity;                 // in product base units

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status = OrderStatus.PENDING_POOL;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pool_id")
    private Pool pool;

    /** "VOICE" or "TEXT" — how the order was captured. */
    @Column(length = 10)
    private String source = "TEXT";

    /** Original raw utterance/text captured at intake (for auditability of NLP parsing). */
    @Column(length = 500)
    private String rawInput;

    /** Preferred delivery-by date influences negotiation (tighter timeline = less discount). */
    private Instant neededBy;

    /** Price locked in at negotiation confirmation (per unit). */
    private Double confirmedUnitPrice;

    private String notes;

    public Order(Shop shop, Product product, double quantity, String source) {
        this.shop = shop;
        this.product = product;
        this.quantity = quantity;
        this.source = source;
    }

    public double getConfirmedLineTotal() {
        return confirmedUnitPrice == null ? 0 : confirmedUnitPrice * quantity;
    }
}
