/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.adapters.connectors.governanceactions.ffdc.GovernanceActionConnectorsAuditCode;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.opengovernance.GeneralGovernanceActionService;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.DecisionClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.OMFCheckedExceptionBase;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.NewActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.properties.decisions.AssessmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.decisions.DecisionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.decisions.OutcomeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.MakeAnchorOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringTokenizer;

/**
 * DecisionRecorderGovernanceActionConnector records a decision.  The decision is linked, as an outcome, to
 * each element that it is about - by default the action targets called newAsset or *.  The other action
 * targets are the evidence: each is linked to the decision as an element that was assessed in making it,
 * with the steward (if there is one) as the assessor.  The steward and sponsor are not themselves assessed.
 * <p>
 * The decision is passed on as the action target called decision and the output guard is decision-recorded.
 * If there is nothing for the decision to be about, the output guard is no-targets-detected.
 * <p>
 * Where a regulated electronic signature is needed, the signature is made and kept in the validated system.
 * The signatureRecordReference request parameter records where to find it; the decision is not the signature.
 */
public class DecisionRecorderGovernanceActionConnector extends GeneralGovernanceActionService
{
    private static final String DEFAULT_DISPOSITION   = "approved";
    private static final String DEFAULT_OUTCOME_NAMES = ActionTarget.NEW_ASSET.getName() + "," + ActionTarget.ANY_ELEMENT.getName();

    /**
     * The additional property of the decision that says where its signature record is held.
     */
    public static final String SIGNATURE_RECORD_REFERENCE_PROPERTY = DecisionRecorderRequestParameter.SIGNATURE_RECORD_REFERENCE.getName();


    /**
     * Default constructor
     */
    public DecisionRecorderGovernanceActionConnector()
    {
    }


    /**
     * Indicates that the governance action service is completely configured and can begin processing.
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
            Set<String> outcomeNames = this.getNames(getProperty(DecisionRecorderRequestParameter.OUTCOME_ACTION_TARGET_NAMES.getName(), DEFAULT_OUTCOME_NAMES));

            Set<String> outcomeGUIDs  = new LinkedHashSet<>();
            Set<String> assessedGUIDs = new LinkedHashSet<>();
            String      stewardGUID   = null;
            String      stewardType   = null;

            if (governanceContext.getActionTargetElements() != null)
            {
                for (ActionTargetElement actionTarget : governanceContext.getActionTargetElements())
                {
                    if ((actionTarget == null) || (actionTarget.getActionTargetGUID() == null))
                    {
                        continue;
                    }

                    if (ActionTarget.STEWARD.getName().equals(actionTarget.getActionTargetName()))
                    {
                        stewardGUID = actionTarget.getActionTargetGUID();

                        if ((actionTarget.getTargetElement() != null) && (actionTarget.getTargetElement().getType() != null))
                        {
                            stewardType = actionTarget.getTargetElement().getType().getTypeName();
                        }
                    }
                    else if (ActionTarget.SPONSOR.getName().equals(actionTarget.getActionTargetName()))
                    {
                        /*
                         * The sponsor is neither what the decision is about nor evidence for it.
                         */
                        continue;
                    }
                    else if (outcomeNames.contains(actionTarget.getActionTargetName()))
                    {
                        outcomeGUIDs.add(actionTarget.getActionTargetGUID());
                    }
                    else
                    {
                        assessedGUIDs.add(actionTarget.getActionTargetGUID());
                    }
                }
            }

            assessedGUIDs.removeAll(outcomeGUIDs);

            List<String> outputGuards = new ArrayList<>();

            if (outcomeGUIDs.isEmpty())
            {
                outputGuards.add(DecisionRecorderGuard.NO_TARGETS.getName());

                governanceContext.recordCompletionStatus(DecisionRecorderGuard.NO_TARGETS.getCompletionStatus(),
                                                         outputGuards,
                                                         null,
                                                         null,
                                                         DecisionRecorderGuard.NO_TARGETS.getDescription());
                return;
            }

            /*
             * Create the decision.
             */
            DecisionClient     decisionClient = governanceContext.getDecisionClient();
            DecisionProperties properties     = new DecisionProperties();
            String             disposition    = this.getNonBlankProperty(DecisionRecorderRequestParameter.DECISION_DISPOSITION.getName(), DEFAULT_DISPOSITION);
            String             title          = this.getNonBlankProperty(DecisionRecorderRequestParameter.DECISION_TITLE.getName(), "Decision recorded by " + governanceServiceName);
            String             qualifiedName  = OpenMetadataType.DECISION.typeName + "::" + governanceServiceName + "::" + governanceContext.getEngineActionGUID();
            Date               now            = new Date();

            properties.setQualifiedName(qualifiedName);
            properties.setDisplayName(title);
            properties.setSummary(this.getNonBlankProperty(DecisionRecorderRequestParameter.DECISION_SUMMARY.getName(), null));
            properties.setDisposition(disposition);
            properties.setNotes(this.getNonBlankProperty(DecisionRecorderRequestParameter.DECISION_NOTES.getName(), null));
            properties.setStartTime(now);
            properties.setAdditionalProperties(this.getAdditionalProperties());

            NewElementOptions newElementOptions = new NewElementOptions(decisionClient.getMetadataSourceOptions());

            newElementOptions.setIsOwnAnchor(true);

            String decisionGUID = decisionClient.createDecision(newElementOptions, null, properties, null);

            /*
             * Link it to what it is about and to the evidence for it.
             */
            OutcomeProperties outcomeProperties = new OutcomeProperties();

            outcomeProperties.setDisposition(disposition);

            for (String outcomeGUID : outcomeGUIDs)
            {
                decisionClient.linkDecisionOutcome(decisionGUID, outcomeGUID, new MakeAnchorOptions(decisionClient.getMetadataSourceOptions()), outcomeProperties);
            }

            AssessmentProperties assessmentProperties = new AssessmentProperties();

            assessmentProperties.setAssessmentTime(now);

            if (stewardGUID != null)
            {
                assessmentProperties.setAssessor(stewardGUID);
                assessmentProperties.setAssessorTypeName(stewardType);
                assessmentProperties.setAssessorPropertyName(OpenMetadataProperty.GUID.name);
            }

            for (String assessedGUID : assessedGUIDs)
            {
                decisionClient.linkAssessment(assessedGUID, decisionGUID, new MakeAnchorOptions(decisionClient.getMetadataSourceOptions()), assessmentProperties);
            }

            AuditLogMessageDefinition messageDefinition = GovernanceActionConnectorsAuditCode.DECISION_RECORDED.getMessageDefinition(governanceServiceName,
                                                                                                                                     title,
                                                                                                                                     decisionGUID,
                                                                                                                                     disposition,
                                                                                                                                     Integer.toString(outcomeGUIDs.size()),
                                                                                                                                     Integer.toString(assessedGUIDs.size()));

            logRecord(methodName, messageDefinition);

            NewActionTarget newActionTarget = new NewActionTarget();

            newActionTarget.setActionTargetName(DecisionRecorderGovernanceActionProvider.DECISION_ACTION_TARGET_NAME);
            newActionTarget.setActionTargetGUID(decisionGUID);

            List<NewActionTarget> newActionTargets = new ArrayList<>();

            newActionTargets.add(newActionTarget);
            outputGuards.add(DecisionRecorderGuard.DECISION_RECORDED.getName());

            governanceContext.recordCompletionStatus(DecisionRecorderGuard.DECISION_RECORDED.getCompletionStatus(),
                                                     outputGuards,
                                                     null,
                                                     newActionTargets,
                                                     messageDefinition);
        }
        catch (OMFCheckedExceptionBase error)
        {
            throw new ConnectorCheckedException(error.getReportedErrorMessage(), error);
        }
    }


    /**
     * Return the additional properties for the decision: the signature record reference, and the request
     * parameters that are to be kept with the decision.
     *
     * @return map of property names to values, or null if there are none
     */
    private Map<String, String> getAdditionalProperties()
    {
        Map<String, String> additionalProperties = new HashMap<>();

        String signatureRecordReference = this.getNonBlankProperty(DecisionRecorderRequestParameter.SIGNATURE_RECORD_REFERENCE.getName(), null);

        if (signatureRecordReference != null)
        {
            additionalProperties.put(SIGNATURE_RECORD_REFERENCE_PROPERTY, signatureRecordReference);
        }

        Map<String, String> requestParameters = governanceContext.getRequestParameters();

        if (requestParameters != null)
        {
            for (String parameterName : this.getNames(getProperty(DecisionRecorderRequestParameter.RECORDED_REQUEST_PARAMETERS.getName(), null)))
            {
                if (requestParameters.get(parameterName) != null)
                {
                    additionalProperties.put(parameterName, requestParameters.get(parameterName));
                }
            }
        }

        return additionalProperties.isEmpty() ? null : additionalProperties;
    }


    /**
     * Return a property value, or the default if the property is not set or is blank.
     *
     * @param propertyName name of the request parameter or configuration property
     * @param defaultValue value to use if it is not set
     * @return value
     */
    private String getNonBlankProperty(String propertyName,
                                       String defaultValue)
    {
        String propertyValue = getProperty(propertyName, null);

        if ((propertyValue == null) || (propertyValue.isBlank()))
        {
            return defaultValue;
        }

        return propertyValue.trim();
    }


    /**
     * Split a comma separated list of names.
     *
     * @param names comma separated list (may be null)
     * @return the names - empty if there are none
     */
    private Set<String> getNames(String names)
    {
        Set<String> nameSet = new LinkedHashSet<>();

        if (names != null)
        {
            StringTokenizer tokenizer = new StringTokenizer(names, ",");

            while (tokenizer.hasMoreTokens())
            {
                String name = tokenizer.nextToken().trim();

                if (! name.isEmpty())
                {
                    nameSet.add(name);
                }
            }
        }

        return nameSet;
    }
}
