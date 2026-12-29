/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.securityfvt;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.search.MetadataSourceOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworkservices.omf.client.EgeriaOpenMetadataStoreClient;
import org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.CreatedElement;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.EMPLOYEE_USER_ID;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.OPEN_ZONE;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.RESTRICTED_ZONE;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.STEWARD_USER_ID;

/**
 * The zones in the Anchors classification are always those of the element's anchor.  An element's own zones are in its
 * ZoneMembership classification.  They override its anchor's zones when it is read and when it is searched for.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class AnchorsZonesFVT
{
    private static final String ZONE_MEMBERSHIP = OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName;

    private static EgeriaOpenMetadataStoreClient stewardClient;
    private static EgeriaOpenMetadataStoreClient employeeClient;


    @BeforeAll
    static void setUp() throws Exception
    {
        stewardClient  = SecurityFvtTestSupport.storeClientAs(STEWARD_USER_ID);
        employeeClient = SecurityFvtTestSupport.storeClientAs(EMPLOYEE_USER_ID);
    }


    /**
     * A member can be more visible than its anchor.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void openMemberOfARestrictedAnchor() throws Exception
    {
        this.checkOverride(RESTRICTED_ZONE, OPEN_ZONE);
    }


    /**
     * A member can be less visible than its anchor.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void restrictedMemberOfAnOpenAnchor() throws Exception
    {
        this.checkOverride(OPEN_ZONE, RESTRICTED_ZONE);
    }


    /**
     * Give a member zones of its own, change its anchor's zones, and take its own zones away again.
     */
    private void checkOverride(String anchorZone,
                               String memberZone) throws Exception
    {
        CreatedElement anchor = SecurityFvtTestSupport.createCollection(stewardClient, STEWARD_USER_ID, "zoned-anchor", List.of(anchorZone), null);

        try
        {
            CreatedElement member = SecurityFvtTestSupport.createAnchoredCollection(stewardClient, STEWARD_USER_ID, "zoned-member", anchor.guid());
            CreatedElement nested = SecurityFvtTestSupport.createAnchoredCollection(stewardClient, STEWARD_USER_ID, "zoned-nested", member.guid());

            this.check("on create", member, anchorZone, anchorZone);
            this.check("on create", nested, anchorZone, anchorZone);

            stewardClient.classifyMetadataElementInStore(STEWARD_USER_ID, member.guid(), ZONE_MEMBERSHIP, new MetadataSourceOptions(), SecurityFvtTestSupport.zoneProperties(List.of(memberZone)));

            this.check("after it is given zones", member, anchorZone, memberZone);
            this.check("after its anchor is given zones", nested, memberZone, memberZone);

            /*
             * An element created now takes the zones of the element it is anchored to.
             */
            CreatedElement newNested = SecurityFvtTestSupport.createAnchoredCollection(stewardClient, STEWARD_USER_ID, "zoned-new-nested", member.guid());

            this.check("on create under a member with zones", newNested, memberZone, memberZone);

            assertEquals(0L,
                         stewardClient.resynchronizeAnchorsZoneMembership(STEWARD_USER_ID, anchor.guid(), new MetadataSourceOptions()),
                         "The Anchors classifications should already be correct");

            stewardClient.declassifyMetadataElementInStore(STEWARD_USER_ID, member.guid(), ZONE_MEMBERSHIP, new MetadataSourceOptions());

            this.check("after it loses its zones", member, anchorZone, anchorZone);
            this.check("after its anchor loses its zones", nested, anchorZone, anchorZone);
        }
        finally
        {
            SecurityFvtTestSupport.deleteElement(stewardClient, STEWARD_USER_ID, anchor.guid());
        }
    }


    /**
     * Check the zones recorded for the anchor, and that the employee can only read and find the element if it is governed by the open zone.
     */
    private void check(String         when,
                       CreatedElement element,
                       String         expectedAnchorZone,
                       String         governingZone) throws Exception
    {
        final String description = element.qualifiedName() + " " + when;

        assertEquals(List.of(expectedAnchorZone),
                     SecurityFvtTestSupport.anchorsZonesOf(SecurityFvtTestSupport.getElement(stewardClient, STEWARD_USER_ID, element.guid())),
                     description);

        boolean visible = OPEN_ZONE.equals(governingZone);

        assertEquals(visible, SecurityFvtTestSupport.searchFinds(employeeClient, EMPLOYEE_USER_ID, element), "Search for " + description);

        if (visible)
        {
            assertDoesNotThrow(() -> SecurityFvtTestSupport.getElement(employeeClient, EMPLOYEE_USER_ID, element.guid()), description);
        }
        else
        {
            assertThrows(UserNotAuthorizedException.class,
                         () -> SecurityFvtTestSupport.getElement(employeeClient, EMPLOYEE_USER_ID, element.guid()),
                         description);
        }
    }
}
