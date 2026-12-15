/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.remediation;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.ActionTargetType;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;

/**
 * QualifiedNamePeerDuplicateGovernanceActionProvider is the OCF connector provider for the Deduplication Governance Action Service.
 * This is a Remediation Governance Action Service.
 */
public class QualifiedNamePeerDuplicateGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    static final String ACTION_TARGET_NAME = "elementGUID";

    private static final String connectorClassName = QualifiedNamePeerDuplicateGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * connector implementation.
     */
    public QualifiedNamePeerDuplicateGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.QUALIFIED_NAME_PEER_DEDUPLICATOR,
              connectorClassName,
              null);

        producedGuards = QualifiedNamePeerDuplicateGuard.getGuardTypes();

        supportedActionTargetTypes = new ArrayList<>();
        ActionTargetType actionTargetType = new ActionTargetType();

        actionTargetType.setName(ACTION_TARGET_NAME);
        actionTargetType.setOpenMetadataTypeName(OpenMetadataType.REFERENCEABLE.typeName);

        super.supportedActionTargetTypes.add(actionTargetType);
    }
}
