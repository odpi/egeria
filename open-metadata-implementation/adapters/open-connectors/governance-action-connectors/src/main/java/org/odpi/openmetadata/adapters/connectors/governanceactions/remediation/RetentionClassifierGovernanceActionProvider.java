/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.remediation;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;

import java.util.ArrayList;

/**
 * RetentionClassifierGovernanceActionProvider is the OCF connector provider for the Retention Classifier Governance Action Service.
 * This is a Remediation Governance Action Service.
 */
public class RetentionClassifierGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = RetentionClassifierGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public RetentionClassifierGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.RETENTION_CLASSIFIER,
              connectorClassName,
              null);

        supportedRequestParameters = RetentionClassifierRequestParameter.getRequestParameterTypes();

        supportedActionTargetTypes = new ArrayList<>();
        supportedActionTargetTypes.add(ActionTarget.NEW_ASSET.getActionTargetType());
        supportedActionTargetTypes.add(ActionTarget.STEWARD.getActionTargetType());

        producedGuards = RetentionClassifierGuard.getGuardTypes();
    }
}
