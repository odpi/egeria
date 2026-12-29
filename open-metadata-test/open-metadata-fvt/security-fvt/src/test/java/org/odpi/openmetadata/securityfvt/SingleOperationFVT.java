/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.securityfvt;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ContentStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.search.DeleteOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.HistoricalQueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.MakeAnchorOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.MetadataSourceOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.UpdateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworkservices.omf.client.EgeriaOpenMetadataStoreClient;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.EMPLOYEES_ZONE;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.EMPLOYEE_USER_ID;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.SINGLE_OPERATIONS;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.SINGLE_OPERATION_ZONE_PREFIX;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.STEWARD_USER_ID;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.createAnchoredCollection;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.createCollection;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.deleteElement;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.ownershipProperties;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.qualifiedNameProperties;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.updateDescription;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.zoneProperties;

/**
 * Each request to change an element, or to retrieve its history, needs exactly one permission as well as READ.  There is a zone for
 * each operation in which an employee is permitted just that operation.  The employee makes every type of request in every zone,
 * and only those that need the operation work.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class SingleOperationFVT
{
    private static final String OWNERSHIP       = OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName;
    private static final String ZONE_MEMBERSHIP = OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName;

    private static final PropertyHelper propertyHelper = new PropertyHelper();
    private static final List<String>   anchorGUIDs    = new ArrayList<>();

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
        for (String guid : anchorGUIDs)
        {
            try
            {
                deleteElement(stewardClient, STEWARD_USER_ID, guid);
            }
            catch (Exception error)
            {
                // Some of the tests delete, archive or move the anchor.
            }
        }
    }


    static List<String> operations()
    {
        return SINGLE_OPERATIONS;
    }


    /**
     * Make each type of request on a member of an anchor in the operation's zone.
     *
     * @param permitted the operation that the employee is permitted
     * @throws Exception unexpected failure in the test
     */
    @ParameterizedTest
    @MethodSource("operations")
    void requestsOnAnAnchoredElement(String permitted) throws Exception
    {
        String anchor = this.anchor(permitted);

        this.checkChanges(permitted, () -> this.member(anchor), "DELETE_FROM_ANCHOR", "member");

        this.check(permitted, "ADD_TO_ANCHOR", "create a member", () -> createAnchoredCollection(employeeClient, EMPLOYEE_USER_ID, "new", anchor));
        this.check(permitted, "ADD_FEEDBACK", "create a comment", () -> this.comment(employeeClient, EMPLOYEE_USER_ID, anchor));

        String member  = this.member(anchor);
        String comment = this.comment(stewardClient, STEWARD_USER_ID, anchor);

        this.check(permitted, "DELETE_FROM_ANCHOR", "delete a member", () -> deleteElement(employeeClient, EMPLOYEE_USER_ID, member));
        this.check(permitted, "ADD_FEEDBACK", "update a comment", () -> updateDescription(employeeClient, EMPLOYEE_USER_ID, comment, "changed"));
        this.check(permitted, "DELETE_FEEDBACK", "delete a comment", () -> deleteElement(employeeClient, EMPLOYEE_USER_ID, comment));
    }


    /**
     * Make each type of request on an element that is its own anchor.
     *
     * @param permitted the operation that the employee is permitted
     * @throws Exception unexpected failure in the test
     */
    @ParameterizedTest
    @MethodSource("operations")
    void requestsOnAnAnchor(String permitted) throws Exception
    {
        this.checkChanges(permitted, () -> this.anchor(permitted), "DELETE", "anchor");

        String anchor = this.anchor(permitted);

        this.check(permitted, "DELETE", "delete an anchor", () -> deleteElement(employeeClient, EMPLOYEE_USER_ID, anchor));
        this.check(permitted, "CREATE", "create an anchor", () -> anchorGUIDs.add(createCollection(employeeClient, EMPLOYEE_USER_ID, "new", List.of(SINGLE_OPERATION_ZONE_PREFIX + permitted), null).guid()));
    }


    /**
     * A request that changes the status of an element along with other properties is making two types of change, and so needs both permissions.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void aMixedUpdateNeedsBothPermissions() throws Exception
    {
        ElementProperties mixedUpdate = propertyHelper.addStringProperty(this.statusProperties(), OpenMetadataProperty.DESCRIPTION.name, "changed");

        for (String operation : List.of("UPDATE_PROPERTIES", "UPDATE_STATUS"))
        {
            String anchor = this.anchor(operation);

            this.assertRefused("a mixed update with " + operation, () -> this.update(anchor, mixedUpdate));
        }

        /*
         * A status that is supplied, but not changed, does not count.
         */
        String anchor = this.anchor("UPDATE_PROPERTIES");

        stewardClient.updateMetadataElementInStore(STEWARD_USER_ID, anchor, this.mergeUpdate(), this.statusProperties());

        assertDoesNotThrow(() -> this.update(anchor, mixedUpdate));

        /*
         * Undoing a change of status is a change of status.
         */
        String undoAnchor = this.anchor("UPDATE_PROPERTIES");

        stewardClient.updateMetadataElementInStore(STEWARD_USER_ID, undoAnchor, this.mergeUpdate(), this.statusProperties());

        this.assertRefused("undo a change of status", () -> employeeClient.undoMetadataElementUpdate(EMPLOYEE_USER_ID, undoAnchor, new MetadataSourceOptions()));
    }


    /**
     * The history of a relationship is refused if the user may not read the history of the element at either end.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void relationshipHistoryIsCheckedAtBothEnds() throws Exception
    {
        String permitted = this.anchor("HISTORY_READ");
        String refused   = this.anchor("CREATE");

        for (List<String> ends : List.of(List.of(permitted, refused), List.of(refused, permitted)))
        {
            String relationship = stewardClient.createRelatedElementsInStore(STEWARD_USER_ID, OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName, ends.get(0), ends.get(1), new MakeAnchorOptions(), null);

            this.assertRefused("history of a relationship", () -> employeeClient.getRelationshipHistory(EMPLOYEE_USER_ID, relationship, new HistoricalQueryOptions()));
            assertDoesNotThrow(() -> stewardClient.getRelationshipHistory(STEWARD_USER_ID, relationship, new HistoricalQueryOptions()));
        }
    }


    /**
     * Archiving an anchor also archives its members.  A member with zones of its own that do not permit it is left as it is, along with
     * the elements that are anchored to it, and the rest are archived.  Restoring works in the same way.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void aMembersOwnZonesProtectItFromArchive() throws Exception
    {
        String anchor          = this.anchor("DELETE");
        String member          = this.member(anchor);
        String protectedMember = this.member(anchor);
        String nestedMember    = this.member(protectedMember);

        stewardClient.classifyMetadataElementInStore(STEWARD_USER_ID, protectedMember, ZONE_MEMBERSHIP, new MetadataSourceOptions(), zoneProperties(List.of(SINGLE_OPERATION_ZONE_PREFIX + "CREATE")));

        employeeClient.archiveMetadataElementInStore(EMPLOYEE_USER_ID, anchor, this.archive());

        this.assertArchived(true, anchor, member);
        this.assertArchived(false, protectedMember, nestedMember);
        assertDoesNotThrow(() -> SecurityFvtTestSupport.getElement(employeeClient, EMPLOYEE_USER_ID, protectedMember), "The protected member can still be read");
        assertDoesNotThrow(() -> updateDescription(stewardClient, STEWARD_USER_ID, protectedMember, "still active"), "The protected member can still be updated");

        /*
         * The steward can archive everything, and the employee can then only restore what they could have archived.
         */
        stewardClient.restoreMetadataElementInStore(STEWARD_USER_ID, anchor, new MetadataSourceOptions());
        this.assertArchived(false, anchor, member, protectedMember, nestedMember);

        stewardClient.archiveMetadataElementInStore(STEWARD_USER_ID, anchor, this.archive());
        this.assertArchived(true, anchor, member, protectedMember, nestedMember);

        employeeClient.restoreMetadataElementInStore(EMPLOYEE_USER_ID, anchor, new MetadataSourceOptions());
        this.assertArchived(false, anchor, member);
        this.assertArchived(true, protectedMember, nestedMember);

        stewardClient.restoreMetadataElementInStore(STEWARD_USER_ID, protectedMember, new MetadataSourceOptions());
        this.assertArchived(false, anchor, member, protectedMember, nestedMember);
    }


    /**
     * Archiving a member that has zones of its own does not archive the elements beneath it that are governed by the anchor's zones,
     * if those zones do not permit it.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void aMembersOwnZonesOnlyPermitItsOwnArchive() throws Exception
    {
        String anchor = this.anchor("CREATE");
        String member = this.member(anchor);

        NewElementOptions childOptions = new NewElementOptions();

        childOptions.setIsOwnAnchor(false);
        childOptions.setAnchorGUID(anchor);
        childOptions.setParentGUID(member);
        childOptions.setParentRelationshipTypeName(OpenMetadataType.ATTACHED_COMMENT_RELATIONSHIP.typeName);
        childOptions.setParentAtEnd1(true);

        String child = stewardClient.createMetadataElementInStore(STEWARD_USER_ID, OpenMetadataType.COMMENT.typeName, childOptions, null, new NewElementProperties(qualifiedNameProperties("child")), null);

        stewardClient.classifyMetadataElementInStore(STEWARD_USER_ID, member, ZONE_MEMBERSHIP, new MetadataSourceOptions(), zoneProperties(List.of(SINGLE_OPERATION_ZONE_PREFIX + "DELETE_FROM_ANCHOR")));

        employeeClient.archiveMetadataElementInStore(EMPLOYEE_USER_ID, member, this.archive());

        this.assertArchived(true, member);
        this.assertArchived(false, anchor, child);

        /*
         * The steward is permitted to archive the child, which shows that it is part of the request.
         */
        stewardClient.restoreMetadataElementInStore(STEWARD_USER_ID, member, new MetadataSourceOptions());
        stewardClient.archiveMetadataElementInStore(STEWARD_USER_ID, member, this.archive());

        this.assertArchived(true, member, child);
    }


    private void assertArchived(boolean   expected,
                                String... guids)
    {
        for (String guid : guids)
        {
            if (expected)
            {
                assertThrows(InvalidParameterException.class, () -> SecurityFvtTestSupport.getElement(stewardClient, STEWARD_USER_ID, guid), "Element should be archived");
            }
            else
            {
                assertDoesNotThrow(() -> SecurityFvtTestSupport.getElement(stewardClient, STEWARD_USER_ID, guid), "Element should not be archived");
            }
        }
    }


    /**
     * Anchoring an existing element needs the permission to add to the anchor.  Nothing is linked if it is refused.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void anchoringAnExistingElementAddsToTheAnchor() throws Exception
    {
        MakeAnchorOptions options = new MakeAnchorOptions();

        options.setMakeAnchor(true);

        String anchor  = this.anchor("CREATE");
        String element = this.anchor("CREATE");

        this.assertRefused("anchor an existing element", () -> employeeClient.createRelatedElementsInStore(EMPLOYEE_USER_ID, OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName, anchor, element, options, null));

        assertEquals(List.of(), SecurityFvtTestSupport.memberGUIDsOf(stewardClient, STEWARD_USER_ID, anchor));

        stewardClient.createRelatedElementsInStore(STEWARD_USER_ID, OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName, anchor, element, options, null);

        assertEquals(List.of(element), SecurityFvtTestSupport.memberGUIDsOf(stewardClient, STEWARD_USER_ID, anchor));
    }


    /**
     * Make each type of request that needs the same permission whether or not the element is its own anchor.  A new element is used for
     * each request because most of them change it.
     */
    private void checkChanges(String          permitted,
                              ElementSupplier newElement,
                              String          deleteOperation,
                              String          kind) throws Exception
    {
        String updated = newElement.get();
        this.check(permitted, "UPDATE_PROPERTIES", "update a " + kind, () -> updateDescription(employeeClient, EMPLOYEE_USER_ID, updated, "changed"));

        String undone = newElement.get();
        updateDescription(stewardClient, STEWARD_USER_ID, undone, "to be undone");
        this.check(permitted, "UPDATE_PROPERTIES", "undo the update of a " + kind, () -> employeeClient.undoMetadataElementUpdate(EMPLOYEE_USER_ID, undone, new MetadataSourceOptions()));

        String archived = newElement.get();
        this.check(permitted, deleteOperation, "archive a " + kind, () -> employeeClient.archiveMetadataElementInStore(EMPLOYEE_USER_ID, archived, this.archive()));

        String restored = newElement.get();
        stewardClient.archiveMetadataElementInStore(STEWARD_USER_ID, restored, this.archive());
        this.check(permitted, deleteOperation, "restore an archived " + kind, () -> employeeClient.restoreMetadataElementInStore(EMPLOYEE_USER_ID, restored, new MetadataSourceOptions()));

        String status = newElement.get();
        this.check(permitted, "UPDATE_STATUS", "update the status of a " + kind, () -> this.update(status, this.statusProperties()));

        String history = newElement.get();
        this.check(permitted, "HISTORY_READ", "read the history of a " + kind, () -> employeeClient.getMetadataElementHistory(EMPLOYEE_USER_ID, history, new HistoricalQueryOptions()));
        this.check(permitted, "HISTORY_READ", "read the history of a classification of a " + kind, () -> employeeClient.getClassificationHistory(EMPLOYEE_USER_ID, history, OpenMetadataType.ANCHORS_CLASSIFICATION.typeName, new HistoricalQueryOptions()));

        String linked       = this.anchor(permitted);
        String relationship = stewardClient.createRelatedElementsInStore(STEWARD_USER_ID, OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName, linked, history, new MakeAnchorOptions(), null);
        this.check(permitted, "HISTORY_READ", "read the history of a relationship of a " + kind, () -> employeeClient.getRelationshipHistory(EMPLOYEE_USER_ID, relationship, new HistoricalQueryOptions()));

        String classified = newElement.get();
        this.check(permitted, "CLASSIFY", "classify a " + kind, () -> employeeClient.classifyMetadataElementInStore(EMPLOYEE_USER_ID, classified, OWNERSHIP, new MetadataSourceOptions(), ownershipProperties(List.of(STEWARD_USER_ID))));

        String declassified = newElement.get();
        stewardClient.classifyMetadataElementInStore(STEWARD_USER_ID, declassified, OWNERSHIP, new MetadataSourceOptions(), ownershipProperties(List.of(STEWARD_USER_ID)));
        this.check(permitted, "DECLASSIFY", "declassify a " + kind, () -> employeeClient.declassifyMetadataElementInStore(EMPLOYEE_USER_ID, declassified, OWNERSHIP, new MetadataSourceOptions()));

        String published = newElement.get();
        this.check(permitted, "PUBLISH", "change the zones of a " + kind, () -> employeeClient.classifyMetadataElementInStore(EMPLOYEE_USER_ID, published, ZONE_MEMBERSHIP, new MetadataSourceOptions(), zoneProperties(List.of(EMPLOYEES_ZONE))));
    }


    /**
     * Check that a request works if the employee is permitted the operation that it needs, and is refused if they are not.
     */
    private void check(String     permitted,
                       String     needed,
                       String     description,
                       Executable request)
    {
        if (needed.equals(permitted))
        {
            assertDoesNotThrow(request, "With only " + permitted + ", the employee can " + description);
        }
        else
        {
            this.assertRefused(description + " with only " + permitted, request);
        }
    }


    private void assertRefused(String     description,
                               Executable request)
    {
        assertThrows(UserNotAuthorizedException.class, request, "Refused: " + description);
    }


    private void update(String            guid,
                        ElementProperties properties) throws Exception
    {
        employeeClient.updateMetadataElementInStore(EMPLOYEE_USER_ID, guid, this.mergeUpdate(), properties);
    }


    private UpdateOptions mergeUpdate()
    {
        UpdateOptions updateOptions = new UpdateOptions();

        updateOptions.setMergeUpdate(true);

        return updateOptions;
    }


    private DeleteOptions archive()
    {
        DeleteOptions deleteOptions = new DeleteOptions();

        deleteOptions.setDeleteMethod(DeleteMethod.ARCHIVE);
        deleteOptions.setCascadedDelete(true);

        return deleteOptions;
    }


    private ElementProperties statusProperties()
    {
        return propertyHelper.addEnumProperty(null, OpenMetadataProperty.CONTENT_STATUS.name, ContentStatus.getOpenTypeName(), ContentStatus.DEPRECATED.name());
    }


    private String anchor(String operation) throws Exception
    {
        String guid = createCollection(stewardClient, STEWARD_USER_ID, "only-" + operation, List.of(SINGLE_OPERATION_ZONE_PREFIX + operation), null).guid();

        anchorGUIDs.add(guid);

        return guid;
    }


    private String member(String anchorGUID) throws Exception
    {
        return createAnchoredCollection(stewardClient, STEWARD_USER_ID, "member", anchorGUID).guid();
    }


    private String comment(EgeriaOpenMetadataStoreClient client,
                           String                        userId,
                           String                        anchorGUID) throws Exception
    {
        NewElementOptions options = new NewElementOptions();

        options.setIsOwnAnchor(false);
        options.setAnchorGUID(anchorGUID);
        options.setParentGUID(anchorGUID);
        options.setParentRelationshipTypeName(OpenMetadataType.ATTACHED_COMMENT_RELATIONSHIP.typeName);
        options.setParentAtEnd1(true);

        return client.createMetadataElementInStore(userId, OpenMetadataType.COMMENT.typeName, options, null, new NewElementProperties(qualifiedNameProperties("comment")), null);
    }


    /**
     * Creates an element as the steward and returns its unique identifier.
     */
    private interface ElementSupplier
    {
        String get() throws Exception;
    }
}
