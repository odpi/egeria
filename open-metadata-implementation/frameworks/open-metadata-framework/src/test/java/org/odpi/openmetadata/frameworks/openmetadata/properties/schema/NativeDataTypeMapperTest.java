/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.properties.schema;

import org.odpi.openmetadata.frameworks.openmetadata.types.DataType;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.sql.Types;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

/**
 * Test the conversion of native data types to canonical data types.  The JDBC values are the ones that each database's
 * driver reports for the type.
 */
public class NativeDataTypeMapperTest
{
    @DataProvider(name = "jdbcTypes")
    public Object[][] getJDBCTypes()
    {
        return new Object[][] {
                /* PostgreSQL */
                {Types.SMALLINT, "int2", 5, DataType.SHORT},
                {Types.INTEGER, "serial", 10, DataType.INT},
                {Types.BIGINT, "int8", 19, DataType.LONG},
                {Types.NUMERIC, "numeric", 10, DataType.BIGDECIMAL},
                {Types.REAL, "float4", 8, DataType.FLOAT},
                {Types.DOUBLE, "float8", 17, DataType.DOUBLE},
                {Types.DOUBLE, "money", 2147483647, DataType.BIGDECIMAL},
                {Types.BIT, "bool", 1, DataType.BOOLEAN},
                {Types.BIT, "bit", 8, DataType.STRING},
                {Types.CHAR, "bpchar", 1, DataType.CHAR},
                {Types.CHAR, "bpchar", 10, DataType.STRING},
                {Types.VARCHAR, "text", 2147483647, DataType.STRING},
                {Types.DATE, "date", 13, DataType.LOCAL_DATE},
                {Types.TIME, "time", 15, DataType.STRING},
                {Types.TIMESTAMP, "timestamp", 29, DataType.LOCAL_DATE_TIME},
                {Types.TIMESTAMP, "timestamptz", 35, DataType.DATE},
                {Types.BINARY, "bytea", 2147483647, DataType.OBJECT},
                {Types.OTHER, "uuid", 2147483647, DataType.STRING},
                {Types.OTHER, "jsonb", 2147483647, DataType.STRING},
                {Types.OTHER, "interval", 49, DataType.STRING},
                {Types.ARRAY, "_text", 2147483647, DataType.ARRAY_STRING},
                {Types.ARRAY, "_int4", 10, DataType.ARRAY_INT},
                {Types.ARRAY, "_numeric", 0, DataType.OBJECT},
                {Types.SQLXML, "xml", 2147483647, DataType.STRING},
                /* Oracle */
                {Types.DECIMAL, "NUMBER", 10, DataType.BIGDECIMAL},
                {Types.TIMESTAMP, "DATE", 7, DataType.LOCAL_DATE_TIME},
                {Types.TIMESTAMP, "TIMESTAMP(6)", 11, DataType.LOCAL_DATE_TIME},
                {-101, "TIMESTAMP(6) WITH TIME ZONE", 13, DataType.DATE},
                {-102, "TIMESTAMP(6) WITH LOCAL TIME ZONE", 11, DataType.DATE},
                {-103, "INTERVAL YEAR(2) TO MONTH", 2, DataType.STRING},
                {100, "BINARY_FLOAT", 4, DataType.FLOAT},
                {101, "BINARY_DOUBLE", 8, DataType.DOUBLE},
                {Types.FLOAT, "FLOAT", 126, DataType.DOUBLE},
                {Types.OTHER, "NVARCHAR2", 20, DataType.STRING},
                {Types.VARBINARY, "RAW", 16, DataType.OBJECT},
                /* Microsoft SQL Server */
                {Types.TINYINT, "tinyint", 3, DataType.SHORT},
                {Types.INTEGER, "int identity", 10, DataType.INT},
                {Types.BIT, "bit", 1, DataType.BOOLEAN},
                {Types.CHAR, "uniqueidentifier", 36, DataType.STRING},
                {Types.DECIMAL, "money", 19, DataType.BIGDECIMAL},
                {Types.TIMESTAMP, "datetime2", 27, DataType.LOCAL_DATE_TIME},
                {-155, "datetimeoffset", 34, DataType.DATE},
                {Types.BINARY, "timestamp", 8, DataType.OBJECT},
                {-150, "sql_variant", 8000, DataType.OBJECT},
                /* Db2 */
                {Types.OTHER, "DECFLOAT", 34, DataType.BIGDECIMAL},
                {Types.BINARY, "CHAR () FOR BIT DATA", 10, DataType.OBJECT},
                /* DuckDB */
                {Types.TINYINT, "TINYINT", 8, DataType.SHORT},
                {Types.INTEGER, "USMALLINT", 0, DataType.INT},
                {Types.BIGINT, "UINTEGER", 0, DataType.LONG},
                {Types.OTHER, "UBIGINT", 0, DataType.BIGINTEGER},
                {Types.OTHER, "HUGEINT", 128, DataType.BIGINTEGER},
                {Types.FLOAT, "FLOAT", 24, DataType.FLOAT},
                {Types.BIT, "BIT", 0, DataType.STRING},
                {Types.TIMESTAMP_WITH_TIMEZONE, "TIMESTAMP WITH TIME ZONE", 0, DataType.DATE},
                {Types.OTHER, "TIMESTAMP_NS", 0, DataType.LOCAL_DATE_TIME},
                {Types.OTHER, "INTEGER[]", 0, DataType.ARRAY_INT},
                {Types.OTHER, "VARCHAR[3]", 0, DataType.ARRAY_STRING},
                {Types.STRUCT, "STRUCT(x INTEGER)", 0, DataType.OBJECT},
                {Types.OTHER, "MAP(VARCHAR, INTEGER)", 0, DataType.MAP_STRING_INT},
                {Types.OTHER, null, 0, DataType.OBJECT},
        };
    }


    @Test(dataProvider = "jdbcTypes")
    public void testJDBCTypes(int jdbcType, String nativeTypeName, int columnSize, DataType expected)
    {
        assertEquals(NativeDataTypeMapper.getDataTypeFromJDBC(jdbcType, nativeTypeName, columnSize), expected);
    }


    @DataProvider(name = "typeNames")
    public Object[][] getTypeNames()
    {
        return new Object[][] {
                {"STRING", DataType.STRING},
                {"BYTE", DataType.BYTE},
                {"tinyint", DataType.SHORT},
                {"LONG", DataType.LONG},
                {"int unsigned", DataType.LONG},
                {"bigint(20) unsigned", DataType.BIGINTEGER},
                {"decimal(10,2)", DataType.BIGDECIMAL},
                {"float", DataType.FLOAT},
                {"float(53)", DataType.DOUBLE},
                {"Double Precision", DataType.DOUBLE},
                {"char", DataType.CHAR},
                {"char(1)", DataType.CHAR},
                {"char(10)", DataType.STRING},
                {" varchar( 20 ) ", DataType.STRING},
                {"date", DataType.LOCAL_DATE},
                {"timestamp", DataType.LOCAL_DATE_TIME},
                {"timestamp(6)  with time zone", DataType.DATE},
                {"timestamp_ltz", DataType.DATE},
                {"array<string>", DataType.ARRAY_STRING},
                {"array<int>", DataType.ARRAY_INT},
                {"array<bigint>", DataType.OBJECT},
                {"map<string,string>", DataType.MAP_STRING_STRING},
                {"map<string,bigint>", DataType.MAP_STRING_LONG},
                {"map<string,boolean>", DataType.MAP_STRING_BOOLEAN},
                {"map<string,float>", DataType.MAP_STRING_DOUBLE},
                {"map<string,timestamp_ltz>", DataType.MAP_STRING_DATE},
                {"map<varchar(20),array<string>>", DataType.MAP_STRING_ARRAY_STRING},
                {"map<string,struct<a:int,b:string>>", DataType.MAP_STRING_OBJECT},
                {"map<int,string>", DataType.OBJECT},
                {"map<string>", DataType.OBJECT},
                {"struct<a:int>", DataType.OBJECT},
                {"uniontype<int,string>", DataType.OBJECT},
                {"binary", DataType.OBJECT},
                {"void", DataType.OBJECT},
                {"INT16", DataType.SHORT},
                {"INT32", DataType.INT},
                {"INT64", DataType.LONG},
                {"FLOAT32", DataType.FLOAT},
                {"FLOAT64", DataType.DOUBLE},
                {"BIGNUMERIC", DataType.BIGDECIMAL},
                {"my_type", DataType.OBJECT},
        };
    }


    @Test(dataProvider = "typeNames")
    public void testTypeNames(String nativeTypeName, DataType expected)
    {
        assertEquals(NativeDataTypeMapper.getDataTypeFromName(nativeTypeName), expected);
    }


    @DataProvider(name = "openAPITypes")
    public Object[][] getOpenAPITypes()
    {
        return new Object[][] {
                {"string", null, DataType.STRING},
                {"string", "uuid", DataType.STRING},
                {"string", "date", DataType.LOCAL_DATE},
                {"string", "date-time", DataType.DATE},
                {"string", "byte", DataType.OBJECT},
                {"string", "binary", DataType.OBJECT},
                {"integer", "int32", DataType.INT},
                {"integer", "int64", DataType.LONG},
                {"integer", null, DataType.BIGINTEGER},
                {"number", "float", DataType.FLOAT},
                {"number", "double", DataType.DOUBLE},
                {"number", null, DataType.BIGDECIMAL},
                {"boolean", null, DataType.BOOLEAN},
                {"array", null, DataType.OBJECT},
                {"null", null, DataType.OBJECT},
                {null, "int64", null},
                {" ", null, null},
        };
    }


    @Test(dataProvider = "openAPITypes")
    public void testOpenAPITypes(String type, String format, DataType expected)
    {
        assertEquals(NativeDataTypeMapper.getDataTypeFromOpenAPI(type, format), expected);
    }


    @Test
    public void testMissingTypeName()
    {
        assertNull(NativeDataTypeMapper.getDataTypeFromName(null));
        assertNull(NativeDataTypeMapper.getDataTypeFromName(" "));
        assertNull(NativeDataTypeMapper.getTypeEmbeddedAttributeProperties(null, null));
    }


    @Test
    public void testClassificationProperties()
    {
        TypeEmbeddedAttributeProperties properties = NativeDataTypeMapper.getTypeEmbeddedAttributeProperties(DataType.BIGDECIMAL, "NUMBER");

        assertEquals(properties.getDataType(), "bigdecimal");
        assertEquals(properties.getAdditionalProperties(), Map.of(NativeDataTypeMapper.NATIVE_DATA_TYPE_PROPERTY, "NUMBER"));
        assertNull(NativeDataTypeMapper.getTypeEmbeddedAttributeProperties(DataType.OBJECT, null).getAdditionalProperties());
    }
}
