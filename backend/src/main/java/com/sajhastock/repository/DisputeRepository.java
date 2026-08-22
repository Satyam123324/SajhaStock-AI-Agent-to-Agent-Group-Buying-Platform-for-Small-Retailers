package com.sajhastock.repository;

import com.sajhastock.entity.Dispute;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DisputeRepository extends JpaRepository<Dispute, Long> {
    List<Dispute> findByAgainstShopId(Long shopId);
    List<Dispute> findByStatus(String status);
}
