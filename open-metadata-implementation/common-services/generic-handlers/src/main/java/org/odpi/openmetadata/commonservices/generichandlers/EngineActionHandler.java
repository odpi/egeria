/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.commonservices.generichandlers;

import org.odpi.openmetadata.commonservices.ffdc.InvalidParameterHandler;
import org.odpi.openmetadata.commonservices.generichandlers.ffdc.GenericHandlersAuditCode;
import org.odpi.openmetadata.commonservices.generichandlers.ffdc.GenericHandlersErrorCode;
import org.odpi.openmetadata.commonservices.repositoryhandler.RepositoryHandler;
import org.odpi.openmetadata.commonservices.repositoryhandler.RepositoryRelationshipsIterator;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ActivityStatus;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.NewActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.metadatasecurity.server.OpenMetadataServerSecurityVerifier;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.MatchCriteria;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.SequencingOrder;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyCondition;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.*;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.TypeErrorException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;

/**
 * EngineActionHandler manages EngineAction objects from the Open Governance Framework (OGF).
 * These objects are 1-1 with an open metadata entity.
 */
public class EngineActionHandler<B> extends OpenMetadataAPIGenericHandler<B>
{
    private static final Logger log = LoggerFactory.getLogger(EngineActionHandler.class);

    /**
     * Serializes the claiming of engine actions - see claimEngineAction.
     */
    private static final Object claimLock = new Object();

    /**
     * The activity statuses that mean an engine action is still in progress - it has been requested but has
     * not yet reached a terminal state.
     * <br><br>
     * These are the same five statuses that {@code recordCompletionStatus} and the incomplete-action count
     * treat as "not yet finished".  {@code ACTIVATING} was missing from this list, so an engine action being
     * activated by an engine host was invisible to anyone asking what was still running.
     */
    private static final List<ActivityStatus> ACTIVE_ACTIVITY_STATUSES = List.of(ActivityStatus.REQUESTED,
                                                                                 ActivityStatus.APPROVED,
                                                                                 ActivityStatus.WAITING,
                                                                                 ActivityStatus.ACTIVATING,
                                                                                 ActivityStatus.IN_PROGRESS);

    /**
     * The activity statuses that a governance action process instance copies from its first engine action,
     * before the process is IN_PROGRESS.
     */
    private static final List<ActivityStatus> STARTING_PROCESS_ACTIVITY_STATUSES = List.of(ActivityStatus.REQUESTED,
                                                                                           ActivityStatus.APPROVED,
                                                                                           ActivityStatus.WAITING,
                                                                                           ActivityStatus.ACTIVATING);

    /**
     * The activity statuses that mean an engine action has been claimed by a governance engine and is still
     * being worked on.  Narrower than {@link #ACTIVE_ACTIVITY_STATUSES}: an action that is only REQUESTED or
     * APPROVED has not been picked up by anyone yet, so it cannot have been claimed.
     * <br><br>
     * A claim sets {@code ACTIVATING}, so that is the status a freshly claimed action holds.  {@code WAITING}
     * belongs here too, and not only for historical reasons: an action whose requested start time is in the
     * future is claimed and activated, and then moved to {@code WAITING} by
     * {@code GovernanceServiceHandler.waitForStartDate} until that time arrives.  It is claimed work that has
     * not started yet, which is exactly what this list is for.  (It is also what a claim used to set, so
     * actions claimed before that was corrected still hold it.)  Every query here is additionally scoped by
     * the processing engine user id, so an unclaimed {@code WAITING} action cannot match.
     */
    private static final List<ActivityStatus> CLAIMED_ACTIVITY_STATUSES = List.of(ActivityStatus.WAITING,
                                                                                  ActivityStatus.ACTIVATING,
                                                                                  ActivityStatus.IN_PROGRESS);

    /**
     * The activity statuses that mean an engine action has finished.  Its status is the record of how it
     * finished, so it is never changed again - in particular, a cancel request leaves it alone.
     */
    private static final List<ActivityStatus> FINISHED_ACTIVITY_STATUSES = List.of(ActivityStatus.COMPLETED,
                                                                                   ActivityStatus.INVALID,
                                                                                   ActivityStatus.IGNORED,
                                                                                   ActivityStatus.FAILED,
                                                                                   ActivityStatus.CANCELLED,
                                                                                   ActivityStatus.ABANDONED);

    /**
     * The activity statuses of an engine action that can be cancelled - that is, every status except the
     * finished ones.  This is wider than {@link #ACTIVE_ACTIVITY_STATUSES}: a paused engine action has not
     * finished, so it can be cancelled.
     */
    private static final List<ActivityStatus> CANCELLABLE_ACTIVITY_STATUSES = Arrays.stream(ActivityStatus.values())
                                                                                    .filter(status -> ! FINISHED_ACTIVITY_STATUSES.contains(status))
                                                                                    .toList();


    /**
     * Construct the handler for engine actions.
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
    public EngineActionHandler(OpenMetadataAPIGenericConverter<B> converter,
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

    }



    /**
     * Using the named governance action type as a template, initiate a chain of engine actions.
     *
     * @param userId caller's userId
     * @param governanceActionTypeQualifiedName unique name to give this governance action type
     * @param actionSourceGUIDs  request source elements for the resulting engine action
     * @param actionCauseGUIDs  request cause elements for the resulting engine action
     * @param actionTargets list of action target names to GUIDs for the resulting engine action
     * @param requestParameters initial set of request parameters from the caller
     * @param startTime future start time or null for "as soon as possible"
     * @param originatorServiceName unique identifier of the originator - typically an ActorProfile or Process such as a GovernanceService.
     * @param originatorEngineName optional unique name of the governance engine (if initiated by a governance engine).
     * @param iscQualifiedName optional unique name of the information supply chain.
     * @param defaultZoneMembership governance zones for the elements created by the governance service(s)
     * @param methodName calling method
     *
     * @return unique identifier of the first engine action
     * @throws InvalidParameterException null qualified name
     * @throws UserNotAuthorizedException this governance service is not authorized to create a governance action
     * @throws PropertyServerException a problem with the metadata store
     */
    public String initiateGovernanceActionType(String                userId,
                                               String                governanceActionTypeQualifiedName,
                                               List<String>          actionSourceGUIDs,
                                               List<String>          actionCauseGUIDs,
                                               List<NewActionTarget> actionTargets,
                                               Map<String, String>   requestParameters,
                                               Date                  startTime,
                                               String                originatorServiceName,
                                               String                originatorEngineName,
                                               String                iscQualifiedName,
                                               List<String>          defaultZoneMembership,
                                               String                methodName) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        final String qualifiedNameParameterName  = "governanceActionTypeQualifiedName";

        /*
         * Effective time is set to "now" so that the governance action type definition that is active now is used.
         */
        Date effectiveTime = new Date();

        List<String> propertyNames = new ArrayList<>();

        propertyNames.add(OpenMetadataProperty.QUALIFIED_NAME.name);

        EntityDetail governanceActionTypeEntity = this.getEntityByValue(userId,
                                                                        governanceActionTypeQualifiedName,
                                                                        qualifiedNameParameterName,
                                                                        OpenMetadataType.GOVERNANCE_ACTION_TYPE.typeGUID,
                                                                        OpenMetadataType.GOVERNANCE_ACTION_TYPE.typeName,
                                                                        propertyNames,
                                                                        null,
                                                                        null,
                                                                        SequencingOrder.CREATION_DATE_RECENT,
                                                                        null,
                                                                        false,
                                                                        false,
                                                                        effectiveTime,
                                                                        methodName);

        if (governanceActionTypeEntity != null)
        {
            return prepareEngineActionFromType(userId,
                                               governanceActionTypeEntity,
                                               startTime,
                                               requestParameters,
                                               actionSourceGUIDs,
                                               actionCauseGUIDs,
                                               actionTargets,
                                               governanceActionTypeQualifiedName,
                                               originatorServiceName,
                                               originatorEngineName,
                                               iscQualifiedName,
                                               defaultZoneMembership,
                                               methodName);
        }
        else
        {
            throw new InvalidParameterException(GenericHandlersErrorCode.UNKNOWN_GOVERNANCE_ACTION_TYPE.getMessageDefinition(governanceActionTypeQualifiedName),
                                                this.getClass().getName(),
                                                methodName,
                                                qualifiedNameParameterName);
        }
    }


    /**
     * Take the supplied request parameters and combine them with the definitions from the GovernanceActionExecutor relationship.
     *
     * @param governanceActionExecutorRelationship relationship with the properties to use
     * @param suppliedRequestParameters request parameters from either the governance action or the caller.
     * @return request parameters to pass to the governance service via the engine action.
     */
    private Map<String,String> getExecutorRequestParameters(Relationship        governanceActionExecutorRelationship,
                                                            Map<String, String> suppliedRequestParameters)
    {
        final String methodName = "getExecutorRequestParameters";

        Map<String, String> executorsRequestParameters = repositoryHelper.getStringMapFromProperty(serviceName,
                                                                                                   OpenMetadataProperty.REQUEST_PARAMETERS.name,
                                                                                                   governanceActionExecutorRelationship.getProperties(),
                                                                                                   methodName);

        if (executorsRequestParameters == null)
        {
            executorsRequestParameters = new HashMap<>();
        }

        if (suppliedRequestParameters != null)
        {
            executorsRequestParameters.putAll(suppliedRequestParameters);
        }

        Map<String, String> requestParameterMap = repositoryHelper.getStringMapFromProperty(serviceName,
                                                                                            OpenMetadataProperty.REQUEST_PARAMETER_MAP.name,
                                                                                            governanceActionExecutorRelationship.getProperties(),
                                                                                            methodName);

        if (requestParameterMap != null)
        {
            Map<String, String> mappedRequestParameters = new HashMap<>();

            for (String requestParameterName : executorsRequestParameters.keySet())
            {
                if (requestParameterName != null)
                {
                    if (requestParameterMap.containsKey(requestParameterName))
                    {
                        String newRequestParameterName = requestParameterMap.get(requestParameterName);

                        mappedRequestParameters.put(newRequestParameterName, executorsRequestParameters.get(requestParameterName));
                    }
                    else
                    {
                        mappedRequestParameters.put(requestParameterName, executorsRequestParameters.get(requestParameterName));
                    }
                }
            }

            executorsRequestParameters = mappedRequestParameters;
        }

        List<String> requestParameterFilter = repositoryHelper.getStringArrayProperty(serviceName,
                                                                                      OpenMetadataProperty.REQUEST_PARAMETER_FILTER.name,
                                                                                      governanceActionExecutorRelationship.getProperties(),
                                                                                      methodName);

        if (requestParameterFilter != null)
        {
            Map<String, String> filteredRequestParameters = new HashMap<>();

            for (String requestParameterName : executorsRequestParameters.keySet())
            {
                if ((requestParameterName != null) && (! requestParameterFilter.contains(requestParameterName)))
                {
                    filteredRequestParameters.put(requestParameterName, executorsRequestParameters.get(requestParameterName));
                }
            }

            executorsRequestParameters = filteredRequestParameters;
        }

        if (executorsRequestParameters.isEmpty())
        {
            executorsRequestParameters = null;
        }

        return executorsRequestParameters;
    }


    /**
     * Take the supplied action targets and combine them with the definitions from the GovernanceActionExecutor relationship.
     *
     * @param governanceActionExecutorRelationship relationship with the properties to use
     * @param suppliedTargetsForAction targets from either the governance action or the caller.
     * @return targets for action to pass to the governance service via the engine action.
     */
    private List<NewActionTarget> getExecutorTargetsForAction(Relationship          governanceActionExecutorRelationship,
                                                              List<NewActionTarget> suppliedTargetsForAction)
    {
        final String methodName = "getExecutorTargetsForAction";

        if ((suppliedTargetsForAction == null) || (suppliedTargetsForAction.isEmpty()))
        {
            return suppliedTargetsForAction;
        }

        Map<String, String> actionTargetMap = repositoryHelper.getStringMapFromProperty(serviceName,
                                                                                        OpenMetadataProperty.ACTION_TARGET_MAP.name,
                                                                                        governanceActionExecutorRelationship.getProperties(),
                                                                                        methodName);

        if (actionTargetMap != null)
        {
            /*
             * Each action target is renamed at most once, and only if the map names it.  (This used to give
             * every named action target the new name from each entry in the map, so a map with one entry
             * renamed all the action targets and a map with several left them all with the same name.)
             */
            for (NewActionTarget newActionTarget : suppliedTargetsForAction)
            {
                if ((newActionTarget != null) && (newActionTarget.getActionTargetName() != null))
                {
                    String mappedActionTargetName = actionTargetMap.get(newActionTarget.getActionTargetName());

                    if (mappedActionTargetName != null)
                    {
                        newActionTarget.setActionTargetName(mappedActionTargetName);
                    }
                }
            }
        }

        List<String> actionTargetFilter = repositoryHelper.getStringArrayProperty(serviceName,
                                                                                  OpenMetadataProperty.ACTION_TARGET_FILTER.name,
                                                                                  governanceActionExecutorRelationship.getProperties(),
                                                                                  methodName);

        if (actionTargetFilter != null)
        {
            List<NewActionTarget> filteredTargetsForAction = new ArrayList<>();

            for (NewActionTarget newActionTarget : suppliedTargetsForAction)
            {
                if (newActionTarget != null)
                {
                    if ((newActionTarget.getActionTargetName() == null) || (! actionTargetFilter.contains(newActionTarget.getActionTargetName())))
                    {
                        filteredTargetsForAction.add(newActionTarget);
                    }
                }
            }

            return filteredTargetsForAction;
        }

        return suppliedTargetsForAction;
    }



    /**
     * Prepare an engine action to run a single governance action type.  The governance action type is used as a
     * template to set up the engine action.
     *
     * @param userId caller's userId
     * @param governanceActionTypeEntity entity to create engine action from
     * @param suppliedStartTime has the caller requested a start time?
     * @param initialRequestParameters request parameters  from the caller
     * @param actionSourceGUIDs identifiers of the request sources
     * @param actionCauseGUIDs identifiers of the request causes
     * @param callersActionTargets action targets for the engine action supplied by the caller
     * @param requestSourceName name of calling source
     * @param originatorServiceName unique identifier of the originator - typically an ActorProfile or Process such as a GovernanceService.
     * @param originatorEngineName optional unique name of the governance engine (if initiated by a governance engine)
     * @param iscQualifiedName unique identifier of the information supply chain
     * @param defaultZoneMembership governance zones for the elements created by the governance service(s)
     * @param methodName calling method
     * @return unique identifier of the prepared engine action
     * @throws InvalidParameterException null qualified name
     * @throws UserNotAuthorizedException this governance service is not authorized to create a governance action
     * @throws PropertyServerException a problem with the metadata store
     */
    private String prepareEngineActionFromType(String                userId,
                                               EntityDetail          governanceActionTypeEntity,
                                               Date                  suppliedStartTime,
                                               Map<String, String>   initialRequestParameters,
                                               List<String>          actionSourceGUIDs,
                                               List<String>          actionCauseGUIDs,
                                               List<NewActionTarget> callersActionTargets,
                                               String                requestSourceName,
                                               String                originatorServiceName,
                                               String                originatorEngineName,
                                               String                iscQualifiedName,
                                               List<String>          defaultZoneMembership,
                                               String                methodName) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        final String guidParameterName = "governanceActionTypeEntity.getGUID()";

        /*
         * Extract interesting properties from the governance action type entity.
         */
        String governanceActionTypeName = repositoryHelper.getStringProperty(serviceName,
                                                                             OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                             governanceActionTypeEntity.getProperties(),
                                                                             methodName);
        int domainIdentifier = repositoryHelper.getIntProperty(serviceName,
                                                               OpenMetadataProperty.DOMAIN_IDENTIFIER.name,
                                                               governanceActionTypeEntity.getProperties(),
                                                               methodName);
        String displayName = repositoryHelper.getStringProperty(serviceName,
                                                                OpenMetadataProperty.DISPLAY_NAME.name,
                                                                governanceActionTypeEntity.getProperties(),
                                                                methodName);
        String description = repositoryHelper.getStringProperty(serviceName,
                                                                OpenMetadataProperty.DESCRIPTION.name,
                                                                governanceActionTypeEntity.getProperties(),
                                                                methodName);

        int waitTime = repositoryHelper.getIntProperty(serviceName,
                                                       OpenMetadataProperty.WAIT_TIME.name,
                                                       governanceActionTypeEntity.getProperties(),
                                                       methodName);

        Date requestedStartDate = suppliedStartTime;

        if (suppliedStartTime == null)
        {
            /*
             * waitTime is in minutes.  It used to be multiplied by 1000, which made it seconds, so a step
             * configured to wait five minutes started after five seconds.
             */
            long startTime  = new Date().getTime() + (waitTime * 60000L);

            requestedStartDate = new Date(startTime);
        }

        int startFrom = 0;

        /*
         * It is possible that action targets are predefined for the governance action.
         */
        List<Relationship> targetsForAction = repositoryHandler.getRelationshipsByType(userId,
                                                                                       governanceActionTypeEntity,
                                                                                       OpenMetadataType.GOVERNANCE_ACTION_TYPE.typeName,
                                                                                       OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeGUID,
                                                                                       OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeName,
                                                                                       2,
                                                                                       null,
                                                                                       null,
                                                                                       SequencingOrder.CREATION_DATE_RECENT,
                                                                                       null,
                                                                                       false,
                                                                                       false,
                                                                                       startFrom,
                                                                                       invalidParameterHandler.getMaxPagingSize(),
                                                                                       new Date(),
                                                                                       methodName);

        List<NewActionTarget> newTargetsForAction = new ArrayList<>();

        if (callersActionTargets != null)
        {
            newTargetsForAction.addAll(callersActionTargets);
        }

        while (targetsForAction != null)
        {
            for (Relationship targetForAction : targetsForAction)
            {
                if (targetForAction != null)
                {
                    this.addPredefinedActionTarget(userId, targetForAction, governanceActionTypeEntity, newTargetsForAction, methodName);
                }
            }

            startFrom = startFrom + invalidParameterHandler.getMaxPagingSize();
            targetsForAction = repositoryHandler.getRelationshipsByType(userId,
                                                                        governanceActionTypeEntity,
                                                                        OpenMetadataType.GOVERNANCE_ACTION_TYPE.typeName,
                                                                        OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeGUID,
                                                                        OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeName,
                                                                        2,
                                                                        null,
                                                                        null,
                                                                        SequencingOrder.CREATION_DATE_RECENT,
                                                                        null,
                                                                        false,
                                                                        false,
                                                                        startFrom,
                                                                        invalidParameterHandler.getMaxPagingSize(),
                                                                        new Date(),
                                                                        methodName);
        }

        if (newTargetsForAction.isEmpty())
        {
            newTargetsForAction = null;
        }

        /*
         * Locate the governance engine (via the GovernanceActionExecutor relationship)
         */
        Relationship governanceActionExecutorRelationship = repositoryHandler.getUniqueRelationshipByType(userId,
                                                                                                          governanceActionTypeEntity.getGUID(),
                                                                                                          OpenMetadataType.GOVERNANCE_ACTION_TYPE.typeName,
                                                                                                          true,
                                                                                                          OpenMetadataType.GOVERNANCE_ACTION_EXECUTOR_RELATIONSHIP.typeGUID,
                                                                                                          OpenMetadataType.GOVERNANCE_ACTION_EXECUTOR_RELATIONSHIP.typeName,
                                                                                                          null,
                                                                                                          null,
                                                                                                          SequencingOrder.CREATION_DATE_RECENT,
                                                                                                          null,
                                                                                                          false,
                                                                                                          false,
                                                                                                          null,
                                                                                                          methodName);

        if (governanceActionExecutorRelationship == null)
        {
            throw new InvalidParameterException(GenericHandlersErrorCode.UNKNOWN_EXECUTOR.getMessageDefinition(governanceActionTypeEntity.getGUID(),
                                                                                                               OpenMetadataType.GOVERNANCE_ACTION_EXECUTOR_RELATIONSHIP.typeName),
                                                this.getClass().getName(),
                                                methodName,
                                                guidParameterName);
        }


        String governanceEngineName = repositoryHelper.getStringProperty(serviceName,
                                                                         OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                         governanceActionExecutorRelationship.getEntityTwoProxy().getUniqueProperties(),
                                                                         methodName);
        String requestType = repositoryHelper.getStringProperty(serviceName,
                                                                OpenMetadataProperty.REQUEST_TYPE.name,
                                                                governanceActionExecutorRelationship.getProperties(),
                                                                methodName);

        Map<String, String> executorsRequestParameters = this.getExecutorRequestParameters(governanceActionExecutorRelationship, initialRequestParameters);

        String engineActionGUID = createEngineAction(userId,
                                                     governanceActionTypeName + "::" + UUID.randomUUID(),
                                                     domainIdentifier,
                                                     displayName,
                                                     description,
                                                     actionSourceGUIDs,
                                                     actionCauseGUIDs,
                                                     this.getExecutorTargetsForAction(governanceActionExecutorRelationship, newTargetsForAction),
                                                     null,
                                                     null,
                                                     requestedStartDate,
                                                     governanceEngineName,
                                                     userId,
                                                     requestType,
                                                     executorsRequestParameters,
                                                     governanceActionTypeEntity.getGUID(),
                                                     governanceActionTypeName,
                                                     null,
                                                     null,
                                                     iscQualifiedName,
                                                     null,
                                                     null,
                                                     defaultZoneMembership,
                                                     methodName);


        if (engineActionGUID != null)
        {
            /*
             * Start the engine action running if all conditions are satisfied.
             */
            runEngineActionIfReady(userId,
                                   engineActionGUID,
                                   governanceActionTypeName + "::" + UUID.randomUUID(),
                                   null,
                                   requestedStartDate,
                                   governanceEngineName,
                                   requestType,
                                   executorsRequestParameters,
                                   governanceActionTypeName,
                                   requestSourceName,
                                   methodName);

            return engineActionGUID;
        }

        return null;
    }


    /**
     * Using the named governance action process as a template, initiate a chain of engine actions.
     *
     * @param userId caller's userId
     * @param processQualifiedName unique name to give this governance action process
     * @param actionSourceGUIDs  request source elements for the resulting engine action
     * @param actionCauseGUIDs  request source elements for the resulting engine action
     * @param callersActionTargets list of action target names to GUIDs for the resulting engine action
     * @param callersRequestParameters initial set of request parameters from the caller
     * @param requestedStartDate future start time or null for "as soon as possible"
     * @param originatorServiceName unique identifier of the originator - typically an ActorProfile or Process such as a GovernanceService.
     * @param originatorEngineName optional unique name of the governance engine (if initiated by a governance engine).
     * @param iscQualifiedName unique name of the integration service that initiated the governance action
     * @param defaultZoneMembership governance zones for the elements created by the governance service(s)
     * @param methodName calling method
     *
     * @return unique identifier of the governance action process instance
     * @throws InvalidParameterException null qualified name
     * @throws UserNotAuthorizedException this governance service is not authorized to create a governance action
     * @throws PropertyServerException a problem with the metadata store
     */
    public String initiateGovernanceActionProcess(String                userId,
                                                  String                processQualifiedName,
                                                  List<String>          actionSourceGUIDs,
                                                  List<String>          actionCauseGUIDs,
                                                  List<NewActionTarget> callersActionTargets,
                                                  Map<String, String>   callersRequestParameters,
                                                  Date                  requestedStartDate,
                                                  String                originatorServiceName,
                                                  String                originatorEngineName,
                                                  String                iscQualifiedName,
                                                  List<String>          defaultZoneMembership,
                                                  String                methodName) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException
    {
        final String qualifiedNameParameterName  = "processQualifiedName";
        final String governanceActionProcessGUIDParameterName  = "governanceActionProcessEntity.getGUID()";
        final String governanceActionProcessInstanceGUIDParameterName  = "governanceActionProcessInstanceGUID";
        final String governanceActionProcessStepGUIDParameterName  = "governanceActionProcessFlowRelationship.getEntityTwoProxy().getGUID()";
        final String engineActionGUIDParameterName = "engineActionGUID";

        /*
         * Effective time is set to "now" so that the process definition that is active now is
         * used.
         */
        Date effectiveTime = new Date();

        List<String> propertyNames = new ArrayList<>();

        propertyNames.add(OpenMetadataProperty.QUALIFIED_NAME.name);

        EntityDetail governanceActionProcessEntity = this.getEntityByValue(userId,
                                                                           processQualifiedName,
                                                                           OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                           OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeGUID,
                                                                           OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName,
                                                                           propertyNames,
                                                                           null,
                                                                           null,
                                                                           SequencingOrder.CREATION_DATE_RECENT,
                                                                           null,
                                                                           false,
                                                                           false,
                                                                           effectiveTime,
                                                                           methodName);

        if (governanceActionProcessEntity != null)
        {
            Relationship governanceActionFlowRelationship = repositoryHandler.getUniqueRelationshipByType(userId,
                                                                                                          governanceActionProcessEntity.getGUID(),
                                                                                                          OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName,
                                                                                                          true,
                                                                                                          OpenMetadataType.GOVERNANCE_ACTION_PROCESS_FLOW_RELATIONSHIP.typeGUID,
                                                                                                          OpenMetadataType.GOVERNANCE_ACTION_PROCESS_FLOW_RELATIONSHIP.typeName,
                                                                                                          null,
                                                                                                          null,
                                                                                                          SequencingOrder.CREATION_DATE_RECENT,
                                                                                                          null,
                                                                                                          false,
                                                                                                          false,
                                                                                                          effectiveTime,
                                                                                                          methodName);

            if (governanceActionFlowRelationship != null)
            {
                String governanceActionProcessStepGUID = governanceActionFlowRelationship.getEntityTwoProxy().getGUID();

                String guard = repositoryHelper.getStringProperty(serviceName,
                                                                  OpenMetadataProperty.GUARD.name,
                                                                  governanceActionFlowRelationship.getProperties(),
                                                                  methodName);

                Map<String,String> additionalRequestParameters = repositoryHelper.getStringMapFromProperty(serviceName,
                                                                                                           OpenMetadataProperty.REQUEST_PARAMETERS.name,
                                                                                                           governanceActionFlowRelationship.getProperties(),
                                                                                                           methodName);
                Map<String, String> combinedRequestParameters = new HashMap<>();

                if (additionalRequestParameters != null)
                {
                    combinedRequestParameters.putAll(additionalRequestParameters);
                }

                if (callersRequestParameters != null)
                {
                    combinedRequestParameters.putAll(callersRequestParameters);
                }

                if (combinedRequestParameters.isEmpty())
                {
                    combinedRequestParameters = null;
                }

                /*
                 * Combine the action targets from the caller with any attached to the process
                 */
                List<NewActionTarget> newTargetsForAction = new ArrayList<>();
                int                   startFrom = 0;

                /*
                 * Add the caller's action targets first.
                 */
                if (callersActionTargets != null)
                {
                    newTargetsForAction.addAll(callersActionTargets);
                }

                /*
                 * Add any targets for action that are associated with the process.
                 */
                List<Relationship> targetsForAction = repositoryHandler.getRelationshipsByType(userId,
                                                                                               governanceActionProcessEntity,
                                                                                               OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName,
                                                                                               OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeGUID,
                                                                                               OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeName,
                                                                                               2,
                                                                                               null,
                                                                                               null,
                                                                                               SequencingOrder.CREATION_DATE_RECENT,
                                                                                               null,
                                                                                               false,
                                                                                               false,
                                                                                               startFrom,
                                                                                               invalidParameterHandler.getMaxPagingSize(),
                                                                                               new Date(),
                                                                                               methodName);

                while (targetsForAction != null)
                {
                    for (Relationship targetForAction : targetsForAction)
                    {
                        if (targetForAction != null)
                        {
                            this.addPredefinedActionTarget(userId, targetForAction, governanceActionProcessEntity, newTargetsForAction, methodName);
                        }
                    }

                    startFrom = startFrom + invalidParameterHandler.getMaxPagingSize();
                    targetsForAction = repositoryHandler.getRelationshipsByType(userId,
                                                                                governanceActionProcessEntity,
                                                                                OpenMetadataType.GOVERNANCE_ACTION_PROCESS.typeName,
                                                                                OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeGUID,
                                                                                OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeName,
                                                                                2,
                                                                                null,
                                                                                null,
                                                                                SequencingOrder.CREATION_DATE_RECENT,
                                                                                null,
                                                                                false,
                                                                                false,
                                                                                startFrom,
                                                                                invalidParameterHandler.getMaxPagingSize(),
                                                                                new Date(),
                                                                                methodName);
                }

                if (newTargetsForAction.isEmpty())
                {
                    newTargetsForAction = null;
                }

                /*
                 * Create a process instance for this run of the process.  It starts in REQUESTED status and
                 * then follows the first engine action until that action is IN_PROGRESS - see
                 * updateEngineActionStatus.  Its start time is set at that point, not here, since this is only
                 * when the run was requested.
                 */
                Date processInstanceRequestedTime = new Date();

                String processInstanceQualifiedName = repositoryHelper.getStringProperty(serviceName,
                                                                                         OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                         governanceActionProcessEntity.getProperties(),
                                                                                         methodName) + "@" + processInstanceRequestedTime.getTime() + "::" + UUID.randomUUID();
                String processInstanceName = repositoryHelper.getStringProperty(serviceName,
                                                                                OpenMetadataProperty.DISPLAY_NAME.name,
                                                                                governanceActionProcessEntity.getProperties(),
                                                                                methodName) +  "@" + processInstanceRequestedTime;
                ProcessBuilder processBuilder = new ProcessBuilder(OpenMetadataType.GOVERNANCE_ACTION_PROCESS_INSTANCE.typeGUID,
                                                                   OpenMetadataType.GOVERNANCE_ACTION_PROCESS_INSTANCE.typeName,
                                                                   processInstanceQualifiedName,
                                                                   processInstanceName,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   (Date) null,
                                                                   (Date) null,
                                                                   repositoryHelper,
                                                                   serviceName,
                                                                   serverName);

                processBuilder.setActivityProperties(processInstanceRequestedTime,
                                                     requestedStartDate,
                                                     ActivityStatus.REQUESTED);

                String processInstanceGUID = this.createBeanInRepository(userId,
                                                                         null,
                                                                         null,
                                                                         OpenMetadataType.GOVERNANCE_ACTION_PROCESS_INSTANCE.typeGUID,
                                                                         OpenMetadataType.GOVERNANCE_ACTION_PROCESS_INSTANCE.typeName,
                                                                         processBuilder,
                                                                         false,
                                                                         governanceActionProcessEntity.getGUID(),
                                                                         null,
                                                                         new Date(),
                                                                         methodName);

                this.uncheckedLinkElementToElement(userId,
                                                   null,
                                                   null,
                                                   processInstanceGUID,
                                                   governanceActionProcessInstanceGUIDParameterName,
                                                   governanceActionProcessEntity.getGUID(),
                                                   governanceActionProcessGUIDParameterName,
                                                   OpenMetadataType.GOVERNED_BY_RELATIONSHIP.typeGUID,
                                                   null,
                                                   methodName);

                String engineActionGUID = prepareEngineActionFromProcessStep(userId,
                                                                             processInstanceGUID,
                                                                             governanceActionProcessStepGUID,
                                                                             governanceActionProcessStepGUIDParameterName,
                                                                             guard,
                                                                             false,
                                                                             requestedStartDate,
                                                                             null,
                                                                             iscQualifiedName,
                                                                             userId,
                                                                             combinedRequestParameters,
                                                                             actionSourceGUIDs,
                                                                             actionCauseGUIDs,
                                                                             newTargetsForAction,
                                                                             processInstanceQualifiedName,
                                                                             processQualifiedName,
                                                                             originatorServiceName,
                                                                             originatorEngineName,
                                                                             defaultZoneMembership,
                                                                             methodName);

                if (engineActionGUID != null)
                {
                    this.uncheckedLinkElementToElement(userId,
                                                       null,
                                                       null,
                                                       processInstanceGUID,
                                                       governanceActionProcessInstanceGUIDParameterName,
                                                       engineActionGUID,
                                                       engineActionGUIDParameterName,
                                                       OpenMetadataType.ACTION_REQUESTER_RELATIONSHIP.typeGUID,
                                                       repositoryHelper.addStringPropertyToInstance(serviceName,
                                                                                                    null,
                                                                                                    OpenMetadataProperty.ISC_QUALIFIED_NAME.name,
                                                                                                    iscQualifiedName,
                                                                                                    methodName),
                                                       methodName);
                }

                return processInstanceGUID;
            }
            else
            {
                throw new InvalidParameterException(GenericHandlersErrorCode.NO_PROCESS_IMPLEMENTATION.getMessageDefinition(processQualifiedName),
                                                    this.getClass().getName(),
                                                    methodName,
                                                    qualifiedNameParameterName);
            }
        }
        else
        {
            throw new InvalidParameterException(GenericHandlersErrorCode.UNKNOWN_PROCESS.getMessageDefinition(processQualifiedName),
                                                this.getClass().getName(),
                                                methodName,
                                                qualifiedNameParameterName);
        }
    }


    /**
     * Prepare the next engine action to follow-on from the previous request.  It may not run immediately if
     * there are outstanding guards to be generated by other steps in the process.
     *
     * @param userId caller's userId
     * @param anchorGUID the unique identifier of the first engine action in the governance action process (if any)
     * @param governanceActionProcessStepGUID unique identifier of the governance action process step
     * @param governanceActionProcessStepGUIDParameterName parameter supplying governanceActionProcessStepGUID
     * @param guard guard that triggered this action
     * @param mandatoryGuard is this guard mandatory?
     * @param suppliedStartTime has the caller requested a start time?
     * @param previousEngineActionGUID unique identifier of the previous engine action
     * @param iscQualifiedName unique name of the integration service that initiated the governance action
     * @param requesterUserId original requesting user
     * @param initialRequestParameters request parameters  from the caller
     * @param actionSourceGUIDs identifiers of the request sources
     * @param actionCauseGUIDs identifiers of the request causes
     * @param callersActionTargets action targets for the next governance action
     * @param processName name of process this is a part of
     * @param requestSourceName name of calling source
     * @param originatorServiceName unique identifier of the originator - typically an ActorProfile or Process such as a GovernanceService.
     * @param originatorEngineName optional unique name of the governance engine (if initiated by a governance engine)
     * @param defaultZoneMembership governance zones for the elements created by the governance service(s)
     * @param methodName calling method
     * @return unique identifier of the prepared governance action
     * @throws InvalidParameterException null qualified name
     * @throws UserNotAuthorizedException this governance service is not authorized to create a governance action
     * @throws PropertyServerException a problem with the metadata store
     */
    private String prepareEngineActionFromProcessStep(String                userId,
                                                      String                anchorGUID,
                                                      String                governanceActionProcessStepGUID,
                                                      String                governanceActionProcessStepGUIDParameterName,
                                                      String                guard,
                                                      boolean               mandatoryGuard,
                                                      Date                  suppliedStartTime,
                                                      String                previousEngineActionGUID,
                                                      String                iscQualifiedName,
                                                      String                requesterUserId,
                                                      Map<String, String>   initialRequestParameters,
                                                      List<String>          actionSourceGUIDs,
                                                      List<String>          actionCauseGUIDs,
                                                      List<NewActionTarget> callersActionTargets,
                                                      String                processName,
                                                      String                requestSourceName,
                                                      String                originatorServiceName,
                                                      String                originatorEngineName,
                                                      List<String>          defaultZoneMembership,
                                                      String                methodName) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        Relationship governanceActionProcessStepExecutorRelationship = repositoryHandler.getUniqueRelationshipByType(userId,
                                                                                                                     governanceActionProcessStepGUID,
                                                                                                                     OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName,
                                                                                                                     true,
                                                                                                                     OpenMetadataType.GOVERNANCE_ACTION_EXECUTOR_RELATIONSHIP.typeGUID,
                                                                                                                     OpenMetadataType.GOVERNANCE_ACTION_EXECUTOR_RELATIONSHIP.typeName,
                                                                                                                     null,
                                                                                                                     null,
                                                                                                                     SequencingOrder.CREATION_DATE_RECENT,
                                                                                                                     null,
                                                                                                                     false,
                                                                                                                     false,
                                                                                                                     null,
                                                                                                                     methodName);

        if (governanceActionProcessStepExecutorRelationship == null)
        {
            throw new InvalidParameterException(GenericHandlersErrorCode.UNKNOWN_EXECUTOR.getMessageDefinition(governanceActionProcessStepGUID,
                                                                                                               OpenMetadataType.GOVERNANCE_ACTION_EXECUTOR_RELATIONSHIP.typeName),
                                                this.getClass().getName(),
                                                methodName,
                                                governanceActionProcessStepGUIDParameterName);
        }

        EntityDetail governanceActionProcessStepEntity = this.getEntityFromRepository(userId,
                                                                                      governanceActionProcessStepGUID,
                                                                                      governanceActionProcessStepGUIDParameterName,
                                                                                      OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName,
                                                                                      null,
                                                                                      null,
                                                                                      false,
                                                                                      false,
                                                                                      null,
                                                                                      methodName);

        boolean ignoreMultipleTriggers = repositoryHelper.getBooleanProperty(serviceName,
                                                                             OpenMetadataProperty.IGNORE_MULTIPLE_TRIGGERS.name,
                                                                             governanceActionProcessStepEntity.getProperties(),
                                                                             methodName);

        String governanceActionProcessStepName = repositoryHelper.getStringProperty(serviceName,
                                                                                    OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                    governanceActionProcessStepEntity.getProperties(),
                                                                                    methodName);
        int domainIdentifier = repositoryHelper.getIntProperty(serviceName,
                                                               OpenMetadataProperty.DOMAIN_IDENTIFIER.name,
                                                               governanceActionProcessStepEntity.getProperties(),
                                                               methodName);
        String displayName = repositoryHelper.getStringProperty(serviceName,
                                                                OpenMetadataProperty.DISPLAY_NAME.name,
                                                                governanceActionProcessStepEntity.getProperties(),
                                                                methodName);
        String description = repositoryHelper.getStringProperty(serviceName,
                                                                OpenMetadataProperty.DESCRIPTION.name,
                                                                governanceActionProcessStepEntity.getProperties(),
                                                                methodName);

        int waitTime = repositoryHelper.getIntProperty(serviceName,
                                                       OpenMetadataProperty.WAIT_TIME.name,
                                                       governanceActionProcessStepEntity.getProperties(),
                                                       methodName);

        Date requestedStartDate = suppliedStartTime;

        if (suppliedStartTime == null)
        {
            /*
             * waitTime is in minutes.  It used to be multiplied by 1000, which made it seconds, so a step
             * configured to wait five minutes started after five seconds.
             */
            long startTime  = new Date().getTime() + (waitTime * 60000L);

            requestedStartDate = new Date(startTime);
        }

        List<String> receivedGuards = null;

        if (guard != null)
        {
            receivedGuards = new ArrayList<>();

            receivedGuards.add(guard);
        }

        String governanceEngineName = repositoryHelper.getStringProperty(serviceName,
                                                                         OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                         governanceActionProcessStepExecutorRelationship.getEntityTwoProxy().getUniqueProperties(),
                                                                         methodName);
        String requestType = repositoryHelper.getStringProperty(serviceName,
                                                                OpenMetadataProperty.REQUEST_TYPE.name,
                                                                governanceActionProcessStepExecutorRelationship.getProperties(),
                                                                methodName);

        Map<String, String> requestParameters = this.getExecutorRequestParameters(governanceActionProcessStepExecutorRelationship,
                                                                                  initialRequestParameters);

        List<NewActionTarget> newTargetsForAction = new ArrayList<>();
        int                   startFrom = 0;

        /*
         * Add the caller's action targets first.
         */
        if (callersActionTargets != null)
        {
            newTargetsForAction.addAll(callersActionTargets);
        }

        /*
         * Add any targets for action that are associated with the process.
         */
        List<Relationship> targetsForAction;
        if (previousEngineActionGUID != null)
        {
            targetsForAction = repositoryHandler.getRelationshipsByType(userId,
                                                                        previousEngineActionGUID,
                                                                        OpenMetadataType.ENGINE_ACTION.typeName,
                                                                        OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeGUID,
                                                                        OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeName,
                                                                        2,
                                                                        null,
                                                                        null,
                                                                        SequencingOrder.CREATION_DATE_RECENT,
                                                                        null,
                                                                        false,
                                                                        false,
                                                                        startFrom,
                                                                        invalidParameterHandler.getMaxPagingSize(),
                                                                        new Date(),
                                                                        methodName);

            while (targetsForAction != null)
            {
                for (Relationship targetForAction : targetsForAction)
                {
                    if (targetForAction != null)
                    {
                        NewActionTarget newActionTarget = new NewActionTarget();

                        newActionTarget.setActionTargetName(repositoryHelper.getStringProperty(serviceName,
                                                                                               OpenMetadataProperty.ACTION_TARGET_NAME.name,
                                                                                               targetForAction.getProperties(),
                                                                                               methodName));
                        newActionTarget.setActionTargetGUID(targetForAction.getEntityTwoProxy().getGUID());
                        newActionTarget.setConnectionName(repositoryHelper.getStringProperty(serviceName,
                                                                                             OpenMetadataProperty.CONNECTION_NAME.name,
                                                                                             targetForAction.getProperties(),
                                                                                             methodName));

                        newTargetsForAction.add(newActionTarget);
                    }
                }

                startFrom        = startFrom + invalidParameterHandler.getMaxPagingSize();
                targetsForAction = repositoryHandler.getRelationshipsByType(userId,
                                                                            previousEngineActionGUID,
                                                                            OpenMetadataType.ENGINE_ACTION.typeName,
                                                                            OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeGUID,
                                                                            OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeName,
                                                                            2,
                                                                            null,
                                                                            null,
                                                                            SequencingOrder.CREATION_DATE_RECENT,
                                                                            null,
                                                                            false,
                                                                            false,
                                                                            startFrom,
                                                                            invalidParameterHandler.getMaxPagingSize(),
                                                                            new Date(),
                                                                            methodName);
            }
        }

        /*
         * It is possible that action targets are also predefined for the governance action process step.
         */
        startFrom = 0;
        targetsForAction = repositoryHandler.getRelationshipsByType(userId,
                                                                    governanceActionProcessStepEntity,
                                                                    OpenMetadataType.GOVERNANCE_ACTION_TYPE.typeName,
                                                                    OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeGUID,
                                                                    OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeName,
                                                                    2,
                                                                    null,
                                                                    null,
                                                                    SequencingOrder.CREATION_DATE_RECENT,
                                                                    null,
                                                                    false,
                                                                    false,
                                                                    startFrom,
                                                                    invalidParameterHandler.getMaxPagingSize(),
                                                                    new Date(),
                                                                    methodName);

        while (targetsForAction != null)
        {
            for (Relationship targetForAction : targetsForAction)
            {
                if (targetForAction != null)
                {
                    this.addPredefinedActionTarget(userId, targetForAction, governanceActionProcessStepEntity, newTargetsForAction, methodName);
                }
            }

            startFrom = startFrom + invalidParameterHandler.getMaxPagingSize();
            targetsForAction = repositoryHandler.getRelationshipsByType(userId,
                                                                        governanceActionProcessStepEntity,
                                                                        OpenMetadataType.GOVERNANCE_ACTION_TYPE.typeName,
                                                                        OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeGUID,
                                                                        OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeName,
                                                                        2,
                                                                        null,
                                                                        null,
                                                                        SequencingOrder.CREATION_DATE_RECENT,
                                                                        null,
                                                                        false,
                                                                        false,
                                                                        startFrom,
                                                                        invalidParameterHandler.getMaxPagingSize(),
                                                                        new Date(),
                                                                        methodName);
        }

        if (newTargetsForAction.isEmpty())
        {
            newTargetsForAction = null;
        }

        List<String> mandatoryGuards = this.getMandatoryGuards(userId, governanceActionProcessStepGUID);

        String engineActionGUID = getEngineActionForProcessStep(userId,
                                                                governanceActionProcessStepName + "::" + UUID.randomUUID(),
                                                                domainIdentifier,
                                                                displayName,
                                                                description,
                                                                actionSourceGUIDs,
                                                                actionCauseGUIDs,
                                                                newTargetsForAction,
                                                                mandatoryGuards,
                                                                ignoreMultipleTriggers,
                                                                receivedGuards,
                                                                requestedStartDate,
                                                                governanceEngineName,
                                                                requesterUserId,
                                                                requestType,
                                                                requestParameters,
                                                                governanceActionProcessStepGUID,
                                                                governanceActionProcessStepName,
                                                                anchorGUID,
                                                                processName,
                                                                iscQualifiedName,
                                                                requestSourceName,
                                                                originatorServiceName,
                                                                originatorEngineName,
                                                                defaultZoneMembership,
                                                                methodName);


        if ((engineActionGUID != null) && (previousEngineActionGUID != null))
        {
            /*
             * Link the next engine action to the previous one
             */
            InstanceProperties nextEngineActionProperties = repositoryHelper.addStringPropertyToInstance(serviceName,
                                                                                                         null,
                                                                                                         OpenMetadataProperty.GUARD.name,
                                                                                                         guard,
                                                                                                         methodName);

            nextEngineActionProperties = repositoryHelper.addBooleanPropertyToInstance(serviceName,
                                                                                       nextEngineActionProperties,
                                                                                       OpenMetadataProperty.MANDATORY_GUARD.name,
                                                                                       mandatoryGuard,
                                                                                       methodName);

            nextEngineActionProperties = repositoryHelper.addStringPropertyToInstance(serviceName,
                                                                                       nextEngineActionProperties,
                                                                                       OpenMetadataProperty.ISC_QUALIFIED_NAME.name,
                                                                                       iscQualifiedName,
                                                                                       methodName);

            repositoryHandler.createRelationship(userId,
                                                 OpenMetadataType.CONTROL_FLOW_RELATIONSHIP.typeGUID,
                                                 null,
                                                 null,
                                                 previousEngineActionGUID,
                                                 engineActionGUID,
                                                 nextEngineActionProperties,
                                                 methodName);
        }

        if (engineActionGUID != null)
        {
            /*
             * Start the engine action running if all conditions are satisfied.
             */
            runEngineActionIfReady(userId,
                                   engineActionGUID,
                                   governanceActionProcessStepName + "::" + UUID.randomUUID(),
                                   mandatoryGuards,
                                   requestedStartDate,
                                   governanceEngineName,
                                   requestType,
                                   requestParameters,
                                   governanceActionProcessStepName,
                                   requestSourceName,
                                   methodName);

            return engineActionGUID;
        }

        return null;
    }


    /**
     * Move the engine action in the metadata store to Approved which will trigger the governance service
     * associated with the supplied request type.  The engine action remains to act as a record
     * of the actions taken for auditing.
     *
     * @param userId caller's userId
     * @param engineActionGUID unique identifier of the engine action
     * @param qualifiedName unique identifier to give this engine action
     * @param mandatoryGuards list of guards that have to be received
     * @param startTime future start time or null for "as soon as possible"
     * @param governanceEngineName name of the governance engine that should execute the request
     * @param requestType request type to identify the governance service to run
     * @param requestParameters properties to pass to the governance service
     * @param governanceActionProcessStepName unique name of the governance action process step that initiated this engine action as part of
     *                                 a governance action process (or null if this is standalone engine action)
     * @param requestSourceName where did the request come from
     * @param methodName calling method
     *
     * @throws InvalidParameterException null qualified name
     * @throws UserNotAuthorizedException this governance service is not authorized to create an engine action
     * @throws PropertyServerException a problem with the metadata store
     */
    private void runEngineActionIfReady(String                userId,
                                        String                engineActionGUID,
                                        String                qualifiedName,
                                        List<String>          mandatoryGuards,
                                        Date                  startTime,
                                        String                governanceEngineName,
                                        String                requestType,
                                        Map<String, String>   requestParameters,
                                        String                governanceActionProcessStepName,
                                        String                requestSourceName,
                                        String                methodName) throws InvalidParameterException,
                                                                                     UserNotAuthorizedException,
                                                                                     PropertyServerException
    {
        /*
         * Gather details of the guards received from previously run governance actions.
         */
        List<Relationship> previousResults = repositoryHandler.getRelationshipsByType(userId,
                                                                                      engineActionGUID,
                                                                                      OpenMetadataType.ENGINE_ACTION.typeName,
                                                                                      OpenMetadataType.CONTROL_FLOW_RELATIONSHIP.typeGUID,
                                                                                      OpenMetadataType.CONTROL_FLOW_RELATIONSHIP.typeName,
                                                                                      1,
                                                                                      null,
                                                                                      null,
                                                                                      SequencingOrder.CREATION_DATE_RECENT,
                                                                                      null,
                                                                                      false,
                                                                                      false,
                                                                                      0,
                                                                                      0,
                                                                                      null,
                                                                                      methodName);
        List<String> receivedGuards = new ArrayList<>();

        if (previousResults != null)
        {
            /*
             * There are potential follow-on actions.  Need to loop though each one to evaluate if the output guards
             * permit it to execute.
             */
            for (Relationship previousResult : previousResults)
            {
                /*
                 * Make sure we are looking backwards through the process not forwards.
                 */
                if ((previousResult != null) && (! engineActionGUID.equals(previousResult.getEntityOneProxy().getGUID())))
                {
                    /*
                     * The guard property in the relationship must match one of the output guards, or it must be null
                     * to allow the engine action to proceed.
                     */
                    String guard = repositoryHelper.getStringProperty(serviceName,
                                                                      OpenMetadataProperty.GUARD.name,
                                                                      previousResult.getProperties(),
                                                                      methodName);

                    receivedGuards.add(guard);
                }
            }
        }

        if ((mandatoryGuards == null) || (mandatoryGuards.isEmpty()) || (new HashSet<>(receivedGuards).containsAll(mandatoryGuards)))
        {
            this.approveEngineAction(userId,
                                     engineActionGUID,
                                     qualifiedName,
                                     mandatoryGuards,
                                     receivedGuards,
                                     startTime,
                                     governanceEngineName,
                                     requestType,
                                     requestParameters,
                                     governanceActionProcessStepName,
                                     requestSourceName,
                                     methodName);
        }
    }



    /**
     * Move an engine action from REQUESTED state to APPROVED status and log an audit message to say that the engine action
     * is starting.
     *
     * @param userId caller's userId
     * @param engineActionGUID unique identifier of the engine action
     * @param qualifiedName unique identifier of this engine action
     * @param mandatoryGuards list of guards that must be received in order to proceed with the engine action
     * @param receivedGuards list of guards to initiate the engine action
     * @param startTime future start time or null for "as soon as possible"
     * @param governanceEngineName name of the governance engine that should execute the request
     * @param requestType request type to identify the governance service to run
     * @param requestParameters properties to pass to the governance service
     * @param governanceActionProcessStepName unique name of the governance action process step that initiated this engine action as part of
     *                                 a governance action process (or null if this is standalone engine action)
     * @param requestSourceName where did the request come from
     * @param methodName calling method
     *
     * @throws InvalidParameterException null qualified name
     * @throws UserNotAuthorizedException the caller is not authorized to create an engine action
     * @throws PropertyServerException a problem with the metadata store
     */
    public void   approveEngineAction(String                userId,
                                      String                engineActionGUID,
                                      String                qualifiedName,
                                      List<String>          mandatoryGuards,
                                      List<String>          receivedGuards,
                                      Date                  startTime,
                                      String                governanceEngineName,
                                      String                requestType,
                                      Map<String, String>   requestParameters,
                                      String                governanceActionProcessStepName,
                                      String                requestSourceName,
                                      String                methodName) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        final String qualifiedNameParameterName  = "qualifiedName";
        final String engineNameParameterName     = "governanceEngineName";
        final String requestTypeParameterName    = "requestType";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(qualifiedName, qualifiedNameParameterName, methodName);
        invalidParameterHandler.validateName(governanceEngineName, engineNameParameterName, methodName);
        invalidParameterHandler.validateName(requestType, requestTypeParameterName, methodName);

        /*
         * Log details of the requested governance action.
         */
        String receivedGuardsString  = "<null>";
        String mandatoryGuardsString = "<null>";
        String startTimeString       = "<now>";
        String requestParameterNames = "<null>";

        if (receivedGuards != null)
        {
            receivedGuardsString = receivedGuards.toString();
        }

        if (mandatoryGuards != null)
        {
            mandatoryGuardsString = mandatoryGuards.toString();
        }

        if (startTime != null)
        {
            startTimeString = startTime.toString();
        }

        if (requestParameters != null)
        {
            requestParameterNames = requestParameters.keySet().toString();
        }

        if (governanceActionProcessStepName != null)
        {
            auditLog.logMessage(methodName, GenericHandlersAuditCode.INITIATE_ENGINE_ACTION_FROM_PROCESS_STEP.getMessageDefinition(qualifiedName,
                                                                                                                                   governanceActionProcessStepName,
                                                                                                                                   requestType,
                                                                                                                                   governanceEngineName,
                                                                                                                                   receivedGuardsString,
                                                                                                                                   mandatoryGuardsString,
                                                                                                                                   requestParameterNames,
                                                                                                                                   startTimeString,
                                                                                                                                   requestSourceName));
        }
        else
        {
            auditLog.logMessage(methodName, GenericHandlersAuditCode.INITIATE_ENGINE_ACTION.getMessageDefinition(qualifiedName,
                                                                                                                 requestType,
                                                                                                                 governanceEngineName,
                                                                                                                 receivedGuardsString,
                                                                                                                 mandatoryGuardsString,
                                                                                                                 requestParameterNames,
                                                                                                                 startTimeString,
                                                                                                                 requestSourceName));
        }

        this.updateEngineActionStatus(userId,
                                      engineActionGUID,
                                      ActivityStatus.APPROVED.getOrdinal(),
                                      null,
                                      methodName);
    }


    /**
     * Create an engine action in REQUESTED state in the metadata store with all the relationships, so it is ready to execute.
     * Nothing will happen until it moves to APPROVED state.
     *
     * @param userId caller's userId
     * @param qualifiedName unique name to give this engine action
     * @param domainIdentifier governance domain associated with this action (0=ALL)
     * @param displayName display name for this action
     * @param description description for this action
     * @param actionSourceGUIDs  action source elements for the resulting engine action
     * @param actionCauseGUIDs  action cause elements for the resulting  engine action
     * @param actionTargets list of action target names to GUIDs for the resulting  engine action
     * @param mandatoryGuards list of guards that must be received in order to proceed with the engine action
     * @param receivedGuards list of guards to initiate the governance action
     * @param startTime future start time or null for "as soon as possible"
     * @param governanceEngineName name of the governance engine that should execute the request
     * @param requesterUserId userId of the original requester
     * @param requestType request type to identify the governance service to run
     * @param requestParameters properties to pass to the governance service
     * @param governanceActionTypeGUID unique identifier for the governance action type (if any)
     * @param governanceActionTypeName unique name for the governance action type (if any)
     * @param anchorGUID identifier of the first engine action of the process (null for standalone engine actions and the first engine
     *                   action in a governance action process).
     * @param processStepGUID unique identifier of the governance action process step that initiated this engine action as part of
     *                                 a governance action process (or null if this is standalone governance action)
     * @param processStepName unique name of the governance action process step that initiated this engine action as part of
     *                                 a governance action process (or null if this is standalone governance action)
     * @param processName name of the process
     * @param iscQualifiedName qualified name of the information supply chain
     * @param defaultZoneMembership governance zones for the elements created by the governance service(s)
     * @param methodName calling method
     *
     * @return unique identifier of the engine action
     * @throws InvalidParameterException null qualified name
     * @throws UserNotAuthorizedException this governance service is not authorized to create a governance action
     * @throws PropertyServerException a problem with the metadata store
     */
    public String createEngineAction(String                userId,
                                     String                qualifiedName,
                                     int                   domainIdentifier,
                                     String                displayName,
                                     String                description,
                                     List<String>          actionSourceGUIDs,
                                     List<String>          actionCauseGUIDs,
                                     List<NewActionTarget> actionTargets,
                                     List<String>          mandatoryGuards,
                                     List<String>          receivedGuards,
                                     Date                  startTime,
                                     String                governanceEngineName,
                                     String                requesterUserId,
                                     String                requestType,
                                     Map<String, String>   requestParameters,
                                     String                governanceActionTypeGUID,
                                     String                governanceActionTypeName,
                                     String                anchorGUID,
                                     String                processName,
                                     String                iscQualifiedName,
                                     String                processStepGUID,
                                     String                processStepName,
                                     List<String>          defaultZoneMembership,
                                     String                methodName) throws InvalidParameterException,
                                                                              UserNotAuthorizedException,
                                                                              PropertyServerException
    {
        final String qualifiedNameParameterName  = "qualifiedName";
        final String engineNameParameterName     = "governanceEngineName";
        final String requestTypeParameterName    = "requestType";
        final String iscQualifiedNameParameterName  = "iscQualifiedName";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(qualifiedName, qualifiedNameParameterName, methodName);
        invalidParameterHandler.validateName(governanceEngineName, engineNameParameterName, methodName);
        invalidParameterHandler.validateName(requestType, requestTypeParameterName, methodName);

        /*
         * Effective time is set to "any time" and all elements that make up the governance action
         * are set up without effectivity dates.  Any control on start time is done using the startTime property.
         */
        String governanceEngineGUID = this.validateGovernanceEngineName(userId,
                                                                        governanceEngineName,
                                                                        engineNameParameterName,
                                                                        requestType,
                                                                        methodName);

        /*
         * Check that the caller has the right to use the information supply chain.
         */
        if (iscQualifiedName != null)
        {
            this.getBeanGUIDByUniqueName(userId,
                                         iscQualifiedName,
                                         iscQualifiedNameParameterName,
                                         OpenMetadataProperty.ISC_QUALIFIED_NAME.name,
                                         OpenMetadataType.INFORMATION_SUPPLY_CHAIN.typeGUID,
                                         OpenMetadataType.INFORMATION_SUPPLY_CHAIN.typeName,
                                         null,
                                         null,
                                         null,
                                         null,
                                         false,
                                         false,
                                         null,
                                         methodName);
        }

        EngineActionBuilder builder = new EngineActionBuilder(qualifiedName,
                                                              domainIdentifier,
                                                              displayName,
                                                              description,
                                                              governanceEngineGUID,
                                                              governanceEngineName,
                                                              governanceActionTypeGUID,
                                                              governanceActionTypeName,
                                                              processName,
                                                              iscQualifiedName,
                                                              processStepGUID,
                                                              processStepName,
                                                              requesterUserId,
                                                              requestType,
                                                              requestParameters,
                                                              mandatoryGuards,
                                                              receivedGuards,
                                                              ActivityStatus.REQUESTED.getOrdinal(),
                                                              startTime,
                                                              null,
                                                              null,
                                                              null,
                                                              null,
                                                              repositoryHelper,
                                                              serviceName,
                                                              serverName);

        builder.setDefaultZoneMembership(defaultZoneMembership);

        String engineActionGUID = this.createBeanInRepository(userId,
                                                              null,
                                                              null,
                                                              OpenMetadataType.ENGINE_ACTION.typeGUID,
                                                              OpenMetadataType.ENGINE_ACTION.typeName,
                                                              builder,
                                                              (anchorGUID==null),
                                                              anchorGUID,
                                                              null,
                                                              null,
                                                              methodName);

        if (engineActionGUID != null)
        {
            final String engineActionGUIDParameterName = "engineActionGUID";

            /*
             * Identify the source of the work
             */
            if ((actionSourceGUIDs != null) && (! actionSourceGUIDs.isEmpty()))
            {
                final String requestSourceGUIDParameterName = "actionSourceGUIDs[x]";

                for (String requestSourceGUID : actionSourceGUIDs)
                {
                    if (requestSourceGUID != null)
                    {
                        this.linkElementToElement(userId,
                                                  null,
                                                  null,
                                                  requestSourceGUID,
                                                  requestSourceGUIDParameterName,
                                                  OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                  engineActionGUID,
                                                  engineActionGUIDParameterName,
                                                  OpenMetadataType.ENGINE_ACTION.typeName,
                                                  true,
                                                  true,
                                                  OpenMetadataType.ACTION_REQUESTER_RELATIONSHIP.typeGUID,
                                                  OpenMetadataType.ACTION_REQUESTER_RELATIONSHIP.typeName,
                                                  repositoryHelper.addStringPropertyToInstance(serviceName,
                                                                                               null,
                                                                                               OpenMetadataProperty.ISC_QUALIFIED_NAME.name,
                                                                                               iscQualifiedName,
                                                                                               methodName),
                                                  null,
                                                  null,
                                                  null,
                                                  methodName);
                    }
                }
            }


            /*
             * Identify the cause of the work
             */
            if ((actionCauseGUIDs != null) && (! actionCauseGUIDs.isEmpty()))
            {
                final String actionCauseGUIDParameterName = "actionCauseGUIDs[x]";

                for (String actionCauseGUID : actionCauseGUIDs)
                {
                    if (actionCauseGUID != null)
                    {
                        this.linkElementToElement(userId,
                                                  null,
                                                  null,
                                                  actionCauseGUID,
                                                  actionCauseGUIDParameterName,
                                                  OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                  engineActionGUID,
                                                  engineActionGUIDParameterName,
                                                  OpenMetadataType.ENGINE_ACTION.typeName,
                                                  true,
                                                  true,
                                                  OpenMetadataType.ACTIONS_RELATIONSHIP.typeGUID,
                                                  OpenMetadataType.ACTIONS_RELATIONSHIP.typeName,
                                                  null,
                                                  null,
                                                  null,
                                                  null,
                                                  methodName);
                    }
                }
            }

            /*
             * Identify the objects to work on
             */
            this.addActionTargets(userId,
                                  engineActionGUID,
                                  engineActionGUIDParameterName,
                                  qualifiedName,
                                  actionTargets,
                                  methodName);

        }

        return engineActionGUID;
    }


    /**
     * Create an engine action in REQUESTED state in the metadata store with all the relationships, so it is ready to execute.
     * Nothing will happen until it moves to APPROVED state.
     *
     * @param userId caller's userId
     * @param qualifiedName unique identifier to give this governance action
     * @param domainIdentifier governance domain associated with this action (0=ALL)
     * @param displayName display name for this action
     * @param description description for this action
     * @param actionSourceGUIDs  request source elements for the resulting engine action
     * @param actionCauseGUIDs  request cause elements for the resulting engine action
     * @param actionTargets list of action target names to GUIDs for the resulting engine action
     * @param mandatoryGuards list of guards that must be received in order to proceed with the engine action
     * @param ignoreMultipleTriggers only run one engine action for this governance action process step
     * @param receivedGuards list of guards to initiate the governance action
     * @param startTime future start time or null for "as soon as possible"
     * @param governanceEngineName name of the governance engine that should execute the request
     * @param requesterUserId user Id that requested the governance action process
     * @param requestType request type to identify the governance service to run
     * @param requestParameters properties to pass to the governance service
     * @param anchorGUID identifier of the first engine action of the process (null for standalone engine actions and the first engine
     *                   action in a governance action process).
     * @param governanceActionProcessStepGUID unique identifier of the governance action process step that initiated this engine action as part of
     *                                 a governance action process (or null if this is standalone engine action)
     * @param governanceActionProcessStepName unique name of the governance action process step that initiated this engine action as part of
     *                                 a governance action process (or null if this is standalone engine action)
     * @param processName name of process this is a part of
     * @param iscQualifiedName qualified name from the information supply chain
     * @param requestSourceName where did the request come from
     * @param originatorServiceName unique identifier of the originator - typically an ActorProfile or Process such as a GovernanceService.
     * @param originatorEngineName optional unique name of the governance engine (if initiated by a governance engine)
     * @param defaultZoneMembership governance zones for the elements created by the governance service(s)
     * @param methodName calling method
     *
     * @return unique identifier of the governance action
     * @throws InvalidParameterException null qualified name
     * @throws UserNotAuthorizedException this governance service is not authorized to create a governance action
     * @throws PropertyServerException a problem with the metadata store
     */
    private synchronized String getEngineActionForProcessStep(String                userId,
                                                              String                qualifiedName,
                                                              int                   domainIdentifier,
                                                              String                displayName,
                                                              String                description,
                                                              List<String>          actionSourceGUIDs,
                                                              List<String>          actionCauseGUIDs,
                                                              List<NewActionTarget> actionTargets,
                                                              List<String>          mandatoryGuards,
                                                              boolean               ignoreMultipleTriggers,
                                                              List<String>          receivedGuards,
                                                              Date                  startTime,
                                                              String                governanceEngineName,
                                                              String                requesterUserId,
                                                              String                requestType,
                                                              Map<String, String>   requestParameters,
                                                              String                governanceActionProcessStepGUID,
                                                              String                governanceActionProcessStepName,
                                                              String                anchorGUID,
                                                              String                processName,
                                                              String                iscQualifiedName,
                                                              String                requestSourceName,
                                                              String                originatorServiceName,
                                                              String                originatorEngineName,
                                                              List<String>          defaultZoneMembership,
                                                              String                methodName) throws InvalidParameterException,
                                                                                                    UserNotAuthorizedException,
                                                                                                    PropertyServerException
    {
        final String qualifiedNameParameterName  = "qualifiedName";
        final String engineNameParameterName     = "governanceEngineName";
        final String requestTypeParameterName    = "requestType";
        final String nameParameterName           = "governanceActionProcessStepGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(qualifiedName, qualifiedNameParameterName, methodName);
        invalidParameterHandler.validateName(governanceEngineName, engineNameParameterName, methodName);
        invalidParameterHandler.validateName(requestType, requestTypeParameterName, methodName);

        List<String> specificMatchPropertyNames = new ArrayList<>();

        specificMatchPropertyNames.add(OpenMetadataProperty.PROCESS_NAME.name);

        /*
         * This will return all the engine actions associated with this process.
         */
        // todo may want to switch this to an iterator if we have very large processes of better still,
        // todo a single search query.
        List<EntityDetail> entities =  this.getEntitiesByValue(userId,
                                                               processName,
                                                               nameParameterName,
                                                               OpenMetadataType.ENGINE_ACTION.typeGUID,
                                                               OpenMetadataType.ENGINE_ACTION.typeName,
                                                               specificMatchPropertyNames,
                                                               true,
                                                               false,
                                                               null,
                                                               null,
                                                               null,
                                                               null,
                                                               SequencingOrder.CREATION_DATE_RECENT,
                                                               null,
                                                               false,
                                                               false,
                                                               0,
                                                               0,
                                                               null,
                                                               methodName);

        if (entities != null)
        {
            for (EntityDetail entity : entities)
            {
                String entityGovernanceActionProcessStepGUID = repositoryHelper.getStringProperty(serviceName,
                                                                                                  OpenMetadataProperty.PROCESS_STEP_GUID.name,
                                                                                                  entity.getProperties(),
                                                                                                  methodName);

                if (governanceActionProcessStepGUID.equals(entityGovernanceActionProcessStepGUID))
                {
                    /*
                     * Look for an engine action in REQUESTED state.
                     */
                    ActivityStatus status = this.getActionStatus(OpenMetadataProperty.ACTIVITY_STATUS.name, entity.getProperties());

                    if (status == ActivityStatus.REQUESTED)
                    {
                        return entity.getGUID();
                    }
                    else if (ignoreMultipleTriggers)
                    {
                        /*
                         * Only allowed one triggering of this engine action
                         */
                        return null;
                    }
                }
            }
        }

        /*
         * No governance actions associated with the governance action process step in REQUESTED state so create a new one.
         */
        return createEngineAction(userId,
                                  governanceActionProcessStepName + "::" + UUID.randomUUID(),
                                  domainIdentifier,
                                  displayName,
                                  description,
                                  actionSourceGUIDs,
                                  actionCauseGUIDs,
                                  actionTargets,
                                  mandatoryGuards,
                                  receivedGuards,
                                  startTime,
                                  governanceEngineName,
                                  requesterUserId,
                                  requestType,
                                  requestParameters,
                                  null,
                                  null,
                                  anchorGUID,
                                  processName,
                                  iscQualifiedName,
                                  governanceActionProcessStepGUID,
                                  governanceActionProcessStepName,
                                  defaultZoneMembership,
                                  methodName);
    }


    /**
     * Add an action target that is predefined through a TargetForGovernanceAction relationship, unless its element
     * can no longer be used.  The relationship outlives the element when the element is archived - for example,
     * deleting an element that has lineage turns it into a Memento that keeps its relationships so that it can
     * be restored - and passing such an element to a governance service makes the service fail when it tries to
     * use it.
     *
     * @param userId calling user
     * @param targetForAction TargetForGovernanceAction relationship
     * @param sourceEntity governance action type, process or process step that the relationship belongs to
     * @param newTargetsForAction list of action targets to extend
     * @param methodName calling method
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException problem accessing the repository services
     */
    private void addPredefinedActionTarget(String                userId,
                                           Relationship          targetForAction,
                                           EntityDetail          sourceEntity,
                                           List<NewActionTarget> newTargetsForAction,
                                           String                methodName) throws UserNotAuthorizedException,
                                                                                    PropertyServerException
    {
        final String actionTargetGUIDParameterName = "targetForAction.getEntityTwoProxy().getGUID()";

        String actionTargetName = repositoryHelper.getStringProperty(serviceName,
                                                                     OpenMetadataProperty.ACTION_TARGET_NAME.name,
                                                                     targetForAction.getProperties(),
                                                                     methodName);
        String actionTargetGUID = targetForAction.getEntityTwoProxy().getGUID();

        EntityDetail actionTargetEntity = null;

        try
        {
            actionTargetEntity = repositoryHandler.validateRetrievedEntity(userId,
                                                                           repositoryHandler.validateEntityGUID(userId,
                                                                                                                actionTargetGUID,
                                                                                                                actionTargetGUIDParameterName,
                                                                                                                OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                                                                null,
                                                                                                                methodName),
                                                                           OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                           null,
                                                                           null,
                                                                           SequencingOrder.CREATION_DATE_RECENT,
                                                                           null,
                                                                           false,
                                                                           false,
                                                                           new Date(),
                                                                           methodName);
        }
        catch (InvalidParameterException notKnown)
        {
            actionTargetEntity = null;
        }

        if (actionTargetEntity == null)
        {
            auditLog.logMessage(methodName,
                                GenericHandlersAuditCode.SKIPPED_PREDEFINED_ACTION_TARGET.getMessageDefinition(actionTargetName,
                                                                                                               actionTargetGUID,
                                                                                                               sourceEntity.getType().getTypeDefName(),
                                                                                                               sourceEntity.getGUID()));
            return;
        }

        NewActionTarget newActionTarget = new NewActionTarget();

        newActionTarget.setActionTargetName(actionTargetName);
        newActionTarget.setActionTargetGUID(actionTargetGUID);

        newTargetsForAction.add(newActionTarget);
    }


    /**
     * Link up the supplied action targets.
     *
     * @param userId calling user
     * @param engineActionGUID unique identifier of the engine action to connector the targets to
     * @param engineActionGUIDParameterName parameter passing the engineActionGUID
     * @param engineActionName name of engine action - for logging
     * @param actionTargets map of action target names to GUIDs for the resulting governance service
     * @param methodName calling method
     * @throws InvalidParameterException null qualified name
     * @throws UserNotAuthorizedException this governance  service is not authorized to create an engine action
     * @throws PropertyServerException a problem with the metadata store
     */
    private void addActionTargets(String                userId,
                                  String                engineActionGUID,
                                  String                engineActionGUIDParameterName,
                                  String                engineActionName,
                                  List<NewActionTarget> actionTargets,
                                  String                methodName) throws InvalidParameterException,
                                                                           UserNotAuthorizedException,
                                                                           PropertyServerException
    {
        if ((actionTargets != null) && (! actionTargets.isEmpty()))
        {
            final String actionTargetGUIDParameterName = "actionTargets[x]";

            for (NewActionTarget actionTarget : actionTargets)
            {
                if (actionTarget != null)
                {
                    String actionTargetGUID = actionTarget.getActionTargetGUID();
                    String actionTargetName = actionTarget.getActionTargetName();

                    if (actionTargetGUID != null)
                    {
                        InstanceProperties properties = repositoryHelper.addStringPropertyToInstance(serviceName,
                                                                                                     null,
                                                                                                     OpenMetadataProperty.ACTION_TARGET_NAME.name,
                                                                                                     actionTargetName,
                                                                                                     methodName);

                        properties = repositoryHelper.addStringPropertyToInstance(serviceName,
                                                                                  properties,
                                                                                  OpenMetadataProperty.CONNECTION_NAME.name,
                                                                                  actionTarget.getConnectionName(),
                                                                                  methodName);

                        this.linkElementToElement(userId,
                                                  null,
                                                  null,
                                                  engineActionGUID,
                                                  engineActionGUIDParameterName,
                                                  OpenMetadataType.ENGINE_ACTION.typeName,
                                                  actionTargetGUID,
                                                  actionTargetGUIDParameterName,
                                                  OpenMetadataType.REFERENCEABLE.typeName,
                                                  true,
                                                  true,
                                                  OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeGUID,
                                                  OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeName,
                                                  properties,
                                                  null,
                                                  null,
                                                  null,
                                                  methodName);

                        auditLog.logMessage(methodName, GenericHandlersAuditCode.ADD_ACTION_TARGETS.getMessageDefinition(actionTargetName,
                                                                                                                         actionTargetGUID,
                                                                                                                         engineActionName,
                                                                                                                         engineActionGUID));
                    }
                }
            }
        }
    }


    /**
     * Retrieve the unique identifier for the governance engine that will run the governance action.
     * Throw InvalidParameterException if it is not found.
     *
     * @param userId calling user
     * @param governanceEngineName name of the engine
     * @param governanceEngineNameParameterName parameter supplying engine name
     * @param requestType requested function
     * @param methodName calling method
     * @return unique identifier of the governance engine
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    private String validateGovernanceEngineName(String       userId,
                                                String       governanceEngineName,
                                                String       governanceEngineNameParameterName,
                                                String       requestType,
                                                String       methodName) throws InvalidParameterException,
                                                                                UserNotAuthorizedException,
                                                                                PropertyServerException
    {
        String governanceEngineGUID = this.getBeanGUIDByUniqueName(userId,
                                                                   governanceEngineName,
                                                                   governanceEngineNameParameterName,
                                                                   OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                   OpenMetadataType.GOVERNANCE_ENGINE.typeGUID,
                                                                   OpenMetadataType.GOVERNANCE_ENGINE.typeName,
                                                                   null,
                                                                   null,
                                                                   SequencingOrder.CREATION_DATE_RECENT,
                                                                   null,
                                                                   false,
                                                                   false,
                                                                   new Date(),
                                                                   methodName);

        if (governanceEngineGUID == null)
        {
            throw new InvalidParameterException(GenericHandlersErrorCode.UNKNOWN_ENGINE_NAME.getMessageDefinition(governanceEngineName,
                                                                                                                  serviceName,
                                                                                                                  serverName),
                                                this.getClass().getName(),
                                                methodName,
                                                governanceEngineNameParameterName);
        }

        List<Relationship> relationships = this.getAttachmentLinks(userId,
                                                                   governanceEngineGUID,
                                                                   governanceEngineNameParameterName,
                                                                   OpenMetadataType.GOVERNANCE_ENGINE.typeName,
                                                                   OpenMetadataType.SUPPORTED_GOVERNANCE_SERVICE_RELATIONSHIP.typeGUID,
                                                                   OpenMetadataType.SUPPORTED_GOVERNANCE_SERVICE_RELATIONSHIP.typeName,
                                                                   null,
                                                                   OpenMetadataType.GOVERNANCE_SERVICE.typeName,
                                                                   2,
                                                                   null,
                                                                   null,
                                                                   SequencingOrder.CREATION_DATE_RECENT,
                                                                   null,
                                                                   false,
                                                                   false,
                                                                   0,
                                                                   0,
                                                                   new Date(),
                                                                   methodName);

        if (relationships == null)
        {
            throw new InvalidParameterException(GenericHandlersErrorCode.NO_REQUEST_TYPE_FOR_ENGINE.getMessageDefinition(governanceEngineName,
                                                                                                                         governanceEngineGUID,
                                                                                                                         requestType,
                                                                                                                         serviceName,
                                                                                                                         serverName),
                                                this.getClass().getName(),
                                                methodName,
                                                governanceEngineNameParameterName);
        }

        for (Relationship relationship : relationships)
        {
            String relationshipRequestType = repositoryHelper.getStringProperty(serviceName,
                                                                                OpenMetadataProperty.REQUEST_TYPE.name,
                                                                                relationship.getProperties(),
                                                                                methodName);

            if (requestType.equals(relationshipRequestType))
            {
                return governanceEngineGUID;
            }
        }

        throw new InvalidParameterException(GenericHandlersErrorCode.UNKNOWN_REQUEST_TYPE.getMessageDefinition(governanceEngineName,
                                                                                                               governanceEngineGUID,
                                                                                                               requestType,
                                                                                                               serviceName,
                                                                                                               serverName),
                                            this.getClass().getName(),
                                            methodName,
                                            governanceEngineNameParameterName);
    }


    /**
     * Request the status of an executing engine action request.
     *
     * @param userId identifier of calling user
     * @param engineActionGUID identifier of the engine action request
     * @param effectiveTime   the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return status enum
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    public B getEngineAction(String       userId,
                             String       engineActionGUID,
                             Date         effectiveTime,
                             String       methodName) throws InvalidParameterException,
                                                             UserNotAuthorizedException,
                                                             PropertyServerException
    {
        final String engineActionGUIDParameterName = "engineActionGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(engineActionGUID, engineActionGUIDParameterName, methodName);

        EntityDetail primaryEntity = this.getEntityFromRepository(userId,
                                                                  engineActionGUID,
                                                                  engineActionGUIDParameterName,
                                                                  OpenMetadataType.ENGINE_ACTION.typeName,
                                                                  null,
                                                                  null,
                                                                  false,
                                                                  false,
                                                                  effectiveTime,
                                                                  methodName);

        return this.getEngineAction(userId, primaryEntity, effectiveTime, methodName);
    }

    /**
     * Return an engine action for a list of results, or null if the caller is not allowed to read all of it.
     * Building an engine action reads its action targets and requesters, and a caller may be refused one of
     * those - for example a target anchored to an element in a zone the caller cannot see.  That refusal used to
     * fail the whole query, so one unreadable engine action hid every other one on the same page.  An engine host
     * sweeping for missed engine actions every few seconds hit the same page, and the same refusal, every time and
     * never reached the pages after it.  The engine action is now left out of the results instead.
     *
     * @param userId identifier of calling user
     * @param primaryEntity entity of the engine action request
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return bean or null
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    private B getReadableEngineAction(String       userId,
                                      EntityDetail primaryEntity,
                                      Date         effectiveTime,
                                      String       methodName) throws InvalidParameterException,
                                                                      PropertyServerException
    {
        try
        {
            return this.getEngineAction(userId, primaryEntity, effectiveTime, methodName);
        }
        catch (UserNotAuthorizedException notAuthorized)
        {
            log.debug("Engine action {} left out of the results of {} because user {} cannot read all of it: {}",
                      primaryEntity.getGUID(), methodName, forLog(userId), forLog(notAuthorized.getMessage()));

            return null;
        }
    }


    /**
     * Request the status of an executing engine action request.
     *
     * @param userId identifier of calling user
     * @param primaryEntity entity of the engine action request
     * @param effectiveTime             the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return status enum
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    public B getEngineAction(String       userId,
                             EntityDetail primaryEntity,
                             Date         effectiveTime,
                             String       methodName) throws InvalidParameterException,
                                                             UserNotAuthorizedException,
                                                             PropertyServerException
    {
        final String actionTargetGUIDParameterName = "actionTargetGUID";
        final String requestSourceGUIDParameterName = "requestSourceGUID";

        if (primaryEntity != null)
        {
            List<Relationship> relationships = new ArrayList<>();
            List<EntityDetail> supplementaryEntities = new ArrayList<>();

            RepositoryRelationshipsIterator iterator = new RepositoryRelationshipsIterator(repositoryHandler,
                                                                                           invalidParameterHandler,
                                                                                           userId,
                                                                                           primaryEntity.getGUID(),
                                                                                           OpenMetadataType.ENGINE_ACTION.typeName,
                                                                                           null,
                                                                                           null,
                                                                                           0,
                                                                                           null,
                                                                                           null,
                                                                                           SequencingOrder.CREATION_DATE_RECENT,
                                                                                           null,
                                                                                           false,
                                                                                           false,
                                                                                           0,
                                                                                           invalidParameterHandler.getMaxPagingSize(),
                                                                                           effectiveTime,
                                                                                           methodName);

            while (iterator.moreToReceive())
            {
                Relationship relationship = iterator.getNext();

                if ((relationship != null) && (relationship.getType() != null))
                {
                    String actualTypeName = relationship.getType().getTypeDefName();

                    if (repositoryHelper.isTypeOf(serviceName, actualTypeName, OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeName))
                    {
                        relationships.add(relationship);

                        String actionTargetGUID = relationship.getEntityTwoProxy().getGUID();

                        supplementaryEntities.add(this.getEntityFromRepository(userId,
                                                                               actionTargetGUID,
                                                                               actionTargetGUIDParameterName,
                                                                               OpenMetadataType.REFERENCEABLE.typeName,
                                                                               null,
                                                                               null,
                                                                               true,
                                                                               true,
                                                                               effectiveTime,
                                                                               methodName));

                    }
                    else if (repositoryHelper.isTypeOf(serviceName, actualTypeName, OpenMetadataType.ACTION_REQUESTER_RELATIONSHIP.typeName))
                    {
                        relationships.add(relationship);

                        String requestSourceGUID = relationship.getEntityOneProxy().getGUID();

                        supplementaryEntities.add(this.getEntityFromRepository(userId,
                                                                               requestSourceGUID,
                                                                               requestSourceGUIDParameterName,
                                                                               OpenMetadataType.OPEN_METADATA_ROOT.typeName,
                                                                               null,
                                                                               null,
                                                                               true,
                                                                               true,
                                                                               effectiveTime,
                                                                               methodName));
                    }
                    else
                    {
                        relationships.add(relationship);
                    }
                }
            }

            return converter.getNewComplexGraphBean(beanClass,
                                                    primaryEntity,
                                                    supplementaryEntities,
                                                    relationships,
                                                    methodName);
        }

        return null;
    }


    /**
     * Retrieve the ActionStatus enum property from the instance properties of a Governance Action.
     *
     * @param propertyName name of property to extract the enum from
     * @param properties  entity properties
     * @return ActionStatus  enum value
     */
    public ActivityStatus getActionStatus(String               propertyName,
                                          InstanceProperties   properties)
    {
        ActivityStatus activityStatus = ActivityStatus.OTHER;

        if (properties != null)
        {
            Map<String, InstancePropertyValue> instancePropertiesMap = properties.getInstanceProperties();

            if (instancePropertiesMap != null)
            {
                InstancePropertyValue instancePropertyValue = instancePropertiesMap.get(propertyName);

                if (instancePropertyValue instanceof EnumPropertyValue enumPropertyValue)
                {
                    /*
                     * Matched against every value of the enum.  A hand-written list of ordinals missed PAUSED,
                     * FOR_INFO and ABANDONED, so an abandoned engine action was reported as OTHER - which is
                     * not a finished status, so it was counted as still running and could be cancelled.
                     */
                    activityStatus = this.getActivityStatus(enumPropertyValue.getOrdinal());
                }
            }
        }

        return activityStatus;
    }


    /**
     * Return the activity status with the supplied ordinal.
     *
     * @param ordinal ordinal of the status
     * @return matching status, or OTHER if the ordinal is not recognized
     */
    private ActivityStatus getActivityStatus(int ordinal)
    {
        for (ActivityStatus activityStatus : ActivityStatus.values())
        {
            if (activityStatus.getOrdinal() == ordinal)
            {
                return activityStatus;
            }
        }

        return ActivityStatus.OTHER;
    }


    /**
     * Request that execution of an engine action is allocated to the caller.
     * This is only permitted if no other caller has claimed it.
     *
     * @param userId identifier of calling user
     * @param engineActionGUID identifier of the engine action request
     * @param effectiveTime             the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    public void claimEngineAction(String       userId,
                                  String       engineActionGUID,
                                  Date         effectiveTime,
                                  String       methodName) throws InvalidParameterException,
                                                                  UserNotAuthorizedException,
                                                                  PropertyServerException
    {
        /*
         * A claim reads the engine action, checks that nobody has claimed it, and then updates it.  Two claims
         * arriving together could both pass the check and both succeed, and the engine action would then run
         * twice.  An engine host can make two claims for the same engine action - it hears of new engine actions
         * through events, which may arrive more than once, and it also sweeps for unclaimed engine actions - so
         * the claims are made one at a time.  The second then finds the engine action already claimed and is
         * refused.  A claim is a single read and update, so serializing them costs very little.
         */
        synchronized (claimLock)
        {
            this.claimUnclaimedEngineAction(userId, engineActionGUID, effectiveTime, methodName);
        }
    }


    /**
     * Allocate the execution of an engine action to the caller if no other caller has claimed it.  Called with
     * the claim lock held - see claimEngineAction.
     *
     * @param userId identifier of calling user
     * @param engineActionGUID identifier of the engine action request
     * @param effectiveTime             the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid, or the engine action is already claimed.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    private void claimUnclaimedEngineAction(String       userId,
                                            String       engineActionGUID,
                                            Date         effectiveTime,
                                            String       methodName) throws InvalidParameterException,
                                                                            UserNotAuthorizedException,
                                                                            PropertyServerException
    {
        final String guidParameterName = "engineActionGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(engineActionGUID, guidParameterName, methodName);

        EntityDetail entity = this.getEntityFromRepository(userId,
                                                           engineActionGUID,
                                                           guidParameterName,
                                                           OpenMetadataType.ENGINE_ACTION.typeName,
                                                           null,
                                                           null,
                                                           false,
                                                           false,
                                                           effectiveTime,
                                                           methodName);

        if (entity != null)
        {
            InstanceProperties properties = entity.getProperties();

            if (properties != null)
            {
                ActivityStatus status = this.getActionStatus(OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                             properties);

                String processingEngineUserId = repositoryHelper.getStringProperty(serviceName,
                                                                                   OpenMetadataProperty.PROCESSING_ENGINE_USER_ID.name,
                                                                                   properties,
                                                                                   methodName);

                if ((status == ActivityStatus.APPROVED) && (processingEngineUserId == null))
                {
                    /*
                     * ACTIVATING, not WAITING.  Claiming an engine action means an engine host has taken it on
                     * and is activating the governance service that will run it, which is exactly what
                     * ACTIVATING describes - "the process that will perform the activity is being activated".
                     * WAITING means the opposite: "waiting for its start time or an actor to claim it", so
                     * setting it on a claim marked a claimed action as though it were still unclaimed.
                     *
                     * The status therefore runs APPROVED -> ACTIVATING -> IN_PROGRESS, with the move to
                     * IN_PROGRESS made by GovernanceServiceHandler.waitForStartDate once the service is
                     * actually running.  It used to jump from WAITING straight to IN_PROGRESS, which left no
                     * way to tell an action a host was busy activating from one nobody had picked up - and
                     * the restart paths act on that difference.
                     */
                    EngineActionBuilder builder = new EngineActionBuilder(ActivityStatus.ACTIVATING.getOrdinal(),
                                                                          userId,
                                                                          repositoryHelper,
                                                                          serviceName,
                                                                          serverName);

                    /*
                     * The provenance from the engine action is used on this request so that engine actions from
                     * archives can be claimed.
                     */
                    updateBeanInRepository(userId,
                                           entity.getMetadataCollectionId(),
                                           entity.getMetadataCollectionName(),
                                           entity,
                                           guidParameterName,
                                           OpenMetadataType.ENGINE_ACTION.typeGUID,
                                           OpenMetadataType.ENGINE_ACTION.typeName,
                                           false,
                                           false,
                                           builder.getClaimInstanceProperties(methodName),
                                           true,
                                           effectiveTime,
                                           methodName);

                    auditLog.logMessage(methodName,
                                        GenericHandlersAuditCode.SUCCESSFUL_ACTION_CLAIM_REQUEST.getMessageDefinition(userId,
                                                                                                                       engineActionGUID,
                                                                                                                       this.getEngineActionStatusName(status.getOrdinal()),
                                                                                                                       this.getEngineActionStatusName(ActivityStatus.ACTIVATING.getOrdinal())));

                    /*
                     * A claim moves the engine action to ACTIVATING without going through
                     * updateEngineActionStatus, so the process instance is told here.
                     */
                    this.followFirstEngineAction(userId,
                                                 entity,
                                                 ActivityStatus.ACTIVATING.getOrdinal(),
                                                 null,
                                                 effectiveTime,
                                                 methodName);
                }
                else
                {
                    throw new InvalidParameterException(GenericHandlersErrorCode.INVALID_ENGINE_ACTION_STATUS.getMessageDefinition(userId,
                                                                                                                                   engineActionGUID,
                                                                                                                                   processingEngineUserId,
                                                                                                                                   status.name()),
                                                        this.getClass().getName(),
                                                        methodName,
                                                        guidParameterName);
                }

            }
            else
            {
                throw new PropertyServerException(GenericHandlersErrorCode.MISSING_ENGINE_ACTION_PROPERTIES.getMessageDefinition(engineActionGUID,
                                                                                                                                 guidParameterName,
                                                                                                                                 serviceName,
                                                                                                                                 methodName),
                                                  this.getClass().getName(),
                                                  methodName);
            }
        }
        else
        {
            throw new InvalidParameterException(GenericHandlersErrorCode.MISSING_ENGINE_ACTION.getMessageDefinition(engineActionGUID,
                                                                                                                  guidParameterName,
                                                                                                                  serviceName,
                                                                                                                  methodName),
                                                this.getClass().getName(),
                                                methodName,
                                                guidParameterName);
        }
    }


    /**
     * Request that an engine action is cancelled.  Any governance service running it is told to stop.
     * An engine action that has already finished (completed, failed, invalid, ignored or cancelled) is left
     * unchanged, so that the record of how it finished is not overwritten.
     *
     * @param userId identifier of calling user
     * @param engineActionGUID identifier of the engine action request
     * @param effectiveTime             the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    public void cancelEngineAction(String       userId,
                                   String       engineActionGUID,
                                   Date         effectiveTime,
                                   String       methodName) throws InvalidParameterException,
                                                                   UserNotAuthorizedException,
                                                                   PropertyServerException
    {
        final String guidParameterName = "engineActionGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(engineActionGUID, guidParameterName, methodName);

        EntityDetail entity = this.getEntityFromRepository(userId,
                                                           engineActionGUID,
                                                           guidParameterName,
                                                           OpenMetadataType.ENGINE_ACTION.typeName,
                                                           null,
                                                           null,
                                                           false,
                                                           false,
                                                           effectiveTime,
                                                           methodName);

        Date cancelTime = this.cancelEngineAction(userId, engineActionGUID, entity, effectiveTime, methodName);

        if (cancelTime != null)
        {
            /*
             * A cancelled engine action starts no next step, so if it was the last unfinished engine action of
             * its governance action process, the process is over and takes the cancelled status.
             */
            String processInstanceGUID = this.getProcessInstanceGUID(entity, methodName);

            if (processInstanceGUID != null)
            {
                this.completeProcessInstanceIfFinished(userId,
                                                       processInstanceGUID,
                                                       repositoryHelper.getStringProperty(serviceName,
                                                                                          OpenMetadataProperty.PROCESS_NAME.name,
                                                                                          entity.getProperties(),
                                                                                          methodName),
                                                       ActivityStatus.CANCELLED.getOrdinal(),
                                                       cancelTime,
                                                       effectiveTime,
                                                       methodName);
            }
        }
    }


    /**
     * Cancel an engine action that has already been retrieved, providing it has not already finished.
     *
     * @param userId identifier of calling user
     * @param engineActionGUID identifier of the engine action request
     * @param entity the engine action's entity
     * @param effectiveTime             the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return the completion time recorded on the cancelled engine action; null if it had already finished
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    private Date cancelEngineAction(String       userId,
                                       String       engineActionGUID,
                                       EntityDetail entity,
                                       Date         effectiveTime,
                                       String       methodName) throws InvalidParameterException,
                                                                       UserNotAuthorizedException,
                                                                       PropertyServerException
    {
        final String guidParameterName = "engineActionGUID";

        if (entity != null)
        {
            InstanceProperties properties = entity.getProperties();

            if (properties != null)
            {
                ActivityStatus status = this.getActionStatus(OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                             properties);

                /*
                 * A cancel request used to overwrite whatever status the engine action held.  An engine action
                 * that had already completed (or failed) was then recorded as CANCELLED, losing the record of
                 * what it actually did - and a governance action process that was being cancelled reported
                 * its finished steps as never having run.  Only an engine action that has not finished can
                 * be cancelled.
                 */
                if (FINISHED_ACTIVITY_STATUSES.contains(status))
                {
                    auditLog.logMessage(methodName,
                                        GenericHandlersAuditCode.ENGINE_ACTION_ALREADY_FINISHED.getMessageDefinition(engineActionGUID,
                                                                                                                     userId,
                                                                                                                     status.name()));
                    return null;
                }

                EngineActionBuilder builder = new EngineActionBuilder(ActivityStatus.CANCELLED.getOrdinal(),
                                                                      userId,
                                                                      repositoryHelper,
                                                                      serviceName,
                                                                      serverName);

                /*
                 * The provenance from the engine acton is used on this request so that engine actions from
                 * archives can be claimed.
                 */
                InstanceProperties cancelProperties = builder.getCancelInstanceProperties(methodName);

                updateBeanInRepository(userId,
                                       entity.getMetadataCollectionId(),
                                       entity.getMetadataCollectionName(),
                                       engineActionGUID,
                                       guidParameterName,
                                       OpenMetadataType.ENGINE_ACTION.typeGUID,
                                       OpenMetadataType.ENGINE_ACTION.typeName,
                                       false,
                                       false,
                                       cancelProperties,
                                       true,
                                       effectiveTime,
                                       methodName);

                auditLog.logMessage(methodName,
                                    GenericHandlersAuditCode.ENGINE_ACTION_CANCELLED.getMessageDefinition(engineActionGUID,
                                                                                                          userId,
                                                                                                          status.name()));

                return repositoryHelper.getDateProperty(serviceName,
                                                        OpenMetadataProperty.COMPLETION_TIME.name,
                                                        cancelProperties,
                                                        methodName);
            }
            else
            {
                throw new PropertyServerException(GenericHandlersErrorCode.MISSING_ENGINE_ACTION_PROPERTIES.getMessageDefinition(engineActionGUID,
                                                                                                                                 guidParameterName,
                                                                                                                                 serviceName,
                                                                                                                                 methodName),
                                                  this.getClass().getName(),
                                                  methodName);
            }
        }
        else
        {
            throw new PropertyServerException(GenericHandlersErrorCode.MISSING_ENGINE_ACTION.getMessageDefinition(engineActionGUID,
                                                                                                                  guidParameterName,
                                                                                                                  serviceName,
                                                                                                                  methodName),
                                              this.getClass().getName(),
                                              methodName);
        }
    }


    /**
     * Cancel a running governance action process instance.  Every engine action of the process instance that
     * has not yet finished is cancelled (and any governance service running it is told to stop), and the
     * process instance is marked as cancelled.  Engine actions that have already finished are left unchanged.
     * A process instance that has already finished is left unchanged.
     *
     * @param userId identifier of calling user
     * @param processInstanceGUID identifier of the governance action process instance - this is returned
     *                            when the process is initiated
     * @param effectiveTime             the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    public void cancelGovernanceActionProcess(String userId,
                                              String processInstanceGUID,
                                              Date   effectiveTime,
                                              String methodName) throws InvalidParameterException,
                                                                        UserNotAuthorizedException,
                                                                        PropertyServerException
    {
        final String guidParameterName = "processInstanceGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(processInstanceGUID, guidParameterName, methodName);

        EntityDetail processInstanceEntity = this.getEntityFromRepository(userId,
                                                                          processInstanceGUID,
                                                                          guidParameterName,
                                                                          OpenMetadataType.GOVERNANCE_ACTION_PROCESS_INSTANCE.typeName,
                                                                          null,
                                                                          null,
                                                                          false,
                                                                          false,
                                                                          effectiveTime,
                                                                          methodName);

        /*
         * The process instance records when its last engine action finished, so a process that is already
         * over has nothing left to cancel, and its status - the record of how it finished - is kept.
         */
        if (this.isProcessInstanceFinished(processInstanceEntity.getProperties()))
        {
            auditLog.logMessage(methodName,
                                GenericHandlersAuditCode.GOVERNANCE_ACTION_PROCESS_ALREADY_FINISHED.getMessageDefinition(processInstanceGUID,
                                                                                                                         userId,
                                                                                                                         this.getActionStatus(OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                                                                                              processInstanceEntity.getProperties()).name()));
            return;
        }

        /*
         * Every engine action created for a process instance carries the process instance's qualified name
         * as its process name - see initiateGovernanceActionProcess.  The qualified name includes a UUID, so
         * it identifies exactly this run of the process.
         */
        String processName = repositoryHelper.getStringProperty(serviceName,
                                                                OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                processInstanceEntity.getProperties(),
                                                                methodName);

        invalidParameterHandler.validateName(processName, guidParameterName + ".qualifiedName", methodName);

        SearchProperties searchProperties = this.getUnfinishedEngineActionSearchProperties(processName, methodName);

        /*
         * Cancelling an engine action takes it out of the result set, so the query is always for the first
         * page.  An engine action that has already been seen is not cancelled again: if it is returned a
         * second time the repository has not caught up with the cancel, and looping would never end.
         */
        Set<String> processedEngineActionGUIDs = new HashSet<>();
        int         cancelledCount             = 0;
        Date        lastCancelTime             = null;
        boolean     moreToCancel               = true;

        while (moreToCancel)
        {
            moreToCancel = false;

            List<EntityDetail> activeEngineActions = repositoryHandler.findEntities(userId,
                                                                                    OpenMetadataType.ENGINE_ACTION.typeGUID,
                                                                                    null,
                                                                                    searchProperties,
                                                                                    null,
                                                                                    null,
                                                                                    null,
                                                                                    null,
                                                                                    SequencingOrder.CREATION_DATE_RECENT,
                                                                                    false,
                                                                                    false,
                                                                                    0,
                                                                                    invalidParameterHandler.getMaxPagingSize(),
                                                                                    effectiveTime,
                                                                                    methodName);

            if (activeEngineActions != null)
            {
                for (EntityDetail engineActionEntity : activeEngineActions)
                {
                    if ((engineActionEntity != null) && (processedEngineActionGUIDs.add(engineActionEntity.getGUID())))
                    {
                        moreToCancel = true;

                        Date cancelTime = this.cancelEngineAction(userId,
                                                                  engineActionEntity.getGUID(),
                                                                  engineActionEntity,
                                                                  effectiveTime,
                                                                  methodName);

                        if (cancelTime != null)
                        {
                            cancelledCount++;

                            if ((lastCancelTime == null) || (cancelTime.after(lastCancelTime)))
                            {
                                lastCancelTime = cancelTime;
                            }
                        }
                    }
                }
            }
        }

        /*
         * A process instance is normally marked complete when its last engine action records its completion.
         * The engine actions cancelled here never do, so the process instance is marked as cancelled here -
         * unless it finished while the cancel was in progress, in which case its own status is kept.  Its
         * completion time is that of the last engine action cancelled, or now if there was nothing to cancel.
         */
        this.completeProcessInstance(userId,
                                     processInstanceGUID,
                                     ActivityStatus.CANCELLED,
                                     (lastCancelTime == null) ? new Date() : lastCancelTime,
                                     effectiveTime,
                                     methodName);

        auditLog.logMessage(methodName,
                            GenericHandlersAuditCode.GOVERNANCE_ACTION_PROCESS_CANCELLED.getMessageDefinition(processInstanceGUID,
                                                                                                              userId,
                                                                                                              Integer.toString(cancelledCount)));
    }


    /**
     * Create a string message for log messages.
     *
     * @param ordinal ordinal for the status
     * @return string name
     */
    private String getEngineActionStatusName(int ordinal)
    {
        for (ActivityStatus activityStatus : ActivityStatus.values())
        {
            if (activityStatus.getOrdinal() == ordinal)
            {
                return activityStatus.name().toUpperCase();
            }
        }
        return "UNKNOWN";
    }


    /**
     * Update the status of the engine action - providing the caller is permitted.
     *
     * @param userId identifier of calling user
     * @param engineActionGUID identifier of the engine action request
     * @param engineActionStatus new status ordinal
     * @param effectiveTime  the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    public void updateEngineActionStatus(String       userId,
                                         String       engineActionGUID,
                                         int          engineActionStatus,
                                         Date         effectiveTime,
                                         String       methodName) throws InvalidParameterException,
                                                                         UserNotAuthorizedException,
                                                                         PropertyServerException
    {
        final String guidParameterName = "engineActionGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(engineActionGUID, guidParameterName, methodName);

        EntityDetail entity = this.getEntityFromRepository(userId,
                                                           engineActionGUID,
                                                           guidParameterName,
                                                           OpenMetadataType.ENGINE_ACTION.typeName,
                                                           null,
                                                           null,
                                                           false,
                                                           false,
                                                           effectiveTime,
                                                           methodName);

        if (entity != null)
        {
            InstanceProperties properties = entity.getProperties();

            if (properties != null)
            {
                int currentStatus = repositoryHelper.getEnumPropertyOrdinal(serviceName,
                                                                            OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                            properties,
                                                                            methodName);

                String processingEngineUserId = repositoryHelper.getStringProperty(serviceName,
                                                                                   OpenMetadataProperty.PROCESSING_ENGINE_USER_ID.name,
                                                                                   properties,
                                                                                   methodName);

                if (((processingEngineUserId == null) && (engineActionStatus == ActivityStatus.APPROVED.getOrdinal())) ||
                            (userId.equals(processingEngineUserId)))
                {
                    try
                    {
                        properties = repositoryHelper.addEnumPropertyToInstance(serviceName,
                                                                                null,
                                                                                OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                                ActivityStatus.getOpenTypeGUID(),
                                                                                ActivityStatus.getOpenTypeName(),
                                                                                engineActionStatus,
                                                                                methodName);
                    }
                    catch (TypeErrorException error)
                    {
                        throw new InvalidParameterException(error, OpenMetadataProperty.ACTIVITY_STATUS.name);
                    }

                    Date engineActionStartTime = null;

                    if (engineActionStatus == ActivityStatus.IN_PROGRESS.getOrdinal())
                    {
                        engineActionStartTime = new Date();

                        properties = repositoryHelper.addDatePropertyToInstance(serviceName,
                                                                                properties,
                                                                                OpenMetadataProperty.START_TIME.name,
                                                                                engineActionStartTime,
                                                                                methodName);
                    }

                    /*
                     * The provenance from the engine acton is used on this request so that engine actions from
                     * archives can be updated.
                     */
                    updateBeanInRepository(userId,
                                           entity.getMetadataCollectionId(),
                                           entity.getMetadataCollectionName(),
                                           engineActionGUID,
                                           guidParameterName,
                                           OpenMetadataType.ENGINE_ACTION.typeGUID,
                                           OpenMetadataType.ENGINE_ACTION.typeName,
                                           false,
                                           false,
                                           properties,
                                           true,
                                           effectiveTime,
                                           methodName);

                    auditLog.logMessage(methodName, GenericHandlersAuditCode.ENGINE_ACTION_STATUS_CHANGE.getMessageDefinition(this.getEngineActionStatusName(currentStatus),
                                                                                                                              this.getEngineActionStatusName(engineActionStatus),
                                                                                                                              engineActionGUID,
                                                                                                                              userId));

                    this.followFirstEngineAction(userId,
                                                 entity,
                                                 engineActionStatus,
                                                 engineActionStartTime,
                                                 effectiveTime,
                                                 methodName);
                }
                else
                {
                    this.throwEngineActionNotUpdatable(userId, processingEngineUserId, engineActionGUID, methodName);
                }

            }
            else
            {
                throw new PropertyServerException(GenericHandlersErrorCode.MISSING_ENGINE_ACTION_PROPERTIES.getMessageDefinition(engineActionGUID,
                                                                                                                                 guidParameterName,
                                                                                                                                 serviceName,
                                                                                                                                 methodName),
                                                  this.getClass().getName(),
                                                  methodName);
            }
        }
        else
        {
            throw new PropertyServerException(GenericHandlersErrorCode.MISSING_ENGINE_ACTION.getMessageDefinition(engineActionGUID,
                                                                                                                  guidParameterName,
                                                                                                                  serviceName,
                                                                                                                  methodName),
                                              this.getClass().getName(),
                                              methodName);
        }
    }


    /**
     * Declare that all the processing for the governance service is finished along with status of the work.
     * If this is part of a governance action process, and it defines that there is a follow-on engine action then this is
     * set up at this time.
     *
     * @param userId caller's userId
     * @param engineActionGUID unique identifier of the engine action to update
     * @param status completion status enum value
     * @param callerRequestParameters request parameters used by the caller
     * @param outputGuards optional guard strings for triggering subsequent action(s)
     * @param newActionTargets additional elements to add to the action targets for the next phase;
     *                         these are supplied by the governance service that ran the previous step
     * @param completionMessage message to describe completion results or reasons for failure
     * @param effectiveTime             the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the completion status is null
     * @throws UserNotAuthorizedException the governance service is not authorized to update the engine action status
     * @throws PropertyServerException a problem connecting to the metadata store
     */
    public void recordCompletionStatus(String                userId,
                                       String                engineActionGUID,
                                       int                   status,
                                       Map<String, String>   callerRequestParameters,
                                       List<String>          outputGuards,
                                       List<NewActionTarget> newActionTargets,
                                       String                completionMessage,
                                       Date                  effectiveTime,
                                       String                methodName) throws InvalidParameterException,
                                                                                UserNotAuthorizedException,
                                                                                PropertyServerException
    {
        final String guidParameterName = "engineActionGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(engineActionGUID, guidParameterName, methodName);

        EntityDetail engineActionEntity = this.getEntityFromRepository(userId,
                                                                       engineActionGUID,
                                                                       guidParameterName,
                                                                       OpenMetadataType.ENGINE_ACTION.typeName,
                                                                       null,
                                                                       null,
                                                                       false,
                                                                       false,
                                                                       effectiveTime,
                                                                       methodName);

        if (engineActionEntity != null)
        {
            InstanceProperties properties = engineActionEntity.getProperties();

            if (properties != null)
            {
                String processingEngineUserId = repositoryHelper.getStringProperty(serviceName,
                                                                                   OpenMetadataProperty.PROCESSING_ENGINE_USER_ID.name,
                                                                                   properties,
                                                                                   methodName);

                String governanceActionProcessStepGUID = repositoryHelper.getStringProperty(serviceName,
                                                                                            OpenMetadataProperty.PROCESS_STEP_GUID.name,
                                                                                            properties,
                                                                                            methodName);

                int storedStatus = repositoryHelper.getEnumPropertyOrdinal(serviceName,
                                                                           OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                           properties,
                                                                           methodName);

                if ((storedStatus == ActivityStatus.REQUESTED.getOrdinal()) ||
                        (storedStatus == ActivityStatus.APPROVED.getOrdinal()) ||
                        (storedStatus == ActivityStatus.WAITING.getOrdinal()) ||
                        (storedStatus == ActivityStatus.ACTIVATING.getOrdinal()) ||
                        (storedStatus == ActivityStatus.IN_PROGRESS.getOrdinal()))
                {
                    /*
                     * Only record completion on an engine action that has not already completed.
                     */
                    if (userId.equals(processingEngineUserId))
                    {
                        EngineActionBuilder builder = new EngineActionBuilder(repositoryHelper,
                                                                              serviceName,
                                                                              serverName);

                        /*
                         * Kept so that, if this is the last engine action of a governance action process, the
                         * process instance records exactly the same completion time.
                         */
                        Date completionTime = new Date();

                        /*
                         * The provenance from the engine acton is used on this request so that engine actions from
                         * archives can be updated.
                         */
                        repositoryHandler.updateEntityProperties(userId,
                                                                 engineActionEntity.getMetadataCollectionId(),
                                                                 engineActionEntity.getMetadataCollectionName(),
                                                                 engineActionGUID,
                                                                 engineActionEntity,
                                                                 OpenMetadataType.ENGINE_ACTION.typeGUID,
                                                                 OpenMetadataType.ENGINE_ACTION.typeName,
                                                                 builder.getCompletionInstanceProperties(engineActionEntity.getProperties(),
                                                                                                         status,
                                                                                                         completionTime,
                                                                                                         outputGuards,
                                                                                                         completionMessage,
                                                                                                         methodName),
                                                                 methodName);

                        /*
                         * Reported the same way as every other status change, so that the audit log holds the
                         * whole life of an engine action rather than everything except how it ended.  Without
                         * this the log showed an action reaching IN_PROGRESS and then nothing - the transition
                         * to ACTIONED, INVALID or FAILED was the one change that left no trace.
                         */
                        auditLog.logMessage(methodName,
                                            GenericHandlersAuditCode.ENGINE_ACTION_STATUS_CHANGE.getMessageDefinition(this.getEngineActionStatusName(storedStatus),
                                                                                                                       this.getEngineActionStatusName(status),
                                                                                                                       engineActionGUID,
                                                                                                                       userId));

                        this.markActionTargetsAsComplete(userId,
                                                         engineActionGUID,
                                                         effectiveTime,
                                                         status);

                        /*
                         * The anchor GUID is set if this is part of a governance action process.  It points to the process instance
                         * created when the governance action process was initiated.
                         */
                        AnchorIdentifiers anchorIdentifiers = this.getAnchorsFromAnchorsClassification(engineActionEntity, methodName);

                        String anchorGUID = null;

                        if (anchorIdentifiers != null)
                        {
                            anchorGUID = anchorIdentifiers.anchorGUID;
                        }

                        String processName = repositoryHelper.getStringProperty(serviceName,
                                                                                OpenMetadataProperty.PROCESS_NAME.name,
                                                                                properties,
                                                                                methodName);

                        String requesterUserId = repositoryHelper.getStringProperty(serviceName,
                                                                                    OpenMetadataProperty.REQUESTER_USER_ID.name,
                                                                                    properties,
                                                                                    methodName);

                        /*
                         * The zones for the elements created by the governance services are passed on to the
                         * engine actions that follow this one in the process.
                         */
                        List<String> defaultZoneMembership = repositoryHelper.getStringArrayProperty(serviceName,
                                                                                                    OpenMetadataProperty.DEFAULT_ZONE_MEMBERSHIP.name,
                                                                                                    properties,
                                                                                                    methodName);

                        String iscQualifiedName = repositoryHelper.getStringProperty(serviceName,
                                                                                    OpenMetadataProperty.ISC_QUALIFIED_NAME.name,
                                                                                    properties,
                                                                                    methodName);
                        /*
                         * The request parameters this engine action ran with are carried forward to the next
                         * step, with anything the governance service supplied on completion laid over the top.
                         *
                         * A governance service that has nothing to add says so by supplying nothing, and most
                         * of them do.  Passing that straight on meant the next step started with no request
                         * parameters at all - so a value given to the process when it was requested reached
                         * the first step, survived only as long as each service happened to hand it on, and
                         * was silently gone from there.  The visible version of this was a survey process
                         * asked to write its report to a particular directory: the first two steps saw the
                         * setting, the step that writes the report did not, and it used its default instead.
                         *
                         * Overlaying rather than replacing keeps a service able to add a parameter or change
                         * one for the steps that follow it, which is what completion request parameters are
                         * for - it just can no longer erase the rest by staying silent.
                         */
                        Map<String, String> onwardRequestParameters = new HashMap<>();

                        Map<String, String> thisActionsRequestParameters = repositoryHelper.getStringMapFromProperty(serviceName,
                                                                                                                     OpenMetadataProperty.REQUEST_PARAMETERS.name,
                                                                                                                     engineActionEntity.getProperties(),
                                                                                                                     methodName);

                        if (thisActionsRequestParameters != null)
                        {
                            onwardRequestParameters.putAll(thisActionsRequestParameters);
                        }

                        if (callerRequestParameters != null)
                        {
                            onwardRequestParameters.putAll(callerRequestParameters);
                        }

                        String processInstanceGUID = this.getProcessInstanceGUID(engineActionEntity, methodName);

                        if ((processInstanceGUID != null) && (storedStatus != ActivityStatus.IN_PROGRESS.getOrdinal()))
                        {
                            /*
                             * An engine action can finish without ever reaching IN_PROGRESS - for example, it
                             * fails while its governance service is being activated.  If it was the first
                             * engine action, the process instance is still showing one of its early statuses.
                             * It moves to IN_PROGRESS now, before any next step is started, so that it never
                             * picks up the early statuses of a later engine action.  The first engine action has
                             * no start time to copy, so the process starts when that action finished.
                             */
                            this.markProcessInstanceInProgress(userId,
                                                               processInstanceGUID,
                                                               completionTime,
                                                               effectiveTime,
                                                               methodName);
                        }

                        int nextEngineActionCount = this.initiateNextEngineActions(userId,
                                                                                   engineActionGUID,
                                                                                   iscQualifiedName,
                                                                                   governanceActionProcessStepGUID,
                                                                                   anchorGUID,
                                                                                   processName,
                                                                                   requesterUserId,
                                                                                   outputGuards,
                                                                                   newActionTargets,
                                                                                   onwardRequestParameters.isEmpty() ? null : onwardRequestParameters,
                                                                                   effectiveTime,
                                                                                   defaultZoneMembership,
                                                                                   methodName);

                        /*
                         * When this engine action leads on to another, the process is not over.  When it does
                         * not - whether because it was the last step on its flow, or because none of its output
                         * guards matched a next step - the process may still be running on a parallel flow, so
                         * it is complete only if none of its engine actions are left unfinished.
                         */
                        if ((processInstanceGUID != null) && (nextEngineActionCount == 0))
                        {
                            this.completeProcessInstanceIfFinished(userId,
                                                                   processInstanceGUID,
                                                                   processName,
                                                                   status,
                                                                   completionTime,
                                                                   effectiveTime,
                                                                   methodName);
                        }
                    }
                    else
                    {
                        this.throwEngineActionNotUpdatable(userId, processingEngineUserId, engineActionGUID, methodName);
                    }
                }
            }
            else
            {
                throw new PropertyServerException(GenericHandlersErrorCode.MISSING_ENGINE_ACTION_PROPERTIES.getMessageDefinition(engineActionGUID,
                                                                                                                                 guidParameterName,
                                                                                                                                 serviceName,
                                                                                                                                 methodName),
                                                  this.getClass().getName(),
                                                  methodName);
            }
        }
        else
        {
            throw new PropertyServerException(GenericHandlersErrorCode.MISSING_ENGINE_ACTION.getMessageDefinition(engineActionGUID,
                                                                                                                  guidParameterName,
                                                                                                                  serviceName,
                                                                                                                  methodName),
                                              this.getClass().getName(),
                                              methodName);
        }
    }


    /**
     * Mark all the action targets as complete if they are not set up with a status already.
     *
     * @param userId calling user
     * @param engineActionGUID completed governance action
     * @param status completion status
     * @param effectiveTime  the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     *
     * @throws InvalidParameterException problem with guid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    private void markActionTargetsAsComplete(String       userId,
                                             String       engineActionGUID,
                                             Date         effectiveTime,
                                             int          status) throws InvalidParameterException,
                                                                         UserNotAuthorizedException,
                                                                         PropertyServerException
    {
        final String methodName = "markActionTargetsAsComplete";
        final String guidParameterName = "engineActionGUID";

        this.validateEntityAndAnchorForRead(userId,
                                            engineActionGUID,
                                            guidParameterName,
                                            OpenMetadataType.ENGINE_ACTION.typeName,
                                            true,
                                            false,
                                            true,
                                            false,
                                            effectiveTime,
                                            methodName);

        List<Relationship> actionTargetRelationships = repositoryHandler.getRelationshipsByType(userId,
                                                                                                engineActionGUID,
                                                                                                OpenMetadataType.ENGINE_ACTION.typeName,
                                                                                                OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeGUID,
                                                                                                OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeName,
                                                                                                2,
                                                                                                null,
                                                                                                null,
                                                                                                SequencingOrder.CREATION_DATE_RECENT,
                                                                                                null,
                                                                                                true,
                                                                                                false,
                                                                                                0, 0,
                                                                                                effectiveTime,
                                                                                                methodName);

        if (actionTargetRelationships != null)
        {
            for (Relationship actionTarget : actionTargetRelationships)
            {
                if (actionTarget != null)
                {
                    InstanceProperties actionTargetProperties = actionTarget.getProperties();

                    if (actionTargetProperties.getPropertyValue(OpenMetadataProperty.ACTIVITY_STATUS.name) == null)
                    {
                        InstanceProperties newActionTargetProperties;

                        try
                        {
                            newActionTargetProperties = repositoryHelper.addEnumPropertyToInstance(serviceName,
                                                                                                   actionTarget.getProperties(),
                                                                                                   OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                                                   ActivityStatus.getOpenTypeGUID(),
                                                                                                   ActivityStatus.getOpenTypeName(),
                                                                                                   status,
                                                                                                   methodName);
                        }
                        catch (TypeErrorException error)
                        {
                            throw new PropertyServerException(error);
                        }

                        newActionTargetProperties = repositoryHelper.addDatePropertyToInstance(serviceName,
                                                                                               newActionTargetProperties,
                                                                                               OpenMetadataProperty.COMPLETION_TIME.name,
                                                                                               new Date(),
                                                                                               methodName);

                        /*
                         * The provenance from the action target is used on this request so that action targets from
                         * archives can be updated.
                         */
                        repositoryHandler.updateRelationshipProperties(userId,
                                                                       actionTarget.getMetadataCollectionId(),
                                                                       actionTarget.getMetadataCollectionName(),
                                                                       actionTarget,
                                                                       newActionTargetProperties,
                                                                       methodName);
                    }
                }
            }
        }
    }


    /**
     * An engine action has completed - are there any follow-on actions to run?  This would occur if the engine action is
     * part of a GovernanceActionProcess.  In this case it would be linked to a GovernanceActionProcessStep which is part of an execution template
     * for the GovernanceActionProcess.  The GovernanceActionProcessStep is, in turn, potentially linked to one or more GovernanceActionProcessSteps
     * that identify follow-on engine actions.
     *
     * @param userId calling user
     * @param previousEngineActionGUID unique identifier of engine action that has just completed
     * @param iscQualifiedName qualified name from the information supply chain
     * @param previousGovernanceActionProcessStepGUID governance action process driving previous engine action(s)
     * @param anchorGUID unique identifier of the governance action process instance that anchors the engine actions of the process
     * @param processName name of initiating process (if any)
     * @param requesterUserId original requesting user
     * @param outputGuards guards set up by the previous action(s)
     * @param newActionTargets unique identifiers of the elements for future governance actions to work on
     * @param callerRequestParameters set of request parameters gathered so far in the process
     * @param effectiveTime             the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param defaultZoneMembership governance zones for the elements created by the governance service(s)
     * @param methodName calling method
     * @return the number of engine actions that are now waiting to run as a result of this completion
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    private int initiateNextEngineActions(String                userId,
                                          String                previousEngineActionGUID,
                                          String                iscQualifiedName,
                                          String                previousGovernanceActionProcessStepGUID,
                                          String                anchorGUID,
                                          String                processName,
                                          String                requesterUserId,
                                          List<String>          outputGuards,
                                          List<NewActionTarget> newActionTargets,
                                          Map<String, String>   callerRequestParameters,
                                          Date                  effectiveTime,
                                          List<String>          defaultZoneMembership,
                                          String                methodName) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        final String nextGovernanceActionProcessStepParameterName = "nextActionProcessStep.getEntityTwoProxy().getGUID()";

        int nextEngineActionCount = 0;

        /*
         * Only need to do something if the completing engine action is part of a process.
         */
        if (previousGovernanceActionProcessStepGUID != null)
        {
            /*
             * The governance action process step links to the list of next action types.
             */
            List<Relationship> nextActionProcessSteps = repositoryHandler.getRelationshipsByType(userId,
                                                                                                 previousGovernanceActionProcessStepGUID,
                                                                                                 OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName,
                                                                                                 OpenMetadataType.NEXT_GOVERNANCE_ACTION_PROCESS_STEP_RELATIONSHIP.typeGUID,
                                                                                                 OpenMetadataType.NEXT_GOVERNANCE_ACTION_PROCESS_STEP_RELATIONSHIP.typeName,
                                                                                                 2,
                                                                                                 null,
                                                                                                 null,
                                                                                                 SequencingOrder.CREATION_DATE_RECENT,
                                                                                                 null,
                                                                                                 false,
                                                                                                 false,
                                                                                                 0,
                                                                                                 0,
                                                                                                 effectiveTime,
                                                                                                 methodName);
            if ((nextActionProcessSteps != null) && (! nextActionProcessSteps.isEmpty()))
            {
                /*
                 * There are potential follow-on actions.  Need to loop though each one to evaluate if the output guards
                 * permit it to execute.
                 */
                for (Relationship nextActionProcessStep : nextActionProcessSteps)
                {
                    if (nextActionProcessStep != null)
                    {
                        String guard = repositoryHelper.getStringProperty(serviceName,
                                                                          OpenMetadataProperty.GUARD.name,
                                                                          nextActionProcessStep.getProperties(),
                                                                          methodName);

                        boolean mandatoryGuard = repositoryHelper.getBooleanProperty(serviceName,
                                                                                     OpenMetadataProperty.MANDATORY_GUARD.name,
                                                                                     nextActionProcessStep.getProperties(),
                                                                                     methodName);

                        boolean validNextAction = (guard == null);

                        if ((guard != null) && (outputGuards != null))
                        {
                            for (String outputGuard : outputGuards)
                            {
                                if (outputGuard != null)
                                {
                                    if (outputGuard.equals(guard))
                                    {
                                        validNextAction = true;
                                    }
                                }
                            }
                        }

                        if (validNextAction)
                        {
                            /*
                             * The guard matches so the next action is valid.  A new instance of the action is typically initiated.
                             * However, if there is an instance of this engine action waiting for mandatory guards to begin,
                             * then this result is attached to the waiting engine action.
                             */
                            String nextEngineActionGUID = this.prepareEngineActionFromProcessStep(userId,
                                                                                                  anchorGUID,
                                                                                                  nextActionProcessStep.getEntityTwoProxy().getGUID(),
                                                                                                  nextGovernanceActionProcessStepParameterName,
                                                                                                  guard,
                                                                                                  mandatoryGuard,
                                                                                                  null,
                                                                                                  previousEngineActionGUID,
                                                                                                  iscQualifiedName,
                                                                                                  requesterUserId,
                                                                                                  callerRequestParameters,
                                                                                                  null,
                                                                                                  null,
                                                                                                  newActionTargets,
                                                                                                  processName,
                                                                                                  null,
                                                                                                  null,
                                                                                                  null,
                                                                                                  defaultZoneMembership,
                                                                                                  methodName);

                            /*
                             * A null means that the next step only runs once and has already been triggered.
                             * Otherwise the engine action is either new or one that was already waiting for
                             * the mandatory guards of this step - either way it has still to run.
                             */
                            if (nextEngineActionGUID != null)
                            {
                                nextEngineActionCount++;
                            }
                        }
                    }
                }
            }
        }

        return nextEngineActionCount;
    }


    /**
     * Return the unique identifier of the governance action process instance that an engine action is part of.
     * The engine actions of a governance action process are anchored to its process instance - see
     * initiateGovernanceActionProcess.
     *
     * @param engineActionEntity engine action
     * @param methodName calling method
     * @return unique identifier of the process instance, or null if the engine action is not part of a governance action process
     */
    private String getProcessInstanceGUID(EntityDetail engineActionEntity,
                                          String       methodName)
    {
        AnchorIdentifiers anchorIdentifiers = this.getAnchorsFromAnchorsClassification(engineActionEntity, methodName);

        if ((anchorIdentifiers != null) &&
                (anchorIdentifiers.anchorGUID != null) &&
                (OpenMetadataType.GOVERNANCE_ACTION_PROCESS_INSTANCE.typeName.equals(anchorIdentifiers.anchorTypeName)))
        {
            return anchorIdentifiers.anchorGUID;
        }

        return null;
    }


    /**
     * Is the process instance still showing one of the statuses it copies from its first engine action?
     * A process instance created before its status was maintained has no status, and is treated the same way.
     *
     * @param processInstanceProperties properties of the process instance
     * @return boolean flag
     */
    private boolean isProcessInstanceStarting(InstanceProperties processInstanceProperties)
    {
        if ((processInstanceProperties == null) ||
                (processInstanceProperties.getPropertyValue(OpenMetadataProperty.ACTIVITY_STATUS.name) == null))
        {
            return ! this.isProcessInstanceFinished(processInstanceProperties);
        }

        return STARTING_PROCESS_ACTIVITY_STATUSES.contains(this.getActionStatus(OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                                processInstanceProperties));
    }


    /**
     * Has the process instance finished?  Its status is taken from the engine action that finished last.
     * A process instance created before its status was maintained only has its completion time.
     *
     * @param processInstanceProperties properties of the process instance
     * @return boolean flag
     */
    private boolean isProcessInstanceFinished(InstanceProperties processInstanceProperties)
    {
        if (processInstanceProperties == null)
        {
            return false;
        }

        if (processInstanceProperties.getPropertyValue(OpenMetadataProperty.ACTIVITY_STATUS.name) == null)
        {
            return (processInstanceProperties.getPropertyValue(OpenMetadataProperty.COMPLETION_TIME.name) != null);
        }

        return FINISHED_ACTIVITY_STATUSES.contains(this.getActionStatus(OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                        processInstanceProperties));
    }


    /**
     * Retrieve a governance action process instance.
     *
     * @param userId calling user
     * @param processInstanceGUID unique identifier of the process instance
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return process instance entity
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    private EntityDetail getProcessInstance(String userId,
                                            String processInstanceGUID,
                                            Date   effectiveTime,
                                            String methodName) throws InvalidParameterException,
                                                                      UserNotAuthorizedException,
                                                                      PropertyServerException
    {
        final String guidParameterName = "processInstanceGUID";

        return this.getEntityFromRepository(userId,
                                            processInstanceGUID,
                                            guidParameterName,
                                            OpenMetadataType.GOVERNANCE_ACTION_PROCESS_INSTANCE.typeName,
                                            null,
                                            null,
                                            false,
                                            false,
                                            effectiveTime,
                                            methodName);
    }


    /**
     * Update the properties of a governance action process instance that record the progress of its run.
     * Null values leave the stored value unchanged.
     *
     * @param userId calling user
     * @param processInstanceEntity process instance to update
     * @param activityStatus new status
     * @param requestedStartTime requested start time
     * @param startTime start time
     * @param completionTime completion time
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    private void updateProcessInstance(String         userId,
                                       EntityDetail   processInstanceEntity,
                                       ActivityStatus activityStatus,
                                       Date           requestedStartTime,
                                       Date           startTime,
                                       Date           completionTime,
                                       Date           effectiveTime,
                                       String         methodName) throws InvalidParameterException,
                                                                         UserNotAuthorizedException,
                                                                         PropertyServerException
    {
        final String guidParameterName = "processInstanceGUID";

        InstanceProperties properties;

        try
        {
            properties = repositoryHelper.addEnumPropertyToInstance(serviceName,
                                                                    null,
                                                                    OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                    ActivityStatus.getOpenTypeGUID(),
                                                                    ActivityStatus.getOpenTypeName(),
                                                                    activityStatus.getOrdinal(),
                                                                    methodName);
        }
        catch (TypeErrorException error)
        {
            throw new InvalidParameterException(error, OpenMetadataProperty.ACTIVITY_STATUS.name);
        }

        properties = repositoryHelper.addDatePropertyToInstance(serviceName,
                                                                properties,
                                                                OpenMetadataProperty.REQUESTED_START_TIME.name,
                                                                requestedStartTime,
                                                                methodName);

        properties = repositoryHelper.addDatePropertyToInstance(serviceName,
                                                                properties,
                                                                OpenMetadataProperty.START_TIME.name,
                                                                startTime,
                                                                methodName);

        properties = repositoryHelper.addDatePropertyToInstance(serviceName,
                                                                properties,
                                                                OpenMetadataProperty.COMPLETION_TIME.name,
                                                                completionTime,
                                                                methodName);

        this.updateBeanInRepository(userId,
                                    processInstanceEntity.getMetadataCollectionId(),
                                    processInstanceEntity.getMetadataCollectionName(),
                                    processInstanceEntity.getGUID(),
                                    guidParameterName,
                                    OpenMetadataType.GOVERNANCE_ACTION_PROCESS_INSTANCE.typeGUID,
                                    OpenMetadataType.GOVERNANCE_ACTION_PROCESS_INSTANCE.typeName,
                                    false,
                                    false,
                                    properties,
                                    true,
                                    effectiveTime,
                                    methodName);
    }


    /**
     * A governance action process instance follows the status of its first engine action - REQUESTED, APPROVED,
     * WAITING, ACTIVATING - until that action is IN_PROGRESS.  The process instance then stays IN_PROGRESS until
     * its last engine action finishes.  Once it is IN_PROGRESS, the status changes of later engine actions are
     * ignored, so it is only the first engine action that is followed.
     *
     * @param userId calling user
     * @param engineActionEntity engine action whose status has changed
     * @param engineActionStatus the engine action's new status
     * @param engineActionStartTime the start time recorded on the engine action if it is now IN_PROGRESS
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    private void followFirstEngineAction(String       userId,
                                         EntityDetail engineActionEntity,
                                         int          engineActionStatus,
                                         Date         engineActionStartTime,
                                         Date         effectiveTime,
                                         String       methodName) throws InvalidParameterException,
                                                                         UserNotAuthorizedException,
                                                                         PropertyServerException
    {
        ActivityStatus newStatus = this.getActivityStatus(engineActionStatus);

        if (! ACTIVE_ACTIVITY_STATUSES.contains(newStatus))
        {
            return;
        }

        String processInstanceGUID = this.getProcessInstanceGUID(engineActionEntity, methodName);

        if (processInstanceGUID == null)
        {
            return;
        }

        EntityDetail processInstanceEntity = this.getProcessInstance(userId, processInstanceGUID, effectiveTime, methodName);

        if ((processInstanceEntity == null) || (! this.isProcessInstanceStarting(processInstanceEntity.getProperties())))
        {
            return;
        }

        InstanceProperties processInstanceProperties = processInstanceEntity.getProperties();

        /*
         * The requested start time is set from the caller when the process instance is created.  When the
         * caller did not supply one, it is taken from the first engine action, which adds the wait time of the
         * first step.
         */
        Date requestedStartTime = null;

        if ((processInstanceProperties == null) ||
                (processInstanceProperties.getPropertyValue(OpenMetadataProperty.REQUESTED_START_TIME.name) == null))
        {
            requestedStartTime = repositoryHelper.getDateProperty(serviceName,
                                                                  OpenMetadataProperty.REQUESTED_START_TIME.name,
                                                                  engineActionEntity.getProperties(),
                                                                  methodName);
        }

        /*
         * The process starts when its first engine action does, so the two start times are the same.
         */
        Date startTime = null;

        if ((newStatus == ActivityStatus.IN_PROGRESS) &&
                ((processInstanceProperties == null) ||
                         (processInstanceProperties.getPropertyValue(OpenMetadataProperty.START_TIME.name) == null)))
        {
            startTime = (engineActionStartTime == null) ? new Date() : engineActionStartTime;
        }

        if ((requestedStartTime == null) && (startTime == null) &&
                (processInstanceProperties != null) &&
                (processInstanceProperties.getPropertyValue(OpenMetadataProperty.ACTIVITY_STATUS.name) != null) &&
                (newStatus == this.getActionStatus(OpenMetadataProperty.ACTIVITY_STATUS.name, processInstanceProperties)))
        {
            return;
        }

        this.updateProcessInstance(userId,
                                   processInstanceEntity,
                                   newStatus,
                                   requestedStartTime,
                                   startTime,
                                   null,
                                   effectiveTime,
                                   methodName);
    }


    /**
     * Move a process instance to IN_PROGRESS if it is still showing one of the statuses it copies from its first
     * engine action.  This is needed when the first engine action finishes without reaching IN_PROGRESS.
     *
     * @param userId calling user
     * @param processInstanceGUID unique identifier of the process instance
     * @param startTime start time for the process instance, if it has none
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    private void markProcessInstanceInProgress(String userId,
                                               String processInstanceGUID,
                                               Date   startTime,
                                               Date   effectiveTime,
                                               String methodName) throws InvalidParameterException,
                                                                         UserNotAuthorizedException,
                                                                         PropertyServerException
    {
        EntityDetail processInstanceEntity = this.getProcessInstance(userId, processInstanceGUID, effectiveTime, methodName);

        if ((processInstanceEntity != null) && (this.isProcessInstanceStarting(processInstanceEntity.getProperties())))
        {
            Date newStartTime = null;

            if ((processInstanceEntity.getProperties() == null) ||
                    (processInstanceEntity.getProperties().getPropertyValue(OpenMetadataProperty.START_TIME.name) == null))
            {
                newStartTime = startTime;
            }

            this.updateProcessInstance(userId,
                                       processInstanceEntity,
                                       ActivityStatus.IN_PROGRESS,
                                       null,
                                       newStartTime,
                                       null,
                                       effectiveTime,
                                       methodName);
        }
    }


    /**
     * An engine action of a governance action process has finished and has not led on to another.  The process
     * may still be running on a parallel flow, so it is only complete when none of its engine actions are left
     * unfinished.  It then takes the status of this engine action, which is the last to finish.
     *
     * @param userId calling user
     * @param processInstanceGUID unique identifier of the process instance
     * @param processName qualified name of the process instance, which is the process name of each of its engine actions
     * @param lastEngineActionStatus status ordinal of the engine action that has just finished
     * @param lastEngineActionCompletionTime completion time recorded on the engine action that has just finished
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    private void completeProcessInstanceIfFinished(String userId,
                                                   String processInstanceGUID,
                                                   String processName,
                                                   int    lastEngineActionStatus,
                                                   Date   lastEngineActionCompletionTime,
                                                   Date   effectiveTime,
                                                   String methodName) throws InvalidParameterException,
                                                                             UserNotAuthorizedException,
                                                                             PropertyServerException
    {
        if (processName == null)
        {
            return;
        }

        /*
         * Only one unfinished engine action is needed to show that the process is still running.
         */
        List<EntityDetail> unfinishedEngineActions = repositoryHandler.findEntities(userId,
                                                                                    OpenMetadataType.ENGINE_ACTION.typeGUID,
                                                                                    null,
                                                                                    this.getUnfinishedEngineActionSearchProperties(processName, methodName),
                                                                                    null,
                                                                                    null,
                                                                                    null,
                                                                                    null,
                                                                                    SequencingOrder.CREATION_DATE_RECENT,
                                                                                    false,
                                                                                    false,
                                                                                    0,
                                                                                    1,
                                                                                    effectiveTime,
                                                                                    methodName);

        if ((unfinishedEngineActions == null) || (unfinishedEngineActions.isEmpty()))
        {
            this.completeProcessInstance(userId,
                                         processInstanceGUID,
                                         this.getActivityStatus(lastEngineActionStatus),
                                         lastEngineActionCompletionTime,
                                         effectiveTime,
                                         methodName);
        }
    }


    /**
     * Record that a governance action process instance has finished, unless it has already finished, in which
     * case the record of how it finished is kept.
     *
     * @param userId calling user
     * @param processInstanceGUID unique identifier of the process instance
     * @param finalStatus status to give the process instance
     * @param completionTime completion time to give the process instance
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    private void completeProcessInstance(String         userId,
                                         String         processInstanceGUID,
                                         ActivityStatus finalStatus,
                                         Date           completionTime,
                                         Date           effectiveTime,
                                         String         methodName) throws InvalidParameterException,
                                                                           UserNotAuthorizedException,
                                                                           PropertyServerException
    {
        EntityDetail processInstanceEntity = this.getProcessInstance(userId, processInstanceGUID, effectiveTime, methodName);

        if ((processInstanceEntity != null) && (! this.isProcessInstanceFinished(processInstanceEntity.getProperties())))
        {
            this.updateProcessInstance(userId,
                                       processInstanceEntity,
                                       finalStatus,
                                       null,
                                       null,
                                       completionTime,
                                       effectiveTime,
                                       methodName);
        }
    }


    /**
     * Build the search properties that select the engine actions of a process instance that have not finished.
     *
     * @param processName qualified name of the process instance, which is the process name of each of its engine actions
     * @param methodName calling method
     * @return search properties
     *
     * @throws InvalidParameterException the activity status enum is not known to the repository
     */
    private SearchProperties getUnfinishedEngineActionSearchProperties(String processName,
                                                                       String methodName) throws InvalidParameterException
    {
        List<PropertyCondition> conditions = new ArrayList<>();

        conditions.add(this.getExactStringCondition(OpenMetadataProperty.PROCESS_NAME.name,
                                                    processName,
                                                    methodName));

        PropertyCondition statusCondition = new PropertyCondition();

        statusCondition.setNestedConditions(this.getActivityStatusSearchProperties(CANCELLABLE_ACTIVITY_STATUSES, methodName));

        conditions.add(statusCondition);

        SearchProperties searchProperties = new SearchProperties();

        searchProperties.setConditions(conditions);
        searchProperties.setMatchCriteria(MatchCriteria.ALL);

        return searchProperties;
    }


    /**
     * Return the list of guards that must be satisfied for the engine action to run.  This is specified in the NextGovernanceActionProcessStep
     * relationships connected to the governance action process step that initiates the engine action.
     *
     * @param userId calling user
     * @param governanceActionProcessStepGUID unique identifier of the governance action process step initiating the governance action
     *
     * @return list of mandatory guards (or null)
     *
     * @throws InvalidParameterException problem with GUID
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    private List<String> getMandatoryGuards(String userId,
                                            String governanceActionProcessStepGUID) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException
    {
        final String methodName = "getMandatoryGuards";

        List<Relationship> dependedOnActionProcessSteps = repositoryHandler.getRelationshipsByType(userId,
                                                                                                   governanceActionProcessStepGUID,
                                                                                                   OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName,
                                                                                                   OpenMetadataType.NEXT_GOVERNANCE_ACTION_PROCESS_STEP_RELATIONSHIP.typeGUID,
                                                                                                   OpenMetadataType.NEXT_GOVERNANCE_ACTION_PROCESS_STEP_RELATIONSHIP.typeName,
                                                                                                   1,
                                                                                                   null,
                                                                                                   null,
                                                                                                   SequencingOrder.CREATION_DATE_RECENT,
                                                                                                   null,
                                                                                                   false,
                                                                                                   false,
                                                                                                   0, 0,
                                                                                                   null,
                                                                                                   methodName);
        if (dependedOnActionProcessSteps != null)
        {
            List<String> mandatoryGuards = new ArrayList<>();

            for (Relationship dependedOnActionType : dependedOnActionProcessSteps)
            {
                /*
                 * The interesting relationships are those that have the Governance ActionType at end2.
                 */
                if ((dependedOnActionType != null) && (dependedOnActionType.getEntityTwoProxy() != null) &&
                    (governanceActionProcessStepGUID.equals(dependedOnActionType.getEntityTwoProxy().getGUID())))
                {
                    boolean mandatoryGuard = repositoryHelper.getBooleanProperty(serviceName,
                                                                                 OpenMetadataProperty.MANDATORY_GUARD.name,
                                                                                 dependedOnActionType.getProperties(),
                                                                                 methodName);
                    if (mandatoryGuard)
                    {
                        String guard = repositoryHelper.getStringProperty(serviceName,
                                                                          OpenMetadataProperty.GUARD.name,
                                                                          dependedOnActionType.getProperties(),
                                                                          methodName);
                        if (guard != null)
                        {
                            mandatoryGuards.add(guard);
                        }
                    }
                }
            }

            if (mandatoryGuards.isEmpty())
            {
                return null;
            }

            return mandatoryGuards;
        }

        return null;
    }


    /**
     * Retrieve the engine actions that are known to this server.
     *
     * @param userId userId of caller
     * @param startFrom starting from position
     * @param pageSize maximum elements to return
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return list of engine action elements
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    public List<B> getEngineActions(String       userId,
                                    int          startFrom,
                                    int          pageSize,
                                    Date         effectiveTime,
                                    String       methodName) throws InvalidParameterException,
                                                                    UserNotAuthorizedException,
                                                                    PropertyServerException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        int queryPageSize = invalidParameterHandler.validatePaging(startFrom, pageSize, methodName);

        List<EntityDetail> retrievedEntities = this.getEntitiesByType(userId,
                                                                      OpenMetadataType.ENGINE_ACTION.typeGUID,
                                                                      OpenMetadataType.ENGINE_ACTION.typeName,
                                                                      null,
                                                                      null,
                                                                      SequencingOrder.CREATION_DATE_RECENT,
                                                                      null,
                                                                      false,
                                                                      false,
                                                                      startFrom,
                                                                      queryPageSize,
                                                                      effectiveTime,
                                                                      methodName);

        if (retrievedEntities != null)
        {
            List<B> results  = new ArrayList<>();

            for (EntityDetail nextEngineAction : retrievedEntities)
            {
                B bean = this.getReadableEngineAction(userId, nextEngineAction, effectiveTime, methodName);

                if (bean != null)
                {
                    results.add(bean);
                }
            }

            return results;
        }

        return null;
    }


    /**
     * Build the search properties that select elements whose activity status is any one of those supplied.
     * <br><br>
     * The value for each condition is built with {@code addEnumPropertyToInstance} rather than by naming the
     * enum directly.  That helper looks the symbolic name up in the {@code ActivityStatus} type definition by
     * ordinal, which is exactly how the value was written when the element was stored - and the symbolic name
     * is what the repositories compare on ({@code EnumPropertyValue.valueAsObject} returns it, and the
     * PostgreSQL query builder renders it).  Deriving it the same way on both sides means these conditions
     * cannot drift from the stored values if the type definition changes.
     *
     * @param activityStatuses statuses to match, any one of which will do
     * @param methodName calling method
     * @return search properties matching any of the supplied statuses
     *
     * @throws InvalidParameterException the activity status enum is not known to the repository
     */
    private SearchProperties getActivityStatusSearchProperties(List<ActivityStatus> activityStatuses,
                                                               String               methodName) throws InvalidParameterException
    {
        List<PropertyCondition> conditions = new ArrayList<>();

        for (ActivityStatus activityStatus : activityStatuses)
        {
            InstanceProperties statusProperties;

            try
            {
                statusProperties = repositoryHelper.addEnumPropertyToInstance(serviceName,
                                                                              null,
                                                                              OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                              ActivityStatus.getOpenTypeGUID(),
                                                                              ActivityStatus.getOpenTypeName(),
                                                                              activityStatus.getOrdinal(),
                                                                              methodName);
            }
            catch (TypeErrorException error)
            {
                throw new InvalidParameterException(error, OpenMetadataProperty.ACTIVITY_STATUS.name);
            }

            PropertyCondition condition = new PropertyCondition();

            condition.setProperty(OpenMetadataProperty.ACTIVITY_STATUS.name);
            condition.setOperator(PropertyComparisonOperator.EQ);
            condition.setValue(statusProperties.getPropertyValue(OpenMetadataProperty.ACTIVITY_STATUS.name));

            conditions.add(condition);
        }

        SearchProperties searchProperties = new SearchProperties();

        searchProperties.setConditions(conditions);

        /*
         * ANY, because the statuses are alternatives.  There is no IN operator in
         * PropertyComparisonOperator, so a set membership test is expressed as an OR of equalities.
         */
        searchProperties.setMatchCriteria(MatchCriteria.ANY);

        return searchProperties;
    }


    /**
     * Build a condition that matches an exact string property value.
     * <br><br>
     * The value is built with {@code addStringPropertyToInstance} for the same reason the enum conditions are
     * built with {@code addEnumPropertyToInstance}: it is the helper that wrote the stored value, so the two
     * sides of the comparison are constructed the same way.
     *
     * @param propertyName property to match
     * @param propertyValue value it must have
     * @param methodName calling method
     * @return the condition
     */
    private PropertyCondition getExactStringCondition(String propertyName,
                                                      String propertyValue,
                                                      String methodName)
    {
        InstanceProperties properties = repositoryHelper.addStringPropertyToInstance(serviceName,
                                                                                     null,
                                                                                     propertyName,
                                                                                     propertyValue,
                                                                                     methodName);

        PropertyCondition condition = new PropertyCondition();

        condition.setProperty(propertyName);
        condition.setOperator(PropertyComparisonOperator.EQ);
        condition.setValue(properties.getPropertyValue(propertyName));

        return condition;
    }


    /**
     * Retrieve the engine actions that are still in progress.
     * <br><br>
     * The status selection is pushed down into the repository rather than being applied to the results of a
     * query for every engine action.  That matters for more than speed.  A metadata store accumulates engine
     * actions indefinitely and the great majority of them are finished, so filtering afterwards meant reading
     * a page of mostly-completed actions to find the few that were live.
     * <br><br>
     * It also made the paging wrong.  {@code startFrom} and {@code pageSize} were applied to the unfiltered
     * query, so a caller asking for ten active actions received however many of an arbitrary ten engine
     * actions happened to be active - frequently none, while more sat on later pages - and {@code startFrom}
     * skipped over completed actions rather than over results. With the filter in the query, a page is a page
     * of active engine actions.
     *
     * @param userId userId of caller
     * @param startFrom starting from position
     * @param pageSize maximum elements to return
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return list of engine action elements
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    public List<B> getActiveEngineActions(String       userId,
                                          int          startFrom,
                                          int          pageSize,
                                          Date         effectiveTime,
                                          String       methodName) throws InvalidParameterException,
                                                                          UserNotAuthorizedException,
                                                                          PropertyServerException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        int queryPageSize = invalidParameterHandler.validatePaging(startFrom, pageSize, methodName);

        SearchProperties searchProperties = this.getActivityStatusSearchProperties(ACTIVE_ACTIVITY_STATUSES, methodName);

        List<EntityDetail> retrievedEntities = repositoryHandler.findEntities(userId,
                                                                              OpenMetadataType.ENGINE_ACTION.typeGUID,
                                                                              null,
                                                                              searchProperties,
                                                                              null,
                                                                              null,
                                                                              null,
                                                                              null,
                                                                              SequencingOrder.CREATION_DATE_RECENT,
                                                                              false,
                                                                              false,
                                                                              startFrom,
                                                                              queryPageSize,
                                                                              effectiveTime,
                                                                              methodName);

        if (retrievedEntities != null)
        {
            List<B> results  = new ArrayList<>();

            for (EntityDetail nextEngineAction : retrievedEntities)
            {
                B bean = this.getReadableEngineAction(userId, nextEngineAction, effectiveTime, methodName);

                if (bean != null)
                {
                    results.add(bean);
                }
            }

            return results;
        }

        return null;
    }


    /**
     * Retrieve the engine actions that are approved to run on a governance engine and that no engine host has
     * claimed yet.  An engine host sweeps for these every few seconds in case it missed the event announcing
     * them.  It used to page through every active engine action on the server - with their action targets and
     * requesters - and discard the ones for other engines and in other states.  Both selections are now pushed
     * into the repository.
     *
     * @param userId userId of caller
     * @param governanceEngineGUID unique identifier of governance engine
     * @param startFrom starting from position
     * @param pageSize maximum elements to return
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return list of engine action elements
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    public List<B> getApprovedEngineActions(String       userId,
                                            String       governanceEngineGUID,
                                            int          startFrom,
                                            int          pageSize,
                                            Date         effectiveTime,
                                            String       methodName) throws InvalidParameterException,
                                                                            UserNotAuthorizedException,
                                                                            PropertyServerException
    {
        final String guidParameterName = "governanceEngineGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(governanceEngineGUID, guidParameterName, methodName);
        int queryPageSize = invalidParameterHandler.validatePaging(startFrom, pageSize, methodName);

        List<PropertyCondition> conditions = new ArrayList<>();

        conditions.add(this.getExactStringCondition(OpenMetadataProperty.EXECUTOR_ENGINE_GUID.name,
                                                    governanceEngineGUID,
                                                    methodName));

        PropertyCondition statusCondition = new PropertyCondition();

        statusCondition.setNestedConditions(this.getActivityStatusSearchProperties(List.of(ActivityStatus.APPROVED), methodName));

        conditions.add(statusCondition);

        SearchProperties searchProperties = new SearchProperties();

        searchProperties.setConditions(conditions);
        searchProperties.setMatchCriteria(MatchCriteria.ALL);

        List<EntityDetail> retrievedEntities = repositoryHandler.findEntities(userId,
                                                                              OpenMetadataType.ENGINE_ACTION.typeGUID,
                                                                              null,
                                                                              searchProperties,
                                                                              null,
                                                                              null,
                                                                              null,
                                                                              null,
                                                                              SequencingOrder.CREATION_DATE_RECENT,
                                                                              false,
                                                                              false,
                                                                              startFrom,
                                                                              queryPageSize,
                                                                              effectiveTime,
                                                                              methodName);

        if (retrievedEntities != null)
        {
            List<B> results = new ArrayList<>();

            for (EntityDetail nextEngineAction : retrievedEntities)
            {
                B bean = this.getReadableEngineAction(userId, nextEngineAction, effectiveTime, methodName);

                if (bean != null)
                {
                    results.add(bean);
                }
            }

            return results;
        }

        return null;
    }


    /**
     * Retrieve the engine actions that are still in progress and that have been claimed by this caller's userId.
     * This call is used when the caller restarts.
     *
     * @param userId userId of caller
     * @param governanceEngineGUID unique identifier of governance engine
     * @param startFrom starting from position
     * @param pageSize maximum elements to return
     * @param effectiveTime             the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     * @return list of engine action elements
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the metadata store.
     */
    public List<B> getActiveClaimedEngineActions(String       userId,
                                                 String       governanceEngineGUID,
                                                 int          startFrom,
                                                 int          pageSize,
                                                 Date         effectiveTime,
                                                 String       methodName) throws InvalidParameterException,
                                                                                 UserNotAuthorizedException,
                                                                                 PropertyServerException
    {
        final String guidParameterName = "governanceEngineGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(governanceEngineGUID, guidParameterName, methodName);
        int queryPageSize = invalidParameterHandler.validatePaging(startFrom, pageSize, methodName);

        /*
         * All three selections are pushed into the repository.  Only the processing engine user id was
         * before, and it is the least selective of the three: an engine host running several engines claims
         * every one of their actions as the same user, so this used to read that user's entire history of
         * engine actions - most of them finished, and many belonging to a different engine - to find the few
         * this engine is currently working on.  As with getActiveEngineActions the paging was applied to the
         * unfiltered query, so a page of results was rarely a page of claimed actions.
         *
         * The status alternatives sit in a nested ANY group inside the top-level ALL.  That is the shape
         * RepositoryHandler already uses for the effectivity window it adds to every query, so it is well
         * travelled - see RepositoryHandler.getEffectivityBound.
         */
        List<PropertyCondition> conditions = new ArrayList<>();

        conditions.add(this.getExactStringCondition(OpenMetadataProperty.PROCESSING_ENGINE_USER_ID.name,
                                                    userId,
                                                    methodName));
        conditions.add(this.getExactStringCondition(OpenMetadataProperty.EXECUTOR_ENGINE_GUID.name,
                                                    governanceEngineGUID,
                                                    methodName));

        PropertyCondition statusCondition = new PropertyCondition();

        statusCondition.setNestedConditions(this.getActivityStatusSearchProperties(CLAIMED_ACTIVITY_STATUSES, methodName));

        conditions.add(statusCondition);

        SearchProperties searchProperties = new SearchProperties();

        searchProperties.setConditions(conditions);
        searchProperties.setMatchCriteria(MatchCriteria.ALL);

        List<EntityDetail> retrievedEntities = repositoryHandler.findEntities(userId,
                                                                              OpenMetadataType.ENGINE_ACTION.typeGUID,
                                                                              null,
                                                                              searchProperties,
                                                                              null,
                                                                              null,
                                                                              null,
                                                                              null,
                                                                              SequencingOrder.CREATION_DATE_RECENT,
                                                                              false,
                                                                              false,
                                                                              startFrom,
                                                                              queryPageSize,
                                                                              effectiveTime,
                                                                              methodName);

        if (retrievedEntities != null)
        {
            List<B> results = new ArrayList<>();

            for (EntityDetail nextEngineAction : retrievedEntities)
            {
                B bean = this.getReadableEngineAction(userId, nextEngineAction, effectiveTime, methodName);

                if (bean != null)
                {
                    results.add(bean);
                }
            }

            return results;
        }

        return null;
    }


    /**
     * Retrieve the list of engine action metadata elements that contain the search string.
     * The search string is treated as a regular expression.
     *
     * @param userId calling user
     * @param searchString string to find in the properties
     * @param searchStringParameterName parameter supplying search string
     * @param startFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param forLineage return elements marked with the Memento classification?
     * @param forDuplicateProcessing do not merge elements marked as duplicates?
     * @param effectiveTime what is the effective time for related queries needed to do the update
     * @param methodName calling method
     *
     * @return list of matching metadata elements
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<B> findEngineActions(String       userId,
                                     String       searchString,
                                     String       searchStringParameterName,
                                     int          startFrom,
                                     int          pageSize,
                                     boolean      forLineage,
                                     boolean      forDuplicateProcessing,
                                     Date         effectiveTime,
                                     String       methodName) throws InvalidParameterException,
                                                                     UserNotAuthorizedException,
                                                                     PropertyServerException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateSearchString(searchString, searchStringParameterName, methodName);

        List<EntityDetail> entities = this.findEntities(userId,
                                                        searchString,
                                                        searchStringParameterName,
                                                        OpenMetadataType.ENGINE_ACTION.typeGUID,
                                                        OpenMetadataType.ENGINE_ACTION.typeName,
                                                        null,
                                                        null,
                                                        startFrom,
                                                        pageSize,
                                                        null,
                                                        null,
                                                        SequencingOrder.CREATION_DATE_RECENT,
                                                        null,
                                                        forLineage,
                                                        forDuplicateProcessing,
                                                        effectiveTime,
                                                        methodName);

        if (entities != null)
        {
            List<B> results = new ArrayList<>();

            for (EntityDetail entityDetail : entities)
            {
                B bean = this.getReadableEngineAction(userId, entityDetail, effectiveTime, methodName);

                if (bean != null)
                {
                    results.add(bean);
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
     * Retrieve the list of engine action metadata elements with a matching qualified or display name.
     * There are no wildcards supported on this request.
     *
     * @param userId calling user
     * @param name name to search for
     * @param nameParameterName name of parameter supplying name
     * @param startFrom paging start point
     * @param pageSize maximum results that can be returned
     * @param effectiveTime the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @return list of matching metadata elements
     *
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<B> getEngineActionsByName(String       userId,
                                          String       name,
                                          String       nameParameterName,
                                          int          startFrom,
                                          int          pageSize,
                                          Date         effectiveTime,
                                          String       methodName) throws InvalidParameterException,
                                                                          UserNotAuthorizedException,
                                                                          PropertyServerException
    {
        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateName(name, nameParameterName, methodName);

        List<String> specificMatchPropertyNames = new ArrayList<>();
        specificMatchPropertyNames.add(OpenMetadataProperty.QUALIFIED_NAME.name);
        specificMatchPropertyNames.add(OpenMetadataProperty.DISPLAY_NAME.name);
        specificMatchPropertyNames.add(OpenMetadataProperty.PROCESS_NAME.name);

        List<EntityDetail> entities =  this.getEntitiesByValue(userId,
                                                               name,
                                                               nameParameterName,
                                                               OpenMetadataType.ENGINE_ACTION.typeGUID,
                                                               OpenMetadataType.ENGINE_ACTION.typeName,
                                                               specificMatchPropertyNames,
                                                               true,
                                                               false,
                                                               null,
                                                               null,
                                                               null,
                                                               null,
                                                               SequencingOrder.CREATION_DATE_RECENT,
                                                               null,
                                                               false,
                                                               false,
                                                               startFrom,
                                                               pageSize,
                                                               effectiveTime,
                                                               methodName);

        if (entities != null)
        {
            List<B> results = new ArrayList<>();

            for (EntityDetail entityDetail : entities)
            {
                B bean = this.getReadableEngineAction(userId, entityDetail, effectiveTime, methodName);

                if (bean != null)
                {
                    results.add(bean);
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
     * Update the status of a specific action target. By default, these values are derived from
     * the values for the governance service.  However, if the governance service has to process many
     * target elements, then setting the status on each individual target will show the progress of the
     * governance service.
     *
     * @param userId caller's userId
     * @param actionTargetGUID unique identifier of the target element
     * @param status status enum to show its progress
     * @param startDate date/time that the governance service started processing the target
     * @param completionDate date/time that the governance process completed processing this target
     * @param completionMessage message to describe completion results or reasons for failure
     * @param effectiveTime  the time that the retrieved elements must be effective for (null for any time, new Date() for now)
     * @param methodName calling method
     *
     * @throws InvalidParameterException the action target GUID is not recognized
     * @throws UserNotAuthorizedException the governance service is not authorized to update the action target properties
     * @throws PropertyServerException a problem connecting to the metadata store
     */
    public void updateActionTargetStatus(String       userId,
                                         String       actionTargetGUID,
                                         int          status,
                                         Date         startDate,
                                         Date         completionDate,
                                         String       completionMessage,
                                         Date         effectiveTime,
                                         String       methodName) throws InvalidParameterException,
                                                                         UserNotAuthorizedException,
                                                                         PropertyServerException
    {
        final String guidParameterName = "actionTargetGUID";

        invalidParameterHandler.validateUserId(userId, methodName);
        invalidParameterHandler.validateGUID(actionTargetGUID, guidParameterName, methodName);

        Relationship actionTarget = repositoryHandler.getRelationshipByGUID(userId,
                                                                            actionTargetGUID,
                                                                            guidParameterName,
                                                                            OpenMetadataType.ACTION_TARGET_RELATIONSHIP.typeName,
                                                                            effectiveTime,
                                                                            methodName);

        if (actionTarget != null)
        {
            InstanceProperties newActionTargetProperties;

            try
            {
                newActionTargetProperties = repositoryHelper.addEnumPropertyToInstance(serviceName,
                                                                                       actionTarget.getProperties(),
                                                                                       OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                                       ActivityStatus.getOpenTypeGUID(),
                                                                                       ActivityStatus.getOpenTypeName(),
                                                                                       status,
                                                                                       methodName);
            }
            catch (TypeErrorException error)
            {
                throw new PropertyServerException(error);
            }

            newActionTargetProperties = repositoryHelper.addDatePropertyToInstance(serviceName,
                                                                                   newActionTargetProperties,
                                                                                   OpenMetadataProperty.START_TIME.name,
                                                                                   startDate,
                                                                                   methodName);

            newActionTargetProperties = repositoryHelper.addDatePropertyToInstance(serviceName,
                                                                                   newActionTargetProperties,
                                                                                   OpenMetadataProperty.COMPLETION_TIME.name,
                                                                                   completionDate,
                                                                                   methodName);

            newActionTargetProperties = repositoryHelper.addStringPropertyToInstance(serviceName,
                                                                                     newActionTargetProperties,
                                                                                     OpenMetadataProperty.COMPLETION_MESSAGE.name,
                                                                                     completionMessage,
                                                                                     methodName);

            repositoryHandler.updateRelationshipProperties(userId,
                                                           null,
                                                           null,
                                                           actionTarget,
                                                           newActionTargetProperties,
                                                           methodName);
        }
    }

    /**
     * Refuse an update to an engine action that the caller is not entitled to make, saying which of the two
     * reasons it is.
     * <br><br>
     * Only the engine host that claimed an engine action may update it, and there are two quite different ways
     * to fail that test.  Reporting both as "already being processed by ... a userId of null" told an operator
     * that another engine host held the action when in fact nobody did, and sent them looking for a contending
     * engine host that does not exist.
     * <br><br>
     * A null processing engine user means the action has not been claimed at all - ordinarily a caller that is
     * not an engine host trying to drive an action's status directly.  A processing engine user that is set but
     * is somebody else is the case the original message describes, and it is genuinely a race: two engine hosts
     * running the same governance engine both went for the action and only one of them got it.
     *
     * @param userId caller
     * @param processingEngineUserId the engine host that holds the action, or null if nobody does
     * @param engineActionGUID the engine action
     * @param methodName calling method
     *
     * @throws UserNotAuthorizedException always - this method exists to choose which message to throw with
     */
    private void throwEngineActionNotUpdatable(String userId,
                                               String processingEngineUserId,
                                               String engineActionGUID,
                                               String methodName) throws UserNotAuthorizedException
    {
        if (processingEngineUserId == null)
        {
            throw new UserNotAuthorizedException(GenericHandlersErrorCode.ENGINE_ACTION_NOT_CLAIMED.getMessageDefinition(userId,
                                                                                                                         methodName,
                                                                                                                         engineActionGUID),
                                                 this.getClass().getName(),
                                                 methodName,
                                                 userId);
        }

        throw new UserNotAuthorizedException(GenericHandlersErrorCode.INVALID_PROCESSING_USER.getMessageDefinition(userId,
                                                                                                                   methodName,
                                                                                                                   engineActionGUID,
                                                                                                                   processingEngineUserId),
                                             this.getClass().getName(),
                                             methodName,
                                             userId);
    }
}
