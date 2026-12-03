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
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstancePropertyValue;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.PrimitivePropertyValue;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.ClassificationCondition;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyComparisonOperator;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.PropertyCondition;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchClassifications;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search.SearchProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.PrimitiveDefCategory;

import java.util.ArrayList;
import java.util.List;

/**
 * ContentRelevanceFilter supports the skipContentRelevanceClasses query option.  A caller uses this option to
 * leave out the elements that have a ContentRelevance classification with one of the listed relevance classes -
 * for example, scratch and intermediate files.  This class builds the classification conditions that hide those
 * elements in the repository's query, the conditions that count what was hidden, and the check that is applied to
 * the elements that the repository returns.
 * <br><br>
 * Elements that have no ContentRelevance classification are never hidden.
 */
public class ContentRelevanceFilter
{
    private static final PropertyHelper propertyHelper = new PropertyHelper();


    /**
     * Private constructor - this class only has static methods.
     */
    private ContentRelevanceFilter()
    {
    }


    /**
     * Return the content relevance classes that the caller has asked to leave out.
     *
     * @param queryOptions options from the caller
     * @return list of relevance classes, or null if nothing is to be hidden
     */
    public static List<String> getSkippedRelevanceClasses(QueryOptions queryOptions)
    {
        if ((queryOptions == null) || (queryOptions.getSkipContentRelevanceClasses() == null))
        {
            return null;
        }

        List<String> relevanceClasses = new ArrayList<>();

        for (String relevanceClass : queryOptions.getSkipContentRelevanceClasses())
        {
            if ((relevanceClass != null) && (! relevanceClass.isBlank()) && (! relevanceClasses.contains(relevanceClass.trim())))
            {
                relevanceClasses.add(relevanceClass.trim());
            }
        }

        if (relevanceClasses.isEmpty())
        {
            return null;
        }

        return relevanceClasses;
    }


    /**
     * Add conditions to a classification search so that the repository leaves out the elements with the listed
     * relevance classes.  A classification search has a single match criteria, and so the conditions can only be
     * added when the search is empty, or is already a "must have none of these" search.  Otherwise, the search is
     * returned unchanged and the caller relies on isHidden() to remove the elements from each page of results.
     *
     * @param suppliedSearchClassifications classification search built so far, or null
     * @param relevanceClasses relevance classes to leave out
     * @return classification search to pass to the repository
     */
    public static SearchClassifications addExclusion(SearchClassifications suppliedSearchClassifications,
                                                     List<String>          relevanceClasses)
    {
        if ((relevanceClasses == null) || (relevanceClasses.isEmpty()))
        {
            return suppliedSearchClassifications;
        }

        List<ClassificationCondition> classificationConditions = new ArrayList<>();

        if ((suppliedSearchClassifications != null) &&
            (suppliedSearchClassifications.getConditions() != null) &&
            (! suppliedSearchClassifications.getConditions().isEmpty()))
        {
            if (suppliedSearchClassifications.getMatchCriteria() != MatchCriteria.NONE)
            {
                return suppliedSearchClassifications;
            }

            classificationConditions.addAll(suppliedSearchClassifications.getConditions());
        }

        for (String relevanceClass : relevanceClasses)
        {
            classificationConditions.add(getRelevanceClassCondition(relevanceClass));
        }

        SearchClassifications searchClassifications = new SearchClassifications();

        searchClassifications.setConditions(classificationConditions);
        searchClassifications.setMatchCriteria(MatchCriteria.NONE);

        return searchClassifications;
    }


    /**
     * Return the classification search that counts the elements with a particular relevance class.  The
     * caller's own "must have all of these" classification conditions are kept, so that the count is of the
     * elements that would have been returned.  A "must have none of these" (or "any of these") search cannot be
     * combined with it, and so in that case the count is of all the elements that match the rest of the query
     * and have the relevance class.
     *
     * @param suppliedSearchClassifications classification search from the caller, before any exclusion was added
     * @param relevanceClass relevance class to count
     * @return classification search to pass to the repository
     */
    public static SearchClassifications getCountSearch(SearchClassifications suppliedSearchClassifications,
                                                       String                relevanceClass)
    {
        List<ClassificationCondition> classificationConditions = new ArrayList<>();

        if ((suppliedSearchClassifications != null) &&
            (suppliedSearchClassifications.getConditions() != null) &&
            ((suppliedSearchClassifications.getMatchCriteria() == null) ||
             (suppliedSearchClassifications.getMatchCriteria() == MatchCriteria.ALL)))
        {
            classificationConditions.addAll(suppliedSearchClassifications.getConditions());
        }

        classificationConditions.add(getRelevanceClassCondition(relevanceClass));

        SearchClassifications searchClassifications = new SearchClassifications();

        searchClassifications.setConditions(classificationConditions);
        searchClassifications.setMatchCriteria(MatchCriteria.ALL);

        return searchClassifications;
    }


    /**
     * Is this element one that the caller asked to leave out?
     *
     * @param element element returned by the repository
     * @param relevanceClasses relevance classes to leave out
     * @return true if the element has a ContentRelevance classification with one of the relevance classes
     */
    public static boolean isHidden(OpenMetadataElement element,
                                   List<String>        relevanceClasses)
    {
        return (getHiddenRelevanceClass(element, relevanceClasses) != null);
    }


    /**
     * Return the relevance class that hides this element.
     *
     * @param element element returned by the repository
     * @param relevanceClasses relevance classes to leave out
     * @return the element's relevance class if it is one of those to leave out; otherwise null
     */
    public static String getHiddenRelevanceClass(OpenMetadataElement element,
                                                 List<String>        relevanceClasses)
    {
        if ((element == null) || (relevanceClasses == null))
        {
            return null;
        }

        AttachedClassification classification = propertyHelper.getClassification(element, OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION.typeName);

        if (classification == null)
        {
            return null;
        }

        String relevanceClass = propertyHelper.getStringProperty(ContentRelevanceFilter.class.getName(),
                                                                 OpenMetadataProperty.RELEVANCE_CLASS.name,
                                                                 classification.getClassificationProperties(),
                                                                 "getHiddenRelevanceClass");

        if ((relevanceClass != null) && (relevanceClasses.contains(relevanceClass)))
        {
            return relevanceClass;
        }

        return null;
    }


    /**
     * Remove the entities that the caller asked to leave out from a page of results.
     *
     * @param entities entities returned by the repository (may be null)
     * @param relevanceClasses relevance classes to leave out (may be null)
     * @return the entities that are not hidden; null if the repository returned null
     */
    public static List<EntityDetail> removeHiddenEntities(List<EntityDetail> entities,
                                                          List<String>       relevanceClasses)
    {
        if ((entities == null) || (relevanceClasses == null))
        {
            return entities;
        }

        List<EntityDetail> visibleEntities = new ArrayList<>();

        for (EntityDetail entity : entities)
        {
            if ((entity != null) && (! isHidden(entity, relevanceClasses)))
            {
                visibleEntities.add(entity);
            }
        }

        return visibleEntities;
    }


    /**
     * Is this entity one that the caller asked to leave out?
     *
     * @param entity entity returned by the repository
     * @param relevanceClasses relevance classes to leave out
     * @return true if the entity has a ContentRelevance classification with one of the relevance classes
     */
    public static boolean isHidden(EntityDetail entity,
                                   List<String> relevanceClasses)
    {
        if ((entity == null) || (relevanceClasses == null) || (entity.getClassifications() == null))
        {
            return false;
        }

        for (Classification classification : entity.getClassifications())
        {
            if ((classification != null) &&
                (OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION.typeName.equals(classification.getName())) &&
                (classification.getProperties() != null))
            {
                InstancePropertyValue propertyValue = classification.getProperties().getPropertyValue(OpenMetadataProperty.RELEVANCE_CLASS.name);

                if ((propertyValue instanceof PrimitivePropertyValue primitivePropertyValue) &&
                    (primitivePropertyValue.getPrimitiveValue() != null) &&
                    (relevanceClasses.contains(primitivePropertyValue.getPrimitiveValue().toString())))
                {
                    return true;
                }
            }
        }

        return false;
    }


    /**
     * Build the condition that matches a ContentRelevance classification with a particular relevance class.
     *
     * @param relevanceClass relevance class to match
     * @return classification condition
     */
    private static ClassificationCondition getRelevanceClassCondition(String relevanceClass)
    {
        PrimitivePropertyValue propertyValue = new PrimitivePropertyValue();

        propertyValue.setPrimitiveDefCategory(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING);
        propertyValue.setPrimitiveValue(relevanceClass);
        propertyValue.setTypeName(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING.getName());
        propertyValue.setTypeGUID(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING.getGUID());

        PropertyCondition propertyCondition = new PropertyCondition();

        propertyCondition.setProperty(OpenMetadataProperty.RELEVANCE_CLASS.name);
        propertyCondition.setOperator(PropertyComparisonOperator.EQ);
        propertyCondition.setValue(propertyValue);

        List<PropertyCondition> propertyConditions = new ArrayList<>();

        propertyConditions.add(propertyCondition);

        SearchProperties matchProperties = new SearchProperties();

        matchProperties.setMatchCriteria(MatchCriteria.ALL);
        matchProperties.setConditions(propertyConditions);

        ClassificationCondition classificationCondition = new ClassificationCondition();

        classificationCondition.setName(OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION.typeName);
        classificationCondition.setMatchProperties(matchProperties);

        return classificationCondition;
    }
}
