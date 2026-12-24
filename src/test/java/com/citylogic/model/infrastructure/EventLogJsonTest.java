package com.citylogic.model.infrastructure;

import com.citylogic.model.core.City;
import com.citylogic.model.core.EventCategory;
import com.citylogic.model.core.GameEvent;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.core.policies.GreenPolicy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class EventLogJsonTest {

    @Test
    void emptyHistoryCanBeSerialized() {
        assertEquals("[]", EventLogJson.serialize(List.of()));

        assertTrue(EventLogJson.deserialize("[]").isEmpty());
    }

    @Test
    void eventContainsExpectedJsonFields() {
        GameEvent event = new GameEvent(
                1, EventCategory.CONSTRUCTION, "Strada"
        );

        String json = EventLogJson.serialize(List.of(event));

        assertEquals(
                "[{\"tick\":1,\"category\":\"CONSTRUCTION\","
                        + "\"message\":\"Strada\"}]",
                json
        );
    }

    @Test
    void serializationPreservesAllEvents() {
        List<GameEvent> events = List.of(
                new GameEvent(1, EventCategory.CONSTRUCTION, "Strada"),
                new GameEvent(1, EventCategory.ECONOMY, "Entrate"),
                new GameEvent(2, EventCategory.POLICY, "GreenPolicy"),
                new GameEvent(3, EventCategory.ALERT, "Allerta")
        );

        String json = EventLogJson.serialize(events);

        assertEquals(events, EventLogJson.deserialize(json));
    }

    @Test
    void specialCharactersArePreserved() {
        GameEvent event = new GameEvent(
                2,
                EventCategory.ALERT,
                "Città \"nuova\" \\ percorso\n\t"
        );

        String json = EventLogJson.serialize(List.of(event));

        assertEquals(
                List.of(event),
                EventLogJson.deserialize(json)
        );
    }

    @Test
    void invalidJsonIsRejected() {
        List<String> invalidJson = List.of(
                "[",
                "[{}]",
                "[{\"tick\":-1,\"category\":\"ALERT\","
                        + "\"message\":\"Errore\"}]",
                "[{\"tick\":1,\"category\":\"UNKNOWN\","
                        + "\"message\":\"Errore\"}]",
                "[] contenuto non valido"
        );

        for (String json : invalidJson) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> EventLogJson.deserialize(json)
            );
        }
    }

    @Test
    void unorderedEventsAreRejected() {
        List<GameEvent> events = List.of(
                new GameEvent(3, EventCategory.ALERT, "Primo"),
                new GameEvent(1, EventCategory.ALERT, "Secondo")
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> EventLogJson.serialize(events)
        );
    }

    @Test
    void historyCanBeSavedAndRestoredFromFile(
            @TempDir Path directory) throws Exception {

        City originalCity = new City();

        originalCity.applyTickResults(0, 0, 0, 0, 1000);

        Road road = new Road("ROAD-1", 50, 0.5, 0.0);

        originalCity.constructBuilding(road, 0, 3);
        originalCity.setPolicy(new GreenPolicy());
        originalCity.removeBuilding(0, 3);

        SaveManager saveManager = new SaveManager();
        LoadManager loadManager = new LoadManager();

        Path file = directory.resolve("events.json");

        Files.writeString(
                file,
                saveManager.serializeEventLog(originalCity),
                StandardCharsets.UTF_8
        );

        String savedJson = Files.readString(
                file, StandardCharsets.UTF_8
        );

        City restoredCity = new City();

        restoredCity.applyTickResults(0, 0, 0, 0, 0);

        loadManager.restoreEventLog(restoredCity, savedJson);

        assertEquals(
                originalCity.getEvents(),
                restoredCity.getEvents()
        );
    }

    @Test
    void restorationReplacesExistingEvents() {
        City city = new City();

        city.setPolicy(new GreenPolicy());

        GameEvent savedEvent = new GameEvent(
                0, EventCategory.ALERT, "Evento salvato"
        );

        city.restoreEvents(List.of(savedEvent));
        city.restoreEvents(List.of(savedEvent));

        assertEquals(List.of(savedEvent), city.getEvents());
    }

    @Test
    void observersReceiveRestoredHistory() {
        City city = new City();

        List<GameEvent> received = new ArrayList<>();

        city.addObserver(updatedCity ->
                received.addAll(updatedCity.getEvents()));

        GameEvent event = new GameEvent(
                0, EventCategory.ECONOMY, "Evento ripristinato"
        );

        city.restoreEvents(List.of(event));

        assertEquals(List.of(event), received);
    }

    @Test
    void futureEventsCannotBeRestored() {
        City city = new City();

        city.setPolicy(new GreenPolicy());

        List<GameEvent> original = city.getEvents();

        GameEvent futureEvent = new GameEvent(
                5, EventCategory.ALERT, "Evento futuro"
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> city.restoreEvents(List.of(futureEvent))
        );

        assertEquals(original, city.getEvents());
    }

    @Test
    void emptyHistoryClearsExistingEvents() {
        City city = new City();

        city.setPolicy(new GreenPolicy());
        city.restoreEvents(List.of());

        assertTrue(city.getEvents().isEmpty());
    }
}