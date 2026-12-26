package com.sajhastock.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * A catalog product that shops restock (e.g. Sugar, Cooking Oil, Biscuits, Rice).
 * baseUnit defines the unit of quantity used across orders and pools.
 */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "products", uniqueConstraints = @UniqueConstraint(columnNames = "name"))
public class Product extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String name;

    @Column(nullable = false)
    private String category;         // Staples, FMCG, Oils, Beverages...

    @Column(nullable = false, length = 10)
    private String baseUnit;         // KG, L, PACKET, UNIT

    /** Indicative single-shop retail/MRP-linked price per base unit — the baseline savings are measured against. */
    @Column(nullable = false)
    private double indicativeRetailPrice;

    public Product(String name, String category, String baseUnit, double indicativeRetailPrice) {
        this.name = name;
        this.category = category;
        this.baseUnit = baseUnit;
        this.indicativeRetailPrice = indicativeRetailPrice;
    }
}
