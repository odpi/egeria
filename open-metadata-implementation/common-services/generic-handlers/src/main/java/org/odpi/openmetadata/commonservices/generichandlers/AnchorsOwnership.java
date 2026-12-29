/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.commonservices.generichandlers;

import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;

import java.util.Collections;
import java.util.List;

/**
 * The ownership attributes of an element's Anchors classification hold the ownership of its anchor, copied from the
 * anchor's Ownership classification.  The security connector uses the owner of the anchor, not of the element, when an
 * element is judged on its anchor's zones.  Keeping the ownership with the element means that the same decision can be
 * made if the anchor is no longer available.
 * <br><br>
 * As with the zones in the same classification, an element's own ownership is only ever in its own Ownership classification.
 * <br><br>
 * An anchor with an Ownership classification that lists no userIds is owned by everyone, whereas an anchor with no Ownership
 * classification has no owners.  To keep these apart, userIds is always set in the Anchors classification if the
 * anchor has ownership, and is an empty list if there are no userIds.  None of the attributes are set if it has no ownership.
 *
 * @param owner identifier of the owner
 * @param ownerTypeName type of element that describes the owner
 * @param ownerPropertyName name of the property that identifies the owner
 * @param userIds userIds of the owners - empty (never null) means that everyone is an owner
 */
record AnchorsOwnership(String       owner,
                        String       ownerTypeName,
                        String       ownerPropertyName,
                        List<String> userIds)
{
    private static final String methodName = "AnchorsOwnership";


    /**
     * Constructor.
     *
     * @param owner identifier of the owner
     * @param ownerTypeName type of element that describes the owner
     * @param ownerPropertyName name of the property that identifies the owner
     * @param userIds userIds of the owners (null is the same as an empty list)
     */
    AnchorsOwnership
    {
        if (userIds == null)
        {
            userIds = Collections.emptyList();
        }
    }


    /**
     * Return the ownership in an Ownership or Anchors classification.  The presence of an Ownership classification
     * means that there is ownership, even if it has no properties.  An Anchors classification has ownership if any of the ownership
     * attributes are set, including an empty list of userIds.
     *
     * @param classification classification (may be null)
     * @param repositoryHelper helper
     * @param serviceName calling service
     * @return ownership, or null if there is none
     */
    static AnchorsOwnership getOwnership(Classification       classification,
                                         OMRSRepositoryHelper repositoryHelper,
                                         String               serviceName)
    {
        if (classification == null)
        {
            return null;
        }

        boolean            isOwnership = OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName.equals(classification.getName());
        InstanceProperties properties  = classification.getProperties();

        if (properties == null)
        {
            return isOwnership ? new AnchorsOwnership(null, null, null, null) : null;
        }

        String       owner             = repositoryHelper.getStringProperty(serviceName, OpenMetadataProperty.OWNER.name, properties, methodName);
        String       ownerTypeName     = repositoryHelper.getStringProperty(serviceName, OpenMetadataProperty.OWNER_TYPE_NAME.name, properties, methodName);
        String       ownerPropertyName = repositoryHelper.getStringProperty(serviceName, OpenMetadataProperty.OWNER_PROPERTY_NAME.name, properties, methodName);
        List<String> userIds           = repositoryHelper.getStringArrayProperty(serviceName, OpenMetadataProperty.USER_IDS.name, properties, methodName);

        /*
         * The helper returns null for an empty list, so the property itself is checked.
         */
        if ((! isOwnership) && (owner == null) && (ownerTypeName == null) && (ownerPropertyName == null) &&
                (properties.getPropertyValue(OpenMetadataProperty.USER_IDS.name) == null))
        {
            return null;
        }

        return new AnchorsOwnership(owner, ownerTypeName, ownerPropertyName, userIds);
    }


    /**
     * Return a copy of the supplied properties with the ownership attributes set to the supplied ownership.
     *
     * @param properties current properties (may be null)
     * @param ownership new ownership, or null to remove the attributes
     * @param repositoryHelper helper
     * @param serviceName calling service
     * @return new properties
     */
    static InstanceProperties setOwnership(InstanceProperties   properties,
                                           AnchorsOwnership     ownership,
                                           OMRSRepositoryHelper repositoryHelper,
                                           String               serviceName)
    {
        InstanceProperties newProperties = (properties == null) ? new InstanceProperties() : new InstanceProperties(properties);

        newProperties.setProperty(OpenMetadataProperty.OWNER.name, null);
        newProperties.setProperty(OpenMetadataProperty.OWNER_TYPE_NAME.name, null);
        newProperties.setProperty(OpenMetadataProperty.OWNER_PROPERTY_NAME.name, null);
        newProperties.setProperty(OpenMetadataProperty.USER_IDS.name, null);

        if (ownership != null)
        {
            newProperties = repositoryHelper.addStringPropertyToInstance(serviceName, newProperties, OpenMetadataProperty.OWNER.name, ownership.owner(), methodName);
            newProperties = repositoryHelper.addStringPropertyToInstance(serviceName, newProperties, OpenMetadataProperty.OWNER_TYPE_NAME.name, ownership.ownerTypeName(), methodName);
            newProperties = repositoryHelper.addStringPropertyToInstance(serviceName, newProperties, OpenMetadataProperty.OWNER_PROPERTY_NAME.name, ownership.ownerPropertyName(), methodName);
            newProperties = repositoryHelper.addStringArrayPropertyToInstance(serviceName, newProperties, OpenMetadataProperty.USER_IDS.name, ownership.userIds(), methodName);
        }

        return newProperties;
    }
}
