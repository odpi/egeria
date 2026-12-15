/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;

import java.util.ArrayList;
import java.util.List;

/**
 * RegenerabilityAssessorGovernanceActionProvider is the OCF connector provider for the Regenerability Assessor
 * governance action service.  This service works out whether the content described by an element can be produced again.
 */
public class RegenerabilityAssessorGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = RegenerabilityAssessorGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * governance action service implementation.
     */
    public RegenerabilityAssessorGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.REGENERABILITY_ASSESSOR,
              connectorClassName,
              null);

        supportedRequestParameters = RegenerabilityAssessorRequestParameter.getRequestParameterTypes();

        supportedActionTargetTypes = new ArrayList<>();
        supportedActionTargetTypes.add(ActionTarget.ANY_ELEMENT.getActionTargetType());

        producedGuards = RegenerabilityAssessorGuard.getGuardTypes();

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (RegenerabilityAssessorRequestParameter requestParameter : RegenerabilityAssessorRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        super.connectorTypeBean.setRecognizedConfigurationProperties(recognizedConfigurationProperties);
    }
}
