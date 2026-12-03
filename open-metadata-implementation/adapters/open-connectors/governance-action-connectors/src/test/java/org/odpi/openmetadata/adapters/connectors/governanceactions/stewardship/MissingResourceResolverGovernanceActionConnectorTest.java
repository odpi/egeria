/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionContext;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.controls.MissingResourceRequest;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompletionStatus;
import org.odpi.openmetadata.frameworks.openmetadata.search.DeleteOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.ArrayList;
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
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;

/**
 * MissingResourceResolverGovernanceActionConnectorTest runs the Missing Resource Resolver Governance Action
 * Service over a mocked governance context and checks what it records, what it archives and the guards
 * it produces.
 */
public class MissingResourceResolverGovernanceActionConnectorTest
{
    private static final String ANNOTATION_GUID = "annotation-guid";
    private static final String FOLDER_GUID     = "folder-guid";
    private static final String FILE_GUID       = "file-guid";
    private static final String STEWARD         = "peterprofile";

    private final PropertyHelper propertyHelper = new PropertyHelper();

    private GovernanceActionContext governanceContext;
    private OpenMetadataStore       openMetadataStore;
    private DeleteOptions           deleteOptions;
    private Map<String, Object>     configurationProperties;


    /**
     * A mocked governance context where the missing folder holds one file.
     *
     * @throws Exception not expected
     */
    @BeforeMethod public void setUpContext() throws Exception
    {
        governanceContext = mock(GovernanceActionContext.class);
        openMetadataStore = mock(OpenMetadataStore.class);
        deleteOptions     = new DeleteOptions();

        when(governanceContext.getOpenMetadataStore()).thenReturn(openMetadataStore);
        when(governanceContext.getRequesterUserId()).thenReturn(STEWARD);
        when(openMetadataStore.getDeleteOptions(false)).thenReturn(deleteOptions);

        configurationProperties = new HashMap<>();

        this.related(ANNOTATION_GUID, 1, OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName, this.element(FOLDER_GUID, OpenMetadataType.FILE_FOLDER.typeName));
        this.related(FOLDER_GUID, 2, OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName, this.missingResourceRequest(ANNOTATION_GUID, null));
        this.related(FOLDER_GUID, 1, OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName, this.element(FILE_GUID, OpenMetadataType.DATA_FILE.typeName));
    }


    /**
     * Confirming through the annotation records the resolution and archives the element and its contents,
     * contents first.
     *
     * @throws Exception not expected
     */
    @Test public void testConfirmFromAnnotation() throws Exception
    {
        when(governanceContext.getRequestParameters()).thenReturn(Map.of(MissingResourceResolverRequestParameter.RESOLUTION.getName(), MissingResourceRequest.RESOLUTION_CONFIRMED));
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(this.missingResourceRequest(ANNOTATION_GUID, Map.of("pathName", "/data/landing")))));

        this.runService();

        Map<String, String> actionProperties = this.recordedActionProperties();

        assertEquals(actionProperties.get(MissingResourceRequest.RESOLUTION_PROPERTY), MissingResourceRequest.RESOLUTION_CONFIRMED);
        assertEquals(actionProperties.get(MissingResourceRequest.RESOLVED_BY_PROPERTY), STEWARD);
        assertNotNull(actionProperties.get(MissingResourceRequest.RESOLVED_TIME_PROPERTY));
        assertEquals(actionProperties.get("pathName"), "/data/landing", "existing action properties are kept");

        InOrder archiveOrder = inOrder(openMetadataStore);

        archiveOrder.verify(openMetadataStore).archiveMetadataElementInStore(FILE_GUID, deleteOptions);
        archiveOrder.verify(openMetadataStore).archiveMetadataElementInStore(FOLDER_GUID, deleteOptions);

        this.verifyCompletion(CompletionStatus.ACTIONED, MissingResourceResolverGuard.MISSING_RESOURCE_CONFIRMED.getName());
    }


    /**
     * The steward may point the service at the element rather than the annotation.
     *
     * @throws Exception not expected
     */
    @Test public void testConfirmFromElement() throws Exception
    {
        when(governanceContext.getRequestParameters()).thenReturn(Map.of(MissingResourceResolverRequestParameter.RESOLUTION.getName(), "Confirmed"));
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(this.element(FOLDER_GUID, OpenMetadataType.FILE_FOLDER.typeName))));

        this.runService();

        assertEquals(this.recordedActionProperties().get(MissingResourceRequest.RESOLUTION_PROPERTY), MissingResourceRequest.RESOLUTION_CONFIRMED);

        verify(openMetadataStore).archiveMetadataElementInStore(FILE_GUID, deleteOptions);
        verify(openMetadataStore).archiveMetadataElementInStore(FOLDER_GUID, deleteOptions);

        this.verifyCompletion(CompletionStatus.ACTIONED, MissingResourceResolverGuard.MISSING_RESOURCE_CONFIRMED.getName());
    }


    /**
     * Dismissing records the resolution and archives nothing.  The resolution may come from the
     * configuration properties.
     *
     * @throws Exception not expected
     */
    @Test public void testDismiss() throws Exception
    {
        configurationProperties.put(MissingResourceResolverRequestParameter.RESOLUTION.getName(), MissingResourceRequest.RESOLUTION_DISMISSED);
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(this.missingResourceRequest(ANNOTATION_GUID, null))));

        this.runService();

        assertEquals(this.recordedActionProperties().get(MissingResourceRequest.RESOLUTION_PROPERTY), MissingResourceRequest.RESOLUTION_DISMISSED);

        verify(openMetadataStore, never()).archiveMetadataElementInStore(anyString(), any());

        this.verifyCompletion(CompletionStatus.ACTIONED, MissingResourceResolverGuard.MISSING_RESOURCE_DISMISSED.getName());
    }


    /**
     * An element with no Missing Resource request is left alone.
     *
     * @throws Exception not expected
     */
    @Test public void testNoMissingResourceRequest() throws Exception
    {
        when(governanceContext.getRequestParameters()).thenReturn(Map.of(MissingResourceResolverRequestParameter.RESOLUTION.getName(), MissingResourceRequest.RESOLUTION_CONFIRMED));
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(this.element(FILE_GUID, OpenMetadataType.DATA_FILE.typeName))));

        this.runService();

        this.verifyNothingChanged();
        this.verifyCompletion(CompletionStatus.INVALID, MissingResourceResolverGuard.NO_MISSING_RESOURCE_REQUEST.getName());
    }


    /**
     * A request for action that is not about a missing resource is not resolved by this service.
     *
     * @throws Exception not expected
     */
    @Test public void testOtherRequestForAction() throws Exception
    {
        OpenMetadataElement otherRequest = this.missingResourceRequest(ANNOTATION_GUID, null);

        otherRequest.setElementProperties(propertyHelper.addStringProperty(null, OpenMetadataProperty.ANNOTATION_TYPE.name, "Data Contract Breach"));

        when(governanceContext.getRequestParameters()).thenReturn(Map.of(MissingResourceResolverRequestParameter.RESOLUTION.getName(), MissingResourceRequest.RESOLUTION_CONFIRMED));
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(otherRequest)));

        this.runService();

        this.verifyNothingChanged();
        this.verifyCompletion(CompletionStatus.INVALID, MissingResourceResolverGuard.NO_MISSING_RESOURCE_REQUEST.getName());
    }


    /**
     * The resolution must be one of the two recognized values.
     *
     * @throws Exception not expected
     */
    @Test public void testInvalidResolution() throws Exception
    {
        when(governanceContext.getRequestParameters()).thenReturn(Map.of(MissingResourceResolverRequestParameter.RESOLUTION.getName(), "maybe"));
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(this.missingResourceRequest(ANNOTATION_GUID, null))));

        this.runService();

        this.verifyNothingChanged();
        this.verifyCompletion(CompletionStatus.INVALID, MissingResourceResolverGuard.INVALID_REQUEST_PARAMETER.getName());
    }


    /**
     * The service needs an action target.
     *
     * @throws Exception not expected
     */
    @Test public void testNoTargets() throws Exception
    {
        when(governanceContext.getRequestParameters()).thenReturn(Map.of(MissingResourceResolverRequestParameter.RESOLUTION.getName(), MissingResourceRequest.RESOLUTION_CONFIRMED));

        this.runService();

        this.verifyNothingChanged();
        this.verifyCompletion(MissingResourceResolverGuard.NO_TARGETS.getCompletionStatus(), MissingResourceResolverGuard.NO_TARGETS.getName());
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

        MissingResourceResolverGovernanceActionConnector connector = new MissingResourceResolverGovernanceActionConnector();

        connector.initialize("test-instance", connection);
        connector.setGovernanceContext(governanceContext);
        connector.start();
    }


    /**
     * Return the action properties that the service wrote to the annotation.
     *
     * @return action properties
     * @throws Exception not expected
     */
    private Map<String, String> recordedActionProperties() throws Exception
    {
        ArgumentCaptor<ElementProperties> properties = ArgumentCaptor.forClass(ElementProperties.class);

        verify(openMetadataStore).updateMetadataElementInStore(eq(ANNOTATION_GUID), eq(false), properties.capture());

        return propertyHelper.getStringMapFromProperty("test", OpenMetadataProperty.ACTION_PROPERTIES.name, properties.getValue(), "recordedActionProperties");
    }


    /**
     * Check that the service neither recorded a resolution nor archived anything.
     *
     * @throws Exception not expected
     */
    private void verifyNothingChanged() throws Exception
    {
        verify(openMetadataStore, never()).updateMetadataElementInStore(anyString(), anyBoolean(), any());
        verify(openMetadataStore, never()).archiveMetadataElementInStore(anyString(), any());
    }


    /**
     * Check the completion status and guard.
     *
     * @param completionStatus expected status
     * @param guard expected guard
     * @throws Exception not expected
     */
    private void verifyCompletion(CompletionStatus completionStatus,
                                  String           guard) throws Exception
    {
        verify(governanceContext).recordCompletionStatus(eq(completionStatus),
                                                         eq(List.of(guard)),
                                                         isNull(),
                                                         isNull(),
                                                         nullable(AuditLogMessageDefinition.class));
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
     * Return a Missing Resource request for action annotation.
     *
     * @param guid unique identifier
     * @param actionProperties existing action properties
     * @return element
     */
    private OpenMetadataElement missingResourceRequest(String              guid,
                                                       Map<String, String> actionProperties)
    {
        OpenMetadataElement element = this.element(guid, OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName);

        ElementProperties properties = propertyHelper.addStringProperty(null, OpenMetadataProperty.ANNOTATION_TYPE.name, MissingResourceRequest.ANNOTATION_TYPE);

        if (actionProperties != null)
        {
            properties = propertyHelper.addStringMapProperty(properties, OpenMetadataProperty.ACTION_PROPERTIES.name, actionProperties);
        }

        element.setElementProperties(properties);

        return element;
    }


    /**
     * Return an element.
     *
     * @param guid unique identifier
     * @param typeName type
     * @return element
     */
    private OpenMetadataElement element(String guid,
                                        String typeName)
    {
        ElementType elementType = new ElementType();

        elementType.setTypeName(typeName);
        elementType.setSuperTypeNames(List.of(OpenMetadataType.OPEN_METADATA_ROOT.typeName));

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

        actionTarget.setActionTargetName(MissingResourceRequest.ACTION_TARGET_NAME);
        actionTarget.setActionTargetGUID(element.getElementGUID());
        actionTarget.setTargetElement(element);

        return actionTarget;
    }
}
