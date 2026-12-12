/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.watchdog;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.openwatchdog.controls.WatchdogActionTarget;
import org.odpi.openmetadata.frameworks.openwatchdog.controls.WatchdogRequestParameter;

import java.util.ArrayList;
import java.util.List;

/**
 * GenericElementWatchdogGovernanceActionProvider is the OCF connector provider for the generic element watchdog action service.
 * This is a Watchdog Action Service.  The provider initializes the ConnectorProviderBase with the connector's class name,
 * sets up the default connector type for this service and the definitions of its request types, properties and guards that
 * define and control its behaviour.
 */
public class GenericElementWatchdogGovernanceActionProvider extends GenericWatchdogGovernanceActionProvider
{

    /*
     * This is the name of the connector that this provider will create
     */
    private static final String connectorClassName = GenericElementWatchdogGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation. It also set up details of the properties that controls its behavior.
     */
    public GenericElementWatchdogGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.GENERIC_ELEMENT_WATCHDOG,
              connectorClassName,
              null);

        supportedRequestTypes = GenericElementRequestType.getRequestTypeTypes();
        supportedActionTargetTypes = WatchdogActionTarget.getInstanceActionTargetTypes();

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        recognizedConfigurationProperties.add(WatchdogRequestParameter.INTERESTING_TYPE_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.INSTANCE_TO_MONITOR.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.NEW_ELEMENT_PROCESS_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.UPDATED_ELEMENT_PROCESS_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.DELETED_ELEMENT_PROCESS_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.CLASSIFIED_ELEMENT_PROCESS_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.RECLASSIFIED_ELEMENT_PROCESS_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.DECLASSIFIED_ELEMENT_PROCESS_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.NEW_RELATIONSHIP_PROCESS_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.UPDATED_RELATIONSHIP_PROCESS_NAME.getName());
        recognizedConfigurationProperties.add(WatchdogRequestParameter.DELETED_RELATIONSHIP_PROCESS_NAME.getName());
        super.connectorTypeBean.setRecognizedConfigurationProperties(recognizedConfigurationProperties);
    }
}
