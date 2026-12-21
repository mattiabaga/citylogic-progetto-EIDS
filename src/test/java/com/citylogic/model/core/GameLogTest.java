package com.citylogic.model.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameLogTest {

    @Test
    void newGameLogIsEmpty() {
        GameLog log = new GameLog();

        assertTrue(log.getEvents().isEmpty());
    }

    @Test
    void newCityHasEmptyEventHistory() {
        City city = new City();

        assertTrue(city.getEvents().isEmpty());
    }

    @Test
    void eventsAreStoredInChronologicalOrder() {
        GameLog log = new GameLog();

        GameEvent first = new GameEvent(
                2, EventCategory.CONSTRUCTION, "Costruita una strada");

        GameEvent second = new GameEvent(
                2, EventCategory.CONSTRUCTION, "Costruita una casa");

        GameEvent third = new GameEvent(
                5, EventCategory.POLICY, "Attivata la Green Policy");

        log.add(first);
        log.add(second);
        log.add(third);

        assertEquals(List.of(first, second, third), log.getEvents());
    }

    @Test
    void olderEventIsRejected() {
        GameLog log = new GameLog();

        log.add(new GameEvent(
                5, EventCategory.ECONOMY, "Budget aggiornato"));

        assertThrows(IllegalArgumentException.class, () ->
                log.add(new GameEvent(
                        2, EventCategory.ALERT, "Messaggio di allerta")));

        assertEquals(1, log.getEvents().size());
    }

    @Test
    void eventHistoryCannotBeModifiedFromOutside() {
        GameLog log = new GameLog();

        log.add(new GameEvent(
                1, EventCategory.CONSTRUCTION, "Costruita una strada"));

        List<GameEvent> history = log.getEvents();

        assertThrows(UnsupportedOperationException.class, history::clear);

        log.add(new GameEvent(
                2, EventCategory.CONSTRUCTION, "Costruita una casa"));

        assertEquals(1, history.size());
        assertEquals(2, log.getEvents().size());
    }

    @Test
    void invalidEventDataIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new GameEvent(-1, EventCategory.ALERT, "Allerta"));

        assertThrows(IllegalArgumentException.class, () ->
                new GameEvent(1, null, "Allerta"));

        assertThrows(IllegalArgumentException.class, () ->
                new GameEvent(1, EventCategory.ALERT, ""));
    }

    @Test
    void nullEventIsRejected() {
        GameLog log = new GameLog();

        assertThrows(IllegalArgumentException.class, () -> log.add(null));
    }
}