/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import org.odpi.openmetadata.adapters.connectors.datastore.basicfile.BasicFolderConnector;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.FolderRequestParameter;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.DirectoryLayout;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.DirectoryLayoutTest;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.PathSegment;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassification;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassifier;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.FolderLayoutValidator;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.PathViolationType;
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
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * FolderSurveyLayoutTest checks that the folder survey reads a directory's layout specifications from open metadata,
 * checks the directory against it and records the results as annotations - and that it proposes a layout for a
 * directory that has none.  The survey runs over a mocked survey context.
 */
public class FolderSurveyLayoutTest
{
    private static final String ASSET_GUID  = "folder-asset-guid";
    private static final String RULE_GUID   = "rule-guid";
    private static final String SPEC_GUID   = "specification-guid";
    private static final String RULE_NAME   = "LayoutStandardRule::campaign-layout";
    private static final String SPEC_NAME   = "DataFolderLayoutSpecification::campaign-layout";

    private final PropertyHelper propertyHelper = new PropertyHelper();

    private Path rootFolder;

    /*
     * The mocked metadata: related elements by "startingGUID:end:relationshipTypeName".
     */
    private final Map<String, List<RelatedMetadataElement>> relatedElements = new HashMap<>();
    private final List<String>                              actionTargets   = new ArrayList<>();

    /*
     * The element each stored annotation is associated with (null for the surveyed folder), in the order the
     * annotations were stored.
     */
    private final List<String>                              associatedElements = new ArrayList<>();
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
        this.catalogLayout(RULE_GUID);

        List<AnnotationProperties> annotations = this.runSurvey(null, null);

        DirectoryStructureAnnotationProperties structure = getStructureAnnotation(annotations);

        assertEquals(structure.getAnnotationType(), SurveyFolderAnnotationType.DIRECTORY_LAYOUT_CONFORMANCE.getName());
        assertEquals(structure.getAnnotationSubject(), RULE_NAME);
        assertEquals(structure.getConformanceScore(), Integer.valueOf(84));
        assertNull(structure.getProposedTemplate());
        assertNull(structure.getHomogeneity());
        assertEquals(structure.getAnalysisStep(), AnalysisStep.PROFILING_ASSOCIATED_RESOURCES.getName());
        assertTrue(structure.getExpression().contains("campaign={id}/dp={n}_pressure={p}/kpis.json"), structure.getExpression());
        assertTrue(structure.getJsonProperties().contains("\"violationCount\":4"), structure.getJsonProperties());
        assertTrue(structure.getJsonProperties().contains("\"rule\":\"" + RULE_NAME + "\""), structure.getJsonProperties());
        assertTrue(structure.getJsonProperties().contains("\"enforcementMode\":\"enforced\""), structure.getJsonProperties());
        assertTrue(structure.getJsonProperties().contains("\"expectedPattern\":\"deck.inp | kpis.json | restart_{step:\\\\d+}.bin | solver.log\""), structure.getJsonProperties());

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
             * Each kind of violation has its own annotation type, and the subject is the rule and the offending
             * path - with the expected pattern for a missing file or directory, since several can be missing from
             * one directory.
             */
            if (violation.getActionRequested().equals(PathViolationType.MISSING_REQUIRED.getDisplayName()))
            {
                assertEquals(violation.getAnnotationType(), SurveyFolderAnnotationType.MISSING_REQUIRED_PATH.getName());
                assertEquals(violation.getAnnotationSubject(), RULE_NAME + "::" + violation.getOffendingPath() + "::" + violation.getExpectedPattern());
            }
            else if (violation.getActionRequested().equals(PathViolationType.UNEXPECTED_FILE.getDisplayName()))
            {
                assertEquals(violation.getAnnotationType(), SurveyFolderAnnotationType.UNEXPECTED_FILE.getName());
                assertEquals(violation.getAnnotationSubject(), RULE_NAME + "::" + violation.getOffendingPath());
            }
            else
            {
                assertEquals(violation.getAnnotationType(), SurveyFolderAnnotationType.UNEXPECTED_DIRECTORY.getName());
                assertEquals(violation.getAnnotationSubject(), RULE_NAME + "::" + violation.getOffendingPath());
            }

            assertEquals(violation.getRuleViolated(), RULE_NAME);
            assertEquals(violation.getAnalysisStep(), AnalysisStep.PRODUCE_ACTIONS.getName());
            assertEquals(violation.getActionProperties().get("layoutSpecification"), SPEC_NAME);
            assertTrue(violation.getActionProperties().get("ruleId").contains(":campaign={id}/"), violation.getActionProperties().toString());
            assertFalse(violation.getSummary().isBlank());
        }

        assertEquals(violations.size(), 4, found.toString());
        assertEquals(names.size(), 4, "Qualified names are not distinct: " + names);
        assertEquals(subjects.size(), 4, "Annotation types and subjects are not distinct: " + subjects);
        assertTrue(found.contains("Required file or directory is missing | /campaign=7/dp=004_pressure=153 | kpis.json"), found.toString());
        assertTrue(found.contains("Unexpected directory | /campaign=7/dp_006_pressure152 | dp={n}_pressure={p}/"), found.toString());
        assertTrue(found.contains("Unexpected directory | /campaign=7/copy_of_dp003 | dp={n}_pressure={p}/"), found.toString());
        assertTrue(found.contains("Unexpected file | /campaign=7/dp=005_pressure=154/debug_scratch.tmp | deck.inp | kpis.json | restart_{step:\\d+}.bin | solver.log"), found.toString());

        /*
         * Each request for action targets the surveyed folder.
         */
        assertEquals(actionTargets.stream().filter(ASSET_GUID::equals).count(), 4L, actionTargets.toString());
    }


    /**
     * An advisory rule records the conformance score and the list of violations, with no requests for action.
     *
     * @throws Exception not expected
     */
    @Test public void testAdvisoryLayoutStandardFromRule() throws Exception
    {
        DirectoryLayoutTest.createCampaignTree(rootFolder);

        this.catalogRule("advisory", true);
        this.catalogLayout(RULE_GUID);

        List<AnnotationProperties> annotations = this.runSurvey(null, null);

        DirectoryStructureAnnotationProperties structure = getStructureAnnotation(annotations);

        assertEquals(structure.getConformanceScore(), Integer.valueOf(84));
        assertTrue(structure.getJsonProperties().contains("\"enforcementMode\":\"advisory\""), structure.getJsonProperties());
        assertTrue(structure.getJsonProperties().contains("\"offendingPath\":\"campaign=7/copy_of_dp003\""), structure.getJsonProperties());
        assertTrue(getPathViolations(annotations).isEmpty());
    }


    /**
     * A folder governed by several LayoutStandardRules is checked against each of them.  Two rules may share one
     * layout specification; a rule linked twice is checked once; and a governance rule with no layout
     * specification is ignored.  The annotations of each rule are kept apart by their subjects, even when two
     * rules find a fault with the same path.
     *
     * @throws Exception not expected
     */
    @Test public void testMultipleLayoutStandardRules() throws Exception
    {
        DirectoryLayoutTest.createCampaignTree(rootFolder);

        final String readmeRuleGUID   = "readme-rule-guid";
        final String readmeRuleName   = "LayoutStandardRule::readme-layout";
        final String advisoryRuleGUID = "advisory-rule-guid";
        final String advisoryRuleName = "LayoutStandardRule::advisory-readme-layout";
        final String readmeSpecGUID   = "readme-specification-guid";
        final String readmeSpecName   = "DataFolderLayoutSpecification::readme-layout";

        this.catalogRule(RULE_GUID, RULE_NAME, "enforced", true);
        this.catalogLayout(RULE_GUID);

        /*
         * The readme layout is the campaign layout with a README.md at the top.  It is shared by an enforced and
         * an advisory rule.  The enforced rule is linked to the folder twice.
         */
        OpenMetadataElement readmeRule = this.catalogRule(readmeRuleGUID, readmeRuleName, "enforced", true);

        this.relate(ASSET_GUID, 1, OpenMetadataType.GOVERNED_BY_RELATIONSHIP.typeName, readmeRule);
        this.catalogLayout(readmeRuleGUID, readmeSpecGUID, readmeSpecName, "README.md\n" + DirectoryLayoutTest.CAMPAIGN_TEMPLATE);
        this.catalogRule(advisoryRuleGUID, advisoryRuleName, "advisory", true);
        this.relate(advisoryRuleGUID, 1, OpenMetadataType.DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP.typeName, relatedElements.get(readmeRuleGUID + ":1:" + OpenMetadataType.DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP.typeName).get(0).getElement());

        this.catalogRule("naming-rule-guid", "NamingStandardRule::other", "enforced", false);

        List<AnnotationProperties> annotations = this.runSurvey(null, null);

        /*
         * One conformance annotation for each rule that has a layout specification.
         */
        Map<String, DirectoryStructureAnnotationProperties> structures = new HashMap<>();

        for (DirectoryStructureAnnotationProperties structure : getStructureAnnotations(annotations))
        {
            assertNull(structures.put(structure.getAnnotationSubject(), structure), "Duplicate subject " + structure.getAnnotationSubject());
        }

        assertEquals(structures.keySet(), Set.of(RULE_NAME, readmeRuleName, advisoryRuleName));
        assertEquals(structures.get(RULE_NAME).getConformanceScore(), Integer.valueOf(84));
        assertTrue(structures.get(RULE_NAME).getJsonProperties().contains("\"layoutSpecification\":\"" + SPEC_NAME + "\""), structures.get(RULE_NAME).getJsonProperties());
        assertTrue(structures.get(RULE_NAME).getJsonProperties().contains("\"violationCount\":4"), structures.get(RULE_NAME).getJsonProperties());
        assertTrue(structures.get(readmeRuleName).getJsonProperties().contains("\"layoutSpecification\":\"" + readmeSpecName + "\""), structures.get(readmeRuleName).getJsonProperties());
        assertTrue(structures.get(readmeRuleName).getJsonProperties().contains("\"enforcementMode\":\"enforced\""), structures.get(readmeRuleName).getJsonProperties());
        assertTrue(structures.get(readmeRuleName).getJsonProperties().contains("\"violationCount\":5"), structures.get(readmeRuleName).getJsonProperties());
        assertTrue(structures.get(readmeRuleName).getJsonProperties().contains("\"expectedPattern\":\"README.md\""), structures.get(readmeRuleName).getJsonProperties());
        assertTrue(structures.get(advisoryRuleName).getJsonProperties().contains("\"enforcementMode\":\"advisory\""), structures.get(advisoryRuleName).getJsonProperties());
        assertTrue(structures.get(advisoryRuleName).getJsonProperties().contains("\"violationCount\":5"), structures.get(advisoryRuleName).getJsonProperties());

        /*
         * Path violations come from the two enforced rules only.  They both find the four faults in the
         * campaign, and the readme rule also finds that README.md is missing.
         */
        List<PathViolationAnnotationProperties> violations = getPathViolations(annotations);
        Map<String, Integer>                    perRule    = new HashMap<>();
        Set<String>                             subjects   = new HashSet<>();
        Set<String>                             names      = new HashSet<>();

        for (PathViolationAnnotationProperties violation : violations)
        {
            perRule.merge(violation.getRuleViolated(), 1, Integer::sum);
            subjects.add(violation.getAnnotationType() + " | " + violation.getAnnotationSubject());
            names.add(violation.getQualifiedName());
            assertTrue(violation.getAnnotationSubject().startsWith(violation.getRuleViolated() + "::"), violation.getAnnotationSubject());
        }

        assertEquals(perRule, Map.of(RULE_NAME, 4, readmeRuleName, 5));
        assertLayoutAnnotationNamesDistinct(annotations);
        assertEquals(subjects.size(), 9, "Annotation types and subjects are not distinct: " + subjects);
        assertEquals(names.size(), 9, "Qualified names are not distinct: " + names);
        assertEquals(actionTargets.size(), 9, actionTargets.toString());
    }


    /**
     * A rule with two layout specifications is checked against both, and the subject of each annotation names
     * the specification as well as the rule.  A DirectorySchemaType attached to the folder describes the files
     * and directories that were found - it is not a layout to check against.
     *
     * @throws Exception not expected
     */
    @Test public void testRuleWithTwoSpecifications() throws Exception
    {
        DirectoryLayoutTest.createCampaignTree(rootFolder);

        final String readmeSpecName = "DataFolderLayoutSpecification::readme-layout";

        this.relate(ASSET_GUID, 1, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName,
                    this.getElement("observed-schema", OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName, List.of(OpenMetadataType.ROOT_SCHEMA_TYPE.typeName, OpenMetadataType.COMPLEX_SCHEMA_TYPE.typeName), "DirectorySchemaType::observed"));

        this.catalogRule(RULE_GUID, RULE_NAME, "enforced", true);
        this.catalogLayout(RULE_GUID);
        this.catalogLayout(RULE_GUID, "readme-specification-guid", readmeSpecName, "README.md\n" + DirectoryLayoutTest.CAMPAIGN_TEMPLATE);

        List<AnnotationProperties> annotations = this.runSurvey(null, null);

        Map<String, DirectoryStructureAnnotationProperties> structures = new HashMap<>();

        for (DirectoryStructureAnnotationProperties structure : getStructureAnnotations(annotations))
        {
            structures.put(structure.getAnnotationSubject(), structure);
        }

        assertEquals(structures.keySet(), Set.of(RULE_NAME + "::" + SPEC_NAME, RULE_NAME + "::" + readmeSpecName));
        assertTrue(structures.get(RULE_NAME + "::" + SPEC_NAME).getJsonProperties().contains("\"violationCount\":4"), structures.get(RULE_NAME + "::" + SPEC_NAME).getJsonProperties());
        assertTrue(structures.get(RULE_NAME + "::" + readmeSpecName).getJsonProperties().contains("\"violationCount\":5"), structures.get(RULE_NAME + "::" + readmeSpecName).getJsonProperties());

        List<PathViolationAnnotationProperties> violations = getPathViolations(annotations);
        Set<String>                             subjects   = new HashSet<>();

        for (PathViolationAnnotationProperties violation : violations)
        {
            assertEquals(violation.getRuleViolated(), RULE_NAME);
            subjects.add(violation.getAnnotationType() + " | " + violation.getAnnotationSubject());
        }

        assertEquals(violations.size(), 9);
        assertEquals(subjects.size(), 9, "Annotation types and subjects are not distinct: " + subjects);
        assertLayoutAnnotationNamesDistinct(annotations);
    }


    /**
     * A file whose path segment has a token separator has a name that is made up of its tokens: each has a key,
     * may be optional, and may have a description that depends on the directory that the file is in.  A file
     * whose path segment is linked to a data structure is opened, and the fields of the data structure are
     * looked for in it.
     *
     * @throws Exception not expected
     */
    @Test public void testNameGrammarAndContentChecks() throws Exception
    {
        Files.createDirectories(rootFolder.resolve("sub-01/anat"));
        Files.createDirectories(rootFolder.resolve("sub-01/func"));
        Files.createFile(rootFolder.resolve("sub-01/anat/sub-01_T1w.nii.gz"));
        Files.createFile(rootFolder.resolve("sub-01/anat/sub-01_bold.nii.gz"));
        Files.createFile(rootFolder.resolve("sub-01/func/sub-01_task-rest_bold.nii.gz"));
        Files.createFile(rootFolder.resolve("sub-01/func/sub-01_bold.nii.gz"));
        Files.createFile(rootFolder.resolve("sub-01/func/sub-02_task-rest_bold.nii.gz"));
        Files.writeString(rootFolder.resolve("dataset_description.json"), "{\"Name\":\"\",\"BIDSVersion\":\"v1\",\"Funding\":[]}");

        this.catalogRule("enforced", true);

        OpenMetadataElement specification = this.getElement(SPEC_GUID, OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName, List.of(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName), SPEC_NAME);

        this.relate(RULE_GUID, 1, OpenMetadataType.DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP.typeName, specification);

        final String scanPattern = "sub-{sub}[_task-{task}]_{suffix}{extension}";

        OpenMetadataElement description = this.getSegmentElement(new PathSegment(PathSegment.FILE, "dataset_description.json"), "dataset_description.json");
        OpenMetadataElement subject     = this.getSegmentElement(new PathSegment(PathSegment.DIRECTORY, "sub-{sub}"), "sub-{sub}");
        OpenMetadataElement datatype    = this.getSegmentElement(new PathSegment(PathSegment.DIRECTORY, "{datatype}"), "{datatype}");
        OpenMetadataElement scan        = this.getSegmentElement(new PathSegment(PathSegment.FILE, scanPattern), scanPattern);

        ElementProperties scanProperties = scan.getElementProperties();

        scanProperties = propertyHelper.addStringProperty(scanProperties, OpenMetadataProperty.TOKEN_SEPARATOR.name, "_");
        scanProperties = propertyHelper.addStringProperty(scanProperties, OpenMetadataProperty.KEY_SEPARATOR.name, "-");

        scan.setElementProperties(scanProperties);

        for (OpenMetadataElement segment : List.of(description, subject, datatype, scan))
        {
            this.relate(SPEC_GUID, 1, OpenMetadataType.PATH_GRAMMAR_RELATIONSHIP.typeName, segment);
        }

        this.relateRule(SPEC_GUID, OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName, description, "AO-root", false);
        this.relateRule(SPEC_GUID, OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName, subject, "AO-root", true);
        this.relateRule(subject.getElementGUID(), OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName, datatype, "AO-subject", true);
        this.relateRule(datatype.getElementGUID(), OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName, scan, "NG-scan", true);

        /*
         * The subject label is the same data field in the directory and in the file, so the two must agree.
         */
        OpenMetadataElement subjectField = this.getDataField("subject-field-guid", "Subject", List.of("[a-zA-Z0-9]+"), null);

        this.relateToken(subject, subjectField, "sub", 1, null, null, null, null, null, null);
        this.relateToken(datatype, this.getDataField("datatype-field-guid", "Data type", null, List.of("anat", "func")), "datatype", 1, null, null, null, null, null, null);

        this.relateToken(scan, subjectField, "sub", 1, "sub", null, null, null, null, null);
        this.relateToken(scan, this.getDataField("task-field-guid", "Task", List.of("[a-zA-Z0-9]+"), null), "task", 2, "task", true, null, null, "suffix", List.of("bold"));
        this.relateToken(scan, this.getDataField("anat-suffix-field-guid", "Anatomical suffix", null, List.of("T1w", "T2w")), "suffix", 3, null, null, "datatype", List.of("anat"), null, null);
        this.relateToken(scan, this.getDataField("func-suffix-field-guid", "Functional suffix", null, List.of("bold")), "suffix", 3, null, null, "datatype", List.of("func"), null, null);
        this.relateToken(scan, this.getDataField("extension-field-guid", "Extension", null, List.of(".nii.gz", ".nii", ".json")), "extension", 4, null, null, null, null, null, null);

        /*
         * The description file must have a version, a name and a license.
         */
        OpenMetadataElement descriptionStructure = this.getElement("description-structure-guid", OpenMetadataType.DATA_STRUCTURE.typeName, List.of(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName), "DataStructure::dataset-description");

        this.relateRule(description.getElementGUID(), OpenMetadataType.PATH_SEGMENT_CONTENT_RELATIONSHIP.typeName, descriptionStructure, "CT-description", null);

        OpenMetadataElement versionField = this.getDataField("version-field-guid", "BIDSVersion", List.of("\\d+\\.\\d+\\.\\d+"), null);
        OpenMetadataElement nameField    = this.getDataField("name-field-guid", "Name", null, null);
        OpenMetadataElement licenseField = this.getDataField("license-field-guid", "License", null, null);
        OpenMetadataElement fundingField = this.getDataField("funding-field-guid", "Funding", null, null);

        for (OpenMetadataElement requiredField : List.of(versionField, nameField, licenseField))
        {
            requiredField.setElementProperties(propertyHelper.addBooleanProperty(requiredField.getElementProperties(), OpenMetadataProperty.IS_NULLABLE.name, false));
        }

        for (OpenMetadataElement field : List.of(versionField, nameField, licenseField, fundingField))
        {
            this.relate("description-structure-guid", 1, OpenMetadataType.MEMBER_DATA_FIELD_RELATIONSHIP.typeName, field);
        }

        List<AnnotationProperties> annotations = this.runSurvey(null, null);

        Set<String> found = new HashSet<>();
        String      root  = rootFolder.toFile().getCanonicalPath();

        for (PathViolationAnnotationProperties violation : getPathViolations(annotations))
        {
            found.add(violation.getAnnotationType() + " | " + violation.getOffendingPath().substring(root.length()) + " | " + violation.getExpectedPattern() + " | " + violation.getActionProperties().get("ruleId"));
        }

        assertEquals(found, Set.of(SurveyFolderAnnotationType.MISNAMED_PATH.getName() + " | /sub-01/anat/sub-01_bold.nii.gz | " + scanPattern + " | NG-scan",
                                   SurveyFolderAnnotationType.MISNAMED_PATH.getName() + " | /sub-01/func/sub-01_bold.nii.gz | " + scanPattern + " | NG-scan",
                                   SurveyFolderAnnotationType.MISNAMED_PATH.getName() + " | /sub-01/func/sub-02_task-rest_bold.nii.gz | " + scanPattern + " | NG-scan",
                                   SurveyFolderAnnotationType.INVALID_FILE_FIELD.getName() + " | /dataset_description.json | the field BIDSVersion matching \\d+\\.\\d+\\.\\d+ | CT-description",
                                   SurveyFolderAnnotationType.INVALID_FILE_FIELD.getName() + " | /dataset_description.json | the field Name with a value | CT-description",
                                   SurveyFolderAnnotationType.MISSING_FILE_FIELD.getName() + " | /dataset_description.json | the field License with a value | CT-description"));

        assertLayoutAnnotationNamesDistinct(annotations);
    }


    /**
     * Build a data field, with a data class if it has patterns or values.
     *
     * @param guid unique identifier of the data field
     * @param displayName display name
     * @param dataPatterns regular expressions for its values (may be null)
     * @param valueList its valid values (may be null)
     * @return element
     */
    private OpenMetadataElement getDataField(String       guid,
                                             String       displayName,
                                             List<String> dataPatterns,
                                             List<String> valueList)
    {
        OpenMetadataElement dataField = this.getElement(guid, OpenMetadataType.DATA_FIELD.typeName, List.of(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName), "DataField::" + guid);

        dataField.setElementProperties(propertyHelper.addStringProperty(dataField.getElementProperties(), OpenMetadataProperty.DISPLAY_NAME.name, displayName));

        if ((dataPatterns != null) || (valueList != null))
        {
            OpenMetadataElement dataClass = this.getElement(guid + "-class", OpenMetadataType.DATA_CLASS.typeName, List.of(OpenMetadataType.DATA_VALUE_SPECIFICATION.typeName), "DataClass::" + guid);

            ElementProperties properties = dataClass.getElementProperties();

            properties = propertyHelper.addStringArrayProperty(properties, OpenMetadataProperty.DATA_PATTERNS.name, dataPatterns);
            properties = propertyHelper.addStringArrayProperty(properties, OpenMetadataProperty.VALUE_LIST.name, valueList);

            dataClass.setElementProperties(properties);

            this.relate(guid, 1, OpenMetadataType.DATA_VALUE_DEFINITION_RELATIONSHIP.typeName, dataClass);
        }

        return dataField;
    }


    /**
     * Link a path segment to the data field for one of its tokens.
     *
     * @param segmentElement the path segment
     * @param dataField the data field
     * @param tokenName name of the token
     * @param position position of the token in the name
     * @param tokenKey key of the token (may be null)
     * @param optional may the token be left out (may be null)
     * @param whenTokenName the token that decides whether this description applies (may be null)
     * @param whenValues the values of that token
     * @param requiredWhenTokenName the token that decides whether this token is required (may be null)
     * @param requiredWhenValues the values of that token
     */
    private void relateToken(OpenMetadataElement segmentElement,
                             OpenMetadataElement dataField,
                             String              tokenName,
                             int                 position,
                             String              tokenKey,
                             Boolean             optional,
                             String              whenTokenName,
                             List<String>        whenValues,
                             String              requiredWhenTokenName,
                             List<String>        requiredWhenValues)
    {
        this.relate(segmentElement.getElementGUID(), 1, OpenMetadataType.PATH_SEGMENT_TOKEN_RELATIONSHIP.typeName, dataField);

        List<RelatedMetadataElement> related = relatedElements.get(segmentElement.getElementGUID() + ":1:" + OpenMetadataType.PATH_SEGMENT_TOKEN_RELATIONSHIP.typeName);

        ElementProperties properties = propertyHelper.addStringProperty(null, OpenMetadataProperty.TOKEN_NAME.name, tokenName);

        properties = propertyHelper.addIntProperty(properties, OpenMetadataProperty.POSITION.name, position);
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.TOKEN_KEY.name, tokenKey);
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.WHEN_TOKEN_NAME.name, whenTokenName);
        properties = propertyHelper.addStringArrayProperty(properties, OpenMetadataProperty.WHEN_VALUES.name, whenValues);
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.REQUIRED_WHEN_TOKEN_NAME.name, requiredWhenTokenName);
        properties = propertyHelper.addStringArrayProperty(properties, OpenMetadataProperty.REQUIRED_WHEN_VALUES.name, requiredWhenValues);

        if (optional != null)
        {
            properties = propertyHelper.addBooleanProperty(properties, OpenMetadataProperty.OPTIONAL.name, optional);
        }

        related.get(related.size() - 1).setRelationshipProperties(properties);
    }


    /**
     * A layout specification adds the rules of the specification that it extends to its own.  A token that is
     * described by a data field takes its values from the data class of the data field; a directory with the
     * form of a segment but a value that is not allowed is misnamed.  A folder with no allowed segments is open,
     * so only its required segments are looked for; files that match an unchecked segment are not checked; and
     * a rule whose segment is not declared by the specification, or one that it extends, is ignored.
     *
     * @throws Exception not expected
     */
    @Test public void testExtendedSpecificationWithTokens() throws Exception
    {
        Files.createDirectories(rootFolder.resolve("orders/dt=2026-12-01/anything/at/all"));
        Files.createFile(rootFolder.resolve("orders/dt=2026-12-01/part-0.parquet"));
        Files.createFile(rootFolder.resolve("orders/dt=2026-12-01/notes.txt"));
        Files.createDirectories(rootFolder.resolve("orders/dt=yesterday"));
        Files.createDirectories(rootFolder.resolve("orders/tmp"));
        Files.createFile(rootFolder.resolve("orders/_SUCCESS"));
        Files.createDirectories(rootFolder.resolve("returns"));
        Files.createFile(rootFolder.resolve("unrelated.txt"));

        final String baseSpecGUID = "base-specification-guid";

        this.catalogRule("enforced", true);

        OpenMetadataElement specification = this.getElement(SPEC_GUID, OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName, List.of(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName), SPEC_NAME);
        OpenMetadataElement baseSpecification = this.getElement(baseSpecGUID, OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName, List.of(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName), "DataFolderLayoutSpecification::base");

        this.relate(RULE_GUID, 1, OpenMetadataType.DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP.typeName, specification);
        this.relate(SPEC_GUID, 1, OpenMetadataType.DATA_FOLDER_LAYOUT_EXTENSION_RELATIONSHIP.typeName, baseSpecification);

        /*
         * The specifications extend each other - a loop that must end.
         */
        this.relate(baseSpecGUID, 1, OpenMetadataType.DATA_FOLDER_LAYOUT_EXTENSION_RELATIONSHIP.typeName, specification);

        /*
         * The base specification declares the table and the partition.  The top-level folder is open: it requires
         * a table but allows anything.
         */
        OpenMetadataElement table     = this.getSegmentElement(new PathSegment(PathSegment.DIRECTORY, "{t}"), "{t}");
        OpenMetadataElement partition = this.getSegmentElement(new PathSegment(PathSegment.DIRECTORY, "dt={d}"), "dt={d}");

        this.relate(baseSpecGUID, 1, OpenMetadataType.PATH_GRAMMAR_RELATIONSHIP.typeName, table);
        this.relate(baseSpecGUID, 1, OpenMetadataType.PATH_GRAMMAR_RELATIONSHIP.typeName, partition);
        this.relateRule(baseSpecGUID, OpenMetadataType.REQUIRED_PATH_SEGMENT_RELATIONSHIP.typeName, table, "RQ-table", null);
        this.relateRule(table.getElementGUID(), OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName, partition, "AO-table", null);
        this.relateRule(table.getElementGUID(), OpenMetadataType.REQUIRED_PATH_SEGMENT_RELATIONSHIP.typeName, partition, "RQ-partition", null);

        /*
         * The partition date is a data field whose data class says what a date looks like.
         */
        OpenMetadataElement dateField = this.getElement("date-field-guid", OpenMetadataType.DATA_FIELD.typeName, List.of(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName), "DataField::partition-date");
        OpenMetadataElement dateClass = this.getElement("date-class-guid", OpenMetadataType.DATA_CLASS.typeName, List.of(OpenMetadataType.DATA_VALUE_SPECIFICATION.typeName), "DataClass::iso-date");

        dateClass.setElementProperties(propertyHelper.addStringArrayProperty(dateClass.getElementProperties(), OpenMetadataProperty.DATA_PATTERNS.name, List.of("[0-9]{4}-[0-9]{2}-[0-9]{2}")));

        this.relate(partition.getElementGUID(), 1, OpenMetadataType.PATH_SEGMENT_TOKEN_RELATIONSHIP.typeName, dateField);

        List<RelatedMetadataElement> tokens = relatedElements.get(partition.getElementGUID() + ":1:" + OpenMetadataType.PATH_SEGMENT_TOKEN_RELATIONSHIP.typeName);

        tokens.get(0).setRelationshipProperties(propertyHelper.addStringProperty(null, OpenMetadataProperty.TOKEN_NAME.name, "d"));

        this.relate("date-field-guid", 1, OpenMetadataType.DATA_VALUE_DEFINITION_RELATIONSHIP.typeName, dateClass);

        /*
         * The extension adds the marker file and the data files to the table and the partition.
         */
        OpenMetadataElement success  = this.getSegmentElement(new PathSegment(PathSegment.FILE, "_SUCCESS"), "_SUCCESS");
        OpenMetadataElement dataFile = this.getSegmentElement(new PathSegment(PathSegment.FILE, "{name}.parquet"), "{name}.parquet");
        OpenMetadataElement anything = this.getSegmentElement(new PathSegment(PathSegment.DIRECTORY, "anything"), "anything");

        this.relate(SPEC_GUID, 1, OpenMetadataType.PATH_GRAMMAR_RELATIONSHIP.typeName, success);
        this.relate(SPEC_GUID, 1, OpenMetadataType.PATH_GRAMMAR_RELATIONSHIP.typeName, dataFile);
        this.relate(SPEC_GUID, 1, OpenMetadataType.PATH_GRAMMAR_RELATIONSHIP.typeName, anything);
        this.relateRule(table.getElementGUID(), OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName, success, "AO-table", false);
        this.relateRule(partition.getElementGUID(), OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName, success, "AO-partition", false);
        this.relateRule(partition.getElementGUID(), OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName, anything, "AO-partition", false);
        this.relateRule(partition.getElementGUID(), OpenMetadataType.UNCHECKED_PATH_SEGMENT_RELATIONSHIP.typeName, dataFile, "UC-partition", null);

        /*
         * A segment that neither specification declares belongs to another layout.
         */
        this.relateRule(SPEC_GUID, OpenMetadataType.REQUIRED_PATH_SEGMENT_RELATIONSHIP.typeName,
                        this.getSegmentElement(new PathSegment(PathSegment.FILE, "MANIFEST"), "MANIFEST"), "RQ-other", null);

        List<AnnotationProperties> annotations = this.runSurvey(null, null);

        DirectoryStructureAnnotationProperties structure = getStructureAnnotation(annotations);

        assertTrue(structure.getExpression().contains("{t}/ [required]\n"), structure.getExpression());
        assertTrue(structure.getExpression().contains("{t}/dt={d}/ [multiple]\n"), structure.getExpression());
        assertTrue(structure.getExpression().contains("{t}/dt={d}/{name}.parquet [unchecked]\n"), structure.getExpression());
        assertFalse(structure.getExpression().contains("MANIFEST"), structure.getExpression());
        assertTrue(structure.getJsonProperties().contains("\"uncheckedCount\":1"), structure.getJsonProperties());

        Set<String> found = new HashSet<>();
        String      root  = rootFolder.toFile().getCanonicalPath();

        for (PathViolationAnnotationProperties violation : getPathViolations(annotations))
        {
            found.add(violation.getAnnotationType() + " | " + violation.getOffendingPath().substring(root.length()) + " | " + violation.getExpectedPattern() + " | " + violation.getActionProperties().get("ruleId"));
        }

        assertEquals(found, Set.of(SurveyFolderAnnotationType.MISNAMED_PATH.getName() + " | /orders/dt=yesterday | dt={d}/ | AO-table",
                                   SurveyFolderAnnotationType.UNEXPECTED_DIRECTORY.getName() + " | /orders/tmp | dt={d}/ | AO-table",
                                   SurveyFolderAnnotationType.UNEXPECTED_FILE.getName() + " | /orders/dt=2026-12-01/notes.txt | _SUCCESS | AO-partition",
                                   SurveyFolderAnnotationType.MISSING_REQUIRED_PATH.getName() + " | /returns | dt={d}/ | RQ-partition"));
    }


    /**
     * The LayoutStandardRules attached to the catalogued directories nested beneath the surveyed folder are
     * checked too, at every depth, against the nested directory.  Their annotations are associated with the
     * nested directory and their requests for action target it.  A catalogued directory that is not on disk is
     * skipped, and a loop in the folder hierarchy ends.
     *
     * @throws Exception not expected
     */
    @Test public void testNestedFolderLayoutStandards() throws Exception
    {
        DirectoryLayoutTest.createCampaignTree(rootFolder);

        final String root               = rootFolder.toFile().getCanonicalPath();
        final String campaignFolderGUID = "campaign-folder-guid";
        final String campaignRuleName   = "LayoutStandardRule::design-points";
        final String designFolderGUID   = "design-point-folder-guid";
        final String designRuleName     = "LayoutStandardRule::design-point";
        final String missingFolderGUID  = "missing-folder-guid";

        /*
         * The surveyed folder has the campaign layout.
         */
        this.catalogRule("enforced", true);
        this.catalogLayout(RULE_GUID);

        /*
         * campaign=7 is governed by a layout of design points: the campaign layout without the campaign
         * directory.
         */
        StringBuilder designPointsTemplate = new StringBuilder();

        for (String line : DirectoryLayoutTest.CAMPAIGN_TEMPLATE.split("\n"))
        {
            if (line.startsWith("campaign={id}/") && (! line.startsWith("campaign={id}/ ")))
            {
                designPointsTemplate.append(line.substring("campaign={id}/".length())).append("\n");
            }
        }

        OpenMetadataElement campaignFolder = this.catalogNestedFolder(ASSET_GUID, campaignFolderGUID, OpenMetadataProperty.PATH_NAME.name, root + "/campaign=7");

        this.catalogRule(campaignFolderGUID, "campaign-rule-guid", campaignRuleName, "enforced", true);
        this.catalogLayout("campaign-rule-guid", "campaign-specification-guid", "DataFolderLayoutSpecification::design-points", designPointsTemplate.toString());

        /*
         * dp=004_pressure=153 is nested in campaign=7 and is governed by a design point layout.  It is named by
         * its resourceName, and it links back to campaign=7 - a loop.
         */
        this.catalogNestedFolder(campaignFolderGUID, designFolderGUID, OpenMetadataProperty.RESOURCE_NAME.name, "dp=004_pressure=153");
        this.catalogRule(designFolderGUID, "design-rule-guid", designRuleName, "enforced", true);
        this.catalogLayout("design-rule-guid", "design-specification-guid", "DataFolderLayoutSpecification::design-point", "deck.inp\nsolver.log\nkpis.json\n");
        this.relate(designFolderGUID, 1, OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName, campaignFolder);

        /*
         * A catalogued directory that is no longer on disk is not checked.
         */
        this.catalogNestedFolder(ASSET_GUID, missingFolderGUID, OpenMetadataProperty.PATH_NAME.name, root + "/campaign=8");
        this.catalogRule(missingFolderGUID, "missing-rule-guid", "LayoutStandardRule::missing", "enforced", true);
        this.catalogLayout("missing-rule-guid", "missing-specification-guid", "DataFolderLayoutSpecification::missing", "deck.inp\n");

        List<AnnotationProperties> annotations = this.runSurvey(null, null);

        /*
         * One conformance annotation for each folder, associated with the folder it describes.
         */
        Map<String, String> structureSubjects = new HashMap<>();

        for (int i = 0; i < annotations.size(); i++)
        {
            if (annotations.get(i) instanceof DirectoryStructureAnnotationProperties structure)
            {
                assertNull(structureSubjects.put(structure.getAnnotationSubject(), String.valueOf(associatedElements.get(i))), structure.getAnnotationSubject());
                assertTrue(structure.getJsonProperties().contains("\"violationCount\":" + (designRuleName.equals(structure.getAnnotationSubject()) ? 1 : 4)), structure.getJsonProperties());
            }
        }

        assertEquals(structureSubjects, Map.of(RULE_NAME, "null", campaignRuleName, campaignFolderGUID, designRuleName, designFolderGUID));

        /*
         * The path violations of each rule are associated with, and target, the folder the rule governs, and
         * their paths are within it.
         */
        Map<String, Integer> perRule = new HashMap<>();

        for (int i = 0; i < annotations.size(); i++)
        {
            if (annotations.get(i) instanceof PathViolationAnnotationProperties violation)
            {
                perRule.merge(violation.getRuleViolated(), 1, Integer::sum);

                if (RULE_NAME.equals(violation.getRuleViolated()))
                {
                    assertNull(associatedElements.get(i));
                    assertTrue(violation.getOffendingPath().startsWith(root + "/"), violation.getOffendingPath());
                }
                else if (campaignRuleName.equals(violation.getRuleViolated()))
                {
                    assertEquals(associatedElements.get(i), campaignFolderGUID);
                    assertTrue(violation.getOffendingPath().startsWith(root + "/campaign=7/"), violation.getOffendingPath());
                }
                else
                {
                    assertEquals(associatedElements.get(i), designFolderGUID);
                    assertEquals(violation.getOffendingPath(), root + "/campaign=7/dp=004_pressure=153");
                    assertEquals(violation.getExpectedPattern(), "kpis.json");
                }
            }
        }

        assertEquals(perRule, Map.of(RULE_NAME, 4, campaignRuleName, 4, designRuleName, 1));
        assertLayoutAnnotationNamesDistinct(annotations);
        assertEquals(actionTargets.stream().filter(ASSET_GUID::equals).count(), 4L, actionTargets.toString());
        assertEquals(actionTargets.stream().filter(campaignFolderGUID::equals).count(), 4L, actionTargets.toString());
        assertEquals(actionTargets.stream().filter(designFolderGUID::equals).count(), 1L, actionTargets.toString());
        assertFalse(actionTargets.contains(missingFolderGUID), actionTargets.toString());
    }


    /**
     * A rule with no enforcement mode is enforced, and the number of path violations can be limited.
     *
     * @throws Exception not expected
     */
    @Test public void testEnforcementDefaults() throws Exception
    {
        DirectoryLayoutTest.createCampaignTree(rootFolder);

        this.catalogRule(null, true);
        this.catalogLayout(RULE_GUID);

        List<AnnotationProperties> annotations = this.runSurvey(null, "2");

        assertEquals(getStructureAnnotation(annotations).getConformanceScore(), Integer.valueOf(84));
        assertTrue(getStructureAnnotation(annotations).getJsonProperties().contains("\"violationCount\":4"));
        assertTrue(getStructureAnnotation(annotations).getJsonProperties().contains("\"enforcementMode\":\"enforced\""));
        assertEquals(getPathViolations(annotations).size(), 2);
    }


    /**
     * A governance definition with no layout specification, and a rule whose layout specification has no rules,
     * are ignored; and layoutAnalysis=NONE switches the analysis off.
     *
     * @throws Exception not expected
     */
    @Test public void testNoLayoutStandard() throws Exception
    {
        DirectoryLayoutTest.createCampaignTree(rootFolder);

        this.catalogRule("enforced", false);
        this.catalogRule("empty-rule-guid", "LayoutStandardRule::empty", "enforced", true);
        this.relate("empty-rule-guid", 1, OpenMetadataType.DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP.typeName,
                    this.getElement("empty-specification-guid", OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName, List.of(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName), "DataFolderLayoutSpecification::empty"));

        List<AnnotationProperties> annotations = this.runSurvey(null, null);

        assertNull(getStructureAnnotation(annotations));
        assertTrue(getPathViolations(annotations).isEmpty());

        relatedElements.clear();
        this.catalogRule("enforced", true);
        this.catalogLayout(RULE_GUID);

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
        assertEquals(new FolderLayoutValidator(DirectoryLayout.fromTemplate(structure.getProposedTemplate()).toSpecification()).validate(rootFolder.toFile()).getViolations().size(), 3);
    }


    /**
     * A path segment with a pattern that is not valid stops the layout analysis but not the survey.
     *
     * @throws Exception not expected
     */
    @Test public void testInvalidLayout() throws Exception
    {
        DirectoryLayoutTest.createCampaignTree(rootFolder);

        OpenMetadataElement specification = this.getElement(SPEC_GUID, OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName, List.of(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName), SPEC_NAME);
        OpenMetadataElement segment       = this.getSegmentElement(new PathSegment(PathSegment.FILE, "ok"), "run_{n");

        this.catalogRule("enforced", true);
        this.relate(RULE_GUID, 1, OpenMetadataType.DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP.typeName, specification);
        this.relate(SPEC_GUID, 1, OpenMetadataType.PATH_GRAMMAR_RELATIONSHIP.typeName, segment);
        this.relateRule(SPEC_GUID, OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName, segment, "allowed:ok", null);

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
        this.catalogRule(RULE_GUID, RULE_NAME, enforcementMode, layoutStandardRule);
    }


    /**
     * Link a governance definition to the folder with GovernedBy.
     *
     * @param ruleGUID unique identifier of the rule
     * @param ruleName qualified name of the rule
     * @param enforcementMode enforcement mode of the rule
     * @param layoutStandardRule is it a LayoutStandardRule (true) or another kind of governance rule (false)?
     * @return the rule
     */
    private OpenMetadataElement catalogRule(String  ruleGUID,
                                            String  ruleName,
                                            String  enforcementMode,
                                            boolean layoutStandardRule)
    {
        return this.catalogRule(ASSET_GUID, ruleGUID, ruleName, enforcementMode, layoutStandardRule);
    }


    /**
     * Link a governance definition to a folder with GovernedBy.
     *
     * @param folderGUID unique identifier of the folder
     * @param ruleGUID unique identifier of the rule
     * @param ruleName qualified name of the rule
     * @param enforcementMode enforcement mode of the rule
     * @param layoutStandardRule is it a LayoutStandardRule (true) or another kind of governance rule (false)?
     * @return the rule
     */
    private OpenMetadataElement catalogRule(String  folderGUID,
                                            String  ruleGUID,
                                            String  ruleName,
                                            String  enforcementMode,
                                            boolean layoutStandardRule)
    {
        OpenMetadataElement rule = this.getElement(ruleGUID,
                                                   layoutStandardRule ? OpenMetadataType.LAYOUT_STANDARD_RULE.typeName : OpenMetadataType.NAMING_STANDARD_RULE.typeName,
                                                   List.of(OpenMetadataType.GOVERNANCE_RULE.typeName, OpenMetadataType.GOVERNANCE_DEFINITION.typeName),
                                                   ruleName);

        rule.setElementProperties(propertyHelper.addStringProperty(rule.getElementProperties(), OpenMetadataProperty.ENFORCEMENT_MODE.name, enforcementMode));

        this.relate(folderGUID, 1, OpenMetadataType.GOVERNED_BY_RELATIONSHIP.typeName, rule);

        return rule;
    }


    /**
     * Catalog a FileFolder for a directory nested in another, linked to its parent with FolderHierarchy.
     *
     * @param parentGUID unique identifier of the parent folder
     * @param folderGUID unique identifier of the nested folder
     * @param propertyName property that holds its name: pathName or resourceName
     * @param pathName path name of the nested folder
     * @return the folder
     */
    private OpenMetadataElement catalogNestedFolder(String parentGUID,
                                                    String folderGUID,
                                                    String propertyName,
                                                    String pathName)
    {
        OpenMetadataElement folder = this.getElement(folderGUID, OpenMetadataType.FILE_FOLDER.typeName, List.of(OpenMetadataType.DATA_STORE.typeName, OpenMetadataType.ASSET.typeName), "FileFolder::" + pathName);

        folder.setElementProperties(propertyHelper.addStringProperty(folder.getElementProperties(), propertyName, pathName));

        this.relate(parentGUID, 1, OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName, folder);

        return folder;
    }


    /**
     * Catalog the campaign layout as the DataFolderLayoutSpecification of a rule.
     *
     * @param ruleGUID the rule
     */
    private void catalogLayout(String ruleGUID)
    {
        this.catalogLayout(ruleGUID, SPEC_GUID, SPEC_NAME, DirectoryLayoutTest.CAMPAIGN_TEMPLATE);
    }


    /**
     * Catalog a layout as a DataFolderLayoutSpecification with its PathSegmentSpecifications, in the way that
     * the Adopt Directory Layout governance action stores it.
     *
     * @param ruleGUID the rule
     * @param specificationGUID unique identifier of the DataFolderLayoutSpecification
     * @param specificationName qualified name of the DataFolderLayoutSpecification
     * @param template the layout
     */
    private void catalogLayout(String ruleGUID,
                               String specificationGUID,
                               String specificationName,
                               String template)
    {
        OpenMetadataElement specification = this.getElement(specificationGUID, OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName, List.of(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName), specificationName);

        this.relate(ruleGUID, 1, OpenMetadataType.DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP.typeName, specification);

        this.catalogSegments(specificationGUID, specificationGUID, "", DirectoryLayout.fromTemplate(template).getSegments());
    }


    /**
     * Catalog a list of segments, and the segments nested in them.
     *
     * @param specificationGUID the specification that declares the segments
     * @param folderGUID the specification or the path segment of the folder that the segments are expected in
     * @param parentPath path pattern of the folder, ending in / unless it is empty
     * @param segments segments to catalog
     */
    private void catalogSegments(String            specificationGUID,
                                 String            folderGUID,
                                 String            parentPath,
                                 List<PathSegment> segments)
    {
        /*
         * The segments are stored in reverse order, as a repository may return them in any order.
         */
        for (int i = segments.size() - 1; i >= 0; i--)
        {
            PathSegment         segment        = segments.get(i);
            String              path           = parentPath + segment.getNamePattern() + (segment.isDirectory() ? "/" : "");
            OpenMetadataElement segmentElement = this.getSegmentElement(segment, segment.getNamePattern());

            this.relate(specificationGUID, 1, OpenMetadataType.PATH_GRAMMAR_RELATIONSHIP.typeName, segmentElement);
            this.relateRule(folderGUID, OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName, segmentElement, DirectoryLayout.getAllowedRuleId(path), segment.isMultiple());

            if (segment.isRequired())
            {
                this.relateRule(folderGUID, OpenMetadataType.REQUIRED_PATH_SEGMENT_RELATIONSHIP.typeName, segmentElement, DirectoryLayout.getRequiredRuleId(path), null);
            }

            this.catalogSegments(specificationGUID, segmentElement.getElementGUID(), path, segment.getChildren());
        }
    }


    /**
     * Link a path segment to the folder that a rule applies to.
     *
     * @param folderGUID the specification or the path segment of the folder
     * @param relationshipTypeName AllowedPathSegment, RequiredPathSegment or UncheckedPathSegment
     * @param segmentElement the path segment
     * @param label identifier of the rule
     * @param multiple may more than one file or directory match (null to leave it out)
     */
    private void relateRule(String              folderGUID,
                            String              relationshipTypeName,
                            OpenMetadataElement segmentElement,
                            String              label,
                            Boolean             multiple)
    {
        this.relate(folderGUID, 1, relationshipTypeName, segmentElement);

        List<RelatedMetadataElement> related = relatedElements.get(folderGUID + ":1:" + relationshipTypeName);

        ElementProperties properties = propertyHelper.addStringProperty(null, OpenMetadataProperty.LABEL.name, label);

        if (multiple != null)
        {
            properties = propertyHelper.addBooleanProperty(properties, OpenMetadataProperty.MULTIPLE.name, multiple);
        }

        related.get(related.size() - 1).setRelationshipProperties(properties);
    }


    /**
     * Build the element for a PathSegmentSpecification.
     *
     * @param segment description of the segment
     * @param namePattern name pattern to store
     * @return element
     */
    private OpenMetadataElement getSegmentElement(PathSegment segment,
                                                  String      namePattern)
    {
        OpenMetadataElement segmentElement = this.getElement("segment-" + (++elementCount),
                                                             OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName,
                                                             List.of(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName),
                                                             "PathSegmentSpecification::" + elementCount);

        ElementProperties properties = segmentElement.getElementProperties();

        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.DISPLAY_NAME.name, segment.getNamePattern());
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.SEGMENT_TYPE.name, segment.getSegmentType());
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.NAME_PATTERN.name, namePattern);
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.ARTIFACT_ROLE.name, segment.getArtifactRole());

        segmentElement.setElementProperties(properties);

        return segmentElement;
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
     * Return the directory structure annotations.
     *
     * @param annotations annotations stored by the survey
     * @return list of annotations
     */
    private static List<DirectoryStructureAnnotationProperties> getStructureAnnotations(List<AnnotationProperties> annotations)
    {
        List<DirectoryStructureAnnotationProperties> structureAnnotations = new ArrayList<>();

        for (AnnotationProperties annotation : annotations)
        {
            if (annotation instanceof DirectoryStructureAnnotationProperties directoryStructureAnnotation)
            {
                structureAnnotations.add(directoryStructureAnnotation);
            }
        }

        return structureAnnotations;
    }


    /**
     * Check that the layout annotations have qualified names that are distinct without their timestamp.  The
     * repository refuses a second element with the same qualified name, and the timestamp is the same for
     * annotations written in the same millisecond - which this mocked store does not detect on its own.
     *
     * @param annotations annotations stored by the survey
     */
    private static void assertLayoutAnnotationNamesDistinct(List<AnnotationProperties> annotations)
    {
        Set<String> names  = new HashSet<>();
        int         layout = 0;

        for (AnnotationProperties annotation : annotations)
        {
            if ((annotation instanceof DirectoryStructureAnnotationProperties) || (annotation instanceof PathViolationAnnotationProperties))
            {
                layout++;
                names.add(annotation.getQualifiedName().replaceAll("::\\d+$", ""));
            }
        }

        assertEquals(names.size(), layout, "Qualified names that differ only by timestamp: " + names);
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
        associatedElements.clear();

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
                     associatedElements.add(invocation.getArgument(1));
                     return "annotation-guid-" + annotations.size();
                 }).when(annotationStore).addAnnotation(any(AnnotationProperties.class), nullable(String.class));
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
