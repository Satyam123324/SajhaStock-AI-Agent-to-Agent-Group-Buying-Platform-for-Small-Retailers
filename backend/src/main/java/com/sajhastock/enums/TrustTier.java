package com.sajhastock.enums;

/**
 * Fulfilment-based trust tiers (replaces credit scoring). Each tier carries a
 * commitment-limit multiplier used to cap how much a shop can commit to a pool.
 */
public enum TrustTier {
    PROBATION("New Shop", 0.5),   // brand new, limited commitment
    RELIABLE("Reliable Shop", 1.0),
    TRUSTED("Trusted Shop", 1.5),
    FLAGGED("Flagged Shop", 0.0); // disputes/defaults, cannot pool until recovered

    private final String label;
    private final double commitmentMultiplier;

    TrustTier(String label, double commitmentMultiplier) {
        this.label = label;
        this.commitmentMultiplier = commitmentMultiplier;
    }

    public String getLabel() {
        return label;
    }

    public double getCommitmentMultiplier() {
        return commitmentMultiplier;
    }
}
