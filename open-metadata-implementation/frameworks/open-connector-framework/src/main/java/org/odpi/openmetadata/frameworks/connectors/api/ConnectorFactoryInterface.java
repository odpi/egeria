/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.connectors.api;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.Connector;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectionCheckedException;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;


/**
 * ConnectorFactoryInterface is used by applications and tools as a factory for Open
 * Connector Framework (OCF) connectors.  The configuration for the connectors is managed as open metadata in
 * a Connection definition.  The caller to the interface passes either the name, GUID or URL for the
 * connection to the appropriate method to retrieve a connector.  The service retrieves the connection
 * from the metadata repository and creates an appropriate connector as described the connection and
 * returns it to the caller.
 */
public interface ConnectorFactoryInterface
{
    /**
     * Returns the connector corresponding to the supplied connection name.
     *
     * @param userId           userId of the user making the request.
     * @param connectionName   this may be the qualifiedName or displayName of the connection.
     *
     * @return   connector instance.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws ConnectionCheckedException there are errors in the configuration of the connection which is preventing
     *                                      the creation of a connector.
     * @throws ConnectorCheckedException there are errors in the initialization of the connector.
     * @throws PropertyServerException a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    Connector getConnectorByName(String userId,
                                 String connectionName) throws InvalidParameterException,
                                                               ConnectionCheckedException,
                                                               ConnectorCheckedException,
                                                               PropertyServerException,
                                                               UserNotAuthorizedException;


    /**
     * Returns the connector corresponding to the supplied connection GUID.
     *
     * @param userId           userId of the user making the request.
     * @param connectionGUID   the unique id for the connection within the metadata repository.
     *
     * @return    connector instance.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws ConnectionCheckedException there are errors in the configuration of the connection which is preventing
     *                                      the creation of a connector.
     * @throws ConnectorCheckedException there are errors in the initialization of the connector.
     * @throws PropertyServerException a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    Connector getConnectorByGUID(String userId,
                                 String connectionGUID) throws InvalidParameterException,
                                                               ConnectionCheckedException,
                                                               ConnectorCheckedException,
                                                               PropertyServerException,
                                                               UserNotAuthorizedException;

    /**
     * Returns the connector corresponding to the supplied asset GUID.
     *
     * @param userId       userId of the user making the request.
     * @param assetGUID   the unique id for the asset within the metadata repository.
     *
     * @return    connector instance.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws ConnectionCheckedException there are errors in the configuration of the connection which is preventing
     *                                      the creation of a connector.
     * @throws ConnectorCheckedException there are errors in the initialization of the connector.
     * @throws PropertyServerException a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    Connector getConnectorForAsset(String userId,
                                   String assetGUID) throws InvalidParameterException,
                                                            ConnectionCheckedException,
                                                            ConnectorCheckedException,
                                                            PropertyServerException,
                                                            UserNotAuthorizedException;

    /**
     * Returns the connector corresponding to the supplied asset GUID.
     *
     * @param userId       userId of the user making the request.
     * @param assetGUID   the unique id for the asset within the metadata repository.
     * @param auditLog    logging destination
     *
     * @return    connector instance.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws ConnectionCheckedException there are errors in the configuration of the connection which is preventing
     *                                      the creation of a connector.
     * @throws ConnectorCheckedException there are errors in the initialization of the connector.
     * @throws PropertyServerException a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    Connector getConnectorForAsset(String   userId,
                                   String   assetGUID,
                                   AuditLog auditLog) throws InvalidParameterException,
                                                             ConnectionCheckedException,
                                                             ConnectorCheckedException,
                                                             PropertyServerException,
                                                             UserNotAuthorizedException;


    /**
     * Returns the connector corresponding to the supplied asset GUID.
     *
     * @param userId       userId of the user making the request.
     * @param assetGUID   the unique id for the asset within the metadata repository.
     * @param connectionName optional name of the requested connection, used if the asset has more than one
     * @param auditLog    logging destination
     *
     * @return    connector instance.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws ConnectionCheckedException there are errors in the configuration of the connection which is preventing
     *                                      the creation of a connector.
     * @throws ConnectorCheckedException there are errors in the initialization of the connector.
     * @throws PropertyServerException a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    Connector getConnectorForAsset(String   userId,
                                   String   assetGUID,
                                   String   connectionName,
                                   AuditLog auditLog) throws InvalidParameterException,
                                                             ConnectionCheckedException,
                                                             ConnectorCheckedException,
                                                             PropertyServerException,
                                                             UserNotAuthorizedException;


    /**
     * Returns the connector corresponding to the supplied asset GUID.
     *
     * @param userId       userId of the user making the request.
     * @param assetGUID   the unique id for the asset within the metadata repository.
     * @param connectionName optional name of the requested connection, used if the asset has more than one
     * @param strictConnectionName should the request fail if the named connection is not available to the user?  It has no effect if there is no name
     * @param auditLog    optional logging destination
     *
     * @return    connector instance - or null if there is no connection
     *
     * @throws InvalidParameterException one of the parameters is null or invalid, or strictConnectionName is set and
     *                                   the named connection is not available to the user.
     * @throws ConnectionCheckedException there are errors in the configuration of the connection which is preventing
     *                                      the creation of a connector.
     * @throws ConnectorCheckedException there are errors in the initialization of the connector.
     * @throws PropertyServerException a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    Connector getConnectorForAsset(String   userId,
                                   String   assetGUID,
                                   String   connectionName,
                                   boolean  strictConnectionName,
                                   AuditLog auditLog) throws InvalidParameterException,
                                                             ConnectionCheckedException,
                                                             ConnectorCheckedException,
                                                             PropertyServerException,
                                                             UserNotAuthorizedException;


    /**
     * Returns the connector corresponding to the supplied connection.
     *
     * @param userId       userId of the user making the request.
     * @param connection   the connection object that contains the properties needed to create the connection.
     *
     * @return    connector instance
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws ConnectionCheckedException there are errors in the configuration of the connection which is preventing
     *                                      the creation of a connector.
     * @throws ConnectorCheckedException there are errors in the initialization of the connector.
     * @throws PropertyServerException a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException connector disconnected
     */
    Connector  getConnectorByConnection(String     userId,
                                        Connection connection) throws InvalidParameterException,
                                                                      ConnectionCheckedException,
                                                                      ConnectorCheckedException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException;
}
