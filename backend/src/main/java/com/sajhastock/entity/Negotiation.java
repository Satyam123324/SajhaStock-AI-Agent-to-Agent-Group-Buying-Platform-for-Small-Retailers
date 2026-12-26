package com.sajhastock.entity;

import com.sajhastock.enums.NegotiationStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

/**
 * A full agent-to-agent negotiation between a pool's buying agent and one wholesaler agent.
 * Holds the ordered transcript of rounds and the final outcome.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "negotiations")
public class Negotiation extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pool_id")
    private Pool pool;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wholesaler_id")
    private Wholesaler wholesaler;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NegotiationStatus status = NegotiationStatus.INITIATED;

    private double baseUnitPrice;         // wholesaler list price
    private Double finalUnitPrice;        // agreed price per unit (null if no deal)
    private Double finalDiscountPct;      // agreed discount fraction
    private int rounds;                   // number of offer/counter cycles

    @OneToMany(mappedBy = "negotiation", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @OrderBy("roundNo ASC")
    private List<NegotiationMessage> messages = new ArrayList<>();

    public Negotiation(Pool pool, Wholesaler wholesaler, double baseUnitPrice) {
        this.pool = pool;
        this.wholesaler = wholesaler;
        this.baseUnitPrice = baseUnitPrice;
    }

    public void addMessage(NegotiationMessage m) {
        m.setNegotiation(this);
        this.messages.add(m);
    }
}
