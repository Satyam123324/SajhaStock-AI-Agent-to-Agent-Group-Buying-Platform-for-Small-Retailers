package com.sajhastock.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.Setter;

@Entity
@Getter
@Setter
@Table(name = "stock_entries", indexes = @Index(columnList = "shop_id,product_id,id"))
public class StockEntry extends BaseEntity {
    public enum Action { COUNT, SALE, RECEIVE, WASTE, TRANSFER_OUT }

    @ManyToOne(optional = false)
    @JoinColumn(name = "shop_id")
    private Shop shop;
    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id")
    private Product product;
    @Enumerated(EnumType.STRING)
    private Action action;
    @Column(precision = 16, scale = 3)
    private BigDecimal quantity;
    @Column(precision = 16, scale = 3)
    private BigDecimal balance;
    @Column(precision = 16, scale = 3)
    private BigDecimal dailyDemand;
    private int leadDays;
}
