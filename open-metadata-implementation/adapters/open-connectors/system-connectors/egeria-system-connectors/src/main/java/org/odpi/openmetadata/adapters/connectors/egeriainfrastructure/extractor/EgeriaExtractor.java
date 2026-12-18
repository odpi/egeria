/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.egeriainfrastructure.extractor;

import io.openlineage.client.OpenLineage;
import org.odpi.openmetadata.adapters.connectors.egeriainfrastructure.properties.*;
import org.odpi.openmetadata.adminservices.classifier.ServerTypeClassifier;
import org.odpi.openmetadata.adminservices.client.ConfigurationManagementClient;
import org.odpi.openmetadata.adminservices.client.OMAGServerPlatformConfigurationClient;
import org.odpi.openmetadata.adminservices.configuration.properties.CohortConfig;
import org.odpi.openmetadata.adminservices.configuration.properties.OMAGServerConfig;
import org.odpi.openmetadata.adminservices.configuration.registration.ServerTypeClassification;
import org.odpi.openmetadata.adminservices.ffdc.exception.OMAGConfigurationErrorException;
import org.odpi.openmetadata.commonservices.ffdc.rest.RegisteredOMAGService;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.SecretsStoreConnector;
import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccountStatus;
import org.odpi.openmetadata.frameworks.connectors.properties.users.UserAccountType;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.ConnectorType;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.EmbeddedConnection;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.VirtualConnection;
import org.odpi.openmetadata.governanceservers.enginehostservices.client.EngineHostClient;
import org.odpi.openmetadata.frameworks.integration.bitol.odcs.DataContract;
import org.odpi.openmetadata.frameworks.integration.bitol.odps.DataProduct;
import org.odpi.openmetadata.governanceservers.integrationdaemonservices.client.IntegrationDaemon;
import org.odpi.openmetadata.governanceservers.integrationdaemonservices.properties.IntegrationDaemonStatus;
import org.odpi.openmetadata.governanceservers.integrationdaemonservices.properties.IntegrationGroupSummary;
import org.odpi.openmetadata.metadatasecurity.properties.OpenMetadataSecurityAccessControl;
import org.odpi.openmetadata.metadatasecurity.properties.OpenMetadataUserAccount;
import org.odpi.openmetadata.platformservices.client.PlatformServicesClient;
import org.odpi.openmetadata.repositoryservices.clients.AuditLogServicesClient;
import org.odpi.openmetadata.repositoryservices.clients.LocalRepositoryServicesClient;
import org.odpi.openmetadata.repositoryservices.clients.MetadataHighwayServicesClient;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.properties.OpenMetadataArchive;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.RepositoryErrorException;
import org.odpi.openmetadata.repositoryservices.properties.CohortConnectionStatus;
import org.odpi.openmetadata.repositoryservices.properties.CohortDescription;
import org.odpi.openmetadata.serveroperations.client.ServerOperationsClient;
import org.odpi.openmetadata.serveroperations.properties.ServerActiveStatus;
import org.odpi.openmetadata.serveroperations.properties.ServerServicesStatus;
import org.odpi.openmetadata.serveroperations.properties.ServerStatus;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * EgeriaExtractor extracts information from the Egeria runtimes.  It covers both the OMAG Server Platform and the
 * OMAG Servers.
 */
public class EgeriaExtractor
{
    private final String platformURLRoot;
    private final String defaultPlatformName;
    private final String serverOfInterest;
    private final String delegatingUserId;

    private final Map<String, SecretsStoreConnector> secretsStoreConnectorMap;
    private final AuditLog                           auditLog;

    private final PlatformServicesClient                platformServicesClient;
    private final OMAGServerPlatformConfigurationClient platformConfigurationClient;
    private final ConfigurationManagementClient         configurationManagementClient;
    private final IntegrationDaemon                     integrationDaemonClient;
    private final EngineHostClient                      engineHostClient;
    private final AuditLogServicesClient                auditLogServicesClient;
    private final MetadataHighwayServicesClient         metadataHighwayServicesClient;
    private final ServerOperationsClient                serverOperationsClient;

    /*
     * Clients for the other servers on the platform, which the platform report visits on every refresh.  They are
     * kept for as long as their server is on the platform, rather than created for each visit, since every client
     * creates its own REST connector.
     */
    private final ServerClientCache<IntegrationDaemon>             integrationDaemonClients      = new ServerClientCache<>(IntegrationDaemon::disconnect);
    private final ServerClientCache<EngineHostClient>              engineHostClients             = new ServerClientCache<>(EngineHostClient::disconnect);
    private final ServerClientCache<LocalRepositoryServicesClient> localRepositoryServicesClients = new ServerClientCache<>(LocalRepositoryServicesClient::disconnect);
    private final ServerClientCache<MetadataHighwayServicesClient> metadataHighwayServicesClients = new ServerClientCache<>(MetadataHighwayServicesClient::disconnect);


    /**
     * Creates a client for a server.
     *
     * @param <T> type of client
     */
    private interface ServerClientFactory<T>
    {
        /**
         * Create a client for the server.
         *
         * @param serverName name of the server
         * @return new client
         * @throws InvalidParameterException the client could not be created
         */
        T create(String serverName) throws InvalidParameterException;
    }


    /**
     * The clients of one type for the servers on the platform, keyed by server name.  A client is created the
     * first time its server is visited, and disconnected when its server leaves the platform or the extractor
     * is disconnected.
     *
     * @param <T> type of client
     */
    private static class ServerClientCache<T>
    {
        private final Map<String, T> clients = new ConcurrentHashMap<>();
        private final Consumer<T>    disconnector;

        /**
         * Constructor.
         *
         * @param disconnector releases a client
         */
        ServerClientCache(Consumer<T> disconnector)
        {
            this.disconnector = disconnector;
        }

        /**
         * Return the client for the server, creating it if this is the first visit.
         *
         * @param serverName name of the server
         * @param factory creates the client
         * @return client
         * @throws InvalidParameterException the client could not be created
         */
        T get(String                 serverName,
              ServerClientFactory<T> factory) throws InvalidParameterException
        {
            T client = clients.get(serverName);

            if (client == null)
            {
                T newClient = factory.create(serverName);

                client = clients.putIfAbsent(serverName, newClient);

                if (client == null)
                {
                    client = newClient;
                }
                else
                {
                    /*
                     * Another thread created one first.
                     */
                    disconnector.accept(newClient);
                }
            }

            return client;
        }

        /**
         * Disconnect the clients of servers that are no longer on the platform.
         *
         * @param serverNames servers on the platform
         */
        void retain(Collection<String> serverNames)
        {
            for (String serverName : new ArrayList<>(clients.keySet()))
            {
                if (! serverNames.contains(serverName))
                {
                    release(serverName);
                }
            }
        }

        /**
         * Disconnect all the clients.
         */
        void clear()
        {
            for (String serverName : new ArrayList<>(clients.keySet()))
            {
                release(serverName);
            }
        }

        /**
         * Disconnect the client of a server.
         *
         * @param serverName name of the server
         */
        private void release(String serverName)
        {
            T client = clients.remove(serverName);

            if (client != null)
            {
                disconnector.accept(client);
            }
        }
    }


    /**
     * Constructor
     *
     * @param platformURLRoot platform URL root
     * @param defaultPlatformName name of the platform
     * @param serverOfInterest optional server name
     * @param delegatingUserId user that is calling the connector
     * @param secretsStoreConnectorMap connectors to secrets stores
     * @param auditLog logging destination
     * @throws InvalidParameterException invalid parameter
     */
    public EgeriaExtractor(String                             platformURLRoot,
                           String                             defaultPlatformName,
                           String                             serverOfInterest,
                           String                             delegatingUserId,
                           Map<String, SecretsStoreConnector> secretsStoreConnectorMap,
                           AuditLog                           auditLog) throws InvalidParameterException
    {
        this.platformURLRoot          = platformURLRoot;
        this.defaultPlatformName      = defaultPlatformName;
        this.serverOfInterest         = serverOfInterest;
        this.delegatingUserId         = delegatingUserId;
        this.secretsStoreConnectorMap = secretsStoreConnectorMap;
        this.auditLog                 = auditLog;

        platformServicesClient        = new PlatformServicesClient(defaultPlatformName, platformURLRoot, secretsStoreConnectorMap, delegatingUserId, auditLog);
        platformConfigurationClient   = new OMAGServerPlatformConfigurationClient(platformURLRoot, secretsStoreConnectorMap, delegatingUserId, auditLog);
        configurationManagementClient = new ConfigurationManagementClient(platformURLRoot, secretsStoreConnectorMap, delegatingUserId, auditLog);
        serverOperationsClient        = new ServerOperationsClient(defaultPlatformName, platformURLRoot, secretsStoreConnectorMap, delegatingUserId, auditLog);

        if (serverOfInterest != null)
        {
            integrationDaemonClient = new IntegrationDaemon(serverOfInterest, platformURLRoot, secretsStoreConnectorMap, delegatingUserId, auditLog);
            engineHostClient = new EngineHostClient(serverOfInterest, platformURLRoot, secretsStoreConnectorMap, delegatingUserId, auditLog);
            metadataHighwayServicesClient = new MetadataHighwayServicesClient(serverOfInterest, platformURLRoot, secretsStoreConnectorMap, delegatingUserId, auditLog);
            auditLogServicesClient = new AuditLogServicesClient(serverOfInterest, platformURLRoot, secretsStoreConnectorMap, delegatingUserId, auditLog);
        }
        else
        {
            integrationDaemonClient = null;
            engineHostClient = null;
            metadataHighwayServicesClient = null;
            auditLogServicesClient = null;
        }
    }


    /**
     * Release all the clients.  The extractor must not be used afterwards.
     */
    public void disconnect()
    {
        platformServicesClient.disconnect();
        platformConfigurationClient.disconnect();
        configurationManagementClient.disconnect();
        serverOperationsClient.disconnect();

        if (serverOfInterest != null)
        {
            integrationDaemonClient.disconnect();
            engineHostClient.disconnect();
            metadataHighwayServicesClient.disconnect();
            auditLogServicesClient.disconnect();
        }

        integrationDaemonClients.clear();
        engineHostClients.clear();
        localRepositoryServicesClients.clear();
        metadataHighwayServicesClients.clear();
    }


    /**
     * Return the latest status information for the platform.
     *
     * @return platform report
     * @throws Exception a variety of exceptions from the different clients
     */
    public OMAGServerPlatformProperties getPlatformReport() throws Exception
    {
        OMAGServerPlatformProperties platformReport = new OMAGServerPlatformProperties();

        platformReport.setDefaultPlatformName(defaultPlatformName);
        platformReport.setPlatformURLRoot(platformURLRoot);
        platformReport.setPlatformOrigin(platformServicesClient.getPlatformOrigin());
        /*
         * These two endpoints are served by the platform's user-authn module, and the first of them has
         * nothing to return unless the platform is running from a packaged build.  Neither is essential to
         * describing the platform, so neither is allowed to stop the report being produced: a caller that
         * cannot get the platform's name or version is still much better off than one that gets nothing at
         * all, which is what an exception here used to mean - no platform, no servers, no users.
         */
        try
        {
            platformReport.setPlatformBuildProperties(platformServicesClient.getPlatformBuildProperties());
        }
        catch (Exception noBuildProperties)
        {
            platformReport.setPlatformBuildProperties(null);
        }

        try
        {
            platformReport.setPlatformPublicProperties(platformServicesClient.getPublicProperties());
        }
        catch (Exception noPublicProperties)
        {
            platformReport.setPlatformPublicProperties(null);
        }
        platformReport.setPlatformStartTime(platformServicesClient.getPlatformStartTime());
        platformReport.setPlatformSecurityConnection(this.getConnectorProperties("Platform Security Connector",
                                                                                 platformServicesClient.getPlatformSecurityConnection()));
        platformReport.setConfigurationStoreConnection(this.getConnectorProperties("Configuration Store Connector",
                                                                                   platformConfigurationClient.getConfigurationStoreConnection()));
        platformReport.setRegisteredOMAGServices(platformServicesClient.getAllServices());

        /*
         * Collect server details.
         */
        Map<String, OMAGServerProperties> serverDetailsMap = new HashMap<>();

        if (serverOfInterest != null)
        {
            serverDetailsMap.put(serverOfInterest, extractServerReport(serverOfInterest));
        }
        else
        {
            List<String> knownServers = platformServicesClient.getKnownServers();

            if (knownServers != null)
            {
                for (String serverName : knownServers)
                {
                    if (serverName != null)
                    {
                        serverDetailsMap.put(serverName, extractServerReport(serverName));
                    }
                }

                /*
                 * Release the clients of servers that have left the platform.
                 */
                integrationDaemonClients.retain(knownServers);
                engineHostClients.retain(knownServers);
                localRepositoryServicesClients.retain(knownServers);
                metadataHighwayServicesClients.retain(knownServers);
            }
        }

        if (! serverDetailsMap.isEmpty())
        {
            platformReport.setOMAGServers(new ArrayList<>(serverDetailsMap.values()));
        }
        return platformReport;
    }


    /**
     * Return the connector type for the requested connector provider after validating that the
     * connector provider is available on the OMAGServerPlatform's class path.  This method is for tools that are configuring
     * connectors into an Egeria server.  It does not validate that the connector will load and initialize.
     *
     * @param connectorProviderClassName name of the connector provider class
     * @return ConnectorType bean or exceptions that occur when trying to create the connector
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */

    public ConnectorType getConnectorType(String connectorProviderClassName) throws InvalidParameterException,
                                                                                    UserNotAuthorizedException,
                                                                                    PropertyServerException
    {
        return platformServicesClient.getConnectorType(connectorProviderClassName);
    }


    /**
     * Set up a new user account or update an existing one.
     * This is account is registered with the platform security connector.  The user
     * requires operator permission for the platform unless it is their own user account they are updating.
     *
     * @param userAccount details about the user to update
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */

    public void setUserAccount(OpenMetadataUserAccount userAccount) throws InvalidParameterException,
                                                                           UserNotAuthorizedException,
                                                                           PropertyServerException
    {
        platformServicesClient.setUserAccount(userAccount);
    }


    /**
     * Return details of a user account registered with the platform security connector.
     *
     * @param accountUserId identifier for the user to update
     * @throws UserNotAuthorizedException the supplied user id (from bearer token) is not authorized to issue this command.
     * @throws InvalidParameterException  invalid parameter.
     * @throws PropertyServerException    unusual state in the platform.
     */
    public OpenMetadataUserAccount getUserAccount(String accountUserId) throws UserNotAuthorizedException,
                                                                               InvalidParameterException,
                                                                               PropertyServerException
    {
        return platformServicesClient.getUserAccount(accountUserId);
    }


    /**
     * Return the list of users registered with the platform security connector.
     *
     * @param status status of the user - or null for any status
     * @param type   type of user - or null for any type  * @return list of userIds in the user directory
     * @throws UserNotAuthorizedException the supplied user id (from bearer token) is not authorized to issue this command.
     * @throws InvalidParameterException  invalid parameter.
     * @throws PropertyServerException    unusual state in the platform.
     */
    public List<String> getUserList(UserAccountStatus status,
                                    UserAccountType   type) throws UserNotAuthorizedException,
                                                                   InvalidParameterException,
                                                                   PropertyServerException
    {
        return platformServicesClient.getUserList(status, type);
    }


    /**
     * Clear the account for a user with the platform security connector.
     *
     * @param accountUserId identifier for the user to update
     * @throws UserNotAuthorizedException the supplied user is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws PropertyServerException unusual state in the platform.
     */
    public void deleteUserAccount(String accountUserId) throws UserNotAuthorizedException,
                                                               InvalidParameterException,
                                                               PropertyServerException
    {
        platformServicesClient.deleteUserAccount(accountUserId);
    }


    /**
     * Add a user as a direct member of a security list (a security role or group) in the platform security
     * connector, leaving the rest of their account unchanged.
     *
     * @param accountUserId identifier for the user to update
     * @param securityListName name of the security list
     * @throws UserNotAuthorizedException the caller is not authorized to issue this command, or the user is not known.
     * @throws InvalidParameterException invalid parameter, or the security list is not defined.
     * @throws PropertyServerException unusual state in the platform.
     */
    public void addUserToSecurityList(String accountUserId,
                                      String securityListName) throws UserNotAuthorizedException,
                                                                      InvalidParameterException,
                                                                      PropertyServerException
    {
        platformServicesClient.addUserToSecurityList(accountUserId, securityListName);
    }


    /**
     * Remove a user's membership of a security list (a security role or group) in the platform security
     * connector, leaving the rest of their account unchanged.
     *
     * @param accountUserId identifier for the user to update
     * @param securityListName name of the security list
     * @throws UserNotAuthorizedException the caller is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter, the security list is not defined, or the membership is inherited.
     * @throws PropertyServerException unusual state in the platform.
     */
    public void removeUserFromSecurityList(String accountUserId,
                                           String securityListName) throws UserNotAuthorizedException,
                                                                           InvalidParameterException,
                                                                           PropertyServerException
    {
        platformServicesClient.removeUserFromSecurityList(accountUserId, securityListName);
    }



    /**
     * Set up a new security access control or update an existing one.
     * This is control is registered with the platform security connector.  The user
     * requires operator permission for the platform.
     *
     * @param securityAccessControl details about the control to update
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */

    public void setSecurityAccessControl(OpenMetadataSecurityAccessControl securityAccessControl) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        platformServicesClient.setSecurityAccessControl(securityAccessControl);
    }


    /**
     * Return details of a security access control registered with the platform security connector.
     *
     * @param controlName identifier for the control to retrieve
     * @throws UserNotAuthorizedException the supplied user id (from bearer token) is not authorized to issue this command.
     * @throws InvalidParameterException  invalid parameter.
     * @throws PropertyServerException    unusual state in the platform.
     */
    public OpenMetadataSecurityAccessControl getSecurityAccessControl(String controlName) throws UserNotAuthorizedException,
                                                                                                 InvalidParameterException,
                                                                                                 PropertyServerException
    {
        return platformServicesClient.getSecurityAccessControl(controlName);
    }


    /**
     * Clear the requested security access control with the platform security connector.
     *
     * @param controlName identifier for the control to remove
     * @throws UserNotAuthorizedException the supplied user is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws PropertyServerException unusual state in the platform.
     */
    public void deleteSecurityAccessControl(String controlName) throws UserNotAuthorizedException,
                                                                       InvalidParameterException,
                                                                       PropertyServerException
    {
        platformServicesClient.deleteSecurityAccessControl(controlName);
    }



    /**
     * Retrieve a list of the access services registered on the platform
     *
     * @return List of access services
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<RegisteredOMAGService> getAccessServices() throws InvalidParameterException,
                                                                  UserNotAuthorizedException,
                                                                  PropertyServerException
    {
        return platformServicesClient.getAccessServices();
    }


    /**
     * Retrieve a list of the engine services registered on the platform
     *
     * @return List of engine services
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<RegisteredOMAGService> getEngineServices() throws InvalidParameterException,
                                                                  UserNotAuthorizedException,
                                                                  PropertyServerException
    {
        return platformServicesClient.getEngineServices();
    }


    /**
     * Retrieve a list of the view services registered on the platform
     *
     * @return List of view services
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<RegisteredOMAGService> getViewServices() throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        return platformServicesClient.getViewServices();
    }


    /**
     * Retrieve a list of the services known on the platform
     *
     * @return List of common services
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<RegisteredOMAGService> getAllServices() throws InvalidParameterException,
                                                               UserNotAuthorizedException,
                                                               PropertyServerException
    {
        return platformServicesClient.getAllServices();
    }


    /*
     * ========================================================================================
     * Activate and deactivate the open metadata and governance capabilities in the OMAG Server
     */

    /**
     * Activate the Open Metadata and Governance (OMAG) server using the configuration document stored for this server.
     *
     * @param serverName server to start
     * @return success message
     * @throws UserNotAuthorizedException the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws PropertyServerException unusual state in the server.
     */
    public String activateServer(String serverName) throws UserNotAuthorizedException,
                                                           InvalidParameterException,
                                                           PropertyServerException
    {
        return platformServicesClient.activateWithStoredConfig(serverName);
    }



    /**
     * Activate the Open Metadata and Governance (OMAG) server using the configuration document stored for this server.
     *
     * @return success message
     * @throws UserNotAuthorizedException the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws PropertyServerException unusual state in the server.
     */
    public String activateServer() throws UserNotAuthorizedException,
                                          InvalidParameterException,
                                          PropertyServerException
    {
        return platformServicesClient.activateWithStoredConfig(serverOfInterest);
    }


    /**
     * Temporarily deactivate any open metadata and governance services.
     *
     * @param serverName server to start
     * @throws UserNotAuthorizedException the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws PropertyServerException unusual state in the platform.
     */
    public void shutdownServer(String serverName) throws UserNotAuthorizedException,
                                                         InvalidParameterException,
                                                         PropertyServerException
    {
        platformServicesClient.shutdownServer(serverName);
    }


    /**
     * Temporarily deactivate any open metadata and governance services.
     *
     * @throws UserNotAuthorizedException the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws PropertyServerException unusual state in the platform.
     */
    public void shutdownServer() throws UserNotAuthorizedException,
                                                         InvalidParameterException,
                                                         PropertyServerException
    {
        platformServicesClient.shutdownServer(serverOfInterest);
    }


    /**
     * Temporarily shutdown all running servers.
     *
     * @throws UserNotAuthorizedException the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws PropertyServerException unusual state in the platform.
     */
    public void shutdownAllServers() throws UserNotAuthorizedException,
                                            InvalidParameterException,
                                            PropertyServerException
    {
        platformServicesClient.shutdownAllServers();
    }


    /**
     * Permanently deactivate any open metadata and governance services and unregister from
     * any cohorts.
     *
     * @param serverName server to start
     * @throws UserNotAuthorizedException the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws PropertyServerException unusual state in the platform.
     */

    public void shutdownAndUnregisterServer(String serverName) throws UserNotAuthorizedException,
                                                                      InvalidParameterException,
                                                                      PropertyServerException
    {
        platformServicesClient.shutdownAndUnregisterServer(serverName);
    }


    /**
     * Permanently deactivate any open metadata and governance services and unregister from
     * any cohorts.
     *
     * @throws UserNotAuthorizedException the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws PropertyServerException unusual state in the platform.
     */

    public void shutdownAndUnregisterServer() throws UserNotAuthorizedException,
                                                     InvalidParameterException,
                                                     PropertyServerException
    {
        platformServicesClient.shutdownAndUnregisterServer(serverOfInterest);
    }


    /**
     * Shutdown any active servers and unregister them from
     * any cohorts.
     *
     * @throws UserNotAuthorizedException the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws PropertyServerException unusual state in the platform.
     */
    public void shutdownAndUnregisterAllServers() throws UserNotAuthorizedException,
                                                         InvalidParameterException,
                                                         PropertyServerException
    {
        platformServicesClient.shutdownAndUnregisterAllServers();
    }



    /**
     * A new server needs to register the metadataCollectionId for its metadata repository with the other servers in the
     * open metadata repository.  It only needs to do this once and uses a timestamp to record that the registration
     * event has been sent.
     * If the server has already registered in the past, it sends a reregistration request.
     *
     * @param cohortName name of cohort
     *
     * @return boolean to indicate that the request has been issued.  If false it is likely that the cohort name is not known
     *
     * @throws InvalidParameterException one of the supplied parameters caused a problem
     * @throws PropertyServerException a problem communicating with the remote server.
     * @throws UserNotAuthorizedException the user is not authorized to perform the operation requested
     */
    public boolean connectToCohort(String cohortName) throws InvalidParameterException,
                                                             PropertyServerException,
                                                             UserNotAuthorizedException
    {
        assert (metadataHighwayServicesClient != null);

        try
        {
            return metadataHighwayServicesClient.connectToCohort(cohortName);
        }
        catch (RepositoryErrorException error)
        {
            throw new PropertyServerException(error);
        }
    }



    /**
     * Disconnect communications from a specific cohort.
     *
     * @param cohortName name of cohort
     * @return boolean flag to indicate success.
     * @throws InvalidParameterException one of the supplied parameters caused a problem
     * @throws PropertyServerException a problem communicating with the remote server.
     * @throws UserNotAuthorizedException the user is not authorized to perform the operation requested
     */
    public boolean disconnectFromCohort(String cohortName) throws InvalidParameterException,
                                                                  PropertyServerException,
                                                                  UserNotAuthorizedException
    {
        assert (metadataHighwayServicesClient != null);

        try
        {
            return metadataHighwayServicesClient.disconnectFromCohort(cohortName);
        }
        catch (RepositoryErrorException error)
        {
            throw new PropertyServerException(error);
        }
    }


    /**
     * Unregister from a specific cohort and disconnect from cohort communications.
     *
     * @param cohortName name of cohort
     * @return boolean flag to indicate success.
     * @throws InvalidParameterException one of the supplied parameters caused a problem
     * @throws PropertyServerException a problem communicating with the remote server.
     * @throws UserNotAuthorizedException the user is not authorized to perform the operation requested
     */
    public boolean unregisterFromCohort(String cohortName) throws InvalidParameterException,
                                                                  PropertyServerException,
                                                                  UserNotAuthorizedException
    {
        assert (metadataHighwayServicesClient != null);

        try
        {
            return metadataHighwayServicesClient.unregisterFromCohort(cohortName);
        }
        catch (RepositoryErrorException error)
        {
            throw new PropertyServerException(error);
        }
    }


    /*
     * ========================================================================================
     * Find out about a specific OMAG Server's configuration
     */

    /**
     * Return all the OMAG Server configurations that are stored on this platform.
     *
     * @return the OMAG Server configurations that are stored on this platform
     * @throws UserNotAuthorizedException the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws OMAGConfigurationErrorException unusual state in the admin server.
     */
    public Set<OMAGServerConfig> getAllServerConfigurations() throws UserNotAuthorizedException,
                                                                     OMAGConfigurationErrorException,
                                                                     InvalidParameterException
    {
        return configurationManagementClient.getAllServerConfigurations();
    }


    /**
     * Push the configuration for the server to another OMAG Server Platform.
     *
     * @param serverName                 local server name
     * @param destinationPlatformURLRoot location of the platform where the config is to be deployed to
     * @throws UserNotAuthorizedException      the supplied userId is not authorized to issue this command.
     * @throws OMAGConfigurationErrorException something went wrong with the REST call stack.
     * @throws InvalidParameterException   invalid serverName or destinationPlatform parameter.
     */
    public void deployOMAGServerConfig(String serverName,
                                       String destinationPlatformURLRoot) throws UserNotAuthorizedException,
                                                                                 OMAGConfigurationErrorException,
                                                                                 InvalidParameterException
    {
        configurationManagementClient.deployOMAGServerConfig(serverName, destinationPlatformURLRoot);
    }


    /**
     * Return the complete set of configuration properties in use by the server.
     *
     * @param serverName local server name
     * @return OMAGServerConfig properties
     * @throws UserNotAuthorizedException      the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException   invalid serverName parameter.
     * @throws OMAGConfigurationErrorException something went wrong with the REST call stack.
     */
    public OMAGServerConfig getStoredOMAGServerConfig(String serverName) throws UserNotAuthorizedException,
                                                                                InvalidParameterException,
                                                                                OMAGConfigurationErrorException
    {
        return configurationManagementClient.getStoredOMAGServerConfig(serverName);
    }


    /**
     * Return the complete set of configuration properties in use by the server.
     *
     * @param serverName local server name
     * @return OMAGServerConfig properties
     * @throws UserNotAuthorizedException      the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException   invalid serverName parameter.
     * @throws OMAGConfigurationErrorException something went wrong with the REST call stack.
     */
    public OMAGServerConfig getResolvedOMAGServerConfig(String serverName) throws UserNotAuthorizedException,
                                                                                  InvalidParameterException,
                                                                                  OMAGConfigurationErrorException
    {
        return configurationManagementClient.getResolvedOMAGServerConfig(serverName);
    }


    /**
     * Return the complete set of configuration properties in use by the server from the configuration store.
     *
     * @return OMAGServerConfig properties
     * @throws UserNotAuthorizedException      the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException   invalid serverName parameter.
     * @throws OMAGConfigurationErrorException something went wrong with the REST call stack.
     */
    public OMAGServerConfig getStoredOMAGServerConfig() throws UserNotAuthorizedException,
                                                               InvalidParameterException,
                                                               OMAGConfigurationErrorException
    {
        return configurationManagementClient.getStoredOMAGServerConfig(serverOfInterest);
    }


    /**
     * Return the complete set of configuration properties in use by the server that have the placeholders resolved.
     *
     * @return OMAGServerConfig properties
     * @throws UserNotAuthorizedException      the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException   invalid serverName parameter.
     * @throws OMAGConfigurationErrorException something went wrong with the REST call stack.
     */
    public OMAGServerConfig getResolvedOMAGServerConfig() throws UserNotAuthorizedException,
                                                                 InvalidParameterException,
                                                                 OMAGConfigurationErrorException
    {
        return configurationManagementClient.getResolvedOMAGServerConfig(serverOfInterest);
    }


    /*
     * =============================================================
     * Operational status and control
     */

    /**
     * Retrieve the server status
     *
     * @return The server status
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public ServerStatus getServerStatus() throws InvalidParameterException,
                                                 UserNotAuthorizedException,
                                                 PropertyServerException
    {
        if (serverOfInterest != null)
        {
            return serverOperationsClient.getServerStatus(serverOfInterest);
        }

        return null;
    }


    /**
     * Return the configuration used for the current active instance of the server.  Null is returned if
     * the server instance is not running.
     *
     * @return configuration properties used to initialize the server or null if not running
     * @throws UserNotAuthorizedException the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws PropertyServerException unusual state in the platform.
     */
    public OMAGServerConfig getActiveConfiguration() throws UserNotAuthorizedException,
                                                            InvalidParameterException,
                                                            PropertyServerException
    {
        if (serverOfInterest != null)
        {
            return serverOperationsClient.getActiveConfiguration(serverOfInterest);
        }

        return null;
    }



    /**
     * Return the status of a running server (use platform services to find out if the server is running).
     *
     * @return status of the server
     * @throws UserNotAuthorizedException the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws PropertyServerException unusual state in the platform.
     */
    public ServerServicesStatus getActiveServerStatus() throws UserNotAuthorizedException,
                                                               InvalidParameterException,
                                                               PropertyServerException
    {
        if (serverOfInterest != null)
        {
            return serverOperationsClient.getActiveServerStatus(serverOfInterest);
        }

        return null;
    }


    /**
     * Retrieve a list of the active services on a server
     *
     * @return List of service names
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<String> getActiveServices() throws InvalidParameterException,
                                                   UserNotAuthorizedException,
                                                   PropertyServerException
    {
        if (serverOfInterest != null)
        {
            return serverOperationsClient.getActiveServices(serverOfInterest);
        }

        return null;
    }


    /**
     * Add a new open metadata archive to running repository.
     *
     * @param fileName name of the open metadata archive file.
     * @throws UserNotAuthorizedException the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws PropertyServerException unusual state in the platform.
     */
    public void addOpenMetadataArchiveFile(String fileName) throws UserNotAuthorizedException,
                                                                   InvalidParameterException,
                                                                   PropertyServerException
    {
        if (serverOfInterest != null)
        {
            serverOperationsClient.addOpenMetadataArchiveFile(serverOfInterest, fileName);
        }
    }


    /**
     * Add a new open metadata archive to running repository.
     *
     * @param connection connection for the open metadata archive.
     * @throws UserNotAuthorizedException the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws PropertyServerException unusual state in the platform.
     */
    public void addOpenMetadataArchive(Connection connection) throws UserNotAuthorizedException,
                                                                     InvalidParameterException,
                                                                     PropertyServerException
    {
        if (serverOfInterest != null)
        {
            serverOperationsClient.addOpenMetadataArchive(serverOfInterest, connection);
        }
    }


    /**
     * Add a new open metadata archive to running repository.
     *
     * @param openMetadataArchive openMetadataArchive for the open metadata archive.
     * @throws UserNotAuthorizedException the supplied userId is not authorized to issue this command.
     * @throws InvalidParameterException invalid parameter.
     * @throws PropertyServerException unusual state in the platform.
     */
    public void addOpenMetadataArchiveContent(OpenMetadataArchive openMetadataArchive) throws UserNotAuthorizedException,
                                                                                              InvalidParameterException,
                                                                                              PropertyServerException
    {
        if (serverOfInterest != null)
        {
            serverOperationsClient.addOpenMetadataArchiveContent(serverOfInterest, openMetadataArchive);
        }
    }



    /**
     * Return the latest status information about a particular service.
     *
     * @return server report
     * @throws Exception a variety of exceptions from the different clients
     */
    public OMAGServerProperties getServerReport() throws Exception
    {
        if (serverOfInterest != null)
        {
            return extractServerReport(serverOfInterest);
        }

        return null;
    }


    /**
     * Internal function for extracting details about a server.
     *
     * @param serverName ane of the server
     * @return server report
     * @throws Exception a variety of exceptions from the different clients
     */
    private OMAGServerProperties extractServerReport(String serverName) throws Exception
    {
        OMAGServerConfig savedConfiguration = configurationManagementClient.getResolvedOMAGServerConfig(serverName);

        if (savedConfiguration != null)
        {
            OMAGServerProperties serverProperties;
            ServerTypeClassifier serverTypeClassifier = new ServerTypeClassifier(serverName, savedConfiguration);

            ServerTypeClassification serverTypeClassification = serverTypeClassifier.getServerType();

            if (serverTypeClassification == ServerTypeClassification.INTEGRATION_DAEMON)
            {
                OMAGIntegrationDaemonProperties integrationDaemon = new OMAGIntegrationDaemonProperties();

                if (this.isServerRunning(serverName))
                {
                    IntegrationDaemon integrationDaemonClient = integrationDaemonClients.get(serverName, name -> new IntegrationDaemon(name, platformURLRoot, secretsStoreConnectorMap, delegatingUserId, auditLog));

                    IntegrationDaemonStatus integrationDaemonStatus = integrationDaemonClient.getIntegrationDaemonStatus();

                    if (integrationDaemonStatus != null)
                    {
                        if (integrationDaemonStatus.getIntegrationGroupSummaries() != null)
                        {

                            List<OMAGIntegrationGroupProperties> integrationGroups = new ArrayList<>();

                            for (IntegrationGroupSummary integrationGroupSummary : integrationDaemonStatus.getIntegrationGroupSummaries())
                            {
                                if (integrationGroupSummary != null)
                                {
                                    OMAGIntegrationGroupProperties integrationGroupProperties = new OMAGIntegrationGroupProperties();

                                    integrationGroupProperties.setIntegrationGroupName(integrationGroupSummary.getIntegrationGroupName());
                                    integrationGroupProperties.setIntegrationGroupGUID(integrationGroupSummary.getIntegrationGroupGUID());
                                    integrationGroupProperties.setIntegrationGroupDescription(integrationGroupSummary.getIntegrationGroupDescription());
                                    integrationGroupProperties.setIntegrationGroupStatus(integrationGroupSummary.getIntegrationGroupStatus());

                                    integrationGroups.add(integrationGroupProperties);
                                }
                            }

                            integrationDaemon.setIntegrationGroups(integrationGroups);
                        }

                        integrationDaemon.setIntegrationConnectorReports(integrationDaemonStatus.getIntegrationConnectorReports());
                    }
                }

                serverProperties = integrationDaemon;
            }
            else if (serverTypeClassification == ServerTypeClassification.ENGINE_HOST)
            {
                OMAGEngineHostProperties engineHost = new OMAGEngineHostProperties();

                if (this.isServerRunning(serverName))
                {
                    EngineHostClient engineHostClient = engineHostClients.get(serverName, name -> new EngineHostClient(name, platformURLRoot, secretsStoreConnectorMap, delegatingUserId, auditLog));

                    engineHost.setGovernanceEngineSummaries(engineHostClient.getGovernanceEngineSummaries());
                }

                serverProperties = engineHost;
            }
            else if (serverTypeClassification == ServerTypeClassification.METADATA_ACCESS_STORE)
            {
                OMAGMetadataStoreProperties metadataStoreProperties = new OMAGMetadataStoreProperties();

                if ((savedConfiguration.getRepositoryServicesConfig() != null) &&
                    (savedConfiguration.getRepositoryServicesConfig().getLocalRepositoryConfig() != null))
                {
                    metadataStoreProperties.setLocalRepositoryConnector(this.getConnectorProperties("Local Repository Connector",
                                                                                                    savedConfiguration.getRepositoryServicesConfig().getLocalRepositoryConfig().getLocalRepositoryLocalConnection()));
                    metadataStoreProperties.setRemoteRepositoryConnector(this.getConnectorProperties("Remote Repository Connection used by other Cohort Members",
                                                                                                     savedConfiguration.getRepositoryServicesConfig().getLocalRepositoryConfig().getLocalRepositoryRemoteConnection()));

                    metadataStoreProperties.setLocalMetadataCollectionId(savedConfiguration.getRepositoryServicesConfig().getLocalRepositoryConfig().getMetadataCollectionId());
                    metadataStoreProperties.setLocalMetadataCollectionName(savedConfiguration.getRepositoryServicesConfig().getLocalRepositoryConfig().getMetadataCollectionName());

                    /*
                     * The local metadata collection id may be set up by the repository connector
                     * if it is null in the configuration document.
                     */
                    if (metadataStoreProperties.getLocalMetadataCollectionId() == null)
                    {
                        if (isServerRunning(serverName))
                        {
                            LocalRepositoryServicesClient localRepositoryServicesClient = localRepositoryServicesClients.get(serverName, name -> new LocalRepositoryServicesClient(name, platformURLRoot + "/servers/" + name, secretsStoreConnectorMap));

                            metadataStoreProperties.setLocalMetadataCollectionId(localRepositoryServicesClient.getMetadataCollectionId(delegatingUserId));
                        }
                    }
                }

                serverProperties = metadataStoreProperties;
            }
            else
            {
                serverProperties = new OMAGServerProperties();
            }

            this.fillInStandardServerProperties(serverName,
                                                serverTypeClassification,
                                                savedConfiguration,
                                                serverProperties);

            return serverProperties;
        }

        return null;
    }


    /**
     * Internal function to fill out the common details of a server.
     *
     * @param serverName name of the server
     * @param serverTypeClassification the server's classification
     * @param configuration the server's configuration
     * @param currentDetails the current values extracted for the server
     * @throws Exception a variety of exceptions from the different clients
     */
    private void fillInStandardServerProperties(String                   serverName,
                                                ServerTypeClassification serverTypeClassification,
                                                OMAGServerConfig         configuration,
                                                OMAGServerProperties     currentDetails) throws Exception
    {
        currentDetails.setServerName(serverName);
        currentDetails.setServerType(serverTypeClassification.getServerTypeName());

        if (configuration != null)
        {
            currentDetails.setMaxPageSize(configuration.getMaxPageSize());
            currentDetails.setDescription(configuration.getLocalServerDescription());
            currentDetails.setOrganizationName(configuration.getOrganizationName());
            currentDetails.setSecurityConnection(configuration.getServerSecurityConnection());
            currentDetails.setServerId(configuration.getLocalServerId());

            if (configuration.getRepositoryServicesConfig() != null)
            {
                currentDetails.setCohorts(this.getCohortConfigDetails(serverName, configuration.getRepositoryServicesConfig().getCohortConfigList()));
            }
        }

        ServerStatus platformServerStatus = platformServicesClient.getServerStatus(serverName);

        if (platformServerStatus != null)
        {
            currentDetails.setLastStartTime(platformServerStatus.getServerStartTime());
            currentDetails.setLastShutdownTime(platformServerStatus.getServerEndTime());
            currentDetails.setServerHistory(platformServerStatus.getServerHistory());
        }

        try
        {
            ServerServicesStatus activeServerStatus = platformServicesClient.getActiveServerStatus(serverName);

            if (activeServerStatus != null)
            {
                currentDetails.setServerActiveStatus(activeServerStatus.getServerActiveStatus());
                currentDetails.setServerType(activeServerStatus.getServerType());
                currentDetails.setServices(activeServerStatus.getServices());
            }
        }
        catch (Exception serverNotRunningException)
        {
            // nothing to do - simply that the server is not running
        }
    }


    /**
     * Determine if the server is running.  This is needed before certain calls will work.  It is particularly
     * tricky around platform start up because this connector can be refreshed before its integration daemon
     * server is properly running. This does not matter for connectors that are monitoring other types of systems.
     * But for this connector we need to be cautious.
     *
     * @param serverName omag server name
     * @return boolean
     */
    private boolean isServerRunning(String serverName)
    {
        try
        {
            ServerServicesStatus activeServerStatus = platformServicesClient.getActiveServerStatus(serverName);

            if ((activeServerStatus != null) && (activeServerStatus.getServerActiveStatus() == ServerActiveStatus.RUNNING))
            {
                return true;
            }
        }
        catch (Exception serverNotRunningException)
        {
            // nothing to do - simply that the server is not running
        }

        return false;
    }


    /**
     * Return the cohort details for the named cohort.
     *
     * @param cohortConfigs details of the cohort from the configuration
     *
     * @return corresponding details
     */
    private List<OMAGCohortProperties> getCohortConfigDetails(String             serverName,
                                                              List<CohortConfig> cohortConfigs) throws InvalidParameterException,
                                                                                                       UserNotAuthorizedException
    {
        if (cohortConfigs != null)
        {
            try
            {
                MetadataHighwayServicesClient metadataHighwayServicesClient = metadataHighwayServicesClients.get(serverName, name -> new MetadataHighwayServicesClient(name, platformURLRoot, secretsStoreConnectorMap, delegatingUserId, auditLog));

                List<CohortDescription> cohortDescriptions = metadataHighwayServicesClient.getCohortDescriptions();

                Map<String, CohortConnectionStatus> cohortConnectionStatusMap = new HashMap<>();

                if (cohortDescriptions != null)
                {
                    for (CohortDescription cohortDescription : cohortDescriptions)
                    {
                        if (cohortDescription != null)
                        {
                            cohortConnectionStatusMap.put(cohortDescription.getCohortName(),
                                                          cohortDescription.getConnectionStatus());
                        }
                    }
                }

                List<OMAGCohortProperties> cohortPropertiesList = new ArrayList<>();

                for (CohortConfig cohortConfig : cohortConfigs)
                {
                    if (cohortConfig != null)
                    {
                        OMAGCohortProperties cohortDetails = new OMAGCohortProperties();

                        cohortDetails.setCohortName(cohortConfig.getCohortName());

                        List<OMAGConnectorProperties> cohortConnectors = new ArrayList<>();

                        if (cohortConfig.getCohortRegistryConnection() != null)
                        {
                            cohortConnectors.add(getConnectorProperties(cohortDetails.getCohortName() + " Cohort Registry Connector",
                                                                        cohortConfig.getCohortRegistryConnection()));
                        }

                        if (cohortConfig.getCohortOMRSRegistrationTopicConnection() != null)
                        {
                            cohortConnectors.add(getConnectorProperties(cohortDetails.getCohortName() + " Cohort Registration Topic",
                                                                        cohortConfig.getCohortOMRSRegistrationTopicConnection()));
                        }

                        if (cohortConfig.getCohortOMRSTypesTopicConnection() != null)
                        {
                            cohortConnectors.add(getConnectorProperties(cohortDetails.getCohortName() + " Cohort Types Topic",
                                                                        cohortConfig.getCohortOMRSTypesTopicConnection()));
                        }

                        if (cohortConfig.getCohortOMRSInstancesTopicConnection() != null)
                        {
                            cohortConnectors.add(getConnectorProperties(cohortDetails.getCohortName() + " Cohort Instances Topic",
                                                                        cohortConfig.getCohortOMRSInstancesTopicConnection()));
                        }

                        cohortDetails.setConnectors(cohortConnectors);
                        cohortDetails.setConnectionStatus(cohortConnectionStatusMap.get(cohortConfig.getCohortName()));
                        cohortDetails.setLocalRegistration(metadataHighwayServicesClient.getLocalRegistration(cohortConfig.getCohortName()));
                        cohortDetails.setRemoteRegistrations(metadataHighwayServicesClient.getRemoteRegistrations(cohortConfig.getCohortName()));

                        cohortPropertiesList.add(cohortDetails);
                    }
                }

                return cohortPropertiesList;
            }
            catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.RepositoryErrorException serverNotRunningException)
            {
                // nothing to do - simply that the server is not running
            }
        }

        return null;
    }


    /**
     * Extract interesting details about a connector from its connector object.
     *
     * @param connectorName name of the connector (from its context)
     * @param connection connector used to initialize the connector
     * @return connector properties for the report
     */
    private OMAGConnectorProperties getConnectorProperties(String     connectorName,
                                                           Connection connection)
    {
        OMAGConnectorProperties connectorProperties = new OMAGConnectorProperties();

        connectorProperties.setConnectorName(connectorName);
        if (connection != null)
        {
            connectorProperties.setConnectorType(connection.getConnectorType());
            connectorProperties.setConfigurationProperties(connection.getConfigurationProperties());

            if (connectorName == null)
            {
                if (connection.getDisplayName() != null)
                {
                    connectorProperties.setConnectorName(connection.getDisplayName());
                }
                else
                {
                    connectorProperties.setConnectorName(connection.getQualifiedName());
                }
            }

            connectorProperties.setConnectorUserId(connection.getUserId());

            if (connection.getEndpoint() != null)
            {
                connectorProperties.setNetworkAddress(connection.getEndpoint().getNetworkAddress());
            }

            if (connection instanceof VirtualConnection virtualConnection)
            {
                if (virtualConnection.getEmbeddedConnections() != null)
                {
                    List<OMAGConnectorProperties> nestedConnectors = new ArrayList<>();

                    for (EmbeddedConnection embeddedConnection : virtualConnection.getEmbeddedConnections())
                    {
                        if (embeddedConnection != null)
                        {
                            if (embeddedConnection.getEmbeddedConnection() != null)
                            {
                                nestedConnectors.add(this.getConnectorProperties(embeddedConnection.getDisplayName(),
                                                                                 embeddedConnection.getEmbeddedConnection()));
                            }
                        }
                    }

                    connectorProperties.setNestedConnectors(nestedConnectors);
                }
            }
        }

        return connectorProperties;
    }



    /*
     * ========================================================================================
     * Integration Daemon specific services
     */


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
        assert integrationDaemonClient != null;
        return integrationDaemonClient.getConfigurationProperties(connectorName);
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
        assert integrationDaemonClient != null;
        integrationDaemonClient.updateConfigurationProperties(connectorName, isMergeUpdate, configurationProperties);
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
        assert integrationDaemonClient != null;
        integrationDaemonClient.updateEndpointNetworkAddress(connectorName, networkAddress);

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
        assert integrationDaemonClient != null;
        integrationDaemonClient.updateConnectorConnection(connectorName, connection);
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
        assert integrationDaemonClient != null;
        integrationDaemonClient.refreshConnector(connectorName);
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
        assert integrationDaemonClient != null;
        integrationDaemonClient.refreshConnectors();
    }



    /**
     * Issue a restart() request on a specific connector
     *
     * @param connectorName connector
     *
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException there was a problem detected by the integration daemon
     */
    public void restartConnector(String connectorName) throws InvalidParameterException,
                                                              UserNotAuthorizedException,
                                                              PropertyServerException
    {
        assert integrationDaemonClient != null;
        integrationDaemonClient.restartConnector(connectorName);
    }



    /**
     * Issue a restart() request on a connector running in the integration daemon.
     **
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException there was a problem detected by the integration daemon
     */
    public void restartConnectors() throws InvalidParameterException,
                                           UserNotAuthorizedException,
                                           PropertyServerException
    {
        assert integrationDaemonClient != null;
        integrationDaemonClient.restartConnectors();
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
    public  void refreshIntegrationGroupConfig(String integrationGroupName) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        assert integrationDaemonClient != null;
        integrationDaemonClient.refreshConfig(integrationGroupName);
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
        assert integrationDaemonClient != null;

        integrationDaemonClient.publishOpenLineageEvent(event);
    }

    /**
     * Pass an open lineage event to the integration service.
     * It will pass it on to the integration connectors that have registered a
     * listener for open lineage events.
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
        assert integrationDaemonClient != null;

        integrationDaemonClient.publishOpenLineageEvent(event);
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
        assert integrationDaemonClient != null;

        integrationDaemonClient.publishDataContract(document);
    }


    /**
     * Pass an Open Data Contract Standard (ODCS) data contract to the integration daemon.  It will pass it on to the integration
     * connectors that have registered a listener for Bitol documents.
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
        assert integrationDaemonClient != null;

        integrationDaemonClient.publishDataContract(dataContract);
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
        assert integrationDaemonClient != null;

        integrationDaemonClient.publishDcatDocument(document);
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
        assert integrationDaemonClient != null;

        integrationDaemonClient.publishDataProduct(document);
    }


    /**
     * Pass an Open Data Product Standard (ODPS) data product to the integration daemon.  It will pass it on to the integration
     * connectors that have registered a listener for Bitol documents.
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
        assert integrationDaemonClient != null;

        integrationDaemonClient.publishDataProduct(dataProduct);
    }


    /*
     * ========================================================================================
     * Engine Host specific services
     */


    /**
     * Request that the governance engine refresh its configuration by calling the metadata server.
     * This request is useful if the metadata server has an outage, particularly while the
     * governance server is initializing.  This request just ensures that the latest configuration
     * is in use.
     *
     * @param governanceEngineName qualifiedName of the governance engine to target
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the governance engine.
     */
    public  void refreshEngineConfig(String governanceEngineName) throws InvalidParameterException,
                                                                         UserNotAuthorizedException,
                                                                         PropertyServerException
    {
        assert engineHostClient != null;
        engineHostClient.refreshConfig(governanceEngineName);
    }


    /**
     * Request that all governance engines refresh their configuration by calling the metadata server.
     * This request is useful if the metadata server has an outage, particularly while the
     * governance server is initializing.  This request just ensures that the latest configuration
     * is in use.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the governance engine.
     */
    public  void refreshEngineConfig() throws InvalidParameterException,
                                              UserNotAuthorizedException,
                                              PropertyServerException
    {
        assert engineHostClient != null;
        engineHostClient.refreshConfig();
    }
}
