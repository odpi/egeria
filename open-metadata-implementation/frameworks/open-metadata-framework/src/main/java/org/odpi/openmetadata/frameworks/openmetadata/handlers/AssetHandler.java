/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.handlers;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.controls.TabularFileConfigurationProperty;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ActivityStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ContentStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeploymentStatus;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.actions.ToDoProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.collections.ReportRunOfProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementOriginCategory;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.*;
import org.odpi.openmetadata.frameworks.openmetadata.mermaid.AssetGraphMermaidGraphBuilder;
import org.odpi.openmetadata.frameworks.openmetadata.mermaid.AssetLineageGraphMermaidGraphBuilder;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.actors.AssignmentScopeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.apis.APIEndpointProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.CSVFileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.FolderHierarchyProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.LinkedFileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.NestedFileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.infrastructure.HostClusterMemberProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.infrastructure.DeployedOnProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.metadatarepositories.MetadataCollectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.ProcessHierarchyProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.ProcessProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.actions.ActionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.actions.ActionRequesterProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.actions.ActionTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.connectors.CatalogTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.ConnectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.EndpointProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.lineage.LineageRelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.TypeEmbeddedAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.tabular.TabularFileColumnProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.tabular.TabularSchemaTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwarecapabilities.SupportedSoftwareCapabilityProperties;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.AssignmentType;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.FileType;
import org.odpi.openmetadata.frameworks.openmetadata.search.*;
import org.odpi.openmetadata.frameworks.openmetadata.types.DataType;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.topics.AssociatedLogProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.ProcessPortProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.ArchiveContentsProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.LinkedMediaProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.ResourcePermissionsProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.SecretsCollectionSecurityListProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.UserAccountProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.AuditLogProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.LineageLogProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.MeteringLogProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.SecurityLogProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.ExceptionBacklogProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.LogAnalysisProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.apis.ListenerInterfaceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.apis.PublisherInterfaceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.apis.RequestResponseInterfaceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.operatingplatforms.CloudPlatformProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.operatingplatforms.CloudProviderProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.operatingplatforms.CloudTenantProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.UserAccountProfileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.PortDelegationProperties;

/**
 * AssetHandler provides methods to define all types of assets and their relationships
 */
public class AssetHandler extends OpenMetadataHandlerBase
{
    private final ConnectionHandler      connectionHandler;
    private final EndpointHandler        endpointHandler;
    private final SchemaTypeHandler      schemaTypeHandler;
    private final SchemaAttributeHandler schemaAttributeHandler;

    private final static String folderDivider = "/";
    private final static String fileSystemDivider    = "://";
    private final static String fileExtensionDivider = "\\.";

    /**
     * Create a new handler.
     *
     * @param localServerName        name of this server (view server)
     * @param auditLog               logging destination
     * @param localServiceName       local service name
     * @param openMetadataClient     access to open metadata
     */
    public AssetHandler(String             localServerName,
                        AuditLog           auditLog,
                        String             localServiceName,
                        OpenMetadataClient openMetadataClient)
    {
        super(localServerName,
              auditLog,
              localServiceName,
              openMetadataClient,
              OpenMetadataType.ASSET.typeName);

        connectionHandler      = new ConnectionHandler(localServerName, auditLog, localServiceName, openMetadataClient);
        endpointHandler        = new EndpointHandler(localServerName, auditLog, localServiceName, openMetadataClient);
        schemaTypeHandler      = new SchemaTypeHandler(localServerName, auditLog, localServiceName, openMetadataClient);
        schemaAttributeHandler = new SchemaAttributeHandler(localServerName, auditLog, localServiceName, openMetadataClient);
    }


    /**
     * Create a new handler.
     *
     * @param localServerName        name of this server (view server)
     * @param auditLog               logging destination
     * @param localServiceName       local service name
     * @param openMetadataClient     access to open metadata
     * @param assetTypeName          subtype of asset to control handler
     */
    public AssetHandler(String             localServerName,
                        AuditLog           auditLog,
                        String             localServiceName,
                        OpenMetadataClient openMetadataClient,
                        String             assetTypeName)
    {
        super(localServerName,
              auditLog,
              localServiceName,
              openMetadataClient,
              assetTypeName);

        connectionHandler      = new ConnectionHandler(localServerName, auditLog, localServiceName, openMetadataClient);
        endpointHandler        = new EndpointHandler(localServerName, auditLog, localServiceName, openMetadataClient);
        schemaTypeHandler      = new SchemaTypeHandler(localServerName, auditLog, localServiceName, openMetadataClient);
        schemaAttributeHandler = new SchemaAttributeHandler(localServerName, auditLog, localServiceName, openMetadataClient);
    }


    /**
     * Create a new handler.
     *
     * @param template        properties to copy
     * @param specificTypeName   subtype to control handler
     */
    public AssetHandler(AssetHandler template,
                        String       specificTypeName)
    {
        super(template, specificTypeName);

        connectionHandler      = new ConnectionHandler(localServerName, auditLog, localServiceName, openMetadataClient);
        endpointHandler        = new EndpointHandler(localServerName, auditLog, localServiceName, openMetadataClient);
        schemaTypeHandler      = new SchemaTypeHandler(localServerName, auditLog, localServiceName, openMetadataClient);
        schemaAttributeHandler = new SchemaAttributeHandler(localServerName, auditLog, localServiceName, openMetadataClient);
    }


    /**
     * Create a new asset.
     *
     * @param userId                       userId of the user making the request.
     * @param newElementOptions details of the element to create
     * @param initialClassifications map of classification names to classification properties to include in the entity creation request
     * @param properties                   properties for the new element.
     * @param parentRelationshipProperties properties to include in parent relationship
     * @return unique identifier of the newly created element
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String createAsset(String                                userId,
                              NewElementOptions                     newElementOptions,
                              Map<String, ClassificationProperties> initialClassifications,
                              AssetProperties                       properties,
                              RelationshipProperties                parentRelationshipProperties) throws InvalidParameterException,
                                                                                                         PropertyServerException,
                                                                                                         UserNotAuthorizedException
    {
        final String methodName = "createAsset";

        return super.createNewElement(userId,
                                      newElementOptions,
                                      initialClassifications,
                                      properties,
                                      parentRelationshipProperties,
                                      methodName);
    }


    /**
     * Add a simple asset description linked to a connection object for a CSV file.
     *
     * @param userId calling user
     * @param displayName display name for the file in the catalog
     * @param description description of the file in the catalog
     * @param pathName full path of the file - used to access the file through the connector
     * @param columnHeaders does the first line of the file contain the column names. If not pass the list of column headers.
     * @param delimiterCharacter what is the delimiter character - null for default of comma
     * @param quoteCharacter what is the character to group a field that contains delimiter characters
     * @param versionIdentifier version identifier to use in the metadata elements
     * @param connectorTypeGUID optional connector type to indicate that a connection should be created
     * @param newElementOptions options to control the create process
     *
     * @return list of GUIDs from the top level to the root of the pathname
     *
     * @throws InvalidParameterException full path or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public  String  addCSVFileToCatalog(String            userId,
                                        String            displayName,
                                        String            description,
                                        String            pathName,
                                        List<String>      columnHeaders,
                                        Character         delimiterCharacter,
                                        Character         quoteCharacter,
                                        String            versionIdentifier,
                                        String            connectorTypeGUID,
                                        NewElementOptions newElementOptions) throws InvalidParameterException,
                                                                                    UserNotAuthorizedException,
                                                                                    PropertyServerException
    {
        final String methodName = "addCSVFileToCatalog";

        final String pathParameterName = "pathName";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateMandatoryName(pathName, pathParameterName, methodName);

        String fileType = FileType.CSV_FILE.getFileTypeName();
        String fileName = this.getFileName(pathName);
        String fileExtension = this.getFileExtension(pathName);

        if (delimiterCharacter == null)
        {
            delimiterCharacter = ',';
        }

        if (quoteCharacter == null)
        {
            quoteCharacter = '\"';
        }

        CSVFileProperties csvFileProperties = new CSVFileProperties();

        csvFileProperties.setQualifiedName(this.createFileQualifiedName(OpenMetadataType.CSV_FILE.typeName,
                                                                        null,
                                                                        pathName,
                                                                        "V1.0"));
        csvFileProperties.setDisplayName(displayName);
        csvFileProperties.setDescription(description);
        csvFileProperties.setResourceName(pathName);
        csvFileProperties.setContentStatus(ContentStatus.ACTIVE);
        csvFileProperties.setVersionIdentifier(versionIdentifier);
        csvFileProperties.setPathName(pathName);
        csvFileProperties.setFileName(fileName);
        csvFileProperties.setFileExtension(fileExtension);
        csvFileProperties.setFileType(fileType);
        csvFileProperties.setDelimiterCharacter(delimiterCharacter.toString());
        csvFileProperties.setQuoteCharacter(quoteCharacter.toString());


        String fileAssetGUID = this.createAsset(userId,
                                                newElementOptions,
                                                null,
                                                csvFileProperties,
                                                null);

        NewElementOptions newRelatedElementOptions = new NewElementOptions(newElementOptions);

        newRelatedElementOptions.setIsOwnAnchor(false);
        if (newRelatedElementOptions.getAnchorGUID() == null)
        {
            newRelatedElementOptions.setAnchorGUID(fileAssetGUID);
        }


        if (connectorTypeGUID != null)
        {
            newRelatedElementOptions.setParentGUID(fileAssetGUID);
            newRelatedElementOptions.setParentAtEnd1(true);
            newRelatedElementOptions.setParentRelationshipTypeName(OpenMetadataType.RESOURCE_CONNECTION_RELATIONSHIP.typeName);

            ConnectionProperties connectionProperties = new ConnectionProperties();

            connectionProperties.setQualifiedName(csvFileProperties.getQualifiedName() + "_connection");
            connectionProperties.setDisplayName("Connection for CSV File: " + displayName);
            connectionProperties.setVersionIdentifier(versionIdentifier);

            Map<String, Object>  configurationProperties = new HashMap<>();

            configurationProperties.put(TabularFileConfigurationProperty.DELIMITER_CHARACTER.getName(), delimiterCharacter);
            configurationProperties.put(TabularFileConfigurationProperty.QUOTE_CHARACTER.getName(), quoteCharacter);

            if (columnHeaders != null)
            {
                configurationProperties.put(TabularFileConfigurationProperty.COLUMN_NAMES.getName(), columnHeaders);
            }

            connectionProperties.setConfigurationProperties(configurationProperties);

            String connectionGUID = connectionHandler.createConnection(userId,
                                                                       newRelatedElementOptions,
                                                                       null,
                                                                       connectionProperties,
                                                                       null);

            connectionHandler.linkConnectionConnectorType(userId,
                                                          connectionGUID,
                                                          connectorTypeGUID,
                                                          new MakeAnchorOptions(newRelatedElementOptions),
                                                          null);

            newRelatedElementOptions.setParentGUID(connectionGUID);
            newRelatedElementOptions.setParentAtEnd1(true);
            newRelatedElementOptions.setParentRelationshipTypeName(OpenMetadataType.CONNECT_TO_ENDPOINT_RELATIONSHIP.typeName);

            EndpointProperties endpointProperties = new EndpointProperties();

            endpointProperties.setQualifiedName(csvFileProperties.getQualifiedName() + "_endpoint");
            endpointProperties.setDisplayName("Endpoint for CSV File: " + displayName);
            endpointProperties.setVersionIdentifier(versionIdentifier);
            endpointProperties.setNetworkAddress(pathName);

            endpointHandler.createEndpoint(userId,
                                           newRelatedElementOptions,
                                           null,
                                           endpointProperties,
                                           null);
        }

        if ((columnHeaders != null) && (! columnHeaders.isEmpty()))
        {
            newRelatedElementOptions.setParentGUID(fileAssetGUID);
            newRelatedElementOptions.setParentAtEnd1(true);
            newRelatedElementOptions.setParentRelationshipTypeName(OpenMetadataType.SCHEMA_RELATIONSHIP.typeName);

            TabularSchemaTypeProperties rootSchemaTypeProperties = new TabularSchemaTypeProperties();

            rootSchemaTypeProperties.setQualifiedName(csvFileProperties.getQualifiedName() + "_schemaType");
            rootSchemaTypeProperties.setDisplayName("SchemaType for CSV File: " + displayName);
            rootSchemaTypeProperties.setVersionIdentifier(versionIdentifier);

            String rootSchemaTypeGUID = schemaTypeHandler.createSchemaType(userId,
                                                                           newRelatedElementOptions,
                                                                           null,
                                                                           rootSchemaTypeProperties,
                                                                           null);

            newRelatedElementOptions.setParentGUID(rootSchemaTypeGUID);
            newRelatedElementOptions.setParentAtEnd1(true);
            newRelatedElementOptions.setParentRelationshipTypeName(OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName);

            int columnCount = 0;
            for (String columnName : columnHeaders)
            {
                if (columnName != null)
                {
                    String columnQualifiedName = pathName + "::" + columnName + "::" + columnCount;
                    String columnDisplayName = columnName + "::" + columnCount;

                    TabularFileColumnProperties columnProperties = new TabularFileColumnProperties();

                    columnProperties.setQualifiedName(columnQualifiedName);
                    columnProperties.setDisplayName(columnDisplayName);
                    columnProperties.setVersionIdentifier(versionIdentifier);

                    TypeEmbeddedAttributeProperties columnType = new TypeEmbeddedAttributeProperties();

                    columnType.setQualifiedName(columnQualifiedName + ":columnType");
                    columnType.setSchemaTypeName(OpenMetadataType.PRIMITIVE_SCHEMA_TYPE.typeName);
                    columnType.setDataType(DataType.STRING.getDisplayName());

                    Map<String, ClassificationProperties> initialClassifications = new HashMap<>();

                    initialClassifications.put(OpenMetadataType.TYPE_EMBEDDED_ATTRIBUTE_CLASSIFICATION.typeName, columnType);



                    schemaAttributeHandler.createSchemaAttribute(userId,
                                                                 newRelatedElementOptions,
                                                                 initialClassifications,
                                                                 columnProperties,
                                                                 null);

                    columnCount ++;
                }
            }
        }

        return fileAssetGUID;
    }


    /**
     * Construct the qualified name for a file resource.
     *
     * @param typeName type of element
     * @param qualifiedName supplied qualified name
     * @param pathName pathname in file system
     * @param versionIdentifier version identifier
     * @return qualified name
     */
    private String createFileQualifiedName(String typeName,
                                           String qualifiedName,
                                           String pathName,
                                           String versionIdentifier)
    {
        if (qualifiedName != null)
        {
            return qualifiedName;
        }

        if (versionIdentifier == null)
        {
            return typeName + ":" + pathName;
        }
        else
        {
            return typeName + ":" + pathName + ":" + versionIdentifier;
        }
    }


    /**
     * Return the file extension of the file from the path name.
     *
     * @param pathName path name of a file
     * @return file type or null if no file type
     */
    private String getFileExtension(String pathName)
    {
        String result = null;

        if ((pathName != null) && (! pathName.isEmpty()))
        {
            String[] tokens = pathName.split(fileExtensionDivider);

            if (tokens.length > 1)
            {
                result = tokens[tokens.length - 1];
            }
        }

        return result;
    }



    /**
     * Return the name of the file from the path name.
     *
     * @param pathName path name of a file
     * @return file name (with type) or null
     */
    private String getFileName(String pathName)
    {
        String result = null;

        if ((pathName != null) && (! pathName.isEmpty()))
        {
            String[] tokens = pathName.split(folderDivider);

            result = tokens[tokens.length - 1];
        }

        return result;
    }


    /**
     * Create an incident report to capture the situation detected by the caller.
     * This incident report will be processed by other governance activities.
     *
     * @param userId caller's userId
     * @param initialClassifications initial classifications to add to the incident report
     * @param properties unique identifier to give this new incident report and description of the situation
     * @param impactedResources details of the resources impacted by this situation
     * @param previousIncidents links to previous incident reports covering this situation
     * @param originatorGUID the unique identifier of the person or process that created the incident
     *
     * @return unique identifier of the resulting incident report
     * @throws InvalidParameterException null or non-unique qualified name for the incident report
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem with the metadata store
     */
    public  String createIncidentReport(String                                  userId,
                                        Map<String, ClassificationProperties>   initialClassifications,
                                        IncidentReportProperties                properties,
                                        Map<String, ImpactedResourceProperties> impactedResources,
                                        Map<String, ReportDependencyProperties> previousIncidents,
                                        String                                  originatorGUID) throws InvalidParameterException,
                                                                                                       UserNotAuthorizedException,
                                                                                                       PropertyServerException
    {
        final String methodName = "createIncidentReport";
        final String propertiesParameterName = "properties";
        final String originatorParameterName = "originatorGUID";
        final String qualifiedNameParameterName = "qualifiedName";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(originatorGUID, originatorParameterName, methodName);
        propertyHelper.validateObject(properties, propertiesParameterName, methodName);
        propertyHelper.validateMandatoryName(properties.getQualifiedName(), qualifiedNameParameterName, methodName);

        /*
         * Set up the API options
         */
        MakeAnchorOptions makeAnchorOptions = new MakeAnchorOptions();
        makeAnchorOptions.setEffectiveTime(new Date());
        makeAnchorOptions.setForLineage(true);
        makeAnchorOptions.setMakeAnchor(false);


        /*
         * Create the incident report entity
         */
        NewElementOptions newElementOptions = new NewElementOptions(makeAnchorOptions);

        newElementOptions.setIsOwnAnchor(true);
        newElementOptions.setParentAtEnd1(true);
        newElementOptions.setParentGUID(originatorGUID);
        newElementOptions.setParentRelationshipTypeName(OpenMetadataType.REPORT_ORIGINATOR_RELATIONSHIP.typeName);

        String incidentReportGUID = this.createAsset(userId,
                                                     newElementOptions,
                                                     initialClassifications,
                                                     properties,
                                                     null);

        if (incidentReportGUID != null)
        {
            if (impactedResources != null)
            {
                for (String resourceGUID : impactedResources.keySet())
                {
                    if (resourceGUID != null)
                    {
                        ImpactedResourceProperties relationshipProperties = impactedResources.get(resourceGUID);

                        openMetadataClient.createRelatedElementsInStore(userId,
                                                                        OpenMetadataType.IMPACTED_RESOURCE_RELATIONSHIP.typeName,
                                                                        resourceGUID,
                                                                        incidentReportGUID,
                                                                        makeAnchorOptions,
                                                                        new NewElementProperties(relationshipBuilder.getElementProperties(relationshipProperties, makeAnchorOptions)));
                    }
                }
            }

            if (previousIncidents != null)
            {
                for (String previousIncidentGUID : previousIncidents.keySet())
                {
                    if (previousIncidentGUID != null)
                    {
                        ReportDependencyProperties relationshipProperties = previousIncidents.get(previousIncidentGUID);

                        openMetadataClient.createRelatedElementsInStore(userId,
                                                                        OpenMetadataType.REPORT_DEPENDENCY_RELATIONSHIP.typeName,
                                                                        previousIncidentGUID,
                                                                        incidentReportGUID,
                                                                        makeAnchorOptions,
                                                                        new NewElementProperties(relationshipBuilder.getElementProperties(relationshipProperties, makeAnchorOptions)));
                    }
                }
            }
        }

        return incidentReportGUID;
    }




    /**
     * Retrieve the unique identifier (GUID) of the metadata collection for a metadata source, or if it is not defined,
     * create it.  The metadata collection's qualified name is built from the metadata source's name, so that every
     * request for the same metadata source - whichever ownerGUID is supplied, and however often the caller is restarted -
     * returns the same metadata collection.  This matters because it becomes the home metadata collection of the elements
     * that the caller creates, and they can only be changed or deleted by a request that names it.
     *
     * @param userId                    calling user
     * @param metadataSourceQualifiedName unique name of the software capability that represents this integration service
     * @param ownerGUID unique identifier of the owner of the metadata collection
     * @param ownerName name of owner from config
     * @param ownerUserId userId for the owner
     *
     * @return unique identifier of the metadata source
     *
     * @throws InvalidParameterException one of the parameters passed (probably on initialize) is invalid
     * @throws UserNotAuthorizedException the integration daemon's userId does not have access to the partner OMAS
     * @throws PropertyServerException a problem in the remote server running the partner OMAS
     */
    public String setUpMetadataSource(String                userId,
                                      String                metadataSourceQualifiedName,
                                      String                ownerGUID,
                                      String                ownerName,
                                      String                ownerUserId,
                                      ElementOriginCategory originCategory) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        if (metadataSourceQualifiedName != null)
        {
            final String methodName = "setUpMetadataSource";
            final String ownerGUIDParameterName = "ownerGUID";
            final String ownerNameParameterName = "ownerName";

            propertyHelper.validateGUID(ownerGUID, ownerGUIDParameterName, methodName);
            propertyHelper.validateMandatoryName(ownerGUID, ownerNameParameterName, methodName);

            GetOptions getOptions = new GetOptions();

            getOptions.setMetadataElementTypeName(OpenMetadataType.METADATA_COLLECTION.typeName);

            String metadataCollectionQualifiedName = OpenMetadataType.METADATA_COLLECTION.typeName + "::" + metadataSourceQualifiedName;

            OpenMetadataRootElement metadataCollection = this.getAssetByUniqueName(userId, metadataSourceQualifiedName, OpenMetadataProperty.QUALIFIED_NAME.name, getOptions);

            if (metadataCollection == null)
            {
                /*
                 * Metadata collections used to be named from the ownerName and ownerGUID.  One that is already in use must be
                 * found, since it is the home metadata collection of the elements that have been created so far.
                 */
                metadataCollection = this.getAssetByUniqueName(userId,
                                                               OpenMetadataType.METADATA_COLLECTION.typeName + "::" +  ownerName + " [" + ownerGUID + "]",
                                                               OpenMetadataProperty.QUALIFIED_NAME.name,
                                                               getOptions);
            }

            if (metadataCollection == null)
            {
                metadataCollection = this.getAssetByUniqueName(userId, metadataCollectionQualifiedName, OpenMetadataProperty.QUALIFIED_NAME.name, getOptions);
            }

            if (metadataCollection == null)
            {
                NewElementOptions newElementOptions = new NewElementOptions();

                newElementOptions.setIsOwnAnchor(true);

                MetadataCollectionProperties metadataCollectionProperties = new MetadataCollectionProperties();

                metadataCollectionProperties.setQualifiedName(metadataCollectionQualifiedName);
                if (originCategory != null)
                {
                    metadataCollectionProperties.setDeployedImplementationType(originCategory.getDisplayName());
                }
                else
                {
                    metadataCollectionProperties.setDeployedImplementationType(ElementOriginCategory.EXTERNAL_SOURCE.getDisplayName());
                }

                metadataCollectionProperties.setDisplayName("Metadata collection for " + ownerName);

                if (ownerUserId != null)
                {
                    metadataCollectionProperties.setDescription("This is the metadata belonging to connector " + ownerName + " that is running with userId " + ownerUserId + ".");
                }
                else
                {
                    metadataCollectionProperties.setDescription("This is the metadata belonging to connector " + ownerName + ".");
                }

                return this.createAsset(userId,
                                        newElementOptions,
                                        null,
                                        metadataCollectionProperties,
                                        null);
            }
            else
            {
                return metadataCollection.getElementHeader().getGUID();
            }
        }

        return null;
    }


    /**
     * Create a new action and link it to the supplied role and targets (if applicable).
     *
     * @param userId                    calling user
     * @param initialClassifications    map of classifications to add to the new action
     * @param properties                properties of the  action
     * @param originatorGUID            optional originator element (such as a person or Governance Service)
     * @param actionSponsorGUID         optional element that maintains the action on their list
     * @param assignToActorGUID         optional actor to assign the action to
     * @param anchorOptions             how should the new action be anchored?
     * @param newActionTargets optional list of elements that the action is to target
     * @return unique identifier of the action
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public String createAction(String                                userId,
                               Map<String, ClassificationProperties> initialClassifications,
                               ActionProperties                      properties,
                               String                                originatorGUID,
                               String                                actionSponsorGUID,
                               String                                assignToActorGUID,
                               AnchorOptions                         anchorOptions,
                               List<NewActionTarget>                 newActionTargets) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        final String methodName                 = "createAction";
        final String toDoPropertiesName         = "properties";
        final String qualifiedNameParameterName = "properties.qualifiedName";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateObject(properties, toDoPropertiesName, methodName);
        propertyHelper.validateMandatoryName(properties.getQualifiedName(), qualifiedNameParameterName, methodName);

        NewElementOptions newElementOptions = new NewElementOptions(anchorOptions);

        if (properties.getRequestedTime() == null)
        {
            properties.setRequestedTime(new Date());
        }

        ActionRequesterProperties parentRelationshipProperties = null;

        if (originatorGUID != null)
        {
            parentRelationshipProperties = new ActionRequesterProperties();

            newElementOptions.setParentGUID(originatorGUID);
            newElementOptions.setParentRelationshipTypeName(OpenMetadataType.ACTION_REQUESTER_RELATIONSHIP.typeName);
        }

        String actionGUID = this.createAsset(userId,
                                             newElementOptions,
                                             initialClassifications,
                                             properties,
                                             parentRelationshipProperties);

        if (actionGUID != null)
        {
            MakeAnchorOptions makeAnchorOptions = new MakeAnchorOptions(newElementOptions);

            if (assignToActorGUID != null)
            {
                openMetadataClient.createRelatedElementsInStore(userId,
                                                                OpenMetadataType.ASSIGNMENT_SCOPE_RELATIONSHIP.typeName,
                                                                assignToActorGUID,
                                                                actionGUID,
                                                                makeAnchorOptions,
                                                                new NewElementProperties(propertyHelper.addStringProperty(null,
                                                                                                                          OpenMetadataProperty.ASSIGNMENT_TYPE.name,
                                                                                                                          AssignmentType.OWNER.getDisplayName())));
            }

            if (actionSponsorGUID != null)
            {
                openMetadataClient.createRelatedElementsInStore(userId,
                                                                OpenMetadataType.ACTIONS_RELATIONSHIP.typeName,
                                                                actionSponsorGUID,
                                                                actionGUID,
                                                                makeAnchorOptions,
                                                                new NewElementProperties(propertyHelper.addStringProperty(null,
                                                                                                                          OpenMetadataProperty.LABEL.name,
                                                                                                                          AssignmentType.SPONSOR.getDisplayName())));
            }

            if (newActionTargets != null)
            {
                for (NewActionTarget newActionTarget : newActionTargets)
                {
                    if (newActionTarget != null)
                    {
                        ActionTargetProperties actionTargetProperties = new ActionTargetProperties();

                        actionTargetProperties.setActionTargetName(newActionTarget.getActionTargetName());
                        actionTargetProperties.setConnectionName(newActionTarget.getConnectionName());

                        openMetadataClient.createRelatedElementsInStore(userId,
                                                                        OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeName,
                                                                        actionGUID,
                                                                        newActionTarget.getActionTargetGUID(),
                                                                        makeAnchorOptions,
                                                                        relationshipBuilder.getNewElementProperties(actionTargetProperties, anchorOptions));
                    }
                }
            }
        }

        return actionGUID;
    }




    /**
     * Create an action request for someone to work on.
     *
     * @param userId caller's userId
     * @param properties properties of the action
     * @param initialClassifications classification to add to the action
     * @param actionSourceGUID unique identifier of the source of the action
     * @param iscQualifiedName qualified name of the supply chain making the request
     * @param actionCauseGUIDs unique identifiers of the cause for the action to be raised
     * @param assignToGUID unique identifier of the Actor element for the recipient
     * @param assignmentType the assignment type for the AssignmentScope relationship
     * @param actionTargets the list of elements that should be acted upon
     *
     * @return unique identifier of new action element
     *
     * @throws InvalidParameterException either todoQualifiedName or assignedTo are null or not recognized
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem connecting to (or inside) the metadata store
     */
    public String createActorAction(String                                userId,
                                    Map<String, ClassificationProperties> initialClassifications,
                                    ActionProperties                      properties,
                                    String                                actionSourceGUID,
                                    String                                iscQualifiedName,
                                    List<String>                          actionCauseGUIDs,
                                    String                                assignToGUID,
                                    AssignmentType                        assignmentType,
                                    List<NewActionTarget>                 actionTargets) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        return this.createAction(userId,
                                 initialClassifications,
                                 properties,
                                 actionSourceGUID,
                                 iscQualifiedName,
                                 actionCauseGUIDs,
                                 assignToGUID,
                                 OpenMetadataType.ASSIGNMENT_SCOPE_RELATIONSHIP.typeName,
                                 assignmentType,
                                 actionTargets);
    }


    /**
     * Create an entry in a note log.
     *
     * @param userId caller's userId
     * @param properties properties of the action
     * @param actionSourceGUID unique identifier of the source of the action
     * @param iscQualifiedName qualified name of the supply chain making the request
     * @param actionCauseGUIDs unique identifiers of the cause for the action to be raised
     * @param noteLogGUID unique identifier of the note log
     * @param actionTargets the list of elements that should be acted upon
     *
     * @return unique identifier of new action element
     *
     * @throws InvalidParameterException either todoQualifiedName or assignedTo are null or not recognized
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem connecting to (or inside) the metadata store
     */
    public String createNoteLogEntry(String                                userId,
                                     Map<String, ClassificationProperties> initialClassifications,
                                     ActionProperties                      properties,
                                     String                                actionSourceGUID,
                                     String                                iscQualifiedName,
                                     List<String>                          actionCauseGUIDs,
                                     String                                noteLogGUID,
                                     List<NewActionTarget>                 actionTargets) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        return this.createAction(userId,
                                 initialClassifications,
                                 properties,
                                 actionSourceGUID,
                                 iscQualifiedName,
                                 actionCauseGUIDs,
                                 noteLogGUID,
                                 OpenMetadataType.ATTACHED_NOTE_LOG_ENTRY_RELATIONSHIP.typeName,
                                 null,
                                 actionTargets);
    }



    /**
     * Create an action request for someone to work on.
     *
     * @param userId caller's userId
     * @param initialClassifications classification to add to the action
     * @param properties properties of the action
     * @param actionSourceGUID unique identifier of the source of the action
     * @param iscQualifiedName qualified name of the supply chain making the request
     * @param actionCauseGUIDs unique identifiers of the cause for the action to be raised
     * @param assignToGUID unique identifier of the Actor element for the recipient
     * @param assignToRelationshipTypeName typeName of the relationship
     * @param assignmentType type of assignment for the action (when assignToRelationshipType is AssignmentScope)
     * @param actionTargets the list of elements that should be acted upon
     *
     * @return unique identifier of new action element
     *
     * @throws InvalidParameterException either todoQualifiedName or assignedTo are null or not recognized
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem connecting to (or inside) the metadata store
     */
    private String createAction(String                                userId,
                                Map<String, ClassificationProperties> initialClassifications,
                                ActionProperties                      properties,
                                String                                actionSourceGUID,
                                String                                iscQualifiedName,
                                List<String>                          actionCauseGUIDs,
                                String                                assignToGUID,
                                String                                assignToRelationshipTypeName,
                                AssignmentType                        assignmentType,
                                List<NewActionTarget>                 actionTargets) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        final String methodName = "createAction";
        final String propertiesParameterName = "properties";

        propertyHelper.validateObject(properties, propertiesParameterName, methodName);

        /*
         * Set up the API options
         */
        MakeAnchorOptions makeAnchorOptions = new MakeAnchorOptions();
        makeAnchorOptions.setEffectiveTime(new Date());
        makeAnchorOptions.setForLineage(true);
        makeAnchorOptions.setMakeAnchor(false);

        /*
         * Create the action entity
         */

        NewElementOptions newElementOptions = new NewElementOptions(makeAnchorOptions);

        if (actionSourceGUID != null)
        {
            newElementOptions.setIsOwnAnchor(false);
            newElementOptions.setAnchorGUID(actionSourceGUID);
            newElementOptions.setParentAtEnd1(true);
            newElementOptions.setParentGUID(actionSourceGUID);
            newElementOptions.setParentRelationshipTypeName(OpenMetadataType.ACTION_REQUESTER_RELATIONSHIP.typeName);
        }
        else
        {
            newElementOptions.setIsOwnAnchor(true);
        }

        ActionRequesterProperties parentRelationshipProperties = new ActionRequesterProperties();

        parentRelationshipProperties.setISCQualifiedName(iscQualifiedName);

        String actionGUID = this.createAsset(userId,
                                             newElementOptions,
                                             initialClassifications,
                                             properties,
                                             parentRelationshipProperties);

        if (actionGUID != null)
        {
            if (actionTargets != null)
            {
                /*
                 * Link the action to the items to work on
                 */
                for (NewActionTarget actionTarget : actionTargets)
                {
                    if ((actionTarget != null) && (actionTarget.getActionTargetGUID() != null))
                    {
                        ElementProperties relationshipProperties = propertyHelper.addStringProperty(null,
                                                                                                    OpenMetadataProperty.ACTION_TARGET_NAME.name,
                                                                                                    actionTarget.getActionTargetName());

                        relationshipProperties = propertyHelper.addStringProperty(relationshipProperties,
                                                                                  OpenMetadataProperty.CONNECTION_NAME.name,
                                                                                  actionTarget.getConnectionName());

                        openMetadataClient.createRelatedElementsInStore(userId,
                                                                        OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeName,
                                                                        actionGUID,
                                                                        actionTarget.getActionTargetGUID(),
                                                                        makeAnchorOptions,
                                                                        new NewElementProperties(relationshipProperties));
                    }
                }
            }

            if (assignToGUID != null)
            {
                /*
                 * Link the action and the person/element assigned to complete the work
                 */
                NewElementProperties relationshipProperties = null;

                if ((OpenMetadataType.ASSIGNMENT_SCOPE_RELATIONSHIP.typeName.equals(assignToRelationshipTypeName)) && (assignmentType != null))
                {
                    relationshipProperties = new NewElementProperties(propertyHelper.addStringProperty(null,
                                                                                                       OpenMetadataProperty.ASSIGNMENT_TYPE.name,
                                                                                                       assignmentType.getDisplayName()));
                }

                openMetadataClient.createRelatedElementsInStore(userId,
                                                                assignToRelationshipTypeName,
                                                                assignToGUID,
                                                                actionGUID,
                                                                makeAnchorOptions,
                                                                relationshipProperties);
            }

            if (actionCauseGUIDs != null)
            {
                for (String actionCauseGUID : actionCauseGUIDs)
                {
                    if (actionCauseGUID != null)
                    {
                        /*
                         * Link the action and its cause.
                         */
                        openMetadataClient.createRelatedElementsInStore(userId,
                                                                        OpenMetadataType.ACTIONS_RELATIONSHIP.typeName,
                                                                        actionCauseGUID,
                                                                        actionGUID,
                                                                        makeAnchorOptions,
                                                                        null);
                    }
                }
            }
        }

        return actionGUID;
    }


    /**
     * Create a "To-Do" request for someone to work on.
     *
     * @param userId caller's userId
     * @param initialClassifications classification to add to the action
     * @param properties unique name for the to do plus additional  properties
     * @param assignToGUID unique identifier of the Actor element for the recipient
     * @param sponsorGUID unique identifier of the element that describes the rule, project that this is on behalf of
     * @param originatorGUID unique identifier of the source of the to do
     * @param actionTargets the list of elements that should be acted upon
     *
     * @return unique identifier of new to do element
     *
     * @throws InvalidParameterException either todoQualifiedName or assignedTo are null or not recognized
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem connecting to (or inside) the metadata store
     */
    public String openToDo(String                                userId,
                           Map<String, ClassificationProperties> initialClassifications,
                           ToDoProperties                        properties,
                           String                                assignToGUID,
                           String                                sponsorGUID,
                           String                                originatorGUID,
                           List<NewActionTarget>                 actionTargets) throws InvalidParameterException,
                                                                                       UserNotAuthorizedException,
                                                                                       PropertyServerException
    {
        final String methodName                 = "openToDo";
        final String assignToParameterName      = "assignToGUID";
        final String propertiesParameterName    = "properties";
        final String originatorParameterName    = "originatorGUID";
        final String qualifiedNameParameterName = "qualifiedName";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(originatorGUID, originatorParameterName, methodName);
        propertyHelper.validateMandatoryName(assignToGUID, assignToParameterName, methodName);
        propertyHelper.validateObject(properties, propertiesParameterName, methodName);
        propertyHelper.validateMandatoryName(properties.getQualifiedName(), qualifiedNameParameterName, methodName);


        /*
         * Set up the API options
         */
        MakeAnchorOptions makeAnchorOptions = new MakeAnchorOptions();
        makeAnchorOptions.setEffectiveTime(new Date());
        makeAnchorOptions.setForLineage(true);
        makeAnchorOptions.setMakeAnchor(false);


        /*
         * Create the to do entity
         */
        NewElementOptions newElementOptions = new NewElementOptions(makeAnchorOptions);

        newElementOptions.setIsOwnAnchor(true);
        newElementOptions.setParentAtEnd1(true);
        newElementOptions.setParentGUID(assignToGUID);
        newElementOptions.setParentRelationshipTypeName(OpenMetadataType.ASSIGNMENT_SCOPE_RELATIONSHIP.typeName);

        String toDoGUID = this.createAsset(userId,
                                           newElementOptions,
                                           initialClassifications,
                                           properties,
                                           null);

        if (toDoGUID != null)
        {
            if (actionTargets != null)
            {
                for (NewActionTarget actionTarget : actionTargets)
                {
                    if ((actionTarget != null) && (actionTarget.getActionTargetGUID() != null))
                    {
                        ElementProperties relationshipProperties = propertyHelper.addStringProperty(null,
                                                                                                    OpenMetadataProperty.ACTION_TARGET_NAME.name,
                                                                                                    actionTarget.getActionTargetName());

                        relationshipProperties = propertyHelper.addStringProperty(relationshipProperties,
                                                                                  OpenMetadataProperty.CONNECTION_NAME.name,
                                                                                  actionTarget.getConnectionName());

                        openMetadataClient.createRelatedElementsInStore(userId,
                                                                        OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeName,
                                                                        toDoGUID,
                                                                        actionTarget.getActionTargetGUID(),
                                                                        makeAnchorOptions,
                                                                        new NewElementProperties(relationshipProperties));
                    }
                }
            }

            if (sponsorGUID != null)
            {
                /*
                 * Link the "to do" and the sponsor
                 */
                openMetadataClient.createRelatedElementsInStore(userId,
                                                                OpenMetadataType.ASSIGNMENT_SCOPE_RELATIONSHIP.typeName,
                                                                sponsorGUID,
                                                                toDoGUID,
                                                                makeAnchorOptions,
                                                                new NewElementProperties(propertyHelper.addStringProperty(null,
                                                                                                                          OpenMetadataProperty.ASSIGNMENT_TYPE.name,
                                                                                                                          AssignmentType.SPONSOR.getDisplayName())));
            }

            if (originatorGUID != null)
            {
                /*
                 * Link the "to do" and the originator
                 */
                openMetadataClient.createRelatedElementsInStore(userId,
                                                                OpenMetadataType.ACTION_REQUESTER_RELATIONSHIP.typeName,
                                                                originatorGUID,
                                                                toDoGUID,
                                                                makeAnchorOptions,
                                                                null);
            }
        }

        return toDoGUID;
    }


    /**
     * Create a new metadata element to represent an asset using an existing element as a template.
     * The template defines additional classifications and relationships that should be added to the new asset.
     *
     * @param userId                       calling user
     * @param templateOptions details of the element to create
     * @param templateGUID the unique identifier of the existing element to copy
     * @param replacementProperties properties of the new metadata element.  These override the template values
     * @param replacementClassifications map of classification names to classification properties to include in the entity creation request. These override the template values.
     * @param placeholderProperties property name-to-property value map to replace any placeholder values in the
     *                              template element - and their anchored elements, which are also copied as part of this operation.
     * @param parentRelationshipProperties properties to include in parent relationship
     *
     * @return unique identifier of the new metadata element
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public String createAssetFromTemplate(String                                userId,
                                          TemplateOptions                       templateOptions,
                                          String                                templateGUID,
                                          EntityProperties                      replacementProperties,
                                          Map<String, ClassificationProperties> replacementClassifications,
                                          Map<String, String>                   placeholderProperties,
                                          RelationshipProperties                parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                     UserNotAuthorizedException,
                                                                                                                     PropertyServerException
    {
        return super.createElementFromTemplate(userId,
                                               templateOptions,
                                               templateGUID,
                                               replacementProperties,
                                               replacementClassifications,
                                               placeholderProperties,
                                               parentRelationshipProperties);
    }


    /**
     * Add an element to an action's workload.
     *
     * @param userId                userId of the user making the request.
     * @param actionGUID        unique identifier of the integration connector.
     * @param makeAnchorOptions options to control access to open metadata
     * @param actionTargetProperties  properties describing the relationship characteristics.
     * @param elementGUID           unique identifier of the target element.
     * @return relationship GUID
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem updating information in the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String addActionTarget(String                 userId,
                                  String                 actionGUID,
                                  String                 elementGUID,
                                  MakeAnchorOptions      makeAnchorOptions,
                                  ActionTargetProperties actionTargetProperties) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        final String methodName               = "addActionTarget";
        final String assetGUIDParameterName   = "actionGUID";
        final String elementGUIDParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(actionGUID, assetGUIDParameterName, methodName);
        propertyHelper.validateGUID(elementGUID, elementGUIDParameterName, methodName);

        return openMetadataClient.createRelatedElementsInStore(userId,
                                                               OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeName,
                                                               actionGUID,
                                                               elementGUID,
                                                               makeAnchorOptions,
                                                               relationshipBuilder.getNewElementProperties(actionTargetProperties, makeAnchorOptions));
    }


    /**
     * Update the properties associated with an Action Target.
     *
     * @param userId                 calling user
     * @param actionTargetGUID       unique identifier of the action target relationship
     * @param updateOptions provides a structure for the additional options when updating an element.
     * @param actionTargetProperties properties to change
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public void updateActionTargetProperties(String                 userId,
                                             String                 actionTargetGUID,
                                             UpdateOptions          updateOptions,
                                             ActionTargetProperties actionTargetProperties) throws InvalidParameterException,
                                                                                                   PropertyServerException,
                                                                                                   UserNotAuthorizedException
    {
        final String methodName     = "updateActionTargetProperties";
        final String propertiesName = "actionTargetProperties";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateObject(actionTargetProperties, propertiesName, methodName);

        openMetadataClient.updateRelationshipInStore(userId,
                                                     actionTargetGUID,
                                                     updateOptions,
                                                     relationshipBuilder.getElementProperties(actionTargetProperties, updateOptions));
    }


    /**
     * Retrieve a specific action target associated with an action.
     *
     * @param userId identifier of calling user.
     * @param relationshipGUID unique identifier of the relationship.
     * @param getOptions options to control the retrieve
     *
     * @return details of the integration connector and the elements it is to catalog
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the integration connector definition.
     */
    public OpenMetadataRelationship getActionTarget(String     userId,
                                                    String     relationshipGUID,
                                                    GetOptions getOptions) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        final String methodName                = "getActionTarget";
        final String relationshipGUIDParameter = "relationshipGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(relationshipGUID, relationshipGUIDParameter, methodName);

        return openMetadataClient.getRelationshipByGUID(userId, relationshipGUID, getOptions);
    }


    /**
     * Return a list of elements that are target elements for an action.
     *
     * @param userId         userId of the user making the request.
     * @param actionGUID unique identifier of the integration connector.
     * @param queryOptions   options for query
     * @return list of member details
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getActionTargets(String               userId,
                                                          String               actionGUID,
                                                          List<ActivityStatus> activityStatusList,
                                                          QueryOptions         queryOptions) throws InvalidParameterException,
                                                                                                    PropertyServerException,
                                                                                                    UserNotAuthorizedException
    {
        final String methodName             = "getActionTargets";
        final String assetGUIDParameterName = "actionGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(actionGUID, assetGUIDParameterName, methodName);
        propertyHelper.validatePaging(queryOptions, openMetadataClient.getMaxPagingSize(), methodName);

        List<OpenMetadataRootElement> actionTargets = super.getRelatedRootElements(userId,
                                                                                   actionGUID,
                                                                                   assetGUIDParameterName,
                                                                                   1,
                                                                                   OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeName,
                                                                                   OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                                   queryOptions,
                                                                                   methodName);

        return filterActionTargets(actionTargets, activityStatusList);
    }


    /**
     * Retrieve the actions that are chained from an action target element.
     *
     * @param userId      calling user
     * @param elementGUID unique identifier of the element to start with
     * @param activityStatusList  optional activity status list
     * @param queryOptions           multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getActionsForActionTarget(String               userId,
                                                                   String               elementGUID,
                                                                   List<ActivityStatus> activityStatusList,
                                                                   QueryOptions         queryOptions) throws InvalidParameterException,
                                                                                                             PropertyServerException,
                                                                                                             UserNotAuthorizedException
    {
        final String methodName        = "getActionsForActionTarget";
        final String guidParameterName = "elementGUID";

        List<OpenMetadataRootElement> relatedMetadataElements = super.getRelatedRootElements(userId,
                                                                                             elementGUID,
                                                                                             guidParameterName,
                                                                                             2,
                                                                                             OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeName,
                                                                                             OpenMetadataType.ACTION.typeName,
                                                                                             queryOptions,
                                                                                             methodName);

        return this.filterActionTargets(relatedMetadataElements, activityStatusList);
    }


    /**
     * Assign an action to an actor.
     *
     * @param userId    calling user
     * @param actionGUID  unique identifier of the action
     * @param actorGUID actor to assign the action to
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties the properties of the relationship
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public void assignAction(String                    userId,
                             String                    actionGUID,
                             String                    actorGUID,
                             MakeAnchorOptions         makeAnchorOptions,
                             AssignmentScopeProperties relationshipProperties) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        final String methodName              = "assignAction";
        final String actionGUIDParameterName   = "actionGUID";
        final String parentGUIDParameterName = "actorGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(actionGUID, actionGUIDParameterName, methodName);
        propertyHelper.validateGUID(actorGUID, parentGUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.ASSIGNMENT_SCOPE_RELATIONSHIP.typeName,
                                                        actorGUID,
                                                        actionGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Assign an action to a new actor - removing all other assignees.
     *
     * @param userId    calling user
     * @param actionGUID  unique identifier of the action
     * @param actorGUID actor to assign the action to
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties the properties of the relationship
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public void reassignAction(String                    userId,
                               String                    actionGUID,
                               String                    actorGUID,
                               MakeAnchorOptions         makeAnchorOptions,
                               AssignmentScopeProperties relationshipProperties) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        final String methodName              = "reassignAction";
        final String actionGUIDParameterName   = "actionGUID";
        final String parentGUIDParameterName = "actorGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(actionGUID, actionGUIDParameterName, methodName);
        propertyHelper.validateGUID(actorGUID, parentGUIDParameterName, methodName);

        RelatedMetadataElementList assignedActors = openMetadataClient.getRelatedMetadataElements(userId,
                                                                                                  actionGUID,
                                                                                                  2,
                                                                                                  OpenMetadataType.ASSIGNMENT_SCOPE_RELATIONSHIP.typeName,
                                                                                                  new QueryOptions(makeAnchorOptions));

        if ((assignedActors != null) && (assignedActors.getElementList() != null))
        {
            for (RelatedMetadataElement assignedActor : assignedActors.getElementList())
            {
                openMetadataClient.deleteRelationshipInStore(userId,
                                                             assignedActor.getRelationshipGUID(),
                                                             new DeleteOptions(makeAnchorOptions));
            }
        }

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.ASSIGNMENT_SCOPE_RELATIONSHIP.typeName,
                                                        actorGUID,
                                                        actionGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Remove an action from an actor.
     *
     * @param userId    calling user
     * @param actionGUID  unique identifier of the action
     * @param actorGUID actor to assign the action to
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public void unassignAction(String        userId,
                               String        actionGUID,
                               String        actorGUID,
                               DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                   PropertyServerException,
                                                                   UserNotAuthorizedException
    {
        final String methodName              = "unassignAction";
        final String actionGUIDParameterName = "actionGUID";
        final String parentGUIDParameterName = "actorGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(actionGUID, actionGUIDParameterName, methodName);
        propertyHelper.validateGUID(actorGUID, parentGUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.ASSIGNMENT_SCOPE_RELATIONSHIP.typeName,
                                                        actorGUID,
                                                        actionGUID,
                                                        deleteOptions);
    }


    /**
     * Update the properties of an asset.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID       unique identifier of the asset (returned from create)
     * @param updateOptions provides a structure for the additional options when updating an element.
     * @param properties             properties for the element.
     * @return boolean - true if an update occurred
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public boolean updateAsset(String          userId,
                               String          assetGUID,
                               UpdateOptions   updateOptions,
                               AssetProperties properties) throws InvalidParameterException,
                                                                  PropertyServerException,
                                                                  UserNotAuthorizedException
    {
        final String methodName        = "updateAsset";
        final String guidParameterName = "assetGUID";

        return super.updateElement(userId,
                                   assetGUID,
                                   guidParameterName,
                                   updateOptions,
                                   properties,
                                   methodName);
    }


    /*
     * Reports
     */

    /**
     * Create a relationship that identifies the originator of a report.
     *
     * @param userId                 userId of the user making the request
     * @param originatorGUID       unique identifier of the originator
     * @param reportGUID           unique identifier of the report
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkReportOriginator(String                     userId,
                                     String                     originatorGUID,
                                     String                     reportGUID,
                                     MakeAnchorOptions          makeAnchorOptions,
                                     ReportOriginatorProperties relationshipProperties) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        final String methodName            = "linkReportOriginator";
        final String end1GUIDParameterName = "originatorGUID";
        final String end2GUIDParameterName = "reportGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(originatorGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(reportGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.REPORT_ORIGINATOR_RELATIONSHIP.typeName,
                                                        originatorGUID,
                                                        reportGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Remove a ReportOriginator relationship.
     *
     * @param userId                 userId of the user making the request.
     * @param originatorGUID       unique identifier of the originator
     * @param reportGUID           unique identifier of the report
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void unlinkReportOriginator(String        userId,
                                       String        originatorGUID,
                                       String        reportGUID,
                                       DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        final String methodName = "unlinkReportOriginator";

        final String end1GUIDParameterName = "originatorGUID";
        final String end2GUIDParameterName = "reportGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(originatorGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(reportGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.REPORT_ORIGINATOR_RELATIONSHIP.typeName,
                                                        originatorGUID,
                                                        reportGUID,
                                                        deleteOptions);
    }


    /**
     * Create a relationship that identifies the prior publishing of a report.
     *
     * @param userId                 userId of the user making the request
     * @param priorReportGUID       unique identifier of the earlier report
     * @param reportGUID           unique identifier of the new report
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkReportDependency(String                     userId,
                                     String                     priorReportGUID,
                                     String                     reportGUID,
                                     MakeAnchorOptions          makeAnchorOptions,
                                     ReportDependencyProperties relationshipProperties) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        final String methodName            = "linkReportDependency";
        final String end1GUIDParameterName = "priorReportGUID";
        final String end2GUIDParameterName = "reportGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(priorReportGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(reportGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.REPORT_DEPENDENCY_RELATIONSHIP.typeName,
                                                        priorReportGUID,
                                                        reportGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Remove a ReportDependency relationship.
     *
     * @param userId                 userId of the user making the request.
     * @param priorReportGUID       unique identifier of the prior report
     * @param reportGUID           unique identifier of the new report
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void unlinkReportDependency(String        userId,
                                       String        priorReportGUID,
                                       String        reportGUID,
                                       DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        final String methodName = "unlinkReportDependency";

        final String end1GUIDParameterName = "priorReportGUID";
        final String end2GUIDParameterName = "reportGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(priorReportGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(reportGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.REPORT_DEPENDENCY_RELATIONSHIP.typeName,
                                                        priorReportGUID,
                                                        reportGUID,
                                                        deleteOptions);
    }


    /**
     * Create a relationship that identifies the subject of a report.
     *
     * @param userId                 userId of the user making the request
     * @param subjectGUID       unique identifier of the subject
     * @param reportGUID           unique identifier of the report
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkReportSubject(String                  userId,
                                  String                  subjectGUID,
                                  String                  reportGUID,
                                  MakeAnchorOptions       makeAnchorOptions,
                                  ReportSubjectProperties relationshipProperties) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        final String methodName            = "linkReportOriginator";
        final String end1GUIDParameterName = "subjectGUID";
        final String end2GUIDParameterName = "reportGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(subjectGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(reportGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.REPORT_SUBJECT_RELATIONSHIP.typeName,
                                                        subjectGUID,
                                                        reportGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Remove a ReportSubject relationship.
     *
     * @param userId                 userId of the user making the request.
     * @param subjectGUID       unique identifier of the subject
     * @param reportGUID           unique identifier of the report
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void unlinkReportSubject(String        userId,
                                    String        subjectGUID,
                                    String        reportGUID,
                                    DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                        PropertyServerException,
                                                                        UserNotAuthorizedException
    {
        final String methodName = "unlinkReportSubject";

        final String end1GUIDParameterName = "subjectGUID";
        final String end2GUIDParameterName = "reportGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(subjectGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(reportGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.REPORT_SUBJECT_RELATIONSHIP.typeName,
                                                        subjectGUID,
                                                        reportGUID,
                                                        deleteOptions);
    }


    /**
     * Create a relationship that identifies a resource that is impacted by an incident report.
     *
     * @param userId                 userId of the user making the request
     * @param resourceGUID           unique identifier of the impacted resource
     * @param incidentReportGUID     unique identifier of the incident report
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkImpactedResource(String                     userId,
                                     String                     resourceGUID,
                                     String                     incidentReportGUID,
                                     MakeAnchorOptions          makeAnchorOptions,
                                     ImpactedResourceProperties relationshipProperties) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        final String methodName            = "linkImpactedResource";
        final String end1GUIDParameterName = "resourceGUID";
        final String end2GUIDParameterName = "incidentReportGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(resourceGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(incidentReportGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.IMPACTED_RESOURCE_RELATIONSHIP.typeName,
                                                        resourceGUID,
                                                        incidentReportGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Remove an ImpactedResource relationship.
     *
     * @param userId                 userId of the user making the request.
     * @param resourceGUID           unique identifier of the impacted resource
     * @param incidentReportGUID     unique identifier of the incident report
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachImpactedResource(String        userId,
                                       String        resourceGUID,
                                       String        incidentReportGUID,
                                       DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        final String methodName            = "detachImpactedResource";
        final String end1GUIDParameterName = "resourceGUID";
        final String end2GUIDParameterName = "incidentReportGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(resourceGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(incidentReportGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.IMPACTED_RESOURCE_RELATIONSHIP.typeName,
                                                        resourceGUID,
                                                        incidentReportGUID,
                                                        deleteOptions);
    }


    /**
     * Create a relationship that identifies a host as a member of a host cluster.
     *
     * @param userId                 userId of the user making the request
     * @param hostClusterGUID        unique identifier of the host cluster
     * @param hostGUID               unique identifier of the host that is managed by the cluster
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkHostClusterMember(String                      userId,
                                      String                      hostClusterGUID,
                                      String                      hostGUID,
                                      MakeAnchorOptions           makeAnchorOptions,
                                      HostClusterMemberProperties relationshipProperties) throws InvalidParameterException,
                                                                                                 PropertyServerException,
                                                                                                 UserNotAuthorizedException
    {
        final String methodName            = "linkHostClusterMember";
        final String end1GUIDParameterName = "hostClusterGUID";
        final String end2GUIDParameterName = "hostGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(hostClusterGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(hostGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.HOST_CLUSTER_MEMBER_RELATIONSHIP.typeName,
                                                        hostClusterGUID,
                                                        hostGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Remove a HostClusterMember relationship.
     *
     * @param userId                 userId of the user making the request.
     * @param hostClusterGUID        unique identifier of the host cluster
     * @param hostGUID               unique identifier of the host that was managed by the cluster
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachHostClusterMember(String        userId,
                                        String        hostClusterGUID,
                                        String        hostGUID,
                                        DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                            PropertyServerException,
                                                                            UserNotAuthorizedException
    {
        final String methodName            = "detachHostClusterMember";
        final String end1GUIDParameterName = "hostClusterGUID";
        final String end2GUIDParameterName = "hostGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(hostClusterGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(hostGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.HOST_CLUSTER_MEMBER_RELATIONSHIP.typeName,
                                                        hostClusterGUID,
                                                        hostGUID,
                                                        deleteOptions);
    }

    /*
     * IT Assets and Software capabilities
     */

    /**
     * Create a relationship that represents the deployment of an IT infrastructure asset to a specific deployment destination (another asset).
     *
     * @param userId                 userId of the user making the request
     * @param assetGUID       unique identifier of the asset
     * @param destinationGUID           unique identifier of the destination asset
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void deployITAsset(String                userId,
                              String                assetGUID,
                              String                destinationGUID,
                              MakeAnchorOptions     makeAnchorOptions,
                              DeployedOnProperties  relationshipProperties) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        final String methodName            = "deployITAsset";
        final String end1GUIDParameterName = "assetGUID";
        final String end2GUIDParameterName = "destinationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(destinationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.DEPLOYED_ON_RELATIONSHIP.typeName,
                                                        assetGUID,
                                                        destinationGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Remove a DeployedOn relationship.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID       unique identifier of the asset
     * @param destinationGUID           unique identifier of the destination asset
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void unDeployITAsset(String        userId,
                                String        assetGUID,
                                String        destinationGUID,
                                DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                    PropertyServerException,
                                                                    UserNotAuthorizedException
    {
        final String methodName = "unDeployITAsset";

        final String end1GUIDParameterName = "assetGUID";
        final String end2GUIDParameterName = "destinationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(destinationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.DEPLOYED_ON_RELATIONSHIP.typeName,
                                                        assetGUID,
                                                        destinationGUID,
                                                        deleteOptions);
    }



    /**
     * Create a relationship that links a software capability to an infrastructure asset like a software server.
     *
     * @param userId                 userId of the user making the request
     * @param assetGUID       unique identifier of the asset
     * @param capabilityGUID           unique identifier of the destination asset
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkSoftwareCapability(String                                userId,
                                       String                                assetGUID,
                                       String                                capabilityGUID,
                                       MakeAnchorOptions                     makeAnchorOptions,
                                       SupportedSoftwareCapabilityProperties relationshipProperties) throws InvalidParameterException,
                                                                                                            PropertyServerException,
                                                                                                            UserNotAuthorizedException
    {
        final String methodName            = "linkSoftwareCapability";
        final String end1GUIDParameterName = "assetGUID";
        final String end2GUIDParameterName = "capabilityGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(capabilityGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.SUPPORTED_SOFTWARE_CAPABILITY_RELATIONSHIP.typeName,
                                                        assetGUID,
                                                        capabilityGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Remove a relationship that links a software capability to an infrastructure asset like a software server.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID       unique identifier of the asset
     * @param capabilityGUID           unique identifier of the destination asset
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachSoftwareCapability(String        userId,
                                         String        assetGUID,
                                         String        capabilityGUID,
                                         DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        final String methodName = "unDeployITAsset";

        final String end1GUIDParameterName = "assetGUID";
        final String end2GUIDParameterName = "capabilityGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(capabilityGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.SUPPORTED_SOFTWARE_CAPABILITY_RELATIONSHIP.typeName,
                                                        assetGUID,
                                                        capabilityGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a data set to another asset (typically a data store) that is supplying the data.  DataSetContent is
     * multi-link: the same data set may be linked to the same content more than once, for example once for each
     * information supply chain (iscQualifiedName) it is part of.
     *
     * @param userId                 userId of the user making the request
     * @param dataSetGUID          unique identifier of the data set
     * @param dataContentAssetGUID          unique identifier of the data asset supplying the data
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @return unique identifier of the new relationship
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String linkDataSetContent(String                   userId,
                                   String                   dataSetGUID,
                                   String                   dataContentAssetGUID,
                                   MakeAnchorOptions        makeAnchorOptions,
                                   DataSetContentProperties relationshipProperties) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        final String methodName            = "linkDataSetContent";
        final String end1GUIDParameterName = "dataSetGUID";
        final String end2GUIDParameterName = "dataContentAssetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataSetGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(dataContentAssetGUID, end2GUIDParameterName, methodName);

        return openMetadataClient.createRelatedElementsInStore(userId,
                                                               OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName,
                                                               dataSetGUID,
                                                               dataContentAssetGUID,
                                                               makeAnchorOptions,
                                                               relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a data set from another asset that was supplying the data and is no more.  Every DataSetContent
     * relationship between the two elements is removed.  Use detachDataSetContentRelationship to remove just one.
     *
     * @param userId                 userId of the user making the request.
     * @param dataSetGUID          unique identifier of the data set
     * @param dataContentAssetGUID          unique identifier of the data asset supplying the data
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachDataSetContent(String        userId,
                                     String        dataSetGUID,
                                     String        dataContentAssetGUID,
                                     DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        final String methodName = "detachDataSetContent";
        final String end1GUIDParameterName = "dataSetGUID";
        final String end2GUIDParameterName = "dataContentAssetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataSetGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(dataContentAssetGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName,
                                                        dataSetGUID,
                                                        dataContentAssetGUID,
                                                        deleteOptions);
    }


    /**
     * Update the properties of one DataSetContent relationship.
     *
     * @param userId                 userId of the user making the request.
     * @param relationshipGUID       unique identifier of the relationship
     * @param updateOptions          options for the request
     * @param relationshipProperties properties of the relationship
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void updateDataSetContent(String                   userId,
                                     String                   relationshipGUID,
                                     UpdateOptions            updateOptions,
                                     DataSetContentProperties relationshipProperties) throws InvalidParameterException,
                                                                                             PropertyServerException,
                                                                                             UserNotAuthorizedException
    {
        final String methodName                    = "updateDataSetContent";
        final String relationshipGUIDParameterName = "relationshipGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(relationshipGUID, relationshipGUIDParameterName, methodName);

        openMetadataClient.updateRelationshipInStore(userId,
                                                     relationshipGUID,
                                                     updateOptions,
                                                     relationshipBuilder.getElementProperties(relationshipProperties, updateOptions));
    }


    /**
     * Remove one DataSetContent relationship, leaving any others between the same elements in place.
     *
     * @param userId           userId of the user making the request.
     * @param relationshipGUID unique identifier of the relationship
     * @param deleteOptions    options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachDataSetContentRelationship(String        userId,
                                                 String        relationshipGUID,
                                                 DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        final String methodName                    = "detachDataSetContentRelationship";
        final String relationshipGUIDParameterName = "relationshipGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(relationshipGUID, relationshipGUIDParameterName, methodName);

        openMetadataClient.deleteRelationshipInStore(userId, relationshipGUID, deleteOptions);
    }


    /**
     * Add an element to an integration connector's workload.
     *
     * @param userId                userId of the user making the request.
     * @param integrationConnectorGUID        unique identifier of the integration connector.
     * @param makeAnchorOptions options to control access to open metadata
     * @param catalogTargetProperties  properties describing the relationship characteristics.
     * @param elementGUID           unique identifier of the target element.
     * @return relationship GUID
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem updating information in the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String addCatalogTarget(String                  userId,
                                   String                  integrationConnectorGUID,
                                   String                  elementGUID,
                                   MakeAnchorOptions       makeAnchorOptions,
                                   CatalogTargetProperties catalogTargetProperties) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        final String methodName               = "addCatalogTarget";
        final String assetGUIDParameterName   = "integrationConnectorGUID";
        final String elementGUIDParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(integrationConnectorGUID, assetGUIDParameterName, methodName);
        propertyHelper.validateGUID(elementGUID, elementGUIDParameterName, methodName);

        return openMetadataClient.createRelatedElementsInStore(userId,
                                                               OpenMetadataType.CATALOG_TARGET_RELATIONSHIP.typeName,
                                                               integrationConnectorGUID,
                                                               elementGUID,
                                                               makeAnchorOptions,
                                                               relationshipBuilder.getNewElementProperties(catalogTargetProperties, makeAnchorOptions));
    }


    /**
     * Update the properties of a catalog target relationship.
     *
     * @param userId               calling user
     * @param relationshipGUID     unique identifier of the relationship
     * @param updateOptions        provides a structure for the additional options when updating a relationship.
     * @param catalogTargetProperties properties describing the catalog target processing characteristics.
     */
    public void updateCatalogTarget(String                  userId,
                                    String                  relationshipGUID,
                                    UpdateOptions           updateOptions,
                                    CatalogTargetProperties catalogTargetProperties) throws InvalidParameterException,
                                                                                            PropertyServerException,
                                                                                            UserNotAuthorizedException
    {
        openMetadataClient.updateRelationshipInStore(userId,
                                                     relationshipGUID,
                                                     updateOptions,
                                                     relationshipBuilder.getElementProperties(catalogTargetProperties, updateOptions));
    }


    /**
     * Retrieve a specific catalog target associated with an integration connector.
     *
     * @param userId identifier of calling user.
     * @param relationshipGUID unique identifier of the relationship.
     * @param getOptions options to control the retrieve
     *
     * @return details of the integration connector and the elements it is to catalog
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the integration connector definition.
     */
    public OpenMetadataRelationship getCatalogTarget(String     userId,
                                                     String     relationshipGUID,
                                                     GetOptions getOptions) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        final String methodName                        = "getCatalogTarget";
        final String integrationConnectorGUIDParameter = "relationshipGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(relationshipGUID, integrationConnectorGUIDParameter, methodName);

        return openMetadataClient.getRelationshipByGUID(userId, relationshipGUID, getOptions);
    }


    /**
     * Return a list of elements that are target elements for an integration connector.
     *
     * @param userId         userId of the user making the request.
     * @param integrationConnectorGUID unique identifier of the integration connector.
     * @param queryOptions   options for query
     * @return list of member details
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getCatalogTargets(String       userId,
                                                           String       integrationConnectorGUID,
                                                           QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                PropertyServerException,
                                                                                                UserNotAuthorizedException
    {
        final String methodName             = "getCatalogTargets";
        final String assetGUIDParameterName = "integrationConnectorGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(integrationConnectorGUID, assetGUIDParameterName, methodName);
        propertyHelper.validatePaging(queryOptions, openMetadataClient.getMaxPagingSize(), methodName);

        return super.getRelatedRootElements(userId,
                                            integrationConnectorGUID,
                                            assetGUIDParameterName,
                                            1,
                                            OpenMetadataType.CATALOG_TARGET_RELATIONSHIP.typeName,
                                            OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                            queryOptions,
                                            methodName);
    }



    /**
     * Remove an element from an integration connector's workload.
     *
     * @param userId         userId of the user making the request.
     * @param integrationConnectorGUID unique identifier of the integration connector.
     * @param elementGUID    unique identifier of the element.
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem updating information in the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void removeCatalogTarget(String        userId,
                                    String        integrationConnectorGUID,
                                    String        elementGUID,
                                    DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                        PropertyServerException,
                                                                        UserNotAuthorizedException
    {
        final String methodName               = "removeCatalogTarget";
        final String assetGUIDParameterName   = "integrationConnectorGUID";
        final String elementGUIDParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(integrationConnectorGUID, assetGUIDParameterName, methodName);
        propertyHelper.validateGUID(elementGUID, elementGUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.CATALOG_TARGET_RELATIONSHIP.typeName,
                                                        integrationConnectorGUID,
                                                        elementGUID,
                                                        deleteOptions);
    }


    /**
     * Remove an element from an integration connector's workload.
     *
     * @param userId         userId of the user making the request.
     * @param relationshipGUID unique identifier of the relationship.
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem updating information in the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void removeCatalogTarget(String        userId,
                                    String        relationshipGUID,
                                    DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                        PropertyServerException,
                                                                        UserNotAuthorizedException
    {
        final String methodName                    = "removeCatalogTarget";
        final String relationshipGUIDParameterName = "relationshipGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(relationshipGUID, relationshipGUIDParameterName, methodName);

        openMetadataClient.deleteRelationshipInStore(userId, relationshipGUID, deleteOptions);
    }


    /**
     * Attach an API to an endpoint
     *
     * @param userId                 userId of the user making the request
     * @param deployedAPIGUID          unique identifier of the super team
     * @param endpointGUID            unique identifier of the subteam
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkAPIEndpoint(String                 userId,
                                String                 deployedAPIGUID,
                                String                 endpointGUID,
                                MakeAnchorOptions      makeAnchorOptions,
                                APIEndpointProperties  relationshipProperties) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        final String methodName            = "linkAPIEndpoint";
        final String end1GUIDParameterName = "deployedAPIGUID";
        final String end2GUIDParameterName = "endpointGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(deployedAPIGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(endpointGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.API_ENDPOINT_RELATIONSHIP.typeName,
                                                        deployedAPIGUID,
                                                        endpointGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach an API from an endpoint
     *
     * @param userId                 userId of the user making the request.
     * @param deployedAPIGUID          unique identifier of the API
     * @param endpointGUID            unique identifier of the endpoint
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachAPIEndpoint(String        userId,
                                  String        deployedAPIGUID,
                                  String        endpointGUID,
                                  DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException
    {
        final String methodName = "detachAPIEndpoint";
        final String end1GUIDParameterName = "deployedAPIGUID";
        final String end2GUIDParameterName = "endpointGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(deployedAPIGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(endpointGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.API_ENDPOINT_RELATIONSHIP.typeName,
                                                        deployedAPIGUID,
                                                        endpointGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a child process to its parent.
     *
     * @param userId                 userId of the user making the request
     * @param parentProcessGUID       unique identifier of the parent process
     * @param childProcessGUID            unique identifier of the child process
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkProcessHierarchy(String                     userId,
                                     String                     parentProcessGUID,
                                     String                     childProcessGUID,
                                     MakeAnchorOptions          makeAnchorOptions,
                                     ProcessHierarchyProperties relationshipProperties) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        final String methodName            = "linkProcessHierarchy";
        final String end1GUIDParameterName = "parentProcessGUID";
        final String end2GUIDParameterName = "childProcessGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(parentProcessGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(childProcessGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName,
                                                        parentProcessGUID,
                                                        childProcessGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a child process from its parent.
     *
     * @param userId                 userId of the user making the request.
     * @param parentProcessGUID              unique identifier of the parent process
     * @param childProcessGUID          unique identifier of the child process
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachProcessHierarchy(String        userId,
                                       String        parentProcessGUID,
                                       String        childProcessGUID,
                                       DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        final String methodName = "detachProcessHierarchy";
        final String end1GUIDParameterName = "parentProcessGUID";
        final String end2GUIDParameterName = "childProcessGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(parentProcessGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(childProcessGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName,
                                                        parentProcessGUID,
                                                        childProcessGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a file to a folder.
     *
     * @param userId                 userId of the user making the request
     * @param folderGUID               unique identifier of the folder
     * @param fileGUID         unique identifier of the associated file
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkNestedFiles(String                userId,
                                String                folderGUID,
                                String                fileGUID,
                                MakeAnchorOptions     makeAnchorOptions,
                                NestedFileProperties  relationshipProperties) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        final String methodName            = "linkNestedFiles";
        final String end1GUIDParameterName = "folderGUID";
        final String end2GUIDParameterName = "fileGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(folderGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(fileGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName,
                                                        folderGUID,
                                                        fileGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a file from its folder.
     *
     * @param userId                 userId of the user making the request.
     * @param folderGUID               unique identifier of the folder
     * @param fileGUID         unique identifier of the associated file
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachNestedFile(String        userId,
                                 String        folderGUID,
                                 String        fileGUID,
                                 DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        final String methodName = "detachNestedFile";
        final String end1GUIDParameterName = "folderGUID";
        final String end2GUIDParameterName = "fileGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(folderGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(fileGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName,
                                                        folderGUID,
                                                        fileGUID,
                                                        deleteOptions);
    }



    /**
     * Attach a file to a folder.
     *
     * @param userId                 userId of the user making the request
     * @param folderGUID               unique identifier of the folder
     * @param fileGUID         unique identifier of the associated file
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkLinkedFiles(String                userId,
                                String                folderGUID,
                                String                fileGUID,
                                MakeAnchorOptions     makeAnchorOptions,
                                LinkedFileProperties  relationshipProperties) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        final String methodName            = "linkLinkedFiles";
        final String end1GUIDParameterName = "folderGUID";
        final String end2GUIDParameterName = "fileGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(folderGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(fileGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.LINKED_FILE_RELATIONSHIP.typeName,
                                                        folderGUID,
                                                        fileGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a file from its folder.
     *
     * @param userId                 userId of the user making the request.
     * @param folderGUID               unique identifier of the folder
     * @param fileGUID         unique identifier of the associated file
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachLinkedFile(String        userId,
                                 String        folderGUID,
                                 String        fileGUID,
                                 DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        final String methodName = "detachLinkedFile";
        final String end1GUIDParameterName = "folderGUID";
        final String end2GUIDParameterName = "fileGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(folderGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(fileGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.LINKED_FILE_RELATIONSHIP.typeName,
                                                        folderGUID,
                                                        fileGUID,
                                                        deleteOptions);
    }


    /**
     * Attach folders in a hierarchy.
     *
     * @param userId                 userId of the user making the request
     * @param parentFolderGUID               unique identifier of the parent folder
     * @param childFolderGUID         unique identifier of the associated child folder
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkFolderHierarchy(String                    userId,
                                    String                    parentFolderGUID,
                                    String                    childFolderGUID,
                                    MakeAnchorOptions         makeAnchorOptions,
                                    FolderHierarchyProperties relationshipProperties) throws InvalidParameterException,
                                                                                             PropertyServerException,
                                                                                             UserNotAuthorizedException
    {
        final String methodName            = "linkFolderHierarchy";
        final String end1GUIDParameterName = "parentFolderGUID";
        final String end2GUIDParameterName = "childFolderGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(parentFolderGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(childFolderGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName,
                                                        parentFolderGUID,
                                                        childFolderGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a child folder from its parent.
     *
     * @param userId                 userId of the user making the request.
     * @param parentFolderGUID               unique identifier of the parent folder
     * @param childFolderGUID         unique identifier of the associated child folder
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachFolderHierarchy(String        userId,
                                      String        parentFolderGUID,
                                      String        childFolderGUID,
                                      DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                          PropertyServerException,
                                                                          UserNotAuthorizedException
    {
        final String methodName = "detachFolderHierarchy";
        final String end1GUIDParameterName = "parentFolderGUID";
        final String end2GUIDParameterName = "childFolderGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(parentFolderGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(childFolderGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName,
                                                        parentFolderGUID,
                                                        childFolderGUID,
                                                        deleteOptions);
    }


    /**
     * Delete a asset.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID       unique identifier of the element
     * @param deleteOptions options for a delete request
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void deleteAsset(String        userId,
                            String        assetGUID,
                            DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                PropertyServerException,
                                                                UserNotAuthorizedException
    {
        final String methodName        = "deleteAsset";
        final String guidParameterName = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, guidParameterName, methodName);

        openMetadataClient.deleteMetadataElementInStore(userId, assetGUID, deleteOptions);
    }


    /**
     * Returns the list of assets with a particular name.
     *
     * @param userId                 userId of the user making the request
     * @param name                   name of the element to return - match is full text match in qualifiedName, resourceName or displayName
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getAssetsByName(String       userId,
                                                         String       name,
                                                         QueryOptions queryOptions) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        final String methodName = "getAssetsByName";

        List<String> propertyNames = Arrays.asList(OpenMetadataProperty.QUALIFIED_NAME.name,
                                                   OpenMetadataProperty.IDENTIFIER.name,
                                                   OpenMetadataProperty.DISPLAY_NAME.name,
                                                   OpenMetadataProperty.RESOURCE_NAME.name);

        return super.getRootElementsByName(userId,
                                           name,
                                           propertyNames,
                                           queryOptions,
                                           methodName);
    }


    /**
     * Returns the list of assets with a particular name.
     *
     * @param userId                 userId of the user making the request
     * @param name                   deployedImplementationType name of the element to return - match is full text match
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getAssetsByDeployedImplementationType(String       userId,
                                                                               String       name,
                                                                               QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                                 PropertyServerException,
                                                                                                                 UserNotAuthorizedException
    {
        final String methodName = "getAssetsByDeployedImplementationType";

        List<String> propertyNames = Collections.singletonList(OpenMetadataProperty.DEPLOYED_IMPLEMENTATION_TYPE.name);

        return super.getRootElementsByName(userId,
                                           name,
                                           propertyNames,
                                           queryOptions,
                                           methodName);
    }


    /**
     * Return a list of assets with the requested name.  The name must match exactly.
     *
     * @param userId calling user
     * @param metadataCollectionId unique identifier of the metadata collection to search for
     * @param queryOptions options to control the query
     *
     * @return list of unique identifiers of assets with matching name.
     *
     * @throws InvalidParameterException the name is invalid
     * @throws PropertyServerException a problem in the property server
     * @throws UserNotAuthorizedException the user does not have access to the properties
     */
    public List<OpenMetadataRootElement> getAssetsByMetadataCollectionId(String       userId,
                                                                         String       metadataCollectionId,
                                                                         QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                           PropertyServerException,
                                                                                                           UserNotAuthorizedException
    {
        final String methodName = "getAssetsByMetadataCollectionId";

        List<String> propertyNames = Collections.singletonList(OpenMetadataProperty.METADATA_COLLECTION_ID.name);

        return super.getRootElementsByName(userId,
                                           metadataCollectionId,
                                           propertyNames,
                                           queryOptions,
                                           methodName);
    }


    /**
     * Retrieve the actions that are chained off a sponsor's element.
     *
     * @param userId             calling user
     * @param sponsorGUID        unique identifier of the element to start with
     * @param activityStatusList optional activity status list to filter on
     * @param queryOptions       multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getActionsForSponsor(String               userId,
                                                              String               sponsorGUID,
                                                              List<ActivityStatus> activityStatusList,
                                                              QueryOptions         queryOptions) throws InvalidParameterException,
                                                                                                        PropertyServerException,
                                                                                                        UserNotAuthorizedException
    {
        final String methodName        = "getActionsForSponsor";
        final String guidParameterName = "sponsorGUID";

        return getFilteredActions(userId,
                                  sponsorGUID,
                                  guidParameterName,
                                  activityStatusList,
                                  OpenMetadataType.ACTIONS_RELATIONSHIP.typeName,
                                  1,
                                  queryOptions,
                                  methodName);
    }


    /**
     * Retrieve the actions that are chained off a sponsor's element.
     *
     * @param userId      calling user
     * @param requesterGUID unique identifier of the element to start with
     * @param activityStatusList  optional activity status list
     * @param queryOptions           multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getActionsFromRequester(String               userId,
                                                                 String               requesterGUID,
                                                                 List<ActivityStatus> activityStatusList,
                                                                 QueryOptions         queryOptions) throws InvalidParameterException,
                                                                                                           PropertyServerException,
                                                                                                           UserNotAuthorizedException
    {
        final String methodName        = "getActionsForSponsor";
        final String guidParameterName = "requesterGUID";

        return getFilteredActions(userId,
                                  requesterGUID,
                                  guidParameterName,
                                  activityStatusList,
                                  OpenMetadataType.ACTION_REQUESTER_RELATIONSHIP.typeName,
                                  1,
                                  queryOptions,
                                  methodName);
    }


    /**
     * Retrieve the actions for a particular actor.
     *
     * @param userId     calling user
     * @param actorGUID  unique identifier of the role
     * @param activityStatusList optional activity status list
     * @param requestedQueryOptions           multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getAssignedActions(String               userId,
                                                            String               actorGUID,
                                                            List<ActivityStatus> activityStatusList,
                                                            QueryOptions         requestedQueryOptions) throws InvalidParameterException,
                                                                                                               PropertyServerException,
                                                                                                               UserNotAuthorizedException
    {
        final String methodName        = "getAssignedActions";
        final String guidParameterName = "actorGUID";

        return getFilteredActions(userId,
                                  actorGUID,
                                  guidParameterName,
                                  activityStatusList,
                                  OpenMetadataType.ASSIGNMENT_SCOPE_RELATIONSHIP.typeName,
                                  1,
                                  requestedQueryOptions,
                                  methodName);
    }


    /**
     * Retrieve the actions for a particular actor.
     *
     * @param userId     calling user
     * @param elementGUID  unique identifier of the role
     * @param guidParameterName name of the guid
     * @param relationshipTypeName relationship to query
     * @param startingAtEnd retrieval end
     * @param activityStatusList optional activity status
     * @param queryOptions           multiple options to control the query
     * @param methodName calling method
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    private List<OpenMetadataRootElement> getFilteredActions(String               userId,
                                                             String               elementGUID,
                                                             String               guidParameterName,
                                                             List<ActivityStatus> activityStatusList,
                                                             String               relationshipTypeName,
                                                             int                  startingAtEnd,
                                                             QueryOptions         queryOptions,
                                                             String               methodName) throws InvalidParameterException,
                                                                                                     PropertyServerException,
                                                                                                     UserNotAuthorizedException
    {
        List<OpenMetadataRootElement> relatedMetadataElements = super.getRelatedRootElements(userId,
                                                                                             elementGUID,
                                                                                             guidParameterName,
                                                                                             startingAtEnd,
                                                                                             relationshipTypeName,
                                                                                             OpenMetadataType.ACTION.typeName,
                                                                                             queryOptions,
                                                                                             methodName);

        return this.filterProcesses(relatedMetadataElements, activityStatusList);
    }


    /**
     * Retrieve the Processes that match the search string.
     *
     * @param userId       calling user
     * @param searchString string to search for
     * @param activityStatusList   optional  status list
     * @param suppliedSearchOptions           multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> findProcesses(String               userId,
                                                       String               searchString,
                                                       List<ActivityStatus> activityStatusList,
                                                       SearchOptions        suppliedSearchOptions) throws InvalidParameterException,
                                                                                                          PropertyServerException,
                                                                                                          UserNotAuthorizedException
    {
        final String methodName = "findProcesses";

        SearchOptions searchOptions = new SearchOptions(suppliedSearchOptions);

        if (searchOptions.getMetadataElementTypeName() == null)
        {
            searchOptions.setMetadataElementTypeName(OpenMetadataType.PROCESS.typeName);
        }

        List<OpenMetadataRootElement> openMetadataElements = this.findRootElements(userId,
                                                                                   searchString,
                                                                                   searchOptions,
                                                                                   methodName);

        return filterProcesses(openMetadataElements, activityStatusList);
    }


    /**
     * Retrieve the processes that match the category name and status.
     *
     * @param userId     calling user
     * @param category   type to search for
     * @param activityStatusList optional status
     * @param suppliedQueryOptions multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getProcessesByCategory(String               userId,
                                                                String               category,
                                                                List<ActivityStatus> activityStatusList,
                                                                QueryOptions         suppliedQueryOptions) throws InvalidParameterException,
                                                                                                                  PropertyServerException,
                                                                                                                  UserNotAuthorizedException
    {
        final String methodName = "getProcessesByCategory";

        QueryOptions queryOptions = new QueryOptions(suppliedQueryOptions);

        if (queryOptions.getMetadataElementTypeName() == null)
        {
            queryOptions.setMetadataElementTypeName(OpenMetadataType.PROCESS.typeName);
        }

        List<OpenMetadataRootElement> openMetadataElements = super.getRootElementsByName(userId,
                                                                                         category,
                                                                                         List.of(OpenMetadataProperty.CATEGORY.name),
                                                                                         queryOptions,
                                                                                         methodName);

        return filterProcesses(openMetadataElements, activityStatusList);
    }


    /**
     * Filter process objects by activity status.
     *
     * @param openMetadataRootElements retrieved elements
     * @param activityStatusList           optional activity status list
     * @return list of process elements
     */
    private List<OpenMetadataRootElement> filterProcesses(List<OpenMetadataRootElement> openMetadataRootElements,
                                                          List<ActivityStatus>          activityStatusList)
    {
        if (openMetadataRootElements != null)
        {
            List<OpenMetadataRootElement> processes = new ArrayList<>();

            for (OpenMetadataRootElement openMetadataRootElement : openMetadataRootElements)
            {
                if ((openMetadataRootElement != null) && 
                        (openMetadataRootElement.getProperties() instanceof ProcessProperties processProperties))
                {
                    if ((activityStatusList == null) || (activityStatusList.isEmpty()))
                    {
                        processes.add(openMetadataRootElement);
                    }
                    else if ((processProperties.getActivityStatus() != null) && (activityStatusList.contains(processProperties.getActivityStatus())))
                    {
                        processes.add(openMetadataRootElement);
                    }
                }
            }

            return processes;
        }

        return null;
    }


    /**
     * Filter process objects by activity status.
     *
     * @param openMetadataRootElements retrieved elements
     * @param activityStatusList           optional activity status
     * @return list of process elements
     */
    private List<OpenMetadataRootElement> filterActionTargets(List<OpenMetadataRootElement> openMetadataRootElements,
                                                              List<ActivityStatus>          activityStatusList)
    {
        if (openMetadataRootElements != null)
        {
            List<OpenMetadataRootElement> rootElements = new ArrayList<>();

            for (OpenMetadataRootElement openMetadataRootElement : openMetadataRootElements)
            {
                if ((openMetadataRootElement != null) && (openMetadataRootElement.getRelatedBy() != null) && (openMetadataRootElement.getRelatedBy().getRelationshipProperties() instanceof ActionTargetProperties actionTargetProperties))
                {
                    if ((activityStatusList == null) || (activityStatusList.isEmpty()))
                    {
                        rootElements.add(openMetadataRootElement);
                    }
                    else if ((actionTargetProperties.getActivityStatus() != null) && (activityStatusList.contains(actionTargetProperties.getActivityStatus())))
                    {
                        rootElements.add(openMetadataRootElement);
                    }
                }
            }

            return rootElements;
        }

        return null;
    }


    /**
     * Retrieve the data assets that match the search string and optional content status.
     *
     * @param userId       calling user
     * @param searchString string to search for
     * @param contentStatus   optional  status
     * @param suppliedSearchOptions   multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> findDataAssets(String              userId,
                                                        String              searchString,
                                                        List<ContentStatus> contentStatus,
                                                        SearchOptions       suppliedSearchOptions) throws InvalidParameterException,
                                                                                                          PropertyServerException,
                                                                                                          UserNotAuthorizedException
    {
        final String methodName = "findDataAssets";

        SearchOptions searchOptions = new SearchOptions(suppliedSearchOptions);

        if (searchOptions.getMetadataElementTypeName() == null)
        {
            searchOptions.setMetadataElementTypeName(OpenMetadataType.DATA_ASSET.typeName);
        }

        List<OpenMetadataRootElement> openMetadataElements = this.findRootElements(userId,
                                                                                   searchString,
                                                                                   searchOptions,
                                                                                   methodName);

        return filterDataSets(openMetadataElements, contentStatus);
    }


    /**
     * Retrieve the data assets that match the category name and status.
     *
     * @param userId     calling user
     * @param category   type to search for
     * @param contentStatus optional status list
     * @param suppliedQueryOptions multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getDataAssetsByCategory(String              userId,
                                                                 String              category,
                                                                 List<ContentStatus> contentStatus,
                                                                 QueryOptions        suppliedQueryOptions) throws InvalidParameterException,
                                                                                                                  PropertyServerException,
                                                                                                                  UserNotAuthorizedException
    {
        final String methodName = "getDataAssetsByCategory";

        QueryOptions queryOptions = new QueryOptions(suppliedQueryOptions);

        if (queryOptions.getMetadataElementTypeName() == null)
        {
            queryOptions.setMetadataElementTypeName(OpenMetadataType.DATA_ASSET.typeName);
        }

        List<OpenMetadataRootElement> openMetadataElements = super.getRootElementsByName(userId,
                                                                                         category,
                                                                                         List.of(OpenMetadataProperty.CATEGORY.name),
                                                                                         queryOptions,
                                                                                         methodName);

        return filterDataSets(openMetadataElements, contentStatus);
    }


    /**
     * Filter data set objects by content status.
     *
     * @param openMetadataRootElements retrieved elements
     * @param contentStatusList           optional  status
     * @return list of process elements
     */
    private List<OpenMetadataRootElement> filterDataSets(List<OpenMetadataRootElement> openMetadataRootElements,
                                                         List<ContentStatus>           contentStatusList)
    {
        if (openMetadataRootElements != null)
        {
            List<OpenMetadataRootElement> rootElements = new ArrayList<>();

            for (OpenMetadataRootElement openMetadataRootElement : openMetadataRootElements)
            {
                if ((openMetadataRootElement != null) &&
                        (openMetadataRootElement.getProperties() instanceof DataAssetProperties dataAssetProperties))
                {
                    if ((contentStatusList == null) || (contentStatusList.isEmpty()))
                    {
                        rootElements.add(openMetadataRootElement);
                    }
                    else if ((dataAssetProperties.getContentStatus() != null) && (contentStatusList.contains(dataAssetProperties.getContentStatus())))
                    {
                        rootElements.add(openMetadataRootElement);
                    }
                }
            }

            return rootElements;
        }

        return null;
    }


    /**
     * Retrieve the data sets that match the search string and optional content status.
     *
     * @param userId       calling user
     * @param searchString string to search for
     * @param deploymentStatusList   optional status list
     * @param suppliedSearchOptions   multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> findInfrastructure(String                 userId,
                                                            String                 searchString,
                                                            List<DeploymentStatus> deploymentStatusList,
                                                            SearchOptions          suppliedSearchOptions) throws InvalidParameterException,
                                                                                                         PropertyServerException,
                                                                                                         UserNotAuthorizedException
    {
        final String methodName = "findInfrastructure";

        SearchOptions searchOptions = new SearchOptions(suppliedSearchOptions);

        if (searchOptions.getMetadataElementTypeName() == null)
        {
            searchOptions.setMetadataElementTypeName(OpenMetadataType.INFRASTRUCTURE.typeName);
        }

        List<OpenMetadataRootElement> openMetadataElements = this.findRootElements(userId,
                                                                                   searchString,
                                                                                   searchOptions,
                                                                                   methodName);

        return filterInfrastructure(openMetadataElements, deploymentStatusList);
    }


    /**
     * Retrieve the infrastructure elements that match the category name and status.
     *
     * @param userId     calling user
     * @param category   type to search for
     * @param deploymentStatusList optional status
     * @param suppliedQueryOptions multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getInfrastructureByCategory(String                 userId,
                                                                     String                 category,
                                                                     List<DeploymentStatus> deploymentStatusList,
                                                                     QueryOptions           suppliedQueryOptions) throws InvalidParameterException,
                                                                                                                 PropertyServerException,
                                                                                                                 UserNotAuthorizedException
    {
        final String methodName = "getInfrastructureByCategory";

        QueryOptions queryOptions = new QueryOptions(suppliedQueryOptions);

        if (queryOptions.getMetadataElementTypeName() == null)
        {
            queryOptions.setMetadataElementTypeName(OpenMetadataType.INFRASTRUCTURE.typeName);
        }

        List<OpenMetadataRootElement> openMetadataElements = super.getRootElementsByName(userId,
                                                                                         category,
                                                                                         List.of(OpenMetadataProperty.CATEGORY.name),
                                                                                         queryOptions,
                                                                                         methodName);

        return filterInfrastructure(openMetadataElements, deploymentStatusList);
    }


    /**
     * Filter infrastructure objects by deployment status.
     *
     * @param openMetadataRootElements retrieved elements
     * @param deploymentStatusList           optional  status
     * @return list of process elements
     */
    private List<OpenMetadataRootElement> filterInfrastructure(List<OpenMetadataRootElement> openMetadataRootElements,
                                                               List<DeploymentStatus>        deploymentStatusList)
    {
        if (openMetadataRootElements != null)
        {
            List<OpenMetadataRootElement> rootElements = new ArrayList<>();

            for (OpenMetadataRootElement openMetadataRootElement : openMetadataRootElements)
            {
                if ((openMetadataRootElement != null) &&
                        (openMetadataRootElement.getProperties() instanceof InfrastructureProperties infrastructureProperties))
                {
                    if ((deploymentStatusList == null) || (deploymentStatusList.isEmpty()))
                    {
                        rootElements.add(openMetadataRootElement);
                    }
                    else if ((infrastructureProperties.getDeploymentStatus() != null) && (deploymentStatusList.contains(infrastructureProperties.getDeploymentStatus())))
                    {
                        rootElements.add(openMetadataRootElement);
                    }
                }
            }

            return rootElements;
        }

        return null;
    }


    /**
     * Returns the list of assets with a particular assetGUID.
     *
     * @param userId                 userId of the user making the request
     * @param assetGUID              unique identifier of the starting element
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getDeployedITAssets(String       userId,
                                                             String       assetGUID,
                                                             QueryOptions queryOptions) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        final String methodName = "getDeployedITAssets";
        final String guidPropertyName = "assetGUID";

        return super.getRelatedRootElements(userId,
                                            assetGUID,
                                            guidPropertyName,
                                            1,
                                            OpenMetadataType.DEPLOYED_ON_RELATIONSHIP.typeName,
                                            OpenMetadataType.ASSET.typeName,
                                            queryOptions,
                                            methodName);
    }



    /**
     * Returns the list of assets providing data to the data set.
     *
     * @param userId                 userId of the user making the request
     * @param assetGUID              unique identifier of the starting element
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getDataSetContents(String       userId,
                                                            String       assetGUID,
                                                            QueryOptions queryOptions) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        final String methodName = "getDataSetContents";
        final String guidPropertyName = "assetGUID";

        return super.getRelatedRootElements(userId,
                                            assetGUID,
                                            guidPropertyName,
                                            1,
                                            OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName,
                                            OpenMetadataType.REFERENCEABLE.typeName,
                                            queryOptions,
                                            methodName);
    }


    /**
     * Returns the list of assets providing data to the data set.
     *
     * @param userId                 userId of the user making the request
     * @param elementGUID              unique identifier of the starting element
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getSupportedDataSets(String       userId,
                                                              String       elementGUID,
                                                              QueryOptions queryOptions) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        final String methodName = "getSupportedDataSets";
        final String guidPropertyName = "elementGUID";

        return super.getRelatedRootElements(userId,
                                            elementGUID,
                                            guidPropertyName,
                                            2,
                                            OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName,
                                            OpenMetadataType.ASSET.typeName,
                                            queryOptions,
                                            methodName);
    }



    /**
     * Returns the list of folder assets catalogued directly under the folder asset.
     *
     * @param userId                 userId of the user making the request
     * @param folderGUID              unique identifier of the starting element
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getNestedFolders(String       userId,
                                                          String       folderGUID,
                                                          QueryOptions queryOptions) throws InvalidParameterException,
                                                                                            PropertyServerException,
                                                                                            UserNotAuthorizedException
    {
        final String methodName = "getNestedFolders";
        final String guidPropertyName = "folderGUID";

        return super.getRelatedRootElements(userId,
                                            folderGUID,
                                            guidPropertyName,
                                            1,
                                            OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName,
                                            OpenMetadataType.FILE_FOLDER.typeName,
                                            queryOptions,
                                            methodName);
    }


    /**
     * Returns the list of file assets catalogued under the folder asset.
     *
     * @param userId                 userId of the user making the request
     * @param folderGUID              unique identifier of the starting element
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getFilesInFolder(String       userId,
                                                          String       folderGUID,
                                                          QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                PropertyServerException,
                                                                                                UserNotAuthorizedException
    {
        final String methodName = "getFilesInFolder";
        final String guidPropertyName = "folderGUID";

        return super.getRelatedRootElements(userId,
                                            folderGUID,
                                            guidPropertyName,
                                            1,
                                            OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName,
                                            OpenMetadataType.DATA_FILE.typeName,
                                            queryOptions,
                                            methodName);
    }


    /**
     * Return the properties of a specific asset.
     *
     * @param userId                 userId of the user making the request
     * @param assetGUID       unique identifier of the required element
     * @param getOptions multiple options to control the query
     * @return retrieved properties
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElement getAssetByGUID(String     userId,
                                                  String     assetGUID,
                                                  GetOptions getOptions) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        final String methodName = "getAssetByGUID";

        return super.getRootElementByGUID(userId, assetGUID, getOptions, methodName);
    }


    /**
     * Return the properties of a specific governance definition.
     *
     * @param userId      userId of the user making the request
     * @param name unique name of the required element
     * @param propertyName name of the property to query (default is qualifiedName)
     * @param getOptions  multiple options to control the query
     * @return retrieved properties
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElement getAssetByUniqueName(String       userId,
                                                        String       name,
                                                        String       propertyName,
                                                        GetOptions   getOptions) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        final String methodName = "getAssetByUniqueName";

        return super.getRootElementByUniqueName(userId, name, propertyName, getOptions, methodName);
    }


    /**
     * Retrieve the list of assets metadata elements that contain the search string.
     *
     * @param userId                 calling user
     * @param searchString           string to find in the properties
     * @param searchOptions multiple options to control the query
     * @return list of matching metadata elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> findAssets(String        userId,
                                                    String        searchString,
                                                    SearchOptions searchOptions) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        final String methodName = "findAssets";

        return super.findRootElements(userId, searchString, searchOptions, methodName);
    }


    /**
     * Locate string value in elements that are anchored to assets.  The results are organized by asset.
     * Paging (startFrom and pageSize) applies to the matching elements, before they are grouped by asset.
     * A page may therefore hold fewer assets than pageSize, and an asset whose matches fall on more than
     * one page is returned on each of those pages, with the matches from that page.
     *
     * @param userId calling user
     * @param searchString value to search for
     * @param searchOptions options to control the search
     * @return found elements organized by asset
     * @throws InvalidParameterException the searchString is invalid
     * @throws PropertyServerException a problem access in the property server
     * @throws UserNotAuthorizedException the user does not have access to the properties
     */
    public List<OpenMetadataRootElement> findAssetsInDomain(String        userId,
                                                       String        searchString,
                                                       SearchOptions searchOptions) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        final String methodName = "findAssetsInDomain";
        final String nameParameter = "searchString";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateSearchString(searchString, nameParameter, methodName);

        List<AnchorSearchMatches> matches = openMetadataClient.findElementsInAnchorDomain(userId,
                                                                                           searchString,
                                                                                           OpenMetadataType.ASSET.typeName,
                                                                                           searchOptions);

        if (matches != null)
        {
            List<OpenMetadataRootElement> assetSearchMatchesList = new ArrayList<>();

            for (AnchorSearchMatches anchorSearchMatches : matches)
            {
                if (anchorSearchMatches != null)
                {
                    AssetSearchMatches assetSearchMatches = new AssetSearchMatches(super.convertRootElement(userId,
                                                                                                            anchorSearchMatches,
                                                                                                            searchOptions,
                                                                                                            methodName));

                    if (anchorSearchMatches.getMatchingElements() != null)
                    {
                        List <MetadataElementSummary> matchingAssetElements = new ArrayList<>();

                        for (OpenMetadataElement matchingElement : anchorSearchMatches.getMatchingElements())
                        {
                            if (matchingElement != null)
                            {
                                matchingAssetElements.add(propertyHelper.getMetadataElementSummary(matchingElement));
                            }
                        }

                        assetSearchMatches.setMatchingElements(matchingAssetElements);
                    }

                    assetSearchMatchesList.add(assetSearchMatches);
                }
            }

            /*
             * A search that was asked to leave out content relevance classes reports how many elements it hid.
             */
            Map<String, Long> hiddenElementCounts = FilteredElementList.getHiddenElementCounts(matches);

            if (hiddenElementCounts != null)
            {
                return new FilteredElementList<>(assetSearchMatchesList, hiddenElementCounts);
            }

            return assetSearchMatchesList;
        }

        return null;
    }


    /**
     * Return all the elements that are linked to an asset using lineage relationships.  The relationships are
     * retrieved both from the asset, and the anchored schema elements
     *
     * @param userId the userId of the requesting user
     * @param assetGUID  unique identifier for the asset
     * @param limitToISCQualifiedName  Return whether the returned results should just show a particular information supply chain.
     * This supply chain has to be connected to the starting asset to show.
     * @param highlightISCQualifiedName Return whether a particular information supply chain should be highlighted.
     * @param allAnchors Return whether all anchored elements should be returned, or just the ones that are connected to the asset.
     * @param maxHops maximum number of lineage relationships to follow away from the asset in each direction - zero means no limit
     * @param suppliedQueryOptions various other options to control the query
     *
     * @return graph of elements or
     * @throws InvalidParameterException - one of the parameters is null or invalid or
     * @throws PropertyServerException - a problem retrieving the connected asset properties from the property server or
     * @throws UserNotAuthorizedException - the requesting user is not authorized to issue this request.
     */
    public AssetLineageGraph getAssetLineageGraph(String       userId,
                                                  String       assetGUID,
                                                  String       limitToISCQualifiedName,
                                                  String       highlightISCQualifiedName,
                                                  boolean      allAnchors,
                                                  int          maxHops,
                                                  QueryOptions suppliedQueryOptions) throws InvalidParameterException,
                                                                                            PropertyServerException,
                                                                                            UserNotAuthorizedException
    {
        final String methodName    = "getAssetLineageGraph";
        final String guidParameter = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, guidParameter, methodName);

        List<AssetLineageGraphNode>         linkedAssets         = new ArrayList<>();
        List<AssetLineageGraphRelationship> lineageRelationships = new ArrayList<>();

        QueryOptions queryOptions = new QueryOptions(suppliedQueryOptions);

        queryOptions.setIncludeOnlyRelationships(getLineageRelationshipTypeNames(queryOptions.getIncludeOnlyRelationships()));

        /*
         * The elements that the walk leaves out because of their content relevance class are remembered, so
         * that the graph can report how many were hidden.
         */
        Map<String, Set<String>> hiddenElements = new TreeMap<>();

        this.getAssetLineageGraphNodes(userId,
                                       assetGUID,
                                       allAnchors,
                                       maxHops,
                                       queryOptions.getIncludeOnlyRelationships(),
                                       this.getLineageRelationshipQueryTypeName(userId, queryOptions.getIncludeOnlyRelationships()),
                                       limitToISCQualifiedName,
                                       queryOptions,
                                       linkedAssets,
                                       lineageRelationships,
                                       hiddenElements);

        if (! linkedAssets.isEmpty())
        {
            AssetLineageGraph assetLineageGraph = new AssetLineageGraph(linkedAssets.get(0));

            if (linkedAssets.size() > 1)
            {
                assetLineageGraph.setLinkedAssets(new ArrayList<>(linkedAssets.subList(1, linkedAssets.size())));
            }

            assetLineageGraph.setLineageRelationships(this.deDupLineageRelationships(lineageRelationships));
            assetLineageGraph.setHiddenElementCounts(this.getHiddenLineageElementCounts(queryOptions, hiddenElements));

            AssetLineageGraphMermaidGraphBuilder graphBuilder = new AssetLineageGraphMermaidGraphBuilder(assetLineageGraph, highlightISCQualifiedName);
            assetLineageGraph.setFullLineageMermaidGraph(graphBuilder.getMermaidGraph());
            assetLineageGraph.setEdgeMermaidGraph(graphBuilder.getEdgeMermaidGraph());

            return assetLineageGraph;
        }

        return null;
    }



    /**
     * Remove any duplicated relationships.
     *
     * @param lineageRelationships derived relationships
     * @return deduplicated list
     */
    private List<AssetLineageGraphRelationship> deDupLineageRelationships(List<AssetLineageGraphRelationship> lineageRelationships)
    {
        Map<String, AssetLineageGraphRelationship> relationshipMap = new HashMap<>();

        for (AssetLineageGraphRelationship lineageRelationship : lineageRelationships)
        {
            relationshipMap.put(lineageRelationship.getEnd1AssetGUID() + lineageRelationship.getEnd2AssetGUID(),
                                lineageRelationship);
        }

        return new ArrayList<>(relationshipMap.values());
    }


    /**
     * Construct the list of the lineage relationship types to search for.  The caller's list replaces the
     * defaults.  A supertype name includes its subtypes, and skipRelationships is applied afterwards (see
     * isRequestedLineageRelationship).
     *
     * @param relationshipTypes relationship type names supplied by the user.
     * @return list of relationship type names
     */
    private List<String> getLineageRelationshipTypeNames(List<String> relationshipTypes)
    {
        List<String> lineageRelationshipTypeNames = relationshipTypes;

        if ((lineageRelationshipTypeNames == null) || (lineageRelationshipTypeNames.isEmpty()))
        {
            lineageRelationshipTypeNames = new ArrayList<>();

            lineageRelationshipTypeNames.add(OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName);
            lineageRelationshipTypeNames.add(OpenMetadataType.CONTROL_FLOW_RELATIONSHIP.typeName);
            lineageRelationshipTypeNames.add(OpenMetadataType.LINEAGE_MAPPING_RELATIONSHIP.typeName);
            lineageRelationshipTypeNames.add(OpenMetadataType.PROCESS_CALL_RELATIONSHIP.typeName);
            lineageRelationshipTypeNames.add(OpenMetadataType.DERIVED_SCHEMA_TYPE_QUERY_TARGET_RELATIONSHIP.typeName);
            lineageRelationshipTypeNames.add(OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName);
            lineageRelationshipTypeNames.add(OpenMetadataType.DATA_MAPPING_RELATIONSHIP.typeName);

            /*
             * Pick up the actions requested by elements in the lineage.
             */
            lineageRelationshipTypeNames.add(OpenMetadataType.ACTION_REQUESTER_RELATIONSHIP.typeName);
        }

        return lineageRelationshipTypeNames;
    }


    /**
     * Decide whether a relationship is one the lineage walk follows.  It must be one of the requested types, or a
     * subtype of one (so LineageRelationship means every lineage relationship), and not one of the types, or a
     * subtype of one, that the caller asked to skip.
     *
     * @param relationshipHeader header of the relationship
     * @param lineageRelationshipTypeNames requested relationship type names
     * @param queryOptions options from the caller, holding any relationship types to skip
     * @return true if the walk follows this relationship
     */
    private boolean isRequestedLineageRelationship(ElementControlHeader relationshipHeader,
                                                   List<String>         lineageRelationshipTypeNames,
                                                   QueryOptions         queryOptions)
    {
        if (! propertyHelper.isTypeOf(relationshipHeader, lineageRelationshipTypeNames))
        {
            return false;
        }

        return (queryOptions.getSkipRelationships() == null) ||
               (! propertyHelper.isTypeOf(relationshipHeader, queryOptions.getSkipRelationships()));
    }


    /**
     * Should the walk include this element?  The walk leaves out an element that has one of the classifications
     * that the caller asked to skip, or that does not have all of the classifications that the caller asked
     * for.  The starting asset is always included.
     *
     * @param relatedElement element at the far end of a lineage relationship
     * @param queryOptions options from the caller, holding any classifications to skip or require
     * @return true if the walk includes this element
     */
    boolean isRequestedLineageElement(MetadataElementSummary relatedElement,
                                      QueryOptions           queryOptions)
    {
        if ((relatedElement == null) || (queryOptions == null))
        {
            return true;
        }

        if (queryOptions.getSkipClassifiedElements() != null)
        {
            for (String forbiddenClassificationName : queryOptions.getSkipClassifiedElements())
            {
                if (propertyHelper.isClassified(relatedElement.getElementHeader(), forbiddenClassificationName))
                {
                    return false;
                }
            }
        }

        if (queryOptions.getIncludeOnlyClassifiedElements() != null)
        {
            for (String requiredClassificationName : queryOptions.getIncludeOnlyClassifiedElements())
            {
                if ((requiredClassificationName != null) && (! propertyHelper.isClassified(relatedElement.getElementHeader(), requiredClassificationName)))
                {
                    return false;
                }
            }
        }

        return true;
    }


    /**
     * Should the walk leave out this element because of its content relevance class?  The caller lists the
     * relevance classes to leave out in skipContentRelevanceClasses.  An element that is left out is remembered,
     * so that the graph can report how many elements were hidden for each relevance class.  The walk does not
     * continue beyond a hidden element.  The starting asset is always included.
     *
     * @param relatedElement element at the far end of a lineage relationship
     * @param queryOptions options from the caller, holding any relevance classes to leave out
     * @param hiddenElements map of relevance class to the unique identifiers of the elements hidden so far
     * @return true if the walk leaves this element out
     */
    boolean isHiddenLineageElement(MetadataElementSummary   relatedElement,
                                   QueryOptions             queryOptions,
                                   Map<String, Set<String>> hiddenElements)
    {
        if ((relatedElement == null) || (queryOptions == null) || (queryOptions.getSkipContentRelevanceClasses() == null))
        {
            return false;
        }

        ElementClassification classification = propertyHelper.getClassification(relatedElement.getElementHeader(),
                                                                                OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION.typeName);

        if ((classification != null) && (classification.getClassificationProperties() instanceof ContentRelevanceProperties contentRelevanceProperties))
        {
            String relevanceClass = contentRelevanceProperties.getRelevanceClass();

            if ((relevanceClass != null) && (queryOptions.getSkipContentRelevanceClasses().contains(relevanceClass)))
            {
                if (hiddenElements != null)
                {
                    Set<String> hiddenElementGUIDs = hiddenElements.get(relevanceClass);

                    if (hiddenElementGUIDs == null)
                    {
                        hiddenElementGUIDs = new HashSet<>();
                        hiddenElements.put(relevanceClass, hiddenElementGUIDs);
                    }

                    hiddenElementGUIDs.add(relatedElement.getElementHeader().getGUID());
                }

                return true;
            }
        }

        return false;
    }


    /**
     * Return the number of elements that the lineage walk left out for each of the content relevance classes
     * that the caller asked to leave out.  Each hidden element is counted once, however many lineage
     * relationships lead to it.  The elements beyond a hidden element are not visited and so are not counted.
     *
     * @param queryOptions options from the caller, holding any relevance classes to leave out
     * @param hiddenElements map of relevance class to the unique identifiers of the elements hidden
     * @return map of relevance class to count, or null if the caller did not ask for anything to be left out
     */
    Map<String, Long> getHiddenLineageElementCounts(QueryOptions             queryOptions,
                                                    Map<String, Set<String>> hiddenElements)
    {
        if ((queryOptions == null) || (queryOptions.getSkipContentRelevanceClasses() == null) || (queryOptions.getSkipContentRelevanceClasses().isEmpty()))
        {
            return null;
        }

        Map<String, Long> hiddenElementCounts = new TreeMap<>();

        for (String relevanceClass : queryOptions.getSkipContentRelevanceClasses())
        {
            if (relevanceClass != null)
            {
                Set<String> hiddenElementGUIDs = hiddenElements.get(relevanceClass);

                if (hiddenElementGUIDs == null)
                {
                    hiddenElementCounts.put(relevanceClass, 0L);
                }
                else
                {
                    hiddenElementCounts.put(relevanceClass, (long) hiddenElementGUIDs.size());
                }
            }
        }

        return hiddenElementCounts;
    }


    /**
     * Work out which relationship type to retrieve each element's lineage relationships with.  The repository
     * returns a type's subtypes with it, so when every requested type is a LineageRelationship, a single query
     * for LineageRelationship retrieves just the lineage relationships, and the far-end elements of the other
     * relationships are never read.  A single requested type is queried directly.  Otherwise, all relationships
     * are retrieved in one query and filtered afterwards: a query for each type costs a round trip each, which
     * measured two to four times slower than the single unfiltered query for a typical element.
     *
     * @param userId calling user
     * @param lineageRelationshipTypeNames requested relationship type names
     * @return relationship type name to query with, or null for all relationships
     * @throws InvalidParameterException invalid parameter - not expected
     * @throws PropertyServerException problem accessing the repository
     * @throws UserNotAuthorizedException security problem
     */
    private String getLineageRelationshipQueryTypeName(String       userId,
                                                       List<String> lineageRelationshipTypeNames) throws InvalidParameterException,
                                                                                                         PropertyServerException,
                                                                                                         UserNotAuthorizedException
    {
        if (lineageRelationshipTypeNames.size() == 1)
        {
            return lineageRelationshipTypeNames.get(0);
        }

        Set<String> lineageTypeNames = new HashSet<>();

        lineageTypeNames.add(OpenMetadataType.LINEAGE_RELATIONSHIP.typeName);

        TypeDefList lineageSubTypes = openMetadataClient.getSubTypes(userId,
                                                                     false,
                                                                     false,
                                                                     OpenMetadataType.LINEAGE_RELATIONSHIP.typeName);

        if ((lineageSubTypes != null) && (lineageSubTypes.getTypeDefs() != null))
        {
            for (OpenMetadataTypeDef lineageSubType : lineageSubTypes.getTypeDefs())
            {
                if (lineageSubType != null)
                {
                    lineageTypeNames.add(lineageSubType.getName());
                }
            }
        }

        if (lineageTypeNames.containsAll(lineageRelationshipTypeNames))
        {
            return OpenMetadataType.LINEAGE_RELATIONSHIP.typeName;
        }

        return null;
    }


    /**
     * Structure for capturing lineage relationships  and their supply chains.
     *
     * @param relationshipTypes names of the different types of relationships between two specific assets
     * @param informationSupplyChains the information supply chains that are associated with these relationships.
     */
    record LineageLink(Set<String> relationshipTypes,
                       Set<String> informationSupplyChains)
    {}


    /**
     * An element waiting to be visited by the lineage walk.
     *
     * @param elementGUID unique identifier of the element
     * @param direction is this element upstream (2) or downstream (1) of the starting asset (or 0 for the starting asset)
     * @param hops number of lineage relationships between the starting asset and this element
     */
    record LineageWalkStep(String elementGUID,
                           int    direction,
                           int    hops)
    {}


    /**
     * Walk the lineage relationships out from the starting asset, upstream and downstream.  The walk is breadth
     * first, so each element is reached by its shortest path and its hop count is its distance from the asset.
     * An element that is both upstream and downstream of the asset appears once in the graph, with the
     * relationships from both directions.  When maxHops is set, the walk stops at elements that many hops away;
     * if the lineage continues beyond such an element to one not already in the graph, the element is
     * flagged as having reached the hop limit.
     *
     * @param userId calling user
     * @param assetGUID unique identifier of the starting asset
     * @param allAnchors should anchored elements be included
     * @param maxHops maximum number of lineage relationships to follow in each direction - zero means no limit
     * @param lineageRelationshipTypeNames list of requested type names
     * @param relationshipQueryTypeName relationship type to retrieve the lineage relationships with - null means all types
     * @param limitToInformationSupplyChain qualified name to control retrieval
     * @param queryOptions options for the query
     * @param linkedAssets elements in the lineage graph - the starting asset is first
     * @param lineageRelationships relationships that link the elements together in the lineage graph
     * @throws InvalidParameterException invalid parameter - not expected
     * @throws PropertyServerException problem accessing the repository
     * @throws UserNotAuthorizedException security problem
     */
    void getAssetLineageGraphNodes(String                              userId,
                                   String                              assetGUID,
                                   boolean                             allAnchors,
                                   int                                 maxHops,
                                   List<String>                        lineageRelationshipTypeNames,
                                   String                              relationshipQueryTypeName,
                                   String                              limitToInformationSupplyChain,
                                   QueryOptions                        queryOptions,
                                   List<AssetLineageGraphNode>         linkedAssets,
                                   List<AssetLineageGraphRelationship> lineageRelationships,
                                   Map<String, Set<String>>            hiddenElements) throws InvalidParameterException,
                                                                                                    PropertyServerException,
                                                                                                    UserNotAuthorizedException
    {
        Map<String, AssetLineageGraphNode> graphNodes       = new HashMap<>();
        Set<String>                        graphNodeGUIDs   = new HashSet<>();
        Set<String>                        upstreamQueued   = new HashSet<>();
        Set<String>                        downstreamQueued = new HashSet<>();
        Deque<LineageWalkStep>             walkSteps        = new ArrayDeque<>();

        walkSteps.add(new LineageWalkStep(assetGUID, 0, 0));
        graphNodeGUIDs.add(assetGUID);
        upstreamQueued.add(assetGUID);
        downstreamQueued.add(assetGUID);

        while (! walkSteps.isEmpty())
        {
            LineageWalkStep walkStep = walkSteps.removeFirst();

            Map<String, LineageLink> upstreamAssets   = new HashMap<>();
            Map<String, LineageLink> downstreamAssets = new HashMap<>();

            AssetLineageGraphNode existingNode = graphNodes.get(walkStep.elementGUID());
            AssetLineageGraphNode asset = this.getAssetLineageGraphNode(userId,
                                                                        walkStep.elementGUID(),
                                                                        existingNode,
                                                                        allAnchors,
                                                                        walkStep.direction(),
                                                                        lineageRelationshipTypeNames,
                                                                        relationshipQueryTypeName,
                                                                        limitToInformationSupplyChain,
                                                                        queryOptions,
                                                                        upstreamAssets,
                                                                        downstreamAssets,
                                                                        hiddenElements);

            if (asset == null)
            {
                continue;
            }

            if (existingNode == null)
            {
                asset.setHopsFromStart(walkStep.hops());
                graphNodes.put(walkStep.elementGUID(), asset);
                linkedAssets.add(asset);
            }

            boolean atHopLimit = (maxHops > 0) && (walkStep.hops() >= maxHops);

            /*
             * Process upstream assets
             */
            for (String linkedAssetGUID : upstreamAssets.keySet())
            {
                if ((atHopLimit) && (! graphNodeGUIDs.contains(linkedAssetGUID)))
                {
                    asset.setHopLimitReached(true);
                    continue;
                }

                lineageRelationships.add(this.getLineageGraphRelationship(upstreamAssets.get(linkedAssetGUID),
                                                                          linkedAssetGUID,
                                                                          walkStep.elementGUID()));

                if ((! atHopLimit) && (upstreamQueued.add(linkedAssetGUID)))
                {
                    graphNodeGUIDs.add(linkedAssetGUID);
                    walkSteps.add(new LineageWalkStep(linkedAssetGUID, 2, walkStep.hops() + 1));
                }
            }

            /*
             * Process downstream assets
             */
            for (String linkedAssetGUID : downstreamAssets.keySet())
            {
                if ((atHopLimit) && (! graphNodeGUIDs.contains(linkedAssetGUID)))
                {
                    asset.setHopLimitReached(true);
                    continue;
                }

                lineageRelationships.add(this.getLineageGraphRelationship(downstreamAssets.get(linkedAssetGUID),
                                                                          walkStep.elementGUID(),
                                                                          linkedAssetGUID));

                if ((! atHopLimit) && (downstreamQueued.add(linkedAssetGUID)))
                {
                    graphNodeGUIDs.add(linkedAssetGUID);
                    walkSteps.add(new LineageWalkStep(linkedAssetGUID, 1, walkStep.hops() + 1));
                }
            }
        }
    }


    /**
     * Build the relationship between two elements in the lineage graph.
     *
     * @param lineageLink relationship types and information supply chains linking the two elements
     * @param end1GUID upstream element
     * @param end2GUID downstream element
     * @return lineage graph relationship
     */
    private AssetLineageGraphRelationship getLineageGraphRelationship(LineageLink lineageLink,
                                                                      String      end1GUID,
                                                                      String      end2GUID)
    {
        AssetLineageGraphRelationship assetLineageGraphRelationship = new AssetLineageGraphRelationship();

        if (lineageLink != null)
        {
            if (lineageLink.relationshipTypes != null)
            {
                assetLineageGraphRelationship.setRelationshipTypes(new ArrayList<>(lineageLink.relationshipTypes));
            }
            if (lineageLink.informationSupplyChains != null)
            {
                assetLineageGraphRelationship.setInformationSupplyChains(new ArrayList<>(lineageLink.informationSupplyChains));
            }
        }

        assetLineageGraphRelationship.setEnd1AssetGUID(end1GUID);
        assetLineageGraphRelationship.setEnd2AssetGUID(end2GUID);

        return assetLineageGraphRelationship;
    }



    /**
     * Retrieve the asset and its lineage relationships.  Only the starting element (direction 0) must be an asset.
     * The elements linked to it by lineage relationships may be any type of element, such as processes,
     * governance action processes, software capabilities and schema elements.  These linked elements are read
     * without their relationships (graphQueryDepth 0): the walk retrieves their lineage relationships itself,
     * and a full read of every element in a large lineage graph is slow and makes the response very large.
     *
     * @param userId calling user
     * @param assetGUID unique identifier of the asset (or other type of element if this is not the starting element)
     * @param existingNode node already in the graph for this element, if it was reached in the other direction - its
     *                     relationships are added to rather than reading the element again
     * @param allAnchors Return whether all anchored elements should be returned, or just the ones that are connected to the asset.
     * @param direction is this asset upstream or downstream of the asset (or either direction, 0, to start)
     * @param lineageRelationshipTypeNames list of requested type names
     * @param relationshipQueryTypeName relationship type to retrieve the lineage relationships with - null means all types
     * @param limitToInformationSupplyChain qualified name to control retrieval
     * @param queryOptions options for query
     * @param upstreamAssets set of assets that are upstream of this asset
     * @param downstreamAssets set of assets that are downstream of this asset
     * @return asset lineage node
     * @throws InvalidParameterException invalid parameter - not expected
     * @throws PropertyServerException problem accessing the repository
     * @throws UserNotAuthorizedException security problem
     */
    AssetLineageGraphNode getAssetLineageGraphNode(String                    userId,
                                                   String                    assetGUID,
                                                   AssetLineageGraphNode     existingNode,
                                                   boolean                   allAnchors,
                                                   int                       direction,
                                                   List<String>              lineageRelationshipTypeNames,
                                                   String                    relationshipQueryTypeName,
                                                   String                    limitToInformationSupplyChain,
                                                   QueryOptions              queryOptions,
                                                   Map<String, LineageLink>  upstreamAssets,
                                                   Map<String, LineageLink>  downstreamAssets,
                                                   Map<String, Set<String>>  hiddenElements) throws InvalidParameterException,
                                                                                                      PropertyServerException,
                                                                                                      UserNotAuthorizedException
    {
        final String methodName = "getAssetLineageGraphNode";

        AssetLineageGraphNode assetLineageGraphNode = existingNode;

        if (assetLineageGraphNode == null)
        {
            OpenMetadataRootElement asset;

            if (direction == 0)
            {
                asset = this.getAssetByGUID(userId, assetGUID, queryOptions);
            }
            else
            {
                GetOptions getOptions = new GetOptions(queryOptions);

                getOptions.setMetadataElementTypeName(OpenMetadataType.OPEN_METADATA_ROOT.typeName);
                getOptions.setGraphQueryDepth(0);

                asset = super.getRootElementByGUID(userId, assetGUID, getOptions, methodName);
            }

            if (asset == null)
            {
                return null;
            }

            assetLineageGraphNode = new AssetLineageGraphNode(asset);
        }

        /*
         * Retrieve all the lineage relationships for the asset.
         */
        List<RelatedMetadataNodeSummary> relationships = this.getAssetLineageRelationships(userId,
                                                                                           assetGUID,
                                                                                           allAnchors,
                                                                                           direction,
                                                                                           lineageRelationshipTypeNames,
                                                                                           relationshipQueryTypeName,
                                                                                           limitToInformationSupplyChain,
                                                                                           queryOptions);

        if (relationships != null)
        {
            List<RelatedMetadataNodeSummary> upstreamRelationships   = new ArrayList<>();
            List<RelatedMetadataNodeSummary> downstreamRelationships = new ArrayList<>();
            List<RelatedMetadataNodeSummary> internalRelationship    = new ArrayList<>();

            for (RelatedMetadataNodeSummary relationship : relationships)
            {
                if (relationship != null)
                {
                    if (this.isRequestedLineageRelationship(relationship.getRelationshipHeader(), lineageRelationshipTypeNames, queryOptions))
                    {
                        if (! assetGUID.equals(relationship.getStartingElementGUID()))
                        {
                            internalRelationship.add(relationship);
                        }
                        else if (this.isHiddenLineageElement(relationship.getRelatedElement(), queryOptions, hiddenElements))
                        {
                            /*
                             * The caller has asked for elements with this element's content relevance class to be
                             * left out (scratch files for example).  The element has been counted as hidden.
                             */
                            continue;
                        }
                        else if (! isRequestedLineageElement(relationship.getRelatedElement(), queryOptions))
                        {
                            /*
                             * The caller has asked for elements with this element's classifications to be left
                             * out (superseded results for example), so the walk does not go to it, or beyond it.
                             */
                            continue;
                        }
                        else if (relationship.getRelatedElementAtEnd1())
                        {
                            // Upstream asset
                            setupLineageAsset(relationship, upstreamAssets, upstreamRelationships);
                        }
                        else
                        {
                            // Downstream asset
                            setupLineageAsset(relationship, downstreamAssets, downstreamRelationships);
                        }
                    }
                }
            }

            assetLineageGraphNode.setUpstreamRelationships(this.addRelationships(assetLineageGraphNode.getUpstreamRelationships(), upstreamRelationships));
            assetLineageGraphNode.setDownstreamRelationships(this.addRelationships(assetLineageGraphNode.getDownstreamRelationships(), downstreamRelationships));
            assetLineageGraphNode.setInternalRelationships(this.addRelationships(assetLineageGraphNode.getInternalRelationships(), internalRelationship));
        }

        return assetLineageGraphNode;
    }


    /**
     * Add newly retrieved relationships to those a node already has, skipping any it already holds.  A node reached
     * both upstream and downstream is visited once in each direction.
     *
     * @param currentRelationships relationships already in the node (may be null)
     * @param newRelationships newly retrieved relationships
     * @return combined list
     */
    private List<RelatedMetadataNodeSummary> addRelationships(List<RelatedMetadataNodeSummary> currentRelationships,
                                                              List<RelatedMetadataNodeSummary> newRelationships)
    {
        if (currentRelationships == null)
        {
            return newRelationships;
        }

        List<RelatedMetadataNodeSummary> combinedRelationships = new ArrayList<>(currentRelationships);
        Set<String>                      relationshipGUIDs     = new HashSet<>();

        for (RelatedMetadataNodeSummary relationship : currentRelationships)
        {
            relationshipGUIDs.add(relationship.getRelationshipHeader().getGUID());
        }

        for (RelatedMetadataNodeSummary relationship : newRelationships)
        {
            if (relationshipGUIDs.add(relationship.getRelationshipHeader().getGUID()))
            {
                combinedRelationships.add(relationship);
            }
        }

        return combinedRelationships;
    }


    /**
     * Assemble details from the relationship into the various parts of the lineage graph.
     *
     * @param relationship relationship to read
     * @param lineageAssets map of linked assets
     * @param relationshipList list of processed relationships
     */
    private void setupLineageAsset(RelatedMetadataNodeSummary       relationship,
                                   Map<String, LineageLink>         lineageAssets,
                                   List<RelatedMetadataNodeSummary> relationshipList)
    {
        String relationshipName        = this.getRelationshipName(relationship);
        String relationshipSupplyChain = null;

        if (relationship.getRelationshipProperties() instanceof LineageRelationshipProperties lineageRelationshipProperties)
        {
            relationshipSupplyChain = lineageRelationshipProperties.getISCQualifiedName();
        }

        LineageLink currentLineageLinks = lineageAssets.get(relationship.getRelatedElement().getElementHeader().getGUID());

        if (currentLineageLinks == null)
        {
            currentLineageLinks = new LineageLink(null, null);
        }

        Set<String> currentRelationshipNames = currentLineageLinks.relationshipTypes;

        if (currentRelationshipNames == null)
        {
            currentRelationshipNames = new HashSet<>();
        }

        currentRelationshipNames.add(relationshipName);

        Set<String> currentInformationSupplyChains = currentLineageLinks.informationSupplyChains;

        if (relationshipSupplyChain != null)
        {
            if (currentInformationSupplyChains == null)
            {
                currentInformationSupplyChains = new HashSet<>();
            }

            currentInformationSupplyChains.add(relationshipSupplyChain);
        }

        lineageAssets.put(relationship.getRelatedElement().getElementHeader().getGUID(), new LineageLink(currentRelationshipNames, currentInformationSupplyChains));
        relationshipList.add(relationship);
    }


    /**
     * Extract the name of the relationship from a relationship.
     *
     * @param relationship relationship to query
     * @return relationship name
     */
    private String getRelationshipName(RelatedMetadataNodeSummary relationship)
    {
        /*
         * The default name is the type name
         */
        String relationshipName = relationship.getRelationshipHeader().getType().getTypeName();

        /*
         * If the relationship has a label then this is used to embellish the relationship name.
         */
        String label = null;

        if (relationship.getRelationshipProperties() instanceof LabeledRelationshipProperties labeledRelationshipProperties)
        {
            label = labeledRelationshipProperties.getLabel();
        }

        if (label != null)
        {
            relationshipName = label + " [" + relationshipName + "]";
        }

        return relationshipName;
    }


    /**
     * Retrieve all the relevant lineage relationships for an asset.  This considers relationships from the
     * asst itself and any of its schema elements.
     *
     * @param userId calling user
     * @param assetGUID unique identifier of the asset
     * @param direction is this asset upstream or downstream of the asset (or either direction, 0, to start)
     * @param allAnchors Return whether all anchored elements should be returned, or just the ones that are connected to the asset.
     * @param lineageRelationshipTypeNames list of requested type names
     * @param relationshipQueryTypeName relationship type to retrieve the lineage relationships with - null means all types
     * @param limitToInformationSupplyChain qualified name to control retrieval
     * @param queryOptions options for the query
     * @return list for relationships - may be empty
     * @throws InvalidParameterException invalid parameter - not expected
     * @throws PropertyServerException problem accessing the repository
     * @throws UserNotAuthorizedException security problem
     */
    private List<RelatedMetadataNodeSummary> getAssetLineageRelationships(String       userId,
                                                                          String       assetGUID,
                                                                          boolean      allAnchors,
                                                                          int          direction,
                                                                          List<String> lineageRelationshipTypeNames,
                                                                          String       relationshipQueryTypeName,
                                                                          String       limitToInformationSupplyChain,
                                                                          QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                            PropertyServerException,
                                                                                                            UserNotAuthorizedException
    {
        List<RelatedMetadataNodeSummary> lineageRelationships = new ArrayList<>();

       /*
        * Begin by retrieving all the relationships for the asset and filtering out the lineage relationships.
        */
        List<RelatedMetadataElement> assetRelationships = this.getLineageRelationshipsForElement(userId,
                                                                                                 assetGUID,
                                                                                                 direction,
                                                                                                 lineageRelationshipTypeNames,
                                                                                                 relationshipQueryTypeName,
                                                                                                 limitToInformationSupplyChain,
                                                                                                 queryOptions);

        if (assetRelationships != null)
        {
            lineageRelationships.addAll(propertyHelper.getRelatedNodeSummaries(assetGUID, assetRelationships));
        }

        if (allAnchors)
        {
            /*
             * Now find the SchemaElements that belong to the asset.
             */
            SearchClassifications         searchClassifications    = new SearchClassifications();
            List<ClassificationCondition> classificationConditions = new ArrayList<>();
            ClassificationCondition       classificationCondition  = new ClassificationCondition();
            SearchProperties              searchProperties         = new SearchProperties();
            List<PropertyCondition>       propertyConditions       = new ArrayList<>();
            PropertyCondition             propertyCondition        = new PropertyCondition();
            PrimitiveTypePropertyValue    primitivePropertyValue   = new PrimitiveTypePropertyValue();

            primitivePropertyValue.setPrimitiveTypeCategory(PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_STRING);
            primitivePropertyValue.setPrimitiveValue(assetGUID);
            primitivePropertyValue.setTypeName(PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_STRING.getDisplayName());

            propertyCondition.setProperty(OpenMetadataProperty.ANCHOR_GUID.name);
            propertyCondition.setOperator(PropertyComparisonOperator.EQ);
            propertyCondition.setValue(primitivePropertyValue);
            propertyConditions.add(propertyCondition);
            searchProperties.setMatchCriteria(MatchCriteria.ALL);
            searchProperties.setConditions(propertyConditions);

            classificationCondition.setName(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName);
            classificationCondition.setSearchProperties(searchProperties);
            classificationConditions.add(classificationCondition);
            searchClassifications.setMatchCriteria(MatchCriteria.ALL);
            searchClassifications.setConditions(classificationConditions);

            QueryOptions schemaQueryOptions = new QueryOptions(queryOptions);

            schemaQueryOptions.setMetadataElementTypeName(OpenMetadataType.SCHEMA_ELEMENT.typeName);

            List<OpenMetadataElement> anchoredElements = openMetadataClient.findMetadataElements(userId,
                                                                                                 null,
                                                                                                 searchClassifications,
                                                                                                 schemaQueryOptions);

            /*
             * For each schema element in the asset, retrieve its lineage relationships
             */
            if (anchoredElements != null)
            {
                for (OpenMetadataElement anchoredElement : anchoredElements)
                {
                    List<RelatedMetadataElement> schemaRelationships = this.getLineageRelationshipsForElement(userId,
                                                                                                              anchoredElement.getElementGUID(),
                                                                                                              direction,
                                                                                                              lineageRelationshipTypeNames,
                                                                                                              relationshipQueryTypeName,
                                                                                                              limitToInformationSupplyChain,
                                                                                                              queryOptions);

                    if (schemaRelationships != null)
                    {
                        lineageRelationships.addAll(propertyHelper.getRelatedNodeSummaries(assetGUID, schemaRelationships));
                    }
                }
            }
        }

        if (! lineageRelationships.isEmpty())
        {
            return lineageRelationships;
        }

        return null;
    }


    /**
     * Return the lineage relationships for a particular element.
     *
     * @param userId calling user
     * @param elementGUID starting element
     * @param direction is this asset upstream or downstream of the asset (or either direction, 0, to start)
     * @param lineageRelationshipTypeNames list of requested type names
     * @param relationshipQueryTypeName relationship type to retrieve the lineage relationships with - null means all types
     * @param limitToInformationSupplyChain qualified name to control retrieval
     * @param queryOptions options for the query
     * @return list for relationships - may be empty
     * @throws InvalidParameterException invalid parameter - not expected
     * @throws PropertyServerException problem accessing the repository
     * @throws UserNotAuthorizedException security problem
     */
    List<RelatedMetadataElement> getLineageRelationshipsForElement(String       userId,
                                                                   String       elementGUID,
                                                                   int          direction,
                                                                   List<String> lineageRelationshipTypeNames,
                                                                   String       relationshipQueryTypeName,
                                                                   String       limitToInformationSupplyChain,
                                                                   QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                         PropertyServerException,
                                                                                                         UserNotAuthorizedException
    {
        final String methodName = "getLineageRelationshipsForElement";

        List<RelatedMetadataElement> lineageRelationships = new ArrayList<>();

        /*
         * Retrieve the relationships of the query type (all types if it is null) and keep the requested
         * lineage relationships.
         */
        RelatedMetadataElementList relationships = openMetadataClient.getRelatedMetadataElements(userId,
                                                                                                 elementGUID,
                                                                                                 direction,
                                                                                                 relationshipQueryTypeName,
                                                                                                 queryOptions);

        if ((relationships != null) && (relationships.getElementList() != null))
        {
            for (RelatedMetadataElement relationship : relationships.getElementList())
            {
                if ((relationship != null) &&
                        (this.isRequestedLineageRelationship(relationship, lineageRelationshipTypeNames, queryOptions)))
                {
                    if (limitToInformationSupplyChain != null)
                    {
                        String relationshipSupplyChain = propertyHelper.getStringProperty(localServiceName,
                                                                                          OpenMetadataProperty.ISC_QUALIFIED_NAME.name,
                                                                                          relationship.getRelationshipProperties(),
                                                                                          methodName);

                        if (limitToInformationSupplyChain.equals(relationshipSupplyChain))
                        {
                            lineageRelationships.add(relationship);
                        }
                    }
                    else
                    {
                        lineageRelationships.add(relationship);
                    }
                }
            }
        }

        return lineageRelationships;
    }


    /**
     * Return all the elements that are anchored to an asset plus relationships between these elements and to other elements.
     *
     * @param userId calling user
     * @param assetGUID unique identifier of the asset
     * @param queryOptions options to control the query
     * @return graph of elements
     * @throws InvalidParameterException the name is invalid
     * @throws PropertyServerException a problem access in the property server
     * @throws UserNotAuthorizedException the user does not have access to the properties
     */
    public AssetGraph getAssetGraph(String       userId,
                                    String       assetGUID,
                                    QueryOptions queryOptions) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException
    {
        final String methodName    = "getAssetGraph";
        final String guidParameter = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, guidParameter, methodName);

        OpenMetadataRootElement asset = this.getAssetByGUID(userId, assetGUID, queryOptions);

        if (asset != null)
        {
            /*
             * Save the asset details into the asset graph bean.
             */
            AssetGraph assetGraph = new AssetGraph(asset);

            /*
             * This map will hold all the relationships retrieved for the graph.  It initially,
             * holds the relationships connected to the starting asset - however, as the related
             * elements are extracted, their relationships are added.
             */
            Map<String, RelatedMetadataElement> receivedRelationships = new HashMap<>();
            Map<String, String> receivedRelationshipStartingElementGUIDs = new HashMap<>();

            /*
             * This list holds the qualified names of information supply chains listed in the lineage relationships.
             */
            List<String> iscQualifiedNames = new ArrayList<>();

            RelatedMetadataElementList relationships = openMetadataClient.getRelatedMetadataElements(userId,
                                                                                                     assetGUID,
                                                                                                     0,
                                                                                                     null,
                                                                                                     queryOptions);

            if ((relationships != null) && (relationships.getElementList() != null))
            {
                for (RelatedMetadataElement relationship : relationships.getElementList())
                {
                    if (relationship != null)
                    {
                        /*
                         * Save the relationship if it is structural.  The relationships relating to ongoing dynamic activity are ignored.
                         */
                        if ((! propertyHelper.isTypeOf(relationship, OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeName)) &&
                                (! propertyHelper.isTypeOf(relationship, OpenMetadataType.REPORT_SUBJECT_RELATIONSHIP.typeName)))
                        {
                            receivedRelationships.put(relationship.getRelationshipGUID(), relationship);
                            receivedRelationshipStartingElementGUIDs.put(relationship.getRelationshipGUID(), assetGUID);
                        }

                        /*
                         * The information supply chain is extracted from all relationships to build up the list of
                         * information supply chains that the asset is involved with.
                         */
                        String iscQualifiedName = propertyHelper.getStringProperty(localServiceName,
                                                                                   OpenMetadataProperty.ISC_QUALIFIED_NAME.name,
                                                                                   relationship.getRelationshipProperties(),
                                                                                   methodName);

                        if ((iscQualifiedName != null) && (! iscQualifiedNames.contains(iscQualifiedName)))
                        {
                            iscQualifiedNames.add(iscQualifiedName);
                        }
                    }
                }
            }


            /*
             * Now retrieve all the entities anchored to the starting asset.  This is done as a single
             * query for performance reasons (each call to the repository costs).  Notice the
             * results are limited by the paging values set by the caller.
             */
            SearchClassifications         searchClassifications    = new SearchClassifications();
            List<ClassificationCondition> classificationConditions = new ArrayList<>();
            ClassificationCondition       classificationCondition  = new ClassificationCondition();
            SearchProperties              searchProperties         = new SearchProperties();
            List<PropertyCondition>       propertyConditions       = new ArrayList<>();
            PropertyCondition             propertyCondition        = new PropertyCondition();
            PrimitiveTypePropertyValue    primitivePropertyValue   = new PrimitiveTypePropertyValue();

            primitivePropertyValue.setPrimitiveTypeCategory(PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_STRING);
            primitivePropertyValue.setPrimitiveValue(asset.getElementHeader().getGUID());
            primitivePropertyValue.setTypeName(PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_STRING.getDisplayName());

            propertyCondition.setProperty(OpenMetadataProperty.ANCHOR_GUID.name);
            propertyCondition.setOperator(PropertyComparisonOperator.EQ);
            propertyCondition.setValue(primitivePropertyValue);
            propertyConditions.add(propertyCondition);
            searchProperties.setMatchCriteria(MatchCriteria.ALL);
            searchProperties.setConditions(propertyConditions);

            classificationCondition.setName(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName);
            classificationCondition.setSearchProperties(searchProperties);
            classificationConditions.add(classificationCondition);
            searchClassifications.setMatchCriteria(MatchCriteria.ALL);
            searchClassifications.setConditions(classificationConditions);

            List<OpenMetadataElement> anchoredElements = openMetadataClient.findMetadataElements(userId,
                                                                                                 null,
                                                                                                 searchClassifications,
                                                                                                 queryOptions);

            assetGraph.setAnchoredElements(propertyHelper.getMetadataElementSummaries(anchoredElements));

            /*
             * For each anchored element, retrieve all of its relationships.  After this we have the information
             * to create a graph.
             */
            if (anchoredElements != null)
            {
                for (OpenMetadataElement metadataElement : anchoredElements)
                {
                    if (metadataElement != null)
                    {
                        relationships = openMetadataClient.getRelatedMetadataElements(userId,
                                                                                      metadataElement.getElementGUID(),
                                                                                      0,
                                                                                      null,
                                                                                      queryOptions);
                        if ((relationships != null) && (relationships.getElementList() != null))
                        {
                            for (RelatedMetadataElement relationship : relationships.getElementList())
                            {
                                if (relationship != null)
                                {
                                    receivedRelationships.put(relationship.getRelationshipGUID(), relationship);
                                    receivedRelationshipStartingElementGUIDs.put(relationship.getRelationshipGUID(), metadataElement.getElementGUID());

                                    String iscQualifiedName = propertyHelper.getStringProperty(localServiceName,
                                                                                               OpenMetadataProperty.ISC_QUALIFIED_NAME.name,
                                                                                               relationship.getRelationshipProperties(),
                                                                                               methodName);

                                    if ((iscQualifiedName != null) && (!iscQualifiedNames.contains(iscQualifiedName)))
                                    {
                                        iscQualifiedNames.add(iscQualifiedName);
                                    }
                                }
                            }
                        }
                    }
                }
            }

            /*
             * Convert relationships
             */
            if (! receivedRelationships.isEmpty())
            {
                List<RelatedMetadataNodeSummary> metadataRelationships = new ArrayList<>();

                for (String relationshipGUID : receivedRelationships.keySet())
                {
                    if (relationshipGUID != null)
                    {
                        RelatedMetadataNodeSummary metadataRelationship = propertyHelper.getRelatedNodeSummary(receivedRelationshipStartingElementGUIDs.get(relationshipGUID),
                                                                                                               receivedRelationships.get(relationshipGUID));

                        metadataRelationships.add(metadataRelationship);
                    }
                }

                assetGraph.setRelationships(metadataRelationships);
            }

            /*
             * This list contains the information supply chains associated with the asset.
             */
            List<MetadataElementSummary> informationSupplyChains = new ArrayList<>();

            if (! iscQualifiedNames.isEmpty())
            {
                GetOptions iscGetOptions = new GetOptions(queryOptions);

                iscGetOptions.setMetadataElementTypeName(OpenMetadataType.INFORMATION_SUPPLY_CHAIN.typeName);

                for (String iscQualifiedName : iscQualifiedNames)
                {
                    OpenMetadataElement informationSupplyChain = openMetadataClient.getMetadataElementByUniqueName(userId,
                                                                                                                   iscQualifiedName,
                                                                                                                   OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                                                   iscGetOptions);
                    if (informationSupplyChain != null)
                    {
                        informationSupplyChains.add(propertyHelper.getMetadataElementSummary(informationSupplyChain));
                    }
                }
            }

            if (! informationSupplyChains.isEmpty())
            {
                assetGraph.setPartOfInformationSupplyChains(informationSupplyChains);
            }

            /*
             * Build the various mermaid graphs that show different aspects of the asset graph.
             */
            AssetGraphMermaidGraphBuilder graphBuilder = new AssetGraphMermaidGraphBuilder(assetGraph);

            assetGraph.setAnchorMermaidGraph(graphBuilder.getMermaidGraph());
            assetGraph.setInformationSupplyChainMermaidGraph(graphBuilder.getInformationSupplyChainMermaidGraph());
            assetGraph.setFieldLevelLineageGraph(graphBuilder.getFieldLevelLineageGraph());

            /*
             * The asset graph's action graph covers actions on any of the asset's anchored elements, so it
             * replaces the action graph of the asset alone (inherited from the asset's root element) when there is one.
             */
            if (graphBuilder.getActionGraph() != null)
            {
                assetGraph.setActionMermaidGraph(graphBuilder.getActionGraph());
            }
            assetGraph.setLocalLineageGraph(graphBuilder.getLocalLineageGraph());

            return assetGraph;
        }


        return null;
    }


    /**
     * Attach an asset that holds a log to the element that the log is about.
     *
     * @param userId                 userId of the user making the request
     * @param elementGUID unique identifier of the element that the log is about
     * @param logAssetGUID unique identifier of the asset that holds the log
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkAssociatedLog(String                   userId,
                                  String                   elementGUID,
                                  String                   logAssetGUID,
                                  MakeAnchorOptions        makeAnchorOptions,
                                  AssociatedLogProperties  relationshipProperties) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        final String methodName            = "linkAssociatedLog";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "logAssetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(logAssetGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.ASSOCIATED_LOG_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        logAssetGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach an asset that holds a log from the element that the log was about.
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element that the log is about
     * @param logAssetGUID unique identifier of the asset that holds the log
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachAssociatedLog(String        userId,
                                    String        elementGUID,
                                    String        logAssetGUID,
                                    DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                  PropertyServerException,
                                                                                  UserNotAuthorizedException
    {
        final String methodName            = "detachAssociatedLog";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "logAssetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(logAssetGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.ASSOCIATED_LOG_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        logAssetGUID,
                                                        deleteOptions);
    }


    /**
     * Attach an asset holding sample data to the element that the sample was taken from.
     *
     * @param userId                 userId of the user making the request
     * @param elementGUID unique identifier of the element that the sample was taken from
     * @param sampleDataGUID unique identifier of the asset holding the sample data
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkSampleData(String                userId,
                               String                elementGUID,
                               String                sampleDataGUID,
                               MakeAnchorOptions     makeAnchorOptions,
                               SampleDataProperties  relationshipProperties) throws InvalidParameterException,
                                                                                    PropertyServerException,
                                                                                    UserNotAuthorizedException
    {
        final String methodName            = "linkSampleData";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "sampleDataGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(sampleDataGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.SAMPLE_DATA_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        sampleDataGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach an asset holding sample data from the element that the sample was taken from.
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID unique identifier of the element that the sample was taken from
     * @param sampleDataGUID unique identifier of the asset holding the sample data
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachSampleData(String        userId,
                                 String        elementGUID,
                                 String        sampleDataGUID,
                                 DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        final String methodName            = "detachSampleData";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "sampleDataGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(sampleDataGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.SAMPLE_DATA_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        sampleDataGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a port to the process that owns it.
     *
     * @param userId                 userId of the user making the request
     * @param processGUID unique identifier of the process that owns the port
     * @param portGUID unique identifier of the port
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkProcessPort(String                 userId,
                                String                 processGUID,
                                String                 portGUID,
                                MakeAnchorOptions      makeAnchorOptions,
                                ProcessPortProperties  relationshipProperties) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        final String methodName            = "linkProcessPort";
        final String end1GUIDParameterName = "processGUID";
        final String end2GUIDParameterName = "portGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(processGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(portGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.PROCESS_PORT_RELATIONSHIP.typeName,
                                                        processGUID,
                                                        portGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a port from the process that owned it.
     *
     * @param userId                 userId of the user making the request.
     * @param processGUID unique identifier of the process that owns the port
     * @param portGUID unique identifier of the port
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachProcessPort(String        userId,
                                  String        processGUID,
                                  String        portGUID,
                                  DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        final String methodName            = "detachProcessPort";
        final String end1GUIDParameterName = "processGUID";
        final String end2GUIDParameterName = "portGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(processGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(portGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.PROCESS_PORT_RELATIONSHIP.typeName,
                                                        processGUID,
                                                        portGUID,
                                                        deleteOptions);
    }


    /**
     * Attach an archive file to the collection that describes its contents.
     *
     * @param userId                 userId of the user making the request
     * @param archiveFileGUID unique identifier of the archive file
     * @param collectionGUID unique identifier of the collection describing the archive's contents
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkArchiveContents(String                     userId,
                                    String                     archiveFileGUID,
                                    String                     collectionGUID,
                                    MakeAnchorOptions          makeAnchorOptions,
                                    ArchiveContentsProperties  relationshipProperties) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        final String methodName            = "linkArchiveContents";
        final String end1GUIDParameterName = "archiveFileGUID";
        final String end2GUIDParameterName = "collectionGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(archiveFileGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(collectionGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.ARCHIVE_CONTENTS_RELATIONSHIP.typeName,
                                                        archiveFileGUID,
                                                        collectionGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach an archive file from the collection that described its contents.
     *
     * @param userId                 userId of the user making the request.
     * @param archiveFileGUID unique identifier of the archive file
     * @param collectionGUID unique identifier of the collection describing the archive's contents
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachArchiveContents(String        userId,
                                      String        archiveFileGUID,
                                      String        collectionGUID,
                                      DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                    PropertyServerException,
                                                                                    UserNotAuthorizedException
    {
        final String methodName            = "detachArchiveContents";
        final String end1GUIDParameterName = "archiveFileGUID";
        final String end2GUIDParameterName = "collectionGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(archiveFileGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(collectionGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.ARCHIVE_CONTENTS_RELATIONSHIP.typeName,
                                                        archiveFileGUID,
                                                        collectionGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a media file to another media file that is related to it.
     *
     * @param userId                 userId of the user making the request
     * @param mediaFileGUID unique identifier of the media file
     * @param linkedMediaFileGUID unique identifier of the related media file
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkLinkedMedia(String                 userId,
                                String                 mediaFileGUID,
                                String                 linkedMediaFileGUID,
                                MakeAnchorOptions      makeAnchorOptions,
                                LinkedMediaProperties  relationshipProperties) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        final String methodName            = "linkLinkedMedia";
        final String end1GUIDParameterName = "mediaFileGUID";
        final String end2GUIDParameterName = "linkedMediaFileGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(mediaFileGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(linkedMediaFileGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.LINKED_MEDIA_RELATIONSHIP.typeName,
                                                        mediaFileGUID,
                                                        linkedMediaFileGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a media file from another media file that was related to it.
     *
     * @param userId                 userId of the user making the request.
     * @param mediaFileGUID unique identifier of the media file
     * @param linkedMediaFileGUID unique identifier of the related media file
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachLinkedMedia(String        userId,
                                  String        mediaFileGUID,
                                  String        linkedMediaFileGUID,
                                  DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        final String methodName            = "detachLinkedMedia";
        final String end1GUIDParameterName = "mediaFileGUID";
        final String end2GUIDParameterName = "linkedMediaFileGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(mediaFileGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(linkedMediaFileGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.LINKED_MEDIA_RELATIONSHIP.typeName,
                                                        mediaFileGUID,
                                                        linkedMediaFileGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a security access control to the secrets collection that defines it.
     *
     * @param userId                 userId of the user making the request
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param securityAccessControlGUID unique identifier of the security access control
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkResourcePermissions(String                         userId,
                                        String                         secretsCollectionGUID,
                                        String                         securityAccessControlGUID,
                                        MakeAnchorOptions              makeAnchorOptions,
                                        ResourcePermissionsProperties  relationshipProperties) throws InvalidParameterException,
                                                                                                      PropertyServerException,
                                                                                                      UserNotAuthorizedException
    {
        final String methodName            = "linkResourcePermissions";
        final String end1GUIDParameterName = "secretsCollectionGUID";
        final String end2GUIDParameterName = "securityAccessControlGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(secretsCollectionGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(securityAccessControlGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.RESOURCE_PERMISSIONS_RELATIONSHIP.typeName,
                                                        secretsCollectionGUID,
                                                        securityAccessControlGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a security access control from the secrets collection that defined it.
     *
     * @param userId                 userId of the user making the request.
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param securityAccessControlGUID unique identifier of the security access control
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachResourcePermissions(String        userId,
                                          String        secretsCollectionGUID,
                                          String        securityAccessControlGUID,
                                          DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        final String methodName            = "detachResourcePermissions";
        final String end1GUIDParameterName = "secretsCollectionGUID";
        final String end2GUIDParameterName = "securityAccessControlGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(secretsCollectionGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(securityAccessControlGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.RESOURCE_PERMISSIONS_RELATIONSHIP.typeName,
                                                        secretsCollectionGUID,
                                                        securityAccessControlGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a security list to the secrets collection that lists it.
     *
     * @param userId                 userId of the user making the request
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param securityListGUID unique identifier of the security list
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkSecretsCollectionSecurityList(String                                   userId,
                                                  String                                   secretsCollectionGUID,
                                                  String                                   securityListGUID,
                                                  MakeAnchorOptions                        makeAnchorOptions,
                                                  SecretsCollectionSecurityListProperties  relationshipProperties) throws InvalidParameterException,
                                                                                                                          PropertyServerException,
                                                                                                                          UserNotAuthorizedException
    {
        final String methodName            = "linkSecretsCollectionSecurityList";
        final String end1GUIDParameterName = "secretsCollectionGUID";
        final String end2GUIDParameterName = "securityListGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(secretsCollectionGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(securityListGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.SECRETS_COLLECTION_SECURITY_LIST_RELATIONSHIP.typeName,
                                                        secretsCollectionGUID,
                                                        securityListGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a security list from the secrets collection that listed it.
     *
     * @param userId                 userId of the user making the request.
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param securityListGUID unique identifier of the security list
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachSecretsCollectionSecurityList(String        userId,
                                                    String        secretsCollectionGUID,
                                                    String        securityListGUID,
                                                    DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                                  PropertyServerException,
                                                                                                  UserNotAuthorizedException
    {
        final String methodName            = "detachSecretsCollectionSecurityList";
        final String end1GUIDParameterName = "secretsCollectionGUID";
        final String end2GUIDParameterName = "securityListGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(secretsCollectionGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(securityListGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.SECRETS_COLLECTION_SECURITY_LIST_RELATIONSHIP.typeName,
                                                        secretsCollectionGUID,
                                                        securityListGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a user identity to the secrets collection that configures its account.
     *
     * @param userId                 userId of the user making the request
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param userIdentityGUID unique identifier of the user identity
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkUserAccount(String                 userId,
                                String                 secretsCollectionGUID,
                                String                 userIdentityGUID,
                                MakeAnchorOptions      makeAnchorOptions,
                                UserAccountProperties  relationshipProperties) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        final String methodName            = "linkUserAccount";
        final String end1GUIDParameterName = "secretsCollectionGUID";
        final String end2GUIDParameterName = "userIdentityGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(secretsCollectionGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(userIdentityGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.USER_ACCOUNT_RELATIONSHIP.typeName,
                                                        secretsCollectionGUID,
                                                        userIdentityGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a user identity from the secrets collection that configured its account.
     *
     * @param userId                 userId of the user making the request.
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param userIdentityGUID unique identifier of the user identity
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachUserAccount(String        userId,
                                  String        secretsCollectionGUID,
                                  String        userIdentityGUID,
                                  DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        final String methodName            = "detachUserAccount";
        final String end1GUIDParameterName = "secretsCollectionGUID";
        final String end2GUIDParameterName = "userIdentityGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(secretsCollectionGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(userIdentityGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.USER_ACCOUNT_RELATIONSHIP.typeName,
                                                        secretsCollectionGUID,
                                                        userIdentityGUID,
                                                        deleteOptions);
    }


    /*
     * =====================================================================================================================
     * Asset log classifications
     */


    /**
     * Classify an asset to say that it holds an audit log.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID unique identifier of the asset
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAssetAsAuditLog(String                 userId,
                                   String                 assetGUID,
                                   AuditLogProperties     properties,
                                   MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        final String methodName        = "setAssetAsAuditLog";
        final String guidParameterName = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          assetGUID,
                                                          OpenMetadataType.AUDIT_LOG_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the audit log designation from an asset.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID unique identifier of the asset
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAssetAsAuditLog(String                userId,
                                     String                assetGUID,
                                     MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        final String methodName        = "clearAssetAsAuditLog";
        final String guidParameterName = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            assetGUID,
                                                            OpenMetadataType.AUDIT_LOG_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify an asset to say that it holds a lineage log.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID unique identifier of the asset
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAssetAsLineageLog(String                 userId,
                                     String                 assetGUID,
                                     LineageLogProperties   properties,
                                     MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        final String methodName        = "setAssetAsLineageLog";
        final String guidParameterName = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          assetGUID,
                                                          OpenMetadataType.LINEAGE_LOG_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the lineage log designation from an asset.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID unique identifier of the asset
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAssetAsLineageLog(String                userId,
                                       String                assetGUID,
                                       MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                             PropertyServerException,
                                                                                             UserNotAuthorizedException
    {
        final String methodName        = "clearAssetAsLineageLog";
        final String guidParameterName = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            assetGUID,
                                                            OpenMetadataType.LINEAGE_LOG_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify an asset to say that it holds a metering log.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID unique identifier of the asset
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAssetAsMeteringLog(String                 userId,
                                      String                 assetGUID,
                                      MeteringLogProperties  properties,
                                      MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        final String methodName        = "setAssetAsMeteringLog";
        final String guidParameterName = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          assetGUID,
                                                          OpenMetadataType.METERING_LOG_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the metering log designation from an asset.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID unique identifier of the asset
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAssetAsMeteringLog(String                userId,
                                        String                assetGUID,
                                        MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        final String methodName        = "clearAssetAsMeteringLog";
        final String guidParameterName = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            assetGUID,
                                                            OpenMetadataType.METERING_LOG_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify an asset to say that it holds a security log.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID unique identifier of the asset
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAssetAsSecurityLog(String                 userId,
                                      String                 assetGUID,
                                      SecurityLogProperties  properties,
                                      MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        final String methodName        = "setAssetAsSecurityLog";
        final String guidParameterName = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          assetGUID,
                                                          OpenMetadataType.SECURITY_LOG_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the security log designation from an asset.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID unique identifier of the asset
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAssetAsSecurityLog(String                userId,
                                        String                assetGUID,
                                        MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        final String methodName        = "clearAssetAsSecurityLog";
        final String guidParameterName = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            assetGUID,
                                                            OpenMetadataType.SECURITY_LOG_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify an asset to say that it holds a backlog of exceptions that need to be resolved.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID unique identifier of the asset
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAssetAsExceptionBacklog(String                      userId,
                                           String                      assetGUID,
                                           ExceptionBacklogProperties  properties,
                                           MetadataSourceOptions       metadataSourceOptions) throws InvalidParameterException,
                                                                                                     PropertyServerException,
                                                                                                     UserNotAuthorizedException
    {
        final String methodName        = "setAssetAsExceptionBacklog";
        final String guidParameterName = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          assetGUID,
                                                          OpenMetadataType.EXCEPTION_BACKLOG_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the exception backlog designation from an asset.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID unique identifier of the asset
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAssetAsExceptionBacklog(String                userId,
                                             String                assetGUID,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                   PropertyServerException,
                                                                                                   UserNotAuthorizedException
    {
        final String methodName        = "clearAssetAsExceptionBacklog";
        final String guidParameterName = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            assetGUID,
                                                            OpenMetadataType.EXCEPTION_BACKLOG_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify an asset to say that it holds the results of analysing a log.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID unique identifier of the asset
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAssetAsLogAnalysis(String                 userId,
                                      String                 assetGUID,
                                      LogAnalysisProperties  properties,
                                      MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        final String methodName        = "setAssetAsLogAnalysis";
        final String guidParameterName = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          assetGUID,
                                                          OpenMetadataType.LOG_ANALYSIS_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the log analysis designation from an asset.
     *
     * @param userId                 userId of the user making the request.
     * @param assetGUID unique identifier of the asset
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAssetAsLogAnalysis(String                userId,
                                        String                assetGUID,
                                        MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        final String methodName        = "clearAssetAsLogAnalysis";
        final String guidParameterName = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(assetGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            assetGUID,
                                                            OpenMetadataType.LOG_ANALYSIS_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /*
     * =====================================================================================================================
     * Deployed API classifications
     */


    /**
     * Classify a deployed API to say that it provides a listener interface.
     *
     * @param userId                 userId of the user making the request.
     * @param deployedAPIGUID unique identifier of the deployed API
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAPIAsListenerInterface(String                       userId,
                                          String                       deployedAPIGUID,
                                          ListenerInterfaceProperties  properties,
                                          MetadataSourceOptions        metadataSourceOptions) throws InvalidParameterException,
                                                                                                     PropertyServerException,
                                                                                                     UserNotAuthorizedException
    {
        final String methodName        = "setAPIAsListenerInterface";
        final String guidParameterName = "deployedAPIGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(deployedAPIGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          deployedAPIGUID,
                                                          OpenMetadataType.LISTENER_INTERFACE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the listener interface designation from a deployed API.
     *
     * @param userId                 userId of the user making the request.
     * @param deployedAPIGUID unique identifier of the deployed API
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAPIAsListenerInterface(String                userId,
                                            String                deployedAPIGUID,
                                            MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                  PropertyServerException,
                                                                                                  UserNotAuthorizedException
    {
        final String methodName        = "clearAPIAsListenerInterface";
        final String guidParameterName = "deployedAPIGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(deployedAPIGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            deployedAPIGUID,
                                                            OpenMetadataType.LISTENER_INTERFACE_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify a deployed API to say that it provides a publisher interface.
     *
     * @param userId                 userId of the user making the request.
     * @param deployedAPIGUID unique identifier of the deployed API
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAPIAsPublisherInterface(String                        userId,
                                           String                        deployedAPIGUID,
                                           PublisherInterfaceProperties  properties,
                                           MetadataSourceOptions         metadataSourceOptions) throws InvalidParameterException,
                                                                                                       PropertyServerException,
                                                                                                       UserNotAuthorizedException
    {
        final String methodName        = "setAPIAsPublisherInterface";
        final String guidParameterName = "deployedAPIGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(deployedAPIGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          deployedAPIGUID,
                                                          OpenMetadataType.PUBLISHER_INTERFACE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the publisher interface designation from a deployed API.
     *
     * @param userId                 userId of the user making the request.
     * @param deployedAPIGUID unique identifier of the deployed API
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAPIAsPublisherInterface(String                userId,
                                             String                deployedAPIGUID,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                   PropertyServerException,
                                                                                                   UserNotAuthorizedException
    {
        final String methodName        = "clearAPIAsPublisherInterface";
        final String guidParameterName = "deployedAPIGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(deployedAPIGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            deployedAPIGUID,
                                                            OpenMetadataType.PUBLISHER_INTERFACE_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /**
     * Classify a deployed API to say that it provides a request-response interface.
     *
     * @param userId                 userId of the user making the request.
     * @param deployedAPIGUID unique identifier of the deployed API
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAPIAsRequestResponseInterface(String                              userId,
                                                 String                              deployedAPIGUID,
                                                 RequestResponseInterfaceProperties  properties,
                                                 MetadataSourceOptions               metadataSourceOptions) throws InvalidParameterException,
                                                                                                                   PropertyServerException,
                                                                                                                   UserNotAuthorizedException
    {
        final String methodName        = "setAPIAsRequestResponseInterface";
        final String guidParameterName = "deployedAPIGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(deployedAPIGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          deployedAPIGUID,
                                                          OpenMetadataType.REQUEST_RESPONSE_INTERFACE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the request-response interface designation from a deployed API.
     *
     * @param userId                 userId of the user making the request.
     * @param deployedAPIGUID unique identifier of the deployed API
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAPIAsRequestResponseInterface(String                userId,
                                                   String                deployedAPIGUID,
                                                   MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                         PropertyServerException,
                                                                                                         UserNotAuthorizedException
    {
        final String methodName        = "clearAPIAsRequestResponseInterface";
        final String guidParameterName = "deployedAPIGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(deployedAPIGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            deployedAPIGUID,
                                                            OpenMetadataType.REQUEST_RESPONSE_INTERFACE_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /*
     * =====================================================================================================================
     * Data asset encoding classification
     */


    /**
     * Classify a data asset to describe how its data is encoded.
     *
     * @param userId                 userId of the user making the request.
     * @param dataAssetGUID unique identifier of the data asset
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setDataAssetEncoding(String                       userId,
                                     String                       dataAssetGUID,
                                     DataAssetEncodingProperties  properties,
                                     MetadataSourceOptions        metadataSourceOptions) throws InvalidParameterException,
                                                                                                PropertyServerException,
                                                                                                UserNotAuthorizedException
    {
        final String methodName        = "setDataAssetEncoding";
        final String guidParameterName = "dataAssetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataAssetGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          dataAssetGUID,
                                                          OpenMetadataType.DATA_ASSET_ENCODING_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the encoding description from a data asset.
     *
     * @param userId                 userId of the user making the request.
     * @param dataAssetGUID unique identifier of the data asset
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearDataAssetEncoding(String                userId,
                                       String                dataAssetGUID,
                                       MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                             PropertyServerException,
                                                                                             UserNotAuthorizedException
    {
        final String methodName        = "clearDataAssetEncoding";
        final String guidParameterName = "dataAssetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(dataAssetGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            dataAssetGUID,
                                                            OpenMetadataType.DATA_ASSET_ENCODING_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /*
     * =====================================================================================================================
     * Cloud platform classification
     */


    /**
     * Classify a software server platform to say that it is a cloud platform.
     *
     * @param userId                 userId of the user making the request.
     * @param softwareServerPlatformGUID unique identifier of the software server platform
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAsCloudPlatform(String                   userId,
                                   String                   softwareServerPlatformGUID,
                                   CloudPlatformProperties  properties,
                                   MetadataSourceOptions    metadataSourceOptions) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        final String methodName        = "setAsCloudPlatform";
        final String guidParameterName = "softwareServerPlatformGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(softwareServerPlatformGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          softwareServerPlatformGUID,
                                                          OpenMetadataType.CLOUD_PLATFORM_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the cloud platform designation from a software server platform.
     *
     * @param userId                 userId of the user making the request.
     * @param softwareServerPlatformGUID unique identifier of the software server platform
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAsCloudPlatform(String                userId,
                                     String                softwareServerPlatformGUID,
                                     MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        final String methodName        = "clearAsCloudPlatform";
        final String guidParameterName = "softwareServerPlatformGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(softwareServerPlatformGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            softwareServerPlatformGUID,
                                                            OpenMetadataType.CLOUD_PLATFORM_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /*
     * =====================================================================================================================
     * Cloud provider classification
     */


    /**
     * Classify a host to say that it is a cloud provider.
     *
     * @param userId                 userId of the user making the request.
     * @param hostGUID unique identifier of the host
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setHostAsCloudProvider(String                   userId,
                                       String                   hostGUID,
                                       CloudProviderProperties  properties,
                                       MetadataSourceOptions    metadataSourceOptions) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        final String methodName        = "setHostAsCloudProvider";
        final String guidParameterName = "hostGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(hostGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          hostGUID,
                                                          OpenMetadataType.CLOUD_PROVIDER_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the cloud provider designation from a host.
     *
     * @param userId                 userId of the user making the request.
     * @param hostGUID unique identifier of the host
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearHostAsCloudProvider(String                userId,
                                         String                hostGUID,
                                         MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        final String methodName        = "clearHostAsCloudProvider";
        final String guidParameterName = "hostGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(hostGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            hostGUID,
                                                            OpenMetadataType.CLOUD_PROVIDER_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /*
     * =====================================================================================================================
     * Cloud tenant classification
     */


    /**
     * Classify a software server to say that it is hosting a cloud tenant.
     *
     * @param userId                 userId of the user making the request.
     * @param softwareServerGUID unique identifier of the software server
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setServerAsCloudTenant(String                 userId,
                                       String                 softwareServerGUID,
                                       CloudTenantProperties  properties,
                                       MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                            PropertyServerException,
                                                                                            UserNotAuthorizedException
    {
        final String methodName        = "setServerAsCloudTenant";
        final String guidParameterName = "softwareServerGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(softwareServerGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          softwareServerGUID,
                                                          OpenMetadataType.CLOUD_TENANT_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the cloud tenant designation from a software server.
     *
     * @param userId                 userId of the user making the request.
     * @param softwareServerGUID unique identifier of the software server
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearServerAsCloudTenant(String                userId,
                                         String                softwareServerGUID,
                                         MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        final String methodName        = "clearServerAsCloudTenant";
        final String guidParameterName = "softwareServerGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(softwareServerGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            softwareServerGUID,
                                                            OpenMetadataType.CLOUD_TENANT_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /*
     * =====================================================================================================================
     * Secrets collection profile classification
     */


    /**
     * Classify a secrets collection with a profile of the user accounts that it holds.
     *
     * @param userId                 userId of the user making the request.
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setUserAccountProfile(String                        userId,
                                      String                        secretsCollectionGUID,
                                      UserAccountProfileProperties  properties,
                                      MetadataSourceOptions         metadataSourceOptions) throws InvalidParameterException,
                                                                                                  PropertyServerException,
                                                                                                  UserNotAuthorizedException
    {
        final String methodName        = "setUserAccountProfile";
        final String guidParameterName = "secretsCollectionGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(secretsCollectionGUID, guidParameterName, methodName);

        openMetadataClient.classifyMetadataElementInStore(userId,
                                                          secretsCollectionGUID,
                                                          OpenMetadataType.USER_ACCOUNT_PROFILE_CLASSIFICATION.typeName,
                                                          metadataSourceOptions,
                                                          classificationBuilder.getNewElementProperties(properties, metadataSourceOptions));
    }


    /**
     * Remove the user account profile from a secrets collection.
     *
     * @param userId                 userId of the user making the request.
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearUserAccountProfile(String                userId,
                                        String                secretsCollectionGUID,
                                        MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        final String methodName        = "clearUserAccountProfile";
        final String guidParameterName = "secretsCollectionGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(secretsCollectionGUID, guidParameterName, methodName);

        openMetadataClient.declassifyMetadataElementInStore(userId,
                                                            secretsCollectionGUID,
                                                            OpenMetadataType.USER_ACCOUNT_PROFILE_CLASSIFICATION.typeName,
                                                            metadataSourceOptions);
    }


    /*
     * =====================================================================================================================
     * Port delegation relationship
     */


    /**
     * Attach a port to the port that it delegates to.
     *
     * @param userId                 userId of the user making the request
     * @param delegatingFromPortGUID unique identifier of the port that delegates
     * @param delegatingToPortGUID unique identifier of the port that is delegated to
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkPortDelegation(String                    userId,
                                   String                    delegatingFromPortGUID,
                                   String                    delegatingToPortGUID,
                                   MakeAnchorOptions         makeAnchorOptions,
                                   PortDelegationProperties  relationshipProperties) throws InvalidParameterException,
                                                                                            PropertyServerException,
                                                                                            UserNotAuthorizedException
    {
        final String methodName            = "linkPortDelegation";
        final String end1GUIDParameterName = "delegatingFromPortGUID";
        final String end2GUIDParameterName = "delegatingToPortGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(delegatingFromPortGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(delegatingToPortGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.PORT_DELEGATION_RELATIONSHIP.typeName,
                                                        delegatingFromPortGUID,
                                                        delegatingToPortGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a port from the port that it delegated to.
     *
     * @param userId                 userId of the user making the request.
     * @param delegatingFromPortGUID unique identifier of the port that delegates
     * @param delegatingToPortGUID unique identifier of the port that is delegated to
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachPortDelegation(String        userId,
                                     String        delegatingFromPortGUID,
                                     String        delegatingToPortGUID,
                                     DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        final String methodName            = "detachPortDelegation";
        final String end1GUIDParameterName = "delegatingFromPortGUID";
        final String end2GUIDParameterName = "delegatingToPortGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(delegatingFromPortGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(delegatingToPortGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.PORT_DELEGATION_RELATIONSHIP.typeName,
                                                        delegatingFromPortGUID,
                                                        delegatingToPortGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a report type to a report that was generated using this type.
     *
     * @param userId                 userId of the user making the request
     * @param reportTypeGUID unique identifier of the report type
     * @param reportGUID unique identifier of the report
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkReportTypeInstance(String            userId,
                        String            reportTypeGUID,
                        String            reportGUID,
                        MakeAnchorOptions makeAnchorOptions,
                        ReportTypeInstanceProperties relationshipProperties) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        final String methodName            = "linkReportTypeInstance";
        final String end1GUIDParameterName = "reportTypeGUID";
        final String end2GUIDParameterName = "reportGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(reportTypeGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(reportGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.REPORT_TYPE_INSTANCE_RELATIONSHIP.typeName,
                                                        reportTypeGUID,
                                                        reportGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a report type from a report that was generated using this type.
     *
     * @param userId                 userId of the user making the request.
     * @param reportTypeGUID unique identifier of the report type
     * @param reportGUID unique identifier of the report
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachReportTypeInstance(String        userId,
                          String        reportTypeGUID,
                          String        reportGUID,
                          DeleteOptions deleteOptions) throws InvalidParameterException,
                                                              PropertyServerException,
                                                              UserNotAuthorizedException
    {
        final String methodName            = "detachReportTypeInstance";
        final String end1GUIDParameterName = "reportTypeGUID";
        final String end2GUIDParameterName = "reportGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(reportTypeGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(reportGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.REPORT_TYPE_INSTANCE_RELATIONSHIP.typeName,
                                                        reportTypeGUID,
                                                        reportGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a results set to a report that was generated from it.
     *
     * @param userId                 userId of the user making the request
     * @param resultsSetGUID unique identifier of the results set
     * @param reportGUID unique identifier of the report
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkReportRunOf(String            userId,
                        String            resultsSetGUID,
                        String            reportGUID,
                        MakeAnchorOptions makeAnchorOptions,
                        ReportRunOfProperties relationshipProperties) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        final String methodName            = "linkReportRunOf";
        final String end1GUIDParameterName = "resultsSetGUID";
        final String end2GUIDParameterName = "reportGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(resultsSetGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(reportGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.REPORT_RUN_OF_RELATIONSHIP.typeName,
                                                        resultsSetGUID,
                                                        reportGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a results set from a report that was generated from it.
     *
     * @param userId                 userId of the user making the request.
     * @param resultsSetGUID unique identifier of the results set
     * @param reportGUID unique identifier of the report
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachReportRunOf(String        userId,
                          String        resultsSetGUID,
                          String        reportGUID,
                          DeleteOptions deleteOptions) throws InvalidParameterException,
                                                              PropertyServerException,
                                                              UserNotAuthorizedException
    {
        final String methodName            = "detachReportRunOf";
        final String end1GUIDParameterName = "resultsSetGUID";
        final String end2GUIDParameterName = "reportGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(resultsSetGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(reportGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.REPORT_RUN_OF_RELATIONSHIP.typeName,
                                                        resultsSetGUID,
                                                        reportGUID,
                                                        deleteOptions);
    }
}
