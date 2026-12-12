/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.subscriptions;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;

import java.util.List;

/**
 * CreateSubscriptionGovernanceActionProvider is the OCF connector provider for the "Create Asset"
 * Governance Action Service.
 */
public class CreateSubscriptionGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = CreateSubscriptionGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public CreateSubscriptionGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.CREATE_SUBSCRIPTION,
              connectorClassName,
              null);

        super.supportedRequestParameters = ManageDigitalSubscriptionRequestParameter.getRequestParameterTypes();
        super.producedGuards = ManageDigitalSubscriptionGuard.getGuardTypes();
        super.producedActionTargetTypes = List.of(ActionTarget.NEW_DIGITAL_SUBSCRIPTION.getActionTargetType());
        super.supportedActionTargetTypes = ManageDigitalSubscriptionActionTarget.getCreateSubscriptionActionTargetTypes();

        super.supportedTechnologyTypes = null;
    }
}
