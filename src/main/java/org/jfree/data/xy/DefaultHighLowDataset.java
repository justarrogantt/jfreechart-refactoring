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
 * --------------------------
 * DefaultHighLowDataset.java
 * --------------------------
 * (C) Copyright 2002-present, by David Gilbert.
 *
 * Original Author:  David Gilbert;
 * Contributor(s):   -;
 *
 */

package org.jfree.data.xy;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.ObjectStreamField;
import java.util.Arrays;
import java.util.Date;
import java.util.Objects;
import org.jfree.chart.util.Args;
import org.jfree.chart.util.PublicCloneable;

/**
 * A simple implementation of the {@link OHLCDataset} interface.  See also
 * the {@link DefaultOHLCDataset} class, which provides another implementation
 * that is very similar.
 */
public class DefaultHighLowDataset extends AbstractXYDataset
        implements OHLCDataset, PublicCloneable {

    /** The serial form used before prices were grouped into points. */
    private static final long serialVersionUID = 672048503539327813L;
    private static final ObjectStreamField[] serialPersistentFields = {
        new ObjectStreamField("seriesKey", Comparable.class),
        new ObjectStreamField("date", Date[].class),
        new ObjectStreamField("high", Number[].class),
        new ObjectStreamField("low", Number[].class),
        new ObjectStreamField("open", Number[].class),
        new ObjectStreamField("close", Number[].class),
        new ObjectStreamField("volume", Number[].class)
    };

    /** The series key. */
    private Comparable seriesKey;

    /**
     * The supplied date array.  Its elements and slots remain shared with
     * the caller, including when this dataset is cloned.
     */
    private Date[] date;

    /** The immutable price values, grouped by item. */
    private transient Prices prices;

    private enum PriceField {
        HIGH, LOW, OPEN, CLOSE, VOLUME
    }

    /**
     * A price observation.  Dates are kept separately because the constructor
     * retains the caller's date array.
     */
    private static final class PricePoint {
        private final Number high;
        private final Number low;
        private final Number open;
        private final Number close;
        private final Number volume;

        private PricePoint(Number high, Number low, Number open,
                Number close, Number volume) {
            this.high = high;
            this.low = low;
            this.open = open;
            this.close = close;
            this.volume = volume;
        }

        private Number value(PriceField field) {
            switch (field) {
                case HIGH: return this.high;
                case LOW: return this.low;
                case OPEN: return this.open;
                case CLOSE: return this.close;
                case VOLUME: return this.volume;
                default: throw new AssertionError(field);
            }
        }
    }

    /**
     * Stores points and each column's length.  The original constructor
     * permits columns of different lengths, and each accessor checks its
     * own column independently of the date count.
     */
    private static final class Prices {
        private final PricePoint[] points;
        private final int[] lengths;

        private Prices(Number[] high, Number[] low, Number[] open,
                Number[] close, Number[] volume) {
            this.lengths = new int[] {high.length, low.length, open.length,
                close.length, volume.length};
            int count = 0;
            for (int length : this.lengths) {
                count = Math.max(count, length);
            }
            this.points = new PricePoint[count];
            for (int i = 0; i < count; i++) {
                this.points[i] = new PricePoint(at(high, i), at(low, i),
                        at(open, i), at(close, i), at(volume, i));
            }
        }

        private static Number at(Number[] values, int index) {
            return index < values.length ? values[index] : null;
        }

        private Number value(PriceField field, int index) {
            int length = this.lengths[field.ordinal()];
            if (index < 0 || index >= length) {
                throw new ArrayIndexOutOfBoundsException(
                        "Index " + index + " out of bounds for length "
                        + length);
            }
            return this.points[index].value(field);
        }

        private Number[] toArray(PriceField field) {
            Number[] result = new Number[this.lengths[field.ordinal()]];
            for (int i = 0; i < result.length; i++) {
                result[i] = this.points[i].value(field);
            }
            return result;
        }

        private boolean sameValues(Prices that, PriceField field) {
            int length = this.lengths[field.ordinal()];
            if (length != that.lengths[field.ordinal()]) {
                return false;
            }
            for (int i = 0; i < length; i++) {
                if (!Objects.equals(this.points[i].value(field),
                        that.points[i].value(field))) {
                    return false;
                }
            }
            return true;
        }
    }

    /**
     * Constructs a new high/low/open/close dataset.
     * <p>
     * The current implementation allows only one series in the dataset.
     * This may be extended in a future version.
     *
     * @param seriesKey  the key for the series ({@code null} not
     *     permitted).
     * @param date  the dates ({@code null} not permitted).
     * @param high  the high values ({@code null} not permitted).
     * @param low  the low values ({@code null} not permitted).
     * @param open  the open values ({@code null} not permitted).
     * @param close  the close values ({@code null} not permitted).
     * @param volume  the volume values ({@code null} not permitted).
     */
    public DefaultHighLowDataset(Comparable seriesKey, Date[] date,
            double[] high, double[] low, double[] open, double[] close,
            double[] volume) {

        Args.nullNotPermitted(seriesKey, "seriesKey");
        Args.nullNotPermitted(date, "date");
        this.seriesKey = seriesKey;
        this.date = date;
        this.prices = new Prices(createNumberArray(high),
                createNumberArray(low), createNumberArray(open),
                createNumberArray(close), createNumberArray(volume));
    }

    /**
     * Returns the key for the series stored in this dataset.
     *
     * @param series  the index of the series (ignored, this dataset supports
     *     only one series and this method always returns the key for series 0).
     *
     * @return The series key (never {@code null}).
     */
    @Override
    public Comparable getSeriesKey(int series) {
        return this.seriesKey;
    }

    /**
     * Returns the x-value for one item in a series.  The value returned is a
     * {@code Long} instance generated from the underlying
     * {@code Date} object.  To avoid generating a new object instance,
     * you might prefer to call {@link #getXValue(int, int)}.
     *
     * @param series  the series (zero-based index).
     * @param item  the item (zero-based index).
     *
     * @return The x-value.
     *
     * @see #getXValue(int, int)
     * @see #getXDate(int, int)
     */
    @Override
    public Number getX(int series, int item) {
        return this.date[item].getTime();
    }

    /**
     * Returns the x-value for one item in a series, as a Date.
     * <p>
     * This method is provided for convenience only.
     *
     * @param series  the series (zero-based index).
     * @param item  the item (zero-based index).
     *
     * @return The x-value as a Date.
     *
     * @see #getX(int, int)
     */
    public Date getXDate(int series, int item) {
        return this.date[item];
    }

    /**
     * Returns the y-value for one item in a series.
     * <p>
     * This method (from the {@link XYDataset} interface) is mapped to the
     * {@link #getCloseValue(int, int)} method.
     *
     * @param series  the series (zero-based index).
     * @param item  the item (zero-based index).
     *
     * @return The y-value.
     *
     * @see #getYValue(int, int)
     */
    @Override
    public Number getY(int series, int item) {
        return getClose(series, item);
    }

    /**
     * Returns the high-value for one item in a series.
     *
     * @param series  the series (zero-based index).
     * @param item  the item (zero-based index).
     *
     * @return The high-value.
     *
     * @see #getHighValue(int, int)
     */
    @Override
    public Number getHigh(int series, int item) {
        return this.prices.value(PriceField.HIGH, item);
    }

    /**
     * Returns the high-value (as a double primitive) for an item within a
     * series.
     *
     * @param series  the series (zero-based index).
     * @param item  the item (zero-based index).
     *
     * @return The high-value.
     *
     * @see #getHigh(int, int)
     */
    @Override
    public double getHighValue(int series, int item) {
        double result = Double.NaN;
        Number h = getHigh(series, item);
        if (h != null) {
            result = h.doubleValue();
        }
        return result;
    }

    /**
     * Returns the low-value for one item in a series.
     *
     * @param series  the series (zero-based index).
     * @param item  the item (zero-based index).
     *
     * @return The low-value.
     *
     * @see #getLowValue(int, int)
     */
    @Override
    public Number getLow(int series, int item) {
        return this.prices.value(PriceField.LOW, item);
    }

    /**
     * Returns the low-value (as a double primitive) for an item within a
     * series.
     *
     * @param series  the series (zero-based index).
     * @param item  the item (zero-based index).
     *
     * @return The low-value.
     *
     * @see #getLow(int, int)
     */
    @Override
    public double getLowValue(int series, int item) {
        double result = Double.NaN;
        Number l = getLow(series, item);
        if (l != null) {
            result = l.doubleValue();
        }
        return result;
    }

    /**
     * Returns the open-value for one item in a series.
     *
     * @param series  the series (zero-based index).
     * @param item  the item (zero-based index).
     *
     * @return The open-value.
     *
     * @see #getOpenValue(int, int)
     */
    @Override
    public Number getOpen(int series, int item) {
        return this.prices.value(PriceField.OPEN, item);
    }

    /**
     * Returns the open-value (as a double primitive) for an item within a
     * series.
     *
     * @param series  the series (zero-based index).
     * @param item  the item (zero-based index).
     *
     * @return The open-value.
     *
     * @see #getOpen(int, int)
     */
    @Override
    public double getOpenValue(int series, int item) {
        double result = Double.NaN;
        Number open = getOpen(series, item);
        if (open != null) {
            result = open.doubleValue();
        }
        return result;
    }

    /**
     * Returns the close-value for one item in a series.
     *
     * @param series  the series (zero-based index).
     * @param item  the item (zero-based index).
     *
     * @return The close-value.
     *
     * @see #getCloseValue(int, int)
     */
    @Override
    public Number getClose(int series, int item) {
        return this.prices.value(PriceField.CLOSE, item);
    }

    /**
     * Returns the close-value (as a double primitive) for an item within a
     * series.
     *
     * @param series  the series (zero-based index).
     * @param item  the item (zero-based index).
     *
     * @return The close-value.
     *
     * @see #getClose(int, int)
     */
    @Override
    public double getCloseValue(int series, int item) {
        double result = Double.NaN;
        Number c = getClose(series, item);
        if (c != null) {
            result = c.doubleValue();
        }
        return result;
    }

    /**
     * Returns the volume-value for one item in a series.
     *
     * @param series  the series (zero-based index).
     * @param item  the item (zero-based index).
     *
     * @return The volume-value.
     *
     * @see #getVolumeValue(int, int)
     */
    @Override
    public Number getVolume(int series, int item) {
        return this.prices.value(PriceField.VOLUME, item);
    }

    /**
     * Returns the volume-value (as a double primitive) for an item within a
     * series.
     *
     * @param series  the series (zero-based index).
     * @param item  the item (zero-based index).
     *
     * @return The volume-value.
     *
     * @see #getVolume(int, int)
     */
    @Override
    public double getVolumeValue(int series, int item) {
        double result = Double.NaN;
        Number v = getVolume(series, item);
        if (v != null) {
            result = v.doubleValue();
        }
        return result;
    }

    /**
     * Returns the number of series in the dataset.
     * <p>
     * This implementation only allows one series.
     *
     * @return The number of series.
     */
    @Override
    public int getSeriesCount() {
        return 1;
    }

    /**
     * Returns the number of items in the specified series.
     *
     * @param series  the index (zero-based) of the series.
     *
     * @return The number of items in the specified series.
     */
    @Override
    public int getItemCount(int series) {
        return this.date.length;
    }

    /**
     * Tests this dataset for equality with an arbitrary instance.
     *
     * @param obj  the object ({@code null} permitted).
     *
     * @return A boolean.
     */
    @Override
    public boolean equals(Object obj) {
        if (obj == this) {
            return true;
        }
        if (!(obj instanceof DefaultHighLowDataset)) {
            return false;
        }
        DefaultHighLowDataset that = (DefaultHighLowDataset) obj;
        if (!this.seriesKey.equals(that.seriesKey)) {
            return false;
        }
        if (!Arrays.equals(this.date, that.date)) {
            return false;
        }
        if (!this.prices.sameValues(that.prices, PriceField.OPEN)) {
            return false;
        }
        if (!this.prices.sameValues(that.prices, PriceField.HIGH)) {
            return false;
        }
        if (!this.prices.sameValues(that.prices, PriceField.LOW)) {
            return false;
        }
        if (!this.prices.sameValues(that.prices, PriceField.CLOSE)) {
            return false;
        }
        if (!this.prices.sameValues(that.prices, PriceField.VOLUME)) {
            return false;
        }
        return true;
    }

    @Override
    public int hashCode() {
        int hash = 5;
        hash = 67 * hash + Objects.hashCode(this.seriesKey);
        return hash;
    }

    /**
     * Writes the original column-based serial form.
     *
     * @param stream  the output stream.
     * @throws IOException if writing fails.
     */
    private void writeObject(ObjectOutputStream stream) throws IOException {
        ObjectOutputStream.PutField fields = stream.putFields();
        fields.put("seriesKey", this.seriesKey);
        fields.put("date", this.date);
        fields.put("high", this.prices.toArray(PriceField.HIGH));
        fields.put("low", this.prices.toArray(PriceField.LOW));
        fields.put("open", this.prices.toArray(PriceField.OPEN));
        fields.put("close", this.prices.toArray(PriceField.CLOSE));
        fields.put("volume", this.prices.toArray(PriceField.VOLUME));
        stream.writeFields();
    }

    /**
     * Reads the original column-based serial form.
     *
     * @param stream  the input stream.
     * @throws IOException if reading fails.
     * @throws ClassNotFoundException if a serialized class cannot be found.
     */
    private void readObject(ObjectInputStream stream)
            throws IOException, ClassNotFoundException {
        ObjectInputStream.GetField fields = stream.readFields();
        this.seriesKey = (Comparable) fields.get("seriesKey", null);
        this.date = (Date[]) fields.get("date", null);
        this.prices = new Prices((Number[]) fields.get("high", null),
                (Number[]) fields.get("low", null),
                (Number[]) fields.get("open", null),
                (Number[]) fields.get("close", null),
                (Number[]) fields.get("volume", null));
    }

    /**
     * Constructs an array of Number objects from an array of doubles.
     *
     * @param data  the double values to convert ({@code null} not
     *     permitted).
     *
     * @return The data as an array of Number objects.
     */
    public static Number[] createNumberArray(double[] data) {
        Number[] result = new Number[data.length];
        for (int i = 0; i < data.length; i++) {
            result[i] = data[i];
        }
        return result;
    }

}
