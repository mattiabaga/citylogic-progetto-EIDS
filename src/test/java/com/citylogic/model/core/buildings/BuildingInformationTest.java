package com.citylogic.model.core.buildings;

import com.citylogic.model.core.Building;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test unitari per SCRUM-151, AC1:
 * ogni tipo concreto espone le proprie informazioni tramite il metodo
 * polimorfico Building.getInformation().
 */
class BuildingInformationTest {

    @Test
    void everyConcreteBuildingExposesTheCommonInformation() {
        List<Building> buildings = List.of(
                new House("H1", 100, 5.0, 2.0, 10),
                new Shop("S1", 200, 8.0, 3.0, 25.0),
                new FactoryBuilding("F1", 300, 12.0, 9.0, 5, 80.0),
                new PowerPlant("P1", 400, 15.0, 20.0, 100.0, 4),
                new Park("PA1", 50, 1.0, 0.0, 7.5),
                new Road("R1", 10, 0.0, 0.0)
        );

        for (Building building : buildings) {
            Map<String, String> information = building.getInformation();

            assertEquals(building.getId(), information.get("ID"));
            assertEquals(building.getCost() + " crediti", information.get("Costo"));
            assertEquals(building.getMaintenance() + " crediti/tick",
                    information.get("Manutenzione"));
            assertEquals(String.valueOf(building.getPollutionProduced()),
                    information.get("Inquinamento prodotto"));
        }
    }

    @Test
    void eachConcreteBuildingAddsItsOwnSpecificInformationPolymorphically() {
        Building house = new House("H1", 100, 5.0, 2.0, 10);
        Building shop = new Shop("S1", 200, 8.0, 3.0, 25.0);
        Building factory = new FactoryBuilding("F1", 300, 12.0, 9.0, 5, 80.0);
        Building powerPlant = new PowerPlant("P1", 400, 15.0, 20.0, 100.0, 4);
        Building park = new Park("PA1", 50, 1.0, 0.0, 7.5);
        Building road = new Road("R1", 10, 0.0, 0.0);

        assertEquals("10", house.getInformation().get("Capacità massima"));
        assertEquals("Assente", house.getInformation().get("Copertura energetica"));

        assertEquals("25.0", shop.getInformation().get("Bonus ricavi"));

        assertEquals("5", factory.getInformation().get("Lavoratori necessari"));
        assertEquals("80.0", factory.getInformation().get("Produzione nominale"));

        assertEquals("100.0",
                powerPlant.getInformation().get("Produzione energia configurata"));
        assertEquals("4", powerPlant.getInformation().get("Raggio di copertura"));

        assertEquals("7.5", park.getInformation().get("Riduzione inquinamento"));

        // Road eredita il comportamento comune senza aggiungere parametri specifici.
        assertFalse(road.getInformation().containsKey("Capacità massima"));
        assertFalse(road.getInformation().containsKey("Bonus ricavi"));
    }

    @Test
    void informationMapIsReadOnly() {
        Building building = new Shop("S1", 200, 8.0, 3.0, 25.0);
        Map<String, String> information = building.getInformation();

        assertThrows(UnsupportedOperationException.class,
                () -> information.put("Valore non previsto", "123"));
    }
}
