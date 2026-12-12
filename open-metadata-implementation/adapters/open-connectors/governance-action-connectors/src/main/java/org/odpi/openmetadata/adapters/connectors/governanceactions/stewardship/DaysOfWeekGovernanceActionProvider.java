/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;

/**
 * DaysOfWeekGovernanceActionProvider is the OCF connector provider for the "Days Of the Week" Governance Action Service.
 */
public class DaysOfWeekGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = DaysOfWeekGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public DaysOfWeekGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.DAYS_OF_WEEK,
              connectorClassName,
              null);

        producedGuards = DaysOfWeekGuard.getGuardTypes();
    }
}
