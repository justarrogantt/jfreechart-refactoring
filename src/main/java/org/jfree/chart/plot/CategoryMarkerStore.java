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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.function.IntConsumer;
import org.jfree.chart.event.MarkerChangeListener;
import org.jfree.chart.ui.Layer;

/** Stores category plot markers by renderer index and paint layer. */
final class CategoryMarkerStore<M extends Marker> {

    private final Map<Integer, Collection<M>> foreground;
    private final Map<Integer, Collection<M>> background;

    CategoryMarkerStore(Map<Integer, Collection<M>> foreground,
            Map<Integer, Collection<M>> background) {
        this.foreground = foreground;
        this.background = background;
    }

    void add(int index, M marker, Layer layer, MarkerChangeListener listener) {
        Map<Integer, Collection<M>> markers = forLayer(layer);
        if (layer == Layer.FOREGROUND || layer == Layer.BACKGROUND) {
            markers.computeIfAbsent(index, key -> new ArrayList<>()).add(marker);
        }
        marker.addChangeListener(listener);
    }

    Collection<M> get(int index, Layer layer) {
        Collection<M> markers = null;
        if (layer == Layer.FOREGROUND || layer == Layer.BACKGROUND) {
            markers = forLayer(layer).get(index);
        }
        return markers == null ? null
                : Collections.unmodifiableCollection(markers);
    }

    boolean remove(int index, Marker marker, Layer layer) {
        Collection<M> markers = (layer == Layer.FOREGROUND
                ? this.foreground : this.background).get(index);
        return markers != null && markers.remove(marker);
    }

    void clear(int index, MarkerChangeListener listener) {
        clear(this.background, index, listener);
        clear(this.foreground, index, listener);
    }

    void clearAll(IntConsumer clearIndex) {
        clearAll(this.background, clearIndex);
        clearAll(this.foreground, clearIndex);
    }

    private Map<Integer, Collection<M>> forLayer(Layer layer) {
        if (layer == Layer.FOREGROUND) {
            return this.foreground;
        }
        return layer == Layer.BACKGROUND ? this.background : null;
    }

    private void clear(Map<Integer, Collection<M>> layer, int index,
            MarkerChangeListener listener) {
        Collection<M> markers = layer == null ? null : layer.get(index);
        if (markers != null) {
            for (M marker : markers) {
                marker.removeChangeListener(listener);
            }
            markers.clear();
        }
    }

    private void clearAll(Map<Integer, Collection<M>> layer,
            IntConsumer clearIndex) {
        if (layer != null) {
            for (Integer index : layer.keySet()) {
                clearIndex.accept(index);
            }
            layer.clear();
        }
    }
}
