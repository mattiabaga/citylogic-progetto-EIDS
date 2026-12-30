package com.citylogic.model.core.buildings;

import com.citylogic.model.core.Building;
import com.citylogic.model.core.City;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class House extends Building {
    private int capacity;
    private boolean hasEnergy;

    public House(String id, int cost, double maintenance, double pollutionProduced, int capacity){
        super(id, cost, maintenance, pollutionProduced);

        if(capacity < 0)
            throw new IllegalArgumentException("House capacity cannot be negative");

        this.capacity=capacity;
        this.hasEnergy=false;
    }

    public boolean hasEnergy(){
        return hasEnergy;
    }

    public void setHasEnergy(boolean hasEnergy){
        this.hasEnergy=hasEnergy;
    }
    
    public int getCapacity(){
        return capacity;
    }

    @Override
    public Map<String, String> getInformation() {
        Map<String, String> information =
                new LinkedHashMap<>(super.getInformation());

        information.put("Capacità massima", String.valueOf(capacity));
        information.put("Copertura energetica", hasEnergy ? "Presente" : "Assente");

        return Collections.unmodifiableMap(information);
    }

    //da fare
    @Override
    public void onTick(City city) {
        // TODO
    }
    @Override
    public double getEnergyConsumption() {
        return 10.0;
    }
}
