/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.postgresfvt;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.odpi.openmetadata.adapters.connectors.integration.jdbc.controls.JDBCConfigurationProperty;
import org.odpi.openmetadata.adapters.connectors.postgres.controls.PostgresConfigurationProperty;
import org.odpi.openmetadata.contentpacks.core.IntegrationConnectorDefinition;
import org.odpi.openmetadata.contentpacks.core.IntegrationGroupDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.controls.PlaceholderProperty;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Checks that the Microsoft SQL Server, Oracle and Db2 content packs' delete processes remove a server once the contents
 * of its databases have been catalogued.  PostgresJDBCCatalogFVT does the same for PostgreSQL.
 * <br>
 * There are two tests for each type of server.  The first does not need a database server: the content pack's processes
 * create and delete the server's asset, and the test creates the contents of its databases.  The second runs the
 * cataloguers against a real server, and is skipped unless application.properties says where to find one.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class DatabaseServerDeleteFVT
{
    private static final String INTEGRATION_DAEMON_NAME = "postgresFvtDatabaseServerIntegrationDaemon";


    /**
     * The types of database server to test.
     */
    enum ServerType
    {
        /** Microsoft SQL Server */
        MSSQL("mssql", "MSSQLServer", IntegrationGroupDefinition.MSSQL, IntegrationConnectorDefinition.MSSQL_SERVER_CATALOGUER),

        /** Oracle Database Server */
        ORACLE("oracle", "OracleServer", IntegrationGroupDefinition.ORACLE, IntegrationConnectorDefinition.ORACLE_SERVER_CATALOGUER),

        /** Db2 for Linux, UNIX and Windows */
        DB2LUW("db2luw", "DB2LUWServer", IntegrationGroupDefinition.DB2LUW, IntegrationConnectorDefinition.DB2LUW_SERVER_CATALOGUER);

        private final String                         propertyName;
        private final String                         processPrefix;
        private final IntegrationGroupDefinition     integrationGroup;
        private final IntegrationConnectorDefinition cataloguer;

        ServerType(String                         propertyName,
                   String                         processPrefix,
                   IntegrationGroupDefinition     integrationGroup,
                   IntegrationConnectorDefinition cataloguer)
        {
            this.propertyName     = propertyName;
            this.processPrefix    = processPrefix;
            this.integrationGroup = integrationGroup;
            this.cataloguer       = cataloguer;
        }


        String getProperty(String name)
        {
            return OMAGPlatformExtension.getProperty("postgres.fvt." + propertyName + "." + name, null);
        }


        String getCreateProcess()
        {
            return processPrefix + "::CreateAsCatalogTargetGovernanceActionProcess";
        }


        String getDeleteProcess()
        {
            return processPrefix + ":DeleteAssetWithTemplateGovernanceActionProcess";
        }
    }


    /**
     * The delete process removes the server, its databases, and schemas that have a different home metadata collection.
     *
     * @param serverType type of database server
     * @throws Exception a process failed, or left something behind
     */
    @ParameterizedTest(name = "{0}: the delete process removes a server and the contents of its databases")
    @EnumSource(ServerType.class)
    public void testDeleteProcess(ServerType serverType) throws Exception
    {
        Map<String, String> requestParameters = getRequestParameters(serverType, "contents");
        CatalogContents     contents          = createServer(serverType, requestParameters);

        try
        {
            String externalSourceName = PostgresFvtTestSupport.getStringProperty(contents.getDatabaseManager(), OpenMetadataProperty.QUALIFIED_NAME.name);

            for (String databaseName : new String[]{"SALES", "HR"})
            {
                String databaseGUID       = contents.addDatabase(databaseName);
                String externalSourceGUID = CatalogContents.getMetadataCollectionGUID(externalSourceName, databaseGUID);

                contents.addSchema(databaseGUID, contents.getQualifiedName(databaseGUID), "SHOP", externalSourceGUID, externalSourceName);
            }

            deleteServer(serverType, requestParameters, contents);
        }
        finally
        {
            contents.purge();
        }
    }


    /**
     * The delete process removes what the cataloguers create for a real database server.
     *
     * @param serverType type of database server
     * @throws Exception cataloguing or a process failed, or left something behind
     */
    @ParameterizedTest(name = "{0}: the delete process removes a server that has been catalogued")
    @EnumSource(ServerType.class)
    public void testDeleteCataloguedServer(ServerType serverType) throws Exception
    {
        Assumptions.assumeTrue(serverType.getProperty("server.port") != null,
                               "Set postgres.fvt." + serverType.propertyName + ".server.port to run this test.");

        Map<String, String> requestParameters = getRequestParameters(serverType, "catalogued");

        requestParameters.put(PlaceholderProperty.PORT_NUMBER.getName(), serverType.getProperty("server.port"));
        putIfSet(requestParameters, PlaceholderProperty.HOST_IDENTIFIER.getName(), serverType.getProperty("server.host"));
        putIfSet(requestParameters, PlaceholderProperty.SECRETS_STORE.getName(), serverType.getProperty("server.secrets.store"));
        putIfSet(requestParameters, PlaceholderProperty.SECRETS_COLLECTION_NAME.getName(), serverType.getProperty("server.secrets.collection"));
        putIfSet(requestParameters, PostgresConfigurationProperty.INCLUDE_DATABASE_LIST.getName(), serverType.getProperty("database.name"));
        putIfSet(requestParameters, JDBCConfigurationProperty.INCLUDE_SCHEMA_NAMES.getName(), serverType.getProperty("schema.name"));

        OMAGPlatformExtension.startIntegrationDaemon(INTEGRATION_DAEMON_NAME,
                                                     "Integration daemon running the server cataloguer for " + serverType + ".",
                                                     serverType.integrationGroup);

        try
        {
            OMAGPlatformExtension.startJDBCIntegrationDaemon();

            CatalogContents contents = createServer(serverType, requestParameters);

            try
            {
                PostgresFvtTestSupport.waitFor("Cataloguing the tables of " + serverType,
                                               "postgres.fvt.refresh.timeout.seconds",
                                               180,
                                               () ->
                                               {
                                                   PostgresFvtTestSupport.refreshConnector(INTEGRATION_DAEMON_NAME, serverType.integrationGroup, serverType.cataloguer);
                                                   PostgresFvtTestSupport.refreshConnector(OMAGPlatformExtension.JDBC_INTEGRATION_DAEMON_NAME,
                                                                                           OMAGPlatformExtension.JDBC_INTEGRATION_GROUP,
                                                                                           IntegrationConnectorDefinition.JDBC_CATALOGUER);

                                                   int tableCount = 0;

                                                   for (OpenMetadataElement database : contents.getDatabases())
                                                   {
                                                       tableCount = tableCount + contents.addCataloguedDatabase(database.getElementGUID());
                                                   }

                                                   return tableCount > 0;
                                               });

                deleteServer(serverType, requestParameters, contents);
            }
            finally
            {
                contents.purge();
            }
        }
        finally
        {
            OMAGPlatformExtension.stopJDBCIntegrationDaemon();
            OMAGPlatformExtension.stopIntegrationDaemon(INTEGRATION_DAEMON_NAME);
        }
    }


    /**
     * Return the parameters for creating and deleting a server.
     *
     * @param serverType type of database server
     * @param purpose short label for the test, used to name the server
     * @return request parameters
     */
    private Map<String, String> getRequestParameters(ServerType serverType,
                                                     String     purpose)
    {
        Map<String, String> requestParameters =
                new HashMap<>(PostgresFvtTestSupport.serverTemplatePlaceholders(PostgresFvtTestSupport.serverUnderTestName(serverType.propertyName + "-" + purpose)));

        /*
         * The Oracle and Db2 servers are connected to through one of their databases.
         */
        putIfSet(requestParameters, "databaseName", serverType.getProperty("server.database"));

        return requestParameters;
    }


    private void putIfSet(Map<String, String> requestParameters,
                          String              name,
                          String              value)
    {
        if (value != null)
        {
            requestParameters.put(name, value);
        }
    }


    /**
     * Create the server's asset, attached to its cataloguer, using the content pack's process.
     *
     * @param serverType type of database server
     * @param requestParameters parameters for the process
     * @return object to record the server's contents
     * @throws Exception the process failed
     */
    private CatalogContents createServer(ServerType          serverType,
                                         Map<String, String> requestParameters) throws Exception
    {
        OpenMetadataStore openMetadataStore   = ConnectorContextFactory.newContext(DeleteMethod.PURGE).getOpenMetadataStore();
        String            processInstanceGUID = new AutomatedCurationClient().initiateGovernanceActionProcess(serverType.getCreateProcess(), requestParameters, null);
        String            serverGUID          = EngineActionWaiter.getActionTargetGUID(new EngineActionWaiter().waitForProcess(processInstanceGUID, serverType.getCreateProcess()),
                                                                                       ActionTarget.NEW_ASSET.getName());

        assertNotNull(serverGUID, serverType.getCreateProcess() + " created no server.");

        CatalogContents contents = new CatalogContents(openMetadataStore, serverGUID);

        contents.addExisting(serverGUID);
        contents.addExisting(contents.getDatabaseManager().getElementGUID());

        return contents;
    }


    /**
     * Delete the server using the content pack's process, and check that everything beneath it has gone too.
     *
     * @param serverType type of database server
     * @param requestParameters parameters that were used to create the server
     * @param contents what should be deleted
     * @throws Exception the process failed, or left something behind
     */
    private void deleteServer(ServerType          serverType,
                              Map<String, String> requestParameters,
                              CatalogContents     contents) throws Exception
    {
        assertEquals(1, contents.getExternalSourceGUIDs().size(), "The schemas should share one home metadata collection.");

        String processInstanceGUID = new AutomatedCurationClient().initiateGovernanceActionProcess(serverType.getDeleteProcess(), requestParameters, null);

        new EngineActionWaiter().waitForProcess(processInstanceGUID, serverType.getDeleteProcess());

        contents.assertAllDeleted();
    }
}
