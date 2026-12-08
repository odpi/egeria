/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.connectorcontext;

import org.mockito.ArgumentCaptor;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.GetOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.TemplateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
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
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;

/**
 * Checks the rules that DefaultZoneOpenMetadataClient follows when it adds a connector's default zones to the
 * elements that the connector creates: both anchors and the elements anchored to them get the zones, and zones
 * that the caller set are kept.
 */
public class DefaultZoneOpenMetadataClientTest
{
    private static final String USER_ID       = "testUser";
    private static final String TYPE_NAME     = "Asset";
    private static final String TEMPLATE_GUID = "template-guid";
    private static final String ANCHOR_GUID   = "anchor-guid";

    private final PropertyHelper propertyHelper = new PropertyHelper();

    private OpenMetadataClient delegate;


    /**
     * A fresh mock store for each test.
     *
     * @throws Exception mock set up
     */
    @BeforeMethod
    public void setUp() throws Exception
    {
        delegate = mock(OpenMetadataClient.class);

        when(delegate.createMetadataElementInStore(anyString(), anyString(), any(), any(), any(), any())).thenReturn("new-guid");
        when(delegate.createMetadataElementFromTemplate(anyString(), anyString(), any(), anyString(), any(), any(), any(), any())).thenReturn("new-guid");
    }


    /**
     * Create an element through the wrapper and return the classifications that reached the store.
     *
     * @param client wrapper
     * @param options create options
     * @param initialClassifications caller's classifications
     * @return classifications sent to the store
     * @throws Exception problem in the call
     */
    @SuppressWarnings("unchecked")
    private Map<String, NewElementProperties> create(DefaultZoneOpenMetadataClient     client,
                                                     NewElementOptions                 options,
                                                     Map<String, NewElementProperties> initialClassifications) throws Exception
    {
        client.createMetadataElementInStore(USER_ID, TYPE_NAME, options, initialClassifications, null, null);

        ArgumentCaptor<Map<String, NewElementProperties>> captor = ArgumentCaptor.forClass(Map.class);

        verify(delegate).createMetadataElementInStore(eq(USER_ID), eq(TYPE_NAME), eq(options), captor.capture(), isNull(), isNull());

        return captor.getValue();
    }


    /**
     * Return the zones in the ZoneMembership classification.
     *
     * @param classifications classifications sent to the store
     * @return zone names or null if there is no ZoneMembership classification
     */
    private List<String> getZones(Map<String, NewElementProperties> classifications)
    {
        if ((classifications == null) || (! classifications.containsKey(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName)))
        {
            return null;
        }

        return propertyHelper.getStringArrayProperty("test",
                                                     OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                     classifications.get(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName),
                                                     "getZones");
    }


    /**
     * Return a classification map holding a ZoneMembership classification with the supplied zones.
     *
     * @param zones zone names
     * @return map
     */
    private Map<String, NewElementProperties> zoneMembership(List<String> zones)
    {
        Map<String, NewElementProperties> classifications = new HashMap<>();

        classifications.put(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                            new NewElementProperties(propertyHelper.addStringArrayProperty(null,
                                                                                           OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                                           zones)));
        return classifications;
    }


    /**
     * Return options for an element anchored to another element.
     *
     * @return options
     */
    private NewElementOptions anchoredOptions()
    {
        NewElementOptions options = new NewElementOptions();

        options.setIsOwnAnchor(false);
        options.setAnchorGUID(ANCHOR_GUID);

        return options;
    }


    @Test
    public void withNoDefaultZonesTheRequestIsUnchanged() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, null);

        Map<String, NewElementProperties> initialClassifications = new HashMap<>();

        assertSame(create(client, new NewElementOptions(), initialClassifications), initialClassifications);
    }


    @Test
    public void anEmptyOrBlankZoneListMeansNoDefaultZones() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, java.util.Arrays.asList("", null, " "));

        assertNull(client.getDefaultZoneMembership());
        assertNull(create(client, new NewElementOptions(), null));
    }


    @Test
    public void anAnchorIsPlacedInTheDefaultZones() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a", "zone-b"));

        assertEquals(getZones(create(client, new NewElementOptions(), null)), List.of("zone-a", "zone-b"));
    }


    @Test
    public void theCallersZonesAreKeptAndTheDefaultZonesAreFoldedIn() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-b", "zone-a"));

        Map<String, NewElementProperties> callersClassifications = zoneMembership(List.of("zone-a", "zone-c"));
        Date                              effectiveFrom          = new Date(1796292930000L);

        callersClassifications.get(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName).setEffectiveFrom(effectiveFrom);

        Map<String, NewElementProperties> sent = create(client, new NewElementOptions(), callersClassifications);

        assertEquals(getZones(sent), List.of("zone-a", "zone-c", "zone-b"));
        assertEquals(sent.get(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName).getEffectiveFrom(), effectiveFrom);

        /*
         * The caller's map is not changed.
         */
        assertEquals(getZones(callersClassifications), List.of("zone-a", "zone-c"));
    }


    @Test
    public void otherClassificationsArePassedOn() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        Map<String, NewElementProperties> callersClassifications = new HashMap<>();
        NewElementProperties              template               = new NewElementProperties();

        callersClassifications.put(OpenMetadataType.TEMPLATE_CLASSIFICATION.typeName, template);

        Map<String, NewElementProperties> sent = create(client, new NewElementOptions(), callersClassifications);

        assertSame(sent.get(OpenMetadataType.TEMPLATE_CLASSIFICATION.typeName), template);
        assertEquals(getZones(sent), List.of("zone-a"));
    }


    @Test
    public void anAnchoredElementIsPlacedInTheDefaultZones() throws Exception
    {
        /*
         * A survey report or annotation, anchored to a widely visible asset, is restricted to the default zones.
         */
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        assertEquals(getZones(create(client, anchoredOptions(), null)), List.of("zone-a"));
    }


    @Test
    public void anAnchoredElementWithExplicitZonesGetsTheDefaultZonesToo() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        assertEquals(getZones(create(client, anchoredOptions(), zoneMembership(List.of("zone-x")))), List.of("zone-x", "zone-a"));
    }


    @Test
    public void anElementAnchoredThroughItsAnchorsClassificationIsPlacedInTheDefaultZones() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        NewElementOptions options = new NewElementOptions();
        options.setIsOwnAnchor(false);

        Map<String, NewElementProperties> classifications = new HashMap<>();
        classifications.put(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName,
                            new NewElementProperties(propertyHelper.addStringProperty(null, OpenMetadataProperty.ANCHOR_GUID.name, ANCHOR_GUID)));

        Map<String, NewElementProperties> sent = create(client, options, classifications);

        assertEquals(getZones(sent), List.of("zone-a"));
        assertSame(sent.get(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName), classifications.get(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName));
    }


    @Test
    public void anUnanchoredElementIsPlacedInTheDefaultZones() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        NewElementOptions options = new NewElementOptions();
        options.setIsOwnAnchor(false);

        assertEquals(getZones(create(client, options, null)), List.of("zone-a"));
    }


    @Test
    public void nullOptionsAreTreatedAsAnAnchor() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        assertEquals(getZones(create(client, null, null)), List.of("zone-a"));
    }


    @Test
    @SuppressWarnings("unchecked")
    public void theConvenienceCreateMethodsGoThroughTheZoneRules() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        client.createMetadataElementInStore(USER_ID, TYPE_NAME, (NewElementProperties) null);

        ArgumentCaptor<Map<String, NewElementProperties>> captor = ArgumentCaptor.forClass(Map.class);

        verify(delegate).createMetadataElementInStore(eq(USER_ID), eq(TYPE_NAME), isNull(), captor.capture(), isNull(), isNull());

        assertEquals(getZones(captor.getValue()), List.of("zone-a"));
    }


    @Test
    @SuppressWarnings("unchecked")
    public void aTemplatedAnchorKeepsTheTemplatesZones() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        AttachedClassification templateZones = new AttachedClassification();
        templateZones.setClassificationName(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName);
        templateZones.setClassificationProperties(propertyHelper.addStringArrayProperty(null,
                                                                                        OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                                        List.of("template-zone")));
        OpenMetadataElement template = new OpenMetadataElement();
        template.setClassifications(List.of(templateZones));

        when(delegate.getMetadataElementByGUID(eq(USER_ID), eq(TEMPLATE_GUID), any(GetOptions.class))).thenReturn(template);

        TemplateOptions templateOptions = new TemplateOptions();

        client.createMetadataElementFromTemplate(USER_ID, TYPE_NAME, templateOptions, TEMPLATE_GUID, null, null, null, null);

        ArgumentCaptor<Map<String, NewElementProperties>> captor = ArgumentCaptor.forClass(Map.class);

        verify(delegate).createMetadataElementFromTemplate(eq(USER_ID), eq(TYPE_NAME), eq(templateOptions), eq(TEMPLATE_GUID), isNull(), captor.capture(), isNull(), isNull());

        assertEquals(getZones(captor.getValue()), List.of("template-zone", "zone-a"));
    }


    @Test
    @SuppressWarnings("unchecked")
    public void aTemplatedAnchoredElementIsPlacedInTheDefaultZones() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        when(delegate.getMetadataElementByGUID(eq(USER_ID), eq(TEMPLATE_GUID), any(GetOptions.class))).thenReturn(new OpenMetadataElement());

        TemplateOptions templateOptions = new TemplateOptions();
        templateOptions.setIsOwnAnchor(false);
        templateOptions.setAnchorGUID(ANCHOR_GUID);

        client.createMetadataElementFromTemplate(USER_ID, TYPE_NAME, templateOptions, TEMPLATE_GUID, null, null, null, null);

        ArgumentCaptor<Map<String, NewElementProperties>> captor = ArgumentCaptor.forClass(Map.class);

        verify(delegate).createMetadataElementFromTemplate(eq(USER_ID), eq(TYPE_NAME), eq(templateOptions), eq(TEMPLATE_GUID), isNull(), captor.capture(), isNull(), isNull());

        assertEquals(getZones(captor.getValue()), List.of("zone-a"));
    }


    @Test
    @SuppressWarnings("unchecked")
    public void templateReplacementZonesReplaceTheTemplatesZones() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        TemplateOptions templateOptions = new TemplateOptions();

        client.createMetadataElementFromTemplate(USER_ID, TYPE_NAME, templateOptions, TEMPLATE_GUID, null, zoneMembership(List.of("zone-x")), null, null);

        verify(delegate, never()).getMetadataElementByGUID(anyString(), anyString(), any());

        ArgumentCaptor<Map<String, NewElementProperties>> captor = ArgumentCaptor.forClass(Map.class);

        verify(delegate).createMetadataElementFromTemplate(eq(USER_ID), eq(TYPE_NAME), eq(templateOptions), eq(TEMPLATE_GUID), isNull(), captor.capture(), isNull(), isNull());

        assertEquals(getZones(captor.getValue()), List.of("zone-x", "zone-a"));
    }


    /**
     * Return an anchor element with the supplied zones.
     *
     * @param ownZones zones of its ZoneMembership classification, or null for none
     * @param anchorsZones zones in its Anchors classification, or null for none
     * @return element
     */
    private OpenMetadataElement anchor(List<String> ownZones, List<String> anchorsZones)
    {
        List<AttachedClassification> classifications = new java.util.ArrayList<>();

        if (ownZones != null)
        {
            AttachedClassification zoneMembership = new AttachedClassification();
            zoneMembership.setClassificationName(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName);
            zoneMembership.setClassificationProperties(propertyHelper.addStringArrayProperty(null, OpenMetadataProperty.ZONE_MEMBERSHIP.name, ownZones));
            classifications.add(zoneMembership);
        }

        AttachedClassification anchors = new AttachedClassification();
        ElementProperties      anchorsProperties = propertyHelper.addStringProperty(null, OpenMetadataProperty.ANCHOR_GUID.name, "its-own-anchor");

        if (anchorsZones != null)
        {
            anchorsProperties = propertyHelper.addStringArrayProperty(anchorsProperties, OpenMetadataProperty.ZONE_MEMBERSHIP.name, anchorsZones);
        }

        anchors.setClassificationName(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName);
        anchors.setClassificationProperties(anchorsProperties);
        classifications.add(anchors);

        OpenMetadataElement element = new OpenMetadataElement();
        element.setClassifications(classifications);

        return element;
    }


    @Test
    @SuppressWarnings("unchecked")
    public void anElementUnderAnAnchorWithTheSameZonesInheritsThem() throws Exception
    {
        /*
         * A cataloguer creating columns under a database it catalogued in the same zones.  The anchor is read
         * once for the burst of creates.
         */
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        when(delegate.getMetadataElementByGUID(eq(USER_ID), eq(ANCHOR_GUID), any(GetOptions.class))).thenReturn(anchor(List.of("zone-a"), List.of("zone-a")));

        Map<String, NewElementProperties> initialClassifications = new HashMap<>();

        client.createMetadataElementInStore(USER_ID, TYPE_NAME, anchoredOptions(), initialClassifications, null, null);
        client.createMetadataElementInStore(USER_ID, TYPE_NAME, anchoredOptions(), initialClassifications, null, null);

        ArgumentCaptor<Map<String, NewElementProperties>> captor = ArgumentCaptor.forClass(Map.class);

        verify(delegate, times(2)).createMetadataElementInStore(eq(USER_ID), eq(TYPE_NAME), any(), captor.capture(), isNull(), isNull());

        for (Map<String, NewElementProperties> sent : captor.getAllValues())
        {
            assertSame(sent, initialClassifications);
        }

        verify(delegate, times(1)).getMetadataElementByGUID(eq(USER_ID), eq(ANCHOR_GUID), any(GetOptions.class));
    }


    @Test
    public void anElementUnderAnAnchorThatInheritsTheSameZonesInheritsThem() throws Exception
    {
        /*
         * A schema under a database that inherits its server's zones; the order of the zones does not matter.
         */
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a", "zone-b"));

        when(delegate.getMetadataElementByGUID(eq(USER_ID), eq(ANCHOR_GUID), any(GetOptions.class))).thenReturn(anchor(null, List.of("zone-b", "zone-a")));

        assertNull(getZones(create(client, anchoredOptions(), null)));
    }


    @Test
    public void anElementUnderAnAnchorWithOtherZonesGetsTheDefaultZones() throws Exception
    {
        /*
         * A survey report under a public asset.  The anchor's own zones govern it, not the zones in its Anchors
         * classification.
         */
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("research"));

        when(delegate.getMetadataElementByGUID(eq(USER_ID), eq(ANCHOR_GUID), any(GetOptions.class))).thenReturn(anchor(List.of("data-lake"), List.of("research")));

        assertEquals(getZones(create(client, anchoredOptions(), null)), List.of("research"));
    }


    @Test
    public void theCallersZonesAreAppliedEvenWhenTheAnchorMatches() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        when(delegate.getMetadataElementByGUID(eq(USER_ID), eq(ANCHOR_GUID), any(GetOptions.class))).thenReturn(anchor(List.of("zone-a"), List.of("zone-a")));

        assertEquals(getZones(create(client, anchoredOptions(), zoneMembership(List.of("zone-a")))), List.of("zone-a"));
        verify(delegate, never()).getMetadataElementByGUID(anyString(), anyString(), any());
    }


    @Test
    public void anAnchorThatCannotBeReadGivesTheDefaultZonesAndIsNotRemembered() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        when(delegate.getMetadataElementByGUID(eq(USER_ID), eq(ANCHOR_GUID), any(GetOptions.class))).thenThrow(UserNotAuthorizedException.class);

        assertEquals(getZones(create(client, anchoredOptions(), null)), List.of("zone-a"));

        assertEquals(client.addDefaultZones(USER_ID, anchoredOptions(), null, null).size(), 1);
        verify(delegate, times(2)).getMetadataElementByGUID(eq(USER_ID), eq(ANCHOR_GUID), any(GetOptions.class));
    }


    @Test
    public void wrappingAWrapperUsesTheClientUnderneath() throws Exception
    {
        DefaultZoneOpenMetadataClient outer = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));
        DefaultZoneOpenMetadataClient inner = new DefaultZoneOpenMetadataClient(outer, List.of("zone-b"));

        assertEquals(getZones(create(inner, new NewElementOptions(), null)), List.of("zone-b"));

        assertSame(DefaultZoneOpenMetadataClient.getDefaultZoneOpenMetadataClient(outer), outer);
        assertNull(DefaultZoneOpenMetadataClient.getDefaultZoneOpenMetadataClient(null));
        assertNull(DefaultZoneOpenMetadataClient.getDefaultZoneOpenMetadataClient(delegate).getDefaultZoneMembership());
    }


    @Test
    public void otherRequestsArePassedStraightThrough() throws Exception
    {
        DefaultZoneOpenMetadataClient client  = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));
        OpenMetadataElement           element = new OpenMetadataElement();
        GetOptions                    options = new GetOptions();

        when(delegate.getMetadataElementByGUID(USER_ID, "some-guid", options)).thenReturn(element);
        when(delegate.getMaxPagingSize()).thenReturn(42);

        assertSame(client.getMetadataElementByGUID(USER_ID, "some-guid", options), element);
        assertEquals(client.getMaxPagingSize(), 42);
        assertFalse(client.getDefaultZoneMembership().isEmpty());
        assertTrue(client.getDefaultZoneMembership().contains("zone-a"));
    }


    /**
     * Create a relationship through the wrapper and return the defaultZoneMembership that reached the store.
     *
     * @param client wrapper
     * @param relationshipTypeName type of relationship
     * @param properties caller's properties
     * @return properties sent to the store
     * @throws Exception problem in the call
     */
    private NewElementProperties relate(DefaultZoneOpenMetadataClient client,
                                        String                        relationshipTypeName,
                                        NewElementProperties          properties) throws Exception
    {
        client.createRelatedElementsInStore(USER_ID, relationshipTypeName, "end1-guid", "end2-guid", null, properties);

        ArgumentCaptor<NewElementProperties> captor = ArgumentCaptor.forClass(NewElementProperties.class);

        verify(delegate).createRelatedElementsInStore(eq(USER_ID), eq(relationshipTypeName), eq("end1-guid"), eq("end2-guid"), isNull(), captor.capture());

        return captor.getValue();
    }


    /**
     * Return the defaultZoneMembership property.
     *
     * @param properties relationship properties
     * @return zone names or null
     */
    private List<String> getDefaultZones(ElementProperties properties)
    {
        return propertyHelper.getStringArrayProperty("test", OpenMetadataProperty.DEFAULT_ZONE_MEMBERSHIP.name, properties, "getDefaultZones");
    }


    @Test
    public void aNewCatalogTargetInheritsTheDefaultZones() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        NewElementProperties properties = new NewElementProperties(propertyHelper.addStringProperty(null,
                                                                                                    OpenMetadataProperty.CATALOG_TARGET_NAME.name,
                                                                                                    "target"));
        Date effectiveFrom = new Date();
        properties.setEffectiveFrom(effectiveFrom);

        NewElementProperties sent = relate(client, OpenMetadataType.CATALOG_TARGET_RELATIONSHIP.typeName, properties);

        assertEquals(getDefaultZones(sent), List.of("zone-a"));
        assertEquals(propertyHelper.getStringProperty("test", OpenMetadataProperty.CATALOG_TARGET_NAME.name, sent, "test"), "target");
        assertEquals(sent.getEffectiveFrom(), effectiveFrom);
        assertNull(getDefaultZones(properties));
    }


    @Test
    public void aCatalogTargetWithNoPropertiesInheritsTheDefaultZones() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        assertEquals(getDefaultZones(relate(client, OpenMetadataType.CATALOG_TARGET_RELATIONSHIP.typeName, null)), List.of("zone-a"));
    }


    @Test
    public void aCatalogTargetKeepsTheCallersDefaultZones() throws Exception
    {
        DefaultZoneOpenMetadataClient client = new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a"));

        NewElementProperties properties = new NewElementProperties(propertyHelper.addStringArrayProperty(null,
                                                                                                         OpenMetadataProperty.DEFAULT_ZONE_MEMBERSHIP.name,
                                                                                                         List.of("zone-b")));

        assertSame(relate(client, OpenMetadataType.CATALOG_TARGET_RELATIONSHIP.typeName, properties), properties);
    }


    @Test
    public void otherRelationshipsAndUnzonedClientsAreUnchanged() throws Exception
    {
        NewElementProperties properties = new NewElementProperties();

        assertSame(relate(new DefaultZoneOpenMetadataClient(delegate, List.of("zone-a")), "AttachedTag", properties), properties);

        delegate = mock(OpenMetadataClient.class);

        assertSame(relate(new DefaultZoneOpenMetadataClient(delegate, null), OpenMetadataType.CATALOG_TARGET_RELATIONSHIP.typeName, properties), properties);
    }
}
