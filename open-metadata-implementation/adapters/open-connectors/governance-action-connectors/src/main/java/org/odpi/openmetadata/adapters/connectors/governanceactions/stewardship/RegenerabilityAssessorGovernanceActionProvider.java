/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.frameworks.connectors.properties.beans.ConnectorType;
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
    private static final String connectorTypeGUID          = "53c6ab95-9dfc-4df0-9e0a-04e4b3fcc04b";
    private static final String connectorTypeQualifiedName = "Egeria:GovernanceActionService:Stewardship:RegenerabilityAssessor";
    private static final String connectorTypeDisplayName   = "Regenerability Assessor Governance Action Service";
    private static final String connectorTypeDescription   = "Works out whether the content described by an element can be produced again: it finds the process that produces it from the lineage, checks whether each of that process's inputs is still present, and records the result in the DerivedData classification.";

    private static final String connectorClassName = RegenerabilityAssessorGovernanceActionConnector.class.getName();



    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * governance action service implementation.
     */
    public RegenerabilityAssessorGovernanceActionProvider()
    {
        super();
        super.setConnectorClassName(connectorClassName);

        supportedRequestParameters = RegenerabilityAssessorRequestParameter.getRequestParameterTypes();

        supportedActionTargetTypes = new ArrayList<>();
        supportedActionTargetTypes.add(ActionTarget.ANY_ELEMENT.getActionTargetType());

        producedGuards = RegenerabilityAssessorGuard.getGuardTypes();

        ConnectorType connectorType = new ConnectorType();
        connectorType.setGUID(connectorTypeGUID);
        connectorType.setQualifiedName(connectorTypeQualifiedName);
        connectorType.setDisplayName(connectorTypeDisplayName);
        connectorType.setDescription(connectorTypeDescription);
        connectorType.setConnectorProviderClassName(this.getClass().getName());
        connectorType.setSupportedAssetTypeName(supportedAssetTypeName);
        connectorType.setSupportedDeployedImplementationType(supportedDeployedImplementationType);

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (RegenerabilityAssessorRequestParameter requestParameter : RegenerabilityAssessorRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        connectorType.setRecognizedConfigurationProperties(recognizedConfigurationProperties);

        super.connectorTypeBean = connectorType;
    }
}
