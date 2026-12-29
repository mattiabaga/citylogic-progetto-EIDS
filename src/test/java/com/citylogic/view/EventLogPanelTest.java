package com.citylogic.view;

import com.citylogic.model.core.City;
import com.citylogic.model.core.EventCategory;
import com.citylogic.model.core.GameEvent;
import com.citylogic.model.core.policies.GreenPolicy;

import org.junit.jupiter.api.Test;

import javax.swing.*;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EventLogPanelTest {

    private JList<?> getEventList(EventLogPanel panel) {
        JScrollPane scrollPane =
                (JScrollPane) panel.getComponent(0);

        return (JList<?>) scrollPane.getViewport().getView();
    }

    @Test
    void eventListIsInitiallyEmpty() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            EventLogPanel panel = new EventLogPanel();

            assertEquals(0, getEventList(panel)
                    .getModel().getSize());
        });
    }

    @Test
    void eventsAreDisplayedInChronologicalOrder()
            throws Exception {

        SwingUtilities.invokeAndWait(() -> {
            EventLogPanel panel = new EventLogPanel();

            GameEvent first = new GameEvent(
                    1, EventCategory.CONSTRUCTION, "Strada");

            GameEvent second = new GameEvent(
                    1, EventCategory.ECONOMY, "Entrate");

            GameEvent third = new GameEvent(
                    3, EventCategory.POLICY, "GreenPolicy");

            panel.setEvents(List.of(first, second, third));

            ListModel<?> model = getEventList(panel).getModel();

            assertEquals(3, model.getSize());

            assertEquals("Tick 1 | Costruzione | Strada",
                    model.getElementAt(0));

            assertEquals("Tick 1 | Economia | Entrate",
                    model.getElementAt(1));

            assertEquals("Tick 3 | Politica | GreenPolicy",
                    model.getElementAt(2));
        });
    }

    @Test
    void repeatedUpdatesDoNotAddDuplicates() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            EventLogPanel panel = new EventLogPanel();

            GameEvent event = new GameEvent(
                    1, EventCategory.ALERT, "Allerta");

            panel.setEvents(List.of(event));
            panel.setEvents(List.of(event));

            assertEquals(1, getEventList(panel)
                    .getModel().getSize());
        });
    }

    @Test
    void newEventsAreAddedToTheList() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            EventLogPanel panel = new EventLogPanel();

            GameEvent first = new GameEvent(
                    1, EventCategory.CONSTRUCTION, "Strada");

            GameEvent second = new GameEvent(
                    2, EventCategory.CONSTRUCTION, "Casa");

            panel.setEvents(List.of(first));
            panel.setEvents(List.of(first, second));

            assertEquals(2, getEventList(panel)
                    .getModel().getSize());
        });
    }

    @Test
    void panelReceivesCityUpdates() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            City city = new City();
            EventLogPanel panel = new EventLogPanel();

            city.addObserver(panel);
            city.setPolicy(new GreenPolicy());

            ListModel<?> model = getEventList(panel).getModel();

            assertEquals(1, model.getSize());

            assertEquals(
                    "Tick 0 | Politica | Policy attivata: GreenPolicy",
                    model.getElementAt(0));
        });
    }

    @Test
    void eventListHasVerticalScrollbar() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            EventLogPanel panel = new EventLogPanel();

            JScrollPane scrollPane =
                    (JScrollPane) panel.getComponent(0);

            assertEquals(
                    JScrollPane.VERTICAL_SCROLLBAR_ALWAYS,
                    scrollPane.getVerticalScrollBarPolicy());
        });
    }
}