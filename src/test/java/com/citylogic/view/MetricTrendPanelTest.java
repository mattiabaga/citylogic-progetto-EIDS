package com.citylogic.view;

import com.citylogic.model.core.City;
import com.citylogic.model.core.MetricSnapshot;

import org.jfree.chart.ChartPanel;
import org.jfree.chart.plot.XYPlot;
import org.jfree.data.xy.XYDataset;

import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MetricTrendPanelTest {

    private XYPlot getPlot(MetricTrendPanel panel) {
        ChartPanel chartPanel =
                (ChartPanel) panel.getComponent(0);

        return chartPanel.getChart().getXYPlot();
    }

    @Test
    void emptyHistoryProducesEmptyChart() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            MetricTrendPanel panel =
                    new MetricTrendPanel(TrendMetric.BUDGET);

            panel.setHistory(List.of());

            XYDataset dataset = getPlot(panel).getDataset();

            assertEquals(0, dataset.getItemCount(0));
        });
    }

    @Test
    void chartPreservesTicksAndValues() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            MetricTrendPanel panel =
                    new MetricTrendPanel(TrendMetric.BUDGET);

            panel.setHistory(List.of(
                    new MetricSnapshot(1, 1000, 20, 50, 10),
                    new MetricSnapshot(3, 1200, 40, 60, 15),
                    new MetricSnapshot(6, 1100, 50, 65, 20)
            ));

            XYDataset dataset = getPlot(panel).getDataset();

            assertEquals(3, dataset.getItemCount(0));

            assertEquals(1, dataset.getXValue(0, 0), 0.001);
            assertEquals(3, dataset.getXValue(0, 1), 0.001);
            assertEquals(6, dataset.getXValue(0, 2), 0.001);

            assertEquals(1000, dataset.getYValue(0, 0), 0.001);
            assertEquals(1200, dataset.getYValue(0, 1), 0.001);
            assertEquals(1100, dataset.getYValue(0, 2), 0.001);
        });
    }

    @Test
    void allMetricsDisplayCorrectValues() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            MetricSnapshot snapshot =
                    new MetricSnapshot(1, 1000, 30, 65.5, 12.5);

            double[] expected = {1000, 30, 65.5, 12.5};

            for (TrendMetric metric : TrendMetric.values()) {

                MetricTrendPanel panel =
                        new MetricTrendPanel(metric);

                panel.setHistory(List.of(snapshot));

                XYDataset dataset = getPlot(panel).getDataset();

                assertEquals(
                        expected[metric.ordinal()],
                        dataset.getYValue(0, 0),
                        0.001
                );
            }
        });
    }

    @Test
    void axesHaveCorrectLabels() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            for (TrendMetric metric : TrendMetric.values()) {

                MetricTrendPanel panel =
                        new MetricTrendPanel(metric);

                XYPlot plot = getPlot(panel);

                assertEquals(
                        "Tick",
                        plot.getDomainAxis().getLabel()
                );

                assertEquals(
                        metric.getLabel(),
                        plot.getRangeAxis().getLabel()
                );
            }
        });
    }

    @Test
    void newHistoryReplacesPreviousData() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            MetricTrendPanel panel =
                    new MetricTrendPanel(TrendMetric.BUDGET);

            panel.setHistory(List.of(
                    new MetricSnapshot(1, 1000, 20, 50, 10)
            ));

            panel.setHistory(List.of(
                    new MetricSnapshot(1, 1000, 20, 50, 10),
                    new MetricSnapshot(2, 1500, 30, 60, 15)
            ));

            XYDataset dataset = getPlot(panel).getDataset();

            assertEquals(2, dataset.getItemCount(0));

            assertEquals(
                    1500, dataset.getYValue(0, 1), 0.001
            );
        });
    }

    @Test
    void chartDisplaysCityHistory() throws Exception {

        SwingUtilities.invokeAndWait(() -> {

            City city = new City();

            city.applyTickResults(20, 50, 10, 0, 1000);
            city.applyTickResults(30, 60, 15, 0, 500);

            MetricTrendPanel panel =
                    new MetricTrendPanel(TrendMetric.BUDGET);

            panel.setHistory(city.getMetricHistory());

            XYDataset dataset = getPlot(panel).getDataset();

            assertEquals(2, dataset.getItemCount(0));

            assertEquals(
                    city.getBudget(),
                    dataset.getYValue(0, 1),
                    0.001
            );
        });
    }
}