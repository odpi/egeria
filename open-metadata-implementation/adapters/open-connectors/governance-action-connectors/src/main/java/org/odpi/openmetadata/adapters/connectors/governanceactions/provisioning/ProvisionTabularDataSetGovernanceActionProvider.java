/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.provisioning;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;

/**
 * ProvisionTabularDataSetGovernanceActionProvider is the OCF connector provider for the Tabular Data Provisioning Governance Action Service.
 * This is a Provisioning Governance Action Service.
 */
public class ProvisionTabularDataSetGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = ProvisionTabularDataSetGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public ProvisionTabularDataSetGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.PROVISION_TABULAR_DATA_SET,
              connectorClassName,
              null);

        supportedRequestParameters = ProvisionTabularDataSetRequestParameter.getRequestParameterTypes();

        supportedActionTargetTypes = ProvisionTabularDatasetActionTarget.getActionTargetTypes();

        producedGuards = ProvisionTabularDataSetGuard.getGuardTypes();
    }
}
