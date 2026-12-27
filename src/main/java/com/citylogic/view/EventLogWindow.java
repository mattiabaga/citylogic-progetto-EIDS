package com.citylogic.view;

import com.citylogic.model.core.City;
import com.citylogic.model.core.GameEvent;
import com.citylogic.model.observer.Observer;

import javax.swing.*;
import java.util.List;

public class EventLogWindow implements Observer {

    private JFrame frame;
    private EventLogPanel panel;

    public void open(City city) {
        List<GameEvent> events = city.getEvents();

        SwingUtilities.invokeLater(() -> {

            if (frame == null || !frame.isDisplayable()) {

                panel = new EventLogPanel();

                frame = new JFrame("CityLogic - Storico eventi");

                frame.setContentPane(panel);
                frame.setSize(680, 380);
                frame.setLocationRelativeTo(null);

                frame.setDefaultCloseOperation(
                        JFrame.DISPOSE_ON_CLOSE
                );
            }

            panel.setEvents(events);

            frame.setVisible(true);
            frame.toFront();
        });
    }

    @Override
    public void update(City city) {
        List<GameEvent> events = city.getEvents();

        SwingUtilities.invokeLater(() -> {

            if (frame != null && frame.isDisplayable()) {
                panel.setEvents(events);
            }
        });
    }

    public void close() {
        SwingUtilities.invokeLater(() -> {

            if (frame != null) {
                frame.dispose();
                frame = null;
                panel = null;
            }
        });
    }
}