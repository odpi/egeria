/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.postgres.utilities;

import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;


/**
 * Verify that the connection string for a database is built from the server's by replacing the database name, and
 * nothing else.
 */
public class PostgresUtilsTest
{
    /**
     * Only the database name changes, even if the host name also includes "postgres".
     */
    @Test public void testDatabaseNameIsReplaced()
    {
        assertEquals(PostgresUtils.getDatabaseURL("jdbc:postgresql://localhost:5432/postgres", "sales"),
                     "jdbc:postgresql://localhost:5432/sales");
        assertEquals(PostgresUtils.getDatabaseURL("jdbc:postgresql://postgres-host:5432/postgres", "sales"),
                     "jdbc:postgresql://postgres-host:5432/sales");
        assertEquals(PostgresUtils.getDatabaseURL("jdbc:postgresql://localhost:5432/maintenance", "sales"),
                     "jdbc:postgresql://localhost:5432/sales");
    }


    /**
     * Connection parameters are kept, including those with a slash in their value.
     */
    @Test public void testConnectionParametersAreKept()
    {
        assertEquals(PostgresUtils.getDatabaseURL("jdbc:postgresql://localhost:5432/postgres?sslmode=require&sslcert=/certs/postgres.crt", "sales"),
                     "jdbc:postgresql://localhost:5432/sales?sslmode=require&sslcert=/certs/postgres.crt");
    }


    /**
     * The database name is added if the server's connection string does not have one.
     */
    @Test public void testMissingDatabaseNameIsAdded()
    {
        assertEquals(PostgresUtils.getDatabaseURL("jdbc:postgresql://postgres:5432", "sales"), "jdbc:postgresql://postgres:5432/sales");
        assertEquals(PostgresUtils.getDatabaseURL("jdbc:postgresql://postgres:5432/", "sales"), "jdbc:postgresql://postgres:5432/sales");
    }


    /**
     * Characters that have a meaning in a connection string are encoded.
     */
    @Test public void testDatabaseNameIsEncoded()
    {
        assertEquals(PostgresUtils.getDatabaseURL("jdbc:postgresql://localhost:5432/postgres", "a?b/c"),
                     "jdbc:postgresql://localhost:5432/a%3Fb%2Fc");
    }
}
