package com.citylogic.model.core;

import java.util.Objects;

public class Cell {
    private int x;
    private int y;
    private Position position;
    private Building building;
    private TerrainType terrain;
    private boolean accessible;

    /**
     * Costruttore di default mantenuto per retrocompatibilità con test/stub esistenti.
     */
    public Cell() {
        this(0, 0, TerrainType.FLAT);
    }

    /**
     * Crea una cella vuota alle coordinate specificate con terreno piano di default.
     */
    public Cell(int x, int y) {
        this(x, y, TerrainType.FLAT);
    }

    /**
     * Crea una cella vuota usando un Value Object Position.
     */
    public Cell(Position position, TerrainType terrain) {
        Objects.requireNonNull(position, "Position cannot be null");
        this.x = position.x();
        this.y = position.y();
        this.position = position;
        this.terrain = Objects.requireNonNull(terrain, "TerrainType cannot be null");
        this.building = null;
        this.accessible = false;
    }

    public Cell(int x, int y, TerrainType terrain) {
        this(new Position(x, y), terrain);
    }

    /** @return true se la cella non contiene alcun edificio (AC2). */
    public boolean isEmpty() {
        return building == null;
    }

    public boolean isOccupied() {
        return building != null;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public Position getPosition() {
        if (position == null || position.x() != x || position.y() != y) {
            position = new Position(x, y);
        }
        return position;
    }

    public Building getBuilding() {
        return building;
    }

    public TerrainType getTerrainType() {
        return terrain;
    }

    public boolean isAccessible() {
        return accessible;
    }

    public boolean getAceessible() {
        return accessible;
    }

    public void setTerrainType(TerrainType terrain) {
        this.terrain = Objects.requireNonNull(terrain, "TerrainType cannot be null");
    }

    public void setAccessible(boolean accessible) {
        this.accessible = accessible;
    }

    public void setBuilding(Building building) {
        this.building = building;
    }

    public void clearBuilding() {
        this.building = null;
    }
}