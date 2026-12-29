package com.citylogic.model.core.policies;

import com.citylogic.model.core.City;
import com.citylogic.model.core.PolicyStrategy;

public class GreenPolicy implements PolicyStrategy {

    @Override
    public void apply(City city) {
        // Effetti numerici sui calcoli di simulazione demandati al motore di tick
    }

    @Override
    public String getDisplayName() {
        return "Politica Verde";
    }

    @Override
    public String getEffectDescription() {
        return "Riduce l'inquinamento e migliora la felicità dei cittadini.";
    }
}