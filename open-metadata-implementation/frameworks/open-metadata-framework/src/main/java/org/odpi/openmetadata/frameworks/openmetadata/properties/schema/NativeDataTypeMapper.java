/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.properties.schema;

import org.odpi.openmetadata.frameworks.openmetadata.types.DataType;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.sql.Types;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * NativeDataTypeMapper converts the data types used by databases and data catalogs into the canonical data types
 * defined in {@link DataType}.  It is shared by the connectors that catalog columns, so that the same kind of column has
 * the same data type in open metadata, wherever it came from.
 * <br>
 * The canonical type is always able to hold every value of the native type.  Where there is no close match, text-like
 * values (such as times, intervals, UUIDs, JSON and XML) are strings, and anything else (such as binary values and
 * structures) is {@link DataType#OBJECT}.  The connectors keep the native type name alongside the canonical name.
 */
public class NativeDataTypeMapper
{
    /**
     * Name of the additional property of the TypeEmbeddedAttribute classification that holds the native type name.
     */
    public static final String NATIVE_DATA_TYPE_PROPERTY = "nativeDataType";

    /*
     * Largest number of binary digits in a single precision floating point number.
     */
    private static final int SINGLE_PRECISION_DIGITS = 24;

    /*
     * Oracle and Microsoft SQL Server have their own JDBC type codes for these types.
     */
    private static final int ORACLE_BINARY_FLOAT             = 100;
    private static final int ORACLE_BINARY_DOUBLE            = 101;
    private static final int ORACLE_TIMESTAMP_WITH_TIME_ZONE = -101;
    private static final int ORACLE_TIMESTAMP_LOCAL_ZONE     = -102;
    private static final int MSSQL_DATE_TIME_OFFSET          = -155;


    /**
     * Private constructor since all methods are static.
     */
    private NativeDataTypeMapper()
    {
    }


    /**
     * Return the canonical data type for a column described by a JDBC driver.
     *
     * @param jdbcType type code from java.sql.Types, or the driver's own extension to it
     * @param nativeTypeName the database's name for the type (may be null)
     * @param columnSize size of the column: characters for text, digits for numbers
     * @return data type
     */
    public static DataType getDataTypeFromJDBC(int    jdbcType,
                                               String nativeTypeName,
                                               int    columnSize)
    {
        DataType namedDataType = getDataTypeFromName(nativeTypeName);

        return switch (jdbcType)
        {
            case Types.BOOLEAN -> DataType.BOOLEAN;

            /*
             * Some databases use BIT for a boolean, and others for a string of bits.
             */
            case Types.BIT -> ((columnSize == 1) || (namedDataType == DataType.BOOLEAN)) ? DataType.BOOLEAN : DataType.STRING;

            /*
             * TINYINT is signed in some databases and unsigned in others.  A short holds both.
             */
            case Types.TINYINT, Types.SMALLINT -> DataType.SHORT;
            case Types.INTEGER -> DataType.INT;
            case Types.BIGINT -> DataType.LONG;
            case Types.REAL, ORACLE_BINARY_FLOAT -> DataType.FLOAT;
            case Types.FLOAT -> ((columnSize > 0) && (columnSize <= SINGLE_PRECISION_DIGITS)) ? DataType.FLOAT : DataType.DOUBLE;

            /*
             * PostgreSQL describes its money type as a double.
             */
            case Types.DOUBLE -> (namedDataType == DataType.BIGDECIMAL) ? DataType.BIGDECIMAL : DataType.DOUBLE;
            case ORACLE_BINARY_DOUBLE -> DataType.DOUBLE;
            case Types.NUMERIC, Types.DECIMAL -> DataType.BIGDECIMAL;
            case Types.CHAR, Types.NCHAR -> (columnSize == 1) ? DataType.CHAR : DataType.STRING;
            case Types.VARCHAR, Types.NVARCHAR, Types.LONGVARCHAR, Types.LONGNVARCHAR, Types.CLOB, Types.NCLOB,
                 Types.SQLXML, Types.ROWID, Types.DATALINK, Types.TIME, Types.TIME_WITH_TIMEZONE -> DataType.STRING;
            case Types.DATE -> DataType.LOCAL_DATE;

            /*
             * PostgreSQL uses the same code for timestamps with and without a time zone.
             */
            case Types.TIMESTAMP -> (namedDataType == DataType.DATE) ? DataType.DATE : DataType.LOCAL_DATE_TIME;
            case Types.TIMESTAMP_WITH_TIMEZONE, ORACLE_TIMESTAMP_WITH_TIME_ZONE, ORACLE_TIMESTAMP_LOCAL_ZONE, MSSQL_DATE_TIME_OFFSET -> DataType.DATE;
            case Types.BINARY, Types.VARBINARY, Types.LONGVARBINARY, Types.BLOB, Types.STRUCT, Types.REF -> DataType.OBJECT;
            default -> (namedDataType == null) ? DataType.OBJECT : namedDataType;
        };
    }


    /**
     * Return the canonical data type for a native type name such as "varchar(20)", "timestamp with time zone",
     * "array&lt;string&gt;" or "INTEGER[]".  The case of the name is ignored.
     *
     * @param nativeTypeName name of the type in the database or data catalog
     * @return data type, or null if there is no type name; OBJECT if the name is not recognized
     */
    public static DataType getDataTypeFromName(String nativeTypeName)
    {
        if ((nativeTypeName == null) || (nativeTypeName.isBlank()))
        {
            return null;
        }

        String typeName = nativeTypeName.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");

        if (typeName.endsWith("]") && typeName.contains("["))
        {
            return getArrayDataType(typeName.substring(0, typeName.lastIndexOf('[')));
        }

        if (typeName.startsWith("_"))
        {
            return getArrayDataType(typeName.substring(1));
        }

        if (typeName.startsWith("array<") && typeName.endsWith(">"))
        {
            return getArrayDataType(typeName.substring("array<".length(), typeName.length() - 1));
        }

        if ((typeName.startsWith("map<") && typeName.endsWith(">")) || (typeName.startsWith("map(") && typeName.endsWith(")")))
        {
            return getMapDataType(typeName.substring("map<".length(), typeName.length() - 1));
        }

        if (typeName.contains("<") || typeName.startsWith("struct"))
        {
            return DataType.OBJECT;
        }

        int    size     = getSize(typeName);
        String baseName = typeName.replaceAll("\\([^)]*\\)", "").replaceAll("\\s+", " ").replace(" identity", "").trim();

        if (baseName.startsWith("interval"))
        {
            return DataType.STRING;
        }

        return switch (baseName)
        {
            case "boolean", "bool" -> DataType.BOOLEAN;
            case "byte" -> DataType.BYTE;
            case "tinyint", "tinyint unsigned", "utinyint", "smallint", "short", "int2", "int16", "smallserial" -> DataType.SHORT;
            case "int", "integer", "int4", "int32", "serial", "mediumint", "mediumint unsigned", "smallint unsigned", "usmallint" -> DataType.INT;
            case "bigint", "long", "int8", "int64", "bigserial", "int unsigned", "integer unsigned", "uinteger" -> DataType.LONG;
            case "bigint unsigned", "ubigint", "hugeint", "uhugeint", "biginteger" -> DataType.BIGINTEGER;
            case "float" -> (size > SINGLE_PRECISION_DIGITS) ? DataType.DOUBLE : DataType.FLOAT;
            case "real", "float4", "float32", "binary_float" -> DataType.FLOAT;
            case "double", "double precision", "float8", "float64", "binary_double" -> DataType.DOUBLE;
            case "decimal", "numeric", "dec", "number", "money", "smallmoney", "decfloat", "bigdecimal", "bignumeric" -> DataType.BIGDECIMAL;
            case "char", "character", "nchar", "bpchar" -> (size > 1) ? DataType.STRING : DataType.CHAR;
            case "string", "varchar", "varchar2", "nvarchar", "nvarchar2", "character varying", "long varchar", "text", "ntext",
                 "tinytext", "mediumtext", "longtext", "citext", "name", "clob", "nclob", "dbclob", "graphic", "vargraphic",
                 "uuid", "uniqueidentifier", "json", "jsonb", "xml", "xmltype", "enum", "rowid", "urowid",
                 "time", "timetz", "time with time zone", "time without time zone",
                 "bit", "varbit", "bit varying", "inet", "cidr", "macaddr", "macaddr8" -> DataType.STRING;
            case "date", "localdate" -> DataType.LOCAL_DATE;
            case "timestamp", "timestamp without time zone", "timestamp_ntz", "timestamp_s", "timestamp_ms", "timestamp_ns",
                 "datetime", "datetime2", "smalldatetime", "localdatetime" -> DataType.LOCAL_DATE_TIME;
            case "timestamptz", "timestamp with time zone", "timestamp with local time zone", "timestamp_ltz", "timestamp_tz",
                 "datetimeoffset" -> DataType.DATE;
            default -> DataType.OBJECT;
        };
    }


    /**
     * Return the canonical data type for a value described by an OpenAPI specification.
     *
     * @param type type of the value: string, integer, number, boolean, array or object
     * @param format optional format that refines the type, such as int64 or date-time (may be null)
     * @return data type, or null if there is no type; OBJECT if the type is not recognized
     */
    public static DataType getDataTypeFromOpenAPI(String type,
                                                  String format)
    {
        if ((type == null) || (type.isBlank()))
        {
            return null;
        }

        String formatName = (format == null) ? "" : format.trim().toLowerCase(Locale.ROOT);

        return switch (type.trim().toLowerCase(Locale.ROOT))
        {
            case "boolean" -> DataType.BOOLEAN;

            /*
             * Without a format, the specification sets no limit on the size of a number.
             */
            case "integer" -> switch (formatName)
            {
                case "int32" -> DataType.INT;
                case "int64" -> DataType.LONG;
                default -> DataType.BIGINTEGER;
            };
            case "number" -> switch (formatName)
            {
                case "float" -> DataType.FLOAT;
                case "double" -> DataType.DOUBLE;
                default -> DataType.BIGDECIMAL;
            };
            case "string" -> switch (formatName)
            {
                case "date" -> DataType.LOCAL_DATE;
                case "date-time" -> DataType.DATE;
                case "byte", "binary" -> DataType.OBJECT;
                default -> DataType.STRING;
            };
            default -> DataType.OBJECT;
        };
    }


    /**
     * Return the properties that describe the data type of a column.
     *
     * @param dataType canonical data type
     * @param nativeTypeName name of the type in the database or data catalog (may be null)
     * @return classification properties, or null if the data type is not known
     */
    public static TypeEmbeddedAttributeProperties getTypeEmbeddedAttributeProperties(DataType dataType,
                                                                                     String   nativeTypeName)
    {
        if (dataType == null)
        {
            return null;
        }

        TypeEmbeddedAttributeProperties properties = new TypeEmbeddedAttributeProperties();

        properties.setSchemaTypeName(OpenMetadataType.PRIMITIVE_SCHEMA_TYPE.typeName);
        properties.setDataType(dataType.getDisplayName());

        if (nativeTypeName != null)
        {
            Map<String, String> additionalProperties = new HashMap<>();

            additionalProperties.put(NATIVE_DATA_TYPE_PROPERTY, nativeTypeName);
            properties.setAdditionalProperties(additionalProperties);
        }

        return properties;
    }


    /**
     * Return the data type for an array.
     *
     * @param elementTypeName native type name of the array's elements
     * @return data type
     */
    private static DataType getArrayDataType(String elementTypeName)
    {
        DataType elementDataType = getDataTypeFromName(elementTypeName);

        if ((elementDataType == DataType.STRING) || (elementDataType == DataType.CHAR))
        {
            return DataType.ARRAY_STRING;
        }

        return isInt(elementDataType) ? DataType.ARRAY_INT : DataType.OBJECT;
    }


    /**
     * Return the data type for a map.
     *
     * @param keyAndValue native type names of the map's keys and values, separated by a comma
     * @return data type
     */
    private static DataType getMapDataType(String keyAndValue)
    {
        /*
         * The key is a simple type, so a comma that is not inside brackets ends it.
         */
        int separator = -1;
        int depth     = 0;

        for (int i = 0; (i < keyAndValue.length()) && (separator < 0); i++)
        {
            char character = keyAndValue.charAt(i);

            if ((character == '(') || (character == '<'))
            {
                depth++;
            }
            else if ((character == ')') || (character == '>'))
            {
                depth--;
            }
            else if ((character == ',') && (depth == 0))
            {
                separator = i;
            }
        }

        if ((separator < 0) || (getDataTypeFromName(keyAndValue.substring(0, separator)) != DataType.STRING))
        {
            return DataType.OBJECT;
        }

        DataType valueDataType = getDataTypeFromName(keyAndValue.substring(separator + 1));

        if (isInt(valueDataType))
        {
            return DataType.MAP_STRING_INT;
        }

        if (valueDataType == null)
        {
            return DataType.MAP_STRING_OBJECT;
        }

        return switch (valueDataType)
        {
            case STRING, CHAR -> DataType.MAP_STRING_STRING;
            case BOOLEAN -> DataType.MAP_STRING_BOOLEAN;
            case LONG -> DataType.MAP_STRING_LONG;
            case FLOAT, DOUBLE -> DataType.MAP_STRING_DOUBLE;
            case DATE -> DataType.MAP_STRING_DATE;
            case ARRAY_STRING -> DataType.MAP_STRING_ARRAY_STRING;
            default -> DataType.MAP_STRING_OBJECT;
        };
    }


    /**
     * Does every value of this data type fit in an int?
     *
     * @param dataType canonical data type (may be null)
     * @return boolean
     */
    private static boolean isInt(DataType dataType)
    {
        return (dataType == DataType.INT) || (dataType == DataType.SHORT) || (dataType == DataType.BYTE);
    }


    /**
     * Return the first number in the brackets that follow a type name.
     *
     * @param typeName type name, such as varchar(20)
     * @return number, or 0 if there is none
     */
    private static int getSize(String typeName)
    {
        String size = typeName.replaceFirst("^[^(]*\\(\\s*(\\d{1,9}).*$", "$1");

        return size.equals(typeName) ? 0 : Integer.parseInt(size);
    }
}
