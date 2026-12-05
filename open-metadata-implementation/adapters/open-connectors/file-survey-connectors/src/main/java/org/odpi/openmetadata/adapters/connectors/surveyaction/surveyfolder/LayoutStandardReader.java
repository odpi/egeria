/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.DirectoryLayout;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.PathSegment;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * LayoutStandardReader retrieves the layout standard for a directory from open metadata.
 * <ul>
 *     <li>The LayoutStandardRule is linked to the directory's FileFolder with GovernedBy.</li>
 *     <li>The DirectorySchemaType is linked to the FileFolder with Schema.  If the folder has none, the
 *     DirectorySchemaType that the rule is ImplementedBy is used, so that one layout can be shared by many
 *     directories.</li>
 *     <li>The PathSegmentAttributes are linked to the DirectorySchemaType with AttributeForSchema, and to
 *     each other with NestedSchemaAttribute.</li>
 * </ul>
 */
public class LayoutStandardReader
{
    private final OpenMetadataStore openMetadataStore;
    private final String            serviceName;
    private final PropertyHelper    propertyHelper = new PropertyHelper();


    /**
     * Constructor.
     *
     * @param openMetadataStore access to open metadata
     * @param serviceName name of the calling service, for messages
     */
    public LayoutStandardReader(OpenMetadataStore openMetadataStore,
                                String            serviceName)
    {
        this.openMetadataStore = openMetadataStore;
        this.serviceName       = serviceName;
    }


    /**
     * Retrieve the layout standard for a directory.
     *
     * @param folderGUID unique identifier of the FileFolder for the directory
     * @return layout standard, or null if the directory has no layout
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     * @throws IllegalArgumentException one of the path segments has a name pattern that is not valid
     */
    public LayoutStandard getLayoutStandard(String folderGUID) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException
    {
        final String methodName = "getLayoutStandard";

        /*
         * The folder is at end 1 of GovernedBy and the rule is at end 2.
         */
        OpenMetadataElement rule = this.getFirstRelatedElement(folderGUID,
                                                               1,
                                                               OpenMetadataType.GOVERNED_BY_RELATIONSHIP.typeName,
                                                               OpenMetadataType.LAYOUT_STANDARD_RULE.typeName);

        /*
         * The folder is at end 1 of Schema.  The rule is at end 1 of ImplementedBy.
         */
        OpenMetadataElement schemaType = this.getFirstRelatedElement(folderGUID,
                                                                     1,
                                                                     OpenMetadataType.SCHEMA_RELATIONSHIP.typeName,
                                                                     OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName);

        if ((schemaType == null) && (rule != null))
        {
            schemaType = this.getFirstRelatedElement(rule.getElementGUID(),
                                                     1,
                                                     OpenMetadataType.IMPLEMENTED_BY_RELATIONSHIP.typeName,
                                                     OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName);
        }

        if (schemaType == null)
        {
            return null;
        }

        DirectoryLayout layout  = new DirectoryLayout();
        Set<String>     visited = new HashSet<>();

        this.addSegments(schemaType.getElementGUID(),
                         OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName,
                         layout.getSegments(),
                         visited);

        String ruleGUID          = null;
        String ruleQualifiedName = null;
        String enforcementMode   = null;

        if (rule != null)
        {
            ruleGUID          = rule.getElementGUID();
            ruleQualifiedName = propertyHelper.getStringProperty(serviceName,
                                                                 OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                 rule.getElementProperties(),
                                                                 methodName);
            enforcementMode   = propertyHelper.getStringProperty(serviceName,
                                                                 OpenMetadataProperty.ENFORCEMENT_MODE.name,
                                                                 rule.getElementProperties(),
                                                                 methodName);
        }

        return new LayoutStandard(layout,
                                  schemaType.getElementGUID(),
                                  propertyHelper.getStringProperty(serviceName,
                                                                   OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                   schemaType.getElementProperties(),
                                                                   methodName),
                                  ruleGUID,
                                  ruleQualifiedName,
                                  enforcementMode);
    }


    /**
     * Add the path segments linked to a schema type, or nested in another path segment.
     *
     * @param parentGUID unique identifier of the schema type or path segment
     * @param relationshipTypeName AttributeForSchema or NestedSchemaAttribute
     * @param segments list to add the segments to
     * @param visited unique identifiers of the path segments already added - so a loop in the metadata ends
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private void addSegments(String            parentGUID,
                             String            relationshipTypeName,
                             List<PathSegment> segments,
                             Set<String>       visited) throws InvalidParameterException,
                                                               PropertyServerException,
                                                               UserNotAuthorizedException
    {
        final String methodName = "addSegments";

        /*
         * The repository returns the path segments in no particular order.  They are put in the order given by
         * the position on their relationship, and then by name, so that the same layout always reads the same.
         */
        List<PositionedSegment> positionedSegments = new ArrayList<>();

        for (RelatedMetadataElement relatedAttribute : this.getRelatedElements(parentGUID,
                                                                               1,
                                                                               relationshipTypeName,
                                                                               OpenMetadataType.PATH_SEGMENT_ATTRIBUTE.typeName))
        {
            OpenMetadataElement attribute = relatedAttribute.getElement();

            if (! visited.add(attribute.getElementGUID()))
            {
                continue;
            }

            int position = propertyHelper.getIntProperty(serviceName,
                                                         OpenMetadataProperty.POSITION.name,
                                                         relatedAttribute.getRelationshipProperties(),
                                                         methodName);

            String namePattern = propertyHelper.getStringProperty(serviceName,
                                                                  OpenMetadataProperty.NAME_PATTERN.name,
                                                                  attribute.getElementProperties(),
                                                                  methodName);
            String displayName = propertyHelper.getStringProperty(serviceName,
                                                                  OpenMetadataProperty.DISPLAY_NAME.name,
                                                                  attribute.getElementProperties(),
                                                                  methodName);

            if ((namePattern == null) || (namePattern.isBlank()))
            {
                /*
                 * A segment with no pattern expects a file or directory with its display name.
                 */
                namePattern = displayName;
            }

            PathSegment segment;

            try
            {
                segment = new PathSegment(propertyHelper.getStringProperty(serviceName,
                                                                           OpenMetadataProperty.SEGMENT_TYPE.name,
                                                                           attribute.getElementProperties(),
                                                                           methodName),
                                          namePattern);
            }
            catch (IllegalArgumentException error)
            {
                throw new IllegalArgumentException("Path segment " + displayName + " (" + attribute.getElementGUID() + "): " + error.getMessage(), error);
            }

            Boolean required = propertyHelper.getNullableBooleanProperty(serviceName,
                                                                         OpenMetadataProperty.REQUIRED.name,
                                                                         attribute.getElementProperties(),
                                                                         methodName);
            Boolean multiple = propertyHelper.getNullableBooleanProperty(serviceName,
                                                                         OpenMetadataProperty.MULTIPLE.name,
                                                                         attribute.getElementProperties(),
                                                                         methodName);

            /*
             * A segment is required, and may be matched once, unless it says otherwise.
             */
            segment.setRequired(! Boolean.FALSE.equals(required));
            segment.setMultiple(Boolean.TRUE.equals(multiple));
            segment.setArtifactRole(propertyHelper.getStringProperty(serviceName,
                                                                     OpenMetadataProperty.ARTIFACT_ROLE.name,
                                                                     attribute.getElementProperties(),
                                                                     methodName));
            positionedSegments.add(new PositionedSegment((position > 0) ? position : Integer.MAX_VALUE, segment));

            this.addSegments(attribute.getElementGUID(),
                             OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName,
                             segment.getChildren(),
                             visited);
        }

        positionedSegments.sort(Comparator.comparingInt(PositionedSegment::position)
                                          .thenComparing(positionedSegment -> positionedSegment.segment().getSegmentType())
                                          .thenComparing(positionedSegment -> positionedSegment.segment().getNamePattern()));

        for (PositionedSegment positionedSegment : positionedSegments)
        {
            segments.add(positionedSegment.segment());
        }
    }


    /**
     * A path segment with its position among the segments of its parent.
     *
     * @param position position from the relationship to the parent (the largest integer if it has none)
     * @param segment the path segment
     */
    private record PositionedSegment(int position, PathSegment segment)
    {
    }


    /**
     * Return the first element of a particular type that is linked to the starting element.
     *
     * @param startingGUID unique identifier of the starting element
     * @param startingAtEnd which end of the relationship the starting element is at
     * @param relationshipTypeName type of relationship to follow
     * @param elementTypeName type of element to return
     * @return element or null
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private OpenMetadataElement getFirstRelatedElement(String startingGUID,
                                                       int    startingAtEnd,
                                                       String relationshipTypeName,
                                                       String elementTypeName) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        List<RelatedMetadataElement> elements = this.getRelatedElements(startingGUID, startingAtEnd, relationshipTypeName, elementTypeName);

        if (elements.isEmpty())
        {
            return null;
        }

        return elements.get(0).getElement();
    }


    /**
     * Return all the elements of a particular type that are linked to the starting element.
     *
     * @param startingGUID unique identifier of the starting element
     * @param startingAtEnd which end of the relationship the starting element is at
     * @param relationshipTypeName type of relationship to follow
     * @param elementTypeName type of element to return
     * @return list of elements (empty if there are none)
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private List<RelatedMetadataElement> getRelatedElements(String startingGUID,
                                                         int    startingAtEnd,
                                                         String relationshipTypeName,
                                                         String elementTypeName) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        List<RelatedMetadataElement> elements  = new ArrayList<>();
        int                          pageSize  = openMetadataStore.getMaxPagingSize();
        int                          startFrom = 0;

        RelatedMetadataElementList page = openMetadataStore.getRelatedMetadataElements(startingGUID,
                                                                                       startingAtEnd,
                                                                                       relationshipTypeName,
                                                                                       startFrom,
                                                                                       pageSize);

        while ((page != null) && (page.getElementList() != null) && (! page.getElementList().isEmpty()))
        {
            for (RelatedMetadataElement relatedElement : page.getElementList())
            {
                if ((relatedElement != null) &&
                    (relatedElement.getElement() != null) &&
                    (propertyHelper.isTypeOf(relatedElement.getElement(), elementTypeName)))
                {
                    elements.add(relatedElement);
                }
            }

            if ((pageSize <= 0) || (page.getElementList().size() < pageSize))
            {
                break;
            }

            startFrom = startFrom + pageSize;
            page      = openMetadataStore.getRelatedMetadataElements(startingGUID,
                                                                     startingAtEnd,
                                                                     relationshipTypeName,
                                                                     startFrom,
                                                                     pageSize);
        }

        return elements;
    }
}
