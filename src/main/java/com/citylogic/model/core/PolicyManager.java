package com.citylogic.model.core;

import com.citylogic.model.core.policies.PolicyType;

public class PolicyManager {
    private PolicyStrategy currentPolicy;

    public void setPolicy(PolicyStrategy p) {
        if (p == null) {
            throw new IllegalArgumentException("Policy cannot be null");
        }
        currentPolicy = p;
    }

    public PolicyStrategy getPolicy() {
        return currentPolicy;
    }

    public boolean hasActivePolicy() {
        return currentPolicy != null;
    }

    public PolicyType getPolicyType() {
        return PolicyType.fromStrategy(currentPolicy);
    }

    public void setPolicyType(PolicyType policyType) {
        if (policyType == null) {
            throw new IllegalArgumentException("PolicyType cannot be null");
        }
        currentPolicy = policyType.createStrategy();
    }

    public void clearPolicy() {
        currentPolicy = null;
    }

    public void applyPolicy(CityState state) {
        if (state == null) {
            throw new IllegalArgumentException("CityState cannot be null");
        }

        if (currentPolicy != null) {
            currentPolicy.applyToMetrics(state);
        }
    }
}