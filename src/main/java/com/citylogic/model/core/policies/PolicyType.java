package com.citylogic.model.core.policies;

import com.citylogic.model.core.PolicyStrategy;

import java.util.function.Supplier;

public enum PolicyType {
    NONE("Nessuna policy", null),
    GREEN("Green policy", GreenPolicy::new),
    INDUSTRIAL_EXPANSION("Espansione industriale", IndustrialExpansionPolicy::new);

    private final String displayName;
    private final Supplier<PolicyStrategy> strategyFactory;

    PolicyType(String displayName, Supplier<PolicyStrategy> strategyFactory) {
        this.displayName = displayName;
        this.strategyFactory = strategyFactory;
    }

    public PolicyStrategy createStrategy() {
        return strategyFactory == null ? null : strategyFactory.get();
    }

    public static PolicyType fromStrategy(PolicyStrategy strategy) {
        if (strategy == null) {
            return NONE;
        }
        if (strategy instanceof GreenPolicy) {
            return GREEN;
        }
        if (strategy instanceof IndustrialExpansionPolicy) {
            return INDUSTRIAL_EXPANSION;
        }
        throw new IllegalArgumentException(
                "Unsupported policy: " + strategy.getClass().getName());
    }

    @Override
    public String toString() {
        return displayName;
    }
}
