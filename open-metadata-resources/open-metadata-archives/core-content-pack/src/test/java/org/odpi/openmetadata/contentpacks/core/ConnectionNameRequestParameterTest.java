/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.contentpacks.core;

import org.odpi.openmetadata.frameworks.opengovernance.controls.RequestParameter;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.RequestParameterType;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyActionServiceProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Every survey in the content packs, and every other governance service that opens the connector to one of its
 * action targets, tells its callers about the connectionName request parameter.
 */
public class ConnectionNameRequestParameterTest
{
    /**
     * The governance services that are not surveys but do open the connector to an asset.
     */
    private static final Set<GovernanceServiceDefinition> CONNECTOR_USERS = Set.of(GovernanceServiceDefinition.TABULAR_DATA_PROVISIONER,
                                                                                   GovernanceServiceDefinition.SUBSCRIPTION_PROVISIONER,
                                                                                   GovernanceServiceDefinition.OPEN_LINEAGE_RUN_PROFILER,
                                                                                   GovernanceServiceDefinition.OPEN_LINEAGE_DATA_SCOPE,
                                                                                   GovernanceServiceDefinition.OPEN_LINEAGE_DATA_QUALITY_SUMMARY);


    /**
     * Check the request parameters of each governance service.
     *
     * @throws Exception a connector provider class is missing
     */
    @Test
    public void connectionNameIsAdvertised() throws Exception
    {
        List<String> missing     = new ArrayList<>();
        int          surveyCount = 0;

        for (GovernanceServiceDefinition definition : GovernanceServiceDefinition.values())
        {
            boolean isSurvey = SurveyActionServiceProvider.class.isAssignableFrom(Class.forName(definition.getConnectorProviderClassName()));

            if (isSurvey)
            {
                surveyCount++;
            }

            if ((isSurvey) || (CONNECTOR_USERS.contains(definition)))
            {
                for (RequestParameter requestParameter : List.of(RequestParameter.CONNECTION_NAME, RequestParameter.STRICT_CONNECTION_NAME))
                {
                    if (! isAdvertised(definition, requestParameter))
                    {
                        missing.add(definition.name() + ":" + requestParameter.getName());
                    }
                }
            }
        }

        assertTrue(surveyCount > 15, "Only found " + surveyCount + " surveys");
        assertEquals(missing, List.of());
    }


    private static boolean isAdvertised(GovernanceServiceDefinition definition,
                                        RequestParameter            expectedRequestParameter)
    {
        List<RequestParameterType> requestParameters = definition.getGovernanceActionDescription().supportedRequestParameters;

        if (requestParameters != null)
        {
            for (RequestParameterType requestParameter : requestParameters)
            {
                if (expectedRequestParameter.getName().equals(requestParameter.getName()))
                {
                    return true;
                }
            }
        }

        return false;
    }
}
