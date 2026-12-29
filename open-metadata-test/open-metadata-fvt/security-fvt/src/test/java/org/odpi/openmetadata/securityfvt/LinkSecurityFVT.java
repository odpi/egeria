/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.securityfvt;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.frameworks.openmetadata.search.DeleteOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.MakeAnchorOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.TemplateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworkservices.omf.client.EgeriaOpenMetadataStoreClient;
import org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.CreatedElement;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.EMPLOYEE_USER_ID;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.NO_LINK_ZONE;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.OPEN_ZONE;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.STEWARD_USER_ID;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.UNAUTHORIZED_ANCHOR_ACCESS;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.UNAUTHORIZED_ELEMENT_ACCESS;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.assertRefused;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.createAnchoredCollection;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.createCollection;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.deleteElement;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.memberGUIDsOf;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.qualifiedNameProperties;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.storeClientAs;

/**
 * Tests who may link two elements together.  The element at end 1 is the one being changed, which needs the ATTACH operation.
 * The element at end 2 is only being linked to, which needs ATTACH_TO - and a zone that does not list ATTACH_TO uses
 * its READ list.  So an employee can put an element that they can only read into a collection of their own, unless the
 * element's zone says otherwise, and cannot add anything to a collection that they can only read, whether by linking an
 * existing element to it or by creating a new one with it as the parent.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class LinkSecurityFVT
{
    private static final String MEMBERSHIP = OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName;

    private static final List<String> createdGUIDs = new ArrayList<>();

    private static EgeriaOpenMetadataStoreClient stewardClient;
    private static EgeriaOpenMetadataStoreClient employeeClient;


    @BeforeAll
    static void createClients() throws Exception
    {
        stewardClient  = storeClientAs(STEWARD_USER_ID);
        employeeClient = storeClientAs(EMPLOYEE_USER_ID);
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
     * The open zone lists READ but not ATTACH_TO, so its readers can add its elements to their own collections and take them out again.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void aReaderCanListAReadOnlyElement() throws Exception
    {
        CreatedElement readOnly = this.stewardElement("listed", OPEN_ZONE);
        CreatedElement ownList  = this.employeeList("own-list");

        String linkGUID = this.link(employeeClient, EMPLOYEE_USER_ID, ownList.guid(), readOnly.guid());

        assertEquals(List.of(readOnly.guid()), memberGUIDsOf(employeeClient, EMPLOYEE_USER_ID, ownList.guid()));

        assertDoesNotThrow(() -> employeeClient.deleteRelationshipInStore(EMPLOYEE_USER_ID, linkGUID, new DeleteOptions()),
                           "The employee should be able to take the element out of their own list");
    }


    /**
     * A zone's ATTACH_TO list stops its readers from linking to its elements, or to the members of its elements.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void anAttachToListProtectsTheOtherEnd() throws Exception
    {
        CreatedElement noLink  = this.stewardElement("no-link", NO_LINK_ZONE);
        CreatedElement member  = createAnchoredCollection(stewardClient, STEWARD_USER_ID, "no-link-member", noLink.guid());
        CreatedElement ownList = this.employeeList("own-list-refused");

        assertNotNull(SecurityFvtTestSupport.getElement(employeeClient, EMPLOYEE_USER_ID, noLink.guid()), "The employee can read the element");

        assertRefused(UNAUTHORIZED_ELEMENT_ACCESS,
                      EMPLOYEE_USER_ID,
                      () -> this.link(employeeClient, EMPLOYEE_USER_ID, ownList.guid(), noLink.guid()),
                      "Linking to an element whose zone's ATTACH_TO list leaves the employee out");
        assertRefused(UNAUTHORIZED_ANCHOR_ACCESS,
                      EMPLOYEE_USER_ID,
                      () -> this.link(employeeClient, EMPLOYEE_USER_ID, ownList.guid(), member.guid()),
                      "Linking to a member of an anchor whose zone's ATTACH_TO list leaves the employee out");

        assertEquals(List.of(), memberGUIDsOf(employeeClient, EMPLOYEE_USER_ID, ownList.guid()), "A refused link should not be created");

        CreatedElement stewardList = this.stewardElement("steward-list", null);

        assertDoesNotThrow(() -> this.link(stewardClient, STEWARD_USER_ID, stewardList.guid(), noLink.guid()),
                           "The steward is on the zone's ATTACH_TO list");
    }


    /**
     * A reader cannot add to a read-only collection, whichever way they try to do it, and a refused create leaves nothing behind.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void aReaderCannotAddToAReadOnlyElement() throws Exception
    {
        CreatedElement readOnly = this.stewardElement("read-only-parent", OPEN_ZONE);
        CreatedElement ownList  = this.employeeList("member");
        CreatedElement template = this.employeeList("template");

        assertRefused(UNAUTHORIZED_ANCHOR_ACCESS,
                      EMPLOYEE_USER_ID,
                      () -> this.link(employeeClient, EMPLOYEE_USER_ID, readOnly.guid(), ownList.guid()),
                      "Linking an element to a read-only collection");

        NewElementProperties newProperties = new NewElementProperties(qualifiedNameProperties("refused-child"));

        assertRefused(UNAUTHORIZED_ANCHOR_ACCESS,
                      EMPLOYEE_USER_ID,
                      () -> this.createWithParent(employeeClient, EMPLOYEE_USER_ID, newProperties, readOnly.guid(), true),
                      "Creating an element with a read-only collection as its parent");

        assertRefused(UNAUTHORIZED_ANCHOR_ACCESS,
                      EMPLOYEE_USER_ID,
                      () -> SecurityFvtTestSupport.createAnchoredCollection(employeeClient, EMPLOYEE_USER_ID, "refused-member", readOnly.guid()),
                      "Creating an element that is anchored to a read-only collection");

        String          templateCopyName = "SecurityFVT:refused-copy:" + UUID.randomUUID();
        TemplateOptions templateOptions = new TemplateOptions();

        templateOptions.setIsOwnAnchor(true);
        templateOptions.setParentGUID(readOnly.guid());
        templateOptions.setParentRelationshipTypeName(MEMBERSHIP);
        templateOptions.setParentAtEnd1(true);

        assertRefused(UNAUTHORIZED_ANCHOR_ACCESS,
                      EMPLOYEE_USER_ID,
                      () -> employeeClient.createMetadataElementFromTemplate(EMPLOYEE_USER_ID,
                                                                             OpenMetadataType.COLLECTION.typeName,
                                                                             templateOptions,
                                                                             template.guid(),
                                                                             new PropertyHelper().addStringProperty(null, OpenMetadataProperty.QUALIFIED_NAME.name, templateCopyName),
                                                                             null,
                                                                             null,
                                                                             null),
                      "Creating an element from a template with a read-only collection as its parent");

        assertEquals(List.of(), memberGUIDsOf(stewardClient, STEWARD_USER_ID, readOnly.guid()), "Nothing should have been added to the collection");
        assertFalse(SecurityFvtTestSupport.searchFinds(stewardClient, STEWARD_USER_ID, new CreatedElement("none", templateCopyName)));
    }


    /**
     * A steward, who is permitted to attach, can create an element with a parent.  An employee can create an element with a
     * read-only parent at end 2, since the parent is only being linked to, but not if the parent's zone has an ATTACH_TO list
     * that leaves them out.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void aParentNeedsTheSamePermissionAsALink() throws Exception
    {
        CreatedElement readOnly = this.stewardElement("parent", OPEN_ZONE);
        CreatedElement noLink   = this.stewardElement("no-link-parent", NO_LINK_ZONE);

        String child = this.createWithParent(stewardClient, STEWARD_USER_ID, new NewElementProperties(qualifiedNameProperties("child")), readOnly.guid(), true);

        assertEquals(List.of(child), memberGUIDsOf(stewardClient, STEWARD_USER_ID, readOnly.guid()));

        String list = this.createWithParent(employeeClient, EMPLOYEE_USER_ID, new NewElementProperties(qualifiedNameProperties("new-list")), readOnly.guid(), false);

        assertEquals(List.of(readOnly.guid()), memberGUIDsOf(employeeClient, EMPLOYEE_USER_ID, list));

        assertRefused(UNAUTHORIZED_ELEMENT_ACCESS,
                      EMPLOYEE_USER_ID,
                      () -> this.createWithParent(employeeClient, EMPLOYEE_USER_ID, new NewElementProperties(qualifiedNameProperties("refused-list")), noLink.guid(), false),
                      "Creating a list of an element whose zone's ATTACH_TO list leaves the employee out");
    }


    private CreatedElement stewardElement(String tag,
                                          String zone) throws Exception
    {
        CreatedElement element = createCollection(stewardClient, STEWARD_USER_ID, tag, (zone == null) ? null : List.of(zone), null);

        createdGUIDs.add(element.guid());

        return element;
    }


    private CreatedElement employeeList(String tag) throws Exception
    {
        CreatedElement element = createCollection(employeeClient, EMPLOYEE_USER_ID, tag, null, null);

        createdGUIDs.add(element.guid());

        return element;
    }


    private String link(EgeriaOpenMetadataStoreClient client,
                        String                        userId,
                        String                        collectionGUID,
                        String                        memberGUID) throws Exception
    {
        return client.createRelatedElementsInStore(userId, MEMBERSHIP, collectionGUID, memberGUID, new MakeAnchorOptions(), null);
    }


    private String createWithParent(EgeriaOpenMetadataStoreClient client,
                                    String                        userId,
                                    NewElementProperties          properties,
                                    String                        parentGUID,
                                    boolean                       parentAtEnd1) throws Exception
    {
        NewElementOptions newElementOptions = new NewElementOptions();

        newElementOptions.setIsOwnAnchor(true);
        newElementOptions.setParentGUID(parentGUID);
        newElementOptions.setParentRelationshipTypeName(MEMBERSHIP);
        newElementOptions.setParentAtEnd1(parentAtEnd1);

        String guid = client.createMetadataElementInStore(userId, OpenMetadataType.COLLECTION.typeName, newElementOptions, null, properties, null);

        createdGUIDs.add(guid);

        return guid;
    }
}
