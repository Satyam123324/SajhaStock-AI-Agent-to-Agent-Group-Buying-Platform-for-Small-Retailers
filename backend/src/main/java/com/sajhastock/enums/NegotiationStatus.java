package com.sajhastock.enums;

/**
 * State of an agent-to-agent negotiation round between the pool agent and a wholesaler agent.
 */
public enum NegotiationStatus {
    INITIATED,
    COUNTERED,      // wholesaler agent countered the pool agent's ask
    ACCEPTED,       // deal reached
    REJECTED,       // no deal
    EXPIRED
}
