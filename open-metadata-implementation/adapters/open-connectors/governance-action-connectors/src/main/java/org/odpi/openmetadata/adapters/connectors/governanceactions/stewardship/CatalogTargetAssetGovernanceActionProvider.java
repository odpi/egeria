/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.connectors.controls.SupportedTechnologyType;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.odpi.openmetadata.frameworks.openmetadata.definitions.DeployedImplementationTypeDefinition;

import java.util.List;

/**
 * CatalogTargetAssetGovernanceActionProvider is the OCF connector provider for the "catalog-asset"
 * Governance Action Service.
 */
public class CatalogTargetAssetGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = CatalogTargetAssetGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public CatalogTargetAssetGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.CATALOG_TARGET_ASSET,
              connectorClassName,
              null);

        super.supportedRequestParameters = ManageAssetRequestParameter.getRequestParameterTypes();
        super.producedGuards = CatalogTargetAssetGuard.getGuardTypes();
        super.supportedActionTargetTypes = List.of(ActionTarget.INTEGRATION_CONNECTOR.getActionTargetType());
        super.producedActionTargetTypes = List.of(ActionTarget.NEW_ASSET.getActionTargetType());

        super.supportedTechnologyTypes = SupportedTechnologyType.getSupportedTechnologyTypes(new DeployedImplementationTypeDefinition[]{
                DeployedImplementationType.SOFTWARE_SERVER,
                DeployedImplementationType.DATA_ASSET});
    }
}
