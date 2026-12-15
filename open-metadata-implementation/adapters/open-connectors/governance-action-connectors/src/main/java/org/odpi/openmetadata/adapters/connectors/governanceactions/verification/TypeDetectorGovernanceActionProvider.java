/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.verification;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;

import java.util.ArrayList;
import java.util.List;

/**
 * TypeDetectorGovernanceActionProvider is the OCF connector provider for the Type Detector Governance Action Service.
 * This is a Verification Governance Action Service.
 */
public class TypeDetectorGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = TypeDetectorGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public TypeDetectorGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.TYPE_DETECTOR,
              connectorClassName,
              null);

        supportedRequestParameters = TypeDetectorRequestParameter.getRequestParameterTypes();

        supportedActionTargetTypes = new ArrayList<>();
        supportedActionTargetTypes.add(ActionTarget.ANY_REFERENCEABLE.getActionTargetType());

        producedGuards = TypeDetectorGuard.getGuardTypes();

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (TypeDetectorRequestParameter requestParameter : TypeDetectorRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        super.connectorTypeBean.setRecognizedConfigurationProperties(recognizedConfigurationProperties);
    }
}
