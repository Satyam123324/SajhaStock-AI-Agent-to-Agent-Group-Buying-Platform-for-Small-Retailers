package com.sajhastock.enums;

/**
 * Lifecycle of an order pool (a group of shops buying the same product together).
 */
public enum PoolStatus {
    OPEN,           // collecting matching orders
    THRESHOLD_MET,  // enough volume to negotiate
    NEGOTIATING,    // agent-to-agent negotiation in progress
    CONFIRMED,      // wholesaler deal locked
    INVOICED,
    COMPLETED,
    EXPIRED,        // window closed without meeting threshold
    CANCELLED
}
