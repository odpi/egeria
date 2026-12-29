/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.commonservices.generichandlers;

import org.mockito.Mockito;
import org.odpi.openmetadata.commonservices.ffdc.InvalidParameterHandler;
import org.odpi.openmetadata.commonservices.repositoryhandler.RepositoryHandler;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.metadatasecurity.server.OpenMetadataServerSecurityVerifier;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.RelationshipDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.RelationshipEndDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;

/**
 * Every link between two elements is checked by the security verifier, whichever of the elements has an anchor.  No check
 * used to be made when the element at end 1 had an anchor and the element at end 2 did not.  Creating an element with a parent
 * is checked in the same way as creating it and then linking it to the parent.
 */
public class LinkElementsAttachCheckTest
{
    private static final String USER = "testUser";
    private static final String LINK = OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName;

    private final EntityDetail end1    = getEntity("end1");
    private final EntityDetail end2    = getEntity("end2");
    private final EntityDetail anchor1 = getEntity("anchor1");
    private final EntityDetail anchor2 = getEntity("anchor2");

    private final Map<String, EntityDetail> anchors = new HashMap<>();

    private OpenMetadataServerSecurityVerifier    securityVerifier;
    private OpenMetadataAPIGenericHandler<Object> handler;


    @BeforeMethod public void setUp() throws Exception
    {
        RepositoryHandler    repositoryHandler = Mockito.mock(RepositoryHandler.class);
        OMRSRepositoryHelper repositoryHelper  = Mockito.mock(OMRSRepositoryHelper.class);
        RelationshipDef      relationshipDef   = Mockito.mock(RelationshipDef.class);

        Mockito.when(relationshipDef.getMultiLink()).thenReturn(true);
        Mockito.when(relationshipDef.getEndDef1()).thenReturn(getEndDef("memberOfCollections"));
        Mockito.when(relationshipDef.getEndDef2()).thenReturn(getEndDef("collectionMembers"));
        Mockito.when(repositoryHelper.getTypeDefByName(any(), eq(LINK))).thenReturn(relationshipDef);

        for (EntityDetail entity : new EntityDetail[]{end1, end2})
        {
            Mockito.when(repositoryHandler.getEntityByGUID(any(), eq(entity.getGUID()), any(), any(), anyBoolean(), anyBoolean(), any(), any()))
                   .thenReturn(entity);
        }

        anchors.clear();
        securityVerifier = Mockito.mock(OpenMetadataServerSecurityVerifier.class);

        handler = new OpenMetadataAPIGenericHandler<>(null, Object.class, "testService", "testServer",
                                                      Mockito.mock(InvalidParameterHandler.class), repositoryHandler, repositoryHelper,
                                                      "localServerUser", securityVerifier, Mockito.mock(AuditLog.class))
        {
            @Override
            public EntityDetail validateEntityAndAnchorForRead(String       userId,
                                                               String       connectToType,
                                                               EntityDetail connectToEntity,
                                                               String       connectToGUIDParameterName,
                                                               boolean      isExplicitGetRequest,
                                                               boolean      isUpdate,
                                                               boolean      reportActivity,
                                                               boolean      forLineage,
                                                               boolean      forDuplicateProcessing,
                                                               Date         effectiveTime,
                                                               String       methodName)
            {
                return anchors.get(connectToEntity.getGUID());
            }
        };
    }


    /**
     * The anchor of end 1 is checked when end 2 is unanchored.
     *
     * @throws Exception not expected
     */
    @Test public void testOnlyEnd1Anchored() throws Exception
    {
        anchors.put(end1.getGUID(), anchor1);

        this.link();

        Mockito.verify(securityVerifier).validateUserForAnchorAttach(eq(USER), eq(anchor1), eq(end2), eq(LINK), any(), any(), any());
        Mockito.verify(securityVerifier).validateUserForElementAttachTo(eq(USER), eq(end2), isNull(), eq(LINK), any(), any(), any());
        Mockito.verifyNoMoreInteractions(securityVerifier);
    }


    /**
     * The anchor of end 2 is checked when end 1 is unanchored.
     *
     * @throws Exception not expected
     */
    @Test public void testOnlyEnd2Anchored() throws Exception
    {
        anchors.put(end2.getGUID(), anchor2);

        this.link();

        Mockito.verify(securityVerifier).validateUserForAnchorAttach(eq(USER), eq(anchor2), eq(end1), eq(LINK), any(), any(), any());
        Mockito.verify(securityVerifier).validateUserForElementAttachTo(eq(USER), eq(end1), isNull(), eq(LINK), any(), any(), any());
        Mockito.verifyNoMoreInteractions(securityVerifier);
    }


    /**
     * The anchor of end 1 is checked when the elements have different anchors.
     *
     * @throws Exception not expected
     */
    @Test public void testDifferentAnchors() throws Exception
    {
        anchors.put(end1.getGUID(), anchor1);
        anchors.put(end2.getGUID(), anchor2);

        this.link();

        Mockito.verify(securityVerifier).validateUserForAnchorAttach(eq(USER), eq(anchor1), eq(end2), eq(LINK), any(), any(), any());
        Mockito.verify(securityVerifier).validateUserForElementAttachTo(eq(USER), eq(end2), eq(anchor2), eq(LINK), any(), any(), any());
        Mockito.verifyNoMoreInteractions(securityVerifier);
    }


    /**
     * Linking two members of the same anchor is an update to the anchor's members.
     *
     * @throws Exception not expected
     */
    @Test public void testSameAnchor() throws Exception
    {
        anchors.put(end1.getGUID(), anchor1);
        anchors.put(end2.getGUID(), anchor1);

        this.link();

        Mockito.verify(securityVerifier).validateUserForAnchorMemberUpdate(eq(USER), eq(anchor1), any(), any(), any());
        Mockito.verifyNoMoreInteractions(securityVerifier);
    }


    /**
     * Both elements are checked when neither has an anchor.
     *
     * @throws Exception not expected
     */
    @Test public void testNeitherAnchored() throws Exception
    {
        this.link();

        Mockito.verify(securityVerifier).validateUserForElementAttach(eq(USER), eq(end1), eq(end2), eq(LINK), any(), any(), any());
        Mockito.verify(securityVerifier).validateUserForElementAttachTo(eq(USER), eq(end2), isNull(), eq(LINK), any(), any(), any());
        Mockito.verifyNoMoreInteractions(securityVerifier);
    }


    /**
     * A new element with a parent at end 1 is attached to the parent's anchor.
     *
     * @throws Exception not expected
     */
    @Test public void testParentAtEnd1() throws Exception
    {
        anchors.put(end1.getGUID(), anchor1);

        this.createWithParent(true, null, end1, true);

        Mockito.verify(securityVerifier).validateUserForAnchorAttach(eq(USER), eq(anchor1), argThat(LinkElementsAttachCheckTest::isNewElement), eq(LINK), any(), any(), any());
        Mockito.verify(securityVerifier).validateUserForElementAttachTo(eq(USER), argThat(LinkElementsAttachCheckTest::isNewElement), any(), eq(LINK), any(), any(), any());
        Mockito.verifyNoMoreInteractions(securityVerifier);
    }


    /**
     * A new element with a parent at end 2 is linked to the parent, which is not changed.
     *
     * @throws Exception not expected
     */
    @Test public void testParentAtEnd2() throws Exception
    {
        anchors.put(end2.getGUID(), anchor2);

        this.createWithParent(true, null, end2, false);

        Mockito.verify(securityVerifier).validateUserForAnchorAttach(eq(USER), argThat(LinkElementsAttachCheckTest::isNewElement), eq(end2), eq(LINK), any(), any(), any());
        Mockito.verify(securityVerifier).validateUserForElementAttachTo(eq(USER), eq(end2), eq(anchor2), eq(LINK), any(), any(), any());
        Mockito.verifyNoMoreInteractions(securityVerifier);
    }


    /**
     * A new element that is anchored to its parent is checked when its anchor is set up.
     *
     * @throws Exception not expected
     */
    @Test public void testParentIsAnchor() throws Exception
    {
        this.createWithParent(false, end1.getGUID(), end1, true);

        Mockito.verifyNoInteractions(securityVerifier);
    }


    /**
     * A new element anchored somewhere other than its parent's anchor is still checked against the parent.
     *
     * @throws Exception not expected
     */
    @Test public void testParentWithDifferentAnchor() throws Exception
    {
        anchors.put(end1.getGUID(), anchor1);

        this.createWithParent(false, anchor2.getGUID(), end1, true);

        Mockito.verify(securityVerifier).validateUserForAnchorAttach(eq(USER), eq(anchor1), argThat(LinkElementsAttachCheckTest::isNewElement), eq(LINK), any(), any(), any());
    }


    private void createWithParent(boolean      isOwnAnchor,
                                  String       anchorGUID,
                                  EntityDetail parent,
                                  boolean      parentAtEnd1) throws Exception
    {
        handler.validateParentLinkRequest(USER, "newTypeGUID", "NewType", isOwnAnchor, anchorGUID, parent, "parentGUID", LINK, parentAtEnd1, false, false, null, "test");
    }


    private static boolean isNewElement(EntityDetail entity)
    {
        return (entity != null) && (entity.getGUID() == null) && ("NewType".equals(entity.getType().getTypeDefName()));
    }


    private void link() throws Exception
    {
        handler.linkElementToElement(USER, null, null,
                                     end1.getGUID(), "end1GUID", OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                     end2.getGUID(), "end2GUID", OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                     false, false, "linkTypeGUID", LINK, null, null, null, null, "test");
    }


    private static EntityDetail getEntity(String guid)
    {
        EntityDetail entity = new EntityDetail();

        entity.setGUID(guid);

        return entity;
    }


    private static RelationshipEndDef getEndDef(String attributeName)
    {
        RelationshipEndDef endDef = new RelationshipEndDef();

        endDef.setAttributeName(attributeName);

        return endDef;
    }
}
