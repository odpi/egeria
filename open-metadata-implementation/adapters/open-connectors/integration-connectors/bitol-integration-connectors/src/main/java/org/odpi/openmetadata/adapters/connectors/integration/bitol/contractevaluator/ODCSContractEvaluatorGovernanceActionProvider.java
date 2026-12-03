/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.integration.bitol.contractevaluator;

import org.odpi.openmetadata.frameworks.connectors.properties.beans.ConnectorType;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;

import java.util.ArrayList;
import java.util.List;

/**
 * ODCSContractEvaluatorGovernanceActionProvider is the OCF connector provider for the ODCS Contract Evaluator
 * governance action service.  This service checks what is known about an asset against the Bitol Open Data
 * Contract Standard (ODCS) contract that covers it and reports the result as a guard.
 */
public class ODCSContractEvaluatorGovernanceActionProvider extends GovernanceActionServiceProviderBase
{
    private static final String connectorTypeGUID          = "5a1e2c7f-3b64-4d0e-9f8a-7c2d6e4b1a93";
    private static final String connectorTypeQualifiedName = "Egeria:GovernanceActionService:Verification:ODCSContractEvaluator";
    private static final String connectorTypeDisplayName   = "ODCS Contract Evaluator Governance Action Service";
    private static final String connectorTypeDescription   = "Checks what is known about an asset against the Bitol Open Data Contract Standard (ODCS) contract that covers it.";

    private static final String connectorClassName = ODCSContractEvaluatorGovernanceActionConnector.class.getName();


    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * governance action service implementation.
     */
    public ODCSContractEvaluatorGovernanceActionProvider()
    {
        super();
        super.setConnectorClassName(connectorClassName);

        supportedRequestParameters = ODCSContractEvaluatorRequestParameter.getRequestParameterTypes();
        supportedActionTargetTypes = ODCSContractEvaluatorActionTarget.getSupportedActionTargetTypes();
        producedActionTargetTypes  = ODCSContractEvaluatorActionTarget.getProducedActionTargetTypes();
        producedGuards             = ODCSContractEvaluatorGuard.getGuardTypes();

        ConnectorType connectorType = new ConnectorType();
        connectorType.setGUID(connectorTypeGUID);
        connectorType.setQualifiedName(connectorTypeQualifiedName);
        connectorType.setDisplayName(connectorTypeDisplayName);
        connectorType.setDescription(connectorTypeDescription);
        connectorType.setConnectorProviderClassName(this.getClass().getName());
        connectorType.setSupportedAssetTypeName(supportedAssetTypeName);
        connectorType.setSupportedDeployedImplementationType(supportedDeployedImplementationType);

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (ODCSContractEvaluatorRequestParameter requestParameter : ODCSContractEvaluatorRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        connectorType.setRecognizedConfigurationProperties(recognizedConfigurationProperties);

        super.connectorTypeBean = connectorType;
    }
}
