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
 * BarChartTest.java
 * -----------------
 * (C) Copyright 2002-present, by David Gilbert.
 *
 * Original Author:  David Gilbert;
 * Contributor(s):   -;
 *
 */

package org.jfree.chart;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.renderer.category.BarRenderer;
import org.jfree.chart.renderer.category.CategoryItemRenderer;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.chart.renderer.category.StackedBarRenderer;
import org.jfree.data.category.CategoryDataset;
import org.jfree.data.category.DefaultCategoryDataset;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CategoryChartDisplayOptionsTest {

    @Test
    void allThreeFactoriesApplyIndependentFlagsAndInvokeThemeOnce() {
        ChartTheme previous = ChartFactory.getChartTheme();
        List<JFreeChart> themed = new ArrayList<>();
        ChartFactory.setChartTheme(themed::add);
        try {
            assertOptions(ChartFactory::createBarChart, BarRenderer.class, themed);
            assertOptions(ChartFactory::createStackedBarChart,
                    StackedBarRenderer.class, themed);
            assertOptions(ChartFactory::createLineChart,
                    LineAndShapeRenderer.class, themed);
        }
        finally {
            ChartFactory.setChartTheme(previous);
        }
    }

    @Test
    void defaultOverloadsKeepTheirExistingOptions() {
        List<JFreeChart> charts = Arrays.asList(
                ChartFactory.createBarChart("title", "category", "value", null),
                ChartFactory.createStackedBarChart("title", "category", "value", null),
                ChartFactory.createLineChart("title", "category", "value", null));
        for (JFreeChart chart : charts) {
            assertSame(PlotOrientation.VERTICAL,
                    chart.getCategoryPlot().getOrientation());
            assertDisplay(chart, true, true, false);
        }
    }

    private static void assertOptions(ChartCreator creator,
            Class<? extends CategoryItemRenderer> rendererType,
            List<JFreeChart> themed) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        for (int mask = 0; mask < 8; mask++) {
            boolean legend = (mask & 1) != 0;
            boolean tooltips = (mask & 2) != 0;
            boolean urls = (mask & 4) != 0;
            int previousCalls = themed.size();
            JFreeChart chart = creator.create("title", "category", "value",
                    dataset, PlotOrientation.HORIZONTAL, legend, tooltips, urls);

            assertEquals(previousCalls + 1, themed.size());
            assertSame(chart, themed.get(previousCalls));
            assertSame(dataset, chart.getCategoryPlot().getDataset());
            assertSame(PlotOrientation.HORIZONTAL,
                    chart.getCategoryPlot().getOrientation());
            assertTrue(rendererType.isInstance(chart.getCategoryPlot().getRenderer()));
            assertDisplay(chart, legend, tooltips, urls);
        }
    }

    private static void assertDisplay(JFreeChart chart, boolean legend,
            boolean tooltips, boolean urls) {
        CategoryItemRenderer renderer = chart.getCategoryPlot().getRenderer();
        assertEquals(legend, chart.getLegend() != null);
        assertEquals(tooltips, renderer.getDefaultToolTipGenerator() != null);
        assertEquals(urls, renderer.getDefaultItemURLGenerator() != null);
    }

    @FunctionalInterface
    private interface ChartCreator {
        JFreeChart create(String title, String categoryLabel, String valueLabel,
                CategoryDataset dataset, PlotOrientation orientation,
                boolean legend, boolean tooltips, boolean urls);
    }
}
