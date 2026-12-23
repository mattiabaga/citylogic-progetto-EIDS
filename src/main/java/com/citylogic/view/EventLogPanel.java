package com.citylogic.view;

import com.citylogic.model.core.City;
import com.citylogic.model.core.GameEvent;
import com.citylogic.model.observer.Observer;

import javax.swing.*;
import java.awt.BorderLayout;
import java.util.List;

public class EventLogPanel extends JPanel implements Observer {

    private final DefaultListModel<String> listModel =
            new DefaultListModel<>();

    public EventLogPanel() {
        super(new BorderLayout());

        JList<String> eventList = new JList<>(listModel);

        JScrollPane scrollPane = new JScrollPane(
                eventList,
                JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,
                JScrollPane.HORIZONTAL_SCROLLBAR_AS_NEEDED
        );

        setBorder(BorderFactory.createTitledBorder(
                "Storico eventi"
        ));

        add(scrollPane, BorderLayout.CENTER);
    }

    @Override
    public void update(City city) {
        setEvents(city.getEvents());
    }

    public void setEvents(List<GameEvent> events) {
        List<GameEvent> snapshot = List.copyOf(events);

        if (SwingUtilities.isEventDispatchThread()) {
            refresh(snapshot);
        } else {
            SwingUtilities.invokeLater(() -> refresh(snapshot));
        }
    }

    private void refresh(List<GameEvent> events) {
        int index = 0;

        while (index < listModel.size()
                && index < events.size()
                && listModel.get(index).equals(
                formatEvent(events.get(index)))) {
            index++;
        }

        while (listModel.size() > index) {
            listModel.remove(listModel.size() - 1);
        }

        while (index < events.size()) {
            listModel.addElement(formatEvent(events.get(index)));
            index++;
        }
    }

    private String formatEvent(GameEvent event) {
        String category = switch (event.category()) {
            case CONSTRUCTION -> "Costruzione";
            case ECONOMY -> "Economia";
            case POLICY -> "Politica";
            case ALERT -> "Allerta";
        };

        return "Tick " + event.tick()
                + " | " + category
                + " | " + event.message();
    }
}