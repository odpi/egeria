/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.watchdog;


import org.odpi.openmetadata.frameworks.connectors.OpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.openwatchdog.WatchdogActionServiceProvider;

import java.util.List;


/**
 * GenericWatchdogGovernanceActionProvider is the base class for the OCF connector providers of the generic watchdog
 * action services.  The WatchdogActionServiceProvider sets up the standard watchdog request parameters, guards and
 * action targets.
 */
public abstract class GenericWatchdogGovernanceActionProvider extends WatchdogActionServiceProvider
{
    /**
     * Constructor for an open connector provider.
     *
     * @param openConnectorDescription             connector definition
     * @param connectorClassName                   connector class name
     * @param recognizedConfigurationPropertyNames list of recognized configuration property names
     */
    public GenericWatchdogGovernanceActionProvider(OpenConnectorDefinition openConnectorDescription,
                                                   String                  connectorClassName,
                                                   List<String>            recognizedConfigurationPropertyNames)
    {
        super(openConnectorDescription, connectorClassName, recognizedConfigurationPropertyNames);
    }
}
