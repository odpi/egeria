/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.AdoptDirectoryLayoutActionTarget;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.AdoptDirectoryLayoutGuard;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.AdoptDirectoryLayoutRequestParameter;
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

    private static final String connectorClassName = AdoptDirectoryLayoutGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * governance action service implementation.
     */
    public AdoptDirectoryLayoutGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.ADOPT_DIRECTORY_LAYOUT,
              connectorClassName,
              null);

        supportedRequestParameters = AdoptDirectoryLayoutRequestParameter.getRequestParameterTypes();
        supportedActionTargetTypes = AdoptDirectoryLayoutActionTarget.getSupportedActionTargetTypes();
        producedActionTargetTypes  = AdoptDirectoryLayoutActionTarget.getProducedActionTargetTypes();
        producedGuards             = AdoptDirectoryLayoutGuard.getGuardTypes();

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (AdoptDirectoryLayoutRequestParameter requestParameter : AdoptDirectoryLayoutRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        super.connectorTypeBean.setRecognizedConfigurationProperties(recognizedConfigurationProperties);
    }
}
