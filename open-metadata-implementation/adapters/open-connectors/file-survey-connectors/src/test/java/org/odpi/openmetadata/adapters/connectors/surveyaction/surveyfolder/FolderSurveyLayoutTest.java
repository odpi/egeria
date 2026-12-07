/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import org.odpi.openmetadata.adapters.connectors.datastore.basicfile.BasicFolderConnector;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.FolderRequestParameter;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.DirectoryLayout;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.DirectoryLayoutTest;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.PathSegment;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.PathViolationType;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassification;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassifier;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementHeader;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.DirectoryStructureAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.PathViolationAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.AnnotationStore;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyAssetStore;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyContext;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnalysisStep;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyFolderAnnotationType;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyRequestParameter;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * FolderSurveyLayoutTest checks that the folder survey reads a directory's layout standard from open metadata,
 * checks the directory against it and records the results as annotations - and that it proposes a layout for a
 * directory that has none.  The survey runs over a mocked survey context.
 */
public class FolderSurveyLayoutTest
{
    private static final String ASSET_GUID  = "folder-asset-guid";
    private static final String RULE_GUID   = "rule-guid";
    private static final String SCHEMA_GUID = "schema-guid";
    private static final String RULE_NAME   = "LayoutStandardRule::campaign-layout";
    private static final String SCHEMA_NAME = "DirectorySchemaType::campaign-layout";

    private final PropertyHelper propertyHelper = new PropertyHelper();

    private Path rootFolder;

    /*
     * The mocked metadata: related elements by "startingGUID:end:relationshipTypeName".
     */
    private final Map<String, List<RelatedMetadataElement>> relatedElements = new HashMap<>();
    private final List<String>                              actionTargets   = new ArrayList<>();
    private       int                                       elementCount    = 0;


    /**
     * Default constructor
     */
    public FolderSurveyLayoutTest()
    {
    }


    /**
     * Create the directory for the survey.
     *
     * @throws Exception not expected
     */
    @BeforeMethod public void createFolder() throws Exception
    {
        rootFolder = Files.createTempDirectory("folder-survey-layout-test");
        relatedElements.clear();
        actionTargets.clear();
        elementCount = 0;
    }


    /**
     * Remove the tree.
     *
     * @throws Exception not expected
     */
    @AfterMethod public void deleteFolder() throws Exception
    {
        try (Stream<Path> paths = Files.walk(rootFolder))
        {
            paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
        }
    }


    /**
     * An enforced layout standard gives a conformance annotation and one path violation for each of the four
     * violations in the campaign.
     *
     * @throws Exception not expected
     */
    @Test public void testEnforcedLayoutStandard() throws Exception
    {
        DirectoryLayoutTest.createCampaignTree(rootFolder);

        this.catalogRule("enforced", true);
        this.catalogLayout(ASSET_GUID, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName);

        List<AnnotationProperties> annotations = this.runSurvey(null, null);

        DirectoryStructureAnnotationProperties structure = getStructureAnnotation(annotations);

        assertEquals(structure.getAnnotationType(), SurveyFolderAnnotationType.DIRECTORY_LAYOUT_CONFORMANCE.getName());
        assertEquals(structure.getAnnotationSubject(), SCHEMA_NAME);
        assertEquals(structure.getConformanceScore(), Integer.valueOf(84));
        assertNull(structure.getProposedTemplate());
        assertNull(structure.getHomogeneity());
        assertEquals(structure.getAnalysisStep(), AnalysisStep.PROFILING_ASSOCIATED_RESOURCES.getName());
        assertTrue(structure.getExpression().contains("campaign={id}/dp={n}_pressure={p}/kpis.json"), structure.getExpression());
        assertTrue(structure.getJsonProperties().contains("\"violationCount\":4"), structure.getJsonProperties());
        assertTrue(structure.getJsonProperties().contains("\"rule\":\"" + RULE_NAME + "\""), structure.getJsonProperties());
        assertTrue(structure.getJsonProperties().contains("\"enforcementMode\":\"enforced\""), structure.getJsonProperties());
        assertTrue(structure.getJsonProperties().contains("\"expectedPattern\":\"deck.inp | solver.log | kpis.json | restart_{step:\\\\d+}.bin\""), structure.getJsonProperties());

        List<PathViolationAnnotationProperties> violations = getPathViolations(annotations);
        String                                  root       = rootFolder.toFile().getCanonicalPath();
        Set<String>                             found      = new HashSet<>();
        Set<String>                             names      = new HashSet<>();
        Set<String>                             subjects   = new HashSet<>();

        for (PathViolationAnnotationProperties violation : violations)
        {
            found.add(violation.getActionRequested() + " | " + violation.getOffendingPath().substring(root.length()) + " | " + violation.getExpectedPattern());
            names.add(violation.getQualifiedName());
            subjects.add(violation.getAnnotationType() + " | " + violation.getAnnotationSubject());

            /*
             * Each kind of violation has its own annotation type, and the subject is the offending path - with
             * the expected pattern for a missing file or directory, since several can be missing from one directory.
             */
            if (violation.getActionRequested().equals(PathViolationType.MISSING_REQUIRED.getDisplayName()))
            {
                assertEquals(violation.getAnnotationType(), SurveyFolderAnnotationType.MISSING_REQUIRED_PATH.getName());
                assertEquals(violation.getAnnotationSubject(), violation.getOffendingPath() + "::" + violation.getExpectedPattern());
            }
            else if (violation.getActionRequested().equals(PathViolationType.UNEXPECTED_FILE.getDisplayName()))
            {
                assertEquals(violation.getAnnotationType(), SurveyFolderAnnotationType.UNEXPECTED_FILE.getName());
                assertEquals(violation.getAnnotationSubject(), violation.getOffendingPath());
            }
            else
            {
                assertEquals(violation.getAnnotationType(), SurveyFolderAnnotationType.UNEXPECTED_DIRECTORY.getName());
                assertEquals(violation.getAnnotationSubject(), violation.getOffendingPath());
            }

            assertEquals(violation.getRuleViolated(), RULE_NAME);
            assertEquals(violation.getAnalysisStep(), AnalysisStep.PRODUCE_ACTIONS.getName());
            assertEquals(violation.getActionProperties().get("layoutStandard"), SCHEMA_NAME);
            assertFalse(violation.getSummary().isBlank());
        }

        assertEquals(violations.size(), 4, found.toString());
        assertEquals(names.size(), 4, "Qualified names are not distinct: " + names);
        assertEquals(subjects.size(), 4, "Annotation types and subjects are not distinct: " + subjects);
        assertTrue(found.contains("Required file or directory is missing | /campaign=7/dp=004_pressure=153 | kpis.json"), found.toString());
        assertTrue(found.contains("Unexpected or badly named directory | /campaign=7/dp_006_pressure152 | dp={n}_pressure={p}/"), found.toString());
        assertTrue(found.contains("Unexpected or badly named directory | /campaign=7/copy_of_dp003 | dp={n}_pressure={p}/"), found.toString());
        assertTrue(found.contains("Unexpected or badly named file | /campaign=7/dp=005_pressure=154/debug_scratch.tmp | deck.inp | solver.log | kpis.json | restart_{step:\\d+}.bin"), found.toString());

        /*
         * Each request for action targets the surveyed folder.
         */
        assertEquals(actionTargets.stream().filter(ASSET_GUID::equals).count(), 4L, actionTargets.toString());
    }


    /**
     * An advisory rule records the conformance score and the list of violations, with no requests for action.
     * The layout is found through the rule when the folder has no schema of its own.
     *
     * @throws Exception not expected
     */
    @Test public void testAdvisoryLayoutStandardFromRule() throws Exception
    {
        DirectoryLayoutTest.createCampaignTree(rootFolder);

        this.catalogRule("advisory", true);
        this.catalogLayout(RULE_GUID, OpenMetadataType.IMPLEMENTED_BY_RELATIONSHIP.typeName);

        List<AnnotationProperties> annotations = this.runSurvey(null, null);

        DirectoryStructureAnnotationProperties structure = getStructureAnnotation(annotations);

        assertEquals(structure.getConformanceScore(), Integer.valueOf(84));
        assertTrue(structure.getJsonProperties().contains("\"enforcementMode\":\"advisory\""), structure.getJsonProperties());
        assertTrue(structure.getJsonProperties().contains("\"offendingPath\":\"campaign=7/copy_of_dp003\""), structure.getJsonProperties());
        assertTrue(getPathViolations(annotations).isEmpty());
    }


    /**
     * A layout attached to the folder without a rule is advisory.  A rule with no enforcement mode is enforced,
     * and the number of path violations can be limited.
     *
     * @throws Exception not expected
     */
    @Test public void testEnforcementDefaults() throws Exception
    {
        DirectoryLayoutTest.createCampaignTree(rootFolder);

        this.catalogLayout(ASSET_GUID, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName);

        List<AnnotationProperties> annotations = this.runSurvey(null, null);

        assertEquals(getStructureAnnotation(annotations).getConformanceScore(), Integer.valueOf(84));
        assertTrue(getStructureAnnotation(annotations).getJsonProperties().contains("\"rule\":null"));
        assertTrue(getPathViolations(annotations).isEmpty());

        this.catalogRule(null, true);

        annotations = this.runSurvey(null, "2");

        assertEquals(getStructureAnnotation(annotations).getConformanceScore(), Integer.valueOf(84));
        assertTrue(getStructureAnnotation(annotations).getJsonProperties().contains("\"violationCount\":4"));
        assertEquals(getPathViolations(annotations).size(), 2);
    }


    /**
     * A governance definition that is not a layout standard rule, and a schema that is not a directory
     * schema, are ignored; and layoutAnalysis=NONE switches the analysis off.
     *
     * @throws Exception not expected
     */
    @Test public void testNoLayoutStandard() throws Exception
    {
        DirectoryLayoutTest.createCampaignTree(rootFolder);

        this.catalogRule("enforced", false);

        this.relate(ASSET_GUID, 1, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName,
                    this.getElement("other-schema", OpenMetadataType.STRUCT_SCHEMA_TYPE.typeName, List.of(OpenMetadataType.COMPLEX_SCHEMA_TYPE.typeName), null));

        List<AnnotationProperties> annotations = this.runSurvey(null, null);

        assertNull(getStructureAnnotation(annotations));
        assertTrue(getPathViolations(annotations).isEmpty());

        relatedElements.clear();
        this.catalogRule("enforced", true);
        this.catalogLayout(ASSET_GUID, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName);

        annotations = this.runSurvey("NONE", null);

        assertNull(getStructureAnnotation(annotations));
        assertTrue(getPathViolations(annotations).isEmpty());
    }


    /**
     * A layout is proposed for a folder with no layout standard, when it is asked for.
     *
     * @throws Exception not expected
     */
    @Test public void testProposedLayout() throws Exception
    {
        DirectoryLayoutTest.createVendorArchive(rootFolder);

        /*
         * Not proposed by default.
         */
        assertNull(getStructureAnnotation(this.runSurvey(null, null)));

        List<AnnotationProperties> annotations = this.runSurvey("VALIDATE_OR_PROPOSE", null);

        DirectoryStructureAnnotationProperties structure = getStructureAnnotation(annotations);

        assertEquals(structure.getAnnotationType(), SurveyFolderAnnotationType.PROPOSED_DIRECTORY_LAYOUT.getName());
        assertEquals(structure.getHomogeneity(), Integer.valueOf(75));
        assertEquals(structure.getConfidence(), Integer.valueOf(75));
        assertNull(structure.getConformanceScore());
        assertTrue(structure.getProposedTemplate().contains("run_{n:\\d+}/report.pdf\n"), structure.getProposedTemplate());
        assertTrue(structure.getJsonProperties().contains("\"memberCount\":12,\"matchingCount\":9,\"outliers\":[\"run_004\",\"run_009\",\"run_011\"]"), structure.getJsonProperties());
        assertTrue(getPathViolations(annotations).isEmpty());

        /*
         * The proposal is usable as a layout.
         */
        assertEquals(DirectoryLayout.fromTemplate(structure.getProposedTemplate()).validate(rootFolder.toFile()).getViolations().size(), 3);
    }


    /**
     * A path segment with a pattern that is not valid stops the layout analysis but not the survey.
     *
     * @throws Exception not expected
     */
    @Test public void testInvalidLayout() throws Exception
    {
        DirectoryLayoutTest.createCampaignTree(rootFolder);

        OpenMetadataElement schemaType = this.getElement(SCHEMA_GUID, OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName, List.of(OpenMetadataType.ROOT_SCHEMA_TYPE.typeName, OpenMetadataType.COMPLEX_SCHEMA_TYPE.typeName), SCHEMA_NAME);

        this.relate(ASSET_GUID, 1, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName, schemaType);
        this.relate(SCHEMA_GUID, 1, OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName, this.getSegmentElement(new PathSegment(PathSegment.FILE, "ok"), "run_{n"));

        List<AnnotationProperties> annotations = this.runSurvey(null, null);

        assertFalse(annotations.isEmpty());
        assertNull(getStructureAnnotation(annotations));
    }


    /**
     * JSON strings are escaped.
     */
    @Test public void testJsonString()
    {
        assertEquals(FolderSurveyService.jsonString(null), "null");
        assertEquals(FolderSurveyService.jsonString("a\"b\\c\nd\te"), "\"a\\\"b\\\\c\\nd\\te\"");
        assertEquals(FolderSurveyService.jsonString("\u0001"), "\"\\u0001\"");
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     * Mocked metadata
     */

    /**
     * Link a governance definition to the folder with GovernedBy.
     *
     * @param enforcementMode enforcement mode of the rule
     * @param layoutStandardRule is it a LayoutStandardRule (true) or another kind of governance rule (false)?
     */
    private void catalogRule(String  enforcementMode,
                             boolean layoutStandardRule)
    {
        OpenMetadataElement rule = this.getElement(RULE_GUID,
                                                   layoutStandardRule ? OpenMetadataType.LAYOUT_STANDARD_RULE.typeName : OpenMetadataType.NAMING_STANDARD_RULE.typeName,
                                                   List.of(OpenMetadataType.GOVERNANCE_RULE.typeName),
                                                   RULE_NAME);

        rule.setElementProperties(propertyHelper.addStringProperty(rule.getElementProperties(), OpenMetadataProperty.ENFORCEMENT_MODE.name, enforcementMode));

        this.relate(ASSET_GUID, 1, OpenMetadataType.GOVERNED_BY_RELATIONSHIP.typeName, rule);
    }


    /**
     * Catalog the campaign layout as a DirectorySchemaType with its PathSegmentAttributes.
     *
     * @param startingGUID the folder or the rule
     * @param relationshipTypeName Schema or ImplementedBy
     */
    private void catalogLayout(String startingGUID,
                               String relationshipTypeName)
    {
        OpenMetadataElement schemaType = this.getElement(SCHEMA_GUID, OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName, List.of(OpenMetadataType.ROOT_SCHEMA_TYPE.typeName, OpenMetadataType.COMPLEX_SCHEMA_TYPE.typeName), SCHEMA_NAME);

        this.relate(startingGUID, 1, relationshipTypeName, schemaType);

        this.catalogSegments(SCHEMA_GUID,
                             OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName,
                             DirectoryLayout.fromTemplate(DirectoryLayoutTest.CAMPAIGN_TEMPLATE).getSegments());
    }


    /**
     * Catalog a list of segments, and the segments nested in them.
     *
     * @param parentGUID schema type or path segment
     * @param relationshipTypeName AttributeForSchema or NestedSchemaAttribute
     * @param segments segments to catalog
     */
    private void catalogSegments(String            parentGUID,
                                 String            relationshipTypeName,
                                 List<PathSegment> segments)
    {
        /*
         * The segments are stored in reverse order, as a repository may return them in any order.  The position
         * on the relationship gives the order they were defined in.
         */
        for (int i = segments.size() - 1; i >= 0; i--)
        {
            PathSegment         segment   = segments.get(i);
            OpenMetadataElement attribute = this.getSegmentElement(segment, segment.getNamePattern());

            this.relate(parentGUID, 1, relationshipTypeName, attribute);

            List<RelatedMetadataElement> related = relatedElements.get(parentGUID + ":1:" + relationshipTypeName);

            related.get(related.size() - 1).setRelationshipProperties(propertyHelper.addIntProperty(null, OpenMetadataProperty.POSITION.name, i + 1));
            this.catalogSegments(attribute.getElementGUID(), OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName, segment.getChildren());
        }
    }


    /**
     * Build the element for a PathSegmentAttribute.
     *
     * @param segment description of the segment
     * @param namePattern name pattern to store
     * @return element
     */
    private OpenMetadataElement getSegmentElement(PathSegment segment,
                                                  String      namePattern)
    {
        OpenMetadataElement attribute = this.getElement("segment-" + (++elementCount),
                                                        OpenMetadataType.PATH_SEGMENT_ATTRIBUTE.typeName,
                                                        List.of(OpenMetadataType.SCHEMA_ATTRIBUTE.typeName),
                                                        "PathSegmentAttribute::" + elementCount);

        ElementProperties properties = attribute.getElementProperties();

        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.DISPLAY_NAME.name, segment.getNamePattern());
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.SEGMENT_TYPE.name, segment.getSegmentType());
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.NAME_PATTERN.name, namePattern);
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.ARTIFACT_ROLE.name, segment.getArtifactRole());

        /*
         * Only the values that differ from the defaults are stored: required and not multiple.
         */
        if (! segment.isRequired())
        {
            properties = propertyHelper.addBooleanProperty(properties, OpenMetadataProperty.REQUIRED.name, false);
        }

        if (segment.isMultiple())
        {
            properties = propertyHelper.addBooleanProperty(properties, OpenMetadataProperty.MULTIPLE.name, true);
        }

        attribute.setElementProperties(properties);

        return attribute;
    }


    /**
     * Build an element.
     *
     * @param guid unique identifier
     * @param typeName type name
     * @param superTypeNames super types
     * @param qualifiedName qualified name
     * @return element
     */
    private OpenMetadataElement getElement(String       guid,
                                           String       typeName,
                                           List<String> superTypeNames,
                                           String       qualifiedName)
    {
        ElementType elementType = new ElementType();

        elementType.setTypeName(typeName);
        elementType.setSuperTypeNames(superTypeNames);

        OpenMetadataElement element = new OpenMetadataElement();

        element.setElementGUID(guid);
        element.setType(elementType);
        element.setElementProperties(propertyHelper.addStringProperty(null, OpenMetadataProperty.QUALIFIED_NAME.name, qualifiedName));

        return element;
    }


    /**
     * Record that an element is related to a starting element.
     *
     * @param startingGUID starting element
     * @param startingAtEnd end of the relationship that the starting element is at
     * @param relationshipTypeName type of relationship
     * @param element related element
     */
    private void relate(String              startingGUID,
                        int                 startingAtEnd,
                        String              relationshipTypeName,
                        OpenMetadataElement element)
    {
        RelatedMetadataElement relatedElement = new RelatedMetadataElement();

        relatedElement.setElement(element);

        relatedElements.computeIfAbsent(startingGUID + ":" + startingAtEnd + ":" + relationshipTypeName, key -> new ArrayList<>()).add(relatedElement);
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     * Survey
     */

    /**
     * Return the directory structure annotation.
     *
     * @param annotations annotations stored by the survey
     * @return annotation or null
     */
    private static DirectoryStructureAnnotationProperties getStructureAnnotation(List<AnnotationProperties> annotations)
    {
        DirectoryStructureAnnotationProperties structureAnnotation = null;

        for (AnnotationProperties annotation : annotations)
        {
            if (annotation instanceof DirectoryStructureAnnotationProperties directoryStructureAnnotation)
            {
                assertNull(structureAnnotation, "More than one directory structure annotation");
                structureAnnotation = directoryStructureAnnotation;
            }
        }

        return structureAnnotation;
    }


    /**
     * Return the path violation annotations.
     *
     * @param annotations annotations stored by the survey
     * @return list of annotations
     */
    private static List<PathViolationAnnotationProperties> getPathViolations(List<AnnotationProperties> annotations)
    {
        List<PathViolationAnnotationProperties> pathViolations = new ArrayList<>();

        for (AnnotationProperties annotation : annotations)
        {
            if (annotation instanceof PathViolationAnnotationProperties pathViolation)
            {
                pathViolations.add(pathViolation);
            }
        }

        return pathViolations;
    }


    /**
     * Run a folder survey, up to and including the Produce Actions analysis step.
     *
     * @param layoutAnalysis layoutAnalysis request parameter (null to use the default)
     * @param maxPathViolations maxPathViolations request parameter (null to use the default)
     * @return the annotations stored, in order
     * @throws Exception not expected
     */
    private List<AnnotationProperties> runSurvey(String layoutAnalysis,
                                                 String maxPathViolations) throws Exception
    {
        List<AnnotationProperties> annotations = new ArrayList<>();

        actionTargets.clear();

        FolderSurveyService survey = new FolderSurveyService();

        survey.initialize("folder-survey", new Connection());
        survey.setAuditLog(mock(AuditLog.class));
        survey.setSurveyContext(this.getSurveyContext(layoutAnalysis, maxPathViolations, annotations));
        survey.start();

        return annotations;
    }


    /**
     * A mocked survey context for the folder asset.
     *
     * @param layoutAnalysis layoutAnalysis request parameter
     * @param maxPathViolations maxPathViolations request parameter
     * @param annotations receives the stored annotations
     * @return survey context
     * @throws Exception not expected
     */
    private SurveyContext getSurveyContext(String                     layoutAnalysis,
                                           String                     maxPathViolations,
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
        doAnswer(invocation -> { actionTargets.add(invocation.getArgument(1)); return null; }).when(annotationStore).linkRequestForActionTarget(anyString(), anyString(), any());
        when(annotationStore.getSurveyReportGUID()).thenReturn("survey-report-guid");

        Map<String, String> requestParameters = new HashMap<>();

        requestParameters.put(SurveyRequestParameter.FINAL_ANALYSIS_STEP.getName(), AnalysisStep.PRODUCE_ACTIONS.getName());

        if (layoutAnalysis != null)
        {
            requestParameters.put(FolderRequestParameter.LAYOUT_ANALYSIS.getName(), layoutAnalysis);
        }

        if (maxPathViolations != null)
        {
            requestParameters.put(FolderRequestParameter.MAX_PATH_VIOLATIONS.getName(), maxPathViolations);
        }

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

        when(fileClassifier.classifyFile(any(File.class))).thenAnswer(invocation -> getFileClassification(invocation.getArgument(0)));

        OpenMetadataStore openMetadataStore = mock(OpenMetadataStore.class);

        when(openMetadataStore.getRelatedMetadataElements(anyString(), anyInt(), anyString(), anyInt(), anyInt())).thenAnswer(invocation ->
        {
            List<RelatedMetadataElement> elements = relatedElements.get(invocation.getArgument(0) + ":" + invocation.getArgument(1) + ":" + invocation.getArgument(2));

            if (elements == null)
            {
                return null;
            }

            RelatedMetadataElementList relatedMetadataElementList = new RelatedMetadataElementList();

            relatedMetadataElementList.setElementList(elements);

            return relatedMetadataElementList;
        });

        when(surveyContext.getAnnotationStore()).thenReturn(annotationStore);
        when(surveyContext.getAssetStore()).thenReturn(assetStore);
        when(surveyContext.getAssetClient(anyString())).thenReturn(assetClient);
        when(surveyContext.getFileClassifier(any(), any(), any())).thenReturn(fileClassifier);
        when(surveyContext.getRequestParameters()).thenReturn(requestParameters);
        when(surveyContext.getAssetGUID()).thenReturn(ASSET_GUID);
        when(surveyContext.getOpenMetadataStore()).thenReturn(openMetadataStore);

        return surveyContext;
    }


    /**
     * The classification of one of the test files.
     *
     * @param file test file
     * @return classification
     */
    private static FileClassification getFileClassification(File file)
    {
        return new FileClassification("test-file-system",
                                      file.getName(),
                                      file.getAbsolutePath(),
                                      "csv",
                                      file.getAbsolutePath(),
                                      null,
                                      null,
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
