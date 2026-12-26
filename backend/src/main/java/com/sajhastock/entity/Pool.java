package com.sajhastock.entity;

import com.sajhastock.enums.PoolStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * A group-buying pool: multiple nearby shops' orders for the same product, aggregated so
 * their combined volume unlocks wholesale bulk pricing via agent-to-agent negotiation.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "pools")
public class Pool extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PoolStatus status = PoolStatus.OPEN;

    /** Aggregate quantity currently pooled (base units). */
    private double totalQuantity = 0;

    /** Volume needed before the pool can negotiate. */
    private double discountThreshold;

    /** Geographic centroid of member shops, updated as orders join. */
    private double centroidLatitude;
    private double centroidLongitude;

    private Instant closesAt;

    // ---- Negotiation outcome ----
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wholesaler_id")
    private Wholesaler awardedWholesaler;

    private Double baseUnitPrice;      // wholesaler's list price before negotiation
    private Double agreedUnitPrice;    // final negotiated price per unit
    private Double discountPct;        // final discount fraction (0..1)
    private Double totalSavings;       // vs indicative retail across all member shops

    @OneToMany(mappedBy = "pool", fetch = FetchType.LAZY)
    private List<Order> orders = new ArrayList<>();

    public Pool(Product product, double discountThreshold, Instant closesAt) {
        this.product = product;
        this.discountThreshold = discountThreshold;
        this.closesAt = closesAt;
    }
}
