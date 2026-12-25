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

public class MetricTrendPanel extends JPanel {

    private final TrendMetric metric;
    private final XYSeries series;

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

        series.clear();

        for (MetricSnapshot snapshot : history) {
            series.add(
                    snapshot.tick(),
                    metric.getValue(snapshot)
            );
        }
    }
}