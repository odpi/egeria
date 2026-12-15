/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.adapters.connectors.EgeriaOpenConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionServiceProviderBase;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyActionTarget;

/**
 * EvaluateAnnotationsGovernanceActionProvider is the OCF connector provider for the "Evaluate Annotations"
 * Governance Action Service.
 */
public class EvaluateAnnotationsGovernanceActionProvider extends GovernanceActionServiceProviderBase
{

    private static final String connectorClassName = EvaluateAnnotationsGovernanceActionConnector.class.getName();

    /**
     * Constructor used to initialize the ConnectorProviderBase with the Java class name of the specific
     * store implementation.
     */
    public EvaluateAnnotationsGovernanceActionProvider()
    {
        super(EgeriaOpenConnectorDefinition.EVALUATE_ANNOTATIONS,
              connectorClassName,
              null);

        super.supportedActionTargetTypes = SurveyActionTarget.getStewardshipReviewActionTargetTypes();
        super.supportedActionTargetTypes.add(ActionTarget.SPONSOR.getActionTargetType());
        super.producedActionTargetTypes  = SurveyActionTarget.getStewardshipHandoverActionTargetTypes();
        super.producedGuards             = EvaluateAnnotationsGuard.getGuardTypes();
    }
}
