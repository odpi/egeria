/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.mockito.ArgumentCaptor;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionContext;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.properties.NewActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.actions.ToDoProperties;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.ActionType;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.ActionTargetType;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.GuardType;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyActionTarget;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertThrows;
import static org.testng.Assert.assertTrue;

/**
 * EvaluateAnnotationsGovernanceActionConnectorTest runs the Evaluate Annotations Governance Action Service over a
 * mocked governance context and survey report, and checks the to dos it opens and the guards it produces.
 */
public class EvaluateAnnotationsGovernanceActionConnectorTest
{
    private static final String SURVEY_REPORT_GUID  = "survey-report-guid";
    private static final String STEWARD_GUID        = "steward-guid";
    private static final String SPONSOR_GUID        = "sponsor-guid";
    private static final String ENGINE_ACTION_GUID  = "engine-action-guid";
    private static final String REPORTED_ANNOTATION = OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName;
    private static final int    PAGE_SIZE           = 100;

    private GovernanceActionContext governanceContext;
    private OpenMetadataStore       openMetadataStore;


    /**
     * A mocked governance context with a steward and a survey report as action targets.  Each to do that the
     * service opens gets the unique identifier "to-do-for-" followed by the unique identifier of its request for action.
     *
     * @throws Exception not expected
     */
    @BeforeMethod public void setUpContext() throws Exception
    {
        governanceContext = mock(GovernanceActionContext.class);
        openMetadataStore = mock(OpenMetadataStore.class);

        when(governanceContext.getOpenMetadataStore()).thenReturn(openMetadataStore);
        when(governanceContext.getEngineActionGUID()).thenReturn(ENGINE_ACTION_GUID);
        when(governanceContext.getMaxPageSize()).thenReturn(PAGE_SIZE);
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(SurveyActionTarget.SURVEY_REPORT.getName(), SURVEY_REPORT_GUID),
                                                                             this.actionTarget(ActionTarget.STEWARD.getName(), STEWARD_GUID)));
        when(governanceContext.openToDo(isNull(), any(ToDoProperties.class), anyString(), nullable(String.class), any())).thenAnswer(
                invocation -> "to-do-for-" + invocation.<List<NewActionTarget>>getArgument(4).get(0).getActionTargetGUID());
    }


    /**
     * A to do is opened for the steward for each request for action annotation, and not for the other annotations.
     * Each to do has its own unique name, made from the engine action and its request for action, and is passed on
     * as a stewardAction action target.
     *
     * @throws Exception not expected
     */
    @Test public void testToDoForEachRequestForAction() throws Exception
    {
        this.reportAnnotations(0, this.annotation("rfa-1-guid", OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName),
                                  this.annotation("profile-guid", OpenMetadataType.RESOURCE_PROFILE_ANNOTATION.typeName),
                                  this.annotation("rfa-2-guid", OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName));

        this.runService();

        ArgumentCaptor<ToDoProperties>        toDoProperties = ArgumentCaptor.forClass(ToDoProperties.class);
        ArgumentCaptor<List<NewActionTarget>> toDoTargets    = ArgumentCaptor.captor();

        verify(governanceContext, times(2)).openToDo(isNull(), toDoProperties.capture(), eq(STEWARD_GUID), isNull(), toDoTargets.capture());

        assertEquals(toDoProperties.getAllValues().get(0).getQualifiedName(), "<Unknown>::" + ENGINE_ACTION_GUID + "::rfa-1-guid");
        assertEquals(toDoProperties.getAllValues().get(1).getQualifiedName(), "<Unknown>::" + ENGINE_ACTION_GUID + "::rfa-2-guid");
        assertEquals(toDoProperties.getValue().getDisplayName(), ActionType.REQUEST_FOR_ACTION.getDescription());
        assertEquals(toDoProperties.getValue().getCategory(), ActionType.REQUEST_FOR_ACTION.getDisplayName());

        assertEquals(toDoTargets.getAllValues().get(0).size(), 1);
        assertEquals(toDoTargets.getAllValues().get(0).get(0).getActionTargetGUID(), "rfa-1-guid");
        assertEquals(toDoTargets.getAllValues().get(0).get(0).getActionTargetName(), ActionType.REQUEST_FOR_ACTION.getActionTargetName());
        assertEquals(toDoTargets.getAllValues().get(1).get(0).getActionTargetGUID(), "rfa-2-guid");

        this.verifyToDosPassedOn("to-do-for-rfa-1-guid", "to-do-for-rfa-2-guid");
    }


    /**
     * The subtypes of RequestForAction, such as the PathViolationAnnotation from the folder survey, are requests for
     * action too.
     *
     * @throws Exception not expected
     */
    @Test public void testRequestForActionSubtype() throws Exception
    {
        this.reportAnnotations(0, this.annotation("violation-guid",
                                                  OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName,
                                                  OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName,
                                                  OpenMetadataType.ANNOTATION.typeName));

        this.runService();

        this.verifyToDosPassedOn("to-do-for-violation-guid");
    }


    /**
     * The sponsor is recorded on each to do.
     *
     * @throws Exception not expected
     */
    @Test public void testSponsor() throws Exception
    {
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(SurveyActionTarget.SURVEY_REPORT.getName(), SURVEY_REPORT_GUID),
                                                                             this.actionTarget(ActionTarget.STEWARD.getName(), STEWARD_GUID),
                                                                             this.actionTarget(ActionTarget.SPONSOR.getName(), SPONSOR_GUID)));

        this.reportAnnotations(0, this.annotation("rfa-1-guid", OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName));

        this.runService();

        verify(governanceContext).openToDo(isNull(), any(ToDoProperties.class), eq(STEWARD_GUID), eq(SPONSOR_GUID), any());

        this.verifyToDosPassedOn("to-do-for-rfa-1-guid");
    }


    /**
     * An engine action that is restarted passes on the to dos it opened before, rather than failing because their
     * unique names are already in use.
     *
     * @throws Exception not expected
     */
    @Test public void testExistingToDoReused() throws Exception
    {
        OpenMetadataElement existingToDo = new OpenMetadataElement();

        existingToDo.setElementGUID("existing-to-do-guid");

        when(openMetadataStore.getMetadataElementByUniqueName("<Unknown>::" + ENGINE_ACTION_GUID + "::rfa-1-guid",
                                                              OpenMetadataProperty.QUALIFIED_NAME.name)).thenReturn(existingToDo);

        this.reportAnnotations(0, this.annotation("rfa-1-guid", OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName),
                                  this.annotation("rfa-2-guid", OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName));

        this.runService();

        verify(governanceContext, times(1)).openToDo(isNull(), any(ToDoProperties.class), anyString(), nullable(String.class), any());

        this.verifyToDosPassedOn("existing-to-do-guid", "to-do-for-rfa-2-guid");
    }


    /**
     * The annotations are read page by page, until the store returns no more.
     *
     * @throws Exception not expected
     */
    @Test public void testAnnotationsOnLaterPages() throws Exception
    {
        when(governanceContext.getMaxPageSize()).thenReturn(2);

        this.reportAnnotations(0, this.annotation("rfa-1-guid", OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName),
                                  this.annotation("profile-guid", OpenMetadataType.RESOURCE_PROFILE_ANNOTATION.typeName));
        this.reportAnnotations(2, this.annotation("rfa-2-guid", OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName));

        this.runService();

        verify(openMetadataStore).getRelatedMetadataElements(SURVEY_REPORT_GUID, 1, REPORTED_ANNOTATION, 0, 2);
        verify(openMetadataStore).getRelatedMetadataElements(SURVEY_REPORT_GUID, 1, REPORTED_ANNOTATION, 2, 2);
        verify(openMetadataStore).getRelatedMetadataElements(SURVEY_REPORT_GUID, 1, REPORTED_ANNOTATION, 4, 2);
        verify(openMetadataStore, times(3)).getRelatedMetadataElements(anyString(), anyInt(), anyString(), anyInt(), anyInt());

        this.verifyToDosPassedOn("to-do-for-rfa-1-guid", "to-do-for-rfa-2-guid");
    }


    /**
     * The store leaves out the annotations that the service can not see, so a page can be short, or even empty,
     * before the last page.  Neither ends the search.
     *
     * @throws Exception not expected
     */
    @Test public void testShortAndEmptyPages() throws Exception
    {
        when(governanceContext.getMaxPageSize()).thenReturn(2);

        this.reportAnnotations(0, this.annotation("rfa-1-guid", OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName));
        this.reportAnnotations(2);
        this.reportAnnotations(4, this.annotation("rfa-2-guid", OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName));

        this.runService();

        verify(openMetadataStore, times(4)).getRelatedMetadataElements(anyString(), anyInt(), anyString(), anyInt(), anyInt());

        this.verifyToDosPassedOn("to-do-for-rfa-1-guid", "to-do-for-rfa-2-guid");
    }


    /**
     * With no maximum page size, the paging start point can not move on, so the survey report is read once.
     *
     * @throws Exception not expected
     */
    @Test(timeOut = 10000) public void testNoMaximumPageSize() throws Exception
    {
        when(governanceContext.getMaxPageSize()).thenReturn(0);
        when(openMetadataStore.getRelatedMetadataElements(SURVEY_REPORT_GUID, 1, REPORTED_ANNOTATION, 0, 0)).thenReturn(
                this.page(this.annotation("rfa-1-guid", OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName)));

        this.runService();

        verify(openMetadataStore, times(1)).getRelatedMetadataElements(anyString(), anyInt(), anyString(), anyInt(), anyInt());

        this.verifyToDosPassedOn("to-do-for-rfa-1-guid");
    }


    /**
     * A survey report without requests for action needs no to dos.  The service still completes with
     * actions-actioned, since there is nothing left for the steward to do.
     *
     * @throws Exception not expected
     */
    @Test public void testNoRequestsForAction() throws Exception
    {
        this.reportAnnotations(0, this.annotation("profile-guid", OpenMetadataType.RESOURCE_PROFILE_ANNOTATION.typeName));

        this.runService();

        verify(governanceContext, never()).openToDo(any(), any(ToDoProperties.class), any(), any(), any());
        verify(governanceContext).recordCompletionStatus(eq(EvaluateAnnotationsGuard.ACTIONS_ACTIONED.getCompletionStatus()),
                                                         eq(List.of(EvaluateAnnotationsGuard.ACTIONS_ACTIONED.getName())),
                                                         isNull(),
                                                         isNull(),
                                                         any(AuditLogMessageDefinition.class));
    }


    /**
     * The action targets are identified by their unique identifiers, so the service works even if the engine could
     * not retrieve their elements.
     *
     * @throws Exception not expected
     */
    @Test public void testActionTargetsWithoutElements() throws Exception
    {
        ActionTargetElement surveyReport = this.actionTarget(SurveyActionTarget.SURVEY_REPORT.getName(), SURVEY_REPORT_GUID);
        ActionTargetElement steward      = this.actionTarget(ActionTarget.STEWARD.getName(), STEWARD_GUID);

        surveyReport.setTargetElement(null);
        steward.setTargetElement(null);

        when(governanceContext.getActionTargetElements()).thenReturn(List.of(surveyReport, steward));

        this.reportAnnotations(0, this.annotation("rfa-1-guid", OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName));

        this.runService();

        this.verifyToDosPassedOn("to-do-for-rfa-1-guid");
    }


    /**
     * Without a survey report there is nothing to evaluate.
     *
     * @throws Exception not expected
     */
    @Test public void testNoSurveyReport() throws Exception
    {
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(ActionTarget.STEWARD.getName(), STEWARD_GUID)));

        this.runService();

        this.verifyNothingEvaluated(EvaluateAnnotationsGuard.NO_SURVEY_REPORT);
    }


    /**
     * Without a steward there is nobody to give the to dos to.
     *
     * @throws Exception not expected
     */
    @Test public void testMissingSteward() throws Exception
    {
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(SurveyActionTarget.SURVEY_REPORT.getName(), SURVEY_REPORT_GUID)));

        this.runService();

        this.verifyNothingEvaluated(EvaluateAnnotationsGuard.MISSING_STEWARD);
    }


    /**
     * A failure records the evaluation-failed guard, so that a governance action process can respond to it, and the
     * exception is still thrown.
     *
     * @throws Exception not expected
     */
    @Test public void testEvaluationFailed() throws Exception
    {
        doThrow(mock(PropertyServerException.class)).when(openMetadataStore).getRelatedMetadataElements(anyString(), anyInt(), anyString(), anyInt(), anyInt());

        assertThrows(ConnectorCheckedException.class, this::runService);

        verify(governanceContext).recordCompletionStatus(eq(EvaluateAnnotationsGuard.EVALUATION_FAILED.getCompletionStatus()),
                                                         eq(List.of(EvaluateAnnotationsGuard.EVALUATION_FAILED.getName())),
                                                         isNull(),
                                                         isNull(),
                                                         nullable(String.class));
    }


    /**
     * The provider publishes the action targets that the service reads and the to dos that it passes on.
     */
    @Test public void testProviderSpecification()
    {
        EvaluateAnnotationsGovernanceActionProvider provider = new EvaluateAnnotationsGovernanceActionProvider();

        assertEquals(this.getActionTargetNames(provider.getSupportedActionTargetTypes()),
                     List.of(SurveyActionTarget.STEWARD.getName(), SurveyActionTarget.SURVEY_REPORT.getName(), ActionTarget.SPONSOR.getName()));
        assertEquals(this.getActionTargetNames(provider.getProducedActionTargetTypes()),
                     List.of(SurveyActionTarget.TO_DO_ELEMENT.getName()));

        List<String> guardNames = new ArrayList<>();

        for (GuardType guardType : provider.getProducedGuards())
        {
            guardNames.add(guardType.getName());
        }

        assertTrue(guardNames.contains(EvaluateAnnotationsGuard.ACTIONS_ACTIONED.getName()));
        assertTrue(guardNames.contains(EvaluateAnnotationsGuard.EVALUATION_FAILED.getName()));
    }


    /**
     * Run the service.
     *
     * @throws Exception not expected
     */
    private void runService() throws Exception
    {
        EvaluateAnnotationsGovernanceActionConnector connector = new EvaluateAnnotationsGovernanceActionConnector();

        connector.initialize("test-instance", new Connection());
        connector.setGovernanceContext(governanceContext);
        connector.start();
    }


    /**
     * Check that the service completed successfully and passed on the to dos as stewardAction action targets.
     *
     * @param toDoGUIDs unique identifiers of the expected to dos, in order
     * @throws Exception not expected
     */
    private void verifyToDosPassedOn(String... toDoGUIDs) throws Exception
    {
        ArgumentCaptor<List<NewActionTarget>> newActionTargets = ArgumentCaptor.captor();

        verify(governanceContext).recordCompletionStatus(eq(EvaluateAnnotationsGuard.ACTIONS_ACTIONED.getCompletionStatus()),
                                                         eq(List.of(EvaluateAnnotationsGuard.ACTIONS_ACTIONED.getName())),
                                                         isNull(),
                                                         newActionTargets.capture(),
                                                         any(AuditLogMessageDefinition.class));

        assertEquals(newActionTargets.getValue().size(), toDoGUIDs.length);

        for (int i = 0; i < toDoGUIDs.length; i++)
        {
            assertEquals(newActionTargets.getValue().get(i).getActionTargetGUID(), toDoGUIDs[i]);
            assertEquals(newActionTargets.getValue().get(i).getActionTargetName(), SurveyActionTarget.TO_DO_ELEMENT.getName());
        }
    }


    /**
     * Check that the service stopped with the requested guard before reading the survey report.
     *
     * @param guard expected guard
     * @throws Exception not expected
     */
    private void verifyNothingEvaluated(EvaluateAnnotationsGuard guard) throws Exception
    {
        verify(openMetadataStore, never()).getRelatedMetadataElements(anyString(), anyInt(), anyString(), anyInt(), anyInt());
        verify(governanceContext, never()).openToDo(any(), any(ToDoProperties.class), any(), any(), any());
        verify(governanceContext).recordCompletionStatus(eq(guard.getCompletionStatus()),
                                                         eq(List.of(guard.getName())),
                                                         isNull(),
                                                         isNull(),
                                                         any(AuditLogMessageDefinition.class));
    }


    /**
     * Return the names of the action target types.
     *
     * @param actionTargetTypes action target types from the provider
     * @return names
     */
    private List<String> getActionTargetNames(List<ActionTargetType> actionTargetTypes)
    {
        List<String> names = new ArrayList<>();

        for (ActionTargetType actionTargetType : actionTargetTypes)
        {
            names.add(actionTargetType.getName());
        }

        return names;
    }


    /**
     * Set up the page of annotations that the survey report returns at a paging start point.
     *
     * @param startFrom paging start point
     * @param annotations annotations on the page
     * @throws Exception not expected
     */
    private void reportAnnotations(int                       startFrom,
                                   RelatedMetadataElement... annotations) throws Exception
    {
        when(openMetadataStore.getRelatedMetadataElements(eq(SURVEY_REPORT_GUID), eq(1), eq(REPORTED_ANNOTATION), eq(startFrom), anyInt())).thenReturn(this.page(annotations));
    }


    /**
     * Return a page of related elements.
     *
     * @param annotations annotations on the page
     * @return page
     */
    private RelatedMetadataElementList page(RelatedMetadataElement... annotations)
    {
        RelatedMetadataElementList page = new RelatedMetadataElementList();

        page.setElementList(List.of(annotations));

        return page;
    }


    /**
     * Return an annotation linked to the survey report.
     *
     * @param guid unique identifier of the annotation
     * @param typeName type of the annotation
     * @param superTypeNames super types of the annotation's type
     * @return related element
     */
    private RelatedMetadataElement annotation(String    guid,
                                              String    typeName,
                                              String... superTypeNames)
    {
        ElementType elementType = new ElementType();

        elementType.setTypeName(typeName);
        elementType.setSuperTypeNames(List.of(superTypeNames));

        OpenMetadataElement element = new OpenMetadataElement();

        element.setElementGUID(guid);
        element.setType(elementType);

        RelatedMetadataElement relatedMetadataElement = new RelatedMetadataElement();

        relatedMetadataElement.setElement(element);

        return relatedMetadataElement;
    }


    /**
     * Return an action target whose element has been retrieved.
     *
     * @param name name of the action target
     * @param guid unique identifier of the element
     * @return action target
     */
    private ActionTargetElement actionTarget(String name,
                                             String guid)
    {
        OpenMetadataElement targetElement = new OpenMetadataElement();

        targetElement.setElementGUID(guid);

        ActionTargetElement actionTarget = new ActionTargetElement();

        actionTarget.setActionTargetName(name);
        actionTarget.setActionTargetGUID(guid);
        actionTarget.setTargetElement(targetElement);

        return actionTarget;
    }
}
