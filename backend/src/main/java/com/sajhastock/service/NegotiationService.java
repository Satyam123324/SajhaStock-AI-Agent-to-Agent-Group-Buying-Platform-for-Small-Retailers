package com.sajhastock.service;

import com.sajhastock.dto.PoolDtos.*;
import com.sajhastock.entity.*;
import com.sajhastock.enums.NegotiationStatus;
import com.sajhastock.enums.OrderStatus;
import com.sajhastock.enums.PoolStatus;
import com.sajhastock.enums.NotificationType;
import com.sajhastock.repository.*;
import com.sajhastock.util.ApiException;
import com.sajhastock.util.GeoUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Orchestrates agent-to-agent negotiation for a pool: it gathers every eligible wholesaler agent,
 * runs the {@link NegotiationEngine} for each as a competing bid, persists the full transcripts,
 * and awards the pool to the wholesaler offering the best settled price.
 */
@Service
public class NegotiationService {

    private final NegotiationEngine engine;
    private final NegotiationRepository negotiationRepository;
    private final WholesalerProductRepository wholesalerProductRepository;
    private final PoolRepository poolRepository;
    private final OrderRepository orderRepository;
    private final InvoiceService invoiceService;
    private final NotificationService notificationService;

    public NegotiationService(NegotiationEngine engine, NegotiationRepository negotiationRepository,
                              WholesalerProductRepository wholesalerProductRepository,
                              PoolRepository poolRepository, OrderRepository orderRepository,
                              InvoiceService invoiceService, NotificationService notificationService) {
        this.engine = engine;
        this.negotiationRepository = negotiationRepository;
        this.wholesalerProductRepository = wholesalerProductRepository;
        this.poolRepository = poolRepository;
        this.orderRepository = orderRepository;
        this.invoiceService = invoiceService;
        this.notificationService = notificationService;
    }

    /**
     * Runs the full multi-wholesaler negotiation for a pool and awards the best deal.
     * Idempotent-ish: only pools that are OPEN/THRESHOLD_MET/NEGOTIATING are processed.
     */
    @Transactional
    public NegotiationResultDto runForPool(Long poolId) {
        Pool pool = poolRepository.findById(poolId).orElseThrow(() -> ApiException.notFound("Pool"));
        if (pool.getStatus() == PoolStatus.CONFIRMED || pool.getStatus() == PoolStatus.INVOICED
                || pool.getStatus() == PoolStatus.COMPLETED) {
            throw ApiException.badRequest("Pool has already been negotiated and confirmed");
        }
        List<Order> orders = orderRepository.findByPoolId(poolId).stream()
                .filter(o -> o.getStatus() != OrderStatus.CANCELLED)
                .toList();
        if (orders.isEmpty()) throw ApiException.badRequest("Pool has no active orders to negotiate");

        pool.setStatus(PoolStatus.NEGOTIATING);
        poolRepository.save(pool);

        double pooledQty = orders.stream().mapToDouble(Order::getQuantity).sum();
        double avgTrust = orders.stream().mapToDouble(o -> o.getShop().getTrustScore()).average().orElse(50);
        int leadDays = computeLeadDays(orders);

        // Gather competing wholesaler agents for this product, in range of the pool centroid.
        List<WholesalerProduct> offerings = wholesalerProductRepository
                .findByProductId(pool.getProduct().getId());

        List<Negotiation> negotiations = new ArrayList<>();
        Negotiation best = null;

        for (WholesalerProduct wp : offerings) {
            Wholesaler w = wp.getWholesaler();
            double distance = GeoUtil.distanceKm(pool.getCentroidLatitude(), pool.getCentroidLongitude(),
                    w.getLatitude(), w.getLongitude());
            boolean inRange = distance <= w.getServiceRadiusKm() || (w.getLatitude() == 0 && w.getLongitude() == 0);
            if (!inRange) continue;

            NegotiationEngine.Bid bid = new NegotiationEngine.Bid(
                    w.getName(), wp.getBasePricePerUnit(), wp.getMaxDiscountPct(),
                    wp.getVolumeForMaxDiscount(), w.getAggressiveness(), wp.getAvailableStock(),
                    pooledQty, avgTrust, leadDays, true);

            NegotiationEngine.Outcome outcome = engine.negotiate(bid);

            Negotiation negotiation = new Negotiation(pool, w, outcome.baseUnitPrice());
            negotiation.setStatus(outcome.dealReached() ? NegotiationStatus.ACCEPTED : NegotiationStatus.REJECTED);
            negotiation.setFinalUnitPrice(outcome.dealReached() ? outcome.finalUnitPrice() : null);
            negotiation.setFinalDiscountPct(outcome.dealReached() ? outcome.finalDiscountPct() : null);
            negotiation.setRounds(outcome.rounds());
            for (NegotiationEngine.Turn t : outcome.transcript()) {
                negotiation.addMessage(new NegotiationMessage(
                        t.roundNo(), t.actor(), t.unitPrice(), t.discountPct(), t.rationale()));
            }
            negotiation = negotiationRepository.save(negotiation);
            negotiations.add(negotiation);

            if (outcome.dealReached() &&
                    (best == null || outcome.finalUnitPrice() < best.getFinalUnitPrice())) {
                best = negotiation;
            }
        }

        if (best == null) {
            pool.setStatus(PoolStatus.THRESHOLD_MET);
            poolRepository.save(pool);
            notifyShops(orders, NotificationType.POOL_UPDATE,
                    "No wholesaler could fulfil the pool for " + pool.getProduct().getName()
                            + " right now. We'll keep trying.");
            return buildResult(pool, negotiations);
        }

        awardDeal(pool, best, orders);
        return buildResult(poolRepository.findById(poolId).orElseThrow(), negotiations);
    }

    private void awardDeal(Pool pool, Negotiation best, List<Order> orders) {
        Wholesaler w = best.getWholesaler();
        double agreed = best.getFinalUnitPrice();
        double retail = pool.getProduct().getIndicativeRetailPrice();

        pool.setAwardedWholesaler(w);
        pool.setBaseUnitPrice(best.getBaseUnitPrice());
        pool.setAgreedUnitPrice(agreed);
        pool.setDiscountPct(best.getFinalDiscountPct());

        double totalSavings = 0;
        for (Order o : orders) {
            o.setConfirmedUnitPrice(agreed);
            o.setStatus(OrderStatus.CONFIRMED);
            totalSavings += Math.max(0, (retail - agreed)) * o.getQuantity();
            orderRepository.save(o);
        }
        pool.setTotalSavings(round2(totalSavings));
        pool.setStatus(PoolStatus.CONFIRMED);
        poolRepository.save(pool);

        // Reserve stock at the winning wholesaler.
        wholesalerProductRepository.findByProductId(pool.getProduct().getId()).stream()
                .filter(wp -> wp.getWholesaler().getId().equals(w.getId()))
                .findFirst()
                .ifPresent(wp -> {
                    wp.setAvailableStock(Math.max(0, wp.getAvailableStock() - pool.getTotalQuantity()));
                    wholesalerProductRepository.save(wp);
                });

        // Generate the split invoice for the confirmed pool.
        invoiceService.generateForPool(pool, orders);

        // Notify participants.
        notifyShops(orders, NotificationType.WHOLESALER_DEAL, String.format(
                "Deal locked for %s! %.0f%% off with %s at ₹%.2f/unit. Your split invoice is ready.",
                pool.getProduct().getName(), best.getFinalDiscountPct() * 100, w.getName(), agreed));
        if (w.getOwner() != null) {
            notificationService.notify(w.getOwner(), NotificationType.WHOLESALER_DEAL,
                    "You won a pooled order: " + String.format("%.0f", pool.getTotalQuantity())
                            + " units of " + pool.getProduct().getName(), "/pools");
        }
    }

    private int computeLeadDays(List<Order> orders) {
        Instant earliest = orders.stream()
                .map(Order::getNeededBy)
                .filter(java.util.Objects::nonNull)
                .min(Comparator.naturalOrder())
                .orElse(Instant.now().plus(Duration.ofDays(5)));
        long days = Duration.between(Instant.now(), earliest).toDays();
        return (int) Math.max(1, days);
    }

    private void notifyShops(List<Order> orders, NotificationType type, String message) {
        orders.stream()
                .map(o -> o.getShop().getOwner())
                .distinct()
                .forEach(owner -> notificationService.notify(owner, type, message, "/pools"));
    }

    // ---- Read APIs ----

    @Transactional(readOnly = true)
    public List<NegotiationDto> listForPool(Long poolId) {
        return negotiationRepository.findByPoolIdOrderByCreatedAtDesc(poolId).stream()
                .map(this::toDto).toList();
    }

    private NegotiationResultDto buildResult(Pool pool, List<Negotiation> negotiations) {
        return new NegotiationResultDto(
                pool.getId(),
                pool.getStatus().name(),
                pool.getAwardedWholesaler() != null ? pool.getAwardedWholesaler().getName() : null,
                pool.getAgreedUnitPrice(),
                pool.getDiscountPct(),
                pool.getTotalSavings(),
                negotiations.stream().map(this::toDto).toList());
    }

    public NegotiationDto toDto(Negotiation n) {
        List<NegotiationMessageDto> msgs = n.getMessages().stream()
                .map(m -> new NegotiationMessageDto(m.getRoundNo(), m.getActor(),
                        m.getProposedUnitPrice(), m.getProposedDiscountPct(), m.getRationale()))
                .toList();
        return new NegotiationDto(n.getId(), n.getPool().getId(), n.getWholesaler().getName(),
                n.getStatus().name(), n.getBaseUnitPrice(), n.getFinalUnitPrice(),
                n.getFinalDiscountPct(), n.getRounds(), msgs);
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
