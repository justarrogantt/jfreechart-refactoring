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
 * ----------------------
 * ImageMapUtilsTest.java
 * ----------------------
 * (C) Copyright 2009-present, by David Gilbert and Contributors.
 *
 * Original Author:  David Gilbert;
 * Contributor(s):   -;
 *
 */


package org.jfree.chart;

import java.awt.Rectangle;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.jfree.chart.entity.ChartEntity;
import org.jfree.chart.imagemap.ImageMapUtils;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChartUtilsImageMapTest {

    @Test
    void defaultMapMatchesImageMapUtils() {
        ChartRenderingInfo info = renderingInfo();
        String map = ChartUtils.getImageMap("samples", info);

        assertEquals(ImageMapUtils.getImageMap("samples", info), map);
        assertTrue(map.contains("title=\"tip\""));
        assertTrue(map.contains("href=\"/sample\""));
    }

    @Test
    void standardAndOverLibWriterOptionsRetainTheirOutput() throws Exception {
        for (boolean overLib : new boolean[] {false, true}) {
            ChartRenderingInfo info = renderingInfo();
            StringWriter expected = new StringWriter();
            StringWriter actual = new StringWriter();
            ImageMapUtils.writeImageMap(new PrintWriter(expected), "samples",
                    info, overLib);
            ChartUtils.writeImageMap(new PrintWriter(actual), "samples",
                    info, overLib);
            assertEquals(expected.toString(), actual.toString());
        }
    }

    @Test
    void writerUsesCustomGeneratorsOnceWithOriginalArguments() throws Exception {
        List<String> calls = new ArrayList<>();
        StringWriter target = new StringWriter();
        ChartUtils.writeImageMap(new PrintWriter(target), "samples",
                renderingInfo(),
                tip -> {
                    calls.add("tooltip:" + tip);
                    return " title=\"custom\"";
                },
                url -> {
                    calls.add("url:" + url);
                    return " href=\"/custom\"";
                });

        assertEquals(Arrays.asList("tooltip:tip", "url:/sample"), calls);
        assertTrue(target.toString().contains("title=\"custom\""));
        assertTrue(target.toString().contains("href=\"/custom\""));
    }

    private static ChartRenderingInfo renderingInfo() {
        ChartRenderingInfo info = new ChartRenderingInfo();
        info.getEntityCollection().add(new ChartEntity(
                new Rectangle(2, 4, 6, 8), "tip", "/sample"));
        return info;
    }
}
