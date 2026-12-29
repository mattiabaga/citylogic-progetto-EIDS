package com.citylogic.controller;

import com.citylogic.model.GameController;
import com.citylogic.model.core.Building;
import com.citylogic.model.core.City;
import com.citylogic.model.core.buildings.*;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.event.Event;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test di integrazione JavaFX per SCRUM-151.
 *
 * Carica l'FXML reale, usa il GameController e invoca il normale handler
 * di selezione cella. In questo modo vengono verificati insieme il recupero
 * dei dati, il rendering dinamico e le azioni di chiusura del pannello.
 */
class GameViewControllerBuildingInfoTest {

    private static final int TIMEOUT_SECONDS = 10;

    @BeforeAll
    static void startJavaFxToolkit() throws Exception {
        CountDownLatch started = new CountDownLatch(1);

        try {
            Platform.startup(started::countDown);
        } catch (IllegalStateException alreadyStarted) {
            // Il toolkit JavaFX è già stato avviato da un altro test.
            started.countDown();
        }

        assertTrue(started.await(TIMEOUT_SECONDS, TimeUnit.SECONDS),
                "JavaFX Toolkit non si è avviato in tempo");
        Platform.setImplicitExit(false);
    }

    @Test
    void clickingEachBuildingTypeRendersItsPolymorphicInformation() throws Exception {
        onFxThread(() -> {
            TestContext context = createContext();

            Building[] buildings = {
                    new House("H1", 100, 5.0, 2.0, 10),
                    new Shop("S1", 200, 8.0, 3.0, 25.0),
                    new FactoryBuilding("F1", 300, 12.0, 9.0, 5, 80.0),
                    new PowerPlant("P1", 400, 15.0, 20.0, 100.0, 4),
                    new Park("PA1", 50, 1.0, 0.0, 7.5),
                    new Road("R1", 10, 0.0, 0.0)
            };

            for (int i = 0; i < buildings.length; i++) {
                int x = i;
                int y = 2;
                Building building = buildings[i];

                context.gameController.getCity()
                        .getCityGrid()
                        .getCell(x, y)
                        .setBuilding(building);

                invokeOnCellClicked(context.controller, x, y);

                assertTrue(context.infoPanel.isVisible(),
                        "Il pannello deve aprirsi per " + building.getClass().getSimpleName());
                assertTrue(context.infoPanel.isManaged());

                assertEquals("Edificio: " + building.getId(), context.title.getText());
                assertEquals(building.getInformation(), readRenderedInformation(context.content),
                        "Il pannello deve mostrare i dati restituiti dal tipo concreto "
                                + building.getClass().getSimpleName());
            }

            return null;
        });
    }

    @Test
    void clickingAnEmptyCellClosesThePanelAndClearsInformation() throws Exception {
        onFxThread(() -> {
            TestContext context = createContext();
            context.gameController.getCity().getCityGrid()
                    .getCell(1, 1)
                    .setBuilding(new House("H1", 100, 5.0, 2.0, 10));

            invokeOnCellClicked(context.controller, 1, 1);
            assertTrue(context.infoPanel.isVisible());

            invokeOnCellClicked(context.controller, 2, 2);

            assertFalse(context.infoPanel.isVisible());
            assertFalse(context.infoPanel.isManaged());
            assertTrue(context.content.getChildren().isEmpty());
            assertTrue(readSelectedInformation(context.controller).isEmpty());

            Pane[][] cells = getCells(context.controller);
            assertFalse(cells[1][1].getStyleClass().contains("selected"),
                    "La cella dell'edificio precedentemente selezionato non deve restare evidenziata");
            return null;
        });
    }

    @Test
    void closeButtonClosesThePanelAndClearsInformation() throws Exception {
        onFxThread(() -> {
            TestContext context = createContextWithHouse();

            assertTrue(context.infoPanel.isVisible());
            assertNotNull(context.closeButton,
                    "Il pulsante X deve essere presente nell'FXML");
            context.closeButton.fire();

            assertFalse(context.infoPanel.isVisible());
            assertFalse(context.infoPanel.isManaged());
            assertTrue(context.content.getChildren().isEmpty());
            assertTrue(readSelectedInformation(context.controller).isEmpty());
            assertNoHighlightedCell(context.controller);
            return null;
        });
    }

    @Test
    void escapeClosesThePanelAndClearsInformation() throws Exception {
        onFxThread(() -> {
            TestContext context = createContextWithHouse();

            assertTrue(context.infoPanel.isVisible());

            Event.fireEvent(context.scene, new KeyEvent(
                    KeyEvent.KEY_PRESSED,
                    "",
                    "",
                    KeyCode.ESCAPE,
                    false,
                    false,
                    false,
                    false
            ));

            assertFalse(context.infoPanel.isVisible());
            assertFalse(context.infoPanel.isManaged());
            assertTrue(context.content.getChildren().isEmpty());
            assertTrue(readSelectedInformation(context.controller).isEmpty());
            assertNoHighlightedCell(context.controller);
            return null;
        });
    }

    @Test
    void cityNotificationRefreshesTheInformationWhileThePanelIsOpen() throws Exception {
        onFxThread(() -> {
            TestContext context = createContext();
            House house = new House("H1", 100, 5.0, 2.0, 10);
            context.gameController.getCity().getCityGrid()
                    .getCell(1, 1)
                    .setBuilding(house);

            context.controller.update(context.gameController.getCity());
            invokeOnCellClicked(context.controller, 1, 1);

            assertEquals("Assente",
                    readRenderedInformation(context.content).get("Copertura energetica"));

            house.setHasEnergy(true);
            context.gameController.getCity().applyTickResults(0, 0.0, 0.0, 0.0, 0.0);

            assertEquals("Presente",
                    readRenderedInformation(context.content).get("Copertura energetica"),
                    "Il pannello aperto deve ricaricare i dati quando City notifica un aggiornamento");
            return null;
        });
    }

    private static TestContext createContextWithHouse() throws Exception {
        TestContext context = createContext();
        context.gameController.getCity().getCityGrid()
                .getCell(1, 1)
                .setBuilding(new House("H1", 100, 5.0, 2.0, 10));
        context.controller.update(context.gameController.getCity());
        invokeOnCellClicked(context.controller, 1, 1);
        return context;
    }

    private static TestContext createContext() throws Exception {
        URL resource = GameViewControllerBuildingInfoTest.class
                .getResource("/com/citylogic/view/game-view.fxml");
        assertNotNull(resource, "game-view.fxml deve essere disponibile nel classpath");

        FXMLLoader loader = new FXMLLoader(resource);
        Parent root = loader.load();
        GameViewController controller = loader.getController();
        GameController gameController = new GameController();

        Scene scene = new Scene(root);
        controller.setGameController(gameController);

        VBox infoPanel = (VBox) getField(controller, "buildingInfoPanel");
        VBox content = (VBox) getField(controller, "buildingInfoContent");
        Label title = (Label) getField(controller, "buildingInfoTitle");
        Button closeButton = findCloseButton(root);

        return new TestContext(
                controller,
                gameController,
                scene,
                infoPanel,
                content,
                title,
                closeButton
        );
    }

    private static Button findCloseButton(Node node) {
        if (node instanceof Button button && "×".equals(button.getText())) {
            return button;
        }

        if (node instanceof Parent parent) {
            for (Node child : parent.getChildrenUnmodifiable()) {
                Button found = findCloseButton(child);
                if (found != null) {
                    return found;
                }
            }
        }

        return null;
    }

    private static Map<String, String> readRenderedInformation(VBox content) {
        Map<String, String> rendered = new LinkedHashMap<>();

        for (Node node : content.getChildren()) {
            assertInstanceOf(HBox.class, node);
            HBox row = (HBox) node;
            assertEquals(2, row.getChildren().size());

            Label name = assertInstanceOf(Label.class, row.getChildren().get(0));
            Label value = assertInstanceOf(Label.class, row.getChildren().get(1));
            rendered.put(name.getText(), value.getText());
        }

        return rendered;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, String> readSelectedInformation(
            GameViewController controller) throws Exception {
        return (Map<String, String>) getField(controller, "selectedBuildingInformation");
    }

    private static Pane[][] getCells(GameViewController controller) throws Exception {
        return (Pane[][]) getField(controller, "cells");
    }

    private static void assertNoHighlightedCell(GameViewController controller)
            throws Exception {
        for (Pane[] column : getCells(controller)) {
            for (Pane cell : column) {
                assertFalse(cell.getStyleClass().contains("selected"),
                        "Dopo la chiusura non deve rimanere selezionata alcuna cella");
            }
        }
    }

    private static void invokeOnCellClicked(GameViewController controller, int x, int y)
            throws Exception {
        Method method = GameViewController.class
                .getDeclaredMethod("onCellClicked", int.class, int.class);
        method.setAccessible(true);

        try {
            method.invoke(controller, x, y);
        } catch (InvocationTargetException exception) {
            Throwable cause = exception.getCause();
            if (cause instanceof Exception checked) {
                throw checked;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            throw exception;
        }
    }

    private static Object getField(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static <T> T onFxThread(Callable<T> action) throws Exception {
        if (Platform.isFxApplicationThread()) {
            return action.call();
        }

        FutureTask<T> task = new FutureTask<>(action);
        Platform.runLater(task);
        return task.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    private static final class TestContext {
        private final GameViewController controller;
        private final GameController gameController;
        private final Scene scene;
        private final VBox infoPanel;
        private final VBox content;
        private final Label title;
        private final Button closeButton;

        private TestContext(GameViewController controller,
                            GameController gameController,
                            Scene scene,
                            VBox infoPanel,
                            VBox content,
                            Label title,
                            Button closeButton) {
            this.controller = controller;
            this.gameController = gameController;
            this.scene = scene;
            this.infoPanel = infoPanel;
            this.content = content;
            this.title = title;
            this.closeButton = closeButton;
        }
    }
}
