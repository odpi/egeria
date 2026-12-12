/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.remediation;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;

import java.util.ArrayList;

/**
 * OriginSeekerGovernanceActionProvider is the OCF connector provider for the Origin Seeker Governance Action Service.
 * This is a Remediation Governance Action Service.
 */
public class OriginSeekerGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    /**
     * Name of the target action where the asset's unique identifier.
     */
    private static final String ACTION_TARGET_NAME      = "assetGUID";

    private static final String connectorClassName = OriginSeekerGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public OriginSeekerGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.ORIGIN_SEEKER,
              connectorClassName,
              null);

        producedGuards = OriginSeekerGuard.getGuardTypes();

        supportedActionTargetTypes = new ArrayList<>();
        super.supportedActionTargetTypes.add(ActionTarget.NEW_ASSET.getActionTargetType());
    }
}
