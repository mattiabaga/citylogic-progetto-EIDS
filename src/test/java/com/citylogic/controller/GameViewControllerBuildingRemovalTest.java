package com.citylogic.controller;

import com.citylogic.model.GameController;
import com.citylogic.model.core.Building;
import com.citylogic.model.core.City;
import com.citylogic.model.core.EventCategory;
import com.citylogic.model.core.GameEvent;
import com.citylogic.model.infrastructure.BuildingType;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class GameViewControllerBuildingRemovalTest {

    private static final int TIMEOUT_SECONDS = 10;

    @BeforeAll
    static void startJavaFxToolkit() throws Exception {
        CountDownLatch started = new CountDownLatch(1);
        try {
            Platform.startup(started::countDown);
        } catch (IllegalStateException alreadyStarted) {
            started.countDown();
        }
        assertTrue(started.await(TIMEOUT_SECONDS, TimeUnit.SECONDS),
                "JavaFX Toolkit non si è avviato in tempo");
        Platform.setImplicitExit(false);
    }

    @Test
    void contextMenuOpensOnOccupiedCellsIgnoresEmptyCellsAndRemovesBuilding() throws Exception {
        onFxThread(() -> {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                    getClass().getResource("/com/citylogic/view/game-view.fxml")));
            loader.load();

            GameViewController viewController = loader.getController();
            GameController gameController = new GameController();
            City city = gameController.getCity();
            city.applyTickResults(0, 50.0, 0.0, 0.0, 2000.0); // tick = 1

            gameController.buildBuilding(BuildingType.ROAD, 0, 0);
            gameController.buildBuilding(BuildingType.ROAD, 1, 0);
            gameController.buildBuilding(BuildingType.POWER_PLANT, 0, 1);
            gameController.buildBuilding(BuildingType.HOUSE, 1, 1);
            // Budget residuo = 1300.0

            viewController.setGameController(gameController);

            Pane[][] cells = getField(viewController, "cells");
            VBox detailPanel = getField(viewController, "buildingDetailPanel");
            Label detailTitle = getField(viewController, "buildingDetailTitle");
            Label detailStats = getField(viewController, "buildingDetailStats");
            Label detailRefund = getField(viewController, "buildingDetailRefund");
            Button removeBtn = getField(viewController, "removeBuildingButton");

            Method onCellClicked = GameViewController.class
                    .getDeclaredMethod("onCellClicked", int.class, int.class);
            onCellClicked.setAccessible(true);

            // AC 3: click su cella vuota non apre alcun menu
            onCellClicked.invoke(viewController, 10, 10);
            assertFalse(detailPanel.isVisible());

            // AC 1: click su casa occupata -> evidenziazione cella + apertura dettagli
            onCellClicked.invoke(viewController, 1, 1);
            assertTrue(cells[1][1].getStyleClass().contains("selected"));
            assertTrue(detailPanel.isVisible());
            assertEquals("Casa", detailTitle.getText());
            assertTrue(detailStats.getText().contains("Alimentata"));
            assertTrue(detailRefund.getText().contains("+50 crediti"));
            assertTrue(removeBtn.isVisible());
            assertFalse(removeBtn.isDisable());

            // AC 3: cliccare una cella vuota chiude il menu precedentemente aperto
            onCellClicked.invoke(viewController, 5, 5);
            assertFalse(detailPanel.isVisible());

            // AC 1 + AC 2 + AC 4: selezione centrale elettrica e rimozione tramite pulsante
            onCellClicked.invoke(viewController, 0, 1);
            assertTrue(detailPanel.isVisible());
            assertEquals("Centrale elettrica", detailTitle.getText());
            assertTrue(detailRefund.getText().contains("+250 crediti"));

            removeBtn.fire();

            assertTrue(city.getCityGrid().getCell(0, 1).isEmpty());
            assertFalse(cells[0][1].getStyleClass().contains("power-plant"));
            assertFalse(cells[0][1].getStyleClass().contains("selected"));
            assertTrue(cells[1][1].getStyleClass().contains("house-unpowered"));
            assertFalse(detailPanel.isVisible());
            assertEquals(1550.0, city.getBudget(), 0.0001);

            GameEvent lastEvent = city.getEvents().get(city.getEvents().size() - 1);
            assertEquals(EventCategory.CONSTRUCTION, lastEvent.category());
            assertEquals(
                    "Tick 1: Demolito Centrale elettrica in (0,1) dal menu opzioni (+250 crediti)",
                    lastEvent.message());

            return null;
        });
    }

    @Test
    void buildToolTakesPrecedenceAndRemovalFailureShowsError() throws Exception {
        onFxThread(() -> {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                    getClass().getResource("/com/citylogic/view/game-view.fxml")));
            loader.load();

            GameViewController viewController = loader.getController();
            GameController controller = new GameController() {
                @Override
                public Building removeBuilding(int x, int y) {
                    throw new IllegalStateException("Rimozione bloccata");
                }
            };
            City city = controller.getCity();
            city.applyTickResults(0, 50.0, 0.0, 0.0, 1000.0);
            controller.buildBuilding(BuildingType.ROAD, 0, 0);
            controller.buildBuilding(BuildingType.ROAD, 1, 0);
            controller.buildBuilding(BuildingType.POWER_PLANT, 0, 1);
            controller.buildBuilding(BuildingType.HOUSE, 1, 1);

            viewController.setGameController(controller);

            FlowPane buildingButtons = getField(viewController, "buildingButtons");
            Label buildHint = getField(viewController, "buildHint");
            VBox detailPanel = getField(viewController, "buildingDetailPanel");
            Label detailHint = getField(viewController, "buildingDetailHint");
            Button removeBtn = getField(viewController, "removeBuildingButton");

            Method onCellClicked = GameViewController.class
                    .getDeclaredMethod("onCellClicked", int.class, int.class);
            onCellClicked.setAccessible(true);

            // Con strumento di costruzione selezionato, cliccare una cella occupata mostra errore costruzione
            ToggleButton houseToggle = findBuildButton(buildingButtons, BuildingType.HOUSE);
            houseToggle.fire();
            onCellClicked.invoke(viewController, 1, 1);
            assertFalse(detailPanel.isVisible());
            assertTrue(buildHint.getStyleClass().contains("hint-error"));

            // Senza strumento di costruzione si apre il menu dettagli; un errore lascia il menu aperto
            viewController.clearBuildingSelection();
            onCellClicked.invoke(viewController, 1, 1);
            assertTrue(detailPanel.isVisible());

            removeBtn.fire();
            assertTrue(detailPanel.isVisible());
            assertTrue(detailHint.getStyleClass().contains("hint-error"));
            assertTrue(detailHint.getText().contains("Rimozione bloccata"));
            assertFalse(city.getCityGrid().getCell(1, 1).isEmpty());

            return null;
        });
    }

    private static ToggleButton findBuildButton(FlowPane container, BuildingType type) {
        for (Node node : container.getChildren()) {
            if (node instanceof ToggleButton toggle && toggle.getUserData() == type) {
                return toggle;
            }
        }
        throw new AssertionError("Pulsante costruzione non trovato per " + type);
    }

    @SuppressWarnings("unchecked")
    private static <T> T getField(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return (T) field.get(target);
    }

    private static <T> T onFxThread(Callable<T> action) throws Exception {
        if (Platform.isFxApplicationThread()) {
            return action.call();
        }
        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }
}