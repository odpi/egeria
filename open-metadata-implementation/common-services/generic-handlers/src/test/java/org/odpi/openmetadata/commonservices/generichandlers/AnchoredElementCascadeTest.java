/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.commonservices.generichandlers;

import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;
import org.odpi.openmetadata.commonservices.ffdc.InvalidParameterHandler;
import org.odpi.openmetadata.commonservices.repositoryhandler.RepositoryHandler;
import org.odpi.openmetadata.commonservices.repositoryhandler.RepositoryHandlerErrorCode;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.metadatasecurity.server.OpenMetadataServerSecurityVerifier;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityProxy;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntitySummary;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstancePropertyValue;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.PrimitivePropertyValue;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Relationship;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertThrows;
import static org.testng.Assert.assertTrue;

/**
 * Deleting or archiving an element that is anchored to another element takes that element and what lies downstream
 * of it (at end 2 of its relationships) - never its siblings, and never its anchor.  The Anchors classification names
 * the root of the graph, so siblings, descendants and the anchor itself all carry the same anchorGUID and only the
 * direction of the relationships tells them apart.  Archiving used to walk both directions and so took the whole
 * graph, anchor included; deleting stopped at the element itself and left its descendants behind.  Only
 * relationships whose purpose is STRUCTURAL or ATTACHMENT are followed: the element at end 2 of any other
 * relationship is independent of the element being deleted, even when it shares the anchor.
 * <br><br>
 * Unlabelled links below are AttributeForSchema (STRUCTURAL).
 * <br><br>
 * The graph used throughout:
 * <pre>
 *   A (anchor) --&gt; B --&gt; C --&gt; D        B, C, D, S anchored to A
 *   A --&gt; S --&gt; B                       S links to B: S is upstream of B
 *   B --&gt; A                             B links back to the anchor: A is at end 2 but is still the anchor
 *   B --&gt; X                             X is its own anchor
 *   A --&gt; F, B --ForeignKey--&gt; F         F is at end 2 of B, but ForeignKey is an ASSOCIATION
 *   A --&gt; G, B --NotificationSubscriber--&gt; G   G is at end 2 of B, but NotificationSubscriber is an ACTION
 *   E --&gt; B                             E is anchored to B itself, so belongs to B wherever it is linked
 * </pre>
 * An element at end 2 of several parent-child relationships stays while any parent outside the delete or archive
 * still links to it - see the shared-child graph further down.
 */
public class AnchoredElementCascadeTest
{
    private static final String ELEMENT_TYPE = "TestElement";
    private static final String LINK_TYPE    = OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName;
    private static final String USER         = "testUser";


    @Test
    public void testDeletingAnchoredElementTakesOnlyDownstreamElements() throws Exception
    {
        FakeRepository repository = this.getAnchoredGraph();

        repository.handler.deleteBeanInRepository(USER, null, null, "B", "guid", null, ELEMENT_TYPE, false, false, null, null, false, false, null, "test");

        assertEquals(repository.deletedEntities, Set.of("B", "C", "D", "E"));
    }


    @Test
    public void testArchivingAnchoredElementTakesOnlyDownstreamElements() throws Exception
    {
        FakeRepository repository = this.getAnchoredGraph();

        repository.handler.archiveBeanInRepository(USER, null, null, "B", "guid", ELEMENT_TYPE, null, false, false, false, false, null, "test");

        assertEquals(repository.archivedEntities, Set.of("B", "C", "D", "E"));
    }


    @Test
    public void testDeletingAnchorTakesWholeAnchoredGraph() throws Exception
    {
        FakeRepository repository = this.getAnchoredGraph();

        repository.handler.deleteBeanInRepository(USER, null, null, "A", "guid", null, ELEMENT_TYPE, false, false, null, null, false, false, null, "test");

        assertEquals(repository.deletedEntities, Set.of("A", "B", "C", "D", "E", "F", "G", "S"));
    }


    @Test
    public void testArchivingAnchorTakesWholeAnchoredGraph() throws Exception
    {
        FakeRepository repository = this.getAnchoredGraph();

        repository.handler.archiveBeanInRepository(USER, null, null, "A", "guid", ELEMENT_TYPE, null, false, false, false, false, null, "test");

        assertEquals(repository.archivedEntities, Set.of("A", "B", "C", "D", "E", "F", "G", "S"));
    }


    /**
     * The deployed element is at end 1 of DeployedOn.  The cascade used to delete end 2 - the infrastructure that
     * was itself being deleted - which recursed until the stack ran out, and the deployed element was never reached.
     *
     * @throws Exception unexpected
     */
    @Test
    public void testCascadedDeleteOfInfrastructureDeletesDeployedElements() throws Exception
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity("H", OpenMetadataType.IT_INFRASTRUCTURE.typeName, "H");
        repository.addEntity("E", ELEMENT_TYPE, "E");
        repository.addRelationship("E", "H", OpenMetadataType.DEPLOYED_ON_RELATIONSHIP.typeName);

        repository.handler.deleteBeanInRepository(USER, null, null, "H", "guid", null, OpenMetadataType.IT_INFRASTRUCTURE.typeName, true, false, null, null, false, false, null, "test");

        assertEquals(repository.deletedEntities, Set.of("E", "H"));
    }


    /**
     * An element with no Anchors classification is the anchor of its own graph.  Its delete used to reach the
     * branch for anchored members and dereference the missing anchor.
     *
     * @throws Exception unexpected
     */
    @Test
    public void testDeletingUnanchoredElement() throws Exception
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity("U", ELEMENT_TYPE, null);
        repository.addEntity("M", ELEMENT_TYPE, "U");
        repository.addRelationship("U", "M", LINK_TYPE);

        repository.handler.deleteBeanInRepository(USER, null, null, "U", "guid", null, ELEMENT_TYPE, false, false, null, null, false, false, null, "test");

        assertEquals(repository.deletedEntities, Set.of("M", "U"));
    }


    /*
     * A child shared by several parents.  T is at end 2 of both P1 and P2, as a schema type is when several
     * attributes link to it.  Q links to T through ForeignKey, an ASSOCIATION, which does not hold T in the graph.
     *
     *   A (anchor) --> L --> P1 --> T        L, P1, P2, T, Q anchored to A
     *                  L --> P2 --> T
     *   A --> Q --ForeignKey--> T
     */


    @Test
    public void testDeletingOneParentLeavesSharedChild() throws Exception
    {
        FakeRepository repository = this.getSharedChildGraph();

        repository.handler.deleteBeanInRepository(USER, null, null, "P1", "guid", null, ELEMENT_TYPE, false, false, null, null, false, false, null, "test");

        assertEquals(repository.deletedEntities, Set.of("P1"));
    }


    @Test
    public void testDeletingLastParentTakesSharedChild() throws Exception
    {
        FakeRepository repository = this.getSharedChildGraph();

        repository.handler.deleteBeanInRepository(USER, null, null, "P1", "guid", null, ELEMENT_TYPE, false, false, null, null, false, false, null, "test");
        repository.handler.deleteBeanInRepository(USER, null, null, "P2", "guid", null, ELEMENT_TYPE, false, false, null, null, false, false, null, "test");

        assertEquals(repository.deletedEntities, Set.of("P1", "P2", "T"));
    }


    @Test
    public void testArchivingOneParentLeavesSharedChild() throws Exception
    {
        FakeRepository repository = this.getSharedChildGraph();

        repository.handler.archiveBeanInRepository(USER, null, null, "P1", "guid", ELEMENT_TYPE, null, false, false, false, false, null, "test");

        assertEquals(repository.archivedEntities, Set.of("P1"));
    }


    @Test
    public void testDeletingAllParentsTogetherTakesSharedChild() throws Exception
    {
        FakeRepository repository = this.getSharedChildGraph();

        repository.handler.deleteBeanInRepository(USER, null, null, "L", "guid", null, ELEMENT_TYPE, false, false, null, null, false, false, null, "test");

        assertEquals(repository.deletedEntities, Set.of("L", "P1", "P2", "T"));
    }


    @Test
    public void testArchivingAllParentsTogetherTakesSharedChild() throws Exception
    {
        FakeRepository repository = this.getSharedChildGraph();

        repository.handler.archiveBeanInRepository(USER, null, null, "L", "guid", ELEMENT_TYPE, null, false, false, false, false, null, "test");

        assertEquals(repository.archivedEntities, Set.of("L", "P1", "P2", "T"));
    }


    @Test
    public void testDeletingAnchorTakesSharedChild() throws Exception
    {
        FakeRepository repository = this.getSharedChildGraph();

        repository.handler.deleteBeanInRepository(USER, null, null, "A", "guid", null, ELEMENT_TYPE, false, false, null, null, false, false, null, "test");

        assertEquals(repository.deletedEntities, Set.of("A", "L", "P1", "P2", "T", "Q"));
    }


    /**
     * The classifications that make an element visible only to lineage requests.
     *
     * @return classification names
     */
    @DataProvider(name = "lineageOnlyClassifications")
    public Object[][] getLineageOnlyClassifications()
    {
        return new Object[][]{{OpenMetadataType.MEMENTO_CLASSIFICATION.typeName}, {OpenMetadataType.PROMISE_CLASSIFICATION.typeName}};
    }


    /**
     * A memento or promise that is anchored to the deleted element is kept unless the request is for lineage.  What is
     * anchored to the deleted element goes, and the kept element (F) loses its links to it.
     *
     * @param classificationName classification of the element
     * @throws Exception unexpected
     */
    @Test(dataProvider = "lineageOnlyClassifications")
    public void testAnchoredElementFollowsForLineage(String classificationName) throws Exception
    {
        FakeRepository repository = this.getAnchoredGraph();

        repository.classify("F", classificationName);
        repository.handler.deleteBeanInRepository(USER, null, null, "A", "guid", null, ELEMENT_TYPE, true, false, null, null, false, false, null, "test");
        assertEquals(repository.deletedEntities, Set.of("A", "B", "C", "D", "S", "G", "E"));
        assertTrue(repository.relationships.isEmpty(), "The kept element should no longer be linked to the deleted elements.");

        repository = this.getAnchoredGraph();

        repository.classify("F", classificationName);
        repository.handler.deleteBeanInRepository(USER, null, null, "A", "guid", null, ELEMENT_TYPE, true, false, null, null, true, false, null, "test");
        assertEquals(repository.deletedEntities, Set.of("A", "B", "C", "D", "S", "F", "G", "E"));
    }


    /**
     * The same rule applies to an element downstream of a deleted member of the anchored graph.
     *
     * @param classificationName classification of the element
     * @throws Exception unexpected
     */
    @Test(dataProvider = "lineageOnlyClassifications")
    public void testDownstreamElementFollowsForLineage(String classificationName) throws Exception
    {
        FakeRepository repository = this.getAnchoredGraph();

        repository.classify("C", classificationName);
        repository.handler.deleteBeanInRepository(USER, null, null, "B", "guid", null, ELEMENT_TYPE, true, false, null, null, false, false, null, "test");
        assertEquals(repository.deletedEntities, Set.of("B", "E"));

        repository = this.getAnchoredGraph();

        repository.classify("C", classificationName);
        repository.handler.deleteBeanInRepository(USER, null, null, "B", "guid", null, ELEMENT_TYPE, true, false, null, null, true, false, null, "test");
        assertEquals(repository.deletedEntities, Set.of("B", "C", "D", "E"));
    }


    /**
     * The nested elements that a cascaded delete takes, whatever they are anchored to, follow the same rule.  Each type of
     * element has its own relationship to what is nested in it.
     *
     * @param classificationName classification of the nested element
     * @throws Exception unexpected
     */
    @Test(dataProvider = "lineageOnlyClassifications")
    public void testNestedElementFollowsForLineage(String classificationName) throws Exception
    {
        this.checkNestedElement(classificationName, OpenMetadataType.DATABASE, OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP, false);
        this.checkNestedElement(classificationName, OpenMetadataType.FILE_FOLDER, OpenMetadataType.NESTED_FILE_RELATIONSHIP, true);
        this.checkNestedElement(classificationName, OpenMetadataType.FILE_FOLDER, OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP, true);
        this.checkNestedElement(classificationName, OpenMetadataType.IT_INFRASTRUCTURE, OpenMetadataType.DEPLOYED_ON_RELATIONSHIP, false);
        this.checkNestedElement(classificationName, OpenMetadataType.COMMENT, OpenMetadataType.ATTACHED_COMMENT_RELATIONSHIP, true);
        this.checkNestedElement(classificationName, OpenMetadataType.COLLECTION, OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP, true);
    }


    /**
     * Delete an element with a live nested element and one with the classification, with and without forLineage.
     *
     * @param classificationName classification of the nested element
     * @param parentType type of the element to delete
     * @param relationshipType type of relationship to the nested elements
     * @param parentAtEnd1 is the parent at end 1 of the relationship?
     * @throws Exception unexpected
     */
    private void checkNestedElement(String           classificationName,
                                    OpenMetadataType parentType,
                                    OpenMetadataType relationshipType,
                                    boolean          parentAtEnd1) throws Exception
    {
        for (boolean forLineage : new boolean[]{false, true})
        {
            /*
             * The cascade from a database only follows its links to database schemas.
             */
            String         nestedTypeName = (parentType == OpenMetadataType.DATABASE) ? OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName : ELEMENT_TYPE;
            FakeRepository repository     = new FakeRepository();

            repository.addEntity("PARENT", parentType.typeName, "PARENT");
            repository.addEntity("LIVE", nestedTypeName, "LIVE");
            repository.addEntity("HIDDEN", nestedTypeName, "HIDDEN");

            for (String nestedGUID : List.of("HIDDEN", "LIVE"))
            {
                repository.addRelationship(parentAtEnd1 ? "PARENT" : nestedGUID, parentAtEnd1 ? nestedGUID : "PARENT", relationshipType.typeName);
            }

            repository.classify("HIDDEN", classificationName);
            repository.handler.deleteBeanInRepository(USER, null, null, "PARENT", "guid", null, parentType.typeName, true, false, null, null, forLineage, false, null, "test");

            assertEquals(repository.deletedEntities,
                         forLineage ? Set.of("PARENT", "LIVE", "HIDDEN") : Set.of("PARENT", "LIVE"),
                         relationshipType.typeName + " with forLineage=" + forLineage);
            assertTrue(repository.relationships.isEmpty(), relationshipType.typeName + " should have been removed");
        }
    }


    /**
     * Return the relationships whose dependent elements prevent a delete or archive without cascade.
     *
     * @return type of the parent, type of the relationship and whether the parent is at end 1
     */
    @DataProvider(name = "dependentRelationships")
    public Object[][] getDependentRelationships()
    {
        return new Object[][]{
                {OpenMetadataType.DATABASE, OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP, false},
                {OpenMetadataType.FILE_FOLDER, OpenMetadataType.NESTED_FILE_RELATIONSHIP, true},
                {OpenMetadataType.FILE_FOLDER, OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP, true},
                {OpenMetadataType.IT_INFRASTRUCTURE, OpenMetadataType.DEPLOYED_ON_RELATIONSHIP, false},
                {OpenMetadataType.COMMENT, OpenMetadataType.ATTACHED_COMMENT_RELATIONSHIP, true},
                {OpenMetadataType.COLLECTION, OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP, true},
                {OpenMetadataType.DATA_STRUCTURE, OpenMetadataType.MEMBER_DATA_FIELD_RELATIONSHIP, true},
                {OpenMetadataType.DATA_FIELD, OpenMetadataType.NESTED_DATA_FIELD_RELATIONSHIP, true},
                {OpenMetadataType.DATA_CLASS, OpenMetadataType.DATA_CLASS_COMPOSITION_RELATIONSHIP, true},
                {OpenMetadataType.DATA_CLASS, OpenMetadataType.DATA_VALUE_HIERARCHY_RELATIONSHIP, true}};
    }


    /**
     * Without cascade, a nested element that is only visible to lineage requests does not prevent a delete or an archive, and is left as it
     * is, unless the request is for lineage.  A live nested element always prevents it, even when it is found after an archived one.
     *
     * @param parentType type of the element to delete
     * @param relationshipType type of relationship to the nested elements
     * @param parentAtEnd1 is the parent at end 1 of the relationship?
     * @throws Exception unexpected
     */
    @Test(dataProvider = "dependentRelationships")
    public void testArchivedDependentsDoNotPreventSimpleDelete(OpenMetadataType parentType,
                                                               OpenMetadataType relationshipType,
                                                               boolean          parentAtEnd1) throws Exception
    {
        for (Object[] classificationName : this.getLineageOnlyClassifications())
        {
            for (boolean archive : new boolean[]{false, true})
            {
                for (boolean forLineage : new boolean[]{false, true})
                {
                    for (boolean withLive : new boolean[]{false, true})
                    {
                        FakeRepository repository = new FakeRepository();

                        repository.addEntity("PARENT", parentType.typeName, "PARENT");

                        for (String nestedGUID : withLive ? List.of("HIDDEN", "LIVE") : List.of("HIDDEN"))
                        {
                            repository.addEntity(nestedGUID, ELEMENT_TYPE, nestedGUID);
                            repository.addRelationship(parentAtEnd1 ? "PARENT" : nestedGUID, parentAtEnd1 ? nestedGUID : "PARENT", relationshipType.typeName);
                        }

                        repository.classify("HIDDEN", (String)classificationName[0]);

                        this.checkSimpleRequest(repository, "PARENT", parentType, archive, forLineage, (! forLineage) && (! withLive));
                    }
                }
            }
        }
    }


    /**
     * The tables of a database schema are linked to its schema type.
     *
     * @throws Exception unexpected
     */
    @Test
    public void testArchivedTablesDoNotPreventSimpleDeleteOfDatabaseSchema() throws Exception
    {
        for (boolean archive : new boolean[]{false, true})
        {
            for (boolean allArchived : new boolean[]{false, true})
            {
                FakeRepository repository = new FakeRepository();

                repository.addEntity("SCHEMA", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, "SCHEMA");
                repository.addEntity("TYPE", ELEMENT_TYPE, "SCHEMA");
                repository.addEntity("T1", ELEMENT_TYPE, "SCHEMA");
                repository.addEntity("T2", ELEMENT_TYPE, "SCHEMA");
                repository.addRelationship("SCHEMA", "TYPE", OpenMetadataType.SCHEMA_RELATIONSHIP.typeName);
                repository.addRelationship("TYPE", "T1", OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName);
                repository.addRelationship("TYPE", "T2", OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName);
                repository.classify("T1", OpenMetadataType.MEMENTO_CLASSIFICATION.typeName);

                if (allArchived)
                {
                    repository.classify("T2", OpenMetadataType.MEMENTO_CLASSIFICATION.typeName);
                }

                this.checkSimpleRequest(repository, "SCHEMA", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA, archive, false, allArchived);

                if ((allArchived) && (! archive))
                {
                    assertEquals(repository.deletedEntities, Set.of("SCHEMA", "TYPE"), "The archived tables should be kept");
                }
            }
        }
    }


    /**
     * Infrastructure that goes with its anchor is checked for the assets deployed on it.  The check used to look at the infrastructure
     * itself, which is always covered by the request, and so never found them.
     *
     * @throws Exception unexpected
     */
    @Test
    public void testAssetsDeployedOnAnchoredInfrastructureAreChecked() throws Exception
    {
        for (boolean archive : new boolean[]{false, true})
        {
            for (boolean archivedAsset : new boolean[]{false, true})
            {
                FakeRepository repository = new FakeRepository();

                repository.addEntity("A", ELEMENT_TYPE, "A");
                repository.addEntity("HOST", OpenMetadataType.IT_INFRASTRUCTURE.typeName, "A");
                repository.addEntity("ASSET", ELEMENT_TYPE, "ASSET");
                repository.addRelationship("A", "HOST", LINK_TYPE);
                repository.addRelationship("ASSET", "HOST", OpenMetadataType.DEPLOYED_ON_RELATIONSHIP.typeName);

                if (archivedAsset)
                {
                    repository.classify("ASSET", OpenMetadataType.MEMENTO_CLASSIFICATION.typeName);
                }

                this.checkSimpleRequest(repository, "A", null, archive, false, archivedAsset);
            }
        }
    }


    /**
     * Issue a delete or archive without cascade and check whether it is refused.  A refused request changes nothing.
     *
     * @param repository repository to use
     * @param guid element to delete or archive
     * @param type type of the element (null for the test type)
     * @param archive archive rather than delete
     * @param forLineage is this a lineage request?
     * @param permitted should the request succeed?
     * @throws Exception unexpected
     */
    private void checkSimpleRequest(FakeRepository   repository,
                                    String           guid,
                                    OpenMetadataType type,
                                    boolean          archive,
                                    boolean          forLineage,
                                    boolean          permitted) throws Exception
    {
        String typeName = (type == null) ? ELEMENT_TYPE : type.typeName;

        if (permitted)
        {
            this.issueSimpleRequest(repository, guid, typeName, archive, forLineage);

            Set<String> changedEntities = archive ? repository.archivedEntities : repository.deletedEntities;

            assertTrue(changedEntities.contains(guid), typeName + " should have gone");

            for (EntityDetail entity : repository.entities.values())
            {
                if (entity.getClassifications().stream().anyMatch(classification -> OpenMetadataType.MEMENTO_CLASSIFICATION.typeName.equals(classification.getName())))
                {
                    assertTrue(! changedEntities.contains(entity.getGUID()), "Archived element " + entity.getGUID() + " should be left as it is");
                }
            }
        }
        else
        {
            assertThrows(InvalidParameterException.class, () -> this.issueSimpleRequest(repository, guid, typeName, archive, forLineage));
            assertEquals(repository.deletedEntities, Set.of());
            assertEquals(repository.archivedEntities, Set.of());
        }
    }


    private void issueSimpleRequest(FakeRepository repository,
                                    String         guid,
                                    String         typeName,
                                    boolean        archive,
                                    boolean        forLineage) throws Exception
    {
        if (archive)
        {
            repository.handler.archiveBeanInRepository(USER, null, null, guid, "guid", typeName, null, false, false, forLineage, false, null, "test");
        }
        else
        {
            repository.handler.deleteBeanInRepository(USER, null, null, guid, "guid", null, typeName, false, false, null, null, forLineage, false, null, "test");
        }
    }


    /**
     * A memento or promise that is only linked to the deleted element is not part of the delete, so it is kept whatever
     * the setting of forLineage, and it does not prevent the delete.
     *
     * @param classificationName classification of the element
     * @throws Exception unexpected
     */
    @Test(dataProvider = "lineageOnlyClassifications")
    public void testLinkedElementDoesNotPreventDelete(String classificationName) throws Exception
    {
        for (boolean forLineage : new boolean[]{false, true})
        {
            FakeRepository repository = this.getAnchoredGraph();

            repository.classify("X", classificationName);
            repository.handler.deleteBeanInRepository(USER, null, null, "B", "guid", null, ELEMENT_TYPE, true, false, null, null, forLineage, false, null, "test");
            assertEquals(repository.deletedEntities, Set.of("B", "C", "D", "E"));
        }
    }


    /**
     * A lineage request can see the archived element, and so deletes it.
     *
     * @throws Exception unexpected
     */
    @Test
    public void testLineageDeleteTakesArchivedElement() throws Exception
    {
        FakeRepository repository = this.getArchivedSchemaGraph();

        repository.handler.deleteBeanInRepository(USER, null, null, "DB", "guid", null, OpenMetadataType.DATABASE.typeName, true, false, null, null, true, false, null, "test");

        assertEquals(repository.deletedEntities, Set.of("DB", "LIVE", "OLD"));
    }


    private FakeRepository getArchivedSchemaGraph()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity("DB", OpenMetadataType.DATABASE.typeName, "DB");
        repository.addEntity("LIVE", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, "DB");
        repository.addEntity("OLD", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, "DB");
        repository.addRelationship("LIVE", "DB", OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName);
        repository.addRelationship("OLD", "DB", OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName);

        Classification memento = new Classification();

        memento.setName(OpenMetadataType.MEMENTO_CLASSIFICATION.typeName);

        List<Classification> classifications = new ArrayList<>(repository.entities.get("OLD").getClassifications());

        classifications.add(memento);
        repository.entities.get("OLD").setClassifications(classifications);

        return repository;
    }


    private FakeRepository getSharedChildGraph()
    {
        FakeRepository repository = new FakeRepository();

        for (String guid : List.of("A", "L", "P1", "P2", "T", "Q"))
        {
            repository.addEntity(guid, ELEMENT_TYPE, "A");
        }

        repository.addRelationship("A", "L", LINK_TYPE);
        repository.addRelationship("L", "P1", LINK_TYPE);
        repository.addRelationship("L", "P2", LINK_TYPE);
        repository.addRelationship("P1", "T", LINK_TYPE);
        repository.addRelationship("P2", "T", LINK_TYPE);
        repository.addRelationship("A", "Q", LINK_TYPE);
        repository.addRelationship("Q", "T", OpenMetadataType.FOREIGN_KEY_RELATIONSHIP.typeName);

        return repository;
    }


    /**
     * Build the graph described in the class comment.
     *
     * @return populated repository
     */
    private FakeRepository getAnchoredGraph()
    {
        FakeRepository repository = new FakeRepository();

        repository.addEntity("A", ELEMENT_TYPE, "A");
        repository.addEntity("B", ELEMENT_TYPE, "A");
        repository.addEntity("C", ELEMENT_TYPE, "A");
        repository.addEntity("D", ELEMENT_TYPE, "A");
        repository.addEntity("S", ELEMENT_TYPE, "A");
        repository.addEntity("X", ELEMENT_TYPE, "X");
        repository.addEntity("F", ELEMENT_TYPE, "A");
        repository.addEntity("G", ELEMENT_TYPE, "A");
        repository.addEntity("E", ELEMENT_TYPE, "B");

        repository.addRelationship("A", "B", LINK_TYPE);
        repository.addRelationship("B", "C", LINK_TYPE);
        repository.addRelationship("C", "D", LINK_TYPE);
        repository.addRelationship("A", "S", LINK_TYPE);
        repository.addRelationship("S", "B", LINK_TYPE);
        repository.addRelationship("B", "A", LINK_TYPE);
        repository.addRelationship("B", "X", LINK_TYPE);
        repository.addRelationship("A", "F", LINK_TYPE);
        repository.addRelationship("B", "F", OpenMetadataType.FOREIGN_KEY_RELATIONSHIP.typeName);
        repository.addRelationship("A", "G", LINK_TYPE);
        repository.addRelationship("B", "G", OpenMetadataType.NOTIFICATION_SUBSCRIBER_RELATIONSHIP.typeName);
        repository.addRelationship("E", "B", LINK_TYPE);

        return repository;
    }


    /**
     * A handful of entities and relationships behind mocked repository handler and helper.  The mocks answer by
     * method name so that the many overloads of the repository handler need not be matched argument by argument.
     */
    private static class FakeRepository
    {
        /*
         * The types used in the tests that are types of asset.
         */
        private static final Set<String> assetTypeNames = Set.of(OpenMetadataType.DATABASE.typeName,
                                                                 OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName,
                                                                 OpenMetadataType.FILE_FOLDER.typeName,
                                                                 OpenMetadataType.IT_INFRASTRUCTURE.typeName);

        final Map<String, EntityDetail> entities         = new LinkedHashMap<>();
        final List<Relationship>        relationships    = new ArrayList<>();
        final Set<String>               deletedEntities  = new HashSet<>();
        final Set<String>               archivedEntities = new HashSet<>();

        final OpenMetadataAPIGenericHandler<Object> handler;

        FakeRepository()
        {
            RepositoryHandler       repositoryHandler       = Mockito.mock(RepositoryHandler.class, this::answerRepositoryHandler);
            OMRSRepositoryHelper    repositoryHelper        = Mockito.mock(OMRSRepositoryHelper.class, this::answerRepositoryHelper);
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
         * Add an entity.  A null anchorGUID leaves the entity without an Anchors classification.
         */
        void addEntity(String guid, String typeName, String anchorGUID)
        {
            EntityDetail       entity                = new EntityDetail();
            Classification     anchorsClassification = new Classification();
            InstanceProperties anchorsProperties     = new InstanceProperties();
            PrimitivePropertyValue anchorGUIDValue   = new PrimitivePropertyValue();

            anchorGUIDValue.setPrimitiveValue(anchorGUID);
            anchorsProperties.setProperty(OpenMetadataProperty.ANCHOR_GUID.name, anchorGUIDValue);
            anchorsClassification.setName(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName);
            anchorsClassification.setProperties(anchorsProperties);

            entity.setGUID(guid);
            entity.setType(getType(typeName));
            if (anchorGUID != null)
            {
                entity.setClassifications(new ArrayList<>(List.of(anchorsClassification)));
            }

            entities.put(guid, entity);
        }


        /**
         * Add a classification to an entity.
         */
        void classify(String guid, String classificationName)
        {
            Classification       classification  = new Classification();
            List<Classification> classifications = new ArrayList<>(entities.get(guid).getClassifications());

            classification.setName(classificationName);
            classifications.add(classification);
            entities.get(guid).setClassifications(classifications);
        }


        void addRelationship(String end1GUID, String end2GUID, String typeName)
        {
            Relationship relationship = new Relationship();

            relationship.setGUID(end1GUID + "->" + end2GUID);
            relationship.setType(getType(typeName));
            relationship.setEntityOneProxy(getProxy(entities.get(end1GUID)));
            relationship.setEntityTwoProxy(getProxy(entities.get(end2GUID)));

            relationships.add(relationship);
        }


        private static InstanceType getType(String typeName)
        {
            InstanceType type = new InstanceType();

            type.setTypeDefName(typeName);

            return type;
        }


        private static EntityProxy getProxy(EntityDetail entity)
        {
            EntityProxy proxy = new EntityProxy();

            proxy.setGUID(entity.getGUID());
            proxy.setType(entity.getType());

            return proxy;
        }


        private Object answerRepositoryHandler(InvocationOnMock invocation) throws Throwable
        {
            Object[] args = invocation.getArguments();

            switch (invocation.getMethod().getName())
            {
                case "getEntityByGUID":
                    String guid = (String)args[1];

                    if (deletedEntities.contains(guid))
                    {
                        return null;
                    }

                    EntityDetail entity = entities.get(guid);

                    if ((! (boolean)args[4]) && (entity.getClassifications() != null) &&
                        (entity.getClassifications().stream().anyMatch(classification -> OpenMetadataType.MEMENTO_CLASSIFICATION.typeName.equals(classification.getName())
                                                                                                 || OpenMetadataType.PROMISE_CLASSIFICATION.typeName.equals(classification.getName()))))
                    {
                        throw new InvalidParameterException(RepositoryHandlerErrorCode.UNAVAILABLE_ENTITY.getMessageDefinition(), "test", "test", "guid");
                    }

                    return entity;

                case "getRelationshipsByType":
                    if ((args.length == 16) && (args[1] instanceof EntityDetail startingEntity))
                    {
                        return this.getRelationships(startingEntity.getGUID(), (String)args[4], (int)args[5], (int)args[12]);
                    }
                    break;

                case "getUniqueRelationshipByType":
                    if (args[5] instanceof Integer otherEnd)
                    {
                        List<Relationship> matches = this.getRelationships((String)args[1], (String)args[4], otherEnd, 0);

                        return (matches == null) ? null : matches.get(0);
                    }
                    break;

                case "getOtherEnd":
                    Relationship relationship = (Relationship)args[2];
                    int          end          = (int)args[3];

                    if (end == 1)
                    {
                        return relationship.getEntityOneProxy();
                    }
                    else if (end == 2)
                    {
                        return relationship.getEntityTwoProxy();
                    }

                    return args[0].equals(relationship.getEntityOneProxy().getGUID()) ? relationship.getEntityTwoProxy() : relationship.getEntityOneProxy();

                case "removeRelationship":
                    if (args[3] instanceof Relationship removedRelationship)
                    {
                        relationships.remove(removedRelationship);
                        return null;
                    }
                    break;

                case "removeEntity":
                    String removedGUID = (String)args[3];

                    relationships.removeIf(candidate -> candidate.getEntityOneProxy().getGUID().equals(removedGUID)
                                                     || candidate.getEntityTwoProxy().getGUID().equals(removedGUID));
                    deletedEntities.add(removedGUID);
                    return null;

                case "classifyEntity":
                    if (OpenMetadataType.MEMENTO_CLASSIFICATION.typeName.equals(args[8]))
                    {
                        archivedEntities.add((String)args[3]);
                    }
                    return null;
            }

            /*
             * Nothing else is backed by the graph.  A list answers null - the paging loops stop only on null.
             */
            if (List.class.isAssignableFrom(invocation.getMethod().getReturnType()))
            {
                return null;
            }

            return Mockito.RETURNS_DEFAULTS.answer(invocation);
        }


        /**
         * One page of the relationships for an entity, with the same end selection as the real repository handler:
         * the end names where the other entity is.
         */
        private List<Relationship> getRelationships(String startingGUID, String relationshipTypeName, int otherEnd, int startingFrom)
        {
            if (startingFrom > 0)
            {
                return null;
            }

            List<Relationship> results = new ArrayList<>();

            for (Relationship relationship : relationships)
            {
                boolean atEnd1 = relationship.getEntityOneProxy().getGUID().equals(startingGUID);
                boolean atEnd2 = relationship.getEntityTwoProxy().getGUID().equals(startingGUID);

                if (((relationshipTypeName == null) || (relationshipTypeName.equals(relationship.getType().getTypeDefName())))
                        && (((otherEnd == 0) && (atEnd1 || atEnd2)) || ((otherEnd == 1) && atEnd2) || ((otherEnd == 2) && atEnd1)))
                {
                    results.add(relationship);
                }
            }

            return results.isEmpty() ? null : results;
        }


        private Object answerRepositoryHelper(InvocationOnMock invocation) throws Throwable
        {
            Object[] args = invocation.getArguments();

            switch (invocation.getMethod().getName())
            {
                case "getClassificationFromEntity":
                    if ((args[1] instanceof EntitySummary entity) && (entity.getClassifications() != null))
                    {
                        for (Classification classification : entity.getClassifications())
                        {
                            if (classification.getName().equals(args[2]))
                            {
                                return classification;
                            }
                        }
                    }
                    return null;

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

                case "isTypeOf":
                    return (args.length == 3) && (args[1] != null) &&
                            ((args[1].equals(args[2])) || ((OpenMetadataType.ASSET.typeName.equals(args[2])) && (assetTypeNames.contains((String)args[1]))));
            }

            if (List.class.isAssignableFrom(invocation.getMethod().getReturnType()))
            {
                return null;
            }

            return Mockito.RETURNS_DEFAULTS.answer(invocation);
        }
    }
}
