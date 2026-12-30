/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.integration.context;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.Connector;
import org.odpi.openmetadata.frameworks.connectors.client.ConnectedAssetClient;
import org.odpi.openmetadata.frameworks.connectors.ffdc.*;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;

public class ConnectedAssetContext
{
    private final String               userId;
    private final ConnectedAssetClient connectedAssetClient;

    /**
     * Constructor sets up the key parameters for accessing the asset store.
     *
     * @param userId calling user
     * @param connectedAssetClient client to make the calls
     */
    public ConnectedAssetContext(String                userId,
                                 ConnectedAssetClient connectedAssetClient)
    {
        this.userId               = userId;
        this.connectedAssetClient = connectedAssetClient;
    }


    /**
     * Return the connector to the requested asset.
     *
     * @param assetGUID the unique identifier of an asset to attach the connection to
     * @param auditLog    optional logging destination
     * @return Open Connector Framework (OCF) connector
     * @throws InvalidParameterException the asset guid is not recognized or the userId is null
     * @throws ConnectionCheckedException there are errors in the configuration of the connection which is preventing
     *                                      the creation of a connector.
     * @throws ConnectorCheckedException there are errors in the initialization of the connector.
     * @throws UserNotAuthorizedException the user is not authorized to access the asset and/or connection needed to
     *                                    create the connector.
     * @throws PropertyServerException there was a problem in the store whether the asset/connection properties are kept.
     */
    public  Connector getConnectorForAsset(String   assetGUID,
                                           AuditLog auditLog) throws InvalidParameterException,
                                                                     ConnectionCheckedException,
                                                                     ConnectorCheckedException,
                                                                     UserNotAuthorizedException,
                                                                     PropertyServerException
    {
        return connectedAssetClient.getConnectorForAsset(userId, assetGUID, auditLog);
    }


    /**
     * Return the connector to the requested asset.
     *
     * @param assetGUID the unique identifier of an asset to attach the connection to
     * @param connectionName optional name of the requested connection, used if the asset has more than one
     * @param auditLog    optional logging destination
     * @return Open Connector Framework (OCF) connector
     * @throws InvalidParameterException the asset guid is not recognized or the userId is null
     * @throws ConnectionCheckedException there are errors in the configuration of the connection which is preventing
     *                                      the creation of a connector.
     * @throws ConnectorCheckedException there are errors in the initialization of the connector.
     * @throws UserNotAuthorizedException the user is not authorized to access the asset and/or connection needed to
     *                                    create the connector.
     * @throws PropertyServerException there was a problem in the store whether the asset/connection properties are kept.
     */
    public  Connector getConnectorForAsset(String   assetGUID,
                                           String   connectionName,
                                           AuditLog auditLog) throws InvalidParameterException,
                                                                     ConnectionCheckedException,
                                                                     ConnectorCheckedException,
                                                                     UserNotAuthorizedException,
                                                                     PropertyServerException
    {
        return connectedAssetClient.getConnectorForAsset(userId, assetGUID, connectionName, auditLog);
    }


    /**
     * Return the connector to the requested asset.
     *
     * @param assetGUID the unique identifier of an asset to attach the connection to
     * @param connectionName optional name of the requested connection, used if the asset has more than one
     * @param strictConnectionName should the request fail if the named connection is not available to the user?  It has no effect if there is no name
     * @param auditLog    optional logging destination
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
    public Connector getConnectorForAsset(String   assetGUID,
                                          String   connectionName,
                                          boolean  strictConnectionName,
                                          AuditLog auditLog) throws InvalidParameterException,
                                                                    ConnectionCheckedException,
                                                                    ConnectorCheckedException,
                                                                    UserNotAuthorizedException,
                                                                    PropertyServerException
    {
        return connectedAssetClient.getConnectorForAsset(userId, assetGUID, connectionName, strictConnectionName, auditLog);
    }
}
