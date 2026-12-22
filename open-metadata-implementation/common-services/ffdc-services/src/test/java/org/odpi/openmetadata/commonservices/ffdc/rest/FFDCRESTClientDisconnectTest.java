/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.commonservices.ffdc.rest;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.AuditLogDestination;
import org.odpi.openmetadata.frameworks.auditlog.AuditLogRecord;
import org.odpi.openmetadata.frameworks.auditlog.ComponentDevelopmentStatus;
import org.testng.annotations.Test;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

/**
 * Check that disconnecting a REST client releases the audit log of the REST connector it created.
 */
public class FFDCRESTClientDisconnectTest
{
    @Test
    public void testDisconnectReleasesConnectorAuditLog() throws Exception
    {
        AuditLog       auditLog = new AuditLog(new DiscardingDestination(), 1, ComponentDevelopmentStatus.STABLE, "Caller", "Caller", null);
        FFDCRESTClient first    = new FFDCRESTClient("server1", "https://localhost:9443", null, auditLog);
        FFDCRESTClient second   = new FFDCRESTClient("server2", "https://localhost:9443", null, auditLog);

        assertEquals(auditLog.getReport().getChildAuditLogReports().size(), 2);

        first.disconnect();

        assertEquals(auditLog.getReport().getChildAuditLogReports().size(), 1);

        second.disconnect();
        second.disconnect();

        assertNull(auditLog.getReport().getChildAuditLogReports());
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
        public void addLogRecord(AuditLogRecord logRecord)
        {
        }
    }
}
