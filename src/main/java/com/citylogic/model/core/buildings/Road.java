package com.citylogic.model.core.buildings;

import com.citylogic.model.core.Building;

/**
 * Rappresenta un segmento di infrastruttura stradale nella città.
 */
public class Road extends Building {

    public Road(String id, int cost, double maintenance, double pollutionProduced) {
        super(id, cost, maintenance, pollutionProduced);
    }
}