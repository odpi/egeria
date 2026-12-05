/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.AdoptDirectoryLayoutActionTarget;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.AdoptDirectoryLayoutGuard;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.AdoptDirectoryLayoutRequestParameter;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionContext;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.GovernanceDefinitionClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.SchemaAttributeClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.SchemaTypeClient;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementVersions;
import org.odpi.openmetadata.frameworks.openmetadata.properties.NewActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.LayoutStandardRuleProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.PathSegmentAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompletionStatus;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * AdoptDirectoryLayoutTest runs the Adopt Directory Layout governance action service over a mocked governance
 * context.  It checks which layout is adopted, how it is attached to the directory, and the guards produced.
 */
public class AdoptDirectoryLayoutTest
{
    private static final String FOLDER_GUID      = "folder-guid";
    private static final String FOLDER_NAME      = "FileFolder::/data/vendor-archive";
    private static final String SCHEMA_TYPE_GUID = "schema-type-guid";
    private static final String RULE_GUID        = "rule-guid";

    private static final String PROPOSED_TEMPLATE = "run_{n:\\d+}/ [multiple]\nrun_{n:\\d+}/report.pdf\n";

    private final PropertyHelper propertyHelper = new PropertyHelper();

    private final Map<String, List<RelatedMetadataElement>> relatedElements = new HashMap<>();
    private final Map<String, String>                       requestParameters = new HashMap<>();

    private GovernanceActionContext    governanceContext;
    private OpenMetadataStore          openMetadataStore;
    private SchemaTypeClient           schemaTypeClient;
    private SchemaAttributeClient      schemaAttributeClient;
    private GovernanceDefinitionClient ruleClient;


    /**
     * Default constructor
     */
    public AdoptDirectoryLayoutTest()
    {
    }


    /**
     * A mocked governance context whose metadata store returns the related elements set up by each test.
     *
     * @throws Exception not expected
     */
    @BeforeMethod public void setUpContext() throws Exception
    {
        relatedElements.clear();
        requestParameters.clear();

        governanceContext     = mock(GovernanceActionContext.class);
        openMetadataStore     = mock(OpenMetadataStore.class);
        schemaTypeClient      = mock(SchemaTypeClient.class);
        ruleClient            = mock(GovernanceDefinitionClient.class);
        schemaAttributeClient = mock(SchemaAttributeClient.class,
                                     invocation -> String.class.equals(invocation.getMethod().getReturnType()) ? "segment-guid" : Mockito.RETURNS_DEFAULTS.answer(invocation));

        when(governanceContext.getOpenMetadataStore()).thenReturn(openMetadataStore);
        when(governanceContext.getRequestParameters()).thenReturn(requestParameters);
        when(governanceContext.getSchemaTypeClient(OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName)).thenReturn(schemaTypeClient);
        when(governanceContext.getSchemaAttributeClient(OpenMetadataType.PATH_SEGMENT_ATTRIBUTE.typeName)).thenReturn(schemaAttributeClient);
        when(governanceContext.getGovernanceDefinitionClient(OpenMetadataType.LAYOUT_STANDARD_RULE.typeName)).thenReturn(ruleClient);

        when(schemaTypeClient.createSchemaType(any(), any(), any(), any())).thenReturn(SCHEMA_TYPE_GUID);
        when(ruleClient.createGovernanceDefinition(any(), any(), any(), any())).thenReturn(RULE_GUID);

        when(openMetadataStore.getRelatedMetadataElements(anyString(), anyInt(), anyString(), anyInt(), anyInt())).thenAnswer(invocation ->
        {
            List<RelatedMetadataElement> related = relatedElements.get(invocation.getArgument(0) + ":" + invocation.getArgument(1) + ":" + invocation.getArgument(2));

            if ((related == null) || ((int) invocation.getArgument(3) > 0))
            {
                return null;
            }

            RelatedMetadataElementList list = new RelatedMetadataElementList();

            list.setElementList(related);

            return list;
        });
    }


    /**
     * The most recent proposal for the directory is attached to it with the Schema relationship.
     *
     * @throws Exception not expected
     */
    @Test public void testAdoptLatestProposalForFolder() throws Exception
    {
        this.addProposal("old-proposal", "old_{n}/\n", 40, new Date(1000));
        this.addProposal("new-proposal", PROPOSED_TEMPLATE, 75, new Date(2000));
        this.addConformanceAnnotation("conformance");

        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(this.folder())));

        this.runService();

        ArgumentCaptor<NewElementOptions> options = ArgumentCaptor.forClass(NewElementOptions.class);

        verify(schemaTypeClient).createSchemaType(options.capture(), any(), any(), any());

        assertEquals(options.getValue().getParentGUID(), FOLDER_GUID);
        assertEquals(options.getValue().getAnchorGUID(), FOLDER_GUID);
        assertEquals(options.getValue().getParentRelationshipTypeName(), OpenMetadataType.SCHEMA_RELATIONSHIP.typeName);
        assertTrue(options.getValue().getParentAtEnd1());

        assertEquals(this.namePatterns(), List.of("run_{n:\\d+}", "report.pdf"));

        verify(ruleClient, never()).createGovernanceDefinition(any(), any(), any(), any());

        List<NewActionTarget> newActionTargets = this.verifyCompletion(AdoptDirectoryLayoutGuard.LAYOUT_ADOPTED);

        assertEquals(newActionTargets.size(), 1);
        assertEquals(newActionTargets.get(0).getActionTargetName(), AdoptDirectoryLayoutActionTarget.DIRECTORY_LAYOUT.getName());
        assertEquals(newActionTargets.get(0).getActionTargetGUID(), SCHEMA_TYPE_GUID);
    }


    /**
     * With an enforcement mode, the layout stands alone, a rule is created for it and the directory is
     * governed by the rule.
     *
     * @throws Exception not expected
     */
    @Test public void testAdoptWithRule() throws Exception
    {
        this.addProposal("proposal", PROPOSED_TEMPLATE, 75, new Date(2000));

        requestParameters.put(AdoptDirectoryLayoutRequestParameter.ENFORCEMENT_MODE.getName(), " Enforced ");

        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(this.folder())));

        this.runService();

        ArgumentCaptor<NewElementOptions> options = ArgumentCaptor.forClass(NewElementOptions.class);

        verify(schemaTypeClient).createSchemaType(options.capture(), any(), any(), any());

        assertNull(options.getValue().getParentGUID());
        assertTrue(options.getValue().getIsOwnAnchor());

        ArgumentCaptor<LayoutStandardRuleProperties> rule = ArgumentCaptor.forClass(LayoutStandardRuleProperties.class);

        verify(ruleClient).createGovernanceDefinition(any(), any(), rule.capture(), any());

        assertEquals(rule.getValue().getEnforcementMode(), "enforced");
        assertEquals(rule.getValue().getQualifiedName(), OpenMetadataType.LAYOUT_STANDARD_RULE.typeName + "::" + FOLDER_NAME);

        verify(openMetadataStore).createRelatedElementsInStore(eq(OpenMetadataType.IMPLEMENTED_BY_RELATIONSHIP.typeName),
                                                               eq(RULE_GUID),
                                                               eq(SCHEMA_TYPE_GUID),
                                                               isNull(),
                                                               isNull(),
                                                               (ElementProperties) isNull());
        verify(ruleClient).addGovernanceDefinitionToElement(eq(FOLDER_GUID), eq(RULE_GUID), any(), any());

        List<NewActionTarget> newActionTargets = this.verifyCompletion(AdoptDirectoryLayoutGuard.LAYOUT_ADOPTED);

        assertEquals(newActionTargets.size(), 2);
        assertEquals(newActionTargets.get(1).getActionTargetName(), AdoptDirectoryLayoutActionTarget.LAYOUT_STANDARD_RULE.getName());
        assertEquals(newActionTargets.get(1).getActionTargetGUID(), RULE_GUID);
    }


    /**
     * The action target may be the annotation that holds the proposal.  The directory is the element that
     * the annotation describes.
     *
     * @throws Exception not expected
     */
    @Test public void testAdoptFromAnnotation() throws Exception
    {
        OpenMetadataElement proposal = this.addProposal("proposal", PROPOSED_TEMPLATE, 75, new Date(2000));

        relatedElements.put("proposal:2:" + OpenMetadataType.ASSOCIATED_ANNOTATION_RELATIONSHIP.typeName, List.of(this.related(this.folder())));

        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(proposal)));

        this.runService();

        ArgumentCaptor<NewElementOptions> options = ArgumentCaptor.forClass(NewElementOptions.class);

        verify(schemaTypeClient).createSchemaType(options.capture(), any(), any(), any());

        assertEquals(options.getValue().getParentGUID(), FOLDER_GUID);

        this.verifyCompletion(AdoptDirectoryLayoutGuard.LAYOUT_ADOPTED);
    }


    /**
     * A layout supplied in the request parameters is adopted in place of the proposal, whatever the
     * homogeneity of the proposal.
     *
     * @throws Exception not expected
     */
    @Test public void testAdoptSuppliedTemplate() throws Exception
    {
        this.addProposal("proposal", PROPOSED_TEMPLATE, 20, new Date(2000));

        requestParameters.put(AdoptDirectoryLayoutRequestParameter.LAYOUT_TEMPLATE.getName(), "batch_{id}/ [multiple]\nbatch_{id}/summary.csv\nREADME.md [optional]\n");
        requestParameters.put(AdoptDirectoryLayoutRequestParameter.MINIMUM_HOMOGENEITY.getName(), "90");

        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(this.folder())));

        this.runService();

        assertEquals(this.namePatterns(), List.of("batch_{id}", "summary.csv", "README.md"));

        this.verifyCompletion(AdoptDirectoryLayoutGuard.LAYOUT_ADOPTED);
    }


    /**
     * A proposal that too few of the sibling directories share is not adopted.
     *
     * @throws Exception not expected
     */
    @Test public void testHomogeneityTooLow() throws Exception
    {
        this.addProposal("proposal", PROPOSED_TEMPLATE, 75, new Date(2000));

        requestParameters.put(AdoptDirectoryLayoutRequestParameter.MINIMUM_HOMOGENEITY.getName(), "80");

        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(this.folder())));

        this.runService();

        this.verifyNothingCreated();
        this.verifyCompletion(AdoptDirectoryLayoutGuard.HOMOGENEITY_TOO_LOW);
    }


    /**
     * A directory with no proposal - only a conformance annotation - has nothing to adopt.
     *
     * @throws Exception not expected
     */
    @Test public void testNoProposal() throws Exception
    {
        this.addConformanceAnnotation("conformance");

        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(this.folder())));

        this.runService();

        this.verifyNothingCreated();
        this.verifyCompletion(AdoptDirectoryLayoutGuard.NO_PROPOSED_LAYOUT);
    }


    /**
     * A directory that already has a layout standard is left alone.
     *
     * @throws Exception not expected
     */
    @Test public void testLayoutAlreadyDefined() throws Exception
    {
        this.addProposal("proposal", PROPOSED_TEMPLATE, 75, new Date(2000));

        relatedElements.put(FOLDER_GUID + ":1:" + OpenMetadataType.SCHEMA_RELATIONSHIP.typeName,
                            List.of(this.related(this.element("existing-layout", OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName, "DirectorySchemaType::existing"))));

        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(this.folder())));

        this.runService();

        this.verifyNothingCreated();
        this.verifyCompletion(AdoptDirectoryLayoutGuard.LAYOUT_ALREADY_DEFINED);
    }


    /**
     * Request parameters that cannot be used are reported before anything is changed.
     *
     * @throws Exception not expected
     */
    @Test public void testInvalidRequestParameters() throws Exception
    {
        this.addProposal("proposal", PROPOSED_TEMPLATE, 75, new Date(2000));

        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(this.folder())));

        requestParameters.put(AdoptDirectoryLayoutRequestParameter.ENFORCEMENT_MODE.getName(), "strict");
        this.runService();

        requestParameters.clear();
        requestParameters.put(AdoptDirectoryLayoutRequestParameter.MINIMUM_HOMOGENEITY.getName(), "most");
        this.runService();

        requestParameters.clear();
        requestParameters.put(AdoptDirectoryLayoutRequestParameter.LAYOUT_TEMPLATE.getName(), "run_{n/\n");
        this.runService();

        requestParameters.clear();
        requestParameters.put(AdoptDirectoryLayoutRequestParameter.LAYOUT_TEMPLATE.getName(), "# nothing here\n");
        this.runService();

        this.verifyNothingCreated();

        verify(governanceContext, times(4)).recordCompletionStatus(eq(CompletionStatus.INVALID),
                                                                   eq(List.of(AdoptDirectoryLayoutGuard.INVALID_REQUEST_PARAMETER.getName())),
                                                                   isNull(),
                                                                   isNull(),
                                                                   anyString());
    }


    /**
     * Elements that are not directories or proposals, and requests with no action targets, are reported.
     *
     * @throws Exception not expected
     */
    @Test public void testInvalidTargets() throws Exception
    {
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(this.element("file-guid", OpenMetadataType.DATA_FILE.typeName, "DataFile::x"))));

        this.runService();

        this.verifyNothingCreated();
        this.verifyCompletion(AdoptDirectoryLayoutGuard.INVALID_ACTION_TARGET_TYPE);

        when(governanceContext.getActionTargetElements()).thenReturn(null);

        this.runService();

        this.verifyCompletion(AdoptDirectoryLayoutGuard.NO_TARGETS);
    }


    /**
     * The provider describes the service to the content pack.
     */
    @Test public void testProvider()
    {
        AdoptDirectoryLayoutGovernanceActionProvider provider = new AdoptDirectoryLayoutGovernanceActionProvider();

        assertEquals(provider.getConnectorClassName(), AdoptDirectoryLayoutGovernanceActionConnector.class.getName());
        assertEquals(provider.getSupportedRequestParameters().size(), AdoptDirectoryLayoutRequestParameter.values().length);
        assertEquals(provider.getProducedGuards().size(), AdoptDirectoryLayoutGuard.values().length);
        assertEquals(provider.getSupportedActionTargetTypes().size(), 2);
        assertEquals(provider.getProducedActionTargetTypes().size(), 2);
        assertFalse(AdoptDirectoryLayoutGuard.LAYOUT_ADOPTED.toString().isEmpty());
        assertFalse(AdoptDirectoryLayoutRequestParameter.LAYOUT_TEMPLATE.toString().isEmpty());
        assertFalse(AdoptDirectoryLayoutActionTarget.DIRECTORY.toString().isEmpty());
    }


    /**
     * Run the service.
     *
     * @throws Exception not expected
     */
    private void runService() throws Exception
    {
        AdoptDirectoryLayoutGovernanceActionConnector connector = new AdoptDirectoryLayoutGovernanceActionConnector();

        connector.initialize("test-instance", new Connection());
        connector.setGovernanceContext(governanceContext);
        connector.start();
    }


    /**
     * Check the guard that the service recorded and return the action targets it produced.
     *
     * @param guard expected guard
     * @return new action targets (null if there are none)
     * @throws Exception not expected
     */
    @SuppressWarnings("unchecked")
    private List<NewActionTarget> verifyCompletion(AdoptDirectoryLayoutGuard guard) throws Exception
    {
        ArgumentCaptor<List<NewActionTarget>> newActionTargets = ArgumentCaptor.forClass(List.class);

        verify(governanceContext).recordCompletionStatus(eq(guard.getCompletionStatus()),
                                                         eq(List.of(guard.getName())),
                                                         isNull(),
                                                         newActionTargets.capture(),
                                                         anyString());

        return newActionTargets.getValue();
    }


    /**
     * Check that the service did not store a layout or a rule.
     *
     * @throws Exception not expected
     */
    private void verifyNothingCreated() throws Exception
    {
        verify(schemaTypeClient, never()).createSchemaType(any(), any(), any(), any());
        verify(schemaAttributeClient, never()).createSchemaAttribute(any(), any(), any(), any());
        verify(ruleClient, never()).createGovernanceDefinition(any(), any(), any(), any());
    }


    /**
     * Return the name patterns of the path segments that were stored, in the order they were stored.
     *
     * @return list of name patterns
     * @throws Exception not expected
     */
    private List<String> namePatterns() throws Exception
    {
        ArgumentCaptor<PathSegmentAttributeProperties> segments = ArgumentCaptor.forClass(PathSegmentAttributeProperties.class);

        verify(schemaAttributeClient, Mockito.atLeastOnce()).createSchemaAttribute(any(), any(), segments.capture(), any());

        List<String> namePatterns = new ArrayList<>();

        for (PathSegmentAttributeProperties segment : segments.getAllValues())
        {
            namePatterns.add(segment.getNamePattern());
        }

        return namePatterns;
    }


    /**
     * Return the directory.
     *
     * @return element
     */
    private OpenMetadataElement folder()
    {
        return this.element(FOLDER_GUID, OpenMetadataType.FILE_FOLDER.typeName, FOLDER_NAME);
    }


    /**
     * Attach a proposed layout to the directory.
     *
     * @param guid unique identifier of the annotation
     * @param proposedTemplate the proposal
     * @param homogeneity its homogeneity
     * @param updateTime when it was last changed
     * @return the annotation
     */
    private OpenMetadataElement addProposal(String guid,
                                            String proposedTemplate,
                                            int    homogeneity,
                                            Date   updateTime)
    {
        OpenMetadataElement annotation = this.element(guid, OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName, "Annotation::" + guid);

        ElementProperties properties = propertyHelper.addStringProperty(annotation.getElementProperties(), OpenMetadataProperty.PROPOSED_TEMPLATE.name, proposedTemplate);

        annotation.setElementProperties(propertyHelper.addIntProperty(properties, OpenMetadataProperty.HOMOGENEITY.name, homogeneity));

        ElementVersions versions = new ElementVersions();

        versions.setUpdateTime(updateTime);
        annotation.setVersions(versions);

        this.addAnnotation(annotation);

        return annotation;
    }


    /**
     * Attach a conformance annotation - which has no proposal in it - to the directory.
     *
     * @param guid unique identifier of the annotation
     */
    private void addConformanceAnnotation(String guid)
    {
        OpenMetadataElement annotation = this.element(guid, OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName, "Annotation::" + guid);

        annotation.setElementProperties(propertyHelper.addIntProperty(annotation.getElementProperties(), OpenMetadataProperty.CONFORMANCE_SCORE.name, 84));

        this.addAnnotation(annotation);
    }


    /**
     * Link an annotation to the directory.
     *
     * @param annotation annotation
     */
    private void addAnnotation(OpenMetadataElement annotation)
    {
        relatedElements.computeIfAbsent(FOLDER_GUID + ":1:" + OpenMetadataType.ASSOCIATED_ANNOTATION_RELATIONSHIP.typeName, key -> new ArrayList<>())
                       .add(this.related(annotation));
    }


    /**
     * Build an element.
     *
     * @param guid unique identifier
     * @param typeName type name
     * @param qualifiedName unique name
     * @return element
     */
    private OpenMetadataElement element(String guid,
                                        String typeName,
                                        String qualifiedName)
    {
        ElementType elementType = new ElementType();

        elementType.setTypeName(typeName);

        OpenMetadataElement element = new OpenMetadataElement();

        element.setElementGUID(guid);
        element.setType(elementType);
        element.setElementProperties(propertyHelper.addStringProperty(null, OpenMetadataProperty.QUALIFIED_NAME.name, qualifiedName));

        return element;
    }


    /**
     * Wrap an element as the far end of a relationship.
     *
     * @param element element
     * @return related element
     */
    private RelatedMetadataElement related(OpenMetadataElement element)
    {
        RelatedMetadataElement relatedElement = new RelatedMetadataElement();

        relatedElement.setElement(element);

        return relatedElement;
    }


    /**
     * Wrap an element as an action target.
     *
     * @param element element
     * @return action target
     */
    private ActionTargetElement actionTarget(OpenMetadataElement element)
    {
        ActionTargetElement actionTarget = new ActionTargetElement();

        actionTarget.setActionTargetName("target");
        actionTarget.setActionTargetGUID(element.getElementGUID());
        actionTarget.setTargetElement(element);

        return actionTarget;
    }
}
