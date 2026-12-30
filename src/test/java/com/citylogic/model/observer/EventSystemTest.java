package com.citylogic.model.observer;

import com.citylogic.model.GameController;
import com.citylogic.model.core.City;
import com.citylogic.model.core.EventCategory;
import com.citylogic.model.core.GameEvent;
import com.citylogic.model.core.PolicyStrategy;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.core.policies.GreenPolicy;
import com.citylogic.model.core.policies.IndustrialExpansionPolicy;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EventSystemTest {

    @Test
    void notifiesActivationChangeAndReapplicationWithEffects() {
        City city = new City();
        EventSystem eventSystem = new EventSystem();
        List<EventSystem.PolicyNotification> received = new ArrayList<>();
        eventSystem.setOnPolicyNotification(received::add);
        city.addObserver(eventSystem);

        // 1. Attivazione Politica Verde
        city.setPolicy(new GreenPolicy());
        assertEquals(1, received.size());
        assertEquals(0, received.get(0).tick());
        assertEquals("Policy attivata: Politica Verde", received.get(0).message());
        assertEquals("Politica Verde", received.get(0).policyName());
        assertEquals(new GreenPolicy().getEffectDescription(), received.get(0).effectDescription());

        // 2. Cambio a Espansione Industriale
        city.applyTickResults(0, 0, 0, 0, 0);
        city.setPolicy(new IndustrialExpansionPolicy());
        assertEquals(2, received.size());
        assertEquals(1, received.get(1).tick());
        assertEquals(
                "Policy modificata: Politica Verde → Espansione Industriale",
                received.get(1).message());
        assertEquals(
                new IndustrialExpansionPolicy().getEffectDescription(),
                received.get(1).effectDescription());

        // 3. Riapplicazione della stessa policy
        city.setPolicy(new IndustrialExpansionPolicy());
        assertEquals(3, received.size());
        assertEquals("Policy riapplicata: Espansione Industriale", received.get(2).message());
        assertSame(received.get(2), eventSystem.getLastNotification());
    }

    @Test
 void ignoresNonPolicyEventsAndFailedPolicyChanges() {
     GameController controller = new GameController();
     City city = controller.getCity();
     city.applyTickResults(0, 0, 0, 0, 100);

     EventSystem eventSystem = new EventSystem();
     List<EventSystem.PolicyNotification> received = new ArrayList<>();
     eventSystem.setOnPolicyNotification(received::add);
     city.addObserver(eventSystem);

     // Tick e costruzioni non emettono notifiche di policy
     controller.nextTick();
     city.placeBuilding(new Road("R1", 50, 0.5, 0.0), 0, 0);
     assertTrue(received.isEmpty());

     // Attivazione valida seguita da un errore: la policy fallita non notifica nulla
     city.setPolicy(new GreenPolicy());
     PolicyStrategy failingPolicy = updatedCity -> {
         throw new IllegalStateException("Errore simulato");
     };
     assertThrows(IllegalStateException.class, () -> city.setPolicy(failingPolicy));
     assertEquals(1, received.size());

     // Avanzamento tick successivo non duplica la notifica già inviata
     controller.nextTick();
     assertEquals(1, received.size());
 }

    @Test
    void restoreEventsResyncsWithoutDuplicateNotifications() {
        City city = new City();
        EventSystem eventSystem = new EventSystem();
        city.addObserver(eventSystem);

        city.setPolicy(new GreenPolicy());
        assertEquals(1, eventSystem.getPolicyNotifications().size());

        List<GameEvent> restored = List.of(
                new GameEvent(0, EventCategory.POLICY, "Policy attivata: IndustrialExpansionPolicy")
        );
        city.restoreEvents(restored);

        assertEquals(1, eventSystem.getPolicyNotifications().size());
    }

    @Test
    void rejectsNullCity() {
        EventSystem eventSystem = new EventSystem();
        assertThrows(IllegalArgumentException.class, () -> eventSystem.update(null));
    }
}