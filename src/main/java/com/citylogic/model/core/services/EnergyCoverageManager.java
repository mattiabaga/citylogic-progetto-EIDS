package com.citylogic.model.core.services;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.citylogic.model.core.Building;
import com.citylogic.model.core.Cell;
import com.citylogic.model.core.CityGrid;
import com.citylogic.model.core.CityState;
import com.citylogic.model.core.buildings.FactoryBuilding;
import com.citylogic.model.core.buildings.House;
import com.citylogic.model.core.buildings.PowerPlant;
import com.citylogic.model.core.buildings.Shop;
import com.citylogic.model.observer.MetricType;

public class EnergyCoverageManager {

    private final Map<Building, PowerPlant> assignedPlantByBuilding = new IdentityHashMap<>();
    private final Map<PowerPlant, Double> residualCapacityByPlant = new IdentityHashMap<>();
    private double totalPowerSupply = 0.0;
    private double totalPowerDemand = 0.0;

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

    /** Restituisce la centrale elettrica attualmente assegnata all'edificio (null se non alimentato). */
    public PowerPlant getAssignedPowerPlant(Building building) {
        if (building == null) {
            return null;
        }
        return assignedPlantByBuilding.get(building);
    }

    /** Restituisce l'ultima capacità residua calcolata per la centrale specificata. */
    public double getRemainingCapacity(PowerPlant plant) {
        if (plant == null) {
            throw new IllegalArgumentException("PowerPlant cannot be null");
        }
        return residualCapacityByPlant.getOrDefault(plant, plant.getEnergyProduced());
    }

    /** Restituisce la capacità energetica residua della centrale situata in (plantX, plantY). */
    public double getRemainingCapacity(CityGrid grid, int plantX, int y) {
        if (grid == null) {
            throw new IllegalArgumentException("CityGrid cannot be null");
        }
        List<Cell> powerPlants = new ArrayList<>();
        List<Cell> consumerZones = new ArrayList<>();
        collectEntities(grid, powerPlants, consumerZones);

        double[] remainingCapacity = computeRemainingCapacities(powerPlants, consumerZones);
        for (int i = 0; i < powerPlants.size(); i++) {
            Cell plantCell = powerPlants.get(i);
            if (plantCell.getX() == plantX && plantCell.getY() == y) {
                return remainingCapacity[i];
            }
        }
        throw new IllegalArgumentException(
                "Nessuna centrale elettrica trovata alle coordinate (" + plantX + ", " + y + ")");
    }

    /** Restituisce la capacità energetica totale prodotta dalle centrali presenti sulla griglia. */
    public double getTotalPowerSupply() {
        return totalPowerSupply;
    }

    /** Restituisce la domanda energetica totale delle zone attualmente collegate a una centrale. */
    public double getTotalPowerDemand() {
        return totalPowerDemand;
    }

    /**
     * Ricalcola l'assegnazione delle zone alle centrali, la capacità residua di ciascuna centrale
     * e la domanda energetica totale delle zone collegate.
     */
    public void updateCoverage(CityGrid grid) {
        updateCoverage(grid, null);
    }

    /**
     * Ricalcola assegnazioni, capacità residue e domanda energetica totale,
     * sincronizzando anche {@link CityState} se fornito.
     */
    public void updateCoverage(CityGrid grid, CityState state) {
        if (grid == null) {
            throw new IllegalArgumentException("CityGrid cannot be null");
        }

        List<Cell> powerPlants = new ArrayList<>();
        List<Cell> consumerZones = new ArrayList<>();
        collectEntities(grid, powerPlants, consumerZones);

        assignedPlantByBuilding.clear();
        residualCapacityByPlant.clear();

        double[] remainingCapacity = new double[powerPlants.size()];
        double supplySum = 0.0;
        for (int i = 0; i < powerPlants.size(); i++) {
            PowerPlant plant = (PowerPlant) powerPlants.get(i).getBuilding();
            double produced = plant.getEnergyProduced();
            remainingCapacity[i] = produced;
            supplySum += produced;
        }

        double connectedDemandSum = 0.0;
        for (Cell zoneCell : consumerZones) {
            Building zone = zoneCell.getBuilding();
            double demand = zone.getEnergyConsumption();
            int bestPlantIndex = findBestPlantIndex(
                    powerPlants, remainingCapacity, zoneCell, demand);
            boolean supplied = bestPlantIndex >= 0;
            if (supplied) {
                PowerPlant assignedPlant = (PowerPlant) powerPlants.get(bestPlantIndex).getBuilding();
                remainingCapacity[bestPlantIndex] -= demand;
                assignedPlantByBuilding.put(zone, assignedPlant);
                connectedDemandSum += demand;
            }
            if (zone instanceof House house) {
                house.setHasEnergy(supplied);
            }
        }

        for (int i = 0; i < powerPlants.size(); i++) {
            PowerPlant plant = (PowerPlant) powerPlants.get(i).getBuilding();
            residualCapacityByPlant.put(plant, remainingCapacity[i]);
        }

        this.totalPowerSupply = supplySum;
        this.totalPowerDemand = connectedDemandSum;

        if (state != null) {
            state.update(MetricType.POWER_SUPPLY, totalPowerSupply);
            state.update(MetricType.POWER_DEMAND, totalPowerDemand);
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