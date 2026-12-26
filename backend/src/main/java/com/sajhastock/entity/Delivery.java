package com.sajhastock.entity;

import com.sajhastock.enums.DeliveryStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/**
 * Consolidated delivery for a confirmed pool. One delivery run serves all member shops.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "deliveries")
public class Delivery extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pool_id", unique = true)
    private Pool pool;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_partner_id")
    private User deliveryPartner;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private DeliveryStatus status = DeliveryStatus.SCHEDULED;

    private Instant scheduledAt;
    private Instant deliveredAt;
    private Instant sharedAt;
    private Double sharedLat;
    private Double sharedLng;

    public void clearPosition() {
        sharedAt=null;
        sharedLat=null;
        sharedLng=null;
    }

    /** Proof-of-delivery reference (photo URL / OTP confirmation code). */
    private String proofRef;

    private String notes;
}
