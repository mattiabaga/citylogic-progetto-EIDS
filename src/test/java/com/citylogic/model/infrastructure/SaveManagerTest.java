package com.citylogic.model.infrastructure;

import com.citylogic.model.core.City;
import com.citylogic.model.core.TerrainType;
import com.citylogic.model.core.buildings.FactoryBuilding;
import com.citylogic.model.core.buildings.House;
import com.citylogic.model.core.buildings.Park;
import com.citylogic.model.core.buildings.PowerPlant;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.core.buildings.Shop;
import com.citylogic.model.core.policies.PolicyType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SaveManagerTest {

    @TempDir
    Path temporaryDirectory;

    @Test
    void createsTimestampedJsonPathAndSanitizesSaveName() {
        Path savesDirectory = temporaryDirectory.resolve("saves");
        LocalDateTime timestamp = LocalDateTime.of(2026, 12, 27, 17, 25, 4, 120_000_000);

        Path savePath = SaveManager.createSavePath(
                "My/City", savesDirectory, timestamp);

        assertEquals(savesDirectory.resolve("My_City_20261227_172504_120.json"), savePath);
    }

    @Test
    void writesCityStateAndPlacedBuildingsAsJson() throws Exception {
        City city = new City();
        city.constructBuilding(new Road("ROAD-\"1", 50, 0.5, 0), 0, 0);
        city.applyTickResults(12, 75, 4, 0, 250);
        Path savePath = temporaryDirectory.resolve("saves/city.json");

        new SaveManager().save(city, savePath.toString());

        String json = Files.readString(savePath);
        assertTrue(json.startsWith("{"));
        assertTrue(json.trim().endsWith("}"));
        assertTrue(json.contains("\"schemaVersion\": 1"));
        assertTrue(json.contains("\"budget\": 1000200.0"));
        assertTrue(json.contains("\"tick\": 1"));
        assertTrue(json.contains("\"population\": 12"));
        assertTrue(json.contains("\"pollution\": 4.0"));
        assertTrue(json.contains("\"x\": 0, \"y\": 0"));
        assertTrue(json.contains("\"type\": \"ROAD\""));
        assertTrue(json.contains("\"id\": \"ROAD-\\\"1\""));
    }

    @Test
    void rejectsBlankSaveName() {
        assertThrows(IllegalArgumentException.class, () ->
                SaveManager.createSavePath("   ", temporaryDirectory, LocalDateTime.now()));
    }

    @Test
    void listsJsonSavesByTimestampFromNewestToOldest() throws Exception {
        Path savesDirectory = temporaryDirectory.resolve("saves");
        Files.createDirectories(savesDirectory);
        Path olderSave = savesDirectory.resolve("Old_City_20250101_000000_000.json");
        Path newerSave = savesDirectory.resolve("New_City_20261227_173457_093.json");
        Files.writeString(olderSave, "{}");
        Files.writeString(newerSave, "{}");
        Files.writeString(savesDirectory.resolve("notes.txt"), "not a save");

        List<SaveManager.SaveEntry> saves = new SaveManager().listSaves(savesDirectory);

        assertEquals(List.of("New_City", "Old_City"),
                saves.stream().map(SaveManager.SaveEntry::name).toList());
        assertEquals(LocalDateTime.of(2026, 12, 27, 17, 34, 57, 93_000_000),
                saves.get(0).timestamp());
        assertEquals(newerSave, saves.get(0).path());
    }

    @Test
    void loadsCityStateAndEveryBuildingTypeFromJson() throws Exception {
        City city = new City();
        city.getCityGrid().getCell(0, 0).setBuilding(new Road("ROAD-1", 50, 0.5, 0));
        city.getCityGrid().getCell(0, 1).setBuilding(
                new PowerPlant("PLANT-2", 500, 10, 8, 100, 3));
        city.getCityGrid().getCell(1, 0).setBuilding(
                new House("HOUSE-3", 100, 2, 1, 60));
        city.getCityGrid().getCell(1, 1).setBuilding(
                new FactoryBuilding("FACTORY-4", 200, 5, 4, 20, 100));
        city.getCityGrid().getCell(2, 1).setBuilding(
                new Shop("SHOP-5", 150, 2.5, 1.5, 40));
        city.getCityGrid().getCell(2, 2).setBuilding(
                new Park("PARK-6", 80, 1, 0.5, 10));
        city.getCityGrid().getCell(0, 1).setTerrainType(TerrainType.FOREST);
        city.getCityGrid().getCell(0, 1).setAccessible(true);
        city.applyTickResults(42, 75, 9, 0, 123);
        Path savePath = temporaryDirectory.resolve("saves/city.json");
        SaveManager saveManager = new SaveManager();
        saveManager.save(city, savePath.toString());

        City loaded = saveManager.load(savePath);

        assertEquals(city.getName(), loaded.getName());
        assertEquals(city.getBudget(), loaded.getBudget());
        assertEquals(city.getTick(), loaded.getTick());
        assertEquals(42, loaded.getCityState().getPopulation());
        assertEquals(75, loaded.getCityState().getHappiness());
        assertEquals(9, loaded.getCityState().getPollution());
        assertEquals(100, loaded.getCityState().getPowerSupply());
        assertEquals(50, loaded.getCityState().getPowerDemand());
        assertEquals(TerrainType.FOREST, loaded.getCityGrid().getCell(0, 1).getTerrainType());
        assertTrue(loaded.getCityGrid().getCell(0, 1).isAccessible());
        assertInstanceOf(Road.class, loaded.getCityGrid().getCell(0, 0).getBuilding());
        assertInstanceOf(PowerPlant.class, loaded.getCityGrid().getCell(0, 1).getBuilding());
        assertInstanceOf(House.class, loaded.getCityGrid().getCell(1, 0).getBuilding());
        assertInstanceOf(FactoryBuilding.class, loaded.getCityGrid().getCell(1, 1).getBuilding());
        assertInstanceOf(Shop.class, loaded.getCityGrid().getCell(2, 1).getBuilding());
        assertInstanceOf(Park.class, loaded.getCityGrid().getCell(2, 2).getBuilding());
        assertTrue(((House) loaded.getCityGrid().getCell(1, 0).getBuilding()).hasEnergy());
        assertEquals(60, ((House) loaded.getCityGrid().getCell(1, 0).getBuilding()).getCapacity());
        assertEquals(100, ((PowerPlant) loaded.getCityGrid().getCell(0, 1).getBuilding())
                .getEnergyProduced());
        assertEquals(20, ((FactoryBuilding) loaded.getCityGrid().getCell(1, 1).getBuilding())
                .getWorkerNeeded());
        assertEquals(100, ((FactoryBuilding) loaded.getCityGrid().getCell(1, 1).getBuilding())
                .getProduction());
        assertEquals(40, ((Shop) loaded.getCityGrid().getCell(2, 1).getBuilding())
                .getIncomeBonus());
        assertEquals(10, ((Park) loaded.getCityGrid().getCell(2, 2).getBuilding())
                .getPollutionReduction());
    }

    @Test
    void rejectsUnsupportedSaveSchemaVersion() throws Exception {
        Path savePath = temporaryDirectory.resolve("unsupported.json");
        Files.writeString(savePath, "{\"schemaVersion\":2}");

        assertThrows(java.io.IOException.class, () -> new SaveManager().load(savePath));
    }

    @Test
    void savesAndRestoresSelectedPolicy() throws Exception {
        City city = new City();
        city.getPolicyManager().setPolicyType(PolicyType.GREEN);
        Path savePath = temporaryDirectory.resolve("policy.json");
        SaveManager saveManager = new SaveManager();

        saveManager.save(city, savePath.toString());

        assertTrue(Files.readString(savePath).contains("\"policy\": \"GREEN\""));
        assertEquals(PolicyType.GREEN, saveManager.load(savePath)
                .getPolicyManager().getPolicyType());
    }

    @Test
    void defaultsToNoPolicyWhenLoadingOlderSave() throws Exception {
        City city = new City();
        Path savePath = temporaryDirectory.resolve("older.json");
        SaveManager saveManager = new SaveManager();
        saveManager.save(city, savePath.toString());
        String json = Files.readString(savePath).replace("    \"policy\": \"NONE\",\n", "");
        Files.writeString(savePath, json);

        assertEquals(PolicyType.NONE, saveManager.load(savePath)
                .getPolicyManager().getPolicyType());
    }
}
