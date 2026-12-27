package com.citylogic.view;

import com.citylogic.model.core.City;
import com.citylogic.model.core.MetricSnapshot;
import com.citylogic.model.observer.Observer;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

public class MetricDashboardPanel extends JPanel implements Observer {

    private final List<MetricTrendPanel> panels = new ArrayList<>();

    public MetricDashboardPanel() {

        setLayout(new GridLayout(2, 2, 8, 8));

        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        for (TrendMetric metric : TrendMetric.values()) {

            MetricTrendPanel panel = new MetricTrendPanel(metric);

            panels.add(panel);
            add(panel);
        }
    }

    @Override
    public void update(City city) {

        List<MetricSnapshot> history = city.getMetricHistory();

        if (SwingUtilities.isEventDispatchThread()) {
            refreshCharts(history);
        } else {
            SwingUtilities.invokeLater(
                    () -> refreshCharts(history)
            );
        }
    }

    private void refreshCharts(List<MetricSnapshot> history) {

        for (MetricTrendPanel panel : panels) {
            panel.setHistory(history);
        }
    }
}