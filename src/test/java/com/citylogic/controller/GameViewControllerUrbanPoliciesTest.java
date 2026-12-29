package com.citylogic.controller;

import com.citylogic.model.GameController;
import com.citylogic.model.core.PolicyStrategy;
import com.citylogic.model.core.policies.EnvironmentalRegulationPolicy;
import com.citylogic.model.core.policies.GreenPolicy;
import com.citylogic.model.core.policies.IncentivesPolicy;
import com.citylogic.model.core.policies.IndustrialExpansionPolicy;
import com.citylogic.model.core.policies.TaxPolicy;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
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

class GameViewControllerUrbanPoliciesTest {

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
    void uiExposesAllFivePoliciesAndAllowsDynamicDeactivation() throws Exception {
        onFxThread(() -> {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                    getClass().getResource("/com/citylogic/view/game-view.fxml")));
            loader.load();

            GameViewController viewController = loader.getController();
            GameController gameController = new GameController();
            viewController.setGameController(gameController);

            FlowPane policyButtons = getField(viewController, "policyButtons");
            Button deactivateBtn = getField(viewController, "deactivatePolicyButton");
            Label activePolicyLabel = getField(viewController, "activePolicyLabel");
            VBox banner = getField(viewController, "policyNotificationBanner");
            Label bannerMessage = getField(viewController, "policyNotificationMessage");
            Label bannerEffect = getField(viewController, "policyNotificationEffect");

            assertEquals(5, policyButtons.getChildren().size());
            assertTrue(deactivateBtn.isDisable());

            Button taxBtn = findPolicyButton(policyButtons, TaxPolicy.class);
            Button envBtn = findPolicyButton(policyButtons, EnvironmentalRegulationPolicy.class);
            Button incentivesBtn = findPolicyButton(policyButtons, IncentivesPolicy.class);
            assertNotNull(findPolicyButton(policyButtons, GreenPolicy.class));
            assertNotNull(findPolicyButton(policyButtons, IndustrialExpansionPolicy.class));

            // Attivazione e switch tra le tre nuove policy
            taxBtn.fire();
            assertEquals("Tasse Urbane", activePolicyLabel.getText());
            assertFalse(deactivateBtn.isDisable());
            assertEquals("Policy attivata: Tasse Urbane", bannerMessage.getText());

            envBtn.fire();
            assertEquals("Regolamenti Ambientali", activePolicyLabel.getText());
            assertEquals(
                    "Policy modificata: Tasse Urbane → Regolamenti Ambientali",
                    bannerMessage.getText());

            incentivesBtn.fire();
            assertEquals("Incentivi", activePolicyLabel.getText());
            assertEquals(
                    "Policy modificata: Regolamenti Ambientali → Incentivi",
                    bannerMessage.getText());

            // Disattivazione esplicita
            deactivateBtn.fire();
            assertEquals("Nessuna policy attiva", activePolicyLabel.getText());
            assertTrue(deactivateBtn.isDisable());
            assertFalse(incentivesBtn.getStyleClass().contains("policy-button-active"));
            assertTrue(banner.isVisible());
            assertEquals("Policy disattivata: Incentivi", bannerMessage.getText());
            assertFalse(bannerEffect.isVisible());

            // Chiusura e tick successivo senza duplicati
            Method dismiss = GameViewController.class.getDeclaredMethod("onDismissPolicyNotification");
            dismiss.setAccessible(true);
            dismiss.invoke(viewController);
            gameController.nextTick();
            assertFalse(banner.isVisible());

            // Riattivazione dalla UI
            taxBtn.fire();
            assertEquals("Tasse Urbane", activePolicyLabel.getText());
            assertFalse(deactivateBtn.isDisable());
            assertEquals("Policy attivata: Tasse Urbane", bannerMessage.getText());

            return null;
        });
    }

    @Test
    void deactivatePolicyFailureShowsErrorFeedback() throws Exception {
        onFxThread(() -> {
            FXMLLoader loader = new FXMLLoader(Objects.requireNonNull(
                    getClass().getResource("/com/citylogic/view/game-view.fxml")));
            loader.load();

            GameViewController viewController = loader.getController();
            GameController controller = new GameController() {
                @Override
                public void deactivatePolicy() {
                    throw new IllegalStateException("Disattivazione non consentita");
                }
            };
            viewController.setGameController(controller);

            FlowPane policyButtons = getField(viewController, "policyButtons");
            Button deactivateBtn = getField(viewController, "deactivatePolicyButton");
            Label activePolicyLabel = getField(viewController, "activePolicyLabel");
            Label policyHint = getField(viewController, "policyHint");
            VBox banner = getField(viewController, "policyNotificationBanner");
            Label bannerMessage = getField(viewController, "policyNotificationMessage");

            findPolicyButton(policyButtons, GreenPolicy.class).fire();
            assertFalse(deactivateBtn.isDisable());

            deactivateBtn.fire();
            assertEquals("Politica Verde", activePolicyLabel.getText());
            assertTrue(policyHint.getStyleClass().contains("hint-error"));
            assertTrue(banner.isVisible());
            assertTrue(banner.getStyleClass().contains("policy-notification-error"));
            assertTrue(bannerMessage.getText().contains("Disattivazione non consentita"));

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