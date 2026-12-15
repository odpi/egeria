/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.remediation;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;

import java.util.ArrayList;
import java.util.List;

/**
 * OriginSetterGovernanceActionProvider is the OCF connector provider for the Origin Setter Governance Action Service.
 * This is a Remediation Governance Action Service.
 */
public class OriginSetterGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = OriginSetterGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public OriginSetterGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.ORIGIN_SETTER,
              connectorClassName,
              null);

        supportedRequestParameters = OriginSetterRequestParameter.getRequestParameterTypes();

        supportedActionTargetTypes = new ArrayList<>();
        supportedActionTargetTypes.add(ActionTarget.ANY_REFERENCEABLE.getActionTargetType());

        producedGuards = OriginSetterGuard.getGuardTypes();

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (OriginSetterRequestParameter requestParameter : OriginSetterRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        super.connectorTypeBean.setRecognizedConfigurationProperties(recognizedConfigurationProperties);
    }
}
