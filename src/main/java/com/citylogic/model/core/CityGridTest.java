package com.citylogic.model.core;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CityGridTest {

    @Test 
    //Verifica che le AC1 siano verificate
    void defaultGridHas20x20Dimensions() {
        CityGrid grid = new CityGrid();

        assertEquals(20, grid.getWidth());
        assertEquals(20, grid.getHeight());
    }

    @Test
    //verifica le AC2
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
    //Controlla che le funzioni in interi si comportino coe quelle in Position
    void getCellByPositionMatchesCoordinateLookup() {
        CityGrid grid = new CityGrid();
        Position corner = new Position(19, 19);

        assertTrue(grid.isInside(corner));
        assertSame(grid.getCell(19, 19), grid.getCell(corner));
    }

    @Test
    //testa input invalidi per vedere come si comporta CityGrid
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
    //tetsa input invaldii per vedere se è possibile creare griglie impossibili
    void nonPositiveDimensionsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new CityGrid(0, 20));
        assertThrows(IllegalArgumentException.class, () -> new CityGrid(20, 0));
        assertThrows(IllegalArgumentException.class, () -> new CityGrid(-4, 10));
    }
}