/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.filesfvt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.AdoptDirectoryLayoutActionTarget;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.AdoptDirectoryLayoutGuard;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.AdoptDirectoryLayoutRequestParameter;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.FolderRequestParameter;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.DirectoryLayoutCataloguer;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.DirectoryLayout;
import org.odpi.openmetadata.contentpacks.core.RequestTypeDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opengovernance.properties.EngineActionElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ConnectorContextBase;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.FolderLayoutClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.GovernanceDefinitionClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ActivityStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.LayoutStandardRuleProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.DirectoryStructureAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.PathViolationAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyFolderAnnotationType;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * DirectoryLayoutSurveyFVT checks the folder survey's analysis of directory layouts against a running server.
 * <br><br>
 * The first test gives a directory a layout standard - a LayoutStandardRule linked to the folder with
 * GovernedBy, with a DataFolderLayoutSpecification and its PathSegmentSpecifications - and surveys a simulation
 * campaign that breaks it in four known ways.  It checks the conformance score and that each violation is
 * raised as a PathViolationAnnotation.
 * <br><br>
 * The second test surveys a vendor archive that has no layout standard and asks for one to be proposed: 9 of
 * its 12 runs have the same structure.  It then adopts the proposal as the directory's layout, surveys again,
 * and checks that the three runs that differ are now counted as violations.
 * <br><br>
 * The fourth test governs one directory with several LayoutStandardRules, and two of the directories nested in
 * it with rules of their own.  The nested directories are catalogued and linked with FolderHierarchy, as the
 * folder cataloguer links them.  It checks that every rule is evaluated against the directory it governs, and
 * that the results for a nested directory are associated with, and target, that directory.
 * <br><br>
 * Everything is created through the same clients that a connector uses, so the tests also show that the new
 * types can be created, linked and read back through the open metadata services.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class DirectoryLayoutSurveyFVT
{
    /*
     * Adopt Directory Layout gives a layout this version unless it is told otherwise.  The version is part of
     * the qualified name of the layout specification.
     */
    private static final String LAYOUT_VERSION = "1.0";

    private static final RequestTypeDefinition CREATE_FILE_FOLDER = RequestTypeDefinition.CREATE_FILE_FOLDER;
    private static final RequestTypeDefinition SURVEY_FOLDER      = RequestTypeDefinition.SURVEY_FOLDER;
    private static final RequestTypeDefinition ADOPT_LAYOUT       = RequestTypeDefinition.ADOPT_DIRECTORY_LAYOUT;

    /**
     * The layout for the campaign folder.  The first four lines describe what every folder under test is given
     * by the suite; the rest describe the campaign.
     */
    private static final String CAMPAIGN_TEMPLATE = """
            measurements.csv
            notes.txt
            settings.json
            nested/
            campaign={id}/ [multiple]
            campaign={id}/dp={n}_pressure={p}/ [multiple]
            campaign={id}/dp={n}_pressure={p}/deck.inp [role=input deck]
            campaign={id}/dp={n}_pressure={p}/solver.log [role=solver log]
            campaign={id}/dp={n}_pressure={p}/kpis.json [role=results summary]
            campaign={id}/dp={n}_pressure={p}/restart_{step:\\d+}.bin [optional] [multiple]
            """;


    @Test
    @DisplayName("A directory is checked against its layout standard and each violation is raised as a request for action")
    public void testEnforcedLayoutStandard() throws Exception
    {
        File folder = FilesFvtTestSupport.folderUnderTest("layout");

        createCampaignTree(folder);

        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();

        String ruleQualifiedName   = OpenMetadataType.LAYOUT_STANDARD_RULE.typeName + "::" + FilesFvtTestSupport.TEST_MARKER + "-campaign-layout";
        String specificationName          = OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName + "::" + FilesFvtTestSupport.TEST_MARKER + "-campaign-layout";
        String specificationQualifiedName = DirectoryLayoutCataloguer.getVersionedQualifiedName(specificationName, LAYOUT_VERSION);

        String folderAssetGUID   = null;
        String ruleGUID          = null;
        String specificationGUID = null;

        try
        {
            folderAssetGUID = catalogueFolder(openMetadataStore, folder);

            /*
             * The layout standard: a rule that governs the folder, with a layout specification that could be
             * shared with other folders.
             */
            GovernanceDefinitionClient ruleClient = context.getGovernanceDefinitionClient(OpenMetadataType.LAYOUT_STANDARD_RULE.typeName);

            NewElementOptions newElementOptions = new NewElementOptions(ruleClient.getMetadataSourceOptions());

            newElementOptions.setIsOwnAnchor(true);

            LayoutStandardRuleProperties ruleProperties = new LayoutStandardRuleProperties();

            ruleProperties.setQualifiedName(ruleQualifiedName);
            ruleProperties.setDisplayName("Simulation campaign layout");
            ruleProperties.setDescription("Each campaign holds one directory for each design point, with its deck, log and KPIs.");
            ruleProperties.setEnforcementMode("enforced");

            ruleGUID = ruleClient.createGovernanceDefinition(newElementOptions, null, ruleProperties, null);

            specificationGUID = new DirectoryLayoutCataloguer(context).catalogLayout(specificationName,
                                                                                     LAYOUT_VERSION,
                                                                                     "Simulation campaign layout",
                                                                                     "Layout of a simulation campaign directory.",
                                                                                     DirectoryLayout.fromTemplate(CAMPAIGN_TEMPLATE));

            FolderLayoutClient folderLayoutClient = context.getFolderLayoutClient();

            folderLayoutClient.linkDataFolderLayoutDefinition(ruleGUID, specificationGUID, folderLayoutClient.getMakeAnchorOptions(false), null);

            ruleClient.addGovernanceDefinitionToElement(folderAssetGUID, ruleGUID, ruleClient.getMakeAnchorOptions(false), null);

            /*
             * The rule is read back as a LayoutStandardRule with its enforcement mode.
             */
            OpenMetadataRootElement retrievedRule = ruleClient.getGovernanceDefinitionByGUID(ruleGUID, ruleClient.getGetOptions());

            assertInstanceOf(LayoutStandardRuleProperties.class, retrievedRule.getProperties());
            assertEquals("enforced", ((LayoutStandardRuleProperties) retrievedRule.getProperties()).getEnforcementMode());

            /*
             * Survey the folder.
             */
            List<OpenMetadataElement> annotations = survey(openMetadataStore, folderAssetGUID, new HashMap<>());

            OpenMetadataElement structureAnnotation = getSingleAnnotation(annotations, OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName);

            assertNotNull(structureAnnotation, "The survey of a folder with a layout standard produced no " + OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName);

            OpenMetadataRootElement structure = context.getAnnotationClient().getAnnotationByGUID(structureAnnotation.getElementGUID(), context.getAnnotationClient().getGetOptions());

            DirectoryStructureAnnotationProperties structureProperties = assertInstanceOf(DirectoryStructureAnnotationProperties.class, structure.getProperties());

            /*
             * 30 checks: the 4 entries the suite gives every folder, the campaign, its 7 directories, the 17
             * files in the 5 well-named design points and the missing kpis.json.  4 violations.
             */
            assertEquals(SurveyFolderAnnotationType.DIRECTORY_LAYOUT_CONFORMANCE.getName(), structureProperties.getAnnotationType());
            assertEquals(86, structureProperties.getConformanceScore(), "Unexpected conformance score.  Details: " + structureProperties.getJsonProperties());
            assertNull(structureProperties.getProposedTemplate());
            assertTrue(structureProperties.getJsonProperties().contains("\"violationCount\":4"), structureProperties.getJsonProperties());
            assertTrue(structureProperties.getJsonProperties().contains("\"rule\":\"" + ruleQualifiedName + "\""), structureProperties.getJsonProperties());
            assertTrue(structureProperties.getJsonProperties().contains("\"layoutSpecification\":\"" + specificationQualifiedName + "\""), structureProperties.getJsonProperties());

            /*
             * The four violations.
             */
            Set<String> found = new HashSet<>();

            for (OpenMetadataElement annotation : annotations)
            {
                if (OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName.equals(annotation.getType().getTypeName()))
                {
                    OpenMetadataRootElement violation = context.getAnnotationClient().getAnnotationByGUID(annotation.getElementGUID(), context.getAnnotationClient().getGetOptions());

                    PathViolationAnnotationProperties violationProperties = assertInstanceOf(PathViolationAnnotationProperties.class, violation.getProperties());

                    assertEquals(ruleQualifiedName, violationProperties.getRuleViolated());
                    assertTrue(violationProperties.getOffendingPath().startsWith(folder.getCanonicalPath()), violationProperties.getOffendingPath());

                    found.add(violationProperties.getActionRequested() + " | " + violationProperties.getOffendingPath().substring(folder.getCanonicalPath().length()) + " | " + violationProperties.getExpectedPattern());

                    /*
                     * The request for action targets the surveyed folder.
                     */
                    assertEquals(folderAssetGUID,
                                 FilesFvtTestSupport.getRelatedGUID(openMetadataStore, annotation.getElementGUID(), OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName));
                }
            }

            assertEquals(Set.of("Required file or directory is missing | /campaign=7/dp=004_pressure=153 | kpis.json",
                                "Unexpected directory | /campaign=7/dp_006_pressure152 | dp={n}_pressure={p}/",
                                "Unexpected directory | /campaign=7/copy_of_dp003 | dp={n}_pressure={p}/",
                                "Unexpected file | /campaign=7/dp=005_pressure=154/debug_scratch.tmp | deck.inp | kpis.json | restart_{step:\\d+}.bin | solver.log"),
                         found);

            /*
             * A second survey of the unchanged directory reports the same annotations rather than new ones.
             */
            List<OpenMetadataElement> secondAnnotations = survey(openMetadataStore, folderAssetGUID, new HashMap<>());

            assertEquals(structureAnnotation.getElementGUID(),
                         getSingleAnnotation(secondAnnotations, OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName).getElementGUID(),
                         "The second survey created a new directory structure annotation for an unchanged directory.");
            assertEquals(getGUIDs(annotations, OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName),
                         getGUIDs(secondAnnotations, OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName),
                         "The second survey created new path violation annotations for an unchanged directory.");
        }
        finally
        {
            purge(openMetadataStore, folderAssetGUID);
            purge(openMetadataStore, ruleGUID);
            purge(openMetadataStore, specificationGUID);
        }
    }


    @Test
    @DisplayName("Every layout standard rule is evaluated, including the rules of catalogued nested directories")
    public void testMultipleAndNestedLayoutStandards() throws Exception
    {
        File folder         = FilesFvtTestSupport.folderUnderTest("layoutnested");
        File campaignFolder = new File(folder, "campaign=7");
        File designFolder   = new File(campaignFolder, "dp=004_pressure=153");

        createCampaignTree(folder);

        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();
        String               namePrefix        = FilesFvtTestSupport.TEST_MARKER + "-nested-";

        String campaignRuleName  = OpenMetadataType.LAYOUT_STANDARD_RULE.typeName + "::" + namePrefix + "campaign";
        String readmeRuleName    = OpenMetadataType.LAYOUT_STANDARD_RULE.typeName + "::" + namePrefix + "readme";
        String advisoryRuleName  = OpenMetadataType.LAYOUT_STANDARD_RULE.typeName + "::" + namePrefix + "readme-advisory";
        String designPtsRuleName = OpenMetadataType.LAYOUT_STANDARD_RULE.typeName + "::" + namePrefix + "design-points";
        String designPtRuleName  = OpenMetadataType.LAYOUT_STANDARD_RULE.typeName + "::" + namePrefix + "design-point";

        /*
         * The design points layout is the campaign layout without the campaign directory, for campaign=7 itself.
         */
        StringBuilder designPointsTemplate = new StringBuilder();

        for (String line : CAMPAIGN_TEMPLATE.split("\n"))
        {
            if (line.startsWith("campaign={id}/") && (! line.startsWith("campaign={id}/ ")))
            {
                designPointsTemplate.append(line.substring("campaign={id}/".length())).append("\n");
            }
        }

        List<String> createdGUIDs = new ArrayList<>();

        String folderAssetGUID    = null;
        String campaignFolderGUID = null;
        String designFolderGUID   = null;

        try
        {
            folderAssetGUID = catalogueFolder(openMetadataStore, folder);
            createdGUIDs.add(folderAssetGUID);

            /*
             * The nested directories are catalogued from the same template and linked with FolderHierarchy - the
             * call the folder cataloguer makes - so each has the pathName the cataloguer would give it.
             */
            AssetClient folderClient = context.getAssetClient(OpenMetadataType.FILE_FOLDER.typeName);

            campaignFolderGUID = catalogueFolder(openMetadataStore, campaignFolder);
            createdGUIDs.add(campaignFolderGUID);
            folderClient.linkFolderHierarchy(folderAssetGUID, campaignFolderGUID, folderClient.getMakeAnchorOptions(false), null);

            designFolderGUID = catalogueFolder(openMetadataStore, designFolder);
            createdGUIDs.add(designFolderGUID);
            folderClient.linkFolderHierarchy(campaignFolderGUID, designFolderGUID, folderClient.getMakeAnchorOptions(false), null);

            /*
             * Three rules govern the surveyed directory.  The campaign rule finds the four faults in the
             * campaign.  The readme rule asks for a README.md as well, so it finds five.  The advisory rule
             * shares the readme layout and raises no requests for action.
             */
            String campaignSpecificationGUID = catalogLayout(context, namePrefix + "campaign", CAMPAIGN_TEMPLATE);
            String readmeSpecificationGUID   = catalogLayout(context, namePrefix + "readme", "README.md\n" + CAMPAIGN_TEMPLATE);

            createdGUIDs.add(campaignSpecificationGUID);
            createdGUIDs.add(readmeSpecificationGUID);

            createdGUIDs.add(createRule(context, folderAssetGUID, campaignRuleName, "enforced", campaignSpecificationGUID));
            createdGUIDs.add(createRule(context, folderAssetGUID, readmeRuleName, "enforced", readmeSpecificationGUID));
            createdGUIDs.add(createRule(context, folderAssetGUID, advisoryRuleName, "advisory", readmeSpecificationGUID));

            /*
             * campaign=7 is governed by the design points layout (the same four faults, found from inside it), and
             * dp=004_pressure=153, nested in campaign=7, by a design point layout (its missing kpis.json).
             */
            String designPointsSpecificationGUID = catalogLayout(context, namePrefix + "design-points", designPointsTemplate.toString());
            String designPointSpecificationGUID  = catalogLayout(context, namePrefix + "design-point", "deck.inp\nsolver.log\nkpis.json\n");

            createdGUIDs.add(designPointsSpecificationGUID);
            createdGUIDs.add(designPointSpecificationGUID);

            createdGUIDs.add(createRule(context, campaignFolderGUID, designPtsRuleName, "enforced", designPointsSpecificationGUID));
            createdGUIDs.add(createRule(context, designFolderGUID, designPtRuleName, "enforced", designPointSpecificationGUID));

            List<OpenMetadataElement> annotations = survey(openMetadataStore, folderAssetGUID, new HashMap<>());

            /*
             * One conformance annotation for each rule, associated with the directory the rule governs.
             */
            Map<String, String> expectedFolders = Map.of(campaignRuleName, folderAssetGUID,
                                                         readmeRuleName, folderAssetGUID,
                                                         advisoryRuleName, folderAssetGUID,
                                                         designPtsRuleName, campaignFolderGUID,
                                                         designPtRuleName, designFolderGUID);
            Map<String, Integer> expectedViolations = Map.of(campaignRuleName, 4,
                                                             readmeRuleName, 5,
                                                             advisoryRuleName, 5,
                                                             designPtsRuleName, 4,
                                                             designPtRuleName, 1);
            Set<String>          conformanceRules   = new HashSet<>();

            for (OpenMetadataElement annotation : annotations)
            {
                if (OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName.equals(annotation.getType().getTypeName()))
                {
                    DirectoryStructureAnnotationProperties properties =
                            assertInstanceOf(DirectoryStructureAnnotationProperties.class,
                                             context.getAnnotationClient().getAnnotationByGUID(annotation.getElementGUID(), context.getAnnotationClient().getGetOptions()).getProperties());

                    String ruleName = properties.getAnnotationSubject();

                    assertEquals(SurveyFolderAnnotationType.DIRECTORY_LAYOUT_CONFORMANCE.getName(), properties.getAnnotationType());
                    assertTrue(expectedFolders.containsKey(ruleName), "Unexpected conformance annotation for " + ruleName);
                    assertTrue(conformanceRules.add(ruleName), "More than one conformance annotation for " + ruleName);
                    assertTrue(properties.getJsonProperties().contains("\"rule\":\"" + ruleName + "\""), properties.getJsonProperties());
                    assertTrue(properties.getJsonProperties().contains("\"violationCount\":" + expectedViolations.get(ruleName) + ","), properties.getJsonProperties());
                    assertEquals(expectedFolders.get(ruleName),
                                 FilesFvtTestSupport.getRelatedGUID(openMetadataStore, annotation.getElementGUID(), OpenMetadataType.ASSOCIATED_ANNOTATION_RELATIONSHIP.typeName),
                                 "The conformance annotation for " + ruleName + " describes the wrong directory.");
                }
            }

            assertEquals(expectedFolders.keySet(), conformanceRules, "Not every layout standard rule was evaluated.");

            /*
             * The path violations of the enforced rules, each targeting and describing the directory its rule
             * governs, with an offending path inside that directory.
             */
            Map<String, Integer> violationsPerRule = new HashMap<>();
            Set<String>          designPointFaults = new HashSet<>();

            for (OpenMetadataElement annotation : annotations)
            {
                if (OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName.equals(annotation.getType().getTypeName()))
                {
                    PathViolationAnnotationProperties properties =
                            assertInstanceOf(PathViolationAnnotationProperties.class,
                                             context.getAnnotationClient().getAnnotationByGUID(annotation.getElementGUID(), context.getAnnotationClient().getGetOptions()).getProperties());

                    String ruleName     = properties.getRuleViolated();
                    String governedGUID = expectedFolders.get(ruleName);
                    File   governedDir  = governedGUID.equals(designFolderGUID) ? designFolder : governedGUID.equals(campaignFolderGUID) ? campaignFolder : folder;

                    violationsPerRule.merge(ruleName, 1, Integer::sum);

                    assertTrue(properties.getOffendingPath().startsWith(governedDir.getCanonicalPath()),
                               ruleName + " reported a path outside the directory it governs: " + properties.getOffendingPath());
                    assertEquals(governedGUID,
                                 FilesFvtTestSupport.getRelatedGUID(openMetadataStore, annotation.getElementGUID(), OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName),
                                 "The request for action from " + ruleName + " targets the wrong directory.");
                    assertEquals(governedGUID,
                                 FilesFvtTestSupport.getRelatedGUID(openMetadataStore, annotation.getElementGUID(), OpenMetadataType.ASSOCIATED_ANNOTATION_RELATIONSHIP.typeName),
                                 "The path violation from " + ruleName + " describes the wrong directory.");

                    if (designPtRuleName.equals(ruleName))
                    {
                        designPointFaults.add(properties.getActionRequested() + " | " + properties.getExpectedPattern());
                    }
                }
            }

            assertEquals(Map.of(campaignRuleName, 4, readmeRuleName, 5, designPtsRuleName, 4, designPtRuleName, 1),
                         violationsPerRule,
                         "Path violations per rule.");
            assertEquals(Set.of("Required file or directory is missing | kpis.json"), designPointFaults);

            /*
             * A second survey of the unchanged tree reports the same annotations rather than new ones - the
             * annotations of different rules and different directories are kept apart.
             */
            List<OpenMetadataElement> secondAnnotations = survey(openMetadataStore, folderAssetGUID, new HashMap<>());

            assertEquals(getGUIDs(annotations, OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName),
                         getGUIDs(secondAnnotations, OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName),
                         "The second survey created new conformance annotations for an unchanged tree.");
            assertEquals(getGUIDs(annotations, OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName),
                         getGUIDs(secondAnnotations, OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName),
                         "The second survey created new path violation annotations for an unchanged tree.");
        }
        finally
        {
            for (String guid : createdGUIDs)
            {
                purge(openMetadataStore, guid);
            }
        }
    }


    @Test
    @DisplayName("A layout is proposed for a directory with no layout standard, and can then be adopted")
    public void testProposedLayout() throws Exception
    {
        File folder = FilesFvtTestSupport.folderUnderTest("layoutproposal");

        createVendorArchive(folder);

        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();

        String specificationQualifiedName = OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName + "::" + FilesFvtTestSupport.folderAssetQualifiedName(folder) + "::" + LAYOUT_VERSION;

        String folderAssetGUID   = null;
        String ruleGUID          = null;
        String specificationGUID = null;

        try
        {
            folderAssetGUID = catalogueFolder(openMetadataStore, folder);

            /*
             * There is nothing to adopt until a survey has proposed a layout.
             */
            EngineActionElement adoption = adoptLayout(folderAssetGUID, new HashMap<>());

            assertEquals(ActivityStatus.INVALID, adoption.getActionStatus(), adoption.getCompletionMessage());
            assertEquals(List.of(AdoptDirectoryLayoutGuard.NO_PROPOSED_LAYOUT.getName()), adoption.getCompletionGuards());

            /*
             * By default a folder with no layout standard has no layout analysis.
             */
            List<OpenMetadataElement> annotations = survey(openMetadataStore, folderAssetGUID, new HashMap<>());

            assertNull(getSingleAnnotation(annotations, OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName));

            /*
             * Ask for a proposal.
             */
            Map<String, String> requestParameters = new HashMap<>();

            requestParameters.put(FolderRequestParameter.LAYOUT_ANALYSIS.getName(), "VALIDATE_OR_PROPOSE");

            annotations = survey(openMetadataStore, folderAssetGUID, requestParameters);

            OpenMetadataElement structureAnnotation = getSingleAnnotation(annotations, OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName);

            assertNotNull(structureAnnotation, "No layout was proposed for the vendor archive.");

            DirectoryStructureAnnotationProperties proposal =
                    assertInstanceOf(DirectoryStructureAnnotationProperties.class,
                                     context.getAnnotationClient().getAnnotationByGUID(structureAnnotation.getElementGUID(), context.getAnnotationClient().getGetOptions()).getProperties());

            assertEquals(SurveyFolderAnnotationType.PROPOSED_DIRECTORY_LAYOUT.getName(), proposal.getAnnotationType());
            assertEquals(75, proposal.getHomogeneity(), "9 of the 12 runs have the same structure.  Details: " + proposal.getJsonProperties());
            assertEquals(75, proposal.getConfidence());
            assertNull(proposal.getConformanceScore());
            assertTrue(proposal.getProposedTemplate().contains("run_{n:\\d+}/ [multiple]\n"), proposal.getProposedTemplate());
            assertTrue(proposal.getProposedTemplate().contains("run_{n:\\d+}/report.pdf\n"), proposal.getProposedTemplate());
            assertTrue(proposal.getJsonProperties().contains("\"memberCount\":12,\"matchingCount\":9,\"outliers\":[\"run_004\",\"run_009\",\"run_011\"]"), proposal.getJsonProperties());
            assertTrue(getGUIDs(annotations, OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName).isEmpty(), "A proposal must not raise violations.");

            /*
             * A steward who wants a more uniform directory than this one is turned down.
             */
            Map<String, String> adoptionParameters = new HashMap<>();

            adoptionParameters.put(AdoptDirectoryLayoutRequestParameter.MINIMUM_HOMOGENEITY.getName(), "90");

            adoption = adoptLayout(folderAssetGUID, adoptionParameters);

            assertEquals(ActivityStatus.INVALID, adoption.getActionStatus(), adoption.getCompletionMessage());
            assertEquals(List.of(AdoptDirectoryLayoutGuard.HOMOGENEITY_TOO_LOW.getName()), adoption.getCompletionGuards());
            assertNull(FilesFvtTestSupport.getRelatedGUID(openMetadataStore, folderAssetGUID, OpenMetadataType.GOVERNED_BY_RELATIONSHIP.typeName),
                       "The folder is governed by a layout although its proposal was turned down.");

            /*
             * The steward adopts the proposal as the layout for this directory.  With no enforcement mode the
             * rule is advisory: the three runs that differ are counted but no requests for action are raised.
             */
            adoption = adoptLayout(folderAssetGUID, new HashMap<>());

            assertEquals(ActivityStatus.COMPLETED, adoption.getActionStatus(), adoption.getCompletionMessage());
            assertEquals(List.of(AdoptDirectoryLayoutGuard.LAYOUT_ADOPTED.getName()), adoption.getCompletionGuards());

            ruleGUID = FilesFvtTestSupport.getRelatedGUID(openMetadataStore, folderAssetGUID, OpenMetadataType.GOVERNED_BY_RELATIONSHIP.typeName);

            assertNotNull(ruleGUID, "The folder is not governed by a new rule.");

            specificationGUID = FilesFvtTestSupport.getRelatedGUID(openMetadataStore, ruleGUID, OpenMetadataType.DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP.typeName);

            assertNotNull(specificationGUID, "The new rule has no layout specification.");
            assertEquals(specificationQualifiedName,
                         FilesFvtTestSupport.getStringProperty(openMetadataStore.getMetadataElementByGUID(specificationGUID), OpenMetadataProperty.QUALIFIED_NAME.name),
                         "The layout specification of the rule is not the one adopted for the folder.");
            assertNull(FilesFvtTestSupport.getRelatedGUID(openMetadataStore, folderAssetGUID, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName),
                       "The layout specification must not be attached to the folder as its schema.");

            /*
             * A second request does not replace the layout.
             */
            adoption = adoptLayout(folderAssetGUID, new HashMap<>());

            assertEquals(ActivityStatus.INVALID, adoption.getActionStatus(), adoption.getCompletionMessage());
            assertEquals(List.of(AdoptDirectoryLayoutGuard.LAYOUT_ALREADY_DEFINED.getName()), adoption.getCompletionGuards());

            annotations = survey(openMetadataStore, folderAssetGUID, requestParameters);

            DirectoryStructureAnnotationProperties conformance = null;

            for (OpenMetadataElement annotation : annotations)
            {
                if (OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName.equals(annotation.getType().getTypeName()))
                {
                    DirectoryStructureAnnotationProperties properties =
                            assertInstanceOf(DirectoryStructureAnnotationProperties.class,
                                             context.getAnnotationClient().getAnnotationByGUID(annotation.getElementGUID(), context.getAnnotationClient().getGetOptions()).getProperties());

                    assertEquals(SurveyFolderAnnotationType.DIRECTORY_LAYOUT_CONFORMANCE.getName(), properties.getAnnotationType(),
                                 "A folder with a layout must be checked against it, not given another proposal.");

                    conformance = properties;
                }
            }

            assertNotNull(conformance, "The folder was not checked against the layout it was given.");
            assertTrue(conformance.getJsonProperties().contains("\"violationCount\":3"), conformance.getJsonProperties());
            assertTrue(conformance.getJsonProperties().contains("\"enforcementMode\":\"advisory\""), conformance.getJsonProperties());
            assertTrue(conformance.getJsonProperties().contains("\"layoutSpecification\":\"" + specificationQualifiedName + "\""), conformance.getJsonProperties());
            assertTrue(conformance.getConformanceScore() < 100);
            assertTrue(getGUIDs(annotations, OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName).isEmpty(), "An advisory layout must not raise requests for action.");
        }
        finally
        {
            purge(openMetadataStore, folderAssetGUID);
            purge(openMetadataStore, ruleGUID);
            purge(openMetadataStore, specificationGUID);
        }
    }


    /**
     * The steward adopts a proposal with an enforcement mode.  The rule that governs the directory is then
     * enforced, and the next survey raises a request for action for each run that differs.
     *
     * @throws Exception any failure
     */
    @Test
    @DisplayName("A proposed layout adopted with an enforcement mode is enforced through a new rule")
    public void testAdoptProposedLayoutWithRule() throws Exception
    {
        File folder = FilesFvtTestSupport.folderUnderTest("layoutadoption");

        createVendorArchive(folder);

        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();

        String ruleQualifiedName = OpenMetadataType.LAYOUT_STANDARD_RULE.typeName + "::" + FilesFvtTestSupport.folderAssetQualifiedName(folder);

        String folderAssetGUID = null;
        String ruleGUID          = null;
        String specificationGUID = null;

        try
        {
            folderAssetGUID = catalogueFolder(openMetadataStore, folder);

            Map<String, String> requestParameters = new HashMap<>();

            requestParameters.put(FolderRequestParameter.LAYOUT_ANALYSIS.getName(), "VALIDATE_OR_PROPOSE");

            List<OpenMetadataElement> annotations = survey(openMetadataStore, folderAssetGUID, requestParameters);

            assertNotNull(getSingleAnnotation(annotations, OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName), "No layout was proposed for the vendor archive.");

            /*
             * Adopt the proposal as an enforced standard.
             */
            Map<String, String> adoptionParameters = new HashMap<>();

            adoptionParameters.put(AdoptDirectoryLayoutRequestParameter.ENFORCEMENT_MODE.getName(), "enforced");

            EngineActionElement adoption = adoptLayout(folderAssetGUID, adoptionParameters);

            assertEquals(ActivityStatus.COMPLETED, adoption.getActionStatus(), adoption.getCompletionMessage());
            assertEquals(List.of(AdoptDirectoryLayoutGuard.LAYOUT_ADOPTED.getName()), adoption.getCompletionGuards());

            /*
             * The new rule and layout are handed to the next step of a governance action process as action
             * targets; a request run on its own leaves them to be found from the folder.
             */
            ruleGUID = FilesFvtTestSupport.getRelatedGUID(openMetadataStore, folderAssetGUID, OpenMetadataType.GOVERNED_BY_RELATIONSHIP.typeName);

            assertNotNull(ruleGUID, "The folder is not governed by a new rule.");

            specificationGUID = FilesFvtTestSupport.getRelatedGUID(openMetadataStore, ruleGUID, OpenMetadataType.DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP.typeName);

            assertNotNull(specificationGUID, "The new rule has no layout specification.");
            assertNull(FilesFvtTestSupport.getRelatedGUID(openMetadataStore, folderAssetGUID, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName),
                       "The layout specification must not be attached to the folder as its schema.");

            GovernanceDefinitionClient ruleClient = context.getGovernanceDefinitionClient(OpenMetadataType.LAYOUT_STANDARD_RULE.typeName);

            LayoutStandardRuleProperties ruleProperties =
                    assertInstanceOf(LayoutStandardRuleProperties.class, ruleClient.getGovernanceDefinitionByGUID(ruleGUID, ruleClient.getGetOptions()).getProperties());

            assertEquals("enforced", ruleProperties.getEnforcementMode());
            assertEquals(ruleQualifiedName, ruleProperties.getQualifiedName());

            /*
             * The next survey checks the directory against the adopted layout and raises the three runs that differ.
             */
            annotations = survey(openMetadataStore, folderAssetGUID, new HashMap<>());

            Set<String> violationGUIDs = getGUIDs(annotations, OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName);

            assertEquals(3, violationGUIDs.size(), "Each of the three runs that differ from the adopted layout should be raised once.");

            for (String violationGUID : violationGUIDs)
            {
                PathViolationAnnotationProperties violation =
                        assertInstanceOf(PathViolationAnnotationProperties.class,
                                         context.getAnnotationClient().getAnnotationByGUID(violationGUID, context.getAnnotationClient().getGetOptions()).getProperties());

                assertEquals(ruleQualifiedName, violation.getRuleViolated());
            }
        }
        finally
        {
            purge(openMetadataStore, folderAssetGUID);
            purge(openMetadataStore, ruleGUID);
            purge(openMetadataStore, specificationGUID);
        }
    }


    /**
     * Ask the Adopt Directory Layout governance action service to adopt a layout for a folder.
     *
     * @param folderAssetGUID folder that is to have a layout standard
     * @param requestParameters request parameters for the service
     * @return the finished engine action, whatever its status
     * @throws Exception problem running the governance action
     */
    private EngineActionElement adoptLayout(String              folderAssetGUID,
                                            Map<String, String> requestParameters) throws Exception
    {
        String actionName = FilesFvtTestSupport.governanceActionTypeQualifiedName(ADOPT_LAYOUT);

        String engineActionGUID = new AutomatedCurationClient().initiateGovernanceActionType(actionName,
                                                                                              requestParameters,
                                                                                              List.of(FilesFvtTestSupport.newActionTarget(AdoptDirectoryLayoutActionTarget.DIRECTORY.getName(), folderAssetGUID)));

        return new EngineActionWaiter().waitForTerminalStatus(engineActionGUID, actionName);
    }


    /**
     * Catalogue a layout as a DataFolderLayoutSpecification.
     *
     * @param context connector context to create it through
     * @param name name that makes its qualified name unique
     * @param template the layout
     * @return unique identifier of the DataFolderLayoutSpecification
     * @throws Exception problem creating it
     */
    private String catalogLayout(ConnectorContextBase context,
                                 String               name,
                                 String               template) throws Exception
    {
        return new DirectoryLayoutCataloguer(context).catalogLayout(OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName + "::" + name,
                                                                    LAYOUT_VERSION,
                                                                    "Layout " + name,
                                                                    "Layout used by the files-fvt suite.",
                                                                    DirectoryLayout.fromTemplate(template));
    }


    /**
     * Create a LayoutStandardRule for a layout specification, and link it to the folder it governs.
     *
     * @param context connector context to create it through
     * @param folderGUID unique identifier of the folder the rule governs
     * @param qualifiedName qualified name of the rule
     * @param enforcementMode enforced or advisory
     * @param specificationGUID unique identifier of the layout specification
     * @return unique identifier of the rule
     * @throws Exception problem creating it
     */
    private String createRule(ConnectorContextBase context,
                              String               folderGUID,
                              String               qualifiedName,
                              String               enforcementMode,
                              String               specificationGUID) throws Exception
    {
        GovernanceDefinitionClient ruleClient = context.getGovernanceDefinitionClient(OpenMetadataType.LAYOUT_STANDARD_RULE.typeName);

        NewElementOptions newElementOptions = new NewElementOptions(ruleClient.getMetadataSourceOptions());

        newElementOptions.setIsOwnAnchor(true);

        LayoutStandardRuleProperties ruleProperties = new LayoutStandardRuleProperties();

        ruleProperties.setQualifiedName(qualifiedName);
        ruleProperties.setDisplayName(qualifiedName);
        ruleProperties.setEnforcementMode(enforcementMode);

        String ruleGUID = ruleClient.createGovernanceDefinition(newElementOptions, null, ruleProperties, null);

        FolderLayoutClient folderLayoutClient = context.getFolderLayoutClient();

        folderLayoutClient.linkDataFolderLayoutDefinition(ruleGUID, specificationGUID, folderLayoutClient.getMakeAnchorOptions(false), null);

        ruleClient.addGovernanceDefinitionToElement(folderGUID, ruleGUID, ruleClient.getMakeAnchorOptions(false), null);

        return ruleGUID;
    }


    /**
     * Catalogue a folder from the FileFolder template, so that it has the connection a survey needs.
     *
     * @param openMetadataStore store to read through
     * @param folder folder to catalogue
     * @return unique identifier of the folder asset
     * @throws Exception problem cataloguing the folder
     */
    private String catalogueFolder(OpenMetadataStore openMetadataStore,
                                   File              folder) throws Exception
    {
        String createActionGUID = new AutomatedCurationClient().initiateGovernanceActionType(FilesFvtTestSupport.governanceActionTypeQualifiedName(CREATE_FILE_FOLDER),
                                                                                              new HashMap<>(FilesFvtTestSupport.folderTemplatePlaceholders(folder)),
                                                                                              null);

        new EngineActionWaiter().waitForCompletion(createActionGUID, FilesFvtTestSupport.governanceActionTypeQualifiedName(CREATE_FILE_FOLDER));

        OpenMetadataElement folderAsset = FilesFvtTestSupport.waitForElement(openMetadataStore,
                                                                             FilesFvtTestSupport.folderAssetQualifiedName(folder),
                                                                             "the folder asset for " + folder.getName());

        assertNotNull(folderAsset, "No asset was catalogued for " + folder.getAbsolutePath());

        return folderAsset.getElementGUID();
    }


    /**
     * Survey a folder and return the annotations that the survey report links to.
     *
     * @param openMetadataStore store to read through
     * @param folderAssetGUID folder to survey
     * @param requestParameters request parameters for the survey
     * @return annotations reported by the survey
     * @throws Exception problem running the survey
     */
    private List<OpenMetadataElement> survey(OpenMetadataStore   openMetadataStore,
                                             String              folderAssetGUID,
                                             Map<String, String> requestParameters) throws Exception
    {
        String surveyActionGUID = new AutomatedCurationClient().initiateGovernanceActionType(FilesFvtTestSupport.governanceActionTypeQualifiedName(SURVEY_FOLDER),
                                                                                              requestParameters,
                                                                                              List.of(FilesFvtTestSupport.newActionTarget(ActionTarget.ANY_ASSET.getName(), folderAssetGUID)));

        new EngineActionWaiter().waitForCompletion(surveyActionGUID, FilesFvtTestSupport.governanceActionTypeQualifiedName(SURVEY_FOLDER));

        String surveyReportGUID = FilesFvtTestSupport.getRelatedGUID(openMetadataStore, surveyActionGUID, OpenMetadataType.REPORT_ORIGINATOR_RELATIONSHIP.typeName);

        assertNotNull(surveyReportGUID, "The survey completed but no survey report is linked to its engine action.");

        List<OpenMetadataElement> annotations = new ArrayList<>();
        int                       startFrom   = 0;

        RelatedMetadataElementList page = openMetadataStore.getRelatedMetadataElements(surveyReportGUID,
                                                                                       1,
                                                                                       OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName,
                                                                                       startFrom,
                                                                                       FilesFvtTestSupport.MAX_PAGE_SIZE);

        while ((page != null) && (page.getElementList() != null) && (! page.getElementList().isEmpty()))
        {
            for (RelatedMetadataElement annotation : page.getElementList())
            {
                annotations.add(annotation.getElement());
            }

            if (page.getElementList().size() < FilesFvtTestSupport.MAX_PAGE_SIZE)
            {
                break;
            }

            startFrom = startFrom + FilesFvtTestSupport.MAX_PAGE_SIZE;
            page      = openMetadataStore.getRelatedMetadataElements(surveyReportGUID,
                                                                     1,
                                                                     OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName,
                                                                     startFrom,
                                                                     FilesFvtTestSupport.MAX_PAGE_SIZE);
        }

        assertFalse(annotations.isEmpty(), "The folder survey reported no annotations.");

        return annotations;
    }


    /**
     * Return the one annotation of a type, or null if there is none.
     *
     * @param annotations annotations reported by a survey
     * @param typeName type of annotation
     * @return annotation or null
     */
    private OpenMetadataElement getSingleAnnotation(List<OpenMetadataElement> annotations,
                                                    String                    typeName)
    {
        OpenMetadataElement found = null;

        for (OpenMetadataElement annotation : annotations)
        {
            if (typeName.equals(annotation.getType().getTypeName()))
            {
                assertNull(found, "The survey reported more than one " + typeName);
                found = annotation;
            }
        }

        return found;
    }


    /**
     * Return the unique identifiers of the annotations of a type.
     *
     * @param annotations annotations reported by a survey
     * @param typeName type of annotation
     * @return set of unique identifiers
     */
    private Set<String> getGUIDs(List<OpenMetadataElement> annotations,
                                 String                    typeName)
    {
        Set<String> guids = new HashSet<>();

        for (OpenMetadataElement annotation : annotations)
        {
            if (typeName.equals(annotation.getType().getTypeName()))
            {
                guids.add(annotation.getElementGUID());
            }
        }

        return guids;
    }


    /**
     * Purge an element if it was created.
     *
     * @param openMetadataStore store to delete through
     * @param elementGUID element to purge (may be null)
     */
    private void purge(OpenMetadataStore openMetadataStore,
                       String            elementGUID)
    {
        if (elementGUID != null)
        {
            FilesFvtTestSupport.purgeElement(openMetadataStore, elementGUID);
        }
    }


    /**
     * Create a file, and the directories above it.
     *
     * @param root root of the tree
     * @param relativePath path of the file
     * @throws Exception unable to create the file
     */
    private static void createFile(File root, String relativePath) throws Exception
    {
        File file = new File(root, relativePath);

        Files.createDirectories(file.getParentFile().toPath());
        Files.writeString(file.toPath(), relativePath);
    }


    /**
     * Create a design point directory with its three standard files.
     *
     * @param root root of the tree
     * @param designPointPath path of the design point directory
     * @throws Exception unable to create the files
     */
    private static void createDesignPoint(File root, String designPointPath) throws Exception
    {
        createFile(root, designPointPath + "/deck.inp");
        createFile(root, designPointPath + "/solver.log");
        createFile(root, designPointPath + "/kpis.json");
    }


    /**
     * Create the campaign with its four violations: dp=004 has no kpis.json, dp_006_pressure152 is badly
     * named, debug_scratch.tmp is a stray file and copy_of_dp003 is a stray directory.
     *
     * @param root directory to create the tree in
     * @throws Exception unable to create the files
     */
    private static void createCampaignTree(File root) throws Exception
    {
        createDesignPoint(root, "campaign=7/dp=001_pressure=150");
        createDesignPoint(root, "campaign=7/dp=002_pressure=151");
        createDesignPoint(root, "campaign=7/dp=003_pressure=152");
        createFile(root, "campaign=7/dp=003_pressure=152/restart_100.bin");
        createFile(root, "campaign=7/dp=003_pressure=152/restart_200.bin");

        createFile(root, "campaign=7/dp=004_pressure=153/deck.inp");
        createFile(root, "campaign=7/dp=004_pressure=153/solver.log");

        createDesignPoint(root, "campaign=7/dp=005_pressure=154");
        createFile(root, "campaign=7/dp=005_pressure=154/debug_scratch.tmp");

        createDesignPoint(root, "campaign=7/dp_006_pressure152");
        createDesignPoint(root, "campaign=7/copy_of_dp003");
    }


    /**
     * Create a vendor archive of 12 runs: 9 have the same three files, 2 have no report and 1 has an extra
     * directory.
     *
     * @param root directory to create the tree in
     * @throws Exception unable to create the files
     */
    private static void createVendorArchive(File root) throws Exception
    {
        for (int run = 1; run <= 12; run++)
        {
            String runPath = String.format("run_%03d", run);

            createFile(root, runPath + "/model.dat");
            createFile(root, runPath + "/" + String.format("output_%03d.csv", run));

            if ((run != 4) && (run != 9))
            {
                createFile(root, runPath + "/report.pdf");
            }

            if (run == 11)
            {
                createFile(root, runPath + "/scratch/notes.txt");
            }
        }
    }
}
