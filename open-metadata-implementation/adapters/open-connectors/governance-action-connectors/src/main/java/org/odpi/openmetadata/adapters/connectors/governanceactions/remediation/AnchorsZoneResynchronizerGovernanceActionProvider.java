/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.remediation;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;

import java.util.ArrayList;

/**
 * AnchorsZoneResynchronizerGovernanceActionProvider is the OCF connector provider for the Anchors Zone
 * Resynchronizer Governance Action Service.  This is a Remediation Governance Action Service.
 */
public class AnchorsZoneResynchronizerGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = AnchorsZoneResynchronizerGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * connector implementation.
     */
    public AnchorsZoneResynchronizerGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.ANCHORS_ZONE_RESYNCHRONIZER,
              connectorClassName,
              null);

        supportedActionTargetTypes = new ArrayList<>();
        supportedActionTargetTypes.add(ActionTarget.ANY_ELEMENT.getActionTargetType());

        producedGuards = AnchorsZoneResynchronizerGuard.getGuardTypes();
    }
}
