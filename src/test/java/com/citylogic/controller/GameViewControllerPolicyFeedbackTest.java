package com.citylogic.controller;

import com.citylogic.model.GameController;
import com.citylogic.model.core.PolicyStrategy;
import com.citylogic.model.core.policies.GreenPolicy;
import com.citylogic.model.core.policies.IndustrialExpansionPolicy;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ToggleButton;
import javafx.scene.layout.FlowPane;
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

class GameViewControllerPolicyFeedbackTest {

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
    void policyPanelAndNotificationBannerUpdateAcrossActivationSwitchTickAndDismiss()
            throws Exception {
        onFxThread(() -> {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                    getClass().getResource("/com/citylogic/view/game-view.fxml")));
            loader.load();

            GameViewController viewController = loader.getController();
            GameController gameController = new GameController();
            viewController.setGameController(gameController);

            ToggleButton policyToggle = getField(viewController, "policyToggle");
            VBox policyPanel = getField(viewController, "policyPanel");
            FlowPane policyButtons = getField(viewController, "policyButtons");
            Label activePolicyLabel = getField(viewController, "activePolicyLabel");
            Label activePolicyEffectsLabel = getField(viewController, "activePolicyEffectsLabel");
            VBox banner = getField(viewController, "policyNotificationBanner");
            Label bannerMessage = getField(viewController, "policyNotificationMessage");
            Label bannerEffect = getField(viewController, "policyNotificationEffect");

            // Stato iniziale
            assertFalse(banner.isVisible());
            assertEquals("Nessuna policy attiva", activePolicyLabel.getText());

            // Apertura pannello Policy
            policyToggle.fire();
            assertTrue(policyPanel.isVisible());

            Button greenBtn = findPolicyButton(policyButtons, GreenPolicy.class);
            Button industrialBtn = findPolicyButton(policyButtons, IndustrialExpansionPolicy.class);

            // 1. Attivazione Politica Verde
            greenBtn.fire();
            assertEquals("Politica Verde", activePolicyLabel.getText());
            assertEquals(new GreenPolicy().getEffectDescription(), activePolicyEffectsLabel.getText());
            assertTrue(greenBtn.getStyleClass().contains("policy-button-active"));
            assertFalse(industrialBtn.getStyleClass().contains("policy-button-active"));
            assertTrue(banner.isVisible());
            assertEquals("Policy attivata: Politica Verde", bannerMessage.getText());
            assertEquals(new GreenPolicy().getEffectDescription(), bannerEffect.getText());

            // 2. Cambio a Espansione Industriale
            industrialBtn.fire();
            assertEquals("Espansione Industriale", activePolicyLabel.getText());
            assertEquals(new IndustrialExpansionPolicy().getEffectDescription(), activePolicyEffectsLabel.getText());
            assertFalse(greenBtn.getStyleClass().contains("policy-button-active"));
            assertTrue(industrialBtn.getStyleClass().contains("policy-button-active"));
            assertEquals(
                    "Policy modificata: Politica Verde → Espansione Industriale",
                    bannerMessage.getText());
            assertFalse(banner.getStyleClass().contains("policy-notification-error"));

            // 3. Chiusura manuale e avanzamento tick -> nessuna notifica duplicata
            Method dismiss = GameViewController.class.getDeclaredMethod("onDismissPolicyNotification");
            dismiss.setAccessible(true);
            dismiss.invoke(viewController);
            assertFalse(banner.isVisible());

            gameController.nextTick();
            assertFalse(banner.isVisible());
            assertEquals("Espansione Industriale", activePolicyLabel.getText());

            return null;
        });
    }

    @Test
    void failedPolicyApplicationDisplaysErrorFeedbackAndPreservesActivePolicy()
            throws Exception {
        onFxThread(() -> {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                    getClass().getResource("/com/citylogic/view/game-view.fxml")));
            loader.load();

            GameViewController viewController = loader.getController();
            GameController failingController = new GameController() {
                @Override
                public void setPolicy(PolicyStrategy p) {
                    throw new IllegalStateException("Policy non applicabile");
                }
            };
            viewController.setGameController(failingController);

            FlowPane policyButtons = getField(viewController, "policyButtons");
            Label activePolicyLabel = getField(viewController, "activePolicyLabel");
            Label policyHint = getField(viewController, "policyHint");
            VBox banner = getField(viewController, "policyNotificationBanner");
            Label bannerMessage = getField(viewController, "policyNotificationMessage");

            Button greenBtn = findPolicyButton(policyButtons, GreenPolicy.class);
            greenBtn.fire();

            assertEquals("Nessuna policy attiva", activePolicyLabel.getText());
            assertTrue(policyHint.getStyleClass().contains("hint-error"));
            assertTrue(policyHint.getText().contains("Policy non applicabile"));
            assertTrue(banner.isVisible());
            assertTrue(banner.getStyleClass().contains("policy-notification-error"));
            assertTrue(bannerMessage.getText().contains("Policy non applicabile"));

            return null;
        });
    }

    private static Button findPolicyButton(FlowPane container, Class<? extends PolicyStrategy> policyClass) {
        for (Node node : container.getChildren()) {
            if (node instanceof Button button && policyClass.isInstance(button.getUserData())) {
                return button;
            }
        }
        throw new AssertionError("Pulsante policy non trovato per " + policyClass.getSimpleName());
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