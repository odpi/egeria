/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.contentpacks.core;


import org.odpi.openmetadata.adapters.connectors.controls.KafkaPlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.controls.KafkaTemplateType;
import org.odpi.openmetadata.adapters.connectors.controls.DB2LUWDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.controls.MSSQLDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.db2luw.controls.DB2LUWPlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.db2luw.controls.DB2LUWTemplateType;
import org.odpi.openmetadata.adapters.connectors.controls.DuckDBDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.duckdb.controls.DuckDBPlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.duckdb.controls.DuckDBTemplateType;
import org.odpi.openmetadata.adapters.connectors.mssql.controls.MSSQLPlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.mssql.controls.MSSQLTemplateType;
import org.odpi.openmetadata.adapters.connectors.controls.OracleDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.oracle.controls.OraclePlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.oracle.controls.OracleTemplateType;
import org.odpi.openmetadata.adapters.connectors.controls.PostgresDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.datastore.basicfile.BasicFileStoreProvider;
import org.odpi.openmetadata.adapters.connectors.datastore.basicfile.BasicFolderProvider;
import org.odpi.openmetadata.adapters.connectors.datastore.csvfile.CSVFileStoreProvider;
import org.odpi.openmetadata.adapters.connectors.datastore.parquetfile.ParquetFileStoreProvider;
import org.odpi.openmetadata.adapters.connectors.datastore.datafolder.DataFolderProvider;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.controls.FilesTemplateType;
import org.odpi.openmetadata.adapters.connectors.postgres.controls.PostgreSQLTemplateType;
import org.odpi.openmetadata.adapters.connectors.postgres.controls.PostgresPlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.resource.jdbc.JDBCResourceConnectorProvider;
import org.odpi.openmetadata.adapters.connectors.resource.jdbc.controls.JDBCConfigurationProperty;
import org.odpi.openmetadata.adapters.connectors.secretsstore.yaml.YAMLSecretsStoreProvider;
import org.odpi.openmetadata.adapters.eventbus.topic.kafka.KafkaOpenMetadataTopicProvider;
import org.odpi.openmetadata.frameworks.connectors.controls.SecretsStorePurpose;
import org.odpi.openmetadata.frameworks.openmetadata.controls.GenericAssetTemplateType;
import org.odpi.openmetadata.frameworks.openmetadata.controls.PlaceholderProperty;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ContentStatus;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.PlaceholderPropertyType;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.ReplacementAttributeType;
import org.odpi.openmetadata.frameworks.openmetadata.controls.TemplateDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.odpi.openmetadata.frameworks.openmetadata.definitions.DeployedImplementationTypeDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A description of the templates for technology-specific data assets.
 * The template consists of a DataSet asset, plus a connection, linked
 * to the supplied connector type and an endpoint.  Note: this is the template for both
 * DataStores and DataSets - the DataSetContent relationship is not set up in the template - this is
 * the job of the cataloguers to establish this lineage relationship.
 */
public enum DataAssetTemplateDefinition implements TemplateDefinition
{
    POSTGRES_DATABASE_TEMPLATE(PostgreSQLTemplateType.POSTGRES_DATABASE_TEMPLATE.getTemplateGUID(),
                               PostgresDeployedImplementationType.POSTGRESQL_DATABASE,
                               PostgresPlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                               PostgresPlaceholderProperty.DATABASE_DESCRIPTION.getPlaceholder(),
                               PostgresDeployedImplementationType.POSTGRESQL_DATABASE.getDeployedImplementationType() + "::" + PlaceholderProperty.SERVER_NAME.getPlaceholder() + "::" + PostgresPlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                               Map.of(OpenMetadataProperty.RESOURCE_NAME.name, PostgresPlaceholderProperty.DATABASE_NAME.getPlaceholder()),
                               null,
                               null,
                               new JDBCResourceConnectorProvider().getConnectorType().getGUID(),
                               "jdbc:postgresql://" +
                                       PlaceholderProperty.HOST_IDENTIFIER.getPlaceholder() + ":" +
                                       PlaceholderProperty.PORT_NUMBER.getPlaceholder() + "/" + PostgresPlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                               Map.of(JDBCConfigurationProperty.DATABASE_NAME.getName(), PostgresPlaceholderProperty.DATABASE_NAME.getPlaceholder()),
                               PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                               SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                               new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                               PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                               null,
                               PostgresPlaceholderProperty.getPostgresDatabasePlaceholderPropertyTypes(),
                               ContentPackDefinition.POSTGRES_CONTENT_PACK),

    POSTGRES_SCHEMA_TEMPLATE(PostgreSQLTemplateType.POSTGRES_SCHEMA_TEMPLATE.getTemplateGUID(),
                             PostgresDeployedImplementationType.POSTGRESQL_DATABASE_SCHEMA,
                             PostgresPlaceholderProperty.DATABASE_NAME.getPlaceholder() + "." + PostgresPlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                             PostgresPlaceholderProperty.SCHEMA_DESCRIPTION.getPlaceholder(),
                             PostgresDeployedImplementationType.POSTGRESQL_DATABASE_SCHEMA.getDeployedImplementationType() + "::" + PlaceholderProperty.SERVER_NAME.getPlaceholder() + "::" + PostgresPlaceholderProperty.DATABASE_NAME.getPlaceholder() + "." + PostgresPlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                             null,
                             null,
                             null,
                             new JDBCResourceConnectorProvider().getConnectorType().getGUID(),
                             "jdbc:postgresql://" +
                                     PlaceholderProperty.HOST_IDENTIFIER.getPlaceholder() + ":" +
                                     PlaceholderProperty.PORT_NUMBER.getPlaceholder() + "/" +
                                     PostgresPlaceholderProperty.DATABASE_NAME.getPlaceholder() + "?currentSchema=" +
                                     PostgresPlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                             getPostgresSchemaConfigurationProperties(),
                             PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                             SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                             new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                             PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                             null,
                             PostgresPlaceholderProperty.getPostgresSchemaPlaceholderPropertyTypes(),
                             ContentPackDefinition.POSTGRES_CONTENT_PACK),

    MSSQL_DATABASE_TEMPLATE(MSSQLTemplateType.MSSQL_DATABASE_TEMPLATE.getTemplateGUID(),
                            MSSQLDeployedImplementationType.MSSQL_DATABASE,
                            MSSQLPlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                            MSSQLPlaceholderProperty.DATABASE_DESCRIPTION.getPlaceholder(),
                            MSSQLDeployedImplementationType.MSSQL_DATABASE.getDeployedImplementationType() + "::" + PlaceholderProperty.SERVER_NAME.getPlaceholder() + "::" + MSSQLPlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                            Map.of(OpenMetadataProperty.RESOURCE_NAME.name, MSSQLPlaceholderProperty.DATABASE_NAME.getPlaceholder()),
                            null,
                            null,
                            new JDBCResourceConnectorProvider().getConnectorType().getGUID(),
                            "jdbc:sqlserver://" +
                                    PlaceholderProperty.HOST_IDENTIFIER.getPlaceholder() + ":" +
                                    PlaceholderProperty.PORT_NUMBER.getPlaceholder() + ";databaseName=" + MSSQLPlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                            Map.of(JDBCConfigurationProperty.DATABASE_NAME.getName(), MSSQLPlaceholderProperty.DATABASE_NAME.getPlaceholder()),
                            PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                            SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                            new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                            PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                            null,
                            MSSQLPlaceholderProperty.getMSSQLDatabasePlaceholderPropertyTypes(),
                            ContentPackDefinition.MSSQL_CONTENT_PACK),

    MSSQL_SCHEMA_TEMPLATE(MSSQLTemplateType.MSSQL_SCHEMA_TEMPLATE.getTemplateGUID(),
                          MSSQLDeployedImplementationType.MSSQL_DATABASE_SCHEMA,
                          MSSQLPlaceholderProperty.DATABASE_NAME.getPlaceholder() + "." + MSSQLPlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                          MSSQLPlaceholderProperty.SCHEMA_DESCRIPTION.getPlaceholder(),
                          MSSQLDeployedImplementationType.MSSQL_DATABASE_SCHEMA.getDeployedImplementationType() + "::" + PlaceholderProperty.SERVER_NAME.getPlaceholder() + "::" + MSSQLPlaceholderProperty.DATABASE_NAME.getPlaceholder() + "." + MSSQLPlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                          null,
                          null,
                          null,
                          new JDBCResourceConnectorProvider().getConnectorType().getGUID(),
                          "jdbc:sqlserver://" +
                                  PlaceholderProperty.HOST_IDENTIFIER.getPlaceholder() + ":" +
                                  PlaceholderProperty.PORT_NUMBER.getPlaceholder() + ";databaseName=" + MSSQLPlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                          getMSSQLSchemaConfigurationProperties(),
                          PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                          SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                          new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                          PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                          null,
                          MSSQLPlaceholderProperty.getMSSQLSchemaPlaceholderPropertyTypes(),
                          ContentPackDefinition.MSSQL_CONTENT_PACK),

    ORACLE_DATABASE_TEMPLATE(OracleTemplateType.ORACLE_DATABASE_TEMPLATE.getTemplateGUID(),
                             OracleDeployedImplementationType.ORACLE_DATABASE,
                             OraclePlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                             OraclePlaceholderProperty.DATABASE_DESCRIPTION.getPlaceholder(),
                             OracleDeployedImplementationType.ORACLE_DATABASE.getDeployedImplementationType() + "::" + PlaceholderProperty.SERVER_NAME.getPlaceholder() + "::" + OraclePlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                             Map.of(OpenMetadataProperty.RESOURCE_NAME.name, OraclePlaceholderProperty.DATABASE_NAME.getPlaceholder()),
                             null,
                             null,
                             new JDBCResourceConnectorProvider().getConnectorType().getGUID(),
                             "jdbc:oracle:thin:@//" +
                                     PlaceholderProperty.HOST_IDENTIFIER.getPlaceholder() + ":" +
                                     PlaceholderProperty.PORT_NUMBER.getPlaceholder() + "/" + OraclePlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                             Map.of(JDBCConfigurationProperty.DATABASE_NAME.getName(), OraclePlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                                    JDBCConfigurationProperty.ADDITIONAL_CONNECTION_PROPERTIES.getName(),
                                    Map.of("remarksReporting", "true",
                                           "oracle.jdbc.timezoneAsRegion", "false")),
                             PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                             SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                             new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                             PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                             null,
                             OraclePlaceholderProperty.getOracleDatabasePlaceholderPropertyTypes(),
                             ContentPackDefinition.ORACLE_CONTENT_PACK),

    ORACLE_SCHEMA_TEMPLATE(OracleTemplateType.ORACLE_SCHEMA_TEMPLATE.getTemplateGUID(),
                           OracleDeployedImplementationType.ORACLE_DATABASE_SCHEMA,
                           OraclePlaceholderProperty.DATABASE_NAME.getPlaceholder() + "." + OraclePlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                           OraclePlaceholderProperty.SCHEMA_DESCRIPTION.getPlaceholder(),
                           OracleDeployedImplementationType.ORACLE_DATABASE_SCHEMA.getDeployedImplementationType() + "::" + PlaceholderProperty.SERVER_NAME.getPlaceholder() + "::" + OraclePlaceholderProperty.DATABASE_NAME.getPlaceholder() + "." + OraclePlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                           null,
                           null,
                           null,
                           new JDBCResourceConnectorProvider().getConnectorType().getGUID(),
                           "jdbc:oracle:thin:@//" +
                                   PlaceholderProperty.HOST_IDENTIFIER.getPlaceholder() + ":" +
                                   PlaceholderProperty.PORT_NUMBER.getPlaceholder() + "/" + OraclePlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                           getOracleSchemaConfigurationProperties(),
                           PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                           SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                           new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                           PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                           null,
                           OraclePlaceholderProperty.getOracleSchemaPlaceholderPropertyTypes(),
                           ContentPackDefinition.ORACLE_CONTENT_PACK),

    DB2LUW_DATABASE_TEMPLATE(DB2LUWTemplateType.DB2LUW_DATABASE_TEMPLATE.getTemplateGUID(),
                             DB2LUWDeployedImplementationType.DB2LUW_DATABASE,
                             DB2LUWPlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                             DB2LUWPlaceholderProperty.DATABASE_DESCRIPTION.getPlaceholder(),
                             DB2LUWDeployedImplementationType.DB2LUW_DATABASE.getDeployedImplementationType() + "::" + PlaceholderProperty.SERVER_NAME.getPlaceholder() + "::" + DB2LUWPlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                             Map.of(OpenMetadataProperty.RESOURCE_NAME.name, DB2LUWPlaceholderProperty.DATABASE_NAME.getPlaceholder()),
                             null,
                             null,
                             new JDBCResourceConnectorProvider().getConnectorType().getGUID(),
                             "jdbc:db2://" +
                                     PlaceholderProperty.HOST_IDENTIFIER.getPlaceholder() + ":" +
                                     PlaceholderProperty.PORT_NUMBER.getPlaceholder() + "/" + DB2LUWPlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                             Map.of(JDBCConfigurationProperty.DATABASE_NAME.getName(), DB2LUWPlaceholderProperty.DATABASE_NAME.getPlaceholder()),
                             PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                             SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                             new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                             PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                             null,
                             DB2LUWPlaceholderProperty.getDB2LUWDatabasePlaceholderPropertyTypes(),
                             ContentPackDefinition.DB2LUW_CONTENT_PACK),

    DB2LUW_SCHEMA_TEMPLATE(DB2LUWTemplateType.DB2LUW_SCHEMA_TEMPLATE.getTemplateGUID(),
                           DB2LUWDeployedImplementationType.DB2LUW_DATABASE_SCHEMA,
                           DB2LUWPlaceholderProperty.DATABASE_NAME.getPlaceholder() + "." + DB2LUWPlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                           DB2LUWPlaceholderProperty.SCHEMA_DESCRIPTION.getPlaceholder(),
                           DB2LUWDeployedImplementationType.DB2LUW_DATABASE_SCHEMA.getDeployedImplementationType() + "::" + PlaceholderProperty.SERVER_NAME.getPlaceholder() + "::" + DB2LUWPlaceholderProperty.DATABASE_NAME.getPlaceholder() + "." + DB2LUWPlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                           null,
                           null,
                           null,
                           new JDBCResourceConnectorProvider().getConnectorType().getGUID(),
                           "jdbc:db2://" +
                                   PlaceholderProperty.HOST_IDENTIFIER.getPlaceholder() + ":" +
                                   PlaceholderProperty.PORT_NUMBER.getPlaceholder() + "/" + DB2LUWPlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                           getDB2LUWSchemaConfigurationProperties(),
                           PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                           SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                           new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                           PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                           null,
                           DB2LUWPlaceholderProperty.getDB2LUWSchemaPlaceholderPropertyTypes(),
                           ContentPackDefinition.DB2LUW_CONTENT_PACK),

    DUCKDB_DATABASE_TEMPLATE(DuckDBTemplateType.DUCKDB_DATABASE_TEMPLATE.getTemplateGUID(),
                             DuckDBDeployedImplementationType.DUCKDB_DATABASE,
                             DuckDBPlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                             DuckDBPlaceholderProperty.DATABASE_DESCRIPTION.getPlaceholder(),
                             DuckDBDeployedImplementationType.DUCKDB_DATABASE.getDeployedImplementationType() + "::" + DuckDBPlaceholderProperty.DATABASE_PATH.getPlaceholder(),
                             Map.of(OpenMetadataProperty.RESOURCE_NAME.name, DuckDBPlaceholderProperty.DATABASE_NAME.getPlaceholder()),
                             null,
                             null,
                             new JDBCResourceConnectorProvider().getConnectorType().getGUID(),
                             "jdbc:duckdb:" + DuckDBPlaceholderProperty.DATABASE_PATH.getPlaceholder(),
                             Map.of(JDBCConfigurationProperty.DATABASE_NAME.getName(), DuckDBPlaceholderProperty.DATABASE_NAME.getPlaceholder()),
                             PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                             SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                             new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                             PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                             null,
                             DuckDBPlaceholderProperty.getDuckDBDatabasePlaceholderPropertyTypes(),
                             ContentPackDefinition.DUCKDB_CONTENT_PACK),

    DUCKDB_SCHEMA_TEMPLATE(DuckDBTemplateType.DUCKDB_SCHEMA_TEMPLATE.getTemplateGUID(),
                           DuckDBDeployedImplementationType.DUCKDB_DATABASE_SCHEMA,
                           DuckDBPlaceholderProperty.DATABASE_NAME.getPlaceholder() + "." + DuckDBPlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                           DuckDBPlaceholderProperty.SCHEMA_DESCRIPTION.getPlaceholder(),
                           DuckDBDeployedImplementationType.DUCKDB_DATABASE_SCHEMA.getDeployedImplementationType() + "::" + DuckDBPlaceholderProperty.DATABASE_PATH.getPlaceholder() + "::" + DuckDBPlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                           null,
                           null,
                           null,
                           new JDBCResourceConnectorProvider().getConnectorType().getGUID(),
                           "jdbc:duckdb:" + DuckDBPlaceholderProperty.DATABASE_PATH.getPlaceholder(),
                           getDuckDBSchemaConfigurationProperties(),
                           PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                           SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                           new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                           PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                           null,
                           DuckDBPlaceholderProperty.getDuckDBSchemaPlaceholderPropertyTypes(),
                           ContentPackDefinition.DUCKDB_CONTENT_PACK),

    KAFKA_TOPIC_TEMPLATE(KafkaTemplateType.KAFKA_TOPIC_TEMPLATE.getTemplateGUID(),
                         DeployedImplementationType.APACHE_KAFKA_TOPIC,
                         KafkaPlaceholderProperty.SHORT_TOPIC_NAME.getPlaceholder(),
                         PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                         DeployedImplementationType.APACHE_KAFKA_TOPIC.getAssociatedTypeName() + "::" + PlaceholderProperty.SERVER_NAME.getPlaceholder() + "." + KafkaPlaceholderProperty.FULL_TOPIC_NAME.getPlaceholder() + "::inOut",
                         null,
                         null,
                         null,
                         new KafkaOpenMetadataTopicProvider().getConnectorType().getGUID(),
                         KafkaPlaceholderProperty.FULL_TOPIC_NAME.getPlaceholder(),
                         getKafkaConfigurationProperties(),
                         null,
                         null,
                         null,
                         null,
                         null,
                         KafkaPlaceholderProperty.getKafkaTopicPlaceholderPropertyTypes(),
                         ContentPackDefinition.CORE_CONTENT_PACK),

    FILE_FOLDER_TEMPLATE(FilesTemplateType.FILE_FOLDER_TEMPLATE.getTemplateGUID(),
                         DeployedImplementationType.FILE_SYSTEM_DIRECTORY,
                         PlaceholderProperty.DIRECTORY_NAME.getPlaceholder(),
                         PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                         DeployedImplementationType.FILE_SYSTEM_DIRECTORY.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.DIRECTORY_PATH_NAME.getPlaceholder(),
                         getFileFolderExtendedProperties(DeployedImplementationType.FILE_SYSTEM_DIRECTORY.getDeployedImplementationType()),
                         null,
                         null,
                         new BasicFolderProvider().getConnectorType().getGUID(),
                         PlaceholderProperty.DIRECTORY_ADDRESS.getPlaceholder(),
                         null,
                         null,
                         null,
                         null,
                         null,
                         null,
                         PlaceholderProperty.getFolderPlaceholderPropertyTypes(),
                         ContentPackDefinition.FILES_CONTENT_PACK),

    DATA_FOLDER_TEMPLATE(FilesTemplateType.DATA_FOLDER_TEMPLATE.getTemplateGUID(),
                         DeployedImplementationType.DATA_FOLDER,
                         PlaceholderProperty.DIRECTORY_NAME.getPlaceholder(),
                         PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                         DeployedImplementationType.DATA_FOLDER.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.DIRECTORY_PATH_NAME.getPlaceholder(),
                         getFileFolderExtendedProperties(DeployedImplementationType.DATA_FOLDER.getDeployedImplementationType()),
                         null,
                         null,
                         new DataFolderProvider().getConnectorType().getGUID(),
                         PlaceholderProperty.DIRECTORY_ADDRESS.getPlaceholder(),
                         null,
                         null,
                         null,
                         null,
                         null,
                         null,
                         PlaceholderProperty.getFolderPlaceholderPropertyTypes(),
                         ContentPackDefinition.FILES_CONTENT_PACK),


    DATA_FILE_TEMPLATE(FilesTemplateType.DATA_FILE_TEMPLATE.getTemplateGUID(),
                       DeployedImplementationType.DATA_FILE,
                       PlaceholderProperty.FILE_NAME.getPlaceholder(),
                       PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                       DeployedImplementationType.DATA_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                       getDataFileExtendedProperties(DeployedImplementationType.DATA_FILE.getDeployedImplementationType()),
                       PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                       null,
                       new BasicFileStoreProvider().getConnectorType().getGUID(),
                       PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                       null,
                       null,
                       null,
                       null,
                       null,
                       null,
                       PlaceholderProperty.getDataFilesPlaceholderPropertyTypes(),
                       ContentPackDefinition.FILES_CONTENT_PACK),

    CSV_FILE_TEMPLATE(FilesTemplateType.CSV_FILE_TEMPLATE.getTemplateGUID(),
                      DeployedImplementationType.CSV_FILE,
                      PlaceholderProperty.FILE_NAME.getPlaceholder(),
                      PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                      DeployedImplementationType.CSV_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                      getDataFileExtendedProperties(DeployedImplementationType.CSV_FILE.getDeployedImplementationType()),
                      PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                      null,
                      new CSVFileStoreProvider().getConnectorType().getGUID(),
                      PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      PlaceholderProperty.getDataFilesPlaceholderPropertyTypes(),
                      ContentPackDefinition.FILES_CONTENT_PACK),

    AVRO_FILE_TEMPLATE(FilesTemplateType.AVRO_FILE_TEMPLATE.getTemplateGUID(),
                       DeployedImplementationType.AVRO_FILE,
                       PlaceholderProperty.FILE_NAME.getPlaceholder(),
                       PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                       DeployedImplementationType.AVRO_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                       getDataFileExtendedProperties(DeployedImplementationType.AVRO_FILE.getDeployedImplementationType()),
                       PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                       null,
                       new BasicFileStoreProvider().getConnectorType().getGUID(),
                       PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                       null,
                       null,
                       null,
                       null,
                       null,
                       null,
                       PlaceholderProperty.getDataFilesPlaceholderPropertyTypes(),
                       ContentPackDefinition.FILES_CONTENT_PACK),

    JSON_FILE_TEMPLATE(FilesTemplateType.JSON_FILE_TEMPLATE.getTemplateGUID(),
                       DeployedImplementationType.JSON_FILE,
                       PlaceholderProperty.FILE_NAME.getPlaceholder(),
                       PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                       DeployedImplementationType.JSON_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                       getDataFileExtendedProperties(DeployedImplementationType.JSON_FILE.getDeployedImplementationType()),
                       PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                       null,
                       new BasicFileStoreProvider().getConnectorType().getGUID(),
                       PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                       null,
                       null,
                       null,
                       null,
                       null,
                       null,
                       PlaceholderProperty.getDataFilesPlaceholderPropertyTypes(),
                       ContentPackDefinition.FILES_CONTENT_PACK),

    PARQUET_FILE_TEMPLATE(FilesTemplateType.PARQUET_FILE_TEMPLATE.getTemplateGUID(),
                          DeployedImplementationType.PARQUET_FILE,
                          PlaceholderProperty.FILE_NAME.getPlaceholder(),
                          PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                          DeployedImplementationType.PARQUET_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                          getDataFileExtendedProperties(DeployedImplementationType.PARQUET_FILE.getDeployedImplementationType()),
                          PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                          null,
                          new ParquetFileStoreProvider().getConnectorType().getGUID(),
                          PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                          null,
                          null,
                          null,
                          null,
                          null,
                          null,
                          PlaceholderProperty.getDataFilesPlaceholderPropertyTypes(),
                          ContentPackDefinition.FILES_CONTENT_PACK),

    SPREADSHEET_FILE_TEMPLATE(FilesTemplateType.SPREADSHEET_FILE_TEMPLATE.getTemplateGUID(),
                              DeployedImplementationType.SPREADSHEET_FILE,
                              PlaceholderProperty.FILE_NAME.getPlaceholder(),
                              PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                              DeployedImplementationType.SPREADSHEET_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                              getDataFileExtendedProperties(DeployedImplementationType.SPREADSHEET_FILE.getDeployedImplementationType()),
                              PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                              null,
                              new BasicFileStoreProvider().getConnectorType().getGUID(),
                              PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                              null,
                              null,
                              null,
                              null,
                              null,
                              null,
                              PlaceholderProperty.getDataFilesPlaceholderPropertyTypes(),
                              ContentPackDefinition.FILES_CONTENT_PACK),

    XML_FILE_TEMPLATE(FilesTemplateType.XML_FILE_TEMPLATE.getTemplateGUID(),
                      DeployedImplementationType.XML_FILE,
                      PlaceholderProperty.FILE_NAME.getPlaceholder(),
                      PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                      DeployedImplementationType.XML_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                      getDataFileExtendedProperties(DeployedImplementationType.XML_FILE.getDeployedImplementationType()),
                      PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                      null,
                      new BasicFileStoreProvider().getConnectorType().getGUID(),
                      PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      PlaceholderProperty.getDataFilesPlaceholderPropertyTypes(),
                      ContentPackDefinition.FILES_CONTENT_PACK),

    DOCUMENT_TEMPLATE(FilesTemplateType.DOCUMENT_TEMPLATE.getTemplateGUID(),
                      DeployedImplementationType.DOCUMENT,
                      PlaceholderProperty.FILE_NAME.getPlaceholder(),
                      PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                      DeployedImplementationType.DOCUMENT.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                      getDataFileExtendedProperties(DeployedImplementationType.DOCUMENT.getDeployedImplementationType()),
                      PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                      null,
                      new BasicFileStoreProvider().getConnectorType().getGUID(),
                      PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                      null,
                      null,
                      null,
                      null,
                      null,
                      null,
                      PlaceholderProperty.getMediaFilesPlaceholderPropertyTypes(),
                      ContentPackDefinition.FILES_CONTENT_PACK),

    AUDIO_DATA_FILE_TEMPLATE(FilesTemplateType.AUDIO_DATA_FILE_TEMPLATE.getTemplateGUID(),
                             DeployedImplementationType.AUDIO_DATA_FILE,
                             PlaceholderProperty.FILE_NAME.getPlaceholder(),
                             PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                             DeployedImplementationType.AUDIO_DATA_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                             getDataFileExtendedProperties(DeployedImplementationType.AUDIO_DATA_FILE.getDeployedImplementationType()),
                             PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                             null,
                             new BasicFileStoreProvider().getConnectorType().getGUID(),
                             PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                             null,
                             null,
                             null,
                             null,
                             null,
                             null,
                             PlaceholderProperty.getMediaFilesPlaceholderPropertyTypes(),
                             ContentPackDefinition.FILES_CONTENT_PACK),

    VIDEO_DATA_FILE_TEMPLATE(FilesTemplateType.VIDEO_DATA_FILE_TEMPLATE.getTemplateGUID(),
                             DeployedImplementationType.VIDEO_DATA_FILE,
                             PlaceholderProperty.FILE_NAME.getPlaceholder(),
                             PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                             DeployedImplementationType.VIDEO_DATA_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                             getDataFileExtendedProperties(DeployedImplementationType.VIDEO_DATA_FILE.getDeployedImplementationType()),
                             PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                             null,
                             new BasicFileStoreProvider().getConnectorType().getGUID(),
                             PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                             null,
                             null,
                             null,
                             null,
                             null,
                             null,
                             PlaceholderProperty.getMediaFilesPlaceholderPropertyTypes(),
                             ContentPackDefinition.FILES_CONTENT_PACK),

    THREE_D_IMAGE_DATA_FILE_TEMPLATE(FilesTemplateType.THREE_D_IMAGE_DATA_FILE_TEMPLATE.getTemplateGUID(),
                                     DeployedImplementationType.THREE_D_IMAGE_DATA_FILE,
                                     PlaceholderProperty.FILE_NAME.getPlaceholder(),
                                     PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                                     DeployedImplementationType.THREE_D_IMAGE_DATA_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                                     getDataFileExtendedProperties(DeployedImplementationType.THREE_D_IMAGE_DATA_FILE.getDeployedImplementationType()),
                                     PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                                     null,
                                     new BasicFileStoreProvider().getConnectorType().getGUID(),
                                     PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                                     null,
                                     null,
                                     null,
                                     null,
                                     null,
                                     null,
                                     PlaceholderProperty.getMediaFilesPlaceholderPropertyTypes(),
                                     ContentPackDefinition.FILES_CONTENT_PACK),

    RASTER_DATA_FILE_TEMPLATE(FilesTemplateType.RASTER_DATA_FILE_TEMPLATE.getTemplateGUID(),
                              DeployedImplementationType.RASTER_DATA_FILE,
                              PlaceholderProperty.FILE_NAME.getPlaceholder(),
                              PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                              DeployedImplementationType.RASTER_DATA_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                              getDataFileExtendedProperties(DeployedImplementationType.RASTER_DATA_FILE.getDeployedImplementationType()),
                              PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                              null,
                              new BasicFileStoreProvider().getConnectorType().getGUID(),
                              PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                              null,
                              null,
                              null,
                              null,
                              null,
                              null,
                              PlaceholderProperty.getMediaFilesPlaceholderPropertyTypes(),
                              ContentPackDefinition.FILES_CONTENT_PACK),

    VECTOR_DATA_FILE_TEMPLATE(FilesTemplateType.VECTOR_DATA_FILE_TEMPLATE.getTemplateGUID(),
                              DeployedImplementationType.VECTOR_DATA_FILE,
                              PlaceholderProperty.FILE_NAME.getPlaceholder(),
                              PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                              DeployedImplementationType.VECTOR_DATA_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                              getDataFileExtendedProperties(DeployedImplementationType.VECTOR_DATA_FILE.getDeployedImplementationType()),
                              PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                              null,
                              new BasicFileStoreProvider().getConnectorType().getGUID(),
                              PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                              null,
                              null,
                              null,
                              null,
                              null,
                              null,
                              PlaceholderProperty.getMediaFilesPlaceholderPropertyTypes(),
                              ContentPackDefinition.FILES_CONTENT_PACK),

    ARCHIVE_FILE_TEMPLATE(FilesTemplateType.ARCHIVE_FILE_TEMPLATE.getTemplateGUID(),
                          DeployedImplementationType.ARCHIVE_FILE,
                          PlaceholderProperty.FILE_NAME.getPlaceholder(),
                          PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                          DeployedImplementationType.ARCHIVE_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                          getDataFileExtendedProperties(DeployedImplementationType.ARCHIVE_FILE.getDeployedImplementationType()),
                          PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                          null,
                          new BasicFileStoreProvider().getConnectorType().getGUID(),
                          PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                          null,
                          null,
                          null,
                          null,
                          null,
                          null,
                          PlaceholderProperty.getDataFilesPlaceholderPropertyTypes(),
                          ContentPackDefinition.FILES_CONTENT_PACK),

    KEYSTORE_FILE_TEMPLATE(FilesTemplateType.KEYSTORE_FILE_TEMPLATE.getTemplateGUID(),
                           DeployedImplementationType.KEYSTORE_FILE,
                           PlaceholderProperty.FILE_NAME.getPlaceholder(),
                           PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                           DeployedImplementationType.KEYSTORE_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                           getDataFileExtendedProperties(DeployedImplementationType.KEYSTORE_FILE.getDeployedImplementationType()),
                           PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                           null,
                           new BasicFileStoreProvider().getConnectorType().getGUID(),
                           PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                           null,
                           null,
                           null,
                           null,
                           null,
                           null,
                           PlaceholderProperty.getDataFilesPlaceholderPropertyTypes(),
                           ContentPackDefinition.FILES_CONTENT_PACK),

    SOURCE_CODE_FILE_TEMPLATE(FilesTemplateType.SOURCE_CODE_FILE_TEMPLATE.getTemplateGUID(),
                              DeployedImplementationType.SOURCE_CODE_FILE,
                              PlaceholderProperty.FILE_NAME.getPlaceholder(),
                              PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                              DeployedImplementationType.SOURCE_CODE_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                              getDataFileExtendedProperties(DeployedImplementationType.SOURCE_CODE_FILE.getDeployedImplementationType()),
                              PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                              PlaceholderProperty.PROGRAMMING_LANGUAGE.getPlaceholder(),
                              new BasicFileStoreProvider().getConnectorType().getGUID(),
                              PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                              null,
                              null,
                              null,
                              null,
                              null,
                              null,
                              PlaceholderProperty.getSoftwareFilesPlaceholderPropertyTypes(),
                              ContentPackDefinition.FILES_CONTENT_PACK),

    BUILD_FILE_TEMPLATE(FilesTemplateType.BUILD_FILE_TEMPLATE.getTemplateGUID(),
                        DeployedImplementationType.BUILD_FILE,
                        PlaceholderProperty.FILE_NAME.getPlaceholder(),
                        PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                        DeployedImplementationType.BUILD_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                        getDataFileExtendedProperties(DeployedImplementationType.BUILD_FILE.getDeployedImplementationType()),
                        PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                        PlaceholderProperty.PROGRAMMING_LANGUAGE.getPlaceholder(),
                        new BasicFileStoreProvider().getConnectorType().getGUID(),
                        PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        PlaceholderProperty.getSoftwareFilesPlaceholderPropertyTypes(),
                        ContentPackDefinition.FILES_CONTENT_PACK),

    EXECUTABLE_FILE_TEMPLATE(FilesTemplateType.EXECUTABLE_FILE_TEMPLATE.getTemplateGUID(),
                             DeployedImplementationType.EXECUTABLE_FILE,
                             PlaceholderProperty.FILE_NAME.getPlaceholder(),
                             PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                             DeployedImplementationType.EXECUTABLE_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                             getDataFileExtendedProperties(DeployedImplementationType.EXECUTABLE_FILE.getDeployedImplementationType()),
                             PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                             PlaceholderProperty.PROGRAMMING_LANGUAGE.getPlaceholder(),
                             new BasicFileStoreProvider().getConnectorType().getGUID(),
                             PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                             null,
                             null,
                             null,
                             null,
                             null,
                             null,
                             PlaceholderProperty.getSoftwareFilesPlaceholderPropertyTypes(),
                             ContentPackDefinition.FILES_CONTENT_PACK),

    SCRIPT_FILE_TEMPLATE(FilesTemplateType.SCRIPT_FILE_TEMPLATE.getTemplateGUID(),
                         DeployedImplementationType.SCRIPT_FILE,
                         PlaceholderProperty.FILE_NAME.getPlaceholder(),
                         PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                         DeployedImplementationType.SCRIPT_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                         getDataFileExtendedProperties(DeployedImplementationType.SCRIPT_FILE.getDeployedImplementationType()),
                         PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                         PlaceholderProperty.PROGRAMMING_LANGUAGE.getPlaceholder(),
                         new BasicFileStoreProvider().getConnectorType().getGUID(),
                         PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                         null,
                         null,
                         null,
                         null,
                         null,
                         null,
                         PlaceholderProperty.getSoftwareFilesPlaceholderPropertyTypes(),
                         ContentPackDefinition.FILES_CONTENT_PACK),

    PROPERTIES_FILE_TEMPLATE(FilesTemplateType.PROPERTIES_FILE_TEMPLATE.getTemplateGUID(),
                             DeployedImplementationType.PROPERTIES_FILE,
                             PlaceholderProperty.FILE_NAME.getPlaceholder(),
                             PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                             DeployedImplementationType.PROPERTIES_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                             getDataFileExtendedProperties(DeployedImplementationType.PROPERTIES_FILE.getDeployedImplementationType()),
                             PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                             PlaceholderProperty.PROGRAMMING_LANGUAGE.getPlaceholder(),
                             new BasicFileStoreProvider().getConnectorType().getGUID(),
                             PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                             null,
                             null,
                             null,
                             null,
                             null,
                             null,
                             PlaceholderProperty.getSoftwareFilesPlaceholderPropertyTypes(),
                             ContentPackDefinition.FILES_CONTENT_PACK),

    YAML_FILE_TEMPLATE(FilesTemplateType.YAML_FILE_TEMPLATE.getTemplateGUID(),
                             DeployedImplementationType.YAML_FILE,
                             PlaceholderProperty.FILE_NAME.getPlaceholder(),
                             PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                             DeployedImplementationType.YAML_FILE.getAssociatedTypeName() + "::" + PlaceholderProperty.FILE_SYSTEM_NAME.getPlaceholder() + ":" + PlaceholderProperty.FILE_PATH_NAME.getPlaceholder(),
                             getDataFileExtendedProperties(DeployedImplementationType.YAML_FILE.getDeployedImplementationType()),
                             PlaceholderProperty.FILE_ENCODING.getPlaceholder(),
                             PlaceholderProperty.PROGRAMMING_LANGUAGE.getPlaceholder(),
                             new BasicFileStoreProvider().getConnectorType().getGUID(),
                             PlaceholderProperty.FILE_ADDRESS.getPlaceholder(),
                             null,
                             null,
                             null,
                             null,
                             null,
                             null,
                             PlaceholderProperty.getSoftwareFilesPlaceholderPropertyTypes(),
                             ContentPackDefinition.FILES_CONTENT_PACK),

    /**
     * The generic data store template - see GenericAssetTemplateType.  There is no connector type for a generic asset, so the
     * connection records where it is and how to authenticate with it.
     */
    DATA_STORE_TEMPLATE(GenericAssetTemplateType.DATA_STORE_TEMPLATE.getTemplateGUID(),
                        DeployedImplementationType.DATA_STORE,
                        PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                        PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                        DeployedImplementationType.DATA_STORE.getDeployedImplementationType() + "::" + PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                        getGenericAssetExtendedProperties(),
                        null,
                        null,
                        null,
                        PlaceholderProperty.NETWORK_ADDRESS.getPlaceholder(),
                        null,
                        PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                        SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                        new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                        PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                        null,
                        GenericAssetTemplateType.DATA_STORE_TEMPLATE.getPlaceholders(),
                        ContentPackDefinition.CORE_CONTENT_PACK,
                        ContentStatus.ACTIVE),

    /**
     * The generic relational database template - see GenericAssetTemplateType.  There is no connector type for a generic asset, so the
     * connection records where it is and how to authenticate with it.
     */
    RELATIONAL_DATABASE_TEMPLATE(GenericAssetTemplateType.RELATIONAL_DATABASE_TEMPLATE.getTemplateGUID(),
                                 DeployedImplementationType.RELATIONAL_DATABASE,
                                 PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                                 PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                                 DeployedImplementationType.RELATIONAL_DATABASE.getDeployedImplementationType() + "::" + PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                                 getGenericAssetExtendedProperties(),
                                 null,
                                 null,
                                 null,
                                 PlaceholderProperty.NETWORK_ADDRESS.getPlaceholder(),
                                 null,
                                 PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                                 SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                                 new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                                 PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                                 null,
                                 GenericAssetTemplateType.RELATIONAL_DATABASE_TEMPLATE.getPlaceholders(),
                                 ContentPackDefinition.CORE_CONTENT_PACK,
                                 ContentStatus.ACTIVE),

    /**
     * The generic data feed template - see GenericAssetTemplateType.  There is no connector type for a generic asset, so the
     * connection records where it is and how to authenticate with it.
     */
    DATA_FEED_TEMPLATE(GenericAssetTemplateType.DATA_FEED_TEMPLATE.getTemplateGUID(),
                       DeployedImplementationType.DATA_FEED,
                       PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                       PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                       DeployedImplementationType.DATA_FEED.getDeployedImplementationType() + "::" + PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                       getGenericAssetExtendedProperties(),
                       null,
                       null,
                       null,
                       PlaceholderProperty.NETWORK_ADDRESS.getPlaceholder(),
                       null,
                       PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                       SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                       new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                       PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                       null,
                       GenericAssetTemplateType.DATA_FEED_TEMPLATE.getPlaceholders(),
                       ContentPackDefinition.CORE_CONTENT_PACK,
                       ContentStatus.ACTIVE),

    /**
     * The generic data value template - see GenericAssetTemplateType.  It is not called through a connection.
     */
    DATA_VALUE_TEMPLATE(GenericAssetTemplateType.DATA_VALUE_TEMPLATE.getTemplateGUID(),
                        DeployedImplementationType.DATA_VALUE,
                        PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                        PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                        DeployedImplementationType.DATA_VALUE.getDeployedImplementationType() + "::" + PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                        getGenericAssetExtendedProperties(),
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        null,
                        GenericAssetTemplateType.DATA_VALUE_TEMPLATE.getPlaceholders(),
                        ContentPackDefinition.CORE_CONTENT_PACK,
                        ContentStatus.ACTIVE),

    /**
     * The generic deployed software component template - see GenericAssetTemplateType.  There is no connector type for a generic asset, so the
     * connection records where it is and how to authenticate with it.
     * A software component is not a data asset, so it has no content status.
     */
    DEPLOYED_SOFTWARE_COMPONENT_TEMPLATE(GenericAssetTemplateType.DEPLOYED_SOFTWARE_COMPONENT_TEMPLATE.getTemplateGUID(),
                                         DeployedImplementationType.SOFTWARE_COMPONENT,
                                         PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                                         PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                                         DeployedImplementationType.SOFTWARE_COMPONENT.getDeployedImplementationType() + "::" + PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                                         getGenericAssetExtendedProperties(),
                                         null,
                                         null,
                                         null,
                                         PlaceholderProperty.NETWORK_ADDRESS.getPlaceholder(),
                                         null,
                                         PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                                         SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                                         new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                                         PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                                         null,
                                         GenericAssetTemplateType.DEPLOYED_SOFTWARE_COMPONENT_TEMPLATE.getPlaceholders(),
                                         ContentPackDefinition.CORE_CONTENT_PACK,
                                         null),

    /**
     * The generic deployed API template - see GenericAssetTemplateType.  There is no connector type for a generic asset, so the
     * connection records where it is and how to authenticate with it.
     * An API is not a data asset, so it has no content status.
     */
    DEPLOYED_API_TEMPLATE(GenericAssetTemplateType.DEPLOYED_API_TEMPLATE.getTemplateGUID(),
                          DeployedImplementationType.DEPLOYED_API,
                          PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                          PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                          DeployedImplementationType.DEPLOYED_API.getDeployedImplementationType() + "::" + PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                          getGenericAssetExtendedProperties(),
                          null,
                          null,
                          null,
                          PlaceholderProperty.NETWORK_ADDRESS.getPlaceholder(),
                          null,
                          PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                          SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                          new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                          PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                          null,
                          GenericAssetTemplateType.DEPLOYED_API_TEMPLATE.getPlaceholders(),
                          ContentPackDefinition.CORE_CONTENT_PACK,
                          null),

    /**
     * The generic analytic model template - see GenericAssetTemplateType.  There is no connector type for a generic asset, so the
     * connection records where it is and how to authenticate with it.
     * An analytic model is not a data asset, so it has no content status.
     */
    ANALYTIC_MODEL_TEMPLATE(GenericAssetTemplateType.ANALYTIC_MODEL_TEMPLATE.getTemplateGUID(),
                            DeployedImplementationType.ANALYTIC_MODEL,
                            PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                            PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                            DeployedImplementationType.ANALYTIC_MODEL.getDeployedImplementationType() + "::" + PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                            getGenericAssetExtendedProperties(),
                            null,
                            null,
                            null,
                            PlaceholderProperty.NETWORK_ADDRESS.getPlaceholder(),
                            null,
                            PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                            SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                            new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                            PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                            null,
                            GenericAssetTemplateType.ANALYTIC_MODEL_TEMPLATE.getPlaceholders(),
                            ContentPackDefinition.CORE_CONTENT_PACK,
                            null),

    /**
     * The generic analytic model run template - see GenericAssetTemplateType.  It is not called through a connection.
     * A run is a process rather than a data asset, so it has no content status.
     */
    ANALYTIC_MODEL_RUN_TEMPLATE(GenericAssetTemplateType.ANALYTIC_MODEL_RUN_TEMPLATE.getTemplateGUID(),
                                DeployedImplementationType.ANALYTIC_MODEL_RUN,
                                PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                                PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                                DeployedImplementationType.ANALYTIC_MODEL_RUN.getDeployedImplementationType() + "::" + PlaceholderProperty.DISPLAY_NAME.getPlaceholder(),
                                getGenericAssetExtendedProperties(),
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                null,
                                GenericAssetTemplateType.ANALYTIC_MODEL_RUN_TEMPLATE.getPlaceholders(),
                                ContentPackDefinition.CORE_CONTENT_PACK,
                                null),

    ;


    /**
     * Build the extended properties for a generic asset: its resource name and the namespace it is unique within.
     *
     * @return extended properties
     */
    private static Map<String, Object> getGenericAssetExtendedProperties()
    {
        Map<String, Object> extendedProperties = new HashMap<>();

        extendedProperties.put(OpenMetadataProperty.RESOURCE_NAME.name, PlaceholderProperty.RESOURCE_NAME.getPlaceholder());
        extendedProperties.put(OpenMetadataProperty.NAMESPACE_PATH.name, PlaceholderProperty.NAMESPACE_PATH.getPlaceholder());

        return extendedProperties;
    }


    /**
     * Build the configuration properties for a kafka topic.
     *
     * @return configuration properties
     */
    private static Map<String, Object> getKafkaConfigurationProperties()
    {
        Map<String, Object> configurationProperties = new HashMap<>();
        Map<String, String> bootstrapServersProperties = new HashMap<>();

        bootstrapServersProperties.put("bootstrap.servers",
                                       PlaceholderProperty.HOST_IDENTIFIER.getPlaceholder() + ":" +
                                               PlaceholderProperty.PORT_NUMBER.getPlaceholder());

        configurationProperties.put(KafkaPlaceholderProperty.EVENT_DIRECTION.getName(), "inOut");
        configurationProperties.put("producer", bootstrapServersProperties);
        configurationProperties.put("consumer", bootstrapServersProperties);

        return configurationProperties;
    }


    /**
     * Build the configuration properties for a kafka topic.
     *
     * @return configuration properties
     */
    static Map<String, Object> getPostgresSchemaConfigurationProperties()
    {
        Map<String, Object> configurationProperties = new HashMap<>();

        configurationProperties.put(JDBCConfigurationProperty.DATABASE_NAME.getName(), PostgresPlaceholderProperty.DATABASE_NAME.getPlaceholder());
        configurationProperties.put(JDBCConfigurationProperty.DATABASE_SCHEMA.getName(), PostgresPlaceholderProperty.SCHEMA_NAME.getPlaceholder());

        return configurationProperties;
    }

    /**
     * Build the connection configuration properties documenting the database/schema a Microsoft SQL Server
     * tabular data set connection targets.  Microsoft SQL Server has no "currentSchema=" JDBC URL parameter, so -
     * unlike PostgreSQL - these are not consumed by JDBCResourceConnector itself, but are still recorded on the
     * connection for documentation, matching the PostgreSQL template's pattern.
     *
     * @return configuration properties
     */
    static Map<String, Object> getMSSQLSchemaConfigurationProperties()
    {
        Map<String, Object> configurationProperties = new HashMap<>();

        configurationProperties.put(JDBCConfigurationProperty.DATABASE_NAME.getName(), MSSQLPlaceholderProperty.DATABASE_NAME.getPlaceholder());
        configurationProperties.put(JDBCConfigurationProperty.DATABASE_SCHEMA.getName(), MSSQLPlaceholderProperty.SCHEMA_NAME.getPlaceholder());

        return configurationProperties;
    }

    /**
     * Build the connection configuration properties documenting the pluggable database (PDB)/schema an Oracle
     * tabular data set connection targets, plus the additionalConnectionProperties Oracle's JDBC driver needs to
     * retrieve table/column comments via DatabaseMetaData (remarksReporting=true) and to avoid timezone
     * conversion errors (oracle.jdbc.timezoneAsRegion=false).  Oracle has no "currentSchema=" JDBC URL parameter
     * either, so - like the Microsoft SQL Server template - the database/schema values are not consumed by
     * JDBCResourceConnector itself from these properties, but are still recorded on the connection for
     * documentation.
     *
     * @return configuration properties
     */
    static Map<String, Object> getOracleSchemaConfigurationProperties()
    {
        Map<String, Object> configurationProperties = new HashMap<>();

        configurationProperties.put(JDBCConfigurationProperty.DATABASE_NAME.getName(), OraclePlaceholderProperty.DATABASE_NAME.getPlaceholder());
        configurationProperties.put(JDBCConfigurationProperty.DATABASE_SCHEMA.getName(), OraclePlaceholderProperty.SCHEMA_NAME.getPlaceholder());
        configurationProperties.put(JDBCConfigurationProperty.ADDITIONAL_CONNECTION_PROPERTIES.getName(),
                                    Map.of("remarksReporting", "true",
                                           "oracle.jdbc.timezoneAsRegion", "false"));

        return configurationProperties;
    }

    /**
     * Build the connection configuration properties documenting the database/schema a Db2 for Linux, UNIX and
     * Windows tabular data set connection targets.
     *
     * @return configuration properties
     */
    static Map<String, Object> getDB2LUWSchemaConfigurationProperties()
    {
        Map<String, Object> configurationProperties = new HashMap<>();

        configurationProperties.put(JDBCConfigurationProperty.DATABASE_NAME.getName(), DB2LUWPlaceholderProperty.DATABASE_NAME.getPlaceholder());
        configurationProperties.put(JDBCConfigurationProperty.DATABASE_SCHEMA.getName(), DB2LUWPlaceholderProperty.SCHEMA_NAME.getPlaceholder());

        return configurationProperties;
    }


    /**
     * Build the connection configuration properties documenting the database/schema a DuckDB schema connection
     * targets.
     * <br><br>
     * DuckDB must carry the schema here rather than in the JDBC URL, and unlike Microsoft SQL Server and Oracle -
     * which simply have no "currentSchema=" URL parameter - putting it in the URL is actively harmful.  The
     * DuckDB driver takes everything after "jdbc:duckdb:" as a file path, so "...myDatabase.duckdb?schema=sales"
     * does not fail and does not scope the connection: it <b>creates a new, empty database file</b> whose name
     * ends in "?schema=sales", connects to that instead, and a cataloguer then reports success having found
     * nothing.  A connection needing schema context has to call Connection.setSchema, which is the only one of
     * the three mechanisms the driver honours - a "schema" connection property is rejected outright.
     *
     * @return configuration properties
     */
    static Map<String, Object> getDuckDBSchemaConfigurationProperties()
    {
        Map<String, Object> configurationProperties = new HashMap<>();

        configurationProperties.put(JDBCConfigurationProperty.DATABASE_NAME.getName(), DuckDBPlaceholderProperty.DATABASE_NAME.getPlaceholder());
        configurationProperties.put(JDBCConfigurationProperty.DATABASE_SCHEMA.getName(), DuckDBPlaceholderProperty.SCHEMA_NAME.getPlaceholder());

        return configurationProperties;
    }


    /**
     * Build the extended properties for a folder (directory).
     *
     * @param deployedImplementationType the deployed implementation type for this technology
     * @return extended properties
     */
    private static Map<String, Object> getFileFolderExtendedProperties(String deployedImplementationType)
    {
        Map<String, Object> extendedProperties = new HashMap<>();

        extendedProperties.put(OpenMetadataProperty.DEPLOYED_IMPLEMENTATION_TYPE.name, deployedImplementationType);
        extendedProperties.put(OpenMetadataProperty.PATH_NAME.name, PlaceholderProperty.DIRECTORY_PATH_NAME.getPlaceholder());
        extendedProperties.put(OpenMetadataProperty.RESOURCE_NAME.name, PlaceholderProperty.DIRECTORY_PATH_NAME.getPlaceholder());
        extendedProperties.put(OpenMetadataProperty.NAMESPACE_PATH.name, "file"); // the OpenLineage namespace for a file that is not tied to a host

        return extendedProperties;
    }


    /**
     * Build the extended properties for a folder (directory).
     *
     * @param deployedImplementationType the deployed implementation type for this technology
     * @return extended properties
     */
    private static Map<String, Object> getDataFileExtendedProperties(String deployedImplementationType)
    {
        Map<String, Object> extendedProperties = new HashMap<>();

        extendedProperties.put(OpenMetadataProperty.DEPLOYED_IMPLEMENTATION_TYPE.name, deployedImplementationType);
        extendedProperties.put(OpenMetadataProperty.RESOURCE_NAME.name, PlaceholderProperty.FILE_PATH_NAME.getPlaceholder());
        extendedProperties.put(OpenMetadataProperty.NAMESPACE_PATH.name, "file"); // the OpenLineage namespace for a file that is not tied to a host
        extendedProperties.put(OpenMetadataProperty.PATH_NAME.name, PlaceholderProperty.FILE_PATH_NAME.getPlaceholder());
        extendedProperties.put(OpenMetadataProperty.FILE_TYPE.name, PlaceholderProperty.FILE_TYPE.getPlaceholder());
        extendedProperties.put(OpenMetadataProperty.FILE_EXTENSION.name, PlaceholderProperty.FILE_EXTENSION.getPlaceholder());
        extendedProperties.put(OpenMetadataProperty.FILE_NAME.name, PlaceholderProperty.FILE_NAME.getPlaceholder());

        return extendedProperties;
    }


    private final String                               guid;
    private final DeployedImplementationTypeDefinition deployedImplementationType;
    private final String                               assetName;
    private final String                               assetDescription;
    private final String                               qualifiedName;
    private final Map<String, Object>                  extendedProperties;
    private final String                               encoding;
    private final String                               encodingLanguage;
    private final String                               connectorTypeGUID;
    private final String                               networkAddress;
    private final Map<String, Object>                  configurationProperties;
    private final String                               secretsCollectionName;
    private final String                               secretsStorePurpose;
    private final String                               secretsStoreConnectorTypeGUID;
    private final String                               secretsStoreFileName;
    private final List<ReplacementAttributeType>       replacementAttributeTypes;
    private final List<PlaceholderPropertyType>        placeholderPropertyTypes;
    private final ContentPackDefinition                contentPackDefinition;
    private final ContentStatus                        contentStatus;


    /**
     * Construct the description of the template for a data asset whose content is active.
     *
     * @param guid fixed unique identifier
     * @param deployedImplementationType deployed implementation type for the technology
     * @param assetName name for the asset
     * @param assetDescription description
     * @param qualifiedName optional server name
     * @param extendedProperties subtype properties for the asset
     * @param encoding           what encoding is needed?
     * @param encodingLanguage           language used to encode the contents of the file
     * @param connectorTypeGUID connector type to link to the connection
     * @param networkAddress network address for the endpoint
     * @param secretsCollectionName name of collection of secrets to use in the secrets store
     * @param secretsStorePurpose              type of authentication information provided by the secrets store
     * @param secretsStoreConnectorTypeGUID    optional connector type for secrets store
     * @param secretsStoreFileName             location of the secrets store
     * @param configurationProperties  additional properties for the connection
     * @param replacementAttributeTypes attributes that should have a replacement value to successfully use the template
     * @param placeholderPropertyTypes placeholder variables used in the supplied parameters
     * @param contentPackDefinition            which content pack does this server belong?
     */
    DataAssetTemplateDefinition(String                               guid,
                                DeployedImplementationTypeDefinition deployedImplementationType,
                                String                               assetName,
                                String                               assetDescription,
                                String                               qualifiedName,
                                Map<String, Object>                  extendedProperties,
                                String                               encoding,
                                String                               encodingLanguage,
                                String                               connectorTypeGUID,
                                String                               networkAddress,
                                Map<String, Object>                  configurationProperties,
                                String                               secretsCollectionName,
                                String                               secretsStorePurpose,
                                String                               secretsStoreConnectorTypeGUID,
                                String                               secretsStoreFileName,
                                List<ReplacementAttributeType>       replacementAttributeTypes,
                                List<PlaceholderPropertyType>        placeholderPropertyTypes,
                                ContentPackDefinition                contentPackDefinition)
    {
        this(guid,
             deployedImplementationType,
             assetName,
             assetDescription,
             qualifiedName,
             extendedProperties,
             encoding,
             encodingLanguage,
             connectorTypeGUID,
             networkAddress,
             configurationProperties,
             secretsCollectionName,
             secretsStorePurpose,
             secretsStoreConnectorTypeGUID,
             secretsStoreFileName,
             replacementAttributeTypes,
             placeholderPropertyTypes,
             contentPackDefinition,
             ContentStatus.ACTIVE);
    }


    /**
     * Construct the description of the template.
     *
     * @param guid fixed unique identifier
     * @param deployedImplementationType deployed implementation type for the technology
     * @param assetName name for the asset
     * @param assetDescription description
     * @param qualifiedName optional server name
     * @param extendedProperties subtype properties for the asset
     * @param encoding           what encoding is needed?
     * @param encodingLanguage           language used to encode the contents of the file
     * @param connectorTypeGUID connector type to link to the connection
     * @param networkAddress network address for the endpoint
     * @param secretsCollectionName name of collection of secrets to use in the secrets store
     * @param secretsStorePurpose              type of authentication information provided by the secrets store
     * @param secretsStoreConnectorTypeGUID    optional connector type for secrets store
     * @param secretsStoreFileName             location of the secrets store
     * @param configurationProperties  additional properties for the connection
     * @param replacementAttributeTypes attributes that should have a replacement value to successfully use the template
     * @param placeholderPropertyTypes placeholder variables used in the supplied parameters
     * @param contentPackDefinition            which content pack does this server belong?
     * @param contentStatus            content status of the asset - null for an asset that is not a data asset
     */
    DataAssetTemplateDefinition(String                               guid,
                                DeployedImplementationTypeDefinition deployedImplementationType,
                                String                               assetName,
                                String                               assetDescription,
                                String                               qualifiedName,
                                Map<String, Object>                  extendedProperties,
                                String                               encoding,
                                String                               encodingLanguage,
                                String                               connectorTypeGUID,
                                String                               networkAddress,
                                Map<String, Object>                  configurationProperties,
                                String                               secretsCollectionName,
                                String                               secretsStorePurpose,
                                String                               secretsStoreConnectorTypeGUID,
                                String                               secretsStoreFileName,
                                List<ReplacementAttributeType>       replacementAttributeTypes,
                                List<PlaceholderPropertyType>        placeholderPropertyTypes,
                                ContentPackDefinition                contentPackDefinition,
                                ContentStatus                        contentStatus)
    {
        this.guid                          = guid;
        this.deployedImplementationType    = deployedImplementationType;
        this.assetName                     = assetName;
        this.assetDescription              = assetDescription;
        this.qualifiedName                 = qualifiedName;
        this.extendedProperties            = extendedProperties;
        this.encoding                      = encoding;
        this.encodingLanguage              = encodingLanguage;
        this.connectorTypeGUID             = connectorTypeGUID;
        this.networkAddress                = networkAddress;
        this.configurationProperties       = configurationProperties;
        this.secretsCollectionName         = secretsCollectionName;
        this.secretsStorePurpose           = secretsStorePurpose;
        this.secretsStoreConnectorTypeGUID = secretsStoreConnectorTypeGUID;
        this.secretsStoreFileName          = secretsStoreFileName;
        this.replacementAttributeTypes     = replacementAttributeTypes;
        this.placeholderPropertyTypes      = placeholderPropertyTypes;
        this.contentPackDefinition         = contentPackDefinition;
        this.contentStatus                 = contentStatus;
    }


    /**
     * Return the unique identifier of the template.
     *
     * @return name
     */
    @Override
    public String getTemplateGUID()
    {
        return guid;
    }


    /**
     * Return the name to go in the template classification.
     *
     * @return string
     */
    @Override
    public String getTemplateName()
    {
        return deployedImplementationType.getDeployedImplementationType() + " template";
    }


    /**
     * Return the description to go in the template classification.
     *
     * @return string
     */
    @Override
    public String getTemplateDescription()
    {
        return "Create a " + deployedImplementationType.getDeployedImplementationType() + " asset with an associated Connection.";
    }


    /**
     * Return the version identifier for the template classification.
     *
     * @return string
     */
    @Override
    public String getTemplateVersionIdentifier()
    {
        return "6.4-SNAPSHOT";
    }


    /**
     * Return the supported deployed implementation for this template.
     *
     * @return enum
     */
    @Override
    public DeployedImplementationTypeDefinition getDeployedImplementationType()
    {
        return deployedImplementationType;
    }


    /**
     * Return the value to use in the element that describes its version.
     *
     * @return version identifier placeholder
     */
    @Override
    public String getElementVersionIdentifier()
    {
        return PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholder();
    }


    /**
     * Return the name of the asset.
     *
     * @return enum
     */
    public String getAssetName()
    {
        return assetName;
    }


    /**
     * Return the name for the associated capability.
     *
     * @return string
     */
    public String getAssetDescription()
    {
        return assetDescription;
    }


    /**
     * Return the name of the server where this asset resides.
     *
     * @return string
     */
    public String getQualifiedName()
    {
        return qualifiedName;
    }


    /**
     * Return the properties defined for the asset subtype.
     *
     * @return map
     */
    public Map<String, Object> getExtendedProperties()
    {
        return extendedProperties;
    }

    /**
     * Return the type of encoding.  If null no encoding classification is added to the asset.
     *
     * @return string
     */
    public String getEncoding()
    {
        return encoding;
    }


    /**
     * Return the optional encoding language used by the asset.
     *
     * @return string
     */
    public String getEncodingLanguage()
    {
        return encodingLanguage;
    }


    /**
     * Return the connector type GUID for the connection.
     *
     * @return string
     */
    public String getConnectorTypeGUID()
    {
        return connectorTypeGUID;
    }


    /**
     * Return the endpoint address.
     *
     * @return string
     */
    public String getNetworkAddress()
    {
        return networkAddress;
    }


    /**
     * Return the configuration properties for the connection.
     *
     * @return map
     */
    public Map<String, Object> getConfigurationProperties()
    {
        return configurationProperties;
    }


    /**
     * Return the name of the secrets collection to use to locate this asset's secrets.
     *
     * @return name
     */
    public String getSecretsCollectionName()
    {
        return secretsCollectionName;
    }


    /**
     * Return the purpose of the secrets store.
     *
     * @return name
     */
    public String getSecretsStorePurpose()
    {
        return secretsStorePurpose;
    }

    /**
     * Return the optional secrets store connector provider for the server.
     *
     * @return connector provider
     */
    public String getSecretsStoreConnectorTypeGUID()
    {
        return secretsStoreConnectorTypeGUID;
    }


    /**
     * Return the location of the secrets store.
     *
     * @return path name of file
     */
    public String getSecretsStoreFileName()
    {
        return secretsStoreFileName;
    }


    /**
     * Return the list of placeholders supported by this template.
     *
     * @return list of placeholder types
     */
    @Override
    public List<PlaceholderPropertyType> getPlaceholders()
    {
        return placeholderPropertyTypes;
    }


    /**
     * Return the list of attributes that should be supplied by the caller using this template.
     *
     * @return list of replacement attributes
     */
    @Override
    public List<ReplacementAttributeType> getReplacementAttributes()
    {
        return replacementAttributeTypes;
    }


    /**
     * Get identifier of content pack where this template should be located.
     *
     * @return content pack definition
     */
    public ContentPackDefinition getContentPackDefinition()
    {
        return contentPackDefinition;
    }


    /**
     * Return the content status to give the asset - null if the asset is not a data asset.
     *
     * @return content status
     */
    public ContentStatus getContentStatus()
    {
        return contentStatus;
    }


    /**
     * JSON-style toString
     *
     * @return return string containing the property names and values
     */
    @Override
    public String toString()
    {
        return "TemplateDefinition{templateName='" + getTemplateName() + "'}";
    }
}
