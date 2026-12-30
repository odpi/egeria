/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.metadatasecurity;

import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Relationship;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * ResourceConnectionSelector provides the default choice between the connections of an asset.  It is used by the
 * server when it has no security connector, and is available to security connectors that have reduced the list
 * to the connections that the user is permitted to use.
 */
public class ResourceConnectionSelector
{
    private static final Random random = new Random();


    /**
     * This class only has static methods.
     */
    private ResourceConnectionSelector()
    {
    }


    /**
     * Choose one of the supplied connections.  If a connection name is supplied, the choice is limited to the
     * connections that are linked to the asset with that name in the connectionName property of the
     * ResourceConnection relationship.  If no name is supplied, or no connection has the name, the choice is from all
     * the supplied connections.  The choice is random if there is still more than one candidate.
     *
     * @param connectionName optional name of the requested connection
     * @param connectionEntities connections that the user is permitted to use
     * @param connectionRelationships ResourceConnection relationships between the asset and its connections - may be null
     * @param repositoryHelper for working with OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @return single connection entity, or null if there are no connections to choose from
     */
    public static EntityDetail selectConnection(String               connectionName,
                                                List<EntityDetail>   connectionEntities,
                                                List<Relationship>   connectionRelationships,
                                                OMRSRepositoryHelper repositoryHelper,
                                                String               serviceName,
                                                String               methodName)
    {
        if ((connectionEntities == null) || (connectionEntities.isEmpty()))
        {
            return null;
        }

        if (connectionEntities.size() == 1)
        {
            return connectionEntities.getFirst();
        }

        List<EntityDetail> candidates = new ArrayList<>();

        Set<String> matchingGUIDs = getNamedConnectionGUIDs(connectionName, connectionRelationships, repositoryHelper, serviceName, methodName);

        for (EntityDetail connectionEntity : connectionEntities)
        {
            if ((connectionEntity != null) && (matchingGUIDs.contains(connectionEntity.getGUID())))
            {
                candidates.add(connectionEntity);
            }
        }

        if (candidates.isEmpty())
        {
            candidates = connectionEntities;
        }

        return candidates.get(random.nextInt(candidates.size()));
    }


    /**
     * Return the unique identifiers of the connections that are linked to the asset with the requested name in the
     * connectionName property of the ResourceConnection relationship.
     *
     * @param connectionName optional name of the requested connection
     * @param connectionRelationships ResourceConnection relationships that link the asset to its connections (may be null)
     * @param repositoryHelper for working with OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @return set of unique identifiers, which is empty if no name is supplied or no connection has the name
     */
    public static Set<String> getNamedConnectionGUIDs(String               connectionName,
                                                      List<Relationship>   connectionRelationships,
                                                      OMRSRepositoryHelper repositoryHelper,
                                                      String               serviceName,
                                                      String               methodName)
    {
        Set<String> matchingGUIDs = new HashSet<>();

        if ((connectionName != null) && (! connectionName.isBlank()) && (connectionRelationships != null))
        {
            for (Relationship relationship : connectionRelationships)
            {
                if ((relationship != null) &&
                        (relationship.getEntityTwoProxy() != null) &&
                        (connectionName.equals(repositoryHelper.getStringProperty(serviceName,
                                                                                  OpenMetadataProperty.CONNECTION_NAME.name,
                                                                                  relationship.getProperties(),
                                                                                  methodName))))
                {
                    matchingGUIDs.add(relationship.getEntityTwoProxy().getGUID());
                }
            }
        }

        return matchingGUIDs;
    }
}
