package com.citylogic.model;
import com.citylogic.model.core.Building;
import com.citylogic.model.core.City;
import com.citylogic.model.core.PolicyStrategy;
import com.citylogic.model.engine.TickEngine;
import com.citylogic.model.infrastructure.BuildingFactory;
import com.citylogic.model.infrastructure.BuildingType;

public class GameController {
    private City city;
    private TickEngine tickEngine;
    private BuildingFactory buildingFactory;

    public GameController(){
        this.city = new City();
        this.tickEngine = new TickEngine(city);
        this.buildingFactory = new BuildingFactory();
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

    public void nextTick() {
        tickEngine.tick();
        // TODO
    }

    public void save(String path) {
        // TODO
    }

    public void load(String path) {
        // TODO
    }
}
