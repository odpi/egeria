/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworkservices.omf.server;

import org.odpi.openmetadata.frameworks.auditlog.messagesets.ExceptionMessageDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataChange;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceChange;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceStatus;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefCategory;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * The change feed only returns a change if the caller can read the element it was made to.  These tests
 * drive the filter with a reader that knows which elements the caller may see, and when each one existed.
 */
public class MetadataChangeVisibilityTest
{
    private static final Date CHANGE_TIME = new Date(100000L);

    private static final ExceptionMessageDefinition MESSAGE = new ExceptionMessageDefinition(400, "TEST-400-001", "Not visible", "None", "None");

    private final OpenMetadataStoreRESTServices restServices = new OpenMetadataStoreRESTServices();

    private final Set<String>  hiddenElements  = new HashSet<>();
    private final Set<String>  deletedElements = new HashSet<>();
    private final List<String> reads           = new ArrayList<>();


    /**
     * TestNG uses one instance of this class for all of its tests, so each test starts with nothing recorded.
     */
    @BeforeMethod
    public void reset()
    {
        hiddenElements.clear();
        deletedElements.clear();
        reads.clear();
    }


    /**
     * A hidden element is refused.  A deleted element is not known at the change time, but is just before it.
     */
    private boolean read(String elementGUID, Date asOfTime) throws InvalidParameterException, UserNotAuthorizedException
    {
        reads.add(elementGUID + "@" + asOfTime.getTime());

        if (hiddenElements.contains(elementGUID))
        {
            throw new UserNotAuthorizedException(MESSAGE, this.getClass().getName(), "read", "testUser");
        }

        if ((deletedElements.contains(elementGUID)) && (! asOfTime.before(CHANGE_TIME)))
        {
            throw new InvalidParameterException(MESSAGE, this.getClass().getName(), "read", "elementGUID");
        }

        return true;
    }


    private InstanceChange getChange(TypeDefCategory category, String guid, InstanceStatus status)
    {
        InstanceChange change = new InstanceChange();

        change.setInstanceCategory(category);
        change.setInstanceGUID(guid);
        change.setVersion(2);
        change.setChangeTime(CHANGE_TIME);
        change.setStatus(status);
        change.setPreviousStatus(InstanceStatus.ACTIVE);

        return change;
    }


    private InstanceChange getRelationshipChange(String guid, String end1GUID, String end2GUID)
    {
        InstanceChange change = getChange(TypeDefCategory.RELATIONSHIP_DEF, guid, InstanceStatus.ACTIVE);

        change.setEntityOneGUID(end1GUID);
        change.setEntityTwoGUID(end2GUID);

        return change;
    }


    @Test
    public void changesToHiddenElementsAreLeftOut() throws Exception
    {
        hiddenElements.add("hidden");

        InstanceChange hiddenClassification = getChange(TypeDefCategory.CLASSIFICATION_DEF, "hidden", InstanceStatus.ACTIVE);
        hiddenClassification.setClassificationName("Confidentiality");

        List<OpenMetadataChange> changes = restServices.getVisibleChanges(List.of(getChange(TypeDefCategory.ENTITY_DEF, "visible", InstanceStatus.ACTIVE),
                                                                                  getChange(TypeDefCategory.ENTITY_DEF, "hidden", InstanceStatus.ACTIVE),
                                                                                  hiddenClassification),
                                                                          this::read);

        assertEquals(changes.size(), 1);
        assertEquals(changes.get(0).getElementGUID(), "visible");
    }


    @Test
    public void aRelationshipNeedsBothEndsToBeVisible() throws Exception
    {
        hiddenElements.add("hidden");

        List<OpenMetadataChange> changes = restServices.getVisibleChanges(List.of(getRelationshipChange("rel-1", "visible-1", "visible-2"),
                                                                                  getRelationshipChange("rel-2", "visible-1", "hidden"),
                                                                                  getRelationshipChange("rel-3", "hidden", "visible-2")),
                                                                          this::read);

        assertEquals(changes.size(), 1);
        assertEquals(changes.get(0).getRelationshipGUID(), "rel-1");
    }


    @Test
    public void aDeleteIsVisibleIfTheElementWasVisibleJustBeforeIt() throws Exception
    {
        deletedElements.add("deleted");
        deletedElements.add("hidden-deleted");
        hiddenElements.add("hidden-deleted");

        List<OpenMetadataChange> changes = restServices.getVisibleChanges(List.of(getChange(TypeDefCategory.ENTITY_DEF, "deleted", InstanceStatus.DELETED),
                                                                                  getChange(TypeDefCategory.ENTITY_DEF, "hidden-deleted", InstanceStatus.DELETED),
                                                                                  getRelationshipChange("rel", "deleted", "visible")),
                                                                          this::read);

        assertEquals(changes.size(), 2);
        assertEquals(changes.get(0).getElementGUID(), "deleted");
        assertEquals(changes.get(1).getRelationshipGUID(), "rel");
    }


    @Test
    public void anElementIsReadOnceForTheChangesMadeToItAtTheSameTime() throws Exception
    {
        InstanceChange classification = getChange(TypeDefCategory.CLASSIFICATION_DEF, "element", InstanceStatus.ACTIVE);
        classification.setClassificationName("Confidentiality");

        List<OpenMetadataChange> changes = restServices.getVisibleChanges(List.of(getChange(TypeDefCategory.ENTITY_DEF, "element", InstanceStatus.ACTIVE),
                                                                                  classification,
                                                                                  getRelationshipChange("rel", "element", "element")),
                                                                          this::read);

        assertEquals(changes.size(), 3);
        assertEquals(reads.size(), 1, reads.toString());
    }


    @Test
    public void nothingToFilterIsAnEmptyList() throws Exception
    {
        assertTrue(restServices.getVisibleChanges(null, this::read).isEmpty());
    }
}
