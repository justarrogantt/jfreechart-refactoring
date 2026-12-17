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
 * CategoryChartDisplayOptionsTest.java
 * -----------------
 * (C) Copyright 2002-present, by David Gilbert.
 *
 * Original Author:  David Gilbert;
 * Contributor(s):   -;
 *
 */

package org.jfree.chart;

import java.util.ArrayList;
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
    void disablesAllDisplayOptions() {
        assertAllFactories(false, false, false);
    }

    @Test
    void enablesOnlyLegend() {
        assertAllFactories(true, false, false);
    }

    @Test
    void enablesOnlyTooltips() {
        assertAllFactories(false, true, false);
    }

    @Test
    void enablesLegendAndTooltips() {
        assertAllFactories(true, true, false);
    }

    @Test
    void enablesOnlyUrls() {
        assertAllFactories(false, false, true);
    }

    @Test
    void enablesLegendAndUrls() {
        assertAllFactories(true, false, true);
    }

    @Test
    void enablesTooltipsAndUrls() {
        assertAllFactories(false, true, true);
    }

    @Test
    void enablesAllDisplayOptions() {
        assertAllFactories(true, true, true);
    }

    @Test
    void appliesThemeExactlyOnceToEachCreatedChart() {
        ChartTheme previous = ChartFactory.getChartTheme();
        List<JFreeChart> themed = new ArrayList<>();
        ChartFactory.setChartTheme(themed::add);
        try {
            JFreeChart bar = ChartFactory.createBarChart("title", "category",
                    "value", null);
            JFreeChart stacked = ChartFactory.createStackedBarChart("title",
                    "category", "value", null);
            JFreeChart line = ChartFactory.createLineChart("title", "category",
                    "value", null);

            assertEquals(3, themed.size());
            assertSame(bar, themed.get(0));
            assertSame(stacked, themed.get(1));
            assertSame(line, themed.get(2));
        }
        finally {
            ChartFactory.setChartTheme(previous);
        }
    }

    private static void assertAllFactories(boolean legend, boolean tooltips,
            boolean urls) {
        assertOptions(ChartFactory::createBarChart, BarRenderer.class,
                legend, tooltips, urls);
        assertOptions(ChartFactory::createStackedBarChart, StackedBarRenderer.class,
                legend, tooltips, urls);
        assertOptions(ChartFactory::createLineChart, LineAndShapeRenderer.class,
                legend, tooltips, urls);
    }

    private static void assertOptions(ChartCreator creator,
            Class<? extends CategoryItemRenderer> rendererType, boolean legend,
            boolean tooltips, boolean urls) {
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        JFreeChart chart = creator.create("title", "category", "value",
                dataset, PlotOrientation.HORIZONTAL, legend, tooltips, urls);

        assertSame(dataset, chart.getCategoryPlot().getDataset());
        assertSame(PlotOrientation.HORIZONTAL,
                chart.getCategoryPlot().getOrientation());
        assertTrue(rendererType.isInstance(chart.getCategoryPlot().getRenderer()));
        assertDisplay(chart, legend, tooltips, urls);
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
