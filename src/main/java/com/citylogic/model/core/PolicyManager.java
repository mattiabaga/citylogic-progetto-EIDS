package com.citylogic.model.core;

import com.citylogic.model.core.policies.PolicyType;

public class PolicyManager {
    private PolicyStrategy currentPolicy;

    public void setPolicy(PolicyStrategy p) {
        PolicyType.fromStrategy(p);
        currentPolicy = p;
    }

    public PolicyStrategy getPolicy() {
        return currentPolicy;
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

    public void applyPolicy(CityState state) {
    }
}
