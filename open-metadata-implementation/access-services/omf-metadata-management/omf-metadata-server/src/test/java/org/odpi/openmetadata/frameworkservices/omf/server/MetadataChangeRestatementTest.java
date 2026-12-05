/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworkservices.omf.server;

import org.odpi.openmetadata.frameworks.openmetadata.enums.OpenMetadataChangeCategory;
import org.odpi.openmetadata.frameworks.openmetadata.enums.OpenMetadataChangeType;
import org.odpi.openmetadata.frameworks.openmetadata.enums.RestatementReason;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataChange;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementStatus;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceChange;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceStatus;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefCategory;
import org.testng.annotations.Test;

import java.util.Date;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * The change feed marks the changes that alter what was previously understood to be true.  These tests give
 * the conversion a version from the repository and check what it says the change did, and whether it is a
 * restatement.
 */
public class MetadataChangeRestatementTest
{
    private static final Date CHANGE_TIME = new Date(100000L);
    private static final Date PAST        = new Date(50000L);
    private static final Date FUTURE      = new Date(200000L);

    private final OpenMetadataStoreRESTServices restServices = new OpenMetadataStoreRESTServices();


    private InstanceChange getChange(TypeDefCategory category, InstanceStatus status, InstanceStatus previousStatus)
    {
        InstanceChange change = new InstanceChange();

        change.setInstanceCategory(category);
        change.setInstanceGUID("guid");
        change.setTypeName("CSVFile");
        change.setVersion((previousStatus == null) ? 1 : 2);
        change.setChangeTime(CHANGE_TIME);
        change.setStatus(status);
        change.setPreviousStatus(previousStatus);

        return change;
    }


    @Test
    public void firstVersionIsACreateAndNotARestatement()
    {
        OpenMetadataChange change = restServices.getOpenMetadataChange(getChange(TypeDefCategory.ENTITY_DEF, InstanceStatus.ACTIVE, null));

        assertEquals(change.getChangeCategory(), OpenMetadataChangeCategory.ELEMENT);
        assertEquals(change.getChangeType(), OpenMetadataChangeType.CREATED);
        assertEquals(change.getElementGUID(), "guid");
        assertEquals(change.getStatus(), ElementStatus.ACTIVE);
        assertFalse(change.isRestatement());
        assertNull(change.getRestatementReasons());
    }


    @Test
    public void laterVersionIsAnUpdate()
    {
        OpenMetadataChange change = restServices.getOpenMetadataChange(getChange(TypeDefCategory.ENTITY_DEF, InstanceStatus.ACTIVE, InstanceStatus.ACTIVE));

        assertEquals(change.getChangeType(), OpenMetadataChangeType.UPDATED);
        assertFalse(change.isRestatement());
    }


    @Test
    public void softDeleteIsADeleteAndNotARestatement()
    {
        OpenMetadataChange change = restServices.getOpenMetadataChange(getChange(TypeDefCategory.ENTITY_DEF, InstanceStatus.DELETED, InstanceStatus.ACTIVE));

        assertEquals(change.getChangeType(), OpenMetadataChangeType.DELETED);
        assertEquals(change.getPreviousStatus(), ElementStatus.ACTIVE);
        assertFalse(change.isRestatement());
    }


    @Test
    public void restoreIsARestatement()
    {
        OpenMetadataChange change = restServices.getOpenMetadataChange(getChange(TypeDefCategory.ENTITY_DEF, InstanceStatus.ACTIVE, InstanceStatus.DELETED));

        assertEquals(change.getChangeType(), OpenMetadataChangeType.RESTORED);
        assertTrue(change.isRestatement());
        assertEquals(change.getRestatementReasons(), List.of(RestatementReason.RESTORED));
    }


    @Test
    public void addingSupersededIsARestatementButUpdatingOrRemovingItIsNot()
    {
        InstanceChange added = getChange(TypeDefCategory.CLASSIFICATION_DEF, InstanceStatus.ACTIVE, null);
        added.setClassificationName("Superseded");

        OpenMetadataChange change = restServices.getOpenMetadataChange(added);

        assertEquals(change.getChangeCategory(), OpenMetadataChangeCategory.CLASSIFICATION);
        assertEquals(change.getClassificationName(), "Superseded");
        assertEquals(change.getRestatementReasons(), List.of(RestatementReason.SUPERSEDED));

        InstanceChange updated = getChange(TypeDefCategory.CLASSIFICATION_DEF, InstanceStatus.ACTIVE, InstanceStatus.ACTIVE);
        updated.setClassificationName("Superseded");

        assertFalse(restServices.getOpenMetadataChange(updated).isRestatement());

        InstanceChange removed = getChange(TypeDefCategory.CLASSIFICATION_DEF, InstanceStatus.DELETED, InstanceStatus.ACTIVE);
        removed.setClassificationName("Superseded");

        assertFalse(restServices.getOpenMetadataChange(removed).isRestatement());

        InstanceChange other = getChange(TypeDefCategory.CLASSIFICATION_DEF, InstanceStatus.ACTIVE, null);
        other.setClassificationName("Confidentiality");

        assertFalse(restServices.getOpenMetadataChange(other).isRestatement());
    }


    @Test
    public void effectivityDatesSetInThePastAreARestatement()
    {
        InstanceChange createdBackDated = getChange(TypeDefCategory.RELATIONSHIP_DEF, InstanceStatus.ACTIVE, null);
        createdBackDated.setEffectiveFromTime(PAST);
        createdBackDated.setEntityOneGUID("end-1");
        createdBackDated.setEntityTwoGUID("end-2");

        OpenMetadataChange change = restServices.getOpenMetadataChange(createdBackDated);

        assertEquals(change.getChangeCategory(), OpenMetadataChangeCategory.RELATIONSHIP);
        assertEquals(change.getRelationshipGUID(), "guid");
        assertNull(change.getElementGUID());
        assertEquals(change.getElementGUIDAtEnd1(), "end-1");
        assertEquals(change.getRestatementReasons(), List.of(RestatementReason.BACK_DATED_EFFECTIVITY));

        InstanceChange endedInThePast = getChange(TypeDefCategory.ENTITY_DEF, InstanceStatus.ACTIVE, InstanceStatus.ACTIVE);
        endedInThePast.setEffectiveToTime(PAST);

        assertEquals(restServices.getOpenMetadataChange(endedInThePast).getRestatementReasons(), List.of(RestatementReason.BACK_DATED_EFFECTIVITY));
    }


    @Test
    public void unchangedOrFutureEffectivityDatesAreNotARestatement()
    {
        /*
         * The dates were set in the past by an earlier version.  This version changes something else.
         */
        InstanceChange unchanged = getChange(TypeDefCategory.ENTITY_DEF, InstanceStatus.ACTIVE, InstanceStatus.ACTIVE);
        unchanged.setEffectiveFromTime(PAST);
        unchanged.setPreviousEffectiveFromTime(PAST);

        assertFalse(restServices.getOpenMetadataChange(unchanged).isRestatement());

        InstanceChange future = getChange(TypeDefCategory.ENTITY_DEF, InstanceStatus.ACTIVE, InstanceStatus.ACTIVE);
        future.setEffectiveFromTime(FUTURE);
        future.setEffectiveToTime(new Date(FUTURE.getTime() + 1000L));

        assertFalse(restServices.getOpenMetadataChange(future).isRestatement());
    }


    @Test
    public void aRestoreWithBackDatedEffectivityHasBothReasons()
    {
        InstanceChange restored = getChange(TypeDefCategory.ENTITY_DEF, InstanceStatus.ACTIVE, InstanceStatus.DELETED);
        restored.setEffectiveFromTime(PAST);

        assertEquals(restServices.getOpenMetadataChange(restored).getRestatementReasons(),
                     List.of(RestatementReason.RESTORED, RestatementReason.BACK_DATED_EFFECTIVITY));
    }
}
