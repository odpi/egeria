/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.governanceactions.remediation;

import org.mockito.ArgumentCaptor;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionContext;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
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

/**
 * ZonePublisherGovernanceActionConnectorTest runs the Zone Publisher Governance Action Service over a mocked
 * governance context and checks the zones it sets, the zones it remembers and the guards it produces.
 */
public class ZonePublisherGovernanceActionConnectorTest
{
    private static final String ASSET_GUID      = "asset-guid";
    private static final String PUBLISH_ZONES   = ZonePublisherRequestParameter.PUBLISH_ZONES.getName();
    private static final String PREVIOUS_ZONES  = ZonePublisherRequestParameter.PREVIOUS_ZONES.getName();

    private final PropertyHelper propertyHelper = new PropertyHelper();

    private GovernanceActionContext governanceContext;
    private OpenMetadataStore       openMetadataStore;
    private Map<String, Object>     configurationProperties;


    /**
     * A mocked governance context with no request parameters or action targets.
     *
     * @throws Exception not expected
     */
    @BeforeMethod public void setUpContext() throws Exception
    {
        governanceContext = mock(GovernanceActionContext.class);
        openMetadataStore = mock(OpenMetadataStore.class);

        when(governanceContext.getOpenMetadataStore()).thenReturn(openMetadataStore);

        configurationProperties = new HashMap<>();
    }


    /**
     * The zones are set on the newAsset action target, and the zones that it was in are passed on.
     *
     * @throws Exception not expected
     */
    @Test public void testZonesSetAndPreviousZonesReturned() throws Exception
    {
        when(governanceContext.getRequestParameters()).thenReturn(Map.of(PUBLISH_ZONES, "quarantine"));
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(ActionTarget.NEW_ASSET.getName(), ASSET_GUID, List.of("data-lake", "research")),
                                                                             this.actionTarget("contract", "contract-guid", List.of("contracts"))));

        this.runService();

        ArgumentCaptor<NewElementProperties> properties = ArgumentCaptor.forClass(NewElementProperties.class);

        verify(openMetadataStore).classifyMetadataElementInStore(eq(ASSET_GUID), eq(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName), any(), properties.capture());
        verify(openMetadataStore, never()).classifyMetadataElementInStore(eq("contract-guid"), any(), any(), any(NewElementProperties.class));

        assertEquals(propertyHelper.getStringArrayProperty("test", OpenMetadataProperty.ZONE_MEMBERSHIP.name, properties.getValue(), "test"), List.of("quarantine"));

        this.verifyCompletion(ZonePublisherGuard.ZONE_ASSIGNED, Map.of(PREVIOUS_ZONES, "data-lake,research"));
    }


    /**
     * When the element was in no zones there is nothing to pass on.
     *
     * @throws Exception not expected
     */
    @Test public void testNoPreviousZones() throws Exception
    {
        configurationProperties.put(PUBLISH_ZONES, "quarantine, held");

        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(ActionTarget.ANY_ELEMENT.getName(), ASSET_GUID, null)));

        this.runService();

        ArgumentCaptor<NewElementProperties> properties = ArgumentCaptor.forClass(NewElementProperties.class);

        verify(openMetadataStore).classifyMetadataElementInStore(eq(ASSET_GUID), any(), any(), properties.capture());

        assertEquals(propertyHelper.getStringArrayProperty("test", OpenMetadataProperty.ZONE_MEMBERSHIP.name, properties.getValue(), "test"), List.of("quarantine", "held"));

        this.verifyCompletion(ZonePublisherGuard.ZONE_ASSIGNED, null);
    }


    /**
     * When the element was in no zones, but an earlier step passed on a list of previous zones, that list is
     * replaced with an empty one so that it is not used again.
     *
     * @throws Exception not expected
     */
    @Test public void testStalePreviousZonesReplaced() throws Exception
    {
        when(governanceContext.getRequestParameters()).thenReturn(Map.of(PUBLISH_ZONES, "quarantine", PREVIOUS_ZONES, "old-zone"));
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(ActionTarget.NEW_ASSET.getName(), ASSET_GUID, null)));

        this.runService();

        this.verifyCompletion(ZonePublisherGuard.ZONE_ASSIGNED, Map.of(PREVIOUS_ZONES, ""));
    }


    /**
     * With no zones to publish, the zones of an asset are removed - and remembered.
     *
     * @throws Exception not expected
     */
    @Test public void testZonesRemoved() throws Exception
    {
        when(governanceContext.getActionTargetElements()).thenReturn(List.of(this.actionTarget(ActionTarget.NEW_ASSET.getName(), ASSET_GUID, List.of("quarantine"))));

        this.runService();

        verify(openMetadataStore).declassifyMetadataElementInStore(eq(ASSET_GUID), eq(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName), any());
        verify(openMetadataStore, never()).classifyMetadataElementInStore(any(), any(), any(), any(NewElementProperties.class));

        this.verifyCompletion(ZonePublisherGuard.NO_ZONES_DETECTED, Map.of(PREVIOUS_ZONES, "quarantine"));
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

        ZonePublisherGovernanceActionConnector connector = new ZonePublisherGovernanceActionConnector();

        connector.initialize("test-instance", connection);
        connector.setGovernanceContext(governanceContext);
        connector.start();
    }


    /**
     * Check the guard and the request parameters that the service completed with.
     *
     * @param guard expected guard
     * @param newRequestParameters expected request parameters
     * @throws Exception not expected
     */
    private void verifyCompletion(ZonePublisherGuard  guard,
                                  Map<String, String> newRequestParameters) throws Exception
    {
        verify(governanceContext).recordCompletionStatus(eq(guard.getCompletionStatus()),
                                                         eq(List.of(guard.getName())),
                                                         (newRequestParameters == null) ? isNull() : eq(newRequestParameters),
                                                         isNull(),
                                                         nullable(AuditLogMessageDefinition.class));
    }


    /**
     * Return an action target that is an asset.
     *
     * @param name name of the action target
     * @param guid unique identifier of the element
     * @param zones the zones that the element is in, or null for none
     * @return action target
     */
    private ActionTargetElement actionTarget(String       name,
                                             String       guid,
                                             List<String> zones)
    {
        ElementType elementType = new ElementType();
        elementType.setTypeName(OpenMetadataType.DATA_ASSET.typeName);
        elementType.setSuperTypeNames(List.of(OpenMetadataType.ASSET.typeName, OpenMetadataType.REFERENCEABLE.typeName, OpenMetadataType.OPEN_METADATA_ROOT.typeName));

        OpenMetadataElement element = new OpenMetadataElement();
        element.setElementGUID(guid);
        element.setType(elementType);

        if (zones != null)
        {
            AttachedClassification zoneMembership = new AttachedClassification();

            zoneMembership.setClassificationName(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName);
            zoneMembership.setClassificationProperties(propertyHelper.addStringArrayProperty(null, OpenMetadataProperty.ZONE_MEMBERSHIP.name, zones));

            element.setClassifications(List.of(zoneMembership));
        }

        ActionTargetElement actionTarget = new ActionTargetElement();

        actionTarget.setActionTargetName(name);
        actionTarget.setActionTargetGUID(guid);
        actionTarget.setTargetElement(element);

        return actionTarget;
    }
}
