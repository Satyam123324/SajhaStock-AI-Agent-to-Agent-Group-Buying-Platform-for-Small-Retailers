package com.sajhastock.repository;

import com.sajhastock.entity.RecurringOrderTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RecurringOrderTemplateRepository extends JpaRepository<RecurringOrderTemplate, Long> {
    List<RecurringOrderTemplate> findByShopId(Long shopId);
}
