package com.citylogic.model.infrastructure;

import com.citylogic.model.core.EventCategory;
import com.citylogic.model.core.GameEvent;
import com.citylogic.model.core.GameLog;

import java.util.List;

public final class EventLogJson {

    private EventLogJson() {
    }

    public static String serialize(List<GameEvent> events) {
        GameLog log = new GameLog();
        log.restoreEvents(events);

        StringBuilder json = new StringBuilder("[");
        boolean first = true;

        for (GameEvent event : log.getEvents()) {
            if (!first) {
                json.append(",");
            }

            json.append("{\"tick\":").append(event.tick())
                    .append(",\"category\":")
                    .append(quote(event.category().name()))
                    .append(",\"message\":")
                    .append(quote(event.message()))
                    .append("}");

            first = false;
        }

        return json.append("]").toString();
    }

    public static List<GameEvent> deserialize(String json) {
        if (json == null) {
            throw new IllegalArgumentException("JSON cannot be null");
        }

        Parser parser = new Parser(json);
        GameLog log = new GameLog();

        parser.expect('[');

        if (!parser.take(']')) {
            do {
                log.add(parser.readEvent());
            } while (parser.take(','));

            parser.expect(']');
        }

        parser.skipWhitespace();

        if (parser.index != json.length()) {
            throw parser.error("Unexpected content");
        }

        return log.getEvents();
    }

    private static String quote(String text) {
        StringBuilder result = new StringBuilder("\"");

        for (char c : text.toCharArray()) {
            switch (c) {
                case '"' -> result.append("\\\"");
                case '\\' -> result.append("\\\\");
                case '\b' -> result.append("\\b");
                case '\f' -> result.append("\\f");
                case '\n' -> result.append("\\n");
                case '\r' -> result.append("\\r");
                case '\t' -> result.append("\\t");
                default -> {
                    if (c < 32 || Character.isSurrogate(c)) {
                        result.append(String.format("\\u%04x", (int) c));
                    } else {
                        result.append(c);
                    }
                }
            }
        }

        return result.append('"').toString();
    }

    private static class Parser {

        private final String json;
        private int index;

        private Parser(String json) {
            this.json = json;
        }

        private GameEvent readEvent() {
            expect('{');

            Integer tick = null;
            String category = null;
            String message = null;

            if (!take('}')) {
                do {
                    String field = readString();
                    expect(':');

                    switch (field) {
                        case "tick" -> {
                            if (tick != null) {
                                throw error("Duplicate tick");
                            }
                            tick = readTick();
                        }
                        case "category" -> {
                            if (category != null) {
                                throw error("Duplicate category");
                            }
                            category = readString();
                        }
                        case "message" -> {
                            if (message != null) {
                                throw error("Duplicate message");
                            }
                            message = readString();
                        }
                        default -> throw error("Unknown field: " + field);
                    }
                } while (take(','));

                expect('}');
            }

            if (tick == null || category == null || message == null) {
                throw error("Missing event field");
            }

            return new GameEvent(
                    tick, EventCategory.valueOf(category), message
            );
        }

        private int readTick() {
            skipWhitespace();
            int start = index;

            if (index >= json.length()
                    || !isDigit(json.charAt(index))) {
                throw error("Invalid tick");
            }

            if (json.charAt(index) == '0') {
                index++;
            } else {
                while (index < json.length()
                        && isDigit(json.charAt(index))) {
                    index++;
                }
            }

            return Integer.parseInt(json.substring(start, index));
        }

        private boolean isDigit(char c) {
            return c >= '0' && c <= '9';
        }

        private String readString() {
            expect('"');
            StringBuilder result = new StringBuilder();

            while (index < json.length()) {
                char c = json.charAt(index++);

                if (c == '"') {
                    return result.toString();
                }

                if (c < 32) {
                    throw error("Invalid character in string");
                }

                if (c != '\\') {
                    result.append(c);
                    continue;
                }

                if (index >= json.length()) {
                    throw error("Incomplete escape");
                }

                char escaped = json.charAt(index++);

                switch (escaped) {
                    case '"', '\\', '/' -> result.append(escaped);
                    case 'b' -> result.append('\b');
                    case 'f' -> result.append('\f');
                    case 'n' -> result.append('\n');
                    case 'r' -> result.append('\r');
                    case 't' -> result.append('\t');
                    case 'u' -> result.append(readUnicode());
                    default -> throw error("Invalid escape");
                }
            }

            throw error("Unclosed string");
        }

        private char readUnicode() {
            int value = 0;

            for (int i = 0; i < 4; i++) {
                if (index >= json.length()) {
                    throw error("Incomplete Unicode escape");
                }

                char c = json.charAt(index++);
                int digit = Character.digit(c, 16);

                if (c > 127 || digit < 0) {
                    throw error("Invalid Unicode escape");
                }

                value = value * 16 + digit;
            }

            return (char) value;
        }

        private void skipWhitespace() {
            while (index < json.length()) {
                char c = json.charAt(index);

                if (c != ' ' && c != '\t' && c != '\n' && c != '\r') {
                    break;
                }

                index++;
            }
        }

        private boolean take(char expected) {
            skipWhitespace();

            if (index < json.length()
                    && json.charAt(index) == expected) {
                index++;
                return true;
            }

            return false;
        }

        private void expect(char expected) {
            if (!take(expected)) {
                throw error("Expected " + expected);
            }
        }

        private IllegalArgumentException error(String message) {
            return new IllegalArgumentException(
                    message + " at position " + index
            );
        }
    }
}