/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import org.odpi.openmetadata.adapters.connectors.datastore.basicfile.BasicFolderConnector;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.FolderRequestParameter;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassification;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassifier;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementHeader;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourceMeasureAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.AnnotationStore;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyAssetStore;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyContext;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnalysisStep;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyRequestParameter;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.DormancyEvidence;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.FileDirectoryMetric;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;

/**
 * FolderSurveyDormancyTest checks the evidence that a folder survey reports for judging how long a folder has
 * been dormant: the modification times of the file changed most recently and of the file left unchanged for
 * the longest, plus a statement of whether those times were measured.
 * <br><br>
 * A file system does not always supply modification times.  When it does not, the survey must say that the
 * dormancy is not established rather than report a substitute such as zero (which makes the folder look
 * decades old) or the time of the survey (which makes it look freshly changed).
 */
public class FolderSurveyDormancyTest
{
    private static final String ASSET_GUID = "folder-asset-guid";
    private static final long   DAY        = 24L * 60L * 60L * 1000L;

    private static final String LAST_MODIFIED   = FileDirectoryMetric.LAST_FILE_MODIFIED_TIME.getDisplayName();
    private static final String OLDEST_MODIFIED = FileDirectoryMetric.OLDEST_FILE_MODIFIED_TIME.getDisplayName();
    private static final String EVIDENCE        = FileDirectoryMetric.DORMANCY_EVIDENCE.getDisplayName();

    private final Map<String, Date> modificationTimes = new HashMap<>();

    private Path rootFolder;
    private Date newestTime;
    private Date oldestTime;


    /**
     * Build a legacy drop: a folder of files last changed between 180 and 400 days ago, a nested folder whose
     * files have no modification time and an empty folder.
     *
     * @throws Exception not expected
     */
    @BeforeMethod public void createFolderTree() throws Exception
    {
        long now = System.currentTimeMillis();

        newestTime = new Date(now - (180 * DAY));
        oldestTime = new Date(now - (400 * DAY));

        modificationTimes.clear();

        rootFolder = Files.createTempDirectory("folder-dormancy-test");

        Path legacyFolder = Files.createDirectories(rootFolder.resolve("legacy").resolve("deep"));

        this.createFile(legacyFolder.getParent(), "case-001.csv", new Date(now - (250 * DAY)));
        this.createFile(legacyFolder.getParent(), "case-002.csv", newestTime);
        this.createFile(legacyFolder, "case-003.csv", oldestTime);
        this.createFile(legacyFolder, "case-004.csv", null);

        Path unmeasuredFolder = Files.createDirectory(rootFolder.resolve("unmeasured"));

        this.createFile(unmeasuredFolder, "case-005.csv", null);
        this.createFile(unmeasuredFolder, "case-006.csv", null);

        Files.createDirectory(rootFolder.resolve("empty"));
    }


    /**
     * Remove the tree.
     *
     * @throws Exception not expected
     */
    @AfterMethod public void deleteFolderTree() throws Exception
    {
        try (Stream<Path> paths = Files.walk(rootFolder))
        {
            paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
        }
    }


    /**
     * The surveyed folder reports the newest and oldest measured times found anywhere beneath it.  The files
     * with no modification time are ignored, and the time of the survey is not used.
     *
     * @throws Exception not expected
     */
    @Test public void testMeasuredDormancy() throws Exception
    {
        Map<String, String> resourceProperties = this.getResourceProperties(this.runSurvey(), null);

        assertEquals(resourceProperties.get(EVIDENCE), DormancyEvidence.MEASURED.getName());
        assertEquals(resourceProperties.get(LAST_MODIFIED), newestTime.toString());
        assertEquals(resourceProperties.get(OLDEST_MODIFIED), oldestTime.toString());
    }


    /**
     * A nested folder reports the times of its own files and those beneath it.
     *
     * @throws Exception not expected
     */
    @Test public void testNestedFolderDormancy() throws Exception
    {
        List<AnnotationProperties> annotations = this.runSurvey();

        Map<String, String> resourceProperties = this.getResourceProperties(annotations, "legacy");

        assertEquals(resourceProperties.get(EVIDENCE), DormancyEvidence.MEASURED.getName());
        assertEquals(resourceProperties.get(LAST_MODIFIED), newestTime.toString());
        assertEquals(resourceProperties.get(OLDEST_MODIFIED), oldestTime.toString());

        resourceProperties = this.getResourceProperties(annotations, "legacy/deep");

        assertEquals(resourceProperties.get(EVIDENCE), DormancyEvidence.MEASURED.getName());
        assertEquals(resourceProperties.get(LAST_MODIFIED), oldestTime.toString(), "the one measured file is both the newest and the oldest");
        assertEquals(resourceProperties.get(OLDEST_MODIFIED), oldestTime.toString());
    }


    /**
     * When none of the files has a modification time, the dormancy is explicitly not established and no
     * times are reported - in particular, not zero and not the time of the survey.
     *
     * @throws Exception not expected
     */
    @Test public void testDormancyNotEstablished() throws Exception
    {
        List<AnnotationProperties> annotations = this.runSurvey();

        for (String folderName : List.of("unmeasured", "empty"))
        {
            Map<String, String> resourceProperties = this.getResourceProperties(annotations, folderName);

            assertEquals(resourceProperties.get(EVIDENCE), DormancyEvidence.NOT_ESTABLISHED.getName(), folderName);
            assertFalse(resourceProperties.containsKey(LAST_MODIFIED), folderName);
            assertFalse(resourceProperties.containsKey(OLDEST_MODIFIED), folderName);
        }
    }


    /**
     * A folder that has not changed reports the same evidence however much later it is surveyed: nothing
     * in it is derived from the time of the survey.
     *
     * @throws Exception not expected
     */
    @Test public void testEvidenceIndependentOfSurveyTime() throws Exception
    {
        Map<String, String> firstSurvey = this.getResourceProperties(this.runSurvey(), null);

        Thread.sleep(1100);

        assertEquals(this.getResourceProperties(this.runSurvey(), null), firstSurvey);
    }


    /**
     * Create an empty file and record the modification time that the file classifier is to report for it.
     *
     * @param folder folder for the file
     * @param fileName name of the file
     * @param modificationTime time to report (null for not supplied by the file system)
     * @throws Exception not expected
     */
    private void createFile(Path   folder,
                            String fileName,
                            Date   modificationTime) throws Exception
    {
        File file = Files.createFile(folder.resolve(fileName)).toFile();

        modificationTimes.put(file.getAbsolutePath(), modificationTime);
    }


    /**
     * Return the resource properties from the measurements of a folder.
     *
     * @param annotations annotations from the survey
     * @param relativePath path of the folder within the surveyed folder (null for the surveyed folder)
     * @return resource properties
     */
    private Map<String, String> getResourceProperties(List<AnnotationProperties> annotations,
                                                      String                     relativePath)
    {
        String namePattern = (relativePath == null) ? ASSET_GUID + "::Capture File Counts::\\d+"
                                                    : ASSET_GUID + "::Capture File Counts::" + relativePath + "::.*";

        for (AnnotationProperties annotation : annotations)
        {
            if ((annotation instanceof ResourceMeasureAnnotationProperties measurements) &&
                (annotation.getQualifiedName() != null) && (annotation.getQualifiedName().matches(namePattern)))
            {
                assertNotNull(measurements.getResourceProperties(), annotation.getQualifiedName());

                return measurements.getResourceProperties();
            }
        }

        throw new AssertionError("No measurements for " + relativePath + " in " + annotations.stream().map(AnnotationProperties::getQualifiedName).toList());
    }


    /**
     * Run a folder survey over the tree, stopping once the measurements and profiles are stored.
     *
     * @return the annotations stored, in order
     * @throws Exception not expected
     */
    private List<AnnotationProperties> runSurvey() throws Exception
    {
        List<AnnotationProperties> annotations = new ArrayList<>();

        FolderSurveyService survey = new FolderSurveyService();

        survey.initialize("folder-survey", new Connection());
        survey.setAuditLog(mock(AuditLog.class));
        survey.setSurveyContext(this.getSurveyContext("ALL_FOLDERS", annotations));
        survey.start();

        return annotations;
    }


    /**
     * A mocked survey context for the folder asset.  The annotation store records each annotation it is asked to store.
     *
     * @param analysisLevel analysisLevel request parameter
     * @param annotations receives the stored annotations
     * @return survey context
     * @throws Exception not expected
     */
    private SurveyContext getSurveyContext(String                     analysisLevel,
                                           List<AnnotationProperties> annotations) throws Exception
    {
        SurveyContext   surveyContext   = mock(SurveyContext.class);
        AnnotationStore annotationStore = mock(AnnotationStore.class);
        String[]        currentStep     = new String[1];

        doAnswer(invocation -> { currentStep[0] = invocation.getArgument(0); return null; }).when(annotationStore).setAnalysisStep(anyString());
        doAnswer(invocation -> currentStep[0]).when(annotationStore).getAnalysisStep();
        doAnswer(invocation ->
                 {
                     annotations.add(invocation.getArgument(0));
                     return "annotation-guid-" + annotations.size();
                 }).when(annotationStore).addAnnotation(any(AnnotationProperties.class), isNull());
        when(annotationStore.getSurveyReportGUID()).thenReturn("survey-report-guid");

        Map<String, String> requestParameters = new HashMap<>();

        requestParameters.put(FolderRequestParameter.ANALYSIS_LEVEL.getName(), analysisLevel);
        requestParameters.put(SurveyRequestParameter.FINAL_ANALYSIS_STEP.getName(), AnalysisStep.PROFILING_ASSOCIATED_RESOURCES.getName());

        ElementType elementType = new ElementType();

        elementType.setTypeName(OpenMetadataType.FILE_FOLDER.typeName);

        ElementHeader elementHeader = new ElementHeader();

        elementHeader.setGUID(ASSET_GUID);
        elementHeader.setType(elementType);

        OpenMetadataRootElement assetElement = new OpenMetadataRootElement();

        assetElement.setElementHeader(elementHeader);

        AssetClient assetClient = mock(AssetClient.class);

        when(assetClient.getAssetByGUID(anyString(), any())).thenReturn(assetElement);

        BasicFolderConnector folderConnector = mock(BasicFolderConnector.class);

        when(folderConnector.getFile()).thenReturn(rootFolder.toFile());

        SurveyAssetStore assetStore = mock(SurveyAssetStore.class);

        when(assetStore.getAssetProperties()).thenReturn(assetElement);
        when(assetStore.getConnectorToAsset()).thenReturn(folderConnector);
        when(assetStore.getAssetGUID()).thenReturn(ASSET_GUID);

        FileClassifier fileClassifier = mock(FileClassifier.class);

        when(fileClassifier.classifyFile(any(File.class))).thenAnswer(invocation -> this.getFileClassification(invocation.getArgument(0)));

        when(surveyContext.getAnnotationStore()).thenReturn(annotationStore);
        when(surveyContext.getAssetStore()).thenReturn(assetStore);
        when(surveyContext.getAssetClient(anyString())).thenReturn(assetClient);
        when(surveyContext.getFileClassifier(any(), any(), any())).thenReturn(fileClassifier);
        when(surveyContext.getRequestParameters()).thenReturn(requestParameters);
        when(surveyContext.getAssetGUID()).thenReturn(ASSET_GUID);

        return surveyContext;
    }


    /**
     * The classification of one of the test files.
     *
     * @param file test file
     * @return classification
     */
    private FileClassification getFileClassification(File file)
    {
        return new FileClassification("test-file-system",
                                      file.getName(),
                                      file.getAbsolutePath(),
                                      "csv",
                                      file.getAbsolutePath(),
                                      null,
                                      modificationTimes.get(file.getAbsolutePath()),
                                      null,
                                      true,
                                      true,
                                      false,
                                      false,
                                      false,
                                      "CSV Data File",
                                      "CSV Data File",
                                      null,
                                      "CSVFile",
                                      0L);
    }
}
