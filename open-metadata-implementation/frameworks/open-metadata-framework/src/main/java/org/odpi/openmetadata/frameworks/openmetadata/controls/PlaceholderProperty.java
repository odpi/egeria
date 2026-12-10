/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.controls;


import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.PlaceholderPropertyType;
import org.odpi.openmetadata.frameworks.openmetadata.types.DataType;

import java.util.ArrayList;
import java.util.List;

/**
 * PlaceholderProperty provides some standard definitions for placeholder properties used to pass properties
 * to services that use templates.
 */
public enum PlaceholderProperty
{
    /**
     * The host IP address or domain name.
     */
    HOST_IDENTIFIER ("hostIdentifier", "The host IP address or domain name.", DataType.STRING.getDisplayName(), "coconet.com"),

    /**
     * The host IP address or domain name.
     */
    HOST_URL ("hostURL", "The host IP address or domain name of the server with the HTTP protocol prefix.", DataType.STRING.getDisplayName(), "https://coconet.com"),

    /**
     * The number of the port to use to connect to a service.
     */
    PORT_NUMBER ("portNumber", "The number of the port to use to connect to a service.", DataType.STRING.getDisplayName(), "1234"),

    /**
     * The network address of the server
     */
    SERVER_NETWORK_ADDRESS("serverNetworkAddress", "The network address of the server.", DataType.STRING.getDisplayName(), "http://localhost:8080"),

    /**
     * The network address used to connect to the resource.
     */
    NETWORK_ADDRESS("networkAddress", "The network address used to connect to the resource - for example a URL, or a host name and port number.", DataType.STRING.getDisplayName(), "https://coconet.com:8080"),

    /**
     * The name of the software capability that describes the function supported by the software server or platform.
     */
    CAPABILITY_NAME("capabilityName", "The name of the software capability that describes the function supported by the software server or platform.", DataType.STRING.getDisplayName(), "Payroll Services"),

    /**
     * The name of the operation to append onto the server host name/port number, or set it to an empty string if not needed.
     */
    API_OPERATION("apiOperation", "The name of the operation to append onto the server host name/port number, or set it to an empty string if not needed.", DataType.STRING.getDisplayName(), "/api/v1/lineage"),

    /**
     * The userId to store in the userId attribute of the connection.
     */
    CONNECTION_USER_ID ("connectionUserId",
                        "The userId to store in the userId attribute of the connection.",
                        DataType.STRING.getDisplayName(),
                        "user1"),

    /**
     * The name of the server being catalogued.
     */
    SERVER_NAME ("serverName", "The name of the server being catalogued.", DataType.STRING.getDisplayName(), "myServer"),

    /**
     * The name of the associated organization.
     */
    ORGANIZATION_NAME ("organizationName", "The name of the associated organization.", DataType.STRING.getDisplayName(), "Coco Pharmaceuticals"),

    /**
     * The name of the server being catalogued.
     */
    SERVER_ID ("serverId", "The local identifier of the server being catalogued.", DataType.STRING.getDisplayName(), "myServer"),

    /**
     * The name of the schema being catalogued.
     */
    SCHEMA_NAME ("schemaName", "The name of the schema being catalogued.", DataType.STRING.getDisplayName(), "MyServer.schema"),

    /**
     * The name of the database table being catalogued.
     */
    TABLE_NAME ("tableName", "The name of the database table being catalogued.", "string", "my_table"),

    /**
     * Provides an optional description used when defining the table.
     */
    TABLE_DESCRIPTION ("tableDescription",
                       "Provides an optional description used when defining the table.",
                       DataType.STRING.getDisplayName(),
                       "This table is used to store selected open metadata values."),

    /**
     * The display name is used to identify the element.
     */
    DISPLAY_NAME("displayName",
                 "The display name is used to identify the element.  It does not need to be unique, but it should help someone know what the element is about.",
                 DataType.STRING.getDisplayName(),
                 "myDataSet"),

    /**
     * The description of the element to help a consumer understand its content and purpose.
     */
    DESCRIPTION ("description",
                 "The description of the element to help a consumer understand its content and purpose.",
                 DataType.STRING.getDisplayName(),
                 "This file contains a week's worth of patient data for the Teddy Bear Drop Foot clinical trial."),

    /**
     * The string version identifier for the element.  This is typically of the form Vx.y.z where x is the major version number, y is the minor version number, and z is an option patch identifier.
     */
    VERSION_IDENTIFIER ("versionIdentifier",
                        "The string version identifier for the element.  This is typically of the form Vx.y.z where x is the major version number, y is the minor version number, and z is an option patch identifier.",
                        DataType.STRING.getDisplayName(),
                        "6.4-SNAPSHOT"),

    /**
     * The string version identifier for the element.  This is typically of the form Vx.y.z where x is the major version number, y is the minor version number, and z is an option patch identifier.
     */
    IDENTIFIER ("identifier",
                "The string identifier for the element.  It is often an identifier from an external system.",
                DataType.STRING.getDisplayName(),
                "MY-ASSET"),


    /**
     * The technical identifier for the element.  It is often an identifier from the owning technology platform.
     */
    RESOURCE_NAME ("resourceName",
                "The technical identifier for the element.  It is often an identifier from the owning technology platform.",
                DataType.STRING.getDisplayName(),
                "my_asset"),

    /**
     * The namespace that the resource name is unique within - for example, the OpenLineage namespace of a dataset
     * or job, such as postgres://host:5432.
     */
    NAMESPACE_PATH ("namespacePath",
                    "The namespace that the resource name is unique within - for example, the OpenLineage namespace of a dataset or job, such as postgres://host:5432.",
                    DataType.STRING.getDisplayName(),
                    "snowflake://myorg-myaccount"),

    /**
     * The technology type for the element.
     */
    DEPLOYED_IMPLEMENTATION_TYPE ("deployedImplementationType",
                   "The technology type for the element.",
                   DataType.STRING.getDisplayName(),
                   "CSV File"),

    /**
     * The unique identifier of the home metadata collection for associated elements.
     */
    MANAGED_METADATA_COLLECTION_ID("managedMetadataCollectionId",
                                   "The unique identifier of the home metadata collection for associated elements.",
                                   DataType.STRING.getDisplayName(),
                                   "cde571c8-aaee-46d8-b802-0eb1982e1a3e"),

    /**
     * What is the scope of influence of this element?
     */
    SCOPE("scope",
          "What is the scope of influence of this element?",
          DataType.STRING.getDisplayName(),
          "Company-wide"),

    /**
     * What is the mechanism/approach used to exchange data/control?
     */
    INTEGRATION_STYLE("integrationStyle",
          "What is the mechanism/approach used to exchange data/control?",
          DataType.STRING.getDisplayName(),
          "Data Pipeline"),

    /**
     * The description of the element to help a consumer understand its content and purpose.
     */
    SECRETS_STORE ("secretsStorePathName",
                        "The full path name to the secrets store file where the secrets collection for this server is located.",
                        DataType.STRING.getDisplayName(),
                        "secrets/integration.omsecrets"),


    /**
     * The name used to identify the collection of secrets that a particular connector is using.
     */
    SECRETS_COLLECTION_NAME ("secretsCollectionName",
                             "The name used to identify the collection of secrets that a particular connector is using.",
                             DataType.STRING.getDisplayName(),
                             "local-postgres-db"),


    /**
     * The formula used to populate the data set.
     */
    FORMULA("formula", "The formula used to populate the data set.", DataType.STRING.getDisplayName(), null),

    /**
     * The language/format used in the data set's formula.
     */
    FORMULA_TYPE("formulaType", "The language/format used in the data set's formula.", DataType.STRING.getDisplayName(), null),

    /**
     * The full pathname of the file including the directory names, file name and file extension.
     */
    FILE_SYSTEM_NAME ("fileSystemName", "The unique name for the file system that this file/directory belongs.  It may be a machine name or a URL to a remote file store.", DataType.STRING.getDisplayName(), null),

    /**
     * The format standard used in the file system.
     */
    FORMAT ("format", "The format standard used in the file system.", DataType.STRING.getDisplayName(), "APFS"),

    /**
     * Is encryption enabled on this file system? If known, what type of encryption?
     */
    ENCRYPTION ("encryption", "Is encryption enabled on this file system? If known, what type of encryption?", DataType.STRING.getDisplayName(), "Not Enabled"),

    /**
     * The canonical pathname of the directory including the parent directory names.
     */
    DIRECTORY_PATH_NAME ("directoryPathName", "The canonical path name of the directory including the parent directory names.", DataType.STRING.getDisplayName(), "/a/b/myFiles"),

    /**
     * The path name of the directory used to access it on the file system.
     */
    DIRECTORY_ADDRESS ("directoryAddress", "The path name of the directory used to access it on the file system.  This is the value that goes in the asset's endpoint.", DataType.STRING.getDisplayName(), "."),

    /**
     * The name of the leaf directory, without its enclosing directories.
     */
    DIRECTORY_NAME("directoryName", "The name of the leaf directory, without its enclosing directories.", DataType.STRING.getDisplayName(), "myFiles"),

    /**
     * The canonical pathname of the file including the directory names, file name, and file extension.
     */
    FILE_PATH_NAME ("filePathName", "The canonical path name of the file including the directory names, file name and optional file extension, if applicable.", DataType.STRING.getDisplayName(), "/a/b/myFiles/myFile.txt"),

    /**
     * The full pathname of the file including the directory names, file name, and file extension.
     */
    FILE_ADDRESS ("fileAddress", "The path name of the file used to access it from the file system.   This is the value that goes in the asset's endpoint.", DataType.STRING.getDisplayName(), "./myFile.txt"),

    /**
     * The short name of the file with its extension but without the directory names.
     */
    FILE_NAME("fileName", "The short name of the file with its extension but without the directory names.", DataType.STRING.getDisplayName(), "myFile.txt"),

    /**
     * The logical file type of the file.
     */
    FILE_TYPE("fileType",
              "The logical file type of the file.",
              DataType.STRING.getDisplayName(),
              "Text File"),

    /**
     * The postfix identifier in the file name that indicates the format of the file.
     */
    FILE_EXTENSION ("fileExtension",
                    "The postfix identifier in the file name that indicates the format of the file.",
                    DataType.STRING.getDisplayName(),
                    "txt"),

    /**
     * The encoding scheme used on the file.
     */
    FILE_ENCODING ("fileEncoding",
                   "The encoding scheme used on the file.",
                   DataType.STRING.getDisplayName(),
                   "JSON"),

    /**
     * The programming language used to encode the file.
     */
    PROGRAMMING_LANGUAGE ("programmingLanguage",
                          "The programming language used to encode the file.",
                          DataType.STRING.getDisplayName(),
                          "Java"),

    /**
     * Descriptive metadata values embedded within the file.
     */
    EMBEDDED_METADATA ("embeddedMetadata",
                       "Descriptive metadata values embedded within the file.",
                       "map<string, string>",
                       null),

    /**
     * The date that the file was created.
     */
    CREATION_DATE ("dateCreated",
                  "The date that the file was created.",
                  DataType.STRING.getDisplayName(),
                  null),

    /**
     * The date that the file was created.
     */
    LAST_UPDATE_DATE ("dateLastModified",
                   "The date that the file was last changed.",
                   DataType.STRING.getDisplayName(),
                   null),

    LAST_ACCESSED_DATE ("dateLastAccessed",
                        "The date that the file was last read.",
                        DataType.STRING.getDisplayName(),
                        null),

    /**
     * The date/time that the data/resource was received.
     */
    RECEIVED_DATE("dateReceived", "The date/time that the data/resource was received.", DataType.STRING.getDisplayName(), "2024-07-10T16:11:09"),
    

    /**
     * The unique (qualified) name of a root schema type to describe the data schema (structure/specification) that this element works with.
     */
    ROOT_SCHEMA_TYPE_QUALIFIED_NAME("rootSchemaTypeQualifiedName",
                                    "The unique (qualified) name of a root schema type to describe the data schema (structure/specification) that this element works with.", 
                                    DataType.STRING.getDisplayName(),
                                    "DeployedAPI:CreateNewCustomerFunctionSpecification"),

    ;

    public final String           name;
    public final String           description;
    public final String           dataType;
    public final String           example;


    /**
     * Create a specific Enum constant.
     *
     * @param name name of the placeholder property
     * @param description description of the placeholder property
     * @param dataType type of value of the placeholder property
     * @param example example of the placeholder property
     */
    PlaceholderProperty(String name,
                        String description,
                        String dataType,
                        String example)
    {
        this.name        = name;
        this.description = description;
        this.dataType    = dataType;
        this.example     = example;
    }


    /**
     * Return the name of the placeholder property.
     *
     * @return string name
     */
    public String getName()
    {
        return name;
    }

    /**
     * Return the placeholder to use when building templates.
     *
     * @return placeholder property
     */
    public String getPlaceholder()
    {
        return "~{" + name + "}~";
    }

    /**
     * Return the description of the placeholder property.
     *
     * @return text
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Return the data type for the placeholder property.
     *
     * @return data type name
     */
    public String getDataType()
    {
        return dataType;
    }


    /**
     * Return an example of the placeholder property to help users understand how to set it up.
     *
     * @return example
     */
    public String getExample()
    {
        return example;
    }


    /**
     * Retrieve the placeholder properties used by an information supply chain template.
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getInformationSupplyChainPlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(PlaceholderProperty.DISPLAY_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.DESCRIPTION.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.IDENTIFIER.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.SCOPE.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Retrieve the placeholder properties used by a solution blueprint template.
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getSolutionBlueprintPlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(PlaceholderProperty.DISPLAY_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.DESCRIPTION.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.IDENTIFIER.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Retrieve all the defined placeholder properties
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getHostPlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(PlaceholderProperty.HOST_URL.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.PORT_NUMBER.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.DISPLAY_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.DESCRIPTION.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholderType());

        return placeholderPropertyTypes;
    }




    /**
     * Retrieve all the defined placeholder properties
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getHTTPEndpointPlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(PlaceholderProperty.HOST_URL.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.PORT_NUMBER.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.API_OPERATION.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.SERVER_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.DESCRIPTION.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Retrieve all the defined placeholder properties
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getServerWithUserIdOnlyPlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(PlaceholderProperty.HOST_URL.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.PORT_NUMBER.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.CONNECTION_USER_ID.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.SERVER_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.RESOURCE_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.DESCRIPTION.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Retrieve all the defined placeholder properties
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getSecretServerPlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(PlaceholderProperty.HOST_URL.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.PORT_NUMBER.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.SERVER_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.RESOURCE_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.DESCRIPTION.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.SECRETS_STORE.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.SECRETS_COLLECTION_NAME.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Retrieve the Kafka Topic defined placeholder properties
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getFileSystemPlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(HOST_IDENTIFIER.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_SYSTEM_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(DESCRIPTION.getPlaceholderType());
        placeholderPropertyTypes.add(VERSION_IDENTIFIER.getPlaceholderType());
        placeholderPropertyTypes.add(FORMAT.getPlaceholderType());
        placeholderPropertyTypes.add(ENCRYPTION.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Retrieve all the defined placeholder properties
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getDataStorePlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(PlaceholderProperty.HOST_URL.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.PORT_NUMBER.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.DISPLAY_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.DESCRIPTION.getPlaceholderType());
        placeholderPropertyTypes.add(PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Retrieve all the defined placeholder properties for directories (file folder)
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getDataSetPlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(DISPLAY_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(DESCRIPTION.getPlaceholderType());
        placeholderPropertyTypes.add(VERSION_IDENTIFIER.getPlaceholderType());
        placeholderPropertyTypes.add(FORMULA.getPlaceholderType());
        placeholderPropertyTypes.add(FORMULA_TYPE.getPlaceholderType());

        return placeholderPropertyTypes;
    }



    /**
     * Retrieve the placeholder properties for a resource identified by its resource name within a namespace (for
     * example a dataset or job identified by OpenLineage).
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getResourcePlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(DISPLAY_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(DESCRIPTION.getPlaceholderType());
        placeholderPropertyTypes.add(VERSION_IDENTIFIER.getPlaceholderType());
        placeholderPropertyTypes.add(RESOURCE_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(NAMESPACE_PATH.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Retrieve the placeholder properties for a file identified by its resource name within a namespace.
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getFileResourcePlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = getResourcePlaceholderPropertyTypes();

        placeholderPropertyTypes.add(FILE_PATH_NAME.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Retrieve the placeholder properties for a folder identified by its resource name within a namespace.
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getFolderResourcePlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = getResourcePlaceholderPropertyTypes();

        placeholderPropertyTypes.add(DIRECTORY_PATH_NAME.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Retrieve the placeholder properties for a file on a local or mounted file system.  As well as its resource
     * name within a namespace, the file has the logical name of its file system, so that it is named in the same
     * way as the files catalogued by the files connectors: {typeName}::{fileSystemName}:{filePathName}.
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getLocalFileResourcePlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = getFileResourcePlaceholderPropertyTypes();

        placeholderPropertyTypes.add(FILE_SYSTEM_NAME.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Retrieve the placeholder properties for a folder on a local or mounted file system.  As well as its resource
     * name within a namespace, the folder has the logical name of its file system, so that it is named in the same
     * way as the folders catalogued by the files connectors: {typeName}::{fileSystemName}:{directoryPathName}.
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getLocalFolderResourcePlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = getFolderResourcePlaceholderPropertyTypes();

        placeholderPropertyTypes.add(FILE_SYSTEM_NAME.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Retrieve all the defined placeholder properties for data files
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getDataFilesPlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(FILE_SYSTEM_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_PATH_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_TYPE.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_EXTENSION.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_ENCODING.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_ADDRESS.getPlaceholderType());
        placeholderPropertyTypes.add(VERSION_IDENTIFIER.getPlaceholderType());
        placeholderPropertyTypes.add(DESCRIPTION.getPlaceholderType());
        placeholderPropertyTypes.add(DEPLOYED_IMPLEMENTATION_TYPE.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Retrieve all the defined placeholder properties for data files
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getMediaFilesPlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(FILE_SYSTEM_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_PATH_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_TYPE.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_EXTENSION.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_ENCODING.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_ADDRESS.getPlaceholderType());
        placeholderPropertyTypes.add(EMBEDDED_METADATA.getPlaceholderType());
        placeholderPropertyTypes.add(VERSION_IDENTIFIER.getPlaceholderType());
        placeholderPropertyTypes.add(DESCRIPTION.getPlaceholderType());
        placeholderPropertyTypes.add(DEPLOYED_IMPLEMENTATION_TYPE.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Retrieve all the defined placeholder properties for directories (file folder)
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getFolderPlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(FILE_SYSTEM_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(DIRECTORY_PATH_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(DIRECTORY_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(DIRECTORY_ADDRESS.getPlaceholderType());
        placeholderPropertyTypes.add(VERSION_IDENTIFIER.getPlaceholderType());
        placeholderPropertyTypes.add(DESCRIPTION.getPlaceholderType());
        placeholderPropertyTypes.add(DEPLOYED_IMPLEMENTATION_TYPE.getPlaceholderType());

        return placeholderPropertyTypes;
    }


    /**
     * Retrieve all the defined placeholder properties for files associated with software
     *
     * @return list of placeholder property types
     */
    public static List<PlaceholderPropertyType> getSoftwareFilesPlaceholderPropertyTypes()
    {
        List<PlaceholderPropertyType> placeholderPropertyTypes = new ArrayList<>();

        placeholderPropertyTypes.add(FILE_SYSTEM_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_PATH_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_NAME.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_TYPE.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_EXTENSION.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_ENCODING.getPlaceholderType());
        placeholderPropertyTypes.add(FILE_ADDRESS.getPlaceholderType());
        placeholderPropertyTypes.add(PROGRAMMING_LANGUAGE.getPlaceholderType());
        placeholderPropertyTypes.add(VERSION_IDENTIFIER.getPlaceholderType());
        placeholderPropertyTypes.add(DESCRIPTION.getPlaceholderType());
        placeholderPropertyTypes.add(DEPLOYED_IMPLEMENTATION_TYPE.getPlaceholderType());

        return placeholderPropertyTypes;
    }

    /**
     * Return a summary of this enum to use in a service provider.
     *
     * @return placeholder property type
     */
    public PlaceholderPropertyType getPlaceholderType()
    {
        PlaceholderPropertyType placeholderPropertyType = new PlaceholderPropertyType();

        placeholderPropertyType.setName(name);
        placeholderPropertyType.setDescription(description);
        placeholderPropertyType.setDataType(dataType);
        placeholderPropertyType.setExample(example);
        placeholderPropertyType.setRequired(true);

        return placeholderPropertyType;
    }


    /**
     * Output of this enum class and main value.
     *
     * @return string showing enum value
     */
    @Override
    public String toString()
    {
        return "PlaceholderProperty{ name=" + name + "}";
    }
}
