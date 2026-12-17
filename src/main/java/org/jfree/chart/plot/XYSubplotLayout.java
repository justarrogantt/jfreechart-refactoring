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

package org.jfree.chart.plot;

import java.awt.geom.Rectangle2D;
import java.util.function.Supplier;

import org.jfree.chart.axis.AxisSpace;

/**
 * The subplot areas produced by one call to the existing axis-space hook.
 */
final class XYSubplotLayout {

    private static final ThreadLocal<XYSubplotLayout> CURRENT
            = new ThreadLocal<>();

    private final XYPlot owner;

    private Rectangle2D[] areas;

    XYSubplotLayout(XYPlot owner) {
        this.owner = owner;
    }

    /**
     * Captures the areas even if a subclass returns a different AxisSpace
     * from the one created by the default hook.
     */
    AxisSpace calculate(Supplier<AxisSpace> operation) {
        XYSubplotLayout previous = CURRENT.get();
        CURRENT.set(this);
        try {
            return operation.get();
        } finally {
            if (previous == null) {
                CURRENT.remove();
            } else {
                CURRENT.set(previous);
            }
        }
    }

    static boolean capture(XYPlot owner, Rectangle2D[] areas) {
        XYSubplotLayout current = CURRENT.get();
        if (current != null && current.owner == owner) {
            current.areas = areas;
            return true;
        }
        return false;
    }

    void reuseAreas(Rectangle2D[] previous) {
        this.areas = previous;
    }

    Rectangle2D[] getAreas() {
        return this.areas;
    }

    static AxisSpace sharedAxisSpace(AxisSpace reserved,
            boolean useLeftAndRight) {
        AxisSpace shared = new AxisSpace();
        if (useLeftAndRight) {
            shared.setLeft(reserved.getLeft());
            shared.setRight(reserved.getRight());
        } else {
            shared.setTop(reserved.getTop());
            shared.setBottom(reserved.getBottom());
        }
        return shared;
    }

    boolean hasAreas() {
        return this.areas != null;
    }

    Rectangle2D getArea(int index) {
        return this.areas[index];
    }
}
