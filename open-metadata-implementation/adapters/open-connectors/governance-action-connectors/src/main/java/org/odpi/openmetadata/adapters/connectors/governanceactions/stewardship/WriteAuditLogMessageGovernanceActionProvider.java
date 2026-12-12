/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;

/**
 * WriteAuditLogMessageGovernanceActionProvider is the OCF connector provider for the "Write to Audit Log"
 * Governance Action Service.
 */
public class WriteAuditLogMessageGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = WriteAuditLogMessageGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public WriteAuditLogMessageGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.WRITE_AUDIT_LOG_MESSAGE,
              connectorClassName,
              null);

        super.supportedRequestParameters = WriteAuditLogRequestParameter.getRequestParameterTypes();
        super.producedGuards = WriteAuditLogGuard.getGuardTypes();
    }
}
