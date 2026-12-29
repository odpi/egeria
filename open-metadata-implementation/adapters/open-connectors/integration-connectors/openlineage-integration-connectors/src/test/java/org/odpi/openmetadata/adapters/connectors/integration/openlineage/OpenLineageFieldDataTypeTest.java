/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.openlineage;

import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageSchemaDataSetFacetField;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.NativeDataTypeMapper;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.TypeEmbeddedAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;


/**
 * Verify that the fields in a schema facet are given the canonical name of their data type, and keep the name in the event.
 */
public class OpenLineageFieldDataTypeTest
{
    @DataProvider(name = "fieldTypes")
    public Object[][] getFieldTypes()
    {
        return new Object[][] {
                {"VARCHAR", "string"},
                {"INTEGER", "int"},
                {"INT64", "long"},
                {"FLOAT64", "double"},
                {"decimal(10,2)", "bigdecimal"},
                {"timestamp", "localdatetime"},
                {"array<string>", "array<string>"},
                {"struct", "Other"},
        };
    }


    @Test(dataProvider = "fieldTypes")
    public void testFieldType(String eventType, String expected)
    {
        OpenLineageSchemaDataSetFacetField field = new OpenLineageSchemaDataSetFacetField();

        field.setType(eventType);

        TypeEmbeddedAttributeProperties properties = OpenLineageCataloguerIntegrationConnector.getDataTypeProperties(field);

        assertEquals(properties.getDataType(), expected);
        assertEquals(properties.getSchemaTypeName(), OpenMetadataType.PRIMITIVE_SCHEMA_TYPE.typeName);
        assertEquals(properties.getAdditionalProperties().get(NativeDataTypeMapper.NATIVE_DATA_TYPE_PROPERTY), eventType);
    }


    @Test
    public void testFieldWithNoType()
    {
        assertNull(OpenLineageCataloguerIntegrationConnector.getDataTypeProperties(new OpenLineageSchemaDataSetFacetField()));
    }
}
