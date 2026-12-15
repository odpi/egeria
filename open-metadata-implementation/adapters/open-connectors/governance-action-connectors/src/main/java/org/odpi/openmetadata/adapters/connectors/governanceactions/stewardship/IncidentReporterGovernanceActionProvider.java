/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;

import java.util.ArrayList;
import java.util.List;

/**
 * IncidentReporterGovernanceActionProvider is the OCF connector provider for the Incident Reporter Governance Action Service.
 * This is a Stewardship Governance Action Service.
 */
public class IncidentReporterGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = IncidentReporterGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public IncidentReporterGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.INCIDENT_REPORTER,
              connectorClassName,
              null);

        supportedRequestParameters = IncidentReporterRequestParameter.getRequestParameterTypes();

        supportedActionTargetTypes = new ArrayList<>();
        supportedActionTargetTypes.add(ActionTarget.ANY_REFERENCEABLE.getActionTargetType());

        producedActionTargetTypes = new ArrayList<>();
        producedActionTargetTypes.add(ActionTarget.NEW_ASSET.getActionTargetType());

        producedGuards = IncidentReporterGuard.getGuardTypes();

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (IncidentReporterRequestParameter requestParameter : IncidentReporterRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        super.connectorTypeBean.setRecognizedConfigurationProperties(recognizedConfigurationProperties);
    }
}
