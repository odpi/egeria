/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyActionTarget;
import org.odpi.openmetadata.frameworks.openwatchdog.WatchdogActionServiceProvider;

/**
 * WaitForStewardGovernanceActionProvider is the OCF connector provider for the "WaitForSteward"
 * Watchdog Action Service.  It runs in a watchdog action engine, such as EgeriaWatchdog, because it
 * listens for changes to the to dos that it is waiting for.
 */
public class WaitForStewardGovernanceActionProvider extends WatchdogActionServiceProvider
{

    private static final String connectorClassName = WaitForStewardGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public WaitForStewardGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.WAIT_FOR_STEWARD,
              connectorClassName,
              null);

        /*
         * The request parameters and produced action targets that the base provider sets up are for the generic
         * watchdogs.  This service has no request parameters, and it does not pass on any action targets.
         */
        supportedRequestParameters = null;
        supportedActionTargetTypes = SurveyActionTarget.getStewardshipHandoverActionTargetTypes();
        producedActionTargetTypes = null;
        producedGuards = WaitForStewardGuard.getGuardTypes();
    }
}
