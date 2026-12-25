package com.citylogic.model.infrastructure;

import com.citylogic.model.core.City;

public class LoadManager {
    public City load(String path) {
        return null;
    }

    public void restoreMetricHistory(City city, String json) {

        if (city == null) {
            throw new IllegalArgumentException(
                    "City cannot be null");
        }

        city.restoreMetricHistory(
                MetricHistoryJson.deserialize(json)
        );
    }
}
