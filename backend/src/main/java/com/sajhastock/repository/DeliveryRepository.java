package com.sajhastock.repository;

import com.sajhastock.entity.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DeliveryRepository extends JpaRepository<Delivery, Long> {
    Optional<Delivery> findByPoolId(Long poolId);
    List<Delivery> findByDeliveryPartnerId(Long userId);
}
