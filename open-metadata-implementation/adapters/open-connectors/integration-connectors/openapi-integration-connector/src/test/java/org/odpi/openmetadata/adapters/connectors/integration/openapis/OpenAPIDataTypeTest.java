/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.openapis;

import org.mockito.ArgumentCaptor;
import org.odpi.openmetadata.adapters.connectors.integration.openapis.properties.OpenAPISchema;
import org.odpi.openmetadata.adapters.connectors.integration.openapis.properties.OpenAPISpecification;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.SchemaAttributeClient;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementClassification;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementHeader;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.NativeDataTypeMapper;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.SchemaAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.TypeEmbeddedAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;


/**
 * Verify that API parameters are given the canonical name of their data type, keep the name in the specification, and
 * that the data types of parameters that are already catalogued are corrected.
 */
public class OpenAPIDataTypeTest
{
    private static OpenAPISchema typed(String type, String format)
    {
        OpenAPISchema schema = new OpenAPISchema();

        schema.setType(type);
        schema.setFormat(format);

        return schema;
    }


    private static ElementHeader catalogued(String schemaTypeName, String dataType)
    {
        TypeEmbeddedAttributeProperties properties = new TypeEmbeddedAttributeProperties();

        properties.setSchemaTypeName(schemaTypeName);
        properties.setDataType(dataType);

        ElementClassification classification = new ElementClassification();

        classification.setClassificationProperties(properties);

        ElementHeader header = new ElementHeader();

        header.setSchemaType(classification);

        return header;
    }


    @Test
    public void testPrimitiveType()
    {
        TypeEmbeddedAttributeProperties properties = OpenAPIMonitorIntegrationConnector.buildTypeEmbeddedAttribute(typed("integer", "int64"));

        assertEquals(properties.getSchemaTypeName(), OpenMetadataType.PRIMITIVE_SCHEMA_TYPE.typeName);
        assertEquals(properties.getDataType(), "long");
        assertEquals(properties.getEncodingStandard(), "int64");
        assertEquals(properties.getAdditionalProperties(), Map.of(NativeDataTypeMapper.NATIVE_DATA_TYPE_PROPERTY, "integer"));
    }


    @Test
    public void testArrayTakesTheTypeOfItsElements()
    {
        OpenAPISchema array = typed("array", null);

        array.setItems(typed("string", "date-time"));

        TypeEmbeddedAttributeProperties properties = OpenAPIMonitorIntegrationConnector.buildTypeEmbeddedAttribute(array);

        assertEquals(properties.getDataType(), "date");
        assertEquals(properties.getAdditionalProperties(), Map.of(NativeDataTypeMapper.NATIVE_DATA_TYPE_PROPERTY, "string"));
    }


    @Test
    public void testNoPrimitiveType()
    {
        TypeEmbeddedAttributeProperties structure = OpenAPIMonitorIntegrationConnector.buildTypeEmbeddedAttribute(typed("object", null));

        assertEquals(structure.getSchemaTypeName(), OpenMetadataType.STRUCT_SCHEMA_TYPE.typeName);
        assertNull(structure.getDataType());

        TypeEmbeddedAttributeProperties untyped = OpenAPIMonitorIntegrationConnector.buildTypeEmbeddedAttribute(typed(null, null));

        assertEquals(untyped.getSchemaTypeName(), OpenMetadataType.PRIMITIVE_SCHEMA_TYPE.typeName);
        assertNull(untyped.getDataType());
        assertNull(untyped.getAdditionalProperties());
    }


    @Test
    public void testCataloguedParameterIsCorrected() throws Exception
    {
        SchemaAttributeClient client    = mock(SchemaAttributeClient.class);
        ElementHeader         parameter = catalogued(OpenMetadataType.PRIMITIVE_SCHEMA_TYPE.typeName, "integer");

        new OpenAPIMonitorIntegrationConnector().maintainDataTypes(client, parameter, "param", typed("integer", "int32"), new OpenAPISpecification());

        ArgumentCaptor<TypeEmbeddedAttributeProperties> properties = ArgumentCaptor.forClass(TypeEmbeddedAttributeProperties.class);

        verify(client).maintainDataType(same(parameter), properties.capture());
        assertEquals(properties.getValue().getDataType(), "int");
    }


    @Test
    public void testNestedFieldIsCorrected() throws Exception
    {
        SchemaAttributeClient client = mock(SchemaAttributeClient.class);
        ElementHeader         field  = catalogued(OpenMetadataType.PRIMITIVE_SCHEMA_TYPE.typeName, "boolean");

        SchemaAttributeProperties fieldProperties = new SchemaAttributeProperties();

        fieldProperties.setQualifiedName("param::flag");

        OpenMetadataRootElement fieldElement = new OpenMetadataRootElement();

        fieldElement.setElementHeader(field);
        fieldElement.setProperties(fieldProperties);

        when(client.getQueryOptions()).thenReturn(new QueryOptions());
        when(client.getSchemaAttributesByName(eq("param::flag"), any())).thenReturn(List.of(fieldElement));

        OpenAPISchema structure = typed("object", null);

        structure.setProperties(Map.of("flag", typed("boolean", null)));

        ElementHeader parameter = catalogued(OpenMetadataType.STRUCT_SCHEMA_TYPE.typeName, null);

        new OpenAPIMonitorIntegrationConnector().maintainDataTypes(client, parameter, "param", structure, new OpenAPISpecification());

        verify(client).maintainDataType(same(field), any());
        verify(client, never()).maintainDataType(same(parameter), any());
    }


    @Test
    public void testParameterWithAnotherKindOfTypeIsLeftAlone() throws Exception
    {
        SchemaAttributeClient client = mock(SchemaAttributeClient.class);

        new OpenAPIMonitorIntegrationConnector().maintainDataTypes(client,
                                                                   catalogued(OpenMetadataType.STRUCT_SCHEMA_TYPE.typeName, null),
                                                                   "param",
                                                                   typed("string", null),
                                                                   new OpenAPISpecification());

        verify(client, never()).maintainDataType(any(), any());
    }
}
