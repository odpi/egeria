/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;

import java.util.ArrayList;
import java.util.List;

/**
 * StewardInformerGovernanceActionProvider is the OCF connector provider for the Steward Informer Governance Action Service.
 * This is a Stewardship Governance Action Service.
 */
public class StewardInformerGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = StewardInformerGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public StewardInformerGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.STEWARD_INFORMER,
              connectorClassName,
              null);

        supportedRequestParameters = StewardInformerRequestParameter.getRequestParameterTypes();

        supportedActionTargetTypes = new ArrayList<>();
        supportedActionTargetTypes.add(ActionTarget.STEWARD.getActionTargetType());
        supportedActionTargetTypes.add(ActionTarget.SPONSOR.getActionTargetType());
        supportedActionTargetTypes.add(ActionTarget.ANY_REFERENCEABLE.getActionTargetType());

        producedActionTargetTypes = new ArrayList<>();
        producedActionTargetTypes.add(ActionTarget.NEW_ASSET.getActionTargetType());

        producedGuards = StewardInformerGuard.getGuardTypes();

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (StewardInformerRequestParameter requestParameter : StewardInformerRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        super.connectorTypeBean.setRecognizedConfigurationProperties(recognizedConfigurationProperties);
    }
}
