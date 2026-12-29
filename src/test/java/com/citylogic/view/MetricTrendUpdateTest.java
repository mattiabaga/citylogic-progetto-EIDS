package com.citylogic.view;

import com.citylogic.model.core.City;
import com.citylogic.model.core.MetricSnapshot;

import org.jfree.chart.ChartPanel;
import org.jfree.data.xy.XYDataset;

import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MetricTrendUpdateTest {

    private XYDataset getDataset(MetricTrendPanel panel) {

        ChartPanel chartPanel =
                (ChartPanel) panel.getComponent(0);

        return chartPanel.getChart().getXYPlot().getDataset();
    }

    @Test
    void chartUpdatesAutomaticallyAfterTick() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            City city = new City();

            MetricTrendPanel panel =
                    new MetricTrendPanel(TrendMetric.BUDGET);

            city.addObserver(panel);

            city.applyTickResults(20, 50, 10, 0, 1000);

            XYDataset dataset = getDataset(panel);

            assertEquals(1, dataset.getItemCount(0));
            assertEquals(1000, dataset.getYValue(0, 0), 0.001);

            city.applyTickResults(30, 60, 15, 0, 500);

            assertEquals(2, dataset.getItemCount(0));
            assertEquals(1500, dataset.getYValue(0, 1), 0.001);
        });
    }

    @Test
    void unchangedHistoryDoesNotDuplicatePoints() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            City city = new City();

            MetricTrendPanel panel =
                    new MetricTrendPanel(TrendMetric.BUDGET);

            city.addObserver(panel);

            city.applyTickResults(20, 50, 10, 0, 1000);

            city.restoreMetricHistory(city.getMetricHistory());

            assertEquals(1, getDataset(panel).getItemCount(0));
        });
    }

    @Test
    void restoredHistoryReplacesOldPoints() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            City city = new City();

            MetricTrendPanel panel =
                    new MetricTrendPanel(TrendMetric.BUDGET);

            city.addObserver(panel);

            city.applyTickResults(20, 50, 10, 0, 1000);
            city.applyTickResults(30, 60, 15, 0, 500);

            city.restoreMetricHistory(List.of(
                    new MetricSnapshot(1, 700, 20, 50, 10),
                    new MetricSnapshot(2, 900, 30, 60, 15)
            ));

            XYDataset dataset = getDataset(panel);

            assertEquals(2, dataset.getItemCount(0));
            assertEquals(700, dataset.getYValue(0, 0), 0.001);
            assertEquals(900, dataset.getYValue(0, 1), 0.001);
        });
    }

    @Test
    void emptyRestoredHistoryClearsChart() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            City city = new City();

            MetricTrendPanel panel =
                    new MetricTrendPanel(TrendMetric.BUDGET);

            city.addObserver(panel);

            city.applyTickResults(20, 50, 10, 0, 1000);

            city.restoreMetricHistory(List.of());

            assertEquals(0, getDataset(panel).getItemCount(0));
        });
    }

    @Test
    void reopenedChartIncludesMissedTicks() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            City city = new City();

            MetricTrendPanel firstPanel =
                    new MetricTrendPanel(TrendMetric.BUDGET);

            city.addObserver(firstPanel);

            city.applyTickResults(20, 50, 10, 0, 1000);

            city.removeObserver(firstPanel);

            city.applyTickResults(30, 60, 15, 0, 500);
            city.applyTickResults(40, 65, 20, 0, 200);

            MetricTrendPanel reopenedPanel =
                    new MetricTrendPanel(TrendMetric.BUDGET);

            reopenedPanel.update(city);
            city.addObserver(reopenedPanel);

            assertEquals(
                    1, getDataset(firstPanel).getItemCount(0)
            );

            assertEquals(
                    3, getDataset(reopenedPanel).getItemCount(0)
            );

            assertEquals(
                    1700,
                    getDataset(reopenedPanel).getYValue(0, 2),
                    0.001
            );
        });
    }

    @Test
    void allMetricsUpdateAfterTick() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            City city = new City();

            List<MetricTrendPanel> panels = new ArrayList<>();

            for (TrendMetric metric : TrendMetric.values()) {

                MetricTrendPanel panel =
                        new MetricTrendPanel(metric);

                city.addObserver(panel);
                panels.add(panel);
            }

            city.applyTickResults(30, 65.5, 12.5, 0, 1000);

            double[] expected = {1000, 30, 65.5, 12.5};

            for (int i = 0; i < panels.size(); i++) {

                XYDataset dataset = getDataset(panels.get(i));

                assertEquals(1, dataset.getItemCount(0));

                assertEquals(
                        expected[i],
                        dataset.getYValue(0, 0),
                        0.001
                );
            }
        });
    }

    @Test
    void updatesFromAnotherThreadAreApplied() throws Exception {

        City city = new City();

        MetricTrendPanel[] panels = new MetricTrendPanel[1];

        SwingUtilities.invokeAndWait(() ->
                panels[0] = new MetricTrendPanel(TrendMetric.BUDGET)
        );

        city.addObserver(panels[0]);

        city.applyTickResults(20, 50, 10, 0, 1000);

        SwingUtilities.invokeAndWait(() -> {

            XYDataset dataset = getDataset(panels[0]);

            assertEquals(1, dataset.getItemCount(0));
            assertEquals(1000, dataset.getYValue(0, 0), 0.001);
        });
    }
}