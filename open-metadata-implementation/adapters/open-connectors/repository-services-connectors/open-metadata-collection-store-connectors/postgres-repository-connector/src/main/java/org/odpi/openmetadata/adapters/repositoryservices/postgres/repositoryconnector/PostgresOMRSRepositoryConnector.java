/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector;


import org.odpi.openmetadata.adapters.connectors.resource.jdbc.JDBCResourceConnector;
import org.odpi.openmetadata.adapters.connectors.resource.jdbc.ddl.postgres.PostgreSQLSchemaDDL;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.controls.PostgresConfigurationProperty;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.database.DatabaseStore;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.ffdc.PostgresAuditCode;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.ffdc.PostgresErrorCode;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.mappers.ControlMapper;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.schema.RepositoryColumn;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.schema.RepositoryTable;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.connectors.Connector;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryConnector;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.OMRSRuntimeException;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.RepositoryErrorException;

import java.util.Date;
import java.util.Map;
import java.util.UUID;

/**
 * The PostgresOMRSRepositoryConnector is a connector to a local PostgreSQL repository.  Each repository has the same
 * table structure and is stored in its own database schema.
 */
public class PostgresOMRSRepositoryConnector extends OMRSRepositoryConnector
{
    private final static String supportedSchemaVersion = "V1.0";
    private JDBCResourceConnector jdbcResourceConnector = null;

    /**
     * Default constructor used by the OCF Connector Provider.
     */
    public PostgresOMRSRepositoryConnector()
    {
        /*
         * Nothing to do.
         */
    }


    /**
     * Set up the unique id for this metadata collection.  If it is null, the id recorded in the repository's
     * control table is used, or for a new repository, a new one is created.  The repository services rely on
     * this: a server whose configuration does not name a metadata collection id leaves it to the repository.
     *
     * @param metadataCollectionId - String unique Id, or null to use the repository's own
     */
    @Override
    public void setMetadataCollectionId(String     metadataCollectionId)
    {
        final String methodName = "setMetadataCollectionId";

        super.metadataCollectionId = metadataCollectionId;
        super.repositoryName = super.getStringConfigurationProperty(PostgresConfigurationProperty.DATABASE_SCHEMA.getName(), connectionBean.getConfigurationProperties());

        if ((embeddedConnectors != null) && (!embeddedConnectors.isEmpty()))
        {
            for (Connector embeddedConnector : embeddedConnectors)
            {
                if (embeddedConnector instanceof JDBCResourceConnector embeddedJDBCResourceConnector)
                {
                    this.jdbcResourceConnector = embeddedJDBCResourceConnector;

                    try
                    {
                        /*
                         * Pass any pool sizing supplied on this repository's own configuration down to the
                         * embedded connector.  This must happen before it is started, since that is when the
                         * pool is built.
                         */
                        this.passThroughConfigurationProperty(PostgresConfigurationProperty.JDBC_MAXIMUM_POOL_SIZE.getName());

                        if (! jdbcResourceConnector.isActive())
                        {
                            jdbcResourceConnector.start();
                        }

                        validateRepositoryControlTable(jdbcResourceConnector);

                        boolean isReadOnly = this.getRepositoryMode();
                        Date    defaultAsOfTime = this.getDefaultAsOfTime();

                        /*
                         * Initialize the metadata collection only once the connector is properly set up.
                         */
                        super.metadataCollection = new PostgresOMRSMetadataCollection(this,
                                                                                      super.serverName,
                                                                                      repositoryHelper,
                                                                                      repositoryValidator,
                                                                                      isReadOnly,
                                                                                      defaultAsOfTime,
                                                                                      jdbcResourceConnector,
                                                                                      super.metadataCollectionId);
                        break;
                    }
                    catch (Exception exception)
                    {
                        logExceptionRecord(methodName,
                                           PostgresAuditCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                       exception.getClass().getName(),
                                                                                                       methodName,
                                                                                                       exception.getMessage()),
                                           exception);

                        throw new OMRSRuntimeException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                                   exception.getClass().getName(),
                                                                                                                   methodName,
                                                                                                                   exception.getMessage()),
                                                       this.getClass().getName(),
                                                       methodName,
                                                       exception);
                    }
                }
            }
        }
    }


    /**
     * Copy a configuration property from this repository's configuration to the embedded JDBC resource connector,
     * so that it can be tuned where the repository is configured rather than only on the embedded connection.
     * Nothing is passed if this repository does not set the property; the embedded connector then uses its own
     * value or its default.
     *
     * @param propertyName name of the property, which must be spelled the same in both connectors
     */
    private void passThroughConfigurationProperty(String propertyName)
    {
        Map<String, Object> configurationProperties = connectionBean.getConfigurationProperties();

        if (configurationProperties != null)
        {
            jdbcResourceConnector.setConfigurationProperty(propertyName, configurationProperties.get(propertyName));
        }
    }


    /**
     * Check that the schema is in place and the repository control table is correct.
     *
     * @param jdbcResourceConnector resource connector for JDBC (started)
     * @throws RepositoryErrorException problem connecting to the database
     */
    private void validateRepositoryControlTable(JDBCResourceConnector jdbcResourceConnector) throws RepositoryErrorException
    {
        final String methodName = "validateRepositoryControlTable";

        logRecord(methodName, PostgresAuditCode.STARTING_REPOSITORY.getMessageDefinition(repositoryName, jdbcResourceConnector.getDatabaseName()));

        String schemaName = super.getStringConfigurationProperty(PostgresConfigurationProperty.DATABASE_SCHEMA.getName(),
                                                                 connectionBean.getConfigurationProperties());

        if (schemaName == null)
        {
            schemaName = "repository_" + serverName;
        }

        try
        {
            loadDDL(jdbcResourceConnector, schemaName);

            try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector,
                                                                 repositoryName,
                                                                 repositoryHelper))
            {
                ControlMapper controlMapper = databaseStore.getControlTable();

                if (controlMapper == null)
                {
                    if (metadataCollectionId == null)
                    {
                        metadataCollectionId = UUID.randomUUID().toString();
                    }

                    controlMapper = new ControlMapper(repositoryName, serverName, metadataCollectionId, supportedSchemaVersion);

                    databaseStore.saveControlTable(controlMapper);
                    databaseStore.commit();
                }
                else if (! serverName.equals(controlMapper.getServerName()))
                {
                    throw new RepositoryErrorException(PostgresErrorCode.CONTROL_SERVER_MISMATCH.getMessageDefinition(repositoryName,
                                                                                                                      schemaName,
                                                                                                                      controlMapper.getServerName()),
                                                       this.getClass().getName(),
                                                       methodName);
                }
                else if (! supportedSchemaVersion.equals(controlMapper.getSchemaVersion()))
                {
                    throw new RepositoryErrorException(PostgresErrorCode.CONTROL_SCHEMA_VERSION_MISMATCH.getMessageDefinition(repositoryName,
                                                                                                                              schemaName,
                                                                                                                              controlMapper.getSchemaVersion()),
                                                       this.getClass().getName(),
                                                       methodName);
                }
                else if (metadataCollectionId == null)
                {
                    metadataCollectionId = controlMapper.getLocalMetadataCollectionGUID();
                }
                else if (! metadataCollectionId.equals(controlMapper.getLocalMetadataCollectionGUID()))
                {
                    throw new RepositoryErrorException(PostgresErrorCode.CONTROL_MC_ID_MISMATCH.getMessageDefinition(repositoryName,
                                                                                                                     schemaName,
                                                                                                                     controlMapper.getLocalMetadataCollectionGUID(),
                                                                                                                     metadataCollectionId),
                                                       this.getClass().getName(),
                                                       methodName);
                }
            }
        }
        catch (RepositoryErrorException error)
        {
            throw error;
        }
        catch (Exception error)
        {
            logExceptionRecord(methodName, PostgresAuditCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                       error.getClass().getName(),
                                                                                                       methodName,
                                                                                                       error.getMessage()),
                               error);

            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           error.getClass().getName(),
                                                                                                           methodName,
                                                                                                           error.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               error);
        }
    }


    /**
     * Check that the tables for the repository are defined.
     *
     * @param schemaName name of the schema
     * @throws RepositoryErrorException problem with the DDL
     */
    private void loadDDL(JDBCResourceConnector jdbcResourceConnector,
                         String                schemaName) throws RepositoryErrorException
    {
        final String methodName = "loadDDL";

        logRecord(methodName, PostgresAuditCode.CONFIRMING_REPOSITORY_SCHEMA.getMessageDefinition(repositoryName, schemaName));

        /*
         * The connection is returned to the pool when this block exits.  Because the connector runs with auto-commit
         * disabled, the pool rolls back any transaction the DDL statements left open if the commit below is not
         * reached.
         */
        try (java.sql.Connection jdbcConnection = jdbcResourceConnector.getDataSource().getConnection())
        {
            PostgreSQLSchemaDDL postgreSQLSchemaDDL = new PostgreSQLSchemaDDL(schemaName,
                                                                              repositoryName,
                                                                              RepositoryTable.getTables());
            jdbcResourceConnector.addDatabaseDefinitions(jdbcConnection, postgreSQLSchemaDDL.getDDLStatements());

            this.createTypeNameIndexes(jdbcResourceConnector, jdbcConnection, schemaName);
            this.createLookupIndexes(jdbcResourceConnector, jdbcConnection, schemaName);
            this.createCurrentVersionIndexes(jdbcResourceConnector, jdbcConnection, schemaName);
            this.createChangeTimeIndexes(jdbcResourceConnector, jdbcConnection, schemaName);

            jdbcConnection.commit();
        }
        catch (Exception error)
        {
            logExceptionRecord(methodName, PostgresAuditCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                       error.getClass().getName(),
                                                                                                       methodName,
                                                                                                       error.getMessage()),
                               error);

            throw new RepositoryErrorException(PostgresErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(repositoryName,
                                                                                                           error.getClass().getName(),
                                                                                                           methodName,
                                                                                                           error.getMessage()),
                                               this.getClass().getName(),
                                               methodName,
                                               error);
        }
    }




    /**
     * Index the type_name column of the instance tables.
     * <br><br>
     * The column holds each instance's supertype chain as ":Type:Super:Super:", and the searches that match a
     * type against it use "like '%:Type:%'", which no ordinary index can serve - so this is not for them.  It is
     * for the "select distinct type_name" that verifyStoredTypeHierarchy() issues over each instance table at
     * every server start: with an index PostgreSQL can answer it by walking the index rather than the table, and
     * the number of distinct chains is the number of types in use rather than the number of instances.
     * <br><br>
     * These are separate statements rather than part of the table definitions because the schema DDL generator
     * describes columns and constraints only.  "if not exists" makes them safe to reissue at every start, which
     * is also how they reach a repository created before this index existed.
     *
     * @param jdbcResourceConnector connector to the database
     * @param jdbcConnection connection to use
     * @param schemaName name of the schema holding the tables
     * @throws PropertyServerException problem issuing the statement
     */
    private void createTypeNameIndexes(JDBCResourceConnector jdbcResourceConnector,
                                       java.sql.Connection   jdbcConnection,
                                       String                schemaName) throws PropertyServerException
    {
        for (RepositoryTable repositoryTable : new RepositoryTable[]{RepositoryTable.ENTITY,
                                                                      RepositoryTable.RELATIONSHIP,
                                                                      RepositoryTable.CLASSIFICATION})
        {
            jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                  "create index if not exists " +
                                                          repositoryTable.getTableName() + "_" +
                                                          RepositoryColumn.TYPE_NAME.getColumnName() + "_idx on " +
                                                          repositoryTable.getTableName(schemaName) +
                                                          " (" + RepositoryColumn.TYPE_NAME.getColumnName() + ");");
        }
    }


    /**
     * Index the columns that the most frequent queries look up by value, so that they do not scan whole tables.
     * <ul>
     *     <li>property_value in each of the attribute value tables - searches for an exact property value, such as
     *     the lookup of an element by its qualified name, find the matching attribute rows through it and then the
     *     instances by their primary key.  It is a hash index because a btree index entry cannot exceed about 2.7KB
     *     and some property values (descriptions, for example) are longer.  A hash index has no length limit and
     *     serves the equality comparisons these searches make; it does not help "like" or regular expression
     *     searches.</li>
     *     <li>(end_1_guid, version_end_time) and (end_2_guid, version_end_time) in the relationship table -
     *     retrieving the relationships of an entity ("end_1_guid = ? or end_2_guid = ?") combines the two indexes.
     *     The version_end_time column means a request for the current relationships ("version_end_time is null")
     *     reads only the current versions, rather than every version of every relationship the entity has ever
     *     had - which matters for an entity at the hub of relationships that are updated often.  A request for an
     *     earlier point in time uses the same indexes, filtering on version_end_time within them.  These replace
     *     the single column end_1_guid and end_2_guid indexes, which are dropped.</li>
     * </ul>
     * Measured on a copy of a quickstart repository (500,000 entities, 2.2 million entity attribute values): an
     * exact-value lookup went from 229 ms to 0.1 ms and a relationships-of-an-entity lookup from 20 ms to 0.1 ms.
     * Adding version_end_time to the end indexes, measured on a later copy (1 million relationship rows): the
     * current relationships of an entity with 15,812 relationship rows, 102 of them current, went from 9.9 ms
     * (4,347 buffers) to 0.25 ms (39 buffers).  A request for an earlier point in time reads about 3% more
     * buffers than with the single column indexes.
     * <br><br>
     * As with the type name indexes, "if not exists" makes these safe to reissue at every start, and is how they
     * reach a repository created before they existed.  Building them on an existing repository blocks writes to
     * the table while it runs, once: about 45 seconds for 2.2 million entity attribute values.  "create index
     * concurrently" would avoid that, but PostgreSQL does not allow it inside a transaction, and these statements
     * run in one.  A database administrator can build them concurrently beforehand under the same names, and
     * these statements then do nothing.
     *
     * @param jdbcResourceConnector connector to the database
     * @param jdbcConnection connection to use
     * @param schemaName name of the schema holding the tables
     * @throws PropertyServerException problem issuing the statement
     */
    private void createLookupIndexes(JDBCResourceConnector jdbcResourceConnector,
                                     java.sql.Connection   jdbcConnection,
                                     String                schemaName) throws PropertyServerException
    {
        for (RepositoryTable repositoryTable : new RepositoryTable[]{RepositoryTable.ENTITY_ATTRIBUTE_VALUE,
                                                                      RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE,
                                                                      RepositoryTable.RELATIONSHIP_ATTRIBUTE_VALUE})
        {
            jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                  "create index if not exists " +
                                                          repositoryTable.getTableName() + "_" +
                                                          RepositoryColumn.PROPERTY_VALUE.getColumnName() + "_hash on " +
                                                          repositoryTable.getTableName(schemaName) +
                                                          " using hash (" + RepositoryColumn.PROPERTY_VALUE.getColumnName() + ");");
        }

        for (RepositoryColumn endColumn : new RepositoryColumn[]{RepositoryColumn.END_1_GUID, RepositoryColumn.END_2_GUID})
        {
            jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                  "create index if not exists " +
                                                          RepositoryTable.RELATIONSHIP.getTableName() + "_" +
                                                          endColumn.getColumnName() + "_version_end_time_idx on " +
                                                          RepositoryTable.RELATIONSHIP.getTableName(schemaName) +
                                                          " (" + endColumn.getColumnName() + ", " +
                                                          RepositoryColumn.VERSION_END_TIME.getColumnName() + ");");

            /*
             * The single column index this replaces.  Indexes live in their table's schema, so the name is
             * qualified with it.
             */
            jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                  "drop index if exists " + schemaName + "." +
                                                          RepositoryTable.RELATIONSHIP.getTableName() + "_" +
                                                          endColumn.getColumnName() + "_idx;");
        }
    }


    /**
     * Index the current version of each entity and classification.
     * <br><br>
     * Reading an instance by its unique identifier asks for "instance_guid = ? and version_end_time is null".
     * The primary key finds the rows for the unique identifier, but finds every version, and each one has to be
     * read from the table to check its version_end_time.  That is cheap for an element with a handful of
     * versions, but an element that is updated on every refresh of a connector (a popularity profile,
     * a contribution record, a catalog target) collects thousands of versions, and reading it reads them all.
     * These partial indexes hold only the current version of each instance, so the read goes straight to it.
     * <br><br>
     * Measured on a copy of a quickstart repository (1.8 million entity rows, 1.8 million classification rows):
     * reading a contribution record with 238,795 versions went from 131 ms (69,243 buffers) to 0.05 ms
     * (4 buffers), and the classifications of an entity with 9,426 classification versions from 21 ms to 0.1 ms.
     * Each index took under a second to build.  A read for an earlier point in time still uses the primary key,
     * so is unchanged.
     * <br><br>
     * They are deliberately not unique.  Exactly one current version per instance is how the repository is meant
     * to be, but if an existing repository breaks that rule, a unique index would fail to build, and the server
     * would fail to start.
     * <br><br>
     * The relationship table needs no such index: its end indexes include version_end_time (see
     * createLookupIndexes) and the relationships read by unique identifier are few.
     *
     * @param jdbcResourceConnector connector to the database
     * @param jdbcConnection connection to use
     * @param schemaName name of the schema holding the tables
     * @throws PropertyServerException problem issuing the statement
     */
    private void createCurrentVersionIndexes(JDBCResourceConnector jdbcResourceConnector,
                                             java.sql.Connection   jdbcConnection,
                                             String                schemaName) throws PropertyServerException
    {
        jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                              "create index if not exists " +
                                                      RepositoryTable.ENTITY.getTableName() + "_current_" +
                                                      RepositoryColumn.INSTANCE_GUID.getColumnName() + "_idx on " +
                                                      RepositoryTable.ENTITY.getTableName(schemaName) +
                                                      " (" + RepositoryColumn.INSTANCE_GUID.getColumnName() + ") where " +
                                                      RepositoryColumn.VERSION_END_TIME.getColumnName() + " is null;");

        jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                              "create index if not exists " +
                                                      RepositoryTable.CLASSIFICATION.getTableName() + "_current_" +
                                                      RepositoryColumn.INSTANCE_GUID.getColumnName() + "_idx on " +
                                                      RepositoryTable.CLASSIFICATION.getTableName(schemaName) +
                                                      " (" + RepositoryColumn.INSTANCE_GUID.getColumnName() + ", " +
                                                      RepositoryColumn.CLASSIFICATION_NAME.getColumnName() + ") where " +
                                                      RepositoryColumn.VERSION_END_TIME.getColumnName() + " is null;");
    }


    /**
     * The change feed (getInstanceChanges) asks each instance table for the versions that became current in a
     * period of time: "version_start_time >= ? and version_start_time < ?".  Without an index on that column
     * every request reads every version of every instance.  These indexes let it read only the versions made in
     * the period, in the order the feed returns them.
     *
     * @param jdbcResourceConnector connector to the database
     * @param jdbcConnection connection to use
     * @param schemaName name of the schema holding the tables
     * @throws PropertyServerException problem issuing the statement
     */
    private void createChangeTimeIndexes(JDBCResourceConnector jdbcResourceConnector,
                                         java.sql.Connection   jdbcConnection,
                                         String                schemaName) throws PropertyServerException
    {
        for (RepositoryTable table : new RepositoryTable[]{RepositoryTable.ENTITY, RepositoryTable.RELATIONSHIP, RepositoryTable.CLASSIFICATION})
        {
            jdbcResourceConnector.issueSQLCommand(jdbcConnection,
                                                  "create index if not exists " +
                                                          table.getTableName() + "_" +
                                                          RepositoryColumn.VERSION_START_TIME.getColumnName() + "_idx on " +
                                                          table.getTableName(schemaName) +
                                                          " (" + RepositoryColumn.VERSION_START_TIME.getColumnName() + ");");
        }
    }


    /**
     * Extract the value for repository mode from the configuration properties and return a boolean to indicate
     * id the repository is in read-only mode.
     *
     * @return boolean (true=read-only)
     */
    private boolean getRepositoryMode()
    {
        final String methodName = "getRepositoryMode";

        String repositoryMode = super.getStringConfigurationProperty(PostgresConfigurationProperty.REPOSITORY_MODE.getName(),
                                                                     connectionBean.getConfigurationProperties());

        if ("readOnly".equals(repositoryMode))
        {
            repositoryMode = "read-only";
        }
        else
        {
            repositoryMode = "read-write";
        }

        logRecord(methodName, PostgresAuditCode.REPOSITORY_MODE.getMessageDefinition(repositoryName, repositoryMode));

        return "read-only".equals(repositoryMode);
    }


    /**
     * Return the defaultAsOfTime setting from the configuration property (default is null).
     *
     * @return date or null
     * @throws InvalidParameterException badly formatted date
     */
    private Date getDefaultAsOfTime() throws InvalidParameterException
    {
        final String methodName = "getDefaultAsOfTime";

        Date defaultAsOfTime = super.getDateConfigurationProperty(PostgresConfigurationProperty.REPOSITORY_MODE.getName(),
                                                                  connectionBean.getConfigurationProperties());

        if (defaultAsOfTime == null)
        {
            logRecord(methodName, PostgresAuditCode.DEFAULT_AS_OF_TIME.getMessageDefinition(repositoryName, "'null'"));
        }
        else
        {
            logRecord(methodName, PostgresAuditCode.DEFAULT_AS_OF_TIME.getMessageDefinition(repositoryName, defaultAsOfTime.toString()));
        }

        return defaultAsOfTime;
    }


    /**
     * Free up any resources held since the connector is no longer needed.
     *
     * @throws ConnectorCheckedException the connector detected a problem.
     */
    @Override
    public void disconnect() throws ConnectorCheckedException
    {
        if (jdbcResourceConnector != null)
        {
            jdbcResourceConnector.disconnect();
        }
    }
}