/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.frameworks.connectors.properties.beans.ConnectorType;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyActionTarget;

/**
 * EvaluateAnnotationsGovernanceActionProvider is the OCF connector provider for the "Evaluate Annotations"
 * Governance Action Service.
 */
public class EvaluateAnnotationsGovernanceActionProvider extends GovernanceActionServiceProviderBase
{
    private static final String  connectorTypeGUID = "02e8bace-0035-4e80-afef-f5677a8c5ba4";
    private static final String  connectorTypeQualifiedName = "Egeria:GovernanceActionService:Stewardship:EvaluateAnnotations";
    private static final String  connectorTypeDisplayName = "Evaluate Annotations Governance Action Service";
    private static final String  connectorTypeDescription = "Governance Action Service that checks whether there are Request For Action Annotations in a survey report.";

    private static final String connectorClassName = EvaluateAnnotationsGovernanceActionConnector.class.getName();


    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public EvaluateAnnotationsGovernanceActionProvider()
    {
        super();
        super.setConnectorClassName(connectorClassName);

        super.supportedActionTargetTypes = SurveyActionTarget.getStewardshipReviewActionTargetTypes();
        super.supportedActionTargetTypes.add(ActionTarget.SPONSOR.getActionTargetType());
        super.producedActionTargetTypes  = SurveyActionTarget.getStewardshipHandoverActionTargetTypes();
        super.producedGuards             = EvaluateAnnotationsGuard.getGuardTypes();


        ConnectorType connectorType = new ConnectorType();
        connectorType.setGUID(connectorTypeGUID);
        connectorType.setQualifiedName(connectorTypeQualifiedName);
        connectorType.setDisplayName(connectorTypeDisplayName);
        connectorType.setDescription(connectorTypeDescription);
        connectorType.setConnectorProviderClassName(this.getClass().getName());
        connectorType.setSupportedAssetTypeName(supportedAssetTypeName);
        connectorType.setSupportedDeployedImplementationType(supportedDeployedImplementationType);

        super.connectorTypeBean = connectorType;
    }
}
