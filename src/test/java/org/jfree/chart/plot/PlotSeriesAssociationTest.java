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
 * ------------------------
 * ThermometerPlotTest.java
 * ------------------------
 * (C) Copyright 2003-present, by David Gilbert and Contributors.
 *
 * Original Author:  David Gilbert;
 * Contributor(s):   -;
 *
 */

package org.jfree.chart.plot;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamClass;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.jfree.chart.event.PlotChangeEvent;
import org.jfree.chart.needle.ArrowNeedle;
import org.jfree.data.Range;
import org.jfree.data.general.DefaultValueDataset;
import org.jfree.data.general.ValueDataset;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class PlotSeriesAssociationTest {

    @Test
    void compassUsesEachNeedleAndRetainsTheLiveDatasetArray() {
        CompassPlot plot = new CompassPlot(new DefaultValueDataset(45));
        RecordingNeedle first = new RecordingNeedle();
        RecordingNeedle second = new RecordingNeedle();
        plot.setSeriesNeedle(0, first);
        ValueDataset[] oldDatasets = plot.getDatasets();
        plot.addDataset(new DefaultValueDataset(135), second);
        ValueDataset[] liveDatasets = plot.getDatasets();

        assertNull(oldDatasets[0]);
        assertSame(liveDatasets, plot.getDatasets());
        liveDatasets[0] = new DefaultValueDataset(90);
        draw(plot);

        assertEquals(Collections.singletonList(90.0), first.angles);
        assertEquals(Collections.singletonList(135.0), second.angles);

        plot.addDataset(new DefaultValueDataset(180));
        draw(plot);

        assertEquals(Arrays.asList(135.0, 180.0, 135.0), second.angles);
    }

    @Test
    void compassCloneOwnsItsSeriesSlotsAndListensToTheSharedDataset()
            throws CloneNotSupportedException {
        DefaultValueDataset dataset = new DefaultValueDataset(20);
        CompassPlot plot = new CompassPlot(dataset);
        RecordingNeedle originalNeedle = new RecordingNeedle();
        plot.setSeriesNeedle(0, originalNeedle);
        CompassPlot clone = (CompassPlot) plot.clone();
        List<PlotChangeEvent> events = new ArrayList<>();
        clone.addChangeListener(events::add);

        assertNotSame(plot.getDatasets(), clone.getDatasets());
        assertSame(dataset, clone.getDatasets()[0]);

        RecordingNeedle replacement = new RecordingNeedle();
        clone.setSeriesNeedle(0, replacement);
        events.clear();
        dataset.setValue(30.0);
        draw(plot);
        draw(clone);

        assertEquals(1, events.size());
        assertEquals(30.0, originalNeedle.angles.get(0), 0.00001);
        assertEquals(30.0, replacement.angles.get(0), 0.00001);
    }

    @Test
    void thermometerThresholdsAndDisplayBoundsRemainIndependent() {
        ThermometerPlot plot = new ThermometerPlot();
        plot.setSubrangeInfo(ThermometerPlot.WARNING, 50.0, 75.0, 82.0, 48.0);
        plot.setFollowDataInSubranges(true);
        DefaultValueDataset dataset = (DefaultValueDataset) plot.getDataset();
        dataset.setValue(65.0);
        assertEquals(new Range(48.0, 82.0), plot.getRangeAxis().getRange());

        dataset.setValue(75.0);
        assertEquals(new Range(48.0, 82.0), plot.getRangeAxis().getRange());
        dataset.setValue(76.0);
        assertEquals(new Range(75.0, 100.0), plot.getRangeAxis().getRange());
    }

    @Test
    void thermometerCloneSharesBoundsButOwnsPaintChanges()
            throws CloneNotSupportedException {
        ThermometerPlot plot = new ThermometerPlot();
        ThermometerPlot clone = (ThermometerPlot) plot.clone();
        List<PlotChangeEvent> events = new ArrayList<>();
        clone.addChangeListener(events::add);
        clone.setSubrangePaint(ThermometerPlot.WARNING, Color.BLUE);
        assertEquals(1, events.size());
        assertEquals(Color.BLUE, clone.getSubrangePaint(ThermometerPlot.WARNING));
        assertEquals(Color.ORANGE, plot.getSubrangePaint(ThermometerPlot.WARNING));

        clone.setDisplayRange(ThermometerPlot.WARNING, 40.0, 90.0);
        plot.setFollowDataInSubranges(true);
        ((DefaultValueDataset) plot.getDataset()).setValue(65.0);
        assertEquals(new Range(40.0, 90.0), plot.getRangeAxis().getRange());
    }

    @Test
    void bothPlotsKeepTheirLegacySerialFieldsAndRoundTripValues()
            throws Exception {
        assertSame(double[][].class, ObjectStreamClass.lookup(ThermometerPlot.class)
                .getField("subrangeInfo").getType());
        assertSame(ValueDataset[].class, ObjectStreamClass.lookup(CompassPlot.class)
                .getField("datasets").getType());
        assertSame(org.jfree.chart.needle.MeterNeedle[].class,
                ObjectStreamClass.lookup(CompassPlot.class)
                        .getField("seriesNeedle").getType());

        ThermometerPlot thermometer = new ThermometerPlot();
        thermometer.setSubrangeInfo(ThermometerPlot.WARNING, 52.0, 72.0,
                41.0, 83.0);
        thermometer.setSubrangePaint(ThermometerPlot.WARNING, Color.BLUE);
        assertEquals(thermometer, roundTrip(thermometer));

        CompassPlot compass = new CompassPlot(new DefaultValueDataset(35));
        compass.addDataset(new DefaultValueDataset(105), new ArrowNeedle(true));
        CompassPlot restored = (CompassPlot) roundTrip(compass);
        assertEquals(compass, restored);
        assertEquals(35.0, restored.getDatasets()[0].getValue().doubleValue());
        assertEquals(105.0, restored.getDatasets()[1].getValue().doubleValue());
    }

    @Test
    void serializationPreservesBoundsSharedByTwoThermometerClones()
            throws Exception {
        ThermometerPlot original = new ThermometerPlot();
        ThermometerPlot clone = (ThermometerPlot) original.clone();
        ThermometerPlot[] plots = (ThermometerPlot[]) roundTrip(
                new ThermometerPlot[] {original, clone});

        plots[1].setDisplayRange(ThermometerPlot.WARNING, 40.0, 90.0);
        plots[0].setFollowDataInSubranges(true);
        plots[0].setDataset(new DefaultValueDataset(65.0));

        assertEquals(new Range(40.0, 90.0), plots[0].getRangeAxis().getRange());
    }

    private static Object roundTrip(Object value) throws Exception {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (ObjectOutputStream stream = new ObjectOutputStream(buffer)) {
            stream.writeObject(value);
        }
        try (ObjectInputStream stream = new ObjectInputStream(
                new ByteArrayInputStream(buffer.toByteArray()))) {
            return stream.readObject();
        }
    }

    private static void draw(CompassPlot plot) {
        BufferedImage image = new BufferedImage(200, 200,
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = image.createGraphics();
        try {
            plot.draw(graphics, new Rectangle2D.Double(0, 0, 200, 200),
                    null, null, null);
        }
        finally {
            graphics.dispose();
        }
    }

    private static final class RecordingNeedle extends ArrowNeedle {
        private final List<Double> angles = new ArrayList<>();

        private RecordingNeedle() {
            super(true);
        }

        @Override
        public void draw(Graphics2D graphics, Rectangle2D area, double angle) {
            this.angles.add(angle);
        }
    }
}
