/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.db2luw.utilities;

import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Endpoint;

import java.sql.SQLException;
import java.util.List;


/**
 * DB2LUWUtils provides simple functions to work with Db2 for Linux, UNIX and Windows database names and
 * connection strings.
 */
public class DB2LUWUtils
{
    /*
     * SQL1060N: the userId does not have the CONNECT privilege.
     */
    private static final List<Integer> ACCESS_DENIED_ERROR_CODES = List.of(-1060);


    /**
     * Convert the connection string for one database on a Db2 for Linux, UNIX and Windows server into a
     * connection string for a different database on the same server.  Db2's JDBC URLs identify the target
     * database through the final path segment (eg "jdbc:db2://host:port/databaseName"), so the existing
     * database name on the URL is replaced with the requested database's name rather than appended as a
     * connection property.
     *
     * @param serverURL connection string used to connect to one database on the Db2 for Linux, UNIX and Windows Server
     * @param databaseName name of the target database
     * @return connection string
     */
    public static String getDatabaseURL(String serverURL,
                                        String databaseName)
    {
        int lastSlashIndex = serverURL.lastIndexOf('/');

        String baseURL = serverURL;

        if (lastSlashIndex != -1)
        {
            baseURL = serverURL.substring(0, lastSlashIndex);
        }

        return baseURL + "/" + databaseName;
    }


    /**
     * Return the details needed to connect to a specific database, based on the connection to the server.  Everything
     * except the network address, such as the userId, is the same.
     *
     * @param serverConnection connection used for the server - it is not changed
     * @param databaseName name of the database
     * @return connection for the database
     */
    public static Connection getDatabaseConnection(Connection serverConnection,
                                                   String     databaseName)
    {
        Connection databaseConnection = new Connection(serverConnection);

        /*
         * The Connection copy constructor only takes a shallow copy of the endpoint, so the endpoint is copied
         * explicitly.  Otherwise, setting its network address would also change the server's connection.
         */
        Endpoint databaseEndpoint = new Endpoint(serverConnection.getEndpoint());

        databaseEndpoint.setNetworkAddress(getDatabaseURL(databaseEndpoint.getNetworkAddress(), databaseName));
        databaseConnection.setEndpoint(databaseEndpoint);

        return databaseConnection;
    }


    /**
     * Determine whether an attempt to connect failed because the userId does not have access to the database, as
     * opposed to an unexpected failure.  The connection pool wraps the exception from the JDBC driver, so
     * the causes of the exception are checked too.
     *
     * @param error exception from the attempt to connect
     * @return true if access was denied
     */
    public static boolean isAccessDenied(Throwable error)
    {
        Throwable cause = error;

        while (cause != null)
        {
            if ((cause instanceof SQLException sqlException) && (ACCESS_DENIED_ERROR_CODES.contains(sqlException.getErrorCode())))
            {
                return true;
            }

            cause = cause.getCause();
        }

        return false;
    }
}
