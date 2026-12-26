package com.sajhastock.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A dispute raised against an order/pool (e.g. non-payment, short delivery). Open disputes
 * feed the trust-scoring engine and can flag a shop.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "disputes")
public class Dispute extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pool_id")
    private Pool pool;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "against_shop_id")
    private Shop againstShop;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "raised_by_user_id")
    private User raisedBy;

    @Column(nullable = false, length = 400)
    private String reason;

    @Column(nullable = false, length = 20)
    private String status = "OPEN";      // OPEN | RESOLVED | REJECTED

    private String resolution;

    public Dispute(Pool pool, Shop againstShop, User raisedBy, String reason) {
        this.pool = pool;
        this.againstShop = againstShop;
        this.raisedBy = raisedBy;
        this.reason = reason;
    }
}
