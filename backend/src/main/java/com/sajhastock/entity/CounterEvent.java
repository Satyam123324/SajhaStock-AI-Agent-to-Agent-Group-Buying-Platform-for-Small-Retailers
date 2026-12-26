package com.sajhastock.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name="counter_events", uniqueConstraints=@UniqueConstraint(columnNames={"shop_id","event_key"}))
public class CounterEvent extends BaseEntity {
    @ManyToOne(optional=false)
    @JoinColumn(name="shop_id")
    private Shop shop;
    @Column(name="event_key", nullable=false)
    private String eventKey;
    @Column(columnDefinition="text", nullable=false)
    private String payload;
}
