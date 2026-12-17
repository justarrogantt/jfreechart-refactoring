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
 * -------------------------
 * CrosshairOverlayTest.java
 * -------------------------
 * (C) Copyright 2009-present, by David Gilbert and Contributors.
 *
 * Original Author:  David Gilbert;
 * Contributor(s):   -;
 *
 */

package org.jfree.chart.panel;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.Stroke;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.ObjectStreamClass;
import java.util.concurrent.atomic.AtomicInteger;

import org.jfree.chart.TestUtils;

import org.jfree.chart.plot.Crosshair;
import org.jfree.chart.ui.RectangleAnchor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for the {@link CrosshairOverlay} class.
 */
public class CrosshairOverlayTest {

    /**
     * Confirm that the equals method can distinguish all the required fields.
     */
    @Test
    public void testEquals() {
        CrosshairOverlay o1 = new CrosshairOverlay();
        CrosshairOverlay o2 = new CrosshairOverlay();
        assertEquals(o1, o2);
    }

    /**
     * Serialize an instance, restore it, and check for equality.
     */
    @Test
    public void testSerialization() {
        CrosshairOverlay o1 = new CrosshairOverlay();
        o1.addDomainCrosshair(new Crosshair(99.9));
        o1.addRangeCrosshair(new Crosshair(1.23, new GradientPaint(1.0f, 2.0f,
                Color.RED, 3.0f, 4.0f, Color.BLUE), new BasicStroke(1.1f)));
        CrosshairOverlay o2 = TestUtils.serialised(o1);
        assertEquals(o1, o2);
    }

    /**
     * Basic checks for cloning.
     */
    @Test
    public void testCloning() throws CloneNotSupportedException {
        CrosshairOverlay o1 = new CrosshairOverlay();
        o1.addDomainCrosshair(new Crosshair(99.9));
        o1.addRangeCrosshair(new Crosshair(1.23, new GradientPaint(1.0f, 2.0f,
                Color.RED, 3.0f, 4.0f, Color.BLUE), new BasicStroke(1.1f)));
        CrosshairOverlay o2 = (CrosshairOverlay) o1.clone();
        assertNotSame(o1, o2);
        assertSame(o1.getClass(), o2.getClass());
        assertEquals(o1, o2);

        o1.addDomainCrosshair(new Crosshair(3.21));
        o1.addRangeCrosshair(new Crosshair(4.32));
        assertNotEquals(o1, o2);
    }


    @Test
    public void horizontalLabelCallsGeneratorOnceAndRestoresGraphics() {
        assertLabelDrawn(true);
    }

    @Test
    public void verticalLabelCallsGeneratorOnceAndRestoresGraphics() {
        assertLabelDrawn(false);
    }

    @Test
    public void invisibleLabelSkipsGenerator() {
        Crosshair crosshair = new Crosshair();
        crosshair.setLabelGenerator(ignored -> {
            fail("Invisible label must not call its generator");
            return "";
        });
        draw(false, 50.0, crosshair);
    }

    @Test
    public void lineOutsideDataAreaSkipsGenerator() {
        Crosshair crosshair = new Crosshair();
        crosshair.setLabelVisible(true);
        crosshair.setLabelGenerator(ignored -> {
            fail("Line outside the data area must not generate a label");
            return "";
        });
        draw(true, 101.0, crosshair);
    }

    @Test
    public void emptyAndNullLabelsSkipStyleCalls() {
        Crosshair crosshair = new Crosshair() {
            @Override
            public Font getLabelFont() {
                fail("A label with no text must not read its style");
                return null;
            }
        };
        crosshair.setLabelVisible(true);
        crosshair.setLabelGenerator(ignored -> "");
        draw(false, 50.0, crosshair);
        crosshair.setLabelGenerator(ignored -> null);
        draw(true, 50.0, crosshair);
    }

    @Test
    public void disabledOutlineSkipsOutlineGetters() {
        Crosshair crosshair = new Crosshair() {
            @Override
            public Paint getLabelOutlinePaint() {
                fail("Hidden outline must not read its paint");
                return null;
            }

            @Override
            public Stroke getLabelOutlineStroke() {
                fail("Hidden outline must not read its stroke");
                return null;
            }
        };
        crosshair.setLabelVisible(true);
        crosshair.setLabelOutlineVisible(false);
        draw(true, 50.0, crosshair);
    }

    @Test
    public void snapshotCapturesStyleAfterGeneratorUpdatesIt() {
        Crosshair crosshair = new Crosshair();
        crosshair.setLabelVisible(true);
        crosshair.setLabelGenerator(current -> {
            current.setLabelXOffset(17.0);
            current.setLabelPaint(Color.RED);
            return "Updated";
        });

        Crosshair.LabelSnapshot label = crosshair.snapshotLabel();
        crosshair.setLabelXOffset(5.0);
        crosshair.setLabelPaint(Color.BLACK);

        assertEquals("Updated", label.getText());
        assertEquals(17.0, label.getXOffset());
        assertEquals(Color.RED, label.getTextPaint());
    }

    @Test
    public void keepsSerializationIdentifierForExistingCrosshairs() {
        assertEquals(-5944616086754135427L,
                ObjectStreamClass.lookup(Crosshair.class).getSerialVersionUID());
    }

    private void assertLabelDrawn(boolean horizontal) {
        AtomicInteger calls = new AtomicInteger();
        Crosshair crosshair = new Crosshair(50.0, Color.BLUE,
                new BasicStroke(1.0f));
        crosshair.setLabelVisible(true);
        crosshair.setLabelAnchor(RectangleAnchor.CENTER);
        crosshair.setLabelBackgroundPaint(Color.YELLOW);
        crosshair.setLabelGenerator(current -> {
            assertSame(crosshair, current);
            calls.incrementAndGet();
            return "Label";
        });

        BufferedImage image = draw(horizontal, 50.0, crosshair);

        assertEquals(1, calls.get());
        assertEquals(Color.BLUE.getRGB(), image.getRGB(
                horizontal ? 5 : 50, horizontal ? 50 : 5));
        assertTrue(containsColor(image, Color.YELLOW));
    }

    private BufferedImage draw(boolean horizontal, double coordinate,
            Crosshair crosshair) {
        BufferedImage image = new BufferedImage(100, 100,
                BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = image.createGraphics();
        Paint paint = Color.MAGENTA;
        Stroke stroke = new BasicStroke(2.0f);
        Font font = new Font(Font.DIALOG, Font.PLAIN, 18);
        try {
            g2.setPaint(paint);
            g2.setStroke(stroke);
            g2.setFont(font);
            CrosshairOverlay overlay = new CrosshairOverlay();
            Rectangle2D area = new Rectangle2D.Double(0, 0, 100, 100);
            if (horizontal) {
                overlay.drawHorizontalCrosshair(g2, area, coordinate, crosshair);
            } else {
                overlay.drawVerticalCrosshair(g2, area, coordinate, crosshair);
            }
            assertEquals(paint, g2.getPaint());
            assertEquals(stroke, g2.getStroke());
            assertEquals(font, g2.getFont());
            return image;
        } finally {
            g2.dispose();
        }
    }

    private boolean containsColor(BufferedImage image, Color color) {
        for (int x = 0; x < image.getWidth(); x++) {
            for (int y = 0; y < image.getHeight(); y++) {
                if (image.getRGB(x, y) == color.getRGB()) {
                    return true;
                }
            }
        }
        return false;
    }
}
