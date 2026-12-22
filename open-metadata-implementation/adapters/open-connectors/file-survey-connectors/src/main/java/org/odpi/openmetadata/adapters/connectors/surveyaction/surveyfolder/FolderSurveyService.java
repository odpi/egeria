/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import org.apache.commons.io.FileUtils;
import org.odpi.openmetadata.adapters.connectors.datastore.basicfile.BasicFolderConnector;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.FolderRequestParameter;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.DirectoryLayout;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.LayoutInference;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.ProposedLayout;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataStoreProperties;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.*;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyFolderAnnotationType;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.FormatExtractionRequestParameter;
import org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format.FormatAnnotationBuilder;
import org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format.FormatExtractors;
import org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format.FormatMetadata;
import org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.FileStatsExtractor;
import org.odpi.openmetadata.adapters.connectors.surveyaction.ffdc.SurveyServiceAuditCode;
import org.odpi.openmetadata.adapters.connectors.surveyaction.fingerprint.ContentFingerprintRecorder;
import org.odpi.openmetadata.adapters.connectors.surveyaction.seal.SealProcessor;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.AuditLoggingBase;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.FolderLayoutReader;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.FolderLayoutValidator;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.GovernedFolderLayout;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.LayoutValidation;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.PathViolation;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.PathViolationType;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.CompoundAsset;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.CompoundAssetDetector;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassification;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassifier;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.AnnotationStore;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyActionServiceConnector;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyAssetStore;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnalysisStep;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.DormancyEvidence;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.FileDirectoryMeasurement;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.FileDirectoryMetric;

import java.io.File;
import java.io.IOException;
import java.util.*;


/**
 * FolderSurveyService is a survey action service implementation for analysing the files nested in a folder.
 * The depth of the survey is controlled by the analysisLevel request parameter.
 * <ul>
 *     <li>The default value is 'TOP_LEVEL_ONLY' which produces summary statistics for the top-level directory only.</li>
 *     <li>If it is set to 'ALL_FOLDERS' then there are statistics created for the top level directory, and all subdirectories.</li>
 *     <li>If it set to 'TOP_LEVEL_AND_FILES' then statistics are created for the top-level directory and all files that are encountered.</li>
 *     <li>Finally, if it is set to 'ALL_FOLDERS_AND_FILES' then statistics are created for all directories and files encountered.</li>
 * </ul>
 * The service also analyses the layout of the files and directories beneath the folder.  This is controlled by the
 * layoutAnalysis request parameter.
 * <ul>
 *     <li>The default value is 'VALIDATE' which checks the folder against each of its layout standards: the
 *     DataFolderLayoutSpecification of each governance definition (typically a LayoutStandardRule) that governs
 *     the folder.  A folder governed by several is checked against every one of them.  So is each catalogued
 *     directory nested beneath the folder (linked through FolderHierarchy) that has layout standards of its own -
 *     the results for a nested directory are associated with its FileFolder.</li>
 *     <li>If it is set to 'VALIDATE_OR_PROPOSE' then a folder with no layout standard has a layout proposed for it.</li>
 *     <li>If it is set to 'NONE' the layout is not analysed.</li>
 * </ul>
 * <br><br>
 * A directory, or group of files, that is a single data set (a compound asset, such as an OpenFOAM case or a
 * Zarr store) is reported once and the files inside it are not surveyed individually.  This is controlled by
 * the compoundAssetFolding and compoundAssetRules request parameters.
 * <br><br>
 * The service records a change fingerprint for the folder and the directories beneath it, and does not profile
 * again a directory whose fingerprint is the same as in an earlier survey.  This is controlled by the
 * changeDetection and changeDetectionDepth request parameters.  Two surveys of an unchanged folder report the
 * same annotations.
 */
public class FolderSurveyService extends SurveyActionServiceConnector
{
    /*
     * The folder being surveyed.  The measurements of the folders and files nested in it are named by their
     * path relative to it.
     */
    private File rootFolder = null;

    /*
     * Names of the action target of a path violation: the surveyed folder, or a folder nested beneath it.
     */
    private static final String SURVEYED_DIRECTORY_ACTION_TARGET = "surveyedDirectory";
    private static final String NESTED_DIRECTORY_ACTION_TARGET   = "nestedDirectory";

    /*
     * Values of the layoutAnalysis request parameter.
     */
    static final String LAYOUT_NONE                = "NONE";
    static final String LAYOUT_VALIDATE            = "VALIDATE";
    static final String LAYOUT_VALIDATE_OR_PROPOSE = "VALIDATE_OR_PROPOSE";

    static final int    DEFAULT_MAX_PATH_VIOLATIONS = 100;

    /*
     * Values of the compoundAssetFolding request parameter.
     */
    static final String FOLDING_FOLD = "FOLD";
    static final String FOLDING_NONE = "NONE";

    /*
     * Values of the changeDetection request parameter.
     */
    static final String CHANGE_SKIP_UNCHANGED = "SKIP_UNCHANGED";
    static final String CHANGE_FULL_RESCAN    = "FULL_RESCAN";
    static final String CHANGE_NONE           = "NONE";

    static final int    DEFAULT_CHANGE_DETECTION_DEPTH = 2;

    /*
     * The profile of a directory is kept in the JSON properties of its change fingerprint annotation.  A
     * profile that is larger than this is not kept, so that the annotation stays within the size that a
     * property may have.  The directory is then profiled again by each survey, which looks to the directories
     * beneath it for unchanged content.
     */
    static final int    MAX_PROFILE_CACHE_SIZE = 40000;

    /*
     * Names used in the measurements of compound assets.
     */
    static final String COMPOUND_ASSET_COUNT_PROPERTY      = "Number of compound assets";
    static final String COMPOUND_ASSET_FILE_COUNT_PROPERTY = "Number of files in compound assets";
    static final String RELATIVE_PATH_PROPERTY             = "relativePath";

    /*
     * Path names are recorded as they are catalogued rather than as this machine sees them, so that surveys
     * run on machines that mount the files in different places describe the same files.  The local root is
     * the surveyed directory on this machine; the canonical root is its catalogued path name.
     */
    private String         localRootPathName     = null;
    private String         canonicalRootPathName = null;
    private FileClassifier fileClassifier        = null;

    /*
     * Recognizes compound assets.  Null if they are not being folded.
     */
    private CompoundAssetDetector compoundAssetDetector = null;

    /*
     * Format extraction: whether the manifest and header files inside each compound asset are read, and the
     * most bytes read from each one.
     */
    static final int MAX_FORMAT_FILES_PER_COMPOUND_ASSET = 12;
    static final int MAX_FORMAT_FILE_DEPTH               = 2;

    private boolean formatExtraction = true;
    private long    formatByteBudget = FormatExtractionRequestParameter.DEFAULT_BYTE_BUDGET;

    /*
     * Change detection: the fingerprints of the directories as they are now, the profiles recorded with the
     * fingerprints from earlier surveys (keyed by relative path and fingerprint), and what this survey found.
     */
    private DirectoryFingerprinter          directoryFingerprinter = null;
    private final Map<String, FolderProfileCache> previousProfiles = new HashMap<>();
    private final Map<String, FingerprintAnnotationProperties> previousFingerprints = new HashMap<>();
    private final List<Annotation>          fingerprintAnnotations = new ArrayList<>();
    private boolean                         skipUnchanged          = false;
    private String                          profileOptions         = "";
    private long                            checkedDirectoryCount  = 0L;
    private long                            unchangedDirectoryCount = 0L;
    private long                            unchangedFileCount     = 0L;


    /**
     * Work out how path names are recorded.  The surveyed directory's canonical path name is the
     * canonicalPathName request parameter or, if that is not supplied, the pathName of the asset being surveyed.
     * Every path name that the survey records is this value followed by the path beneath the surveyed directory.
     * If neither is available, the path names are recorded as this machine sees them.
     *
     * @param assetElement the asset being surveyed
     * @throws IOException unable to access the directory
     * @throws UserNotAuthorizedException the service has been disconnected
     */
    private void setUpCanonicalPathNames(OpenMetadataRootElement assetElement) throws IOException,
                                                                                      UserNotAuthorizedException
    {
        final String methodName = "setUpCanonicalPathNames";

        localRootPathName     = rootFolder.getCanonicalPath();
        canonicalRootPathName = null;

        if (surveyContext.getRequestParameters() != null)
        {
            canonicalRootPathName = surveyContext.getRequestParameters().get(FolderRequestParameter.CANONICAL_PATH_NAME.getName());
        }

        if (((canonicalRootPathName == null) || (canonicalRootPathName.isBlank())) &&
            (assetElement != null) &&
            (assetElement.getProperties() instanceof DataStoreProperties dataStoreProperties))
        {
            canonicalRootPathName = dataStoreProperties.getPathName();
        }

        if ((canonicalRootPathName == null) || (canonicalRootPathName.isBlank()))
        {
            canonicalRootPathName = localRootPathName;
        }
        else
        {
            canonicalRootPathName = canonicalRootPathName.trim();

            while ((canonicalRootPathName.length() > 1) && (canonicalRootPathName.endsWith("/")))
            {
                canonicalRootPathName = canonicalRootPathName.substring(0, canonicalRootPathName.length() - 1);
            }
        }

        if (canonicalRootPathName.equals(localRootPathName))
        {
            fileClassifier = surveyContext.getFileClassifier(null, null, null);
        }
        else
        {
            fileClassifier = surveyContext.getFileClassifier(null, canonicalRootPathName, localRootPathName);

            logRecord(methodName, SurveyServiceAuditCode.CANONICAL_PATH_NAMES.getMessageDefinition(surveyActionServiceName,
                                                                                                   localRootPathName,
                                                                                                   canonicalRootPathName));
        }
    }


    /**
     * Return the path name to record for a file or directory in the surveyed directory: its place beneath the
     * canonical path name of the surveyed directory.
     *
     * @param file file or directory
     * @return path name
     */
    String getCanonicalPathName(File file)
    {
        String localPathName;

        try
        {
            localPathName = file.getCanonicalPath();
        }
        catch (IOException notAccessible)
        {
            localPathName = file.getAbsolutePath();
        }

        return mapPathName(localPathName, localRootPathName, canonicalRootPathName);
    }


    /**
     * Replace the local root at the start of a path name with the canonical root.  A path name that is not
     * beneath the local root is returned unchanged.
     *
     * @param localPathName path name on this machine
     * @param localRoot the surveyed directory on this machine
     * @param canonicalRoot the catalogued path name of the surveyed directory
     * @return path name to record
     */
    static String mapPathName(String localPathName,
                              String localRoot,
                              String canonicalRoot)
    {
        if ((localPathName == null) || (localRoot == null) || (canonicalRoot == null) || (localRoot.equals(canonicalRoot)))
        {
            return localPathName;
        }

        if (localPathName.equals(localRoot))
        {
            return canonicalRoot;
        }

        if (localPathName.startsWith(localRoot + File.separator))
        {
            String remainder = localPathName.substring(localRoot.length() + 1).replace(File.separatorChar, '/');

            return canonicalRoot.endsWith("/") ? canonicalRoot + remainder : canonicalRoot + "/" + remainder;
        }

        return localPathName;
    }


    /**
     * Return the earlier of two modification times.  A null time is one that the file system did not supply,
     * so it is ignored rather than treated as the beginning of time.
     *
     * @param currentEarliest earliest time found so far (may be null)
     * @param candidate next time to consider (may be null)
     * @return the earliest measured time, or null if neither is measured
     */
    private static Date earliest(Date currentEarliest, Date candidate)
    {
        if (candidate == null)
        {
            return currentEarliest;
        }

        if ((currentEarliest == null) || (candidate.before(currentEarliest)))
        {
            return candidate;
        }

        return currentEarliest;
    }


    /**
     * Return the updated value count for this column.
     *
     * @param existingValueCount current value count
     * @param newFieldValue next field value to process
     */
    private void updateValueCount(Map<String, Integer> existingValueCount, String newFieldValue)
    {
        Integer   countForValue = existingValueCount.get(newFieldValue);

        if (countForValue == null)
        {
            existingValueCount.put(newFieldValue, 1);
        }
        else
        {
            existingValueCount.put(newFieldValue, countForValue + 1);
        }
    }


    /**
     * Indicates that the survey action service is completely configured and can begin processing.
     *
     * @throws ConnectorCheckedException a problem within the discovery service.
     * @throws UserNotAuthorizedException the service was disconnected before/during start
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        final String  methodName = "start";

        super.start();

        try
        {
            AnnotationStore         annotationStore = getSurveyContext().getAnnotationStore();
            SurveyAssetStore        assetStore      = surveyContext.getAssetStore();
            OpenMetadataRootElement assetElement    = assetStore.getAssetProperties();

            performCheckAssetAnalysisStep(OpenMetadataType.FILE_FOLDER.typeName);

            if (super.isFinalAnalysisStep())
            {
                return;
            }

            boolean deepFolderAnalysis = false;
            boolean deepFileAnalysis   = false;
            String  analysisLevel = "TOP_LEVEL_ONLY";

            if ((surveyContext.getRequestParameters() != null) &&
                (surveyContext.getRequestParameters().get(FolderRequestParameter.ANALYSIS_LEVEL.getName()) != null))
            {
                analysisLevel = surveyContext.getRequestParameters().get(FolderRequestParameter.ANALYSIS_LEVEL.getName());

                if ("ALL_FOLDERS".equals(analysisLevel))
                {
                    deepFolderAnalysis = true;
                }
                else if ("TOP_LEVEL_AND_FILES".equals(analysisLevel))
                {
                    deepFileAnalysis = true;
                }
                else if ("ALL_FOLDERS_AND_FILES".equals(analysisLevel))
                {
                    deepFolderAnalysis = true;
                    deepFileAnalysis   = true;
                }
                else
                {
                    analysisLevel = "TOP_LEVEL_ONLY";
                }
            }

            /*
             * The asset should have a special connector for files.  If the connector is wrong,
             * the cast will fail.
             */
            connector = assetStore.getConnectorToAsset();

            if (connector == null)
            {
                /*
                 * Checked before the cast, which succeeds on a null and leaves it to surface as a
                 * NullPointerException from getFile() below - an error naming BasicFolderConnector, which
                 * says nothing about the asset that is actually the problem.
                 */
                super.throwNoAssetConnector(assetStore, methodName);
            }

            BasicFolderConnector assetConnector = (BasicFolderConnector)connector;

            rootFolder = assetConnector.getFile();

            if (! rootFolder.isDirectory())
            {
                throwWrongTypeOfResource(assetElement.getElementHeader().getGUID(),
                                         assetElement.getElementHeader().getType().getTypeName(),
                                         rootFolder.getName(),
                                         "file",
                                         "directory (folder)",
                                         surveyActionServiceName,
                                         methodName);
            }

            if (! rootFolder.exists())
            {
                throwMissingResource(assetElement.getElementHeader().getGUID(),
                                     assetElement.getElementHeader().getType().getTypeName(),
                                     rootFolder.getName(),
                                     methodName);
            }

            this.setUpCanonicalPathNames(assetElement);

            /*
             * Scan the folder (and sub-folders) and count up its contents
             */
            logRecord(methodName, SurveyServiceAuditCode.SURVEYING_FOLDER.getMessageDefinition(surveyActionServiceName,
                                                                                               rootFolder.getCanonicalPath(),
                                                                                               analysisLevel));

            annotationStore.setAnalysisStep(AnalysisStep.PROFILING_ASSOCIATED_RESOURCES.getName());


            LogFileProgress logFileProgress = new LogFileProgress(auditLog, surveyActionServiceName);

            this.setUpCompoundAssetFolding();
            this.setUpChangeDetection(annotationStore,
                                      assetElement.getElementHeader().getGUID(),
                                      deepFolderAnalysis || deepFileAnalysis);

            FolderProfile folderProfile = profileFolder(rootFolder, 0, logFileProgress, deepFolderAnalysis, deepFileAnalysis);

            this.storeAnnotations(folderProfile.getProfileAnnotations(), annotationStore);
            this.storeAnnotations(this.getChangeDetectionAnnotations(folderProfile), annotationStore);

            /*
             * Check the layout of the files and directories against the folder's layout standard, or propose
             * a layout if it has none and one is asked for.
             */
            LayoutAnalysis layoutAnalysis = this.analyseLayout(assetElement);

            this.storeAnnotations(layoutAnalysis.profileAnnotations, annotationStore);

            /*
             * Seal the content if that is asked for, and compare the sealed content in, and beneath, the
             * surveyed directory with its manifests.  A seal that is not intact is an integrity finding.
             */
            SealProcessor sealProcessor = new SealProcessor(this,
                                                            surveyContext,
                                                            auditLog,
                                                            surveyActionServiceName,
                                                            SurveyFolderAnnotationType.SEAL_VERIFICATION,
                                                            SurveyFolderAnnotationType.BROKEN_SEAL);

            sealProcessor.process(assetElement, rootFolder, canonicalRootPathName, true);

            this.storeSealAnnotations(sealProcessor.getProfileAnnotations(), annotationStore);

            /*
             * Record the content fingerprints of the files and directories if that is asked for, so that the
             * directories that are copies of one another can be found.
             */
            ContentFingerprintRecorder fingerprintRecorder = new ContentFingerprintRecorder(this,
                                                                                            surveyContext,
                                                                                            auditLog,
                                                                                            surveyActionServiceName,
                                                                                            SurveyFolderAnnotationType.CONTENT_FINGERPRINT);

            ResourceMeasureAnnotationProperties fingerprintAnnotation = fingerprintRecorder.record(assetElement.getElementHeader().getGUID(),
                                                                                                   rootFolder,
                                                                                                   canonicalRootPathName);

            if (fingerprintAnnotation != null)
            {
                annotationStore.addAnnotation(fingerprintAnnotation, null);
            }

            /*
             * Stopping here records the folder's measurements and profiles without writing out the files that
             * could not be classified or accessed, or the inventory of file names.
             */
            if (super.isFinalAnalysisStep())
            {
                return;
            }

            annotationStore.setAnalysisStep(AnalysisStep.PRODUCE_ACTIONS.getName());

            this.storeAnnotations(folderProfile.getActionAnnotations(annotationStore.getSurveyReportGUID()), annotationStore);
            this.storeAnnotations(layoutAnalysis.actionAnnotations, annotationStore);
            this.storeSealAnnotations(sealProcessor.getActionAnnotations(), annotationStore);

            /*
             * Stopping here records the requests for action without writing the inventory of file names.
             */
            if (super.isFinalAnalysisStep())
            {
                return;
            }

            annotationStore.setAnalysisStep(AnalysisStep.PRODUCE_INVENTORY.getName());

            this.storeAnnotations(folderProfile.getInventoryAnnotations(annotationStore.getSurveyReportGUID()), annotationStore);
        }
        catch (ConnectorCheckedException error)
        {
            throw error;
        }
        catch (Exception error)
        {
            super.handleUnexpectedException(methodName, error);
        }
    }


    /**
     * Store the annotations produced by an analysis step, along with the link to any action target that an
     * annotation names.
     *
     * @param annotations annotations to store
     * @param annotationStore destination of the annotations
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private void storeAnnotations(List<Annotation> annotations,
                                  AnnotationStore  annotationStore) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        for (Annotation annotation : annotations)
        {
            String annotationGUID = annotationStore.addAnnotation(annotation.annotationProperties, annotation.associatedElementGUID);

            if (annotation.actionTargetGUID != null)
            {
                RequestForActionTargetProperties requestForActionTargetProperties = new RequestForActionTargetProperties();

                requestForActionTargetProperties.setActionTargetName(annotation.actionTargetName);

                annotationStore.linkRequestForActionTarget(annotationGUID,
                                                           annotation.actionTargetGUID,
                                                           requestForActionTargetProperties);
            }
        }
    }


    /**
     * Store the annotations that describe the sealed content.  Each is associated with the sealed element.
     *
     * @param annotations annotations to store
     * @param annotationStore destination of the annotations
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private void storeSealAnnotations(List<SealProcessor.SealAnnotation> annotations,
                                      AnnotationStore                    annotationStore) throws InvalidParameterException,
                                                                                                 PropertyServerException,
                                                                                                 UserNotAuthorizedException
    {
        for (SealProcessor.SealAnnotation annotation : annotations)
        {
            String annotationGUID = annotationStore.addAnnotation(annotation.annotationProperties(), annotation.sealedElementGUID());

            if (annotation.actionTargetName() != null)
            {
                RequestForActionTargetProperties requestForActionTargetProperties = new RequestForActionTargetProperties();

                requestForActionTargetProperties.setActionTargetName(annotation.actionTargetName());

                annotationStore.linkRequestForActionTarget(annotationGUID,
                                                           annotation.sealedElementGUID(),
                                                           requestForActionTargetProperties);
            }
        }
    }


    /**
     * Return the value of a request parameter.
     *
     * @param requestParameter the request parameter
     * @param defaultValue value to use if it is not set
     * @return value
     * @throws UserNotAuthorizedException the service was disconnected
     */
    private String getRequestParameter(FolderRequestParameter requestParameter,
                                       String                 defaultValue) throws UserNotAuthorizedException
    {
        if ((surveyContext.getRequestParameters() != null) &&
            (surveyContext.getRequestParameters().get(requestParameter.getName()) != null) &&
            (! surveyContext.getRequestParameters().get(requestParameter.getName()).isBlank()))
        {
            return surveyContext.getRequestParameters().get(requestParameter.getName()).trim();
        }

        return defaultValue;
    }


    /**
     * Set up the detector that recognizes compound assets, unless the compoundAssetFolding request parameter
     * turns it off.  The rules come from the open metadata reference data and the compoundAssetRules
     * request parameter.
     *
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     * @throws IOException unable to resolve the path of the surveyed folder
     */
    private void setUpCompoundAssetFolding() throws InvalidParameterException,
                                                    PropertyServerException,
                                                    UserNotAuthorizedException,
                                                    IOException
    {
        final String methodName = "setUpCompoundAssetFolding";

        compoundAssetDetector = null;

        formatExtraction = FormatExtractionRequestParameter.isExtractionRequested(surveyContext.getRequestParameters());
        formatByteBudget = FormatExtractionRequestParameter.getByteBudget(surveyContext.getRequestParameters());

        if (FOLDING_NONE.equalsIgnoreCase(this.getRequestParameter(FolderRequestParameter.COMPOUND_ASSET_FOLDING, FOLDING_FOLD)))
        {
            return;
        }

        CompoundAssetDetector detector = surveyContext.getCompoundAssetDetector(this.getRequestParameter(FolderRequestParameter.COMPOUND_ASSET_RULES, null));

        if (detector == null)
        {
            return;
        }

        for (String invalidRule : detector.getInvalidRules())
        {
            logRecord(methodName, SurveyServiceAuditCode.INVALID_COMPOUND_ASSET_RULE.getMessageDefinition(surveyActionServiceName,
                                                                                                          invalidRule));
        }

        if (detector.hasRules())
        {
            compoundAssetDetector = detector;

            logRecord(methodName, SurveyServiceAuditCode.COMPOUND_ASSET_RULES.getMessageDefinition(surveyActionServiceName,
                                                                                                   Integer.toString(detector.getRuleNames().size()),
                                                                                                   rootFolder.getCanonicalPath(),
                                                                                                   String.join(", ", detector.getRuleNames())));
        }
    }


    /**
     * Set up change detection, unless the changeDetection request parameter turns it off.  The change
     * fingerprints of the directories are calculated, and the profiles recorded with the fingerprints from
     * earlier surveys are retrieved.
     *
     * @param annotationStore annotation store
     * @param folderGUID unique identifier of the surveyed folder
     * @param deepAnalysis are measurements wanted for every folder or file?
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private void setUpChangeDetection(AnnotationStore annotationStore,
                                      String          folderGUID,
                                      boolean         deepAnalysis) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        directoryFingerprinter = null;
        skipUnchanged          = false;

        previousProfiles.clear();
        previousFingerprints.clear();
        fingerprintAnnotations.clear();

        checkedDirectoryCount   = 0L;
        unchangedDirectoryCount = 0L;
        unchangedFileCount      = 0L;

        String changeDetection = this.getRequestParameter(FolderRequestParameter.CHANGE_DETECTION, CHANGE_SKIP_UNCHANGED);

        if (CHANGE_NONE.equalsIgnoreCase(changeDetection))
        {
            return;
        }

        int changeDetectionDepth = DEFAULT_CHANGE_DETECTION_DEPTH;

        try
        {
            changeDetectionDepth = Integer.parseInt(this.getRequestParameter(FolderRequestParameter.CHANGE_DETECTION_DEPTH,
                                                                             Integer.toString(DEFAULT_CHANGE_DETECTION_DEPTH)));

            if (changeDetectionDepth < 0)
            {
                changeDetectionDepth = DEFAULT_CHANGE_DETECTION_DEPTH;
            }
        }
        catch (NumberFormatException notANumber)
        {
            /*
             * The default is used.
             */
        }

        /*
         * A profile depends on the rules used to fold compound assets, so it is only reused by a survey
         * that folds in the same way.
         */
        profileOptions = (compoundAssetDetector == null) ? FOLDING_NONE : compoundAssetDetector.getRuleSignature();

        directoryFingerprinter = new DirectoryFingerprinter(rootFolder, changeDetectionDepth);

        /*
         * The measurements of each folder and file are not kept with the fingerprint, so a survey that
         * wants them profiles everything.
         */
        if ((deepAnalysis) || (CHANGE_FULL_RESCAN.equalsIgnoreCase(changeDetection)))
        {
            return;
        }

        skipUnchanged = true;

        List<OpenMetadataRootElement> existingAnnotations = annotationStore.getAnnotationsForElement(folderGUID);

        if (existingAnnotations != null)
        {
            for (OpenMetadataRootElement existingAnnotation : existingAnnotations)
            {
                if ((existingAnnotation != null) &&
                    (existingAnnotation.getProperties() instanceof FingerprintAnnotationProperties fingerprintProperties) &&
                    (fingerprintProperties.getChangeFingerprint() != null) &&
                    (DirectoryFingerprinter.ALGORITHM.equals(fingerprintProperties.getChangeFingerprintAlgorithm())))
                {
                    FolderProfileCache previousProfile = this.getPropertiesFromJSON(fingerprintProperties.getJsonProperties(),
                                                                                    FolderProfileCache.class);

                    if ((previousProfile != null) &&
                        (previousProfile.version == FolderProfileCache.CURRENT_VERSION) &&
                        (previousProfile.relativePath != null) &&
                        (profileOptions.equals(previousProfile.options)))
                    {
                        String key = previousProfile.relativePath + "|" + fingerprintProperties.getChangeFingerprint();

                        previousProfiles.put(key, previousProfile);
                        previousFingerprints.put(key, fingerprintProperties);
                    }
                    else if ((previousProfile == null) &&
                             (fingerprintProperties.getAdditionalProperties() != null) &&
                             (fingerprintProperties.getAdditionalProperties().get(RELATIVE_PATH_PROPERTY) != null))
                    {
                        /*
                         * A fingerprint whose profile was not kept.
                         */
                        String relativePath = fingerprintProperties.getAdditionalProperties().get(RELATIVE_PATH_PROPERTY);

                        previousFingerprints.putIfAbsent((".".equals(relativePath) ? "" : relativePath) + "|" + fingerprintProperties.getChangeFingerprint(),
                                                         fingerprintProperties);
                    }
                }
            }
        }
    }


    /**
     * Record the change fingerprint of a directory, with its profile, for later surveys to use.
     *
     * @param relativePath path of the directory relative to the surveyed folder (empty string for the surveyed folder)
     * @param changeFingerprint its change fingerprint
     * @param folderProfile its profile
     * @throws PropertyServerException problem writing the profile as JSON
     * @throws UserNotAuthorizedException the service was disconnected
     */
    private void recordChangeFingerprint(String        relativePath,
                                         String        changeFingerprint,
                                         FolderProfile folderProfile) throws PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        FingerprintAnnotationProperties fingerprintProperties = new FingerprintAnnotationProperties();

        setUpAnnotation(fingerprintProperties,
                        SurveyFolderAnnotationType.CHANGE_FINGERPRINT,
                        relativePath.isEmpty() ? null : relativePath);

        /*
         * Every change fingerprint is attached to the surveyed folder, so the subject names the directory that
         * the fingerprint is for (its relative path, or the path name of the surveyed folder) as well as the
         * algorithm.
         */
        fingerprintProperties.setAnnotationSubject((relativePath.isEmpty() ? canonicalRootPathName : relativePath) + "::" + DirectoryFingerprinter.ALGORITHM);
        fingerprintProperties.setChangeFingerprint(changeFingerprint);
        fingerprintProperties.setChangeFingerprintAlgorithm(DirectoryFingerprinter.ALGORITHM);

        Map<String, String> additionalProperties = new HashMap<>();

        additionalProperties.put(RELATIVE_PATH_PROPERTY, relativePath.isEmpty() ? "." : relativePath);

        fingerprintProperties.setAdditionalProperties(additionalProperties);

        /*
         * A profile is not kept if it lists files that could not be read, since whether a file can be read
         * is not part of the fingerprint, or if it is too large to store.
         */
        if (folderProfile.inaccessibleFiles.isEmpty())
        {
            String profileCache = this.getJSONProperties(folderProfile.getCache(relativePath));

            if (profileCache.length() <= MAX_PROFILE_CACHE_SIZE)
            {
                fingerprintProperties.setJsonProperties(profileCache);
            }
        }

        fingerprintAnnotations.add(new Annotation(fingerprintProperties));
    }


    /**
     * Return the annotations that record the change fingerprints, and log how much of the surveyed folder was
     * found to be unchanged.  That is not recorded in an annotation because it describes the survey, not the
     * folder: two surveys of an unchanged folder report the same annotations.
     *
     * @param folderProfile profile of the surveyed folder
     * @return list of annotations
     * @throws UserNotAuthorizedException the service was disconnected
     * @throws IOException unable to resolve the path of the surveyed folder
     */
    private List<Annotation> getChangeDetectionAnnotations(FolderProfile folderProfile) throws UserNotAuthorizedException,
                                                                                               IOException
    {
        final String methodName = "getChangeDetectionAnnotations";

        List<Annotation> newAnnotations = new ArrayList<>(fingerprintAnnotations);

        if ((directoryFingerprinter != null) || (compoundAssetDetector != null))
        {
            logRecord(methodName, SurveyServiceAuditCode.CHANGE_DETECTION_RESULT.getMessageDefinition(surveyActionServiceName,
                                                                                                      Integer.toString(folderProfile.compoundAssets.size()),
                                                                                                      rootFolder.getCanonicalPath(),
                                                                                                      Long.toString(checkedDirectoryCount),
                                                                                                      Long.toString(unchangedDirectoryCount),
                                                                                                      Long.toString(unchangedFileCount)));
        }

        return newAnnotations;
    }


    /**
     * The annotations produced by the analysis of the layout of the surveyed folder.
     */
    static class LayoutAnalysis
    {
        final List<Annotation> profileAnnotations = new ArrayList<>();
        final List<Annotation> actionAnnotations  = new ArrayList<>();
    }


    /**
     * Analyse the layout of the files and directories beneath the surveyed folder.  The directory tree is checked
     * against each of the folder's layout standards.  If it has none, and the layoutAnalysis request parameter
     * asks for it, a layout is proposed.  Then each catalogued directory nested beneath the folder is checked
     * against its own layout standards.
     *
     * @param assetElement the surveyed folder
     * @return the annotations to store in the Profiling Associated Resources and Produce Actions analysis steps
     * @throws UserNotAuthorizedException the service was disconnected
     * @throws IOException unable to resolve the path of the surveyed folder
     */
    private LayoutAnalysis analyseLayout(OpenMetadataRootElement assetElement) throws UserNotAuthorizedException,
                                                                                     IOException
    {
        final String methodName = "analyseLayout";

        LayoutAnalysis layoutAnalysis = new LayoutAnalysis();
        String         analysisType   = LAYOUT_VALIDATE;

        if ((surveyContext.getRequestParameters() != null) &&
            (surveyContext.getRequestParameters().get(FolderRequestParameter.LAYOUT_ANALYSIS.getName()) != null))
        {
            analysisType = surveyContext.getRequestParameters().get(FolderRequestParameter.LAYOUT_ANALYSIS.getName()).trim();
        }

        OpenMetadataStore openMetadataStore = surveyContext.getOpenMetadataStore();

        if ((LAYOUT_NONE.equalsIgnoreCase(analysisType)) || (openMetadataStore == null))
        {
            return layoutAnalysis;
        }

        String               folderGUID     = assetElement.getElementHeader().getGUID();
        String               folderPathName = (canonicalRootPathName != null) ? canonicalRootPathName : rootFolder.getCanonicalPath();
        FolderLayoutReader   reader         = new FolderLayoutReader(openMetadataStore, surveyActionServiceName);

        boolean validated = this.analyseFolderLayout(reader,
                                                     folderGUID,
                                                     rootFolder,
                                                     folderPathName,
                                                     null,
                                                     null,
                                                     SURVEYED_DIRECTORY_ACTION_TARGET,
                                                     layoutAnalysis);

        /*
         * A layout is only proposed for the surveyed folder.
         */
        if ((! validated) && (LAYOUT_VALIDATE_OR_PROPOSE.equalsIgnoreCase(analysisType)))
        {
            this.proposeLayout(folderPathName, layoutAnalysis);
        }

        Set<String> visitedFolderGUIDs = new HashSet<>();

        visitedFolderGUIDs.add(folderGUID);

        this.analyseNestedFolderLayouts(reader, folderGUID, rootFolder, folderPathName, "", visitedFolderGUIDs, layoutAnalysis);

        return layoutAnalysis;
    }


    /**
     * Check a folder against each of the layout specifications that govern it.  A problem reading the layout
     * specifications is logged and the folder is not checked, so the rest of the survey goes on.
     *
     * @param reader reads the layout specifications
     * @param folderGUID unique identifier of the folder's FileFolder
     * @param directory the folder
     * @param folderPathName path name of the folder
     * @param associatedElementGUID unique identifier of the element the annotations describe (null for the surveyed folder)
     * @param relativePath path of the folder relative to the surveyed folder (null for the surveyed folder)
     * @param actionTargetName name of the action target for each path violation
     * @param layoutAnalysis receives the annotations
     * @return true if the folder was checked against at least one layout
     * @throws UserNotAuthorizedException the service was disconnected
     */
    private boolean analyseFolderLayout(FolderLayoutReader reader,
                                        String             folderGUID,
                                        File               directory,
                                        String             folderPathName,
                                        String             associatedElementGUID,
                                        String             relativePath,
                                        String             actionTargetName,
                                        LayoutAnalysis     layoutAnalysis) throws UserNotAuthorizedException
    {
        final String methodName = "analyseFolderLayout";

        List<GovernedFolderLayout> governedLayouts;

        try
        {
            governedLayouts = reader.getGovernedLayouts(folderGUID);
        }
        catch (IllegalArgumentException error)
        {
            logRecord(methodName, SurveyServiceAuditCode.INVALID_LAYOUT.getMessageDefinition(surveyActionServiceName,
                                                                                             folderGUID,
                                                                                             folderPathName,
                                                                                             error.getMessage()));
            return false;
        }
        catch (InvalidParameterException | PropertyServerException | UserNotAuthorizedException error)
        {
            logExceptionRecord(methodName,
                               SurveyServiceAuditCode.LAYOUT_NOT_READ.getMessageDefinition(surveyActionServiceName,
                                                                                           folderPathName,
                                                                                           error.getClass().getName(),
                                                                                           error.getMessage()),
                               error);
            return false;
        }

        boolean validated = false;

        for (GovernedFolderLayout governedLayout : governedLayouts)
        {
            if (! governedLayout.specification().isEmpty())
            {
                /*
                 * A governance definition normally has one layout specification.  If it has more, the
                 * specification is needed to tell their annotations apart.
                 */
                int specificationCount = 0;

                for (GovernedFolderLayout otherLayout : governedLayouts)
                {
                    if (otherLayout.ruleGUID().equals(governedLayout.ruleGUID()))
                    {
                        specificationCount++;
                    }
                }

                this.validateLayout(governedLayout,
                                    getGovernedLayoutSubject(governedLayout, specificationCount > 1),
                                    folderGUID,
                                    directory,
                                    folderPathName,
                                    associatedElementGUID,
                                    relativePath,
                                    actionTargetName,
                                    layoutAnalysis);
                validated = true;
            }
        }

        return validated;
    }


    /**
     * Check each catalogued directory nested beneath a folder against its own layout specifications, at every depth.
     * The nested directories are the FileFolders linked to the folder's FileFolder through FolderHierarchy that
     * are found on disk under the same name.  A directory that is not catalogued cannot be governed by a layout
     * of its own, so it is not checked separately (the layouts of the folders above it still cover it).
     *
     * @param reader reads the layout specifications and the nested folders
     * @param parentGUID unique identifier of the parent folder's FileFolder
     * @param parentDirectory the parent folder
     * @param parentPathName path name of the parent folder
     * @param parentRelativePath path of the parent folder relative to the surveyed folder ("" for the surveyed folder)
     * @param visitedFolderGUIDs unique identifiers of the FileFolders already checked - so a loop in the metadata ends
     * @param layoutAnalysis receives the annotations
     * @throws UserNotAuthorizedException the service was disconnected
     */
    private void analyseNestedFolderLayouts(FolderLayoutReader reader,
                                            String             parentGUID,
                                            File               parentDirectory,
                                            String             parentPathName,
                                            String             parentRelativePath,
                                            Set<String>        visitedFolderGUIDs,
                                            LayoutAnalysis     layoutAnalysis) throws UserNotAuthorizedException
    {
        final String methodName = "analyseNestedFolderLayouts";

        List<FolderLayoutReader.NestedFolder> nestedFolders;

        try
        {
            nestedFolders = reader.getNestedFolders(parentGUID);
        }
        catch (InvalidParameterException | PropertyServerException | UserNotAuthorizedException error)
        {
            logExceptionRecord(methodName,
                               SurveyServiceAuditCode.LAYOUT_NOT_READ.getMessageDefinition(surveyActionServiceName,
                                                                                           parentPathName,
                                                                                           error.getClass().getName(),
                                                                                           error.getMessage()),
                               error);
            return;
        }

        for (FolderLayoutReader.NestedFolder nestedFolder : nestedFolders)
        {
            File directory = new File(parentDirectory, nestedFolder.name());

            if ((! directory.isDirectory()) || (! visitedFolderGUIDs.add(nestedFolder.folderGUID())))
            {
                continue;
            }

            String pathName     = parentPathName + "/" + nestedFolder.name();
            String relativePath = parentRelativePath.isEmpty() ? nestedFolder.name() : parentRelativePath + "/" + nestedFolder.name();

            this.analyseFolderLayout(reader,
                                     nestedFolder.folderGUID(),
                                     directory,
                                     pathName,
                                     nestedFolder.folderGUID(),
                                     relativePath,
                                     NESTED_DIRECTORY_ACTION_TARGET,
                                     layoutAnalysis);

            this.analyseNestedFolderLayouts(reader, nestedFolder.folderGUID(), directory, pathName, relativePath, visitedFolderGUIDs, layoutAnalysis);
        }
    }


    /**
     * Check a folder against one of the layout specifications that govern it.  The conformance score is recorded
     * in a DirectoryStructureAnnotation.  If the layout is enforced, each violation is also recorded as a
     * PathViolationAnnotation.  A folder may be governed by several layouts, so the subject of each annotation
     * names the governance definition (typically a LayoutStandardRule) that requires the layout - this keeps the
     * annotations for different rules apart when the next survey matches them.  The annotations for a nested
     * folder are associated with its FileFolder, which keeps them apart from those of the other folders.
     *
     * @param governedLayout one of the layouts that govern the folder
     * @param layoutSubject the name that identifies the layout in the subject of its annotations
     * @param folderGUID unique identifier of the folder's FileFolder
     * @param directory the folder
     * @param folderPathName path name of the folder
     * @param associatedElementGUID unique identifier of the element the annotations describe (null for the surveyed folder)
     * @param relativePath path of the folder relative to the surveyed folder (null for the surveyed folder)
     * @param actionTargetName name of the action target for each path violation
     * @param layoutAnalysis receives the annotations
     * @throws UserNotAuthorizedException the service was disconnected
     */
    private void validateLayout(GovernedFolderLayout governedLayout,
                                String               layoutSubject,
                                String               folderGUID,
                                File                 directory,
                                String               folderPathName,
                                String               associatedElementGUID,
                                String               relativePath,
                                String               actionTargetName,
                                LayoutAnalysis       layoutAnalysis) throws UserNotAuthorizedException
    {
        final String methodName = "validateLayout";

        logRecord(methodName, SurveyServiceAuditCode.VALIDATING_LAYOUT.getMessageDefinition(surveyActionServiceName,
                                                                                            folderPathName,
                                                                                            governedLayout.specification().getQualifiedName(),
                                                                                            (governedLayout.ruleQualifiedName() == null) ? governedLayout.ruleGUID() : governedLayout.ruleQualifiedName(),
                                                                                            governedLayout.getEffectiveEnforcementMode()));

        LayoutValidation    validation    = new FolderLayoutValidator(governedLayout.specification(), true).validate(directory);
        List<PathViolation> violations    = validation.getViolations();
        int                 maxViolations = this.getMaxPathViolations();

        logRecord(methodName, SurveyServiceAuditCode.LAYOUT_VALIDATED.getMessageDefinition(surveyActionServiceName,
                                                                                           folderPathName,
                                                                                           Long.toString(validation.getCheckedCount()),
                                                                                           Integer.toString(violations.size()),
                                                                                           Integer.toString(validation.getConformanceScore())));

        DirectoryStructureAnnotationProperties structureAnnotation = new DirectoryStructureAnnotationProperties();

        /*
         * The qualified name of an annotation is unique, and the timestamp in it is not enough to keep apart the
         * annotations of several layouts, written in the same millisecond.  So the name includes the
         * subject, and the folder for a nested folder (the subject alone may be repeated by the same rule
         * governing more than one folder).
         */
        setUpAnnotation(structureAnnotation, SurveyFolderAnnotationType.DIRECTORY_LAYOUT_CONFORMANCE, getAnnotationNameQualifier(relativePath, layoutSubject));

        structureAnnotation.setAnnotationSubject(layoutSubject);

        structureAnnotation.setConformanceScore(validation.getConformanceScore());
        structureAnnotation.setConfidence(100);
        structureAnnotation.setExpression(governedLayout.specification().toTemplate());

        StringBuilder jsonProperties = new StringBuilder();

        jsonProperties.append("{\"layoutSpecification\":").append(jsonString(governedLayout.specification().getQualifiedName()));
        jsonProperties.append(",\"rule\":").append(jsonString(governedLayout.ruleQualifiedName()));
        jsonProperties.append(",\"enforcementMode\":").append(jsonString(governedLayout.getEffectiveEnforcementMode()));
        jsonProperties.append(",\"checkedCount\":").append(validation.getCheckedCount());
        jsonProperties.append(",\"uncheckedCount\":").append(validation.getUncheckedCount());
        jsonProperties.append(",\"violationCount\":").append(violations.size());
        jsonProperties.append(",\"violations\":[");

        for (int i = 0; (i < violations.size()) && (i < maxViolations); i++)
        {
            PathViolation violation = violations.get(i);

            if (i > 0)
            {
                jsonProperties.append(",");
            }

            jsonProperties.append("{\"violationType\":").append(jsonString(violation.violationType().name()));
            jsonProperties.append(",\"offendingPath\":").append(jsonString(violation.offendingPath()));
            jsonProperties.append(",\"expectedPattern\":").append(jsonString(violation.expectedPattern()));
            jsonProperties.append(",\"ruleId\":").append(jsonString(violation.ruleId())).append("}");
        }

        jsonProperties.append("]}");

        structureAnnotation.setJsonProperties(jsonProperties.toString());

        Annotation conformanceAnnotation = new Annotation(structureAnnotation);

        conformanceAnnotation.associatedElementGUID = associatedElementGUID;

        layoutAnalysis.profileAnnotations.add(conformanceAnnotation);

        if (! governedLayout.isEnforced())
        {
            return;
        }

        if (violations.size() > maxViolations)
        {
            logRecord(methodName, SurveyServiceAuditCode.PATH_VIOLATIONS_CAPPED.getMessageDefinition(surveyActionServiceName,
                                                                                                     Integer.toString(violations.size()),
                                                                                                     folderPathName,
                                                                                                     Integer.toString(maxViolations)));
        }

        for (int i = 0; (i < violations.size()) && (i < maxViolations); i++)
        {
            PathViolation                     violation     = violations.get(i);
            PathViolationAnnotationProperties pathViolation = new PathViolationAnnotationProperties();
            String                            offendingPath = violation.offendingPath().isEmpty() ? folderPathName : folderPathName + "/" + violation.offendingPath();

            /*
             * The subject is the canonical path name of the offending file or directory, so the same violation
             * found by the next survey updates this annotation.  The offending path of a missing file or directory
             * is the directory where it is missing.  Two files can be missing from the same directory, so the
             * expected pattern is part of the subject of that kind of violation.  A file may have several fields
             * that are missing or not valid, so the description of the field is part of the subject of those.
             * The same path may break more than one rule, so the subject starts with the rule.
             */
            boolean subjectNeedsPattern = (violation.violationType() == PathViolationType.MISSING_REQUIRED) ||
                                          (violation.violationType() == PathViolationType.MISSING_CONTENT_FIELD) ||
                                          (violation.violationType() == PathViolationType.INVALID_CONTENT_VALUE);

            String violationSubject = layoutSubject + "::" + (subjectNeedsPattern ? offendingPath + "::" + violation.expectedPattern() : offendingPath);

            setUpAnnotation(pathViolation,
                            getPathViolationAnnotationType(violation.violationType()),
                            getAnnotationNameQualifier(relativePath, violationSubject));

            pathViolation.setAnnotationSubject(violationSubject);

            pathViolation.setSummary(violation.getDescription());
            pathViolation.setRuleViolated(governedLayout.ruleQualifiedName());
            pathViolation.setOffendingPath(offendingPath);
            pathViolation.setExpectedPattern(violation.expectedPattern());
            pathViolation.setActionSourceName(surveyActionServiceName);
            pathViolation.setActionRequested(violation.violationType().getDisplayName());

            Map<String, String> actionProperties = new HashMap<>();

            actionProperties.put("violationType", violation.violationType().name());
            actionProperties.put("relativePath", violation.offendingPath());
            actionProperties.put("layoutSpecification", governedLayout.specification().getQualifiedName());

            if (violation.ruleId() != null)
            {
                actionProperties.put("ruleId", violation.ruleId());
            }

            pathViolation.setActionProperties(actionProperties);

            /*
             * The governed folder is the element to act on - the offending file or directory may not be catalogued.
             */
            Annotation annotation = new Annotation(pathViolation);

            annotation.associatedElementGUID = associatedElementGUID;
            annotation.actionTargetGUID      = folderGUID;
            annotation.actionTargetName      = actionTargetName;

            layoutAnalysis.actionAnnotations.add(annotation);
        }
    }


    /**
     * Return the name that identifies a layout in the subject of its annotations: the qualified name of the
     * governance definition that requires it (its unique identifier if it has no qualified name).  If the
     * governance definition has more than one layout specification, the qualified name of the specification
     * follows.
     *
     * @param governedLayout the layout
     * @param includeSpecification does the governance definition have more than one layout specification?
     * @return name
     */
    static String getGovernedLayoutSubject(GovernedFolderLayout governedLayout,
                                           boolean              includeSpecification)
    {
        String subject = (governedLayout.ruleQualifiedName() != null) ? governedLayout.ruleQualifiedName() : governedLayout.ruleGUID();

        if (includeSpecification)
        {
            String specificationName = governedLayout.specification().getQualifiedName();

            subject = subject + "::" + ((specificationName != null) ? specificationName : governedLayout.specification().getGUID());
        }

        return subject;
    }


    /**
     * Return the qualifier that makes the qualified name of a layout annotation unique: its subject, preceded by
     * the path of the folder for a nested folder.
     *
     * @param relativePath path of the folder relative to the surveyed folder (null for the surveyed folder)
     * @param subject subject of the annotation
     * @return qualifier
     */
    static String getAnnotationNameQualifier(String relativePath,
                                             String subject)
    {
        return (relativePath == null) ? subject : relativePath + "::" + subject;
    }


    /**
     * Return the annotation type that describes a kind of path violation.
     *
     * @param violationType the kind of path violation
     * @return annotation type
     */
    static SurveyFolderAnnotationType getPathViolationAnnotationType(PathViolationType violationType)
    {
        return switch (violationType)
        {
            case MISSING_REQUIRED     -> SurveyFolderAnnotationType.MISSING_REQUIRED_PATH;
            case UNEXPECTED_FILE      -> SurveyFolderAnnotationType.UNEXPECTED_FILE;
            case UNEXPECTED_DIRECTORY -> SurveyFolderAnnotationType.UNEXPECTED_DIRECTORY;
            case MISNAMED             -> SurveyFolderAnnotationType.MISNAMED_PATH;
            case TOO_MANY             -> SurveyFolderAnnotationType.TOO_MANY_PATH_MATCHES;
            case MISSING_CONTENT_FIELD -> SurveyFolderAnnotationType.MISSING_FILE_FIELD;
            case INVALID_CONTENT_VALUE -> SurveyFolderAnnotationType.INVALID_FILE_FIELD;
            case UNREADABLE_CONTENT    -> SurveyFolderAnnotationType.UNREADABLE_FILE_CONTENT;
        };
    }


    /**
     * Propose a layout for the surveyed folder, which is not governed by a layout.  The proposal is recorded in a
     * DirectoryStructureAnnotation for a steward to review.
     *
     * @param folderPathName path name of the surveyed folder
     * @param layoutAnalysis receives the annotation
     * @throws UserNotAuthorizedException the service was disconnected
     */
    private void proposeLayout(String         folderPathName,
                               LayoutAnalysis layoutAnalysis) throws UserNotAuthorizedException
    {
        final String methodName = "proposeLayout";

        ProposedLayout proposal = new LayoutInference().infer(rootFolder);

        logRecord(methodName, SurveyServiceAuditCode.LAYOUT_PROPOSED.getMessageDefinition(surveyActionServiceName,
                                                                                          folderPathName,
                                                                                          Integer.toString(proposal.getMatchingCount()),
                                                                                          Integer.toString(proposal.getMemberCount()),
                                                                                          Integer.toString(proposal.getHomogeneity()),
                                                                                          Integer.toString(proposal.getConfidence())));

        if (proposal.getLayout().isEmpty())
        {
            return;
        }

        DirectoryStructureAnnotationProperties structureAnnotation = new DirectoryStructureAnnotationProperties();

        setUpAnnotation(structureAnnotation, SurveyFolderAnnotationType.PROPOSED_DIRECTORY_LAYOUT);

        structureAnnotation.setProposedTemplate(proposal.getProposedTemplate());
        structureAnnotation.setHomogeneity(proposal.getHomogeneity());
        structureAnnotation.setConfidence(proposal.getConfidence());

        StringBuilder jsonProperties = new StringBuilder();

        jsonProperties.append("{\"siblingDirectoryCount\":").append(proposal.getMemberCount());
        jsonProperties.append(",\"matchingDirectoryCount\":").append(proposal.getMatchingCount());
        jsonProperties.append(",\"siblingGroups\":[");

        boolean firstGroup = true;

        for (ProposedLayout.SiblingGroup siblingGroup : proposal.getSiblingGroups())
        {
            if (! firstGroup)
            {
                jsonProperties.append(",");
            }

            firstGroup = false;

            jsonProperties.append("{\"pathPattern\":").append(jsonString(siblingGroup.pathPattern()));
            jsonProperties.append(",\"memberCount\":").append(siblingGroup.memberCount());
            jsonProperties.append(",\"matchingCount\":").append(siblingGroup.matchingCount());
            jsonProperties.append(",\"outliers\":[");

            for (int i = 0; i < siblingGroup.outliers().size(); i++)
            {
                if (i > 0)
                {
                    jsonProperties.append(",");
                }

                jsonProperties.append(jsonString(siblingGroup.outliers().get(i)));
            }

            jsonProperties.append("]}");
        }

        jsonProperties.append("]}");

        structureAnnotation.setJsonProperties(jsonProperties.toString());

        layoutAnalysis.profileAnnotations.add(new Annotation(structureAnnotation));
    }


    /**
     * Return the maximum number of path violation annotations to create.
     *
     * @return value of the maxPathViolations request parameter, or the default
     * @throws UserNotAuthorizedException the service was disconnected
     */
    private int getMaxPathViolations() throws UserNotAuthorizedException
    {
        if ((surveyContext.getRequestParameters() != null) &&
            (surveyContext.getRequestParameters().get(FolderRequestParameter.MAX_PATH_VIOLATIONS.getName()) != null))
        {
            try
            {
                int maxPathViolations = Integer.parseInt(surveyContext.getRequestParameters().get(FolderRequestParameter.MAX_PATH_VIOLATIONS.getName()).trim());

                if (maxPathViolations >= 0)
                {
                    return maxPathViolations;
                }
            }
            catch (NumberFormatException notANumber)
            {
                /*
                 * The default is used.
                 */
            }
        }

        return DEFAULT_MAX_PATH_VIOLATIONS;
    }


    /**
     * Write a string as a JSON value.
     *
     * @param value string or null
     * @return quoted and escaped string, or null
     */
    static String jsonString(String value)
    {
        if (value == null)
        {
            return "null";
        }

        StringBuilder json = new StringBuilder("\"");

        for (char character : value.toCharArray())
        {
            switch (character)
            {
                case '"'  -> json.append("\\\"");
                case '\\' -> json.append("\\\\");
                case '\n' -> json.append("\\n");
                case '\r' -> json.append("\\r");
                case '\t' -> json.append("\\t");
                default   ->
                {
                    if (character < 0x20)
                    {
                        json.append(String.format("\\u%04x", (int) character));
                    }
                    else
                    {
                        json.append(character);
                    }
                }
            }
        }

        return json.append("\"").toString();
    }


    /**
     * Return the subject name for the measurements of a folder or file found in the survey: its path relative
     * to the surveyed folder, or null for the surveyed folder itself.
     * <br><br>
     * Every measurement in the survey is attached to the surveyed folder's asset, so without a subject their
     * qualified names differ only by the time they were set up - to the millisecond.  A deep survey sets up
     * the measurements of small or empty folders and files far faster than that, and the second annotation
     * with the same name is refused with OMAG-COMMON-409-001, failing the survey.
     *
     * @param file folder or file found in the survey
     * @return subject name or null
     */
    private String getSubjectName(File file)
    {
        if ((rootFolder == null) || (rootFolder.equals(file)))
        {
            return null;
        }

        return rootFolder.toPath().relativize(file.toPath()).toString().replace(File.separatorChar, '/');
    }


    /**
     * Profile a single folder.
     *
     * @param fileFolder folder to profile
     * @param depth number of levels beneath the surveyed folder
     * @param logFileProgress progressBar
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     * @throws ConnectorCheckedException exception thrown if connector is no longer active
     */
    private FolderProfile profileFolder(File                    fileFolder,
                                        int                     depth,
                                        LogFileProgress         logFileProgress,
                                        boolean                 deepFolderAnalysis,
                                        boolean                 deepFileAnalysis) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException,
                                                                                         ConnectorCheckedException
    {
        FolderProfile folderProfile = new FolderProfile(auditLog,
                                                        this.getCanonicalPathName(fileFolder),
                                                        getSubjectName(fileFolder),
                                                        this,
                                                        surveyActionServiceName,
                                                        surveyContext.getAssetStore());

        /*
         * If nothing beneath this folder has changed since an earlier survey, use the profile from that survey.
         */
        String relativePath      = (getSubjectName(fileFolder) == null) ? "" : getSubjectName(fileFolder);
        String changeFingerprint = (directoryFingerprinter == null) ? null : directoryFingerprinter.getFingerprint(relativePath);

        if (changeFingerprint != null)
        {
            checkedDirectoryCount++;

            FolderProfileCache previousProfile = skipUnchanged ? previousProfiles.get(relativePath + "|" + changeFingerprint) : null;

            if (previousProfile != null)
            {
                folderProfile.setCache(previousProfile);

                unchangedDirectoryCount++;
                unchangedFileCount = unchangedFileCount + folderProfile.fileCount;

                this.recordChangeFingerprint(relativePath, changeFingerprint, folderProfile);

                /*
                 * The directories beneath this one are unchanged too.  Their fingerprints from the earlier
                 * survey are reported again, so that two surveys of an unchanged folder report the same
                 * annotations.
                 */
                String nestedPrefix = relativePath.isEmpty() ? "" : relativePath + "/";

                for (Map.Entry<String, String> nestedFingerprint : new TreeMap<>(directoryFingerprinter.getFingerprints()).entrySet())
                {
                    if ((! nestedFingerprint.getKey().equals(relativePath)) && (nestedFingerprint.getKey().startsWith(nestedPrefix)))
                    {
                        FingerprintAnnotationProperties previousFingerprint = previousFingerprints.get(nestedFingerprint.getKey() + "|" + nestedFingerprint.getValue());

                        if (previousFingerprint != null)
                        {
                            fingerprintAnnotations.add(new Annotation(previousFingerprint));
                        }
                    }
                }

                return folderProfile;
            }
        }

        /*
         * Files in this folder that together form a compound asset are reported once, as a group.
         */
        Set<File> groupedFiles = new HashSet<>();

        if (compoundAssetDetector != null)
        {
            for (CompoundAsset compoundAsset : compoundAssetDetector.matchSiblingFiles(fileFolder))
            {
                folderProfile.addCompoundAsset(compoundAsset, getSubjectName(compoundAsset.getLocation()));
                groupedFiles.addAll(compoundAsset.getMemberFiles());
                logFileProgress.logFilesProcessed();
            }
        }

        if (fileFolder.listFiles() != null)
        {
            for (File nestedFile : Objects.requireNonNull(fileFolder.listFiles()))
            {
                if (groupedFiles.contains(nestedFile))
                {
                    continue;
                }

                if (nestedFile.isDirectory())
                {
                    folderProfile.folderCount++;
                    logFileProgress.logFilesProcessed();

                    CompoundAsset compoundAsset = (compoundAssetDetector == null) ? null : compoundAssetDetector.matchDirectory(nestedFile);

                    if (compoundAsset != null)
                    {
                        /*
                         * The directory is a single data set.  The files inside it are counted, but the survey
                         * goes no further into it.
                         */
                        folderProfile.addCompoundAsset(compoundAsset, getSubjectName(nestedFile));
                    }
                    else if (!FileUtils.isSymlink(nestedFile))
                    {
                        FolderProfile nestedFolderProfile = profileFolder(nestedFile,
                                                                          depth + 1,
                                                                          logFileProgress,
                                                                          deepFolderAnalysis,
                                                                          deepFileAnalysis);

                        if (deepFolderAnalysis)
                        {
                            folderProfile.saveAnnotation(nestedFolderProfile.getFolderAnnotation());
                        }

                        folderProfile.addNestedProfile(nestedFolderProfile);
                    }
                }
                else if (nestedFile.isFile())
                {
                    try
                    {
                        FileClassification fileClassification = fileClassifier.classifyFile(nestedFile);

                        if (deepFileAnalysis)
                        {
                            FileStatsExtractor fileStatsExtractor = new FileStatsExtractor(nestedFile,
                                                                                           fileClassifier,
                                                                                           this,
                                                                                           getSubjectName(nestedFile));

                            folderProfile.saveAnnotation(new Annotation(fileStatsExtractor.getAnnotation()));
                        }

                        folderProfile.fileCount++;
                        logFileProgress.logFilesProcessed();

                        folderProfile.totalSize = folderProfile.totalSize + fileClassification.getFileSize();

                        if ((fileClassification.getFileType() == null) ||
                             fileClassification.getAssetTypeName() == null ||
                             fileClassification.getDeployedImplementationType() == null)
                        {
                            folderProfile.missingReferenceData.add(fileClassification.getFileName() + "," +
                                                                           fileClassification.getFileExtension() + "," +
                                                                           fileClassification.getCanonicalPathName() + "," +
                                                                           fileClassification.getFileType() + "," +
                                                                           fileClassification.getAssetTypeName() + "," +
                                                                           fileClassification.getDeployedImplementationType() + "," +
                                                                           fileClassification.getEncoding());
                        }

                        if ((folderProfile.lastFileCreationTime == null) || ((fileClassification.getCreationTime() != null) &&
                                (folderProfile.lastFileCreationTime.before(fileClassification.getCreationTime()))))
                        {
                            folderProfile.lastFileCreationTime = fileClassification.getCreationTime();
                        }

                        if ((folderProfile.lastFileModificationTime == null) || ((fileClassification.getLastModifiedTime() != null) &&
                                (folderProfile.lastFileModificationTime.before(fileClassification.getLastModifiedTime()))))
                        {
                            folderProfile.lastFileModificationTime = fileClassification.getLastModifiedTime();
                        }

                        folderProfile.oldestFileModificationTime = earliest(folderProfile.oldestFileModificationTime,
                                                                            fileClassification.getLastModifiedTime());

                        updateValueCount(folderProfile.fileExtensionCounts, fileClassification.getFileExtension());
                        updateValueCount(folderProfile.fileNameCounts, fileClassification.getFileName());
                        updateValueCount(folderProfile.fileTypeCounts, fileClassification.getFileType());
                        updateValueCount(folderProfile.deployedImplementationTypeCounts, fileClassification.getDeployedImplementationType());
                        updateValueCount(folderProfile.assetTypeCounts, fileClassification.getAssetTypeName());

                        if (fileClassification.isCanRead())
                        {
                            folderProfile.canReadCount++;
                        }

                        if (fileClassification.isCanWrite())
                        {
                            folderProfile.canWriteCount++;
                        }

                        if (fileClassification.isCanExecute())
                        {
                            folderProfile.canExecuteCount++;
                        }

                        if (fileClassification.isSymLink())
                        {
                            folderProfile.isSymLink++;
                        }

                        if (fileClassification.isHidden())
                        {
                            folderProfile.isHidden++;
                        }
                    }
                    catch (IOException invalidFile)
                    {
                        final String methodName = "Profile Folder";

                        logExceptionRecord(methodName, SurveyServiceAuditCode.FILE_IO_ERROR.getMessageDefinition(methodName,
                                                                                                                 nestedFile.getPath(),
                                                                                                                 invalidFile.getMessage()),
                                           invalidFile);

                        folderProfile.saveInaccessibleFile(this.getCanonicalPathName(nestedFile),
                                                           invalidFile.getClass().getName(),
                                                           invalidFile.getMessage());
                    }
                }
            }
        }

        if (changeFingerprint != null)
        {
            this.recordChangeFingerprint(relativePath, changeFingerprint, folderProfile);
        }

        return folderProfile;
    }


    /**
     * FolderProfile gathers information about a directory and its subdirectories.
     */
    private class FolderProfile
    {
        private final AuditLog auditLog;
        private final String   pathName;
        private final String   subjectName;
        private final SurveyActionServiceConnector surveyActionServiceConnector;
        private final String                       surveyActionServiceName;
        private final SurveyAssetStore             surveyAssetStore;

        private long fileCount       = 0L;
        private long folderCount     = 0L;
        private long canReadCount    = 0L;
        private long canWriteCount   = 0L;
        private long canExecuteCount = 0L;
        private long isSymLink       = 0L;
        private long isHidden        = 0L;

        private double totalSize     = 0D;

        private Date lastFileCreationTime     = null;
        private Date lastFileModificationTime = null;
        private Date oldestFileModificationTime = null;

        /*
         * The latest file access time is deliberately not tracked: reading a file changes it, so it would make
         * every survey of an unchanged folder look different.
         */

        private final Map<String, Integer>     fileExtensionCounts              = new HashMap<>();
        private final Map<String, Integer>     fileTypeCounts                   = new HashMap<>();
        private final Map<String, Integer>     fileNameCounts                   = new HashMap<>();
        private final Map<String, Integer>     assetTypeCounts                  = new HashMap<>();
        private final Map<String, Integer>     deployedImplementationTypeCounts = new HashMap<>();
        private final List<String>             missingReferenceData             = new ArrayList<>();
        private final List<FolderProfileCache.CompoundAssetSummary> compoundAssets = new ArrayList<>();
        private long                           compoundAssetFileCount           = 0L;
        private final List<InaccessibleFile>   inaccessibleFiles                = new ArrayList<>();

        private final List<Annotation> savedAnnotations = new ArrayList<>();


        /**
         * Set up the folder profile.
         *
         * @param auditLog logging destination
         * @param pathName folder name
         * @param subjectName folder's path relative to the surveyed folder, or null for the surveyed folder
         * @param surveyActionServiceConnector this connector
         * @param surveyActionServiceName connector's name
         * @param surveyAssetStore asset store
         */
        public FolderProfile(AuditLog                     auditLog,
                             String                       pathName,
                             String                       subjectName,
                             SurveyActionServiceConnector surveyActionServiceConnector,
                             String                       surveyActionServiceName,
                             SurveyAssetStore             surveyAssetStore)
        {
            this.auditLog                     = auditLog;
            this.pathName                     = pathName;
            this.subjectName                  = subjectName;
            this.surveyActionServiceConnector = surveyActionServiceConnector;
            this.surveyActionServiceName      = surveyActionServiceName;
            this.surveyAssetStore             = surveyAssetStore;
        }


        /**
         * Capture details of inaccessible files.
         *
         * @param fileName name of the file
         * @param exceptionClassName exception when accessing its basic attributes
         * @param exceptionMessage message from exception
         */
        public void saveInaccessibleFile(String fileName,
                                         String exceptionClassName,
                                         String exceptionMessage)
        {
            InaccessibleFile  inaccessibleFile = new InaccessibleFile();

            inaccessibleFile.fileName = fileName;
            inaccessibleFile.exceptionClassName = exceptionClassName;
            inaccessibleFile.exceptionMessage = exceptionMessage;

            inaccessibleFiles.add(inaccessibleFile);
        }


        /**
         * Add a compound asset to the profile.  The files inside it are added to the counts of files and
         * directories, and to the total size, but they are not classified.
         *
         * @param compoundAsset the compound asset
         * @param compoundAssetPath its path relative to the surveyed folder
         */
        public void addCompoundAsset(CompoundAsset compoundAsset,
                                     String        compoundAssetPath)
        {
            FolderProfileCache.CompoundAssetSummary summary = new FolderProfileCache.CompoundAssetSummary();

            summary.relativePath               = compoundAssetPath;
            summary.ruleName                   = compoundAsset.getRule().getName();
            summary.ruleDisplayName            = compoundAsset.getRule().getDisplayName();
            summary.ruleType                   = compoundAsset.getRule().getRuleType().getName();
            summary.deployedImplementationType = compoundAsset.getRule().getDeployedImplementationType();
            summary.foldEvidence               = compoundAsset.getEvidence();
            summary.directory                  = compoundAsset.isDirectory();
            summary.fileCount                  = compoundAsset.getFileCount();
            summary.directoryCount             = compoundAsset.getDirectoryCount();
            summary.totalFileSize              = compoundAsset.getTotalSize();
            summary.fileExtensionCounts        = new TreeMap<>(compoundAsset.getFileExtensionCounts());

            if (compoundAsset.getLastModifiedTime() != null)
            {
                summary.lastFileModificationTime = compoundAsset.getLastModifiedTime().getTime();
            }

            if (compoundAsset.getOldestModifiedTime() != null)
            {
                summary.oldestFileModificationTime = compoundAsset.getOldestModifiedTime().getTime();
            }

            if (compoundAsset.getMemberFiles() != null)
            {
                summary.memberFiles = new ArrayList<>();

                for (File memberFile : compoundAsset.getMemberFiles())
                {
                    summary.memberFiles.add(memberFile.getName());
                }
            }

            compoundAssets.add(summary);

            fileCount              = fileCount + summary.fileCount;
            compoundAssetFileCount = compoundAssetFileCount + summary.fileCount;
            folderCount            = folderCount + summary.directoryCount;
            totalSize              = totalSize + summary.totalFileSize;

            if ((compoundAsset.getLastModifiedTime() != null) &&
                ((lastFileModificationTime == null) || (lastFileModificationTime.before(compoundAsset.getLastModifiedTime()))))
            {
                lastFileModificationTime = compoundAsset.getLastModifiedTime();
            }

            oldestFileModificationTime = earliest(oldestFileModificationTime, compoundAsset.getOldestModifiedTime());

            /*
             * This is what the compound asset is catalogued as.
             */
            updateValueCount(assetTypeCounts, OpenMetadataType.DATA_FILE_COLLECTION.typeName);

            if (summary.deployedImplementationType != null)
            {
                updateValueCount(deployedImplementationTypeCounts, summary.deployedImplementationType);
            }
        }


        /**
         * Return the annotation that describes a compound asset: the rule that recognized it, what the rule
         * found and a summary of the files inside it.
         *
         * @param summary description of the compound asset
         * @return annotation
         * @throws PropertyServerException    problem writing the JSON properties
         * @throws UserNotAuthorizedException the service was disconnected
         */
        private Annotation getCompoundAssetAnnotation(FolderProfileCache.CompoundAssetSummary summary) throws PropertyServerException,
                                                                                                              UserNotAuthorizedException
        {
            ResourceMeasureAnnotationProperties compoundAssetProperties = new ResourceMeasureAnnotationProperties();

            setUpAnnotation(compoundAssetProperties, SurveyFolderAnnotationType.COMPOUND_ASSET, summary.relativePath);

            Map<String, String> resourceProperties = new HashMap<>();

            resourceProperties.put(RELATIVE_PATH_PROPERTY, summary.relativePath);
            resourceProperties.put("compoundAssetRule", summary.ruleName);
            resourceProperties.put("ruleType", summary.ruleType);
            resourceProperties.put("foldEvidence", summary.foldEvidence);
            resourceProperties.put(FileDirectoryMetric.FILE_COUNT.getDisplayName(), Long.toString(summary.fileCount));
            resourceProperties.put(FileDirectoryMetric.SUB_DIRECTORY_COUNT.getDisplayName(), Long.toString(summary.directoryCount));
            resourceProperties.put(FileDirectoryMetric.TOTAL_FILE_SIZE.getDisplayName(), Long.toString(summary.totalFileSize));

            if (summary.deployedImplementationType != null)
            {
                resourceProperties.put(OpenMetadataProperty.DEPLOYED_IMPLEMENTATION_TYPE.name, summary.deployedImplementationType);
            }

            if (summary.lastFileModificationTime != null)
            {
                resourceProperties.put(FileDirectoryMetric.LAST_FILE_MODIFIED_TIME.getDisplayName(), new Date(summary.lastFileModificationTime).toString());
            }

            if (summary.oldestFileModificationTime != null)
            {
                resourceProperties.put(FileDirectoryMetric.OLDEST_FILE_MODIFIED_TIME.getDisplayName(), new Date(summary.oldestFileModificationTime).toString());
            }

            /*
             * The modification times are either both measured or both missing.  When they are missing the dormancy of the
             * compound asset is explicitly not established - no substitute value (such as zero or the survey time) is reported.
             */
            resourceProperties.put(FileDirectoryMetric.DORMANCY_EVIDENCE.getDisplayName(),
                                   DormancyEvidence.getEvidence(summary.lastFileModificationTime, summary.oldestFileModificationTime));

            compoundAssetProperties.setResourceProperties(resourceProperties);
            compoundAssetProperties.setJsonProperties(surveyActionServiceConnector.getJSONProperties(summary));

            return new Annotation(compoundAssetProperties);
        }


        /**
         * Return the annotations that report what a compound asset says about itself.  The manifest and
         * header files inside it are read by the format extractors: for a directory, the files in it and
         * in the two levels of directory beneath it; for a group of sibling files, the files in the group.
         * The files are read each time the survey runs, whether or not the directory has changed, so that
         * the survey of an unchanged directory reports the same annotations.
         *
         * @param summary description of the compound asset
         * @return annotations - none if the compound asset has no file that an extractor recognizes
         * @throws PropertyServerException    problem writing the JSON properties
         * @throws UserNotAuthorizedException the service was disconnected
         */
        private List<Annotation> getFormatAnnotations(FolderProfileCache.CompoundAssetSummary summary) throws PropertyServerException,
                                                                                                              UserNotAuthorizedException
        {
            List<Annotation> formatAnnotations = new ArrayList<>();

            if ((rootFolder == null) || (summary.relativePath == null))
            {
                return formatAnnotations;
            }

            File       location = new File(rootFolder, summary.relativePath.replace('/', File.separatorChar));
            List<File> formatFiles;

            if (summary.directory)
            {
                formatFiles = FormatExtractors.findFiles(location, MAX_FORMAT_FILE_DEPTH, MAX_FORMAT_FILES_PER_COMPOUND_ASSET);
            }
            else
            {
                formatFiles = new ArrayList<>();

                if (summary.memberFiles != null)
                {
                    List<String> memberFileNames = new ArrayList<>(summary.memberFiles);

                    Collections.sort(memberFileNames);

                    for (String memberFileName : memberFileNames)
                    {
                        File memberFile = new File(location.getParentFile(), memberFileName);

                        if ((formatFiles.size() < MAX_FORMAT_FILES_PER_COMPOUND_ASSET) && (FormatExtractors.accepts(memberFile)))
                        {
                            formatFiles.add(memberFile);
                        }
                    }
                }
            }

            for (File formatFile : formatFiles)
            {
                FormatMetadata formatMetadata = FormatExtractors.extract(formatFile, formatByteBudget);

                if (formatMetadata == null)
                {
                    continue;
                }

                Map<String, String> resourceProperties = new HashMap<>();

                resourceProperties.put(RELATIVE_PATH_PROPERTY, summary.relativePath);
                resourceProperties.put("compoundAssetRule", summary.ruleName);

                for (AnnotationProperties annotationProperties : FormatAnnotationBuilder.getAnnotations(surveyActionServiceConnector,
                                                                                                        formatMetadata,
                                                                                                        getCanonicalPathName(formatFile),
                                                                                                        getSubjectName(formatFile),
                                                                                                        resourceProperties,
                                                                                                        SurveyFolderAnnotationType.FORMAT_METADATA,
                                                                                                        SurveyFolderAnnotationType.DECLARED_SCHEMA))
                {
                    formatAnnotations.add(new Annotation(annotationProperties));
                }
            }

            return formatAnnotations;
        }


        /**
         * Return this profile in the form that is stored with the change fingerprint of the folder.
         *
         * @param relativePath path of the folder relative to the surveyed folder
         * @return profile cache
         */
        public FolderProfileCache getCache(String relativePath)
        {
            FolderProfileCache cache = new FolderProfileCache();

            cache.options                          = profileOptions;
            cache.relativePath                     = relativePath;
            cache.fileCount                        = fileCount;
            cache.folderCount                      = folderCount;
            cache.canReadCount                     = canReadCount;
            cache.canWriteCount                    = canWriteCount;
            cache.canExecuteCount                  = canExecuteCount;
            cache.symLinkCount                     = isSymLink;
            cache.hiddenCount                      = isHidden;
            cache.compoundAssetFileCount           = compoundAssetFileCount;
            cache.totalSize                        = totalSize;
            cache.lastFileCreationTime             = (lastFileCreationTime == null) ? null : lastFileCreationTime.getTime();
            cache.lastFileModificationTime         = (lastFileModificationTime == null) ? null : lastFileModificationTime.getTime();
            cache.oldestFileModificationTime       = (oldestFileModificationTime == null) ? null : oldestFileModificationTime.getTime();
            cache.fileExtensionCounts              = FolderProfileCache.toCachedCounts(fileExtensionCounts);
            cache.fileTypeCounts                   = FolderProfileCache.toCachedCounts(fileTypeCounts);
            cache.fileNameCounts                   = FolderProfileCache.toCachedCounts(fileNameCounts);
            cache.assetTypeCounts                  = FolderProfileCache.toCachedCounts(assetTypeCounts);
            cache.deployedImplementationTypeCounts = FolderProfileCache.toCachedCounts(deployedImplementationTypeCounts);
            cache.missingReferenceData             = new ArrayList<>(missingReferenceData);
            cache.compoundAssets                   = new ArrayList<>(compoundAssets);

            return cache;
        }


        /**
         * Fill this profile from the profile stored with the change fingerprint of the folder by an earlier survey.
         *
         * @param cache profile cache
         */
        public void setCache(FolderProfileCache cache)
        {
            fileCount                = cache.fileCount;
            folderCount              = cache.folderCount;
            canReadCount             = cache.canReadCount;
            canWriteCount            = cache.canWriteCount;
            canExecuteCount          = cache.canExecuteCount;
            isSymLink                = cache.symLinkCount;
            isHidden                 = cache.hiddenCount;
            compoundAssetFileCount   = cache.compoundAssetFileCount;
            totalSize                = cache.totalSize;
            lastFileCreationTime     = (cache.lastFileCreationTime == null) ? null : new Date(cache.lastFileCreationTime);
            lastFileModificationTime = (cache.lastFileModificationTime == null) ? null : new Date(cache.lastFileModificationTime);
            oldestFileModificationTime = (cache.oldestFileModificationTime == null) ? null : new Date(cache.oldestFileModificationTime);

            FolderProfileCache.fromCachedCounts(cache.fileExtensionCounts, fileExtensionCounts);
            FolderProfileCache.fromCachedCounts(cache.fileTypeCounts, fileTypeCounts);
            FolderProfileCache.fromCachedCounts(cache.fileNameCounts, fileNameCounts);
            FolderProfileCache.fromCachedCounts(cache.assetTypeCounts, assetTypeCounts);
            FolderProfileCache.fromCachedCounts(cache.deployedImplementationTypeCounts, deployedImplementationTypeCounts);

            if (cache.missingReferenceData != null)
            {
                missingReferenceData.addAll(cache.missingReferenceData);
            }

            if (cache.compoundAssets != null)
            {
                compoundAssets.addAll(cache.compoundAssets);
            }
        }


        /**
         * Save an annotation that is part of the folder profile.
         *
         * @param annotation annotation to save
         */
        public void saveAnnotation(Annotation annotation)
        {
            savedAnnotations.add(annotation);
        }


        /**
         * Create the summary stats for this folder.
         *
         * @return annotation
         * @throws PropertyServerException    problem connecting to the open metadata repositories
         * @throws UserNotAuthorizedException insufficient access
         */
        public Annotation getFolderAnnotation() throws PropertyServerException, UserNotAuthorizedException
        {
            ResourceMeasureAnnotationProperties resourceMeasureAnnotationProperties = new ResourceMeasureAnnotationProperties();

            setUpAnnotation(resourceMeasureAnnotationProperties, SurveyFolderAnnotationType.MEASUREMENTS, subjectName);

            /*
             * The measurements of the surveyed folder and of each nested folder are all attached to the surveyed
             * folder, so the subject is the path of the folder measured: relative to the surveyed folder for a
             * nested folder, or the path name of the surveyed folder itself.
             */
            resourceMeasureAnnotationProperties.setAnnotationSubject((subjectName == null) ? pathName : subjectName);

            Map<String, String> fileCountProperties = new HashMap<>();
            fileCountProperties.put(FileDirectoryMetric.FILE_COUNT.getDisplayName(), Long.toString(fileCount));
            fileCountProperties.put(FileDirectoryMetric.TOTAL_FILE_SIZE.getDisplayName(), Double.toString(totalSize));
            fileCountProperties.put(FileDirectoryMetric.SUB_DIRECTORY_COUNT.getDisplayName(), Long.toString(folderCount));
            fileCountProperties.put(FileDirectoryMetric.READABLE_FILE_COUNT.getDisplayName(), Long.toString(canReadCount));
            fileCountProperties.put(FileDirectoryMetric.WRITEABLE_FILE_COUNT.getDisplayName(), Long.toString(canWriteCount));
            fileCountProperties.put(FileDirectoryMetric.EXECUTABLE_FILE_COUNT.getDisplayName(), Long.toString(canExecuteCount));
            fileCountProperties.put(FileDirectoryMetric.SYM_LINK_COUNT.getDisplayName(), Long.toString(isSymLink));
            fileCountProperties.put(FileDirectoryMetric.HIDDEN_FILE_COUNT.getDisplayName(), Long.toString(isHidden));
            fileCountProperties.put(FileDirectoryMetric.FILE_NAME_COUNT.getDisplayName(), Integer.toString(fileNameCounts.size()));
            fileCountProperties.put(FileDirectoryMetric.FILE_EXTENSION_COUNT.getDisplayName(), Integer.toString(fileExtensionCounts.size()));
            fileCountProperties.put(FileDirectoryMetric.FILE_TYPE_COUNT.getDisplayName(), Integer.toString(fileTypeCounts.size()));
            fileCountProperties.put(FileDirectoryMetric.ASSET_TYPE_COUNT.getDisplayName(), Integer.toString(assetTypeCounts.size()));
            fileCountProperties.put(FileDirectoryMetric.DEPLOYED_IMPL_TYPE_COUNT.getDisplayName(), Integer.toString(deployedImplementationTypeCounts.size()));
            fileCountProperties.put(FileDirectoryMetric.UNCLASSIFIED_FILE_COUNT.getDisplayName(), Integer.toString(missingReferenceData.size()));
            fileCountProperties.put(FileDirectoryMetric.INACCESSIBLE_FILE_COUNT.getDisplayName(), Integer.toString(inaccessibleFiles.size()));
            if (! compoundAssets.isEmpty())
            {
                fileCountProperties.put(COMPOUND_ASSET_COUNT_PROPERTY, Integer.toString(compoundAssets.size()));
                fileCountProperties.put(COMPOUND_ASSET_FILE_COUNT_PROPERTY, Long.toString(compoundAssetFileCount));
            }
            if (lastFileCreationTime != null)
            {
                fileCountProperties.put(FileDirectoryMetric.LAST_FILE_CREATION_TIME.getDisplayName(), lastFileCreationTime.toString());
            }
            if (lastFileModificationTime != null)
            {
                fileCountProperties.put(FileDirectoryMetric.LAST_FILE_MODIFIED_TIME.getDisplayName(), lastFileModificationTime.toString());
            }
            if (oldestFileModificationTime != null)
            {
                fileCountProperties.put(FileDirectoryMetric.OLDEST_FILE_MODIFIED_TIME.getDisplayName(), oldestFileModificationTime.toString());
            }

            /*
             * Dormancy is judged from the modification times of the files.  If the file system did not supply them
             * (or there are no files) the dormancy is explicitly not established rather than reported as a
             * substitute value such as zero or the time of the survey.
             */
            String dormancyEvidence = DormancyEvidence.getEvidence(lastFileModificationTime, oldestFileModificationTime);

            fileCountProperties.put(FileDirectoryMetric.DORMANCY_EVIDENCE.getDisplayName(), dormancyEvidence);

            resourceMeasureAnnotationProperties.setResourceProperties(fileCountProperties);

            FileDirectoryMeasurement fileDirectoryMeasurement = new FileDirectoryMeasurement();

            fileDirectoryMeasurement.setDirectoryName(pathName);
            fileDirectoryMeasurement.setFileCount(fileCount);
            fileDirectoryMeasurement.setTotalFileSize(totalSize);
            fileDirectoryMeasurement.setSubDirectoryCount(folderCount);
            fileDirectoryMeasurement.setReadableFileCount(canReadCount);
            fileDirectoryMeasurement.setWriteableFileCount(canWriteCount);
            fileDirectoryMeasurement.setExecutableFileCount(canExecuteCount);
            fileDirectoryMeasurement.setSymLinkFileCount(isSymLink);
            fileDirectoryMeasurement.setHiddenFileCount(isHidden);
            fileDirectoryMeasurement.setFileNameCount(fileNameCounts.size());
            fileDirectoryMeasurement.setFileExtensionCount(fileExtensionCounts.size());
            fileDirectoryMeasurement.setFileTypeCount(fileTypeCounts.size());
            fileDirectoryMeasurement.setAssetTypeCount(assetTypeCounts.size());
            fileDirectoryMeasurement.setDeployedImplementationTypeCount(deployedImplementationTypeCounts.size());
            fileDirectoryMeasurement.setUnclassifiedFileCount(missingReferenceData.size());
            fileDirectoryMeasurement.setInaccessibleFileCount(inaccessibleFiles.size());
            fileDirectoryMeasurement.setLastFileCreationTime(lastFileCreationTime);
            fileDirectoryMeasurement.setLastFileModificationTime(lastFileModificationTime);
            fileDirectoryMeasurement.setOldestFileModificationTime(oldestFileModificationTime);
            fileDirectoryMeasurement.setDormancyEvidence(dormancyEvidence);

            resourceMeasureAnnotationProperties.setJsonProperties(surveyActionServiceConnector.getJSONProperties(fileDirectoryMeasurement));

            return new Annotation(resourceMeasureAnnotationProperties);
        }


        /**
         * Add the counts from a nested folder to the counts of this folder.  A value found in both folders
         * is counted in both.
         *
         * @param counts counts for this folder
         * @param nestedCounts counts from the nested folder
         */
        private void mergeCounts(Map<String, Integer> counts,
                                 Map<String, Integer> nestedCounts)
        {
            for (String value : nestedCounts.keySet())
            {
                counts.merge(value, nestedCounts.get(value), Integer::sum);
            }
        }


        /**
         * Incorporate the stats from the nested directory into the parent directory
         *
         * @param nestedFolderProfile nested profile
         */
        public void addNestedProfile(FolderProfile nestedFolderProfile)
        {
            fileCount       = fileCount + nestedFolderProfile.fileCount;
            folderCount     = folderCount + nestedFolderProfile.folderCount;
            canReadCount    = canReadCount + nestedFolderProfile.canReadCount;
            canWriteCount   = canWriteCount + nestedFolderProfile.canWriteCount;
            canExecuteCount = canExecuteCount + nestedFolderProfile.canExecuteCount;
            isSymLink       = isSymLink + nestedFolderProfile.isSymLink;
            isHidden        = isHidden + nestedFolderProfile.isHidden;
            totalSize       = totalSize + nestedFolderProfile.totalSize;

            if ((lastFileCreationTime == null) || ((nestedFolderProfile.lastFileCreationTime != null) &&
                    (lastFileCreationTime.before(nestedFolderProfile.lastFileCreationTime))))
            {
                lastFileCreationTime = nestedFolderProfile.lastFileCreationTime;
            }

            if ((lastFileModificationTime == null) || ((nestedFolderProfile.lastFileModificationTime != null) &&
                    (lastFileModificationTime.before(nestedFolderProfile.lastFileModificationTime))))
            {
                lastFileModificationTime = nestedFolderProfile.lastFileModificationTime;
            }

            oldestFileModificationTime = earliest(oldestFileModificationTime, nestedFolderProfile.oldestFileModificationTime);

            mergeCounts(fileExtensionCounts, nestedFolderProfile.fileExtensionCounts);
            mergeCounts(fileTypeCounts, nestedFolderProfile.fileTypeCounts);
            mergeCounts(fileNameCounts, nestedFolderProfile.fileNameCounts);
            mergeCounts(assetTypeCounts, nestedFolderProfile.assetTypeCounts);
            mergeCounts(deployedImplementationTypeCounts, nestedFolderProfile.deployedImplementationTypeCounts);
            missingReferenceData.addAll(nestedFolderProfile.missingReferenceData);
            compoundAssets.addAll(nestedFolderProfile.compoundAssets);
            compoundAssetFileCount = compoundAssetFileCount + nestedFolderProfile.compoundAssetFileCount;
            inaccessibleFiles.addAll(nestedFolderProfile.inaccessibleFiles);
            savedAnnotations.addAll(nestedFolderProfile.savedAnnotations);
        }


        /**
         * Return the annotations for the Profiling Associated Resources analysis step: the profiles of the
         * files found, the measurements of this folder and the annotations saved from the deeper analysis of
         * nested folders and files (if requested).
         *
         * @return list of annotations
         * @throws PropertyServerException    problem connecting to the open metadata repositories
         * @throws UserNotAuthorizedException insufficient access
         */
        public List<Annotation> getProfileAnnotations() throws PropertyServerException,
                                                               UserNotAuthorizedException
        {
            List<Annotation> newAnnotations = new ArrayList<>();
            ResourceProfileAnnotationProperties dataProfile = new ResourceProfileAnnotationProperties();

            /*
             * The profiles describe the surveyed folder, so its path name is their subject.
             */
            setUpAnnotation(dataProfile, SurveyFolderAnnotationType.PROFILE_FILE_EXTENSIONS);
            dataProfile.setAnnotationSubject(pathName);
            dataProfile.setValueCount(fileExtensionCounts);
            newAnnotations.add(new Annotation(dataProfile));

            dataProfile = new ResourceProfileAnnotationProperties();

            setUpAnnotation(dataProfile, SurveyFolderAnnotationType.PROFILE_FILE_TYPES);
            dataProfile.setAnnotationSubject(pathName);
            dataProfile.setValueCount(fileTypeCounts);
            newAnnotations.add(new Annotation(dataProfile));

            dataProfile = new ResourceProfileAnnotationProperties();

            setUpAnnotation(dataProfile, SurveyFolderAnnotationType.PROFILE_ASSET_TYPES);
            dataProfile.setAnnotationSubject(pathName);
            dataProfile.setValueCount(assetTypeCounts);
            newAnnotations.add(new Annotation(dataProfile));

            dataProfile = new ResourceProfileAnnotationProperties();

            setUpAnnotation(dataProfile, SurveyFolderAnnotationType.PROFILE_DEP_IMPL_TYPES);
            dataProfile.setAnnotationSubject(pathName);
            dataProfile.setValueCount(deployedImplementationTypeCounts);
            newAnnotations.add(new Annotation(dataProfile));

            newAnnotations.add(getFolderAnnotation());

            /*
             * One annotation for each compound asset.
             */
            for (FolderProfileCache.CompoundAssetSummary compoundAsset : compoundAssets)
            {
                newAnnotations.add(getCompoundAssetAnnotation(compoundAsset));

                if (formatExtraction)
                {
                    newAnnotations.addAll(getFormatAnnotations(compoundAsset));
                }
            }

            /*
             * The measurements of nested folders and files, gathered when the analysis level asks for them.
             */
            newAnnotations.addAll(savedAnnotations);

            return newAnnotations;
        }


        /**
         * Return the annotations for the Produce Actions analysis step: requests for action that list the
         * files that could not be classified from the reference data, or could not be accessed.  The lists are
         * written to CSV files that are catalogued as the action targets of the requests.
         *
         * @param surveyReportGUID unique identifier of the survey report
         * @return list of annotations
         * @throws InvalidParameterException problem creating CSV file asset
         * @throws PropertyServerException repository problem creating CSV file asset
         * @throws UserNotAuthorizedException authorization problem creating CSV file asset
         * @throws IOException problem writing file
         * @throws ConnectorCheckedException exception thrown if connector is no longer active
         */
        public List<Annotation> getActionAnnotations(String surveyReportGUID) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException,
                                                                                     IOException,
                                                                                     ConnectorCheckedException
        {
            List<Annotation> newAnnotations = new ArrayList<>();

            if (! missingReferenceData.isEmpty())
            {
                RequestForActionProperties requestForActionAnnotation = new RequestForActionProperties();

                setUpAnnotation(requestForActionAnnotation, SurveyFolderAnnotationType.MISSING_REF_DATA);

                /*
                 * The files to act on are beneath the surveyed folder.  The CSV file that lists them is new for
                 * each survey report, so it is not the subject: that would stop the annotation being reused.
                 */
                requestForActionAnnotation.setAnnotationSubject(pathName);

                Annotation annotation = new Annotation(requestForActionAnnotation);
                annotation.actionTargetGUID = setUpMissingRefDateExternalLogFile(surveyReportGUID, missingReferenceData);
                newAnnotations.add(annotation);
            }

            if (! inaccessibleFiles.isEmpty())
            {
                RequestForActionProperties requestForActionAnnotation = new RequestForActionProperties();

                setUpAnnotation(requestForActionAnnotation, SurveyFolderAnnotationType.INACCESSIBLE_FILES);
                requestForActionAnnotation.setAnnotationSubject(pathName);
                Annotation annotation = new Annotation(requestForActionAnnotation);
                annotation.actionTargetGUID = setUpInaccessibleFilesExternalLogFile(surveyReportGUID, inaccessibleFiles);
                newAnnotations.add(annotation);
            }

            return newAnnotations;
        }


        /**
         * Return the annotations for the Produce Inventory analysis step: the counts of each file name, written
         * to an external log file.
         *
         * @param surveyReportGUID unique identifier of the survey report
         * @return list of annotations
         * @throws InvalidParameterException problem creating the log file asset
         * @throws PropertyServerException repository problem creating the log file asset
         * @throws UserNotAuthorizedException authorization problem creating the log file asset
         * @throws IOException problem writing the log file
         * @throws ConnectorCheckedException exception thrown if connector is no longer active
         */
        public List<Annotation> getInventoryAnnotations(String surveyReportGUID) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException,
                                                                                        IOException,
                                                                                        ConnectorCheckedException
        {
            List<Annotation> newAnnotations = new ArrayList<>();

            ResourceProfileLogAnnotationProperties dataProfileLog = writeNameCountInventory(SurveyFolderAnnotationType.PROFILE_FILE_NAMES,
                                                                                            "fileNameCounts",
                                                                                            fileNameCounts,
                                                                                            surveyReportGUID);

            /*
             * The inventory describes the surveyed folder.
             */
            dataProfileLog.setAnnotationSubject(pathName);
            newAnnotations.add(new Annotation(dataProfileLog));

            return newAnnotations;
        }


        /**
         * Create and catalog a CSV file to store data about the file names.
         *
         * @param surveyReportGUID identifier of the survey report
         * @param missingReferenceData list of incompletely classified files
         * @return unique identifier of the GUID for the CSV asset
         * @throws IOException problem writing file
         * @throws InvalidParameterException problem creating CSV file asset
         * @throws PropertyServerException repository problem creating CSV file asset
         * @throws UserNotAuthorizedException authorization problem creating CSV file asset
         * @throws ConnectorCheckedException exception thrown if connector is no longer active
         */
        private String setUpMissingRefDateExternalLogFile(String       surveyReportGUID,
                                                          List<String> missingReferenceData) throws IOException,
                                                                                                                InvalidParameterException,
                                                                                                                PropertyServerException,
                                                                                                                UserNotAuthorizedException,
                                                                                                                ConnectorCheckedException
        {
            final String methodName = "setUpExternalLogFile";

            String           logFileName = "surveys/report-" + surveyReportGUID + "-missingReferenceData.csv";
            File             logFile = new File(logFileName);
            boolean          newLogFile = false;

            try
            {
                FileUtils.sizeOf(logFile);
            }
            catch (IllegalArgumentException notFound)
            {
                newLogFile = true;
                FileUtils.writeStringToFile(logFile, "FileName,FileExtension,PathName,FileType,AssetTypeName,DeployedImplementationType,Encoding\n", (String)null, false);
            }

            NewElementOptions newElementOptions = new NewElementOptions();

            newElementOptions.setIsOwnAnchor(true);
            newElementOptions.setParentGUID(surveyContext.getConnectorGUID());
            newElementOptions.setParentAtEnd1(true);
            newElementOptions.setParentRelationshipTypeName(OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName);

            String assetGUID = surveyAssetStore.addCSVFileToCatalog("Missing reference data for survey report " + surveyReportGUID,
                                                                    "Shows the files that could not be correctly classified from the reference data.",
                                                                    logFile.getCanonicalPath(),
                                                                    null,
                                                                    ',',
                                                                    '"',
                                                                    surveyContext.getEgeriaRelease(),
                                                                    csvFileConnectorTypeGUID,
                                                                    newElementOptions);


            if (newLogFile)
            {
                logRecord(methodName,
                          SurveyServiceAuditCode.CREATING_LOG_FILE.getMessageDefinition(surveyActionServiceName,
                                                                                        logFileName,
                                                                                        assetGUID));
            }
            else
            {
                logRecord(methodName,
                          SurveyServiceAuditCode.REUSING_LOG_FILE.getMessageDefinition(surveyActionServiceName,
                                                                                       logFileName));
            }


            for (String missingReferenceDataRow : missingReferenceData)
            {
                FileUtils.writeStringToFile(logFile, missingReferenceDataRow + "\n", (String)null, true);
            }

            return assetGUID;
        }


        /**
         * Create and catalog a CSV file to store data about the file names.
         *
         * @param surveyReportGUID identifier of the survey report
         * @param inaccessibleFiles list of files that could not be accessed
         * @return unique identifier of the GUID for the CSV asset
         * @throws IOException problem writing file
         * @throws InvalidParameterException problem creating CSV file asset
         * @throws PropertyServerException repository problem creating CSV file asset
         * @throws UserNotAuthorizedException authorization problem creating CSV file asset
         * @throws ConnectorCheckedException exception thrown if connector is no longer active
         */
        private String setUpInaccessibleFilesExternalLogFile(String                 surveyReportGUID,
                                                             List<InaccessibleFile> inaccessibleFiles) throws IOException,
                                                                                                              InvalidParameterException,
                                                                                                              PropertyServerException,
                                                                                                              UserNotAuthorizedException,
                                                                                                              ConnectorCheckedException
        {
            final String methodName = "setUpInaccessibleFilesExternalLogFile";

            String           logFileName = "surveys/report-" + surveyReportGUID + "-inaccessibleFiles.csv";
            File             logFile = new File(logFileName);
            boolean          newLogFile = false;

            try
            {
                FileUtils.sizeOf(logFile);
            }
            catch (IllegalArgumentException notFound)
            {
                newLogFile = true;
                FileUtils.writeStringToFile(logFile, "FileName,Exception,Message\n", (String)null, false);
            }

            NewElementOptions newElementOptions = new NewElementOptions();

            newElementOptions.setIsOwnAnchor(true);
            newElementOptions.setParentGUID(surveyContext.getConnectorGUID());
            newElementOptions.setParentAtEnd1(true);
            newElementOptions.setParentRelationshipTypeName(OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName);

            String assetGUID = surveyAssetStore.addCSVFileToCatalog("Inaccessible files detected by " + surveyReportGUID,
                                                                    "Shows the files that could not be accessed.",
                                                                    logFile.getCanonicalPath(),
                                                                    null,
                                                                    ',',
                                                                    '"',
                                                                    surveyContext.getEgeriaRelease(),
                                                                    csvFileConnectorTypeGUID,
                                                                    newElementOptions);


            if (newLogFile)
            {
                logRecord(methodName,
                          SurveyServiceAuditCode.CREATING_LOG_FILE.getMessageDefinition(surveyActionServiceName,
                                                                                        logFileName,
                                                                                        assetGUID));
            }
            else
            {
                logRecord(methodName,
                          SurveyServiceAuditCode.REUSING_LOG_FILE.getMessageDefinition(surveyActionServiceName,
                                                                                       logFileName));
            }


            for (InaccessibleFile inaccessibleFile : inaccessibleFiles)
            {
                String stringBuilder = inaccessibleFile.fileName +
                        "," +
                        inaccessibleFile.exceptionClassName +
                        "," +
                        inaccessibleFile.exceptionMessage +
                        "\n";

                FileUtils.writeStringToFile(logFile, stringBuilder, (String)null, true);
            }

            return assetGUID;
        }
    }


    /**
     * Provide a periodic progress report for the survey process.
     */
    static class LogFileProgress extends AuditLoggingBase
    {
        private long fileLogPointer = 0;
        private long fileCount      = 0;

        private final String   surveyActionServiceName;

        /**
         * Constructor
         * @param auditLog logging destination
         * @param surveyActionServiceName name of this survey
         */
        public LogFileProgress(AuditLog auditLog,
                               String   surveyActionServiceName)
        {
            super(auditLog);

            this.surveyActionServiceName = surveyActionServiceName;
        }


        /**
         * Log a message every 5000 files.
         */
        public void logFilesProcessed()
        {
            final String methodName   = "logFilesProcessed";
            final long   fileLogLimit = 5000;

            fileCount++;
            fileLogPointer++;

            if (fileLogPointer == fileLogLimit)
            {
                fileLogPointer = 0;

                logRecord(methodName, SurveyServiceAuditCode.PROGRESS_REPORT.getMessageDefinition(surveyActionServiceName,
                                                                                                  Long.toString(fileCount)));
            }
        }
    }



    /**
     * This class is used in capturing details of files that returned an IOException when the surveyor tried to access its basic properties.
     */
    static class InaccessibleFile
    {
        String fileName;
        String exceptionClassName;
        String exceptionMessage;
    }


    /**
     * Description of an annotation and its relationships
     */
    static class Annotation
    {
        AnnotationProperties annotationProperties;
        String               actionTargetName      = null;
        String               actionTargetGUID      = null;
        String               associatedElementGUID = null;

        public Annotation(AnnotationProperties annotationProperties)
        {
            this.annotationProperties = annotationProperties;
        }
    }


    /**
     * Free up any resources held since the connector is no longer needed.
     *
     * @throws ConnectorCheckedException the connector detected a problem.
     */
    @Override
    public void disconnect() throws ConnectorCheckedException
    {
        if (connector != null)
        {
            connector.disconnect();
        }

        super.disconnect();
    }
}
