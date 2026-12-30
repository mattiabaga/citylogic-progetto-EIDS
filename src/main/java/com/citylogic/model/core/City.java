package com.citylogic.model.core;

import java.util.List;
import java.util.ArrayList;
import java.util.Objects;

import com.citylogic.model.core.services.EnergyCoverageManager;
import com.citylogic.model.core.policies.PolicyType;
import com.citylogic.model.observer.Observer;
import com.citylogic.model.core.buildings.FactoryBuilding;
import com.citylogic.model.core.buildings.House;
import com.citylogic.model.core.buildings.Park;
import com.citylogic.model.core.buildings.PowerPlant;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.core.buildings.Shop;
import com.citylogic.model.observer.MetricType;
import java.util.Locale;

public class City {
    private String name;
    private double budget;
    private int tick;
    private PolicyManager policies;
    private CityGrid grid;
    private CityState state;
    private List<Observer> observerList;
    private EnergyCoverageManager manager;
    private final GameLog gameLog = new GameLog();
    private final HistoryLog historyLog = new HistoryLog();
    //è quanto la distruzione rimborsa NB_Scelta arbitraria 
    public static final double DEMOLISH_REFUND_RATE = 0.50;

    //getter
    public String getName(){
        return name;
    }

    public double getBudget() {
        return budget;
    }

    public int getTick(){
        return tick;
    }

    public List<GameEvent> getEvents() {
        return gameLog.getEvents();
    }

    public void restoreEvents(List<GameEvent> savedEvents) {

        if (savedEvents == null) {
            throw new IllegalArgumentException(
                    "Saved events cannot be null"
            );
        }

        List<GameEvent> snapshot = new ArrayList<>(savedEvents);

        for (GameEvent event : snapshot) {

            if (event == null) {
                throw new IllegalArgumentException(
                        "Event cannot be null"
                );
            }

            if (event.tick() > tick) {
                throw new IllegalArgumentException(
                        "Event tick exceeds city tick"
                );
            }
        }

        gameLog.restoreEvents(snapshot);

        notifyObservers();
    }

    public List<MetricSnapshot> getMetricHistory() {
        return historyLog.getSnapshots();
    }

    public void restoreMetricHistory(
            List<MetricSnapshot> savedSnapshots) {

        if (savedSnapshots == null) {
            throw new IllegalArgumentException(
                    "Saved snapshots cannot be null");
        }

        List<MetricSnapshot> snapshot =
                new ArrayList<>(savedSnapshots);

        for (MetricSnapshot metric : snapshot) {

            if (metric == null) {
                throw new IllegalArgumentException(
                        "Snapshot cannot be null");
            }

            if (metric.tick() > tick) {
                throw new IllegalArgumentException(
                        "Snapshot tick exceeds city tick");
            }
        }

        historyLog.restoreSnapshots(snapshot);

        notifyObservers();
    }

    public PolicyManager getPolicyManager(){
        return policies;
    }
    
    public CityGrid getCityGrid(){
        return grid;
    }

    public CityState getCityState(){
        return state;
    }
    public EnergyCoverageManager getEnergyCoverageManager() {
        return manager;
    }

    //costruttori
    public City() {
        name = "DEFAULT";
        budget = 0;
        tick = 0;
        policies = new PolicyManager();
        grid = new CityGrid();
        state = new CityState();
        observerList = new ArrayList<Observer>();
        manager = new EnergyCoverageManager();
    }

    public static City restore(
            String name, double budget, int tick, CityGrid grid, CityState state) {
        return restore(name, budget, tick, grid, state, PolicyType.NONE);
    }

    public static City restore(
            String name, double budget, int tick, CityGrid grid, CityState state,
            PolicyType policyType) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("City name cannot be empty");
        }
        if (!Double.isFinite(budget) || budget < 0) {
            throw new IllegalArgumentException("City budget must be finite and non-negative");
        }
        if (tick < 0) {
            throw new IllegalArgumentException("City tick cannot be negative");
        }

        City city = new City();
        city.name = name;
        city.budget = budget;
        city.tick = tick;
        city.grid = Objects.requireNonNull(grid, "City grid cannot be null");
        city.state = Objects.requireNonNull(state, "City state cannot be null");
        city.policies.setPolicyType(
                Objects.requireNonNull(policyType, "PolicyType cannot be null"));
        city.manager.updateCoverage(city.grid, city.state);
        return city;
    }

    public void setPolicy(PolicyStrategy policy) {
        if (policy == null) {
            throw new IllegalArgumentException("Policy cannot be null");
        }

        PolicyStrategy previousPolicy = policies.getPolicy();

        policy.apply(this);
        policies.setPolicy(policy);

        String policyName = policy.getClass().getSimpleName();
        String message;

        if (previousPolicy == null) {
            message = "Policy attivata: " + policyName;
        } else if (previousPolicy.getClass() == policy.getClass()) {
            message = "Policy applicata: " + policyName;
        } else {
            message = "Policy modificata: "
                    + previousPolicy.getClass().getSimpleName()
                    + " -> " + policyName;
        }

        gameLog.add(new GameEvent(tick, EventCategory.POLICY, message));

        notifyObservers();
    }

    //Funzione utile a disattivare la policy attiva se esite e mostra una notifica
    public void deactivatePolicy() {
        PolicyStrategy previousPolicy = policies.getPolicy();
        if (previousPolicy == null) {
            return;
        }

        policies.clearPolicy();

        String message = "Policy disattivata: " + previousPolicy.getDisplayName();
        gameLog.add(new GameEvent(tick, EventCategory.POLICY, message));

        notifyObservers();
    }
    //metodi specifici di City
    public void spend(double amount) {
         if (!Double.isFinite(amount))
            throw new IllegalArgumentException("Amount must be finite");

        if (amount < 0)
            throw new IllegalArgumentException("Amount cannot be negative");

        if (amount > budget)
            throw new IllegalStateException("Insufficient budget");

        budget -= amount;
    }

    public void applyTickResults(   int population,
                                    double happiness,
                                    double pollution,
                                    double energy,//NOT IN USE
                                    double income)
    {   
        //aggiornamento della copia di CityState
        CityState stateUpdate = new CityState(
                population,
                happiness,
                pollution,
                energy,
                income,
                state.getPowerSupply(),
                state.getPowerDemand()
        );

        //aggiornamento del budget
        if(income < 0)
            this.spend(-income);    //in questo modo la gestione di budget negativo è relegata a spend()
        else{
            double newBudget = this.budget + income;

            if(!Double.isFinite(newBudget))
                throw new ArithmeticException("Budget overflow");

            this.budget = newBudget;
        }

        //aggiornamento del CityState
        this.state = stateUpdate;     //in questo modo se CityState() o spend() non sono valide City non viene modificato 

        //aggiornamento dei tick
        this.tick++;

        historyLog.add(new MetricSnapshot(
                this.tick,
                this.budget,
                this.state.getPopulation(),
                this.state.getHappiness(),
                this.state.getPollution()
        ));

        //aggiornamento degli observer
        this.notifyObservers();     //DA AGGIUSTARE SE GLI OBSERVER POSSONO LANCIARE ECCEZIONI
    }

    //metodi per gli observer
    public void addObserver(Observer o) {
        if(o == null)
            throw new IllegalArgumentException("Observer cannot be null");

        if(!observerList.contains(o))
            observerList.add(o);
        
    }

    public void removeObserver(Observer o) {
        if(o == null)
            throw new IllegalArgumentException("Observer cannot be null");
        
        if(!observerList.remove(o))
            throw new IllegalArgumentException("Observer was not in observerList");
    }

    private void notifyObservers() {
        for (Observer observer : new ArrayList<>(observerList)) //la copia della lista serve a impedire problemi se durante la notifica viene chiamato add o remove
            observer.update(this);  //il parametro passato è l'oggetto City
    }

    public void placeBuilding(Building building, int x, int y) {
        if (building == null)
            throw new IllegalArgumentException("Building cannot be null");

        grid.placeBuilding(building, x, y);

        manager.updateCoverage(grid, state);

        String message = "Costruzione: " + building.getClass().getSimpleName()
                + " (" + building.getId() + ") in (" + x + ", " + y + ")";

        gameLog.add(new GameEvent(tick, EventCategory.CONSTRUCTION, message));

        notifyObservers();
    }

    public void constructBuilding(Building building, int x, int y) {
        if (building == null) {
            throw new IllegalArgumentException("Building cannot be null");
        }

        if (!grid.isInside(x, y)) {
            throw new IllegalArgumentException(
                    "Coordinate (" + x + ", " + y + ") fuori dalla griglia");
        }

        Cell target = grid.getCell(x, y);
        if (target.isOccupied()) {
            throw new IllegalStateException(
                    "La cella (" + x + ", " + y + ") è già occupata");
        }

        if (building instanceof Road && !grid.canBuildRoad(x, y)) {
            if (!grid.hasAnyRoad()) {
                throw new IllegalStateException(
                        "La prima strada deve essere posizionata sul bordo esterno della griglia");
            }
            throw new IllegalStateException(
                    "Ogni nuova strada deve essere adiacente a una strada esistente");
        }

        if (!(building instanceof Road) && !grid.hasAdjacentRoad(x, y)) {
            throw new IllegalStateException(
                    "Ogni edificio deve essere adiacente ortogonalmente ad almeno una strada");
        }

        if (!grid.canBuild(building, x, y)) {
            throw new IllegalStateException(
                    "Costruzione non consentita nella cella (" + x + ", " + y + ")");
        }

        double cost = building.getCost();
        if (budget < cost) {
            throw new IllegalStateException(
                    "Fondi insufficienti: richiesti " + (int) cost
                    + " crediti, disponibili " + (int) budget + " crediti");
        }
        if (EnergyCoverageManager.requiresPower(building) && !manager.canSupply(grid, building, x, y)) {
            throw new IllegalStateException(
                    "Copertura energetica o capacità della centrale elettrica insufficiente per la cella (" + x + ", " + y + ")");
        }

        spend(cost);
        placeBuilding(building, x, y);
    }

    public Building removeBuilding(int x, int y) {
        Cell cell = grid.getCell(x, y);
        Building building = cell.getBuilding();

        if (building == null)
            throw new IllegalStateException("No building at the specified position");

        grid.removeBuilding(building, x, y);

        manager.updateCoverage(grid, state);

        String message = "Demolizione: " + building.getClass().getSimpleName()
                + " (" + building.getId() + ") in (" + x + ", " + y + ")";

        gameLog.add(new GameEvent(tick, EventCategory.CONSTRUCTION, message));

        notifyObservers();

        return building;
    }
    /*
        Demolisce l'edificio alle coordinate indicate (AC 2, AC 4):
        valida posizione e presenza, rimuove dalla griglia, aggiorna la copertura
        energetica, accredita il rimborso al budget, registra l'evento nel log e
        notifica gli observer.
    */
    public Building demolishBuilding(int x, int y) {
        if (!grid.isInside(x, y)) {
            throw new IllegalArgumentException(
                    "Coordinate (" + x + ", " + y + ") fuori dalla griglia");
        }

        Cell cell = grid.getCell(x, y);
        Building building = cell.getBuilding();
        if (building == null) {
            throw new IllegalStateException(
                    "Nessun edificio da rimuovere nella cella (" + x + ", " + y + ")");
        }

        if (!grid.canRemoveBuild(building, x, y)) {
            throw new IllegalStateException(
                    "Rimozione non consentita nella cella (" + x + ", " + y + ")");
        }

        double refund = calculateDemolishRefund(building);
        double newBudget = this.budget + refund;
        if (!Double.isFinite(newBudget)) {
            throw new ArithmeticException("Budget overflow");
        }

        grid.removeBuilding(building, x, y);
        manager.updateCoverage(grid);
        this.budget = newBudget;

        String message = "Tick " + tick + ": Demolito " + getBuildingDisplayName(building)
                + " in (" + x + "," + y + ") dal menu opzioni (+"
                + formatCredits(refund) + " crediti)";
        gameLog.add(new GameEvent(tick, EventCategory.CONSTRUCTION, message));

        notifyObservers();
        return building;
    }

    /*
    Aggiorna popolazione e inquinamento senza far avanzare il tick,
    ricalcolare il budget o registrare un nuovo snapshot nello storico.
    */
    public void updateMetricsSnapshot(int population, double pollution) {
        CityState updated = new CityState(state);
        updated.update(MetricType.POPULATION, population);
        updated.update(MetricType.POLLUTION, pollution);
        this.state = updated;
        notifyObservers();
    }

    public static double calculateDemolishRefund(Building building) {
        if (building == null) {
            throw new IllegalArgumentException("Building cannot be null");
        }
        return building.getCost() * DEMOLISH_REFUND_RATE;
    }

    public static String getBuildingDisplayName(Building building) {
        if (building instanceof House) {
            return "Casa";
        } else if (building instanceof FactoryBuilding) {
            return "Fabbrica";
        } else if (building instanceof Shop) {
            return "Negozio";
        } else if (building instanceof PowerPlant) {
            return "Centrale elettrica";
        } else if (building instanceof Park) {
            return "Parco";
        } else if (building instanceof Road) {
            return "Strada";
        }
        return building != null ? building.getClass().getSimpleName() : "Edificio";
    }

    private static String formatCredits(double value) {
        return value == Math.floor(value)
                ? String.valueOf((long) value)
                : String.format(Locale.ROOT, "%.2f", value);
    }
}
