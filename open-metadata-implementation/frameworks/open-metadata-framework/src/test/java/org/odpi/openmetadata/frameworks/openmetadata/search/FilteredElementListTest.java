/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.search;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ClassificationBeanProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ContentRelevanceProperties;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * Tests the list that carries the hidden element counts with a page of search results, and the JSON form of
 * the ContentRelevance classification and the query option.
 */
public class FilteredElementListTest
{
    private final ObjectMapper objectMapper = new ObjectMapper();


    /**
     * Default constructor
     */
    public FilteredElementListTest()
    {
    }


    @Test public void testCountsCarriedWithTheList()
    {
        List<String> results = new FilteredElementList<>(List.of("a", "b"), Map.of("scratch", 3L, "archive", 0L));

        assertEquals(results.size(), 2);
        assertEquals(FilteredElementList.getHiddenElementCounts(results), Map.of("archive", 0L, "scratch", 3L));
        assertNull(FilteredElementList.getHiddenElementCounts(new ArrayList<>(results)));
        assertNull(FilteredElementList.getHiddenElementCounts(null));
    }


    @Test public void testNullPageIsAnEmptyPage()
    {
        List<String> results = new FilteredElementList<>(null, Map.of("scratch", 3L));

        assertTrue(results.isEmpty());
        assertEquals(FilteredElementList.getHiddenElementCounts(results).get("scratch"), Long.valueOf(3));
    }


    @Test public void testListIsWrittenAsAPlainArray() throws Exception
    {
        List<String> results = new FilteredElementList<>(List.of("a", "b"), Map.of("scratch", 3L));

        assertEquals(objectMapper.writeValueAsString(results), "[\"a\",\"b\"]");
    }


    @Test public void testContentRelevanceBeanRoundTrip() throws Exception
    {
        ContentRelevanceProperties properties = new ContentRelevanceProperties();

        properties.setRelevanceClass("scratch");
        properties.setBasis("contentRelevanceRule: 10-scratch-files");
        properties.setConfidence(90);

        String json = objectMapper.writeValueAsString(properties);

        assertTrue(json.contains("\"class\":\"ContentRelevanceProperties\""), json);

        ClassificationBeanProperties restored = objectMapper.readValue(json, ClassificationBeanProperties.class);

        assertEquals(restored, properties);
    }


    @Test public void testQueryOptionRoundTrip() throws Exception
    {
        QueryOptions queryOptions = new QueryOptions();

        queryOptions.setSkipContentRelevanceClasses(List.of("scratch", "intermediate"));

        QueryOptions restored = objectMapper.readValue(objectMapper.writeValueAsString(queryOptions), QueryOptions.class);

        assertEquals(restored.getSkipContentRelevanceClasses(), List.of("scratch", "intermediate"));
        assertEquals(new QueryOptions(queryOptions).getSkipContentRelevanceClasses(), List.of("scratch", "intermediate"));
    }
}
