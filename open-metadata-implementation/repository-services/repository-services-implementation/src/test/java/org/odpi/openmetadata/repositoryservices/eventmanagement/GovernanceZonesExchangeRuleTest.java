/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.repositoryservices.eventmanagement;

import org.odpi.openmetadata.adminservices.configuration.properties.OpenMetadataExchangeRule;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.metadatasecurity.OpenMetadataEventsSecurity;
import org.odpi.openmetadata.repositoryservices.connectors.omrstopic.OMRSTopicConnector;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityProxy;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntitySummary;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.PrimitivePropertyValue;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Relationship;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.odpi.openmetadata.repositoryservices.events.OMRSEventOriginator;
import org.odpi.openmetadata.repositoryservices.events.OMRSInstanceEvent;
import org.odpi.openmetadata.repositoryservices.events.OMRSInstanceEventType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryeventmapper.OMRSRepositoryEventProcessor;
import org.odpi.openmetadata.repositoryservices.localrepository.OMRSLocalRepository;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * Verify the events exchanged with a cohort when the exchange rule is based on governance zones, and that an event changed by
 * the security connector is the one that is used.
 */
public class GovernanceZonesExchangeRuleTest
{
    private OMRSLocalRepository localRepository;


    /**
     * Set up a repository helper that returns the zones from the classifications built by this test.
     */
    @BeforeMethod
    public void setUp()
    {
        OMRSRepositoryHelper repositoryHelper = mock(OMRSRepositoryHelper.class);

        localRepository = mock(OMRSLocalRepository.class);

        when(localRepository.getRepositoryHelper()).thenReturn(repositoryHelper);
        when(repositoryHelper.getStringArrayProperty(any(), eq(OpenMetadataProperty.ZONE_MEMBERSHIP.name), any(), any()))
                .thenAnswer(invocation -> this.getZones(invocation.getArgument(2)));
    }


    /**
     * An element is checked on its own zones if it has any, otherwise on the zones of its anchor.
     */
    @Test
    public void testExcludedZones()
    {
        OMRSRepositoryEventExchangeRule rule = this.getRule(List.of("private"), null);

        assertTrue(this.isExchanged(rule, null, null));
        assertTrue(this.isExchanged(rule, List.of("public"), null));
        assertFalse(this.isExchanged(rule, List.of("public", "private"), null));
        assertTrue(this.isExchanged(rule, null, List.of("public")));
        assertFalse(this.isExchanged(rule, null, List.of("private")));
        assertTrue(this.isExchanged(rule, List.of("public"), List.of("private")));
    }


    /**
     * An element that is not in any zone is not in one of the included zones.
     */
    @Test
    public void testIncludedZones()
    {
        OMRSRepositoryEventExchangeRule rule = this.getRule(null, List.of("public"));

        assertFalse(this.isExchanged(rule, null, null));
        assertTrue(this.isExchanged(rule, List.of("public", "other"), null));
        assertFalse(this.isExchanged(rule, List.of("other"), null));
        assertTrue(this.isExchanged(rule, null, List.of("public")));
        assertFalse(this.isExchanged(rule, null, List.of("other")));
    }


    /**
     * An element must satisfy both lists.
     */
    @Test
    public void testIncludedAndExcludedZones()
    {
        OMRSRepositoryEventExchangeRule rule = this.getRule(List.of("private"), List.of("public"));

        assertTrue(this.isExchanged(rule, List.of("public"), null));
        assertFalse(this.isExchanged(rule, List.of("public", "private"), null));
        assertFalse(this.isExchanged(rule, null, List.of("public", "private")));
    }


    /**
     * A relationship is only exchanged if the elements at both ends are.
     */
    @Test
    public void testRelationships()
    {
        OMRSRepositoryEventExchangeRule rule = this.getRule(List.of("private"), null);

        for (boolean isPrivate1 : new boolean[]{true, false})
        {
            for (boolean isPrivate2 : new boolean[]{true, false})
            {
                Relationship relationship = new Relationship();

                relationship.setGUID("relationship");
                relationship.setType(this.getType());
                relationship.setEntityOneProxy(this.setUp(new EntityProxy(), null, List.of(isPrivate1 ? "private" : "public")));
                relationship.setEntityTwoProxy(this.setUp(new EntityProxy(), null, List.of(isPrivate2 ? "private" : "public")));

                boolean result = rule.processInstanceEvent(new OMRSInstanceEvent(OMRSInstanceEventType.NEW_RELATIONSHIP_EVENT, relationship));

                assertTrue(result == ((! isPrivate1) && (! isPrivate2)));
            }
        }
    }


    /**
     * Without a local repository the zones can not be checked, so nothing is exchanged.
     */
    @Test
    public void testNoLocalRepository()
    {
        localRepository = null;

        assertFalse(this.isExchanged(this.getRule(List.of("private"), null), List.of("public"), null));
    }


    /**
     * The other rules only use the type.
     */
    @Test
    public void testZonesIgnoredByOtherRules()
    {
        OMRSRepositoryEventExchangeRule rule = new OMRSRepositoryEventExchangeRule(OpenMetadataExchangeRule.ALL, null, List.of("private"), null, localRepository, "cohort");

        assertTrue(this.isExchanged(rule, List.of("private"), null));
    }


    /**
     * An event changed by the security connector - for example, to remove sensitive values - replaces the original.
     *
     * @throws Exception not expected
     */
    @Test
    public void testChangedEventsAreUsed() throws Exception
    {
        OMRSInstanceEvent            original        = new OMRSInstanceEvent(OMRSInstanceEventType.NEW_ENTITY_EVENT, this.setUp(new EntityDetail(), null, null));
        OMRSInstanceEvent            changed         = new OMRSInstanceEvent(OMRSInstanceEventType.NEW_ENTITY_EVENT, this.setUp(new EntityDetail(), null, null));
        OMRSEventOriginator          originator      = new OMRSEventOriginator();
        OpenMetadataEventsSecurity   security        = mock(OpenMetadataEventsSecurity.class);
        OMRSRepositoryEventProcessor eventProcessor  = mock(OMRSRepositoryEventProcessor.class);
        OMRSTopicConnector           topicConnector  = mock(OMRSTopicConnector.class);

        originator.setMetadataCollectionId("remote");
        original.setEventOriginator(originator);

        when(security.validateInboundEvent(any(), same(original))).thenReturn(changed);
        when(security.validateOutboundEvent(any(), same(original))).thenReturn(changed);

        new OMRSEventListener("cohort", "local", null, eventProcessor, security, mock(AuditLog.class)).processInstanceEvent(original);

        verify(eventProcessor).sendInstanceEvent(eq("cohort"), same(changed));
        verifyNoMoreInteractions(eventProcessor);

        OMRSRepositoryEventPublisher publisher = new OMRSRepositoryEventPublisher("cohort", topicConnector, mock(AuditLog.class));

        publisher.setSecurityVerifier(security);
        publisher.sendInstanceEvent("cohort", original);

        verify(topicConnector).sendInstanceEvent(same(changed));
        verifyNoMoreInteractions(topicConnector);
    }


    private OMRSRepositoryEventExchangeRule getRule(List<String> excludedZones,
                                                    List<String> includedZones)
    {
        return new OMRSRepositoryEventExchangeRule(OpenMetadataExchangeRule.GOVERNANCE_ZONES, null, excludedZones, includedZones, localRepository, "cohort");
    }


    private boolean isExchanged(OMRSRepositoryEventExchangeRule rule,
                                List<String>                    ownZones,
                                List<String>                    anchorsZones)
    {
        return rule.processInstanceEvent(new OMRSInstanceEvent(OMRSInstanceEventType.NEW_ENTITY_EVENT, this.setUp(new EntityDetail(), ownZones, anchorsZones)));
    }


    private <T extends EntitySummary> T setUp(T            entity,
                                              List<String> ownZones,
                                              List<String> anchorsZones)
    {
        List<Classification> classifications = new ArrayList<>();

        if (ownZones != null)
        {
            classifications.add(this.getClassification(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName, ownZones));
        }

        classifications.add(this.getClassification(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName, anchorsZones));

        entity.setGUID("entity");
        entity.setType(this.getType());
        entity.setClassifications(classifications);

        return entity;
    }


    /**
     * Each zone is the name of a property.
     */
    private List<String> getZones(InstanceProperties properties)
    {
        if ((properties == null) || (properties.getInstanceProperties() == null) || (properties.getInstanceProperties().isEmpty()))
        {
            return null;
        }

        return new ArrayList<>(properties.getInstanceProperties().keySet());
    }


    private Classification getClassification(String       name,
                                             List<String> zoneMembership)
    {
        Classification     classification = new Classification();
        InstanceProperties properties     = new InstanceProperties();

        if (zoneMembership != null)
        {
            for (String zoneName : zoneMembership)
            {
                properties.setProperty(zoneName, new PrimitivePropertyValue());
            }
        }

        classification.setName(name);
        classification.setProperties(properties);

        return classification;
    }


    private InstanceType getType()
    {
        InstanceType type = new InstanceType();

        type.setTypeDefGUID("typeGUID");
        type.setTypeDefName("Asset");

        return type;
    }
}
