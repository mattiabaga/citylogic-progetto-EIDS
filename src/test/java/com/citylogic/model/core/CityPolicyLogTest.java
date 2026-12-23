package com.citylogic.model.core;

import com.citylogic.model.GameController;
import com.citylogic.model.core.policies.GreenPolicy;
import com.citylogic.model.core.policies.IndustrialExpansionPolicy;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CityPolicyLogTest {

    @Test
    void policyActivationIsLogged() {
        GameController controller = new GameController();
        controller.nextTick();

        controller.setPolicy(new GreenPolicy());

        City city = controller.getCity();

        assertEquals(1, city.getEvents().size());

        GameEvent event = city.getEvents().get(0);

        assertEquals(city.getTick(), event.tick());
        assertEquals(EventCategory.POLICY, event.category());
        assertEquals("Policy attivata: GreenPolicy", event.message());

        assertInstanceOf(
                GreenPolicy.class,
                city.getPolicyManager().getPolicy());
    }

    @Test
    void policyChangeIsLogged() {
        City city = new City();

        city.setPolicy(new GreenPolicy());
        city.setPolicy(new IndustrialExpansionPolicy());

        assertEquals(2, city.getEvents().size());

        GameEvent event = city.getEvents().get(1);

        assertEquals(EventCategory.POLICY, event.category());

        assertEquals(
                "Policy modificata: GreenPolicy -> IndustrialExpansionPolicy",
                event.message());

        assertInstanceOf(
                IndustrialExpansionPolicy.class,
                city.getPolicyManager().getPolicy());
    }

    @Test
    void policyCanBeAppliedAgain() {
        City city = new City();
        CountingPolicy policy = new CountingPolicy();

        city.setPolicy(policy);
        city.setPolicy(policy);

        assertEquals(2, policy.applications);
        assertEquals(2, city.getEvents().size());

        assertEquals("Policy applicata: CountingPolicy",
                city.getEvents().get(1).message());
    }

    @Test
    void failedPolicyApplicationDoesNotCreateEvent() {
        City city = new City();
        GreenPolicy previous = new GreenPolicy();

        city.setPolicy(previous);

        PolicyStrategy failingPolicy = updatedCity -> {
            throw new IllegalStateException("Policy failed");
        };

        assertThrows(IllegalStateException.class, () ->
                city.setPolicy(failingPolicy));

        assertEquals(1, city.getEvents().size());
        assertSame(previous, city.getPolicyManager().getPolicy());
    }

    @Test
    void nullPolicyIsRejected() {
        City city = new City();

        assertThrows(IllegalArgumentException.class, () ->
                city.setPolicy(null));

        assertTrue(city.getEvents().isEmpty());
    }

    @Test
    void observersReceiveUpdatedPolicyHistory() {
        City city = new City();
        List<GameEvent> received = new ArrayList<>();

        city.addObserver(updatedCity ->
                received.addAll(updatedCity.getEvents()));

        city.setPolicy(new GreenPolicy());

        assertEquals(1, received.size());
        assertEquals(EventCategory.POLICY, received.get(0).category());
    }

    @Test
    void advancingTickDoesNotDuplicatePolicyEvent() {
        GameController controller = new GameController();

        controller.setPolicy(new GreenPolicy());
        controller.nextTick();

        assertEquals(1, controller.getCity().getEvents().size());
    }

    private static class CountingPolicy implements PolicyStrategy {

        private int applications;

        @Override
        public void apply(City city) {
            applications++;
        }
    }
}