/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.repositoryservices.inmemory.repositoryconnector;

import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityProxy;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceChange;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceChangeList;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceStatus;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Relationship;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefCategory;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.utilities.InstanceChangeWindow;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * The change feed is read from the versions that the store keeps.  These tests write versions with known
 * times and check which changes come back for a period, and what each change says about the version before it.
 */
public class InstanceChangesTest
{
    private static final String ENTITY_GUID       = "entity-guid";
    private static final String RELATIONSHIP_GUID = "relationship-guid";

    private InMemoryOMRSMetadataStore store;


    @BeforeMethod
    public void setUp() throws Exception
    {
        OMRSRepositoryHelper repositoryHelper = mock(OMRSRepositoryHelper.class);

        when(repositoryHelper.getNewEntityProxy(anyString(), any(EntityDetail.class))).thenAnswer(invocation -> new EntityProxy((EntityDetail) invocation.getArgument(1)));

        store = new InMemoryOMRSMetadataStore("testRepository", repositoryHelper, "testMetadataCollection");
    }


    private InstanceType getType(String typeName)
    {
        InstanceType instanceType = new InstanceType();

        instanceType.setTypeDefName(typeName);

        return instanceType;
    }


    private EntityDetail getEntity(long version, long time, InstanceStatus status, Classification... classifications)
    {
        EntityDetail entity = new EntityDetail();

        entity.setGUID(ENTITY_GUID);
        entity.setType(getType("CSVFile"));
        entity.setVersion(version);
        entity.setStatus(status);
        entity.setCreateTime(new Date(1000L));
        entity.setCreatedBy("creator");

        if (version > 1)
        {
            entity.setUpdateTime(new Date(time));
            entity.setUpdatedBy("updater");
        }

        if (classifications.length > 0)
        {
            entity.setClassifications(new ArrayList<>(List.of(classifications)));
        }

        return entity;
    }


    private Classification getClassification(String name, long version, long time)
    {
        Classification classification = new Classification();

        classification.setName(name);
        classification.setType(getType(name));
        classification.setVersion(version);
        classification.setStatus(InstanceStatus.ACTIVE);
        classification.setCreateTime(new Date(time));

        return classification;
    }


    private InstanceChange getChange(List<InstanceChange> changes, TypeDefCategory category, long version)
    {
        for (InstanceChange change : changes)
        {
            if ((change.getInstanceCategory() == category) && (change.getVersion() == version))
            {
                return change;
            }
        }

        throw new AssertionError("No " + category + " change for version " + version + " in " + changes);
    }


    @Test
    public void everyVersionOfAnEntityIsAChange() throws Exception
    {
        store.updateEntityInStore(getEntity(1, 1000L, InstanceStatus.ACTIVE));
        store.updateEntityInStore(getEntity(2, 2000L, InstanceStatus.ACTIVE));
        store.updateEntityInStore(getEntity(3, 3000L, InstanceStatus.DELETED));
        store.updateEntityInStore(getEntity(4, 4000L, InstanceStatus.ACTIVE));

        List<InstanceChange> changes = store.getInstanceChanges(null, new Date(10000L));

        assertEquals(changes.size(), 4);

        InstanceChange created = getChange(changes, TypeDefCategory.ENTITY_DEF, 1);
        assertEquals(created.getChangeTime(), new Date(1000L));
        assertEquals(created.getUpdatedBy(), "creator");
        assertEquals(created.getTypeName(), "CSVFile");
        assertNull(created.getPreviousStatus());

        InstanceChange deleted = getChange(changes, TypeDefCategory.ENTITY_DEF, 3);
        assertEquals(deleted.getStatus(), InstanceStatus.DELETED);
        assertEquals(deleted.getPreviousStatus(), InstanceStatus.ACTIVE);

        InstanceChange restored = getChange(changes, TypeDefCategory.ENTITY_DEF, 4);
        assertEquals(restored.getStatus(), InstanceStatus.ACTIVE);
        assertEquals(restored.getPreviousStatus(), InstanceStatus.DELETED);
        assertEquals(restored.getUpdatedBy(), "updater");
    }


    @Test
    public void thePeriodIncludesItsStartAndExcludesItsEnd() throws Exception
    {
        store.updateEntityInStore(getEntity(1, 1000L, InstanceStatus.ACTIVE));
        store.updateEntityInStore(getEntity(2, 2000L, InstanceStatus.ACTIVE));
        store.updateEntityInStore(getEntity(3, 3000L, InstanceStatus.ACTIVE));

        List<InstanceChange> changes = store.getInstanceChanges(new Date(2000L), new Date(3000L));

        assertEquals(changes.size(), 1);
        assertEquals(changes.get(0).getVersion(), 2L);
    }


    @Test
    public void aClassificationVersionIsReportedOnceHoweverManyEntityVersionsCarryIt() throws Exception
    {
        Classification sealed = getClassification("Sealed", 1, 2000L);

        store.updateEntityInStore(getEntity(1, 1000L, InstanceStatus.ACTIVE));
        store.updateEntityInStore(getEntity(2, 2000L, InstanceStatus.ACTIVE, sealed));
        store.updateEntityInStore(getEntity(3, 3000L, InstanceStatus.ACTIVE, sealed));

        List<InstanceChange> changes = store.getInstanceChanges(null, new Date(10000L));

        long classificationChanges = changes.stream().filter(change -> change.getInstanceCategory() == TypeDefCategory.CLASSIFICATION_DEF).count();

        assertEquals(classificationChanges, 1L);

        InstanceChange classificationChange = getChange(changes, TypeDefCategory.CLASSIFICATION_DEF, 1);

        assertEquals(classificationChange.getInstanceGUID(), ENTITY_GUID);
        assertEquals(classificationChange.getClassificationName(), "Sealed");
        assertEquals(classificationChange.getChangeTime(), new Date(2000L));
    }


    @Test
    public void aRelationshipChangeNamesItsEndsAndItsEffectivityDates() throws Exception
    {
        EntityProxy end1 = new EntityProxy();
        end1.setGUID("end-1");
        EntityProxy end2 = new EntityProxy();
        end2.setGUID("end-2");

        InstanceProperties properties = new InstanceProperties();
        properties.setEffectiveFromTime(new Date(500L));

        Relationship relationship = new Relationship();
        relationship.setGUID(RELATIONSHIP_GUID);
        relationship.setType(getType("SemanticAssignment"));
        relationship.setVersion(1);
        relationship.setStatus(InstanceStatus.ACTIVE);
        relationship.setCreateTime(new Date(1500L));
        relationship.setEntityOneProxy(end1);
        relationship.setEntityTwoProxy(end2);
        relationship.setProperties(properties);

        store.addRelationshipToStore(relationship);

        List<InstanceChange> changes = store.getInstanceChanges(null, new Date(10000L));

        assertEquals(changes.size(), 1);
        assertEquals(changes.get(0).getInstanceCategory(), TypeDefCategory.RELATIONSHIP_DEF);
        assertEquals(changes.get(0).getEntityOneGUID(), "end-1");
        assertEquals(changes.get(0).getEntityTwoGUID(), "end-2");
        assertEquals(changes.get(0).getEffectiveFromTime(), new Date(500L));
    }


    @Test
    public void aPurgeLeavesNothingBehind() throws Exception
    {
        store.updateEntityInStore(getEntity(1, 1000L, InstanceStatus.ACTIVE));
        store.updateEntityInStore(getEntity(2, 2000L, InstanceStatus.DELETED));

        store.purgeEntityFromStore(ENTITY_GUID);

        assertTrue(store.getInstanceChanges(null, new Date(10000L)).isEmpty());
    }


    @Test
    public void aPageEndsBetweenChangeTimes() throws Exception
    {
        store.updateEntityInStore(getEntity(1, 1000L, InstanceStatus.ACTIVE));
        store.updateEntityInStore(getEntity(2, 2000L, InstanceStatus.ACTIVE));
        store.updateEntityInStore(getEntity(3, 3000L, InstanceStatus.ACTIVE));

        InstanceChangeList firstPage = InstanceChangeWindow.getChanges(null, new Date(10000L), 2, (from, to, limit) -> store.getInstanceChanges(from, to));

        assertEquals(firstPage.getChanges().size(), 2);
        assertEquals(firstPage.getNextWatermark(), new Date(3000L));

        InstanceChangeList secondPage = InstanceChangeWindow.getChanges(firstPage.getNextWatermark(), new Date(10000L), 2, (from, to, limit) -> store.getInstanceChanges(from, to));

        assertEquals(secondPage.getChanges().size(), 1);
        assertEquals(secondPage.getChanges().get(0).getVersion(), 3L);
        assertEquals(secondPage.getNextWatermark(), new Date(10000L));
    }
}
