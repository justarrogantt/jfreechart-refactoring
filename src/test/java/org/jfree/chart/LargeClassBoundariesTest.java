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
 */

package org.jfree.chart;

import java.awt.Component;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.ClipboardOwner;
import java.awt.datatransfer.Transferable;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JFileChooser;
import javax.swing.filechooser.FileNameExtensionFilter;

import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.event.MarkerChangeListener;
import org.jfree.chart.plot.CategoryMarker;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.ValueMarker;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.ui.Layer;
import org.jfree.data.Range;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

/** Tests collaborators extracted from the large plot and panel classes. */
class LargeClassBoundariesTest {

    @TempDir
    Path directory;

    @Test
    void unmappedDatasetUsesThePrimaryAxes() {
        XYPlot plot = createPlot();

        assertSame(plot.getDomainAxis(0), plot.getDomainAxisForDataset(0));
        assertSame(plot.getRangeAxis(0), plot.getRangeAxisForDataset(0));
        assertEquals(new Range(0.5, 3.5),
                plot.getDataRange(plot.getDomainAxis(0)));
        assertNull(plot.getDataRange(plot.getDomainAxis(1)));
    }

    @Test
    void firstMappedAxisRendersAndBothMappedAxesReceiveData() {
        XYPlot plot = createPlot();
        List<Integer> indices = new ArrayList<>(Arrays.asList(1, 0));
        AtomicInteger notifications = new AtomicInteger();
        plot.addChangeListener(event -> notifications.incrementAndGet());

        plot.mapDatasetToRangeAxes(0, indices);
        indices.clear();

        assertSame(plot.getRangeAxis(1), plot.getRangeAxisForDataset(0));
        assertEquals(new Range(-2.0, 8.0), plot.getDataRange(plot.getRangeAxis(0)));
        assertEquals(new Range(-2.0, 8.0), plot.getDataRange(plot.getRangeAxis(1)));
        assertEquals(1, notifications.get());
    }

    @Test
    void invalidAxisIndicesFailWithoutDispatchingAChange() {
        XYPlot plot = createPlot();
        AtomicInteger notifications = new AtomicInteger();
        plot.addChangeListener(event -> notifications.incrementAndGet());

        assertThrows(IllegalArgumentException.class,
                () -> plot.mapDatasetToDomainAxes(0, Arrays.asList(1, 1)));
        assertThrows(IllegalArgumentException.class,
                () -> plot.mapDatasetToDomainAxes(0, Collections.emptyList()));
        assertSame(plot.getDomainAxis(0), plot.getDomainAxisForDataset(0));
        assertEquals(0, notifications.get());
    }

    @Test
    void cloneAndSerializationKeepIndependentAxisMappings()
            throws CloneNotSupportedException {
        XYPlot original = createPlot();
        original.mapDatasetToDomainAxis(0, 1);
        XYPlot copy = (XYPlot) original.clone();
        XYPlot restored = TestUtils.serialised(original);

        copy.mapDatasetToDomainAxis(0, 0);

        assertSame(copy.getDomainAxis(0), copy.getDomainAxisForDataset(0));
        assertSame(original.getDomainAxis(1), original.getDomainAxisForDataset(0));
        assertSame(restored.getDomainAxis(1), restored.getDomainAxisForDataset(0));
    }

    @Test
    void markerLayersAndRendererIndicesKeepInsertionOrder() {
        CategoryPlot plot = new CategoryPlot();
        CategoryMarker first = new CategoryMarker("first");
        CategoryMarker second = new CategoryMarker("second");
        CategoryMarker foreground = new CategoryMarker("foreground");
        plot.addDomainMarker(2, first, Layer.BACKGROUND, false);
        plot.addDomainMarker(2, second, Layer.BACKGROUND, false);
        plot.addDomainMarker(2, foreground, Layer.FOREGROUND, false);

        assertIterableEquals(Arrays.asList(first, second),
                plot.getDomainMarkers(2, Layer.BACKGROUND));
        assertIterableEquals(Collections.singletonList(foreground),
                plot.getDomainMarkers(2, Layer.FOREGROUND));
        assertNull(plot.getDomainMarkers(0, Layer.FOREGROUND));
        assertThrows(UnsupportedOperationException.class,
                () -> plot.getDomainMarkers(2, Layer.BACKGROUND).clear());
    }

    @Test
    void clearingMarkerUnregistersItsListenerAndNotifiesOnce() {
        CategoryPlot plot = new CategoryPlot();
        TrackingMarker marker = new TrackingMarker("tracked");
        AtomicInteger notifications = new AtomicInteger();
        plot.addChangeListener(event -> notifications.incrementAndGet());

        plot.addDomainMarker(2, marker, Layer.BACKGROUND, false);
        assertEquals(0, notifications.get());
        assertEquals(Collections.singletonList(plot), marker.added);

        plot.clearDomainMarkers(2);
        assertEquals(1, notifications.get());
        assertEquals(Collections.singletonList(plot), marker.removed);
        assertTrue(plot.getDomainMarkers(2, Layer.BACKGROUND).isEmpty());

        marker.setKey("changed");
        assertEquals(1, notifications.get());
    }

    @Test
    void serializedMarkersSupportRemovalWithoutNotification() {
        CategoryPlot plot = new CategoryPlot();
        ValueMarker marker = new ValueMarker(3.0);
        plot.addRangeMarker(1, marker, Layer.FOREGROUND, false);
        CategoryPlot restored = TestUtils.serialised(plot);
        AtomicInteger notifications = new AtomicInteger();
        restored.addChangeListener(event -> notifications.incrementAndGet());

        assertTrue(restored.removeRangeMarker(1, marker, Layer.FOREGROUND, false));
        assertFalse(restored.removeRangeMarker(1, marker, Layer.FOREGROUND, true));
        assertEquals(0, notifications.get());
        assertFalse(plot.getRangeMarkers(1, Layer.FOREGROUND).isEmpty());
    }

    @Test
    void copyWritesOneImageToClipboardWithDimensionsInsideInsets()
            throws Exception {
        ChartPanel panel = createPanel();
        panel.setBorder(BorderFactory.createEmptyBorder(3, 5, 7, 9));
        TrackingClipboard clipboard = new TrackingClipboard();
        AtomicInteger chartReads = new AtomicInteger();

        ChartPanelExport.copy(panel, () -> {
            chartReads.incrementAndGet();
            return panel.getChart();
        }, clipboard);

        assertEquals(1, chartReads.get());
        assertEquals(1, clipboard.contentsSet);
        Transferable selection = clipboard.getContents(null);
        BufferedImage image = (BufferedImage) selection.getTransferData(
                selection.getTransferDataFlavors()[0]);
        assertEquals(186, image.getWidth());
        assertEquals(140, image.getHeight());
    }

    @Test
    void approvingPngSaveUsesTheChooserFilterAndExtension()
            throws Exception {
        ChartPanel panel = createPanel();
        File file = this.directory.resolve("chart").toFile();
        TrackingChooser chooser = new TrackingChooser(file,
                JFileChooser.APPROVE_OPTION);

        ChartPanelExport.savePng(panel, panel::getChart, this.directory.toFile(),
                ChartPanel.localizationResources, chooser);

        assertEquals(1, chooser.shown);
        assertSame(panel, chooser.parent);
        assertEquals("png",
                ((FileNameExtensionFilter) chooser.getFileFilter()).getExtensions()[0]);
        BufferedImage image = ImageIO.read(this.directory.resolve("chart.png").toFile());
        assertEquals(200, image.getWidth());
        assertEquals(150, image.getHeight());
    }

    @Test
    void cancellingPngSaveDoesNotReadChartOrCreateFile()
            throws Exception {
        ChartPanel panel = createPanel();
        TrackingChooser chooser = new TrackingChooser(
                this.directory.resolve("chart").toFile(), JFileChooser.CANCEL_OPTION);

        ChartPanelExport.savePng(panel, () -> {
            fail("A cancelled save must not obtain the chart");
            return null;
        }, this.directory.toFile(), ChartPanel.localizationResources, chooser);

        assertEquals(1, chooser.shown);
        try (java.util.stream.Stream<Path> files = Files.list(this.directory)) {
            assertEquals(0, files.count());
        }
    }

    private XYPlot createPlot() {
        XYSeries series = new XYSeries("observations");
        series.add(1.0, -2.0);
        series.add(3.0, 8.0);
        XYPlot plot = new XYPlot(new XYSeriesCollection(series),
                new NumberAxis("domain"), new NumberAxis("range"), null);
        plot.setDomainAxis(1, new NumberAxis("second domain"));
        plot.setRangeAxis(1, new NumberAxis("second range"));
        return plot;
    }

    private ChartPanel createPanel() {
        ChartPanel panel = new ChartPanel(new JFreeChart(createPlot()));
        panel.setSize(200, 150);
        panel.setEnforceFileExtensions(true);
        return panel;
    }

    private static class TrackingMarker extends CategoryMarker {

        private final List<MarkerChangeListener> added = new ArrayList<>();
        private final List<MarkerChangeListener> removed = new ArrayList<>();

        TrackingMarker(Comparable<?> key) {
            super(key);
        }

        @Override
        public void addChangeListener(MarkerChangeListener listener) {
            this.added.add(listener);
            super.addChangeListener(listener);
        }

        @Override
        public void removeChangeListener(MarkerChangeListener listener) {
            this.removed.add(listener);
            super.removeChangeListener(listener);
        }
    }

    private static class TrackingClipboard extends Clipboard {

        private int contentsSet;

        TrackingClipboard() {
            super("test");
        }

        @Override
        public synchronized void setContents(Transferable contents,
                ClipboardOwner owner) {
            this.contentsSet++;
            super.setContents(contents, owner);
        }
    }

    private static class TrackingChooser extends JFileChooser {

        private final File file;
        private final int decision;
        private int shown;
        private Component parent;

        TrackingChooser(File file, int decision) {
            this.file = file;
            this.decision = decision;
        }

        @Override
        public int showSaveDialog(Component parent) {
            this.shown++;
            this.parent = parent;
            if (this.decision == APPROVE_OPTION) {
                setSelectedFile(this.file);
            }
            return this.decision;
        }
    }
}
