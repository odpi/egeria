/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.connectors;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.AuditLogDestination;
import org.odpi.openmetadata.frameworks.auditlog.AuditLogReportingComponent;
import org.odpi.openmetadata.frameworks.auditlog.AuditLoggingComponent;
import org.odpi.openmetadata.frameworks.auditlog.ComponentDescription;
import org.odpi.openmetadata.frameworks.auditlog.ComponentDevelopmentStatus;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

/**
 * The connector provider creates a child audit log for each connector instance.  It is released from the
 * provider's audit log when the connector disconnects, so a long-running server does not keep one for every
 * connector it has ever created.  An audit log that is passed straight to the connector is shared and stays.
 */
public class ConnectorAuditLogReleaseTest
{
    @Test
    public void testConnectorInstanceAuditLogReleasedOnDisconnect() throws Exception
    {
        AuditLog          serverAuditLog = getAuditLog();
        TestConnectorProvider provider   = new TestConnectorProvider(true);

        provider.setAuditLog(serverAuditLog);

        Connector first  = provider.getConnector(new Connection());
        Connector second = provider.getConnector(new Connection());

        assertEquals(serverAuditLog.getReport().getChildAuditLogReports().size(), 2);

        first.disconnect();

        assertEquals(serverAuditLog.getReport().getChildAuditLogReports().size(), 1);

        second.disconnect();
        second.disconnect();

        assertNull(serverAuditLog.getReport().getChildAuditLogReports());
    }


    @Test
    public void testSharedAuditLogNotReleasedOnDisconnect() throws Exception
    {
        AuditLog              serverAuditLog = getAuditLog();
        AuditLog              engineAuditLog = serverAuditLog.createNewAuditLog(2, ComponentDevelopmentStatus.STABLE, "Engine", "Engine", null);
        TestConnectorProvider provider       = new TestConnectorProvider(false);

        provider.setAuditLog(engineAuditLog);

        Connector connector = provider.getConnector(new Connection());

        connector.disconnect();

        /*
         * The connector was given the engine's own audit log, so it must stay in the server's audit log.
         */
        assertEquals(serverAuditLog.getReport().getChildAuditLogReports().size(), 1);
    }


    private static AuditLog getAuditLog()
    {
        return new AuditLog(new DiscardingDestination(), 1, ComponentDevelopmentStatus.STABLE, "Server", "Server", null);
    }


    /**
     * Destination that ignores the records it is sent.
     */
    private static class DiscardingDestination extends AuditLogDestination
    {
        DiscardingDestination()
        {
            super(null);
        }

        @Override
        public void addLogRecord(org.odpi.openmetadata.frameworks.auditlog.AuditLogRecord logRecord)
        {
        }
    }


    /**
     * Provider for the test connector.  It only creates a child audit log for the connector when it has a
     * component description.
     */
    public static class TestConnectorProvider extends ConnectorProviderBase
    {
        TestConnectorProvider(boolean withComponentDescription)
        {
            super.setConnectorClassName(TestConnector.class.getName());

            if (withComponentDescription)
            {
                super.setConnectorComponentDescription(new AuditLogReportingComponent(3,
                                                                                      ComponentDevelopmentStatus.STABLE,
                                                                                      "TestConnector",
                                                                                      "Test connector",
                                                                                      null));
            }
        }
    }


    /**
     * Connector that accepts an audit log.
     */
    public static class TestConnector extends ConnectorBase implements AuditLoggingComponent
    {
        @Override
        public void setAuditLog(AuditLog auditLog)
        {
            super.auditLog = auditLog;
        }


        @Override
        public ComponentDescription getConnectorComponentDescription()
        {
            return null;
        }
    }
}
