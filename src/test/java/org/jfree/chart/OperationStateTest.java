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

import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.MouseEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import org.jfree.chart.axis.AxisSpace;
import org.jfree.chart.axis.AxisState;
import org.jfree.chart.axis.CyclicNumberAxis;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.axis.NumberTickUnit;
import org.jfree.chart.plot.CombinedDomainXYPlot;
import org.jfree.chart.plot.CombinedRangeXYPlot;
import org.jfree.chart.plot.Plot;
import org.jfree.chart.plot.PlotRenderingInfo;
import org.jfree.chart.plot.PlotState;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.ui.RectangleEdge;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks the rendering and zoom callbacks that use operation-local state.
 */
class OperationStateTest {

    @Test
    void domainLayoutInvokesLegacyHookAndDrawsWeightedSubplots() {
        DomainPlotProbe combined = new DomainPlotProbe();
        PlotProbe first = new PlotProbe();
        PlotProbe second = new PlotProbe();
        combined.add(first, 1);
        combined.add(second, 2);
        Graphics2D g2 = graphics();
        try {
            combined.draw(g2, new Rectangle2D.Double(0, 0, 400, 300),
                    null, null, null);
            assertEquals(1, combined.calculations);
            assertEquals(1, first.drawn.size());
            assertEquals(1, second.drawn.size());
            assertEquals(2 * first.drawn.get(0).getHeight(),
                    second.drawn.get(0).getHeight(), 0.0001);
        } finally {
            g2.dispose();
        }
    }

    @Test
    void rangeLayoutInvokesLegacyHookAndDrawsWeightedSubplots() {
        RangePlotProbe combined = new RangePlotProbe();
        PlotProbe first = new PlotProbe();
        PlotProbe second = new PlotProbe();
        combined.add(first, 1);
        combined.add(second, 2);
        Graphics2D g2 = graphics();
        try {
            combined.draw(g2, new Rectangle2D.Double(0, 0, 400, 300),
                    null, null, null);
            assertEquals(1, combined.calculations);
            assertEquals(1, first.drawn.size());
            assertEquals(1, second.drawn.size());
            assertEquals(2 * first.drawn.get(0).getWidth(),
                    second.drawn.get(0).getWidth(), 0.0001);
        } finally {
            g2.dispose();
        }
    }

    @Test
    void nestedDomainDrawDoesNotReplaceOuterSubplotBounds() {
        DomainPlotProbe combined = new DomainPlotProbe();
        PlotProbe first = new PlotProbe();
        combined.add(first);
        combined.nest = true;
        Graphics2D g2 = graphics();
        try {
            combined.draw(g2, new Rectangle2D.Double(0, 0, 400, 300),
                    null, null, null);
            assertEquals(2, combined.calculations);
            assertEquals(2, first.drawn.size());
            assertTrue(first.drawn.get(0).getWidth() < 140);
            assertTrue(first.drawn.get(1).getWidth() > 350);
        } finally {
            g2.dispose();
        }
    }

    @Test
    void domainLayoutStillDrawsWhenProtectedHookReturnsCachedSpace() {
        DomainPlotProbe combined = new DomainPlotProbe();
        PlotProbe first = new PlotProbe();
        combined.add(first);
        combined.cache = true;

        CountingAxis axis = (CountingAxis) combined.getDomainAxis();
        axis.addPerpendicularMargins = true;
        assertCachedLayoutDrawsAgain(combined, first);
        assertEquals(2, combined.calculations);
        assertEquals(1, axis.reservations);
    }

    @Test
    void rangeLayoutStillDrawsWhenProtectedHookReturnsCachedSpace() {
        RangePlotProbe combined = new RangePlotProbe();
        PlotProbe first = new PlotProbe();
        combined.add(first);
        combined.cache = true;

        CountingAxis axis = (CountingAxis) combined.getRangeAxis();
        axis.addPerpendicularMargins = true;
        assertCachedLayoutDrawsAgain(combined, first);
        assertEquals(2, combined.calculations);
        assertEquals(1, axis.reservations);
    }

    private static void assertCachedLayoutDrawsAgain(XYPlot combined,
            PlotProbe first) {
        Graphics2D g2 = graphics();
        try {
            for (int i = 0; i < 2; i++) {
                combined.draw(g2, new Rectangle2D.Double(0, 0, 400, 300),
                        null, null, null);
            }
            assertEquals(2, first.drawn.size());
            assertEquals(first.drawn.get(0), first.drawn.get(1));
        }
        finally {
            g2.dispose();
        }
    }

    @Test
    void successfulDomainZoomDispatchesOneRectangleAndClearsAnchor() {
        PanelProbe panel = new PanelProbe();
        panel.setDomainZoomable(true);
        panel.setRangeZoomable(false);
        panel.mousePressed(mouse(panel, MouseEvent.MOUSE_PRESSED, 20, 30));
        panel.mouseDragged(mouse(panel, MouseEvent.MOUSE_DRAGGED, 55, 50));
        panel.mouseReleased(mouse(panel, MouseEvent.MOUSE_RELEASED, 55, 50));
        invokeZoomMenu(panel);

        assertEquals(1, panel.zooms.size());
        assertEquals(new Rectangle2D.Double(20, 0, 35, 100),
                panel.zooms.get(0));
        assertEquals(new Point2D.Double(-1, -1), panel.menuAnchors.get(0));
    }

    @Test
    void serializedPanelRetainsClickAnchorButDiscardsInProgressDrag() {
        PanelProbe panel = new PanelProbe();
        panel.setDomainZoomable(true);
        panel.mousePressed(mouse(panel, MouseEvent.MOUSE_PRESSED, 20, 30));
        panel.mouseDragged(mouse(panel, MouseEvent.MOUSE_DRAGGED, 55, 50));

        PanelProbe restored = TestUtils.serialised(panel);
        restored.mouseReleased(mouse(restored, MouseEvent.MOUSE_RELEASED,
                55, 50));
        invokeZoomMenu(restored);

        assertTrue(restored.zooms.isEmpty());
        assertEquals(new Point2D.Double(20, 30), restored.menuAnchors.get(0));
    }

    @Test
    void abortedZoomDoesNotDispatchAndClearsAnchor() {
        PanelProbe panel = new PanelProbe();
        panel.setZoomTriggerDistance(10);
        panel.mousePressed(mouse(panel, MouseEvent.MOUSE_PRESSED, 20, 30));
        panel.mouseDragged(mouse(panel, MouseEvent.MOUSE_DRAGGED, 21, 31));
        panel.mouseReleased(mouse(panel, MouseEvent.MOUSE_RELEASED, 21, 31));
        invokeZoomMenu(panel);

        assertTrue(panel.zooms.isEmpty());
        assertEquals(new Point2D.Double(-1, -1), panel.menuAnchors.get(0));
    }

    @Test
    void clickRetainsAnchorForMenuZoomWithoutDispatchingRectangle() {
        PanelProbe panel = new PanelProbe();
        panel.mousePressed(mouse(panel, MouseEvent.MOUSE_PRESSED, 20, 30));
        panel.mouseReleased(mouse(panel, MouseEvent.MOUSE_RELEASED, 20, 30));
        invokeZoomMenu(panel);

        assertTrue(panel.zooms.isEmpty());
        assertEquals(1, panel.menuAnchors.size());
        assertEquals(new Point2D.Double(20, 30), panel.menuAnchors.get(0));
    }

    @Test
    void cyclicAxisReservesRoomThroughSubclassTickHook() {
        CyclicAxisProbe axis = new CyclicAxisProbe();
        Graphics2D g2 = graphics();
        try {
            AxisSpace result = axis.reserveSpace(g2, null,
                    new Rectangle2D.Double(0, 0, 200, 150),
                    RectangleEdge.BOTTOM, new AxisSpace());
            assertEquals(1, axis.refreshes);
            assertTrue(result.getRight() > 0);
        } finally {
            g2.dispose();
        }
    }

    @Test
    void nestedCyclicReservationDoesNotDiscardOuterBoundaryTick() {
        CyclicAxisProbe axis = new CyclicAxisProbe();
        axis.nest = true;
        Graphics2D g2 = graphics();
        try {
            AxisSpace result = axis.reserveSpace(g2, null,
                    new Rectangle2D.Double(0, 0, 200, 150),
                    RectangleEdge.BOTTOM, new AxisSpace());
            assertEquals(1, axis.refreshes);
            assertEquals(1, axis.nestedReservations);
            assertTrue(result.getRight() > 0);
        } finally {
            g2.dispose();
        }
    }

    @Test
    void cyclicAxisDoesNotReuseBoundaryTickWhenLabelsBecomeInvisible() {
        CyclicAxisProbe axis = new CyclicAxisProbe();
        Graphics2D g2 = graphics();
        Rectangle2D area = new Rectangle2D.Double(0, 0, 200, 150);
        try {
            axis.reserveSpace(g2, null, area, RectangleEdge.BOTTOM,
                    new AxisSpace());
            axis.setTickLabelsVisible(false);
            AxisSpace result = axis.reserveSpace(g2, null, area,
                    RectangleEdge.BOTTOM, new AxisSpace());
            assertEquals(1, axis.refreshes);
            assertEquals(0.0, result.getRight());
        } finally {
            g2.dispose();
        }
    }

    private static MouseEvent mouse(ChartPanel panel, int id, int x, int y) {
        return new MouseEvent(panel, id, 0, 0, x, y, 1, false,
                MouseEvent.BUTTON1);
    }

    private static void invokeZoomMenu(PanelProbe panel) {
        panel.actionPerformed(new ActionEvent(panel,
                ActionEvent.ACTION_PERFORMED, ChartPanel.ZOOM_IN_BOTH_COMMAND));
    }

    private static Graphics2D graphics() {
        return new BufferedImage(400, 300, BufferedImage.TYPE_INT_ARGB)
                .createGraphics();
    }

    private static final class PlotProbe extends XYPlot {

        private final List<Rectangle2D> drawn = new ArrayList<>();

        @Override
        public void draw(Graphics2D g2, Rectangle2D area, Point2D anchor,
                PlotState parentState, PlotRenderingInfo info) {
            this.drawn.add((Rectangle2D) area.clone());
        }
    }

    private static final class CountingAxis extends NumberAxis {

        private int reservations;

        private boolean addPerpendicularMargins;

        private CountingAxis(String label) {
            super(label);
        }

        @Override
        public AxisSpace reserveSpace(Graphics2D g2, Plot plot,
                Rectangle2D area, RectangleEdge edge, AxisSpace space) {
            this.reservations++;
            AxisSpace result = super.reserveSpace(g2, plot, area, edge, space);
            if (this.addPerpendicularMargins) {
                if (RectangleEdge.isTopOrBottom(edge)) {
                    result.setLeft(40.0);
                    result.setRight(30.0);
                } else {
                    result.setTop(40.0);
                    result.setBottom(30.0);
                }
            }
            return result;
        }
    }

    private static final class DomainPlotProbe extends CombinedDomainXYPlot {

        private int calculations;

        private boolean cache;

        private AxisSpace cachedSpace;

        private boolean nest;

        private DomainPlotProbe() {
            super(new CountingAxis("domain"));
        }

        @Override
        protected AxisSpace calculateAxisSpace(Graphics2D g2,
                Rectangle2D area) {
            this.calculations++;
            if (this.cache && this.cachedSpace != null) {
                return this.cachedSpace;
            }
            AxisSpace replacement = new AxisSpace();
            replacement.ensureAtLeast(super.calculateAxisSpace(g2, area));
            if (this.nest) {
                this.nest = false;
                draw(g2, new Rectangle2D.Double(0, 0, 120, 120), null,
                        null, null);
            }
            this.cachedSpace = replacement;
            return replacement;
        }
    }

    private static final class RangePlotProbe extends CombinedRangeXYPlot {

        private int calculations;

        private boolean cache;

        private AxisSpace cachedSpace;

        private RangePlotProbe() {
            super(new CountingAxis("range"));
        }

        @Override
        protected AxisSpace calculateAxisSpace(Graphics2D g2,
                Rectangle2D area) {
            this.calculations++;
            if (this.cache && this.cachedSpace != null) {
                return this.cachedSpace;
            }
            AxisSpace replacement = new AxisSpace();
            replacement.ensureAtLeast(super.calculateAxisSpace(g2, area));
            this.cachedSpace = replacement;
            return replacement;
        }
    }

    private static final class PanelProbe extends ChartPanel {

        private final List<Rectangle2D> zooms = new ArrayList<>();

        private final List<Point2D> menuAnchors = new ArrayList<>();

        private PanelProbe() {
            super(new JFreeChart(new XYPlot(null, new NumberAxis("domain"),
                    new NumberAxis("range"), null)));
        }

        @Override
        public Rectangle2D getScreenDataArea(int x, int y) {
            return new Rectangle2D.Double(0, 0, 100, 100);
        }

        @Override
        public Graphics getGraphics() {
            return graphics();
        }

        @Override
        public void zoom(Rectangle2D selection) {
            this.zooms.add((Rectangle2D) selection.clone());
        }

        @Override
        public void zoomInBoth(double x, double y) {
            this.menuAnchors.add(new Point2D.Double(x, y));
        }
    }

    private static final class CyclicAxisProbe extends CyclicNumberAxis {

        private int refreshes;

        private int nestedReservations;

        private boolean nest;

        private CyclicAxisProbe() {
            super(10, "cycle");
            setRange(0, 10);
            setTickUnit(new NumberTickUnit(2));
        }

        @Override
        public List refreshTicks(Graphics2D g2, AxisState state,
                Rectangle2D area, RectangleEdge edge) {
            this.refreshes++;
            List ticks = new ArrayList(super.refreshTicks(g2, state, area,
                    edge));
            if (this.nest) {
                this.nest = false;
                this.nestedReservations++;
                setFixedDimension(5);
                try {
                    reserveSpace(g2, null, area, edge, new AxisSpace());
                } finally {
                    setFixedDimension(0);
                }
            }
            return ticks;
        }
    }
}
