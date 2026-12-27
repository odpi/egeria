/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.securityfvt;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.search.DeleteOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.GetOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.MetadataSourceOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.TemplateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworkservices.omf.client.EgeriaOpenMetadataStoreClient;
import org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.CreatedElement;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.DIGITAL_USER_ID;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.EMPLOYEE_USER_ID;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.OWNED_ZONE;
import static org.odpi.openmetadata.securityfvt.OMAGPlatformExtension.STEWARD_USER_ID;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.UNAUTHORIZED_ANCHOR_ACCESS;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.anchorsUserIdsOf;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.assertRefused;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.createAnchoredCollection;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.createCollection;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.deleteElement;
import static org.odpi.openmetadata.securityfvt.SecurityFvtTestSupport.ownershipProperties;

/**
 * The ownership attributes of the Anchors classification hold the ownership of an element's anchor.  They are set when an
 * element is created, follow each change to the anchor's Ownership classification through every level of anchoring, and
 * decide who can read a memento or promise that is kept after its anchor has been purged.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class AnchorsOwnershipFVT
{
    private static final String OWNERSHIP = OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName;

    private static EgeriaOpenMetadataStoreClient stewardClient;
    private static EgeriaOpenMetadataStoreClient employeeClient;
    private static EgeriaOpenMetadataStoreClient digitalClient;


    @BeforeAll
    static void setUp() throws Exception
    {
        stewardClient  = SecurityFvtTestSupport.storeClientAs(STEWARD_USER_ID);
        employeeClient = SecurityFvtTestSupport.storeClientAs(EMPLOYEE_USER_ID);
        digitalClient  = SecurityFvtTestSupport.storeClientAs(DIGITAL_USER_ID);
    }


    /**
     * The ownership follows the anchor as it is added, changed and removed.  An element with its own ownership still records
     * its anchor's, and passes its own to its members.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void ownershipFollowsTheAnchor() throws Exception
    {
        CreatedElement anchor = createCollection(stewardClient, STEWARD_USER_ID, "owned-anchor", null, this.ownedBy(EMPLOYEE_USER_ID));

        try
        {
            CreatedElement member = createAnchoredCollection(stewardClient, STEWARD_USER_ID, "owned-member", anchor.guid());
            CreatedElement nested = createAnchoredCollection(stewardClient, STEWARD_USER_ID, "owned-nested", member.guid());

            this.assertOwners("on create", List.of(EMPLOYEE_USER_ID), anchor, member, nested);

            stewardClient.classifyMetadataElementInStore(STEWARD_USER_ID, anchor.guid(), OWNERSHIP, new MetadataSourceOptions(), ownershipProperties(List.of(DIGITAL_USER_ID)));
            this.assertOwners("after a change to the anchor", List.of(DIGITAL_USER_ID), anchor, member, nested);

            stewardClient.classifyMetadataElementInStore(STEWARD_USER_ID, member.guid(), OWNERSHIP, new MetadataSourceOptions(), ownershipProperties(List.of(EMPLOYEE_USER_ID)));
            this.assertOwners("after the member is given an owner", List.of(DIGITAL_USER_ID), anchor, member);
            this.assertOwners("after its anchor is given an owner", List.of(EMPLOYEE_USER_ID), nested);

            stewardClient.declassifyMetadataElementInStore(STEWARD_USER_ID, member.guid(), OWNERSHIP, new MetadataSourceOptions());
            this.assertOwners("after its anchor loses its owner", List.of(DIGITAL_USER_ID), nested);

            stewardClient.declassifyMetadataElementInStore(STEWARD_USER_ID, anchor.guid(), OWNERSHIP, new MetadataSourceOptions());
            this.assertOwners("after the owner is removed", null, anchor, member, nested);

            assertEquals(0L,
                         stewardClient.resynchronizeAnchorsZoneMembership(STEWARD_USER_ID, anchor.guid(), new MetadataSourceOptions()),
                         "The Anchors classifications should already be correct");
        }
        finally
        {
            deleteElement(stewardClient, STEWARD_USER_ID, anchor.guid());
        }
    }


    /**
     * An element created from a template that copies the template's owner records it, and so do its members.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void ownershipIsSetFromATemplate() throws Exception
    {
        CreatedElement template = createCollection(stewardClient, STEWARD_USER_ID, "owned-template", null, this.ownedBy(EMPLOYEE_USER_ID));

        createAnchoredCollection(stewardClient, STEWARD_USER_ID, "owned-template-member~{copy}~", template.guid());

        TemplateOptions templateOptions = new TemplateOptions();

        templateOptions.setIsOwnAnchor(true);

        String newGUID = stewardClient.createMetadataElementFromTemplate(STEWARD_USER_ID,
                                                                         OpenMetadataType.COLLECTION.typeName,
                                                                         templateOptions,
                                                                         template.guid(),
                                                                         SecurityFvtTestSupport.qualifiedNameProperties("from-template"),
                                                                         null,
                                                                         Map.of("copy", "-1"),
                                                                         null);

        try
        {
            assertEquals(List.of(EMPLOYEE_USER_ID), anchorsUserIdsOf(SecurityFvtTestSupport.getElement(stewardClient, STEWARD_USER_ID, newGUID)));

            List<String> memberGUIDs = SecurityFvtTestSupport.memberGUIDsOf(stewardClient, STEWARD_USER_ID, newGUID);

            assertEquals(1, memberGUIDs.size(), "The template's member should have been copied");
            assertEquals(List.of(EMPLOYEE_USER_ID),
                         anchorsUserIdsOf(SecurityFvtTestSupport.getElement(stewardClient, STEWARD_USER_ID, memberGUIDs.get(0))));
        }
        finally
        {
            deleteElement(stewardClient, STEWARD_USER_ID, newGUID);
            deleteElement(stewardClient, STEWARD_USER_ID, template.guid());
        }
    }


    /**
     * Once the anchor is purged, only its owner and the stewards can read the kept element in a zone for owners.  An element
     * with no recorded ownership would be open to everyone, because the security connector treats it as owned by everyone.
     *
     * @throws Exception unexpected failure in the test
     */
    @Test
    void onlyTheOwnerOfAPurgedAnchorCanReadAKeptMember() throws Exception
    {
        GetOptions lineageOptions = new GetOptions();

        lineageOptions.setForLineage(true);

        for (String classificationName : List.of(OpenMetadataType.MEMENTO_CLASSIFICATION.typeName, OpenMetadataType.PROMISE_CLASSIFICATION.typeName))
        {
            CreatedElement anchor = createCollection(stewardClient, STEWARD_USER_ID, "purged-owned-anchor", List.of(OWNED_ZONE), this.ownedBy(EMPLOYEE_USER_ID));
            CreatedElement member = createAnchoredCollection(stewardClient, STEWARD_USER_ID, "kept-owned-member", anchor.guid());

            stewardClient.classifyMetadataElementInStore(STEWARD_USER_ID, member.guid(), classificationName, new MetadataSourceOptions(), null);

            for (DeleteMethod deleteMethod : List.of(DeleteMethod.SOFT_DELETE, DeleteMethod.PURGE))
            {
                DeleteOptions deleteOptions = new DeleteOptions();

                deleteOptions.setDeleteMethod(deleteMethod);
                deleteOptions.setCascadedDelete(true);
                stewardClient.deleteMetadataElementInStore(STEWARD_USER_ID, anchor.guid(), deleteOptions);

                String description = classificationName + " after " + deleteMethod + " of its anchor";

                assertNotNull(employeeClient.getMetadataElementByGUID(EMPLOYEE_USER_ID, member.guid(), lineageOptions), description);
                assertRefused(UNAUTHORIZED_ANCHOR_ACCESS,
                              DIGITAL_USER_ID,
                              () -> digitalClient.getMetadataElementByGUID(DIGITAL_USER_ID, member.guid(), lineageOptions),
                              DIGITAL_USER_ID + " reading the " + description);
            }

            /*
             * The last known values are kept, and the missing anchor is not reported as a failure.
             */
            MetadataSourceOptions resyncOptions = new MetadataSourceOptions();

            resyncOptions.setForLineage(true);
            resyncOptions.setForDuplicateProcessing(true);

            assertEquals(0L, stewardClient.resynchronizeAnchorsZoneMembership(STEWARD_USER_ID, member.guid(), resyncOptions));
            assertEquals(List.of(EMPLOYEE_USER_ID), anchorsUserIdsOf(stewardClient.getMetadataElementByGUID(STEWARD_USER_ID, member.guid(), lineageOptions)));

            DeleteOptions memberOptions = new DeleteOptions();

            memberOptions.setDeleteMethod(DeleteMethod.PURGE);
            memberOptions.setForLineage(true);
            stewardClient.deleteMetadataElementInStore(STEWARD_USER_ID, member.guid(), memberOptions);
        }
    }


    private Map<String, NewElementProperties> ownedBy(String userId)
    {
        return Map.of(OWNERSHIP, ownershipProperties(List.of(userId)));
    }


    private void assertOwners(String            when,
                              List<String>      expectedUserIds,
                              CreatedElement... elements) throws Exception
    {
        for (CreatedElement element : elements)
        {
            List<String> userIds = anchorsUserIdsOf(SecurityFvtTestSupport.getElement(stewardClient, STEWARD_USER_ID, element.guid()));

            if (expectedUserIds == null)
            {
                assertNull(userIds, element.qualifiedName() + " " + when);
            }
            else
            {
                assertEquals(expectedUserIds, userIds, element.qualifiedName() + " " + when);
            }
        }
    }
}
