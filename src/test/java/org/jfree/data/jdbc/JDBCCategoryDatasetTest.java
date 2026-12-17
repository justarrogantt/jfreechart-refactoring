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


package org.jfree.data.jdbc;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JDBCCategoryDatasetTest {

    @Test
    void numericTemporalAndTextCellsUseTheRequestedOrientation() throws Exception {
        Query query = new Query();
        JDBCCategoryDataset dataset = new JDBCCategoryDataset(query.connection);
        dataset.setTranspose(false);
        dataset.executeQuery("samples");

        assertEquals(Arrays.asList("count", "time", "parsed", "empty"),
                dataset.getColumnKeys());
        assertEquals(8, dataset.getValue("row", "count"));
        assertEquals(42L, dataset.getValue("row", "time"));
        assertEquals(2.5, dataset.getValue("row", "parsed"));
        assertNull(dataset.getValue("row", "empty"));

        Query transposed = new Query();
        JDBCCategoryDataset transposedDataset = new JDBCCategoryDataset(
                transposed.connection);
        transposedDataset.setTranspose(true);
        transposedDataset.executeQuery("samples");
        assertEquals("row", transposedDataset.getColumnKey(0));
        assertEquals(8, transposedDataset.getValue("count", "row"));
        assertEquals(42L, transposedDataset.getValue("time", "row"));
        assertEquals(2.5, transposedDataset.getValue("parsed", "row"));
        assertNull(transposedDataset.getValue("empty", "row"));
    }

    @Test
    void readsRecognizedColumnsOnceAndClosesResultBeforeStatement()
            throws Exception {
        Query query = new Query();
        JDBCCategoryDataset dataset = new JDBCCategoryDataset(query.connection);
        dataset.executeQuery("samples");

        assertEquals(Arrays.asList("statement", "query:samples", "key:1",
                "value:2", "value:3", "value:4", "value:5", "value:6",
                "closeResult", "closeStatement"), query.calls);
    }

    @Test
    void preservesTimestampCastFailureAndClosesResources() throws Exception {
        Query query = new Query();
        query.types[2] = Types.TIMESTAMP;
        query.values[2] = new Timestamp(42L);
        JDBCCategoryDataset dataset = new JDBCCategoryDataset(query.connection);

        assertThrows(ClassCastException.class,
                () -> dataset.executeQuery("samples"));

        assertEquals(Arrays.asList("statement", "query:samples", "key:1",
                "value:2", "value:3", "closeResult", "closeStatement"),
                query.calls);
    }

    private static final class Query {
        final List<String> calls = new ArrayList<>();
        private boolean hasRow = true;
        private final String[] names = {"category", "count", "time", "parsed",
            "empty", "bad", "unsupported"};
        private final int[] types = {Types.VARCHAR, Types.INTEGER, Types.DATE,
            Types.VARCHAR, Types.DOUBLE, Types.VARCHAR, Types.BOOLEAN};
        private final Object[] values = {"row", 8, new Date(42L), "2.5",
            null, "not a number", true};

        final Connection connection = mock(Connection.class, (proxy, method, args) -> {
            if ("createStatement".equals(method.getName())) {
                this.calls.add("statement");
                return this.statement;
            }
            throw new AssertionError(method.getName());
        });

        private final Statement statement = mock(Statement.class, (proxy, method, args) -> {
            switch (method.getName()) {
                case "executeQuery":
                    this.calls.add("query:" + args[0]);
                    return this.result;
                case "close":
                    this.calls.add("closeStatement");
                    return null;
                default:
                    throw new AssertionError(method.getName());
            }
        });

        private final ResultSet result = mock(ResultSet.class, (proxy, method, args) -> {
            switch (method.getName()) {
                case "getMetaData":
                    return this.metadata;
                case "next":
                    boolean next = this.hasRow;
                    this.hasRow = false;
                    return next;
                case "getString":
                    this.calls.add("key:" + args[0]);
                    return (String) this.values[(int) args[0] - 1];
                case "getObject":
                    this.calls.add("value:" + args[0]);
                    return this.values[(int) args[0] - 1];
                case "close":
                    this.calls.add("closeResult");
                    return null;
                default:
                    throw new AssertionError(method.getName());
            }
        });

        private final ResultSetMetaData metadata = mock(ResultSetMetaData.class,
                (proxy, method, args) -> {
                    switch (method.getName()) {
                        case "getColumnCount":
                            return this.names.length;
                        case "getColumnName":
                            return this.names[(int) args[0] - 1];
                        case "getColumnType":
                            return this.types[(int) args[0] - 1];
                        default:
                            throw new AssertionError(method.getName());
                    }
                });

        private static <T> T mock(Class<T> type, InvocationHandler handler) {
            return type.cast(Proxy.newProxyInstance(type.getClassLoader(),
                    new Class<?>[] {type}, handler));
        }
    }
}
