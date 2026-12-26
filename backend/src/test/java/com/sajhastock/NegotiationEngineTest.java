package com.sajhastock;

import com.sajhastock.service.NegotiationEngine;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for the pure negotiation engine — no Spring context, fully deterministic.
 */
class NegotiationEngineTest {

    private final NegotiationEngine engine = new NegotiationEngine();

    private NegotiationEngine.Bid bid(double qty, double avgTrust, int leadDays,
                                      double aggressiveness, boolean prepaid, double stock) {
        return new NegotiationEngine.Bid(
                "Test Wholesaler", 40.0, 0.18, 400,
                aggressiveness, stock, qty, avgTrust, leadDays, prepaid);
    }

    @Test
    void reachesDealAndProducesTranscript() {
        NegotiationEngine.Outcome o = engine.negotiate(bid(200, 70, 6, 0.4, true, 100000));
        assertTrue(o.dealReached());
        assertTrue(o.finalUnitPrice() < o.baseUnitPrice(), "final price must beat list price");
        assertTrue(o.finalDiscountPct() > 0 && o.finalDiscountPct() <= 0.18);
        assertFalse(o.transcript().isEmpty(), "transcript must be recorded");
        // Transcript should contain at least one turn from each agent.
        assertTrue(o.transcript().stream().anyMatch(t -> t.actor().equals(NegotiationEngine.POOL_AGENT)));
        assertTrue(o.transcript().stream().anyMatch(t -> t.actor().equals(NegotiationEngine.WHOLESALER_AGENT)));
    }

    @Test
    void higherVolumeYieldsBiggerDiscount() {
        double small = engine.negotiate(bid(80, 60, 5, 0.5, true, 100000)).finalDiscountPct();
        double large = engine.negotiate(bid(400, 60, 5, 0.5, true, 100000)).finalDiscountPct();
        assertTrue(large > small, "more pooled volume should unlock a larger discount");
    }

    @Test
    void higherTrustYieldsBetterDiscount() {
        double lowTrust = engine.negotiate(bid(300, 30, 5, 0.5, true, 100000)).finalDiscountPct();
        double highTrust = engine.negotiate(bid(300, 95, 5, 0.5, true, 100000)).finalDiscountPct();
        assertTrue(highTrust > lowTrust, "a more trusted pool should earn a better price");
    }

    @Test
    void aggressiveWholesalerConcedesLess() {
        double eager = engine.negotiate(bid(300, 70, 5, 0.1, true, 100000)).finalDiscountPct();
        double firm = engine.negotiate(bid(300, 70, 5, 0.9, true, 100000)).finalDiscountPct();
        assertTrue(eager > firm, "an eager wholesaler should give a bigger discount than a firm one");
    }

    @Test
    void insufficientStockMeansNoDeal() {
        NegotiationEngine.Outcome o = engine.negotiate(bid(500, 70, 5, 0.5, true, 100));
        assertFalse(o.dealReached());
        assertEquals(o.baseUnitPrice(), o.finalUnitPrice());
    }

    @Test
    void discountNeverExceedsMax() {
        NegotiationEngine.Outcome o = engine.negotiate(bid(100000, 100, 30, 0.0, true, 1_000_000));
        assertTrue(o.finalDiscountPct() <= 0.18 + 1e-9, "discount must be capped at the wholesaler max");
    }
}
