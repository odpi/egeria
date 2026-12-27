/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.jdbc;

import org.odpi.openmetadata.adapters.connectors.integration.jdbc.controls.JDBCConfigurationProperty;
import org.odpi.openmetadata.adapters.connectors.integration.jdbc.transfer.customization.TransferCustomizations;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * TransferCustomizationsTest verifies that tables and views are each selected by their own lists of names.
 */
public class TransferCustomizationsTest
{
    /**
     * The table lists say nothing about views.
     */
    @Test
    public void tableListsDoNotAffectViews()
    {
        TransferCustomizations included = customizations(JDBCConfigurationProperty.INCLUDE_TABLE_NAMES, "orders");

        assertTrue(included.shouldTransferTable("orders"));
        assertFalse(included.shouldTransferTable("customers"));
        assertTrue(included.shouldTransferView("open_orders"));

        TransferCustomizations excluded = customizations(JDBCConfigurationProperty.EXCLUDE_TABLE_NAMES, "open_orders");

        assertTrue(excluded.shouldTransferView("open_orders"));
    }


    /**
     * The view lists say nothing about tables.
     */
    @Test
    public void viewListsDoNotAffectTables()
    {
        TransferCustomizations included = customizations(JDBCConfigurationProperty.INCLUDE_VIEW_NAMES, "open_orders");

        assertTrue(included.shouldTransferView("open_orders"));
        assertFalse(included.shouldTransferView("closed_orders"));
        assertTrue(included.shouldTransferTable("orders"));

        TransferCustomizations excluded = customizations(JDBCConfigurationProperty.EXCLUDE_VIEW_NAMES, "closed_orders");

        assertTrue(excluded.shouldTransferView("open_orders"));
        assertFalse(excluded.shouldTransferView("closed_orders"));
        assertTrue(excluded.shouldTransferTable("closed_orders"));
    }


    /**
     * A list may be supplied as a single comma-separated string, for example when it comes from a request parameter.
     */
    @Test
    public void commaSeparatedNamesAreSplit()
    {
        TransferCustomizations customizations = new TransferCustomizations(
                Map.of(JDBCConfigurationProperty.EXCLUDE_VIEW_NAMES.getName(), "open_orders, closed_orders",
                       JDBCConfigurationProperty.INCLUDE_TABLE_NAMES.getName(), ""));

        assertFalse(customizations.shouldTransferView("open_orders"));
        assertFalse(customizations.shouldTransferView("closed_orders"));
        assertTrue(customizations.shouldTransferView("all_orders"));
        assertTrue(customizations.shouldTransferTable("orders"));
    }


    private TransferCustomizations customizations(JDBCConfigurationProperty property, String name)
    {
        return new TransferCustomizations(Map.of(property.getName(), List.of(name)));
    }
}
