/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.governancecontext;

import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.enums.OpenMetadataClassificationPurpose;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.search.ArrayTypePropertyValue;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.EnumTypePropertyValue;
import org.odpi.openmetadata.frameworks.openmetadata.search.GetOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.MapTypePropertyValue;
import org.odpi.openmetadata.frameworks.openmetadata.search.PrimitiveTypeCategory;
import org.odpi.openmetadata.frameworks.openmetadata.search.PrimitiveTypePropertyValue;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyValue;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.StructTypePropertyValue;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * GovernanceContextBundleBuilder reads the governance context of an element as it was at a point in time and
 * writes it as a canonical bundle with a fingerprint.  The bundle covers:
 * <ul>
 *     <li>the element's identity (unique identifier, type and qualified name);</li>
 *     <li>its governance classifications - the classifications whose purpose is governance, plus its governance
 *     zones;</li>
 *     <li>the glossary terms, data value specifications (such as data classes) and valid values assigned to it;</li>
 *     <li>the governance definitions that govern it, and its licenses and certifications;</li>
 *     <li>the agreements that it is an item of, with the contracts linked to each agreement;</li>
 *     <li>its external references; and</li>
 *     <li>the same for each schema attribute in its schema.</li>
 * </ul>
 * Everything is read with the same asOfTime and effective time, so the bundle for a time in the past is the
 * same whenever it is requested - unless the history itself has been restated.
 */
public class GovernanceContextBundleBuilder
{
    /**
     * The name and version of the layout of the canonical bundle.  It is part of the bundle, so a change to
     * the layout changes the fingerprint.
     */
    public static final String BUNDLE_FORMAT = "egeria-governance-context/1";

    private static final int pageSize = 100;

    private final OpenMetadataClient  openMetadataClient;
    private final CanonicalJSONWriter canonicalJSONWriter = new CanonicalJSONWriter();

    /*
     * The relationships that link an element to its governance context, and the end of the relationship that
     * the governed element is found at.
     */
    private record GovernanceLink(String relationshipTypeName, int governedElementEnd) {}

    private static final List<GovernanceLink> governanceLinks = List.of(
            new GovernanceLink(OpenMetadataType.SEMANTIC_ASSIGNMENT_RELATIONSHIP.typeName, 1),
            new GovernanceLink(OpenMetadataType.DATA_VALUE_DEFINITION_RELATIONSHIP.typeName, 1),
            new GovernanceLink(OpenMetadataType.VALID_VALUES_ASSIGNMENT_RELATIONSHIP.typeName, 1),
            new GovernanceLink(OpenMetadataType.GOVERNED_BY_RELATIONSHIP.typeName, 2),
            new GovernanceLink(OpenMetadataType.LICENSE_RELATIONSHIP.typeName, 1),
            new GovernanceLink(OpenMetadataType.CERTIFICATION_RELATIONSHIP.typeName, 1),
            new GovernanceLink(OpenMetadataType.AGREEMENT_ITEM_RELATIONSHIP.typeName, 2),
            new GovernanceLink(OpenMetadataType.EXTERNAL_REFERENCE_LINK_RELATIONSHIP.typeName, 1));

    /*
     * The governance classifications.
     */
    private static final Set<String> governanceClassificationNames = new HashSet<>();

    static
    {
        for (OpenMetadataType openMetadataType : OpenMetadataType.values())
        {
            if (openMetadataType.classificationPurpose == OpenMetadataClassificationPurpose.GOVERNANCE)
            {
                governanceClassificationNames.add(openMetadataType.typeName);
            }
        }

        governanceClassificationNames.add(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName);
    }

    /*
     * Properties that record when the governance context was last checked, rather than what it is.  They change
     * without the governance context changing, so they are left out of the bundle.
     */
    private static final Set<String> volatilePropertyNames = Set.of(OpenMetadataProperty.LAST_VERIFIED_TIME.name,
                                                                    OpenMetadataProperty.LAST_VERIFIED_BY.name,
                                                                    OpenMetadataProperty.VERIFICATION_LEVEL.name);


    /**
     * Constructor
     *
     * @param openMetadataClient client used to read open metadata
     */
    public GovernanceContextBundleBuilder(OpenMetadataClient openMetadataClient)
    {
        this.openMetadataClient = openMetadataClient;
    }


    /**
     * Return the governance context bundle for an element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element
     * @param asOfTime the time to read the repository as of - null for now.  Supply a time to get a bundle that
     *                 can be reproduced later.
     * @param effectiveTime the time that the classifications and relationships must be effective at - null to
     *                      use the asOfTime
     * @return bundle
     * @throws InvalidParameterException the element is not known at the requested time
     * @throws UserNotAuthorizedException the user is not permitted to read the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public GovernanceContextBundle getGovernanceContextBundle(String userId,
                                                              String elementGUID,
                                                              Date   asOfTime,
                                                              Date   effectiveTime) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException
    {
        Date requestTime        = new Date();
        Date bundleAsOfTime     = (asOfTime != null) ? asOfTime : requestTime;
        Date bundleEffectiveTime = (effectiveTime != null) ? effectiveTime : bundleAsOfTime;

        GetOptions getOptions = new GetOptions();

        getOptions.setAsOfTime(asOfTime);
        getOptions.setEffectiveTime(bundleEffectiveTime);

        OpenMetadataElement element = openMetadataClient.getMetadataElementByGUID(userId, elementGUID, getOptions);

        Map<String, Object> content = new TreeMap<>();

        content.put("bundleFormat", BUNDLE_FORMAT);

        if (element != null)
        {
            content.put("element", this.getIdentity(element));
            content.put("classifications", this.getGovernanceClassifications(element));
            content.put("governanceRelationships", this.getGovernanceRelationships(userId, elementGUID, getOptions));
            content.put("schemaAttributes", this.getSchemaAttributes(userId, elementGUID, getOptions));
        }

        String canonicalBundle = canonicalJSONWriter.getCanonicalText(content);

        GovernanceContextBundle bundle = new GovernanceContextBundle();

        bundle.setElementGUID(elementGUID);
        bundle.setAsOfTime(bundleAsOfTime);
        bundle.setEffectiveTime(bundleEffectiveTime);
        bundle.setBundleFormat(BUNDLE_FORMAT);
        bundle.setFingerprintAlgorithm(CanonicalJSONWriter.FINGERPRINT_ALGORITHM);
        bundle.setFingerprint(canonicalJSONWriter.getFingerprint(canonicalBundle));
        bundle.setCanonicalBundle(canonicalBundle);

        return bundle;
    }


    /**
     * Return the governance context bundle for each of a list of elements.  The bundles are returned in the
     * order of the unique identifiers; a unique identifier that appears more than once has one bundle.
     *
     * @param userId calling user
     * @param elementGUIDs unique identifiers of the elements
     * @param asOfTime the time to read the repository as of - null for now
     * @param effectiveTime the time that the classifications and relationships must be effective at - null to
     *                      use the asOfTime
     * @return list of bundles
     * @throws InvalidParameterException one of the elements is not known at the requested time
     * @throws UserNotAuthorizedException the user is not permitted to read one of the elements
     * @throws PropertyServerException a problem accessing the metadata store
     */
    public List<GovernanceContextBundle> getGovernanceContextBundles(String       userId,
                                                                     List<String> elementGUIDs,
                                                                     Date         asOfTime,
                                                                     Date         effectiveTime) throws InvalidParameterException,
                                                                                                        UserNotAuthorizedException,
                                                                                                        PropertyServerException
    {
        List<GovernanceContextBundle> bundles = new ArrayList<>();

        if (elementGUIDs != null)
        {
            /*
             * One time is used for every bundle, so that the bundles describe the same moment.
             */
            Date bundleAsOfTime = (asOfTime != null) ? asOfTime : new Date();

            List<String> sortedGUIDs = new ArrayList<>(new HashSet<>(elementGUIDs));

            sortedGUIDs.remove(null);
            sortedGUIDs.sort(Comparator.naturalOrder());

            for (String elementGUID : sortedGUIDs)
            {
                bundles.add(this.getGovernanceContextBundle(userId, elementGUID, bundleAsOfTime, effectiveTime));
            }
        }

        return bundles;
    }


    /**
     * Return the identity of an element.
     *
     * @param element element
     * @return map
     */
    private Map<String, Object> getIdentity(OpenMetadataElement element)
    {
        Map<String, Object> identity = new TreeMap<>();

        identity.put("guid", element.getElementGUID());

        if (element.getType() != null)
        {
            identity.put("typeName", element.getType().getTypeName());
        }

        Map<String, Object> properties = this.getProperties(element.getElementProperties());

        if (properties != null)
        {
            identity.put("qualifiedName", properties.get(OpenMetadataProperty.QUALIFIED_NAME.name));
        }

        return identity;
    }


    /**
     * Return the description of a related element: its identity, properties and governance classifications.
     *
     * @param element element
     * @return map
     */
    private Map<String, Object> getRelatedElement(OpenMetadataElement element)
    {
        Map<String, Object> description = new TreeMap<>();

        description.put("guid", element.getElementGUID());

        if (element.getType() != null)
        {
            description.put("typeName", element.getType().getTypeName());
        }

        description.put("properties", this.getProperties(element.getElementProperties()));
        description.put("classifications", this.getGovernanceClassifications(element));

        return description;
    }


    /**
     * Return the governance classifications attached to an element, in name order.
     *
     * @param element element
     * @return list of maps
     */
    private List<Map<String, Object>> getGovernanceClassifications(OpenMetadataElement element)
    {
        List<Map<String, Object>> classifications = new ArrayList<>();

        if (element.getClassifications() != null)
        {
            for (AttachedClassification attachedClassification : element.getClassifications())
            {
                if ((attachedClassification != null) &&
                        (governanceClassificationNames.contains(attachedClassification.getClassificationName())))
                {
                    Map<String, Object> classification = new TreeMap<>();

                    classification.put("name", attachedClassification.getClassificationName());
                    classification.put("effectiveFrom", attachedClassification.getEffectiveFromTime());
                    classification.put("effectiveTo", attachedClassification.getEffectiveToTime());
                    classification.put("properties", this.getProperties(attachedClassification.getClassificationProperties()));

                    classifications.add(classification);
                }
            }
        }

        classifications.sort(Comparator.comparing(classification -> classification.get("name").toString()));

        return classifications;
    }


    /**
     * Return the relationships that link an element to its governance context, in the order of relationship
     * type, then the unique identifier of the related element, then the unique identifier of the relationship.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element
     * @param getOptions the times to read at
     * @return list of maps
     * @throws InvalidParameterException the element is not known at the requested time
     * @throws UserNotAuthorizedException the user is not permitted to read the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    private List<Map<String, Object>> getGovernanceRelationships(String     userId,
                                                                 String     elementGUID,
                                                                 GetOptions getOptions) throws InvalidParameterException,
                                                                                               UserNotAuthorizedException,
                                                                                               PropertyServerException
    {
        List<Map<String, Object>> relationships = new ArrayList<>();

        for (GovernanceLink governanceLink : governanceLinks)
        {
            for (RelatedMetadataElement relatedElement : this.getRelatedElements(userId,
                                                                                 elementGUID,
                                                                                 governanceLink.governedElementEnd(),
                                                                                 governanceLink.relationshipTypeName(),
                                                                                 getOptions))
            {
                Map<String, Object> relationship = this.getRelationship(governanceLink.relationshipTypeName(), relatedElement);

                if (OpenMetadataType.AGREEMENT_ITEM_RELATIONSHIP.typeName.equals(governanceLink.relationshipTypeName()))
                {
                    /*
                     * The contracts are linked to the agreement rather than to the elements it covers.
                     */
                    List<Map<String, Object>> contracts = new ArrayList<>();

                    for (RelatedMetadataElement contract : this.getRelatedElements(userId,
                                                                                   relatedElement.getElement().getElementGUID(),
                                                                                   1,
                                                                                   OpenMetadataType.CONTRACT_LINK_RELATIONSHIP.typeName,
                                                                                   getOptions))
                    {
                        contracts.add(this.getRelationship(OpenMetadataType.CONTRACT_LINK_RELATIONSHIP.typeName, contract));
                    }

                    this.sortRelationships(contracts);
                    relationship.put("contracts", contracts);
                }

                relationships.add(relationship);
            }
        }

        this.sortRelationships(relationships);

        return relationships;
    }


    /**
     * Return the description of a relationship and the element it leads to.
     *
     * @param relationshipTypeName type of the relationship
     * @param relatedElement relationship and related element
     * @return map
     */
    private Map<String, Object> getRelationship(String                 relationshipTypeName,
                                                RelatedMetadataElement relatedElement)
    {
        Map<String, Object> relationship = new TreeMap<>();

        relationship.put("relationshipType", relationshipTypeName);
        relationship.put("relationshipGUID", relatedElement.getRelationshipGUID());
        relationship.put("effectiveFrom", relatedElement.getEffectiveFromTime());
        relationship.put("effectiveTo", relatedElement.getEffectiveToTime());
        relationship.put("properties", this.getProperties(relatedElement.getRelationshipProperties()));
        relationship.put("relatedElement", this.getRelatedElement(relatedElement.getElement()));

        return relationship;
    }


    /**
     * Sort relationships by type, then the unique identifier of the related element, then the unique identifier
     * of the relationship.
     *
     * @param relationships list to sort
     */
    private void sortRelationships(List<Map<String, Object>> relationships)
    {
        relationships.sort(Comparator.comparing((Map<String, Object> relationship) -> this.getSortKey(relationship.get("relationshipType")))
                                     .thenComparing(relationship -> this.getSortKey(((Map<?, ?>) relationship.get("relatedElement")).get("guid")))
                                     .thenComparing(relationship -> this.getSortKey(relationship.get("relationshipGUID"))));
    }


    /**
     * Return a value to sort on.
     *
     * @param value value from the bundle
     * @return string - empty if the value is null
     */
    private String getSortKey(Object value)
    {
        return (value == null) ? "" : value.toString();
    }


    /**
     * Return the governance context of each schema attribute in the element's schema, in the order of the
     * attributes' unique identifiers.  The schema is found by following the Schema, AttributeForSchema and
     * NestedSchemaAttribute relationships from the element.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the element
     * @param getOptions the times to read at
     * @return list of maps
     * @throws InvalidParameterException the element is not known at the requested time
     * @throws UserNotAuthorizedException the user is not permitted to read the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    private List<Map<String, Object>> getSchemaAttributes(String     userId,
                                                          String     elementGUID,
                                                          GetOptions getOptions) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        final List<String> schemaRelationships = List.of(OpenMetadataType.SCHEMA_RELATIONSHIP.typeName,
                                                         OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName,
                                                         OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName);

        List<Map<String, Object>> schemaAttributes = new ArrayList<>();
        Set<String>               visitedGUIDs     = new HashSet<>();
        Deque<String>             toVisit          = new ArrayDeque<>();

        visitedGUIDs.add(elementGUID);
        toVisit.add(elementGUID);

        while (! toVisit.isEmpty())
        {
            String parentGUID = toVisit.remove();

            for (String schemaRelationship : schemaRelationships)
            {
                for (RelatedMetadataElement child : this.getRelatedElements(userId, parentGUID, 1, schemaRelationship, getOptions))
                {
                    String childGUID = child.getElement().getElementGUID();

                    if (visitedGUIDs.add(childGUID))
                    {
                        toVisit.add(childGUID);

                        if (! OpenMetadataType.SCHEMA_RELATIONSHIP.typeName.equals(schemaRelationship))
                        {
                            Map<String, Object> schemaAttribute = this.getIdentity(child.getElement());

                            schemaAttribute.put("classifications", this.getGovernanceClassifications(child.getElement()));
                            schemaAttribute.put("governanceRelationships", this.getGovernanceRelationships(userId, childGUID, getOptions));

                            schemaAttributes.add(schemaAttribute);
                        }
                    }
                }
            }
        }

        schemaAttributes.sort(Comparator.comparing(schemaAttribute -> this.getSortKey(schemaAttribute.get("guid"))));

        return schemaAttributes;
    }


    /**
     * Retrieve all the elements linked to an element by a type of relationship.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the starting element
     * @param startingAtEnd the end of the relationship that the starting element is at
     * @param relationshipTypeName type of relationship to follow
     * @param getOptions the times to read at
     * @return list of related elements - empty if there are none
     * @throws InvalidParameterException the element is not known at the requested time
     * @throws UserNotAuthorizedException the user is not permitted to read the element
     * @throws PropertyServerException a problem accessing the metadata store
     */
    private List<RelatedMetadataElement> getRelatedElements(String     userId,
                                                            String     elementGUID,
                                                            int        startingAtEnd,
                                                            String     relationshipTypeName,
                                                            GetOptions getOptions) throws InvalidParameterException,
                                                                                          UserNotAuthorizedException,
                                                                                          PropertyServerException
    {
        List<RelatedMetadataElement> results   = new ArrayList<>();
        int                          startFrom = 0;

        while (true)
        {
            QueryOptions queryOptions = new QueryOptions(getOptions);

            queryOptions.setStartFrom(startFrom);
            queryOptions.setPageSize(pageSize);

            RelatedMetadataElementList page = openMetadataClient.getRelatedMetadataElements(userId,
                                                                                           elementGUID,
                                                                                           startingAtEnd,
                                                                                           relationshipTypeName,
                                                                                           queryOptions);

            /*
             * A null list is the end of the results.  An empty list is a page where every element was
             * filtered out, so there may be more to come.
             */
            if ((page == null) || (page.getElementList() == null))
            {
                return results;
            }

            for (RelatedMetadataElement relatedElement : page.getElementList())
            {
                if ((relatedElement != null) && (relatedElement.getElement() != null))
                {
                    results.add(relatedElement);
                }
            }

            startFrom = startFrom + pageSize;
        }
    }


    /**
     * Convert a set of properties into a map of plain values, leaving out the properties that change without
     * the governance context changing.
     *
     * @param elementProperties properties
     * @return map, or null if there are no properties
     */
    private Map<String, Object> getProperties(ElementProperties elementProperties)
    {
        if ((elementProperties == null) || (elementProperties.getPropertyValueMap() == null))
        {
            return null;
        }

        Map<String, Object> properties = new TreeMap<>();

        for (Map.Entry<String, PropertyValue> property : elementProperties.getPropertyValueMap().entrySet())
        {
            if (! volatilePropertyNames.contains(property.getKey()))
            {
                Object value = this.getValue(property.getValue());

                if (value != null)
                {
                    properties.put(property.getKey(), value);
                }
            }
        }

        return properties;
    }


    /**
     * Convert a property value into a plain value: a date becomes a Date, an enum its symbolic name, an array
     * a list in index order, and a map or struct a map.
     *
     * @param propertyValue value to convert
     * @return plain value, or null
     */
    private Object getValue(PropertyValue propertyValue)
    {
        if (propertyValue instanceof PrimitiveTypePropertyValue primitiveTypePropertyValue)
        {
            Object primitiveValue = primitiveTypePropertyValue.getPrimitiveValue();

            if ((primitiveTypePropertyValue.getPrimitiveTypeCategory() == PrimitiveTypeCategory.OM_PRIMITIVE_TYPE_DATE) &&
                    (primitiveValue instanceof Number number))
            {
                return new Date(number.longValue());
            }

            return primitiveValue;
        }
        else if (propertyValue instanceof EnumTypePropertyValue enumTypePropertyValue)
        {
            return enumTypePropertyValue.getSymbolicName();
        }
        else if (propertyValue instanceof ArrayTypePropertyValue arrayTypePropertyValue)
        {
            List<Object> arrayValues = new ArrayList<>();

            if ((arrayTypePropertyValue.getArrayValues() != null) &&
                    (arrayTypePropertyValue.getArrayValues().getPropertyValueMap() != null))
            {
                Map<String, PropertyValue> members = arrayTypePropertyValue.getArrayValues().getPropertyValueMap();
                List<String>               indexes = new ArrayList<>(members.keySet());

                indexes.sort(Comparator.comparingLong(this::getArrayIndex).thenComparing(Comparator.naturalOrder()));

                for (String index : indexes)
                {
                    Object member = this.getValue(members.get(index));

                    if (member != null)
                    {
                        arrayValues.add(member);
                    }
                }
            }

            return arrayValues;
        }
        else if (propertyValue instanceof MapTypePropertyValue mapTypePropertyValue)
        {
            return this.getProperties(mapTypePropertyValue.getMapValues());
        }
        else if (propertyValue instanceof StructTypePropertyValue structTypePropertyValue)
        {
            return this.getProperties(structTypePropertyValue.getAttributes());
        }

        return null;
    }


    /**
     * Return the position of a member of an array from its key.
     *
     * @param index key
     * @return position - or the largest value if the key is not a number
     */
    private long getArrayIndex(String index)
    {
        try
        {
            return Long.parseLong(index);
        }
        catch (NumberFormatException error)
        {
            return Long.MAX_VALUE;
        }
    }
}
