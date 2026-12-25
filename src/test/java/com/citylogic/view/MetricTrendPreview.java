package com.citylogic.view;

import com.citylogic.model.core.City;

import javax.swing.*;
import java.awt.GridLayout;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

public class MetricTrendPreview {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            City city = new City();

            advanceTick(city);
            advanceTick(city);
            advanceTick(city);

            JFrame frame = new JFrame("CityLogic - Simulazione");

            JLabel tickLabel = new JLabel("Tick: " + city.getTick());

            JButton nextTick = new JButton("Avanza Tick");
            JButton openCharts = new JButton("Apri grafici");

            nextTick.addActionListener(event -> {
                advanceTick(city);
                tickLabel.setText("Tick: " + city.getTick());
            });

            openCharts.addActionListener(event ->
                    showCharts(city, frame, openCharts)
            );

            JPanel controls = new JPanel(new GridLayout(3, 1));

            controls.add(tickLabel);
            controls.add(nextTick);
            controls.add(openCharts);

            frame.add(controls);
            frame.setSize(250, 150);
            frame.setLocation(30, 60);
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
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

    private static void showCharts(
            City city, JFrame owner, JButton openCharts) {

        JDialog dialog = new JDialog(
                owner, "CityLogic - Trend", false
        );

        JTabbedPane tabs = new JTabbedPane();

        List<MetricTrendPanel> panels = new ArrayList<>();

        for (TrendMetric metric : TrendMetric.values()) {

            MetricTrendPanel panel = new MetricTrendPanel(metric);

            panel.update(city);
            city.addObserver(panel);

            panels.add(panel);
            tabs.addTab(metric.getLabel(), panel);
        }

        dialog.addWindowListener(new WindowAdapter() {

            @Override
            public void windowClosed(WindowEvent event) {

                for (MetricTrendPanel panel : panels) {
                    city.removeObserver(panel);
                }

                openCharts.setEnabled(true);
            }
        });

        openCharts.setEnabled(false);

        dialog.add(tabs);
        dialog.setSize(800, 500);
        dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);

        dialog.setLocation(
                owner.getX() + owner.getWidth() + 10,
                owner.getY()
        );

        dialog.setVisible(true);
    }
}