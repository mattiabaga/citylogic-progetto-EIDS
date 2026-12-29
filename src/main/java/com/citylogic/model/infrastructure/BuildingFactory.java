package com.citylogic.model.infrastructure;

import com.citylogic.model.core.Building;
import com.citylogic.model.core.buildings.FactoryBuilding;
import com.citylogic.model.core.buildings.House;
import com.citylogic.model.core.buildings.Park;
import com.citylogic.model.core.buildings.PowerPlant;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.core.buildings.Shop;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Factory per l'istanziazione polimorfica delle entità urbane (Pattern GoF Simple Factory).
 */
public class BuildingFactory {

    private final AtomicInteger counter;

    public BuildingFactory() {
        this(1);
    }

    public BuildingFactory(int firstIndex) {
        if (firstIndex < 1) {
            throw new IllegalArgumentException("First building index must be positive");
        }
        counter = new AtomicInteger(firstIndex);
    }

    public Building create(BuildingType type) {
        if (type == null) {
            throw new IllegalArgumentException("BuildingType cannot be null");
        }

        int index = counter.getAndIncrement();

        return switch (type) {
            case HOUSE -> new House("HOUSE-" + index, 100, 2.0, 1.0, 50);
            case FACTORY -> new FactoryBuilding("FACTORY-" + index, 200, 5.0, 4.0, 20, 100.0);
            case SHOP -> new Shop("SHOP-" + index, 150, 2.5, 1.5, 40.0);
            case POWER_PLANT -> new PowerPlant("PLANT-" + index, 500, 10.0, 8.0, 100.0, 3);
            case PARK -> new Park("PARK-" + index, 80, 1.0, 0.5, 10.0);
            case ROAD -> new Road("ROAD-" + index, 50, 0.5, 0.0);
        };
    }
}