/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.verification;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;

import java.util.ArrayList;
import java.util.List;

/**
 * TypeCasterGovernanceActionProvider is the OCF connector provider for the Type Caster Governance Action Service.
 * This is a Verification Governance Action Service.
 */
public class TypeCasterGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = TypeCasterGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public TypeCasterGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.TYPE_CASTER,
              connectorClassName,
              null);

        supportedRequestParameters = TypeCasterRequestParameter.getRequestParameterTypes();

        supportedActionTargetTypes = new ArrayList<>();
        supportedActionTargetTypes.add(ActionTarget.ANY_REFERENCEABLE.getActionTargetType());

        producedGuards = TypeCasterGuard.getGuardTypes();

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (TypeCasterRequestParameter requestParameter : TypeCasterRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        super.connectorTypeBean.setRecognizedConfigurationProperties(recognizedConfigurationProperties);
    }
}
