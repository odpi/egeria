/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.frameworks.connectors.properties.beans.ConnectorType;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.ActionTargetType;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.List;

/**
 * DecisionRecorderGovernanceActionProvider is the OCF connector provider for the Decision Recorder
 * governance action service.  This service records a decision about the elements that it is given.
 */
public class DecisionRecorderGovernanceActionProvider extends GovernanceActionServiceProviderBase
{
    private static final String connectorTypeGUID          = "c84e7d15-2f0b-4a6c-b1d9-3e5f7a9c0b24";
    private static final String connectorTypeQualifiedName = "Egeria:GovernanceActionService:Stewardship:DecisionRecorder";
    private static final String connectorTypeDisplayName   = "Decision Recorder Governance Action Service";
    private static final String connectorTypeDescription   = "Records a decision about the elements supplied as action targets, linked to the elements that were assessed in making it.";

    private static final String connectorClassName = DecisionRecorderGovernanceActionConnector.class.getName();

    /**
     * The name of the action target that the new decision is passed on as.
     */
    public static final String DECISION_ACTION_TARGET_NAME = "decision";


    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * governance action service implementation.
     */
    public DecisionRecorderGovernanceActionProvider()
    {
        super();
        super.setConnectorClassName(connectorClassName);

        supportedRequestParameters = DecisionRecorderRequestParameter.getRequestParameterTypes();

        supportedActionTargetTypes = new ArrayList<>();
        supportedActionTargetTypes.add(ActionTarget.NEW_ASSET.getActionTargetType());
        supportedActionTargetTypes.add(ActionTarget.STEWARD.getActionTargetType());
        supportedActionTargetTypes.add(ActionTarget.ANY_REFERENCEABLE.getActionTargetType());

        ActionTargetType decisionActionTarget = new ActionTargetType();

        decisionActionTarget.setName(DECISION_ACTION_TARGET_NAME);
        decisionActionTarget.setDescription("The decision that has been recorded.");
        decisionActionTarget.setOpenMetadataTypeName(OpenMetadataType.DECISION.typeName);

        producedActionTargetTypes = new ArrayList<>();
        producedActionTargetTypes.add(decisionActionTarget);

        producedGuards = DecisionRecorderGuard.getGuardTypes();

        ConnectorType connectorType = new ConnectorType();
        connectorType.setGUID(connectorTypeGUID);
        connectorType.setQualifiedName(connectorTypeQualifiedName);
        connectorType.setDisplayName(connectorTypeDisplayName);
        connectorType.setDescription(connectorTypeDescription);
        connectorType.setConnectorProviderClassName(this.getClass().getName());
        connectorType.setSupportedAssetTypeName(supportedAssetTypeName);
        connectorType.setSupportedDeployedImplementationType(supportedDeployedImplementationType);

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (DecisionRecorderRequestParameter requestParameter : DecisionRecorderRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        connectorType.setRecognizedConfigurationProperties(recognizedConfigurationProperties);

        super.connectorTypeBean = connectorType;
    }
}
