package com.citylogic.model.core;

import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.core.services.EnergyCoverageManager;
import java.util.ArrayList;
import java.util.List;

/**
 * Mappa logica bidimensionale della città.
 * Principi GRASP:
 * - Creator: istanzia e inizializza tutte le Cell della griglia.
 * - Information Expert: valida i confini, l'occupazione delle celle, la topologia stradale e la copertura energetica.
 */
public class CityGrid {
    public static final int DEFAULT_WIDTH = 20;
    public static final int DEFAULT_HEIGHT = 20;

    private int width;
    private int height;
    private Cell[][] cells;
    private final EnergyCoverageManager energyCoverageManager = new EnergyCoverageManager();

    /**
     * Crea la griglia MVP di default con dimensioni 20x20 e tutte le celle vuote.
     */
    public CityGrid() {
        this(DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }

    /**
     * Crea una griglia di dimensioni personalizzate con tutte le celle inizialmente vuote.
     */
    public CityGrid(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException(
                "Grid dimensions must be positive: " + width + "x" + height
            );
        }
        this.width = width;
        this.height = height;
        this.cells = new Cell[width][height];

        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                this.cells[x][y] = new Cell(x, y);
            }
        }
    }

    public boolean isInside(int x, int y) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }

    public boolean isInside(Position position) {
        if (position == null) {
            return false;
        }
        return isInside(position.x(), position.y());
    }

    public Cell getCell(int x, int y) {
        if (!isInside(x, y)) {
            throw new IllegalArgumentException(
                "Invalid coordinates (" + x + ", " + y + ") for grid " + width + "x" + height
            );
        }
        return cells[x][y];
    }

    public Cell getCell(Position position) {
        if (position == null) {
            throw new IllegalArgumentException("Position cannot be null");
        }
        return getCell(position.x(), position.y());
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean canBuild(Building b, int x, int y) {
        if (b == null || !isInside(x, y) || getCell(x, y).isOccupied()) {
            return false;
        }
        if (b instanceof Road) {
            return canBuildRoad(x, y);
        }
        if (!hasAdjacentRoad(x, y)) {
            return false;
        }
        return energyCoverageManager.canSupply(this, b, x, y);
    }

    public void placeBuilding(Building b, int x, int y) {
        if (b == null) {
            throw new IllegalArgumentException("Building cannot be null");
        }
        Cell cell = getCell(x, y);
        if (cell.isOccupied()) {
            throw new IllegalStateException("Cell (" + x + ", " + y + ") is already occupied");
        }
        if (b instanceof Road && !canBuildRoad(x, y)) {
            if (!hasAnyRoad()) {
                throw new IllegalStateException(
                        "La prima strada deve essere posizionata sul bordo esterno della griglia");
            }
            throw new IllegalStateException(
                    "Ogni nuova strada deve essere adiacente a una strada esistente");
        }
        if (!(b instanceof Road) && !hasAdjacentRoad(x, y)) {
            throw new IllegalStateException(
                    "Ogni edificio deve essere adiacente ortogonalmente ad almeno una strada");
        }
        if (!energyCoverageManager.canSupply(this, b, x, y)) {
            throw new IllegalStateException(
                    "Copertura energetica o capacità della centrale elettrica insufficiente");
        }
        cell.setBuilding(b);
    }

    /** Verifica se è possibile posizionare una strada in (x, y) rispettando perimetro e connettività. */
    public boolean canBuildRoad(int x, int y) {
        if (!isInside(x, y) || getCell(x, y).isOccupied()) {
            return false;
        }
        if (!hasAnyRoad()) {
            return isBorder(x, y);
        }
        return hasAdjacentRoad(x, y);
    }

    /** Restituisce true se (x, y) appartiene al perimetro esterno della griglia. */
    public boolean isBorder(int x, int y) {
        return isInside(x, y)
                && (x == 0 || x == width - 1 || y == 0 || y == height - 1);
    }

    /** Restituisce true se sulla griglia è già presente almeno una strada. */
    public boolean hasAnyRoad() {
        for (int x = 0; x < width; x++) {
            for (int y = 0; y < height; y++) {
                if (cells[x][y].getBuilding() instanceof Road) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Restituisce true se almeno una cella ortogonalmente adiacente contiene una Road. */
    public boolean hasAdjacentRoad(int x, int y) {
        for (Cell neighbor : getNeighbors(x, y)) {
            if (neighbor.getBuilding() instanceof Road) {
                return true;
            }
        }
        return false;
    }

public boolean canRemoveBuild(Building b, int x, int y) {
        if (b == null || !isInside(x, y)) {
            return false;
        }
        return getCell(x, y).getBuilding() == b;
    }

    public void removeBuilding(Building b, int x, int y) {
        Cell cell = getCell(x, y);
        if (b == null || cell.getBuilding() != b) {
            throw new IllegalStateException(
                    "Building not found at (" + x + ", " + y + ")");
        }
        cell.clearBuilding();
    }

    /** Restituisce le celle ortogonalmente adiacenti (Nord, Sud, Est, Ovest) dentro i confini della griglia. */
    public List<Cell> getNeighbors(int x, int y) {
        getCell(x, y);

        List<Cell> neighbors = new ArrayList<>(4);
        int[][] deltas = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int[] d : deltas) {
            int nx = x + d[0];
            int ny = y + d[1];
            if (isInside(nx, ny)) {
                neighbors.add(cells[nx][ny]);
            }
        }
        return neighbors;
    }
}