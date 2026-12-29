package com.citylogic.model.engine;

import com.citylogic.model.core.City;
import com.citylogic.model.core.CityState;
import com.citylogic.model.core.PolicyManager;

public class TickEngine {
    private final City city;
    private final GridAnalyzer gridAnalyzer;
    private final PollutionCalculator pollutionCalculator;
    private final EconomyCalculator economyCalculator;
    private final PopulationCalculator populationCalculator;
    private final HappinessCalculator happinessCalculator;

    public TickEngine(City city){
        if(city == null)
            throw new IllegalArgumentException("City cannot be null");

        this.city = city;
        gridAnalyzer = new GridAnalyzer();
        pollutionCalculator = new PollutionCalculator();
        economyCalculator = new EconomyCalculator();
        populationCalculator = new PopulationCalculator();
        happinessCalculator = new HappinessCalculator();
    }

    public void tick() {
        //analisi della griglia
        GridSnapshot snapshot = gridAnalyzer.analyze(city.getCityGrid());

        //analisi dei nuovi stati
        CityState state = city.getCityState();
        int population = populationCalculator.calculate(snapshot, state);
        double happiness = happinessCalculator.calculate(snapshot, state);
        double pollution = pollutionCalculator.calculate(snapshot);
        double energy = 0;  //NOT IN USE
        double income = economyCalculator.calculate(snapshot, state);

        //applicazione dinamica della sola policy attiva
        PolicyManager policyManager = city.getPolicyManager();
        if (policyManager != null && policyManager.getPolicy() != null) {
            CityState nextMetrics = new CityState(
                    population,
                    happiness,
                    pollution,
                    energy,
                    income,
                    state.getPowerSupply(),
                    state.getPowerDemand()
            );
            policyManager.applyPolicy(nextMetrics);
            // Popolazione e bilancio energetico restano governati dai rispettivi moduli di calcolo
            happiness = nextMetrics.getHappiness();
            pollution = nextMetrics.getPollution();
            income = nextMetrics.getIncome();
        }

        //applicazione atomica degli effetti
        city.applyTickResults(population, happiness, pollution, energy, income);
    }
    /*
    Ricalcola immediatamente inquinamento statico e popolazione massima
    sostenibile dopo la rimozione di un edificio, senza far avanzare il tick
    né riapplicare gli effetti periodici della policy su felicità o ricavi.
    */
    public void recalculateMetricsAfterRemoval() {
     GridSnapshot snapshot = gridAnalyzer.analyze(city.getCityGrid());
     CityState state = city.getCityState();

     double pollution = pollutionCalculator.calculate(snapshot);
     int population = Math.min(state.getPopulation(), snapshot.getActiveHouseCapacity());

     if (Double.compare(state.getPollution(), pollution) != 0
             || state.getPopulation() != population) {
         city.updateMetricsSnapshot(population, pollution);
     }
    }
}