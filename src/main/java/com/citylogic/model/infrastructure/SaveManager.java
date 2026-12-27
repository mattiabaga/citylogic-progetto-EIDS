package com.citylogic.model.infrastructure;

import com.citylogic.model.core.City;

public class SaveManager {

    public void save(City city, String path) {
        // TODO
    }

    public String serializeEventLog(City city) {

        if (city == null) {
            throw new IllegalArgumentException(
                    "City cannot be null");
        }

        return EventLogJson.serialize(city.getEvents());
    }

    public String serializeMetricHistory(City city) {

        if (city == null) {
            throw new IllegalArgumentException(
                    "City cannot be null");
        }

        return MetricHistoryJson.serialize(
                city.getMetricHistory()
        );
    }
}