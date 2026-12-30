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
import com.citylogic.model.core.policies.EnvironmentalRegulationPolicy;
import com.citylogic.model.core.policies.GreenPolicy;
import com.citylogic.model.core.policies.IncentivesPolicy;
import com.citylogic.model.core.policies.IndustrialExpansionPolicy;
import com.citylogic.model.core.policies.PolicyType;
import com.citylogic.model.core.policies.TaxPolicy;
import com.citylogic.model.infrastructure.BuildingType;
import com.citylogic.model.infrastructure.SaveManager;
import com.citylogic.model.observer.EventSystem;
import com.citylogic.model.observer.Observer;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Bounds;
import javafx.geometry.Side;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.chart.LineChart;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ChoiceDialog;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.control.TextInputDialog;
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
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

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

    // ----- Pannello informativo degli edifici -----
    @FXML private VBox buildingInfoPanel;
    @FXML private VBox buildingInfoContent;
    @FXML private Label buildingInfoTitle;

    // ----- Barra inferiore -----
    @FXML private ToggleButton buildToggle;
    @FXML private ToggleButton chartsToggle;
    @FXML private Button settingsButton;
    @FXML private Label gameNameLabel;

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

    /** Matrice delle caselle grafiche, indicizzata come cells[x][y]. */
    private final Pane[][] cells = new Pane[GRID_SIZE][GRID_SIZE];
    private final Canvas[][] buildingIcons = new Canvas[GRID_SIZE][GRID_SIZE];

    /** Gruppo dei pulsanti edificio: al massimo uno selezionato alla volta. */
    private final ToggleGroup buildingGroup = new ToggleGroup();
    private ContextMenu settingsMenu;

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
    private String gameName;

    /** Informazioni necessarie al pannello informativo contestuale. */
    private Map<String, String> selectedBuildingInformation =
            Collections.emptyMap();

    /** Coordinate dell'edificio attualmente mostrato nei pannelli contestuali (-1 se nessuno). */
    private int selectedBuildingX = -1;
    private int selectedBuildingY = -1;

    /*Chiamato dal MainMenuController per collegare il gameController e un observer alla classe*/
    public void setGameController(GameController gameController) {
        if (gameController == null) {
            throw new IllegalArgumentException("GameController cannot be null");
        }

        setGameController(gameController, gameController.getCity().getName());
    }

    public void setGameController(GameController gameController, String gameName) {
        if (gameController == null) {
            throw new IllegalArgumentException("GameController cannot be null");
        }
        if (gameName == null || gameName.isBlank()) {
            throw new IllegalArgumentException("Game name cannot be empty");
        }

        this.gameController = gameController;
        this.gameName = gameName;
        if (gameNameLabel != null) {
            gameNameLabel.setText("Partita: " + gameName);
        }

        City city = gameController.getCity();
        city.addObserver(this);

        update(city);
    }

    @Override   /*Override per l'observer */
    public void update(City city) {
        Runnable updateUI = () -> {
            refreshGrid(city);
            refreshBuildingPanels(city);
            refreshPolicyStatus(city);
            policyEventSystem.update(city);

            // La Dashboard deve essere aggiornata indipendentemente
            // dalla presenza dei pannelli informativi.
            showStatus(
                    city.getBudget(),
                    city.getCityState().getPopulation(),
                    city.getCityState().getHappiness(),
                    city.getCityState().getPollution(),
                    city.getTick()
            );
            PolicyType policyType = city.getPolicyManager() != null
                    ? city.getPolicyManager().getPolicyType()
                    : PolicyType.NONE;
            statusDashboardController.updatePolicy(policyType);
        };

        if (Platform.isFxApplicationThread()) {
            updateUI.run();
        } else {
            Platform.runLater(updateUI);
        }
    }

    /**
     * Aggiorna entrambi i pannelli edificio (dettagli/rimozione e informativo)
     * se almeno uno è visibile, chiudendoli qualora la struttura non esista più.
     */
    private void refreshBuildingPanels(City city) {
        boolean detailVisible = buildingDetailPanel != null && buildingDetailPanel.isVisible();
        boolean infoVisible = buildingInfoPanel != null
                && buildingInfoContent != null
                && buildingInfoTitle != null
                && buildingInfoPanel.isVisible();

        if ((!detailVisible && !infoVisible) || selectedBuildingX < 0 || selectedBuildingY < 0) {
            return;
        }

        CityGrid modelGrid = city.getCityGrid();
        if (!modelGrid.isInside(selectedBuildingX, selectedBuildingY)) {
            hideBuildingDetailPanel();
            closeBuildingInfoPanel();
            return;
        }

        Building building = modelGrid.getCell(selectedBuildingX, selectedBuildingY).getBuilding();
        if (building == null) {
            hideBuildingDetailPanel();
            closeBuildingInfoPanel();
            return;
        }

        if (detailVisible) {
            populateBuildingDetailLabels(building, selectedBuildingX, selectedBuildingY);
        }
        if (infoVisible) {
            showBuildingInformation(building);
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
                        "road",
                        "road-north",
                        "road-east",
                        "road-south",
                        "road-west"
                );

                if (x >= modelGrid.getWidth()
                        || y >= modelGrid.getHeight()) {
                    continue;
                }

                Building building = modelGrid.getCell(x, y).getBuilding();
                applyBuildingStyle(visualCell, building, modelGrid, x, y);
            }
        }
    }

    private void applyBuildingStyle(
            Pane visualCell, Building building, CityGrid modelGrid, int x, int y) {
        if (building == null) {
            clearBuildingIcon(buildingIcons[x][y]);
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

        drawCellIcon(buildingIcons[x][y], visualCell, modelGrid, x, y, building);
        visualCell.requestLayout();
    }

    /**
     * Visualizza le informazioni dell'edificio selezionato.
     */
    private void showBuildingInformation(Building building) {
        if (buildingInfoPanel == null || buildingInfoContent == null || buildingInfoTitle == null) {
            return;
        }

        buildingInfoContent.getChildren().clear();

        if (building == null) {
            closeBuildingInfoPanel();
            return;
        }

        selectedBuildingInformation = building.getInformation();

        buildingInfoTitle.setText("Edificio: " + building.getId());

        for (Map.Entry<String, String> entry : selectedBuildingInformation.entrySet()) {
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

    private void drawCellIcon(
            Canvas icon, Pane visualCell, CityGrid modelGrid, int x, int y, Building building) {
        if (icon == null) {
            if (building instanceof Road) {
                updateRoadDirectionClasses(visualCell, modelGrid, x, y);
            }
            return;
        }
        clearBuildingIcon(icon);
        if (building instanceof Road) {
            drawRoadIcon(icon.getGraphicsContext2D(), modelGrid, x, y, visualCell);
        } else {
            drawBuildingIcon(icon.getGraphicsContext2D(), icon, building);
        }
    }

    private static void clearBuildingIcon(Canvas icon) {
        if (icon != null) {
            icon.getGraphicsContext2D().clearRect(0, 0, icon.getWidth(), icon.getHeight());
        }
    }

    private void redrawBuildingIcon(int x, int y) {
        if (gameController == null) {
            return;
        }
        CityGrid modelGrid = gameController.getCity().getCityGrid();
        if (x >= modelGrid.getWidth() || y >= modelGrid.getHeight()) {
            return;
        }
        drawCellIcon(
                buildingIcons[x][y], cells[x][y], modelGrid, x, y,
                modelGrid.getCell(x, y).getBuilding());
    }

    private static void drawBuildingIcon(
            GraphicsContext graphics, Canvas canvas, Building building) {
        double size = Math.min(canvas.getWidth(), canvas.getHeight()) * 0.82;
        if (size <= 0) {
            return;
        }

        graphics.save();
        graphics.translate((canvas.getWidth() - size) / 2, (canvas.getHeight() - size) / 2);
        graphics.scale(size / 24, size / 24);
        graphics.setStroke(Color.WHITE);
        graphics.setFill(Color.WHITE);
        graphics.setLineWidth(1.7);
        graphics.setLineCap(javafx.scene.shape.StrokeLineCap.ROUND);
        graphics.setLineJoin(javafx.scene.shape.StrokeLineJoin.ROUND);

        if (building instanceof House) {
            graphics.beginPath();
            graphics.moveTo(3, 11);
            graphics.lineTo(12, 4);
            graphics.lineTo(21, 11);
            graphics.stroke();
            graphics.strokeRect(5, 10, 14, 10);
            graphics.strokeRect(8, 12, 3, 3);
            graphics.strokeRect(14, 12, 3, 3);
            graphics.strokeRect(10, 15, 4, 5);
        } else if (building instanceof Shop) {
            graphics.strokeRect(4, 9, 16, 11);
            graphics.beginPath();
            graphics.moveTo(3, 9);
            graphics.lineTo(5, 5);
            graphics.lineTo(19, 5);
            graphics.lineTo(21, 9);
            graphics.stroke();
            graphics.strokeLine(4, 10, 20, 10);
            graphics.strokeLine(8, 10, 8, 14);
            graphics.strokeLine(12, 10, 12, 14);
            graphics.strokeLine(16, 10, 16, 14);
            graphics.strokeRect(6, 13, 4, 4);
            graphics.strokeRect(14, 13, 4, 7);
        } else if (building instanceof FactoryBuilding) {
            graphics.strokeRect(3, 10, 18, 10);
            graphics.strokeRect(5, 4, 4, 7);
            graphics.beginPath();
            graphics.moveTo(9, 10);
            graphics.lineTo(12, 7);
            graphics.lineTo(15, 10);
            graphics.lineTo(18, 7);
            graphics.lineTo(21, 10);
            graphics.stroke();
            graphics.strokeRect(6, 13, 3, 3);
            graphics.strokeRect(11, 13, 3, 3);
            graphics.strokeRect(16, 13, 3, 3);
        } else if (building instanceof Park) {
            graphics.fillOval(3, 5, 10, 9);
            graphics.fillOval(10, 3, 10, 10);
            graphics.fillOval(8, 9, 9, 8);
            graphics.strokeLine(12, 13, 12, 21);
            graphics.strokeLine(8, 21, 16, 21);
        } else if (building instanceof PowerPlant) {
            graphics.strokeRect(3, 11, 18, 9);
            graphics.strokeRect(5, 6, 4, 5);
            graphics.strokeRect(15, 5, 3, 6);
            graphics.beginPath();
            graphics.moveTo(12, 11);
            graphics.lineTo(9, 15);
            graphics.lineTo(12, 15);
            graphics.lineTo(10, 19);
            graphics.lineTo(15, 14);
            graphics.lineTo(12, 14);
            graphics.closePath();
            graphics.fill();
        }

        graphics.restore();
    }

    private void drawRoadIcon(
            GraphicsContext graphics, CityGrid modelGrid, int x, int y, Pane visualCell) {
        boolean north = isRoadAt(modelGrid, x, y - 1);
        boolean east = isRoadAt(modelGrid, x + 1, y);
        boolean south = isRoadAt(modelGrid, x, y + 1);
        boolean west = isRoadAt(modelGrid, x - 1, y);
        updateRoadDirectionClasses(visualCell, north, east, south, west);

        double size = Math.min(visualCell.getWidth(), visualCell.getHeight()) * 0.9;
        if (size <= 0) {
            return;
        }
        double offsetX = (visualCell.getWidth() - size) / 2;
        double offsetY = (visualCell.getHeight() - size) / 2;
        graphics.save();
        graphics.translate(offsetX, offsetY);
        graphics.scale(size / 24, size / 24);

        if (!(north || east || south || west)) {
            east = true;
            west = true;
        }
        graphics.setLineCap(javafx.scene.shape.StrokeLineCap.BUTT);
        graphics.setStroke(Color.web("#46515d"));
        graphics.setLineWidth(8);
        graphics.beginPath();
        graphics.moveTo(12, 12);
        if (north) graphics.lineTo(12, 0);
        graphics.moveTo(12, 12);
        if (east) graphics.lineTo(24, 12);
        graphics.moveTo(12, 12);
        if (south) graphics.lineTo(12, 24);
        graphics.moveTo(12, 12);
        if (west) graphics.lineTo(0, 12);
        graphics.stroke();

        graphics.setStroke(Color.web("#f3f4f6"));
        graphics.setLineWidth(1.2);
        graphics.setLineDashes(2.2, 2.2);
        graphics.beginPath();
        graphics.moveTo(12, 12);
        if (north) graphics.lineTo(12, 0);
        graphics.moveTo(12, 12);
        if (east) graphics.lineTo(24, 12);
        graphics.moveTo(12, 12);
        if (south) graphics.lineTo(12, 24);
        graphics.moveTo(12, 12);
        if (west) graphics.lineTo(0, 12);
        graphics.stroke();
        graphics.setLineDashes();
        graphics.restore();
    }

    private static void updateRoadDirectionClasses(
            Pane visualCell, CityGrid modelGrid, int x, int y) {
        updateRoadDirectionClasses(
                visualCell,
                isRoadAt(modelGrid, x, y - 1),
                isRoadAt(modelGrid, x + 1, y),
                isRoadAt(modelGrid, x, y + 1),
                isRoadAt(modelGrid, x - 1, y));
    }

    private static void updateRoadDirectionClasses(
            Pane visualCell, boolean north, boolean east, boolean south, boolean west) {
        addRoadDirectionClass(visualCell, "road-north", north);
        addRoadDirectionClass(visualCell, "road-east", east);
        addRoadDirectionClass(visualCell, "road-south", south);
        addRoadDirectionClass(visualCell, "road-west", west);
    }

    private static boolean isRoadAt(CityGrid grid, int x, int y) {
        return grid.isInside(x, y) && grid.getCell(x, y).getBuilding() instanceof Road;
    }

    private static void addRoadDirectionClass(Pane cell, String styleClass, boolean connected) {
        if (connected && !cell.getStyleClass().contains(styleClass)) {
            cell.getStyleClass().add(styleClass);
        }
    }

    /** Chiamato automaticamente da JavaFX dopo aver caricato l'FXML. */
    @FXML
    private void initialize() {
        createGrid();
        createBuildingButtons();
        createPolicyButtons();
        setupPolicyNotifications();
        createSettingsMenu();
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
                        closeBuildingInfoPanel();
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
        hideBuildingInfoPanel();
        hideBuildingDetailPanel();
        resetBuildingDetailSelection();
        clearSelectedVisualCell();
    }

    private void hideBuildingInfoPanel() {
        if (buildingInfoPanel != null) {
            buildingInfoPanel.setVisible(false);
            buildingInfoPanel.setManaged(false);
        }
        if (buildingInfoContent != null) {
            buildingInfoContent.getChildren().clear();
        }
        selectedBuildingInformation = Collections.emptyMap();
    }

    private void createSettingsMenu() {
        MenuItem changePolicy = new MenuItem("Cambia policy");
        changePolicy.setOnAction(event -> showPolicyDialog());

        MenuItem saveAndExit = new MenuItem("Salva ed esci");
        saveAndExit.setOnAction(event -> saveAndExit());

        MenuItem exitWithoutSaving = new MenuItem("Esci senza salvare");
        exitWithoutSaving.setOnAction(event -> confirmExitWithoutSaving());

        settingsMenu = new ContextMenu(changePolicy, saveAndExit, exitWithoutSaving);
    }

    private void showPolicyDialog() {
        ChoiceDialog<PolicyType> dialog = new ChoiceDialog<>(
                gameController.getPolicyType(), PolicyType.values());
        dialog.setTitle("Cambia policy");
        dialog.setHeaderText("Seleziona la policy attiva");
        dialog.setContentText("Policy:");
        dialog.initOwner(settingsButton.getScene().getWindow());
        dialog.showAndWait().ifPresent(policyType -> {
            gameController.setPolicyType(policyType);
            statusDashboardController.updatePolicy(policyType);
        });
    }

    @FXML
    private void onOpenSettingsMenu() {
        if (settingsMenu.isShowing()) {
            settingsMenu.hide();
        } else {
            settingsMenu.show(settingsButton, Side.TOP, 0, 0);
        }
    }

    private void saveAndExit() {
        TextInputDialog dialog = new TextInputDialog(gameName);
        dialog.setTitle("Salva la partita");
        dialog.setHeaderText("Scegli un nome per il salvataggio");
        dialog.setContentText("Nome:");
        dialog.initOwner(settingsButton.getScene().getWindow());

        dialog.showAndWait().ifPresent(name -> {
            try {
                Path savePath = SaveManager.createSavePath(
                        name,
                        Path.of(System.getProperty("user.dir"), "saves"),
                        LocalDateTime.now()
                );
                gameController.save(savePath.toString());
                returnToMainMenu();
            } catch (IOException | IllegalArgumentException e) {
                Alert alert = new Alert(
                        Alert.AlertType.ERROR,
                        "Impossibile salvare la partita: " + e.getMessage(),
                        ButtonType.OK
                );
                alert.setTitle("Errore di salvataggio");
                alert.setHeaderText(null);
                alert.initOwner(settingsButton.getScene().getWindow());
                alert.showAndWait();
            }
        });
    }

    private void confirmExitWithoutSaving() {
        ButtonType exit = new ButtonType("Esci", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Annulla", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION,
                "I progressi della partita andranno persi.",
                exit,
                cancel
        );
        confirmation.setTitle("Esci senza salvare");
        confirmation.setHeaderText("Tornare al menu principale?");
        confirmation.setContentText("I progressi della partita andranno persi.");
        confirmation.initOwner(settingsButton.getScene().getWindow());

        if (confirmation.showAndWait().filter(exit::equals).isPresent()) {
            returnToMainMenu();
        }
    }

    private void returnToMainMenu() {
        try {
            Parent mainMenu = new FXMLLoader(Objects.requireNonNull(
                    getClass().getResource("/com/citylogic/view/main-menu.fxml"))).load();
            Stage stage = (Stage) gridHolder.getScene().getWindow();

            gameController.getCity().removeObserver(this);
            gridHolder.getScene().setRoot(mainMenu);
            stage.setMaximized(false);
        } catch (IOException e) {
            Alert alert = new Alert(
                    Alert.AlertType.ERROR,
                    "Impossibile tornare al menu principale: " + e.getMessage(),
                    ButtonType.OK
            );
            alert.setTitle("Errore");
            alert.setHeaderText(null);
            alert.initOwner(settingsButton.getScene().getWindow());
            alert.showAndWait();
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
                final int cx = x;
                final int cy = y;
                Pane cell = new Pane();
                cell.getStyleClass().add("grid-cell");
                Canvas icon = new Canvas();
                icon.widthProperty().bind(cell.widthProperty());
                icon.heightProperty().bind(cell.heightProperty());
                icon.setMouseTransparent(true);
                icon.widthProperty().addListener(
                        (observable, oldWidth, newWidth) -> redrawBuildingIcon(cx, cy));
                icon.heightProperty().addListener(
                        (observable, oldHeight, newHeight) -> redrawBuildingIcon(cx, cy));
                buildingIcons[x][y] = icon;
                cell.getChildren().add(icon);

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
     * - senza strumento attivo apre i pannelli contestuali su cella occupata (AC 1)
     *   oppure chiude eventuali pannelli aperti su cella vuota (AC 3).
     */
    private void onCellClicked(int x, int y) {
        clearErrorFeedback();

        BuildingType selectedType = getSelectedBuildingType();
        if (selectedType == null) {
            handleInspectCell(x, y);
            return;
        }

        hideBuildingDetailPanel();
        closeBuildingInfoPanel();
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
            closeBuildingInfoPanel();
            selectVisualCell(x, y);
            return;
        }

        CityGrid modelGrid = gameController.getCity().getCityGrid();
        if (!modelGrid.isInside(x, y)) {
            hideBuildingDetailPanel();
            closeBuildingInfoPanel();
            return;
        }

        Building building = modelGrid.getCell(x, y).getBuilding();
        if (building == null) {
            hideBuildingDetailPanel();
            closeBuildingInfoPanel();
            return;
        }

        selectVisualCell(x, y);
        selectedBuildingX = x;
        selectedBuildingY = y;
        openBuildingDetailPanel(building, x, y);
        showBuildingInformation(building);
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
        hideBuildingDetailPanel();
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
            closeBuildingInfoPanel();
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
            closeBuildingInfoPanel();
        } catch (RuntimeException e) {
            showBuildingDetailError("Impossibile rimuovere: " + e.getMessage());
        }
    }

    @FXML
    private void onCloseBuildingDetail() {
        hideBuildingDetailPanel();
        closeBuildingInfoPanel();
    }

    private void hideBuildingDetailPanel() {
        if (buildingDetailPanel != null) {
            setPanelVisible(buildingDetailPanel, false);
        }
        if (buildingDetailHint != null) {
            buildingDetailHint.getStyleClass().remove("hint-error");
            buildingDetailHint.setText("");
        }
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
                hideBuildingInfoPanel();
                resetBuildingDetailSelection();
            }
        } else if (panel != buildingDetailPanel) {
            hideBuildingInfoPanel();
            resetBuildingDetailSelection();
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
    public void showStatus(double budget, int population, double happiness,
                           double pollution, int tick) {
        statusDashboardController.updateMetrics(
                budget, population, happiness, pollution, tick);
    }
}