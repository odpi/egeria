/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector;


import org.odpi.openmetadata.adapters.connectors.resource.jdbc.JDBCResourceConnector;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.database.DatabaseStore;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.database.QueryBuilder;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.ffdc.PostgresErrorCode;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.mappers.ClassificationMapper;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.mappers.EntityMapper;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.mappers.RelationshipMapper;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.mappers.TypeDefinitionMapper;
import org.odpi.openmetadata.adapters.repositoryservices.postgres.repositoryconnector.schema.RepositoryTable;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.OMRSDynamicTypeStore;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.MatchCriteria;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.*;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.EndMatchCriteria;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchClassifications;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.AttributeTypeDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefGallery;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.odpi.openmetadata.repositoryservices.ffdc.OMRSErrorCode;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.*;

import java.util.*;

/**
 * PostgresOMRSMetadataStore provides the PostgreSQL store for the PostgreSQL RepositoryConnector.
 * <br><br>
 * It is also the repository's dynamic type store: the type definitions defined through the API in this
 * repository are kept in the type_definition table so they can be restored when the server restarts.
 */
class PostgresOMRSMetadataStore implements OMRSDynamicTypeStore
{
    private final String                repositoryName;
    private final OMRSRepositoryHelper  repositoryHelper;
    private final String                localMetadataCollectionId;
    private final boolean               isReadOnly;
    private final Date                  defaultAsOfTime;
    private final JDBCResourceConnector jdbcResourceConnector;



    /**
     * Constructor to initialize store.
     *
     * @param repositoryName name of this repository
     * @param repositoryHelper helper
     * @param localMetadataCollectionId metadata collection Id for this repository
     * @param isReadOnly should the repository run in readOnly mode?
     * @param defaultAsOfTime what is the default value for asOfTime?
     * @param jdbcResourceConnector connector to access the database
     */
    PostgresOMRSMetadataStore(String                repositoryName,
                              OMRSRepositoryHelper  repositoryHelper,
                              String                localMetadataCollectionId,
                              boolean               isReadOnly,
                              Date                  defaultAsOfTime,
                              JDBCResourceConnector jdbcResourceConnector)
    {
        this.repositoryName = repositoryName;
        this.repositoryHelper = repositoryHelper;
        this.localMetadataCollectionId = localMetadataCollectionId;
        this.isReadOnly = isReadOnly;
        this.defaultAsOfTime = defaultAsOfTime;
        this.jdbcResourceConnector = jdbcResourceConnector;
    }


    /**
     * Return the entity identified by the guid.
     *
     * @param guid - unique identifier for the entity
     * @return entity object
     * @throws RepositoryErrorException problem forming entity
     * @throws  EntityProxyOnlyException not a full entity
     */
    EntityDetail  getEntity(String guid) throws RepositoryErrorException,
                                                EntityProxyOnlyException
    {
        return this.getEntity(guid, null);
    }


    /**
     * Return the entity identified by the guid.
     *
     * @param guid - unique identifier for the entity
     * @param asOfTime the time used to determine which version of the entity that is desired.
     * @return entity object
     * @throws RepositoryErrorException problem forming entity proxy
     * @throws  EntityProxyOnlyException not a full entity
     */
    EntityDetail  getEntity(String guid,
                            Date   asOfTime) throws RepositoryErrorException,
                                                    EntityProxyOnlyException
    {
        final String methodName = "getEntity";
        final String guidParameterName = "guid";

        EntityMapper storedEntity;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            storedEntity = databaseStore.getEntityFromStore(guid, getAsOfTime(asOfTime));
        }

        if (storedEntity != null)
        {
            if (storedEntity.isProxy())
            {
                throw new EntityProxyOnlyException(OMRSErrorCode.ENTITY_PROXY_ONLY.getMessageDefinition(guid,
                                                                                                        repositoryName,
                                                                                                        guidParameterName,
                                                                                                        methodName),
                                                   this.getClass().getName(),
                                                   methodName);
            }

            return storedEntity.getEntityDetail();
        }

        return null;
    }


    /**
     * Insert the defaultAsOfTime if the caller has passed null.
     *
     * @param suppliedAsOfTime value from caller
     * @return date
     */
    private Date getAsOfTime(Date suppliedAsOfTime)
    {
        if (suppliedAsOfTime == null)
        {
            return defaultAsOfTime;
        }

        return suppliedAsOfTime;
    }


    /**
     * Return the entity identified by the guid.
     *
     * @param guid - unique identifier for the entity
     * @return entity object
     * @throws RepositoryErrorException problem forming entity proxy
     */
    EntitySummary  getEntitySummary(String guid) throws RepositoryErrorException
    {
        EntityMapper storedEntity;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            storedEntity = databaseStore.getEntityFromStore(guid, getAsOfTime(null));
        }

        if (storedEntity != null)
        {
            if (storedEntity.getEntityDetail() != null)
            {
                return storedEntity.getEntityDetail();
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
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @return entity proxy object
     * @throws RepositoryErrorException problem forming entity proxy
     */
    EntityProxy  getEntityProxy(String guid, Date asOfTime) throws RepositoryErrorException
    {
        EntityMapper storedEntity;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            storedEntity = databaseStore.getEntityFromStore(guid, getAsOfTime(asOfTime));
        }

        if (storedEntity != null)
        {
            return storedEntity.getEntityProxy();
        }

        return null;
    }


    /**
     * Return a list of entities whose string based property values match the search criteria.
     *
     * @param entityTypeGUID  GUID of the type of entity to search for. Null means all types will
     *                       be searched (could be slow so not recommended).
     * @param searchString String used to match against any of the String property values
     *                       within entity instances of the specified type(s).
     * @param startsWith true if the search should be for strings that start with the search string
     * @param endsWith true if the search should be for strings that end with the search string
     * @param ignoreCase true if the search should be case-insensitive
     * @param fromEntityElement  the starting element number of the entities to return.
     *                                This is used when retrieving elements
     *                                beyond the first page of results. Zero means start from the first element.
     * @param limitResultsByStatus  By default, entities in all non-DELETED statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values except DELETED.
     * @param limitResultsByClassification  List of classifications that must be present on all returned entities.
     * @param asOfTime  Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty  String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder  Enum defining how the results should be ordered.
     * @param pageSize  the maximum number of result entities that can be returned on this request.  Zero means
     *                 unrestricted return results size.
     * @return a list of entities matching the supplied criteria - null means no matching entities in the metadata
     * collection.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     */
    List<EntityDetail> findEntitiesByPropertyValue(String                entityTypeGUID,
                                                   String                searchString,
                                                   boolean               startsWith,
                                                   boolean               endsWith,
                                                   boolean               ignoreCase,
                                                   int                   fromEntityElement,
                                                   List<InstanceStatus>  limitResultsByStatus,
                                                   List<String>          limitResultsByClassification,
                                                   Date                  asOfTime,
                                                   String                sequencingProperty,
                                                   SequencingOrder       sequencingOrder,
                                                   int                   pageSize) throws RepositoryErrorException
    {
        final String entityTypeGUIDParameterName = "entityTypeGUID";

        QueryBuilder entityQueryBuilder = new QueryBuilder(RepositoryTable.ENTITY.getTableName(),
                                                           RepositoryTable.ENTITY_ATTRIBUTE_VALUE.getTableName(),
                                                           repositoryHelper,
                                                           repositoryName);

        entityQueryBuilder.setTypeGUID(entityTypeGUID, entityTypeGUIDParameterName);
        entityQueryBuilder.setSearchString(searchString, startsWith, endsWith, ignoreCase);
        entityQueryBuilder.setLimitResultsByStatus(limitResultsByStatus);
        entityQueryBuilder.setAsOfTime(asOfTime);
        entityQueryBuilder.setSequencingOrder(sequencingOrder, sequencingProperty);
        entityQueryBuilder.setPaging(fromEntityElement, pageSize);

        QueryBuilder classificationQueryBuilder = null;

        if ((limitResultsByClassification != null) && (! limitResultsByClassification.isEmpty()))
        {
            classificationQueryBuilder = new QueryBuilder(RepositoryTable.CLASSIFICATION.getTableName(),
                                                          RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getTableName(),
                                                          repositoryHelper,
                                                          repositoryName);

            classificationQueryBuilder.setLimitResultsByClassification(limitResultsByClassification);
            classificationQueryBuilder.setAsOfTime(asOfTime);
        }

        List<EntityMapper> entityMappers;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            entityMappers = databaseStore.retrieveEntitiesByProperties(entityQueryBuilder,
                                                                      classificationQueryBuilder,
                                                                      asOfTime);
        }

        return this.getEntitiesFromMappers(entityMappers);
    }


    /**
     * Return a list of entities that match the supplied properties according to the match criteria.  The results
     * can be returned over many pages.
     *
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
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     */
    List<EntityDetail> findEntitiesByProperty(String                    entityTypeGUID,
                                              InstanceProperties        matchProperties,
                                              MatchCriteria             matchCriteria,
                                              int                       fromEntityElement,
                                              List<InstanceStatus>      limitResultsByStatus,
                                              List<String>              limitResultsByClassification,
                                              Date                      asOfTime,
                                              String                    sequencingProperty,
                                              SequencingOrder           sequencingOrder,
                                              int                       pageSize) throws RepositoryErrorException
    {
        final String entityTypeGUIDParameterName = "entityTypeGUID";

        QueryBuilder entityQueryBuilder = new QueryBuilder(RepositoryTable.ENTITY.getTableName(),
                                                           RepositoryTable.ENTITY_ATTRIBUTE_VALUE.getTableName(),
                                                           repositoryHelper,
                                                           repositoryName);

        entityQueryBuilder.setTypeGUID(entityTypeGUID, entityTypeGUIDParameterName);
        entityQueryBuilder.setMatchProperties(matchProperties,
                                              matchCriteria);
        entityQueryBuilder.setLimitResultsByStatus(limitResultsByStatus);
        entityQueryBuilder.setAsOfTime(asOfTime);
        entityQueryBuilder.setSequencingOrder(sequencingOrder, sequencingProperty);
        entityQueryBuilder.setPaging(fromEntityElement, pageSize);

        QueryBuilder classificationQueryBuilder = null;

        if ((limitResultsByClassification != null) && (! limitResultsByClassification.isEmpty()))
        {
            classificationQueryBuilder = new QueryBuilder(RepositoryTable.CLASSIFICATION.getTableName(),
                                                          RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getTableName(),
                                                          repositoryHelper,
                                                          repositoryName);

            classificationQueryBuilder.setLimitResultsByClassification(limitResultsByClassification);
            classificationQueryBuilder.setAsOfTime(asOfTime);
        }

        List<EntityMapper> entityMappers;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            entityMappers = databaseStore.retrieveEntitiesByProperties(entityQueryBuilder,
                                                                      classificationQueryBuilder,
                                                                      asOfTime);
        }

        return this.getEntitiesFromMappers(entityMappers);
    }


    /**
     * Return a list of entities that match the supplied criteria.  The results can be returned over many pages.
     *
     * @param entityTypeGUID String unique identifier for the entity type of interest (null means any entity type).
     * @param entitySubtypeGUIDs optional list of the unique identifiers (guids) for subtypes of the entityTypeGUID to
     *                           include in (or, if skipSubtypes is true, exclude from) the search results. Null means all subtypes.
     * @param skipSubtypes if true, entitySubtypeGUIDs is treated as the list of subtypes to exclude from the search
     *                     results rather than the only subtypes to include.  Ignored if entitySubtypeGUIDs is null.
     * @param matchProperties Optional list of entity property conditions to match.
     * @param fromEntityElement the starting element number of the entities to return.
     *                                This is used when retrieving elements
     *                                beyond the first page of results. Zero means start from the first element.
     * @param limitResultsByStatus By default, entities in all non-DELETED statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values except DELETED.
     * @param matchClassifications Optional list of entity classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the entity property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param pageSize the maximum number of result entities that can be returned on this request.  Zero means
     *                 unrestricted return results size.
     * @return a list of entities matching the supplied criteria; null means no matching entities in the metadata
     * collection.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     */
    List<EntityDetail> findEntities(String                    entityTypeGUID,
                                    List<String>              entitySubtypeGUIDs,
                                    boolean                   skipSubtypes,
                                    SearchProperties          matchProperties,
                                    int                       fromEntityElement,
                                    List<InstanceStatus>      limitResultsByStatus,
                                    SearchClassifications     matchClassifications,
                                    Date                      asOfTime,
                                    String                    sequencingProperty,
                                    SequencingOrder           sequencingOrder,
                                    int                       pageSize) throws RepositoryErrorException
    {
        final String entityTypeGUIDParameterName = "entityTypeGUID";
        final String entitySubtypeGUIDsParameterName = "entitySubtypeGUIDs";

        QueryBuilder entityQueryBuilder = new QueryBuilder(RepositoryTable.ENTITY.getTableName(),
                                                           RepositoryTable.ENTITY_ATTRIBUTE_VALUE.getTableName(),
                                                           repositoryHelper,
                                                           repositoryName);
        QueryBuilder classificationQueryBuilder = null;

        entityQueryBuilder.setTypeGUID(entityTypeGUID, entityTypeGUIDParameterName, entitySubtypeGUIDs, skipSubtypes, entitySubtypeGUIDsParameterName);
        entityQueryBuilder.setSearchProperties(matchProperties);
        entityQueryBuilder.setLimitResultsByStatus(limitResultsByStatus);
        entityQueryBuilder.setAsOfTime(asOfTime);
        entityQueryBuilder.setSequencingOrder(sequencingOrder, sequencingProperty);
        entityQueryBuilder.setPaging(fromEntityElement, pageSize);

        if (matchClassifications != null)
        {
            classificationQueryBuilder = new QueryBuilder(RepositoryTable.CLASSIFICATION.getTableName(),
                                                          RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getTableName(),
                                                          repositoryHelper,
                                                          repositoryName);

            classificationQueryBuilder.setSearchClassifications(matchClassifications);
            classificationQueryBuilder.setAsOfTime(asOfTime);
        }

        List<EntityMapper> entityMappers;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            entityMappers = databaseStore.retrieveEntitiesByProperties(entityQueryBuilder,
                                                                      classificationQueryBuilder,
                                                                      asOfTime);
        }

        return this.getEntitiesFromMappers(entityMappers);
    }


    /**
     * Bring the stored supertype chains of a type up to date after a patch has moved it in the type hierarchy.
     * See DatabaseStore.repairSuperTypeChains() for what is rewritten and why.
     *
     * @param typeName the type whose supertypes have changed
     * @param superTypeChain the type's new supertypes, outermost last
     * @throws RepositoryErrorException problem communicating with the database
     */
    void repairSuperTypeChains(String       typeName,
                               List<String> superTypeChain) throws RepositoryErrorException
    {
        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            int repairCount = databaseStore.repairSuperTypeChains(typeName, superTypeChain);

            if (repairCount > 0)
            {
                databaseStore.commit();
            }
        }
    }


    /**
     * Bring every stored supertype chain that no longer matches the type system up to date.  This is what a
     * server runs at start-up, once the types are loaded; see DatabaseStore.repairSuperTypeChains() for what is
     * rewritten and why it needs no knowledge of which types have moved.
     * <br><br>
     * A read-only repository is left alone.  It cannot be written to, and the chains it holds are the
     * responsibility of whoever does own them.
     *
     * @return number of distinct chains rewritten - zero for a repository that is already correct
     * @throws RepositoryErrorException problem communicating with the database
     */
    int repairSuperTypeChains() throws RepositoryErrorException
    {
        if (isReadOnly)
        {
            return 0;
        }

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            int repairCount = databaseStore.repairSuperTypeChains();

            if (repairCount > 0)
            {
                databaseStore.commit();
            }

            return repairCount;
        }
    }


    /**
     * Return a count of the entities that match the supplied criteria.  This has the same search semantics as
     * findEntities(), but issues an efficient database COUNT query rather than fetching and mapping every
     * matching row.
     *
     * @param entityTypeGUID String unique identifier for the entity type of interest (null means any entity type).
     * @param entitySubtypeGUIDs optional list of the unique identifiers (guids) for subtypes of the entityTypeGUID to
     *                           include in (or, if skipSubtypes is true, exclude from) the search results. Null means all subtypes.
     * @param skipSubtypes if true, entitySubtypeGUIDs is treated as the list of subtypes to exclude from the search
     *                     results rather than the only subtypes to include.  Ignored if entitySubtypeGUIDs is null.
     * @param matchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all non-DELETED statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values except DELETED.
     * @param matchClassifications Optional list of entity classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @return count of entities matching the supplied criteria.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     */
    long countEntities(String                    entityTypeGUID,
                       List<String>              entitySubtypeGUIDs,
                       boolean                   skipSubtypes,
                       SearchProperties          matchProperties,
                       List<InstanceStatus>      limitResultsByStatus,
                       SearchClassifications     matchClassifications,
                       Date                      asOfTime) throws RepositoryErrorException
    {
        final String entityTypeGUIDParameterName = "entityTypeGUID";
        final String entitySubtypeGUIDsParameterName = "entitySubtypeGUIDs";

        QueryBuilder entityQueryBuilder = new QueryBuilder(RepositoryTable.ENTITY.getTableName(),
                                                           RepositoryTable.ENTITY_ATTRIBUTE_VALUE.getTableName(),
                                                           repositoryHelper,
                                                           repositoryName);
        QueryBuilder classificationQueryBuilder = null;

        entityQueryBuilder.setTypeGUID(entityTypeGUID, entityTypeGUIDParameterName, entitySubtypeGUIDs, skipSubtypes, entitySubtypeGUIDsParameterName);
        entityQueryBuilder.setSearchProperties(matchProperties);
        entityQueryBuilder.setLimitResultsByStatus(limitResultsByStatus);
        entityQueryBuilder.setAsOfTime(asOfTime);

        if (matchClassifications != null)
        {
            classificationQueryBuilder = new QueryBuilder(RepositoryTable.CLASSIFICATION.getTableName(),
                                                          RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getTableName(),
                                                          repositoryHelper,
                                                          repositoryName);

            classificationQueryBuilder.setSearchClassifications(matchClassifications);
            classificationQueryBuilder.setAsOfTime(asOfTime);
        }

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            return databaseStore.countEntitiesByProperties(entityQueryBuilder, classificationQueryBuilder, localMetadataCollectionId);
        }
    }


    /**
     * Return a list of entities that have the requested type of classifications attached.
     *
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
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     */
    List<EntityDetail> findEntitiesByClassification(String                    entityTypeGUID,
                                                    String                    classificationName,
                                                    InstanceProperties        matchClassificationProperties,
                                                    MatchCriteria             matchCriteria,
                                                    int                       fromEntityElement,
                                                    List<InstanceStatus>      limitResultsByStatus,
                                                    Date                      asOfTime,
                                                    String                    sequencingProperty,
                                                    SequencingOrder           sequencingOrder,
                                                    int                       pageSize) throws RepositoryErrorException
    {
        final String entityTypeGUIDParameterName = "entityTypeGUID";

        QueryBuilder entityQueryBuilder = new QueryBuilder(RepositoryTable.ENTITY.getTableName(),
                                                           RepositoryTable.ENTITY_ATTRIBUTE_VALUE.getTableName(),
                                                           repositoryHelper,
                                                           repositoryName);
        QueryBuilder classificationQueryBuilder = new QueryBuilder(RepositoryTable.CLASSIFICATION.getTableName(),
                                                                   RepositoryTable.CLASSIFICATION_ATTRIBUTE_VALUE.getTableName(),
                                                                   repositoryHelper,
                                                                   repositoryName);

        entityQueryBuilder.setTypeGUID(entityTypeGUID, entityTypeGUIDParameterName);
        entityQueryBuilder.setLimitResultsByStatus(limitResultsByStatus);
        entityQueryBuilder.setAsOfTime(asOfTime);
        entityQueryBuilder.setSequencingOrder(sequencingOrder, sequencingProperty);
        entityQueryBuilder.setPaging(fromEntityElement, pageSize);

        classificationQueryBuilder.setLimitResultsByClassification(Collections.singletonList(classificationName));
        classificationQueryBuilder.setMatchProperties(matchClassificationProperties, matchCriteria);
        classificationQueryBuilder.setAsOfTime(asOfTime);

        List<EntityMapper> entityMappers;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            entityMappers = databaseStore.retrieveEntitiesByProperties(entityQueryBuilder,
                                                                      classificationQueryBuilder,
                                                                      asOfTime);
        }

        return this.getEntitiesFromMappers(entityMappers);
    }


    /**
     * Convert a list of entity mappers into a list of entity.
     *
     * @param entityMappers mappers containing information retrieved from the database (or not)
     * @return list of entity details or null
     * @throws RepositoryErrorException problem mapping results from the database
     */
    private List<EntityDetail> getEntitiesFromMappers(List<EntityMapper> entityMappers) throws RepositoryErrorException
    {
        if (entityMappers != null)
        {
            List<EntityDetail>  entityDetails = new ArrayList<>();

            for (EntityMapper entityMapper : entityMappers)
            {
                if (entityMapper != null)
                {
                    /*
                     * Ignore entity proxies.  The test has to be isProxy(): getEntityDetail() builds an
                     * EntityDetail out of whatever row it was given and only fails when there is no row at
                     * all, so it never answers null for a proxy and a null check here passed every one of
                     * them through.  A proxy stands in for an entity another repository homes, and returning
                     * it as though this repository held the entity itself makes findEntities() disagree with
                     * countEntities() - which counts only what this repository homes or replicates - and the
                     * conformance suite fails the pair against each other.
                     */
                    if (! entityMapper.isProxy())
                    {
                        EntityDetail entityDetail = entityMapper.getEntityDetail();

                        if (entityDetail != null)
                        {
                            entityDetails.add(entityDetail);
                        }
                    }
                }
            }

            if (! entityDetails.isEmpty())
            {
                return entityDetails;
            }
        }

        return null;
    }


    /**
     * Return the relationship identified by the guid.
     *
     * @param guid - unique identifier for the relationship
     * @return relationship object
     * @throws RepositoryErrorException problem forming entity proxy
     */
    Relationship getRelationship(String guid) throws RepositoryErrorException
    {
        RelationshipMapper storedRelationship;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            storedRelationship = databaseStore.getRelationshipFromStore(guid, getAsOfTime(null));
        }

        if (storedRelationship != null)
        {
            return storedRelationship.getRelationship();
        }

        return null;
    }


    /**
     * Return the relationship identified by the guid.
     *
     * @param guid - unique identifier for the relationship
     * @param asOfTime the time used to determine which version of the entity that is desired.
     * @return relationship object
     * @throws RepositoryErrorException problem forming entity proxy
     */
    Relationship  getRelationship(String guid,
                                  Date   asOfTime) throws RepositoryErrorException
    {
        RelationshipMapper storedRelationship;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            storedRelationship = databaseStore.getRelationshipFromStore(guid, asOfTime);
        }

        if (storedRelationship != null)
        {
            return storedRelationship.getRelationship();
        }

        return null;
    }


    /**
     * Return the relationships for a specific entity.
     *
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
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     */
    List<Relationship> getRelationshipsForEntity(String                     entityGUID,
                                                 String                     relationshipTypeGUID,
                                                 int                        fromRelationshipElement,
                                                 List<InstanceStatus>       limitResultsByStatus,
                                                 Date                       asOfTime,
                                                 String                     sequencingProperty,
                                                 SequencingOrder            sequencingOrder,
                                                 int                        pageSize) throws RepositoryErrorException
    {
        final String relationshipTypeGUIDParameterName = "relationshipTypeGUID";

        QueryBuilder queryBuilder = new QueryBuilder(RepositoryTable.RELATIONSHIP.getTableName(),
                                                     RepositoryTable.RELATIONSHIP_ATTRIBUTE_VALUE.getTableName(),
                                                     repositoryHelper,
                                                     repositoryName);

        queryBuilder.setTypeGUID(relationshipTypeGUID, relationshipTypeGUIDParameterName);
        queryBuilder.setLimitResultsByStatus(limitResultsByStatus);
        queryBuilder.setAsOfTime(asOfTime);
        queryBuilder.setSequencingOrder(sequencingOrder, sequencingProperty);
        queryBuilder.setPaging(fromRelationshipElement, pageSize);
        queryBuilder.setRelationshipEndGUID(entityGUID);

        List<RelationshipMapper> storedRelationships;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            storedRelationships = databaseStore.retrieveRelationships(queryBuilder, getAsOfTime(asOfTime));
        }

        return getRelationshipsFromMappers(storedRelationships);
    }


    /**
     * Convert a list of relationship mappers into a list of relationships.
     *
     * @param relationshipMappers mappers containing information retrieved from the database (or not)
     * @return list of relationships or null
     * @throws RepositoryErrorException problem mapping results from the database
     */
    private List<Relationship> getRelationshipsFromMappers(List<RelationshipMapper> relationshipMappers) throws RepositoryErrorException
    {
        if (relationshipMappers != null)
        {
            List<Relationship>  relationships = new ArrayList<>();

            for (RelationshipMapper relationshipMapper : relationshipMappers)
            {
                if (relationshipMapper != null)
                {
                    relationships.add(relationshipMapper.getRelationship());
                }
            }

            if (! relationships.isEmpty())
            {
                return relationships;
            }
        }

        return null;
    }


    /**
     * Return a list of relationships that match the requested conditions.  The results can be received as a series of
     * pages.
     *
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
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     */
    List<Relationship> findRelationships(String                    relationshipTypeGUID,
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
                                         int                       pageSize) throws RepositoryErrorException
    {
        final String relationshipTypeGUIDParameterName = "relationshipTypeGUID";
        final String relationshipSubtypeGUIDsParameterName = "relationshipSubtypeGUIDs";

        QueryBuilder queryBuilder = new QueryBuilder(RepositoryTable.RELATIONSHIP.getTableName(),
                                                     RepositoryTable.RELATIONSHIP_ATTRIBUTE_VALUE.getTableName(),
                                                     repositoryHelper,
                                                     repositoryName);

        queryBuilder.setTypeGUID(relationshipTypeGUID, relationshipTypeGUIDParameterName, relationshipSubtypeGUIDs, skipSubtypes, relationshipSubtypeGUIDsParameterName);
        queryBuilder.setRelationshipEndCriteria(end1EntityGUIDs, end1EntityTypeGUID, end2EntityGUIDs, end2EntityTypeGUID, endMatchCriteria);
        queryBuilder.setSearchProperties(matchProperties);
        queryBuilder.setLimitResultsByStatus(limitResultsByStatus);
        queryBuilder.setAsOfTime(asOfTime);
        queryBuilder.setSequencingOrder(sequencingOrder, sequencingProperty);
        queryBuilder.setPaging(fromRelationshipElement, pageSize);

        List<RelationshipMapper> storedRelationships;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            storedRelationships = databaseStore.retrieveRelationshipsByProperties(queryBuilder, asOfTime);
        }

        return getRelationshipsFromMappers(storedRelationships);
    }


    /**
     * Return a count of the relationships that match the requested conditions.  This has the same search semantics
     * as findRelationships(), but issues an efficient database COUNT query rather than fetching and mapping every
     * matching row.
     *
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
     * @param limitResultsByStatus By default, relationships in all non-DELETED statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values except DELETED.
     * @param asOfTime Requests a historical query of the relationships for the entity.  Null means return the
     *                 present values.
     * @return count of relationships matching the supplied criteria.
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     */
    long countRelationships(String                    relationshipTypeGUID,
                            List<String>              relationshipSubtypeGUIDs,
                            boolean                   skipSubtypes,
                            List<String>              end1EntityGUIDs,
                            String                    end1EntityTypeGUID,
                            List<String>              end2EntityGUIDs,
                            String                    end2EntityTypeGUID,
                            EndMatchCriteria          endMatchCriteria,
                            SearchProperties          matchProperties,
                            List<InstanceStatus>      limitResultsByStatus,
                            Date                      asOfTime) throws RepositoryErrorException
    {
        final String relationshipTypeGUIDParameterName = "relationshipTypeGUID";
        final String relationshipSubtypeGUIDsParameterName = "relationshipSubtypeGUIDs";

        QueryBuilder queryBuilder = new QueryBuilder(RepositoryTable.RELATIONSHIP.getTableName(),
                                                     RepositoryTable.RELATIONSHIP_ATTRIBUTE_VALUE.getTableName(),
                                                     repositoryHelper,
                                                     repositoryName);

        queryBuilder.setTypeGUID(relationshipTypeGUID, relationshipTypeGUIDParameterName, relationshipSubtypeGUIDs, skipSubtypes, relationshipSubtypeGUIDsParameterName);
        queryBuilder.setRelationshipEndCriteria(end1EntityGUIDs, end1EntityTypeGUID, end2EntityGUIDs, end2EntityTypeGUID, endMatchCriteria);
        queryBuilder.setSearchProperties(matchProperties);
        queryBuilder.setLimitResultsByStatus(limitResultsByStatus);
        queryBuilder.setAsOfTime(asOfTime);

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            return databaseStore.countRelationshipsByProperties(queryBuilder, localMetadataCollectionId);
        }
    }


    /**
     * Return a list of relationships that match the requested properties by the matching criteria.   The results
     * can be received as a series of pages.
     *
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
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                    the metadata collection is stored.
     */
    List<Relationship> findRelationshipsByProperty(String                    relationshipTypeGUID,
                                                   InstanceProperties        matchProperties,
                                                   MatchCriteria             matchCriteria,
                                                   int                       fromRelationshipElement,
                                                   List<InstanceStatus>      limitResultsByStatus,
                                                   Date                      asOfTime,
                                                   String                    sequencingProperty,
                                                   SequencingOrder           sequencingOrder,
                                                   int                       pageSize) throws RepositoryErrorException
    {
        final String relationshipTypeGUIDParameterName = "relationshipTypeGUID";

        QueryBuilder queryBuilder = new QueryBuilder(RepositoryTable.RELATIONSHIP.getTableName(),
                                                     RepositoryTable.RELATIONSHIP_ATTRIBUTE_VALUE.getTableName(),
                                                     repositoryHelper,
                                                     repositoryName);

        queryBuilder.setTypeGUID(relationshipTypeGUID, relationshipTypeGUIDParameterName);
        queryBuilder.setMatchProperties(matchProperties,
                                        matchCriteria);
        queryBuilder.setLimitResultsByStatus(limitResultsByStatus);
        queryBuilder.setAsOfTime(asOfTime);
        queryBuilder.setSequencingOrder(sequencingOrder, sequencingProperty);
        queryBuilder.setPaging(fromRelationshipElement, pageSize);

        List<RelationshipMapper> storedRelationships;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            storedRelationships = databaseStore.retrieveRelationshipsByProperties(queryBuilder, asOfTime);
        }

        return getRelationshipsFromMappers(storedRelationships);
    }


    /**
     * Return a list of relationships whose string based property values match the search criteria.
     *
     * @param relationshipTypeGUID GUID of the type of entity to search for. Null means all types will
     *                       be searched (could be slow so not recommended).
     * @param searchString String used to match against any of the String property values
     *                       within the relationship instances of the specified type(s).
     * @param startsWith true if the search should be for strings that start with the search string
     * @param endsWith true if the search should be for strings that end with the search string
     * @param ignoreCase true if the search should be case-insensitive
     * @param fromRelationshipElement Element number of the results to skip to when building the results list
     *                                to return.  Zero means begin at the start of the results.  This is used
     *                                to retrieve the results over a number of pages.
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
     * @throws RepositoryErrorException a problem communicating with the metadata repository where
     *                                  the metadata collection is stored.
     */
    List<Relationship> findRelationshipsByPropertyValue(String                    relationshipTypeGUID,
                                                        String                    searchString,
                                                        boolean                   startsWith,
                                                        boolean                   endsWith,
                                                        boolean                   ignoreCase,
                                                        int                       fromRelationshipElement,
                                                        List<InstanceStatus>      limitResultsByStatus,
                                                        Date                      asOfTime,
                                                        String                    sequencingProperty,
                                                        SequencingOrder           sequencingOrder,
                                                        int                       pageSize) throws RepositoryErrorException
    {
        final String relationshipTypeGUIDParameterName = "relationshipTypeGUID";

        QueryBuilder queryBuilder = new QueryBuilder(RepositoryTable.RELATIONSHIP.getTableName(),
                                                     RepositoryTable.RELATIONSHIP_ATTRIBUTE_VALUE.getTableName(),
                                                     repositoryHelper,
                                                     repositoryName);

        queryBuilder.setTypeGUID(relationshipTypeGUID, relationshipTypeGUIDParameterName);
        queryBuilder.setSearchString(searchString, startsWith, endsWith, ignoreCase);
        queryBuilder.setLimitResultsByStatus(limitResultsByStatus);
        queryBuilder.setAsOfTime(asOfTime);
        queryBuilder.setSequencingOrder(sequencingOrder, sequencingProperty);
        queryBuilder.setPaging(fromRelationshipElement, pageSize);

        List<RelationshipMapper> storedRelationships;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            storedRelationships = databaseStore.retrieveRelationshipsByProperties(queryBuilder, asOfTime);
        }

        return getRelationshipsFromMappers(storedRelationships);
    }


    /**
     * Save an entity to the entity store.
     *
     * @param entityDetail - entity object to add
     * @throws RepositoryErrorException unable to create proxy
     */
    EntityDetail addEntityToStore(EntityDetail entityDetail) throws RepositoryErrorException
    {
        final String methodName = "addEntityToStore";

        if (isReadOnly)
        {
            throw new RepositoryErrorException(PostgresErrorCode.READ_ONLY_MODE.getMessageDefinition(repositoryName), this.getClass().getName(), methodName);
        }

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            EntityMapper storedEntity = databaseStore.getEntityForUpdate(entityDetail.getGUID());

            if (storedEntity == null)
            {
                databaseStore.addEntityToStore(new EntityMapper(entityDetail, repositoryHelper, repositoryName));
                databaseStore.commit();
                return entityDetail;
            }
            else if (entityDetail.getVersion() > storedEntity.getEntityDetail().getVersion())
            {
                databaseStore.updatePreviousEntityVersionEndTime(storedEntity, databaseStore.getVersionEndDate(entityDetail.getUpdateTime()));

                databaseStore.addEntityToStore(new EntityMapper(entityDetail, repositoryHelper, repositoryName));
                databaseStore.commit();
                return entityDetail;
            }

            /*
             * The stored entity is already at this version (or later) so there is nothing to save.  Nothing has
             * been changed, so the read is simply rolled back as the store closes.
             */
            return storedEntity.getEntityDetail();
        }
    }


    /**
     * Save an entity proxy to the entity store.
     *
     * @param entityProxy - entity proxy object to add
     * @throws RepositoryErrorException problem forming entity proxy
     */
    void addEntityProxyToStore(EntityProxy entityProxy) throws RepositoryErrorException
    {
        final String methodName = "addEntityProxyToStore";

        if (isReadOnly)
        {
            throw new RepositoryErrorException(PostgresErrorCode.READ_ONLY_MODE.getMessageDefinition(repositoryName), this.getClass().getName(), methodName);
        }

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            databaseStore.addEntityProxyToStore(new EntityMapper(entityProxy, repositoryHelper, repositoryName));
            databaseStore.commit();
        }
    }


    /**
     * Save a relationship to the relationship store.
     *
     * @param relationship - relationship to add
     * @return relationship
     * @throws RepositoryErrorException problem communicating with the database
     */
    Relationship addRelationshipToStore(Relationship relationship) throws RepositoryErrorException
    {
        final String methodName = "addRelationshipToStore";

        if (isReadOnly)
        {
            throw new RepositoryErrorException(PostgresErrorCode.READ_ONLY_MODE.getMessageDefinition(repositoryName), this.getClass().getName(), methodName);
        }

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            RelationshipMapper storedRelationship = databaseStore.getRelationshipForUpdate(relationship.getGUID());

            if (storedRelationship == null)
            {
                databaseStore.addRelationshipToStore(new RelationshipMapper(relationship, repositoryHelper, repositoryName));
                databaseStore.commit();
                return relationship;
            }
            else if (relationship.getVersion() > storedRelationship.getRelationship().getVersion())
            {
                databaseStore.updatePreviousRelationshipVersionEndTime(storedRelationship, databaseStore.getVersionEndDate(relationship.getUpdateTime()));
                databaseStore.addRelationshipToStore(new RelationshipMapper(relationship, repositoryHelper, repositoryName));
                databaseStore.commit();
                return relationship;
            }

            /*
             * The stored relationship is already at this version (or later) so there is nothing to save.  Nothing
             * has been changed, so the read is simply rolled back as the store closes.
             */
            return storedRelationship.getRelationship();
        }
    }


    /**
     * Maintain a classification within the entity.
     *
     * @param entityGUID unique identifier of entity
     * @param classification classification to update
     * @throws RepositoryErrorException problem communicating with the database
     */
    void saveClassification(String          entityGUID,
                            Classification  classification) throws RepositoryErrorException
    {
        final String methodName = "saveClassification";

        if (isReadOnly)
        {
            throw new RepositoryErrorException(PostgresErrorCode.READ_ONLY_MODE.getMessageDefinition(repositoryName), this.getClass().getName(), methodName);
        }

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            ClassificationMapper storedClassification = databaseStore.getClassificationForUpdate(entityGUID, classification.getName());

            if ((storedClassification == null) || (storedClassification.getClassification() == null))
            {
                databaseStore.saveClassification(new ClassificationMapper(entityGUID, classification, repositoryHelper, repositoryName));
            }
            else if (classification.getVersion() > storedClassification.getClassification().getVersion())
            {
                /*
                 * Update the previous version of the classification to the end time of the current version
                 */
                databaseStore.updatePreviousClassificationVersionEndTime(storedClassification, databaseStore.getVersionEndDate(classification.getUpdateTime()));
                databaseStore.saveClassification(new ClassificationMapper(entityGUID, classification, repositoryHelper, repositoryName));
            }
            else
            {
                /*
                 * Has the classification been deleted and now a new one is being created?
                 */
                Classification originallyStoredClassification = storedClassification.getClassification();

                if ((classification.getVersion() == 1) &&
                        (originallyStoredClassification.getStatus() == InstanceStatus.DELETED) &&
                        (originallyStoredClassification.getUpdateTime().getTime() < classification.getCreateTime().getTime()))
                {
                    Set<String> modifiedByList = new HashSet<>();
                    modifiedByList.add(classification.getCreatedBy());
                    modifiedByList.add(originallyStoredClassification.getCreatedBy());
                    if (originallyStoredClassification.getMaintainedBy() != null)
                    {
                        modifiedByList.addAll(originallyStoredClassification.getMaintainedBy());
                    }
                    if (originallyStoredClassification.getUpdatedBy() != null)
                    {
                        modifiedByList.add(originallyStoredClassification.getUpdatedBy());
                    }
                    classification.setMaintainedBy(new ArrayList<>(modifiedByList));
                    classification.setVersion(originallyStoredClassification.getVersion() + 1);
                    classification.setUpdatedBy(classification.getCreatedBy());
                    classification.setUpdateTime(new Date());

                    classification.setCreatedBy(originallyStoredClassification.getCreatedBy());
                    classification.setCreateTime(originallyStoredClassification.getCreateTime());

                    databaseStore.updatePreviousClassificationVersionEndTime(storedClassification, databaseStore.getVersionEndDate(classification.getUpdateTime()));
                    databaseStore.saveClassification(new ClassificationMapper(entityGUID, classification, repositoryHelper, repositoryName));
                }
            }

            databaseStore.commit();
        }
    }


    /**
     * Retrieve the previous version of a Relationship.  This is the first instance of this element that
     * appears in the history.
     *
     * @param currentRelationship - unique identifier for the required element
     * @return - previous version of this relationship - or null if not found
     * @throws RepositoryErrorException problem communicating with the database
     */
    Relationship retrievePreviousVersionOfRelationship(Relationship currentRelationship) throws RepositoryErrorException
    {
        List<RelationshipMapper> storedRelationships;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            storedRelationships = databaseStore.getRelationshipHistoryFromStore(currentRelationship.getGUID(), null, null, true);
        }

        if ((storedRelationships != null) && (storedRelationships.size() > 1))
        {
            RelationshipMapper relationshipMapper = storedRelationships.get(storedRelationships.size() - 2);

            if (relationshipMapper != null)
            {
                return relationshipMapper.getRelationship();
            }
        }

        return null;
    }


    /**
     * Retrieve the previous version of an Entity from the history store and restore it in the entity store.
     * This is the first instance of this element that appears in the history.
     *
     * @param currentEntity - required element
     * @return - previous version of this Entity - or null if not found
     * @throws RepositoryErrorException problem communicating with the database
     */
    EntityDetail retrievePreviousVersionOfEntity(EntityDetail  currentEntity) throws RepositoryErrorException
    {
        List<EntityMapper> storedEntities;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            storedEntities = databaseStore.getEntityHistoryFromStore(currentEntity.getGUID(),
                                                                    null,
                                                                    null,
                                                                    true);
        }

        if ((storedEntities != null) && (storedEntities.size() > 1))
        {
            EntityMapper entityMapper = storedEntities.get(storedEntities.size() - 2);

            if (entityMapper != null)
            {
                /*
                 * This should be null if only the entity proxy was previously known.
                 */
                try
                {
                    return entityMapper.getEntityDetail();
                }
                catch (RepositoryErrorException onlyAProxy)
                {
                    return null;
                }
            }
        }

        return null;
    }


    /**
     * Return the list of home classifications for an entity.
     *
     * @param guid unique identifier of the entity
     * @return list of classifications or null
     * @throws RepositoryErrorException problem communicating with the database
     */
    List<Classification> getHomeClassifications(String guid) throws RepositoryErrorException
    {
        List<ClassificationMapper> classificationMappers;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            classificationMappers = databaseStore.getHomeClassifications(guid, localMetadataCollectionId, getAsOfTime(null));
        }

        if (classificationMappers != null)
        {
            List<Classification> classifications = new ArrayList<>();

            for (ClassificationMapper classificationMapper : classificationMappers)
            {
                if (classificationMapper != null)
                {
                    classifications.add(classificationMapper.getClassification());
                }
            }

            return classifications;
        }

        return null;
    }


    /**
     * Return the changes made to the repository in a period of time.
     *
     * @param fromTime start of the period (inclusive) - null means from the earliest change
     * @param toTime end of the period (exclusive)
     * @param maxChanges maximum number of changes to return, taking the oldest first - 0 for no limit
     * @return list of changes
     * @throws RepositoryErrorException problem communicating with the database
     */
    List<InstanceChange> getInstanceChanges(Date fromTime,
                                            Date toTime,
                                            int  maxChanges) throws RepositoryErrorException
    {
        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            return databaseStore.getInstanceChangesFromStore(fromTime, toTime, maxChanges);
        }
    }


    /**
     * Return the versions of the instance that where active between the "from" and "to" times.
     *
     * @param guid unique identifier of the instance
     * @param fromTime starting time
     * @param toTime ending time
     * @param oldestFirst ordering
     * @return list of instance versions
     * @throws RepositoryErrorException problem communicating with the database
     */
    List<EntityDetail> getEntityHistory(String  guid,
                                        Date    fromTime,
                                        Date    toTime,
                                        boolean oldestFirst) throws RepositoryErrorException
    {
        List<EntityMapper> entityMappers;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            entityMappers = databaseStore.getEntityHistoryFromStore(guid, fromTime, toTime, oldestFirst);
        }

        if (entityMappers != null)
        {
            List<EntityDetail> historyResults = new ArrayList<>();

            for (EntityMapper entityMapper : entityMappers)
            {
                if (entityMapper != null)
                {
                    if (! entityMapper.isProxy())
                    {
                        historyResults.add(entityMapper.getEntityDetail());
                    }
                }
            }

            return historyResults;
        }

        return null;
    }


    /**
     * Return the versions of the instance that where active between the "from" and "to" times.
     *
     * @param guid unique identifier of the instance
     * @param classificationName name of the classification within entity
     * @param fromTime starting time
     * @param toTime ending time
     * @param oldestFirst ordering
     * @return list of instance versions
     * @throws RepositoryErrorException problem communicating with the database
     */
    List<Classification> getClassificationHistory(String  guid,
                                                  String  classificationName,
                                                  Date    fromTime,
                                                  Date    toTime,
                                                  boolean oldestFirst) throws RepositoryErrorException
    {
        List<ClassificationMapper> classificationMappers;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            classificationMappers = databaseStore.getClassificationHistoryFromStore(guid, classificationName, fromTime, toTime, oldestFirst);
        }

        if (classificationMappers != null)
        {
            List<Classification> historyResults = new ArrayList<>();

            for (ClassificationMapper classificationMapper : classificationMappers)
            {
                if (classificationMapper != null)
                {
                    historyResults.add(classificationMapper.getClassification());
                }
            }

            return historyResults;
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
     * @throws RepositoryErrorException problem communicating with the database
     */
    List<Relationship> getRelationshipHistory(String  guid,
                                              Date    fromTime,
                                              Date    toTime,
                                              boolean oldestFirst) throws RepositoryErrorException
    {
        List<RelationshipMapper> relationshipMappers;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            relationshipMappers = databaseStore.getRelationshipHistoryFromStore(guid, fromTime, toTime, oldestFirst);
        }

        if (relationshipMappers != null)
        {
            List<Relationship> historyResults = new ArrayList<>();

            for (RelationshipMapper relationshipMapper : relationshipMappers)
            {
                if (relationshipMapper != null)
                {
                    historyResults.add(relationshipMapper.getRelationship());
                }
            }

            return historyResults;
        }

        return null;
    }


    /**
     * Remove a classification within the entity.  This is used with reference copies.
     *
     * @param entityGUID unique identifier of entity
     * @param classificationName name of classification to remove
     */
    void removeClassificationFromEntity(String entityGUID,
                                        String classificationName) throws RepositoryErrorException
    {
        final String  methodName = "removeClassificationFromEntity";

        if (isReadOnly)
        {
            throw new RepositoryErrorException(PostgresErrorCode.READ_ONLY_MODE.getMessageDefinition(repositoryName), this.getClass().getName(), methodName);
        }

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            databaseStore.purgeClassification(entityGUID, classificationName);
            databaseStore.commit();
        }
    }


    /**
     * Remove all record of an entity - including its history.
     *
     * @param guid - entity to remove
     * @throws RepositoryErrorException problem communicating with the database
     */
    void purgeEntityFromStore(String guid) throws RepositoryErrorException
    {
        final String  methodName = "purgeEntityFromStore";

        if (isReadOnly)
        {
            throw new RepositoryErrorException(PostgresErrorCode.READ_ONLY_MODE.getMessageDefinition(repositoryName), this.getClass().getName(), methodName);
        }

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            databaseStore.purgeEntity(guid);
            databaseStore.commit();
        }
    }


    /**
     * Remove a reference relationship from the active store and add it to the history store.
     *
     * @param guid - relationship to remove
     * @throws RepositoryErrorException problem communicating with the database
     */
    void purgeRelationshipFromStore(String guid) throws RepositoryErrorException
    {
        final String  methodName = "purgeRelationshipFromStore";

        if (isReadOnly)
        {
            throw new RepositoryErrorException(PostgresErrorCode.READ_ONLY_MODE.getMessageDefinition(repositoryName), this.getClass().getName(), methodName);
        }

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            databaseStore.purgeRelationship(guid);
            databaseStore.commit();
        }
    }


    /* =================================================
     * The dynamic type store
     */


    /**
     * Save a type definition, replacing any previous version of it.
     * <br><br>
     * The stored types are replayed through this method each time the server starts, so a type definition that
     * is already stored at the same version is left as it is.  That check comes before the read-only check so
     * that a read-only repository can still start with the types it holds.  The time the type definition was
     * first stored is kept across updates because it is what orders the types when they are restored.
     *
     * @param typeDef type definition to store
     * @throws RepositoryErrorException the repository is read-only, or there is a problem accessing the database
     */
    @Override
    public void saveTypeDef(TypeDef typeDef) throws RepositoryErrorException
    {
        final String methodName = "saveTypeDef";

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            TypeDefinitionMapper storedTypeDefinition = databaseStore.getTypeDefinition(typeDef.getGUID());

            if ((storedTypeDefinition != null) && (storedTypeDefinition.getTypeVersion() == typeDef.getVersion()))
            {
                return;
            }

            this.validateTypeStoreWritable(typeDef.getName(), typeDef.getGUID(), methodName);

            Date storeTime = new Date();

            databaseStore.saveTypeDefinition(new TypeDefinitionMapper(repositoryName,
                                                                      typeDef,
                                                                      this.getFirstStoredTime(storedTypeDefinition, storeTime),
                                                                      storeTime));
            databaseStore.commit();
        }
    }


    /**
     * Save an attribute type definition, replacing any previous version of it.  As for saveTypeDef(), an
     * attribute type definition that is already stored at the same version is left as it is.
     *
     * @param attributeTypeDef attribute type definition to store
     * @throws RepositoryErrorException the repository is read-only, or there is a problem accessing the database
     */
    @Override
    public void saveAttributeTypeDef(AttributeTypeDef attributeTypeDef) throws RepositoryErrorException
    {
        final String methodName = "saveAttributeTypeDef";

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            TypeDefinitionMapper storedTypeDefinition = databaseStore.getTypeDefinition(attributeTypeDef.getGUID());

            if ((storedTypeDefinition != null) && (storedTypeDefinition.getTypeVersion() == attributeTypeDef.getVersion()))
            {
                return;
            }

            this.validateTypeStoreWritable(attributeTypeDef.getName(), attributeTypeDef.getGUID(), methodName);

            Date storeTime = new Date();

            databaseStore.saveTypeDefinition(new TypeDefinitionMapper(repositoryName,
                                                                      attributeTypeDef,
                                                                      this.getFirstStoredTime(storedTypeDefinition, storeTime),
                                                                      storeTime));
            databaseStore.commit();
        }
    }


    /**
     * Remove a type definition.  Nothing happens if it is not stored.
     *
     * @param typeDefGUID unique identifier of the type definition
     * @param typeDefName unique name of the type definition
     * @throws RepositoryErrorException the repository is read-only, or there is a problem accessing the database
     */
    @Override
    public void removeTypeDef(String typeDefGUID,
                              String typeDefName) throws RepositoryErrorException
    {
        final String methodName = "removeTypeDef";

        this.removeTypeDefinition(typeDefGUID, typeDefName, methodName);
    }


    /**
     * Remove an attribute type definition.  Nothing happens if it is not stored.
     *
     * @param attributeTypeDefGUID unique identifier of the attribute type definition
     * @param attributeTypeDefName unique name of the attribute type definition
     * @throws RepositoryErrorException the repository is read-only, or there is a problem accessing the database
     */
    @Override
    public void removeAttributeTypeDef(String attributeTypeDefGUID,
                                       String attributeTypeDefName) throws RepositoryErrorException
    {
        final String methodName = "removeAttributeTypeDef";

        this.removeTypeDefinition(attributeTypeDefGUID, attributeTypeDefName, methodName);
    }


    /**
     * Remove the row for a type definition or attribute type definition - they share the table, and each has
     * its own unique identifier.  The row is looked for before the read-only check so that removing a type that
     * this repository never stored - one from an archive, say - is not an error in a read-only repository.
     *
     * @param typeGUID unique identifier of the type definition
     * @param typeName unique name of the type definition
     * @param methodName calling method
     * @throws RepositoryErrorException the repository is read-only, or there is a problem accessing the database
     */
    private void removeTypeDefinition(String typeGUID,
                                      String typeName,
                                      String methodName) throws RepositoryErrorException
    {
        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            if (databaseStore.getTypeDefinition(typeGUID) == null)
            {
                return;
            }

            this.validateTypeStoreWritable(typeName, typeGUID, methodName);

            databaseStore.removeTypeDefinition(typeGUID);
            databaseStore.commit();
        }
    }


    /**
     * Return all the stored type definitions, in the order they were first stored.
     *
     * @return gallery of stored types, or null if there are none
     * @throws RepositoryErrorException there is a problem accessing the database, or a stored type definition
     *                                  cannot be restored from its JSON
     */
    @Override
    public TypeDefGallery getStoredTypes() throws RepositoryErrorException
    {
        List<TypeDefinitionMapper> typeDefinitions;

        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            typeDefinitions = databaseStore.getTypeDefinitions();
        }

        List<TypeDef>          typeDefs          = new ArrayList<>();
        List<AttributeTypeDef> attributeTypeDefs = new ArrayList<>();

        for (TypeDefinitionMapper typeDefinition : typeDefinitions)
        {
            if (typeDefinition.isAttributeTypeDef())
            {
                attributeTypeDefs.add(typeDefinition.getAttributeTypeDef());
            }
            else
            {
                typeDefs.add(typeDefinition.getTypeDef());
            }
        }

        if (typeDefs.isEmpty() && attributeTypeDefs.isEmpty())
        {
            return null;
        }

        TypeDefGallery typeDefGallery = new TypeDefGallery();

        if (! typeDefs.isEmpty())
        {
            typeDefGallery.setTypeDefs(typeDefs);
        }

        if (! attributeTypeDefs.isEmpty())
        {
            typeDefGallery.setAttributeTypeDefs(attributeTypeDefs);
        }

        return typeDefGallery;
    }


    /**
     * Return whether the repository holds any instance of the type - an entity, entity proxy, relationship or
     * classification - in any version and any status, including soft-deleted instances.  Only purged instances
     * are ignored.  This only reads, so it is allowed in a read-only repository.
     *
     * @param typeDefGUID unique identifier of the type definition
     * @param typeDefName unique name of the type definition
     * @return boolean
     * @throws RepositoryErrorException problem accessing the database
     */
    @Override
    public boolean isTypeDefInstantiated(String typeDefGUID,
                                         String typeDefName) throws RepositoryErrorException
    {
        try (DatabaseStore databaseStore = new DatabaseStore(jdbcResourceConnector, repositoryName, repositoryHelper))
        {
            return databaseStore.isTypeInstantiated(typeDefGUID);
        }
    }


    /**
     * Return the time to record as when a type definition was first stored: the time already recorded if it
     * is being replaced, otherwise now.
     *
     * @param storedTypeDefinition the row already stored for the type definition, or null
     * @param storeTime the time of this save
     * @return date
     */
    private Date getFirstStoredTime(TypeDefinitionMapper storedTypeDefinition,
                                    Date                 storeTime)
    {
        if ((storedTypeDefinition != null) && (storedTypeDefinition.getFirstStoredTime() != null))
        {
            return storedTypeDefinition.getFirstStoredTime();
        }

        return storeTime;
    }


    /**
     * Throw an exception if the repository is read-only, since the stored copy of a type definition is about
     * to change.
     *
     * @param typeName unique name of the type definition
     * @param typeGUID unique identifier of the type definition
     * @param methodName calling method
     * @throws RepositoryErrorException the repository is read-only
     */
    private void validateTypeStoreWritable(String typeName,
                                           String typeGUID,
                                           String methodName) throws RepositoryErrorException
    {
        if (isReadOnly)
        {
            throw new RepositoryErrorException(PostgresErrorCode.TYPE_STORE_READ_ONLY.getMessageDefinition(repositoryName,
                                                                                                           typeName,
                                                                                                           typeGUID),
                                               this.getClass().getName(),
                                               methodName);
        }
    }
}
