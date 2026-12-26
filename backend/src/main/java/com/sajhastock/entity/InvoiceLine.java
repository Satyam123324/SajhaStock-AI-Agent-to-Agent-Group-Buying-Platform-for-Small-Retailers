package com.sajhastock.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One shop's share of a pooled invoice, with the savings it achieved versus buying alone.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "invoice_lines")
public class InvoiceLine extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "invoice_id")
    private Invoice invoice;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id")
    private Shop shop;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id")
    private Order order;

    private double quantity;
    private double unitPrice;
    private double amount;
    private double savings;          // vs indicative retail for this shop's quantity

    public InvoiceLine(Shop shop, Order order, double quantity, double unitPrice, double savings) {
        this.shop = shop;
        this.order = order;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.amount = quantity * unitPrice;
        this.savings = savings;
    }
}
