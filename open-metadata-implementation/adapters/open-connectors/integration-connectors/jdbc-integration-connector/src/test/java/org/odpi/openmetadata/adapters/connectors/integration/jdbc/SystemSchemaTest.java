/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.jdbc;

import org.odpi.openmetadata.adapters.connectors.integration.jdbc.controls.JDBCConfigurationProperty;
import org.odpi.openmetadata.adapters.connectors.integration.jdbc.transfer.JdbcMetadata;
import org.odpi.openmetadata.adapters.connectors.integration.jdbc.transfer.customization.TransferCustomizations;
import org.testng.annotations.Test;

import java.lang.reflect.Proxy;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * SystemSchemaTest verifies that the JDBC cataloguer skips the schemas that Microsoft SQL Server creates in every
 * database, unless the configuration asks for them, and that it does not do so for other types of database.
 */
public class SystemSchemaTest
{
    private static final String MSSQL = "Microsoft SQL Server";

    private static final Map<String, Object> NO_PROPERTIES = Map.of();


    /**
     * The schemas describing the server are skipped even though they have views; the user's own are not.
     */
    @Test
    public void systemSchemasAreSkippedByDefault() throws Exception
    {
        assertTrue(isSkipped(MSSQL, "sys", NO_PROPERTIES, "VIEW", "sys"));
        assertTrue(isSkipped(MSSQL, "INFORMATION_SCHEMA", NO_PROPERTIES, "VIEW", "INFORMATION_SCHEMA"));
        assertTrue(isSkipped(MSSQL, "sys", null, "VIEW", "sys"));

        assertFalse(isSkipped(MSSQL, "dbo", NO_PROPERTIES, "TABLE"));
        assertFalse(isSkipped(MSSQL, "db_sales", NO_PROPERTIES, "TABLE"));
        assertFalse(isSkipped(MSSQL, null, NO_PROPERTIES, "TABLE"));
    }


    /**
     * A built-in schema is only skipped while there is nothing in it.  The "_" in its name is a wildcard to JDBC, so
     * a table in a schema with a similar name does not count.
     */
    @Test
    public void builtInSchemasAreSkippedWhenEmpty() throws Exception
    {
        assertTrue(isSkipped(MSSQL, "guest", NO_PROPERTIES, "TABLE"));
        assertTrue(isSkipped(MSSQL, "db_owner", NO_PROPERTIES, "TABLE"));
        assertTrue(isSkipped(MSSQL, "db_owner", NO_PROPERTIES, "TABLE", "dbXowner"));

        assertFalse(isSkipped(MSSQL, "db_owner", NO_PROPERTIES, "TABLE", "db_owner"));
        assertFalse(isSkipped(MSSQL, "db_owner", NO_PROPERTIES, "VIEW", "db_owner"));
    }


    /**
     * Naming schemas to include, or asking for all of them, overrides the default.  Excluding a schema by name is
     * left to the normal processing of exclusions, but excluding another one does not change the default.
     */
    @Test
    public void configurationOverridesTheDefault() throws Exception
    {
        assertFalse(isSkipped(MSSQL, "sys", include("sys", "dbo"), "VIEW", "sys"));
        assertFalse(isSkipped(MSSQL, "sys", include("*"), "VIEW", "sys"));
        assertFalse(isSkipped(MSSQL, "sys", exclude("sys"), "VIEW", "sys"));

        assertTrue(isSkipped(MSSQL, "sys", exclude("archive"), "VIEW", "sys"));
    }


    /**
     * Other databases are not affected by schemas that happen to share a name.
     */
    @Test
    public void otherDatabasesAreUnaffected() throws Exception
    {
        assertFalse(isSkipped("PostgreSQL", "sys", NO_PROPERTIES, "VIEW", "sys"));
        assertFalse(isSkipped("Oracle", "guest", NO_PROPERTIES, "TABLE"));
        assertFalse(isSkipped(null, "sys", NO_PROPERTIES, "VIEW", "sys"));
    }


    /**
     * An inclusion of "*" selects everything that is not excluded, rather than a schema or table called "*".
     */
    @Test
    public void asteriskIncludesEverything()
    {
        TransferCustomizations customizations = new TransferCustomizations(
                Map.of(JDBCConfigurationProperty.INCLUDE_SCHEMA_NAMES.getName(), List.of("*"),
                       JDBCConfigurationProperty.EXCLUDE_SCHEMA_NAMES.getName(), List.of("archive"),
                       JDBCConfigurationProperty.INCLUDE_TABLE_NAMES.getName(), "*"));

        assertTrue(customizations.shouldTransferSchema("dbo"));
        assertFalse(customizations.shouldTransferSchema("archive"));
        assertTrue(customizations.shouldTransferTable("orders"));
    }


    private static Map<String, Object> include(String... schemaNames)
    {
        return Map.of(JDBCConfigurationProperty.INCLUDE_SCHEMA_NAMES.getName(), Arrays.asList(schemaNames));
    }


    private static Map<String, Object> exclude(String... schemaNames)
    {
        return Map.of(JDBCConfigurationProperty.EXCLUDE_SCHEMA_NAMES.getName(), Arrays.asList(schemaNames));
    }


    /**
     * Ask the cataloguer about a schema in a fake database holding at most one table or view.
     *
     * @param productName name of the database product
     * @param schemaName schema to ask about
     * @param configurationProperties connector's configuration
     * @param objectType TABLE or VIEW
     * @param objectSchema schema holding the one table or view - omitted if the database is empty
     * @return whether the schema is skipped
     */
    private boolean isSkipped(String              productName,
                              String              schemaName,
                              Map<String, Object> configurationProperties,
                              String              objectType,
                              String...           objectSchema) throws Exception
    {
        DatabaseMetaData databaseMetaData = (DatabaseMetaData) Proxy.newProxyInstance(
                getClass().getClassLoader(),
                new Class<?>[] {DatabaseMetaData.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "getDatabaseProductName" -> productName;
                    case "getTables" -> resultSet((objectSchema.length > 0) && (Arrays.asList((String[]) args[3]).contains(objectType)),
                                                  (objectSchema.length > 0) ? objectSchema[0] : null);
                    default -> throw new UnsupportedOperationException(method.getName());
                });

        return RelationalDatabaseCataloguer.isSkippedSystemSchema(schemaName,
                                                                  new JdbcMetadata(databaseMetaData),
                                                                  null,
                                                                  new TransferCustomizations(configurationProperties));
    }


    /**
     * Return a result set with at most one row.
     *
     * @param hasRow is there a row?
     * @param objectSchema value of the TABLE_SCHEM column
     * @return result set
     */
    private static ResultSet resultSet(boolean hasRow, String objectSchema)
    {
        AtomicBoolean unread = new AtomicBoolean(hasRow);

        return (ResultSet) Proxy.newProxyInstance(
                SystemSchemaTest.class.getClassLoader(),
                new Class<?>[] {ResultSet.class},
                (proxy, method, args) -> switch (method.getName())
                {
                    case "next" -> unread.getAndSet(false);
                    case "getString" -> "TABLE_SCHEM".equals(args[0]) ? objectSchema : null;
                    case "isClosed" -> false;
                    case "close" -> null;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
    }
}
