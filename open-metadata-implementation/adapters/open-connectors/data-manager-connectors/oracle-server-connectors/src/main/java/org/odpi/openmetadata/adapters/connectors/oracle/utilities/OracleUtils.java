/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.oracle.utilities;

import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Endpoint;

import java.sql.SQLException;
import java.util.List;


/**
 * OracleUtils provides simple functions to work with Oracle Database names and connection strings.
 */
public class OracleUtils
{
    /*
     * ORA-01017: the userId is not known in the pluggable database; ORA-01045: the userId does not have the
     * CREATE SESSION privilege; ORA-28000: the account is locked.
     */
    private static final List<Integer> ACCESS_DENIED_ERROR_CODES = List.of(1017, 1045, 28000);


    /**
     * Convert the connection string for the CDB root into a connection string for one of its pluggable databases
     * (PDBs).  Oracle JDBC URLs use the EZCONNECT syntax, identifying the target service through the final path
     * segment (eg "jdbc:oracle:thin:@//host:port/serviceName"), so the existing service name on the CDB root URL
     * is replaced with the PDB's service name rather than appended as a connection property.
     *
     * @param cdbRootURL connection string used to connect to the Oracle Database Server's CDB root
     * @param pdbServiceName service name of the pluggable database
     * @return connection string
     */
    public static String getDatabaseURL(String cdbRootURL,
                                        String pdbServiceName)
    {
        int lastSlashIndex = cdbRootURL.lastIndexOf('/');

        String baseURL = cdbRootURL;

        if (lastSlashIndex != -1)
        {
            baseURL = cdbRootURL.substring(0, lastSlashIndex);
        }

        return baseURL + "/" + pdbServiceName;
    }


    /**
     * Return the details needed to connect to a specific pluggable database, based on the connection to the server.  Everything
     * except the network address, such as the userId, is the same.
     *
     * @param serverConnection connection used for the server - it is not changed
     * @param databaseName name of the pluggable database
     * @return connection for the pluggable database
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
     * Determine whether a pluggable database is open.  Its metadata can be read whether it is open READ WRITE or
     * READ ONLY (which includes READ ONLY WITH APPLY, used by standby databases).
     *
     * @param openMode value of open_mode from v$pdbs (may be null)
     * @return true if it is accepting connections
     */
    public static boolean isOpen(String openMode)
    {
        return (openMode != null) && (openMode.startsWith("READ"));
    }


    /**
     * Determine whether an attempt to connect failed because the userId does not have access to the pluggable database, as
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
