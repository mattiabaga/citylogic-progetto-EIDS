package com.citylogic.model.core.services;

import java.util.ArrayList;
import java.util.List;

import com.citylogic.model.core.Building;
import com.citylogic.model.core.Cell;
import com.citylogic.model.core.CityGrid;
import com.citylogic.model.core.buildings.FactoryBuilding;
import com.citylogic.model.core.buildings.House;
import com.citylogic.model.core.buildings.PowerPlant;
import com.citylogic.model.core.buildings.Shop;

public class EnergyCoverageManager {

    /** Restituisce true se l'edificio appartiene a una zona che richiede alimentazione elettrica. */
    public static boolean requiresPower(Building building) {
        return building instanceof House
                || building instanceof Shop
                || building instanceof FactoryBuilding;
    }

    /**
     * Verifica se esiste almeno una centrale elettrica entro il raggio di copertura
     * con capacità residua sufficiente per soddisfare la domanda di {@code building} in (x, y).
     */
    public boolean canSupply(CityGrid grid, Building building, int x, int y) {
        if (grid == null) {
            throw new IllegalArgumentException("CityGrid cannot be null");
        }
        if (building == null || !grid.isInside(x, y)) {
            return false;
        }
        if (!requiresPower(building)) {
            return true;
        }

        List<Cell> powerPlants = new ArrayList<>();
        List<Cell> consumerZones = new ArrayList<>();
        collectEntities(grid, powerPlants, consumerZones);

        if (powerPlants.isEmpty()) {
            return false;
        }

        double[] remainingCapacity = computeRemainingCapacities(powerPlants, consumerZones);
        double requiredEnergy = building.getEnergyConsumption();

        for (int i = 0; i < powerPlants.size(); i++) {
            Cell plantCell = powerPlants.get(i);
            PowerPlant plant = (PowerPlant) plantCell.getBuilding();
            if (isWithinRadius(plantCell, plant, x, y) && remainingCapacity[i] >= requiredEnergy) {
                return true;
            }
        }
        return false;
    }

    /** Restituisce la capacità energetica residua della centrale situata in (plantX, plantY). */
    public double getRemainingCapacity(CityGrid grid, int plantX, int plantY) {
        if (grid == null) {
            throw new IllegalArgumentException("CityGrid cannot be null");
        }
        List<Cell> powerPlants = new ArrayList<>();
        List<Cell> consumerZones = new ArrayList<>();
        collectEntities(grid, powerPlants, consumerZones);

        double[] remainingCapacity = computeRemainingCapacities(powerPlants, consumerZones);
        for (int i = 0; i < powerPlants.size(); i++) {
            Cell plantCell = powerPlants.get(i);
            if (plantCell.getX() == plantX && plantCell.getY() == plantY) {
                return remainingCapacity[i];
            }
        }
        throw new IllegalArgumentException(
                "Nessuna centrale elettrica trovata alle coordinate (" + plantX + ", " + plantY + ")");
    }

    public void updateCoverage(CityGrid grid) {
        if (grid == null) {
            throw new IllegalArgumentException("CityGrid cannot be null");
        }

        List<Cell> powerPlants = new ArrayList<>();
        List<Cell> consumerZones = new ArrayList<>();
        collectEntities(grid, powerPlants, consumerZones);

        double[] remainingCapacity = new double[powerPlants.size()];
        for (int i = 0; i < powerPlants.size(); i++) {
            PowerPlant plant = (PowerPlant) powerPlants.get(i).getBuilding();
            remainingCapacity[i] = plant.getEnergyProduced();
        }

        for (Cell zoneCell : consumerZones) {
            Building zone = zoneCell.getBuilding();
            int bestPlantIndex = findBestPlantIndex(
                    powerPlants, remainingCapacity, zoneCell, zone.getEnergyConsumption());
            boolean supplied = bestPlantIndex >= 0;
            if (supplied) {
                remainingCapacity[bestPlantIndex] -= zone.getEnergyConsumption();
            }
            if (zone instanceof House house) {
                house.setHasEnergy(supplied);
            }
        }
    }

    private void collectEntities(CityGrid grid, List<Cell> powerPlants, List<Cell> consumerZones) {
        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                Cell cell = grid.getCell(x, y);
                if (!cell.isOccupied()) {
                    continue;
                }
                Building building = cell.getBuilding();
                if (building instanceof PowerPlant) {
                    powerPlants.add(cell);
                } else if (requiresPower(building)) {
                    consumerZones.add(cell);
                }
            }
        }
    }

    private double[] computeRemainingCapacities(List<Cell> powerPlants, List<Cell> consumerZones) {
        double[] remainingCapacity = new double[powerPlants.size()];
        for (int i = 0; i < powerPlants.size(); i++) {
            PowerPlant plant = (PowerPlant) powerPlants.get(i).getBuilding();
            remainingCapacity[i] = plant.getEnergyProduced();
        }

        for (Cell zoneCell : consumerZones) {
            Building zone = zoneCell.getBuilding();
            double demand = zone.getEnergyConsumption();
            int bestPlantIndex = findBestPlantIndex(powerPlants, remainingCapacity, zoneCell, demand);
            if (bestPlantIndex >= 0) {
                remainingCapacity[bestPlantIndex] -= demand;
            }
        }
        return remainingCapacity;
    }

    private int findBestPlantIndex(List<Cell> powerPlants,
                                   double[] remainingCapacity,
                                   Cell targetCell,
                                   double demand) {
        int bestIndex = -1;
        long bestDistance = Long.MAX_VALUE;

        for (int i = 0; i < powerPlants.size(); i++) {
            Cell plantCell = powerPlants.get(i);
            PowerPlant plant = (PowerPlant) plantCell.getBuilding();
            if (isWithinRadius(plantCell, plant, targetCell.getX(), targetCell.getY())
                    && remainingCapacity[i] >= demand) {
                long dist = Math.max(
                        Math.abs((long) targetCell.getX() - plantCell.getX()),
                        Math.abs((long) targetCell.getY() - plantCell.getY())
                );
                if (dist < bestDistance) {
                    bestDistance = dist;
                    bestIndex = i;
                }
            }
        }
        return bestIndex;
    }

    private boolean isWithinRadius(Cell plantCell, PowerPlant plant, int x, int y) {
        int radius = plant.getEnergyRadius();
        long distanceX = Math.abs((long) x - plantCell.getX());
        long distanceY = Math.abs((long) y - plantCell.getY());
        return distanceX <= radius && distanceY <= radius;
    }
}