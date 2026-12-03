/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.commonservices.generichandlers;

import org.odpi.openmetadata.commonservices.ffdc.InvalidParameterHandler;
import org.odpi.openmetadata.commonservices.repositoryhandler.RepositoryHandler;
import org.odpi.openmetadata.frameworks.openmetadata.properties.NewActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Relationship;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.testng.annotations.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;

/**
 * The action target map of a governance action executor renames the action targets that it names, and leaves
 * the others alone.  It used to give every action target the new name from each entry in the map, so a map
 * with one entry renamed all the action targets.
 */
public class EngineActionTargetMapTest
{
    /**
     * Run the action targets through the map.
     *
     * @param actionTargetMap map from the governance action executor relationship
     * @param actionTargetNames names of the supplied action targets
     * @return names of the resulting action targets
     * @throws Exception unexpected
     */
    @SuppressWarnings("unchecked")
    private List<String> mapActionTargets(Map<String, String> actionTargetMap,
                                          List<String>        actionTargetNames) throws Exception
    {
        OMRSRepositoryHelper repositoryHelper = mock(OMRSRepositoryHelper.class);

        when(repositoryHelper.getStringMapFromProperty(anyString(), eq(OpenMetadataProperty.ACTION_TARGET_MAP.name), any(), anyString())).thenReturn(actionTargetMap);

        EngineActionHandler<String> handler = new EngineActionHandler<>(null,
                                                                        String.class,
                                                                        "testService",
                                                                        "testServer",
                                                                        mock(InvalidParameterHandler.class),
                                                                        mock(RepositoryHandler.class),
                                                                        repositoryHelper,
                                                                        "testServerUser",
                                                                        null,
                                                                        null);

        List<NewActionTarget> actionTargets = new ArrayList<>();

        for (String actionTargetName : actionTargetNames)
        {
            NewActionTarget actionTarget = new NewActionTarget();

            actionTarget.setActionTargetName(actionTargetName);
            actionTarget.setActionTargetGUID("guid-of-" + actionTargetName);

            actionTargets.add(actionTarget);
        }

        Method method = EngineActionHandler.class.getDeclaredMethod("getExecutorTargetsForAction", Relationship.class, List.class);

        method.setAccessible(true);

        List<NewActionTarget> results = (List<NewActionTarget>) method.invoke(handler, new Relationship(), actionTargets);

        List<String> resultNames = new ArrayList<>();

        if (results != null)
        {
            for (NewActionTarget result : results)
            {
                resultNames.add(result.getActionTargetName() + "=" + result.getActionTargetGUID());
            }
        }

        return resultNames;
    }


    /**
     * Only the action target named in the map is renamed.
     *
     * @throws Exception unexpected
     */
    @Test
    public void testOnlyNamedTargetIsRenamed() throws Exception
    {
        assertEquals(this.mapActionTargets(Map.of("newAsset", "quarantinedAsset"), List.of("newAsset", "steward", "contract")),
                     List.of("quarantinedAsset=guid-of-newAsset", "steward=guid-of-steward", "contract=guid-of-contract"));
    }


    /**
     * A map with several entries renames each action target once - including when one new name is another's
     * old name.
     *
     * @throws Exception unexpected
     */
    @Test
    public void testSeveralEntries() throws Exception
    {
        assertEquals(this.mapActionTargets(Map.of("source", "destination", "destination", "archive"), List.of("source", "destination", "other")),
                     List.of("destination=guid-of-source", "archive=guid-of-destination", "other=guid-of-other"));
    }


    /**
     * Without a map, the action targets are passed on as they are.
     *
     * @throws Exception unexpected
     */
    @Test
    public void testNoMap() throws Exception
    {
        assertEquals(this.mapActionTargets(null, List.of("newAsset", "steward")),
                     List.of("newAsset=guid-of-newAsset", "steward=guid-of-steward"));
    }
}
