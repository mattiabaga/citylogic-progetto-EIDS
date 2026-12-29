package com.citylogic.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

import com.citylogic.model.GameController;
import com.citylogic.model.infrastructure.SaveManager;
import com.citylogic.model.infrastructure.SaveManager.SaveEntry;

/**
 * Controller del menù principale (main-menu.fxml).
 */
public class MainMenuController {

    private static final DateTimeFormatter SAVE_TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss.SSS");

    @FXML
    private Label statusLabel;

    /** Pulsante "Nuova simulazione": apre la schermata di gioco. */
    @FXML
    private void onNewSimulation() {
        try {
            GameController gameController = new GameController();
            showGameView(gameController, gameController.getCity().getName());
        } catch (IOException e) {
            statusLabel.setText("Impossibile aprire la schermata di gioco: " + e.getMessage());
        }
    }

    private void showGameView(GameController gameController, String gameName) throws IOException {
        FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                getClass().getResource("/com/citylogic/view/game-view.fxml")));
        Parent gameView = loader.load();
        GameViewController controller = loader.getController();
        controller.setGameController(gameController, gameName);

        Stage stage = (Stage) statusLabel.getScene().getWindow();
        statusLabel.getScene().setRoot(gameView);
        stage.setMaximized(true);
    }

    /** Pulsante "Carica un salvataggio": mostra i salvataggi disponibili. */
    @FXML
    private void onLoadSave() {
        statusLabel.setText("");
        try {
            Path savesDirectory = Path.of(System.getProperty("user.dir"), "saves");
            var saves = new SaveManager().listSaves(savesDirectory);

            ListView<SaveEntry> saveList = new ListView<>();
            saveList.getItems().setAll(saves);
            saveList.setPlaceholder(new Label("Nessun salvataggio trovato."));
            saveList.setCellFactory(list -> new ListCell<>() {
                private final Label nameLabel = new Label();
                private final Label timestampLabel = new Label();
                private final HBox row = new HBox(16, nameLabel, timestampLabel);

                {
                    row.setAlignment(Pos.CENTER_LEFT);
                    nameLabel.setMaxWidth(Double.MAX_VALUE);
                    HBox.setHgrow(nameLabel, Priority.ALWAYS);
                    timestampLabel.setStyle("-fx-text-fill: #616e7c;");
                }

                @Override
                protected void updateItem(SaveEntry save, boolean empty) {
                    super.updateItem(save, empty);
                    if (empty || save == null) {
                        setGraphic(null);
                    } else {
                        nameLabel.setText(save.name());
                        timestampLabel.setText(SAVE_TIMESTAMP_FORMAT.format(save.timestamp()));
                        setGraphic(row);
                    }
                }
            });

            Dialog<SaveEntry> dialog = new Dialog<>();
            dialog.setTitle("Carica un salvataggio");
            dialog.setHeaderText("Seleziona un salvataggio da caricare");
            dialog.initOwner(statusLabel.getScene().getWindow());
            ButtonType loadButtonType = new ButtonType("Carica", ButtonBar.ButtonData.OK_DONE);
            ButtonType cancelButtonType =
                    new ButtonType("Annulla", ButtonBar.ButtonData.CANCEL_CLOSE);
            dialog.getDialogPane().getButtonTypes().setAll(loadButtonType, cancelButtonType);
            DialogPane dialogPane = dialog.getDialogPane();
            dialogPane.setContent(saveList);
            dialogPane.setPrefSize(600, 380);
            Button loadButton = (Button) dialogPane.lookupButton(loadButtonType);
            loadButton.setDisable(true);
            saveList.getSelectionModel().selectedItemProperty().addListener(
                    (observable, oldSave, selectedSave) ->
                            loadButton.setDisable(selectedSave == null));
            dialog.setResultConverter(button ->
                    button == loadButtonType ? saveList.getSelectionModel().getSelectedItem() : null);

            dialog.showAndWait().ifPresent(save -> {
                try {
                    GameController gameController = new GameController();
                    gameController.load(save.path().toString());
                    showGameView(gameController, save.name());
                } catch (IOException | IllegalArgumentException e) {
                    statusLabel.setText(
                            "Impossibile caricare il salvataggio: " + e.getMessage());
                }
            });
        } catch (IOException e) {
            statusLabel.setText("Impossibile leggere i salvataggi: " + e.getMessage());
        }
    }
}
