/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.postgresfvt;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adapters.connectors.integration.jdbc.controls.JDBCConfigurationProperty;
import org.odpi.openmetadata.adapters.connectors.postgres.controls.PostgresConfigurationProperty;
import org.odpi.openmetadata.contentpacks.core.IntegrationConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.search.DeleteOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.GetOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.MetadataSourceOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.sql.Connection;
import java.sql.Statement;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the JDBC Database Cataloguer against a real database, and checks which schemas, tables, views and columns
 * it adds to the catalog.
 * <br>
 * The work reaches the connector the way it does in a real deployment: a governance action process catalogues a
 * PostgreSQL server, the PostgreSQL Server Cataloguer creates an asset for the database, and passes that on to the
 * JDBC Database Cataloguer with the configuration properties that were supplied to the process.  These arrive as
 * strings, so a list of names is a single comma-separated value.
 * <br>
 * The JDBC Database Cataloguer runs in an integration daemon of its own, which only runs during these tests.  Every
 * test limits it to schemas created here, because the database may be the one that holds Egeria's repository.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class PostgresJDBCCatalogFVT
{
    private static final String SCHEMA_NAME       = "postgres_fvt_jdbc_schema";
    private static final String OTHER_SCHEMA_NAME = "postgres_fvt_jdbc_other_schema";

    private static final Set<String> ALL_TABLES_AND_VIEWS = Set.of("customers", "orders", "all_orders", "open_orders");


    /**
     * Create the schemas to catalogue, and start the integration daemon that runs the connector.
     *
     * @throws Exception the environment could not be set up
     */
    @BeforeAll
    public static void startCataloguer() throws Exception
    {
        dropSchemas();

        executeSQL("create schema " + SCHEMA_NAME,
                   "create table " + SCHEMA_NAME + ".customers (id integer primary key, name varchar(80))",
                   "create table " + SCHEMA_NAME + ".orders (id integer primary key, customer_id integer references " + SCHEMA_NAME + ".customers(id))",
                   "create view " + SCHEMA_NAME + ".all_orders as select id from " + SCHEMA_NAME + ".orders",
                   "create view " + SCHEMA_NAME + ".open_orders as select id from " + SCHEMA_NAME + ".orders",
                   "create schema " + OTHER_SCHEMA_NAME,
                   "create table " + OTHER_SCHEMA_NAME + ".payments (id integer primary key)");

        OMAGPlatformExtension.startJDBCIntegrationDaemon();
    }


    /**
     * Stop the integration daemon, so that it does not process the databases catalogued by other tests.
     *
     * @throws Exception the environment could not be cleared up
     */
    @AfterAll
    public static void stopCataloguer() throws Exception
    {
        try
        {
            OMAGPlatformExtension.stopJDBCIntegrationDaemon();
        }
        finally
        {
            dropSchemas();
        }
    }


    /**
     * The contents of the requested schema are catalogued, and kept up to date as the database changes.
     *
     * @throws Exception the connector did not catalogue what it should
     */
    @Test
    @DisplayName("The JDBC Database Cataloguer catalogues a schema and follows changes to it")
    public void testSchemaIsCatalogued() throws Exception
    {
        try (CataloguedDatabase database = new CataloguedDatabase("jdbc-schema", Map.of()))
        {
            assertEquals(Set.of(SCHEMA_NAME), database.getSchemas().keySet(), "Only the requested schema should be catalogued.");

            Map<String, OpenMetadataElement> tables = database.getTablesAndViews();

            assertEquals(ALL_TABLES_AND_VIEWS, tables.keySet());
            assertEquals(Set.of("id", "customer_id"), database.getColumns(tables.get("orders")).keySet());
            assertEquals(Set.of("id"), database.getColumns(tables.get("open_orders")).keySet());

            assertTrue(isCalculatedValue(tables.get("open_orders")), "A view should be classified as a calculated value.");
            assertFalse(isCalculatedValue(tables.get("orders")), "A table should not be classified as a calculated value.");

            OpenMetadataElement customerId = database.getColumns(tables.get("orders")).get("customer_id");

            assertEquals(1,
                         database.getRelated(customerId.getElementGUID(), 0, OpenMetadataType.FOREIGN_KEY_RELATIONSHIP.typeName).size(),
                         "The foreign key from orders to customers should be catalogued.");

            try
            {
                executeSQL("create table " + SCHEMA_NAME + ".returns (id integer primary key)",
                           "alter table " + SCHEMA_NAME + ".orders add column status varchar(20)",
                           "drop view " + SCHEMA_NAME + ".open_orders");

                refreshCataloguer();

                tables = database.getTablesAndViews();

                assertEquals(Set.of("customers", "orders", "returns", "all_orders"), tables.keySet());
                assertEquals(Set.of("id", "customer_id", "status"), database.getColumns(tables.get("orders")).keySet());
            }
            finally
            {
                executeSQL("drop table if exists " + SCHEMA_NAME + ".returns",
                           "alter table " + SCHEMA_NAME + ".orders drop column if exists status",
                           "create or replace view " + SCHEMA_NAME + ".open_orders as select id from " + SCHEMA_NAME + ".orders");
            }
        }
    }


    /**
     * The table lists select tables, and have no effect on views.
     *
     * @throws Exception the connector did not catalogue what it should
     */
    @Test
    @DisplayName("The table lists select tables but not views")
    public void testTableLists() throws Exception
    {
        checkTablesAndViews("jdbc-include-tables",
                            Map.of(JDBCConfigurationProperty.INCLUDE_TABLE_NAMES.getName(), "orders"),
                            Set.of("orders", "all_orders", "open_orders"));

        checkTablesAndViews("jdbc-exclude-tables",
                            Map.of(JDBCConfigurationProperty.INCLUDE_TABLE_NAMES.getName(), "*",
                                   JDBCConfigurationProperty.EXCLUDE_TABLE_NAMES.getName(), "customers,open_orders"),
                            Set.of("orders", "all_orders", "open_orders"));
    }


    /**
     * The view lists select views, and have no effect on tables.
     *
     * @throws Exception the connector did not catalogue what it should
     */
    @Test
    @DisplayName("The view lists select views but not tables")
    public void testViewLists() throws Exception
    {
        checkTablesAndViews("jdbc-include-views",
                            Map.of(JDBCConfigurationProperty.INCLUDE_VIEW_NAMES.getName(), "open_orders"),
                            Set.of("customers", "orders", "open_orders"));

        checkTablesAndViews("jdbc-exclude-views",
                            Map.of(JDBCConfigurationProperty.EXCLUDE_VIEW_NAMES.getName(), "all_orders, open_orders"),
                            Set.of("customers", "orders"));
    }


    /**
     * A comma-separated list selects more than one schema.
     *
     * @throws Exception the connector did not catalogue what it should
     */
    @Test
    @DisplayName("A comma-separated list selects each of the schemas it names")
    public void testSchemaList() throws Exception
    {
        try (CataloguedDatabase database = new CataloguedDatabase("jdbc-schema-list",
                                                                  Map.of(JDBCConfigurationProperty.INCLUDE_SCHEMA_NAMES.getName(),
                                                                         SCHEMA_NAME + "," + OTHER_SCHEMA_NAME)))
        {
            assertEquals(Set.of(SCHEMA_NAME, OTHER_SCHEMA_NAME), database.getSchemas().keySet());
        }
    }


    /**
     * The cataloguer keeps following a database after its integration daemon is restarted.  This relies on it being
     * given the same metadata collection as before, since that is the home metadata collection of the elements
     * it has already created.
     *
     * @throws Exception the connector did not catalogue what it should
     */
    @Test
    @DisplayName("The JDBC Database Cataloguer follows changes made after its integration daemon restarts")
    public void testRestart() throws Exception
    {
        try (CataloguedDatabase database = new CataloguedDatabase("jdbc-restart", Map.of()))
        {
            OMAGPlatformExtension.stopJDBCIntegrationDaemon();
            OMAGPlatformExtension.startJDBCIntegrationDaemon();

            try
            {
                executeSQL("create table " + SCHEMA_NAME + ".returns (id integer primary key)",
                           "alter table " + SCHEMA_NAME + ".orders add column status varchar(20)");

                refreshCataloguer();

                Map<String, OpenMetadataElement> tables = database.getTablesAndViews();

                assertEquals(Set.of("customers", "orders", "returns", "all_orders", "open_orders"), tables.keySet());
                assertEquals(Set.of("id", "customer_id", "status"), database.getColumns(tables.get("orders")).keySet());
            }
            finally
            {
                executeSQL("drop table if exists " + SCHEMA_NAME + ".returns",
                           "alter table " + SCHEMA_NAME + ".orders drop column if exists status");
            }
        }
    }


    /**
     * The content pack's delete process removes a server whose databases have been catalogued.
     *
     * @throws Exception the process failed, or left something behind
     */
    @Test
    @DisplayName("The delete process removes a server and the schemas catalogued beneath it")
    public void testDeleteProcess() throws Exception
    {
        try (CataloguedDatabase database = new CataloguedDatabase("jdbc-delete", Map.of()))
        {
            Map<String, OpenMetadataElement> elements = new HashMap<>(database.getSchemas());

            elements.putAll(database.getTablesAndViews());

            String processInstanceGUID = new AutomatedCurationClient().initiateGovernanceActionProcess(PostgresServerCatalogFVT.DELETE_ASSET_PROCESS,
                                                                                                         PostgresFvtTestSupport.serverTemplatePlaceholders(database.serverName),
                                                                                                         null);

            new EngineActionWaiter().waitForProcess(processInstanceGUID, PostgresServerCatalogFVT.DELETE_ASSET_PROCESS);

            database.assertDeleted(PostgresFvtTestSupport.serverAssetQualifiedName(database.serverName));
            database.assertDeleted(database.databaseQualifiedName);
            database.assertDeleted(database.databaseQualifiedName + "_schemaType");

            for (OpenMetadataElement element : elements.values())
            {
                database.assertDeleted(PostgresFvtTestSupport.getStringProperty(element, OpenMetadataProperty.QUALIFIED_NAME.name));
            }
        }
    }


    /**
     * The delete process removes a server whose contents have more than one home metadata collection.  A request to
     * delete elements from an external source can only name one of them.
     * <br>
     * The JDBC Database Cataloguer's elements have one home metadata collection.  A second is used for another schema in
     * the same database, and for the schema of a second database.
     *
     * @throws Exception the process failed, or left something behind
     */
    @Test
    @DisplayName("The delete process removes a server whose contents have several home metadata collections")
    public void testDeleteProcessWithSeveralHomeCollections() throws Exception
    {
        try (CataloguedDatabase database = new CataloguedDatabase("jdbc-collections", Map.of()))
        {
            CatalogContents contents = new CatalogContents(database.openMetadataStore, database.serverGUID);

            String otherSourceName = PostgresFvtTestSupport.serverAssetQualifiedName(database.serverName) + "::Another source";
            String otherSourceGUID = CatalogContents.getMetadataCollectionGUID(otherSourceName, database.databaseGUID);
            String otherDatabase   = contents.addDatabase("other_database");

            contents.addSchema(database.databaseGUID, database.databaseQualifiedName, "other_source_schema", otherSourceGUID, otherSourceName);
            contents.addSchema(otherDatabase, contents.getQualifiedName(otherDatabase), "other_source_schema", otherSourceGUID, otherSourceName);
            contents.addExisting(database.serverGUID);
            contents.addExisting(database.databaseGUID);

            for (OpenMetadataElement schema : database.getSchemas().values())
            {
                contents.addExisting(schema.getElementGUID());
            }

            for (OpenMetadataElement table : database.getTablesAndViews().values())
            {
                contents.addExisting(table.getElementGUID());
            }

            assertEquals(2, contents.getExternalSourceGUIDs().size(), "The server's contents should have two home metadata collections.");

            String processInstanceGUID = new AutomatedCurationClient().initiateGovernanceActionProcess(PostgresServerCatalogFVT.DELETE_ASSET_PROCESS,
                                                                                                         PostgresFvtTestSupport.serverTemplatePlaceholders(database.serverName),
                                                                                                         null);

            new EngineActionWaiter().waitForProcess(processInstanceGUID, PostgresServerCatalogFVT.DELETE_ASSET_PROCESS);

            contents.assertAllDeleted();
        }
    }


    /**
     * The delete process removes a server that has archived schemas, and keeps those schemas for lineage.  A schema is
     * archived rather than deleted when it is removed from the catalog, because it has a lineage relationship with its
     * database.
     *
     * @throws Exception the process failed, or an archived schema is no longer available to lineage requests
     */
    @Test
    @DisplayName("The delete process keeps schemas that are already archived")
    public void testDeleteProcessKeepsArchivedSchemas() throws Exception
    {
        checkArchivedSchemasKept("jdbc-archived-one", Set.of(OTHER_SCHEMA_NAME));
        checkArchivedSchemasKept("jdbc-archived-all", Set.of(SCHEMA_NAME, OTHER_SCHEMA_NAME));
    }


    /**
     * Catalogue two schemas, archive some of them, delete the server and check what is left.
     *
     * @param purpose short label for the test, used to name the server
     * @param archivedSchemaNames schemas to archive
     * @throws Exception the process failed, or the wrong elements were deleted
     */
    private void checkArchivedSchemasKept(String      purpose,
                                          Set<String> archivedSchemaNames) throws Exception
    {
        GetOptions lineageOptions = new GetOptions();

        lineageOptions.setForLineage(true);

        try (CataloguedDatabase database = new CataloguedDatabase(purpose,
                                                                  Map.of(JDBCConfigurationProperty.INCLUDE_SCHEMA_NAMES.getName(),
                                                                         SCHEMA_NAME + "," + OTHER_SCHEMA_NAME)))
        {
            Map<String, OpenMetadataElement> schemas = database.getSchemas();

            assertEquals(Set.of(SCHEMA_NAME, OTHER_SCHEMA_NAME), schemas.keySet());

            for (String schemaName : archivedSchemaNames)
            {
                OpenMetadataElement schema        = schemas.get(schemaName);
                DeleteOptions       deleteOptions = new DeleteOptions();

                deleteOptions.setCascadedDelete(true);
                deleteOptions.setExternalSourceGUID(schema.getOrigin().getHomeMetadataCollectionId());
                deleteOptions.setExternalSourceName(schema.getOrigin().getHomeMetadataCollectionName());

                database.openMetadataStore.deleteMetadataElementInStore(schema.getElementGUID(), deleteOptions);
            }

            String processInstanceGUID = new AutomatedCurationClient().initiateGovernanceActionProcess(PostgresServerCatalogFVT.DELETE_ASSET_PROCESS,
                                                                                                         PostgresFvtTestSupport.serverTemplatePlaceholders(database.serverName),
                                                                                                         null);

            new EngineActionWaiter().waitForProcess(processInstanceGUID, PostgresServerCatalogFVT.DELETE_ASSET_PROCESS);

            database.assertDeleted(PostgresFvtTestSupport.serverAssetQualifiedName(database.serverName));
            database.assertDeleted(database.databaseQualifiedName);

            for (String schemaName : schemas.keySet())
            {
                String schemaGUID = schemas.get(schemaName).getElementGUID();

                if (archivedSchemaNames.contains(schemaName))
                {
                    assertNotNull(database.openMetadataStore.getMetadataElementByGUID(schemaGUID, lineageOptions),
                                  schemaName + " was archived and so should have been kept.");
                }
                else
                {
                    assertThrows(Exception.class,
                                 () -> database.openMetadataStore.getMetadataElementByGUID(schemaGUID, lineageOptions),
                                 schemaName + " should have been deleted with its server.");
                }
            }

            for (String schemaName : archivedSchemaNames)
            {
                OpenMetadataElement schema = schemas.get(schemaName);

                PostgresFvtTestSupport.purgeElement(database.openMetadataStore,
                                                    schema.getElementGUID(),
                                                    schema.getOrigin().getHomeMetadataCollectionId(),
                                                    schema.getOrigin().getHomeMetadataCollectionName());
            }
        }
    }


    /**
     * Catalogue the database with the supplied configuration, and check which tables and views are found.
     *
     * @param purpose short label for the test, used to name the server
     * @param configurationProperties configuration properties for the JDBC Database Cataloguer
     * @param expectedNames names of the tables and views that should be catalogued
     * @throws Exception the connector did not catalogue what it should
     */
    private void checkTablesAndViews(String              purpose,
                                     Map<String, String> configurationProperties,
                                     Set<String>         expectedNames) throws Exception
    {
        try (CataloguedDatabase database = new CataloguedDatabase(purpose, configurationProperties))
        {
            assertEquals(expectedNames, database.getTablesAndViews().keySet(), "Configuration: " + configurationProperties);
        }
    }


    /**
     * Columns are catalogued with their data type, size, nullability and comment.  A column that has no data type, or
     * whose type changes, is corrected by the next refresh.
     *
     * @throws Exception the connector did not catalogue what it should
     */
    @Test
    @DisplayName("The JDBC Database Cataloguer catalogues the canonical data type of each column")
    public void testColumnDataTypes() throws Exception
    {
        final String tableName = SCHEMA_NAME + ".data_types";

        Map<String, String> expectedDataTypes = new HashMap<>();

        expectedDataTypes.put("c_small", "short");
        expectedDataTypes.put("c_int", "int");
        expectedDataTypes.put("c_big", "long");
        expectedDataTypes.put("c_numeric", "bigdecimal");
        expectedDataTypes.put("c_any_numeric", "bigdecimal");
        expectedDataTypes.put("c_real", "float");
        expectedDataTypes.put("c_double", "double");
        expectedDataTypes.put("c_money", "bigdecimal");
        expectedDataTypes.put("c_boolean", "boolean");
        expectedDataTypes.put("c_bits", "string");
        expectedDataTypes.put("c_char", "char");
        expectedDataTypes.put("c_chars", "string");
        expectedDataTypes.put("c_varchar", "string");
        expectedDataTypes.put("c_text", "string");
        expectedDataTypes.put("c_date", "localdate");
        expectedDataTypes.put("c_time", "string");
        expectedDataTypes.put("c_timestamp", "localdatetime");
        expectedDataTypes.put("c_timestamptz", "date");
        expectedDataTypes.put("c_uuid", "string");
        expectedDataTypes.put("c_jsonb", "string");
        expectedDataTypes.put("c_bytes", "Other");
        expectedDataTypes.put("c_ints", "array<int>");
        expectedDataTypes.put("c_texts", "array<string>");
        expectedDataTypes.put("c_domain", "int");

        executeSQL("create domain " + SCHEMA_NAME + ".order_number as integer",
                   "create table " + tableName + " (c_small smallint, c_int integer not null, c_big bigint, c_numeric numeric(10,2), " +
                           "c_any_numeric numeric, c_real real, c_double double precision, c_money money, c_boolean boolean, c_bits bit(8), c_char char(1), " +
                           "c_chars char(10), c_varchar varchar(20), c_text text, c_date date, c_time time, c_timestamp timestamp, " +
                           "c_timestamptz timestamptz, c_uuid uuid, c_jsonb jsonb, c_bytes bytea, c_ints integer[], c_texts text[], " +
                           "c_domain " + SCHEMA_NAME + ".order_number)",
                   "comment on column " + tableName + ".c_varchar is 'A short name'");

        try (CataloguedDatabase database = new CataloguedDatabase("jdbc-types", Map.of()))
        {
            Map<String, OpenMetadataElement> columns = database.getColumns(database.getTablesAndViews().get("data_types"));

            assertEquals(expectedDataTypes, getDataTypes(columns));

            assertEquals("A short name", getProperty(columns.get("c_varchar"), OpenMetadataProperty.DESCRIPTION.name));
            assertEquals("20", getProperty(columns.get("c_varchar"), OpenMetadataProperty.LENGTH.name));
            assertEquals("0", getProperty(columns.get("c_text"), OpenMetadataProperty.LENGTH.name));
            assertEquals("10", getProperty(columns.get("c_numeric"), OpenMetadataProperty.LENGTH.name));
            assertEquals("2", getProperty(columns.get("c_numeric"), OpenMetadataProperty.PRECISION.name));
            assertNull(getProperty(columns.get("c_any_numeric"), OpenMetadataProperty.PRECISION.name));
            assertEquals("false", getProperty(columns.get("c_int"), OpenMetadataProperty.IS_NULLABLE.name));
            assertEquals("true", getProperty(columns.get("c_big"), OpenMetadataProperty.IS_NULLABLE.name));

            /*
             * Make one column look as if it was catalogued by an earlier release, and change the type of another.
             * Only the cataloguer that owns the column can change it.
             */
            MetadataSourceOptions ownerOptions = new MetadataSourceOptions();

            ownerOptions.setExternalSourceGUID(columns.get("c_big").getOrigin().getHomeMetadataCollectionId());
            ownerOptions.setExternalSourceName(columns.get("c_big").getOrigin().getHomeMetadataCollectionName());

            database.openMetadataStore.declassifyMetadataElementInStore(columns.get("c_big").getElementGUID(),
                                                                        OpenMetadataType.TYPE_EMBEDDED_ATTRIBUTE_CLASSIFICATION.typeName,
                                                                        ownerOptions);

            executeSQL("alter table " + tableName + " alter column c_small type integer");

            refreshCataloguer();

            expectedDataTypes.put("c_small", "int");

            Map<String, OpenMetadataElement> refreshedColumns = database.getColumns(database.getTablesAndViews().get("data_types"));

            assertEquals(expectedDataTypes, getDataTypes(refreshedColumns));

            /*
             * A data type that is already correct is not written again.
             */
            assertEquals(getDataTypeClassification(columns.get("c_text")).getVersions().getVersion(),
                         getDataTypeClassification(refreshedColumns.get("c_text")).getVersions().getVersion());
        }
        finally
        {
            executeSQL("drop table if exists " + tableName,
                       "drop domain if exists " + SCHEMA_NAME + ".order_number");
        }
    }


    /**
     * Return the data type recorded for each column.
     *
     * @param columns map from column name to column
     * @return map from column name to data type
     */
    private Map<String, String> getDataTypes(Map<String, OpenMetadataElement> columns)
    {
        Map<String, String> dataTypes = new HashMap<>();

        for (Map.Entry<String, OpenMetadataElement> column : columns.entrySet())
        {
            AttachedClassification classification = getDataTypeClassification(column.getValue());

            dataTypes.put(column.getKey(),
                          (classification == null) ? null : classification.getClassificationProperties().getPropertiesAsStrings().get(OpenMetadataProperty.DATA_TYPE.name));
        }

        return dataTypes;
    }


    /**
     * Return the classification that holds a column's data type.
     *
     * @param column column to look at
     * @return classification or null
     */
    private AttachedClassification getDataTypeClassification(OpenMetadataElement column)
    {
        if (column.getClassifications() != null)
        {
            for (AttachedClassification classification : column.getClassifications())
            {
                if (OpenMetadataType.TYPE_EMBEDDED_ATTRIBUTE_CLASSIFICATION.typeName.equals(classification.getClassificationName()))
                {
                    return classification;
                }
            }
        }

        return null;
    }


    /**
     * Return a property of an element as a string.
     *
     * @param element element to look at
     * @param propertyName name of the property
     * @return value or null
     */
    private String getProperty(OpenMetadataElement element, String propertyName)
    {
        return element.getElementProperties().getPropertiesAsStrings().get(propertyName);
    }


    /**
     * Has the element been classified as a calculated value?
     *
     * @param element element to test
     * @return boolean
     */
    private boolean isCalculatedValue(OpenMetadataElement element)
    {
        if (element.getClassifications() != null)
        {
            for (AttachedClassification classification : element.getClassifications())
            {
                if (OpenMetadataType.CALCULATED_VALUE_CLASSIFICATION.typeName.equals(classification.getClassificationName()))
                {
                    return true;
                }
            }
        }

        return false;
    }


    /**
     * Run one complete refresh of the JDBC Database Cataloguer.
     *
     * @throws Exception the integration daemon could not be reached, or the refresh did not finish
     */
    private static void refreshCataloguer() throws Exception
    {
        PostgresFvtTestSupport.refreshConnector(OMAGPlatformExtension.JDBC_INTEGRATION_DAEMON_NAME,
                                                OMAGPlatformExtension.JDBC_INTEGRATION_GROUP,
                                                IntegrationConnectorDefinition.JDBC_CATALOGUER);
    }


    /**
     * Drop the schemas that these tests create.
     *
     * @throws Exception the database could not be reached
     */
    private static void dropSchemas() throws Exception
    {
        executeSQL("drop schema if exists " + SCHEMA_NAME + " cascade",
                   "drop schema if exists " + OTHER_SCHEMA_NAME + " cascade");
    }


    /**
     * Run statements on the database under test.
     *
     * @param sqlStatements statements to run
     * @throws Exception a statement failed
     */
    private static void executeSQL(String... sqlStatements) throws Exception
    {
        try (Connection connection = PostgresFvtTestSupport.getServerUnderTestConnection(PostgresFvtTestSupport.getDatabaseName());
             Statement statement = connection.createStatement())
        {
            for (String sqlStatement : sqlStatements)
            {
                statement.execute(sqlStatement);
            }
        }
    }


    /**
     * The database under test, catalogued on a server of its own by both cataloguers.  Closing it removes the server,
     * and everything catalogued beneath it, from the repository.
     */
    private static class CataloguedDatabase implements AutoCloseable
    {
        private final OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext(DeleteMethod.PURGE).getOpenMetadataStore();
        private final String            serverName;
        private final String            databaseQualifiedName;
        private final String            serverGUID;
        private final String            databaseGUID;


        /**
         * Catalogue the database.
         *
         * @param purpose short label for the test, used to name the server
         * @param configurationProperties configuration properties for the JDBC Database Cataloguer, added to those that
         *                                limit it to this suite's database and schema
         * @throws Exception the database was not catalogued
         */
        CataloguedDatabase(String              purpose,
                           Map<String, String> configurationProperties) throws Exception
        {
            serverName            = PostgresFvtTestSupport.serverUnderTestName(purpose);
            databaseQualifiedName = PostgresFvtTestSupport.databaseAssetQualifiedName(serverName, PostgresFvtTestSupport.getDatabaseName());

            String processName = PostgresServerCatalogFVT.CREATE_AS_CATALOG_TARGET_PROCESS;

            Map<String, String> requestParameters = new HashMap<>(PostgresFvtTestSupport.serverTemplatePlaceholders(serverName));

            requestParameters.put(PostgresConfigurationProperty.INCLUDE_DATABASE_LIST.getName(), PostgresFvtTestSupport.getDatabaseName());
            requestParameters.put(JDBCConfigurationProperty.INCLUDE_SCHEMA_NAMES.getName(), SCHEMA_NAME);
            requestParameters.putAll(configurationProperties);

            String processInstanceGUID = new AutomatedCurationClient().initiateGovernanceActionProcess(processName, requestParameters, null);

            serverGUID = EngineActionWaiter.getActionTargetGUID(new EngineActionWaiter().waitForProcess(processInstanceGUID, processName),
                                                                ActionTarget.NEW_ASSET.getName());

            assertNotNull(serverGUID, "The process created no server to catalogue.");

            try
            {
                OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnector(IntegrationConnectorDefinition.POSTGRES_SERVER_CATALOGUER.getConnectorName());

                databaseGUID = PostgresFvtTestSupport.waitForElement(openMetadataStore,
                                                                     databaseQualifiedName,
                                                                     "the database asset to pass to the JDBC Database Cataloguer").getElementGUID();

                /*
                 * The database becomes a catalog target just after its asset appears, so the first refresh may be too
                 * early.  Once a refresh has catalogued a schema, one more is run to be sure of a complete one.
                 */
                PostgresFvtTestSupport.waitFor("Cataloguing a schema of " + serverName,
                                               "postgres.fvt.refresh.timeout.seconds",
                                               180,
                                               () ->
                                               {
                                                   refreshCataloguer();
                                                   return ! getSchemas().isEmpty();
                                               });

                refreshCataloguer();
            }
            catch (Exception | AssertionError error)
            {
                this.close();
                throw error;
            }
        }


        /**
         * Return the schemas catalogued for the database.
         *
         * @return map from display name to element
         * @throws Exception the repository could not be read
         */
        Map<String, OpenMetadataElement> getSchemas() throws Exception
        {
            return getRelated(databaseGUID, 2, OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName);
        }


        /**
         * Return the tables and views catalogued for this suite's main schema.
         *
         * @return map from display name to element
         * @throws Exception the repository could not be read
         */
        Map<String, OpenMetadataElement> getTablesAndViews() throws Exception
        {
            Map<String, OpenMetadataElement> tables = new HashMap<>();

            for (OpenMetadataElement schemaType : getRelated(getSchemas().get(SCHEMA_NAME).getElementGUID(), 1, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName).values())
            {
                tables.putAll(getRelated(schemaType.getElementGUID(), 1, OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName));
            }

            return tables;
        }


        /**
         * Return the columns catalogued for a table or view.
         *
         * @param table table or view
         * @return map from display name to element
         * @throws Exception the repository could not be read
         */
        Map<String, OpenMetadataElement> getColumns(OpenMetadataElement table) throws Exception
        {
            return getRelated(table.getElementGUID(), 1, OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName);
        }


        /**
         * Return the elements linked to another element by one type of relationship.
         *
         * @param elementGUID starting element
         * @param startingAtEnd which end of the relationship is the starting element at - or 0 for either
         * @param relationshipTypeName type of relationship
         * @return map from display name to element
         * @throws Exception the repository could not be read
         */
        Map<String, OpenMetadataElement> getRelated(String elementGUID,
                                                    int    startingAtEnd,
                                                    String relationshipTypeName) throws Exception
        {
            Map<String, OpenMetadataElement> elements = new HashMap<>();

            RelatedMetadataElementList relatedElements = openMetadataStore.getRelatedMetadataElements(elementGUID,
                                                                                                      startingAtEnd,
                                                                                                      relationshipTypeName,
                                                                                                      0,
                                                                                                      PostgresFvtTestSupport.MAX_PAGE_SIZE);

            if ((relatedElements != null) && (relatedElements.getElementList() != null))
            {
                for (RelatedMetadataElement relatedElement : relatedElements.getElementList())
                {
                    elements.put(PostgresFvtTestSupport.getStringProperty(relatedElement.getElement(), OpenMetadataProperty.DISPLAY_NAME.name),
                                 relatedElement.getElement());
                }
            }

            return elements;
        }


        /**
         * Check that an element is no longer in the repository.
         *
         * @param qualifiedName unique name of the element
         * @throws Exception the repository could not be read
         */
        void assertDeleted(String qualifiedName) throws Exception
        {
            assertNull(openMetadataStore.getMetadataElementByUniqueName(qualifiedName, OpenMetadataProperty.QUALIFIED_NAME.name),
                       qualifiedName + " should have been deleted with its server.");
        }


        /**
         * Remove the server and everything beneath it.  The elements created by the JDBC Database Cataloguer come from
         * an external source, so the request has to name their home metadata collection.
         *
         * @throws Exception the repository could not be read, or elements were left behind
         */
        @Override
        public void close() throws Exception
        {
            String              schemaTypeName = databaseQualifiedName + "_schemaType";
            OpenMetadataElement schemaType     = openMetadataStore.getMetadataElementByUniqueName(schemaTypeName,
                                                                                                  OpenMetadataProperty.QUALIFIED_NAME.name);

            if (schemaType == null)
            {
                PostgresFvtTestSupport.purgeElement(openMetadataStore, serverGUID);
            }
            else
            {
                PostgresFvtTestSupport.purgeElement(openMetadataStore,
                                                    serverGUID,
                                                    schemaType.getOrigin().getHomeMetadataCollectionId(),
                                                    schemaType.getOrigin().getHomeMetadataCollectionName());
            }

            assertNull(openMetadataStore.getMetadataElementByUniqueName(schemaTypeName, OpenMetadataProperty.QUALIFIED_NAME.name),
                       "The schema of " + databaseQualifiedName + " was left behind when its server was purged.");
        }
    }
}
