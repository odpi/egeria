/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.anchorfvt;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.odpi.openmetadata.anchorfvt.AnchorFvtTestSupport.AnchoredGraph;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.search.DeleteOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementStatus;
import org.odpi.openmetadata.frameworks.openmetadata.search.MakeAnchorOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.MetadataSourceOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Deleting, archiving or purging an anchor takes its whole anchored graph - including elements anchored to one of
 * its members rather than to the anchor itself - and nothing that has an anchor of its own.  The members are found
 * by a query on the Anchors classification, so these tests also check that the query finds every member, however
 * many there are, on both repositories.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class AnchorDeleteFVT
{
    /**
     * A cascaded soft delete of the database schema takes every element of its graph, the endpoint anchored to
     * the connection included.  The glossary term is its own anchor and stays.
     *
     * @throws Exception problem talking to the server
     */
    @Test
    void cascadedDeleteOfAnchorTakesWholeGraph() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();
        AnchoredGraph     graph             = null;

        try
        {
            graph = AnchorFvtTestSupport.buildAnchoredGraph(openMetadataStore, "DeleteAnchor");

            openMetadataStore.deleteMetadataElementInStore(graph.guid(AnchoredGraph.DATABASE_SCHEMA),
                                                           AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.SOFT_DELETE, true));

            assertEquals(Set.of(AnchoredGraph.GLOSSARY_TERM),
                         AnchorFvtTestSupport.getActiveRoles(openMetadataStore, graph),
                         "Deleting the database schema should leave only the glossary term");
        }
        finally
        {
            AnchorFvtTestSupport.purgeGraph(openMetadataStore, graph);
        }
    }


    /**
     * Without cascade, a database schema that still has tables may not be deleted - and refusing must leave the
     * graph as it was.  The members are found and deleted by query before the anchor itself is checked, so a
     * check made only at that point finds the schema already emptied and lets the delete through.
     *
     * @throws Exception problem talking to the server
     */
    @ParameterizedTest
    @EnumSource(value = DeleteMethod.class, names = {"SOFT_DELETE", "ARCHIVE"})
    void nonCascadedDeleteOfNonEmptyDatabaseSchemaIsRefusedAndChangesNothing(DeleteMethod deleteMethod) throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();
        AnchoredGraph     graph             = null;

        try
        {
            final AnchoredGraph builtGraph = AnchorFvtTestSupport.buildAnchoredGraph(openMetadataStore, "RefuseDeleteAnchor");

            graph = builtGraph;

            assertThrows(Exception.class,
                         () -> openMetadataStore.deleteMetadataElementInStore(builtGraph.guid(AnchoredGraph.DATABASE_SCHEMA),
                                                                              AnchorFvtTestSupport.getDeleteOptions(deleteMethod, false)),
                         "Deleting a database schema with tables and no cascade should be refused");

            assertEquals(graph.roles(),
                         AnchorFvtTestSupport.getActiveRoles(openMetadataStore, graph),
                         "A refused delete should leave every element in place");
        }
        finally
        {
            AnchorFvtTestSupport.purgeGraph(openMetadataStore, graph);
        }
    }


    /**
     * Tables that have already been archived do not prevent their database schema from being deleted or archived without cascade.  They are
     * left as they are, and can still be retrieved for lineage.  The request is refused while there is still an active table, or if it
     * sets forLineage, since the archived tables are then visible to it.
     *
     * @param deleteMethod how the database schema is removed
     * @throws Exception problem talking to the server
     */
    @ParameterizedTest
    @EnumSource(value = DeleteMethod.class, names = {"SOFT_DELETE", "ARCHIVE"})
    void archivedTablesDoNotPreventRemovalOfDatabaseSchema(DeleteMethod deleteMethod) throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();
        AnchoredGraph     graph             = null;

        try
        {
            final AnchoredGraph builtGraph = AnchorFvtTestSupport.buildAnchoredGraph(openMetadataStore, "ArchiveTablesFirst");

            graph = builtGraph;

            final String databaseSchemaGUID = graph.guid(AnchoredGraph.DATABASE_SCHEMA);

            openMetadataStore.deleteMetadataElementInStore(graph.guid(AnchoredGraph.TABLE1), AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.ARCHIVE, false));

            assertThrows(InvalidParameterException.class,
                         () -> openMetadataStore.deleteMetadataElementInStore(databaseSchemaGUID, AnchorFvtTestSupport.getDeleteOptions(deleteMethod, false)),
                         "One of the tables is still active");

            openMetadataStore.deleteMetadataElementInStore(graph.guid(AnchoredGraph.TABLE2), AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.ARCHIVE, false));

            DeleteOptions lineageOptions = AnchorFvtTestSupport.getDeleteOptions(deleteMethod, false);

            lineageOptions.setForLineage(true);

            assertThrows(InvalidParameterException.class,
                         () -> openMetadataStore.deleteMetadataElementInStore(databaseSchemaGUID, lineageOptions),
                         "The archived tables are visible to a lineage request");

            assertTrue(AnchorFvtTestSupport.isActive(openMetadataStore, databaseSchemaGUID), "A refused request should change nothing");

            openMetadataStore.deleteMetadataElementInStore(databaseSchemaGUID, AnchorFvtTestSupport.getDeleteOptions(deleteMethod, false));

            assertEquals(Set.of(AnchoredGraph.GLOSSARY_TERM), AnchorFvtTestSupport.getActiveRoles(openMetadataStore, graph), "Only the glossary term should be active");

            assertTrue(AnchorFvtTestSupport.getRolesForLineage(openMetadataStore, graph).containsAll(Set.of(AnchoredGraph.TABLE1, AnchoredGraph.TABLE2)),
                       "The archived tables should still be available for lineage");
        }
        finally
        {
            AnchorFvtTestSupport.purgeGraph(openMetadataStore, graph);
        }
    }


    /**
     * Archiving the database schema archives every element of its graph - each one classified as a Memento and
     * renamed with the same "_archivedOn_" suffix, not just the anchor - and leaves the glossary term alone.
     *
     * @throws Exception problem talking to the server
     */
    @Test
    void archiveOfAnchorArchivesAndRenamesWholeGraph() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();
        AnchoredGraph     graph             = null;

        try
        {
            graph = AnchorFvtTestSupport.buildAnchoredGraph(openMetadataStore, "ArchiveAnchor");

            openMetadataStore.deleteMetadataElementInStore(graph.guid(AnchoredGraph.DATABASE_SCHEMA),
                                                           AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.ARCHIVE, true));

            Set<String> archived = AnchorFvtTestSupport.getRolesExcept(graph, Set.of(AnchoredGraph.GLOSSARY_TERM));

            assertEquals(Set.of(AnchoredGraph.GLOSSARY_TERM),
                         AnchorFvtTestSupport.getActiveRoles(openMetadataStore, graph),
                         "Archiving the database schema should leave only the glossary term active");

            AnchorFvtTestSupport.checkArchivedElements(openMetadataStore, graph, archived);
        }
        finally
        {
            AnchorFvtTestSupport.purgeGraph(openMetadataStore, graph);
        }
    }


    /**
     * A cascaded purge of the database schema removes every element of its graph for good - nothing is left even
     * to a search that includes deleted and archived elements - except the glossary term.
     *
     * @throws Exception problem talking to the server
     */
    @Test
    void cascadedPurgeOfAnchorRemovesWholeGraph() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();
        AnchoredGraph     graph             = null;

        try
        {
            graph = AnchorFvtTestSupport.buildAnchoredGraph(openMetadataStore, "PurgeAnchor");

            AnchorFvtTestSupport.purgeElementOrFail(openMetadataStore, graph.guid(AnchoredGraph.DATABASE_SCHEMA));

            assertEquals(Set.of(graph.qualifiedNames().get(AnchoredGraph.GLOSSARY_TERM)),
                         AnchorFvtTestSupport.findQualifiedNames(openMetadataStore,
                                                                 graph.marker(),
                                                                 List.of(ElementStatus.ACTIVE, ElementStatus.DELETED)),
                         "Purging the database schema should leave only the glossary term");
        }
        finally
        {
            AnchorFvtTestSupport.purgeGraph(openMetadataStore, graph);
        }
    }


    /**
     * The members of an anchor are found a page at a time.  A database schema with more tables than one page holds
     * is deleted completely - none of the tables beyond the first page is left behind, anchored to an element that
     * no longer exists.
     *
     * @throws Exception problem talking to the server
     */
    @Test
    void deleteOfAnchorWithMoreThanOnePageOfMembersTakesThemAll() throws Exception
    {
        final int tableCount = (AnchorFvtTestSupport.MAX_PAGE_SIZE * 3) / 2;

        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();
        AnchoredGraph     graph             = new AnchoredGraph(AnchorFvtTestSupport.QUALIFIED_NAME_PREFIX + "ManyMembers:" + UUID.randomUUID() + ":",
                                                                new LinkedHashMap<>(),
                                                                new LinkedHashMap<>());

        try
        {
            AnchorFvtTestSupport.create(openMetadataStore, graph, AnchoredGraph.DATABASE_SCHEMA, OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName,
                                        null, null, null, true);
            AnchorFvtTestSupport.create(openMetadataStore, graph, AnchoredGraph.SCHEMA_TYPE, OpenMetadataType.RELATIONAL_DB_SCHEMA_TYPE.typeName,
                                        AnchoredGraph.DATABASE_SCHEMA, AnchoredGraph.DATABASE_SCHEMA, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName, true);

            for (int table = 0; table < tableCount; table++)
            {
                AnchorFvtTestSupport.create(openMetadataStore, graph, "table" + table, OpenMetadataType.RELATIONAL_TABLE.typeName,
                                            AnchoredGraph.DATABASE_SCHEMA, AnchoredGraph.SCHEMA_TYPE, OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName, true);
            }

            openMetadataStore.deleteMetadataElementInStore(graph.guid(AnchoredGraph.DATABASE_SCHEMA),
                                                           AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.SOFT_DELETE, true));

            assertEquals(Set.of(),
                         AnchorFvtTestSupport.findQualifiedNames(openMetadataStore, graph.marker(), List.of(ElementStatus.ACTIVE)),
                         "Every one of the " + tableCount + " tables should have been deleted with the database schema");
        }
        finally
        {
            AnchorFvtTestSupport.purgeGraph(openMetadataStore, graph);
        }
    }


    /**
     * A cascaded delete of a host takes the platforms deployed on it.  The cascade used to delete the host itself
     * a second time instead - recursing until the server's stack ran out - and never reached the platform.
     *
     * @throws Exception problem talking to the server
     */
    @Test
    void cascadedDeleteOfInfrastructureTakesDeployedElements() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();
        AnchoredGraph     graph             = new AnchoredGraph(AnchorFvtTestSupport.QUALIFIED_NAME_PREFIX + "Infrastructure:" + UUID.randomUUID() + ":",
                                                                new LinkedHashMap<>(),
                                                                new LinkedHashMap<>());

        try
        {
            AnchorFvtTestSupport.create(openMetadataStore, graph, "host", OpenMetadataType.HOST.typeName,
                                        null, null, null, true);
            AnchorFvtTestSupport.create(openMetadataStore, graph, "platform", OpenMetadataType.SOFTWARE_SERVER_PLATFORM.typeName,
                                        null, "host", OpenMetadataType.DEPLOYED_ON_RELATIONSHIP.typeName, false);

            openMetadataStore.deleteMetadataElementInStore(graph.guid("host"),
                                                           AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.SOFT_DELETE, true));

            assertEquals(Set.of(),
                         AnchorFvtTestSupport.getActiveRoles(openMetadataStore, graph),
                         "Deleting the host should take the platform deployed on it");
        }
        finally
        {
            for (String guid : graph.guids().values())
            {
                AnchorFvtTestSupport.purgeElement(openMetadataStore, guid);
            }
        }
    }


    /**
     * A collection's members go with it on a cascaded delete, whatever they are anchored to - the members of a
     * collection are part of it by design.  Without cascade, a collection with members may not be deleted.
     *
     * @throws Exception problem talking to the server
     */
    @Test
    void collectionMembersGoOnlyWithCascadedDelete() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();
        AnchoredGraph     graph             = new AnchoredGraph(AnchorFvtTestSupport.QUALIFIED_NAME_PREFIX + "Collection:" + UUID.randomUUID() + ":",
                                                                new LinkedHashMap<>(),
                                                                new LinkedHashMap<>());

        try
        {
            AnchorFvtTestSupport.create(openMetadataStore, graph, "collection", OpenMetadataType.COLLECTION.typeName,
                                        null, null, null, true);
            AnchorFvtTestSupport.create(openMetadataStore, graph, "member", OpenMetadataType.COLLECTION.typeName,
                                        null, "collection", OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName, true);

            assertThrows(Exception.class,
                         () -> openMetadataStore.deleteMetadataElementInStore(graph.guid("collection"),
                                                                              AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.SOFT_DELETE, false)),
                         "Deleting a collection with members and no cascade should be refused");

            assertEquals(Set.of("collection", "member"),
                         AnchorFvtTestSupport.getActiveRoles(openMetadataStore, graph),
                         "A refused delete should leave the collection and its member in place");

            openMetadataStore.deleteMetadataElementInStore(graph.guid("collection"),
                                                           AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.SOFT_DELETE, true));

            assertTrue(AnchorFvtTestSupport.getActiveRoles(openMetadataStore, graph).isEmpty(),
                       "A cascaded delete of the collection should take its member");
        }
        finally
        {
            for (String guid : graph.guids().values())
            {
                AnchorFvtTestSupport.purgeElement(openMetadataStore, guid);
            }
        }
    }


    /**
     * A cascaded archive takes the members of a collection, and the elements anchored to them, in the same way as a cascaded delete.
     * Without cascade, the archive is refused and nothing changes.  Restoring the collection restores everything that was archived with it.
     *
     * @throws Exception problem talking to the server
     */
    @Test
    void collectionMembersAreArchivedWithCascade() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();
        AnchoredGraph     graph             = this.buildNestedCollections(openMetadataStore, "ArchiveNested");

        try
        {
            assertThrows(InvalidParameterException.class,
                         () -> openMetadataStore.deleteMetadataElementInStore(graph.guid("collection"), AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.ARCHIVE, false)),
                         "Archiving a collection with members and no cascade should be refused");

            assertEquals(graph.guids().keySet(), AnchorFvtTestSupport.getActiveRoles(openMetadataStore, graph), "A refused archive should change nothing");

            openMetadataStore.deleteMetadataElementInStore(graph.guid("collection"), AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.ARCHIVE, true));

            assertEquals(Set.of(), AnchorFvtTestSupport.getActiveRoles(openMetadataStore, graph), "A cascaded archive should take everything");
            assertEquals(graph.guids().keySet(), AnchorFvtTestSupport.getRolesForLineage(openMetadataStore, graph), "Archived elements are available for lineage");

            openMetadataStore.restoreMetadataElementInStore(graph.guid("collection"), new MetadataSourceOptions());

            assertEquals(graph.guids().keySet(), AnchorFvtTestSupport.getActiveRoles(openMetadataStore, graph), "Everything should be restored");
        }
        finally
        {
            for (String guid : graph.guids().values())
            {
                AnchorFvtTestSupport.purgeElement(openMetadataStore, guid);
            }
        }
    }


    /**
     * A cascaded purge takes the members of a collection, and the elements anchored to them, whether they are active or have already been
     * deleted along with the collection.
     *
     * @param deleteFirst should the elements be soft-deleted before the purge?
     * @throws Exception problem talking to the server
     */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void collectionMembersArePurgedWithCascade(boolean deleteFirst) throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();
        AnchoredGraph     graph             = this.buildNestedCollections(openMetadataStore, "PurgeNested");

        try
        {
            if (deleteFirst)
            {
                openMetadataStore.deleteMetadataElementInStore(graph.guid("collection"), AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.SOFT_DELETE, true));
            }

            openMetadataStore.deleteMetadataElementInStore(graph.guid("collection"), AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.PURGE, true));

            for (String role : graph.guids().keySet())
            {
                assertThrows(Exception.class, () -> openMetadataStore.restoreMetadataElementInStore(graph.guid(role), new MetadataSourceOptions()), "Nothing should be left of " + role);
            }
        }
        finally
        {
            for (String guid : graph.guids().values())
            {
                AnchorFvtTestSupport.purgeElement(openMetadataStore, guid);
            }
        }
    }


    /**
     * Without cascade, a request is refused if one of the anchored elements that it covers has a nested element that it does not cover, and
     * nothing changes.  A nested element that the request does cover does not prevent it.
     *
     * @param deleteMethod soft delete or archive
     * @throws Exception problem talking to the server
     */
    @ParameterizedTest
    @EnumSource(value = DeleteMethod.class, names = {"SOFT_DELETE", "ARCHIVE"})
    void nestedElementsOfMembersAreChecked(DeleteMethod deleteMethod) throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();
        AnchoredGraph     graph             = new AnchoredGraph(AnchorFvtTestSupport.QUALIFIED_NAME_PREFIX + "NestedInMember:" + UUID.randomUUID() + ":",
                                                                new LinkedHashMap<>(),
                                                                new LinkedHashMap<>());

        try
        {
            String membership = OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName;

            AnchorFvtTestSupport.create(openMetadataStore, graph, "anchor", OpenMetadataType.COLLECTION.typeName, null, null, null, true);
            AnchorFvtTestSupport.create(openMetadataStore, graph, "first", OpenMetadataType.COLLECTION.typeName, "anchor", null, null, false);
            AnchorFvtTestSupport.create(openMetadataStore, graph, "second", OpenMetadataType.COLLECTION.typeName, "anchor", null, null, false);
            AnchorFvtTestSupport.create(openMetadataStore, graph, "outside", OpenMetadataType.COLLECTION.typeName, null, null, null, true);

            openMetadataStore.createRelatedElementsInStore(membership, graph.guid("first"), graph.guid("second"), new MakeAnchorOptions(), null);

            String outsideLink = openMetadataStore.createRelatedElementsInStore(membership, graph.guid("second"), graph.guid("outside"), new MakeAnchorOptions(), null);

            assertThrows(InvalidParameterException.class,
                         () -> openMetadataStore.deleteMetadataElementInStore(graph.guid("anchor"), AnchorFvtTestSupport.getDeleteOptions(deleteMethod, false)),
                         "A member has a nested element that is not covered by the request");

            assertEquals(graph.guids().keySet(), AnchorFvtTestSupport.getActiveRoles(openMetadataStore, graph), "A refused request should change nothing");

            openMetadataStore.deleteRelationshipInStore(outsideLink, AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.SOFT_DELETE, false));
            openMetadataStore.deleteMetadataElementInStore(graph.guid("anchor"), AnchorFvtTestSupport.getDeleteOptions(deleteMethod, false));

            assertEquals(Set.of("outside"), AnchorFvtTestSupport.getActiveRoles(openMetadataStore, graph), "The members that are nested in each other should go with their anchor");
        }
        finally
        {
            for (String guid : graph.guids().values())
            {
                AnchorFvtTestSupport.purgeElement(openMetadataStore, guid);
            }
        }
    }


    /**
     * An element does not need to be linked to its anchor to be archived with it.
     *
     * @throws Exception problem talking to the server
     */
    @Test
    void unlinkedMembersAreArchivedWithTheirAnchor() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();
        AnchoredGraph     graph             = new AnchoredGraph(AnchorFvtTestSupport.QUALIFIED_NAME_PREFIX + "Unlinked:" + UUID.randomUUID() + ":",
                                                                new LinkedHashMap<>(),
                                                                new LinkedHashMap<>());

        try
        {
            AnchorFvtTestSupport.create(openMetadataStore, graph, "anchor", OpenMetadataType.COLLECTION.typeName, null, null, null, true);
            AnchorFvtTestSupport.create(openMetadataStore, graph, "unlinked", OpenMetadataType.COLLECTION.typeName, "anchor", null, null, false);
            AnchorFvtTestSupport.create(openMetadataStore, graph, "indirect", OpenMetadataType.COLLECTION.typeName, "unlinked", null, null, false);

            openMetadataStore.deleteMetadataElementInStore(graph.guid("anchor"), AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.ARCHIVE, false));

            assertEquals(Set.of(), AnchorFvtTestSupport.getActiveRoles(openMetadataStore, graph), "The members should be archived with their anchor");
        }
        finally
        {
            for (String guid : graph.guids().values())
            {
                AnchorFvtTestSupport.purgeElement(openMetadataStore, guid);
            }
        }
    }


    /**
     * Build a collection with a member that has a member of its own, and an element anchored to that.
     */
    private AnchoredGraph buildNestedCollections(OpenMetadataStore openMetadataStore,
                                                 String            tag) throws Exception
    {
        AnchoredGraph graph      = new AnchoredGraph(AnchorFvtTestSupport.QUALIFIED_NAME_PREFIX + tag + ":" + UUID.randomUUID() + ":",
                                                     new LinkedHashMap<>(),
                                                     new LinkedHashMap<>());
        String        membership = OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName;

        AnchorFvtTestSupport.create(openMetadataStore, graph, "collection", OpenMetadataType.COLLECTION.typeName, null, null, null, true);
        AnchorFvtTestSupport.create(openMetadataStore, graph, "member", OpenMetadataType.COLLECTION.typeName, null, "collection", membership, true);
        AnchorFvtTestSupport.create(openMetadataStore, graph, "nested", OpenMetadataType.COLLECTION.typeName, null, "member", membership, true);
        AnchorFvtTestSupport.create(openMetadataStore, graph, "anchored", OpenMetadataType.COMMENT.typeName, "nested", "nested", OpenMetadataType.ATTACHED_COMMENT_RELATIONSHIP.typeName, true);

        return graph;
    }


    /**
     * An anchored element with the Memento or Promise classification is only visible to lineage requests, so the delete of
     * its anchor takes it only if forLineage is set.  Otherwise, it is kept, without its links to the elements that have
     * gone, and lineage requests can still read it.  The glossary term is not anchored to the graph.  Having the same
     * classification does not make it part of the delete, nor does it prevent the delete.
     *
     * @param classificationName Memento or Promise
     * @throws Exception problem talking to the server
     */
    @ParameterizedTest
    @ValueSource(strings = {"Memento", "Promise"})
    void anchoredMementoOrPromiseGoesOnlyForLineage(String classificationName) throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        for (boolean forLineage : new boolean[]{false, true})
        {
            AnchoredGraph graph = null;

            try
            {
                graph = AnchorFvtTestSupport.buildAnchoredGraph(openMetadataStore, classificationName + forLineage);

                for (String role : List.of(AnchoredGraph.TABLE2, AnchoredGraph.COLUMN1A, AnchoredGraph.GLOSSARY_TERM))
                {
                    openMetadataStore.classifyMetadataElementInStore(graph.guid(role), classificationName, new MetadataSourceOptions(), null);
                }

                DeleteOptions deleteOptions = AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.SOFT_DELETE, true);

                deleteOptions.setForLineage(forLineage);

                openMetadataStore.deleteMetadataElementInStore(graph.guid(AnchoredGraph.DATABASE_SCHEMA), deleteOptions);

                assertEquals(forLineage ? Set.of(AnchoredGraph.GLOSSARY_TERM)
                                        : Set.of(AnchoredGraph.GLOSSARY_TERM, AnchoredGraph.TABLE2, AnchoredGraph.COLUMN1A),
                             AnchorFvtTestSupport.getRolesForLineage(openMetadataStore, graph),
                             "Wrong elements left by a delete with forLineage=" + forLineage);
                assertEquals(Set.of(), AnchorFvtTestSupport.getActiveRoles(openMetadataStore, graph));

                if (! forLineage)
                {
                    /*
                     * The kept elements can still be retrieved and found once their anchor has been purged.
                     */
                    openMetadataStore.deleteMetadataElementInStore(graph.guid(AnchoredGraph.DATABASE_SCHEMA),
                                                                   AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.PURGE, true));

                    Set<String> keptRoles = Set.of(AnchoredGraph.GLOSSARY_TERM, AnchoredGraph.TABLE2, AnchoredGraph.COLUMN1A);

                    assertEquals(keptRoles,
                                 AnchorFvtTestSupport.getRolesForLineage(openMetadataStore, graph),
                                 "Wrong elements can be retrieved after the anchor has been purged");
                    assertEquals(keptRoles.size(),
                                 AnchorFvtTestSupport.findElements(openMetadataStore, graph.marker(), List.of(ElementStatus.ACTIVE)).size(),
                                 "Wrong number of elements found after the anchor has been purged");
                }
            }
            finally
            {
                if (graph != null)
                {
                    for (String role : List.of(AnchoredGraph.TABLE2, AnchoredGraph.COLUMN1A))
                    {
                        AnchorFvtTestSupport.purgeElement(openMetadataStore, graph.guid(role));
                    }
                }

                AnchorFvtTestSupport.purgeGraph(openMetadataStore, graph);
            }
        }
    }


    /**
     * The same rule applies to the elements nested in the deleted element, such as the members of a collection, which
     * have their own anchors.
     *
     * @param classificationName Memento or Promise
     * @throws Exception problem talking to the server
     */
    @ParameterizedTest
    @ValueSource(strings = {"Memento", "Promise"})
    void nestedMementoOrPromiseGoesOnlyForLineage(String classificationName) throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        for (boolean forLineage : new boolean[]{false, true})
        {
            AnchoredGraph graph = new AnchoredGraph(AnchorFvtTestSupport.QUALIFIED_NAME_PREFIX + classificationName + "Member:" + UUID.randomUUID() + ":",
                                                    new LinkedHashMap<>(),
                                                    new LinkedHashMap<>());

            try
            {
                AnchorFvtTestSupport.create(openMetadataStore, graph, "collection", OpenMetadataType.COLLECTION.typeName,
                                            null, null, null, true);
                AnchorFvtTestSupport.create(openMetadataStore, graph, "live", OpenMetadataType.COLLECTION.typeName,
                                            null, "collection", OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName, true);
                AnchorFvtTestSupport.create(openMetadataStore, graph, "hidden", OpenMetadataType.COLLECTION.typeName,
                                            null, "collection", OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName, true);

                openMetadataStore.classifyMetadataElementInStore(graph.guid("hidden"), classificationName, new MetadataSourceOptions(), null);

                DeleteOptions deleteOptions = AnchorFvtTestSupport.getDeleteOptions(DeleteMethod.SOFT_DELETE, true);

                deleteOptions.setForLineage(forLineage);

                openMetadataStore.deleteMetadataElementInStore(graph.guid("collection"), deleteOptions);

                assertEquals(forLineage ? Set.of() : Set.of("hidden"),
                             AnchorFvtTestSupport.getRolesForLineage(openMetadataStore, graph),
                             "Wrong elements left by a delete with forLineage=" + forLineage);
            }
            finally
            {
                for (String guid : graph.guids().values())
                {
                    AnchorFvtTestSupport.purgeElement(openMetadataStore, guid);
                }
            }
        }
    }
}
