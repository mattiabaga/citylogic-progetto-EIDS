package com.citylogic.view;

import com.citylogic.model.core.MetricSnapshot;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartPanel;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.util.List;

import com.citylogic.model.core.City;
import com.citylogic.model.observer.Observer;
import javax.swing.SwingUtilities;

public class MetricTrendPanel extends JPanel implements Observer {

    private final TrendMetric metric;
    private final XYSeries series;
    private List<MetricSnapshot> displayedHistory = List.of();

    public MetricTrendPanel(TrendMetric metric) {

        this.metric = metric;
        this.series = new XYSeries(metric.getLabel());

        XYSeriesCollection dataset =
                new XYSeriesCollection(series);

        JFreeChart chart = ChartFactory.createXYLineChart(
                "Andamento " + metric.getLabel(),
                "Tick",
                metric.getLabel(),
                dataset,
                PlotOrientation.VERTICAL,
                false,
                true,
                false
        );

        NumberAxis tickAxis =
                (NumberAxis) chart.getXYPlot().getDomainAxis();

        tickAxis.setStandardTickUnits(
                NumberAxis.createIntegerTickUnits()
        );

        tickAxis.setAutoRangeIncludesZero(false);

        XYLineAndShapeRenderer renderer =
                (XYLineAndShapeRenderer)
                        chart.getXYPlot().getRenderer();

        renderer.setDefaultShapesVisible(true);

        chart.getXYPlot().setNoDataMessage(
                "Nessuna metrica registrata"
        );

        setLayout(new BorderLayout());
        add(new ChartPanel(chart), BorderLayout.CENTER);
    }

    public void setHistory(List<MetricSnapshot> history) {

        List<MetricSnapshot> snapshot = List.copyOf(history);

        if (SwingUtilities.isEventDispatchThread()) {
            refreshHistory(snapshot);
        } else {
            SwingUtilities.invokeLater(
                    () -> refreshHistory(snapshot)
            );
        }
    }

    private void refreshHistory(List<MetricSnapshot> history) {

        if (displayedHistory.equals(history)) {
            return;
        }

        int start = displayedHistory.size();

        series.setNotify(false);

        try {

            // Se lo storico è cambiato, ricostruisce il grafico.
            if (history.size() < start ||
                    !history.subList(0, start).equals(displayedHistory)) {

                series.clear();
                start = 0;
            }

            // Aggiunge soltanto i nuovi punti.
            for (int i = start; i < history.size(); i++) {

                MetricSnapshot snapshot = history.get(i);

                series.add(
                        snapshot.tick(),
                        metric.getValue(snapshot)
                );
            }

            displayedHistory = history;

        } finally {
            series.setNotify(true);
        }
    }

    @Override
    public void update(City city) {
        setHistory(city.getMetricHistory());
    }
}