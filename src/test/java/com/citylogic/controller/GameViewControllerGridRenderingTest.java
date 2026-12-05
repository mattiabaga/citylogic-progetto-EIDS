package com.citylogic.controller;

import com.citylogic.model.GameController;
import com.citylogic.model.core.City;
import com.citylogic.model.infrastructure.BuildingType;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.layout.Pane;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class GameViewControllerGridRenderingTest {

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
    void viewRendersAllEntityTypesFromModelStateAndClearsRemovedCells() throws Exception {
        onFxThread(() -> {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                    getClass().getResource("/com/citylogic/view/game-view.fxml")));
            loader.load();

            GameViewController viewController = loader.getController();
            GameController gameController = new GameController();
            City city = gameController.getCity();
            city.applyTickResults(0, 0, 0, 0, 2000);

            viewController.setGameController(gameController);

            Field cellsField = GameViewController.class.getDeclaredField("cells");
            cellsField.setAccessible(true);
            Pane[][] visualCells = (Pane[][]) cellsField.get(viewController);

            // Rete stradale sul bordo superiore (y = 0) per dare accesso ortogonale agli edifici
            for (int x = 0; x <= 4; x++) {
                gameController.buildBuilding(BuildingType.ROAD, x, 0);
            }

            gameController.buildBuilding(BuildingType.HOUSE, 0, 1);
            assertTrue(visualCells[0][1].getStyleClass().contains("house"));
            assertTrue(visualCells[0][1].getStyleClass().contains("house-unpowered"));

            gameController.buildBuilding(BuildingType.POWER_PLANT, 1, 1);
            assertTrue(visualCells[1][1].getStyleClass().contains("power-plant"));
            assertTrue(visualCells[0][1].getStyleClass().contains("house-powered"));

            gameController.buildBuilding(BuildingType.FACTORY, 2, 1);
            assertTrue(visualCells[2][1].getStyleClass().contains("factory"));

            gameController.buildBuilding(BuildingType.SHOP, 3, 1);
            assertTrue(visualCells[3][1].getStyleClass().contains("shop"));

            gameController.buildBuilding(BuildingType.PARK, 4, 1);
            assertTrue(visualCells[4][1].getStyleClass().contains("park"));

            gameController.buildBuilding(BuildingType.ROAD, 5, 0);
            assertTrue(visualCells[5][0].getStyleClass().contains("road"));

            city.getCityGrid().getCell(5, 0).clearBuilding();
            city.applyTickResults(0, 0, 0, 0, 0);
            assertFalse(visualCells[5][0].getStyleClass().contains("road"));

            return null;
        });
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