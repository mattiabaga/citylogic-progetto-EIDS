package com.citylogic.model.core;

import com.citylogic.model.core.buildings.Road;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CityEventLogTest {

    private City createCityWithBudget() {
        City city = new City();
        city.applyTickResults(0, 0, 0, 0, 1000);
        return city;
    }

    private Road createRoad() {
        return new Road("ROAD-1", 50, 0.5, 0.0);
    }

    @Test
    void successfulConstructionIsLogged() {
        City city = createCityWithBudget();

        city.constructBuilding(createRoad(), 0, 3);

        assertEquals(1, city.getEvents().size());

        GameEvent event = city.getEvents().get(0);

        assertEquals(city.getTick(), event.tick());
        assertEquals(EventCategory.CONSTRUCTION, event.category());
        assertEquals("Costruzione: Road (ROAD-1) in (0, 3)",
                event.message());
    }

    @Test
    void directBuildingPlacementIsLogged() {
        City city = new City();

        city.placeBuilding(createRoad(), 0, 3);

        assertEquals(1, city.getEvents().size());
        assertEquals(0, city.getEvents().get(0).tick());
    }

    @Test
    void successfulDemolitionIsLogged() {
        City city = createCityWithBudget();

        city.constructBuilding(createRoad(), 0, 3);
        city.removeBuilding(0, 3);

        assertEquals(2, city.getEvents().size());

        GameEvent event = city.getEvents().get(1);

        assertEquals(city.getTick(), event.tick());
        assertEquals(EventCategory.CONSTRUCTION, event.category());
        assertEquals("Demolizione: Road (ROAD-1) in (0, 3)",
                event.message());
    }

    @Test
    void insufficientBudgetDoesNotCreateEvent() {
        City city = new City();

        assertThrows(IllegalStateException.class, () ->
                city.constructBuilding(createRoad(), 0, 3));

        assertTrue(city.getEvents().isEmpty());
    }

    @Test
    void constructionOnOccupiedCellDoesNotCreateEvent() {
        City city = createCityWithBudget();

        city.constructBuilding(createRoad(), 0, 3);

        assertThrows(IllegalStateException.class, () ->
                city.constructBuilding(createRoad(), 0, 3));

        assertEquals(1, city.getEvents().size());
    }

    @Test
    void demolitionOfEmptyCellDoesNotCreateEvent() {
        City city = new City();

        assertThrows(IllegalStateException.class, () ->
                city.removeBuilding(0, 3));

        assertTrue(city.getEvents().isEmpty());
    }

    @Test
    void observersReceiveUpdatedEventHistory() {
        City city = createCityWithBudget();
        List<Integer> eventCounts = new ArrayList<>();

        city.addObserver(updatedCity ->
                eventCounts.add(updatedCity.getEvents().size()));

        city.constructBuilding(createRoad(), 0, 3);
        city.removeBuilding(0, 3);

        assertEquals(List.of(1, 2), eventCounts);
    }
}