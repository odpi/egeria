/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.opensurvey;

import org.odpi.openmetadata.frameworks.connectors.Connector;
import org.odpi.openmetadata.frameworks.connectors.client.ConnectedAssetClient;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.opengovernance.controls.RequestParameter;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.RequestParameterType;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertSame;

/**
 * Every survey opens its asset with the connection name that the caller requested, and advertises the request
 * parameter that supplies it.
 */
public class SurveyConnectionNameTest
{
    /**
     * A survey that does not ask for a connection by name gets the one that the caller requested.
     *
     * @throws Exception unexpected
     */
    @Test public void testDefaultConnectionName() throws Exception
    {
        ConnectedAssetClient connectedAssetClient = mock(ConnectedAssetClient.class);
        Connector            reader               = mock(Connector.class);
        Connector            admin                = mock(Connector.class);
        Connector            any                  = mock(Connector.class);

        when(connectedAssetClient.getConnectorForAsset("user", "asset", "reader", false, null)).thenReturn(reader);
        when(connectedAssetClient.getConnectorForAsset("user", "asset", "admin", false, null)).thenReturn(admin);
        when(connectedAssetClient.getConnectorForAsset("user", "asset", null, false, null)).thenReturn(any);

        SurveyAssetStore assetStore = new SurveyAssetStore("asset", "user", "reader", false, connectedAssetClient, null, null, null);

        assertSame(assetStore.getConnectorToAsset(), reader);
        assertSame(assetStore.getConnectorToAsset("admin"), admin);

        assertSame(new SurveyAssetStore("asset", "user", connectedAssetClient, null, null).getConnectorToAsset(), any);
    }


    /**
     * A survey that is told to be strict passes this on with the name that the caller requested, but not with a name that
     * the survey chose for itself.
     *
     * @throws Exception unexpected
     */
    @Test public void testStrictConnectionName() throws Exception
    {
        ConnectedAssetClient connectedAssetClient = mock(ConnectedAssetClient.class);
        Connector            reader               = mock(Connector.class);
        Connector            admin                = mock(Connector.class);

        when(connectedAssetClient.getConnectorForAsset("user", "asset", "reader", true, null)).thenReturn(reader);
        when(connectedAssetClient.getConnectorForAsset("user", "asset", "admin", false, null)).thenReturn(admin);

        SurveyAssetStore assetStore = new SurveyAssetStore("asset", "user", "reader", true, connectedAssetClient, null, null, null);

        assertSame(assetStore.getConnectorToAsset(), reader);
        assertSame(assetStore.getConnectorToAsset("admin"), admin);
    }


    /**
     * Opening the asset passes the connection to the annotation store, so that it is recorded in the survey report.
     *
     * @throws Exception unexpected
     */
    @Test public void testConnectionIsRecorded() throws Exception
    {
        ConnectedAssetClient connectedAssetClient = mock(ConnectedAssetClient.class);
        AnnotationStore      annotationStore      = mock(AnnotationStore.class);
        Connector            reader               = mock(Connector.class);
        Connection           connection           = new Connection();

        when(reader.getConnection()).thenReturn(connection);
        when(connectedAssetClient.getConnectorForAsset("user", "asset", "reader", false, null)).thenReturn(reader);

        SurveyAssetStore assetStore = new SurveyAssetStore("asset", "user", "reader", false, connectedAssetClient, null, annotationStore, null);

        assertSame(assetStore.getConnectorToAsset(), reader);
        verify(annotationStore).recordAssetConnection(connection);

        /*
         * An asset with no connection has nothing to record.
         */
        assertNull(assetStore.getConnectorToAsset("none"));
        verifyNoMoreInteractions(annotationStore);
    }


    /**
     * The connection request parameters are advertised once, whatever the subclass does with its list.
     */
    @Test public void testRequestParameterIsAdvertised()
    {
        RequestParameterType other = new RequestParameterType();

        other.setName("other");

        assertEquals(getNames(null), List.of("connectionName", "strictConnectionName"));
        assertEquals(getNames(List.of(other)), List.of("other", "connectionName", "strictConnectionName"));
        assertEquals(getNames(List.of(RequestParameter.CONNECTION_NAME.getRequestParameterType(), other)), List.of("connectionName", "other", "strictConnectionName"));
    }


    private static List<String> getNames(List<RequestParameterType> declaredRequestParameters)
    {
        List<String> names = new ArrayList<>();

        for (RequestParameterType requestParameter : new TestProvider(declaredRequestParameters).getSupportedRequestParameters())
        {
            names.add(requestParameter.getName());
        }

        return names;
    }


    /**
     * A survey provider that replaces the default request parameters.
     */
    static class TestProvider extends SurveyActionServiceProvider
    {
        /**
         * Constructor.
         *
         * @param requestParameters request parameters that the provider declares
         */
        TestProvider(List<RequestParameterType> requestParameters)
        {
            super.supportedRequestParameters = requestParameters;
        }
    }
}
