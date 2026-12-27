package com.citylogic.model.infrastructure;

import com.citylogic.model.core.City;
import com.citylogic.model.core.MetricSnapshot;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MetricHistoryJsonTest {

    private MetricSnapshot snapshot(int tick) {
        return new MetricSnapshot(
                tick, 1000, 100, 75.5, 20.25
        );
    }

    @Test
    void emptyHistoryCanBeSerialized() {
        assertEquals(
                "[]",
                MetricHistoryJson.serialize(List.of())
        );

        assertTrue(
                MetricHistoryJson.deserialize("[]").isEmpty()
        );
    }

    @Test
    void jsonContainsAllMetricFields() {
        String json = MetricHistoryJson.serialize(
                List.of(snapshot(1))
        );

        assertEquals(
                "[{\"tick\":1,\"budget\":1000.0,"
                        + "\"population\":100,"
                        + "\"happiness\":75.5,"
                        + "\"pollution\":20.25}]",
                json
        );
    }

    @Test
    void serializationPreservesAllSnapshots() {
        List<MetricSnapshot> history = List.of(
                snapshot(1),
                new MetricSnapshot(
                        2, 1500.75, 120, 80.5, 25.25),
                new MetricSnapshot(
                        3, 1.2E20, 130, 85.25, 30.5)
        );

        String json = MetricHistoryJson.serialize(history);

        assertEquals(
                history,
                MetricHistoryJson.deserialize(json)
        );
    }

    @Test
    void fieldsCanAppearInDifferentOrder() {
        String json = """
                [
                    {
                        "population": 100,
                        "pollution": 20.25,
                        "budget": 1000.0,
                        "happiness": 75.5,
                        "tick": 1
                    }
                ]
                """;

        assertEquals(
                List.of(snapshot(1)),
                MetricHistoryJson.deserialize(json)
        );
    }

    @Test
    void invalidJsonIsRejected() {
        List<String> invalidJson = List.of(
                "[",
                "[{}]",
                "[] invalid",
                "[{\"tick\":1,\"budget\":NaN,"
                        + "\"population\":100,"
                        + "\"happiness\":75,"
                        + "\"pollution\":20}]",
                "[{\"tick\":-1,\"budget\":100,"
                        + "\"population\":100,"
                        + "\"happiness\":75,"
                        + "\"pollution\":20}]"
        );

        for (String json : invalidJson) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> MetricHistoryJson.deserialize(json)
            );
        }
    }

    @Test
    void unorderedAndDuplicateTicksAreRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> MetricHistoryJson.serialize(
                        List.of(snapshot(2), snapshot(1)))
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> MetricHistoryJson.serialize(
                        List.of(snapshot(1), snapshot(1)))
        );
    }

    @Test
    void historyCanBeSavedAndRestoredFromFile(
            @TempDir Path directory) throws Exception {

        City originalCity = new City();

        originalCity.applyTickResults(100, 75, 20, 0, 1000);
        originalCity.applyTickResults(120, 80, 25, 0, 500);

        SaveManager saveManager = new SaveManager();
        LoadManager loadManager = new LoadManager();

        Path file = directory.resolve("metrics.json");

        Files.writeString(
                file,
                saveManager.serializeMetricHistory(originalCity),
                StandardCharsets.UTF_8
        );

        City restoredCity = new City();

        restoredCity.applyTickResults(0, 0, 0, 0, 0);
        restoredCity.applyTickResults(0, 0, 0, 0, 0);

        String savedJson = Files.readString(
                file, StandardCharsets.UTF_8
        );

        loadManager.restoreMetricHistory(
                restoredCity, savedJson
        );

        assertEquals(
                originalCity.getMetricHistory(),
                restoredCity.getMetricHistory()
        );

        restoredCity.applyTickResults(130, 85, 30, 0, 100);

        assertEquals(
                3, restoredCity.getMetricHistory().size()
        );

        assertEquals(
                3, restoredCity.getMetricHistory().get(2).tick()
        );
    }

    @Test
    void observersReceiveRestoredHistory() {
        City city = new City();

        city.applyTickResults(0, 0, 0, 0, 0);

        List<MetricSnapshot> received = new ArrayList<>();

        city.addObserver(updatedCity ->
                received.addAll(updatedCity.getMetricHistory()));

        MetricSnapshot saved = snapshot(1);

        city.restoreMetricHistory(List.of(saved));

        assertEquals(List.of(saved), received);
        assertEquals(List.of(saved), city.getMetricHistory());
    }

    @Test
    void futureSnapshotsCannotBeRestored() {
        City city = new City();

        city.applyTickResults(100, 75, 20, 0, 1000);

        List<MetricSnapshot> original = city.getMetricHistory();

        assertThrows(
                IllegalArgumentException.class,
                () -> city.restoreMetricHistory(
                        List.of(snapshot(5)))
        );

        assertEquals(original, city.getMetricHistory());
    }

    @Test
    void invalidRestorationPreservesExistingHistory() {
        City city = new City();

        city.applyTickResults(100, 75, 20, 0, 1000);
        city.applyTickResults(120, 80, 25, 0, 500);

        List<MetricSnapshot> original = city.getMetricHistory();

        assertThrows(
                IllegalArgumentException.class,
                () -> city.restoreMetricHistory(
                        List.of(snapshot(2), snapshot(1)))
        );

        assertEquals(original, city.getMetricHistory());
    }

    @Test
    void emptyHistoryClearsPreviousSnapshots() {
        City city = new City();

        city.applyTickResults(100, 75, 20, 0, 1000);
        city.restoreMetricHistory(List.of());

        assertTrue(city.getMetricHistory().isEmpty());
    }
}