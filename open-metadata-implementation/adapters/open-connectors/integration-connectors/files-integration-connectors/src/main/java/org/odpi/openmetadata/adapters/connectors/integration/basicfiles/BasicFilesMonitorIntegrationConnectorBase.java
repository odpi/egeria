/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.integration.basicfiles;

import org.apache.commons.io.FileUtils;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.controls.FilesTemplateType;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.ffdc.BasicFilesIntegrationConnectorsAuditCode;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.ffdc.BasicFilesIntegrationConnectorsErrorCode;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.ffdc.exception.ConfigException;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.ffdc.exception.FileException;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.ExceptionMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.Connector;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectionCheckedException;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Endpoint;
import org.odpi.openmetadata.frameworks.integration.connectors.IntegrationConnectorBase;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ClassificationExplorerClient;
import org.odpi.openmetadata.frameworks.openmetadata.controls.FileSystemConfigurationProperty;
import org.odpi.openmetadata.frameworks.openmetadata.controls.PlaceholderProperty;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassification;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassifier;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ClassificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.AssetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.FileFolderProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.connectors.CatalogTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwarecapabilities.FileSystemProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.DeleteOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.GetOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.TemplateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.io.File;
import java.io.IOException;
import java.util.*;


/**
 * BasicFilesMonitorIntegrationConnectorBase provides common methods for the connectors in this module.
 */
public abstract class BasicFilesMonitorIntegrationConnectorBase extends IntegrationConnectorBase
{
    /**
     * Maintains a list of directories that are the root of the monitoring.
     */
    private final List<DirectoryToMonitor> directoriesToMonitor = new ArrayList<>();


    /**
     * Indicates that the connector is completely configured and can begin processing.
     * It extracts all the useful configuration from the connection object.
     *
     * @throws ConnectorCheckedException the connector detected a problem.
     * @throws UserNotAuthorizedException the connector was disconnected before/during start
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        super.start();

        /*
         * The first possible catalog target is the endpoint from the connection.  It may be null.
         */
        Endpoint endpoint = connectionBean.getEndpoint();

        if (endpoint != null)
        {
            monitorEndpoint(connectionBean.getConfigurationProperties());
        }
    }


    /**
     * Add fixed endpoint to monitoring list
     *
     * @param configurationProperties configuration properties from the connector's connection
     * @throws ConnectorCheckedException connector problem
     */
    private void monitorEndpoint(Map<String, Object> configurationProperties) throws ConnectorCheckedException
    {
        /*
         * The first possible catalog target is the endpoint from the connection.  It may be null.
         */
        Endpoint endpoint = connectionBean.getEndpoint();

        if ((endpoint != null) && (endpoint.getNetworkAddress() != null))
        {
            String endpointNetworkAddress = endpoint.getNetworkAddress();

            for (DirectoryToMonitor directoryToMonitor : directoriesToMonitor)
            {
                if (endpointNetworkAddress.equals(directoryToMonitor.directoryName))
                {
                    /*
                     * Endpoint already monitored
                     */
                    return;
                }
            }

            DirectoryToMonitor directoryToMonitor = checkDirectoryToMonitor(OpenMetadataType.ENDPOINT.typeName + "::" + OpenMetadataProperty.NETWORK_ADDRESS.name,
                                                                            endpoint.getNetworkAddress(),
                                                                            null,
                                                                            null,
                                                                            null,
                                                                            FilesTemplateType.getDefaultFileTemplates(),
                                                                            null,
                                                                            configurationProperties);

            directoriesToMonitor.add(directoryToMonitor);
        }
    }


    /**
     * Creates a monitor for the target.
     *
     * @param sourceName source of the pathname
     * @param pathName pathname to the directory
     * @param catalogTargetGUID optional catalog target GUID
     * @param dataFolderGUID optional data folder GUID
     * @param deleteMethod should the connector use delete or archive?
     * @param templates names and GUIDs of templates
     * @param fileSystemProperties    properties of the file system
     * @param configurationProperties parameters to further modify the behaviour of the connector.
     * @return directory to monitor structure
     * @throws ConnectorCheckedException connector problem
     */
    protected abstract DirectoryToMonitor createDirectoryToMonitor(String               sourceName,
                                                                   String               pathName,
                                                                   String               catalogTargetGUID,
                                                                   String               dataFolderGUID,
                                                                   DeleteMethod         deleteMethod,
                                                                   Map<String,String>   templates,
                                                                   FileSystemProperties fileSystemProperties,
                                                                   Map<String, Object>  configurationProperties) throws ConnectorCheckedException;


    /**
     * Validate the supplied pathname and return details of a directory to monitor.  Any problems, throw exception.
     *
     * @param sourceName source of the pathname
     * @param pathName pathname to the directory
     * @param catalogTargetGUID optional catalog target relationship GUID
     * @param dataFolderGUID optional data folder GUID
     * @param deleteMethod should the connector use delete or archive?
     * @param templates names and GUIDs of templates
     * @param fileSystemProperties    properties of the file system
     * @param configurationProperties parameters to further modify the behaviour of the connector.
     * @return directory to monitor structure
     * @throws ConnectorCheckedException problem with the path name
     */
    private DirectoryToMonitor checkDirectoryToMonitor(String               sourceName,
                                                       String               pathName,
                                                       String               catalogTargetGUID,
                                                       String               dataFolderGUID,
                                                       DeleteMethod         deleteMethod,
                                                       Map<String,String>   templates,
                                                       FileSystemProperties fileSystemProperties,
                                                       Map<String, Object>  configurationProperties) throws ConnectorCheckedException
    {
        final String methodName = "checkDirectoryToMonitor";

        DirectoryToMonitor directoryToMonitor = createDirectoryToMonitor(sourceName,
                                                                         pathName,
                                                                         catalogTargetGUID,
                                                                         dataFolderGUID,
                                                                         deleteMethod,
                                                                         templates,
                                                                         fileSystemProperties,
                                                                         configurationProperties);



        try
        {
            /*
             * Check that the directory exists - IllegalArgumentException thrown if not
             */
            FileUtils.sizeOf(directoryToMonitor.directoryFile);

            /*
             * Get upset if the directory is actually a file
             */
            if (! directoryToMonitor.directoryFile.isDirectory())
            {
                this.throwConfigException(BasicFilesIntegrationConnectorsErrorCode.FILES_LOCATION_NOT_DIRECTORY,
                                          directoryToMonitor.sourceName,
                                          directoryToMonitor.directoryName,
                                          null);
            }

            /*
             * Get upset if the location is not readable.
             */
            if (! directoryToMonitor.directoryFile.canRead())
            {
                this.throwConfigException(BasicFilesIntegrationConnectorsErrorCode.FILES_LOCATION_NOT_READABLE,
                                          directoryToMonitor.sourceName,
                                          directoryToMonitor.directoryName,
                                          null);
            }
        }
        catch (IllegalArgumentException notFound)
        {
            if (! directoryToMonitor.waitForDirectory)
            {
                this.throwConfigException(BasicFilesIntegrationConnectorsErrorCode.FILES_LOCATION_NOT_DIRECTORY,
                                          directoryToMonitor.sourceName,
                                          directoryToMonitor.directoryName,
                                          null);
            }
            else
            {
                logRecord(methodName,
                          BasicFilesIntegrationConnectorsAuditCode.FILES_LOCATION_NOT_FOUND.getMessageDefinition(pathName,
                                                                                                                 connectorName,
                                                                                                                 sourceName));
            }
        }

        return directoryToMonitor;
    }


    /**
     * This method is called for each refresh to ensure the list of directories to monitor is up-to-date.
     *
     * @return list of directories to monitor - may be empty by not null
     * @throws ConnectorCheckedException problem setting up connector that can needs external help.
     */
    synchronized List<DirectoryToMonitor> getDirectoriesToMonitor() throws ConnectorCheckedException
    {
        final String methodName = "getDirectoriesToMonitor";

        try
        {
            AssetClient assetClient = integrationContext.getAssetClient();

            /*
             * Ensure all the catalog targets are included
             */
            List<String> activeCatalogTargets = new ArrayList<>();

            int startFrom   = 0;
            int maxPageSize = integrationContext.getMaxPageSize();

            List<OpenMetadataRootElement> catalogTargets = assetClient.getCatalogTargets(integrationContext.getIntegrationConnectorGUID(),
                                                                                         this.getCatalogTargetQueryOptions(assetClient, startFrom, maxPageSize));

            while (catalogTargets != null)
            {
                for (OpenMetadataRootElement catalogTarget : catalogTargets)
                {
                    if ((catalogTarget != null) && (catalogTarget.getRelatedBy() != null))
                    {
                        this.addCatalogTarget(catalogTarget);
                        activeCatalogTargets.add(catalogTarget.getRelatedBy().getRelationshipHeader().getGUID());
                    }
                }

                startFrom = startFrom + maxPageSize;
                catalogTargets = assetClient.getCatalogTargets(integrationContext.getIntegrationConnectorGUID(),
                                                               this.getCatalogTargetQueryOptions(assetClient, startFrom, maxPageSize));
            }

            /*
             * Before returning the list of directories, make sure all are still valid - and they are properly set up.
             * The list is walked with an explicit iterator because entries are removed as it goes: removing
             * through the list inside a for-each loop throws ConcurrentModificationException on the next step,
             * which fails the whole refresh - and the integration daemon then stops refreshing this connector,
             * so a catalog target added later is never picked up.
             */
            Iterator<DirectoryToMonitor> directoryIterator = directoriesToMonitor.iterator();

            while (directoryIterator.hasNext())
            {
                DirectoryToMonitor directoryToMonitor = directoryIterator.next();

                if ((directoryToMonitor.catalogTargetGUID != null) && (! activeCatalogTargets.contains(directoryToMonitor.catalogTargetGUID)))
                {
                    directoryIterator.remove();
                }

                /* Todo - bring the file listening back once we are sure of the thread management
                else
                {
                    if (! directoryToMonitor.isListening)
                    {
                        if (integrationContext.registerDirectoryTreeListener(directoryToMonitor, directoryToMonitor.directoryFile, null))
                        {
                            directoryToMonitor.isListening = true;
                        }
                    }
                }
                 */
            }

            return new ArrayList<>(directoriesToMonitor);
        }
        catch (ConnectorCheckedException error)
        {
            throw error;
        }
        catch (Exception error)
        {
            logRecord(methodName,
                      BasicFilesIntegrationConnectorsAuditCode.UNEXPECTED_EXC_RETRIEVING_CATALOG_TARGETS.getMessageDefinition(error.getClass().getName(),
                                                                                                                              connectorName,
                                                                                                                              methodName,
                                                                                                                              connectorName,
                                                                                                                              error.getMessage()));

            throw new ConnectorCheckedException(
                    BasicFilesIntegrationConnectorsErrorCode.UNEXPECTED_EXC_RETRIEVING_CATALOG_TARGETS.getMessageDefinition(error.getClass().getName(),
                                                                                                                            connectorName,
                                                                                                                            methodName,
                                                                                                                            connectorName,
                                                                                                                            error.getMessage()),
                    error.getClass().getName(),
                    methodName,
                    error);
        }
    }


    /**
     * Return the query options for a page of catalog targets.  Only each target's header, properties and the
     * catalog target relationship it was retrieved through are used.
     *
     * @param assetClient client for retrieving the catalog targets
     * @param startFrom starting element
     * @param pageSize maximum elements to return
     * @return query options
     */
    private QueryOptions getCatalogTargetQueryOptions(AssetClient assetClient,
                                                      int         startFrom,
                                                      int         pageSize)
    {
        QueryOptions queryOptions = assetClient.getQueryOptions(startFrom, pageSize);

        queryOptions.setGraphQueryDepth(0);

        return queryOptions;
    }


    /**
     * Determine if this is a new catalog target.  If it is new then it is added to the directoriesToMonitor list.
     * If the catalog target matches the network address in the endpoint then it updates the DirectoryToMonitor entry in the
     * list with details of the catalog target.  This allows the deployer to gradually migrate to using the catalog targets
     * from the endpoint without performing the work twice.
     *
     * @param catalogTarget catalog target retrieved from the open metadata ecosystem.
     * @throws ConnectorCheckedException problem with open metadata or the connector
     * @throws IOException problem resolving the file name
     */
    void addCatalogTarget(OpenMetadataRootElement catalogTarget) throws ConnectorCheckedException,
                                                                        IOException,
                                                                        InvalidParameterException,
                                                                        PropertyServerException,
                                                                        ConnectionCheckedException,
                                                                        UserNotAuthorizedException
    {
        final String methodName = "addCatalogTarget";

        /*
         * First perform a simple check - does the relationship GUID of the catalog target match one of the directories to monitor?
         */
        for (DirectoryToMonitor directoryToMonitor : directoriesToMonitor)
        {
            if (catalogTarget.getRelatedBy().getRelationshipHeader().getGUID().equals(directoryToMonitor.catalogTargetGUID))
            {
                /*
                 * Already processing this catalog target.
                 */
                return;
            }
        }

        /*
         * Seems to be new - but we need to check that this is not matching the endpoint catalog target.
         */
        if (integrationContext.isTypeOf(catalogTarget.getElementHeader(), OpenMetadataType.FILE_FOLDER.typeName))
        {
            /*
             * It is the right type of catalog target.  We now need the path name associated with this catalog target.
             */
            Connector connector = integrationContext.getConnectedAssetContext().getConnectorForAsset(catalogTarget.getElementHeader().getGUID(), auditLog);

            if ((connector != null) && (connector.getConnection() != null) && (connector.getConnection().getEndpoint() != null) && (connector.getConnection().getEndpoint().getNetworkAddress() != null))
            {
                try
                {
                    if (catalogTarget.getRelatedBy().getRelationshipProperties() instanceof CatalogTargetProperties catalogTargetProperties)
                    {
                        Map<String, String> templates = FilesTemplateType.getDefaultFileTemplates();

                        if (catalogTargetProperties.getTemplates() != null)
                        {
                            templates.putAll(catalogTargetProperties.getTemplates());
                        }

                        FileSystemProperties fileSystemProperties = null;
                        if (catalogTargetProperties.getMetadataSourceQualifiedName() != null)
                        {
                            try
                            {
                                ClassificationExplorerClient classificationExplorerClient = integrationContext.getClassificationExplorerClient();
                                GetOptions                   metadataSourceOptions        = classificationExplorerClient.getGetOptions();

                                /*
                                 * Only the metadata source's properties are used.
                                 */
                                metadataSourceOptions.setGraphQueryDepth(0);

                                OpenMetadataRootElement metadataSource = classificationExplorerClient.getRootElementByUniqueName(catalogTargetProperties.getMetadataSourceQualifiedName(),
                                                                                                                                 OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                                                                 metadataSourceOptions);

                                if ((metadataSource != null) && (metadataSource.getProperties() instanceof FileSystemProperties properties))
                                {
                                    fileSystemProperties = properties;
                                }
                                else
                                {
                                    logRecord(methodName,
                                              BasicFilesIntegrationConnectorsAuditCode.BAD_METADATA_SOURCE.getMessageDefinition(
                                                      connectorName,
                                                      catalogTargetProperties.getCatalogTargetName(),
                                                      catalogTargetProperties.getMetadataSourceQualifiedName(),
                                                      methodName));
                                }
                            }
                            catch (Exception error)
                            {
                                logRecord(methodName,
                                          BasicFilesIntegrationConnectorsAuditCode.UNEXPECTED_EXCEPTION.getMessageDefinition(
                                                  connectorName,
                                                  error.getClass().getName(),
                                                  methodName,
                                                  error.getMessage()));
                            }
                        }

                        DirectoryToMonitor directoryToMonitor = checkDirectoryToMonitor(OpenMetadataType.CATALOG_TARGET_RELATIONSHIP.typeName + "::" + catalogTarget.getRelatedBy().getRelationshipHeader().getGUID(),
                                                                                        connector.getConnection().getEndpoint().getNetworkAddress(),
                                                                                        catalogTarget.getRelatedBy().getRelationshipHeader().getGUID(),
                                                                                        catalogTarget.getElementHeader().getGUID(),
                                                                                        catalogTargetProperties.getDeleteMethod(),
                                                                                        templates,
                                                                                        fileSystemProperties,
                                                                                        catalogTargetProperties.getConfigurationProperties());

                        directoriesToMonitor.add(directoryToMonitor);
                    }
                }
                catch (ConnectorCheckedException exception)
                {
                    // Skip directory for now
                }
            }
        }
    }


    /**
     * Retrieve the Folder element from the open metadata repositories.
     * If the directory does not exist the connector waits for the directory to be created.
     *
     * @param dataFolderFile          the directory to retrieve the folder from
     * @param fileSystemProperties    properties of the file system
     * @param configurationProperties parameters to further modify the behaviour of the connector.
     * @throws ConnectorCheckedException a problem retrieving the folder element.
     */
    abstract OpenMetadataRootElement getFolderElement(File                 dataFolderFile,
                                                      FileSystemProperties fileSystemProperties,
                                                      Map<String, Object>  configurationProperties) throws ConnectorCheckedException;


    /**
     * Retrieve the Folder element from the open metadata repositories.
     *
     * @param dataFolderFile the directory to retrieve the folder from
     * @param assetTypeName name of the asset type to use if the folder is not catalogued
     * @param deployedImplementationType deployed implementation type to use if the folder is not catalogued
     * @param fileSystemProperties    properties of the file system
     * @param configurationProperties parameters to further modify the behaviour of the connector.
     * @throws ConnectorCheckedException a problem retrieving the folder element.
     */
    synchronized OpenMetadataRootElement getFolderElement(File                 dataFolderFile,
                                                          String               assetTypeName,
                                                          String               deployedImplementationType,
                                                          FileSystemProperties fileSystemProperties,
                                                          Map<String, Object>  configurationProperties) throws ConnectorCheckedException
    {
        return this.getFolderElement(dataFolderFile, assetTypeName, deployedImplementationType, fileSystemProperties, configurationProperties, new HashMap<>());
    }


    /**
     * Make sure a catalogued file, folder or compound asset records its OpenLineage identity: the canonical path
     * name in resourceName and the namespace in namespacePath.  Only these two properties are changed.
     *
     * @param assetClient client for the element
     * @param element catalogued element
     * @param update empty properties object of the right class for the element
     * @param canonicalPathName canonical path name of the file or directory
     * @param openLineageNamespace namespace to record
     * @param methodName calling method
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException unable to communicate with the repository
     * @throws UserNotAuthorizedException access problem for userId
     */
    void ensureOpenLineageIdentity(AssetClient             assetClient,
                                   OpenMetadataRootElement element,
                                   AssetProperties         update,
                                   String                  canonicalPathName,
                                   String                  openLineageNamespace,
                                   String                  methodName) throws InvalidParameterException,
                                                                              PropertyServerException,
                                                                              UserNotAuthorizedException
    {
        if ((element != null) &&
            (element.getElementHeader() != null) &&
            (element.getProperties() instanceof AssetProperties assetProperties) &&
            (OpenLineageIdentity.needsOpenLineageIdentity(assetProperties, canonicalPathName, openLineageNamespace)))
        {
            update.setResourceName(canonicalPathName);
            update.setNamespacePath(openLineageNamespace);

            if (assetClient.updateAsset(element.getElementHeader().getGUID(), assetClient.getUpdateOptions(true), update))
            {
                logRecord(methodName,
                          BasicFilesIntegrationConnectorsAuditCode.OPEN_LINEAGE_IDENTITY_SET.getMessageDefinition(connectorName,
                                                                                                                  canonicalPathName,
                                                                                                                  element.getElementHeader().getGUID(),
                                                                                                                  openLineageNamespace,
                                                                                                                  canonicalPathName));
            }
        }
    }


    /**
     * Retrieve the Folder element from the open metadata repositories, creating it if it is not catalogued.
     *
     * @param dataFolderFile the directory to retrieve the folder from
     * @param assetTypeName name of the asset type to use if the folder is not catalogued
     * @param deployedImplementationType deployed implementation type to use if the folder is not catalogued
     * @param fileSystemProperties    properties of the file system
     * @param configurationProperties parameters to further modify the behaviour of the connector.
     * @param parentFolders parent folders already found, keyed by the canonical path name of a directory
     * @return folder element, or null if the directory does not exist
     * @throws ConnectorCheckedException a problem retrieving the folder element.
     */
    synchronized OpenMetadataRootElement getFolderElement(File                      dataFolderFile,
                                                          String                    assetTypeName,
                                                          String                    deployedImplementationType,
                                                          FileSystemProperties      fileSystemProperties,
                                                          Map<String, Object>       configurationProperties,
                                                          Map<String, ParentFolder> parentFolders) throws ConnectorCheckedException
    {
        final String methodName = "getFolderElement";

        if ((dataFolderFile != null) && (dataFolderFile.exists()))
        {
            try
            {
                FileSystemProperties fileSystemPropertiesToUse;

                if (fileSystemProperties != null)
                {
                    fileSystemPropertiesToUse = new FileSystemProperties(fileSystemProperties);
                }
                else
                {
                    /*
                     * The file system info is not supplied in the catalog target, so use the default values.
                     */
                    fileSystemPropertiesToUse = new FileSystemProperties();

                    fileSystemPropertiesToUse.setResourceName(FileSystemConfigurationProperty.FILE_SYSTEM_NAME.getExample());
                    fileSystemPropertiesToUse.setCanonicalMountPoint(FileSystemConfigurationProperty.CANONICAL_MOUNT_POINT.getExample());
                    fileSystemPropertiesToUse.setLocalMountPoint(FileSystemConfigurationProperty.LOCAL_MOUNT_POINT.getExample());
                }

                fileSystemPropertiesToUse.setResourceName(super.getStringConfigurationProperty(FileSystemConfigurationProperty.FILE_SYSTEM_NAME.getName(), configurationProperties, fileSystemPropertiesToUse.getResourceName()));
                fileSystemPropertiesToUse.setCanonicalMountPoint(super.getStringConfigurationProperty(FileSystemConfigurationProperty.CANONICAL_MOUNT_POINT.getName(), configurationProperties, fileSystemPropertiesToUse.getCanonicalMountPoint()));
                fileSystemPropertiesToUse.setLocalMountPoint(super.getStringConfigurationProperty(FileSystemConfigurationProperty.LOCAL_MOUNT_POINT.getName(), configurationProperties, fileSystemPropertiesToUse.getLocalMountPoint()));

                FileClassifier fileClassifier = integrationContext.getFileClassifier(fileSystemPropertiesToUse.getResourceName(), fileSystemPropertiesToUse.getCanonicalMountPoint(), fileSystemPropertiesToUse.getLocalMountPoint());

                FileClassification fileClassification = fileClassifier.classifyFile(dataFolderFile);

                AssetClient fileFolderClient = integrationContext.getAssetClient(assetTypeName);

                Map<String, String> placeholderProperties = new HashMap<>();

                placeholderProperties.put(PlaceholderProperty.FILE_SYSTEM_NAME.getName(), fileClassification.getFileSystemName());
                placeholderProperties.put(PlaceholderProperty.DIRECTORY_PATH_NAME.getName(), fileClassification.getCanonicalPathName());
                placeholderProperties.put(PlaceholderProperty.DIRECTORY_ADDRESS.getName(), fileClassification.getFileAddress());
                placeholderProperties.put(PlaceholderProperty.DIRECTORY_NAME.getName(), fileClassification.getFileName());
                placeholderProperties.put(PlaceholderProperty.VERSION_IDENTIFIER.getName(), null);
                placeholderProperties.put(PlaceholderProperty.DESCRIPTION.getName(), null);
                placeholderProperties.put(PlaceholderProperty.DEPLOYED_IMPLEMENTATION_TYPE.getName(), deployedImplementationType);

                /*
                 * If the folder is already catalogued, it is used as it is.
                 */
                GetOptions getOptions = fileFolderClient.getGetOptions();

                getOptions.setGraphQueryDepth(0);

                OpenMetadataRootElement cataloguedFolder = fileFolderClient.getAssetByUniqueName(assetTypeName + "::" + fileClassification.getFileSystemName() + ":" + fileClassification.getCanonicalPathName(),
                                                                                                 OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                                 getOptions);

                String openLineageNamespace = OpenLineageIdentity.getOpenLineageNamespace(configurationProperties);

                if (cataloguedFolder != null)
                {
                    this.ensureOpenLineageIdentity(fileFolderClient,
                                                   cataloguedFolder,
                                                   new FileFolderProperties(),
                                                   fileClassification.getCanonicalPathName(),
                                                   openLineageNamespace,
                                                   methodName);

                    return cataloguedFolder;
                }

                /*
                 * The new folder is given the governance zones of the nearest catalogued folder above it, so
                 * that a directory that appears inside a restricted directory is restricted from the moment it
                 * is catalogued.
                 */
                ParentFolder parentFolder = this.getParentFolder(dataFolderFile, fileClassifier, parentFolders);
                List<String> zones        = this.getNewElementZones(methodName,
                                                                    fileClassification.getCanonicalPathName(),
                                                                    parentFolder,
                                                                    this.getFallbackZones(configurationProperties));

                Map<String, ClassificationProperties> replacementClassifications = ParentFolder.addZoneMembership(null, zones);

                TemplateOptions templateOptions = new TemplateOptions(fileFolderClient.getMetadataSourceOptions());

                /*
                 * This option is to return the element if already created.
                 */
                templateOptions.setAllowRetrieve(true);

                String folderGUID = fileFolderClient.createAssetFromTemplate(templateOptions,
                                                                             FilesTemplateType.getDefaultTemplateGUID(assetTypeName),
                                                                             null,
                                                                             replacementClassifications,
                                                                             placeholderProperties,
                                                                             null);

                if (folderGUID != null)
                {
                    logRecord(methodName,
                              BasicFilesIntegrationConnectorsAuditCode.FOLDER_CREATED.getMessageDefinition(connectorName,
                                                                                                           fileClassification.getCanonicalPathName(),
                                                                                                           folderGUID));
                }

                if ((folderGUID != null) && (parentFolder != null) && (parentFolder.isDirectParent()))
                {
                    fileFolderClient.linkFolderHierarchy(parentFolder.getGUID(), folderGUID, fileFolderClient.getMakeAnchorOptions(false), null);

                    logRecord(methodName,
                              BasicFilesIntegrationConnectorsAuditCode.LINKED_TO_PARENT_FOLDER.getMessageDefinition(connectorName,
                                                                                                                    fileClassification.getCanonicalPathName(),
                                                                                                                    folderGUID,
                                                                                                                    parentFolder.getPathName(),
                                                                                                                    parentFolder.getGUID(),
                                                                                                                    OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName));
                }

                OpenMetadataRootElement newFolder = this.getFolderElement(folderGUID);

                /*
                 * The template records the default namespace.
                 */
                this.ensureOpenLineageIdentity(fileFolderClient,
                                               newFolder,
                                               new FileFolderProperties(),
                                               fileClassification.getCanonicalPathName(),
                                               openLineageNamespace,
                                               methodName);

                return newFolder;
            }
            catch (Exception error)
            {
                logRecord(methodName,
                          BasicFilesIntegrationConnectorsAuditCode.UNEXPECTED_EXC_RETRIEVING_FOLDER_BY_PATH_NAME.getMessageDefinition(
                                  error.getClass().getName(),
                                  connectorName,
                                  methodName,
                                  dataFolderFile.getName(),
                                  dataFolderFile.getAbsolutePath(),
                                  error.getMessage()));

                throw new FileException(
                        BasicFilesIntegrationConnectorsErrorCode.UNEXPECTED_EXC_RETRIEVING_FOLDER_BY_PATH_NAME.getMessageDefinition(
                                error.getClass().getName(),
                                connectorName,
                                methodName,
                                dataFolderFile.getName(),
                                dataFolderFile.getAbsolutePath(),
                                error.getMessage()),
                        error.getClass().getName(),
                        methodName,
                        error,
                        dataFolderFile.getAbsolutePath());
            }
        }

        return null;
    }


    /**
     * Find the nearest catalogued folder above a file or directory.  The search starts with the directory
     * that holds the file and works up the directory tree until it finds a folder that is catalogued with a
     * matching path name.
     * <br>
     * The folder is retrieved with the connector's userId.  A folder that this user is not able to see is
     * treated as if it is not catalogued.  If more than one folder is catalogued for a path name the
     * retrieval fails, and so does the cataloguing of the new element.  This is deliberate: the connector does
     * not guess which zones to use.
     *
     * @param file file or directory that is about to be catalogued
     * @param fileClassifier used to convert a local path name into the canonical path name used in the catalog
     * @param cache parent folders already found, keyed by the canonical path name of a directory.  It is updated by this method.
     * @return description of the parent folder or null if there is no catalogued folder above the file
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException unable to communicate with the repository
     * @throws UserNotAuthorizedException access problem for userId
     * @throws IOException unable to work with the directory
     */
    ParentFolder getParentFolder(File                      file,
                                 FileClassifier            fileClassifier,
                                 Map<String, ParentFolder> cache) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException,
                                                                         IOException
    {
        return this.getFolderAtOrAbove(file.getAbsoluteFile().getParentFile(), fileClassifier, cache);
    }


    /**
     * Find the catalogued folder for a directory or, if it is not catalogued, the nearest catalogued folder
     * above it.
     *
     * @param startingDirectory directory to start at (may be null)
     * @param fileClassifier used to convert a local path name into the canonical path name used in the catalog
     * @param cache parent folders already found, keyed by the canonical path name of a directory.  It is updated by this method.
     * @return description of the folder as seen by an element in the starting directory, or null if there is no catalogued folder
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException unable to communicate with the repository
     * @throws UserNotAuthorizedException access problem for userId
     * @throws IOException unable to work with the directory
     */
    ParentFolder getFolderAtOrAbove(File                      startingDirectory,
                                    FileClassifier            fileClassifier,
                                    Map<String, ParentFolder> cache) throws InvalidParameterException,
                                                                            PropertyServerException,
                                                                            UserNotAuthorizedException,
                                                                            IOException
    {
        AssetClient folderClient = integrationContext.getAssetClient(OpenMetadataType.FILE_FOLDER.typeName);
        GetOptions  getOptions   = folderClient.getGetOptions();

        /*
         * Only the folder's header is used.
         */
        getOptions.setGraphQueryDepth(0);

        List<String> uncataloguedPathNames = new ArrayList<>();
        ParentFolder parentFolder          = ParentFolder.NONE;
        File         directory             = startingDirectory;
        boolean      directParent          = true;

        while (directory != null)
        {
            String       pathName     = fileClassifier.classifyFile(directory).getCanonicalPathName();
            ParentFolder cachedFolder = cache.get(pathName);

            if (cachedFolder != null)
            {
                parentFolder = directParent ? cachedFolder : cachedFolder.asAncestor();
                break;
            }

            OpenMetadataRootElement folder = folderClient.getAssetByUniqueName(pathName,
                                                                               OpenMetadataProperty.PATH_NAME.name,
                                                                               getOptions);

            if (folder != null)
            {
                ParentFolder cataloguedFolder = new ParentFolder(folder.getElementHeader().getGUID(),
                                                                 pathName,
                                                                 ParentFolder.getZones(folder),
                                                                 true);

                cache.put(pathName, cataloguedFolder);

                parentFolder = directParent ? cataloguedFolder : cataloguedFolder.asAncestor();
                break;
            }

            uncataloguedPathNames.add(pathName);

            directory    = directory.getParentFile();
            directParent = false;
        }

        /*
         * Anything in one of the uncatalogued directories has the same parent folder, further up the tree.
         */
        for (String uncataloguedPathName : uncataloguedPathNames)
        {
            cache.put(uncataloguedPathName, parentFolder.asAncestor());
        }

        if (parentFolder == ParentFolder.NONE)
        {
            return null;
        }

        return parentFolder;
    }


    /**
     * Return the governance zones from the fallbackZones configuration property.
     *
     * @param configurationProperties configuration properties for the connector or catalog target
     * @return list of zone names or null
     */
    List<String> getFallbackZones(Map<String, Object> configurationProperties)
    {
        if (configurationProperties != null)
        {
            return ParentFolder.getZoneNames(configurationProperties.get(BasicFilesMonitoringConfigurationProperty.FALLBACK_ZONES.getName()));
        }

        return null;
    }


    /**
     * Return the governance zones to request for a new element, and record where they came from.
     *
     * @param methodName calling method
     * @param pathName path name of the new element
     * @param parentFolder nearest catalogued folder above the new element (may be null)
     * @param fallbackZones zones from the fallbackZones configuration property (may be null)
     * @return list of zone names, or null if no zones are to be requested
     */
    List<String> getNewElementZones(String       methodName,
                                    String       pathName,
                                    ParentFolder parentFolder,
                                    List<String> fallbackZones)
    {
        List<String> zones = ParentFolder.getNewElementZones(parentFolder, fallbackZones);

        if (zones != null)
        {
            if ((parentFolder != null) && (parentFolder.getZones() != null) && (! parentFolder.getZones().isEmpty()))
            {
                logRecord(methodName,
                          BasicFilesIntegrationConnectorsAuditCode.ZONES_FROM_PARENT_FOLDER.getMessageDefinition(connectorName,
                                                                                                                 pathName,
                                                                                                                 zones.toString(),
                                                                                                                 parentFolder.getPathName(),
                                                                                                                 parentFolder.getGUID()));
            }
            else
            {
                logRecord(methodName,
                          BasicFilesIntegrationConnectorsAuditCode.ZONES_FROM_FALLBACK.getMessageDefinition(connectorName,
                                                                                                           pathName,
                                                                                                           zones.toString()));
            }
        }

        return zones;
    }


    /**
     * Retrieve the Folder element from the open metadata repositories.  If it does not exist it means
     * there are no files defined in the folder.  The connector waits for the folder to be created.
     *
     * @param folderElementGUID the unique identifier of the folder
     * @throws ConnectorCheckedException a problem retrieving the folder element.
     */
    synchronized OpenMetadataRootElement getFolderElement(String folderElementGUID) throws ConnectorCheckedException
    {
        final String methodName = "getFolderElementByGUID";

        try
        {
            AssetClient folderClient = integrationContext.getAssetClient(OpenMetadataType.FILE_FOLDER.typeName);
            GetOptions  getOptions   = folderClient.getGetOptions();

            /*
             * Callers use only the folder's header and properties.
             */
            getOptions.setGraphQueryDepth(0);

            return folderClient.getAssetByGUID(folderElementGUID, getOptions);
        }
        catch (Exception error)
        {
            logRecord(methodName,
                      BasicFilesIntegrationConnectorsAuditCode.UNEXPECTED_EXC_RETRIEVING_FOLDER_BY_GUID.getMessageDefinition(error.getClass().getName(),
                                                                                                                                  connectorName,
                                                                                                                                  methodName,
                                                                                                                                  folderElementGUID,
                                                                                                                                  error.getMessage()));

            throw new FileException(
                    BasicFilesIntegrationConnectorsErrorCode.UNEXPECTED_EXC_RETRIEVING_FOLDER_BY_GUID.getMessageDefinition(error.getClass().getName(),
                                                                                                                           connectorName,
                                                                                                                           methodName,
                                                                                                                           folderElementGUID,
                                                                                                                           error.getMessage()),
                    error.getClass().getName(),
                    methodName,
                    error,
                    null);
        }
    }


    /**
     * The file no longer exists so this method updates the metadata catalog. This may be a call to delete() or an archive action
     * depending on the setting of the allowCatalogDelete configuration property.
     *
     * This method is called when the file system reports that a file has been deleted.  When absences are confirmed,
     * that report is not acted on: it is a single observation, and one absence is not reliable evidence that a file
     * has gone, particularly on network storage.  The catalog entry is left to the connector's refresh, which records
     * a Missing Resource request for action the first time it finds the file missing and removes the catalog entry
     * the next time.
     *
     * @param file Java file access object
     * @param confirmMissingResources is the catalog entry kept until a second refresh finds the file missing?
     * @param methodName calling method
     */
    public void deleteFileInCatalog(File    file,
                                    boolean confirmMissingResources,
                                    String  methodName)
    {
        if (confirmMissingResources)
        {
            /*
             * Left to the refresh, which needs to find the file missing twice.
             */
            return;
        }

        if (this.isActive())
        {
            try
            {
                AssetClient fileClient = integrationContext.getAssetClient(OpenMetadataType.DATA_FILE.typeName);
                String pathName = file.getCanonicalPath();
                GetOptions getOptions = fileClient.getGetOptions();

                /*
                 * Only the file's header is used.
                 */
                getOptions.setGraphQueryDepth(0);

                /*
                 * This will through an exception if more than one file is catalogued for the same path name.
                 * Nothing is done, and the duplicate management process takes over.
                 */
                OpenMetadataRootElement cataloguedElement = fileClient.getAssetByUniqueName(pathName,
                                                                                            OpenMetadataProperty.PATH_NAME.name,
                                                                                            getOptions);

                if (cataloguedElement == null)
                {
                    /*
                     * No catalog entry for the file
                     */
                    return;
                }

                DeleteOptions deleteOptions = new DeleteOptions();

                /*
                 * A file that has gone is removed even if it is part of a data set.
                 */
                deleteOptions.setCascadedDelete(true);
                deleteOptions.setArchiveDate(new Date());
                deleteOptions.setArchiveProcess(connectorName);

                fileClient.deleteAsset(cataloguedElement.getElementHeader().getGUID(), deleteOptions);

                if (deleteOptions.getDeleteMethod() == DeleteMethod.ARCHIVE)
                {
                    logRecord(methodName,
                              BasicFilesIntegrationConnectorsAuditCode.DATA_FILE_ARCHIVED.getMessageDefinition(connectorName,
                                                                                                               pathName,
                                                                                                               cataloguedElement.getElementHeader().getGUID()));
                }
                else
                {
                    logRecord(methodName,
                              BasicFilesIntegrationConnectorsAuditCode.DATA_FILE_DELETED.getMessageDefinition(connectorName,
                                                                                                              pathName,
                                                                                                              cataloguedElement.getElementHeader().getGUID()));
                }
            }
            catch (Exception error)
            {
                logExceptionRecord(methodName,
                                   BasicFilesIntegrationConnectorsAuditCode.UNEXPECTED_EXC_DATA_FILE_UPDATE.getMessageDefinition(
                                           error.getClass().getName(),
                                           connectorName,
                                           file.getAbsolutePath(),
                                           error.getMessage()),
                                   error);
            }
        }
    }


    /**
     * The resource for a catalogued element can not be found.  Decide whether the element can be removed from
     * the catalog.
     *
     * @param missingResourceFindings the missing resources reported so far - null if absences are not confirmed
     * @param element catalogued file, folder or compound asset
     * @param pathName path name of the resource
     * @param methodName calling method
     * @return true if the element can be removed
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException unable to communicate with the repository
     * @throws UserNotAuthorizedException access problem for userId
     */
    protected boolean isAbsenceConfirmed(MissingResourceFindings missingResourceFindings,
                                         OpenMetadataRootElement element,
                                         String                  pathName,
                                         String                  methodName) throws InvalidParameterException,
                                                                                    PropertyServerException,
                                                                                    UserNotAuthorizedException
    {
        if (missingResourceFindings == null)
        {
            return true;
        }

        String elementGUID     = element.getElementHeader().getGUID();
        String elementTypeName = element.getElementHeader().getType().getTypeName();

        MissingResourceFindings.Outcome outcome = missingResourceFindings.recordAbsence(elementGUID, elementTypeName, pathName);

        if (outcome == MissingResourceFindings.Outcome.FIRST_ABSENCE)
        {
            logRecord(methodName,
                      BasicFilesIntegrationConnectorsAuditCode.MISSING_RESOURCE_RECORDED.getMessageDefinition(connectorName,
                                                                                                              pathName,
                                                                                                              elementTypeName,
                                                                                                              elementGUID));
        }

        return (outcome == MissingResourceFindings.Outcome.CONFIRMED);
    }


    /**
     * The resource for a catalogued element is there.  If it was reported as missing, the report is withdrawn.
     *
     * @param missingResourceFindings the missing resources reported so far - null if absences are not confirmed
     * @param element catalogued file, folder or compound asset
     * @param pathName path name of the resource
     * @param methodName calling method
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException unable to communicate with the repository
     * @throws UserNotAuthorizedException access problem for userId
     */
    protected void resourceFound(MissingResourceFindings missingResourceFindings,
                                 OpenMetadataRootElement element,
                                 String                  pathName,
                                 String                  methodName) throws InvalidParameterException,
                                                                            PropertyServerException,
                                                                            UserNotAuthorizedException
    {
        if ((missingResourceFindings != null) && (missingResourceFindings.recordPresence(element.getElementHeader().getGUID())))
        {
            logRecord(methodName,
                      BasicFilesIntegrationConnectorsAuditCode.MISSING_RESOURCE_FOUND.getMessageDefinition(connectorName,
                                                                                                           pathName,
                                                                                                           element.getElementHeader().getType().getTypeName(),
                                                                                                           element.getElementHeader().getGUID()));
        }
    }


    /**
     * Throw a config exception based on the supplied error code.
     *
     * @param errorCode error code describing the problem
     * @param fileLocationName name of file
     * @throws ConfigException exception that is generated
     */
    private void throwConfigException(BasicFilesIntegrationConnectorsErrorCode errorCode,
                                      String                                   fileLocationSource,
                                      String                                   fileLocationName,
                                      Exception                                caughtException) throws ConfigException
    {
        final String methodName = "throwConfigException";

        ExceptionMessageDefinition messageDefinition;

        if (fileLocationName == null)
        {
            messageDefinition = errorCode.getMessageDefinition(super.connectionBean.toString());
        }
        else
        {
            messageDefinition = errorCode.getMessageDefinition(fileLocationName);
        }

        ConfigException error;


        if (caughtException == null)
        {
            error = new ConfigException(messageDefinition,
                                        this.getClass().getName(),
                                        methodName,
                                        fileLocationSource,
                                        fileLocationName);
        }
        else
        {
            error = new ConfigException(messageDefinition,
                                        this.getClass().getName(),
                                        methodName,
                                        caughtException,
                                        fileLocationSource,
                                        fileLocationName);
        }

        logExceptionRecord(methodName,
                           BasicFilesIntegrationConnectorsAuditCode.BAD_CONFIGURATION.getMessageDefinition(connectorName,
                                                                                                           ConfigException.class.getName(),
                                                                                                           fileLocationName,
                                                                                                           fileLocationSource,
                                                                                                           methodName,
                                                                                                           error.getMessage()),
                           error);

        throw error;
    }


    /**
     * Shutdown file monitoring
     *
     * @throws ConnectorCheckedException something failed in the super class
     */
    @Override
    public void disconnect() throws ConnectorCheckedException
    {
        final String methodName = "disconnect";

        logRecord(methodName,
                  BasicFilesIntegrationConnectorsAuditCode.CONNECTOR_STOPPING.getMessageDefinition(connectorName));

        super.disconnect();
    }
}
