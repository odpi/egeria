/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworkservices.omf.handlers;

import org.odpi.openmetadata.commonservices.ffdc.InvalidParameterHandler;
import org.odpi.openmetadata.commonservices.generichandlers.*;
import org.odpi.openmetadata.commonservices.repositoryhandler.RepositoryHandler;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.OMFCheckedExceptionBase;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.search.*;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementStatus;
import org.odpi.openmetadata.frameworks.openmetadata.search.SequencingOrder;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworkservices.omf.converters.RelatedElementConverter;
import org.odpi.openmetadata.frameworkservices.omf.converters.OpenMetadataRelationshipConverter;
import org.odpi.openmetadata.metadatasecurity.server.OpenMetadataServerSecurityVerifier;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.*;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.*;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * MetadataElementHandler manages MetadataElement objects from the Open Metadata Framework (OMF).
 * These objects are 1-1 with an open metadata entity.
 */
public class MetadataElementHandler<B> extends ReferenceableHandler<B>
{
    private final PropertyHelper propertyHelper = new PropertyHelper();

    private final OpenMetadataRelationshipConverter<OpenMetadataRelationship> openMetadataRelationshipsConverter;
    private final RelatedElementConverter<RelatedMetadataElement>             relatedElementConverter;

    private static final Logger log = LoggerFactory.getLogger(MetadataElementHandler.class);

    /**
     * Construct the handler for metadata elements.
     *
     * @param converter specific converter for this bean class
     * @param beanClass name of bean class that is represented by the generic class B
     * @param serviceName      name of this service
     * @param serverName       name of the local server
     * @param invalidParameterHandler handler for managing parameter errors
     * @param repositoryHandler     manages calls to the repository services
     * @param repositoryHelper provides utilities for manipulating the repository services objects
     * @param localServerUserId userId for this server
     * @param securityVerifier open metadata security services verifier
     * @param auditLog destination for audit log events.
     */
    public MetadataElementHandler(OpenMetadataAPIGenericConverter<B> converter,
                                  Class<B>                           beanClass,
                                  String                             serviceName,
                                  String                             serverName,
                                  InvalidParameterHandler            invalidParameterHandler,
                                  RepositoryHandler                  repositoryHandler,
                                  OMRSRepositoryHelper               repositoryHelper,
                                  String                             localServerUserId,
                                  OpenMetadataServerSecurityVerifier securityVerifier,
                                  AuditLog                           auditLog)
    {
        super(converter,
              beanClass,
              serviceName,
              serverName,
              invalidParameterHandler,
              repositoryHandler,
              repositoryHelper,
              localServerUserId,
              securityVerifier,
              auditLog);

        openMetadataRelationshipsConverter = new OpenMetadataRelationshipConverter<>(repositoryHelper, serviceName, serverName);
        relatedElementConverter            = new RelatedElementConverter<>(repositoryHelper, serviceName, serverName);
    }


    /**
     * Retrieve the metadata element using its unique identifier.
     *
     * @param userId caller's userId
     * @param elementGUID unique identifier for the metadata element
     * @param requestedTypeName type name from the caller
     * @param forLineage the retrieved element is for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param effectiveTime only return the element if it is effective at this time. Null means anytime. Use "new Date()" for now.
     * @param methodName calling method
     *
     * @return metadata element properties
     * @throws InvalidParameterException the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the governance action service is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public B getMetadataElementByGUID(String       userId,
                                      String       elementGUID,
                                      String       requestedTypeName,
                                      boolean      forLineage,
                                      boolean      forDuplicateProcessing,
                                      Date         asOfTime,
                                      Date         effectiveTime,
                                      String       methodName) throws InvalidParameterException,
                                                                      UserNotAuthorizedException,
                                                                      PropertyServerException
    {
        final String guidParameterName = "elementGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(elementGUID, guidParameterName, methodName);

        /*
         * This validates the type name before calling the repository.
         */
        this.getEntityTypeGUID(requestedTypeName);

        return this.getBeanFromRepository(userId,
                                          elementGUID,
                                          guidParameterName,
                                          this.getEntityTypeName(requestedTypeName),
                                          forLineage,
                                          forDuplicateProcessing,
                                          asOfTime,
                                          effectiveTime,
                                          methodName);
    }


    /**
     * Convert the entity into a  metadata element.
     *
     * @param entityDetail properties for the metadata element
     * @param methodName calling method
     *
     * @return metadata element properties
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public B getMetadataElementFromEntity(EntityDetail entityDetail,
                                          String       methodName) throws PropertyServerException
    {
        return this.converter.getNewBean(beanClass, entityDetail, methodName);
    }


    /**
     * Set up a type name to use on the call.  If the caller passes a type name, it is used, otherwise
     * OpenMetadataRoot is used.
     *
     * @param requestedTypeName type name from the caller
     * @return type name to use with the repository
     */
    private String getEntityTypeName(String requestedTypeName)
    {
        String typeName = OpenMetadataType.OPEN_METADATA_ROOT.typeName;

        if ((requestedTypeName != null) && (! requestedTypeName.isBlank()))
        {
            typeName = requestedTypeName;
        }

        return typeName;
    }


    /**
     * Set up a type GUID to use on the call.  If the caller passes a type name, it is used, otherwise
     * OpenMetadataRoot is used.  If the type name is invalid an exception is thrown.
     *
     * @param requestedTypeName type name from the caller
     * @throws InvalidParameterException bad type name
     * @return type name to use with the repository
     */
    private String getOptionalEntityTypeGUID(String requestedTypeName) throws InvalidParameterException
    {
        if ((requestedTypeName == null) || (requestedTypeName.isBlank()))
        {
            /*
             * No type was named for this end, so the end is not constrained by type.  This is not the same
             * as naming OpenMetadataRoot - which getEntityTypeGUID() would substitute - because an end that
             * carries no criteria at all takes no part in the ANY and NONE decisions.
             */
            return null;
        }

        return this.getEntityTypeGUID(requestedTypeName);
    }


    /**
     * Set up a type GUID to use on the call.  If the caller passes a type name, it is used, otherwise
     * OpenMetadataRoot is used.  If the type name is invalid an exception is thrown.
     *
     * @param requestedTypeName type name from the caller
     * @throws InvalidParameterException bad type name
     * @return type name to use with the repository
     */
    private String getEntityTypeGUID(String requestedTypeName) throws InvalidParameterException
    {
        final String methodName = "getEntityTypeGUID";

        String typeName = this.getEntityTypeName(requestedTypeName);

        return invalidParameterHandler.validateTypeName(typeName,
                                                        OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                        serviceName,
                                                        methodName,
                                                        repositoryHelper);
    }


    /**
     * Retrieve the metadata element using its unique name (typically the qualified name).
     *
     * @param userId caller's userId
     * @param uniqueName unique name for the metadata element
     * @param uniqueNameParameterName name of the parameter that passed the unique name (optional)
     * @param uniqueNamePropertyName name of the property from the open types to use in the lookup
     * @param requestedTypeName typeName from caller
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the retrieved element is for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param effectiveTime only return the element if it is effective at this time. Null means anytime. Use "new Date()" for now.
     * @param methodName calling method
     *
     * @return metadata element properties
     * @throws InvalidParameterException the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the governance action service is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public B getMetadataElementByUniqueName(String              userId,
                                            String              uniqueName,
                                            String              uniqueNameParameterName,
                                            String              uniqueNamePropertyName,
                                            String              requestedTypeName,
                                            List<ElementStatus> limitResultsByStatus,
                                            Date                asOfTime,
                                            SequencingOrder     sequencingOrder,
                                            String              sequencingPropertyName,
                                            boolean             forLineage,
                                            boolean             forDuplicateProcessing,
                                            Date                effectiveTime,
                                            String              methodName) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        final String nameParameterName = "uniqueName";
        final String namePropertyName  = "uniqueNamePropertyName";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(uniqueNamePropertyName, namePropertyName, methodName);

        if (uniqueNameParameterName != null)
        {
            invalidParameterHandler.validateName(uniqueName, uniqueNameParameterName, methodName);

            return this.getBeanByUniqueName(userId,
                                            uniqueName,
                                            uniqueNameParameterName,
                                            uniqueNamePropertyName,
                                            this.getEntityTypeGUID(requestedTypeName),
                                            this.getEntityTypeName(requestedTypeName),
                                            getInstanceStatuses(limitResultsByStatus),
                                            asOfTime,
                                            getSequencingOrder(sequencingOrder),
                                            sequencingPropertyName,
                                            forLineage,
                                            forDuplicateProcessing,
                                            effectiveTime,
                                            methodName);
        }
        else
        {
            invalidParameterHandler.validateName(uniqueName, nameParameterName, methodName);

            return this.getBeanByUniqueName(userId,
                                            uniqueName,
                                            nameParameterName,
                                            uniqueNamePropertyName,
                                            this.getEntityTypeGUID(requestedTypeName),
                                            this.getEntityTypeName(requestedTypeName),
                                            getInstanceStatuses(limitResultsByStatus),
                                            asOfTime,
                                            getSequencingOrder(sequencingOrder),
                                            sequencingPropertyName,
                                            forLineage,
                                            forDuplicateProcessing,
                                            effectiveTime,
                                            methodName);
        }
    }


    /**
     * Retrieve the unique identifier of a metadata element using its unique name (typically the qualified name).
     *
     * @param userId caller's userId
     * @param uniqueName unique name for the metadata element
     * @param uniqueNameParameterName name of the parameter that passed the unique name (optional)
     * @param uniqueNamePropertyName name of the property from the open types to use in the lookup
     * @param requestedTypeName typeName from caller
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the retrieved element is for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param effectiveTime only return the element if it is effective at this time. Null means anytime. Use "new Date()" for now.
     * @param methodName calling method
     *
     * @return metadata element unique identifier (guid)
     * @throws InvalidParameterException the unique identifier is null or not known.
     * @throws UserNotAuthorizedException the governance action service is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public String getMetadataElementGUIDByUniqueName(String              userId,
                                                     String              uniqueName,
                                                     String              uniqueNameParameterName,
                                                     String              uniqueNamePropertyName,
                                                     String              requestedTypeName,
                                                     List<ElementStatus> limitResultsByStatus,
                                                     Date                asOfTime,
                                                     SequencingOrder     sequencingOrder,
                                                     String              sequencingPropertyName,
                                                     boolean             forLineage,
                                                     boolean             forDuplicateProcessing,
                                                     Date                effectiveTime,
                                                     String              methodName) throws InvalidParameterException,
                                                                                            UserNotAuthorizedException,
                                                                                            PropertyServerException
    {
        final String nameParameterName = "uniqueName";

        invalidParameterHandler.validateUserId(userId, methodName);

        if (uniqueNameParameterName != null)
        {
            invalidParameterHandler.validateName(uniqueName, uniqueNameParameterName, methodName);
        }
        else
        {
            invalidParameterHandler.validateName(uniqueName, nameParameterName, methodName);
        }

        return this.getBeanGUIDByUniqueName(userId,
                                            uniqueName,
                                            uniqueNameParameterName,
                                            uniqueNamePropertyName,
                                            this.getEntityTypeGUID(requestedTypeName),
                                            this.getEntityTypeName(requestedTypeName),
                                            getInstanceStatuses(limitResultsByStatus),
                                            asOfTime,
                                            getSequencingOrder(sequencingOrder),
                                            sequencingPropertyName,
                                            forLineage,
                                            forDuplicateProcessing,
                                            effectiveTime,
                                            methodName);
    }


    /**
     * Retrieve the metadata elements that are of the correct type.
     *
     * @param userId caller's userId
     * @param requestedTypeName   specific type of element (and their subtypes) to retrieve
     * @param forLineage the retrieved element is for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param limitResultsByStatus By default, relationships in all non-DELETED statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values except DELETED.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param effectiveTime only return the element if it is effective at this time. Null means anytime. Use "new Date()" for now.
     * @param startFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param methodName calling method
     *
     * @return list of matching metadata elements.  Null means no more matching elements.  An empty list means every
     *         element retrieved for this page was filtered out and the caller should request the next page.
     * @throws InvalidParameterException the qualified name is null
     * @throws UserNotAuthorizedException the governance action service is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<B> getMetadataElementsByType(String              userId,
                                             String              requestedTypeName,
                                             boolean             forLineage,
                                             boolean             forDuplicateProcessing,
                                             List<ElementStatus> limitResultsByStatus,
                                             Date                asOfTime,
                                             String              sequencingProperty,
                                             SequencingOrder     sequencingOrder,
                                             Date                effectiveTime,
                                             int                 startFrom,
                                             int                 pageSize,
                                             String              methodName) throws InvalidParameterException,
                                                                                    UserNotAuthorizedException,
                                                                                    PropertyServerException
    {
        final String typeParameterName = "metadataElementTypeName";

        invalidParameterHandler.validateUserId(userId, methodName);

        /*
         * A page size of zero means the server's maximum page size.  Passed on unchanged, zero would ask the
         * repository for every matching instance.
         */
        int validatedPageSize = invalidParameterHandler.validatePaging(startFrom, pageSize, methodName);
        invalidParameterHandler.validateName(requestedTypeName, typeParameterName, methodName);

        List<EntityDetail> entities = repositoryHandler.getEntitiesByType(userId,
                                                                          this.getEntityTypeGUID(requestedTypeName),
                                                                          this.getInstanceStatuses(limitResultsByStatus),
                                                                          asOfTime,
                                                                          sequencingProperty,
                                                                          getSequencingOrder(sequencingOrder),
                                                                          forLineage,
                                                                          forDuplicateProcessing,
                                                                          startFrom,
                                                                          validatedPageSize,
                                                                          effectiveTime,
                                                                          methodName);

        return super.getValidatedBeans(userId,
                                       effectiveTime,
                                       forLineage,
                                       forDuplicateProcessing,
                                       methodName,
                                       entities);
    }


    /**
     * Retrieve the metadata elements connected to the supplied element.
     *
     * @param userId caller's userId
     * @param startingEntity the starting metadata element
     * @param startingAtEnd indicates which end to retrieve from (0 is "either end"; 1 is end1; 2 is end 2)
     * @param relationshipTypeName type name of relationships to follow (or null for all)
     * @param attachmentEntityTypeName requested type name for retrieved entities
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the retrieved element is for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param effectiveTime only return the element if it is effective at this time. Null means anytime. Use "new Date()" for now.
     * @param startFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param viewElementGUID unique identifier of the element whose view is being assembled by this request, or null.
     *                        When set, the returned elements are not reported as found.
     * @param methodName calling method
     *
     * @return list of related elements
     *
     * @throws InvalidParameterException the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<RelatedMetadataElement> getRelatedMetadataElements(String              userId,
                                                                   EntityDetail        startingEntity,
                                                                   int                 startingAtEnd,
                                                                   String              relationshipTypeName,
                                                                   String              attachmentEntityTypeName,
                                                                   List<ElementStatus> limitResultsByStatus,
                                                                   Date                asOfTime,
                                                                   String              sequencingProperty,
                                                                   SequencingOrder     sequencingOrder,
                                                                   boolean             forLineage,
                                                                   boolean             forDuplicateProcessing,
                                                                   Date                effectiveTime,
                                                                   int                 startFrom,
                                                                   int                 pageSize,
                                                                   String              viewElementGUID,
                                                                   String              methodName) throws InvalidParameterException,
                                                                                                          UserNotAuthorizedException,
                                                                                                          PropertyServerException
    {
        final String guidParameterName = "elementGUID";

        invalidParameterHandler.validateUserId(userId, methodName);

        /*
         * A page size of zero means the server's maximum page size.  Passed on unchanged, zero would ask the
         * repository for every matching instance.
         */
        int validatedPageSize = invalidParameterHandler.validatePaging(startFrom, pageSize, methodName);
        invalidParameterHandler.validateObject(startingEntity, guidParameterName, methodName);

        String relationshipTypeGUID = null;

        if (relationshipTypeName != null)
        {
            relationshipTypeGUID = invalidParameterHandler.validateTypeName(relationshipTypeName,
                                                                            null,
                                                                            serviceName,
                                                                            methodName,
                                                                            repositoryHelper);
        }

        int selectionEnd = 0;

        if (startingAtEnd == 1)
        {
            selectionEnd = 2;
        }
        else if (startingAtEnd == 2)
        {
            selectionEnd = 1;
        }

        /*
         * The caller may have named the type of element they want at the far end.  Passing it to the
         * repository means the relationships reaching anything else are never retrieved, rather than
         * retrieved, paged and then discarded below.  It can only be pushed down when the end is known -
         * with selectionEnd 0 the attachment may be at either end, which no single constraint expresses,
         * so that case still relies on the filtering that follows.
         */
        String attachmentEntityTypeGUID = null;

        if ((attachmentEntityTypeName != null) && (! attachmentEntityTypeName.isBlank()) && (selectionEnd != 0))
        {
            attachmentEntityTypeGUID = this.getEntityTypeGUID(attachmentEntityTypeName);
        }

        /*
         * Retrieve the relationships (no security calls)
         */
        List<Relationship> relationships = repositoryHandler.getRelationshipsByType(userId,
                                                                                    startingEntity,
                                                                                    startingEntity.getType().getTypeDefName(),
                                                                                    relationshipTypeGUID,
                                                                                    relationshipTypeName,
                                                                                    selectionEnd,
                                                                                    null,
                                                                                    attachmentEntityTypeGUID,
                                                                                    getInstanceStatuses(limitResultsByStatus),
                                                                                    asOfTime,
                                                                                    getSequencingOrder(sequencingOrder),
                                                                                    sequencingProperty,
                                                                                    forLineage,
                                                                                    forDuplicateProcessing,
                                                                                    startFrom,
                                                                                    validatedPageSize,
                                                                                    effectiveTime,
                                                                                    methodName);

        if (relationships == null)
        {
            return null;
        }

        /*
         * Retrieve all the entities linked to the relationships.  This is done as a single retrieve
         * to minimise the calls to the repositories.  It also performs security checks
         */
        Map<String, EntityDetail> retrievedEntities = this.getValidatedEntities(userId,
                                                                                startingEntity.getGUID(),
                                                                                startingEntity.getType().getTypeDefName(),
                                                                                relationships,
                                                                                this.getEntityTypeName(attachmentEntityTypeName),
                                                                                null,
                                                                                null,
                                                                                selectionEnd,
                                                                                forLineage,
                                                                                forDuplicateProcessing,
                                                                                effectiveTime,
                                                                                viewElementGUID,
                                                                                methodName);

        List<RelatedMetadataElement> results = new ArrayList<>();

        if (retrievedEntities != null)
        {
            retrievedEntities.put(startingEntity.getGUID(), startingEntity);

            /*
             * Only return relationships that link to approved entities.
             */
            for (Relationship relationship : relationships)
            {
                if (relationship != null)
                {
                    EntityProxy otherEnd = repositoryHandler.getOtherEnd(startingEntity.getGUID(), relationship);

                    if (otherEnd != null)
                    {
                        /*
                         * Do not return the same entity twice (may occur if there are duplicates).
                         */
                        EntityDetail retrievedEntity = retrievedEntities.get(otherEnd.getGUID());

                        if (retrievedEntity != null)
                        {
                            results.add(relatedElementConverter.getNewBean(RelatedMetadataElement.class,
                                                                           retrievedEntity,
                                                                           relationship,
                                                                           methodName));
                        }
                    }
                }
            }
        }

        return results;
    }


    /**
     * Retrieve the relationships linking to the supplied elements.
     *
     * @param userId caller's userId
     * @param metadataElementAtEnd1GUID unique identifier of the metadata element at end 1 of the relationship
     * @param metadataElementAtEnd2GUID unique identifier of the metadata element at end 2 of the relationship
     * @param relationshipTypeName type name of relationships to follow (or null for all)
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the retrieved element is for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved elements are for duplicate processing so do not combine results from known duplicates.
     * @param effectiveTime only return an element if it is effective at this time. Null means anytime. Use "new Date()" for now.
     * @param startFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param methodName calling method
     *
     * @return list of related elements
     *
     * @throws InvalidParameterException the unique identifier is null or not known; the relationship type is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<OpenMetadataRelationship> getMetadataElementRelationships(String              userId,
                                                                          String              metadataElementAtEnd1GUID,
                                                                          String              relationshipTypeName,
                                                                          String              metadataElementAtEnd2GUID,
                                                                          List<ElementStatus> limitResultsByStatus,
                                                                          Date                asOfTime,
                                                                          String              sequencingProperty,
                                                                          SequencingOrder     sequencingOrder,
                                                                          boolean             forLineage,
                                                                          boolean             forDuplicateProcessing,
                                                                          Date                effectiveTime,
                                                                          int                 startFrom,
                                                                          int                 pageSize,
                                                                          String              methodName) throws InvalidParameterException,
                                                                                                                 UserNotAuthorizedException,
                                                                                                                 PropertyServerException
    {
        final String end1ParameterName = "metadataElementAtEnd1GUID";

        String relationshipTypeGUID = null;

        if (relationshipTypeName != null)
        {
            relationshipTypeGUID = invalidParameterHandler.validateTypeName(relationshipTypeName,
                                                                            null,
                                                                            serviceName,
                                                                            methodName,
                                                                            repositoryHelper);
        }

        List<Relationship> relationships = super.getAttachmentLinks(userId,
                                                                    metadataElementAtEnd1GUID,
                                                                    end1ParameterName,
                                                                    OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                    relationshipTypeGUID,
                                                                    relationshipTypeName,
                                                                    metadataElementAtEnd2GUID,
                                                                    OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                    0,
                                                                    getInstanceStatuses(limitResultsByStatus),
                                                                    asOfTime,
                                                                    getSequencingOrder(sequencingOrder),
                                                                    sequencingProperty,
                                                                    forLineage,
                                                                    forDuplicateProcessing,
                                                                    startFrom,
                                                                    pageSize,
                                                                    effectiveTime,
                                                                    methodName);

        if (relationships != null)
        {
            List<OpenMetadataRelationship> results = new ArrayList<>();

            for (Relationship relationship : relationships)
            {
                results.add(openMetadataRelationshipsConverter.getNewRelationshipBean(OpenMetadataRelationship.class,
                                                                                      relationship,
                                                                                      methodName));
            }

            return results;
        }

        return null;
    }


    /**
     * Return a list of metadata elements that match the supplied criteria.  The results can be returned over many pages.
     *
     * @param userId caller's userId
     * @param metadataElementTypeName type of interest (null means any element type)
     * @param metadataElementSubtypeName optional list of the subtypes of the metadataElementTypeName to
     *                           include in the search results. Null means all subtypes.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param searchClassifications Optional list of classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the retrieved element is for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param effectiveTime only return the element if it is effective at this time. Null means anytime. Use "new Date()" for now.
     * @param startingFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param methodName calling method
     *
     * @return a list of elements matching the supplied criteria; null means no more matching elements in the metadata
     *         store.  An empty list means every element retrieved for this page was filtered out and the caller should
     *         request the next page.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<B> findMetadataElements(String                userId,
                                        String                metadataElementTypeName,
                                        List<String>          metadataElementSubtypeName,
                                        SearchProperties      searchProperties,
                                        List<ElementStatus>   limitResultsByStatus,
                                        SearchClassifications searchClassifications,
                                        Date                  asOfTime,
                                        String                sequencingProperty,
                                        SequencingOrder       sequencingOrder,
                                        boolean               forLineage,
                                        boolean               forDuplicateProcessing,
                                        Date                  effectiveTime,
                                        int                   startingFrom,
                                        int                   pageSize,
                                        String                methodName) throws InvalidParameterException,
                                                                                 UserNotAuthorizedException,
                                                                                 PropertyServerException
    {
        return this.findMetadataElements(userId,
                                         metadataElementTypeName,
                                         metadataElementSubtypeName,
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
                                         startingFrom,
                                         pageSize,
                                         methodName);
    }


    /**
     * Return a list of metadata elements that match the supplied criteria.  The results can be returned over many pages.
     *
     * @param userId caller's userId
     * @param metadataElementTypeName type of interest (null means any element type)
     * @param metadataElementSubtypeName optional list of the subtypes of the metadataElementTypeName to
     *                           include in (or, if skipSubtypes is true, exclude from) the search results. Null means all subtypes.
     * @param skipSubtypes if true, metadataElementSubtypeName is treated as the list of subtypes to exclude from the
     *                      search results rather than the only subtypes to include.  Ignored if metadataElementSubtypeName is null.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param searchClassifications Optional list of classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the retrieved element is for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param effectiveTime only return the element if it is effective at this time. Null means anytime. Use "new Date()" for now.
     * @param startingFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param methodName calling method
     *
     * @return a list of elements matching the supplied criteria; null means no more matching elements in the metadata
     *         store.  An empty list means every element retrieved for this page was filtered out and the caller should
     *         request the next page.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<B> findMetadataElements(String                userId,
                                        String                metadataElementTypeName,
                                        List<String>          metadataElementSubtypeName,
                                        boolean               skipSubtypes,
                                        SearchProperties      searchProperties,
                                        List<ElementStatus>   limitResultsByStatus,
                                        SearchClassifications searchClassifications,
                                        Date                  asOfTime,
                                        String                sequencingProperty,
                                        SequencingOrder       sequencingOrder,
                                        boolean               forLineage,
                                        boolean               forDuplicateProcessing,
                                        Date                  effectiveTime,
                                        int                   startingFrom,
                                        int                   pageSize,
                                        String                methodName) throws InvalidParameterException,
                                                                                 UserNotAuthorizedException,
                                                                                 PropertyServerException
    {
        return super.findBeans(userId,
                               metadataElementTypeName,
                               metadataElementSubtypeName,
                               skipSubtypes,
                               this.getSearchProperties(searchProperties),
                               this.getInstanceStatuses(limitResultsByStatus),
                               this.getSearchClassifications(searchClassifications),
                               asOfTime,
                               sequencingProperty,
                               this.getSequencingOrder(sequencingOrder),
                               forLineage,
                               forDuplicateProcessing,
                               startingFrom,
                               pageSize,
                               effectiveTime,
                               methodName);
    }


    /**
     * Return a count of the metadata elements that match the supplied criteria.  This has the same search
     * semantics as findMetadataElements(), but returns the number of matching elements rather than the elements
     * themselves.
     *
     * @param userId caller's userId
     * @param metadataElementTypeName type of interest (null means any element type)
     * @param metadataElementSubtypeName optional list of the subtypes of the metadataElementTypeName to
     *                           include in the search results. Null means all subtypes.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param searchClassifications Optional list of classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param forLineage not used - accepted for call-site parity with findMetadataElements().
     * @param forDuplicateProcessing not used - accepted for call-site parity with findMetadataElements().
     * @param effectiveTime not used - accepted for call-site parity with findMetadataElements().
     * @param methodName calling method
     *
     * @return the number of elements matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public long countMetadataElements(String                userId,
                                      String                metadataElementTypeName,
                                      List<String>          metadataElementSubtypeName,
                                      SearchProperties      searchProperties,
                                      List<ElementStatus>   limitResultsByStatus,
                                      SearchClassifications searchClassifications,
                                      Date                  asOfTime,
                                      boolean               forLineage,
                                      boolean               forDuplicateProcessing,
                                      Date                  effectiveTime,
                                      String                methodName) throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        return this.countMetadataElements(userId,
                                          metadataElementTypeName,
                                          metadataElementSubtypeName,
                                          false,
                                          searchProperties,
                                          limitResultsByStatus,
                                          searchClassifications,
                                          asOfTime,
                                          forLineage,
                                          forDuplicateProcessing,
                                          effectiveTime,
                                          methodName);
    }


    /**
     * Return a count of the metadata elements that match the supplied criteria.  This has the same search
     * semantics as findMetadataElements(), but returns the number of matching elements rather than the elements
     * themselves.
     *
     * @param userId caller's userId
     * @param metadataElementTypeName type of interest (null means any element type)
     * @param metadataElementSubtypeName optional list of the subtypes of the metadataElementTypeName to
     *                           include in (or, if skipSubtypes is true, exclude from) the search results. Null means all subtypes.
     * @param skipSubtypes if true, metadataElementSubtypeName is treated as the list of subtypes to exclude from the
     *                      search results rather than the only subtypes to include.  Ignored if metadataElementSubtypeName is null.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param searchClassifications Optional list of classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param forLineage not used - accepted for call-site parity with findMetadataElements().
     * @param forDuplicateProcessing not used - accepted for call-site parity with findMetadataElements().
     * @param effectiveTime not used - accepted for call-site parity with findMetadataElements().
     * @param methodName calling method
     *
     * @return the number of elements matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public long countMetadataElements(String                userId,
                                      String                metadataElementTypeName,
                                      List<String>          metadataElementSubtypeName,
                                      boolean               skipSubtypes,
                                      SearchProperties      searchProperties,
                                      List<ElementStatus>   limitResultsByStatus,
                                      SearchClassifications searchClassifications,
                                      Date                  asOfTime,
                                      boolean               forLineage,
                                      boolean               forDuplicateProcessing,
                                      Date                  effectiveTime,
                                      String                methodName) throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        return this.countMetadataElements(userId,
                                          metadataElementTypeName,
                                          metadataElementSubtypeName,
                                          skipSubtypes,
                                          searchProperties,
                                          limitResultsByStatus,
                                          searchClassifications,
                                          asOfTime,
                                          forLineage,
                                          forDuplicateProcessing,
                                          effectiveTime,
                                          true,
                                          methodName);
    }


    /**
     * Return a count of the metadata elements that match the supplied criteria.  This has the same search
     * semantics as findMetadataElements().
     *
     * @param userId caller's userId
     * @param metadataElementTypeName type of interest (null means any element type)
     * @param metadataElementSubtypeName optional list of the subtypes of the metadataElementTypeName to
     *                                   include in (or, if skipSubtypes is true, exclude from) the results.
     * @param skipSubtypes if true, metadataElementSubtypeName lists the subtypes to exclude rather than include.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, elements in all statuses (other than DELETE) are returned.
     * @param searchClassifications Optional list of classifications to match.
     * @param asOfTime Requests a historical query of the element.  Null means return the present values.
     * @param forLineage the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime only include elements that are effective at this time
     * @param pushDown true to count in the repository, false to count what a retrieval would actually return -
     *                 see OpenMetadataAPIGenericHandler.countEntities() for what the two answers differ by
     * @param methodName calling method
     *
     * @return the number of elements matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public long countMetadataElements(String                userId,
                                      String                metadataElementTypeName,
                                      List<String>          metadataElementSubtypeName,
                                      boolean               skipSubtypes,
                                      SearchProperties      searchProperties,
                                      List<ElementStatus>   limitResultsByStatus,
                                      SearchClassifications searchClassifications,
                                      Date                  asOfTime,
                                      boolean               forLineage,
                                      boolean               forDuplicateProcessing,
                                      Date                  effectiveTime,
                                      boolean               pushDown,
                                      String                methodName) throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        return super.countEntities(userId,
                                   metadataElementTypeName,
                                   metadataElementSubtypeName,
                                   skipSubtypes,
                                   this.getSearchProperties(searchProperties),
                                   this.getInstanceStatuses(limitResultsByStatus),
                                   this.getSearchClassifications(searchClassifications),
                                   asOfTime,
                                   forLineage,
                                   forDuplicateProcessing,
                                   effectiveTime,
                                   pushDown,
                                   methodName);
    }


    /**
     * Return a list of metadata elements that match the supplied criteria, leaving out the elements that have a
     * ContentRelevance classification with one of the listed relevance classes.  The list that is returned
     * carries the number of elements that were hidden for each relevance class (see FilteredElementList).
     * The counts cover the whole result set, not just the page of results.
     *
     * @param userId caller's userId
     * @param metadataElementTypeName type of interest (null means any element type)
     * @param metadataElementSubtypeName optional list of the subtypes of the metadataElementTypeName to
     *                           include in (or, if skipSubtypes is true, exclude from) the search results. Null means all subtypes.
     * @param skipSubtypes if true, metadataElementSubtypeName is treated as the list of subtypes to exclude
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus statuses to restrict the results to.  Null means all status values (other than DELETE).
     * @param searchClassifications Optional list of classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the retrieved elements are for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param effectiveTime only return an element if it is effective at this time. Null means anytime. Use "new Date()" for now.
     * @param startingFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param skippedRelevanceClasses relevance classes to leave out; null means nothing is hidden
     * @param methodName calling method
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the caller is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<B> findMetadataElements(String                userId,
                                        String                metadataElementTypeName,
                                        List<String>          metadataElementSubtypeName,
                                        boolean               skipSubtypes,
                                        SearchProperties      searchProperties,
                                        List<ElementStatus>   limitResultsByStatus,
                                        SearchClassifications searchClassifications,
                                        Date                  asOfTime,
                                        String                sequencingProperty,
                                        SequencingOrder       sequencingOrder,
                                        boolean               forLineage,
                                        boolean               forDuplicateProcessing,
                                        Date                  effectiveTime,
                                        int                   startingFrom,
                                        int                   pageSize,
                                        List<String>          skippedRelevanceClasses,
                                        String                methodName) throws InvalidParameterException,
                                                                                 UserNotAuthorizedException,
                                                                                 PropertyServerException
    {
        if ((skippedRelevanceClasses == null) || (skippedRelevanceClasses.isEmpty()))
        {
            return this.findMetadataElements(userId,
                                             metadataElementTypeName,
                                             metadataElementSubtypeName,
                                             skipSubtypes,
                                             searchProperties,
                                             limitResultsByStatus,
                                             searchClassifications,
                                             asOfTime,
                                             sequencingProperty,
                                             sequencingOrder,
                                             forLineage,
                                             forDuplicateProcessing,
                                             effectiveTime,
                                             startingFrom,
                                             pageSize,
                                             methodName);
        }

        org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchProperties omrsSearchProperties      = this.getSearchProperties(searchProperties);
        org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchClassifications omrsSearchClassifications = this.getSearchClassifications(searchClassifications);
        List<InstanceStatus> instanceStatuses = this.getInstanceStatuses(limitResultsByStatus);

        List<B> retrievedElements = super.findBeans(userId,
                                                    metadataElementTypeName,
                                                    metadataElementSubtypeName,
                                                    skipSubtypes,
                                                    omrsSearchProperties,
                                                    instanceStatuses,
                                                    ContentRelevanceFilter.addExclusion(omrsSearchClassifications, skippedRelevanceClasses),
                                                    asOfTime,
                                                    sequencingProperty,
                                                    this.getSequencingOrder(sequencingOrder),
                                                    forLineage,
                                                    forDuplicateProcessing,
                                                    startingFrom,
                                                    pageSize,
                                                    effectiveTime,
                                                    methodName);

        if ((retrievedElements == null) && (startingFrom > 0))
        {
            return null;
        }

        Map<String, Long> hiddenElementCounts = this.countHiddenElements(userId,
                                                                         metadataElementTypeName,
                                                                         metadataElementSubtypeName,
                                                                         skipSubtypes,
                                                                         omrsSearchProperties,
                                                                         instanceStatuses,
                                                                         omrsSearchClassifications,
                                                                         asOfTime,
                                                                         forLineage,
                                                                         forDuplicateProcessing,
                                                                         effectiveTime,
                                                                         skippedRelevanceClasses,
                                                                         methodName);

        if ((retrievedElements == null) && (! this.isAnythingHidden(hiddenElementCounts)))
        {
            return null;
        }

        /*
         * The exclusion is not part of the repository's query when the caller's classification conditions use a
         * different match criteria, so the elements are checked here as well.
         */
        List<B> visibleElements = new ArrayList<>();

        if (retrievedElements != null)
        {
            for (B retrievedElement : retrievedElements)
            {
                if (! ((retrievedElement instanceof OpenMetadataElement openMetadataElement) &&
                       (ContentRelevanceFilter.isHidden(openMetadataElement, skippedRelevanceClasses))))
                {
                    visibleElements.add(retrievedElement);
                }
            }
        }

        return new FilteredElementList<>(visibleElements, hiddenElementCounts);
    }


    /**
     * Count the elements that match a search and have a ContentRelevance classification with one of the
     * relevance classes that the caller asked to leave out.  There is one count for each relevance class.
     * They are counts of what is stored: they are not reduced to the elements that the caller is permitted to see.
     *
     * @param userId caller's userId
     * @param metadataElementTypeName type of interest (null means any element type)
     * @param metadataElementSubtypeNames optional list of subtypes to include or exclude
     * @param skipSubtypes if true, metadataElementSubtypeNames is the list of subtypes to exclude
     * @param searchProperties property conditions used in the search
     * @param limitResultsByStatus statuses used in the search
     * @param searchClassifications classification conditions used in the search, before the exclusion was added
     * @param asOfTime historical query time used in the search
     * @param forLineage lineage option used in the search
     * @param forDuplicateProcessing duplicate processing option used in the search
     * @param effectiveTime effective time used in the search
     * @param skippedRelevanceClasses relevance classes that were left out
     * @param methodName calling method
     * @return map of relevance class to the number of elements hidden
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the caller is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public Map<String, Long> countHiddenElements(String               userId,
                                                 String               metadataElementTypeName,
                                                 List<String>         metadataElementSubtypeNames,
                                                 boolean              skipSubtypes,
                                                 org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchProperties               searchProperties,
                                                 List<InstanceStatus> limitResultsByStatus,
                                                 org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchClassifications               searchClassifications,
                                                 Date                 asOfTime,
                                                 boolean              forLineage,
                                                 boolean              forDuplicateProcessing,
                                                 Date                 effectiveTime,
                                                 List<String>         skippedRelevanceClasses,
                                                 String               methodName) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        Map<String, Long> hiddenElementCounts = new TreeMap<>();

        if (skippedRelevanceClasses != null)
        {
            for (String relevanceClass : skippedRelevanceClasses)
            {
                long hiddenElementCount = super.countEntities(userId,
                                                              metadataElementTypeName,
                                                              metadataElementSubtypeNames,
                                                              skipSubtypes,
                                                              searchProperties,
                                                              limitResultsByStatus,
                                                              ContentRelevanceFilter.getCountSearch(searchClassifications, relevanceClass),
                                                              asOfTime,
                                                              forLineage,
                                                              forDuplicateProcessing,
                                                              effectiveTime,
                                                              true,
                                                              methodName);

                hiddenElementCounts.put(relevanceClass, hiddenElementCount);
            }
        }

        return hiddenElementCounts;
    }


    /**
     * Has the search hidden any elements?
     *
     * @param hiddenElementCounts map of relevance class to the number of elements hidden
     * @return true if at least one element was hidden
     */
    public boolean isAnythingHidden(Map<String, Long> hiddenElementCounts)
    {
        if (hiddenElementCounts != null)
        {
            for (Long hiddenElementCount : hiddenElementCounts.values())
            {
                if ((hiddenElementCount != null) && (hiddenElementCount > 0))
                {
                    return true;
                }
            }
        }

        return false;
    }


    /**
     * Convert the omf searchProperties to OMRS searchProperties.
     *
     * @param omfSearchProperties omf searchProperties
     * @return OMRS searchProperties
     * @throws InvalidParameterException invalid property specification
     */
    private org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchProperties
                   getSearchProperties(SearchProperties omfSearchProperties) throws InvalidParameterException
    {
        if (omfSearchProperties != null)
        {
            org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchProperties
                    omrsSearchProperties = new org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchProperties();

            omrsSearchProperties.setConditions(getPropertyConditions(omfSearchProperties.getConditions()));
            omrsSearchProperties.setMatchCriteria(getMatchCriteria(omfSearchProperties.getMatchCriteria()));

            return omrsSearchProperties;
        }

        return null;
    }


    /**
     * Convert the omf searchClassifications to OMRS searchClassifications.
     *
     * @param omfSearchClassifications omf searchClassifications
     * @return OMRS searchClassifications
     * @throws InvalidParameterException invalid property specification
     */
    private org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchClassifications
                 getSearchClassifications(SearchClassifications omfSearchClassifications) throws InvalidParameterException
    {
        if (omfSearchClassifications != null)
        {
            org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchClassifications
                    omrsSearchClassifications = new org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchClassifications();

            if ((omfSearchClassifications.getConditions() != null) && (! omfSearchClassifications.getConditions().isEmpty()))
            {
                List<org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.ClassificationCondition>
                        omrsClassificationConditions = new ArrayList<>();

                for (ClassificationCondition omfClassificationCondition : omfSearchClassifications.getConditions())
                {
                    org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.ClassificationCondition
                            omrsClassificationCondition = new org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.ClassificationCondition();

                    omrsClassificationCondition.setName(omfClassificationCondition.getName());
                    omrsClassificationCondition.setMatchProperties(this.getSearchProperties(omfClassificationCondition.getSearchProperties()));

                    omrsClassificationConditions.add(omrsClassificationCondition);
                }

                if (! omrsClassificationConditions.isEmpty())
                {
                    omrsSearchClassifications.setConditions(omrsClassificationConditions);
                }
            }

            omrsSearchClassifications.setMatchCriteria(this.getMatchCriteria(omfSearchClassifications.getMatchCriteria()));

            return  omrsSearchClassifications;
        }

        return null;
    }



    /**
     * Convert the omf propertyConditions to OMRS propertyConditions.
     *
     * @param omfPropertyConditions omf propertyConditions
     * @return OMRS propertyConditions
     * @throws InvalidParameterException invalid property specification
     */
    private List<org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyCondition>
           getPropertyConditions(List<PropertyCondition> omfPropertyConditions) throws InvalidParameterException
    {
        if ((omfPropertyConditions != null) && (! omfPropertyConditions.isEmpty()))
        {
            List<org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyCondition>
                    omrsPropertyConditions = new ArrayList<>();
            for (PropertyCondition propertyCondition : omfPropertyConditions)
            {
                if (propertyCondition != null)
                {
                    org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyCondition
                            omrsPropertyCondition = new org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyCondition();

                    omrsPropertyCondition.setProperty(propertyCondition.getProperty());
                    omrsPropertyCondition.setOperator(this.getPropertyComparisonOperator(propertyCondition.getOperator()));
                    omrsPropertyCondition.setValue(this.getInstancePropertyValue(propertyCondition.getValue()));
                    omrsPropertyCondition.setNestedConditions(this.getSearchProperties(propertyCondition.getNestedConditions()));
                    omrsPropertyConditions.add(omrsPropertyCondition);
                }
            }
            return omrsPropertyConditions;
        }

        return null;
    }


    /**
     * Convert the omf property value to the OMRS InstancePropertyValue.
     *
     * @param propertyValue omf property value
     * @return OMRS InstancePropertyValue
     * @throws InvalidParameterException invalid property specification
     */
    private InstancePropertyValue getInstancePropertyValue(PropertyValue propertyValue) throws InvalidParameterException
    {
        return this.getInstancePropertyValue(propertyValue, false);
    }


    /**
     * Convert the omf property value to the OMRS InstancePropertyValue.
     * <br><br>
     * The values inside a map, array or struct are converted the same way, one by one.  They used to be handed
     * to the repository helper as plain java values, which it understands only for primitives: anything else -
     * a list held in a map&lt;string,object&gt;, such as a catalog target's array configuration properties -
     * was stored as a primitive of unknown type wrapping an omf property value object, and could not be read
     * back as what it had been.
     *
     * @param propertyValue omf property value
     * @param nested true if the value is held inside a map, array or struct.  The type of a nested value is
     *               worked out from its content when it is added (for example "array&lt;object&gt;"), so it is
     *               not required to name an attribute type that the repository knows.
     * @return OMRS InstancePropertyValue
     * @throws InvalidParameterException invalid property specification
     */
    private InstancePropertyValue getInstancePropertyValue(PropertyValue propertyValue,
                                                           boolean       nested) throws InvalidParameterException
    {
        if (propertyValue != null)
        {
            final String methodName = "getInstancePropertyValue";
            final String typeParameterName = "propertyValue.getTypeName()";

            AttributeTypeDef typeDef = repositoryHelper.getAttributeTypeDefByName(serviceName, propertyValue.getTypeName());

            if (! nested)
            {
                invalidParameterHandler.validateObject(typeDef, typeParameterName, methodName);
            }

            if (propertyValue instanceof ArrayTypePropertyValue omfPropertyValue)
            {
                return this.getArrayPropertyValue(typeDef,
                                                  propertyValue.getTypeName(),
                                                  omfPropertyValue.getArrayCount(),
                                                  this.getNestedInstanceProperties(omfPropertyValue.getArrayValues()));
            }
            else if (propertyValue instanceof EnumTypePropertyValue omfPropertyValue)
            {
                return this.getEnumPropertyValue(typeDef, propertyValue.getTypeName(), omfPropertyValue.getSymbolicName());
            }
            else if (propertyValue instanceof MapTypePropertyValue omfPropertyValue)
            {
                return this.getMapPropertyValue(typeDef,
                                                propertyValue.getTypeName(),
                                                this.getNestedInstanceProperties(omfPropertyValue.getMapValues()));
            }
            else if (propertyValue instanceof PrimitiveTypePropertyValue omfPropertyValue)
            {
                return this.getPrimitivePropertyValue(typeDef,
                                                      propertyValue.getTypeName(),
                                                      omfPropertyValue.getPrimitiveTypeCategory(),
                                                      omfPropertyValue.getPrimitiveValue());
            }
            else if (propertyValue instanceof StructTypePropertyValue omfPropertyValue)
            {
                return this.getStructPropertyValue(typeDef,
                                                   propertyValue.getTypeName(),
                                                   this.getNestedInstanceProperties(omfPropertyValue.getAttributes()));
            }
        }

        return null;
    }


    /**
     * Convert the values held inside a map, array or struct.
     *
     * @param omfProperties the nested values
     * @return OMRS instance properties, or null if there are none
     * @throws InvalidParameterException invalid property specification
     */
    private InstanceProperties getNestedInstanceProperties(ElementProperties omfProperties) throws InvalidParameterException
    {
        if ((omfProperties == null) || (omfProperties.getPropertyValueMap() == null) || (omfProperties.getPropertyValueMap().isEmpty()))
        {
            return null;
        }

        InstanceProperties instanceProperties = new InstanceProperties();

        for (String propertyName : omfProperties.getPropertyValueMap().keySet())
        {
            PropertyValue nestedValue = omfProperties.getPropertyValue(propertyName);

            /*
             * A map can hold an entry with no value.  It is left out, as it always was when nested values were
             * converted through the map view - a primitive property value with no value is refused.
             */
            if ((nestedValue instanceof PrimitiveTypePropertyValue nestedPrimitiveValue) && (nestedPrimitiveValue.getPrimitiveValue() == null))
            {
                continue;
            }

            InstancePropertyValue instancePropertyValue = this.getInstancePropertyValue(nestedValue, true);

            if (instancePropertyValue != null)
            {
                instanceProperties.setProperty(propertyName, instancePropertyValue);
            }
        }

        return instanceProperties;
    }


    /**
     * Fill in the type of an OMRS property value - from the attribute type definition if the repository knows
     * the type, otherwise from the type name the omf value carried.
     *
     * @param omrsPropertyValue value to fill in
     * @param typeDef attribute type definition, or null
     * @param typeName type name from the omf value
     */
    private void setPropertyValueType(InstancePropertyValue omrsPropertyValue,
                                      AttributeTypeDef      typeDef,
                                      String                typeName)
    {
        if (typeDef != null)
        {
            omrsPropertyValue.setTypeGUID(typeDef.getGUID());
            omrsPropertyValue.setTypeName(typeDef.getName());
        }
        else
        {
            omrsPropertyValue.setTypeName(typeName);
        }
    }


    /**
     * Create an OMRS instance property value from an omf property value.
     *
     * @param typeDef property's type definition
     * @param typeName name of the property's type
     * @param arrayCount number of elements in the array
     * @param arrayValues values in the array
     * @return OMRS property value
     */
    private ArrayPropertyValue getArrayPropertyValue(AttributeTypeDef   typeDef,
                                                     String             typeName,
                                                     int                arrayCount,
                                                     InstanceProperties arrayValues)
    {
        ArrayPropertyValue omrsPropertyValue = new ArrayPropertyValue();

        omrsPropertyValue.setHeaderVersion(InstancePropertyValue.CURRENT_INSTANCE_PROPERTY_VALUE_HEADER_VERSION);
        omrsPropertyValue.setInstancePropertyCategory(InstancePropertyCategory.ARRAY);
        this.setPropertyValueType(omrsPropertyValue, typeDef, typeName);
        omrsPropertyValue.setArrayCount(arrayCount);
        omrsPropertyValue.setArrayValues(arrayValues);

        return omrsPropertyValue;
    }


    /**
     * Create an OMRS instance property value from an omf property value.
     *
     * @param typeDef  property's type definition
     * @param symbolicName enum value
     * @return OMRS property value
     * @throws InvalidParameterException invalid property specification
     */
    private EnumPropertyValue getEnumPropertyValue(AttributeTypeDef typeDef,
                                                   String           typeName,
                                                   String           symbolicName) throws InvalidParameterException
    {
        if (typeDef == null)
        {
            /*
             * A nested enum whose type the repository does not know - its symbolic name is all there is.
             */
            EnumPropertyValue omrsPropertyValue = new EnumPropertyValue();

            omrsPropertyValue.setHeaderVersion(InstancePropertyValue.CURRENT_INSTANCE_PROPERTY_VALUE_HEADER_VERSION);
            omrsPropertyValue.setInstancePropertyCategory(InstancePropertyCategory.ENUM);
            omrsPropertyValue.setTypeName(typeName);
            omrsPropertyValue.setSymbolicName(symbolicName);

            return omrsPropertyValue;
        }

        final String methodName                = "getEnumPropertyValue";
        final String symbolicNameParameterName = "symbolicName";
        final String propertyParameterName     = "omrsPropertyValue";

        invalidParameterHandler.validateName(symbolicName, symbolicNameParameterName, methodName);
        EnumPropertyValue omrsPropertyValue = null;

        if (typeDef instanceof EnumDef enumDef)
        {
            List<EnumElementDef> enumElementDefs = enumDef.getElementDefs();

            if ((enumElementDefs != null) && (! enumElementDefs.isEmpty()))
            {
                for (EnumElementDef enumElementDef : enumElementDefs)
                {
                    if ((enumElementDef != null) &&
                            (enumElementDef.getValue() != null) &&
                            (symbolicName.equalsIgnoreCase(enumElementDef.getValue())))
                    {
                        omrsPropertyValue = new EnumPropertyValue();

                        omrsPropertyValue.setHeaderVersion(InstancePropertyValue.CURRENT_INSTANCE_PROPERTY_VALUE_HEADER_VERSION);
                        omrsPropertyValue.setInstancePropertyCategory(InstancePropertyCategory.ENUM);
                        omrsPropertyValue.setTypeGUID(typeDef.getGUID());
                        omrsPropertyValue.setTypeName(typeDef.getName());
                        omrsPropertyValue.setSymbolicName(enumElementDef.getValue());
                        omrsPropertyValue.setOrdinal(enumElementDef.getOrdinal());
                        omrsPropertyValue.setDescription(enumElementDef.getDescription());
                    }
                }
            }
        }

        if (omrsPropertyValue == null)
        {
            invalidParameterHandler.throwInvalidParameter(symbolicName, typeDef.getName(), methodName);
        }
        return omrsPropertyValue;
    }


    /**
     * Create an OMRS instance property value from an omf property value.
     *
     * @param typeDef property's type definition
     * @param typeName name of the property's type
     * @param mapValues values in the array
     * @return OMRS property value
     */
    private MapPropertyValue getMapPropertyValue(AttributeTypeDef   typeDef,
                                                 String             typeName,
                                                 InstanceProperties mapValues)
    {
        MapPropertyValue omrsPropertyValue = new MapPropertyValue();

        omrsPropertyValue.setHeaderVersion(InstancePropertyValue.CURRENT_INSTANCE_PROPERTY_VALUE_HEADER_VERSION);
        omrsPropertyValue.setInstancePropertyCategory(InstancePropertyCategory.MAP);
        this.setPropertyValueType(omrsPropertyValue, typeDef, typeName);
        omrsPropertyValue.setMapValues(mapValues);

        return omrsPropertyValue;
    }


    /**
     * Create an OMRS instance property value from an omf property value.
     *
     * @param typeDef property's type definition
     * @param primitiveTypeCategory value type
     * @param primitiveValue value
     * @return OMRS property value
     * @throws InvalidParameterException invalid property specification
     */
    private PrimitivePropertyValue getPrimitivePropertyValue(AttributeTypeDef      typeDef,
                                                             String                typeName,
                                                             PrimitiveTypeCategory primitiveTypeCategory,
                                                             Object                primitiveValue) throws InvalidParameterException
    {
        final String methodName = "getPrimitivePropertyValue";
        final String valueParameterName = "primitiveValue";
        final String categoryParameterName = "primitiveTypeCategory";

        invalidParameterHandler.validateObject(primitiveTypeCategory, categoryParameterName, methodName);
        invalidParameterHandler.validateObject(primitiveValue, valueParameterName, methodName);

        PrimitivePropertyValue
                omrsPropertyValue = new PrimitivePropertyValue();

        omrsPropertyValue.setHeaderVersion(InstancePropertyValue.CURRENT_INSTANCE_PROPERTY_VALUE_HEADER_VERSION);
        omrsPropertyValue.setInstancePropertyCategory(InstancePropertyCategory.PRIMITIVE);
        this.setPropertyValueType(omrsPropertyValue, typeDef, typeName);
        omrsPropertyValue.setPrimitiveDefCategory(this.getPrimitiveDefCategory(primitiveTypeCategory));
        omrsPropertyValue.setPrimitiveValue(primitiveValue);

        return omrsPropertyValue;
    }


    /**
     * Convert the omf primitive def category to the OMRS version
     *
     * @param omfPrimitiveTypeCategory omf version
     * @return OMRS version
     */
    private PrimitiveDefCategory
            getPrimitiveDefCategory(PrimitiveTypeCategory omfPrimitiveTypeCategory)
    {
        if (omfPrimitiveTypeCategory != null)
        {
            return switch (omfPrimitiveTypeCategory)
                           {
                               case OM_PRIMITIVE_TYPE_UNKNOWN ->
                                       PrimitiveDefCategory.OM_PRIMITIVE_TYPE_UNKNOWN;
                               case OM_PRIMITIVE_TYPE_BOOLEAN ->
                                       PrimitiveDefCategory.OM_PRIMITIVE_TYPE_BOOLEAN;
                               case OM_PRIMITIVE_TYPE_BYTE ->
                                       PrimitiveDefCategory.OM_PRIMITIVE_TYPE_BYTE;
                               case OM_PRIMITIVE_TYPE_CHAR ->
                                       PrimitiveDefCategory.OM_PRIMITIVE_TYPE_CHAR;
                               case OM_PRIMITIVE_TYPE_SHORT ->
                                       PrimitiveDefCategory.OM_PRIMITIVE_TYPE_SHORT;
                               case OM_PRIMITIVE_TYPE_INT ->
                                       PrimitiveDefCategory.OM_PRIMITIVE_TYPE_INT;
                               case OM_PRIMITIVE_TYPE_LONG ->
                                       PrimitiveDefCategory.OM_PRIMITIVE_TYPE_LONG;
                               case OM_PRIMITIVE_TYPE_FLOAT ->
                                       PrimitiveDefCategory.OM_PRIMITIVE_TYPE_FLOAT;
                               case OM_PRIMITIVE_TYPE_DOUBLE ->
                                       PrimitiveDefCategory.OM_PRIMITIVE_TYPE_DOUBLE;
                               case OM_PRIMITIVE_TYPE_BIGINTEGER ->
                                       PrimitiveDefCategory.OM_PRIMITIVE_TYPE_BIGINTEGER;
                               case OM_PRIMITIVE_TYPE_BIGDECIMAL ->
                                       PrimitiveDefCategory.OM_PRIMITIVE_TYPE_BIGDECIMAL;
                               case OM_PRIMITIVE_TYPE_STRING ->
                                       PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING;
                               case OM_PRIMITIVE_TYPE_DATE ->
                                       PrimitiveDefCategory.OM_PRIMITIVE_TYPE_DATE;
                           };
        }

        return null;
    }


    /**
     * Create an OMRS instance property value from an omf property value.
     *
     * @param typeDef property's type definition
     * @param typeName name of the property's type
     * @param attributes values in the array
     * @return OMRS property value
     */
    private StructPropertyValue getStructPropertyValue(AttributeTypeDef   typeDef,
                                                       String             typeName,
                                                       InstanceProperties attributes)
    {
        StructPropertyValue omrsPropertyValue = new StructPropertyValue();

        omrsPropertyValue.setHeaderVersion(InstancePropertyValue.CURRENT_INSTANCE_PROPERTY_VALUE_HEADER_VERSION);
        omrsPropertyValue.setInstancePropertyCategory(InstancePropertyCategory.STRUCT);
        this.setPropertyValueType(omrsPropertyValue, typeDef, typeName);
        omrsPropertyValue.setAttributes(attributes);

        return omrsPropertyValue;
    }


    /**
     * Convert the omf matchCriteria to OMRS matchCriteria.
     *
     * @param omfMatchCriteria omf matchCriteria
     * @return OMRS matchCriteria
     */
    private org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.MatchCriteria
                  getMatchCriteria(MatchCriteria omfMatchCriteria)
    {
        if (omfMatchCriteria != null)
        {
            return switch (omfMatchCriteria)
                           {
                               case ALL ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.MatchCriteria.ALL;
                               case ANY ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.MatchCriteria.ANY;
                               case NONE ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.MatchCriteria.NONE;
                           };
        }

        return null;
    }


    /**
     * Return the end match criteria to use.
     * <br>
     * A caller that names the ends of the relationships it wants, but does not say how those ends should be
     * matched, means all of them: BOTH.  Left as null the end criteria are dropped and the caller is handed
     * every relationship of the requested type rather than the ones asked for - a wrong answer rather than
     * an error.  Where no ends are named the criteria stay null, because the repository rejects a criteria
     * that has no ends to apply to.
     *
     * @param endMatchCriteria criteria as supplied by the caller
     * @param end1EntityGUIDs entities named at end 1
     * @param end1EntityTypeName type required at end 1
     * @param end2EntityGUIDs entities named at end 2
     * @param end2EntityTypeName type required at end 2
     * @return criteria to use
     */
    private EndMatchCriteria getDefaultedEndMatchCriteria(EndMatchCriteria endMatchCriteria,
                                                          List<String>     end1EntityGUIDs,
                                                          String           end1EntityTypeName,
                                                          List<String>     end2EntityGUIDs,
                                                          String           end2EntityTypeName)
    {
        if (endMatchCriteria != null)
        {
            return endMatchCriteria;
        }

        if (((end1EntityGUIDs != null) && (! end1EntityGUIDs.isEmpty())) || (end1EntityTypeName != null)
                    || ((end2EntityGUIDs != null) && (! end2EntityGUIDs.isEmpty())) || (end2EntityTypeName != null))
        {
            return EndMatchCriteria.BOTH;
        }

        return null;
    }


    /**
     * Convert the omf matchCriteria to OMRS matchCriteria.
     *
     * @param omfEndMatchCriteria omf EndMatchCriteria
     * @return OMRS EndMatchCriteria
     */
    private org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.EndMatchCriteria
    getEndMatchCriteria(EndMatchCriteria omfEndMatchCriteria)
    {
        if (omfEndMatchCriteria != null)
        {
            return switch (omfEndMatchCriteria)
            {
                case BOTH ->
                        org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.EndMatchCriteria.BOTH;
                case ANY ->
                        org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.EndMatchCriteria.ANY;
                case NONE ->
                        org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.EndMatchCriteria.NONE;
            };
        }

        return null;
    }


    /**
     * Convert the omf propertyComparisonOperator to the OMRS propertyComparisonOperator.
     *
     * @param omfPropertyComparisonOperator omf propertyComparisonOperator
     * @return OMRS propertyComparisonOperator
     */
    private org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator
                 getPropertyComparisonOperator(PropertyComparisonOperator omfPropertyComparisonOperator)
    {
        if (omfPropertyComparisonOperator != null)
        {
            return switch (omfPropertyComparisonOperator)
                           {
                               case EQ ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.EQ;
                               case NEQ ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.NEQ;
                               case LT ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.LT;
                               case LTE ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.LTE;
                               case GT ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.GT;
                               case GTE ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.GTE;
                               case IN ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.IN;
                               case IS_NULL ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.IS_NULL;
                               case NOT_NULL ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.NOT_NULL;
                               case LIKE ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.LIKE;
                               case NOT_LIKE ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.NOT_LIKE;
                               case CASE_INSENSITIVE_LIKE ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.CASE_INSENSITIVE_LIKE;
                               case CASE_INSENSITIVE_NOT_LIKE ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.CASE_INSENSITIVE_NOT_LIKE;
                               case STARTS_WITH ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.STARTS_WITH;
                               case ENDS_WITH ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.ENDS_WITH;
                               case CASE_INSENSITIVE_STARTS_WITH ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.CASE_INSENSITIVE_STARTS_WITH;
                               case CASE_INSENSITIVE_ENDS_WITH ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.CASE_INSENSITIVE_ENDS_WITH;
                               case CASE_INSENSITIVE_EQ ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator.CASE_INSENSITIVE_EQ;
                           };
        }

        return null;
    }


    /**
     * Convert the omf sequencingOrder to the OMRS sequencingOrder.
     *
     * @param omfSequencingOrder omf sequencingOrder
     * @return OMRS sequencingOrder
     */
    public org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder
                getSequencingOrder(SequencingOrder omfSequencingOrder)
    {
        if (omfSequencingOrder != null)
        {
            return switch (omfSequencingOrder)
                           {
                               case ANY ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder.ANY;
                               case GUID ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder.GUID;
                               case CREATION_DATE_RECENT ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder.CREATION_DATE_RECENT;
                               case CREATION_DATE_OLDEST ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder.CREATION_DATE_OLDEST;
                               case LAST_UPDATE_RECENT ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder.LAST_UPDATE_RECENT;
                               case LAST_UPDATE_OLDEST ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder.LAST_UPDATE_OLDEST;
                               case PROPERTY_ASCENDING ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder.PROPERTY_ASCENDING;
                               case PROPERTY_DESCENDING ->
                                       org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder.PROPERTY_DESCENDING;
                           };
        }

        return null;
    }

    /**
     * Convert a list of omf ElementStatuses into a list of OMRS InstanceStatuses.
     *
     * @param elementStatuses omf ElementStatuses
     * @return OMRS InstanceStatuses
     */
    public List<InstanceStatus> getInstanceStatuses(List<ElementStatus> elementStatuses)
    {
        if (elementStatuses != null)
        {
            List<InstanceStatus> instanceStatuses = new ArrayList<>();

            for(ElementStatus elementStatus : elementStatuses)
            {
                if (elementStatus != null)
                {
                    instanceStatuses.add(getInstanceStatus(elementStatus));
                }
            }

            if (! instanceStatuses.isEmpty())
            {
                return instanceStatuses;
            }
        }

        return null;
    }


    /**
     * Convert an omf ElementStatus into an OMRS InstanceStatus.
     *
     * @param elementStatus omf ElementStatus
     * @return OMRS InstanceStatus
     */
    private InstanceStatus getInstanceStatus(ElementStatus elementStatus)
    {
        if (elementStatus != null)
        {
            return switch (elementStatus)
                           {
                               case UNKNOWN -> InstanceStatus.UNKNOWN;
                               case ACTIVE -> InstanceStatus.ACTIVE;
                               case INVALID -> InstanceStatus.INVALID;
                               case DELETED -> InstanceStatus.DELETED;
                               case OTHER -> InstanceStatus.OTHER;
                           };
        }

        return null;
    }


    /**
     * Return a list of relationships that match the requested conditions.  The results can be received as a series of pages.
     *
     * @param userId caller's userId
     * @param relationshipTypeName relationship's type.  Null means all types
     *                             (but may be slow so not recommended).
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include in
     *                                 (or, if skipSubtypes is true, exclude from) the search results.
     * @param skipSubtypes if true, relationshipSubtypeNames is treated as the list of subtypes to exclude from the
     *                     search results rather than the only subtypes to include.  Ignored if relationshipSubtypeNames is null.
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end1EntityTypeName optional name of the type that the entity at end 1 must belong to.  Subtypes
     *                           of the named type match too.  It is independent of the end 1 guids.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param end2EntityTypeName optional name of the type that the entity at end 2 must belong to.  Subtypes
     *                           of the named type match too.  It is independent of the end 2 guids.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param searchProperties Optional list of relationship property conditions to match.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the retrieved elements are for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param effectiveTime only return an element if it is effective at this time. Null means anytime. Use "new Date()" for now.
     * @param startFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param methodName calling method
     *
     * @return a list of relationships.  Null means no more matching relationships.  An empty list means every
     *         relationship retrieved for this page was filtered out and the caller should request the next page.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public  List<OpenMetadataRelationship> findRelationshipsBetweenMetadataElements(String              userId,
                                                                                    String              relationshipTypeName,
                                                                                    List<String>        relationshipSubtypeNames,
                                                                                    boolean             skipSubtypes,
                                                                                    List<String>        end1EntityGUIDs,
                                                                                    String              end1EntityTypeName,
                                                                                    List<String>        end2EntityGUIDs,
                                                                                    String              end2EntityTypeName,
                                                                                    EndMatchCriteria    endMatchCriteria,
                                                                                    SearchProperties    searchProperties,
                                                                                    List<ElementStatus> limitResultsByStatus,
                                                                                    Date                asOfTime,
                                                                                    String              sequencingProperty,
                                                                                    SequencingOrder     sequencingOrder,
                                                                                    boolean             forLineage,
                                                                                    boolean             forDuplicateProcessing,
                                                                                    Date                effectiveTime,
                                                                                    int                 startFrom,
                                                                                    int                 pageSize,
                                                                                    String              methodName) throws InvalidParameterException,
                                                                                                                           UserNotAuthorizedException,
                                                                                                                           PropertyServerException
    {
        invalidParameterHandler.validateUserId(userId, methodName);

        List<Relationship> relationships = this.findAttachmentLinks(userId,
                                                                    relationshipTypeName,
                                                                    relationshipSubtypeNames,
                                                                    skipSubtypes,
                                                                    end1EntityGUIDs,
                                                                    this.getOptionalEntityTypeGUID(end1EntityTypeName),
                                                                    end2EntityGUIDs,
                                                                    this.getOptionalEntityTypeGUID(end2EntityTypeName),
                                                                    this.getEndMatchCriteria(this.getDefaultedEndMatchCriteria(endMatchCriteria,
                                                                                                                                end1EntityGUIDs,
                                                                                                                                end1EntityTypeName,
                                                                                                                                end2EntityGUIDs,
                                                                                                                                end2EntityTypeName)),
                                                                    this.getSearchProperties(searchProperties),
                                                                    this.getInstanceStatuses(limitResultsByStatus),
                                                                    asOfTime,
                                                                    sequencingProperty,
                                                                    this.getSequencingOrder(sequencingOrder),
                                                                    forLineage,
                                                                    forDuplicateProcessing,
                                                                    startFrom,
                                                                    pageSize,
                                                                    effectiveTime,
                                                                    methodName);

        if (relationships != null)
        {
            List<OpenMetadataRelationship> results = new ArrayList<>();

            for (Relationship relationship : relationships)
            {
                if (relationship != null)
                {
                    results.add(openMetadataRelationshipsConverter.getNewRelationshipBean(OpenMetadataRelationship.class,
                                                                                          relationship,
                                                                                          methodName));
                }
            }

            /*
             * Empty (rather than null) when every relationship on this page was filtered out, so paging continues.
             */
            return results;
        }

        return null;
    }


    /**
     * Return a count of the relationships that match the requested conditions.  This has the same search
     * semantics as findRelationshipsBetweenMetadataElements(), but returns the number of matching relationships
     * rather than the relationships themselves.
     *
     * @param userId caller's userId
     * @param relationshipTypeName relationship's type.  Null means all types
     *                             (but may be slow so not recommended).
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include in
     *                                 (or, if skipSubtypes is true, exclude from) the search results.
     * @param skipSubtypes if true, relationshipSubtypeNames is treated as the list of subtypes to exclude from the
     *                     search results rather than the only subtypes to include.  Ignored if relationshipSubtypeNames is null.
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end1EntityTypeName optional name of the type that the entity at end 1 must belong to.  Subtypes
     *                           of the named type match too.  It is independent of the end 1 guids.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param end2EntityTypeName optional name of the type that the entity at end 2 must belong to.  Subtypes
     *                           of the named type match too.  It is independent of the end 2 guids.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param searchProperties Optional list of relationship property conditions to match.
     * @param forLineage applied only when pushDown is false, where the retrieval uses it.
     * @param forDuplicateProcessing applied only when pushDown is false, where the retrieval uses it.
     * @param effectiveTime applied only when pushDown is false, where the retrieval uses it.
     * @param pushDown true to count in the repository, false to count what a retrieval would actually return -
     *                 see OpenMetadataAPIGenericHandler.countAttachmentLinks() for what the two answers differ by.
     * @param methodName calling method
     *
     * @return the number of relationships matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters are is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public  long countRelationshipsBetweenMetadataElements(String              userId,
                                                           String              relationshipTypeName,
                                                           List<String>        relationshipSubtypeNames,
                                                           boolean             skipSubtypes,
                                                           List<String>        end1EntityGUIDs,
                                                           String              end1EntityTypeName,
                                                           List<String>        end2EntityGUIDs,
                                                           String              end2EntityTypeName,
                                                           EndMatchCriteria    endMatchCriteria,
                                                           SearchProperties    searchProperties,
                                                           List<ElementStatus> limitResultsByStatus,
                                                           Date                asOfTime,
                                                           boolean             forLineage,
                                                           boolean             forDuplicateProcessing,
                                                           Date                effectiveTime,
                                                           boolean             pushDown,
                                                           String              methodName) throws InvalidParameterException,
                                                                                                  UserNotAuthorizedException,
                                                                                                  PropertyServerException
    {
        invalidParameterHandler.validateUserId(userId, methodName);

        return this.countAttachmentLinks(userId,
                                         relationshipTypeName,
                                         relationshipSubtypeNames,
                                         skipSubtypes,
                                         end1EntityGUIDs,
                                         this.getOptionalEntityTypeGUID(end1EntityTypeName),
                                         end2EntityGUIDs,
                                         this.getOptionalEntityTypeGUID(end2EntityTypeName),
                                         this.getEndMatchCriteria(this.getDefaultedEndMatchCriteria(endMatchCriteria,
                                                                                                     end1EntityGUIDs,
                                                                                                     end1EntityTypeName,
                                                                                                     end2EntityGUIDs,
                                                                                                     end2EntityTypeName)),
                                         this.getSearchProperties(searchProperties),
                                         this.getInstanceStatuses(limitResultsByStatus),
                                         asOfTime,
                                         forLineage,
                                         forDuplicateProcessing,
                                         effectiveTime,
                                         pushDown,
                                         methodName);
    }


    /**
     * Retrieve the relationships that are of the correct type.
     *
     * @param userId caller's userId
     * @param typeName   specific type of element (and their subtypes) to retrieve
     * @param limitResultsByStatus By default, relationships in all non-DELETED statuses are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all
     *                             status values except DELETED.
     * @param forLineage the retrieved element is for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param effectiveTime only return the element if it is effective at this time. Null means anytime. Use "new Date()" for now.
     * @param startFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param methodName calling method
     *
     * @return list of matching relationships.  Null means no more matching relationships.  An empty list means every
     *         relationship retrieved for this page was filtered out and the caller should request the next page.
     * @throws InvalidParameterException the qualified name is null
     * @throws UserNotAuthorizedException the governance action service is not able to access the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<OpenMetadataRelationship> getRelationshipsByType(String              userId,
                                                                 String              typeName,
                                                                 boolean             forLineage,
                                                                 boolean             forDuplicateProcessing,
                                                                 List<ElementStatus> limitResultsByStatus,
                                                                 Date                asOfTime,
                                                                 String              sequencingProperty,
                                                                 SequencingOrder     sequencingOrder,
                                                                 Date                effectiveTime,
                                                                 int                 startFrom,
                                                                 int                 pageSize,
                                                                 String              methodName) throws InvalidParameterException,
                                                                                                        UserNotAuthorizedException,
                                                                                                        PropertyServerException
    {
        final String typeParameterName = "typeName";

        invalidParameterHandler.validateUserId(userId, methodName);

        /*
         * A page size of zero means the server's maximum page size.  Passed on unchanged, zero would ask the
         * repository for every matching instance.
         */
        int validatedPageSize = invalidParameterHandler.validatePaging(startFrom, pageSize, methodName);
        invalidParameterHandler.validateName(typeName, typeParameterName, methodName);

        String typeGUID = invalidParameterHandler.validateTypeName(typeName,
                                                                   null,
                                                                   serviceName,
                                                                   methodName,
                                                                   repositoryHelper);


        List<Relationship> relationships = repositoryHandler.getRelationshipsForType(userId,
                                                                                     typeGUID,
                                                                                     typeName,
                                                                                     this.getInstanceStatuses(limitResultsByStatus),
                                                                                     startFrom,
                                                                                     validatedPageSize,
                                                                                     asOfTime,
                                                                                     sequencingProperty,
                                                                                     getSequencingOrder(sequencingOrder),
                                                                                     effectiveTime,
                                                                                     methodName);

        if (relationships != null)
        {
            List<OpenMetadataRelationship> results = new ArrayList<>();
            List<String>                   validatedAnchorGUIDs = new ArrayList<>();

            for (Relationship relationship : relationships)
            {
                if (relationship != null)
                {
                    try
                    {
                        validateRelationship(userId,
                                             relationship,
                                             validatedAnchorGUIDs,
                                             forLineage,
                                             forDuplicateProcessing,
                                             effectiveTime,
                                             methodName);

                        /*
                         * Entity is added if validate anchor relationship does not throw an exception.
                         */
                        results.add(openMetadataRelationshipsConverter.getNewRelationshipBean(OpenMetadataRelationship.class,
                                                                                              relationship,
                                                                                              methodName));
                    }
                    catch (InvalidParameterException | PropertyServerException | UserNotAuthorizedException notVisible)
                    {
                        log.debug("Skip relationship " + relationship.getGUID());
                    }
                }
            }

            /*
             * Empty (rather than null) when every relationship on this page was filtered out, so paging continues.
             */
            return results;
        }

        return null;
    }


    /**
     * Convert OMRS relationships into OpenMetadataRelationships
     *
     * @param relationships relationships retrieved from the repository
     * @param methodName calling method
     * @return list of relationships or null
     * @throws PropertyServerException unable to convert relationship
     */
    public List<OpenMetadataRelationship> convertOpenMetadataRelationships(List<Relationship> relationships,
                                                                           String             methodName) throws PropertyServerException
    {
        if (relationships != null)
        {
            List<OpenMetadataRelationship> results = new ArrayList<>();

            for (Relationship relationship : relationships)
            {
                if (relationship != null)
                {
                    results.add(openMetadataRelationshipsConverter.getNewRelationshipBean(OpenMetadataRelationship.class,
                                                                                          relationship,
                                                                                          methodName));
                }
            }

            return results;
        }

        return null;
    }


    /**
     * Create a new metadata element in the metadata store.  The type name comes from the open metadata types.
     * The selected type also controls the names and types of the properties that are allowed.
     * This version of the method allows access to advanced features such as multiple states and
     * effectivity dates.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param metadataElementTypeName type name of the new metadata element
     * @param initialClassifications map of classification names to classification properties to include in the entity creation request
     * @param anchorGUID unique identifier of the element that should be the anchor for the new element. Set to null if no anchor,
     *                   or the Anchors classification is included in the initial classifications.
     * @param isOwnAnchor flag to indicate if the new entity should be anchored to itself
     * @param anchorScopeGUIDs unique identifiers of the element that represents a broader scope that the anchor belongs to.
     *                        If anchorScopeGUIDs is null, the value is taken from the anchor element.
     * @param properties properties of the new metadata element
     * @param parentGUID unique identifier of optional parent entity
     * @param parentRelationshipTypeName type of relationship to connect the new element to the parent
     * @param parentRelationshipProperties properties to include in parent relationship
     * @param parentAtEnd1 which end should the parent GUID go in the relationship
     * @param forLineage             the retrieved elements are for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param effectiveTime the time that the retrieved elements must be effective for
     * @param methodName calling method
     *
     * @return unique identifier of the new metadata element
     *
     * @throws InvalidParameterException the type name, status or one of the properties is invalid
     * @throws UserNotAuthorizedException the governance action service is not authorized to create this type of element
     * @throws PropertyServerException a problem with the metadata store
     */
    public String createMetadataElementInStore(String                            userId,
                                               String                            externalSourceGUID,
                                               String                            externalSourceName,
                                               String                            metadataElementTypeName,
                                               Map<String, NewElementProperties> initialClassifications,
                                               String                            anchorGUID,
                                               boolean                           isOwnAnchor,
                                               List<String>                      anchorScopeGUIDs,
                                               NewElementProperties              properties,
                                               String                            parentGUID,
                                               String                            parentRelationshipTypeName,
                                               NewElementProperties              parentRelationshipProperties,
                                               boolean                           parentAtEnd1,
                                               boolean                           forLineage,
                                               boolean                           forDuplicateProcessing,
                                               Date                              effectiveTime,
                                               String                            methodName) throws InvalidParameterException,
                                                                                                    UserNotAuthorizedException,
                                                                                                    PropertyServerException
    {
        final String elementTypeParameterName = "metadataElementTypeName";
        final String anchorGUIDParameterName  = "anchorGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(metadataElementTypeName, elementTypeParameterName, methodName);

        String metadataElementTypeGUID = invalidParameterHandler.validateTypeName(metadataElementTypeName,
                                                                                  OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                                  serviceName,
                                                                                  methodName,
                                                                                  repositoryHelper);

        if (repositoryHelper.isTypeOf(serviceName, metadataElementTypeName, OpenMetadataType.REFERENCEABLE.typeName))
        {
            String qualifiedName = propertyHelper.getStringProperty(serviceName,
                                                                    OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                    properties,
                                                                    methodName);

            invalidParameterHandler.validateName(qualifiedName, OpenMetadataProperty.QUALIFIED_NAME.name, methodName);
        }

        String parentRelationshipTypeGUID = null;
        if (parentGUID != null)
        {
            final String parentRelationshipTypeNameParameterName = "parentRelationshipTypeName";
            final String parentGUIDParameterName = "parentGUID";

            invalidParameterHandler.validateName(parentRelationshipTypeName, parentRelationshipTypeNameParameterName, methodName);

            parentRelationshipTypeGUID = invalidParameterHandler.validateTypeName(parentRelationshipTypeName,
                                                                                  null,
                                                                                  serviceName,
                                                                                  methodName,
                                                                                  repositoryHelper);


            EntityDetail parentEntity = this.getEntityFromRepository(userId,
                                                                     parentGUID,
                                                                     parentGUIDParameterName,
                                                                     OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                     null,
                                                                     null,
                                                                     forLineage,
                                                                     forDuplicateProcessing,
                                                                     null,
                                                                     effectiveTime,
                                                                     false,
                                                                     methodName);

            if (parentEntity == null)
            {
                /*
                 * The parent entity is not available.  This should not happen as an exception is thrown
                 * if the guid is invalid or the caller does not have access.  This exception is to make sure
                 * the creation request does not happen.
                 */
                invalidParameterHandler.throwUnknownElement(userId,
                                                            parentGUID,
                                                            OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                            serviceName,
                                                            serverName,
                                                            methodName);
            }
            else
            {
                /*
                 * Check that the parent is of the correct type.
                 */
                TypeDef relationshipTypeDef = repositoryHelper.getTypeDefByName(serviceName, parentRelationshipTypeName);

                if (relationshipTypeDef instanceof RelationshipDef relationshipDef)
                {
                    if (parentAtEnd1)
                    {
                        invalidParameterHandler.validateTypeName(parentEntity.getType().getTypeDefName(),
                                                                 relationshipDef.getEndDef1().getEntityType().getName(),
                                                                 serviceName,
                                                                 methodName,
                                                                 repositoryHelper);
                    }
                    else
                    {
                        invalidParameterHandler.validateTypeName(parentEntity.getType().getTypeDefName(),
                                                                 relationshipDef.getEndDef2().getEntityType().getName(),
                                                                 serviceName,
                                                                 methodName,
                                                                 repositoryHelper);
                    }
                }

                /*
                 * Check that the user is permitted to link the new element to the parent.
                 */
                this.validateParentLinkRequest(userId,
                                               metadataElementTypeGUID,
                                               metadataElementTypeName,
                                               isOwnAnchor,
                                               anchorGUID,
                                               parentEntity,
                                               parentGUIDParameterName,
                                               parentRelationshipTypeName,
                                               parentAtEnd1,
                                               forLineage,
                                               forDuplicateProcessing,
                                               effectiveTime,
                                               methodName);
            }
        }

        MetadataElementBuilder builder;

        if (properties != null)
        {
            builder = new MetadataElementBuilder(metadataElementTypeGUID,
                                                 metadataElementTypeName,
                                                 getElementPropertiesAsOMRSMap(properties),
                                                 properties.getEffectiveFrom(),
                                                 properties.getEffectiveTo(),
                                                 repositoryHelper,
                                                 serviceName,
                                                 serverName);
        }
        else
        {
            builder = new MetadataElementBuilder(metadataElementTypeGUID,
                                                 metadataElementTypeName,
                                                 null,
                                                 null,
                                                 null,
                                                 repositoryHelper,
                                                 serviceName,
                                                 serverName);
        }

        if (initialClassifications != null)
        {
            for (String classificationName : initialClassifications.keySet())
            {
                ElementProperties classificationProperties = initialClassifications.get(classificationName);

                Map<String,InstancePropertyValue> instancePropertyValueMap = null;
                if (classificationProperties != null)
                {
                    instancePropertyValueMap = this.getElementPropertiesAsOMRSMap(classificationProperties);
                }

                builder.setClassification(userId,
                                          externalSourceGUID,
                                          externalSourceName,
                                          classificationName,
                                          instancePropertyValueMap,
                                          null,
                                          null,
                                          methodName);
            }
        }

        String metadataElementGUID = this.createBeanInRepository(userId,
                                                                 externalSourceGUID,
                                                                 externalSourceName,
                                                                 metadataElementTypeGUID,
                                                                 metadataElementTypeName,
                                                                 builder,
                                                                 isOwnAnchor,
                                                                 anchorGUID,
                                                                 anchorScopeGUIDs,
                                                                 true,
                                                                 effectiveTime,
                                                                 methodName);

        createParentRelationships(userId,
                                  externalSourceGUID,
                                  externalSourceName,
                                  metadataElementGUID,
                                  parentGUID,
                                  parentRelationshipTypeGUID,
                                  parentRelationshipProperties,
                                  parentAtEnd1,
                                  methodName);

        return metadataElementGUID;
    }


    /**
     * Add parent relationships.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param metadataElementGUID     newly created element
     * @param parentGUID              requested parent
     * @param parentRelationshipTypeGUID requested parent relationship type GUID
     * @param parentRelationshipProperties  requested parent relationship properties
     * @param parentAtEnd1            which end to attach the parent
     * @param methodName calling method
     *
     * @throws InvalidParameterException the type name, status, or one of the properties is invalid
     * @throws UserNotAuthorizedException the caller is not authorized to create this element
     * @throws PropertyServerException a problem with the metadata store
     */
    private void createParentRelationships(String               userId,
                                           String               externalSourceGUID,
                                           String               externalSourceName,
                                           String               metadataElementGUID,
                                           String               parentGUID,
                                           String               parentRelationshipTypeGUID,
                                           NewElementProperties parentRelationshipProperties,
                                           boolean              parentAtEnd1,
                                           String               methodName) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        final String parentGUIDParameterName = "parentGUID";
        final String metadataElementGUIDParameterName = "metadataElementGUID";

        if (metadataElementGUID != null)
        {
            if (parentGUID != null)
            {
                MetadataElementBuilder builder = new MetadataElementBuilder(repositoryHelper, serviceName, serverName);

                InstanceProperties relationshipProperties = null;

                if (parentRelationshipProperties != null)
                {
                    relationshipProperties = builder.getInstanceProperties(this.getElementPropertiesAsOMRSMap(parentRelationshipProperties),
                                                                           parentRelationshipProperties.getEffectiveFrom(),
                                                                           parentRelationshipProperties.getEffectiveTo());
                }

                if (parentAtEnd1)
                {
                    uncheckedLinkElementToElement(userId,
                                                  externalSourceGUID,
                                                  externalSourceName,
                                                  parentGUID,
                                                  parentGUIDParameterName,
                                                  metadataElementGUID,
                                                  metadataElementGUIDParameterName,
                                                  parentRelationshipTypeGUID,
                                                  relationshipProperties,
                                                  methodName);
                }
                else
                {
                    uncheckedLinkElementToElement(userId,
                                                  externalSourceGUID,
                                                  externalSourceName,
                                                  metadataElementGUID,
                                                  metadataElementGUIDParameterName,
                                                  parentGUID,
                                                  parentGUIDParameterName,
                                                  parentRelationshipTypeGUID,
                                                  relationshipProperties,
                                                  methodName);
                }
            }
        }
    }


    /**
     * Create a new metadata element in the metadata store from a template.  The type name comes from the open metadata types.
     * The selected type also controls the names and types of the properties that are allowed.
     * This version of the method allows access to advanced features such as multiple states and
     * effectivity dates.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param suppliedMetadataElementTypeName type name of the new metadata element
     * @param anchorGUID unique identifier of the element that should be the anchor for the new element. Set to null if no anchor,
     *                   or the Anchors classification is included in the initial classifications.
     * @param isOwnAnchor flag to indicate if the new entity should be anchored to itself
     * @param anchorScopeGUIDs unique identifier of the element that represents a broader scope that the anchor belongs to.
     *                        If anchorScopeGUIDs is null, the value is taken from the anchor element.
     * @param allowRetrieve can an existing element be returned if it exists
     * @param effectiveFrom the date when this element is active - null for active on creation
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     * @param templateGUID the unique identifier of the existing element to copy
     * @param replacementProperties overlay properties of the new metadata element
     * @param replacementClassifications overlay properties of the new metadata element
     * @param placeholderPropertyValues values to override placeholder variables in the template
     * @param parentGUID unique identifier of optional parent entity
     * @param parentRelationshipTypeName type of relationship to connect the new element to the parent
     * @param parentRelationshipProperties properties to include in parent relationship
     * @param parentAtEnd1 which end should the parent GUID go in the relationship
     * @param forLineage             the retrieved elements are for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param effectiveTime the time that the retrieved elements must be effective for
     * @param deepCopy is the a deepCopy (default = true)
     * @param templateSubstitute is this element a template substitute (used as the "other end" of a new/updated relationship)
     *
     * @param methodName calling method
     *
     * @return unique identifier of the new metadata element
     *
     * @throws InvalidParameterException the type name, status, or one of the properties is invalid
     * @throws UserNotAuthorizedException the service is not authorized to create this type of element
     * @throws PropertyServerException a problem with the metadata store
     */
    public String createMetadataElementFromTemplate(String                            userId,
                                                    String                            externalSourceGUID,
                                                    String                            externalSourceName,
                                                    String                            suppliedMetadataElementTypeName,
                                                    String                            anchorGUID,
                                                    boolean                           isOwnAnchor,
                                                    List<String>                      anchorScopeGUIDs,
                                                    boolean                           allowRetrieve,
                                                    Date                              effectiveFrom,
                                                    Date                              effectiveTo,
                                                    String                            templateGUID,
                                                    ElementProperties                 replacementProperties,
                                                    Map<String, NewElementProperties> replacementClassifications,
                                                    Map<String, String>               placeholderPropertyValues,
                                                    String                            parentGUID,
                                                    String                            parentRelationshipTypeName,
                                                    NewElementProperties              parentRelationshipProperties,
                                                    boolean                           parentAtEnd1,
                                                    boolean                           forLineage,
                                                    boolean                           forDuplicateProcessing,
                                                    Date                              effectiveTime,
                                                    boolean                           deepCopy,
                                                    boolean                           templateSubstitute,
                                                    String                            methodName) throws InvalidParameterException,
                                                                                                         UserNotAuthorizedException,
                                                                                                         PropertyServerException
    {
        final String templateGUIDParameterName = "templateGUID";
        final String anchorGUIDParameterName = "anchorGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(templateGUID, templateGUIDParameterName, methodName);

        String parentRelationshipTypeGUID = null;
        if (parentGUID != null)
        {
            final String parentRelationshipTypeNameParameterName = "parentRelationshipTypeName";

            invalidParameterHandler.validateName(parentRelationshipTypeName, parentRelationshipTypeNameParameterName, methodName);

            parentRelationshipTypeGUID = invalidParameterHandler.validateTypeName(parentRelationshipTypeName,
                                                                                  null,
                                                                                  serviceName,
                                                                                  methodName,
                                                                                  repositoryHelper);
        }

        String metadataElementTypeName = suppliedMetadataElementTypeName;

        /*
         * The new element is the template's type unless the caller asks for one of its subtypes.  A supertype - such
         * as the Asset that the asset handlers pass - only checks the template, so the properties and classifications
         * are validated against the type the new element will actually be.
         */
        EntityDetail templateEntity = this.getEntityFromRepository(userId,
                                                                   templateGUID,
                                                                   templateGUIDParameterName,
                                                                   OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                   null,
                                                                   null,
                                                                   forLineage,
                                                                   forDuplicateProcessing,
                                                                   null,
                                                                   effectiveTime,
                                                                   false,
                                                                   methodName);

        if ((templateEntity != null) &&
                ((metadataElementTypeName == null) ||
                 (repositoryHelper.isTypeOf(serviceName, templateEntity.getType().getTypeDefName(), metadataElementTypeName))))
        {
            metadataElementTypeName = templateEntity.getType().getTypeDefName();
        }


        String metadataElementTypeGUID = invalidParameterHandler.validateTypeName(metadataElementTypeName,
                                                                                  OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                                  serviceName,
                                                                                  methodName,
                                                                                  repositoryHelper);

        if (parentGUID != null)
        {
            final String parentGUIDParameterName = "parentGUID";

            EntityDetail parentEntity = this.getEntityFromRepository(userId,
                                                                     parentGUID,
                                                                     parentGUIDParameterName,
                                                                     OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                     null,
                                                                     null,
                                                                     forLineage,
                                                                     forDuplicateProcessing,
                                                                     null,
                                                                     effectiveTime,
                                                                     false,
                                                                     methodName);

            if (parentEntity == null)
            {
                invalidParameterHandler.throwUnknownElement(userId,
                                                            parentGUID,
                                                            OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                            serviceName,
                                                            serverName,
                                                            methodName);
            }

            /*
             * Check that the user is permitted to link the new element to the parent.
             */
            this.validateParentLinkRequest(userId,
                                           metadataElementTypeGUID,
                                           metadataElementTypeName,
                                           isOwnAnchor,
                                           anchorGUID,
                                           parentEntity,
                                           parentGUIDParameterName,
                                           parentRelationshipTypeName,
                                           parentAtEnd1,
                                           forLineage,
                                           forDuplicateProcessing,
                                           effectiveTime,
                                           methodName);
        }

        MetadataElementBuilder builder = new MetadataElementBuilder(metadataElementTypeGUID,
                                                                    metadataElementTypeName,
                                                                    getElementPropertiesAsOMRSMap(replacementProperties),
                                                                    effectiveFrom,
                                                                    effectiveTo,
                                                                    repositoryHelper,
                                                                    serviceName,
                                                                    serverName);

        if (replacementClassifications != null)
        {
            for (String classificationName : replacementClassifications.keySet())
            {
                if (classificationName != null)
                {
                    NewElementProperties classificationProperties = replacementClassifications.get(classificationName);
                    builder.setClassification(userId,
                                              externalSourceGUID,
                                              externalSourceName,
                                              classificationName,
                                              getElementPropertiesAsOMRSMap(classificationProperties),
                                              classificationProperties.getEffectiveFrom(),
                                              classificationProperties.getEffectiveTo(),
                                              methodName);
                }
            }
        }

        /*
         * If an anchor entity is supplied, make sure it is saved in the builder
         */
        if (anchorGUID != null)
        {
            setUpAnchorsClassificationFromAnchor(userId,
                                                 anchorGUID,
                                                 anchorGUIDParameterName,
                                                 anchorScopeGUIDs,
                                                 builder,
                                                 forLineage,
                                                 forDuplicateProcessing,
                                                 effectiveTime,
                                                 methodName);
        }
        else if (isOwnAnchor)
        {
            /*
             * Set the anchorGUID
             */
            builder.setAnchors(userId,
                               null,
                               metadataElementTypeName,
                               this.getDomainName(metadataElementTypeName),
                               anchorScopeGUIDs,
                               builder.getInitialGovernanceZones(),
                               methodName);
        }

        /*
         * This creates the new bean and all the elements anchored to it
         */
        String metadataElementGUID = this.createBeanFromTemplate(userId,
                                                                 externalSourceGUID,
                                                                 externalSourceName,
                                                                 templateGUID,
                                                                 templateGUIDParameterName,
                                                                 metadataElementTypeGUID,
                                                                 metadataElementTypeName,
                                                                 null,
                                                                 null,
                                                                 builder,
                                                                 deepCopy,
                                                                 templateSubstitute,
                                                                 allowRetrieve,
                                                                 placeholderPropertyValues,
                                                                 methodName);

        /*
         * This is where we add the parent relationship.  However, due to the "allowRetrieve" flag,
         * it is possible that the entity GUID returned is for an entity that has been around for a while,
         * and already has the parent attached.  So the code below checks that the parent is not already there.
         */
        if (metadataElementGUID != null)
        {
            final String metadataElementGUIDParameterName = "metadataElementGUID";

            EntityDetail entityDetail = this.getEntityFromRepository(userId,
                                                                     metadataElementGUID,
                                                                     metadataElementGUIDParameterName,
                                                                     metadataElementTypeName,
                                                                     null,
                                                                     null,
                                                                     forLineage,
                                                                     forDuplicateProcessing,
                                                                     null,
                                                                     effectiveTime,
                                                                     false,
                                                                     methodName);

            List<Relationship> existingRelationships = null;

            if (parentGUID != null)
            {
                if (allowRetrieve)
                {
                    int attachmentEnd = 2;
                    if (parentAtEnd1)
                    {
                        attachmentEnd = 1;
                    }

                    existingRelationships = repositoryHandler.getRelationshipsBetweenEntities(userId,
                                                                                              entityDetail,
                                                                                              metadataElementTypeName,
                                                                                              parentGUID,
                                                                                              parentRelationshipTypeGUID,
                                                                                              parentRelationshipTypeName,
                                                                                              attachmentEnd,
                                                                                              null,
                                                                                              null,
                                                                                              org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder.CREATION_DATE_RECENT,
                                                                                              null,
                                                                                              false,
                                                                                              false,
                                                                                              effectiveFrom,
                                                                                              effectiveTo,
                                                                                              true,
                                                                                              methodName);
                }
            }

            if ((existingRelationships == null) || (existingRelationships.isEmpty()))
            {
                /*
                 * This is the first time through - use the caller's values
                 */
                createParentRelationships(userId,
                                          externalSourceGUID,
                                          externalSourceName,
                                          metadataElementGUID,
                                          parentGUID,
                                          parentRelationshipTypeGUID,
                                          parentRelationshipProperties,
                                          parentAtEnd1,
                                          methodName);
            }
        }

        return metadataElementGUID;
    }


    /**
     * Update the properties of a specific metadata element.  The properties must match the type definition associated with the
     * metadata element when it was created.  However, it is possible to update a few properties or replace all them by
     * the value used in the isMergeUpdate flag.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param isMergeUpdate flag to indicate whether to completely replace the existing properties with the new properties, or just update
     *                          the individual properties specified on the request.
     * @param forLineage the retrieved elements are for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param properties new properties for the metadata element
     * @param effectiveTime only return an element if it is effective at this time. Null means anytime. Use "new Date()" for now.
     * @param methodName calling method
     *
     * @return boolean - true if an update occurred
     * @throws InvalidParameterException either the unique identifier or the properties are invalid in some way
     * @throws UserNotAuthorizedException the governance action service is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public boolean updateMetadataElementInStore(String            userId,
                                                String            externalSourceGUID,
                                                String            externalSourceName,
                                                String            metadataElementGUID,
                                                boolean           isMergeUpdate,
                                                boolean           forLineage,
                                                boolean           forDuplicateProcessing,
                                                ElementProperties properties,
                                                Date              effectiveTime,
                                                String            methodName) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        MetadataElementBuilder builder = new MetadataElementBuilder(getElementPropertiesAsOMRSMap(properties),
                                                                    repositoryHelper,
                                                                    serviceName,
                                                                    serverName);

        return this.updateBeanInRepository(userId,
                                           externalSourceGUID,
                                           externalSourceName,
                                           metadataElementGUID,
                                           guidParameterName,
                                           OpenMetadataType.OPEN_METADATA_ROOT.typeGUID,
                                           OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                           forLineage,
                                           forDuplicateProcessing,
                                           builder.getInstanceProperties(methodName),
                                           isMergeUpdate,
                                           effectiveTime,
                                           methodName);
    }


    /**
     * Change the unique identifier of a metadata element.  This is used if two different elements are discovered to
     * have the same unique identifier.  The request is routed to the repository that is the home of the element.
     *
     * @param userId caller's userId
     * @param metadataElementGUID current unique identifier of the metadata element
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param newMetadataElementGUID new unique identifier for the metadata element
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException either of the unique identifiers is invalid in some way
     * @throws UserNotAuthorizedException the user is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void reIdentifyMetadataElementInStore(String  userId,
                                                 String  metadataElementGUID,
                                                 boolean forLineage,
                                                 boolean forDuplicateProcessing,
                                                 String  newMetadataElementGUID,
                                                 Date    effectiveTime,
                                                 String  methodName) throws InvalidParameterException,
                                                                            UserNotAuthorizedException,
                                                                            PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        this.reIdentifyBeanInRepository(userId,
                                        metadataElementGUID,
                                        guidParameterName,
                                        OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                        forLineage,
                                        forDuplicateProcessing,
                                        newMetadataElementGUID,
                                        effectiveTime,
                                        methodName);
    }


    /**
     * Change the type of a metadata element.  Typically, this action is taken to move an element's type to either a
     * supertype (so the subtype can be deleted) or a new subtype (so additional properties can be added).  The request
     * is routed to the repository that is the home of the element.
     *
     * @param userId caller's userId
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param newTypeName name of the new type for the metadata element
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier or the new type name is invalid in some way
     * @throws UserNotAuthorizedException the user is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void reTypeMetadataElementInStore(String  userId,
                                             String  metadataElementGUID,
                                             boolean forLineage,
                                             boolean forDuplicateProcessing,
                                             String  newTypeName,
                                             Date    effectiveTime,
                                             String  methodName) throws InvalidParameterException,
                                                                        UserNotAuthorizedException,
                                                                        PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        this.reTypeBeanInRepository(userId,
                                    metadataElementGUID,
                                    guidParameterName,
                                    OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                    forLineage,
                                    forDuplicateProcessing,
                                    newTypeName,
                                    effectiveTime,
                                    methodName);
    }


    /**
     * Change the home repository of a metadata element.  This action is taken, for example, if the original home
     * repository becomes permanently unavailable, or if the user community updating this element moves to working
     * from a different repository in the open metadata repository cohort.
     *
     * @param userId caller's userId
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param newHomeMetadataCollectionId unique identifier for the new home metadata collection/repository
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier or the new home identifier is invalid in some way
     * @throws UserNotAuthorizedException the user is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void reHomeMetadataElementInStore(String  userId,
                                             String  metadataElementGUID,
                                             boolean forLineage,
                                             boolean forDuplicateProcessing,
                                             String  newHomeMetadataCollectionId,
                                             String  newHomeMetadataCollectionName,
                                             Date    effectiveTime,
                                             String  methodName) throws InvalidParameterException,
                                                                        UserNotAuthorizedException,
                                                                        PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        this.reHomeBeanInRepository(userId,
                                    metadataElementGUID,
                                    guidParameterName,
                                    OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                    forLineage,
                                    forDuplicateProcessing,
                                    newHomeMetadataCollectionId,
                                    newHomeMetadataCollectionName,
                                    effectiveTime,
                                    methodName);
    }


    /**
     * Change the unique identifier of a relationship.  This is used if two different relationships are discovered to
     * have the same unique identifier.  The request is routed to the repository that is the home of the relationship.
     *
     * @param userId caller's userId
     * @param relationshipGUID current unique identifier of the relationship
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param newRelationshipGUID new unique identifier for the relationship
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException either of the unique identifiers is invalid in some way
     * @throws UserNotAuthorizedException the user is not authorized to update this relationship
     * @throws PropertyServerException a problem with the metadata store
     */
    public void reIdentifyRelationshipInStore(String  userId,
                                              String  relationshipGUID,
                                              boolean forLineage,
                                              boolean forDuplicateProcessing,
                                              String  newRelationshipGUID,
                                              Date    effectiveTime,
                                              String  methodName) throws InvalidParameterException,
                                                                         UserNotAuthorizedException,
                                                                         PropertyServerException
    {
        final String guidParameterName = "relationshipGUID";

        this.reIdentifyRelationshipInRepository(userId,
                                                relationshipGUID,
                                                guidParameterName,
                                                null,
                                                forLineage,
                                                forDuplicateProcessing,
                                                newRelationshipGUID,
                                                effectiveTime,
                                                methodName);
    }


    /**
     * Change the type of a relationship.  Typically, this action is taken to move a relationship's type to either a
     * supertype (so the subtype can be deleted) or a new subtype (so additional properties can be added).  The request
     * is routed to the repository that is the home of the relationship.
     *
     * @param userId caller's userId
     * @param relationshipGUID unique identifier of the relationship to update
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param newTypeName name of the new type for the relationship
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier or the new type name is invalid in some way
     * @throws UserNotAuthorizedException the user is not authorized to update this relationship
     * @throws PropertyServerException a problem with the metadata store
     */
    public void reTypeRelationshipInStore(String  userId,
                                          String  relationshipGUID,
                                          boolean forLineage,
                                          boolean forDuplicateProcessing,
                                          String  newTypeName,
                                          Date    effectiveTime,
                                          String  methodName) throws InvalidParameterException,
                                                                     UserNotAuthorizedException,
                                                                     PropertyServerException
    {
        final String guidParameterName = "relationshipGUID";

        this.reTypeRelationshipInRepository(userId,
                                            relationshipGUID,
                                            guidParameterName,
                                            null,
                                            forLineage,
                                            forDuplicateProcessing,
                                            newTypeName,
                                            effectiveTime,
                                            methodName);
    }


    /**
     * Change the home repository of a relationship.  This action is taken, for example, if the original home
     * repository becomes permanently unavailable, or if the user community updating this relationship moves to
     * working from a different repository in the open metadata repository cohort.
     *
     * @param userId caller's userId
     * @param relationshipGUID unique identifier of the relationship to update
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param newHomeMetadataCollectionId unique identifier for the new home metadata collection/repository
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier or the new home identifier is invalid in some way
     * @throws UserNotAuthorizedException the user is not authorized to update this relationship
     * @throws PropertyServerException a problem with the metadata store
     */
    public void reHomeRelationshipInStore(String  userId,
                                          String  relationshipGUID,
                                          boolean forLineage,
                                          boolean forDuplicateProcessing,
                                          String  newHomeMetadataCollectionId,
                                          String  newHomeMetadataCollectionName,
                                          Date    effectiveTime,
                                          String  methodName) throws InvalidParameterException,
                                                                     UserNotAuthorizedException,
                                                                     PropertyServerException
    {
        final String guidParameterName = "relationshipGUID";

        this.reHomeRelationshipInRepository(userId,
                                            relationshipGUID,
                                            guidParameterName,
                                            null,
                                            forLineage,
                                            forDuplicateProcessing,
                                            newHomeMetadataCollectionId,
                                            newHomeMetadataCollectionName,
                                            effectiveTime,
                                            methodName);
    }



    /**
     * Update the zone membership to increase its visibility.  The publishZones are defined in the caller's account in the user directory and replace the element's current zones; an empty list removes all zones.  The request fails with UserNotAuthorizedException if the account does not define publishZones.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the governance action service is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void publishMetadataElement(String        userId,
                                       String        externalSourceGUID,
                                       String        externalSourceName,
                                       String        metadataElementGUID,
                                       boolean       forLineage,
                                       boolean       forDuplicateProcessing,
                                       Date          effectiveTime,
                                       String        methodName) throws InvalidParameterException,
                                                                        UserNotAuthorizedException,
                                                                        PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        super.publishElement(userId,
                             externalSourceGUID,
                             externalSourceName,
                             metadataElementGUID,
                             guidParameterName,
                             OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                             forLineage,
                             forDuplicateProcessing,
                             effectiveTime,
                             methodName);
    }


    /**
     * Update the zone membership to reduce its visibility.  The defaultZones are defined in the caller's account in the user directory and replace the element's current zones; an empty list removes all zones.  The request fails with UserNotAuthorizedException if the account does not define defaultZones.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the governance action service is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void withdrawMetadataElement(String        userId,
                                        String        externalSourceGUID,
                                        String        externalSourceName,
                                        String        metadataElementGUID,
                                        boolean       forLineage,
                                        boolean       forDuplicateProcessing,
                                        Date          effectiveTime,
                                        String        methodName) throws InvalidParameterException,
                                                                         UserNotAuthorizedException,
                                                                         PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        super.withdrawElement(userId,
                              externalSourceGUID,
                              externalSourceName,
                              metadataElementGUID,
                              guidParameterName,
                              OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                              forLineage,
                              forDuplicateProcessing,
                              effectiveTime,
                              methodName);
    }


    /**
     * Undo the last update to a metadata element, restoring its previous version.  Undo works on the one element.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param metadataElementGUID unique identifier of the metadata element to undo
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier is invalid in some way, or the element has no previous version
     * @throws UserNotAuthorizedException the user is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void undoMetadataElementUpdate(String  userId,
                                          String  externalSourceGUID,
                                          String  externalSourceName,
                                          String  metadataElementGUID,
                                          boolean forLineage,
                                          boolean forDuplicateProcessing,
                                          Date    effectiveTime,
                                          String  methodName) throws InvalidParameterException,
                                                                     UserNotAuthorizedException,
                                                                     PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        EntityDetail originalEntity = repositoryHandler.getEntityByGUID(userId,
                                                                        metadataElementGUID,
                                                                        guidParameterName,
                                                                        OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                        forLineage,
                                                                        forDuplicateProcessing,
                                                                        effectiveTime,
                                                                        methodName);

        super.undoBeanUpdateInRepository(userId,
                                         externalSourceGUID,
                                         externalSourceName,
                                         originalEntity,
                                         guidParameterName,
                                         OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                         forLineage,
                                         forDuplicateProcessing,
                                         effectiveTime,
                                         methodName);
    }


    /**
     * Reverse the delete or archive that removed a metadata element.  Everything the same delete or archive
     * changed is restored with it - see OpenMetadataAPIGenericHandler.restoreBeanInRepository.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param metadataElementGUID unique identifier of the deleted or archived metadata element
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param methodName calling method
     *
     * @throws InvalidParameterException the element is unknown, or is neither deleted nor archived
     * @throws UserNotAuthorizedException the user is not authorized to restore this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void restoreMetadataElementInStore(String  userId,
                                              String  externalSourceGUID,
                                              String  externalSourceName,
                                              String  metadataElementGUID,
                                              boolean forDuplicateProcessing,
                                              String  methodName) throws InvalidParameterException,
                                                                         UserNotAuthorizedException,
                                                                         PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";

        super.restoreBeanInRepository(userId,
                                      externalSourceGUID,
                                      externalSourceName,
                                      metadataElementGUID,
                                      guidParameterName,
                                      forDuplicateProcessing,
                                      methodName);
    }


    /**
     * Undo the last update to a relationship, restoring its previous properties.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this relationship
     * @param externalSourceName      unique name of the software capability that owns this relationship
     * @param relationshipGUID unique identifier of the relationship to undo
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier is invalid in some way
     * @throws UserNotAuthorizedException the user is not authorized to update this relationship
     * @throws PropertyServerException a problem with the metadata store, including a relationship with no previous version
     */
    public void undoRelationshipUpdate(String  userId,
                                       String  externalSourceGUID,
                                       String  externalSourceName,
                                       String  relationshipGUID,
                                       boolean forLineage,
                                       boolean forDuplicateProcessing,
                                       Date    effectiveTime,
                                       String  methodName) throws InvalidParameterException,
                                                                  UserNotAuthorizedException,
                                                                  PropertyServerException
    {
        final String guidParameterName = "relationshipGUID";

        super.undoRelationshipUpdateInRepository(userId,
                                                 externalSourceGUID,
                                                 externalSourceName,
                                                 relationshipGUID,
                                                 guidParameterName,
                                                 forLineage,
                                                 forDuplicateProcessing,
                                                 effectiveTime,
                                                 methodName);
    }


    /**
     * Restore a soft-deleted relationship.  Both its ends must be active.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this relationship
     * @param externalSourceName      unique name of the software capability that owns this relationship
     * @param relationshipGUID unique identifier of the deleted relationship
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param methodName calling method
     *
     * @throws InvalidParameterException the relationship is unknown, is not deleted, or an end is not active
     * @throws UserNotAuthorizedException the user is not authorized to restore this relationship
     * @throws PropertyServerException a problem with the metadata store
     */
    public void restoreRelationshipInStore(String  userId,
                                           String  externalSourceGUID,
                                           String  externalSourceName,
                                           String  relationshipGUID,
                                           boolean forDuplicateProcessing,
                                           String  methodName) throws InvalidParameterException,
                                                                      UserNotAuthorizedException,
                                                                      PropertyServerException
    {
        final String guidParameterName = "relationshipGUID";

        super.restoreRelationshipInRepository(userId,
                                              externalSourceGUID,
                                              externalSourceName,
                                              relationshipGUID,
                                              guidParameterName,
                                              forDuplicateProcessing,
                                              methodName);
    }


    /**
     * Update the effectivity dates control the visibility of the element through specific APIs.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveFrom the date when this element is active - null for active now
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the governance action service is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void updateMetadataElementEffectivityInStore(String        userId,
                                                        String        externalSourceGUID,
                                                        String        externalSourceName,
                                                        String        metadataElementGUID,
                                                        boolean       forLineage,
                                                        boolean       forDuplicateProcessing,
                                                        Date          effectiveFrom,
                                                        Date          effectiveTo,
                                                        Date          effectiveTime,
                                                        String        methodName) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        super.updateBeanEffectivityDates(userId,
                                         externalSourceGUID,
                                         externalSourceName,
                                         metadataElementGUID,
                                         guidParameterName,
                                         OpenMetadataType.OPEN_METADATA_ROOT.typeGUID,
                                         OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                         forLineage,
                                         forDuplicateProcessing,
                                         effectiveFrom,
                                         effectiveTo,
                                         effectiveTime,
                                         methodName);
    }


    /**
     * Delete a specific metadata element.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param cascadedDelete     boolean indicating whether the delete request can cascade to dependent elements
     * @param strictDelete should the request fail if the user is not permitted to delete all of the elements that it covers?
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier is null or invalid in some way
     * @throws UserNotAuthorizedException the governance action service is not authorized to delete this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public  void deleteMetadataElementInStore(String       userId,
                                              String       externalSourceGUID,
                                              String       externalSourceName,
                                              String       metadataElementGUID,
                                              boolean      cascadedDelete,
                                              boolean      strictDelete,
                                              boolean      forLineage,
                                              boolean      forDuplicateProcessing,
                                              Date         effectiveTime,
                                              String       methodName) throws InvalidParameterException,
                                                                              UserNotAuthorizedException,
                                                                              PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        super.deleteBeanInRepository(userId,
                                     externalSourceGUID,
                                     externalSourceName,
                                     metadataElementGUID,
                                     guidParameterName,
                                     OpenMetadataType.OPEN_METADATA_ROOT.typeGUID,
                                     OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                     cascadedDelete,
                                     strictDelete,
                                     null,
                                     null,
                                     forLineage,
                                     forDuplicateProcessing,
                                     effectiveTime,
                                     methodName);
    }


    /**
     * Permanently remove a specific metadata element.  This is only possible on an element that has already been
     * soft-deleted - see OpenMetadataAPIGenericHandler.purgeBeanInRepository() for details.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param metadataElementGUID unique identifier of the metadata element to purge
     * @param cascadedDelete purge the elements anchored to this one as well
     * @param strictDelete should the request fail if the user is not permitted to delete all of the elements that it covers?
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier is null or invalid in some way
     * @throws UserNotAuthorizedException the governance action service is not authorized to purge this element
     * @throws PropertyServerException a problem with the metadata store, or the element has not already been deleted
     */
    public  void purgeMetadataElementInStore(String       userId,
                                             String       externalSourceGUID,
                                             String       externalSourceName,
                                             String       metadataElementGUID,
                                             boolean      cascadedDelete,
                                             boolean      strictDelete,
                                             boolean      forLineage,
                                             boolean      forDuplicateProcessing,
                                             Date         effectiveTime,
                                             String       methodName) throws InvalidParameterException,
                                                                             UserNotAuthorizedException,
                                                                             PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        super.purgeBeanInRepository(userId,
                                    externalSourceGUID,
                                    externalSourceName,
                                    metadataElementGUID,
                                    guidParameterName,
                                    OpenMetadataType.OPEN_METADATA_ROOT.typeGUID,
                                    OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                    cascadedDelete,
                                    strictDelete,
                                    forLineage,
                                    forDuplicateProcessing,
                                    effectiveTime,
                                    methodName);
    }


    /**
     * Determine whether a metadata element has any relationships attached to it that are a subtype of
     * LineageRelationship.  Used to decide, for the LOOK_FOR_LINEAGE delete method, whether a delete request
     * should be routed to archiveMetadataElementInStore() (if lineage relationships are present, so the element
     * needs to remain available for lineage queries) or deleteMetadataElementInStore() (otherwise).
     *
     * @param userId caller's userId
     * @param metadataElementGUID unique identifier of the metadata element to check
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return true if at least one relationship that is a LineageRelationship (or subtype) is attached to the element
     *
     * @throws InvalidParameterException the unique identifier is null or invalid in some way
     * @throws UserNotAuthorizedException the governance action service is not authorized to retrieve information about this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public boolean hasLineageRelationships(String  userId,
                                           String  metadataElementGUID,
                                           boolean forLineage,
                                           boolean forDuplicateProcessing,
                                           Date    effectiveTime,
                                           String  methodName) throws InvalidParameterException,
                                                                      UserNotAuthorizedException,
                                                                      PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        List<Relationship> lineageRelationships = repositoryHandler.getRelationshipsByType(userId,
                                                                                            metadataElementGUID,
                                                                                            OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                                            OpenMetadataType.LINEAGE_RELATIONSHIP.typeGUID,
                                                                                            OpenMetadataType.LINEAGE_RELATIONSHIP.typeName,
                                                                                            0,
                                                                                            null,
                                                                                            null,
                                                                                            null,
                                                                                            null,
                                                                                            forLineage,
                                                                                            forDuplicateProcessing,
                                                                                            0,
                                                                                            invalidParameterHandler.getMaxPagingSize(),
                                                                                            effectiveTime,
                                                                                            methodName);

        return (lineageRelationships != null) && (! lineageRelationships.isEmpty());
    }


    /**
     * Archive a specific metadata element.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param archiveProperties description of the archiving process
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier is null or invalid in some way
     * @throws UserNotAuthorizedException the governance action service is not authorized to archive this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public  void archiveMetadataElementInStore(String           userId,
                                              String            externalSourceGUID,
                                              String            externalSourceName,
                                              String            metadataElementGUID,
                                              DeleteOptions     archiveProperties,
                                              boolean           forLineage,
                                              boolean           forDuplicateProcessing,
                                              Date              effectiveTime,
                                              String            methodName) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);

        ReferenceableBuilder builder = new ReferenceableBuilder(repositoryHelper, serviceName, serverName);

        if (archiveProperties != null)
        {
            super.archiveBeanInRepository(userId,
                                          externalSourceGUID,
                                          externalSourceName,
                                          metadataElementGUID,
                                          guidParameterName,
                                          OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                          builder.getMementoProperties(archiveProperties.getArchiveDate(),
                                                                       userId,
                                                                       archiveProperties.getArchiveProcess(),
                                                                       archiveProperties.getArchiveProperties(),
                                                                       methodName),
                                          archiveProperties.getCascadedDelete(),
                                          archiveProperties.getStrictDelete(),
                                          forLineage,
                                          forDuplicateProcessing,
                                          effectiveTime,
                                          methodName);
        }
        else
        {
            super.archiveBeanInRepository(userId,
                                          externalSourceGUID,
                                          externalSourceName,
                                          metadataElementGUID,
                                          guidParameterName,
                                          OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                          builder.getMementoProperties(null,
                                                                       userId,
                                                                       null,
                                                                       null,
                                                                       methodName),
                                          false,
                                          false,
                                          forLineage,
                                          forDuplicateProcessing,
                                          effectiveTime,
                                          methodName);
        }
    }


    /**
     * Add a new classification to the metadata element.  Note that only one classification with the same name can be attached to
     * a metadata element.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param classificationName name of the classification to add (if the classification is already present then use reclassify)
     * @param properties properties to store in the new classification.  These must conform to the valid properties associated with the
     *                   classification name
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier or classification name is null or invalid in some way; properties do not match the
     *                                   valid properties associated with the classification's type definition
     * @throws UserNotAuthorizedException the governance action service is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void classifyMetadataElementInStore(String               userId,
                                               String               externalSourceGUID,
                                               String               externalSourceName,
                                               String               metadataElementGUID,
                                               String               classificationName,
                                               boolean              forLineage,
                                               boolean              forDuplicateProcessing,
                                               NewElementProperties properties,
                                               Date                 effectiveTime,
                                               String               methodName) throws InvalidParameterException,
                                                                                       UserNotAuthorizedException,
                                                                                       PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";
        final String classificationParameterName = "classificationName";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);
        invalidParameterHandler.validateName(classificationName, classificationParameterName, methodName);

        String classificationTypeGUID = invalidParameterHandler.validateTypeName(classificationName,
                                                                                 null,
                                                                                 serviceName,
                                                                                 methodName,
                                                                                 repositoryHelper);

        if (properties != null)
        {
            MetadataElementBuilder builder = new MetadataElementBuilder(repositoryHelper, serviceName, serverName);

            InstanceProperties classificationProperties = builder.getInstanceProperties(this.getElementPropertiesAsOMRSMap(properties),
                                                                                        properties.getEffectiveFrom(),
                                                                                        properties.getEffectiveTo());

            this.setClassificationInRepository(userId,
                                               externalSourceGUID,
                                               externalSourceName,
                                               metadataElementGUID,
                                               guidParameterName,
                                               OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                               classificationTypeGUID,
                                               classificationName,
                                               classificationProperties,
                                               false,
                                               forLineage,
                                               forDuplicateProcessing,
                                               effectiveTime,
                                               methodName);
        }
        else
        {
            this.setClassificationInRepository(userId,
                                               externalSourceGUID,
                                               externalSourceName,
                                               metadataElementGUID,
                                               guidParameterName,
                                               OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                               classificationTypeGUID,
                                               classificationName,
                                               null,
                                               false,
                                               forLineage,
                                               forDuplicateProcessing,
                                               effectiveTime,
                                               methodName);
        }
    }


    /**
     * Update the properties of a classification that is currently attached to a specific metadata element.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param classificationName unique name of the classification to update
     * @param isMergeUpdate flag to indicate whether to completely replace the existing properties with the new properties, or just update
     *                          the individual properties specified on the request.
     * @param properties new properties for the classification
     * @param forLineage the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier or classification name is null or invalid in some way; properties do not match the
     *                                   valid properties associated with the classification's type definition
     * @throws UserNotAuthorizedException the governance action service is not authorized to update this element/classification
     * @throws PropertyServerException a problem with the metadata store
     */
    public  void reclassifyMetadataElementInStore(String            userId,
                                                  String            externalSourceGUID,
                                                  String            externalSourceName,
                                                  String            metadataElementGUID,
                                                  String            classificationName,
                                                  boolean           isMergeUpdate,
                                                  boolean           forLineage,
                                                  boolean           forDuplicateProcessing,
                                                  ElementProperties properties,
                                                  Date              effectiveTime,
                                                  String            methodName) throws InvalidParameterException,
                                                                                       UserNotAuthorizedException,
                                                                                       PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";
        final String classificationParameterName = "classificationName";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);
        invalidParameterHandler.validateName(classificationName, classificationParameterName, methodName);

        String classificationTypeGUID = invalidParameterHandler.validateTypeName(classificationName,
                                                                                 null,
                                                                                 serviceName,
                                                                                 methodName,
                                                                                 repositoryHelper);

        MetadataElementBuilder builder = new MetadataElementBuilder(repositoryHelper, serviceName, serverName);

        InstanceProperties classificationProperties = builder.getInstanceProperties(this.getElementPropertiesAsOMRSMap(properties),
                                                                                    null,
                                                                                    null);

        this.setClassificationInRepository(userId,
                                           externalSourceGUID,
                                           externalSourceName,
                                           metadataElementGUID,
                                           guidParameterName,
                                           OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                           classificationTypeGUID,
                                           classificationName,
                                           classificationProperties,
                                           isMergeUpdate,
                                           forLineage,
                                           forDuplicateProcessing,
                                           effectiveTime,
                                           methodName);
    }


    /**
     * Update the effectivity dates of a specific classification attached to a metadata element.
     * The effectivity dates control the visibility of the classification through specific APIs.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param classificationName unique name of the classification to update
     * @param forLineage the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveFrom the date when this element is active - null for active now
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the governance action service is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public void updateClassificationStatusInStore(String       userId,
                                                  String       externalSourceGUID,
                                                  String       externalSourceName,
                                                  String       metadataElementGUID,
                                                  String       classificationName,
                                                  boolean      forLineage,
                                                  boolean      forDuplicateProcessing,
                                                  Date         effectiveFrom,
                                                  Date         effectiveTo,
                                                  Date         effectiveTime,
                                                  String       methodName) throws InvalidParameterException,
                                                                                  UserNotAuthorizedException,
                                                                                  PropertyServerException
    {
        final String guidParameterName = "metadataElementGUID";
        final String classificationParameterName = "classificationName";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, guidParameterName, methodName);
        invalidParameterHandler.validateName(classificationName, classificationParameterName, methodName);

        String classificationTypeGUID = invalidParameterHandler.validateTypeName(classificationName,
                                                                                 null,
                                                                                 serviceName,
                                                                                 methodName,
                                                                                 repositoryHelper);

        super.updateClassificationEffectivityDates(userId,
                                                   externalSourceGUID,
                                                   externalSourceName,
                                                   metadataElementGUID,
                                                   guidParameterName,
                                                   OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                   classificationTypeGUID,
                                                   classificationName,
                                                   forLineage,
                                                   forDuplicateProcessing,
                                                   effectiveFrom,
                                                   effectiveTo,
                                                   effectiveTime,
                                                   methodName);
    }


    /**
     * Remove the named classification from a specific metadata element.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param metadataElementGUID unique identifier of the metadata element to update
     * @param metadataElementGUIDParameterName name of parameter for GUID
     * @param metadataElementTypeName type of the metadata element
     * @param classificationName unique name of the classification to remove
     * @param forLineage the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier or classification name is null or invalid in some way
     * @throws UserNotAuthorizedException the governance action service is not authorized to remove this classification
     * @throws PropertyServerException a problem with the metadata store
     */
    public  void declassifyMetadataElementInStore(String       userId,
                                                  String       externalSourceGUID,
                                                  String       externalSourceName,
                                                  String       metadataElementGUID,
                                                  String       metadataElementGUIDParameterName,
                                                  String       metadataElementTypeName,
                                                  String       classificationName,
                                                  boolean      forLineage,
                                                  boolean      forDuplicateProcessing,
                                                  Date         effectiveTime,
                                                  String       methodName) throws InvalidParameterException,
                                                                                  UserNotAuthorizedException,
                                                                                  PropertyServerException
    {
        final String classificationParameterName = "classificationName";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(metadataElementGUID, metadataElementGUIDParameterName, methodName);
        invalidParameterHandler.validateName(classificationName, classificationParameterName, methodName);

        String classificationTypeGUID = invalidParameterHandler.validateTypeName(classificationName,
                                                                                 null,
                                                                                 serviceName,
                                                                                 methodName,
                                                                                 repositoryHelper);
        super.removeClassificationFromRepository(userId,
                                                 externalSourceGUID,
                                                 externalSourceName,
                                                 metadataElementGUID,
                                                 metadataElementGUIDParameterName,
                                                 metadataElementTypeName,
                                                 classificationTypeGUID,
                                                 classificationName,
                                                 forLineage,
                                                 forDuplicateProcessing,
                                                 effectiveTime,
                                                 methodName);
    }



    /**
     * Create a relationship between two metadata elements.  It is important to put the right element at each end of the relationship
     * according to the type definition since this will affect how the relationship is interpreted.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param relationshipTypeName name of the type of relationship to create.  This will determine the types of metadata elements that can be
     *                             related and the properties that can be associated with this relationship.
     * @param metadataElement1GUID unique identifier of the metadata element at end 1 of the relationship
     * @param metadataElement2GUID unique identifier of the metadata element at end 2 of the relationship
     * @param makeAnchor should metadata element 2 become anchored to metadata element 1?
     * @param anchorScopeGUIDs if makeAnchor=true then use this value in anchorScopeGUIDs
     * @param forLineage the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param properties the properties of the relationship
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return unique identifier of the new relationship
     *
     * @throws InvalidParameterException the unique identifier's of the metadata elements are null or invalid in some way; the properties are
     *                                    not valid for this type of relationship
     * @throws UserNotAuthorizedException the governance action service is not authorized to create this type of relationship
     * @throws PropertyServerException a problem with the metadata store
     */
    public String createRelatedElementsInStore(String               userId,
                                               String               externalSourceGUID,
                                               String               externalSourceName,
                                               String               relationshipTypeName,
                                               String               metadataElement1GUID,
                                               String               metadataElement2GUID,
                                               boolean              makeAnchor,
                                               List<String>         anchorScopeGUIDs,
                                               boolean              forLineage,
                                               boolean              forDuplicateProcessing,
                                               NewElementProperties properties,
                                               Date                 effectiveTime,
                                               String               methodName) throws InvalidParameterException,
                                                                                       UserNotAuthorizedException,
                                                                                       PropertyServerException
    {
        final String elementTypeParameterName = "relationshipTypeName";
        final String end1ParameterName = "metadataElement1GUID";
        final String end2ParameterName = "metadataElement2GUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(relationshipTypeName, elementTypeParameterName, methodName);
        invalidParameterHandler.validateGUID(metadataElement1GUID, end1ParameterName, methodName);
        invalidParameterHandler.validateGUID(metadataElement2GUID, end2ParameterName, methodName);

        String relationshipTypeGUID = invalidParameterHandler.validateTypeName(relationshipTypeName,
                                                                               null,
                                                                               serviceName,
                                                                               methodName,
                                                                               repositoryHelper);

        if (makeAnchor)
        {
            /*
             * This is checked before the relationship is created so that a refused request leaves nothing behind.
             */
            super.validateAddToAnchorRequest(userId,
                                             metadataElement1GUID,
                                             end1ParameterName,
                                             metadataElement2GUID,
                                             end2ParameterName,
                                             relationshipTypeName,
                                             forLineage,
                                             forDuplicateProcessing,
                                             effectiveTime,
                                             methodName);
        }

        String relationshipGUID;
        if (properties != null)
        {
            MetadataElementBuilder builder = new MetadataElementBuilder(repositoryHelper, serviceName, serverName);

            InstanceProperties relationshipProperties = builder.getInstanceProperties(this.getElementPropertiesAsOMRSMap(properties),
                                                                                      properties.getEffectiveFrom(),
                                                                                      properties.getEffectiveTo());
            relationshipGUID = super.linkElementToElement(userId,
                                                          externalSourceGUID,
                                                          externalSourceName,
                                                          metadataElement1GUID,
                                                          end1ParameterName,
                                                          OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                          metadataElement2GUID,
                                                          end2ParameterName,
                                                          OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                          forLineage,
                                                          forDuplicateProcessing,
                                                          relationshipTypeGUID,
                                                          relationshipTypeName,
                                                          relationshipProperties,
                                                          properties.getEffectiveFrom(),
                                                          properties.getEffectiveTo(),
                                                          effectiveTime,
                                                          methodName);
        }
        else
        {
            relationshipGUID = super.linkElementToElement(userId,
                                                          externalSourceGUID,
                                                          externalSourceName,
                                                          metadataElement1GUID,
                                                          end1ParameterName,
                                                          OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                          metadataElement2GUID,
                                                          end2ParameterName,
                                                          OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                          forLineage,
                                                          forDuplicateProcessing,
                                                          relationshipTypeGUID,
                                                          relationshipTypeName,
                                                          null,
                                                          null,
                                                          null,
                                                          effectiveTime,
                                                          methodName);
        }

        if (makeAnchor)
        {
            EntityDetail parent = super.getEntityFromRepository(userId,
                                                                metadataElement1GUID,
                                                                end1ParameterName,
                                                                OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                null,
                                                                null,
                                                                forLineage,
                                                                forDuplicateProcessing,
                                                                null,
                                                                effectiveTime,
                                                                false,
                                                                methodName);

            EntityDetail child = super.getEntityFromRepository(userId,
                                                                metadataElement2GUID,
                                                                end2ParameterName,
                                                                OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                null,
                                                                null,
                                                                forLineage,
                                                                forDuplicateProcessing,
                                                                null,
                                                                effectiveTime,
                                                                false,
                                                                methodName);

            if ((parent != null) && (child != null))
            {
                super.addAnchorsClassification(userId,
                                               child,
                                               end2ParameterName,
                                               parent.getGUID(),
                                               parent.getType().getTypeDefName(),
                                               this.getDomainName(parent),
                                               anchorScopeGUIDs,
                                               forLineage,
                                               forDuplicateProcessing,
                                               effectiveTime,
                                               methodName);
            }
        }

        return relationshipGUID;
    }


    /**
     * Convert an element properties object into a map.
     *
     * @param properties packed properties
     * @return properties stored in Java map
     * @throws InvalidParameterException the properties are invalid in some way
     */
    public Map<String, InstancePropertyValue> getElementPropertiesAsOMRSMap(ElementProperties    properties) throws InvalidParameterException
    {
        if (properties != null)
        {
            Map<String, PropertyValue>         propertyValues = properties.getPropertyValueMap();
            Map<String, InstancePropertyValue> resultingMap   = new HashMap<>();

            if (propertyValues != null)
            {
                for (String mapPropertyName : propertyValues.keySet())
                {
                    PropertyValue         actualPropertyValue = properties.getPropertyValue(mapPropertyName);
                    InstancePropertyValue instancePropertyValue = this.getInstancePropertyValue(actualPropertyValue);

                    resultingMap.put(mapPropertyName, instancePropertyValue);
                }
            }

            return resultingMap;
        }

        return null;
    }


    /**
     * Update the properties associated with a relationship.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param relationshipGUID unique identifier of the relationship to update
     * @param isMergeUpdate flag to indicate whether to completely replace the existing properties with the new properties, or just update
     *                          the individual properties specified on the request.
     * @param properties new properties for the relationship
     * @param forLineage return elements marked with the Memento classification?
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime optional date for effective time of the query.  Null means any effective time
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier of the relationship is null or invalid in some way; the properties are
     *                                    not valid for this type of relationship
     * @throws UserNotAuthorizedException the governance action service is not authorized to update this relationship
     * @throws PropertyServerException a problem with the metadata store
     */
    public void updateRelatedElementsInStore(String            userId,
                                             String            externalSourceGUID,
                                             String            externalSourceName,
                                             String            relationshipGUID,
                                             boolean           isMergeUpdate,
                                             boolean           forLineage,
                                             boolean           forDuplicateProcessing,
                                             ElementProperties properties,
                                             Date              effectiveTime,
                                             String            methodName) throws InvalidParameterException,
                                                                                  UserNotAuthorizedException,
                                                                                  PropertyServerException
    {
        final String guidParameterName = "relationshipGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, guidParameterName, methodName);

        MetadataElementBuilder builder = new MetadataElementBuilder(repositoryHelper, serviceName, serverName);

        InstanceProperties relationshipProperties = builder.getInstanceProperties(this.getElementPropertiesAsOMRSMap(properties),
                                                                                  null,
                                                                                  null);
        this.updateRelationshipProperties(userId,
                                          externalSourceGUID,
                                          externalSourceName,
                                          relationshipGUID,
                                          guidParameterName,
                                          null,
                                          isMergeUpdate,
                                          relationshipProperties,
                                          forLineage,
                                          forDuplicateProcessing,
                                          effectiveTime,
                                          methodName);
    }


    /**
     * Update the effectivity dates of a specific relationship between metadata elements.
     * The effectivity dates control the visibility of the classification through specific APIs.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param relationshipGUID unique identifier of the relationship to update
     * @param effectiveFrom the date when this element is active - null for active now
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     * @param forLineage return elements marked with the Memento classification?
     * @param forDuplicateProcessing do not merge elements marked as duplicates?
     * @param effectiveTime the time that the retrieved elements must be effective for
     * @param methodName calling method
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the governance action service is not authorized to update this element
     * @throws PropertyServerException a problem with the metadata store
     */
    public  void updateRelatedElementsStatusInStore(String       userId,
                                                    String       externalSourceGUID,
                                                    String       externalSourceName,
                                                    String       relationshipGUID,
                                                    Date         effectiveFrom,
                                                    Date         effectiveTo,
                                                    boolean      forLineage,
                                                    boolean      forDuplicateProcessing,
                                                    Date         effectiveTime,
                                                    String       methodName) throws InvalidParameterException,
                                                                                    UserNotAuthorizedException,
                                                                                    PropertyServerException
    {
        final String guidParameterName = "relationshipGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, guidParameterName, methodName);

        super.updateRelationshipEffectivityDates(userId,
                                                 externalSourceGUID,
                                                 externalSourceName,
                                                 relationshipGUID,
                                                 guidParameterName,
                                                 null,
                                                 effectiveFrom,
                                                 effectiveTo,
                                                 forLineage,
                                                 forDuplicateProcessing,
                                                 effectiveTime,
                                                 methodName);
    }


    /**
     * Delete a relationship between two metadata elements.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param relationshipGUID unique identifier of the relationship to delete
     * @param forLineage return elements marked with the Memento classification?
     * @param forDuplicateProcessing do not merge elements marked as duplicates?
     * @param effectiveTime  the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier of the relationship is null or invalid in some way
     * @throws UserNotAuthorizedException the governance action service is not authorized to delete this relationship
     * @throws PropertyServerException a problem with the metadata store
     */
    @SuppressWarnings(value = "unused")
    public void deleteRelationshipInStore(String       userId,
                                          String       externalSourceGUID,
                                          String       externalSourceName,
                                          String       relationshipGUID,
                                          boolean      forLineage,
                                          boolean      forDuplicateProcessing,
                                          Date         effectiveTime,
                                          String       methodName) throws InvalidParameterException,
                                                                             UserNotAuthorizedException,
                                                                             PropertyServerException
    {
        final String guidParameterName = "relationshipGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, guidParameterName, methodName);

        repositoryHandler.removeRelationship(userId,
                                             externalSourceGUID,
                                             externalSourceName,
                                             null,
                                             relationshipGUID,
                                             methodName);
    }


    /**
     * Permanently remove a relationship between two metadata elements.  This is only possible on a relationship
     * that has already been soft-deleted - see OpenMetadataAPIGenericHandler.purgeRelationshipInRepository() for
     * details.
     *
     * @param userId caller's userId
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param relationshipGUID unique identifier of the relationship to purge
     * @param forLineage return elements marked with the Memento classification?
     * @param forDuplicateProcessing do not merge elements marked as duplicates?
     * @param effectiveTime  the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier of the relationship is null or invalid in some way
     * @throws UserNotAuthorizedException the governance action service is not authorized to purge this relationship
     * @throws PropertyServerException a problem with the metadata store, or the relationship has not already been deleted
     */
    @SuppressWarnings(value = "unused")
    public void purgeRelationshipInStore(String       userId,
                                         String       externalSourceGUID,
                                         String       externalSourceName,
                                         String       relationshipGUID,
                                         boolean      forLineage,
                                         boolean      forDuplicateProcessing,
                                         Date         effectiveTime,
                                         String       methodName) throws InvalidParameterException,
                                                                            UserNotAuthorizedException,
                                                                            PropertyServerException
    {
        final String guidParameterName = "relationshipGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, guidParameterName, methodName);

        super.purgeRelationshipInRepository(userId,
                                            relationshipGUID,
                                            guidParameterName,
                                            effectiveTime,
                                            methodName);
    }
}
