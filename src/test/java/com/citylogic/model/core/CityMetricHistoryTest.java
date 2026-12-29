package com.citylogic.model.core;

import com.citylogic.model.GameController;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.observer.MetricType;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CityMetricHistoryTest {

    @Test
    void tickRecordsCurrentMetrics() {
        City city = new City();

        city.applyTickResults(120, 75, 18, 0, 500);

        MetricSnapshot expected = new MetricSnapshot(
                1, 500, 120, 75, 18
        );

        assertEquals(
                List.of(expected),
                city.getMetricHistory()
        );
    }

    @Test
    void consecutiveTicksCreateOrderedSnapshots() {
        City city = new City();

        city.applyTickResults(10, 50, 5, 0, 1000);
        city.applyTickResults(20, 60, 8, 0, -100);

        MetricSnapshot first = new MetricSnapshot(
                1, 1000, 10, 50, 5
        );

        MetricSnapshot second = new MetricSnapshot(
                2, 900, 20, 60, 8
        );

        assertEquals(
                List.of(first, second),
                city.getMetricHistory()
        );
    }

    @Test
    void previousMetricsRemainUnchanged() {
        City city = new City();

        city.applyTickResults(100, 75, 20, 0, 1000);

        MetricSnapshot original =
                city.getMetricHistory().get(0);

        city.spend(100);
        city.getCityState().update(
                MetricType.HAPPINESS, 50);

        city.applyTickResults(120, 60, 25, 0, 200);

        assertEquals(
                original,
                city.getMetricHistory().get(0)
        );

        assertEquals(1000.0, original.budget());
        assertEquals(75.0, original.happiness());
    }

    @Test
    void gameControllerAutomaticallyRecordsTicks() {
        GameController controller = new GameController();

        controller.nextTick();
        controller.nextTick();
        controller.nextTick();

        City city = controller.getCity();

        List<MetricSnapshot> history =
                city.getMetricHistory();

        assertEquals(3, history.size());
        assertEquals(1, history.get(0).tick());
        assertEquals(2, history.get(1).tick());
        assertEquals(3, history.get(2).tick());

        MetricSnapshot last = history.get(2);

        assertEquals(city.getBudget(), last.budget());

        assertEquals(
                city.getCityState().getPopulation(),
                last.population()
        );

        assertEquals(
                city.getCityState().getHappiness(),
                last.happiness()
        );

        assertEquals(
                city.getCityState().getPollution(),
                last.pollution()
        );
    }

    @Test
    void failedTickDoesNotCreateSnapshot() {
        City city = new City();

        city.applyTickResults(10, 50, 5, 0, 100);

        List<MetricSnapshot> original =
                city.getMetricHistory();

        assertThrows(IllegalStateException.class,
                () -> city.applyTickResults(
                        20, 60, 8, 0, -200));

        assertEquals(1, city.getTick());
        assertEquals(original, city.getMetricHistory());
    }

    @Test
    void observersReceiveUpdatedHistory() {
        City city = new City();

        List<MetricSnapshot> received =
                new ArrayList<>();

        city.addObserver(updatedCity ->
                received.addAll(
                        updatedCity.getMetricHistory()
                )
        );

        city.applyTickResults(10, 50, 5, 0, 100);

        assertEquals(1, received.size());
        assertEquals(1, received.get(0).tick());

        assertEquals(
                city.getMetricHistory(),
                received
        );
    }

    @Test
    void buildingActionsDoNotCreateMetricSnapshots() {
        City city = new City();

        Road road = new Road("ROAD-1", 50, 0.5, 0.0);

        city.placeBuilding(road, 0, 3);
        city.removeBuilding(0, 3);

        assertTrue(city.getMetricHistory().isEmpty());
    }
}