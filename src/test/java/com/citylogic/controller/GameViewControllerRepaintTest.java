package com.citylogic.controller;

import com.citylogic.model.GameController;
import com.citylogic.model.core.City;
import com.citylogic.model.infrastructure.BuildingType;
import com.citylogic.model.observer.MetricType;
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

class GameViewControllerRepaintTest {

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
    void cellsRepaintDynamicallyAcrossBuildTickAndClearEvents() throws Exception {
        onFxThread(() -> {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                    getClass().getResource("/com/citylogic/view/game-view.fxml")));
            loader.load();

            GameViewController viewController = loader.getController();
            GameController gameController = new GameController();
            City city = gameController.getCity();
            city.getCityState().update(MetricType.HAPPINESS, 50);
            city.applyTickResults(0, 50, 0, 0, 1500);

            viewController.setGameController(gameController);

            Field cellsField = GameViewController.class.getDeclaredField("cells");
            cellsField.setAccessible(true);
            Pane[][] visualCells = (Pane[][]) cellsField.get(viewController);

            // Strade di accesso sul bordo sinistro
            gameController.buildBuilding(BuildingType.ROAD, 0, 5);
            gameController.buildBuilding(BuildingType.ROAD, 0, 6);

            // 1. Prima la centrale elettrica, poi la casa alimentata entro il raggio
            gameController.buildBuilding(BuildingType.POWER_PLANT, 1, 6);
            gameController.buildBuilding(BuildingType.HOUSE, 1, 5);
            assertTrue(visualCells[1][6].getStyleClass().contains("power-plant"));
            assertTrue(visualCells[1][5].getStyleClass().contains("house"));
            assertTrue(visualCells[1][5].getStyleClass().contains("house-powered"));
            assertFalse(visualCells[1][5].getStyleClass().contains("house-unpowered"));

            // 2. Avanzamento tick -> nessuna duplicazione di classi CSS
            gameController.nextTick();
            long houseClassCount = visualCells[1][5].getStyleClass().stream()
                    .filter("house"::equals)
                    .count();
            assertEquals(1, houseClassCount);
            assertTrue(visualCells[1][5].getStyleClass().contains("house-powered"));

            // 3. Rimozione tramite City -> ricalcola la copertura energetica e aggiorna la View
            city.removeBuilding(1, 6);
            assertFalse(visualCells[1][6].getStyleClass().contains("power-plant"));
            assertTrue(visualCells[1][5].getStyleClass().contains("house-unpowered"));
            assertFalse(visualCells[1][5].getStyleClass().contains("house-powered"));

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