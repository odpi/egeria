/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.jdbc;

import org.odpi.openmetadata.adapters.connectors.integration.jdbc.transfer.model.JdbcColumn;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.NativeDataTypeMapper;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.TypeEmbeddedAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.databases.RelationalColumnProperties;
import org.testng.annotations.Test;

import java.lang.reflect.Proxy;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.HashMap;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

/**
 * Test what is catalogued about a column from the values that a JDBC driver reports for it.
 */
public class ColumnPropertiesTest
{
    /**
     * A text column has its length, comment and nullability.
     *
     * @throws SQLException not expected
     */
    @Test
    public void testTextColumn() throws SQLException
    {
        JdbcColumn column = getColumn(Types.VARCHAR, "varchar", 80, 0, DatabaseMetaData.columnNullable, "Full name", 0);

        RelationalColumnProperties properties = RelationalDatabaseCataloguer.buildColumnProperties(column, "test::name");

        assertEquals(properties.getLength(), Integer.valueOf(80));
        assertNull(properties.getPrecision());
        assertEquals(properties.getIsNullable(), Boolean.TRUE);
        assertEquals(properties.getDescription(), "Full name");

        TypeEmbeddedAttributeProperties dataType = RelationalDatabaseCataloguer.buildDataTypeProperties(column);

        assertEquals(dataType.getDataType(), "string");
        assertEquals(dataType.getAdditionalProperties().get(NativeDataTypeMapper.NATIVE_DATA_TYPE_PROPERTY), "varchar");
    }


    /**
     * A length of zero means that there is no limit.
     *
     * @throws SQLException not expected
     */
    @Test
    public void testUnlimitedColumn() throws SQLException
    {
        for (int columnSize : new int[]{-1, 0, 1073741823, Integer.MAX_VALUE})
        {
            JdbcColumn column = getColumn(Types.VARCHAR, "text", columnSize, 0, DatabaseMetaData.columnNullableUnknown, " ", 0);

            RelationalColumnProperties properties = RelationalDatabaseCataloguer.buildColumnProperties(column, "test::notes");

            assertEquals(properties.getLength(), Integer.valueOf(0));
            assertNull(properties.getIsNullable());
            assertNull(properties.getDescription());
        }
    }


    /**
     * A decimal column has its number of digits and decimal places, if it was declared with them.
     *
     * @throws SQLException not expected
     */
    @Test
    public void testDecimalColumn() throws SQLException
    {
        RelationalColumnProperties properties = RelationalDatabaseCataloguer.buildColumnProperties(
                getColumn(Types.NUMERIC, "numeric", 10, 2, DatabaseMetaData.columnNoNulls, null, 0), "test::price");

        assertEquals(properties.getLength(), Integer.valueOf(10));
        assertEquals(properties.getPrecision(), Integer.valueOf(2));
        assertEquals(properties.getIsNullable(), Boolean.FALSE);

        /*
         * Oracle reports a scale of -127 for a NUMBER with no precision.
         */
        properties = RelationalDatabaseCataloguer.buildColumnProperties(
                getColumn(Types.DECIMAL, "NUMBER", 0, -127, DatabaseMetaData.columnNoNulls, null, 0), "test::price");

        assertNull(properties.getLength());
        assertNull(properties.getPrecision());
    }


    /**
     * A column of a user-defined type has the data type that the type is based on.
     *
     * @throws SQLException not expected
     */
    @Test
    public void testDistinctType() throws SQLException
    {
        assertEquals(RelationalDatabaseCataloguer.buildDataTypeProperties(
                getColumn(Types.DISTINCT, "order_number", 10, 0, DatabaseMetaData.columnNoNulls, null, Types.INTEGER)).getDataType(), "int");
        assertEquals(RelationalDatabaseCataloguer.buildDataTypeProperties(
                getColumn(Types.DISTINCT, "order_number", 10, 0, DatabaseMetaData.columnNoNulls, null, 0)).getDataType(), "Other");
    }


    /**
     * Create a column from the values reported by a JDBC driver.
     *
     * @return column
     * @throws SQLException not expected
     */
    private static JdbcColumn getColumn(int dataType, String typeName, int columnSize, int decimalDigits, int nullable, String remarks, int sourceDataType) throws SQLException
    {
        Map<String, Object> values = new HashMap<>();

        values.put("TABLE_NAME", "test");
        values.put("COLUMN_NAME", "column");
        values.put("DATA_TYPE", dataType);
        values.put("TYPE_NAME", typeName);
        values.put("COLUMN_SIZE", columnSize);
        values.put("DECIMAL_DIGITS", decimalDigits);
        values.put("NULLABLE", nullable);
        values.put("REMARKS", remarks);
        values.put("SOURCE_DATA_TYPE", (short) sourceDataType);

        return JdbcColumn.create((ResultSet) Proxy.newProxyInstance(ColumnPropertiesTest.class.getClassLoader(),
                                                                    new Class<?>[]{ResultSet.class},
                                                                    (proxy, method, arguments) ->
                                                                    {
                                                                        Object value = values.get((String) arguments[0]);

                                                                        return switch (method.getName())
                                                                        {
                                                                            case "getInt" -> (value == null) ? 0 : value;
                                                                            case "getShort" -> (value == null) ? (short) 0 : value;
                                                                            default -> value;
                                                                        };
                                                                    }));
    }
}
