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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jfree.chart.util.Args;
import org.jfree.data.xy.XYDataset;

/** Resolves the axes associated with a plot's datasets. */
final class DatasetAxisMapping {

    private final Map<Integer, List<Integer>> axesByDataset;

    DatasetAxisMapping(Map<Integer, List<Integer>> axesByDataset) {
        this.axesByDataset = axesByDataset;
    }

    void map(int datasetIndex, List<Integer> axisIndices) {
        Args.requireNonNegative(datasetIndex, "index");
        if (axisIndices != null) {
            if (axisIndices.isEmpty()) {
                throw new IllegalArgumentException("Empty list not permitted.");
            }
            Set<Integer> uniqueIndices = new HashSet<>();
            for (Integer axisIndex : axisIndices) {
                if (!uniqueIndices.add(axisIndex)) {
                    throw new IllegalArgumentException("Indices must be unique.");
                }
            }
        }
        this.axesByDataset.put(datasetIndex, new ArrayList<>(axisIndices));
    }

    int primaryAxisFor(int datasetIndex) {
        Args.requireNonNegative(datasetIndex, "index");
        List<Integer> axisIndices = this.axesByDataset.get(datasetIndex);
        return axisIndices == null ? 0 : axisIndices.get(0);
    }

    List<XYDataset> datasetsFor(Integer axisIndex,
            Map<Integer, XYDataset> datasets) {
        Args.nullNotPermitted(axisIndex, "axisIndex");
        List<XYDataset> result = new ArrayList<>();
        for (Map.Entry<Integer, XYDataset> dataset : datasets.entrySet()) {
            List<Integer> axisIndices = this.axesByDataset.get(dataset.getKey());
            boolean mapped = axisIndices == null
                    ? axisIndex == 0 : axisIndices.contains(axisIndex);
            if (mapped) {
                result.add(dataset.getValue());
            }
        }
        return result;
    }
}
