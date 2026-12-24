package com.citylogic.view;

import com.citylogic.model.core.City;
import com.citylogic.model.core.buildings.Road;
import com.citylogic.model.core.policies.GreenPolicy;

import javax.swing.*;
import java.awt.FlowLayout;

public class EventLogPreview {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            City city = new City();
            EventLogWindow window = new EventLogWindow();

            city.addObserver(window);

            city.applyTickResults(0, 0, 0, 0, 1000);

            for (int i = 0; i < 12; i++) {

                Road road = new Road(
                        "ROAD-" + i, 50, 0.5, 0.0
                );

                city.constructBuilding(road, 0, 3);

                city.removeBuilding(0, 3);

                city.applyTickResults(0, 0, 0, 0, 0);
            }

            JButton openButton = new JButton("Apri storico");

            openButton.addActionListener(e ->
                    window.open(city));

            JButton policyButton = new JButton("Applica policy");

            policyButton.addActionListener(e ->
                    city.setPolicy(new GreenPolicy()));

            JFrame controls = new JFrame("CityLogic - Preview");

            controls.setLayout(new FlowLayout());

            controls.add(openButton);
            controls.add(policyButton);

            controls.setDefaultCloseOperation(
                    JFrame.EXIT_ON_CLOSE
            );

            controls.pack();
            controls.setVisible(true);

            window.open(city);
        });
    }
}