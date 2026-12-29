/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.apacheatlas.integration.modules;

import org.mockito.Mockito;
import org.odpi.openmetadata.adapters.connectors.apacheatlas.resource.properties.AtlasEntity;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.NativeDataTypeMapper;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.TypeEmbeddedAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

/**
 * Test the data types catalogued for Apache Atlas columns.  Apache Atlas keeps the type of a hive_column in "type", and the
 * type of an rdbms_column in "data_type".
 */
public class AtlasColumnDataTypeTest
{
    @Test
    public void testHiveColumn()
    {
        ApacheHiveIntegrationModule module = Mockito.mock(ApacheHiveIntegrationModule.class, Mockito.CALLS_REAL_METHODS);

        checkDataType(module, "type", "bigint", "long");
        checkDataType(module, "type", "decimal(10,2)", "bigdecimal");
        checkDataType(module, "type", "map<string,string>", "map<string,string>");
        checkDataType(module, "type", "timestamp", "localdatetime");
        checkMissingDataType(module);
    }


    @Test
    public void testRDBMSColumn()
    {
        RDBMSIntegrationModule module = Mockito.mock(RDBMSIntegrationModule.class, Mockito.CALLS_REAL_METHODS);

        checkDataType(module, "data_type", "VARCHAR(20)", "string");
        checkDataType(module, "data_type", "INTEGER", "int");
        checkDataType(module, "data_type", "timestamp with time zone", "date");
        checkMissingDataType(module);
    }


    private static void checkDataType(DatabaseIntegrationModuleBase module, String propertyName, String nativeTypeName, String expected)
    {
        TypeEmbeddedAttributeProperties properties = module.getEgeriaDatabaseColumnTypeProperties(getColumn(Map.of(propertyName, nativeTypeName)),
                                                                                                 OpenMetadataType.PRIMITIVE_SCHEMA_TYPE.typeName);

        assertEquals(properties.getDataType(), expected);
        assertEquals(properties.getSchemaTypeName(), OpenMetadataType.PRIMITIVE_SCHEMA_TYPE.typeName);
        assertEquals(properties.getAdditionalProperties().get(NativeDataTypeMapper.NATIVE_DATA_TYPE_PROPERTY), nativeTypeName);
    }


    private static void checkMissingDataType(DatabaseIntegrationModuleBase module)
    {
        TypeEmbeddedAttributeProperties properties = module.getEgeriaDatabaseColumnTypeProperties(getColumn(Map.of("name", "column")),
                                                                                                 OpenMetadataType.PRIMITIVE_SCHEMA_TYPE.typeName);

        assertEquals(properties.getDataType(), "Other");
        assertNull(properties.getAdditionalProperties());
    }


    private static AtlasEntity getColumn(Map<String, Object> attributes)
    {
        AtlasEntity atlasEntity = new AtlasEntity();

        atlasEntity.setAttributes(new HashMap<>(attributes));

        return atlasEntity;
    }
}
