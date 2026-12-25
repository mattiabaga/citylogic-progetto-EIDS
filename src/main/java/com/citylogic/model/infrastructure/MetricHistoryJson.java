package com.citylogic.model.infrastructure;

import com.citylogic.model.core.HistoryLog;
import com.citylogic.model.core.MetricSnapshot;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MetricHistoryJson {

    private static final Pattern FIELD = Pattern.compile(
            "\"(tick|budget|population|happiness|pollution)\""
    );

    private static final Pattern NUMBER = Pattern.compile(
            "-?(?:0|[1-9][0-9]*)(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?"
    );

    private MetricHistoryJson() {
    }

    public static String serialize(List<MetricSnapshot> snapshots) {
        HistoryLog history = new HistoryLog();
        history.restoreSnapshots(snapshots);

        StringBuilder json = new StringBuilder("[");
        boolean first = true;

        for (MetricSnapshot snapshot : history.getSnapshots()) {
            if (!first) {
                json.append(",");
            }

            json.append("{\"tick\":").append(snapshot.tick())
                    .append(",\"budget\":").append(snapshot.budget())
                    .append(",\"population\":").append(snapshot.population())
                    .append(",\"happiness\":").append(snapshot.happiness())
                    .append(",\"pollution\":").append(snapshot.pollution())
                    .append("}");

            first = false;
        }

        return json.append("]").toString();
    }

    public static List<MetricSnapshot> deserialize(String json) {
        if (json == null) {
            throw new IllegalArgumentException("JSON cannot be null");
        }

        Parser parser = new Parser(json);
        HistoryLog history = new HistoryLog();

        parser.expect('[');

        if (!parser.take(']')) {
            do {
                history.add(parser.readSnapshot());
            } while (parser.take(','));

            parser.expect(']');
        }

        parser.skipWhitespace();

        if (parser.index != json.length()) {
            throw parser.error("Unexpected content");
        }

        return history.getSnapshots();
    }

    private static class Parser {

        private final String json;
        private int index;

        private Parser(String json) {
            this.json = json;
        }

        private MetricSnapshot readSnapshot() {
            expect('{');

            Map<String, String> fields = new HashMap<>();

            if (!take('}')) {
                do {
                    String name = read(FIELD);
                    name = name.substring(1, name.length() - 1);

                    expect(':');

                    String value = read(NUMBER);

                    if (fields.putIfAbsent(name, value) != null) {
                        throw error("Duplicate field: " + name);
                    }
                } while (take(','));

                expect('}');
            }

            if (fields.size() != 5) {
                throw error("Missing metric field");
            }

            return new MetricSnapshot(
                    Integer.parseInt(fields.get("tick")),
                    Double.parseDouble(fields.get("budget")),
                    Integer.parseInt(fields.get("population")),
                    Double.parseDouble(fields.get("happiness")),
                    Double.parseDouble(fields.get("pollution"))
            );
        }

        private String read(Pattern pattern) {
            skipWhitespace();

            Matcher matcher = pattern.matcher(json);
            matcher.region(index, json.length());

            if (!matcher.lookingAt()) {
                throw error("Invalid JSON token");
            }

            index = matcher.end();

            return matcher.group();
        }

        private void skipWhitespace() {
            while (index < json.length()) {
                char c = json.charAt(index);

                if (c != ' ' && c != '\t'
                        && c != '\n' && c != '\r') {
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