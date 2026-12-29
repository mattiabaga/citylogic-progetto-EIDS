package com.citylogic.controller;

import com.citylogic.model.GameController;
import com.citylogic.model.core.Building;
import com.citylogic.model.core.City;
import com.citylogic.model.core.CityGrid;
import com.citylogic.model.core.PolicyStrategy;
import com.citylogic.model.core.buildings.FactoryBuilding;
import com.citylogic.model.core.buildings.House;
import com.citylogic.model.core.buildings.Park;
import com.citylogic.model.core.buildings.PowerPlant;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.core.buildings.Shop;
import com.citylogic.model.core.policies.GreenPolicy;
import com.citylogic.model.core.policies.IndustrialExpansionPolicy;
import com.citylogic.model.core.policies.EnvironmentalRegulationPolicy;
import com.citylogic.model.core.policies.IncentivesPolicy;
import com.citylogic.model.core.policies.TaxPolicy;
import com.citylogic.model.infrastructure.BuildingType;
import com.citylogic.model.observer.EventSystem;
import com.citylogic.model.observer.Observer;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Bounds;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Locale;

/**
 * Controller della schermata di gioco (game-view.fxml).
 *
 * <p>Si occupa solo della parte grafica: costruisce la griglia, apre e chiude
 * i menù e mostra i valori nella barra degli status. Tutta la logica della
 * simulazione resta nel model: questa classe dovrà solo chiamare il
 * GameController (costruzione, tick, policy) e ricevere i nuovi valori
 * tramite il pattern Observer.</p>
 */
public class GameViewController implements Observer {

    /** Lato della griglia della città, in caselle (specifica: 20x20). */
    private static final int GRID_SIZE = 20;

    /** Spazio in pixel tra una casella e l'altra (forma le linee della griglia). */
    private static final double CELL_GAP = 1;

    /** Margine minimo tra la griglia e i bordi dell'area centrale. */
    private static final double GRID_MARGIN = 16;

    /** Zoom minimo e massimo della mappa (1 = griglia intera visibile). */
    private static final double MIN_ZOOM = 0.5;
    private static final double MAX_ZOOM = 8;

    /** Sensibilità della rotella: un "clic" (deltaY = 40) ingrandisce di circa il 10%. */
    private static final double WHEEL_ZOOM_SPEED = 0.0025;

    /** Quanti pixel di mappa devono restare sempre visibili durante lo spostamento. */
    private static final double MIN_VISIBLE = 60;

    /** Testo guida mostrato nel menù di costruzione quando nessun edificio è selezionato. */
    private static final String DEFAULT_BUILD_HINT =
            "Seleziona un edificio, poi clicca una casella.";

    /** Testo guida mostrato nel pannello delle Policy quando nessuna policy è attiva. */
    private static final String DEFAULT_POLICY_HINT =
            "Scegli una policy urbana da attivare o modificare.";

    // ----- Barra degli status -----
    // Controller della dashboard inclusa con <fx:include fx:id="statusDashboard">:
    // JavaFX lo inietta automaticamente (nome = fx:id + "Controller")
    @FXML private StatusDashboardController statusDashboardController;

    // ----- Griglia -----
    @FXML private StackPane gridHolder;
    @FXML private GridPane cityGrid;

    // ----- Menù a comparsa -----
    @FXML private VBox buildPanel;
    @FXML private VBox chartsPanel;
    @FXML private FlowPane buildingButtons;
    @FXML private Label buildHint;
    @FXML private LineChart<Number, Number> metricsChart;

    // ----- Barra inferiore -----
    @FXML private ToggleButton buildToggle;
    @FXML private ToggleButton chartsToggle;

    // ----- Pannello e notifiche Policy -----
    @FXML private VBox policyPanel;
    @FXML private Label activePolicyLabel;
    @FXML private Label activePolicyEffectsLabel;
    @FXML private FlowPane policyButtons;
    @FXML private Label policyHint;
    @FXML private Button deactivatePolicyButton;
    @FXML private ToggleButton policyToggle;
    @FXML private VBox policyNotificationBanner;
    @FXML private Label policyNotificationTitle;
    @FXML private Label policyNotificationMessage;
    @FXML private Label policyNotificationEffect;

    // ----- Pannello contestuale dettagli e rimozione edificio -----
    @FXML private VBox buildingDetailPanel;
    @FXML private Label buildingDetailTitle;
    @FXML private Label buildingDetailSubtitle;
    @FXML private Label buildingDetailStats;
    @FXML private Label buildingDetailRefund;
    @FXML private Label buildingDetailHint;
    @FXML private Button removeBuildingButton;

    /** Coordinate dell'edificio attualmente mostrato nel menu contestuale (-1 se nessuno). */
    private int selectedBuildingX = -1;
    private int selectedBuildingY = -1;

    /** Matrice delle caselle grafiche, indicizzata come cells[x][y]. */
    private final Pane[][] cells = new Pane[GRID_SIZE][GRID_SIZE];

    /** Gruppo dei pulsanti edificio: al massimo uno selezionato alla volta. */
    private final ToggleGroup buildingGroup = new ToggleGroup();

    /** Observer dedicato alle notifiche di attivazione e cambio delle Policy. */
    private final EventSystem policyEventSystem = new EventSystem();

    /** Timer per la chiusura automatica del banner di notifica Policy. */
    private PauseTransition policyNotificationTimer;

    /** Casella evidenziata dall'ultimo clic (null se nessuna). */
    private Pane selectedCell;
    /** Casella evidenziata per un errore di costruzione (null se nessuna). */
    private Pane errorCell;

    /** Ultima posizione del mouse durante lo spostamento della mappa. */
    private double panLastX;
    private double panLastY;

    /** true mentre l'utente trascina la mappa con il tasto destro. */
    private boolean panning;

    private GameController gameController;

    /*Chiamato dal MainMenuController per collegare il gameController e un observer alla classe*/
    public void setGameController(GameController gameController) {
        if (gameController == null) {
            throw new IllegalArgumentException("GameController cannot be null");
        }

        this.gameController = gameController;

        City city = gameController.getCity();
        city.addObserver(this);

        update(city);
    }

    @Override   /*Override per l'observer */
    public void update(City city) {
        Runnable updateUI = () -> {
            refreshGrid(city);
            refreshBuildingDetailPanel(city);
            refreshPolicyStatus(city);
            policyEventSystem.update(city);

            showStatus(
                    city.getBudget(),
                    city.getCityState().getPopulation(),
                    city.getCityState().getHappiness(),
                    city.getTick()
            );
        };

        if (Platform.isFxApplicationThread()) {
            updateUI.run();
        } else {
            Platform.runLater(updateUI);
        }
    }

    /**
     * Aggiorna la rappresentazione grafica della griglia leggendo esclusivamente
     * lo stato corrente delle celle dal Model (CityGrid).
     */
    private void refreshGrid(City city) {
        CityGrid modelGrid = city.getCityGrid();

        for (int x = 0; x < GRID_SIZE; x++) {
            for (int y = 0; y < GRID_SIZE; y++) {

                Pane visualCell = cells[x][y];

                visualCell.getStyleClass().removeAll(
                        "house",
                        "house-powered",
                        "house-unpowered",
                        "factory",
                        "shop",
                        "power-plant",
                        "park",
                        "road"
                );

                if (x >= modelGrid.getWidth()
                        || y >= modelGrid.getHeight()) {
                    continue;
                }

                Building building = modelGrid.getCell(x, y).getBuilding();
                applyBuildingStyle(visualCell, building);
            }
        }
    }

    private void applyBuildingStyle(Pane visualCell, Building building) {
        if (building == null) {
            visualCell.requestLayout();
            return;
        }

        if (building instanceof House house) {
            visualCell.getStyleClass().add("house");
            visualCell.getStyleClass().add(
                    house.hasEnergy()
                            ? "house-powered"
                            : "house-unpowered"
            );
        } else if (building instanceof FactoryBuilding) {
            visualCell.getStyleClass().add("factory");
        } else if (building instanceof Shop) {
            visualCell.getStyleClass().add("shop");
        } else if (building instanceof PowerPlant) {
            visualCell.getStyleClass().add("power-plant");
        } else if (building instanceof Park) {
            visualCell.getStyleClass().add("park");
        } else if (building instanceof Road) {
            visualCell.getStyleClass().add("road");
        }

        visualCell.requestLayout();
    }

    /** Chiamato automaticamente da JavaFX dopo aver caricato l'FXML. */
    @FXML
    private void initialize() {
        createGrid();
        createBuildingButtons();
        createPolicyButtons();
        setupPolicyNotifications();
        setupMapNavigation();
        // F11: passa da finestra a schermo intero e viceversa.
        // La scena esiste solo dopo che la vista è stata inserita nella finestra,
        // quindi il tasto si registra quando la scena diventa disponibile.
        gridHolder.sceneProperty().addListener((obs, oldScene, scene) -> {
            if (scene != null) {
                // Quando la finestra viene massimizzata/ripristinata o va a schermo
                // intero, la mappa torna inquadrata per intero alla nuova scala
                if (scene.getWindow() instanceof Stage stage) {
                    stage.maximizedProperty().addListener((o, wasMax, isMax) -> resetView());
                    stage.fullScreenProperty().addListener((o, wasFull, isFull) -> resetView());
                }
                scene.addEventHandler(KeyEvent.KEY_PRESSED, event -> {
                    if (event.getCode() == KeyCode.F11) {
                        Stage stage = (Stage) scene.getWindow();
                        stage.setFullScreen(!stage.isFullScreen());
                        event.consume();
                    } else if (event.getCode() == KeyCode.ESCAPE) {
                        clearBuildingSelection();
                        hideBuildingDetailPanel();
                        event.consume();
                    }
                });
            }
        });

        // Le caselle si ridimensionano quando cambia lo spazio disponibile
        gridHolder.widthProperty().addListener((obs, oldV, newV) -> resizeCells());
        gridHolder.heightProperty().addListener((obs, oldV, newV) -> resizeCells());
    }

    // =====================================================================
    // Griglia
    // =====================================================================

    /** Crea le 20x20 caselle e le inserisce nel GridPane. */
    private void createGrid() {
        cityGrid.setHgap(CELL_GAP);
        cityGrid.setVgap(CELL_GAP);
        // La griglia non deve allargarsi oltre la sua dimensione preferita,
        // altrimenti lo StackPane la stirerebbe e le caselle non sarebbero quadrate
        cityGrid.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        // Il contenitore può restringersi liberamente quando si rimpicciolisce la finestra
        gridHolder.setMinSize(0, 0);

        for (int x = 0; x < GRID_SIZE; x++) {
            for (int y = 0; y < GRID_SIZE; y++) {
                Pane cell = new Pane();
                cell.getStyleClass().add("grid-cell");

                final int cx = x;
                final int cy = y;
                cell.setOnMouseClicked(event -> {
                    // Solo tasto sinistro, e solo se il mouse non è stato trascinato
                    if (event.getButton() == MouseButton.PRIMARY && event.isStillSincePress()) {
                        onCellClicked(cx, cy);
                    }
                });

                cells[x][y] = cell;
                cityGrid.add(cell, x, y); // colonna = x, riga = y
            }
        }
    }

    /**
     * Calcola il lato delle caselle in base allo spazio libero, usando il lato
     * più corto dell'area: così la griglia intera è quadrata e ci sta sempre.
     */
    private void resizeCells() {
        double available = Math.min(gridHolder.getWidth(), gridHolder.getHeight()) - 2 * GRID_MARGIN;
        double totalGaps = (GRID_SIZE - 1) * CELL_GAP + cityGrid.snappedLeftInset() + cityGrid.snappedRightInset();
        // floor: lati interi, così le linee della griglia restano nitide
        double side = Math.max(4, Math.floor((available - totalGaps) / GRID_SIZE));

        for (Pane[] column : cells) {
            for (Pane cell : column) {
                cell.setMinSize(side, side);
                cell.setPrefSize(side, side);
                cell.setMaxSize(side, side);
            }
        }
        clampPan();
    }

    // =====================================================================
    // Navigazione della mappa: zoom e spostamento
    // =====================================================================

    /**
     * Collega gli eventi di mouse e trackpad all'area della mappa.
     *
     * <p>Zoom e spostamento sono ottenuti con le trasformazioni del nodo
     * (scale e translate) applicate al GridPane: le caselle mantengono la
     * loro dimensione "di base" e viene ingrandita l'intera griglia.</p>
     */
    private void setupMapNavigation() {
        // La mappa ingrandita non deve uscire dall'area centrale
        // (altrimenti coprirebbe la barra degli status e quella dei pulsanti)
        Rectangle clip = new Rectangle();
        clip.widthProperty().bind(gridHolder.widthProperty());
        clip.heightProperty().bind(gridHolder.heightProperty());
        gridHolder.setClip(clip);

        // Rotella del mouse (e scorrimento a due dita su alcuni trackpad)
        gridHolder.setOnScroll(event -> {
            if (event.getDeltaY() != 0) {
                zoomAt(Math.exp(event.getDeltaY() * WHEEL_ZOOM_SPEED), event.getX(), event.getY());
            }
            event.consume();
        });

        // Gesto "pizzico" sul trackpad / touchscreen
        gridHolder.setOnZoom(event -> {
            zoomAt(event.getZoomFactor(), event.getX(), event.getY());
            event.consume();
        });

        // Spostamento tenendo premuto il tasto destro
        gridHolder.setOnMousePressed(event -> {
            if (event.getButton() == MouseButton.SECONDARY) {
                panning = true;
                panLastX = event.getX();
                panLastY = event.getY();
                gridHolder.setCursor(Cursor.CLOSED_HAND);
            }
        });
        gridHolder.setOnMouseDragged(event -> {
            if (panning) {
                cityGrid.setTranslateX(cityGrid.getTranslateX() + event.getX() - panLastX);
                cityGrid.setTranslateY(cityGrid.getTranslateY() + event.getY() - panLastY);
                panLastX = event.getX();
                panLastY = event.getY();
                clampPan();
            }
        });
        gridHolder.setOnMouseReleased(event -> {
            if (event.getButton() == MouseButton.SECONDARY) {
                panning = false;
                gridHolder.setCursor(Cursor.DEFAULT);
            }
        });
    }

    /**
     * Ingrandisce (factor &gt; 1) o rimpicciolisce (factor &lt; 1) la mappa
     * mantenendo fermo il punto sotto al cursore (x, y), espresso nelle
     * coordinate di gridHolder.
     */
    private void zoomAt(double factor, double x, double y) {
        double oldScale = cityGrid.getScaleX();
        double newScale = Math.clamp(oldScale * factor, MIN_ZOOM, MAX_ZOOM);
        if (newScale == oldScale) {
            return;
        }

        // JavaFX scala il nodo attorno al suo centro: calcoliamo di quanto
        // spostarlo perché il punto sotto al cursore resti nella stessa posizione.
        Bounds bounds = cityGrid.getBoundsInParent();
        double centerX = bounds.getMinX() + bounds.getWidth() / 2;
        double centerY = bounds.getMinY() + bounds.getHeight() / 2;
        double ratio = 1 - newScale / oldScale;

        cityGrid.setScaleX(newScale);
        cityGrid.setScaleY(newScale);
        cityGrid.setTranslateX(cityGrid.getTranslateX() + (x - centerX) * ratio);
        cityGrid.setTranslateY(cityGrid.getTranslateY() + (y - centerY) * ratio);
        clampPan();
    }

    /** Riporta la mappa alla vista iniziale: zoom 1 (griglia intera) e centrata. */
    private void resetView() {
        cityGrid.setScaleX(1);
        cityGrid.setScaleY(1);
        cityGrid.setTranslateX(0);
        cityGrid.setTranslateY(0);
    }

    /**
     * Impedisce di trascinare la mappa completamente fuori dalla vista:
     * almeno MIN_VISIBLE pixel della griglia restano sempre sullo schermo.
     */
    private void clampPan() {
        double scale = cityGrid.getScaleX();
        double maxX = Math.max(0, (cityGrid.getWidth() * scale + gridHolder.getWidth()) / 2 - MIN_VISIBLE);
        double maxY = Math.max(0, (cityGrid.getHeight() * scale + gridHolder.getHeight()) / 2 - MIN_VISIBLE);
        cityGrid.setTranslateX(Math.clamp(cityGrid.getTranslateX(), -maxX, maxX));
        cityGrid.setTranslateY(Math.clamp(cityGrid.getTranslateY(), -maxY, maxY));
    }

    /**
     * Gestisce il clic su una casella:
     * - con uno strumento di costruzione attivo tenta di edificare;
     * - senza strumento attivo apre il pannello contestuale su cella occupata (AC 1)
     *   oppure non apre alcun menu / chiude quello aperto su cella vuota (AC 3).
     */
    private void onCellClicked(int x, int y) {
        clearErrorFeedback();

        BuildingType selectedType = getSelectedBuildingType();
        if (selectedType == null) {
            handleInspectCell(x, y);
            return;
        }

        hideBuildingDetailPanel();
        selectVisualCell(x, y);

        if (gameController == null) {
            showBuildError("Partita non inizializzata.", cells[x][y]);
            return;
        }

        try {
            gameController.buildBuilding(selectedType, x, y);
            buildHint.setText(getDisplayName(selectedType) + " → casella (" + x + ", " + y + ")");
        } catch (RuntimeException e) {
            showBuildError(e.getMessage(), cells[x][y]);
        }
    }

    private void handleInspectCell(int x, int y) {
        if (gameController == null) {
            hideBuildingDetailPanel();
            selectVisualCell(x, y);
            return;
        }

        CityGrid modelGrid = gameController.getCity().getCityGrid();
        if (!modelGrid.isInside(x, y)) {
            hideBuildingDetailPanel();
            return;
        }

        Building building = modelGrid.getCell(x, y).getBuilding();
        if (building == null) {
            hideBuildingDetailPanel();
            selectVisualCell(x, y);
            return;
        }

        selectVisualCell(x, y);
        selectedBuildingX = x;
        selectedBuildingY = y;
        openBuildingDetailPanel(building, x, y);
    }

    private void selectVisualCell(int x, int y) {
        clearSelectedVisualCell();
        selectedCell = cells[x][y];
        selectedCell.getStyleClass().add("selected");
    }

    private void clearSelectedVisualCell() {
        if (selectedCell != null) {
            selectedCell.getStyleClass().remove("selected");
            selectedCell = null;
        }
    }

    private void showBuildError(String message, Pane cell) {
        if (buildHint != null) {
            if (!buildHint.getStyleClass().contains("hint-error")) {
                buildHint.getStyleClass().add("hint-error");
            }
            buildHint.setText(message);
        }

        if (cell != null) {
            errorCell = cell;
            if (!errorCell.getStyleClass().contains("cell-error")) {
                errorCell.getStyleClass().add("cell-error");
            }
        }
    }

    private void clearErrorFeedback() {
        if (buildHint != null) {
            buildHint.getStyleClass().remove("hint-error");
        }
        if (errorCell != null) {
            errorCell.getStyleClass().remove("cell-error");
            errorCell = null;
        }
    }

    // =====================================================================
    // Menù di costruzione, policy e grafici
    // =====================================================================

    /** Crea un pulsante per ogni tipo di edificio/infrastruttura nel menù di costruzione. */
    private void createBuildingButtons() {
        buildingButtons.getChildren().clear();

        for (BuildingType type : BuildingType.values()) {
            ToggleButton button = new ToggleButton(getDisplayName(type));
            button.setUserData(type);
            button.setToggleGroup(buildingGroup);
            button.getStyleClass().add("building-button");
            buildingButtons.getChildren().add(button);
        }

        buildingGroup.selectedToggleProperty().addListener((obs, oldToggle, newToggle) -> {
            clearErrorFeedback();
            BuildingType type = getSelectedBuildingType();
            if (type != null) {
                buildHint.setText("Selezionato: " + getDisplayName(type) + ". Clicca una casella.");
            } else {
                buildHint.setText(DEFAULT_BUILD_HINT);
            }
        });
    }

    private String getDisplayName(BuildingType type) {
        return switch (type) {
            case HOUSE -> "Casa";
            case FACTORY -> "Fabbrica";
            case SHOP -> "Negozio";
            case POWER_PLANT -> "Centrale elettrica";
            case PARK -> "Parco";
            case ROAD -> "Strada";
        };
    }

    /** Restituisce il BuildingType selezionato nel menu di costruzione (null se nessuno). */
    public BuildingType getSelectedBuildingType() {
        Toggle selected = buildingGroup.getSelectedToggle();
        if (selected != null && selected.getUserData() instanceof BuildingType type) {
            return type;
        }
        return null;
    }

    /** Annulla la selezione attiva nel menu di costruzione. */
    public void clearBuildingSelection() {
        clearErrorFeedback();
        buildingGroup.selectToggle(null);
    }

    /** Pulsante "Costruisci": apre/chiude il relativo menù. */
    @FXML
    private void onToggleBuildMenu() {
        boolean open = buildToggle.isSelected();
        showPanel(open ? buildPanel : null);
        if (!open) {
            clearBuildingSelection();
        }
    }

    /** Pulsante "Grafici": apre/chiude il relativo menù. */
    @FXML
    private void onToggleChartsMenu() {
        showPanel(chartsToggle.isSelected() ? chartsPanel : null);
    }

    // =====================================================================
    // Menu contestuale dettagli e rimozione edificio
    // =====================================================================

    private void openBuildingDetailPanel(Building building, int x, int y) {
        if (buildingDetailPanel == null) {
            return;
        }
        populateBuildingDetailLabels(building, x, y);
        if (buildingDetailHint != null) {
            buildingDetailHint.getStyleClass().remove("hint-error");
            buildingDetailHint.setText("Conferma per liberare la cella e incassare il rimborso.");
        }
        showPanel(buildingDetailPanel);
    }

    private void refreshBuildingDetailPanel(City city) {
        if (buildingDetailPanel == null || !buildingDetailPanel.isVisible()
                || selectedBuildingX < 0 || selectedBuildingY < 0) {
            return;
        }

        CityGrid modelGrid = city.getCityGrid();
        if (!modelGrid.isInside(selectedBuildingX, selectedBuildingY)) {
            hideBuildingDetailPanel();
            return;
        }

        Building building = modelGrid.getCell(selectedBuildingX, selectedBuildingY).getBuilding();
        if (building == null) {
            hideBuildingDetailPanel();
            return;
        }

        populateBuildingDetailLabels(building, selectedBuildingX, selectedBuildingY);
    }

    private void populateBuildingDetailLabels(Building building, int x, int y) {
        if (buildingDetailTitle != null) {
            buildingDetailTitle.setText(City.getBuildingDisplayName(building));
        }
        if (buildingDetailSubtitle != null) {
            buildingDetailSubtitle.setText(
                    "ID: " + building.getId() + " • Posizione (" + x + ", " + y + ")");
        }
        if (buildingDetailStats != null) {
            buildingDetailStats.setText(formatBuildingStats(building));
        }
        if (buildingDetailRefund != null) {
            double refund = City.calculateDemolishRefund(building);
            buildingDetailRefund.setText(
                    "Rimborso demolizione (50%): +" + formatCredits(refund) + " crediti");
        }
    }

    private String formatBuildingStats(Building building) {
        StringBuilder details = new StringBuilder();
        details.append("Costo: ").append(building.getCost())
                .append(" crediti • Manutenzione: ").append(formatDecimal(building.getMaintenance()))
                .append(" • Inquinamento: ").append(formatDecimal(building.getPollutionProduced()));

        if (building instanceof House house) {
            details.append("\nCapacità: ").append(house.getCapacity())
                    .append(" abitanti • Energia: ")
                    .append(house.hasEnergy() ? "Alimentata" : "Non alimentata");
        } else if (building instanceof FactoryBuilding factory) {
            details.append("\nLavoratori richiesti: ").append(factory.getWorkerNeeded())
                    .append(" • Produzione: ").append(formatDecimal(factory.getProduction()));
        } else if (building instanceof Shop shop) {
            details.append("\nBonus ricavi: ").append(formatDecimal(shop.getIncomeBonus()));
        } else if (building instanceof PowerPlant plant) {
            details.append("\nEnergia prodotta: ").append(formatDecimal(plant.getEnergyProduced()))
                    .append(" • Raggio copertura: ").append(plant.getEnergyRadius());
        } else if (building instanceof Park park) {
            details.append("\nRiduzione inquinamento: ")
                    .append(formatDecimal(park.getPollutionReduction()));
        }

        return details.toString();
    }

    private static String formatDecimal(double value) {
        return value == Math.floor(value)
                ? String.valueOf((long) value)
                : String.format(Locale.ROOT, "%.1f", value);
    }

    private static String formatCredits(double value) {
        return value == Math.floor(value)
                ? String.valueOf((long) value)
                : String.format(Locale.ROOT, "%.2f", value);
    }

    @FXML
    private void onRemoveSelectedBuilding() {
        if (selectedBuildingX < 0 || selectedBuildingY < 0) {
            hideBuildingDetailPanel();
            return;
        }

        if (gameController == null) {
            showBuildingDetailError("Partita non inizializzata.");
            return;
        }

        int x = selectedBuildingX;
        int y = selectedBuildingY;

        try {
            gameController.removeBuilding(x, y);
            hideBuildingDetailPanel();
            clearSelectedVisualCell();
        } catch (RuntimeException e) {
            showBuildingDetailError("Impossibile rimuovere: " + e.getMessage());
        }
    }

    @FXML
    private void onCloseBuildingDetail() {
        hideBuildingDetailPanel();
        clearSelectedVisualCell();
    }

    private void hideBuildingDetailPanel() {
        if (buildingDetailPanel != null) {
            setPanelVisible(buildingDetailPanel, false);
        }
        resetBuildingDetailSelection();
    }

    private void resetBuildingDetailSelection() {
        selectedBuildingX = -1;
        selectedBuildingY = -1;
        if (buildingDetailHint != null) {
            buildingDetailHint.getStyleClass().remove("hint-error");
            buildingDetailHint.setText("");
        }
    }

    private void showBuildingDetailError(String message) {
        if (buildingDetailHint != null) {
            if (!buildingDetailHint.getStyleClass().contains("hint-error")) {
                buildingDetailHint.getStyleClass().add("hint-error");
            }
            buildingDetailHint.setText(message);
        }
    }

    // =====================================================================
    // Policy Urbane e notifiche
    // =====================================================================

    private void setupPolicyNotifications() {
        policyEventSystem.setOnPolicyNotification(this::showPolicyNotification);
        policyNotificationTimer = new PauseTransition(Duration.seconds(5));
        policyNotificationTimer.setOnFinished(event -> onDismissPolicyNotification());
    }

    private void createPolicyButtons() {
        if (policyButtons == null) {
            return;
        }
        policyButtons.getChildren().clear();

        List<PolicyStrategy> availablePolicies = List.of(
                new GreenPolicy(),
                new IndustrialExpansionPolicy(),
                new TaxPolicy(),
                new EnvironmentalRegulationPolicy(),
                new IncentivesPolicy()
        );

        for (PolicyStrategy policy : availablePolicies) {
            Button button = new Button(policy.getDisplayName());
            button.setUserData(policy);
            button.getStyleClass().add("building-button");
            button.setOnAction(event -> applyPolicyFromUi(policy));
            policyButtons.getChildren().add(button);
        }
    }

    private void applyPolicyFromUi(PolicyStrategy policy) {
        if (policyHint != null) {
            policyHint.getStyleClass().remove("hint-error");
        }

        if (gameController == null) {
            showPolicyError("Partita non inizializzata.");
            return;
        }

        try {
            gameController.setPolicy(policy);
            if (policyHint != null) {
                policyHint.setText("Policy applicata: " + policy.getDisplayName() + ".");
            }
        } catch (RuntimeException e) {
            showPolicyError("Impossibile applicare la policy: " + e.getMessage());
        }
    }

    @FXML
    private void onDeactivatePolicy() {
        if (policyHint != null) {
            policyHint.getStyleClass().remove("hint-error");
        }

        if (gameController == null) {
            showPolicyError("Partita non inizializzata.");
            return;
        }

        try {
            gameController.deactivatePolicy();
            if (policyHint != null) {
                policyHint.setText(DEFAULT_POLICY_HINT);
            }
        } catch (RuntimeException e) {
            showPolicyError("Impossibile disattivare la policy: " + e.getMessage());
        }
    }

    private void refreshPolicyStatus(City city) {
        if (activePolicyLabel == null || activePolicyEffectsLabel == null) {
            return;
        }

        PolicyStrategy current = city.getPolicyManager() != null
                ? city.getPolicyManager().getPolicy()
                : null;

        if (current == null) {
            activePolicyLabel.setText("Nessuna policy attiva");
            activePolicyEffectsLabel.setText("Seleziona una policy per visualizzarne gli effetti.");
        } else {
            activePolicyLabel.setText(current.getDisplayName());
            activePolicyEffectsLabel.setText(current.getEffectDescription());
        }

        if (policyButtons != null) {
            for (Node node : policyButtons.getChildren()) {
                node.getStyleClass().remove("policy-button-active");
                if (current != null && node.getUserData() instanceof PolicyStrategy btnPolicy
                        && btnPolicy.getClass() == current.getClass()) {
                    node.getStyleClass().add("policy-button-active");
                }
            }
        }
        if (deactivatePolicyButton != null) {
            deactivatePolicyButton.setDisable(current == null);
        }
    }

    private void showPolicyNotification(EventSystem.PolicyNotification notification) {
        if (policyNotificationBanner == null) {
            return;
        }

        policyNotificationBanner.getStyleClass().remove("policy-notification-error");
        policyNotificationTitle.setText("Aggiornamento Policy • Tick " + notification.tick());
        policyNotificationMessage.setText(notification.message());

        String effect = notification.effectDescription();
        boolean hasEffect = effect != null && !effect.isBlank();
        policyNotificationEffect.setText(hasEffect ? effect : "");
        policyNotificationEffect.setVisible(hasEffect);
        policyNotificationEffect.setManaged(hasEffect);

        setPanelVisible(policyNotificationBanner, true);
        restartNotificationTimer();
    }

    private void showPolicyError(String message) {
        if (policyHint != null) {
            if (!policyHint.getStyleClass().contains("hint-error")) {
                policyHint.getStyleClass().add("hint-error");
            }
            policyHint.setText(message);
        }

        if (policyNotificationBanner != null) {
            if (!policyNotificationBanner.getStyleClass().contains("policy-notification-error")) {
                policyNotificationBanner.getStyleClass().add("policy-notification-error");
            }
            policyNotificationTitle.setText("Errore Policy");
            policyNotificationMessage.setText(message);
            policyNotificationEffect.setText("");
            policyNotificationEffect.setVisible(false);
            policyNotificationEffect.setManaged(false);

            setPanelVisible(policyNotificationBanner, true);
            restartNotificationTimer();
        }
    }

    private void restartNotificationTimer() {
        if (policyNotificationTimer != null) {
            policyNotificationTimer.playFromStart();
        }
    }

    @FXML
    private void onDismissPolicyNotification() {
        if (policyNotificationTimer != null) {
            policyNotificationTimer.stop();
        }
        if (policyNotificationBanner != null) {
            setPanelVisible(policyNotificationBanner, false);
        }
    }

    /** Pulsante "Policy": apre/chiude il pannello delle Policy Urbane. */
    @FXML
    private void onTogglePolicyMenu() {
        boolean open = policyToggle.isSelected();
        showPanel(open ? policyPanel : null);
        if (open && policyHint != null) {
            policyHint.getStyleClass().remove("hint-error");
            if (gameController != null && (gameController.getCity().getPolicyManager() == null
                    || gameController.getCity().getPolicyManager().getPolicy() == null)) {
                policyHint.setText(DEFAULT_POLICY_HINT);
            }
        }
    }

    /**
     * Mostra al massimo un pannello alla volta: quello passato
     * (null = chiudi tutto) e allinea lo stato dei pulsanti in basso.
     */
    private void showPanel(VBox panel) {
        setPanelVisible(buildPanel, panel == buildPanel);
        if (policyPanel != null) {
            setPanelVisible(policyPanel, panel == policyPanel);
        }
        setPanelVisible(chartsPanel, panel == chartsPanel);
        if (buildingDetailPanel != null) {
            setPanelVisible(buildingDetailPanel, panel == buildingDetailPanel);
            if (panel != buildingDetailPanel) {
                resetBuildingDetailSelection();
            }
        }
        buildToggle.setSelected(panel == buildPanel);
        if (policyToggle != null) {
            policyToggle.setSelected(panel == policyPanel);
        }
        chartsToggle.setSelected(panel == chartsPanel);
    }

    private void setPanelVisible(VBox panel, boolean visible) {
        panel.setVisible(visible);
        panel.setManaged(visible);
    }

    // =====================================================================
    // Avanzamento del tempo
    // =====================================================================

    /** Pulsante "+1 tick". */
    @FXML
    private void onNextTick() {
        advanceTicks(1);
    }

    /**
     * Pulsante "Avanza…": apre una piccola finestra modale, al centro dello
     * schermo, in cui scegliere se avanzare di N tick o fino al tick N.
     */
    @FXML
    private void onOpenAdvanceDialog() {
        try {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                    getClass().getResource("/com/citylogic/view/advance-ticks-dialog.fxml")));
            Parent content = loader.load();
            AdvanceTicksDialogController dialog = loader.getController();
            dialog.setCurrentTick(gameController.getCity().getTick());

            Stage stage = new Stage();
            stage.setTitle("Avanza nel tempo");
            stage.initOwner(gridHolder.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL); // blocca la finestra di gioco finché è aperta
            stage.setResizable(false);
            stage.setScene(new Scene(content));
            stage.setOnShown(event -> stage.centerOnScreen());
            stage.showAndWait(); // attende la chiusura della finestra

            Integer ticks = dialog.getTicksToAdvance();
            if (ticks != null) {
                advanceTicks(ticks);
            }
        } catch (IOException e) {
            new Alert(Alert.AlertType.ERROR,
                    "Impossibile aprire la finestra: " + e.getMessage()).showAndWait();
        }
    }

    /**
     * Fa avanzare la simulazione di n tick, disabilitando i comandi
     * fino alla fine dell'aggiornamento dei tick.
     * Il nuovo valore del tick e le metriche arrivano dall'Observer.
     */
    private void advanceTicks(int n) {
        if (gameController == null) {
            new Alert(Alert.AlertType.ERROR,
                    "La partita non è stata inizializzata.").showAndWait();

            return;
        }

        if (n < 0) {
            throw new IllegalArgumentException(
                    "The number of ticks cannot be negative");
        }

        if (n == 0) {
            return;
        }

        // Disabilita temporaneamente tutti i controlli della schermata.
        Parent gameRoot = gridHolder.getScene().getRoot();
        boolean wasDisabled = gameRoot.isDisable();
        RuntimeException failure = null;

        gameRoot.setDisable(true);

        try {
            for (int i = 0; i < n; i++) {
                gameController.nextTick();
            }
        } catch (RuntimeException e) {
            failure = e;
        } finally {
            // Ripristina sempre lo stato precedente dell'interfaccia.
            gameRoot.setDisable(wasDisabled);
        }

        if (failure != null) {
            new Alert(Alert.AlertType.ERROR,
                    "Impossibile avanzare il Tick: "
                            + failure.getMessage()).showAndWait();
        }
    }

    // =====================================================================
    // Barra degli status
    // =====================================================================

    /** Aggiorna il "Tick attuale" mostrato in alto a destra. */
    public void showTick(int tick) {
        statusDashboardController.updateTick(tick);
    }

    /**
     * Aggiorna i valori mostrati nella barra in alto, delegando alla dashboard.
     * Pensato per essere chiamato dall'Observer della UI a ogni tick,
     * con i valori letti dal CityState.
     */
    public void showStatus(double budget, int population, double happiness, int tick) {
        statusDashboardController.updateMetrics(budget, population, happiness, tick);
    }
}