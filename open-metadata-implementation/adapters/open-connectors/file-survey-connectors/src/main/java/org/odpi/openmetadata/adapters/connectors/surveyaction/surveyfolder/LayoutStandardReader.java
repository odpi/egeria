/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import org.odpi.openmetadata.adapters.connectors.surveyaction.fingerprint.ContentFingerprintRecorder;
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
 * LayoutStandardReader retrieves the layout standards for a directory from open metadata.
 * <ul>
 *     <li>Each LayoutStandardRule is linked to the directory's FileFolder with GovernedBy.  A directory may be
 *     governed by several rules, and each one is a separate layout standard.</li>
 *     <li>The layout of a rule is the DirectorySchemaType that the rule is ImplementedBy, so that one layout can
 *     be shared by many directories.  If the rule has none, the DirectorySchemaType linked to the FileFolder with
 *     Schema is used.</li>
 *     <li>A DirectorySchemaType linked to the FileFolder with Schema that is not the layout of any rule is a
 *     layout standard of its own, and it is advisory.</li>
 *     <li>The PathSegmentAttributes are linked to the DirectorySchemaType with AttributeForSchema, and to
 *     each other with NestedSchemaAttribute.</li>
 *     <li>The FileFolders for the directories nested in a directory are linked to its FileFolder with
 *     FolderHierarchy.  Each may have layout standards of its own.</li>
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
     * Retrieve the layout standards for a directory.  There is one for each LayoutStandardRule that governs the
     * directory and has a layout, in order of the rule's qualified name.  If the directory has a layout of its own
     * that none of the rules use, it comes first, as an advisory layout standard with no rule.
     *
     * @param folderGUID unique identifier of the FileFolder for the directory
     * @return list of layout standards (empty if the directory has no layout)
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     * @throws IllegalArgumentException one of the path segments has a name pattern that is not valid
     */
    public List<LayoutStandard> getLayoutStandards(String folderGUID) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        final String methodName = "getLayoutStandards";

        /*
         * The folder is at end 1 of Schema.
         */
        OpenMetadataElement folderSchemaType = this.getFirstRelatedElement(folderGUID,
                                                                           1,
                                                                           OpenMetadataType.SCHEMA_RELATIONSHIP.typeName,
                                                                           OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName);

        /*
         * The folder is at end 1 of GovernedBy and each rule is at end 2.  The same rule may be linked more
         * than once.
         */
        List<LayoutStandard> ruleStandards    = new ArrayList<>();
        Set<String>          ruleGUIDs        = new HashSet<>();
        boolean              folderLayoutUsed = false;

        for (RelatedMetadataElement relatedRule : this.getRelatedElements(folderGUID,
                                                                          1,
                                                                          OpenMetadataType.GOVERNED_BY_RELATIONSHIP.typeName,
                                                                          OpenMetadataType.LAYOUT_STANDARD_RULE.typeName))
        {
            OpenMetadataElement rule = relatedRule.getElement();

            if (! ruleGUIDs.add(rule.getElementGUID()))
            {
                continue;
            }

            /*
             * The rule is at end 1 of ImplementedBy.
             */
            OpenMetadataElement schemaType = this.getFirstRelatedElement(rule.getElementGUID(),
                                                                         1,
                                                                         OpenMetadataType.IMPLEMENTED_BY_RELATIONSHIP.typeName,
                                                                         OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName);

            if (schemaType == null)
            {
                schemaType = folderSchemaType;
            }

            if (schemaType == null)
            {
                /*
                 * A rule with no layout has nothing to check the directory against.
                 */
                continue;
            }

            if ((folderSchemaType != null) && (folderSchemaType.getElementGUID().equals(schemaType.getElementGUID())))
            {
                folderLayoutUsed = true;
            }

            ruleStandards.add(this.getLayoutStandard(schemaType,
                                                     rule.getElementGUID(),
                                                     propertyHelper.getStringProperty(serviceName,
                                                                                      OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                      rule.getElementProperties(),
                                                                                      methodName),
                                                     propertyHelper.getStringProperty(serviceName,
                                                                                      OpenMetadataProperty.ENFORCEMENT_MODE.name,
                                                                                      rule.getElementProperties(),
                                                                                      methodName)));
        }

        ruleStandards.sort(Comparator.comparing(LayoutStandard::ruleQualifiedName, Comparator.nullsLast(Comparator.naturalOrder()))
                                     .thenComparing(LayoutStandard::ruleGUID));

        List<LayoutStandard> layoutStandards = new ArrayList<>();

        if ((folderSchemaType != null) && (! folderLayoutUsed))
        {
            layoutStandards.add(this.getLayoutStandard(folderSchemaType, null, null, null));
        }

        layoutStandards.addAll(ruleStandards);

        return layoutStandards;
    }


    /**
     * Retrieve the catalogued directories that are nested directly in a directory.  A FileFolder is linked to the
     * FileFolder of its parent directory with FolderHierarchy.  Its name is the last segment of its pathName (or
     * its resourceName if it has no pathName); one with neither is left out because it cannot be matched to a
     * directory.
     *
     * @param folderGUID unique identifier of the FileFolder for the parent directory
     * @return list of nested directories (empty if there are none)
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    public List<NestedFolder> getNestedFolders(String folderGUID) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        final String methodName = "getNestedFolders";

        List<NestedFolder> nestedFolders = new ArrayList<>();

        /*
         * The parent folder is at end 1 of FolderHierarchy.
         */
        for (RelatedMetadataElement relatedFolder : this.getRelatedElements(folderGUID,
                                                                            1,
                                                                            OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName,
                                                                            OpenMetadataType.FILE_FOLDER.typeName))
        {
            OpenMetadataElement folder   = relatedFolder.getElement();
            String              pathName = propertyHelper.getStringProperty(serviceName,
                                                                            OpenMetadataProperty.PATH_NAME.name,
                                                                            folder.getElementProperties(),
                                                                            methodName);

            if (pathName == null)
            {
                pathName = propertyHelper.getStringProperty(serviceName,
                                                            OpenMetadataProperty.RESOURCE_NAME.name,
                                                            folder.getElementProperties(),
                                                            methodName);
            }

            String name = ContentFingerprintRecorder.getLastSegment(pathName);

            if (name != null)
            {
                nestedFolders.add(new NestedFolder(folder.getElementGUID(), name));
            }
        }

        return nestedFolders;
    }


    /**
     * A catalogued directory nested in another directory.
     *
     * @param folderGUID unique identifier of its FileFolder
     * @param name name of the directory within its parent
     */
    public record NestedFolder(String folderGUID, String name)
    {
    }


    /**
     * Build the layout standard for a DirectorySchemaType.
     *
     * @param schemaType the DirectorySchemaType
     * @param ruleGUID unique identifier of the LayoutStandardRule (null if there is none)
     * @param ruleQualifiedName qualified name of the LayoutStandardRule (null if there is none)
     * @param enforcementMode enforcement mode of the LayoutStandardRule (null if there is no rule, or it is not set)
     * @return layout standard
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     * @throws IllegalArgumentException one of the path segments has a name pattern that is not valid
     */
    private LayoutStandard getLayoutStandard(OpenMetadataElement schemaType,
                                             String              ruleGUID,
                                             String              ruleQualifiedName,
                                             String              enforcementMode) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        final String methodName = "getLayoutStandard";

        DirectoryLayout layout  = new DirectoryLayout();
        Set<String>     visited = new HashSet<>();

        this.addSegments(schemaType.getElementGUID(),
                         OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName,
                         layout.getSegments(),
                         visited);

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
