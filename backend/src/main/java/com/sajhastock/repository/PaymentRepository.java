package com.sajhastock.repository;

import com.sajhastock.entity.Payment;
import com.sajhastock.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByShopIdOrderByCreatedAtDesc(Long shopId);
    Optional<Payment> findByRazorpayOrderId(String razorpayOrderId);
    List<Payment> findByStatus(PaymentStatus status);
    Optional<Payment> findByInvoiceLineId(Long invoiceLineId);
}
