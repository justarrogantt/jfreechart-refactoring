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
 * JDBCCategoryValueReader.java
 * ------------------------
 * (C) Copyright 2002-present, by Bryan Scott and Contributors.
 *
 * Original Author:  Bryan Scott; Andy;
 * Contributor(s):   David Gilbert;
 *                   Thomas Morgner;
 *
 */

package org.jfree.data.jdbc;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.function.Consumer;

/**
 * Converts supported JDBC values into numbers for a category dataset.
 */
final class JDBCCategoryValueReader {

    private JDBCCategoryValueReader() {
    }

    /**
     * Passes a value to the destination if the source column can be used.
     */
    static void read(ResultSet resultSet, int column, int columnType,
            Consumer<Number> destination) throws SQLException {
        switch (columnType) {
            case Types.TINYINT:
            case Types.SMALLINT:
            case Types.INTEGER:
            case Types.BIGINT:
            case Types.FLOAT:
            case Types.DOUBLE:
            case Types.DECIMAL:
            case Types.NUMERIC:
            case Types.REAL:
                destination.accept((Number) resultSet.getObject(column));
                break;
            case Types.DATE:
            case Types.TIME:
            case Types.TIMESTAMP:
                Date date = (Date) resultSet.getObject(column);
                destination.accept(date.getTime());
                break;
            case Types.CHAR:
            case Types.VARCHAR:
            case Types.LONGVARCHAR:
                String text = (String) resultSet.getObject(column);
                try {
                    destination.accept(Double.valueOf(text));
                }
                catch (NumberFormatException e) {
                    // Ignore cells without a numeric representation.
                }
                break;
            default:
                // Unsupported columns are not added to the dataset.
                break;
        }
    }

}
