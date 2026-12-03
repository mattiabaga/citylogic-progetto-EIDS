package com.citylogic.model.core;

import java.util.Collections;
import java.util.List;


public class CityGrid {
    public static final int DEFAULT_WIDTH = 20;
    public static final int DEFAULT_HEIGHT = 20;

    private int width;
    private int height;
    private Cell[][] cells;

    /**
     * Crea la griglia MVP di default con dimensioni 20x20 e tutte le celle vuote.
     */
    public CityGrid() {
        this(DEFAULT_WIDTH, DEFAULT_HEIGHT);
    }

    /**
     * Crea una griglia di dimensioni personalizzate con celle inizialmente vuote.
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

    // --- Metodi lasciati per le storie successive (SCRUM-104 / SCRUM-150) ---

    public boolean canBuild(Building b, int x, int y) {
        if (b == null || !isInside(x, y)) {
            return false;
        }
        return getCell(x, y).isEmpty();
    }

    public void placeBuilding(Building b, int x, int y) {
        if (b == null) {
            throw new IllegalArgumentException("Building cannot be null");
        }
        Cell cell = getCell(x, y);
        if (cell.isOccupied()) {
            throw new IllegalStateException(
                    "La cella (" + x + ", " + y + ") è già occupata");
        }
        cell.setBuilding(b);
    }

    public boolean canRemoveBuild(Building b, int x, int y) {
        return false;
    }

    public void removeBuilding(Building b, int x, int y) {
        // TODO (SCRUM-150)
    }

    public List<Cell> getNeighbors(int x, int y) {
        return Collections.emptyList();
    }
}