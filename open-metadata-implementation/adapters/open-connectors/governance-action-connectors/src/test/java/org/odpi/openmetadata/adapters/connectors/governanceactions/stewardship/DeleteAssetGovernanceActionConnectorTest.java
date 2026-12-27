/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.opengovernance.GovernanceActionContext;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementOrigin;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.search.DeleteOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementOriginCategory;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * DeleteAssetGovernanceActionConnectorTest checks which home metadata collection is named as the external source
 * when an asset is deleted.
 */
public class DeleteAssetGovernanceActionConnectorTest
{
    private static final String SERVER_GUID   = "server-guid";
    private static final String DBMS_GUID     = "dbms-guid";
    private static final String DATABASE_GUID = "database-guid";
    private static final int    PAGE_SIZE     = 2;

    private final PropertyHelper propertyHelper = new PropertyHelper();

    private GovernanceActionContext governanceContext;
    private OpenMetadataStore       openMetadataStore;


    /**
     * A mocked governance context for a database server that has one database.
     *
     * @throws Exception not expected
     */
    @BeforeMethod public void setUpContext() throws Exception
    {
        governanceContext = mock(GovernanceActionContext.class);
        openMetadataStore = mock(OpenMetadataStore.class);

        DeleteOptions deleteOptions = new DeleteOptions();

        deleteOptions.setCascadedDelete(true);

        when(governanceContext.getOpenMetadataStore()).thenReturn(openMetadataStore);
        when(governanceContext.getMaxPageSize()).thenReturn(PAGE_SIZE);
        when(governanceContext.getRequestParameters()).thenReturn(Map.of(ManageAssetRequestParameter.TEMPLATE_GUID.getName(), "template-guid"));
        when(openMetadataStore.getDeleteOptions(true)).thenReturn(deleteOptions);
        when(openMetadataStore.getMetadataElementFromTemplate(any(), any(), anyBoolean(), any(), any(), any(), any(), any(), any(), any(), any(), any(), any(), anyBoolean())).thenReturn(SERVER_GUID);

        OpenMetadataElement server = element(SERVER_GUID, OpenMetadataType.SOFTWARE_SERVER.typeName, null, null);

        when(openMetadataStore.getMetadataElementByGUID(SERVER_GUID)).thenReturn(server);

        related(SERVER_GUID, OpenMetadataType.SUPPORTED_SOFTWARE_CAPABILITY_RELATIONSHIP.typeName,
                element(DBMS_GUID, OpenMetadataType.DATABASE_MANAGER.typeName, SERVER_GUID, null));
        related(DBMS_GUID, OpenMetadataType.CAPABILITY_ASSET_USE_RELATIONSHIP.typeName,
                element(DATABASE_GUID, OpenMetadataType.RELATIONAL_DATABASE.typeName, SERVER_GUID, null));
    }


    /**
     * With no external elements, the delete is made for the local cohort.
     *
     * @throws Exception not expected
     */
    @Test public void testLocalAsset() throws Exception
    {
        related(DATABASE_GUID, null, element("schema-guid", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, DATABASE_GUID, null));

        runService();

        assertNull(getDeleteOptions(SERVER_GUID).getExternalSourceGUID());
        verify(openMetadataStore, times(1)).deleteMetadataElementInStore(any(), any(DeleteOptions.class));
    }


    /**
     * The home metadata collection of the database's contents is named, even if they are not on the first page of results.
     *
     * @throws Exception not expected
     */
    @Test public void testCataloguedDatabase() throws Exception
    {
        related(DATABASE_GUID, null,
                element("connection-guid", OpenMetadataType.CONNECTION.typeName, DATABASE_GUID, null),
                element("endpoint-guid", OpenMetadataType.ENDPOINT.typeName, DATABASE_GUID, null),
                element("schema-guid", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, DATABASE_GUID, "source-1"));

        runService();

        DeleteOptions deleteOptions = getDeleteOptions(SERVER_GUID);

        assertEquals(deleteOptions.getExternalSourceGUID(), "source-1");
        assertEquals(deleteOptions.getExternalSourceName(), "source-1-name");
        assertTrue(deleteOptions.getCascadedDelete());
        verify(openMetadataStore, times(1)).deleteMetadataElementInStore(any(), any(DeleteOptions.class));
    }


    /**
     * Elements with a second home metadata collection are deleted, by a request that names it, before the asset is
     * deleted.
     *
     * @throws Exception not expected
     */
    @Test public void testTwoSources() throws Exception
    {
        related(DATABASE_GUID, null,
                element("schema-1-guid", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, DATABASE_GUID, "source-1"),
                element("schema-2-guid", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, DATABASE_GUID, "source-2"));

        runService();

        assertEquals(getDeleteOptions("schema-2-guid").getExternalSourceGUID(), "source-2");
        assertTrue(getDeleteOptions("schema-2-guid").getCascadedDelete());
        assertEquals(getDeleteOptions(SERVER_GUID).getExternalSourceGUID(), "source-1");
        assertEquals(getDeleteOptions("schema-2-guid").getDeleteMethod(), DeleteMethod.SOFT_DELETE);
        assertEquals(getDeleteOptions(SERVER_GUID).getDeleteMethod(), DeleteMethod.SOFT_DELETE);

        InOrder deleteOrder = inOrder(openMetadataStore);

        deleteOrder.verify(openMetadataStore).deleteMetadataElementInStore(eq("schema-2-guid"), any(DeleteOptions.class));
        deleteOrder.verify(openMetadataStore).deleteMetadataElementInStore(eq(SERVER_GUID), any(DeleteOptions.class));
        verify(openMetadataStore, times(2)).deleteMetadataElementInStore(any(), any(DeleteOptions.class));
    }


    /**
     * An archived element's home metadata collection is named even though the element itself is kept.
     *
     * @throws Exception not expected
     */
    @Test public void testOnlyArchivedElements() throws Exception
    {
        related(DATABASE_GUID, null, classified(OpenMetadataType.MEMENTO_CLASSIFICATION, element("schema-guid", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, DATABASE_GUID, "source-1")));

        runService();

        assertEquals(getDeleteOptions(SERVER_GUID).getExternalSourceGUID(), "source-1");
        verify(openMetadataStore, times(1)).deleteMetadataElementInStore(any(), any(DeleteOptions.class));
    }


    /**
     * An archived element with a second home metadata collection is unlinked, by a request that names it, and kept.
     *
     * @throws Exception not expected
     */
    @Test public void testArchivedElementFromSecondSource() throws Exception
    {
        related(DATABASE_GUID, null,
                element("schema-1-guid", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, DATABASE_GUID, "source-1"),
                classified(OpenMetadataType.MEMENTO_CLASSIFICATION, element("schema-2-guid", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, DATABASE_GUID, "source-2")));

        runService();

        ArgumentCaptor<DeleteOptions> deleteOptions = ArgumentCaptor.forClass(DeleteOptions.class);

        verify(openMetadataStore).deleteRelationshipInStore(eq("schema-2-guid-link"), deleteOptions.capture());

        assertEquals(deleteOptions.getValue().getExternalSourceGUID(), "source-2");
        assertEquals(getDeleteOptions(SERVER_GUID).getExternalSourceGUID(), "source-1");
        verify(openMetadataStore, times(1)).deleteMetadataElementInStore(any(), any(DeleteOptions.class));
    }


    /**
     * A promised element with a second home metadata collection is unlinked, by a request that names it, and kept.
     *
     * @throws Exception not expected
     */
    @Test public void testPromisedElementFromSecondSource() throws Exception
    {
        related(DATABASE_GUID, null,
                element("schema-1-guid", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, DATABASE_GUID, "source-1"),
                classified(OpenMetadataType.PROMISE_CLASSIFICATION, element("schema-2-guid", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, DATABASE_GUID, "source-2")));

        runService();

        ArgumentCaptor<DeleteOptions> deleteOptions = ArgumentCaptor.forClass(DeleteOptions.class);

        verify(openMetadataStore).deleteRelationshipInStore(eq("schema-2-guid-link"), deleteOptions.capture());

        assertEquals(deleteOptions.getValue().getExternalSourceGUID(), "source-2");
        assertEquals(getDeleteOptions(SERVER_GUID).getExternalSourceGUID(), "source-1");
        verify(openMetadataStore, times(1)).deleteMetadataElementInStore(any(), any(DeleteOptions.class));
    }


    /**
     * If the delete is for lineage then an archived element is deleted, by a request that names its home metadata collection.
     *
     * @throws Exception not expected
     */
    @Test public void testLineageDeleteOfArchivedElementFromSecondSource() throws Exception
    {
        DeleteOptions lineageOptions = new DeleteOptions();

        lineageOptions.setForLineage(true);
        when(openMetadataStore.getDeleteOptions(true)).thenReturn(lineageOptions);

        related(DATABASE_GUID, null,
                element("schema-1-guid", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, DATABASE_GUID, "source-1"),
                classified(OpenMetadataType.MEMENTO_CLASSIFICATION, element("schema-2-guid", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, DATABASE_GUID, "source-2")));

        runService();

        assertEquals(getDeleteOptions("schema-2-guid").getExternalSourceGUID(), "source-2");
        assertEquals(getDeleteOptions(SERVER_GUID).getExternalSourceGUID(), "source-1");
    }


    /**
     * If the asset has lineage then it is archived, and so is everything beneath it.
     *
     * @throws Exception not expected
     */
    @Test public void testTwoSourcesWithLineage() throws Exception
    {
        related(DATABASE_GUID, null,
                element("schema-1-guid", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, DATABASE_GUID, "source-1"),
                element("schema-2-guid", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, DATABASE_GUID, "source-2"));
        related(SERVER_GUID, OpenMetadataType.LINEAGE_RELATIONSHIP.typeName,
                element("process-guid", OpenMetadataType.ASSET.typeName, null, null));

        runService();

        assertEquals(getDeleteOptions("schema-2-guid").getDeleteMethod(), DeleteMethod.ARCHIVE);
        assertEquals(getDeleteOptions(SERVER_GUID).getDeleteMethod(), DeleteMethod.ARCHIVE);
    }


    /**
     * Elements that are linked to the database, but not anchored to it, are not touched.
     *
     * @throws Exception not expected
     */
    @Test public void testUnanchoredElements() throws Exception
    {
        related(DATABASE_GUID, null,
                element("schema-guid", OpenMetadataType.DEPLOYED_DATABASE_SCHEMA.typeName, DATABASE_GUID, "source-1"),
                element("report-guid", OpenMetadataType.ASSET.typeName, null, "source-2"),
                element("other-guid", OpenMetadataType.ASSET.typeName, "another-anchor", "source-3"));

        runService();

        assertEquals(getDeleteOptions(SERVER_GUID).getExternalSourceGUID(), "source-1");
        verify(openMetadataStore, times(1)).deleteMetadataElementInStore(any(), any(DeleteOptions.class));
    }


    private DeleteOptions getDeleteOptions(String elementGUID) throws Exception
    {
        ArgumentCaptor<DeleteOptions> deleteOptions = ArgumentCaptor.forClass(DeleteOptions.class);

        verify(openMetadataStore).deleteMetadataElementInStore(eq(elementGUID), deleteOptions.capture());

        return deleteOptions.getValue();
    }


    private void related(String elementGUID, String relationshipTypeName, OpenMetadataElement... elements) throws Exception
    {
        List<RelatedMetadataElement> relatedElements = new ArrayList<>();

        for (OpenMetadataElement element : elements)
        {
            RelatedMetadataElement relatedElement = new RelatedMetadataElement();

            relatedElement.setElement(element);
            relatedElement.setRelationshipGUID(element.getElementGUID() + "-link");
            relatedElements.add(relatedElement);
        }

        when(openMetadataStore.getRelatedMetadataElements(eq(elementGUID), anyInt(), relationshipTypeName == null ? nullable(String.class) : eq(relationshipTypeName), anyInt(), anyInt())).thenAnswer(
                invocation -> getPage(relatedElements, invocation.getArgument(3), invocation.getArgument(4)));

        when(openMetadataStore.getRelatedMetadataElements(eq(elementGUID), anyInt(), relationshipTypeName == null ? nullable(String.class) : eq(relationshipTypeName), any(QueryOptions.class))).thenAnswer(invocation ->
        {
            QueryOptions queryOptions = invocation.getArgument(3);

            assertTrue(queryOptions.getForLineage(), "Archived elements are only returned to a lineage request.");

            return getPage(relatedElements, queryOptions.getStartFrom(), queryOptions.getPageSize());
        });
    }


    private RelatedMetadataElementList getPage(List<RelatedMetadataElement> relatedElements, int startFrom, int pageSize)
    {
        int end = pageSize == 0 ? relatedElements.size() : Math.min(startFrom + pageSize, relatedElements.size());

        if (startFrom >= relatedElements.size())
        {
            return null;
        }

        RelatedMetadataElementList page = new RelatedMetadataElementList();

        page.setElementList(relatedElements.subList(startFrom, end));

        return page;
    }


    private OpenMetadataElement element(String guid, String typeName, String anchorGUID, String externalSourceGUID)
    {
        OpenMetadataElement element = new OpenMetadataElement();
        ElementType         type    = new ElementType();
        ElementOrigin       origin  = new ElementOrigin();

        type.setTypeName(typeName);
        type.setSuperTypeNames(new ArrayList<>());
        element.setElementGUID(guid);
        element.setType(type);

        if (externalSourceGUID != null)
        {
            origin.setOriginCategory(ElementOriginCategory.EXTERNAL_SOURCE);
            origin.setHomeMetadataCollectionId(externalSourceGUID);
            origin.setHomeMetadataCollectionName(externalSourceGUID + "-name");
        }
        else
        {
            origin.setOriginCategory(ElementOriginCategory.LOCAL_COHORT);
        }

        element.setOrigin(origin);

        if (anchorGUID != null)
        {
            AttachedClassification anchors = new AttachedClassification();

            anchors.setClassificationName(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName);
            anchors.setClassificationProperties(propertyHelper.addStringProperty(null, OpenMetadataProperty.ANCHOR_GUID.name, anchorGUID));
            element.setClassifications(List.of(anchors));
        }

        return element;
    }


    private OpenMetadataElement classified(OpenMetadataType    classificationType,
                                           OpenMetadataElement element)
    {
        AttachedClassification classification = new AttachedClassification();

        classification.setClassificationName(classificationType.typeName);

        List<AttachedClassification> classifications = new ArrayList<>(element.getClassifications());

        classifications.add(classification);
        element.setClassifications(classifications);

        return element;
    }


    private void runService() throws Exception
    {
        DeleteAssetGovernanceActionConnector connector = new DeleteAssetGovernanceActionConnector();

        connector.initialize("test-instance", new Connection());
        connector.setGovernanceContext(governanceContext);
        connector.start();
    }
}
