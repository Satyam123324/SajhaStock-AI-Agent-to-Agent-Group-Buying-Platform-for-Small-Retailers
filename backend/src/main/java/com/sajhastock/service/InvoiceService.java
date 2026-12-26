package com.sajhastock.service;

import com.sajhastock.dto.PaymentDtos.*;
import com.sajhastock.entity.*;
import com.sajhastock.enums.InvoiceStatus;
import com.sajhastock.enums.OrderStatus;
import com.sajhastock.enums.PoolStatus;
import com.sajhastock.repository.InvoiceRepository;
import com.sajhastock.repository.OrderRepository;
import com.sajhastock.repository.PaymentRepository;
import com.sajhastock.repository.PoolRepository;
import com.sajhastock.util.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Generates a single consolidated invoice per confirmed pool, split into one line per shop.
 * Each line records the shop's savings versus buying the same quantity alone at retail — the
 * number that makes the value of pooling tangible (and low-literacy friendly on the frontend).
 */
@Service
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final OrderRepository orderRepository;
    private final PoolRepository poolRepository;
    private final PaymentRepository paymentRepository;

    public InvoiceService(InvoiceRepository invoiceRepository, OrderRepository orderRepository,
                          PoolRepository poolRepository, PaymentRepository paymentRepository) {
        this.invoiceRepository = invoiceRepository;
        this.orderRepository = orderRepository;
        this.poolRepository = poolRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional
    public Invoice generateForPool(Pool pool, List<Order> orders) {
        if (invoiceRepository.findByPoolId(pool.getId()).isPresent()) {
            return invoiceRepository.findByPoolId(pool.getId()).get();
        }
        double agreed = pool.getAgreedUnitPrice() != null ? pool.getAgreedUnitPrice() : 0;
        double retail = pool.getProduct().getIndicativeRetailPrice();

        Invoice invoice = new Invoice();
        invoice.setPool(pool);
        invoice.setWholesaler(pool.getAwardedWholesaler());
        invoice.setStatus(InvoiceStatus.GENERATED);

        double total = 0, totalSavings = 0;
        for (Order o : orders) {
            double savings = Math.max(0, (retail - agreed)) * o.getQuantity();
            InvoiceLine line = new InvoiceLine(o.getShop(), o, o.getQuantity(), agreed, savings);
            invoice.addLine(line);
            total += line.getAmount();
            totalSavings += savings;
            o.setStatus(OrderStatus.INVOICED);
            orderRepository.save(o);
        }
        invoice.setTotalAmount(round2(total));
        invoice.setTotalSavings(round2(totalSavings));
        invoice = invoiceRepository.save(invoice);

        pool.setStatus(PoolStatus.INVOICED);
        poolRepository.save(pool);
        return invoice;
    }

    @Transactional(readOnly = true)
    public InvoiceDto getForPool(Long poolId) {
        Invoice invoice = invoiceRepository.findByPoolId(poolId)
                .orElseThrow(() -> ApiException.notFound("Invoice for pool " + poolId));
        return toDto(invoice);
    }

    @Transactional(readOnly = true)
    public InvoiceDto get(Long invoiceId) {
        return toDto(invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> ApiException.notFound("Invoice")));
    }

    public InvoiceDto toDto(Invoice invoice) {
        Pool pool = invoice.getPool();
        List<InvoiceLineDto> lines = invoice.getLines().stream().map(l -> {
            PaymentDto pay = paymentRepository.findByInvoiceLineId(l.getId())
                    .map(this::toPaymentDto).orElse(null);
            return new InvoiceLineDto(l.getId(), l.getShop().getId(), l.getShop().getName(),
                    l.getQuantity(), l.getUnitPrice(), l.getAmount(), l.getSavings(), pay);
        }).toList();
        return new InvoiceDto(
                invoice.getId(), pool.getId(), pool.getProduct().getName(), pool.getProduct().getBaseUnit(),
                invoice.getWholesaler() != null ? invoice.getWholesaler().getName() : null,
                invoice.getTotalAmount(), invoice.getTotalSavings(), invoice.getStatus().name(),
                invoice.getCreatedAt(), lines);
    }

    private PaymentDto toPaymentDto(Payment p) {
        return new PaymentDto(p.getId(), p.getShop().getId(), p.getShop().getName(), p.getAmount(),
                p.getStatus().name(), p.getRazorpayOrderId(), p.getRazorpayPaymentId(),
                p.getUpiCollectRef(), p.isMock(), p.getPaidAt(), p.getCreatedAt());
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
