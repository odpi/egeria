/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.repositoryservices.inmemory.repositoryconnector;


import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.OMRSDynamicTypeStore;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.*;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.AttributeTypeDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefCategory;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefGallery;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.RepositoryErrorException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * InMemoryOMRSMetadataStore provides the in memory store for the InMemoryRepositoryConnector.  As well as the
 * instances, it holds the types defined through the API, which, like the instances, last only as long as the server.
 */
class InMemoryOMRSMetadataStore implements OMRSDynamicTypeStore
{
    private final String               repositoryName;
    private final OMRSRepositoryHelper repositoryHelper;
    private final String               localMetadataCollectionId;

    private volatile Map<String, StoredEntity>       entityStore       = new HashMap<>();
    private volatile Map<String, StoredRelationship> relationshipStore = new HashMap<>();

    /*
     * Linked maps keep the types in the order they were first stored, and a replacement keeps its place.
     */
    private final Map<String, TypeDef>          typeDefStore          = new LinkedHashMap<>();
    private final Map<String, AttributeTypeDef> attributeTypeDefStore = new LinkedHashMap<>();

    private static final Logger log = LoggerFactory.getLogger(InMemoryOMRSMetadataStore.class);


    /**
     * Determine which classifications were active between the from and to date.
     *
     * @param fromTime starting time
     * @param toTime ending time
     * @param classifications instance version
     * @param versionEndTime time when this version was superseded
     * @return boolean flag - true means it is valid
     */
    static synchronized List<Classification> getClassificationsForInclusiveDate(String               classificationName,
                                                                                Date                 fromTime,
                                                                                Date                 toTime,
                                                                                List<Classification> classifications,
                                                                                Date                 versionEndTime)
    {
        if ((classifications != null) && (! classifications.isEmpty()))
        {
            List<Classification> results = new ArrayList<>();

            for (Classification classification : classifications)
            {
                if ((classification != null) && (classification.getName().equals(classificationName)))
                {
                    if (checkInclusiveDate(fromTime,
                                           toTime,
                                           classification,
                                           versionEndTime))
                    {
                        results.add(classification);
                    }
                }
            }

            if (! results.isEmpty())
            {
                return results;
            }
        }

        return null;
    }



    /**
     * Determine whether a version of an instance was in effect at any point in the window being asked about.
     * <br>
     * The window is [fromTime, toTime): fromTime inclusive and toTime exclusive, as the metadata collection
     * API defines them.  A version is in effect over [versionStartTime, versionEndTime) for the same reason -
     * the next version begins at the instant this one is superseded, so the two must not both claim that
     * instant.
     * <br>
     * So the version overlaps the window when it began before the window ended and had not already been
     * superseded when the window began.  Both boundaries only matter when the times land on the same
     * millisecond: rare against a database, routine against a store as quick as this one, which is why
     * getting them wrong went unnoticed.
     *
     * @param fromTime start of the window (inclusive); null means from the beginning of time
     * @param toTime end of the window (exclusive); null means up to now
     * @param instanceHeader the version being considered
     * @param versionEndTime when this version was superseded; null means it is still the current version
     * @return true if this version was in effect at some point during the window
     */
    static synchronized boolean checkInclusiveDate(Date                fromTime,
                                                   Date                toTime,
                                                   InstanceAuditHeader instanceHeader,
                                                   Date                versionEndTime)
    {
        Date versionStartTime = instanceHeader.getUpdateTime();

        if (versionStartTime == null)
        {
            versionStartTime = instanceHeader.getCreateTime();
        }

        /*
         * toTime is exclusive, so a version that began at exactly that instant was not yet in effect
         * during the window.
         */
        if ((toTime != null) && (! toTime.after(versionStartTime)))
        {
            return false;
        }

        /*
         * Never superseded, so it is still in effect and remains so for the rest of the window.
         */
        if (versionEndTime == null)
        {
            return true;
        }

        if (fromTime == null)
        {
            return true;
        }

        /*
         * fromTime is inclusive, so a version superseded at exactly that instant was already gone by the
         * time the window opened - the version that replaced it is the one in effect from then on.
         */
        return versionEndTime.after(fromTime);
    }


    /**
     * Constructor to initialize store.
     *
     * @param repositoryName name of this repository
     * @param repositoryHelper helper
     * @param localMetadataCollectionId identifier for this store's metadata collection
     */
    InMemoryOMRSMetadataStore(String               repositoryName,
                              OMRSRepositoryHelper repositoryHelper,
                              String               localMetadataCollectionId)
    {
        this.repositoryName = repositoryName;
        this.repositoryHelper = repositoryHelper;
        this.localMetadataCollectionId = localMetadataCollectionId;
    }


    /**
     * Return the entity identified by the guid.
     *
     * @param guid - unique identifier for the entity
     * @return entity object
     */
    synchronized EntityDetail  getEntity(String guid)
    {
        StoredEntity storedEntity = entityStore.get(guid);

        if (storedEntity != null)
        {
            return storedEntity.getEntity();
        }

        return null;
    }


    /**
     * Return the entity identified by the guid.
     *
     * @param guid - unique identifier for the entity
     * @return entity object
     */
    synchronized EntitySummary  getEntitySummary(String guid)
    {
        StoredEntity storedEntity = entityStore.get(guid);

        if (storedEntity != null)
        {
            if (storedEntity.getEntity() != null)
            {
                return storedEntity.getEntity();
            }
            else
            {
                return storedEntity.getEntityProxy();
            }
        }

        return null;
    }


    /**
     * Return the entity proxy identified by the guid.
     *
     * @param guid - unique identifier
     * @return entity proxy object
     */
    synchronized EntityProxy  getEntityProxy(String guid)
    {
        StoredEntity storedEntity = entityStore.get(guid);

        if (storedEntity != null)
        {
            return storedEntity.getEntityProxy();
        }

        return null;
    }


    /**
     * Return an entity store that contains entities as they were at the time supplied in the asOfTime
     * parameter
     *
     * @param asOfTime - time for the store (or null means now)
     * @return entity store for the requested time
     */
    synchronized Map<String, EntityDetail>  timeWarpEntityStore(Date asOfTime)
    {
        Map<String, EntityDetail>  timeWarpedEntityStore = new HashMap<>();

        for (StoredEntity storedEntity : entityStore.values())
        {
            EntityDetail entityDetail = storedEntity.getEntity(asOfTime);

            if (entityDetail != null)
            {
                timeWarpedEntityStore.put(entityDetail.getGUID(), entityDetail);
            }
        }

        return timeWarpedEntityStore;
    }


    /**
     * Return the relationship identified by the guid.
     *
     * @param guid - unique identifier for the relationship
     * @return relationship object
     */
    synchronized Relationship  getRelationship(String guid)
    {
        StoredRelationship storedRelationship = relationshipStore.get(guid);

        if (storedRelationship != null)
        {
            return storedRelationship.getRelationship();
        }

        return null;
    }


    /**
     * Return a relationship store that contains relationships as they were at the time supplied in the asOfTime
     * parameter
     *
     * @param asOfTime - time for the store (or null means now)
     * @return relationship store for the requested time
     */
    synchronized Map<String, Relationship>  timeWarpRelationshipStore(Date         asOfTime)
    {
        Map<String, Relationship>  timeWarpedRelationshipStore = new HashMap<>();

        for (StoredRelationship storedRelationship : relationshipStore.values())
        {
            Relationship relationship = storedRelationship.getRelationship(asOfTime);

            if (relationship != null)
            {
                timeWarpedRelationshipStore.put(relationship.getGUID(), relationship);
            }
        }

        return timeWarpedRelationshipStore;
    }


    /**
     * Create a new entity in the entity store.
     *
     * @param entity - new version of the entity
     * @return entity with potentially updated GUID
     * @throws RepositoryErrorException problem generating entity proxy - probably bad entity
     */
    synchronized EntityDetail createEntityInStore(EntityDetail entity) throws RepositoryErrorException
    {
        entity.setGUID(generateGUID(entity.getType().getTypeDefName(), entity.getGUID()));

        StoredEntity newStoredEntity = new StoredEntity(entity);

        /*
         * There is a small chance the randomly generated GUID will clash with an existing entity.
         * If this happens a new GUID is generated for the entity and the process repeats.
         */
        StoredEntity existingStoredEntity = entityStore.put(entity.getGUID(), newStoredEntity);

        while (existingStoredEntity != null)
        {
            entityStore.put(entity.getGUID(), existingStoredEntity);
            entity.setGUID(generateGUID(entity.getType().getTypeDefName(), UUID.randomUUID().toString()));
            newStoredEntity = new StoredEntity(entity);
            existingStoredEntity = entityStore.put(entity.getGUID(), newStoredEntity);
        }

        return entity;
    }


    /**
     * Create a GUID that includes the type name.  This is to help with debugging.
     *
     * @param typeName typeName of element.
     * @param guid random UUID.
     * @return composite GUID
     */
    private String generateGUID(String typeName,
                                String guid)
    {
        return typeName + "-" + guid;
    }


    /**
     * Create a new relationship in the relationship store.
     *
     * @param relationship - new version of the relationship
     * @return relationship with potentially updated GUID
     */
    synchronized Relationship createRelationshipInStore(Relationship relationship)
    {
        relationship.setGUID(generateGUID(relationship.getType().getTypeDefName(), relationship.getGUID()));

        StoredRelationship newStoredRelationship = new StoredRelationship(relationship);

        /*
         * There is a small chance the randomly generated GUID will clash with an existing relationship.
         * If this happens a new GUID is generated for the relationship and the process repeats.
         */
        StoredRelationship existingStoredRelationship = relationshipStore.put(relationship.getGUID(), newStoredRelationship);

        while (existingStoredRelationship != null)
        {
            relationshipStore.put(relationship.getGUID(), existingStoredRelationship);
            relationship.setGUID(generateGUID(relationship.getType().getTypeDefName(), UUID.randomUUID().toString()));
            newStoredRelationship = new StoredRelationship(relationship);
            existingStoredRelationship = relationshipStore.put(relationship.getGUID(), newStoredRelationship);
        }

        return relationship;
    }


    /**
     * Save an entity to the entity store.
     *
     * @param entityDetail - entity object to add
     * @throws RepositoryErrorException unable to create proxy
     */
    synchronized void addEntityToStore(EntityDetail entityDetail) throws RepositoryErrorException
    {
        StoredEntity storedEntity = entityStore.get(entityDetail.getGUID());

        if (storedEntity == null)
        {
            entityStore.put(entityDetail.getGUID(), new StoredEntity(entityDetail));
        }
        else
        {
            storedEntity.saveEntity(entityDetail);
        }
    }



    /**
     * Save an entity proxy to the entity store.
     *
     * @param entityProxy - entity proxy object to add
     */
    synchronized void addEntityProxyToStore(EntityProxy entityProxy)
    {
        StoredEntity storedEntity = entityStore.get(entityProxy.getGUID());

        if (storedEntity == null)
        {
            entityStore.put(entityProxy.getGUID(), new StoredEntity(entityProxy));
        }
        else
        {
            storedEntity.saveEntityProxy(entityProxy);
        }
    }


    /**
     * Save an entity proxy to the entity store.
     *
     * @param relationship - entity proxy object to add
     */
    synchronized void addRelationshipToStore(Relationship relationship)
    {
        StoredRelationship storedRelationship = relationshipStore.get(relationship.getGUID());

        if (storedRelationship == null)
        {
            relationshipStore.put(relationship.getGUID(), new StoredRelationship(relationship));
        }
        else
        {
            storedRelationship.saveRelationship(relationship);
        }
    }


    /**
     * Maintain a history of entities as they are stored into the entity store to ensure old version can be restored.
     * The history is maintained with the latest changes first in the list.
     *
     * @param entity - new version of the entity
     * @throws RepositoryErrorException problem generating entity proxy - probably bad entity
     */
    synchronized void updateEntityInStore(EntityDetail entity) throws RepositoryErrorException
    {
        StoredEntity storedEntity = entityStore.get(entity.getGUID());

        if (storedEntity == null)
        {
            entityStore.put(entity.getGUID(), new StoredEntity(entity));
        }
        else
        {
            storedEntity.saveEntity(entity);
        }
    }


    /**
     * Maintain a classification within the entity proxy.
     *
     * @param entityGUID unique identifier of entity
     * @param classification classification to update
     */
    synchronized void saveClassification(String          entityGUID,
                                         Classification  classification)
    {
        StoredEntity storedEntity = entityStore.get(entityGUID);

        if (storedEntity != null)
        {
           storedEntity.saveClassification(classification);
        }
    }


    /**
     * Maintain a classification within the entity.
     *
     * @param entityDetail entity
     * @param classificationName name of classification to remove
     */
    synchronized EntityDetail removeClassificationFromEntity(EntityDetail entityDetail,
                                                             String       classificationName)
    {
        StoredEntity storedEntity = entityStore.get(entityDetail.getGUID());

        if (storedEntity != null)
        {
            return storedEntity.removeClassificationFromEntity(classificationName);
        }

        return null;
    }


    /**
     * Maintain a classification within the entity proxy.
     *
     * @param entityProxy entity
     * @param classificationName name of classification to remove
     */
    synchronized Classification removeClassificationFromProxy(EntityProxy entityProxy,
                                                              String      classificationName)
    {
        StoredEntity storedEntity = entityStore.get(entityProxy.getGUID());

        if (storedEntity != null)
        {
            return storedEntity.removeClassificationFromEntityProxy(classificationName);
        }

        return null;
    }


    /**
     * Maintain a history of relationships as they are stored into the relationship store to ensure old version
     * can be restored.  The history is maintained with the latest changes first in the list.
     *
     * @param relationship - new version of the relationship
     */
    synchronized void updateRelationshipInStore(Relationship relationship)
    {
        StoredRelationship storedRelationship = relationshipStore.get(relationship.getGUID());

        if (storedRelationship == null)
        {
            relationshipStore.put(relationship.getGUID(), new StoredRelationship(relationship));
        }
        else
        {
            storedRelationship.saveRelationship(relationship);
        }
    }


    /**
     * Retrieve the previous version of a Relationship.  This is the first instance of this element that
     * appears in the history.
     *
     * @param guid - unique identifier for the required element
     * @return - previous version of this relationship - or null if not found
     */
    synchronized Relationship retrievePreviousVersionOfRelationship(String   guid)
    {
        StoredRelationship storedRelationship = relationshipStore.get(guid);

        if (storedRelationship != null)
        {
            return storedRelationship.retrievePreviousVersion();
        }

        return null;
    }


    /**
     * Retrieve the previous version of an Entity from the history store and restore it in the entity store.
     * This is the first instance of this element that appears in the history.
     *
     * @param guid - unique identifier for the required element
     * @return - previous version of this Entity - or null if not found
     */
    synchronized EntityDetail retrievePreviousVersionOfEntity(String   guid)
    {
        StoredEntity storedEntity = entityStore.get(guid);

        if (storedEntity != null)
        {
            return storedEntity.retrievePreviousVersion();
        }

        return null;
    }


    /**
     * Return the list of home classifications for an entity.
     *
     * @param guid unique identifier of the entity
     * @return list of classifications or null
     */
    synchronized List<Classification> getHomeClassifications(String guid)
    {
        StoredEntity storedEntity = entityStore.get(guid);

        if (storedEntity != null)
        {
            return storedEntity.getHomeClassifications();
        }

        return null;
    }


    /**
     * Return the versions of the instance that where active between the "from" and "to" times.
     *
     * @param guid unique identifier of the instance
     * @param fromTime starting time
     * @param toTime ending time
     * @param oldestFirst ordering
     * @return list of instance versions
     */
    synchronized List<EntityDetail> getEntityHistory(String  guid,
                                                     Date    fromTime,
                                                     Date    toTime,
                                                     boolean oldestFirst)
    {
        StoredEntity storedEntity = entityStore.get(guid);

        if (storedEntity == null)
        {
            return null;
        }

        return storedEntity.getEntityHistory(fromTime, toTime, oldestFirst);
    }


    /**
     * Return the versions of the instance that where active between the "from" and "to" times.
     *
     * @param guid unique identifier of the instance
     * @param classificationName name of the classification history to retrieve
     * @param fromTime starting time
     * @param toTime ending time
     * @param oldestFirst ordering
     * @return list of instance versions
     */
    synchronized List<Classification> getClassificationHistory(String  guid,
                                                               String  classificationName,
                                                               Date    fromTime,
                                                               Date    toTime,
                                                               boolean oldestFirst)
    {
        StoredEntity storedEntity = entityStore.get(guid);

        if (storedEntity == null)
        {
            return null;
        }

        return storedEntity.getClassificationHistory(classificationName, fromTime, toTime, oldestFirst);
    }


    /**
     * Return the versions of the instance that where active between the "from" and "to" times.
     *
     * @param guid unique identifier of the instance
     * @param fromTime starting time
     * @param toTime ending time
     * @param oldestFirst ordering
     * @return list of instance versions
     */
    synchronized  List<Relationship> getRelationshipHistory(String  guid,
                                                            Date    fromTime,
                                                            Date    toTime,
                                                            boolean oldestFirst)
    {
        StoredRelationship storedRelationship = relationshipStore.get(guid);

        if (storedRelationship == null)
        {
            return null;
        }

        return storedRelationship.getRelationshipHistory(fromTime, toTime, oldestFirst);
    }


    /**
     * Return the changes made to the repository in a period of time.  Each version of an entity, relationship
     * or classification that the store holds is a change.  A purged instance has been removed from the store
     * and so it does not appear.
     *
     * @param fromTime start of the period (inclusive) - null means from the earliest change
     * @param toTime end of the period (exclusive)
     * @return list of changes in no particular order
     */
    synchronized List<InstanceChange> getInstanceChanges(Date fromTime,
                                                         Date toTime)
    {
        List<InstanceChange> changes = new ArrayList<>();

        for (StoredEntity storedEntity : entityStore.values())
        {
            if ((storedEntity != null) && (storedEntity.entity != null))
            {
                /*
                 * The history has the latest version first.
                 */
                List<EntityDetail> versions = new ArrayList<>(storedEntity.entityHistory);

                Collections.reverse(versions);
                versions.add(storedEntity.entity);

                Map<String, Map<Long, Classification>> classificationVersions = new HashMap<>();
                EntityDetail                           previousVersion        = null;

                for (EntityDetail version : versions)
                {
                    if (version != null)
                    {
                        addInstanceChange(changes, TypeDefCategory.ENTITY_DEF, version.getGUID(), null, version, previousVersion, null, null, fromTime, toTime);

                        if (version.getClassifications() != null)
                        {
                            for (Classification classification : version.getClassifications())
                            {
                                if ((classification != null) && (classification.getName() != null))
                                {
                                    classificationVersions.computeIfAbsent(classification.getName(), name -> new TreeMap<>())
                                                          .put(classification.getVersion(), classification);
                                }
                            }
                        }

                        previousVersion = version;
                    }
                }

                for (String classificationName : classificationVersions.keySet())
                {
                    Classification previousClassification = null;

                    for (Classification classification : classificationVersions.get(classificationName).values())
                    {
                        addInstanceChange(changes, TypeDefCategory.CLASSIFICATION_DEF, storedEntity.entity.getGUID(), classificationName, classification, previousClassification, null, null, fromTime, toTime);

                        previousClassification = classification;
                    }
                }
            }
        }

        for (StoredRelationship storedRelationship : relationshipStore.values())
        {
            if ((storedRelationship != null) && (storedRelationship.relationship != null))
            {
                List<Relationship> versions = new ArrayList<>(storedRelationship.relationshipHistory);

                Collections.reverse(versions);
                versions.add(storedRelationship.relationship);

                Relationship previousVersion = null;

                for (Relationship version : versions)
                {
                    if (version != null)
                    {
                        addInstanceChange(changes,
                                          TypeDefCategory.RELATIONSHIP_DEF,
                                          version.getGUID(),
                                          null,
                                          version,
                                          previousVersion,
                                          (version.getEntityOneProxy() == null) ? null : version.getEntityOneProxy().getGUID(),
                                          (version.getEntityTwoProxy() == null) ? null : version.getEntityTwoProxy().getGUID(),
                                          fromTime,
                                          toTime);

                        previousVersion = version;
                    }
                }
            }
        }

        return changes;
    }


    /**
     * Add the change that created a version of an instance to the list of changes, if it was made in the
     * requested period.
     *
     * @param changes list to add to
     * @param instanceCategory entity, relationship or classification
     * @param instanceGUID unique identifier of the entity or relationship
     * @param classificationName name of the classification, or null
     * @param version version of the instance
     * @param previousVersion the version it replaced, or null
     * @param entityOneGUID end one of a relationship, or null
     * @param entityTwoGUID end two of a relationship, or null
     * @param fromTime start of the period (inclusive) - null means from the earliest change
     * @param toTime end of the period (exclusive)
     */
    private static void addInstanceChange(List<InstanceChange> changes,
                                          TypeDefCategory      instanceCategory,
                                          String               instanceGUID,
                                          String               classificationName,
                                          InstanceAuditHeader  version,
                                          InstanceAuditHeader  previousVersion,
                                          String               entityOneGUID,
                                          String               entityTwoGUID,
                                          Date                 fromTime,
                                          Date                 toTime)
    {
        Date changeTime = (version.getUpdateTime() != null) ? version.getUpdateTime() : version.getCreateTime();

        if ((changeTime == null) ||
                ((fromTime != null) && (changeTime.before(fromTime))) ||
                ((toTime != null) && (! changeTime.before(toTime))))
        {
            return;
        }

        InstanceChange change = new InstanceChange();

        change.setInstanceCategory(instanceCategory);
        change.setInstanceGUID(instanceGUID);
        change.setClassificationName(classificationName);
        change.setTypeName((version.getType() == null) ? null : version.getType().getTypeDefName());
        change.setVersion(version.getVersion());
        change.setChangeTime(changeTime);
        change.setStatus(version.getStatus());
        change.setUpdatedBy((version.getUpdatedBy() != null) ? version.getUpdatedBy() : version.getCreatedBy());
        change.setMetadataCollectionId(version.getMetadataCollectionId());
        change.setEntityOneGUID(entityOneGUID);
        change.setEntityTwoGUID(entityTwoGUID);
        change.setLastOperationId(version.getLastOperationId());
        change.setEffectiveFromTime(getEffectiveFromTime(version));
        change.setEffectiveToTime(getEffectiveToTime(version));

        if (previousVersion != null)
        {
            change.setPreviousStatus(previousVersion.getStatus());
            change.setPreviousEffectiveFromTime(getEffectiveFromTime(previousVersion));
            change.setPreviousEffectiveToTime(getEffectiveToTime(previousVersion));
        }

        changes.add(change);
    }


    /**
     * Return the time that an instance is effective from.
     *
     * @param instance entity, relationship or classification
     * @return date, or null
     */
    private static Date getEffectiveFromTime(InstanceAuditHeader instance)
    {
        InstanceProperties properties = getInstanceProperties(instance);

        return (properties == null) ? null : properties.getEffectiveFromTime();
    }


    /**
     * Return the time that an instance is effective to.
     *
     * @param instance entity, relationship or classification
     * @return date, or null
     */
    private static Date getEffectiveToTime(InstanceAuditHeader instance)
    {
        InstanceProperties properties = getInstanceProperties(instance);

        return (properties == null) ? null : properties.getEffectiveToTime();
    }


    /**
     * Return the properties of an instance.
     *
     * @param instance entity, relationship or classification
     * @return properties, or null
     */
    private static InstanceProperties getInstanceProperties(InstanceAuditHeader instance)
    {
        if (instance instanceof EntityDetail entityDetail)
        {
            return entityDetail.getProperties();
        }
        else if (instance instanceof Relationship relationship)
        {
            return relationship.getProperties();
        }
        else if (instance instanceof Classification classification)
        {
            return classification.getProperties();
        }

        return null;
    }


    /**
     * Remove all record of an entity - including its history.
     *
     * @param guid - entity to remove
     */
    synchronized void purgeEntityFromStore(String guid)
    {
        StoredEntity storedEntity = entityStore.get(guid);

        if (storedEntity != null)
        {
            entityStore.remove(guid);
        }
    }


    /**
     * Remove a relationship from the active store and add it to the history store.
     * This occurs when an entity is deleted.
     *
     * @param relationship - relationship to remove
     */
    synchronized void removeRelationshipFromStore(Relationship     relationship)
    {
        StoredRelationship storedRelationship = relationshipStore.get(relationship.getGUID());

        if (storedRelationship == null)
        {
            storedRelationship = new StoredRelationship(relationship);

            relationshipStore.put(relationship.getGUID(), storedRelationship);
        }

        storedRelationship.purgeRelationship();
    }


    /**
     * Remove a reference relationship from the active store and add it to the history store.
     *
     * @param guid - relationship to remove
     */
    synchronized void purgeRelationshipFromStore(String guid)
    {
        StoredRelationship storedRelationship = relationshipStore.get(guid);

        if (storedRelationship != null)
        {
            relationshipStore.remove(guid);
        }
    }


    /**
     * Save a type definition, replacing any previous version of it.
     *
     * @param typeDef type definition to store
     */
    @Override
    public synchronized void saveTypeDef(TypeDef typeDef)
    {
        typeDefStore.put(typeDef.getGUID(), typeDef.cloneFromSubclass());
    }


    /**
     * Save an attribute type definition, replacing any previous version of it.
     *
     * @param attributeTypeDef attribute type definition to store
     */
    @Override
    public synchronized void saveAttributeTypeDef(AttributeTypeDef attributeTypeDef)
    {
        attributeTypeDefStore.put(attributeTypeDef.getGUID(), attributeTypeDef.cloneFromSubclass());
    }


    /**
     * Remove a type definition.  Nothing happens if it is not stored.
     *
     * @param typeDefGUID unique identifier of the type definition
     * @param typeDefName unique name of the type definition
     */
    @Override
    public synchronized void removeTypeDef(String typeDefGUID,
                                           String typeDefName)
    {
        typeDefStore.remove(typeDefGUID);
    }


    /**
     * Remove an attribute type definition.  Nothing happens if it is not stored.
     *
     * @param attributeTypeDefGUID unique identifier of the attribute type definition
     * @param attributeTypeDefName unique name of the attribute type definition
     */
    @Override
    public synchronized void removeAttributeTypeDef(String attributeTypeDefGUID,
                                                    String attributeTypeDefName)
    {
        attributeTypeDefStore.remove(attributeTypeDefGUID);
    }


    /**
     * Return all the stored type definitions in the order they were first stored.
     *
     * @return gallery of stored types, or null if there are none
     */
    @Override
    public synchronized TypeDefGallery getStoredTypes()
    {
        if (typeDefStore.isEmpty() && attributeTypeDefStore.isEmpty())
        {
            return null;
        }

        TypeDefGallery typeDefGallery = new TypeDefGallery();

        if (! typeDefStore.isEmpty())
        {
            List<TypeDef> typeDefs = new ArrayList<>();

            for (TypeDef typeDef : typeDefStore.values())
            {
                typeDefs.add(typeDef.cloneFromSubclass());
            }

            typeDefGallery.setTypeDefs(typeDefs);
        }

        if (! attributeTypeDefStore.isEmpty())
        {
            List<AttributeTypeDef> attributeTypeDefs = new ArrayList<>();

            for (AttributeTypeDef attributeTypeDef : attributeTypeDefStore.values())
            {
                attributeTypeDefs.add(attributeTypeDef.cloneFromSubclass());
            }

            typeDefGallery.setAttributeTypeDefs(attributeTypeDefs);
        }

        return typeDefGallery;
    }


    /**
     * Return whether the store holds any instance of the type, in any version and any status.  The history of
     * each instance is searched as well as its current version, so a type that an instance was retyped from
     * still counts, as does a classification that has since been removed from an entity that is still stored.
     *
     * @param typeDefGUID unique identifier of the type definition
     * @param typeDefName unique name of the type definition
     * @return boolean
     */
    @Override
    public synchronized boolean isTypeDefInstantiated(String typeDefGUID,
                                                      String typeDefName)
    {
        for (StoredEntity storedEntity : entityStore.values())
        {
            if ((storedEntity != null) && (storedEntity.usesType(typeDefGUID)))
            {
                return true;
            }
        }

        for (StoredRelationship storedRelationship : relationshipStore.values())
        {
            if ((storedRelationship != null) && (storedRelationship.usesType(typeDefGUID)))
            {
                return true;
            }
        }

        return false;
    }


    /**
     * Return whether an instance header is of the type.
     *
     * @param instanceHeader instance to test - may be null
     * @param typeDefGUID unique identifier of the type definition
     * @return boolean
     */
    private static boolean isOfType(InstanceAuditHeader instanceHeader,
                                    String              typeDefGUID)
    {
        return (instanceHeader != null) &&
               (instanceHeader.getType() != null) &&
               (typeDefGUID.equals(instanceHeader.getType().getTypeDefGUID()));
    }


    /**
     * Return whether an entity, or any of its classifications, is of the type.
     *
     * @param entitySummary entity or proxy to test - may be null
     * @param typeDefGUID unique identifier of the type definition
     * @return boolean
     */
    private static boolean isEntityOrClassificationOfType(EntitySummary entitySummary,
                                                          String        typeDefGUID)
    {
        if (entitySummary != null)
        {
            if (isOfType(entitySummary, typeDefGUID))
            {
                return true;
            }

            if (entitySummary.getClassifications() != null)
            {
                for (Classification classification : entitySummary.getClassifications())
                {
                    if (isOfType(classification, typeDefGUID))
                    {
                        return true;
                    }
                }
            }
        }

        return false;
    }


    /**
     * Provides storage for an entity, its proxy and classifications.  It is proactively keeping the stored entity
     * and entity proxy up-to-date with the latest known classifications.
     */
    private class StoredEntity
    {
        private final Map<String, HomeClassification> homeClassifications = new HashMap<>();
        private final List<EntityDetail>              entityHistory       = new ArrayList<>();

        /*
         * The time that each snapshot of the entity became the current one.  An update to the entity creates a
         * new version and its update time is the start of the snapshot.  A change to a classification creates a
         * snapshot with the same entity version and update time - the time kept here is what tells an asOfTime
         * query which of them was current.  The snapshots are identified by object, not by value.
         */
        private final Map<EntityDetail, Date>         snapshotStartTimes  = new IdentityHashMap<>();

        private EntityDetail entity = null;
        private EntityProxy  entityProxy = null;

        /**
         * Constructor for when the first element stored is an entity
         *
         * @param entity first version of the entity
         */
        StoredEntity(EntityDetail entity) throws RepositoryErrorException
        {
            saveEntity(entity);
        }


        /**
         * Constructor for when the first element stored is an entity proxy.
         *
         * @param entityProxy first version of the entity proxy
         */
        StoredEntity(EntityProxy entityProxy)
        {
            saveEntityProxy(entityProxy);
        }


        /**
         * Return whether any version of the entity, its proxy or any of their classifications is of the type.
         *
         * @param typeDefGUID unique identifier of the type definition
         * @return boolean
         */
        synchronized boolean usesType(String typeDefGUID)
        {
            if (isEntityOrClassificationOfType(entity, typeDefGUID) || isEntityOrClassificationOfType(entityProxy, typeDefGUID))
            {
                return true;
            }

            for (EntityDetail entityVersion : entityHistory)
            {
                if (isEntityOrClassificationOfType(entityVersion, typeDefGUID))
                {
                    return true;
                }
            }

            for (HomeClassification homeClassification : homeClassifications.values())
            {
                if ((homeClassification != null) && (isOfType(homeClassification.getHomeClassification(), typeDefGUID)))
                {
                    return true;
                }
            }

            return false;
        }


        /**
         * Retrieve and save any classifications that belong to the local metadata collection.
         *
         * @param entitySummary header of either an entity or an entity proxy
         */
        private synchronized void saveHomeClassifications(EntitySummary entitySummary)
        {
            List<Classification>  entityClassifications = entitySummary.getClassifications();

            if (entityClassifications != null)
            {
                for (Classification classification : entityClassifications)
                {
                    saveHomeClassification(classification);
                }
            }
        }


        /**
         * If the classification is part of the home metadata collection, save it to home metadata collections.
         *
         * @param classification potential classification to save
         */
        private synchronized void saveHomeClassification(Classification classification)
        {
            if (classification != null)
            {
                if ((classification.getMetadataCollectionId() == null) || (classification.getMetadataCollectionId().equals(localMetadataCollectionId)))
                {
                    HomeClassification existingHomeClassification = homeClassifications.get(classification.getName());

                    if (existingHomeClassification != null)
                    {
                        existingHomeClassification.saveClassification(classification);
                    }
                    else
                    {
                        HomeClassification homeClassification = new HomeClassification(classification);

                        homeClassifications.put(classification.getName(), homeClassification);
                    }
                }
            }
        }


        /**
         * Ensure any home classifications are added to the entity/entity proxy.
         *
         * @param entitySummary entity/entity proxy
         */
        private synchronized void addHomeClassifications(EntitySummary entitySummary)
        {
            if (! homeClassifications.isEmpty())
            {
                if (entitySummary.getClassifications() == null)
                {
                    entitySummary.setClassifications(getHomeClassifications());
                }
                else
                {
                    /*
                     * Need to merge the two classification lists
                     */
                    Map<String, Classification> mergedList = new HashMap<>();

                    for (String homeClassificationName : homeClassifications.keySet())
                    {
                        Classification classification = homeClassifications.get(homeClassificationName).getHomeClassification();

                        if (classification != null)
                        {
                            mergedList.put(homeClassificationName, classification);
                        }
                    }

                    for (Classification entityClassification : entitySummary.getClassifications())
                    {
                        Classification existingClassification = mergedList.put(entityClassification.getName(), entityClassification);

                        if ((existingClassification != null) &&
                                    (existingClassification.getVersion() > entityClassification.getVersion()))
                        {
                            mergedList.put(entityClassification.getName(), existingClassification);
                        }
                    }

                    entitySummary.setClassifications(new ArrayList<>(mergedList.values()));
                }
            }
        }


        /**
         * Return the home classifications for this instance.
         *
         * @return list of classifications or null
         */
        synchronized List<Classification> getHomeClassifications()
        {
            if (! homeClassifications.isEmpty())
            {
                List<Classification> results = new ArrayList<>();

                for (String homeClassificationName : homeClassifications.keySet())
                {
                    Classification homeClassification = homeClassifications.get(homeClassificationName).getHomeClassification();
                    if (homeClassification != null)
                    {
                        results.add(homeClassification);
                    }
                }

                return results;
            }

            return null;
        }


        /**
         * Remove the classification from the entity
         *
         * @param classificationName classification to remove
         */
        synchronized EntityDetail removeClassificationFromEntity(String classificationName)
        {
            final String methodName = "removeClassificationFromEntity";

            HomeClassification homeClassification = homeClassifications.get(classificationName);

            if (homeClassification != null)
            {
                homeClassification.deleteClassification(null);
            }

            try
            {
                EntityDetail updatedEntity = repositoryHelper.deleteClassificationFromEntity(repositoryName,
                                                                                             entity,
                                                                                             classificationName,
                                                                                             methodName);

                this.saveEntity(updatedEntity);
            }
            catch (Exception error)
            {
                // No action required
                log.info(error.toString());
            }

            return this.entity;
        }


        /**
         * Remove the classification from the entity
         *
         * @param classificationName classification to remove
         */
        synchronized Classification removeClassificationFromEntityProxy(String classificationName)
        {
            final String methodName = "removeClassificationFromEntityProxy";

            Classification removedClassification = null;

            HomeClassification homeClassification = homeClassifications.get(classificationName);

            if (homeClassification != null)
            {
                removedClassification = homeClassification.getHomeClassification();
            }

            if ((removedClassification == null) && (this.entity != null))
            {
                try
                {
                    removedClassification = repositoryHelper.getClassificationFromEntity(repositoryName, this.entity, classificationName, methodName);
                }
                catch (Exception error)
                {
                    // No action required
                    log.info(error.toString());
                }
            }

            if ((removedClassification == null) && (this.entityProxy != null))
            {
                try
                {
                    removedClassification = repositoryHelper.getClassificationFromEntity(repositoryName, this.entityProxy, classificationName, methodName);
                }
                catch (Exception error)
                {
                    // No action required
                    log.info(error.toString());
                }
            }

            if (homeClassification != null)
            {
                homeClassification.deleteClassification(removedClassification);
            }

            if (this.entity != null)
            {
                try
                {
                    EntityDetail updatedEntity = repositoryHelper.deleteClassificationFromEntity(repositoryName,
                                                                                                this.entity,
                                                                                                classificationName,
                                                                                                methodName);
                    this.saveEntity(updatedEntity);
                }
                catch (Exception error)
                {
                    // No action required
                    log.info(error.toString());
                }
            }

            if (this.entityProxy != null)
            {
                try
                {
                    EntityProxy updatedProxy = repositoryHelper.deleteClassificationFromEntity(repositoryName,
                                                                                               this.entityProxy,
                                                                                               classificationName,
                                                                                               methodName);
                    this.saveEntityProxy(updatedProxy);
                }
                catch (Exception error)
                {
                    // No action required
                    log.info(error.toString());
                }
            }

            return removedClassification;
        }


        /**
         * Return the entity identified by the guid.
         *
         * @param entity entity object
         * @throws RepositoryErrorException problem forming entity proxy
         */
        synchronized void saveEntity(EntityDetail entity) throws RepositoryErrorException
        {
            saveHomeClassifications(entity);

            /*
             * The test of the version is >= to ensure updates to classifications (that do not change the entity version) are stored.
             * The history contains the intermediate versions of the entity caused by classification changes.
             */
            if ((this.entity == null) || (entity.getVersion() >= this.entity.getVersion()))
            {
                Date snapshotStartTime = getInstanceTime(entity);

                if (this.entity != null)
                {
                    if (entity.getVersion() == this.entity.getVersion())
                    {
                        /*
                         * Only the classifications have changed, so the entity's own times say nothing about when
                         * this snapshot became current.  A classification that was added or updated carries the
                         * time.  If none is later than the snapshot being replaced, a classification was removed
                         * and that happened now.
                         */
                        Date previousStartTime        = getSnapshotStartTime(this.entity);
                        Date latestClassificationTime = getLatestClassificationTime(entity);

                        if ((latestClassificationTime != null) && ((previousStartTime == null) || (latestClassificationTime.after(previousStartTime))))
                        {
                            snapshotStartTime = latestClassificationTime;
                        }
                        else
                        {
                            snapshotStartTime = new Date();
                        }
                    }

                    entityHistory.add(0, this.entity);
                }

                this.entity = new EntityDetail(entity);

                if (snapshotStartTime != null)
                {
                    snapshotStartTimes.put(this.entity, snapshotStartTime);
                }
            }

            addHomeClassifications(this.entity);

            this.entityProxy = repositoryHelper.getNewEntityProxy(repositoryName, this.entity);
        }


        /**
         * Save an entity proxy - this may come from a relationship - or from a classification
         *
         * @param entityProxy entity proxy
         */
        synchronized void saveEntityProxy(EntityProxy entityProxy)
        {
            /*
             * The proxy is saved if it is not older than the stored proxy.  Note the entity proxy may (temporarily)
             * be a later version than the entity.  However, the entity should catch up through replication
             * within the cohort (as long as events are flowing).
             */
            saveHomeClassifications(entityProxy);

            if ((this.entityProxy == null) || (entityProxy.getVersion() >= this.entityProxy.getVersion()))
            {
                this.entityProxy = new EntityProxy(entityProxy);
            }

            addHomeClassifications(this.entityProxy);

            if (this.entity != null)
            {
                addHomeClassifications(this.entity);
            }
        }


        /**
         * Save a classification to the entities (and HomeClassifications if needed).
         *
         * @param classification classification to save
         */
        synchronized void saveClassification(Classification classification)
        {
            final String methodName = "saveClassification";

            if (classification != null)
            {
                saveHomeClassification(classification);

                if (this.entity != null)
                {
                    this.entity = repositoryHelper.addClassificationToEntity(repositoryName, this.entity, new Classification(classification), methodName);
                }

                if (this.entityProxy != null)
                {
                    this.entityProxy = repositoryHelper.addClassificationToEntity(repositoryName, this.entityProxy, new Classification(classification), methodName);
                }
            }
        }


        /**
         * Return the entity identified by the guid.
         *
         * @return entity object
         */
        synchronized EntityDetail  getEntity()
        {
            return entity;
        }


        /**
         * Return the entity proxy.
         *
         * @return entity proxy object
         */
        synchronized EntityProxy  getEntityProxy()
        {
            return entityProxy;
        }


        /**
         * Return the time that a snapshot of the entity became the current one.
         *
         * @param snapshot a snapshot held in this stored entity
         * @return the recorded time, or the entity's update (or create) time if none was recorded
         */
        private Date getSnapshotStartTime(EntityDetail snapshot)
        {
            Date snapshotStartTime = snapshotStartTimes.get(snapshot);

            return (snapshotStartTime != null) ? snapshotStartTime : getInstanceTime(snapshot);
        }


        /**
         * Return the time that a version of an instance was created.
         *
         * @param instance entity or classification
         * @return update time, or the create time for a first version
         */
        private Date getInstanceTime(InstanceAuditHeader instance)
        {
            return (instance.getUpdateTime() != null) ? instance.getUpdateTime() : instance.getCreateTime();
        }


        /**
         * Return the time of the most recent change to the classifications that an entity carries.
         *
         * @param snapshot entity
         * @return time, or null if it has no classifications
         */
        private Date getLatestClassificationTime(EntityDetail snapshot)
        {
            Date latestTime = null;

            if (snapshot.getClassifications() != null)
            {
                for (Classification classification : snapshot.getClassifications())
                {
                    if (classification != null)
                    {
                        Date classificationTime = getInstanceTime(classification);

                        if ((classificationTime != null) && ((latestTime == null) || (classificationTime.after(latestTime))))
                        {
                            latestTime = classificationTime;
                        }
                    }
                }
            }

            return latestTime;
        }


        /**
         * Retrieve the version that was active in the repository at a particular time.
         *
         * @param asOfTime time to use on the query
         * @return selected instance
         */
        synchronized EntityDetail getEntity(Date asOfTime)
        {
            if (asOfTime == null)
            {
                return getEntity();
            }

            if (this.entity != null)
            {
                /*
                 * The requested time is before the element was created.
                 */
                if (asOfTime.before(entity.getCreateTime()))
                {
                    return null;
                }

                /*
                 * The element has never been updated so the initial version is still valid.
                 */
                if ((entity.getUpdateTime() == null) && (entityHistory.isEmpty()))
                {
                    return entity;
                }

                if (! asOfTime.before(getSnapshotStartTime(entity)))
                {
                    /*
                     * The asOfTime is within the window of when this instance is valid.
                     */
                    return entity;
                }
            }

            for (EntityDetail historicalEntity : entityHistory)
            {
                Date snapshotStartTime = getSnapshotStartTime(historicalEntity);

                if ((snapshotStartTime == null) || (! asOfTime.before(snapshotStartTime)))
                {
                    /*
                     * The asOfTime is within the window of when this instance was valid.  The snapshots made
                     * by classification changes are checked along with the versions of the entity, so that the
                     * entity is returned with the classifications it had at the time.
                     */
                    return historicalEntity;
                }
            }

            return null;
        }


        /**
         * Return the instances that match the history.
         *
         * @param fromTime starting time
         * @param toTime ending time
         * @param oldestFirst ordering of results
         * @return list of versions of this relationship
         */
        synchronized List<EntityDetail> getEntityHistory(Date    fromTime,
                                                         Date    toTime,
                                                         boolean oldestFirst)
        {
            List<EntityDetail> historyResults = new ArrayList<>();

            /*
             * Do not have a full entity
             */
            if (this.entity == null)
            {
                return null;
            }

            if ((toTime != null) && (! toTime.after(this.entity.getCreateTime())))
            {
                /*
                 * The entity is known - but the query time is from before the instance existed.
                 *
                 * "toTime" is exclusive, so a request ending exactly at the create time asks for the
                 * entity as it was up to the instant it came into existence - which is to say, when there
                 * was nothing.  Testing with before() alone answers that request as though the entity
                 * were already there.  It only shows up when the caller takes its timestamp in the same
                 * millisecond as the create: rare against a database, routine against a store this quick.
                 */
                return null;
            }

            /*
             * The current version of the entity is in range.
             */
            if (checkInclusiveDate(fromTime, toTime, this.entity, null))
            {
                historyResults.add(this.entity);
            }

            if (! this.entityHistory.isEmpty())
            {
                /*
                 * The period when an instance is active is from its updateTime to the updateTime of the next element.
                 * The entityHistory has the latest version first.
                 */
                Date followingUpdateTime = this.entity.getUpdateTime();

                for (EntityDetail historicalInstance : this.entityHistory)
                {
                    if (checkInclusiveDate(fromTime, toTime, historicalInstance, followingUpdateTime))
                    {
                        if (oldestFirst)
                        {
                            /*
                             * Add to the front
                             */
                            historyResults.add(0, historicalInstance);
                        }
                        else
                        {
                            /*
                             * Add to the back
                             */
                            historyResults.add(historicalInstance);
                        }
                    }

                    followingUpdateTime = historicalInstance.getUpdateTime();
                }
            }

            return historyResults;
        }


        /**
         * Return the instances that match the history.
         *
         * @param classificationName name of the classification history to retrieve
         * @param fromTime starting time
         * @param toTime ending time
         * @param oldestFirst ordering of results
         * @return list of versions of this relationship
         */
        synchronized List<Classification> getClassificationHistory(String  classificationName,
                                                                   Date    fromTime,
                                                                   Date    toTime,
                                                                   boolean oldestFirst)
        {
            /*
             * Do not have a full entity
             */
            if (this.entity == null)
            {
                return null;
            }

            if ((toTime != null) && (! toTime.after(this.entity.getCreateTime())))
            {
                /*
                 * The entity is known - but the query time is from before the instance existed.
                 */
                return null;
            }

            /*
             * The current version of the entity is in range.
             */
            Map<Long, Classification> historyMap = new HashMap<>();

            List<Classification> matches = getClassificationsForInclusiveDate(classificationName,
                                                                              fromTime,
                                                                              toTime,
                                                                              this.entity.getClassifications(),
                                                                              null);

            if (matches != null)
            {
                for (Classification match : matches)
                {
                    historyMap.put(match.getVersion(), match);
                }
            }

            if (! this.entityHistory.isEmpty())
            {
                /*
                 * The period when an instance is active is from its updateTime to the updateTime of the next element.
                 * The entityHistory has the latest version first.
                 */
                Date followingUpdateTime = this.entity.getUpdateTime();

                for (EntityDetail historicalInstance : this.entityHistory)
                {
                    matches = getClassificationsForInclusiveDate(classificationName,
                                                                 fromTime,
                                                                 toTime,
                                                                 historicalInstance.getClassifications(),
                                                                 followingUpdateTime);

                    if (matches != null)
                    {
                        for (Classification match : matches)
                        {
                            historyMap.put(match.getVersion(), match);
                        }
                    }

                    followingUpdateTime = historicalInstance.getUpdateTime();
                }
            }

            if (! historyMap.isEmpty())
            {
                List<Classification> historyResults = new ArrayList<>();

                for (Long version : historyMap.keySet())
                {
                    if (oldestFirst)
                    {
                        /*
                         * Add to the front
                         */
                        historyResults.add(historyMap.get(version));
                    }
                    else
                    {
                        /*
                         * Add to the back
                         */
                        historyResults.add(0, historyMap.get(version));
                    }
                }

                return historyResults;
            }

            return null;
        }


        /**
         * Retrieve the previous version of the instance.
         *
         * @return first element in the history
         */
        synchronized EntityDetail retrievePreviousVersion()
        {
            if (! entityHistory.isEmpty())
            {
                /*
                 * A copy, not the stored object.  undoEntityUpdate() takes the previous version and calls
                 * incrementVersion() on it, which updates it in place - so handing out the list's own
                 * object rewrites the history entry instead of building a new version from it.  The
                 * version that was undone back to would disappear from the history and be replaced by a
                 * duplicate of the new current version.
                 */
                return new EntityDetail(entityHistory.get(0));
            }

            return null;
        }


        /**
         * Class used to store and manage a single home classification.
         */
        private static class HomeClassification
        {
            volatile Classification latestClassification;
            volatile long           deletedVersionNumber = 0;


            /**
             * Constructor always includes the first version of the classification.
             *
             * @param classification classification to save
             */
            HomeClassification(Classification classification)
            {
                this.latestClassification = new Classification(classification);
            }


            /**
             * Return the saved classification (if any)
             *
             * @return active classification or null if the classification has been deleted
             */
            synchronized Classification getHomeClassification()
            {
                return this.latestClassification;
            }


            /**
             * Save an update to the classification.
             *
             * @param classification latest version of the classification
             */
            synchronized void saveClassification(Classification classification)
            {
                if (this.latestClassification == null)
                {
                    if (classification.getVersion() > this.deletedVersionNumber)
                    {
                        this.latestClassification = classification;
                    }
                }
                else
                {
                    if (classification.getVersion() > this.latestClassification.getVersion())
                    {
                        this.latestClassification = classification;
                    }
                }
            }


            /**
             * Remove the classification.  Care is take to retain the deleted version number to
             * be able to distinguish between a late update request and a restore request.
             *
             * @param classification optional classification from the caller
             */
            synchronized void deleteClassification(Classification classification)
            {
                if (this.latestClassification != null)
                {
                    this.deletedVersionNumber = this.latestClassification.getVersion();
                    this.latestClassification = null;
                }

                if (classification != null)
                {
                    if (classification.getVersion() > this.deletedVersionNumber)
                    {
                        this.deletedVersionNumber = classification.getVersion();
                    }
                }
            }
        }
    }


    /**
     * Class to manage the storage of relationships.
     */
    private class StoredRelationship
    {
        private final List<Relationship> relationshipHistory = new ArrayList<>();

        private volatile Relationship relationship         = null;
        private volatile Date         unilateralDeleteTime = null;


        /**
         * StoredRelationship is constructed with a valid relationship.  It may not be version 1.
         *
         * @param relationship first relationship
         */
        StoredRelationship(Relationship relationship)
        {
            saveRelationship(relationship);
        }


        /**
         * Return whether any version of the relationship is of the type.
         *
         * @param typeDefGUID unique identifier of the type definition
         * @return boolean
         */
        synchronized boolean usesType(String typeDefGUID)
        {
            if (isOfType(relationship, typeDefGUID))
            {
                return true;
            }

            for (Relationship relationshipVersion : relationshipHistory)
            {
                if (isOfType(relationshipVersion, typeDefGUID))
                {
                    return true;
                }
            }

            return false;
        }


        /**
         * Save the new instance in the store and move the current instance to the front of the history.
         *
         * @param relationship new instance
         */
        synchronized void saveRelationship(Relationship relationship)
        {
            if (this.relationship != null)
            {
                this.relationshipHistory.add(0, this.relationship);
            }

            this.relationship = refreshRelationshipProxies(relationship);
        }


        /**
         * Remove the current version of the instance.  The history is still in place.
         **/
        synchronized void purgeRelationship()
        {
            if (this.relationship != null)
            {
                this.relationshipHistory.add(this.relationship);
                this.unilateralDeleteTime = new Date();
            }

            this.relationship = null;
        }


        /**
         * Retrieve the current instance.
         *
         * @return selected instance
         */
        synchronized Relationship getRelationship()
        {
            if (relationship != null)
            {
                return refreshRelationshipProxies(this.relationship);
            }

            return relationship;
        }


        /**
         * Retrieve the version that was active in the repository at a particular time.
         *
         * @param asOfTime time to use on the query
         * @return selected instance
         */
        synchronized Relationship getRelationship(Date asOfTime)
        {
            if (asOfTime == null)
            {
                return getRelationship();
            }

            if (this.relationship != null)
            {
                /*
                 * The requested time is before the element was created.
                 */
                if (asOfTime.before(relationship.getCreateTime()))
                {
                    return null;
                }

                /*
                 * The element has never been updated so the initial version is still valid.
                 */
                if (relationship.getUpdateTime() == null)
                {
                    return relationship;
                }

                if ((asOfTime.equals(relationship.getUpdateTime())) || (asOfTime.after(relationship.getUpdateTime())))
                {
                    /*
                     * The asOfTime is within the window of when this instance is valid.
                     */
                    return relationship;
                }
            }

            for (Relationship historicalRelationship : relationshipHistory)
            {
                if (historicalRelationship.getUpdateTime() == null)
                {
                    /*
                     * This is the first version of the instance.
                     */
                    return historicalRelationship;
                }

                if ((asOfTime.equals(historicalRelationship.getUpdateTime())) || (asOfTime.after(historicalRelationship.getUpdateTime())))
                {
                    /*
                     * The asOfTime is within the window of when this instance was valid.
                     */
                    return historicalRelationship;
                }
            }

            return null;
        }


        /**
         * Return the instances that match the history.
         *
         * @param fromTime starting time
         * @param toTime ending time
         * @param oldestFirst ordering of results
         * @return list of versions of this relationship
         */
        synchronized List<Relationship> getRelationshipHistory(Date    fromTime,
                                                               Date    toTime,
                                                               boolean oldestFirst)
        {
            List<Relationship> historyResults = new ArrayList<>();
            Date               followingUpdateTime;

            /*
             * Do not have a relationship
             */
            if (this.relationship == null)
            {
                return null;
            }

            if ((toTime != null) && (! toTime.after(this.relationship.getCreateTime())))
            {
                /*
                 * The relationship is known - but the query time is from before the instance existed.
                 */
                return null;
            }

            if (unilateralDeleteTime != null)
            {
                /*
                 * Unilateral delete set when a linked entity is deleted.
                 */
                if (fromTime.after(unilateralDeleteTime))
                {
                    /*
                     * The relationship has been purged before the "fromTime".
                     */
                    return null;
                }

                followingUpdateTime = unilateralDeleteTime;
            }
            else
            {
                if (checkInclusiveDate(fromTime, toTime, this.relationship, null))
                {
                    /*
                     * The current version of the relationship is in range.
                     */
                    historyResults.add(this.relationship);
                }

                followingUpdateTime = this.relationship.getUpdateTime();
            }

            if (! this.relationshipHistory.isEmpty())
            {
                /*
                 * The period when an instance is active is from its updateTime to the updateTime of the next element.
                 * The relationshipHistory has the latest version first.
                 */
                for (Relationship historicalInstance : this.relationshipHistory)
                {
                    if (checkInclusiveDate(fromTime, toTime, historicalInstance, followingUpdateTime))
                    {
                        if (oldestFirst)
                        {
                            /*
                             * Add to the front
                             */
                            historyResults.add(0, historicalInstance);
                        }
                        else
                        {
                            /*
                             * Add to the back
                             */
                            historyResults.add(historicalInstance);
                        }
                    }

                    followingUpdateTime = historicalInstance.getUpdateTime();
                }
            }

            return historyResults;
        }


        /**
         * Retrieve the previous version of the instance.
         *
         * @return first element in the history
         */
        synchronized Relationship retrievePreviousVersion()
        {
            if (! relationshipHistory.isEmpty())
            {
                /*
                 * A copy - see the note in the entity version of this method for what happens otherwise.
                 */
                return new Relationship(relationshipHistory.get(0));
            }

            return null;
        }


        /**
         * Ensure a returned relationship is a clone of a stored value and contains the latest proxies for its ends.
         *
         * @param storedRelationship relationship retrieved from one of the relationship stores.
         * @return a cloned relationship with the latest proxies.
         */
        private synchronized Relationship refreshRelationshipProxies(Relationship storedRelationship)
        {
            if (storedRelationship != null)
            {
                Relationship result = new Relationship(storedRelationship);

                StoredEntity storedEntity = entityStore.get(storedRelationship.getEntityOneProxy().getGUID());

                if (storedEntity != null)
                {
                    result.setEntityOneProxy(storedEntity.getEntityProxy());
                }

                storedEntity = entityStore.get(storedRelationship.getEntityTwoProxy().getGUID());

                if (storedEntity != null)
                {
                    result.setEntityTwoProxy(storedEntity.getEntityProxy());
                }

                return result;
            }

            return null;
        }
    }
}
