/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.contentpacks.core;


import org.odpi.openmetadata.adapters.connectors.controls.AtlasDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.apacheatlas.resource.ApacheAtlasRESTProvider;
import org.odpi.openmetadata.adapters.connectors.controls.KafkaDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.controls.KafkaPlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.controls.KafkaTemplateType;
import org.odpi.openmetadata.adapters.connectors.apachekafka.resource.ApacheKafkaAdminProvider;
import org.odpi.openmetadata.adapters.connectors.controls.DB2LUWDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.controls.MSSQLDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.db2luw.controls.DB2LUWPlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.db2luw.controls.DB2LUWTemplateType;
import org.odpi.openmetadata.adapters.connectors.mssql.controls.MSSQLPlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.mssql.controls.MSSQLTemplateType;
import org.odpi.openmetadata.adapters.connectors.controls.PostgresDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.postgres.controls.PostgreSQLTemplateType;
import org.odpi.openmetadata.adapters.connectors.postgres.controls.PostgresPlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.controls.OracleDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.oracle.controls.OraclePlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.oracle.controls.OracleTemplateType;
import org.odpi.openmetadata.adapters.connectors.resource.jdbc.controls.JDBCConfigurationProperty;
import org.odpi.openmetadata.adapters.connectors.resource.jdbc.JDBCResourceConnectorProvider;
import org.odpi.openmetadata.adapters.connectors.secretsstore.yaml.YAMLSecretsStoreProvider;
import org.odpi.openmetadata.adapters.connectors.controls.UnityCatalogDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.controls.UnityCatalogPlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.controls.UnityCatalogTemplateType;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.resource.OSSUnityCatalogResourceProvider;
import org.odpi.openmetadata.frameworks.connectors.controls.SecretsStorePurpose;
import org.odpi.openmetadata.frameworks.openmetadata.controls.GenericAssetTemplateType;
import org.odpi.openmetadata.frameworks.openmetadata.controls.PlaceholderProperty;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.PlaceholderPropertyType;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.ReplacementAttributeType;
import org.odpi.openmetadata.frameworks.openmetadata.controls.TemplateDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.odpi.openmetadata.frameworks.openmetadata.definitions.DeployedImplementationTypeDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.List;
import java.util.Map;

/**
 * A description of the default software server templates.
 * The template consists of a SoftwareServer asset linked to a software capability, plus a connection, linked
 * to the supplied connector type and an endpoint,
 */
public enum SoftwareServerTemplateDefinition implements TemplateDefinition
{
    POSTGRES_SERVER_TEMPLATE(PostgreSQLTemplateType.POSTGRES_SERVER_TEMPLATE.getTemplateGUID(),
                             PostgresDeployedImplementationType.POSTGRESQL_SERVER,
                             PostgresDeployedImplementationType.POSTGRESQL_DATABASE_MANAGER,
                             "Database Management System (DBMS)",
                             PlaceholderProperty.SERVER_NAME.getPlaceholder(),
                             PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                             null,
                             new JDBCResourceConnectorProvider().getConnectorType().getGUID(),
                             "jdbc:postgresql://" +
                                     PlaceholderProperty.HOST_IDENTIFIER.getPlaceholder() + ":" +
                                     PlaceholderProperty.PORT_NUMBER.getPlaceholder() + "/postgres",
                             null,
                             PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                             SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                             new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                             PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                             null,
                             PostgresPlaceholderProperty.getPostgresServerPlaceholderPropertyTypes(),
                             ContentPackDefinition.POSTGRES_CONTENT_PACK),

    MSSQL_SERVER_TEMPLATE(MSSQLTemplateType.MSSQL_SERVER_TEMPLATE.getTemplateGUID(),
                          MSSQLDeployedImplementationType.MSSQL_SERVER,
                          MSSQLDeployedImplementationType.MSSQL_DATABASE_MANAGER,
                          "Database Management System (DBMS)",
                          PlaceholderProperty.SERVER_NAME.getPlaceholder(),
                          PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                          null,
                          new JDBCResourceConnectorProvider().getConnectorType().getGUID(),
                          "jdbc:sqlserver://" +
                                  PlaceholderProperty.HOST_IDENTIFIER.getPlaceholder() + ":" +
                                  PlaceholderProperty.PORT_NUMBER.getPlaceholder(),
                          null,
                          PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                          SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                          new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                          PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                          null,
                          MSSQLPlaceholderProperty.getMSSQLServerPlaceholderPropertyTypes(),
                          ContentPackDefinition.MSSQL_CONTENT_PACK),

    ORACLE_SERVER_TEMPLATE(OracleTemplateType.ORACLE_SERVER_TEMPLATE.getTemplateGUID(),
                           OracleDeployedImplementationType.ORACLE_SERVER,
                           OracleDeployedImplementationType.ORACLE_DATABASE_MANAGER,
                           "Database Management System (DBMS)",
                           PlaceholderProperty.SERVER_NAME.getPlaceholder(),
                           PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                           null,
                           new JDBCResourceConnectorProvider().getConnectorType().getGUID(),
                           "jdbc:oracle:thin:@//" +
                                   PlaceholderProperty.HOST_IDENTIFIER.getPlaceholder() + ":" +
                                   PlaceholderProperty.PORT_NUMBER.getPlaceholder() + "/" +
                                   OraclePlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                           Map.of(JDBCConfigurationProperty.ADDITIONAL_CONNECTION_PROPERTIES.getName(),
                                  Map.of("remarksReporting", "true",
                                         "oracle.jdbc.timezoneAsRegion", "false")),
                           PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                           SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                           new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                           PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                           null,
                           OraclePlaceholderProperty.getOracleServerPlaceholderPropertyTypes(),
                           ContentPackDefinition.ORACLE_CONTENT_PACK),

    DB2LUW_SERVER_TEMPLATE(DB2LUWTemplateType.DB2LUW_SERVER_TEMPLATE.getTemplateGUID(),
                           DB2LUWDeployedImplementationType.DB2LUW_SERVER,
                           DB2LUWDeployedImplementationType.DB2LUW_DATABASE_MANAGER,
                           "Database Management System (DBMS)",
                           PlaceholderProperty.SERVER_NAME.getPlaceholder(),
                           PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                           null,
                           new JDBCResourceConnectorProvider().getConnectorType().getGUID(),
                           "jdbc:db2://" +
                                   PlaceholderProperty.HOST_IDENTIFIER.getPlaceholder() + ":" +
                                   PlaceholderProperty.PORT_NUMBER.getPlaceholder() + "/" +
                                   DB2LUWPlaceholderProperty.DATABASE_NAME.getPlaceholder(),
                           Map.of(JDBCConfigurationProperty.DATABASE_NAME.getName(), DB2LUWPlaceholderProperty.DATABASE_NAME.getPlaceholder()),
                           PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                           SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                           new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                           PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                           null,
                           DB2LUWPlaceholderProperty.getDB2LUWServerPlaceholderPropertyTypes(),
                           ContentPackDefinition.DB2LUW_CONTENT_PACK),

    APACHE_ATLAS_TEMPLATE("fe6dce45-a978-4417-ab55-17f05b8bcea7",
                          AtlasDeployedImplementationType.APACHE_ATLAS_SERVER,
                          DeployedImplementationType.ASSET_CATALOG,
                          "Metadata Catalog",
                          PlaceholderProperty.SERVER_NAME.getPlaceholder(),
                          PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                          null,
                          new ApacheAtlasRESTProvider().getConnectorType().getGUID(),
                          PlaceholderProperty.HOST_URL.getPlaceholder() + ":" +
                                  PlaceholderProperty.PORT_NUMBER.getPlaceholder(),
                          null,
                          PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                          SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                          new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                          PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                          null,
                          PlaceholderProperty.getSecretServerPlaceholderPropertyTypes(),
                          ContentPackDefinition.APACHE_ATLAS_CONTENT_PACK),

    UNITY_CATALOG_SERVER_TEMPLATE(UnityCatalogTemplateType.OSS_UC_SERVER_TEMPLATE.getTemplateGUID(),
                                  UnityCatalogDeployedImplementationType.OSS_UNITY_CATALOG_SERVER,
                                  DeployedImplementationType.REST_API_MANAGER,
                                  "Unity Catalog REST API",
                                  PlaceholderProperty.SERVER_NAME.getPlaceholder(),
                                  PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                                  null,
                                  new OSSUnityCatalogResourceProvider().getConnectorType().getGUID(),
                                  PlaceholderProperty.HOST_URL.getPlaceholder() + ":" +
                                          PlaceholderProperty.PORT_NUMBER.getPlaceholder(),
                                  null,
                                  null,
                                  null,
                                  null,
                                  null,
                                  null,
                                  UnityCatalogPlaceholderProperty.getServerPlaceholderPropertyTypes(),
                                  ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK),

    DATABRICKS_UC_SERVER_TEMPLATE(UnityCatalogTemplateType.DB_UC_SERVER_TEMPLATE.getTemplateGUID(),
                                  UnityCatalogDeployedImplementationType.DB_UNITY_CATALOG_SERVER,
                                  DeployedImplementationType.REST_API_MANAGER,
                                  "Databricks Unity Catalog REST API",
                                  PlaceholderProperty.SERVER_NAME.getPlaceholder(),
                                  PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                                  null,
                                  new OSSUnityCatalogResourceProvider().getConnectorType().getGUID(),
                                  PlaceholderProperty.HOST_URL.getPlaceholder() + ":" +
                                          PlaceholderProperty.PORT_NUMBER.getPlaceholder(),
                                  null,
                                  PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                                  SecretsStorePurpose.REST_BEARER_TOKEN.getName(),
                                  new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                                  PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                                  null,
                                  UnityCatalogPlaceholderProperty.getSecureServerPlaceholderPropertyTypes(),
                                  ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK),

    KAFKA_SERVER_TEMPLATE(KafkaTemplateType.KAFKA_SERVER_TEMPLATE.getTemplateGUID(),
                          KafkaDeployedImplementationType.APACHE_KAFKA_SERVER,
                          KafkaDeployedImplementationType.APACHE_KAFKA_EVENT_BROKER,
                          OpenMetadataType.EVENT_BROKER.typeName,
                          PlaceholderProperty.SERVER_NAME.getPlaceholder(),
                          PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                          null,
                          new ApacheKafkaAdminProvider().getConnectorType().getGUID(),
                          PlaceholderProperty.HOST_IDENTIFIER.getPlaceholder() + ":" +
                                  PlaceholderProperty.PORT_NUMBER.getPlaceholder(),
                          null,
                          null,
                          null,
                          null,
                          null,
                          null,
                          KafkaPlaceholderProperty.getKafkaServerPlaceholderPropertyTypes(),
                          ContentPackDefinition.APACHE_KAFKA_CONTENT_PACK),

    /**
     * The generic server template - see GenericAssetTemplateType.  There is no connector type for a
     * generic server, so the connection records where the server is and how to authenticate with it.
     */
    SOFTWARE_SERVER_TEMPLATE(GenericAssetTemplateType.SOFTWARE_SERVER_TEMPLATE.getTemplateGUID(),
                             DeployedImplementationType.SOFTWARE_SERVER,
                             DeployedImplementationType.SOFTWARE_CAPABILITY,
                             PlaceholderProperty.CAPABILITY_NAME.getPlaceholder(),
                             PlaceholderProperty.SERVER_NAME.getPlaceholder(),
                             PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                             PlaceholderProperty.CONNECTION_USER_ID.getPlaceholder(),
                             null,
                             PlaceholderProperty.NETWORK_ADDRESS.getPlaceholder(),
                             null,
                             PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                             SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                             new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                             PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                             null,
                             GenericAssetTemplateType.SOFTWARE_SERVER_TEMPLATE.getPlaceholders(),
                             ContentPackDefinition.CORE_CONTENT_PACK),

    /**
     * The generic platform template - see GenericAssetTemplateType.  There is no connector type for a
     * generic server, so the connection records where the server is and how to authenticate with it.
     */
    SOFTWARE_PLATFORM_TEMPLATE(GenericAssetTemplateType.SOFTWARE_PLATFORM_TEMPLATE.getTemplateGUID(),
                               DeployedImplementationType.SOFTWARE_PLATFORM,
                               DeployedImplementationType.SOFTWARE_CAPABILITY,
                               PlaceholderProperty.CAPABILITY_NAME.getPlaceholder(),
                               PlaceholderProperty.SERVER_NAME.getPlaceholder(),
                               PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                               PlaceholderProperty.CONNECTION_USER_ID.getPlaceholder(),
                               null,
                               PlaceholderProperty.NETWORK_ADDRESS.getPlaceholder(),
                               null,
                               PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholder(),
                               SecretsStorePurpose.REST_BASIC_AUTHENTICATION.getName(),
                               new YAMLSecretsStoreProvider().getConnectorType().getGUID(),
                               PlaceholderProperty.SECRETS_STORE.getPlaceholder(),
                               null,
                               GenericAssetTemplateType.SOFTWARE_PLATFORM_TEMPLATE.getPlaceholders(),
                               ContentPackDefinition.CORE_CONTENT_PACK),

    ;


    private final String                               guid;
    private final DeployedImplementationTypeDefinition deployedImplementationType;
    private final DeployedImplementationTypeDefinition softwareCapabilityType;
    private final String                               softwareCapabilityName;
    private final String                               serverName;
    private final String                               description;
    private final String                               userId;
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


    /**
     * Construct the description of the template.
     *
     * @param guid                             fixed unique identifier
     * @param deployedImplementationType       deployed implementation type for the technology
     * @param softwareCapabilityType           type of the associated capability
     * @param softwareCapabilityName           name for the associated capability
     * @param serverName                       name for the server
     * @param description                      description for the server
     * @param userId                           userId for the connection
     * @param connectorTypeGUID                connector type to link to the connection
     * @param networkAddress                   network address for the endpoint
     * @param configurationProperties          additional properties for the connection
     * @param secretsCollectionName            name of collection of secrets to use in the secrets store
     * @param secretsStorePurpose              type of authentication information provided by the secrets store
     * @param secretsStoreConnectorTypeGUID    optional connector type for secrets store
     * @param secretsStoreFileName             location of the secrets store
     * @param replacementAttributeTypes        attributes that should have a replacement value to successfully use the template
     * @param placeholderPropertyTypes         placeholder variables used in the supplied parameters
     * @param contentPackDefinition            which content pack does this server belong?
     */
    SoftwareServerTemplateDefinition(String                               guid,
                                     DeployedImplementationTypeDefinition deployedImplementationType,
                                     DeployedImplementationTypeDefinition softwareCapabilityType,
                                     String                               softwareCapabilityName,
                                     String                               serverName,
                                     String                               description,
                                     String                               userId,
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
        this.guid                          = guid;
        this.deployedImplementationType    = deployedImplementationType;
        this.softwareCapabilityType        = softwareCapabilityType;
        this.softwareCapabilityName        = softwareCapabilityName;
        this.serverName                    = serverName;
        this.description                   = description;
        this.userId                        = userId;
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
     * Return the unique name to use in the template.
     *
     * @return string
     */
    public String getQualifiedName()
    {
        return deployedImplementationType.getDeployedImplementationType() + "::" + serverName;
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
        return "Create a " + deployedImplementationType.getDeployedImplementationType() + " " + deployedImplementationType.getAssociatedTypeName() + " with an associated SoftwareCapability and Connection.";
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
     * Return the type of associated capability.
     *
     * @return enum
     */
    public DeployedImplementationTypeDefinition getSoftwareCapabilityType()
    {
        return softwareCapabilityType;
    }


    /**
     * Return the name for the associated capability.
     *
     * @return string
     */
    public String getSoftwareCapabilityName()
    {
        return softwareCapabilityName;
    }


    /**
     * Return the name of the server.
     *
     * @return string
     */
    public String getServerName()
    {
        return serverName;
    }


    /**
     * Return the server description.
     *
     * @return string
     */
    public String getServerDescription()
    {
        return description;
    }


    /**
     * Return the user id for tha connection.
     *
     * @return string
     */
    public String getUserId()
    {
        return userId;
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
