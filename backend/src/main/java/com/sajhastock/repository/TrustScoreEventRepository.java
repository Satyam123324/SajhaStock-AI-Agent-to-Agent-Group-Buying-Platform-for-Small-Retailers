package com.sajhastock.repository;

import com.sajhastock.entity.TrustScoreEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TrustScoreEventRepository extends JpaRepository<TrustScoreEvent, Long> {
    List<TrustScoreEvent> findByShopIdOrderByCreatedAtDesc(Long shopId);
}
