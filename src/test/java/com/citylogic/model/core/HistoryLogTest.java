package com.citylogic.model.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class HistoryLogTest {

    private MetricSnapshot snapshot(int tick) {
        return new MetricSnapshot(
                tick, 1000.0, 100, 75.0, 20.0
        );
    }

    @Test
    void historyStartsEmpty() {
        HistoryLog history = new HistoryLog();

        assertTrue(history.getSnapshots().isEmpty());
    }

    @Test
    void snapshotsAreStoredInChronologicalOrder() {
        HistoryLog history = new HistoryLog();

        MetricSnapshot first = snapshot(1);
        MetricSnapshot second = snapshot(2);

        history.add(first);
        history.add(second);

        assertEquals(
                List.of(first, second),
                history.getSnapshots()
        );
    }

    @Test
    void duplicateTickIsRejected() {
        HistoryLog history = new HistoryLog();

        history.add(snapshot(1));

        assertThrows(
                IllegalArgumentException.class,
                () -> history.add(snapshot(1))
        );

        assertEquals(1, history.getSnapshots().size());
    }

    @Test
    void earlierTickIsRejected() {
        HistoryLog history = new HistoryLog();

        history.add(snapshot(3));

        assertThrows(
                IllegalArgumentException.class,
                () -> history.add(snapshot(2))
        );

        assertEquals(1, history.getSnapshots().size());
    }

    @Test
    void nullSnapshotIsRejected() {
        HistoryLog history = new HistoryLog();

        assertThrows(
                IllegalArgumentException.class,
                () -> history.add(null)
        );
    }

    @Test
    void returnedHistoryCannotBeModified() {
        HistoryLog history = new HistoryLog();

        history.add(snapshot(1));

        List<MetricSnapshot> snapshots =
                history.getSnapshots();

        assertThrows(
                UnsupportedOperationException.class,
                () -> snapshots.add(snapshot(2))
        );
    }

    @Test
    void previousHistorySnapshotDoesNotChange() {
        HistoryLog history = new HistoryLog();

        history.add(snapshot(1));

        List<MetricSnapshot> previous =
                history.getSnapshots();

        history.add(snapshot(2));

        assertEquals(1, previous.size());
        assertEquals(2, history.getSnapshots().size());
    }

    @Test
    void invalidMetricsAreRejected() {

        assertThrows(IllegalArgumentException.class,
                () -> new MetricSnapshot(
                        -1, 100, 10, 50, 20));

        assertThrows(IllegalArgumentException.class,
                () -> new MetricSnapshot(
                        1, -100, 10, 50, 20));

        assertThrows(IllegalArgumentException.class,
                () -> new MetricSnapshot(
                        1, 100, -10, 50, 20));

        assertThrows(IllegalArgumentException.class,
                () -> new MetricSnapshot(
                        1, 100, 10, -50, 20));

        assertThrows(IllegalArgumentException.class,
                () -> new MetricSnapshot(
                        1, 100, 10, 50, -20));

        assertThrows(IllegalArgumentException.class,
                () -> new MetricSnapshot(
                        1, Double.NaN, 10, 50, 20));

        assertThrows(IllegalArgumentException.class,
                () -> new MetricSnapshot(
                        1, 100, 10, Double.POSITIVE_INFINITY, 20));
    }

    @Test
    void cityStartsWithEmptyHistory() {
        City city = new City();

        assertTrue(city.getMetricHistory().isEmpty());
    }
}