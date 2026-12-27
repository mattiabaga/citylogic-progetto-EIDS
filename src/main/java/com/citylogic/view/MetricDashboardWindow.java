package com.citylogic.view;

import com.citylogic.model.core.City;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

public class MetricDashboardWindow {

    private JFrame frame;
    private City city;
    private MetricDashboardPanel panel;

    public void open(City city) {

        if (city == null) {
            throw new IllegalArgumentException(
                    "City cannot be null"
            );
        }

        if (SwingUtilities.isEventDispatchThread()) {
            openOnEdt(city);
        } else {
            SwingUtilities.invokeLater(
                    () -> openOnEdt(city)
            );
        }
    }

    private void openOnEdt(City city) {

        // Evita di aprire più finestre per la stessa città.
        if (frame != null && this.city == city) {

            frame.toFront();
            return;
        }

        closeOnEdt();

        this.city = city;
        this.panel = new MetricDashboardPanel();

        frame = new JFrame("CityLogic - Dashboard dei trend");

        frame.add(panel);
        frame.setSize(1050, 650);
        frame.setLocationRelativeTo(null);

        frame.setDefaultCloseOperation(
                JFrame.DO_NOTHING_ON_CLOSE
        );

        frame.addWindowListener(new WindowAdapter() {

            @Override
            public void windowClosing(WindowEvent event) {
                close();
            }
        });

        city.addObserver(panel);
        panel.update(city);

        frame.setVisible(true);
    }

    public void close() {

        if (SwingUtilities.isEventDispatchThread()) {
            closeOnEdt();
        } else {
            SwingUtilities.invokeLater(this::closeOnEdt);
        }
    }

    private void closeOnEdt() {

        if (frame == null) {
            return;
        }

        city.removeObserver(panel);

        frame.dispose();

        frame = null;
        city = null;
        panel = null;
    }
}