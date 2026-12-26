package com.sajhastock.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A saved template a shop can re-run to quickly create a restocking order (e.g. weekly staples).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "recurring_order_templates")
public class RecurringOrderTemplate extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id")
    private Shop shop;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(nullable = false)
    private String label;

    @Column(nullable = false)
    private double quantity;

    /** Suggested cadence in days (e.g. 7 for weekly). Informational for reminders. */
    private int cadenceDays = 7;

    public RecurringOrderTemplate(Shop shop, Product product, String label, double quantity) {
        this.shop = shop;
        this.product = product;
        this.label = label;
        this.quantity = quantity;
    }
}
