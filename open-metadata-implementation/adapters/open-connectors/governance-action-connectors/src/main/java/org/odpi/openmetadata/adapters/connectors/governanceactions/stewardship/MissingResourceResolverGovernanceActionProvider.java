/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;

import java.util.ArrayList;
import java.util.List;

/**
 * MissingResourceResolverGovernanceActionProvider is the OCF connector provider for the Missing Resource Resolver
 * governance action service.  This service records a steward's conclusion about a resource that could not be found.
 */
public class MissingResourceResolverGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = MissingResourceResolverGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * governance action service implementation.
     */
    public MissingResourceResolverGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.MISSING_RESOURCE_RESOLVER,
              connectorClassName,
              null);

        supportedRequestParameters = MissingResourceResolverRequestParameter.getRequestParameterTypes();

        supportedActionTargetTypes = new ArrayList<>();
        supportedActionTargetTypes.add(ActionTarget.ANY_ELEMENT.getActionTargetType());

        producedGuards = MissingResourceResolverGuard.getGuardTypes();

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (MissingResourceResolverRequestParameter requestParameter : MissingResourceResolverRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        super.connectorTypeBean.setRecognizedConfigurationProperties(recognizedConfigurationProperties);
    }
}
