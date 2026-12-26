package com.sajhastock.service;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The heart of SajhaStock: a deterministic agent-to-agent bulk-discount negotiation engine.
 *
 * <p>Each wholesaler is represented by a selling agent with a negotiation persona
 * ({@code aggressiveness}); the pool is represented by a buying agent acting on behalf of all
 * member shops. Given the pooled volume and the pool's collective profile, the engine computes
 * the discount that is genuinely <em>achievable</em>, then plays out an iterative offer /
 * counter-offer sequence that converges to a settlement. It records a human-readable rationale
 * for every turn so shops can see exactly why a deal landed where it did.
 *
 * <p>The engine is a pure function of its inputs (no database, no clock), which makes the whole
 * pricing behaviour unit-testable and reproducible.
 */
@Component
public class NegotiationEngine {

    /** How many offer/counter cycles the agents play before settling. */
    private static final int MAX_ROUNDS = 3;

    public static final String POOL_AGENT = "POOL_AGENT";
    public static final String WHOLESALER_AGENT = "WHOLESALER_AGENT";

    /** One turn in the negotiation transcript. */
    public record Turn(int roundNo, String actor, double unitPrice, double discountPct, String rationale) {}

    /** The full result of negotiating with a single wholesaler. */
    public record Outcome(
            double baseUnitPrice,
            double finalUnitPrice,
            double finalDiscountPct,
            int rounds,
            boolean dealReached,
            List<Turn> transcript
    ) {}

    /** Inputs describing one wholesaler's offer and the pool it is bidding for. */
    public record Bid(
            String wholesalerName,
            double basePricePerUnit,
            double maxDiscountPct,
            double volumeForMaxDiscount,
            double aggressiveness,     // 0 = eager/concedes fast, 1 = holds firm
            double availableStock,
            double pooledQuantity,
            double avgTrustScore,      // 0..100 average across member shops
            int leadDays,              // days until the earliest needed-by
            boolean prepaidUpi         // pool pays upfront via UPI collect
    ) {}

    /**
     * Runs the negotiation for a single wholesaler bid and returns the settled outcome + transcript.
     */
    public Outcome negotiate(Bid bid) {
        double base = bid.basePricePerUnit();

        // Not enough stock -> no deal.
        if (bid.availableStock() < bid.pooledQuantity()) {
            List<Turn> t = new ArrayList<>();
            t.add(new Turn(1, WHOLESALER_AGENT, base, 0,
                    String.format("Insufficient stock for %.0f units — cannot bid.", bid.pooledQuantity())));
            return new Outcome(base, base, 0, 1, false, t);
        }

        double achievable = achievableDiscount(bid);          // ceiling the wholesaler can justify
        double settlement = settlementDiscount(achievable, bid.aggressiveness()); // where they meet

        List<Turn> transcript = new ArrayList<>();

        // ---- Round 1: pool agent opens ambitiously; wholesaler counters conservatively. ----
        double poolAsk = clamp(settlement * 1.35, 0, bid.maxDiscountPct());
        transcript.add(turn(1, POOL_AGENT, base, poolAsk, String.format(
                "%.0f units pooled from nearby shops (avg trust %.0f/100). Requesting %.1f%% bulk discount%s.",
                bid.pooledQuantity(), bid.avgTrustScore(), poolAsk * 100,
                bid.prepaidUpi() ? ", paid upfront via UPI" : "")));

        double wholesalerOffer = clamp(settlement * 0.45 * (0.6 + bid.aggressiveness()), 0, achievable);
        transcript.add(turn(1, WHOLESALER_AGENT, priceAt(base, wholesalerOffer), wholesalerOffer, String.format(
                "List price ₹%.2f/unit. At this volume I can start at %.1f%%.", base, wholesalerOffer * 100)));

        // ---- Middle rounds: converge geometrically toward the settlement. ----
        double poolCurrent = poolAsk;
        double wsCurrent = wholesalerOffer;
        int round = 2;
        for (; round <= MAX_ROUNDS; round++) {
            poolCurrent = clamp((poolCurrent + settlement) / 2.0, 0, bid.maxDiscountPct());
            wsCurrent = clamp((wsCurrent + settlement) / 2.0, 0, achievable);

            transcript.add(turn(round, POOL_AGENT, priceAt(base, poolCurrent), poolCurrent, String.format(
                    "Longer lead time (%d days) and reliable shops lower your risk — meeting at %.1f%%.",
                    bid.leadDays(), poolCurrent * 100)));

            if (Math.abs(poolCurrent - wsCurrent) < 0.005) {
                break; // converged
            }

            transcript.add(turn(round, WHOLESALER_AGENT, priceAt(base, wsCurrent), wsCurrent, String.format(
                    "Volume justifies it. Countering at %.1f%%.", wsCurrent * 100)));
        }

        // ---- Settlement ----
        double finalDiscount = settlement;
        double finalPrice = priceAt(base, finalDiscount);
        transcript.add(turn(round, WHOLESALER_AGENT, finalPrice, finalDiscount, String.format(
                "Deal agreed: %.1f%% off at ₹%.2f/unit for %.0f units.",
                finalDiscount * 100, finalPrice, bid.pooledQuantity())));

        return new Outcome(base, finalPrice, finalDiscount, round, true, transcript);
    }

    /**
     * The maximum discount a rational wholesaler would extend, combining:
     *  - volume (relative to what unlocks the max tier),
     *  - collective trust of the pool (lower risk of default),
     *  - delivery lead time (rush jobs earn less),
     *  - prepayment via UPI (cash upfront earns a small bonus).
     */
    double achievableDiscount(Bid bid) {
        double volumeFactor = clamp(bid.pooledQuantity() / bid.volumeForMaxDiscount(), 0, 1);
        double trustFactor = 0.6 + 0.4 * clamp(bid.avgTrustScore() / 100.0, 0, 1);
        double timelineMult = bid.leadDays() <= 2 ? 0.85 : bid.leadDays() >= 7 ? 1.05 : 1.0;
        double paymentMult = bid.prepaidUpi() ? 1.05 : 0.95;

        double d = bid.maxDiscountPct() * volumeFactor * trustFactor * timelineMult * paymentMult;
        return clamp(d, 0, bid.maxDiscountPct());
    }

    /** Where the two agents actually settle: a more aggressive wholesaler realises less of the ceiling. */
    double settlementDiscount(double achievable, double aggressiveness) {
        return clamp(achievable * (1.0 - 0.35 * clamp(aggressiveness, 0, 1)), 0, achievable);
    }

    private Turn turn(int round, String actor, double price, double discount, String rationale) {
        return new Turn(round, actor, round2(price), discount, rationale);
    }

    private double priceAt(double base, double discount) {
        return round2(base * (1 - discount));
    }

    private double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
