/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.opengovernance;

import org.odpi.openmetadata.frameworks.connectors.Connector;
import org.odpi.openmetadata.frameworks.connectors.client.ConnectedAssetClient;
import org.odpi.openmetadata.frameworks.opengovernance.controls.RequestParameter;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertSame;

/**
 * A governance action service that opens the connector to an asset asks for the connection named in the
 * connectionName request parameter or, if that is not set, the one named on the asset's action target.
 */
public class GovernanceActionConnectionNameTest
{
    private static final String SOURCE      = "source-guid";
    private static final String DESTINATION = "destination-guid";


    /**
     * With no request parameter, each asset uses the name from its own action target.
     *
     * @throws Exception unexpected
     */
    @Test public void testActionTargetSuppliesDefault() throws Exception
    {
        List<ActionTargetElement> actionTargets = List.of(actionTarget(SOURCE, "reader"), actionTarget(DESTINATION, "writer"));

        for (Map<String, String> requestParameters : List.of(Map.<String, String>of(), Map.of(RequestParameter.CONNECTION_NAME.getName(), " ")))
        {
            assertEquals(getRequestedName(SOURCE, requestParameters, actionTargets), "reader");
            assertEquals(getRequestedName(DESTINATION, requestParameters, actionTargets), "writer");
        }

        assertEquals(getRequestedName(SOURCE, null, actionTargets), "reader");
    }


    /**
     * The request parameter overrides the action target.
     *
     * @throws Exception unexpected
     */
    @Test public void testRequestParameterOverridesActionTarget() throws Exception
    {
        assertEquals(getRequestedName(SOURCE,
                                      Map.of(RequestParameter.CONNECTION_NAME.getName(), "admin"),
                                      List.of(actionTarget(SOURCE, "reader"))),
                     "admin");
    }


    /**
     * No name is requested if there is none for the asset.
     *
     * @throws Exception unexpected
     */
    @Test public void testNoName() throws Exception
    {
        assertNull(getRequestedName(SOURCE, null, null));
        assertNull(getRequestedName(SOURCE, null, List.of(actionTarget(SOURCE, null), actionTarget(DESTINATION, "writer"))));
    }


    /**
     * An asset that is passed twice uses the name from whichever of its action targets has one.
     *
     * @throws Exception unexpected
     */
    @Test public void testRepeatedActionTarget() throws Exception
    {
        assertEquals(getRequestedName(SOURCE, null, List.of(actionTarget(SOURCE, null), actionTarget(SOURCE, "reader"))), "reader");
    }


    /**
     * The strictConnectionName request parameter is off unless it is true, and applies to a name from either source.
     *
     * @throws Exception unexpected
     */
    @Test public void testStrictConnectionName() throws Exception
    {
        List<ActionTargetElement> actionTargets = List.of(actionTarget(SOURCE, "reader"));
        String                    strict        = RequestParameter.STRICT_CONNECTION_NAME.getName();

        for (String value : List.of("true", "TRUE", " true "))
        {
            assertEquals(getRequest(SOURCE, Map.of(strict, value), actionTargets), List.of("reader", true));
            assertEquals(getRequest(SOURCE, Map.of(strict, value, RequestParameter.CONNECTION_NAME.getName(), "admin"), actionTargets), List.of("admin", true));
        }

        for (String value : List.of("false", "", "yes"))
        {
            assertEquals(getRequest(SOURCE, Map.of(strict, value), actionTargets), List.of("reader", false));
        }

        assertEquals(getRequest(SOURCE, null, actionTargets), List.of("reader", false));
    }


    /**
     * The connection name is part of the action target's identity and survives being copied.
     */
    @Test public void testActionTargetBean()
    {
        ActionTargetElement actionTarget = actionTarget(SOURCE, "reader");
        ActionTargetElement copy         = new ActionTargetElement(actionTarget);

        assertEquals(copy.getConnectionName(), "reader");
        assertEquals(copy, actionTarget);
        assertEquals(copy.hashCode(), actionTarget.hashCode());
        assertNotEquals(actionTarget(SOURCE, "writer"), actionTarget);
    }


    private static ActionTargetElement actionTarget(String assetGUID,
                                                    String connectionName)
    {
        ActionTargetElement actionTarget = new ActionTargetElement();

        actionTarget.setActionTargetGUID(assetGUID);
        actionTarget.setConnectionName(connectionName);

        return actionTarget;
    }


    /**
     * Open the connector to an asset through the governance context.
     *
     * @param assetGUID asset to open
     * @param requestParameters request parameters for the governance action service
     * @param actionTargets action targets for the governance action service
     * @return the connection name that the governance context asked for
     * @throws Exception unexpected
     */
    private static String getRequestedName(String                    assetGUID,
                                           Map<String, String>       requestParameters,
                                           List<ActionTargetElement> actionTargets) throws Exception
    {
        return (String) getRequest(assetGUID, requestParameters, actionTargets).get(0);
    }


    /**
     * Open the connector to an asset through the governance context.
     *
     * @param assetGUID asset to open
     * @param requestParameters request parameters for the governance action service
     * @param actionTargets action targets for the governance action service
     * @return the connection name that the governance context asked for, and whether it was strict
     * @throws Exception unexpected
     */
    private static List<Object> getRequest(String                    assetGUID,
                                           Map<String, String>       requestParameters,
                                           List<ActionTargetElement> actionTargets) throws Exception
    {
        ConnectedAssetClient connectedAssetClient = mock(ConnectedAssetClient.class);
        Connector            connector            = mock(Connector.class);
        List<Object>         request              = new ArrayList<>();

        when(connectedAssetClient.getConnectorForAsset(anyString(), eq(assetGUID), any(), anyBoolean(), any())).thenAnswer(invocation ->
        {
            request.add(invocation.getArgument(2));
            request.add(invocation.getArgument(3));
            return connector;
        });

        GovernanceActionContext context = new GovernanceActionContext("server",
                                                                      "service",
                                                                      null,
                                                                      null,
                                                                      "connectorId",
                                                                      "connectorName",
                                                                      "userId",
                                                                      "connectorGUID",
                                                                      false,
                                                                      null,
                                                                      null,
                                                                      100,
                                                                      null,
                                                                      "engineActionGUID",
                                                                      "requestType",
                                                                      requestParameters,
                                                                      "requesterUserId",
                                                                      null,
                                                                      actionTargets,
                                                                      null,
                                                                      null,
                                                                      null,
                                                                      connectedAssetClient,
                                                                      null,
                                                                      null,
                                                                      null);

        assertSame(context.getConnectorForAsset(assetGUID), connector);

        return request;
    }
}
