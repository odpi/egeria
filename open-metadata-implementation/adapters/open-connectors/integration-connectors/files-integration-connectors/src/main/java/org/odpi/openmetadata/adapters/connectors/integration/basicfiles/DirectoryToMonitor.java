/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.integration.basicfiles;

import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.controls.FilesTemplateType;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.ffdc.BasicFilesIntegrationConnectorsAuditCode;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.AuditLoggingBase;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.openmetadata.controls.FileSystemConfigurationProperty;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassifier;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwarecapabilities.FileSystemProperties;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.filelistener.FileDirectoryListenerInterface;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Directory to monitor caches information about a specific directory that is at the root of the monitoring.
 */
public abstract class DirectoryToMonitor extends AuditLoggingBase implements FileDirectoryListenerInterface
{
    protected final PropertyHelper                            propertyHelper = new PropertyHelper();
    protected final BasicFilesMonitorIntegrationConnectorBase integrationConnector;
    protected final String                                    connectorName;

    /**
     * Where did information about this directory come from?
     */
    protected       String                   sourceName        = null;

    /**
     * What is the short name for this directory?
     */
    protected String            directoryName     = null;

    /**
     * Default values for the file system name and mount point.
     */
    protected String            fileSystemName = FileSystemConfigurationProperty.FILE_SYSTEM_NAME.getExample();
    protected String            localMountPoint = FileSystemConfigurationProperty.LOCAL_MOUNT_POINT.getExample();
    protected String            canonicalMountPoint = FileSystemConfigurationProperty.CANONICAL_MOUNT_POINT.getExample();


    /**
     * This is the Java File object that is accessing the directory.
     */
    protected File directoryFile = null;

    /**
     * This boolean indicates that the connector is registered to listen for changes in the directory.
     */
    protected boolean           isListening       = false;

    /**
     * This is the unique identifier of the CatalogTarget relationship that this directory matches.
     * Null means the value was supplied in the endpoint.
     */
    protected final String               catalogTargetGUID;
    protected       String               dataFolderGUID;
    protected final FileSystemProperties fileSystemProperties;
    protected final Map<String, Object>  configurationProperties;
    /**
     * Templates for cataloguing files and folders
     */
    protected final Map<String, String> templates = FilesTemplateType.getDefaultFileTemplates();

    /**
     * Template for creating todos
     */
    protected String  toDoTemplateQualifiedName           = null;
    protected String  toDoTemplateGUID           = null;

    /**
     * Template for creating incident reports
     */
    protected String  incidentReportTemplateQualifiedName = null;
    protected String  incidentReportTemplateGUID = null;

    protected String  newFileProcessName = null;

    /**
     * Policy for deleting
     */
    protected boolean allowCatalogDelete                  = false;

    /**
     * Does the physical directory have to exist or will it wait?
     */
    protected boolean waitForDirectory                    = false;

    /**
     * Should only file types that are recognized by the classifier be catalogued.
     */
    protected boolean catalogClassifiedFiles              = true;

    /**
     * Governance zones for a new file that has no catalogued parent folder with zones.
     */
    protected List<String> fallbackZones = null;

    /**
     * Is a catalog entry kept, with a request for action, the first time that its resource can not be found?
     */
    protected boolean confirmMissingResources = true;

    /**
     * The OpenLineage namespace recorded in the namespacePath of the files, folders and compound assets that
     * are catalogued for this directory.
     */
    protected String openLineageNamespace = BasicFilesMonitoringConfigurationProperty.OPEN_LINEAGE_NAMESPACE.getExample();

    /**
     * Is a compound asset - a single data set that is stored as many files - catalogued as one
     * DataFileCollection?  If not, each of its files is catalogued.
     */
    protected boolean foldCompoundAssets = true;

    /**
     * Additional rules for recognizing compound assets, from the compoundAssetRules configuration property.
     */
    protected String  compoundAssetRules = null;

    /**
     * Does the connector work out the content relevance (scratch, intermediate, backup and so on) of each file
     * that it catalogues?  From the contentRelevanceAssignment configuration property.
     */
    protected boolean assignContentRelevance = true;

    /**
     * Are the files and directories matched against the layout specifications that govern the directory?  From
     * the folderLayoutMatching configuration property.
     */
    protected boolean matchFolderLayouts = true;

    /**
     * Additional rules for working out content relevance, from the contentRelevanceRules configuration property.
     */
    protected String  contentRelevanceRules = null;

    /**
     * The nearest catalogued folder for each directory, keyed by the directory's canonical path name.  It is
     * emptied at the start of each refresh, and each file event, so that a change to a folder's zones is
     * picked up.
     */
    protected final Map<String, ParentFolder> parentFolders = new HashMap<>();

    protected String  metadataSourceGUID = null;
    protected String  metadataSourceName = null;


    /**
     * Construct the monitor for a specific catalog target.
     *
     * @param connectorName name of associated connector
     * @param sourceName source of the pathname
     * @param pathName pathname to the directory
     * @param catalogTargetGUID optional catalog target GUID
     * @param dataFolderGUID optional GUID of the data folder element
     * @param deleteMethod should the connector use delete or archive?
     * @param templates names and GUIDs of templates
     * @param fileSystemProperties properties of the file system
     * @param configurationProperties parameters to further modify the behaviour of the connector
     * @param integrationConnector associated connector
     * @param auditLog logging destination
     */
    public DirectoryToMonitor (String                                    connectorName,
                               String                                    sourceName,
                               String                                    pathName,
                               String                                    catalogTargetGUID,
                               String                                    dataFolderGUID,
                               DeleteMethod                              deleteMethod,
                               Map<String,String>                        templates,
                               FileSystemProperties                      fileSystemProperties,
                               Map<String, Object>                       configurationProperties,
                               BasicFilesMonitorIntegrationConnectorBase integrationConnector,
                               AuditLog                                  auditLog)
    {
        super(auditLog);

        final String methodName = "DirectoryToMonitor";

        this.connectorName = connectorName;
        this.sourceName = sourceName;
        if (pathName.startsWith("file:///"))
        {
            this.directoryName = pathName.substring(7);
        }
        else
        {
            this.directoryName = pathName;
        }

        this.directoryFile = new File(this.directoryName);
        this.dataFolderGUID = dataFolderGUID;
        this.fileSystemProperties = fileSystemProperties;
        this.configurationProperties = configurationProperties;

        this.catalogTargetGUID = catalogTargetGUID;
        this.integrationConnector = integrationConnector;

        if (configurationProperties != null)
        {
            if (configurationProperties.get(FileSystemConfigurationProperty.FILE_SYSTEM_NAME.getName()) != null)
            {
                fileSystemName = configurationProperties.get(FileSystemConfigurationProperty.FILE_SYSTEM_NAME.getName()).toString();
            }

            if (configurationProperties.get(FileSystemConfigurationProperty.LOCAL_MOUNT_POINT.getName()) != null)
            {
                localMountPoint = configurationProperties.get(FileSystemConfigurationProperty.LOCAL_MOUNT_POINT.getName()).toString();
            }

            if (configurationProperties.get(FileSystemConfigurationProperty.CANONICAL_MOUNT_POINT.getName()) != null)
            {
                canonicalMountPoint = configurationProperties.get(FileSystemConfigurationProperty.CANONICAL_MOUNT_POINT.getName()).toString();
            }

            if (configurationProperties.get(BasicFilesMonitoringConfigurationProperty.NEW_FILE_PROCESS_NAME.getName()) != null)
            {
                newFileProcessName = configurationProperties.get(BasicFilesMonitoringConfigurationProperty.NEW_FILE_PROCESS_NAME.getName()).toString();
            }

            fallbackZones = ParentFolder.getZoneNames(configurationProperties.get(BasicFilesMonitoringConfigurationProperty.FALLBACK_ZONES.getName()));

            openLineageNamespace = OpenLineageIdentity.getOpenLineageNamespace(configurationProperties);

            if (configurationProperties.get(BasicFilesMonitoringConfigurationProperty.MISSING_RESOURCE_CONFIRMATION.getName()) != null)
            {
                confirmMissingResources = ! "IMMEDIATE".equalsIgnoreCase(configurationProperties.get(BasicFilesMonitoringConfigurationProperty.MISSING_RESOURCE_CONFIRMATION.getName()).toString().trim());
            }

            if (configurationProperties.get(BasicFilesMonitoringConfigurationProperty.COMPOUND_ASSET_FOLDING.getName()) != null)
            {
                foldCompoundAssets = ! "NONE".equalsIgnoreCase(configurationProperties.get(BasicFilesMonitoringConfigurationProperty.COMPOUND_ASSET_FOLDING.getName()).toString().trim());
            }

            if (configurationProperties.get(BasicFilesMonitoringConfigurationProperty.CONTENT_RELEVANCE_ASSIGNMENT.getName()) != null)
            {
                assignContentRelevance = ! "NONE".equalsIgnoreCase(configurationProperties.get(BasicFilesMonitoringConfigurationProperty.CONTENT_RELEVANCE_ASSIGNMENT.getName()).toString().trim());
            }

            if (configurationProperties.get(BasicFilesMonitoringConfigurationProperty.FOLDER_LAYOUT_MATCHING.getName()) != null)
            {
                matchFolderLayouts = ! "NONE".equalsIgnoreCase(configurationProperties.get(BasicFilesMonitoringConfigurationProperty.FOLDER_LAYOUT_MATCHING.getName()).toString().trim());
            }

            if (configurationProperties.get(BasicFilesMonitoringConfigurationProperty.CONTENT_RELEVANCE_RULES.getName()) != null)
            {
                contentRelevanceRules = configurationProperties.get(BasicFilesMonitoringConfigurationProperty.CONTENT_RELEVANCE_RULES.getName()).toString();
            }

            if (configurationProperties.get(BasicFilesMonitoringConfigurationProperty.COMPOUND_ASSET_RULES.getName()) != null)
            {
                compoundAssetRules = configurationProperties.get(BasicFilesMonitoringConfigurationProperty.COMPOUND_ASSET_RULES.getName()).toString();
            }

            if (configurationProperties.containsKey(BasicFilesMonitorIntegrationProviderBase.CATALOG_ALL_FILES_CONFIGURATION_PROPERTY))
            {
                catalogClassifiedFiles = false;
            }

            if (configurationProperties.containsKey(BasicFilesMonitorIntegrationProviderBase.WAIT_FOR_DIRECTORY_CONFIGURATION_PROPERTY))
            {
                waitForDirectory = true;
            }
        }

        if (templates != null)
        {
            /*
             * Templates are keyed by deployed implementation type, like the file templates.
             */
            if (templates.get(DeployedImplementationType.TO_DO.getDeployedImplementationType()) != null)
            {
                toDoTemplateQualifiedName = templates.get(DeployedImplementationType.TO_DO.getDeployedImplementationType());
            }
            if (templates.get(DeployedImplementationType.INCIDENT_REPORT.getDeployedImplementationType()) != null)
            {
                incidentReportTemplateQualifiedName = templates.get(DeployedImplementationType.INCIDENT_REPORT.getDeployedImplementationType());
            }

            this.templates.putAll(templates);
        }

        if (fileSystemProperties != null)
        {
            fileSystemName = fileSystemProperties.getResourceName();
            localMountPoint = fileSystemProperties.getLocalMountPoint();
            canonicalMountPoint = fileSystemProperties.getCanonicalMountPoint();
        }

        if (deleteMethod != null)
        {
            allowCatalogDelete = deleteMethod.equals(DeleteMethod.SOFT_DELETE);
        }

        logRecord(methodName,
                  BasicFilesIntegrationConnectorsAuditCode.CONNECTOR_CONFIGURATION.getMessageDefinition(connectorName,
                                                                                                        this.directoryName,
                                                                                                        Boolean.toString(waitForDirectory),
                                                                                                        toDoTemplateQualifiedName,
                                                                                                        incidentReportTemplateQualifiedName,
                                                                                                        fileSystemName,
                                                                                                        localMountPoint,
                                                                                                        canonicalMountPoint));
    }


    /**
     * Return the data folder element for this directory.
     *
     * @return root element for the data folder
     * @throws ConnectorCheckedException problem accessing information
     */
    protected OpenMetadataRootElement getDataFolderElement() throws ConnectorCheckedException
    {
        OpenMetadataRootElement dataFolderElement;
        if (dataFolderGUID == null)
        {
            dataFolderElement = integrationConnector.getFolderElement(directoryFile, fileSystemProperties, configurationProperties);

            if (dataFolderElement != null)
            {
                this.dataFolderGUID     = dataFolderElement.getElementHeader().getGUID();
                this.metadataSourceGUID = dataFolderElement.getElementHeader().getOrigin().getHomeMetadataCollectionId();
                this.metadataSourceName = dataFolderElement.getElementHeader().getOrigin().getHomeMetadataCollectionName();
            }
        }
        else
        {
            dataFolderElement = integrationConnector.getFolderElement(dataFolderGUID);
        }

        return dataFolderElement;
    }


    /**
     * Return the file on this machine for a path name from the catalog.  Path names in the catalog start at
     * the canonical mount point, which is not necessarily where the file system is mounted on this machine.
     *
     * @param cataloguedPathName path name from a catalogued file or folder
     * @return file to use on this machine
     * @throws IOException unable to resolve the local mount point
     */
    protected File getLocalFile(String cataloguedPathName) throws IOException
    {
        return new File(getLocalPathName(cataloguedPathName, canonicalMountPoint, localMountPoint));
    }


    /**
     * Convert a path name from the catalog into the path name on this machine.  This is the reverse of the
     * conversion made by the file classifier when the file is catalogued.
     *
     * @param cataloguedPathName path name from a catalogued file or folder
     * @param canonicalMountPoint the root of the path name used in the catalog (may be null)
     * @param localMountPoint where that root is found on this machine (may be null)
     * @return path name to use on this machine
     * @throws IOException unable to resolve the local mount point
     */
    static String getLocalPathName(String cataloguedPathName,
                                   String canonicalMountPoint,
                                   String localMountPoint) throws IOException
    {
        if ((cataloguedPathName == null) || (canonicalMountPoint == null) || (canonicalMountPoint.isEmpty()) || (localMountPoint == null))
        {
            return cataloguedPathName;
        }

        if (cataloguedPathName.startsWith(canonicalMountPoint))
        {
            String remainder = cataloguedPathName.substring(canonicalMountPoint.length());

            /*
             * The mount point must be a whole directory name: /deployments is not the root of /deployments2/file.
             */
            if ((remainder.isEmpty()) || (remainder.startsWith(File.separator)) || (canonicalMountPoint.endsWith(File.separator)))
            {
                return new File(localMountPoint).getCanonicalPath() + remainder;
            }
        }

        return cataloguedPathName;
    }


    /**
     * Find the nearest catalogued folder above a file.  The folder that is this monitor's catalog target
     * is the folder for the directory being monitored, whatever path name it was catalogued with.  Other
     * folders are found by their path name.
     *
     * @param file file that is about to be catalogued
     * @param fileClassifier used to convert a local path name into the canonical path name used in the catalog
     * @return description of the parent folder or null if there is no catalogued folder above the file
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException unable to communicate with the repository
     * @throws UserNotAuthorizedException access problem for userId
     * @throws IOException unable to work with the directory
     * @throws ConnectorCheckedException unable to retrieve the catalog target
     */
    protected ParentFolder getParentFolder(File           file,
                                           FileClassifier fileClassifier) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException,
                                                                                 IOException,
                                                                                 ConnectorCheckedException
    {
        if (dataFolderGUID != null)
        {
            String directoryPathName = fileClassifier.classifyFile(directoryFile).getCanonicalPathName();

            if (! parentFolders.containsKey(directoryPathName))
            {
                OpenMetadataRootElement folder = integrationConnector.getFolderElement(dataFolderGUID);

                if ((folder != null) && (propertyHelper.isTypeOf(folder.getElementHeader(), OpenMetadataType.FILE_FOLDER.typeName)))
                {
                    parentFolders.put(directoryPathName,
                                      new ParentFolder(dataFolderGUID, directoryPathName, ParentFolder.getZones(folder), true));
                }
            }
        }

        return this.getFolderForDirectory(file.getAbsoluteFile().getParentFile(), fileClassifier);
    }


    /**
     * Return the folder for a directory.  A directory beneath the one being monitored is catalogued if it
     * does not have a folder yet, starting with the directories above it, so that each new folder takes the
     * governance zones of its parent folder and is linked to it.  Directories at or above the monitored
     * directory are never catalogued by this method: for them the result is the nearest catalogued folder.
     *
     * @param directory directory that holds a file that is about to be catalogued
     * @param fileClassifier used to convert a local path name into the canonical path name used in the catalog
     * @return description of the folder or null if there is no catalogued folder at or above the directory
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException unable to communicate with the repository
     * @throws UserNotAuthorizedException access problem for userId
     * @throws IOException unable to work with the directory
     * @throws ConnectorCheckedException unable to catalogue the directory
     */
    private ParentFolder getFolderForDirectory(File           directory,
                                               FileClassifier fileClassifier) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException,
                                                                                     IOException,
                                                                                     ConnectorCheckedException
    {
        ParentFolder folder = integrationConnector.getFolderAtOrAbove(directory, fileClassifier, parentFolders);

        if ((directory == null) || ((folder != null) && (folder.isDirectParent())) || (! isBelowMonitoredDirectory(directory)))
        {
            return folder;
        }

        /*
         * The directory is not catalogued.  Make sure the directory above has its folder, then catalogue
         * this one beneath it.
         */
        this.getFolderForDirectory(directory.getParentFile(), fileClassifier);

        String directoryPathName = fileClassifier.classifyFile(directory).getCanonicalPathName();

        parentFolders.remove(directoryPathName);

        OpenMetadataRootElement newFolder = integrationConnector.getFolderElement(directory,
                                                                                  OpenMetadataType.FILE_FOLDER.typeName,
                                                                                  DeployedImplementationType.FILE_SYSTEM_DIRECTORY.getDeployedImplementationType(),
                                                                                  fileSystemProperties,
                                                                                  configurationProperties,
                                                                                  parentFolders);

        if (newFolder == null)
        {
            return integrationConnector.getFolderAtOrAbove(directory, fileClassifier, parentFolders);
        }

        ParentFolder parentFolder = new ParentFolder(newFolder.getElementHeader().getGUID(),
                                                     directoryPathName,
                                                     ParentFolder.getZones(newFolder),
                                                     true);

        parentFolders.put(directoryPathName, parentFolder);

        return parentFolder;
    }


    /**
     * Is this directory inside the directory being monitored?
     *
     * @param directory directory to test
     * @return true if it is beneath the monitored directory; false if it is the monitored directory, or outside it
     * @throws IOException unable to resolve the path names
     */
    private boolean isBelowMonitoredDirectory(File directory) throws IOException
    {
        return isBelow(directory.getCanonicalPath(), directoryFile.getCanonicalPath());
    }


    /**
     * Is one path name inside the directory named by another?
     *
     * @param pathName path name to test
     * @param directoryPathName path name of the directory
     * @return true if the path name is beneath the directory; false if it is the directory, or outside it
     */
    static boolean isBelow(String pathName,
                           String directoryPathName)
    {
        if ((pathName == null) || (directoryPathName == null))
        {
            return false;
        }

        String directoryPrefix = directoryPathName.endsWith(File.separator) ? directoryPathName : directoryPathName + File.separator;

        return pathName.startsWith(directoryPrefix);
    }


    /**
     * Requests that the connector does a comparison of the metadata in the third party technology and open metadata repositories.
     * Refresh is called when the integration connector first starts and then at intervals defined in the connector's configuration
     * as well as any external REST API calls to explicitly refresh the connector.
     *
     * @throws ConnectorCheckedException a problem with the connector.  It is not able to refresh the metadata.
     */
    public abstract void refresh() throws ConnectorCheckedException;
}
