/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.viewservicesfvt;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adminservices.configuration.registration.ViewServiceDescription;
import org.odpi.openmetadata.commonservices.ffdc.rest.DeleteElementRequestBody;
import org.odpi.openmetadata.commonservices.ffdc.rest.NewRelationshipRequestBody;
import org.odpi.openmetadata.commonservices.ffdc.rest.ResultsRequestBody;
import org.odpi.openmetadata.commonservices.ffdc.rest.VoidResponse;
import org.odpi.openmetadata.frameworks.connectors.Connector;
import org.odpi.openmetadata.frameworks.connectors.client.ConnectedAssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.DataFileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.ConnectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.ConnectorTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.ResourceConnectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworkservices.ocf.metadatamanagement.client.EgeriaConnectedAssetClient;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.odpi.openmetadata.viewservicesfvt.AssetMakerFvtSupport.named;
import static org.odpi.openmetadata.viewservicesfvt.AssetMakerFvtSupport.newElement;

/**
 * NamedConnectionFVT gives an asset several connections, each with its own connectionName, and checks that the
 * connector for the asset can be requested by that name.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class NamedConnectionFVT
{
    private static final ViewServiceClient connectionMaker = new ViewServiceClient(ViewServiceDescription.CONNECTION_MAKER);

    private static final String PROVIDER_CLASS_NAME = "org.odpi.openmetadata.adapters.connectors.datastore.csvfile.CSVFileStoreProvider";

    /*
     * The last name has the characters that have a meaning in a URL.
     */
    private static final String[] CONNECTION_NAMES = {"reader", "editor", "R&D = 50% + more?"};

    /*
     * A random choice between the connections would have to return the right one every time to go unnoticed.
     */
    private static final int ATTEMPTS = 12;

    private static final Map<String, String> connectionGUIDs = new HashMap<>();

    private static String assetGUID         = null;
    private static String connectorTypeGUID = null;


    /**
     * Create the asset and its connections.
     */
    @BeforeAll
    static void createAssetWithConnections()
    {
        assetGUID = AssetMakerFvtSupport.createAsset(named(new DataFileProperties(), "DataFile", "named-connection-file"));

        ConnectorTypeProperties connectorType = named(new ConnectorTypeProperties(), "ConnectorType", "named-connection-connector-type");

        connectorType.setConnectorProviderClassName(PROVIDER_CLASS_NAME);

        connectorTypeGUID = connectionMaker.create("/connector-types", newElement(connectorType));

        for (String connectionName : CONNECTION_NAMES)
        {
            String connectionGUID = connectionMaker.create("/connections",
                                                           newElement(named(new ConnectionProperties(), "Connection", getIdentifier(connectionName))));

            connectionGUIDs.put(connectionName, connectionGUID);

            connectionMaker.call("/connections/" + connectionGUID + "/connector-types/" + connectorTypeGUID + "/attach", new NewRelationshipRequestBody());

            ResourceConnectionProperties properties = new ResourceConnectionProperties();

            properties.setLabel("label for " + connectionName);
            properties.setConnectionName(connectionName);

            NewRelationshipRequestBody requestBody = new NewRelationshipRequestBody();

            requestBody.setProperties(properties);

            connectionMaker.call("/elements/" + assetGUID + "/connections/" + connectionGUID + "/attach", requestBody);
        }
    }


    @AfterAll
    static void cleanUp()
    {
        connectionGUIDs.values().forEach(guid -> connectionMaker.postUnchecked("/connections/" + guid + "/delete", new DeleteElementRequestBody(), VoidResponse.class));

        if (connectorTypeGUID != null)
        {
            connectionMaker.postUnchecked("/connector-types/" + connectorTypeGUID + "/delete", new DeleteElementRequestBody(), VoidResponse.class);
        }

        if (assetGUID != null)
        {
            AssetMakerFvtSupport.delete(assetGUID);
        }
    }


    /**
     * The name is stored in, and returned from, the ResourceConnection relationship.
     */
    @Test
    void connectionNameIsStored()
    {
        Map<String, String> retrieved = new HashMap<>();

        for (OpenMetadataRootElement connection : ClassificationExplorerFvtFixtures.classificationExplorer.elements("/elements/" + assetGUID + "/by-relationship/" + OpenMetadataType.RESOURCE_CONNECTION_RELATIONSHIP.typeName,
                                                                                                                  new ResultsRequestBody()))
        {
            ResourceConnectionProperties properties = (ResourceConnectionProperties) connection.getRelatedBy().getRelationshipProperties();

            assertEquals("label for " + properties.getConnectionName(), properties.getLabel());

            retrieved.put(properties.getConnectionName(), connection.getElementHeader().getGUID());
        }

        assertEquals(connectionGUIDs, retrieved);
    }


    /**
     * Requesting a connection by name returns that connection every time.
     *
     * @throws Exception problem creating the connector
     */
    @Test
    void connectorIsSelectedByName() throws Exception
    {
        ConnectedAssetClient client = getConnectedAssetClient();

        for (String connectionName : CONNECTION_NAMES)
        {
            for (int i = 0; i < ATTEMPTS; i++)
            {
                assertEquals(getQualifiedName(connectionName), getConnectionUsed(client, connectionName));
            }
        }
    }


    /**
     * With no name, or a name that no connection has, one of the asset's connections is still returned.
     *
     * @throws Exception problem creating the connector
     */
    @Test
    void anyConnectionIsReturnedWithoutAMatch() throws Exception
    {
        ConnectedAssetClient client = getConnectedAssetClient();

        for (String connectionName : new String[]{null, "", "unknown"})
        {
            String connectionUsed = getConnectionUsed(client, connectionName);

            assertTrue(connectionGUIDs.keySet().stream().anyMatch(name -> getQualifiedName(name).equals(connectionUsed)),
                       "Requesting " + connectionName + " returned " + connectionUsed);
        }

        assertNotNull(client.getConnectorForAsset(OMAGPlatformExtension.USER_ID, assetGUID), "the request without a name parameter returned nothing");
    }


    /**
     * A strict request returns the named connection, and is refused if there isn't one.  Asking to be strict without
     * giving a name has no effect.
     *
     * @throws Exception problem creating the connector
     */
    @Test
    void strictRequestNeedsAMatch() throws Exception
    {
        ConnectedAssetClient client = getConnectedAssetClient();

        for (String connectionName : CONNECTION_NAMES)
        {
            assertEquals(getQualifiedName(connectionName),
                         client.getConnectorForAsset(OMAGPlatformExtension.USER_ID, assetGUID, connectionName, true, null).getConnection().getQualifiedName());
        }

        for (String connectionName : new String[]{null, ""})
        {
            assertNotNull(client.getConnectorForAsset(OMAGPlatformExtension.USER_ID, assetGUID, connectionName, true, null));
        }

        assertRefused(client, assetGUID);
    }


    /**
     * A strict request is refused if the only connection has a different name, or there are no connections.  Without
     * strict, the first returns the only connection and the second returns nothing.
     *
     * @throws Exception problem creating the connector
     */
    @Test
    void strictRequestNeedsAMatchWithoutAChoice() throws Exception
    {
        ConnectedAssetClient client          = getConnectedAssetClient();
        String               singleAssetGUID = AssetMakerFvtSupport.createAsset(named(new DataFileProperties(), "DataFile", "strict-connection-file"));

        try
        {
            assertNull(client.getConnectorForAsset(OMAGPlatformExtension.USER_ID, singleAssetGUID, "unknown", null));
            assertRefused(client, singleAssetGUID);

            String                       connectionName = CONNECTION_NAMES[0];
            ResourceConnectionProperties properties     = new ResourceConnectionProperties();
            NewRelationshipRequestBody   requestBody    = new NewRelationshipRequestBody();

            properties.setConnectionName(connectionName);
            requestBody.setProperties(properties);

            connectionMaker.call("/elements/" + singleAssetGUID + "/connections/" + connectionGUIDs.get(connectionName) + "/attach", requestBody);

            assertNotNull(client.getConnectorForAsset(OMAGPlatformExtension.USER_ID, singleAssetGUID, "unknown", null));
            assertNotNull(client.getConnectorForAsset(OMAGPlatformExtension.USER_ID, singleAssetGUID, connectionName, true, null));
            assertRefused(client, singleAssetGUID);
        }
        finally
        {
            AssetMakerFvtSupport.delete(singleAssetGUID);
        }
    }


    private static void assertRefused(ConnectedAssetClient client,
                                      String               requestedAssetGUID)
    {
        InvalidParameterException error = assertThrows(InvalidParameterException.class,
                                                       () -> client.getConnectorForAsset(OMAGPlatformExtension.USER_ID, requestedAssetGUID, "unknown", true, null));

        assertTrue(error.getMessage().contains("OMAG-GENERIC-HANDLERS-404-005"), error.getMessage());
    }


    private static ConnectedAssetClient getConnectedAssetClient() throws Exception
    {
        return new EgeriaConnectedAssetClient(OMAGPlatformExtension.METADATA_STORE_NAME,
                                              OMAGPlatformExtension.getPlatformURLRoot(),
                                              null,
                                              null,
                                              null,
                                              100,
                                              null);
    }


    private static String getConnectionUsed(ConnectedAssetClient client,
                                            String               connectionName) throws Exception
    {
        Connector connector = client.getConnectorForAsset(OMAGPlatformExtension.USER_ID, assetGUID, connectionName, null);

        assertNotNull(connector, "no connector returned for " + connectionName);

        return connector.getConnection().getQualifiedName();
    }


    private static String getIdentifier(String connectionName)
    {
        return "named-connection-" + connectionName.replaceAll("[^A-Za-z]", "");
    }


    private static String getQualifiedName(String connectionName)
    {
        return ViewServicesFvtTestSupport.qualifiedName("Connection", getIdentifier(connectionName));
    }
}
