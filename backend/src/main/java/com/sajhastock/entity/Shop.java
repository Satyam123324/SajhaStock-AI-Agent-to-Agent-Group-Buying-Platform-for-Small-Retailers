package com.sajhastock.entity;

import com.sajhastock.enums.TrustTier;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A small retailer (kirana store). Carries geo-coordinates for pool matching and an
 * embedded fulfilment-based trust profile (no external credit dependency).
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "shops")
public class Shop extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User owner;

    @Column(nullable = false)
    private String name;

    private String address;
    private String city;
    private String pincode;

    /** Geo-coordinates used by the pooling engine for proximity matching. */
    private double latitude;
    private double longitude;

    /** Comma-separated product categories the shop is interested in (e.g. "Staples,FMCG,Oils"). */
    private String interests;

    // ---- Trust profile (fulfilment-based) ----
    @Column(nullable = false)
    private double trustScore = 50.0;          // 0..100, new shops start at 50

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TrustTier trustTier = TrustTier.PROBATION;

    private int fulfilledOrders = 0;
    private int defaultedOrders = 0;
    private int disputes = 0;

    public Shop(User owner, String name, double latitude, double longitude) {
        this.owner = owner;
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
