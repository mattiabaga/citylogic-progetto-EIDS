package com.citylogic.model.core;

import com.citylogic.model.core.buildings.Road;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RoadPlacementValidationTest {

    private City createCityWithBudget(double budget) {
        City city = new City();
        if (budget > 0) {
            city.applyTickResults(0, 0, 0, 0, budget);
        }
        return city;
    }

    @Test
    void firstRoadIsRejectedInsideGridWithoutChargingBudget() {
        City city = createCityWithBudget(500);
        Road road = new Road("R1", 50, 0.5, 0.0);

        assertFalse(city.getCityGrid().canBuild(road, 5, 5));
        assertThrows(
                IllegalStateException.class,
                () -> city.constructBuilding(road, 5, 5)
        );

        assertTrue(city.getCityGrid().getCell(5, 5).isEmpty());
        assertEquals(500, city.getBudget(), 0.0001);
    }

    @Test
    void firstRoadIsAcceptedOnAnyOuterBorderEdge() {
        City city = createCityWithBudget(500);
        Road firstRoad = new Road("R1", 50, 0.5, 0.0);

        assertTrue(city.getCityGrid().canBuild(firstRoad, 0, 10));
        city.constructBuilding(firstRoad, 0, 10);

        assertSame(firstRoad, city.getCityGrid().getCell(0, 10).getBuilding());
        assertEquals(450, city.getBudget(), 0.0001);
    }

    @Test
    void subsequentRoadMustBeOrthogonallyAdjacentToExistingRoad() {
        City city = createCityWithBudget(500);
        city.constructBuilding(new Road("R1", 50, 0.5, 0.0), 0, 10);

        // Cella diagonale (1, 11) non adiacente ortogonalmente -> rifiutata
        Road diagonalRoad = new Road("R2", 50, 0.5, 0.0);
        assertFalse(city.getCityGrid().canBuild(diagonalRoad, 1, 11));
        assertThrows(
                IllegalStateException.class,
                () -> city.constructBuilding(diagonalRoad, 1, 11)
        );
        assertEquals(450, city.getBudget(), 0.0001);

        // Cella su un altro punto del bordo ma scollegata (19, 10) -> rifiutata
        Road disconnectedBorderRoad = new Road("R3", 50, 0.5, 0.0);
        assertFalse(city.getCityGrid().canBuild(disconnectedBorderRoad, 19, 10));
        assertThrows(
                IllegalStateException.class,
                () -> city.constructBuilding(disconnectedBorderRoad, 19, 10)
        );
        assertEquals(450, city.getBudget(), 0.0001);

        // Cella interna adiacente ortogonalmente (1, 10) -> accettata
        Road connectedRoad = new Road("R4", 50, 0.5, 0.0);
        assertTrue(city.getCityGrid().canBuild(connectedRoad, 1, 10));
        city.constructBuilding(connectedRoad, 1, 10);

        assertSame(connectedRoad, city.getCityGrid().getCell(1, 10).getBuilding());
        assertEquals(400, city.getBudget(), 0.0001);
    }
}