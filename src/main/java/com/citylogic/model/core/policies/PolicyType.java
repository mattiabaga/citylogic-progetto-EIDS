package com.citylogic.model.core.policies;
import com.citylogic.model.core.PolicyStrategy;
import java.util.function.Supplier;
import com.citylogic.model.core.policies.EnvironmentalRegulationPolicy;
import com.citylogic.model.core.policies.IncentivesPolicy;
import com.citylogic.model.core.policies.TaxPolicy;

public enum PolicyType {
    NONE("Nessuna policy", null),
    GREEN("Green policy", GreenPolicy::new),
    INDUSTRIAL_EXPANSION("Espansione industriale", IndustrialExpansionPolicy::new),
    TAX("Tasse Urbane", TaxPolicy::new),
    ENVIRONMENTAL_REGULATION("Regolamenti Ambientali", EnvironmentalRegulationPolicy::new),
    INCENTIVES("Incentivi", IncentivesPolicy::new);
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
        if (strategy instanceof TaxPolicy) {
            return TAX;
        }
        if (strategy instanceof EnvironmentalRegulationPolicy) {
            return ENVIRONMENTAL_REGULATION;
        }
        if (strategy instanceof IncentivesPolicy) {
            return INCENTIVES;
        }
        throw new IllegalArgumentException(
                "Unsupported policy: " + strategy.getClass().getName());
    }

    @Override
    public String toString() {
        return displayName;
    }
}
