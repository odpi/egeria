/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.metadatasecurity;

import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceStatus;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Relationship;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;

import java.util.List;

/**
 * Provides the API for a security connector that implements security rules based on the elements being accessed.
 */
public interface OpenMetadataElementSecurity
{

    /**
     * Tests for whether a specific user should have the right to create an element.
     *
     * @param userId identifier of user
     * @param entityTypeGUID unique identifier of the type of entity to create
     * @param entityTypeName unique name of the type of entity to create
     * @param newProperties properties for new entity
     * @param classifications classifications for new entity
     * @param instanceStatus status for new entity
     * @param repositoryHelper manipulates repository service objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws InvalidParameterException  one of the elements is invisible to the requesting user.
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision.
     */
    void validateUserForElementCreate(String               userId,
                                      String               entityTypeGUID,
                                      String               entityTypeName,
                                      InstanceProperties   newProperties,
                                      List<Classification> classifications,
                                      InstanceStatus       instanceStatus,
                                      OMRSRepositoryHelper repositoryHelper,
                                      String               serviceName,
                                      String               methodName) throws UserNotAuthorizedException,
                                                                              InvalidParameterException,
                                                                              PropertyServerException;


    /**
     * Tests for whether a specific user should have read access to a specific element and its contents.
     *
     * @param userId calling user
     * @param requestedEntity entity requested by the caller
     * @param isExplicitGetRequest is this entity requested explicitly
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForElementRead(String               userId,
                                    EntityDetail         requestedEntity,
                                    boolean              isExplicitGetRequest,
                                    OMRSRepositoryHelper repositoryHelper,
                                    String               serviceName,
                                    String               methodName) throws UserNotAuthorizedException,
                                                                            InvalidParameterException,
                                                                            PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to retrieve the previous versions of an element, or of its
     * classifications.  The user has already been checked to be able to read the current version.
     * The default implementation requires the user to be able to update the properties of the element.
     *
     * @param userId identifier of user
     * @param requestedEntity element whose history is requested
     * @param anchorEntity anchor of the requested entity - this may be the requested entity itself, or null if it is unanchored
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws InvalidParameterException the element is invisible to the requesting user
     * @throws UserNotAuthorizedException the user is not authorized to retrieve the history of this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    default void validateUserForElementHistoryRead(String               userId,
                                                   EntityDetail         requestedEntity,
                                                   EntityDetail         anchorEntity,
                                                   OMRSRepositoryHelper repositoryHelper,
                                                   String               serviceName,
                                                   String               methodName) throws UserNotAuthorizedException,
                                                                                           InvalidParameterException,
                                                                                           PropertyServerException
    {
        if (anchorEntity != null)
        {
            this.validateUserForAnchorMemberUpdate(userId, anchorEntity, repositoryHelper, serviceName, methodName);
        }

        this.validateUserForElementDetailUpdate(userId, requestedEntity, requestedEntity.getProperties(), repositoryHelper, serviceName, methodName);
    }


    /**
     * Tests for whether a specific user should have the right to update the properties of an element.
     *
     * @param userId identifier of user
     * @param originalEntity original entity details
     * @param newEntityProperties new properties
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForElementDetailUpdate(String               userId,
                                            EntityDetail         originalEntity,
                                            InstanceProperties   newEntityProperties,
                                            OMRSRepositoryHelper repositoryHelper,
                                            String               serviceName,
                                            String               methodName) throws UserNotAuthorizedException,
                                                                                    InvalidParameterException,
                                                                                    PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to update the status of an element.
     *
     * @param userId identifier of user
     * @param originalEntity original entity details
     * @param newEntityProperties new properties, including the new status
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForElementStatusUpdate(String               userId,
                                            EntityDetail         originalEntity,
                                            InstanceProperties   newEntityProperties,
                                            OMRSRepositoryHelper repositoryHelper,
                                            String               serviceName,
                                            String               methodName) throws UserNotAuthorizedException,
                                                                                    InvalidParameterException,
                                                                                    PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to link unanchored elements to this element
     *
     * @param userId identifier of user
     * @param startingEntity end 1 details
     * @param attachingEntity end 1 details
     * @param relationshipName name of the relationship
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForElementAttach(String               userId,
                                      EntityDetail         startingEntity,
                                      EntityDetail         attachingEntity,
                                      String               relationshipName,
                                      OMRSRepositoryHelper repositoryHelper,
                                      String               serviceName,
                                      String               methodName) throws UserNotAuthorizedException,
                                                                              InvalidParameterException,
                                                                              PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to link another element to this one.  This element is not changed by
     * the request - for example, it is being added to a collection.  The right to change the other element is tested
     * separately, by validateUserForElementAttach or validateUserForAnchorAttach.  The default implementation permits the request.
     *
     * @param userId identifier of user
     * @param requestedEntity element that is being linked to
     * @param anchorEntity anchor of the requested entity - this may be the requested entity itself, or null if it is unanchored
     * @param relationshipName name of the relationship
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws InvalidParameterException one of the elements is invisible to the requesting user
     * @throws UserNotAuthorizedException the user is not authorized to link to this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    default void validateUserForElementAttachTo(String               userId,
                                                EntityDetail         requestedEntity,
                                                EntityDetail         anchorEntity,
                                                String               relationshipName,
                                                OMRSRepositoryHelper repositoryHelper,
                                                String               serviceName,
                                                String               methodName) throws UserNotAuthorizedException,
                                                                                        InvalidParameterException,
                                                                                        PropertyServerException
    {
    }


    /**
     * Tests for whether a specific user should have the right to link unanchored elements to this element
     *
     * @param userId identifier of user
     * @param startingEntity end 1 details
     * @param detachingEntity end 2 details
     * @param relationshipName name of the relationship
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForElementDetach(String               userId,
                                      EntityDetail         startingEntity,
                                      EntityDetail         detachingEntity,
                                      String               relationshipName,
                                      OMRSRepositoryHelper repositoryHelper,
                                      String               serviceName,
                                      String               methodName) throws UserNotAuthorizedException,
                                                                              InvalidParameterException,
                                                                              PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to attach feedback - such as comments,
     * ratings, tags and likes, to the element.
     *
     * @param userId identifier of user
     * @param originalEntity original entity details
     * @param feedbackEntity feedback element
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForElementAddFeedback(String               userId,
                                           EntityDetail         originalEntity,
                                           EntityDetail         feedbackEntity,
                                           OMRSRepositoryHelper repositoryHelper,
                                           String               serviceName,
                                           String               methodName) throws UserNotAuthorizedException,
                                                                                   InvalidParameterException,
                                                                                   PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to detach feedback - such as comments,
     * ratings, tags and likes, to the element.
     *
     * @param userId identifier of user
     * @param originalEntity original entity details
     * @param feedbackEntity feedback element
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForElementDeleteFeedback(String               userId,
                                              EntityDetail         originalEntity,
                                              EntityDetail         feedbackEntity,
                                              OMRSRepositoryHelper repositoryHelper,
                                              String               serviceName,
                                              String               methodName) throws UserNotAuthorizedException,
                                                                                      InvalidParameterException,
                                                                                      PropertyServerException;



    /**
     * Tests for whether a specific user should have the right to add or update a classification on this element.
     *
     * @param userId identifier of user
     * @param originalEntity original entity details
     * @param classificationName name of the classification
     * @param classificationProperties new properties
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForElementClassify(String               userId,
                                        EntityDetail         originalEntity,
                                        String               classificationName,
                                        InstanceProperties   classificationProperties,
                                        OMRSRepositoryHelper repositoryHelper,
                                        String               serviceName,
                                        String               methodName) throws UserNotAuthorizedException,
                                                                                InvalidParameterException,
                                                                                PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to remove a classification from this element
     *
     * @param userId identifier of user
     * @param originalEntity original entity details
     * @param classificationName name of the classification
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForElementDeclassify(String               userId,
                                          EntityDetail         originalEntity,
                                          String               classificationName,
                                          OMRSRepositoryHelper repositoryHelper,
                                          String               serviceName,
                                          String               methodName) throws UserNotAuthorizedException,
                                                                                  InvalidParameterException,
                                                                                  PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to delete an element and all of its contents.
     *
     * @param userId identifier of user
     * @param entity original element details
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForElementDelete(String               userId,
                                      EntityDetail         entity,
                                      OMRSRepositoryHelper repositoryHelper,
                                      String               serviceName,
                                      String               methodName) throws UserNotAuthorizedException,
                                                                              InvalidParameterException,
                                                                              PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to anchor an existing element to this anchor.
     *
     * @param userId identifier of user
     * @param anchorEntity anchor details
     * @param newMemberEntity element that is to be anchored
     * @param relationshipName name of the relationship
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForAnchorMemberAdd(String               userId,
                                        EntityDetail         anchorEntity,
                                        EntityDetail         newMemberEntity,
                                        String               relationshipName,
                                        OMRSRepositoryHelper repositoryHelper,
                                        String               serviceName,
                                        String               methodName) throws UserNotAuthorizedException,
                                                                                InvalidParameterException,
                                                                                PropertyServerException;


    /**
     * Tests for whether a specific user should have read access to a specific element and its contents.
     *
     * @param userId calling user
     * @param anchorEntity entity for the anchor (if extracted - may be null)
     * @param requestedEntity entity requested by the caller
     * @param isExplicitGetRequest is this entity requested explicitly
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForAnchorMemberRead(String               userId,
                                         EntityDetail         anchorEntity,
                                         EntityDetail         requestedEntity,
                                         boolean              isExplicitGetRequest,
                                         OMRSRepositoryHelper repositoryHelper,
                                         String               serviceName,
                                         String               methodName) throws UserNotAuthorizedException,
                                                                                 InvalidParameterException,
                                                                                 PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to create a new element that is anchored to this anchor.
     *
     * @param userId identifier of user
     * @param anchorEntity anchor details
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForAnchorMemberCreate(String               userId,
                                           EntityDetail         anchorEntity,
                                           OMRSRepositoryHelper repositoryHelper,
                                           String               serviceName,
                                           String               methodName) throws UserNotAuthorizedException,
                                                                                   InvalidParameterException,
                                                                                   PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to update elements attached directly
     * to an anchor element, such as glossary terms and assets attached to an element.  These updates could be to their properties,
     * classifications, and relationships.
     *
     * @param userId identifier of user
     * @param anchorEntity anchor details
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForAnchorMemberUpdate(String               userId,
                                           EntityDetail         anchorEntity,
                                           OMRSRepositoryHelper repositoryHelper,
                                           String               serviceName,
                                           String               methodName) throws UserNotAuthorizedException,
                                                                                   InvalidParameterException,
                                                                                   PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to update the status of an element that belongs to an anchor.
     *
     * @param userId identifier of user
     * @param anchorEntity anchor details
     * @param originalEntity entity being updated
     * @param newEntityProperties new properties, including the new status
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForAnchorMemberStatusUpdate(String               userId,
                                                 EntityDetail         anchorEntity,
                                                 EntityDetail         originalEntity,
                                                 InstanceProperties   newEntityProperties,
                                                 OMRSRepositoryHelper repositoryHelper,
                                                 String               serviceName,
                                                 String               methodName) throws UserNotAuthorizedException,
                                                                                         InvalidParameterException,
                                                                                         PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to link unanchored  elements
     *
     * @param userId identifier of user
     * @param anchorEntity anchor details
     * @param attachingEntity new element
     * @param relationshipName name of the relationship
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForAnchorAttach(String               userId,
                                     EntityDetail         anchorEntity,
                                     EntityDetail         attachingEntity,
                                     String               relationshipName,
                                     OMRSRepositoryHelper repositoryHelper,
                                     String               serviceName,
                                     String               methodName) throws UserNotAuthorizedException,
                                                                             InvalidParameterException,
                                                                             PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to link unanchored  elements
     *
     * @param userId identifier of user
     * @param anchorEntity anchor details
     * @param detachingEntity obsolete element
     * @param relationshipName name of the relationship
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForAnchorDetach(String               userId,
                                     EntityDetail         anchorEntity,
                                     EntityDetail         detachingEntity,
                                     String               relationshipName,
                                     OMRSRepositoryHelper repositoryHelper,
                                     String               serviceName,
                                     String               methodName) throws UserNotAuthorizedException,
                                                                             InvalidParameterException,
                                                                             PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to attach feedback - such as comments,
     * ratings, tags and likes, to the anchor or member element.
     *
     * @param userId identifier of user
     * @param anchorEntity anchor details
     * @param feedbackEntity feedback element
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForAnchorAddFeedback(String               userId,
                                          EntityDetail         anchorEntity,
                                          EntityDetail         feedbackEntity,
                                          OMRSRepositoryHelper repositoryHelper,
                                          String               serviceName,
                                          String               methodName) throws UserNotAuthorizedException,
                                                                                  InvalidParameterException,
                                                                                  PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to detach feedback - such as comments,
     * ratings, tags and likes, to the anchor or member element.
     *
     * @param userId identifier of user
     * @param anchorEntity anchor details
     * @param feedbackEntity feedback element
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForAnchorDeleteFeedback(String               userId,
                                             EntityDetail         anchorEntity,
                                             EntityDetail         feedbackEntity,
                                             OMRSRepositoryHelper repositoryHelper,
                                             String               serviceName,
                                             String               methodName) throws UserNotAuthorizedException,
                                                                                     InvalidParameterException,
                                                                                     PropertyServerException;



    /**
     * Tests for whether a specific user should have the right to add or update a classification on this anchor or member element.
     *
     * @param userId identifier of user
     * @param anchorEntity anchor details
     * @param classificationName name of the classification
     * @param classificationProperties new properties
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForAnchorClassify(String               userId,
                                       EntityDetail         anchorEntity,
                                       String               classificationName,
                                       InstanceProperties   classificationProperties,
                                       OMRSRepositoryHelper repositoryHelper,
                                       String               serviceName,
                                       String               methodName) throws UserNotAuthorizedException,
                                                                               InvalidParameterException,
                                                                               PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to remove a classification from this anchor or member element
     *
     * @param userId identifier of user
     * @param anchorEntity anchor details
     * @param classificationName name of the classification
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForAnchorDeclassify(String               userId,
                                         EntityDetail         anchorEntity,
                                         String               classificationName,
                                         OMRSRepositoryHelper repositoryHelper,
                                         String               serviceName,
                                         String               methodName) throws UserNotAuthorizedException,
                                                                                 InvalidParameterException,
                                                                                 PropertyServerException;


    /**
     * Tests for whether a specific user should have the right to delete an element and all of its contents.
     *
     * @param userId identifier of user
     * @param obsoleteEntity original element details
     * @param repositoryHelper helper for OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to change this element
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    void validateUserForAnchorMemberDelete(String               userId,
                                           EntityDetail         anchorEntity,
                                           EntityDetail         obsoleteEntity,
                                           OMRSRepositoryHelper repositoryHelper,
                                           String               serviceName,
                                           String               methodName) throws UserNotAuthorizedException,
                                                                                   InvalidParameterException,
                                                                                   PropertyServerException;




    /**
     * Use the security connector to make a choice on which connection to supply to the requesting user.
     * If the caller asked for a connection by name, the name is supplied to help with the choice.  The default is to
     * return the connection with a matching connectionName property in its ResourceConnection relationship.  A
     * name that does not match is not an error: the choice is then made as if no name was supplied.
     *
     * @param userId calling userId
     * @param assetEntity associated asset - may be null
     * @param connectionName optional name of the requested connection - may be null
     * @param connectionEntities list of retrieved connections
     * @param connectionRelationships ResourceConnection relationships that link the asset to its connections - null if
     *                                there is no more than one connection
     * @param repositoryHelper for working with OMRS objects
     * @param serviceName calling service
     * @param methodName calling method
     * @return single connection entity, or null
     * @throws InvalidParameterException none of the connections are visible to the user
     * @throws UserNotAuthorizedException the user is not authorized to use any of the connections
     * @throws PropertyServerException unable to retrieve necessary information to make the decision
     */
    EntityDetail selectConnection(String               userId,
                                  EntityDetail         assetEntity,
                                  String               connectionName,
                                  List<EntityDetail>   connectionEntities,
                                  List<Relationship>   connectionRelationships,
                                  OMRSRepositoryHelper repositoryHelper,
                                  String               serviceName,
                                  String               methodName) throws UserNotAuthorizedException,
                                                                          InvalidParameterException,
                                                                          PropertyServerException;


    /**
     * Return the governance zones whose elements this user could be permitted to read.  The server uses the list
     * to limit a search, in the repository query itself, to elements governed by one of these zones or by no zones
     * at all.  Every element the query returns is still checked with validateUserForElementRead (or
     * validateUserForAnchorMemberRead), so the list may include zones the user can read only for some elements -
     * for example, those they own - but it must never leave out a zone through which the user could read an element.
     * <br><br>
     * The security connector alone decides what a zone name means, so the list must reflect every rule it applies
     * in its read checks.  The server adds nothing to the list and does not interpret it.  For example, a connector
     * that treats a zone named after a user as that user's personal zone must include the userId in the list;
     * if it does not, the query leaves out the elements in the user's personal zone even though the read check would
     * allow them.
     * <br><br>
     * The default returns null, which means the security connector cannot list the zones, and searches are not
     * limited in this way.  An empty list means that the user can read no element that is in a governance zone.
     *
     * @param userId calling user
     * @param serviceName calling service
     * @param methodName calling method
     * @return list of zone names, or null to leave the query unfiltered
     */
    default List<String> getReadableZonesForUser(String userId,
                                                 String serviceName,
                                                 String methodName)
    {
        return null;
    }
}
