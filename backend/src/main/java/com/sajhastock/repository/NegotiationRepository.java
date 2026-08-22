package com.sajhastock.repository;

import com.sajhastock.entity.Negotiation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NegotiationRepository extends JpaRepository<Negotiation, Long> {
    List<Negotiation> findByPoolIdOrderByCreatedAtDesc(Long poolId);
    List<Negotiation> findByWholesalerId(Long wholesalerId);
}
