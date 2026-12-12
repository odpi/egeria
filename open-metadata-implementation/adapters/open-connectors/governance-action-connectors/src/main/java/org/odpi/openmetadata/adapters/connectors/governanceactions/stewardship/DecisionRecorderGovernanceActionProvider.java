/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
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
        super(EgeriaOpenConnectorDefinition.DECISION_RECORDER,
              connectorClassName,
              null);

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

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (DecisionRecorderRequestParameter requestParameter : DecisionRecorderRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        super.connectorTypeBean.setRecognizedConfigurationProperties(recognizedConfigurationProperties);
    }
}
