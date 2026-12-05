/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.contentpacks.core.bitol;

import org.odpi.openmetadata.adapters.connectors.EgeriaRoleDefinition;
import org.odpi.openmetadata.adapters.connectors.governanceactions.remediation.ZonePublisherGuard;
import org.odpi.openmetadata.adapters.connectors.governanceactions.remediation.ZonePublisherRequestParameter;
import org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship.DecisionRecorderRequestParameter;
import org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship.StewardInformerGuard;
import org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship.StewardInformerRequestParameter;
import org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship.WaitForStewardGuard;
import org.odpi.openmetadata.adapters.connectors.governanceactions.verification.TypeCasterRequestParameter;
import org.odpi.openmetadata.adapters.connectors.integration.bitol.contractevaluator.ODCSContractEvaluatorGuard;
import org.odpi.openmetadata.contentpacks.core.ContentPackDefinition;
import org.odpi.openmetadata.contentpacks.core.RequestTypeDefinition;
import org.odpi.openmetadata.contentpacks.core.base.ContentPackBaseArchiveWriter;
import org.odpi.openmetadata.contentpacks.core.core.CorePackArchiveWriter;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.SolutionComponentType;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.properties.OpenMetadataArchive;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * BitolArchiveWriter creates an open metadata archive that includes the integration connectors that receive,
 * catalog, generate and store Bitol Open Data Contract Standard (ODCS) and Open Data Product Standard (ODPS) documents,
 * and the governance action process that checks an asset against its data contract.
 */
public class BitolArchiveWriter extends ContentPackBaseArchiveWriter
{
    /**
     * The unique name of the governance action process that checks an asset against its data contract.
     */
    public static final String DATA_CONTRACT_ENFORCEMENT_PROCESS_QUALIFIED_NAME = "Egeria::EnforceDataContractProcess";

    /**
     * The unique name of the template for the to do that asks a steward to deal with a contract failure.
     */
    public static final String CONTRACT_FAILURE_TO_DO_TEMPLATE_QUALIFIED_NAME = "Egeria::DataContractFailureToDoTemplate";

    /**
     * The request parameter that names the zones that an asset is moved to when it fails its contract.
     */
    public static final String QUARANTINE_ZONES_PARAMETER = "quarantineZones";

    /**
     * The zone that an asset is moved to when it fails its contract, unless the request says otherwise.
     */
    public static final String DEFAULT_QUARANTINE_ZONE = "quarantine";

    /*
     * The to do is passed on under this name so that the step that restores the asset's zones, which works on
     * the newAsset action target, is not given the to do as well.
     */
    private static final String TO_DO_ACTION_TARGET_NAME = "stewardAction";

    /**
     * Default constructor initializes the archive.
     */
    public BitolArchiveWriter()
    {
        super(ContentPackDefinition.BITOL_CONTENT_PACK.getArchiveGUID(),
              ContentPackDefinition.BITOL_CONTENT_PACK.getArchiveName(),
              ContentPackDefinition.BITOL_CONTENT_PACK.getArchiveDescription(),
              ContentPackDefinition.BITOL_CONTENT_PACK.getArchiveFileName(),
              new OpenMetadataArchive[]{new CorePackArchiveWriter().getOpenMetadataArchive()});
    }


    /**
     * Implemented by subclass to add the content.
     */
    @Override
    public void getArchiveContent()
    {
        /*
         * Add catalog templates
         */
        this.addSoftwareServerCatalogTemplates(ContentPackDefinition.BITOL_CONTENT_PACK);
        this.addDataAssetCatalogTemplates(ContentPackDefinition.BITOL_CONTENT_PACK);

        /*
         * Create the integration group and its connectors.
         */
        super.addIntegrationGroups(ContentPackDefinition.BITOL_CONTENT_PACK);
        super.addIntegrationConnectors(ContentPackDefinition.BITOL_CONTENT_PACK);

        /*
         * Governance engines, services and request types.  The contract evaluator runs in the Stewardship
         * engine from the core content pack.
         */
        super.createGovernanceEngines(ContentPackDefinition.BITOL_CONTENT_PACK);
        super.createGovernanceServices(ContentPackDefinition.BITOL_CONTENT_PACK);
        super.createRequestTypes(ContentPackDefinition.BITOL_CONTENT_PACK);

        /*
         * The process that checks an asset against its contract, quarantines it if it fails and releases it,
         * with a decision, once a steward has dealt with the problem.
         */
        List<String> additionalSolutionComponents = new ArrayList<>();

        additionalSolutionComponents.add(this.createDataContractEnforcementProcess());

        /*
         * Define the solution components for this solution.
         */
        super.addSolutionBlueprints(ContentPackDefinition.BITOL_CONTENT_PACK, additionalSolutionComponents);
        super.addSolutionLinkingWires(ContentPackDefinition.BITOL_CONTENT_PACK);

        /*
         * Saving the GUIDs means that the guids in the archive are stable between runs of the archive writer.
         */
        archiveHelper.saveGUIDs();
        archiveHelper.saveUsedGUIDs();
    }


    /**
     * Create the template for the to do that asks a steward to deal with data that does not meet its contract.
     * The placeholders are filled from the request parameters that the contract evaluator passes on.
     *
     * @return unique identifier of the template
     */
    private String createContractFailureToDoTemplate()
    {
        final String methodName = "createContractFailureToDoTemplate";

        List<Classification> classifications = new ArrayList<>();

        classifications.add(archiveHelper.getTemplateClassification("Data contract failure to do template",
                                                                    "Create a to do that asks a steward to deal with data that does not meet its data contract.",
                                                                    "V6.4-SNAPSHOT",
                                                                    null,
                                                                    methodName));

        return archiveHelper.addDataAsset(OpenMetadataType.TO_DO.typeName,
                                          CONTRACT_FAILURE_TO_DO_TEMPLATE_QUALIFIED_NAME,
                                          "Data does not meet its contract: ~{contractName}~",
                                          null,
                                          null,
                                          null,
                                          null,
                                          null,
                                          "The data attached to this to do was checked against the data contract ~{contractName}~ and the result was ~{contractResult}~.  It has been moved to the quarantine zone.  Findings: ~{contractFindings}~  Correct the data, or agree a change to the contract, and then mark this to do as completed.  The data is then checked again and, if it meets the contract, returned to the zones that it came from.  Cancel this to do to leave the data in quarantine.",
                                          null,   // a to do has an activity status, set when it is created from the template, not a content status
                                          null,
                                          null,
                                          classifications);
    }


    /**
     * Add a step to the data contract enforcement process.
     *
     * @param processGUID unique identifier of the process
     * @param stepName name of the step, used in its qualified name
     * @param displayName display name of the step
     * @param description description of the step
     * @return unique identifier of the step
     */
    private String addEnforcementStep(String processGUID,
                                      String stepName,
                                      String displayName,
                                      String description)
    {
        return archiveHelper.addGovernanceActionProcessStep(OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName,
                                                            processGUID,
                                                            OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName,
                                                            OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                                            null,
                                                            DATA_CONTRACT_ENFORCEMENT_PROCESS_QUALIFIED_NAME + "::" + stepName,
                                                            displayName,
                                                            description,
                                                            0,
                                                            null,
                                                            null,
                                                            null,
                                                            null,
                                                            null,
                                                            null,
                                                            null,
                                                            0,
                                                            true,
                                                            null,
                                                            null,
                                                            null);
    }


    /**
     * Say which request type, in which governance engine, runs a step.
     *
     * @param stepGUID unique identifier of the step
     * @param requestType request type to run
     * @param requestParameters request parameters that the step sets, or null
     * @param requestParameterMap request parameters to rename before the step runs, or null
     */
    private void addEnforcementStepExecutor(String                stepGUID,
                                            RequestTypeDefinition requestType,
                                            Map<String, String>   requestParameters,
                                            Map<String, String>   requestParameterMap)
    {
        archiveHelper.addGovernanceActionExecutor(stepGUID,
                                                  requestType.getGovernanceRequestType(),
                                                  requestParameters,
                                                  null,
                                                  requestParameterMap,
                                                  null,
                                                  null,
                                                  requestType.getGovernanceEngine().getGUID());
    }


    /**
     * Create the governance action process that checks an asset against its data contract.  If the asset fails,
     * it is moved to the quarantine zone and a steward is asked to deal with it.  When the steward has finished,
     * the asset is checked again.  If it now meets the contract it is returned to the zones that it came from
     * and a decision is recorded; if it does not, the steward is asked again.
     *
     * @return unique identifier of the solution component that describes the process
     */
    private String createDataContractEnforcementProcess()
    {
        final String displayName = "Enforce Data Contract";
        final String summary     = "Checks an asset against its Bitol data contract (ODCS).  An asset that fails is moved to the quarantine zone and a steward is asked to deal with it.  When the steward has finished, the asset is checked again and, if it meets the contract, it is returned to the zones that it came from and the decision to release it is recorded.";
        final String url         = "https://egeria-project.org/content-packs/bitol-content-pack/overview/";

        String processGUID = archiveHelper.addGovernanceDefinition(OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName,
                                                                   DATA_CONTRACT_ENFORCEMENT_PROCESS_QUALIFIED_NAME,
                                                                   null,
                                                                   displayName,
                                                                   summary,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   0,
                                                                   url,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null);

        String processComponentGUID = archiveHelper.addSolutionComponent(OpenMetadataType.SOLUTION_COMPONENT.typeName,
                                                                         OpenMetadataType.SOLUTION_COMPONENT.typeName + "::" + DATA_CONTRACT_ENFORCEMENT_PROCESS_QUALIFIED_NAME,
                                                                         "ENFORCE-DATA-CONTRACT",
                                                                         displayName,
                                                                         summary,
                                                                         versionName,
                                                                         SolutionComponentType.MULTI_STEP_PROCESS.getSolutionComponentType(),
                                                                         DeployedImplementationType.GOVERNANCE_ACTION_PROCESS.getDeployedImplementationType(),
                                                                         url,
                                                                         null,
                                                                         null);

        archiveHelper.addSolutionComponentActorRelationship(EgeriaRoleDefinition.OPEN_METADATA_USER.getGUID(),
                                                            processComponentGUID,
                                                            "requests contract enforcement",
                                                            "A user, or another process, that wants an asset checked against its data contract can request this process.");

        String toDoTemplateGUID = this.createContractFailureToDoTemplate();

        /*
         * Step 1 - make sure that the action target is an asset.
         */
        String checkTypeStepGUID = this.addEnforcementStep(processGUID, "CheckElementType", "Check that the element is an asset", "Only assets are checked against a data contract.  The process ends here for any other type of element.");

        Map<String, String> requestParameters = new HashMap<>();

        requestParameters.put(TypeCasterRequestParameter.CANDIDATE_TYPE_NAMES.getName(), OpenMetadataType.ASSET.typeName);

        this.addEnforcementStepExecutor(checkTypeStepGUID, RequestTypeDefinition.GET_ELEMENT_TYPE, requestParameters, null);
        archiveHelper.addGovernanceActionProcessFlow(processGUID, null, null, checkTypeStepGUID);

        /*
         * Step 2 - check the asset against its contract.
         */
        String evaluateStepGUID = this.addEnforcementStep(processGUID, "EvaluateContract", "Check the asset against its data contract", "The process ends here if the asset meets its contract, has no contract, or nothing is known about it that the contract describes.");

        this.addEnforcementStepExecutor(evaluateStepGUID, RequestTypeDefinition.EVALUATE_DATA_CONTRACT, null, null);
        archiveHelper.addNextGovernanceActionProcessStep(checkTypeStepGUID, OpenMetadataType.ASSET.typeName, false, evaluateStepGUID);

        /*
         * Step 3 - move an asset that fails into the quarantine zone.  The zone publisher passes on the zones
         * that the asset was in.
         */
        String quarantineStepGUID = this.addEnforcementStep(processGUID, "QuarantineAsset", "Move the asset to the quarantine zone", "The asset's zones are replaced by the zones named in the quarantineZones request parameter.");

        requestParameters = new HashMap<>();
        requestParameters.put(QUARANTINE_ZONES_PARAMETER, DEFAULT_QUARANTINE_ZONE);

        Map<String, String> requestParameterMap = new HashMap<>();

        requestParameterMap.put(QUARANTINE_ZONES_PARAMETER, ZonePublisherRequestParameter.PUBLISH_ZONES.getName());

        this.addEnforcementStepExecutor(quarantineStepGUID, RequestTypeDefinition.ZONE_MEMBER, requestParameters, requestParameterMap);
        archiveHelper.addNextGovernanceActionProcessStep(evaluateStepGUID, ODCSContractEvaluatorGuard.CONTRACT_BUSINESS_VIOLATION.getName(), false, quarantineStepGUID);
        archiveHelper.addNextGovernanceActionProcessStep(evaluateStepGUID, ODCSContractEvaluatorGuard.CONTRACT_CRITICAL_DRIFT.getName(), false, quarantineStepGUID);

        /*
         * Step 4 - ask the steward to deal with it.
         */
        String informStepGUID = this.addEnforcementStep(processGUID, "InformSteward", "Ask the steward to deal with the failure", "A to do is created for the steward.  It describes what was found and has the asset and the contract attached.");

        requestParameters = new HashMap<>();
        requestParameters.put(StewardInformerRequestParameter.TEMPLATE_GUID.getName(), toDoTemplateGUID);
        requestParameters.put(StewardInformerRequestParameter.TO_DO_ACTION_TARGET_NAME.getName(), TO_DO_ACTION_TARGET_NAME);

        this.addEnforcementStepExecutor(informStepGUID, RequestTypeDefinition.INFORM_STEWARD, requestParameters, null);
        archiveHelper.addNextGovernanceActionProcessStep(quarantineStepGUID, ZonePublisherGuard.ZONE_ASSIGNED.getName(), false, informStepGUID);

        /*
         * Step 5 - wait for the steward.
         */
        String waitStepGUID = this.addEnforcementStep(processGUID, "WaitForSteward", "Wait for the steward", "The process waits until the steward completes the to do.  It ends here, with the asset still in quarantine, if the to do is cancelled or abandoned.");

        this.addEnforcementStepExecutor(waitStepGUID, RequestTypeDefinition.WAIT_FOR_STEWARD, null, null);
        archiveHelper.addNextGovernanceActionProcessStep(informStepGUID, StewardInformerGuard.STEWARD_INFORMED.getName(), false, waitStepGUID);

        /*
         * Step 6 - check the asset again.  If it still fails, the steward is asked again.
         */
        String reevaluateStepGUID = this.addEnforcementStep(processGUID, "ReevaluateContract", "Check the asset against its data contract again", "If the asset still does not meet its contract, the steward is asked again.");

        this.addEnforcementStepExecutor(reevaluateStepGUID, RequestTypeDefinition.EVALUATE_DATA_CONTRACT, null, null);
        archiveHelper.addNextGovernanceActionProcessStep(waitStepGUID, WaitForStewardGuard.TO_DOS_COMPLETED.getName(), false, reevaluateStepGUID);
        archiveHelper.addNextGovernanceActionProcessStep(reevaluateStepGUID, ODCSContractEvaluatorGuard.CONTRACT_BUSINESS_VIOLATION.getName(), false, informStepGUID);
        archiveHelper.addNextGovernanceActionProcessStep(reevaluateStepGUID, ODCSContractEvaluatorGuard.CONTRACT_CRITICAL_DRIFT.getName(), false, informStepGUID);

        /*
         * Step 7 - return the asset to the zones that it came from.  The zones that the quarantine step passed
         * on become the zones to publish.
         */
        String restoreStepGUID = this.addEnforcementStep(processGUID, "RestoreZones", "Return the asset to the zones that it came from", "The asset's zones are set back to those it was in before it was quarantined.  If it was in no zones, it is in none again.");

        requestParameterMap = new HashMap<>();
        requestParameterMap.put(ZonePublisherRequestParameter.PUBLISH_ZONES.getName(), QUARANTINE_ZONES_PARAMETER);
        requestParameterMap.put(ZonePublisherRequestParameter.PREVIOUS_ZONES.getName(), ZonePublisherRequestParameter.PUBLISH_ZONES.getName());

        this.addEnforcementStepExecutor(restoreStepGUID, RequestTypeDefinition.ZONE_MEMBER, null, requestParameterMap);
        archiveHelper.addNextGovernanceActionProcessStep(reevaluateStepGUID, ODCSContractEvaluatorGuard.CONTRACT_PASSED.getName(), false, restoreStepGUID);

        /*
         * Step 8 - record the decision to release the asset.
         */
        String decisionStepGUID = this.addEnforcementStep(processGUID, "RecordDecision", "Record the decision to release the asset", "A decision is recorded.  It is linked to the asset as its outcome, and to the contract and the steward's to dos as the evidence for it.");

        requestParameters = new HashMap<>();
        requestParameters.put(DecisionRecorderRequestParameter.DECISION_TITLE.getName(), "Release from quarantine");
        requestParameters.put(DecisionRecorderRequestParameter.DECISION_SUMMARY.getName(), "The data now meets its data contract and has been returned to the zones that it came from.");
        requestParameters.put(DecisionRecorderRequestParameter.RECORDED_REQUEST_PARAMETERS.getName(), "contractName,contractResult,contractFindings");

        this.addEnforcementStepExecutor(decisionStepGUID, RequestTypeDefinition.RECORD_DECISION, requestParameters, null);
        archiveHelper.addNextGovernanceActionProcessStep(restoreStepGUID, ZonePublisherGuard.ZONE_ASSIGNED.getName(), false, decisionStepGUID);
        archiveHelper.addNextGovernanceActionProcessStep(restoreStepGUID, ZonePublisherGuard.NO_ZONES_DETECTED.getName(), false, decisionStepGUID);

        /*
         * Show the request types that the process uses in the solution blueprint.
         */
        archiveHelper.addSolutionLinkingWireRelationship(processComponentGUID, RequestTypeDefinition.GET_ELEMENT_TYPE.getSolutionComponentGUID(), "step 1", "Check that the element is an asset.", null);
        archiveHelper.addSolutionLinkingWireRelationship(processComponentGUID, RequestTypeDefinition.EVALUATE_DATA_CONTRACT.getSolutionComponentGUID(), "steps 2 and 6", "Check the asset against its data contract.", null);
        archiveHelper.addSolutionLinkingWireRelationship(processComponentGUID, RequestTypeDefinition.ZONE_MEMBER.getSolutionComponentGUID(), "steps 3 and 7", "Quarantine the asset, and later return it to the zones that it came from.", null);
        archiveHelper.addSolutionLinkingWireRelationship(processComponentGUID, RequestTypeDefinition.INFORM_STEWARD.getSolutionComponentGUID(), "step 4", "Ask the steward to deal with the failure.", null);
        archiveHelper.addSolutionLinkingWireRelationship(processComponentGUID, RequestTypeDefinition.WAIT_FOR_STEWARD.getSolutionComponentGUID(), "step 5", "Wait for the steward.", null);
        archiveHelper.addSolutionLinkingWireRelationship(processComponentGUID, RequestTypeDefinition.RECORD_DECISION.getSolutionComponentGUID(), "step 8", "Record the decision to release the asset.", null);

        return processComponentGUID;
    }


    /**
     * Main program to initiate the archive writer for the Bitol content pack.
     *
     * @param args ignored
     */
    public static void main(String[] args)
    {
        try
        {
            BitolArchiveWriter archiveWriter = new BitolArchiveWriter();
            archiveWriter.writeOpenMetadataArchive();
        }
        catch (Exception error)
        {
            System.err.println("Exception: " + error);
            System.exit(-1);
        }
    }
}
