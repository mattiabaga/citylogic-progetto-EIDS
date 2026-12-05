package com.citylogic.model.core;

import com.citylogic.model.core.buildings.FactoryBuilding;
import com.citylogic.model.core.buildings.House;
import com.citylogic.model.core.buildings.Park;
import com.citylogic.model.core.buildings.PowerPlant;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.core.buildings.Shop;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BuildingRoadAdjacencyTest {

    private City createCityWithBudget(double budget) {
        City city = new City();
        if (budget > 0) {
            city.applyTickResults(0, 0, 0, 0, budget);
        }
        return city;
    }

    @Test
    void nonRoadBuildingsAreRejectedWhenNotOrthogonallyAdjacentToRoad() {
        City city = createCityWithBudget(2000);
        // Piazza una strada sul bordo (0, 5) e una collegata in (1, 5)
        city.constructBuilding(new Road("R1", 50, 0.5, 0.0), 0, 5);
        city.constructBuilding(new Road("R2", 50, 0.5, 0.0), 1, 5);

        Building[] isolatedCandidates = {
                new House("H1", 100, 2.0, 1.0, 50),
                new FactoryBuilding("F1", 200, 5.0, 4.0, 20, 100.0),
                new Shop("S1", 150, 2.5, 1.5, 40.0),
                new PowerPlant("P1", 500, 10.0, 8.0, 100.0, 3),
                new Park("PK1", 80, 1.0, 0.5, 10.0)
        };

        // Cella (2, 6) è solo in diagonale rispetto a (1, 5), quindi non adiacente ortogonalmente
        for (Building candidate : isolatedCandidates) {
            assertFalse(city.getCityGrid().canBuild(candidate, 2, 6));
            assertThrows(
                    IllegalStateException.class,
                    () -> city.constructBuilding(candidate, 2, 6)
            );
            assertTrue(city.getCityGrid().getCell(2, 6).isEmpty());
        }

        // Il budget iniziale (2000 - 100 delle due strade = 1900) resta intatto
        assertEquals(1900, city.getBudget(), 0.0001);
    }

    @Test
 void nonRoadBuildingsAreAcceptedOnAllFourOrthogonalSidesOfRoad() {
     City city = createCityWithBudget(2500);
     // Strade dal bordo (0, 1) verso (1, 1) e (0, 2) per collegare centrale ed edifici
     city.constructBuilding(new Road("R1", 50, 0.5, 0.0), 0, 1);
     city.constructBuilding(new Road("R2", 50, 0.5, 0.0), 1, 1);
     city.constructBuilding(new Road("R3", 50, 0.5, 0.0), 0, 2);
     city.constructBuilding(new PowerPlant("P1", 500, 10.0, 8.0, 100.0, 4), 0, 3);

     // Nord (1, 0), Sud (1, 2), Est (2, 1) rispetto a (1, 1), e Ovest (0, 0) rispetto a (0, 1)
     House northHouse = new House("H1", 100, 2.0, 1.0, 50);
     Park southPark = new Park("PK1", 80, 1.0, 0.5, 10.0);
     Shop eastShop = new Shop("S1", 150, 2.5, 1.5, 40.0);
     FactoryBuilding westFactory = new FactoryBuilding("F1", 200, 5.0, 4.0, 20, 100.0);

     city.constructBuilding(northHouse, 1, 0);
     city.constructBuilding(southPark, 1, 2);
     city.constructBuilding(eastShop, 2, 1);
     city.constructBuilding(westFactory, 0, 0);

     assertSame(northHouse, city.getCityGrid().getCell(1, 0).getBuilding());
     assertSame(southPark, city.getCityGrid().getCell(1, 2).getBuilding());
     assertSame(eastShop, city.getCityGrid().getCell(2, 1).getBuilding());
     assertSame(westFactory, city.getCityGrid().getCell(0, 0).getBuilding());
     assertEquals(1320, city.getBudget(), 0.0001);
 }
}