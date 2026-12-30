package com.citylogic.model;

import com.citylogic.model.core.City;
import com.citylogic.model.core.buildings.House;
import com.citylogic.model.core.buildings.PowerPlant;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.infrastructure.BuildingType;
import com.citylogic.model.infrastructure.SaveManager;
import com.citylogic.model.core.policies.PolicyType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

class GameControllerTest {

    @TempDir
    Path temporaryDirectory;

    private City getCity(GameController controller)
            throws NoSuchFieldException, IllegalAccessException {

        Field cityField = GameController.class.getDeclaredField("city");
        cityField.setAccessible(true);

        return (City) cityField.get(controller);
    }

    @Test
    void constructorInitializesCityAndTickEngine() {
        GameController controller = new GameController();

        assertNotNull(controller);

        assertDoesNotThrow(controller::nextTick);
    }

    @Test
    void nextTickAdvancesCityTickByOne() throws Exception {
        GameController controller = new GameController();

        City city = getCity(controller);

        assertEquals(0, city.getTick());

        controller.nextTick();

        assertEquals(1, city.getTick());

        controller.nextTick();

        assertEquals(2, city.getTick());
    }

    @Test
    void loadRestoresCityAndRebuildsGameSystems() throws Exception {
        City savedCity = new City();
        savedCity.applyTickResults(0, 0, 0, 0, 1000);
        savedCity.constructBuilding(new Road("ROAD-40", 50, 0.5, 0), 0, 0);
        savedCity.constructBuilding(new Road("ROAD-41", 50, 0.5, 0), 0, 1);
        savedCity.constructBuilding(
                new PowerPlant("PLANT-42", 500, 10, 8, 100, 3), 1, 1);
        savedCity.constructBuilding(new House("HOUSE-43", 100, 2, 1, 50), 1, 0);
        savedCity.applyTickResults(12, 75, 4, 0, 250);
        Path savePath = temporaryDirectory.resolve("city.json");
        new SaveManager().save(savedCity, savePath.toString());

        GameController controller = new GameController();
        City previousCity = controller.getCity();
        controller.load(savePath.toString());

        assertNotSame(previousCity, controller.getCity());
        assertEquals(savedCity.getTick(), controller.getCity().getTick());
        assertEquals(savedCity.getBudget(), controller.getCity().getBudget());
        controller.buildBuilding(BuildingType.ROAD, 0, 2);
        assertEquals("ROAD-44", controller.getCity().getCityGrid()
                .getCell(0, 2).getBuilding().getId());
        controller.nextTick();
        assertEquals(savedCity.getTick() + 1, controller.getCity().getTick());
    }

    @Test
    void failedLoadLeavesCurrentCityUntouched() throws Exception {
        GameController controller = new GameController();
        City previousCity = controller.getCity();
        Path invalidSave = temporaryDirectory.resolve("invalid.json");
        Files.writeString(invalidSave, "{");

        assertThrows(java.io.IOException.class, () -> controller.load(invalidSave.toString()));
        assertSame(previousCity, controller.getCity());
    }

    @Test
    void policyCanBeSelectedAndDefaultsToNone() {
        GameController controller = new GameController();

        assertEquals(PolicyType.NONE, controller.getPolicyType());
        controller.setPolicyType(PolicyType.INDUSTRIAL_EXPANSION);
        assertEquals(PolicyType.INDUSTRIAL_EXPANSION, controller.getPolicyType());
        controller.setPolicyType(PolicyType.NONE);
        assertNull(controller.getCity().getPolicyManager().getPolicy());
    }
}