/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.AdoptDirectoryLayoutActionTarget;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.AdoptDirectoryLayoutGuard;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.AdoptDirectoryLayoutRequestParameter;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.ConnectorType;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;

import java.util.ArrayList;
import java.util.List;

/**
 * AdoptDirectoryLayoutGovernanceActionProvider is the OCF connector provider for the Adopt Directory Layout
 * governance action service.  This service turns the layout that the folder survey proposed for a directory
 * into the directory's layout standard.
 */
public class AdoptDirectoryLayoutGovernanceActionProvider extends GovernanceActionServiceProviderBase
{
    private static final String connectorTypeGUID          = "376e8f39-b18a-48d7-bd63-61c78ade9d83";
    private static final String connectorTypeQualifiedName = "Egeria:GovernanceActionService:Stewardship:AdoptDirectoryLayout";
    private static final String connectorTypeDisplayName   = "Adopt Directory Layout Governance Action Service";
    private static final String connectorTypeDescription   = "Adopts the layout that the folder survey proposed for a directory as the directory's layout standard.";

    private static final String connectorClassName = AdoptDirectoryLayoutGovernanceActionConnector.class.getName();


    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * governance action service implementation.
     */
    public AdoptDirectoryLayoutGovernanceActionProvider()
    {
        super();
        super.setConnectorClassName(connectorClassName);

        supportedRequestParameters = AdoptDirectoryLayoutRequestParameter.getRequestParameterTypes();
        supportedActionTargetTypes = AdoptDirectoryLayoutActionTarget.getSupportedActionTargetTypes();
        producedActionTargetTypes  = AdoptDirectoryLayoutActionTarget.getProducedActionTargetTypes();
        producedGuards             = AdoptDirectoryLayoutGuard.getGuardTypes();

        ConnectorType connectorType = new ConnectorType();
        connectorType.setGUID(connectorTypeGUID);
        connectorType.setQualifiedName(connectorTypeQualifiedName);
        connectorType.setDisplayName(connectorTypeDisplayName);
        connectorType.setDescription(connectorTypeDescription);
        connectorType.setConnectorProviderClassName(this.getClass().getName());
        connectorType.setSupportedAssetTypeName(supportedAssetTypeName);
        connectorType.setSupportedDeployedImplementationType(supportedDeployedImplementationType);

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (AdoptDirectoryLayoutRequestParameter requestParameter : AdoptDirectoryLayoutRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        connectorType.setRecognizedConfigurationProperties(recognizedConfigurationProperties);

        super.connectorTypeBean = connectorType;
    }
}
