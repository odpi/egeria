/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.postgres.utilities;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * PostgresUtils provides simple functions to work with Postgres names and connection strings
 */
public class PostgresUtils
{
    /**
     * Convert the connection string for the database server into a connection string for the database.  Any
     * connection parameters are preserved.
     *
     * @param databaseServerURL connection string used to connect to the postgres database
     * @param databaseName name of the database
     * @return connection string
     */
    public static String getDatabaseURL(String databaseServerURL,
                                        String databaseName)
    {
        String serverURL     = databaseServerURL;
        String urlParameters = "";

        int parametersIndex = databaseServerURL.indexOf('?');

        if (parametersIndex != -1)
        {
            serverURL     = databaseServerURL.substring(0, parametersIndex);
            urlParameters = databaseServerURL.substring(parametersIndex);
        }

        /*
         * The database name follows the host names and ports.  It is located by its position, because the
         * host name may also include "postgres".
         */
        int hostIndex = serverURL.indexOf("//");

        if (hostIndex != -1)
        {
            int databaseNameIndex = serverURL.indexOf('/', hostIndex + 2);

            if (databaseNameIndex != -1)
            {
                serverURL = serverURL.substring(0, databaseNameIndex);
            }
        }

        /*
         * The JDBC driver decodes the database name.
         */
        return serverURL + "/" + URLEncoder.encode(databaseName, StandardCharsets.UTF_8) + urlParameters;
    }
}
