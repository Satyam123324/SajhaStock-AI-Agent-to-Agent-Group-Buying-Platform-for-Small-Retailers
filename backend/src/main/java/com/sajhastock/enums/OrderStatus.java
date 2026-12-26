package com.sajhastock.enums;

/**
 * Lifecycle of a single shop's restocking order.
 */
public enum OrderStatus {
    DRAFT,          // created, editable, not yet submitted for pooling
    PENDING_POOL,   // submitted, waiting to be matched into a pool
    POOLED,         // matched into an active pool
    NEGOTIATING,    // pool is negotiating with wholesaler agents
    CONFIRMED,      // negotiation succeeded, price locked
    INVOICED,       // split invoice generated
    PAID,           // shop has paid its split
    OUT_FOR_DELIVERY,
    FULFILLED,      // delivered + confirmed
    CANCELLED
}
