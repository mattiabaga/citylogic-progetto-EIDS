package com.citylogic.model.core.buildings;

import com.citylogic.model.core.Building;
import com.citylogic.model.core.City;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class FactoryBuilding extends Building {
    private int workersNeeded;
    private double production;

    public FactoryBuilding(String id, int cost, double maintenance, double pollutionProduced, int workerNeeded, double production){
        super(id, cost, maintenance, pollutionProduced);

        if(workerNeeded < 0 || production < 0){
            throw new IllegalArgumentException("FactoryBuilding values cannot be negative");
        }

        this.workersNeeded=workerNeeded;
        this.production=production;
    }

    public int getWorkerNeeded(){
        return workersNeeded;
    }

    public double getProduction(){
        return production;
    }

    @Override
    public Map<String, String> getInformation() {
        Map<String, String> information =
                new LinkedHashMap<>(super.getInformation());

        information.put("Lavoratori necessari", String.valueOf(workersNeeded));
        information.put("Produzione nominale", String.valueOf(production));

        return Collections.unmodifiableMap(information);
    }
    
    @Override
    public void onTick(City city) {
        // TODO
    }
    @Override
    public double getEnergyConsumption() {
        return 25.0;
    }

}


