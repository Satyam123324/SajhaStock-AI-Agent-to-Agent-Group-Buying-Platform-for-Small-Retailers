package com.sajhastock.repository;

import com.sajhastock.entity.Order;
import com.sajhastock.enums.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByShopIdOrderByCreatedAtDesc(Long shopId);
    List<Order> findByStatus(OrderStatus status);
    List<Order> findByProductIdAndStatus(Long productId, OrderStatus status);
    List<Order> findByPoolId(Long poolId);
}
