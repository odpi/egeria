/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.mockito.ArgumentCaptor;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionContext;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.controls.MissingResourceRequest;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ActivityStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.Regenerability;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompletionStatus;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.ContentRelevanceClass;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * RegenerabilityAssessorGovernanceActionConnectorTest runs the Regenerability Assessor Governance Action
 * Service over a mocked governance context and checks the DerivedData classification that it records and the
 * guards that it produces.
 */
public class RegenerabilityAssessorGovernanceActionConnectorTest
{
    private static final String RESULT_GUID   = "result-guid";
    private static final String JOB_GUID      = "job-guid";
    private static final String RUN_GUID      = "run-guid";
    private static final String INPUT_1_GUID  = "input-1-guid";
    private static final String INPUT_2_GUID  = "input-2-guid";
    private static final String FOLDER_GUID   = "folder-guid";
    private static final String LANDING_GUID  = "landing-guid";
    private static final String MONITOR_GUID  = "monitor-guid";
    private static final String REPORT_GUID   = "report-guid";
    private static final String FINDING_GUID  = "finding-guid";

    private static final Date RUN_START = new Date(1796326812000L);
    private static final Date RUN_END   = new Date(1796326812000L + 5400000L);

    private final PropertyHelper propertyHelper = new PropertyHelper();

    private GovernanceActionContext governanceContext;
    private OpenMetadataStore       openMetadataStore;
    private Map<String, Object>     configurationProperties;
    private OpenMetadataElement     result;
    private OpenMetadataElement     inputOne;
    private OpenMetadataElement     inputTwo;


    /**
     * A mocked governance context where a job read two inputs and produced a result.  The first input is in
     * a folder beneath one that an integration connector monitors, and the second has a survey report.
     *
     * @throws Exception not expected
     */
    @BeforeMethod public void setUpContext() throws Exception
    {
        governanceContext = mock(GovernanceActionContext.class);
        openMetadataStore = mock(OpenMetadataStore.class);

        when(governanceContext.getOpenMetadataStore()).thenReturn(openMetadataStore);

        configurationProperties = new HashMap<>();

        result   = this.element(RESULT_GUID, OpenMetadataType.DATA_FILE.typeName);
        inputOne = this.element(INPUT_1_GUID, OpenMetadataType.DATA_FILE.typeName);
        inputTwo = this.element(INPUT_2_GUID, OpenMetadataType.DATA_FILE.typeName);

        OpenMetadataElement job = this.element(JOB_GUID, OpenMetadataType.DEPLOYED_SOFTWARE_COMPONENT.typeName, OpenMetadataType.PROCESS.typeName);

        when(openMetadataStore.getMetadataElementByGUID(RESULT_GUID)).thenReturn(result);
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(result)));

        this.related(RESULT_GUID, 2, OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName, this.run(RUN_GUID, ActivityStatus.COMPLETED, RUN_START, RUN_END));
        this.related(RUN_GUID, 2, OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName, job);
        this.related(JOB_GUID, 1, OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName,
                     this.run("failed-run-guid", ActivityStatus.FAILED, RUN_START, new Date(RUN_END.getTime() + 1000L)),
                     this.run(RUN_GUID, ActivityStatus.COMPLETED, RUN_START, RUN_END));
        this.related(JOB_GUID, 2, OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName, inputOne, inputTwo);

        this.related(INPUT_1_GUID, 2, OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName, this.element(FOLDER_GUID, OpenMetadataType.FILE_FOLDER.typeName));
        this.related(FOLDER_GUID, 2, OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName, this.element(LANDING_GUID, OpenMetadataType.FILE_FOLDER.typeName));
        this.related(LANDING_GUID, 2, OpenMetadataType.CATALOG_TARGET_RELATIONSHIP.typeName, this.element(MONITOR_GUID, OpenMetadataType.INTEGRATION_CONNECTOR.typeName));

        this.related(INPUT_2_GUID, 1, OpenMetadataType.REPORT_SUBJECT_RELATIONSHIP.typeName, this.element(REPORT_GUID, OpenMetadataType.SURVEY_REPORT.typeName));
    }


    /**
     * The decision for each combination of evidence.
     */
    @Test public void testDecide()
    {
        assertEquals(RegenerabilityAssessorGovernanceActionConnector.decide(false, 2, 0, 0), Regenerability.YES);
        assertEquals(RegenerabilityAssessorGovernanceActionConnector.decide(false, 1, 1, 0), Regenerability.NO);
        assertEquals(RegenerabilityAssessorGovernanceActionConnector.decide(false, 1, 1, 1), Regenerability.NO, "a missing input outranks one that is not measured");
        assertEquals(RegenerabilityAssessorGovernanceActionConnector.decide(true, 2, 0, 0), Regenerability.NO, "the recipe has gone");
        assertEquals(RegenerabilityAssessorGovernanceActionConnector.decide(false, 1, 0, 1), Regenerability.NOT_ESTABLISHED);
        assertEquals(RegenerabilityAssessorGovernanceActionConnector.decide(false, 0, 0, 0), Regenerability.NOT_ESTABLISHED, "a recipe with no known inputs");
    }


    /**
     * The recipe is the job that the producing run belongs to, both inputs were looked for and found, and the
     * cost hint is the elapsed time of the successful run.
     *
     * @throws Exception not expected
     */
    @Test public void testRegenerable() throws Exception
    {
        this.runService();

        ElementProperties properties = this.addedClassification();

        assertEquals(this.regenerable(properties), Regenerability.YES.name());
        assertEquals(this.string(properties, OpenMetadataProperty.RECIPE_PROCESS_GUID), JOB_GUID);
        assertEquals(this.integer(properties, OpenMetadataProperty.INPUT_COUNT), Integer.valueOf(2));
        assertEquals(this.integer(properties, OpenMetadataProperty.INPUTS_PRESENT), Integer.valueOf(2));
        assertEquals(this.integer(properties, OpenMetadataProperty.INPUTS_MISSING), Integer.valueOf(0));
        assertEquals(this.integer(properties, OpenMetadataProperty.INPUTS_NOT_MEASURED), Integer.valueOf(0));
        assertEquals(propertyHelper.getNullableLongProperty("test", OpenMetadataProperty.REGENERATION_COST_HINT.name, properties, "test"), Long.valueOf(5400000L));
        assertEquals(this.string(properties, OpenMetadataProperty.COST_HINT_BASIS), RegenerabilityAssessorGovernanceActionConnector.RUN_COST_HINT_BASIS);
        assertTrue(this.string(properties, OpenMetadataProperty.BASIS).startsWith(RegenerabilityAssessorGovernanceActionConnector.LINEAGE_BASIS));

        verify(openMetadataStore).setForLineage(true);
        this.verifyCompletion(RegenerabilityAssessorGuard.REGENERABLE.getName());
    }


    /**
     * An archived input has gone, so the content can not be regenerated.
     *
     * @throws Exception not expected
     */
    @Test public void testArchivedInput() throws Exception
    {
        this.classify(inputTwo, OpenMetadataType.MEMENTO_CLASSIFICATION.typeName, null);

        this.runService();

        ElementProperties properties = this.addedClassification();

        assertEquals(this.regenerable(properties), Regenerability.NO.name());
        assertEquals(this.integer(properties, OpenMetadataProperty.INPUTS_PRESENT), Integer.valueOf(1));
        assertEquals(this.integer(properties, OpenMetadataProperty.INPUTS_MISSING), Integer.valueOf(1));

        this.verifyCompletion(RegenerabilityAssessorGuard.NOT_REGENERABLE.getName());
    }


    /**
     * A Missing Resource request for action that a steward has confirmed means the input has gone.
     *
     * @throws Exception not expected
     */
    @Test public void testConfirmedMissingInput() throws Exception
    {
        this.related(INPUT_1_GUID, 2, OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName,
                     this.missingResourceRequest(Map.of(MissingResourceRequest.RESOLUTION_PROPERTY, MissingResourceRequest.RESOLUTION_CONFIRMED)));

        this.runService();

        ElementProperties properties = this.addedClassification();

        assertEquals(this.regenerable(properties), Regenerability.NO.name());
        assertEquals(this.integer(properties, OpenMetadataProperty.INPUTS_MISSING), Integer.valueOf(1));
    }


    /**
     * One absence is not reliable: an unresolved Missing Resource request for action means that the input
     * is not measured, even though it is monitored.
     *
     * @throws Exception not expected
     */
    @Test public void testUnresolvedMissingInput() throws Exception
    {
        this.related(INPUT_1_GUID, 2, OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName, this.missingResourceRequest(null));

        this.runService();

        ElementProperties properties = this.addedClassification();

        assertEquals(this.regenerable(properties), Regenerability.NOT_ESTABLISHED.name());
        assertEquals(this.integer(properties, OpenMetadataProperty.INPUTS_PRESENT), Integer.valueOf(1));
        assertEquals(this.integer(properties, OpenMetadataProperty.INPUTS_MISSING), Integer.valueOf(0));
        assertEquals(this.integer(properties, OpenMetadataProperty.INPUTS_NOT_MEASURED), Integer.valueOf(1));

        this.verifyCompletion(RegenerabilityAssessorGuard.REGENERABILITY_NOT_ESTABLISHED.getName());
    }


    /**
     * An input that nothing has looked for is not measured.
     *
     * @throws Exception not expected
     */
    @Test public void testInputNotMeasured() throws Exception
    {
        this.related(INPUT_2_GUID, 1, OpenMetadataType.REPORT_SUBJECT_RELATIONSHIP.typeName);

        this.runService();

        ElementProperties properties = this.addedClassification();

        assertEquals(this.regenerable(properties), Regenerability.NOT_ESTABLISHED.name());
        assertEquals(this.integer(properties, OpenMetadataProperty.INPUTS_NOT_MEASURED), Integer.valueOf(1));
    }


    /**
     * An archived recipe means the content can not be regenerated, whatever the state of the inputs.
     *
     * @throws Exception not expected
     */
    @Test public void testArchivedRecipe() throws Exception
    {
        OpenMetadataElement job = this.element(JOB_GUID, OpenMetadataType.DEPLOYED_SOFTWARE_COMPONENT.typeName, OpenMetadataType.PROCESS.typeName);

        this.classify(job, OpenMetadataType.MEMENTO_CLASSIFICATION.typeName, null);
        this.related(RUN_GUID, 2, OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName, job);

        this.runService();

        assertEquals(this.regenerable(this.addedClassification()), Regenerability.NO.name());
    }


    /**
     * An element that no process produces is left alone.
     *
     * @throws Exception not expected
     */
    @Test public void testNotDerived() throws Exception
    {
        this.related(RESULT_GUID, 2, OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName);

        this.runService();

        this.verifyNothingChanged();
        this.verifyCompletion(RegenerabilityAssessorGuard.NOT_DERIVED.getName());
    }


    /**
     * Content that is classified as derived, but has no lineage, is not established.
     *
     * @throws Exception not expected
     */
    @Test public void testDerivedWithoutLineage() throws Exception
    {
        this.related(RESULT_GUID, 2, OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName);
        this.classify(result,
                      OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION.typeName,
                      propertyHelper.addStringProperty(null, OpenMetadataProperty.RELEVANCE_CLASS.name, ContentRelevanceClass.DERIVED.getName()));

        this.runService();

        ElementProperties properties = this.addedClassification();

        assertEquals(this.regenerable(properties), Regenerability.NOT_ESTABLISHED.name());
        assertNull(this.string(properties, OpenMetadataProperty.RECIPE_PROCESS_GUID));
        assertNull(this.integer(properties, OpenMetadataProperty.INPUT_COUNT));
    }


    /**
     * A classification that this service did not set is a steward's assessment and is kept.
     *
     * @throws Exception not expected
     */
    @Test public void testStewardAssessmentKept() throws Exception
    {
        ElementProperties stewardProperties = propertyHelper.addEnumProperty(null, OpenMetadataProperty.REGENERABLE.name, Regenerability.getOpenTypeName(), Regenerability.NO.name());

        this.classify(result,
                      OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName,
                      propertyHelper.addStringProperty(stewardProperties, OpenMetadataProperty.BASIS.name, "The licence for the solver has lapsed"));

        this.runService();

        this.verifyNothingChanged();
        this.verifyCompletion(RegenerabilityAssessorGuard.STEWARD_ASSESSMENT_KEPT.getName());
    }


    /**
     * An earlier assessment by this service is replaced when the evidence changes, and left alone when it
     * has not, so that the classification only gets a new version when there is something new to say.
     *
     * @throws Exception not expected
     */
    @Test public void testReassessment() throws Exception
    {
        this.runService();

        ElementProperties firstAssessment = this.addedClassification();

        /*
         * Same evidence: nothing is written.
         */
        this.setUpContext();
        this.classify(result, OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName, firstAssessment);

        this.runService();

        this.verifyNothingChanged();
        this.verifyCompletion(RegenerabilityAssessorGuard.REGENERABLE.getName());

        /*
         * An input has gone: the classification is replaced.
         */
        this.setUpContext();
        this.classify(result, OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName, firstAssessment);
        this.classify(inputOne, OpenMetadataType.MEMENTO_CLASSIFICATION.typeName, null);

        this.runService();

        ArgumentCaptor<ElementProperties> properties = ArgumentCaptor.forClass(ElementProperties.class);

        verify(openMetadataStore).reclassifyMetadataElementInStore(eq(RESULT_GUID), eq(OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName), eq(true), properties.capture());
        assertEquals(this.regenerable(properties.getValue()), Regenerability.NO.name());
    }


    /**
     * An assessment that is no longer supported by the lineage is removed.
     *
     * @throws Exception not expected
     */
    @Test public void testLineageRemoved() throws Exception
    {
        this.related(RESULT_GUID, 2, OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName);
        this.classify(result,
                      OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName,
                      propertyHelper.addStringProperty(null, OpenMetadataProperty.BASIS.name, RegenerabilityAssessorGovernanceActionConnector.LINEAGE_BASIS + ": one process produces this content"));

        this.runService();

        verify(openMetadataStore).declassifyMetadataElementInStore(eq(RESULT_GUID), eq(OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName), any());
    }


    /**
     * The files beneath a folder are assessed with it, unless assessMembers is false.
     *
     * @throws Exception not expected
     */
    @Test public void testMembers() throws Exception
    {
        OpenMetadataElement resultsFolder = this.element("results-folder-guid", OpenMetadataType.FILE_FOLDER.typeName);

        when(openMetadataStore.getMetadataElementByGUID("results-folder-guid")).thenReturn(resultsFolder);
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(resultsFolder)));
        this.related("results-folder-guid", 1, OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName, result);

        this.runService();

        assertEquals(this.regenerable(this.addedClassification()), Regenerability.YES.name());

        this.setUpContext();
        when(openMetadataStore.getMetadataElementByGUID("results-folder-guid")).thenReturn(resultsFolder);
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(resultsFolder)));
        this.related("results-folder-guid", 1, OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName, result);
        when(governanceContext.getRequestParameters()).thenReturn(Map.of(RegenerabilityAssessorRequestParameter.ASSESS_MEMBERS.getName(), "false"));

        this.runService();

        this.verifyNothingChanged();
        this.verifyCompletion(RegenerabilityAssessorGuard.NOT_DERIVED.getName());
    }


    /**
     * No action targets is reported through the guard.
     *
     * @throws Exception not expected
     */
    @Test public void testNoTargets() throws Exception
    {
        when(governanceContext.getActionTargetElements()).thenReturn(null);

        this.runService();

        this.verifyNothingChanged();
        verify(governanceContext).recordCompletionStatus(eq(RegenerabilityAssessorGuard.NO_TARGETS.getCompletionStatus()),
                                                         eq(List.of(RegenerabilityAssessorGuard.NO_TARGETS.getName())),
                                                         isNull(),
                                                         isNull(),
                                                         nullable(AuditLogMessageDefinition.class));
    }


    /**
     * Run the service.
     *
     * @throws Exception not expected
     */
    private void runService() throws Exception
    {
        Connection connection = new Connection();

        connection.setConfigurationProperties(configurationProperties);

        RegenerabilityAssessorGovernanceActionConnector connector = new RegenerabilityAssessorGovernanceActionConnector();

        connector.initialize("test-instance", connection);
        connector.setGovernanceContext(governanceContext);
        connector.start();
    }


    /**
     * Return the properties of the DerivedData classification that the service added to the result.
     *
     * @return classification properties
     * @throws Exception not expected
     */
    private ElementProperties addedClassification() throws Exception
    {
        ArgumentCaptor<NewElementProperties> properties = ArgumentCaptor.forClass(NewElementProperties.class);

        verify(openMetadataStore).classifyMetadataElementInStore(eq(RESULT_GUID), eq(OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName), any(), properties.capture());

        return properties.getValue();
    }


    /**
     * Check that the service did not add, replace or remove a classification.
     *
     * @throws Exception not expected
     */
    private void verifyNothingChanged() throws Exception
    {
        verify(openMetadataStore, never()).classifyMetadataElementInStore(anyString(), anyString(), any(), any());
        verify(openMetadataStore, never()).reclassifyMetadataElementInStore(anyString(), anyString(), anyBoolean(), any());
        verify(openMetadataStore, never()).declassifyMetadataElementInStore(anyString(), anyString(), any());
    }


    /**
     * Check the guard.
     *
     * @param guard expected guard
     * @throws Exception not expected
     */
    private void verifyCompletion(String guard) throws Exception
    {
        verify(governanceContext).recordCompletionStatus(eq(CompletionStatus.ACTIONED),
                                                         eq(List.of(guard)),
                                                         isNull(),
                                                         isNull(),
                                                         nullable(AuditLogMessageDefinition.class));
    }


    private String regenerable(ElementProperties properties)
    {
        return propertyHelper.getEnumPropertySymbolicName("test", OpenMetadataProperty.REGENERABLE.name, properties, "test");
    }


    private String string(ElementProperties properties, OpenMetadataProperty property)
    {
        return propertyHelper.getStringProperty("test", property.name, properties, "test");
    }


    private Integer integer(ElementProperties properties, OpenMetadataProperty property)
    {
        return propertyHelper.getNullableIntProperty("test", property.name, properties, "test");
    }


    /**
     * Set up the elements returned for a relationship type from a starting element.
     *
     * @param startingGUID starting element
     * @param startingAtEnd which end the starting element is at
     * @param relationshipTypeName relationship type
     * @param relatedElements elements at the other end
     * @throws Exception not expected
     */
    private void related(String                 startingGUID,
                         int                    startingAtEnd,
                         String                 relationshipTypeName,
                         OpenMetadataElement... relatedElements) throws Exception
    {
        List<RelatedMetadataElement> elementList = new ArrayList<>();

        for (OpenMetadataElement element : relatedElements)
        {
            RelatedMetadataElement relatedElement = new RelatedMetadataElement();

            relatedElement.setElement(element);
            elementList.add(relatedElement);
        }

        RelatedMetadataElementList relatedElementList = new RelatedMetadataElementList();

        relatedElementList.setElementList(elementList);

        when(openMetadataStore.getRelatedMetadataElements(eq(startingGUID), eq(startingAtEnd), eq(relationshipTypeName), eq(0), anyInt())).thenReturn(relatedElementList);
    }


    /**
     * Return a run of a process.
     *
     * @param guid unique identifier
     * @param activityStatus how it ended
     * @param startTime when it started
     * @param completionTime when it ended
     * @return element
     */
    private OpenMetadataElement run(String         guid,
                                    ActivityStatus activityStatus,
                                    Date           startTime,
                                    Date           completionTime)
    {
        OpenMetadataElement element = this.element(guid, OpenMetadataType.TRANSIENT_EMBEDDED_PROCESS.typeName, OpenMetadataType.PROCESS.typeName);

        ElementProperties properties = propertyHelper.addEnumProperty(null, OpenMetadataProperty.ACTIVITY_STATUS.name, ActivityStatus.getOpenTypeName(), activityStatus.name());

        properties = propertyHelper.addDateProperty(properties, OpenMetadataProperty.START_TIME.name, startTime);
        properties = propertyHelper.addDateProperty(properties, OpenMetadataProperty.COMPLETION_TIME.name, completionTime);

        element.setElementProperties(properties);

        return element;
    }


    /**
     * Return a Missing Resource request for action annotation.
     *
     * @param actionProperties action properties
     * @return element
     */
    private OpenMetadataElement missingResourceRequest(Map<String, String> actionProperties)
    {
        OpenMetadataElement element = this.element(FINDING_GUID, OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName);

        ElementProperties properties = propertyHelper.addStringProperty(null, OpenMetadataProperty.ANNOTATION_TYPE.name, MissingResourceRequest.ANNOTATION_TYPE);

        if (actionProperties != null)
        {
            properties = propertyHelper.addStringMapProperty(properties, OpenMetadataProperty.ACTION_PROPERTIES.name, actionProperties);
        }

        element.setElementProperties(properties);

        return element;
    }


    /**
     * Attach a classification to an element.
     *
     * @param element element
     * @param classificationName name of the classification
     * @param properties its properties
     */
    private void classify(OpenMetadataElement element,
                          String              classificationName,
                          ElementProperties   properties)
    {
        AttachedClassification classification = new AttachedClassification();

        classification.setClassificationName(classificationName);
        classification.setClassificationProperties(properties);

        List<AttachedClassification> classifications = (element.getClassifications() == null) ? new ArrayList<>() : new ArrayList<>(element.getClassifications());

        classifications.add(classification);
        element.setClassifications(classifications);
    }


    /**
     * Return an element.
     *
     * @param guid unique identifier
     * @param typeName type
     * @param superTypeNames its super types
     * @return element
     */
    private OpenMetadataElement element(String    guid,
                                        String    typeName,
                                        String... superTypeNames)
    {
        List<String> superTypes = new ArrayList<>(List.of(superTypeNames));

        superTypes.add(OpenMetadataType.OPEN_METADATA_ROOT.typeName);

        ElementType elementType = new ElementType();

        elementType.setTypeName(typeName);
        elementType.setSuperTypeNames(superTypes);

        OpenMetadataElement element = new OpenMetadataElement();

        element.setElementGUID(guid);
        element.setType(elementType);

        return element;
    }


    /**
     * Return an action target.
     *
     * @param element target element
     * @return action target
     */
    private ActionTargetElement actionTarget(OpenMetadataElement element)
    {
        ActionTargetElement actionTarget = new ActionTargetElement();

        actionTarget.setActionTargetName("derivedContent");
        actionTarget.setActionTargetGUID(element.getElementGUID());
        actionTarget.setTargetElement(element);

        return actionTarget;
    }
}
