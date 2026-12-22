/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.commonservices.repositoryhandler;

import org.odpi.openmetadata.commonservices.ffdc.InvalidParameterHandler;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.OMRSMetadataCollection;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.HistorySequencingOrder;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.MatchCriteria;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.PrimitivePropertyValue;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.PrimitiveDefCategory;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefSummary;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.*;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.EndMatchCriteria;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchClassifications;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyCondition;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.ClassificationErrorException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * RepositoryHandler issues common calls to the open metadata repository to retrieve and store metadata.  It converts the
 * repository service exceptions into access service exceptions.  It is also responsible for validating provenance
 * and ensuring elements are only returned if they have appropriate effectivity dates.  If no effectivity date is passed as a parameter,
 * then the time is assumed to be now. If a null effectivity date is supplied then it is set to "any".
 */
public class RepositoryHandler
{
    private static final String consolidatedDuplicateLinkName = "ConsolidatedDuplicateLink";
    private static final String peerDuplicateLink             = "PeerDuplicateLink";

    private final InvalidParameterHandler invalidParameterHandler;
    private final RepositoryErrorHandler  errorHandler;
    private final OMRSRepositoryHelper    repositoryHelper;
    private final OMRSMetadataCollection  metadataCollection;
    private final int                     maxPageSize;
    private final AuditLog                auditLog;

    private static final Logger log = LoggerFactory.getLogger(RepositoryHandler.class);


    /**
     * The most conflicts between the classifications of peer duplicates that are remembered as having been reported.
     */
    private static final int maxReportedConflicts = 1000;

    /**
     * The conflicts between the classifications of peer duplicates that have been reported on the audit log.  The oldest
     * is forgotten when the limit is reached, so that the memory used is bounded.
     */
    private final Set<String> reportedConflicts = Collections.newSetFromMap(Collections.synchronizedMap(new LinkedHashMap<>()
    {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest)
        {
            return size() > maxReportedConflicts;
        }
    }));


    /**
     * Construct the basic handler with information needed to call the repository services and report any error.
     *
     * @param auditLog           logging destination
     * @param repositoryHelper   helper class for manipulating OMRS objects
     * @param errorHandler       generates error messages and exceptions
     * @param metadataCollection access to the repository content.
     * @param maxPageSize        maximum number of instances that can be returned on a single call
     */
    public RepositoryHandler(AuditLog               auditLog,
                             OMRSRepositoryHelper   repositoryHelper,
                             RepositoryErrorHandler errorHandler,
                             OMRSMetadataCollection metadataCollection,
                             int                    maxPageSize)
    {
        this.auditLog = auditLog;
        this.repositoryHelper = repositoryHelper;
        this.errorHandler = errorHandler;
        this.metadataCollection = metadataCollection;
        this.maxPageSize = maxPageSize;
        this.invalidParameterHandler = new InvalidParameterHandler();

        invalidParameterHandler.setMaxPagingSize(maxPageSize);
    }


    /**
     * Return a flag to indicate whether the effectivity dates in the properties of an element indicate that the element is not
     * effective at the supplied effectiveTime.  If a null effectiveTime is supplied then it is assumed to be "any".
     * <br>
     * The window is half open - effective from the start date inclusive, up to but not including the end date - which is what
     * the two properties say they mean: effectiveFromTime is "the date/time that this instance should start to be used" and
     * effectiveToTime is "the date/time that this instance should no longer be used".  An instance is therefore in effect at
     * its from date and out of effect at its to date.  An unset date is the open ended case at that end.
     * <br>
     * This matters beyond the single instant it describes, because the same window is now expressed as a repository query in
     * getEffectivitySearchProperties() so that the rows can be excluded before they are paged.  The two have to agree, or the
     * answer would depend on which of them happened to be applied.
     *
     * @param properties    properties from the element
     * @param effectiveTime time to measure effectivity against
     *
     * @return boolean - true = element is effective; false = element not effective
     */
    boolean isCorrectEffectiveTime(InstanceProperties properties,
                                   Date               effectiveTime)
    {
        if (effectiveTime == null)
        {
            return true;
        }

        if (properties == null)
        {
            return true;
        }

        if ((properties.getEffectiveFromTime() != null) && (effectiveTime.before(properties.getEffectiveFromTime())))
        {
            return false;
        }

        return ! ((properties.getEffectiveToTime() != null) && (! effectiveTime.before(properties.getEffectiveToTime())));
    }


    /**
     * Express the effectivity window as a repository query, so that instances which are not in effect are
     * never returned rather than being returned and discarded.
     * <br>
     * The shape is dictated by the open ended cases.  An unset date means "no bound at this end", so each end
     * is a nested group of "the date is unset OR it compares as required", and the two groups are combined
     * with ALL.  Written as a flat set of conditions instead, an instance with no effectivity dates at all -
     * which is most of them - would fail to match and vanish from every result.
     * <br>
     * The comparisons match isCorrectEffectiveTime() above: from is inclusive, to is exclusive.
     *
     * @param effectiveTime the time the caller wants results to be in effect at, or null for any
     * @return search properties, or null when the caller did not ask for a particular time
     */
    private SearchProperties getEffectivitySearchProperties(Date effectiveTime)
    {
        if (effectiveTime == null)
        {
            return null;
        }

        List<PropertyCondition> conditions = new ArrayList<>();

        conditions.add(this.getEffectivityBound(OpenMetadataProperty.EFFECTIVE_FROM_TIME.name,
                                                PropertyComparisonOperator.LTE,
                                                effectiveTime));
        conditions.add(this.getEffectivityBound(OpenMetadataProperty.EFFECTIVE_TO_TIME.name,
                                                PropertyComparisonOperator.GT,
                                                effectiveTime));

        SearchProperties searchProperties = new SearchProperties();

        searchProperties.setConditions(conditions);
        searchProperties.setMatchCriteria(MatchCriteria.ALL);

        return searchProperties;
    }


    /**
     * Build one end of the effectivity window: the date is unset, or it compares to the moment as required.
     *
     * @param propertyName header property holding the date
     * @param operator how a date that is set should compare to the moment
     * @param effectiveTime moment of interest
     * @return a condition holding the nested "unset or compares" group
     */
    private PropertyCondition getEffectivityBound(String                     propertyName,
                                                  PropertyComparisonOperator operator,
                                                  Date                       effectiveTime)
    {
        PropertyCondition unset = new PropertyCondition();

        unset.setProperty(propertyName);
        unset.setOperator(PropertyComparisonOperator.IS_NULL);

        PrimitivePropertyValue dateValue = new PrimitivePropertyValue();

        dateValue.setPrimitiveDefCategory(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_DATE);
        dateValue.setPrimitiveValue(effectiveTime.getTime());

        PropertyCondition compared = new PropertyCondition();

        compared.setProperty(propertyName);
        compared.setOperator(operator);
        compared.setValue(dateValue);

        List<PropertyCondition> eitherWay = new ArrayList<>();

        eitherWay.add(unset);
        eitherWay.add(compared);

        SearchProperties nested = new SearchProperties();

        nested.setConditions(eitherWay);
        nested.setMatchCriteria(MatchCriteria.ANY);

        PropertyCondition bound = new PropertyCondition();

        bound.setNestedConditions(nested);

        return bound;
    }


    /**
     * Validate that the supplied GUID is for a real entity and map exceptions if not.
     *
     * @param userId            user making the request.
     * @param guid              unique identifier of the entity.
     * @param guidParameterName name of parameter that passed the guid
     * @param entityTypeName    expected type of asset.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param methodName        name of method called.
     *
     * @return retrieved entity
     *
     * @throws InvalidParameterException  entity not known/not effective
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public EntityDetail validateEntityGUID(String userId,
                                           String guid,
                                           String guidParameterName,
                                           String entityTypeName,
                                           Date   asOfTime,
                                           String methodName) throws InvalidParameterException,
                                                                     UserNotAuthorizedException,
                                                                     PropertyServerException
    {
        final String localMethodName = "validateEntityGUID";

        try
        {
            EntityDetail entity;

            if (asOfTime == null)
            {
                entity = metadataCollection.getEntityDetail(userId, guid);
            }
            else
            {
                entity = metadataCollection.getEntityDetail(userId, guid, asOfTime);
            }

            if (entity != null)
            {
                errorHandler.validateInstanceType(entity, entityTypeName, methodName, localMethodName);
            }
            
            return entity;
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.EntityNotKnownException error)
        {
            errorHandler.handleUnknownEntity(error, guid, entityTypeName, methodName, guidParameterName);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.EntityProxyOnlyException error)
        {
            errorHandler.handleEntityProxy(error, guid, entityTypeName, methodName, guidParameterName);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (InvalidParameterException error)
        {
            throw error;
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Validate an entity retrieved from the repository is suitable for the requester.
     * There are three considerations: (1) Are the effectivity dates in the entity's properties indicating that this entity
     * is effective at this time? (2) If the entity is a memento (ie it has the Memento classification attached) then it should only be
     * returned if the request is for lineage. (3) If the entity is a known duplicate (ie it has the KnownDuplicate classification attached)
     * and this request is not for duplicate processing then retrieve and combine the duplicate entities.
     * When the duplicate entities are combined, the latest version of each classification is used.  If the peers disagree on the
     * values of a classification, the conflict is reported on the audit log.  The combined entity keeps the identity (header) of
     * the requested entity, and takes its properties from the most recently updated peer.
     *
     * @param userId calling user
     * @param entity retrieved entity
     * @param entityTypeName unique name for type of entity
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime   time when the examined elements must be effective
     * @param methodName calling method
     * @return entity to return to the caller - or null to mean the retrieved entity is not appropriate for the caller
     * @throws InvalidParameterException bad parameter
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException problem accessing the repository services
     */
    public EntityDetail validateRetrievedEntity(String               userId,
                                                EntityDetail         entity,
                                                String               entityTypeName,
                                                List<InstanceStatus> limitResultsByStatus,
                                                Date                 asOfTime,
                                                SequencingOrder      sequencingOrder,
                                                String               sequencingPropertyName,
                                                boolean              forLineage,
                                                boolean              forDuplicateProcessing,
                                                Date                 effectiveTime,
                                                String               methodName) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        return this.validateRetrievedEntity(userId,
                                            entity,
                                            entityTypeName,
                                            limitResultsByStatus,
                                            asOfTime,
                                            sequencingOrder,
                                            sequencingPropertyName,
                                            forLineage,
                                            forDuplicateProcessing,
                                            effectiveTime,
                                            new HashSet<>(),
                                            methodName);
    }


    /**
     * Validate an entity retrieved from the repository is suitable for the requester, and report which entities are
     * represented by the result.  The combined view of a set of peer duplicates keeps the unique identifier of the
     * requested entity, so a caller that is working through a list of entities can not tell from the results alone that
     * two of them are views of the same set of peers.
     *
     * @param userId calling user
     * @param entity retrieved entity
     * @param entityTypeName unique name for type of entity
     * @param limitResultsByStatus list of statuses to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime   time when the examined elements must be effective
     * @param combinedGUIDs the unique identifiers of the entities that have been combined into the result are added to this set
     * @param methodName calling method
     * @return entity to return to the caller - or null to mean the retrieved entity is not appropriate for the caller
     * @throws InvalidParameterException bad parameter
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException problem accessing the repository services
     */
    private EntityDetail validateRetrievedEntity(String               userId,
                                                 EntityDetail         entity,
                                                 String               entityTypeName,
                                                 List<InstanceStatus> limitResultsByStatus,
                                                 Date                 asOfTime,
                                                 SequencingOrder      sequencingOrder,
                                                 String               sequencingPropertyName,
                                                 boolean              forLineage,
                                                 boolean              forDuplicateProcessing,
                                                 Date                 effectiveTime,
                                                 Set<String>          combinedGUIDs,
                                                 String               methodName) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        if (entity == null)
        {
            log.debug("no supplied entity");
            return null;
        }

        DuplicateEntityIterator duplicateEntityIterator = new DuplicateEntityIterator(this,
                                                                                      errorHandler,
                                                                                      invalidParameterHandler,
                                                                                      userId,
                                                                                      entity,
                                                                                      entityTypeName,
                                                                                      limitResultsByStatus,
                                                                                      asOfTime,
                                                                                      sequencingOrder,
                                                                                      sequencingPropertyName,
                                                                                      forLineage,
                                                                                      forDuplicateProcessing,
                                                                                      effectiveTime,
                                                                                      methodName);

        /*
         * This may be the original entity, the consolidated entity or null if the entity should be ignored.
         * The subsequent call to duplicateEntityIterator.morePeersToReceive() will only return true if
         * there is no consolidated entity and the entity has peer duplicates.
         */
        EntityDetail resultingEntity = duplicateEntityIterator.getNextPeer();

        if ((resultingEntity != null) && (duplicateEntityIterator.morePeersToReceive()))
        {
            log.debug("Deduping");

            /*
             * Consolidating the classification across the peer entities.  The combined entity keeps the header of the
             * requested entity: the caller asked for this entity by its unique identifier, and any update it makes from
             * this view is addressed to that identifier.  Only the properties are taken from the latest peer.
             */
            resultingEntity = new EntityDetail(resultingEntity);

            EntityDetail latestPeer = resultingEntity;

            Map<String, Classification> classificationMap = new HashMap<>();

            /*
             * These values are accumulated so that any conflict between the classifications of the peers can be reported on the audit log.
             */
            List<String> peerGUIDs                  = new ArrayList<>();
            Set<String>  conflictingClassifications = new HashSet<>();

            peerGUIDs.add(entity.getGUID());

            /*
             * Begin by filling the classification map with the classifications from the original entity
             */
            if (entity.getClassifications() != null)
            {
                for (Classification classification : entity.getClassifications())
                {
                    if (classification != null)
                    {
                        classificationMap.put(classification.getName(), classification);
                    }
                }
            }

            /*
             * The aim of this process is to take the latest classification of the peers
             */
            while (duplicateEntityIterator.morePeersToReceive())
            {
                EntityDetail peerEntity = duplicateEntityIterator.getNextPeer();

                if (peerEntity != null)
                {
                    peerGUIDs.add(peerEntity.getGUID());

                    /*
                     * Use the properties of the latest entity
                     */
                    latestPeer = getLatest(latestPeer, peerEntity);

                    if (peerEntity.getClassifications() != null)
                    {
                        for (Classification peerClassification : peerEntity.getClassifications())
                        {
                            if (peerClassification != null)
                            {
                                Classification existingClassification = classificationMap.get(peerClassification.getName());

                                if (existingClassification == null)
                                {
                                    classificationMap.put(peerClassification.getName(), peerClassification);
                                }
                                else
                                {
                                    /*
                                     * Two of the peers have the same classification attached.  If their properties do not match then the
                                     * choice made below is hiding a difference between the peers and so it is reported on the audit log
                                     * once all the peers have been processed.  The Anchors classification is not compared because it
                                     * describes where each peer is attached rather than what it is: two peers that are their own
                                     * anchors always have different values.
                                     */
                                    if ((! OpenMetadataType.ANCHORS_CLASSIFICATION.typeName.equals(peerClassification.getName())) &&
                                        (! sameClassificationValues(existingClassification, peerClassification)))
                                    {
                                        conflictingClassifications.add(peerClassification.getName());
                                    }

                                    if (errorHandler.validateIsLatestUpdate(existingClassification, peerClassification))
                                    {
                                        classificationMap.put(peerClassification.getName(), peerClassification);
                                    }
                                }
                            }
                        }
                    }
                }
            }

            resultingEntity.setProperties(latestPeer.getProperties());
            resultingEntity.setClassifications(new ArrayList<>(classificationMap.values()));

            combinedGUIDs.addAll(peerGUIDs);

            if ((! conflictingClassifications.isEmpty()) && (this.isNewConflict(peerGUIDs, conflictingClassifications)))
            {
                auditLog.logMessage(methodName,
                                    RepositoryHandlerAuditCode.ENTITY_DEDUP_CLASSIFICATION_CONFLICT.getMessageDefinition(conflictingClassifications.toString(),
                                                                                                                        peerGUIDs.toString(),
                                                                                                                        resultingEntity.getGUID(),
                                                                                                                        methodName));
            }
        }

        if (log.isDebugEnabled())
        {
            if (resultingEntity == null)
            {
                log.debug("no resulting entity");
            }
            else
            {
                log.debug("Resulting entity: " + resultingEntity.getGUID());
            }
        }

        return resultingEntity;
    }


    /**
     * Determine whether a conflict between the classifications of a set of peer duplicates still needs to be reported.
     * The peers are combined each time that any of them is retrieved, so without this check the same conflict is reported
     * on every retrieval.
     *
     * @param peerGUIDs unique identifiers of the peers, in any order
     * @param conflictingClassifications names of the classifications with conflicting values
     * @return true if this conflict has not been reported (recently) by this repository handler
     */
    private boolean isNewConflict(List<String> peerGUIDs,
                                  Set<String>  conflictingClassifications)
    {
        return reportedConflicts.add(new TreeSet<>(peerGUIDs) + ":" + new TreeSet<>(conflictingClassifications));
    }


    /**
     * Compare the property values of two classifications of the same name that are attached to different peer duplicate entities.
     * The audit header values (such as the update time) are ignored because they naturally differ between two independently
     * maintained copies of the same classification: it is only a difference in the values that the caller needs to know about.
     *
     * @param existingClassification classification already selected for the deduplicated entity
     * @param peerClassification classification of the same name from another peer
     * @return true if both classifications hold the same values
     */
    private boolean sameClassificationValues(Classification existingClassification,
                                             Classification peerClassification)
    {
        if (existingClassification.getProperties() == null)
        {
            return (peerClassification.getProperties() == null);
        }

        return existingClassification.getProperties().equals(peerClassification.getProperties());
    }


    /**
     * Validate a relationship retrieved from the repository is suitable for the requester.
     * There are two considerations: (1) Are the effectivity dates in the relationship's properties indicating that this relationship
     * is effective at this time? (2) is the type of the relationship correct.
     *
     * @param relationship retrieved relationship
     * @param relationshipTypeName unique name for type of relationship
     * @param effectiveTime   time when the examined elements must be effective
     * @param methodName calling method
     * @return relationship to return to the caller - or null to mean the retrieved relationship is not appropriate for the caller
     */
    public Relationship validateRetrievedRelationship(Relationship relationship,
                                                      String       relationshipTypeName,
                                                      Date         effectiveTime,
                                                      String       methodName)
    {
        if (relationship == null)
        {
            log.debug("no supplied relationship");
            return null;
        }

        if ((isCorrectEffectiveTime(relationship.getProperties(), effectiveTime) &&
                (errorHandler.isInstanceATypeOf(relationship, relationshipTypeName, methodName))))
        {
            return relationship;
        }

        log.debug("invalid relationship");
        return null;
    }



    /**
     * Use the dates in the entities and return the one that was last updated most recently.
     * If the dates are equal, then compare GUIDs in order to always retrieve the same entity (no matter
     * which of the entities is the current and which is the new one).  Only the properties of the returned
     * entity are used in the combined view; its header stays that of the requested entity.
     *
     * @param currentEntity current entity
     * @param newEntity next peer entity
     * @return latest values
     */
    private EntityDetail getLatest(EntityDetail currentEntity, EntityDetail newEntity)
    {
        Date currentLastUpdate = currentEntity.getUpdateTime();

        if (currentLastUpdate == null)
        {
            currentLastUpdate = currentEntity.getCreateTime();
        }

        Date newLastUpdate = newEntity.getUpdateTime();

        if (newLastUpdate == null)
        {
            newLastUpdate = newEntity.getCreateTime();
        }

        if(currentLastUpdate.equals(newLastUpdate))
        {
            if(currentEntity.getGUID().compareTo(newEntity.getGUID()) >= 0)
            {
                return currentEntity;
            }
            else
            {
                return newEntity;
            }
        }

        if (currentLastUpdate.before(newLastUpdate))
        {
            return new EntityDetail(newEntity);
        }

        return currentEntity;
    }


    /**
     * Filter entity results that do not match the caller's criteria.  If all entities are filtered out, an empty list is
     * returned to show that the caller can issue another retrieve if more elements are needed.
     * Where deduplication resolves more than one of the retrieved entities to the same consolidated (or combined) entity,
     * that entity appears only once in the results.
     *
     * @param userId calling user
     * @param retrievedEntities list of entities retrieved from the repositories
     * @param expectedEntityTypeName type name to validate
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime  effective time to match against
     * @param methodName calling method
     *
     * @return matching entities
     * @throws InvalidParameterException bad parameters
     * @throws UserNotAuthorizedException unexpected security error
     * @throws PropertyServerException logic error
     */
    private List<EntityDetail> validateEntities(String               userId,
                                                List<EntityDetail>   retrievedEntities,
                                                String               expectedEntityTypeName,
                                                List<InstanceStatus> limitResultsByStatus,
                                                Date                 asOfTime,
                                                SequencingOrder      sequencingOrder,
                                                String               sequencingPropertyName,
                                                boolean              forLineage,
                                                boolean              forDuplicateProcessing,
                                                Date                 effectiveTime,
                                                String               methodName) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        /*
         * The retrieved GUIDs are the GUIDs returned by the repositories.  The returned GUIDs are the GUIDs of the entities
         * that are passed back to the caller.  These two sets are different when deduplication is in play because two or more
         * peer duplicates from the repositories resolve to the same consolidated (or combined) entity.  Both sets are needed:
         * the first prevents the same retrieved entity being validated twice; the second prevents the same deduplicated entity
         * appearing more than once in the results.
         * The combined GUIDs are needed because the combined view of a set of peers keeps the GUID of the entity that was
         * requested.  Once one of the peers has been returned, the others are already represented in the results.
         */
        Set<String> retrievedGUIDs = new HashSet<>();
        Set<String> returnedGUIDs  = new HashSet<>();
        Set<String> combinedGUIDs  = new HashSet<>();

        if (retrievedEntities != null)
        {
            List<EntityDetail> results = new ArrayList<>();

            for (EntityDetail entity : retrievedEntities)
            {
                if (entity != null)
                {
                    if (combinedGUIDs.contains(entity.getGUID()))
                    {
                        log.debug("Skipping entity since already combined into the view of one of its peers");
                    }
                    else if (! retrievedGUIDs.contains(entity.getGUID()))
                    {
                        /*
                         * Only validate an entity once.
                         */
                        retrievedGUIDs.add(entity.getGUID());

                        EntityDetail validatedEntity = this.validateRetrievedEntity(userId,
                                                                                    entity,
                                                                                    expectedEntityTypeName,
                                                                                    limitResultsByStatus,
                                                                                    asOfTime,
                                                                                    sequencingOrder,
                                                                                    sequencingPropertyName,
                                                                                    forLineage,
                                                                                    forDuplicateProcessing,
                                                                                    effectiveTime,
                                                                                    combinedGUIDs,
                                                                                    methodName);

                        if (validatedEntity != null)
                        {
                            if (returnedGUIDs.add(validatedEntity.getGUID()))
                            {
                                results.add(validatedEntity);
                            }
                            else
                            {
                                log.debug("Skipping entity since already returned - because using consolidated entities");
                            }
                        }
                        else
                        {
                            log.debug("Skipping entity since unavailable for some reason");
                        }
                    }
                    else
                    {
                        log.debug("Skipping entity since already retrieved");
                    }
                }
            }

            if (log.isDebugEnabled())
            {
                log.debug(results.size() + " entities returned");
            }

            return results;
        }

        if (log.isDebugEnabled())
        {
            log.debug("No entities returned");
        }

        return null;
    }



    /**
     * Filter relationship results that do not match the caller's criteria.  If all entities are filtered out, an empty list is
     * returned to show that the caller can issue another retrieve if more elements are needed.
     *
     * @param retrievedRelationships list of entities retrieved from the repositories
     * @param expectedRelationshipTypeName type name to validate
     * @param effectiveTime  effective time to match against
     * @param methodName calling method
     *
     * @return matching relationships
     */
    private List<Relationship> validateRelationships(List<Relationship> retrievedRelationships,
                                                     String             expectedRelationshipTypeName,
                                                     Date               effectiveTime,
                                                     String             methodName)
    {
        Set<String> acceptedGUIDs = new HashSet<>();

        if (retrievedRelationships != null)
        {
            List<Relationship> results = new ArrayList<>();

            for (Relationship relationship : retrievedRelationships)
            {
                if (relationship != null)
                {
                    Relationship validatedRelationship = this.validateRetrievedRelationship(relationship,
                                                                                            expectedRelationshipTypeName,
                                                                                            effectiveTime,
                                                                                            methodName);

                    if (validatedRelationship != null)
                    {
                        if (! acceptedGUIDs.contains(validatedRelationship.getGUID()))
                        {
                            acceptedGUIDs.add(validatedRelationship.getGUID());
                            results.add(validatedRelationship);
                        }
                        else
                        {
                            log.debug("Skipping relationship since already retrieved - because using consolidated entities");
                        }
                    }
                    else
                    {
                        log.debug("Skipping relationship since unavailable for some reason");
                    }
                }
            }

            if (log.isDebugEnabled())
            {
                log.debug(results.size() + " entities returned");
            }

            return results;
        }

        if (log.isDebugEnabled())
        {
            log.debug("No entities returned");
        }

        return null;
    }


    /**
     * Return an entity whatever its status, including one that has been soft-deleted - or null if the
     * repository does not hold it at all.
     * <br>
     * This is what the delete and purge paths need.  Every other retrieval here answers "give me the
     * entity as it stands", and a soft-deleted entity does not stand: those calls are right to refuse it.
     * A purge, though, exists precisely to remove an entity that has already been deleted, so it has to be
     * able to read the thing it is about to remove.  isEntityKnown() on the metadata collection is the
     * call defined to return DELETED instances, so the purge path uses it rather than asking for a
     * point-in-time view and relying on that view being lenient about deleted instances.
     *
     * @param userId user making the request
     * @param guid unique identifier of the entity
     * @param methodName name of method called
     * @return retrieved entity, or null if the repository does not hold it
     * @throws UserNotAuthorizedException security access problem
     * @throws PropertyServerException problem accessing property server
     */
    public EntityDetail getEntityIncludingDeleted(String userId,
                                                  String guid,
                                                  String methodName) throws UserNotAuthorizedException,
                                                                            PropertyServerException
    {
        final String localMethodName = "getEntityIncludingDeleted";

        try
        {
            return metadataCollection.isEntityKnown(userId, guid);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Return a relationship whatever its status, including one that has been soft-deleted - or null if the
     * repository does not hold it at all.  See {@link #getEntityIncludingDeleted(String, String, String)}
     * for why the purge path needs this.
     *
     * @param userId user making the request
     * @param guid unique identifier of the relationship
     * @param methodName name of method called
     * @return retrieved relationship, or null if the repository does not hold it
     * @throws UserNotAuthorizedException security access problem
     * @throws PropertyServerException problem accessing property server
     */
    public Relationship getRelationshipIncludingDeleted(String userId,
                                                        String guid,
                                                        String methodName) throws UserNotAuthorizedException,
                                                                                  PropertyServerException
    {
        final String localMethodName = "getRelationshipIncludingDeleted";

        try
        {
            return metadataCollection.isRelationshipKnown(userId, guid);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Validate that the supplied GUID is for a real entity that is effective.  Return null if not.
     *
     * @param userId         user making the request.
     * @param guid           unique identifier of the entity.
     * @param guidParameterName name of parameter passing the GUID
     * @param entityTypeName expected type of asset.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime  time when the element should be effective
     * @param methodName     name of method called.
     *
     * @return retrieved entity
     *
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public EntityDetail isEntityKnown(String  userId,
                                      String  guid,
                                      String  guidParameterName,
                                      String  entityTypeName,
                                      boolean forLineage,
                                      boolean forDuplicateProcessing,
                                      Date    effectiveTime,
                                      String  methodName) throws UserNotAuthorizedException,
                                                                 PropertyServerException
    {
        final String localMethodName = "isEntityKnown";

        try
        {
            return this.getEntityByGUID(userId,
                                        guid,
                                        guidParameterName,
                                        entityTypeName,
                                        forLineage,
                                        forDuplicateProcessing,
                                        effectiveTime,
                                        methodName);
        }
        catch (InvalidParameterException error)
        {
            return null;
        }
        catch (UserNotAuthorizedException | PropertyServerException error)
        {
            throw error;
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Create a new entity in the open metadata repository with the specified instance status. The setting of externalSourceGUID determines
     * whether a local or a remote entity is created.
     *
     * @param userId             calling user
     * @param entityTypeGUID     type of entity to create
     * @param entityTypeName     name of the entity's type
     * @param externalSourceGUID unique identifier (guid) for the external source.
     * @param externalSourceName unique name for the external source.
     * @param properties         properties for the entity
     * @param instanceStatus     initial status (needs to be valid for type)
     * @param methodName         name of calling method
     *
     * @return unique identifier of new entity
     *
     * @throws InvalidParameterException bad property
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public String createEntity(String             userId,
                               String             entityTypeGUID,
                               String             entityTypeName,
                               String             externalSourceGUID,
                               String             externalSourceName,
                               InstanceProperties properties,
                               InstanceStatus     instanceStatus,
                               String             methodName) throws InvalidParameterException,
                                                                     UserNotAuthorizedException,
                                                                     PropertyServerException
    {
        return this.createEntity(userId,
                                 entityTypeGUID,
                                 entityTypeName,
                                 externalSourceGUID,
                                 externalSourceName,
                                 properties,
                                 null,
                                 instanceStatus,
                                 methodName);
    }


    /**
     * Create a new entity in the open metadata repository with the specified instance status.  The setting of externalSourceGUID determines
     * whether a local or a remote entity is created.
     *
     * @param userId                 calling user
     * @param entityTypeGUID         type of entity to create
     * @param entityTypeName         name of the entity's type
     * @param externalSourceGUID     unique identifier (guid) for the external source.
     * @param externalSourceName     unique name for the external source.
     * @param properties             properties for the entity
     * @param initialClassifications list of classifications for the first version of this entity.
     * @param instanceStatus         initial status (needs to be valid for type)
     * @param methodName             name of calling method
     *
     * @return unique identifier of new entity
     *
     * @throws InvalidParameterException bad property
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public String createEntity(String               userId,
                               String               entityTypeGUID,
                               String               entityTypeName,
                               String               externalSourceGUID,
                               String               externalSourceName,
                               InstanceProperties   properties,
                               List<Classification> initialClassifications,
                               InstanceStatus       instanceStatus,
                               String               methodName) throws InvalidParameterException,
                                                                       UserNotAuthorizedException,
                                                                       PropertyServerException
    {
        final String localMethodName = "createEntity";
        final String typeGUIDParameterName = "entityTypeGUID";
        final String typeNameParameterName = "entityTypeName";
        final String newPropertiesParameterName = "newProperties";

        errorHandler.validateTypeIdentifiers(entityTypeGUID,
                                             typeGUIDParameterName,
                                             entityTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        try
        {
            EntityDetail newEntity;
            if (externalSourceGUID == null)
            {
                newEntity = metadataCollection.addEntity(userId,
                                                         entityTypeGUID,
                                                         properties,
                                                         initialClassifications,
                                                         instanceStatus);
            }
            else
            {
                newEntity = metadataCollection.addExternalEntity(userId,
                                                                 entityTypeGUID,
                                                                 externalSourceGUID,
                                                                 externalSourceName,
                                                                 properties,
                                                                 initialClassifications,
                                                                 instanceStatus);
            }

            if (newEntity != null)
            {
                return newEntity.getGUID();
            }

            errorHandler.handleNoEntity(entityTypeGUID,
                                        entityTypeName,
                                        properties,
                                        methodName);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.PropertyErrorException error)
        {
            errorHandler.handleUnsupportedProperty(error, methodName, newPropertiesParameterName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Update the properties of an existing entity in the open metadata repository.
     *
     * @param userId             calling user
     * @param externalSourceGUID unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName unique name for the external source.
     * @param entityGUID         unique identifier of entity to update
     * @param entityGUIDParameterName parameter supplying entityGUID
     * @param entityTypeGUID     type of entity to create
     * @param entityTypeName     name of the entity's type
     * @param updateProperties   properties for the entity
     * @param forLineage         is this part of a lineage request?
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime      the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName         name of calling method
     *
     * @return updated entity
     *
     * @throws InvalidParameterException  problem with the GUID
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public EntityDetail updateEntityProperties(String             userId,
                                               String             externalSourceGUID,
                                               String             externalSourceName,
                                               String             entityGUID,
                                               String             entityGUIDParameterName,
                                               String             entityTypeGUID,
                                               String             entityTypeName,
                                               InstanceProperties updateProperties,
                                               boolean            forLineage,
                                               boolean            forDuplicateProcessing,
                                               Date               effectiveTime,
                                               String             methodName) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        EntityDetail originalEntity = this.getEntityByGUID(userId,
                                                           entityGUID,
                                                           entityGUIDParameterName,
                                                           entityTypeName,
                                                           forLineage,
                                                           forDuplicateProcessing,
                                                           effectiveTime,
                                                           methodName);

        return updateEntityProperties(userId,
                                      externalSourceGUID,
                                      externalSourceName,
                                      originalEntity.getGUID(),
                                      originalEntity,
                                      entityTypeGUID,
                                      entityTypeName,
                                      updateProperties,
                                      methodName);
    }


    /**
     * Update the properties of an existing entity in the open metadata repository.
     *
     * @param userId             calling user
     * @param externalSourceGUID unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName unique name for the external source.
     * @param entityGUID         unique identifier of entity to update
     * @param originalEntity     entity retrieved from repository - must not be null
     * @param entityTypeGUID     type of entity to create
     * @param entityTypeName     name of the entity's type
     * @param newProperties      properties for the entity
     * @param methodName         name of calling method
     *
     * @return updated entity
     *
     * @throws InvalidParameterException  problem with the GUID
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public EntityDetail updateEntityProperties(String             userId,
                                               String             externalSourceGUID,
                                               String             externalSourceName,
                                               String             entityGUID,
                                               EntityDetail       originalEntity,
                                               String             entityTypeGUID,
                                               String             entityTypeName,
                                               InstanceProperties newProperties,
                                               String             methodName) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        final String localMethodName   = "updateEntityProperties";
        final String guidParameterName = "guid";
        final String typeGUIDParameterName = "entityTypeGUID";
        final String typeNameParameterName = "entityTypeName";
        final String newPropertiesParameterName = "newProperties";

        errorHandler.validateTypeIdentifiers(entityTypeGUID,
                                             typeGUIDParameterName,
                                             entityTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        if (originalEntity != null)
        {
            errorHandler.validateProvenance(userId,
                                            originalEntity,
                                            originalEntity.getGUID(),
                                            externalSourceGUID,
                                            externalSourceName,
                                            methodName);

            /*
             * If there are no properties to change then nothing more to do
             */
            if ((newProperties == null) && (originalEntity.getProperties() == null))
            {
                return originalEntity;
            }

            /*
             * If nothing has changed in the properties then nothing to do
             */
            if ((newProperties != null) && (newProperties.equals(originalEntity.getProperties())))
            {
                return originalEntity;
            }

            try
            {
                EntityDetail newEntity = metadataCollection.updateEntityProperties(userId, entityGUID, newProperties);

                if (newEntity == null)
                {
                    errorHandler.handleNoEntity(entityTypeGUID, entityTypeName, newProperties, methodName);
                }

                return newEntity;
            }
            catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.EntityNotKnownException error)
            {
                errorHandler.handleUnknownEntity(error, entityGUID, entityTypeName, methodName, guidParameterName);
            }
            catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.PropertyErrorException error)
            {
                errorHandler.handleUnsupportedProperty(error, methodName, newPropertiesParameterName);
            }
            catch (UserNotAuthorizedException error)
            {
                errorHandler.handleUnauthorizedUser(userId, methodName);
            }
            catch (Exception error)
            {
                errorHandler.handleRepositoryError(error, methodName, localMethodName);
            }
        }

        return null;
    }


    /**
     * Return the name of the supplied type, or a placeholder if the type is not supplied.
     *
     * @param typeDefSummary type to describe - may be null
     * @return type name
     */
    private String getTypeName(TypeDefSummary typeDefSummary)
    {
        if (typeDefSummary != null)
        {
            return typeDefSummary.getName();
        }

        return "<Unknown>";
    }


    /**
     * Change the unique identifier of an existing entity.  This is used if two different entities are
     * discovered to have the same unique identifier.
     *
     * @param userId                  calling user
     * @param entityGUID              current unique identifier of the entity
     * @param entityGUIDParameterName parameter supplying entityGUID
     * @param entityTypeGUID          unique identifier of the entity's type - used to verify the entity's identity
     * @param entityTypeName          unique name of the entity's type - used to verify the entity's identity
     * @param newEntityGUID           new unique identifier for the entity
     * @param methodName              name of calling method
     *
     * @return entity with its new unique identifier
     *
     * @throws InvalidParameterException  problem with the GUID
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public EntityDetail reIdentifyEntity(String userId,
                                         String entityGUID,
                                         String entityGUIDParameterName,
                                         String entityTypeGUID,
                                         String entityTypeName,
                                         String newEntityGUID,
                                         String methodName) throws InvalidParameterException,
                                                                   UserNotAuthorizedException,
                                                                   PropertyServerException
    {
        final String localMethodName = "reIdentifyEntity";

        try
        {
            return metadataCollection.reIdentifyEntity(userId, entityTypeGUID, entityTypeName, entityGUID, newEntityGUID);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.EntityNotKnownException error)
        {
            errorHandler.handleUnknownEntity(error, entityGUID, entityTypeName, methodName, entityGUIDParameterName);
        }
        catch (InvalidParameterException error)
        {
            /*
             * The repository refused the request because of something about the instance or the values
             * supplied - for example, re-homing an instance this repository masters rather than a reference
             * copy.  That is the caller's answer, so it passes straight through rather than being reported
             * as an unexpected server error.
             */
            throw error;
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Change the type of an existing entity.  Typically, this action is taken to move an entity's type to either
     * a supertype (so the subtype can be deleted) or a new subtype (so additional properties can be added).
     *
     * @param userId                  calling user
     * @param entityGUID              unique identifier of the entity to change
     * @param entityGUIDParameterName parameter supplying entityGUID
     * @param currentTypeDefSummary   the current type of the entity - used to verify the entity's identity
     * @param newTypeDefSummary       the new type for the entity
     * @param methodName              name of calling method
     *
     * @return entity with its new type
     *
     * @throws InvalidParameterException  problem with the GUID or the types
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public EntityDetail reTypeEntity(String         userId,
                                     String         entityGUID,
                                     String         entityGUIDParameterName,
                                     TypeDefSummary currentTypeDefSummary,
                                     TypeDefSummary newTypeDefSummary,
                                     String         methodName) throws InvalidParameterException,
                                                                       UserNotAuthorizedException,
                                                                       PropertyServerException
    {
        final String localMethodName        = "reTypeEntity";
        final String newTypeParameterName   = "newTypeDefSummary";

        try
        {
            return metadataCollection.reTypeEntity(userId, entityGUID, currentTypeDefSummary, newTypeDefSummary);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.EntityNotKnownException error)
        {
            errorHandler.handleUnknownEntity(error, entityGUID, this.getTypeName(currentTypeDefSummary), methodName, entityGUIDParameterName);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.TypeErrorException error)
        {
            errorHandler.handleUnsupportedType(error, methodName, newTypeParameterName);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.PropertyErrorException error)
        {
            errorHandler.handleUnsupportedProperty(error, methodName, newTypeParameterName);
        }
        catch (ClassificationErrorException error)
        {
            errorHandler.handleUnsupportedType(error, methodName, newTypeParameterName);
        }
        catch (InvalidParameterException error)
        {
            /*
             * The repository refused the request because of something about the instance or the values
             * supplied - for example, re-homing an instance this repository masters rather than a reference
             * copy.  That is the caller's answer, so it passes straight through rather than being reported
             * as an unexpected server error.
             */
            throw error;
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Change the home repository of an existing entity.  This action is taken, for example, if the original home
     * repository becomes permanently unavailable, or if the user community updating this entity moves to working
     * from a different repository in the open metadata repository cohort.
     *
     * @param userId                        calling user
     * @param entityGUID                    unique identifier of the entity to change
     * @param entityGUIDParameterName       parameter supplying entityGUID
     * @param entityTypeGUID                unique identifier of the entity's type - used to verify the entity's identity
     * @param entityTypeName                unique name of the entity's type - used to verify the entity's identity
     * @param homeMetadataCollectionId      the existing identifier for this entity's home
     * @param newHomeMetadataCollectionId   unique identifier for the new home metadata collection/repository
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository
     * @param methodName                    name of calling method
     *
     * @return entity with its new home information
     *
     * @throws InvalidParameterException  problem with the GUID
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public EntityDetail reHomeEntity(String userId,
                                     String entityGUID,
                                     String entityGUIDParameterName,
                                     String entityTypeGUID,
                                     String entityTypeName,
                                     String homeMetadataCollectionId,
                                     String newHomeMetadataCollectionId,
                                     String newHomeMetadataCollectionName,
                                     String methodName) throws InvalidParameterException,
                                                               UserNotAuthorizedException,
                                                               PropertyServerException
    {
        final String localMethodName = "reHomeEntity";

        try
        {
            return metadataCollection.reHomeEntity(userId,
                                                   entityGUID,
                                                   entityTypeGUID,
                                                   entityTypeName,
                                                   homeMetadataCollectionId,
                                                   newHomeMetadataCollectionId,
                                                   newHomeMetadataCollectionName);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.EntityNotKnownException error)
        {
            errorHandler.handleUnknownEntity(error, entityGUID, entityTypeName, methodName, entityGUIDParameterName);
        }
        catch (InvalidParameterException error)
        {
            /*
             * The repository refused the request because of something about the instance or the values
             * supplied - for example, re-homing an instance this repository masters rather than a reference
             * copy.  That is the caller's answer, so it passes straight through rather than being reported
             * as an unexpected server error.
             */
            throw error;
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Change the unique identifier of an existing relationship.  This is used if two different relationships are
     * discovered to have the same unique identifier.
     *
     * @param userId                        calling user
     * @param relationshipGUID              current unique identifier of the relationship
     * @param relationshipGUIDParameterName parameter supplying relationshipGUID
     * @param relationshipTypeGUID          unique identifier of the relationship's type - used to verify its identity
     * @param relationshipTypeName          unique name of the relationship's type - used to verify its identity
     * @param newRelationshipGUID           new unique identifier for the relationship
     * @param methodName                    name of calling method
     *
     * @return relationship with its new unique identifier
     *
     * @throws InvalidParameterException  problem with the GUID
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public Relationship reIdentifyRelationship(String userId,
                                               String relationshipGUID,
                                               String relationshipGUIDParameterName,
                                               String relationshipTypeGUID,
                                               String relationshipTypeName,
                                               String newRelationshipGUID,
                                               String methodName) throws InvalidParameterException,
                                                                         UserNotAuthorizedException,
                                                                         PropertyServerException
    {
        final String localMethodName = "reIdentifyRelationship";

        try
        {
            return metadataCollection.reIdentifyRelationship(userId,
                                                             relationshipTypeGUID,
                                                             relationshipTypeName,
                                                             relationshipGUID,
                                                             newRelationshipGUID);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.RelationshipNotKnownException error)
        {
            errorHandler.handleUnknownRelationship(error, relationshipGUID, relationshipTypeName, methodName, relationshipGUIDParameterName);
        }
        catch (InvalidParameterException error)
        {
            /*
             * The repository refused the request because of something about the instance or the values
             * supplied - for example, re-homing an instance this repository masters rather than a reference
             * copy.  That is the caller's answer, so it passes straight through rather than being reported
             * as an unexpected server error.
             */
            throw error;
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Change the type of an existing relationship.  Typically, this action is taken to move a relationship's type to
     * either a supertype (so the subtype can be deleted) or a new subtype (so additional properties can be added).
     *
     * @param userId                        calling user
     * @param relationshipGUID              unique identifier of the relationship to change
     * @param relationshipGUIDParameterName parameter supplying relationshipGUID
     * @param currentTypeDefSummary         the current type of the relationship - used to verify its identity
     * @param newTypeDefSummary             the new type for the relationship
     * @param methodName                    name of calling method
     *
     * @return relationship with its new type
     *
     * @throws InvalidParameterException  problem with the GUID or the types
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public Relationship reTypeRelationship(String         userId,
                                           String         relationshipGUID,
                                           String         relationshipGUIDParameterName,
                                           TypeDefSummary currentTypeDefSummary,
                                           TypeDefSummary newTypeDefSummary,
                                           String         methodName) throws InvalidParameterException,
                                                                             UserNotAuthorizedException,
                                                                             PropertyServerException
    {
        final String localMethodName      = "reTypeRelationship";
        final String newTypeParameterName = "newTypeDefSummary";

        try
        {
            return metadataCollection.reTypeRelationship(userId, relationshipGUID, currentTypeDefSummary, newTypeDefSummary);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.RelationshipNotKnownException error)
        {
            errorHandler.handleUnknownRelationship(error, relationshipGUID, this.getTypeName(currentTypeDefSummary), methodName, relationshipGUIDParameterName);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.TypeErrorException error)
        {
            errorHandler.handleUnsupportedType(error, methodName, newTypeParameterName);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.PropertyErrorException error)
        {
            errorHandler.handleUnsupportedProperty(error, methodName, newTypeParameterName);
        }
        catch (InvalidParameterException error)
        {
            /*
             * The repository refused the request because of something about the instance or the values
             * supplied - for example, re-homing an instance this repository masters rather than a reference
             * copy.  That is the caller's answer, so it passes straight through rather than being reported
             * as an unexpected server error.
             */
            throw error;
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Change the home repository of an existing relationship.  This action is taken, for example, if the original
     * home repository becomes permanently unavailable, or if the user community updating this relationship moves to
     * working from a different repository in the open metadata repository cohort.
     *
     * @param userId                        calling user
     * @param relationshipGUID              unique identifier of the relationship to change
     * @param relationshipGUIDParameterName parameter supplying relationshipGUID
     * @param relationshipTypeGUID          unique identifier of the relationship's type - used to verify its identity
     * @param relationshipTypeName          unique name of the relationship's type - used to verify its identity
     * @param homeMetadataCollectionId      the existing identifier for this relationship's home
     * @param newHomeMetadataCollectionId   unique identifier for the new home metadata collection/repository
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository
     * @param methodName                    name of calling method
     *
     * @return relationship with its new home information
     *
     * @throws InvalidParameterException  problem with the GUID
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public Relationship reHomeRelationship(String userId,
                                           String relationshipGUID,
                                           String relationshipGUIDParameterName,
                                           String relationshipTypeGUID,
                                           String relationshipTypeName,
                                           String homeMetadataCollectionId,
                                           String newHomeMetadataCollectionId,
                                           String newHomeMetadataCollectionName,
                                           String methodName) throws InvalidParameterException,
                                                                     UserNotAuthorizedException,
                                                                     PropertyServerException
    {
        final String localMethodName = "reHomeRelationship";

        try
        {
            return metadataCollection.reHomeRelationship(userId,
                                                         relationshipGUID,
                                                         relationshipTypeGUID,
                                                         relationshipTypeName,
                                                         homeMetadataCollectionId,
                                                         newHomeMetadataCollectionId,
                                                         newHomeMetadataCollectionName);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.RelationshipNotKnownException error)
        {
            errorHandler.handleUnknownRelationship(error, relationshipGUID, relationshipTypeName, methodName, relationshipGUIDParameterName);
        }
        catch (InvalidParameterException error)
        {
            /*
             * The repository refused the request because of something about the instance or the values
             * supplied - for example, re-homing an instance this repository masters rather than a reference
             * copy.  That is the caller's answer, so it passes straight through rather than being reported
             * as an unexpected server error.
             */
            throw error;
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Extract the classification type from the classification header.
     *
     * @param classification incoming classification
     * @return type def unique identifier or null
     */
    private String getClassificationTypeGUID(Classification classification)
    {
        InstanceType type = classification.getType();

        if (type != null)
        {
            return type.getTypeDefGUID();
        }

        return null;
    }


    /**
     * Update the classifications for an entity.
     *
     * @param userId                        calling user
     * @param externalSourceGUID            unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName            unique name for the external source.
     * @param entityGUID                    entity to update
     * @param entityGUIDParameterName       name of parameter supplying the GUID
     * @param entityTypeName                unique name of the entity's type
     * @param existingEntityClassifications existing classifications retrieved from the repository
     * @param classifications               new/updated classifications for the entity
     * @param forLineage                    the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing        the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime                 the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName                    name of calling method
     *
     * @throws InvalidParameterException  problem with the GUID
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    private void updateEntityClassifications(String               userId,
                                             String               externalSourceGUID,
                                             String               externalSourceName,
                                             String               entityGUID,
                                             String               entityGUIDParameterName,
                                             String               entityTypeName,
                                             List<Classification> existingEntityClassifications,
                                             List<Classification> classifications,
                                             boolean              forLineage,
                                             boolean              forDuplicateProcessing,
                                             Date                 effectiveTime,
                                             String               methodName) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        final String localMethodName = "updateEntityClassifications";

        try
        {
            if ((existingEntityClassifications == null) || (existingEntityClassifications.isEmpty()))
            {
                if ((classifications != null) && (! classifications.isEmpty()))
                {
                    /*
                     * All the classifications are new
                     */
                    for (Classification newClassification : classifications)
                    {
                        if (newClassification != null)
                        {
                            this.classifyEntity(userId,
                                                externalSourceGUID,
                                                externalSourceName,
                                                entityGUID,
                                                null,
                                                entityGUIDParameterName,
                                                entityTypeName,
                                                getClassificationTypeGUID(newClassification),
                                                newClassification.getName(),
                                                newClassification.getClassificationOrigin(),
                                                newClassification.getClassificationOriginGUID(),
                                                newClassification.getProperties(),
                                                forLineage,
                                                forDuplicateProcessing,
                                                effectiveTime,
                                                methodName);
                        }
                    }
                }

                /*
                 * If both the existing and new classifications are null then nothing to do.
                 */
            }
            else if ((classifications == null) || (classifications.isEmpty()))
            {
                /*
                 * All the classifications are deleted
                 */
                for (Classification obsoleteClassification : existingEntityClassifications)
                {
                    if (obsoleteClassification != null)
                    {
                        this.declassifyEntity(userId,
                                              externalSourceGUID,
                                              externalSourceName,
                                              entityGUID,
                                              null,
                                              entityGUIDParameterName,
                                              entityTypeName,
                                              getClassificationTypeGUID(obsoleteClassification),
                                              obsoleteClassification.getName(),
                                              obsoleteClassification,
                                              forLineage,
                                              forDuplicateProcessing,
                                              effectiveTime,
                                              methodName);
                    }
                }
            }
            else /* there are existing classifications as well as new ones */
            {
                Map<String, Classification> entityClassificationMap = new HashMap<>();

                for (Classification entityClassification : existingEntityClassifications)
                {
                    if ((entityClassification != null) && (entityClassification.getName() != null))
                    {
                        entityClassificationMap.put(entityClassification.getName(), entityClassification);
                    }
                }

                for (Classification classification : classifications)
                {
                    if ((classification != null) && (classification.getName() != null))
                    {
                        Classification matchingEntityClassification = entityClassificationMap.get(classification.getName());

                        if (matchingEntityClassification == null)
                        {
                            this.classifyEntity(userId,
                                                externalSourceGUID,
                                                externalSourceName,
                                                entityGUID,
                                                null,
                                                entityGUIDParameterName,
                                                entityTypeName,
                                                getClassificationTypeGUID(classification),
                                                classification.getName(),
                                                classification.getClassificationOrigin(),
                                                classification.getClassificationOriginGUID(),
                                                classification.getProperties(),
                                                forLineage,
                                                forDuplicateProcessing,
                                                effectiveTime,
                                                methodName);
                        }
                        else /* new and old match */
                        {
                            if (classification.getProperties() == null)
                            {
                                if (matchingEntityClassification.getProperties() != null)
                                {
                                    this.reclassifyEntity(userId,
                                                          externalSourceGUID,
                                                          externalSourceName,
                                                          entityGUID,
                                                          entityGUIDParameterName,
                                                          entityTypeName,
                                                          getClassificationTypeGUID(classification),
                                                          classification.getName(),
                                                          matchingEntityClassification,
                                                          null, // clears all properties
                                                          forLineage,
                                                          forDuplicateProcessing,
                                                          effectiveTime,
                                                          methodName);
                                }
                            }
                            else if (! classification.getProperties().equals(matchingEntityClassification.getProperties()))
                            {
                                this.reclassifyEntity(userId,
                                                      externalSourceGUID,
                                                      externalSourceName,
                                                      entityGUID,
                                                      entityGUIDParameterName,
                                                      entityTypeName,
                                                      getClassificationTypeGUID(classification),
                                                      classification.getName(),
                                                      matchingEntityClassification,
                                                      classification.getProperties(),
                                                      forLineage,
                                                      forDuplicateProcessing,
                                                      effectiveTime,
                                                      methodName);
                            }

                            entityClassificationMap.remove(classification.getName());
                        }
                    }

                    /*
                     * Whatever is left in the map needs to be removed
                     */
                    for (String entityClassificationName : entityClassificationMap.keySet())
                    {
                        if (entityClassificationName != null && classification != null)
                        {
                            this.declassifyEntity(userId,
                                                  externalSourceGUID,
                                                  externalSourceName,
                                                  entityGUID,
                                                  null,
                                                  entityGUIDParameterName,
                                                  entityTypeName,
                                                  getClassificationTypeGUID(classification),
                                                  classification.getName(),
                                                  entityClassificationMap.get((entityClassificationName)),
                                                  forLineage,
                                                  forDuplicateProcessing,
                                                  effectiveTime,
                                                  methodName);
                        }
                    }
                }
            }
        }
        catch (InvalidParameterException | UserNotAuthorizedException | PropertyServerException error)
        {
            throw error;
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }
    }


    /**
     * Retrieve a specific classification for an entity. Null is returned if the entity is not classified
     * in this way.
     *
     * @param userId             calling user
     * @param entityGUID         unique identity of the entity - if this entity is not known then an exception occurs
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param entityTypeName     unique name of the entity's type
     * @param classificationName name of the classification
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName         calling method
     *
     * @return located classification or null if not found
     *
     * @throws InvalidParameterException  invalid parameter (probably the guid)
     * @throws UserNotAuthorizedException calling user does not have appropriate permissions
     * @throws PropertyServerException    internal error
     */
    public Classification getClassificationForEntity(String  userId,
                                                     String  entityGUID,
                                                     String  entityGUIDParameterName,
                                                     String  entityTypeName,
                                                     String  classificationName,
                                                     boolean forLineage,
                                                     boolean forDuplicateProcessing,
                                                     Date    effectiveTime,
                                                     String  methodName) throws InvalidParameterException,
                                                                                UserNotAuthorizedException,
                                                                                PropertyServerException
    {
        /*
         * This call verifies that the entity is usable by the caller.
         */
        EntityDetail entity = this.getEntityByGUID(userId,
                                                   entityGUID,
                                                   entityGUIDParameterName,
                                                   entityTypeName,
                                                   forLineage,
                                                   forDuplicateProcessing,
                                                   effectiveTime,
                                                   methodName);

        if (entity != null)
        {
            if ((classificationName != null) && (entity.getClassifications() != null))
            {
                for (Classification classification : entity.getClassifications())
                {
                    if (classification != null)
                    {
                        if (classificationName.equals(classification.getName()))
                        {
                            return classification;
                        }
                    }
                }
            }
        }

        return null;
    }


    /**
     * Update an existing entity in the open metadata repository.  Both the properties and the classifications are updated
     * to the supplied values.
     *
     * @param userId             calling user
     * @param externalSourceGUID unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName unique name for the external source.
     * @param entityGUID         unique identifier entity to update
     * @param entityGUIDParameterName parameter supplying entityGUID
     * @param entityTypeGUID     type of entity to create
     * @param entityTypeName     name of the entity's type
     * @param properties         properties for the entity
     * @param classifications    classifications for entity
     * @param forLineage return elements marked with the Memento classification?
     * @param forDuplicateProcessing do not merge elements marked as duplicates?
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName         name of calling method
     *
     * @return returned entity containing the update
     *
     * @throws InvalidParameterException  problem with the GUID
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public EntityDetail updateEntity(String               userId,
                                     String               externalSourceGUID,
                                     String               externalSourceName,
                                     String               entityGUID,
                                     String               entityGUIDParameterName,
                                     String               entityTypeGUID,
                                     String               entityTypeName,
                                     InstanceProperties   properties,
                                     List<Classification> classifications,
                                     boolean              forLineage,
                                     boolean              forDuplicateProcessing,
                                     Date                 effectiveTime,
                                     String               methodName) throws InvalidParameterException,
                                                                             UserNotAuthorizedException,
                                                                             PropertyServerException
    {
        EntityDetail entity = this.updateEntityProperties(userId,
                                                          externalSourceGUID,
                                                          externalSourceName,
                                                          entityGUID,
                                                          entityGUIDParameterName,
                                                          entityTypeGUID,
                                                          entityTypeName,
                                                          properties,
                                                          forLineage,
                                                          forDuplicateProcessing,
                                                          effectiveTime,
                                                          methodName);

        this.updateEntityClassifications(userId,
                                         externalSourceGUID,
                                         externalSourceName,
                                         entity.getGUID(),
                                         entityGUIDParameterName,
                                         entityTypeName,
                                         entity.getClassifications(),
                                         classifications,
                                         forLineage,
                                         forDuplicateProcessing,
                                         effectiveTime,
                                         methodName);

        return entity;
    }


    /**
     * Update an existing entity in the open metadata repository. The external source identifiers
     * are used to validate the provenance of the entity before the update.  If they are null,
     * only local cohort entities can be updated.  If they are not null, they need to match the instance's
     * metadata collection identifiers.
     *
     * @param userId             calling user
     * @param externalSourceGUID unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName unique name for the external source.
     * @param entityHeader       unique identifier of entity to update
     * @param entityTypeGUID     type of entity to create
     * @param entityTypeName     name of the entity's type
     * @param properties         properties for the entity
     * @param methodName         name of calling method
     *
     * @throws InvalidParameterException  problem with the properties
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void updateEntityProperties(String             userId,
                                       String             externalSourceGUID,
                                       String             externalSourceName,
                                       InstanceHeader     entityHeader,
                                       String             entityTypeGUID,
                                       String             entityTypeName,
                                       InstanceProperties properties,
                                       String             methodName) throws InvalidParameterException,
                                                                             UserNotAuthorizedException,
                                                                             PropertyServerException
    {
        final String localMethodName = "updateEntityProperties";
        final String typeGUIDParameterName = "entityTypeGUID";
        final String typeNameParameterName = "entityTypeName";
        final String newPropertiesParameterName = "newProperties";

        errorHandler.validateTypeIdentifiers(entityTypeGUID,
                                             typeGUIDParameterName,
                                             entityTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);
        try
        {
            errorHandler.validateProvenance(userId,
                                            entityHeader,
                                            entityHeader.getGUID(),
                                            externalSourceGUID,
                                            externalSourceName,
                                            methodName);

            EntityDetail newEntity = metadataCollection.updateEntityProperties(userId, entityHeader.getGUID(), properties);

            if (newEntity == null)
            {
                errorHandler.handleNoEntity(entityTypeGUID, entityTypeName, properties, methodName);
            }
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.PropertyErrorException error)
        {
            errorHandler.handleUnsupportedProperty(error, methodName, newPropertiesParameterName);
        }
        catch (UserNotAuthorizedException | InvalidParameterException error)
        {
            /*
             * This comes from validateProvenance.  The call to validate provenance is in the try...catch
             * in case the caller has passed bad parameters.
             */
            throw error;
        }

        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }
    }


    /**
     * Undo the last update to a relationship, restoring its previous version.
     *
     * @param userId calling user
     * @param externalSourceGUID unique identifier of software capability representing the caller
     * @param externalSourceName unique name of software capability representing the caller
     * @param updatedRelationshipGUID unique identifier of the relationship to restore
     * @param methodName calling method
     * @return the relationship as it is now, after the undo
     * @throws UserNotAuthorizedException security access problem
     * @throws PropertyServerException problem accessing property server, including a relationship with no
     * previous version or a repository that does not keep one
     */
    public Relationship undoRelationshipUpdate(String userId,
                                               String externalSourceGUID,
                                               String externalSourceName,
                                               String updatedRelationshipGUID,
                                               String methodName) throws UserNotAuthorizedException,
                                                                         PropertyServerException
    {
        final String localMethodName = "undoRelationshipUpdate";

        try
        {
            Relationship relationship = metadataCollection.undoRelationshipUpdate(userId, updatedRelationshipGUID);

            if (relationship != null)
            {
                errorHandler.validateProvenance(userId,
                                                relationship,
                                                updatedRelationshipGUID,
                                                externalSourceGUID,
                                                externalSourceName,
                                                methodName);
            }

            return relationship;
        }
        catch (UserNotAuthorizedException error)
        {
            throw error;
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Undo the last update to the requested entity.
     *
     * @param userId             unique identifier for requesting user.
     * @param externalSourceGUID unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName unique name for the external source.
     * @param updatedEntityGUID  String unique identifier (guid) for the entity.
     * @param methodName         name of calling method
     * @return recovered entity
     *
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public EntityDetail undoEntityUpdate(String userId,
                                         String externalSourceGUID,
                                         String externalSourceName,
                                         String updatedEntityGUID,
                                         String methodName) throws UserNotAuthorizedException,
                                                                   PropertyServerException
    {
        final String localMethodName = "undoEntityUpdate";

        try
        {
            EntityDetail entity = metadataCollection.undoEntityUpdate(userId, updatedEntityGUID);

            if (entity != null)
            {
                errorHandler.validateProvenance(userId,
                                                entity,
                                                updatedEntityGUID,
                                                externalSourceGUID,
                                                externalSourceName,
                                                methodName);
            }

            return entity;
        }
        catch (UserNotAuthorizedException error)
        {
            /*
             * This comes from validateProvenance.  The call to validate provenance is in the try...catch
             * in case the caller has passed bad parameters.
             */
            throw error;
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }



    /**
     * Return all historical versions of an entity within the bounds of the provided timestamps. To retrieve all historical
     * versions of an entity, set both the 'fromTime' and 'toTime' to null.
     *
     * @param userId             unique identifier for requesting user.
     * @param guid String unique identifier for the entity.
     * @param fromTime the earliest point in time from which to retrieve historical versions of the entity (inclusive)
     * @param toTime the latest point in time from which to retrieve historical versions of the entity (exclusive)
     * @param startingFrom the starting element number of the historical versions to return. This is used when retrieving
     *                         versions beyond the first page of results. Zero means start from the first element.
     * @param pageSize the maximum number of result versions that can be returned on this request. Zero means unrestricted
     *                 return results size.
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param methodName         name of calling method
     * @return list of versions of an entity
     *
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     * @throws InvalidParameterException bad guid
     */
    public List<EntityDetail> getEntityDetailHistory(String                 userId,
                                                     String                 guid,
                                                     Date                   fromTime,
                                                     Date                   toTime,
                                                     int                    startingFrom,
                                                     int                    pageSize,
                                                     HistorySequencingOrder sequencingOrder,
                                                     String                 methodName) throws UserNotAuthorizedException,
                                                                                               PropertyServerException,
                                                                                               InvalidParameterException
    {
        final String localMethodName = "getEntityDetailHistory";
        final String guidParameterName = "entityGUID";

        try
        {
            return metadataCollection.getEntityDetailHistory(userId,
                                                             guid,
                                                             fromTime,
                                                             toTime,
                                                             startingFrom,
                                                             pageSize,
                                                             sequencingOrder);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.EntityNotKnownException error)
        {
            errorHandler.handleUnknownEntity(error, guid, null, methodName, guidParameterName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Return all historical versions of an entity's classification within the bounds of the provided timestamps.
     * To retrieve all historical versions of an entity's classification, set both the 'fromTime' and 'toTime' to null.
     *
     * @param userId             unique identifier for requesting user.
     * @param guid String unique identifier for the entity.
     * @param classificationName name of the classification
     * @param fromTime the earliest point in time from which to retrieve historical versions of the entity (inclusive)
     * @param toTime the latest point in time from which to retrieve historical versions of the entity (exclusive)
     * @param startingFrom the starting element number of the historical versions to return. This is used when retrieving
     *                         versions beyond the first page of results. Zero means start from the first element.
     * @param pageSize the maximum number of result versions that can be returned on this request. Zero means unrestricted
     *                 return results size.
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param methodName         name of calling method
     * @return list of versions of an entity
     *
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     * @throws InvalidParameterException bad guid
     */
    public List<Classification> getClassificationHistory(String                 userId,
                                                         String                 guid,
                                                         String                 classificationName,
                                                         Date                   fromTime,
                                                         Date                   toTime,
                                                         int                    startingFrom,
                                                         int                    pageSize,
                                                         HistorySequencingOrder sequencingOrder,
                                                         String                 methodName) throws UserNotAuthorizedException,
                                                                                                   PropertyServerException,
                                                                                                   InvalidParameterException
    {
        final String localMethodName = "getClassificationHistory";
        final String guidParameterName = "entityGUID";

        try
        {
            return metadataCollection.getClassificationHistory(userId,
                                                               guid,
                                                               classificationName,
                                                               fromTime,
                                                               toTime,
                                                               startingFrom,
                                                               pageSize,
                                                               sequencingOrder);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.EntityNotKnownException error)
        {
            errorHandler.handleUnknownEntity(error, guid, null, methodName, guidParameterName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Add a new classification to an existing entity in the open metadata repository.
     *
     * @param userId                   calling user
     * @param externalSourceGUID       unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName       unique name for the external source
     * @param entityGUID               unique identifier of entity to update
     * @param entityDetail             retrieved entity (maybe null)
     * @param entityGUIDParameterName  parameter supplying entityGUID
     * @param entityTypeName           type of entity
     * @param classificationTypeGUID   type of classification to create
     * @param classificationTypeName   name of the classification's type
     * @param classificationOrigin     is this classification assigned or propagated?
     * @param classificationOriginGUID which entity did a propagated classification originate from?
     * @param properties               properties for the classification
     * @param forLineage               the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing   the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime            the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName               name of calling method
     *
     * @return updated entity
     *
     * @throws InvalidParameterException  problem with the properties
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public EntityDetail classifyEntity(String               userId,
                                       String               externalSourceGUID,
                                       String               externalSourceName,
                                       String               entityGUID,
                                       EntityDetail         entityDetail,
                                       String               entityGUIDParameterName,
                                       String               entityTypeName,
                                       String               classificationTypeGUID,
                                       String               classificationTypeName,
                                       ClassificationOrigin classificationOrigin,
                                       String               classificationOriginGUID,
                                       InstanceProperties   properties,
                                       boolean              forLineage,
                                       boolean              forDuplicateProcessing,
                                       Date                 effectiveTime,
                                       String               methodName) throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        final String localMethodName = "classifyEntity";

        final String typeGUIDParameterName = "classificationTypeGUID";
        final String typeNameParameterName = "classificationTypeName";
        final String newPropertiesParameterName = "newProperties";

        errorHandler.validateTypeIdentifiers(classificationTypeGUID,
                                             typeGUIDParameterName,
                                             classificationTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);
        try
        {
            if (entityDetail == null)
            {
                entityDetail = this.getEntityByGUID(userId, entityGUID, entityGUIDParameterName, entityTypeName, forLineage, forDuplicateProcessing, effectiveTime, methodName);
            }

            /*
             * If the entity is a known duplicate, the classification may already be visible through the combined view of
             * the duplicates while being stored on one of its peers.  Classifying this entity as well would create a second
             * copy that diverges from the first, so the existing copy is updated instead.
             */
            ClassificationHolders classificationHolders = this.getClassificationHolders(userId,
                                                                                        entityDetail,
                                                                                        entityGUID,
                                                                                        entityGUIDParameterName,
                                                                                        entityTypeName,
                                                                                        classificationTypeName,
                                                                                        false,
                                                                                        forLineage,
                                                                                        forDuplicateProcessing,
                                                                                        effectiveTime,
                                                                                        methodName);

            if ((classificationHolders != null) &&
                (! classificationHolders.storedEntityHoldsClassification()) &&
                (! classificationHolders.duplicates().isEmpty()))
            {
                EntityDetail holder = this.getLatestClassificationHolder(classificationHolders.duplicates(), classificationTypeName);

                this.logClassificationRedirect(classificationTypeName,
                                               entityGUID,
                                               List.of(holder),
                                               localMethodName,
                                               methodName);

                Classification updatedClassification = metadataCollection.updateEntityClassification(userId,
                                                                                                     repositoryHelper.getNewEntityProxy(userId, holder),
                                                                                                     classificationTypeName,
                                                                                                     properties);

                if (updatedClassification == null)
                {
                    errorHandler.handleNoEntityForClassification(holder.getGUID(),
                                                                 classificationTypeGUID,
                                                                 classificationTypeName,
                                                                 properties,
                                                                 methodName);
                }
                else
                {
                    List<Classification> classifications = new ArrayList<>();

                    if (entityDetail.getClassifications() != null)
                    {
                        for (Classification classification : entityDetail.getClassifications())
                        {
                            if ((classification != null) && (! classificationTypeName.equals(classification.getName())))
                            {
                                classifications.add(classification);
                            }
                        }
                    }

                    classifications.add(updatedClassification);
                    entityDetail.setClassifications(classifications);

                    return entityDetail;
                }

                return null;
            }

            /*
             * Create a proxy representation to allow classification of entities incoming from other metadata collections.
             * When the stored entity has been retrieved, it is used rather than the combined view of its duplicates,
             * whose header may come from a peer.
             */
            EntityProxy entityProxy = repositoryHelper.getNewEntityProxy(userId,
                                                                         (classificationHolders == null) ? entityDetail : classificationHolders.storedEntity());

            Classification newClassification = metadataCollection.classifyEntity(userId,
                                                                                 entityProxy,
                                                                                 classificationTypeName,
                                                                                 externalSourceGUID,
                                                                                 externalSourceName,
                                                                                 classificationOrigin,
                                                                                 classificationOriginGUID,
                                                                                 properties);


            if (newClassification == null)
            {
                errorHandler.handleNoEntityForClassification(entityGUID,
                                                             classificationTypeGUID,
                                                             classificationTypeName,
                                                             properties,
                                                             methodName);
            }
            else
            {
                // update the entity's classifications list with the one we just added
                List<Classification> classifications = entityDetail.getClassifications() == null
                                                            ? new ArrayList<>()
                                                            : entityDetail.getClassifications();
                classifications.add(newClassification);
                entityDetail.setClassifications(classifications);

                return entityDetail;
            }
        }
        catch (UserNotAuthorizedException | PropertyServerException error)
        {
            throw error;
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.PropertyErrorException error)
        {
            errorHandler.handleUnsupportedProperty(error, methodName, newPropertiesParameterName);
        }
        catch (ClassificationErrorException error)
        {
            /*
             * There was a problem adding the classification.  It probably means that another thread/server
             * is simultaneously adding the same classification to the same element.
             * The example that caused this code to be added was the attachment of Anchors classifications
             * to new entities being processed by multiple event listener threads from the OMASs.
             */
            try
            {
                entityDetail = this.getEntityByGUID(userId,
                                                    entityGUID,
                                                    entityGUIDParameterName,
                                                    entityTypeName,
                                                    forLineage,
                                                    forDuplicateProcessing,
                                                    effectiveTime,
                                                    methodName);

                if (entityDetail.getClassifications() != null)
                {
                    for (Classification classification : entityDetail.getClassifications())
                    {
                        if (classificationTypeName.equals(classification.getName()))
                        {
                            /*
                             * The same classification is already present on the entity.
                             * This means two threads were updating the same classification on the same entity
                             * at the same time.
                             */
                            if (classification.getProperties() == null)
                            {
                                if (properties == null)
                                {
                                    /*
                                     * No concern as the updates are identical.
                                     */
                                    return entityDetail;
                                }
                            }
                            else
                            {
                                if (classification.getProperties().equals(properties))
                                {
                                    /*
                                     * No concern as the updates are identical.
                                     */
                                    return entityDetail;
                                }
                            }

                            /*
                             * Retry the classification - there may have been a timing error, with two threads
                             * trying to classify it at the same time
                             */
                            try
                            {
                                auditLog.logMessage(methodName, RepositoryHandlerAuditCode.CLASSIFICATION_RETRY.getMessageDefinition(classificationTypeName,
                                                                                                                                     entityDetail.getGUID(),
                                                                                                                                     error.getClass().getName(),
                                                                                                                                     error.getMessage()));

                                EntityProxy entityProxy = repositoryHelper.getNewEntityProxy(userId, entityDetail);

                                Classification newClassification = metadataCollection.updateEntityClassification(userId,
                                                                                                                 entityProxy,
                                                                                                                 classificationTypeName,
                                                                                                                 properties);

                                // update the entity's classifications list with the one we just added
                                List<Classification> classifications = entityDetail.getClassifications() == null
                                        ? new ArrayList<>()
                                        : entityDetail.getClassifications();
                                classifications.add(newClassification);
                                entityDetail.setClassifications(classifications);

                                return entityDetail;
                            }
                            catch (Exception reclassificationError)
                            {
                                /*
                                 * The change to the classification is incompatible with the conflicting
                                 * change, so the appropriate exception is returned to the caller.
                                 */
                                errorHandler.handleRepositoryError(reclassificationError, methodName, localMethodName);
                            }
                        }
                    }

                    errorHandler.handleRepositoryError(error, methodName, localMethodName);
                }
                else
                {
                    errorHandler.handleRepositoryError(error, methodName, localMethodName);
                }
            }
            catch (Exception nestedError)
            {
                errorHandler.handleRepositoryError(error, methodName, localMethodName);
            }
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Update the properties of an existing classification to an existing entity in the open metadata repository.
     *
     * @param userId                       calling user
     * @param externalSourceGUID           unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName           unique name for the external source.
     * @param entityGUID                   unique identifier of entity to update
     * @param entityGUIDParameterName      parameter supplying entityGUID
     * @param entityTypeName               type of entity
     * @param classificationTypeGUID       type of classification to create
     * @param classificationTypeName       name of the classification's type
     * @param existingClassificationHeader current value of classification
     * @param newProperties                properties for the classification
     * @param forLineage                   the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing       the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime                the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName                   name of calling method
     *
     * @throws InvalidParameterException  invalid parameters passed - probably GUID
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void reclassifyEntity(String              userId,
                                 String              externalSourceGUID,
                                 String              externalSourceName,
                                 String              entityGUID,
                                 String              entityGUIDParameterName,
                                 String              entityTypeName,
                                 String              classificationTypeGUID,
                                 String              classificationTypeName,
                                 InstanceAuditHeader existingClassificationHeader,
                                 InstanceProperties  newProperties,
                                 boolean             forLineage,
                                 boolean             forDuplicateProcessing,
                                 Date                effectiveTime,
                                 String              methodName) throws InvalidParameterException,
                                                                        UserNotAuthorizedException,
                                                                        PropertyServerException
    {
        final String localMethodName = "reclassifyEntity";

        final String typeGUIDParameterName = "classificationTypeGUID";
        final String typeNameParameterName = "classificationTypeName";
        final String newPropertiesParameterName = "newProperties";

        errorHandler.validateTypeIdentifiers(classificationTypeGUID,
                                             typeGUIDParameterName,
                                             classificationTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        InstanceAuditHeader auditHeader = existingClassificationHeader;

        /*
         * The audit header is supplied if the caller has already looked up the entity/classification
         */
        if (auditHeader == null)
        {
            auditHeader = this.getClassificationForEntity(userId,
                                                          entityGUID,
                                                          entityGUIDParameterName,
                                                          entityTypeName,
                                                          classificationTypeName,
                                                          forLineage,
                                                          forDuplicateProcessing,
                                                          effectiveTime,
                                                          methodName);
        }

        if (auditHeader != null)
        {
            /*
             * OK to reclassify the classification is currently attached.
             */
            try
            {
                errorHandler.validateProvenance(userId,
                                                existingClassificationHeader,
                                                entityGUID,
                                                externalSourceGUID,
                                                externalSourceName,
                                                methodName);

                EntityDetail entityDetail = this.getEntityByGUID(userId,
                                                                 entityGUID,
                                                                 entityGUIDParameterName,
                                                                 entityTypeName,
                                                                 forLineage,
                                                                 forDuplicateProcessing,
                                                                 effectiveTime,
                                                                 methodName);

                /*
                 * The classification may be visible through the combined view of a known duplicate while being stored
                 * on one of its peers (or its consolidated entity).  The update is made where the classification is stored.
                 */
                EntityDetail targetEntity = entityDetail;

                ClassificationHolders classificationHolders = this.getClassificationHolders(userId,
                                                                                            entityDetail,
                                                                                            entityGUID,
                                                                                            entityGUIDParameterName,
                                                                                            entityTypeName,
                                                                                            classificationTypeName,
                                                                                            false,
                                                                                            forLineage,
                                                                                            forDuplicateProcessing,
                                                                                            effectiveTime,
                                                                                            methodName);

                if (classificationHolders != null)
                {
                    if ((classificationHolders.storedEntityHoldsClassification()) || (classificationHolders.duplicates().isEmpty()))
                    {
                        targetEntity = classificationHolders.storedEntity();
                    }
                    else
                    {
                        targetEntity = this.getLatestClassificationHolder(classificationHolders.duplicates(), classificationTypeName);

                        this.logClassificationRedirect(classificationTypeName,
                                                       entityGUID,
                                                       List.of(targetEntity),
                                                       localMethodName,
                                                       methodName);
                    }
                }

                EntityProxy entityProxy = repositoryHelper.getNewEntityProxy(userId, targetEntity);

                Classification newClassification = metadataCollection.updateEntityClassification(userId,
                                                                                                 entityProxy,
                                                                                                 classificationTypeName,
                                                                                                 newProperties);

                if (newClassification == null)
                {
                    errorHandler.handleNoEntityForClassification(targetEntity.getGUID(),
                                                                 classificationTypeGUID,
                                                                 classificationTypeName,
                                                                 newProperties,
                                                                 methodName);
                }
            }
            catch (UserNotAuthorizedException | PropertyServerException error)
            {
                /*
                 * This comes from validateProvenance.  The call to validate provenance is in the try...catch
                 * in case the caller has passed bad parameters.
                 */
                throw error;
            }
            catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.PropertyErrorException error)
            {
                errorHandler.handleUnsupportedProperty(error, methodName, newPropertiesParameterName);
            }
            catch (Exception error)
            {
                errorHandler.handleRepositoryError(error, methodName, localMethodName + "(" + classificationTypeName + ")");
            }
        }
        else /* should be a classify method call */
        {
            this.classifyEntity(userId,
                                externalSourceGUID,
                                externalSourceName,
                                entityGUID,
                                null,
                                entityGUIDParameterName,
                                entityTypeName,
                                classificationTypeGUID,
                                classificationTypeName,
                                ClassificationOrigin.ASSIGNED,
                                null,
                                newProperties,
                                forLineage,
                                forDuplicateProcessing,
                                effectiveTime,
                                methodName);
        }
    }


    /**
     * Remove an existing classification from an existing entity in the open metadata repository.
     *
     * @param userId                       calling user
     * @param externalSourceGUID           unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName           unique name for the external source.
     * @param entityGUID                   unique identifier of entity to update
     * @param entity                       full entity bean
     * @param entityGUIDParameterName      parameter name that passed the entityGUID
     * @param entityTypeName               type of entity
     * @param classificationTypeGUID       type of classification to create
     * @param classificationTypeName       name of the classification's type
     * @param existingClassificationHeader current value of classification
     * @param forLineage                   the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing       the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime                the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName                   name of calling method
     *
     * @throws InvalidParameterException  one of the parameters is invalid = probably the GUID
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void declassifyEntity(String              userId,
                                 String              externalSourceGUID,
                                 String              externalSourceName,
                                 String              entityGUID,
                                 EntityDetail        entity,
                                 String              entityGUIDParameterName,
                                 String              entityTypeName,
                                 String              classificationTypeGUID,
                                 String              classificationTypeName,
                                 InstanceAuditHeader existingClassificationHeader,
                                 boolean             forLineage,
                                 boolean             forDuplicateProcessing,
                                 Date                effectiveTime,
                                 String              methodName) throws InvalidParameterException,
                                                                        UserNotAuthorizedException,
                                                                        PropertyServerException
    {
        final String localMethodName = "declassifyEntity";

        final String typeGUIDParameterName = "classificationTypeGUID";
        final String typeNameParameterName = "classificationTypeName";

        errorHandler.validateTypeIdentifiers(classificationTypeGUID,
                                             typeGUIDParameterName,
                                             classificationTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        InstanceAuditHeader auditHeader = existingClassificationHeader;

        if (auditHeader == null)
        {
            auditHeader = this.getClassificationForEntity(userId,
                                                          entityGUID,
                                                          entityGUIDParameterName,
                                                          entityTypeName,
                                                          classificationTypeName,
                                                          forLineage,
                                                          forDuplicateProcessing,
                                                          effectiveTime,
                                                          methodName);
        }

        /*
         * Nothing to do if the classification is already gone.
         */
        if (auditHeader != null)
        {
            try
            {
                errorHandler.validateProvenance(userId,
                                                auditHeader,
                                                entityGUID,
                                                externalSourceGUID,
                                                externalSourceName,
                                                methodName);

                EntityDetail entityDetail = entity;
                if (entityDetail == null)
                {
                    entityDetail = this.getEntityByGUID(userId,
                                                        entityGUID,
                                                        entityGUIDParameterName,
                                                        entityTypeName,
                                                        forLineage,
                                                        forDuplicateProcessing,
                                                        effectiveTime,
                                                        methodName);
                }

                /*
                 * The classification may be visible through the combined view of a known duplicate while being stored
                 * on one or more of its peers (or its consolidated entity).  It is removed from every entity that stores
                 * it, otherwise it would still be visible through the combined view.
                 */
                List<EntityDetail> targetEntities = List.of(entityDetail);

                ClassificationHolders classificationHolders = this.getClassificationHolders(userId,
                                                                                            entityDetail,
                                                                                            entityGUID,
                                                                                            entityGUIDParameterName,
                                                                                            entityTypeName,
                                                                                            classificationTypeName,
                                                                                            true,
                                                                                            forLineage,
                                                                                            forDuplicateProcessing,
                                                                                            effectiveTime,
                                                                                            methodName);

                if (classificationHolders != null)
                {
                    List<EntityDetail> holders = new ArrayList<>();

                    if ((classificationHolders.storedEntityHoldsClassification()) || (classificationHolders.duplicates().isEmpty()))
                    {
                        holders.add(classificationHolders.storedEntity());
                    }

                    if (! classificationHolders.duplicates().isEmpty())
                    {
                        holders.addAll(classificationHolders.duplicates());

                        this.logClassificationRedirect(classificationTypeName,
                                                       entityGUID,
                                                       classificationHolders.duplicates(),
                                                       localMethodName,
                                                       methodName);
                    }

                    targetEntities = holders;
                }

                for (EntityDetail targetEntity : targetEntities)
                {
                    // create a proxy representation to allow declassification of entities incoming from other metadata collections
                    EntityProxy entityProxy = repositoryHelper.getNewEntityProxy(userId, targetEntity);

                    Classification removedClassification = metadataCollection.declassifyEntity(userId, entityProxy, classificationTypeName);

                    if (removedClassification == null)
                    {
                        errorHandler.handleNoEntityForClassification(targetEntity.getGUID(),
                                                                     classificationTypeGUID,
                                                                     classificationTypeName,
                                                                     null,
                                                                     methodName);
                    }
                }
            }
            catch (UserNotAuthorizedException error)
            {
                /*
                 * This comes from validateProvenance.  The call to validate provenance is in the try...catch
                 * in case the caller has passed bad parameters.
                 */
                throw error;
            }
            catch (Exception error)
            {
                errorHandler.handleRepositoryError(error, methodName, localMethodName);
            }
        }
    }


    /**
     * The entities that store a classification that is visible through the combined view of a known duplicate.
     *
     * @param storedEntity the requested entity as it is stored in the repository, without its duplicates' classifications
     * @param storedEntityHoldsClassification does the stored entity hold the classification itself?
     * @param duplicates the peer duplicates (or consolidated entity) that hold the classification - may be empty
     */
    record ClassificationHolders(EntityDetail       storedEntity,
                                 boolean            storedEntityHoldsClassification,
                                 List<EntityDetail> duplicates) {}


    /**
     * When an entity is a known duplicate, and the request is not part of duplicate processing, the classifications that the
     * caller sees are combined from its peer duplicates (or come from its consolidated entity).  A classification visible through
     * that combined view may therefore be stored on a different entity from the one requested, and an update made to the requested
     * entity fails because the repository finds no such classification there.  This method locates the entities that store the
     * classification so that classify, reclassify and declassify requests can be applied where the classification lives.
     * <br>
     * The duplicates are located with the same iterator that builds the combined view, so they are the entities whose
     * classifications the caller has seen.
     *
     * @param userId calling user
     * @param retrievedEntity entity as retrieved for the request - this is the combined view if the entity is a known duplicate
     * @param entityGUID unique identifier of the requested entity
     * @param entityGUIDParameterName parameter supplying entityGUID
     * @param entityTypeName type of entity
     * @param classificationTypeName name of the classification's type
     * @param includeAllHolders return the duplicates holding the classification even when the stored entity holds it too
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return null if the request is maintained on the retrieved entity as before (it is not a known duplicate, or the request is
     *         part of duplicate processing); otherwise the stored entity and the duplicates that hold the classification
     * @throws InvalidParameterException the entity is not known
     * @throws UserNotAuthorizedException security access problem
     * @throws PropertyServerException problem accessing the repositories
     */
    ClassificationHolders getClassificationHolders(String       userId,
                                                   EntityDetail retrievedEntity,
                                                   String       entityGUID,
                                                   String       entityGUIDParameterName,
                                                   String       entityTypeName,
                                                   String       classificationTypeName,
                                                   boolean      includeAllHolders,
                                                   boolean      forLineage,
                                                   boolean      forDuplicateProcessing,
                                                   Date         effectiveTime,
                                                   String       methodName) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        if ((forDuplicateProcessing) || (retrievedEntity == null) || (entityGUID == null))
        {
            return null;
        }

        /*
         * An entity that is not a known duplicate is retrieved as it is stored, so there is nothing more to do.
         * The combined view of a known duplicate carries the KnownDuplicate classification of the requested entity,
         * and the view of a consolidated duplicate has a different unique identifier.
         */
        if ((entityGUID.equals(retrievedEntity.getGUID())) &&
            (! this.holdsClassification(retrievedEntity, OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName)))
        {
            return null;
        }

        EntityDetail storedEntity = this.validateEntityGUID(userId, entityGUID, entityGUIDParameterName, entityTypeName, null, methodName);

        if (storedEntity == null)
        {
            return null;
        }

        boolean            storedEntityHoldsClassification = this.holdsClassification(storedEntity, classificationTypeName);
        List<EntityDetail> duplicates                      = new ArrayList<>();

        if (((includeAllHolders) || (! storedEntityHoldsClassification)) &&
            (this.holdsClassification(storedEntity, OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName)))
        {
            DuplicateEntityIterator duplicateEntityIterator = new DuplicateEntityIterator(this,
                                                                                          errorHandler,
                                                                                          invalidParameterHandler,
                                                                                          userId,
                                                                                          storedEntity,
                                                                                          entityTypeName,
                                                                                          null,
                                                                                          null,
                                                                                          SequencingOrder.CREATION_DATE_RECENT,
                                                                                          null,
                                                                                          forLineage,
                                                                                          false,
                                                                                          effectiveTime,
                                                                                          methodName);

            while (duplicateEntityIterator.morePeersToReceive())
            {
                EntityDetail duplicate = duplicateEntityIterator.getNextPeer();

                if ((duplicate != null) &&
                    (! entityGUID.equals(duplicate.getGUID())) &&
                    (this.holdsClassification(duplicate, classificationTypeName)))
                {
                    duplicates.add(duplicate);
                }
            }
        }

        return new ClassificationHolders(storedEntity, storedEntityHoldsClassification, duplicates);
    }


    /**
     * Return whether the entity, as stored, holds the named classification.
     *
     * @param entity entity to test
     * @param classificationTypeName name of the classification's type
     * @return boolean
     */
    private boolean holdsClassification(EntityDetail entity,
                                        String       classificationTypeName)
    {
        return this.getStoredClassification(entity, classificationTypeName) != null;
    }


    /**
     * Select the entity holding the most recently updated version of the classification.  This is the version that the combined
     * view of the duplicates shows, and so the one that the caller has seen.  Ties go to the first entity, as they do when the
     * view is built.
     *
     * @param holders entities holding the classification
     * @param classificationTypeName name of the classification's type
     * @return the selected entity
     */
    private EntityDetail getLatestClassificationHolder(List<EntityDetail> holders,
                                                       String             classificationTypeName)
    {
        EntityDetail   latestHolder         = null;
        Classification latestClassification = null;

        for (EntityDetail holder : holders)
        {
            Classification classification = this.getStoredClassification(holder, classificationTypeName);

            if ((latestHolder == null) ||
                ((classification != null) && (latestClassification != null) && (errorHandler.validateIsLatestUpdate(latestClassification, classification))))
            {
                latestHolder         = holder;
                latestClassification = classification;
            }
        }

        return latestHolder;
    }


    /**
     * Return the named classification as stored in the entity.
     *
     * @param entity entity holding the classification
     * @param classificationTypeName name of the classification's type
     * @return classification or null
     */
    private Classification getStoredClassification(EntityDetail entity,
                                                   String       classificationTypeName)
    {
        if ((entity != null) && (entity.getClassifications() != null))
        {
            for (Classification classification : entity.getClassifications())
            {
                if ((classification != null) && (classificationTypeName.equals(classification.getName())))
                {
                    return classification;
                }
            }
        }

        return null;
    }


    /**
     * Record that a classification request has been applied to the duplicates that store the classification rather than
     * to the requested entity.
     *
     * @param classificationTypeName name of the classification's type
     * @param entityGUID unique identifier of the requested entity
     * @param holders entities the request was applied to
     * @param requestName name of the request (classify, reclassify, declassify)
     * @param methodName calling method
     */
    private void logClassificationRedirect(String             classificationTypeName,
                                           String             entityGUID,
                                           List<EntityDetail> holders,
                                           String             requestName,
                                           String             methodName)
    {
        if (auditLog != null)
        {
            List<String> holderGUIDs = new ArrayList<>();

            for (EntityDetail holder : holders)
            {
                holderGUIDs.add(holder.getGUID());
            }

            auditLog.logMessage(methodName,
                                RepositoryHandlerAuditCode.DUPLICATE_CLASSIFICATION_REDIRECTED.getMessageDefinition(classificationTypeName,
                                                                                                                    entityGUID,
                                                                                                                    holderGUIDs.toString(),
                                                                                                                    requestName,
                                                                                                                    methodName));
        }
    }


    /**
     * Remove an entity from the open metadata repository if the validating properties match. The external source identifiers
     * are used to validate the provenance of the entity before the update.  If they are null,
     * only local cohort entities can be updated.  If they are not null, they need to match the instance's
     * metadata collection identifiers.
     *
     * @param userId                          calling user
     * @param externalSourceGUID              unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName              unique name for the external source.
     * @param obsoleteEntityGUID              unique identifier of the entity
     * @param obsoleteEntityGUIDParameterName name for unique identifier of the entity
     * @param entityTypeGUID                  type of entity to delete
     * @param entityTypeName                  name of the entity's type
     * @param validatingPropertyName          name of property that should be in the entity if we have the correct one.
     * @param validatingProperty              value of property that should be in the entity if we have the correct one.
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage                   the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing       the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime                the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName                      name of calling method
     *
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     * @throws InvalidParameterException  mismatch on properties
     */
    public void removeEntity(String               userId,
                             String               externalSourceGUID,
                             String               externalSourceName,
                             String               obsoleteEntityGUID,
                             String               obsoleteEntityGUIDParameterName,
                             String               entityTypeGUID,
                             String               entityTypeName,
                             String               validatingPropertyName,
                             String               validatingProperty,
                             List<InstanceStatus> limitResultsByStatus,
                             Date                 asOfTime,
                             SequencingOrder      sequencingOrder,
                             String               sequencingPropertyName,
                             boolean              forLineage,
                             boolean              forDuplicateProcessing,
                             Date                 effectiveTime,
                             String               methodName) throws InvalidParameterException,
                                                                     UserNotAuthorizedException,
                                                                     PropertyServerException
    {
        final String localMethodName = "removeEntity";

        final String typeGUIDParameterName = "entityTypeGUID";
        final String typeNameParameterName = "entityTypeName";

        errorHandler.validateTypeIdentifiers(entityTypeGUID,
                                             typeGUIDParameterName,
                                             entityTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        try
        {
            EntityDetail obsoleteEntity = this.getEntityByGUID(userId,
                                                               obsoleteEntityGUID,
                                                               obsoleteEntityGUIDParameterName,
                                                               entityTypeName,
                                                               forLineage,
                                                               forDuplicateProcessing,
                                                               effectiveTime,
                                                               methodName);

            if (obsoleteEntity != null)
            {
                errorHandler.validateProvenance(userId,
                                                obsoleteEntity,
                                                obsoleteEntity.getGUID(),
                                                externalSourceGUID,
                                                externalSourceName,
                                                methodName);

                errorHandler.validateProperties(obsoleteEntity.getGUID(),
                                                validatingPropertyName,
                                                validatingProperty,
                                                obsoleteEntity.getProperties(),
                                                methodName);

                this.isolateAndRemoveEntity(userId,
                                            externalSourceGUID,
                                            externalSourceName,
                                            obsoleteEntity.getGUID(),
                                            entityTypeGUID,
                                            entityTypeName,
                                            limitResultsByStatus,
                                            asOfTime,
                                            sequencingOrder,
                                            sequencingPropertyName,
                                            forLineage,
                                            forDuplicateProcessing,
                                            methodName);
            }
        }
        catch (UserNotAuthorizedException | PropertyServerException | InvalidParameterException error)
        {
            throw error;
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }
    }


    /**
     * Remove an entity from the open metadata repository after checking that it is not connected to
     * anything else.  The repository handler helps to ensure that all relationships are deleted explicitly
     * ensuring the events are created and making it easier for third party repositories to keep track of
     * changes rather than have to implement the implied deletes from the logical graph.
     *
     * @param userId             calling user
     * @param externalSourceGUID unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName unique name for the external source.
     * @param obsoleteEntityGUID unique identifier of the entity
     * @param entityTypeGUID     type of entity to delete
     * @param entityTypeName     name of the entity's type
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage         the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param methodName         name of calling method
     *
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    private void isolateAndRemoveEntity(String               userId,
                                        String               externalSourceGUID,
                                        String               externalSourceName,
                                        String               obsoleteEntityGUID,
                                        String               entityTypeGUID,
                                        String               entityTypeName,
                                        List<InstanceStatus> limitResultsByStatus,
                                        Date                 asOfTime,
                                        SequencingOrder      sequencingOrder,
                                        String               sequencingPropertyName,
                                        boolean              forLineage,
                                        boolean              forDuplicateProcessing,
                                        String               methodName) throws UserNotAuthorizedException,
                                                                                PropertyServerException,
                                                                                InvalidParameterException
    {
        final String localMethodName = "isolateAndRemoveEntity";

        final String typeGUIDParameterName = "entityTypeGUID";
        final String typeNameParameterName = "entityTypeName";

        errorHandler.validateTypeIdentifiers(entityTypeGUID,
                                             typeGUIDParameterName,
                                             entityTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        this.removeAllRelationshipsOfType(userId,
                                          externalSourceGUID,
                                          externalSourceName,
                                          obsoleteEntityGUID,
                                          entityTypeName,
                                          null,
                                          null,
                                          limitResultsByStatus,
                                          asOfTime,
                                          sequencingOrder,
                                          sequencingPropertyName,
                                          forLineage,
                                          forDuplicateProcessing,
                                          null,
                                          methodName);

        auditLog.logMessage(methodName, RepositoryHandlerAuditCode.ENTITY_DELETED.getMessageDefinition(obsoleteEntityGUID, entityTypeName, entityTypeGUID, methodName));

        try
        {
            metadataCollection.deleteEntity(userId, entityTypeGUID, entityTypeName, obsoleteEntityGUID);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.FunctionNotSupportedException error)
        {
            this.purgeEntity(userId, obsoleteEntityGUID, entityTypeGUID, entityTypeName, true, methodName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }
    }


    /**
     * Purge an entity stored in a repository that does not support delete.
     *
     * @param userId             calling user
     * @param obsoleteEntityGUID unique identifier of the entity
     * @param entityTypeGUID     type of entity to delete
     * @param entityTypeName     name of the entity's type
     * @param methodName         name of calling method
     *
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void purgeEntity(String userId,
                            String obsoleteEntityGUID,
                            String entityTypeGUID,
                            String entityTypeName,
                            String methodName) throws UserNotAuthorizedException,
                                                      PropertyServerException
    {
        this.purgeEntity(userId, obsoleteEntityGUID, entityTypeGUID, entityTypeName, false, methodName);
    }


    /**
     * Purge an entity, recording in the audit log when the purge stands in for a soft delete that the
     * repository does not support.  A purge that was asked for is not reported that way: the message says the
     * repository cannot soft-delete, which is untrue of a purge requested on purpose, and a cascaded purge of a
     * large anchored graph filled the log with it.
     *
     * @param userId             calling user
     * @param obsoleteEntityGUID unique identifier of the entity
     * @param entityTypeGUID     type of entity to delete
     * @param entityTypeName     name of the entity's type
     * @param insteadOfSoftDelete the purge is being done because the repository could not soft-delete the entity
     * @param methodName         name of calling method
     *
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    private void purgeEntity(String  userId,
                             String  obsoleteEntityGUID,
                             String  entityTypeGUID,
                             String  entityTypeName,
                             boolean insteadOfSoftDelete,
                             String  methodName) throws UserNotAuthorizedException,
                                                        PropertyServerException
    {
        final String localMethodName = "purgeEntity";

        final String typeGUIDParameterName = "entityTypeGUID";
        final String typeNameParameterName = "entityTypeName";

        errorHandler.validateTypeIdentifiers(entityTypeGUID,
                                             typeGUIDParameterName,
                                             entityTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        try
        {
            metadataCollection.purgeEntity(userId, entityTypeGUID, entityTypeName, obsoleteEntityGUID);

            if (insteadOfSoftDelete)
            {
                auditLog.logMessage(methodName,
                                    RepositoryHandlerAuditCode.ENTITY_PURGED.getMessageDefinition(obsoleteEntityGUID,
                                                                                                  entityTypeName,
                                                                                                  entityTypeGUID,
                                                                                                  methodName,
                                                                                                  metadataCollection.getMetadataCollectionId(userId)));
            }
        }
        catch (UserNotAuthorizedException error)
        {
            throw error;
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }
    }


    /**
     * Restore the requested entity to the state it was before it was deleted.
     *
     * @param userId             unique identifier for requesting user.
     * @param externalSourceGUID unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName unique name for the external source.
     * @param deletedEntityGUID  String unique identifier (guid) for the entity.
     * @param methodName         name of calling method
     *
     * @return restored entity
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public EntityDetail restoreEntity(String userId,
                                      String externalSourceGUID,
                                      String externalSourceName,
                                      String deletedEntityGUID,
                                      String methodName) throws UserNotAuthorizedException,
                                                                PropertyServerException
    {
        final String localMethodName = "restoreEntity";

        try
        {
            EntityDetail entity = metadataCollection.restoreEntity(userId, deletedEntityGUID);

            if (entity != null)
            {
                errorHandler.validateProvenance(userId,
                                                entity,
                                                deletedEntityGUID,
                                                externalSourceGUID,
                                                externalSourceName,
                                                methodName);
            }

            return entity;
        }
        catch (UserNotAuthorizedException error)
        {
            /*
             * This comes from validateProvenance.  The call to validate provenance is in the try...catch
             * in case the caller has passed bad parameters.
             */
            throw error;
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Return the list of entities of the requested type.
     *
     * @param userId         user making the request
     * @param entityTypeGUID identifier for the entity's type
     * @param entityTypeName name for the entity's type
     * @param limitResultsByStatus only return elements that have the requested status (null means all statuses
     * @param limitResultsByClassification only return elements that have the requested classification(s)
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param startingFrom   initial position in the stored list.
     * @param pageSize       maximum number of definitions to return on this call.
     * @param effectiveTime  the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName     name of calling method
     *
     * @return retrieved entities or null
     *
     * @throws PropertyServerException    problem accessing the property server
     * @throws UserNotAuthorizedException security access problem
     */
    public List<EntityDetail> getEntitiesForType(String               userId,
                                                 String               entityTypeGUID,
                                                 String               entityTypeName,
                                                 List<InstanceStatus> limitResultsByStatus,
                                                 List<String>         limitResultsByClassification,
                                                 Date                 asOfTime,
                                                 SequencingOrder      sequencingOrder,
                                                 String               sequencingPropertyName,
                                                 boolean              forLineage,
                                                 boolean              forDuplicateProcessing,
                                                 int                  startingFrom,
                                                 int                  pageSize,
                                                 Date                 effectiveTime,
                                                 String               methodName) throws UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        final String localMethodName = "getEntitiesForType";

        final String typeGUIDParameterName = "entityTypeGUID";
        final String typeNameParameterName = "entityTypeName";

        errorHandler.validateTypeIdentifiers(entityTypeGUID,
                                             typeGUIDParameterName,
                                             entityTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        try
        {
            List<EntityDetail> retrievedEntities = this.retrieveInBatches(startingFrom,
                                                                          pageSize,
                                                                          (batchStartingFrom, batchPageSize) -> metadataCollection.findEntitiesByProperty(userId,
                                                                                                                                                          entityTypeGUID,
                                                                                                                                                          null,
                                                                                                                                                          null,
                                                                                                                                                          batchStartingFrom,
                                                                                                                                                          limitResultsByStatus,
                                                                                                                                                          limitResultsByClassification,
                                                                                                                                                          asOfTime,
                                                                                                                                                          sequencingPropertyName,
                                                                                                                                                          sequencingOrder,
                                                                                                                                                          batchPageSize));


            /*
             * Results will be empty only if all retrieved entities are filtered out - this means the caller should retrieve again to get
             * more results. (Null means no more to receive.)
             */
            if (retrievedEntities != null)
            {
                return this.validateEntities(userId,
                                             retrievedEntities,
                                             entityTypeName,
                                             limitResultsByStatus,
                                             asOfTime,
                                             sequencingOrder,
                                             sequencingPropertyName,
                                             forLineage,
                                             forDuplicateProcessing,
                                             effectiveTime,
                                             methodName);
            }
            else if (log.isDebugEnabled())
            {
                log.debug("No entities of type {}", entityTypeGUID);
            }
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Return the entity at the other end of the requested relationship type.  The assumption is that this is a 0..1
     * relationship so one entity (or null) is returned.  If lots of relationships are found then the
     * PropertyServerException is thrown.
     *
     * @param userId  user making the request
     * @param startingEntityGUID  starting entity's GUID
     * @param startingEntityTypeName  starting entity's type name
     * @param relationshipTypeGUID  identifier for the relationship to follow
     * @param relationshipTypeName  type name for the relationship to follow
     * @param methodName  name of calling method
     * @return retrieved entity or null
     * @throws InvalidParameterException bad starting entity
     * @throws PropertyServerException problem accessing the property server
     * @throws UserNotAuthorizedException security access problem
     */
    public EntityDetail getEntityForRelationshipType(String userId,
                                                     String startingEntityGUID,
                                                     String startingEntityTypeName,
                                                     String relationshipTypeGUID,
                                                     String relationshipTypeName,
                                                     String methodName) throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        final  String startingEntityGUIDParameterName= "startingEntityGUID";

        Date effectiveTime = new Date();

        EntityDetail startingEntity = this.getEntityByGUID(userId,
                                                           startingEntityGUID,
                                                           startingEntityGUIDParameterName,
                                                           startingEntityTypeName,
                                                           false,
                                                           false,
                                                           effectiveTime,
                                                           methodName);

        return getEntityForRelationshipType(userId,
                                            startingEntity,
                                            startingEntityTypeName,
                                            relationshipTypeGUID,
                                            relationshipTypeName,
                                            null,
                                            0,
                                            null,
                                            0,
                                            null,
                                            null,
                                            SequencingOrder.CREATION_DATE_RECENT,
                                            null,
                                            false,
                                            false,
                                            effectiveTime,
                                            methodName);
    }


    /**
     * Return the entity at the other end of the requested relationship type.  The assumption is that this is a 0..1
     * relationship so one entity (or null) is returned.  If lots of relationships are found then the
     * PropertyServerException is thrown.
     *
     * @param userId  user making the request
     * @param startingEntity starting entity
     * @param startingEntityTypeName  starting entity's type name
     * @param relationshipTypeGUID  identifier for the relationship to follow
     * @param relationshipTypeName  type name for the relationship to follow
     * @param statusPropertyName name of the property to check that the status is acceptable
     * @param statusThreshold the value of status that the relationship property must be equal to or greater
     * @param returningEntityTypeName the type of the resulting entity
     * @param attachmentEntityEnd which relationship end should the attached entity be located? 0=either end; 1=end1; 2=end2
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName  name of calling method
     * @return retrieved entity or null
     * @throws InvalidParameterException bad starting entity
     * @throws PropertyServerException problem accessing the property server
     * @throws UserNotAuthorizedException security access problem
     */
    public EntityDetail getEntityForRelationshipType(String               userId,
                                                     EntityDetail         startingEntity,
                                                     String               startingEntityTypeName,
                                                     String               relationshipTypeGUID,
                                                     String               relationshipTypeName,
                                                     String               statusPropertyName,
                                                     int                  statusThreshold,
                                                     String               returningEntityTypeName,
                                                     int                  attachmentEntityEnd,
                                                     List<InstanceStatus> limitResultsByStatus,
                                                     Date                 asOfTime,
                                                     SequencingOrder      sequencingOrder,
                                                     String               sequencingPropertyName,
                                                     boolean              forLineage,
                                                     boolean              forDuplicateProcessing,
                                                     Date                 effectiveTime,
                                                     String               methodName) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        final String localMethodName = "getEntityForRelationshipType";

        final String typeGUIDParameterName = "relationshipTypeGUID";
        final String typeNameParameterName = "relationshipTypeName";

        errorHandler.validateTypeIdentifiers(relationshipTypeGUID,
                                             typeGUIDParameterName,
                                             relationshipTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        List<Relationship> filteredRelationships = this.getRelationshipsByType(userId, startingEntity, startingEntityTypeName, relationshipTypeGUID, relationshipTypeName, attachmentEntityEnd, limitResultsByStatus, asOfTime, sequencingOrder, sequencingPropertyName, forLineage, forDuplicateProcessing, 0, 0, effectiveTime, methodName);
        Relationship       resultingRelationship = null;

        if ((filteredRelationships != null) && (filteredRelationships.size() == 1))
        {
            resultingRelationship = filteredRelationships.get(0);

            if (! errorHandler.validateStatus(statusPropertyName, statusThreshold, resultingRelationship.getProperties(), methodName))
            {
                resultingRelationship = null;
            }
        }
        else if ((filteredRelationships != null) && (filteredRelationships.size() > 1))
        {
            errorHandler.handleAmbiguousRelationships(startingEntity.getGUID(),
                                                      startingEntityTypeName,
                                                      relationshipTypeName,
                                                      filteredRelationships,
                                                      methodName);
        }

        if (resultingRelationship != null)
        {
            EntityProxy requiredEnd = resultingRelationship.getEntityOneProxy();
            EntityProxy startingEnd = resultingRelationship.getEntityTwoProxy();

            if (startingEntity.getGUID().equals(requiredEnd.getGUID()))
            {
                requiredEnd = resultingRelationship.getEntityTwoProxy();
                startingEnd = resultingRelationship.getEntityOneProxy();
            }

            errorHandler.validateInstanceType(startingEnd, startingEntityTypeName, methodName, localMethodName);
            errorHandler.validateInstanceType(requiredEnd, returningEntityTypeName, methodName, localMethodName);

            final String guidParameterName = "requiredEnd.getGUID";
            return this.getEntityByGUID(userId,
                                        requiredEnd.getGUID(),
                                        guidParameterName,
                                        returningEntityTypeName,
                                        forLineage,
                                        forDuplicateProcessing,
                                        effectiveTime,
                                        methodName);
        }

        return null;
    }


    /**
     * Return the list of entities at the other end of the requested relationship type.  The returned entities will be from relationships
     * that have an effective date of now.
     *
     * @param userId                 user making the request
     * @param startingEntityGUID     starting entity's GUID
     * @param startingEntityTypeName starting entity's type name
     * @param relationshipTypeGUID   identifier for the relationship to follow
     * @param relationshipTypeName   type name for the relationship to follow
     * @param startingFrom           initial position in the stored list.
     * @param pageSize               maximum number of definitions to return on this call.
     * @param methodName             name of calling method
     *
     * @return retrieved entities or null
     *
     * @throws InvalidParameterException the bean properties are invalid
     * @throws PropertyServerException    problem accessing the property server
     * @throws UserNotAuthorizedException security access problem
     */
    @Deprecated
    public List<EntityDetail> getEntitiesForRelationshipType(String userId,
                                                             String startingEntityGUID,
                                                             String startingEntityTypeName,
                                                             String relationshipTypeGUID,
                                                             String relationshipTypeName,
                                                             int    startingFrom,
                                                             int    pageSize,
                                                             String methodName) throws InvalidParameterException,
                                                                                       UserNotAuthorizedException,
                                                                                       PropertyServerException
    {
        return this.getEntitiesForRelationshipType(userId,
                                                   startingEntityGUID,
                                                   startingEntityTypeName,
                                                   relationshipTypeGUID,
                                                   relationshipTypeName,
                                                   0,
                                                   null,
                                                   null,
                                                   null,
                                                   null,
                                                   false,
                                                   false,
                                                   startingFrom,
                                                   pageSize,
                                                   new Date(),
                                                   methodName);
    }


    /**
     * Return the list of entities at the other end of the requested relationship type.
     *
     * @param userId                 user making the request
     * @param startingEntityGUID     starting entity's GUID
     * @param startingEntityTypeName starting entity's type name
     * @param relationshipTypeGUID   identifier for the relationship to follow
     * @param relationshipTypeName   type name for the relationship to follow
     * @param attachmentEntityEnd    0 means either end, 1 means only take from end 1, 2 means only take from end 2
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage             the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param startingFrom           initial position in the stored list.
     * @param pageSize               maximum number of definitions to return on this call
     * @param effectiveTime          the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName             name of calling method
     *
     * @return retrieved entities or null
     *
     * @throws InvalidParameterException the bean properties are invalid
     * @throws PropertyServerException    problem accessing the property server
     * @throws UserNotAuthorizedException security access problem
     */
    public List<EntityDetail> getEntitiesForRelationshipType(String               userId,
                                                             String               startingEntityGUID,
                                                             String               startingEntityTypeName,
                                                             String               relationshipTypeGUID,
                                                             String               relationshipTypeName,
                                                             int                  attachmentEntityEnd,
                                                             List<InstanceStatus> limitResultsByStatus,
                                                             Date                 asOfTime,
                                                             SequencingOrder      sequencingOrder,
                                                             String               sequencingPropertyName,
                                                             boolean              forLineage,
                                                             boolean              forDuplicateProcessing,
                                                             int                  startingFrom,
                                                             int                  pageSize,
                                                             Date                 effectiveTime,
                                                             String               methodName) throws InvalidParameterException,
                                                                                                     UserNotAuthorizedException,
                                                                                                     PropertyServerException
    {
        final String localMethodName = "getEntitiesForRelationshipType";

        final String typeGUIDParameterName = "relationshipTypeGUID";
        final String typeNameParameterName = "relationshipTypeName";

        errorHandler.validateTypeIdentifiers(relationshipTypeGUID,
                                             typeGUIDParameterName,
                                             relationshipTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        final String guidParameterName = "startingEntityGUID";

        EntityDetail startingEntity = this.getEntityByGUID(userId,
                                                           startingEntityGUID,
                                                           guidParameterName,
                                                           startingEntityTypeName,
                                                           forLineage,
                                                           forDuplicateProcessing,
                                                           effectiveTime,
                                                           methodName);

        if (startingEntity != null)
        {
            List<Relationship> relationships = getRelationshipsByType(userId,
                                                                      startingEntity,
                                                                      startingEntityTypeName,
                                                                      relationshipTypeGUID,
                                                                      relationshipTypeName,
                                                                      attachmentEntityEnd,
                                                                      limitResultsByStatus,
                                                                      asOfTime,
                                                                      sequencingOrder,
                                                                      sequencingPropertyName,
                                                                      forLineage,
                                                                      forDuplicateProcessing,
                                                                      startingFrom,
                                                                      pageSize,
                                                                      effectiveTime,
                                                                      methodName);

            if (relationships != null)
            {
                List<EntityDetail> results = new ArrayList<>();

                for (Relationship relationship : relationships)
                {
                    if (relationship != null)
                    {
                        EntityProxy requiredEnd = getOtherEnd(startingEntityGUID, startingEntityTypeName, relationship, attachmentEntityEnd, methodName);

                        EntityDetail entity = this.getEntityByGUID(userId,
                                                                   requiredEnd.getGUID(),
                                                                   guidParameterName,
                                                                   requiredEnd.getType().getTypeDefName(),
                                                                   forLineage,
                                                                   forDuplicateProcessing,
                                                                   effectiveTime,
                                                                   methodName);

                        if (entity != null)
                        {
                            results.add(entity);
                        }
                    }
                }

                return this.validateEntities(userId,
                                             results,
                                             null,
                                             limitResultsByStatus,
                                             asOfTime,
                                             sequencingOrder,
                                             sequencingPropertyName,
                                             forLineage,
                                             forDuplicateProcessing,
                                             effectiveTime,
                                             methodName);
            }
            else
            {
                if (log.isDebugEnabled())
                {
                    log.debug("No relationships of type " + relationshipTypeName +
                                      " found for " + startingEntityTypeName + " entity " + startingEntityGUID);
                }
            }
        }

        return null;
    }


    /**
     * Retrieve the relationships of a type attached to an entity, asking the repository to apply the end
     * constraint rather than applying it here afterwards.
     * <br>
     * getRelationshipsForEntity() can only say "attached to this entity", so which end the entity sits at,
     * and which entity is at the other one, had to be sorted out after the rows came back.  That is a
     * larger read than the question needs, and - because the repository has already applied paging by the
     * time the sorting out happens - it hands back short pages while matches remain unseen.  A caller
     * asking for twenty can be given five.
     * <br>
     * findRelationships() takes the ends as part of the query, so the page the repository returns is a page
     * of answers.  It is used whenever the caller has said which end the entity is at; a request that will
     * take either end still goes the old way, since one call cannot express "A at end 1 with B at end 2, or
     * the reverse".
     *
     * @param userId calling user
     * @param entityGUID the entity the relationships are attached to
     * @param attachmentEntityGUID the entity that must be at the other end, or null for any
     * @param attachmentEntityTypeGUID the type the entity at the other end must belong to, or null for any
     * @param relationshipTypeGUID type of relationship required
     * @param attachmentEntityEnd which end the attachment is at - 0 means either
     * @param startingFrom initial position in the stored list
     * @param pageSize maximum number of relationships to return
     * @param limitResultsByStatus statuses to restrict the results to
     * @param asOfTime historical query time, or null for the present
     * @param sequencingPropertyName property to sequence on
     * @param sequencingOrder how the results should be ordered
     * @param effectiveTime the time the results have to be in effect at, or null for any - expressed as a
     *                      query condition so that instances outside their effectivity window are not
     *                      returned at all, rather than returned and discarded after the page was chosen
     * @return retrieved relationships
     * @throws Exception problem talking to the repository
     */
    private List<Relationship> getRelationshipsFromRepository(String               userId,
                                                              String               entityGUID,
                                                              String               attachmentEntityGUID,
                                                              String               attachmentEntityTypeGUID,
                                                              String               relationshipTypeGUID,
                                                              int                  attachmentEntityEnd,
                                                              int                  startingFrom,
                                                              int                  pageSize,
                                                              List<InstanceStatus> limitResultsByStatus,
                                                              Date                 asOfTime,
                                                              String               sequencingPropertyName,
                                                              SequencingOrder      sequencingOrder,
                                                              Date                 effectiveTime) throws Exception
    {
        if ((attachmentEntityEnd != 1) && (attachmentEntityEnd != 2))
        {
            /*
             * The entity may be at either end, which is not expressible as a single end-constrained query.
             */
            return this.retrieveInBatches(startingFrom,
                                          pageSize,
                                          (batchStartingFrom, batchPageSize) -> metadataCollection.getRelationshipsForEntity(userId,
                                                                                                                             entityGUID,
                                                                                                                             relationshipTypeGUID,
                                                                                                                             batchStartingFrom,
                                                                                                                             limitResultsByStatus,
                                                                                                                             asOfTime,
                                                                                                                             sequencingPropertyName,
                                                                                                                             sequencingOrder,
                                                                                                                             batchPageSize));
        }

        /*
         * attachmentEntityEnd names the end the *attachment* is at, so the starting entity is at the other.
         */
        List<String> end1EntityGUIDs = new ArrayList<>();
        List<String> end2EntityGUIDs = new ArrayList<>();

        String end1EntityTypeGUID = null;
        String end2EntityTypeGUID = null;

        if (attachmentEntityEnd == 1)
        {
            end2EntityGUIDs.add(entityGUID);

            if (attachmentEntityGUID != null)
            {
                end1EntityGUIDs.add(attachmentEntityGUID);
            }

            end1EntityTypeGUID = attachmentEntityTypeGUID;
        }
        else
        {
            end1EntityGUIDs.add(entityGUID);

            if (attachmentEntityGUID != null)
            {
                end2EntityGUIDs.add(attachmentEntityGUID);
            }

            end2EntityTypeGUID = attachmentEntityTypeGUID;
        }

        final String end1TypeGUID = end1EntityTypeGUID;
        final String end2TypeGUID = end2EntityTypeGUID;

        return this.retrieveInBatches(startingFrom,
                                      pageSize,
                                      (batchStartingFrom, batchPageSize) -> metadataCollection.findRelationships(userId,
                                                                                                                 relationshipTypeGUID,
                                                                                                                 null,
                                                                                                                 false,
                                                                                                                 (end1EntityGUIDs.isEmpty() ? null : end1EntityGUIDs),
                                                                                                                 end1TypeGUID,
                                                                                                                 (end2EntityGUIDs.isEmpty() ? null : end2EntityGUIDs),
                                                                                                                 end2TypeGUID,
                                                                                                                 EndMatchCriteria.BOTH,
                                                                                                                 this.getEffectivitySearchProperties(effectiveTime),
                                                                                                                 batchStartingFrom,
                                                                                                                 limitResultsByStatus,
                                                                                                                 asOfTime,
                                                                                                                 sequencingPropertyName,
                                                                                                                 sequencingOrder,
                                                                                                                 batchPageSize));
    }


    /**
     * Filter out the relationships where the entity used to retrieve the relationships is at the wrong end.
     *
     * @param receivedRelationships list of relationships retrieved from the repositories
     * @param retrievingEntity entity used as a starting point in the query
     * @param attachmentEntityEnd which end should the receiving entity be in the relationship (0 is either end)
     * @param forDuplicateProcessing is this call part of duplicate processing?
     * @return filtered list
     */
    private List<Relationship> filterRelationshipsByEntityEnd(List<Relationship> receivedRelationships,
                                                              EntityDetail       retrievingEntity,
                                                              int                attachmentEntityEnd,
                                                              boolean            forDuplicateProcessing)
    {
        if (receivedRelationships == null)
        {
            log.debug("No relationships retrieved for entity " + retrievingEntity.getGUID());
            return null;
        }

        List<Relationship> notDeDupRelationships;

        if (forDuplicateProcessing)
        {
            notDeDupRelationships = receivedRelationships;
        }
        else
        {
            notDeDupRelationships = new ArrayList<>();

            for (Relationship receivedRelationship : receivedRelationships)
            {
                if ((receivedRelationship != null) && (! peerDuplicateLink.equals(receivedRelationship.getType().getTypeDefName())) && (! consolidatedDuplicateLinkName.equals(receivedRelationship.getType().getTypeDefName())))
                {
                    notDeDupRelationships.add(receivedRelationship);
                }
            }
        }

        if (attachmentEntityEnd == 1)
        {
            /*
             * Remove relationships where the retrieving entity is not at end 2.
             */
            List<Relationship> filteredRelationships = new ArrayList<>();

            for (Relationship retrievedRelationship : notDeDupRelationships)
            {
                if (retrievedRelationship != null)
                {
                    if (retrievingEntity.getGUID().equals(retrievedRelationship.getEntityTwoProxy().getGUID()))
                    {
                        filteredRelationships.add(retrievedRelationship);
                    }
                }
            }

            log.debug(filteredRelationships.size() + " relationships returned after filtering for attachmentEntityEnd=1 and entity " + retrievingEntity.getGUID());
            return filteredRelationships;
        }

        if (attachmentEntityEnd == 2)
        {
            /*
             * Remove relationships where the retrieving entity is not at end 1.
             */
            List<Relationship> filteredRelationships = new ArrayList<>();

            for (Relationship retrievedRelationship : notDeDupRelationships)
            {
                if (retrievedRelationship != null)
                {
                    if (retrievingEntity.getGUID().equals(retrievedRelationship.getEntityOneProxy().getGUID()))
                    {
                        filteredRelationships.add(retrievedRelationship);
                    }
                }
            }

            log.debug(filteredRelationships.size() + " relationships returned after filtering for attachmentEntityEnd=2 and entity " + retrievingEntity.getGUID());
            return filteredRelationships;
        }

        /*
         * Nothing to do because the attachment entity end is 0 - meaning that the receiving entity can be at either end.
         */
        log.debug(notDeDupRelationships.size() + " relationships returned after filtering for attachmentEntityEnd=0 and entity " + retrievingEntity.getGUID());

        return notDeDupRelationships;
    }


    /**
     * Return the entity proxy for the related entity.
     *
     * @param startingEntityGUID unique identifier of the starting entity
     * @param relationship relationship to another entity
     * @return proxy to the other entity.
     */
    public  EntityProxy  getOtherEnd(String       startingEntityGUID,
                                     Relationship relationship)
    {
        if (relationship != null)
        {
            EntityProxy entityProxy = relationship.getEntityOneProxy();

            if (entityProxy != null)
            {
                if (startingEntityGUID.equals(entityProxy.getGUID()))
                {
                    entityProxy = relationship.getEntityTwoProxy();
                }
            }

            return entityProxy;
        }

        return null;
    }


    /**
     * Return the entity proxy for the related entity.
     *
     * @param startingEntityGUID unique identifier of the starting entity
     * @param startingEntityTypeName type of the entity
     * @param relationship relationship to another entity
     * @param attachmentEntityEnd which relationship end should the attached entity be located? 0=either end; 1=end1; 2=end2
     * @param methodName calling method
     * @return proxy to the other entity.
     * @throws InvalidParameterException the type of the starting entity is incorrect
     */
    public  EntityProxy  getOtherEnd(String       startingEntityGUID,
                                     String       startingEntityTypeName,
                                     Relationship relationship,
                                     int          attachmentEntityEnd,
                                     String       methodName) throws InvalidParameterException
    {
        final String localMethodName = "getOtherEnd";

        if (relationship != null)
        {
            if (attachmentEntityEnd == 1)
            {
                errorHandler.validateInstanceType(relationship.getEntityTwoProxy(), startingEntityTypeName, methodName, localMethodName);

                return relationship.getEntityOneProxy();
            }
            else if (attachmentEntityEnd == 2)
            {
                errorHandler.validateInstanceType(relationship.getEntityOneProxy(), startingEntityTypeName, methodName, localMethodName);

                return relationship.getEntityTwoProxy();
            }
            else
            {
                EntityProxy requiredEnd = relationship.getEntityOneProxy();
                EntityProxy startingEnd = relationship.getEntityTwoProxy();

                if (startingEntityGUID.equals(requiredEnd.getGUID()))
                {
                    requiredEnd = relationship.getEntityTwoProxy();
                    startingEnd = relationship.getEntityOneProxy();
                }

                errorHandler.validateInstanceType(startingEnd, startingEntityTypeName, methodName, localMethodName);

                return requiredEnd;
            }
        }

        return null;
    }


    /**
     * Return the requested entity, converting any errors from the repository services into the local
     * OMAS exceptions.
     *
     * @param userId calling user
     * @param guid unique identifier for the entity
     * @param guidParameterName name of the guid parameter for error handling
     * @param entityTypeName expected type of the entity
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing       the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime          the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method name
     *
     * @return entity detail object
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the entity.
     */
    public EntityDetail   getEntityByGUID(String  userId,
                                          String  guid,
                                          String  guidParameterName,
                                          String  entityTypeName,
                                          boolean forLineage,
                                          boolean forDuplicateProcessing,
                                          Date    effectiveTime,
                                          String  methodName) throws InvalidParameterException,
                                                                     UserNotAuthorizedException,
                                                                     PropertyServerException
    {
        return this.getEntityByGUID(userId, guid, guidParameterName, entityTypeName, forLineage, forDuplicateProcessing, null, effectiveTime, methodName);
    }


    /**
     * Return the requested entity, converting any errors from the repository services into the local
     * OMAS exceptions.
     *
     * @param userId calling user
     * @param guid unique identifier for the entity
     * @param guidParameterName name of the guid parameter for error handling
     * @param entityTypeName expected type of the entity
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing       the request is for duplicate processing and so must not deduplicate
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param effectiveTime          the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method name
     *
     * @return entity detail object
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the entity.
     */
    public EntityDetail   getEntityByGUID(String  userId,
                                          String  guid,
                                          String  guidParameterName,
                                          String  entityTypeName,
                                          boolean forLineage,
                                          boolean forDuplicateProcessing,
                                          Date    asOfTime,
                                          Date    effectiveTime,
                                          String  methodName) throws InvalidParameterException,
                                                                     UserNotAuthorizedException,
                                                                     PropertyServerException
    {
        final String localMethodName = "getEntityByGUID";

        EntityDetail entity = validateEntityGUID(userId, guid, guidParameterName, entityTypeName, asOfTime, methodName);

        if (entity != null)
        {
            log.debug("retrievedEntity=" + entity.getGUID());
        }
        else
        {
            log.debug("No retrievedEntity");
        }

        EntityDetail verifiedEntity = this.validateRetrievedEntity(userId,
                                                                   entity,
                                                                   entityTypeName,
                                                                   null,
                                                                   null,
                                                                   SequencingOrder.CREATION_DATE_RECENT,
                                                                   null,
                                                                   forLineage,
                                                                   forDuplicateProcessing,
                                                                   effectiveTime,
                                                                   methodName);

        if (verifiedEntity != null)
        {
            log.debug("verifiedEntity=" + verifiedEntity.getGUID());
            return verifiedEntity;
        }
        else if (entity != null)
        {
            log.debug("No verifiedEntity");

            List<String> classificationNames = new ArrayList<>();

            if (entity.getClassifications() != null)
            {
                for (Classification classification : entity.getClassifications())
                {
                    if (classification != null)
                    {
                        classificationNames.add(classification.getName());
                    }
                }
            }

            String effectiveFromString = "<null>";
            String effectiveToString   = "<null>";
            String effectiveTimeString = "<null>";

            if (effectiveTime != null)
            {
                effectiveTimeString = effectiveTime + " (" + effectiveTime.getTime() + ")";
            }

            if (entity.getProperties() != null)
            {
                if (entity.getProperties().getEffectiveFromTime() != null)
                {
                    effectiveFromString = entity.getProperties().getEffectiveFromTime().toString() + " (" + entity.getProperties().getEffectiveFromTime().getTime() + ")";
                }
                if (entity.getProperties().getEffectiveToTime() != null)
                {
                    effectiveToString = entity.getProperties().getEffectiveToTime().toString() + " (" + entity.getProperties().getEffectiveToTime().getTime() + ")";
                }
            }

            InvalidParameterException error = new InvalidParameterException(RepositoryHandlerErrorCode.UNAVAILABLE_ENTITY.getMessageDefinition(entityTypeName,
                                                                                                                                               guid,
                                                                                                                                               localMethodName,
                                                                                                                                               methodName,
                                                                                                                                               userId,
                                                                                                                                               effectiveTimeString,
                                                                                                                                               effectiveFromString,
                                                                                                                                               effectiveToString,
                                                                                                                                               classificationNames.toString(),
                                                                                                                                               Boolean.toString(forLineage),
                                                                                                                                               Boolean.toString(forDuplicateProcessing)),
                                                                            this.getClass().getName(),
                                                                            methodName,
                                                                            guidParameterName);

            auditLog.logException(localMethodName,
                                  RepositoryHandlerAuditCode.UNAVAILABLE_ENTITY.getMessageDefinition(entityTypeName,
                                                                                                     guid,
                                                                                                     localMethodName,
                                                                                                     methodName,
                                                                                                     userId,
                                                                                                     effectiveTimeString,
                                                                                                     effectiveFromString,
                                                                                                     effectiveToString,
                                                                                                     classificationNames.toString(),
                                                                                                     Boolean.toString(forLineage),
                                                                                                     Boolean.toString(forDuplicateProcessing)),
                                  error);

            throw error;
        }

        throw new PropertyServerException(RepositoryHandlerErrorCode.NULL_ENTITY_RETURNED.getMessageDefinition(entityTypeName, guid, localMethodName, methodName, userId),
                                          this.getClass().getName(),
                                          methodName);
    }


    /**
     * Test whether an entity is of a particular type or not.
     *
     * @param userId calling user
     * @param guid unique identifier of the entity.
     * @param guidParameterName name of the parameter containing the guid.
     * @param entityTypeName name of the type to test for
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return boolean flag
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the entity.
     */
    public boolean isEntityATypeOf(String userId,
                                   String guid,
                                   String guidParameterName,
                                   String entityTypeName,
                                   Date   effectiveTime,
                                   String methodName) throws InvalidParameterException,
                                                             UserNotAuthorizedException,
                                                             PropertyServerException
    {
        final String localMethodName = "isEntityATypeOf";

        try
        {
            EntityDetail entity = metadataCollection.getEntityDetail(userId, guid);

            if ((entity == null) || (! this.isCorrectEffectiveTime(entity.getProperties(), effectiveTime)))
            {
                errorHandler.handleUnknownEntity(null, guid, entityTypeName, methodName, guidParameterName);
            }

            return errorHandler.isInstanceATypeOf(entity, entityTypeName, methodName);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.EntityNotKnownException error)
        {
            errorHandler.handleUnknownEntity(error, guid, entityTypeName, methodName, guidParameterName);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.EntityProxyOnlyException error)
        {
            errorHandler.handleEntityProxy(error, guid, entityTypeName, methodName, guidParameterName);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return false;
    }


    /**
     * Return the requested entity by name.  The sequencing property name ensure that all elements are returned
     * in the same order to ensure none are lost in the paging process.
     *
     * @param userId calling userId
     * @param nameProperties list of name properties to search on
     * @param entityTypeGUID unique identifier of the entity's type
     * @param limitResultsByStatus only return elements that have the requested status (null means all statuses
     * @param limitResultsByClassification only return elements that have the requested classification(s)
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param startingFrom initial position in the stored list
     * @param pageSize maximum number of definitions to return on this call
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of returned entities - null means no more to retrieve; list (even if empty) means more to receive
     *
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the entity.
     */
    public List<EntityDetail>  getEntitiesByName(String               userId,
                                                 InstanceProperties   nameProperties,
                                                 String               entityTypeGUID,
                                                 List<InstanceStatus> limitResultsByStatus,
                                                 List<String>         limitResultsByClassification,
                                                 Date                 asOfTime,
                                                 SequencingOrder      sequencingOrder,
                                                 String               sequencingPropertyName,
                                                 boolean              forLineage,
                                                 boolean              forDuplicateProcessing,
                                                 int                  startingFrom,
                                                 int                  pageSize,
                                                 Date                 effectiveTime,
                                                 String               methodName) throws UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        final String localMethodName = "getEntitiesByName";

        try
        {
            List<EntityDetail> retrievedEntities = this.retrieveInBatches(startingFrom,
                                                                          pageSize,
                                                                          (batchStartingFrom, batchPageSize) -> metadataCollection.findEntitiesByProperty(userId,
                                                                                                                                                          entityTypeGUID,
                                                                                                                                                          nameProperties,
                                                                                                                                                          MatchCriteria.ANY,
                                                                                                                                                          batchStartingFrom,
                                                                                                                                                          limitResultsByStatus,
                                                                                                                                                          limitResultsByClassification,
                                                                                                                                                          asOfTime,
                                                                                                                                                          sequencingPropertyName,
                                                                                                                                                          sequencingOrder,
                                                                                                                                                          batchPageSize));

            return this.validateEntities(userId,
                                         retrievedEntities,
                                         null,
                                         limitResultsByStatus,
                                         asOfTime,
                                         sequencingOrder,
                                         sequencingPropertyName,
                                         forLineage,
                                         forDuplicateProcessing,
                                         effectiveTime,
                                         methodName);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Return the entities that match all supplied properties.  The sequencing order is important if the
     * caller is paging to ensure that all the results are returned.
     *
     * @param userId calling userId
     * @param searchString string value to search on
     * @param startsWith true if the search should be for strings that start with the search string
     * @param endsWith true if the search should be for strings that end with the search string
     * @param ignoreCase true if the search should be case-insensitive
     * @param entityTypeGUID unique identifier of the entity's type
     * @param limitResultsByStatus only return elements that have the requested status (null means all statuses
     * @param limitResultsByClassification only return elements that have the requested classification(s)
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param startingFrom initial position in the stored list
     * @param pageSize maximum number of definitions to return on this call
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of returned entities - null means no more to retrieve; list (even if empty) means more to receive
     *
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the entity.
     */
    public List<EntityDetail>  getEntitiesByValue(String               userId,
                                                  String               searchString,
                                                  boolean              startsWith,
                                                  boolean              endsWith,
                                                  boolean              ignoreCase,
                                                  String               entityTypeGUID,
                                                  List<InstanceStatus> limitResultsByStatus,
                                                  List<String>         limitResultsByClassification,
                                                  Date                 asOfTime,
                                                  SequencingOrder      sequencingOrder,
                                                  String               sequencingPropertyName,
                                                  boolean              forLineage,
                                                  boolean              forDuplicateProcessing,
                                                  int                  startingFrom,
                                                  int                  pageSize,
                                                  Date                 effectiveTime,
                                                  String               methodName) throws UserNotAuthorizedException,
                                                                                          PropertyServerException
    {
        final String localMethodName = "getEntitiesByValue";

        try
        {
            List<EntityDetail> retrievedEntities = this.retrieveInBatches(startingFrom,
                                                                          pageSize,
                                                                          (batchStartingFrom, batchPageSize) -> metadataCollection.findEntitiesByPropertyValue(userId,
                                                                                                                                                               entityTypeGUID,
                                                                                                                                                               searchString,
                                                                                                                                                               startsWith,
                                                                                                                                                               endsWith,
                                                                                                                                                               ignoreCase,
                                                                                                                                                               batchStartingFrom,
                                                                                                                                                               limitResultsByStatus,
                                                                                                                                                               limitResultsByClassification,
                                                                                                                                                               asOfTime,
                                                                                                                                                               sequencingPropertyName,
                                                                                                                                                               sequencingOrder,
                                                                                                                                                               batchPageSize));

            return this.validateEntities(userId,
                                         retrievedEntities,
                                         null,
                                         limitResultsByStatus,
                                         asOfTime,
                                         sequencingOrder,
                                         sequencingPropertyName,
                                         forLineage,
                                         forDuplicateProcessing,
                                         effectiveTime,
                                         methodName);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Return the requested entities that match the requested type.
     *
     * @param userId calling userId
     * @param entityTypeGUID type of entity required
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param limitResultsByStatus By default, relationships in all non-DELETED statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values except DELETED.
     * @param startingFrom initial position in the stored list.
     * @param pageSize maximum number of definitions to return on this call.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the entity property that is to be used to sequence the results.
     *                                Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of returned entities - null means no more to retrieve; list (even if empty) means more to receive
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the entity.
     */
    public List<EntityDetail> getEntitiesByType(String               userId,
                                                String               entityTypeGUID,
                                                List<InstanceStatus> limitResultsByStatus,
                                                Date                 asOfTime,
                                                String               sequencingProperty,
                                                SequencingOrder      sequencingOrder,
                                                boolean              forLineage,
                                                boolean              forDuplicateProcessing,
                                                int                  startingFrom,
                                                int                  pageSize,
                                                Date                 effectiveTime,
                                                String               methodName) throws UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        final String localMethodName = "getEntitiesByType";

        try
        {
            List<EntityDetail> retrievedEntities = this.retrieveInBatches(startingFrom,
                                                                          pageSize,
                                                                          (batchStartingFrom, batchPageSize) -> metadataCollection.findEntitiesByProperty(userId,
                                                                                                                                                          entityTypeGUID,
                                                                                                                                                          null,
                                                                                                                                                          null,
                                                                                                                                                          batchStartingFrom,
                                                                                                                                                          limitResultsByStatus,
                                                                                                                                                          null,
                                                                                                                                                          asOfTime,
                                                                                                                                                          sequencingProperty,
                                                                                                                                                          sequencingOrder,
                                                                                                                                                          batchPageSize));

            return this.validateEntities(userId,
                                         retrievedEntities,
                                         null,
                                         limitResultsByStatus,
                                         asOfTime,
                                         sequencingOrder,
                                         sequencingProperty,
                                         forLineage,
                                         forDuplicateProcessing,
                                         effectiveTime,
                                         methodName);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Return a list of entities that match the supplied criteria.  The results can be returned over many pages.
     *
     * @param userId unique identifier for requesting user.
     * @param entityTypeGUID String unique identifier for the entity type of interest (null means any entity type).
     * @param entitySubtypeGUIDs optional list of the unique identifiers (guids) for subtypes of the entityTypeGUID to
     *                           include in the search results. Null means all subtypes.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values.
     * @param searchClassifications Optional list of entity classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the entity property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param startingFrom the starting element number of the entities to return.
     *                                This is used when retrieving elements
     *                                beyond the first page of results. Zero means start from the first element.
     * @param pageSize the maximum number of result entities that can be returned on this request.  Zero means
     *                 unrestricted return results size.
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return a list of entities matching the supplied criteria; null means no matching entities in the metadata
     * collection; list (even if empty) means more to receive
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the entity.
     */
    public List<EntityDetail> findEntities(String                userId,
                                           String                entityTypeGUID,
                                           List<String>          entitySubtypeGUIDs,
                                           SearchProperties      searchProperties,
                                           List<InstanceStatus>  limitResultsByStatus,
                                           SearchClassifications searchClassifications,
                                           Date                  asOfTime,
                                           String                sequencingProperty,
                                           SequencingOrder       sequencingOrder,
                                           boolean               forLineage,
                                           boolean               forDuplicateProcessing,
                                           int                   startingFrom,
                                           int                   pageSize,
                                           Date                  effectiveTime,
                                           String                methodName) throws UserNotAuthorizedException,
                                                                                    PropertyServerException
    {
        return this.findEntities(userId,
                                 entityTypeGUID,
                                 entitySubtypeGUIDs,
                                 false,
                                 searchProperties,
                                 limitResultsByStatus,
                                 searchClassifications,
                                 asOfTime,
                                 sequencingProperty,
                                 sequencingOrder,
                                 forLineage,
                                 forDuplicateProcessing,
                                 startingFrom,
                                 pageSize,
                                 effectiveTime,
                                 methodName);
    }


    /**
     * Return a list of entities that match the supplied criteria.  The results can be returned over many pages.
     *
     * @param userId unique identifier for requesting user.
     * @param entityTypeGUID String unique identifier for the entity type of interest (null means any entity type).
     * @param entitySubtypeGUIDs optional list of the unique identifiers (guids) for subtypes of the entityTypeGUID to
     *                           include in (or, if skipSubtypes is true, exclude from) the search results. Null means all subtypes.
     * @param skipSubtypes if true, entitySubtypeGUIDs is treated as the list of subtypes to exclude from the search
     *                      results rather than the only subtypes to include.  Ignored if entitySubtypeGUIDs is null.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values.
     * @param searchClassifications Optional list of entity classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the entity property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param startingFrom the starting element number of the entities to return.
     *                                This is used when retrieving elements
     *                                beyond the first page of results. Zero means start from the first element.
     * @param pageSize the maximum number of result entities that can be returned on this request.  Zero means
     *                 unrestricted return results size.
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return a list of entities matching the supplied criteria; null means no matching entities in the metadata
     * collection; list (even if empty) means more to receive
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the entity.
     */
    public List<EntityDetail> findEntities(String                userId,
                                           String                entityTypeGUID,
                                           List<String>          entitySubtypeGUIDs,
                                           boolean               skipSubtypes,
                                           SearchProperties      searchProperties,
                                           List<InstanceStatus>  limitResultsByStatus,
                                           SearchClassifications searchClassifications,
                                           Date                  asOfTime,
                                           String                sequencingProperty,
                                           SequencingOrder       sequencingOrder,
                                           boolean               forLineage,
                                           boolean               forDuplicateProcessing,
                                           int                   startingFrom,
                                           int                   pageSize,
                                           Date                  effectiveTime,
                                           String                methodName) throws UserNotAuthorizedException,
                                                                                    PropertyServerException
    {
        final String localMethodName = "findEntities";

        try
        {
            List<EntityDetail> retrievedEntities = this.retrieveInBatches(startingFrom,
                                                                          pageSize,
                                                                          (batchStartingFrom, batchPageSize) -> metadataCollection.findEntities(userId,
                                                                                                                                                entityTypeGUID,
                                                                                                                                                entitySubtypeGUIDs,
                                                                                                                                                skipSubtypes,
                                                                                                                                                searchProperties,
                                                                                                                                                batchStartingFrom,
                                                                                                                                                limitResultsByStatus,
                                                                                                                                                searchClassifications,
                                                                                                                                                asOfTime,
                                                                                                                                                sequencingProperty,
                                                                                                                                                sequencingOrder,
                                                                                                                                                batchPageSize));

            return this.validateEntities(userId,
                                         retrievedEntities,
                                         null,
                                         limitResultsByStatus,
                                         asOfTime,
                                         sequencingOrder,
                                         sequencingProperty,
                                         forLineage,
                                         forDuplicateProcessing,
                                         effectiveTime,
                                         methodName);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Return a count of the entities that match the supplied criteria.  This has the same search semantics as
     * findEntities(), but returns the number of matching entities rather than the entities themselves.  Note that,
     * unlike findEntities(), the count returned is not passed through validateEntities() - it reflects the raw
     * repository count, since applying the lineage/duplicate-processing/security filtering that validateEntities()
     * performs would require fetching every matching entity, which defeats the purpose of an efficient count.
     *
     * @param userId unique identifier for requesting user.
     * @param entityTypeGUID String unique identifier for the entity type of interest (null means any entity type).
     * @param entitySubtypeGUIDs optional list of the unique identifiers (guids) for subtypes of the entityTypeGUID to
     *                           include in the search results. Null means all subtypes.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values.
     * @param searchClassifications Optional list of entity classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty not used - the count is not affected by sequencing.
     * @param sequencingOrder not used - the count is not affected by sequencing.
     * @param forLineage not used - accepted for call-site parity with findEntities().
     * @param forDuplicateProcessing not used - accepted for call-site parity with findEntities().
     * @param effectiveTime not used - accepted for call-site parity with findEntities().
     * @param methodName calling method
     * @return the number of entities matching the supplied criteria.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the entity.
     */
    public long countEntities(String                userId,
                              String                entityTypeGUID,
                              List<String>          entitySubtypeGUIDs,
                              SearchProperties      searchProperties,
                              List<InstanceStatus>  limitResultsByStatus,
                              SearchClassifications searchClassifications,
                              Date                  asOfTime,
                              String                sequencingProperty,
                              SequencingOrder       sequencingOrder,
                              boolean               forLineage,
                              boolean               forDuplicateProcessing,
                              Date                  effectiveTime,
                              String                methodName) throws UserNotAuthorizedException,
                                                                       PropertyServerException
    {
        return this.countEntities(userId,
                                  entityTypeGUID,
                                  entitySubtypeGUIDs,
                                  false,
                                  searchProperties,
                                  limitResultsByStatus,
                                  searchClassifications,
                                  asOfTime,
                                  sequencingProperty,
                                  sequencingOrder,
                                  forLineage,
                                  forDuplicateProcessing,
                                  effectiveTime,
                                  methodName);
    }


    /**
     * Return a count of the entities that match the supplied criteria.  This has the same search semantics as
     * findEntities(), but returns the number of matching entities rather than the entities themselves.  Note that,
     * unlike findEntities(), the count returned is not passed through validateEntities() - it reflects the raw
     * repository count, since applying the lineage/duplicate-processing/security filtering that validateEntities()
     * performs would require fetching every matching entity, which defeats the purpose of an efficient count.
     *
     * @param userId unique identifier for requesting user.
     * @param entityTypeGUID String unique identifier for the entity type of interest (null means any entity type).
     * @param entitySubtypeGUIDs optional list of the unique identifiers (guids) for subtypes of the entityTypeGUID to
     *                           include in (or, if skipSubtypes is true, exclude from) the search results. Null means all subtypes.
     * @param skipSubtypes if true, entitySubtypeGUIDs is treated as the list of subtypes to exclude from the search
     *                      results rather than the only subtypes to include.  Ignored if entitySubtypeGUIDs is null.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values.
     * @param searchClassifications Optional list of entity classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty not used - the count is not affected by sequencing.
     * @param sequencingOrder not used - the count is not affected by sequencing.
     * @param forLineage not used - accepted for call-site parity with findEntities().
     * @param forDuplicateProcessing not used - accepted for call-site parity with findEntities().
     * @param effectiveTime not used - accepted for call-site parity with findEntities().
     * @param methodName calling method
     * @return the number of entities matching the supplied criteria.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the entity.
     */
    public long countEntities(String                userId,
                              String                entityTypeGUID,
                              List<String>          entitySubtypeGUIDs,
                              boolean               skipSubtypes,
                              SearchProperties      searchProperties,
                              List<InstanceStatus>  limitResultsByStatus,
                              SearchClassifications searchClassifications,
                              Date                  asOfTime,
                              String                sequencingProperty,
                              SequencingOrder       sequencingOrder,
                              boolean               forLineage,
                              boolean               forDuplicateProcessing,
                              Date                  effectiveTime,
                              String                methodName) throws UserNotAuthorizedException,
                                                                       PropertyServerException
    {
        final String localMethodName = "countEntities";

        try
        {
            return metadataCollection.countEntities(userId,
                                                    entityTypeGUID,
                                                    entitySubtypeGUIDs,
                                                    skipSubtypes,
                                                    searchProperties,
                                                    0,
                                                    limitResultsByStatus,
                                                    searchClassifications,
                                                    asOfTime,
                                                    sequencingProperty,
                                                    sequencingOrder,
                                                    0);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return 0L;
    }


    /**
     * Return a list of relationships that match the requested conditions.  The results can be received as a series of
     * pages.
     *
     * @param userId unique identifier for requesting user.
     * @param relationshipTypeGUID String unique identifier for the entity type of interest (null means any entity type).
     * @param relationshipSubtypeGUIDs optional list of the unique identifiers (guids) for subtypes of the relationshipTypeGUID to
     *                           include in (or, if skipSubtypes is true, exclude from) the search results. Null means all subtypes.
     * @param skipSubtypes if true, relationshipSubtypeGUIDs is treated as the list of subtypes to exclude from the
     *                     search results rather than the only subtypes to include.  Ignored if relationshipSubtypeGUIDs is null.
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end1EntityTypeGUID optional unique identifier of the type that the entity at end 1 must
     *                           belong to.  Subtypes of the named type match too.  This is independent of
     *                           end1EntityGUIDs: supplying the type on its own, with the guids left null,
     *                           asks for the relationships that start at any entity of that type.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param end2EntityTypeGUID optional unique identifier of the type that the entity at end 2 must
     *                           belong to.  Subtypes of the named type match too.  This is independent of
     *                           end2EntityGUIDs: supplying the type on its own, with the guids left null,
     *                           asks for the relationships that end at any entity of that type.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the entity property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param startingFrom the starting element number of the entities to return.
     *                                This is used when retrieving elements
     *                                beyond the first page of results. Zero means start from the first element.
     * @param pageSize the maximum number of result entities that can be returned on this request.  Zero means
     *                 unrestricted return results size.
     * @param forDuplicateProcessing       the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return a list of relationships.  Null means no matching relationships.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the entity.
     */
    public List<Relationship> findRelationships(String                userId,
                                                String                relationshipTypeGUID,
                                                List<String>          relationshipSubtypeGUIDs,
                                                boolean               skipSubtypes,
                                                List<String>          end1EntityGUIDs,
                                                String                end1EntityTypeGUID,
                                                List<String>          end2EntityGUIDs,
                                                String                end2EntityTypeGUID,
                                                EndMatchCriteria      endMatchCriteria,
                                                SearchProperties      searchProperties,
                                                List<InstanceStatus>  limitResultsByStatus,
                                                Date                  asOfTime,
                                                String                sequencingProperty,
                                                SequencingOrder       sequencingOrder,
                                                boolean               forDuplicateProcessing,
                                                int                   startingFrom,
                                                int                   pageSize,
                                                Date                  effectiveTime,
                                                String                methodName) throws UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        final String localMethodName = "findRelationships";

        try
        {
            List<Relationship> relationships = this.retrieveInBatches(startingFrom,
                                                                      pageSize,
                                                                      (batchStartingFrom, batchPageSize) -> metadataCollection.findRelationships(userId,
                                                                                                                                                 relationshipTypeGUID,
                                                                                                                                                 relationshipSubtypeGUIDs,
                                                                                                                                                 skipSubtypes,
                                                                                                                                                 end1EntityGUIDs,
                                                                                                                                                 end1EntityTypeGUID,
                                                                                                                                                 end2EntityGUIDs,
                                                                                                                                                 end2EntityTypeGUID,
                                                                                                                                                 endMatchCriteria,
                                                                                                                                                 searchProperties,
                                                                                                                                                 batchStartingFrom,
                                                                                                                                                 limitResultsByStatus,
                                                                                                                                                 asOfTime,
                                                                                                                                                 sequencingProperty,
                                                                                                                                                 sequencingOrder,
                                                                                                                                                 batchPageSize));

            if (relationships != null)
            {
                RelationshipAccumulator accumulator = new RelationshipAccumulator(repositoryHelper,
                                                                                  this,
                                                                                  errorHandler,
                                                                                  forDuplicateProcessing,
                                                                                  effectiveTime,
                                                                                  auditLog,
                                                                                  methodName);

                accumulator.addRelationships(relationships);
                return accumulator.getRelationships();
            }
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Return a count of the relationships that match the requested conditions.  This has the same search
     * semantics as findRelationships(), but returns the number of matching relationships rather than the
     * relationships themselves.  Note that, unlike findRelationships(), the count returned is not passed through
     * the RelationshipAccumulator's duplicate-processing filtering, since applying that filtering would require
     * fetching every matching relationship, which defeats the purpose of an efficient count.
     *
     * @param userId unique identifier for requesting user.
     * @param relationshipTypeGUID String unique identifier for the entity type of interest (null means any entity type).
     * @param relationshipSubtypeGUIDs optional list of the unique identifiers (guids) for subtypes of the relationshipTypeGUID to
     *                           include in (or, if skipSubtypes is true, exclude from) the search results. Null means all subtypes.
     * @param skipSubtypes if true, relationshipSubtypeGUIDs is treated as the list of subtypes to exclude from the
     *                     search results rather than the only subtypes to include.  Ignored if relationshipSubtypeGUIDs is null.
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end1EntityTypeGUID optional unique identifier of the type that the entity at end 1 must
     *                           belong to.  Subtypes of the named type match too.  This is independent of
     *                           end1EntityGUIDs: supplying the type on its own, with the guids left null,
     *                           asks for the relationships that start at any entity of that type.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param end2EntityTypeGUID optional unique identifier of the type that the entity at end 2 must
     *                           belong to.  Subtypes of the named type match too.  This is independent of
     *                           end2EntityGUIDs: supplying the type on its own, with the guids left null,
     *                           asks for the relationships that end at any entity of that type.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty not used - the count is not affected by sequencing.
     * @param sequencingOrder not used - the count is not affected by sequencing.
     * @param forDuplicateProcessing not used - accepted for call-site parity with findRelationships().
     * @param effectiveTime not used - accepted for call-site parity with findRelationships().
     * @param methodName calling method
     * @return the number of relationships matching the supplied criteria.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the entity.
     */
    public long countRelationships(String                userId,
                                   String                relationshipTypeGUID,
                                   List<String>          relationshipSubtypeGUIDs,
                                   boolean               skipSubtypes,
                                   List<String>          end1EntityGUIDs,
                                   String                end1EntityTypeGUID,
                                   List<String>          end2EntityGUIDs,
                                   String                end2EntityTypeGUID,
                                   EndMatchCriteria      endMatchCriteria,
                                   SearchProperties      searchProperties,
                                   List<InstanceStatus>  limitResultsByStatus,
                                   Date                  asOfTime,
                                   String                sequencingProperty,
                                   SequencingOrder       sequencingOrder,
                                   boolean               forDuplicateProcessing,
                                   Date                  effectiveTime,
                                   String                methodName) throws UserNotAuthorizedException,
                                                                            PropertyServerException
    {
        final String localMethodName = "countRelationships";

        try
        {
            return metadataCollection.countRelationships(userId,
                                                          relationshipTypeGUID,
                                                          relationshipSubtypeGUIDs,
                                                          skipSubtypes,
                                                          end1EntityGUIDs,
                                                          end1EntityTypeGUID,
                                                          end2EntityGUIDs,
                                                          end2EntityTypeGUID,
                                                          endMatchCriteria,
                                                          searchProperties,
                                                          0,
                                                          limitResultsByStatus,
                                                          asOfTime,
                                                          sequencingProperty,
                                                          sequencingOrder,
                                                          0);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return 0L;
    }


    /**
     * Return the current version of a requested relationship.
     *
     * @param userId  user making the request
     * @param relationshipGUID unique identifier for the relationship
     * @param relationshipParameterName parameter name supplying relationshipGUID
     * @param relationshipTypeName type name for the relationship
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName  name of calling method
     *
     * @return retrieved relationship or exception
     *
     * @throws InvalidParameterException the GUID is invalid
     * @throws UserNotAuthorizedException security access problem
     * @throws PropertyServerException problem accessing the property server
     */
    public Relationship getRelationshipByGUID(String userId,
                                              String relationshipGUID,
                                              String relationshipParameterName,
                                              String relationshipTypeName,
                                              Date   effectiveTime,
                                              String methodName) throws InvalidParameterException,
                                                                        UserNotAuthorizedException,
                                                                        PropertyServerException
    {
        final String localMethodName = "getRelationshipByGUID";

        try
        {
            Relationship relationship = metadataCollection.getRelationship(userId, relationshipGUID);

            errorHandler.validateInstanceType(relationship, relationshipTypeName, methodName, localMethodName);

            if (isCorrectEffectiveTime(relationship.getProperties(), effectiveTime))
            {
                return relationship;
            }

            errorHandler.handleNotEffectiveElement(relationshipGUID,
                                                   relationshipTypeName,
                                                   relationship.getProperties(),
                                                   methodName,
                                                   relationshipParameterName,
                                                   effectiveTime);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.RelationshipNotKnownException  error)
        {
            errorHandler.handleUnknownRelationship(error, relationshipGUID, relationshipTypeName, methodName, relationshipParameterName);
        }
        catch (UserNotAuthorizedException  error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }



    /**
     * Return the current version of a requested relationship.
     *
     * @param userId  user making the request
     * @param relationshipGUID unique identifier for the relationship
     * @param relationshipParameterName parameter name supplying relationshipGUID
     * @param relationshipTypeName type name for the relationship
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName  name of calling method
     *
     * @return retrieved relationship or exception
     *
     * @throws InvalidParameterException the GUID is invalid
     * @throws UserNotAuthorizedException security access problem
     * @throws PropertyServerException problem accessing the property server
     */
    public Relationship getRelationshipByGUID(String userId,
                                              String relationshipGUID,
                                              String relationshipParameterName,
                                              String relationshipTypeName,
                                              Date   asOfTime,
                                              Date   effectiveTime,
                                              String methodName) throws InvalidParameterException,
                                                                        UserNotAuthorizedException,
                                                                        PropertyServerException
    {
        final String localMethodName = "getRelationshipByGUID";

        try
        {
            Relationship relationship;

            if (asOfTime == null)
            {
                relationship = metadataCollection.getRelationship(userId, relationshipGUID);
            }
            else
            {
                relationship = metadataCollection.getRelationship(userId, relationshipGUID, asOfTime);
            }

            errorHandler.validateInstanceType(relationship, relationshipTypeName, methodName, localMethodName);

            if (isCorrectEffectiveTime(relationship.getProperties(), effectiveTime))
            {
                return relationship;
            }

            errorHandler.handleNotEffectiveElement(relationshipGUID,
                                                   relationshipTypeName,
                                                   relationship.getProperties(),
                                                   methodName,
                                                   relationshipParameterName,
                                                   effectiveTime);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.RelationshipNotKnownException  error)
        {
            errorHandler.handleUnknownRelationship(error, relationshipGUID, relationshipTypeName, methodName, relationshipParameterName);
        }
        catch (UserNotAuthorizedException  error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Return all historical versions of a relationship within the bounds of the provided timestamps. To retrieve all historical
     * versions of an entity, set both the 'fromTime' and 'toTime' to null.
     *
     * @param userId             unique identifier for requesting user.
     * @param guid String unique identifier for the entity.
     * @param fromTime the earliest point in time from which to retrieve historical versions of the entity (inclusive)
     * @param toTime the latest point in time from which to retrieve historical versions of the entity (exclusive)
     * @param startingFrom the starting element number of the historical versions to return. This is used when retrieving
     *                         versions beyond the first page of results. Zero means start from the first element.
     * @param pageSize the maximum number of result versions that can be returned on this request. Zero means unrestricted
     *                 return results size.
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param methodName         name of calling method
     * @return list of versions of an entity
     *
     * @throws PropertyServerException    problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     * @throws InvalidParameterException bad guid
     */
    public List<Relationship> getRelationshipHistory(String                 userId,
                                                     String                 guid,
                                                     Date                   fromTime,
                                                     Date                   toTime,
                                                     int                    startingFrom,
                                                     int                    pageSize,
                                                     HistorySequencingOrder sequencingOrder,
                                                     String                 methodName) throws UserNotAuthorizedException,
                                                                                               PropertyServerException,
                                                                                               InvalidParameterException
    {
        final String localMethodName = "getRelationshipHistory";
        final String relationshipParameterName = "relationshipGUID";

        try
        {
            return metadataCollection.getRelationshipHistory(userId,
                                                             guid,
                                                             fromTime,
                                                             toTime,
                                                             startingFrom,
                                                             pageSize,
                                                             sequencingOrder);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.RelationshipNotKnownException  error)
        {
            errorHandler.handleUnknownRelationship(error, guid, null, methodName, relationshipParameterName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Return the list of relationships of the requested type connected to the starting entity.
     * The list is expected to be small.
     *
     * @param userId  user making the request
     * @param startingEntityGUID  starting entity's GUID
     * @param startingEntityTypeName  starting entity's type name
     * @param relationshipTypeGUID  identifier for the relationship to follow
     * @param relationshipTypeName  type name for the relationship to follow
     * @param methodName  name of calling method
     *
     * @return retrieved relationships or null
     *
     * @throws InvalidParameterException the GUID is invalid
     * @throws UserNotAuthorizedException security access problem
     * @throws PropertyServerException problem accessing the property server
     */
    public List<Relationship> getRelationshipsByType(String userId,
                                                     String startingEntityGUID,
                                                     String startingEntityTypeName,
                                                     String relationshipTypeGUID,
                                                     String relationshipTypeName,
                                                     String methodName) throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        return this.getRelationshipsByType(userId,
                                           startingEntityGUID,
                                           startingEntityTypeName,
                                           relationshipTypeGUID,
                                           relationshipTypeName,
                                           0,
                                           null,
                                           null,
                                           null,
                                           null,
                                           false,
                                           false,
                                           0,
                                           maxPageSize,
                                           new Date(),
                                           methodName);
    }


    /**
     * Return the list of relationships of the requested type connected to the starting entity.
     * The list is expected to be small.
     *
     * @param userId  user making the request
     * @param startingEntityGUID  starting entity's GUID
     * @param startingEntityTypeName  starting entity's type name
     * @param relationshipTypeGUID  identifier for the relationship to follow
     * @param relationshipTypeName  type name for the relationship to follow
     * @param attachmentEntityEnd 0 means either end, 1 means only take from end 1, 2 means only take from end 2
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing is this call part of duplicate processing?
     * @param startingFrom initial position in the stored list.
     * @param pageSize maximum number of definitions to return on this call.
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName  name of calling method
     *
     * @return retrieved relationships or null
     *
     * @throws InvalidParameterException the starting entity GUID is invalid
     * @throws UserNotAuthorizedException security access problem
     * @throws PropertyServerException problem accessing the property server
     */
    public List<Relationship> getRelationshipsByType(String               userId,
                                                     String               startingEntityGUID,
                                                     String               startingEntityTypeName,
                                                     String               relationshipTypeGUID,
                                                     String               relationshipTypeName,
                                                     int                  attachmentEntityEnd,
                                                     List<InstanceStatus> limitResultsByStatus,
                                                     Date                 asOfTime,
                                                     SequencingOrder      sequencingOrder,
                                                     String               sequencingPropertyName,
                                                     boolean              forLineage,
                                                     boolean              forDuplicateProcessing,
                                                     int                  startingFrom,
                                                     int                  pageSize,
                                                     Date                 effectiveTime,
                                                     String               methodName) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        final String guidParameterName = "startingEntityGUID";

        EntityDetail startingEntity = this.getEntityByGUID(userId,
                                                           startingEntityGUID,
                                                           guidParameterName,
                                                           startingEntityTypeName,
                                                           forLineage,
                                                           forDuplicateProcessing,
                                                           effectiveTime,
                                                           methodName);

        if (startingEntity != null)
        {
            return getRelationshipsByType(userId,
                                          startingEntity,
                                          startingEntityTypeName,
                                          relationshipTypeGUID,
                                          relationshipTypeName,
                                          attachmentEntityEnd,
                                          limitResultsByStatus,
                                          asOfTime,
                                          sequencingOrder,
                                          sequencingPropertyName,
                                          forLineage,
                                          forDuplicateProcessing,
                                          startingFrom,
                                          pageSize,
                                          effectiveTime,
                                          methodName);
        }

        return null;
    }


    /**
     * Return the list of relationships of the requested type connected to the starting entity.
     * The list is expected to be small.
     *
     * @param userId  user making the request
     * @param startingEntity  starting entity
     * @param startingEntityTypeName  starting entity's type name
     * @param relationshipTypeGUID  identifier for the relationship to follow
     * @param relationshipTypeName  type name for the relationship to follow
     * @param attachmentEntityEnd 0 means either end, 1 means only take from end 1, 2 means only take from end 2
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param callersSequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing is this call part of duplicate processing?
     * @param startingFrom initial position in the stored list.
     * @param pageSize maximum number of definitions to return on this call.
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName  name of calling method
     *
     * @return retrieved relationships or null
     *
     * @throws InvalidParameterException bad parameters
     * @throws UserNotAuthorizedException security access problem
     * @throws PropertyServerException problem accessing the property server
     */
    public List<Relationship> getRelationshipsByType(String               userId,
                                                     EntityDetail         startingEntity,
                                                     String               startingEntityTypeName,
                                                     String               relationshipTypeGUID,
                                                     String               relationshipTypeName,
                                                     int                  attachmentEntityEnd,
                                                     List<InstanceStatus> limitResultsByStatus,
                                                     Date                 asOfTime,
                                                     SequencingOrder      callersSequencingOrder,
                                                     String               sequencingPropertyName,
                                                     boolean              forLineage,
                                                     boolean              forDuplicateProcessing,
                                                     int                  startingFrom,
                                                     int                  pageSize,
                                                     Date                 effectiveTime,
                                                     String               methodName) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        return this.getRelationshipsByType(userId,
                                           startingEntity,
                                           startingEntityTypeName,
                                           relationshipTypeGUID,
                                           relationshipTypeName,
                                           attachmentEntityEnd,
                                           null,
                                           limitResultsByStatus,
                                           asOfTime,
                                           callersSequencingOrder,
                                           sequencingPropertyName,
                                           forLineage,
                                           forDuplicateProcessing,
                                           startingFrom,
                                           pageSize,
                                           effectiveTime,
                                           methodName);
    }


    /**
     * Return the relationships of a type attached to an entity, optionally only those reaching a named
     * entity at the other end.
     * <br>
     * Naming the entity at the other end lets the repository answer the question rather than answering a
     * broader one and having the surplus discarded here - which matters most for paging, since a page
     * filtered after the event is a short page rather than a page of answers.
     *
     * @param userId calling user
     * @param startingEntity the entity the relationships are attached to
     * @param startingEntityTypeName type of the starting entity
     * @param relationshipTypeGUID type of relationship required
     * @param relationshipTypeName type of relationship required
     * @param attachmentEntityEnd which end the attachment is at - 0 means either
     * @param attachmentEntityGUID the entity that must be at the other end, or null for any
     * @param limitResultsByStatus statuses to restrict the results to
     * @param asOfTime historical query time, or null for the present
     * @param callersSequencingOrder how the results should be ordered
     * @param sequencingPropertyName property to sequence on
     * @param forLineage the request is to support lineage retrieval
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param startingFrom initial position in the stored list
     * @param pageSize maximum number of relationships to return
     * @param effectiveTime the time that the retrieved elements must be effective for
     * @param methodName calling method
     * @return retrieved relationships or null
     * @throws InvalidParameterException a parameter is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException problem retrieving the relationships
     */
    public List<Relationship> getRelationshipsByType(String               userId,
                                                     EntityDetail         startingEntity,
                                                     String               startingEntityTypeName,
                                                     String               relationshipTypeGUID,
                                                     String               relationshipTypeName,
                                                     int                  attachmentEntityEnd,
                                                     String               attachmentEntityGUID,
                                                     List<InstanceStatus> limitResultsByStatus,
                                                     Date                 asOfTime,
                                                     SequencingOrder      callersSequencingOrder,
                                                     String               sequencingPropertyName,
                                                     boolean              forLineage,
                                                     boolean              forDuplicateProcessing,
                                                     int                  startingFrom,
                                                     int                  pageSize,
                                                     Date                 effectiveTime,
                                                     String               methodName) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        return this.getRelationshipsByType(userId,
                                           startingEntity,
                                           startingEntityTypeName,
                                           relationshipTypeGUID,
                                           relationshipTypeName,
                                           attachmentEntityEnd,
                                           attachmentEntityGUID,
                                           null,
                                           limitResultsByStatus,
                                           asOfTime,
                                           callersSequencingOrder,
                                           sequencingPropertyName,
                                           forLineage,
                                           forDuplicateProcessing,
                                           startingFrom,
                                           pageSize,
                                           effectiveTime,
                                           methodName);
    }


    /**
     * Return the relationships of a type attached to an entity, optionally only those reaching a named
     * entity - or an entity of a named type - at the other end.
     * <br>
     * Constraining the far end lets the repository answer the question that was asked.  The type constraint
     * matters most for paging: the caller asking for "the collections this element is a member of" would
     * otherwise page through every membership and discard the ones reaching the wrong kind of entity, which
     * returns short pages while matches sit unread beyond the page boundary.
     *
     * @param userId calling user
     * @param startingEntity the entity the relationships are attached to
     * @param startingEntityTypeName type of the starting entity
     * @param relationshipTypeGUID type of relationship required
     * @param relationshipTypeName type of relationship required
     * @param attachmentEntityEnd which end the attachment is at - 0 means either
     * @param attachmentEntityGUID the entity that must be at the other end, or null for any
     * @param attachmentEntityTypeGUID the type the entity at the other end must belong to, or null for any
     * @param limitResultsByStatus statuses to restrict the results to
     * @param asOfTime historical query time, or null for the present
     * @param callersSequencingOrder how the results should be ordered
     * @param sequencingPropertyName property to sequence on
     * @param forLineage is this part of a lineage request?
     * @param forDuplicateProcessing is this part of duplicate processing?
     * @param startingFrom start position for results
     * @param pageSize maximum number of results
     * @param effectiveTime effective time for the query
     * @param methodName calling method
     * @return list of relationships, or null if there are none
     * @throws InvalidParameterException a parameter is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException problem retrieving the relationships
     */
    public List<Relationship> getRelationshipsByType(String               userId,
                                                     EntityDetail         startingEntity,
                                                     String               startingEntityTypeName,
                                                     String               relationshipTypeGUID,
                                                     String               relationshipTypeName,
                                                     int                  attachmentEntityEnd,
                                                     String               attachmentEntityGUID,
                                                     String               attachmentEntityTypeGUID,
                                                     List<InstanceStatus> limitResultsByStatus,
                                                     Date                 asOfTime,
                                                     SequencingOrder      callersSequencingOrder,
                                                     String               sequencingPropertyName,
                                                     boolean              forLineage,
                                                     boolean              forDuplicateProcessing,
                                                     int                  startingFrom,
                                                     int                  pageSize,
                                                     Date                 effectiveTime,
                                                     String               methodName) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        final String localMethodName = "getRelationshipsByType";

        final String typeGUIDParameterName = "relationshipTypeGUID";
        final String typeNameParameterName = "relationshipTypeName";

        errorHandler.validateTypeIdentifiers(relationshipTypeGUID,
                                             typeGUIDParameterName,
                                             relationshipTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        errorHandler.validateInstanceType(startingEntity, startingEntityTypeName, methodName, localMethodName);

        SequencingOrder sequencingOrder = SequencingOrder.CREATION_DATE_RECENT;

        if (callersSequencingOrder != null)
        {
            sequencingOrder = callersSequencingOrder;
        }

        if (! forDuplicateProcessing)
        {
            /*
             * The starting entity may be a duplicate, which means the retrieve needs to be made against
             * any peer duplicates - or the consolidated duplicate if there is one.
             */
            DuplicateEntityIterator duplicateEntityIterator = new DuplicateEntityIterator(this,
                                                                                          errorHandler,
                                                                                          invalidParameterHandler,
                                                                                          userId,
                                                                                          startingEntity,
                                                                                          startingEntityTypeName,
                                                                                          limitResultsByStatus,
                                                                                          asOfTime,
                                                                                          sequencingOrder,
                                                                                          sequencingPropertyName,
                                                                                          forLineage,
                                                                                          false,
                                                                                          effectiveTime,
                                                                                          methodName);

            /*
             * This may be the original entity, the consolidated entity or null if the entity should be ignored.
             * The subsequent call to duplicateEntityIterator.morePeersToReceive() will only return true if
             * there is no consolidated entity and the entity has peer duplicates.
             */
            if (duplicateEntityIterator.morePeersToReceive())
            {
                EntityProxy startingProxy = new EntityProxy(startingEntity);
                startingProxy.setUniqueProperties(repositoryHelper.getUniqueProperties(methodName, startingEntity.getType().getTypeDefName(), startingEntity.getProperties()));

                RelationshipAccumulator accumulator = new RelationshipAccumulator(repositoryHelper,
                                                                                  this,
                                                                                  errorHandler,
                                                                                  false,
                                                                                  effectiveTime,
                                                                                  auditLog,
                                                                                  methodName);

                do
                {
                    EntityDetail retrievingEntity = duplicateEntityIterator.getNextPeer();

                    try
                    {
                        List<Relationship> retrievedRelationships = this.getRelationshipsFromRepository(userId,
                                                                                                       retrievingEntity.getGUID(),
                                                                                                       attachmentEntityGUID,
                                                                                                       attachmentEntityTypeGUID,
                                                                                                       relationshipTypeGUID,
                                                                                                       attachmentEntityEnd,
                                                                                                       startingFrom,
                                                                                                       pageSize,
                                                                                                       limitResultsByStatus,
                                                                                                       asOfTime,
                                                                                                       sequencingPropertyName,
                                                                                                       sequencingOrder,
                                                                                                       effectiveTime);

                        accumulator.addRelationships(startingProxy, retrievingEntity.getGUID(), filterRelationshipsByEntityEnd(retrievedRelationships, retrievingEntity, attachmentEntityEnd, forDuplicateProcessing));
                    }
                    catch (UserNotAuthorizedException error)
                    {
                        errorHandler.handleUnauthorizedUser(userId, methodName);
                    }
                    catch (Exception error)
                    {
                        errorHandler.handleRepositoryError(error, methodName, localMethodName);
                    }

                } while (duplicateEntityIterator.morePeersToReceive());

                return accumulator.getRelationships(startingEntity.getGUID(), attachmentEntityEnd);
            }
        }
        else
        {
            try
            {
                List<Relationship> relationships = this.getRelationshipsFromRepository(userId,
                                                                                       startingEntity.getGUID(),
                                                                                       attachmentEntityGUID,
                                                                                       attachmentEntityTypeGUID,
                                                                                       relationshipTypeGUID,
                                                                                       attachmentEntityEnd,
                                                                                       startingFrom,
                                                                                       pageSize,
                                                                                       limitResultsByStatus,
                                                                                       asOfTime,
                                                                                       sequencingPropertyName,
                                                                                       sequencingOrder,
                                                                                       effectiveTime);

                if ((relationships == null) || (relationships.isEmpty()))
                {
                    if (log.isDebugEnabled())
                    {
                        log.debug("No relationships of type " + relationshipTypeGUID + " found for entity " + startingEntity.getGUID());
                    }

                    return null;
                }

                /*
                 * Validate the types of the element returned.
                 */
                for (Relationship relationship : relationships)
                {
                    if (relationship != null)
                    {
                        errorHandler.validateInstanceType(relationship, relationshipTypeName, methodName, localMethodName);

                        this.getOtherEnd(startingEntity.getGUID(), startingEntityTypeName, relationship, attachmentEntityEnd, methodName);
                    }
                }

                return filterRelationshipsByEntityEnd(relationships, startingEntity, attachmentEntityEnd, forDuplicateProcessing);
            }
            catch (UserNotAuthorizedException error)
            {
                errorHandler.handleUnauthorizedUser(userId, methodName);
            }
            catch (Exception error)
            {
                errorHandler.handleRepositoryError(error, methodName, localMethodName);
            }
        }

        return null;
    }



    /**
     * Return the requested relationships that match the requested type.
     *
     * @param userId calling userId
     * @param relationshipTypeGUID type of relationship required
     * @param relationshipTypeName type of relationship required
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param startingFrom initial position in the stored list.
     * @param pageSize maximum number of definitions to return on this call.
     * @param asOfTime Requests a historical query of the relationship.  Null means return the present values.
     * @param sequencingProperty String name of the relationship property that is to be used to sequence the results.
     *                                Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of returned relationship - null means no more to retrieve; list (even if empty) means more to receive
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the entity.
     */
    public List<Relationship> getRelationshipsForType(String               userId,
                                                      String               relationshipTypeGUID,
                                                      String               relationshipTypeName,
                                                      List<InstanceStatus> limitResultsByStatus,
                                                      int                  startingFrom,
                                                      int                  pageSize,
                                                      Date                 asOfTime,
                                                      String               sequencingProperty,
                                                      SequencingOrder      sequencingOrder,
                                                      Date                 effectiveTime,
                                                      String               methodName) throws UserNotAuthorizedException,
                                                                                              PropertyServerException
    {
        final String localMethodName = "getRelationshipsForType";

        try
        {
            List<Relationship> retrievedRelationships = this.retrieveInBatches(startingFrom,
                                                                               pageSize,
                                                                               (batchStartingFrom, batchPageSize) -> metadataCollection.findRelationshipsByProperty(userId,
                                                                                                                                                                    relationshipTypeGUID,
                                                                                                                                                                    null,
                                                                                                                                                                    null,
                                                                                                                                                                    batchStartingFrom,
                                                                                                                                                                    limitResultsByStatus,
                                                                                                                                                                    asOfTime,
                                                                                                                                                                    sequencingProperty,
                                                                                                                                                                    sequencingOrder,
                                                                                                                                                                    batchPageSize));

            return validateRelationships(retrievedRelationships,
                                         relationshipTypeName,
                                         effectiveTime,
                                         methodName);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Return the list of relationships of the requested type connecting the supplied entities.
     *
     * @param userId  user making the request
     * @param entity1GUID  entity at end 1 GUID
     * @param entity1TypeName   entity 1's type name
     * @param entity2GUID  entity at end 2 GUID
     * @param relationshipTypeGUID  identifier for the relationship to follow
     * @param relationshipTypeName  type name for the relationship to follow
     * @param attachmentEntityEnd 0 means either end, 1 means only take from end 1, 2 means only take from end 2
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing       the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName  name of calling method
     *
     * @return retrieved relationship or null
     *
     * @throws InvalidParameterException wrong type in entity 1
     * @throws UserNotAuthorizedException security access problem
     * @throws PropertyServerException problem accessing the property server
     */
    public List<Relationship> getRelationshipsBetweenEntities(String               userId,
                                                              String               entity1GUID,
                                                              String               entity1TypeName,
                                                              String               entity2GUID,
                                                              String               relationshipTypeGUID,
                                                              String               relationshipTypeName,
                                                              int                  attachmentEntityEnd,
                                                              List<InstanceStatus> limitResultsByStatus,
                                                              Date                 asOfTime,
                                                              SequencingOrder      sequencingOrder,
                                                              String               sequencingPropertyName,
                                                              boolean              forLineage,
                                                              boolean              forDuplicateProcessing,
                                                              Date                 effectiveTime,
                                                              String               methodName) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        final String localMethodName = "getRelationshipsBetweenEntities";
        final String typeGUIDParameterName = "relationshipTypeGUID";
        final String typeNameParameterName = "relationshipTypeName";

        errorHandler.validateTypeIdentifiers(relationshipTypeGUID,
                                             typeGUIDParameterName,
                                             relationshipTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        /*
         * The entity at the other end is part of the question, so it is pushed into the retrieval rather
         * than used to discard rows afterwards - see the note in getRelationshipsFromRepository().
         */
        EntityDetail entity1Entity = this.getEntityByGUID(userId,
                                                          entity1GUID,
                                                          "entity1GUID",
                                                          entity1TypeName,
                                                          forLineage,
                                                          forDuplicateProcessing,
                                                          effectiveTime,
                                                          methodName);

        List<Relationship>  entity1Relationships = this.getRelationshipsByType(userId,
                                                                               entity1Entity,
                                                                               entity1TypeName,
                                                                               relationshipTypeGUID,
                                                                               relationshipTypeName,
                                                                               attachmentEntityEnd,
                                                                               entity2GUID,
                                                                               limitResultsByStatus,
                                                                               asOfTime,
                                                                               sequencingOrder,
                                                                               sequencingPropertyName,
                                                                               forLineage,
                                                                               forDuplicateProcessing,
                                                                               0, 0,
                                                                               effectiveTime,
                                                                               methodName);

        if (entity1Relationships != null)
        {
            List<Relationship> results = new ArrayList<>();

            for (Relationship  relationship : entity1Relationships)
            {
                if ((relationship != null) && (isCorrectEffectiveTime(relationship.getProperties(), effectiveTime)))
                {
                    EntityProxy  entity2Proxy = this.getOtherEnd(entity1GUID, entity1TypeName, relationship, attachmentEntityEnd, methodName);
                    if (entity2Proxy != null)
                    {
                        if (entity2GUID.equals(entity2Proxy.getGUID()))
                        {
                            results.add(relationship);
                        }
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
     * Return the list of relationships of the requested type connecting the supplied entities with matching effectivity dates.
     *
     * @param userId  user making the request
     * @param entity1Entity  entity at end 1
     * @param entity1TypeName   entity 1's type name
     * @param entity2GUID  entity at end 2 GUID
     * @param relationshipTypeGUID  identifier for the relationship to follow
     * @param relationshipTypeName  type name for the relationship to follow
     * @param attachmentEntityEnd 0 means either end, 1 means only take from end 1, 2 means only take from end 2
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage                   the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing       the request is for duplicate processing and so must not deduplicate
     * @param effectiveFrom starting time for this relationship (null for all time)
     * @param effectiveTo ending time for this relationship (null for all time)
     * @param exactMatchOnEffectivityDates do the effectivity dates have to match exactly (ie this is for a create/update request)
     *                                     or is it enough that the retrieved effectivity data are equal or inside the supplied time period
     *                                     (as in a retrieve).
     * @param methodName  name of calling method
     *
     * @return retrieved relationships or null
     *
     * @throws InvalidParameterException wrong type in entity 1; relationships found with incompatible effectivity dates
     * @throws UserNotAuthorizedException security access problem
     * @throws PropertyServerException problem accessing the property server
     */
    public List<Relationship> getRelationshipsBetweenEntities(String               userId,
                                                              EntityDetail         entity1Entity,
                                                              String               entity1TypeName,
                                                              String               entity2GUID,
                                                              String               relationshipTypeGUID,
                                                              String               relationshipTypeName,
                                                              int                  attachmentEntityEnd,
                                                              List<InstanceStatus> limitResultsByStatus,
                                                              Date                 asOfTime,
                                                              SequencingOrder      sequencingOrder,
                                                              String               sequencingPropertyName,
                                                              boolean              forLineage,
                                                              boolean              forDuplicateProcessing,
                                                              Date                 effectiveFrom,
                                                              Date                 effectiveTo,
                                                              boolean              exactMatchOnEffectivityDates,
                                                              String               methodName) throws InvalidParameterException,
                                                                                                      UserNotAuthorizedException,
                                                                                                      PropertyServerException
    {
        final String localMethodName = "getRelationshipsBetweenEntities";
        final String typeGUIDParameterName = "relationshipTypeGUID";
        final String typeNameParameterName = "relationshipTypeName";

        errorHandler.validateTypeIdentifiers(relationshipTypeGUID,
                                             typeGUIDParameterName,
                                             relationshipTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        long effectiveFromLong = Long.MIN_VALUE;
        long effectiveToLong   = Long.MAX_VALUE;

        String effectiveFromString = "<null>";
        String effectiveToString = "<null>";

        if (effectiveFrom != null)
        {
            effectiveFromLong = effectiveFrom.getTime();
            effectiveFromString = effectiveFrom.toString();
        }

        if (effectiveTo != null)
        {
            effectiveToLong = effectiveTo.getTime();
            effectiveToString = effectiveTo.toString();
        }

        /*
         * Retrieve all relationships of requested type connected to the starting entity.
         * EffectiveTime is null to ensure all relationships are considered.
         */
        /*
         * The entity at the other end is part of the question, so the repository is told about it rather
         * than being asked for every relationship this entity has and having the surplus dropped below.
         */
        List<Relationship>  entity1Relationships = this.getRelationshipsByType(userId,
                                                                               entity1Entity,
                                                                               entity1TypeName,
                                                                               relationshipTypeGUID,
                                                                               relationshipTypeName,
                                                                               attachmentEntityEnd,
                                                                               entity2GUID,
                                                                               limitResultsByStatus,
                                                                               asOfTime,
                                                                               sequencingOrder,
                                                                               sequencingPropertyName,
                                                                               forLineage,
                                                                               forDuplicateProcessing,
                                                                               0, 0,
                                                                               null,
                                                                               methodName);

        if (entity1Relationships != null)
        {
            List<Relationship> results = new ArrayList<>();

            for (Relationship  relationship : entity1Relationships)
            {
                if (relationship != null)
                {
                    EntityProxy entity2Proxy = this.getOtherEnd(entity1Entity.getGUID(), entity1TypeName, relationship, attachmentEntityEnd, methodName);

                    if (entity2Proxy != null)
                    {
                        if (entity2GUID.equals(entity2Proxy.getGUID()))
                        {
                            /*
                             * Both ends match - just need to test the effectivity dates.
                             */
                            if (relationship.getProperties() == null)
                            {
                                /*
                                 * No retrieved properties means no effective dates.
                                 */
                                if (((effectiveFrom == null) || (effectiveFrom.getTime() == Long.MIN_VALUE)) &&
                                    ((effectiveTo == null) || (effectiveTo.getTime() == Long.MAX_VALUE)))
                                {
                                    /*
                                     * Matching relationship because both the stored relationship and incoming request ask for
                                     * effective dates of "any".
                                     */
                                    log.debug("{} also has maximum effectivity dates", relationship.getGUID());

                                    results.add(relationship);
                                }
                                else if (exactMatchOnEffectivityDates)
                                {
                                    /*
                                     * This is an error.  The existing relationship claims the whole effective time period,
                                     * whereas the incoming request restricts the effectivity date.
                                     */
                                    log.error("{} has broader effectivity dates than requested", relationship.getGUID());

                                    throw new InvalidParameterException(RepositoryHandlerErrorCode.BROADER_EFFECTIVE_RELATIONSHIP.getMessageDefinition(relationshipTypeName,
                                                                                                                                                       relationship.getGUID(),
                                                                                                                                                       effectiveFromString,
                                                                                                                                                       effectiveToString),
                                                                        this.getClass().getName(),
                                                                        methodName,
                                                                        relationshipTypeName);
                                }
                                else
                                {
                                    /*
                                     * The retrieved effectivity dates are within the requested effectivity dates.
                                     */
                                    log.debug("{} has narrower effectivity dates", relationship.getGUID());

                                    results.add(relationship);
                                }
                            }
                            else
                            {
                                /*
                                 * Need to compare the effectivity dates
                                 */
                                long relationshipEffectiveFromLong = Long.MIN_VALUE;
                                long relationshipEffectiveToLong   = Long.MAX_VALUE;

                                String relationshipEffectiveFromString = "<null>";
                                String relationshipEffectiveToString = "<null>";

                                if (relationship.getProperties().getEffectiveFromTime() != null)
                                {
                                    relationshipEffectiveFromLong = relationship.getProperties().getEffectiveFromTime().getTime();
                                    relationshipEffectiveFromString = Long.toString(relationship.getProperties().getEffectiveFromTime().getTime());
                                }
                                if (relationship.getProperties().getEffectiveFromTime() != null)
                                {
                                    relationshipEffectiveToLong = relationship.getProperties().getEffectiveToTime().getTime();
                                    relationshipEffectiveToString = Long.toString(relationship.getProperties().getEffectiveToTime().getTime());

                                }

                                if ((relationshipEffectiveFromLong > effectiveToLong) || (relationshipEffectiveToLong < effectiveFromLong))
                                {
                                    /*
                                     * This relationship is outside the requested effectivity dates and so can be ignored.
                                     */
                                    log.debug("{} outside of requested effective dates and can be ignored", relationship.getGUID());
                                }
                                else if ((relationshipEffectiveFromLong == effectiveFromLong) && (relationshipEffectiveToLong == effectiveToLong))
                                {
                                    /*
                                     * This relationship has exactly matching effectivity dates and can be returned.
                                     */
                                    log.debug("{} has matching effective dates and can be returned", relationship.getGUID());

                                    results.add(relationship);
                                }
                                else if ((relationshipEffectiveFromLong > effectiveFromLong) && (relationshipEffectiveToLong < effectiveToLong))
                                {
                                    if (exactMatchOnEffectivityDates)
                                    {
                                        /*
                                         * The relationship's effectivity dates are within the requested effectivity dates but request
                                         * demands an exact match.
                                         */
                                        log.error("{} has narrower effectivity dates and exact match required", relationship.getGUID());

                                        throw new InvalidParameterException(RepositoryHandlerErrorCode.NARROWER_EFFECTIVE_RELATIONSHIP.getMessageDefinition(relationshipTypeName,
                                                                                                                                                            relationship.getGUID(),
                                                                                                                                                            relationshipEffectiveFromString,
                                                                                                                                                            relationshipEffectiveToString,
                                                                                                                                                            effectiveFromString,
                                                                                                                                                            effectiveToString),
                                                                            this.getClass().getName(),
                                                                            methodName,
                                                                            relationshipTypeName);
                                    }
                                    else
                                    {
                                        /*
                                         * The relationship's effectivity dates are within the requested effectivity dates and allowed.
                                         */
                                        log.debug("{} has narrower effectivity dates and so can return", relationship.getGUID());

                                        results.add(relationship);
                                    }
                                }
                                else
                                {
                                    /*
                                     * The relationship's effectivity dates are overlap the requested effectivity dates but request
                                     * demands an exact match.
                                     */
                                    log.error("{} has overlapping effectivity dates", relationship.getGUID());

                                    throw new InvalidParameterException(RepositoryHandlerErrorCode.OVERLAPPING_EFFECTIVE_RELATIONSHIPS.getMessageDefinition(relationshipTypeName,
                                                                                                                                                            relationship.getGUID(),
                                                                                                                                                            relationshipEffectiveFromString,
                                                                                                                                                            relationshipEffectiveToString,
                                                                                                                                                            effectiveFromString,
                                                                                                                                                            effectiveToString),
                                                                        this.getClass().getName(),
                                                                        methodName,
                                                                        relationshipTypeName);
                                }
                            }
                        }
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
     * Return the first found relationship of the requested type connecting the supplied entities.
     *
     * @param userId  user making the request
     * @param entity1GUID  entity at end 1 GUID
     * @param entity1TypeName   entity 1's type name
     * @param entity2GUID  entity at end 2 GUID
     * @param relationshipTypeGUID  identifier for the relationship to follow
     * @param relationshipTypeName  type name for the relationship to follow
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime     Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     * @param forLineage                   the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing       the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName  name of calling method
     *
     * @return retrieved relationship or null
     *
     * @throws InvalidParameterException wrong type in entity 1
     * @throws UserNotAuthorizedException security access problem
     * @throws PropertyServerException problem accessing the property server
     */
    public Relationship getRelationshipBetweenEntities(String               userId,
                                                       String               entity1GUID,
                                                       String               entity1TypeName,
                                                       String               entity2GUID,
                                                       String               relationshipTypeGUID,
                                                       String               relationshipTypeName,
                                                       List<InstanceStatus> limitResultsByStatus,
                                                       Date                 asOfTime,
                                                       SequencingOrder      sequencingOrder,
                                                       String               sequencingPropertyName,
                                                       boolean              forLineage,
                                                       boolean              forDuplicateProcessing,
                                                       Date                 effectiveTime,
                                                       String               methodName) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        final String localMethodName = "getRelationshipBetweenEntities";
        final String typeGUIDParameterName = "relationshipTypeGUID";
        final String typeNameParameterName = "relationshipTypeName";

        errorHandler.validateTypeIdentifiers(relationshipTypeGUID,
                                             typeGUIDParameterName,
                                             relationshipTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        List<Relationship>  entity1Relationships = this.getRelationshipsBetweenEntities(userId,
                                                                                        entity1GUID,
                                                                                        entity1TypeName,
                                                                                        entity2GUID,
                                                                                        relationshipTypeGUID,
                                                                                        relationshipTypeName,
                                                                                        2,
                                                                                        limitResultsByStatus,
                                                                                        asOfTime,
                                                                                        sequencingOrder,
                                                                                        sequencingPropertyName,
                                                                                        forLineage,
                                                                                        forDuplicateProcessing,
                                                                                        effectiveTime,
                                                                                        methodName);

        if (entity1Relationships != null)
        {
            for (Relationship  relationship : entity1Relationships)
            {
                if (relationship != null)
                {
                    return relationship;
                }
            }
        }

        return null;
    }


    /**
     * Return the relationship of the requested type connected to the starting entity and where the starting entity is the logical child.
     * The assumption is that this is a 0..1 relationship so the first matching relationship is returned (or null if there is none).
     *
     * @param userId  user making the request
     * @param startingEntityGUID  starting entity's GUID
     * @param startingEntityTypeName  starting entity's type name
     * @param relationshipTypeGUID  identifier for the relationship to follow
     * @param relationshipTypeName  type name for the relationship to follow
     * @param parentAtEnd1 boolean flag to indicate which end has the parent element
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage                   the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing       the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName  name of calling method
     *
     * @return retrieved relationship or null
     *
     * @throws UserNotAuthorizedException security access problem
     * @throws PropertyServerException problem accessing the property server
     */
    public Relationship getUniqueParentRelationshipByType(String               userId,
                                                          String               startingEntityGUID,
                                                          String               startingEntityTypeName,
                                                          String               relationshipTypeGUID,
                                                          String               relationshipTypeName,
                                                          boolean              parentAtEnd1,
                                                          List<InstanceStatus> limitResultsByStatus,
                                                          Date                 asOfTime,
                                                          SequencingOrder      sequencingOrder,
                                                          String               sequencingPropertyName,
                                                          boolean              forLineage,
                                                          boolean              forDuplicateProcessing,
                                                          Date                 effectiveTime,
                                                          String               methodName) throws UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        final String localMethodName = "getUniqueParentRelationshipByType";

        final String typeGUIDParameterName = "relationshipTypeGUID";
        final String typeNameParameterName = "relationshipTypeName";

        errorHandler.validateTypeIdentifiers(relationshipTypeGUID,
                                             typeGUIDParameterName,
                                             relationshipTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        try
        {
            int attachmentEntityEnd = 2;

            if (parentAtEnd1)
            {
                attachmentEntityEnd = 1;
            }
            RepositoryRelationshipsIterator iterator = new RepositoryRelationshipsIterator(this,
                                                                                           invalidParameterHandler,
                                                                                           userId,
                                                                                           startingEntityGUID,
                                                                                           startingEntityTypeName,
                                                                                           relationshipTypeGUID,
                                                                                           relationshipTypeName,
                                                                                           attachmentEntityEnd,
                                                                                           limitResultsByStatus,
                                                                                           asOfTime,
                                                                                           sequencingOrder,
                                                                                           sequencingPropertyName,
                                                                                           forLineage,
                                                                                           forDuplicateProcessing,
                                                                                           0,
                                                                                           maxPageSize,
                                                                                           effectiveTime,
                                                                                           methodName);

            while (iterator.moreToReceive())
            {
                Relationship relationship = iterator.getNext();
                if (relationship != null)
                {
                    if (log.isDebugEnabled())
                    {
                        log.debug("getUniqueParentRelationshipByType while (iterator.moreToReceive()");
                        log.debug("relationship.getGUID()=" +
                                          relationship.getGUID() +
                                          ", relationship.end1 guid=" +
                                          relationship.getEntityOneProxy().getGUID() +
                                          ",qualified name=" +
                                          relationship.getEntityOneProxy().getUniqueProperties().getInstanceProperties().get("qualifiedName") +
                                          "relationship.end2 guid " +
                                          relationship.getEntityTwoProxy().getGUID() +
                                          ",qualified name=" +
                                          relationship.getEntityTwoProxy().getUniqueProperties().getInstanceProperties().get("qualifiedName"));
                    }

                    EntityProxy parentEntity;

                    if (parentAtEnd1)
                    {
                        parentEntity = relationship.getEntityOneProxy();
                    }
                    else
                    {
                        parentEntity = relationship.getEntityTwoProxy();
                    }

                    if ((parentEntity != null) && (! startingEntityGUID.equals(parentEntity.getGUID())))
                    {
                        if (log.isDebugEnabled())
                        {
                            log.debug("getUniqueParentRelationshipByType : returning relationship.getGUID()=" +
                                              relationship.getGUID() +
                                              "relationship.end1 guid=" +
                                              relationship.getEntityOneProxy().getGUID() +
                                              relationship.getEntityOneProxy().getUniqueProperties().getInstanceProperties().get("qualifiedName") +
                                              "relationship.end2 guid " +
                                              relationship.getEntityTwoProxy().getGUID() +
                                              relationship.getEntityTwoProxy().getUniqueProperties().getInstanceProperties().get("qualifiedName"));

                        }

                        return relationship;
                    }
                }
            }
        }
        catch (PropertyServerException | UserNotAuthorizedException error)
        {
            throw error;
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Return the relationship of the requested type connected to the starting entity.
     * The assumption is that this is a 0..1 relationship so one relationship (or null) is returned.
     * If lots of relationships are found then the PropertyServerException is thrown.
     *
     * @param userId  user making the request
     * @param startingEntityGUID  starting entity's GUID
     * @param startingEntityTypeName  starting entity's type name
     * @param relationshipTypeGUID  identifier for the relationship to follow
     * @param relationshipTypeName  type name for the relationship to follow
     * @param attachmentEntityEnd 0 means either end, 1 means only take from end 1, 2 means only take from end 2
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing       the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName  name of calling method
     *
     * @return retrieved relationship or null
     *
     * @throws UserNotAuthorizedException security access problem
     * @throws PropertyServerException problem accessing the property server
     */
    public Relationship getUniqueRelationshipByType(String               userId,
                                                    String               startingEntityGUID,
                                                    String               startingEntityTypeName,
                                                    String               relationshipTypeGUID,
                                                    String               relationshipTypeName,
                                                    int                  attachmentEntityEnd,
                                                    List<InstanceStatus> limitResultsByStatus,
                                                    Date                 asOfTime,
                                                    SequencingOrder      sequencingOrder,
                                                    String               sequencingPropertyName,
                                                    boolean              forLineage,
                                                    boolean              forDuplicateProcessing,
                                                    Date                 effectiveTime,
                                                    String               methodName) throws UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        final String localMethodName = "getUniqueRelationshipByType";
        final String typeGUIDParameterName = "relationshipTypeGUID";
        final String typeNameParameterName = "relationshipTypeName";

        errorHandler.validateTypeIdentifiers(relationshipTypeGUID,
                                             typeGUIDParameterName,
                                             relationshipTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        try
        {
            List<Relationship> relationships = this.getRelationshipsByType(userId,
                                                                           startingEntityGUID,
                                                                           startingEntityTypeName,
                                                                           relationshipTypeGUID,
                                                                           relationshipTypeName,
                                                                           attachmentEntityEnd,
                                                                           limitResultsByStatus,
                                                                           asOfTime,
                                                                           sequencingOrder,
                                                                           sequencingPropertyName,
                                                                           forLineage,
                                                                           forDuplicateProcessing,
                                                                           0, 0,
                                                                           effectiveTime,
                                                                           methodName);

            if (relationships != null)
            {
                if (relationships.size() == 1)
                {
                    return relationships.get(0);
                }
                else if (relationships.size() > 1)
                {
                    errorHandler.handleAmbiguousRelationships(startingEntityGUID,
                                                              startingEntityTypeName,
                                                              relationshipTypeName,
                                                              relationships,
                                                              methodName);
                }
            }
        }
        catch (PropertyServerException | UserNotAuthorizedException error)
        {
            throw error;
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Return the list of relationships of the requested type connected to the starting entity where the
     * starting entity is at the end indicated by the startAtEnd1 boolean parameter.
     * The assumption is that this is a 0..1 relationship so one relationship (or null) is returned.
     * If lots of relationships are found then the PropertyServerException is thrown.
     *
     * @param userId  user making the request
     * @param startingEntityGUID  starting entity's GUID
     * @param startingEntityTypeName  starting entity's type name
     * @param startAtEnd1 is the starting entity at end 1 of the relationship
     * @param relationshipTypeGUID  identifier for the relationship to follow
     * @param relationshipTypeName  type name for the relationship to follow
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime    Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing is this part of duplicate processing?
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName  name of calling method
     *
     * @return retrieved relationship or null
     *
     * @throws InvalidParameterException one of the guids is no longer available
     * @throws UserNotAuthorizedException security access problem
     * @throws PropertyServerException problem accessing the property server
     */
    public Relationship getUniqueRelationshipByType(String               userId,
                                                    String               startingEntityGUID,
                                                    String               startingEntityTypeName,
                                                    boolean              startAtEnd1,
                                                    String               relationshipTypeGUID,
                                                    String               relationshipTypeName,
                                                    List<InstanceStatus> limitResultsByStatus,
                                                    Date                 asOfTime,
                                                    SequencingOrder      sequencingOrder,
                                                    String               sequencingPropertyName,
                                                    boolean              forLineage,
                                                    boolean              forDuplicateProcessing,
                                                    Date                 effectiveTime,
                                                    String               methodName) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        final String localMethodName = "getUniqueRelationshipByType";

        try
        {
            int attachmentEntityEnd = 1;
            if (startAtEnd1)
            {
                attachmentEntityEnd = 2;
            }

            List<Relationship> relationships = this.getRelationshipsByType(userId,
                                                                           startingEntityGUID,
                                                                           startingEntityTypeName,
                                                                           relationshipTypeGUID,
                                                                           relationshipTypeName,
                                                                           attachmentEntityEnd,
                                                                           limitResultsByStatus,
                                                                           asOfTime,
                                                                           sequencingOrder,
                                                                           sequencingPropertyName,
                                                                           forLineage,
                                                                           forDuplicateProcessing,
                                                                           0, 2,
                                                                           effectiveTime,
                                                                           methodName);

            if ((relationships != null) && (! relationships.isEmpty()))
            {
                if (relationships.size() == 1)
                {
                    return relationships.get(0);
                }
                else
                {
                    errorHandler.handleAmbiguousRelationships(startingEntityGUID,
                                                              startingEntityTypeName,
                                                              relationshipTypeName,
                                                              relationships,
                                                              methodName);
                }
            }
        }
        catch (PropertyServerException | UserNotAuthorizedException | InvalidParameterException error)
        {
            throw error;
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Create a relationship between two entities.  The value of external source GUID determines if it is local or remote.
     *
     * @param userId calling user
     * @param relationshipTypeGUID unique identifier of the relationship's type
     * @param externalSourceGUID unique identifier (guid) for the external source.
     * @param externalSourceName unique name for the external source.
     * @param end1GUID entity to store at end 1
     * @param end2GUID entity to store at end 2
     * @param relationshipProperties properties for the relationship
     * @param methodName name of calling method
     * @return Relationship structure with the new header, requested entities and properties or null.
     *
     * @throws InvalidParameterException bad properties
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public Relationship createRelationship(String             userId,
                                           String             relationshipTypeGUID,
                                           String             externalSourceGUID,
                                           String             externalSourceName,
                                           String             end1GUID,
                                           String             end2GUID,
                                           InstanceProperties relationshipProperties,
                                           String             methodName) throws InvalidParameterException,
                                                                                 UserNotAuthorizedException,
                                                                                 PropertyServerException
    {
        final String localMethodName = "createRelationship";
        final String newPropertiesParameterName = "newProperties";

        try
        {
            if (externalSourceGUID == null)
            {
                return metadataCollection.addRelationship(userId,
                                                          relationshipTypeGUID,
                                                          relationshipProperties,
                                                          end1GUID,
                                                          end2GUID,
                                                          InstanceStatus.ACTIVE);
            }
            else
            {
                return metadataCollection.addExternalRelationship(userId,
                                                                  relationshipTypeGUID,
                                                                  externalSourceGUID,
                                                                  externalSourceName,
                                                                  relationshipProperties,
                                                                  end1GUID,
                                                                  end2GUID,
                                                                  InstanceStatus.ACTIVE);
            }

        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.PropertyErrorException  error)
        {
            errorHandler.handleUnsupportedProperty(error, methodName, newPropertiesParameterName);
        }
        catch (UserNotAuthorizedException  error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Ensure a relationship exists between two entities.  The setting of external source GUID determines if the relationship is external or not
     *
     * @param userId calling user
     * @param end1TypeName unique name of the end 1's type
     * @param externalSourceGUID unique identifier (guid) for the external source.
     * @param externalSourceName unique name for the external source.
     * @param end1GUID entity to store at end 1
     * @param end2GUID entity to store at end 2
     * @param relationshipTypeGUID unique identifier of the relationship's type
     * @param relationshipTypeName unique name of the relationship's type
     * @param relationshipProperties properties for the relationship
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing       the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName name of calling method
     *
     * @throws InvalidParameterException type of end 1 is not correct
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void ensureRelationship(String               userId,
                                   String               end1TypeName,
                                   String               externalSourceGUID,
                                   String               externalSourceName,
                                   String               end1GUID,
                                   String               end2GUID,
                                   String               relationshipTypeGUID,
                                   String               relationshipTypeName,
                                   InstanceProperties   relationshipProperties,
                                   List<InstanceStatus> limitResultsByStatus,
                                   Date                 asOfTime,
                                   SequencingOrder      sequencingOrder,
                                   String               sequencingPropertyName,
                                   boolean              forLineage,
                                   boolean              forDuplicateProcessing,
                                   Date                 effectiveTime,
                                   String               methodName) throws InvalidParameterException,
                                                                           UserNotAuthorizedException,
                                                                           PropertyServerException
    {
        final String localMethodName = "ensureRelationship";
        final String typeGUIDParameterName = "relationshipTypeGUID";
        final String typeNameParameterName = "relationshipTypeName";

        errorHandler.validateTypeIdentifiers(relationshipTypeGUID,
                                             typeGUIDParameterName,
                                             relationshipTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        Relationship relationship = this.getRelationshipBetweenEntities(userId,
                                                                        end1GUID,
                                                                        end1TypeName,
                                                                        end2GUID,
                                                                        relationshipTypeGUID,
                                                                        relationshipTypeName,
                                                                        limitResultsByStatus,
                                                                        asOfTime,
                                                                        sequencingOrder,
                                                                        sequencingPropertyName,
                                                                        forLineage,
                                                                        forDuplicateProcessing,
                                                                        effectiveTime,
                                                                        methodName);
        if (relationship == null)
        {
            this.createRelationship(userId, relationshipTypeGUID, externalSourceGUID, externalSourceName, end1GUID, end2GUID, relationshipProperties, methodName);
        }
        else
        {
            errorHandler.validateProvenance(userId,
                                            relationship,
                                            relationship.getGUID(),
                                            externalSourceGUID,
                                            externalSourceName,
                                            methodName);

            if ((relationshipProperties != null) || (relationship.getProperties() != null))
            {
                /*
                 * This ensures the properties are identical.
                 */
                this.updateRelationshipProperties(userId,
                                                  externalSourceGUID,
                                                  externalSourceName,
                                                  relationship,
                                                  relationshipProperties,
                                                  methodName);
            }
        }
    }


    /**
     * Delete a relationship between two entities.  If delete is not supported, purge is used.
     * The external source identifiers
     * are used to validate the provenance of the entity before the update.  If they are null,
     * only local cohort entities can be updated.  If they are not null, they need to match the instance's
     * metadata collection identifiers.
     *
     * @param userId calling user
     * @param externalSourceGUID unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName unique name for the external source.
     * @param relationshipTypeName name of the type of relationship to delete
     * @param relationshipGUID unique identifier of the relationship to delete
     * @param methodName name of calling method
     *
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void removeRelationship(String userId,
                                   String externalSourceGUID,
                                   String externalSourceName,
                                   String relationshipTypeName,
                                   String relationshipGUID,
                                   String methodName) throws UserNotAuthorizedException,
                                                             PropertyServerException
    {
        final String localMethodName = "removeRelationship";

        try
        {
            Relationship relationship = metadataCollection.getRelationship(userId, relationshipGUID);

            if (relationship != null)
            {
                errorHandler.validateInstanceType(relationship, relationshipTypeName, methodName, localMethodName);

                removeRelationship(userId, externalSourceGUID, externalSourceName, relationship, methodName);
            }
        }
        catch (UserNotAuthorizedException | PropertyServerException error)
        {
            throw error;
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }
    }


    /**
     * Delete a relationship between two entities.  If delete is not supported, purge is used.
     * The external source identifiers
     * are used to validate the provenance of the entity before the update.  If they are null,
     * only local cohort entities can be updated.  If they are not null, they need to match the instance's
     * metadata collection identifiers.
     *
     * @param userId calling user
     * @param externalSourceGUID unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName unique name for the external source.
     * @param relationship relationship to delete
     * @param methodName name of calling method
     *
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public  void removeRelationship(String       userId,
                                    String       externalSourceGUID,
                                    String       externalSourceName,
                                    Relationship relationship,
                                    String       methodName) throws UserNotAuthorizedException,
                                                                    PropertyServerException
    {
        final String localMethodName = "removeRelationship";

        auditLog.logMessage(methodName, RepositoryHandlerAuditCode.RELATIONSHIP_DELETED.getMessageDefinition(relationship.getGUID(),
                                                                                                             relationship.getType().getTypeDefName(),
                                                                                                             relationship.getType().getTypeDefGUID(),
                                                                                                             relationship.getEntityOneProxy().getGUID(),
                                                                                                             relationship.getEntityOneProxy().getType().getTypeDefName(),
                                                                                                             relationship.getEntityOneProxy().getType().getTypeDefGUID(),
                                                                                                             relationship.getEntityTwoProxy().getGUID(),
                                                                                                             relationship.getEntityTwoProxy().getType().getTypeDefName(),
                                                                                                             relationship.getEntityTwoProxy().getType().getTypeDefGUID(),
                                                                                                             methodName));

        try
        {
            errorHandler.validateProvenance(userId,
                                            relationship,
                                            relationship.getGUID(),
                                            externalSourceGUID,
                                            externalSourceName,
                                            methodName);

            metadataCollection.deleteRelationship(userId,
                                                  relationship.getType().getTypeDefGUID(),
                                                  relationship.getType().getTypeDefName(),
                                                  relationship.getGUID());
        }
        catch (UserNotAuthorizedException error)
        {
            /*
             * This comes from validateProvenance.  The call to validate provenance is in the try...catch
             * in case the caller has passed bad parameters.
             */
            throw error;
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.RelationshipNotKnownException  error)
        {
            /* All ok since the relationship has already been deleted by another thread */
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.FunctionNotSupportedException  error)
        {
            this.purgeRelationship(userId,
                                   relationship.getType().getTypeDefGUID(),
                                   relationship.getType().getTypeDefName(),
                                   relationship.getGUID(),
                                   methodName);
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }
    }


    /**
     * Purge a relationship between two entities.  Used if delete fails.
     *
     * @param userId calling user
     * @param relationshipTypeGUID unique identifier of the type of relationship to delete
     * @param relationshipTypeName name of the type of relationship to delete
     * @param relationshipGUID unique identifier of the relationship to delete
     * @param methodName name of calling method
     *
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void purgeRelationship(String userId,
                                  String relationshipTypeGUID,
                                  String relationshipTypeName,
                                  String relationshipGUID,
                                  String methodName) throws UserNotAuthorizedException,
                                                            PropertyServerException
    {
        final String localMethodName = "purgeRelationship";
        final String typeGUIDParameterName = "relationshipTypeGUID";
        final String typeNameParameterName = "relationshipTypeName";

        errorHandler.validateTypeIdentifiers(relationshipTypeGUID,
                                             typeGUIDParameterName,
                                             relationshipTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        try
        {
            metadataCollection.purgeRelationship(userId,
                                                 relationshipTypeGUID,
                                                 relationshipTypeName,
                                                 relationshipGUID);
        }
        catch (UserNotAuthorizedException  error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }
    }


    /**
     * Restore the requested relationship to the state it was before it was deleted.
     *
     * @param userId unique identifier for requesting user.
     * @param externalSourceGUID unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName unique name for the external source.
     * @param deletedRelationshipGUID String unique identifier (guid) for the relationship.
     * @param methodName name of calling method
     *
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void restoreRelationship(String userId,
                                    String externalSourceGUID,
                                    String externalSourceName,
                                    String deletedRelationshipGUID,
                                    String methodName) throws UserNotAuthorizedException,
                                                              PropertyServerException
    {
        final String localMethodName = "restoreRelationship";

        try
        {
            // check each end is active prior to attempting the restore

            Relationship relationship = metadataCollection.restoreRelationship(userId, deletedRelationshipGUID);
            if (relationship != null)
            {
                errorHandler.validateProvenance(userId,
                                                relationship,
                                                deletedRelationshipGUID,
                                                externalSourceGUID,
                                                externalSourceName,
                                                methodName);
            }
        }
        catch (UserNotAuthorizedException error)
        {
            /*
             * This comes from validateProvenance.  The call to validate provenance is in the try...catch
             * in case the caller has passed bad parameters.
             */
            throw error;
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }
    }


    /**
     * Remove all relationships of a certain type starting at a particular entity.
     *
     * @param userId calling user
     * @param externalSourceGUID unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName unique name for the external source.
     * @param startingEntityGUID identifier of starting entity
     * @param startingEntityTypeName type of entity
     * @param relationshipTypeGUID unique identifier of the relationship type
     * @param relationshipTypeName unique name of the relationship type
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing is this processing part of duplicate processing?
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException bad parameter
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void removeAllRelationshipsOfType(String               userId,
                                             String               externalSourceGUID,
                                             String               externalSourceName,
                                             String               startingEntityGUID,
                                             String               startingEntityTypeName,
                                             String               relationshipTypeGUID,
                                             String               relationshipTypeName,
                                             List<InstanceStatus> limitResultsByStatus,
                                             Date                 asOfTime,
                                             SequencingOrder      sequencingOrder,
                                             String               sequencingPropertyName,
                                             boolean              forLineage,
                                             boolean              forDuplicateProcessing,
                                             Date                 effectiveTime,
                                             String               methodName) throws UserNotAuthorizedException,
                                                                                     PropertyServerException,
                                                                                     InvalidParameterException
    {
        final String localMethodName = "removeAllRelationshipsOfType";
        final String typeGUIDParameterName = "relationshipTypeGUID";
        final String typeNameParameterName = "relationshipTypeName";

        errorHandler.validateTypeIdentifiers(relationshipTypeGUID,
                                             typeGUIDParameterName,
                                             relationshipTypeName,
                                             typeNameParameterName,
                                             methodName,
                                             localMethodName);

        RepositoryRelationshipsIterator iterator = new RepositoryRelationshipsIterator(this,
                                                                                       invalidParameterHandler,
                                                                                       userId,
                                                                                       startingEntityGUID,
                                                                                       startingEntityTypeName,
                                                                                       relationshipTypeGUID,
                                                                                       relationshipTypeName,
                                                                                       0,
                                                                                       limitResultsByStatus,
                                                                                       asOfTime,
                                                                                       sequencingOrder,
                                                                                       sequencingPropertyName,
                                                                                       forLineage,
                                                                                       forDuplicateProcessing,
                                                                                       0,
                                                                                       maxPageSize,
                                                                                       effectiveTime,
                                                                                       methodName);

        while (iterator.moreToReceive())
        {
            Relationship relationship = iterator.getNext();

            if (relationship != null)
            {
                this.removeRelationship(userId,
                                        externalSourceGUID,
                                        externalSourceName,
                                        relationship,
                                        methodName);
            }
        }
    }


    /**
     * Update the properties in the requested relationship (if the proposed changes are different from the stored values).
     *
     * @param userId calling user
     * @param externalSourceGUID unique identifier (guid) for the external source.
     * @param externalSourceName unique name for the external source.
     * @param relationship relationship to update.
     * @param relationshipProperties new properties for relationship
     * @param methodName name of calling method.
     * @return updated relationship
     *
     * @throws InvalidParameterException bad properties
     * @throws PropertyServerException a problem communicating with the repository.
     * @throws UserNotAuthorizedException security access problem
     */
    public Relationship updateRelationshipProperties(String             userId,
                                                     String             externalSourceGUID,
                                                     String             externalSourceName,
                                                     Relationship       relationship,
                                                     InstanceProperties relationshipProperties,
                                                     String             methodName) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException
    {
        final String localMethodName = "updateRelationshipProperties";
        final String newPropertiesParameterName = "newProperties";

        /*
         * This avoids any unnecessary updates
         */
        if ((relationship == null) ||
                ((relationship.getProperties() == null) && (relationshipProperties == null))  ||
                (((relationshipProperties != null) && (relationshipProperties.equals(relationship.getProperties())))))
        {
            return relationship;
        }

        try
        {
            errorHandler.validateProvenance(userId,
                                            relationship,
                                            relationship.getGUID(),
                                            externalSourceGUID,
                                            externalSourceName,
                                            methodName);

            return metadataCollection.updateRelationshipProperties(userId, relationship.getGUID(), relationshipProperties);
        }
        catch (UserNotAuthorizedException error)
        {
            /*
             * This comes from validateProvenance.  The call to validate provenance is in the try...catch
             * in case the caller has passed bad parameters.
             */
            throw error;
        }
        catch (org.odpi.openmetadata.repositoryservices.ffdc.exception.PropertyErrorException  error)
        {
            errorHandler.handleUnsupportedProperty(error, methodName, newPropertiesParameterName);
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }


    /**
     * Update the properties in the requested relationship.  The relationship is retrieved first to validate the GUID and
     * then updated if necessary (ie if the proposed changes are different from the stored values).
     *
     * @param userId calling user
     * @param externalSourceGUID unique identifier (guid) for the external source.
     * @param externalSourceName unique name for the external source.
     * @param relationshipGUID unique identifier of the relationship.
     * @param relationshipProperties new properties for relationship
     * @param methodName name of calling method.
     *
     * @throws PropertyServerException a problem communicating with the repository.
     * @throws UserNotAuthorizedException security access problem
     */

    public void updateRelationshipProperties(String             userId,
                                             String             externalSourceGUID,
                                             String             externalSourceName,
                                             String             relationshipGUID,
                                             InstanceProperties relationshipProperties,
                                             String             methodName) throws UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        final String localMethodName = "updateRelationshipProperties";

        try
        {
            Relationship relationship = metadataCollection.getRelationship(userId, relationshipGUID);

            if (relationship != null)
            {
                updateRelationshipProperties(userId, externalSourceGUID, externalSourceName, relationship, relationshipProperties, methodName);
            }
        }
        catch (UserNotAuthorizedException | PropertyServerException error)
        {
            throw error;
        }
        catch (Exception   error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }
    }


    /**
     * Return the metadata collection for the repository.  This is used by services that need function that is not
     * supported by this class.
     *
     * @return metadata collection for the repository
     */
    public OMRSMetadataCollection getMetadataCollection()
    {
        return metadataCollection;
    }


    /**
     * The largest number of instances requested from the repositories in a single call.  A repository connector
     * retrieves the properties and classifications of every instance on a page together, so an unbounded page
     * (or a very large one) becomes one enormous query that can exhaust the memory of the repository's database.
     */
    static final int REPOSITORY_BATCH_SIZE = 500;


    /**
     * Retrieves one batch of instances from the repositories.
     *
     * @param <T> type of instance
     */
    @FunctionalInterface
    interface RepositoryBatchRetriever<T>
    {
        /**
         * Retrieve one batch.
         *
         * @param batchStartingFrom position of the first instance in the batch
         * @param batchPageSize maximum number of instances in the batch
         * @return instances or null if there are none
         * @throws Exception problem with the repository
         */
        List<T> retrieve(int batchStartingFrom,
                         int batchPageSize) throws Exception;
    }


    /**
     * Retrieve a page of instances from the repositories in batches of no more than REPOSITORY_BATCH_SIZE.
     *
     * @param startingFrom position of the first instance requested
     * @param pageSize maximum number of instances requested - zero means all of them
     * @param retriever call to the repositories
     * @param <T> type of instance
     * @return instances or null if there are none
     * @throws Exception problem with the repository
     */
    private <T> List<T> retrieveInBatches(int                         startingFrom,
                                          int                         pageSize,
                                          RepositoryBatchRetriever<T> retriever) throws Exception
    {
        return retrieveInBatches(startingFrom, pageSize, REPOSITORY_BATCH_SIZE, retriever);
    }


    /**
     * Retrieve a page of instances from the repositories in batches.  A page that fits in one batch is a single
     * call.  Otherwise, batches are retrieved one after another until the page is full or a batch comes back short,
     * which means there are no more instances.
     * <br><br>
     * The repositories return null when there are no more instances, and an empty list when they retrieved
     * instances for a batch but filtered them all out.  An empty batch therefore moves on to the next batch rather
     * than ending the page, and the page returned is empty (rather than null) if every batch was filtered empty.
     * The positions scanned never go beyond the requested page, so the caller's next page starts where this one
     * stopped.
     *
     * @param startingFrom position of the first instance requested
     * @param pageSize maximum number of instances requested - zero means all of them
     * @param batchSize maximum number of instances to request in one call
     * @param retriever call to the repositories
     * @param <T> type of instance
     * @return instances, an empty list if the instances retrieved were all filtered out, or null if there are none
     * @throws Exception problem with the repository
     */
    static <T> List<T> retrieveInBatches(int                         startingFrom,
                                         int                         pageSize,
                                         int                         batchSize,
                                         RepositoryBatchRetriever<T> retriever) throws Exception
    {
        if ((pageSize > 0) && (pageSize <= batchSize))
        {
            return retriever.retrieve(startingFrom, pageSize);
        }

        List<T> instances         = null;
        int     batchStartingFrom = startingFrom;

        while (true)
        {
            int batchPageSize = batchSize;

            if (pageSize > 0)
            {
                batchPageSize = Math.min(batchSize, pageSize - (batchStartingFrom - startingFrom));
            }

            List<T> batch = retriever.retrieve(batchStartingFrom, batchPageSize);

            if (batch == null)
            {
                return instances;
            }

            if (instances == null)
            {
                instances = new ArrayList<>();
            }

            if (batch.isEmpty())
            {
                /*
                 * Every instance in this batch was filtered out - move past it.
                 */
                batchStartingFrom = batchStartingFrom + batchPageSize;
            }
            else
            {
                instances.addAll(batch);
                batchStartingFrom = batchStartingFrom + batch.size();

                if (batch.size() < batchPageSize)
                {
                    return instances;
                }
            }

            if ((pageSize > 0) && ((instances.size() >= pageSize) || (batchStartingFrom - startingFrom >= pageSize)))
            {
                return instances;
            }
        }
    }


    /**
     * Return the changes that the repositories stored in a period of time, oldest first, with the watermark
     * to use as the fromTime of the next request.  Purged instances are not returned.
     *
     * @param userId unique identifier for requesting user.
     * @param fromTime the start of the period (inclusive).  Null means from the earliest change.
     * @param toTime the end of the period (exclusive).  Null means now.
     * @param maxChanges the number of changes wanted - 0 for all the changes in the period.
     * @param methodName name of calling method
     * @return the changes and the next watermark
     *
     * @throws PropertyServerException    problem accessing property server, or it does not keep versions
     * @throws UserNotAuthorizedException security access problem
     * @throws InvalidParameterException  the fromTime is after the toTime
     */
    public InstanceChangeList getInstanceChanges(String userId,
                                                 Date   fromTime,
                                                 Date   toTime,
                                                 int    maxChanges,
                                                 String methodName) throws UserNotAuthorizedException,
                                                                           PropertyServerException,
                                                                           InvalidParameterException
    {
        final String localMethodName = "getInstanceChanges";

        try
        {
            return metadataCollection.getInstanceChanges(userId, fromTime, toTime, maxChanges);
        }
        catch (UserNotAuthorizedException error)
        {
            errorHandler.handleUnauthorizedUser(userId, methodName);
        }
        catch (Exception error)
        {
            errorHandler.handleRepositoryError(error, methodName, localMethodName);
        }

        return null;
    }
}
