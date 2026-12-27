/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.commonservices.generichandlers;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.odpi.openmetadata.commonservices.ffdc.InvalidParameterHandler;
import org.odpi.openmetadata.commonservices.generichandlers.ffdc.GenericHandlersErrorCode;
import org.odpi.openmetadata.commonservices.repositoryhandler.RepositoryHandler;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.metadatasecurity.server.OpenMetadataServerSecurityVerifier;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertThrows;

/**
 * An element with the Memento or Promise classification can outlive its anchor.  A lineage request can still read it once the
 * anchor has been purged, and the security check is given the anchor's identity, zones and ownership that are recorded in the
 * element's Anchors classification.  Any other element, or any other request, is refused because the anchor is missing.
 */
public class PurgedAnchorReadTest
{
    private static final String ANCHOR_GUID = "anchor";

    private final InstanceProperties zoneProperties = new InstanceProperties();

    private OMRSRepositoryHelper                  repositoryHelper;
    private OpenMetadataServerSecurityVerifier    securityVerifier;
    private OpenMetadataAPIGenericHandler<Object> handler;


    @BeforeMethod public void setUp() throws Exception
    {
        RepositoryHandler repositoryHandler = Mockito.mock(RepositoryHandler.class);

        repositoryHelper = Mockito.mock(OMRSRepositoryHelper.class);

        /*
         * The effective time makes these properties different from an empty set of properties.
         */
        zoneProperties.setEffectiveFromTime(new Date(1000));

        securityVerifier = Mockito.mock(OpenMetadataServerSecurityVerifier.class);

        /*
         * The anchor is not in the repository, so the read for it reports 404 (which code does not matter) and there is no deleted version.
         */
        Mockito.when(repositoryHandler.getEntityByGUID(any(), eq(ANCHOR_GUID), any(), any(), anyBoolean(), anyBoolean(), any(), any()))
               .thenThrow(new InvalidParameterException(GenericHandlersErrorCode.MULTIPLE_ENTITIES_FOUND.getMessageDefinition(), "test", "test", "guid"));
        Mockito.when(repositoryHelper.addStringArrayPropertyToInstance(any(), any(), eq(OpenMetadataProperty.ZONE_MEMBERSHIP.name), eq(List.of("secret")), any()))
               .thenReturn(zoneProperties);

        handler = new OpenMetadataAPIGenericHandler<>(null, Object.class, "testService", "testServer",
                                                      Mockito.mock(InvalidParameterHandler.class), repositoryHandler, repositoryHelper,
                                                      "localServerUser", securityVerifier, Mockito.mock(AuditLog.class));
    }


    /**
     * The security check uses the recorded zones.
     *
     * @throws Exception not expected
     */
    @Test public void testRecordedZonesAreChecked() throws Exception
    {
        for (OpenMetadataType type : List.of(OpenMetadataType.MEMENTO_CLASSIFICATION, OpenMetadataType.PROMISE_CLASSIFICATION))
        {
            EntityDetail member = this.getMember(type);

            this.validate(member, List.of("secret"), true);

            EntityDetail anchor = this.getCheckedAnchor(member);

            assertEquals(anchor.getGUID(), ANCHOR_GUID);
            assertEquals(anchor.getType().getTypeDefName(), OpenMetadataType.DATABASE.typeName);
            assertEquals(anchor.getClassifications().size(), 1);
            assertEquals(anchor.getClassifications().get(0).getName(), OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName);
            assertEquals(anchor.getClassifications().get(0).getProperties(), zoneProperties);
        }
    }


    /**
     * An anchor that was in no zone is still in no zone.
     *
     * @throws Exception not expected
     */
    @Test public void testNoZones() throws Exception
    {
        EntityDetail member = this.getMember(OpenMetadataType.MEMENTO_CLASSIFICATION);

        this.validate(member, null, true);

        assertNull(this.getCheckedAnchor(member).getClassifications());
    }


    /**
     * The recorded ownership is available to the security check, which treats an anchor without any as owned by everyone.
     *
     * @throws Exception not expected
     */
    @Test public void testRecordedOwnershipIsChecked() throws Exception
    {
        EntityDetail member = this.getMember(OpenMetadataType.MEMENTO_CLASSIFICATION);

        this.validate(member, List.of("secret"), new AnchorsOwnership("owner", null, null, List.of("owner")), true);

        List<Classification> classifications = this.getCheckedAnchor(member).getClassifications();

        assertEquals(classifications.size(), 2);
        assertEquals(classifications.get(1).getName(), OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName);
        Mockito.verify(repositoryHelper).addStringArrayPropertyToInstance(any(), any(), eq(OpenMetadataProperty.USER_IDS.name), eq(List.of("owner")), any());
    }


    /**
     * The fallback is only for mementos and promises that are read for lineage.
     */
    @Test public void testOtherReadsAreRefused()
    {
        assertThrows(InvalidParameterException.class, () -> this.validate(this.getMember(OpenMetadataType.MEMENTO_CLASSIFICATION), List.of("secret"), false));
        assertThrows(InvalidParameterException.class, () -> this.validate(this.getMember(OpenMetadataType.CONFIDENTIALITY_CLASSIFICATION), List.of("secret"), true));

        Mockito.verifyNoInteractions(securityVerifier);
    }


    private void validate(EntityDetail member,
                          List<String> zones,
                          boolean      forLineage) throws Exception
    {
        this.validate(member, zones, null, forLineage);
    }


    private void validate(EntityDetail     member,
                          List<String>     zones,
                          AnchorsOwnership ownership,
                          boolean          forLineage) throws Exception
    {
        OpenMetadataAPIAnchorHandler.AnchorIdentifiers anchorIdentifiers = new OpenMetadataAPIAnchorHandler.AnchorIdentifiers();

        anchorIdentifiers.anchorGUID     = ANCHOR_GUID;
        anchorIdentifiers.anchorTypeName = OpenMetadataType.DATABASE.typeName;
        anchorIdentifiers.zoneMembership = zones;
        anchorIdentifiers.ownership      = ownership;

        handler.validateAnchorGUID("testUser", member, anchorIdentifiers, true, false, false, forLineage, false, null, "test");
    }


    private EntityDetail getCheckedAnchor(EntityDetail member) throws Exception
    {
        ArgumentCaptor<EntityDetail> anchor = ArgumentCaptor.forClass(EntityDetail.class);

        Mockito.verify(securityVerifier).validateUserForAnchorMemberRead(eq("testUser"), anchor.capture(), eq(member), eq(true), any(), any(), any());

        return anchor.getValue();
    }


    private EntityDetail getMember(OpenMetadataType classificationType)
    {
        EntityDetail   member         = new EntityDetail();
        InstanceType   type           = new InstanceType();
        Classification classification = new Classification();

        type.setTypeDefName(OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName);
        classification.setName(classificationType.typeName);

        member.setGUID("member-" + classificationType.typeName);
        member.setType(type);
        member.setClassifications(List.of(classification));

        return member;
    }
}
