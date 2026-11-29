package com.citylogic.model.core;

/**
 * Value Object immutabile che rappresenta una coppia di coordinate (x, y)
 * nella griglia logica della città.
 */
public record Position(int x, int y) {

    /**
     * Verifica se la posizione rientra nei limiti [0, width) x [0, height).
     */
    public boolean isWithin(int width, int height) {
        return x >= 0 && x < width && y >= 0 && y < height;
    }
}