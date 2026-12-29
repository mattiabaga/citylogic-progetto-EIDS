package com.citylogic.model.core.policies;

import com.citylogic.model.core.City;
import com.citylogic.model.core.CityState;
import com.citylogic.model.core.PolicyStrategy;
import com.citylogic.model.observer.MetricType;

public class EnvironmentalRegulationPolicy implements PolicyStrategy {

    public static final double POLLUTION_MULTIPLIER = 0.65;
    public static final double HAPPINESS_BONUS = 3.0;
    public static final double INCOME_MULTIPLIER = 0.85;

    @Override
    public void apply(City city) {
        if (city == null) {
            throw new IllegalArgumentException("City cannot be null");
        }
        // Gli effetti sulle metriche vengono applicati durante il tick tramite applyToMetrics
    }

    @Override
    public void applyToMetrics(CityState state) {
        if (state == null) {
            throw new IllegalArgumentException("CityState cannot be null");
        }

        double adjustedPollution = Math.max(0.0, state.getPollution() * POLLUTION_MULTIPLIER);
        double adjustedHappiness = Math.min(100.0, Math.max(0.0, state.getHappiness() + HAPPINESS_BONUS));
        state.update(MetricType.POLLUTION, adjustedPollution);
        state.update(MetricType.HAPPINESS, adjustedHappiness);

        if (state.getIncome() > 0) {
            state.update(MetricType.INCOME, state.getIncome() * INCOME_MULTIPLIER);
        }
    }

    @Override
    public String getDisplayName() {
        return "Regolamenti Ambientali";
    }

    @Override
    public String getEffectDescription() {
        return "Inquinamento -35%, felicità +3,0, ricavi positivi -15% a tick.";
    }
}