/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworkservices.omf.handlers;

import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.MatchCriteria;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.PrimitivePropertyValue;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.ClassificationCondition;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchClassifications;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;

/**
 * Tests the classification conditions and element check behind the skipContentRelevanceClasses query option.
 */
public class ContentRelevanceFilterTest
{
    private final PropertyHelper propertyHelper = new PropertyHelper();


    /**
     * Default constructor
     */
    public ContentRelevanceFilterTest()
    {
    }


    private OpenMetadataElement element(String relevanceClass)
    {
        OpenMetadataElement element = new OpenMetadataElement();

        if (relevanceClass != null)
        {
            AttachedClassification classification = new AttachedClassification();

            classification.setClassificationName(OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION.typeName);
            classification.setClassificationProperties(propertyHelper.addStringProperty(null,
                                                                                        OpenMetadataProperty.RELEVANCE_CLASS.name,
                                                                                        relevanceClass));

            element.setClassifications(new ArrayList<>(List.of(classification)));
        }

        return element;
    }


    private SearchClassifications search(MatchCriteria matchCriteria, String... classificationNames)
    {
        List<ClassificationCondition> conditions = new ArrayList<>();

        for (String classificationName : classificationNames)
        {
            ClassificationCondition condition = new ClassificationCondition();

            condition.setName(classificationName);
            conditions.add(condition);
        }

        SearchClassifications searchClassifications = new SearchClassifications();

        searchClassifications.setConditions(conditions);
        searchClassifications.setMatchCriteria(matchCriteria);

        return searchClassifications;
    }


    private String relevanceClassOf(ClassificationCondition condition)
    {
        assertEquals(condition.getName(), OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION.typeName);
        assertEquals(condition.getMatchProperties().getConditions().size(), 1);
        assertEquals(condition.getMatchProperties().getConditions().get(0).getProperty(), OpenMetadataProperty.RELEVANCE_CLASS.name);

        return ((PrimitivePropertyValue) condition.getMatchProperties().getConditions().get(0).getValue()).getPrimitiveValue().toString();
    }


    @Test public void testSkippedRelevanceClasses()
    {
        QueryOptions queryOptions = new QueryOptions();

        assertNull(ContentRelevanceFilter.getSkippedRelevanceClasses(null));
        assertNull(ContentRelevanceFilter.getSkippedRelevanceClasses(queryOptions));

        queryOptions.setSkipContentRelevanceClasses(Arrays.asList(null, " ", ""));
        assertNull(ContentRelevanceFilter.getSkippedRelevanceClasses(queryOptions));

        queryOptions.setSkipContentRelevanceClasses(Arrays.asList("scratch", null, " scratch ", "archive"));
        assertEquals(ContentRelevanceFilter.getSkippedRelevanceClasses(queryOptions), List.of("scratch", "archive"));
    }


    @Test public void testExclusionAddedToEmptySearch()
    {
        SearchClassifications searchClassifications = ContentRelevanceFilter.addExclusion(null, List.of("scratch", "archive"));

        assertEquals(searchClassifications.getMatchCriteria(), MatchCriteria.NONE);
        assertEquals(searchClassifications.getConditions().size(), 2);
        assertEquals(relevanceClassOf(searchClassifications.getConditions().get(0)), "scratch");
        assertEquals(relevanceClassOf(searchClassifications.getConditions().get(1)), "archive");
    }


    @Test public void testExclusionAddedToMustNotHaveSearch()
    {
        SearchClassifications supplied = search(MatchCriteria.NONE, "Memento");

        SearchClassifications searchClassifications = ContentRelevanceFilter.addExclusion(supplied, List.of("scratch"));

        assertEquals(searchClassifications.getMatchCriteria(), MatchCriteria.NONE);
        assertEquals(searchClassifications.getConditions().size(), 2);
        assertEquals(searchClassifications.getConditions().get(0).getName(), "Memento");
        assertEquals(relevanceClassOf(searchClassifications.getConditions().get(1)), "scratch");

        /*
         * The supplied search is not changed - it is used again for the counts.
         */
        assertEquals(supplied.getConditions().size(), 1);
    }


    @Test public void testExclusionLeftToTheElementCheckForMustHaveSearch()
    {
        SearchClassifications supplied = search(MatchCriteria.ALL, "Anchors");

        assertSame(ContentRelevanceFilter.addExclusion(supplied, List.of("scratch")), supplied);
        assertSame(ContentRelevanceFilter.addExclusion(supplied, null), supplied);
    }


    @Test public void testCountSearch()
    {
        SearchClassifications countSearch = ContentRelevanceFilter.getCountSearch(null, "scratch");

        assertEquals(countSearch.getMatchCriteria(), MatchCriteria.ALL);
        assertEquals(countSearch.getConditions().size(), 1);
        assertEquals(relevanceClassOf(countSearch.getConditions().get(0)), "scratch");

        /*
         * The caller's must-have conditions are kept.
         */
        countSearch = ContentRelevanceFilter.getCountSearch(search(MatchCriteria.ALL, "Anchors"), "scratch");

        assertEquals(countSearch.getMatchCriteria(), MatchCriteria.ALL);
        assertEquals(countSearch.getConditions().size(), 2);
        assertEquals(countSearch.getConditions().get(0).getName(), "Anchors");

        /*
         * Must-not-have conditions can not be combined with the count.
         */
        countSearch = ContentRelevanceFilter.getCountSearch(search(MatchCriteria.NONE, "Memento"), "scratch");

        assertEquals(countSearch.getMatchCriteria(), MatchCriteria.ALL);
        assertEquals(countSearch.getConditions().size(), 1);
    }


    @Test public void testIsHidden()
    {
        List<String> skipped = List.of("scratch", "archive");

        assertTrue(ContentRelevanceFilter.isHidden(element("scratch"), skipped));
        assertTrue(ContentRelevanceFilter.isHidden(element("archive"), skipped));
        assertFalse(ContentRelevanceFilter.isHidden(element("primary"), skipped));
        assertFalse(ContentRelevanceFilter.isHidden(element(null), skipped));
        assertFalse(ContentRelevanceFilter.isHidden(element("scratch"), null));
        assertFalse(ContentRelevanceFilter.isHidden((OpenMetadataElement) null, skipped));
        assertEquals(ContentRelevanceFilter.getHiddenRelevanceClass(element("archive"), skipped), "archive");
    }
}
