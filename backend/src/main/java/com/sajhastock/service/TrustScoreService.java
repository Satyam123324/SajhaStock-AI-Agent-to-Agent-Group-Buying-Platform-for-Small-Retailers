package com.sajhastock.service;

import com.sajhastock.dto.TrustDtos.*;
import com.sajhastock.entity.Shop;
import com.sajhastock.entity.TrustScoreEvent;
import com.sajhastock.enums.TrustTier;
import com.sajhastock.repository.ShopRepository;
import com.sajhastock.repository.TrustScoreEventRepository;
import com.sajhastock.util.ApiException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Fulfilment-based trust scoring — the platform's substitute for a credit bureau.
 *
 * <p>Score is a 0..100 running value that rises when a shop pays and takes delivery on time,
 * and falls on defaults and disputes. The score maps to a {@link TrustTier}, and each tier
 * carries a commitment-limit multiplier that caps how large a pool commitment the shop can make.
 * Every change is written to an audit trail so the score is fully explainable to pool partners.
 */
@Service
public class TrustScoreService {

    /** Base rupee commitment unit; final limit = trustScore * BASE * tierMultiplier. */
    private static final double BASE_COMMITMENT_UNIT = 100.0;

    // Score deltas for lifecycle events
    public static final double DELTA_FULFILLED = 6.0;
    public static final double DELTA_ON_TIME_PAYMENT = 4.0;
    public static final double DELTA_DEFAULT = -25.0;
    public static final double DELTA_DISPUTE_RAISED = -12.0;
    public static final double DELTA_DISPUTE_CLEARED = 10.0;

    private final ShopRepository shopRepository;
    private final TrustScoreEventRepository eventRepository;

    public TrustScoreService(ShopRepository shopRepository, TrustScoreEventRepository eventRepository) {
        this.shopRepository = shopRepository;
        this.eventRepository = eventRepository;
    }

    /**
     * Applies a score delta, clamps to [0,100], recomputes the tier, persists an audit event.
     */
    @Transactional
    public Shop recordEvent(Shop shop, double delta, String reason) {
        double updated = clamp(shop.getTrustScore() + delta);
        shop.setTrustScore(updated);
        shop.setTrustTier(deriveTier(shop));
        shopRepository.save(shop);
        eventRepository.save(new TrustScoreEvent(shop, delta, updated, reason));
        return shop;
    }

    @Transactional
    public void onFulfilled(Shop shop) {
        shop.setFulfilledOrders(shop.getFulfilledOrders() + 1);
        recordEvent(shop, DELTA_FULFILLED, "Order fulfilled and confirmed");
    }

    @Transactional
    public void onPaymentOnTime(Shop shop) {
        recordEvent(shop, DELTA_ON_TIME_PAYMENT, "Split payment collected on time");
    }

    @Transactional
    public void onDefault(Shop shop) {
        shop.setDefaultedOrders(shop.getDefaultedOrders() + 1);
        recordEvent(shop, DELTA_DEFAULT, "Committed to a pool but failed to pay/fulfil");
    }

    @Transactional
    public void onDisputeRaised(Shop shop) {
        shop.setDisputes(shop.getDisputes() + 1);
        recordEvent(shop, DELTA_DISPUTE_RAISED, "Dispute raised against shop");
    }

    @Transactional
    public void onDisputeCleared(Shop shop) {
        if (shop.getDisputes() > 0) shop.setDisputes(shop.getDisputes() - 1);
        recordEvent(shop, DELTA_DISPUTE_CLEARED, "Dispute resolved in shop's favour");
    }

    /**
     * Tier rules (evaluated top-down):
     *  - FLAGGED  : score &lt; 20, or two or more unresolved-style defaults dominate
     *  - TRUSTED  : score &gt;= 75 and at least 5 fulfilled orders
     *  - RELIABLE : score &gt;= 55
     *  - PROBATION: everything else (new / rebuilding shops)
     */
    public TrustTier deriveTier(Shop shop) {
        double s = shop.getTrustScore();
        if (s < 20 || shop.getDefaultedOrders() >= 3) return TrustTier.FLAGGED;
        if (s >= 75 && shop.getFulfilledOrders() >= 5) return TrustTier.TRUSTED;
        if (s >= 55) return TrustTier.RELIABLE;
        return TrustTier.PROBATION;
    }

    /** Maximum rupee value a shop may commit to a single pool, given its tier. */
    public double commitmentLimit(Shop shop) {
        return Math.round(shop.getTrustScore() * BASE_COMMITMENT_UNIT
                * shop.getTrustTier().getCommitmentMultiplier());
    }

    /** True if the shop is allowed to join pools at all (flagged shops are blocked). */
    public boolean canPool(Shop shop) {
        return shop.getTrustTier() != TrustTier.FLAGGED;
    }

    @Transactional(readOnly = true)
    public TrustDto getTrust(Long shopId) {
        Shop shop = shopRepository.findById(shopId).orElseThrow(() -> ApiException.notFound("Shop"));
        List<TrustEventDto> history = eventRepository.findByShopIdOrderByCreatedAtDesc(shopId).stream()
                .map(e -> new TrustEventDto(e.getDelta(), e.getNewScore(), e.getReason(), e.getCreatedAt()))
                .toList();
        return toDto(shop, history);
    }

    public TrustDto toDto(Shop shop, List<TrustEventDto> history) {
        return new TrustDto(
                shop.getId(), shop.getName(), shop.getTrustScore(),
                shop.getTrustTier().name(), shop.getTrustTier().getLabel(),
                shop.getTrustTier().getCommitmentMultiplier(), commitmentLimit(shop),
                shop.getFulfilledOrders(), shop.getDefaultedOrders(), shop.getDisputes(),
                history);
    }

    private double clamp(double v) {
        return Math.max(0, Math.min(100, v));
    }
}
