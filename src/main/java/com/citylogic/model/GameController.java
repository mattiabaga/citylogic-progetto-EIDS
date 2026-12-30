package com.citylogic.model;
import com.citylogic.model.core.Building;
import com.citylogic.model.core.City;
import com.citylogic.model.core.PolicyStrategy;
import com.citylogic.model.core.policies.PolicyType;
import com.citylogic.model.engine.TickEngine;
import com.citylogic.model.infrastructure.BuildingFactory;
import com.citylogic.model.infrastructure.BuildingType;
import com.citylogic.model.infrastructure.SaveManager;

import java.io.IOException;
import java.nio.file.Path;

public class GameController {
    private City city;
    private TickEngine tickEngine;
    private BuildingFactory buildingFactory;
    private final SaveManager saveManager;

    public GameController(){
        this.city = new City();
        this.tickEngine = new TickEngine(city);
        this.buildingFactory = new BuildingFactory();
        this.saveManager = new SaveManager();
    }

    public City getCity() {
        return city;
    }

    public void buildBuilding(BuildingType type, int x, int y) {
        if (type == null) {
            throw new IllegalArgumentException("BuildingType cannot be null");
        }

        Building building = buildingFactory.create(type);
        city.constructBuilding(building, x, y);
    }
    public Building removeBuilding(int x, int y) {
     Building removed = city.demolishBuilding(x, y);
     tickEngine.recalculateMetricsAfterRemoval();
     return removed;
    }

    public void setPolicy(PolicyStrategy p) {
        city.setPolicy(p);
    }
    //Praticamente rende disponibile la funzione appena implementata in City
    public void deactivatePolicy() {
        city.deactivatePolicy();
    }

    public void setPolicyType(PolicyType policyType) {
        city.getPolicyManager().setPolicyType(policyType);
    }

    public PolicyType getPolicyType() {
        return city.getPolicyManager().getPolicyType();
    }

    public void nextTick() {
        tickEngine.tick();
        // TODO
    }

    public void save(String path) throws IOException {
        saveManager.save(city, path);
    }

    public void load(String path) throws IOException {
        if (path == null || path.isBlank()) {
            throw new IllegalArgumentException("Save path cannot be empty");
        }

        City loadedCity = saveManager.load(Path.of(path));
        TickEngine loadedTickEngine = new TickEngine(loadedCity);
        BuildingFactory loadedBuildingFactory =
                new BuildingFactory(nextBuildingIndex(loadedCity));

        city = loadedCity;
        tickEngine = loadedTickEngine;
        buildingFactory = loadedBuildingFactory;
    }

    private static int nextBuildingIndex(City city) {
        int nextIndex = 1;
        for (int x = 0; x < city.getCityGrid().getWidth(); x++) {
            for (int y = 0; y < city.getCityGrid().getHeight(); y++) {
                Building building = city.getCityGrid().getCell(x, y).getBuilding();
                if (building == null) {
                    continue;
                }

                String id = building.getId();
                int separator = id.lastIndexOf('-');
                if (separator < 0) {
                    continue;
                }
                try {
                    int index = Integer.parseInt(id.substring(separator + 1));
                    if (index == Integer.MAX_VALUE) {
                        throw new IllegalArgumentException(
                                "Building ID index exceeds the supported range: " + id);
                    }
                    nextIndex = Math.max(nextIndex, index + 1);
                } catch (NumberFormatException ignored) {
                    // User-defined building IDs do not affect the factory sequence.
                }
            }
        }
        return nextIndex;
    }
}
