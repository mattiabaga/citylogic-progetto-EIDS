package com.citylogic.model.core;

import com.citylogic.model.core.buildings.FactoryBuilding;
import com.citylogic.model.core.buildings.House;
import com.citylogic.model.core.buildings.Park;
import com.citylogic.model.core.buildings.PowerPlant;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.core.buildings.Shop;
import com.citylogic.model.core.services.EnergyCoverageManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EnergyCoverageValidationTest {

    private City createCityWithBudget(double budget) {
        City city = new City();
        if (budget > 0) {
            city.applyTickResults(0, 0, 0, 0, budget);
        }
        return city;
    }

    @Test
    void zonesAreRejectedWithoutPowerPlantOrOutsideCoverageRadius() {
        City city = createCityWithBudget(3000);
        // Strada continua lungo il bordo superiore da x = 0 a x = 6
        for (int x = 0; x <= 6; x++) {
            city.constructBuilding(new Road("R" + x, 50, 0.5, 0.0), x, 0);
        }

        // 1. Nessuna centrale elettrica presente -> tutte e 3 le zone rifiutate senza scalare budget
        double budgetBeforeZones = city.getBudget();
        assertThrows(IllegalStateException.class,
                () -> city.constructBuilding(new House("H0", 100, 2.0, 1.0, 50), 1, 1));
        assertThrows(IllegalStateException.class,
                () -> city.constructBuilding(new Shop("S0", 150, 2.5, 1.5, 40.0), 2, 1));
        assertThrows(IllegalStateException.class,
                () -> city.constructBuilding(new FactoryBuilding("F0", 200, 5.0, 4.0, 20, 100.0), 3, 1));
        assertEquals(budgetBeforeZones, city.getBudget(), 0.0001);

        // 2. Centrale in (0, 1) con raggio 2 -> copre fino a x = 2, ma NON x = 4
        city.constructBuilding(new PowerPlant("P1", 500, 10.0, 8.0, 100.0, 2), 0, 1);
        double budgetAfterPlant = city.getBudget();

        assertFalse(city.getCityGrid().canBuild(new House("H_FAR", 100, 2.0, 1.0, 50), 4, 1));
        assertThrows(IllegalStateException.class,
                () -> city.constructBuilding(new House("H_FAR", 100, 2.0, 1.0, 50), 4, 1));
        assertEquals(budgetAfterPlant, city.getBudget(), 0.0001);
    }

    @Test
    void residualCapacityIsTrackedAndBlocksZonesWhenExhausted() {
        City city = createCityWithBudget(3000);
        EnergyCoverageManager coverageManager = new EnergyCoverageManager();

        for (int x = 0; x <= 5; x++) {
            city.constructBuilding(new Road("R" + x, 50, 0.5, 0.0), x, 0);
        }

        // Centrale con produzione = 40.0 e raggio = 4 in (0, 1)
        city.constructBuilding(new PowerPlant("P1", 500, 10.0, 8.0, 40.0, 4), 0, 1);
        assertEquals(40.0, coverageManager.getRemainingCapacity(city.getCityGrid(), 0, 1), 0.0001);

        // Fabbrica (consumo 25.0) -> accettata, capacità residua = 15.0
        FactoryBuilding factory = new FactoryBuilding("F1", 200, 5.0, 4.0, 20, 100.0);
        city.constructBuilding(factory, 1, 1);
        assertEquals(15.0, coverageManager.getRemainingCapacity(city.getCityGrid(), 0, 1), 0.0001);

        // Negozio (consumo 15.0) -> accettato, capacità residua = 0.0
        Shop shop = new Shop("S1", 150, 2.5, 1.5, 40.0);
        city.constructBuilding(shop, 2, 1);
        assertEquals(0.0, coverageManager.getRemainingCapacity(city.getCityGrid(), 0, 1), 0.0001);

        // Ulteriore Casa (consumo 10.0) entro il raggio -> rifiutata perché capacità residua = 0.0
        double budgetAtFullLoad = city.getBudget();
        House extraHouse = new House("H1", 100, 2.0, 1.0, 50);
        assertFalse(city.getCityGrid().canBuild(extraHouse, 3, 1));
        assertThrows(IllegalStateException.class,
                () -> city.constructBuilding(extraHouse, 3, 1));
        assertTrue(city.getCityGrid().getCell(3, 1).isEmpty());
        assertEquals(budgetAtFullLoad, city.getBudget(), 0.0001);

        // Parco (consumo 0.0) -> consentito anche con capacità elettrica residua pari a zero
        Park park = new Park("PK1", 80, 1.0, 0.5, 10.0);
        city.constructBuilding(park, 3, 1);
        assertSame(park, city.getCityGrid().getCell(3, 1).getBuilding());
    }
}