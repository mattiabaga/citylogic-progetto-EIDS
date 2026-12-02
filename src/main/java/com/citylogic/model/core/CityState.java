package com.citylogic.model.core;

import com.citylogic.model.observer.MetricType;

public class CityState {
    public static final int DEFAULT_POPULATION = 0;
    public static final double DEFAULT_HAPPINESS = 0.0;
    public static final double DEFAULT_POLLUTION = 0.0;
    public static final double DEFAULT_ECONOMY = 0.0;
    public static final double DEFAULT_POWER_SUPPLY = 0.0;
    public static final double DEFAULT_POWER_DEMAND = 0.0;

    private int population;
    private double happiness;
    private double pollution;
    private double energy;      // legacy / NOT IN USE
    private double income;      // rappresenta anche economy
    private double powerSupply;
    private double powerDemand;

    // Getter
    public int getPopulation() {
        return population;
    }

    public double getHappiness() {
        return happiness;
    }

    public double getPollution() {
        return pollution;
    }

    public double getEnergy() {
        return energy;
    }

    public double getIncome() {
        return income;
    }

    /** Restituisce l'indicatore economico iniziale/corrente richiesto da AC3. */
    public double getEconomy() {
        return income;
    }

    public double getPowerSupply() {
        return powerSupply;
    }

    public double getPowerDemand() {
        return powerDemand;
    }

    // Costruttori
    public CityState() {
        this.population = DEFAULT_POPULATION;
        this.happiness = DEFAULT_HAPPINESS;
        this.pollution = DEFAULT_POLLUTION;
        this.energy = 0.0;
        this.income = DEFAULT_ECONOMY;
        this.powerSupply = DEFAULT_POWER_SUPPLY;
        this.powerDemand = DEFAULT_POWER_DEMAND;
    }

    public CityState(int population, double happiness, double pollution, double energy, double income) {
        this(population, happiness, pollution, energy, income, DEFAULT_POWER_SUPPLY, DEFAULT_POWER_DEMAND);
    }

    public CityState(int population,
                     double happiness,
                     double pollution,
                     double energy,
                     double income,
                     double powerSupply,
                     double powerDemand) {
        this();
        this.update(MetricType.POPULATION, population);
        this.update(MetricType.HAPPINESS, happiness);
        this.update(MetricType.POLLUTION, pollution);
        this.update(MetricType.ENERGY, energy);
        this.update(MetricType.INCOME, income);
        this.update(MetricType.POWER_SUPPLY, powerSupply);
        this.update(MetricType.POWER_DEMAND, powerDemand);
    }

    public CityState(CityState state) {
        if (state == null) {
            throw new IllegalArgumentException("CityState cannot be null");
        }
        this.population = state.population;
        this.happiness = state.happiness;
        this.pollution = state.pollution;
        this.energy = state.energy;
        this.income = state.income;
        this.powerSupply = state.powerSupply;
        this.powerDemand = state.powerDemand;
    }

    public void update(MetricType metric, double value) {
        if (metric == null) {
            throw new IllegalArgumentException("MetricType cannot be null");
        }
        if (!Double.isFinite(value)) {
            throw new IllegalArgumentException(metric.name() + " value must be finite");
        }

        switch (metric) {
            case POPULATION -> {
                if (value != Math.floor(value) || value < 0 || value > Integer.MAX_VALUE) {
                    throw new IllegalArgumentException("Population must be non negative integer");
                }
                population = (int) value;
            }
            case HAPPINESS -> {
                if (value < 0) {
                    throw new IllegalArgumentException("Happiness cannot be negative");
                }
                happiness = value;
            }
            case POLLUTION -> {
                if (value < 0) {
                    throw new IllegalArgumentException("Pollution cannot be negative");
                }
                pollution = value;
            }
            case ENERGY -> {
                if (value < 0) {
                    throw new IllegalArgumentException("Energy cannot be negative");
                }
                energy = value;
            }
            case INCOME -> income = value;
            case POWER_SUPPLY -> {
                if (value < 0) {
                    throw new IllegalArgumentException("Power supply cannot be negative");
                }
                powerSupply = value;
            }
            case POWER_DEMAND -> {
                if (value < 0) {
                    throw new IllegalArgumentException("Power demand cannot be negative");
                }
                powerDemand = value;
            }
            default -> throw new IllegalArgumentException("Unsupported metric: " + metric.name());
        }
    }
}