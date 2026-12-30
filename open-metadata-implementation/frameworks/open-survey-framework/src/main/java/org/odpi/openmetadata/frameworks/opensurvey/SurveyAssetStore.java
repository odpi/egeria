/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.opensurvey;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.Connector;
import org.odpi.openmetadata.frameworks.connectors.client.ConnectedAssetClient;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectionCheckedException;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.handlers.AssetHandler;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.AssetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;

import java.util.List;

/**
 * SurveyAssetStore defines the interface to a connector broker backed by an open metadata repository that returns
 * information about the Asset that a survey action service is to analyze.  It is built around the Open Connector
 * Framework (OCF) services and Open Survey Framework (OSF).
 */
public class SurveyAssetStore
{
    private final String assetGUID;
    private final String userId;
    private final String defaultConnectionName;
    private final boolean strictConnectionName;
    ConnectedAssetClient connectedAssetClient;
    AssetHandler         assetHandler;
    private final AnnotationStore      annotationStore;
    private final AuditLog             auditLog;

    /**
     * Constructor sets up the key parameters for accessing the asset store.
     *
     * @param userId calling user
     * @param assetGUID unique identifier of the asset that the annotations should be attached to
     * @param connectedAssetClient client used to create the connectors
     * @param assetHandler client used to retrieve and create assets
     * @param auditLog logging destination
     */
    public SurveyAssetStore(String               assetGUID,
                            String               userId,
                            ConnectedAssetClient connectedAssetClient,
                            AssetHandler         assetHandler,
                            AuditLog             auditLog)
    {
        this(assetGUID, userId, null, false, connectedAssetClient, assetHandler, null, auditLog);
    }


    /**
     * Constructor sets up the key parameters for accessing the asset store, including the name of the connection that
     * the caller asked the survey to use.
     *
     * @param assetGUID unique identifier of the asset that the annotations should be attached to
     * @param userId calling user
     * @param defaultConnectionName name of the connection to use if the asset has more than one, and the survey action
     *                              service does not ask for one by name (may be null)
     * @param strictConnectionName should the survey fail if the connection called defaultConnectionName is not available?
     * @param connectedAssetClient client used to create the connectors
     * @param assetHandler client used to retrieve and create assets
     * @param annotationStore annotation store for the survey report that records the connection used (may be null)
     * @param auditLog logging destination
     */
    public SurveyAssetStore(String               assetGUID,
                            String               userId,
                            String               defaultConnectionName,
                            boolean              strictConnectionName,
                            ConnectedAssetClient connectedAssetClient,
                            AssetHandler         assetHandler,
                            AnnotationStore      annotationStore,
                            AuditLog             auditLog)
    {
        this.assetGUID             = assetGUID;
        this.userId                = userId;
        this.defaultConnectionName = defaultConnectionName;
        this.strictConnectionName  = strictConnectionName;
        this.connectedAssetClient  = connectedAssetClient;
        this.assetHandler          = assetHandler;
        this.annotationStore       = annotationStore;
        this.auditLog              = auditLog;
    }


    /**
     * Return the unique identifier for the asset.
     *
     * @return guid
     */
    public String getAssetGUID()
    {
        return assetGUID;
    }


    /**
     * Returns the connector corresponding to the supplied connection.
     *
     * @param connection   the connection object that contains the properties needed to create the connection.
     *
     * @return the connector instance
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws ConnectionCheckedException there are errors in the configuration of the connection which is preventing
     *                                      the creation of a connector.
     * @throws ConnectorCheckedException there are errors in the initialization of the connector.
     * @throws UserNotAuthorizedException connector disconnected
     */
    public Connector getConnectorByConnection(Connection connection) throws InvalidParameterException,
                                                                            ConnectionCheckedException,
                                                                            ConnectorCheckedException,
                                                                            UserNotAuthorizedException
    {
        return connectedAssetClient.getConnectorByConnection(userId, connection);
    }


    /**
     * Returns a comprehensive collection of properties about the requested asset.
     *
     * @return a comprehensive collection of properties about the asset.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem retrieving the asset properties from the property servers.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElement getAssetProperties() throws InvalidParameterException,
                                                               PropertyServerException,
                                                               UserNotAuthorizedException
    {
        return assetHandler.getAssetByGUID(userId, assetGUID, null);
    }


    /**
     * Returns a comprehensive collection of properties about the requested asset.
     *
     * @return a comprehensive collection of properties about the asset.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem retrieving the asset properties from the property servers.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String getQualifiedName() throws InvalidParameterException,
                                            PropertyServerException,
                                            UserNotAuthorizedException
    {
        OpenMetadataRootElement assetElement = this.getAssetProperties();

        if (assetElement.getProperties() instanceof AssetProperties assetProperties)
        {
            return assetProperties.getQualifiedName();
        }

        return null;
    }


    /**
     * Return the connector to the requested asset.  If the asset has more than one connection, the name of the
     * connection to use is taken from the connectionName request parameter or, if that is not set, from the
     * connectionName of the asset's action target.  If the strictConnectionName request parameter is true, the call fails
     * if the named connection is not available.  The connection used is recorded in the survey report.
     *
     * @return Open Connector Framework (OCF) connector
     * @throws InvalidParameterException the asset guid is not recognized or the userId is null
     * @throws ConnectionCheckedException there are errors in the configuration of the connection which is preventing
     *                                      the creation of a connector.
     * @throws ConnectorCheckedException there are errors in the initialization of the connector.
     * @throws UserNotAuthorizedException the user is not authorized to access the asset and/or connection needed to
     *                                    create the connector.
     * @throws PropertyServerException there was a problem in the store whether the asset/connection properties are kept.
     */
    public Connector  getConnectorToAsset() throws InvalidParameterException,
                                                   ConnectionCheckedException,
                                                   ConnectorCheckedException,
                                                   UserNotAuthorizedException,
                                                   PropertyServerException
    {
        return this.getConnectorToAsset(defaultConnectionName, strictConnectionName);
    }


    /**
     * Return the connector to the requested asset.  The connection used is recorded in the survey report.
     *
     * @param connectionName optional name of the requested connection, used if the asset has more than one
     * @return Open Connector Framework (OCF) connector
     * @throws InvalidParameterException the asset guid is not recognized or the userId is null
     * @throws ConnectionCheckedException there are errors in the configuration of the connection which is preventing
     *                                      the creation of a connector.
     * @throws ConnectorCheckedException there are errors in the initialization of the connector.
     * @throws UserNotAuthorizedException the user is not authorized to access the asset and/or connection needed to
     *                                    create the connector.
     * @throws PropertyServerException there was a problem in the store whether the asset/connection properties are kept.
     */
    public Connector getConnectorToAsset(String connectionName) throws InvalidParameterException,
                                                                       ConnectionCheckedException,
                                                                       ConnectorCheckedException,
                                                                       UserNotAuthorizedException,
                                                                       PropertyServerException
    {
        return this.getConnectorToAsset(connectionName, false);
    }


    /**
     * Return the connector to the requested asset.  The connection used is recorded in the survey report before the
     * connector is started, so it is there to explain a survey that fails because the connection does not work.
     *
     * @param connectionName optional name of the requested connection, used if the asset has more than one
     * @param strictConnectionName should the request fail if the named connection is not available to the user?  It has no effect if there is no name
     * @return Open Connector Framework (OCF) connector
     * @throws InvalidParameterException the asset guid is not recognized, the userId is null, or strictConnectionName is
     *                                   set and the named connection is not available
     * @throws ConnectionCheckedException there are errors in the configuration of the connection which is preventing
     *                                      the creation of a connector.
     * @throws ConnectorCheckedException there are errors in the initialization of the connector.
     * @throws UserNotAuthorizedException the user is not authorized to access the asset and/or connection needed to
     *                                    create the connector.
     * @throws PropertyServerException there was a problem in the store whether the asset/connection properties are kept.
     */
    public Connector getConnectorToAsset(String  connectionName,
                                         boolean strictConnectionName) throws InvalidParameterException,
                                                                              ConnectionCheckedException,
                                                                              ConnectorCheckedException,
                                                                              UserNotAuthorizedException,
                                                                              PropertyServerException
    {
        Connector connector = connectedAssetClient.getConnectorForAsset(userId, assetGUID, connectionName, strictConnectionName, null);

        if ((connector != null) && (annotationStore != null))
        {
            annotationStore.recordAssetConnection(connector.getConnection());
        }

        return connector;
    }


    /**
     * Add a simple asset description linked to a connection object for a CSV file.
     *
     * @param displayName display name for the file in the catalog
     * @param description description of the file in the catalog
     * @param pathName full path of the file - used to access the file through the connector
     * @param columnHeaders does the first line of the file contain the column names. If not pass the list of column headers.
     * @param delimiterCharacter what is the delimiter character - null for default of comma
     * @param quoteCharacter what is the character to group a field that contains delimiter characters
     * @param versionIdentifier version identifier to use in the metadata elements
     * @param connectorTypeGUID optional connector type to indicate that a connection should be created
     * @param newElementOptions options to control the create process
     * @return list of GUIDs from the top level to the root of the pathname
     *
     * @throws InvalidParameterException full path or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public  String  addCSVFileToCatalog(String            displayName,
                                        String            description,
                                        String            pathName,
                                        List<String>      columnHeaders,
                                        Character         delimiterCharacter,
                                        Character         quoteCharacter,
                                        String            versionIdentifier,
                                        String            connectorTypeGUID,
                                        NewElementOptions newElementOptions) throws InvalidParameterException,
                                                                                    UserNotAuthorizedException,
                                                                                    PropertyServerException
    {
        return assetHandler.addCSVFileToCatalog(userId,
                                                displayName,
                                                description,
                                                pathName,
                                                columnHeaders,
                                                delimiterCharacter,
                                                quoteCharacter,
                                                versionIdentifier,
                                                connectorTypeGUID,
                                                newElementOptions);
    }
}
