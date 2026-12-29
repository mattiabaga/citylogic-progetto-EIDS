package com.citylogic.model.core;

import java.util.ArrayList;
import java.util.List;

public class HistoryLog {

    private final List<MetricSnapshot> snapshots =
            new ArrayList<>();

    public void add(MetricSnapshot snapshot) {

        if (snapshot == null) {
            throw new IllegalArgumentException(
                    "Snapshot cannot be null");
        }

        if (!snapshots.isEmpty()) {

            MetricSnapshot last =
                    snapshots.get(snapshots.size() - 1);

            if (snapshot.tick() <= last.tick()) {
                throw new IllegalArgumentException(
                        "Invalid snapshot order");
            }
        }

        snapshots.add(snapshot);
    }

    public List<MetricSnapshot> getSnapshots() {
        return List.copyOf(snapshots);
    }

    public void restoreSnapshots(List<MetricSnapshot> savedSnapshots) {

        if (savedSnapshots == null) {
            throw new IllegalArgumentException(
                    "Saved snapshots cannot be null");
        }

        HistoryLog restoredHistory = new HistoryLog();

        for (MetricSnapshot snapshot : savedSnapshots) {
            restoredHistory.add(snapshot);
        }

        snapshots.clear();
        snapshots.addAll(restoredHistory.getSnapshots());
    }
}