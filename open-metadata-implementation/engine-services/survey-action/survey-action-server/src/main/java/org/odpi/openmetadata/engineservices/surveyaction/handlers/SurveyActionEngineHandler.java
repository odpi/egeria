/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.engineservices.surveyaction.handlers;

import org.odpi.openmetadata.adminservices.configuration.properties.EngineConfig;
import org.odpi.openmetadata.adminservices.configuration.registration.EngineServiceDescription;
import org.odpi.openmetadata.engineservices.surveyaction.ffdc.SurveyActionAuditCode;
import org.odpi.openmetadata.engineservices.surveyaction.ffdc.SurveyActionErrorCode;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.client.ConnectedAssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ActivityStatus;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.DefaultZoneOpenMetadataClient;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTargetConnectionName;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.odpi.openmetadata.frameworks.opengovernance.properties.RequestSourceElement;
import org.odpi.openmetadata.frameworks.openmetadata.handlers.AnnotationHandler;
import org.odpi.openmetadata.frameworks.openmetadata.handlers.AssetHandler;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.AnnotationStore;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyAssetStore;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyContext;
import org.odpi.openmetadata.frameworkservices.gaf.client.GovernanceConfigurationClient;
import org.odpi.openmetadata.frameworkservices.gaf.client.GovernanceContextClient;
import org.odpi.openmetadata.governanceservers.enginehostservices.admin.GovernanceEngineHandler;
import org.odpi.openmetadata.governanceservers.enginehostservices.admin.GovernanceServiceCache;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * The SurveyActionEngineHandler is responsible for running survey action services on demand.  It is initialized
 * with the configuration for the survey action services it supports along with the clients to the
 * asset properties store and annotations store.
 */
public class SurveyActionEngineHandler extends GovernanceEngineHandler
{
    private final ConnectedAssetClient connectedAssetClient;    /* Initialized in constructor */
    private final OpenMetadataClient   openMetadataClient;      /* Initialized in constructor */

    private final PropertyHelper       propertyHelper   = new PropertyHelper();

    /**
     * Create a client-side object for calling a survey action engine.
     *
     * @param engineConfig the unique identifier of the survey action engine.
     * @param localServerName the name of the engine host server where the survey action engine is running
     * @param engineUserId user id for the server to use
     * @param configurationClient client to retrieve the configuration
     * @param engineActionClient client used by the engine host services to control the execution of governance action requests
     * @param connectedAssetClient REST client from the OCF that is linked to the OCF Metadata Management
     * @param openMetadataClient REST Client from the OMF that is linked to the OMF Metadata management
     * @param auditLog logging destination
     * @param maxPageSize maximum number of results that can be returned in a single request
     */
    public SurveyActionEngineHandler(EngineConfig                  engineConfig,
                                     String                        localServerName,
                                     String                        engineUserId,
                                     GovernanceConfigurationClient configurationClient,
                                     GovernanceContextClient       engineActionClient,
                                     ConnectedAssetClient          connectedAssetClient,
                                     OpenMetadataClient            openMetadataClient,
                                     AuditLog                      auditLog,
                                     int                           maxPageSize)
    {
        super(engineConfig,
              localServerName,
              engineUserId,
              EngineServiceDescription.SURVEY_ACTION_OMES.getEngineServiceFullName(),
              configurationClient,
              engineActionClient,
              auditLog,
              maxPageSize);

        this.connectedAssetClient = connectedAssetClient;
        this.openMetadataClient   = openMetadataClient;
    }


    /**
     * Run an instance of a survey action service in its own thread and return the handler (for disconnect processing).
     *
     * @param engineActionGUID unique identifier of engine action to activate
     * @param governanceRequestType governance request type to use when calling the governance engine
     * @param requesterUserId original user requesting this governance service
     * @param requestedStartDate date/time to start the governance service
     * @param requestParameters name-value properties to control the governance service
     * @param requestSourceElements metadata elements associated with the request to the governance service
     * @param actionTargetElements metadata elements that need to be worked on by the governance service
     * @param defaultZoneMembership governance zones for the elements created by the governance service
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the governance engine.
     */
    @Override
    public void runGovernanceService(String                     engineActionGUID,
                                     String                     governanceRequestType,
                                     String                     requesterUserId,
                                     Date                       requestedStartDate,
                                     Map<String, String>        requestParameters,
                                     List<RequestSourceElement> requestSourceElements,
                                     List<ActionTargetElement>  actionTargetElements,
                                     List<String>               defaultZoneMembership) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        final String methodName = "runGovernanceService";

        super.validateGovernanceEngineInitialized(OpenMetadataType.SURVEY_ACTION_ENGINE.typeName, methodName);

        GovernanceServiceCache governanceServiceCache = super.getServiceCache(governanceRequestType);

        if (governanceServiceCache != null)
        {
            if ((actionTargetElements != null) && (! actionTargetElements.isEmpty()))
            {
                String assetGUID = getAssetGUIDFromActionTargets(actionTargetElements,
                                                                 governanceServiceCache.getGovernanceServiceName(),
                                                                 governanceRequestType,
                                                                 engineActionGUID);

                if (assetGUID != null)
                {
                    SurveyActionServiceHandler surveyActionServiceHandler = this.getSurveyActionServiceHandler(assetGUID,
                                                                                                               governanceRequestType,
                                                                                                               requestParameters,
                                                                                                               actionTargetElements,
                                                                                                               engineActionGUID,
                                                                                                               requesterUserId,
                                                                                                               requestedStartDate,
                                                                                                               defaultZoneMembership,
                                                                                                               governanceServiceCache);

                    super.startServiceExecutionThread(engineActionGUID,
                                                      surveyActionServiceHandler,
                                                      governanceServiceCache.getGovernanceServiceName() + assetGUID + new Date());
                }
                else
                {
                    throw new InvalidParameterException(SurveyActionErrorCode.NO_TARGET_ASSET.getMessageDefinition(governanceServiceCache.getGovernanceServiceName(),
                                                                                                                   governanceRequestType,
                                                                                                                   engineActionGUID),
                                                        this.getClass().getName(),
                                                        methodName,
                                                        "assetGUID");
                }
            }
            else
            {
                throw new InvalidParameterException(SurveyActionErrorCode.NO_TARGET_ASSET.getMessageDefinition(governanceServiceCache.getGovernanceServiceName(),
                                                                                                               governanceRequestType,
                                                                                                               engineActionGUID),
                                                    this.getClass().getName(),
                                                    methodName,
                                                    "assetGUID");
            }
        }
        else
        {
            throw new InvalidParameterException(SurveyActionErrorCode.NULL_REQUEST.getMessageDefinition(engineActionGUID),
                                                this.getClass().getName(),
                                                methodName,
                                                "governanceServiceCache");
        }
    }


    /**
     * Extract the asset to survey from the action targets.  If there are multiple
     * action targets that are assets then the method picks one and logs a message to
     * say the others are being ignored.
     *
     * @param actionTargetElements action target elements
     * @param governanceServiceName name of the selected governance service
     * @param governanceRequestType calling request type
     * @param engineActionGUID unique identifier of the engine action
     * @return assetGUID or null
     * @throws InvalidParameterException problem updating action target status
     * @throws UserNotAuthorizedException problem updating action target status
     * @throws PropertyServerException problem updating action target status
     */
    private String getAssetGUIDFromActionTargets(List<ActionTargetElement> actionTargetElements,
                                                 String                    governanceServiceName,
                                                 String                    governanceRequestType,
                                                 String                    engineActionGUID) throws InvalidParameterException,
                                                                                                    PropertyServerException,
                                                                                                    UserNotAuthorizedException
    {
        final String methodName = "getAssetGUIDFromActionTargets";

        String assetGUID = null;
        List<String> ignoredAssets = new ArrayList<>();

        /*
         * First pick out all the assets ...
         */
        List<ActionTargetElement> assetTargetElements = new ArrayList<>();

        for (ActionTargetElement actionTargetElement : actionTargetElements)
        {
            if (actionTargetElement != null)
            {
                if (propertyHelper.isTypeOf(actionTargetElement.getTargetElement(), OpenMetadataType.ASSET.typeName))
                {
                    assetTargetElements.add(actionTargetElement);
                }
            }
        }

        if (assetTargetElements.size() == 1)
        {
            assetGUID = assetTargetElements.get(0).getTargetElement().getElementGUID();
        }
        else
        {
            /*
             * Since there are multiple assets, only pick out the ones with an action target name of "newAsset".
             */
            for (ActionTargetElement actionTargetElement : assetTargetElements)
            {
                // todo check the action target is not in progress
                if (ActionTarget.NEW_ASSET.getName().equals(actionTargetElement.getActionTargetName()))
                {
                    if (assetGUID == null)
                    {
                        assetGUID = actionTargetElement.getTargetElement().getElementGUID();
                        engineActionClient.updateActionTargetStatus(engineUserId,
                                                                    actionTargetElement.getActionTargetRelationshipGUID(),
                                                                    ActivityStatus.IN_PROGRESS,
                                                                    new Date(),
                                                                    null,
                                                                    null);
                    }
                    else
                    {
                        ignoredAssets.add(actionTargetElement.getTargetElement().getElementGUID());
                    }
                }
            }

            if (! ignoredAssets.isEmpty())
            {
                auditLog.logMessage(methodName,
                                    SurveyActionAuditCode.IGNORING_ASSETS.getMessageDefinition(governanceServiceName,
                                                                                               governanceRequestType,
                                                                                               engineActionGUID,
                                                                                               assetGUID,
                                                                                               ignoredAssets.toString()));
            }
        }

        return assetGUID;
    }

    /**
     * Create an instance of a survey action service handler.
     *
     * @param assetGUID unique identifier of the asset to analyse
     * @param requestType type of survey
     * @param requestParameters parameters for the survey
     * @param actionTargetElements the elements for the service to work on
     * @param engineActionGUID unique identifier of the associated engine action entity
     * @param requesterUserId original user requesting this governance service
     * @param requestedStartDate date/time that the governance service should start executing
     * @param defaultZoneMembership governance zones for the elements created by the survey action service
     * @param governanceServiceCache factory for survey action services
     *
     * @return unique identifier for this request.
     *
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException there was a problem detected by the survey action engine.
     */
    private SurveyActionServiceHandler getSurveyActionServiceHandler(String                    assetGUID,
                                                                     String                    requestType,
                                                                     Map<String, String>       requestParameters,
                                                                     List<ActionTargetElement> actionTargetElements,
                                                                     String                    engineActionGUID,
                                                                     String                    requesterUserId,
                                                                     Date                      requestedStartDate,
                                                                     List<String>              defaultZoneMembership,
                                                                     GovernanceServiceCache    governanceServiceCache) throws InvalidParameterException,
                                                                                                                              UserNotAuthorizedException,
                                                                                                                              PropertyServerException
    {
        Date                creationTime = new Date();
        Map<String, String> analysisParameters = governanceServiceCache.getRequestParameters(requestParameters);

        String reportQualifiedName = "SurveyReport::" + requestType + "::" + assetGUID + "::" + creationTime;
        String reportDisplayName   = "Survey Report for " + assetGUID;
        String reportDescription   = "This is the " + requestType + " survey report for asset " + assetGUID + " generated at " +
                                             creationTime +
                                             " by the " + governanceServiceCache.getGovernanceServiceName() + " survey action service running on survey action engine " +
                                             governanceEngineProperties.getDisplayName() + " (" + governanceEngineName + ").";

        /*
         * Every element that the survey creates is created through this client so that it is placed in the
         * engine action's default zones.
         */
        DefaultZoneOpenMetadataClient defaultZoneClient = new DefaultZoneOpenMetadataClient(openMetadataClient, defaultZoneMembership);

        AnnotationStore annotationStore = new AnnotationStore(engineUserId,
                                                              assetGUID,
                                                              defaultZoneClient,
                                                              new AnnotationHandler(serverName,
                                                                                    auditLog,
                                                                                    EngineServiceDescription.SURVEY_ACTION_OMES.getEngineServiceFullName(),
                                                                                    defaultZoneClient),
                                                              null,
                                                              null,
                                                              reportQualifiedName,
                                                              reportDisplayName,
                                                              reportDescription,
                                                              requestType,
                                                              engineActionGUID);


        SurveyAssetStore assetStore = new SurveyAssetStore(assetGUID,
                                                           engineUserId,
                                                           ActionTargetConnectionName.getConnectionName(assetGUID,
                                                                                                        analysisParameters,
                                                                                                        actionTargetElements),
                                                           ActionTargetConnectionName.isStrictConnectionName(analysisParameters),
                                                           connectedAssetClient,
                                                           new AssetHandler(serverName,
                                                                            auditLog,
                                                                            engineServiceName,
                                                                            defaultZoneClient),
                                                           annotationStore,
                                                           auditLog);


        SurveyContext surveyContext = new SurveyContext(serverName,
                                                        engineServiceName,
                                                        null,
                                                        null,
                                                        engineActionGUID,
                                                        governanceServiceCache.getGovernanceServiceName(),
                                                        engineUserId,
                                                        governanceServiceCache.getGovernanceServiceGUID(),
                                                        governanceServiceCache.getGenerateIntegrationReport(),
                                                        defaultZoneClient,
                                                        auditLog,
                                                        maxPageSize,
                                                        governanceServiceCache.getDeleteMethod(),
                                                        assetGUID,
                                                        analysisParameters,
                                                        actionTargetElements,
                                                        assetStore,
                                                        annotationStore,
                                                        governanceServiceCache.getGovernanceServiceName(),
                                                        requesterUserId);

        return new SurveyActionServiceHandler(governanceEngineProperties,
                                              governanceEngineGUID,
                                              engineUserId,
                                              engineActionGUID,
                                              engineActionClient,
                                              governanceServiceCache.getServiceRequestType(),
                                              governanceServiceCache.getGovernanceServiceGUID(),
                                              governanceServiceCache.getGovernanceServiceName(),
                                              governanceServiceCache.getNextGovernanceService(),
                                              surveyContext,
                                              requestedStartDate,
                                              auditLog);
    }
}
