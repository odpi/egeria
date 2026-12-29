/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.jdbc;

import org.odpi.openmetadata.adapters.connectors.controls.DuckDBDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.controls.MSSQLDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.controls.OracleDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.controls.PostgresDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.integration.jdbc.ffdc.JDBCIntegrationConnectorAuditCode;
import org.odpi.openmetadata.adapters.connectors.integration.jdbc.transfer.JdbcMetadata;
import org.odpi.openmetadata.adapters.connectors.integration.jdbc.transfer.customization.TransferCustomizations;
import org.odpi.openmetadata.adapters.connectors.integration.jdbc.transfer.model.JdbcColumn;
import org.odpi.openmetadata.adapters.connectors.integration.jdbc.transfer.model.JdbcForeignKey;
import org.odpi.openmetadata.adapters.connectors.integration.jdbc.transfer.model.JdbcPrimaryKey;
import org.odpi.openmetadata.adapters.connectors.integration.jdbc.transfer.model.JdbcSchema;
import org.odpi.openmetadata.adapters.connectors.integration.jdbc.transfer.model.JdbcTable;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.AuditLoggingBase;
import org.odpi.openmetadata.frameworks.integration.context.CatalogTargetContext;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.SchemaAttributeClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.SchemaTypeClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.RelatedMetadataElementSummary;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ClassificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.AssetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.databases.DatabaseProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.databases.DeployedDatabaseSchemaProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.AttributeForSchemaProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.ForeignKeyProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.NativeDataTypeMapper;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.NestedSchemaAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.PrimaryKeyProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.TypeEmbeddedAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.databases.RelationalColumnProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.databases.RelationalDBSchemaTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.databases.RelationalTableProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.MakeAnchorOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.odpi.openmetadata.frameworks.openmetadata.search.GetOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * RelationalDatabaseCataloguer walks a single relational database via JDBC and synchronizes its schemas, tables,
 * views, columns, primary keys and foreign keys with open metadata.
 * <br><br>
 * Every element (schema/table/view/column) is created or updated by looking it up directly by its deterministic
 * qualified name at the point it is written, rather than by diffing against a list of children fetched once at the
 * start of the pass. This means a failed or stale read can never be mistaken for "this element does not exist yet",
 * which is what previously caused elements (in particular columns) to be recreated - and rejected as duplicates - on
 * every refresh.
 */
class RelationalDatabaseCataloguer extends AuditLoggingBase
{
    private static final String JDBC_CATALOG_KEY    = "jdbc.catalog";
    private static final String JDBC_SCHEMA_KEY      = "jdbc.schema";
    private static final String JDBC_TABLE_KEY       = "jdbc.table";
    private static final String JDBC_COLUMN_KEY      = "jdbc.column";

    /*
     * Size reported by Microsoft SQL Server for nvarchar(max).  Other databases use larger numbers for "no limit".
     */
    private static final int UNLIMITED_COLUMN_SIZE = 1073741823;
    private static final String JDBC_TABLE_TYPE_KEY  = "jdbc.tableType";

    private static final String[] TABLE_TYPES = {"TABLE", "FOREIGN TABLE"};
    private static final String[] VIEW_TYPES  = {"VIEW", "MATERIALIZED VIEW"};

    private static final String MSSQL_PRODUCT_NAME = "Microsoft SQL Server";

    /*
     * These Microsoft SQL Server schemas describe the server itself.  Between them they have hundreds of views in
     * every database.
     */
    private static final Set<String> MSSQL_SYSTEM_SCHEMAS = Set.of("sys", "INFORMATION_SCHEMA");

    /*
     * Microsoft SQL Server creates these schemas in every database.  They are nearly always empty, but there is
     * nothing to stop someone from creating a table in one.
     */
    private static final Set<String> MSSQL_BUILT_IN_SCHEMAS = Set.of("guest",
                                                                     "db_accessadmin",
                                                                     "db_backupoperator",
                                                                     "db_datareader",
                                                                     "db_datawriter",
                                                                     "db_ddladmin",
                                                                     "db_denydatareader",
                                                                     "db_denydatawriter",
                                                                     "db_owner",
                                                                     "db_securityadmin");

    private final JdbcMetadata           jdbcMetadata;
    private final TransferCustomizations transferCustomizations;
    private final String                 catalogName;
    private final String                 connectorName;

    /**
     * The qualified name every table and column name below is built from: the database's when a whole database
     * is being catalogued, or the schema asset's own when a single schema is the catalog target.  A schema asset
     * created from a content pack template does not have the database's qualified name as its prefix, so the two
     * cases cannot share one formula.
     */
    private String rootQualifiedName;

    /**
     * The one schema being catalogued, as the database names it, or null when the whole database is.
     */
    private String scopedSchemaName;

    /*
     * The technology type given to each schema catalogued below the database - see
     * getSchemaDeployedImplementationType.
     */
    private String schemaDeployedImplementationType = DeployedImplementationType.JDBC_RELATIONAL_DATABASE_SCHEMA.getDeployedImplementationType();

    private final AssetClient           dataAssetClient;
    private final AssetClient           databaseSchemaClient;
    private final SchemaTypeClient      databaseSchemaTypeClient;
    private final SchemaAttributeClient databaseTableClient;
    private final SchemaAttributeClient databaseViewClient;
    private final SchemaAttributeClient databaseColumnClient;


    /**
     * Constructor
     *
     * @param integrationContext context for this connector, used to obtain the open metadata clients
     * @param jdbcMetadata JDBC metadata access for the database being catalogued
     * @param transferCustomizations include/exclude rules extracted from the connector's configuration properties
     * @param catalogName JDBC catalog name (may be null)
     * @param connectorName name of this integration connector
     * @param auditLog logging destination
     */
    RelationalDatabaseCataloguer(CatalogTargetContext    integrationContext,
                                 JdbcMetadata             jdbcMetadata,
                                 TransferCustomizations   transferCustomizations,
                                 String                   catalogName,
                                 String                   connectorName,
                                 AuditLog                 auditLog)
    {
        super(auditLog);

        this.jdbcMetadata           = jdbcMetadata;
        this.transferCustomizations = transferCustomizations;
        this.catalogName            = catalogName;
        this.connectorName          = connectorName;

        this.dataAssetClient         = integrationContext.getAssetClient(OpenMetadataType.DATA_ASSET.typeName);
        this.databaseSchemaClient    = integrationContext.getAssetClient(OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName);
        this.databaseSchemaTypeClient = integrationContext.getSchemaTypeClient(OpenMetadataType.RELATIONAL_DB_SCHEMA_TYPE.typeName);
        this.databaseTableClient     = integrationContext.getSchemaAttributeClient(OpenMetadataType.RELATIONAL_TABLE.typeName);
        this.databaseViewClient      = integrationContext.getSchemaAttributeClient(OpenMetadataType.RELATIONAL_TABLE.typeName);
        this.databaseColumnClient    = integrationContext.getSchemaAttributeClient(OpenMetadataType.RELATIONAL_COLUMN.typeName);
    }


    /**
     * Catalog everything below the database asset: tables/views/columns that sit directly under the database,
     * every schema, and the tables/views/columns nested under each schema, plus all foreign key relationships.
     * Only a table that JDBC reports with no schema sits directly under the database.  Asking JDBC for the tables
     * of a null schema returns the tables of every schema, so without that filter each table would be catalogued
     * twice - once under the database and once under its schema.
     *
     * @param databaseElement the database asset
     */
    void catalogDatabaseContents(OpenMetadataRootElement databaseElement) throws SQLException
    {
        String databaseGUID          = databaseElement.getElementHeader().getGUID();
        String databaseQualifiedName = dataAssetClient.getQualifiedName(databaseElement);

        this.rootQualifiedName = databaseQualifiedName;
        this.scopedSchemaName  = null;

        String databaseDeployedImplementationType = null;

        if (databaseElement.getProperties() instanceof AssetProperties databaseProperties)
        {
            databaseDeployedImplementationType = databaseProperties.getDeployedImplementationType();
        }

        this.schemaDeployedImplementationType = getSchemaDeployedImplementationType(databaseDeployedImplementationType,
                                                                                    jdbcMetadata.getDatabaseProductName());

        catalogTablesAndViews(databaseElement, databaseQualifiedName, databaseGUID, null);
        catalogForeignKeysForTables(databaseElement, null);

        List<JdbcSchema>              jdbcSchemas = jdbcMetadata.getSchemas(catalogName, null);
        List<OpenMetadataRootElement> schemas     = catalogSchemas(jdbcSchemas, databaseQualifiedName, databaseGUID);

        for (OpenMetadataRootElement schema : schemas)
        {
            String schemaDisplayName = databaseSchemaClient.getDisplayName(schema);

            if (! transferCustomizations.shouldTransferSchema(schemaDisplayName))
            {
                continue;
            }

            String schemaGUID          = schema.getElementHeader().getGUID();
            String schemaQualifiedName = databaseSchemaClient.getQualifiedName(schema);

            catalogTablesAndViews(databaseElement, schemaQualifiedName, schemaGUID, schemaDisplayName);
            catalogForeignKeysForTables(databaseElement, schemaDisplayName);
        }
    }


    /**
     * Catalog the tables, views and columns of a single schema, when that schema - rather than a whole database -
     * is the catalog target.
     * <br><br>
     * The schema asset already exists: it is the catalog target, created by an operator running
     * create-&lt;vendor&gt;-schema or discovered by an earlier database level refresh.  So this does not create it,
     * and - unlike a database level refresh - it does not delete sibling schemas that JDBC no longer reports,
     * because it was never asked to look at them and their absence from this run says nothing about them.
     * <br><br>
     * Everything catalogued anchors to the schema asset rather than to a database asset, since a schema attached
     * on its own has no database asset above it to anchor to.
     *
     * @param schemaElement the database schema asset
     * @param jdbcSchemaName the schema's name as the database knows it
     */
    void catalogSchemaContents(OpenMetadataRootElement schemaElement,
                               String                  jdbcSchemaName) throws SQLException
    {
        String schemaGUID          = schemaElement.getElementHeader().getGUID();
        String schemaQualifiedName = databaseSchemaClient.getQualifiedName(schemaElement);

        this.rootQualifiedName = schemaQualifiedName;
        this.scopedSchemaName  = jdbcSchemaName;

        catalogTablesAndViews(schemaElement, schemaQualifiedName, schemaGUID, jdbcSchemaName);
        catalogForeignKeysForTables(schemaElement, jdbcSchemaName);
    }


    /* ==================================================================================================
     * Schemas
     * ================================================================================================== */

    /**
     * Create or update every schema returned by JDBC, delete any schema that is no longer present, and return the
     * resulting (current) list of schemas so the caller can process their contents.  System schemas that are skipped
     * by default are not created, updated or deleted.
     *
     * @param jdbcSchemas schemas as read from JDBC
     * @param databaseQualifiedName qualified name of the database
     * @param databaseGUID guid of the database
     * @return current list of schema assets
     */
    private List<OpenMetadataRootElement> catalogSchemas(List<JdbcSchema> jdbcSchemas,
                                                         String           databaseQualifiedName,
                                                         String           databaseGUID) throws SQLException
    {
        Set<String> processedQualifiedNames = new HashSet<>();
        Set<String> skippedQualifiedNames   = new HashSet<>();

        for (JdbcSchema jdbcSchema : jdbcSchemas)
        {
            if (isSkippedSystemSchema(jdbcSchema.getTableSchem(), jdbcMetadata, catalogName, transferCustomizations))
            {
                skippedQualifiedNames.add(databaseQualifiedName + "::" + jdbcSchema.getTableSchem());
                continue;
            }

            if (! transferCustomizations.shouldTransferSchema(jdbcSchema.getTableSchem()))
            {
                continue;
            }

            String qualifiedName = databaseQualifiedName + "::" + jdbcSchema.getTableSchem();
            processedQualifiedNames.add(qualifiedName);

            getOrCreateSchema(jdbcSchema, databaseGUID, qualifiedName);
        }

        return deleteStaleSchemasAndReturnRemaining(databaseGUID, processedQualifiedNames, skippedQualifiedNames);
    }


    /**
     * Determine whether a schema is one of the database's own that is skipped because the configuration does not
     * ask for it.  Only Microsoft SQL Server has these.
     *
     * @param schemaName name of the schema
     * @param jdbcMetadata JDBC metadata access for the database being catalogued
     * @param catalogName JDBC catalog name (may be null)
     * @param transferCustomizations include/exclude rules
     * @return true if the schema should be left alone
     * @throws SQLException problem reading from the database
     */
    static boolean isSkippedSystemSchema(String                 schemaName,
                                         JdbcMetadata           jdbcMetadata,
                                         String                 catalogName,
                                         TransferCustomizations transferCustomizations) throws SQLException
    {
        if ((schemaName == null) || (! transferCustomizations.isSchemaUnspecified(schemaName)))
        {
            return false;
        }

        String databaseProductName = jdbcMetadata.getDatabaseProductName();

        if ((databaseProductName == null) || (! MSSQL_PRODUCT_NAME.equalsIgnoreCase(databaseProductName.trim())))
        {
            return false;
        }

        if (MSSQL_SYSTEM_SCHEMAS.contains(schemaName))
        {
            return true;
        }

        return (MSSQL_BUILT_IN_SCHEMAS.contains(schemaName))
                && (tablesInSchema(jdbcMetadata.getTables(catalogName, schemaName, null, TABLE_TYPES), schemaName).isEmpty())
                && (tablesInSchema(jdbcMetadata.getTables(catalogName, schemaName, null, VIEW_TYPES), schemaName).isEmpty());
    }


    /**
     * Look up a schema by its deterministic qualified name and either update it (if found) or create it.
     */
    private void getOrCreateSchema(JdbcSchema jdbcSchema, String databaseGUID, String qualifiedName)
    {
        final String methodName = "getOrCreateSchema";

        DeployedDatabaseSchemaProperties schemaProperties = buildSchemaProperties(jdbcSchema, qualifiedName);

        try
        {
            OpenMetadataRootElement existingSchema = databaseSchemaClient.getAssetByUniqueName(qualifiedName,
                                                                                                OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                                withoutRelationships(databaseSchemaClient.getGetOptions()));

            if (existingSchema != null)
            {
                /*
                 * The update replaces every property, so a technology type that someone else gave the schema is
                 * carried over rather than replaced by the one worked out here.
                 */
                if ((existingSchema.getProperties() instanceof AssetProperties existingProperties)
                            && (existingProperties.getDeployedImplementationType() != null))
                {
                    schemaProperties.setDeployedImplementationType(existingProperties.getDeployedImplementationType());
                }

                databaseSchemaClient.updateAsset(existingSchema.getElementHeader().getGUID(),
                                                 databaseSchemaClient.getUpdateOptions(false),
                                                 schemaProperties);
            }
            else
            {
                NewElementOptions newElementOptions = new NewElementOptions(databaseSchemaClient.getMetadataSourceOptions());

                newElementOptions.setAnchorGUID(databaseGUID);
                newElementOptions.setIsOwnAnchor(false);
                newElementOptions.setParentGUID(databaseGUID);
                newElementOptions.setParentAtEnd1(false);
                newElementOptions.setParentRelationshipTypeName(OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName);

                databaseSchemaClient.createAsset(newElementOptions, null, schemaProperties, null);
            }

            logRecord(methodName, JDBCIntegrationConnectorAuditCode.TRANSFER_COMPLETE_FOR_DB_OBJECT.getMessageDefinition("schema " + qualifiedName));
        }
        catch (InvalidParameterException | PropertyServerException | UserNotAuthorizedException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_WRITING_OMAS.getMessageDefinition(e.getClass().getName(), methodName, e.getMessage()),
                               e);
        }
    }


    /**
     * Return the technology type for the schemas of a database.
     * <br><br>
     * A schema catalogued without one is reported by every service that works out what to do with an asset from
     * its technology type - the data sharing hub manager logs NO_TECHNOLOGY_TYPE for each of them, for example.
     * The schema's type follows its database's: a PostgreSQL Relational Database holds PostgreSQL Relational
     * Database Schemas.  A database whose type is not one of the known ones - this connector gives the databases
     * it creates the JDBC driver's product name - is matched on the product name instead, and anything else is a
     * JDBC Relational Database Schema.
     *
     * @param databaseDeployedImplementationType technology type of the database - may be null
     * @param databaseProductName product name reported by the JDBC driver - may be null
     * @return technology type for the database's schemas
     */
    static String getSchemaDeployedImplementationType(String databaseDeployedImplementationType,
                                                      String databaseProductName)
    {
        String[][] databaseToSchemaTypes = {
                {PostgresDeployedImplementationType.POSTGRESQL_DATABASE.getDeployedImplementationType(),
                        PostgresDeployedImplementationType.POSTGRESQL_DATABASE_SCHEMA.getDeployedImplementationType(), "PostgreSQL"},
                {OracleDeployedImplementationType.ORACLE_DATABASE.getDeployedImplementationType(),
                        OracleDeployedImplementationType.ORACLE_DATABASE_SCHEMA.getDeployedImplementationType(), "Oracle"},
                {MSSQLDeployedImplementationType.MSSQL_DATABASE.getDeployedImplementationType(),
                        MSSQLDeployedImplementationType.MSSQL_DATABASE_SCHEMA.getDeployedImplementationType(), MSSQL_PRODUCT_NAME},
                {DuckDBDeployedImplementationType.DUCKDB_DATABASE.getDeployedImplementationType(),
                        DuckDBDeployedImplementationType.DUCKDB_DATABASE_SCHEMA.getDeployedImplementationType(), "DuckDB"}};

        for (String[] databaseToSchemaType : databaseToSchemaTypes)
        {
            if (databaseToSchemaType[0].equals(databaseDeployedImplementationType))
            {
                return databaseToSchemaType[1];
            }
        }

        if (databaseProductName != null)
        {
            for (String[] databaseToSchemaType : databaseToSchemaTypes)
            {
                if (databaseToSchemaType[2].equalsIgnoreCase(databaseProductName.trim()))
                {
                    return databaseToSchemaType[1];
                }
            }
        }

        return DeployedImplementationType.JDBC_RELATIONAL_DATABASE_SCHEMA.getDeployedImplementationType();
    }


    private DeployedDatabaseSchemaProperties buildSchemaProperties(JdbcSchema jdbcSchema, String qualifiedName)
    {
        Map<String, String> additionalProperties = new HashMap<>();
        additionalProperties.put(JDBC_CATALOG_KEY, jdbcSchema.getTableCatalog());
        additionalProperties.put(JDBC_SCHEMA_KEY, jdbcSchema.getTableSchem());

        DeployedDatabaseSchemaProperties properties = new DeployedDatabaseSchemaProperties();
        properties.setDisplayName(jdbcSchema.getTableSchem());
        properties.setQualifiedName(qualifiedName);
        properties.setDeployedImplementationType(schemaDeployedImplementationType);
        properties.setAdditionalProperties(additionalProperties);

        return properties;
    }


    /**
     * Delete any existing schema whose qualified name was not among those just catalogued, and return the schemas
     * that remain (both updated and newly created).  A skipped system schema may have been catalogued by an earlier
     * release.  It is still in the database, so it is not stale; it is neither deleted nor returned.
     */
    private List<OpenMetadataRootElement> deleteStaleSchemasAndReturnRemaining(String      databaseGUID,
                                                                               Set<String> currentQualifiedNames,
                                                                               Set<String> skippedQualifiedNames)
    {
        final String methodName = "deleteStaleSchemas";

        List<OpenMetadataRootElement> remaining = new ArrayList<>();

        try
        {
            List<OpenMetadataRootElement> existingSchemas = databaseSchemaClient.getSupportedDataSets(databaseGUID, withoutRelationships(databaseSchemaClient.getQueryOptions()));

            if (existingSchemas != null)
            {
                for (OpenMetadataRootElement existingSchema : existingSchemas)
                {
                    String existingQualifiedName = databaseSchemaClient.getQualifiedName(existingSchema);

                    if (currentQualifiedNames.contains(existingQualifiedName))
                    {
                        remaining.add(existingSchema);
                    }
                    else if (! skippedQualifiedNames.contains(existingQualifiedName))
                    {
                        deleteSchema(existingSchema);
                    }
                }
            }
        }
        catch (InvalidParameterException | PropertyServerException | UserNotAuthorizedException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_READING_OMAS.getMessageDefinition(methodName, e.getMessage()),
                               e);
        }

        return remaining;
    }


    private void deleteSchema(OpenMetadataRootElement schemaElement)
    {
        final String methodName          = "deleteSchema";
        String       schemaGUID          = schemaElement.getElementHeader().getGUID();
        String       schemaQualifiedName = databaseSchemaClient.getQualifiedName(schemaElement);

        try
        {
            databaseSchemaClient.deleteAsset(schemaGUID, databaseSchemaClient.getDeleteOptions(true));
        }
        catch (InvalidParameterException | UserNotAuthorizedException | PropertyServerException e)
        {
            logRecord(methodName,
                      JDBCIntegrationConnectorAuditCode.EXCEPTION_WHEN_REMOVING_ELEMENT_IN_OMAS.getMessageDefinition(schemaGUID, schemaQualifiedName));
        }
    }


    /* ==================================================================================================
     * Tables and views
     * ================================================================================================== */

    /**
     * Create or update every table and view found directly under the given parent (a database or a schema), catalog
     * the columns of each table and view, and delete any table/view that is no longer present.  A view's columns
     * are catalogued the same way a table's are, except that both the view itself and each of its columns also
     * receive the CalculatedValue classification, since a view's data is not physically stored - it is calculated/
     * derived from its underlying query every time it is read.
     *
     * @param anchorAsset the database asset (tables and views always anchor to the database, even when nested under a schema)
     * @param parentQualifiedName qualified name of the parent (database or schema)
     * @param parentGUID guid of the parent (database or schema)
     * @param jdbcSchemaName schema name to pass to JDBC, or null when cataloguing tables/views directly under the
     *                       database - which are only those that JDBC reports with no schema
     */
    private void catalogTablesAndViews(OpenMetadataRootElement anchorAsset,
                                       String                   parentQualifiedName,
                                       String                   parentGUID,
                                       String                   jdbcSchemaName) throws SQLException
    {
        String schemaTypeGUID = resolveSchemaTypeGUID(parentGUID, anchorAsset);

        if (schemaTypeGUID == null)
        {
            return;
        }

        Set<String> processedQualifiedNames = new HashSet<>();

        for (JdbcTable jdbcTable : tablesInSchema(jdbcMetadata.getTables(catalogName, jdbcSchemaName, null, TABLE_TYPES), jdbcSchemaName))
        {
            if (! transferCustomizations.shouldTransferTable(jdbcTable.getTableName()))
            {
                continue;
            }

            String qualifiedName = parentQualifiedName + "::" + jdbcTable.getTableName();
            processedQualifiedNames.add(qualifiedName);

            String tableGUID = getOrCreateTable(jdbcTable, anchorAsset, schemaTypeGUID, qualifiedName);

            if (tableGUID != null)
            {
                catalogColumns(anchorAsset, tableGUID, qualifiedName, jdbcTable.getTableName(), jdbcSchemaName, false);
            }
        }

        for (JdbcTable jdbcView : tablesInSchema(jdbcMetadata.getTables(catalogName, jdbcSchemaName, null, VIEW_TYPES), jdbcSchemaName))
        {
            if (! transferCustomizations.shouldTransferView(jdbcView.getTableName()))
            {
                continue;
            }

            String qualifiedName = parentQualifiedName + "::" + jdbcView.getTableName();
            processedQualifiedNames.add(qualifiedName);

            String viewGUID = getOrCreateView(jdbcView, anchorAsset, schemaTypeGUID, qualifiedName);

            if (viewGUID != null)
            {
                catalogColumns(anchorAsset, viewGUID, qualifiedName, jdbcView.getTableName(), jdbcSchemaName, true);
            }
        }

        deleteStaleTablesAndViews(schemaTypeGUID, processedQualifiedNames);
    }


    /**
     * Resolve the schema type that tables and views hang off for the given parent, creating it if the parent does
     * not have one yet.
     */
    private String resolveSchemaTypeGUID(String parentGUID, OpenMetadataRootElement anchorAsset)
    {
        final String methodName = "resolveSchemaTypeGUID";

        try
        {
            OpenMetadataRootElement parentAsset = dataAssetClient.getAssetByGUID(parentGUID,
                                                                                withOnlyRelationship(dataAssetClient.getGetOptions(),
                                                                                                     OpenMetadataType.SCHEMA_RELATIONSHIP.typeName));

            if (parentAsset.getSchemaType() != null)
            {
                return parentAsset.getSchemaType().getRelatedElement().getElementHeader().getGUID();
            }

            if (! (parentAsset.getProperties() instanceof AssetProperties assetProperties))
            {
                return null;
            }

            NewElementOptions newElementOptions = new NewElementOptions(databaseSchemaTypeClient.getMetadataSourceOptions());

            newElementOptions.setAnchorGUID(anchorAsset.getElementHeader().getGUID());
            newElementOptions.setIsOwnAnchor(false);
            newElementOptions.setParentGUID(parentGUID);
            newElementOptions.setParentAtEnd1(true);
            newElementOptions.setParentRelationshipTypeName(OpenMetadataType.SCHEMA_RELATIONSHIP.typeName);

            RelationalDBSchemaTypeProperties schemaTypeProperties = new RelationalDBSchemaTypeProperties();
            schemaTypeProperties.setQualifiedName(assetProperties.getQualifiedName() + "_schemaType");
            schemaTypeProperties.setDisplayName("Schema Type for " + assetProperties.getDisplayName());

            return databaseSchemaTypeClient.createSchemaType(newElementOptions, null, schemaTypeProperties, null);
        }
        catch (InvalidParameterException | PropertyServerException | UserNotAuthorizedException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_WRITING_OMAS.getMessageDefinition(e.getClass().getName(), methodName, e.getMessage()),
                               e);
            return null;
        }
    }


    /**
     * Look up a table by its deterministic qualified name and either update it (if found) or create it.
     *
     * @return the guid of the table, or null if it could not be resolved (in which case its columns are skipped for this refresh)
     */
    private String getOrCreateTable(JdbcTable jdbcTable, OpenMetadataRootElement anchorAsset, String schemaTypeGUID, String qualifiedName)
    {
        RelationalTableProperties tableProperties = buildTableProperties(jdbcTable, qualifiedName);

        ElementLookup lookup = findExistingSchemaAttribute(databaseTableClient, qualifiedName);

        if (lookup.abort)
        {
            return null;
        }

        if (lookup.element != null)
        {
            updateTable(lookup.element.getElementHeader().getGUID(), tableProperties);
            return lookup.element.getElementHeader().getGUID();
        }

        return createTable(anchorAsset, schemaTypeGUID, tableProperties);
    }


    private String createTable(OpenMetadataRootElement anchorAsset, String schemaTypeGUID, RelationalTableProperties tableProperties)
    {
        final String methodName = "createTable";

        try
        {
            NewElementOptions newElementOptions = new NewElementOptions(databaseTableClient.getMetadataSourceOptions());

            newElementOptions.setAnchorGUID(anchorAsset.getElementHeader().getGUID());
            newElementOptions.setIsOwnAnchor(false);
            newElementOptions.setParentGUID(schemaTypeGUID);
            newElementOptions.setParentAtEnd1(true);
            newElementOptions.setParentRelationshipTypeName(OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName);

            AttributeForSchemaProperties attributeForSchemaProperties = new AttributeForSchemaProperties();
            attributeForSchemaProperties.setMaxCardinality(1);
            attributeForSchemaProperties.setMinCardinality(1);

            String tableGUID = databaseTableClient.createSchemaAttribute(newElementOptions, null, tableProperties, attributeForSchemaProperties);
            logRecord(methodName, JDBCIntegrationConnectorAuditCode.TRANSFER_COMPLETE_FOR_DB_OBJECT.getMessageDefinition("table " + tableProperties.getQualifiedName()));
            return tableGUID;
        }
        catch (InvalidParameterException | PropertyServerException | UserNotAuthorizedException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_WRITING_OMAS.getMessageDefinition(e.getClass().getName(), methodName, e.getMessage()),
                               e);
            return null;
        }
    }


    private void updateTable(String tableGUID, RelationalTableProperties tableProperties)
    {
        final String methodName = "updateTable";

        try
        {
            databaseTableClient.updateSchemaAttribute(tableGUID, databaseTableClient.getUpdateOptions(false), tableProperties);
            logRecord(methodName, JDBCIntegrationConnectorAuditCode.TRANSFER_COMPLETE_FOR_DB_OBJECT.getMessageDefinition("table " + tableProperties.getQualifiedName()));
        }
        catch (InvalidParameterException | UserNotAuthorizedException | PropertyServerException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_WRITING_OMAS.getMessageDefinition(e.getClass().getName(), methodName, e.getMessage()),
                               e);
        }
    }


    /**
     * Look up a view by its deterministic qualified name and either update it (if found) or create it.
     *
     * @return guid of the (matched or newly created) view, or null if the lookup was ambiguous or the create failed
     */
    private String getOrCreateView(JdbcTable jdbcView, OpenMetadataRootElement anchorAsset, String schemaTypeGUID, String qualifiedName)
    {
        RelationalTableProperties viewProperties = buildTableProperties(jdbcView, qualifiedName);

        ElementLookup lookup = findExistingSchemaAttribute(databaseViewClient, qualifiedName);

        if (lookup.abort)
        {
            return null;
        }

        if (lookup.element != null)
        {
            updateView(lookup.element.getElementHeader().getGUID(), viewProperties);
            return lookup.element.getElementHeader().getGUID();
        }

        return createView(anchorAsset, schemaTypeGUID, viewProperties);
    }


    private String createView(OpenMetadataRootElement anchorAsset, String schemaTypeGUID, RelationalTableProperties viewProperties)
    {
        final String methodName = "createView";

        try
        {
            NewElementOptions newElementOptions = new NewElementOptions(databaseViewClient.getMetadataSourceOptions());

            newElementOptions.setAnchorGUID(anchorAsset.getElementHeader().getGUID());
            newElementOptions.setIsOwnAnchor(false);
            newElementOptions.setParentGUID(schemaTypeGUID);
            newElementOptions.setParentAtEnd1(true);
            newElementOptions.setParentRelationshipTypeName(OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName);

            AttributeForSchemaProperties attributeForSchemaProperties = new AttributeForSchemaProperties();
            attributeForSchemaProperties.setMaxCardinality(1);
            attributeForSchemaProperties.setMinCardinality(1);

            // The SQL query that distinguishes a view from a table is not currently captured, so the
            // CalculatedValue classification is added with no properties (this matches existing behaviour).
            Map<String, ClassificationProperties> initialClassifications = new HashMap<>();
            initialClassifications.put(OpenMetadataType.CALCULATED_VALUE_CLASSIFICATION.typeName, null);

            String viewGUID = databaseViewClient.createSchemaAttribute(newElementOptions, initialClassifications, viewProperties, attributeForSchemaProperties);
            logRecord(methodName, JDBCIntegrationConnectorAuditCode.TRANSFER_COMPLETE_FOR_DB_OBJECT.getMessageDefinition("view " + viewProperties.getQualifiedName()));
            return viewGUID;
        }
        catch (InvalidParameterException | PropertyServerException | UserNotAuthorizedException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_WRITING_OMAS.getMessageDefinition(e.getClass().getName(), methodName, e.getMessage()),
                               e);
            return null;
        }
    }


    private void updateView(String viewGUID, RelationalTableProperties viewProperties)
    {
        final String methodName = "updateView";

        try
        {
            databaseViewClient.updateSchemaAttribute(viewGUID, databaseViewClient.getUpdateOptions(false), viewProperties);
            logRecord(methodName, JDBCIntegrationConnectorAuditCode.TRANSFER_COMPLETE_FOR_DB_OBJECT.getMessageDefinition("view " + viewProperties.getQualifiedName()));
        }
        catch (InvalidParameterException | UserNotAuthorizedException | PropertyServerException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_WRITING_OMAS.getMessageDefinition(e.getClass().getName(), methodName, e.getMessage()),
                               e);
        }
    }


    /**
     * Tables and views are properties-compatible in this model (a view is a table with an added CalculatedValue
     * classification), so they share the same property-building logic.
     */
    private RelationalTableProperties buildTableProperties(JdbcTable jdbcTable, String qualifiedName)
    {
        Map<String, String> additionalProperties = new HashMap<>();
        additionalProperties.put(JDBC_CATALOG_KEY, jdbcTable.getTableCat());
        additionalProperties.put(JDBC_SCHEMA_KEY, jdbcTable.getTableSchem());
        additionalProperties.put(JDBC_TABLE_KEY, jdbcTable.getTableName());
        additionalProperties.put(JDBC_TABLE_TYPE_KEY, jdbcTable.getTableType());

        RelationalTableProperties properties = new RelationalTableProperties();
        properties.setDisplayName(jdbcTable.getTableName());
        properties.setQualifiedName(qualifiedName);
        properties.setAdditionalProperties(additionalProperties);

        return properties;
    }


    private void deleteStaleTablesAndViews(String schemaTypeGUID, Set<String> currentQualifiedNames)
    {
        final String methodName = "deleteStaleTablesAndViews";

        try
        {
            List<OpenMetadataRootElement> existingElements = databaseTableClient.getAttributesForSchemaType(schemaTypeGUID, withoutRelationships(databaseTableClient.getQueryOptions()));

            if (existingElements != null)
            {
                for (OpenMetadataRootElement existingElement : existingElements)
                {
                    String existingQualifiedName = databaseTableClient.getQualifiedName(existingElement);

                    if (! currentQualifiedNames.contains(existingQualifiedName))
                    {
                        deleteTableOrView(existingElement);
                    }
                }
            }
        }
        catch (InvalidParameterException | PropertyServerException | UserNotAuthorizedException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_READING_OMAS.getMessageDefinition(methodName, e.getMessage()),
                               e);
        }
    }


    private void deleteTableOrView(OpenMetadataRootElement element)
    {
        final String methodName      = "deleteTableOrView";
        String       guid            = element.getElementHeader().getGUID();
        String       qualifiedName   = databaseTableClient.getQualifiedName(element);

        try
        {
            databaseTableClient.deleteSchemaAttribute(guid, databaseTableClient.getDeleteOptions(true));
        }
        catch (InvalidParameterException | UserNotAuthorizedException | PropertyServerException e)
        {
            logRecord(methodName,
                      JDBCIntegrationConnectorAuditCode.EXCEPTION_WHEN_REMOVING_ELEMENT_IN_OMAS.getMessageDefinition(guid, qualifiedName));
        }
    }


    /* ==================================================================================================
     * Columns and primary keys
     * ================================================================================================== */

    /**
     * Create or update every column of a table or view, set/remove primary key classifications, and delete any
     * column that is no longer present.
     *
     * @param isView true when tableGUID/tableQualifiedName/tableName refer to a view rather than a table - each of
     *               its columns is given the CalculatedValue classification at creation time, since its value is
     *               not physically stored, matching the classification already applied to the view itself
     */
    private void catalogColumns(OpenMetadataRootElement anchorAsset,
                                String                   tableGUID,
                                String                   tableQualifiedName,
                                String                   tableName,
                                String                   jdbcSchemaName,
                                boolean                  isView) throws SQLException
    {
        List<JdbcPrimaryKey> jdbcPrimaryKeys = jdbcMetadata.getPrimaryKeys(catalogName, jdbcSchemaName, tableName);

        Set<String> processedQualifiedNames = new HashSet<>();

        for (JdbcColumn jdbcColumn : columnsOfTable(jdbcMetadata.getColumns(catalogName, jdbcSchemaName, tableName, null), jdbcSchemaName, tableName))
        {
            if (! transferCustomizations.shouldTransferColumn(jdbcColumn.getColumnName()))
            {
                continue;
            }

            String qualifiedName = tableQualifiedName + "::" + jdbcColumn.getColumnName();
            processedQualifiedNames.add(qualifiedName);

            getOrCreateColumn(jdbcColumn, anchorAsset, tableGUID, qualifiedName, jdbcPrimaryKeys, isView);
        }

        deleteStaleColumns(tableGUID, processedQualifiedNames);
    }


    /**
     * Look up a column by its deterministic qualified name and either update it (if found) or create it, then
     * synchronize its primary key classification.
     */
    private void getOrCreateColumn(JdbcColumn              jdbcColumn,
                                   OpenMetadataRootElement  anchorAsset,
                                   String                   tableGUID,
                                   String                   qualifiedName,
                                   List<JdbcPrimaryKey>     jdbcPrimaryKeys,
                                   boolean                  isView)
    {
        RelationalColumnProperties columnProperties = buildColumnProperties(jdbcColumn, qualifiedName);

        TypeEmbeddedAttributeProperties dataTypeProperties = buildDataTypeProperties(jdbcColumn);

        ElementLookup lookup = findExistingSchemaAttribute(databaseColumnClient, qualifiedName);

        if (lookup.abort)
        {
            return;
        }

        if (lookup.element != null)
        {
            String columnGUID = lookup.element.getElementHeader().getGUID();

            updateColumn(lookup.element, columnProperties, dataTypeProperties);
            updateOrRemovePrimaryKey(jdbcPrimaryKeys, jdbcColumn, columnGUID, lookup.element.getElementHeader().getPrimaryKey() != null);
        }
        else
        {
            String columnGUID = createColumn(anchorAsset, tableGUID, columnProperties, dataTypeProperties, isView);

            if (columnGUID != null)
            {
                updateOrRemovePrimaryKey(jdbcPrimaryKeys, jdbcColumn, columnGUID, false);
            }
        }
    }


    private String createColumn(OpenMetadataRootElement         anchorAsset,
                                String                          tableGUID,
                                RelationalColumnProperties      columnProperties,
                                TypeEmbeddedAttributeProperties dataTypeProperties,
                                boolean                         isView)
    {
        final String methodName = "createColumn";

        try
        {
            NewElementOptions newElementOptions = new NewElementOptions(databaseColumnClient.getMetadataSourceOptions());

            newElementOptions.setAnchorGUID(anchorAsset.getElementHeader().getGUID());
            newElementOptions.setIsOwnAnchor(false);
            newElementOptions.setParentGUID(tableGUID);
            newElementOptions.setParentAtEnd1(true);
            newElementOptions.setParentRelationshipTypeName(OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName);

            NestedSchemaAttributeProperties nestedSchemaAttributeProperties = new NestedSchemaAttributeProperties();
            nestedSchemaAttributeProperties.setMaxCardinality(1);
            nestedSchemaAttributeProperties.setMinCardinality(1);

            Map<String, ClassificationProperties> initialClassifications = new HashMap<>();

            initialClassifications.put(OpenMetadataType.TYPE_EMBEDDED_ATTRIBUTE_CLASSIFICATION.typeName, dataTypeProperties);

            if (isView)
            {
                // Matches the CalculatedValue classification already applied to the view itself (see createView) -
                // a view's column value is not physically stored, it is calculated/derived every time it is read.
                initialClassifications.put(OpenMetadataType.CALCULATED_VALUE_CLASSIFICATION.typeName, null);
            }

            String columnGUID = databaseColumnClient.createSchemaAttribute(newElementOptions, initialClassifications, columnProperties, nestedSchemaAttributeProperties);
            logRecord(methodName, JDBCIntegrationConnectorAuditCode.TRANSFER_COMPLETE_FOR_DB_OBJECT.getMessageDefinition("column " + columnProperties.getQualifiedName()));
            return columnGUID;
        }
        catch (InvalidParameterException | UserNotAuthorizedException | PropertyServerException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_WRITING_OMAS.getMessageDefinition(e.getClass().getName(), methodName, e.getMessage()),
                               e);
            return null;
        }
    }


    private void updateColumn(OpenMetadataRootElement         column,
                              RelationalColumnProperties      columnProperties,
                              TypeEmbeddedAttributeProperties dataTypeProperties)
    {
        final String methodName = "updateColumn";

        try
        {
            databaseColumnClient.updateSchemaAttribute(column.getElementHeader().getGUID(), databaseColumnClient.getUpdateOptions(false), columnProperties);
            databaseColumnClient.maintainDataType(column.getElementHeader(), dataTypeProperties);
            logRecord(methodName, JDBCIntegrationConnectorAuditCode.TRANSFER_COMPLETE_FOR_DB_OBJECT.getMessageDefinition("column " + columnProperties.getQualifiedName()));
        }
        catch (InvalidParameterException | UserNotAuthorizedException | PropertyServerException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_WRITING_OMAS.getMessageDefinition(e.getClass().getName(), methodName, e.getMessage()),
                               e);
        }
    }


    static RelationalColumnProperties buildColumnProperties(JdbcColumn jdbcColumn, String qualifiedName)
    {
        Map<String, String> additionalProperties = new HashMap<>();
        additionalProperties.put(JDBC_CATALOG_KEY, jdbcColumn.getTableCat());
        additionalProperties.put(JDBC_SCHEMA_KEY, jdbcColumn.getTableSchem());
        additionalProperties.put(JDBC_TABLE_KEY, jdbcColumn.getTableName());
        additionalProperties.put(JDBC_COLUMN_KEY, jdbcColumn.getColumnName());

        RelationalColumnProperties properties = new RelationalColumnProperties();
        properties.setDisplayName(jdbcColumn.getColumnName());
        properties.setQualifiedName(qualifiedName);
        properties.setAdditionalProperties(additionalProperties);

        if ((jdbcColumn.getRemarks() != null) && (! jdbcColumn.getRemarks().isBlank()))
        {
            properties.setDescription(jdbcColumn.getRemarks());
        }

        if (jdbcColumn.getNullable() == DatabaseMetaData.columnNullable)
        {
            properties.setIsNullable(true);
        }
        else if (jdbcColumn.getNullable() == DatabaseMetaData.columnNoNulls)
        {
            properties.setIsNullable(false);
        }

        switch (jdbcColumn.getDataType())
        {
            case Types.CHAR, Types.VARCHAR, Types.LONGVARCHAR, Types.NCHAR, Types.NVARCHAR, Types.LONGNVARCHAR,
                 Types.BINARY, Types.VARBINARY, Types.LONGVARBINARY ->
            {
                /*
                 * Zero means unlimited.  Databases report a column with no limit as either zero or a very large number.
                 */
                boolean isUnlimited = (jdbcColumn.getColumnSize() <= 0) || (jdbcColumn.getColumnSize() >= UNLIMITED_COLUMN_SIZE);

                properties.setLength(isUnlimited ? 0 : jdbcColumn.getColumnSize());
            }
            case Types.NUMERIC, Types.DECIMAL ->
            {
                /*
                 * A number that was declared without a precision has no meaningful number of digits or decimal places.
                 */
                if ((jdbcColumn.getColumnSize() > 0) && (jdbcColumn.getDecimalDigits() >= 0))
                {
                    properties.setLength(jdbcColumn.getColumnSize());
                    properties.setPrecision(jdbcColumn.getDecimalDigits());
                }
            }
            default -> { }
        }

        return properties;
    }


    /**
     * Return the properties that describe the column's data type.  A column of a user-defined type that is based on a
     * built-in type has the data type of the built-in type.
     *
     * @param jdbcColumn description of the column from the database
     * @return classification properties
     */
    static TypeEmbeddedAttributeProperties buildDataTypeProperties(JdbcColumn jdbcColumn)
    {
        int jdbcType = jdbcColumn.getDataType();

        if ((jdbcType == Types.DISTINCT) && (jdbcColumn.getSourceDataType() != 0))
        {
            jdbcType = jdbcColumn.getSourceDataType();
        }

        return NativeDataTypeMapper.getTypeEmbeddedAttributeProperties(NativeDataTypeMapper.getDataTypeFromJDBC(jdbcType,
                                                                                                                jdbcColumn.getTypeName(),
                                                                                                                jdbcColumn.getColumnSize()),
                                                                       jdbcColumn.getTypeName());
    }


    /**
     * Set the primary key classification on a column if JDBC reports one for it, or remove the classification if
     * JDBC no longer reports one but the column previously had it.
     */
    private void updateOrRemovePrimaryKey(List<JdbcPrimaryKey>  jdbcPrimaryKeys,
                                          JdbcColumn             jdbcColumn,
                                          String                 columnGUID,
                                          boolean                hasExistingPrimaryKeyClassification)
    {
        JdbcPrimaryKey matchingPrimaryKey = null;

        for (JdbcPrimaryKey candidate : jdbcPrimaryKeys)
        {
            boolean catalogMatches = (candidate.getTableCat() == null) ? (jdbcColumn.getTableCat() == null) : candidate.getTableCat().equals(jdbcColumn.getTableCat());
            boolean schemaMatches  = (candidate.getTableSchem() == null) ? (jdbcColumn.getTableSchem() == null) : candidate.getTableSchem().equals(jdbcColumn.getTableSchem());

            if (catalogMatches && schemaMatches &&
                        candidate.getTableName().equals(jdbcColumn.getTableName()) &&
                        candidate.getColumnName().equals(jdbcColumn.getColumnName()))
            {
                matchingPrimaryKey = candidate;
                break;
            }
        }

        if (matchingPrimaryKey == null)
        {
            if (hasExistingPrimaryKeyClassification)
            {
                removePrimaryKey(columnGUID);
            }
            return;
        }

        PrimaryKeyProperties primaryKeyProperties = new PrimaryKeyProperties();
        primaryKeyProperties.setDisplayName(matchingPrimaryKey.getPkName());

        setPrimaryKey(columnGUID, primaryKeyProperties);
    }


    private void setPrimaryKey(String columnGUID, PrimaryKeyProperties primaryKeyProperties)
    {
        final String methodName = "setPrimaryKey";

        try
        {
            databaseColumnClient.addPrimaryKeyClassification(columnGUID, primaryKeyProperties, databaseColumnClient.getMetadataSourceOptions());
        }
        catch (UserNotAuthorizedException | InvalidParameterException | PropertyServerException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_WRITING_OMAS.getMessageDefinition(e.getClass().getName(), methodName, e.getMessage()),
                               e);
        }
    }


    private void removePrimaryKey(String columnGUID)
    {
        final String methodName = "removePrimaryKey";

        try
        {
            databaseColumnClient.removePrimaryKeyClassification(columnGUID, databaseColumnClient.getMetadataSourceOptions());
        }
        catch (UserNotAuthorizedException | InvalidParameterException | PropertyServerException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_WRITING_OMAS.getMessageDefinition(e.getClass().getName(), methodName, e.getMessage()),
                               e);
        }
    }


    private void deleteStaleColumns(String tableGUID, Set<String> currentQualifiedNames)
    {
        final String methodName = "deleteStaleColumns";

        try
        {
            List<OpenMetadataRootElement> existingColumns = databaseColumnClient.getNestedSchemaAttributes(tableGUID, withoutRelationships(databaseColumnClient.getQueryOptions()));

            if (existingColumns != null)
            {
                for (OpenMetadataRootElement existingColumn : existingColumns)
                {
                    String existingQualifiedName = databaseColumnClient.getQualifiedName(existingColumn);

                    if (! currentQualifiedNames.contains(existingQualifiedName))
                    {
                        deleteColumn(existingColumn);
                    }
                }
            }
        }
        catch (InvalidParameterException | PropertyServerException | UserNotAuthorizedException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_READING_OMAS.getMessageDefinition(methodName, e.getMessage()),
                               e);
        }
    }


    private void deleteColumn(OpenMetadataRootElement element)
    {
        final String methodName    = "deleteColumn";
        String       guid          = element.getElementHeader().getGUID();
        String       qualifiedName = databaseColumnClient.getQualifiedName(element);

        try
        {
            databaseColumnClient.deleteSchemaAttribute(guid, databaseColumnClient.getDeleteOptions(false));
        }
        catch (InvalidParameterException | UserNotAuthorizedException | PropertyServerException e)
        {
            logRecord(methodName,
                      JDBCIntegrationConnectorAuditCode.EXCEPTION_WHEN_REMOVING_ELEMENT_IN_OMAS.getMessageDefinition(guid, qualifiedName));
        }
    }


    /* ==================================================================================================
     * Foreign keys
     * ================================================================================================== */

    /**
     * Link foreign keys for every table found under the given schema (or directly under the database, when
     * jdbcSchemaName is null). Foreign keys are handled at this level - rather than while cataloguing each table -
     * because a foreign key relationship can span tables in different schemas.
     */
    private void catalogForeignKeysForTables(OpenMetadataRootElement anchorAsset,
                                             String                   jdbcSchemaName) throws SQLException
    {
        if ((jdbcSchemaName != null) && (! transferCustomizations.shouldTransferSchema(jdbcSchemaName)))
        {
            return;
        }

        Set<JdbcForeignKey> foreignKeys = new HashSet<>();

        for (JdbcTable jdbcTable : tablesInSchema(jdbcMetadata.getTables(catalogName, jdbcSchemaName, null, TABLE_TYPES), jdbcSchemaName))
        {
            if (! transferCustomizations.shouldTransferTable(jdbcTable.getTableName()))
            {
                continue;
            }

            foreignKeys.addAll(jdbcMetadata.getImportedKeys(catalogName, jdbcSchemaName, jdbcTable.getTableName()));
            foreignKeys.addAll(jdbcMetadata.getExportedKeys(catalogName, jdbcSchemaName, jdbcTable.getTableName()));
        }

        for (JdbcForeignKey foreignKey : foreignKeys)
        {
            setForeignKeyIfNeeded(foreignKey, anchorAsset);
        }
    }


    /**
     * Build the qualified name a column was catalogued under, or null when this refresh did not catalogue it.
     * <br><br>
     * A foreign key's two ends can sit in different schemas, and each end is named from its own schema rather
     * than from the schema being processed.  When a single schema is the catalog target, an end outside that
     * schema has not been catalogued by this connector and cannot be named from the schema asset's qualified
     * name, so it returns null and the caller skips the key rather than searching for a name that was never
     * created.
     *
     * @param jdbcSchemaName the schema this end of the key lives in, as JDBC reports it
     * @param tableName the table this end of the key lives in
     * @param columnName the column
     * @return qualified name, or null when this refresh did not catalogue that column
     */
    private String columnQualifiedName(String jdbcSchemaName,
                                       String tableName,
                                       String columnName)
    {
        return columnQualifiedName(rootQualifiedName, scopedSchemaName, jdbcSchemaName, tableName, columnName);
    }


    /**
     * Build the qualified name a column was catalogued under, as a function of the refresh's scope alone.
     * <br><br>
     * Kept static and explicit because getting it wrong is silent: a name that does not match what
     * {@link #catalogTablesAndViews} created means the column is not found, the foreign key is skipped, and the
     * refresh still reports success.  The two cases have to differ because a schema asset's qualified name
     * already contains the schema, whereas a database's does not.
     *
     * @param rootQualifiedName the database's qualified name, or the schema asset's own when a single schema is
     *                          the catalog target
     * @param scopedSchemaName the one schema being catalogued, or null when the whole database is
     * @param jdbcSchemaName the schema this column's table lives in, as JDBC reports it
     * @param tableName the table the column lives in
     * @param columnName the column
     * @return qualified name, or null when a refresh of this scope did not catalogue that column
     */
    static String columnQualifiedName(String rootQualifiedName,
                                      String scopedSchemaName,
                                      String jdbcSchemaName,
                                      String tableName,
                                      String columnName)
    {
        if (scopedSchemaName != null)
        {
            if (! scopedSchemaName.equals(jdbcSchemaName))
            {
                return null;
            }

            /*
             * rootQualifiedName is the schema asset's own qualified name, so the schema is already in it and
             * must not be added a second time.
             */
            return rootQualifiedName + "::" + tableName + "::" + columnName;
        }

        return rootQualifiedName
                + (jdbcSchemaName == null ? "" : "::" + jdbcSchemaName)
                + "::" + tableName + "::" + columnName;
    }


    private void setForeignKeyIfNeeded(JdbcForeignKey jdbcForeignKey, OpenMetadataRootElement anchorAsset)
    {
        final String methodName = "setForeignKeyIfNeeded";

        String pkColumnQualifiedName = columnQualifiedName(jdbcForeignKey.getPkTableSchem(),
                                                           jdbcForeignKey.getPkTableName(),
                                                           jdbcForeignKey.getPkColumnName());
        String fkColumnQualifiedName = columnQualifiedName(jdbcForeignKey.getFkTableSchem(),
                                                           jdbcForeignKey.getFkTableName(),
                                                           jdbcForeignKey.getFkColumnName());

        if ((pkColumnQualifiedName == null) || (fkColumnQualifiedName == null))
        {
            return;
        }

        OpenMetadataRootElement pkColumn = findSingleColumn(pkColumnQualifiedName);
        OpenMetadataRootElement fkColumn = findSingleColumn(fkColumnQualifiedName);

        if ((pkColumn == null) || (fkColumn == null))
        {
            return;
        }

        String pkColumnGUID = pkColumn.getElementHeader().getGUID();
        String fkColumnGUID = fkColumn.getElementHeader().getGUID();

        if (fkColumn.getForeignKeys() != null)
        {
            for (RelatedMetadataElementSummary relationship : fkColumn.getForeignKeys())
            {
                if (relationship.getRelatedElement().getElementHeader().getGUID().equals(pkColumnGUID))
                {
                    return;
                }
            }
        }

        ForeignKeyProperties foreignKeyProperties = new ForeignKeyProperties();
        foreignKeyProperties.setDisplayName(jdbcForeignKey.getPkName() + " - " + jdbcForeignKey.getFkName());

        /*
         * Only a database asset records where it was imported from; a schema attached on its own does not, so
         * a schema scoped refresh leaves the source unset rather than inventing one.
         */
        if (anchorAsset.getProperties() instanceof DatabaseProperties databaseProperties)
        {
            foreignKeyProperties.setSource(databaseProperties.getImportedFrom());
        }

        try
        {
            databaseColumnClient.linkForeignKey(pkColumnGUID,
                                                fkColumnGUID,
                                                new MakeAnchorOptions(databaseColumnClient.getMetadataSourceOptions()),
                                                foreignKeyProperties);
            logRecord(methodName,
                      JDBCIntegrationConnectorAuditCode.TRANSFER_COMPLETE_FOR_DB_OBJECT.getMessageDefinition("foreign key relationship from " + pkColumnGUID + " to " + fkColumnGUID));
        }
        catch (UserNotAuthorizedException | InvalidParameterException | PropertyServerException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_WRITING_OMAS.getMessageDefinition(e.getClass().getName(), methodName, e.getMessage()),
                               e);
        }
    }


    private OpenMetadataRootElement findSingleColumn(String columnPathSuffix)
    {
        final String methodName = "findSingleColumn";

        try
        {
            List<OpenMetadataRootElement> columns = databaseColumnClient.findSchemaAttributes(columnPathSuffix,
                                                                                            withOnlyRelationship(databaseColumnClient.getSearchOptions(),
                                                                                                                 OpenMetadataType.FOREIGN_KEY_RELATIONSHIP.typeName));

            if ((columns != null) && (columns.size() == 1))
            {
                return columns.get(0);
            }
        }
        catch (InvalidParameterException | UserNotAuthorizedException | PropertyServerException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_READING_OMAS.getMessageDefinition(methodName, e.getMessage()),
                               e);
        }

        return null;
    }


    /* ==================================================================================================
     * Shared "does this element already exist" lookup
     * ================================================================================================== */

    /**
     * Look up a schema attribute (table, view, or column) by its exact qualified name.
     * <br><br>
     * This direct, per-element lookup - rather than diffing against a list of children fetched once at the start of
     * a pass - is what fixes the duplicate-qualifiedName problem: if the lookup fails, or is ambiguous, the element
     * is skipped for this refresh instead of being treated as absent and recreated.
     */
    private ElementLookup findExistingSchemaAttribute(SchemaAttributeClient client, String qualifiedName)
    {
        final String methodName = "findExistingSchemaAttribute";

        try
        {
            List<OpenMetadataRootElement> candidates = client.getSchemaAttributesByName(qualifiedName, withoutRelationships(client.getQueryOptions()));

            OpenMetadataRootElement match      = null;
            int                     matchCount = 0;

            if (candidates != null)
            {
                for (OpenMetadataRootElement candidate : candidates)
                {
                    if (qualifiedName.equals(client.getQualifiedName(candidate)))
                    {
                        match = candidate;
                        matchCount++;
                    }
                }
            }

            if (matchCount > 1)
            {
                logRecord(methodName,
                          JDBCIntegrationConnectorAuditCode.MULTIPLE_ELEMENTS_FOUND.getMessageDefinition(connectorName,
                                                                                                          Integer.toString(matchCount),
                                                                                                          qualifiedName));
                return new ElementLookup(null, true);
            }

            return new ElementLookup(match, false);
        }
        catch (InvalidParameterException | PropertyServerException | UserNotAuthorizedException e)
        {
            logExceptionRecord(methodName,
                               JDBCIntegrationConnectorAuditCode.EXCEPTION_READING_OMAS.getMessageDefinition(methodName, e.getMessage()),
                               e);
            return new ElementLookup(null, true);
        }
    }


    /* ==================================================================================================
     * Matching JDBC results exactly
     * ================================================================================================== */

    /**
     * Return the tables that JDBC reports in exactly the requested schema.
     * <br><br>
     * DatabaseMetaData.getTables treats its schema argument as a pattern, not a name: null matches every schema,
     * and "_" and "%" in a schema name are wildcards.  Drivers also differ over whether "" means "no schema" or
     * "any schema".  So the results are filtered on the schema each table reports.  A null or empty schema in a
     * result counts as "no schema".
     *
     * @param tables tables returned by JDBC
     * @param jdbcSchemaName the schema wanted, or null for tables that have no schema
     * @return the tables in that schema
     */
    static List<JdbcTable> tablesInSchema(List<JdbcTable> tables,
                                          String          jdbcSchemaName)
    {
        List<JdbcTable> results = new ArrayList<>();

        if (tables != null)
        {
            for (JdbcTable table : tables)
            {
                if (sameSchema(table.getTableSchem(), jdbcSchemaName))
                {
                    results.add(table);
                }
            }
        }

        return results;
    }


    /**
     * Return the columns that JDBC reports for exactly the requested table.  DatabaseMetaData.getColumns treats
     * its schema and table arguments as patterns, in the same way as {@link #tablesInSchema}, so a table named
     * "order_line" would otherwise also collect the columns of "orderXline", and a table with no schema would
     * collect the columns of every table of the same name in every schema.
     *
     * @param columns columns returned by JDBC
     * @param jdbcSchemaName the table's schema, or null if it has none
     * @param tableName the table's name
     * @return the columns of that table
     */
    static List<JdbcColumn> columnsOfTable(List<JdbcColumn> columns,
                                           String           jdbcSchemaName,
                                           String           tableName)
    {
        List<JdbcColumn> results = new ArrayList<>();

        if (columns != null)
        {
            for (JdbcColumn column : columns)
            {
                if (sameSchema(column.getTableSchem(), jdbcSchemaName) && tableName.equals(column.getTableName()))
                {
                    results.add(column);
                }
            }
        }

        return results;
    }


    /**
     * Compare the schema JDBC reports for an object with the schema wanted, treating null and empty as "no schema".
     *
     * @param reportedSchemaName schema reported by JDBC
     * @param wantedSchemaName schema wanted
     * @return true if they are the same
     */
    private static boolean sameSchema(String reportedSchemaName,
                                      String wantedSchemaName)
    {
        boolean reportedNone = (reportedSchemaName == null) || reportedSchemaName.isEmpty();
        boolean wantedNone   = (wantedSchemaName == null) || wantedSchemaName.isEmpty();

        if (reportedNone || wantedNone)
        {
            return reportedNone && wantedNone;
        }

        return reportedSchemaName.equals(wantedSchemaName);
    }


    /**
     * Stop a read returning the relationships of each element it finds.
     * <br><br>
     * By default, every element read is returned with all of its relationships, and its schema type is expanded
     * into the whole hierarchy below it - so reading a schema or database asset also reads every table and column
     * catalogued under it.  That cost is paid on every refresh once the elements exist, and it made a refresh with
     * nothing to change much slower than the first one.  The reads that use this need only the element's own
     * properties and classifications.
     *
     * @param options options from the client
     * @param <T> type of options
     * @return the same options, set not to return relationships
     */
    static <T extends GetOptions> T withoutRelationships(T options)
    {
        options.setGraphQueryDepth(0);

        return options;
    }


    /**
     * Have a read return only one type of relationship attached directly to each element it finds, and nothing
     * beyond it.  See {@link #withoutRelationships}.
     *
     * @param options options from the client
     * @param relationshipTypeName the relationship type to return
     * @param <T> type of options
     * @return the same options, set to return only that relationship
     */
    static <T extends GetOptions> T withOnlyRelationship(T      options,
                                                         String relationshipTypeName)
    {
        options.setGraphQueryDepth(1);
        options.setIncludeOnlyRelationships(List.of(relationshipTypeName));

        return options;
    }


    /**
     * Result of {@link #findExistingSchemaAttribute}: either the matching element (null if none exists yet and it
     * is safe to create one), or abort=true meaning the lookup failed or was ambiguous and this element should be
     * skipped entirely for this refresh (not created, not updated, not deleted).
     */
    private static final class ElementLookup
    {
        private final OpenMetadataRootElement element;
        private final boolean                 abort;

        private ElementLookup(OpenMetadataRootElement element, boolean abort)
        {
            this.element = element;
            this.abort   = abort;
        }
    }
}
