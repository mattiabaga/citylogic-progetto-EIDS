package com.citylogic.view;

import com.citylogic.model.core.MetricSnapshot;

public enum TrendMetric {

    BUDGET("Budget"),
    POPULATION("Popolazione"),
    HAPPINESS("Felicità"),
    POLLUTION("Inquinamento");

    private final String label;

    TrendMetric(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public double getValue(MetricSnapshot snapshot) {
        return switch (this) {
            case BUDGET -> snapshot.budget();
            case POPULATION -> snapshot.population();
            case HAPPINESS -> snapshot.happiness();
            case POLLUTION -> snapshot.pollution();
        };
    }
}