/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.adapters.connectors.governanceactions.ffdc.GovernanceActionConnectorsAuditCode;
import org.odpi.openmetadata.adapters.connectors.governanceactions.ffdc.GovernanceActionConnectorsErrorCode;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.opengovernance.GeneralGovernanceActionService;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opengovernance.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.actions.ToDoProperties;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.ActionType;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompletionStatus;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.NewActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyActionTarget;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * EvaluateAnnotationsGovernanceActionConnector is a governance action service that looks through the
 * annotations from a survey report and opens a to do for the steward for each request for action annotation.
 * This includes the annotations whose type is a subtype of RequestForAction, such as PathViolationAnnotation.
 * The to dos are passed on as stewardAction action targets.
 */
public class EvaluateAnnotationsGovernanceActionConnector extends GeneralGovernanceActionService
{
    /**
     * Default constructor
     */
    public EvaluateAnnotationsGovernanceActionConnector()
    {
    }


    /**
     * Indicates that the governance action service is completely configured and can begin processing.
     * This is a standard method from the Open Connector Framework (OCF) so
     * be sure to call super.start() at the start of your overriding version.
     *
     * @throws ConnectorCheckedException a problem within the governance action service.
     * @throws UserNotAuthorizedException the connector was disconnected before/during start
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        final String methodName = "start";

        super.start();

        try
        {
            List<String>              outputGuards        = new ArrayList<>();
            List<NewActionTarget>     outputActionTargets = new ArrayList<>();
            CompletionStatus          completionStatus;
            AuditLogMessageDefinition messageDefinition;
            String                    surveyReportGUID    = null;
            String                    stewardGUID         = null;
            String                    sponsorGUID         = null;

            if (governanceContext.getActionTargetElements() != null)
            {
                for (ActionTargetElement actionTargetElement : governanceContext.getActionTargetElements())
                {
                    if (actionTargetElement != null)
                    {
                        if (SurveyActionTarget.SURVEY_REPORT.getName().equals(actionTargetElement.getActionTargetName()))
                        {
                            surveyReportGUID = actionTargetElement.getActionTargetGUID();
                        }
                        else if (ActionTarget.STEWARD.getName().equals(actionTargetElement.getActionTargetName()))
                        {
                            stewardGUID = actionTargetElement.getActionTargetGUID();
                        }
                        else if (ActionTarget.SPONSOR.getName().equals(actionTargetElement.getActionTargetName()))
                        {
                            sponsorGUID = actionTargetElement.getActionTargetGUID();
                        }
                    }
                }
            }

            if (surveyReportGUID == null)
            {
                messageDefinition = GovernanceActionConnectorsAuditCode.NO_SURVEY_REPORT.getMessageDefinition(governanceServiceName);
                outputGuards.add(EvaluateAnnotationsGuard.NO_SURVEY_REPORT.getName());
                completionStatus = EvaluateAnnotationsGuard.NO_SURVEY_REPORT.getCompletionStatus();
            }
            else if (stewardGUID == null)
            {
                messageDefinition = GovernanceActionConnectorsAuditCode.NO_STEWARD.getMessageDefinition(governanceServiceName);
                outputGuards.add(EvaluateAnnotationsGuard.MISSING_STEWARD.getName());
                completionStatus = EvaluateAnnotationsGuard.MISSING_STEWARD.getCompletionStatus();
            }
            else
            {
                /*
                 * Search the survey report looking for request for action annotations.  The search carries on
                 * until the store returns no more annotations, because a page can hold fewer annotations than the
                 * page size when some of them are not visible to this service.  With no maximum page size, the
                 * start point can not move on, so the survey report is read once.
                 */
                int pageSize  = governanceContext.getMaxPageSize();
                int startFrom = 0;
                int rfaCount  = 0;

                RelatedMetadataElementList reportedAnnotations = governanceContext.getOpenMetadataStore().getRelatedMetadataElements(surveyReportGUID,
                                                                                                                                     1,
                                                                                                                                     OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName,
                                                                                                                                     startFrom,
                                                                                                                                     pageSize);
                while ((reportedAnnotations != null) && (reportedAnnotations.getElementList() != null))
                {
                    for (RelatedMetadataElement reportedAnnotation : reportedAnnotations.getElementList())
                    {
                        if ((reportedAnnotation != null) &&
                                (propertyHelper.isTypeOf(reportedAnnotation.getElement(), OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName)))
                        {
                            rfaCount++;

                            String toDoGUID = this.getToDo(reportedAnnotation.getElement().getElementGUID(), stewardGUID, sponsorGUID);

                            if (toDoGUID != null)
                            {
                                NewActionTarget actionTarget = new NewActionTarget();

                                actionTarget.setActionTargetName(SurveyActionTarget.TO_DO_ELEMENT.getName());
                                actionTarget.setActionTargetGUID(toDoGUID);

                                outputActionTargets.add(actionTarget);
                            }
                        }
                    }

                    if (pageSize <= 0)
                    {
                        break;
                    }

                    startFrom = startFrom + pageSize;
                    reportedAnnotations = governanceContext.getOpenMetadataStore().getRelatedMetadataElements(surveyReportGUID,
                                                                                                              1,
                                                                                                              OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName,
                                                                                                              startFrom,
                                                                                                              pageSize);
                }

                if (rfaCount == 0)
                {
                    messageDefinition = GovernanceActionConnectorsAuditCode.NO_RFAS.getMessageDefinition(surveyReportGUID);
                }
                else
                {
                    messageDefinition = GovernanceActionConnectorsAuditCode.RFAS_DETECTED.getMessageDefinition(Integer.toString(rfaCount),
                                                                                                               surveyReportGUID);
                }

                completionStatus = EvaluateAnnotationsGuard.ACTIONS_ACTIONED.getCompletionStatus();
                outputGuards.add(EvaluateAnnotationsGuard.ACTIONS_ACTIONED.getName());
            }

            logRecord(methodName, messageDefinition);

            if (outputActionTargets.isEmpty())
            {
                outputActionTargets = null;
            }

            governanceContext.recordCompletionStatus(completionStatus, outputGuards, null, outputActionTargets, messageDefinition);
        }
        catch (Exception error)
        {
            this.recordFailure(error);

            throw new ConnectorCheckedException(GovernanceActionConnectorsErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(governanceServiceName,
                                                                                                                              error.getClass().getName(),
                                                                                                                              error.getMessage()),
                                                error.getClass().getName(),
                                                methodName,
                                                error);
        }
    }


    /**
     * Return the to do for a request for action, opening it for the steward if this engine action has not done so
     * already.  Each to do has a unique name made from the engine action and the request for action.  An engine
     * action that ends without recording its completion status is restarted, and it then reuses the to dos that it
     * opened before rather than failing because their unique names are in use.
     *
     * @param requestForActionGUID unique identifier of the request for action annotation
     * @param stewardGUID unique identifier of the steward to assign the to do to
     * @param sponsorGUID unique identifier of the sponsor of the to do, or null
     * @return unique identifier of the to do
     * @throws InvalidParameterException a parameter is invalid
     * @throws UserNotAuthorizedException the service is not authorized to retrieve or create the to do
     * @throws PropertyServerException a problem connecting to (or inside) the metadata store
     */
    private String getToDo(String requestForActionGUID,
                           String stewardGUID,
                           String sponsorGUID) throws InvalidParameterException,
                                                      UserNotAuthorizedException,
                                                      PropertyServerException
    {
        String toDoQualifiedName = governanceServiceName + "::" + governanceContext.getEngineActionGUID() + "::" + requestForActionGUID;

        OpenMetadataElement existingToDo = governanceContext.getOpenMetadataStore().getMetadataElementByUniqueName(toDoQualifiedName,
                                                                                                                    OpenMetadataProperty.QUALIFIED_NAME.name);

        if (existingToDo != null)
        {
            return existingToDo.getElementGUID();
        }

        ToDoProperties toDoProperties = new ToDoProperties();

        toDoProperties.setQualifiedName(toDoQualifiedName);
        toDoProperties.setDisplayName(ActionType.REQUEST_FOR_ACTION.getDescription());
        toDoProperties.setDescription("Follow the link for the request for action to discover the issue and suggested remedy.");
        toDoProperties.setCategory(ActionType.REQUEST_FOR_ACTION.getDisplayName());
        toDoProperties.setPriority(0);

        NewActionTarget requestForAction = new NewActionTarget();

        requestForAction.setActionTargetGUID(requestForActionGUID);
        requestForAction.setActionTargetName(ActionType.REQUEST_FOR_ACTION.getActionTargetName());

        return governanceContext.openToDo(null,
                                          toDoProperties,
                                          stewardGUID,
                                          sponsorGUID,
                                          Collections.singletonList(requestForAction));
    }


    /**
     * Record the evaluation-failed guard, so that a governance action process can respond to the failure.
     * The exception is still thrown by the caller.
     *
     * @param error exception that stopped the service
     */
    private void recordFailure(Exception error)
    {
        try
        {
            List<String> outputGuards = new ArrayList<>();

            outputGuards.add(EvaluateAnnotationsGuard.EVALUATION_FAILED.getName());

            governanceContext.recordCompletionStatus(EvaluateAnnotationsGuard.EVALUATION_FAILED.getCompletionStatus(),
                                                     outputGuards,
                                                     null,
                                                     null,
                                                     error.getMessage());
        }
        catch (Exception recordError)
        {
            /*
             * The exception from the service is more important, and is thrown by the caller.
             */
        }
    }
}
