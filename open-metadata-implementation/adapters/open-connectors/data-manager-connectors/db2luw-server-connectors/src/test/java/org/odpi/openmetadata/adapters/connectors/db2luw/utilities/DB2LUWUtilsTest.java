/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.db2luw.utilities;

import org.testng.annotations.Test;

import java.sql.SQLException;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;


/**
 * Verify that a lack of access to a database is told apart from other connection failures.
 */
public class DB2LUWUtilsTest
{
    /**
     * The error code is found even though the connection pool wraps the exception.
     */
    @Test public void testAccessDenied()
    {
        for (int errorCode : new int[]{-1060})
        {
            SQLException sqlException = new SQLException("access denied", "42000", errorCode);

            assertTrue(DB2LUWUtils.isAccessDenied(sqlException));
            assertTrue(DB2LUWUtils.isAccessDenied(new RuntimeException("pool failed to start", sqlException)));
        }
    }


    /**
     * Any other failure, such as an unknown database, is not a lack of access.
     */
    @Test public void testOtherFailures()
    {
        assertFalse(DB2LUWUtils.isAccessDenied(new SQLException("unknown database", "08001", -1013)));
        assertFalse(DB2LUWUtils.isAccessDenied(new RuntimeException("unexpected")));
        assertFalse(DB2LUWUtils.isAccessDenied(null));
    }
}
