package com.citylogic.model.core.policies;

import com.citylogic.model.core.City;
import com.citylogic.model.core.PolicyStrategy;

public class IndustrialExpansionPolicy implements PolicyStrategy {

    @Override
    public void apply(City city) {
        // Effetti numerici sui calcoli di simulazione demandati al motore di tick
    }

    @Override
    public String getDisplayName() {
        return "Espansione Industriale";
    }

    @Override
    public String getEffectDescription() {
        return "Potenzia la produzione industriale a fronte di un maggiore inquinamento.";
    }
}