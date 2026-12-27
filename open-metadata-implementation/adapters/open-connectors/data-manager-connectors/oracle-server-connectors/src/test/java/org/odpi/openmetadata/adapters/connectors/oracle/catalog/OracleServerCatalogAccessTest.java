/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.oracle.catalog;

import org.odpi.openmetadata.adapters.connectors.resource.jdbc.JDBCResourceConnector;
import org.odpi.openmetadata.adapters.connectors.resource.jdbc.JDBCResourceConnectorProvider;
import org.odpi.openmetadata.frameworks.connectors.ConnectorBroker;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.ConnectorType;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Endpoint;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.lang.reflect.Proxy;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.DriverPropertyInfo;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.util.Properties;
import java.util.logging.Logger;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;


/**
 * Verify that the cataloguer only considers a pluggable database to be accessible if it can connect to it.
 */
public class OracleServerCatalogAccessTest
{
    private static final String SERVER_URL = "jdbc:fake://localhost:1/server";

    private final Driver fakeDriver = new FakeDriver();


    /**
     * Stand in for the Oracle Database Server.
     *
     * @throws SQLException unexpected failure
     */
    @BeforeClass public void registerDriver() throws SQLException
    {
        DriverManager.registerDriver(fakeDriver);
    }


    /**
     * Leave the driver manager as it was found.
     *
     * @throws SQLException unexpected failure
     */
    @AfterClass public void deregisterDriver() throws SQLException
    {
        DriverManager.deregisterDriver(fakeDriver);
    }


    /**
     * A pluggable database that refuses the userId, or that cannot be reached, is not accessible.  Neither failure is
     * thrown, so the other pluggable databases are still catalogued.
     *
     * @throws Exception unexpected failure
     */
    @Test public void testAccessCheck() throws Exception
    {
        Endpoint endpoint = new Endpoint();
        endpoint.setNetworkAddress(SERVER_URL);

        ConnectorType connectorType = new ConnectorType();
        connectorType.setConnectorProviderClassName(JDBCResourceConnectorProvider.class.getName());

        Connection connection = new Connection();
        connection.setConnectorType(connectorType);
        connection.setEndpoint(endpoint);
        connection.setUserId("surveyor");

        JDBCResourceConnector serverConnector = (JDBCResourceConnector) new ConnectorBroker().getConnector(connection);

        OracleServerCatalogTargetProcessor processor = new OracleServerCatalogTargetProcessor(null, null, null, "TestCataloguer", null);

        assertTrue(processor.isAccessible(serverConnector, "open"));
        assertFalse(processor.isAccessible(serverConnector, "denied"));
        assertFalse(processor.isAccessible(serverConnector, "unknown"));

        /*
         * The connection for the server is not changed by the checks.
         */
        assertEquals(serverConnector.getConnection().getEndpoint().getNetworkAddress(), SERVER_URL);
        assertTrue(processor.isAccessible(serverConnector, "open"));
    }


    /**
     * JDBC driver that only accepts connections to the database called "open".
     */
    private static class FakeDriver implements Driver
    {
        @Override
        public java.sql.Connection connect(String url, Properties info) throws SQLException
        {
            if (url.endsWith("/open"))
            {
                return (java.sql.Connection) Proxy.newProxyInstance(FakeDriver.class.getClassLoader(),
                                                                    new Class<?>[]{java.sql.Connection.class},
                                                                    (proxy, method, args) ->
                {
                    if (method.getReturnType() == boolean.class)
                    {
                        return "isValid".equals(method.getName());
                    }

                    return (method.getReturnType() == int.class) ? 0 : null;
                });
            }

            if (url.endsWith("/denied"))
            {
                throw new SQLException("access denied", "42000", 1045);
            }

            throw new SQLException("unknown database", "08001", 12514);
        }


        @Override
        public boolean acceptsURL(String url)
        {
            return url.startsWith("jdbc:fake:");
        }


        @Override
        public DriverPropertyInfo[] getPropertyInfo(String url, Properties info)
        {
            return new DriverPropertyInfo[0];
        }


        @Override
        public int getMajorVersion()
        {
            return 1;
        }


        @Override
        public int getMinorVersion()
        {
            return 0;
        }


        @Override
        public boolean jdbcCompliant()
        {
            return false;
        }


        @Override
        public Logger getParentLogger() throws SQLFeatureNotSupportedException
        {
            throw new SQLFeatureNotSupportedException();
        }
    }
}
