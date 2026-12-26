package com.sajhastock.repository;

import com.sajhastock.entity.Wholesaler;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface WholesalerRepository extends JpaRepository<Wholesaler, Long> {
    Optional<Wholesaler> findByOwnerId(Long userId);
    Optional<Wholesaler> findByOwnerEmail(String email);
}
