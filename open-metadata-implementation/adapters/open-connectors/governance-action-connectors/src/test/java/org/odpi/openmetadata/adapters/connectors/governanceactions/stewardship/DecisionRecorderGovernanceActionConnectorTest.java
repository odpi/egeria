/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.mockito.ArgumentCaptor;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionContext;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.DecisionClient;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.properties.NewActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.decisions.AssessmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.decisions.DecisionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.decisions.OutcomeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.MetadataSourceOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * DecisionRecorderGovernanceActionConnectorTest runs the Decision Recorder Governance Action Service over a
 * mocked governance context and checks the decision it creates, what the decision is linked to and the guards
 * it produces.
 */
public class DecisionRecorderGovernanceActionConnectorTest
{
    private static final String ASSET_GUID         = "asset-guid";
    private static final String CONTRACT_GUID      = "contract-guid";
    private static final String TO_DO_GUID         = "to-do-guid";
    private static final String STEWARD_GUID       = "steward-guid";
    private static final String SPONSOR_GUID       = "sponsor-guid";
    private static final String DECISION_GUID      = "decision-guid";
    private static final String ENGINE_ACTION_GUID = "engine-action-guid";

    private GovernanceActionContext governanceContext;
    private DecisionClient          decisionClient;
    private Map<String, Object>     configurationProperties;


    /**
     * A mocked governance context with no request parameters or action targets.
     *
     * @throws Exception not expected
     */
    @BeforeMethod public void setUpContext() throws Exception
    {
        governanceContext = mock(GovernanceActionContext.class);
        decisionClient    = mock(DecisionClient.class);

        when(governanceContext.getDecisionClient()).thenReturn(decisionClient);
        when(governanceContext.getEngineActionGUID()).thenReturn(ENGINE_ACTION_GUID);
        when(decisionClient.getMetadataSourceOptions()).thenReturn(new MetadataSourceOptions());
        when(decisionClient.createDecision(any(), any(), any(), any())).thenReturn(DECISION_GUID);

        configurationProperties = new HashMap<>();
    }


    /**
     * The decision is about the asset; the contract and the steward's to do are the evidence, assessed by the
     * steward; the steward and sponsor are not linked.
     *
     * @throws Exception not expected
     */
    @Test public void testDecisionRecorded() throws Exception
    {
        when(governanceContext.getRequestParameters()).thenReturn(Map.of(DecisionRecorderRequestParameter.DECISION_TITLE.getName(), "Release from quarantine",
                                                                         DecisionRecorderRequestParameter.DECISION_SUMMARY.getName(), "The asset now meets its contract.",
                                                                         DecisionRecorderRequestParameter.SIGNATURE_RECORD_REFERENCE.getName(), "QMS-1234/sig/77",
                                                                         DecisionRecorderRequestParameter.RECORDED_REQUEST_PARAMETERS.getName(), "contractName, contractResult, missing",
                                                                         "contractName", "Simulation KPIs",
                                                                         "contractResult", "contract-passed",
                                                                         "notRecorded", "x"));
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(ActionTarget.NEW_ASSET.getName(), ASSET_GUID, null),
                                                                             this.actionTarget("contract", CONTRACT_GUID, null),
                                                                             this.actionTarget("stewardAction", TO_DO_GUID, null),
                                                                             this.actionTarget(ActionTarget.STEWARD.getName(), STEWARD_GUID, OpenMetadataType.PERSON.typeName),
                                                                             this.actionTarget(ActionTarget.SPONSOR.getName(), SPONSOR_GUID, null)));

        this.runService();

        ArgumentCaptor<NewElementOptions>  options    = ArgumentCaptor.forClass(NewElementOptions.class);
        ArgumentCaptor<DecisionProperties> properties = ArgumentCaptor.forClass(DecisionProperties.class);

        verify(decisionClient).createDecision(options.capture(), isNull(), properties.capture(), isNull());

        assertTrue(options.getValue().getIsOwnAnchor());
        assertEquals(properties.getValue().getDisplayName(), "Release from quarantine");
        assertEquals(properties.getValue().getSummary(), "The asset now meets its contract.");
        assertEquals(properties.getValue().getDisposition(), "approved");
        assertTrue(properties.getValue().getQualifiedName().endsWith("::" + ENGINE_ACTION_GUID));
        assertNotNull(properties.getValue().getStartTime());
        assertEquals(properties.getValue().getAdditionalProperties(),
                     Map.of(DecisionRecorderGovernanceActionConnector.SIGNATURE_RECORD_REFERENCE_PROPERTY, "QMS-1234/sig/77",
                            "contractName", "Simulation KPIs",
                            "contractResult", "contract-passed"));

        ArgumentCaptor<OutcomeProperties> outcome = ArgumentCaptor.forClass(OutcomeProperties.class);

        verify(decisionClient).linkDecisionOutcome(eq(DECISION_GUID), eq(ASSET_GUID), any(), outcome.capture());
        verify(decisionClient).linkDecisionOutcome(any(), any(), any(), any());
        assertEquals(outcome.getValue().getDisposition(), "approved");

        ArgumentCaptor<AssessmentProperties> assessment = ArgumentCaptor.forClass(AssessmentProperties.class);

        verify(decisionClient).linkAssessment(eq(CONTRACT_GUID), eq(DECISION_GUID), any(), assessment.capture());
        verify(decisionClient).linkAssessment(eq(TO_DO_GUID), eq(DECISION_GUID), any(), any());
        verify(decisionClient, never()).linkAssessment(eq(STEWARD_GUID), any(), any(), any());
        verify(decisionClient, never()).linkAssessment(eq(SPONSOR_GUID), any(), any(), any());
        verify(decisionClient, never()).linkAssessment(eq(ASSET_GUID), any(), any(), any());

        assertEquals(assessment.getValue().getAssessor(), STEWARD_GUID);
        assertEquals(assessment.getValue().getAssessorTypeName(), OpenMetadataType.PERSON.typeName);
        assertEquals(assessment.getValue().getAssessorPropertyName(), OpenMetadataProperty.GUID.name);

        ArgumentCaptor<List<NewActionTarget>> newActionTargets = ArgumentCaptor.captor();

        verify(governanceContext).recordCompletionStatus(eq(DecisionRecorderGuard.DECISION_RECORDED.getCompletionStatus()),
                                                         eq(List.of(DecisionRecorderGuard.DECISION_RECORDED.getName())),
                                                         isNull(),
                                                         newActionTargets.capture(),
                                                         nullable(AuditLogMessageDefinition.class));

        assertEquals(newActionTargets.getValue().size(), 1);
        assertEquals(newActionTargets.getValue().get(0).getActionTargetGUID(), DECISION_GUID);
        assertEquals(newActionTargets.getValue().get(0).getActionTargetName(), DecisionRecorderGovernanceActionProvider.DECISION_ACTION_TARGET_NAME);
    }


    /**
     * The disposition and the names of the action targets that the decision is about can be changed.  With no
     * steward the assessments have no assessor, and with nothing to record the decision has no additional properties.
     *
     * @throws Exception not expected
     */
    @Test public void testConfiguredOutcomeNames() throws Exception
    {
        configurationProperties.put(DecisionRecorderRequestParameter.OUTCOME_ACTION_TARGET_NAMES.getName(), "contract");
        configurationProperties.put(DecisionRecorderRequestParameter.DECISION_DISPOSITION.getName(), "rejected");

        when(governanceContext.getRequestParameters()).thenReturn(Map.of(DecisionRecorderRequestParameter.DECISION_TITLE.getName(), " "));
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(ActionTarget.NEW_ASSET.getName(), ASSET_GUID, null),
                                                                             this.actionTarget("contract", CONTRACT_GUID, null)));

        this.runService();

        ArgumentCaptor<DecisionProperties> properties = ArgumentCaptor.forClass(DecisionProperties.class);

        verify(decisionClient).createDecision(any(), isNull(), properties.capture(), isNull());

        assertEquals(properties.getValue().getDisposition(), "rejected");
        assertNotNull(properties.getValue().getDisplayName());
        assertNull(properties.getValue().getAdditionalProperties());

        ArgumentCaptor<AssessmentProperties> assessment = ArgumentCaptor.forClass(AssessmentProperties.class);

        verify(decisionClient).linkDecisionOutcome(eq(DECISION_GUID), eq(CONTRACT_GUID), any(), any());
        verify(decisionClient).linkAssessment(eq(ASSET_GUID), eq(DECISION_GUID), any(), assessment.capture());

        assertNull(assessment.getValue().getAssessor());
    }


    /**
     * No decision is recorded when there is nothing for it to be about.
     *
     * @throws Exception not expected
     */
    @Test public void testNothingToDecideAbout() throws Exception
    {
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget("contract", CONTRACT_GUID, null),
                                                                             this.actionTarget(ActionTarget.STEWARD.getName(), STEWARD_GUID, null)));

        this.runService();

        verify(decisionClient, never()).createDecision(any(), any(), any(), any());
        verify(governanceContext).recordCompletionStatus(eq(DecisionRecorderGuard.NO_TARGETS.getCompletionStatus()),
                                                         eq(List.of(DecisionRecorderGuard.NO_TARGETS.getName())),
                                                         isNull(),
                                                         isNull(),
                                                         eq(DecisionRecorderGuard.NO_TARGETS.getDescription()));
    }


    /**
     * Run the service with the test's configuration properties.
     *
     * @throws Exception not expected
     */
    private void runService() throws Exception
    {
        Connection connection = new Connection();
        connection.setConfigurationProperties(configurationProperties);

        DecisionRecorderGovernanceActionConnector connector = new DecisionRecorderGovernanceActionConnector();

        connector.initialize("test-instance", connection);
        connector.setGovernanceContext(governanceContext);
        connector.start();
    }


    /**
     * Return an action target.
     *
     * @param name name of the action target
     * @param guid unique identifier of the element
     * @param typeName type of the element, or null for an action target without its element
     * @return action target
     */
    private ActionTargetElement actionTarget(String name,
                                             String guid,
                                             String typeName)
    {
        ActionTargetElement actionTarget = new ActionTargetElement();

        actionTarget.setActionTargetName(name);
        actionTarget.setActionTargetGUID(guid);

        if (typeName != null)
        {
            ElementType elementType = new ElementType();
            elementType.setTypeName(typeName);

            OpenMetadataElement element = new OpenMetadataElement();
            element.setElementGUID(guid);
            element.setType(elementType);

            actionTarget.setTargetElement(element);
        }

        return actionTarget;
    }
}
