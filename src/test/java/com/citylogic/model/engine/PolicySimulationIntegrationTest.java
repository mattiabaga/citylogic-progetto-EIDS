package com.citylogic.model.engine;

import com.citylogic.model.GameController;
import com.citylogic.model.core.City;
import com.citylogic.model.core.CityState;
import com.citylogic.model.core.MetricSnapshot;
import com.citylogic.model.core.PolicyManager;
import com.citylogic.model.core.PolicyStrategy;
import com.citylogic.model.core.policies.GreenPolicy;
import com.citylogic.model.core.policies.IndustrialExpansionPolicy;
import com.citylogic.model.infrastructure.BuildingType;
import com.citylogic.model.observer.MetricType;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PolicySimulationIntegrationTest {

    private GameController createPopulatedController() {
        GameController controller = new GameController();
        City city = controller.getCity();
        city.getCityState().update(MetricType.HAPPINESS, 50.0);
        city.applyTickResults(0, 50.0, 0.0, 0.0, 2000.0);

        // Rete stradale (3 * 50 = 150) + centrale (500) + casa (100) + fabbrica (200) -> costo 950, budget 1050
        controller.buildBuilding(BuildingType.ROAD, 0, 0);
        controller.buildBuilding(BuildingType.ROAD, 1, 0);
        controller.buildBuilding(BuildingType.ROAD, 2, 0);
        controller.buildBuilding(BuildingType.POWER_PLANT, 0, 1);
        controller.buildBuilding(BuildingType.HOUSE, 1, 1);
        controller.buildBuilding(BuildingType.FACTORY, 2, 1);

        // 20 lavoratori: produzione fabbrica 100.0 - manutenzione 18.5 = reddito base 81.5
        // Inquinamento base = 8.0 + 1.0 + 4.0 = 13.0; felicità attesa base = 59.22
        city.getCityState().update(MetricType.POPULATION, 20);
        return controller;
    }

    @Test
    void policyDifferentiatesPollutionHappinessAndBudgetAcrossTicks() {
        GameController noneController = createPopulatedController();
        GameController greenController = createPopulatedController();
        GameController industrialController = createPopulatedController();

        greenController.setPolicy(new GreenPolicy());
        industrialController.setPolicy(new IndustrialExpansionPolicy());

        noneController.nextTick();
        greenController.nextTick();
        industrialController.nextTick();

        City noneCity = noneController.getCity();
        City greenCity = greenController.getCity();
        City industrialCity = industrialController.getCity();

        // Nessuna policy
        assertEquals(13.0, noneCity.getCityState().getPollution(), 0.0001);
        assertEquals(59.22, noneCity.getCityState().getHappiness(), 0.0001);
        assertEquals(81.5, noneCity.getCityState().getIncome(), 0.0001);
        assertEquals(1131.5, noneCity.getBudget(), 0.0001);

        // GreenPolicy: -20% inquinamento, +5.0 felicità, -10% ricavi positivi
        assertEquals(10.4, greenCity.getCityState().getPollution(), 0.0001);
        assertEquals(64.22, greenCity.getCityState().getHappiness(), 0.0001);
        assertEquals(73.35, greenCity.getCityState().getIncome(), 0.0001);
        assertEquals(1123.35, greenCity.getBudget(), 0.0001);

        // IndustrialExpansionPolicy: +25% inquinamento, -5.0 felicità, +25% ricavi positivi
        assertEquals(16.25, industrialCity.getCityState().getPollution(), 0.0001);
        assertEquals(54.22, industrialCity.getCityState().getHappiness(), 0.0001);
        assertEquals(101.875, industrialCity.getCityState().getIncome(), 0.0001);
        assertEquals(1151.875, industrialCity.getBudget(), 0.0001);

        // Lo storico dei tick registra i valori già influenzati dalla policy
        MetricSnapshot lastGreen = greenCity.getMetricHistory().get(greenCity.getMetricHistory().size() - 1);
        assertEquals(1123.35, lastGreen.budget(), 0.0001);
        assertEquals(64.22, lastGreen.happiness(), 0.0001);
        assertEquals(10.4, lastGreen.pollution(), 0.0001);
    }

    @Test
    void dynamicStrategyReplacementAndExclusivityWorkWithoutRecreatingEngine() {
        GameController controller = createPopulatedController();
        City city = controller.getCity();
        PolicyManager policyManager = city.getPolicyManager();

        // AC1: attivazione GreenPolicy senza ricreare GameController/TickEngine
        controller.setPolicy(new GreenPolicy());
        assertSame(policyManager, city.getPolicyManager());
        assertInstanceOf(GreenPolicy.class, policyManager.getPolicy());

        controller.nextTick();
        assertEquals(10.4, city.getCityState().getPollution(), 0.0001);
        assertEquals(64.22, city.getCityState().getHappiness(), 0.0001);
        assertEquals(73.35, city.getCityState().getIncome(), 0.0001);

        // AC1 + AC3: cambio a IndustrialExpansionPolicy -> disattiva automaticamente GreenPolicy
        controller.setPolicy(new IndustrialExpansionPolicy());
        assertSame(policyManager, city.getPolicyManager());
        assertInstanceOf(IndustrialExpansionPolicy.class, policyManager.getPolicy());

        controller.nextTick();
        // Nessuna sovrapposizione con GreenPolicy: si applica solo IndustrialExpansionPolicy
        assertEquals(16.25, city.getCityState().getPollution(), 0.0001);
        assertEquals(101.875, city.getCityState().getIncome(), 0.0001);
        assertEquals(65.596, city.getCityState().getHappiness(), 0.0001);
    }

    @Test
    void emptyCityWithZeroBudgetStillAdvancesTickUnderPolicies() {
        GameController controller = new GameController();
        City city = controller.getCity();

        controller.setPolicy(new GreenPolicy());
        controller.nextTick();
        assertEquals(25.0, city.getCityState().getHappiness(), 0.0001);
        assertEquals(0.0, city.getCityState().getPollution(), 0.0001);
        assertEquals(0.0, city.getBudget(), 0.0001);

        controller.setPolicy(new IndustrialExpansionPolicy());
        controller.nextTick();
        assertEquals(35.0, city.getCityState().getHappiness(), 0.0001);
        assertEquals(0.0, city.getCityState().getPollution(), 0.0001);
        assertEquals(0.0, city.getBudget(), 0.0001);
    }

    @Test
    void policyManagerRejectsNullStateAndNoOpsWithoutActivePolicy() {
        PolicyManager manager = new PolicyManager();
        assertThrows(IllegalArgumentException.class, () -> manager.applyPolicy(null));

        CityState state = new CityState(0, 50.0, 10.0, 0.0, 40.0);
        manager.applyPolicy(state);

        assertEquals(50.0, state.getHappiness(), 0.0001);
        assertEquals(10.0, state.getPollution(), 0.0001);
        assertEquals(40.0, state.getIncome(), 0.0001);
    }

    @Test
    void failingPolicyDuringTickLeavesCityStateUnchanged() {
        City city = new City();
        PolicyStrategy failingDuringTick = new PolicyStrategy() {
            @Override
            public void apply(City c) {
                // Nessun errore in attivazione
            }

            @Override
            public void applyToMetrics(CityState state) {
                throw new IllegalStateException("Errore calcolo policy");
            }
        };

        city.setPolicy(failingDuringTick);

        CityState originalState = city.getCityState();
        int originalTick = city.getTick();
        double originalBudget = city.getBudget();
        int originalHistorySize = city.getMetricHistory().size();

        AtomicInteger notifications = new AtomicInteger(0);
        city.addObserver(updated -> notifications.incrementAndGet());

        TickEngine engine = new TickEngine(city);
        assertThrows(IllegalStateException.class, engine::tick);

        assertEquals(originalTick, city.getTick());
        assertEquals(originalBudget, city.getBudget(), 0.0001);
        assertSame(originalState, city.getCityState());
        assertEquals(originalHistorySize, city.getMetricHistory().size());
        assertEquals(0, notifications.get());
    }
}