/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.unitycatalog.sync;

import org.odpi.openmetadata.adapters.connectors.unitycatalog.properties.ColumnTypeName;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.properties.DataFieldInfo;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.NativeDataTypeMapper;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.TypeEmbeddedAttributeProperties;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

/**
 * Test the data types catalogued for Unity Catalog columns and function parameters.
 */
public class UnityCatalogDataTypeTest
{
    @DataProvider(name = "columnTypes")
    public Object[][] getColumnTypes()
    {
        return new Object[][] {
                {ColumnTypeName.BOOLEAN, "boolean", "boolean"},
                {ColumnTypeName.BYTE, "tinyint", "byte"},
                {ColumnTypeName.SHORT, "smallint", "short"},
                {ColumnTypeName.INT, "int", "int"},
                {ColumnTypeName.LONG, "bigint", "long"},
                {ColumnTypeName.FLOAT, "float", "float"},
                {ColumnTypeName.DOUBLE, "double", "double"},
                {ColumnTypeName.DATE, "date", "localdate"},
                {ColumnTypeName.TIMESTAMP, "timestamp", "date"},
                {ColumnTypeName.TIMESTAMP_NTZ, "timestamp_ntz", "localdatetime"},
                {ColumnTypeName.STRING, "string", "string"},
                {ColumnTypeName.BINARY, "binary", "Other"},
                {ColumnTypeName.DECIMAL, "decimal(10,2)", "bigdecimal"},
                {ColumnTypeName.INTERVAL, "interval day to second", "string"},
                {ColumnTypeName.ARRAY, "array<string>", "array<string>"},
                {ColumnTypeName.ARRAY, "array<int>", "array<int>"},
                {ColumnTypeName.ARRAY, "array<double>", "Other"},
                {ColumnTypeName.STRUCT, "struct<a:int>", "Other"},
                {ColumnTypeName.MAP, "map<string,int>", "map<string,int>"},
                {ColumnTypeName.MAP, "map<string,timestamp>", "map<string,date>"},
                {ColumnTypeName.CHAR, "char(10)", "string"},
                {ColumnTypeName.CHAR, "char(1)", "char"},
                {ColumnTypeName.NULL, "void", "Other"},
                {ColumnTypeName.USER_DEFINED_TYPE, "point", "Other"},
                {ColumnTypeName.TABLE_TYPE, "table", "Other"},
        };
    }


    @Test(dataProvider = "columnTypes")
    public void testColumnTypes(ColumnTypeName typeName, String typeText, String expected)
    {
        TypeEmbeddedAttributeProperties properties = OSSUnityCatalogInsideCatalogSyncBase.getDataTypeProperties(getDataField(typeName.getValue(), typeText));

        assertEquals(properties.getDataType(), expected);
        assertEquals(properties.getAdditionalProperties().get(NativeDataTypeMapper.NATIVE_DATA_TYPE_PROPERTY), typeText);
    }


    @Test
    public void testMissingValues()
    {
        assertNull(OSSUnityCatalogInsideCatalogSyncBase.getDataTypeProperties(getDataField(null, null)));
        assertEquals(OSSUnityCatalogInsideCatalogSyncBase.getDataTypeProperties(getDataField(null, "bigint")).getDataType(), "long");
        assertEquals(OSSUnityCatalogInsideCatalogSyncBase.getDataTypeProperties(getDataField("LONG", null)).getDataType(), "long");
    }


    private static DataFieldInfo getDataField(String typeName, String typeText)
    {
        DataFieldInfo dataField = new DataFieldInfo();

        dataField.setType_name(typeName);
        dataField.setType_text(typeText);

        return dataField;
    }
}
