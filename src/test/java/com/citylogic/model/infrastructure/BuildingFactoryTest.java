package com.citylogic.model.infrastructure;

import com.citylogic.model.GameController;
import com.citylogic.model.core.Building;
import com.citylogic.model.core.City;
import com.citylogic.model.core.buildings.FactoryBuilding;
import com.citylogic.model.core.buildings.House;
import com.citylogic.model.core.buildings.Park;
import com.citylogic.model.core.buildings.PowerPlant;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.core.buildings.Shop;
import com.citylogic.model.observer.MetricType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BuildingFactoryTest {

    @Test
    void createReturnsExpectedPolymorphicSubtypeForEachBuildingType() {
        BuildingFactory factory = new BuildingFactory();

        Building house = factory.create(BuildingType.HOUSE);
        Building industrial = factory.create(BuildingType.FACTORY);
        Building shop = factory.create(BuildingType.SHOP);
        Building plant = factory.create(BuildingType.POWER_PLANT);
        Building park = factory.create(BuildingType.PARK);
        Building road = factory.create(BuildingType.ROAD);

        assertInstanceOf(House.class, house);
        assertInstanceOf(FactoryBuilding.class, industrial);
        assertInstanceOf(Shop.class, shop);
        assertInstanceOf(PowerPlant.class, plant);
        assertInstanceOf(Park.class, park);
        assertInstanceOf(Road.class, road);

        for (Building entity : new Building[]{house, industrial, shop, plant, park, road}) {
            assertNotNull(entity.getId());
            assertFalse(entity.getId().isBlank());
            assertTrue(entity.getCost() > 0);
            assertTrue(entity.getMaintenance() >= 0);
            assertTrue(entity.getPollutionProduced() >= 0);
        }
    }

    @Test
    void createRejectsNullBuildingType() {
        BuildingFactory factory = new BuildingFactory();

        assertThrows(
                IllegalArgumentException.class,
                () -> factory.create(null)
        );
    }

    @Test
    void roadPlacementAndTickExecutionWorkPolymorphically() {
        GameController controller = new GameController();
        City city = controller.getCity();
        city.getCityState().update(MetricType.HAPPINESS, 50);
        city.applyTickResults(0, 50, 0, 0, 200);

        controller.buildBuilding(BuildingType.ROAD, 4, 4);

        Building placed = city.getCityGrid().getCell(4, 4).getBuilding();
        assertInstanceOf(Road.class, placed);
        assertEquals(150, city.getBudget(), 0.0001);

        assertDoesNotThrow(controller::nextTick);
    }
}