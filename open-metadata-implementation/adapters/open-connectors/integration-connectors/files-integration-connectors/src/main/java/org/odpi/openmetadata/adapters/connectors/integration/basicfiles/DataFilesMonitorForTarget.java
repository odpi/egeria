/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.integration.basicfiles;

import org.odpi.openmetadata.adapters.connectors.datastore.basicfile.BasicFileStoreProvider;
import org.odpi.openmetadata.frameworks.opengovernance.connectorcontext.StewardshipAction;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.*;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ContentStatus;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.AssetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ClassificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataAssetEncodingProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.ConnectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.EndpointProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwarecapabilities.FileSystemProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.controls.PlaceholderProperty;
import org.odpi.openmetadata.frameworks.openmetadata.properties.NewActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.DataFileCollectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.DataFileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.FileFolderProperties;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.ffdc.BasicFilesIntegrationConnectorsAuditCode;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.CompoundAsset;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.CompoundAssetDetector;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.ContentRelevanceClassifier;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ContentRelevanceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ClassificationExplorerClient;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.CompoundAssetRuleDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassification;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassifier;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.search.GetOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.time.Instant;
import java.util.*;

/**
 * Manages the cataloguing of data files for a specific catalog target.
 */
public class DataFilesMonitorForTarget extends DirectoryToMonitor
{
    private static final Logger log = LoggerFactory.getLogger(DataFilesMonitorIntegrationConnector.class);

    /**
     * The governance zones for the file that is being catalogued.  It is set up by catalogFile, which is
     * synchronized, and used by the methods that create the file's element.
     */
    private List<String> newFileZones = null;

    /**
     * Recognizes compound assets: single data sets that are stored as many files.  It is set up at the start
     * of each refresh, so that a change to the rules is picked up, and is null if compound assets are not
     * being folded.
     */
    private CompoundAssetDetector compoundAssetDetector = null;

    /**
     * Works out the part that a file plays in the content that it belongs to (scratch, intermediate, backup
     * and so on).  It is set up at the start of each refresh, so that a change to the rules is picked up, and
     * is null if content relevance is not being assigned.
     */
    private ContentRelevanceClassifier contentRelevanceClassifier = null;

    /**
     * Matches the files and directories against the layout specifications that govern the monitored directory.
     * It is set up at the start of each refresh, so that a change to the specifications is picked up, and is null
     * if the directory is not governed by a layout specification.
     */
    private FolderLayoutRecorder folderLayoutRecorder = null;

    /**
     * The artifact role of the path segment specification that the file being catalogued matches.  It is set up
     * by catalogDirectory, which is synchronized, and used when the file's element is created.
     */
    private String observedArtifactRole = null;

    /**
     * False if the compound asset rules could not be set up.  Nothing is catalogued until they are, so that
     * the files of a compound asset are not catalogued individually by mistake.
     */
    private boolean compoundAssetRulesReady = false;

    /**
     * Names of the additional properties of the DataFileCollection that is catalogued for a compound asset.
     */
    public static final String COMPOUND_ASSET_RULE_PROPERTY = CompoundAssetRuleDefinition.VALID_VALUE_PROPERTY_NAME;
    static final String RULE_TYPE_PROPERTY                  = "ruleType";
    static final String FOLD_EVIDENCE_PROPERTY              = "foldEvidence";
    static final String FILE_COUNT_PROPERTY                 = "fileCount";
    static final String DIRECTORY_COUNT_PROPERTY            = "directoryCount";
    static final String TOTAL_FILE_SIZE_PROPERTY            = "totalFileSize";
    static final String LAST_FILE_MODIFICATION_PROPERTY     = "lastFileModificationTime";
    static final String MEMBER_FILES_PROPERTY               = "memberFiles";

    /**
     * Name of the additional property that holds the artifact role of a file, from the path segment specification
     * that the file matches.
     */

    /**
     * Construct the monitor for a specific catalog target.
     *
     * @param connectorName name of associated connector
     * @param sourceName source of the pathname
     * @param pathName pathname to the directory
     * @param catalogTargetGUID optional catalog target GUID
     * @param dataFolderGUID optional data folder GUID
     * @param deleteMethod should the connector use delete or archive?
     * @param templates names and GUIDs of templates
     * @param fileSystemProperties properties of the file system
     * @param configurationProperties parameters to further modify the behaviour of the connector
     * @param integrationConnector associated connector
     * @param auditLog logging destination
     */
    public DataFilesMonitorForTarget  (String                                    connectorName,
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
        super(connectorName,
              sourceName,
              pathName,
              catalogTargetGUID,
              dataFolderGUID,
              deleteMethod,
              templates,
              fileSystemProperties,
              configurationProperties,
              integrationConnector,
              auditLog);
    }



    /**
     * Requests that the connector does a comparison of the metadata in the third party technology and open metadata repositories.
     * Refresh is called when the integration connector first starts and then at intervals defined in the connector's configuration
     * as well as any external REST API calls to explicitly refresh the connector.
     * <br>
     * This method performs two sweeps.  It first retrieves the files in the directory and validates that are in the
     * catalog - adding or updating them if necessary.  The second sweep is to ensure that all the assets catalogued
     * in this directory actually exist on the file system.
     */
    @Override
    public void refresh()
    {
        final String methodName = "refresh";

        parentFolders.clear();

        this.setUpCompoundAssetDetector(methodName);

        if (compoundAssetRulesReady)
        {
            this.setUpFolderLayoutRecorder(methodName);

            catalogDirectory(directoryFile, methodName);

            this.recordFolderLayout(methodName);
        }
    }


    /**
     * Set up the recorder that matches the files and directories against the layout specifications that govern
     * the monitored directory, unless the folderLayoutMatching configuration property turns it off.  A failure to
     * read the layout specifications does not stop the files from being catalogued.
     *
     * @param methodName calling method
     */
    private synchronized void setUpFolderLayoutRecorder(String methodName)
    {
        folderLayoutRecorder = null;
        observedArtifactRole = null;

        if (! matchFolderLayouts)
        {
            return;
        }

        try
        {
            if (dataFolderGUID == null)
            {
                this.getDataFolderElement();
            }

            if (dataFolderGUID == null)
            {
                /*
                 * A directory that is not catalogued cannot be governed by a layout specification.
                 */
                return;
            }

            FolderLayoutRecorder recorder = new FolderLayoutRecorder(integrationConnector.integrationContext,
                                                                     connectorName,
                                                                     directoryFile,
                                                                     dataFolderGUID);

            List<String> specificationNames = recorder.loadLayouts();

            if (recorder.hasLayouts())
            {
                folderLayoutRecorder = recorder;

                logRecord(methodName,
                          BasicFilesIntegrationConnectorsAuditCode.FOLDER_LAYOUTS_IN_USE.getMessageDefinition(connectorName,
                                                                                                              directoryFile.getAbsolutePath(),
                                                                                                              Integer.toString(specificationNames.size()),
                                                                                                              String.join(", ", specificationNames)));
            }
        }
        catch (Exception error)
        {
            logExceptionRecord(methodName,
                               BasicFilesIntegrationConnectorsAuditCode.FOLDER_LAYOUTS_NOT_SET_UP.getMessageDefinition(connectorName,
                                                                                                                       directoryFile.getAbsolutePath(),
                                                                                                                       error.getClass().getName(),
                                                                                                                       error.getMessage()),
                               error);
        }
    }


    /**
     * Match a file or directory against the layout specifications that govern the monitored directory.
     *
     * @param file the file or directory
     * @param methodName calling method
     * @return the artifact role of the path segment specification that it matches, or null
     */
    private String observeFolderLayout(File   file,
                                       String methodName)
    {
        if (folderLayoutRecorder != null)
        {
            try
            {
                return folderLayoutRecorder.observe(file);
            }
            catch (Exception error)
            {
                this.logFolderLayoutNotRecorded(file, error, methodName);
            }
        }

        return null;
    }


    /**
     * Record the values of the tokens in the path of a catalogued file or compound asset.
     *
     * @param file the file, or the directory of the compound asset
     * @param elementGUID unique identifier of its catalog entry (null if it is not catalogued)
     * @param methodName calling method
     */
    private void recordTokenValues(File   file,
                                   String elementGUID,
                                   String methodName)
    {
        if ((folderLayoutRecorder != null) && (elementGUID != null) && (file != null))
        {
            try
            {
                folderLayoutRecorder.recordTokenValues(file, elementGUID);
            }
            catch (Exception error)
            {
                this.logFolderLayoutNotRecorded(file, error, methodName);
            }
        }
    }


    /**
     * Remember the catalog entry of a file, directory or compound asset so that it is linked to the path
     * segment for its path when the path names are recorded.
     *
     * @param file the file or directory
     * @param elementGUID unique identifier of its catalog entry (null if it is not catalogued)
     * @param methodName calling method
     */
    private void rememberCatalogEntry(File   file,
                                      String elementGUID,
                                      String methodName)
    {
        if ((folderLayoutRecorder != null) && (elementGUID != null) && (file != null))
        {
            try
            {
                folderLayoutRecorder.rememberCatalogEntry(file, elementGUID);
            }
            catch (Exception error)
            {
                this.logFolderLayoutNotRecorded(file, error, methodName);
            }
        }
    }


    /**
     * Give the folder that is catalogued for a directory the artifact role from the layout, and remember the
     * folder so that it is linked to the path segment for its path when the path names are recorded.  Nothing
     * happens if the directory is not catalogued.
     *
     * @param directory the directory
     * @param artifactRole the artifact role of the path segment specification that it matches, or null
     * @param methodName calling method
     */
    private void recordFolderLayoutForDirectory(File   directory,
                                                String artifactRole,
                                                String methodName)
    {
        if ((folderLayoutRecorder != null) && (folderLayoutRecorder.hasLayouts()) && (integrationConnector.isActive()))
        {
            try
            {
                FileClassifier fileClassifier = integrationConnector.integrationContext.getFileClassifier(fileSystemName,
                                                                                                          canonicalMountPoint,
                                                                                                          localMountPoint);

                ParentFolder folder = integrationConnector.getFolderAtOrAbove(directory, fileClassifier, parentFolders);

                if ((folder == null) || (folder.getGUID() == null) || (! folder.isDirectParent()))
                {
                    return;
                }

                folderLayoutRecorder.rememberCatalogEntry(directory, folder.getGUID());

                if (artifactRole != null)
                {
                    OpenMetadataRootElement folderElement = integrationConnector.getFolderElement(folder.getGUID());

                    if ((folderElement != null) &&
                        (folderElement.getProperties() instanceof AssetProperties folderProperties) &&
                        (! artifactRole.equals(folderProperties.getArtifactRole())))
                    {
                        AssetClient folderClient = integrationConnector.integrationContext.getAssetClient(OpenMetadataType.FILE_FOLDER.typeName);

                        FileFolderProperties properties = new FileFolderProperties();

                        properties.setArtifactRole(artifactRole);

                        folderClient.updateAsset(folder.getGUID(), folderClient.getUpdateOptions(true), properties);
                    }
                }
            }
            catch (Exception error)
            {
                this.logFolderLayoutNotRecorded(directory, error, methodName);
            }
        }
    }


    /**
     * Record the path names found by the refresh in the DirectorySchemaType of the monitored directory.  Nothing
     * is recorded if the connector stopped part way through the directory.
     *
     * @param methodName calling method
     */
    private synchronized void recordFolderLayout(String methodName)
    {
        if ((folderLayoutRecorder != null) && (integrationConnector.isActive()))
        {
            try
            {
                String schemaTypeGUID = folderLayoutRecorder.recordObservedPaths();

                if (schemaTypeGUID != null)
                {
                    logRecord(methodName,
                              BasicFilesIntegrationConnectorsAuditCode.FOLDER_LAYOUT_RECORDED.getMessageDefinition(connectorName,
                                                                                                                   directoryFile.getAbsolutePath(),
                                                                                                                   schemaTypeGUID,
                                                                                                                   Integer.toString(folderLayoutRecorder.getNewSegmentCount()),
                                                                                                                   Integer.toString(folderLayoutRecorder.getNewDataValueCount()),
                                                                                                                   Integer.toString(folderLayoutRecorder.getRemovedSegmentCount()),
                                                                                                                   Integer.toString(folderLayoutRecorder.getNewPathLinkCount())));
                }
            }
            catch (Exception error)
            {
                this.logFolderLayoutNotRecorded(directoryFile, error, methodName);
            }
        }
    }


    /**
     * Log that what was found for a file or directory could not be recorded.
     *
     * @param file the file or directory
     * @param error the exception
     * @param methodName calling method
     */
    private void logFolderLayoutNotRecorded(File      file,
                                            Exception error,
                                            String    methodName)
    {
        logExceptionRecord(methodName,
                           BasicFilesIntegrationConnectorsAuditCode.FOLDER_LAYOUT_NOT_RECORDED.getMessageDefinition(connectorName,
                                                                                                                    file.getAbsolutePath(),
                                                                                                                    error.getClass().getName(),
                                                                                                                    error.getMessage()),
                           error);
    }


    /**
     * Set up the detector that recognizes compound assets, unless the compoundAssetFolding configuration
     * property turns it off.
     *
     * @param methodName calling method
     */
    private synchronized void setUpCompoundAssetDetector(String methodName)
    {
        this.setUpContentRelevanceClassifier(methodName);

        compoundAssetDetector   = null;
        compoundAssetRulesReady = true;

        if (! foldCompoundAssets)
        {
            return;
        }

        try
        {
            CompoundAssetDetector detector = integrationConnector.integrationContext.getCompoundAssetDetector(compoundAssetRules);

            if (detector != null)
            {
                for (String invalidRule : detector.getInvalidRules())
                {
                    logRecord(methodName,
                              BasicFilesIntegrationConnectorsAuditCode.INVALID_COMPOUND_ASSET_RULE.getMessageDefinition(connectorName,
                                                                                                                        invalidRule));
                }

                if (detector.hasRules())
                {
                    compoundAssetDetector = detector;
                }
            }
        }
        catch (Exception error)
        {
            compoundAssetRulesReady = false;

            logExceptionRecord(methodName,
                               BasicFilesIntegrationConnectorsAuditCode.COMPOUND_ASSET_RULES_NOT_SET_UP.getMessageDefinition(connectorName,
                                                                                                                             directoryFile.getAbsolutePath(),
                                                                                                                             error.getClass().getName(),
                                                                                                                             error.getMessage()),
                               error);
        }
    }


    /**
     * Set up the classifier that works out the content relevance of each file, unless the
     * contentRelevanceAssignment configuration property turns it off.  A failure to set up the rules does not
     * stop the files from being catalogued.
     *
     * @param methodName calling method
     */
    private void setUpContentRelevanceClassifier(String methodName)
    {
        contentRelevanceClassifier = null;

        if (! assignContentRelevance)
        {
            return;
        }

        try
        {
            ContentRelevanceClassifier classifier = integrationConnector.integrationContext.getContentRelevanceClassifier(contentRelevanceRules);

            if (classifier != null)
            {
                for (String invalidRule : classifier.getInvalidRules())
                {
                    logRecord(methodName,
                              BasicFilesIntegrationConnectorsAuditCode.INVALID_CONTENT_RELEVANCE_RULE.getMessageDefinition(connectorName,
                                                                                                                           invalidRule));
                }

                if (classifier.hasRules())
                {
                    contentRelevanceClassifier = classifier;
                }
            }
        }
        catch (Exception error)
        {
            logExceptionRecord(methodName,
                               BasicFilesIntegrationConnectorsAuditCode.CONTENT_RELEVANCE_RULES_NOT_SET_UP.getMessageDefinition(connectorName,
                                                                                                                                directoryFile.getAbsolutePath(),
                                                                                                                                error.getClass().getName(),
                                                                                                                                error.getMessage()),
                               error);
        }
    }


    /**
     * Work out the part that a file plays in the content that it belongs to, and record it in a ContentRelevance
     * classification on the file's catalog entry.  A catalog entry that already has a ContentRelevance
     * classification is left alone, whoever set it, so that a steward's decision is never overwritten.
     *
     * @param file the file
     * @param fileGUID unique identifier of the file's catalog entry
     * @param cataloguedElement the file's catalog entry, if it was already catalogued; null for a new entry
     * @param methodName calling method
     */
    private void assignContentRelevance(File                    file,
                                        String                  fileGUID,
                                        OpenMetadataRootElement cataloguedElement,
                                        String                  methodName)
    {
        if ((contentRelevanceClassifier == null) || (fileGUID == null))
        {
            return;
        }

        if ((cataloguedElement != null) &&
            (propertyHelper.isClassified(cataloguedElement.getElementHeader(), OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION.typeName)))
        {
            return;
        }

        ContentRelevanceProperties contentRelevanceProperties = contentRelevanceClassifier.classifyFile(file, directoryFile);

        if (contentRelevanceProperties == null)
        {
            return;
        }

        try
        {
            ClassificationExplorerClient classificationClient = integrationConnector.integrationContext.getClassificationExplorerClient();

            classificationClient.addContentRelevanceClassification(fileGUID,
                                                                   contentRelevanceProperties,
                                                                   classificationClient.getMetadataSourceOptions());

            logRecord(methodName,
                      BasicFilesIntegrationConnectorsAuditCode.CONTENT_RELEVANCE_ASSIGNED.getMessageDefinition(connectorName,
                                                                                                               file.getAbsolutePath(),
                                                                                                               fileGUID,
                                                                                                               contentRelevanceProperties.getRelevanceClass(),
                                                                                                               contentRelevanceProperties.getBasis()));
        }
        catch (Exception error)
        {
            logExceptionRecord(methodName,
                               BasicFilesIntegrationConnectorsAuditCode.CONTENT_RELEVANCE_NOT_ASSIGNED.getMessageDefinition(connectorName,
                                                                                                                            file.getAbsolutePath(),
                                                                                                                            fileGUID,
                                                                                                                            error.getClass().getName(),
                                                                                                                            error.getMessage()),
                               error);
        }
    }


    /**
     * Catalogue a file that has been created or changed.  If the file is part of a compound asset, it is
     * the compound asset that is catalogued or updated.
     *
     * @param file the file
     * @param methodName calling method
     */
    private void catalogChangedFile(File   file,
                                    String methodName)
    {
        parentFolders.clear();

        this.setUpCompoundAssetDetector(methodName);

        if (! compoundAssetRulesReady)
        {
            return;
        }

        CompoundAsset compoundAsset = (compoundAssetDetector == null) ? null : compoundAssetDetector.findCompoundAsset(directoryFile, file);

        if (compoundAsset != null)
        {
            this.catalogCompoundAsset(compoundAsset, methodName);
        }
        else
        {
            this.catalogFile(file, methodName);
        }
    }


    /**
     * File created Event.
     *
     * @param file The file that was created
     */
    @Override
    public void onFileCreate(File file)
    {
        final String methodName = "onFileCreate";

        log.debug("File created: " + file.getName());
        this.catalogChangedFile(file, methodName);
    }


    @Override
    public void onFileDelete(File file)
    {
        final String methodName = "onFileDelete";

        log.debug("File deleted: " + file.getName());

        this.setUpCompoundAssetDetector(methodName);

        if (! compoundAssetRulesReady)
        {
            return;
        }

        /*
         * If the file was part of a compound asset that is still there, the compound asset has changed.
         */
        CompoundAsset compoundAsset = (compoundAssetDetector == null) ? null : compoundAssetDetector.findCompoundAsset(directoryFile, file);

        if (compoundAsset != null)
        {
            parentFolders.clear();
            this.catalogCompoundAsset(compoundAsset, methodName);
        }
        else
        {
            integrationConnector.deleteFileInCatalog(file, confirmMissingResources, methodName);
        }
    }


    /**
     * File changed Event.
     *
     * @param file The file that changed
     */
    @Override
    public void onFileChange(File file)
    {
        final String methodName = "onFileChange";

        log.debug("File changed: " + file.getName());
        this.catalogChangedFile(file, methodName);
    }


    /**
     * Directory created Event.
     *
     * @param directory The directory that was created
     */
    @Override
    public void onDirectoryCreate(File directory)
    {
    }


    /**
     * Directory changed Event.
     *
     * @param directory The directory that changed
     */
    @Override
    public void onDirectoryChange(File directory)
    {
    }


    /**
     * Directory deleted Event.
     *
     * @param directory The directory that was deleted
     */
    @Override
    public void onDirectoryDelete(File directory)
    {
    }



    /**
     * Recursively catalog the files in a directory - and its subdirectories.
     *
     * @param directory starting directory
     * @param methodName calling method
     */
    private synchronized void catalogDirectory(File   directory,
                                               String methodName)
    {
        final String localMethodName = "catalogDirectory";

        File[] filesArray = directory.listFiles();

        if (filesArray != null)
        {
            /*
             * Every file and directory takes part in the layout of the monitored directory, including
             * those that are catalogued as part of a compound asset.
             */
            Map<File, String> artifactRoles = new HashMap<>();

            for (File file : filesArray)
            {
                if ((file != null) && (integrationConnector.isActive()))
                {
                    String artifactRole = this.observeFolderLayout(file, methodName);

                    if (artifactRole != null)
                    {
                        artifactRoles.put(file, artifactRole);
                    }
                }
            }

            /*
             * Files in this directory that together form a compound asset are catalogued once, as a group.
             */
            Set<File> groupedFiles = new HashSet<>();

            if ((compoundAssetDetector != null) && (integrationConnector.isActive()))
            {
                for (CompoundAsset compoundAsset : compoundAssetDetector.matchSiblingFiles(directory))
                {
                    observedArtifactRole = FolderLayoutRecorder.getSharedArtifactRole(compoundAsset.getMemberFiles(), artifactRoles);

                    String compoundAssetGUID = this.catalogCompoundAsset(compoundAsset, methodName);

                    observedArtifactRole = null;

                    groupedFiles.addAll(compoundAsset.getMemberFiles());

                    /*
                     * The files of the group are all in this directory, so the tokens in its path apply to them all.
                     */
                    if (! compoundAsset.getMemberFiles().isEmpty())
                    {
                        this.recordTokenValues(compoundAsset.getMemberFiles().get(0).getParentFile(), compoundAssetGUID, methodName);
                    }

                    /*
                     * The group is linked to the path segment of each of its files.
                     */
                    for (File memberFile : compoundAsset.getMemberFiles())
                    {
                        this.rememberCatalogEntry(memberFile, compoundAssetGUID, methodName);
                    }
                }
            }

            for (File file : filesArray)
            {
                if (integrationConnector.isActive())
                {
                    if ((file != null) && (! groupedFiles.contains(file)))
                    {
                        if (file.isDirectory())
                        {
                            CompoundAsset compoundAsset = (compoundAssetDetector == null) ? null : compoundAssetDetector.matchDirectory(file);

                            if (compoundAsset != null)
                            {
                                /*
                                 * The directory is a single data set.  It is catalogued as one element and
                                 * the files inside it are not catalogued.
                                 */
                                observedArtifactRole = artifactRoles.get(file);

                                String compoundAssetGUID = this.catalogCompoundAsset(compoundAsset, methodName);

                                observedArtifactRole = null;

                                this.recordTokenValues(file, compoundAssetGUID, methodName);
                                this.rememberCatalogEntry(file, compoundAssetGUID, methodName);
                            }
                            else
                            {
                                this.catalogDirectory(file, localMethodName);

                                /*
                                 * The directory has a folder if files were catalogued in it, or beneath it.
                                 */
                                this.recordFolderLayoutForDirectory(file, artifactRoles.get(file), methodName);
                            }
                        }
                        else
                        {
                            observedArtifactRole = artifactRoles.get(file);

                            String fileGUID = this.catalogFile(file, methodName);

                            observedArtifactRole = null;

                            this.recordTokenValues(file, fileGUID, methodName);
                            this.rememberCatalogEntry(file, fileGUID, methodName);
                        }
                    }
                }
                else
                {
                    break;
                }
            }
        }
    }


    /**
     * Return the additional properties that describe a compound asset.
     *
     * @param compoundAsset the compound asset
     * @return map of property name to value
     */
    static Map<String, String> getCompoundAssetProperties(CompoundAsset compoundAsset)
    {
        Map<String, String> additionalProperties = new HashMap<>();

        additionalProperties.put(COMPOUND_ASSET_RULE_PROPERTY, compoundAsset.getRule().getName());
        additionalProperties.put(RULE_TYPE_PROPERTY, compoundAsset.getRule().getRuleType().getName());
        additionalProperties.put(FOLD_EVIDENCE_PROPERTY, compoundAsset.getEvidence());
        additionalProperties.put(FILE_COUNT_PROPERTY, Long.toString(compoundAsset.getFileCount()));
        additionalProperties.put(DIRECTORY_COUNT_PROPERTY, Long.toString(compoundAsset.getDirectoryCount()));
        additionalProperties.put(TOTAL_FILE_SIZE_PROPERTY, Long.toString(compoundAsset.getTotalSize()));

        if (compoundAsset.getLastModifiedTime() != null)
        {
            additionalProperties.put(LAST_FILE_MODIFICATION_PROPERTY, Instant.ofEpochMilli(compoundAsset.getLastModifiedTime().getTime()).toString());
        }

        if (compoundAsset.getMemberFiles() != null)
        {
            List<String> memberFileNames = new ArrayList<>();

            for (File memberFile : compoundAsset.getMemberFiles())
            {
                memberFileNames.add(memberFile.getName());
            }

            additionalProperties.put(MEMBER_FILES_PROPERTY, String.join(",", memberFileNames));
        }

        return additionalProperties;
    }


    /**
     * Create, or update, the catalog entry for a compound asset: a single data set that is stored as many
     * files.  It is catalogued as one DataFileCollection.  The files inside it are counted in its additional
     * properties.  It takes its governance zones from the nearest catalogued folder above it, in the same
     * way as a file, and is linked to the folder for the directory that holds it.
     *
     * @param compoundAsset description of the compound asset
     * @param methodName calling method
     * @return unique identifier of the catalogued element
     */
    protected synchronized String catalogCompoundAsset(CompoundAsset compoundAsset,
                                                       String        methodName)
    {
        if (integrationConnector.isActive())
        {
            try
            {
                AssetClient collectionClient = integrationConnector.integrationContext.getAssetClient(OpenMetadataType.DATA_FILE_COLLECTION.typeName);

                FileClassifier fileClassifier = integrationConnector.integrationContext.getFileClassifier(fileSystemName,
                                                                                                          canonicalMountPoint,
                                                                                                          localMountPoint);

                FileClassification location      = fileClassifier.classifyFile(compoundAsset.getLocation());
                String             pathName      = location.getCanonicalPathName();
                String             qualifiedName = OpenMetadataType.DATA_FILE_COLLECTION.typeName + "::" + location.getFileSystemName() + ":" + pathName;

                Map<String, String> additionalProperties = getCompoundAssetProperties(compoundAsset);

                GetOptions getOptions = collectionClient.getGetOptions();

                getOptions.setGraphQueryDepth(0);

                OpenMetadataRootElement cataloguedElement = collectionClient.getAssetByUniqueName(qualifiedName,
                                                                                                  OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                                  getOptions);

                if (cataloguedElement == null)
                {
                    ParentFolder parentFolder = this.getParentFolder(compoundAsset.getLocation(), fileClassifier);

                    DataFileCollectionProperties properties = new DataFileCollectionProperties();

                    properties.setQualifiedName(qualifiedName);
                    properties.setDisplayName(compoundAsset.getLocation().getName());
                    properties.setResourceName(pathName);
                    properties.setNamespacePath(openLineageNamespace);
                    properties.setContentStatus(ContentStatus.ACTIVE);
                    properties.setArtifactRole(observedArtifactRole);
                    properties.setAdditionalProperties(additionalProperties);

                    if (compoundAsset.getRule().getDisplayName() != null)
                    {
                        properties.setDescription(compoundAsset.getRule().getDisplayName() + ": " + compoundAsset.getEvidence());
                    }
                    else
                    {
                        properties.setDescription(compoundAsset.getEvidence());
                    }

                    if (compoundAsset.getRule().getDeployedImplementationType() != null)
                    {
                        properties.setDeployedImplementationType(compoundAsset.getRule().getDeployedImplementationType());
                    }
                    else
                    {
                        properties.setDeployedImplementationType(DeployedImplementationType.DATA_FILE_COLLECTION.getDeployedImplementationType());
                    }

                    List<String> zones = integrationConnector.getNewElementZones(methodName, pathName, parentFolder, fallbackZones);

                    NewElementOptions newElementOptions = new NewElementOptions(collectionClient.getMetadataSourceOptions());

                    newElementOptions.setIsOwnAnchor(true);

                    String collectionGUID = collectionClient.createAsset(newElementOptions,
                                                                         ParentFolder.addZoneMembership(null, zones),
                                                                         properties,
                                                                         null);

                    if (collectionGUID != null)
                    {
                        logRecord(methodName,
                                  BasicFilesIntegrationConnectorsAuditCode.COMPOUND_ASSET_CATALOGUED.getMessageDefinition(connectorName,
                                                                                                                          pathName,
                                                                                                                          collectionGUID,
                                                                                                                          compoundAsset.getRule().getName(),
                                                                                                                          compoundAsset.getEvidence()));

                        if ((parentFolder != null) && (parentFolder.isDirectParent()))
                        {
                            /*
                             * The folder holds the files that make up the data set.  This link is also how
                             * the connector finds the data set again, to remove it if the files are deleted.
                             */
                            collectionClient.linkDataSetContent(collectionGUID,
                                                                parentFolder.getGUID(),
                                                                collectionClient.getMakeAnchorOptions(false),
                                                                null);

                            logRecord(methodName,
                                      BasicFilesIntegrationConnectorsAuditCode.LINKED_TO_PARENT_FOLDER.getMessageDefinition(connectorName,
                                                                                                                            pathName,
                                                                                                                            collectionGUID,
                                                                                                                            parentFolder.getPathName(),
                                                                                                                            parentFolder.getGUID(),
                                                                                                                            OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName));
                        }
                    }

                    return collectionGUID;
                }
                else
                {
                    String collectionGUID = cataloguedElement.getElementHeader().getGUID();

                    integrationConnector.ensureOpenLineageIdentity(collectionClient,
                                                                   cataloguedElement,
                                                                   new DataFileCollectionProperties(),
                                                                   pathName,
                                                                   openLineageNamespace,
                                                                   methodName);

                    if ((cataloguedElement.getProperties() instanceof DataFileCollectionProperties collectionProperties) &&
                        ((! additionalProperties.equals(collectionProperties.getAdditionalProperties())) ||
                         (isArtifactRoleChanged(collectionProperties))))
                    {
                        DataFileCollectionProperties properties = new DataFileCollectionProperties();

                        properties.setAdditionalProperties(additionalProperties);
                        properties.setArtifactRole(observedArtifactRole);

                        if (collectionClient.updateAsset(collectionGUID, collectionClient.getUpdateOptions(true), properties))
                        {
                            logRecord(methodName,
                                      BasicFilesIntegrationConnectorsAuditCode.COMPOUND_ASSET_UPDATED.getMessageDefinition(connectorName,
                                                                                                                           pathName,
                                                                                                                           collectionGUID));
                        }
                    }

                    return collectionGUID;
                }
            }
            catch (Exception error)
            {
                logExceptionRecord(methodName,
                                   BasicFilesIntegrationConnectorsAuditCode.UNEXPECTED_EXC_DATA_FILE_UPDATE.getMessageDefinition(
                                           error.getClass().getName(),
                                           connectorName,
                                           compoundAsset.getLocation().getAbsolutePath(),
                                           error.getMessage()),
                                   error);
            }
        }

        return null;
    }


    /**
     * Has the layout of the folder given the file or directory a different artifact role to the one that is
     * catalogued?  A role that is already catalogued is left alone when the layout does not supply one because
     * it may have been set up by someone else.
     *
     * @param cataloguedProperties properties from the catalogued element
     * @return boolean
     */
    private boolean isArtifactRoleChanged(AssetProperties cataloguedProperties)
    {
        return (observedArtifactRole != null) && (! observedArtifactRole.equals(cataloguedProperties.getArtifactRole()));
    }


    /**
     * Create a catalog entry for a specific file.
     *
     * @param file Java File accessor
     * @param methodName calling method
     * @return unique identifier of the catalogued element
     */
    protected synchronized String catalogFile(File   file,
                                              String methodName)
    {
        if (integrationConnector.isActive())
        {
            try
            {
                AssetClient fileClient = integrationConnector.integrationContext.getAssetClient(OpenMetadataType.DATA_FILE.typeName);

                FileClassifier fileClassifier = integrationConnector.integrationContext.getFileClassifier(fileSystemName,
                                                                                                          canonicalMountPoint,
                                                                                                          localMountPoint);

                FileClassification fileClassification = fileClassifier.classifyFile(file);

                /*
                 * Only the file's header and properties are used.
                 */
                GetOptions getOptions = fileClient.getGetOptions();

                getOptions.setGraphQueryDepth(0);

                OpenMetadataRootElement cataloguedElement = fileClient.getAssetByUniqueName(fileClassification.getQualifiedName(),
                                                                                            OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                            getOptions);

                if (cataloguedElement == null)
                {
                    /*
                     * The file may have been catalogued by another process, such as a provisioning pipeline, that uses
                     * a different style of qualified name.  The path name identifies the file however it was catalogued,
                     * so that entry is maintained rather than creating a second one for the same file.  If there are
                     * already multiple entries for the path name then this call throws an exception, no new entry is
                     * created, and the duplicate management process takes over.
                     */
                    cataloguedElement = fileClient.getAssetByUniqueName(fileClassification.getCanonicalPathName(),
                                                                        OpenMetadataProperty.PATH_NAME.name,
                                                                        getOptions);
                }

                if (cataloguedElement == null)
                {
                    /*
                     * The new file is given the governance zones of the nearest catalogued folder above it, so
                     * that a file that appears in a restricted directory is restricted from the moment it is
                     * catalogued.  The zones are part of the request to create the file.
                     */
                    ParentFolder parentFolder = this.getParentFolder(file, fileClassifier);

                    newFileZones = null;

                    String fileTemplateGUID = templates.get(fileClassification.getDeployedImplementationType());
                    if (fileTemplateGUID == null)
                    {
                        if ((! catalogClassifiedFiles) ||
                                (fileClassification.getFileType() != null) ||
                                (fileClassification.getAssetTypeName() != null) ||
                                (fileClassification.getDeployedImplementationType() != null))
                        {
                            /*
                             * Create the file ...
                             */
                            DataFileProperties properties = new DataFileProperties();

                            properties.setQualifiedName(fileClassification.getQualifiedName());
                            properties.setResourceName(fileClassification.getResourceName());
                            properties.setNamespacePath(openLineageNamespace);
                            properties.setTypeName(fileClassification.getAssetTypeName());
                            properties.setContentStatus(ContentStatus.ACTIVE);
                            properties.setDeployedImplementationType(fileClassification.getDeployedImplementationType());
                            properties.setPathName(fileClassification.getCanonicalPathName());
                            properties.setDisplayName(fileClassification.getFileName());
                            properties.setFileName(fileClassification.getFileName());
                            properties.setFileType(fileClassification.getFileType());
                            properties.setFileExtension(fileClassification.getFileExtension());
                            properties.setStoreUpdateTime(fileClassification.getLastModifiedTime());
                            properties.setStoreCreateTime(fileClassification.getCreationTime());

                            DataAssetEncodingProperties encodingProperties = new DataAssetEncodingProperties();

                            encodingProperties.setEncodingType(fileClassification.getEncoding());

                            Map<String, String> additionalProperties = new HashMap<>();

                            additionalProperties.put("canRead", Boolean.toString(fileClassification.isCanRead()));
                            additionalProperties.put("canWrite", Boolean.toString(fileClassification.isCanWrite()));
                            additionalProperties.put("canExecute", Boolean.toString(fileClassification.isCanExecute()));
                            additionalProperties.put("isSymLink", Boolean.toString(fileClassification.isSymLink()));
                            additionalProperties.put("isHidden", Boolean.toString(fileClassification.isHidden()));

                            properties.setAdditionalProperties(additionalProperties);
                            properties.setArtifactRole(observedArtifactRole);

                            newFileZones = integrationConnector.getNewElementZones(methodName,
                                                                                   fileClassification.getCanonicalPathName(),
                                                                                   parentFolder,
                                                                                   fallbackZones);

                            String guid = this.addDataFileToCatalog(fileClassification.getAssetTypeName(),
                                                                    fileClassification.getFileAddress(),
                                                                    properties,
                                                                    encodingProperties,
                                                                    new BasicFileStoreProvider().getConnectorType().getGUID());

                            if (guid != null)
                            {
                                logRecord(methodName,
                                          BasicFilesIntegrationConnectorsAuditCode.DATA_FILE_CREATED.getMessageDefinition(connectorName,
                                                                                                                          properties.getPathName(),
                                                                                                                          guid));

                                this.linkToParentFolder(fileClient, guid, properties.getPathName(), parentFolder, methodName);

                                this.assignContentRelevance(file, guid, null, methodName);
                            }

                            return guid;
                        }
                    }
                    else
                    {
                        Map<String, String> placeholderProperties = new HashMap<>();

                        placeholderProperties.put(PlaceholderProperty.DEPLOYED_IMPLEMENTATION_TYPE.getName(), fileClassification.getDeployedImplementationType());
                        placeholderProperties.put(PlaceholderProperty.FILE_SYSTEM_NAME.getName(), fileClassification.getFileSystemName());
                        placeholderProperties.put(PlaceholderProperty.FILE_PATH_NAME.getName(), fileClassification.getCanonicalPathName());
                        placeholderProperties.put(PlaceholderProperty.FILE_ADDRESS.getName(), fileClassification.getFileAddress());
                        placeholderProperties.put(PlaceholderProperty.FILE_TYPE.getName(), fileClassification.getFileType());
                        placeholderProperties.put(PlaceholderProperty.FILE_EXTENSION.getName(), fileClassification.getFileExtension());
                        placeholderProperties.put(PlaceholderProperty.FILE_NAME.getName(), fileClassification.getFileName());
                        placeholderProperties.put(PlaceholderProperty.FILE_ENCODING.getName(), fileClassification.getEncoding());
                        if (fileClassification.getCreationTime() != null)
                        {
                            placeholderProperties.put(PlaceholderProperty.CREATION_DATE.getName(), fileClassification.getCreationTime().toString());
                            placeholderProperties.put(PlaceholderProperty.RECEIVED_DATE.getName(), fileClassification.getCreationTime().toString());
                        }
                        else
                        {
                            placeholderProperties.put(PlaceholderProperty.CREATION_DATE.getName(), "");
                            placeholderProperties.put(PlaceholderProperty.RECEIVED_DATE.getName(), "");
                        }
                        if (fileClassification.getLastModifiedTime() != null)
                        {
                            placeholderProperties.put(PlaceholderProperty.LAST_UPDATE_DATE.getName(), fileClassification.getLastModifiedTime().toString());
                        }
                        else
                        {
                            placeholderProperties.put(PlaceholderProperty.LAST_UPDATE_DATE.getName(), "");
                        }
                        if (fileClassification.getLastAccessedTime() != null)
                        {
                            placeholderProperties.put(PlaceholderProperty.LAST_ACCESSED_DATE.getName(), fileClassification.getLastAccessedTime().toString());
                        }
                        else
                        {
                            placeholderProperties.put(PlaceholderProperty.LAST_ACCESSED_DATE.getName(), "");
                        }
                        placeholderProperties.put(PlaceholderProperty.VERSION_IDENTIFIER.getName(), null);
                        placeholderProperties.put(PlaceholderProperty.DESCRIPTION.getName(), null);

                        newFileZones = integrationConnector.getNewElementZones(methodName,
                                                                               fileClassification.getCanonicalPathName(),
                                                                               parentFolder,
                                                                               fallbackZones);

                        /*
                         * A placeholder can only supply a string, so the times that the file system records for
                         * the file are passed as replacement properties.  Without them, a file catalogued from
                         * a template has no storeCreateTime or storeUpdateTime.  The artifact role from the
                         * folder's layout is passed in the same way because the templates have no placeholder
                         * for it.
                         */
                        ElementProperties replacementProperties = null;

                        if (observedArtifactRole != null)
                        {
                            replacementProperties = propertyHelper.addStringProperty(replacementProperties,
                                                                          OpenMetadataProperty.ARTIFACT_ROLE.name,
                                                                          observedArtifactRole);
                        }

                        if (fileClassification.getCreationTime() != null)
                        {
                            replacementProperties = propertyHelper.addDateProperty(replacementProperties,
                                                                        OpenMetadataProperty.STORE_CREATE_TIME.name,
                                                                        fileClassification.getCreationTime());
                        }

                        if (fileClassification.getLastModifiedTime() != null)
                        {
                            replacementProperties = propertyHelper.addDateProperty(replacementProperties,
                                                                        OpenMetadataProperty.STORE_UPDATE_TIME.name,
                                                                        fileClassification.getLastModifiedTime());
                        }

                        String newFileGUID = this.addDataFileViaTemplate(fileClassification.getAssetTypeName(),
                                                                         fileTemplateGUID,
                                                                         replacementProperties,
                                                                         placeholderProperties);

                        if (newFileGUID != null)
                        {
                            logRecord(methodName,
                                      BasicFilesIntegrationConnectorsAuditCode.DATA_FILE_CREATED_FROM_TEMPLATE.getMessageDefinition(
                                              sourceName,
                                              fileClassification.getCanonicalPathName(),
                                              newFileGUID,
                                              fileClassification.getDeployedImplementationType(),
                                              fileTemplateGUID));

                            this.linkToParentFolder(fileClient, newFileGUID, fileClassification.getCanonicalPathName(), parentFolder, methodName);

                            this.assignContentRelevance(file, newFileGUID, null, methodName);

                            /*
                             * The templates record the default namespace.
                             */
                            if (! BasicFilesMonitoringConfigurationProperty.OPEN_LINEAGE_NAMESPACE.getExample().equals(openLineageNamespace))
                            {
                                integrationConnector.ensureOpenLineageIdentity(fileClient,
                                                                               fileClient.getAssetByGUID(newFileGUID, getOptions),
                                                                               new DataFileProperties(),
                                                                               fileClassification.getCanonicalPathName(),
                                                                               openLineageNamespace,
                                                                               methodName);
                            }


                            if (newFileProcessName != null)
                            {
                                StewardshipAction stewardshipAction = integrationConnector.integrationContext.getStewardshipAction();

                                Map<String, String> requestParameters = new HashMap<>();

                                if (configurationProperties != null)
                                {
                                    for (String configurationProperty : configurationProperties.keySet())
                                    {
                                        if (configurationProperties.get(configurationProperty) != null)
                                        {
                                            requestParameters.put(configurationProperty, configurationProperties.get(configurationProperty).toString());
                                        }
                                    }
                                }

                                List<NewActionTarget> actionTargets = new ArrayList<>();

                                NewActionTarget actionTarget = new NewActionTarget();

                                actionTarget.setActionTargetGUID(newFileGUID);
                                actionTarget.setActionTargetName("sourceFile");
                                actionTargets.add(actionTarget);

                                stewardshipAction.initiateGovernanceActionProcess(newFileProcessName,
                                                                                  null,
                                                                                  null,
                                                                                  actionTargets,
                                                                                  null,
                                                                                  requestParameters,
                                                                                  connectorName,
                                                                                  null,
                                                                                  null);
                            }
                        }

                        return newFileGUID;
                    }
                }
                else if ((cataloguedElement.getProperties() instanceof DataFileProperties dataFileProperties) && (dataFileProperties.getPathName() != null))
                {
                    this.assignContentRelevance(file, cataloguedElement.getElementHeader().getGUID(), cataloguedElement, methodName);

                    integrationConnector.ensureOpenLineageIdentity(fileClient,
                                                                   cataloguedElement,
                                                                   new DataFileProperties(),
                                                                   fileClassification.getCanonicalPathName(),
                                                                   openLineageNamespace,
                                                                   methodName);

                    DataFileProperties properties = new DataFileProperties();

                    Date fileLastModifiedDate = new Date(file.lastModified());

                    boolean updateNeeded = false;

                    if ((dataFileProperties.getStoreUpdateTime() == null) || (fileLastModifiedDate.after(dataFileProperties.getStoreUpdateTime())))
                    {
                        properties.setStoreUpdateTime(fileLastModifiedDate);
                        updateNeeded = true;
                    }

                    /*
                     * The file may have been catalogued before the layout was attached to the folder, or the
                     * layout may have changed.
                     */
                    if (this.isArtifactRoleChanged(dataFileProperties))
                    {
                        properties.setArtifactRole(observedArtifactRole);
                        updateNeeded = true;
                    }

                    if (updateNeeded)
                    {
                        if (fileClient.updateAsset(cataloguedElement.getElementHeader().getGUID(), fileClient.getUpdateOptions(true), properties))
                        {
                            logRecord(methodName,
                                      BasicFilesIntegrationConnectorsAuditCode.DATA_FILE_UPDATED.getMessageDefinition(connectorName,
                                                                                                                      dataFileProperties.getPathName(),
                                                                                                                      cataloguedElement.getElementHeader().getGUID()));
                        }
                    }

                    return cataloguedElement.getElementHeader().getGUID();
                }
                else
                {
                    logRecord(methodName,
                              BasicFilesIntegrationConnectorsAuditCode.BAD_FILE_ELEMENT.getMessageDefinition(connectorName,
                                                                                                             cataloguedElement.toString()));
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

        return null;
    }


    /**
     * Link a newly catalogued file to the folder for the directory that holds it.  Nothing is done if that
     * directory is not catalogued.
     *
     * @param fileClient client for working with files
     * @param fileGUID unique identifier of the new file
     * @param filePathName path name of the new file
     * @param parentFolder nearest catalogued folder above the file (may be null)
     * @param methodName calling method
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException unable to communicate with the repository
     * @throws UserNotAuthorizedException access problem for userId
     */
    private void linkToParentFolder(AssetClient  fileClient,
                                    String       fileGUID,
                                    String       filePathName,
                                    ParentFolder parentFolder,
                                    String       methodName) throws InvalidParameterException,
                                                                    PropertyServerException,
                                                                    UserNotAuthorizedException
    {
        if ((parentFolder != null) && (parentFolder.isDirectParent()))
        {
            fileClient.linkNestedFiles(parentFolder.getGUID(), fileGUID, fileClient.getMakeAnchorOptions(false), null);

            logRecord(methodName,
                      BasicFilesIntegrationConnectorsAuditCode.LINKED_TO_PARENT_FOLDER.getMessageDefinition(connectorName,
                                                                                                            filePathName,
                                                                                                            fileGUID,
                                                                                                            parentFolder.getPathName(),
                                                                                                            parentFolder.getGUID(),
                                                                                                            OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName));
        }
    }


    /**
     * Return the unique identifier of a new metadata element describing the file.
     *
     * @param typeName subtype name for the file asset
     * @param fileAddress local file path name
     * @param properties basic properties to use
     * @param encodingProperties properties for DataAssetEncoding classification
     * @param connectorTypeGUID unique identifier for the connector type
     * @return unique identifier (guid)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException unable to communicate with the repository
     * @throws UserNotAuthorizedException access problem for userId
     */
    protected String addDataFileToCatalog(String                      typeName,
                                          String                      fileAddress,
                                          DataFileProperties          properties,
                                          DataAssetEncodingProperties encodingProperties,
                                          String                      connectorTypeGUID) throws InvalidParameterException,
                                                                                                 PropertyServerException,
                                                                                                 UserNotAuthorizedException
    {
        AssetClient fileClient = integrationConnector.integrationContext.getAssetClient(OpenMetadataType.DATA_FILE.typeName);

        Map<String, ClassificationProperties> initialClassifications = null;

        if (encodingProperties != null)
        {
            initialClassifications = new HashMap<>();

            initialClassifications.put(OpenMetadataType.DATA_ASSET_ENCODING_CLASSIFICATION.typeName,
                                       encodingProperties);
        }

        initialClassifications = ParentFolder.addZoneMembership(initialClassifications, newFileZones);

        NewElementOptions newElementOptions = new NewElementOptions(fileClient.getMetadataSourceOptions());

        newElementOptions.setIsOwnAnchor(true);

        properties.setTypeName(typeName);

        String fileAssetGUID = fileClient.createAsset(newElementOptions,
                                                      initialClassifications,
                                                      properties,
                                                      null);

        if ((fileAssetGUID != null) && (connectorTypeGUID != null))
        {
            ConnectionClient connectionClient = integrationConnector.integrationContext.getConnectionClient();

            ConnectionProperties connectionProperties = new ConnectionProperties();

            NewElementOptions connectionOptions = new NewElementOptions(connectionClient.getMetadataSourceOptions());

            connectionOptions.setIsOwnAnchor(false);
            connectionOptions.setAnchorGUID(fileAssetGUID);
            connectionOptions.setParentAtEnd1(true);
            connectionOptions.setParentGUID(fileAssetGUID);
            connectionOptions.setParentRelationshipTypeName(OpenMetadataType.RESOURCE_CONNECTION_RELATIONSHIP.typeName);

            connectionProperties.setQualifiedName(properties.getQualifiedName() + "_connection");

            String connectionGUID = connectionClient.createConnection(connectionOptions, null, connectionProperties, null);

            connectionClient.linkConnectionConnectorType(connectionGUID, connectorTypeGUID, connectionClient.getMakeAnchorOptions(false), null);

            EndpointClient endpointClient = integrationConnector.integrationContext.getEndpointClient();

            EndpointProperties endpointProperties = new EndpointProperties();
            endpointProperties.setQualifiedName(properties.getQualifiedName() + "_endpoint");
            endpointProperties.setNetworkAddress(fileAddress);

            NewElementOptions endpointOptions = new NewElementOptions(endpointClient.getMetadataSourceOptions());

            endpointOptions.setIsOwnAnchor(false);
            endpointOptions.setAnchorGUID(fileAssetGUID);
            endpointOptions.setParentAtEnd1(true);
            endpointOptions.setParentGUID(connectionGUID);
            endpointOptions.setParentRelationshipTypeName(OpenMetadataType.CONNECT_TO_ENDPOINT_RELATIONSHIP.typeName);

            endpointClient.createEndpoint(endpointOptions, null, endpointProperties, null);

            return fileAssetGUID;
        }

        return null;
    }


    /**
     * Return the unique identifier of a new metadata element describing the file created using the supplied template.
     *
     * @param assetTypeName type of asset to create
     * @param fileTemplateGUID template to use
     * @param replacementProperties properties from the template to replace
     * @param placeholderProperties values to use to replace placeholders in the template
     * @return unique identifier (guid)
     * @throws ConnectorCheckedException connector has been shutdown
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException unable to communicate with the repository
     * @throws UserNotAuthorizedException access problem for userId
     */
    protected String addDataFileViaTemplate(String              assetTypeName,
                                            String              fileTemplateGUID,
                                            ElementProperties   replacementProperties,
                                            Map<String, String> placeholderProperties) throws ConnectorCheckedException,
                                                                                              InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        OpenMetadataStore openMetadataStore = integrationConnector.integrationContext.getOpenMetadataStore();

        /*
         * Zones supplied here take the place of any zones in the template.
         */
        Map<String, NewElementProperties> replacementClassifications = null;

        if ((newFileZones != null) && (! newFileZones.isEmpty()))
        {
            replacementClassifications = new HashMap<>();
            replacementClassifications.put(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                           new NewElementProperties(propertyHelper.addStringArrayProperty(null,
                                                                                                          OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                                                          newFileZones)));
        }

        return openMetadataStore.getMetadataElementFromTemplate(assetTypeName,
                                                                 null,
                                                                 true,
                                                                 null,
                                                                 null,
                                                                 null,
                                                                 fileTemplateGUID,
                                                                 replacementProperties,
                                                                 replacementClassifications,
                                                                 placeholderProperties,
                                                                 null,
                                                                 null,
                                                                 null,
                                                                 false);
    }
}
