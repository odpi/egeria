/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.opensurvey;

import org.mockito.ArgumentCaptor;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;

/**
 * The annotation store keeps the survey report up to date with the details of how the survey was run.
 */
public class AnnotationStoreReportTest
{
    private static final String REPORT_GUID = "report-guid";

    private final PropertyHelper propertyHelper = new PropertyHelper();


    /**
     * The report names each connection used to reach the asset once, in the order that they were used, and nothing else
     * about it.
     *
     * @throws Exception unexpected
     */
    @Test public void testConnectionsAreRecorded() throws Exception
    {
        OpenMetadataClient client          = mock(OpenMetadataClient.class);
        AnnotationStore    annotationStore = getAnnotationStore(client);
        Connection         reader          = getConnection("reader");

        reader.setUserId("reader-user");
        reader.setClearPassword("reader-password");

        annotationStore.recordAssetConnection(null);
        annotationStore.recordAssetConnection(new Connection());
        annotationStore.recordAssetConnection(reader);
        annotationStore.recordAssetConnection(getConnection("reader"));
        annotationStore.recordAssetConnection(getConnection("admin"));

        List<ElementProperties> updates = getReportUpdates(client, 2);

        assertEquals(getAdditionalProperties(updates.get(0)), Map.of(AnnotationStore.CONNECTION_GUID_PROPERTY, "reader-guid",
                                                                     AnnotationStore.CONNECTION_QUALIFIED_NAME_PROPERTY, "Connection::reader"));
        assertEquals(getAdditionalProperties(updates.get(1)), Map.of(AnnotationStore.CONNECTION_GUID_PROPERTY, "reader-guid,admin-guid",
                                                                     AnnotationStore.CONNECTION_QUALIFIED_NAME_PROPERTY, "Connection::reader,Connection::admin"));
        assertFalse(updates.toString().contains("reader-user"));
        assertFalse(updates.toString().contains("reader-password"));
    }


    /**
     * Changing the purpose of the survey stores the purpose.  The description used to be stored in its place.
     *
     * @throws Exception unexpected
     */
    @Test public void testSurveyPurpose() throws Exception
    {
        OpenMetadataClient client = mock(OpenMetadataClient.class);

        getAnnotationStore(client).setSurveyPurpose("new purpose");

        assertEquals(propertyHelper.getStringProperty("test", OpenMetadataProperty.PURPOSE.name, getReportUpdates(client, 1).get(0), "testSurveyPurpose"),
                     "new purpose");
    }


    private AnnotationStore getAnnotationStore(OpenMetadataClient client) throws Exception
    {
        when(client.createMetadataElementInStore(any(), any(), any(), any(), any(), any())).thenReturn(REPORT_GUID);

        return new AnnotationStore("user", "asset-guid", client, null, null, null, "report", "report", "description", "purpose", null);
    }


    private Connection getConnection(String name)
    {
        Connection connection = new Connection();

        connection.setGUID(name + "-guid");
        connection.setQualifiedName("Connection::" + name);

        return connection;
    }


    private List<ElementProperties> getReportUpdates(OpenMetadataClient client,
                                                     int                expectedCount) throws Exception
    {
        ArgumentCaptor<ElementProperties> properties = ArgumentCaptor.forClass(ElementProperties.class);

        verify(client, times(expectedCount)).updateMetadataElementInStore(eq("user"), eq(REPORT_GUID), any(), properties.capture());

        return properties.getAllValues();
    }


    private Map<String, String> getAdditionalProperties(ElementProperties properties)
    {
        return propertyHelper.getStringMapFromProperty("test", OpenMetadataProperty.ADDITIONAL_PROPERTIES.name, properties, "getAdditionalProperties");
    }
}
