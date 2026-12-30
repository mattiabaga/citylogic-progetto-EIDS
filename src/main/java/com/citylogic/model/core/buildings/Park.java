package com.citylogic.model.core.buildings;

import com.citylogic.model.core.Building;
import com.citylogic.model.core.City;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class Park extends Building {
    private double pollutionReduction;

    public Park(String id, int cost, double maintenance, double pollutionProduced, double pollutionReduction){
        super(id, cost, maintenance, pollutionProduced);

        if(pollutionReduction < 0)
            throw new IllegalArgumentException("Park value cannot be negative");

        this.pollutionReduction=pollutionReduction;
    }

    public double getPollutionReduction(){
        return pollutionReduction;
    }

    @Override
    public Map<String, String> getInformation() {
        Map<String, String> information =
                new LinkedHashMap<>(super.getInformation());

        information.put("Riduzione inquinamento", String.valueOf(pollutionReduction));

        return Collections.unmodifiableMap(information);
    }
    @Override
    public void onTick(City city) {
        // TODO
    }
}
