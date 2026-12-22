/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.auditlog;

import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.testng.annotations.Test;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * A child audit log is listed in its parent's report until it is released, or until nothing else uses it.
 * Releasing it stops the parent holding it, without stopping its records reaching the destination.
 */
public class AuditLogReleaseTest
{
    @Test
    public void testReleaseRemovesChildFromParent()
    {
        RecordingDestination destination = new RecordingDestination();
        AuditLog             parent      = getAuditLog(destination);
        AuditLog             first       = parent.createNewAuditLog(2, ComponentDevelopmentStatus.STABLE, "First", "First child", null);
        AuditLog             second      = parent.createNewAuditLog(3, ComponentDevelopmentStatus.STABLE, "Second", "Second child", null);

        assertEquals(getChildNames(parent), List.of("First", "Second"));

        first.release();

        assertEquals(getChildNames(parent), List.of("Second"));

        second.release();

        assertNull(parent.getReport().getChildAuditLogReports());
    }


    @Test
    public void testReleaseIsSafeToRepeat()
    {
        AuditLog parent = getAuditLog(new RecordingDestination());
        AuditLog child  = parent.createNewAuditLog(2, ComponentDevelopmentStatus.STABLE, "Child", "Child", null);
        AuditLog other  = parent.createNewAuditLog(3, ComponentDevelopmentStatus.STABLE, "Other", "Other", null);

        child.release();
        child.release();
        parent.release();                       /* a root audit log has no parent */
        parent.releaseChildAuditLog(null);
        parent.releaseChildAuditLog(child);     /* already released */

        assertEquals(getChildNames(parent), List.of("Other"));
        other.release();
    }


    @Test
    public void testReleasedChildStillLogs()
    {
        RecordingDestination destination = new RecordingDestination();
        AuditLog             parent      = getAuditLog(destination);
        AuditLog             child       = parent.createNewAuditLog(2, ComponentDevelopmentStatus.STABLE, "Child", "Child", null);

        child.release();
        child.logMessage("testAction", new AuditLogMessageDefinition("TEST-0001",
                                                                     AuditLogRecordSeverityLevel.INFO,
                                                                     "Message after release",
                                                                     "System action",
                                                                     "User action"));

        assertEquals(destination.records.size(), 1);
    }


    @Test
    public void testParentCanReleaseChild()
    {
        AuditLog parent = getAuditLog(new RecordingDestination());
        AuditLog child  = parent.createNewAuditLog(2, ComponentDevelopmentStatus.STABLE, "Child", "Child", null);

        parent.releaseChildAuditLog(child);

        assertNull(parent.getReport().getChildAuditLogReports());
    }


    @Test
    public void testParentDoesNotKeepUnusedChild() throws InterruptedException
    {
        AuditLog parent = getAuditLog(new RecordingDestination());
        AuditLog kept   = parent.createNewAuditLog(2, ComponentDevelopmentStatus.STABLE, "Kept", "Kept", null);

        WeakReference<AuditLog> dropped = new WeakReference<>(parent.createNewAuditLog(3, ComponentDevelopmentStatus.STABLE, "Dropped", "Dropped", null));

        for (int attempt = 0; (attempt < 50) && (dropped.get() != null); attempt++)
        {
            System.gc();
            Thread.sleep(20);
        }

        assertNull(dropped.get(), "parent still holds a child that nothing else uses");
        assertEquals(getChildNames(parent), List.of("Kept"));
        assertTrue(kept.getReport() != null);
    }


    private static List<String> getChildNames(AuditLog auditLog)
    {
        List<String> names = new ArrayList<>();

        for (AuditLogReport childReport : auditLog.getReport().getChildAuditLogReports())
        {
            names.add(childReport.getReportingComponent().getComponentName());
        }

        return names;
    }


    private static AuditLog getAuditLog(AuditLogDestination destination)
    {
        return new AuditLog(destination, 1, ComponentDevelopmentStatus.STABLE, "Test", "Test component", null);
    }


    /**
     * Keeps the records it is sent.
     */
    private static class RecordingDestination extends AuditLogDestination
    {
        private final List<AuditLogRecord> records = new ArrayList<>();

        RecordingDestination()
        {
            super(null);
        }

        @Override
        public void addLogRecord(AuditLogRecord logRecord)
        {
            records.add(logRecord);
        }
    }
}
