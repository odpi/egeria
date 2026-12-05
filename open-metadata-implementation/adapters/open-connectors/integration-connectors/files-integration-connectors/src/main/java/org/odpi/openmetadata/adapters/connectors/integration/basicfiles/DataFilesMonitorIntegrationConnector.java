/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.integration.basicfiles;

import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.ffdc.BasicFilesIntegrationConnectorsAuditCode;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.ffdc.BasicFilesIntegrationConnectorsErrorCode;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.ffdc.exception.FileException;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.FileFolderProperties;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.DataFileCollectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.DataFileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwarecapabilities.FileSystemProperties;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.odpi.openmetadata.frameworks.openmetadata.search.DeleteOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;


/**
 * DataFilesMonitorIntegrationConnector monitors a file directory and catalogues the files it finds.
 */
public class DataFilesMonitorIntegrationConnector extends BasicFilesMonitorIntegrationConnectorBase
{
    /**
     * Creates a monitor for the target.
     *
     * @param sourceName              source of the pathname
     * @param pathName                pathname to the directory
     * @param catalogTargetGUID       optional catalog target GUID
     * @param dataFolderGUID          optional data folder GUID
     * @param deleteMethod            should the connector use delete or archive?
     * @param templates               names and GUIDs of templates
     * @param fileSystemProperties    properties of the file system
     * @param configurationProperties parameters to further modify the behaviour of the connector.
     * @return directory to monitor structure
     */
    @Override
    public DirectoryToMonitor createDirectoryToMonitor(String               sourceName,
                                                       String               pathName,
                                                       String               catalogTargetGUID,
                                                       String               dataFolderGUID,
                                                       DeleteMethod         deleteMethod,
                                                       Map<String, String>  templates,
                                                       FileSystemProperties fileSystemProperties,
                                                       Map<String, Object>  configurationProperties) throws ConnectorCheckedException
    {
        return new DataFilesMonitorForTarget(connectorName,
                                             sourceName,
                                             pathName,
                                             catalogTargetGUID,
                                             dataFolderGUID,
                                             deleteMethod,
                                             templates,
                                             fileSystemProperties,
                                             configurationProperties,
                                             this,
                                             auditLog);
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
    @Override
    OpenMetadataRootElement getFolderElement(File                 dataFolderFile,
                                             FileSystemProperties fileSystemProperties,
                                             Map<String, Object>  configurationProperties) throws ConnectorCheckedException
    {
        return super.getFolderElement(dataFolderFile,
                                      DeployedImplementationType.FILE_SYSTEM_DIRECTORY.getAssociatedTypeName(),
                                      DeployedImplementationType.FILE_SYSTEM_DIRECTORY.getDeployedImplementationType(),
                                      fileSystemProperties,
                                      configurationProperties);
    }


    /**
     * Requests that the connector does a comparison of the metadata in the third party technology and open metadata repositories.
     * Refresh is called when the integration connector first starts and then at intervals defined in the connector's configuration
     * as well as any external REST API calls to explicitly refresh the connector.
     * <br>
     * This method performs two sweeps.  It first retrieves the files in the directory and validates that are in the
     * catalog - adding or updating them if necessary.  The second sweep is to ensure that all the assets catalogued
     * in this directory actually exist on the file system.
     *
     * @throws ConnectorCheckedException a problem with the connector.  It is not able to refresh the metadata.
     */
    @Override
    public void refresh() throws ConnectorCheckedException
    {
        final String methodName = "refresh";

        List<DirectoryToMonitor> directoriesToMonitor = super.getDirectoriesToMonitor();

        for (DirectoryToMonitor directoryToMonitor : directoriesToMonitor)
        {
            /*
             * Sweep one - cataloguing all files
             */
            directoryToMonitor.refresh();

            /*
             * Sweep two - ensuring all catalogued files still exist.  Notice that if the directory does not exist in the catalog,
             * it is ignored.  It will be dynamically created when a new file is added.
             */
            try
            {
                OpenMetadataRootElement folder = directoryToMonitor.getDataFolderElement();

                if (folder != null)
                {
                    /*
                     * Unless absences are acted on immediately, a catalog entry is only removed once its
                     * resource has been missing twice.
                     */
                    MissingResourceFindings missingResourceFindings = null;

                    if (directoryToMonitor.confirmMissingResources)
                    {
                        missingResourceFindings = new MissingResourceFindings(integrationContext, connectorName);
                        missingResourceFindings.load();
                    }

                    if ((missingResourceFindings != null) && (! directoryToMonitor.directoryFile.exists()))
                    {
                        /*
                         * The whole directory is missing - storage that is not mounted looks like this.  It is
                         * reported once, against the folder, rather than once for each file.  The folder for a
                         * monitored directory is never removed.
                         */
                        if (this.isAbsenceConfirmed(missingResourceFindings, folder, directoryToMonitor.directoryFile.getAbsolutePath(), methodName))
                        {
                            this.removeMissingContents(directoryToMonitor, folder.getElementHeader().getGUID(), null, methodName);

                            logRecord(methodName,
                                      BasicFilesIntegrationConnectorsAuditCode.MISSING_DIRECTORY_CONFIRMED.getMessageDefinition(connectorName,
                                                                                                                                folder.getElementHeader().getType().getTypeName(),
                                                                                                                                folder.getElementHeader().getGUID(),
                                                                                                                                directoryToMonitor.directoryFile.getAbsolutePath()));
                        }
                    }
                    else
                    {
                        this.resourceFound(missingResourceFindings, folder, directoryToMonitor.directoryFile.getAbsolutePath(), methodName);
                        this.removeMissingContents(directoryToMonitor, folder.getElementHeader().getGUID(), missingResourceFindings, methodName);
                    }
                }
            }
            catch (Exception error)
            {
                logExceptionRecord(methodName,
                                   BasicFilesIntegrationConnectorsAuditCode.UNEXPECTED_EXC_DATA_FILE_UPDATE.getMessageDefinition(
                                           error.getClass().getName(),
                                           connectorName,
                                           directoryToMonitor.directoryFile.getAbsolutePath(),
                                           error.getMessage()),
                                   error);

                throw new FileException(
                        BasicFilesIntegrationConnectorsErrorCode.UNEXPECTED_EXC_DATA_FILE_UPDATE.getMessageDefinition(error.getClass().getName(),
                                                                                                                      connectorName,
                                                                                                                      directoryToMonitor.directoryFile.getAbsolutePath(),
                                                                                                                      error.getMessage()),
                        error.getClass().getName(),
                        methodName,
                        error,
                        directoryToMonitor.directoryFile.getAbsolutePath());
            }
        }
    }


    /**
     * Remove the catalog entries for the files and directories beneath a folder that no longer exist.  The
     * files are those linked to the folder with NestedFile; the directories are those linked with
     * FolderHierarchy.  Each nested folder is processed in the same way before its own directory is checked.
     *
     * @param directoryToMonitor monitor for the directory, which knows where its path names are on this machine
     * @param folderGUID unique identifier of the folder
     * @param missingResourceFindings the missing resources reported so far - when this is not null, a catalog
     *                                entry is only removed once its resource has been reported as missing
     * @param methodName calling method
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException unable to communicate with the repository
     * @throws UserNotAuthorizedException access problem for userId
     * @throws IOException unable to resolve a path name
     */
    private void removeMissingContents(DirectoryToMonitor      directoryToMonitor,
                                       String                  folderGUID,
                                       MissingResourceFindings missingResourceFindings,
                                       String                  methodName) throws InvalidParameterException,
                                                                                  PropertyServerException,
                                                                                  UserNotAuthorizedException,
                                                                                  IOException
    {
        AssetClient assetClient = integrationContext.getAssetClient();
        int         pageSize    = 100;

        /*
         * The contents are retrieved in full before anything is removed, so that removing an element does not
         * change which elements are on the next page.
         */
        List<OpenMetadataRootElement> cataloguedFiles = new ArrayList<>();
        int                           startFrom       = 0;

        List<OpenMetadataRootElement> page = assetClient.getFilesInFolder(folderGUID, this.getFileQueryOptions(assetClient, startFrom, pageSize));

        while ((page != null) && (! page.isEmpty()))
        {
            cataloguedFiles.addAll(page);
            startFrom = startFrom + pageSize;
            page      = assetClient.getFilesInFolder(folderGUID, this.getFileQueryOptions(assetClient, startFrom, pageSize));
        }

        List<OpenMetadataRootElement> cataloguedFolders = new ArrayList<>();

        startFrom = 0;
        page      = assetClient.getNestedFolders(folderGUID, this.getFileQueryOptions(assetClient, startFrom, pageSize));

        while ((page != null) && (! page.isEmpty()))
        {
            cataloguedFolders.addAll(page);
            startFrom = startFrom + pageSize;
            page      = assetClient.getNestedFolders(folderGUID, this.getFileQueryOptions(assetClient, startFrom, pageSize));
        }

        /*
         * The compound assets in the folder's directory are data sets that are linked to the folder
         * with DataSetContent.  Only the ones that this connector catalogued are considered.
         */
        List<OpenMetadataRootElement> cataloguedDataSets = new ArrayList<>();

        startFrom = 0;
        page      = assetClient.getSupportedDataSets(folderGUID, this.getFileQueryOptions(assetClient, startFrom, pageSize));

        while ((page != null) && (! page.isEmpty()))
        {
            cataloguedDataSets.addAll(page);
            startFrom = startFrom + pageSize;
            page      = assetClient.getSupportedDataSets(folderGUID, this.getFileQueryOptions(assetClient, startFrom, pageSize));
        }

        for (OpenMetadataRootElement dataSet : cataloguedDataSets)
        {
            if ((dataSet != null) &&
                (dataSet.getProperties() instanceof DataFileCollectionProperties collectionProperties) &&
                (collectionProperties.getResourceName() != null) &&
                (collectionProperties.getAdditionalProperties() != null) &&
                (collectionProperties.getAdditionalProperties().get(DataFilesMonitorForTarget.COMPOUND_ASSET_RULE_PROPERTY) != null))
            {
                File compoundAssetLocation = directoryToMonitor.getLocalFile(collectionProperties.getResourceName());

                if (compoundAssetLocation.exists())
                {
                    this.resourceFound(missingResourceFindings, dataSet, collectionProperties.getResourceName(), methodName);
                }
                else if (this.isAbsenceConfirmed(missingResourceFindings, dataSet, collectionProperties.getResourceName(), methodName))
                {
                    assetClient.deleteAsset(dataSet.getElementHeader().getGUID(), assetClient.getDeleteOptions(true));

                    logRecord(methodName,
                              BasicFilesIntegrationConnectorsAuditCode.COMPOUND_ASSET_REMOVED.getMessageDefinition(connectorName,
                                                                                                                   collectionProperties.getResourceName(),
                                                                                                                   dataSet.getElementHeader().getGUID()));
                }
            }
        }

        for (OpenMetadataRootElement dataFile : cataloguedFiles)
        {
            if ((dataFile != null) && (dataFile.getProperties() instanceof DataFileProperties dataFileProperties))
            {
                if (dataFileProperties.getPathName() != null)
                {
                    /*
                     * The path name in the catalog starts at the canonical mount point, which is not
                     * necessarily where the file is found on this machine.
                     */
                    File file = directoryToMonitor.getLocalFile(dataFileProperties.getPathName());

                    if (file.exists())
                    {
                        this.resourceFound(missingResourceFindings, dataFile, dataFileProperties.getPathName(), methodName);
                    }
                    else if (this.isAbsenceConfirmed(missingResourceFindings, dataFile, dataFileProperties.getPathName(), methodName))
                    {
                        DeleteOptions deleteOptions = assetClient.getDeleteOptions(true);

                        assetClient.deleteAsset(dataFile.getElementHeader().getGUID(), deleteOptions);

                        if (deleteOptions.getDeleteMethod() == DeleteMethod.ARCHIVE)
                        {
                            logRecord(methodName,
                                      BasicFilesIntegrationConnectorsAuditCode.DATA_FILE_ARCHIVED.getMessageDefinition(connectorName,
                                                                                                                       dataFileProperties.getPathName(),
                                                                                                                       dataFile.getElementHeader().getGUID()));
                        }
                        else
                        {
                            logRecord(methodName,
                                      BasicFilesIntegrationConnectorsAuditCode.DATA_FILE_DELETED.getMessageDefinition(connectorName,
                                                                                                                      dataFileProperties.getPathName(),
                                                                                                                      dataFile.getElementHeader().getGUID()));
                        }
                    }
                }
                else
                {
                    logRecord(methodName,
                              BasicFilesIntegrationConnectorsAuditCode.BAD_FILE_ELEMENT.getMessageDefinition(connectorName,
                                                                                                             dataFile.toString()));
                }
            }
        }

        for (OpenMetadataRootElement nestedFolder : cataloguedFolders)
        {
            if ((nestedFolder != null) &&
                (nestedFolder.getProperties() instanceof FileFolderProperties fileFolderProperties) &&
                (fileFolderProperties.getPathName() != null))
            {
                String nestedFolderGUID = nestedFolder.getElementHeader().getGUID();

                File directory = directoryToMonitor.getLocalFile(fileFolderProperties.getPathName());

                if (directory.exists())
                {
                    this.resourceFound(missingResourceFindings, nestedFolder, fileFolderProperties.getPathName(), methodName);
                    this.removeMissingContents(directoryToMonitor, nestedFolderGUID, missingResourceFindings, methodName);
                }
                else if (this.isAbsenceConfirmed(missingResourceFindings, nestedFolder, fileFolderProperties.getPathName(), methodName))
                {
                    /*
                     * A missing directory is reported once, against its folder, and not for each of the files
                     * in it.  Now that its absence is confirmed, everything beneath it goes with it.
                     */
                    this.removeMissingContents(directoryToMonitor, nestedFolderGUID, null, methodName);

                    assetClient.deleteAsset(nestedFolderGUID, assetClient.getDeleteOptions(true));

                    logRecord(methodName,
                              BasicFilesIntegrationConnectorsAuditCode.FOLDER_REMOVED.getMessageDefinition(connectorName,
                                                                                                           fileFolderProperties.getPathName(),
                                                                                                           nestedFolderGUID));
                }
            }
        }
    }


    /**
     * Return the query options for a page of the files in a folder.  Only each file's header and properties are used.
     *
     * @param assetClient client for retrieving the files
     * @param startFrom starting element
     * @param pageSize maximum elements to return
     * @return query options
     */
    private QueryOptions getFileQueryOptions(AssetClient assetClient,
                                             int         startFrom,
                                             int         pageSize)
    {
        QueryOptions queryOptions = assetClient.getQueryOptions(startFrom, pageSize);

        queryOptions.setGraphQueryDepth(0);

        return queryOptions;
    }
}
