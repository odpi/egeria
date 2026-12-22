/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.commonservices.repositoryhandler;

import org.mockito.Mockito;
import org.mockito.invocation.InvocationOnMock;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.StatusIdentifier;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.OMRSMetadataCollection;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.ClassificationOrigin;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityProxy;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Relationship;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * A known duplicate is seen through a combined view that includes the classifications of its peer duplicates.  A classification
 * in that view may be stored on a peer rather than on the requested entity, so classify, reclassify and declassify requests
 * must be applied to the entity that stores it.  Before this was done, an update to such a classification failed with
 * OMRS-REPOSITORY-400-048 (non-existent classification) because the request went to the entity the caller named.
 */
public class DuplicateClassificationMaintenanceTest
{
    private static final String USER_ID        = "testUser";
    private static final String ENTITY_TYPE    = "CSVFile";
    private static final String DATA_SCOPE     = "DataScope";
    private static final String DATA_SCOPE_GUID = "data-scope-type-guid";
    private static final String METHOD_NAME    = "test";

    private static final String GUID_A = "entity-a";
    private static final String GUID_B = "entity-b";


    /**
     * A repository holding stored entities and the peer duplicate links between them, recording each classification request.
     */
    private static class TestRepository
    {
        final Map<String, EntityDetail>        storedEntities = new HashMap<>();
        final Map<String, List<Relationship>> peerLinks      = new HashMap<>();
        final List<String>                     requests       = new ArrayList<>();
        final AuditLog                         auditLog       = Mockito.mock(AuditLog.class);

        RepositoryHandler repositoryHandler;


        TestRepository() throws Exception
        {
            OMRSRepositoryHelper   repositoryHelper   = Mockito.mock(OMRSRepositoryHelper.class, this::answerRepositoryHelper);
            OMRSMetadataCollection metadataCollection = Mockito.mock(OMRSMetadataCollection.class, this::answerMetadataCollection);
            RepositoryErrorHandler errorHandler       = new RepositoryErrorHandler(repositoryHelper, "testService", "testServer", auditLog);

            RepositoryHandler realHandler = new RepositoryHandler(auditLog, repositoryHelper, errorHandler, metadataCollection, 100);

            /*
             * The relationship queries are answered from the peer links; everything else runs the real code.
             */
            repositoryHandler = Mockito.mock(RepositoryHandler.class, Mockito.withSettings().spiedInstance(realHandler).defaultAnswer(this::answerRepositoryHandler));
        }


        void addEntity(String guid, boolean knownDuplicate, Date dataScopeUpdateTime)
        {
            EntityDetail         entity          = new EntityDetail();
            InstanceType         type            = new InstanceType();
            List<Classification> classifications = new ArrayList<>();

            type.setTypeDefName(ENTITY_TYPE);
            entity.setGUID(guid);
            entity.setType(type);
            entity.setCreateTime(new Date(1000));

            if (knownDuplicate)
            {
                classifications.add(getClassification(OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName, new Date(1000)));
            }

            if (dataScopeUpdateTime != null)
            {
                classifications.add(getClassification(DATA_SCOPE, dataScopeUpdateTime));
            }

            entity.setClassifications(classifications);
            storedEntities.put(guid, entity);
        }


        void linkPeers(String guid1, String guid2)
        {
            Relationship relationship = new Relationship();
            InstanceType type         = new InstanceType();

            type.setTypeDefName(OpenMetadataType.PEER_DUPLICATE_LINK.typeName);
            relationship.setGUID(guid1 + "-" + guid2);
            relationship.setType(type);
            relationship.setEntityOneProxy(getProxy(guid1));
            relationship.setEntityTwoProxy(getProxy(guid2));

            peerLinks.computeIfAbsent(guid1, k -> new ArrayList<>()).add(relationship);
            peerLinks.computeIfAbsent(guid2, k -> new ArrayList<>()).add(relationship);
        }


        private Object answerRepositoryHandler(InvocationOnMock invocation) throws Throwable
        {
            Object[] args = invocation.getArguments();

            switch (invocation.getMethod().getName())
            {
                case "getRelationshipsByType":
                    if ((args.length == 16) && (args[1] instanceof EntityDetail startingEntity))
                    {
                        if ((OpenMetadataType.PEER_DUPLICATE_LINK.typeName.equals(args[4])) && ((int) args[12] == 0))
                        {
                            /* The caller consumes the list it is given */
                            List<Relationship> links = peerLinks.get(startingEntity.getGUID());

                            return (links == null) ? null : new ArrayList<>(links);
                        }

                        return null;
                    }
                    break;

                case "getEntityForRelationshipType":
                    /* No consolidated duplicates */
                    return null;
            }

            return invocation.callRealMethod();
        }


        private Object answerMetadataCollection(InvocationOnMock invocation) throws Throwable
        {
            Object[] args = invocation.getArguments();

            switch (invocation.getMethod().getName())
            {
                case "getEntityDetail":
                    EntityDetail stored = storedEntities.get((String) args[1]);
                    return (stored == null) ? null : new EntityDetail(stored);

                case "findEntitiesByProperty":
                    /* All of the stored entities have the requested name.  They are returned as a single page. */
                    if ((int) args[4] > 0)
                    {
                        return null;
                    }

                    List<EntityDetail> matchingEntities = new ArrayList<>();

                    for (EntityDetail storedEntity : storedEntities.values())
                    {
                        matchingEntities.add(new EntityDetail(storedEntity));
                    }

                    return matchingEntities;

                case "classifyEntity":
                case "updateEntityClassification":
                case "declassifyEntity":
                    if (args[1] instanceof EntityProxy proxy)
                    {
                        requests.add(invocation.getMethod().getName() + ":" + proxy.getGUID());

                        return getClassification((String) args[2], new Date());
                    }
                    break;
            }

            return Mockito.RETURNS_DEFAULTS.answer(invocation);
        }


        private Object answerRepositoryHelper(InvocationOnMock invocation) throws Throwable
        {
            Object[] args = invocation.getArguments();

            switch (invocation.getMethod().getName())
            {
                case "isTypeOf":
                    return true;

                case "getIntProperty":
                    /* Every peer duplicate link is validated */
                    return StatusIdentifier.VALIDATED.getOrdinal();

                case "getNewEntityProxy":
                    if (args[1] instanceof EntityDetail entity)
                    {
                        return getProxy(entity.getGUID());
                    }
                    break;
            }

            return Mockito.RETURNS_DEFAULTS.answer(invocation);
        }
    }


    private static Classification getClassification(String name, Date updateTime)
    {
        Classification classification = new Classification();

        classification.setName(name);
        classification.setCreateTime(new Date(1000));
        classification.setUpdateTime(updateTime);

        return classification;
    }


    private static EntityProxy getProxy(String guid)
    {
        EntityProxy  proxy = new EntityProxy();
        InstanceType type  = new InstanceType();

        type.setTypeDefName(ENTITY_TYPE);
        proxy.setGUID(guid);
        proxy.setType(type);

        return proxy;
    }


    /**
     * A has no DataScope of its own; its peer duplicate B does.  The combined view of A shows B's DataScope, and the
     * update is made to B.
     */
    @Test
    public void testReclassifyUpdatesThePeerThatStoresTheClassification() throws Exception
    {
        TestRepository repository = new TestRepository();

        repository.addEntity(GUID_A, true, null);
        repository.addEntity(GUID_B, true, new Date(5000));
        repository.linkPeers(GUID_A, GUID_B);

        Classification viewed = repository.repositoryHandler.getClassificationForEntity(USER_ID, GUID_A, "guid", ENTITY_TYPE, DATA_SCOPE, false, false, null, METHOD_NAME);

        assertTrue(viewed != null, "The combined view of A should show B's DataScope");

        repository.repositoryHandler.reclassifyEntity(USER_ID, null, null, GUID_A, "guid", ENTITY_TYPE, DATA_SCOPE_GUID, DATA_SCOPE, viewed, new InstanceProperties(), false, false, null, METHOD_NAME);

        assertEquals(repository.requests, List.of("updateEntityClassification:" + GUID_B));
        Mockito.verify(repository.auditLog, Mockito.times(1)).logMessage(Mockito.anyString(), Mockito.argThat(message -> "OMAG-REPOSITORY-HANDLER-0016".equals(message.getMessageId())));
    }


    /**
     * When both peers store the classification, but A does not, the most recently updated copy - the one the combined view
     * shows - is the one updated.
     */
    @Test
    public void testReclassifyUpdatesTheLatestCopy() throws Exception
    {
        TestRepository repository = new TestRepository();

        repository.addEntity(GUID_A, true, null);
        repository.addEntity(GUID_B, true, new Date(5000));
        repository.addEntity("entity-c", true, new Date(9000));
        repository.linkPeers(GUID_A, GUID_B);
        repository.linkPeers(GUID_A, "entity-c");

        repository.repositoryHandler.reclassifyEntity(USER_ID, null, null, GUID_A, "guid", ENTITY_TYPE, DATA_SCOPE_GUID, DATA_SCOPE, null, new InstanceProperties(), false, false, null, METHOD_NAME);

        assertEquals(repository.requests, List.of("updateEntityClassification:entity-c"));
    }


    /**
     * When the requested entity stores the classification itself, it is updated there, even though its peer has a copy too.
     */
    @Test
    public void testReclassifyUpdatesOwnClassification() throws Exception
    {
        TestRepository repository = new TestRepository();

        repository.addEntity(GUID_A, true, new Date(2000));
        repository.addEntity(GUID_B, true, new Date(5000));
        repository.linkPeers(GUID_A, GUID_B);

        repository.repositoryHandler.reclassifyEntity(USER_ID, null, null, GUID_A, "guid", ENTITY_TYPE, DATA_SCOPE_GUID, DATA_SCOPE, null, new InstanceProperties(), false, false, null, METHOD_NAME);

        assertEquals(repository.requests, List.of("updateEntityClassification:" + GUID_A));
    }


    /**
     * Duplicate processing works on each entity as it is stored, so nothing is redirected.
     */
    @Test
    public void testDuplicateProcessingIsNotRedirected() throws Exception
    {
        TestRepository repository = new TestRepository();

        repository.addEntity(GUID_A, true, null);
        repository.addEntity(GUID_B, true, new Date(5000));
        repository.linkPeers(GUID_A, GUID_B);

        Classification peerClassification = repository.storedEntities.get(GUID_B).getClassifications().get(1);

        repository.repositoryHandler.reclassifyEntity(USER_ID, null, null, GUID_A, "guid", ENTITY_TYPE, DATA_SCOPE_GUID, DATA_SCOPE, peerClassification, new InstanceProperties(), false, true, null, METHOD_NAME);

        assertEquals(repository.requests, List.of("updateEntityClassification:" + GUID_A));
    }


    /**
     * Classifying A when its peer already stores the classification updates the peer's copy rather than creating a second one.
     */
    @Test
    public void testClassifyUpdatesThePeerCopy() throws Exception
    {
        TestRepository repository = new TestRepository();

        repository.addEntity(GUID_A, true, null);
        repository.addEntity(GUID_B, true, new Date(5000));
        repository.linkPeers(GUID_A, GUID_B);

        EntityDetail result = repository.repositoryHandler.classifyEntity(USER_ID, null, null, GUID_A, null, "guid", ENTITY_TYPE, DATA_SCOPE_GUID, DATA_SCOPE, ClassificationOrigin.ASSIGNED, null, new InstanceProperties(), false, false, null, METHOD_NAME);

        assertEquals(repository.requests, List.of("updateEntityClassification:" + GUID_B));

        long dataScopes = result.getClassifications().stream().filter(classification -> DATA_SCOPE.equals(classification.getName())).count();
        assertEquals(dataScopes, 1L, "The returned entity should show one DataScope");
    }


    /**
     * Classifying A when no duplicate stores the classification classifies A.
     */
    @Test
    public void testClassifyWithNoCopyClassifiesTheEntity() throws Exception
    {
        TestRepository repository = new TestRepository();

        repository.addEntity(GUID_A, true, null);
        repository.addEntity(GUID_B, true, null);
        repository.linkPeers(GUID_A, GUID_B);

        repository.repositoryHandler.classifyEntity(USER_ID, null, null, GUID_A, null, "guid", ENTITY_TYPE, DATA_SCOPE_GUID, DATA_SCOPE, ClassificationOrigin.ASSIGNED, null, new InstanceProperties(), false, false, null, METHOD_NAME);

        assertEquals(repository.requests, List.of("classifyEntity:" + GUID_A));
    }


    /**
     * Declassifying removes every copy, or the classification would still be visible through the combined view.
     */
    @Test
    public void testDeclassifyRemovesEveryCopy() throws Exception
    {
        TestRepository repository = new TestRepository();

        repository.addEntity(GUID_A, true, new Date(2000));
        repository.addEntity(GUID_B, true, new Date(5000));
        repository.addEntity("entity-c", true, null);
        repository.linkPeers(GUID_A, GUID_B);
        repository.linkPeers(GUID_A, "entity-c");

        repository.repositoryHandler.declassifyEntity(USER_ID, null, null, GUID_A, null, "guid", ENTITY_TYPE, DATA_SCOPE_GUID, DATA_SCOPE, null, false, false, null, METHOD_NAME);

        assertEquals(repository.requests, List.of("declassifyEntity:" + GUID_A, "declassifyEntity:" + GUID_B));
    }


    /**
     * Declassifying A when only its peer stores the classification removes the peer's copy.
     */
    @Test
    public void testDeclassifyRemovesPeerCopy() throws Exception
    {
        TestRepository repository = new TestRepository();

        repository.addEntity(GUID_A, true, null);
        repository.addEntity(GUID_B, true, new Date(5000));
        repository.linkPeers(GUID_A, GUID_B);

        repository.repositoryHandler.declassifyEntity(USER_ID, null, null, GUID_A, null, "guid", ENTITY_TYPE, DATA_SCOPE_GUID, DATA_SCOPE, null, false, false, null, METHOD_NAME);

        assertEquals(repository.requests, List.of("declassifyEntity:" + GUID_B));
    }


    /**
     * The combined view of a known duplicate keeps the identity of the requested entity.  The peers have the same update
     * time, so the tie is broken on GUID in favour of B - which used to give the view of A the GUID of B.
     */
    @Test
    public void testCombinedViewKeepsRequestedIdentityOnTie() throws Exception
    {
        TestRepository repository = new TestRepository();

        repository.addEntity(GUID_A, true, null);
        repository.addEntity(GUID_B, true, new Date(5000));
        repository.linkPeers(GUID_A, GUID_B);

        EntityDetail viewOfA = repository.repositoryHandler.getEntityByGUID(USER_ID, GUID_A, "guid", ENTITY_TYPE, false, false, null, METHOD_NAME);
        EntityDetail viewOfB = repository.repositoryHandler.getEntityByGUID(USER_ID, GUID_B, "guid", ENTITY_TYPE, false, false, null, METHOD_NAME);

        assertEquals(viewOfA.getGUID(), GUID_A);
        assertEquals(viewOfB.getGUID(), GUID_B);
        assertTrue(viewOfA.getClassifications().stream().anyMatch(classification -> DATA_SCOPE.equals(classification.getName())),
                   "The view of A should still show B's DataScope");
    }


    /**
     * When a peer has been updated more recently, the combined view takes its properties but keeps the header
     * (GUID and version) of the requested entity.
     */
    @Test
    public void testCombinedViewTakesLatestPropertiesOnly() throws Exception
    {
        TestRepository repository = new TestRepository();

        repository.addEntity(GUID_A, true, null);
        repository.addEntity(GUID_B, true, null);
        repository.linkPeers(GUID_A, GUID_B);

        InstanceProperties latestProperties = new InstanceProperties();
        latestProperties.setEffectiveFromTime(new Date(3000));

        EntityDetail storedA = repository.storedEntities.get(GUID_A);
        EntityDetail storedB = repository.storedEntities.get(GUID_B);

        storedA.setVersion(4);
        storedA.setProperties(new InstanceProperties());
        storedB.setVersion(9);
        storedB.setUpdateTime(new Date(8000));
        storedB.setProperties(latestProperties);

        EntityDetail viewOfA = repository.repositoryHandler.getEntityByGUID(USER_ID, GUID_A, "guid", ENTITY_TYPE, false, false, null, METHOD_NAME);

        assertEquals(viewOfA.getGUID(), GUID_A);
        assertEquals(viewOfA.getVersion(), 4L);
        assertEquals(viewOfA.getProperties(), latestProperties);
    }


    /**
     * Look up the entities by name in a repository where A, B and C are a chain of validated peers and D is unrelated.
     */
    private List<EntityDetail> getEntitiesByName(boolean forDuplicateProcessing) throws Exception
    {
        TestRepository repository = new TestRepository();

        repository.addEntity(GUID_A, true, null);
        repository.addEntity(GUID_B, true, new Date(5000));
        repository.addEntity("entity-c", true, null);
        repository.addEntity("entity-d", false, null);
        repository.linkPeers(GUID_A, GUID_B);
        repository.linkPeers(GUID_B, "entity-c");

        return repository.repositoryHandler.getEntitiesByName(USER_ID, new InstanceProperties(), "type-guid", null, null, null, null, null, false, forDuplicateProcessing, 0, 100, null, METHOD_NAME);
    }


    /**
     * Each peer's combined view keeps its own GUID, but a search that matches all of the peers returns only one of them.
     */
    @Test
    public void testPeersAreReturnedOnceFromSearch() throws Exception
    {
        List<EntityDetail> results = getEntitiesByName(false);

        assertEquals(results.size(), 2, "One view of the peers and the unrelated entity are expected");
        assertEquals(results.stream().filter(entity -> "entity-d".equals(entity.getGUID())).count(), 1L);
    }


    /**
     * Duplicate processing sees every entity.
     */
    @Test
    public void testDuplicateProcessingSearchReturnsAllPeers() throws Exception
    {
        assertEquals(getEntitiesByName(true).size(), 4);
    }


    /**
     * Give two peers different values for a classification, retrieve both of them twice and check how many times the
     * conflict is reported.
     */
    private void checkConflictReports(String classificationName, int expectedReports) throws Exception
    {
        TestRepository repository = new TestRepository();

        repository.addEntity(GUID_A, true, null);
        repository.addEntity(GUID_B, true, null);
        repository.linkPeers(GUID_A, GUID_B);

        for (String guid : List.of(GUID_A, GUID_B))
        {
            Classification     classification = getClassification(classificationName, new Date(2000));
            InstanceProperties properties     = new InstanceProperties();

            properties.setEffectiveFromTime(new Date(GUID_A.equals(guid) ? 100 : 200));
            classification.setProperties(properties);

            EntityDetail         storedEntity    = repository.storedEntities.get(guid);
            List<Classification> classifications = new ArrayList<>(storedEntity.getClassifications());

            classifications.add(classification);
            storedEntity.setClassifications(classifications);

            assertTrue(storedEntity.getClassifications().stream().anyMatch(stored -> classificationName.equals(stored.getName())));
        }

        for (String guid : List.of(GUID_A, GUID_B, GUID_A, GUID_B))
        {
            repository.repositoryHandler.getEntityByGUID(USER_ID, guid, "guid", ENTITY_TYPE, false, false, null, METHOD_NAME);
        }

        Mockito.verify(repository.auditLog, Mockito.times(expectedReports)).logMessage(Mockito.anyString(), Mockito.argThat(message -> "OMAG-REPOSITORY-HANDLER-0015".equals(message.getMessageId())));
    }


    /**
     * A conflict is reported once for a set of peers, not every time that one of them is retrieved.
     */
    @Test
    public void testConflictReportedOnce() throws Exception
    {
        checkConflictReports(DATA_SCOPE, 1);
    }


    /**
     * Peers normally have different anchors, so this is not a conflict.
     */
    @Test
    public void testDifferentAnchorsAreNotAConflict() throws Exception
    {
        checkConflictReports(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName, 0);
    }


    /**
     * An entity that is not a known duplicate is maintained as before.
     */
    @Test
    public void testEntityWithoutDuplicatesIsUnchanged() throws Exception
    {
        TestRepository repository = new TestRepository();

        repository.addEntity(GUID_A, false, new Date(2000));

        repository.repositoryHandler.reclassifyEntity(USER_ID, null, null, GUID_A, "guid", ENTITY_TYPE, DATA_SCOPE_GUID, DATA_SCOPE, null, new InstanceProperties(), false, false, null, METHOD_NAME);
        repository.repositoryHandler.declassifyEntity(USER_ID, null, null, GUID_A, null, "guid", ENTITY_TYPE, DATA_SCOPE_GUID, DATA_SCOPE, null, false, false, null, METHOD_NAME);

        assertEquals(repository.requests, List.of("updateEntityClassification:" + GUID_A, "declassifyEntity:" + GUID_A));
    }
}
