/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.handlers;

import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementClassification;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementHeader;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.MetadataElementSummary;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ContentRelevanceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.mockito.Mockito.mock;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * The lineage walk leaves out the elements that the caller's classification filters exclude - for example,
 * results that have been superseded.
 */
public class AssetHandlerLineageElementFilterTest
{
    private final AssetHandler handler = new AssetHandler("testServer", null, "testService", mock(OpenMetadataClient.class));


    /**
     * Default constructor
     */
    public AssetHandlerLineageElementFilterTest()
    {
    }


    /**
     * Build an element with classifications.
     *
     * @param classificationNames names of its classifications
     * @return element
     */
    private MetadataElementSummary element(String... classificationNames)
    {
        MetadataElementSummary element = new MetadataElementSummary();
        ElementHeader          header  = new ElementHeader();

        header.setGUID("element-guid");

        if (classificationNames.length > 0)
        {
            List<ElementClassification> classifications = new java.util.ArrayList<>();

            for (String classificationName : classificationNames)
            {
                ElementClassification classification = new ElementClassification();

                classification.setClassificationName(classificationName);
                classifications.add(classification);
            }

            header.setOtherClassifications(classifications);
        }

        element.setElementHeader(header);

        return element;
    }


    /**
     * Without classification filters, every element is included.
     */
    @Test public void testNoFilter()
    {
        assertTrue(handler.isRequestedLineageElement(element(OpenMetadataType.SUPERSEDED_CLASSIFICATION.typeName), null));
        assertTrue(handler.isRequestedLineageElement(element(OpenMetadataType.SUPERSEDED_CLASSIFICATION.typeName), new QueryOptions()));
        assertTrue(handler.isRequestedLineageElement(null, new QueryOptions()));
    }


    /**
     * An element with a classification that the caller asked to skip is left out.
     */
    @Test public void testSkipSuperseded()
    {
        QueryOptions queryOptions = new QueryOptions();

        queryOptions.setSkipClassifiedElements(List.of(OpenMetadataType.SUPERSEDED_CLASSIFICATION.typeName));

        assertFalse(handler.isRequestedLineageElement(element(OpenMetadataType.SUPERSEDED_CLASSIFICATION.typeName), queryOptions));
        assertFalse(handler.isRequestedLineageElement(element("Other", OpenMetadataType.SUPERSEDED_CLASSIFICATION.typeName), queryOptions));
        assertTrue(handler.isRequestedLineageElement(element("Other"), queryOptions));
        assertTrue(handler.isRequestedLineageElement(element(), queryOptions));
    }


    /**
     * An element without a classification that the caller asked for is left out.
     */
    @Test public void testIncludeOnly()
    {
        QueryOptions queryOptions = new QueryOptions();

        queryOptions.setIncludeOnlyClassifiedElements(List.of(OpenMetadataType.SUPERSEDED_CLASSIFICATION.typeName));

        assertTrue(handler.isRequestedLineageElement(element(OpenMetadataType.SUPERSEDED_CLASSIFICATION.typeName), queryOptions));
        assertFalse(handler.isRequestedLineageElement(element("Other"), queryOptions));
        assertFalse(handler.isRequestedLineageElement(element(), queryOptions));
    }


    private MetadataElementSummary relevantElement(String guid, String relevanceClass)
    {
        MetadataElementSummary element = new MetadataElementSummary();
        ElementHeader          header  = new ElementHeader();

        header.setGUID(guid);

        if (relevanceClass != null)
        {
            ContentRelevanceProperties properties = new ContentRelevanceProperties();

            properties.setRelevanceClass(relevanceClass);

            ElementClassification classification = new ElementClassification();

            classification.setClassificationName(OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION.typeName);
            classification.setClassificationProperties(properties);

            header.setOtherClassifications(new java.util.ArrayList<>(List.of(classification)));
        }

        element.setElementHeader(header);

        return element;
    }


    @Test public void testSkipContentRelevanceClasses()
    {
        QueryOptions queryOptions = new QueryOptions();

        queryOptions.setSkipContentRelevanceClasses(List.of("scratch", "intermediate", "archive"));

        Map<String, Set<String>> hiddenElements = new HashMap<>();

        assertTrue(handler.isHiddenLineageElement(relevantElement("guid-1", "scratch"), queryOptions, hiddenElements));
        assertTrue(handler.isHiddenLineageElement(relevantElement("guid-1", "scratch"), queryOptions, hiddenElements));
        assertTrue(handler.isHiddenLineageElement(relevantElement("guid-2", "scratch"), queryOptions, hiddenElements));
        assertTrue(handler.isHiddenLineageElement(relevantElement("guid-3", "intermediate"), queryOptions, hiddenElements));
        assertFalse(handler.isHiddenLineageElement(relevantElement("guid-4", "primary"), queryOptions, hiddenElements));
        assertFalse(handler.isHiddenLineageElement(relevantElement("guid-5", null), queryOptions, hiddenElements));
        assertFalse(handler.isHiddenLineageElement(null, queryOptions, hiddenElements));

        /*
         * Each hidden element is counted once, and a class that hid nothing is reported as zero.
         */
        Map<String, Long> hiddenElementCounts = handler.getHiddenLineageElementCounts(queryOptions, hiddenElements);

        assertEquals(hiddenElementCounts.size(), 3);
        assertEquals(hiddenElementCounts.get("scratch"), Long.valueOf(2));
        assertEquals(hiddenElementCounts.get("intermediate"), Long.valueOf(1));
        assertEquals(hiddenElementCounts.get("archive"), Long.valueOf(0));
    }


    @Test public void testNothingHiddenWithoutTheOption()
    {
        Map<String, Set<String>> hiddenElements = new HashMap<>();

        assertFalse(handler.isHiddenLineageElement(relevantElement("guid-1", "scratch"), new QueryOptions(), hiddenElements));
        assertFalse(handler.isHiddenLineageElement(relevantElement("guid-1", "scratch"), null, hiddenElements));
        assertTrue(hiddenElements.isEmpty());
        assertNull(handler.getHiddenLineageElementCounts(new QueryOptions(), hiddenElements));
    }
}
