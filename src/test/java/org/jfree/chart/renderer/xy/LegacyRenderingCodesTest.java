/* ======================================================
 * JFreeChart : a chart library for the Java(tm) platform
 * ======================================================
 *
 * (C) Copyright 2000-present, by David Gilbert and Contributors.
 *
 * Project Info:  https://www.jfree.org/jfreechart/index.html
 *
 * This library is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation; either version 2.1 of the License, or
 * (at your option) any later version.
 *
 * This library is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU Lesser General Public
 * License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301,
 * USA.
 *
 * [Oracle and Java are registered trademarks of Oracle and/or its affiliates.
 * Other names may be trademarks of their respective owners.]
 *
 * -----------------
 * LegacyRenderingCodesTest.java
 * -----------------
 * (C) Copyright 2008-present, by David Gilbert.
 *
 * Original Author:  David Gilbert;
 * Contributor(s):   -;
 *
 */


package org.jfree.chart.renderer.xy;

import java.awt.Graphics2D;
import java.awt.geom.RectangularShape;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jfree.chart.ChartRenderingInfo;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.TestUtils;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.entity.XYItemEntity;
import org.jfree.chart.plot.ThermometerPlot;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.ui.RectangleEdge;
import org.jfree.data.xy.DefaultTableXYDataset;
import org.jfree.data.xy.XYSeries;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

public class LegacyRenderingCodesTest {

    @Test
    public void preservesAllLegacyRenderingFlagCombinations() {
        for (int flags = 0; flags < 16; flags++) {
            StandardXYItemRenderer renderer = new StandardXYItemRenderer(flags);

            assertEquals((flags & StandardXYItemRenderer.SHAPES) != 0,
                    renderer.getBaseShapesVisible());
            assertEquals((flags & StandardXYItemRenderer.LINES) != 0,
                    renderer.getPlotLines());
            assertEquals((flags & StandardXYItemRenderer.IMAGES) != 0,
                    renderer.getPlotImages());
            assertEquals((flags & StandardXYItemRenderer.DISCONTINUOUS) != 0,
                    renderer.getPlotDiscontinuous());
        }
    }

    @Test
    public void ignoresUnknownRenderingFlags() {
        StandardXYItemRenderer renderer = new StandardXYItemRenderer(
                StandardXYItemRenderer.IMAGES | 0x100);

        assertEquals(new StandardXYItemRenderer(StandardXYItemRenderer.IMAGES),
                renderer);
    }

    @Test
    public void stackedBarsDrawAllShadowsThenBarsThenLabels() {
        assertEquals(Arrays.asList("shadow", "shadow", "bar", "bar", "label",
                "label"), paintBars(new StackedXYBarRenderer(), true));
    }

    @Test
    public void clusteredBarsDrawLabelInTheSamePassAsItsBar() {
        assertEquals(Arrays.asList("shadow", "shadow", "bar", "label", "bar",
                "label"), paintBars(new ClusteredXYBarRenderer(), true));
    }

    @Test
    public void stackedBarsSkipHiddenShadows() {
        assertEquals(Arrays.asList("bar", "bar", "label", "label"),
                paintBars(new StackedXYBarRenderer(), false));
    }

    @Test
    public void clusteredBarsIgnoreExtraPassIndices() {
        ClusteredXYBarRenderer renderer = new ClusteredXYBarRenderer() {
            @Override
            public int getPassCount() {
                return 5;
            }
        };

        assertEquals(Arrays.asList("shadow", "shadow", "bar", "label", "bar",
                "label"), paintBars(renderer, true));
    }

    @Test
    public void thermometerOnlyNotifiesForValidUnitChanges() {
        ThermometerPlot plot = new ThermometerPlot();
        List<Integer> observedUnits = new ArrayList<>();
        plot.addChangeListener(event -> observedUnits.add(plot.getUnits()));

        plot.setUnits(ThermometerPlot.UNITS_FAHRENHEIT);
        plot.setUnits(ThermometerPlot.UNITS_FAHRENHEIT);
        plot.setUnits(-1);
        plot.setUnits(4);
        plot.setUnits(ThermometerPlot.UNITS_KELVIN);
        plot.setUnits(ThermometerPlot.UNITS_NONE);
        plot.setUnits(ThermometerPlot.UNITS_CELCIUS);

        assertEquals(Arrays.asList(ThermometerPlot.UNITS_FAHRENHEIT,
                ThermometerPlot.UNITS_KELVIN, ThermometerPlot.UNITS_NONE,
                ThermometerPlot.UNITS_CELCIUS), observedUnits);
    }

    @Test
    public void thermometerRoundTripsLegacyUnitCodeThroughSerialization() {
        ThermometerPlot plot = new ThermometerPlot();
        plot.setUnits(ThermometerPlot.UNITS_KELVIN);

        ThermometerPlot restored = TestUtils.serialised(plot);

        assertEquals(ThermometerPlot.UNITS_KELVIN, restored.getUnits());
        assertEquals(plot, restored);
    }

    private static List<String> paintBars(XYBarRenderer renderer,
            boolean shadowsVisible) {
        List<String> calls = new ArrayList<>();
        renderer.setShadowVisible(shadowsVisible);
        renderer.setBarPainter(new XYBarPainter() {
            @Override
            public void paintBar(Graphics2D g2, XYBarRenderer source, int series,
                    int item, RectangularShape bar, RectangleEdge base) {
                calls.add("bar");
            }

            @Override
            public void paintBarShadow(Graphics2D g2, XYBarRenderer source,
                    int series, int item, RectangularShape bar,
                    RectangleEdge base, boolean pegShadow) {
                calls.add("shadow");
            }
        });
        renderer.setDefaultItemLabelGenerator((dataset, series, item) -> {
            calls.add("label");
            return "label";
        });
        renderer.setDefaultItemLabelsVisible(true);

        XYSeries series = new XYSeries("S", true, false);
        series.add(1.0, 3.0);
        series.add(2.0, 4.0);
        DefaultTableXYDataset dataset = new DefaultTableXYDataset();
        dataset.addSeries(series);
        ChartRenderingInfo info = new ChartRenderingInfo();
        XYPlot plot = new XYPlot(dataset, new NumberAxis(), new NumberAxis(),
                renderer);

        new JFreeChart(plot).createBufferedImage(300, 240, info);

        assertFalse(info.getEntityCollection().getEntities().isEmpty());
        long itemEntities = info.getEntityCollection().getEntities().stream()
                .filter(XYItemEntity.class::isInstance).count();
        assertEquals(2, itemEntities);
        return calls;
    }
}
