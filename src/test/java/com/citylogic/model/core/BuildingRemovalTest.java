package com.citylogic.model.core;

import com.citylogic.model.GameController;
import com.citylogic.model.core.buildings.House;
import com.citylogic.model.core.buildings.PowerPlant;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.infrastructure.BuildingType;
import com.citylogic.model.observer.MetricType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BuildingRemovalTest {

    @Test
    void cityGridCanRemoveBuildAndRemoveBuildingValidateOwnershipAndBounds() {
        CityGrid grid = new CityGrid(5, 5);
        Road road1 = new Road("R1", 50, 0.5, 0.0);
        Road road2 = new Road("R2", 50, 0.5, 0.0);
        PowerPlant plant = new PowerPlant("P1", 500, 10.0, 8.0, 100.0, 3);
        House house1 = new House("H1", 100, 2.0, 1.0, 50);
        House house2 = new House("H2", 100, 2.0, 1.0, 50);

        grid.placeBuilding(road1, 0, 0);
        grid.placeBuilding(road2, 1, 0);
        grid.placeBuilding(plant, 0, 1);
        grid.placeBuilding(house1, 1, 1);

        assertTrue(grid.canRemoveBuild(house1, 1, 1));
        assertFalse(grid.canRemoveBuild(house2, 1, 1));
        assertFalse(grid.canRemoveBuild(house1, 2, 2));
        assertFalse(grid.canRemoveBuild(null, 1, 1));
        assertFalse(grid.canRemoveBuild(house1, -1, 0));

        assertThrows(IllegalStateException.class, () -> grid.removeBuilding(house2, 1, 1));
        assertThrows(IllegalStateException.class, () -> grid.removeBuilding(null, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> grid.removeBuilding(house1, -1, 0));

        grid.removeBuilding(house1, 1, 1);
        assertTrue(grid.getCell(1, 1).isEmpty());
        assertFalse(grid.canRemoveBuild(house1, 1, 1));
        assertThrows(IllegalStateException.class, () -> grid.removeBuilding(house1, 1, 1));
    }

    @Test
    void demolishBuildingCreditsRefundLogsEventAndUpdatesPowerCoverage() {
        GameController controller = new GameController();
        City city = controller.getCity();
        city.applyTickResults(0, 50.0, 0.0, 0.0, 2000.0); // tick = 1, budget = 2000

        controller.buildBuilding(BuildingType.ROAD, 0, 0);
        controller.buildBuilding(BuildingType.ROAD, 1, 0);
        controller.buildBuilding(BuildingType.POWER_PLANT, 0, 1);
        controller.buildBuilding(BuildingType.HOUSE, 1, 1);
        assertEquals(1300.0, city.getBudget(), 0.0001);

        House house = (House) city.getCityGrid().getCell(1, 1).getBuilding();
        assertTrue(house.hasEnergy());

        Building removed = controller.removeBuilding(0, 1);

        assertInstanceOf(PowerPlant.class, removed);
        assertTrue(city.getCityGrid().getCell(0, 1).isEmpty());
        assertFalse(house.hasEnergy());
        assertEquals(1550.0, city.getBudget(), 0.0001); // 1300 + 50% di 500

        GameEvent lastEvent = city.getEvents().get(city.getEvents().size() - 1);
        assertEquals(1, lastEvent.tick());
        assertEquals(EventCategory.CONSTRUCTION, lastEvent.category());
        assertEquals(
                "Tick 1: Demolito Centrale elettrica in (0,1) dal menu opzioni (+250 crediti)",
                lastEvent.message());
    }

    @Test
    void demolishBuildingRecalculatesPollutionAndClampsPopulationImmediately() {
        GameController controller = new GameController();
        City city = controller.getCity();
        city.getCityState().update(MetricType.HAPPINESS, 50.0);
        city.applyTickResults(0, 50.0, 0.0, 0.0, 2000.0);

        controller.buildBuilding(BuildingType.ROAD, 0, 0);
        controller.buildBuilding(BuildingType.ROAD, 1, 0);
        controller.buildBuilding(BuildingType.ROAD, 2, 0);
        controller.buildBuilding(BuildingType.POWER_PLANT, 0, 1);
        controller.buildBuilding(BuildingType.HOUSE, 1, 1);
        controller.buildBuilding(BuildingType.FACTORY, 2, 1);
        city.getCityState().update(MetricType.POPULATION, 20);

        controller.nextTick();
        int tickBefore = city.getTick();
        double budgetBefore = city.getBudget();
        assertEquals(13.0, city.getCityState().getPollution(), 0.0001);

        // Rimozione fabbrica: inquinamento scende subito da 13.0 a 9.0, rimborso +100, tick invariato
        controller.removeBuilding(2, 1);
        assertEquals(tickBefore, city.getTick());
        assertEquals(9.0, city.getCityState().getPollution(), 0.0001);
        assertEquals(budgetBefore + 100.0, city.getBudget(), 0.0001);

        // Rimozione centrale: casa resta senza energia, popolazione scende subito a 0, inquinamento a 1.0
        controller.removeBuilding(0, 1);
        assertEquals(tickBefore, city.getTick());
        assertEquals(1.0, city.getCityState().getPollution(), 0.0001);
        assertEquals(0, city.getCityState().getPopulation());
        assertEquals(budgetBefore + 350.0, city.getBudget(), 0.0001);
    }

    @Test
    void demolishingEmptyCellOrOutOfBoundsIsRejectedWithoutSideEffects() {
        GameController controller = new GameController();
        City city = controller.getCity();
        city.applyTickResults(0, 0, 0, 0, 300.0);

        assertThrows(IllegalStateException.class, () -> controller.removeBuilding(3, 3));
        assertThrows(IllegalArgumentException.class, () -> controller.removeBuilding(-1, 0));

        assertEquals(300.0, city.getBudget(), 0.0001);
        assertTrue(city.getEvents().isEmpty());
    }

    @Test
    void legacyRemoveBuildingPreservesCoverageWithoutRefundAndLogsLegacyEvent() {
        City city = new City();
        Road road1 = new Road("R1", 50, 0.5, 0.0);
        Road road2 = new Road("R2", 50, 0.5, 0.0);
        PowerPlant plant = new PowerPlant("P1", 500, 10.0, 8.0, 100.0, 3);
        House house = new House("H1", 100, 2.0, 1.0, 50);

        city.placeBuilding(road1, 0, 0);
        city.placeBuilding(road2, 1, 0);
        city.placeBuilding(plant, 0, 1);
        city.placeBuilding(house, 1, 1);
        assertTrue(house.hasEnergy());

        int eventsBeforeRemoval = city.getEvents().size();
        assertEquals(4, eventsBeforeRemoval);

        Building removed = city.removeBuilding(0, 1);

        assertSame(plant, removed);
        assertFalse(house.hasEnergy());
        assertEquals(0.0, city.getBudget(), 0.0001);
        assertEquals(5, city.getEvents().size());

        GameEvent removalEvent = city.getEvents().get(eventsBeforeRemoval);
        assertEquals(0, removalEvent.tick());
        assertEquals(EventCategory.CONSTRUCTION, removalEvent.category());
        assertEquals("Demolizione: PowerPlant (P1) in (0, 1)", removalEvent.message());
    }
}