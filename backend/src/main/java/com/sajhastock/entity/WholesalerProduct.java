package com.sajhastock.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A wholesaler's offer for a specific product: the list (base) price per unit and the
 * maximum discount it can extend at very high volume. The negotiation engine interpolates
 * between 0 and maxDiscountPct based on pooled quantity, trust, timeline and payment terms.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "wholesaler_products",
        uniqueConstraints = @UniqueConstraint(columnNames = {"wholesaler_id", "product_id"}))
public class WholesalerProduct extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wholesaler_id")
    private Wholesaler wholesaler;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    /** Wholesaler's starting list price per base unit (already below retail). */
    @Column(nullable = false)
    private double basePricePerUnit;

    /** Maximum discount percentage the wholesaler will ever grant (e.g. 0.18 = 18%). */
    @Column(nullable = false)
    private double maxDiscountPct;

    /** Pooled quantity at which the maximum discount becomes reachable. */
    @Column(nullable = false)
    private double volumeForMaxDiscount = 500;

    /** Units in stock available for pooled fulfilment. */
    private double availableStock = 100000;

    public WholesalerProduct(Wholesaler wholesaler, Product product,
                             double basePricePerUnit, double maxDiscountPct, double volumeForMaxDiscount) {
        this.wholesaler = wholesaler;
        this.product = product;
        this.basePricePerUnit = basePricePerUnit;
        this.maxDiscountPct = maxDiscountPct;
        this.volumeForMaxDiscount = volumeForMaxDiscount;
    }
}
