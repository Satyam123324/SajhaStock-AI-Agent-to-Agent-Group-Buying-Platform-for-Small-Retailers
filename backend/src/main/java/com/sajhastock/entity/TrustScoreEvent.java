package com.sajhastock.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * An audit-trail entry for every change to a shop's trust score, so the score is explainable.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "trust_score_events")
public class TrustScoreEvent extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "shop_id")
    private Shop shop;

    @Column(nullable = false)
    private double delta;             // change applied (can be negative)

    @Column(nullable = false)
    private double newScore;          // resulting score

    @Column(nullable = false, length = 200)
    private String reason;

    public TrustScoreEvent(Shop shop, double delta, double newScore, String reason) {
        this.shop = shop;
        this.delta = delta;
        this.newScore = newScore;
        this.reason = reason;
    }
}
