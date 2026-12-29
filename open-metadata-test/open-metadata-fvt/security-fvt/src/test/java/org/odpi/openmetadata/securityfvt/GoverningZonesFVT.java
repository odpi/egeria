/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.securityfvt;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.search.MakeAnchorOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.MetadataSourceOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworkservices.omf.client.EgeriaOpenMetadataStoreClient;
import org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.CreatedElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.EMPLOYEES_ZONE;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.EMPLOYEE_USER_ID;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.OPEN_ZONE;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.OWNED_ZONE;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.RESTRICTED_ZONE;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.STEWARD_USER_ID;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.createAnchoredCollection;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.createCollection;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.deleteElement;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.getElement;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.memberGUIDsOf;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.ownershipProperties;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.updateDescription;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.zoneProperties;

/**
 * Every security check on an anchored element uses the element's own zones and ownership if it has them, and otherwise those
 * that it inherits, through as many levels of anchor as it takes.  The employee is used for the checks:
 * they can do anything in the employees zone, only read in the open zone, and nothing in the restricted zone.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class GoverningZonesFVT
{
    private static final String ZONE_MEMBERSHIP = OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName;

    private static final List<String> createdGUIDs = new ArrayList<>();

    private static EgeriaOpenMetadataStoreClient stewardClient;
    private static EgeriaOpenMetadataStoreClient employeeClient;


    @BeforeAll
    static void createClients() throws Exception
    {
        stewardClient  = SecurityFvtTestSupport.storeClientAs(STEWARD_USER_ID);
        employeeClient = SecurityFvtTestSupport.storeClientAs(EMPLOYEE_USER_ID);
    }


    @AfterAll
    static void deleteCreatedElements()
    {
        for (String guid : createdGUIDs)
        {
            try
            {
                deleteElement(stewardClient, STEWARD_USER_ID, guid);
            }
            catch (Exception error)
            {
                System.out.println("security-fvt: could not delete " + guid + " (" + error.getClass().getSimpleName() + ": " + error.getMessage() + ")");
            }
        }
    }


    /**
     * A member's own zones permit changes that its anchor's zones do not.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void aMembersOwnZonesPermitItsUpdate() throws Exception
    {
        CreatedElement anchor = this.anchor("open-anchor", OPEN_ZONE, null);
        CreatedElement member = this.member("employees-member", anchor, EMPLOYEES_ZONE);

        updateDescription(employeeClient, EMPLOYEE_USER_ID, member.guid(), "changed by the employee");
        employeeClient.classifyMetadataElementInStore(EMPLOYEE_USER_ID, member.guid(), OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName, new MetadataSourceOptions(), ownershipProperties(List.of(EMPLOYEE_USER_ID)));

        /*
         * What is anchored to the member inherits its zones.
         */
        CreatedElement nested = createAnchoredCollection(employeeClient, EMPLOYEE_USER_ID, "employees-nested", member.guid());

        updateDescription(employeeClient, EMPLOYEE_USER_ID, nested.guid(), "changed by the employee");
        deleteElement(employeeClient, EMPLOYEE_USER_ID, nested.guid());
        deleteElement(employeeClient, EMPLOYEE_USER_ID, member.guid());

        this.assertRefused(() -> updateDescription(employeeClient, EMPLOYEE_USER_ID, anchor.guid(), "refused"), "The anchor is still read-only");
    }


    /**
     * A member's own zones refuse changes that its anchor's zones permit.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void aMembersOwnZonesRefuseItsUpdate() throws Exception
    {
        CreatedElement anchor = this.anchor("employees-anchor", EMPLOYEES_ZONE, null);
        CreatedElement member = this.member("open-member", anchor, OPEN_ZONE);

        this.assertReadOnly(member);
        assertDoesNotThrow(() -> updateDescription(employeeClient, EMPLOYEE_USER_ID, anchor.guid(), "permitted"));
    }


    /**
     * Zones inherited through more than one level of anchor protect an element from changes.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void inheritedZonesRefuseUpdates() throws Exception
    {
        CreatedElement anchor = this.anchor("read-only-anchor", OPEN_ZONE, null);
        CreatedElement member = this.member("read-only-member", anchor, null);
        CreatedElement nested = this.member("read-only-nested", member, null);

        this.assertReadOnly(member);
        this.assertReadOnly(nested);
    }


    /**
     * The checks on each member of the same anchor are independent.  Neither member can be seen by the employee through a list
     * that they can read, and neither can one with zones of its own that shares an anchor with one that can be seen.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void everyListedMemberIsChecked() throws Exception
    {
        CreatedElement list             = this.anchor("list", OPEN_ZONE, null);
        CreatedElement restrictedAnchor = this.anchor("restricted-anchor", RESTRICTED_ZONE, null);
        CreatedElement openAnchor       = this.anchor("open-anchor", OPEN_ZONE, null);
        CreatedElement visibleOne       = this.member("visible-1", openAnchor, null);
        CreatedElement hiddenMember     = this.member("hidden", openAnchor, RESTRICTED_ZONE);
        CreatedElement visibleTwo       = this.member("visible-2", openAnchor, null);

        for (CreatedElement element : List.of(this.member("restricted-1", restrictedAnchor, null),
                                              this.member("restricted-2", restrictedAnchor, null),
                                              this.member("restricted-3", restrictedAnchor, null),
                                              visibleOne,
                                              hiddenMember,
                                              visibleTwo))
        {
            stewardClient.createRelatedElementsInStore(STEWARD_USER_ID,
                                                       OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName,
                                                       list.guid(),
                                                       element.guid(),
                                                       new MakeAnchorOptions(),
                                                       null);
        }

        assertEquals(6, memberGUIDsOf(stewardClient, STEWARD_USER_ID, list.guid()).size());

        List<String> visibleGUIDs = new ArrayList<>(memberGUIDsOf(employeeClient, EMPLOYEE_USER_ID, list.guid()));

        visibleGUIDs.sort(null);

        List<String> expectedGUIDs = new ArrayList<>(List.of(visibleOne.guid(), visibleTwo.guid()));

        expectedGUIDs.sort(null);

        assertEquals(expectedGUIDs, visibleGUIDs, "The employee should only see the members governed by the open zone");
    }


    /**
     * Zones and ownership are inherited separately.  The owner of the anchor owns a member that has zones of its own, but
     * no ownership.  Ownership of the member overrides it.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void ownershipIsInheritedByAMemberWithItsOwnZones() throws Exception
    {
        CreatedElement anchor = this.anchor("owned-anchor", RESTRICTED_ZONE, EMPLOYEE_USER_ID);
        CreatedElement member = this.member("owned-member", anchor, OWNED_ZONE);
        CreatedElement nested = this.member("owned-nested", member, null);

        for (CreatedElement element : List.of(member, nested))
        {
            assertDoesNotThrow(() -> getElement(employeeClient, EMPLOYEE_USER_ID, element.guid()), "The owner can read " + element.qualifiedName());
            assertDoesNotThrow(() -> updateDescription(employeeClient, EMPLOYEE_USER_ID, element.guid(), "changed by the owner"));
        }

        this.assertRefused(() -> getElement(employeeClient, EMPLOYEE_USER_ID, anchor.guid()), "The anchor's zone does not admit owners");

        stewardClient.classifyMetadataElementInStore(STEWARD_USER_ID, member.guid(), OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName, new MetadataSourceOptions(), ownershipProperties(List.of(STEWARD_USER_ID)));

        for (CreatedElement element : List.of(member, nested))
        {
            this.assertRefused(() -> getElement(employeeClient, EMPLOYEE_USER_ID, element.guid()), "The employee no longer owns " + element.qualifiedName());
        }
    }


    /**
     * The employee can read the element, but is refused every kind of change.
     */
    private void assertReadOnly(CreatedElement element) throws Exception
    {
        final String name = element.qualifiedName();

        assertDoesNotThrow(() -> getElement(employeeClient, EMPLOYEE_USER_ID, element.guid()), "Read " + name);

        this.assertRefused(() -> updateDescription(employeeClient, EMPLOYEE_USER_ID, element.guid(), "refused"), "Update " + name);
        this.assertRefused(() -> employeeClient.classifyMetadataElementInStore(EMPLOYEE_USER_ID, element.guid(), ZONE_MEMBERSHIP, new MetadataSourceOptions(), zoneProperties(List.of(EMPLOYEES_ZONE))), "Change the zones of " + name);
        this.assertRefused(() -> createAnchoredCollection(employeeClient, EMPLOYEE_USER_ID, "refused", element.guid()), "Create a member of " + name);
        this.assertRefused(() -> employeeClient.reIdentifyMetadataElementInStore(EMPLOYEE_USER_ID, element.guid(), new MetadataSourceOptions(), UUID.randomUUID().toString()), "Re-identify " + name);
        this.assertRefused(() -> deleteElement(employeeClient, EMPLOYEE_USER_ID, element.guid()), "Delete " + name);

        CreatedElement deleted = this.member("deleted", element, null);

        deleteElement(stewardClient, STEWARD_USER_ID, deleted.guid());

        this.assertRefused(() -> employeeClient.restoreMetadataElementInStore(EMPLOYEE_USER_ID, deleted.guid(), new MetadataSourceOptions()), "Restore a member of " + name);
        assertDoesNotThrow(() -> stewardClient.restoreMetadataElementInStore(STEWARD_USER_ID, deleted.guid(), new MetadataSourceOptions()), "Restore a member of " + name + " as the steward");
    }


    private void assertRefused(Executable request,
                               String     description)
    {
        assertThrows(UserNotAuthorizedException.class, request, description);
    }


    private CreatedElement anchor(String tag,
                                  String zone,
                                  String owner) throws Exception
    {
        Map<String, NewElementProperties> ownership = (owner == null) ? null : Map.of(OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName, ownershipProperties(List.of(owner)));
        CreatedElement                    element   = createCollection(stewardClient, STEWARD_USER_ID, tag, List.of(zone), ownership);

        createdGUIDs.add(element.guid());

        return element;
    }


    private CreatedElement member(String         tag,
                                  CreatedElement anchor,
                                  String         zone) throws Exception
    {
        CreatedElement element = createAnchoredCollection(stewardClient, STEWARD_USER_ID, tag, anchor.guid());

        if (zone != null)
        {
            stewardClient.classifyMetadataElementInStore(STEWARD_USER_ID, element.guid(), ZONE_MEMBERSHIP, new MetadataSourceOptions(), zoneProperties(List.of(zone)));
        }

        return element;
    }
}
