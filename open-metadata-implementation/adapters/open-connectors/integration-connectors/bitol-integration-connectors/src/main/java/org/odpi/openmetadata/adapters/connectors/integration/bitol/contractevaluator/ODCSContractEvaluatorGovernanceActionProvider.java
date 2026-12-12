/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.integration.bitol.contractevaluator;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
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

    private static final String connectorClassName = ODCSContractEvaluatorGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * governance action service implementation.
     */
    public ODCSContractEvaluatorGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.ODCS_CONTRACT_EVALUATOR,
              connectorClassName,
              null);

        supportedRequestParameters = ODCSContractEvaluatorRequestParameter.getRequestParameterTypes();
        supportedActionTargetTypes = ODCSContractEvaluatorActionTarget.getSupportedActionTargetTypes();
        producedActionTargetTypes  = ODCSContractEvaluatorActionTarget.getProducedActionTargetTypes();
        producedGuards             = ODCSContractEvaluatorGuard.getGuardTypes();

        List<String> recognizedConfigurationProperties = new ArrayList<>();
        for (ODCSContractEvaluatorRequestParameter requestParameter : ODCSContractEvaluatorRequestParameter.values())
        {
            recognizedConfigurationProperties.add(requestParameter.getName());
        }
        super.connectorTypeBean.setRecognizedConfigurationProperties(recognizedConfigurationProperties);
    }
}
