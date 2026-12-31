/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector;

import org.odpi.openmetadata.adapters.connectors.resource.jdbc.JDBCResourceConnector;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.ffdc.PostgresAuditCode;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.OMRSDynamicTypeMetadataCollectionBase;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.OMRSDynamicTypeStore;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.HistorySequencingOrder;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.MatchCriteria;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.*;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.EndMatchCriteria;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchClassifications;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefLink;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefPatch;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefCategory;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefSummary;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryValidator;
import org.odpi.openmetadata.repositoryservices.ffdc.OMRSErrorCode;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.*;

import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.utilities.InstanceChangeWindow;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * The PostgresOMRSMetadataCollection represents a metadata repository that supports a repository that stores the
 * open metadata instances in a PostgreSQL database.  Each repository has the same table design, located
 * in its own database schema.
 */
public class PostgresOMRSMetadataCollection extends OMRSDynamicTypeMetadataCollectionBase
{
    private final PostgresOMRSMetadataStore  repositoryStore;


    /**
     * Constructor ensures the metadata collection is linked to its connector and knows its metadata collection id.
     *
     * @param parentConnector connector that this metadata collection supports.  The connector has the information
     *                        to call the metadata repository.
     * @param repositoryName name of the repository - used for logging.
     * @param repositoryHelper class used to build type definitions and instances.
     * @param repositoryValidator class used to validate type definitions and instances.
     * @param isReadOnly should the repository run in readOnly mode?
     * @param defaultAsOfTime what is the default value for asOfTime?
     * @param jdbcResourceConnector connector to access the database
     * @param metadataCollectionId unique Identifier of the metadata collection id.
     */
    protected PostgresOMRSMetadataCollection(PostgresOMRSRepositoryConnector parentConnector,
                                             String                          repositoryName,
                                             OMRSRepositoryHelper            repositoryHelper,
                                             OMRSRepositoryValidator         repositoryValidator,
                                             boolean                         isReadOnly,
                                             Date                            defaultAsOfTime,
                                             JDBCResourceConnector           jdbcResourceConnector,
                                             String                          metadataCollectionId)
    {
        /*
         * The metadata collection id is the unique identifier for the metadata collection.  It is managed by the super class.
         */
        super(parentConnector, repositoryName, repositoryHelper, repositoryValidator, metadataCollectionId);

        /*
         * Set up the repository name in the repository store
         */
        this.repositoryStore = new PostgresOMRSMetadataStore(repositoryName,
                                                             repositoryHelper,
                                                             metadataCollectionId,
                                                             isReadOnly,
                                                             defaultAsOfTime,
                                                             jdbcResourceConnector);
    }


    /**
     * Bring the stored supertype chains into line with the type system.
     * <br><br>
     * This repository writes each instance's supertype chain onto the instance and answers searches for a
     * supertype from what it wrote, so a type that has moved in the hierarchy since an instance was stored
     * leaves that instance answering for the hierarchy as it used to be.  The chains are checked - and rewritten
     * where they are wrong - at every server start, once the types are loaded.
     * <br><br>
     * The check is driven off the difference between the chains that are stored and the chains the type system
     * now describes, so it needs no record of which types have moved.  {@link #updateTypeDef} repairs the type
     * a patch has just moved, which covers the server that applies the patch; this covers every other case -
     * a repository that applied the patch under a build without the repair in it, instances that arrived from a
     * cohort member on a different level of the types, or a restored dump.  The patch route cannot: a patch is
     * applied only while the repository is still on the version it applies to, so once applied it never runs
     * again.
     * <br><br>
     * A failure here is reported and swallowed.  A repository that cannot check itself is a repository whose
     * searches for recently moved supertypes may be incomplete, which is worth reporting - but it is not a
     * reason to refuse to start a server that otherwise works.
     *
     * @param userId unique identifier for requesting server
     */
    @Override
    public void verifyStoredTypeHierarchy(String userId)
    {
        final String methodName = "verifyStoredTypeHierarchy";

        try
        {
            int repairCount = repositoryStore.repairSuperTypeChains();

            if (repairCount > 0)
            {
                logRecord(methodName,
                          PostgresAuditCode.SUPERTYPE_CHAINS_REPAIRED.getMessageDefinition(repositoryName,
                                                                                            Integer.toString(repairCount)));
            }
        }
        catch (Exception error)
        {
            logExceptionRecord(methodName,
                               PostgresAuditCode.SUPERTYPE_CHAIN_CHECK_FAILED.getMessageDefinition(repositoryName,
                                                                                                    error.getClass().getName(),
                                                                                                    error.getMessage()),
                               error);
        }
    }


    /**
     * Return the store that keeps the types defined through the API in this repository, and that knows which
     * types have instances.  The type definitions are kept in the repository's own database schema, alongside
     * the instances, in the type_definition table.
     *
     * @return type store
     */
    @Override
    protected OMRSDynamicTypeStore getDynamicTypeStore()
    {
        return repositoryStore;
    }


    /* ===================================================
     * Group 2: Working with typedefs
     */


    /**
     * Update one or more properties of the TypeDef.  The TypeDefPatch controls what types of updates
     * are safe to make to the TypeDef.
     * <br><br>
     * The patch is applied to the type by the superclass.  What is added here is the effect the patch has on the
     * instances already stored: each of them carries its type's supertype chain, denormalised into type_name when
     * the row was written, and a search for a supertype is answered from that stored chain rather than from the
     * type system.  A patch that gives a type a new supertype therefore leaves every existing instance of it
     * answering searches for the hierarchy as it used to be - which is the opposite of the point of such a patch,
     * since it is made precisely so that instances already stored start answering searches for the new supertype.
     * The stored chains are brought up to date here.
     * <br><br>
     * Type archives are re-read at every server start, so a patch is re-applied - and so this repair re-run - on
     * every start.  That is what fixes a repository whose instances were written before the patch first appeared:
     * it does not need a migration step of its own.  The repair is written to be cheap when there is nothing to
     * do, so a repository that is already correct pays only for one query per instance table.
     *
     * @param userId unique identifier for requesting user.
     * @param typeDefPatch TypeDef patch describing change to TypeDef.
     * @return updated TypeDef
     * @throws InvalidParameterException the TypeDefPatch is null.
     * @throws RepositoryErrorException there is a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws TypeDefNotKnownException the TypeDef can not be found in the metadata collection.
     * @throws PatchErrorException the TypeDef can not be updated because there is a problem with the patch.
     */
    @Override
    public TypeDef updateTypeDef(String       userId,
                                 TypeDefPatch typeDefPatch) throws InvalidParameterException,
                                                                   RepositoryErrorException,
                                                                   TypeDefNotKnownException,
                                                                   PatchErrorException
    {
        TypeDef updatedTypeDef = super.updateTypeDef(userId, typeDefPatch);

        if ((typeDefPatch != null) && (typeDefPatch.getSuperType() != null) && (updatedTypeDef != null))
        {
            repositoryStore.repairSuperTypeChains(updatedTypeDef.getName(),
                                                  this.getSuperTypeNames(typeDefPatch.getSuperType().getName()));
        }

        return updatedTypeDef;
    }


    /**
     * Return the supertype chain a type gains from being given the named supertype - the supertype itself,
     * followed by its own supertypes, outermost last.  This is the same order that
     * RepositoryMapper.setUpTypeNameInRow() writes into type_name.
     * <br><br>
     * The supertype's own place in the hierarchy is read from the repository helper.  That is safe even though
     * the patch being applied has not been cached yet: a patch changes where the patched type sits, not where its
     * new supertype sits, so the helper's view of the supertype is the same before and after.
     *
     * @param superTypeName name of the new supertype
     * @return the names to store after the patched type's own name
     */
    private List<String> getSuperTypeNames(String superTypeName)
    {
        List<String> superTypeNames = new ArrayList<>();

        superTypeNames.add(superTypeName);

        List<TypeDefLink> furtherSuperTypes = repositoryHelper.getSuperTypes(repositoryName, superTypeName);

        if (furtherSuperTypes != null)
        {
            for (TypeDefLink furtherSuperType : furtherSuperTypes)
            {
                if ((furtherSuperType != null) && (furtherSuperType.getName() != null))
                {
                    superTypeNames.add(furtherSuperType.getName());
                }
            }
        }

        return superTypeNames;
    }


    /* ===================================================
     * Group 3: Locating entity and relationship instances
     */


    /**
     * Returns a boolean indicating if the entity is stored in the metadata collection.
     * Notice that entities in DELETED state are returned by this call.
     *
     * @param userId unique identifier for requesting user.
     * @param guid String unique identifier for the entity.
     * @return entity details if the entity is found in the metadata collection; otherwise return null.
     * @throws InvalidParameterException the guid is null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public EntityDetail isEntityKnown(String     userId,
                                      String     guid) throws InvalidParameterException,
                                                              RepositoryErrorException,
                                                              UserNotAuthorizedException
    {
        final String  methodName = "isEntityKnown";

        /*
         * Validate parameters
         */
        super.getInstanceParameterValidation(userId, guid, methodName);

        /*
         * Perform operation
         */
        try
        {
            return repositoryStore.getEntity(guid);
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            return null;
        }
    }


    /**
     * Return the header and classifications for a specific entity.
     *
     * @param userId unique identifier for requesting user.
     * @param guid String unique identifier for the entity.
     * @return EntitySummary structure
     * @throws InvalidParameterException the guid is null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws EntityNotKnownException the requested entity instance is not known in the metadata collection.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public EntitySummary getEntitySummary(String     userId,
                                          String     guid) throws InvalidParameterException,
                                                                  RepositoryErrorException,
                                                                  EntityNotKnownException,
                                                                  UserNotAuthorizedException
    {
        final String  methodName = "getEntitySummary";

        /*
         * Validate parameters
         */
        super.getInstanceParameterValidation(userId, guid, methodName);

        /*
         * Perform operation
         */
        EntitySummary entity = repositoryStore.getEntitySummary(guid);

        repositoryValidator.validateEntityFromStore(repositoryName, guid, entity, methodName);
        repositoryValidator.validateEntityIsNotDeleted(repositoryName, entity, methodName);

        return entity;
    }


    /**
     * Return the header, classifications and properties of a specific entity.
     *
     * @param userId unique identifier for requesting user.
     * @param guid String unique identifier for the entity.
     * @return EntityDetail structure.
     * @throws InvalidParameterException the guid is null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                 the metadata collection is stored.
     * @throws EntityNotKnownException the requested entity instance is not known in the metadata collection.
     * @throws EntityProxyOnlyException the requested entity instance is only a proxy in the metadata collection.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public EntityDetail getEntityDetail(String     userId,
                                        String     guid) throws InvalidParameterException,
                                                                RepositoryErrorException,
                                                                EntityNotKnownException,
                                                                EntityProxyOnlyException,
                                                                UserNotAuthorizedException
    {
        final String  methodName        = "getEntityDetail";
        final String  guidParameterName = "guid";

        /*
         * Validate parameters
         */
        super.getInstanceParameterValidation(userId, guid, methodName);

        /*
         * Perform operation
         */
        EntityDetail  entity = this.isEntityKnown(userId, guid);
        if (entity == null)
        {
            EntityProxy entityProxy = repositoryStore.getEntityProxy(guid, null);

            if (entityProxy != null)
            {
                reportEntityProxyOnly(guid, guidParameterName, methodName);
            }
        }

        repositoryValidator.validateEntityFromStore(repositoryName, guid, entity, methodName);
        repositoryValidator.validateEntityIsNotDeleted(repositoryName, entity, methodName);

        return entity;
    }


    /**
     * Return a historical version of an entity - includes the header, classifications and properties of the entity.
     *
     * @param userId unique identifier for requesting user.
     * @param guid String unique identifier for the entity.
     * @param asOfTime the time used to determine which version of the entity that is desired.
     * @return EntityDetail structure.
     * @throws InvalidParameterException the guid or date is null or date is for a future time.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                 the metadata collection is stored.
     * @throws EntityNotKnownException the requested entity instance is not known in the metadata collection
     *                                   at the time requested.
     * @throws EntityProxyOnlyException the requested entity instance is only a proxy in the metadata collection.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public  EntityDetail getEntityDetail(String     userId,
                                         String     guid,
                                         Date       asOfTime) throws InvalidParameterException,
                                                                     RepositoryErrorException,
                                                                     EntityNotKnownException,
                                                                     EntityProxyOnlyException,
                                                                     UserNotAuthorizedException
    {
        final String  methodName        = "getEntityDetail";
        final String  guidParameterName = "guid";

        /*
         * Validate parameters
         */
        super.getInstanceParameterValidation(userId, guid, asOfTime, methodName);

        /*
         * Perform operation
         */
        EntityDetail  entity = repositoryStore.getEntity(guid, asOfTime);
        if (entity == null)
        {
            EntityProxy  entityProxy = repositoryStore.getEntityProxy(guid, asOfTime);

            if (entityProxy != null)
            {
                reportEntityProxyOnly(guid, guidParameterName, methodName);
            }
        }

        repositoryValidator.validateEntityFromStore(repositoryName, guid, entity, methodName);

        /*
         * This call answers as if it were running at asOfTime, so an entity that had been deleted by then is
         * reported as not known - exactly as the current-value overload would have reported it had the call
         * been made at that moment.
         *
         * That is not the same question as "what happened to this entity", and the two must not be conflated:
         * getEntityDetailHistory() returns every version an entity has had, deleted ones included, which is
         * what governance needs to show that an entity was unavailable during a particular window.
         */
        repositoryValidator.validateEntityIsNotDeleted(repositoryName, entity, methodName);

        return entity;
    }


    /**
     * Return the relationships for a specific entity.
     *
     * @param userId unique identifier for requesting user.
     * @param entityGUID String unique identifier for the entity.
     * @param relationshipTypeGUID String GUID of the type of relationship required (null for all).
     * @param fromRelationshipElement the starting element number of the relationships to return.
     *                                This is used when retrieving elements
     *                                beyond the first page of results. Zero means start from the first element.
     * @param limitResultsByStatus By default, relationships in all non-DELETED statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values except DELETED.
     * @param asOfTime Requests a historical query of the relationships for the entity.  Null means return the
     *                 present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param pageSize -- the maximum number of result classifications that can be returned on this request.  Zero means
     *                 unrestricted return results size.
     * @return Relationships list.  Null means no relationships associated with the entity.
     * @throws InvalidParameterException a parameter is invalid or null.
     * @throws TypeErrorException the type guid passed on the request is not known by the metadata collection.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws EntityNotKnownException the requested entity instance is not known in the metadata collection.
     * @throws PropertyErrorException the sequencing property is not valid for the attached classifications.
     * @throws PagingErrorException the paging/sequencing parameters are set up incorrectly.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public List<Relationship> getRelationshipsForEntity(String                     userId,
                                                        String                     entityGUID,
                                                        String                     relationshipTypeGUID,
                                                        int                        fromRelationshipElement,
                                                        List<InstanceStatus>       limitResultsByStatus,
                                                        Date                       asOfTime,
                                                        String                     sequencingProperty,
                                                        SequencingOrder            sequencingOrder,
                                                        int                        pageSize) throws InvalidParameterException,
                                                                                                    TypeErrorException,
                                                                                                    RepositoryErrorException,
                                                                                                    EntityNotKnownException,
                                                                                                    PropertyErrorException,
                                                                                                    PagingErrorException,
                                                                                                    UserNotAuthorizedException
    {
        final String  methodName = "getRelationshipsForEntity";

        /*
         * Validate parameters
         */
        super.getRelationshipsForEntityParameterValidation(userId,
                                                           entityGUID,
                                                           relationshipTypeGUID,
                                                           fromRelationshipElement,
                                                           limitResultsByStatus,
                                                           asOfTime,
                                                           sequencingProperty,
                                                           sequencingOrder,
                                                           pageSize);

        /*
         * Perform operation
         */
        EntitySummary  entity = this.getEntitySummary(userId, entityGUID);

        repositoryValidator.validateEntityFromStore(repositoryName, entityGUID, entity, methodName);
        repositoryValidator.validateEntityIsNotDeleted(repositoryName, entity, methodName);

        return repositoryStore.getRelationshipsForEntity(entityGUID,
                                                         relationshipTypeGUID,
                                                         fromRelationshipElement,
                                                         limitResultsByStatus,
                                                         asOfTime,
                                                         sequencingProperty,
                                                         sequencingOrder,
                                                         pageSize);
    }


    /**
     * Return a list of entities that match the supplied properties according to the match criteria.  The results
     * can be returned over many pages.
     *
     * @param userId unique identifier for requesting user.
     * @param entityTypeGUID String unique identifier for the entity type of interest (null means any entity type).
     * @param matchProperties Optional list of entity properties to match (where any String property's value should
     *                        be defined as a Java regular expression, even if it should be an exact match).
     * @param matchCriteria Enum defining how the match properties should be matched to the entities in the repository.
     * @param fromEntityElement the starting element number of the entities to return.
     *                                This is used when retrieving elements
     *                                beyond the first page of results. Zero means start from the first element.
     * @param limitResultsByStatus By default, entities in all non-DELETED statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values except DELETED.
     * @param limitResultsByClassification List of classifications that must be present on all returned entities.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the entity property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param pageSize the maximum number of result entities that can be returned on this request.  Zero means
     *                 unrestricted return results size.
     * @return a list of entities matching the supplied criteria; null means no matching entities in the metadata
     * collection.
     * @throws InvalidParameterException a parameter is invalid or null.
     * @throws TypeErrorException the type guid passed on the request is not known by the
     *                              metadata collection.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws PropertyErrorException the properties specified are not valid for any of the requested types of
     *                                  entity.
     * @throws PagingErrorException the paging/sequencing parameters are set up incorrectly.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public List<EntityDetail> findEntitiesByProperty(String                    userId,
                                                     String                    entityTypeGUID,
                                                     InstanceProperties        matchProperties,
                                                     MatchCriteria             matchCriteria,
                                                     int                       fromEntityElement,
                                                     List<InstanceStatus>      limitResultsByStatus,
                                                     List<String>              limitResultsByClassification,
                                                     Date                      asOfTime,
                                                     String                    sequencingProperty,
                                                     SequencingOrder           sequencingOrder,
                                                     int                       pageSize) throws InvalidParameterException,
                                                                                                RepositoryErrorException,
                                                                                                TypeErrorException,
                                                                                                PropertyErrorException,
                                                                                                PagingErrorException,
                                                                                                UserNotAuthorizedException
    {
        /*
         * Validate parameters
         */
        super.findEntitiesByPropertyParameterValidation(userId,
                                                        entityTypeGUID,
                                                        matchProperties,
                                                        matchCriteria,
                                                        fromEntityElement,
                                                        limitResultsByStatus,
                                                        limitResultsByClassification,
                                                        asOfTime,
                                                        sequencingProperty,
                                                        sequencingOrder,
                                                        pageSize);

        /*
         * Perform operation
         */
        return repositoryStore.findEntitiesByProperty(entityTypeGUID, matchProperties, matchCriteria, fromEntityElement, limitResultsByStatus, limitResultsByClassification, asOfTime, sequencingProperty, sequencingOrder, pageSize);
    }


    /**
     * Return a list of entities that match the supplied criteria.  The results can be returned over many pages.
     *
     * @param userId unique identifier for requesting user.
     * @param entityTypeGUID String unique identifier for the entity type of interest (null means any entity type).
     * @param entitySubtypeGUIDs optional list of the unique identifiers (guids) for subtypes of the entityTypeGUID to
     *                           include in (or, if skipSubtypes is true, exclude from) the search results. Null means all subtypes.
     * @param skipSubtypes if true, entitySubtypeGUIDs is treated as the list of subtypes to exclude from the search
     *                     results rather than the only subtypes to include.  Ignored if entitySubtypeGUIDs is null.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param fromEntityElement the starting element number of the entities to return.
     *                                This is used when retrieving elements
     *                                beyond the first page of results. Zero means start from the first element.
     * @param limitResultsByStatus By default, entities in all non-DELETED statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values except DELETED.
     * @param searchClassifications Optional list of entity classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the entity property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param pageSize the maximum number of result entities that can be returned on this request.  Zero means
     *                 unrestricted return results size.
     * @return a list of entities matching the supplied criteria; null means no matching entities in the metadata
     * collection.
     * @throws InvalidParameterException a parameter is invalid or null.
     * @throws TypeErrorException the type guid passed on the request is not known by the
     *                              metadata collection.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws PropertyErrorException the properties specified are not valid for any of the requested types of
     *                                  entity.
     * @throws PagingErrorException the paging/sequencing parameters are set up incorrectly.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public List<EntityDetail> findEntities(String                    userId,
                                           String                    entityTypeGUID,
                                           List<String>              entitySubtypeGUIDs,
                                           boolean                   skipSubtypes,
                                           SearchProperties searchProperties,
                                           int                       fromEntityElement,
                                           List<InstanceStatus>      limitResultsByStatus,
                                           SearchClassifications searchClassifications,
                                           Date                      asOfTime,
                                           String                    sequencingProperty,
                                           SequencingOrder           sequencingOrder,
                                           int                       pageSize) throws InvalidParameterException,
                                                                                      RepositoryErrorException,
                                                                                      TypeErrorException,
                                                                                      PropertyErrorException,
                                                                                      PagingErrorException,
                                                                                      UserNotAuthorizedException
    {
        /*
         * Validate parameters
         */
        super.findEntitiesParameterValidation(userId,
                                              entityTypeGUID,
                                              entitySubtypeGUIDs,
                                              searchProperties,
                                              fromEntityElement,
                                              limitResultsByStatus,
                                              searchClassifications,
                                              asOfTime,
                                              sequencingProperty,
                                              sequencingOrder,
                                              pageSize);

        /*
         * Perform operation
         */
        return repositoryStore.findEntities(entityTypeGUID, entitySubtypeGUIDs, skipSubtypes, searchProperties, fromEntityElement, limitResultsByStatus, searchClassifications, asOfTime, sequencingProperty, sequencingOrder, pageSize);
    }


    /**
     * Return a count of the entities that match the supplied criteria.  This has the same search semantics as
     * findEntities(), but issues an efficient database COUNT query rather than fetching every matching entity.
     *
     * @param userId unique identifier for requesting user.
     * @param entityTypeGUID String unique identifier for the entity type of interest (null means any entity type).
     * @param entitySubtypeGUIDs optional list of the unique identifiers (guids) for subtypes of the entityTypeGUID to
     *                           include in (or, if skipSubtypes is true, exclude from) the search results. Null means all subtypes.
     * @param skipSubtypes if true, entitySubtypeGUIDs is treated as the list of subtypes to exclude from the search
     *                     results rather than the only subtypes to include.  Ignored if entitySubtypeGUIDs is null.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param fromEntityElement not used - the count is not affected by paging.
     * @param limitResultsByStatus By default, entities in all non-DELETED statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values except DELETED.
     * @param searchClassifications Optional list of entity classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty not used - the count is not affected by sequencing.
     * @param sequencingOrder not used - the count is not affected by sequencing.
     * @param pageSize not used - the count is not affected by paging.
     * @return the number of entities matching the supplied criteria.
     * @throws InvalidParameterException a parameter is invalid or null.
     * @throws TypeErrorException the type guid passed on the request is not known by the
     *                              metadata collection.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws PropertyErrorException the properties specified are not valid for any of the requested types of
     *                                  entity.
     * @throws PagingErrorException the paging/sequencing parameters are set up incorrectly.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public long countEntities(String                    userId,
                              String                    entityTypeGUID,
                              List<String>              entitySubtypeGUIDs,
                              boolean                   skipSubtypes,
                              SearchProperties          searchProperties,
                              int                       fromEntityElement,
                              List<InstanceStatus>      limitResultsByStatus,
                              SearchClassifications     searchClassifications,
                              Date                      asOfTime,
                              String                    sequencingProperty,
                              SequencingOrder           sequencingOrder,
                              int                       pageSize) throws InvalidParameterException,
                                                                         RepositoryErrorException,
                                                                         TypeErrorException,
                                                                         PropertyErrorException,
                                                                         PagingErrorException,
                                                                         UserNotAuthorizedException
    {
        /*
         * Validate parameters
         */
        super.findEntitiesParameterValidation(userId,
                                              entityTypeGUID,
                                              entitySubtypeGUIDs,
                                              searchProperties,
                                              fromEntityElement,
                                              limitResultsByStatus,
                                              searchClassifications,
                                              asOfTime,
                                              sequencingProperty,
                                              sequencingOrder,
                                              pageSize);

        /*
         * Perform operation
         */
        return repositoryStore.countEntities(entityTypeGUID, entitySubtypeGUIDs, skipSubtypes, searchProperties, limitResultsByStatus, searchClassifications, asOfTime);
    }


    /**
     * Return a list of entities that have the requested type of classifications attached.
     *
     * @param userId unique identifier for requesting user.
     * @param entityTypeGUID unique identifier for the type of entity requested.  Null means any type of entity
     *                       (but could be slow so not recommended).
     * @param classificationName name of the classification, note a null is not valid.
     * @param matchClassificationProperties list of classification properties used to narrow the search (where any String
     *                                      property's value should be defined as a Java regular expression, even if it
     *                                      should be an exact match).
     * @param matchCriteria Enum defining how the match properties should be matched to the classifications in the repository.
     * @param fromEntityElement the starting element number of the entities to return.
     *                                This is used when retrieving elements
     *                                beyond the first page of results. Zero means start from the first element.
     * @param limitResultsByStatus By default, entities in all non-DELETED statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values except DELETED.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the entity property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param pageSize the maximum number of result entities that can be returned on this request.  Zero means
     *                 unrestricted return results size.
     * @return a list of entities matching the supplied criteria; null means no matching entities in the metadata
     * collection.
     * @throws InvalidParameterException a parameter is invalid or null.
     * @throws TypeErrorException the type guid passed on the request is not known by the
     *                              metadata collection.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws ClassificationErrorException the classification request is not known to the metadata collection.
     * @throws PropertyErrorException the properties specified are not valid for the requested type of
     *                                  classification.
     * @throws PagingErrorException the paging/sequencing parameters are set up incorrectly.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public  List<EntityDetail> findEntitiesByClassification(String                    userId,
                                                            String                    entityTypeGUID,
                                                            String                    classificationName,
                                                            InstanceProperties        matchClassificationProperties,
                                                            MatchCriteria             matchCriteria,
                                                            int                       fromEntityElement,
                                                            List<InstanceStatus>      limitResultsByStatus,
                                                            Date                      asOfTime,
                                                            String                    sequencingProperty,
                                                            SequencingOrder           sequencingOrder,
                                                            int                       pageSize) throws InvalidParameterException,
                                                                                                       TypeErrorException,
                                                                                                       RepositoryErrorException,
                                                                                                       ClassificationErrorException,
                                                                                                       PropertyErrorException,
                                                                                                       PagingErrorException,
                                                                                                       UserNotAuthorizedException
    {
        /*
         * Validate parameters
         */
        super.findEntitiesByClassificationParameterValidation(userId,
                                                              entityTypeGUID,
                                                              classificationName,
                                                              matchClassificationProperties,
                                                              matchCriteria,
                                                              fromEntityElement,
                                                              limitResultsByStatus,
                                                              asOfTime,
                                                              sequencingProperty,
                                                              sequencingOrder,
                                                              pageSize);

        /*
         * Perform operation
         */
        return repositoryStore.findEntitiesByClassification(entityTypeGUID, classificationName, matchClassificationProperties, matchCriteria, fromEntityElement, limitResultsByStatus, asOfTime, sequencingProperty, sequencingOrder, pageSize);
    }


    /**
     * Return a list of entities whose string based property values match the search criteria.
     *
     * @param userId                       unique identifier for requesting user.
     * @param entityTypeGUID               GUID of the type of entity to search for. Null means all types will
     *                                     be searched (could be slow so not recommended).
     * @param searchString                 String Java regular expression used to match against any of the String property values
     *                                     within entity instances of the specified type(s).
     *                                     This parameter must not be null.
     * @param startsWith true if the search should be for strings that start with the search string
     * @param endsWith true if the search should be for strings that end with the search string
     * @param ignoreCase true if the search should be case-insensitive
     * @param fromEntityElement            the starting element number of the entities to return.
     *                                     This is used when retrieving elements
     *                                     beyond the first page of results. Zero means start from the first element.
     * @param limitResultsByStatus         By default, entities in all non-DELETED statuses are returned.  However, it is possible
     *                                     to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                                     status values except DELETED.
     * @param limitResultsByClassification List of classifications that must be present on all returned entities.
     * @param asOfTime                     Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty           String name of the property that is to be used to sequence the results.
     *                                     Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder              Enum defining how the results should be ordered.
     * @param pageSize                     the maximum number of result entities that can be returned on this request.  Zero means
     *                                     unrestricted return results size.
     * @return a list of entities matching the supplied criteria - null means no matching entities in the metadata
     * collection.
     * @throws InvalidParameterException  a parameter is invalid or null.
     * @throws TypeErrorException         the type guid passed on the request is not known by the metadata collection.
     * @throws RepositoryErrorException   a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws PropertyErrorException     the sequencing property specified is not valid for any of the requested types of
     *                                    entity.
     * @throws PagingErrorException       the paging/sequencing parameters are set up incorrectly.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public  List<EntityDetail> findEntitiesByPropertyValue(String                userId,
                                                           String                entityTypeGUID,
                                                           String searchString,
                                                           boolean startsWith, boolean endsWith, boolean ignoreCase, int                   fromEntityElement,
                                                           List<InstanceStatus>  limitResultsByStatus,
                                                           List<String>          limitResultsByClassification,
                                                           Date                  asOfTime,
                                                           String                sequencingProperty,
                                                           SequencingOrder       sequencingOrder,
                                                           int                   pageSize) throws InvalidParameterException,
                                                                                                  TypeErrorException,
                                                                                                  RepositoryErrorException,
                                                                                                  PropertyErrorException,
                                                                                                  PagingErrorException,
                                                                                                  UserNotAuthorizedException
    {
        /*
         * Validate parameters
         */
        super.findEntitiesByPropertyValueParameterValidation(userId,
                                                             entityTypeGUID,
                                                             searchString,
                                                             fromEntityElement,
                                                             limitResultsByStatus,
                                                             limitResultsByClassification,
                                                             asOfTime,
                                                             sequencingProperty,
                                                             sequencingOrder,
                                                             pageSize);

        /*
         * Process operation
         */
        return repositoryStore.findEntitiesByPropertyValue(entityTypeGUID, searchString, startsWith, endsWith, ignoreCase, fromEntityElement, limitResultsByStatus, limitResultsByClassification, asOfTime, sequencingProperty, sequencingOrder, pageSize);
    }


    /**
     * Returns a relationship indicating if the relationship is stored in the metadata collection.
     * Notice that relationships in DELETED state are returned by this call.
     *
     * @param userId  unique identifier for requesting user.
     * @param guid  String unique identifier for the relationship.
     * @return relationship details if the relationship is found in the metadata collection; otherwise return null.
     * @throws InvalidParameterException the guid is null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public Relationship  isRelationshipKnown(String     userId,
                                             String     guid) throws InvalidParameterException,
                                                                     RepositoryErrorException,
                                                                     UserNotAuthorizedException
    {
        final String  methodName = "isRelationshipKnown";

        /*
         * Validate parameters
         */
        super.getInstanceParameterValidation(userId, guid, methodName);

        /*
         * Process operation
         */
        return repositoryStore.getRelationship(guid);
    }


    /**
     * Return a requested relationship.
     *
     * @param userId  unique identifier for requesting user.
     * @param guid  String unique identifier for the relationship.
     * @return a relationship structure.
     * @throws InvalidParameterException the guid is null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws RelationshipNotKnownException the metadata collection does not have a relationship with
     *                                         the requested GUID stored.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public Relationship getRelationship(String    userId,
                                        String    guid) throws InvalidParameterException,
                                                               RepositoryErrorException,
                                                               RelationshipNotKnownException,
                                                               UserNotAuthorizedException
    {
        final String  methodName = "getRelationship";

        /*
         * Validate parameters
         */
        super.getInstanceParameterValidation(userId, guid, methodName);

        /*
         * Process operation
         */
        Relationship  relationship = repositoryStore.getRelationship(guid);

        repositoryValidator.validateRelationshipFromStore(repositoryName, guid, relationship, methodName);
        repositoryValidator.validateRelationshipIsNotDeleted(repositoryName, relationship, methodName);

        return relationship;
    }


    /**
     * Return a historical version of a relationship.
     *
     * @param userId unique identifier for requesting user.
     * @param guid String unique identifier for the relationship.
     * @param asOfTime the time used to determine which version of the entity that is desired.
     * @return Relationship structure.
     * @throws InvalidParameterException the guid or date is null or data is for a future time
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                 the metadata collection is stored.
     * @throws RelationshipNotKnownException the requested entity instance is not known in the metadata collection
     *                                   at the time requested.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public  Relationship getRelationship(String    userId,
                                         String    guid,
                                         Date      asOfTime) throws InvalidParameterException,
                                                                    RepositoryErrorException,
                                                                    RelationshipNotKnownException,
                                                                    UserNotAuthorizedException
    {
        final String  methodName = "getRelationship";

        /*
         * Validate parameters
         */
        super.getInstanceParameterValidation(userId, guid, asOfTime, methodName);

        /*
         * Perform operation
         */
        Relationship  relationship = repositoryStore.getRelationship(guid, asOfTime);

        repositoryValidator.validateRelationshipFromStore(repositoryName, guid, relationship, methodName);

        /*
         * This call answers as if it were running at asOfTime - see the matching note on
         * getEntityDetail(userId, guid, asOfTime).  A relationship that had been deleted by then is reported as
         * not known; getRelationshipHistory() is the call that returns every version, deleted ones included.
         */
        repositoryValidator.validateRelationshipIsNotDeleted(repositoryName, relationship, methodName);

        return relationship;
    }


    /**
     * Return all historical versions of a relationship within the bounds of the provided timestamps. To retrieve all
     * historical versions of a relationship, set both the 'fromTime' and 'toTime' to null.
     *
     * @param userId unique identifier for requesting user.
     * @param guid String unique identifier for the entity.
     * @param fromTime the earliest point in time from which to retrieve historical versions of the entity (inclusive)
     * @param toTime the latest point in time from which to retrieve historical versions of the entity (exclusive)
     * @param startFromElement the starting element number of the historical versions to return. This is used when retrieving
     *                         versions beyond the first page of results. Zero means start from the first element.
     * @param pageSize the maximum number of result versions that can be returned on this request. Zero means unrestricted
     *                 return results size.
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @return {@code List<Relationship>} of each historical version of the relationship within the bounds, and in the order requested.
     * @throws InvalidParameterException the guid or date is null or fromTime is after the toTime
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                 the metadata collection is stored.
     * @throws RelationshipNotKnownException the requested relationship instance is not known in the metadata collection
     *                                       at the time requested.
     * @throws FunctionNotSupportedException the repository does not support history.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public List<Relationship> getRelationshipHistory(String                 userId,
                                                     String                 guid,
                                                     Date                   fromTime,
                                                     Date                   toTime,
                                                     int                    startFromElement,
                                                     int                    pageSize,
                                                     HistorySequencingOrder sequencingOrder) throws InvalidParameterException,
                                                                                                    RepositoryErrorException,
                                                                                                    RelationshipNotKnownException,
                                                                                                    FunctionNotSupportedException,
                                                                                                    UserNotAuthorizedException
    {
        final String  methodName = "getRelationshipHistory";

        this.getInstanceHistoryParameterValidation(userId, guid, fromTime, toTime, methodName);

        /*
         * Perform operation
         */
        boolean oldestFirst = (sequencingOrder == HistorySequencingOrder.FORWARDS);
        List<Relationship> relationshipHistory = repositoryStore.getRelationshipHistory(guid, fromTime, toTime, oldestFirst);

        if (relationshipHistory == null)
        {
            repositoryValidator.validateRelationshipFromStore(repositoryName, guid, null, methodName);
        }
        else
        {
            if (relationshipHistory.isEmpty())
            {
                return null;
            }

            if (startFromElement > relationshipHistory.size())
            {
                return null;
            }

            if ((pageSize == 0) || (pageSize >= relationshipHistory.size()))
            {
                return new ArrayList<>(relationshipHistory.subList(startFromElement, relationshipHistory.size()));
            }
            else
            {
                /*
                 * pageSize is a count, not an end index, so the window ends pageSize elements after
                 * the start - not at pageSize.  The two are only the same when startFromElement is 0;
                 * beyond the first page this returned the wrong versions, and threw
                 * IllegalArgumentException once startFromElement passed pageSize.
                 */
                return new ArrayList<>(relationshipHistory.subList(startFromElement,
                                                     Math.min(startFromElement + pageSize, relationshipHistory.size())));
            }
        }

        return  null;
    }


    /**
     * Return a list of relationships that match the requested conditions.  The results can be received as a series of
     * pages.
     *
     * @param userId unique identifier for requesting user.
     * @param relationshipTypeGUID unique identifier (guid) for the relationship's type.  Null means all types
     *                             (but may be slow so not recommended).
     * @param relationshipSubtypeGUIDs optional list of the unique identifiers (guids) for subtypes of the
     *                                 relationshipTypeGUID to include in (or, if skipSubtypes is true, exclude from) the search results.
     *                                 Null means all subtypes.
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
     * @param matchProperties Optional list of relationship property conditions to match.
     * @param fromRelationshipElement the starting element number of the entities to return.
     *                                This is used when retrieving elements
     *                                beyond the first page of results. Zero means start from the first element.
     * @param limitResultsByStatus By default, relationships in all non-DELETED statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values except DELETED.
     * @param asOfTime Requests a historical query of the relationships for the entity.  Null means return the
     *                 present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param pageSize the maximum number of result relationships that can be returned on this request.  Zero means
     *                 unrestricted return results size.
     * @return a list of relationships.  Null means no matching relationships.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws TypeErrorException the type guid passed on the request is not known by the
     *                              metadata collection.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws PropertyErrorException the properties specified are not valid for any of the requested types of
     *                                  relationships.
     * @throws PagingErrorException the paging/sequencing parameters are set up incorrectly.
     * @throws FunctionNotSupportedException the repository does not support one of the provided parameters.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public  List<Relationship> findRelationships(String                    userId,
                                                 String                    relationshipTypeGUID,
                                                 List<String>              relationshipSubtypeGUIDs,
                                                 boolean                   skipSubtypes,
                                                 List<String>              end1EntityGUIDs,
                                                 String                    end1EntityTypeGUID,
                                                 List<String>              end2EntityGUIDs,
                                                 String                    end2EntityTypeGUID,
                                                 EndMatchCriteria          endMatchCriteria,
                                                 SearchProperties          matchProperties,
                                                 int                       fromRelationshipElement,
                                                 List<InstanceStatus>      limitResultsByStatus,
                                                 Date                      asOfTime,
                                                 String                    sequencingProperty,
                                                 SequencingOrder           sequencingOrder,
                                                 int                       pageSize) throws InvalidParameterException,
                                                                                            TypeErrorException,
                                                                                            RepositoryErrorException,
                                                                                            PropertyErrorException,
                                                                                            PagingErrorException,
                                                                                            FunctionNotSupportedException,
                                                                                            UserNotAuthorizedException
    {
        /*
         * Validate parameters
         */
        super.findRelationshipsParameterValidation(userId,
                                                   relationshipTypeGUID,
                                                   relationshipSubtypeGUIDs,
                                                   end1EntityGUIDs,
                                                   end1EntityTypeGUID,
                                                   end2EntityGUIDs,
                                                   end2EntityTypeGUID,
                                                   endMatchCriteria,
                                                   matchProperties,
                                                   fromRelationshipElement,
                                                   limitResultsByStatus,
                                                   asOfTime,
                                                   sequencingProperty,
                                                   sequencingOrder,
                                                   pageSize);


        /*
         * Perform operation
         */
        return repositoryStore.findRelationships(relationshipTypeGUID, relationshipSubtypeGUIDs, skipSubtypes, end1EntityGUIDs, end1EntityTypeGUID, end2EntityGUIDs, end2EntityTypeGUID, endMatchCriteria, matchProperties, fromRelationshipElement, limitResultsByStatus, asOfTime, sequencingProperty, sequencingOrder, pageSize);
    }


    /**
     * Return a count of the relationships that match the requested conditions.  This has the same search semantics
     * as findRelationships(), but issues an efficient database COUNT query rather than fetching every matching
     * relationship.
     *
     * @param userId unique identifier for requesting user.
     * @param relationshipTypeGUID unique identifier (guid) for the relationship's type.  Null means all types
     *                             (but may be slow so not recommended).
     * @param relationshipSubtypeGUIDs optional list of the unique identifiers (guids) for subtypes of the
     *                                 relationshipTypeGUID to include in (or, if skipSubtypes is true, exclude from) the search results.
     *                                 Null means all subtypes.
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
     * @param matchProperties Optional list of relationship property conditions to match.
     * @param fromRelationshipElement not used - the count is not affected by paging.
     * @param limitResultsByStatus By default, relationships in all non-DELETED statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values except DELETED.
     * @param asOfTime Requests a historical query of the relationships for the entity.  Null means return the
     *                 present values.
     * @param sequencingProperty not used - the count is not affected by sequencing.
     * @param sequencingOrder not used - the count is not affected by sequencing.
     * @param pageSize not used - the count is not affected by paging.
     * @return the number of relationships matching the supplied criteria.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws TypeErrorException the type guid passed on the request is not known by the
     *                              metadata collection.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws PropertyErrorException the properties specified are not valid for any of the requested types of
     *                                  relationships.
     * @throws PagingErrorException the paging/sequencing parameters are set up incorrectly.
     * @throws FunctionNotSupportedException the repository does not support one of the provided parameters.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public  long countRelationships(String                    userId,
                                    String                    relationshipTypeGUID,
                                    List<String>              relationshipSubtypeGUIDs,
                                    boolean                   skipSubtypes,
                                    List<String>              end1EntityGUIDs,
                                    String                    end1EntityTypeGUID,
                                    List<String>              end2EntityGUIDs,
                                    String                    end2EntityTypeGUID,
                                    EndMatchCriteria          endMatchCriteria,
                                    SearchProperties          matchProperties,
                                    int                       fromRelationshipElement,
                                    List<InstanceStatus>      limitResultsByStatus,
                                    Date                      asOfTime,
                                    String                    sequencingProperty,
                                    SequencingOrder           sequencingOrder,
                                    int                       pageSize) throws InvalidParameterException,
                                                                               TypeErrorException,
                                                                               RepositoryErrorException,
                                                                               PropertyErrorException,
                                                                               PagingErrorException,
                                                                               FunctionNotSupportedException,
                                                                               UserNotAuthorizedException
    {
        /*
         * Validate parameters
         */
        super.findRelationshipsParameterValidation(userId,
                                                   relationshipTypeGUID,
                                                   relationshipSubtypeGUIDs,
                                                   end1EntityGUIDs,
                                                   end1EntityTypeGUID,
                                                   end2EntityGUIDs,
                                                   end2EntityTypeGUID,
                                                   endMatchCriteria,
                                                   matchProperties,
                                                   fromRelationshipElement,
                                                   limitResultsByStatus,
                                                   asOfTime,
                                                   sequencingProperty,
                                                   sequencingOrder,
                                                   pageSize);


        /*
         * Perform operation
         */
        return repositoryStore.countRelationships(relationshipTypeGUID, relationshipSubtypeGUIDs, skipSubtypes, end1EntityGUIDs, end1EntityTypeGUID, end2EntityGUIDs, end2EntityTypeGUID, endMatchCriteria, matchProperties, limitResultsByStatus, asOfTime);
    }


    /**
     * Return a list of relationships that match the requested properties by the matching criteria.   The results
     * can be received as a series of pages.
     *
     * @param userId unique identifier for requesting user.
     * @param relationshipTypeGUID unique identifier (guid) for the new relationship's type.  Null means all types
     *                             (but may be slow so not recommended).
     * @param matchProperties Optional list of relationship properties to match (where any String property's value should
     *                        be defined as a Java regular expression, even if it should be an exact match).
     * @param matchCriteria Enum defining how the properties should be matched to the relationships in the repository.
     * @param fromRelationshipElement the starting element number of the entities to return.
     *                                This is used when retrieving elements
     *                                beyond the first page of results. Zero means start from the first element.
     * @param limitResultsByStatus By default, relationships in all non-DELETED statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values except DELETED.
     * @param asOfTime Requests a historical query of the relationships for the entity.  Null means return the
     *                 present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param pageSize the maximum number of result relationships that can be returned on this request.  Zero means
     *                 unrestricted return results size.
     * @return a list of relationships.  Null means no matching relationships.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws TypeErrorException the type guid passed on the request is not known by the
     *                              metadata collection.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws PropertyErrorException the properties specified are not valid for any of the requested types of
     *                                  relationships.
     * @throws PagingErrorException the paging/sequencing parameters are set up incorrectly.
     * @throws FunctionNotSupportedException the repository does not support one of the provided parameters.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public  List<Relationship> findRelationshipsByProperty(String                    userId,
                                                           String                    relationshipTypeGUID,
                                                           InstanceProperties        matchProperties,
                                                           MatchCriteria             matchCriteria,
                                                           int                       fromRelationshipElement,
                                                           List<InstanceStatus>      limitResultsByStatus,
                                                           Date                      asOfTime,
                                                           String                    sequencingProperty,
                                                           SequencingOrder           sequencingOrder,
                                                           int                       pageSize) throws InvalidParameterException,
                                                                                                      TypeErrorException,
                                                                                                      RepositoryErrorException,
                                                                                                      PropertyErrorException,
                                                                                                      PagingErrorException,
                                                                                                      FunctionNotSupportedException,
                                                                                                      UserNotAuthorizedException
    {
        /*
         * Validate parameters
         */
        super.findRelationshipsByPropertyParameterValidation(userId,
                                                             relationshipTypeGUID,
                                                             matchProperties,
                                                             matchCriteria,
                                                             fromRelationshipElement,
                                                             limitResultsByStatus,
                                                             asOfTime,
                                                             sequencingProperty,
                                                             sequencingOrder,
                                                             pageSize);
        

        /*
         * Perform operation
         */
        return repositoryStore.findRelationshipsByProperty(relationshipTypeGUID, matchProperties, matchCriteria, fromRelationshipElement, limitResultsByStatus, asOfTime, sequencingProperty, sequencingOrder, pageSize);
    }


    /**
     * Return a list of relationships whose string based property values match the search criteria.
     *
     * @param userId                  unique identifier for requesting user.
     * @param relationshipTypeGUID    GUID of the type of entity to search for. Null means all types will
     *                                be searched (could be slow so not recommended).
     * @param searchString            String Java regular expression used to match against any of the String property values
     *                                within the relationship instances of the specified type(s).
     *                                This parameter must not be null.
     * @param startsWith true if the search should be for strings that start with the search string
     * @param endsWith true if the search should be for strings that end with the search string
     * @param ignoreCase true if the search should be case-insensitive
     * @param fromRelationshipElement Element number of the results to skip to when building the results list
     *                                to return.  Zero means begin at the start of the results.  This is used
     *                                to retrieve the results over a number of pages.
     * @param limitResultsByStatus    By default, relationships in all non-DELETED statuses are returned.  However, it is possible
     *                                to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                                status values except DELETED.
     * @param asOfTime                Requests a historical query of the relationships for the entity.  Null means return the
     *                                present values.
     * @param sequencingProperty      String name of the property that is to be used to sequence the results.
     *                                Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder         Enum defining how the results should be ordered.
     * @param pageSize                the maximum number of result relationships that can be returned on this request.  Zero means
     *                                unrestricted return results size.
     * @return a list of relationships.  Null means no matching relationships.
     * @throws InvalidParameterException  one of the parameters is invalid or null.
     * @throws TypeErrorException         the type guid passed on the request is not known by the metadata collection.
     * @throws RepositoryErrorException   a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws PropertyErrorException     a problem with one of the other parameters.
     * @throws PagingErrorException       the paging/sequencing parameters are set up incorrectly.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public  List<Relationship> findRelationshipsByPropertyValue(String                    userId,
                                                                String                    relationshipTypeGUID,
                                                                String searchString,
                                                                boolean startsWith, boolean endsWith, boolean ignoreCase, int                       fromRelationshipElement,
                                                                List<InstanceStatus>      limitResultsByStatus,
                                                                Date                      asOfTime,
                                                                String                    sequencingProperty,
                                                                SequencingOrder           sequencingOrder,
                                                                int                       pageSize) throws InvalidParameterException,
                                                                                                           TypeErrorException,
                                                                                                           RepositoryErrorException,
                                                                                                           PropertyErrorException,
                                                                                                           PagingErrorException,
                                                                                                           UserNotAuthorizedException
    {
        /*
         * Validate parameters
         */
        super.findRelationshipsByPropertyValueParameterValidation(userId,
                                                                  relationshipTypeGUID,
                                                                  searchString,
                                                                  fromRelationshipElement,
                                                                  limitResultsByStatus,
                                                                  asOfTime,
                                                                  sequencingProperty,
                                                                  sequencingOrder,
                                                                  pageSize);

        /*
         * Perform operation
         */
        return repositoryStore.findRelationshipsByPropertyValue(relationshipTypeGUID, searchString, startsWith, endsWith, ignoreCase, fromRelationshipElement, limitResultsByStatus, asOfTime, sequencingProperty, sequencingOrder, pageSize);
    }



    /* ======================================================
     * Group 4: Maintaining entity and relationship instances
     */

    /**
     * Create a new entity and put it in the requested state.  The new entity is returned.
     *
     * @param userId unique identifier for requesting user.
     * @param entityTypeGUID unique identifier (guid) for the new entity's type.
     * @param initialProperties initial list of properties for the new entity - null means no properties.
     * @param initialClassifications initial list of classifications for the new entity - null means no classifications.
     * @param initialStatus initial status - typically DRAFT, PREPARED or ACTIVE.
     * @return EntityDetail showing the new header plus the requested properties and classifications.  The entity will
     * not have any relationships at this stage.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws TypeErrorException the requested type is not known, or not supported in the metadata repository
     *                              hosting the metadata collection.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                  characteristics in the TypeDef for this entity's type.
     * @throws ClassificationErrorException one or more of the requested classifications are either not known or
     *                                           not defined for this entity type.
     * @throws StatusNotSupportedException the metadata repository hosting the metadata collection does not support
     *                                       the requested status.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public EntityDetail addEntity(String                     userId,
                                  String                     entityTypeGUID,
                                  InstanceProperties         initialProperties,
                                  List<Classification>       initialClassifications,
                                  InstanceStatus             initialStatus) throws InvalidParameterException,
                                                                                   RepositoryErrorException,
                                                                                   TypeErrorException,
                                                                                   PropertyErrorException,
                                                                                   ClassificationErrorException,
                                                                                   StatusNotSupportedException,
                                                                                   UserNotAuthorizedException,
                                                                                   FunctionNotSupportedException
    {
        final String methodName = "addEntity";

        /*
         * Validate parameters
         */
        TypeDef typeDef = super.addEntityParameterValidation(userId,
                                                             entityTypeGUID,
                                                             initialProperties,
                                                             initialClassifications,
                                                             initialStatus,
                                                             methodName);

        /*
         * Validation complete - ok to create new instance
         */
        EntityDetail   newEntity = repositoryHelper.getNewEntity(repositoryName,
                                                                 metadataCollectionId,
                                                                 metadataCollectionName,
                                                                 metadataCollectionId,
                                                                 metadataCollectionName,
                                                                 InstanceProvenanceType.LOCAL_COHORT,
                                                                 null,
                                                                 userId,
                                                                 typeDef.getName(),
                                                                 initialProperties,
                                                                 initialClassifications);
        /*
         * If an initial status is supplied then override the default value.
         */
        if (initialStatus != null)
        {
            newEntity.setStatus(initialStatus);
        }

        return repositoryStore.addEntityToStore(newEntity);
    }


    /**
     * Save a new entity that is sourced from an external technology.  The external
     * technology is identified by a GUID and a name.  These can be recorded in a
     * Software Server Capability (guid and qualifiedName respectively).
     * The new entity is assigned a new GUID and put
     * in the requested state.  The new entity is returned.
     *
     * @param userId unique identifier for requesting user.
     * @param entityTypeGUID unique identifier (guid) for the new entity's type.
     * @param externalSourceGUID unique identifier (guid) for the external source.
     * @param externalSourceName unique name for the external source.
     * @param initialProperties initial list of properties for the new entity; null means no properties.
     * @param initialClassifications initial list of classifications for the new entity null means no classifications.
     * @param initialStatus initial status typically DRAFT, PREPARED or ACTIVE.
     * @return EntityDetail showing the new header plus the requested properties and classifications.  The entity will
     * not have any relationships at this stage.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws TypeErrorException the requested type is not known, or not supported in the metadata repository
     *                              hosting the metadata collection.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                  characteristics in the TypeDef for this entity's type.
     * @throws ClassificationErrorException one or more of the requested classifications are either not known or
     *                                           not defined for this entity type.
     * @throws StatusNotSupportedException the metadata repository hosting the metadata collection does not support
     *                                       the requested status.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public EntityDetail addExternalEntity(String                userId,
                                          String                entityTypeGUID,
                                          String                externalSourceGUID,
                                          String                externalSourceName,
                                          InstanceProperties    initialProperties,
                                          List<Classification>  initialClassifications,
                                          InstanceStatus        initialStatus) throws InvalidParameterException,
                                                                                      RepositoryErrorException,
                                                                                      TypeErrorException,
                                                                                      PropertyErrorException,
                                                                                      ClassificationErrorException,
                                                                                      StatusNotSupportedException,
                                                                                      UserNotAuthorizedException,
                                                                                      FunctionNotSupportedException
    {
        final String  methodName = "addExternalEntity";

        TypeDef typeDef = super.addExternalEntityParameterValidation(userId,
                                                                     entityTypeGUID,
                                                                     externalSourceGUID,
                                                                     initialProperties,
                                                                     initialClassifications,
                                                                     initialStatus,
                                                                     methodName);

        /*
         * Validation complete - ok to create new instance
         */
        EntityDetail   newEntity = repositoryHelper.getNewEntity(repositoryName,
                                                                 metadataCollectionId,
                                                                 metadataCollectionName,
                                                                 externalSourceGUID,
                                                                 externalSourceName,
                                                                 InstanceProvenanceType.EXTERNAL_SOURCE,
                                                                 metadataCollectionId,
                                                                 userId,
                                                                 typeDef.getName(),
                                                                 initialProperties,
                                                                 initialClassifications);

        /*
         * If an initial status is supplied then override the default value.
         */
        if (initialStatus != null)
        {
            newEntity.setStatus(initialStatus);
        }

        return repositoryStore.addEntityToStore(newEntity);
    }


    /**
     * Create an entity proxy in the metadata collection.  This is used to store relationships that span metadata
     * repositories.
     *
     * @param userId unique identifier for requesting user.
     * @param entityProxy details of entity to add.
     * @throws InvalidParameterException the entity proxy is null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public void addEntityProxy(String       userId,
                               EntityProxy  entityProxy) throws InvalidParameterException,
                                                                RepositoryErrorException,
                                                                UserNotAuthorizedException,
                                                                FunctionNotSupportedException
    {
        /*
         * Validate parameters
         */
        super.addEntityProxyParameterValidation(userId, entityProxy);

        /*
         * Validation complete
         */
        repositoryStore.addEntityProxyToStore(entityProxy);
    }


    /**
     * Update selected properties in an entity.
     *
     * @param userId unique identifier for requesting user.
     * @param entityGUID String unique identifier (guid) for the entity.
     * @param properties a list of properties to change.
     * @return EntityDetail showing the resulting entity header, properties and classifications.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                characteristics in the TypeDef for this entity's type
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public EntityDetail updateEntityProperties(String               userId,
                                               String               entityGUID,
                                               InstanceProperties   properties) throws InvalidParameterException,
                                                                                       RepositoryErrorException,
                                                                                       EntityNotKnownException,
                                                                                       PropertyErrorException,
                                                                                       UserNotAuthorizedException,
                                                                                       FunctionNotSupportedException
    {
        final String  methodName = "updateEntityProperties";
        final String  propertiesParameterName  = "properties";

        /*
         * Validate parameters
         */
        this.updateInstancePropertiesPropertyValidation(userId, entityGUID, properties, methodName);

        /*
         * Locate entity
         */
        try
        {
            EntityDetail entity = repositoryStore.getEntity(entityGUID);

            repositoryValidator.validateEntityFromStore(repositoryName, entityGUID, entity, methodName);
            repositoryValidator.validateEntityIsNotDeleted(repositoryName, entity, methodName);

            repositoryValidator.validateEntityCanBeUpdated(repositoryName, metadataCollectionId, entity, methodName);

            repositoryValidator.validateInstanceType(repositoryName, entity);

            TypeDef typeDef = super.getTypeDefForInstance(entity, methodName);

            repositoryValidator.validateNewPropertiesForType(repositoryName,
                                                             propertiesParameterName,
                                                             typeDef,
                                                             properties,
                                                             methodName);

            /*
             * Validation complete - ok to make changes
             */
            EntityDetail updatedEntity = new EntityDetail(entity);

            updatedEntity.setProperties(properties);

            updatedEntity = repositoryHelper.incrementVersion(userId, entity, updatedEntity);

            return repositoryStore.addEntityToStore(updatedEntity);
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            super.reportEntityNotKnown(entityGUID, methodName, proxyOnlyException);
        }

        // unreachable
        return null;
    }


    /**
     * Undo the last update to an entity and return the previous content.
     *
     * @param userId unique identifier for requesting user.
     * @param entityGUID String unique identifier (guid) for the entity.
     * @return EntityDetail showing the resulting entity header, properties and classifications.
     * @throws InvalidParameterException the guid is null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     */
    @Override
    public EntityDetail undoEntityUpdate(String  userId,
                                         String  entityGUID) throws InvalidParameterException,
                                                                    RepositoryErrorException,
                                                                    EntityNotKnownException,
                                                                    UserNotAuthorizedException,
                                                                    FunctionNotSupportedException
    {
        final String  methodName = "undoEntityUpdate";
        final String  parameterName = "entityGUID";

        /*
         * Validate parameters
         */
        super.manageInstanceParameterValidation(userId, entityGUID, parameterName, methodName);

        /*
         * Validation complete - ok to restore entity
         */
        try
        {
            EntityDetail currentEntity  = repositoryStore.getEntity(entityGUID);
            EntityDetail restoredEntity = repositoryStore.retrievePreviousVersionOfEntity(currentEntity);

            if (restoredEntity != null)
            {
                restoredEntity = repositoryHelper.incrementVersion(userId, currentEntity, restoredEntity);

                repositoryValidator.validateEntityFromStore(repositoryName, entityGUID, restoredEntity, methodName);
                repositoryValidator.validateEntityIsNotDeleted(repositoryName, restoredEntity, methodName);

                return repositoryStore.addEntityToStore(restoredEntity);
            }
            else
            {
                return null;
            }
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            super.reportEntityNotKnown(entityGUID, methodName, proxyOnlyException);
        }

        // unreachable
        return null;
    }


    /**
     * Delete an entity.  The entity is soft-deleted.  This means it is still in the graph, but it is no longer returned
     * on queries.  All homed relationships to the entity are also soft-deleted and will no longer be usable, while any
     * reference copy relationships to the entity will be purged (and will no longer be accessible in this repository).
     * To completely eliminate the entity from the graph requires a call to the purgeEntity() method after the delete() call.
     * The restoreEntity() method will switch an entity back to Active status to restore the entity to normal use; however,
     * this will not restore any of the relationships that were soft-deleted as part of the original deleteEntity() call.
     *
     * @param userId unique identifier for requesting user.
     * @param typeDefGUID unique identifier of the type of the entity to delete.
     * @param typeDefName unique name of the type of the entity to delete.
     * @param obsoleteEntityGUID String unique identifier (guid) for the entity.
     * @return deleted entity
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public EntityDetail   deleteEntity(String    userId,
                                       String    typeDefGUID,
                                       String    typeDefName,
                                       String    obsoleteEntityGUID) throws InvalidParameterException,
                                                                            RepositoryErrorException,
                                                                            EntityNotKnownException,
                                                                            UserNotAuthorizedException,
                                                                            FunctionNotSupportedException
    {
        final String methodName    = "deleteEntity";
        final String parameterName = "obsoleteEntityGUID";

        /*
         * Validate parameters
         */
        super.manageInstanceParameterValidation(userId, typeDefGUID, typeDefName, obsoleteEntityGUID, parameterName, methodName);

        /*
         * Locate Entity
         */
        try
        {
            EntityDetail entity = repositoryStore.getEntity(obsoleteEntityGUID);


            repositoryValidator.validateEntityFromStore(repositoryName, obsoleteEntityGUID, entity, methodName);

            repositoryValidator.validateTypeForInstanceDelete(repositoryName,
                                                              typeDefGUID,
                                                              typeDefName,
                                                              entity,
                                                              methodName);

            repositoryValidator.validateInstanceStatusForDelete(repositoryName, entity, methodName);

            /*
             * Locate/delete relationships for entity
             */
            try
            {
                List<Relationship> relationships = this.getRelationshipsForEntity(userId,
                                                                                  obsoleteEntityGUID,
                                                                                  null,
                                                                                  0,
                                                                                  null,
                                                                                  null,
                                                                                  null,
                                                                                  null,
                                                                                  10000);


                if (relationships != null)
                {
                    for (Relationship relationship : relationships)
                    {
                        if (relationship != null)
                        {
                            InstanceType type = relationship.getType();
                            if (type != null)
                            {
                                if ((metadataCollectionId.equals(relationship.getMetadataCollectionId())) ||
                                        (metadataCollectionId.equals(relationship.getReplicatedBy())))
                                {
                                    this.deleteRelationship(userId,
                                                            type.getTypeDefGUID(),
                                                            type.getTypeDefName(),
                                                            relationship.getGUID());
                                }
                                else
                                {
                                    repositoryStore.purgeRelationshipFromStore(relationship.getGUID());
                                }
                            }
                        }
                    }
                }
            }
            catch (Exception error)
            {
                // nothing to do - keep going
            }


            /*
             * The deleteEntity() call is a soft-delete that updates the status DELETED.
             */
            EntityDetail updatedEntity = new EntityDetail(entity);

            updatedEntity.setStatusOnDelete(entity.getStatus());
            updatedEntity.setStatus(InstanceStatus.DELETED);

            updatedEntity = repositoryHelper.incrementVersion(userId, entity, updatedEntity);

            return repositoryStore.addEntityToStore(updatedEntity);
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            super.reportEntityNotKnown(obsoleteEntityGUID, methodName, proxyOnlyException);
        }

        // unreachable
        return null;
    }


    /**
     * Permanently removes a deleted entity from the metadata collection. All relationships to the entity -- both homed
     * and reference copies -- will also be purged to maintain referential integrity within the repository. This request
     * can not be undone.
     *
     * @param userId unique identifier for requesting user.
     * @param typeDefGUID unique identifier of the type of the entity to purge.
     * @param typeDefName unique name of the type of the entity to purge.
     * @param deletedEntityGUID String unique identifier (guid) for the entity.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection
     * @throws EntityNotDeletedException the entity is not in DELETED status and so can not be purged
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public void purgeEntity(String    userId,
                            String    typeDefGUID,
                            String    typeDefName,
                            String    deletedEntityGUID) throws InvalidParameterException,
                                                                RepositoryErrorException,
                                                                EntityNotKnownException,
                                                                EntityNotDeletedException,
                                                                UserNotAuthorizedException,
                                                                FunctionNotSupportedException
    {
        final String methodName    = "purgeEntity";
        final String parameterName = "deletedEntityGUID";

        /*
         * Validate parameters
         */
        this.manageInstanceParameterValidation(userId, typeDefGUID, typeDefName, deletedEntityGUID, parameterName, methodName);

        /*
         * Locate entity
         */
        try
        {
            EntityDetail entity = repositoryStore.getEntity(deletedEntityGUID);

            repositoryValidator.validateEntityFromStore(repositoryName, deletedEntityGUID, entity, methodName);

            repositoryValidator.validateTypeForInstanceDelete(repositoryName,
                                                              typeDefGUID,
                                                              typeDefName,
                                                              entity,
                                                              methodName);

            repositoryValidator.validateEntityIsDeleted(repositoryName, entity, methodName);

            repositoryStore.purgeEntityFromStore(deletedEntityGUID);
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            super.reportEntityNotKnown(deletedEntityGUID, methodName, proxyOnlyException);
        }
    }


    /**
     * Restore the requested entity to the state it was before it was deleted.
     *
     * @param userId unique identifier for requesting user.
     * @param deletedEntityGUID String unique identifier (guid) for the entity.
     * @return EntityDetail showing the restored entity header, properties and classifications.
     * @throws InvalidParameterException the guid is null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     * the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection
     * @throws EntityNotDeletedException the entity is currently not in DELETED status and so it can not be restored
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public EntityDetail restoreEntity(String    userId,
                                      String    deletedEntityGUID) throws InvalidParameterException,
                                                                          RepositoryErrorException,
                                                                          EntityNotKnownException,
                                                                          EntityNotDeletedException,
                                                                          UserNotAuthorizedException,
                                                                          FunctionNotSupportedException
    {
        final String  methodName              = "restoreEntity";
        final String  parameterName           = "deletedEntityGUID";

        /*
         * Validate parameters
         */
        super.manageInstanceParameterValidation(userId, deletedEntityGUID, parameterName, methodName);

        /*
         * Locate entity
         */
        try
        {
            EntityDetail entity = repositoryStore.getEntity(deletedEntityGUID);

            repositoryValidator.validateEntityFromStore(repositoryName, deletedEntityGUID, entity, methodName);
            repositoryValidator.validateEntityIsDeleted(repositoryName, entity, methodName);

            /*
             * Validation is complete.  It is ok to restore the entity.
             */

            EntityDetail restoredEntity = new EntityDetail(entity);

            restoredEntity.setStatus(entity.getStatusOnDelete());
            restoredEntity.setStatusOnDelete(null);

            restoredEntity = repositoryHelper.incrementVersion(userId, entity, restoredEntity);

            return repositoryStore.addEntityToStore(restoredEntity);
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            super.reportEntityNotKnown(deletedEntityGUID, methodName, proxyOnlyException);
        }

        // unreachable
        return null;
    }


    /**
     * Add the requested classification to a specific entity.
     *
     * @param userId unique identifier for requesting user.
     * @param entityGUID String unique identifier (guid) for the entity.
     * @param classificationName String name for the classification.
     * @param classificationProperties list of properties to set in the classification.
     * @return EntityDetail showing the resulting entity header, properties and classifications.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection
     * @throws ClassificationErrorException the requested classification is either not known or not valid
     *                                         for the entity.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                characteristics in the TypeDef for this classification type
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public EntityDetail classifyEntity(String               userId,
                                       String               entityGUID,
                                       String               classificationName,
                                       InstanceProperties   classificationProperties) throws InvalidParameterException,
                                                                                             RepositoryErrorException,
                                                                                             EntityNotKnownException,
                                                                                             ClassificationErrorException,
                                                                                             PropertyErrorException,
                                                                                             UserNotAuthorizedException,
                                                                                             FunctionNotSupportedException
    {
        final String  methodName                  = "classifyEntity";
        final String  entityGUIDParameterName     = "entityGUID";
        final String  classificationParameterName = "classificationName";
        final String  propertiesParameterName     = "classificationProperties";

        /*
         * Validate parameters
         */
        this.validateRepositoryConnector(methodName);
        parentConnector.validateRepositoryIsActive(methodName);

        repositoryValidator.validateUserId(repositoryName, userId, methodName);
        repositoryValidator.validateGUID(repositoryName, entityGUIDParameterName, entityGUID, methodName);

        /*
         * Locate entity
         */
        try
        {
            EntityDetail entity = repositoryStore.getEntity(entityGUID);

            repositoryValidator.validateEntityFromStore(repositoryName, entityGUID, entity, methodName);
            repositoryValidator.validateEntityIsNotDeleted(repositoryName, entity, methodName);

            repositoryValidator.validateInstanceType(repositoryName, entity);

            InstanceType entityType = entity.getType();

            repositoryValidator.validateClassification(repositoryName,
                                                       classificationParameterName,
                                                       classificationName,
                                                       entityType.getTypeDefName(),
                                                       methodName);

            Classification newClassification;
            try
            {
                repositoryValidator.validateClassificationProperties(repositoryName,
                                                                     classificationName,
                                                                     propertiesParameterName,
                                                                     classificationProperties,
                                                                     methodName);

                /*
                 * Validation complete - build the new classification
                 */
                newClassification = repositoryHelper.getNewClassification(repositoryName,
                                                                          metadataCollectionId,
                                                                          InstanceProvenanceType.LOCAL_COHORT,
                                                                          userId,
                                                                          classificationName,
                                                                          entityType.getTypeDefName(),
                                                                          ClassificationOrigin.ASSIGNED,
                                                                          null,
                                                                          classificationProperties);
            }
            catch (PropertyErrorException error)
            {
                throw error;
            }
            catch (Exception error)
            {
                throw new ClassificationErrorException(OMRSErrorCode.INVALID_CLASSIFICATION_FOR_ENTITY.getMessageDefinition(repositoryName,
                                                                                                                            classificationName,
                                                                                                                            entityType.getTypeDefName()),
                                                       this.getClass().getName(),
                                                       methodName);
            }

            /*
             * Validation complete - ok to update entity
             */
            repositoryStore.saveClassification(entityGUID, newClassification);

            return repositoryHelper.addClassificationToEntity(repositoryName,
                                                              entity,
                                                              newClassification,
                                                              methodName);
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            super.reportEntityNotKnown(entityGUID, methodName, proxyOnlyException);
        }

        // unreachable
        return null;
    }


    /**
     * Add the requested classification to a specific entity.
     *
     * @param userId unique identifier for requesting user.
     * @param entityProxy identifier (proxy) for the entity.
     * @param classificationName String name for the classification.
     * @param classificationProperties list of properties to set in the classification.
     * @return Classification showing the resulting entity header, properties and classifications.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection
     * @throws ClassificationErrorException the requested classification is either not known or not valid
     *                                         for the entity.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                characteristics in the TypeDef for this classification type
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public Classification classifyEntity(String               userId,
                                         EntityProxy          entityProxy,
                                         String               classificationName,
                                         InstanceProperties   classificationProperties) throws InvalidParameterException,
                                                                                               RepositoryErrorException,
                                                                                               EntityNotKnownException,
                                                                                               ClassificationErrorException,
                                                                                               PropertyErrorException,
                                                                                               UserNotAuthorizedException,
                                                                                               FunctionNotSupportedException
    {
        final String  methodName                  = "classifyEntity (EntityProxy)";
        final String  entityGUIDParameterName     = "entityGUID";
        final String  classificationParameterName = "classificationName";
        final String  propertiesParameterName     = "classificationProperties";

        /*
         * Validate parameters
         */
        String entityGUID = entityProxy.getGUID();
        this.validateRepositoryConnector(methodName);
        parentConnector.validateRepositoryIsActive(methodName);

        repositoryValidator.validateUserId(repositoryName, userId, methodName);
        repositoryValidator.validateGUID(repositoryName, entityGUIDParameterName, entityGUID, methodName);

        /*
         * Locate entity
         */
        try
        {
            EntitySummary entity = repositoryStore.getEntity(entityGUID, null);
            if (entity == null)
            {
                repositoryStore.addEntityProxyToStore(entityProxy);
                entity = repositoryStore.getEntityProxy(entityGUID, null);
            }

            repositoryValidator.validateEntityFromStore(repositoryName, entityGUID, entity, methodName);
            repositoryValidator.validateEntityIsNotDeleted(repositoryName, entity, methodName);

            repositoryValidator.validateInstanceType(repositoryName, entity);

            InstanceType entityType = entity.getType();

            repositoryValidator.validateClassification(repositoryName,
                                                       classificationParameterName,
                                                       classificationName,
                                                       entityType.getTypeDefName(),
                                                       methodName);

            Classification newClassification;
            try
            {
                repositoryValidator.validateClassificationProperties(repositoryName,
                                                                     classificationName,
                                                                     propertiesParameterName,
                                                                     classificationProperties,
                                                                     methodName);

                /*
                 * Validation complete - build the new classification
                 */
                newClassification = repositoryHelper.getNewClassification(repositoryName,
                                                                          metadataCollectionId,
                                                                          InstanceProvenanceType.LOCAL_COHORT,
                                                                          userId,
                                                                          classificationName,
                                                                          entityType.getTypeDefName(),
                                                                          ClassificationOrigin.ASSIGNED,
                                                                          null,
                                                                          classificationProperties);
            }
            catch (PropertyErrorException error)
            {
                throw error;
            }
            catch (Exception error)
            {
                throw new ClassificationErrorException(OMRSErrorCode.INVALID_CLASSIFICATION_FOR_ENTITY.getMessageDefinition(repositoryName,
                                                                                                                            classificationName,
                                                                                                                            entityType.getTypeDefName()),
                                                       this.getClass().getName(),
                                                       methodName);
            }

            /*
             * Validation complete - ok to update entity
             */
            repositoryStore.saveClassification(entityGUID, newClassification);

            return newClassification;
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            super.reportEntityNotKnown(entityGUID, methodName, proxyOnlyException);
        }

        // unreachable
        return null;
    }


    /**
     * Add the requested classification to a specific entity.
     *
     * @param userId unique identifier for requesting user.
     * @param entityGUID String unique identifier (guid) for the entity.
     * @param classificationName String name for the classification.
     * @param externalSourceGUID unique identifier (guid) for the external source.
     * @param externalSourceName unique name for the external source.
     * @param classificationOrigin source of the classification
     * @param classificationOriginGUID if the classification is propagated, this is the unique identifier of the entity where
     * @param classificationProperties list of properties to set in the classification.
     * @return EntitySummary showing the resulting entity header and classifications.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection
     * @throws ClassificationErrorException the requested classification is either not known or not valid
     *                                         for the entity.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                characteristics in the TypeDef for this classification type
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     */
    @Override
    public   EntityDetail classifyEntity(String               userId,
                                         String               entityGUID,
                                         String               classificationName,
                                         String               externalSourceGUID,
                                         String               externalSourceName,
                                         ClassificationOrigin classificationOrigin,
                                         String               classificationOriginGUID,
                                         InstanceProperties   classificationProperties) throws InvalidParameterException,
                                                                                               RepositoryErrorException,
                                                                                               EntityNotKnownException,
                                                                                               ClassificationErrorException,
                                                                                               PropertyErrorException,
                                                                                               UserNotAuthorizedException,
                                                                                               FunctionNotSupportedException
    {
        final String  methodName = "classifyEntity (detailed)";
        final String  entityGUIDParameterName     = "entityGUID";
        final String  classificationParameterName = "classificationName";
        final String  propertiesParameterName     = "classificationProperties";

        /*
         * Validate parameters
         */
        this.validateRepositoryConnector(methodName);
        parentConnector.validateRepositoryIsActive(methodName);

        repositoryValidator.validateUserId(repositoryName, userId, methodName);
        repositoryValidator.validateGUID(repositoryName, entityGUIDParameterName, entityGUID, methodName);

        /*
         * Locate entity
         */
        try
        {
            EntityDetail entity = repositoryStore.getEntity(entityGUID);

            repositoryValidator.validateEntityFromStore(repositoryName, entityGUID, entity, methodName);
            repositoryValidator.validateEntityIsNotDeleted(repositoryName, entity, methodName);

            repositoryValidator.validateInstanceType(repositoryName, entity);

            InstanceType entityType = entity.getType();

            repositoryValidator.validateClassification(repositoryName,
                                                       classificationParameterName,
                                                       classificationName,
                                                       entityType.getTypeDefName(),
                                                       methodName);

            Classification newClassification;
            try
            {
                repositoryValidator.validateClassificationProperties(repositoryName,
                                                                     classificationName,
                                                                     propertiesParameterName,
                                                                     classificationProperties,
                                                                     methodName);

                /*
                 * Validation complete - build the new classification
                 */
                if (externalSourceGUID == null)
                {
                    newClassification = repositoryHelper.getNewClassification(repositoryName,
                                                                              metadataCollectionId,
                                                                              InstanceProvenanceType.LOCAL_COHORT,
                                                                              userId,
                                                                              classificationName,
                                                                              entityType.getTypeDefName(),
                                                                              classificationOrigin,
                                                                              classificationOriginGUID,
                                                                              classificationProperties);
                }
                else
                {
                    newClassification = repositoryHelper.getNewClassification(repositoryName,
                                                                              externalSourceGUID,
                                                                              externalSourceName,
                                                                              InstanceProvenanceType.EXTERNAL_SOURCE,
                                                                              userId,
                                                                              classificationName,
                                                                              entityType.getTypeDefName(),
                                                                              classificationOrigin,
                                                                              classificationOriginGUID,
                                                                              classificationProperties);
                    newClassification.setMetadataCollectionName(externalSourceName);
                    newClassification.setReplicatedBy(metadataCollectionId);
                }
            }
            catch (PropertyErrorException error)
            {
                throw error;
            }
            catch (Exception error)
            {
                throw new ClassificationErrorException(OMRSErrorCode.INVALID_CLASSIFICATION_FOR_ENTITY.getMessageDefinition(repositoryName,
                                                                                                                            classificationName,
                                                                                                                            entityType.getTypeDefName()),
                                                       this.getClass().getName(),
                                                       methodName);
            }

            repositoryStore.saveClassification(entityGUID, newClassification);

            return repositoryHelper.addClassificationToEntity(repositoryName,
                                                              entity,
                                                              newClassification,
                                                              methodName);
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            super.reportEntityNotKnown(entityGUID, methodName, proxyOnlyException);
        }

        // unreachable
        return null;
    }


    /**
     * Add the requested classification to a specific entity.
     *
     * @param userId unique identifier for requesting user.
     * @param entityProxy identifier (proxy) for the entity.
     * @param classificationName String name for the classification.
     * @param externalSourceGUID unique identifier (guid) for the external source.
     * @param externalSourceName unique name for the external source.
     * @param classificationOrigin source of the classification
     * @param classificationOriginGUID if the classification is propagated, this is the unique identifier of the entity where
     * @param classificationProperties list of properties to set in the classification.
     * @return Classification showing the resulting entity header and classifications.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection
     * @throws ClassificationErrorException the requested classification is either not known or not valid
     *                                         for the entity.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                characteristics in the TypeDef for this classification type
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     */
    @Override
    public Classification classifyEntity(String               userId,
                                         EntityProxy          entityProxy,
                                         String               classificationName,
                                         String               externalSourceGUID,
                                         String               externalSourceName,
                                         ClassificationOrigin classificationOrigin,
                                         String               classificationOriginGUID,
                                         InstanceProperties   classificationProperties) throws InvalidParameterException,
                                                                                               RepositoryErrorException,
                                                                                               EntityNotKnownException,
                                                                                               ClassificationErrorException,
                                                                                               PropertyErrorException,
                                                                                               UserNotAuthorizedException,
                                                                                               FunctionNotSupportedException
    {
        final String  methodName = "classifyEntity (detailed - EntityProxy)";
        final String  entityGUIDParameterName     = "entityGUID";
        final String  classificationParameterName = "classificationName";
        final String  propertiesParameterName     = "classificationProperties";

        /*
         * Validate parameters
         */
        String entityGUID = entityProxy.getGUID();
        this.validateRepositoryConnector(methodName);
        parentConnector.validateRepositoryIsActive(methodName);

        repositoryValidator.validateUserId(repositoryName, userId, methodName);
        repositoryValidator.validateGUID(repositoryName, entityGUIDParameterName, entityGUID, methodName);

        /*
         * Locate entity
         */
        try
        {
            EntitySummary entity = repositoryStore.getEntity(entityGUID, null);
            if (entity == null)
            {
                repositoryStore.addEntityProxyToStore(entityProxy);
                entity = repositoryStore.getEntityProxy(entityGUID, null);
            }

            repositoryValidator.validateEntityFromStore(repositoryName, entityGUID, entity, methodName);
            repositoryValidator.validateEntityIsNotDeleted(repositoryName, entity, methodName);

            repositoryValidator.validateInstanceType(repositoryName, entity);

            InstanceType entityType = entity.getType();

            repositoryValidator.validateClassification(repositoryName,
                                                       classificationParameterName,
                                                       classificationName,
                                                       entityType.getTypeDefName(),
                                                       methodName);

            Classification newClassification;
            try
            {
                repositoryValidator.validateClassificationProperties(repositoryName,
                                                                     classificationName,
                                                                     propertiesParameterName,
                                                                     classificationProperties,
                                                                     methodName);

                /*
                 * Validation complete - build the new classification
                 */
                if (externalSourceGUID == null)
                {
                    newClassification = repositoryHelper.getNewClassification(repositoryName,
                                                                              metadataCollectionId,
                                                                              InstanceProvenanceType.LOCAL_COHORT,
                                                                              userId,
                                                                              classificationName,
                                                                              entityType.getTypeDefName(),
                                                                              classificationOrigin,
                                                                              classificationOriginGUID,
                                                                              classificationProperties);
                }
                else
                {
                    newClassification = repositoryHelper.getNewClassification(repositoryName,
                                                                              externalSourceGUID,
                                                                              externalSourceName,
                                                                              InstanceProvenanceType.EXTERNAL_SOURCE,
                                                                              userId,
                                                                              classificationName,
                                                                              entityType.getTypeDefName(),
                                                                              classificationOrigin,
                                                                              classificationOriginGUID,
                                                                              classificationProperties);
                    newClassification.setMetadataCollectionName(externalSourceName);
                    newClassification.setReplicatedBy(metadataCollectionId);
                }
            }
            catch (PropertyErrorException error)
            {
                throw error;
            }
            catch (Exception error)
            {
                throw new ClassificationErrorException(OMRSErrorCode.INVALID_CLASSIFICATION_FOR_ENTITY.getMessageDefinition(repositoryName,
                                                                                                                            classificationName,
                                                                                                                            entityType.getTypeDefName()),
                                                       this.getClass().getName(),
                                                       methodName);
            }

            repositoryStore.saveClassification(entityGUID, newClassification);

            return newClassification;
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            super.reportEntityNotKnown(entityGUID, methodName, proxyOnlyException);
        }

        // unreachable
        return null;
    }


    /**
     * Remove a specific classification from an entity.
     *
     * @param userId unique identifier for requesting user.
     * @param entityGUID String unique identifier (guid) for the entity.
     * @param classificationName String name for the classification.
     * @return EntityDetail showing the resulting entity header, properties and classifications.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection
     * @throws ClassificationErrorException the requested classification is not set on the entity.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public EntityDetail declassifyEntity(String  userId,
                                         String  entityGUID,
                                         String  classificationName) throws InvalidParameterException,
                                                                            RepositoryErrorException,
                                                                            EntityNotKnownException,
                                                                            ClassificationErrorException,
                                                                            UserNotAuthorizedException,
                                                                            FunctionNotSupportedException
    {
        final String  methodName = "declassifyEntity";

        /*
         * Validate parameters
         */
        super.declassifyEntityParameterValidation(userId, entityGUID, classificationName, methodName);

        /*
         * Locate entity
         */
        try
        {
            EntityDetail entity = repositoryStore.getEntity(entityGUID);

            repositoryValidator.validateEntityFromStore(repositoryName, entityGUID, entity, methodName);
            repositoryValidator.validateEntityIsNotDeleted(repositoryName, entity, methodName);

            Classification classification = repositoryHelper.getClassificationFromEntity(repositoryName,
                                                                                         entity,
                                                                                         classificationName,
                                                                                         methodName);

            Classification newClassification = new Classification(classification);

            newClassification.setStatusOnDelete(classification.getStatus());
            newClassification.setStatus(InstanceStatus.DELETED);

            repositoryHelper.incrementVersion(userId, classification, newClassification);
            repositoryStore.saveClassification(entityGUID, newClassification);

            return repositoryHelper.deleteClassificationFromEntity(repositoryName,
                                                                   entity,
                                                                   classificationName,
                                                                   methodName);
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            super.reportEntityNotKnown(entityGUID, methodName, proxyOnlyException);
        }

        // unreachable
        return null;
    }


    /**
     * Remove a specific classification from an entity.
     *
     * @param userId unique identifier for requesting user.
     * @param entityProxy identifier (proxy) for the entity.
     * @param classificationName String name for the classification.
     * @return Classification that has been removed.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection
     * @throws ClassificationErrorException the requested classification is not set on the entity.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public Classification declassifyEntity(String      userId,
                                           EntityProxy entityProxy,
                                           String      classificationName) throws InvalidParameterException,
                                                                                  RepositoryErrorException,
                                                                                  EntityNotKnownException,
                                                                                  ClassificationErrorException,
                                                                                  UserNotAuthorizedException,
                                                                                  FunctionNotSupportedException
    {
        final String  methodName = "declassifyEntity (EntityProxy)";

        super.declassifyEntityParameterValidation(userId, entityProxy, classificationName, methodName);

        repositoryStore.addEntityProxyToStore(entityProxy);

        Classification classification = repositoryHelper.getClassificationFromEntity(repositoryName,
                                                                                     entityProxy,
                                                                                     classificationName,
                                                                                     methodName);

        Classification  newClassification = new Classification(classification);

        newClassification.setStatusOnDelete(classification.getStatus());
        newClassification.setStatus(InstanceStatus.DELETED);

        repositoryHelper.incrementVersion(userId, classification, newClassification);
        repositoryStore.saveClassification(entityProxy.getGUID(), newClassification);

        return newClassification;
    }


    /**
     * Update one or more properties in one of an entity's classifications.
     *
     * @param userId unique identifier for requesting user.
     * @param entityGUID String unique identifier (guid) for the entity.
     * @param classificationName String name for the classification.
     * @param properties list of properties for the classification.
     * @return EntityDetail showing the resulting entity header, properties and classifications.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection
     * @throws ClassificationErrorException the requested classification is not attached to the classification.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                characteristics in the TypeDef for this classification type
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public EntityDetail updateEntityClassification(String               userId,
                                                   String               entityGUID,
                                                   String               classificationName,
                                                   InstanceProperties   properties) throws InvalidParameterException,
                                                                                           RepositoryErrorException,
                                                                                           EntityNotKnownException,
                                                                                           ClassificationErrorException,
                                                                                           PropertyErrorException,
                                                                                           UserNotAuthorizedException,
                                                                                           FunctionNotSupportedException
    {
        final String  methodName = "updateEntityClassification";

        /*
         * Validate parameters
         */
        super.classifyEntityParameterValidation(userId, entityGUID, classificationName, properties, methodName);

        /*
         * Locate entity
         */
        try
        {
            EntityDetail entity = repositoryStore.getEntity(entityGUID);

            repositoryValidator.validateEntityFromStore(repositoryName, entityGUID, entity, methodName);
            repositoryValidator.validateEntityIsNotDeleted(repositoryName, entity, methodName);

            Classification classification = repositoryHelper.getClassificationFromEntity(repositoryName,
                                                                                         entity,
                                                                                         classificationName,
                                                                                         methodName);

            Classification newClassification = new Classification(classification);

            newClassification.setProperties(properties);

            repositoryHelper.incrementVersion(userId, classification, newClassification);
            repositoryStore.saveClassification(entityGUID, newClassification);

            return repositoryHelper.updateClassificationInEntity(repositoryName,
                                                                 userId,
                                                                 entity,
                                                                 newClassification,
                                                                 methodName);
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            super.reportEntityNotKnown(entityGUID, methodName, proxyOnlyException);
        }

        // unreachable
        return null;
    }


    /**
     * Update one or more properties in one of an entity's classifications.
     *
     * @param userId unique identifier for requesting user.
     * @param entityProxy identifier (proxy) for the entity.
     * @param classificationName String name for the classification.
     * @param properties list of properties for the classification.
     * @return Classification showing the resulting entity header, properties and classifications.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection
     * @throws ClassificationErrorException the requested classification is not attached to the classification.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                characteristics in the TypeDef for this classification type
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public Classification updateEntityClassification(String               userId,
                                                     EntityProxy          entityProxy,
                                                     String               classificationName,
                                                     InstanceProperties   properties) throws InvalidParameterException,
                                                                                             RepositoryErrorException,
                                                                                             EntityNotKnownException,
                                                                                             ClassificationErrorException,
                                                                                             PropertyErrorException,
                                                                                             UserNotAuthorizedException,
                                                                                             FunctionNotSupportedException
    {
        final String  methodName = "updateEntityClassification (EntityProxy)";

        /*
         * Validate parameters
         */
        super.classifyEntityParameterValidation(userId, entityProxy, classificationName, properties, methodName);
        String entityGUID = entityProxy.getGUID();

        /*
         * The entity may be homed elsewhere and known here only as a proxy.  Where it is not known at all, the
         * caller's proxy is stored so that the classification has an entity to hang off.
         */
        EntitySummary entity = repositoryStore.getEntityProxy(entityGUID, null);

        if (entity == null)
        {
            repositoryStore.addEntityProxyToStore(entityProxy);
            entity = repositoryStore.getEntityProxy(entityGUID, null);
        }

        repositoryValidator.validateEntityFromStore(repositoryName, entityGUID, entity, methodName);
        repositoryValidator.validateEntityIsNotDeleted(repositoryName, entity, methodName);

        /*
         * The update is built on the classification this repository holds, because that is the version chain
         * the store will accept the update into: a new version is only saved if it is later than the stored
         * one.  The caller's proxy carries the caller's view of the classification, which may be an older
         * version - it was read some time before this call, and the classification may have been updated
         * since - or may differ in the audit fields that a read through the enterprise connector fills in.
         * Neither difference matters: the caller is asking for the classification's properties to be
         * replaced, and the stored copy is where they are replaced.  The caller's copy is only used where
         * the store holds the entity but not this classification, which can happen when the proxy has just
         * been added from the caller's copy.
         */
        Classification classification;

        try
        {
            classification = repositoryHelper.getClassificationFromEntity(repositoryName,
                                                                          entity,
                                                                          classificationName,
                                                                          methodName);
        }
        catch (ClassificationErrorException missingStoredClassification)
        {
            classification = repositoryHelper.getClassificationFromEntity(repositoryName,
                                                                          entityProxy,
                                                                          classificationName,
                                                                          methodName);
        }

        Classification newClassification = new Classification(classification);

        newClassification.setProperties(properties);
        repositoryHelper.incrementVersion(userId, classification, newClassification);
        repositoryStore.saveClassification(entityGUID, newClassification);

        return newClassification;
    }


    /**
     * Return all historical versions of an entity within the bounds of the provided timestamps. To retrieve all historical
     * versions of an entity, set both the 'fromTime' and 'toTime' to null.
     *
     * @param userId unique identifier for requesting user.
     * @param guid String unique identifier for the entity.
     * @param fromTime the earliest point in time from which to retrieve historical versions of the entity (inclusive)
     * @param toTime the latest point in time from which to retrieve historical versions of the entity (exclusive)
     * @param startFromElement the starting element number of the historical versions to return. This is used when retrieving
     *                         versions beyond the first page of results. Zero means start from the first element.
     * @param pageSize the maximum number of result versions that can be returned on this request. Zero means unrestricted
     *                 return results size.
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @return {@code List<EntityDetail>} of each historical version of the entity detail within the bounds, and in the order requested.
     * @throws InvalidParameterException the guid or date is null or fromTime is after the toTime
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                 the metadata collection is stored.
     * @throws EntityNotKnownException the requested entity instance is not known in the metadata collection
     *                                   at the time requested.
     * @throws EntityProxyOnlyException the requested entity instance is only a proxy in the metadata collection.
     * @throws FunctionNotSupportedException the repository does not support history.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public List<EntityDetail> getEntityDetailHistory(String                 userId,
                                                     String                 guid,
                                                     Date                   fromTime,
                                                     Date                   toTime,
                                                     int                    startFromElement,
                                                     int                    pageSize,
                                                     HistorySequencingOrder sequencingOrder) throws InvalidParameterException,
                                                                                                    RepositoryErrorException,
                                                                                                    EntityNotKnownException,
                                                                                                    EntityProxyOnlyException,
                                                                                                    FunctionNotSupportedException,
                                                                                                    UserNotAuthorizedException
    {
        final String  methodName = "getEntityDetailHistory";

        /*
         * Validate parameters
         */
        this.getInstanceHistoryParameterValidation(userId, guid, fromTime, toTime, methodName);

        /*
         * Perform operation
         */
        boolean oldestFirst = (sequencingOrder == HistorySequencingOrder.FORWARDS);
        List<EntityDetail> entityHistory = repositoryStore.getEntityHistory(guid, fromTime, toTime, oldestFirst);

        if (entityHistory == null)
        {
            repositoryValidator.validateEntityFromStore(repositoryName, guid, null, methodName);
        }
        else
        {
            if (entityHistory.isEmpty())
            {
                return null;
            }

            if (startFromElement > entityHistory.size())
            {
                return null;
            }

            if ((pageSize == 0) || (pageSize >= entityHistory.size()))
            {
                return new ArrayList<>(entityHistory.subList(startFromElement, entityHistory.size()));
            }
            else
            {
                /*
                 * pageSize is a count, not an end index, so the window ends pageSize elements after
                 * the start - not at pageSize.  The two are only the same when startFromElement is 0;
                 * beyond the first page this returned the wrong versions, and threw
                 * IllegalArgumentException once startFromElement passed pageSize.
                 */
                return new ArrayList<>(entityHistory.subList(startFromElement,
                                                     Math.min(startFromElement + pageSize, entityHistory.size())));
            }
        }

        return null;
    }


    /**
     * Return all historical versions of an entity's classification within the bounds of the provided timestamps.
     * To retrieve all historical versions of an entity's classification, set both the 'fromTime' and 'toTime' to null.
     *
     * @param userId unique identifier for requesting user.
     * @param guid String unique identifier for the entity.
     * @param classificationName name of the classification within entity
     * @param fromTime the earliest point in time from which to retrieve historical versions of the entity (inclusive)
     * @param toTime the latest point in time from which to retrieve historical versions of the entity (exclusive)
     * @param startFromElement the starting element number of the historical versions to return. This is used when retrieving
     *                         versions beyond the first page of results. Zero means start from the first element.
     * @param pageSize the maximum number of result versions that can be returned on this request. Zero means unrestricted
     *                 return results size.
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @return {@code List<Classification>} of each historical version of the entity's classification within the bounds, and in the order requested.
     * @throws InvalidParameterException the guid or date is null or fromTime is after the toTime
     * @throws RepositoryErrorException a problem communicating with the metadata repository where the metadata collection is stored.
     * @throws EntityNotKnownException the requested entity instance is not active in the metadata collection at the time requested.
     * @throws EntityProxyOnlyException the requested entity instance is only a proxy in the metadata collection.
     * @throws FunctionNotSupportedException the repository does not support history.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public List<Classification> getClassificationHistory(String                 userId,
                                                         String                 guid,
                                                         String                 classificationName,
                                                         Date                   fromTime,
                                                         Date                   toTime,
                                                         int                    startFromElement,
                                                         int                    pageSize,
                                                         HistorySequencingOrder sequencingOrder) throws InvalidParameterException,
                                                                                                        RepositoryErrorException,
                                                                                                        EntityNotKnownException,
                                                                                                        EntityProxyOnlyException,
                                                                                                        FunctionNotSupportedException,
                                                                                                        UserNotAuthorizedException
    {
        final String  methodName = "getClassificationHistory";

        /*
         * Validate parameters
         */
        this.getInstanceHistoryParameterValidation(userId, classificationName, guid, fromTime, toTime, methodName);

        /*
         * Perform operation
         */
        boolean oldestFirst = (sequencingOrder == HistorySequencingOrder.FORWARDS);
        List<Classification> classificationHistory = repositoryStore.getClassificationHistory(guid, classificationName, fromTime, toTime, oldestFirst);

        if (classificationHistory == null)
        {
            repositoryValidator.validateEntityFromStore(repositoryName, guid, null, methodName);
        }
        else
        {
            if (classificationHistory.isEmpty())
            {
                return null;
            }

            if (startFromElement > classificationHistory.size())
            {
                return null;
            }

            if ((pageSize == 0) || (pageSize >= classificationHistory.size()))
            {
                return new ArrayList<>(classificationHistory.subList(startFromElement, classificationHistory.size()));
            }
            else
            {
                /*
                 * pageSize is a count, not an end index, so the window ends pageSize elements after
                 * the start - not at pageSize.  The two are only the same when startFromElement is 0;
                 * beyond the first page this returned the wrong versions, and threw
                 * IllegalArgumentException once startFromElement passed pageSize.
                 */
                return new ArrayList<>(classificationHistory.subList(startFromElement,
                                                     Math.min(startFromElement + pageSize, classificationHistory.size())));
            }
        }

        return null;
    }


    /**
     * Add a new relationship between two entities to the metadata collection.
     *
     * @param userId unique identifier for requesting user.
     * @param relationshipTypeGUID unique identifier (guid) for the new relationship's type.
     * @param initialProperties initial list of properties for the new entity - null means no properties.
     * @param entityOneGUID the unique identifier of one of the entities that the relationship is connecting together.
     * @param entityTwoGUID the unique identifier of the other entity that the relationship is connecting together.
     * @param initialStatus initial status - typically DRAFT, PREPARED or ACTIVE.
     * @return Relationship structure with the new header, requested entities and properties.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                 the metadata collection is stored.
     * @throws TypeErrorException the requested type is not known, or not supported in the metadata repository
     *                            hosting the metadata collection.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                  characteristics in the TypeDef for this relationship's type.
     * @throws EntityNotKnownException one of the requested entities is not known in the metadata collection.
     * @throws StatusNotSupportedException the metadata repository hosting the metadata collection does not support
     *                                     the requested status.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public Relationship addRelationship(String               userId,
                                        String               relationshipTypeGUID,
                                        InstanceProperties   initialProperties,
                                        String               entityOneGUID,
                                        String               entityTwoGUID,
                                        InstanceStatus       initialStatus) throws InvalidParameterException,
                                                                                   RepositoryErrorException,
                                                                                   TypeErrorException,
                                                                                   PropertyErrorException,
                                                                                   EntityNotKnownException,
                                                                                   StatusNotSupportedException,
                                                                                   UserNotAuthorizedException,
                                                                                   FunctionNotSupportedException
    {
        final String  methodName = "addRelationship";

        /*
         * Validate parameters
         */
        TypeDef typeDef = super.addRelationshipParameterValidation(userId,
                                                                   relationshipTypeGUID,
                                                                   initialProperties,
                                                                   entityOneGUID,
                                                                   entityTwoGUID,
                                                                   initialStatus,
                                                                   methodName);


        /*
         * Validation complete - ok to create new instance
         */
        Relationship   relationship = repositoryHelper.getNewRelationship(repositoryName,
                                                                          metadataCollectionId,
                                                                          metadataCollectionName,
                                                                          InstanceProvenanceType.LOCAL_COHORT,
                                                                          userId,
                                                                          typeDef.getName(),
                                                                          initialProperties);
        /*
         * See if there is a proxy for entity 1
         */
        EntityProxy entityOneProxy = repositoryStore.getEntityProxy(entityOneGUID, null);

        repositoryValidator.validateEntityFromStore(repositoryName, entityOneGUID, entityOneProxy, methodName);
        repositoryValidator.validateEntityIsNotDeleted(repositoryName, entityOneProxy, methodName);

        /*
         * See if there is a proxy for entity 2
         */
        EntityProxy entityTwoProxy = repositoryStore.getEntityProxy(entityTwoGUID, null);

        repositoryValidator.validateEntityFromStore(repositoryName, entityTwoGUID, entityTwoProxy, methodName);
        repositoryValidator.validateEntityIsNotDeleted(repositoryName, entityTwoProxy, methodName);
        repositoryValidator.validateRelationshipEnds(repositoryName, entityOneProxy, entityTwoProxy, typeDef, methodName);

        relationship.setEntityOneProxy(entityOneProxy);
        relationship.setEntityTwoProxy(entityTwoProxy);

        /*
         * If an initial status is supplied then override the default value.
         */
        if (initialStatus != null)
        {
            relationship.setStatus(initialStatus);
        }

        return repositoryStore.addRelationshipToStore(relationship);
    }


    /**
     * Save a new relationship that is sourced from an external technology.  The external
     * technology is identified by a GUID and a name.  These can be recorded in a
     * Software Server Capability (guid and qualifiedName respectively).
     * The new relationship is assigned a new GUID and put
     * in the requested state.  The new relationship is returned.
     *
     * @param userId unique identifier for requesting user.
     * @param relationshipTypeGUID unique identifier (guid) for the new relationship's type.
     * @param externalSourceGUID unique identifier (guid) for the external source.
     * @param externalSourceName unique name for the external source.
     * @param initialProperties initial list of properties for the new entity; null means no properties.
     * @param entityOneGUID the unique identifier of one of the entities that the relationship is connecting together.
     * @param entityTwoGUID the unique identifier of the other entity that the relationship is connecting together.
     * @param initialStatus initial status; typically DRAFT, PREPARED or ACTIVE.
     * @return Relationship structure with the new header, requested entities and properties.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                 the metadata collection is stored.
     * @throws TypeErrorException the requested type is not known, or not supported in the metadata repository
     *                            hosting the metadata collection.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                  characteristics in the TypeDef for this relationship's type.
     * @throws EntityNotKnownException one of the requested entities is not known in the metadata collection.
     * @throws StatusNotSupportedException the metadata repository hosting the metadata collection does not support
     *                                     the requested status.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public Relationship addExternalRelationship(String               userId,
                                                String               relationshipTypeGUID,
                                                String               externalSourceGUID,
                                                String               externalSourceName,
                                                InstanceProperties   initialProperties,
                                                String               entityOneGUID,
                                                String               entityTwoGUID,
                                                InstanceStatus       initialStatus) throws InvalidParameterException,
                                                                                           RepositoryErrorException,
                                                                                           TypeErrorException,
                                                                                           PropertyErrorException,
                                                                                           EntityNotKnownException,
                                                                                           StatusNotSupportedException,
                                                                                           UserNotAuthorizedException,
                                                                                           FunctionNotSupportedException
    {
        final String methodName = "addExternalRelationship";

        /*
         * Validate parameters
         */
        TypeDef typeDef = super.addRelationshipParameterValidation(userId,
                                                                   relationshipTypeGUID,
                                                                   initialProperties,
                                                                   entityOneGUID,
                                                                   entityTwoGUID,
                                                                   initialStatus,
                                                                   methodName);


        /*
         * Validation complete - ok to create new instance
         */
        Relationship relationship = repositoryHelper.getNewRelationship(repositoryName,
                                                                        externalSourceGUID,
                                                                        InstanceProvenanceType.EXTERNAL_SOURCE,
                                                                        userId,
                                                                        typeDef.getName(),
                                                                        initialProperties);

        relationship.setMetadataCollectionName(externalSourceName);
        relationship.setReplicatedBy(metadataCollectionId);

        /*
         * See if there is a proxy for entity 1
         */
        EntityProxy entityOneProxy = repositoryStore.getEntityProxy(entityOneGUID, null);

        repositoryValidator.validateEntityFromStore(repositoryName, entityOneGUID, entityOneProxy, methodName);
        repositoryValidator.validateEntityIsNotDeleted(repositoryName, entityOneProxy, methodName);

        /*
         * See if there is a proxy for entity 2
         */
        EntityProxy entityTwoProxy = repositoryStore.getEntityProxy(entityTwoGUID, null);

        repositoryValidator.validateEntityFromStore(repositoryName, entityTwoGUID, entityTwoProxy, methodName);
        repositoryValidator.validateEntityIsNotDeleted(repositoryName, entityTwoProxy, methodName);
        repositoryValidator.validateRelationshipEnds(repositoryName, entityOneProxy, entityTwoProxy, typeDef,
                                                     methodName);

        relationship.setEntityOneProxy(entityOneProxy);
        relationship.setEntityTwoProxy(entityTwoProxy);

        /*
         * If an initial status is supplied then override the default value.
         */
        if (initialStatus != null)
        {
            relationship.setStatus(initialStatus);
        }

        return repositoryStore.addRelationshipToStore(relationship);
    }


    /**
     * Update the properties of a specific relationship.
     *
     * @param userId unique identifier for requesting user.
     * @param relationshipGUID String unique identifier (guid) for the relationship.
     * @param properties list of the properties to update.
     * @return Resulting relationship structure with the new properties set.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws RelationshipNotKnownException the requested relationship is not known in the metadata collection.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                characteristics in the TypeDef for this relationship's type.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public Relationship updateRelationshipProperties(String               userId,
                                                     String               relationshipGUID,
                                                     InstanceProperties   properties) throws InvalidParameterException,
                                                                                             RepositoryErrorException,
                                                                                             RelationshipNotKnownException,
                                                                                             PropertyErrorException,
                                                                                             UserNotAuthorizedException,
                                                                                             FunctionNotSupportedException
    {
        final String  methodName = "updateRelationshipProperties";
        final String  propertiesParameterName = "properties";

        /*
         * Validate parameters
         */
        this.updateInstancePropertiesPropertyValidation(userId, relationshipGUID, properties, methodName);

        /*
         * Locate relationship
         */

        Relationship  relationship = this.getRelationship(userId, relationshipGUID);

        repositoryValidator.validateRelationshipFromStore(repositoryName, relationshipGUID, relationship, methodName);
        repositoryValidator.validateRelationshipIsNotDeleted(repositoryName, relationship, methodName);

        repositoryValidator.validateRelationshipCanBeUpdated(repositoryName, metadataCollectionId, relationship, methodName);


        repositoryValidator.validateInstanceType(repositoryName, relationship);

        TypeDef typeDef = super.getTypeDefForInstance(relationship, methodName);

        repositoryValidator.validateNewPropertiesForType(repositoryName,
                                                         propertiesParameterName,
                                                         typeDef,
                                                         properties,
                                                         methodName);

        /*
         * Validation complete - ok to make changes
         */

        Relationship   updatedRelationship = new Relationship(relationship);

        updatedRelationship.setProperties(properties);
        updatedRelationship = repositoryHelper.incrementVersion(userId, relationship, updatedRelationship);

        return repositoryStore.addRelationshipToStore(updatedRelationship);
    }


    /**
     * Undo the latest change to a relationship (either a change of properties or status).
     *
     * @param userId unique identifier for requesting user.
     * @param relationshipGUID String unique identifier (guid) for the relationship.
     * @return Relationship structure with the new current header, requested entities and properties.
     * @throws InvalidParameterException the guid is null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws RelationshipNotKnownException the requested relationship is not known in the metadata collection.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public Relationship undoRelationshipUpdate(String  userId,
                                               String  relationshipGUID) throws InvalidParameterException,
                                                                                RepositoryErrorException,
                                                                                RelationshipNotKnownException,
                                                                                UserNotAuthorizedException,
                                                                                FunctionNotSupportedException
    {
        final String  methodName = "undoRelationshipUpdate";
        final String  parameterName = "relationshipGUID";

        /*
         * Validate parameters
         */
        this.manageInstanceParameterValidation(userId, relationshipGUID, parameterName, methodName);

        /*
         * Restore previous version
         */
        Relationship currentRelationship = repositoryStore.getRelationship(relationshipGUID);
        Relationship restoredRelationship = repositoryStore.retrievePreviousVersionOfRelationship(currentRelationship);
        restoredRelationship = repositoryHelper.incrementVersion(userId, currentRelationship, restoredRelationship);

        repositoryValidator.validateRelationshipFromStore(repositoryName, relationshipGUID, restoredRelationship, methodName);
        repositoryValidator.validateRelationshipIsNotDeleted(repositoryName, restoredRelationship, methodName);

        return repositoryStore.addRelationshipToStore(restoredRelationship);
    }


    /**
     * Delete a specific relationship.  This is a soft-delete which means the relationship's status is updated to
     * DELETED and, it is no longer available for queries.  To remove the relationship permanently from the
     * metadata collection, use purgeRelationship().
     *
     * @param userId unique identifier for requesting user.
     * @param typeDefGUID unique identifier of the type of the relationship to delete.
     * @param typeDefName unique name of the type of the relationship to delete.
     * @param obsoleteRelationshipGUID String unique identifier (guid) for the relationship.
     * @return deleted relationship
     * @throws InvalidParameterException one of the parameters is null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     * the metadata collection is stored.
     * @throws RelationshipNotKnownException the requested relationship is not known in the metadata collection.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public Relationship deleteRelationship(String    userId,
                                           String    typeDefGUID,
                                           String    typeDefName,
                                           String    obsoleteRelationshipGUID) throws InvalidParameterException,
                                                                                      RepositoryErrorException,
                                                                                      RelationshipNotKnownException,
                                                                                      UserNotAuthorizedException,
                                                                                      FunctionNotSupportedException
    {
        final String  methodName = "deleteRelationship";
        final String  parameterName = "obsoleteRelationshipGUID";

        /*
         * Validate parameters
         */
        this.manageInstanceParameterValidation(userId, typeDefGUID, typeDefName, obsoleteRelationshipGUID, parameterName, methodName);

        /*
         * Locate relationship
         */
        Relationship  relationship  = this.getRelationship(userId, obsoleteRelationshipGUID);

        repositoryValidator.validateTypeForInstanceDelete(repositoryName,
                                                          typeDefGUID,
                                                          typeDefName,
                                                          relationship,
                                                          methodName);

        /*
         * A deleteRelationship() call is a soft-delete that updates the status to "DELETED".
         */
        Relationship   updatedRelationship = new Relationship(relationship);

        updatedRelationship.setStatusOnDelete(relationship.getStatus());
        updatedRelationship.setStatus(InstanceStatus.DELETED);

        updatedRelationship = repositoryHelper.incrementVersion(userId, relationship, updatedRelationship);

        return repositoryStore.addRelationshipToStore(updatedRelationship);
    }


    /**
     * Permanently delete the relationship from the repository.  There is no means to undo this request.
     *
     * @param userId unique identifier for requesting user.
     * @param typeDefGUID unique identifier of the type of the relationship to purge.
     * @param typeDefName unique name of the type of the relationship to purge.
     * @param deletedRelationshipGUID String unique identifier (guid) for the relationship.
     * @throws InvalidParameterException one of the parameters is null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws RelationshipNotKnownException the requested relationship is not known in the metadata collection.
     * @throws RelationshipNotDeletedException the requested relationship is not in DELETED status.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public void purgeRelationship(String    userId,
                                  String    typeDefGUID,
                                  String    typeDefName,
                                  String    deletedRelationshipGUID) throws InvalidParameterException,
                                                                            RepositoryErrorException,
                                                                            RelationshipNotKnownException,
                                                                            RelationshipNotDeletedException,
                                                                            UserNotAuthorizedException,
                                                                            FunctionNotSupportedException
    {
        final String  methodName    = "purgeRelationship";
        final String  parameterName = "deletedRelationshipGUID";

        /*
         * Validate parameters
         */
        this.manageInstanceParameterValidation(userId,
                                               typeDefGUID,
                                               typeDefName,
                                               deletedRelationshipGUID,
                                               parameterName,
                                               methodName);

        /*
         * Locate relationship
         */
        Relationship  relationship  = repositoryStore.getRelationship(deletedRelationshipGUID);

        repositoryValidator.validateRelationshipFromStore(repositoryName, deletedRelationshipGUID, relationship, methodName);
        repositoryValidator.validateTypeForInstanceDelete(repositoryName,
                                                          typeDefGUID,
                                                          typeDefName,
                                                          relationship,
                                                          methodName);

        repositoryValidator.validateRelationshipIsDeleted(repositoryName, relationship, methodName);


        /*
         * Validation is complete - ok to remove the relationship
         */
        repositoryStore.purgeRelationshipFromStore(deletedRelationshipGUID);
    }


    /**
     * Restore a deleted relationship into the metadata collection.  The new status will be ACTIVE and the
     * restored details of the relationship are returned to the caller.
     *
     * @param userId unique identifier for requesting user.
     * @param deletedRelationshipGUID String unique identifier (guid) for the relationship.
     * @return Relationship structure with the restored header, requested entities and properties.
     * @throws InvalidParameterException the guid is null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     * the metadata collection is stored.
     * @throws RelationshipNotKnownException the requested relationship is not known in the metadata collection.
     * @throws RelationshipNotDeletedException the requested relationship is not in DELETED status.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public Relationship restoreRelationship(String    userId,
                                            String    deletedRelationshipGUID) throws InvalidParameterException,
                                                                                      RepositoryErrorException,
                                                                                      RelationshipNotKnownException,
                                                                                      RelationshipNotDeletedException,
                                                                                      UserNotAuthorizedException,
                                                                                      FunctionNotSupportedException
    {
        final String  methodName    = "restoreRelationship";
        final String  parameterName = "deletedRelationshipGUID";

        /*
         * Validate parameters
         */
        this.manageInstanceParameterValidation(userId, deletedRelationshipGUID, parameterName, methodName);

        /*
         * Locate relationship
         */
        Relationship  relationship  = repositoryStore.getRelationship(deletedRelationshipGUID);

        repositoryValidator.validateRelationshipFromStore(repositoryName, deletedRelationshipGUID, relationship, methodName);
        repositoryValidator.validateRelationshipIsDeleted(repositoryName, relationship, methodName);

        /*
         * Validation is complete.  It is ok to restore the relationship.
         */
        Relationship restoredRelationship = new Relationship(relationship);

        restoredRelationship.setStatus(relationship.getStatusOnDelete());
        restoredRelationship.setStatusOnDelete(null);

        restoredRelationship = repositoryHelper.incrementVersion(userId, relationship, restoredRelationship);

        repositoryValidator.validateRelationshipFromStore(repositoryName, deletedRelationshipGUID, relationship, methodName);
        repositoryValidator.validateRelationshipIsNotDeleted(repositoryName, restoredRelationship, methodName);

        return repositoryStore.addRelationshipToStore(restoredRelationship);
    }


    /* ======================================================================
     * Group 5: Change the control information in entities and relationships
     */


    /**
     * Change the guid of an existing entity to a new value.  This is used if two different
     * entities are discovered to have the same guid.  This is extremely unlikely but not impossible so
     * the open metadata protocol has provision for this.
     *
     * @param userId unique identifier for requesting user.
     * @param typeDefGUID the guid of the TypeDef for the entity - used to verify the entity identity.
     * @param typeDefName the name of the TypeDef for the entity - used to verify the entity identity.
     * @param entityGUID the existing identifier for the entity.
     * @param newEntityGUID new unique identifier for the entity.
     * @return entity - new values for this entity, including the new guid.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public EntityDetail reIdentifyEntity(String     userId,
                                         String     typeDefGUID,
                                         String     typeDefName,
                                         String     entityGUID,
                                         String     newEntityGUID) throws InvalidParameterException,
                                                                          RepositoryErrorException,
                                                                          EntityNotKnownException,
                                                                          UserNotAuthorizedException,
                                                                          FunctionNotSupportedException
    {
        final String  methodName = "reIdentifyEntity";
        final String  instanceParameterName = "entityGUID";
        final String  newInstanceParameterName = "newEntityGUID";

        /*
         * Validate parameters
         */
        this.reIdentifyInstanceParameterValidation(userId,
                                                   typeDefGUID,
                                                   typeDefName,
                                                   entityGUID,
                                                   instanceParameterName,
                                                   newEntityGUID,
                                                   newInstanceParameterName,
                                                   methodName);

        /*
         * Locate entity
         */
        try
        {
            EntityDetail entity = repositoryStore.getEntity(entityGUID);

            repositoryValidator.validateEntityFromStore(repositoryName, entityGUID, entity, methodName);

            repositoryValidator.validateEntityCanBeUpdated(repositoryName, metadataCollectionId, entity, methodName);

            /*
             * Validation complete - ok to make changes
             */
            EntityDetail deletedEntity = new EntityDetail(entity);
            deletedEntity.setStatusOnDelete(entity.getStatus());
            deletedEntity.setStatus(InstanceStatus.DELETED);
            deletedEntity = repositoryHelper.incrementVersion(userId, entity, deletedEntity);

            EntityDetail updatedEntity = new EntityDetail(entity);
            updatedEntity.setGUID(newEntityGUID);
            updatedEntity.setReIdentifiedFromGUID(entityGUID);
            updatedEntity = repositoryHelper.incrementVersion(userId, entity, updatedEntity);

            EntityProxy deletedEntityProxy = repositoryHelper.getNewEntityProxy(repositoryName, deletedEntity);
            EntityProxy newEntityProxy     = repositoryHelper.getNewEntityProxy(repositoryName, updatedEntity);

            /*
             * The relationships are retrieved while the entity is still active under its old GUID.
             */
            List<Relationship> relationships = repositoryStore.getRelationshipsForEntity(entityGUID,
                                                                                         null,
                                                                                         0,
                                                                                         null,
                                                                                         null,
                                                                                         null,
                                                                                         null,
                                                                                         10000);

            /*
             * The entity must be saved before its relationships.  Saving a relationship also saves a proxy for any end that
             * is not in the store.  The proxy would be at the same version as the entity, and so the entity would be ignored.
             */
            repositoryStore.addEntityToStore(deletedEntity);
            repositoryStore.addEntityToStore(updatedEntity);

            /*
             * Re-point relationships for entity
             */
            try
            {
                if (relationships != null)
                {
                    for (Relationship relationship : relationships)
                    {
                        if (relationship != null)
                        {
                            /*
                             * The change of end is a new version of the relationship.  The store ignores a relationship
                             * that is at the same version as the one already stored, which would leave it linked to the
                             * old GUID.
                             */
                            Relationship updatedRelationship = new Relationship(relationship);

                            if (relationship.getEntityOneProxy().getGUID().equals(entityGUID))
                            {
                                updatedRelationship.setEntityOneProxy(newEntityProxy);
                            }
                            else if (relationship.getEntityTwoProxy().getGUID().equals(entityGUID))
                            {
                                updatedRelationship.setEntityTwoProxy(newEntityProxy);
                            }

                            updatedRelationship = repositoryHelper.incrementVersion(userId, relationship, updatedRelationship);
                            repositoryStore.addRelationshipToStore(updatedRelationship);
                        }
                    }
                }
            }
            catch (Exception error)
            {
                // nothing to do - keep going
            }

            /*
             * The repository store maintains an entity proxy for use with relationships.
             */
            repositoryStore.addEntityProxyToStore(deletedEntityProxy);
            repositoryStore.addEntityProxyToStore(newEntityProxy);

            return updatedEntity;
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            super.reportEntityNotKnown(entityGUID, methodName, proxyOnlyException);
        }

        // unreachable
        return null;
    }


    /**
     * Change the type of existing entity.  Typically, this action is taken to move an entity's
     * type to either a super type (so the subtype can be deleted) or a new subtype (so additional properties can be
     * added.)  However, the type can be changed to any compatible type and the properties adjusted.
     *
     * @param userId unique identifier for requesting user.
     * @param entityGUID the unique identifier for the entity to change.
     * @param currentTypeDefSummary the current details of the TypeDef for the entity - used to verify the entity identity
     * @param newTypeDefSummary details of this entity's new TypeDef.
     * @return entity - new values for this entity, including the new type information.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws PropertyErrorException The properties in the instance are incompatible with the requested type.
     * @throws TypeErrorException the requested type is not known, or not supported in the metadata repository
     *                            hosting the metadata collection.
     * @throws ClassificationErrorException the entity's classifications are not valid for the new type.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public EntityDetail reTypeEntity(String         userId,
                                     String         entityGUID,
                                     TypeDefSummary currentTypeDefSummary,
                                     TypeDefSummary newTypeDefSummary) throws InvalidParameterException,
                                                                              RepositoryErrorException,
                                                                              TypeErrorException,
                                                                              PropertyErrorException,
                                                                              ClassificationErrorException,
                                                                              EntityNotKnownException,
                                                                              UserNotAuthorizedException,
                                                                              FunctionNotSupportedException
    {
        final String  methodName = "reTypeEntity";
        final String  entityParameterName = "entityGUID";
        final String  currentTypeDefParameterName = "currentTypeDefSummary";
        final String  newTypeDefParameterName = "newTypeDefSummary";

        /*
         * Validate parameters
         */
        super.reTypeInstanceParameterValidation(userId,
                                                entityGUID,
                                                entityParameterName,
                                                TypeDefCategory.ENTITY_DEF,
                                                currentTypeDefSummary,
                                                newTypeDefSummary,
                                                methodName);

        /*
         * Locate entity
         */
        try
        {
            EntityDetail entity = repositoryStore.getEntity(entityGUID);

            repositoryValidator.validateEntityFromStore(repositoryName, entityGUID, entity, methodName);

            repositoryValidator.validateEntityCanBeUpdated(repositoryName, metadataCollectionId, entity, methodName);

            repositoryValidator.validateInstanceType(repositoryName,
                                                     entity,
                                                     currentTypeDefParameterName,
                                                     currentTypeDefParameterName,
                                                     currentTypeDefSummary.getGUID(),
                                                     currentTypeDefSummary.getName());

            repositoryValidator.validatePropertiesForType(repositoryName,
                                                          newTypeDefParameterName,
                                                          newTypeDefSummary,
                                                          entity.getProperties(),
                                                          methodName);

            repositoryValidator.validateClassificationList(repositoryName,
                                                           entityParameterName,
                                                           entity.getClassifications(),
                                                           newTypeDefSummary.getName(),
                                                           methodName);


            /*
             * Validation complete - ok to make changes
             */
            EntityDetail updatedEntity   = new EntityDetail(entity);
            InstanceType newInstanceType = repositoryHelper.getNewInstanceType(repositoryName, newTypeDefSummary);

            updatedEntity.setType(newInstanceType);

            updatedEntity = repositoryHelper.incrementVersion(userId, entity, updatedEntity);

            repositoryStore.addEntityToStore(updatedEntity);

            /*
             * The repository store maintains an entity proxy for use with relationships.
             */
            EntityProxy entityProxy = repositoryHelper.getNewEntityProxy(repositoryName, updatedEntity);

            repositoryStore.addEntityProxyToStore(entityProxy);

            return updatedEntity;
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            super.reportEntityNotKnown(entityGUID, methodName, proxyOnlyException);
        }

        // unreachable
        return null;
    }


    /**
     * Change the home of an existing entity.  This action is taken for example, if the original home repository
     * becomes permanently unavailable, or if the user community updating this entity move to working
     * from a different repository in the open metadata repository cohort.
     *
     * @param userId unique identifier for requesting user.
     * @param entityGUID the unique identifier for the entity to change.
     * @param typeDefGUID the guid of the TypeDef for the entity - used to verify the entity identity.
     * @param typeDefName the name of the TypeDef for the entity - used to verify the entity identity.
     * @param homeMetadataCollectionId the existing identifier for this entity's home.
     * @param newHomeMetadataCollectionId unique identifier for the new home metadata collection/repository.
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository.
     * @return entity - new values for this entity, including the new home information.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public EntityDetail reHomeEntity(String         userId,
                                     String         entityGUID,
                                     String         typeDefGUID,
                                     String         typeDefName,
                                     String         homeMetadataCollectionId,
                                     String         newHomeMetadataCollectionId,
                                     String         newHomeMetadataCollectionName) throws InvalidParameterException,
                                                                                          RepositoryErrorException,
                                                                                          EntityNotKnownException,
                                                                                          UserNotAuthorizedException,
                                                                                          FunctionNotSupportedException
    {
        final String methodName          = "reHomeEntity";
        final String entityParameterName = "entityGUID";

        /*
         * Validate parameters
         */
        super.reHomeInstanceParameterValidation(userId,
                                                entityGUID,
                                                entityParameterName,
                                                typeDefGUID,
                                                typeDefName,
                                                homeMetadataCollectionId,
                                                newHomeMetadataCollectionId,
                                                methodName);

        /*
         * Locate entity
         */
        try
        {
            EntityDetail entity = repositoryStore.getEntity(entityGUID);

            repositoryValidator.validateEntityFromStore(repositoryName, entityGUID, entity, methodName);

            repositoryValidator.validateEntityCanBeRehomed(repositoryName, metadataCollectionId, entity, methodName);


            /*
             * Validation complete - ok to make changes
             */
            EntityDetail updatedEntity = new EntityDetail(entity);

            updatedEntity.setMetadataCollectionId(newHomeMetadataCollectionId);
            updatedEntity.setMetadataCollectionName(newHomeMetadataCollectionName);
            updatedEntity.setInstanceProvenanceType(InstanceProvenanceType.LOCAL_COHORT);

            updatedEntity = repositoryHelper.incrementVersion(userId, entity, updatedEntity);

            repositoryStore.addEntityToStore(updatedEntity);

            /*
             * The repository store maintains an entity proxy for use with relationships.
             */
            EntityProxy entityProxy = repositoryHelper.getNewEntityProxy(repositoryName, updatedEntity);

            repositoryStore.addEntityProxyToStore(entityProxy);

            return updatedEntity;
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            super.reportEntityNotKnown(entityGUID, methodName, proxyOnlyException);
        }

        // unreachable
        return null;
    }


    /**
     * Change the guid of an existing relationship.  This is used if two different
     * relationships are discovered to have the same guid.  This is extremely unlikely but not impossible so
     * the open metadata protocol has provision for this.
     *
     * @param userId unique identifier for requesting user.
     * @param typeDefGUID the guid of the TypeDef for the relationship - used to verify the relationship identity.
     * @param typeDefName the name of the TypeDef for the relationship - used to verify the relationship identity.
     * @param relationshipGUID the existing identifier for the relationship.
     * @param newRelationshipGUID  the new unique identifier for the relationship.
     * @return relationship - new values for this relationship, including the new guid.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws RelationshipNotKnownException the relationship identified by the guid is not found in the
     *                                         metadata collection.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public Relationship reIdentifyRelationship(String     userId,
                                               String     typeDefGUID,
                                               String     typeDefName,
                                               String     relationshipGUID,
                                               String     newRelationshipGUID) throws InvalidParameterException,
                                                                                      RepositoryErrorException,
                                                                                      RelationshipNotKnownException,
                                                                                      UserNotAuthorizedException,
                                                                                      FunctionNotSupportedException
    {
        final String  methodName = "reIdentifyRelationship";
        final String  instanceParameterName = "relationshipGUID";
        final String  newInstanceParameterName = "newRelationshipGUID";

        /*
         * Validate parameters
         */
        this.reIdentifyInstanceParameterValidation(userId,
                                                   typeDefGUID,
                                                   typeDefName,
                                                   relationshipGUID,
                                                   instanceParameterName,
                                                   newRelationshipGUID,
                                                   newInstanceParameterName,
                                                   methodName);

        /*
         * Locate relationship
         */
        Relationship  relationship  = this.getRelationship(userId, relationshipGUID);

        repositoryValidator.validateRelationshipCanBeUpdated(repositoryName, metadataCollectionId, relationship, methodName);


        /*
         * Validation complete - ok to make changes
         */
        Relationship   deletedRelationship = new Relationship(relationship);
        deletedRelationship.setStatusOnDelete(relationship.getStatus());
        deletedRelationship.setStatus(InstanceStatus.DELETED);
        deletedRelationship = repositoryHelper.incrementVersion(userId, relationship, deletedRelationship);

        Relationship   updatedRelationship = new Relationship(relationship);
        updatedRelationship.setGUID(newRelationshipGUID);
        updatedRelationship.setReIdentifiedFromGUID(relationshipGUID);
        updatedRelationship = repositoryHelper.incrementVersion(userId, relationship, updatedRelationship);

        repositoryStore.addRelationshipToStore(deletedRelationship);
        repositoryStore.addRelationshipToStore(updatedRelationship);

        return updatedRelationship;
    }


    /**
     * Change the type an existing relationship.  Typically, this action is taken to move a relationship's
     * type to either a super type (so the subtype can be deleted) or a new subtype (so additional properties can be
     * added.)  However, the type can be changed to any compatible type.
     *
     * @param userId unique identifier for requesting user.
     * @param relationshipGUID the unique identifier for the relationship.
     * @param currentTypeDefSummary the details of the TypeDef for the relationship - used to verify the relationship identity.
     * @param newTypeDefSummary details of this relationship's new TypeDef.
     * @return relationship - new values for this relationship, including the new type information.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws TypeErrorException the requested type is not known, or not supported in the metadata repository
     *                            hosting the metadata collection.
     * @throws PropertyErrorException The properties in the instance are incompatible with the requested type.
     * @throws RelationshipNotKnownException the relationship identified by the guid is not found in the
     *                                         metadata collection.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public Relationship reTypeRelationship(String         userId,
                                           String         relationshipGUID,
                                           TypeDefSummary currentTypeDefSummary,
                                           TypeDefSummary newTypeDefSummary) throws InvalidParameterException,
                                                                                    RepositoryErrorException,
                                                                                    TypeErrorException,
                                                                                    PropertyErrorException,
                                                                                    RelationshipNotKnownException,
                                                                                    UserNotAuthorizedException,
                                                                                    FunctionNotSupportedException
    {
        final String methodName = "reTypeRelationship";
        final String relationshipParameterName = "relationshipGUID";
        final String currentTypeDefParameterName = "currentTypeDefSummary";
        final String newTypeDefParameterName = "newTypeDefSummary";

        /*
         * Validate parameters
         */
        super.reTypeInstanceParameterValidation(userId,
                                                relationshipGUID,
                                                relationshipParameterName,
                                                TypeDefCategory.RELATIONSHIP_DEF,
                                                currentTypeDefSummary,
                                                newTypeDefSummary,
                                                methodName);
        /*
         * Locate relationship
         */
        Relationship  relationship  = this.getRelationship(userId, relationshipGUID);

        repositoryValidator.validateRelationshipCanBeUpdated(repositoryName, metadataCollectionId, relationship, methodName);

        repositoryValidator.validateInstanceType(repositoryName,
                                                 relationship,
                                                 currentTypeDefParameterName,
                                                 currentTypeDefParameterName,
                                                 currentTypeDefSummary.getGUID(),
                                                 currentTypeDefSummary.getName());


        repositoryValidator.validatePropertiesForType(repositoryName,
                                                      newTypeDefParameterName,
                                                      newTypeDefSummary,
                                                      relationship.getProperties(),
                                                      methodName);


        /*
         * Validation complete - ok to make changes
         */
        Relationship   updatedRelationship = new Relationship(relationship);
        InstanceType   newInstanceType = repositoryHelper.getNewInstanceType(repositoryName, newTypeDefSummary);

        updatedRelationship.setType(newInstanceType);

        updatedRelationship = repositoryHelper.incrementVersion(userId, relationship, updatedRelationship);

        return repositoryStore.addRelationshipToStore(updatedRelationship);
    }


    /**
     * Change the home of an existing relationship.  This action is taken for example, if the original home repository
     * becomes permanently unavailable, or if the user community updating this relationship move to working
     * from a different repository in the open metadata repository cohort.
     *
     * @param userId unique identifier for requesting user.
     * @param relationshipGUID  the unique identifier for the relationship.
     * @param typeDefGUID  the guid of the TypeDef for the relationship - used to verify the relationship identity.
     * @param typeDefName  the name of the TypeDef for the relationship - used to verify the relationship identity.
     * @param homeMetadataCollectionId  the existing identifier for this relationship's home.
     * @param newHomeMetadataCollectionId  unique identifier for the new home metadata collection/repository.
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository.
     * @return relationship - new values for this relationship, including the new home information.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws RelationshipNotKnownException the relationship identified by the guid is not found in the
     *                                         metadata collection.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public Relationship reHomeRelationship(String   userId,
                                           String   relationshipGUID,
                                           String   typeDefGUID,
                                           String   typeDefName,
                                           String   homeMetadataCollectionId,
                                           String   newHomeMetadataCollectionId,
                                           String   newHomeMetadataCollectionName) throws InvalidParameterException,
                                                                                          RepositoryErrorException,
                                                                                          RelationshipNotKnownException,
                                                                                          UserNotAuthorizedException,
                                                                                          FunctionNotSupportedException
    {
        final String  methodName               = "reHomeRelationship";
        final String guidParameterName         = "typeDefGUID";
        final String nameParameterName         = "typeDefName";
        final String relationshipParameterName = "relationshipGUID";
        final String homeParameterName         = "homeMetadataCollectionId";
        final String newHomeParameterName      = "newHomeMetadataCollectionId";

        /*
         * Validate parameters
         */
        this.validateRepositoryConnector(methodName);
        parentConnector.validateRepositoryIsActive(methodName);

        repositoryValidator.validateUserId(repositoryName, userId, methodName);
        repositoryValidator.validateGUID(repositoryName, relationshipParameterName, relationshipGUID, methodName);
        repositoryValidator.validateTypeDefIds(repositoryName,
                                               guidParameterName,
                                               nameParameterName,
                                               typeDefGUID,
                                               typeDefName,
                                               methodName);
        repositoryValidator.validateHomeMetadataGUID(repositoryName, homeParameterName, homeMetadataCollectionId, methodName);
        repositoryValidator.validateHomeMetadataGUID(repositoryName, newHomeParameterName, newHomeMetadataCollectionId, methodName);

        /*
         * Locate relationship
         */
        Relationship  relationship  = this.getRelationship(userId, relationshipGUID);

        repositoryValidator.validateRelationshipCanBeRehomed(repositoryName, metadataCollectionId, relationship, methodName);

        /*
         * Validation complete - ok to make changes
         */
        Relationship   updatedRelationship = new Relationship(relationship);

        updatedRelationship.setMetadataCollectionId(newHomeMetadataCollectionId);
        updatedRelationship.setMetadataCollectionName(newHomeMetadataCollectionName);
        updatedRelationship.setInstanceProvenanceType(InstanceProvenanceType.LOCAL_COHORT);

        updatedRelationship = repositoryHelper.incrementVersion(userId, relationship, updatedRelationship);

        return repositoryStore.addRelationshipToStore(updatedRelationship);
    }



    /* ======================================================================
     * Group 6: Local house-keeping of reference metadata instances
     */


    /**
     * Save the entity as a reference copy.  The id of the home metadata collection is already set up in the
     * entity.
     *
     * @param userId  unique identifier for requesting server.
     * @param entity  details of the entity to save.
     * @throws InvalidParameterException the entity is null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws TypeErrorException the requested type is not known, or not supported in the metadata repository
     *                            hosting the metadata collection.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                  characteristics in the TypeDef for this entity's type.
     * @throws HomeEntityException the entity belongs to the local repository so creating a reference
     *                               copy would be invalid.
     * @throws EntityConflictException the new entity conflicts with an existing entity.
     * @throws InvalidEntityException the new entity has invalid contents.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public void saveEntityReferenceCopy(String         userId,
                                        EntityDetail   entity) throws InvalidParameterException,
                                                                      RepositoryErrorException,
                                                                      TypeErrorException,
                                                                      PropertyErrorException,
                                                                      HomeEntityException,
                                                                      EntityConflictException,
                                                                      InvalidEntityException,
                                                                      UserNotAuthorizedException
    {
        final String  methodName = "saveEntityReferenceCopy";
        final String  instanceParameterName = "entity";

        /*
         * Validate parameters
         */
        this.validateRepositoryConnector(methodName);
        parentConnector.validateRepositoryIsActive(methodName);
        repositoryValidator.validateReferenceInstanceHeader(repositoryName,
                                                            metadataCollectionId,
                                                            instanceParameterName,
                                                            entity,
                                                            auditLog,
                                                            methodName);

        TypeDef  typeDef = repositoryHelper.getTypeDef(repositoryName, instanceParameterName, entity.getType().getTypeDefGUID(), methodName);

        repositoryValidator.validatePropertiesForType(repositoryName,
                                                      instanceParameterName,
                                                      typeDef,
                                                      entity.getProperties(),
                                                      methodName);
        repositoryStore.addEntityToStore(entity);
    }


    /**
     * Retrieve any locally homed classifications assigned to the requested entity.  This method is implemented by repository connectors that are able
     * to store classifications for entities that are homed in another repository.
     *
     * @param userId unique identifier for requesting user.
     * @param entityGUID unique identifier of the entity with classifications to retrieve
     * @return list of all the classifications for this entity that are homed in this repository
     * @throws InvalidParameterException the entity is null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws EntityNotKnownException the entity is not recognized by this repository
     * @throws UserNotAuthorizedException to calling user is not authorized to retrieve this metadata
     * @throws FunctionNotSupportedException this method is not supported
     */
    @Override
    public List<Classification> getHomeClassifications(String userId,
                                                       String entityGUID) throws InvalidParameterException,
                                                                                 RepositoryErrorException,
                                                                                 EntityNotKnownException,
                                                                                 UserNotAuthorizedException,
                                                                                 FunctionNotSupportedException
    {
        final String methodName = "getHomeClassifications";
        final String guidParameterName = "entityGUID";

        this.validateRepositoryConnector(methodName);
        parentConnector.validateRepositoryIsActive(methodName);

        repositoryValidator.validateUserId(repositoryName, userId, methodName);
        repositoryValidator.validateGUID(repositoryName, guidParameterName, entityGUID, methodName);

        return repositoryStore.getHomeClassifications(entityGUID);
    }


    /**
     * Remove a reference copy of the entity from the local repository.  This method can be used to
     * remove reference copies from the local cohort, repositories that have left the cohort,
     * or entities that have come from open metadata archives.
     *
     * @param userId  unique identifier for requesting server.
     * @param entityGUID  the unique identifier for the entity.
     * @param typeDefGUID  the guid of the TypeDef for the relationship - used to verify the relationship identity.
     * @param typeDefName  the name of the TypeDef for the relationship - used to verify the relationship identity.
     * @param homeMetadataCollectionId  identifier of the metadata collection that is the home to this entity.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws EntityNotKnownException the entity identified by the guid is not found in the metadata collection.
     * @throws HomeEntityException the entity belongs to the local repository so creating a reference
     *                               copy would be invalid.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public void purgeEntityReferenceCopy(String   userId,
                                         String   entityGUID,
                                         String   typeDefGUID,
                                         String   typeDefName,
                                         String   homeMetadataCollectionId) throws InvalidParameterException,
                                                                                   RepositoryErrorException,
                                                                                   EntityNotKnownException,
                                                                                   HomeEntityException,
                                                                                   UserNotAuthorizedException
    {
        final String methodName                = "purgeEntityReferenceCopy";
        final String entityParameterName       = "entityGUID";
        final String homeParameterName         = "homeMetadataCollectionId";

        /*
         * Validate parameters
         */
        this.manageReferenceInstanceParameterValidation(userId,
                                                        entityGUID,
                                                        typeDefGUID,
                                                        typeDefName,
                                                        entityParameterName,
                                                        homeMetadataCollectionId,
                                                        homeParameterName,
                                                        methodName);

        /*
         * Remove entity
         */
        try
        {
            EntityDetail entity = repositoryStore.getEntity(entityGUID);
            if (entity != null)
            {
                repositoryStore.purgeEntityFromStore(entityGUID);
            }
            else
            {
                super.reportEntityNotKnown(entityGUID, methodName);
            }
        }
        catch (EntityProxyOnlyException proxyOnlyException)
        {
            super.reportEntityNotKnown(entityGUID, methodName, proxyOnlyException);
        }
    }


    /**
     * Save the classification as a reference copy.  The id of the home metadata collection is already set up in the
     * classification.  The entity may be either a locally homed entity or a reference copy.
     *
     * @param userId unique identifier for requesting user.
     * @param entity entity that the classification is attached to.
     * @param classification classification to save.
     *
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                characteristics in the TypeDef for this classification type.
     * @throws TypeErrorException the requested type is not known, or not supported in the metadata repository
     *                            hosting the metadata collection.
     */
    @Override
    public void saveClassificationReferenceCopy(String         userId,
                                                EntityDetail   entity,
                                                Classification classification) throws InvalidParameterException,
                                                                                      RepositoryErrorException,
                                                                                      TypeErrorException,
                                                                                      PropertyErrorException
    {
        final String  methodName = "saveClassificationReferenceCopy";
        final String  classificationParameterName = "classification";
        final String  propertiesParameterName = "classification.getProperties()";

        this.validateRepositoryConnector(methodName);
        parentConnector.validateRepositoryIsActive(methodName);

        /*
         * If the entity is a later version than the stored entity, it is updated.
         */
        repositoryStore.addEntityToStore(entity);

        EntityProxy retrievedEntity = repositoryStore.getEntityProxy(entity.getGUID(), null);

        if (retrievedEntity != null)
        {
            try
            {
                repositoryValidator.validateEntityIsNotDeleted(repositoryName, retrievedEntity, methodName);

                repositoryValidator.validateInstanceType(repositoryName, entity);

                InstanceType entityType = entity.getType();

                repositoryValidator.validateClassification(repositoryName,
                                                           classificationParameterName,
                                                           classification.getName(),
                                                           entityType.getTypeDefName(),
                                                           methodName);

                repositoryValidator.validateClassificationProperties(repositoryName,
                                                                     classification.getName(),
                                                                     propertiesParameterName,
                                                                     classification.getProperties(),
                                                                     methodName);

                repositoryStore.saveClassification(entity.getGUID(),classification);
            }
            catch (EntityNotKnownException error)
            {
                // Ignore since the entity has been removed since the classification was added
            }
            catch (ClassificationErrorException error)
            {
                throw new TypeErrorException(error);
            }
        }
    }



    /**
     * Save the classification as a reference copy.  The id of the home metadata collection is already set up in the
     * classification.  The entity may be either a locally homed entity or a reference copy.
     *
     * @param userId unique identifier for requesting user.
     * @param entityProxy entity that the classification is attached to.
     * @param classification classification to save.
     *
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                characteristics in the TypeDef for this classification type.
     * @throws TypeErrorException the requested type is not known, or not supported in the metadata repository
     *                            hosting the metadata collection.
     */
    @Override
    public void saveClassificationReferenceCopy(String         userId,
                                                EntityProxy    entityProxy,
                                                Classification classification) throws InvalidParameterException,
                                                                                      RepositoryErrorException,
                                                                                      TypeErrorException,
                                                                                      PropertyErrorException
    {
        final String  methodName = "saveClassificationReferenceCopy(proxy)";

        this.validateRepositoryConnector(methodName);
        parentConnector.validateRepositoryIsActive(methodName);

        repositoryStore.addEntityProxyToStore(entityProxy);
        repositoryStore.saveClassification(entityProxy.getGUID(), classification);
    }


    /**
     * Remove the reference copy of the classification from the local repository. This method can be used to
     * remove reference copies from the local cohort, repositories that have left the cohort,
     * or relationships that have come from open metadata archives.
     *
     * @param userId unique identifier for requesting user.
     * @param entity entity that the classification is attached to.
     * @param classification classification to purge.
     *
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws TypeErrorException the requested type is not known, or not supported in the metadata repository
     *                            hosting the metadata collection.
     */
    @Override
    public  void purgeClassificationReferenceCopy(String         userId,
                                                  EntityDetail   entity,
                                                  Classification classification) throws TypeErrorException,
                                                                                        RepositoryErrorException
    {
        final String methodName = "purgeClassificationReferenceCopy";

        this.validateRepositoryConnector(methodName);
        parentConnector.validateRepositoryIsActive(methodName);

        repositoryStore.removeClassificationFromEntity(entity.getGUID(), classification.getName());
    }


    /**
     * Remove the reference copy of the classification from the local repository. This method can be used to
     * remove reference copies from the local cohort, repositories that have left the cohort,
     * or relationships that have come from open metadata archives.
     *
     * @param userId unique identifier for requesting user.
     * @param entityProxy entity that the classification is attached to.
     * @param classification classification to purge.
     *
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                characteristics in the TypeDef for this classification type.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     * @throws TypeErrorException the requested type is not known, or not supported in the metadata repository
     *                            hosting the metadata collection.
     * @throws EntityConflictException the new entity conflicts with an existing entity.
     * @throws InvalidEntityException the new entity has invalid contents.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     * @throws FunctionNotSupportedException the repository does not support maintenance of metadata.
     */
    @Override
    public  void purgeClassificationReferenceCopy(String         userId,
                                                  EntityProxy    entityProxy,
                                                  Classification classification) throws InvalidParameterException,
                                                                                        TypeErrorException,
                                                                                        PropertyErrorException,
                                                                                        EntityConflictException,
                                                                                        InvalidEntityException,
                                                                                        RepositoryErrorException,
                                                                                        UserNotAuthorizedException,
                                                                                        FunctionNotSupportedException
    {
        final String methodName = "purgeClassificationReferenceCopy (proxy)";

        this.validateRepositoryConnector(methodName);
        parentConnector.validateRepositoryIsActive(methodName);

        repositoryStore.removeClassificationFromEntity(entityProxy.getGUID(), classification.getName());
    }


    /**
     * Save the relationship as a reference copy.  The id of the home metadata collection is already set up in the
     * relationship.
     *
     * @param userId  unique identifier for requesting server.
     * @param relationship  relationship to save.
     * @throws InvalidParameterException the relationship is null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws TypeErrorException the requested type is not known, or not supported in the metadata repository
     *                            hosting the metadata collection.
     * @throws EntityNotKnownException one of the entities identified by the relationship is not found in the
     *                                   metadata collection.
     * @throws PropertyErrorException one or more of the requested properties are not defined, or have different
     *                                  characteristics in the TypeDef for this relationship's type.
     * @throws HomeRelationshipException the relationship belongs to the local repository so creating a reference
     *                                     copy would be invalid.
     * @throws RelationshipConflictException the new relationship conflicts with an existing relationship.
     * @throws InvalidRelationshipException the new relationship has invalid contents.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public void saveRelationshipReferenceCopy(String         userId,
                                              Relationship   relationship) throws InvalidParameterException,
                                                                                  RepositoryErrorException,
                                                                                  TypeErrorException,
                                                                                  EntityNotKnownException,
                                                                                  PropertyErrorException,
                                                                                  HomeRelationshipException,
                                                                                  RelationshipConflictException,
                                                                                  InvalidRelationshipException,
                                                                                  UserNotAuthorizedException
    {
        final String  methodName = "saveRelationshipReferenceCopy";
        final String  instanceParameterName = "relationship";

        /*
         * Validate parameters
         */
        super.referenceInstanceParameterValidation(userId, relationship, instanceParameterName, methodName);

        /*
         * validate repository and instance
         */
        parentConnector.validateRepositoryIsActive(methodName);
        repositoryValidator.validateReferenceInstanceHeader(repositoryName,
                                                            metadataCollectionId,
                                                            instanceParameterName,
                                                            relationship,
                                                            auditLog,
                                                            methodName);

        TypeDef  typeDef = repositoryHelper.getTypeDef(repositoryName, instanceParameterName, relationship.getType().getTypeDefGUID(), methodName);

        repositoryValidator.validatePropertiesForType(repositoryName,
                                                      instanceParameterName,
                                                      typeDef,
                                                      relationship.getProperties(),
                                                      methodName);

        repositoryStore.addEntityProxyToStore(relationship.getEntityOneProxy());
        repositoryStore.addEntityProxyToStore(relationship.getEntityTwoProxy());
        repositoryStore.addRelationshipToStore(relationship);
    }


    /**
     * Remove the reference copy of the relationship from the local repository. This method can be used to
     * remove reference copies from the local cohort, repositories that have left the cohort,
     * or relationships that have come from open metadata archives.
     *
     * @param userId unique identifier for requesting server.
     * @param relationshipGUID the unique identifier for the relationship.
     * @param typeDefGUID the guid of the TypeDef for the relationship - used to verify the relationship identity.
     * @param typeDefName the name of the TypeDef for the relationship - used to verify the relationship identity.
     * @param homeMetadataCollectionId unique identifier for the home repository for this relationship.
     * @throws InvalidParameterException one of the parameters is invalid or null.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     * @throws RelationshipNotKnownException the relationship identifier is not recognized.
     * @throws HomeRelationshipException the relationship belongs to the local repository so creating a reference
     *                                     copy would be invalid.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public void purgeRelationshipReferenceCopy(String   userId,
                                               String   relationshipGUID,
                                               String   typeDefGUID,
                                               String   typeDefName,
                                               String   homeMetadataCollectionId) throws InvalidParameterException,
                                                                                         RepositoryErrorException,
                                                                                         RelationshipNotKnownException,
                                                                                         HomeRelationshipException,
                                                                                         UserNotAuthorizedException
    {
        final String methodName                = "purgeRelationshipReferenceCopy";
        final String relationshipParameterName = "relationshipGUID";
        final String homeParameterName         = "homeMetadataCollectionId";


        /*
         * Validate parameters
         */
        this.manageReferenceInstanceParameterValidation(userId,
                                                        relationshipGUID,
                                                        typeDefGUID,
                                                        typeDefName,
                                                        relationshipParameterName,
                                                        homeMetadataCollectionId,
                                                        homeParameterName,
                                                        methodName);

        /*
         * Purge relationship
         */
        repositoryStore.purgeRelationshipFromStore(relationshipGUID);
    }


    /**
     * Return the changes that this metadata collection stored in a period of time, oldest first.  Each change is
     * a version of an entity, relationship or classification.  The result includes the watermark to use as the
     * fromTime of the next request.  The changes are read from the versions kept in the instance tables.
     * A purge deletes every version of an instance, so a purged instance does not appear.
     *
     * @param userId unique identifier for requesting user.
     * @param fromTime the start of the period (inclusive).  Null means from the earliest change.
     * @param toTime the end of the period (exclusive).  Null means now.
     * @param maxChanges the number of changes wanted - 0 for all the changes in the period.
     * @return the changes and the next watermark
     * @throws InvalidParameterException the userId is null or the fromTime is after the toTime
     * @throws RepositoryErrorException a problem communicating with the metadata repository where the metadata collection is stored.
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation.
     */
    @Override
    public InstanceChangeList getInstanceChanges(String userId,
                                                 Date   fromTime,
                                                 Date   toTime,
                                                 int    maxChanges) throws InvalidParameterException,
                                                                           RepositoryErrorException,
                                                                           UserNotAuthorizedException
    {
        final String methodName              = "getInstanceChanges";
        final String timeRangeParameterNames = "fromTime/toTime";

        /*
         * Validate parameters
         */
        super.basicRequestValidation(userId, methodName);
        repositoryValidator.validateDateRange(repositoryName, timeRangeParameterNames, fromTime, toTime, methodName);

        /*
         * Perform operation
         */
        return InstanceChangeWindow.getChanges(fromTime,
                                               (toTime != null) ? toTime : new Date(),
                                               maxChanges,
                                               repositoryStore::getInstanceChanges);
    }
}
