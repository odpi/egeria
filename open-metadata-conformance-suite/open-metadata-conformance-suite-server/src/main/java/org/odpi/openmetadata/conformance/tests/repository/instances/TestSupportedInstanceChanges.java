/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.conformance.tests.repository.instances;

import org.odpi.openmetadata.conformance.tests.repository.RepositoryConformanceTestCase;
import org.odpi.openmetadata.conformance.workbenches.repository.RepositoryConformanceProfileRequirement;
import org.odpi.openmetadata.conformance.workbenches.repository.RepositoryConformanceWorkPad;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.OMRSMetadataCollection;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceChange;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceChangeList;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceStatus;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Relationship;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.ClassificationDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.EntityDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.RelationshipDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefCategory;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.FunctionNotSupportedException;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Test that the repository returns the changes made to its instances in a period of time.
 * <br>
 * getInstanceChanges() is how a caller follows what happened in a repository without receiving its events:
 * it asks for the changes since a watermark and is given the watermark for its next request.  The caller
 * acts on what it is told, and has no other way of knowing what it was not told, so the assertions are that
 * every version this test creates - of an entity, a classification and a relationship - comes back as a
 * change; that the changes are oldest first; and that following the watermark a change at a time returns
 * exactly the changes that a single request for the whole period returns, with none missed or repeated.
 * <br>
 * The last assertion is about what is not returned.  A purge is for when the metadata must go - for legal
 * reasons or to recover the space - and it must leave nothing behind.  Once the instances are purged, the
 * same request returns no changes for them: neither the purge nor the changes that preceded it.
 * <br>
 * The changes are not specific to a type, so this test case runs once, with one entity type and a
 * classification that can be attached to it, and one relationship type and the entity types at its ends.
 */
public class TestSupportedInstanceChanges extends RepositoryConformanceTestCase
{
    private static final String testCaseId   = "repository-instance-changes";
    private static final String testCaseName = "Repository instance changes test case";

    private static final String assertion1    = testCaseId + "-01";
    private static final String assertionMsg1 = " creation of an entity is returned as a change.";
    private static final String assertion2    = testCaseId + "-02";
    private static final String assertionMsg2 = " update of an entity is returned as a change.";
    private static final String assertion3    = testCaseId + "-03";
    private static final String assertionMsg3 = " soft-delete of an entity is returned as a change with the DELETED status.";
    private static final String assertion4    = testCaseId + "-04";
    private static final String assertionMsg4 = " restore of an entity is returned as a change whose previous status is DELETED.";
    private static final String assertion5    = testCaseId + "-05";
    private static final String assertionMsg5 = " classification of an entity is returned as a change that identifies the entity.";
    private static final String assertion6    = testCaseId + "-06";
    private static final String assertionMsg6 = " creation of a relationship is returned as a change that identifies the entities at its ends.";
    private static final String assertion7    = testCaseId + "-07";
    private static final String assertionMsg7 = " changes are returned oldest first.";
    private static final String assertion8    = testCaseId + "-08";
    private static final String assertionMsg8 = " following the watermark returns each change once.";
    private static final String assertion9    = testCaseId + "-09";
    private static final String assertionMsg9 = " no changes are returned for purged instances.";

    private static final int entityChanges         = RepositoryConformanceProfileRequirement.GET_ENTITY_CHANGES.getRequirementId();
    private static final int classificationChanges = RepositoryConformanceProfileRequirement.GET_CLASSIFICATION_CHANGES.getRequirementId();
    private static final int relationshipChanges   = RepositoryConformanceProfileRequirement.GET_RELATIONSHIP_CHANGES.getRequirementId();
    private static final int followByWatermark     = RepositoryConformanceProfileRequirement.FOLLOW_CHANGES_BY_WATERMARK.getRequirementId();
    private static final int purgeRemovesChanges   = RepositoryConformanceProfileRequirement.PURGE_REMOVES_CHANGES.getRequirementId();
    private static final int profileId             = RepositoryConformanceProfileRequirement.GET_ENTITY_CHANGES.getProfileId();

    /*
     * The clock of the technology under test decides the time of each change.  The period requested starts
     * a little before the creation time that it reported, so that the test does not depend on how it
     * rounds the time.
     */
    private static final long START_MARGIN = 1000L;

    private final RepositoryConformanceWorkPad workPad;
    private final EntityDef                    entityDef;
    private final ClassificationDef            classificationDef;
    private final RelationshipDef              relationshipDef;
    private final EntityDef                    endOneDef;
    private final EntityDef                    endTwoDef;
    private final String                       testTypeName;

    private final List<EntityDetail> createdEntities      = new ArrayList<>();
    private final List<Relationship> createdRelationships = new ArrayList<>();


    /**
     * Set up the test case.
     *
     * @param workPad place for parameters and results
     * @param entityDef type of the entity that is created, updated, deleted, restored and classified
     * @param classificationDef type of the classification to attach to the entity (null if there is no classification to test)
     * @param relationshipDef type of the relationship to create (null if there is no relationship to test)
     * @param endOneDef type of the entity at the first end of the relationship (null if there is no relationship to test)
     * @param endTwoDef type of the entity at the second end of the relationship (null if there is no relationship to test)
     */
    public TestSupportedInstanceChanges(RepositoryConformanceWorkPad workPad,
                                        EntityDef                    entityDef,
                                        ClassificationDef            classificationDef,
                                        RelationshipDef              relationshipDef,
                                        EntityDef                    endOneDef,
                                        EntityDef                    endTwoDef)
    {
        super(workPad, profileId, entityChanges);

        this.workPad           = workPad;
        this.entityDef         = entityDef;
        this.classificationDef = classificationDef;
        this.relationshipDef   = relationshipDef;
        this.endOneDef         = endOneDef;
        this.endTwoDef         = endTwoDef;

        this.testTypeName = this.updateTestIdByType(entityDef.getName(), testCaseId, testCaseName);
    }


    /**
     * Run the test.
     *
     * @throws Exception something went wrong that the conformance suite could not handle
     */
    @Override
    protected void run() throws Exception
    {
        OMRSMetadataCollection metadataCollection = super.getMetadataCollection();
        String                 userId             = workPad.getLocalServerUserId();

        try
        {
            /*
             * Make the changes.  Each request returns the version of the instance that it created, and that
             * is the version that is looked for in the changes.
             */
            EntityDetail created;

            try
            {
                created = metadataCollection.addEntity(userId,
                                                       entityDef.getGUID(),
                                                       this.getAllPropertiesForInstance(userId, entityDef),
                                                       null,
                                                       null);
            }
            catch (FunctionNotSupportedException exception)
            {
                this.addNotSupportedAssertions();
                return;
            }

            createdEntities.add(created);

            Date fromTime = new Date(created.getCreateTime().getTime() - START_MARGIN);

            /*
             * Find out whether the changes are available before doing any more work.
             */
            try
            {
                metadataCollection.getInstanceChanges(userId, fromTime, null, 1);
            }
            catch (FunctionNotSupportedException exception)
            {
                this.addNotSupportedAssertions();
                return;
            }

            EntityDetail updated  = metadataCollection.updateEntityProperties(userId,
                                                                              created.getGUID(),
                                                                              this.getAllPropertiesForInstance(userId, entityDef));
            EntityDetail deleted  = null;
            EntityDetail restored = null;

            try
            {
                deleted  = metadataCollection.deleteEntity(userId, entityDef.getGUID(), entityDef.getName(), created.getGUID());
                restored = metadataCollection.restoreEntity(userId, created.getGUID());
            }
            catch (FunctionNotSupportedException exception)
            {
                super.addNotSupportedAssertion(assertion3, assertionMsg3, profileId, entityChanges);
                super.addNotSupportedAssertion(assertion4, assertionMsg4, profileId, entityChanges);
            }

            boolean classified = false;

            if (classificationDef != null)
            {
                try
                {
                    metadataCollection.classifyEntity(userId,
                                                      created.getGUID(),
                                                      classificationDef.getName(),
                                                      this.getAllPropertiesForInstance(userId, classificationDef));
                    classified = true;
                }
                catch (FunctionNotSupportedException exception)
                {
                    super.addNotSupportedAssertion(assertion5, assertionMsg5, profileId, classificationChanges);
                }
            }

            EntityDetail endOne       = null;
            EntityDetail endTwo       = null;
            Relationship relationship = null;

            if ((relationshipDef != null) && (endOneDef != null) && (endTwoDef != null))
            {
                try
                {
                    endOne = metadataCollection.addEntity(userId,
                                                          endOneDef.getGUID(),
                                                          this.getAllPropertiesForInstance(userId, endOneDef),
                                                          null,
                                                          null);
                    createdEntities.add(endOne);

                    endTwo = metadataCollection.addEntity(userId,
                                                          endTwoDef.getGUID(),
                                                          this.getAllPropertiesForInstance(userId, endTwoDef),
                                                          null,
                                                          null);
                    createdEntities.add(endTwo);

                    relationship = metadataCollection.addRelationship(userId,
                                                                      relationshipDef.getGUID(),
                                                                      this.getAllPropertiesForInstance(userId, relationshipDef),
                                                                      endOne.getGUID(),
                                                                      endTwo.getGUID(),
                                                                      null);
                    createdRelationships.add(relationship);
                }
                catch (FunctionNotSupportedException exception)
                {
                    super.addNotSupportedAssertion(assertion6, assertionMsg6, profileId, relationshipChanges);
                }
            }

            /*
             * Everything that changed, in one request.
             */
            long               start       = System.currentTimeMillis();
            InstanceChangeList changeList  = metadataCollection.getInstanceChanges(userId, fromTime, null, 0);
            long               elapsedTime = System.currentTimeMillis() - start;

            List<InstanceChange> changes = this.getChanges(changeList);

            InstanceChange createdChange = this.getChange(changes, TypeDefCategory.ENTITY_DEF, created.getGUID(), null, created.getVersion());

            verifyCondition(((createdChange != null) &&
                             (entityDef.getName().equals(createdChange.getTypeName())) &&
                             (createdChange.getChangeTime() != null) &&
                             (createdChange.getPreviousStatus() == null)),
                            assertion1,
                            testTypeName + assertionMsg1,
                            profileId,
                            entityChanges,
                            "getInstanceChanges",
                            elapsedTime);

            verifyCondition((this.getChange(changes, TypeDefCategory.ENTITY_DEF, created.getGUID(), null, updated.getVersion()) != null),
                            assertion2,
                            testTypeName + assertionMsg2,
                            profileId,
                            entityChanges);

            if ((deleted != null) && (restored != null))
            {
                InstanceChange deletedChange  = this.getChange(changes, TypeDefCategory.ENTITY_DEF, created.getGUID(), null, deleted.getVersion());
                InstanceChange restoredChange = this.getChange(changes, TypeDefCategory.ENTITY_DEF, created.getGUID(), null, restored.getVersion());

                verifyCondition(((deletedChange != null) && (deletedChange.getStatus() == InstanceStatus.DELETED)),
                                assertion3,
                                testTypeName + assertionMsg3,
                                profileId,
                                entityChanges);

                verifyCondition(((restoredChange != null) &&
                                 (restoredChange.getStatus() != InstanceStatus.DELETED) &&
                                 (restoredChange.getPreviousStatus() == InstanceStatus.DELETED)),
                                assertion4,
                                testTypeName + assertionMsg4,
                                profileId,
                                entityChanges);
            }

            if (classified)
            {
                verifyCondition((this.getChange(changes, TypeDefCategory.CLASSIFICATION_DEF, created.getGUID(), classificationDef.getName(), 0) != null),
                                assertion5,
                                testTypeName + assertionMsg5 + " (" + classificationDef.getName() + ")",
                                profileId,
                                classificationChanges);
            }

            if (relationship != null)
            {
                InstanceChange relationshipChange = this.getChange(changes, TypeDefCategory.RELATIONSHIP_DEF, relationship.getGUID(), null, relationship.getVersion());

                verifyCondition(((relationshipChange != null) &&
                                 (relationshipDef.getName().equals(relationshipChange.getTypeName())) &&
                                 (endOne.getGUID().equals(relationshipChange.getEntityOneGUID())) &&
                                 (endTwo.getGUID().equals(relationshipChange.getEntityTwoGUID()))),
                                assertion6,
                                testTypeName + assertionMsg6 + " (" + relationshipDef.getName() + ")",
                                profileId,
                                relationshipChanges);
            }

            /*
             * The order, and then the same period a change at a time.  The period now has an end, so that
             * both requests are answered from the same set of changes.
             */
            boolean oldestFirst    = true;
            Date    lastChangeTime = fromTime;

            for (InstanceChange change : changes)
            {
                if ((change.getChangeTime() == null) || (change.getChangeTime().before(lastChangeTime)))
                {
                    oldestFirst = false;
                }
                else
                {
                    lastChangeTime = change.getChangeTime();
                }
            }

            verifyCondition(((oldestFirst) && (! changes.isEmpty())),
                            assertion7,
                            testTypeName + assertionMsg7,
                            profileId,
                            followByWatermark);

            Date toTime = new Date(lastChangeTime.getTime() + 1);

            List<String> expectedChanges = this.getChangeKeys(this.getChanges(metadataCollection.getInstanceChanges(userId, fromTime, toTime, 0)));
            List<String> followedChanges = new ArrayList<>();

            Date    watermark     = fromTime;
            boolean watermarkMoves = true;
            int     requestCount  = 0;

            while ((watermark.before(toTime)) && (requestCount <= expectedChanges.size() + 1))
            {
                InstanceChangeList page = metadataCollection.getInstanceChanges(userId, watermark, toTime, 1);

                requestCount++;
                followedChanges.addAll(this.getChangeKeys(this.getChanges(page)));

                if ((page == null) || (page.getNextWatermark() == null) || (! page.getNextWatermark().after(watermark)))
                {
                    watermarkMoves = false;
                    break;
                }

                watermark = page.getNextWatermark();
            }

            verifyCondition(((watermarkMoves) && (expectedChanges.equals(followedChanges))),
                            assertion8,
                            testTypeName + assertionMsg8 + " (" + followedChanges.size() + " followed in " + requestCount + " requests, " + expectedChanges.size() + " expected)",
                            profileId,
                            followByWatermark);

            /*
             * Purge what was created, and ask for the same period again.
             */
            Set<String> purgedGUIDs = this.purgeInstances(metadataCollection, userId);

            if (purgedGUIDs.isEmpty())
            {
                super.addNotSupportedAssertion(assertion9, assertionMsg9, profileId, purgeRemovesChanges);
            }
            else
            {
                int remainingChanges = 0;

                for (InstanceChange change : this.getChanges(metadataCollection.getInstanceChanges(userId, fromTime, toTime, 0)))
                {
                    if (purgedGUIDs.contains(change.getInstanceGUID()))
                    {
                        remainingChanges++;
                    }
                }

                verifyCondition((remainingChanges == 0),
                                assertion9,
                                testTypeName + assertionMsg9 + " (" + remainingChanges + " returned)",
                                profileId,
                                purgeRemovesChanges);
            }
        }
        finally
        {
            this.purgeInstances(metadataCollection, userId);
        }

        super.setSuccessMessage("The changes to instances can be followed");
    }


    /**
     * The changes are not available, so none of the requirements are supported.
     */
    private void addNotSupportedAssertions()
    {
        super.addNotSupportedAssertion(assertion1, assertionMsg1, profileId, entityChanges);
        super.addNotSupportedAssertion(assertion5, assertionMsg5, profileId, classificationChanges);
        super.addNotSupportedAssertion(assertion6, assertionMsg6, profileId, relationshipChanges);
        super.addNotSupportedAssertion(assertion7, assertionMsg7, profileId, followByWatermark);
        super.addNotSupportedAssertion(assertion9, assertionMsg9, profileId, purgeRemovesChanges);
    }


    /**
     * Return the changes from a response as a list that is never null.
     *
     * @param changeList response from the repository
     * @return list of changes
     */
    private List<InstanceChange> getChanges(InstanceChangeList changeList)
    {
        List<InstanceChange> changes = new ArrayList<>();

        if ((changeList != null) && (changeList.getChanges() != null))
        {
            for (InstanceChange change : changeList.getChanges())
            {
                if (change != null)
                {
                    changes.add(change);
                }
            }
        }

        return changes;
    }


    /**
     * Look for a change.
     *
     * @param changes changes returned by the repository
     * @param category entity, relationship or classification
     * @param instanceGUID unique identifier of the entity or relationship (for a classification, of its entity)
     * @param classificationName name of the classification (null for an entity or relationship)
     * @param version version of the instance that the change created (0 for any version)
     * @return the change or null
     */
    private InstanceChange getChange(List<InstanceChange> changes,
                                     TypeDefCategory      category,
                                     String               instanceGUID,
                                     String               classificationName,
                                     long                 version)
    {
        for (InstanceChange change : changes)
        {
            if ((category == change.getInstanceCategory()) &&
                (instanceGUID.equals(change.getInstanceGUID())) &&
                ((classificationName == null) || (classificationName.equals(change.getClassificationName()))) &&
                ((version == 0) || (version == change.getVersion())))
            {
                return change;
            }
        }

        return null;
    }


    /**
     * Describe each change in a way that can be compared between requests.
     *
     * @param changes changes returned by the repository
     * @return a key for each change, in the order returned
     */
    private List<String> getChangeKeys(List<InstanceChange> changes)
    {
        List<String> keys = new ArrayList<>();

        for (InstanceChange change : changes)
        {
            keys.add(change.getInstanceCategory() + ":" + change.getInstanceGUID() + ":" + change.getClassificationName() + ":" + change.getVersion());
        }

        return keys;
    }


    /**
     * Remove the instances that this test created.  A repository that supports soft-delete needs the
     * instance to be deleted before it is purged; one that does not, purges it directly.
     *
     * @param metadataCollection repository under test
     * @param userId calling user
     * @return the unique identifiers of the instances that were purged
     */
    private Set<String> purgeInstances(OMRSMetadataCollection metadataCollection,
                                       String                 userId)
    {
        Set<String> purgedGUIDs = new HashSet<>();

        for (Relationship relationship : createdRelationships)
        {
            try
            {
                metadataCollection.deleteRelationship(userId, relationship.getType().getTypeDefGUID(), relationship.getType().getTypeDefName(), relationship.getGUID());
            }
            catch (Exception ignored)
            {
                /* soft-delete is not supported, or it is already deleted */
            }

            try
            {
                metadataCollection.purgeRelationship(userId, relationship.getType().getTypeDefGUID(), relationship.getType().getTypeDefName(), relationship.getGUID());
                purgedGUIDs.add(relationship.getGUID());
            }
            catch (Exception ignored)
            {
                /* best effort */
            }
        }

        createdRelationships.clear();

        for (EntityDetail entity : createdEntities)
        {
            try
            {
                metadataCollection.deleteEntity(userId, entity.getType().getTypeDefGUID(), entity.getType().getTypeDefName(), entity.getGUID());
            }
            catch (Exception ignored)
            {
                /* soft-delete is not supported, or it is already deleted */
            }

            try
            {
                metadataCollection.purgeEntity(userId, entity.getType().getTypeDefGUID(), entity.getType().getTypeDefName(), entity.getGUID());
                purgedGUIDs.add(entity.getGUID());
            }
            catch (Exception ignored)
            {
                /* best effort */
            }
        }

        createdEntities.clear();

        return purgedGUIDs;
    }
}
