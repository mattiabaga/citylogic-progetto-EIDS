package com.citylogic.view;

import com.citylogic.model.core.City;

import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

public class MetricTrendPreview {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            City city = new City();

            city.applyTickResults(20, 50, 10, 0, 1000);
            city.applyTickResults(35, 55, 15, 0, 150);
            city.applyTickResults(45, 48, 25, 0, -50);
            city.applyTickResults(60, 65, 20, 0, 200);
            city.applyTickResults(75, 58, 30, 0, -100);
            city.applyTickResults(90, 72, 22, 0, 300);

            JTabbedPane tabs = new JTabbedPane();

            for (TrendMetric metric : TrendMetric.values()) {

                MetricTrendPanel panel =
                        new MetricTrendPanel(metric);

                panel.setHistory(city.getMetricHistory());

                tabs.addTab(metric.getLabel(), panel);
            }

            JFrame frame = new JFrame("CityLogic - Trend");

            frame.setDefaultCloseOperation(
                    JFrame.DISPOSE_ON_CLOSE
            );

            frame.add(tabs);
            frame.setSize(800, 500);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }
}