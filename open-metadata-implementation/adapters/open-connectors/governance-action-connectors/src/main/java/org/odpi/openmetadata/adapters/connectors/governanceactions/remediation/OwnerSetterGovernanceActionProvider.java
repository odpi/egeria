/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.remediation;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;

import java.util.ArrayList;
import java.util.List;

/**
 * OwnerSetterGovernanceActionProvider is the OCF connector provider for the Owner Setter Governance Action Service.
 * This is a Remediation Governance Action Service.
 */
public class OwnerSetterGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = OwnerSetterGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public OwnerSetterGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.OWNER_SETTER,
              connectorClassName,
              null);

        supportedRequestParameters = OwnerSetterRequestParameter.getRequestParameterTypes();

        supportedActionTargetTypes = new ArrayList<>();
        supportedActionTargetTypes.add(ActionTarget.ANY_REFERENCEABLE.getActionTargetType());

        producedGuards = OwnerSetterGuard.getGuardTypes();

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (OwnerSetterRequestParameter requestParameter : OwnerSetterRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        super.connectorTypeBean.setRecognizedConfigurationProperties(recognizedConfigurationProperties);
    }
}
