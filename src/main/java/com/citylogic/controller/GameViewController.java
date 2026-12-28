package com.citylogic.controller;

import com.citylogic.model.GameController;
import com.citylogic.model.core.Building;
import com.citylogic.model.core.City;
import com.citylogic.model.core.CityGrid;
import com.citylogic.model.core.buildings.House;
import com.citylogic.model.core.buildings.FactoryBuilding;
import com.citylogic.model.core.buildings.Park;
import com.citylogic.model.core.buildings.PowerPlant;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.core.buildings.Shop;
import com.citylogic.model.infrastructure.BuildingType;
import com.citylogic.model.observer.Observer;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Bounds;
import javafx.scene.Cursor;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.Modality;
import javafx.stage.Stage;


import java.io.IOException;
import java.util.Objects;
import java.util.Collections;
import java.util.Map;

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

    // ----- Pannello informativo degli edifici -----
    @FXML private VBox buildingInfoPanel;
    @FXML private VBox buildingInfoContent;
    @FXML private Label buildingInfoTitle;

    // ----- Barra inferiore -----
    @FXML private ToggleButton buildToggle;
    @FXML private ToggleButton chartsToggle;

    /** Matrice delle caselle grafiche, indicizzata come cells[x][y]. */
    private final Pane[][] cells = new Pane[GRID_SIZE][GRID_SIZE];

    /** Gruppo dei pulsanti edificio: al massimo uno selezionato alla volta. */
    private final ToggleGroup buildingGroup = new ToggleGroup();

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

    /**Informazioni necessarie al pannello informativo contestuale */
    private Map<String, String> selectedBuildingInformation =
        Collections.emptyMap();

    /**Ultima posizione a cui si riferisce il pannello informativo contestuale */
    private int selectedBuildingX = -1;
    private int selectedBuildingY = -1;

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

            // Aggiorna sempre la griglia.
            refreshGrid(city);

            // Aggiorna il pannello informativo solo se è stato
            // inizializzato tramite caricamento dell'FXML.
            if (buildingInfoPanel != null
                    && buildingInfoContent != null
                    && buildingInfoTitle != null
                    && buildingInfoPanel.isVisible()
                    && selectedBuildingX >= 0
                    && selectedBuildingY >= 0) {

                CityGrid modelGrid = city.getCityGrid();

                if (selectedBuildingX >= modelGrid.getWidth()
                        || selectedBuildingY >= modelGrid.getHeight()) {

                    closeBuildingInfoPanel();

                } else {

                    Building building = modelGrid
                            .getCell(selectedBuildingX, selectedBuildingY)
                            .getBuilding();

                    if (building == null) {
                        closeBuildingInfoPanel();
                    } else {
                        showBuildingInformation(building);
                    }
                }
            }

            // La Dashboard deve essere aggiornata indipendentemente
            // dalla presenza del pannello informativo.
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
     * Aggiorna la rappresentazione grafica della griglia in base allo stato
     * corrente della città, evidenziando le case in base alla loro copertura energetica.
     */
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

    /**
    * Visualizza le informazioni dell'edificio selezionato.
    */
   private void showBuildingInformation(Building building) {

        buildingInfoContent.getChildren().clear();

        if (building == null) {
            closeBuildingInfoPanel();
            return;
        }

        selectedBuildingInformation = building.getInformation();

        buildingInfoTitle.setText("Edificio: " + building.getId());

        for (Map.Entry<String, String> entry
                : selectedBuildingInformation.entrySet()) {

            HBox row = new HBox(10);
            row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

            Label name = new Label(entry.getKey());
            name.getStyleClass().add("info-label");
            name.setWrapText(true);

            Label value = new Label(entry.getValue());
            value.getStyleClass().add("info-value");
            value.setWrapText(true);

            row.getChildren().addAll(name, value);
            buildingInfoContent.getChildren().add(row);
        }

        buildingInfoPanel.setManaged(true);
        buildingInfoPanel.setVisible(true);
    }

    /** Chiamato automaticamente da JavaFX dopo aver caricato l'FXML. */
    @FXML
    private void initialize() {
        createGrid();
        createBuildingButtons();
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
                        event.consume();
                    }
                });
            }
        });

        // Le caselle si ridimensionano quando cambia lo spazio disponibile
        gridHolder.widthProperty().addListener((obs, oldV, newV) -> resizeCells());
        gridHolder.heightProperty().addListener((obs, oldV, newV) -> resizeCells());
    }

    @FXML
    private void closeBuildingInfoPanel() {

        buildingInfoPanel.setVisible(false);
        buildingInfoPanel.setManaged(false);

        buildingInfoContent.getChildren().clear();

        selectedBuildingInformation = Collections.emptyMap();

        selectedBuildingX = -1;
        selectedBuildingY = -1;

        if (selectedCell != null) {
            selectedCell.getStyleClass().remove("selected");
            selectedCell = null;
        }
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

    /** Gestisce il clic su una casella: la evidenzia e delega la costruzione al GameController. */
    private void onCellClicked(int x, int y) {
        clearErrorFeedback();

        if (selectedCell != null) {
            selectedCell.getStyleClass().remove("selected");
        }

        selectedCell = cells[x][y];
        selectedCell.getStyleClass().add("selected");

        BuildingType selectedType = getSelectedBuildingType();

        if (gameController == null) {
            return;
        }

        // Nessun edificio selezionato dal menu: visualizza quello presente nella cella.
        if (selectedType == null) {

            Building building = gameController.getCity()
                    .getCityGrid()
                    .getCell(x, y)
                    .getBuilding();

            if (building == null) {
                closeBuildingInfoPanel();
                return;
            }

            selectedBuildingX = x;
            selectedBuildingY = y;

            showBuildingInformation(building);
            return;
        }

        // È stata selezionata una costruzione: chiude il pannello informativo.
        closeBuildingInfoPanel();

        try {
            gameController.buildBuilding(selectedType, x, y);
            buildHint.setText(
                    getDisplayName(selectedType) + " → casella (" + x + ", " + y + ")"
            );
        } catch (RuntimeException e) {
            showBuildError(e.getMessage(), cells[x][y]);
        }
    }

 private void showBuildError(String message, Pane cell) {
     if (!buildHint.getStyleClass().contains("hint-error")) {
         buildHint.getStyleClass().add("hint-error");
     }
     buildHint.setText(message);

     if (cell != null) {
         errorCell = cell;
         if (!errorCell.getStyleClass().contains("cell-error")) {
             errorCell.getStyleClass().add("cell-error");
         }
     }
 }

 private void clearErrorFeedback() {
     buildHint.getStyleClass().remove("hint-error");
     if (errorCell != null) {
         errorCell.getStyleClass().remove("cell-error");
         errorCell = null;
     }
 }

    // =====================================================================
    // Menù di costruzione e grafici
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
        closeBuildingInfoPanel();   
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

    /**
     * Mostra al massimo un pannello alla volta: quello passato
     * (null = chiudi tutto) e allinea lo stato dei pulsanti in basso.
     */
    private void showPanel(VBox panel) {
        setPanelVisible(buildPanel, panel == buildPanel);
        setPanelVisible(chartsPanel, panel == chartsPanel);
        buildToggle.setSelected(panel == buildPanel);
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
     * il nuovo valore del tick e le metriche arrivano dall'Observer.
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