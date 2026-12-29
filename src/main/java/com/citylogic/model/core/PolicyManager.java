package com.citylogic.model.core;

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
    //aggiunta disattivazione dinamica
    public boolean hasActivePolicy() {
        return currentPolicy != null;
    }

    public void clearPolicy() {
        currentPolicy = null;
    }
//
    public void applyPolicy(CityState state) {
        if (state == null) {
            throw new IllegalArgumentException("CityState cannot be null");
        }

        if (currentPolicy != null) {
            currentPolicy.applyToMetrics(state);
        }
    }
}