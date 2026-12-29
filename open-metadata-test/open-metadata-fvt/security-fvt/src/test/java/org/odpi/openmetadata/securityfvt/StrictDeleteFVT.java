/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.securityfvt;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.search.DeleteOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.MakeAnchorOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.MetadataSourceOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworkservices.omf.client.EgeriaOpenMetadataStoreClient;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.EMPLOYEE_USER_ID;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.SINGLE_OPERATION_ZONE_PREFIX;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.STEWARD_USER_ID;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.createAnchoredCollection;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.createCollection;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.deleteElement;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.ownershipProperties;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.updateDescription;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.zoneProperties;

/**
 * A soft delete, an archive and a purge follow the same rules when they reach an element that the user is not permitted to delete.  The
 * element may be anchored to the requested element, or nested in it.  If strictDelete is set, the request fails and nothing changes.
 * Otherwise, the element is left in place, and the rest are processed.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class StrictDeleteFVT
{
    private static final String PERMITTED_ZONE = SINGLE_OPERATION_ZONE_PREFIX + "DELETE";
    private static final String REFUSED_ZONE   = SINGLE_OPERATION_ZONE_PREFIX + "CREATE";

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
                // Most of the elements have been deleted by the tests.
            }
        }
    }


    /**
     * An anchored member with zones of its own that do not permit the user to delete it.
     *
     * @param deleteMethod type of delete
     * @throws Exception unexpected failure in the test
     */
    @ParameterizedTest
    @EnumSource(value = DeleteMethod.class, names = {"SOFT_DELETE", "ARCHIVE", "PURGE"})
    void aProtectedMember(DeleteMethod deleteMethod) throws Exception
    {
        String anchor          = this.element(PERMITTED_ZONE);
        String member          = this.member(anchor);
        String protectedMember = this.member(anchor);
        String nestedMember    = this.member(protectedMember);

        this.setZones(protectedMember, REFUSED_ZONE);

        assertThrows(UserNotAuthorizedException.class, () -> this.delete(employeeClient, EMPLOYEE_USER_ID, anchor, deleteMethod, true, true));
        this.assertPresent(true, anchor, member, protectedMember, nestedMember);

        this.delete(employeeClient, EMPLOYEE_USER_ID, anchor, deleteMethod, true, false);
        this.assertPresent(false, anchor, member);
        this.assertPresent(true, protectedMember, nestedMember);

        /*
         * The remaining elements are still protected by their zones.
         */
        assertDoesNotThrow(() -> SecurityFvtTestSupport.getElement(employeeClient, EMPLOYEE_USER_ID, protectedMember));
        assertDoesNotThrow(() -> SecurityFvtTestSupport.getElement(employeeClient, EMPLOYEE_USER_ID, nestedMember));
        assertThrows(UserNotAuthorizedException.class, () -> updateDescription(employeeClient, EMPLOYEE_USER_ID, protectedMember, "refused"));
        assertThrows(UserNotAuthorizedException.class, () -> updateDescription(employeeClient, EMPLOYEE_USER_ID, nestedMember, "refused"));
        assertThrows(UserNotAuthorizedException.class, () -> this.delete(employeeClient, EMPLOYEE_USER_ID, protectedMember, deleteMethod, true, false));
        updateDescription(stewardClient, STEWARD_USER_ID, protectedMember, "still here");
        updateDescription(stewardClient, STEWARD_USER_ID, nestedMember, "still here");

        this.delete(stewardClient, STEWARD_USER_ID, protectedMember, deleteMethod, true, true);
        this.assertPresent(false, protectedMember, nestedMember);
    }


    /**
     * The zones and ownership of the anchor are still recorded in a member that is left behind.
     *
     * @param deleteMethod type of delete
     * @throws Exception unexpected failure in the test
     */
    @ParameterizedTest
    @EnumSource(value = DeleteMethod.class, names = {"SOFT_DELETE", "ARCHIVE", "PURGE"})
    void aProtectedMemberRecordsItsAnchor(DeleteMethod deleteMethod) throws Exception
    {
        String anchor          = this.element(PERMITTED_ZONE);
        String protectedMember = this.member(anchor);

        this.setZones(protectedMember, REFUSED_ZONE);
        stewardClient.classifyMetadataElementInStore(STEWARD_USER_ID, anchor, OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName, new MetadataSourceOptions(), ownershipProperties(List.of(STEWARD_USER_ID)));

        this.delete(employeeClient, EMPLOYEE_USER_ID, anchor, deleteMethod, true, false);

        assertEquals(List.of(PERMITTED_ZONE), SecurityFvtTestSupport.anchorsZonesOf(SecurityFvtTestSupport.getElement(stewardClient, STEWARD_USER_ID, protectedMember)));
        assertEquals(List.of(STEWARD_USER_ID), SecurityFvtTestSupport.anchorsUserIdsOf(SecurityFvtTestSupport.getElement(stewardClient, STEWARD_USER_ID, protectedMember)));

        /*
         * Without zones of its own, the member is governed by the zones of the anchor that has gone.
         */
        stewardClient.declassifyMetadataElementInStore(STEWARD_USER_ID, protectedMember, OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName, new MetadataSourceOptions());

        assertDoesNotThrow(() -> SecurityFvtTestSupport.getElement(employeeClient, EMPLOYEE_USER_ID, protectedMember));
        assertThrows(UserNotAuthorizedException.class, () -> updateDescription(employeeClient, EMPLOYEE_USER_ID, protectedMember, "refused"));
        assertDoesNotThrow(() -> updateDescription(stewardClient, STEWARD_USER_ID, protectedMember, "changed"));
    }


    /**
     * The elements nested in a collection are its members, which have their own zones.  The elements beneath a member that is left in place
     * are also left, even if the user is permitted to delete them.
     *
     * @param deleteMethod type of delete
     * @throws Exception unexpected failure in the test
     */
    @ParameterizedTest
    @EnumSource(value = DeleteMethod.class, names = {"SOFT_DELETE", "ARCHIVE", "PURGE"})
    void aProtectedNestedElement(DeleteMethod deleteMethod) throws Exception
    {
        String collection = this.element(PERMITTED_ZONE);
        String nested     = this.element(PERMITTED_ZONE);
        String deepNested = this.element(PERMITTED_ZONE);
        String protect    = this.element(REFUSED_ZONE);
        String beneath    = this.element(PERMITTED_ZONE);

        this.nest(collection, nested);
        this.nest(nested, deepNested);
        this.nest(collection, protect);
        this.nest(protect, beneath);

        assertThrows(UserNotAuthorizedException.class, () -> this.delete(employeeClient, EMPLOYEE_USER_ID, collection, deleteMethod, true, true));
        this.assertPresent(true, collection, nested, deepNested, protect, beneath);

        this.delete(employeeClient, EMPLOYEE_USER_ID, collection, deleteMethod, true, false);
        this.assertPresent(false, collection, nested, deepNested);
        this.assertPresent(true, protect, beneath);
        assertEquals(List.of(beneath), SecurityFvtTestSupport.memberGUIDsOf(stewardClient, STEWARD_USER_ID, protect));

        this.delete(stewardClient, STEWARD_USER_ID, protect, deleteMethod, true, true);
        this.assertPresent(false, protect, beneath);
    }


    /**
     * The request always fails if the user is not permitted to delete the element that it is made on.
     *
     * @param deleteMethod type of delete
     * @throws Exception unexpected failure in the test
     */
    @ParameterizedTest
    @EnumSource(value = DeleteMethod.class, names = {"SOFT_DELETE", "ARCHIVE", "PURGE"})
    void theRequestedElementIsAlwaysChecked(DeleteMethod deleteMethod) throws Exception
    {
        String anchor = this.element(REFUSED_ZONE);
        String member = this.member(anchor);

        this.setZones(member, PERMITTED_ZONE);

        for (boolean strictDelete : List.of(true, false))
        {
            assertThrows(UserNotAuthorizedException.class, () -> this.delete(employeeClient, EMPLOYEE_USER_ID, anchor, deleteMethod, true, strictDelete));
        }

        this.assertPresent(true, anchor, member);
    }


    /**
     * Restoring a soft delete leaves out the elements that the user would not have been permitted to delete.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void restoreLeavesOutProtectedElements() throws Exception
    {
        String anchor          = this.element(PERMITTED_ZONE);
        String member          = this.member(anchor);
        String protectedMember = this.member(anchor);

        this.setZones(protectedMember, REFUSED_ZONE);

        this.delete(stewardClient, STEWARD_USER_ID, anchor, DeleteMethod.SOFT_DELETE, true, true);
        this.assertPresent(false, anchor, member, protectedMember);

        employeeClient.restoreMetadataElementInStore(EMPLOYEE_USER_ID, anchor, new MetadataSourceOptions());
        this.assertPresent(true, anchor, member);
        this.assertPresent(false, protectedMember);

        stewardClient.restoreMetadataElementInStore(STEWARD_USER_ID, protectedMember, new MetadataSourceOptions());
        this.assertPresent(true, anchor, member, protectedMember);
    }


    /**
     * A purge of an element that has already been deleted takes the elements that were deleted with it, except for those that the user is not
     * permitted to delete.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void purgeAfterDeleteLeavesOutProtectedElements() throws Exception
    {
        String collection = this.element(PERMITTED_ZONE);
        String nested     = this.element(PERMITTED_ZONE);
        String protect    = this.element(REFUSED_ZONE);

        this.nest(collection, nested);
        this.nest(collection, protect);

        this.delete(stewardClient, STEWARD_USER_ID, collection, DeleteMethod.SOFT_DELETE, true, true);
        this.assertPresent(false, collection, nested, protect);

        assertThrows(UserNotAuthorizedException.class, () -> this.delete(employeeClient, EMPLOYEE_USER_ID, collection, DeleteMethod.PURGE, true, true));
        this.delete(employeeClient, EMPLOYEE_USER_ID, collection, DeleteMethod.PURGE, true, false);

        /*
         * Only the protected element is left to restore.
         */
        assertThrows(Exception.class, () -> stewardClient.restoreMetadataElementInStore(STEWARD_USER_ID, collection, new MetadataSourceOptions()));
        assertThrows(Exception.class, () -> stewardClient.restoreMetadataElementInStore(STEWARD_USER_ID, nested, new MetadataSourceOptions()));
        stewardClient.restoreMetadataElementInStore(STEWARD_USER_ID, protect, new MetadataSourceOptions());
        this.assertPresent(true, protect);
    }


    private void delete(EgeriaOpenMetadataStoreClient client,
                        String                        userId,
                        String                        guid,
                        DeleteMethod                  deleteMethod,
                        boolean                       cascadedDelete,
                        boolean                       strictDelete) throws Exception
    {
        DeleteOptions deleteOptions = new DeleteOptions();

        deleteOptions.setDeleteMethod(deleteMethod);
        deleteOptions.setCascadedDelete(cascadedDelete);
        deleteOptions.setStrictDelete(strictDelete);

        client.deleteMetadataElementInStore(userId, guid, deleteOptions);
    }


    private void assertPresent(boolean   expected,
                               String... guids)
    {
        for (int i = 0; i < guids.length; i++)
        {
            String guid = guids[i];

            if (expected)
            {
                assertDoesNotThrow(() -> SecurityFvtTestSupport.getElement(stewardClient, STEWARD_USER_ID, guid), "Element " + i + " should be present");
            }
            else
            {
                assertThrows(Exception.class, () -> SecurityFvtTestSupport.getElement(stewardClient, STEWARD_USER_ID, guid), "Element " + i + " should have gone");
            }
        }
    }


    private String element(String zone) throws Exception
    {
        String guid = createCollection(stewardClient, STEWARD_USER_ID, "strict-delete", List.of(zone), null).guid();

        createdGUIDs.add(guid);

        return guid;
    }


    private String member(String anchorGUID) throws Exception
    {
        return createAnchoredCollection(stewardClient, STEWARD_USER_ID, "member", anchorGUID).guid();
    }


    private void setZones(String guid,
                          String zone) throws Exception
    {
        stewardClient.classifyMetadataElementInStore(STEWARD_USER_ID, guid, OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName, new MetadataSourceOptions(), zoneProperties(List.of(zone)));
    }


    private void nest(String collectionGUID,
                      String memberGUID) throws Exception
    {
        stewardClient.createRelatedElementsInStore(STEWARD_USER_ID, OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName, collectionGUID, memberGUID, new MakeAnchorOptions(), null);
    }
}
