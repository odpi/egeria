/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.frameworks.connectors.properties.beans.ConnectorType;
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
    private static final String connectorTypeGUID          = "55dc8203-0417-4369-8ebc-62af0f0e9a76";
    private static final String connectorTypeQualifiedName = "Egeria:GovernanceActionService:Stewardship:MissingResourceResolver";
    private static final String connectorTypeDisplayName   = "Missing Resource Resolver Governance Action Service";
    private static final String connectorTypeDescription   = "Records a steward's conclusion about a resource that could not be found: either the resource has gone and its catalog entry is archived, or the catalog entry is kept.";

    private static final String connectorClassName = MissingResourceResolverGovernanceActionConnector.class.getName();



    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * governance action service implementation.
     */
    public MissingResourceResolverGovernanceActionProvider()
    {
        super();
        super.setConnectorClassName(connectorClassName);

        supportedRequestParameters = MissingResourceResolverRequestParameter.getRequestParameterTypes();

        supportedActionTargetTypes = new ArrayList<>();
        supportedActionTargetTypes.add(ActionTarget.ANY_ELEMENT.getActionTargetType());

        producedGuards = MissingResourceResolverGuard.getGuardTypes();

        ConnectorType connectorType = new ConnectorType();
        connectorType.setGUID(connectorTypeGUID);
        connectorType.setQualifiedName(connectorTypeQualifiedName);
        connectorType.setDisplayName(connectorTypeDisplayName);
        connectorType.setDescription(connectorTypeDescription);
        connectorType.setConnectorProviderClassName(this.getClass().getName());
        connectorType.setSupportedAssetTypeName(supportedAssetTypeName);
        connectorType.setSupportedDeployedImplementationType(supportedDeployedImplementationType);

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (MissingResourceResolverRequestParameter requestParameter : MissingResourceResolverRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        connectorType.setRecognizedConfigurationProperties(recognizedConfigurationProperties);

        super.connectorTypeBean = connectorType;
    }
}
