/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.commonservices.generichandlers;

import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;

import java.util.List;

/**
 * The ownership attributes of an element's Anchors classification hold the ownership of its anchor, copied from the
 * anchor's Ownership classification.  The security connector uses the owner of the anchor, not of the element, when an
 * element is judged on its anchor's zones.  Keeping the ownership with the element means that the same decision can be
 * made if the anchor is no longer available.
 * <br><br>
 * This is different from zoneMembership in the same classification, which holds the element's own zones if it has any.
 * An element's own ownership is only ever in its own Ownership classification.
 *
 * @param owner identifier of the owner
 * @param ownerTypeName type of element that describes the owner
 * @param ownerPropertyName name of the property that identifies the owner
 * @param userIds userIds of the owners
 */
record AnchorsOwnership(String       owner,
                        String       ownerTypeName,
                        String       ownerPropertyName,
                        List<String> userIds)
{
    private static final String methodName = "AnchorsOwnership";


    /**
     * Return the ownership in an Ownership or Anchors classification.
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
        if ((classification == null) || (classification.getProperties() == null))
        {
            return null;
        }

        InstanceProperties properties = classification.getProperties();

        String       owner             = repositoryHelper.getStringProperty(serviceName, OpenMetadataProperty.OWNER.name, properties, methodName);
        String       ownerTypeName     = repositoryHelper.getStringProperty(serviceName, OpenMetadataProperty.OWNER_TYPE_NAME.name, properties, methodName);
        String       ownerPropertyName = repositoryHelper.getStringProperty(serviceName, OpenMetadataProperty.OWNER_PROPERTY_NAME.name, properties, methodName);
        List<String> userIds           = repositoryHelper.getStringArrayProperty(serviceName, OpenMetadataProperty.USER_IDS.name, properties, methodName);

        if ((owner == null) && (ownerTypeName == null) && (ownerPropertyName == null) && (userIds == null))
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
