/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.adapters.connectors.governanceactions.ffdc.GovernanceActionConnectorsAuditCode;
import org.odpi.openmetadata.adapters.connectors.governanceactions.ffdc.GovernanceActionConnectorsErrorCode;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.opengovernance.GeneralGovernanceActionService;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.controls.MissingResourceRequest;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ActivityStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.Regenerability;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.OMFCheckedExceptionBase;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.ContentRelevanceClass;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * RegenerabilityAssessorGovernanceActionConnector works out whether the content described by an element can be
 * produced again, and records what it finds in the DerivedData classification.  Content that can be regenerated
 * does not need to be retained, backed up or copied in the way that content that can not be replaced does.
 * <br><br>
 * For each action target - and, unless assessMembers is false, the folders, files, data set content and
 * collection members beneath it - the service:
 * <ul>
 *     <li>Finds the recipe.  This is the process that the lineage (DataFlow) shows producing the element.
 *     Where the producer is a single run of a process, the recipe is the process that the run belongs to.
 *     Where there is more than one, it is the one that completed a run most recently.</li>
 *     <li>Counts the direct inputs to the recipe by what is known about their real-world resource.  An input
 *     has gone if it has been archived (it has the Memento classification) or a steward has confirmed a
 *     Missing Resource request for action.  It is present if it was looked for and found: it, or a folder
 *     above it, is a catalog target of an integration connector that would have reported it missing, or it has
 *     a survey report.  Otherwise it has not been measured.  An input with an unresolved or dismissed Missing
 *     Resource request for action has not been measured, since one absence is not reliable evidence.</li>
 *     <li>Decides.  The content is regenerable if the recipe is there and every input is present; it is not if
 *     the recipe or an input has gone; and it is not established in every other case - including a recipe
 *     with no known inputs.</li>
 *     <li>Takes the cost hint from the elapsed time of the last successful run of the recipe.</li>
 * </ul>
 * An element that no process produces is not classified, unless its ContentRelevance classification says that
 * it is derived, generated or intermediate content, in which case its regenerability is not established.
 * A DerivedData classification that was not set by this service is a steward's assessment and is left alone.
 */
public class RegenerabilityAssessorGovernanceActionConnector extends GeneralGovernanceActionService
{
    /**
     * The start of the basis property in every classification that this service sets.  A classification whose
     * basis does not start with this was set by someone else.
     */
    public static final String LINEAGE_BASIS = "Lineage assessment";

    /**
     * The cost hint basis used when the cost hint comes from a run of the recipe.
     */
    public static final String RUN_COST_HINT_BASIS = "Elapsed time of the last successful run";

    private static final int DEFAULT_PAGE_SIZE    = 100;
    private static final int DEFAULT_MAX_ELEMENTS = 5000;
    private static final int MAX_FOLDER_DEPTH     = 100;

    /*
     * The relationships from an element to the elements beneath it (end 1 to end 2).
     */
    private static final List<String> CONTENT_RELATIONSHIP_TYPE_NAMES = List.of(OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName,
                                                                                OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName,
                                                                                OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName,
                                                                                OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName);

    /*
     * The relationships from an element to the folder that it is in (end 2 to end 1).
     */
    private static final List<String> FOLDER_RELATIONSHIP_TYPE_NAMES = List.of(OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName,
                                                                               OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName);

    private static final List<String> DERIVED_RELEVANCE_CLASSES = List.of(ContentRelevanceClass.DERIVED.getName(),
                                                                          ContentRelevanceClass.GENERATED.getName(),
                                                                          ContentRelevanceClass.INTERMEDIATE.getName());

    /*
     * Whether each element looked at so far is a catalog target, or is in a folder that is.
     */
    private final Map<String, Boolean> monitoredElements = new HashMap<>();


    /**
     * What is known about the real-world resource of an input.
     */
    enum InputState
    {
        PRESENT,
        MISSING,
        NOT_MEASURED
    }


    /**
     * The last successful run of a process.
     *
     * @param completionTime when it completed
     * @param elapsedTime how long it took in milliseconds - null if the start time is not known
     */
    private record LastRun(Date completionTime,
                           Long elapsedTime)
    {
    }


    /**
     * The result of assessing one element.
     *
     * @param regenerable whether the content can be produced again
     * @param recipeProcessGUID the process that produces it
     * @param inputCount number of inputs to the recipe
     * @param inputsPresent number looked for and found
     * @param inputsMissing number that have gone
     * @param inputsNotMeasured number where it is not known
     * @param regenerationCostHint elapsed time of the last successful run of the recipe
     * @param costHintBasis where the cost hint came from
     * @param basis what the assessment is based on
     */
    record Assessment(Regenerability regenerable,
                      String         recipeProcessGUID,
                      Integer        inputCount,
                      Integer        inputsPresent,
                      Integer        inputsMissing,
                      Integer        inputsNotMeasured,
                      Long           regenerationCostHint,
                      String         costHintBasis,
                      String         basis)
    {
    }


    /**
     * Decide whether content can be produced again from what is known about its recipe and inputs.
     *
     * @param recipeGone the process that produced the content has been archived
     * @param inputsPresent number of inputs looked for and found
     * @param inputsMissing number of inputs that have gone
     * @param inputsNotMeasured number of inputs where it is not known
     * @return yes, no or not established
     */
    static Regenerability decide(boolean recipeGone,
                                 int     inputsPresent,
                                 int     inputsMissing,
                                 int     inputsNotMeasured)
    {
        if ((recipeGone) || (inputsMissing > 0))
        {
            return Regenerability.NO;
        }

        if ((inputsNotMeasured > 0) || (inputsPresent == 0))
        {
            return Regenerability.NOT_ESTABLISHED;
        }

        return Regenerability.YES;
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
            OpenMetadataStore         store         = governanceContext.getOpenMetadataStore();
            List<ActionTargetElement> actionTargets = governanceContext.getActionTargetElements();

            List<String>              outputGuards      = new ArrayList<>();
            AuditLogMessageDefinition messageDefinition = null;
            RegenerabilityAssessorGuard completionGuard;

            if ((actionTargets == null) || (actionTargets.isEmpty()))
            {
                completionGuard = RegenerabilityAssessorGuard.NO_TARGETS;
                outputGuards.add(completionGuard.getName());
            }
            else
            {
                /*
                 * Archived elements are part of the evidence: an archived input has gone.
                 */
                store.setForLineage(true);

                List<String> elementGUIDs = this.getElementsToAssess(store,
                                                                     actionTargets,
                                                                     this.getBooleanOption(RegenerabilityAssessorRequestParameter.ASSESS_MEMBERS.getName(), true),
                                                                     this.getIntOption(RegenerabilityAssessorRequestParameter.MAX_ELEMENTS.getName(), DEFAULT_MAX_ELEMENTS));

                int regenerableCount    = 0;
                int notRegenerableCount = 0;
                int notEstablishedCount = 0;
                int notDerivedCount     = 0;
                int stewardCount        = 0;

                for (String elementGUID : elementGUIDs)
                {
                    OpenMetadataElement element = store.getMetadataElementByGUID(elementGUID);

                    if (element == null)
                    {
                        continue;
                    }

                    ElementProperties existingProperties = this.getClassificationProperties(element, OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName);

                    if ((existingProperties != null) && (! this.isSetByThisService(existingProperties)))
                    {
                        stewardCount++;
                        continue;
                    }

                    Assessment assessment = this.assessElement(store, element);

                    if (assessment == null)
                    {
                        notDerivedCount++;

                        if (existingProperties != null)
                        {
                            /*
                             * The lineage that an earlier assessment was based on has gone.
                             */
                            store.declassifyMetadataElementInStore(elementGUID,
                                                                   OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName,
                                                                   store.getMetadataSourceOptions());
                        }

                        continue;
                    }

                    switch (assessment.regenerable())
                    {
                        case YES -> regenerableCount++;
                        case NO  -> notRegenerableCount++;
                        default  -> notEstablishedCount++;
                    }

                    this.recordAssessment(store, elementGUID, existingProperties, assessment);
                }

                if (regenerableCount > 0)
                {
                    outputGuards.add(RegenerabilityAssessorGuard.REGENERABLE.getName());
                }
                if (notRegenerableCount > 0)
                {
                    outputGuards.add(RegenerabilityAssessorGuard.NOT_REGENERABLE.getName());
                }
                if (notEstablishedCount > 0)
                {
                    outputGuards.add(RegenerabilityAssessorGuard.REGENERABILITY_NOT_ESTABLISHED.getName());
                }
                if (stewardCount > 0)
                {
                    outputGuards.add(RegenerabilityAssessorGuard.STEWARD_ASSESSMENT_KEPT.getName());
                }
                if (outputGuards.isEmpty())
                {
                    outputGuards.add(RegenerabilityAssessorGuard.NOT_DERIVED.getName());
                }

                completionGuard   = RegenerabilityAssessorGuard.REGENERABLE;
                messageDefinition = GovernanceActionConnectorsAuditCode.REGENERABILITY_ASSESSED.getMessageDefinition(governanceServiceName,
                                                                                                                     Integer.toString(elementGUIDs.size()),
                                                                                                                     Integer.toString(regenerableCount),
                                                                                                                     Integer.toString(notRegenerableCount),
                                                                                                                     Integer.toString(notEstablishedCount),
                                                                                                                     Integer.toString(notDerivedCount),
                                                                                                                     Integer.toString(stewardCount));
                logRecord(methodName, messageDefinition);
            }

            governanceContext.recordCompletionStatus(completionGuard.getCompletionStatus(), outputGuards, null, null, messageDefinition);
        }
        catch (OMFCheckedExceptionBase error)
        {
            throw new ConnectorCheckedException(error.getReportedErrorMessage(), error);
        }
        catch (Exception error)
        {
            throw new ConnectorCheckedException(GovernanceActionConnectorsErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(governanceServiceName,
                                                                                                                              error.getClass().getName(),
                                                                                                                              error.getMessage()),
                                                error.getClass().getName(),
                                                methodName,
                                                error);
        }
    }


    /**
     * Return an option from the request parameters or, if it is not there, the configuration properties.
     *
     * @param propertyName name of the option
     * @return value or null
     */
    private String getOption(String propertyName)
    {
        Map<String, String> requestParameters       = governanceContext.getRequestParameters();
        Map<String, Object> configurationProperties = connectionBean.getConfigurationProperties();

        if ((requestParameters != null) && (requestParameters.get(propertyName) != null))
        {
            return requestParameters.get(propertyName).trim();
        }

        if ((configurationProperties != null) && (configurationProperties.get(propertyName) != null))
        {
            return configurationProperties.get(propertyName).toString().trim();
        }

        return null;
    }


    /**
     * Return a boolean option.
     *
     * @param propertyName name of the option
     * @param defaultValue value to use if it is not set
     * @return boolean
     */
    private boolean getBooleanOption(String  propertyName,
                                     boolean defaultValue)
    {
        String value = this.getOption(propertyName);

        return (value == null) ? defaultValue : Boolean.parseBoolean(value);
    }


    /**
     * Return an integer option.
     *
     * @param propertyName name of the option
     * @param defaultValue value to use if it is not set, not a number or not positive
     * @return int
     */
    private int getIntOption(String propertyName,
                             int    defaultValue)
    {
        String value = this.getOption(propertyName);

        if (value != null)
        {
            try
            {
                int number = Integer.parseInt(value);

                if (number > 0)
                {
                    return number;
                }
            }
            catch (NumberFormatException notANumber)
            {
                /* use the default */
            }
        }

        return defaultValue;
    }


    /**
     * Return the action targets and, if requested, the elements beneath them.
     *
     * @param store open metadata store
     * @param actionTargets action targets passed to the service
     * @param assessMembers whether to include the elements beneath each action target
     * @param maxElements the most elements to return
     * @return unique identifiers of the elements, action targets first
     * @throws InvalidParameterException a problem with a parameter
     * @throws PropertyServerException a problem in the metadata store
     * @throws UserNotAuthorizedException the service is not allowed to read the elements
     */
    private List<String> getElementsToAssess(OpenMetadataStore         store,
                                             List<ActionTargetElement> actionTargets,
                                             boolean                   assessMembers,
                                             int                       maxElements) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        Set<String>   visitedGUIDs = new HashSet<>();
        List<String>  elementGUIDs = new ArrayList<>();
        Deque<String> parentGUIDs  = new ArrayDeque<>();

        for (ActionTargetElement actionTarget : actionTargets)
        {
            if ((actionTarget != null) && (actionTarget.getTargetElement() != null))
            {
                String elementGUID = actionTarget.getTargetElement().getElementGUID();

                if ((elementGUID != null) && (visitedGUIDs.add(elementGUID)))
                {
                    parentGUIDs.add(elementGUID);
                }
            }
        }

        while ((! parentGUIDs.isEmpty()) && (elementGUIDs.size() < maxElements))
        {
            String parentGUID = parentGUIDs.remove();

            elementGUIDs.add(parentGUID);

            if (assessMembers)
            {
                for (String relationshipTypeName : CONTENT_RELATIONSHIP_TYPE_NAMES)
                {
                    for (OpenMetadataElement child : this.getRelatedElements(store, parentGUID, 1, relationshipTypeName))
                    {
                        if (visitedGUIDs.add(child.getElementGUID()))
                        {
                            parentGUIDs.add(child.getElementGUID());
                        }
                    }
                }
            }
        }

        return elementGUIDs;
    }


    /**
     * Work out whether one element can be regenerated.
     *
     * @param store open metadata store
     * @param element the element
     * @return the assessment, or null if the element is not derived content
     * @throws InvalidParameterException a problem with a parameter
     * @throws PropertyServerException a problem in the metadata store
     * @throws UserNotAuthorizedException the service is not allowed to read the elements
     */
    private Assessment assessElement(OpenMetadataStore   store,
                                     OpenMetadataElement element) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        final String methodName = "assessElement";

        /*
         * The recipes are the processes that produce the element.  A run stands for the process it belongs to.
         */
        Map<String, OpenMetadataElement> recipes = new LinkedHashMap<>();

        for (OpenMetadataElement producer : this.getRelatedElements(store, element.getElementGUID(), 2, OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName))
        {
            if (propertyHelper.isTypeOf(producer, OpenMetadataType.PROCESS.typeName))
            {
                OpenMetadataElement recipe = producer;

                if (propertyHelper.isTypeOf(producer, OpenMetadataType.TRANSIENT_EMBEDDED_PROCESS.typeName))
                {
                    List<OpenMetadataElement> parentProcesses = this.getRelatedElements(store, producer.getElementGUID(), 2, OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName);

                    if (! parentProcesses.isEmpty())
                    {
                        recipe = parentProcesses.get(0);
                    }
                }

                recipes.putIfAbsent(recipe.getElementGUID(), recipe);
            }
        }

        if (recipes.isEmpty())
        {
            String relevanceClass = propertyHelper.getStringProperty(governanceServiceName,
                                                                     OpenMetadataProperty.RELEVANCE_CLASS.name,
                                                                     this.getClassificationProperties(element, OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION.typeName),
                                                                     methodName);

            if ((relevanceClass != null) && (DERIVED_RELEVANCE_CLASSES.contains(relevanceClass)))
            {
                return new Assessment(Regenerability.NOT_ESTABLISHED,
                                      null,
                                      null,
                                      null,
                                      null,
                                      null,
                                      null,
                                      null,
                                      LINEAGE_BASIS + ": the content relevance class is " + relevanceClass + " but the lineage does not show a process that produces it");
            }

            return null;
        }

        /*
         * With more than one recipe, use the one that ran successfully most recently.  The unique identifier
         * settles a tie so that the choice is the same each time.
         */
        Iterator<OpenMetadataElement> candidates    = recipes.values().iterator();
        OpenMetadataElement           recipe        = candidates.next();
        LastRun                       recipeLastRun = this.getLastSuccessfulRun(store, recipe);

        while (candidates.hasNext())
        {
            OpenMetadataElement candidate        = candidates.next();
            LastRun             candidateLastRun = this.getLastSuccessfulRun(store, candidate);

            if (this.isBetterRecipe(candidate, candidateLastRun, recipe, recipeLastRun))
            {
                recipe        = candidate;
                recipeLastRun = candidateLastRun;
            }
        }

        int inputCount        = 0;
        int inputsPresent     = 0;
        int inputsMissing     = 0;
        int inputsNotMeasured = 0;

        for (OpenMetadataElement input : this.getRelatedElements(store, recipe.getElementGUID(), 2, OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName))
        {
            /*
             * A process that passes data to the recipe is not something that can be present or missing, and
             * the element is not an input to its own recipe.
             */
            if ((propertyHelper.isTypeOf(input, OpenMetadataType.PROCESS.typeName)) || (element.getElementGUID().equals(input.getElementGUID())))
            {
                continue;
            }

            inputCount++;

            switch (this.getInputState(store, input))
            {
                case PRESENT -> inputsPresent++;
                case MISSING -> inputsMissing++;
                default      -> inputsNotMeasured++;
            }
        }

        boolean recipeGone = this.isArchived(recipe);

        String basis = LINEAGE_BASIS + ": " + ((recipes.size() == 1) ? "one process produces this content"
                                                                     : recipes.size() + " processes produce this content; the recipe is the one that completed a run most recently");

        if (recipeGone)
        {
            basis = basis + "; the recipe has been archived";
        }

        return new Assessment(decide(recipeGone, inputsPresent, inputsMissing, inputsNotMeasured),
                              recipe.getElementGUID(),
                              inputCount,
                              inputsPresent,
                              inputsMissing,
                              inputsNotMeasured,
                              (recipeLastRun == null) ? null : recipeLastRun.elapsedTime(),
                              ((recipeLastRun == null) || (recipeLastRun.elapsedTime() == null)) ? null : RUN_COST_HINT_BASIS,
                              basis);
    }


    /**
     * Is the candidate a better choice of recipe than the current one?
     *
     * @param candidate process being considered
     * @param candidateLastRun its last successful run
     * @param current process chosen so far
     * @param currentLastRun its last successful run
     * @return boolean
     */
    private boolean isBetterRecipe(OpenMetadataElement candidate,
                                   LastRun             candidateLastRun,
                                   OpenMetadataElement current,
                                   LastRun             currentLastRun)
    {
        if ((candidateLastRun != null) && (currentLastRun != null) && (! candidateLastRun.completionTime().equals(currentLastRun.completionTime())))
        {
            return candidateLastRun.completionTime().after(currentLastRun.completionTime());
        }

        if ((candidateLastRun == null) != (currentLastRun == null))
        {
            return candidateLastRun != null;
        }

        return candidate.getElementGUID().compareTo(current.getElementGUID()) < 0;
    }


    /**
     * Find the last successful run of a process.  The runs are the transient processes beneath it; if the
     * process is itself a run, it is the only one considered.
     *
     * @param store open metadata store
     * @param process the process
     * @return the last successful run or null
     * @throws InvalidParameterException a problem with a parameter
     * @throws PropertyServerException a problem in the metadata store
     * @throws UserNotAuthorizedException the service is not allowed to read the elements
     */
    private LastRun getLastSuccessfulRun(OpenMetadataStore   store,
                                         OpenMetadataElement process) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        final String methodName = "getLastSuccessfulRun";

        List<OpenMetadataElement> runs;

        if (propertyHelper.isTypeOf(process, OpenMetadataType.TRANSIENT_EMBEDDED_PROCESS.typeName))
        {
            runs = List.of(process);
        }
        else
        {
            runs = this.getRelatedElements(store, process.getElementGUID(), 1, OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName);
        }

        LastRun lastRun = null;

        for (OpenMetadataElement run : runs)
        {
            if (! propertyHelper.isTypeOf(run, OpenMetadataType.TRANSIENT_EMBEDDED_PROCESS.typeName))
            {
                continue;
            }

            String activityStatus = propertyHelper.getEnumPropertySymbolicName(governanceServiceName,
                                                                               OpenMetadataProperty.ACTIVITY_STATUS.name,
                                                                               run.getElementProperties(),
                                                                               methodName);
            Date   completionTime = propertyHelper.getDateProperty(governanceServiceName,
                                                                   OpenMetadataProperty.COMPLETION_TIME.name,
                                                                   run.getElementProperties(),
                                                                   methodName);

            if ((ActivityStatus.COMPLETED.name().equals(activityStatus)) && (completionTime != null) &&
                ((lastRun == null) || (completionTime.after(lastRun.completionTime()))))
            {
                Date startTime = propertyHelper.getDateProperty(governanceServiceName,
                                                                OpenMetadataProperty.START_TIME.name,
                                                                run.getElementProperties(),
                                                                methodName);

                Long elapsedTime = ((startTime == null) || (startTime.after(completionTime))) ? null : completionTime.getTime() - startTime.getTime();

                lastRun = new LastRun(completionTime, elapsedTime);
            }
        }

        return lastRun;
    }


    /**
     * Work out what is known about the real-world resource of an input.
     *
     * @param store open metadata store
     * @param input the input to a recipe
     * @return present, missing or not measured
     * @throws InvalidParameterException a problem with a parameter
     * @throws PropertyServerException a problem in the metadata store
     * @throws UserNotAuthorizedException the service is not allowed to read the elements
     */
    private InputState getInputState(OpenMetadataStore   store,
                                     OpenMetadataElement input) throws InvalidParameterException,
                                                                       PropertyServerException,
                                                                       UserNotAuthorizedException
    {
        final String methodName = "getInputState";

        if (this.isArchived(input))
        {
            return InputState.MISSING;
        }

        /*
         * A request for action about a missing resource is at end 1 of the request for action target.
         */
        boolean missingResourceReported = false;

        for (OpenMetadataElement annotation : this.getRelatedElements(store, input.getElementGUID(), 2, OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName))
        {
            String annotationType = propertyHelper.getStringProperty(governanceServiceName,
                                                                     OpenMetadataProperty.ANNOTATION_TYPE.name,
                                                                     annotation.getElementProperties(),
                                                                     methodName);

            if (MissingResourceRequest.ANNOTATION_TYPE.equals(annotationType))
            {
                Map<String, String> actionProperties = propertyHelper.getStringMapFromProperty(governanceServiceName,
                                                                                               OpenMetadataProperty.ACTION_PROPERTIES.name,
                                                                                               annotation.getElementProperties(),
                                                                                               methodName);

                if ((actionProperties != null) && (MissingResourceRequest.RESOLUTION_CONFIRMED.equals(actionProperties.get(MissingResourceRequest.RESOLUTION_PROPERTY))))
                {
                    return InputState.MISSING;
                }

                missingResourceReported = true;
            }
        }

        if (missingResourceReported)
        {
            return InputState.NOT_MEASURED;
        }

        if (this.isMonitored(store, input.getElementGUID()))
        {
            return InputState.PRESENT;
        }

        for (OpenMetadataElement report : this.getRelatedElements(store, input.getElementGUID(), 1, OpenMetadataType.REPORT_SUBJECT_RELATIONSHIP.typeName))
        {
            if (propertyHelper.isTypeOf(report, OpenMetadataType.SURVEY_REPORT.typeName))
            {
                return InputState.PRESENT;
            }
        }

        return InputState.NOT_MEASURED;
    }


    /**
     * Is this element, or a folder above it, a catalog target of an integration connector?  If it is, the
     * connector would have reported the resource as missing.
     *
     * @param store open metadata store
     * @param elementGUID unique identifier of the element
     * @return boolean
     * @throws InvalidParameterException a problem with a parameter
     * @throws PropertyServerException a problem in the metadata store
     * @throws UserNotAuthorizedException the service is not allowed to read the elements
     */
    private boolean isMonitored(OpenMetadataStore store,
                                String            elementGUID) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException
    {
        List<String> pathGUIDs   = new ArrayList<>();
        String       currentGUID = elementGUID;
        boolean      monitored   = false;

        while ((currentGUID != null) && (pathGUIDs.size() < MAX_FOLDER_DEPTH) && (! pathGUIDs.contains(currentGUID)))
        {
            Boolean knownAnswer = monitoredElements.get(currentGUID);

            if (knownAnswer != null)
            {
                monitored = knownAnswer;
                break;
            }

            pathGUIDs.add(currentGUID);

            if (! this.getRelatedElements(store, currentGUID, 2, OpenMetadataType.CATALOG_TARGET_RELATIONSHIP.typeName).isEmpty())
            {
                monitored = true;
                break;
            }

            String folderGUID = null;

            for (String relationshipTypeName : FOLDER_RELATIONSHIP_TYPE_NAMES)
            {
                List<OpenMetadataElement> folders = this.getRelatedElements(store, currentGUID, 2, relationshipTypeName);

                if (! folders.isEmpty())
                {
                    folderGUID = folders.get(0).getElementGUID();
                    break;
                }
            }

            currentGUID = folderGUID;
        }

        for (String pathGUID : pathGUIDs)
        {
            monitoredElements.put(pathGUID, monitored);
        }

        return monitored;
    }


    /**
     * Has the element been archived (given the Memento classification)?
     *
     * @param element element to test
     * @return boolean
     */
    private boolean isArchived(OpenMetadataElement element)
    {
        return this.getClassification(element, OpenMetadataType.MEMENTO_CLASSIFICATION.typeName) != null;
    }


    /**
     * Return a classification from an element.
     *
     * @param element element
     * @param classificationName name of the classification
     * @return the classification or null
     */
    private AttachedClassification getClassification(OpenMetadataElement element,
                                                     String              classificationName)
    {
        if ((element != null) && (element.getClassifications() != null))
        {
            for (AttachedClassification classification : element.getClassifications())
            {
                if ((classification != null) && (classificationName.equals(classification.getClassificationName())))
                {
                    return classification;
                }
            }
        }

        return null;
    }


    /**
     * Return the properties of a classification from an element.
     *
     * @param element element
     * @param classificationName name of the classification
     * @return the properties (empty if the classification has none), or null if the element does not have the classification
     */
    private ElementProperties getClassificationProperties(OpenMetadataElement element,
                                                          String              classificationName)
    {
        AttachedClassification classification = this.getClassification(element, classificationName);

        if (classification == null)
        {
            return null;
        }

        return (classification.getClassificationProperties() == null) ? new ElementProperties() : classification.getClassificationProperties();
    }


    /**
     * Was this DerivedData classification set by this service?
     *
     * @param classificationProperties properties of the classification
     * @return boolean
     */
    private boolean isSetByThisService(ElementProperties classificationProperties)
    {
        final String methodName = "isSetByThisService";

        String basis = propertyHelper.getStringProperty(governanceServiceName,
                                                        OpenMetadataProperty.BASIS.name,
                                                        classificationProperties,
                                                        methodName);

        return (basis != null) && (basis.startsWith(LINEAGE_BASIS));
    }


    /**
     * Add or replace the DerivedData classification, unless it already says what the assessment says.
     *
     * @param store open metadata store
     * @param elementGUID unique identifier of the element
     * @param existingProperties properties of the classification that the element has now (null if it has none)
     * @param assessment what was found
     * @throws InvalidParameterException a problem with a parameter
     * @throws PropertyServerException a problem in the metadata store
     * @throws UserNotAuthorizedException the service is not allowed to update the element
     */
    private void recordAssessment(OpenMetadataStore store,
                                  String            elementGUID,
                                  ElementProperties existingProperties,
                                  Assessment        assessment) throws InvalidParameterException,
                                                                       PropertyServerException,
                                                                       UserNotAuthorizedException
    {
        if (existingProperties == null)
        {
            store.classifyMetadataElementInStore(elementGUID,
                                                 OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName,
                                                 store.getMetadataSourceOptions(),
                                                 new NewElementProperties(this.getElementProperties(assessment)));
        }
        else if (! assessment.equals(this.getAssessment(existingProperties)))
        {
            store.reclassifyMetadataElementInStore(elementGUID,
                                                   OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName,
                                                   true,
                                                   this.getElementProperties(assessment));
        }
    }


    /**
     * Convert an assessment into the properties of the DerivedData classification.
     *
     * @param assessment what was found
     * @return properties
     */
    private ElementProperties getElementProperties(Assessment assessment)
    {
        ElementProperties properties = propertyHelper.addEnumProperty(null,
                                                                      OpenMetadataProperty.REGENERABLE.name,
                                                                      Regenerability.getOpenTypeName(),
                                                                      assessment.regenerable().name());

        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.RECIPE_PROCESS_GUID.name, assessment.recipeProcessGUID());
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.COST_HINT_BASIS.name, assessment.costHintBasis());
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.BASIS.name, assessment.basis());

        if (assessment.inputCount() != null)
        {
            properties = propertyHelper.addIntProperty(properties, OpenMetadataProperty.INPUT_COUNT.name, assessment.inputCount());
        }
        if (assessment.inputsPresent() != null)
        {
            properties = propertyHelper.addIntProperty(properties, OpenMetadataProperty.INPUTS_PRESENT.name, assessment.inputsPresent());
        }
        if (assessment.inputsMissing() != null)
        {
            properties = propertyHelper.addIntProperty(properties, OpenMetadataProperty.INPUTS_MISSING.name, assessment.inputsMissing());
        }
        if (assessment.inputsNotMeasured() != null)
        {
            properties = propertyHelper.addIntProperty(properties, OpenMetadataProperty.INPUTS_NOT_MEASURED.name, assessment.inputsNotMeasured());
        }
        if (assessment.regenerationCostHint() != null)
        {
            properties = propertyHelper.addLongProperty(properties, OpenMetadataProperty.REGENERATION_COST_HINT.name, assessment.regenerationCostHint());
        }

        return properties;
    }


    /**
     * Convert the properties of a DerivedData classification into an assessment, so that it can be compared
     * with a new one.
     *
     * @param properties properties of the classification
     * @return assessment
     */
    private Assessment getAssessment(ElementProperties properties)
    {
        final String methodName = "getAssessment";

        String regenerableName = propertyHelper.getEnumPropertySymbolicName(governanceServiceName, OpenMetadataProperty.REGENERABLE.name, properties, methodName);

        Regenerability regenerable = null;

        for (Regenerability regenerability : Regenerability.values())
        {
            if (Objects.equals(regenerability.name(), regenerableName))
            {
                regenerable = regenerability;
            }
        }

        return new Assessment(regenerable,
                              propertyHelper.getStringProperty(governanceServiceName, OpenMetadataProperty.RECIPE_PROCESS_GUID.name, properties, methodName),
                              propertyHelper.getNullableIntProperty(governanceServiceName, OpenMetadataProperty.INPUT_COUNT.name, properties, methodName),
                              propertyHelper.getNullableIntProperty(governanceServiceName, OpenMetadataProperty.INPUTS_PRESENT.name, properties, methodName),
                              propertyHelper.getNullableIntProperty(governanceServiceName, OpenMetadataProperty.INPUTS_MISSING.name, properties, methodName),
                              propertyHelper.getNullableIntProperty(governanceServiceName, OpenMetadataProperty.INPUTS_NOT_MEASURED.name, properties, methodName),
                              propertyHelper.getNullableLongProperty(governanceServiceName, OpenMetadataProperty.REGENERATION_COST_HINT.name, properties, methodName),
                              propertyHelper.getStringProperty(governanceServiceName, OpenMetadataProperty.COST_HINT_BASIS.name, properties, methodName),
                              propertyHelper.getStringProperty(governanceServiceName, OpenMetadataProperty.BASIS.name, properties, methodName));
    }


    /**
     * Return the elements at the other end of the relationships of a particular type.
     *
     * @param store open metadata store
     * @param startingGUID unique identifier of the starting element
     * @param startingAtEnd which end of the relationship the starting element is at
     * @param relationshipTypeName type of relationship to follow
     * @return list of elements (may be empty)
     * @throws InvalidParameterException a problem with a parameter
     * @throws PropertyServerException a problem in the metadata store
     * @throws UserNotAuthorizedException the service is not allowed to read the elements
     */
    private List<OpenMetadataElement> getRelatedElements(OpenMetadataStore store,
                                                         String            startingGUID,
                                                         int               startingAtEnd,
                                                         String            relationshipTypeName) throws InvalidParameterException,
                                                                                                        PropertyServerException,
                                                                                                        UserNotAuthorizedException
    {
        List<OpenMetadataElement> elements = new ArrayList<>();

        int pageSize  = (governanceContext.getMaxPageSize() > 0) ? governanceContext.getMaxPageSize() : DEFAULT_PAGE_SIZE;
        int startFrom = 0;

        while (true)
        {
            RelatedMetadataElementList relatedElements = store.getRelatedMetadataElements(startingGUID, startingAtEnd, relationshipTypeName, startFrom, pageSize);

            if ((relatedElements == null) || (relatedElements.getElementList() == null) || (relatedElements.getElementList().isEmpty()))
            {
                return elements;
            }

            for (RelatedMetadataElement relatedElement : relatedElements.getElementList())
            {
                if ((relatedElement != null) && (relatedElement.getElement() != null))
                {
                    elements.add(relatedElement.getElement());
                }
            }

            if (relatedElements.getElementList().size() < pageSize)
            {
                return elements;
            }

            startFrom = startFrom + pageSize;
        }
    }
}
