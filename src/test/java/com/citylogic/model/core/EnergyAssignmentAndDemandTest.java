package com.citylogic.model.core;

import com.citylogic.model.GameController;
import com.citylogic.model.core.buildings.FactoryBuilding;
import com.citylogic.model.core.buildings.House;
import com.citylogic.model.core.buildings.PowerPlant;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.core.buildings.Shop;
import com.citylogic.model.core.services.EnergyCoverageManager;
import com.citylogic.model.observer.MetricType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnergyAssignmentAndDemandTest {

    private City createCityWithBudget(double budget) {
        City city = new City();
        if (budget > 0) {
            city.applyTickResults(0, 0, 0, 0, budget);
        }
        return city;
    }

    @Test
    void constructingAndRemovingConsumersDynamicallyUpdatesResidualCapacityAndDemand() {
        GameController controller = new GameController();
        City city = controller.getCity();
        city.getCityState().update(MetricType.HAPPINESS, 50);
        city.applyTickResults(0, 50, 0, 0, 3000);

        EnergyCoverageManager manager = city.getEnergyCoverageManager();

        for (int x = 0; x <= 5; x++) {
            city.constructBuilding(new Road("R" + x, 50, 0.5, 0.0), x, 0);
        }

        PowerPlant plant = new PowerPlant("P1", 500, 10.0, 8.0, 100.0, 4);
        city.constructBuilding(plant, 0, 1);

        assertEquals(100.0, manager.getRemainingCapacity(plant), 0.0001);
        assertEquals(100.0, city.getCityState().getPowerSupply(), 0.0001);
        assertEquals(0.0, city.getCityState().getPowerDemand(), 0.0001);

        // 1. Aggiunta House (consumo 10.0) -> residua 90.0, domanda totale 10.0
        House house = new House("H1", 100, 2.0, 1.0, 50);
        city.constructBuilding(house, 1, 1);
        assertSame(plant, manager.getAssignedPowerPlant(house));
        assertEquals(90.0, manager.getRemainingCapacity(plant), 0.0001);
        assertEquals(10.0, manager.getTotalPowerDemand(), 0.0001);
        assertEquals(10.0, city.getCityState().getPowerDemand(), 0.0001);

        // 2. Aggiunta Shop (consumo 15.0) -> residua 75.0, domanda totale 25.0
        Shop shop = new Shop("S1", 150, 2.5, 1.5, 40.0);
        city.constructBuilding(shop, 2, 1);
        assertSame(plant, manager.getAssignedPowerPlant(shop));
        assertEquals(75.0, manager.getRemainingCapacity(plant), 0.0001);
        assertEquals(25.0, city.getCityState().getPowerDemand(), 0.0001);

        // 3. Aggiunta FactoryBuilding (consumo 25.0) -> residua 50.0, domanda totale 50.0
        FactoryBuilding factory = new FactoryBuilding("F1", 200, 5.0, 4.0, 20, 100.0);
        city.constructBuilding(factory, 3, 1);
        assertSame(plant, manager.getAssignedPowerPlant(factory));
        assertEquals(50.0, manager.getRemainingCapacity(plant), 0.0001);
        assertEquals(50.0, city.getCityState().getPowerDemand(), 0.0001);

        // 4. Rimozione FactoryBuilding -> residua risale a 75.0, domanda scende a 25.0
        city.removeBuilding(3, 1);
        assertNull(manager.getAssignedPowerPlant(factory));
        assertEquals(75.0, manager.getRemainingCapacity(plant), 0.0001);
        assertEquals(25.0, manager.getTotalPowerDemand(), 0.0001);
        assertEquals(25.0, city.getCityState().getPowerDemand(), 0.0001);

        // 5. Avanzamento tick -> powerSupply e powerDemand restano coerenti in CityState
        controller.nextTick();
        assertEquals(100.0, city.getCityState().getPowerSupply(), 0.0001);
        assertEquals(25.0, city.getCityState().getPowerDemand(), 0.0001);
    }

    @Test
    void zonesAssignToNearestPlantAndRebalanceWhenPlantIsRemoved() {
        City city = createCityWithBudget(3000);
        EnergyCoverageManager manager = city.getEnergyCoverageManager();

        for (int x = 0; x <= 4; x++) {
            city.constructBuilding(new Road("R" + x, 50, 0.5, 0.0), x, 0);
        }

        PowerPlant nearPlant = new PowerPlant("P_NEAR", 500, 10.0, 8.0, 40.0, 4);
        PowerPlant farPlant = new PowerPlant("P_FAR", 500, 10.0, 8.0, 60.0, 4);
        city.constructBuilding(nearPlant, 0, 1);
        city.constructBuilding(farPlant, 4, 1);

        // Casa in (1, 1) è più vicina a nearPlant (distanza 1 vs 3)
        House house = new House("H1", 100, 2.0, 1.0, 50);
        city.constructBuilding(house, 1, 1);

        assertSame(nearPlant, manager.getAssignedPowerPlant(house));
        assertEquals(30.0, manager.getRemainingCapacity(nearPlant), 0.0001);
        assertEquals(60.0, manager.getRemainingCapacity(farPlant), 0.0001);
        assertEquals(100.0, city.getCityState().getPowerSupply(), 0.0001);
        assertEquals(10.0, city.getCityState().getPowerDemand(), 0.0001);

        // Rimuovendo nearPlant, la casa viene riassegnata dinamicamente a farPlant
        city.removeBuilding(0, 1);
        assertSame(farPlant, manager.getAssignedPowerPlant(house));
        assertTrue(house.hasEnergy());
        assertEquals(50.0, manager.getRemainingCapacity(farPlant), 0.0001);
        assertEquals(60.0, city.getCityState().getPowerSupply(), 0.0001);
        assertEquals(10.0, city.getCityState().getPowerDemand(), 0.0001);
    }
}