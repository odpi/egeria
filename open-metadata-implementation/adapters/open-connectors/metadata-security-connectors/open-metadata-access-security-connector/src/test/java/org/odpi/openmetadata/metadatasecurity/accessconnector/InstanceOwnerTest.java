/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.metadatasecurity.accessconnector;

import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.testng.annotations.Test;

import java.util.Collections;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;

/**
 * The instance owner group is built from the element's Ownership classification.  An element without one has no owners.
 */
public class InstanceOwnerTest
{
    private static final String INSTANCE_OWNER = "instanceOwner";


    /**
     * Without an Ownership classification there are no owners, so the zone's owner rule does not permit anyone.
     */
    @Test
    public void testNoOwnership()
    {
        assertEquals(this.isOwner(null, null), false);
        assertEquals(this.isOwner(Collections.emptyList(), null), false);
        assertEquals(this.isOwner(List.of(this.getClassification(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName)), null), false);
    }


    /**
     * An Ownership classification that does not list any userIds makes everyone an owner.
     */
    @Test
    public void testOwnershipWithoutUserIds()
    {
        List<Classification> classifications = List.of(this.getClassification(OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName));

        assertEquals(this.isOwner(classifications, null), true);
        assertEquals(this.isOwner(classifications, Collections.emptyList()), true);
    }


    /**
     * Only the listed users are owners.
     */
    @Test
    public void testOwnershipWithUserIds()
    {
        List<Classification> classifications = List.of(this.getClassification(OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName));

        assertEquals(this.isOwner(classifications, List.of("other", "user")), true);
        assertEquals(this.isOwner(classifications, List.of("other")), false);
    }


    private boolean isOwner(List<Classification> classifications,
                            List<String>         owners)
    {
        OMRSRepositoryHelper repositoryHelper = mock(OMRSRepositoryHelper.class);

        when(repositoryHelper.getStringArrayProperty(any(), eq(OpenMetadataProperty.USER_IDS.name), any(), any())).thenReturn(owners);

        return new OpenMetadataAccessSecurityConnector().getInstanceBasedGroups("user", classifications, null, repositoryHelper).contains(INSTANCE_OWNER);
    }


    private Classification getClassification(String name)
    {
        Classification classification = new Classification();

        classification.setName(name);

        return classification;
    }
}
