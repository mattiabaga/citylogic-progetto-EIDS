package com.citylogic.view;

import com.citylogic.model.core.City;
import com.citylogic.model.core.MetricSnapshot;

import org.jfree.chart.ChartPanel;
import org.jfree.chart.plot.XYPlot;
import org.jfree.data.xy.XYDataset;

import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.awt.GridLayout;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MetricDashboardPanelTest {

    private XYPlot getPlot(MetricDashboardPanel dashboard, int index) {

        MetricTrendPanel panel =
                (MetricTrendPanel) dashboard.getComponent(index);

        ChartPanel chartPanel =
                (ChartPanel) panel.getComponent(0);

        return chartPanel.getChart().getXYPlot();
    }

    private void assertPointCount(
            MetricDashboardPanel dashboard, int expected) {

        for (int i = 0; i < dashboard.getComponentCount(); i++) {

            XYDataset dataset = getPlot(dashboard, i).getDataset();

            assertEquals(expected, dataset.getItemCount(0));
        }
    }

    @Test
    void dashboardContainsFourCharts() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            MetricDashboardPanel dashboard =
                    new MetricDashboardPanel();

            assertEquals(4, dashboard.getComponentCount());

            GridLayout layout = (GridLayout) dashboard.getLayout();

            assertEquals(2, layout.getRows());
            assertEquals(2, layout.getColumns());

            TrendMetric[] metrics = TrendMetric.values();

            for (int i = 0; i < metrics.length; i++) {

                assertEquals(
                        metrics[i].getLabel(),
                        getPlot(dashboard, i).getRangeAxis().getLabel()
                );
            }
        });
    }

    @Test
    void dashboardDisplaysExistingHistory() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            City city = new City();

            city.applyTickResults(20, 50, 10, 0, 1000);
            city.applyTickResults(30, 60, 15, 0, 500);

            MetricDashboardPanel dashboard =
                    new MetricDashboardPanel();

            dashboard.update(city);

            assertPointCount(dashboard, 2);

            double[] expected = {1500, 30, 60, 15};

            for (int i = 0; i < expected.length; i++) {

                XYDataset dataset = getPlot(dashboard, i).getDataset();

                assertEquals(2, dataset.getXValue(0, 1), 0.001);
                assertEquals(expected[i], dataset.getYValue(0, 1), 0.001);
            }
        });
    }

    @Test
    void allChartsUpdateAfterTick() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            City city = new City();

            MetricDashboardPanel dashboard =
                    new MetricDashboardPanel();

            city.addObserver(dashboard);

            city.applyTickResults(20, 50, 10, 0, 1000);

            assertPointCount(dashboard, 1);

            city.applyTickResults(30, 60, 15, 0, 500);

            assertPointCount(dashboard, 2);
        });
    }

    @Test
    void restoredHistoryUpdatesAllCharts() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            City city = new City();

            MetricDashboardPanel dashboard =
                    new MetricDashboardPanel();

            city.addObserver(dashboard);

            city.applyTickResults(20, 50, 10, 0, 1000);

            city.restoreMetricHistory(List.of(
                    new MetricSnapshot(1, 800, 25, 55, 12)
            ));

            double[] expected = {800, 25, 55, 12};

            for (int i = 0; i < expected.length; i++) {

                XYDataset dataset = getPlot(dashboard, i).getDataset();

                assertEquals(expected[i], dataset.getYValue(0, 0), 0.001);
            }

            city.restoreMetricHistory(List.of());

            assertPointCount(dashboard, 0);
        });
    }

    @Test
    void newDashboardRecoversCompleteHistory() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            City city = new City();

            MetricDashboardPanel firstDashboard =
                    new MetricDashboardPanel();

            city.addObserver(firstDashboard);

            city.applyTickResults(20, 50, 10, 0, 1000);

            city.removeObserver(firstDashboard);

            city.applyTickResults(30, 60, 15, 0, 500);

            MetricDashboardPanel newDashboard =
                    new MetricDashboardPanel();

            newDashboard.update(city);

            assertPointCount(firstDashboard, 1);
            assertPointCount(newDashboard, 2);
        });
    }

    @Test
    void dashboardHandlesUpdatesFromAnotherThread() throws Exception {

        City city = new City();

        MetricDashboardPanel[] dashboards =
                new MetricDashboardPanel[1];

        SwingUtilities.invokeAndWait(() ->
                dashboards[0] = new MetricDashboardPanel()
        );

        city.addObserver(dashboards[0]);

        city.applyTickResults(20, 50, 10, 0, 1000);

        SwingUtilities.invokeAndWait(() ->
                assertPointCount(dashboards[0], 1)
        );
    }
}