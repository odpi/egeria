/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.commonservices.generichandlers;

import org.odpi.openmetadata.frameworks.auditlog.requestid.ActiveRequests;
import org.odpi.openmetadata.frameworks.openmetadata.enums.OpenMetadataRelationshipPurpose;
import org.odpi.openmetadata.commonservices.ffdc.InvalidParameterHandler;
import org.odpi.openmetadata.commonservices.generichandlers.ffdc.GenericHandlersAuditCode;
import org.odpi.openmetadata.commonservices.generichandlers.ffdc.GenericHandlersErrorCode;
import org.odpi.openmetadata.commonservices.repositoryhandler.*;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.StatusIdentifier;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.metadataobservability.ffdc.OpenMetadataObservabilityAuditCode;
import org.odpi.openmetadata.metadatasecurity.server.OpenMetadataServerSecurityVerifier;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.HistorySequencingOrder;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.MatchCriteria;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.*;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.*;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.*;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.utilities.OperationId;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.ClassificationErrorException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * OpenMetadataAPIGenericHandler manages the exchange of Open Metadata API Bean content with the repository services
 * (via the repository handler).
 *
 * @param <B> bean class
 */
public class OpenMetadataAPIGenericHandler<B> extends OpenMetadataAPIAnchorHandler<B>
{
    /*
     * Number of relationships retrieved at a time when a delete cascades through an anchored graph.  See the
     * note beside its use in deleteAnchoredBeanInRepository for why this is not the server's maximum page size.
     */
    private static final int cascadeTraversalPageSize = 100;

    /*
     * Added to the qualified name of an element when it is archived, followed by the date.
     */
    private static final String archivedQualifiedNameMarker = "_archivedOn_";

    /**
     * The properties that hold the status of an element.  Changing them needs permission to update the status of the element rather than
     * its properties.
     */
    private static final Set<String> statusPropertyNames = Set.of(OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                  OpenMetadataProperty.USER_DEFINED_ACTIVITY_STATUS.name,
                                                                  OpenMetadataProperty.CONTENT_STATUS.name,
                                                                  OpenMetadataProperty.USER_DEFINED_CONTENT_STATUS.name,
                                                                  OpenMetadataProperty.DEPLOYMENT_STATUS.name,
                                                                  OpenMetadataProperty.USER_DEFINED_DEPLOYMENT_STATUS.name,
                                                                  OpenMetadataProperty.USER_DEFINED_STATUS.name,
                                                                  OpenMetadataProperty.PROJECT_STATUS.name,
                                                                  OpenMetadataProperty.INCIDENT_STATUS.name,
                                                                  OpenMetadataProperty.ANNOTATION_STATUS.name);

    /*
     * The operation running on this thread.  Every instance a single command writes - a delete, an archive, a
     * create from a template, a restore - is stamped with its identifier, so that the scope of the command can be
     * found again.  Restore uses it to bring back exactly what one delete or archive changed.
     */
    private static final OperationId operationId = new OperationId();

    private static final Logger log = LoggerFactory.getLogger(OpenMetadataAPIGenericHandler.class);

    /**
     * Construct the handler information needed to interact with the repository services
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
    public OpenMetadataAPIGenericHandler(OpenMetadataAPIGenericConverter<B> converter,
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
        super(converter, beanClass, serviceName, serverName, invalidParameterHandler, repositoryHandler, repositoryHelper, localServerUserId, securityVerifier, auditLog);
    }


    /**
     * Validate the anchor guid and add its type and identifier to the builder.
     *
     * @param userId calling user
     * @param anchorGUID unique identifier of the anchor
     * @param anchorGUIDParameterName parameter used to pass anchorGUID
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param builder builder to receive the anchor (if appropriate).
     * @param methodName calling method
     *
     * @throws InvalidParameterException asset or element not known, null userId or guid
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void addAnchorGUIDToBuilder(String                        userId,
                                       String                        anchorGUID,
                                       String                        anchorGUIDParameterName,
                                       boolean                       forLineage,
                                       boolean                       forDuplicateProcessing,
                                       Date                          effectiveTime,
                                       OpenMetadataAPIGenericBuilder builder,
                                       String                        methodName) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        if (anchorGUID != null)
        {
            /*
             * This method will validate the anchorGUID and ensure the usser has the right to add the element
             * to the anchor.
             */
            this.setUpAnchorsClassificationFromAnchor(userId,
                                                      anchorGUID,
                                                      anchorGUIDParameterName,
                                                      null,
                                                      builder,
                                                      forLineage,
                                                      forDuplicateProcessing,
                                                      effectiveTime,
                                                      methodName);
        }
    }


    /**
     * Return the zone membership of an element.
     *
     * @param entity entity
     * @return list of zones or null
     */
    protected List<String> getEntityZones(EntityDetail entity)
    {
        final String methodName = "getEntityZones";

        Classification zoneMembershipClassification = this.getExistingClassification(entity, OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName);

        if (zoneMembershipClassification != null)
        {
            return repositoryHelper.getStringArrayProperty(serviceName,
                                                           OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                           zoneMembershipClassification.getProperties(),
                                                           methodName);
        }

        return null;
    }


    /*
     * Suffix for the key that records an explicit retrieval of an anchor element (directly or through one of its
     * attachments) against the external request that caused it.
     */
    private static final String EXPLICIT_READ_ACTIVITY = ":explicit-read";


    /**
     * Is this element anchored to another element whose activity is observed?  If so, activity on this element
     * is reported against that anchor.
     *
     * @param entity retrieved entity
     * @param methodName calling method
     * @return boolean
     */
    private boolean isAnchoredToObservedElement(EntityDetail entity,
                                                String       methodName)
    {
        AnchorIdentifiers anchorIdentifiers = this.getAnchorsFromAnchorsClassification(entity, methodName);

        return (anchorIdentifiers != null) &&
                (anchorIdentifiers.anchorGUID != null) &&
                (! anchorIdentifiers.anchorGUID.equals(entity.getGUID())) &&
                (this.isObservedAnchorType(anchorIdentifiers.anchorTypeName));
    }


    /**
     * Check that a retrieved entity is readable.  This is always the first check and includes checks
     * for private feedback, connection selection, and zones
     *
     * @param userId calling user
     * @param connectToEntity entity retrieved
     * @param connectToGUIDParameterName parameter used to pass the entity to retrieve.
     * @param connectToType type of retrieved entity
     * @param isExplicitGetRequest is this entity requested explicitly
     * @param reportActivity should a retrieval of an anchor element be reported as user activity?  It is not when the
     *                       retrieval is made on behalf of another operation, such as a delete, or by the server itself
     * @param methodName calling method
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem adding the asset properties to the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    private void validateRetrievedEntityIsVisible(String       userId,
                                                  EntityDetail connectToEntity,
                                                  String       connectToGUIDParameterName,
                                                  String       connectToType,
                                                  boolean      isExplicitGetRequest,
                                                  boolean      reportActivity,
                                                  String       methodName) throws InvalidParameterException,
                                                                                  PropertyServerException,
                                                                                  UserNotAuthorizedException
    {
        /*
         * Even if the request is an update request, the security module is first called for read - the update
         * is validated once the properties have been updated.
         */
        securityVerifier.validateUserForElementRead(userId,
                                                    this.getGovernedElement(connectToEntity, methodName),
                                                    isExplicitGetRequest,
                                                    repositoryHelper,
                                                    serviceName,
                                                    methodName);

        /*
         * Log anchor element retrieval to identify where popular anchor elements are.  Reads made on behalf of
         * another operation (such as a delete) are not the user's interest in the element, so they are not reported.
         * The element's own type is used since callers often ask for a supertype such as OpenMetadataRoot.
         */
        if ((reportActivity) && (this.isObservedAnchorType(connectToEntity.getType().getTypeDefName())))
        {
            if (isExplicitGetRequest)
            {
                /*
                 * An explicit get is reported once per external request against the anchor element that was
                 * requested.  If this element is anchored to another observed element, the request is reported
                 * against that anchor (as an attachment retrieval) instead.
                 */
                if ((! this.isAnchoredToObservedElement(connectToEntity, methodName)) &&
                        (ActiveRequests.isFirstReport(connectToEntity.getGUID() + EXPLICIT_READ_ACTIVITY)))
                {
                    auditLog.logMessage(assetActionDescription,
                                        OpenMetadataObservabilityAuditCode.ANCHOR_ACTIVITY_READ.getMessageDefinition(userId,
                                                                                                                    connectToEntity.getType().getTypeDefName(),
                                                                                                                    connectToEntity.getGUID(),
                                                                                                                    methodName,
                                                                                                                    serviceName));
                }
            }
            else
            {
                auditLog.logMessage(assetActionDescription,
                                    OpenMetadataObservabilityAuditCode.ANCHOR_ACTIVITY_SEARCH.getMessageDefinition(userId,
                                                                                                                  connectToEntity.getType().getTypeDefName(),
                                                                                                                  connectToEntity.getGUID(),
                                                                                                                  methodName,
                                                                                                                  serviceName));
            }
        }
    }


    /**
     * Validates whether an operation is valid based on the type of entity it is connecting to, who the user is and whether it is a read or an update.
     *
     * @param userId           userId of the user making the request.
     * @param connectToGUID       unique id for the object to connect the attachment to.
     * @param connectToGUIDParameterName  name of the parameter that passed the connectTo guid
     * @param connectToType       type of the connectToElement.
     * @param isExplicitGetRequest Is this request an explicit get request for the element or a find request.
     * @param isUpdate         is this an update request?
     * @param forLineage             the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime    the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName       calling method
     * @return anchor entity or null.
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem adding the asset properties to the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public EntityDetail validateEntityAndAnchorForRead(String       userId,
                                                       String       connectToGUID,
                                                       String       connectToGUIDParameterName,
                                                       String       connectToType,
                                                       boolean      isExplicitGetRequest,
                                                       boolean      isUpdate,
                                                       boolean      forLineage,
                                                       boolean      forDuplicateProcessing,
                                                       Date         effectiveTime,
                                                       String       methodName) throws InvalidParameterException,
                                                                                       PropertyServerException,
                                                                                       UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(connectToGUID, connectToGUIDParameterName, methodName);

        /*
         * This returns the entity for the connectTo element and validates it is of the correct type.
         */
        EntityDetail  connectToEntity = repositoryHandler.getEntityByGUID(userId,
                                                                          connectToGUID,
                                                                          connectToGUIDParameterName,
                                                                          connectToType,
                                                                          forLineage,
                                                                          forDuplicateProcessing,
                                                                          effectiveTime,
                                                                          methodName);

        return this.validateEntityAndAnchorForRead(userId,
                                                   connectToType,
                                                   connectToEntity,
                                                   connectToGUIDParameterName,
                                                   isExplicitGetRequest,
                                                   isUpdate,
                                                   forLineage,
                                                   forDuplicateProcessing,
                                                   effectiveTime,
                                                   methodName);
    }


    /**
     * Validates whether an operation is valid based on the type of entity it is connecting to, who the user is and whether it is a read or an
     * update.
     * <br><br>
     * The first part of this method is looking to see if the connectToEntity is an anchor entity. In which case it calls any specific validation
     * for that entity and returns the connectToEntity, assuming all is ok - exceptions are thrown if the entity is not valid or the user does not
     * have access to it.
     * <br><br>
     * If the connectToEntity is of a type that has a lifecycle that is linked to the lifecycle of another entity - typically a referenceable -
     * then that other entity is its anchor (examples are schema elements, comments, connections).  The anchor entity needs to be retrieved and
     * validated.
     * <br><br>
     * Some anchor entities have specific validation to perform.
     *
     * @param userId           userId of the user making the request.
     * @param connectToType    name of type of connectToEntity
     * @param connectToEntity  entity retrieved from the repository
     * @param connectToGUIDParameterName  name of the parameter that passed the connectTo guid
     * @param isExplicitGetRequest Is this request an explicit get request for the asset or a find request.
     * @param isUpdate         is this an update request?
     * @param forLineage             the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName       calling method
     *
     * @return anchor entity or null if this entity is an anchor or does not have an anchor.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem accessing the properties in the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public EntityDetail validateEntityAndAnchorForRead(String        userId,
                                                       String        connectToType,
                                                       EntityDetail  connectToEntity,
                                                       String        connectToGUIDParameterName,
                                                       boolean       isExplicitGetRequest,
                                                       boolean       isUpdate,
                                                       boolean       forLineage,
                                                       boolean       forDuplicateProcessing,
                                                       Date          effectiveTime,
                                                       String        methodName) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        return this.validateEntityAndAnchorForRead(userId,
                                                   connectToType,
                                                   connectToEntity,
                                                   connectToGUIDParameterName,
                                                   isExplicitGetRequest,
                                                   isUpdate,
                                                   true,
                                                   forLineage,
                                                   forDuplicateProcessing,
                                                   effectiveTime,
                                                   methodName);
    }


    /**
     * Validates whether an operation is valid based on the type of entity it is connecting to, who the user is and
     * whether it is a read or an update.  See the version without reportActivity for the details.
     * <br><br>
     * When reportActivity is false, the retrievals made by the validation are not reported as user activity.  This is
     * used when the validation is made on behalf of another operation that reports its own activity (a create,
     * link or delete), or by the server itself (for example, when deciding whether to publish an event).
     *
     * @param userId           userId of the user making the request.
     * @param connectToType    name of type of connectToEntity
     * @param connectToEntity  entity retrieved from the repository
     * @param connectToGUIDParameterName  name of the parameter that passed the connectTo guid
     * @param isExplicitGetRequest Is this request an explicit get request for the asset or a find request.
     * @param isUpdate         is this an update request?
     * @param reportActivity   should the retrievals be reported as user activity?
     * @param forLineage             the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName       calling method
     *
     * @return anchor entity or null if this entity is an anchor or does not have an anchor.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem accessing the properties in the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public EntityDetail validateEntityAndAnchorForRead(String        userId,
                                                       String        connectToType,
                                                       EntityDetail  connectToEntity,
                                                       String        connectToGUIDParameterName,
                                                       boolean       isExplicitGetRequest,
                                                       boolean       isUpdate,
                                                       boolean       reportActivity,
                                                       boolean       forLineage,
                                                       boolean       forDuplicateProcessing,
                                                       Date          effectiveTime,
                                                       String        methodName) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        invalidParameterHandler.validateObject(connectToEntity, connectToGUIDParameterName, methodName);

        /*
         * This first processing looks at the retrieved entity itself to ensure it is visible.
         */
        validateRetrievedEntityIsVisible(userId,
                                         connectToEntity,
                                         connectToGUIDParameterName,
                                         connectToType,
                                         isExplicitGetRequest,
                                         reportActivity,
                                         methodName);

        /*
         * If an entity has an anchor, the unique identifier of the anchor should be in the Anchors classifications.
         * The exception occurs where the entity is not being managed by this handler, or something equivalent that
         * maintains the Anchors classification.  Therefore, if the Anchors classification is missing, a new one is
         * derived and added to the connectToEntity.
         */
        AnchorIdentifiers anchorIdentifiers = this.getAnchorGUIDForEntity(connectToEntity,
                                                                          connectToGUIDParameterName,
                                                                          forLineage,
                                                                          forDuplicateProcessing,
                                                                          effectiveTime,
                                                                          methodName);


        /*
         * If an anchor GUID has been found then validate it by retrieving the identified entity.
         * Note - anchorIdentifiers may or may not be null if the connectToEntity is actually an anchor.
         */
        return validateAnchorGUID(userId,
                                  connectToEntity,
                                  anchorIdentifiers,
                                  isExplicitGetRequest,
                                  isUpdate,
                                  reportActivity,
                                  forLineage,
                                  forDuplicateProcessing,
                                  effectiveTime,
                                  methodName);
    }


    /**
     * Validates a list of entities retrieved from the repository as a result of a query.
     * It validates supported zones read security and the anchor GUID.  It does not handle Mementos, effective dates
     * and element status, since they are the responsibility of the repository handler.
     *
     * @param userId           userId of the user making the request.
     * @param retrievedEntities  entities retrieved from the repository
     * @param forLineage             the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName       calling method
     *
     * @return list of validated entities
     */
    public List<EntityDetail> validateEntitiesAndAnchorsForRead(String             userId,
                                                                List<EntityDetail> retrievedEntities,
                                                                boolean            forLineage,
                                                                boolean            forDuplicateProcessing,
                                                                Date               effectiveTime,
                                                                String             methodName)
    {
        if (retrievedEntities != null)
        {
            final String connectToGUIDParameterName = "retrievedEntity.getGUID";

            // LinkedHashMap (not HashMap) so that the "for (EntityDetail connectToEntity : visibleEntities.values())"
            // loop below - which builds the entities list this method returns - preserves the order retrievedEntities
            // arrived in, rather than a HashMap's unspecified iteration order silently discarding whatever
            // sequencing (GUID, creation date, property value, ...) the originating query established.
            Map<String, EntityDetail>      visibleEntities = new LinkedHashMap<>();

            List<String>                   extractedAnchorGUIDs = new ArrayList<>();
            Map<String, AnchorIdentifiers> extractedAnchors = new HashMap<>();

            List<PropertyCondition> anchorRetrievalQuery = new ArrayList<>();

            /*
             * Identify the anchors that need to be retrieved.  The aim is to build a query that retrieves all of the
             * required Anchor entities in a single retrieve to minimize the calls to the repositories.
             */
            for (EntityDetail connectToEntity : retrievedEntities)
            {
                if (connectToEntity != null)
                {
                    try
                    {
                        /*
                         * This first processing looks at the retrieved entity itself to ensure it is visible.
                         */
                        validateRetrievedEntityIsVisible(userId,
                                                         connectToEntity,
                                                         connectToGUIDParameterName,
                                                         connectToEntity.getType().getTypeDefName(),
                                                         false,
                                                         true,
                                                         methodName);

                        visibleEntities.put(connectToEntity.getGUID(), connectToEntity);

                        /*
                         * If an entity has an anchor, the unique identifier of the anchor should be in the Anchors classifications.
                         * The exception occurs where the entity is not being managed by this handler, or something equivalent that
                         * maintains the Anchors classification.  Therefore, if the Anchors classification is missing, a new one is
                         * derived and added to the connectToEntity.
                         */
                        AnchorIdentifiers anchorIdentifiers = this.getAnchorGUIDForEntity(connectToEntity,
                                                                                          connectToGUIDParameterName,
                                                                                          forLineage,
                                                                                          forDuplicateProcessing,
                                                                                          effectiveTime,
                                                                                          methodName);

                        if (anchorIdentifiers != null)
                        {
                            extractedAnchors.put(connectToEntity.getGUID(), anchorIdentifiers);

                            if (anchorIdentifiers.anchorGUID != null)
                            {
                                if (! extractedAnchorGUIDs.contains(anchorIdentifiers.anchorGUID))
                                {
                                    /*
                                     * Need to retrieve the anchor entity
                                     */
                                    PropertyCondition propertyCondition = new PropertyCondition();

                                    propertyCondition.setProperty(OpenMetadataProperty.GUID.name);
                                    propertyCondition.setOperator(PropertyComparisonOperator.EQ);

                                    PrimitivePropertyValue primitivePropertyValue = new PrimitivePropertyValue();

                                    primitivePropertyValue.setPrimitiveDefCategory(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING);
                                    primitivePropertyValue.setTypeGUID(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING.getGUID());
                                    primitivePropertyValue.setTypeName(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING.getName());
                                    primitivePropertyValue.setPrimitiveValue(anchorIdentifiers.anchorGUID);

                                    propertyCondition.setValue(primitivePropertyValue);

                                    anchorRetrievalQuery.add(propertyCondition);

                                    extractedAnchorGUIDs.add(anchorIdentifiers.anchorGUID);
                                }
                            }
                            else
                            {
                                if (! extractedAnchorGUIDs.contains(connectToEntity.getGUID()))
                                {
                                    extractedAnchorGUIDs.add(connectToEntity.getGUID());
                                }
                            }
                        }
                    }
                    catch (Exception unauthorizedEntity)
                    {
                        // ignore this entity since the user is not allowed to see it
                    }
                }
            }

            /*
             * Retrieve the anchor entities
             */
            Map<String, EntityDetail> retrievedAnchors = this.getEntityList(userId,
                                                                            OpenMetadataType.OPEN_METADATA_ROOT.typeGUID,
                                                                            anchorRetrievalQuery,
                                                                            forLineage,
                                                                            forDuplicateProcessing,
                                                                            effectiveTime,
                                                                            methodName);

            /*
             * Validate the anchors.  Each member is checked against its anchor, even when another member of the
             * same anchor has already passed: the security connector decides on the member's own zones if it has
             * any, and on its anchor's zones otherwise, so one member passing says nothing about the next.  The
             * anchor's activity is reported once per anchor however many of its members the query found.
             */
            Set<String>        reportedAnchors   = new HashSet<>();
            List<EntityDetail> validatedEntities = new ArrayList<>();

            for (EntityDetail connectToEntity : visibleEntities.values())
            {
                if (connectToEntity != null)
                {
                    try
                    {
                        /*
                         * If an entity has an anchor, the unique identifier of the anchor should be in the Anchors classifications.
                         * The exception occurs where the entity is not being managed by this handler, or something equivalent that
                         * maintains the Anchors classification.  Therefore, if the Anchors classification is missing, a new one is
                         * derived and added to the connectToEntity.
                         */
                        AnchorIdentifiers anchorIdentifiers = extractedAnchors.get(connectToEntity.getGUID());

                        if (anchorIdentifiers != null)
                        {
                            if (anchorIdentifiers.anchorGUID != null)
                            {
                                EntityDetail anchorEntity = retrievedAnchors.get(anchorIdentifiers.anchorGUID);

                                if (anchorEntity == null)
                                {
                                    /*
                                     * Unexpectedly the Anchor GUID was not already retrieved.
                                     */
                                    validateAnchorGUID(userId,
                                                       connectToEntity,
                                                       anchorIdentifiers,
                                                       false,
                                                       false,
                                                       ! reportedAnchors.contains(anchorIdentifiers.anchorGUID),
                                                       forLineage,
                                                       forDuplicateProcessing,
                                                       effectiveTime,
                                                       methodName);

                                    reportedAnchors.add(anchorIdentifiers.anchorGUID);
                                }
                                else
                                {
                                    validateAnchorEntity(userId,
                                                         connectToEntity,
                                                         this.getGoverningAnchor(connectToEntity, anchorEntity, methodName),
                                                         false,
                                                         false,
                                                         ! reportedAnchors.contains(anchorEntity.getGUID()),
                                                         methodName);

                                    reportedAnchors.add(anchorEntity.getGUID());
                                }
                            }
                        }

                        validatedEntities.add(connectToEntity);
                    }
                    catch (Exception unauthorizedEntity)
                    {
                        // ignore this entity since the user is not allowed to see it
                    }
                }
            }

            return validatedEntities;
        }

        return null;
    }


    /**
     * Check that the anchor attached to an entity allows the entity to be either returned to the caller or acted upon.
     *
     * @param userId userId of the user making the request.
     * @param connectToEntity entity retrieved from the repository
     * @param anchorIdentifiers retrieved anchors information
     * @param isExplicitGetRequest Is this request an explicit get request for the asset or a find request.
     * @param isUpdate         is this an update request?
     * @param forLineage             the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName       calling method
     * @return anchor entity (this may be the connectToEntity if it is its own anchor or null if the element is unanchored)
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem accessing the properties in the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public EntityDetail validateAnchorGUID(String            userId,
                                           EntityDetail      connectToEntity,
                                           AnchorIdentifiers anchorIdentifiers,
                                           boolean           isExplicitGetRequest,
                                           boolean           isUpdate,
                                           boolean           forLineage,
                                           boolean           forDuplicateProcessing,
                                           Date              effectiveTime,
                                           String            methodName) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        return this.validateAnchorGUID(userId,
                                       connectToEntity,
                                       anchorIdentifiers,
                                       isExplicitGetRequest,
                                       isUpdate,
                                       true,
                                       forLineage,
                                       forDuplicateProcessing,
                                       effectiveTime,
                                       methodName);
    }


    /**
     * Check that the anchor attached to an entity allows the entity to be either returned to the caller or acted upon.
     *
     * @param userId userId of the user making the request.
     * @param connectToEntity entity retrieved from the repository
     * @param anchorIdentifiers retrieved anchors information
     * @param isExplicitGetRequest Is this request an explicit get request for the asset or a find request.
     * @param isUpdate         is this an update request?
     * @param reportActivity   should the retrievals be reported as user activity?
     * @param forLineage             the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName       calling method
     * @return anchor entity (this may be the connectToEntity if it is its own anchor or null if the element is unanchored)
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem accessing the properties in the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public EntityDetail validateAnchorGUID(String            userId,
                                           EntityDetail      connectToEntity,
                                           AnchorIdentifiers anchorIdentifiers,
                                           boolean           isExplicitGetRequest,
                                           boolean           isUpdate,
                                           boolean           reportActivity,
                                           boolean           forLineage,
                                           boolean           forDuplicateProcessing,
                                           Date              effectiveTime,
                                           String            methodName) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        if (anchorIdentifiers == null)
        {
            /*
             * The element is unanchored.
             */
            return null;
        }

        /*
         * The element has an anchor.  If anchorGUID is null it means it is its own anchor.
         */
        if (anchorIdentifiers.anchorGUID != null)
        {
            if (! anchorIdentifiers.anchorGUID.equals(connectToEntity.getGUID()))
            {
                EntityDetail anchorEntity = this.getGoverningAnchor(connectToEntity,
                                                                    this.getAnchorEntity(userId,
                                                                                         connectToEntity,
                                                                                         anchorIdentifiers,
                                                                                         forLineage,
                                                                                         forDuplicateProcessing,
                                                                                         effectiveTime,
                                                                                         methodName),
                                                                    methodName);

                /*
                 * Perform any special processing on the anchor entity
                 */
                validateAnchorEntity(userId,
                                     connectToEntity,
                                     anchorEntity,
                                     isExplicitGetRequest,
                                     isUpdate,
                                     reportActivity,
                                     methodName);

                return anchorEntity;
            }
            else
            {
                return connectToEntity;
            }
        }
        else
        {
            return connectToEntity;
        }
    }


    /**
     * Retrieve the anchor of an element.  If it is not available, a stand-in is built from the element's Anchors classification
     * where that is permitted.
     *
     * @param userId userId of the user making the request.
     * @param connectToEntity entity retrieved from the repository
     * @param anchorIdentifiers details of the anchor
     * @param forLineage             the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName       calling method
     * @return anchor
     * @throws InvalidParameterException the anchor is not available
     * @throws PropertyServerException a problem accessing the properties in the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    private EntityDetail getAnchorEntity(String            userId,
                                         EntityDetail      connectToEntity,
                                         AnchorIdentifiers anchorIdentifiers,
                                         boolean           forLineage,
                                         boolean           forDuplicateProcessing,
                                         Date              effectiveTime,
                                         String            methodName) throws InvalidParameterException,
                                                                              PropertyServerException,
                                                                              UserNotAuthorizedException
    {
        final String anchorGUIDParameterName = "anchorIdentifiers";

        EntityDetail anchorEntity;

        try
        {
            anchorEntity = repositoryHandler.getEntityByGUID(userId,
                                                             anchorIdentifiers.anchorGUID,
                                                             anchorGUIDParameterName,
                                                             OpenMetadataType.REFERENCEABLE.typeName,
                                                             forLineage,
                                                             forDuplicateProcessing,
                                                             effectiveTime,
                                                             methodName);
        }
        catch (InvalidParameterException anchorNotFound)
        {
            /*
             * A memento or promise is retained when its anchor is deleted without forLineage (see isRetainedForLineage).
             * It is still governed by the zones of that anchor, so the deleted anchor is used for the checks.  If the
             * anchor has been purged, the element's own record of the anchor is used instead.
             */
            anchorEntity = null;

            if (anchorNotFound.getReportedHTTPCode() == 404)
            {
                if ((this.hasMementoClassification(connectToEntity)) || (this.hasPromiseClassification(connectToEntity)))
                {
                    if (forLineage)
                    {
                        anchorEntity = repositoryHandler.getEntityIncludingDeleted(userId, anchorIdentifiers.anchorGUID, methodName);

                        if (anchorEntity == null)
                        {
                            anchorEntity = this.getRecordedAnchor(anchorIdentifiers, methodName);
                        }
                    }
                }
                else if (((anchorIdentifiers.zoneMembership != null) && (! anchorIdentifiers.zoneMembership.isEmpty())) ||
                         (this.hasOwnZones(connectToEntity)))
                {
                    /*
                     * The anchor has been deleted without this element, because the user that deleted it was not permitted to
                     * delete the element.  Alternatively, the anchor is not known to this server.  For example, the element may have come
                     * from another member of the cohort that does not share the anchor.  The element's own record of the anchor's zones and
                     * ownership is used for the checks.  If no zones are recorded, and the element has none of its own, it is not
                     * known whether the anchor has no zones, or they have not been recorded, and so the request is refused.
                     */
                    anchorEntity = this.getRecordedAnchor(anchorIdentifiers, methodName);
                }
            }
            else if (! forLineage)
            {
                /*
                 * The anchor may have been archived without this element, for example because the user that archived it was not
                 * permitted to archive the element.  The element is still active, and is governed by the archived anchor's zones.
                 */
                EntityDetail archivedAnchor = repositoryHandler.getEntityByGUID(userId,
                                                                                anchorIdentifiers.anchorGUID,
                                                                                anchorGUIDParameterName,
                                                                                OpenMetadataType.REFERENCEABLE.typeName,
                                                                                true,
                                                                                forDuplicateProcessing,
                                                                                effectiveTime,
                                                                                methodName);

                if (this.hasMementoClassification(archivedAnchor))
                {
                    anchorEntity = archivedAnchor;
                }
            }

            if (anchorEntity == null)
            {
                throw anchorNotFound;
            }
        }

        return anchorEntity;
    }


    /**
     * Build a description of an anchor that is no longer in the repository from what an element's Anchors classification
     * records about it: its unique identifier, its type, its ownership and its zones.  This is what
     * the security checks need to decide whether a user can access the element.
     *
     * @param anchorIdentifiers contents of the element's Anchors classification
     * @param methodName calling method
     * @return entity that only has these values
     */
    private EntityDetail getRecordedAnchor(AnchorIdentifiers anchorIdentifiers,
                                           String            methodName)
    {
        EntityDetail anchorEntity = new EntityDetail();
        InstanceType anchorType   = new InstanceType();

        anchorType.setTypeDefName(anchorIdentifiers.anchorTypeName != null ? anchorIdentifiers.anchorTypeName : OpenMetadataType.OPEN_METADATA_ROOT.typeName);

        anchorEntity.setGUID(anchorIdentifiers.anchorGUID);
        anchorEntity.setType(anchorType);

        List<Classification> classifications = new ArrayList<>();
        Classification       zoneMembership  = this.getZoneMembershipClassification(anchorIdentifiers.zoneMembership, methodName);
        Classification       ownership       = this.getOwnershipClassification(anchorIdentifiers.ownership);

        if (zoneMembership != null)
        {
            classifications.add(zoneMembership);
        }

        if (ownership != null)
        {
            classifications.add(ownership);
        }

        if (! classifications.isEmpty())
        {
            anchorEntity.setClassifications(classifications);
        }

        return anchorEntity;
    }


    /**
     * Return the anchor to use in the security checks on an element, using the values recorded in its Anchors classification
     * rather than retrieving the anchor.
     *
     * @param entity element being accessed
     * @param methodName calling method
     * @return anchor, or null if the element is not anchored to another element
     */
    private EntityDetail getRecordedGoverningAnchor(EntityDetail entity,
                                                    String       methodName)
    {
        AnchorIdentifiers anchorIdentifiers = this.getAnchorsFromAnchorsClassification(entity, methodName);

        if ((anchorIdentifiers == null) || (anchorIdentifiers.anchorGUID == null) || (anchorIdentifiers.anchorGUID.equals(entity.getGUID())))
        {
            return null;
        }

        return this.getGoverningAnchor(entity, this.getRecordedAnchor(anchorIdentifiers, methodName), methodName);
    }


    /**
     * Check that the user can change the control information of an element, such as its type or home repository.
     *
     * @param userId calling user
     * @param entity element to change
     * @param methodName calling method
     * @throws InvalidParameterException the element is not visible to the user
     * @throws PropertyServerException a problem with the security service
     * @throws UserNotAuthorizedException the user is not permitted to update the element
     */
    private void validateControlUpdate(String       userId,
                                       EntityDetail entity,
                                       String       methodName) throws InvalidParameterException,
                                                                       PropertyServerException,
                                                                       UserNotAuthorizedException
    {
        EntityDetail governingAnchor = this.getRecordedGoverningAnchor(entity, methodName);

        if (governingAnchor != null)
        {
            securityVerifier.validateUserForAnchorMemberUpdate(userId, governingAnchor, repositoryHelper, serviceName, methodName);
        }

        securityVerifier.validateUserForElementDetailUpdate(userId,
                                                            this.getGovernedElement(entity, methodName),
                                                            entity.getProperties(),
                                                            repositoryHelper,
                                                            serviceName,
                                                            methodName);
    }


    /**
     * Check that the user can make a change to the properties of an element.  Changes to its status need one permission, and
     * changes to any other property, or to its effectivity dates, need another.  Both are only needed if both are changed.
     * Changes to feedback, such as a comment, that is anchored to another element are checked as feedback.
     *
     * @param userId calling user
     * @param entity element to change, already checked to be visible to the user
     * @param anchorEntity anchor with the zones and ownership that govern the element - this may be the element itself, or null
     * @param newProperties complete set of properties for the element once it has been changed
     * @param methodName calling method
     * @throws InvalidParameterException the element is not visible to the user
     * @throws PropertyServerException a problem with the security service
     * @throws UserNotAuthorizedException the user is not permitted to make the change
     */
    private void validatePropertiesUpdate(String             userId,
                                          EntityDetail       entity,
                                          EntityDetail       anchorEntity,
                                          InstanceProperties newProperties,
                                          String             methodName) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        EntityDetail governedElement = this.getGovernedElement(entity, methodName);
        boolean      isAnchored      = (anchorEntity != null) && (! Objects.equals(anchorEntity.getGUID(), entity.getGUID()));

        if ((isAnchored) && (this.isFeedbackType(entity.getType().getTypeDefName())))
        {
            securityVerifier.validateUserForAnchorAddFeedback(userId, anchorEntity, governedElement, repositoryHelper, serviceName, methodName);
            return;
        }

        Set<String> changedPropertyNames = this.getChangedPropertyNames(entity.getProperties(), newProperties);
        Set<String> changedStatusNames   = new HashSet<>(changedPropertyNames);

        changedStatusNames.retainAll(statusPropertyNames);

        if (! changedStatusNames.isEmpty())
        {
            if (isAnchored)
            {
                securityVerifier.validateUserForAnchorMemberStatusUpdate(userId, anchorEntity, governedElement, newProperties, repositoryHelper, serviceName, methodName);
            }

            securityVerifier.validateUserForElementStatusUpdate(userId, governedElement, newProperties, repositoryHelper, serviceName, methodName);
        }

        if ((changedStatusNames.isEmpty()) ||
                (changedPropertyNames.size() > changedStatusNames.size()) ||
                (this.isEffectivityChanged(entity.getProperties(), newProperties)))
        {
            if (isAnchored)
            {
                securityVerifier.validateUserForAnchorMemberUpdate(userId, anchorEntity, repositoryHelper, serviceName, methodName);
            }

            securityVerifier.validateUserForElementDetailUpdate(userId, governedElement, newProperties, repositoryHelper, serviceName, methodName);
        }
    }


    /**
     * Return the names of the properties that are added, changed or removed by an update.
     *
     * @param originalProperties properties before the update, or null
     * @param newProperties properties after the update, or null
     * @return set of names
     */
    private Set<String> getChangedPropertyNames(InstanceProperties originalProperties,
                                                InstanceProperties newProperties)
    {
        Map<String, InstancePropertyValue> originalValues = this.getPropertyValues(originalProperties);
        Map<String, InstancePropertyValue> newValues      = this.getPropertyValues(newProperties);
        Set<String>                        changedNames   = new HashSet<>(originalValues.keySet());

        changedNames.addAll(newValues.keySet());
        changedNames.removeIf(propertyName -> Objects.equals(originalValues.get(propertyName), newValues.get(propertyName)));

        return changedNames;
    }


    /**
     * Return the values from a set of properties.
     *
     * @param properties properties, or null
     * @return map of property name to value, which is empty if there are no properties
     */
    private Map<String, InstancePropertyValue> getPropertyValues(InstanceProperties properties)
    {
        if ((properties == null) || (properties.getInstanceProperties() == null))
        {
            return Collections.emptyMap();
        }

        return properties.getInstanceProperties();
    }


    /**
     * Does an update change the dates that the element is effective?
     *
     * @param originalProperties properties before the update, or null
     * @param newProperties properties after the update, or null
     * @return boolean
     */
    private boolean isEffectivityChanged(InstanceProperties originalProperties,
                                         InstanceProperties newProperties)
    {
        Date originalFrom = (originalProperties == null) ? null : originalProperties.getEffectiveFromTime();
        Date originalTo   = (originalProperties == null) ? null : originalProperties.getEffectiveToTime();
        Date newFrom      = (newProperties == null) ? null : newProperties.getEffectiveFromTime();
        Date newTo        = (newProperties == null) ? null : newProperties.getEffectiveToTime();

        return (! Objects.equals(originalFrom, newFrom)) || (! Objects.equals(originalTo, newTo));
    }


    /**
     * Check that the user can retrieve the history of an element.
     *
     * @param userId calling user
     * @param guid unique identifier of the element
     * @param guidParameterName name of the parameter supplying the unique identifier
     * @param entityTypeName type of the element
     * @param isExplicitGetRequest is the element itself requested, rather than one of its relationships
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException the element is not known or is not visible to the user
     * @throws PropertyServerException a problem retrieving the element, or with the security service
     * @throws UserNotAuthorizedException the user is not permitted to retrieve the history of the element
     */
    private void validateHistoryRead(String  userId,
                                     String  guid,
                                     String  guidParameterName,
                                     String  entityTypeName,
                                     boolean isExplicitGetRequest,
                                     boolean forLineage,
                                     boolean forDuplicateProcessing,
                                     Date    effectiveTime,
                                     String  methodName) throws InvalidParameterException,
                                                                PropertyServerException,
                                                                UserNotAuthorizedException
    {
        EntityDetail entity = repositoryHandler.getEntityByGUID(userId,
                                                                guid,
                                                                guidParameterName,
                                                                entityTypeName,
                                                                forLineage,
                                                                forDuplicateProcessing,
                                                                effectiveTime,
                                                                methodName);

        EntityDetail anchorEntity = this.validateEntityAndAnchorForRead(userId,
                                                                        entityTypeName,
                                                                        entity,
                                                                        guidParameterName,
                                                                        isExplicitGetRequest,
                                                                        false,
                                                                        forLineage,
                                                                        forDuplicateProcessing,
                                                                        effectiveTime,
                                                                        methodName);

        securityVerifier.validateUserForElementHistoryRead(userId, this.getGovernedElement(entity, methodName), anchorEntity, repositoryHelper, serviceName, methodName);
    }


    /**
     * Check that the user can delete an element that is anchored to another element.  Feedback, such as a comment, is checked as feedback.
     *
     * @param userId calling user
     * @param anchorEntity anchor with the zones and ownership that govern the element
     * @param entity element to delete, purge or restore
     * @param methodName calling method
     * @throws InvalidParameterException the element is not visible to the user
     * @throws PropertyServerException a problem with the security service
     * @throws UserNotAuthorizedException the user is not permitted to delete the element
     */
    private void validateDeleteFromAnchor(String       userId,
                                          EntityDetail anchorEntity,
                                          EntityDetail entity,
                                          String       methodName) throws InvalidParameterException,
                                                                          PropertyServerException,
                                                                          UserNotAuthorizedException
    {
        EntityDetail governedElement = this.getGovernedElement(entity, methodName);

        if (this.isFeedbackType(entity.getType().getTypeDefName()))
        {
            securityVerifier.validateUserForAnchorDeleteFeedback(userId, anchorEntity, governedElement, repositoryHelper, serviceName, methodName);
        }
        else
        {
            securityVerifier.validateUserForAnchorMemberDelete(userId, anchorEntity, governedElement, repositoryHelper, serviceName, methodName);
        }
    }


    /**
     * Check that the user can delete an element whose anchor may already have been deleted.
     *
     * @param userId calling user
     * @param entity element to purge or restore
     * @param methodName calling method
     * @throws InvalidParameterException the element is not visible to the user
     * @throws PropertyServerException a problem with the security service
     * @throws UserNotAuthorizedException the user is not permitted to delete the element
     */
    private void validateDeleteAuthority(String       userId,
                                         EntityDetail entity,
                                         String       methodName) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        EntityDetail governingAnchor = this.getRecordedGoverningAnchor(entity, methodName);

        if (governingAnchor != null)
        {
            this.validateDeleteFromAnchor(userId, governingAnchor, entity, methodName);
        }
        else
        {
            securityVerifier.validateUserForElementDelete(userId, entity, repositoryHelper, serviceName, methodName);
        }
    }


    /**
     * Is this the type of a feedback element - an informal tag, comment, rating or like?
     *
     * @param typeName name of the element's type
     * @return boolean
     */
    private boolean isFeedbackType(String typeName)
    {
        return (repositoryHelper.isTypeOf(serviceName, typeName, OpenMetadataType.INFORMAL_TAG.typeName)) ||
               (repositoryHelper.isTypeOf(serviceName, typeName, OpenMetadataType.COMMENT.typeName)) ||
               (repositoryHelper.isTypeOf(serviceName, typeName, OpenMetadataType.RATING.typeName)) ||
               (repositoryHelper.isTypeOf(serviceName, typeName, OpenMetadataType.LIKE.typeName));
    }


    /**
     * Check that the anchor attached to an entity allows the entity to be seen by the user, and report the activity on the anchor.
     * If the request is to change the entity, the caller also checks the permission for that type of change.
     *
     * @param userId userId of the user making the request.
     * @param connectToEntity entity retrieved from the repository
     * @param anchorEntity anchor with the zones and ownership that govern the entity (see getGoverningAnchor)
     * @param isExplicitGetRequest Is this request an explicit get request for the asset or a find request.
     * @param isUpdate         is the activity to report an update?
     * @param reportActivity   should the access be reported as user activity?  It is not when the validation is made
     *                         on behalf of another operation that reports its own activity, or by the server itself.
     * @param methodName       calling method
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem accessing the properties in the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void validateAnchorEntity(String       userId,
                                     EntityDetail connectToEntity,
                                     EntityDetail anchorEntity,
                                     boolean      isExplicitGetRequest,
                                     boolean      isUpdate,
                                     boolean      reportActivity,
                                     String       methodName) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        final String anchorGUIDParameterName = "anchorIdentifiers";

        /*
         * Perform any special processing on the anchor entity
         */
        if (anchorEntity != null)
        {
            InstanceType anchorEntityType = anchorEntity.getType();

            if (anchorEntityType != null)
            {
                boolean isFeedbackEntity = this.isFeedbackType(connectToEntity.getType().getTypeDefName());

                /*
                 * The user must be able to see the element whatever the request is.  The permission needed to change it depends on
                 * the type of change, and so it is checked by the caller.
                 */
                securityVerifier.validateUserForAnchorMemberRead(userId,
                                                                 anchorEntity,
                                                                 this.getGovernedElement(connectToEntity, methodName),
                                                                 isExplicitGetRequest,
                                                                 repositoryHelper,
                                                                 serviceName,
                                                                 methodName);

                /*
                 * The attachment messages describe activity on an element anchored to the anchor element.  An
                 * element that is its own anchor reports its own activity (0002, 0006, 0008) elsewhere, so nothing
                 * is reported here for it - otherwise each search result would also count as an attachment found.
                 */
                if ((reportActivity) &&
                        (! anchorEntity.getGUID().equals(connectToEntity.getGUID())) &&
                        (this.isObservedAnchorType(anchorEntityType.getTypeDefName())))
                {
                    if (isUpdate)
                    {
                        if (isFeedbackEntity)
                        {
                            auditLog.logMessage(assetActionDescription,
                                                OpenMetadataObservabilityAuditCode.ANCHOR_ACTIVITY_UPDATE_FEEDBACK.getMessageDefinition(userId,
                                                                                                                                       anchorEntityType.getTypeDefName(),
                                                                                                                                       anchorEntity.getGUID(),
                                                                                                                                       methodName,
                                                                                                                                       serviceName));
                        }
                        else
                        {
                            auditLog.logMessage(assetActionDescription,
                                                OpenMetadataObservabilityAuditCode.ANCHOR_ACTIVITY_UPDATE_ATTACHMENT.getMessageDefinition(userId,
                                                                                                                                         anchorEntityType.getTypeDefName(),
                                                                                                                                         anchorEntity.getGUID(),
                                                                                                                                         methodName,
                                                                                                                                         serviceName));
                        }
                    }
                    else if (isExplicitGetRequest)
                    {
                        /*
                         * Once per external request for each anchor element, however many of its attachments
                         * the request retrieves.
                         */
                        if (ActiveRequests.isFirstReport(anchorEntity.getGUID() + EXPLICIT_READ_ACTIVITY))
                        {
                            auditLog.logMessage(assetActionDescription,
                                                OpenMetadataObservabilityAuditCode.ANCHOR_ACTIVITY_READ_ATTACHMENT.getMessageDefinition(userId,
                                                                                                                                       anchorEntityType.getTypeDefName(),
                                                                                                                                       anchorEntity.getGUID(),
                                                                                                                                       methodName,
                                                                                                                                       serviceName));
                        }
                    }
                    else
                    {
                        auditLog.logMessage(assetActionDescription,
                                            OpenMetadataObservabilityAuditCode.ANCHOR_ACTIVITY_SEARCH_ATTACHMENT.getMessageDefinition(userId,
                                                                                                                                     anchorEntityType.getTypeDefName(),
                                                                                                                                     anchorEntity.getGUID(),
                                                                                                                                     methodName,
                                                                                                                                     serviceName));
                    }
                }
            }
        }
    }


    /**
     * Add the requested classification to the matching entity in the repository.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param beanGUID unique identifier of the entity in the repositories
     * @param beanGUIDParameterName parameter name that passed the beanGUID
     * @param beanGUIDTypeName type of bean
     * @param classificationTypeGUID unique identifier of classification type
     * @param classificationTypeName unique name of classification type
     * @param classificationProperties properties to save in the classification
     * @param isMergeUpdate should the properties be merged with the existing properties or completely over-write them
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException the classification name is null
     * @throws PropertyServerException a problem with the repositories
     * @throws UserNotAuthorizedException the user is not allowed to perform this action
     */
    public void setClassificationInRepository(String             userId,
                                              String             externalSourceGUID,
                                              String             externalSourceName,
                                              String             beanGUID,
                                              String             beanGUIDParameterName,
                                              String             beanGUIDTypeName,
                                              String             classificationTypeGUID,
                                              String             classificationTypeName,
                                              InstanceProperties classificationProperties,
                                              boolean            isMergeUpdate,
                                              boolean            forLineage,
                                              boolean            forDuplicateProcessing,
                                              Date               effectiveTime,
                                              String             methodName) throws InvalidParameterException,
                                                                                    PropertyServerException,
                                                                                    UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(beanGUID, beanGUIDParameterName, methodName);

        EntityDetail beanEntity = getEntityFromRepository(userId,
                                                          beanGUID,
                                                          beanGUIDParameterName,
                                                          beanGUIDTypeName,
                                                          null,
                                                          null,
                                                          forLineage,
                                                          forDuplicateProcessing,
                                                          effectiveTime,
                                                          methodName);

        setClassificationInRepository(userId,
                                      externalSourceGUID,
                                      externalSourceName,
                                      beanEntity,
                                      beanGUIDParameterName,
                                      beanGUIDTypeName,
                                      classificationTypeGUID,
                                      classificationTypeName,
                                      classificationProperties,
                                      isMergeUpdate,
                                      forLineage,
                                      forDuplicateProcessing,
                                      effectiveTime,
                                      methodName);
    }


    /**
     * Add the requested classification to the matching entity in the repository.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param beanEntity entity that the classification is for
     * @param beanGUIDParameterName parameter name that passed the beanGUID
     * @param beanGUIDTypeName type of bean
     * @param classificationTypeGUID unique identifier of classification type
     * @param classificationTypeName unique name of classification type
     * @param classificationProperties properties to save in the classification
     * @param isMergeUpdate should the properties be merged with the existing properties or completely over-write them
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param forLineage the query is for lineage so ignore Memento classifications
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException the classification name is null
     * @throws PropertyServerException a problem with the repositories
     * @throws UserNotAuthorizedException the user is not allowed to perform this action
     */
    public void setClassificationInRepository(String             userId,
                                              String             externalSourceGUID,
                                              String             externalSourceName,
                                              EntityDetail       beanEntity,
                                              String             beanGUIDParameterName,
                                              String             beanGUIDTypeName,
                                              String             classificationTypeGUID,
                                              String             classificationTypeName,
                                              InstanceProperties classificationProperties,
                                              boolean            isMergeUpdate,
                                              boolean            forLineage,
                                              boolean            forDuplicateProcessing,
                                              Date               effectiveTime,
                                              String             methodName) throws InvalidParameterException,
                                                                                    PropertyServerException,
                                                                                    UserNotAuthorizedException
    {
        if (beanEntity != null)
        {
            EntityDetail anchorEntity = validateEntityAndAnchorForRead(userId,
                                                                       beanGUIDTypeName,
                                                                       beanEntity,
                                                                       beanGUIDParameterName,
                                                                       true,
                                                                       true,
                                                                       forLineage,
                                                                       forDuplicateProcessing,
                                                                       effectiveTime,
                                                                       methodName);

            /*
             * Check that the user is able to classify the element.
             */
            if (anchorEntity != null)
            {
                securityVerifier.validateUserForAnchorClassify(userId,
                                                               anchorEntity,
                                                               classificationTypeName,
                                                               classificationProperties,
                                                               repositoryHelper,
                                                               serviceName,
                                                               methodName);
            }
            else
            {
                securityVerifier.validateUserForElementClassify(userId,
                                                                beanEntity,
                                                                classificationTypeName,
                                                                classificationProperties,
                                                                repositoryHelper,
                                                                serviceName,
                                                                methodName);
            }

            Classification existingClassification = this.getExistingClassification(beanEntity, classificationTypeName);

            /*
             * Classify the asset
             */
            if (existingClassification == null)
            {
                repositoryHandler.classifyEntity(userId,
                                                 externalSourceGUID,
                                                 externalSourceName,
                                                 beanEntity.getGUID(),
                                                 beanEntity,
                                                 beanGUIDParameterName,
                                                 beanGUIDTypeName,
                                                 classificationTypeGUID,
                                                 classificationTypeName,
                                                 ClassificationOrigin.ASSIGNED,
                                                 null,
                                                 classificationProperties,
                                                 forLineage,
                                                 forDuplicateProcessing,
                                                 effectiveTime,
                                                 methodName);
            }
            else
            {
                InstanceProperties newProperties = setUpNewProperties(isMergeUpdate,
                                                                      classificationProperties,
                                                                      existingClassification.getProperties(),
                                                                      existingClassification.getName(),
                                                                      methodName);

                /*
                 * If there are no properties to change then nothing more to do
                 */
                if ((newProperties == null) && (existingClassification.getProperties() == null))
                {
                    auditLog.logMessage(methodName,
                                        GenericHandlersAuditCode.IGNORING_UNNECESSARY_CLASSIFICATION_UPDATE.getMessageDefinition(classificationTypeName,
                                                                                                                         beanEntity.getGUID(),
                                                                                                                         methodName,
                                                                                                                         userId));
                    return;
                }

                /*
                 * If nothing has changed in the properties then nothing to do
                 */
                if ((newProperties != null) && (newProperties.equals(existingClassification.getProperties())))
                {
                    auditLog.logMessage(methodName,
                                        GenericHandlersAuditCode.IGNORING_UNNECESSARY_CLASSIFICATION_UPDATE.getMessageDefinition(classificationTypeName,
                                                                                                                                 beanEntity.getGUID(),
                                                                                                                                 methodName,
                                                                                                                                 userId));
                    return;
                }

                repositoryHandler.reclassifyEntity(userId,
                                                   externalSourceGUID,
                                                   externalSourceName,
                                                   beanEntity.getGUID(),
                                                   beanGUIDParameterName,
                                                   beanGUIDTypeName,
                                                   classificationTypeGUID,
                                                   classificationTypeName,
                                                   existingClassification,
                                                   newProperties,
                                                   forLineage,
                                                   forDuplicateProcessing,
                                                   effectiveTime,
                                                   methodName);
            }

            if ((OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName.equals(classificationTypeName)) ||
                    (OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName.equals(classificationTypeName)))
            {
                super.synchronizeAnchorsZoneMembership(beanEntity.getGUID(),
                                                       beanGUIDParameterName,
                                                       beanGUIDTypeName,
                                                       forLineage,
                                                       forDuplicateProcessing,
                                                       effectiveTime,
                                                       methodName);
            }
        }
    }


    /**
     * Locate the requested classification in the supplied entity.
     *
     * @param beanEntity entity potentially containing the classification
     * @param classificationTypeName unique name of classification type
     */
    Classification getExistingClassification(EntitySummary beanEntity,
                                             String        classificationTypeName)
    {
        Classification  existingClassification  = null;

        if (beanEntity != null)
        {
            /*
             * Look to see if there is an existing classification
             */
            List<Classification> existingClassifications = beanEntity.getClassifications();
            if (existingClassifications != null)
            {
                for (Classification classification : existingClassifications)
                {
                    if (classification != null)
                    {
                        if (classificationTypeName.equals(classification.getName()))
                        {
                            existingClassification = classification;
                        }
                    }
                }
            }
        }

        return existingClassification;
    }


    /**
     * Remove the requested classification from the matching entity in the repository.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param beanGUID unique identifier of the entity in the repositories
     * @param beanGUIDParameterName parameter name that passed the beanGUID
     * @param beanGUIDTypeName type of bean
     * @param classificationTypeGUID unique identifier of classification type
     * @param classificationTypeName unique name of classification type
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException the classification name is null
     * @throws PropertyServerException a problem with the repositories
     * @throws UserNotAuthorizedException the user is not allowed to update the security tags
     */
    public void removeClassificationFromRepository(String       userId,
                                                   String       externalSourceGUID,
                                                   String       externalSourceName,
                                                   String       beanGUID,
                                                   String       beanGUIDParameterName,
                                                   String       beanGUIDTypeName,
                                                   String       classificationTypeGUID,
                                                   String       classificationTypeName,
                                                   boolean      forLineage,
                                                   boolean      forDuplicateProcessing,
                                                   Date         effectiveTime,
                                                   String       methodName) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(beanGUID, beanGUIDParameterName, methodName);

        EntityDetail  beanEntity = getEntityFromRepository(userId,
                                                           beanGUID,
                                                           beanGUIDParameterName,
                                                           beanGUIDTypeName,
                                                           null,
                                                           null,
                                                           forLineage,
                                                           forDuplicateProcessing,
                                                           effectiveTime,
                                                           methodName);

        if (beanEntity != null)
        {
            EntityDetail  anchorEntity = validateEntityAndAnchorForRead(userId,
                                                                        beanGUIDTypeName,
                                                                        beanEntity,
                                                                        beanGUIDParameterName,
                                                                        true,
                                                                        true,
                                                                        forLineage,
                                                                        forDuplicateProcessing,
                                                                        effectiveTime,
                                                                        methodName);

            if (anchorEntity != null)
            {
                securityVerifier.validateUserForAnchorDeclassify(userId,
                                                                 anchorEntity,
                                                                 classificationTypeName,
                                                                 repositoryHelper,
                                                                 serviceName,
                                                                 methodName);
            }
            else
            {
                securityVerifier.validateUserForElementDeclassify(userId,
                                                                  beanEntity,
                                                                  classificationTypeName,
                                                                  repositoryHelper,
                                                                  serviceName,
                                                                  methodName);
            }

            /*
             * Look to see if there is an existing classification
             */
            InstanceAuditHeader existingClassification = this.getExistingClassification(beanEntity, classificationTypeName);

            if (existingClassification != null)
            {
                repositoryHandler.declassifyEntity(userId,
                                                   externalSourceGUID,
                                                   externalSourceName,
                                                   beanEntity.getGUID(),
                                                   beanEntity,
                                                   beanGUIDParameterName,
                                                   beanGUIDTypeName,
                                                   classificationTypeGUID,
                                                   classificationTypeName,
                                                   existingClassification,
                                                   forLineage,
                                                   forDuplicateProcessing,
                                                   effectiveTime,
                                                   methodName);
            }

            if ((OpenMetadataType.OWNERSHIP_CLASSIFICATION.typeName.equals(classificationTypeName)) ||
                    (OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName.equals(classificationTypeName)))
            {
                super.synchronizeAnchorsZoneMembership(beanEntity.getGUID(),
                                                       beanGUIDParameterName,
                                                       beanGUIDTypeName,
                                                       forLineage,
                                                       forDuplicateProcessing,
                                                       effectiveTime,
                                                       methodName);
            }
        }
    }


    /**
     * Update the effectivity dates of a specific classification attached to a metadata element.
     * The effectivity dates control the visibility of the classification through specific APIs.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param beanGUID unique identifier of the entity in the repositories
     * @param beanGUIDParameterName parameter name that passed the beanGUID
     * @param beanGUIDTypeName type of bean
     * @param classificationTypeGUID unique identifier of classification type
     * @param classificationTypeName unique name of classification type
     * @param forLineage the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveFrom the date when this element is active - null for active now
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the user is not allowed to perform this action
     * @throws PropertyServerException a problem with the metadata store
     */
    public void updateClassificationEffectivityDates(String       userId,
                                                     String       externalSourceGUID,
                                                     String       externalSourceName,
                                                     String       beanGUID,
                                                     String       beanGUIDParameterName,
                                                     String       beanGUIDTypeName,
                                                     String       classificationTypeGUID,
                                                     String       classificationTypeName,
                                                     boolean      forLineage,
                                                     boolean      forDuplicateProcessing,
                                                     Date         effectiveFrom,
                                                     Date         effectiveTo,
                                                     Date         effectiveTime,
                                                     String       methodName) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(beanGUID, beanGUIDParameterName, methodName);

        EntityDetail  beanEntity = getEntityFromRepository(userId,
                                                           beanGUID,
                                                           beanGUIDParameterName,
                                                           beanGUIDTypeName,
                                                           null,
                                                           null,
                                                           forLineage,
                                                           forDuplicateProcessing,
                                                           effectiveTime,
                                                           methodName);

        EntityDetail  anchorEntity = validateEntityAndAnchorForRead(userId,
                                                                    beanGUIDTypeName,
                                                                    beanEntity,
                                                                    beanGUIDParameterName,
                                                                    true,
                                                                    true,
                                                                    forLineage,
                                                                    forDuplicateProcessing,
                                                                    effectiveTime,
                                                                    methodName);

        if (beanEntity != null)
        {
            Classification existingClassification = this.getExistingClassification(beanEntity, classificationTypeName);

            invalidParameterHandler.validateObject(existingClassification, classificationTypeName, methodName);

            InstanceProperties newProperties = existingClassification.getProperties();

            if (newProperties == null)
            {
                newProperties = new InstanceProperties();
            }

            newProperties = this.setUpEffectiveDates(newProperties, effectiveFrom, effectiveTo);

            /*
             * Check that the user is able to change the classification attached to the element.
             */
            if (anchorEntity != null)
            {
                securityVerifier.validateUserForAnchorClassify(userId,
                                                               anchorEntity,
                                                               classificationTypeName,
                                                               newProperties,
                                                               repositoryHelper,
                                                               serviceName,
                                                               methodName);
            }
            else
            {
                securityVerifier.validateUserForElementClassify(userId,
                                                                beanEntity,
                                                                classificationTypeName,
                                                                newProperties,
                                                                repositoryHelper,
                                                                serviceName,
                                                                methodName);
            }

            repositoryHandler.reclassifyEntity(userId,
                                               externalSourceGUID,
                                               externalSourceName,
                                               beanEntity.getGUID(),
                                               beanGUIDParameterName,
                                               beanGUIDTypeName,
                                               classificationTypeGUID,
                                               classificationTypeName,
                                               existingClassification,
                                               newProperties,
                                               forLineage,
                                               forDuplicateProcessing,
                                               effectiveTime,
                                               methodName);
        }
    }


    /**
     * Update the effectivity dates of a specific entity .
     * The effectivity dates control the visibility of the entity through specific APIs.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param beanGUID unique identifier of the entity in the repositories
     * @param beanGUIDParameterName parameter name that passed the beanGUID
     * @param beanGUIDTypeGUID type of bean
     * @param beanGUIDTypeName type of bean
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveFrom the date when this element is active - null for active now
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the user is not allowed to perform this action
     * @throws PropertyServerException a problem with the metadata store
     */
    public void updateBeanEffectivityDates(String       userId,
                                           String       externalSourceGUID,
                                           String       externalSourceName,
                                           String       beanGUID,
                                           String       beanGUIDParameterName,
                                           String       beanGUIDTypeGUID,
                                           String       beanGUIDTypeName,
                                           boolean      forLineage,
                                           boolean      forDuplicateProcessing,
                                           Date         effectiveFrom,
                                           Date         effectiveTo,
                                           Date         effectiveTime,
                                           String       methodName) throws InvalidParameterException,
                                                                           UserNotAuthorizedException,
                                                                           PropertyServerException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(beanGUID, beanGUIDParameterName, methodName);

        EntityDetail  beanEntity = getEntityFromRepository(userId,
                                                           beanGUID,
                                                           beanGUIDParameterName,
                                                           beanGUIDTypeName,
                                                           null,
                                                           null,
                                                           forLineage,
                                                           forDuplicateProcessing,
                                                           effectiveTime,
                                                           methodName);

        EntityDetail  anchorEntity = validateEntityAndAnchorForRead(userId,
                                                                    beanGUIDTypeName,
                                                                    beanEntity,
                                                                    beanGUIDParameterName,
                                                                    true,
                                                                    true,
                                                                    forLineage,
                                                                    forDuplicateProcessing,
                                                                    effectiveTime,
                                                                    methodName);

        if (beanEntity != null)
        {
            InstanceProperties newProperties = this.setUpEffectiveDates(beanEntity.getProperties(), effectiveFrom, effectiveTo);

            /*
             * Check that the user is able to update the element.
             */
            this.validatePropertiesUpdate(userId, beanEntity, anchorEntity, newProperties, methodName);

            repositoryHandler.updateEntityProperties(userId,
                                                     externalSourceGUID,
                                                     externalSourceName,
                                                     beanEntity.getGUID(),
                                                     beanEntity,
                                                     beanGUIDTypeGUID,
                                                     beanGUIDTypeName,
                                                     newProperties,
                                                     methodName);
        }
    }


    /**
     * Remove the properties that the named type (and its supertypes) no longer define.  The properties are
     * returned unchanged if the type is not known, or none are undefined.  Package-private for unit testing.
     *
     * @param existingProperties properties from the repository (may be null)
     * @param instanceTypeName name of the instance's type (may be null)
     * @param methodName calling method
     * @return properties holding only the attributes the type defines
     */
    InstanceProperties removeUndefinedProperties(InstanceProperties existingProperties,
                                                 String             instanceTypeName,
                                                 String             methodName)
    {
        if ((existingProperties == null) || (existingProperties.getInstanceProperties() == null) || (instanceTypeName == null))
        {
            return existingProperties;
        }

        TypeDef typeDef = repositoryHelper.getTypeDefByName(serviceName, instanceTypeName);

        if (typeDef == null)
        {
            return existingProperties;
        }

        Set<String>            definedPropertyNames = new HashSet<>();
        List<TypeDefAttribute> typeDefAttributes    = repositoryHelper.getAllPropertiesForTypeDef(serviceName, typeDef, methodName);

        if (typeDefAttributes != null)
        {
            for (TypeDefAttribute typeDefAttribute : typeDefAttributes)
            {
                if (typeDefAttribute != null)
                {
                    definedPropertyNames.add(typeDefAttribute.getAttributeName());
                }
            }
        }

        /*
         * getInstanceProperties returns a copy, so the properties are removed through setProperty.
         */
        for (String propertyName : existingProperties.getInstanceProperties().keySet())
        {
            if ((propertyName != null) && (! definedPropertyNames.contains(propertyName)))
            {
                existingProperties.setProperty(propertyName, null);
            }
        }

        return existingProperties;
    }


    /**
     * Create the new properties to hand to the repository helper based on the supplied properties,
     * existing properties and whether this is a merge update or not.
     * The effectivity dates are always preserved unless they are over-written by the caller.  If they need clearing then use the separate call.
     *
     * @param isMergeUpdate should the supplied updateProperties be merged with existing properties (true) by replacing just the properties with
     *                      matching names, or should the entire properties of the instance be replaced?
     * <br>
     * On a merge update, an existing property that the instance's type no longer defines is dropped.  An attribute
     * can be removed from an open metadata type (for example, NotificationType's notificationInterval in release
     * 6.3) while instances stored earlier still hold a value for it; carried forward, that value would fail the
     * repository's validation and make the instance impossible to update.  Supplied properties are not filtered,
     * so a caller that names an unknown property is still told.
     *
     * @param isMergeUpdate should the supplied updateProperties be merged with existing properties (true) by replacing just the properties with
     *                      matching names, or should the entire properties of the instance be replaced?
     * @param suppliedProperties properties from the caller
     * @param existingProperties properties from the repository
     * @param instanceTypeName name of the instance's type - used to drop existing properties it no longer defines
     * @param methodName calling method
     * @return properties to store
     */
    private InstanceProperties setUpNewProperties(boolean            isMergeUpdate,
                                                  InstanceProperties suppliedProperties,
                                                  InstanceProperties existingProperties,
                                                  String             instanceTypeName,
                                                  String             methodName)
    {
        /*
         * Sort out the properties
         */
        InstanceProperties newProperties;

        if (isMergeUpdate)
        {
            newProperties = this.removeUndefinedProperties(existingProperties, instanceTypeName, methodName);

            if (newProperties == null)
            {
                newProperties = suppliedProperties;
            }
            else if (suppliedProperties != null)
            {
                Map<String, InstancePropertyValue>  propertyMap = suppliedProperties.getInstanceProperties();

                for (String propertyName : propertyMap.keySet())
                {
                    if (propertyName != null)
                    {
                        newProperties.setProperty(propertyName, propertyMap.get(propertyName));
                    }
                }

                if (suppliedProperties.getEffectiveFromTime() != null)
                {
                    newProperties.setEffectiveFromTime(suppliedProperties.getEffectiveFromTime());
                }

                if (suppliedProperties.getEffectiveToTime() != null)
                {
                    newProperties.setEffectiveToTime(suppliedProperties.getEffectiveToTime());
                }
            }
        }
        else
        {
            newProperties = suppliedProperties;

            /*
             * Preserve the effectivity dates even though the properties are being replaced.
             */
            if (existingProperties != null)
            {
                if (existingProperties.getEffectiveFromTime() != null)
                {
                    newProperties.setEffectiveFromTime(existingProperties.getEffectiveFromTime());
                }
                if (existingProperties.getEffectiveToTime() != null)
                {
                    newProperties.setEffectiveToTime(existingProperties.getEffectiveToTime());
                }
            }
        }

        return newProperties;
    }


    /**
     * Retrieve a map of entities.
     *
     * @param userId calling users
     * @param typeGUID unique identifier of the type to search for
     * @param conditions list of anchor guid as search conditions
     * @param forLineage             the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName       calling method
     * @return map of anchor entity guid to anchor entities - empty map if nothing received
     */
    private Map<String, EntityDetail> getEntityList(String                  userId,
                                                    String                  typeGUID,
                                                    List<PropertyCondition> conditions,
                                                    boolean                 forLineage,
                                                    boolean                 forDuplicateProcessing,
                                                    Date                    effectiveTime,
                                                    String                  methodName)
    {
        Map<String, EntityDetail> retrievedAnchors = new HashMap<>();

        if (!conditions.isEmpty())
        {
            SearchProperties searchProperties = new SearchProperties();

            searchProperties.setConditions(conditions);
            searchProperties.setMatchCriteria(MatchCriteria.ANY);

            try
            {
                List<EntityDetail> retrievedEntities = repositoryHandler.findEntities(userId,
                                                                                      typeGUID,
                                                                                      null,
                                                                                      searchProperties,
                                                                                      null,
                                                                                      null,
                                                                                      null,
                                                                                      null,
                                                                                      SequencingOrder.GUID,
                                                                                      forLineage,
                                                                                      forDuplicateProcessing,
                                                                                      0,
                                                                                      invalidParameterHandler.getMaxPagingSize(),
                                                                                      effectiveTime,
                                                                                      methodName);

                if (retrievedEntities != null)
                {
                    for (EntityDetail entity : retrievedEntities)
                    {
                        if (entity != null)
                        {
                            retrievedAnchors.put(entity.getGUID(), entity);
                        }
                    }
                }
            }
            catch (Exception error)
            {
                auditLog.logMessage(methodName, GenericHandlersAuditCode.FAILED_TO_RETRIEVE_ENTITIES.getMessageDefinition(methodName,
                                                                                                                          error.getClass().getName(),
                                                                                                                          error.getMessage()));
            }
        }

        return retrievedAnchors;
    }



    /**
     * Validates that the unique property is not already in use across all types that contain the unique property.
     *
     * @param entityGUID existing entity (or null if this is a create method)
     * @param entityTypeName the unique name of the type of the entity
     * @param uniqueParameterValue the value of the unique parameter
     * @param uniqueParameterName the name of the unique parameter
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method for exceptions and error messages
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem accessing the properties in the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void validateUniqueProperty(String entityGUID,
                                       String entityTypeName,
                                       String uniqueParameterValue,
                                       String uniqueParameterName,
                                       Date   effectiveTime,
                                       String methodName) throws InvalidParameterException,
                                                                 PropertyServerException,
                                                                 UserNotAuthorizedException
    {
        List<String> propertyNames = new ArrayList<>();
        propertyNames.add(uniqueParameterName);

        String owningEntityTypeGUID = null;
        String owningEntityTypeName = null;

        String entityTypeNameToCheck = entityTypeName;
        while (owningEntityTypeGUID == null)
        {
            TypeDef potentialOwningEntityTypeDef = repositoryHelper.getTypeDefByName(methodName, entityTypeNameToCheck);
            List<TypeDefAttribute> typeDefAttributes = potentialOwningEntityTypeDef.getPropertiesDefinition();
            if (typeDefAttributes != null && !typeDefAttributes.isEmpty())
            {
                for (TypeDefAttribute typeDefAttribute:typeDefAttributes)
                {
                    if (typeDefAttribute.isUnique() && typeDefAttribute.getAttributeName().equals(uniqueParameterName))
                    {
                        owningEntityTypeGUID = potentialOwningEntityTypeDef.getGUID();
                        owningEntityTypeName = potentialOwningEntityTypeDef.getName();
                        break;
                    }
                }
            }

            TypeDefLink superTypeDefLink = potentialOwningEntityTypeDef.getSuperType();

            if (superTypeDefLink != null)
            {
                entityTypeNameToCheck = superTypeDefLink.getName();
            }
            else
            {
                // Should not happen. Log?
                break;
            }
        }

        /*
         * This is a lineage read so that an entity with the Promise classification (a placeholder for a real-world
         * counterpart that has not been delivered yet) still reserves its unique name.  An entity with the Memento
         * classification (whose real-world counterpart has gone) is excluded by name and so does not.
         */
        List<EntityDetail> existingEntities = this.getEntitiesByValue(localServerUserId,
                                                                      uniqueParameterValue,
                                                                      uniqueParameterName,
                                                                      owningEntityTypeGUID,
                                                                      owningEntityTypeName,
                                                                      propertyNames,
                                                                      true,
                                                                      false,
                                                                      null,
                                                                      OpenMetadataType.MEMENTO_CLASSIFICATION.typeName,
                                                                      null,
                                                                      null,
                                                                      SequencingOrder.CREATION_DATE_RECENT,
                                                                      null,
                                                                      true,
                                                                      false,
                                                                      0,
                                                                      invalidParameterHandler.getMaxPagingSize(),
                                                                      effectiveTime,
                                                                      methodName);

        if ((existingEntities != null) && (! existingEntities.isEmpty()))
        {
            if (entityGUID != null)
            {
                for (EntityDetail existingEntity : existingEntities)
                {
                    if ((existingEntity != null) && (! entityGUID.equals(existingEntity.getGUID())))
                    {
                        invalidParameterHandler.throwUniqueNameInUse(uniqueParameterValue,
                                                                     uniqueParameterName,
                                                                     entityTypeName,
                                                                     serviceName,
                                                                     methodName);
                    }
                }
            }
            else
            {
                invalidParameterHandler.throwUniqueNameInUse(uniqueParameterValue,
                                                             uniqueParameterName,
                                                             entityTypeName,
                                                             serviceName,
                                                             methodName);
            }
        }
    }


    /**
     * Validate that new properties for an entity do not have unique properties that clash with other instances.
     *
     * @param entityGUID unique identifier of the entity to be updated (or null for a new entity).
     * @param entityTypeName the unique name of the type of the entity
     * @param newProperties properties to test
     * @param effectiveTime  the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method for exceptions and error messages
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem accessing the properties in the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    private void validateUniqueProperties(String             entityGUID,
                                          String             entityTypeName,
                                          InstanceProperties newProperties,
                                          Date               effectiveTime,
                                          String             methodName) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        InstanceProperties uniqueProperties = repositoryHelper.getUniqueProperties(serviceName,
                                                                                   entityTypeName,
                                                                                   newProperties);

        if ((uniqueProperties != null) && (uniqueProperties.getPropertyCount() > 0))
        {
            Iterator<String> uniquePropertyNames = uniqueProperties.getPropertyNames();

            if (uniquePropertyNames != null)
            {
                while (uniquePropertyNames.hasNext())
                {
                    String uniquePropertyName = uniquePropertyNames.next();

                    if (uniquePropertyName != null)
                    {
                        /*
                         * This code assumes that the unique property is a string - which is fine for all current open metadata types.
                         */
                        InstancePropertyValue uniquePropertyValue = uniqueProperties.getPropertyValue(uniquePropertyName);

                        validateUniqueProperty(entityGUID,
                                               entityTypeName,
                                               uniquePropertyValue.valueAsString(),
                                               uniquePropertyName,
                                               effectiveTime,
                                               methodName);
                    }
                }
            }
        }
    }


    /**
     * Validate that the user has permission to create a new entity
     *
     * @param userId           userId of the user making the request.
     * @param entityTypeGUID unique identifier of the type of entity to create
     * @param entityTypeName unique name of the type of entity to create
     * @param newProperties properties for new entity
     * @param classifications classifications for new entity
     * @param instanceStatus status for new entity
     * @param effectiveTime the time that the retrieved elements must be effective for
     * @param methodName calling method
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem adding the asset properties to the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    void validateNewEntityRequest(String               userId,
                                  String               entityTypeGUID,
                                  String               entityTypeName,
                                  InstanceProperties   newProperties,
                                  List<Classification> classifications,
                                  InstanceStatus       instanceStatus,
                                  Date                 effectiveTime,
                                  String               methodName) throws InvalidParameterException,
                                                                          PropertyServerException,
                                                                          UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);

        validateUniqueProperties(null, entityTypeName, newProperties, effectiveTime, methodName);

        securityVerifier.validateUserForElementCreate(userId,
                                                      entityTypeGUID,
                                                      entityTypeName,
                                                      newProperties,
                                                      classifications,
                                                      instanceStatus,
                                                      repositoryHelper,
                                                      serviceName,
                                                      methodName);
    }


    /**
     * Create a new entity in the repository assuming all parameters are ok.
     *
     * @param userId           userId of the user making the request.
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param entityTypeGUID unique identifier of the type of entity to create
     * @param entityTypeName unique name of the type of entity to create
     * @param propertyBuilder builder pre-populated with the properties and classifications of the new entity
     * @param isOwnAnchor flag to indicate if the new entity should be anchored to itself
     * @param anchorGUID optional anchor guid
     * @param anchorScopeGUIDs unique identifiers of the scope of this element
     * @param effectiveTime the time that the retrieved elements must be effective for
     * @param methodName calling method
     * @return unique identifier of new entity
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem adding the properties to the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String createBeanInRepository(String                        userId,
                                         String                        externalSourceGUID,
                                         String                        externalSourceName,
                                         String                        entityTypeGUID,
                                         String                        entityTypeName,
                                         OpenMetadataAPIGenericBuilder propertyBuilder,
                                         boolean                       isOwnAnchor,
                                         String                        anchorGUID,
                                         List<String>                  anchorScopeGUIDs,
                                         Date                          effectiveTime,
                                         String                        methodName) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        return this.createBeanInRepository(userId,
                                           externalSourceGUID,
                                           externalSourceName,
                                           entityTypeGUID,
                                           entityTypeName,
                                           propertyBuilder,
                                           isOwnAnchor,
                                           anchorGUID,
                                           anchorScopeGUIDs,
                                           false,
                                           effectiveTime,
                                           methodName);
    }


    /**
     * Create a new entity in the repository assuming all parameters are ok.
     *
     * @param userId           userId of the user making the request.
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param entityTypeGUID unique identifier of the type of entity to create
     * @param entityTypeName unique name of the type of entity to create
     * @param propertyBuilder builder pre-populated with the properties and classifications of the new entity
     * @param isOwnAnchor flag to indicate if the new entity should be anchored to itself
     * @param anchorGUID optional anchor guid
     * @param anchorScopeGUIDs unique identifiers of the scope of this element
     * @param validateAnchor should the user be checked for permission to add a member to the anchor?  It is not when the server creates the element as a
     *                       result of another request, such as running a governance action process
     * @param effectiveTime the time that the retrieved elements must be effective for
     * @param methodName calling method
     * @return unique identifier of new entity
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem adding the properties to the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String createBeanInRepository(String                        userId,
                                         String                        externalSourceGUID,
                                         String                        externalSourceName,
                                         String                        entityTypeGUID,
                                         String                        entityTypeName,
                                         OpenMetadataAPIGenericBuilder propertyBuilder,
                                         boolean                       isOwnAnchor,
                                         String                        anchorGUID,
                                         List<String>                  anchorScopeGUIDs,
                                         boolean                       validateAnchor,
                                         Date                          effectiveTime,
                                         String                        methodName) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);

        /*
         * The governance zones are moderated by the security verifier.
         */
        List<String> governanceZones = securityVerifier.getDefaultZones(propertyBuilder.getInitialGovernanceZones(), userId, entityTypeName, methodName);

        /*
         * The anchor element that the new entity is attached to, if any.  Its creation is reported as a change to
         * the anchor element's attachments.
         */
        EntityDetail newEntityAnchor = null;

        if (isOwnAnchor)
        {
            /*
             * A null anchorGUID meant that the element is its own Anchor.  The default governance zones are set up in
             * both the Anchors classification and the ZoneMembership classification.
             */
            propertyBuilder.setAnchors(userId, null, entityTypeName, this.getDomainName(entityTypeName), anchorScopeGUIDs, governanceZones, methodName);
            propertyBuilder.setGovernanceZones(userId, governanceZones, methodName);
        }
        else if ((anchorGUID != null) || (propertyBuilder.isClassificationSet(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName)))
        {
            /*
             * The caller has requested that an anchor classification be applied.
             */
            if (anchorGUID == null)
            {
                Classification anchorClassification = propertyBuilder.getClassification(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName);

                anchorGUID = repositoryHelper.getStringProperty(serviceName,
                                                                OpenMetadataProperty.ANCHOR_GUID.name,
                                                                anchorClassification.getProperties(),
                                                                methodName);
            }

            /*
             * The new entity is going to be its own anchor.  Make sure it is set up correctly.
             */
            if (anchorGUID == null)
            {
                propertyBuilder.setAnchors(userId,
                                           null,
                                           entityTypeName,
                                           this.getDomainName(entityTypeName),
                                           anchorScopeGUIDs,
                                           governanceZones,
                                           methodName);
            }
            else
            {
                /*
                 * The new entity is going to be anchored to another element.  The caller must have permission
                 * to access the anchor entity to add an anchored element to it.
                 */
                final String anchorGUIDParameterName = "anchorGUID";
                EntityDetail anchorEntity = this.getEntityFromRepository(userId,
                                                                         anchorGUID,
                                                                         anchorGUIDParameterName,
                                                                         OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                         null,
                                                                         null,
                                                                         false,
                                                                         false,
                                                                         null,
                                                                         effectiveTime,
                                                                         false,
                                                                         methodName);

                newEntityAnchor = anchorEntity;

                if (anchorEntity != null)
                {
                    if (validateAnchor)
                    {
                        this.validateAnchorMemberCreate(userId, anchorEntity, entityTypeGUID, entityTypeName, methodName);
                    }

                    /*
                     * Make sure the anchors classification includes the zome membership for the anchor.
                     */
                    Classification zoneMembership = null;

                    if (anchorEntity.getClassifications() != null)
                    {
                        for (Classification classification : anchorEntity.getClassifications())
                        {
                            if (classification.getType().getTypeDefName().equals(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName))
                            {
                                zoneMembership = classification;
                                break;
                            }
                        }
                    }

                    List<String> anchorZones = null;
                    if ((zoneMembership != null) && (zoneMembership.getProperties() != null))
                    {
                        anchorZones = repositoryHelper.getStringArrayProperty(serviceName,
                                                                              OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                              zoneMembership.getProperties(),
                                                                              methodName);

                    }

                    if ((anchorZones == null) || (anchorZones.isEmpty()))
                    {
                        /*
                         * An anchor that is itself anchored to another element has no ZoneMembership classification
                         * of its own.  Its effective zones are in its Anchors classification, copied from its own anchor.
                         */
                        anchorZones = this.getEffectiveZoneMembership(anchorEntity, methodName);
                    }

                    /*
                     * With no scope of its own, the new element takes its anchor's scope.
                     */
                    List<String> newAnchorScopeGUIDs = anchorScopeGUIDs;

                    if (newAnchorScopeGUIDs == null)
                    {
                        newAnchorScopeGUIDs = this.getAnchorScopeGUIDFromAnchorsClassification(anchorEntity, methodName);
                    }

                    propertyBuilder.setAnchors(userId, anchorEntity.getGUID(),
                                               anchorEntity.getType().getTypeDefName(),
                                               this.getDomainName(anchorEntity.getType().getTypeDefName()),
                                               newAnchorScopeGUIDs,
                                               anchorZones,
                                               this.getEffectiveOwnership(anchorEntity, methodName),
                                               methodName);

                    /*
                     * If the caller has added overriding zones, then ensure they are also included.
                     */
                    if (propertyBuilder.getInitialGovernanceZones() != null)
                    {
                        propertyBuilder.setGovernanceZones(userId, governanceZones, methodName);
                    }
                }
                else
                {
                    /*
                     * The anchor entity is not available.  This should not happen as an exception is thrown
                     * if the guid is invalid or the caller does not have access.  This exception is to make sure
                     * the creation does not happen.
                     */
                    invalidParameterHandler.throwUnknownElement(userId,
                                                                anchorGUID,
                                                                OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                serviceName,
                                                                serverName,
                                                                methodName);
                }
            }
        }
        else
        {
            /*
             * No anchor is requested; just set up governance zones
             */
            propertyBuilder.setGovernanceZones(userId, governanceZones, methodName);
        }

        validateNewEntityRequest(userId,
                                 entityTypeGUID,
                                 entityTypeName,
                                 propertyBuilder.getInstanceProperties(methodName),
                                 propertyBuilder.getEntityClassifications(),
                                 InstanceStatus.ACTIVE,
                                 effectiveTime,
                                 methodName);

        String entityGUID = repositoryHandler.createEntity(userId,
                                                           entityTypeGUID,
                                                           entityTypeName,
                                                           externalSourceGUID,
                                                           externalSourceName,
                                                           propertyBuilder.getInstanceProperties(methodName),
                                                           propertyBuilder.getEntityClassifications(),
                                                           InstanceStatus.ACTIVE,
                                                           methodName);


        if (this.isObservedAnchorType(entityTypeName))
        {
            auditLog.logMessage(assetActionDescription,
                                OpenMetadataObservabilityAuditCode.ANCHOR_ACTIVITY_CREATE.getMessageDefinition(userId,
                                                                                                              entityTypeName,
                                                                                                              entityGUID,
                                                                                                              methodName,
                                                                                                              serviceName));
        }
        else
        {
            this.logAttachmentActivity(userId, entityTypeName, entityGUID, newEntityAnchor, false, methodName);
        }

        return entityGUID;
    }


    /**
     * Update one or more properties in the requested entity.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param entityGUID unique identifier of object to update
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param entityTypeGUID unique identifier of the entity's type
     * @param entityTypeName unique name of the entity's type
     * @param propertyName name of bean property to update
     * @param propertyValue new value for bean property
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem updating the properties tin the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void updateBeanPropertyInRepository(String  userId,
                                               String  externalSourceGUID,
                                               String  externalSourceName,
                                               String  entityGUID,
                                               String  entityGUIDParameterName,
                                               String  entityTypeGUID,
                                               String  entityTypeName,
                                               String  propertyName,
                                               String  propertyValue,
                                               boolean forLineage,
                                               boolean forDuplicateProcessing,
                                               Date    effectiveTime,
                                               String  methodName) throws InvalidParameterException,
                                                                          PropertyServerException,
                                                                          UserNotAuthorizedException
    {
        final String propertyParameterName = "propertyValue";
        final String propertyNameParameterName = "propertyName";

        invalidParameterHandler.validateName(propertyName, propertyNameParameterName, methodName);
        invalidParameterHandler.validateObject(propertyValue, propertyParameterName, methodName);

        InstanceProperties properties = repositoryHelper.addStringPropertyToInstance(serviceName, null, propertyName, propertyValue, methodName);

        this.updateBeanInRepository(userId,
                                    externalSourceGUID,
                                    externalSourceName,
                                    entityGUID,
                                    entityGUIDParameterName,
                                    entityTypeGUID,
                                    entityTypeName,
                                    forLineage,
                                    forDuplicateProcessing,
                                    properties,
                                    true,
                                    effectiveTime,
                                    methodName);
    }


    /**
     * Update one or more properties in the requested entity.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param entityGUID unique identifier of object to update
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param entityTypeGUID unique identifier of the entity's type
     * @param entityTypeName unique name of the entity's type
     * @param properties object containing the properties for the repository instances based on the properties of the bean
     * @param isMergeUpdate should the supplied properties be merged with existing properties (true) only replacing the properties with
     *                      matching names, or should the entire properties of the instance be replaced?
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem updating the properties in the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void updateBeanInRepository(String             userId,
                                       String             externalSourceGUID,
                                       String             externalSourceName,
                                       String             entityGUID,
                                       String             entityGUIDParameterName,
                                       String             entityTypeGUID,
                                       String             entityTypeName,
                                       InstanceProperties properties,
                                       boolean            isMergeUpdate,
                                       String             methodName) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        this.updateBeanInRepository(userId,
                                    externalSourceGUID,
                                    externalSourceName,
                                    entityGUID,
                                    entityGUIDParameterName,
                                    entityTypeGUID,
                                    entityTypeName,
                                    false,
                                    false,
                                    properties,
                                    isMergeUpdate,
                                    new Date(),
                                    methodName);
    }


    /**
     * Update one or more updateProperties in the requested entity.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param entityGUID unique identifier of object to update
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param entityTypeGUID unique identifier of the entity's type
     * @param entityTypeName unique name of the entity's type
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param updateProperties object containing the properties
     * @param isMergeUpdate should the supplied properties be merged with existing properties (true) by replacing just the properties with
     *                      matching names, or should the entire properties of the instance be replaced?
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return boolean - true if an update occurred
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem adding the new properties to the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public boolean updateBeanInRepository(String             userId,
                                          String             externalSourceGUID,
                                          String             externalSourceName,
                                          String             entityGUID,
                                          String             entityGUIDParameterName,
                                          String             entityTypeGUID,
                                          String             entityTypeName,
                                          boolean            forLineage,
                                          boolean            forDuplicateProcessing,
                                          InstanceProperties updateProperties,
                                          boolean            isMergeUpdate,
                                          Date               effectiveTime,
                                          String             methodName) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        EntityDetail startingEntity = repositoryHandler.getEntityByGUID(userId,
                                                                        entityGUID,
                                                                        entityGUIDParameterName,
                                                                        entityTypeName,
                                                                        forLineage,
                                                                        forDuplicateProcessing,
                                                                        effectiveTime,
                                                                        methodName);

        return updateBeanInRepository(userId,
                                      externalSourceGUID,
                                      externalSourceName,
                                      startingEntity,
                                      entityGUIDParameterName,
                                      entityTypeGUID,
                                      entityTypeName,
                                      forLineage,
                                      forDuplicateProcessing,
                                      updateProperties,
                                      isMergeUpdate,
                                      effectiveTime,
                                      methodName);
    }


    /**
     * Update one or more updateProperties in the requested entity.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param originalEntity unique identifier of object to update
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param entityTypeGUID unique identifier of the entity's type
     * @param entityTypeName unique name of the entity's type
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param updateProperties object containing the properties
     * @param isMergeUpdate should the supplied properties be merged with existing properties (true) by replacing just the properties with
     *                      matching names, or should the entire properties of the instance be replaced?
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return boolean - true if an update occurred
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem adding the new properties to the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public boolean updateBeanInRepository(String             userId,
                                          String             externalSourceGUID,
                                          String             externalSourceName,
                                          EntityDetail       originalEntity,
                                          String             entityGUIDParameterName,
                                          String             entityTypeGUID,
                                          String             entityTypeName,
                                          boolean            forLineage,
                                          boolean            forDuplicateProcessing,
                                          InstanceProperties updateProperties,
                                          boolean            isMergeUpdate,
                                          Date               effectiveTime,
                                          String             methodName) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);

        if ((originalEntity != null) && (originalEntity.getType() != null))
        {
            EntityDetail anchorEntity = this.validateEntityAndAnchorForRead(userId,
                                                                            entityTypeName,
                                                                            originalEntity,
                                                                            entityGUIDParameterName,
                                                                            true,
                                                                            true,
                                                                            forLineage,
                                                                            forDuplicateProcessing,
                                                                            effectiveTime,
                                                                            methodName);

            /*
             * Sort out the properties
             */
            InstanceProperties newProperties = setUpNewProperties(isMergeUpdate,
                                                                  updateProperties,
                                                                  originalEntity.getProperties(),
                                                                  (originalEntity.getType() == null) ? null : originalEntity.getType().getTypeDefName(),
                                                                  methodName);

            /*
             * If there are no properties to change then nothing more to do
             */
            if ((newProperties == null) && (originalEntity.getProperties() == null))
            {
                auditLog.logMessage(methodName,
                                    GenericHandlersAuditCode.IGNORING_UNNECESSARY_ENTITY_UPDATE.getMessageDefinition(originalEntity.getType().getTypeDefName(),
                                                                                                                     originalEntity.getGUID(),
                                                                                                                     methodName,
                                                                                                                     userId));
                return false;
            }

            /*
             * If nothing has changed in the properties then nothing to do
             */
            if ((newProperties != null) && (newProperties.equals(originalEntity.getProperties())))
            {
                auditLog.logMessage(methodName,
                                    GenericHandlersAuditCode.IGNORING_UNNECESSARY_ENTITY_UPDATE.getMessageDefinition(originalEntity.getType().getTypeDefName(),
                                                                                                                     originalEntity.getGUID(),
                                                                                                                     methodName,
                                                                                                                     userId));

                return false;
            }

            /*
             * Validate that any changes to the unique properties do not clash with other entities.
             */
            validateUniqueProperties(originalEntity.getGUID(),
                                     entityTypeName,
                                     updateProperties,
                                     effectiveTime,
                                     methodName);

            /*
             * Check that the user is able to update the element.  The permission needed depends on which properties are changing.
             */
            this.validatePropertiesUpdate(userId, originalEntity, anchorEntity, newProperties, methodName);

            repositoryHandler.updateEntityProperties(userId,
                                                     externalSourceGUID,
                                                     externalSourceName,
                                                     originalEntity.getGUID(),
                                                     originalEntity,
                                                     entityTypeGUID,
                                                     entityTypeName,
                                                     newProperties,
                                                     methodName);

            if (this.isObservedAnchorType(originalEntity.getType().getTypeDefName()))
            {
                auditLog.logMessage(assetActionDescription,
                                    OpenMetadataObservabilityAuditCode.ANCHOR_ACTIVITY_UPDATE.getMessageDefinition(userId,
                                                                                                                  originalEntity.getType().getTypeDefName(),
                                                                                                                  originalEntity.getGUID(),
                                                                                                                  methodName,
                                                                                                                  serviceName));
            }
        }
        else
        {
            String entityGUID = "<null>";

            if (originalEntity != null)
            {
                entityGUID = originalEntity.getGUID();
            }
            invalidParameterHandler.throwUnknownElement(userId,
                                                        entityGUID,
                                                        entityTypeName,
                                                        serviceName,
                                                        serverName,
                                                        methodName);
        }

        return true;
    }


    /**
     * Change the unique identifier of an entity.  This is used if two different entities are discovered to have the
     * same unique identifier.  The request is passed to the repository that is the home of the entity.
     *
     * @param userId calling user
     * @param entityGUID current unique identifier of the entity
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param entityTypeName expected type of the entity
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param newEntityGUID new unique identifier for the entity
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem communicating with the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void reIdentifyBeanInRepository(String  userId,
                                           String  entityGUID,
                                           String  entityGUIDParameterName,
                                           String  entityTypeName,
                                           boolean forLineage,
                                           boolean forDuplicateProcessing,
                                           String  newEntityGUID,
                                           Date    effectiveTime,
                                           String  methodName) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException
    {
        final String newEntityGUIDParameterName = "newEntityGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(newEntityGUID, newEntityGUIDParameterName, methodName);

        EntityDetail originalEntity = this.getEntityFromRepository(userId,
                                                                   entityGUID,
                                                                   entityGUIDParameterName,
                                                                   entityTypeName,
                                                                   null,
                                                                   null,
                                                                   forLineage,
                                                                   forDuplicateProcessing,
                                                                   effectiveTime,
                                                                   methodName);

        if ((originalEntity != null) && (originalEntity.getType() != null))
        {
            this.validateControlUpdate(userId, originalEntity, methodName);

            repositoryHandler.reIdentifyEntity(userId,
                                               originalEntity.getGUID(),
                                               entityGUIDParameterName,
                                               originalEntity.getType().getTypeDefGUID(),
                                               originalEntity.getType().getTypeDefName(),
                                               newEntityGUID,
                                               methodName);
        }
    }


    /**
     * Change the type of an entity.  Typically, this action is taken to move an entity's type to either a supertype
     * (so the subtype can be deleted) or a new subtype (so additional properties can be added).  The request is passed
     * to the repository that is the home of the entity.
     *
     * @param userId calling user
     * @param entityGUID unique identifier of the entity to change
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param entityTypeName expected type of the entity
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param newTypeName name of the new type for the entity
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem communicating with the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void reTypeBeanInRepository(String  userId,
                                       String  entityGUID,
                                       String  entityGUIDParameterName,
                                       String  entityTypeName,
                                       boolean forLineage,
                                       boolean forDuplicateProcessing,
                                       String  newTypeName,
                                       Date    effectiveTime,
                                       String  methodName) throws InvalidParameterException,
                                                                  PropertyServerException,
                                                                  UserNotAuthorizedException
    {
        final String newTypeNameParameterName = "newTypeName";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(newTypeName, newTypeNameParameterName, methodName);

        TypeDef newTypeDef = invalidParameterHandler.validateTypeDefName(newTypeName,
                                                                         OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                         serviceName,
                                                                         methodName,
                                                                         repositoryHelper);

        EntityDetail originalEntity = this.getEntityFromRepository(userId,
                                                                   entityGUID,
                                                                   entityGUIDParameterName,
                                                                   entityTypeName,
                                                                   null,
                                                                   null,
                                                                   forLineage,
                                                                   forDuplicateProcessing,
                                                                   effectiveTime,
                                                                   methodName);

        if ((originalEntity != null) && (originalEntity.getType() != null))
        {
            this.validateControlUpdate(userId, originalEntity, methodName);

            repositoryHandler.reTypeEntity(userId,
                                           originalEntity.getGUID(),
                                           entityGUIDParameterName,
                                           this.getTypeDefSummary(originalEntity.getType()),
                                           newTypeDef,
                                           methodName);
        }
    }


    /**
     * Change the home repository of an entity.  This action is taken, for example, if the original home repository
     * becomes permanently unavailable, or if the user community updating this entity moves to working from a
     * different repository in the open metadata repository cohort.
     *
     * @param userId calling user
     * @param entityGUID unique identifier of the entity to change
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param entityTypeName expected type of the entity
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param newHomeMetadataCollectionId unique identifier for the new home metadata collection/repository
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem communicating with the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void reHomeBeanInRepository(String  userId,
                                       String  entityGUID,
                                       String  entityGUIDParameterName,
                                       String  entityTypeName,
                                       boolean forLineage,
                                       boolean forDuplicateProcessing,
                                       String  newHomeMetadataCollectionId,
                                       String  newHomeMetadataCollectionName,
                                       Date    effectiveTime,
                                       String  methodName) throws InvalidParameterException,
                                                                  PropertyServerException,
                                                                  UserNotAuthorizedException
    {
        final String newHomeParameterName = "newHomeMetadataCollectionId";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(newHomeMetadataCollectionId, newHomeParameterName, methodName);

        EntityDetail originalEntity = this.getEntityFromRepository(userId,
                                                                   entityGUID,
                                                                   entityGUIDParameterName,
                                                                   entityTypeName,
                                                                   null,
                                                                   null,
                                                                   forLineage,
                                                                   forDuplicateProcessing,
                                                                   effectiveTime,
                                                                   methodName);

        if ((originalEntity != null) && (originalEntity.getType() != null))
        {
            this.validateControlUpdate(userId, originalEntity, methodName);

            repositoryHandler.reHomeEntity(userId,
                                           originalEntity.getGUID(),
                                           entityGUIDParameterName,
                                           originalEntity.getType().getTypeDefGUID(),
                                           originalEntity.getType().getTypeDefName(),
                                           originalEntity.getMetadataCollectionId(),
                                           newHomeMetadataCollectionId,
                                           newHomeMetadataCollectionName,
                                           methodName);
        }
    }


    /**
     * Change the unique identifier of a relationship.  This is used if two different relationships are discovered to
     * have the same unique identifier.  The request is passed to the repository that is the home of the relationship.
     *
     * @param userId calling user
     * @param relationshipGUID current unique identifier of the relationship
     * @param relationshipGUIDParameterName name of parameter supplying the GUID
     * @param relationshipTypeName expected type of the relationship
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param newRelationshipGUID new unique identifier for the relationship
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem communicating with the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void reIdentifyRelationshipInRepository(String  userId,
                                                   String  relationshipGUID,
                                                   String  relationshipGUIDParameterName,
                                                   String  relationshipTypeName,
                                                   boolean forLineage,
                                                   boolean forDuplicateProcessing,
                                                   String  newRelationshipGUID,
                                                   Date    effectiveTime,
                                                   String  methodName) throws InvalidParameterException,
                                                                              PropertyServerException,
                                                                              UserNotAuthorizedException
    {
        final String newRelationshipGUIDParameterName = "newRelationshipGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, relationshipGUIDParameterName, methodName);
        invalidParameterHandler.validateGUID(newRelationshipGUID, newRelationshipGUIDParameterName, methodName);

        Relationship relationship = repositoryHandler.getRelationshipByGUID(userId,
                                                                            relationshipGUID,
                                                                            relationshipGUIDParameterName,
                                                                            relationshipTypeName,
                                                                            effectiveTime,
                                                                            methodName);

        if ((relationship != null) && (relationship.getType() != null))
        {
            this.validateRelationshipChange(userId,
                                            relationship,
                                            false,
                                            forLineage,
                                            forDuplicateProcessing,
                                            effectiveTime,
                                            methodName);

            repositoryHandler.reIdentifyRelationship(userId,
                                                     relationship.getGUID(),
                                                     relationshipGUIDParameterName,
                                                     relationship.getType().getTypeDefGUID(),
                                                     relationship.getType().getTypeDefName(),
                                                     newRelationshipGUID,
                                                     methodName);
        }
    }


    /**
     * Change the type of a relationship.  Typically, this action is taken to move a relationship's type to either a
     * supertype (so the subtype can be deleted) or a new subtype (so additional properties can be added).  The request
     * is passed to the repository that is the home of the relationship.
     *
     * @param userId calling user
     * @param relationshipGUID unique identifier of the relationship to change
     * @param relationshipGUIDParameterName name of parameter supplying the GUID
     * @param relationshipTypeName expected type of the relationship
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param newTypeName name of the new type for the relationship
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem communicating with the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void reTypeRelationshipInRepository(String  userId,
                                               String  relationshipGUID,
                                               String  relationshipGUIDParameterName,
                                               String  relationshipTypeName,
                                               boolean forLineage,
                                               boolean forDuplicateProcessing,
                                               String  newTypeName,
                                               Date    effectiveTime,
                                               String  methodName) throws InvalidParameterException,
                                                                          PropertyServerException,
                                                                          UserNotAuthorizedException
    {
        final String newTypeNameParameterName = "newTypeName";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, relationshipGUIDParameterName, methodName);
        invalidParameterHandler.validateName(newTypeName, newTypeNameParameterName, methodName);

        TypeDef newTypeDef = invalidParameterHandler.validateTypeDefName(newTypeName,
                                                                         null,
                                                                         serviceName,
                                                                         methodName,
                                                                         repositoryHelper);

        Relationship relationship = repositoryHandler.getRelationshipByGUID(userId,
                                                                            relationshipGUID,
                                                                            relationshipGUIDParameterName,
                                                                            relationshipTypeName,
                                                                            effectiveTime,
                                                                            methodName);

        if ((relationship != null) && (relationship.getType() != null))
        {
            this.validateRelationshipChange(userId,
                                            relationship,
                                            false,
                                            forLineage,
                                            forDuplicateProcessing,
                                            effectiveTime,
                                            methodName);

            repositoryHandler.reTypeRelationship(userId,
                                                 relationship.getGUID(),
                                                 relationshipGUIDParameterName,
                                                 this.getTypeDefSummary(relationship.getType()),
                                                 newTypeDef,
                                                 methodName);
        }
    }


    /**
     * Change the home repository of a relationship.  This action is taken, for example, if the original home
     * repository becomes permanently unavailable, or if the user community updating this relationship moves to
     * working from a different repository in the open metadata repository cohort.
     *
     * @param userId calling user
     * @param relationshipGUID unique identifier of the relationship to change
     * @param relationshipGUIDParameterName name of parameter supplying the GUID
     * @param relationshipTypeName expected type of the relationship
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param newHomeMetadataCollectionId unique identifier for the new home metadata collection/repository
     * @param newHomeMetadataCollectionName display name for the new home metadata collection/repository
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem communicating with the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void reHomeRelationshipInRepository(String  userId,
                                               String  relationshipGUID,
                                               String  relationshipGUIDParameterName,
                                               String  relationshipTypeName,
                                               boolean forLineage,
                                               boolean forDuplicateProcessing,
                                               String  newHomeMetadataCollectionId,
                                               String  newHomeMetadataCollectionName,
                                               Date    effectiveTime,
                                               String  methodName) throws InvalidParameterException,
                                                                          PropertyServerException,
                                                                          UserNotAuthorizedException
    {
        final String newHomeParameterName = "newHomeMetadataCollectionId";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, relationshipGUIDParameterName, methodName);
        invalidParameterHandler.validateGUID(newHomeMetadataCollectionId, newHomeParameterName, methodName);

        Relationship relationship = repositoryHandler.getRelationshipByGUID(userId,
                                                                            relationshipGUID,
                                                                            relationshipGUIDParameterName,
                                                                            relationshipTypeName,
                                                                            effectiveTime,
                                                                            methodName);

        if ((relationship != null) && (relationship.getType() != null))
        {
            this.validateRelationshipChange(userId,
                                            relationship,
                                            false,
                                            forLineage,
                                            forDuplicateProcessing,
                                            effectiveTime,
                                            methodName);

            repositoryHandler.reHomeRelationship(userId,
                                                 relationship.getGUID(),
                                                 relationshipGUIDParameterName,
                                                 relationship.getType().getTypeDefGUID(),
                                                 relationship.getType().getTypeDefName(),
                                                 relationship.getMetadataCollectionId(),
                                                 newHomeMetadataCollectionId,
                                                 newHomeMetadataCollectionName,
                                                 methodName);
        }
    }


    /**
     * Return the type definition that describes the type of an instance.  This is needed to verify the identity of an
     * instance when its type or unique identifier is being changed.
     *
     * @param instanceType type information from the retrieved instance
     * @return matching type definition
     * @throws InvalidParameterException the instance's type is not recognized
     */
    private TypeDefSummary getTypeDefSummary(InstanceType instanceType) throws InvalidParameterException
    {
        final String methodName = "getTypeDefSummary";

        return invalidParameterHandler.validateTypeDefName(instanceType.getTypeDefName(),
                                                            null,
                                                            serviceName,
                                                            methodName,
                                                            repositoryHelper);
    }



    /**
     * Update the zones for a specific anchor element to the list set up in the user's publish zones.
     * The request fails if the user directory is in use and does not define publish zones for the user.
     *
     * @param userId calling user
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param entityGUID unique identifier for the asset to update
     * @param entityGUIDParameterName parameter name supplying entityGUID
     * @param entityTypeName expected type of entity
     * @param forLineage return elements marked with the Memento classification?
     * @param forDuplicateProcessing do not merge elements marked as duplicates?
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException guid or userId is null or this is not an anchor entity
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void publishElement(String  userId,
                               String  externalSourceGUID,
                               String  externalSourceName,
                               String  entityGUID,
                               String  entityGUIDParameterName,
                               String  entityTypeName,
                               boolean forLineage,
                               boolean forDuplicateProcessing,
                               Date    effectiveTime,
                               String  methodName) throws InvalidParameterException,
                                                          UserNotAuthorizedException,
                                                          PropertyServerException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(entityGUID, entityGUIDParameterName, methodName);

        /*
         * This returns the entity for the connectTo element and validates it is of the correct type.
         */
        EntityDetail  originalEntity = repositoryHandler.getEntityByGUID(userId,
                                                                         entityGUID,
                                                                         entityGUIDParameterName,
                                                                         entityTypeName,
                                                                         forLineage,
                                                                         forDuplicateProcessing,
                                                                         effectiveTime,
                                                                         methodName);

        if ((originalEntity != null) && (originalEntity.getType() != null))
        {
            /*
             * The security verifier decides which zones the element moves to.  It throws
             * UserNotAuthorizedException if the user directory does not define them for this user.
             */
            List<String> elementZones = securityVerifier.getPublishZones(this.getEntityZones(originalEntity),
                                                                         userId,
                                                                         originalEntity.getType().getTypeDefName(),
                                                                         methodName);

            this.replaceElementZones(userId,
                                     externalSourceGUID,
                                     externalSourceName,
                                     originalEntity,
                                     entityGUIDParameterName,
                                     elementZones,
                                     forLineage,
                                     forDuplicateProcessing,
                                     effectiveTime,
                                     methodName);
        }
    }


    /**
     * Replace the governance zones of an element.  A list of zones is set in the element's ZoneMembership
     * classification; no zones at all removes the classification, which makes the element visible to all users.
     * Either way the zones in the Anchors classifications of the element and its members are brought up to date,
     * and nothing is changed if the element is already in exactly these zones.
     *
     * @param userId calling user
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param entity the element to update
     * @param entityGUIDParameterName parameter name supplying the element's unique identifier
     * @param elementZones the new zones - null or empty for none
     * @param forLineage return elements marked with the Memento classification?
     * @param forDuplicateProcessing do not merge elements marked as duplicates?
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException guid or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    private void replaceElementZones(String       userId,
                                     String       externalSourceGUID,
                                     String       externalSourceName,
                                     EntityDetail entity,
                                     String       entityGUIDParameterName,
                                     List<String> elementZones,
                                     boolean      forLineage,
                                     boolean      forDuplicateProcessing,
                                     Date         effectiveTime,
                                     String       methodName) throws InvalidParameterException,
                                                                     UserNotAuthorizedException,
                                                                     PropertyServerException
    {
        if ((elementZones == null) || (elementZones.isEmpty()))
        {
            if (this.getExistingClassification(entity, OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName) != null)
            {
                this.removeClassificationFromRepository(userId,
                                                        externalSourceGUID,
                                                        externalSourceName,
                                                        entity.getGUID(),
                                                        entityGUIDParameterName,
                                                        entity.getType().getTypeDefName(),
                                                        OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeGUID,
                                                        OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                                        forLineage,
                                                        forDuplicateProcessing,
                                                        effectiveTime,
                                                        methodName);
            }
        }
        else
        {
            OpenMetadataAPIGenericBuilder builder = new OpenMetadataAPIGenericBuilder(entity.getType().getTypeDefGUID(),
                                                                                      entity.getType().getTypeDefName(),
                                                                                      repositoryHelper,
                                                                                      serviceName,
                                                                                      serverName);

            this.setClassificationInRepository(userId,
                                               externalSourceGUID,
                                               externalSourceName,
                                               entity.getGUID(),
                                               entityGUIDParameterName,
                                               entity.getType().getTypeDefName(),
                                               OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeGUID,
                                               OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                               builder.getZoneMembershipProperties(elementZones, methodName),
                                               true,
                                               forLineage,
                                               forDuplicateProcessing,
                                               effectiveTime,
                                               methodName);
        }
    }


    /**
     * Update the zones for a specific element to the list set up in the user's default zones.
     * The request fails if the user directory is in use and does not define default zones for the user.
     *
     * @param userId calling user
     * @param externalSourceGUID      unique identifier of the software capability that owns this element
     * @param externalSourceName      unique name of the software capability that owns this element
     * @param entityGUID unique identifier for the asset to update
     * @param entityGUIDParameterName parameter name supplying entityGUID
     * @param entityTypeName expected type of entity
     * @param forLineage return elements marked with the Memento classification?
     * @param forDuplicateProcessing do not merge elements marked as duplicates?
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException guid or userId is null
     * @throws PropertyServerException problem accessing property server
     * @throws UserNotAuthorizedException security access problem
     */
    public void withdrawElement(String  userId,
                                String  externalSourceGUID,
                                String  externalSourceName,
                                String  entityGUID,
                                String  entityGUIDParameterName,
                                String  entityTypeName,
                                boolean forLineage,
                                boolean forDuplicateProcessing,
                                Date    effectiveTime,
                                String  methodName) throws InvalidParameterException,
                                                           UserNotAuthorizedException,
                                                           PropertyServerException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(entityGUID, entityGUIDParameterName, methodName);

        /*
         * This returns the entity for the connectTo element and validates it is of the correct type.
         */
        EntityDetail  originalEntity = repositoryHandler.getEntityByGUID(userId,
                                                                         entityGUID,
                                                                         entityGUIDParameterName,
                                                                         entityTypeName,
                                                                         forLineage,
                                                                         forDuplicateProcessing,
                                                                         effectiveTime,
                                                                         methodName);

        if ((originalEntity != null) && (originalEntity.getType() != null))
        {
            /*
             * The security verifier decides which zones the element moves to.  It throws
             * UserNotAuthorizedException if the user directory does not define them for this user.
             */
            List<String> elementZones = securityVerifier.getWithdrawZones(this.getEntityZones(originalEntity),
                                                                         userId,
                                                                         originalEntity.getType().getTypeDefName(),
                                                                         methodName);

            this.replaceElementZones(userId,
                                     externalSourceGUID,
                                     externalSourceName,
                                     originalEntity,
                                     entityGUIDParameterName,
                                     elementZones,
                                     forLineage,
                                     forDuplicateProcessing,
                                     effectiveTime,
                                     methodName);
        }
    }


    /**
     * Check, and correct, the governance zones and ownership held in Anchors classifications.  These record the zones that
     * govern each element - its own if it has a ZoneMembership classification, otherwise its anchor's - so that a search
     * can leave out the elements in zones the caller can not read, and the ownership of its anchor, so that access can be
     * decided if the anchor is purged.  They are maintained as zones and ownership change, but can be
     * out of date in a repository that was populated before they were, or for elements that arrived from an open
     * metadata archive.  Each correction is sent to the repository named in the classification header (its home
     * metadata collection, or the replicating member for external metadata), so reference copies are corrected
     * through the cohort member that owns them.
     * <br><br>
     * With an element's unique identifier, the element is checked, and if it is an anchor, so are its members.  The
     * caller must be able to read the element.  Without one, every element with an Anchors classification is checked.
     * Only the number of corrections is returned, so the caller learns nothing about the elements it can not read.
     * The corrections are made by the server.  Because a full check reads the whole repository, access to it is
     * best controlled through the server security connector's checks on the service operation.
     * <br><br>
     * An element that can not be checked or corrected is logged and the check moves on.  If there are any, the
     * request fails once every element has been checked, so a successful result means every Anchors
     * classification checked is now correct.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element to check, or null to check the whole repository
     * @param elementGUIDParameterName name of the parameter supplying elementGUID
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return number of Anchors classifications that were corrected
     *
     * @throws InvalidParameterException the element is not known, or not visible to the caller
     * @throws PropertyServerException a problem searching the repositories, or some elements could not be corrected
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request
     */
    public long resynchronizeAnchorsZoneMembership(String  userId,
                                                   String  elementGUID,
                                                   String  elementGUIDParameterName,
                                                   boolean forLineage,
                                                   boolean forDuplicateProcessing,
                                                   Date    effectiveTime,
                                                   String  methodName) throws InvalidParameterException,
                                                                              PropertyServerException,
                                                                              UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);

        AnchorsZoneCorrections corrections;

        if (elementGUID == null)
        {
            corrections = super.synchronizeAllAnchorsZoneMembership(forLineage, forDuplicateProcessing, effectiveTime, methodName);
        }
        else
        {
            EntityDetail entity = this.getEntityFromRepository(userId,
                                                               elementGUID,
                                                               elementGUIDParameterName,
                                                               OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                               null,
                                                               null,
                                                               forLineage,
                                                               forDuplicateProcessing,
                                                               null,
                                                               effectiveTime,
                                                               false,
                                                               methodName);

            corrections = super.synchronizeAnchorsZoneMembership(entity.getGUID(),
                                                                 elementGUIDParameterName,
                                                                 entity.getType().getTypeDefName(),
                                                                 forLineage,
                                                                 forDuplicateProcessing,
                                                                 effectiveTime,
                                                                 methodName);
        }

        if (corrections.getFailed() > 0)
        {
            throw new PropertyServerException(GenericHandlersErrorCode.ANCHORS_ZONES_NOT_CORRECTED.getMessageDefinition(methodName,
                                                                                                                        Long.toString(corrections.getCorrected()),
                                                                                                                        Long.toString(corrections.getFailed())),
                                              this.getClass().getName(),
                                              methodName);
        }

        return corrections.getCorrected();
    }


    /**
     * Undo the last update to the entity.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param originalEntity unique identifier of object to update
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param entityTypeName unique name of the entity's type
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return recovered bean
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem adding the new properties to the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public B    undoBeanUpdateInRepository(String             userId,
                                           String             externalSourceGUID,
                                           String             externalSourceName,
                                           EntityDetail       originalEntity,
                                           String             entityGUIDParameterName,
                                           String             entityTypeName,
                                           boolean            forLineage,
                                           boolean            forDuplicateProcessing,
                                           Date               effectiveTime,
                                           String             methodName) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException
    {
        final String originalEntityParameterName = "originalEntity";

        invalidParameterHandler.validateUserId(userId, methodName);

        if ((originalEntity != null) && (originalEntity.getType() != null))
        {
            EntityDetail anchorEntity = this.validateEntityAndAnchorForRead(userId,
                                                                            entityTypeName,
                                                                            originalEntity,
                                                                            entityGUIDParameterName,
                                                                            true,
                                                                            true,
                                                                            forLineage,
                                                                            forDuplicateProcessing,
                                                                            effectiveTime,
                                                                            methodName);

            EntityDetail recoveredEntity = repositoryHandler.undoEntityUpdate(userId,
                                                                              externalSourceGUID,
                                                                              externalSourceName,
                                                                              originalEntity.getGUID(),
                                                                              methodName);

            if (recoveredEntity == null)
            {
                /*
                 * There was no earlier version to go back to, so nothing has changed.  The caller asked for a
                 * change, so it is told rather than left to believe the undo happened.
                 */
                throw new InvalidParameterException(GenericHandlersErrorCode.NOTHING_TO_UNDO.getMessageDefinition(originalEntity.getType().getTypeDefName(),
                                                                                                                  originalEntity.getGUID(),
                                                                                                                  methodName),
                                                    this.getClass().getName(),
                                                    methodName,
                                                    entityGUIDParameterName);
            }

            /*
             * There is an extra security check if the update is for an asset or glossary.
             */
            try
            {
                this.validatePropertiesUpdate(userId, originalEntity, anchorEntity, recoveredEntity.getProperties(), methodName);
            }
            catch (UserNotAuthorizedException notAuth)
            {
                /*
                 * Put the original entity back.
                 */
                repositoryHandler.updateEntity(userId,
                                               externalSourceGUID,
                                               externalSourceName,
                                               originalEntity.getGUID(),
                                               originalEntityParameterName,
                                               originalEntity.getType().getTypeDefGUID(),
                                               originalEntity.getType().getTypeDefName(),
                                               originalEntity.getProperties(),
                                               originalEntity.getClassifications(),
                                               forLineage,
                                               forDuplicateProcessing,
                                               effectiveTime,
                                               methodName);
                throw notAuth;
            }

            if (this.isObservedAnchorType(originalEntity.getType().getTypeDefName()))
            {
                auditLog.logMessage(assetActionDescription,
                                    OpenMetadataObservabilityAuditCode.ANCHOR_ACTIVITY_UPDATE.getMessageDefinition(userId,
                                                                                                                  originalEntity.getType().getTypeDefName(),
                                                                                                                  originalEntity.getGUID(),
                                                                                                                  methodName,
                                                                                                                  serviceName));
            }

            return converter.getNewBean(beanClass, recoveredEntity, methodName);
        }
        else
        {
            String entityGUID = "<null>";

            if (originalEntity != null)
            {
                entityGUID = originalEntity.getGUID();
            }
            invalidParameterHandler.throwUnknownElement(userId,
                                                        entityGUID,
                                                        entityTypeName,
                                                        serviceName,
                                                        serverName,
                                                        methodName);
        }

        return null;
    }


    /**
     * Is this relationship part of the structure of an anchored graph?  Only relationships whose purpose is
     * STRUCTURAL or ATTACHMENT are followed when an operation (delete, archive, create from template) starts on
     * an anchored element.  Any other purpose - or none - links the element to something independent of it.
     *
     * @param relationship relationship to test
     * @return true if the relationship is followed through the anchored graph
     */
    protected boolean isPartOfAnchoredGraph(Relationship relationship)
    {
        if ((relationship != null) && (relationship.getType() != null))
        {
            OpenMetadataRelationshipPurpose purpose = RelationshipPurposeResolver.getRelationshipPurpose(serviceName,
                                                                                                       relationship.getType().getTypeDefName(),
                                                                                                       repositoryHelper);

            return (purpose != null) && (purpose.isPartOfAnchoredGraph());
        }

        return false;
    }


    /**
     * Return whether an element is still the child of a parent-child (STRUCTURAL or ATTACHMENT) relationship whose
     * parent, at end 1, is not one of the excluded elements.  This is what keeps an element that several parents
     * share in place when only one of those parents is deleted or archived.
     *
     * @param userId calling user
     * @param entity element that may be deleted or archived along with its parent
     * @param excludedGUIDs elements that are being deleted or archived in this request
     * @param forLineage the request is to support lineage retrieval
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the relationships must be effective for
     * @param methodName calling method
     * @return true if another parent still holds the element
     * @throws InvalidParameterException problem with the paging parameters
     * @throws PropertyServerException problem in the repository services
     * @throws UserNotAuthorizedException calling user is not authorized to issue this request
     */
    private boolean hasOtherParent(String             userId,
                                   EntityDetail       entity,
                                   Collection<String> excludedGUIDs,
                                   boolean            forLineage,
                                   boolean            forDuplicateProcessing,
                                   Date               effectiveTime,
                                   String             methodName) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        RepositoryRelationshipsIterator iterator = new RepositoryRelationshipsIterator(repositoryHandler,
                                                                                       invalidParameterHandler,
                                                                                       userId,
                                                                                       entity,
                                                                                       entity.getType().getTypeDefName(),
                                                                                       null,
                                                                                       null,
                                                                                       0,
                                                                                       null,
                                                                                       null,
                                                                                       SequencingOrder.CREATION_DATE_RECENT,
                                                                                       null,
                                                                                       forLineage,
                                                                                       forDuplicateProcessing,
                                                                                       0,
                                                                                       cascadeTraversalPageSize,
                                                                                       effectiveTime,
                                                                                       methodName);

        while (iterator.moreToReceive())
        {
            Relationship relationship = iterator.getNext();

            if ((relationship != null)
                    && (relationship.getEntityOneProxy() != null)
                    && (relationship.getEntityTwoProxy() != null)
                    && (entity.getGUID().equals(relationship.getEntityTwoProxy().getGUID()))
                    && (! entity.getGUID().equals(relationship.getEntityOneProxy().getGUID()))
                    && (! excludedGUIDs.contains(relationship.getEntityOneProxy().getGUID()))
                    && (this.isPartOfAnchoredGraph(relationship)))
            {
                return true;
            }
        }

        return false;
    }


    /**
     * One element found by the archive walk, with what is needed to archive it.
     *
     * @param entity the entity as it was read
     * @param guidParameterName name of the parameter that supplied its GUID
     * @param classificationOrigin whether the Memento classification is assigned to it or propagated from the anchor
     */
    private record ArchiveTarget(EntityDetail entity, String guidParameterName, ClassificationOrigin classificationOrigin) {}


    /**
     * Walk from an entity to every entity anchored to the same anchor and add each one to the list of elements to
     * archive, deepest first, with the starting entity last.  Nothing is changed: the walk finishes before any element
     * is archived, so a failure to read part of the hierarchy leaves everything as it was.
     * <br>
     * The walk reads with forLineage set whatever the caller asked for.  An element that an earlier, failed archive
     * already classified as a Memento is invisible otherwise, and the walk would skip it and everything beyond it.
     * <br><br>
     * Archiving an anchor takes its whole anchored graph, so the walk follows relationships at either end.  Archiving
     * an element that is anchored to something else must not: its siblings and its anchor carry the same anchorGUID
     * as its own descendants, so a walk in both directions climbs to the anchor and takes the entire graph with it.
     * In that case an element sharing the anchor is only collected when it is at end 2 of a relationship -
     * downstream of the element being archived - and the relationship's purpose is STRUCTURAL or ATTACHMENT
     * (see isPartOfAnchoredGraph); the anchor itself never is.  Any other relationship links the element to
     * something independent of it, not part of it.
     * <br><br>
     * An element anchored to one of the elements already collected is always collected, whichever end it is at.
     * The anchorGUID is whatever the element was created with, so an element can be anchored to a member of the
     * graph rather than to its root - and then the anchorGUID says on its own that it belongs to this archive.
     *
     * @param userId calling user
     * @param entity entity to start from
     * @param entityGUIDParameterName name of the parameter that supplied the entity's GUID
     * @param classificationOrigin whether the Memento classification is assigned to this entity or propagated
     * @param anchorEntity anchor that the anchored elements must share - null means elements anchored to this entity
     * @param downstreamOnly collect elements sharing the anchor only where they are at end 2 of a parent-child relationship
     * @param includeLineageOnly should elements with the Memento or Promise classification be collected?
     * @param deleteScope elements already covered by this request, and those that the user is not permitted to delete
     * @param archiveTargets list to add the elements to
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException problem with the parameters
     * @throws PropertyServerException problem in the repository services
     * @throws UserNotAuthorizedException calling user is not authorize to issue this request
     */
    private void collectArchiveTargets(String               userId,
                                       EntityDetail         entity,
                                       String               entityGUIDParameterName,
                                       ClassificationOrigin classificationOrigin,
                                       EntityDetail         anchorEntity,
                                       boolean              downstreamOnly,
                                       boolean              includeLineageOnly,
                                       DeleteScope          deleteScope,
                                       List<ArchiveTarget>  archiveTargets,
                                       boolean              forDuplicateProcessing,
                                       Date                 effectiveTime,
                                       String               methodName) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        final String anchoredEntityParameterName = "potentialAnchoredEntity";

        deleteScope.include(entity.getGUID());

        String       entityTypeName      = entity.getType().getTypeDefName();
        EntityDetail anchorToMatch       = anchorEntity == null ? entity : anchorEntity;

        RepositoryRelationshipsIterator iterator = new RepositoryRelationshipsIterator(repositoryHandler,
                                                                                       invalidParameterHandler,
                                                                                       userId,
                                                                                       entity,
                                                                                       entityTypeName,
                                                                                       null,
                                                                                       null,
                                                                                       0,
                                                                                       null,
                                                                                       null,
                                                                                       SequencingOrder.CREATION_DATE_RECENT,
                                                                                       null,
                                                                                       true,
                                                                                       forDuplicateProcessing,
                                                                                       0,
                                                                                       invalidParameterHandler.getMaxPagingSize(),
                                                                                       effectiveTime,
                                                                                       methodName);

        while (iterator.moreToReceive())
        {
            Relationship relationship = iterator.getNext();
            EntityProxy  otherEnd     = repositoryHandler.getOtherEnd(entity.getGUID(), entityTypeName, relationship, 0, methodName);

            /*
             * The anchor carries its own GUID as its anchorGUID, so it would match below; it is reachable from one
             * of its members, and is never part of archiving that member.
             */
            if ((otherEnd != null) && (otherEnd.getType() != null) && (! deleteScope.isIncluded(otherEnd.getGUID())) && (! deleteScope.isRetained(otherEnd.getGUID()))
                    && (! anchorToMatch.getGUID().equals(otherEnd.getGUID())))
            {
                EntityDetail otherEntity = repositoryHandler.getEntityByGUID(userId,
                                                                             otherEnd.getGUID(),
                                                                             anchoredEntityParameterName,
                                                                             otherEnd.getType().getTypeDefName(),
                                                                             true,
                                                                             forDuplicateProcessing,
                                                                             effectiveTime,
                                                                             methodName);

                AnchorIdentifiers anchorIdentifiers = this.getAnchorsFromAnchorsClassification(otherEntity, methodName);

                if ((anchorIdentifiers == null) ||
                        ((! includeLineageOnly) && ((this.hasMementoClassification(otherEntity)) || (this.hasPromiseClassification(otherEntity)))))
                {
                    continue;
                }

                boolean anchoredToCollectedEntity = deleteScope.isIncluded(anchorIdentifiers.anchorGUID);
                boolean sharesAnchor              = anchorToMatch.getGUID().equals(anchorIdentifiers.anchorGUID);
                boolean isDownstream              = (entity.getGUID().equals(relationship.getEntityOneProxy().getGUID()))
                                                            && (otherEnd.getGUID().equals(relationship.getEntityTwoProxy().getGUID()))
                                                            && (this.isPartOfAnchoredGraph(relationship));

                /*
                 * When only the downstream elements are archived, one that another parent outside this archive
                 * still links to is left in place - see deleteIfAppropriatelyAnchoredEntity.  The walk adds each
                 * element to the scope as it reaches it, so an element shared by two parents that are both
                 * archived is collected when the walk reaches it from the second.
                 */
                if (anchoredToCollectedEntity
                        || (sharesAnchor
                                && ((! downstreamOnly)
                                        || (isDownstream && (! this.hasOtherParent(userId, otherEntity, deleteScope.getIncludedGUIDs(), true, forDuplicateProcessing, effectiveTime, methodName))))))
                {
                    /*
                     * What lies downstream of an element that is left in place still belongs to that element.  When a whole anchored
                     * graph is archived, each of its elements is considered on its own.
                     */
                    if ((! this.isDeletePermitted(deleteScope, otherEntity, true, forDuplicateProcessing, effectiveTime, methodName)) && (downstreamOnly))
                    {
                        continue;
                    }

                    this.collectArchiveTargets(userId,
                                               otherEntity,
                                               anchoredEntityParameterName,
                                               ClassificationOrigin.PROPAGATED,
                                               anchorEntity,
                                               downstreamOnly,
                                               includeLineageOnly,
                                               deleteScope,
                                               archiveTargets,
                                               forDuplicateProcessing,
                                               effectiveTime,
                                               methodName);
                }
            }
        }

        if (! deleteScope.isRetained(entity.getGUID()))
        {
            archiveTargets.add(new ArchiveTarget(entity, entityGUIDParameterName, classificationOrigin));
        }
    }


    /**
     * Add the elements that are anchored to an element, directly or indirectly, but can not be reached from it through relationships.
     *
     * @param userId calling user
     * @param entity anchor element
     * @param includeLineageOnly should elements with the Memento or Promise classification be collected?
     * @param deleteScope elements already covered by this request, and those that the user is not permitted to delete
     * @param archiveTargets list to add to - the elements are added to the front, so that they come before their anchor
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws PropertyServerException a problem with the repositories
     * @throws UserNotAuthorizedException the user is not permitted to make this request
     */
    private void collectUnlinkedMembers(String              userId,
                                        EntityDetail        entity,
                                        boolean             includeLineageOnly,
                                        DeleteScope         deleteScope,
                                        List<ArchiveTarget> archiveTargets,
                                        boolean             forDuplicateProcessing,
                                        Date                effectiveTime,
                                        String              methodName) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        final String memberGUIDParameterName = "anchoredMemberGUID";

        Deque<String> anchorsToProcess = new ArrayDeque<>();
        Set<String>   anchorsProcessed = new HashSet<>();

        anchorsToProcess.add(entity.getGUID());

        for (ArchiveTarget archiveTarget : archiveTargets)
        {
            anchorsToProcess.add(archiveTarget.entity().getGUID());
        }

        while (! anchorsToProcess.isEmpty())
        {
            String anchorGUID = anchorsToProcess.poll();

            if (anchorsProcessed.add(anchorGUID))
            {
                int                startingFrom = 0;
                List<EntityDetail> members      = this.getAnchoredMembers(userId, anchorGUID, includeLineageOnly, forDuplicateProcessing, startingFrom, effectiveTime, methodName);

                while ((members != null) && (! members.isEmpty()))
                {
                    for (EntityDetail member : members)
                    {
                        if ((member != null) && (! anchorGUID.equals(member.getGUID())))
                        {
                            /*
                             * The elements anchored to a member that is left in place are still considered.
                             */
                            anchorsToProcess.add(member.getGUID());

                            if ((! deleteScope.isKnown(member.getGUID())) &&
                                    (this.isDeletePermitted(deleteScope, member, true, forDuplicateProcessing, effectiveTime, methodName)))
                            {
                                List<ArchiveTarget> memberTargets = new ArrayList<>();

                                this.collectArchiveTargets(userId,
                                                           member,
                                                           memberGUIDParameterName,
                                                           ClassificationOrigin.PROPAGATED,
                                                           null,
                                                           false,
                                                           includeLineageOnly,
                                                           deleteScope,
                                                           memberTargets,
                                                           forDuplicateProcessing,
                                                           effectiveTime,
                                                           methodName);

                                archiveTargets.addAll(0, memberTargets);
                            }
                        }
                    }

                    startingFrom = startingFrom + members.size();
                    members      = this.getAnchoredMembers(userId, anchorGUID, includeLineageOnly, forDuplicateProcessing, startingFrom, effectiveTime, methodName);
                }
            }
        }
    }


    /**
     * Find everything that a request on an element covers: the element, the elements that are anchored to it or lie downstream of it and, if
     * the request is cascaded, the elements nested in any of these, with everything that they cover in turn.
     * <br>
     * An element that the user is not permitted to delete is left out, or fails the request (see DeleteScope).  The elements beneath a
     * nested element that is left out are not looked at, since they are only covered by the request because of that element.
     *
     * @param userId calling user
     * @param entity element to start from - the user has been checked to be able to delete it
     * @param entityGUIDParameterName name of the parameter supplying its GUID
     * @param classificationOrigin is the archive requested on this element, or propagated to it?
     * @param cascadedDelete should nested elements be included?
     * @param includeLineageOnly should elements with the Memento or Promise classification be collected?
     * @param deleteScope elements already covered by this request, and those that the user is not permitted to delete
     * @param archiveTargets list to add to - nested elements come before the elements that they are nested in
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws PropertyServerException a problem with the repositories
     * @throws UserNotAuthorizedException the user is not permitted to make this request
     */
    private void collectRequestTargets(String               userId,
                                       EntityDetail         entity,
                                       String               entityGUIDParameterName,
                                       ClassificationOrigin classificationOrigin,
                                       boolean              cascadedDelete,
                                       boolean              includeLineageOnly,
                                       DeleteScope          deleteScope,
                                       List<ArchiveTarget>  archiveTargets,
                                       boolean              forLineage,
                                       boolean              forDuplicateProcessing,
                                       Date                 effectiveTime,
                                       String               methodName) throws InvalidParameterException,
                                                            PropertyServerException,
                                                            UserNotAuthorizedException
    {
        final String nestedGUIDParameterName = "nestedElementGUID";

        List<ArchiveTarget> elementTargets   = new ArrayList<>();
        EntityDetail        previouslyChecked = deleteScope.getAuthorizedEntity();
        EntityDetail        anchorEntity      = this.getRecordedGoverningAnchor(entity, methodName);

        deleteScope.setAuthorizedEntity(entity);

        this.collectArchiveTargets(userId,
                                   entity,
                                   entityGUIDParameterName,
                                   classificationOrigin,
                                   anchorEntity,
                                   anchorEntity != null,
                                   includeLineageOnly,
                                   deleteScope,
                                   elementTargets,
                                   forDuplicateProcessing,
                                   effectiveTime,
                                   methodName);

        if (anchorEntity == null)
        {
            this.collectUnlinkedMembers(userId, entity, includeLineageOnly, deleteScope, elementTargets, forDuplicateProcessing, effectiveTime, methodName);
        }

        if (cascadedDelete)
        {
            for (ArchiveTarget elementTarget : elementTargets)
            {
                for (NestedElement nestedElement : this.getNestedElements(userId, elementTarget.entity(), forLineage, forDuplicateProcessing, effectiveTime, methodName))
                {
                    EntityDetail nestedEntity = this.getPermittedNestedEntity(userId, nestedElement, deleteScope, forLineage, forDuplicateProcessing, effectiveTime, methodName);

                    if (nestedEntity != null)
                    {
                        this.collectRequestTargets(userId,
                                                   nestedEntity,
                                                   nestedGUIDParameterName,
                                                   ClassificationOrigin.PROPAGATED,
                                                   true,
                                                   includeLineageOnly,
                                                   deleteScope,
                                                   archiveTargets,
                                                   forLineage,
                                                   forDuplicateProcessing,
                                                   effectiveTime,
                                                   methodName);
                    }
                }
            }
        }

        archiveTargets.addAll(elementTargets);
        deleteScope.setAuthorizedEntity(previouslyChecked);
    }


    /**
     * Classify an entity in the repository to show that its asset/artifact counterpart in the real world has either
     * been deleted or archived.  Archiving an anchor archives its anchored graph; archiving an element that is anchored
     * to something else archives that element and the elements anchored to the same anchor that lie downstream of it.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param entityGUID unique identifier of object to update
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param entityTypeName unique name of the entity's type
     * @param classificationProperties properties for the classification
     * @param cascadedDelete should the elements nested in this one be archived too?  If not, the request fails if there are any.
     * @param strictDelete should the request fail if the user is not permitted to archive all of the elements?  If not, those elements are
     *                     left as they are, and the rest are archived.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem removing the properties from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void archiveBeanInRepository(String             userId,
                                        String             externalSourceGUID,
                                        String             externalSourceName,
                                        String             entityGUID,
                                        String             entityGUIDParameterName,
                                        String             entityTypeName,
                                        InstanceProperties classificationProperties,
                                        boolean            cascadedDelete,
                                        boolean            strictDelete,
                                        boolean            forLineage,
                                        boolean            forDuplicateProcessing,
                                        Date               effectiveTime,
                                        String             methodName) throws InvalidParameterException,
                                                                              PropertyServerException,
                                                                              UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(entityGUID, entityGUIDParameterName, methodName);

        EntityDetail entity = repositoryHandler.getEntityByGUID(userId,
                                                                entityGUID,
                                                                entityGUIDParameterName,
                                                                entityTypeName,
                                                                forLineage,
                                                                forDuplicateProcessing,
                                                                effectiveTime,
                                                                methodName);

        EntityDetail anchorEntity = this.validateEntityAndAnchorForRead(userId,
                                                                        entityTypeName,
                                                                        entity,
                                                                        entityGUIDParameterName,
                                                                        true,
                                                                        true,
                                                                        forLineage,
                                                                        forDuplicateProcessing,
                                                                        effectiveTime,
                                                                        methodName);

        /*
         * Archiving needs the same permission as deleting.
         */
        if ((anchorEntity != null) && (! anchorEntity.getGUID().equals(entity.getGUID())))
        {
            this.validateDeleteFromAnchor(userId, anchorEntity, entity, methodName);
        }
        else
        {
            securityVerifier.validateUserForElementDelete(userId, entity, repositoryHelper, serviceName, methodName);
        }

        /*
         * One operation: every Memento it writes and every rename it makes carries the same lastOperationId, which
         * is how restore finds what this archive changed.
         */
        boolean startedOperation = this.startOperation();

        try
        {
            this.archiveBeanInRepository(userId,
                                         externalSourceGUID,
                                         externalSourceName,
                                         entityGUID,
                                         entityGUIDParameterName,
                                         entityTypeName,
                                         classificationProperties,
                                         cascadedDelete,
                                         new DeleteScope(userId, strictDelete),
                                         forLineage,
                                         forDuplicateProcessing,
                                         effectiveTime,
                                         methodName);
        }
        finally
        {
            this.endOperation(startedOperation);
        }
    }


    /**
     * Classify an entity in the repository to show that its asset/artifact counterpart in the real world has either
     * been deleted or archived.  Note that this classification is propagated to all elements with the same
     * AnchorGUID, and each Referenceable has "_archivedOn_" and the date added to its qualified name.
     * <br>
     * The work is done in two passes.  The first finds every element to archive and changes nothing.  The second
     * archives them, deepest first: each element's qualified name is changed while it is still visible, and only
     * then is it classified as a Memento.  (Classifying first made the element invisible to the read that the
     * rename does, so the archive failed after classifying the first anchored element and left the rest live.)
     * A step that an earlier, failed attempt already completed is skipped, so the archive can be retried.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param entityGUID unique identifier of object to update
     * @param entityGUIDParameterName parameter name supplying entityGUID
     * @param entityTypeName unique name of the entity's type
     * @param classificationProperties properties for the classification
     * @param cascadedDelete should the elements nested in this one be archived too?  If not, the request fails if there are any.
     * @param deleteScope elements covered by this request, and those that the user is not permitted to archive
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return archived entity
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem removing the properties from the repository.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    private EntityDetail archiveBeanInRepository(String               userId,
                                                 String               externalSourceGUID,
                                                 String               externalSourceName,
                                                 String               entityGUID,
                                                 String               entityGUIDParameterName,
                                                 String               entityTypeName,
                                                 InstanceProperties   classificationProperties,
                                                 boolean              cascadedDelete,
                                                 DeleteScope          deleteScope,
                                                 boolean              forLineage,
                                                 boolean              forDuplicateProcessing,
                                                 Date                 effectiveTime,
                                                 String               methodName) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        invalidParameterHandler.validateGUID(entityGUID, entityGUIDParameterName, methodName);

        EntityDetail targetEntity = repositoryHandler.getEntityByGUID(userId,
                                                                      entityGUID,
                                                                      entityGUIDParameterName,
                                                                      entityTypeName,
                                                                      forLineage,
                                                                      forDuplicateProcessing,
                                                                      effectiveTime,
                                                                      methodName);

        if (targetEntity != null)
        {
            /*
             * Pass 1: find everything to archive.  Elements that the user is not permitted to archive are left out.
             */
            List<ArchiveTarget> archiveTargets = new ArrayList<>();

            if (! cascadedDelete)
            {
                this.validateNoNestedElements(userId, targetEntity, null, forLineage, forDuplicateProcessing, effectiveTime);
            }

            this.collectRequestTargets(userId,
                                       targetEntity,
                                       entityGUIDParameterName,
                                       ClassificationOrigin.ASSIGNED,
                                       cascadedDelete,
                                       true,
                                       deleteScope,
                                       archiveTargets,
                                       forLineage,
                                       forDuplicateProcessing,
                                       effectiveTime,
                                       methodName);

            if (! cascadedDelete)
            {
                this.validateNoOtherNestedElements(userId, targetEntity, archiveTargets, deleteScope, forLineage, forDuplicateProcessing, effectiveTime);
            }

            /*
             * Pass 2: archive each element, deepest first.  The element's own type is used rather than the type
             * the caller named, which may be a supertype such as OpenMetadataRoot - otherwise the Referenceable test
             * fails and the element keeps its qualified name.  Every Referenceable in the tree is renamed, and all
             * with the same date, so the elements archived together can be recognised as one archive.
             */
            String archivedSuffix = archivedQualifiedNameMarker + new Date();

            for (ArchiveTarget archiveTarget : archiveTargets)
            {
                EntityDetail archiveEntity      = archiveTarget.entity();
                String       archiveEntityType  = archiveEntity.getType().getTypeDefName();
                String       archiveEntityGUID  = archiveEntity.getGUID();

                if (repositoryHelper.isTypeOf(serviceName, archiveEntityType, OpenMetadataType.REFERENCEABLE.typeName))
                {
                    String currentQualifiedName = repositoryHelper.getStringProperty(serviceName,
                                                                                     OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                     archiveEntity.getProperties(),
                                                                                     methodName);

                    if ((currentQualifiedName != null) && (! currentQualifiedName.contains(archivedQualifiedNameMarker)))
                    {
                        this.renameArchivedBean(userId,
                                                externalSourceGUID,
                                                externalSourceName,
                                                archiveEntityGUID,
                                                archiveTarget.guidParameterName(),
                                                archiveEntityType,
                                                currentQualifiedName + archivedSuffix,
                                                forDuplicateProcessing,
                                                effectiveTime,
                                                methodName);
                    }
                }

                if (! this.hasMementoClassification(archiveEntity))
                {
                    repositoryHandler.classifyEntity(userId,
                                                     null,
                                                     null,
                                                     archiveEntityGUID,
                                                     null,
                                                     archiveTarget.guidParameterName(),
                                                     archiveEntityType,
                                                     OpenMetadataType.MEMENTO_CLASSIFICATION.typeGUID,
                                                     OpenMetadataType.MEMENTO_CLASSIFICATION.typeName,
                                                     archiveTarget.classificationOrigin(),
                                                     entityGUID,
                                                     classificationProperties,
                                                     true,
                                                     forDuplicateProcessing,
                                                     effectiveTime,
                                                     methodName);
                }
            }
        }

        return targetEntity;
    }


    /**
     * Return the Memento classification of an entity - present when the entity is archived.
     *
     * @param entity entity to test
     * @return the classification, or null
     */
    private Classification getMementoClassification(EntityDetail entity)
    {
        if (entity.getClassifications() != null)
        {
            for (Classification classification : entity.getClassifications())
            {
                if ((classification != null) && (OpenMetadataType.MEMENTO_CLASSIFICATION.typeName.equals(classification.getName())))
                {
                    return classification;
                }
            }
        }

        return null;
    }


    /**
     * Does the entity carry the Memento classification?
     *
     * @param entity entity to test
     * @return true if it is archived
     */
    private boolean hasMementoClassification(EntityDetail entity)
    {
        if (entity.getClassifications() != null)
        {
            for (Classification classification : entity.getClassifications())
            {
                if ((classification != null) && (OpenMetadataType.MEMENTO_CLASSIFICATION.typeName.equals(classification.getName())))
                {
                    return true;
                }
            }
        }

        return false;
    }


    /**
     * Does the entity carry the Promise classification?
     *
     * @param entity entity to test
     * @return true if it describes something that has not been delivered yet
     */
    private boolean hasPromiseClassification(EntityDetail entity)
    {
        if (entity.getClassifications() != null)
        {
            for (Classification classification : entity.getClassifications())
            {
                if ((classification != null) && (OpenMetadataType.PROMISE_CLASSIFICATION.typeName.equals(classification.getName())))
                {
                    return true;
                }
            }
        }

        return false;
    }


    /**
     * Remove an entity if it is anchored to any of the deleted entities, or if it lies downstream of the entity
     * being deleted and shares its anchor.
     * <br><br>
     * The Anchors classification names the root of the anchored graph, so the descendants of an anchored element
     * carry the same anchorGUID as its siblings and the anchor itself carries its own GUID.  The anchorGUID alone
     * can not tell them apart: the direction of the relationship does.  An element at end 2 of a relationship from
     * the entity being deleted is downstream of it and goes with it, provided it is anchored to the same anchor; an
     * element at end 1 is upstream and is left alone, as is the anchor wherever it is found.  Only relationships
     * whose purpose is STRUCTURAL or ATTACHMENT are followed (see isPartOfAnchoredGraph): an element at end 2 of an
     * assignment, membership, association, peer or lineage relationship is independent of the deleted element.
     *
     * @param anchorEntityGUID original entity's anchor
     * @param deleteScope elements covered by the request
     * @param externalSourceGUID unique identifier (guid) for the external source, or null for local.
     * @param externalSourceName unique name for the external source.
     * @param potentialAnchoredEntity entity to validate
     * @param isDownstream the potential anchored entity is at end 2 of a parent-child relationship with the entity being deleted
     * @param cascadedDelete     boolean indicating whether the delete request can cascade to dependent elements
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException problem with the parameters
     * @throws PropertyServerException problem in the repository services
     * @throws UserNotAuthorizedException calling user is not authorize to issue this request
     */
    private void deleteIfAppropriatelyAnchoredEntity(String       anchorEntityGUID,
                                                     DeleteScope  deleteScope,
                                                     String       externalSourceGUID,
                                                     String       externalSourceName,
                                                     EntityProxy  potentialAnchoredEntity,
                                                     boolean      isDownstream,
                                                     boolean      cascadedDelete,
                                                     boolean      forLineage,
                                                     boolean      forDuplicateProcessing,
                                                     Date         effectiveTime,
                                                     String       methodName) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        final String guidParameterName = "potentialAnchoredEntity";

        /*
         * An element that is already part of this delete is not looked at again.
         *
         * The linked element at the far end of a relationship is very often anchored to the element being
         * deleted - the two are siblings in the same anchored graph - so the same element is reached from
         * several directions, and without this guard it is processed once per relationship that leads to it.
         * Termination then rests entirely on the element having already disappeared from the repository read
         * below, which is not something to rely on: a soft-deleted element is still returned when the request
         * is forLineage, and a purge leaves nothing behind to notice at all.  Checking the set that is already
         * being maintained makes each element the responsibility of exactly one traversal, whichever reaches
         * it first, and removes the repeated retrieve-and-discard for the rest.
         */
        if (deleteScope.isKnown(potentialAnchoredEntity.getGUID()))
        {
            return;
        }

        /*
         * Only need to progress if the linked entity still exists.  A linked entity that has already been deleted
         * (a repository may still return relationships to a soft-deleted entity) has nothing left to delete.  A memento
         * or promise is retained unless the request is forLineage.  Other refusals are passed back to the caller.
         */
        EntityDetail entity;

        try
        {
            entity = repositoryHandler.getEntityByGUID(localServerUserId,
                                                       potentialAnchoredEntity.getGUID(),
                                                       guidParameterName,
                                                       potentialAnchoredEntity.getType().getTypeDefName(),
                                                       forLineage,
                                                       forDuplicateProcessing,
                                                       effectiveTime,
                                                       methodName);
        }
        catch (InvalidParameterException notFound)
        {
            if ((notFound.getReportedHTTPCode() == 404) ||
                (this.isRetainedForLineage(localServerUserId,
                                           potentialAnchoredEntity.getGUID(),
                                           guidParameterName,
                                           potentialAnchoredEntity.getType().getTypeDefName(),
                                           forLineage,
                                           forDuplicateProcessing,
                                           effectiveTime,
                                           methodName)))
            {
                return;
            }

            throw notFound;
        }

        if (entity != null)
        {
            AnchorIdentifiers anchorIdentifiers = this.getAnchorsFromAnchorsClassification(entity, methodName);

            if ((anchorIdentifiers != null) && (anchorIdentifiers.anchorGUID != null))
            {
                boolean anchoredToDeletedEntity = deleteScope.isIncluded(anchorIdentifiers.anchorGUID);
                boolean downstreamOfSameAnchor  = (isDownstream)
                                                    && (anchorIdentifiers.anchorGUID.equals(anchorEntityGUID))
                                                    && (! entity.getGUID().equals(anchorEntityGUID));

                /*
                 * A downstream element is only deleted with its parent when nothing else still holds it in the
                 * graph.  An element can be at end 2 of several parent-child relationships - a schema type shared
                 * by many attributes, say - and deleting one of those parents must not take it away from the
                 * others.  The relationship from the parent being deleted has already been removed, and every
                 * element already deleted in this request is excluded, so the last remaining parent to go takes
                 * it.  An element anchored to an element being deleted goes regardless: its anchor is going.
                 */
                if ((anchoredToDeletedEntity
                        || ((downstreamOfSameAnchor)
                                && (! this.hasOtherParent(localServerUserId, entity, deleteScope.getIncludedGUIDs(), forLineage, forDuplicateProcessing, effectiveTime, methodName))))
                        && (this.isDeletePermitted(deleteScope, entity, forLineage, forDuplicateProcessing, effectiveTime, methodName)))
                {
                    if (! anchoredToDeletedEntity)
                    {
                        this.logAttachmentActivity(localServerUserId,
                                                   entity.getType().getTypeDefName(),
                                                   entity.getGUID(),
                                                   this.getRecordedAnchor(anchorIdentifiers, methodName),
                                                   true,
                                                   methodName);
                    }

                    this.deleteAnchoredBeanInRepository(localServerUserId,
                                                        externalSourceGUID,
                                                        externalSourceName,
                                                        entity.getGUID(),
                                                        guidParameterName,
                                                        potentialAnchoredEntity.getType().getTypeDefGUID(),
                                                        potentialAnchoredEntity.getType().getTypeDefName(),
                                                        cascadedDelete,
                                                        null,
                                                        null,
                                                        anchorIdentifiers.anchorGUID,
                                                        deleteScope,
                                                        forLineage,
                                                        forDuplicateProcessing,
                                                        effectiveTime,
                                                        methodName);
                }
            }
        }
    }


    /**
     * Return one page of the elements anchored to the supplied element.
     * <br>
     * The Anchors classification records the element that its bearer is <b>directly or indirectly</b> anchored
     * to, so a single query against {@code anchorGUID} returns the whole anchored set at any depth - there is
     * no need to walk relationships to find it.
     *
     * @param userId calling user
     * @param anchorGUID the anchor whose members are wanted
     * @param forLineage the request is to support lineage retrieval
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param startingFrom paging start point
     * @param effectiveTime the time that the retrieved elements must be effective for
     * @param methodName calling method
     * @return one page of anchored elements, null or empty when there are no more
     * @throws UserNotAuthorizedException the user is not allowed to issue the query
     * @throws PropertyServerException problem with the repository, including a repository that does not
     * support searching by classification property
     */
    private List<EntityDetail> getAnchoredMembers(String  userId,
                                                  String  anchorGUID,
                                                  boolean forLineage,
                                                  boolean forDuplicateProcessing,
                                                  int     startingFrom,
                                                  Date    effectiveTime,
                                                  String  methodName) throws UserNotAuthorizedException,
                                                                             PropertyServerException
    {
        return this.getAnchoredMembers(userId, anchorGUID, false, forLineage, forDuplicateProcessing, startingFrom, effectiveTime, methodName);
    }


    /**
     * Return the elements anchored to the supplied element, optionally including those already soft-deleted.
     * <br><br>
     * A purge works on elements that are already soft-deleted, so its cascade has to be able to see them.  A
     * delete works on live elements and asks for the default view, which is the behaviour every existing caller
     * relies on.
     *
     * @param userId calling user
     * @param anchorGUID the anchor whose members are wanted
     * @param includeDeleted true to return soft-deleted members as well as live ones
     * @param forLineage the request is to support lineage retrieval
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param startingFrom paging start point
     * @param effectiveTime the time that the retrieved elements must be effective for
     * @param methodName calling method
     * @return list of anchored members
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException a problem with the metadata store
     */
    private List<EntityDetail> getAnchoredMembers(String  userId,
                                                  String  anchorGUID,
                                                  boolean includeDeleted,
                                                  boolean forLineage,
                                                  boolean forDuplicateProcessing,
                                                  int     startingFrom,
                                                  Date    effectiveTime,
                                                  String  methodName) throws UserNotAuthorizedException,
                                                                             PropertyServerException
    {
        PrimitivePropertyValue anchorGUIDValue = new PrimitivePropertyValue();

        anchorGUIDValue.setPrimitiveDefCategory(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING);
        anchorGUIDValue.setTypeGUID(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING.getGUID());
        anchorGUIDValue.setTypeName(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING.getName());
        anchorGUIDValue.setPrimitiveValue(anchorGUID);

        PropertyCondition anchorGUIDCondition = new PropertyCondition();

        anchorGUIDCondition.setProperty(OpenMetadataProperty.ANCHOR_GUID.name);
        anchorGUIDCondition.setOperator(PropertyComparisonOperator.EQ);
        anchorGUIDCondition.setValue(anchorGUIDValue);

        SearchProperties classificationProperties = new SearchProperties();

        classificationProperties.setConditions(Collections.singletonList(anchorGUIDCondition));
        classificationProperties.setMatchCriteria(MatchCriteria.ALL);

        ClassificationCondition classificationCondition = new ClassificationCondition();

        classificationCondition.setName(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName);
        classificationCondition.setMatchProperties(classificationProperties);

        SearchClassifications searchClassifications = new SearchClassifications();

        searchClassifications.setConditions(Collections.singletonList(classificationCondition));
        searchClassifications.setMatchCriteria(MatchCriteria.ALL);

        List<InstanceStatus> limitResultsByStatus = null;

        if (includeDeleted)
        {
            limitResultsByStatus = Arrays.asList(InstanceStatus.ACTIVE, InstanceStatus.DELETED);
        }

        return repositoryHandler.findEntities(userId,
                                              null,
                                              null,
                                              null,
                                              limitResultsByStatus,
                                              searchClassifications,
                                              null,
                                              null,
                                              SequencingOrder.CREATION_DATE_RECENT,
                                              forLineage,
                                              forDuplicateProcessing,
                                              startingFrom,
                                              cascadeTraversalPageSize,
                                              effectiveTime,
                                              methodName);
    }


    /**
     * Delete everything anchored to the supplied element by asking for it directly, rather than by walking
     * relationships to find it.
     * <br>
     * The Anchors classification names the element that its bearer is directly or indirectly anchored to, so
     * one query returns the entire anchored set however deep the graph is.  That matters for two reasons.  It
     * replaces a traversal whose cost was proportional to the number of <em>relationships</em> in the graph
     * with one query per <em>anchor</em>.  And it removes the recursion: the traversal it replaces descends
     * through the graph holding a page of relationships alive at every level, so the memory it needs grows
     * with the depth of the graph, and a deep or wide anchored graph could exhaust the heap - which, before
     * the Error handling was corrected, took the whole platform with it.
     * <br>
     * <b>Nested anchors.</b>  An element inside an anchored set can be an anchor in its own right, and
     * anything anchored to <em>it</em> carries its GUID rather than the outer one.  Those are found without
     * any extra queries: such an element is its own anchor, so its Anchors classification names itself, and
     * the entities returned already carry their classifications.  Each one found is queued and its own
     * subgraph retrieved in turn.
     * <br>
     * <b>Fallback.</b>  Searching by classification property is an optional repository capability - a
     * repository proxy in front of a third-party store may not offer it.  If the first query cannot be run,
     * this method reports that it could not be used and the caller falls back to the relationship traversal,
     * which is the behaviour this has always had.  Once the first query succeeds the capability is proven, so
     * later failures are real errors and are allowed to propagate rather than being hidden behind a silent
     * change of strategy.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability that represents the external source
     * @param externalSourceName name of the software capability that represents the external source
     * @param anchorGUID the element being deleted, which is its own anchor
     * @param cascadedDelete can the delete cascade to dependent elements?
     * @param deleteScope elements covered by this request
     * @param forLineage the request is to support lineage retrieval
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for
     * @param methodName calling method
     * @return true if the anchored members were found and removed this way; false if the repository cannot
     * answer the query and the caller should use the relationship traversal instead
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws PropertyServerException problem removing the properties from the repositories
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request
     */
    private boolean deleteAnchoredMembersByQuery(String      userId,
                                                 String      externalSourceGUID,
                                                 String      externalSourceName,
                                                 String      anchorGUID,
                                                 boolean     cascadedDelete,
                                                 DeleteScope deleteScope,
                                                 boolean     forLineage,
                                                 boolean     forDuplicateProcessing,
                                                 Date        effectiveTime,
                                                 String      methodName) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        final String memberGUIDParameterName = "anchoredMemberGUID";

        List<String> nestedAnchorGUIDs = this.claimAnchoredMembers(userId, anchorGUID, deleteScope, forLineage, forDuplicateProcessing, effectiveTime, methodName);

        if (nestedAnchorGUIDs == null)
        {
            return false;
        }

        /*
         * The nested anchors, deepest first - see the note at the top of this loop.
         */
        for (int nestedAnchor = nestedAnchorGUIDs.size() - 1; nestedAnchor >= 0; nestedAnchor--)
        {
            String nestedAnchorGUID = nestedAnchorGUIDs.get(nestedAnchor);

            /*
             * The member is re-read because the traversal may already have removed it: deleting one member
             * removes its own relationships, and a member that was reached that way is gone before this walk
             * reaches it.  An ordinary read of a soft-deleted entity does not answer with null - it refuses -
             * so the refusal is caught here rather than allowed to abandon the rest of the walk, which would
             * leave everything after it in place and fail the caller's delete outright.
             */
            EntityDetail nestedAnchorEntity = null;

            try
            {
                nestedAnchorEntity = repositoryHandler.getEntityByGUID(userId,
                                                                       nestedAnchorGUID,
                                                                       memberGUIDParameterName,
                                                                       OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                       forLineage,
                                                                       forDuplicateProcessing,
                                                                       effectiveTime,
                                                                       methodName);
            }
            catch (Exception alreadyGone)
            {
                log.debug("Anchored member " + nestedAnchorGUID + " is no longer retrievable ("
                                  + alreadyGone.getClass().getName() + "); the traversal has already removed it", alreadyGone);
            }

            if (nestedAnchorEntity != null)
            {
                this.deleteAnchoredBeanInRepository(userId,
                                                    externalSourceGUID,
                                                    externalSourceName,
                                                    nestedAnchorEntity.getGUID(),
                                                    memberGUIDParameterName,
                                                    nestedAnchorEntity.getType().getTypeDefGUID(),
                                                    nestedAnchorEntity.getType().getTypeDefName(),
                                                    cascadedDelete,
                                                    null,
                                                    null,
                                                    anchorGUID,
                                                    deleteScope,
                                                    forLineage,
                                                    forDuplicateProcessing,
                                                    effectiveTime,
                                                    methodName);
            }
        }

        return true;
    }


    /**
     * Find all of the elements that are anchored to an element, directly or indirectly, and claim them for the request.  Those that the user
     * is not permitted to delete are left out, or fail the request (see isDeletePermitted).  Nothing is deleted.
     *
     * @param userId calling user
     * @param anchorGUID element whose members are required - the user has been checked to be able to delete it
     * @param deleteScope elements covered by this request
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return list of guids, with the members of an element after the element itself, or null if the repository can not answer the query
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws PropertyServerException a problem with the repositories
     * @throws UserNotAuthorizedException the user is not permitted to make this request
     */
    private List<String> claimAnchoredMembers(String      userId,
                                              String      anchorGUID,
                                              DeleteScope deleteScope,
                                              boolean     forLineage,
                                              boolean     forDuplicateProcessing,
                                              Date        effectiveTime,
                                              String      methodName) throws InvalidParameterException,
                                                            PropertyServerException,
                                                            UserNotAuthorizedException
    {
        List<EntityDetail> firstPage;

        try
        {
            firstPage = this.getAnchoredMembers(userId, anchorGUID, forLineage, forDuplicateProcessing, 0, effectiveTime, methodName);
        }
        catch (Exception queryNotSupported)
        {
            log.debug("Anchored members of " + anchorGUID + " can not be retrieved by query (" +
                              queryNotSupported.getClass().getName() + ": " + queryNotSupported.getMessage() +
                              "); falling back to walking the relationships", queryNotSupported);
            return null;
        }

        /*
         * Anchors are discovered breadth-first and deleted depth-first.
         *
         * Nesting can go through any number of levels: an element anchored to this one can be an anchor
         * itself, and so can an element anchored to that.  Each level is found by the same query, so
         * discovery is a queue rather than a recursion, and it simply runs until nothing new is queued.
         *
         * Deletion runs the other way.  A nested anchor is recorded during discovery but deliberately not
         * deleted then: the elements anchored to it are still to be found, and deleting an anchor before its
         * members would break the rule the traversal has always followed - members first, anchor afterwards.
         * Because discovery is breadth-first, walking the discovered anchors backwards visits the deepest
         * first, which restores that order at every level.
         */
        Deque<String> anchorsToProcess  = new ArrayDeque<>();
        Set<String>   anchorsProcessed  = new HashSet<>();
        List<String>  nestedAnchorGUIDs = new ArrayList<>();

        anchorsToProcess.add(anchorGUID);

        while (! anchorsToProcess.isEmpty())
        {
            String currentAnchorGUID = anchorsToProcess.poll();

            if (! anchorsProcessed.add(currentAnchorGUID))
            {
                continue;
            }

            /*
             * Discovery pages by advancing an offset, because nothing is deleted while it runs.
             *
             * The traversal this replaced deleted each member as it claimed it, so its result set shrank as
             * it went and the next page was correctly read from offset zero.  Deferring deletion to the
             * reverse walk below - which is what allows an anchor to be deleted after its own members - takes
             * that away: the query answers with the same first page however many times it is asked, so
             * re-reading from zero discovers the first page and stops.  Anything beyond it is never found,
             * and since the anchor itself is still deleted, those members are left anchored to an element
             * that has gone.  An asset with more survey annotations than one page is exactly that case.
             */
            int startingFrom = 0;

            List<EntityDetail> members = (currentAnchorGUID.equals(anchorGUID))
                                                 ? firstPage
                                                 : this.getAnchoredMembers(userId, currentAnchorGUID, forLineage, forDuplicateProcessing, startingFrom, effectiveTime, methodName);

            while ((members != null) && (! members.isEmpty()))
            {
                /*
                 * Claim the whole page before anything is done with it.
                 *
                 * The members of one anchor are usually linked to each other, so removing the relationships
                 * of the first one leads straight to its siblings.  Those siblings are anchored to the element
                 * being deleted, so the traversal would happily delete them there and then - recursively, and
                 * to whatever depth the graph happens to have, which is the behaviour this method exists to
                 * replace.  Registering them first means that traversal recognises them as already spoken
                 * for and leaves them alone; each is then dealt with once, by the reverse walk below.
                 */
                for (EntityDetail member : members)
                {
                    if ((member != null) && (! currentAnchorGUID.equals(member.getGUID())) && (! deleteScope.isKnown(member.getGUID())))
                    {
                        /*
                         * A member that the user is not permitted to delete is left in place, but any element anchored to it is
                         * still considered.
                         */
                        if (this.isDeletePermitted(deleteScope, member, forLineage, forDuplicateProcessing, effectiveTime, methodName))
                        {
                            deleteScope.include(member.getGUID());
                            nestedAnchorGUIDs.add(member.getGUID());
                        }

                        /*
                         * Every member is queued as an anchor in its own right, and its own deletion deferred
                         * until the reverse walk, so that anything anchored to it is found first.
                         *
                         * A member does not have to be its own anchor to own a subgraph.  Annotations are now
                         * anchored to the asset that their survey reports describe, but annotations created
                         * before they were shared between surveys are anchored to the survey report that
                         * created them - and that report is anchored to the asset.  Deleting the asset has to
                         * reach those annotations through the report, two anchors deep.  Queueing only
                         * self-anchored members stopped at the report and left every one of them behind:
                         * orphaned, invisible to a marker sweep, and eventually the reason a later survey of
                         * the same asset fails.  A member with nothing anchored to it costs one query that
                         * returns nothing, and anchorsProcessed keeps the traversal finite.
                         */
                        anchorsToProcess.add(member.getGUID());
                    }
                }

                startingFrom = startingFrom + members.size();

                members = this.getAnchoredMembers(userId, currentAnchorGUID, forLineage, forDuplicateProcessing, startingFrom, effectiveTime, methodName);
            }
        }

        return nestedAnchorGUIDs;
    }


    /**
     * Delete an entity from the repository.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param entityGUID unique identifier of object to update
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param entityTypeGUID unique identifier of the entity's type
     * @param entityTypeName unique name of the entity's type
     * @param cascadedDelete     boolean indicating whether the delete request can cascade to dependent elements
     * @param strictDelete should the request fail if the user is not permitted to delete all of the elements that it covers?  If not, those
     *                     elements are left in place, and the rest are deleted.
     * @param validatingPropertyName name of property to verify - or null if no verification is required
     * @param validatingPropertyValue value of property to verify
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem removing the properties from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void deleteBeanInRepository(String       userId,
                                       String       externalSourceGUID,
                                       String       externalSourceName,
                                       String       entityGUID,
                                       String       entityGUIDParameterName,
                                       String       entityTypeGUID,
                                       String       entityTypeName,
                                       boolean      cascadedDelete,
                                       boolean      strictDelete,
                                       String       validatingPropertyName,
                                       String       validatingPropertyValue,
                                       boolean      forLineage,
                                       boolean      forDuplicateProcessing,
                                       Date         effectiveTime,
                                       String       methodName) throws InvalidParameterException,
                                                                       PropertyServerException,
                                                                       UserNotAuthorizedException
    {
        /*
         * A set rather than a list.  Every entity reached during the cascade is tested against this to decide
         * whether it is anchored to something already being deleted, so a linear scan here made the whole
         * traversal quadratic in the number of elements deleted - which is exactly the case that hurts, since
         * it is the large deletes that are slow to begin with.  Insertion order is preserved so that the
         * sequence remains readable when debugging.
         */
        DeleteScope deleteScope = new DeleteScope(userId, strictDelete);

        if ((strictDelete) || (! cascadedDelete))
        {
            this.validateDeleteRequest(userId,
                                       entityGUID,
                                       entityGUIDParameterName,
                                       entityTypeName,
                                       cascadedDelete,
                                       strictDelete,
                                       forLineage,
                                       forDuplicateProcessing,
                                       effectiveTime,
                                       methodName);
        }

        /*
         * This is one operation, however far it cascades.  Starting it here stamps every instance it soft-deletes
         * with the same lastOperationId; an operation already running on this thread - one that has cascaded into
         * this call - keeps its own.
         */
        boolean startedOperation = this.startOperation();

        try
        {
            this.deleteBeanInRepository(userId,
                                        externalSourceGUID,
                                        externalSourceName,
                                        entityGUID,
                                        entityGUIDParameterName,
                                        entityTypeGUID,
                                        entityTypeName,
                                        cascadedDelete,
                                        validatingPropertyName,
                                        validatingPropertyValue,
                                        deleteScope,
                                        forLineage,
                                        forDuplicateProcessing,
                                        effectiveTime,
                                        methodName);
        }
        finally
        {
            this.endOperation(startedOperation);
        }
    }


    /**
     * Start an operation on this thread, unless one is already running.  Every instance written until it ends
     * is stamped with its identifier.
     *
     * @return true if this call started the operation, and so must end it
     */
    protected boolean startOperation()
    {
        return operationId.startOperation();
    }


    /**
     * End the operation running on this thread if the caller started it.
     *
     * @param startedOperation the value returned by {@link #startOperation()}
     */
    protected void endOperation(boolean startedOperation)
    {
        if (startedOperation)
        {
            operationId.endOperation();
        }
    }


    /**
     * Reverse the delete or archive of an element.  The element can be any element that the delete or archive
     * removed - the one it was requested on or one it cascaded to - and everything the same operation removed is
     * brought back with it, since restoring part of an anchored graph would leave members anchored to an element
     * that is still gone.
     * <ul>
     *     <li>A soft-deleted element's last version was written by the delete that removed it, so it carries that
     *     delete's lastOperationId.  Every deleted entity carrying the same lastOperationId is restored, and then
     *     every deleted relationship carrying it whose two ends are both active - those inside the restored graph and
     *     those to elements outside it that still exist.  An element removed by an earlier, separate delete carries
     *     a different lastOperationId and stays deleted.  An element deleted before operation ids were recorded is
     *     restored on its own.</li>
     *     <li>An archived element carries a Memento classification written by the archive, so the Memento carries
     *     the archive's lastOperationId.  Every element whose Memento carries it has the classification removed and
     *     the archive suffix taken off its qualified name.  An archive removes no relationships, so there are none
     *     to restore.  An archive made before operation ids were recorded is found by walking from the element the
     *     archive was requested on, which its Memento names.</li>
     *     <li>A purged element is no longer in the repository and can not be restored.</li>
     * </ul>
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param entityGUID unique identifier of the deleted or archived element
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param methodName calling method
     * @throws InvalidParameterException the element is unknown, or is neither deleted nor archived
     * @throws PropertyServerException a problem restoring the elements in the repositories
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request
     */
    public void restoreBeanInRepository(String  userId,
                                        String  externalSourceGUID,
                                        String  externalSourceName,
                                        String  entityGUID,
                                        String  entityGUIDParameterName,
                                        boolean forDuplicateProcessing,
                                        String  methodName) throws InvalidParameterException,
                                                                   PropertyServerException,
                                                                   UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(entityGUID, entityGUIDParameterName, methodName);

        boolean startedOperation = this.startOperation();

        try
        {
            this.restoreBean(userId, externalSourceGUID, externalSourceName, entityGUID, entityGUIDParameterName, forDuplicateProcessing, methodName);
        }
        finally
        {
            this.endOperation(startedOperation);
        }
    }


    /**
     * Restore an element and whatever else the delete or archive that removed it changed.  See restoreBeanInRepository.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param entityGUID unique identifier of the deleted or archived element
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param methodName calling method
     * @throws InvalidParameterException the element is unknown, or is neither deleted nor archived
     * @throws PropertyServerException a problem restoring the elements in the repositories
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request
     */
    private void restoreBean(String  userId,
                             String  externalSourceGUID,
                             String  externalSourceName,
                             String  entityGUID,
                             String  entityGUIDParameterName,
                             boolean forDuplicateProcessing,
                             String  methodName) throws InvalidParameterException,
                                                        PropertyServerException,
                                                        UserNotAuthorizedException
    {
        EntityDetail entity = repositoryHandler.getEntityIncludingDeleted(userId, entityGUID, methodName);

        if (entity == null)
        {
            invalidParameterHandler.throwUnknownElement(userId,
                                                        entityGUID,
                                                        OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                        serviceName,
                                                        serverName,
                                                        methodName);
            return;
        }

        /*
         * Restoring an element puts back what a delete removed, so it needs the authority to delete it.
         */
        this.validateDeleteAuthority(userId, entity, methodName);

        if (entity.getStatus() == InstanceStatus.DELETED)
        {
            this.restoreDeletedBeans(userId, externalSourceGUID, externalSourceName, entity, forDuplicateProcessing, methodName);
        }
        else if (this.getMementoClassification(entity) != null)
        {
            this.restoreArchivedBeans(userId, externalSourceGUID, externalSourceName, entity, forDuplicateProcessing, methodName);
        }
        else
        {
            throw new InvalidParameterException(GenericHandlersErrorCode.NOTHING_TO_RESTORE.getMessageDefinition(entity.getType().getTypeDefName(),
                                                                                                                 entityGUID,
                                                                                                                 methodName),
                                                this.getClass().getName(),
                                                methodName,
                                                entityGUIDParameterName);
        }
    }


    /**
     * Restore everything removed by the soft delete that removed the supplied entity.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param deletedEntity the deleted entity
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param methodName calling method
     * @throws InvalidParameterException problem with the parameters
     * @throws PropertyServerException a problem restoring the elements in the repositories
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request
     */
    private void restoreDeletedBeans(String       userId,
                                     String       externalSourceGUID,
                                     String       externalSourceName,
                                     EntityDetail deletedEntity,
                                     boolean      forDuplicateProcessing,
                                     String       methodName) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        if (deletedEntity.getLastOperationId() == null)
        {
            repositoryHandler.restoreEntity(userId, externalSourceGUID, externalSourceName, deletedEntity.getGUID(), methodName);

            return;
        }

        SearchProperties     operationSearch   = this.getOperationIdSearchProperties(deletedEntity.getLastOperationId());
        List<InstanceStatus> deletedOnly      = Collections.singletonList(InstanceStatus.DELETED);

        /*
         * Everything is found before anything is restored.  A restored instance drops out of the search for
         * deleted instances, so restoring while paging would move the pages underneath the search.
         */
        List<String> entityGUIDs = new ArrayList<>();
        int          startFrom   = 0;

        List<EntityDetail> entities = repositoryHandler.findEntities(userId, null, null, operationSearch, deletedOnly, null, null, null,
                                                                     SequencingOrder.CREATION_DATE_RECENT, true, forDuplicateProcessing,
                                                                     startFrom, cascadeTraversalPageSize, null, methodName);

        while ((entities != null) && (! entities.isEmpty()))
        {
            for (EntityDetail entity : entities)
            {
                if ((entity != null) && (this.isRestorePermitted(userId, deletedEntity, entity, methodName)))
                {
                    entityGUIDs.add(entity.getGUID());
                }
            }

            startFrom = startFrom + entities.size();
            entities  = repositoryHandler.findEntities(userId, null, null, operationSearch, deletedOnly, null, null, null,
                                                       SequencingOrder.CREATION_DATE_RECENT, true, forDuplicateProcessing,
                                                       startFrom, cascadeTraversalPageSize, null, methodName);
        }

        if (! entityGUIDs.contains(deletedEntity.getGUID()))
        {
            entityGUIDs.add(deletedEntity.getGUID());
        }

        for (String guid : entityGUIDs)
        {
            repositoryHandler.restoreEntity(userId, externalSourceGUID, externalSourceName, guid, methodName);
        }

        List<Relationship> deletedRelationships = this.getRelationshipsDeletedBy(userId, deletedEntity.getLastOperationId(), forDuplicateProcessing, methodName);

        /*
         * A relationship comes back only if both its ends are active again.  An end outside the restored graph
         * that has since been deleted by something else keeps the relationship deleted with it.
         */
        for (Relationship relationship : deletedRelationships)
        {
            if ((relationship != null)
                    && (this.isActiveEntity(userId, relationship.getEntityOneProxy(), forDuplicateProcessing, methodName))
                    && (this.isActiveEntity(userId, relationship.getEntityTwoProxy(), forDuplicateProcessing, methodName)))
            {
                repositoryHandler.restoreRelationship(userId, externalSourceGUID, externalSourceName, relationship.getGUID(), methodName);
            }
        }
    }


    /**
     * Reverse the archive that archived the supplied entity: remove the Memento classification from every
     * element the archive classified, and take the archive suffix off their qualified names.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param archivedEntity an archived entity
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param methodName calling method
     * @throws InvalidParameterException problem with the parameters
     * @throws PropertyServerException a problem updating the elements in the repositories
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request
     */
    private void restoreArchivedBeans(String       userId,
                                      String       externalSourceGUID,
                                      String       externalSourceName,
                                      EntityDetail archivedEntity,
                                      boolean      forDuplicateProcessing,
                                      String       methodName) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException
    {
        final String archiveRootGUIDParameterName = "archiveRootGUID";

        Classification memento = this.getMementoClassification(archivedEntity);

        if (memento.getLastOperationId() != null)
        {
            /*
             * Every Memento the archive wrote carries its lastOperationId.  The search reads with forLineage so
             * that the archived elements are visible to it.
             */
            ClassificationCondition mementoCondition = new ClassificationCondition();

            mementoCondition.setName(OpenMetadataType.MEMENTO_CLASSIFICATION.typeName);
            mementoCondition.setMatchProperties(this.getOperationIdSearchProperties(memento.getLastOperationId()));

            SearchClassifications archivedByOperation = new SearchClassifications();

            archivedByOperation.setConditions(Collections.singletonList(mementoCondition));
            archivedByOperation.setMatchCriteria(MatchCriteria.ALL);

            List<EntityDetail> archivedEntities = new ArrayList<>();
            int                startFrom        = 0;

            List<EntityDetail> entities = repositoryHandler.findEntities(userId, null, null, null, null, archivedByOperation, null, null,
                                                                         SequencingOrder.CREATION_DATE_RECENT, true, forDuplicateProcessing,
                                                                         startFrom, cascadeTraversalPageSize, null, methodName);

            while ((entities != null) && (! entities.isEmpty()))
            {
                archivedEntities.addAll(entities);

                startFrom = startFrom + entities.size();
                entities  = repositoryHandler.findEntities(userId, null, null, null, null, archivedByOperation, null, null,
                                                           SequencingOrder.CREATION_DATE_RECENT, true, forDuplicateProcessing,
                                                           startFrom, cascadeTraversalPageSize, null, methodName);
            }

            List<EntityDetail> permittedEntities = new ArrayList<>();

            for (EntityDetail entity : archivedEntities)
            {
                if ((entity != null) && (this.isRestorePermitted(userId, archivedEntity, entity, methodName)))
                {
                    permittedEntities.add(entity);
                }
            }

            for (EntityDetail entity : permittedEntities)
            {
                this.restoreArchivedBean(userId, externalSourceGUID, externalSourceName, entity, archiveRootGUIDParameterName, forDuplicateProcessing, methodName);
            }

            return;
        }

        /*
         * An archive made before operation ids were recorded.  The Memento names the element the archive was
         * requested on; the archive is reversed from there.
         */
        String         archiveRootGUID = memento.getClassificationOriginGUID();
        EntityDetail   archiveRoot     = archivedEntity;

        if ((archiveRootGUID != null) && (! archiveRootGUID.equals(archivedEntity.getGUID())))
        {
            archiveRoot = repositoryHandler.getEntityByGUID(userId,
                                                            archiveRootGUID,
                                                            archiveRootGUIDParameterName,
                                                            OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                            true,
                                                            forDuplicateProcessing,
                                                            null,
                                                            methodName);
        }

        /*
         * The archive took the root and the elements the archive walk reaches from it; the same walk finds them
         * again.  Only those carrying a Memento from this archive are restored - an element archived separately
         * keeps its own.
         */
        AnchorIdentifiers anchorIdentifiers = this.getAnchorsFromAnchorsClassification(archiveRoot, methodName);
        EntityDetail      anchorEntity      = archiveRoot;
        boolean           isAnchored        = (anchorIdentifiers != null)
                                                      && (anchorIdentifiers.anchorGUID != null)
                                                      && (! anchorIdentifiers.anchorGUID.equals(archiveRoot.getGUID()));

        if (isAnchored)
        {
            anchorEntity = repositoryHandler.getEntityByGUID(userId,
                                                             anchorIdentifiers.anchorGUID,
                                                             archiveRootGUIDParameterName,
                                                             OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                             true,
                                                             forDuplicateProcessing,
                                                             null,
                                                             methodName);
        }

        List<ArchiveTarget> archiveTargets = new ArrayList<>();

        this.collectArchiveTargets(userId,
                                   archiveRoot,
                                   archiveRootGUIDParameterName,
                                   ClassificationOrigin.ASSIGNED,
                                   anchorEntity,
                                   isAnchored,
                                   true,
                                   new DeleteScope(null, false),
                                   archiveTargets,
                                   forDuplicateProcessing,
                                   null,
                                   methodName);

        List<ArchiveTarget> restoreTargets = new ArrayList<>();

        for (ArchiveTarget archiveTarget : archiveTargets)
        {
            Classification entityMemento = this.getMementoClassification(archiveTarget.entity());

            if ((entityMemento != null)
                    && ((entityMemento.getClassificationOriginGUID() == null) || (entityMemento.getClassificationOriginGUID().equals(archiveRoot.getGUID())))
                    && (this.isRestorePermitted(userId, archivedEntity, archiveTarget.entity(), methodName)))
            {
                restoreTargets.add(archiveTarget);
            }
        }

        for (ArchiveTarget restoreTarget : restoreTargets)
        {
            this.restoreArchivedBean(userId, externalSourceGUID, externalSourceName, restoreTarget.entity(), restoreTarget.guidParameterName(), forDuplicateProcessing, methodName);
        }
    }


    /**
     * Decide whether an element is to be restored along with the requested element.  An element that the user is not permitted to delete is
     * logged and left as it is.
     *
     * @param userId calling user
     * @param requestedEntity element that the request is for - the user has been checked to be able to restore it
     * @param entity element that may be restored with it - this may be the requested element
     * @param methodName calling method
     * @return true if the element can be restored
     * @throws PropertyServerException a problem with the security service
     */
    private boolean isRestorePermitted(String       userId,
                                       EntityDetail requestedEntity,
                                       EntityDetail entity,
                                       String       methodName) throws PropertyServerException
    {
        try
        {
            this.validateMemberDelete(userId, requestedEntity, entity, methodName);

            return true;
        }
        catch (UserNotAuthorizedException | InvalidParameterException refused)
        {
            this.logRetainedElement(userId, requestedEntity, entity, methodName);

            return false;
        }
    }


    /**
     * Decide whether an element is to be deleted, archived or purged as part of a wider request.  If the user is not permitted to delete
     * the element, the request fails if it has strictDelete set.  Otherwise, the element is left as it is.  Its anchor is about to go, and
     * so the anchor's zones and ownership in its Anchors classification are checked, because they are used to control access to the element
     * from now on.
     *
     * @param deleteScope details of the request
     * @param entity element that may be deleted
     * @param forLineage the request is to support lineage retrieval
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for
     * @param methodName calling method
     * @return true if the element can be deleted
     * @throws InvalidParameterException strictDelete is set, and the element is not visible to the user
     * @throws PropertyServerException a problem with the security service
     * @throws UserNotAuthorizedException strictDelete is set, and the user is not permitted to delete the element
     */
    private boolean isDeletePermitted(DeleteScope  deleteScope,
                                      EntityDetail entity,
                                      boolean      forLineage,
                                      boolean      forDuplicateProcessing,
                                      Date         effectiveTime,
                                      String       methodName) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException
    {
        final String entityGUIDParameterName = "retainedElementGUID";

        if (deleteScope.getUserId() == null)
        {
            return true;
        }

        if (deleteScope.isRetained(entity.getGUID()))
        {
            return false;
        }

        try
        {
            this.validateMemberDelete(deleteScope.getUserId(), deleteScope.getAuthorizedEntity(), entity, methodName);

            return true;
        }
        catch (UserNotAuthorizedException | InvalidParameterException refused)
        {
            if (deleteScope.isStrictDelete())
            {
                throw refused;
            }

            deleteScope.retain(entity.getGUID());

            if (deleteScope.isCheckOnly())
            {
                return false;
            }

            this.logRetainedElement(deleteScope.getUserId(), deleteScope.getAuthorizedEntity(), entity, methodName);

            if ((entity.getStatus() != InstanceStatus.DELETED) && (this.getRecordedGoverningAnchor(entity, methodName) != null))
            {
                this.synchronizeAnchorsZoneMembership(entity.getGUID(),
                                                      entityGUIDParameterName,
                                                      entity.getType().getTypeDefName(),
                                                      forLineage,
                                                      forDuplicateProcessing,
                                                      effectiveTime,
                                                      methodName);
            }

            return false;
        }
    }


    /**
     * Check that a user is permitted to delete an element as part of a wider request.  The user has already been checked to be able to delete
     * the authorized element, and that covers the members that are governed by the same zones and ownership.  All others are checked.
     *
     * @param userId calling user
     * @param authorizedEntity element that the user can delete
     * @param entity element to check
     * @param methodName calling method
     * @throws InvalidParameterException the element is not visible to the user
     * @throws PropertyServerException a problem with the security service
     * @throws UserNotAuthorizedException the user is not permitted to delete the element
     */
    private void validateMemberDelete(String       userId,
                                      EntityDetail authorizedEntity,
                                      EntityDetail entity,
                                      String       methodName) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException
    {
        if ((authorizedEntity != null)
                && ((entity.getGUID().equals(authorizedEntity.getGUID())) || (this.isGovernedWith(authorizedEntity, entity, methodName))))
        {
            return;
        }

        EntityDetail governingAnchor = this.getRecordedGoverningAnchor(entity, methodName);

        if (governingAnchor != null)
        {
            this.validateAnchorEntity(userId, entity, governingAnchor, false, false, false, methodName);
        }
        else
        {
            securityVerifier.validateUserForElementRead(userId, entity, false, repositoryHelper, serviceName, methodName);
        }

        this.validateDeleteAuthority(userId, entity, methodName);
    }


    /**
     * Log that an element has been left as it is because the user is not permitted to delete it.
     *
     * @param userId calling user
     * @param authorizedEntity element that it would have been deleted, archived or restored with
     * @param entity element that is left
     * @param methodName calling method
     */
    private void logRetainedElement(String       userId,
                                    EntityDetail authorizedEntity,
                                    EntityDetail entity,
                                    String       methodName)
    {
        EntityDetail relatedEntity = (authorizedEntity == null) ? entity : authorizedEntity;

        auditLog.logMessage(methodName,
                            GenericHandlersAuditCode.RETAINED_PROTECTED_ELEMENT.getMessageDefinition(methodName,
                                                                                                     entity.getType().getTypeDefName(),
                                                                                                     entity.getGUID(),
                                                                                                     relatedEntity.getType().getTypeDefName(),
                                                                                                     relatedEntity.getGUID(),
                                                                                                     userId));
    }


    /**
     * Do the zones and ownership that were used to check the requested element also govern this member?  They do not if the member has
     * zones or ownership of its own, if it is anchored to a different element, or if the requested element is itself a member of the same
     * anchor and overrides the anchor's zones or ownership.
     *
     * @param requestedEntity element that the request is for
     * @param entity element that is being archived or restored with it
     * @param methodName calling method
     * @return boolean
     */
    private boolean isGovernedWith(EntityDetail requestedEntity,
                                   EntityDetail entity,
                                   String       methodName)
    {
        AnchorIdentifiers entityAnchor = this.getAnchorsFromAnchorsClassification(entity, methodName);

        if ((this.hasOwnGovernance(entity)) || (entityAnchor == null) || (entityAnchor.anchorGUID == null))
        {
            return false;
        }

        if (entityAnchor.anchorGUID.equals(requestedEntity.getGUID()))
        {
            return true;
        }

        AnchorIdentifiers requestedAnchor = this.getAnchorsFromAnchorsClassification(requestedEntity, methodName);

        return (requestedAnchor != null)
                && (entityAnchor.anchorGUID.equals(requestedAnchor.anchorGUID))
                && (! this.hasOwnGovernance(requestedEntity));
    }


    /**
     * Change the qualified name of an element as part of archiving or restoring it.  The user has already been checked to be able to
     * archive the element, and so does not need permission to update its properties as well.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param entityGUID unique identifier of the element
     * @param entityGUIDParameterName name of the parameter supplying its GUID
     * @param entityTypeName type of the element
     * @param qualifiedName new qualified name
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException the qualified name is already in use
     * @throws PropertyServerException a problem updating the entity in the repositories
     * @throws UserNotAuthorizedException the repository refused the request
     */
    private void renameArchivedBean(String  userId,
                                    String  externalSourceGUID,
                                    String  externalSourceName,
                                    String  entityGUID,
                                    String  entityGUIDParameterName,
                                    String  entityTypeName,
                                    String  qualifiedName,
                                    boolean forDuplicateProcessing,
                                    Date    effectiveTime,
                                    String  methodName) throws InvalidParameterException,
                                                               PropertyServerException,
                                                               UserNotAuthorizedException
    {
        /*
         * The current version is needed, since the classifications of a restored element have just been changed.
         */
        EntityDetail entity = repositoryHandler.getEntityByGUID(userId,
                                                                entityGUID,
                                                                entityGUIDParameterName,
                                                                entityTypeName,
                                                                true,
                                                                forDuplicateProcessing,
                                                                effectiveTime,
                                                                methodName);

        InstanceProperties updateProperties = repositoryHelper.addStringPropertyToInstance(serviceName, null, OpenMetadataProperty.QUALIFIED_NAME.name, qualifiedName, methodName);

        this.validateUniqueProperties(entityGUID, entityTypeName, updateProperties, effectiveTime, methodName);

        repositoryHandler.updateEntityProperties(userId,
                                                 externalSourceGUID,
                                                 externalSourceName,
                                                 entityGUID,
                                                 entity,
                                                 entity.getType().getTypeDefGUID(),
                                                 entityTypeName,
                                                 this.setUpNewProperties(true, updateProperties, entity.getProperties(), entityTypeName, methodName),
                                                 methodName);
    }


    /**
     * Restore one archived entity: remove its Memento classification and take the archive suffix off its
     * qualified name.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param entity the archived entity
     * @param entityGUIDParameterName name of the parameter supplying its GUID
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param methodName calling method
     * @throws InvalidParameterException problem with the parameters
     * @throws PropertyServerException a problem updating the entity in the repositories
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request
     */
    private void restoreArchivedBean(String       userId,
                                     String       externalSourceGUID,
                                     String       externalSourceName,
                                     EntityDetail entity,
                                     String       entityGUIDParameterName,
                                     boolean      forDuplicateProcessing,
                                     String       methodName) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        Classification entityMemento = this.getMementoClassification(entity);

        if (entityMemento != null)
        {
            repositoryHandler.declassifyEntity(userId,
                                               externalSourceGUID,
                                               externalSourceName,
                                               entity.getGUID(),
                                               entity,
                                               entityGUIDParameterName,
                                               entity.getType().getTypeDefName(),
                                               OpenMetadataType.MEMENTO_CLASSIFICATION.typeGUID,
                                               OpenMetadataType.MEMENTO_CLASSIFICATION.typeName,
                                               entityMemento,
                                               true,
                                               forDuplicateProcessing,
                                               null,
                                               methodName);

            String qualifiedName = repositoryHelper.getStringProperty(serviceName,
                                                                      OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                      entity.getProperties(),
                                                                      methodName);

            if ((qualifiedName != null) && (qualifiedName.contains(archivedQualifiedNameMarker)))
            {
                this.renameArchivedBean(userId,
                                        externalSourceGUID,
                                        externalSourceName,
                                        entity.getGUID(),
                                        entityGUIDParameterName,
                                        entity.getType().getTypeDefName(),
                                        qualifiedName.substring(0, qualifiedName.lastIndexOf(archivedQualifiedNameMarker)),
                                        forDuplicateProcessing,
                                        null,
                                        methodName);
            }
        }
    }


    /**
     * Restore a soft-deleted relationship on its own.  Both its ends must be active.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param relationshipGUID unique identifier of the deleted relationship
     * @param relationshipGUIDParameterName name of parameter supplying the GUID
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param methodName calling method
     * @throws InvalidParameterException the relationship is unknown, is not deleted, or an end is not active
     * @throws PropertyServerException a problem restoring the relationship in the repositories
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request
     */
    public void restoreRelationshipInRepository(String  userId,
                                                String  externalSourceGUID,
                                                String  externalSourceName,
                                                String  relationshipGUID,
                                                String  relationshipGUIDParameterName,
                                                boolean forDuplicateProcessing,
                                                String  methodName) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, relationshipGUIDParameterName, methodName);

        Relationship relationship = repositoryHandler.getRelationshipIncludingDeleted(userId, relationshipGUID, methodName);

        if (relationship == null)
        {
            invalidParameterHandler.throwUnknownElement(userId,
                                                        relationshipGUID,
                                                        OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                        serviceName,
                                                        serverName,
                                                        methodName);
            return;
        }

        if (relationship.getStatus() != InstanceStatus.DELETED)
        {
            throw new InvalidParameterException(GenericHandlersErrorCode.NOTHING_TO_RESTORE.getMessageDefinition(relationship.getType().getTypeDefName(),
                                                                                                                 relationshipGUID,
                                                                                                                 methodName),
                                                this.getClass().getName(),
                                                methodName,
                                                relationshipGUIDParameterName);
        }

        /*
         * The ends are read as ordinary, active elements: a relationship to an element that is itself deleted can
         * not come back on its own, and the read refuses.
         */
        this.validateRelationshipChange(userId, relationship, false, true, forDuplicateProcessing, null, methodName);

        repositoryHandler.restoreRelationship(userId, externalSourceGUID, externalSourceName, relationshipGUID, methodName);
    }


    /**
     * Undo the last update to a relationship, restoring its previous properties.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param relationshipGUID unique identifier of the relationship
     * @param relationshipGUIDParameterName name of parameter supplying the GUID
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return the relationship after the undo
     * @throws InvalidParameterException the relationship is unknown
     * @throws PropertyServerException a problem in the repositories, including a relationship with no previous version
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request
     */
    public Relationship undoRelationshipUpdateInRepository(String  userId,
                                                           String  externalSourceGUID,
                                                           String  externalSourceName,
                                                           String  relationshipGUID,
                                                           String  relationshipGUIDParameterName,
                                                           boolean forLineage,
                                                           boolean forDuplicateProcessing,
                                                           Date    effectiveTime,
                                                           String  methodName) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, relationshipGUIDParameterName, methodName);

        Relationship relationship = repositoryHandler.getRelationshipByGUID(userId,
                                                                            relationshipGUID,
                                                                            relationshipGUIDParameterName,
                                                                            null,
                                                                            effectiveTime,
                                                                            methodName);

        this.validateRelationshipChange(userId, relationship, false, forLineage, forDuplicateProcessing, effectiveTime, methodName);

        return repositoryHandler.undoRelationshipUpdate(userId, externalSourceGUID, externalSourceName, relationshipGUID, methodName);
    }


    /**
     * Search properties matching the instances written by one operation.
     *
     * @param operationIdValue the operation's identifier
     * @return search properties
     */
    private SearchProperties getOperationIdSearchProperties(String operationIdValue)
    {
        PrimitivePropertyValue operationIdPropertyValue = new PrimitivePropertyValue();

        operationIdPropertyValue.setPrimitiveDefCategory(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING);
        operationIdPropertyValue.setTypeGUID(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING.getGUID());
        operationIdPropertyValue.setTypeName(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING.getName());
        operationIdPropertyValue.setPrimitiveValue(operationIdValue);

        PropertyCondition operationIdCondition = new PropertyCondition();

        operationIdCondition.setProperty(OpenMetadataProperty.LAST_OPERATION_ID.name);
        operationIdCondition.setOperator(PropertyComparisonOperator.EQ);
        operationIdCondition.setValue(operationIdPropertyValue);

        SearchProperties searchProperties = new SearchProperties();

        searchProperties.setConditions(Collections.singletonList(operationIdCondition));
        searchProperties.setMatchCriteria(MatchCriteria.ALL);

        return searchProperties;
    }


    /**
     * Is the entity at one end of a relationship active?
     *
     * @param userId calling user
     * @param entityProxy the end
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param methodName calling method
     * @return true if an ordinary read returns it
     */
    private boolean isActiveEntity(String      userId,
                                   EntityProxy entityProxy,
                                   boolean     forDuplicateProcessing,
                                   String      methodName)
    {
        final String entityGUIDParameterName = "relationshipEnd.getGUID()";

        try
        {
            return repositoryHandler.getEntityByGUID(userId,
                                                     entityProxy.getGUID(),
                                                     entityGUIDParameterName,
                                                     OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                     true,
                                                     forDuplicateProcessing,
                                                     null,
                                                     methodName) != null;
        }
        catch (Exception notActive)
        {
            return false;
        }
    }


    /**
     * Delete an entity from the repository as part of a cascade that may already have deleted other entities.
     * <br>
     * The set of deleted entities is shared with the caller so that an element reached from this entity's
     * members - a connection anchored to a digital product, found through the product's asset - is recognised
     * as belonging to an element that is being deleted even though the delete of that element has not yet
     * registered it.  A fresh set at every level, which is what the cascade used to start with, loses that
     * knowledge and leaves such elements behind with an anchor that no longer exists.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param entityGUID unique identifier of object to update
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param entityTypeGUID unique identifier of the entity's type
     * @param entityTypeName unique name of the entity's type
     * @param cascadedDelete     boolean indicating whether the delete request can cascade to dependent elements
     * @param validatingPropertyName name of property to verify - or null if no verification is required
     * @param validatingPropertyValue value of property to verify
     * @param deleteScope elements covered by the request that this delete is part of
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem removing the properties from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    private void deleteBeanInRepository(String       userId,
                                        String       externalSourceGUID,
                                        String       externalSourceName,
                                        String       entityGUID,
                                        String       entityGUIDParameterName,
                                        String       entityTypeGUID,
                                        String       entityTypeName,
                                        boolean      cascadedDelete,
                                        String       validatingPropertyName,
                                        String       validatingPropertyValue,
                                        DeleteScope  deleteScope,
                                        boolean      forLineage,
                                        boolean      forDuplicateProcessing,
                                        Date         effectiveTime,
                                        String       methodName) throws InvalidParameterException,
                                                                        PropertyServerException,
                                                                        UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(entityGUID, entityGUIDParameterName, methodName);

        EntityDetail  entity = repositoryHandler.getEntityByGUID(userId,
                                                                 entityGUID,
                                                                 entityGUIDParameterName,
                                                                 entityTypeName,
                                                                 forLineage,
                                                                 forDuplicateProcessing,
                                                                 effectiveTime,
                                                                 methodName);

        /*
         * An element that is deleted along with another one has already been checked (see getPermittedNestedEntity).
         */
        boolean isRequestedElement = (deleteScope.getAuthorizedEntity() == null);

        if (isRequestedElement)
        {
            this.validateElementDelete(userId, entity, entityGUIDParameterName, entityTypeName, deleteScope, forLineage, forDuplicateProcessing, effectiveTime, methodName);
        }

        EntityDetail previouslyChecked = deleteScope.getAuthorizedEntity();
        EntityDetail anchorEntity      = this.getRecordedGoverningAnchor(entity, methodName);

        deleteScope.setAuthorizedEntity(entity);
        deleteScope.include(entity.getGUID());

        /*
         * The anchorEntity is null when the entity has no Anchors classification, and when it is its own anchor.
         * Both mean the entity is the anchor of its own graph.
         * Only an entity anchored to something else is deleted as a member of that other element's graph.
         */
        if (anchorEntity != null)
        {
            this.deleteAnchoredBeanInRepository(userId,
                                                externalSourceGUID,
                                                externalSourceName,
                                                entityGUID,
                                                entityGUIDParameterName,
                                                entityTypeGUID,
                                                entityTypeName,
                                                cascadedDelete,
                                                validatingPropertyName,
                                                validatingPropertyValue,
                                                anchorEntity.getGUID(),
                                                deleteScope,
                                                forLineage,
                                                forDuplicateProcessing,
                                                effectiveTime,
                                                methodName);
        }
        else
        {
            /*
             * This entity is its own anchor, so anything anchored to it is being deleted with it.  Ask for
             * those members directly - one query returns the whole anchored set, at any depth - rather than
             * discovering them by descending through the relationships.  See deleteAnchoredMembersByQuery for
             * why that matters and for what happens on a repository that cannot answer the query: it returns
             * false, and the traversal below finds the members exactly as it always did.
             */
            this.deleteAnchoredMembersByQuery(userId,
                                              externalSourceGUID,
                                              externalSourceName,
                                              entity.getGUID(),
                                              cascadedDelete,
                                              deleteScope,
                                              forLineage,
                                              forDuplicateProcessing,
                                              effectiveTime,
                                              methodName);

            this.deleteAnchoredBeanInRepository(userId,
                                                externalSourceGUID,
                                                externalSourceName,
                                                entityGUID,
                                                entityGUIDParameterName,
                                                entityTypeGUID,
                                                entityTypeName,
                                                cascadedDelete,
                                                validatingPropertyName,
                                                validatingPropertyValue,
                                                entity.getGUID(),
                                                deleteScope,
                                                forLineage,
                                                forDuplicateProcessing,
                                                effectiveTime,
                                                methodName);
        }

        deleteScope.setAuthorizedEntity(previouslyChecked);
    }


    /**
     * Check that the user is permitted to delete the element that a request is made on.
     *
     * @param userId calling user
     * @param entity element to delete
     * @param entityGUIDParameterName name of the parameter supplying its GUID
     * @param entityTypeName type of the element
     * @param deleteScope elements covered by this request
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws PropertyServerException a problem with the repositories
     * @throws UserNotAuthorizedException the user is not permitted to make this request
     */
    private void validateElementDelete(String       userId,
                                       EntityDetail entity,
                                       String       entityGUIDParameterName,
                                       String       entityTypeName,
                                       DeleteScope  deleteScope,
                                       boolean      forLineage,
                                       boolean      forDuplicateProcessing,
                                       Date         effectiveTime,
                                       String       methodName) throws InvalidParameterException,
                                                            PropertyServerException,
                                                            UserNotAuthorizedException
    {
        EntityDetail anchorEntity = this.validateEntityAndAnchorForRead(userId,
                                                                        entityTypeName,
                                                                        entity,
                                                                        entityGUIDParameterName,
                                                                        true,
                                                                        true,
                                                                        false,
                                                                        forLineage,
                                                                        forDuplicateProcessing,
                                                                        effectiveTime,
                                                                        methodName);

        if ((anchorEntity == null) || (anchorEntity.getGUID().equals(entity.getGUID())))
        {
            securityVerifier.validateUserForElementDelete(userId, entity, repositoryHelper, serviceName, methodName);
        }
        else
        {
            this.validateDeleteFromAnchor(userId, anchorEntity, entity, methodName);

            /*
             * Nothing is reported if the anchor element is itself being deleted in the same request, since its
             * attachments are then deleted along with it rather than being curated.
             */
            if (! deleteScope.isIncluded(anchorEntity.getGUID()))
            {
                this.logAttachmentActivity(userId, entity.getType().getTypeDefName(), entity.getGUID(), anchorEntity, true, methodName);
            }
        }
    }


    /**
     * Check that a delete request can complete before anything is changed.  If strictDelete is set, the user must be permitted to delete
     * everything that the request covers.  If the request is not cascaded, there must be no nested elements.
     *
     * @param userId calling user
     * @param entityGUID unique identifier of the element to delete
     * @param entityGUIDParameterName name of the parameter supplying its GUID
     * @param entityTypeName type of the element
     * @param cascadedDelete does the request cover nested elements?
     * @param strictDelete should the request fail if the user is not permitted to delete all of the elements that it covers?
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws PropertyServerException a problem with the repositories
     * @throws UserNotAuthorizedException the user is not permitted to make this request
     */
    private void validateDeleteRequest(String  userId,
                                        String  entityGUID,
                                        String  entityGUIDParameterName,
                                        String  entityTypeName,
                                        boolean cascadedDelete,
                                        boolean strictDelete,
                                        boolean forLineage,
                                        boolean forDuplicateProcessing,
                                        Date    effectiveTime,
                                        String  methodName) throws InvalidParameterException,
                                                            PropertyServerException,
                                                            UserNotAuthorizedException
    {
        EntityDetail entity = repositoryHandler.getEntityByGUID(userId,
                                                                entityGUID,
                                                                entityGUIDParameterName,
                                                                entityTypeName,
                                                                forLineage,
                                                                forDuplicateProcessing,
                                                                effectiveTime,
                                                                methodName);

        this.validateMemberDelete(userId, null, entity, methodName);

        if (! cascadedDelete)
        {
            this.validateNoNestedElements(userId, entity, null, forLineage, forDuplicateProcessing, effectiveTime);
        }

        /*
         * These checks have their own scope since the delete starts afresh.
         */
        DeleteScope         checkScope     = new DeleteScope(userId, strictDelete, true);
        List<ArchiveTarget> requestTargets = new ArrayList<>();

        this.collectRequestTargets(userId,
                                   entity,
                                   entityGUIDParameterName,
                                   ClassificationOrigin.ASSIGNED,
                                   cascadedDelete,
                                   forLineage,
                                   checkScope,
                                   requestTargets,
                                   forLineage,
                                   forDuplicateProcessing,
                                   effectiveTime,
                                   methodName);

        if (! cascadedDelete)
        {
            this.validateNoOtherNestedElements(userId, entity, requestTargets, checkScope, forLineage, forDuplicateProcessing, effectiveTime);
        }
    }


    /**
     * Permanently remove an entity from the repository.  This is only possible on an entity that has already
     * been soft-deleted - that is the classic OMRS lifecycle (soft-delete, then purge) enforced by
     * repositoryHandler.purgeEntity()/the underlying repository connector.
     * <br><br>
     * The entity is retrieved "as of now" (rather than through the usual active-only lookup, which would reject
     * an already-deleted entity outright) purely so its visibility/security can be checked before the purge is
     * allowed to proceed.  entityTypeGUID/entityTypeName passed to purgeEntity() itself are expected to be a
     * generic placeholder (eg OpenMetadataRoot) rather than the entity's own specific type, exactly as
     * deleteBeanInRepository() already does, since purgeEntity()'s own type-compatibility check accepts any
     * ancestor of the entity's real type.
     *
     * @param userId calling user
     * @param entityGUID unique identifier of object to purge
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param entityTypeGUID unique identifier of the entity's type (or a generic placeholder such as OpenMetadataRoot)
     * @param entityTypeName unique name of the entity's type (or a generic placeholder such as OpenMetadataRoot)
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem removing the properties from the repositories, or the entity has
     *                                  not already been deleted.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void purgeBeanInRepository(String  userId,
                                      String  entityGUID,
                                      String  entityGUIDParameterName,
                                      String  entityTypeGUID,
                                      String  entityTypeName,
                                      boolean forLineage,
                                      boolean forDuplicateProcessing,
                                      Date    effectiveTime,
                                      String  methodName) throws InvalidParameterException,
                                                                 PropertyServerException,
                                                                 UserNotAuthorizedException
    {
        this.purgeBeanInRepository(userId,
                                   null,
                                   null,
                                   entityGUID,
                                   entityGUIDParameterName,
                                   entityTypeGUID,
                                   entityTypeName,
                                   false,
                                   false,
                                   forLineage,
                                   forDuplicateProcessing,
                                   effectiveTime,
                                   methodName);
    }


    /**
     * Permanently remove an entity from the repository, optionally taking everything anchored to it, or nested in it, as well.
     * <br><br>
     * A delete has always been able to cascade to anchored elements; a purge could not, and its
     * cascadedDelete flag was silently ignored.  That left anchored content behind whenever an element was
     * purged rather than deleted - orphaned, and unreachable by any search that goes through an anchor, so
     * nothing could tidy it up afterwards either.
     * <br><br>
     * The traversal is the same shape as the delete cascade: anchors are discovered breadth-first and removed
     * deepest-first, so a member always goes before the anchor it belongs to.  It differs in two ways that the
     * purge lifecycle forces.  The members are searched for including those already soft-deleted, because that
     * is the state a purge works on.  And each member is soft-deleted before it is purged, because the OMRS
     * lifecycle the repository connectors enforce only allows a purge of an instance that is already deleted -
     * the soft delete is therefore expected to fail harmlessly for anything already in that state.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability that owns the content - null for local
     * @param externalSourceName name of the software capability that owns the content - null for local
     * @param entityGUID unique identifier of the entity to purge
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param entityTypeGUID unique identifier of the entity's type
     * @param entityTypeName unique name of the entity's type
     * @param cascadedDelete purge the elements anchored to this one, and those nested in it, as well
     * @param strictDelete should the request fail if the user is not permitted to purge all of these elements?  If not, those
     *                     elements are left in place, and the rest are purged.
     * @param forLineage the request is to support lineage retrieval
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier is null or invalid in some way
     * @throws PropertyServerException a problem with the metadata store, or the entity has not already been deleted
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request
     */
    public void purgeBeanInRepository(String  userId,
                                      String  externalSourceGUID,
                                      String  externalSourceName,
                                      String  entityGUID,
                                      String  entityGUIDParameterName,
                                      String  entityTypeGUID,
                                      String  entityTypeName,
                                      boolean cascadedDelete,
                                      boolean strictDelete,
                                      boolean forLineage,
                                      boolean forDuplicateProcessing,
                                      Date    effectiveTime,
                                      String  methodName) throws InvalidParameterException,
                                                                 PropertyServerException,
                                                                 UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(entityGUID, entityGUIDParameterName, methodName);

        /*
         * A purge removes an entity that has already been soft-deleted, so the entity it is about to
         * remove has to be readable whatever its status.  This used to ask for the entity as of "now",
         * which worked only because a point-in-time retrieval happened to return deleted entities; once
         * that retrieval answers as at the time requested - where a deleted entity is not known - the
         * purge could no longer see its own target and left the entity soft-deleted instead.
         */
        EntityDetail entity = repositoryHandler.getEntityIncludingDeleted(userId, entityGUID, methodName);

        if (entity != null)
        {
            this.validateDeleteAuthority(userId, entity, methodName);

            /*
             * An element owned by an external source can only be purged by that source, as for any other change.
             */
            errorHandler.validateProvenance(userId, entity, entityGUID, externalSourceGUID, externalSourceName, methodName);

            if (cascadedDelete)
            {
                this.purgeAnchoredBeansInRepository(userId,
                                                    externalSourceGUID,
                                                    externalSourceName,
                                                    entity,
                                                    strictDelete,
                                                    forLineage,
                                                    forDuplicateProcessing,
                                                    effectiveTime,
                                                    methodName);
            }

            /*
             * The repositories only purge an entity that has been soft-deleted, so a live entity is deleted first.
             */
            if (entity.getStatus() != InstanceStatus.DELETED)
            {
                repositoryHandler.removeEntity(userId,
                                               externalSourceGUID,
                                               externalSourceName,
                                               entityGUID,
                                               entityGUIDParameterName,
                                               entityTypeGUID,
                                               entityTypeName,
                                               null,
                                               null,
                                               null,
                                               null,
                                               null,
                                               null,
                                               forLineage,
                                               forDuplicateProcessing,
                                               effectiveTime,
                                               methodName);
            }
        }

        repositoryHandler.purgeEntity(userId, entityGUID, entityTypeGUID, entityTypeName, methodName);
    }


    /**
     * Permanently remove everything that a cascaded purge of an element extends to.  The element itself is left for the caller.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param requestedEntity element that is being purged - the user has been checked to be able to delete it
     * @param strictDelete should the request fail if the user is not permitted to purge all of the elements?
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws PropertyServerException a problem with the repositories
     * @throws UserNotAuthorizedException the user is not permitted to make this request
     */
    private void purgeAnchoredBeansInRepository(String       userId,
                                                String       externalSourceGUID,
                                                String       externalSourceName,
                                                EntityDetail requestedEntity,
                                                boolean      strictDelete,
                                                boolean      forLineage,
                                                boolean      forDuplicateProcessing,
                                                Date         effectiveTime,
                                                String       methodName) throws InvalidParameterException,
                                                            PropertyServerException,
                                                            UserNotAuthorizedException
    {
        final String memberGUIDParameterName = "anchoredMemberGUID";

        for (EntityDetail memberEntity : this.getPurgeTargets(userId, requestedEntity, strictDelete, forLineage, forDuplicateProcessing, effectiveTime, methodName))
        {
            /*
             * A purge only succeeds on an instance that is already soft-deleted.  The member is re-read rather
             * than trusted from discovery, because the traversal may have removed it already - anything
             * anchored to a member that has since gone is gone with it.
             */
            EntityDetail currentMember = repositoryHandler.getEntityIncludingDeleted(userId, memberEntity.getGUID(), methodName);

            if (currentMember == null)
            {
                continue;
            }

            if (currentMember.getStatus() != InstanceStatus.DELETED)
            {
                try
                {
                    repositoryHandler.removeEntity(userId,
                                                   externalSourceGUID,
                                                   externalSourceName,
                                                   currentMember.getGUID(),
                                                   memberGUIDParameterName,
                                                   currentMember.getType().getTypeDefGUID(),
                                                   currentMember.getType().getTypeDefName(),
                                                   null,
                                                   null,
                                                   null,
                                                   null,
                                                   null,
                                                   null,
                                                   forLineage,
                                                   forDuplicateProcessing,
                                                   effectiveTime,
                                                   methodName);
                }
                catch (Exception notRemoved)
                {
                    /*
                     * Purging an instance that is not deleted is refused, and that refusal used to escape and
                     * abandon the rest of the traversal - leaving every member after this one soft-deleted but
                     * not purged, which is worse than leaving this one alone.  So the member is skipped and
                     * recorded instead.
                     */
                    log.debug("Anchored member " + currentMember.getGUID() + " could not be soft-deleted, so it is left in"
                                      + " place rather than purged (" + notRemoved.getClass().getName() + ")", notRemoved);
                    continue;
                }
            }

            /*
             * One member failing must not abandon the others, for the same reason.
             */
            try
            {
                repositoryHandler.purgeEntity(userId,
                                              currentMember.getGUID(),
                                              currentMember.getType().getTypeDefGUID(),
                                              currentMember.getType().getTypeDefName(),
                                              methodName);
            }
            catch (Exception notPurged)
            {
                log.debug("Anchored member " + currentMember.getGUID() + " could not be purged ("
                                  + notPurged.getClass().getName() + ")", notPurged);
            }
        }
    }


    /**
     * Find everything that a cascaded purge of an element extends to.  This covers the same elements as a cascaded delete (see
     * collectRequestTargets), and those that an earlier delete has already soft-deleted.
     * <br>
     * Every element found is also looked up as an anchor in its own right, because a member does not have to be its own anchor to own a
     * subgraph - an annotation created before annotations were shared between surveys is anchored to its survey report, which is
     * anchored to the asset, so the chain is two anchors deep.  Nothing is removed until everything has been found.
     *
     * @param userId calling user
     * @param requestedEntity element that is being purged
     * @param strictDelete should the request fail if the user is not permitted to purge all of the elements?
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return elements to purge, not including the requested element, with members before their anchors
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws PropertyServerException a problem with the repositories
     * @throws UserNotAuthorizedException the user is not permitted to make this request
     */
    private List<EntityDetail> getPurgeTargets(String       userId,
                                               EntityDetail requestedEntity,
                                               boolean      strictDelete,
                                               boolean      forLineage,
                                               boolean      forDuplicateProcessing,
                                               Date         effectiveTime,
                                               String       methodName) throws InvalidParameterException,
                                                            PropertyServerException,
                                                            UserNotAuthorizedException
    {
        LinkedList<EntityDetail>        purgeTargets         = new LinkedList<>();
        Map<String, List<Relationship>> deletedRelationships = new HashMap<>();
        Deque<EntityDetail>             entitiesToProcess    = new ArrayDeque<>();
        DeleteScope                     deleteScope          = new DeleteScope(userId, strictDelete);

        deleteScope.setAuthorizedEntity(requestedEntity);
        entitiesToProcess.add(requestedEntity);

        while (! entitiesToProcess.isEmpty())
        {
            EntityDetail       entity           = entitiesToProcess.poll();
            Deque<String>      anchorsToProcess = new ArrayDeque<>();
            List<EntityDetail> linkedEntities   = new ArrayList<>();

            if ((entity.getStatus() == InstanceStatus.DELETED) || (! this.isVisible(userId, entity, forDuplicateProcessing, effectiveTime, methodName)))
            {
                deleteScope.include(entity.getGUID());
                purgeTargets.addFirst(entity);
                anchorsToProcess.add(entity.getGUID());
                linkedEntities.addAll(this.getEntitiesDeletedWith(userId, entity, deletedRelationships, forDuplicateProcessing, methodName));
            }
            else if (! deleteScope.isIncluded(entity.getGUID()))
            {
                List<ArchiveTarget> requestTargets = new ArrayList<>();

                this.collectRequestTargets(userId,
                                           entity,
                                           "purgedElementGUID",
                                           ClassificationOrigin.PROPAGATED,
                                           true,
                                           forLineage,
                                           deleteScope,
                                           requestTargets,
                                           forLineage,
                                           forDuplicateProcessing,
                                           effectiveTime,
                                           methodName);

                for (int target = requestTargets.size() - 1; target >= 0; target--)
                {
                    purgeTargets.addFirst(requestTargets.get(target).entity());
                    anchorsToProcess.add(requestTargets.get(target).entity().getGUID());
                }
            }

            /*
             * The members of an element that is left in place are still considered.
             */
            Set<String> anchorsProcessed = new HashSet<>();

            while (! anchorsToProcess.isEmpty())
            {
                String anchorGUID = anchorsToProcess.poll();

                if (anchorsProcessed.add(anchorGUID))
                {
                    int                startingFrom = 0;
                    List<EntityDetail> members      = this.getAnchoredMembers(userId, anchorGUID, true, forLineage, forDuplicateProcessing, startingFrom, effectiveTime, methodName);

                    while ((members != null) && (! members.isEmpty()))
                    {
                        for (EntityDetail member : members)
                        {
                            if ((member != null) && (! deleteScope.isKnown(member.getGUID())))
                            {
                                linkedEntities.add(member);
                            }
                        }

                        startingFrom = startingFrom + members.size();

                        members = this.getAnchoredMembers(userId, anchorGUID, true, forLineage, forDuplicateProcessing, startingFrom, effectiveTime, methodName);
                    }
                }

                for (EntityDetail linkedEntity : linkedEntities)
                {
                    if ((! deleteScope.isKnown(linkedEntity.getGUID())) &&
                            ((forLineage) || ((! this.hasMementoClassification(linkedEntity)) && (! this.hasPromiseClassification(linkedEntity)))))
                    {
                        if (this.isDeletePermitted(deleteScope, linkedEntity, forLineage, forDuplicateProcessing, effectiveTime, methodName))
                        {
                            entitiesToProcess.add(linkedEntity);
                        }
                        else
                        {
                            anchorsToProcess.add(linkedEntity.getGUID());
                        }
                    }
                }

                linkedEntities.clear();
            }
        }

        purgeTargets.removeIf(entity -> entity.getGUID().equals(requestedEntity.getGUID()));

        return purgeTargets;
    }


    /**
     * Can the relationships of an entity be followed by an ordinary request?
     *
     * @param userId calling user
     * @param entity entity to test
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the entity must be effective for
     * @param methodName calling method
     * @return boolean
     */
    private boolean isVisible(String       userId,
                              EntityDetail entity,
                              boolean      forDuplicateProcessing,
                              Date         effectiveTime,
                              String       methodName)
    {
        final String entityGUIDParameterName = "entity.getGUID()";

        try
        {
            return repositoryHandler.getEntityByGUID(userId,
                                                     entity.getGUID(),
                                                     entityGUIDParameterName,
                                                     entity.getType().getTypeDefName(),
                                                     true,
                                                     forDuplicateProcessing,
                                                     effectiveTime,
                                                     methodName) != null;
        }
        catch (Exception notVisible)
        {
            log.debug("Element " + entity.getGUID() + " is not visible to this request", notVisible);
            return false;
        }
    }


    /**
     * Return the elements that were soft-deleted along with an element because they were nested in it, or downstream of it.  The
     * relationships to them were deleted in the same operation.
     *
     * @param userId calling user
     * @param entity soft-deleted element
     * @param deletedRelationships relationships already retrieved for each operation, which is added to
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param methodName calling method
     * @return list of soft-deleted elements
     * @throws PropertyServerException a problem with the repositories
     * @throws UserNotAuthorizedException the user is not permitted to make this request
     */
    private List<EntityDetail> getEntitiesDeletedWith(String                          userId,
                                                      EntityDetail                    entity,
                                                      Map<String, List<Relationship>> deletedRelationships,
                                                      boolean                         forDuplicateProcessing,
                                                      String                          methodName) throws PropertyServerException,
                                                                                                         UserNotAuthorizedException
    {
        List<EntityDetail> deletedEntities = new ArrayList<>();
        String             operationId     = entity.getLastOperationId();

        if ((entity.getStatus() != InstanceStatus.DELETED) || (operationId == null))
        {
            return deletedEntities;
        }

        if (! deletedRelationships.containsKey(operationId))
        {
            deletedRelationships.put(operationId, this.getRelationshipsDeletedBy(userId, operationId, forDuplicateProcessing, methodName));
        }

        AnchorIdentifiers entityAnchor = this.getAnchorsFromAnchorsClassification(entity, methodName);

        for (Relationship relationship : deletedRelationships.get(operationId))
        {
            boolean     startsAtEnd1 = entity.getGUID().equals(relationship.getEntityOneProxy().getGUID());
            boolean     startsAtEnd2 = entity.getGUID().equals(relationship.getEntityTwoProxy().getGUID());
            EntityProxy otherEnd     = startsAtEnd1 ? relationship.getEntityTwoProxy() : relationship.getEntityOneProxy();

            if ((startsAtEnd1 != startsAtEnd2))
            {
                boolean isNested     = this.isNestedElement(entity, relationship, otherEnd, startsAtEnd1 ? 2 : 1);
                boolean isDownstream = (startsAtEnd1) && (this.isPartOfAnchoredGraph(relationship));

                if ((isNested) || (isDownstream))
                {
                    EntityDetail otherEntity = repositoryHandler.getEntityIncludingDeleted(userId, otherEnd.getGUID(), methodName);

                    if ((otherEntity != null) && (otherEntity.getStatus() == InstanceStatus.DELETED) && (operationId.equals(otherEntity.getLastOperationId())))
                    {
                        AnchorIdentifiers otherAnchor = this.getAnchorsFromAnchorsClassification(otherEntity, methodName);

                        if ((isNested) ||
                                ((entityAnchor != null) && (entityAnchor.anchorGUID != null) && (otherAnchor != null) && (entityAnchor.anchorGUID.equals(otherAnchor.anchorGUID))))
                        {
                            deletedEntities.add(otherEntity);
                        }
                    }
                }
            }
        }

        return deletedEntities;
    }


    /**
     * Does this relationship link an element to one that is nested in it?  See nestingRules.
     *
     * @param entity element
     * @param relationship relationship to test
     * @param otherEnd element at the other end
     * @param otherEndNumber end of the relationship that it is at
     * @return boolean
     */
    private boolean isNestedElement(EntityDetail entity,
                                    Relationship relationship,
                                    EntityProxy  otherEnd,
                                    int          otherEndNumber)
    {
        for (NestingRule nestingRule : this.getNestingRules(entity))
        {
            if ((nestingRule.nestedEnd() == otherEndNumber) &&
                    (nestingRule.relationshipType().typeName.equals(relationship.getType().getTypeDefName())) &&
                    (repositoryHelper.isTypeOf(serviceName, otherEnd.getType().getTypeDefName(), nestingRule.nestedType().typeName)))
            {
                return true;
            }
        }

        return false;
    }


    /**
     * Return all of the relationships that were soft-deleted by an operation.
     *
     * @param userId calling user
     * @param operationId identifier of the operation
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param methodName calling method
     * @return list of relationships
     * @throws PropertyServerException a problem with the repositories
     * @throws UserNotAuthorizedException the user is not permitted to make this request
     */
    private List<Relationship> getRelationshipsDeletedBy(String  userId,
                                                         String  operationId,
                                                         boolean forDuplicateProcessing,
                                                         String  methodName) throws PropertyServerException,
                                                                                    UserNotAuthorizedException
    {
        SearchProperties     operationSearch      = this.getOperationIdSearchProperties(operationId);
        List<InstanceStatus> deletedOnly          = Collections.singletonList(InstanceStatus.DELETED);
        List<Relationship>   deletedRelationships = new ArrayList<>();
        int                  startFrom            = 0;

        List<Relationship> relationships = repositoryHandler.findRelationships(userId, null, null, false, null, null, null, null, null,
                                                                               operationSearch, deletedOnly, null, null,
                                                                               SequencingOrder.CREATION_DATE_RECENT, forDuplicateProcessing,
                                                                               startFrom, cascadeTraversalPageSize, null, methodName);

        while ((relationships != null) && (! relationships.isEmpty()))
        {
            for (Relationship relationship : relationships)
            {
                if (relationship != null)
                {
                    deletedRelationships.add(relationship);
                }
            }

            startFrom     = startFrom + relationships.size();
            relationships = repositoryHandler.findRelationships(userId, null, null, false, null, null, null, null, null,
                                                                operationSearch, deletedOnly, null, null,
                                                                SequencingOrder.CREATION_DATE_RECENT, forDuplicateProcessing,
                                                                startFrom, cascadeTraversalPageSize, null, methodName);
        }

        return deletedRelationships;
    }


    /**
     * Permanently remove a relationship from the repository.  This is only possible on a relationship that has
     * already been soft-deleted - that is the classic OMRS lifecycle (soft-delete, then purge) enforced by
     * repositoryHandler.purgeRelationship()/the underlying repository connector.
     * <br><br>
     * purgeRelationship() needs the relationship's actual type (it validates the supplied type against the
     * stored relationship's own type, and there is no generic "any relationship" type to substitute, unlike
     * entity purges which can use OpenMetadataRoot), so the relationship is retrieved "as of now" first.
     *
     * @param userId calling user
     * @param relationshipGUID unique identifier of the relationship to purge
     * @param relationshipGUIDParameterName name of parameter supplying the GUID
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException one of the parameters is null or invalid, or the relationship is not known.
     * @throws PropertyServerException a problem removing the relationship from the repositories, or the
     *                                  relationship has not already been deleted.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void purgeRelationshipInRepository(String userId,
                                              String relationshipGUID,
                                              String relationshipGUIDParameterName,
                                              Date   effectiveTime,
                                              String methodName) throws InvalidParameterException,
                                                                        PropertyServerException,
                                                                        UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, relationshipGUIDParameterName, methodName);

        /*
         * A purge removes a relationship that has already been soft-deleted, so its target has to be
         * readable whatever its status - see the note in purgeBeanInRepository() above.
         */
        Relationship relationship = repositoryHandler.getRelationshipIncludingDeleted(userId, relationshipGUID, methodName);

        if (relationship == null)
        {
            /*
             * Not held at all.  Going through the ordinary retrieval raises the "relationship not known"
             * error that a caller purging something that does not exist should get.
             */
            relationship = repositoryHandler.getRelationshipByGUID(userId,
                                                                   relationshipGUID,
                                                                   relationshipGUIDParameterName,
                                                                   null,
                                                                   null,
                                                                   effectiveTime,
                                                                   methodName);
        }

        repositoryHandler.purgeRelationship(userId,
                                            relationship.getType().getTypeDefGUID(),
                                            relationship.getType().getTypeDefName(),
                                            relationshipGUID,
                                            methodName);
    }


    /**
     * Report a change to the attachments of an anchor element that is of interest to the people using the open
     * metadata ecosystem (see isObservedAnchorType): an element anchored to it has been created, linked, unlinked
     * or deleted.  Feedback (comments, likes, ratings and informal tags) is reported separately from the other
     * attachments.  Nothing is reported if the changed element is the anchor element itself.
     *
     * @param userId calling user
     * @param attachedTypeName type of the element that has been added, linked or deleted
     * @param attachedGUID unique identifier of the element that has been added, linked or deleted
     * @param anchorEntity the anchor element that the change affects
     * @param isDelete has the attachment been deleted (rather than created, linked or unlinked)?
     * @param methodName calling method
     */
    private void logAttachmentActivity(String       userId,
                                       String       attachedTypeName,
                                       String       attachedGUID,
                                       EntityDetail anchorEntity,
                                       boolean      isDelete,
                                       String       methodName)
    {
        if ((anchorEntity != null) &&
                (anchorEntity.getType() != null) &&
                (! anchorEntity.getGUID().equals(attachedGUID)) &&
                (this.isObservedAnchorType(anchorEntity.getType().getTypeDefName())))
        {
            String  anchorTypeName = anchorEntity.getType().getTypeDefName();
            boolean isFeedback     = this.isFeedbackType(attachedTypeName);

            OpenMetadataObservabilityAuditCode auditCode;

            if (isDelete)
            {
                auditCode = isFeedback ? OpenMetadataObservabilityAuditCode.ANCHOR_ACTIVITY_DELETE_FEEDBACK
                                       : OpenMetadataObservabilityAuditCode.ANCHOR_ACTIVITY_DELETE_ATTACHMENT;
            }
            else
            {
                auditCode = isFeedback ? OpenMetadataObservabilityAuditCode.ANCHOR_ACTIVITY_UPDATE_FEEDBACK
                                       : OpenMetadataObservabilityAuditCode.ANCHOR_ACTIVITY_UPDATE_ATTACHMENT;
            }

            auditLog.logMessage(assetActionDescription,
                                auditCode.getMessageDefinition(userId,
                                                               anchorTypeName,
                                                               anchorEntity.getGUID(),
                                                               methodName,
                                                               serviceName));
        }
    }


    /**
     * Delete an entity from the repository and all elements anchored to it, and any element anchored to the anchored elements
     * that are deleted.  The caller has checked that the user is permitted to delete the entity.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param entityGUID unique identifier of object to update
     * @param entityGUIDParameterName name of parameter supplying the GUID
     * @param entityTypeGUID unique identifier of the entity's type
     * @param entityTypeName unique name of the entity's type
     * @param cascadedDelete     boolean indicating whether the delete request can cascade to dependent elements
     * @param validatingPropertyName name of property to verify - null if no verification is required
     * @param validatingPropertyValue value of property to verify
     * @param anchorEntityGUID unique identifier of the anchor entity
     * @param deleteScope elements covered by the request that this delete is part of
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem removing the properties from the repository.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    private void deleteAnchoredBeanInRepository(String       userId,
                                               String       externalSourceGUID,
                                               String       externalSourceName,
                                               String       entityGUID,
                                               String       entityGUIDParameterName,
                                               String       entityTypeGUID,
                                               String       entityTypeName,
                                               boolean      cascadedDelete,
                                               String       validatingPropertyName,
                                               String       validatingPropertyValue,
                                               String       anchorEntityGUID,
                                               DeleteScope  deleteScope,
                                               boolean      forLineage,
                                               boolean      forDuplicateProcessing,
                                               Date         effectiveTime,
                                               String       methodName) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(entityGUID, entityGUIDParameterName, methodName);

        EntityDetail startingEntity = repositoryHandler.getEntityByGUID(userId,
                                                                        entityGUID,
                                                                        entityGUIDParameterName,
                                                                        entityTypeName,
                                                                        forLineage,
                                                                        forDuplicateProcessing,
                                                                        effectiveTime,
                                                                        methodName);

        /*
         * Registered before the cascade to the dependent elements begins, so that an element anchored to this
         * one but reached through a dependent element - a digital product's connection, found through its
         * asset - is recognised as part of this delete.  If the delete is refused below the exception abandons
         * the whole cascade, so an entry for an entity that was not deleted is never acted upon.
         */
        deleteScope.include(entityGUID);

        /*
         * If the delete is not cascaded, the check that there are no nested elements was made before anything was deleted
         * (see validateDeleteRequest).
         */
        if (cascadedDelete)
        {
            this.deleteNestedBeans(userId, externalSourceGUID, externalSourceName, startingEntity, deleteScope, forLineage, forDuplicateProcessing, effectiveTime, methodName);
        }

        /*
         * Each relationship is removed before the element at its far end is examined, so a far end that refuses
         * the request - one that is not effective at the requested time, for example - would leave the delete half
         * done.  Checking them all first means a refused delete changes nothing at this level.
         */
        validateLinkedEntitiesVisible(userId, startingEntity, entityTypeName, deleteScope, forLineage, forDuplicateProcessing, effectiveTime, methodName);

        /*
         * Retrieve the entities attached to this element.  Any entity that is anchored, directly or indirectly, to the anchor entity is deleted.
         * (This is why we explicitly delete the relationship to the parent element before calling this method).
         */
        /*
         * The page size is deliberately smaller than the server's maximum.  This traversal is recursive - the
         * entity at the far end of each relationship may itself be anchored, and deleting it re-enters this
         * method - so the iterator at every level of the recursion is holding a page of relationships, with
         * their properties, for as long as the levels beneath it are running.  Sized at the server maximum,
         * the memory held is (depth x maxPageSize) relationships, which is how a delete of a large anchored
         * graph exhausts the heap.  A smaller page costs more round trips for the same total work and bounds
         * what is held at each level.
         */
        RepositoryRelationshipsIterator iterator = new RepositoryRelationshipsIterator(repositoryHandler,
                                                                                       invalidParameterHandler,
                                                                                       userId,
                                                                                       startingEntity,
                                                                                       entityTypeName,
                                                                                       null,
                                                                                       null,
                                                                                       0,
                                                                                       null,
                                                                                       null,
                                                                                       SequencingOrder.CREATION_DATE_RECENT,
                                                                                       null,
                                                                                       forLineage,
                                                                                       forDuplicateProcessing,
                                                                                       0,
                                                                                       cascadeTraversalPageSize,
                                                                                       effectiveTime,
                                                                                       methodName);

        while (iterator.moreToReceive())
        {
            Relationship relationship = iterator.getNext();

            repositoryHandler.removeRelationship(userId,
                                                 externalSourceGUID,
                                                 externalSourceName,
                                                 relationship,
                                                 methodName);

            /*
             * Ascertain if the entity at the other end of the relationship should be deleted
             */
            EntityProxy otherEnd = repositoryHandler.getOtherEnd(startingEntity.getGUID(),
                                                                 entityTypeName,
                                                                 relationship,
                                                                 0,
                                                                 methodName);

            this.deleteIfAppropriatelyAnchoredEntity(anchorEntityGUID,
                                                     deleteScope,
                                                     externalSourceGUID,
                                                     externalSourceName,
                                                     otherEnd,
                                                     (startingEntity.getGUID().equals(relationship.getEntityOneProxy().getGUID()))
                                                             && (otherEnd.getGUID().equals(relationship.getEntityTwoProxy().getGUID()))
                                                             && (this.isPartOfAnchoredGraph(relationship)),
                                                     cascadedDelete,
                                                     forLineage,
                                                     forDuplicateProcessing,
                                                     effectiveTime,
                                                     methodName);
        }

        /*
         * This method explicitly removes all relationships attached to the entity before it deleted the entity.  This ensures that repository
         * events are created for all the relationships.  This is why the code above needs to deal with the nested entities first.
         */
        repositoryHandler.removeEntity(userId,
                                       externalSourceGUID,
                                       externalSourceName,
                                       entityGUID,
                                       entityGUIDParameterName,
                                       entityTypeGUID,
                                       entityTypeName,
                                       validatingPropertyName,
                                       validatingPropertyValue,
                                       null,
                                       null,
                                       SequencingOrder.CREATION_DATE_RECENT,
                                       null,
                                       forLineage,
                                       forDuplicateProcessing,
                                       effectiveTime,
                                       methodName);
    }


    /**
     * Check that every element linked to the element about to be deleted can be read with the caller's options.
     * One that has already been deleted is skipped, as is a memento or promise, because it is retained unless the request
     * is forLineage.  Any other refusal is passed back before anything is removed.
     *
     * @param userId calling user
     * @param startingEntity element about to be deleted
     * @param entityTypeName type of the element about to be deleted
     * @param deleteScope elements already part of this delete
     * @param forLineage the request is to support lineage retrieval
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for
     * @param methodName calling method
     * @throws InvalidParameterException a linked element refuses the request
     * @throws PropertyServerException problem in the repository services
     * @throws UserNotAuthorizedException the calling user may not read a linked element
     */
    private void validateLinkedEntitiesVisible(String       userId,
                                               EntityDetail startingEntity,
                                               String       entityTypeName,
                                               DeleteScope  deleteScope,
                                               boolean      forLineage,
                                               boolean      forDuplicateProcessing,
                                               Date         effectiveTime,
                                               String       methodName) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        final String guidParameterName = "linkedEntity.getGUID()";

        RepositoryRelationshipsIterator iterator = new RepositoryRelationshipsIterator(repositoryHandler,
                                                                                       invalidParameterHandler,
                                                                                       userId,
                                                                                       startingEntity,
                                                                                       entityTypeName,
                                                                                       null,
                                                                                       null,
                                                                                       0,
                                                                                       null,
                                                                                       null,
                                                                                       SequencingOrder.CREATION_DATE_RECENT,
                                                                                       null,
                                                                                       forLineage,
                                                                                       forDuplicateProcessing,
                                                                                       0,
                                                                                       cascadeTraversalPageSize,
                                                                                       effectiveTime,
                                                                                       methodName);

        while (iterator.moreToReceive())
        {
            Relationship relationship = iterator.getNext();
            EntityProxy  linkedEntity = repositoryHandler.getOtherEnd(startingEntity.getGUID(), entityTypeName, relationship, 0, methodName);

            if ((linkedEntity != null) && (! deleteScope.isKnown(linkedEntity.getGUID())))
            {
                try
                {
                    repositoryHandler.getEntityByGUID(localServerUserId,
                                                      linkedEntity.getGUID(),
                                                      guidParameterName,
                                                      linkedEntity.getType().getTypeDefName(),
                                                      forLineage,
                                                      forDuplicateProcessing,
                                                      effectiveTime,
                                                      methodName);
                }
                catch (InvalidParameterException notFound)
                {
                    if ((notFound.getReportedHTTPCode() != 404) &&
                        (! this.isRetainedForLineage(localServerUserId,
                                                     linkedEntity.getGUID(),
                                                     guidParameterName,
                                                     linkedEntity.getType().getTypeDefName(),
                                                     forLineage,
                                                     forDuplicateProcessing,
                                                     effectiveTime,
                                                     methodName)))
                    {
                        throw notFound;
                    }
                }
            }
        }
    }


    /**
     * Delete the elements that are nested in an element.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param startingEntity element that is being deleted
     * @param deleteScope elements covered by the request that this delete is part of
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException there are nested elements, or one of the parameters is invalid
     * @throws PropertyServerException problem with repository
     * @throws UserNotAuthorizedException problem with access
     */
    private void deleteNestedBeans(String       userId,
                                   String       externalSourceGUID,
                                   String       externalSourceName,
                                   EntityDetail startingEntity,
                                   DeleteScope  deleteScope,
                                   boolean      forLineage,
                                   boolean      forDuplicateProcessing,
                                   Date         effectiveTime,
                                   String       methodName) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException
    {
        for (NestedElement nestedElement : this.getNestedElements(userId, startingEntity, forLineage, forDuplicateProcessing, effectiveTime, methodName))
        {
            this.deleteNestedBean(userId,
                                  externalSourceGUID,
                                  externalSourceName,
                                  nestedElement,
                                  deleteScope,
                                  forLineage,
                                  forDuplicateProcessing,
                                  effectiveTime,
                                  methodName);
        }
    }


    /**
     * Check that an element does not have nested elements that would prevent a simple (non-cascaded) delete or archive.
     *
     * @param userId calling user
     * @param startingEntity     starting entity
     * @param deleteScope elements covered by the request, which are ignored (null to check for all elements)
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @throws InvalidParameterException there are nested elements, or one of the parameters is invalid
     * @throws PropertyServerException problem with repository
     * @throws UserNotAuthorizedException problem with access
     */
    private void validateNoNestedElements(String       userId,
                                          EntityDetail startingEntity,
                                          DeleteScope  deleteScope,
                                          boolean      forLineage,
                                          boolean      forDuplicateProcessing,
                                          Date         effectiveTime) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException
    {
        if (repositoryHelper.isTypeOf(serviceName, startingEntity.getType().getTypeDefName(), OpenMetadataType.ASSET.typeName))
        {
            /*
             * Note this is a special case because there is no equivalent remove method for DataSetContent relationship.
             */
            validateNoDataSetContent(userId, startingEntity, deleteScope, forLineage, forDuplicateProcessing, effectiveTime);

            if (repositoryHelper.isTypeOf(serviceName, startingEntity.getType().getTypeDefName(), OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName))
            {
                validateEmptyDatabaseSchema(userId, startingEntity, deleteScope, forLineage, forDuplicateProcessing, effectiveTime);
            }
            else if (repositoryHelper.isTypeOf(serviceName, startingEntity.getType().getTypeDefName(), OpenMetadataType.FILE_FOLDER.typeName))
            {
                validateEmptyFolder(userId, startingEntity, deleteScope, forLineage, forDuplicateProcessing, effectiveTime);
            }
            else if (repositoryHelper.isTypeOf(serviceName, startingEntity.getType().getTypeDefName(), OpenMetadataType.IT_INFRASTRUCTURE.typeName))
            {
                validateNoDeployedAssets(userId, startingEntity, deleteScope, forLineage, forDuplicateProcessing, effectiveTime);
            }
        }
        else if (repositoryHelper.isTypeOf(serviceName, startingEntity.getType().getTypeDefName(), OpenMetadataType.COMMENT.typeName))
        {
            validateNoNestedComments(userId, startingEntity, deleteScope, forLineage, forDuplicateProcessing, effectiveTime);
        }
        else if (repositoryHelper.isTypeOf(serviceName, startingEntity.getType().getTypeDefName(), OpenMetadataType.COLLECTION.typeName))
        {
            validateNoCollectionMembers(userId, startingEntity, deleteScope, forLineage, forDuplicateProcessing, effectiveTime);
        }
        else if (repositoryHelper.isTypeOf(serviceName, startingEntity.getType().getTypeDefName(), OpenMetadataType.DATA_STRUCTURE.typeName))
        {
            validateNoMemberDataFields(userId, startingEntity, deleteScope, forLineage, forDuplicateProcessing, effectiveTime);
        }
        else if (repositoryHelper.isTypeOf(serviceName, startingEntity.getType().getTypeDefName(), OpenMetadataType.DATA_FIELD.typeName))
        {
            validateNoNestedDataFields(userId, startingEntity, deleteScope, forLineage, forDuplicateProcessing, effectiveTime);
        }
        else if (repositoryHelper.isTypeOf(serviceName, startingEntity.getType().getTypeDefName(), OpenMetadataType.DATA_CLASS.typeName))
        {
            validateNoDependentDataClasses(userId, startingEntity, deleteScope, forLineage, forDuplicateProcessing, effectiveTime);
        }
    }


    /**
     * Check that the anchored elements that a simple (non-cascaded) request covers do not have nested elements that it does not cover.  Nested
     * elements that are to be left in place, because the user is not permitted to delete them, are ignored.
     *
     * @param userId calling user
     * @param requestedEntity element that the request is for, which has already been checked (see validateNoNestedElements)
     * @param requestTargets elements that the request covers
     * @param deleteScope elements covered by the request
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @throws InvalidParameterException there are nested elements, or one of the parameters is invalid
     * @throws PropertyServerException problem with repository
     * @throws UserNotAuthorizedException problem with access
     */
    private void validateNoOtherNestedElements(String              userId,
                                               EntityDetail        requestedEntity,
                                               List<ArchiveTarget> requestTargets,
                                               DeleteScope         deleteScope,
                                               boolean             forLineage,
                                               boolean             forDuplicateProcessing,
                                               Date                effectiveTime) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException
    {
        for (ArchiveTarget requestTarget : requestTargets)
        {
            EntityDetail entity = requestTarget.entity();

            /*
             * An element that is only visible to lineage requests is not checked by any other request.
             */
            if ((! entity.getGUID().equals(requestedEntity.getGUID())) &&
                    ((forLineage) || ((! this.hasMementoClassification(entity)) && (! this.hasPromiseClassification(entity)))))
            {
                this.validateNoNestedElements(userId, entity, deleteScope, forLineage, forDuplicateProcessing, effectiveTime);
            }
        }
    }


    /**
     * Is this element already dealt with by the request?
     *
     * @param deleteScope elements covered by the request (null if this is not to be considered)
     * @param entity element to test
     * @return boolean
     */
    private boolean isCoveredByRequest(DeleteScope deleteScope,
                                       EntityProxy entity)
    {
        return (deleteScope != null) && (deleteScope.isKnown(entity.getGUID()));
    }


    /**
     * Is this an element that a delete must leave in place because it is only visible to lineage requests?  These are
     * the elements at either end of their life: those that have been archived (Memento classification) and those that
     * have not been delivered yet (Promise classification).
     * <br>
     * The rule is the same whether the element is anchored to the element being deleted or nested in it: it is deleted
     * if the request sets forLineage, and it is retained, without its relationship to the deleted element, if not.
     *
     * @param userId calling user
     * @param entityGUID unique identifier of the element
     * @param entityGUIDParameterName parameter name supplying the unique identifier
     * @param entityTypeName type of the element
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return true if the element can be retrieved for lineage, but not by this request
     *
     * @throws PropertyServerException a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    private boolean isRetainedForLineage(String  userId,
                                         String  entityGUID,
                                         String  entityGUIDParameterName,
                                         String  entityTypeName,
                                         boolean forLineage,
                                         boolean forDuplicateProcessing,
                                         Date    effectiveTime,
                                         String  methodName) throws PropertyServerException,
                                                                    UserNotAuthorizedException
    {
        if (forLineage)
        {
            return false;
        }

        try
        {
            repositoryHandler.getEntityByGUID(userId, entityGUID, entityGUIDParameterName, entityTypeName, false, forDuplicateProcessing, effectiveTime, methodName);

            return false;
        }
        catch (InvalidParameterException notVisible)
        {
            log.debug("Element " + entityGUID + " is not visible to this request", notVisible);
        }

        try
        {
            return repositoryHandler.getEntityByGUID(userId, entityGUID, entityGUIDParameterName, entityTypeName, true, forDuplicateProcessing, effectiveTime, methodName) != null;
        }
        catch (InvalidParameterException notVisibleForLineage)
        {
            /*
             * The element has been deleted, or is not effective.
             */
            return false;
        }
    }


    /**
     * Describes elements that are nested in another element, without being anchored to it.
     *
     * @param elementType type of the element
     * @param relationshipType relationship to its nested elements
     * @param nestedEnd end of the relationship that the nested elements are at
     * @param nestedType type of the nested elements
     */
    private record NestingRule(OpenMetadataType elementType,
                               OpenMetadataType relationshipType,
                               int              nestedEnd,
                               OpenMetadataType nestedType) {}


    /**
     * An element that is nested in another element.
     *
     * @param guid unique identifier
     * @param type type used to locate it
     */
    private record NestedElement(String guid, OpenMetadataType type) {}


    /**
     * The elements that a cascaded request extends to.  An element only uses the rules for the first of the element types that it matches.
     */
    private static final List<NestingRule> nestingRules = List.of(
            new NestingRule(OpenMetadataType.DATABASE, OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP, 1, OpenMetadataType.DEPLOYED_DATABASE_SCHEMA),
            new NestingRule(OpenMetadataType.FILE_FOLDER, OpenMetadataType.NESTED_FILE_RELATIONSHIP, 2, OpenMetadataType.DATA_FILE),
            new NestingRule(OpenMetadataType.FILE_FOLDER, OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP, 2, OpenMetadataType.FILE_FOLDER),
            new NestingRule(OpenMetadataType.IT_INFRASTRUCTURE, OpenMetadataType.DEPLOYED_ON_RELATIONSHIP, 1, OpenMetadataType.ASSET),
            new NestingRule(OpenMetadataType.DATA_STRUCTURE, OpenMetadataType.MEMBER_DATA_FIELD_RELATIONSHIP, 2, OpenMetadataType.DATA_FIELD),
            new NestingRule(OpenMetadataType.DATA_FIELD, OpenMetadataType.NESTED_DATA_FIELD_RELATIONSHIP, 2, OpenMetadataType.DATA_FIELD),
            new NestingRule(OpenMetadataType.DATA_CLASS, OpenMetadataType.DATA_CLASS_COMPOSITION_RELATIONSHIP, 2, OpenMetadataType.DATA_CLASS),
            new NestingRule(OpenMetadataType.DATA_CLASS, OpenMetadataType.DATA_VALUE_HIERARCHY_RELATIONSHIP, 2, OpenMetadataType.DATA_CLASS),
            new NestingRule(OpenMetadataType.COMMENT, OpenMetadataType.ATTACHED_COMMENT_RELATIONSHIP, 2, OpenMetadataType.COMMENT),
            new NestingRule(OpenMetadataType.COLLECTION, OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP, 2, OpenMetadataType.REFERENCEABLE));


    /**
     * Return the nesting rules that apply to an element.
     *
     * @param entity element
     * @return list of rules - empty if elements of this type do not have nested elements
     */
    private List<NestingRule> getNestingRules(EntityDetail entity)
    {
        for (NestingRule firstRule : nestingRules)
        {
            if (repositoryHelper.isTypeOf(serviceName, entity.getType().getTypeDefName(), firstRule.elementType().typeName))
            {
                return nestingRules.stream().filter(nestingRule -> nestingRule.elementType() == firstRule.elementType()).toList();
            }
        }

        return Collections.emptyList();
    }


    /**
     * Return the elements that are nested in an element.  These are the ones that a cascaded delete or archive takes with it.
     *
     * @param userId calling user
     * @param entity element to start from
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return list of nested elements - all are found before any are deleted, so that a delete does not disturb the paging
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws PropertyServerException a problem with the repositories
     * @throws UserNotAuthorizedException the user is not permitted to make this request
     */
    private List<NestedElement> getNestedElements(String       userId,
                                                  EntityDetail entity,
                                                  boolean      forLineage,
                                                  boolean      forDuplicateProcessing,
                                                  Date         effectiveTime,
                                                  String       methodName) throws InvalidParameterException,
                                                            PropertyServerException,
                                                            UserNotAuthorizedException
    {
        List<NestedElement> nestedElements = new ArrayList<>();

        for (NestingRule nestingRule : this.getNestingRules(entity))
        {
            RepositoryRelationshipsIterator iterator = new RepositoryRelationshipsIterator(repositoryHandler,
                                                                                           invalidParameterHandler,
                                                                                           userId,
                                                                                           entity.getGUID(),
                                                                                           nestingRule.elementType().typeName,
                                                                                           nestingRule.relationshipType().typeGUID,
                                                                                           nestingRule.relationshipType().typeName,
                                                                                           nestingRule.nestedEnd(),
                                                                                           null,
                                                                                           null,
                                                                                           SequencingOrder.CREATION_DATE_RECENT,
                                                                                           null,
                                                                                           forLineage,
                                                                                           forDuplicateProcessing,
                                                                                           0,
                                                                                           0,
                                                                                           effectiveTime,
                                                                                           methodName);

            while (iterator.moreToReceive())
            {
                Relationship relationship = iterator.getNext();

                if (relationship != null)
                {
                    EntityProxy nestedEntity = (nestingRule.nestedEnd() == 1) ? relationship.getEntityOneProxy() : relationship.getEntityTwoProxy();

                    /*
                     * DataSetContent links a database to more than its schemas.
                     */
                    if ((nestingRule.relationshipType() != OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP) ||
                            (repositoryHelper.isTypeOf(serviceName, nestedEntity.getType().getTypeDefName(), nestingRule.nestedType().typeName)))
                    {
                        nestedElements.add(new NestedElement(nestedEntity.getGUID(), nestingRule.nestedType()));
                    }
                }
            }
        }

        return nestedElements;
    }


    /**
     * Retrieve an element that is nested in an element that is being deleted or archived.
     *
     * @param userId calling user
     * @param nestedElement nested element
     * @param deleteScope elements covered by the request
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return entity, or null if it is not to be deleted: it is already covered by the request, the user is not permitted to delete it, or it is
     *         an element that a delete must retain (see isRetainedForLineage)
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws PropertyServerException a problem with the repositories
     * @throws UserNotAuthorizedException the user is not permitted to make this request
     */
    private EntityDetail getPermittedNestedEntity(String        userId,
                                                  NestedElement nestedElement,
                                                  DeleteScope   deleteScope,
                                                  boolean       forLineage,
                                                  boolean       forDuplicateProcessing,
                                                  Date          effectiveTime,
                                                  String        methodName) throws InvalidParameterException,
                                                            PropertyServerException,
                                                            UserNotAuthorizedException
    {
        final String nestedGUIDParameterName = "nestedElementGUID";

        if ((deleteScope.isKnown(nestedElement.guid())) ||
                (this.isRetainedForLineage(userId,
                                           nestedElement.guid(),
                                           nestedGUIDParameterName,
                                           nestedElement.type().typeName,
                                           forLineage,
                                           forDuplicateProcessing,
                                           effectiveTime,
                                           methodName)))
        {
            return null;
        }

        EntityDetail nestedEntity = repositoryHandler.getEntityByGUID(userId,
                                                                      nestedElement.guid(),
                                                                      nestedGUIDParameterName,
                                                                      nestedElement.type().typeName,
                                                                      forLineage,
                                                                      forDuplicateProcessing,
                                                                      effectiveTime,
                                                                      methodName);

        if ((nestedEntity != null) &&
                (this.isDeletePermitted(deleteScope, nestedEntity, forLineage, forDuplicateProcessing, effectiveTime, methodName)))
        {
            return nestedEntity;
        }

        return null;
    }


    /**
     * Delete an element that is nested in an element that is being deleted, and everything beneath it, unless the user is not permitted to
     * delete it, or it is an element that the delete must retain (see isRetainedForLineage).
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param nestedElement nested element
     * @param deleteScope elements covered by the request
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException one of the parameters is null or invalid
     * @throws PropertyServerException a problem with the repositories
     * @throws UserNotAuthorizedException the user is not permitted to make this request
     */
    private void deleteNestedBean(String        userId,
                                  String        externalSourceGUID,
                                  String        externalSourceName,
                                  NestedElement nestedElement,
                                  DeleteScope   deleteScope,
                                  boolean       forLineage,
                                  boolean       forDuplicateProcessing,
                                  Date          effectiveTime,
                                  String        methodName) throws InvalidParameterException,
                                                            PropertyServerException,
                                                            UserNotAuthorizedException
    {
        final String nestedGUIDParameterName = "nestedElementGUID";

        if (this.getPermittedNestedEntity(userId, nestedElement, deleteScope, forLineage, forDuplicateProcessing, effectiveTime, methodName) != null)
        {
            this.deleteBeanInRepository(userId,
                                        externalSourceGUID,
                                        externalSourceName,
                                        nestedElement.guid(),
                                        nestedGUIDParameterName,
                                        nestedElement.type().typeGUID,
                                        nestedElement.type().typeName,
                                        true,
                                        null,
                                        null,
                                        deleteScope,
                                        forLineage,
                                        forDuplicateProcessing,
                                        effectiveTime,
                                        methodName);
        }
    }


    /**
     * Check that a database schema has no tables defined.
     *
     * @param userId calling user
     * @param startingEntity     starting entity
     * @param deleteScope elements covered by the request, which are ignored (null to check for all elements)
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @throws InvalidParameterException delete not allowed
     * @throws PropertyServerException problem with repository
     * @throws UserNotAuthorizedException problem with access
     */
    private void validateEmptyDatabaseSchema(String       userId,
                                             EntityDetail startingEntity,
                                             DeleteScope  deleteScope,
                                             boolean      forLineage,
                                             boolean      forDuplicateProcessing,
                                             Date         effectiveTime) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        final String methodName = "validateEmptyDatabaseSchema";

        Relationship schemaTypeRelationship = repositoryHandler.getUniqueRelationshipByType(userId,
                                                                                            startingEntity.getGUID(),
                                                                                            startingEntity.getType().getTypeDefName(),
                                                                                            OpenMetadataType.SCHEMA_RELATIONSHIP.typeGUID,
                                                                                            OpenMetadataType.SCHEMA_RELATIONSHIP.typeName,
                                                                                            2,
                                                                                            null,
                                                                                            null,
                                                                                            SequencingOrder.CREATION_DATE_RECENT,
                                                                                            null,
                                                                                            forLineage,
                                                                                            forDuplicateProcessing,
                                                                                            effectiveTime,
                                                                                            methodName);

        if (schemaTypeRelationship != null)
        {
            List<Relationship> relationships = repositoryHandler.getRelationshipsByType(userId,
                                                                                        schemaTypeRelationship.getEntityTwoProxy().getGUID(),
                                                                                        schemaTypeRelationship.getEntityTwoProxy().getType().getTypeDefName(),
                                                                                        OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeGUID,
                                                                                        OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName,
                                                                                        2,
                                                                                        null,
                                                                                        null,
                                                                                        SequencingOrder.CREATION_DATE_RECENT,
                                                                                        null,
                                                                                        forLineage,
                                                                                        forDuplicateProcessing,
                                                                                        0, 0,
                                                                                        effectiveTime,
                                                                                        methodName);
            if (relationships != null)
            {
                for (Relationship dataContentRelationship : relationships)
                {
                    if ((dataContentRelationship != null) && (! this.isCoveredByRequest(deleteScope, dataContentRelationship.getEntityTwoProxy())))
                    {
                        throw new InvalidParameterException(GenericHandlersErrorCode.DEPENDENT_ELEMENTS_FOUND.getMessageDefinition(startingEntity.getType().getTypeDefName(),
                                                                                                                                   startingEntity.getGUID(),
                                                                                                                                   dataContentRelationship.getEntityTwoProxy().getType().getTypeDefName(),
                                                                                                                                   dataContentRelationship.getEntityTwoProxy().getGUID()),
                                                            this.getClass().getName(),
                                                            "relationship: " + dataContentRelationship.getGUID(),
                                                            methodName);
                    }
                }
            }
        }
    }


    /**
     * Check that an asset is not supplying data for a data set
     *
     * @param userId calling user
     * @param startingEntity     starting entity
     * @param deleteScope elements covered by the request, which are ignored (null to check for all elements)
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @throws InvalidParameterException delete not allowed
     * @throws PropertyServerException problem with repository
     * @throws UserNotAuthorizedException problem with access
     */
    private void validateNoDataSetContent(String       userId,
                                          EntityDetail startingEntity,
                                          DeleteScope  deleteScope,
                                          boolean      forLineage,
                                          boolean      forDuplicateProcessing,
                                          Date         effectiveTime) throws InvalidParameterException,
                                                                              PropertyServerException,
                                                                              UserNotAuthorizedException
    {
        final String methodName = "validateNoDataSetContent";

        List<Relationship> relationships = repositoryHandler.getRelationshipsByType(userId,
                                                                                    startingEntity.getGUID(),
                                                                                    startingEntity.getType().getTypeDefName(),
                                                                                    OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeGUID,
                                                                                    OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName,
                                                                                    1,
                                                                                    null,
                                                                                    null,
                                                                                    SequencingOrder.CREATION_DATE_RECENT,
                                                                                    null,
                                                                                    forLineage,
                                                                                    forDuplicateProcessing,
                                                                                    0, 0,
                                                                                    effectiveTime,
                                                                                    methodName);
        if (relationships != null)
        {
            for (Relationship dataContentRelationship : relationships)
            {
                if ((dataContentRelationship != null) && (! this.isCoveredByRequest(deleteScope, dataContentRelationship.getEntityOneProxy())))
                {
                    throw new InvalidParameterException(GenericHandlersErrorCode.DATA_STORE_IN_USE.getMessageDefinition(startingEntity.getType().getTypeDefName(),
                                                                                                                        startingEntity.getGUID(),
                                                                                                                        dataContentRelationship.getEntityOneProxy().getType().getTypeDefName(),
                                                                                                                        dataContentRelationship.getEntityOneProxy().getGUID()),
                                                        this.getClass().getName(),
                                                        "relationship: " + dataContentRelationship.getGUID(),
                                                        methodName);
                }
            }
        }
    }


    /**
     * Check that a comment is has no nested comments.
     *
     * @param userId calling user
     * @param startingEntity     starting entity
     * @param deleteScope elements covered by the request, which are ignored (null to check for all elements)
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @throws InvalidParameterException delete not allowed
     * @throws PropertyServerException problem with repository
     * @throws UserNotAuthorizedException problem with access
     */
    private void validateNoNestedComments(String       userId,
                                          EntityDetail startingEntity,
                                          DeleteScope  deleteScope,
                                          boolean      forLineage,
                                          boolean      forDuplicateProcessing,
                                          Date         effectiveTime) throws InvalidParameterException,
                                                                                  PropertyServerException,
                                                                                  UserNotAuthorizedException
    {
        final String methodName = "validateNoNestedComments";

        List<Relationship> relationships = repositoryHandler.getRelationshipsByType(userId,
                                                                                    startingEntity.getGUID(),
                                                                                    startingEntity.getType().getTypeDefName(),
                                                                                    OpenMetadataType.ATTACHED_COMMENT_RELATIONSHIP.typeGUID,
                                                                                    OpenMetadataType.ATTACHED_COMMENT_RELATIONSHIP.typeName,
                                                                                    2,
                                                                                    null,
                                                                                    null,
                                                                                    SequencingOrder.CREATION_DATE_RECENT,
                                                                                    null,
                                                                                    forLineage,
                                                                                    forDuplicateProcessing,
                                                                                    0, 0,
                                                                                    effectiveTime,
                                                                                    methodName);
        if (relationships != null)
        {
            for (Relationship relationship : relationships)
            {
                if ((relationship != null) && (! this.isCoveredByRequest(deleteScope, relationship.getEntityTwoProxy())))
                {
                    throw new InvalidParameterException(GenericHandlersErrorCode.DEPENDENT_ELEMENTS_FOUND.getMessageDefinition(startingEntity.getType().getTypeDefName(),
                                                                                                                               startingEntity.getGUID(),
                                                                                                                               relationship.getEntityTwoProxy().getType().getTypeDefName(),
                                                                                                                               relationship.getEntityTwoProxy().getGUID()),
                                                        this.getClass().getName(),
                                                        "relationship: " + relationship.getGUID(),
                                                        methodName);
                }
            }
        }
    }


    /**
     * Check that an infrastructure asset has no other assets deployed on it.
     *
     * @param userId calling user
     * @param startingEntity     starting entity
     * @param deleteScope elements covered by the request, which are ignored (null to check for all elements)
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @throws InvalidParameterException delete not allowed
     * @throws PropertyServerException problem with repository
     * @throws UserNotAuthorizedException problem with access
     */
    private void validateNoDeployedAssets(String       userId,
                                          EntityDetail startingEntity,
                                          DeleteScope  deleteScope,
                                          boolean      forLineage,
                                          boolean      forDuplicateProcessing,
                                          Date         effectiveTime) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        final String methodName = "validateNoDeployedAssets";

        List<Relationship> relationships = repositoryHandler.getRelationshipsByType(userId,
                                                                                    startingEntity.getGUID(),
                                                                                    startingEntity.getType().getTypeDefName(),
                                                                                    OpenMetadataType.DEPLOYED_ON_RELATIONSHIP.typeGUID,
                                                                                    OpenMetadataType.DEPLOYED_ON_RELATIONSHIP.typeName,
                                                                                    1,
                                                                                    null,
                                                                                    null,
                                                                                    SequencingOrder.CREATION_DATE_RECENT,
                                                                                    null,
                                                                                    forLineage,
                                                                                    forDuplicateProcessing,
                                                                                    0, 0,
                                                                                    effectiveTime,
                                                                                    methodName);
        if (relationships != null)
        {
            for (Relationship relationship : relationships)
            {
                if ((relationship != null) && (! this.isCoveredByRequest(deleteScope, relationship.getEntityTwoProxy())))
                {
                    throw new InvalidParameterException(GenericHandlersErrorCode.DEPENDENT_ELEMENTS_FOUND.getMessageDefinition(startingEntity.getType().getTypeDefName(),
                                                                                                                               startingEntity.getGUID(),
                                                                                                                               relationship.getEntityTwoProxy().getType().getTypeDefName(),
                                                                                                                               relationship.getEntityTwoProxy().getGUID()),
                                                        this.getClass().getName(),
                                                        "relationship: " + relationship.getGUID(),
                                                        methodName);
                }
            }
        }
    }


    /**
     * Check that a collection is has no members.
     *
     * @param userId calling user
     * @param startingEntity     starting entity
     * @param deleteScope elements covered by the request, which are ignored (null to check for all elements)
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @throws InvalidParameterException delete not allowed
     * @throws PropertyServerException problem with repository
     * @throws UserNotAuthorizedException problem with access
     */
    private void validateNoCollectionMembers(String       userId,
                                             EntityDetail startingEntity,
                                             DeleteScope  deleteScope,
                                             boolean      forLineage,
                                             boolean      forDuplicateProcessing,
                                             Date         effectiveTime) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        final String methodName = "validateNoCollectionMembers";

        List<Relationship> relationships = repositoryHandler.getRelationshipsByType(userId,
                                                                                    startingEntity.getGUID(),
                                                                                    startingEntity.getType().getTypeDefName(),
                                                                                    OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeGUID,
                                                                                    OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName,
                                                                                    2,
                                                                                    null,
                                                                                    null,
                                                                                    SequencingOrder.CREATION_DATE_RECENT,
                                                                                    null,
                                                                                    forLineage,
                                                                                    forDuplicateProcessing,
                                                                                    0, 0,
                                                                                    effectiveTime,
                                                                                    methodName);
        if (relationships != null)
        {
            for (Relationship relationship : relationships)
            {
                if ((relationship != null) && (! this.isCoveredByRequest(deleteScope, relationship.getEntityTwoProxy())))
                {
                    throw new InvalidParameterException(GenericHandlersErrorCode.DEPENDENT_ELEMENTS_FOUND.getMessageDefinition(startingEntity.getType().getTypeDefName(),
                                                                                                                               startingEntity.getGUID(),
                                                                                                                               relationship.getEntityTwoProxy().getType().getTypeDefName(),
                                                                                                                               relationship.getEntityTwoProxy().getGUID()),
                                                        this.getClass().getName(),
                                                        "relationship: " + relationship.getGUID(),
                                                        methodName);
                }
            }
        }
    }


    /**
     * Check that a data structure is has no nested data fields.
     *
     * @param userId calling user
     * @param startingEntity     starting entity
     * @param deleteScope elements covered by the request, which are ignored (null to check for all elements)
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @throws InvalidParameterException delete not allowed
     * @throws PropertyServerException problem with repository
     * @throws UserNotAuthorizedException problem with access
     */
    private void validateNoMemberDataFields(String       userId,
                                            EntityDetail startingEntity,
                                            DeleteScope  deleteScope,
                                            boolean      forLineage,
                                            boolean      forDuplicateProcessing,
                                            Date         effectiveTime) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        final String methodName = "validateNoMemberDataFields";

        List<Relationship> relationships = repositoryHandler.getRelationshipsByType(userId,
                                                                                    startingEntity.getGUID(),
                                                                                    startingEntity.getType().getTypeDefName(),
                                                                                    OpenMetadataType.MEMBER_DATA_FIELD_RELATIONSHIP.typeGUID,
                                                                                    OpenMetadataType.MEMBER_DATA_FIELD_RELATIONSHIP.typeName,
                                                                                    2,
                                                                                    null,
                                                                                    null,
                                                                                    SequencingOrder.CREATION_DATE_RECENT,
                                                                                    null,
                                                                                    forLineage,
                                                                                    forDuplicateProcessing,
                                                                                    0, 0,
                                                                                    effectiveTime,
                                                                                    methodName);
        if (relationships != null)
        {
            for (Relationship relationship : relationships)
            {
                if ((relationship != null) && (! this.isCoveredByRequest(deleteScope, relationship.getEntityTwoProxy())))
                {
                    throw new InvalidParameterException(GenericHandlersErrorCode.DEPENDENT_ELEMENTS_FOUND.getMessageDefinition(startingEntity.getType().getTypeDefName(),
                                                                                                                               startingEntity.getGUID(),
                                                                                                                               relationship.getEntityTwoProxy().getType().getTypeDefName(),
                                                                                                                               relationship.getEntityTwoProxy().getGUID()),
                                                        this.getClass().getName(),
                                                        "relationship: " + relationship.getGUID(),
                                                        methodName);
                }
            }
        }
    }



    /**
     * Check that a data class has no nested or specialized data classes linked off of it
     *
     * @param userId calling user
     * @param startingEntity     starting entity
     * @param deleteScope elements covered by the request, which are ignored (null to check for all elements)
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @throws InvalidParameterException delete not allowed
     * @throws PropertyServerException problem with repository
     * @throws UserNotAuthorizedException problem with access
     */
    private void validateNoDependentDataClasses(String       userId,
                                                EntityDetail startingEntity,
                                                DeleteScope  deleteScope,
                                                boolean      forLineage,
                                                boolean      forDuplicateProcessing,
                                                Date         effectiveTime) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        final String methodName = "validateNoDependentDataClasses";

        List<Relationship> relationships = repositoryHandler.getRelationshipsByType(userId,
                                                                                    startingEntity.getGUID(),
                                                                                    startingEntity.getType().getTypeDefName(),
                                                                                    OpenMetadataType.DATA_VALUE_HIERARCHY_RELATIONSHIP.typeGUID,
                                                                                    OpenMetadataType.DATA_VALUE_HIERARCHY_RELATIONSHIP.typeName,
                                                                                    2,
                                                                                    null,
                                                                                    null,
                                                                                    SequencingOrder.CREATION_DATE_RECENT,
                                                                                    null,
                                                                                    forLineage,
                                                                                    forDuplicateProcessing,
                                                                                    0, 0,
                                                                                    effectiveTime,
                                                                                    methodName);
        if (relationships != null)
        {
            for (Relationship relationship : relationships)
            {
                if ((relationship != null) && (! this.isCoveredByRequest(deleteScope, relationship.getEntityTwoProxy())))
                {
                    throw new InvalidParameterException(GenericHandlersErrorCode.DEPENDENT_ELEMENTS_FOUND.getMessageDefinition(startingEntity.getType().getTypeDefName(),
                                                                                                                               startingEntity.getGUID(),
                                                                                                                               relationship.getEntityTwoProxy().getType().getTypeDefName(),
                                                                                                                               relationship.getEntityTwoProxy().getGUID()),
                                                        this.getClass().getName(),
                                                        "relationship: " + relationship.getGUID(),
                                                        methodName);
                }
            }
        }

        relationships = repositoryHandler.getRelationshipsByType(userId,
                                                                 startingEntity.getGUID(),
                                                                 startingEntity.getType().getTypeDefName(),
                                                                 OpenMetadataType.DATA_CLASS_COMPOSITION_RELATIONSHIP.typeGUID,
                                                                 OpenMetadataType.DATA_CLASS_COMPOSITION_RELATIONSHIP.typeName,
                                                                 2,
                                                                 null,
                                                                 null,
                                                                 SequencingOrder.CREATION_DATE_RECENT,
                                                                 null,
                                                                 forLineage,
                                                                 forDuplicateProcessing,
                                                                 0, 0,
                                                                 effectiveTime,
                                                                 methodName);
        if (relationships != null)
        {
            for (Relationship relationship : relationships)
            {
                if ((relationship != null) && (! this.isCoveredByRequest(deleteScope, relationship.getEntityTwoProxy())))
                {
                    throw new InvalidParameterException(GenericHandlersErrorCode.DEPENDENT_ELEMENTS_FOUND.getMessageDefinition(startingEntity.getType().getTypeDefName(),
                                                                                                                               startingEntity.getGUID(),
                                                                                                                               relationship.getEntityTwoProxy().getType().getTypeDefName(),
                                                                                                                               relationship.getEntityTwoProxy().getGUID()),
                                                        this.getClass().getName(),
                                                        "relationship: " + relationship.getGUID(),
                                                        methodName);
                }
            }
        }
    }


    /**
     * Check that a data field is has no nested data fields.
     *
     * @param userId calling user
     * @param startingEntity     starting entity
     * @param deleteScope elements covered by the request, which are ignored (null to check for all elements)
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @throws InvalidParameterException delete not allowed
     * @throws PropertyServerException problem with repository
     * @throws UserNotAuthorizedException problem with access
     */
    private void validateNoNestedDataFields(String       userId,
                                            EntityDetail startingEntity,
                                            DeleteScope  deleteScope,
                                            boolean      forLineage,
                                            boolean      forDuplicateProcessing,
                                            Date         effectiveTime) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        final String methodName = "validateNoNestedDataFields";

        List<Relationship> relationships = repositoryHandler.getRelationshipsByType(userId,
                                                                                    startingEntity.getGUID(),
                                                                                    startingEntity.getType().getTypeDefName(),
                                                                                    OpenMetadataType.NESTED_DATA_FIELD_RELATIONSHIP.typeGUID,
                                                                                    OpenMetadataType.NESTED_DATA_FIELD_RELATIONSHIP.typeName,
                                                                                    2,
                                                                                    null,
                                                                                    null,
                                                                                    SequencingOrder.CREATION_DATE_RECENT,
                                                                                    null,
                                                                                    forLineage,
                                                                                    forDuplicateProcessing,
                                                                                    0, 0,
                                                                                    effectiveTime,
                                                                                    methodName);
        if (relationships != null)
        {
            for (Relationship relationship : relationships)
            {
                if ((relationship != null) && (! this.isCoveredByRequest(deleteScope, relationship.getEntityTwoProxy())))
                {
                    throw new InvalidParameterException(GenericHandlersErrorCode.DEPENDENT_ELEMENTS_FOUND.getMessageDefinition(startingEntity.getType().getTypeDefName(),
                                                                                                                               startingEntity.getGUID(),
                                                                                                                               relationship.getEntityTwoProxy().getType().getTypeDefName(),
                                                                                                                               relationship.getEntityTwoProxy().getGUID()),
                                                        this.getClass().getName(),
                                                        "relationship: " + relationship.getGUID(),
                                                        methodName);
                }
            }
        }
    }


    /**
     * Check that a folder is empty
     *
     * @param userId calling user
     * @param startingEntity     starting entity
     * @param deleteScope elements covered by the request, which are ignored (null to check for all elements)
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @throws InvalidParameterException delete not allowed
     * @throws PropertyServerException problem with repository
     * @throws UserNotAuthorizedException problem with access
     */
    private void validateEmptyFolder(String       userId,
                                     EntityDetail startingEntity,
                                     DeleteScope  deleteScope,
                                     boolean      forLineage,
                                     boolean      forDuplicateProcessing,
                                     Date         effectiveTime) throws InvalidParameterException,
                                                                        PropertyServerException,
                                                                        UserNotAuthorizedException
    {
        final String methodName = "validateEmptyFolder";

        List<Relationship> relationships = repositoryHandler.getRelationshipsByType(userId,
                                                                                    startingEntity.getGUID(),
                                                                                    startingEntity.getType().getTypeDefName(),
                                                                                    OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeGUID,
                                                                                    OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName,
                                                                                    2,
                                                                                    null,
                                                                                    null,
                                                                                    SequencingOrder.CREATION_DATE_RECENT,
                                                                                    null,
                                                                                    forLineage,
                                                                                    forDuplicateProcessing,
                                                                                    0, 0,
                                                                                    effectiveTime,
                                                                                    methodName);
        if (relationships != null)
        {
            for (Relationship relationship : relationships)
            {
                if ((relationship != null) && (! this.isCoveredByRequest(deleteScope, relationship.getEntityTwoProxy())))
                {
                    throw new InvalidParameterException(GenericHandlersErrorCode.DEPENDENT_ELEMENTS_FOUND.getMessageDefinition(startingEntity.getType().getTypeDefName(),
                                                                                                                               startingEntity.getGUID(),
                                                                                                                               relationship.getEntityTwoProxy().getType().getTypeDefName(),
                                                                                                                               relationship.getEntityTwoProxy().getGUID()),
                                                        this.getClass().getName(),
                                                        "relationship: " + relationship.getGUID(),
                                                        methodName);
                }
            }
        }

        relationships = repositoryHandler.getRelationshipsByType(userId,
                                                                 startingEntity.getGUID(),
                                                                 startingEntity.getType().getTypeDefName(),
                                                                 OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeGUID,
                                                                 OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName,
                                                                 2,
                                                                 null,
                                                                 null,
                                                                 SequencingOrder.CREATION_DATE_RECENT,
                                                                 null,
                                                                 forLineage,
                                                                 forDuplicateProcessing,
                                                                 0, 0,
                                                                 effectiveTime,
                                                                 methodName);
        if (relationships != null)
        {
            for (Relationship relationship : relationships)
            {
                if ((relationship != null) && (! this.isCoveredByRequest(deleteScope, relationship.getEntityTwoProxy())))
                {
                    throw new InvalidParameterException(GenericHandlersErrorCode.DEPENDENT_ELEMENTS_FOUND.getMessageDefinition(startingEntity.getType().getTypeDefName(),
                                                                                                                               startingEntity.getGUID(),
                                                                                                                               relationship.getEntityTwoProxy().getType().getTypeDefName(),
                                                                                                                               relationship.getEntityTwoProxy().getGUID()),
                                                        this.getClass().getName(),
                                                        "relationship: " + relationship.getGUID(),
                                                        methodName);
                }
            }
        }
    }


    /**
     * Update the effectivity dates of a specific relationship.
     * The effectivity dates control the visibility of the relationship through specific APIs.
     *
     * @param userId calling user
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param relationshipGUID unique identifier of the entity in the repositories
     * @param relationshipGUIDParameterName parameter name that passed the relationshipGUID
     * @param relationshipGUIDTypeName type of relationship - optional (null means any type)
     * @param effectiveFrom the date when this element is active - null for active now
     * @param effectiveTo the date when this element becomes inactive - null for active until deleted
     * @param forLineage return elements marked with the Memento classification?
     * @param forDuplicateProcessing do not merge elements marked as duplicates?
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the user is not allowed to perform this action
     * @throws PropertyServerException a problem with the metadata store
     */
    public void updateRelationshipEffectivityDates(String       userId,
                                                   String       externalSourceGUID,
                                                   String       externalSourceName,
                                                   String       relationshipGUID,
                                                   String       relationshipGUIDParameterName,
                                                   String       relationshipGUIDTypeName,
                                                   Date         effectiveFrom,
                                                   Date         effectiveTo,
                                                   boolean      forLineage,
                                                   boolean      forDuplicateProcessing,
                                                   Date         effectiveTime,
                                                   String       methodName) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, relationshipGUIDParameterName, methodName);

        Relationship relationship = repositoryHandler.getRelationshipByGUID(userId,
                                                                            relationshipGUID,
                                                                            relationshipGUIDParameterName,
                                                                            relationshipGUIDTypeName,
                                                                            effectiveTime,
                                                                            methodName);

        if (relationship != null)
        {
            InstanceProperties newProperties = this.setUpEffectiveDates(relationship.getProperties(), effectiveFrom, effectiveTo);

            this.validateRelationshipChange(userId,
                                            relationship,
                                            false,
                                            forLineage,
                                            forDuplicateProcessing,
                                            effectiveTime,
                                            methodName);

            /*
             * User has permission to proceed
             */
            repositoryHandler.updateRelationshipProperties(userId,
                                                           externalSourceGUID,
                                                           externalSourceName,
                                                           relationshipGUID,
                                                           newProperties,
                                                           methodName);

        }
    }


    /**
     * Validate that a relationship can be returned to the caller.
     *
     * @param userId calling user
     * @param relationship relationship to test
     * @param validatedAnchorGUIDs the anchor GUIDs that have been validated (don't want to do this many times).
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store

     */
    protected void validateRelationship(String       userId,
                                        Relationship relationship,
                                        List<String> validatedAnchorGUIDs,
                                        boolean      forLineage,
                                        boolean      forDuplicateProcessing,
                                        Date         effectiveTime,
                                        String       methodName) throws InvalidParameterException,
                                                                        PropertyServerException,
                                                                        UserNotAuthorizedException
    {
        final String entityOneParameterName = "relationship.getEntityOneProxy().getGUID()";
        final String entityTwoParameterName = "relationship.getEntityTwoProxy().getGUID()";

        validateEntityProxyAnchor(userId,
                                  relationship.getEntityOneProxy(),
                                  entityOneParameterName,
                                  validatedAnchorGUIDs,
                                  forLineage,
                                  forDuplicateProcessing,
                                  effectiveTime,
                                  methodName);

        validateEntityProxyAnchor(userId,
                                  relationship.getEntityTwoProxy(),
                                  entityTwoParameterName,
                                  validatedAnchorGUIDs,
                                  forLineage,
                                  forDuplicateProcessing,
                                  effectiveTime,
                                  methodName);
    }


    /**
     * Check that a relationship returned from the repository is linked to entities that
     * are visible to the caller.
     *
     * @param userId caller
     * @param entityProxy linked entity
     * @param entityProxyParameterName name of the parameter for this end
     * @param validatedAnchorGUIDs the anchor GUIDs that have been validated (don't want to do this many times).
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    private void validateEntityProxyAnchor(String       userId,
                                           EntityProxy  entityProxy,
                                           String       entityProxyParameterName,
                                           List<String> validatedAnchorGUIDs,
                                           boolean      forLineage,
                                           boolean      forDuplicateProcessing,
                                           Date         effectiveTime,
                                           String       methodName) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        AnchorIdentifiers anchorIdentifiers = this.getAnchorsFromAnchorsClassification(entityProxy, methodName);

        if (anchorIdentifiers == null)
        {
            EntityDetail connectToEntity = repositoryHandler.getEntityByGUID(userId,
                                                                             entityProxy.getGUID(),
                                                                             entityProxyParameterName,
                                                                             OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                             forLineage,
                                                                             forDuplicateProcessing,
                                                                             effectiveTime,
                                                                             methodName);

            anchorIdentifiers = this.getAnchorsFromAnchorsClassification(entityProxy, methodName);

            if ((anchorIdentifiers == null) || (anchorIdentifiers.anchorGUID == null) || (! validatedAnchorGUIDs.contains(anchorIdentifiers.anchorGUID)))
            {
                this.validateEntityAndAnchorForRead(userId,
                                                    connectToEntity.getType().getTypeDefName(),
                                                    connectToEntity,
                                                    entityProxyParameterName,
                                                    false,
                                                    false,
                                                    forLineage,
                                                    forDuplicateProcessing,
                                                    effectiveTime,
                                                    methodName);

                if ((anchorIdentifiers != null) && (anchorIdentifiers.anchorGUID != null))
                {
                    validatedAnchorGUIDs.add(anchorIdentifiers.anchorGUID);
                }
            }
        }
        else
        {
            /*
             * An element with zones or ownership of its own is always checked, since they override its anchor's.
             */
            boolean ownGovernance = this.hasOwnGovernance(entityProxy);

            if ((anchorIdentifiers.anchorGUID == null) || (ownGovernance) || (! validatedAnchorGUIDs.contains(anchorIdentifiers.anchorGUID)))
            {
                this.validateEntityAndAnchorForRead(userId,
                                                    entityProxy.getGUID(),
                                                    entityProxyParameterName,
                                                    OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                    false,
                                                    false,
                                                    forLineage,
                                                    forDuplicateProcessing,
                                                    effectiveTime,
                                                    methodName);

                if ((anchorIdentifiers.anchorGUID != null) && (! ownGovernance))
                {
                    validatedAnchorGUIDs.add(anchorIdentifiers.anchorGUID);
                }
            }
        }
    }


    /**
     * Thrown an exception if the user does not have permission to proceed with the update to a relationship.
     *
     * @param userId calling user
     * @param relationship retrieved relationship
     * @param isDelete is the action to delete
     * @param forLineage return elements marked with the Memento classification?
     * @param forDuplicateProcessing do not merge elements marked as duplicates?
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException either the unique identifier or the status are invalid in some way
     * @throws UserNotAuthorizedException the user is not allowed to perform this action
     * @throws PropertyServerException a problem with the metadata store
     */
    private void validateRelationshipChange(String       userId,
                                            Relationship relationship,
                                            boolean      isDelete,
                                            boolean      forLineage,
                                            boolean      forDuplicateProcessing,
                                            Date         effectiveTime,
                                            String       methodName) throws InvalidParameterException,
                                                                            PropertyServerException,
                                                                            UserNotAuthorizedException
    {
        final String entityOneParameterName = "relationship.getEntityOneProxy().getGUID()";
        final String entityTwoParameterName = "relationship.getEntityTwoProxy().getGUID()";

        String relationshipGUIDTypeName = relationship.getType().getTypeDefName();

        /*
         * Retrieve the end entities using the repository handler as calls to validate the anchor
         * via the security verifier are done here.
         */
        EntityDetail bean1Entity = repositoryHandler.getEntityByGUID(userId,
                                                                     relationship.getEntityOneProxy().getGUID(),
                                                                     entityOneParameterName,
                                                                     OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                     forLineage,
                                                                     forDuplicateProcessing,
                                                                     effectiveTime,
                                                                     methodName);

        EntityDetail anchor1Entity = this.validateEntityAndAnchorForRead(userId,
                                                                         OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                         bean1Entity,
                                                                         entityOneParameterName,
                                                                         true,
                                                                         false,
                                                                         forLineage,
                                                                         forDuplicateProcessing,
                                                                         effectiveTime,
                                                                         methodName);

        EntityDetail bean2Entity = repositoryHandler.getEntityByGUID(userId,
                                                                     relationship.getEntityTwoProxy().getGUID(),
                                                                     entityTwoParameterName,
                                                                     OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                     forLineage,
                                                                     forDuplicateProcessing,
                                                                     effectiveTime,
                                                                     methodName);

        EntityDetail anchor2Entity = this.validateEntityAndAnchorForRead(userId,
                                                                         OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                         bean2Entity,
                                                                         entityTwoParameterName,
                                                                         true,
                                                                         false,
                                                                         forLineage,
                                                                         forDuplicateProcessing,
                                                                         effectiveTime,
                                                                         methodName);

        if (! isDelete)
        {
            this.validateLinkRequest(userId, bean1Entity, anchor1Entity, bean2Entity, anchor2Entity, relationshipGUIDTypeName, methodName);
        }
        else if (this.isFeedbackRelationship(relationshipGUIDTypeName))
        {
            if (anchor1Entity != null)
            {
                securityVerifier.validateUserForAnchorDeleteFeedback(userId,
                                                                     anchor1Entity,
                                                                     bean2Entity,
                                                                     repositoryHelper,
                                                                     serviceName,
                                                                     methodName);
            }
            else
            {
                securityVerifier.validateUserForElementDeleteFeedback(userId,
                                                                      bean1Entity,
                                                                      bean2Entity,
                                                                      repositoryHelper,
                                                                      serviceName,
                                                                      methodName);
            }
        }
        else if (anchor1Entity != null)
        {
            if ((anchor2Entity != null) && (anchor1Entity.getGUID().equals(anchor2Entity.getGUID())))
            {
                /*
                 * Both ends of the relationship have the same anchor, so they are members of the anchor
                 */
                securityVerifier.validateUserForAnchorMemberUpdate(userId,
                                                                   anchor1Entity,
                                                                   repositoryHelper,
                                                                   serviceName,
                                                                   methodName);
            }
            else
            {
                securityVerifier.validateUserForAnchorDetach(userId,
                                                             anchor1Entity,
                                                             bean2Entity,
                                                             relationshipGUIDTypeName,
                                                             repositoryHelper,
                                                             serviceName,
                                                             methodName);
            }
        }
        else if (anchor2Entity == null)
        {
            securityVerifier.validateUserForElementDetach(userId,
                                                          bean1Entity,
                                                          bean2Entity,
                                                          relationshipGUIDTypeName,
                                                          repositoryHelper,
                                                          serviceName,
                                                          methodName);
        }
        else // anchor1 is null but anchor2 is not
        {
            securityVerifier.validateUserForAnchorDetach(userId,
                                                         anchor2Entity,
                                                         bean1Entity,
                                                         relationshipGUIDTypeName,
                                                         repositoryHelper,
                                                         serviceName,
                                                         methodName);
        }

        /*
         * User has permission to proceed
         */
    }


    /**
     * Is this a relationship that attaches feedback to an element?
     *
     * @param relationshipTypeName name of the type of relationship
     * @return boolean
     */
    private boolean isFeedbackRelationship(String relationshipTypeName)
    {
        return (repositoryHelper.isTypeOf(serviceName, relationshipTypeName, OpenMetadataType.ATTACHED_COMMENT_RELATIONSHIP.typeName)) ||
                (repositoryHelper.isTypeOf(serviceName, relationshipTypeName, OpenMetadataType.ATTACHED_LIKE_RELATIONSHIP.typeName)) ||
                (repositoryHelper.isTypeOf(serviceName, relationshipTypeName, OpenMetadataType.ATTACHED_TAG_RELATIONSHIP.typeName)) ||
                (repositoryHelper.isTypeOf(serviceName, relationshipTypeName, OpenMetadataType.ATTACHED_RATING_RELATIONSHIP.typeName));
    }


    /**
     * Check that the user is permitted to link two elements together, or to update the properties of the link between them.  Both
     * elements have already been checked to be visible to the user.  The element at end 1 is the one being changed (end 2 if only
     * that has an anchor), and the other element is linked to it.
     *
     * @param userId               userId of the user making the request
     * @param bean1Entity          element at end 1
     * @param anchor1Entity        anchor of the element at end 1 - this may be the element itself, or null if it is unanchored
     * @param bean2Entity          element at end 2
     * @param anchor2Entity        anchor of the element at end 2 - this may be the element itself, or null if it is unanchored
     * @param relationshipTypeName name of the type of relationship
     * @param methodName           calling method
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem retrieving the information needed to make the decision.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    private void validateLinkRequest(String       userId,
                                     EntityDetail bean1Entity,
                                     EntityDetail anchor1Entity,
                                     EntityDetail bean2Entity,
                                     EntityDetail anchor2Entity,
                                     String       relationshipTypeName,
                                     String       methodName) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        if (this.isFeedbackRelationship(relationshipTypeName))
        {
            if (anchor1Entity != null)
            {
                securityVerifier.validateUserForAnchorAddFeedback(userId, anchor1Entity, bean2Entity, repositoryHelper, serviceName, methodName);
            }
            else
            {
                securityVerifier.validateUserForElementAddFeedback(userId, bean1Entity, bean2Entity, repositoryHelper, serviceName, methodName);
            }
        }
        else if (anchor1Entity != null)
        {
            if ((anchor2Entity != null) && (Objects.equals(anchor1Entity.getGUID(), anchor2Entity.getGUID())))
            {
                /*
                 * Both ends of the relationship have the same anchor, so they are members of the anchor
                 */
                securityVerifier.validateUserForAnchorMemberUpdate(userId, anchor1Entity, repositoryHelper, serviceName, methodName);

                /*
                 * If the zones or ownership of the second element are different, it is protected in the same way as an element with another anchor.
                 */
                if (! this.hasSameOwnGovernance(anchor1Entity, anchor2Entity))
                {
                    securityVerifier.validateUserForElementAttachTo(userId, this.getGovernedElement(bean2Entity, methodName), anchor2Entity, relationshipTypeName, repositoryHelper, serviceName, methodName);
                }
            }
            else
            {
                securityVerifier.validateUserForAnchorAttach(userId, anchor1Entity, this.getGovernedElement(bean2Entity, methodName), relationshipTypeName, repositoryHelper, serviceName, methodName);
                securityVerifier.validateUserForElementAttachTo(userId, this.getGovernedElement(bean2Entity, methodName), anchor2Entity, relationshipTypeName, repositoryHelper, serviceName, methodName);
            }
        }
        else if (anchor2Entity == null)
        {
            securityVerifier.validateUserForElementAttach(userId, bean1Entity, bean2Entity, relationshipTypeName, repositoryHelper, serviceName, methodName);
            securityVerifier.validateUserForElementAttachTo(userId, bean2Entity, null, relationshipTypeName, repositoryHelper, serviceName, methodName);
        }
        else // anchor1 is null but anchor2 is not
        {
            securityVerifier.validateUserForAnchorAttach(userId, anchor2Entity, bean1Entity, relationshipTypeName, repositoryHelper, serviceName, methodName);
            securityVerifier.validateUserForElementAttachTo(userId, bean1Entity, null, relationshipTypeName, repositoryHelper, serviceName, methodName);
        }
    }


    /**
     * Check that the user is permitted to create an element that is anchored to this anchor.  Feedback, such as a comment, is checked as
     * feedback, since a user may be permitted to comment on an element that they cannot otherwise change.
     *
     * @param userId                       userId of the user making the request
     * @param anchorEntity                 anchor of the new element, already checked to be visible to the user
     * @param newElementTypeGUID           unique identifier of the new element's type
     * @param newElementTypeName           unique name of the new element's type
     * @param methodName                   calling method
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem with the security service.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    private void validateAnchorMemberCreate(String       userId,
                                            EntityDetail anchorEntity,
                                            String       newElementTypeGUID,
                                            String       newElementTypeName,
                                            String       methodName) throws InvalidParameterException,
                                                                            PropertyServerException,
                                                                            UserNotAuthorizedException
    {
        EntityDetail governingAnchor = this.getGoverningAnchor(anchorEntity, anchorEntity, methodName);

        if (this.isFeedbackType(newElementTypeName))
        {
            EntityDetail newEntity     = new EntityDetail();
            InstanceType newEntityType = new InstanceType();

            newEntityType.setTypeDefGUID(newElementTypeGUID);
            newEntityType.setTypeDefName(newElementTypeName);
            newEntity.setType(newEntityType);

            securityVerifier.validateUserForAnchorAddFeedback(userId, governingAnchor, newEntity, repositoryHelper, serviceName, methodName);
        }
        else
        {
            securityVerifier.validateUserForAnchorMemberCreate(userId, governingAnchor, repositoryHelper, serviceName, methodName);
        }
    }


    /**
     * Check that the user is permitted to anchor an existing element to another element.
     *
     * @param userId                       userId of the user making the request
     * @param anchorGUID                   unique identifier of the element that is to be the anchor
     * @param anchorGUIDParameterName      name of the parameter supplying the anchor's unique identifier
     * @param elementGUID                  unique identifier of the element to anchor
     * @param elementGUIDParameterName     name of the parameter supplying the element's unique identifier
     * @param relationshipTypeName         name of the type of relationship that links the two elements
     * @param forLineage                   the request is to support lineage retrieval
     * @param forDuplicateProcessing       the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime                the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName                   calling method
     * @throws InvalidParameterException one of the elements is not known, or is not visible to the user
     * @throws PropertyServerException a problem retrieving the elements, or with the security service
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    protected void validateAddToAnchorRequest(String  userId,
                                              String  anchorGUID,
                                              String  anchorGUIDParameterName,
                                              String  elementGUID,
                                              String  elementGUIDParameterName,
                                              String  relationshipTypeName,
                                              boolean forLineage,
                                              boolean forDuplicateProcessing,
                                              Date    effectiveTime,
                                              String  methodName) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        EntityDetail anchorEntity = repositoryHandler.getEntityByGUID(userId, anchorGUID, anchorGUIDParameterName, OpenMetadataType.OPEN_METADATA_ROOT.typeName, forLineage, forDuplicateProcessing, effectiveTime, methodName);
        EntityDetail entity       = repositoryHandler.getEntityByGUID(userId, elementGUID, elementGUIDParameterName, OpenMetadataType.OPEN_METADATA_ROOT.typeName, forLineage, forDuplicateProcessing, effectiveTime, methodName);

        invalidParameterHandler.validateObject(anchorEntity, anchorGUIDParameterName, methodName);
        invalidParameterHandler.validateObject(entity, elementGUIDParameterName, methodName);

        securityVerifier.validateUserForAnchorMemberAdd(userId,
                                                        this.getGoverningAnchor(anchorEntity, anchorEntity, methodName),
                                                        this.getGovernedElement(entity, methodName),
                                                        relationshipTypeName,
                                                        repositoryHelper,
                                                        serviceName,
                                                        methodName);
    }


    /**
     * Check that the user is permitted to link a new element to its parent.  This is called before the new element is created, so that a
     * refused request leaves nothing behind.  The user needs the same permission on the parent as they would to create the element and
     * then link it to the parent.  There is nothing more to check if the new element is anchored to the parent, or shares its
     * anchor, because adding members to the anchor is checked when the new element's anchor is set up.
     *
     * @param userId                       userId of the user making the request
     * @param newElementTypeGUID           unique identifier of the new element's type
     * @param newElementTypeName           unique name of the new element's type
     * @param isOwnAnchor                  is the new element to be its own anchor?
     * @param anchorGUID                   unique identifier of the new element's anchor, or null
     * @param parentEntity                 parent, already checked to be visible to the user
     * @param parentGUIDParameterName      name of the parameter supplying the parent's unique identifier
     * @param parentRelationshipTypeName   name of the type of relationship that links the new element to its parent
     * @param parentAtEnd1                 is the parent at end 1 of the relationship?
     * @param forLineage                   the request is to support lineage retrieval
     * @param forDuplicateProcessing       the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime                the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName                   calling method
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem retrieving the parent.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    protected void validateParentLinkRequest(String       userId,
                                             String       newElementTypeGUID,
                                             String       newElementTypeName,
                                             boolean      isOwnAnchor,
                                             String       anchorGUID,
                                             EntityDetail parentEntity,
                                             String       parentGUIDParameterName,
                                             String       parentRelationshipTypeName,
                                             boolean      parentAtEnd1,
                                             boolean      forLineage,
                                             boolean      forDuplicateProcessing,
                                             Date         effectiveTime,
                                             String       methodName) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        if (anchorGUID != null)
        {
            AnchorIdentifiers parentAnchors = this.getAnchorsFromAnchorsClassification(parentEntity, methodName);

            if ((anchorGUID.equals(parentEntity.getGUID())) ||
                    ((parentAnchors != null) && (anchorGUID.equals(parentAnchors.anchorGUID)) && (! this.hasOwnGovernance(parentEntity))))
            {
                return;
            }
        }

        EntityDetail parentAnchorEntity = this.validateEntityAndAnchorForRead(userId,
                                                                              OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                              parentEntity,
                                                                              parentGUIDParameterName,
                                                                              true,
                                                                              false,
                                                                              false,
                                                                              forLineage,
                                                                              forDuplicateProcessing,
                                                                              effectiveTime,
                                                                              methodName);

        /*
         * The new element does not exist yet.  It is represented by an entity with just a type.  It has no zones because the right to
         * create it is checked elsewhere, and so only the parent's zones affect the result.
         */
        EntityDetail newEntity     = new EntityDetail();
        InstanceType newEntityType = new InstanceType();

        newEntityType.setTypeDefGUID(newElementTypeGUID);
        newEntityType.setTypeDefName(newElementTypeName);
        newEntity.setType(newEntityType);

        EntityDetail newAnchorEntity = ((isOwnAnchor) || (anchorGUID != null)) ? newEntity : null;

        if (parentAtEnd1)
        {
            this.validateLinkRequest(userId, parentEntity, parentAnchorEntity, newEntity, newAnchorEntity, parentRelationshipTypeName, methodName);
        }
        else
        {
            this.validateLinkRequest(userId, newEntity, newAnchorEntity, parentEntity, parentAnchorEntity, parentRelationshipTypeName, methodName);
        }
    }


    /**
     * Update the properties associated with a relationship.  Effectivity dates are unchanged.
     *
     * @param userId caller's userId
     * @param externalSourceGUID guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName name of the software capability entity that represented the external source
     * @param relationshipGUID unique identifier of the relationship to update
     * @param relationshipGUIDParameterName  name of the parameter supplying the relationshipGUID
     * @param relationshipTypeName type name of relationship if known (null is ok)
     * @param isMergeUpdate should the supplied updateProperties be merged with existing properties (true) by replacing just the properties with
     *                      matching names, or should the entire properties of the instance be replaced?
     * @param relationshipProperties new properties for the relationship
     * @param forLineage return elements marked with the Memento classification?
     * @param forDuplicateProcessing do not merge elements marked as duplicates?
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the unique identifier of the relationship is null or invalid in some way; the properties are
     *                                    not valid for this type of relationship
     * @throws UserNotAuthorizedException the user is not allowed to perform this action
     * @throws PropertyServerException a problem with the metadata store
     */
    public void updateRelationshipProperties(String             userId,
                                             String             externalSourceGUID,
                                             String             externalSourceName,
                                             String             relationshipGUID,
                                             String             relationshipGUIDParameterName,
                                             String             relationshipTypeName,
                                             boolean            isMergeUpdate,
                                             InstanceProperties relationshipProperties,
                                             boolean            forLineage,
                                             boolean            forDuplicateProcessing,
                                             Date               effectiveTime,
                                             String             methodName) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(relationshipGUID, relationshipGUIDParameterName, methodName);

        Relationship relationship = repositoryHandler.getRelationshipByGUID(userId,
                                                                            relationshipGUID,
                                                                            relationshipGUIDParameterName,
                                                                            relationshipTypeName,
                                                                            effectiveTime,
                                                                            methodName);

        if (relationship != null)
        {
            /*
             * Sort out the properties
             */
            InstanceProperties newProperties = setUpNewProperties(isMergeUpdate,
                                                                  relationshipProperties,
                                                                  relationship.getProperties(),
                                                                  (relationship.getType() == null) ? null : relationship.getType().getTypeDefName(),
                                                                  methodName);

            this.validateRelationshipChange(userId,
                                            relationship,
                                            false,
                                            forLineage,
                                            forDuplicateProcessing,
                                            effectiveTime,
                                            methodName);

            /*
             * If there are no properties to change then nothing more to do
             */
            if ((newProperties == null) && (relationship.getProperties() == null))
            {
                auditLog.logMessage(methodName,
                                    GenericHandlersAuditCode.IGNORING_UNNECESSARY_RELATIONSHIP_UPDATE.getMessageDefinition(relationship.getType().getTypeDefName(),
                                                                                                                           relationship.getGUID(),
                                                                                                                           methodName,
                                                                                                                           userId));
                return;
            }

            /*
             * If nothing has changed in the properties then nothing to do
             */
            if ((newProperties != null) && (newProperties.equals(relationship.getProperties())))
            {
                auditLog.logMessage(methodName,
                                    GenericHandlersAuditCode.IGNORING_UNNECESSARY_RELATIONSHIP_UPDATE.getMessageDefinition(relationship.getType().getTypeDefName(),
                                                                                                                           relationship.getGUID(),
                                                                                                                           methodName,
                                                                                                                           userId));
                return;
            }

            repositoryHandler.updateRelationshipProperties(userId,
                                                           externalSourceGUID,
                                                           externalSourceName,
                                                           relationship,
                                                           newProperties,
                                                           methodName);
        }
    }


    /**
     * Return a visible relationship retrieved by its GUID.
     *
     * @param userId calling user
     * @param relationshipGUID unique identifier
     * @param relationshipGUIDParameterName parameter passing the unique identifier
     * @param relationshipTypeName type of relationship to be retrieved
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param forLineage return elements marked with the Memento classification?
     * @param forDuplicateProcessing do not merge elements marked as duplicates?
     * @param effectiveTime time when the relationship is effective
     * @param methodName calling method
     * @return list of retrieved objects or null if none found
     *
     * @throws InvalidParameterException  the input properties are invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    problem accessing the repositories
     */
    public Relationship getAttachmentLink(String       userId,
                                          String       relationshipGUID,
                                          String       relationshipGUIDParameterName,
                                          String       relationshipTypeName,
                                          Date         asOfTime,
                                          boolean      forLineage,
                                          boolean      forDuplicateProcessing,
                                          Date         effectiveTime,
                                          String       methodName) throws InvalidParameterException,
                                                                    PropertyServerException,
                                                                    UserNotAuthorizedException

    {
        Relationship relationship;

        if (asOfTime == null)
        {
            relationship = repositoryHandler.getRelationshipByGUID(userId,
                                                                   relationshipGUID,
                                                                   relationshipGUIDParameterName,
                                                                   relationshipTypeName,
                                                                   effectiveTime,
                                                                   methodName);
        }
        else
        {
            relationship = repositoryHandler.getRelationshipByGUID(userId,
                                                                   relationshipGUID,
                                                                   relationshipGUIDParameterName,
                                                                   relationshipTypeName,
                                                                   asOfTime,
                                                                   effectiveTime,
                                                                   methodName);
        }

        final String entityOneParameterName = "relationship.getEntityOneProxy().getGUID()";
        final String entityTwoParameterName = "relationship.getEntityTwoProxy().getGUID()";

        /*
         * Check that both ends are readable
         */
        this.validateEntityAndAnchorForRead(userId,
                                            relationship.getEntityOneProxy().getGUID(),
                                            entityOneParameterName,
                                            OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                            true,
                                            false,
                                            forLineage,
                                            forDuplicateProcessing,
                                            effectiveTime,
                                            methodName);

        this.validateEntityAndAnchorForRead(userId,
                                            relationship.getEntityTwoProxy().getGUID(),
                                            entityTwoParameterName,
                                            OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                            true,
                                            false,
                                            forLineage,
                                            forDuplicateProcessing,
                                            effectiveTime,
                                            methodName);

        return relationship;
    }


    /**
     * Return the relationship between the requested elements - there should be only one.  Note that the entities are not checked.
     *
     * @param userId     calling user
     * @param startingGUID identifier for the entity that the identifier is attached to
     * @param startingGUIDParameterName name of the parameter used to pass the guid
     * @param startingTypeName type name for anchor
     * @param attachmentRelationshipTypeGUID unique identifier of the relationship type connect to the attachment
     * @param attachmentRelationshipTypeName unique name of the relationship type connect to the attachment
     * @param attachmentEntityGUID unique identifier of the entity on the other end or null if unknown
     * @param attachmentEntityTypeName unique name of the attached entity's type
     * @param attachmentEntityEnd which relationship end should the attached entity be located? 0=either end; 1=end1; 2=end2
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage is this a lineage request
     * @param forDuplicateProcessing is this processing part of duplicate processing?
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of retrieved relationships or null if none found
     *
     * @throws InvalidParameterException  the input properties are invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    problem accessing the repositories
     */
    public Relationship  getUniqueAttachmentLink(String               userId,
                                                 String               startingGUID,
                                                 String               startingGUIDParameterName,
                                                 String               startingTypeName,
                                                 String               attachmentRelationshipTypeGUID,
                                                 String               attachmentRelationshipTypeName,
                                                 String               attachmentEntityGUID,
                                                 String               attachmentEntityTypeName,
                                                 int                  attachmentEntityEnd,
                                                 List<InstanceStatus> limitResultsByStatus,
                                                 Date                 asOfTime,
                                                 SequencingOrder      sequencingOrder,
                                                 String               sequencingProperty,
                                                 boolean              forLineage,
                                                 boolean              forDuplicateProcessing,
                                                 Date                 effectiveTime,
                                                 String               methodName) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        List<Relationship> relationships = this.getAttachmentLinks(userId,
                                                                   startingGUID,
                                                                   startingGUIDParameterName,
                                                                   startingTypeName,
                                                                   attachmentRelationshipTypeGUID,
                                                                   attachmentRelationshipTypeName,
                                                                   attachmentEntityGUID,
                                                                   attachmentEntityTypeName,
                                                                   attachmentEntityEnd,
                                                                   limitResultsByStatus,
                                                                   asOfTime,
                                                                   sequencingOrder,
                                                                   sequencingProperty,
                                                                   forLineage,
                                                                   forDuplicateProcessing,
                                                                   0,
                                                                   invalidParameterHandler.getMaxPagingSize(),
                                                                   effectiveTime,
                                                                   methodName);

        if ((relationships == null) || (relationships.isEmpty()))
        {
            return null;
        }
        else if (relationships.size() == 1)
        {
            return relationships.get(0);
        }
        else
        {
            errorHandler.handleAmbiguousRelationships(startingGUID,
                                                      startingTypeName,
                                                      attachmentRelationshipTypeName,
                                                      relationships,
                                                      methodName);

            return null;
        }
    }


    /**
     * Return all relationships attached to a specific entity.
     *
     * @param userId     calling user
     * @param startingGUID identifier for the entity that the identifier is attached to
     * @param startingGUIDParameterName name of the parameter used to pass the guid
     * @param startingTypeName type name for anchor
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage is this a lineage request
     * @param forDuplicateProcessing is this processing part of duplicate processing?
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of retrieved relationships or null if none found
     *
     * @throws InvalidParameterException  the input properties are invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    problem accessing the repositories
     */
    public List<Relationship>  getAllAttachmentLinks(String               userId,
                                                     String               startingGUID,
                                                     String               startingGUIDParameterName,
                                                     String               startingTypeName,
                                                     List<InstanceStatus> limitResultsByStatus,
                                                     Date                 asOfTime,
                                                     SequencingOrder      sequencingOrder,
                                                     String               sequencingProperty,
                                                     boolean              forLineage,
                                                     boolean              forDuplicateProcessing,
                                                     Date                 effectiveTime,
                                                     String               methodName) throws InvalidParameterException,
                                                                                             PropertyServerException,
                                                                                             UserNotAuthorizedException
    {
        int startFrom = 0;

        List<Relationship> relationships = this.getAttachmentLinks(userId,
                                                                   startingGUID,
                                                                   startingGUIDParameterName,
                                                                   startingTypeName,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   0,
                                                                   limitResultsByStatus,
                                                                   asOfTime,
                                                                   sequencingOrder,
                                                                   sequencingProperty,
                                                                   forLineage,
                                                                   forDuplicateProcessing,
                                                                   startFrom,
                                                                   invalidParameterHandler.getMaxPagingSize(),
                                                                   effectiveTime,
                                                                   methodName);

        if (relationships != null)
        {
            List<Relationship> fullRelationshipList = new ArrayList<>();

            while (relationships != null)
            {
                /*
                 * Save the retrieved relationships.
                 */
                fullRelationshipList.addAll(relationships);

                /*
                 * Get the next set of relationships.
                 */
                startFrom = startFrom + invalidParameterHandler.getMaxPagingSize();

                relationships = this.getAttachmentLinks(userId,
                                                        startingGUID,
                                                        startingGUIDParameterName,
                                                        startingTypeName,
                                                        null,
                                                        null,
                                                        null,
                                                        null,
                                                        0,
                                                        limitResultsByStatus,
                                                        asOfTime,
                                                        sequencingOrder,
                                                        sequencingProperty,
                                                        forLineage,
                                                        forDuplicateProcessing,
                                                        startFrom,
                                                        invalidParameterHandler.getMaxPagingSize(),
                                                        effectiveTime,
                                                        methodName);
            }

            return fullRelationshipList;
        }

        return null;
    }


    /**
     * Return the relationships to required elements attached to a specific entity.  Note that the entities are not checked.
     *
     * @param userId     calling user
     * @param startingGUID identifier for the entity that the identifier is attached to
     * @param startingGUIDParameterName name of the parameter used to pass the guid
     * @param startingTypeName type name for anchor
     * @param attachmentRelationshipTypeGUID unique identifier of the relationship type connect to the attachment
     * @param attachmentRelationshipTypeName unique name of the relationship type connect to the attachment
     * @param attachmentEntityGUID unique identifier of the entity on the other end or null if unknown
     * @param attachmentEntityTypeName unique name of the attached entity's type
     * @param attachmentEntityEnd which relationship end should the attached entity be located? 0=either end; 1=end1; 2=end2
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage is this a lineage request
     * @param forDuplicateProcessing is this processing part of duplicate processing?
     * @param startingFrom start position for results
     * @param pageSize     maximum number of results
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of retrieved relationships or null if none found
     *
     * @throws InvalidParameterException  the input properties are invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    problem accessing the repositories
     */
    public List<Relationship>  getAttachmentLinks(String               userId,
                                                  String               startingGUID,
                                                  String               startingGUIDParameterName,
                                                  String               startingTypeName,
                                                  String               attachmentRelationshipTypeGUID,
                                                  String               attachmentRelationshipTypeName,
                                                  String               attachmentEntityGUID,
                                                  String               attachmentEntityTypeName,
                                                  int                  attachmentEntityEnd,
                                                  List<InstanceStatus> limitResultsByStatus,
                                                  Date                 asOfTime,
                                                  SequencingOrder      sequencingOrder,
                                                  String               sequencingProperty,
                                                  boolean              forLineage,
                                                  boolean              forDuplicateProcessing,
                                                  int                  startingFrom,
                                                  int                  pageSize,
                                                  Date                 effectiveTime,
                                                  String               methodName) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(startingGUID, startingGUIDParameterName, methodName);

        EntityDetail startingEntity = this.getEntityFromRepository(userId,
                                                                   startingGUID,
                                                                   startingGUIDParameterName,
                                                                   startingTypeName,
                                                                   null,
                                                                   null,
                                                                   forLineage,
                                                                   forDuplicateProcessing,
                                                                   effectiveTime,
                                                                   methodName);
        
        return getAttachmentLinks(userId,
                                  startingEntity,
                                  startingGUIDParameterName,
                                  startingTypeName,
                                  attachmentRelationshipTypeGUID,
                                  attachmentRelationshipTypeName,
                                  attachmentEntityGUID,
                                  attachmentEntityTypeName,
                                  attachmentEntityEnd,
                                  limitResultsByStatus,
                                  asOfTime,
                                  sequencingOrder,
                                  sequencingProperty,
                                  forLineage,
                                  forDuplicateProcessing,
                                  startingFrom,
                                  pageSize,
                                  effectiveTime,
                                  methodName);
    }


    /**
     * Return the relationships to required elements attached to a specific entity.  Note that the entities are not checked.
     *
     * @param userId     calling user
     * @param startingEntity  the entity that the identifier is attached to
     * @param startingGUIDParameterName name of the parameter used to pass the guid
     * @param startingTypeName type name for anchor
     * @param attachmentRelationshipTypeGUID unique identifier of the relationship type connect to the attachment
     * @param attachmentRelationshipTypeName unique name of the relationship type connect to the attachment
     * @param attachmentEntityGUID unique identifier of the entity on the other end or null if unknown
     * @param attachmentEntityTypeName unique name of the attached entity's type
     * @param attachmentEntityEnd which relationship end should the attached entity be located? 0=either end; 1=end1; 2=end2
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage is this a lineage request
     * @param forDuplicateProcessing is this processing part of duplicate processing?
     * @param startingFrom start position for results
     * @param pageSize     maximum number of results
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of retrieved relationships or null if none found
     *
     * @throws InvalidParameterException  the input properties are invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    problem accessing the repositories
     */
    public List<Relationship>  getAttachmentLinks(String               userId,
                                                  EntityDetail         startingEntity,
                                                  String               startingGUIDParameterName,
                                                  String               startingTypeName,
                                                  String               attachmentRelationshipTypeGUID,
                                                  String               attachmentRelationshipTypeName,
                                                  String               attachmentEntityGUID,
                                                  String               attachmentEntityTypeName,
                                                  int                  attachmentEntityEnd,
                                                  List<InstanceStatus> limitResultsByStatus,
                                                  Date                 asOfTime,
                                                  SequencingOrder      sequencingOrder,
                                                  String               sequencingProperty,
                                                  boolean              forLineage,
                                                  boolean              forDuplicateProcessing,
                                                  int                  startingFrom,
                                                  int                  pageSize,
                                                  Date                 effectiveTime,
                                                  String               methodName) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateObject(startingEntity, startingGUIDParameterName, methodName);

        int queryPageSize = invalidParameterHandler.validatePaging(startingFrom, pageSize, methodName);

        List<Relationship> retrievedRelationships = repositoryHandler.getRelationshipsByType(userId,
                                                                                             startingEntity,
                                                                                             startingTypeName,
                                                                                             attachmentRelationshipTypeGUID,
                                                                                             attachmentRelationshipTypeName,
                                                                                             attachmentEntityEnd,
                                                                                             limitResultsByStatus,
                                                                                             asOfTime,
                                                                                             sequencingOrder,
                                                                                             sequencingProperty,
                                                                                             forLineage,
                                                                                             forDuplicateProcessing,
                                                                                             startingFrom,
                                                                                             queryPageSize,
                                                                                             effectiveTime,
                                                                                             methodName);

        if (retrievedRelationships == null)
        {
            return null;
        }

        /*
         * Retrieve all of the entities linked to the relationships.  This is done as a single retrieve
         * to minimise the calls to the repositories.  It also performs security checks
         */
        Map<String, EntityDetail> retrievedEntities = this.getValidatedEntities(userId,
                                                                                startingEntity.getGUID(),
                                                                                startingEntity.getType().getTypeDefName(),
                                                                                retrievedRelationships,
                                                                                attachmentEntityTypeName,
                                                                                null,
                                                                                null,
                                                                                0,
                                                                                forLineage,
                                                                                forDuplicateProcessing,
                                                                                effectiveTime,
                                                                                methodName);

        List<Relationship> results = new ArrayList<>();

        if (retrievedEntities != null)
        {
            retrievedEntities.put(startingEntity.getGUID(), startingEntity);

            /*
             * Only return relationships that link to approved entities.
             */
            for (Relationship relationship : retrievedRelationships)
            {
                if (relationship != null)
                {
                    EntityProxy otherEnd = repositoryHandler.getOtherEnd(startingEntity.getGUID(), startingTypeName, relationship, attachmentEntityEnd, methodName);

                    /*
                     * Does the relationship point to an appropriate type of entity?
                     */
                    if (repositoryHelper.isTypeOf(serviceName, otherEnd.getType().getTypeDefName(), attachmentEntityTypeName))
                    {
                        if ((attachmentEntityGUID == null) || (attachmentEntityGUID.equals(otherEnd.getGUID())))
                        {
                            /*
                             * Only return the relationship if the entity is visible to the caller.
                             */
                            EntityDetail retrievedEntity = retrievedEntities.get(otherEnd.getGUID());

                            if (retrievedEntity != null)
                            {
                                log.debug("Accepting relationship: " + relationship.getGUID());
                                results.add(relationship);
                            }
                            else
                            {
                                log.debug("Ignoring relationship as other end is not authorized: " + relationship.getGUID());
                            }
                        }
                        else
                        {
                            log.debug("Ignoring relationship based on entity instance: " + relationship.getGUID());
                        }
                    }
                    else
                    {
                        log.debug("Ignoring relationship based on type of attachment: " + relationship.getGUID());
                    }
                }
            }
        }

        return results;
    }


    /**
     * Retrieve the list of versions for the relationship.
     *
     * @param userId calling user
     * @param guid unique identifier of object to update
     * @param guidParameterName name of parameter supplying the GUID
     * @param fromTime starting time
     * @param toTime ending time
     * @param startingFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param sequencingOrder order of the results
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return list of beans
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem removing the properties from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<Relationship> getRelationshipHistory(String                 userId,
                                                     String                 guid,
                                                     String                 guidParameterName,
                                                     Date                   fromTime,
                                                     Date                   toTime,
                                                     int                    startingFrom,
                                                     int                    pageSize,
                                                     HistorySequencingOrder sequencingOrder,
                                                     boolean                forLineage,
                                                     boolean                forDuplicateProcessing,
                                                     Date                   effectiveTime,
                                                     String                 methodName) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(guid, guidParameterName, methodName);

        List<Relationship> relationships = repositoryHandler.getRelationshipHistory(userId,
                                                                                    guid,
                                                                                    fromTime,
                                                                                    toTime,
                                                                                    startingFrom,
                                                                                    pageSize,
                                                                                    sequencingOrder,
                                                                                    methodName);

        if (relationships != null)
        {
            for (Relationship relationship : relationships)
            {
                if (relationship != null)
                {
                    /*
                     * The history of a relationship is protected by the elements at both ends.
                     */
                    this.validateHistoryRead(userId, relationship.getEntityOneProxy().getGUID(), "relationship.getEntityOneProxy().getGUID()", OpenMetadataType.OPEN_METADATA_ROOT.typeName, false, forLineage, forDuplicateProcessing, effectiveTime, methodName);
                    this.validateHistoryRead(userId, relationship.getEntityTwoProxy().getGUID(), "relationship.getEntityTwoProxy().getGUID()", OpenMetadataType.OPEN_METADATA_ROOT.typeName, false, forLineage, forDuplicateProcessing, effectiveTime, methodName);

                    /*
                     * Only need to validate one
                     */
                    break;
                }
            }
        }

        return relationships;
    }


    /**
     * Return a list of relationships that match the supplied criteria.  The results can be returned over many pages.
     * Note: the visibility of the relationship and both entities is checked before returning a relationship to the caller.
     *
     * @param userId caller's userId
     * @param relationshipTypeName type of interest (null means any element type)
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include in
     *                                 (or, if skipSubtypes is true, exclude from) the search results.
     * @param skipSubtypes if true, relationshipSubtypeNames is treated as the list of subtypes to exclude from the
     *                     search results rather than the only subtypes to include.  Ignored if relationshipSubtypeNames is null.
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
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param startingFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<Relationship> findAttachmentLinks(String                userId,
                                                  String                relationshipTypeName,
                                                  List<String>          relationshipSubtypeNames,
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
                                                  boolean               forLineage,
                                                  boolean               forDuplicateProcessing,
                                                  int                   startingFrom,
                                                  int                   pageSize,
                                                  Date                  effectiveTime,
                                                  String                methodName) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException
    {
        invalidParameterHandler.validateUserId(userId, methodName);

        int queryPageSize = invalidParameterHandler.validatePaging(startingFrom, pageSize, methodName);

        String relationshipTypeGUID = null;

        if (relationshipTypeName != null)
        {
            relationshipTypeGUID = invalidParameterHandler.validateTypeName(relationshipTypeName,
                                                                            null,
                                                                            serviceName,
                                                                            methodName,
                                                                            repositoryHelper);
        }

        List<String> relationshipSubtypeGUIDs = null;

        if (relationshipSubtypeNames != null)
        {
            relationshipSubtypeGUIDs = new ArrayList<>();

            for (String subTypeName : relationshipSubtypeNames)
            {
                if (subTypeName != null)
                {
                    String subTypeGUID = invalidParameterHandler.validateTypeName(subTypeName,
                                                                                   relationshipTypeName,
                                                                                   serviceName,
                                                                                   methodName,
                                                                                   repositoryHelper);

                    if (subTypeGUID != null)
                    {
                        relationshipSubtypeGUIDs.add(subTypeGUID);
                    }
                }
            }
        }

        List<Relationship> retrievedRelationships = repositoryHandler.findRelationships(userId,
                                                                                        relationshipTypeGUID,
                                                                                        relationshipSubtypeGUIDs,
                                                                                        skipSubtypes,
                                                                                        end1EntityGUIDs,
                                                                                        end1EntityTypeGUID,
                                                                                        end2EntityGUIDs,
                                                                                        end2EntityTypeGUID,
                                                                                        endMatchCriteria,
                                                                                        searchProperties,
                                                                                        limitResultsByStatus,
                                                                                        asOfTime,
                                                                                        sequencingProperty,
                                                                                        sequencingOrder,
                                                                                        forDuplicateProcessing,
                                                                                        startingFrom,
                                                                                        queryPageSize,
                                                                                        effectiveTime,
                                                                                        methodName);

        if (retrievedRelationships != null)
        {
            List<Relationship> results              = new ArrayList<>();
            List<String>       validatedAnchorGUIDs = new ArrayList<>();

            for (Relationship relationship : retrievedRelationships)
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

                    results.add(relationship);
                }
                catch (Exception error)
                {
                    // ignore an element that is not visible to the caller
                }
            }

            return results;
        }

        return null;
    }


    /**
     * Return a count of the relationships that match the supplied criteria.  This has the same search semantics
     * as findAttachmentLinks(), but returns the number of matching relationships rather than the relationships
     * themselves.  Note that, unlike findAttachmentLinks(), the count returned is not passed through the
     * per-relationship visibility check, since applying that check would require fetching every matching
     * relationship, which defeats the purpose of an efficient count.
     *
     * @param userId caller's userId
     * @param relationshipTypeName type of interest (null means any element type)
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include in
     *                                 (or, if skipSubtypes is true, exclude from) the search results.
     * @param skipSubtypes if true, relationshipSubtypeNames is treated as the list of subtypes to exclude from the
     *                     search results rather than the only subtypes to include.  Ignored if relationshipSubtypeNames is null.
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
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param forLineage not used - accepted for call-site parity with findAttachmentLinks().
     * @param forDuplicateProcessing not used - accepted for call-site parity with findAttachmentLinks().
     * @param effectiveTime not used - accepted for call-site parity with findAttachmentLinks().
     * @param methodName calling method
     *
     * @return the number of elements matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public long countAttachmentLinks(String                userId,
                                     String                relationshipTypeName,
                                     List<String>          relationshipSubtypeNames,
                                     boolean               skipSubtypes,
                                     List<String>          end1EntityGUIDs,
                                     String                end1EntityTypeGUID,
                                     List<String>          end2EntityGUIDs,
                                     String                end2EntityTypeGUID,
                                     EndMatchCriteria      endMatchCriteria,
                                     SearchProperties      searchProperties,
                                     List<InstanceStatus>  limitResultsByStatus,
                                     Date                  asOfTime,
                                     boolean               forLineage,
                                     boolean               forDuplicateProcessing,
                                     Date                  effectiveTime,
                                     String                methodName) throws InvalidParameterException,
                                                                              UserNotAuthorizedException,
                                                                              PropertyServerException
    {
        return this.countAttachmentLinks(userId,
                                         relationshipTypeName,
                                         relationshipSubtypeNames,
                                         skipSubtypes,
                                         end1EntityGUIDs,
                                         end1EntityTypeGUID,
                                         end2EntityGUIDs,
                                         end2EntityTypeGUID,
                                         endMatchCriteria,
                                         searchProperties,
                                         limitResultsByStatus,
                                         asOfTime,
                                         forLineage,
                                         forDuplicateProcessing,
                                         effectiveTime,
                                         true,
                                         methodName);
    }


    /**
     * Return a count of the relationships that match the supplied criteria.
     * <br><br>
     * The two ways of answering this do not always agree, and pushDown chooses between them.
     * <br><br>
     * With pushDown true the repository counts the matching rows itself.  That is fast - it never
     * materialises the relationships - but it is the count of what matches the search, not of what a caller
     * would be given: findAttachmentLinks() puts every relationship it retrieves through a visibility check
     * on the entities at both ends, and silently drops the ones whose anchor the caller cannot read.  Where
     * any matching relationship has an end like that, the count comes out higher than the list, which is
     * exactly the discrepancy this parameter exists to let a caller resolve.
     * <br><br>
     * With pushDown false the relationships are retrieved and counted, so the answer agrees with the list by
     * construction - at the cost of reading every one of them.  Speed or agreement: the caller decides which
     * matters for what they are doing.
     *
     * @param userId caller's userId
     * @param relationshipTypeName type of interest (null means any element type)
     * @param relationshipSubtypeNames optional list of the names for subtypes of the requested type to include in
     *                                 (or, if skipSubtypes is true, exclude from) the search results.
     * @param skipSubtypes if true, relationshipSubtypeNames is treated as the list of subtypes to exclude from the
     *                     search results rather than the only subtypes to include.
     * @param end1EntityGUIDs optional list of entity guids used to match end 1 of the relationships.
     * @param end1EntityTypeGUID optional unique identifier of the type that the entity at end 1 must belong to.
     * @param end2EntityGUIDs optional list of entity guids used to match end 2 of the relationships.
     * @param end2EntityTypeGUID optional unique identifier of the type that the entity at end 2 must belong to.
     * @param endMatchCriteria criteria for matching the ends of the relationships.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param forLineage used only when pushDown is false, where the retrieval applies it - the repository count
     *                   does not.
     * @param forDuplicateProcessing used only when pushDown is false, for the same reason.
     * @param effectiveTime used only when pushDown is false, for the same reason.
     * @param pushDown true to count in the repository, false to count what a retrieval would actually return
     * @param methodName calling method
     *
     * @return the number of elements matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public long countAttachmentLinks(String                userId,
                                     String                relationshipTypeName,
                                     List<String>          relationshipSubtypeNames,
                                     boolean               skipSubtypes,
                                     List<String>          end1EntityGUIDs,
                                     String                end1EntityTypeGUID,
                                     List<String>          end2EntityGUIDs,
                                     String                end2EntityTypeGUID,
                                     EndMatchCriteria      endMatchCriteria,
                                     SearchProperties      searchProperties,
                                     List<InstanceStatus>  limitResultsByStatus,
                                     Date                  asOfTime,
                                     boolean               forLineage,
                                     boolean               forDuplicateProcessing,
                                     Date                  effectiveTime,
                                     boolean               pushDown,
                                     String                methodName) throws InvalidParameterException,
                                                                              UserNotAuthorizedException,
                                                                              PropertyServerException
    {
        invalidParameterHandler.validateUserId(userId, methodName);

        if (! pushDown)
        {
            /*
             * Count what findAttachmentLinks() would actually hand back, by paging through it.  This costs a
             * read of every matching relationship, and of the entities at their ends, which is what the
             * repository count exists to avoid - but it is the only way to return a number that agrees with
             * the list.
             */
            long count     = 0;
            int  startFrom = 0;
            int  pageSize  = invalidParameterHandler.getMaxPagingSize();

            while (true)
            {
                List<Relationship> page = this.findAttachmentLinks(userId,
                                                                    relationshipTypeName,
                                                                    relationshipSubtypeNames,
                                                                    skipSubtypes,
                                                                    end1EntityGUIDs,
                                                                    end1EntityTypeGUID,
                                                                    end2EntityGUIDs,
                                                                    end2EntityTypeGUID,
                                                                    endMatchCriteria,
                                                                    searchProperties,
                                                                    limitResultsByStatus,
                                                                    asOfTime,
                                                                    null,
                                                                    SequencingOrder.GUID,
                                                                    forLineage,
                                                                    forDuplicateProcessing,
                                                                    startFrom,
                                                                    pageSize,
                                                                    effectiveTime,
                                                                    methodName);

                if (page == null)
                {
                    /*
                     * Null ends the traversal.  An empty list does not - it means this batch was entirely
                     * removed by the visibility check, and the next one may still hold something.
                     */
                    break;
                }

                count     += page.size();
                startFrom += pageSize;
            }

            return count;
        }

        String relationshipTypeGUID = null;

        if (relationshipTypeName != null)
        {
            relationshipTypeGUID = invalidParameterHandler.validateTypeName(relationshipTypeName,
                                                                            null,
                                                                            serviceName,
                                                                            methodName,
                                                                            repositoryHelper);
        }

        List<String> relationshipSubtypeGUIDs = null;

        if (relationshipSubtypeNames != null)
        {
            relationshipSubtypeGUIDs = new ArrayList<>();

            for (String subTypeName : relationshipSubtypeNames)
            {
                if (subTypeName != null)
                {
                    String subTypeGUID = invalidParameterHandler.validateTypeName(subTypeName,
                                                                                   relationshipTypeName,
                                                                                   serviceName,
                                                                                   methodName,
                                                                                   repositoryHelper);

                    if (subTypeGUID != null)
                    {
                        relationshipSubtypeGUIDs.add(subTypeGUID);
                    }
                }
            }
        }

        return repositoryHandler.countRelationships(userId,
                                                     relationshipTypeGUID,
                                                     relationshipSubtypeGUIDs,
                                                     skipSubtypes,
                                                     end1EntityGUIDs,
                                                     end1EntityTypeGUID,
                                                     end2EntityGUIDs,
                                                     end2EntityTypeGUID,
                                                     endMatchCriteria,
                                                     searchProperties,
                                                     limitResultsByStatus,
                                                     asOfTime,
                                                     null,
                                                     null,
                                                     forDuplicateProcessing,
                                                     effectiveTime,
                                                     methodName);
    }


    /**
     * Return the entity for the required relationship attached to a specific entity.  This method assumes the starting entity has
     * a validated anchor
     *
     * @param userId     calling user
     * @param startingElementGUID identifier for the entity that the identifier is attached to
     * @param startingElementGUIDParameterName name of the parameter used to pass the guid
     * @param startingElementTypeName type name for anchor
     * @param relationshipTypeGUID unique identifier of the attachment's relationship type
     * @param relationshipTypeName unique name of the attachment's relationship type
     * @param resultingElementTypeName unique name of the attached entity's type
     * @param attachmentEntityEnd which relationship end should the attached entity be located? 0=either end; 1=end1; 2=end2
     * @param forLineage is this part of a lineage request?
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of retrieved objects or null if none found
     *
     * @throws InvalidParameterException  the input properties are invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    problem accessing the repositories
     */
    public EntityDetail getAttachedEntity(String       userId,
                                          String       startingElementGUID,
                                          String       startingElementGUIDParameterName,
                                          String       startingElementTypeName,
                                          String       relationshipTypeGUID,
                                          String       relationshipTypeName,
                                          String       resultingElementTypeName,
                                          int          attachmentEntityEnd,
                                          boolean      forLineage,
                                          boolean      forDuplicateProcessing,
                                          Date         effectiveTime,
                                          String       methodName) throws InvalidParameterException,
                                                                          PropertyServerException,
                                                                          UserNotAuthorizedException
    {
        EntityDetail startingEntity = this.getEntityFromRepository(userId,
                                                                   startingElementGUID,
                                                                   startingElementGUIDParameterName,
                                                                   startingElementTypeName,
                                                                   null,
                                                                   null,
                                                                   forLineage,
                                                                   forDuplicateProcessing,
                                                                   effectiveTime,
                                                                   methodName);

        EntityDetail entity = repositoryHandler.getEntityForRelationshipType(userId,
                                                                             startingEntity,
                                                                             startingElementTypeName,
                                                                             relationshipTypeGUID,
                                                                             relationshipTypeName,
                                                                             null,
                                                                             0,
                                                                             resultingElementTypeName,
                                                                             attachmentEntityEnd,
                                                                             null,
                                                                             null,
                                                                             SequencingOrder.CREATION_DATE_RECENT,
                                                                             null,
                                                                             forLineage,
                                                                             forDuplicateProcessing,
                                                                             effectiveTime,
                                                                             methodName);

        if (entity != null)
        {
            validateEntityAndAnchorForRead(userId,
                                           resultingElementTypeName,
                                           entity,
                                           startingElementGUIDParameterName,
                                           true,
                                           false,
                                           forLineage,
                                           forDuplicateProcessing,
                                           effectiveTime,
                                           methodName);
        }

        return entity;
    }


    /**
     * Return the entities for the required relationships attached to a specific entity.
     *
     * @param userId     calling user
     * @param startingGUID identifier for the entity that the identifier is attached to
     * @param startingGUIDParameterName name of the parameter used to pass the guid
     * @param startingTypeName type name for anchor
     * @param isExplicitGetRequest has the end user explicitly requested this entity?
     * @param relationshipTypeGUID unique identifier of the attachment's relationship type
     * @param relationshipTypeName unique name of the attachment's relationship type
     * @param resultingElementTypeName unique name of the attached entity's type
     * @param requiredClassificationName name of a classification that must be on the entity for a match
     * @param omittedClassificationName name of a classification that must NOT be on the entity for a match
     * @param attachmentEntityEnd which relationship end should the attached entity be located? 0=either end; 1=end1; 2=end2
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage is this part of a lineage request?
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param startingFrom start position for results
     * @param pageSize     maximum number of results
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of retrieved objects or null if none found
     *
     * @throws InvalidParameterException  the input properties are invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    problem accessing the repositories
     */
    public List<EntityDetail> getAttachedEntities(String               userId,
                                                  String               startingGUID,
                                                  String               startingGUIDParameterName,
                                                  String               startingTypeName,
                                                  boolean              isExplicitGetRequest,
                                                  String               relationshipTypeGUID,
                                                  String               relationshipTypeName,
                                                  String               resultingElementTypeName,
                                                  String               requiredClassificationName,
                                                  String               omittedClassificationName,
                                                  int                  attachmentEntityEnd,
                                                  List<InstanceStatus> limitResultsByStatus,
                                                  Date                 asOfTime,
                                                  SequencingOrder      sequencingOrder,
                                                  String               sequencingProperty,
                                                  boolean              forLineage,
                                                  boolean              forDuplicateProcessing,
                                                  int                  startingFrom,
                                                  int                  pageSize,
                                                  Date                 effectiveTime,
                                                  String               methodName) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(startingGUID, startingGUIDParameterName, methodName);

        EntityDetail startingEntity = this.getEntityFromRepository(userId,
                                                                   startingGUID,
                                                                   startingGUIDParameterName,
                                                                   startingTypeName,
                                                                   null,
                                                                   null,
                                                                   forLineage,
                                                                   forDuplicateProcessing,
                                                                   effectiveTime,
                                                                   methodName);

        return this.getAttachedEntities(userId,
                                        startingEntity,
                                        startingGUIDParameterName,
                                        startingTypeName,
                                        relationshipTypeGUID,
                                        relationshipTypeName,
                                        resultingElementTypeName,
                                        requiredClassificationName,
                                        omittedClassificationName,
                                        attachmentEntityEnd,
                                        limitResultsByStatus,
                                        asOfTime,
                                        sequencingOrder,
                                        sequencingProperty,
                                        forLineage,
                                        forDuplicateProcessing,
                                        startingFrom,
                                        pageSize,
                                        effectiveTime,
                                        methodName);
    }


    /**
     * Return the entities for the required relationships attached to a specific entity.
     *
     * @param userId     calling user
     * @param startingElement  the entity that the required element is attached to
     * @param startingElementGUIDParameterName name of the parameter used to pass the guid
     * @param startingElementTypeName type name for anchor
     * @param relationshipTypeGUID unique identifier of the attachment's relationship type
     * @param relationshipTypeName unique name of the attachment's relationship type
     * @param resultingElementTypeName unique name of the attached entity's type
     * @param requiredClassificationName name of a classification that must be on the entity for a match
     * @param omittedClassificationName name of a classification that must NOT be on the entity for a match
     * @param attachmentEntityEnd which relationship end should the attached entity be located? 0=either end; 1=end1; 2=end2
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage is this part of a lineage request?
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param startingFrom start position for results
     * @param pageSize     maximum number of results
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of retrieved objects or null if none found
     *
     * @throws InvalidParameterException  the input properties are invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    problem accessing the repositories
     */
    public List<EntityDetail> getAttachedEntities(String               userId,
                                                  EntityDetail         startingElement,
                                                  String               startingElementGUIDParameterName,
                                                  String               startingElementTypeName,
                                                  String               relationshipTypeGUID,
                                                  String               relationshipTypeName,
                                                  String               resultingElementTypeName,
                                                  String               requiredClassificationName,
                                                  String               omittedClassificationName,
                                                  int                  attachmentEntityEnd,
                                                  List<InstanceStatus> limitResultsByStatus,
                                                  Date                 asOfTime,
                                                  SequencingOrder      sequencingOrder,
                                                  String               sequencingProperty,
                                                  boolean              forLineage,
                                                  boolean              forDuplicateProcessing,
                                                  int                  startingFrom,
                                                  int                  pageSize,
                                                  Date                 effectiveTime,
                                                  String               methodName) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateObject(startingElement, startingElementGUIDParameterName, methodName);

        List<Relationship> relationships = repositoryHandler.getRelationshipsByType(userId,
                                                                                    startingElement,
                                                                                    startingElementTypeName,
                                                                                    relationshipTypeGUID,
                                                                                    relationshipTypeName,
                                                                                    attachmentEntityEnd,
                                                                                    limitResultsByStatus,
                                                                                    asOfTime,
                                                                                    sequencingOrder,
                                                                                    sequencingProperty,
                                                                                    forLineage,
                                                                                    forDuplicateProcessing,
                                                                                    startingFrom,
                                                                                    pageSize,
                                                                                    effectiveTime,
                                                                                    methodName);

        if (relationships == null)
        {
            return null;
        }

        /*
         * Retrieve all of the entities linked to the relationships.  This is done as a single retrieve
         * to minimise the calls to the repositories.
         */
        Map<String, EntityDetail> retrievedEntities = this.getValidatedEntities(userId,
                                                                                startingElement.getGUID(),
                                                                                startingElementTypeName,
                                                                                relationships,
                                                                                resultingElementTypeName,
                                                                                requiredClassificationName,
                                                                                omittedClassificationName,
                                                                                attachmentEntityEnd,
                                                                                forLineage,
                                                                                forDuplicateProcessing,
                                                                                effectiveTime,
                                                                                methodName);

        List<EntityDetail> visibleEntities = new ArrayList<>();

        if (retrievedEntities != null)
        {
            retrievedEntities.put(startingElement.getGUID(), startingElement);

            for (Relationship relationship : relationships)
            {
                if (relationship != null)
                {
                    EntityProxy entityProxy = repositoryHandler.getOtherEnd(startingElement.getGUID(), startingElementTypeName, relationship, attachmentEntityEnd, methodName);

                    if ((entityProxy != null) && (entityProxy.getType() != null) &&
                            (repositoryHelper.isTypeOf(serviceName, entityProxy.getType().getTypeDefName(), resultingElementTypeName)))
                    {
                        try
                        {
                            final String guidParameterName = "entityProxy.getGUID()";

                            visibleEntities.add(this.getEntityFromRepository(userId,
                                                                             entityProxy.getGUID(),
                                                                             guidParameterName,
                                                                             resultingElementTypeName,
                                                                             requiredClassificationName,
                                                                             omittedClassificationName,
                                                                             forLineage,
                                                                             forDuplicateProcessing,
                                                                             effectiveTime,
                                                                             methodName));
                        }
                        catch (InvalidParameterException | UserNotAuthorizedException |
                               PropertyServerException inaccessibleEntity)
                        {
                            // skip entities that are not visible to this user
                            if (log.isDebugEnabled())
                            {
                                log.debug("Skipping inaccessible entity: " + inaccessibleEntity);
                            }
                        }
                    }
                }
            }
        }

        return visibleEntities;
    }


    /**
     * Return the elements of the requested type attached to an entity identified by the starting GUID.
     *
     * @param userId     calling user
     * @param anchorGUID expected anchorGUID for this element
     * @param anchorGUIDParameterName parameter supplying anchorGUID
     * @param startingGUID identifier for the entity that the identifier is attached to
     * @param startingGUIDParameterName name of parameter supplying the GUID
     * @param startingTypeName name of the type of object being attached to
     * @param attachmentRelationshipTypeGUID unique identifier of the relationship type connect to the attachment
     * @param attachmentRelationshipTypeName unique name of the relationship type connect to the attachment
     * @param attachmentEntityTypeName unique name of the attached entity's type
     * @param requiredClassificationName  String the name of the classification that must be on the attached entity.
     * @param omittedClassificationName   String the name of a classification that must not be on the attached entity.
     * @param selectionEnd 0 means either end, 1 means only take from end 1, 2 means only take from end 2
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param startingFrom start position for results
     * @param pageSize     maximum number of results
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of retrieved objects or null if none found
     *
     * @throws InvalidParameterException  the input properties are invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    problem accessing the repositories
     */
    public   List<B> getAttachedElements(String               userId,
                                         String               anchorGUID,
                                         String               anchorGUIDParameterName,
                                         String               startingGUID,
                                         String               startingGUIDParameterName,
                                         String               startingTypeName,
                                         String               attachmentRelationshipTypeGUID,
                                         String               attachmentRelationshipTypeName,
                                         String               attachmentEntityTypeName,
                                         String               requiredClassificationName,
                                         String               omittedClassificationName,
                                         int                  selectionEnd,
                                         List<InstanceStatus> limitResultsByStatus,
                                         Date                 asOfTime,
                                         SequencingOrder      sequencingOrder,
                                         String               sequencingProperty,
                                         boolean              forLineage,
                                         boolean              forDuplicateProcessing,
                                         int                  startingFrom,
                                         int                  pageSize,
                                         Date                 effectiveTime,
                                         String               methodName) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(startingGUID, startingGUIDParameterName, methodName);

        if (anchorGUID != null)
        {
            EntityDetail anchorEntity = this.validateEntityAndAnchorForRead(userId,
                                                                            startingGUID,
                                                                            startingGUIDParameterName,
                                                                            startingTypeName,
                                                                            true,
                                                                            false,
                                                                            forLineage,
                                                                            forDuplicateProcessing,
                                                                            effectiveTime,
                                                                            methodName);

            invalidParameterHandler.validateAnchorGUID(anchorGUID, anchorGUIDParameterName, anchorEntity, startingGUID, startingTypeName, methodName);
        }

        EntityDetail startingEntity = this.getEntityFromRepository(userId,
                                                                   startingGUID,
                                                                   startingGUIDParameterName,
                                                                   startingTypeName,
                                                                   null,
                                                                   null,
                                                                   forLineage,
                                                                   forDuplicateProcessing,
                                                                   effectiveTime,
                                                                   methodName);

        /*
         * Get linked relationships
         */
        List<Relationship>  relationships = repositoryHandler.getRelationshipsByType(userId,
                                                                                     startingEntity,
                                                                                     startingTypeName,
                                                                                     attachmentRelationshipTypeGUID,
                                                                                     attachmentRelationshipTypeName,
                                                                                     selectionEnd,
                                                                                     limitResultsByStatus,
                                                                                     asOfTime,
                                                                                     sequencingOrder,
                                                                                     sequencingProperty,
                                                                                     forLineage,
                                                                                     forDuplicateProcessing,
                                                                                     startingFrom,
                                                                                     pageSize,
                                                                                     effectiveTime,
                                                                                     methodName);

        if (relationships == null)
        {
            return null;
        }

        /*
         * Retrieve all of the entities linked to the relationships.  This is done as a single retrieve
         * to minimise the calls to the repositories.
         */
        Map<String, EntityDetail> retrievedEntities = this.getValidatedEntities(userId,
                                                                                startingGUID,
                                                                                startingTypeName,
                                                                                relationships,
                                                                                attachmentEntityTypeName,
                                                                                requiredClassificationName,
                                                                                omittedClassificationName,
                                                                                selectionEnd,
                                                                                forLineage,
                                                                                forDuplicateProcessing,
                                                                                effectiveTime,
                                                                                methodName);
        List<B>  results = new ArrayList<>();

        if (retrievedEntities != null)
        {
            retrievedEntities.put(startingEntity.getGUID(), startingEntity);

            for (Relationship  relationship : relationships)
            {
                if (relationship != null)
                {
                    try
                    {
                        EntityProxy entityProxy = null;

                        if (selectionEnd == 0)
                        {
                            entityProxy = repositoryHandler.getOtherEnd(startingGUID,
                                                                        startingTypeName,
                                                                        relationship,
                                                                        selectionEnd,
                                                                        methodName);
                        }
                        else if (selectionEnd == 1)
                        {
                            entityProxy = relationship.getEntityOneProxy();
                        }
                        else if (selectionEnd == 2)
                        {
                            entityProxy = relationship.getEntityTwoProxy();
                        }

                        if (entityProxy != null)
                        {
                            EntityDetail retrievedEntity = retrievedEntities.get(entityProxy.getGUID());

                            if (retrievedEntity != null)
                            {
                                B bean = converter.getNewBean(beanClass, retrievedEntity, relationship, methodName);
                                if (bean != null)
                                {
                                    results.add(bean);
                                }
                            }
                        }
                    }
                    catch (InvalidParameterException  | PropertyServerException inaccessibleEntity)
                    {
                        // skip entities that are not visible to this user
                        if (log.isDebugEnabled())
                        {
                            log.debug("Skipping inaccessible entity: " + inaccessibleEntity);
                        }
                    }
                }
            }
        }

        /*
         * Be sure to return an empty list even if all of the entities have been filtered out.
         * Null means no more to receive
         */
        return results;
    }


    /**
     * Validates a list of entities retrieved from the repository as a result of a query.
     * It validates supported zones read security and the anchor GUID.  It does not handle Mementos, effective dates
     * and element status, since they are the responsibility of the repository handler.
     *
     * @param userId           userId of the user making the request.
     * @param startingGUID identifier for the entity that the identifier is attached to
     * @param startingTypeName name of the type of object being attached to
     * @param retrievedRelationships  relationships retrieved from the repository
     * @param attachmentEntityTypeName unique name of the attached entity's type
     * @param requiredClassificationName  String the name of the classification that must be on the attached entity
     * @param omittedClassificationName   String the name of a classification that must not be on the attached entity
     * @param selectionEnd 0 means either end, 1 means only take from end 1, 2 means only take from end 2
     * @param forLineage             the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName       calling method
     *
     * @return map of validated entities
     */
    public Map<String, EntityDetail> getValidatedEntities(String             userId,
                                                          String             startingGUID,
                                                          String             startingTypeName,
                                                          List<Relationship> retrievedRelationships,
                                                          String             attachmentEntityTypeName,
                                                          String             requiredClassificationName,
                                                          String             omittedClassificationName,
                                                          int                selectionEnd,
                                                          boolean            forLineage,
                                                          boolean            forDuplicateProcessing,
                                                          Date               effectiveTime,
                                                          String             methodName) throws InvalidParameterException
    {
        return this.getValidatedEntities(userId,
                                         startingGUID,
                                         startingTypeName,
                                         retrievedRelationships,
                                         attachmentEntityTypeName,
                                         requiredClassificationName,
                                         omittedClassificationName,
                                         selectionEnd,
                                         forLineage,
                                         forDuplicateProcessing,
                                         effectiveTime,
                                         null,
                                         methodName);
    }


    /**
     * Validates a list of entities retrieved from the repository as a result of a query.
     * It validates supported zones read security and the anchor GUID.  It does not handle Mementos, effective dates
     * and element status, since they are the responsibility of the repository handler.
     * <br><br>
     * When the query is part of assembling the view of an element (viewElementGUID is set), none of the elements it
     * returns are reported as found: building a view is not a search, so only genuine searches count towards an
     * element's findCount.
     *
     * @param userId           userId of the user making the request.
     * @param startingGUID identifier for the entity that the identifier is attached to
     * @param startingTypeName name of the type of object being attached to
     * @param retrievedRelationships  relationships retrieved from the repository
     * @param attachmentEntityTypeName unique name of the attached entity's type
     * @param requiredClassificationName  String the name of the classification that must be on the attached entity
     * @param omittedClassificationName   String the name of a classification that must not be on the attached entity
     * @param selectionEnd 0 means either end, 1 means only take from end 1, 2 means only take from end 2
     * @param forLineage             the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param viewElementGUID unique identifier of the element whose view is being assembled, or null
     * @param methodName       calling method
     *
     * @return map of validated entities
     */
    public Map<String, EntityDetail> getValidatedEntities(String             userId,
                                                          String             startingGUID,
                                                          String             startingTypeName,
                                                          List<Relationship> retrievedRelationships,
                                                          String             attachmentEntityTypeName,
                                                          String             requiredClassificationName,
                                                          String             omittedClassificationName,
                                                          int                selectionEnd,
                                                          boolean            forLineage,
                                                          boolean            forDuplicateProcessing,
                                                          Date               effectiveTime,
                                                          String             viewElementGUID,
                                                          String             methodName) throws InvalidParameterException
    {
        /*
         * Elements returned while assembling an element's view have not been searched for.
         */
        final boolean reportFinds = (viewElementGUID == null);

        if (retrievedRelationships != null)
        {
            final String guidParameterName = "relationship.end.guid";
            final String connectToGUIDParameterName = "relationship.entityProxy.guid";

            List<String>            extractedEntityGUIDs = new ArrayList<>();
            List<PropertyCondition> entityRetrievalQuery = new ArrayList<>();

            /*
             * Identify the entities that need to be retrieved.  The aim is to build a query that retrieves all of the
             * required entities in a single retrieve to minimize the calls to the repositories.
             */
            for (Relationship relationship : retrievedRelationships)
            {
                if (relationship != null)
                {
                    try
                    {
                        EntityProxy entityProxy = null;

                        if (selectionEnd == 0)
                        {
                            entityProxy = repositoryHandler.getOtherEnd(startingGUID,
                                                                        startingTypeName,
                                                                        relationship,
                                                                        selectionEnd,
                                                                        methodName);
                        }
                        else if (selectionEnd == 1)
                        {
                            entityProxy = relationship.getEntityOneProxy();
                        }
                        else if (selectionEnd == 2)
                        {
                            entityProxy = relationship.getEntityTwoProxy();
                        }

                        if (entityProxy != null)
                        {
                            if (! extractedEntityGUIDs.contains(entityProxy.getGUID()))
                            {
                                /*
                                 * Need to retrieve the entity for proxy so add to query
                                 */
                                PropertyCondition propertyCondition = new PropertyCondition();

                                propertyCondition.setProperty(OpenMetadataProperty.GUID.name);
                                propertyCondition.setOperator(PropertyComparisonOperator.EQ);

                                PrimitivePropertyValue primitivePropertyValue = new PrimitivePropertyValue();

                                primitivePropertyValue.setPrimitiveDefCategory(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING);
                                primitivePropertyValue.setTypeGUID(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING.getGUID());
                                primitivePropertyValue.setTypeName(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING.getName());
                                primitivePropertyValue.setPrimitiveValue(entityProxy.getGUID());

                                propertyCondition.setValue(primitivePropertyValue);

                                entityRetrievalQuery.add(propertyCondition);

                                extractedEntityGUIDs.add(entityProxy.getGUID());
                            }
                        }
                    }
                    catch (Exception invalidProxy)
                    {
                        // ignore this proxy because there is something wrong with it
                    }
                }
            }

            Map<String, EntityDetail> retrievedEntities = new HashMap<>();

            if (! extractedEntityGUIDs.isEmpty())
            {
                /*
                 * Retrieve the required entities
                 */
                if (attachmentEntityTypeName == null)
                {
                    retrievedEntities = this.getEntityList(userId,
                                                           OpenMetadataType.OPEN_METADATA_ROOT.typeGUID,
                                                           entityRetrievalQuery,
                                                           forLineage,
                                                           forDuplicateProcessing,
                                                           effectiveTime,
                                                           methodName);
                }
                else
                {
                    String typeGUID = invalidParameterHandler.validateTypeName(attachmentEntityTypeName,
                                                                               OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                               serviceName,
                                                                               methodName,
                                                                               repositoryHelper);
                    retrievedEntities = this.getEntityList(userId,
                                                           typeGUID,
                                                           entityRetrievalQuery,
                                                           forLineage,
                                                           forDuplicateProcessing,
                                                           effectiveTime,
                                                           methodName);
                }
            }

            /*
             * Gather visible entities
             */
            Set<String>               reportedAnchors  = new HashSet<>();
            Map<String, EntityDetail> retrievedAnchors = new HashMap<>();
            Map<String, EntityDetail> visibleEntities  = new HashMap<>();

            for (EntityDetail retrievedEntity : retrievedEntities.values())
            {
                /*
                 * Only process entities that are new.
                 */
                if ((retrievedEntity != null) && (!visibleEntities.containsKey(retrievedEntity.getGUID())))
                {
                    try
                    {
                        boolean beanValid = true;

                        if (requiredClassificationName != null)
                        {
                            try
                            {
                                if (repositoryHelper.getClassificationFromEntity(serviceName, retrievedEntity, requiredClassificationName, methodName) == null)
                                {
                                    beanValid = false;
                                }
                            }
                            catch (ClassificationErrorException error)
                            {
                                /*
                                 * Since this classification is not supported, it can not be attached to the entity
                                 */
                                beanValid = false;
                            }
                        }

                        if (omittedClassificationName != null)
                        {
                            try
                            {
                                if (repositoryHelper.getClassificationFromEntity(serviceName, retrievedEntity, omittedClassificationName, methodName) != null)
                                {
                                    beanValid = false;
                                }
                            }
                            catch (ClassificationErrorException error)
                            {
                                /*
                                 * Since this classification is not supported, it can not be attached to the entity
                                 */
                            }
                        }

                        if (beanValid)
                        {
                            /*
                             * This first processing looks at the retrieved entity itself to ensure it is visible.
                             * An exception is thrown if the entity is not visible.
                             */
                            validateRetrievedEntityIsVisible(userId,
                                                             retrievedEntity,
                                                             guidParameterName,
                                                             attachmentEntityTypeName,
                                                             false,
                                                             reportFinds,
                                                             methodName);

                            /*
                             * If an entity has an anchor, the unique identifier of the anchor should be in the Anchors classifications.
                             * If the entity is not being managed by this handler, or something equivalent that
                             * maintains the Anchors classification, it attempts to derive a new Anchors classification
                             * and add to the retrieved entity.
                             */
                            AnchorIdentifiers anchorIdentifiers = this.getAnchorGUIDForEntity(retrievedEntity,
                                                                                              guidParameterName,
                                                                                              forLineage,
                                                                                              forDuplicateProcessing,
                                                                                              effectiveTime,
                                                                                              methodName);

                            if (anchorIdentifiers != null)
                            {
                                String anchorGUID = anchorIdentifiers.anchorGUID;

                                /*
                                 * Every member is checked: whether another member of the same anchor passed or was refused
                                 * says nothing about this one.  The anchor itself is only retrieved once.
                                 */
                                if ((anchorGUID != null) && (! anchorGUID.equals(retrievedEntity.getGUID())))
                                {
                                    EntityDetail anchorEntity = retrievedAnchors.get(anchorGUID);

                                    if (anchorEntity == null)
                                    {
                                        anchorEntity = this.getAnchorEntity(userId,
                                                                            retrievedEntity,
                                                                            anchorIdentifiers,
                                                                            forLineage,
                                                                            forDuplicateProcessing,
                                                                            effectiveTime,
                                                                            methodName);

                                        /*
                                         * A deleted anchor, or a stand-in for it, is only permitted for some members.
                                         */
                                        if ((anchorEntity.getStatus() != null) && (anchorEntity.getStatus() != InstanceStatus.DELETED))
                                        {
                                            retrievedAnchors.put(anchorGUID, anchorEntity);
                                        }
                                    }

                                    validateAnchorEntity(userId,
                                                         retrievedEntity,
                                                         this.getGoverningAnchor(retrievedEntity, anchorEntity, methodName),
                                                         false,
                                                         false,
                                                         (reportFinds) && (reportedAnchors.add(anchorGUID)),
                                                         methodName);
                                }
                            }
                            else
                            {
                                /*
                                 * This first processing looks at the retrieved entity itself to ensure it is visible.
                                 */
                                validateRetrievedEntityIsVisible(userId,
                                                                 retrievedEntity,
                                                                 connectToGUIDParameterName,
                                                                 retrievedEntity.getType().getTypeDefName(),
                                                                 false,
                                                                 reportFinds,
                                                                 methodName);
                            }

                            visibleEntities.put(retrievedEntity.getGUID(), retrievedEntity);
                        }
                    }
                    catch (Exception unauthorizedEntity)
                    {
                        // ignore this entity since the user is not allowed to see it
                    }
                }
            }

            return visibleEntities;
        }

        return null;
    }


    /**
     * Return the entity for the supplied unique identifier (guid).  An exception is thrown if the entity does not exist.
     *
     * @param userId userId of the user making the request
     * @param requestedEntityGUID unique identifier of the entity to retrieve from the repository
     * @param requestedEntityGUIDParameterName name of the parameter supplying the GUID
     * @param requestedEntityTypeName name of type of entity to retrieve
     * @param requiredClassificationName  String the name of the classification that must be on the attached entity
     * @param omittedClassificationName   String the name of a classification that must not be on the attached entity
     * @param forLineage the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return retrieved entity
     * @throws InvalidParameterException the userId is null or invalid, the entity does not exist.
     * @throws PropertyServerException a problem retrieving information from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public EntityDetail getEntityFromRepository(String       userId,
                                                String       requestedEntityGUID,
                                                String       requestedEntityGUIDParameterName,
                                                String       requestedEntityTypeName,
                                                String       requiredClassificationName,
                                                String       omittedClassificationName,
                                                boolean      forLineage,
                                                boolean      forDuplicateProcessing,
                                                Date         effectiveTime,
                                                String       methodName) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        return this.getEntityFromRepository(userId, requestedEntityGUID, requestedEntityGUIDParameterName, requestedEntityTypeName, requiredClassificationName, omittedClassificationName, forLineage, forDuplicateProcessing, null, effectiveTime, methodName);
    }


    /**
     * Return the entity for the supplied unique identifier (guid).  An exception is thrown if the entity does not exist.
     *
     * @param userId userId of the user making the request
     * @param requestedEntityGUID unique identifier of the entity to retrieve from the repository
     * @param requestedEntityGUIDParameterName name of the parameter supplying the GUID
     * @param requestedEntityTypeName name of type of entity to retrieve
     * @param requiredClassificationName  String the name of the classification that must be on the attached entity
     * @param omittedClassificationName   String the name of a classification that must not be on the attached entity
     * @param forLineage the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return retrieved entity
     * @throws InvalidParameterException the userId is null or invalid, the entity does not exist.
     * @throws PropertyServerException a problem retrieving information from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public EntityDetail getEntityFromRepository(String       userId,
                                                String       requestedEntityGUID,
                                                String       requestedEntityGUIDParameterName,
                                                String       requestedEntityTypeName,
                                                String       requiredClassificationName,
                                                String       omittedClassificationName,
                                                boolean      forLineage,
                                                boolean      forDuplicateProcessing,
                                                Date         asOfTime,
                                                Date         effectiveTime,
                                                String       methodName) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        return this.getEntityFromRepository(userId,
                                            requestedEntityGUID,
                                            requestedEntityGUIDParameterName,
                                            requestedEntityTypeName,
                                            requiredClassificationName,
                                            omittedClassificationName,
                                            forLineage,
                                            forDuplicateProcessing,
                                            asOfTime,
                                            effectiveTime,
                                            true,
                                            methodName);
    }


    /**
     * Return the entity for the supplied unique identifier (guid).  An exception is thrown if the entity does not exist.
     * Use reportActivity=false when the entity is retrieved on behalf of another operation (such as a create or a
     * link) that reports its own activity, or by the server itself, so the retrieval is not counted as a user's
     * interest in the element.
     *
     * @param userId userId of the user making the request
     * @param requestedEntityGUID unique identifier of the entity to retrieve from the repository
     * @param requestedEntityGUIDParameterName name of the parameter supplying the GUID
     * @param requestedEntityTypeName name of type of entity to retrieve
     * @param requiredClassificationName  String the name of the classification that must be on the attached entity
     * @param omittedClassificationName   String the name of a classification that must not be on the attached entity
     * @param forLineage the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param reportActivity should the retrieval be reported as user activity?
     * @param methodName calling method
     *
     * @return retrieved entity
     * @throws InvalidParameterException the userId is null or invalid, the entity does not exist.
     * @throws PropertyServerException a problem retrieving information from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public EntityDetail getEntityFromRepository(String       userId,
                                                String       requestedEntityGUID,
                                                String       requestedEntityGUIDParameterName,
                                                String       requestedEntityTypeName,
                                                String       requiredClassificationName,
                                                String       omittedClassificationName,
                                                boolean      forLineage,
                                                boolean      forDuplicateProcessing,
                                                Date         asOfTime,
                                                Date         effectiveTime,
                                                boolean      reportActivity,
                                                String       methodName) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(requestedEntityGUID, requestedEntityGUIDParameterName, methodName);

        EntityDetail  retrievedEntity = repositoryHandler.getEntityByGUID(userId,
                                                                          requestedEntityGUID,
                                                                          requestedEntityGUIDParameterName,
                                                                          requestedEntityTypeName,
                                                                          forLineage,
                                                                          forDuplicateProcessing,
                                                                          asOfTime,
                                                                          effectiveTime,
                                                                          methodName);

        /*
         * This method validates that the entity is visible to the calling user.
         */
        this.validateEntityAndAnchorForRead(userId,
                                            requestedEntityTypeName,
                                            retrievedEntity,
                                            requestedEntityGUIDParameterName,
                                            true,
                                            false,
                                            reportActivity,
                                            forLineage,
                                            forDuplicateProcessing,
                                            effectiveTime,
                                            methodName);

        boolean beanValid = true;

        if (requiredClassificationName != null)
        {
            try
            {
                if (repositoryHelper.getClassificationFromEntity(serviceName, retrievedEntity, requiredClassificationName, methodName) == null)
                {
                    beanValid = false;
                }
            }
            catch (ClassificationErrorException error)
            {
                /*
                 * Since this classification is not supported, it can not be attached to the entity
                 */
                beanValid = false;
            }
        }

        if (omittedClassificationName != null)
        {
            try
            {
                if (repositoryHelper.getClassificationFromEntity(serviceName, retrievedEntity, omittedClassificationName, methodName) != null)
                {
                    beanValid = false;
                }
            }
            catch (ClassificationErrorException error)
            {
                /*
                 * Since this classification is not supported, it can not be attached to the entity
                 */
            }
        }

        if (! beanValid)
        {
            return null;
        }

        return retrievedEntity;
    }


    /**
     * Use the supplied unique identifier (guid) of an entity in the repository to retrieve its contents as a bean.
     * The entity is checked to ensure it is of the required return type.
     *
     * @param userId calling user
     * @param guid unique identifier of the entity to retrieve
     * @param guidParameterName parameter supplying the unique identifier
     * @param resultTypeName type of the retrieve entity
     * @param methodName calling method
     * @return B bean
     * @throws InvalidParameterException  one of the properties (probably the GUID) is invalid
     * @throws PropertyServerException    the repository services hit an unexpected problem
     * @throws UserNotAuthorizedException the user is not permitted to access this entity
     */
    public B getBeanFromRepository(String userId,
                                   String guid,
                                   String guidParameterName,
                                   String resultTypeName,
                                   String methodName) throws InvalidParameterException,
                                                             PropertyServerException,
                                                             UserNotAuthorizedException
    {
        return this.getBeanFromRepository(userId,
                                          guid,
                                          guidParameterName,
                                          resultTypeName,
                                          false,
                                          false,
                                          new Date(),
                                          methodName);
    }


    /**
     * Return the bean for the supplied unique identifier (guid).  An exception occurs if the bean GUID is not known.
     *
     * @param userId userId of the user making the request
     * @param guid unique identifier of the entity to retrieve from the repository
     * @param guidParameterName name of the parameter supplying the GUID
     * @param entityTypeName name of type of entity to retrieve
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return new bean
     * @throws InvalidParameterException the userId is null or invalid.
     * @throws PropertyServerException a problem retrieving information from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public B getBeanFromRepository(String       userId,
                                   String       guid,
                                   String       guidParameterName,
                                   String       entityTypeName,
                                   boolean      forLineage,
                                   boolean      forDuplicateProcessing,
                                   Date         effectiveTime,
                                   String       methodName) throws InvalidParameterException,
                                                                   PropertyServerException,
                                                                   UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(guid, guidParameterName, methodName);

        EntityDetail entity = this.getEntityFromRepository(userId,
                                                           guid,
                                                           guidParameterName,
                                                           entityTypeName,
                                                           null,
                                                           null,
                                                           forLineage,
                                                           forDuplicateProcessing,
                                                           effectiveTime,
                                                           methodName);

        if (entity != null)
        {
            return converter.getNewBean(beanClass, entity, methodName);
        }

        return null;
    }


    /**
     * Return the bean for the supplied unique identifier (guid).  An exception occurs if the bean GUID is not known.
     *
     * @param userId userId of the user making the request
     * @param guid unique identifier of the entity to retrieve from the repository
     * @param guidParameterName name of the parameter supplying the GUID
     * @param entityTypeName name of type of entity to retrieve
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return new bean
     * @throws InvalidParameterException the userId is null or invalid.
     * @throws PropertyServerException a problem retrieving information from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public B getBeanFromRepository(String       userId,
                                   String       guid,
                                   String       guidParameterName,
                                   String       entityTypeName,
                                   boolean      forLineage,
                                   boolean      forDuplicateProcessing,
                                   Date         asOfTime,
                                   Date         effectiveTime,
                                   String       methodName) throws InvalidParameterException,
                                                                   PropertyServerException,
                                                                   UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(guid, guidParameterName, methodName);

        EntityDetail entity = this.getEntityFromRepository(userId,
                                                           guid,
                                                           guidParameterName,
                                                           entityTypeName,
                                                           null,
                                                           null,
                                                           forLineage,
                                                           forDuplicateProcessing,
                                                           asOfTime,
                                                           effectiveTime,
                                                           methodName);

        if (entity != null)
        {
            return converter.getNewBean(beanClass, entity, methodName);
        }

        return null;
    }


    /**
     * This method fills an instance properties object with the list of names properties, each with the supplied search value.
     * It is used when searching for a specific value that may be located in multiple properties.
     *
     * @param searchValue property value to store in each named property
     * @param specificMatchPropertyNames list of property names to
     * @param methodName calling method
     * @return instance properties object
     */
    private InstanceProperties getSearchInstanceProperties(String       searchValue,
                                                           List<String> specificMatchPropertyNames,
                                                           String       methodName)
    {
        InstanceProperties properties = new InstanceProperties();

        for (String propertyName : specificMatchPropertyNames)
        {
            if (propertyName != null)
            {
                properties = repositoryHelper.addStringPropertyToInstance(serviceName,
                                                                          properties,
                                                                          propertyName,
                                                                          searchValue,
                                                                          methodName);
            }
        }

        return properties;
    }


    /**
     * Record the entities that have been detected as duplicates because they share a name that should be unique.
     * They are linked together with PeerDuplicateLink relationships with a status of DISCOVERED, and no
     * classifications are added.  This means the duplicates are marked for a steward to review, but the
     * deduplication processing continues to ignore them: it only combines entities that carry the KnownDuplicate
     * classification and are linked with a VALIDATED PeerDuplicateLink relationship.
     * The oldest entity is used as the origin (end 1) of each new relationship, matching the definition of the
     * relationship's ends.  Pairs that are already linked are left alone so that repeated requests do not build
     * up multiple relationships between the same entities.
     * This is a best-effort operation.  The caller is about to throw an exception to report the duplicates and
     * that exception must not be replaced by a failure to record them.
     *
     * @param userId calling user - used if this server has no local server userId defined
     * @param retrievedEntities the entities that share the name
     * @param resultTypeName type of the entities that were requested
     * @param name the duplicated name
     * @param namePropertyName the open metadata property that the name was matched on
     * @param methodName calling method
     */
    private void markDetectedDuplicates(String             userId,
                                        List<EntityDetail> retrievedEntities,
                                        String             resultTypeName,
                                        String             name,
                                        String             namePropertyName,
                                        String             methodName)
    {
        final String localMethodName = "markDetectedDuplicates";

        /*
         * Remove null and repeated entries, and order the entities so that the oldest is first.
         */
        List<EntityDetail> duplicateEntities = new ArrayList<>();
        Set<String>        duplicateGUIDs    = new HashSet<>();

        if (retrievedEntities != null)
        {
            for (EntityDetail entity : retrievedEntities)
            {
                /*
                 * Both ends of a PeerDuplicateLink relationship must be a Referenceable.
                 */
                if ((entity != null) && (entity.getType() != null) &&
                        (repositoryHelper.isTypeOf(serviceName, entity.getType().getTypeDefName(), OpenMetadataType.REFERENCEABLE.typeName)) &&
                        (duplicateGUIDs.add(entity.getGUID())))
                {
                    duplicateEntities.add(entity);
                }
            }
        }

        if (duplicateEntities.size() < 2)
        {
            return;
        }

        /*
         * The oldest entity becomes the origin of each link.  Where two were created at the same moment -
         * which is ordinary for elements that arrived in the same archive load - the identifier breaks the
         * tie, so the same pair always links the same way round.  Without the tie-break the order can differ
         * between calls, and a second link is created in the opposite direction to one that already exists.
         */
        duplicateEntities.sort(Comparator.comparing((EntityDetail entity) -> entity.getCreateTime(),
                                                     Comparator.nullsLast(Comparator.naturalOrder()))
                                          .thenComparing(EntityDetail::getGUID));

        String       linkingUserId   = localServerUserId;
        EntityDetail originEntity    = duplicateEntities.get(0);

        if (linkingUserId == null)
        {
            linkingUserId = userId;
        }

        try
        {
            InstanceProperties relationshipProperties = repositoryHelper.addIntPropertyToInstance(serviceName,
                                                                                                  null,
                                                                                                  OpenMetadataProperty.STATUS_IDENTIFIER.name,
                                                                                                  StatusIdentifier.DISCOVERED.getOrdinal(),
                                                                                                  localMethodName);

            relationshipProperties = repositoryHelper.addStringPropertyToInstance(serviceName,
                                                                                  relationshipProperties,
                                                                                  OpenMetadataProperty.SOURCE.name,
                                                                                  serviceName + " running in server " + serverName,
                                                                                  localMethodName);

            relationshipProperties = repositoryHelper.addStringPropertyToInstance(serviceName,
                                                                                  relationshipProperties,
                                                                                  OpenMetadataProperty.NOTES.name,
                                                                                  "Detected by method " + methodName + " because these " + resultTypeName +
                                                                                          " entities share a " + namePropertyName + " of " + name,
                                                                                  localMethodName);

            for (EntityDetail duplicateEntity : duplicateEntities)
            {
                if (! originEntity.getGUID().equals(duplicateEntity.getGUID()))
                {
                    /*
                     * The existing relationships are retrieved with forDuplicateProcessing set to true because the
                     * repository handler removes duplicate links from the results of a normal retrieval request.
                     * A null effective time means that a link that is not effective now still counts as a marker.
                     */
                    List<Relationship> existingLinks = repositoryHandler.getRelationshipsBetweenEntities(linkingUserId,
                                                                                                         originEntity.getGUID(),
                                                                                                         resultTypeName,
                                                                                                         duplicateEntity.getGUID(),
                                                                                                         OpenMetadataType.PEER_DUPLICATE_LINK.typeGUID,
                                                                                                         OpenMetadataType.PEER_DUPLICATE_LINK.typeName,
                                                                                                         0,
                                                                                                         null,
                                                                                                         null,
                                                                                                         SequencingOrder.CREATION_DATE_RECENT,
                                                                                                         null,
                                                                                                         true,
                                                                                                         true,
                                                                                                         null,
                                                                                                         localMethodName);

                    if ((existingLinks == null) || (existingLinks.isEmpty()))
                    {
                        repositoryHandler.createRelationship(linkingUserId,
                                                             OpenMetadataType.PEER_DUPLICATE_LINK.typeGUID,
                                                             null,
                                                             null,
                                                             originEntity.getGUID(),
                                                             duplicateEntity.getGUID(),
                                                             relationshipProperties,
                                                             localMethodName);
                    }
                }
            }

            if (auditLog != null)
            {
                auditLog.logMessage(methodName,
                                    GenericHandlersAuditCode.DISCOVERED_DUPLICATES.getMessageDefinition(methodName,
                                                                                                        resultTypeName,
                                                                                                        namePropertyName,
                                                                                                        name,
                                                                                                        duplicateGUIDs.toString()));
            }
        }
        catch (Exception error)
        {
            if (auditLog != null)
            {
                auditLog.logException(methodName,
                                      GenericHandlersAuditCode.UNABLE_TO_MARK_DUPLICATES.getMessageDefinition(methodName,
                                                                                                              duplicateGUIDs.toString(),
                                                                                                              error.getClass().getName(),
                                                                                                              error.getMessage()),
                                      error);
            }
        }
    }


    /**
     * Return the unique identifier of the entity that has the supplied unique name. An exception is thrown if
     * multiple entities are found with this name.
     *
     * @param userId the calling user
     * @param name  value to search
     * @param nameParameterName parameter providing value
     * @param namePropertyName open metadata property name to match on
     * @param resultTypeGUID unique identifier of the type that the results should match with
     * @param resultTypeName unique value of the type that the results should match with
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return unique identifier of the requested entity/bean
     * @throws InvalidParameterException the userId is null or invalid.
     * @throws PropertyServerException a problem retrieving information from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String getBeanGUIDByUniqueName(String               userId,
                                          String               name,
                                          String               nameParameterName,
                                          String               namePropertyName,
                                          String               resultTypeGUID,
                                          String               resultTypeName,
                                          List<InstanceStatus> limitResultsByStatus,
                                          Date                 asOfTime,
                                          SequencingOrder      sequencingOrder,
                                          String               sequencingPropertyName,
                                          boolean              forLineage,
                                          boolean              forDuplicateProcessing,
                                          Date                 effectiveTime,
                                          String               methodName) throws InvalidParameterException,
                                                                                  PropertyServerException,
                                                                                  UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(name, nameParameterName, methodName);

        int queryPageSize = invalidParameterHandler.getMaxPagingSize();

        InstanceProperties matchProperties = repositoryHelper.addStringPropertyToInstance(serviceName,
                                                                                          null,
                                                                                          namePropertyName,
                                                                                          name,
                                                                                          methodName);

        List<EntityDetail> retrievedEntities = repositoryHandler.getEntitiesByName(userId,
                                                                                   matchProperties,
                                                                                   resultTypeGUID,
                                                                                   limitResultsByStatus,
                                                                                   null,
                                                                                   asOfTime,
                                                                                   sequencingOrder,
                                                                                   sequencingPropertyName,
                                                                                   forLineage,
                                                                                   forDuplicateProcessing,
                                                                                   0,
                                                                                   queryPageSize,
                                                                                   effectiveTime,
                                                                                   methodName);


        /*
         * The loop is necessary because some entities returned may not be visible to the calling user.
         * Once they are filtered out, more entities need to be retrieved to fill the gaps.
         */
        String        guid = null;
        Set<String>   duplicateEntities = new HashSet<>();
        List<EntityDetail> visibleEntities = new ArrayList<>();
        String        entityParameterName = "Entity from search of value " + name;

        if (retrievedEntities != null)
        {
            for (EntityDetail entity : retrievedEntities)
            {
                if (entity != null)
                {
                    try
                    {
                        validateEntityAndAnchorForRead(userId,
                                                       resultTypeName,
                                                       entity,
                                                       entityParameterName,
                                                       true,
                                                       false,
                                                       forLineage,
                                                       forDuplicateProcessing,
                                                       effectiveTime,
                                                       methodName);

                        /*
                         * Valid entity to return since no exception occurred.  Only an entity that is visible
                         * counts as a duplicate: one whose anchor has gone is hidden from every search, and it
                         * must not turn a lookup of the one remaining visible element into a failure.
                         */
                        duplicateEntities.add(entity.getGUID());
                        visibleEntities.add(entity);

                        if (guid == null)
                        {
                            guid = entity.getGUID();
                        }
                    }
                    catch (InvalidParameterException | PropertyServerException | UserNotAuthorizedException invisibleEntity)
                    {
                        /*
                         * Skipping entity
                         */
                    }
                }
            }
        }

        if (guid == null)
        {
            return null;
        }
        else if (duplicateEntities.size() == 1)
        {
            return guid;
        }

        /*
         * Leave a marker for the steward that these entities have been detected as duplicates.
         */
        this.markDetectedDuplicates(userId, visibleEntities, resultTypeName, name, namePropertyName, methodName);

        throw new PropertyServerException(GenericHandlersErrorCode.MULTIPLE_ENTITIES_FOUND.getMessageDefinition(resultTypeName,
                                                                                                                name,
                                                                                                                duplicateEntities.toString(),
                                                                                                                methodName,
                                                                                                                namePropertyName,
                                                                                                                serverName),
                                          this.getClass().getName(),
                                          methodName);
    }


    /**
     * Return the list of beans of the requested type that match the supplied value.
     *
     * @param userId the calling user
     * @param name  value to search
     * @param nameParameterName parameter providing value
     * @param namePropertyName open metadata property name to match on
     * @param resultTypeGUID unique identifier of the type that the results should match with
     * @param resultTypeName unique value of the type that the results should match with
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of beans
     * @throws InvalidParameterException the userId is null or invalid.
     * @throws PropertyServerException a problem retrieving information from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public B getBeanByUniqueName(String               userId,
                                 String               name,
                                 String               nameParameterName,
                                 String               namePropertyName,
                                 String               resultTypeGUID,
                                 String               resultTypeName,
                                 List<InstanceStatus> limitResultsByStatus,
                                 Date                 asOfTime,
                                 SequencingOrder      sequencingOrder,
                                 String               sequencingPropertyName,
                                 boolean              forLineage,
                                 boolean              forDuplicateProcessing,
                                 Date                 effectiveTime,
                                 String               methodName) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(name, nameParameterName, methodName);

        int queryPageSize = invalidParameterHandler.getMaxPagingSize();

        InstanceProperties matchProperties = repositoryHelper.addStringPropertyToInstance(serviceName,
                                                                                          null,
                                                                                          namePropertyName,
                                                                                          name,
                                                                                          methodName);

        List<EntityDetail> retrievedEntities = repositoryHandler.getEntitiesByName(userId,
                                                                                   matchProperties,
                                                                                   resultTypeGUID,
                                                                                   limitResultsByStatus,
                                                                                   null,
                                                                                   asOfTime,
                                                                                   sequencingOrder,
                                                                                   sequencingPropertyName,
                                                                                   forLineage,
                                                                                   forDuplicateProcessing,
                                                                                   0,
                                                                                   queryPageSize,
                                                                                   effectiveTime,
                                                                                   methodName);

        /*
         * The loop is necessary because some entities returned may not be visible to the calling user.
         * Once they are filtered out, more entities need to be retrieved to fill the gaps.
         */
        B            bean = null;
        Set<String>  duplicateEntities = new HashSet<>();
        List<EntityDetail> visibleEntities = new ArrayList<>();
        String       entityParameterName = "Entity from search of value " + name;

        if (retrievedEntities != null)
        {
            for (EntityDetail entity : retrievedEntities)
            {
                if (entity != null)
                {
                    try
                    {
                        validateEntityAndAnchorForRead(userId,
                                                       resultTypeName,
                                                       entity,
                                                       entityParameterName,
                                                       true,
                                                       false,
                                                       forLineage,
                                                       forDuplicateProcessing,
                                                       effectiveTime,
                                                       methodName);

                        /*
                         * Valid entity to return since no exception occurred.  Only an entity that is visible
                         * counts as a duplicate: one whose anchor has gone is hidden from every search, and it
                         * must not turn a lookup of the one remaining visible element into a failure.
                         */
                        duplicateEntities.add(entity.getGUID());
                        visibleEntities.add(entity);

                        if (bean == null)
                        {
                            bean = converter.getNewBean(beanClass, entity, methodName);
                        }
                    }
                    catch (InvalidParameterException | PropertyServerException | UserNotAuthorizedException invisibleEntity)
                    {
                        /*
                         * Skipping entity
                         */
                    }
                }
            }
        }

        if (bean == null)
        {
            return null;
        }
        else if (duplicateEntities.size() == 1)
        {
            return bean;
        }

        /*
         * Leave a marker for the steward that these entities have been detected as duplicates.
         */
        this.markDetectedDuplicates(userId, visibleEntities, resultTypeName, name, namePropertyName, methodName);

        throw new PropertyServerException(GenericHandlersErrorCode.MULTIPLE_ENTITIES_FOUND.getMessageDefinition(resultTypeName,
                                                                                                                name,
                                                                                                                duplicateEntities.toString(),
                                                                                                                methodName,
                                                                                                                namePropertyName,
                                                                                                                serverName),
                                          this.getClass().getName(),
                                          methodName);
    }


    /**
     * Retrieve the version history for an entity.
     *
     * @param userId calling user
     * @param guid unique identifier of object to update
     * @param guidParameterName name of parameter supplying the GUID
     * @param fromTime starting time
     * @param toTime ending time
     * @param entityTypeName unique name of the entity's type
     * @param startingFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param sequencingOrder order of the results
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return list of beans
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem removing the properties from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<B> getBeanHistory(String                 userId,
                                  String                 guid,
                                  String                 guidParameterName,
                                  String                 entityTypeName,
                                  Date                   fromTime,
                                  Date                   toTime,
                                  int                    startingFrom,
                                  int                    pageSize,
                                  HistorySequencingOrder sequencingOrder,
                                  boolean                forLineage,
                                  boolean                forDuplicateProcessing,
                                  Date                   effectiveTime,
                                  String                 methodName) throws InvalidParameterException,
                                                                            PropertyServerException,
                                                                            UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(guid, guidParameterName, methodName);

        this.validateHistoryRead(userId, guid, guidParameterName, entityTypeName, true, forLineage, forDuplicateProcessing, effectiveTime, methodName);

        List<EntityDetail> entities = repositoryHandler.getEntityDetailHistory(userId,
                                                                               guid,
                                                                               fromTime,
                                                                               toTime,
                                                                               startingFrom,
                                                                               pageSize,
                                                                               sequencingOrder,
                                                                               methodName);

        if (entities != null)
        {
            List<B> results = new ArrayList<>();

            for (EntityDetail entity : entities)
            {
                results.add(converter.getNewBean(beanClass, entity, methodName));
            }

            if (! results.isEmpty())
            {
                return results;
            }
        }

        return null;
    }


    /**
     * Retrieve the version history for an entity's classification.
     *
     * @param userId calling user
     * @param guid unique identifier of object to update
     * @param guidParameterName name of parameter supplying the GUID
     * @param fromTime starting time
     * @param toTime ending time
     * @param entityTypeName unique name of the entity's type
     * @param classificationName name of the desired classification
     * @param startingFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param sequencingOrder order of the results
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return list of beans
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem removing the properties from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<AttachedClassification> getClassificationHistory(String                 userId,
                                                                 String                 guid,
                                                                 String                 guidParameterName,
                                                                 String                 entityTypeName,
                                                                 String                 classificationName,
                                                                 Date                   fromTime,
                                                                 Date                   toTime,
                                                                 int                    startingFrom,
                                                                 int                    pageSize,
                                                                 HistorySequencingOrder sequencingOrder,
                                                                 boolean                forLineage,
                                                                 boolean                forDuplicateProcessing,
                                                                 Date                   effectiveTime,
                                                                 String                 methodName) throws InvalidParameterException,
                                                                                                           PropertyServerException,
                                                                                                           UserNotAuthorizedException
    {
        final String classificationParameterName = "classificationName";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(guid, guidParameterName, methodName);
        invalidParameterHandler.validateName(classificationName, classificationParameterName, methodName);

        this.validateHistoryRead(userId, guid, guidParameterName, entityTypeName, true, forLineage, forDuplicateProcessing, effectiveTime, methodName);

        return converter.getAttachedClassifications(repositoryHandler.getClassificationHistory(userId,
                                                                                               guid,
                                                                                               classificationName,
                                                                                               fromTime,
                                                                                               toTime,
                                                                                               startingFrom,
                                                                                               pageSize,
                                                                                               sequencingOrder,
                                                                                               methodName));
    }


    /**
     * Return the bean that matches the requested value.
     *
     * @param userId identifier of calling user
     * @param value  value to search
     * @param valueParameterName parameter providing value
     * @param resultTypeGUID unique identifier of the type that the results should match with
     * @param resultTypeName unique value of the type that the results should match with
     * @param specificMatchPropertyNames list of property value to look in - if null or empty list then all string properties are checked.
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage             the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return matching bean.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the bean definition.
     */
    public  B getBeanByValue(String               userId,
                             String               value,
                             String               valueParameterName,
                             String               resultTypeGUID,
                             String               resultTypeName,
                             List<String>         specificMatchPropertyNames,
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
        List<EntityDetail> results = this.getEntitiesByValue(userId,
                                                             value,
                                                             valueParameterName,
                                                             resultTypeGUID,
                                                             resultTypeName,
                                                             specificMatchPropertyNames,
                                                             false,
                                                             false,
                                                             null,
                                                             null,
                                                             limitResultsByStatus,
                                                             asOfTime,
                                                             sequencingOrder,
                                                             sequencingPropertyName,
                                                             forLineage,
                                                             forDuplicateProcessing,
                                                             0,
                                                             invalidParameterHandler.getMaxPagingSize(),
                                                             effectiveTime,
                                                             methodName);


        if ((results == null) || (results.isEmpty()))
        {
            return null;
        }
        else if (results.size() == 1)
        {
            return converter.getNewBean(beanClass, results.get(0), methodName);
        }
        else
        {
            errorHandler.handleAmbiguousEntityName(value,
                                                   valueParameterName,
                                                   resultTypeName,
                                                   results,
                                                   methodName);
        }

        return null;
    }



    /**
     * Return the list of beans matching the supplied searchString.
     *
     * @param userId the searchString of the calling user.
     * @param searchString searchString of endpoint.  This may include wild card characters.
     * @param searchStringParameterName name of parameter providing search string
     * @param resultTypeGUID unique identifier of the type that the results should match with
     * @param resultTypeName unique value of the type that the results should match with
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forDuplicateProcessing this request os for duplicate processing so do not deduplicate
     * @param forLineage this request is for lineage so ignore Memento classifications
     * @param startFrom  index of the list to start from (0 for start)
     * @param pageSize   maximum number of elements to return.
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of beans
     * @throws InvalidParameterException the userId is null or invalid.
     * @throws PropertyServerException a problem retrieving information from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<B> findBeans(String               userId,
                             String               searchString,
                             String               searchStringParameterName,
                             String               resultTypeGUID,
                             String               resultTypeName,
                             List<InstanceStatus> limitResultsByStatus,
                             Date                 asOfTime,
                             SequencingOrder      sequencingOrder,
                             String               sequencingPropertyName,
                             boolean              forLineage,
                             boolean              forDuplicateProcessing,
                             int                  startFrom,
                             int                  pageSize,
                             Date                 effectiveTime,
                             String               methodName) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        return this.getBeansByValue(userId,
                                    searchString,
                                    searchStringParameterName,
                                    resultTypeGUID,
                                    resultTypeName,
                                    null,
                                    false,
                                    null,
                                    null,
                                    limitResultsByStatus,
                                    asOfTime,
                                    sequencingOrder,
                                    sequencingPropertyName,
                                    forLineage,
                                    forDuplicateProcessing,
                                    startFrom,
                                    pageSize,
                                    effectiveTime,
                                    methodName);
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
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all status values.
     * @param searchClassifications Optional list of classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the retrieved element is for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param startingFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<B> findBeans(String                userId,
                             String                metadataElementTypeName,
                             List<String>          metadataElementSubtypeName,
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
                             String                methodName) throws InvalidParameterException,
                                                                      UserNotAuthorizedException,
                                                                      PropertyServerException
    {
        return this.findBeans(userId,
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
                              startingFrom,
                              pageSize,
                              effectiveTime,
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
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all status values.
     * @param searchClassifications Optional list of classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the retrieved element is for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param startingFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return a list of elements matching the supplied criteria; null means no more matching elements in the metadata
     *         store.  An empty list means every element retrieved for this page was filtered out (for example, a Memento
     *         when forLineage is false) and the caller should request the next page.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<B> findBeans(String                userId,
                             String                metadataElementTypeName,
                             List<String>          metadataElementSubtypeName,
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
                             String                methodName) throws InvalidParameterException,
                                                                      UserNotAuthorizedException,
                                                                      PropertyServerException
    {
        List<EntityDetail> entities = this.findEntities(userId,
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
                                                        startingFrom,
                                                        pageSize,
                                                        effectiveTime,
                                                        methodName);

        if (entities != null)
        {
            List<B> results = new ArrayList<>();

            for (EntityDetail entity : entities)
            {
                if (entity != null)
                {
                    results.add(converter.getNewBean(beanClass, entity, methodName));
                }
            }

            /*
             * An empty list is returned when the repository returned elements for this page but they were all
             * filtered out.  Null is reserved for "no more elements" so that callers paging through the results
             * do not stop early.
             */
            return results;
        }

        return null;
    }



    /**
     * Return a list of metadata elements that match the supplied criteria.  The results can be returned over many pages.
     *
     * @param userId caller's userId
     * @param metadataElementTypeName type of interest (null means any element type)
     * @param metadataElementSubtypeNames optional list of the subtypes of the metadataElementTypeName to
     *                           include in the search results. Null means all subtypes.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all status values.
     * @param searchClassifications Optional list of classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the retrieved element is for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param startingFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<EntityDetail> findEntities(String                userId,
                                           String                metadataElementTypeName,
                                           List<String>          metadataElementSubtypeNames,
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
                                           String                methodName) throws InvalidParameterException,
                                                                                    UserNotAuthorizedException,
                                                                                    PropertyServerException
    {
        return this.findEntities(userId,
                                 metadataElementTypeName,
                                 metadataElementSubtypeNames,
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
     * Return a list of metadata elements that match the supplied criteria.  The results can be returned over many pages.
     *
     * @param userId caller's userId
     * @param metadataElementTypeName type of interest (null means any element type)
     * @param metadataElementSubtypeNames optional list of the subtypes of the metadataElementTypeName to
     *                           include in (or, if skipSubtypes is true, exclude from) the search results. Null means all subtypes.
     * @param skipSubtypes if true, metadataElementSubtypeNames is treated as the list of subtypes to exclude from the
     *                      search results rather than the only subtypes to include.  Ignored if metadataElementSubtypeNames is null.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all status values.
     * @param searchClassifications Optional list of classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingProperty String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the retrieved element is for lineage processing so include archived elements
     * @param forDuplicateProcessing the retrieved element is for duplicate processing so do not combine results from known duplicates.
     * @param startingFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return a list of elements matching the supplied criteria; null means no matching elements in the metadata store.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<EntityDetail> findEntities(String                userId,
                                           String                metadataElementTypeName,
                                           List<String>          metadataElementSubtypeNames,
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
                                           String                methodName) throws InvalidParameterException,
                                                                                    UserNotAuthorizedException,
                                                                                    PropertyServerException
    {
        invalidParameterHandler.validateUserId(userId, methodName);

        int queryPageSize = invalidParameterHandler.validatePaging(startingFrom, pageSize, methodName);

        String typeName = OpenMetadataType.OPEN_METADATA_ROOT.typeName;

        if (metadataElementTypeName != null)
        {
            typeName = metadataElementTypeName;
        }

        String typeGUID = invalidParameterHandler.validateTypeName(typeName,
                                                                   OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                   serviceName,
                                                                   methodName,
                                                                   repositoryHelper);

        List<String> subTypeGUIDs = null;

        if (metadataElementSubtypeNames != null)
        {
            subTypeGUIDs = new ArrayList<>();

            for (String subTypeName : metadataElementSubtypeNames)
            {
                if (subTypeName != null)
                {
                    String subTypeGUID = invalidParameterHandler.validateTypeName(subTypeName,
                                                                                  typeName,
                                                                                  serviceName,
                                                                                  methodName,
                                                                                  repositoryHelper);

                    if (subTypeGUID != null)
                    {
                        subTypeGUIDs.add(subTypeGUID);
                    }
                }
            }
        }

        if ((searchClassifications != null) && (searchClassifications.getConditions() != null))
        {
            for (ClassificationCondition classificationCondition : searchClassifications.getConditions())
            {
                if (classificationCondition != null)
                {
                    invalidParameterHandler.validateTypeDefName(classificationCondition.getName(),
                                                                null,
                                                                serviceName,
                                                                methodName,
                                                                repositoryHelper);

                }
            }
        }

        /*
         * Where the security connector can say which zones the user may read, the elements in no readable zone
         * are left out by the query itself.  Each element returned is still checked below.
         */
        List<EntityDetail> retrievedEntities = repositoryHandler.findEntities(userId,
                                                                              typeGUID,
                                                                              subTypeGUIDs,
                                                                              skipSubtypes,
                                                                              searchProperties,
                                                                              limitResultsByStatus,
                                                                              super.addReadableZonesFilter(userId, searchClassifications, methodName),
                                                                              asOfTime,
                                                                              sequencingProperty,
                                                                              sequencingOrder,
                                                                              forLineage,
                                                                              forDuplicateProcessing,
                                                                              startingFrom,
                                                                              queryPageSize,
                                                                              effectiveTime,
                                                                              methodName);

        return this.getValidatedEntities(userId,
                                         retrievedEntities,
                                         null,
                                         forLineage,
                                         forDuplicateProcessing,
                                         effectiveTime,
                                         methodName);
    }


    /**
     * Return a count of the entities of the requested type that match the supplied criteria.  This has the same
     * search semantics as findEntities(), but returns the number of matching entities rather than the entities
     * themselves.
     *
     * @param userId the calling user
     * @param metadataElementTypeName type of interest (null means any type)
     * @param metadataElementSubtypeNames optional list of the subtypes of the metadataElementTypeName to
     *                           include in the search results. Null means all subtypes.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all status values.
     * @param searchClassifications Optional list of classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param forLineage not used - accepted for call-site parity with findEntities().
     * @param forDuplicateProcessing not used - accepted for call-site parity with findEntities().
     * @param effectiveTime not used - accepted for call-site parity with findEntities().
     * @param methodName calling method
     *
     * @return the number of elements matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public long countEntities(String                userId,
                              String                metadataElementTypeName,
                              List<String>          metadataElementSubtypeNames,
                              SearchProperties      searchProperties,
                              List<InstanceStatus>  limitResultsByStatus,
                              SearchClassifications searchClassifications,
                              Date                  asOfTime,
                              boolean               forLineage,
                              boolean               forDuplicateProcessing,
                              Date                  effectiveTime,
                              String                methodName) throws InvalidParameterException,
                                                                       UserNotAuthorizedException,
                                                                       PropertyServerException
    {
        return this.countEntities(userId,
                                  metadataElementTypeName,
                                  metadataElementSubtypeNames,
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
     * Return a count of the entities of the requested type that match the supplied criteria.  This has the same
     * search semantics as findEntities(), but returns the number of matching entities rather than the entities
     * themselves.
     *
     * @param userId the calling user
     * @param metadataElementTypeName type of interest (null means any type)
     * @param metadataElementSubtypeNames optional list of the subtypes of the metadataElementTypeName to
     *                           include in (or, if skipSubtypes is true, exclude from) the search results. Null means all subtypes.
     * @param skipSubtypes if true, metadataElementSubtypeNames is treated as the list of subtypes to exclude from the
     *                      search results rather than the only subtypes to include.  Ignored if metadataElementSubtypeNames is null.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (eg ACTIVE) to restrict the results to.  Null means all status values.
     * @param searchClassifications Optional list of classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param forLineage not used - accepted for call-site parity with findEntities().
     * @param forDuplicateProcessing not used - accepted for call-site parity with findEntities().
     * @param effectiveTime not used - accepted for call-site parity with findEntities().
     * @param methodName calling method
     *
     * @return the number of elements matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public long countEntities(String                userId,
                              String                metadataElementTypeName,
                              List<String>          metadataElementSubtypeNames,
                              boolean               skipSubtypes,
                              SearchProperties      searchProperties,
                              List<InstanceStatus>  limitResultsByStatus,
                              SearchClassifications searchClassifications,
                              Date                  asOfTime,
                              boolean               forLineage,
                              boolean               forDuplicateProcessing,
                              Date                  effectiveTime,
                              String                methodName) throws InvalidParameterException,
                                                                       UserNotAuthorizedException,
                                                                       PropertyServerException
    {
        return this.countEntities(userId,
                                  metadataElementTypeName,
                                  metadataElementSubtypeNames,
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
     * Return a count of the entities of the requested type that match the supplied criteria.
     * <br><br>
     * pushDown chooses between two ways of answering, which do not always agree - see
     * {@link #countAttachmentLinks} for the same choice on relationships, and the note on
     * {@link #findEntities} for what the difference consists of.
     *
     * @param userId the calling user
     * @param metadataElementTypeName type of interest (null means any type)
     * @param metadataElementSubtypeNames optional list of the subtypes of the metadataElementTypeName to
     *                           include in (or, if skipSubtypes is true, exclude from) the search results.
     * @param skipSubtypes if true, metadataElementSubtypeNames is treated as the list of subtypes to exclude
     *                     rather than the only subtypes to include.
     * @param searchProperties Optional list of entity property conditions to match.
     * @param limitResultsByStatus By default, entities in all statuses (other than DELETE) are returned.
     * @param searchClassifications Optional list of classifications to match.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param forLineage the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for
     * @param pushDown true to count in the repository, false to count what a retrieval would actually return
     * @param methodName calling method
     *
     * @return the number of elements matching the supplied criteria.
     * @throws InvalidParameterException one of the search parameters is invalid
     * @throws UserNotAuthorizedException the governance action service is not able to access the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public long countEntities(String                userId,
                              String                metadataElementTypeName,
                              List<String>          metadataElementSubtypeNames,
                              boolean               skipSubtypes,
                              SearchProperties      searchProperties,
                              List<InstanceStatus>  limitResultsByStatus,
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
        invalidParameterHandler.validateUserId(userId, methodName);

        if (! pushDown)
        {
            /*
             * Count what findEntities() would actually hand back, by paging through it.  This costs a read of
             * every matching entity, which is what the repository count exists to avoid - but it is the only
             * way to return a number that agrees with the list.
             */
            long count     = 0;
            int  startFrom = 0;
            int  pageSize  = invalidParameterHandler.getMaxPagingSize();

            while (true)
            {
                List<EntityDetail> page = this.findEntities(userId,
                                                             metadataElementTypeName,
                                                             metadataElementSubtypeNames,
                                                             skipSubtypes,
                                                             searchProperties,
                                                             limitResultsByStatus,
                                                             searchClassifications,
                                                             asOfTime,
                                                             null,
                                                             SequencingOrder.GUID,
                                                             forLineage,
                                                             forDuplicateProcessing,
                                                             startFrom,
                                                             pageSize,
                                                             effectiveTime,
                                                             methodName);

                if (page == null)
                {
                    /*
                     * Null ends the traversal.  An empty list does not - it means this batch was entirely
                     * removed by the visibility check, and the next one may still hold something.
                     */
                    break;
                }

                count     += page.size();
                startFrom += pageSize;
            }

            return count;
        }

        String typeName = OpenMetadataType.OPEN_METADATA_ROOT.typeName;

        if (metadataElementTypeName != null)
        {
            typeName = metadataElementTypeName;
        }

        String typeGUID = invalidParameterHandler.validateTypeName(typeName,
                                                                   OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                   serviceName,
                                                                   methodName,
                                                                   repositoryHelper);

        List<String> subTypeGUIDs = null;

        if (metadataElementSubtypeNames != null)
        {
            subTypeGUIDs = new ArrayList<>();

            for (String subTypeName : metadataElementSubtypeNames)
            {
                if (subTypeName != null)
                {
                    String subTypeGUID = invalidParameterHandler.validateTypeName(subTypeName,
                                                                                  typeName,
                                                                                  serviceName,
                                                                                  methodName,
                                                                                  repositoryHelper);

                    if (subTypeGUID != null)
                    {
                        subTypeGUIDs.add(subTypeGUID);
                    }
                }
            }
        }

        if ((searchClassifications != null) && (searchClassifications.getConditions() != null))
        {
            for (ClassificationCondition classificationCondition : searchClassifications.getConditions())
            {
                if (classificationCondition != null)
                {
                    invalidParameterHandler.validateTypeDefName(classificationCondition.getName(),
                                                                null,
                                                                serviceName,
                                                                methodName,
                                                                repositoryHelper);

                }
            }
        }

        /*
         * The count leaves out the elements in no zone the user may read, where the security connector can list
         * those zones.
         */
        return repositoryHandler.countEntities(userId,
                                               typeGUID,
                                               subTypeGUIDs,
                                               skipSubtypes,
                                               searchProperties,
                                               limitResultsByStatus,
                                               super.addReadableZonesFilter(userId, searchClassifications, methodName),
                                               asOfTime,
                                               null,
                                               null,
                                               forLineage,
                                               forDuplicateProcessing,
                                               effectiveTime,
                                               methodName);
    }


    /**
     * Return the list of beans of the requested type that match the supplied value.
     *
     * @param userId the calling user
     * @param value value to search
     * @param valueParameterName parameter providing value
     * @param resultTypeGUID unique identifier of the type that the results should match with
     * @param resultTypeName unique value of the type that the results should match with
     * @param specificMatchPropertyNames list of property value to look in - if null or empty list then all string properties are checked.
     * @param exactValueMatch indicates whether the value must match the whole property value in a matching result, or whether it is a
     *                         partial match
     * @param requiredClassificationName  String the name of the classification that must be on the entity.
     * @param omittedClassificationName   String the name of a classification that must not be on the entity.
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param startFrom  index of the list to start from (0 for start)
     * @param pageSize   maximum number of elements to return
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of beans
     * @throws InvalidParameterException the userId is null or invalid.
     * @throws PropertyServerException a problem retrieving information from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<B> getBeansByValue(String               userId,
                                   String               value,
                                   String               valueParameterName,
                                   String               resultTypeGUID,
                                   String               resultTypeName,
                                   List<String>         specificMatchPropertyNames,
                                   boolean              exactValueMatch,
                                   String               requiredClassificationName,
                                   String               omittedClassificationName,
                                   List<InstanceStatus> limitResultsByStatus,
                                   Date                 asOfTime,
                                   SequencingOrder      sequencingOrder,
                                   String               sequencingPropertyName,
                                   boolean              forLineage,
                                   boolean              forDuplicateProcessing,
                                   int                  startFrom,
                                   int                  pageSize,
                                   Date                 effectiveTime,
                                   String               methodName) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        List<EntityDetail> entities = getEntitiesByValue(userId,
                                                         value,
                                                         valueParameterName,
                                                         resultTypeGUID,
                                                         resultTypeName,
                                                         specificMatchPropertyNames,
                                                         exactValueMatch,
                                                         false,
                                                         requiredClassificationName,
                                                         omittedClassificationName,
                                                         limitResultsByStatus,
                                                         asOfTime,
                                                         sequencingOrder,
                                                         sequencingPropertyName,
                                                         forLineage,
                                                         forDuplicateProcessing,
                                                         startFrom,
                                                         pageSize,
                                                         effectiveTime,
                                                         methodName);


        if (entities != null)
        {
            List<B> results = new ArrayList<>();

            for (EntityDetail entity : entities)
            {
                if (entity != null)
                {
                    B bean = converter.getNewBean(beanClass, entity, methodName);

                    results.add(bean);
                }
            }

            return  results;
        }

        return null;
    }


    /**
     * Return the list of entities of the requested type.
     *
     * @param userId the name of the calling user
     * @param resultTypeGUID unique identifier of the type that the results should match with
     * @param resultTypeName unique name of the type that the results should match with
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param startFrom  index of the list to start from (0 for start)
     * @param pageSize   maximum number of elements to return
     * @param forLineage the query is to support lineage retrieval
     * @param forDuplicateProcessing the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of entities
     * @throws InvalidParameterException the userId is null or invalid.
     * @throws PropertyServerException a problem retrieving information from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<EntityDetail> getEntitiesByType(String               userId,
                                                String               resultTypeGUID,
                                                String               resultTypeName,
                                                List<InstanceStatus> limitResultsByStatus,
                                                Date                 asOfTime,
                                                SequencingOrder      sequencingOrder,
                                                String               sequencingPropertyName,
                                                boolean              forLineage,
                                                boolean              forDuplicateProcessing,
                                                int                  startFrom,
                                                int                  pageSize,
                                                Date                 effectiveTime,
                                                String               methodName) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);

        int queryPageSize = invalidParameterHandler.validatePaging(startFrom, pageSize, methodName);

        List<EntityDetail> retrievedEntities = repositoryHandler.getEntitiesForType(userId,
                                                                                    resultTypeGUID,
                                                                                    resultTypeName,
                                                                                    limitResultsByStatus,
                                                                                    null,
                                                                                    asOfTime,
                                                                                    sequencingOrder,
                                                                                    sequencingPropertyName,
                                                                                    forLineage,
                                                                                    forDuplicateProcessing,
                                                                                    startFrom,
                                                                                    queryPageSize,
                                                                                    effectiveTime,
                                                                                    methodName);

        return this.validateEntitiesAndAnchorsForRead(userId,
                                                      retrievedEntities,
                                                      forLineage,
                                                      forDuplicateProcessing,
                                                      effectiveTime,
                                                      methodName);
    }


    /**
     * Return the list of entities matching the supplied searchString.
     *
     * @param userId the searchString of the calling user.
     * @param searchString searchString of endpoint.  This may include wild card characters.
     * @param searchStringParameterName name of parameter providing search string
     * @param resultTypeGUID unique identifier of the type that the results should match with
     * @param resultTypeName unique value of the type that the results should match with
     * @param requiredClassificationName  String the name of the classification that must be on the entity.
     * @param omittedClassificationName   String the name of a classification that must not be on the entity.
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param startFrom  index of the list to start from (0 for start)
     * @param pageSize   maximum number of elements to return.
     * @param forLineage return elements marked with the Memento classification?
     * @param forDuplicateProcessing do not merge elements marked as duplicates?
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of entities
     * @throws InvalidParameterException the userId is null or invalid.
     * @throws PropertyServerException a problem retrieving information from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<EntityDetail> findEntities(String               userId,
                                           String               searchString,
                                           String               searchStringParameterName,
                                           String               resultTypeGUID,
                                           String               resultTypeName,
                                           String               requiredClassificationName,
                                           String               omittedClassificationName,
                                           int                  startFrom,
                                           int                  pageSize,
                                           List<InstanceStatus> limitResultsByStatus,
                                           Date                 asOfTime,
                                           SequencingOrder      sequencingOrder,
                                           String               sequencingPropertyName,
                                           boolean              forLineage,
                                           boolean              forDuplicateProcessing,
                                           Date                 effectiveTime,
                                           String               methodName) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        invalidParameterHandler.validateSearchString(searchString, searchStringParameterName, methodName);

        return this.getEntitiesByValue(userId,
                                       searchString,
                                       searchStringParameterName,
                                       resultTypeGUID,
                                       resultTypeName,
                                       null,
                                       false,
                                       false,
                                       requiredClassificationName,
                                       omittedClassificationName,
                                       limitResultsByStatus,
                                       asOfTime,
                                       sequencingOrder,
                                       sequencingPropertyName,
                                       forLineage,
                                       forDuplicateProcessing,
                                       startFrom,
                                       pageSize,
                                       effectiveTime,
                                       methodName);
    }



    /**
     * Return the list of entities of the requested type that match the supplied value.
     *
     * @param userId the calling user
     * @param value value to search
     * @param valueParameterName parameter providing value
     * @param resultTypeGUID unique identifier of the type that the results should match with
     * @param resultTypeName unique value of the type that the results should match with
     * @param specificMatchPropertyNames list of property value to look in - if null or empty list then all string properties are checked.
     * @param exactValueMatch indicates whether the value must match the whole property value in a matching result, or whether it is a
     *                         partial match
     * @param caseInsensitive set to true to have a case-insensitive exact match regular expression
     * @param requiredClassificationName  String the name of the classification that must be on the attached entity
     * @param omittedClassificationName   String the name of a classification that must not be on the attached entity
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param startFrom  index of the list to start from (0 for start)
     * @param pageSize   maximum number of elements to return
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of entities
     * @throws InvalidParameterException the userId is null or invalid.
     * @throws PropertyServerException a problem retrieving information from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<EntityDetail> getEntitiesByValue(String               userId,
                                                 String               value,
                                                 String               valueParameterName,
                                                 String               resultTypeGUID,
                                                 String               resultTypeName,
                                                 List<String>         specificMatchPropertyNames,
                                                 boolean              exactValueMatch,
                                                 boolean              caseInsensitive,
                                                 String               requiredClassificationName,
                                                 String               omittedClassificationName,
                                                 List<InstanceStatus> limitResultsByStatus,
                                                 Date                 asOfTime,
                                                 SequencingOrder      sequencingOrder,
                                                 String               sequencingPropertyName,
                                                 boolean              forLineage,
                                                 boolean              forDuplicateProcessing,
                                                 int                  startFrom,
                                                 int                  pageSize,
                                                 Date                 effectiveTime,
                                                 String               methodName) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(value, valueParameterName, methodName);

        int queryPageSize = invalidParameterHandler.validatePaging(startFrom, pageSize, methodName);

        List<String> limitResultsByClassifications = null;

        if (requiredClassificationName != null)
        {
            limitResultsByClassifications = new ArrayList<>();

            limitResultsByClassifications.add(requiredClassificationName);
        }

        List<EntityDetail> retrievedEntities;

        if ((specificMatchPropertyNames == null) || (specificMatchPropertyNames.isEmpty()))
        {
            retrievedEntities = repositoryHandler.getEntitiesByValue(userId,
                                                                     value,
                                                                     exactValueMatch,
                                                                     exactValueMatch,
                                                                     caseInsensitive,
                                                                     resultTypeGUID,
                                                                     limitResultsByStatus,
                                                                     limitResultsByClassifications,
                                                                     asOfTime,
                                                                     sequencingOrder,
                                                                     sequencingPropertyName,
                                                                     forLineage,
                                                                     forDuplicateProcessing,
                                                                     startFrom,
                                                                     queryPageSize,
                                                                     effectiveTime,
                                                                     methodName);
        }
        else
        {
            retrievedEntities = repositoryHandler.getEntitiesByName(userId,
                                                                    this.getSearchInstanceProperties(value, specificMatchPropertyNames, methodName),
                                                                    resultTypeGUID,
                                                                    limitResultsByStatus,
                                                                    limitResultsByClassifications,
                                                                    asOfTime,
                                                                    sequencingOrder,
                                                                    sequencingPropertyName,
                                                                    forLineage,
                                                                    forDuplicateProcessing,
                                                                    startFrom,
                                                                    queryPageSize,
                                                                    effectiveTime,
                                                                    methodName);
        }

        return getValidatedEntities(userId,
                                    retrievedEntities,
                                    omittedClassificationName,
                                    forLineage,
                                    forDuplicateProcessing,
                                    effectiveTime,
                                    methodName);
    }


    /**
     * Return the list of entities of the requested type that match the supplied value.
     *
     * @param userId the calling user
     * @param retrievedEntities entities from the repository
     * @param omittedClassificationName   String the name of a classification that must not be on the attached entity
     * @param forLineage                   boolean indicating whether the entity is being retrieved for a lineage request or not
     * @param forDuplicateProcessing       the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of beans
     * @throws InvalidParameterException bad starting entity
     * @throws PropertyServerException a problem retrieving information from the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<EntityDetail> getValidatedEntities(String             userId,
                                                   List<EntityDetail> retrievedEntities,
                                                   String             omittedClassificationName,
                                                   boolean            forLineage,
                                                   boolean            forDuplicateProcessing,
                                                   Date               effectiveTime,
                                                   String             methodName) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        List<EntityDetail> validatedEntities = this.validateEntitiesAndAnchorsForRead(userId,
                                                                                      retrievedEntities,
                                                                                      forLineage,
                                                                                      forDuplicateProcessing,
                                                                                      effectiveTime,
                                                                                      methodName);
        if (validatedEntities != null)
        {
            /*
             * The loop is necessary because some entities returned may not be visible to the calling user.
             */
            List<EntityDetail> results = new ArrayList<>();

            for (EntityDetail entity : validatedEntities)
            {
                if (entity != null)
                {
                    boolean beanValid = true;

                    if (omittedClassificationName != null)
                    {
                        try
                        {
                            if (repositoryHelper.getClassificationFromEntity(serviceName, entity, omittedClassificationName, methodName) != null)
                            {
                                beanValid = false;
                            }
                        }
                        catch (ClassificationErrorException error)
                        {
                            // ok - don't care
                        }
                    }

                    if (beanValid)
                    {
                        results.add(entity);
                    }
                }
            }

            return results;
        }

        return null;
    }


    /**
     * Return the entity that matches the requested value.
     *
     * @param userId identifier of calling user
     * @param value  value to search
     * @param valueParameterName parameter providing value
     * @param resultTypeGUID unique identifier of the type that the results should match with
     * @param resultTypeName unique value of the type that the results should match with
     * @param specificMatchPropertyNames list of property value to look in - if null or empty list then all string properties are checked.
     * @param limitResultsByStatus By default, relationships in all statuses (other than DELETE) are returned.  However, it is possible
     *                             to specify a list of statuses (for example ACTIVE) to restrict the results to.  Null means all status values.
     * @param asOfTime Requests a historical query of the entity.  Null means return the present values.
     * @param sequencingPropertyName String name of the property that is to be used to sequence the results.
     *                           Null means do not sequence on a property name (see SequencingOrder).
     * @param sequencingOrder Enum defining how the results should be ordered.
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing       the query is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return requested entity
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the entity.
     */
    public  EntityDetail getEntityByValue(String               userId,
                                          String               value,
                                          String               valueParameterName,
                                          String               resultTypeGUID,
                                          String               resultTypeName,
                                          List<String>         specificMatchPropertyNames,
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
        List<EntityDetail> results = this.getEntitiesByValue(userId,
                                                             value,
                                                             valueParameterName,
                                                             resultTypeGUID,
                                                             resultTypeName,
                                                             specificMatchPropertyNames,
                                                             true,
                                                             false,
                                                             null,
                                                             null,
                                                             limitResultsByStatus,
                                                             asOfTime,
                                                             sequencingOrder,
                                                             sequencingPropertyName,
                                                             forLineage,
                                                             forDuplicateProcessing,
                                                             0,
                                                             invalidParameterHandler.getMaxPagingSize(),
                                                             effectiveTime,
                                                             methodName);


        if (results != null)
        {
            if (results.size() == 1)
            {
                return results.get(0);
            }
            else if (results.size() > 1)
            {
                errorHandler.handleAmbiguousEntityName(value,
                                                       valueParameterName,
                                                       resultTypeName,
                                                       results,
                                                       methodName);
            }
        }

        return null;
    }


    /**
     * Determine if the entities returned from the repository should be converted to beans and returned to caller.
     *
     * @param userId calling user
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @param retrievedEntities entities retrieved from the repository
     * @return list of beans
     * @throws PropertyServerException problem in converter
     */
    public List<B> getValidatedBeans(String             userId,
                                     Date               effectiveTime,
                                     boolean            forLineage,
                                     boolean            forDuplicateProcessing,
                                     String             methodName,
                                     List<EntityDetail> retrievedEntities) throws PropertyServerException
    {
        List<EntityDetail> validatedEntities = this.validateEntitiesAndAnchorsForRead(userId,
                                                                                      retrievedEntities,
                                                                                      forLineage,
                                                                                      forDuplicateProcessing,
                                                                                      effectiveTime,
                                                                                      methodName);

        if (validatedEntities != null)
        {
            List<B> results = new ArrayList<>();

            for (EntityDetail entity : validatedEntities)
            {
                if (entity != null)
                {
                    results.add(converter.getNewBean(beanClass, entity, methodName));
                }
            }

            return results;
        }

        return null;
    }


    /**
     * Creates a relationship between two elements.
     * Both elements must be visible to the user to allow the link.  If the relationship already exists with matching effectivity dates,
     * the properties are updated.
     *
     * @param userId                    userId of the user making the request
     * @param externalSourceGUID        guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName        name of the software capability entity that represented the external source
     * @param startingElementGUID       unique id for the starting element's entity
     * @param startingGUIDParameterName name of the parameter supplying the startingGUID
     * @param startingElementTypeName   type name of the starting element's entity
     * @param attachingElementGUID      unique id of the entity for the element that is being attached
     * @param attachingGUIDParameterName name of the parameter supplying the attachingGUID
     * @param attachingElementTypeName  type name of the attaching element's entity
     * @param forLineage                the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing    the request is for duplicate processing and so must not deduplicate
     * @param attachmentTypeGUID        unique identifier of type of the relationship to create
     * @param attachmentTypeName        unique name of type of the relationship to create
     * @param relationshipProperties    properties to add to the relationship or null if no properties to add
     * @param effectiveFrom             the date when this element is active - null for active now
     * @param effectiveTo               the date when this element becomes inactive - null for active until deleted
     * @param effectiveTime             the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName                calling method
     *
     * @return unique identifier of the new relationship
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem adding the relationship to the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String linkElementToElement(String             userId,
                                       String             externalSourceGUID,
                                       String             externalSourceName,
                                       String             startingElementGUID,
                                       String             startingGUIDParameterName,
                                       String             startingElementTypeName,
                                       String             attachingElementGUID,
                                       String             attachingGUIDParameterName,
                                       String             attachingElementTypeName,
                                       boolean            forLineage,
                                       boolean            forDuplicateProcessing,
                                       String             attachmentTypeGUID,
                                       String             attachmentTypeName,
                                       InstanceProperties relationshipProperties,
                                       Date               effectiveFrom,
                                       Date               effectiveTo,
                                       Date               effectiveTime,
                                       String             methodName) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(startingElementGUID, startingGUIDParameterName, methodName);
        invalidParameterHandler.validateGUID(attachingElementGUID, attachingGUIDParameterName, methodName);

        boolean multiLink = false;
        boolean reversible = false;
        TypeDef typeDef = repositoryHelper.getTypeDefByName(serviceName,
                                                            attachmentTypeName);

        if (typeDef instanceof RelationshipDef relationshipDef)
        {
            multiLink = relationshipDef.getMultiLink();

            if (relationshipDef.getEndDef1().getAttributeName().equals(relationshipDef.getEndDef2().getAttributeName()))
            {
                reversible = true;
            }
        }

        EntityDetail bean1Entity = repositoryHandler.getEntityByGUID(userId,
                                                                     startingElementGUID,
                                                                     startingGUIDParameterName,
                                                                     startingElementTypeName,
                                                                     forLineage,
                                                                     forDuplicateProcessing,
                                                                     effectiveTime,
                                                                     methodName);

        EntityDetail anchor1Entity = this.validateEntityAndAnchorForRead(userId,
                                                                         startingElementTypeName,
                                                                         bean1Entity,
                                                                         startingGUIDParameterName,
                                                                         true,
                                                                         false,
                                                                         false,
                                                                         forLineage,
                                                                         forDuplicateProcessing,
                                                                         effectiveTime,
                                                                         methodName);

        EntityDetail bean2Entity = repositoryHandler.getEntityByGUID(userId,
                                                                     attachingElementGUID,
                                                                     attachingGUIDParameterName,
                                                                     attachingElementTypeName,
                                                                     forLineage,
                                                                     forDuplicateProcessing,
                                                                     effectiveTime,
                                                                     methodName);

        EntityDetail anchor2Entity = this.validateEntityAndAnchorForRead(userId,
                                                                         attachingElementTypeName,
                                                                         bean2Entity,
                                                                         attachingGUIDParameterName,
                                                                         true,
                                                                         false,
                                                                         false,
                                                                         forLineage,
                                                                         forDuplicateProcessing,
                                                                         effectiveTime,
                                                                         methodName);

        /*
         * Check that the user is able to create relationships
         */
        this.validateLinkRequest(userId, bean1Entity, anchor1Entity, bean2Entity, anchor2Entity, attachmentTypeName, methodName);

        /*
         * The calls above validate the existence of the two entities and that they are visible to the user.
         * An exception is thrown if there are any problems.
         * The anchor entities are returned if there are anchor entities associated with a specific end.
         */

        Relationship newRelationship;

        /*
         * If the relationship is a multi-link it is ok to create a new relationship.
         */
        if (multiLink)
        {
            newRelationship = repositoryHandler.createRelationship(userId,
                                                                   attachmentTypeGUID,
                                                                   externalSourceGUID,
                                                                   externalSourceName,
                                                                   bean1Entity.getGUID(),
                                                                   bean2Entity.getGUID(),
                                                                   relationshipProperties,
                                                                   methodName);
        }
        else // uniLink
        {
            /*
             * The next test ensures that only one relationship of this type is created between the 2 elements.
             */
            List<Relationship> existingRelationships = repositoryHandler.getRelationshipsBetweenEntities(userId,
                                                                                                         bean1Entity,
                                                                                                         startingElementTypeName,
                                                                                                         bean2Entity.getGUID(),
                                                                                                         attachmentTypeGUID,
                                                                                                         attachmentTypeName,
                                                                                                         2,
                                                                                                         null,
                                                                                                         null,
                                                                                                         SequencingOrder.CREATION_DATE_RECENT,
                                                                                                         null,
                                                                                                         forLineage,
                                                                                                         forDuplicateProcessing,
                                                                                                         effectiveFrom,
                                                                                                         effectiveTo,
                                                                                                         true,
                                                                                                         methodName);

            if ((existingRelationships == null) && (reversible))
            {
                existingRelationships = repositoryHandler.getRelationshipsBetweenEntities(userId,
                                                                                          bean2Entity,
                                                                                          startingElementTypeName,
                                                                                          bean1Entity.getGUID(),
                                                                                          attachmentTypeGUID,
                                                                                          attachmentTypeName,
                                                                                          1,
                                                                                          null,
                                                                                          null,
                                                                                          SequencingOrder.CREATION_DATE_RECENT,
                                                                                          null,
                                                                                          forLineage,
                                                                                          forDuplicateProcessing,
                                                                                          effectiveFrom,
                                                                                          effectiveTo,
                                                                                          true,
                                                                                          methodName);
            }

            if (existingRelationships != null)
            {
                if (existingRelationships.size() == 1)
                {
                    newRelationship = repositoryHandler.updateRelationshipProperties(userId,
                                                                                     externalSourceGUID,
                                                                                     externalSourceName,
                                                                                     existingRelationships.getFirst(),
                                                                                     relationshipProperties,
                                                                                     methodName);
                }
                else
                {
                    String guids = null;

                    for (Relationship relationship : existingRelationships)
                    {
                        if (relationship != null)
                        {
                            if (guids == null)
                            {
                                guids = "[";
                            }
                            else
                            {
                                guids = ", ";
                            }

                            guids = guids + relationship.getGUID() + " ";
                        }
                    }

                    if (guids == null)
                    {
                        guids = "[]";
                    }
                    else
                    {
                        guids = guids + "]";
                    }

                    throw new InvalidParameterException(GenericHandlersErrorCode.MULTIPLE_RELATIONSHIPS_FOUND.getMessageDefinition(attachmentTypeName,
                                                                                                                                   startingElementTypeName,
                                                                                                                                   bean1Entity.getGUID(),
                                                                                                                                   attachingElementTypeName,
                                                                                                                                   bean2Entity.getGUID(),
                                                                                                                                   guids,
                                                                                                                                   methodName,
                                                                                                                                   serverName),
                                                        this.getClass().getName(),
                                                        methodName,
                                                        attachmentTypeName);
                }
            }
            else
            {
                newRelationship = repositoryHandler.createRelationship(userId,
                                                                       attachmentTypeGUID,
                                                                       externalSourceGUID,
                                                                       externalSourceName,
                                                                       bean1Entity.getGUID(),
                                                                       bean2Entity.getGUID(),
                                                                       relationshipProperties,
                                                                       methodName);
            }
        }

        if (newRelationship != null)
        {
            /*
             * Linking an element to an anchor element (or to one of its attachments) changes the anchor element's
             * attachments.  Each affected anchor element is reported once.
             */
            this.logAttachmentActivity(userId, bean2Entity.getType().getTypeDefName(), bean2Entity.getGUID(), anchor1Entity, false, methodName);

            if ((anchor2Entity != null) && ((anchor1Entity == null) || (! anchor1Entity.getGUID().equals(anchor2Entity.getGUID()))))
            {
                this.logAttachmentActivity(userId, bean1Entity.getType().getTypeDefName(), bean1Entity.getGUID(), anchor2Entity, false, methodName);
            }

            return newRelationship.getGUID();
        }

        return null;
    }


    /**
     * Creates a relationship between two elements.
     * Both elements must be visible to the user to allow the link. No check is done for the relationship existence before creating it.
     *
     * @param userId                    userId of the user making the request
     * @param externalSourceGUID        guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName        name of the software capability entity that represented the external source
     * @param startingElementGUID       unique id for the starting element's entity
     * @param startingGUIDParameterName name of the parameter supplying the startingGUID
     * @param attachingElementGUID      unique id of the entity for the element that is being attached
     * @param attachingGUIDParameterName name of the parameter supplying the attachingGUID
     * @param attachmentTypeGUID        unique identifier of type of the relationship to create
     * @param relationshipProperties    properties to add to the relationship or null if no properties to add
     * @param methodName                calling method
     *
     * @return unique identifier of the new relationship
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem adding the relationship to the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String uncheckedLinkElementToElement(String             userId,
                                                String             externalSourceGUID,
                                                String             externalSourceName,
                                                String             startingElementGUID,
                                                String             startingGUIDParameterName,
                                                String             attachingElementGUID,
                                                String             attachingGUIDParameterName,
                                                String             attachmentTypeGUID,
                                                InstanceProperties relationshipProperties,
                                                String             methodName) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(startingElementGUID, startingGUIDParameterName, methodName);
        invalidParameterHandler.validateGUID(attachingElementGUID, attachingGUIDParameterName, methodName);

        Relationship newRelationship = repositoryHandler.createRelationship(userId,
                                                                            attachmentTypeGUID,
                                                                            externalSourceGUID,
                                                                            externalSourceName,
                                                                            startingElementGUID,
                                                                            attachingElementGUID,
                                                                            relationshipProperties,
                                                                            methodName);

        if (newRelationship != null)
        {
            return newRelationship.getGUID();
        }

        return null;
    }


    /**
     * Updates a relationship between two elements.
     * Both elements must be visible to the user to allow the update.
     *
     * @param userId                    userId of the user making the request
     * @param externalSourceGUID        guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName        name of the software capability entity that represented the external source
     * @param startingGUID              unique id for the starting element's entity
     * @param startingGUIDParameterName name of the parameter supplying the startingGUID
     * @param startingElementTypeName   type name of the starting element's entity
     * @param attachingGUID             unique id of the entity for the element that is being attached
     * @param attachingGUIDParameterName name of the parameter supplying the attachingGUID
     * @param attachingElementTypeName  type name of the attaching element's entity
     * @param forLineage                the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing    the request is for duplicate processing and so must not deduplicate
     * @param attachmentTypeGUID        unique identifier of type of the relationship to create
     * @param attachmentTypeName        unique name of type of the relationship to create
     * @param isMergeUpdate             should the supplied properties be merged with existing properties (true) by replacing just the properties with
     *                                  matching names, or should the entire properties of the instance be replaced?
     * @param relationshipProperties    properties to add to the relationship or null if no properties to add
     * @param effectiveTime             the time that the retrieved elements must be effective for
     * @param methodName                calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem adding the relationship to the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void updateElementToElementLink(String             userId,
                                           String             externalSourceGUID,
                                           String             externalSourceName,
                                           String             startingGUID,
                                           String             startingGUIDParameterName,
                                           String             startingElementTypeName,
                                           String             attachingGUID,
                                           String             attachingGUIDParameterName,
                                           String             attachingElementTypeName,
                                           boolean            forLineage,
                                           boolean            forDuplicateProcessing,
                                           String             attachmentTypeGUID,
                                           String             attachmentTypeName,
                                           boolean            isMergeUpdate,
                                           InstanceProperties relationshipProperties,
                                           Date               effectiveTime,
                                           String             methodName) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(startingGUID, startingGUIDParameterName, methodName);
        invalidParameterHandler.validateGUID(attachingGUID, attachingGUIDParameterName, methodName);

        EntityDetail startingElementEntity = repositoryHandler.getEntityByGUID(userId,
                                                                               startingGUID,
                                                                               startingGUIDParameterName,
                                                                               startingElementTypeName,
                                                                               forLineage,
                                                                               forDuplicateProcessing,
                                                                               effectiveTime,
                                                                               methodName);

        EntityDetail startingElementAnchorEntity = this.validateEntityAndAnchorForRead(userId,
                                                                                       startingElementTypeName,
                                                                                       startingElementEntity,
                                                                                       startingGUIDParameterName,
                                                                                       true,
                                                                                       false,
                                                                                       forLineage,
                                                                                       forDuplicateProcessing,
                                                                                       effectiveTime,
                                                                                       methodName);

        String startingElementAnchorGUID = startingGUID;

        if (startingElementAnchorEntity != null)
        {
            startingElementAnchorGUID = startingElementAnchorEntity.getGUID();
        }

        EntityDetail  attachingElementEntity = repositoryHandler.getEntityByGUID(userId,
                                                                                 attachingGUID,
                                                                                 attachingGUIDParameterName,
                                                                                 attachingElementTypeName,
                                                                                 forLineage,
                                                                                 forDuplicateProcessing,
                                                                                 effectiveTime,
                                                                                 methodName);

        EntityDetail attachingElementAnchorEntity = this.validateEntityAndAnchorForRead(userId,
                                                                                        attachingElementTypeName,
                                                                                        attachingElementEntity,
                                                                                        attachingGUIDParameterName,
                                                                                        true,
                                                                                        false,
                                                                                        forLineage,
                                                                                        forDuplicateProcessing,
                                                                                        effectiveTime,
                                                                                        methodName);

        /*
         * The calls above validate the existence of the two entities and that they are visible to the user.
         * An exception is thrown if there are any problems.
         * The anchor entities are returned if there are anchor entities associated with a specific end.
         * Next step is to find the relationship to update
         */
        Relationship relationship = repositoryHandler.getRelationshipBetweenEntities(userId,
                                                                                     startingGUID,
                                                                                     startingElementTypeName,
                                                                                     attachingGUID,
                                                                                     attachmentTypeGUID,
                                                                                     attachmentTypeName,
                                                                                     null,
                                                                                     null,
                                                                                     SequencingOrder.CREATION_DATE_RECENT,
                                                                                     null,
                                                                                     forLineage,
                                                                                     forDuplicateProcessing,
                                                                                     effectiveTime,
                                                                                     methodName);

        if (relationship != null)
        {
            InstanceProperties newProperties = setUpNewProperties(isMergeUpdate,
                                                                  relationshipProperties,
                                                                  relationship.getProperties(),
                                                                  (relationship.getType() == null) ? null : relationship.getType().getTypeDefName(),
                                                                  methodName);

            repositoryHandler.updateRelationshipProperties(userId,
                                                           externalSourceGUID,
                                                           externalSourceName,
                                                           relationship,
                                                           newProperties,
                                                           methodName);


            /*
             * Now that this relationship is in place, the anchorGUID might be set up
             */
            if (startingElementAnchorEntity == null)
            {
                this.reEvaluateAnchorGUID(startingGUID,
                                          startingGUIDParameterName,
                                          startingElementTypeName,
                                          startingElementEntity,
                                          null,
                                          forLineage,
                                          forDuplicateProcessing,
                                          effectiveTime,
                                          methodName);
            }

            if (attachingElementAnchorEntity == null)
            {
                this.reEvaluateAnchorGUID(attachingGUID,
                                          attachingGUIDParameterName,
                                          attachingElementTypeName,
                                          attachingElementEntity,
                                          null,
                                          forLineage,
                                          forDuplicateProcessing,
                                          effectiveTime,
                                          methodName);
            }
        }
    }


    /**
     * Removes a relationship between two specified elements.  If after the relationship is deleted, one of the ends has now
     * lost its anchor, then that entity is deleted. Anchored entities should not be left unanchored. This can cause a cascading effect
     * if the anchored elements are organized in a hierarchy, such as a schema or a comment conversation.
     *
     * @param userId                    userId of the user making the request
     * @param onlyCreatorPermitted      operation only permitted if the userId was the same one that created the relationship
     * @param externalSourceGUID        guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName        name of the software capability entity that represented the external source
     * @param startingGUID              unique id for the starting element's entity
     * @param startingGUIDParameterName name of the parameter supplying the startingGUID
     * @param startingElementTypeName   type name of the starting element's entity
     * @param attachedGUID              unique id of the entity for the element that is being detached
     * @param attachedGUIDParameterName name of the parameter supplying the attachedGUID
     * @param attachedElementTypeGUID   type GUID of the attaching element's entity
     * @param attachedElementTypeName   type name of the attaching element's entity
     * @param forLineage the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing the request is for duplicate processing and so must not deduplicate
     * @param attachmentTypeGUID        unique identifier of type of the relationship to remove
     * @param attachmentTypeName        unique name of type of the relationship to remove
     * @param effectiveTime             the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName                calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem updating relationship in the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void unlinkElementFromElement(String       userId,
                                         boolean      onlyCreatorPermitted,
                                         String       externalSourceGUID,
                                         String       externalSourceName,
                                         String       startingGUID,
                                         String       startingGUIDParameterName,
                                         String       startingElementTypeName,
                                         String       attachedGUID,
                                         String       attachedGUIDParameterName,
                                         String       attachedElementTypeGUID,
                                         String       attachedElementTypeName,
                                         boolean      forLineage,
                                         boolean      forDuplicateProcessing,
                                         String       attachmentTypeGUID,
                                         String       attachmentTypeName,
                                         Date         effectiveTime,
                                         String       methodName) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(startingGUID, startingGUIDParameterName, methodName);
        invalidParameterHandler.validateGUID(attachedGUID, attachedGUIDParameterName, methodName);

        Relationship  relationship = repositoryHandler.getRelationshipBetweenEntities(userId,
                                                                                      startingGUID,
                                                                                      startingElementTypeName,
                                                                                      attachedGUID,
                                                                                      attachmentTypeGUID,
                                                                                      attachmentTypeName,
                                                                                      null,
                                                                                      null,
                                                                                      SequencingOrder.CREATION_DATE_RECENT,
                                                                                      null,
                                                                                      forLineage,
                                                                                      forDuplicateProcessing,
                                                                                      effectiveTime,
                                                                                      methodName);

        this.unlinkElementFromElement(userId,
                                      onlyCreatorPermitted,
                                      externalSourceGUID,
                                      externalSourceName,
                                      startingGUID,
                                      startingGUIDParameterName,
                                      startingElementTypeName,
                                      attachedGUID,
                                      attachedGUIDParameterName,
                                      attachedElementTypeGUID,
                                      attachedElementTypeName,
                                      forLineage,
                                      forDuplicateProcessing,
                                      attachmentTypeName,
                                      relationship,
                                      effectiveTime,
                                      methodName);
    }


    /**
     * Removes a relationship between two specified elements.  If after the relationship is deleted, one of the ends has now
     * lost its anchor, then that entity is deleted. Anchored entities should not be left unanchored. This can cause a cascading effect
     * if the anchored elements are organized in a hierarchy, such as a schema or a comment conversation.
     *
     * @param userId                    userId of the user making the request
     * @param onlyCreatorPermitted      operation only permitted if the userId was the same one that created the relationship
     * @param externalSourceGUID        guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName        name of the software capability entity that represented the external source
     * @param startingGUID              unique id for the starting element's entity
     * @param startingGUIDParameterName name of the parameter supplying the startingGUID
     * @param startingElementTypeName   type name of the starting element's entity
     * @param attachedGUID              unique id of the entity for the element that is being detached
     * @param attachedGUIDParameterName name of the parameter supplying the attachedGUID
     * @param attachedElementTypeGUID   type GUID of the attaching element's entity
     * @param attachedElementTypeName   type name of the attaching element's entity
     * @param forLineage                the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing    the request is for duplicate processing and so must not deduplicate
     * @param attachmentTypeName        unique name of type of the relationship to remove
     * @param relationship              specific relationship to remove
     * @param effectiveTime             the time that the retrieved elements must be effective for
     * @param methodName                calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem updating relationship in the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void unlinkElementFromElement(String       userId,
                                         boolean      onlyCreatorPermitted,
                                         String       externalSourceGUID,
                                         String       externalSourceName,
                                         String       startingGUID,
                                         String       startingGUIDParameterName,
                                         String       startingElementTypeName,
                                         String       attachedGUID,
                                         String       attachedGUIDParameterName,
                                         String       attachedElementTypeGUID,
                                         String       attachedElementTypeName,
                                         boolean      forLineage,
                                         boolean      forDuplicateProcessing,
                                         String       attachmentTypeName,
                                         Relationship relationship,
                                         Date         effectiveTime,
                                         String       methodName) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        final String relationshipParameterName = "relationship";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(startingGUID, startingGUIDParameterName, methodName);
        invalidParameterHandler.validateGUID(attachedGUID, attachedGUIDParameterName, methodName);
        invalidParameterHandler.validateObject(relationship, relationshipParameterName, methodName);

        this.validateRelationshipChange(userId,
                                        relationship,
                                        true,
                                        forLineage,
                                        forDuplicateProcessing,
                                        effectiveTime,
                                        methodName);

        EntityDetail startingElementEntity = repositoryHandler.getEntityByGUID(userId,
                                                                               startingGUID,
                                                                               startingGUIDParameterName,
                                                                               startingElementTypeName,
                                                                               forLineage,
                                                                               forDuplicateProcessing,
                                                                               effectiveTime,
                                                                               methodName);

        EntityDetail startingElementAnchorEntity = this.validateEntityAndAnchorForRead(userId,
                                                                                       startingElementTypeName,
                                                                                       startingElementEntity,
                                                                                       startingGUIDParameterName,
                                                                                       true,
                                                                                       false,
                                                                                       forLineage,
                                                                                       forDuplicateProcessing,
                                                                                       effectiveTime,
                                                                                       methodName);

        String startingElementAnchorGUID = startingGUID;

        String newStartingAnchorGUID = null;
        String newAttachedAnchorGUID = null;


        if (startingElementAnchorEntity != null)
        {
            startingElementAnchorGUID = startingElementAnchorEntity.getGUID();
        }

        EntityDetail attachedElementEntity = repositoryHandler.getEntityByGUID(userId,
                                                                               attachedGUID,
                                                                               attachedGUIDParameterName,
                                                                               attachedElementTypeName,
                                                                               forLineage,
                                                                               forDuplicateProcessing,
                                                                               effectiveTime,
                                                                               methodName);

        EntityDetail attachedElementAnchorEntity = this.validateEntityAndAnchorForRead(userId,
                                                                                       attachedElementTypeName,
                                                                                       attachedElementEntity,
                                                                                       attachedGUIDParameterName,
                                                                                       true,
                                                                                       false,
                                                                                       forLineage,
                                                                                       forDuplicateProcessing,
                                                                                       effectiveTime,
                                                                                       methodName);

        if ((!onlyCreatorPermitted) || (userId.equals(relationship.getCreatedBy())))
        {
            repositoryHandler.removeRelationship(userId,
                                                 externalSourceGUID,
                                                 externalSourceName,
                                                 relationship,
                                                 methodName);
        }
        else
        {
            throw new UserNotAuthorizedException(GenericHandlersErrorCode.ONLY_CREATOR_CAN_DELETE.getMessageDefinition(methodName,
                                                                                                                       startingElementTypeName,
                                                                                                                       startingGUID,
                                                                                                                       attachedElementTypeName,
                                                                                                                       attachedGUID,
                                                                                                                       userId),
                                                 this.getClass().getName(),
                                                 methodName,
                                                 userId);
        }

        /*
         * Now that this relationship is gone, the anchorGUID may now be wrong
         */

        if ((startingElementAnchorEntity != null) && (! startingElementEntity.getGUID().equals(startingElementAnchorEntity.getGUID())))
        {
            newStartingAnchorGUID = this.reEvaluateAnchorGUID(startingGUID,
                                                              startingGUIDParameterName,
                                                              startingElementTypeName,
                                                              startingElementAnchorEntity.getGUID(),
                                                              forLineage,
                                                              forDuplicateProcessing,
                                                              effectiveTime,
                                                              methodName);
        }


        if ((attachedElementAnchorEntity != null) && (! attachedElementAnchorEntity.getGUID().equals(attachedElementEntity.getGUID())))
        {
            newAttachedAnchorGUID = this.reEvaluateAnchorGUID(attachedGUID,
                                                              attachedGUIDParameterName,
                                                              attachedElementTypeName,
                                                              attachedElementAnchorEntity.getGUID(),
                                                              forLineage,
                                                              forDuplicateProcessing,
                                                              effectiveTime,
                                                              methodName);
        }


        /*
         * If the attached element had an anchor before the relationship deletion, but now is without an anchor, then delete the bean.
         */
        if (attachedElementAnchorEntity != null && newAttachedAnchorGUID == null)
        {
            try
            {
                DeleteScope deleteScope = new DeleteScope(userId, false);

                this.validateElementDelete(userId, attachedElementEntity, attachedGUIDParameterName, attachedElementTypeName, deleteScope, forLineage, forDuplicateProcessing, effectiveTime, methodName);
                this.validateDeleteRequest(userId, attachedGUID, attachedGUIDParameterName, attachedElementTypeName, false, false, forLineage, forDuplicateProcessing, effectiveTime, methodName);
                deleteScope.setAuthorizedEntity(attachedElementEntity);

                this.deleteAnchoredBeanInRepository(userId,
                                                    externalSourceGUID,
                                                    externalSourceName,
                                                    attachedGUID,
                                                    attachedGUIDParameterName,
                                                    attachedElementTypeGUID,
                                                    attachedElementTypeName,
                                                    false,
                                                    null,
                                                    null,
                                                    attachedElementAnchorEntity.getGUID(),
                                                    deleteScope,
                                                    forLineage,
                                                    forDuplicateProcessing,
                                                    effectiveTime,
                                                    methodName);
            }
            catch (InvalidParameterException | PropertyServerException| UserNotAuthorizedException error)
            {
                // This method should succeed, because the relationship has been deleted. Issue an audit log indicating that the bean delete failed
                auditLog.logException(methodName,
                                      GenericHandlersAuditCode.UNABLE_TO_DELETE_UNANCHORED_BEAN.getMessageDefinition(serviceName,
                                                                                                                     attachedGUID,
                                                                                                                     attachedElementTypeName,
                                                                                                                     attachedElementTypeGUID,
                                                                                                                     methodName,
                                                                                                                     error.getClass().getName(),
                                                                                                                     error.getMessage()),
                                      error);

            }
        }

        /*
         * If the starting element had an anchor before the relationship deletion, but now is without an anchor, then delete the bean.
         */
        if (startingElementAnchorEntity != null && newStartingAnchorGUID == null)
        {
            final String startingElementTypeGUID = repositoryHelper.getTypeDefByName(methodName, startingElementTypeName).getGUID();

            try
            {
                DeleteScope deleteScope = new DeleteScope(userId, false);

                this.validateElementDelete(userId, startingElementEntity, startingGUIDParameterName, startingElementTypeName, deleteScope, forLineage, forDuplicateProcessing, effectiveTime, methodName);
                this.validateDeleteRequest(userId, startingGUID, startingGUIDParameterName, startingElementTypeName, false, false, forLineage, forDuplicateProcessing, effectiveTime, methodName);
                deleteScope.setAuthorizedEntity(startingElementEntity);

                this.deleteAnchoredBeanInRepository(userId,
                                                    externalSourceGUID,
                                                    externalSourceName,
                                                    startingGUID,
                                                    startingGUIDParameterName,
                                                    startingElementTypeGUID,
                                                    startingElementTypeName,
                                                    false,
                                                    null,
                                                    null,
                                                    startingElementAnchorEntity.getGUID(),
                                                    deleteScope,
                                                    forLineage,
                                                    forDuplicateProcessing,
                                                    effectiveTime,
                                                    methodName);
            }
            catch (InvalidParameterException | PropertyServerException| UserNotAuthorizedException error)
            {
                // This method should succeed, because the relationship has been deleted. Issue an audit log indicating that the bean delete failed
                auditLog.logException(methodName,
                                      GenericHandlersAuditCode.UNABLE_TO_DELETE_UNANCHORED_BEAN.getMessageDefinition(serviceName,
                                                                                                                     startingGUID,
                                                                                                                     startingElementTypeName,
                                                                                                                     startingElementTypeGUID,
                                                                                                                     methodName,
                                                                                                                     error.getClass().getName(),
                                                                                                                     error.getMessage()),
                                      error);
            }
        }
    }


    /**
     * Calls unlinkElementFromElement for all relationships of a certain type emanating from the requested element.
     *
     * @param userId                    userId of the user making the request
     * @param onlyCreatorPermitted      operation only permitted if the userId was the same one that created the relationship
     * @param externalSourceGUID        guid of the software capability entity that represented the external source - null for local
     * @param externalSourceName        name of the software capability entity that represented the external source
     * @param startingGUID              unique id for the starting element's entity
     * @param startingGUIDParameterName name of the parameter supplying the startingGUID
     * @param startingElementTypeName   type name of the starting element's entity
     * @param forLineage                the request is to support lineage retrieval this means entities with the Memento classification can be returned
     * @param forDuplicateProcessing    the request is for duplicate processing and so must not deduplicate
     * @param attachmentTypeGUID        unique identifier of type of the relationship to create
     * @param attachmentTypeName        unique name of type of the relationship to create
     * @param effectiveTime             the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName                calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException a problem updating the relationships in the repositories.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void unlinkAllElements(String       userId,
                                  boolean      onlyCreatorPermitted,
                                  String       externalSourceGUID,
                                  String       externalSourceName,
                                  String       startingGUID,
                                  String       startingGUIDParameterName,
                                  String       startingElementTypeName,
                                  boolean      forLineage,
                                  boolean      forDuplicateProcessing,
                                  String       attachmentTypeGUID,
                                  String       attachmentTypeName,
                                  Date         effectiveTime,
                                  String       methodName) throws InvalidParameterException,
                                                                  PropertyServerException,
                                                                  UserNotAuthorizedException
    {
        final String entityProxyParameterName = "entityProxy.getGUID()";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(startingGUID, startingGUIDParameterName, methodName);

        EntityDetail startingEntity = repositoryHandler.getEntityByGUID(userId,
                                                                        startingGUID,
                                                                        startingGUIDParameterName,
                                                                        startingElementTypeName,
                                                                        forLineage,
                                                                        forDuplicateProcessing,
                                                                        effectiveTime,
                                                                        methodName);

        RepositoryRelationshipsIterator iterator = new RepositoryRelationshipsIterator(repositoryHandler,
                                                                                       invalidParameterHandler,
                                                                                       userId,
                                                                                       startingEntity,
                                                                                       startingElementTypeName,
                                                                                       attachmentTypeGUID,
                                                                                       attachmentTypeName,
                                                                                       2,
                                                                                       null,
                                                                                       null,
                                                                                       SequencingOrder.CREATION_DATE_RECENT,
                                                                                       null,
                                                                                       forLineage,
                                                                                       forDuplicateProcessing,
                                                                                       0,
                                                                                       invalidParameterHandler.getMaxPagingSize(),
                                                                                       effectiveTime,
                                                                                       methodName);

        while (iterator.moreToReceive())
        {
            Relationship relationship = iterator.getNext();
            EntityProxy  entityProxy  = repositoryHandler.getOtherEnd(startingEntity.getGUID(), startingElementTypeName, relationship, 2, methodName);

            if ((entityProxy != null) && (entityProxy.getType() != null))
            {
                this.unlinkElementFromElement(userId,
                                              onlyCreatorPermitted,
                                              externalSourceGUID,
                                              externalSourceName,
                                              startingGUID,
                                              startingGUIDParameterName,
                                              startingElementTypeName,
                                              entityProxy.getGUID(),
                                              entityProxyParameterName,
                                              entityProxy.getType().getTypeDefGUID(),
                                              entityProxy.getType().getTypeDefName(),
                                              forLineage,
                                              forDuplicateProcessing,
                                              attachmentTypeGUID,
                                              attachmentTypeName,
                                              effectiveTime,
                                              methodName);
            }
        }
    }


    /**
     * Set up the effectivity times for an element not using a builder - typically a relationship.
     *
     * @param currentProperties other property values for the element
     * @param effectiveFrom supplied starting time for this element (null for all time)
     * @param effectiveTo supplied ending time for this element
     * @return correctly filled out properties
     */
    InstanceProperties setUpEffectiveDates(InstanceProperties currentProperties,
                                           Date               effectiveFrom,
                                           Date               effectiveTo)
    {
        InstanceProperties properties = currentProperties;

        if ((effectiveFrom != null) || (effectiveTo != null))
        {
            if (properties == null)
            {
                properties = new InstanceProperties();
            }

            properties.setEffectiveFromTime(effectiveFrom);
            properties.setEffectiveToTime(effectiveTo);
        }

        return properties;
    }
}
