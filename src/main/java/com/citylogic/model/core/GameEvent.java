package com.citylogic.model.core;

public record GameEvent(int tick, EventCategory category, String message) {

    public GameEvent {
        if (tick < 0) {
            throw new IllegalArgumentException("Tick cannot be negative");
        }

        if (category == null) {
            throw new IllegalArgumentException("Category cannot be null");
        }

        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Message cannot be empty");
        }
    }
}