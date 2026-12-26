package com.sajhastock.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A wholesaler/distributor who supplies pooled orders. Each wholesaler agent has a
 * negotiation "persona" (aggressiveness) that shapes how it counters offers.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "wholesalers")
public class Wholesaler extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", unique = true)
    private User owner;

    @Column(nullable = false)
    private String name;

    private String city;
    private double latitude;
    private double longitude;

    /** How far (km) this wholesaler is willing to serve. */
    private double serviceRadiusKm = 15.0;

    /** Minimum total order value the wholesaler will fulfil. */
    private double minOrderValue = 0.0;

    /** Reputation 0..5 shown to shops. */
    private double rating = 4.0;

    /**
     * Negotiation persona 0..1. Higher = holds firm / gives smaller concessions.
     * Lower = eager for volume, concedes faster. Drives the counter-offer engine.
     */
    private double aggressiveness = 0.5;

    public Wholesaler(User owner, String name, double latitude, double longitude) {
        this.owner = owner;
        this.name = name;
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
