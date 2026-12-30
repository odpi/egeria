/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.governanceservers.integrationdaemonservices.client;

import org.odpi.openmetadata.commonservices.ffdc.InvalidParameterHandler;
import org.odpi.openmetadata.commonservices.ffdc.properties.ConnectorReport;
import org.odpi.openmetadata.commonservices.ffdc.rest.ConnectorReportResponse;
import org.odpi.openmetadata.commonservices.ffdc.rest.NameRequestBody;
import org.odpi.openmetadata.commonservices.ffdc.rest.PropertiesResponse;
import org.odpi.openmetadata.commonservices.ffdc.rest.StringRequestBody;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.SecretsStoreConnector;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContract;
import org.odpi.openmetadata.frameworks.integration.bitol.odps.DataProduct;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.governanceservers.integrationdaemonservices.properties.IntegrationDaemonStatus;
import org.odpi.openmetadata.governanceservers.integrationdaemonservices.properties.IntegrationGroupSummary;
import org.odpi.openmetadata.governanceservers.integrationdaemonservices.rest.*;

import java.util.List;
import java.util.Map;
import io.openlineage.client.OpenLineage;
import io.openlineage.client.OpenLineageClientUtils;

/**
 * IntegrationDaemon is the client library for the Integration Daemon's REST API.  The integration daemon is an OMAG Server.
 * It runs one-to-many integration services that in turn manage one-to-many integration connectors.  Each integration service
 * focuses on a particular type of third party technology and is paired with an appropriate OMAS.
 * The refresh commands are used to instruct the connectors running in the integration daemon to verify the consistency
 * of the metadata in the third party technology against the values in open metadata.  All connectors are requested
 * to refresh when the integration daemon first starts.  Then refresh is called on the schedule defined in the configuration
 * and lastly as a result of calls to this API.
 */
public class IntegrationDaemon
{
    private final IntegrationDaemonServicesRESTClient restClient;               /* Initialized in the constructor */
    private final String                              serverName;               /* Initialized in the constructor */
    private final String                              serverPlatformRootURL;    /* Initialized in the constructor */
    private final String                              delegatingUserId;         /* Initialized in the constructor */

    private final InvalidParameterHandler invalidParameterHandler = new InvalidParameterHandler();

    /**
     * Create a new client with bearer token authentication embedded in the HTTP request.
     *
     * @param serverName name of the server to connect to
     * @param serverPlatformRootURL the network address of the server running the OMAS REST services
     * @param secretStoreProvider class name of the secrets store
     * @param secretStoreLocation location (networkAddress) of the secrets store
     * @param secretStoreCollection name of the collection of secrets to use to connect to the remote server
     * @param delegatingUserId external userId making request
     * @param auditLog logging destination
     *
     * @throws InvalidParameterException a problem creating the client-side components to issue any
     * REST API calls.
     */
    public IntegrationDaemon(String   serverName,
                             String   serverPlatformRootURL,
                             String   secretStoreProvider,
                             String   secretStoreLocation,
                             String   secretStoreCollection,
                             String   delegatingUserId,
                             AuditLog auditLog) throws InvalidParameterException
    {
        this.serverName = serverName;
        this.serverPlatformRootURL = serverPlatformRootURL;
        this.delegatingUserId = delegatingUserId;

        this.restClient = new IntegrationDaemonServicesRESTClient(serverName, serverPlatformRootURL, secretStoreProvider, secretStoreLocation, secretStoreCollection, auditLog);
    }


    /**
     * Create a new client with bearer token authentication embedded in the HTTP request.
     *
     * @param serverName name of the server to connect to
     * @param serverPlatformRootURL the network address of the server running the OMAS REST services
     * @param secretsStoreConnectorMap connectors to secrets stores
     * @param delegatingUserId external userId making request
     * @param auditLog destination for log messages
     * @throws InvalidParameterException a problem creating the client-side components to issue any
     * REST API calls.
     */
    public IntegrationDaemon(String                             serverName,
                             String                             serverPlatformRootURL,
                             Map<String, SecretsStoreConnector> secretsStoreConnectorMap,
                             String                             delegatingUserId,
                             AuditLog                           auditLog) throws InvalidParameterException
    {
        this.serverName = serverName;
        this.serverPlatformRootURL = serverPlatformRootURL;
        this.delegatingUserId = delegatingUserId;

        this.restClient = new IntegrationDaemonServicesRESTClient(serverName, serverPlatformRootURL, secretsStoreConnectorMap, auditLog);
    }

    /**
     * Validate the connector and return its connector type.
     *
     * @param connectorProviderClassName name of a specific connector or null for all connectors
     *
     * @return connector type and other capabilities for this connector
     *
     * @throws InvalidParameterException the connector provider class name is not a valid connector fo this service
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException there was a problem detected by the integration service
     */
    public ConnectorReport validateConnector(String connectorProviderClassName) throws InvalidParameterException,
                                                                                       UserNotAuthorizedException,
                                                                                       PropertyServerException
    {
        final String   methodName = "validateConnector";
        final String   nameParameter = "connectorProviderClassName";
        final String   urlTemplate = "/servers/{0}/open-metadata/integration-daemon/validate-connector/{1}?delegatingUserId={2}";

        invalidParameterHandler.validateName(connectorProviderClassName, nameParameter, methodName);

        ConnectorReportResponse restResult = restClient.callOCFConnectorReportGetRESTCall(methodName,
                                                                                          serverPlatformRootURL + urlTemplate,
                                                                                          serverName,
                                                                                          connectorProviderClassName,
                                                                                          delegatingUserId);

        return restResult.getConnectorReport();
    }


    /**
     * Retrieve the configuration properties of the named connector.
     *
     * @param connectorName name of a specific connector or null for all connectors
     *
     * @return property map
     *
     * @throws InvalidParameterException the connector name is not recognized
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException there was a problem detected by the integration daemon
     */
    public Map<String, Object> getConfigurationProperties(String connectorName) throws InvalidParameterException,
                                                                                       UserNotAuthorizedException,
                                                                                       PropertyServerException
    {
        final String   methodName = "getConfigurationProperties";
        final String   connectorNameParameterName = "connectorName";
        final String   urlTemplate = "/servers/{0}/open-metadata/integration-daemon/integration-connectors/{1}/configuration-properties?delegatingUserId={2}";

        invalidParameterHandler.validateName(connectorName, connectorNameParameterName, methodName);

        PropertiesResponse restResult = restClient.callPropertiesGetRESTCall(methodName,
                                                                             serverPlatformRootURL + urlTemplate,
                                                                             serverName,
                                                                             connectorName,
                                                                             delegatingUserId);

        return restResult.getProperties();
    }


    /**
     * Update the configuration properties of the connectors, or specific connector if a connector name is supplied.
     *
     * @param connectorName name of a specific connector or null for all connectors
     * @param isMergeUpdate should the properties be merged into the existing properties or replace them
     * @param configurationProperties new configuration properties
     * @throws InvalidParameterException the connector name is not recognized
     */
    public void updateConfigurationProperties(String              connectorName,
                                              boolean             isMergeUpdate,
                                              Map<String, Object> configurationProperties) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        final String   methodName = "updateConfigurationProperties";
        final String   urlTemplate = "/servers/{0}/open-metadata/integration-daemon/integration-connectors/configuration-properties?delegatingUserId={1}";

        ConnectorConfigPropertiesRequestBody requestBody = new ConnectorConfigPropertiesRequestBody();

        requestBody.setConnectorName(connectorName);
        requestBody.setMergeUpdate(isMergeUpdate);
        requestBody.setConfigurationProperties(configurationProperties);

        restClient.callVoidPostRESTCall(methodName,
                                        serverPlatformRootURL + urlTemplate,
                                        requestBody,
                                        serverName,
                                        delegatingUserId);
    }


    /**
     * Update the configuration properties of the connectors, or specific connector if a connector name is supplied.
     *
     * @param connectorName name of a specific connector or null for all connectors
     * @param networkAddress new address
     * @throws InvalidParameterException the connector name is not recognized
     */
    public void updateEndpointNetworkAddress(String              connectorName,
                                             String              networkAddress) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        final String   methodName = "updateEndpointNetworkAddress";
        final String   urlTemplate = "/servers/{0}/open-metadata/integration-daemon/integration-connectors/{1}/endpoint-network-address?delegatingUserId={2}";

        StringRequestBody requestBody = new StringRequestBody();

        requestBody.setString(networkAddress);

        restClient.callVoidPostRESTCall(methodName,
                                        serverPlatformRootURL + urlTemplate,
                                        requestBody,
                                        serverName,
                                        connectorName,
                                        delegatingUserId);
    }

    /**
     * Update the configuration properties of the connectors, or specific connector if a connector name is supplied.
     *
     * @param connectorName name of a specific connector or null for all connectors
     * @param connection new address
     * @throws InvalidParameterException the connector name is not recognized
     */
    public void updateConnectorConnection(String     connectorName,
                                          Connection connection) throws InvalidParameterException,
                                                                        UserNotAuthorizedException,
                                                                        PropertyServerException
    {
        final String   methodName = "updateConnectorConnection";
        final String   urlTemplate = "/servers/{0}/open-metadata/integration-daemon/integration-connectors/{1}/connection?delegatingUserId={2}";

        restClient.callVoidPostRESTCall(methodName,
                                        serverPlatformRootURL + urlTemplate,
                                        connection,
                                        serverName,
                                        connectorName,
                                        delegatingUserId);
    }


    /**
     * Issue a refresh() request on a specific connector
     *
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException there was a problem detected by the integration daemon
     */
    public void refreshConnector(String connectorName) throws InvalidParameterException,
                                                              UserNotAuthorizedException,
                                                              PropertyServerException
    {
        final String   methodName = "refreshConnector";
        final String   urlTemplate = "/servers/{0}/open-metadata/integration-daemon/integration-connectors/refresh?delegatingUserId={1}";

        NameRequestBody requestBody = new NameRequestBody();

        requestBody.setName(connectorName);
        restClient.callVoidPostRESTCall(methodName,
                                        serverPlatformRootURL + urlTemplate,
                                        requestBody,
                                        serverName,
                                        delegatingUserId);
    }


    /**
     * Issue a refresh() request on a connector running in the integration daemon.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException there was a problem detected by the integration daemon
     */
    public void refreshConnectors() throws InvalidParameterException,
                                           UserNotAuthorizedException,
                                           PropertyServerException
    {
        final String   methodName = "refreshConnectors";
        final String   urlTemplate = "/servers/{0}/open-metadata/integration-daemon/integration-connectors/refresh?delegatingUserId={1}";

        restClient.callVoidPostRESTCall(methodName,
                                        serverPlatformRootURL + urlTemplate,
                                        new NameRequestBody(),
                                        serverName,
                                        delegatingUserId);
    }



    /**
     * Issue a restart() request on a specific connector
     *
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException there was a problem detected by the integration daemon
     */
    public void restartConnector(String connectorName) throws InvalidParameterException,
                                                              UserNotAuthorizedException,
                                                              PropertyServerException
    {
        final String   methodName = "restartConnector";
        final String   urlTemplate = "/servers/{0}/open-metadata/integration-daemon/integration-connectors/restart?delegatingUserId={1}";

        NameRequestBody requestBody = new NameRequestBody();

        requestBody.setName(connectorName);
        restClient.callVoidPostRESTCall(methodName,
                                        serverPlatformRootURL + urlTemplate,
                                        requestBody,
                                        serverName,
                                        delegatingUserId);
    }



    /**
     * Issue a restart() request on a connector running in the integration daemon.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException there was a problem detected by the integration daemon
     */
    public void restartConnectors() throws InvalidParameterException,
                                           UserNotAuthorizedException,
                                           PropertyServerException
    {
        final String   methodName = "restartConnectors";
        final String   urlTemplate = "/servers/{0}/open-metadata/integration-daemon/integration-connectors/restart?delegatingUserId={1}";

        restClient.callVoidPostRESTCall(methodName,
                                        serverPlatformRootURL + urlTemplate,
                                        new NameRequestBody(),
                                        serverName,
                                        delegatingUserId);
    }


    /**
     * Return a summary of each of the integration services' and integration groups' status.
     *
     * @return list of statuses - one for each assigned integration service or integration group
     *
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException there was a problem detected by the integration daemon
     */
    public IntegrationDaemonStatus getIntegrationDaemonStatus() throws InvalidParameterException,
                                                                       UserNotAuthorizedException,
                                                                       PropertyServerException
    {
        final String   methodName = "getIntegrationDaemonStatus";
        final String   urlTemplate = "/servers/{0}/open-metadata/integration-daemon/status?delegatingUserId={1}";

        IntegrationDaemonStatusResponse restResult = restClient.callIntegrationDaemonStatusGetRESTCall(methodName,
                                                                                                       serverPlatformRootURL + urlTemplate,
                                                                                                       serverName,
                                                                                                       delegatingUserId);

        return restResult.getIntegrationDaemonStatus();
    }


    /**
     * Retrieve the description and status of the requested integration group.
     *
     * @param integrationGroupName qualifiedName of the integration group to target
     *
     * @return integration group summary
     * @throws InvalidParameterException no available instance for the requested server
     * @throws UserNotAuthorizedException user does not have access to the requested server
     * @throws PropertyServerException the service name is not known - indicating a logic error
     */
    public IntegrationGroupSummary getIntegrationGroupSummary(String integrationGroupName) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        final String   methodName = "getIntegrationGroupSummary";
        final String   urlTemplate = "/servers/{0}/open-metadata/integration-daemon/integration-groups/{1}/summary?delegatingUserId={2}";

        IntegrationGroupSummaryResponse restResult = restClient.callIntegrationGroupSummaryGetRESTCall(methodName,
                                                                                                       serverPlatformRootURL + urlTemplate,
                                                                                                       serverName,
                                                                                                       integrationGroupName,
                                                                                                       delegatingUserId);

        return restResult.getIntegrationGroupSummary();
    }


    /**
     * Retrieve the description and status of each integration group assigned to the Integration Daemon.
     *
     * @return list of integration group summaries
     * @throws InvalidParameterException no available instance for the requested server
     * @throws UserNotAuthorizedException user does not have access to the requested server
     * @throws PropertyServerException the service name is not known - indicating a logic error
     */
    public List<IntegrationGroupSummary> getIntegrationGroupSummaries() throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        final String   methodName = "getIntegrationGroupSummaries";
        final String   urlTemplate = "/servers/{0}/open-metadata/integration-daemon/integration-groups/summary?delegatingUserId={1}";

        IntegrationGroupSummariesResponse restResult = restClient.callIntegrationGroupSummariesGetRESTCall(methodName,
                                                                                                           serverPlatformRootURL + urlTemplate,
                                                                                                           serverName,
                                                                                                           delegatingUserId);


        return restResult.getIntegrationGroupSummaries();
    }


    /**
     * Request that the integration group refresh its configuration by calling the metadata server.
     * This request is useful if the metadata server has an outage, particularly while the
     * integration daemon is initializing.  This request just ensures that the latest configuration
     * is in use.
     *
     * @param integrationGroupName qualifiedName of the integration group to target
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the integration group.
     */
    public  void refreshConfig(String integrationGroupName) throws InvalidParameterException,
                                                                   UserNotAuthorizedException,
                                                                   PropertyServerException
    {
        final String   methodName = "refreshConfig";
        final String   integrationGroupParameterName = "integrationGroupName";
        final String   urlTemplate = "/servers/{0}/open-metadata/integration-daemon/integration-groups/{1}/refresh-config?delegatingUserId={2}";

        invalidParameterHandler.validateName(integrationGroupName, integrationGroupParameterName, methodName);

        restClient.callVoidGetRESTCall(methodName,
                                       serverPlatformRootURL + urlTemplate,
                                       serverName,
                                       integrationGroupName,
                                       delegatingUserId);
    }


    /**
     * Pass an open lineage event to the integration service.  It will pass it on to the integration connectors that have registered a
     * listener for open lineage events.
     * <br>
     * The event is converted to JSON by the OpenLineage library, rather than by the REST client, so that the
     * connectors receive it in the form defined by the OpenLineage standard.  The REST client writes dates and times
     * as numbers, whereas the standard needs them to be ISO-8601 strings.  It also includes the facets that are null.
     *
     * @param event open lineage event to publish.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws UserNotAuthorizedException the caller is not authorized to call the service
     * @throws PropertyServerException a problem processing the request
     */
    public void publishOpenLineageEvent(OpenLineage.RunEvent event) throws InvalidParameterException,
                                                                           UserNotAuthorizedException,
                                                                           PropertyServerException
    {
        final String methodName = "publishOpenLineageEvent";
        final String eventParameter = "event";

        invalidParameterHandler.validateObject(event, eventParameter, methodName);

        this.publishOpenLineageEvent(OpenLineageClientUtils.toJson(event));
    }


    /**
     * Pass an open lineage event to the integration service.  It will pass it on to the integration connectors that have registered a
     * listener for open lineage events.
     *
     * @param event open lineage event to publish.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws UserNotAuthorizedException the caller is not authorized to call the service
     * @throws PropertyServerException a problem processing the request
     */
    public void publishOpenLineageEvent(String event) throws InvalidParameterException,
                                                             UserNotAuthorizedException,
                                                             PropertyServerException
    {
        final String methodName = "publishOpenLineageEvent";
        final String eventParameter = "event";
        final String urlTemplate = "/servers/{0}/open-metadata/integration-daemon/publish-open-lineage-event?delegatingUserId={1}";

        invalidParameterHandler.validateObject(event, eventParameter, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        serverPlatformRootURL + urlTemplate,
                                        event,
                                        serverName,
                                        delegatingUserId);
    }


    /**
     * Pass an Open Data Contract Standard (ODCS) data contract to the integration daemon.  It will pass it on to the integration
     * connectors that have registered a listener for Bitol documents.
     *
     * @param document data contract in YAML or JSON format.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws UserNotAuthorizedException the caller is not authorized to call the service
     * @throws PropertyServerException a problem processing the request
     */
    public void publishDataContract(String document) throws InvalidParameterException,
                                                            UserNotAuthorizedException,
                                                            PropertyServerException
    {
        final String methodName        = "publishDataContract";
        final String documentParameter = "document";
        final String urlTemplate       = "/servers/{0}/open-metadata/integration-daemon/publish-data-contract?delegatingUserId={1}";

        invalidParameterHandler.validateObject(document, documentParameter, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        serverPlatformRootURL + urlTemplate,
                                        document,
                                        serverName,
                                        delegatingUserId);
    }


    /**
     * Pass an Open Data Contract Standard (ODCS) data contract to the integration daemon.  It will pass it on to the integration
     * connectors that have registered a listener for Bitol documents.  The bean is sent as JSON.
     *
     * @param dataContract data contract bean.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws UserNotAuthorizedException the caller is not authorized to call the service
     * @throws PropertyServerException a problem processing the request
     */
    public void publishDataContract(DataContract dataContract) throws InvalidParameterException,
                                                                      UserNotAuthorizedException,
                                                                      PropertyServerException
    {
        final String methodName        = "publishDataContract";
        final String documentParameter = "dataContract";
        final String urlTemplate       = "/servers/{0}/open-metadata/integration-daemon/publish-data-contract?delegatingUserId={1}";

        invalidParameterHandler.validateObject(dataContract, documentParameter, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        serverPlatformRootURL + urlTemplate,
                                        dataContract,
                                        serverName,
                                        delegatingUserId);
    }


    /**
     * Pass a Data Catalog Vocabulary (DCAT) document to the integration daemon.  It will pass it on to the integration
     * connectors that have registered a listener for DCAT documents.
     *
     * @param document DCAT document in JSON-LD format.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws UserNotAuthorizedException the caller is not authorized to call the service
     * @throws PropertyServerException a problem processing the request
     */
    public void publishDcatDocument(String document) throws InvalidParameterException,
                                                            UserNotAuthorizedException,
                                                            PropertyServerException
    {
        final String methodName        = "publishDcatDocument";
        final String documentParameter = "document";
        final String urlTemplate       = "/servers/{0}/open-metadata/integration-daemon/publish-dcat-document?delegatingUserId={1}";

        invalidParameterHandler.validateObject(document, documentParameter, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        serverPlatformRootURL + urlTemplate,
                                        document,
                                        serverName,
                                        delegatingUserId);
    }


    /**
     * Pass an Open Data Product Standard (ODPS) data product to the integration daemon.  It will pass it on to the integration
     * connectors that have registered a listener for Bitol documents.
     *
     * @param document data product in YAML or JSON format.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws UserNotAuthorizedException the caller is not authorized to call the service
     * @throws PropertyServerException a problem processing the request
     */
    public void publishDataProduct(String document) throws InvalidParameterException,
                                                           UserNotAuthorizedException,
                                                           PropertyServerException
    {
        final String methodName        = "publishDataProduct";
        final String documentParameter = "document";
        final String urlTemplate       = "/servers/{0}/open-metadata/integration-daemon/publish-data-product?delegatingUserId={1}";

        invalidParameterHandler.validateObject(document, documentParameter, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        serverPlatformRootURL + urlTemplate,
                                        document,
                                        serverName,
                                        delegatingUserId);
    }


    /**
     * Pass an Open Data Product Standard (ODPS) data product to the integration daemon.  It will pass it on to the integration
     * connectors that have registered a listener for Bitol documents.  The bean is sent as JSON.
     *
     * @param dataProduct data product bean.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws UserNotAuthorizedException the caller is not authorized to call the service
     * @throws PropertyServerException a problem processing the request
     */
    public void publishDataProduct(DataProduct dataProduct) throws InvalidParameterException,
                                                                   UserNotAuthorizedException,
                                                                   PropertyServerException
    {
        final String methodName        = "publishDataProduct";
        final String documentParameter = "dataProduct";
        final String urlTemplate       = "/servers/{0}/open-metadata/integration-daemon/publish-data-product?delegatingUserId={1}";

        invalidParameterHandler.validateObject(dataProduct, documentParameter, methodName);

        restClient.callVoidPostRESTCall(methodName,
                                        serverPlatformRootURL + urlTemplate,
                                        dataProduct,
                                        serverName,
                                        delegatingUserId);
    }


    /**
     * Release the client's REST connector, along with the audit logs and secrets store connectors it created.
     * The client must not be used afterwards.
     */
    public void disconnect()
    {
        restClient.disconnect();
    }
}
