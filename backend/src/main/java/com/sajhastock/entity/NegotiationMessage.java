package com.sajhastock.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One turn in a negotiation transcript. The "actor" is either the POOL_AGENT (buyer) or
 * the WHOLESALER_AGENT (seller). Each turn carries the proposed price, discount, and a
 * human-readable rationale so shops can see *why* a deal was reached.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "negotiation_messages")
public class NegotiationMessage extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "negotiation_id")
    private Negotiation negotiation;

    @Column(nullable = false)
    private int roundNo;

    @Column(nullable = false, length = 20)
    private String actor;               // POOL_AGENT | WHOLESALER_AGENT

    @Column(nullable = false)
    private double proposedUnitPrice;

    @Column(nullable = false)
    private double proposedDiscountPct;

    @Column(length = 400)
    private String rationale;

    public NegotiationMessage(int roundNo, String actor, double proposedUnitPrice,
                              double proposedDiscountPct, String rationale) {
        this.roundNo = roundNo;
        this.actor = actor;
        this.proposedUnitPrice = proposedUnitPrice;
        this.proposedDiscountPct = proposedDiscountPct;
        this.rationale = rationale;
    }
}
