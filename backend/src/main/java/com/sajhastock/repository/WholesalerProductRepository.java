package com.sajhastock.repository;

import com.sajhastock.entity.WholesalerProduct;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface WholesalerProductRepository extends JpaRepository<WholesalerProduct, Long> {
    List<WholesalerProduct> findByProductId(Long productId);
    List<WholesalerProduct> findByWholesalerId(Long wholesalerId);
}
