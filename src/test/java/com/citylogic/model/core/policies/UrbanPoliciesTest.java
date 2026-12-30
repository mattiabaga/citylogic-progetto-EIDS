package com.citylogic.model.core.policies;

import com.citylogic.model.GameController;
import com.citylogic.model.core.City;
import com.citylogic.model.core.CityState;
import com.citylogic.model.core.EventCategory;
import com.citylogic.model.core.GameEvent;
import com.citylogic.model.core.PolicyManager;
import com.citylogic.model.infrastructure.BuildingType;
import com.citylogic.model.observer.MetricType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UrbanPoliciesTest {

    private GameController createPopulatedController() {
        GameController controller = new GameController();
        City city = controller.getCity();
        city.getCityState().update(MetricType.HAPPINESS, 50.0);
        city.applyTickResults(0, 50.0, 0.0, 0.0, 2000.0);

        controller.buildBuilding(BuildingType.ROAD, 0, 0);
        controller.buildBuilding(BuildingType.ROAD, 1, 0);
        controller.buildBuilding(BuildingType.ROAD, 2, 0);
        controller.buildBuilding(BuildingType.POWER_PLANT, 0, 1);
        controller.buildBuilding(BuildingType.HOUSE, 1, 1);
        controller.buildBuilding(BuildingType.FACTORY, 2, 1);

        // Budget residuo 1050.0; reddito base 81.5, inquinamento base 13.0, felicità base 59.22
        city.getCityState().update(MetricType.POPULATION, 20);
        return controller;
    }

    @Test
    void newUrbanPoliciesDifferentiateMetricsComparedToBaselineAndEachOther() {
        GameController taxController = createPopulatedController();
        GameController envController = createPopulatedController();
        GameController incentivesController = createPopulatedController();

        taxController.setPolicy(new TaxPolicy());
        envController.setPolicy(new EnvironmentalRegulationPolicy());
        incentivesController.setPolicy(new IncentivesPolicy());

        taxController.nextTick();
        envController.nextTick();
        incentivesController.nextTick();

        City taxCity = taxController.getCity();
        City envCity = envController.getCity();
        City incentivesCity = incentivesController.getCity();

        // TaxPolicy: +20% ricavi positivi, -8.0 felicità, inquinamento invariato
        assertEquals(13.0, taxCity.getCityState().getPollution(), 0.0001);
        assertEquals(51.22, taxCity.getCityState().getHappiness(), 0.0001);
        assertEquals(97.8, taxCity.getCityState().getIncome(), 0.0001);
        assertEquals(1147.8, taxCity.getBudget(), 0.0001);

        // EnvironmentalRegulationPolicy: -35% inquinamento, +3.0 felicità, -15% ricavi positivi
        assertEquals(8.45, envCity.getCityState().getPollution(), 0.0001);
        assertEquals(62.22, envCity.getCityState().getHappiness(), 0.0001);
        assertEquals(69.275, envCity.getCityState().getIncome(), 0.0001);
        assertEquals(1119.275, envCity.getBudget(), 0.0001);

        // IncentivesPolicy: +8.0 felicità, -12% ricavi positivi, inquinamento invariato
        assertEquals(13.0, incentivesCity.getCityState().getPollution(), 0.0001);
        assertEquals(67.22, incentivesCity.getCityState().getHappiness(), 0.0001);
        assertEquals(71.72, incentivesCity.getCityState().getIncome(), 0.0001);
        assertEquals(1121.72, incentivesCity.getBudget(), 0.0001);
    }

    @Test
    void policiesCanBeActivatedSwitchedDeactivatedAndReactivatedDynamically() {
        GameController controller = createPopulatedController();
        City city = controller.getCity();
        PolicyManager policyManager = city.getPolicyManager();

        // 1. Attivazione TaxPolicy
        controller.setPolicy(new TaxPolicy());
        assertTrue(policyManager.hasActivePolicy());
        controller.nextTick();
        assertEquals(97.8, city.getCityState().getIncome(), 0.0001);
        assertEquals(1147.8, city.getBudget(), 0.0001);

        // 2. Disattivazione dinamica
        controller.deactivatePolicy();
        assertFalse(policyManager.hasActivePolicy());
        assertNull(policyManager.getPolicy());
        GameEvent lastEvent = city.getEvents().get(city.getEvents().size() - 1);
        assertEquals(EventCategory.POLICY, lastEvent.category());
        assertEquals("Policy disattivata: Tasse Urbane", lastEvent.message());

        // 3. Tick successivo senza policy: nessun moltiplicatore attivo
        controller.nextTick();
        assertEquals(13.0, city.getCityState().getPollution(), 0.0001);
        assertEquals(60.196, city.getCityState().getHappiness(), 0.0001);
        assertEquals(81.5, city.getCityState().getIncome(), 0.0001);
        assertEquals(1229.3, city.getBudget(), 0.0001);

        // 4. Riattivazione di EnvironmentalRegulationPolicy sullo stesso motore
        controller.setPolicy(new EnvironmentalRegulationPolicy());
        assertTrue(policyManager.hasActivePolicy());
        controller.nextTick();
        assertEquals(8.45, city.getCityState().getPollution(), 0.0001);
        assertEquals(70.3768, city.getCityState().getHappiness(), 0.0001);
        assertEquals(69.275, city.getCityState().getIncome(), 0.0001);
        assertEquals(1298.575, city.getBudget(), 0.0001);
    }

    @Test
    void deactivatePolicyWhenNoneIsActiveIsNoOpAndDoesNotLogEvent() {
        City city = new City();

        city.deactivatePolicy();
        assertFalse(city.getPolicyManager().hasActivePolicy());
        assertTrue(city.getEvents().isEmpty());

        city.setPolicy(new TaxPolicy());
        assertEquals(1, city.getEvents().size());

        city.deactivatePolicy();
        assertEquals(2, city.getEvents().size());

        city.deactivatePolicy();
        assertEquals(2, city.getEvents().size());
    }

    @Test
    void taxAndIncentivePoliciesRespectBoundsAndEmptyCitySafety() {
        CityState low = new CityState(0, 3.0, 10.0, 0.0, -10.0);
        new TaxPolicy().applyToMetrics(low);
        assertEquals(0.0, low.getHappiness(), 0.0001);
        assertEquals(10.0, low.getPollution(), 0.0001);
        assertEquals(-10.0, low.getIncome(), 0.0001);

        CityState high = new CityState(0, 96.0, 0.0, 0.0, 50.0);
        new IncentivesPolicy().applyToMetrics(high);
        assertEquals(100.0, high.getHappiness(), 0.0001);
        assertEquals(0.0, high.getPollution(), 0.0001);
        assertEquals(44.0, high.getIncome(), 0.0001);

        CityState clean = new CityState(0, 99.0, 0.0, 0.0, 0.0);
        new EnvironmentalRegulationPolicy().applyToMetrics(clean);
        assertEquals(100.0, clean.getHappiness(), 0.0001);
        assertEquals(0.0, clean.getPollution(), 0.0001);
        assertEquals(0.0, clean.getIncome(), 0.0001);

        GameController emptyController = new GameController();
        emptyController.setPolicy(new TaxPolicy());
        emptyController.nextTick();
        assertEquals(12.0, emptyController.getCity().getCityState().getHappiness(), 0.0001);

        emptyController.setPolicy(new EnvironmentalRegulationPolicy());
        emptyController.nextTick();
        assertEquals(32.6, emptyController.getCity().getCityState().getHappiness(), 0.0001);

        emptyController.setPolicy(new IncentivesPolicy());
        emptyController.nextTick();
        assertEquals(54.08, emptyController.getCity().getCityState().getHappiness(), 0.0001);

        emptyController.deactivatePolicy();
        emptyController.nextTick();
        assertEquals(63.264, emptyController.getCity().getCityState().getHappiness(), 0.0001);
    }

    @Test
    void policyManagerClearAndHasActivePolicyWorkCorrectly() {
        PolicyManager manager = new PolicyManager();
        assertFalse(manager.hasActivePolicy());
        assertNull(manager.getPolicy());

        manager.setPolicy(new TaxPolicy());
        assertTrue(manager.hasActivePolicy());
        assertInstanceOf(TaxPolicy.class, manager.getPolicy());

        manager.clearPolicy();
        assertFalse(manager.hasActivePolicy());
        assertNull(manager.getPolicy());
    }
}