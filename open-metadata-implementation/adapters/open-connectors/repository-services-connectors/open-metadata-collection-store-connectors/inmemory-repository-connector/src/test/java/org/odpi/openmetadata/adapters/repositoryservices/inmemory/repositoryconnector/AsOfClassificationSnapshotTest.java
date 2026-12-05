/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.repositoryservices.inmemory.repositoryconnector;

import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityProxy;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceStatus;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.repositoryconnector.OMRSRepositoryHelper;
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

/**
 * A change to a classification does not change the version, or the update time, of the entity it is attached
 * to.  An asOfTime query used to choose between the snapshots of an entity by the entity's update time alone,
 * so it returned the entity with its latest classifications whatever time was asked for.  These tests read an
 * entity as of the times between its classification changes.
 */
public class AsOfClassificationSnapshotTest
{
    private static final String ENTITY_GUID = "entity-guid";

    private InMemoryOMRSMetadataStore store;


    @BeforeMethod
    public void setUp() throws Exception
    {
        OMRSRepositoryHelper repositoryHelper = mock(OMRSRepositoryHelper.class);

        when(repositoryHelper.getNewEntityProxy(anyString(), any(EntityDetail.class))).thenAnswer(invocation -> new EntityProxy((EntityDetail) invocation.getArgument(1)));

        when(repositoryHelper.deleteClassificationFromEntity(anyString(), any(EntityDetail.class), anyString(), anyString())).thenAnswer(invocation ->
        {
            EntityDetail withoutClassification = new EntityDetail((EntityDetail) invocation.getArgument(1));

            withoutClassification.setClassifications(null);

            return withoutClassification;
        });

        store = new InMemoryOMRSMetadataStore("testRepository", repositoryHelper, "testMetadataCollection");
    }


    private EntityDetail getEntity(long version, Long updateTime, Classification... classifications)
    {
        InstanceType instanceType = new InstanceType();

        instanceType.setTypeDefName("CSVFile");

        EntityDetail entity = new EntityDetail();

        entity.setGUID(ENTITY_GUID);
        entity.setType(instanceType);
        entity.setVersion(version);
        entity.setStatus(InstanceStatus.ACTIVE);
        entity.setCreateTime(new Date(1000L));

        if (updateTime != null)
        {
            entity.setUpdateTime(new Date(updateTime));
        }

        if (classifications.length > 0)
        {
            entity.setClassifications(new ArrayList<>(List.of(classifications)));
        }

        return entity;
    }


    private Classification getClassification(long version, long createTime, Long updateTime)
    {
        InstanceType instanceType = new InstanceType();

        instanceType.setTypeDefName("Confidentiality");

        Classification classification = new Classification();

        classification.setName("Confidentiality");
        classification.setType(instanceType);
        classification.setVersion(version);
        classification.setStatus(InstanceStatus.ACTIVE);
        classification.setCreateTime(new Date(createTime));

        if (updateTime != null)
        {
            classification.setUpdateTime(new Date(updateTime));
        }

        return classification;
    }


    private Long classificationVersionAsOf(long asOfTime)
    {
        EntityDetail entity = store.timeWarpEntityStore(new Date(asOfTime)).get(ENTITY_GUID);

        if ((entity == null) || (entity.getClassifications() == null) || (entity.getClassifications().isEmpty()))
        {
            return null;
        }

        return entity.getClassifications().get(0).getVersion();
    }


    @Test
    public void entityIsReturnedWithTheClassificationsItHadAtTheTime() throws Exception
    {
        store.updateEntityInStore(getEntity(1, null));
        store.updateEntityInStore(getEntity(1, null, getClassification(1, 2000L, null)));
        store.updateEntityInStore(getEntity(1, null, getClassification(2, 2000L, 3000L)));

        assertNull(store.timeWarpEntityStore(new Date(500L)).get(ENTITY_GUID), "the entity did not exist yet");
        assertNull(classificationVersionAsOf(1500L), "the classification had not been added yet");
        assertEquals(classificationVersionAsOf(2500L), Long.valueOf(1L));
        assertEquals(classificationVersionAsOf(3000L), Long.valueOf(2L));
        assertEquals(classificationVersionAsOf(9000L), Long.valueOf(2L));
    }


    @Test
    public void classificationChangesBetweenEntityVersionsAreKeptApart() throws Exception
    {
        store.updateEntityInStore(getEntity(1, null));
        store.updateEntityInStore(getEntity(1, null, getClassification(1, 2000L, null)));
        store.updateEntityInStore(getEntity(2, 4000L, getClassification(1, 2000L, null)));
        store.updateEntityInStore(getEntity(2, 4000L, getClassification(2, 2000L, 5000L)));

        assertNull(classificationVersionAsOf(1500L));
        assertEquals(classificationVersionAsOf(3000L), Long.valueOf(1L));
        assertEquals(store.timeWarpEntityStore(new Date(3000L)).get(ENTITY_GUID).getVersion(), 1L);
        assertEquals(classificationVersionAsOf(4500L), Long.valueOf(1L));
        assertEquals(store.timeWarpEntityStore(new Date(4500L)).get(ENTITY_GUID).getVersion(), 2L);
        assertEquals(classificationVersionAsOf(5500L), Long.valueOf(2L));
    }


    @Test
    public void aRemovedClassificationIsStillSeenBeforeItsRemoval() throws Exception
    {
        store.updateEntityInStore(getEntity(1, null));
        store.updateEntityInStore(getEntity(1, null, getClassification(1, 2000L, null)));

        /*
         * The removal carries no time of its own, so it takes effect when it is stored - which is now.
         */
        store.removeClassificationFromEntity(getEntity(1, null), "Confidentiality");

        assertEquals(classificationVersionAsOf(2500L), Long.valueOf(1L));
        assertNull(classificationVersionAsOf(System.currentTimeMillis() + 1000L));
    }
}
