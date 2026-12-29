/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.commonservices.generichandlers;

import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;
import org.odpi.openmetadata.commonservices.ffdc.InvalidParameterHandler;
import org.odpi.openmetadata.commonservices.generichandlers.ffdc.GenericHandlersErrorCode;
import org.odpi.openmetadata.commonservices.repositoryhandler.RepositoryHandler;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.metadatasecurity.server.OpenMetadataServerSecurityVerifier;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.ArrayPropertyValue;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntitySummary;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstancePropertyValue;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.PrimitivePropertyValue;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.MatchCriteria;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.ClassificationCondition;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyCondition;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchClassifications;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;

/**
 * The zoneMembership property of the Anchors classification always holds the zones of the element's anchor.  An element's own
 * zones are in its ZoneMembership classification, and override them.  A query can then filter on the zones
 * without reaching across to the anchor.  It used to be set only when a member was created, so it went stale as
 * soon as the anchor's zones changed.
 */
public class AnchorsZoneMembershipTest
{
    private static final String ANCHOR = "anchor";
    private static final String PLAIN  = "member-without-zones";
    private static final String ZONED  = "member-with-own-zones";


    /**
     * Changing the anchor's zones updates its own Anchors classification and those of all its members, including
     * those with zones of their own.
     */
    @Test
    public void testAnchorZoneChangeReachesMembers()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity(ANCHOR, ANCHOR, List.of("old"), List.of("new"));
        repository.addEntity(PLAIN, ANCHOR, List.of("old"), null);
        repository.addEntity(ZONED, ANCHOR, List.of("own"), List.of("own"));

        OpenMetadataAPIAnchorHandler.AnchorsZoneCorrections corrections = repository.handler.synchronizeAnchorsZoneMembership(ANCHOR, "guid", "Referenceable", false, false, null, "test");

        assertEquals(corrections.getCorrected(), 3L);
        assertEquals(corrections.getFailed(), 0L);
        assertEquals(repository.anchorsZones.get(ANCHOR), List.of("new"));
        assertEquals(repository.anchorsZones.get(PLAIN), List.of("new"));
        assertEquals(repository.anchorsZones.get(ZONED), List.of("new"), "A member with its own zones should record its anchor's");
    }


    /**
     * A member that loses its own zones is governed by its anchor's zones again.
     */
    @Test
    public void testMemberLosingItsZonesTakesAnchorZones()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity(ANCHOR, ANCHOR, List.of("anchor-zone"), List.of("anchor-zone"));
        repository.addEntity(PLAIN, ANCHOR, List.of("its-old-zone"), null);

        repository.handler.synchronizeAnchorsZoneMembership(PLAIN, "guid", "Referenceable", false, false, null, "test");

        assertEquals(repository.anchorsZones.get(PLAIN), List.of("anchor-zone"));
        assertFalse(repository.anchorsZones.containsKey(ANCHOR), "The anchor was changed");
    }


    /**
     * An element created with an anchor that is itself anchored inherits the zones that govern that anchor.  The
     * anchor has no ZoneMembership classification of its own, so its zones are the ones in its Anchors
     * classification.  Only the ZoneMembership classification used to be read, so a database schema anchored to
     * a database that was anchored to its zoned server lost the server's zones.
     */
    @Test
    public void testEffectiveZonesOfAnAnchoredAnchor()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity(ANCHOR, ANCHOR, List.of("data-lake"), List.of("data-lake"));
        repository.addEntity(PLAIN, ANCHOR, List.of("data-lake"), null);
        repository.addEntity(ZONED, ANCHOR, List.of("own"), List.of("own"));
        repository.addEntity("no-zones", ANCHOR, null, null);

        assertEquals(repository.handler.getEffectiveZoneMembership(repository.entities.get(ANCHOR), "test"), List.of("data-lake"));
        assertEquals(repository.handler.getEffectiveZoneMembership(repository.entities.get(PLAIN), "test"), List.of("data-lake"));
        assertEquals(repository.handler.getEffectiveZoneMembership(repository.entities.get(ZONED), "test"), List.of("own"));
        assertNull(repository.handler.getEffectiveZoneMembership(repository.entities.get("no-zones"), "test"));

        repository.addEntity("anchor-losing-zones", "anchor-losing-zones", List.of("stale"), null);
        assertNull(repository.handler.getEffectiveZoneMembership(repository.entities.get("anchor-losing-zones"), "test"),
                   "An anchor's stale Anchors zones were used");
    }


    /**
     * A member regaining its anchor's zones, where the anchor is itself anchored, takes the zones that govern
     * that anchor.
     */
    @Test
    public void testMemberOfAnAnchoredAnchorTakesItsInheritedZones()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity(ANCHOR, ANCHOR, List.of("data-lake"), List.of("data-lake"));
        repository.addEntity("database", ANCHOR, List.of("data-lake"), null);
        repository.addEntity("schema", "database", List.of("its-old-zone"), null);

        repository.handler.synchronizeAnchorsZoneMembership("schema", "guid", "Referenceable", false, false, null, "test");

        assertEquals(repository.anchorsZones.get("schema"), List.of("data-lake"));
    }


    /**
     * A change to an anchor's zones reaches every level of nested anchoring.  The database is anchored to the
     * server, and its schema and column are anchored to the database, so they are corrected once the database's
     * zones have changed.  A member with zones of its own records the change, but its members take its own zones and so do not change.
     */
    @Test
    public void testZoneChangeCascadesThroughNestedAnchors()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity("server", "server", List.of("old"), List.of("new"));
        repository.addEntity("database", "server", List.of("old"), null);
        repository.addEntity("schema", "database", List.of("old"), null);
        repository.addEntity("column", "database", List.of("old"), null);
        repository.addEntity("zoned-database", "server", List.of("own"), List.of("own"));
        repository.addEntity("zoned-schema", "zoned-database", List.of("own"), null);

        OpenMetadataAPIAnchorHandler.AnchorsZoneCorrections corrections = repository.handler.synchronizeAnchorsZoneMembership("server", "guid", "Referenceable", false, false, null, "test");

        assertEquals(corrections.getCorrected(), 5L);
        assertEquals(corrections.getFailed(), 0L);
        assertEquals(repository.anchorsZones.get("server"), List.of("new"));
        assertEquals(repository.anchorsZones.get("database"), List.of("new"));
        assertEquals(repository.anchorsZones.get("schema"), List.of("new"), "The change did not reach the second level");
        assertEquals(repository.anchorsZones.get("column"), List.of("new"), "The change did not reach the second level");
        assertEquals(repository.anchorsZones.get("zoned-database"), List.of("new"), "A member with its own zones does not record its anchor's");
        assertFalse(repository.anchorsZones.containsKey("zoned-schema"), "A member of a member with its own zones was changed");
    }


    /**
     * A member whose zones are already right is not searched for members of its own: the walk costs one search
     * for each element that changes, not one for each element.
     */
    @Test
    public void testUnchangedMembersAreNotSearched()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity("server", "server", List.of("old"), List.of("new"));
        repository.addEntity("database", "server", List.of("new"), null);
        repository.addEntity("schema", "database", List.of("new"), null);

        OpenMetadataAPIAnchorHandler.AnchorsZoneCorrections corrections = repository.handler.synchronizeAnchorsZoneMembership("server", "guid", "Referenceable", false, false, null, "test");

        assertEquals(corrections.getCorrected(), 1L);
        assertEquals(repository.memberSearches.get("server"), Integer.valueOf(1));
        assertFalse(repository.memberSearches.containsKey("database"), "An unchanged member was searched");
    }


    /**
     * An anchored element that gains zones of its own passes them to its members; when it loses them again, it
     * and its members are governed by its anchor's zones once more.
     */
    @Test
    public void testAnchoredElementZoneChangeReachesItsMembers()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity("server", "server", List.of("data-lake"), List.of("data-lake"));
        repository.addEntity("database", "server", List.of("data-lake"), List.of("restricted"));
        repository.addEntity("schema", "database", List.of("data-lake"), null);

        repository.handler.synchronizeAnchorsZoneMembership("database", "guid", "Referenceable", false, false, null, "test");

        assertFalse(repository.anchorsZones.containsKey("database"), "The element's own zones do not change what it records about its anchor");
        assertEquals(repository.anchorsZones.get("schema"), List.of("restricted"));
        assertFalse(repository.anchorsZones.containsKey("server"), "The anchor was changed");

        repository.addEntity("database", "server", List.of("data-lake"), null);
        repository.addEntity("schema", "database", List.of("restricted"), null);
        repository.anchorsZones.clear();

        repository.handler.synchronizeAnchorsZoneMembership("database", "guid", "Referenceable", false, false, null, "test");

        assertFalse(repository.anchorsZones.containsKey("database"), "The element's own zones do not change what it records about its anchor");
        assertEquals(repository.anchorsZones.get("schema"), List.of("data-lake"));
    }


    /**
     * Anchors that point at each other do not send the walk round in a loop.
     */
    @Test
    public void testCascadeStopsOnAnchorLoop()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity("a", "b", List.of("old"), List.of("new"));
        repository.addEntity("b", "a", List.of("old"), null);

        OpenMetadataAPIAnchorHandler.AnchorsZoneCorrections corrections = repository.handler.synchronizeAnchorsZoneMembership("a", "guid", "Referenceable", false, false, null, "test");

        assertEquals(corrections.getFailed(), 0L);
        assertEquals(repository.anchorsZones.get("b"), List.of("new"));
        assertEquals(repository.memberSearches.get("a"), Integer.valueOf(1));
        assertEquals(repository.memberSearches.get("b"), Integer.valueOf(1));
    }


    /**
     * An anchor that loses its zones clears them from its members.
     */
    @Test
    public void testAnchorLosingItsZonesClearsMembers()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity(ANCHOR, ANCHOR, List.of("old"), null);
        repository.addEntity(PLAIN, ANCHOR, List.of("old"), null);

        repository.handler.synchronizeAnchorsZoneMembership(ANCHOR, "guid", "Referenceable", false, false, null, "test");

        assertNull(repository.anchorsZones.get(ANCHOR));
        assertNull(repository.anchorsZones.get(PLAIN));
        assertEquals(repository.anchorsZones.size(), 2);
    }


    /**
     * Checking the whole repository corrects every stale Anchors classification - on anchors and on members, with
     * and without zones of their own - leaves the correct ones alone, and reads each anchor once however many
     * members it has.
     */
    @Test
    public void testRepositorySweepCorrectsStaleClassifications() throws Exception
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity("anchor-a", "anchor-a", List.of("stale"), List.of("a"));
        repository.addEntity("a-stale-member", "anchor-a", List.of("old"), null);
        repository.addEntity("a-correct-member", "anchor-a", List.of("a"), null);
        repository.addEntity("a-member-with-own-zones", "anchor-a", List.of("m"), List.of("m"));
        repository.addEntity("anchor-b", "anchor-b", List.of("x"), null);
        repository.addEntity("b-member", "anchor-b", null, null);

        OpenMetadataAPIAnchorHandler.AnchorsZoneCorrections corrections = repository.handler.synchronizeAllAnchorsZoneMembership(false, false, null, "test");

        assertEquals(corrections.getCorrected(), 4L);
        assertEquals(corrections.getFailed(), 0L);
        assertEquals(repository.anchorsZones.get("anchor-a"), List.of("a"));
        assertEquals(repository.anchorsZones.get("a-stale-member"), List.of("a"));
        assertEquals(repository.anchorsZones.get("a-member-with-own-zones"), List.of("a"));
        assertTrue(repository.anchorsZones.containsKey("anchor-b"));
        assertNull(repository.anchorsZones.get("anchor-b"));
        assertFalse(repository.anchorsZones.containsKey("a-correct-member"), "A correct classification was rewritten");
        assertFalse(repository.anchorsZones.containsKey("b-member"), "A correct classification was rewritten");
        assertEquals(repository.retrievals.getOrDefault("anchor-a", 0), Integer.valueOf(1), "The anchor's zones were not remembered");
    }


    /**
     * Checking a repository whose Anchors classifications are all correct changes nothing.
     */
    @Test
    public void testRepositorySweepOfCorrectRepository() throws Exception
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity(ANCHOR, ANCHOR, List.of("z"), List.of("z"));
        repository.addEntity(PLAIN, ANCHOR, List.of("z"), null);
        repository.addEntity(ZONED, ANCHOR, List.of("z"), List.of("own"));

        assertEquals(repository.handler.synchronizeAllAnchorsZoneMembership(false, false, null, "test").getCorrected(), 0L);
        assertEquals(repository.handler.resynchronizeAnchorsZoneMembership("user", null, "guid", false, false, null, "test"), 0L);
        assertTrue(repository.anchorsZones.isEmpty());
    }


    /**
     * An element with no zones has zoneMembership unset in its Anchors classification.  One that holds an empty
     * list instead - which an archive can supply - would be hidden from every search by the zone filter, so the
     * sweep rewrites it, while leaving an unset value alone.
     */
    @Test
    public void testEmptyZoneListIsRewritten() throws Exception
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity("anchor-with-empty-list", "anchor-with-empty-list", List.of(), null);
        repository.addEntity("anchor-with-no-zones", "anchor-with-no-zones", null, null);

        assertTrue(AnchorsZoneMembership.holdsEmptyZoneList(AnchorsZoneMembership.getClassification(repository.entities.get("anchor-with-empty-list"),
                                                                                                    OpenMetadataType.ANCHORS_CLASSIFICATION.typeName)));
        assertFalse(AnchorsZoneMembership.holdsEmptyZoneList(AnchorsZoneMembership.getClassification(repository.entities.get("anchor-with-no-zones"),
                                                                                                     OpenMetadataType.ANCHORS_CLASSIFICATION.typeName)));

        OpenMetadataAPIAnchorHandler.AnchorsZoneCorrections corrections = repository.handler.synchronizeAllAnchorsZoneMembership(false, false, null, "test");

        assertEquals(corrections.getCorrected(), 1L);
        assertEquals(corrections.getFailed(), 0L);
        assertTrue(repository.anchorsZones.containsKey("anchor-with-empty-list"));
        assertNull(repository.anchorsZones.get("anchor-with-empty-list"), "The empty list should be rewritten as no zones");
        assertFalse(repository.anchorsZones.containsKey("anchor-with-no-zones"), "An unset zone list was rewritten");
    }


    /**
     * An update the repository refuses - for example because the cohort member that owns the classification is
     * not connected - is counted, the sweep carries on with the other elements, and the request then fails rather
     * than reporting that the zones are up to date.
     */
    @Test
    public void testRefusedCorrectionFailsTheRequest()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity("anchor-a", "anchor-a", List.of("stale"), List.of("a"));
        repository.addEntity("a-unreachable-member", "anchor-a", List.of("old"), null);
        repository.addEntity("a-stale-member", "anchor-a", List.of("old"), null);
        repository.refusedUpdates.add("a-unreachable-member");

        OpenMetadataAPIAnchorHandler.AnchorsZoneCorrections corrections;

        try
        {
            corrections = repository.handler.synchronizeAllAnchorsZoneMembership(false, false, null, "test");
        }
        catch (Exception error)
        {
            throw new AssertionError("The sweep stopped: " + error.getMessage(), error);
        }

        assertEquals(corrections.getCorrected(), 2L);
        assertEquals(corrections.getFailed(), 1L);
        assertEquals(repository.anchorsZones.get("a-stale-member"), List.of("a"), "The sweep stopped at the refused update");

        PropertyServerException error = expectThrows(PropertyServerException.class,
                                                     () -> repository.handler.resynchronizeAnchorsZoneMembership("user", null, "guid", false, false, null, "test"));

        assertTrue(error.getReportedErrorMessageId().equals("OMAG-GENERIC-HANDLERS-500-014"), error.getReportedErrorMessage());
    }


    /**
     * A new element given zones of its own carries them in its Anchors classification only if it is its own anchor.
     */
    @Test
    public void testNewElementWithOwnZones()
    {
        OMRSRepositoryHelper repositoryHelper = Mockito.mock(OMRSRepositoryHelper.class, FakeRepository::answerRepositoryHelper);

        Classification anchors        = FakeRepository.getClassification(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName, ANCHOR, List.of("anchor-zone"));
        Classification zoneMembership = FakeRepository.getClassification(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName, null, List.of("own"));

        assertSame(AnchorsZoneMembership.alignNewClassifications(List.of(anchors, zoneMembership), repositoryHelper, "test").get(0), anchors);

        Classification       selfAnchored = FakeRepository.getClassification(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName, null, null);
        List<Classification> aligned      = AnchorsZoneMembership.alignNewClassifications(List.of(selfAnchored, zoneMembership), repositoryHelper, "test");

        assertEquals(AnchorsZoneMembership.getZones(aligned.get(0), repositoryHelper, "test"), List.of("own"));
        assertNull(AnchorsZoneMembership.getZones(selfAnchored, repositoryHelper, "test"), "The caller's classification was changed");
    }


    /**
     * Changing the anchor's ownership updates every member, including one with zones or ownership of its own, because the
     * ownership in the Anchors classification is always the anchor's.
     */
    @Test
    public void testAnchorOwnershipChangeReachesMembers()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity(ANCHOR, ANCHOR, null, null);
        repository.addEntity(PLAIN, ANCHOR, null, null);
        repository.addEntity(ZONED, ANCHOR, List.of("own"), List.of("own"));
        repository.setOwner(ANCHOR, "new-owner");
        repository.setOwner(PLAIN, "member-owner");

        repository.handler.synchronizeAnchorsZoneMembership(ANCHOR, "guid", "Referenceable", false, false, null, "test");

        for (String guid : List.of(ANCHOR, PLAIN, ZONED))
        {
            assertEquals(repository.anchorsOwners.get(guid), "new-owner", guid);
        }

        assertNull(repository.anchorsZones.get(ZONED), "The anchor has no zones");
    }


    /**
     * A change of ownership passes down through nested anchoring until it reaches an element with its own ownership.  The
     * members of that element take its ownership, and are not changed.
     */
    @Test
    public void testOwnershipOfNestedAnchors()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity("server", "server", null, null);
        repository.addEntity("database", "server", null, null);
        repository.addEntity("schema", "database", null, null);
        repository.addEntity("owned-database", "server", List.of("own"), List.of("own"));
        repository.addEntity("owned-schema", "owned-database", null, null);
        repository.setOwner("server", "server-owner");
        repository.setOwner("owned-database", "database-owner");

        repository.handler.synchronizeAnchorsZoneMembership("server", "guid", "Referenceable", false, false, null, "test");

        assertEquals(repository.anchorsOwners.get("database"), "server-owner");
        assertEquals(repository.anchorsOwners.get("schema"), "server-owner");
        assertEquals(repository.anchorsOwners.get("owned-database"), "server-owner");
        assertFalse(repository.anchorsOwners.containsKey("owned-schema"));

        /*
         * The ownership of an element that is not its own anchor is only visible in its members.
         */
        repository.handler.synchronizeAnchorsZoneMembership("owned-database", "guid", "Referenceable", false, false, null, "test");

        assertEquals(repository.anchorsOwners.get("owned-schema"), "database-owner");
    }


    /**
     * Removing the anchor's ownership removes it from the members.
     */
    @Test
    public void testRemovedOwnership()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity(ANCHOR, ANCHOR, null, null);
        repository.addEntity(PLAIN, ANCHOR, null, null);
        repository.setRecordedOwner(ANCHOR, "old-owner");
        repository.setRecordedOwner(PLAIN, "old-owner");

        assertEquals(repository.handler.synchronizeAnchorsZoneMembership(ANCHOR, "guid", "Referenceable", false, false, null, "test").getCorrected(), 2L);
        assertNull(repository.anchorsOwners.get(ANCHOR));
        assertNull(repository.anchorsOwners.get(PLAIN));
    }


    /**
     * The repository sweep corrects ownership.  It keeps the values in a memento or promise whose anchor has been deleted,
     * since they can not be checked, but reports any other element whose anchor is missing.
     *
     * @throws Exception not expected
     */
    @Test
    public void testSweepWithOwnershipAndMissingAnchors() throws Exception
    {
        for (OpenMetadataType type : List.of(OpenMetadataType.MEMENTO_CLASSIFICATION, OpenMetadataType.PROMISE_CLASSIFICATION))
        {
            FakeRepository repository = new FakeRepository();

            repository.addEntity(ANCHOR, ANCHOR, null, null);
            repository.addEntity(PLAIN, ANCHOR, null, null);
            repository.setOwner(ANCHOR, "owner");
            repository.addEntity("kept", "purged", List.of("last-zone"), null);
            repository.setRecordedOwner("kept", "last-owner");
            repository.addClassification("kept", type.typeName);

            assertEquals(repository.handler.resynchronizeAnchorsZoneMembership("user", null, "guid", true, true, null, "test"), 2L);
            assertEquals(repository.anchorsOwners.get(PLAIN), "owner");
            assertFalse(repository.anchorsOwners.containsKey("kept"), "The last known values were changed");

            repository.addEntity("orphan", "purged", null, null);

            expectThrows(PropertyServerException.class, () -> repository.handler.resynchronizeAnchorsZoneMembership("user", null, "guid", true, true, null, "test"));
        }
    }


    /**
     * A new element that is its own anchor records its own ownership.  One that is anchored to another element keeps the
     * ownership of its anchor.
     */
    @Test
    public void testOwnershipOfNewElement()
    {
        OMRSRepositoryHelper repositoryHelper = Mockito.mock(OMRSRepositoryHelper.class, FakeRepository::answerRepositoryHelper);
        Classification       ownership        = FakeRepository.getOwnership("own-owner");
        Classification       selfAnchored     = FakeRepository.getClassification(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName, null, List.of("zone"));
        Classification       anchored         = FakeRepository.getClassification(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName, ANCHOR, null);

        anchored.setProperties(AnchorsOwnership.setOwnership(anchored.getProperties(), new AnchorsOwnership("anchor-owner", null, null, null), repositoryHelper, "test"));

        Classification aligned = AnchorsZoneMembership.alignNewClassifications(List.of(selfAnchored, ownership), repositoryHelper, "test").get(0);

        assertEquals(AnchorsOwnership.getOwnership(aligned, repositoryHelper, "test"), new AnchorsOwnership("own-owner", null, null, List.of("own-owner")));
        assertEquals(AnchorsZoneMembership.getZones(aligned, repositoryHelper, "test"), List.of("zone"));

        assertSame(AnchorsZoneMembership.alignNewClassifications(List.of(anchored, ownership), repositoryHelper, "test").get(0), anchored);
    }


    /**
     * Ownership without any userIds means that everyone is an owner, whereas no ownership means there are no owners.  They are
     * different in the Anchors classification of a new element.
     */
    @Test
    public void testOwnershipWithoutUserIdsIsRecorded()
    {
        OMRSRepositoryHelper repositoryHelper = Mockito.mock(OMRSRepositoryHelper.class, FakeRepository::answerRepositoryHelper);
        AnchorsOwnership     everyone         = new AnchorsOwnership(null, null, null, null);

        for (InstanceProperties ownershipProperties : new InstanceProperties[]{null, new InstanceProperties()})
        {
            Classification anchors   = FakeRepository.getClassification(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName, null, null);
            Classification ownership = FakeRepository.getClassification(OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName, null, null);

            ownership.setProperties(ownershipProperties);

            assertNull(AnchorsOwnership.getOwnership(anchors, repositoryHelper, "test"));
            assertEquals(AnchorsOwnership.getOwnership(ownership, repositoryHelper, "test"), everyone);

            Classification aligned = AnchorsZoneMembership.alignNewClassifications(List.of(anchors, ownership), repositoryHelper, "test").get(0);

            assertEquals(((ArrayPropertyValue)aligned.getProperties().getPropertyValue(OpenMetadataProperty.USER_IDS.name)).getArrayCount(), 0);
            assertEquals(AnchorsOwnership.getOwnership(aligned, repositoryHelper, "test"), everyone);

            /*
             * Removing the ownership removes the marker.
             */
            aligned.setProperties(AnchorsOwnership.setOwnership(aligned.getProperties(), null, repositoryHelper, "test"));
            assertNull(AnchorsOwnership.getOwnership(aligned, repositoryHelper, "test"));
        }
    }


    /**
     * An owner recorded without the empty list of userIds means the same as one with it, so it is not corrected.
     */
    @Test
    public void testOwnerWithoutUserIdsProperty()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity(ANCHOR, ANCHOR, null, null);
        repository.setOwner(ANCHOR, "owner");
        repository.setRecordedOwner(ANCHOR, "owner");

        for (Classification classification : repository.entities.get(ANCHOR).getClassifications())
        {
            classification.getProperties().setProperty(OpenMetadataProperty.USER_IDS.name, null);
        }

        assertEquals(repository.handler.synchronizeAnchorsZoneMembership(ANCHOR, "guid", "Referenceable", false, false, null, "test").getCorrected(), 0L);
    }


    /**
     * An element with ownership that does not list any userIds passes it on to its members.
     */
    @Test
    public void testOwnershipWithoutUserIdsReachesTheMembers()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity(ANCHOR, ANCHOR, null, null);
        repository.addEntity(PLAIN, ANCHOR, null, null);
        repository.addClassification(ANCHOR, OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName);

        assertEquals(repository.handler.synchronizeAnchorsZoneMembership(ANCHOR, "guid", "Referenceable", false, false, null, "test").getCorrected(), 2L);
    }


    /**
     * The zone filter leaves out elements governed by zones, none of them readable:
     * NONE of [Anchors where zoneMembership is set and NONE of (zoneMembership IN readable zones)].  The element's own
     * ZoneMembership classification is tested instead if it has one.
     */
    @Test
    public void testZoneFilterShape()
    {
        SearchClassifications filter = AnchorsZoneMembership.addReadableZonesFilter(null, List.of("z1", "z2"));

        assertEquals(filter.getMatchCriteria(), MatchCriteria.NONE);
        assertEquals(filter.getConditions().size(), 1);

        ClassificationCondition condition = filter.getConditions().get(0);

        assertEquals(condition.getName(), OpenMetadataType.ANCHORS_CLASSIFICATION.typeName);
        assertEquals(condition.getOverridingClassification(), OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName);
        assertEquals(condition.getMatchProperties().getMatchCriteria(), MatchCriteria.ALL);

        PropertyCondition hasZones = condition.getMatchProperties().getConditions().get(0);
        SearchProperties  noneIn   = condition.getMatchProperties().getConditions().get(1).getNestedConditions();

        assertEquals(hasZones.getOperator(), PropertyComparisonOperator.NOT_NULL);
        assertEquals(noneIn.getMatchCriteria(), MatchCriteria.NONE);
        assertEquals(noneIn.getConditions().get(0).getOperator(), PropertyComparisonOperator.IN);
        assertEquals(((ArrayPropertyValue)noneIn.getConditions().get(0).getValue()).getArrayCount(), 2);
    }


    /**
     * The filter joins a caller's NONE conditions, is not added to ALL or ANY conditions (which cannot be
     * combined with it), and is not added at all when the security connector cannot list the zones.
     */
    @Test
    public void testZoneFilterCombination()
    {
        ClassificationCondition callerCondition = new ClassificationCondition();

        callerCondition.setName(OpenMetadataType.MEMENTO_CLASSIFICATION.typeName);

        SearchClassifications callerNone = new SearchClassifications();

        callerNone.setConditions(List.of(callerCondition));
        callerNone.setMatchCriteria(MatchCriteria.NONE);

        SearchClassifications combined = AnchorsZoneMembership.addReadableZonesFilter(callerNone, List.of("z1"));

        assertEquals(combined.getConditions().size(), 2);
        assertSame(combined.getConditions().get(0), callerCondition);
        assertEquals(callerNone.getConditions().size(), 1, "The caller's conditions were changed");

        SearchClassifications callerAll = new SearchClassifications();

        callerAll.setConditions(List.of(callerCondition));
        callerAll.setMatchCriteria(MatchCriteria.ALL);

        assertSame(AnchorsZoneMembership.addReadableZonesFilter(callerAll, List.of("z1")), callerAll);
        assertSame(AnchorsZoneMembership.addReadableZonesFilter(callerAll, null), callerAll);
        assertNull(AnchorsZoneMembership.addReadableZonesFilter(null, null));
        assertTrue(AnchorsZoneMembership.addReadableZonesFilter(new SearchClassifications(), List.of("z1")).getConditions().size() == 1);
    }


    /**
     * Entities behind mocked repository handler and helper, answering by method name.
     */
    private static class FakeRepository
    {
        final Map<String, EntityDetail>  entities       = new LinkedHashMap<>();
        final Map<String, List<String>>  anchorsZones   = new HashMap<>();
        final Map<String, String>        anchorsOwners  = new HashMap<>();
        final Map<String, Integer>       retrievals     = new HashMap<>();
        final Map<String, Integer>       memberSearches = new HashMap<>();
        final Set<String>                refusedUpdates = new HashSet<>();

        final OpenMetadataAPIGenericHandler<Object> handler;

        FakeRepository()
        {
            RepositoryHandler       repositoryHandler       = Mockito.mock(RepositoryHandler.class, this::answerRepositoryHandler);
            OMRSRepositoryHelper    repositoryHelper        = Mockito.mock(OMRSRepositoryHelper.class, FakeRepository::answerRepositoryHelper);
            InvalidParameterHandler invalidParameterHandler = Mockito.mock(InvalidParameterHandler.class);

            Mockito.when(invalidParameterHandler.getMaxPagingSize()).thenReturn(100);

            handler = new OpenMetadataAPIGenericHandler<>(null,
                                                          Object.class,
                                                          "testService",
                                                          "testServer",
                                                          invalidParameterHandler,
                                                          repositoryHandler,
                                                          repositoryHelper,
                                                          "localServerUser",
                                                          Mockito.mock(OpenMetadataServerSecurityVerifier.class),
                                                          Mockito.mock(AuditLog.class));
        }


        /**
         * Add an entity with an Anchors classification carrying the supplied zones, and, if ownZones is not
         * null, a ZoneMembership classification.
         */
        void addEntity(String guid, String anchorGUID, List<String> anchorsZones, List<String> ownZones)
        {
            EntityDetail entity = new EntityDetail();
            InstanceType type   = new InstanceType();

            type.setTypeDefName("Referenceable");
            entity.setGUID(guid);
            entity.setType(type);

            List<Classification> classifications = new ArrayList<>();

            classifications.add(getClassification(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName, anchorGUID, anchorsZones));

            if (ownZones != null)
            {
                classifications.add(getClassification(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName, null, ownZones));
            }

            entity.setClassifications(classifications);
            entities.put(guid, entity);
        }


        /**
         * Give an entity an Ownership classification.
         */
        void setOwner(String guid, String owner)
        {
            List<Classification> classifications = new ArrayList<>(entities.get(guid).getClassifications());

            classifications.add(getOwnership(owner));
            entities.get(guid).setClassifications(classifications);
        }


        /**
         * Set the ownership in an entity's Anchors classification.
         */
        void setRecordedOwner(String guid, String owner)
        {
            List<Classification> classifications = new ArrayList<>(entities.get(guid).getClassifications());
            Classification       anchors         = new Classification(classifications.get(0));
            InstanceProperties   properties      = anchors.getProperties();
            InstanceProperties   ownership       = getOwnership(owner).getProperties();

            properties.setProperty(OpenMetadataProperty.OWNER.name, ownership.getPropertyValue(OpenMetadataProperty.OWNER.name));
            properties.setProperty(OpenMetadataProperty.USER_IDS.name, ownership.getPropertyValue(OpenMetadataProperty.USER_IDS.name));
            anchors.setProperties(properties);
            classifications.set(0, anchors);
            entities.get(guid).setClassifications(classifications);
        }


        /**
         * Give an entity a classification with no properties.
         */
        void addClassification(String guid, String name)
        {
            List<Classification> classifications = new ArrayList<>(entities.get(guid).getClassifications());

            classifications.add(getClassification(name, null, null));
            entities.get(guid).setClassifications(classifications);
        }


        static Classification getOwnership(String owner)
        {
            Classification         ownership  = getClassification(OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName, null, null);
            InstanceProperties     properties = new InstanceProperties();
            PrimitivePropertyValue ownerValue = new PrimitivePropertyValue();

            ownerValue.setPrimitiveValue(owner);
            properties.setProperty(OpenMetadataProperty.OWNER.name, ownerValue);
            properties.setProperty(OpenMetadataProperty.USER_IDS.name, getArray(List.of(owner)));
            ownership.setProperties(properties);

            return ownership;
        }


        static Classification getClassification(String name, String anchorGUID, List<String> zones)
        {
            Classification     classification = new Classification();
            InstanceProperties properties     = new InstanceProperties();

            if (anchorGUID != null)
            {
                PrimitivePropertyValue anchorGUIDValue = new PrimitivePropertyValue();

                anchorGUIDValue.setPrimitiveValue(anchorGUID);
                properties.setProperty(OpenMetadataProperty.ANCHOR_GUID.name, anchorGUIDValue);
            }

            if (zones != null)
            {
                properties.setProperty(OpenMetadataProperty.ZONE_MEMBERSHIP.name, getArray(zones));
            }

            classification.setName(name);
            classification.setProperties(properties);

            return classification;
        }


        static ArrayPropertyValue getArray(List<String> values)
        {
            ArrayPropertyValue arrayValue = new ArrayPropertyValue();
            InstanceProperties elements   = new InstanceProperties();

            for (int i = 0; i < values.size(); i++)
            {
                PrimitivePropertyValue element = new PrimitivePropertyValue();

                element.setPrimitiveValue(values.get(i));
                elements.setProperty(Integer.toString(i), element);
            }

            arrayValue.setArrayCount(values.size());
            arrayValue.setArrayValues(elements);

            return arrayValue;
        }


        private Object answerRepositoryHandler(InvocationOnMock invocation) throws Throwable
        {
            Object[] args = invocation.getArguments();

            switch (invocation.getMethod().getName())
            {
                case "getEntityByGUID":
                    retrievals.merge((String)args[1], 1, Integer::sum);

                    if ("purged".equals(args[1]))
                    {
                        throw new InvalidParameterException(GenericHandlersErrorCode.MULTIPLE_ENTITIES_FOUND.getMessageDefinition(), "test", "test", "guid");
                    }

                    return entities.get((String)args[1]);

                case "findEntities":
                    /*
                     * getAnchoredEntities searches for one anchorGUID, and gets the entities anchored to it; the
                     * repository sweep searches for any Anchors classification, and gets every entity.  All fit on
                     * the first page.
                     */
                    String anchorGUID = getSearchedAnchorGUID((SearchClassifications)args[5]);

                    if (anchorGUID == null)
                    {
                        return new ArrayList<>(entities.values());
                    }

                    memberSearches.merge(anchorGUID, 1, Integer::sum);

                    List<EntityDetail> members = new ArrayList<>();

                    for (EntityDetail entity : entities.values())
                    {
                        Classification anchors = AnchorsZoneMembership.getClassification(entity, OpenMetadataType.ANCHORS_CLASSIFICATION.typeName);
                        PrimitivePropertyValue value = (PrimitivePropertyValue)anchors.getProperties().getPropertyValue(OpenMetadataProperty.ANCHOR_GUID.name);

                        if ((value != null) && (anchorGUID.equals(value.getPrimitiveValue())))
                        {
                            members.add(entity);
                        }
                    }
                    return members;

                case "reclassifyEntity":
                    String             guid       = (String)args[3];
                    InstanceProperties properties = (InstanceProperties)args[9];

                    if (refusedUpdates.contains(guid))
                    {
                        throw new IllegalStateException("No home repository is connected for " + guid);
                    }

                    anchorsZones.put(guid, answerGetStringArray(OpenMetadataProperty.ZONE_MEMBERSHIP.name, properties));

                    PrimitivePropertyValue ownerValue = (PrimitivePropertyValue)properties.getPropertyValue(OpenMetadataProperty.OWNER.name);

                    anchorsOwners.put(guid, ownerValue == null ? null : ownerValue.getPrimitiveValue().toString());
                    return null;
            }

            if (List.class.isAssignableFrom(invocation.getMethod().getReturnType()))
            {
                return null;
            }

            return Mockito.RETURNS_DEFAULTS.answer(invocation);
        }


        /**
         * Return the anchorGUID a search for the members of an anchor is looking for, or null for any other search.
         */
        static String getSearchedAnchorGUID(SearchClassifications searchClassifications)
        {
            if ((searchClassifications != null) && (searchClassifications.getConditions() != null))
            {
                for (ClassificationCondition condition : searchClassifications.getConditions())
                {
                    if ((condition.getMatchProperties() != null) && (condition.getMatchProperties().getConditions() != null))
                    {
                        for (PropertyCondition propertyCondition : condition.getMatchProperties().getConditions())
                        {
                            if ((OpenMetadataProperty.ANCHOR_GUID.name.equals(propertyCondition.getProperty())) &&
                                    (propertyCondition.getOperator() == PropertyComparisonOperator.EQ) &&
                                    (propertyCondition.getValue() instanceof PrimitivePropertyValue value))
                            {
                                return value.getPrimitiveValue().toString();
                            }
                        }
                    }
                }
            }

            return null;
        }


        static List<String> answerGetStringArray(String propertyName, InstanceProperties properties)
        {
            if (properties != null)
            {
                InstancePropertyValue value = properties.getPropertyValue(propertyName);

                if (value instanceof ArrayPropertyValue arrayValue)
                {
                    List<String> results = new ArrayList<>();

                    for (int i = 0; i < arrayValue.getArrayCount(); i++)
                    {
                        results.add(((PrimitivePropertyValue)arrayValue.getArrayValues().getPropertyValue(Integer.toString(i))).getPrimitiveValue().toString());
                    }

                    return results;
                }
            }

            return null;
        }


        static Object answerRepositoryHelper(InvocationOnMock invocation) throws Throwable
        {
            Object[] args = invocation.getArguments();

            switch (invocation.getMethod().getName())
            {
                case "getStringProperty":
                    if (args[2] instanceof InstanceProperties properties)
                    {
                        InstancePropertyValue value = properties.getPropertyValue((String)args[1]);

                        if (value instanceof PrimitivePropertyValue primitiveValue)
                        {
                            return primitiveValue.getPrimitiveValue();
                        }
                    }
                    return null;

                case "getStringArrayProperty":
                    return answerGetStringArray((String)args[1], (InstanceProperties)args[2]);

                case "getClassificationFromEntity":
                    return AnchorsZoneMembership.getClassification((EntitySummary)args[1], (String)args[2]);

                case "addStringPropertyToInstance":
                    if (args[3] != null)
                    {
                        PrimitivePropertyValue stringValue = new PrimitivePropertyValue();

                        stringValue.setPrimitiveValue(args[3]);
                        ((InstanceProperties)args[1]).setProperty((String)args[2], stringValue);
                    }
                    return args[1];

                case "addStringArrayPropertyToInstance":
                    InstanceProperties properties = (args[1] == null) ? new InstanceProperties() : (InstanceProperties)args[1];

                    @SuppressWarnings("unchecked")
                    List<String> values = (List<String>)args[3];

                    if (values != null)
                    {
                        properties.setProperty((String)args[2], getArray(values));
                    }
                    return properties;
            }

            if (List.class.isAssignableFrom(invocation.getMethod().getReturnType()))
            {
                return null;
            }

            return Mockito.RETURNS_DEFAULTS.answer(invocation);
        }
    }
}
