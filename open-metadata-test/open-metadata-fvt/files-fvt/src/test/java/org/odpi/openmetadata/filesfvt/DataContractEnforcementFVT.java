/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.filesfvt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.contentpacks.core.DataAssetTemplateDefinition;
import org.odpi.openmetadata.contentpacks.core.RequestTypeDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ConnectorContextBase;
import org.odpi.openmetadata.frameworks.integration.bitol.BitolDocumentFormatter;
import org.odpi.openmetadata.frameworks.integration.bitol.mapping.BitolMappingResult;
import org.odpi.openmetadata.frameworks.integration.bitol.mapping.DataContractMapper;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opengovernance.properties.EngineActionElement;
import org.odpi.openmetadata.frameworks.opengovernance.properties.RelatedEngineActionElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ActivityStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.TemplateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * DataContractEnforcementFVT runs the Egeria::EnforceDataContractProcess governance action process from the
 * Bitol content pack against files whose values were read by the file survey.
 * <br>
 * A file of results that breaks its data contract is moved into the quarantine zone and a steward is asked to
 * look at it.  When the steward has finished, the file is checked again; once it passes, it goes back to the
 * zones that it came from and a decision records that it was released, with the contract and the steward's to
 * do as the evidence.
 * <br>
 * Nothing in the process opens the file.  The values come from the KPI Values annotation that the file survey
 * attaches to the asset, so this suite is also the test that the survey's output is something the contract
 * evaluator can read.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class DataContractEnforcementFVT
{
    private static final String PROCESS_NAME    = "Egeria::EnforceDataContractProcess";
    private static final String QUARANTINE_ZONE = "quarantine";
    private static final String HOME_ZONE       = FilesFvtTestSupport.TEST_MARKER + "-simulation-results";
    private static final String SCHEMA_OBJECT   = "kpis";

    private static final String CONTRACT_PASSED   = "contract-passed";
    private static final String BUSINESS_VIOLATION = "contract-business-violation";
    private static final String CRITICAL_DRIFT    = "contract-critical-drift";
    private static final String NOT_FOUND         = "contract-not-found";

    private static final String EVALUATE_REQUEST_TYPE = RequestTypeDefinition.EVALUATE_DATA_CONTRACT.getGovernanceRequestType();

    private final PropertyHelper propertyHelper = new PropertyHelper();


    /**
     * The contract: peak stress is given in MPa and is no more than 250; shear is in Pa and is no more than 12.0.
     *
     * @param contractId unique identifier of the contract
     * @return ODCS document
     */
    private String contractDocument(String contractId)
    {
        return """
                version: 1.0.0
                kind: DataContract
                id: %s
                status: active
                name: Simulation KPIs for files-fvt
                apiVersion: v3.0.2
                schema:
                  - name: kpis
                    physicalType: file
                    properties:
                    - name: peak_stress
                      logicalType: number
                      required: true
                      customProperties:
                        - property: unit
                          value: MPa
                      quality:
                      - metric: value
                        mustBeLessOrEqualTo: 250
                        unit: MPa
                        severity: error
                    - name: max_shear
                      logicalType: number
                      quality:
                      - metric: value
                        mustBeLessOrEqualTo: 12.0
                        unit: Pa
                        severity: error
                """.formatted(contractId);
    }


    @Test
    @DisplayName("A file that drifts from its contract is quarantined, and is released with a decision once it has been put right")
    void driftIsQuarantinedThenReleasedWithADecision() throws Exception
    {
        assumeTrue(OMAGPlatformExtension.isEventBusConfigured(),
                   "The process waits for the steward with a watchdog, which hears that the to do is complete through the out topic, and this run has no event bus.");

        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();
        List<String>         createdGUIDs      = new ArrayList<>();

        try
        {
            /*
             * Run #7 reports its peak stress in Pa.  The contract is in MPa.
             */
            File   file      = this.writeResults("run7", "{\"peak_stress\": {\"value\": 212500000, \"unit\": \"Pa\"}, \"max_shear\": {\"value\": 11.4, \"unit\": \"Pa\"}}");
            String assetGUID = this.catalogueAndSurvey(openMetadataStore, file, createdGUIDs);

            String contractGUID = this.catalogueContract(context, openMetadataStore, assetGUID, createdGUIDs);
            String stewardGUID  = this.createSteward(openMetadataStore, createdGUIDs);

            assertEquals(List.of(HOME_ZONE), this.getZones(openMetadataStore, assetGUID));

            /*
             * t1 - the process finds the drift, quarantines the file and asks the steward to look at it.
             */
            String processInstanceGUID = new AutomatedCurationClient().initiateGovernanceActionProcess(PROCESS_NAME,
                                                                                                        Map.of("stewardGUID", stewardGUID),
                                                                                                        List.of(FilesFvtTestSupport.newActionTarget(ActionTarget.NEW_ASSET.getName(), assetGUID)));

            assertNotNull(processInstanceGUID);

            String toDoGUID = this.waitForToDo(openMetadataStore, assetGUID, processInstanceGUID);

            createdGUIDs.add(toDoGUID);

            assertEquals(List.of(QUARANTINE_ZONE), this.getZones(openMetadataStore, assetGUID),
                         "The steward was asked to look at the file but it is not in quarantine.");

            OpenMetadataElement toDo = openMetadataStore.getMetadataElementByGUID(toDoGUID);

            assertTrue(FilesFvtTestSupport.findPlaceholders("the steward's to do", toDo.getElementProperties()).isEmpty(),
                       "The to do still has placeholders in it: " + toDo.getElementProperties());
            assertTrue(String.valueOf(toDo.getElementProperties()).contains(CRITICAL_DRIFT),
                       "The to do does not say what was wrong with the file: " + toDo.getElementProperties());
            assertEquals(stewardGUID, this.getRelatedGUID(openMetadataStore, toDoGUID, 2, OpenMetadataType.ASSIGNMENT_SCOPE_RELATIONSHIP.typeName, null),
                         "The to do is not assigned to the steward.");

            /*
             * The results are restated in MPa and the file is surveyed again.  Then the steward says they have finished.
             */
            Files.writeString(file.toPath(), "{\"peak_stress\": {\"value\": 212.5, \"unit\": \"MPa\"}, \"max_shear\": {\"value\": 11.4, \"unit\": \"Pa\"}}", StandardCharsets.UTF_8);

            this.survey(assetGUID);

            openMetadataStore.updateMetadataElementInStore(toDoGUID,
                                                           false,
                                                           propertyHelper.addEnumProperty(null,
                                                                                          OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                                          ActivityStatus.getOpenTypeName(),
                                                                                          ActivityStatus.COMPLETED.name()));

            /*
             * t2 - the file passes, goes back to where it came from, and the release is recorded.
             */
            List<EngineActionElement> steps = new EngineActionWaiter().waitForProcess(processInstanceGUID, PROCESS_NAME);

            List<String> requestTypes = new ArrayList<>();
            List<String> evaluations  = new ArrayList<>();

            for (EngineActionElement step : steps)
            {
                requestTypes.add(step.getRequestType());

                if (EVALUATE_REQUEST_TYPE.equals(step.getRequestType()))
                {
                    evaluations.add(String.valueOf(step.getCompletionGuards()));
                }
            }

            assertEquals(List.of(RequestTypeDefinition.GET_ELEMENT_TYPE.getGovernanceRequestType(),
                                 EVALUATE_REQUEST_TYPE,
                                 RequestTypeDefinition.ZONE_MEMBER.getGovernanceRequestType(),
                                 RequestTypeDefinition.INFORM_STEWARD.getGovernanceRequestType(),
                                 RequestTypeDefinition.WAIT_FOR_STEWARD.getGovernanceRequestType(),
                                 EVALUATE_REQUEST_TYPE,
                                 RequestTypeDefinition.ZONE_MEMBER.getGovernanceRequestType(),
                                 RequestTypeDefinition.RECORD_DECISION.getGovernanceRequestType()),
                         requestTypes,
                         "The process did not run the steps expected.");
            assertEquals(List.of("[" + CRITICAL_DRIFT + "]", "[" + CONTRACT_PASSED + "]"), evaluations);

            assertEquals(List.of(HOME_ZONE), this.getZones(openMetadataStore, assetGUID),
                         "The file passed its contract but it was not returned to the zone that it came from.");

            String decisionGUID = this.getRelatedGUID(openMetadataStore, assetGUID, 2, OpenMetadataType.OUTCOME_RELATIONSHIP.typeName, OpenMetadataType.DECISION.typeName);

            assertNotNull(decisionGUID, "No decision records that the file was released.");

            createdGUIDs.add(decisionGUID);

            OpenMetadataElement decision = openMetadataStore.getMetadataElementByGUID(decisionGUID);

            assertEquals("approved", FilesFvtTestSupport.getStringProperty(decision, OpenMetadataProperty.DISPOSITION.name));

            Map<String, String> additionalProperties = propertyHelper.getStringMapFromProperty(FilesFvtTestSupport.TEST_MARKER,
                                                                                               OpenMetadataProperty.ADDITIONAL_PROPERTIES.name,
                                                                                               decision.getElementProperties(),
                                                                                               "driftIsQuarantinedThenReleasedWithADecision");

            assertNotNull(additionalProperties, "The decision does not record the result of the evaluation.");
            assertEquals(CONTRACT_PASSED, additionalProperties.get("contractResult"));

            List<String> evidenceGUIDs = this.getRelatedGUIDs(openMetadataStore, decisionGUID, 2, OpenMetadataType.ASSESSMENT_RELATIONSHIP.typeName);

            assertTrue(evidenceGUIDs.contains(contractGUID), "The contract is not evidence for the decision: " + evidenceGUIDs);
            assertTrue(evidenceGUIDs.contains(toDoGUID), "The steward's to do is not evidence for the decision: " + evidenceGUIDs);
            assertFalse(evidenceGUIDs.contains(assetGUID));
        }
        finally
        {
            this.purge(openMetadataStore, createdGUIDs);
        }
    }


    @Test
    @DisplayName("A value over the contract's limit is a business violation, and a file with no contract is reported rather than quarantined")
    void violationIsQuarantinedAndAMissingContractIsReported() throws Exception
    {
        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();
        List<String>         createdGUIDs      = new ArrayList<>();
        String               processInstanceGUID = null;

        try
        {
            /*
             * The high-shear case: 12.2 Pa where the contract allows 12.0 Pa.
             */
            File   file      = this.writeResults("high-shear", "{\"kpis\": [{\"name\": \"peak_stress\", \"value\": 180.0, \"unit\": \"MPa\"}, {\"name\": \"max_shear\", \"value\": 12.2, \"unit\": \"Pa\"}]}");
            String assetGUID = this.catalogueAndSurvey(openMetadataStore, file, createdGUIDs);

            /*
             * Before the file has a contract, the evaluation says so and nothing happens to the file.
             */
            String              stewardGUID = this.createSteward(openMetadataStore, createdGUIDs);
            EngineActionElement evaluation  = this.runToEvaluation(stewardGUID, assetGUID);

            assertEquals(List.of(NOT_FOUND), evaluation.getCompletionGuards(), evaluation.getCompletionMessage());
            assertEquals(List.of(HOME_ZONE), this.getZones(openMetadataStore, assetGUID));

            /*
             * With the contract, the shear is a business violation and the file is quarantined.
             */
            this.catalogueContract(context, openMetadataStore, assetGUID, createdGUIDs);

            processInstanceGUID = new AutomatedCurationClient().initiateGovernanceActionProcess(PROCESS_NAME,
                                                                                                 Map.of("stewardGUID", stewardGUID),
                                                                                                 List.of(FilesFvtTestSupport.newActionTarget(ActionTarget.NEW_ASSET.getName(), assetGUID)));

            EngineActionWaiter waiter = new EngineActionWaiter();

            evaluation = this.waitForFollowOn(waiter, waiter.waitForCompletion(waiter.getFirstEngineAction(processInstanceGUID, PROCESS_NAME), PROCESS_NAME));

            assertEquals(List.of(BUSINESS_VIOLATION), evaluation.getCompletionGuards(), evaluation.getCompletionMessage());

            /*
             * The findings are passed on to the steps that follow, which is how they reach the steward's to do.
             */
            EngineActionElement quarantine = this.waitForFollowOn(waiter, evaluation);

            assertNotNull(quarantine.getRequestParameters());
            assertTrue(String.valueOf(quarantine.getRequestParameters().get("contractFindings")).contains("12.2 Pa"),
                       "The findings do not say which value broke the contract: " + quarantine.getRequestParameters());

            if (OMAGPlatformExtension.isEventBusConfigured())
            {
                createdGUIDs.add(this.waitForToDo(openMetadataStore, assetGUID, processInstanceGUID));
            }
            else
            {
                String zonedAssetGUID = assetGUID;

                FilesFvtTestSupport.waitFor("The file being moved into quarantine",
                                            "files.fvt.refresh.timeout.seconds",
                                            180,
                                            () -> List.of(QUARANTINE_ZONE).equals(this.getZones(openMetadataStore, zonedAssetGUID)));
            }

            assertEquals(List.of(QUARANTINE_ZONE), this.getZones(openMetadataStore, assetGUID));
        }
        finally
        {
            if (processInstanceGUID != null)
            {
                try
                {
                    new AutomatedCurationClient().cancelGovernanceActionProcess(processInstanceGUID);
                }
                catch (Exception ignored)
                {
                    // The process may already have finished.
                }
            }

            this.purge(openMetadataStore, createdGUIDs);
        }
    }


    /**
     * Write a file of results.
     *
     * @param runName name of the run, which is the name of its directory
     * @param content content of kpis.json
     * @return the file
     * @throws Exception the file could not be written
     */
    private File writeResults(String runName,
                              String content) throws Exception
    {
        File file = new File(new File(FilesFvtTestSupport.getDataDirectory(), "contract-" + runName), "kpis.json");

        Files.createDirectories(file.getParentFile().toPath());
        Files.writeString(file.toPath(), content, StandardCharsets.UTF_8);

        return file;
    }


    /**
     * Catalogue a file, put it in its home zone and survey it.
     *
     * @param openMetadataStore store to work through
     * @param file the file
     * @param createdGUIDs elements to remove when the test ends
     * @return unique identifier of the file's asset
     * @throws Exception the asset could not be created or surveyed
     */
    private String catalogueAndSurvey(OpenMetadataStore openMetadataStore,
                                      File              file,
                                      List<String>      createdGUIDs) throws Exception
    {
        TemplateOptions templateOptions = new TemplateOptions();

        templateOptions.setIsOwnAnchor(true);

        String assetGUID = openMetadataStore.createMetadataElementFromTemplate(null,
                                                                               templateOptions,
                                                                               DataAssetTemplateDefinition.DATA_FILE_TEMPLATE.getTemplateGUID(),
                                                                               null,
                                                                               null,
                                                                               FilesFvtTestSupport.fileTemplatePlaceholders(file),
                                                                               null);

        assertNotNull(assetGUID, "Creating a file asset for " + file + " returned no GUID.");

        createdGUIDs.add(assetGUID);

        openMetadataStore.classifyMetadataElementInStore(assetGUID,
                                                         OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                                         null,
                                                         new NewElementProperties(propertyHelper.addStringArrayProperty(null,
                                                                                                                        OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                                                                        List.of(HOME_ZONE))));

        this.survey(assetGUID);

        return assetGUID;
    }


    /**
     * Survey a file, which reads its values into an annotation.
     *
     * @param assetGUID unique identifier of the file's asset
     * @throws Exception the survey failed
     */
    private void survey(String assetGUID) throws Exception
    {
        String requestTypeName = FilesFvtTestSupport.governanceActionTypeQualifiedName(RequestTypeDefinition.SURVEY_DATA_FILE);

        String surveyActionGUID = new AutomatedCurationClient().initiateGovernanceActionType(requestTypeName,
                                                                                              new HashMap<>(),
                                                                                              List.of(FilesFvtTestSupport.newActionTarget(ActionTarget.ANY_ASSET.getName(), assetGUID)));

        new EngineActionWaiter().waitForCompletion(surveyActionGUID, requestTypeName);
    }


    /**
     * Catalogue the contract, as the Bitol connectors do, and make the file one of the things that it covers.
     *
     * @param context context to work through
     * @param openMetadataStore store to work through
     * @param assetGUID unique identifier of the file's asset
     * @param createdGUIDs elements to remove when the test ends
     * @return unique identifier of the contract's agreement
     * @throws Exception the contract could not be catalogued
     */
    private String catalogueContract(ConnectorContextBase context,
                                     OpenMetadataStore    openMetadataStore,
                                     String               assetGUID,
                                     List<String>         createdGUIDs) throws Exception
    {
        String contractId = FilesFvtTestSupport.TEST_MARKER + "-simulation-kpis-" + UUID.randomUUID();

        BitolMappingResult result = new DataContractMapper(context).catalogueDataContract(BitolDocumentFormatter.parseDataContract(this.contractDocument(contractId)),
                                                                                           FilesFvtTestSupport.TEST_MARKER);

        assertNotNull(result);
        assertNotNull(result.getElementGUID(), "The contract was not catalogued: " + result.getAction());

        createdGUIDs.add(result.getElementGUID());

        openMetadataStore.createRelatedElementsInStore(OpenMetadataType.AGREEMENT_ITEM_RELATIONSHIP.typeName,
                                                       result.getElementGUID(),
                                                       assetGUID,
                                                       null,
                                                       null,
                                                       propertyHelper.addStringProperty(null, OpenMetadataProperty.AGREEMENT_ITEM_ID.name, SCHEMA_OBJECT));

        return result.getElementGUID();
    }


    /**
     * Create the person who is asked to look at a file that breaks its contract.
     *
     * @param openMetadataStore store to work through
     * @param createdGUIDs elements to remove when the test ends
     * @return unique identifier of the person
     * @throws Exception the person could not be created
     */
    private String createSteward(OpenMetadataStore openMetadataStore,
                                 List<String>      createdGUIDs) throws Exception
    {
        ElementProperties properties = propertyHelper.addStringProperty(null,
                                                                        OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                        FilesFvtTestSupport.TEST_MARKER + "::ContractSteward::" + UUID.randomUUID());

        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.DISPLAY_NAME.name, "Contract steward for files-fvt");

        String stewardGUID = openMetadataStore.createMetadataElementInStore(OpenMetadataType.PERSON.typeName, new NewElementProperties(properties));

        createdGUIDs.add(stewardGUID);

        return stewardGUID;
    }


    /**
     * Start the process and return its evaluation step once that has ended, however it ended.
     *
     * @param stewardGUID unique identifier of the steward
     * @param assetGUID unique identifier of the file's asset
     * @return the evaluation step
     * @throws Exception the process did not get as far as the evaluation
     */
    private EngineActionElement runToEvaluation(String stewardGUID,
                                                String assetGUID) throws Exception
    {
        String processInstanceGUID = new AutomatedCurationClient().initiateGovernanceActionProcess(PROCESS_NAME,
                                                                                                    Map.of("stewardGUID", stewardGUID),
                                                                                                    List.of(FilesFvtTestSupport.newActionTarget(ActionTarget.NEW_ASSET.getName(), assetGUID)));

        EngineActionWaiter waiter = new EngineActionWaiter();

        return this.waitForFollowOn(waiter, waiter.waitForCompletion(waiter.getFirstEngineAction(processInstanceGUID, PROCESS_NAME), PROCESS_NAME));
    }


    /**
     * Wait for the step that follows a finished step to end, and return it.
     *
     * @param waiter engine action waiter
     * @param step finished step
     * @return the step that followed it
     * @throws Exception there was no following step, or it did not end
     */
    private EngineActionElement waitForFollowOn(EngineActionWaiter  waiter,
                                                EngineActionElement step) throws Exception
    {
        String       stepGUID      = step.getElementHeader().getGUID();
        List<String> followOnGUIDs = new ArrayList<>();

        FilesFvtTestSupport.waitFor("The step after " + step.getRequestType() + " being started",
                                    "files.fvt.refresh.timeout.seconds",
                                    180,
                                    () ->
                                    {
                                        EngineActionElement latest = waiter.getEngineAction(stepGUID);

                                        if ((latest != null) && (latest.getFollowOnActions() != null))
                                        {
                                            for (RelatedEngineActionElement followOn : latest.getFollowOnActions())
                                            {
                                                if ((followOn != null) && (followOn.getRelatedAction() != null))
                                                {
                                                    followOnGUIDs.add(followOn.getRelatedAction().getGUID());
                                                    return true;
                                                }
                                            }
                                        }

                                        return false;
                                    });

        return waiter.waitForTerminalStatus(followOnGUIDs.get(0), "The step after " + step.getRequestType());
    }


    /**
     * Wait for the steward to be asked to look at the file, and return the to do.
     *
     * @param openMetadataStore store to work through
     * @param assetGUID unique identifier of the file's asset
     * @param processInstanceGUID the run of the process
     * @return unique identifier of the to do
     * @throws Exception no to do was created
     */
    private String waitForToDo(OpenMetadataStore openMetadataStore,
                               String            assetGUID,
                               String            processInstanceGUID) throws Exception
    {
        List<String> toDoGUIDs = new ArrayList<>();

        FilesFvtTestSupport.waitFor("The steward being asked to look at the file by process instance " + processInstanceGUID,
                                    "files.fvt.engine.action.timeout.seconds",
                                    300,
                                    () ->
                                    {
                                        String toDoGUID = this.getRelatedGUID(openMetadataStore, assetGUID, 2, OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeName, OpenMetadataType.TO_DO.typeName);

                                        if (toDoGUID != null)
                                        {
                                            toDoGUIDs.add(toDoGUID);
                                            return true;
                                        }

                                        return false;
                                    });

        return toDoGUIDs.get(0);
    }


    /**
     * Return the zones that an element is in.
     *
     * @param openMetadataStore store to work through
     * @param elementGUID unique identifier of the element
     * @return list of zones - empty if it is in none
     * @throws Exception the element could not be read
     */
    private List<String> getZones(OpenMetadataStore openMetadataStore,
                                  String            elementGUID) throws Exception
    {
        OpenMetadataElement element = openMetadataStore.getMetadataElementByGUID(elementGUID);

        assertNotNull(element, "Element " + elementGUID + " can not be read.");

        AttachedClassification zoneMembership = propertyHelper.getClassification(element, OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName);

        if (zoneMembership == null)
        {
            return new ArrayList<>();
        }

        List<String> zones = propertyHelper.getStringArrayProperty(FilesFvtTestSupport.TEST_MARKER,
                                                                   OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                   zoneMembership.getClassificationProperties(),
                                                                   "getZones");

        return (zones == null) ? new ArrayList<>() : zones;
    }


    /**
     * Return the first element of a type that is linked to an element.
     *
     * @param openMetadataStore store to work through
     * @param elementGUID unique identifier of the starting element
     * @param startingAtEnd which end of the relationship the starting element is at
     * @param relationshipTypeName type of relationship to follow
     * @param typeName type of element wanted, or null for any
     * @return unique identifier, or null if there is none
     * @throws Exception the relationships could not be read
     */
    private String getRelatedGUID(OpenMetadataStore openMetadataStore,
                                  String            elementGUID,
                                  int               startingAtEnd,
                                  String            relationshipTypeName,
                                  String            typeName) throws Exception
    {
        RelatedMetadataElementList related = openMetadataStore.getRelatedMetadataElements(elementGUID, startingAtEnd, relationshipTypeName, 0, FilesFvtTestSupport.MAX_PAGE_SIZE);

        if ((related != null) && (related.getElementList() != null))
        {
            for (RelatedMetadataElement relatedElement : related.getElementList())
            {
                if ((relatedElement != null) && (relatedElement.getElement() != null) &&
                    ((typeName == null) || (propertyHelper.isTypeOf(relatedElement.getElement(), typeName))))
                {
                    return relatedElement.getElement().getElementGUID();
                }
            }
        }

        return null;
    }


    /**
     * Return every element linked to an element by a type of relationship.
     *
     * @param openMetadataStore store to work through
     * @param elementGUID unique identifier of the starting element
     * @param startingAtEnd which end of the relationship the starting element is at
     * @param relationshipTypeName type of relationship to follow
     * @return unique identifiers
     * @throws Exception the relationships could not be read
     */
    private List<String> getRelatedGUIDs(OpenMetadataStore openMetadataStore,
                                         String            elementGUID,
                                         int               startingAtEnd,
                                         String            relationshipTypeName) throws Exception
    {
        List<String>               relatedGUIDs = new ArrayList<>();
        RelatedMetadataElementList related      = openMetadataStore.getRelatedMetadataElements(elementGUID, startingAtEnd, relationshipTypeName, 0, FilesFvtTestSupport.MAX_PAGE_SIZE);

        if ((related != null) && (related.getElementList() != null))
        {
            for (RelatedMetadataElement relatedElement : related.getElementList())
            {
                if ((relatedElement != null) && (relatedElement.getElement() != null))
                {
                    relatedGUIDs.add(relatedElement.getElement().getElementGUID());
                }
            }
        }

        return relatedGUIDs;
    }


    /**
     * Remove the elements that a test created.  The to do and the decision go first because they are linked
     * to the file and the contract.
     *
     * @param openMetadataStore store to work through
     * @param createdGUIDs unique identifiers of the elements
     */
    private void purge(OpenMetadataStore openMetadataStore,
                       List<String>      createdGUIDs)
    {
        for (int i = createdGUIDs.size() - 1; i >= 0; i--)
        {
            FilesFvtTestSupport.purgeElement(openMetadataStore, createdGUIDs.get(i));
        }
    }
}
