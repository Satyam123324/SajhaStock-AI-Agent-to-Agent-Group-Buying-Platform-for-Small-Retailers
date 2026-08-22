package com.sajhastock.repository;

import com.sajhastock.entity.Pool;
import com.sajhastock.enums.PoolStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface PoolRepository extends JpaRepository<Pool, Long> {
    List<Pool> findByStatus(PoolStatus status);
    List<Pool> findByProductIdAndStatus(Long productId, PoolStatus status);
    List<Pool> findByStatusAndClosesAtBefore(PoolStatus status, Instant time);
    List<Pool> findAllByOrderByCreatedAtDesc();
}
