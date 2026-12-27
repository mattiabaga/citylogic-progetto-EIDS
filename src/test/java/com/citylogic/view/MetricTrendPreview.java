package com.citylogic.view;

import com.citylogic.model.core.City;

import javax.swing.*;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class MetricTrendPreview {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            City city = new City();

            MetricDashboardWindow dashboard =
                    new MetricDashboardWindow();

            advanceTick(city);
            advanceTick(city);
            advanceTick(city);

            JFrame frame = new JFrame("CityLogic - Simulazione");

            JLabel tickLabel = new JLabel("Tick: " + city.getTick());

            JButton nextTick = new JButton("Avanza Tick");
            JButton openDashboard = new JButton("Apri dashboard");
            JButton closeDashboard = new JButton("Chiudi dashboard");

            nextTick.addActionListener(event -> {

                advanceTick(city);
                tickLabel.setText("Tick: " + city.getTick());
            });

            openDashboard.addActionListener(event ->
                    dashboard.open(city)
            );

            closeDashboard.addActionListener(event ->
                    dashboard.close()
            );

            JPanel controls = new JPanel(new GridLayout(4, 1));

            controls.add(tickLabel);
            controls.add(nextTick);
            controls.add(openDashboard);
            controls.add(closeDashboard);

            frame.add(controls);
            frame.setSize(250, 180);
            frame.setLocation(30, 60);

            frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

            frame.addWindowListener(new WindowAdapter() {

                @Override
                public void windowClosing(WindowEvent event) {
                    dashboard.close();
                }
            });

            frame.setVisible(true);
        });
    }

    private static void advanceTick(City city) {

        int tick = city.getTick() + 1;

        city.applyTickResults(
                20 + tick * 10,
                50 + (tick % 5) * 5,
                10 + (tick % 4) * 4,
                0,
                tick % 3 == 0 ? -50 : 150
        );
    }
}