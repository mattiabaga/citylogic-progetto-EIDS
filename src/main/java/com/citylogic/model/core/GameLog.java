package com.citylogic.model.core;

import java.util.ArrayList;
import java.util.List;

public class GameLog {

    private final List<GameEvent> events = new ArrayList<>();

    public void add(GameEvent event) {
        if (event == null) {
            throw new IllegalArgumentException("Event cannot be null");
        }

        if (!events.isEmpty()) {
            GameEvent lastEvent = events.get(events.size() - 1);

            if (event.tick() < lastEvent.tick()) {
                throw new IllegalArgumentException("Invalid event order");
            }
        }

        events.add(event);
    }

    public List<GameEvent> getEvents() {
        return List.copyOf(events);
    }

    public void restoreEvents(List<GameEvent> savedEvents) {

        if (savedEvents == null) {
            throw new IllegalArgumentException(
                    "Saved events cannot be null"
            );
        }

        GameLog restoredLog = new GameLog();

        for (GameEvent event : savedEvents) {
            restoredLog.add(event);
        }

        events.clear();
        events.addAll(restoredLog.getEvents());
    }
}