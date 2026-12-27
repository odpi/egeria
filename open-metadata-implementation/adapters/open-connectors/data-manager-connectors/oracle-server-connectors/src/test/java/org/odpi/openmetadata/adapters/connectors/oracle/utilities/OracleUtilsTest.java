/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.oracle.utilities;

import org.testng.annotations.Test;

import java.sql.SQLException;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;


/**
 * Verify that a lack of access to a database is told apart from other connection failures.
 */
public class OracleUtilsTest
{
    /**
     * The error code is found even though the connection pool wraps the exception.
     */
    @Test public void testAccessDenied()
    {
        for (int errorCode : new int[]{1017, 1045, 28000})
        {
            SQLException sqlException = new SQLException("access denied", "42000", errorCode);

            assertTrue(OracleUtils.isAccessDenied(sqlException));
            assertTrue(OracleUtils.isAccessDenied(new RuntimeException("pool failed to start", sqlException)));
        }
    }


    /**
     * Any other failure, such as an unknown database, is not a lack of access.
     */
    @Test public void testOtherFailures()
    {
        assertFalse(OracleUtils.isAccessDenied(new SQLException("unknown database", "08001", 12514)));
        assertFalse(OracleUtils.isAccessDenied(new RuntimeException("unexpected")));
        assertFalse(OracleUtils.isAccessDenied(null));
    }


    /**
     * A pluggable database that is open for reading is open, whether or not it can be updated.
     */
    @Test public void testOpenModes()
    {
        assertTrue(OracleUtils.isOpen("READ WRITE"));
        assertTrue(OracleUtils.isOpen("READ ONLY"));
        assertTrue(OracleUtils.isOpen("READ ONLY WITH APPLY"));
        assertFalse(OracleUtils.isOpen("MOUNTED"));
        assertFalse(OracleUtils.isOpen("MIGRATE"));
        assertFalse(OracleUtils.isOpen(null));
    }
}
