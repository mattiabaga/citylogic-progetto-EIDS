package com.citylogic.model.core;

public record MetricSnapshot(
        int tick,
        double budget,
        int population,
        double happiness,
        double pollution
) {

    public MetricSnapshot {

        if (tick < 0) {
            throw new IllegalArgumentException(
                    "Tick cannot be negative");
        }

        if (!Double.isFinite(budget) || budget < 0) {
            throw new IllegalArgumentException(
                    "Invalid budget");
        }

        if (population < 0) {
            throw new IllegalArgumentException(
                    "Population cannot be negative");
        }

        if (!Double.isFinite(happiness) || happiness < 0) {
            throw new IllegalArgumentException(
                    "Invalid happiness");
        }

        if (!Double.isFinite(pollution) || pollution < 0) {
            throw new IllegalArgumentException(
                    "Invalid pollution");
        }
    }
}