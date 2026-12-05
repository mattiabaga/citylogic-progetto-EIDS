package com.citylogic.model.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CityGridTest {

    @Test
    //Testa la dim della griglia
    void defaultGridHas20x20Dimensions() {
        CityGrid grid = new CityGrid();

        assertEquals(20, grid.getWidth());
        assertEquals(20, grid.getHeight());
    }

    @Test
    void allCellsInNewGridAreAddressableAndEmpty() {
        CityGrid grid = new CityGrid();

        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                assertTrue(grid.isInside(x, y));

                Cell cell = grid.getCell(x, y);
                assertNotNull(cell);
                assertEquals(x, cell.getX());
                assertEquals(y, cell.getY());
                assertEquals(new Position(x, y), cell.getPosition());
                assertTrue(cell.isEmpty());
                assertFalse(cell.isOccupied());
                assertNull(cell.getBuilding());
                assertEquals(TerrainType.FLAT, cell.getTerrainType());
            }
        }
    }

    @Test
    void getCellByPositionMatchesCoordinateLookup() {
        CityGrid grid = new CityGrid();
        Position corner = new Position(19, 19);

        assertTrue(grid.isInside(corner));
        assertSame(grid.getCell(19, 19), grid.getCell(corner));
    }

    @Test
    //testa come la griglia si comporta a input impossibili
    void outOfBoundsAndNullCoordinatesAreRejected() {
        CityGrid grid = new CityGrid();

        assertFalse(grid.isInside(-1, 0));
        assertFalse(grid.isInside(0, -1));
        assertFalse(grid.isInside(20, 0));
        assertFalse(grid.isInside(0, 20));
        assertFalse(grid.isInside(null));

        assertThrows(IllegalArgumentException.class, () -> grid.getCell(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> grid.getCell(0, -1));
        assertThrows(IllegalArgumentException.class, () -> grid.getCell(20, 0));
        assertThrows(IllegalArgumentException.class, () -> grid.getCell(0, 20));
        assertThrows(IllegalArgumentException.class, () -> grid.getCell(null));
    }

    @Test
    //testa griglie impossibili
    void nonPositiveDimensionsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CityGrid(0, 20));
        assertThrows(IllegalArgumentException.class, () -> new CityGrid(20, 0));
        assertThrows(IllegalArgumentException.class, () -> new CityGrid(-4, 10));
    }

    @Test
 void canBuildAndPlaceBuildingSucceedOnlyOnEmptyValidCells() {
     CityGrid grid = new CityGrid();
     Building road = new com.citylogic.model.core.buildings.Road("R1", 50, 0.5, 0.0);
     Building plant = new com.citylogic.model.core.buildings.PowerPlant("P1", 500, 10.0, 8.0, 100.0, 3);
     Building house1 = new com.citylogic.model.core.buildings.House("H1", 100, 1.0, 0.0, 20);
     Building house2 = new com.citylogic.model.core.buildings.House("H2", 100, 1.0, 0.0, 20);

     // Senza strada e centrale adiacenti non è consentito costruire case
     assertFalse(grid.canBuild(house1, 1, 5));

     grid.placeBuilding(road, 0, 5);
     grid.placeBuilding(plant, 0, 4);
     assertTrue(grid.canBuild(house1, 1, 5));
     grid.placeBuilding(house1, 1, 5);

     assertFalse(grid.getCell(1, 5).isEmpty());
     assertFalse(grid.canBuild(house2, 1, 5));
     assertThrows(IllegalStateException.class, () -> grid.placeBuilding(house2, 1, 5));
     assertFalse(grid.canBuild(house2, -1, 0));
     assertFalse(grid.canBuild(null, 0, 0));
 }
}