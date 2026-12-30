package com.citylogic.controller;

import com.citylogic.model.GameController;
import com.citylogic.model.core.Building;
import com.citylogic.model.core.City;
import com.citylogic.model.core.buildings.House;
import com.citylogic.model.core.buildings.Shop;
import com.citylogic.model.infrastructure.BuildingType;
import com.citylogic.model.core.policies.PolicyType;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.ContextMenu;
import javafx.scene.control.Label;
import javafx.scene.image.WritableImage;
import javafx.scene.SnapshotParameters;
import javafx.scene.control.MenuItem;
import javafx.scene.Scene;
import javafx.scene.layout.Pane;
import javafx.scene.Parent;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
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

         for (int x = 0; x <= 4; x++) {
             gameController.buildBuilding(BuildingType.ROAD, x, 0);
         }

         gameController.buildBuilding(BuildingType.POWER_PLANT, 1, 1);
         assertTrue(visualCells[1][1].getStyleClass().contains("power-plant"));

         gameController.buildBuilding(BuildingType.HOUSE, 0, 1);
         assertTrue(visualCells[0][1].getStyleClass().contains("house"));
         assertTrue(visualCells[0][1].getStyleClass().contains("house-powered"));

         gameController.buildBuilding(BuildingType.FACTORY, 2, 1);
         assertTrue(visualCells[2][1].getStyleClass().contains("factory"));

         gameController.buildBuilding(BuildingType.SHOP, 3, 1);
         assertTrue(visualCells[3][1].getStyleClass().contains("shop"));

         gameController.buildBuilding(BuildingType.PARK, 4, 1);
         assertTrue(visualCells[4][1].getStyleClass().contains("park"));

         gameController.buildBuilding(BuildingType.ROAD, 5, 0);
         assertTrue(visualCells[5][0].getStyleClass().contains("road"));
         assertTrue(visualCells[5][0].getStyleClass().contains("road-west"));
         assertTrue(visualCells[4][0].getStyleClass().contains("road-east"));
         assertTrue(visualCells[4][0].getStyleClass().contains("road-west"));

         city.getCityGrid().getCell(5, 0).clearBuilding();
         city.applyTickResults(0, 0, 0, 0, 0);
         assertFalse(visualCells[5][0].getStyleClass().contains("road"));
         assertFalse(visualCells[5][0].getStyleClass().contains("road-west"));
         assertFalse(visualCells[4][0].getStyleClass().contains("road-east"));

         return null;
     });
 }

 @Test
 void exitingWithoutSavingReturnsToMainMenu() throws Exception {
     onFxThread(() -> {
         FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                 getClass().getResource("/com/citylogic/view/game-view.fxml")));
         Parent gameView = loader.load();
         GameViewController controller = loader.getController();
         controller.setGameController(new GameController());

         Stage stage = new Stage();
         Scene scene = new Scene(gameView);
         stage.setScene(scene);

         Method returnToMainMenu = GameViewController.class
                 .getDeclaredMethod("returnToMainMenu");
         returnToMainMenu.setAccessible(true);
         returnToMainMenu.invoke(controller);

         assertNotNull(scene.lookup("#statusLabel"));
         assertFalse(stage.isMaximized());
         stage.close();
         return null;
     });
 }

 @Test
 void settingsMenuContainsRequestedOptions() throws Exception {
     onFxThread(() -> {
         FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                 getClass().getResource("/com/citylogic/view/game-view.fxml")));
         loader.load();

         Field menuField = GameViewController.class.getDeclaredField("settingsMenu");
         menuField.setAccessible(true);
         ContextMenu settingsMenu = (ContextMenu) menuField.get(loader.getController());

         assertEquals(
                 List.of("Cambia policy", "Salva ed esci", "Esci senza salvare"),
                 settingsMenu.getItems().stream().map(MenuItem::getText).toList()
         );
         return null;
     });
 }

 @Test
 void displaysLoadedSaveNameInBottomBar() throws Exception {
     onFxThread(() -> {
         FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                 getClass().getResource("/com/citylogic/view/game-view.fxml")));
         Parent gameView = loader.load();
         GameViewController controller = loader.getController();

         controller.setGameController(new GameController(), "Nuova Città");

         Label gameNameLabel = (Label) gameView.lookup("#gameNameLabel");
         assertEquals("Partita: Nuova Città", gameNameLabel.getText());
         return null;
     });
 }

 @Test
 void displaysCurrentPolicyNextToPollutionAndRefreshesItWhenChanged() throws Exception {
     onFxThread(() -> {
         FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                 getClass().getResource("/com/citylogic/view/game-view.fxml")));
         Parent gameView = loader.load();
         GameViewController controller = loader.getController();
         GameController gameController = new GameController();
         controller.setGameController(gameController);

         Label policyLabel = (Label) gameView.lookup("#policyLabel");
         assertEquals("Nessuna policy", policyLabel.getText());

         gameController.setPolicyType(PolicyType.GREEN);
         controller.update(gameController.getCity());

         assertEquals("Green policy", policyLabel.getText());
         return null;
     });
 }

 @Test
 void drawsDifferentIconsForDifferentBuildingTypes() throws Exception {
     onFxThread(() -> {
         Canvas houseIcon = new Canvas(24, 24);
         Canvas shopIcon = new Canvas(24, 24);
         Method drawBuildingIcon = GameViewController.class.getDeclaredMethod(
                 "drawBuildingIcon",
                 javafx.scene.canvas.GraphicsContext.class,
                 Canvas.class,
                 Building.class);
         drawBuildingIcon.setAccessible(true);
         drawBuildingIcon.invoke(null, houseIcon.getGraphicsContext2D(), houseIcon,
                 new House("HOUSE-ICON", 100, 2, 1, 50));
         drawBuildingIcon.invoke(null, shopIcon.getGraphicsContext2D(), shopIcon,
                 new Shop("SHOP-ICON", 150, 2.5, 1.5, 40));
         SnapshotParameters snapshotParameters = new SnapshotParameters();
         snapshotParameters.setFill(javafx.scene.paint.Color.BLACK);
         WritableImage houseImage = houseIcon.snapshot(snapshotParameters, new WritableImage(24, 24));
         WritableImage shopImage = shopIcon.snapshot(snapshotParameters, new WritableImage(24, 24));

         assertNotEquals(pixelColors(houseImage), pixelColors(shopImage));
         return null;
     });
 }

 private static String pixelColors(WritableImage image) {
     StringBuilder pixels = new StringBuilder();
     for (int y = 0; y < (int) image.getHeight(); y++) {
         for (int x = 0; x < (int) image.getWidth(); x++) {
             pixels.append(image.getPixelReader().getColor(x, y).toString());
         }
     }
     return pixels.toString();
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