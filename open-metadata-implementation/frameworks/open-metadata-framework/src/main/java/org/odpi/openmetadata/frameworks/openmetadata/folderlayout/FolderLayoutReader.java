/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * FolderLayoutReader retrieves folder layout specifications from open metadata.
 * <ul>
 *     <li>Each governance definition that requires a layout (typically a LayoutStandardRule) is linked to the
 *     directory's FileFolder with GovernedBy.  A directory may be governed by several, and all of them apply.</li>
 *     <li>The governance definition is linked to its DataFolderLayoutSpecification with
 *     DataFolderLayoutDefinition.</li>
 *     <li>A specification is linked to the specifications that it extends with DataFolderLayoutExtension.  Their
 *     rules are added to its own.</li>
 *     <li>A specification declares its PathSegmentSpecifications with PathGrammar.  A rule is used only if its
 *     path segment is declared by the specification, or by one that it extends.</li>
 *     <li>The rules for a folder are the AllowedPathSegment, RequiredPathSegment and UncheckedPathSegment
 *     relationships from the specification (for the top-level folder) or from a directory path segment.</li>
 *     <li>A token of a path segment is linked to its DataField with PathSegmentToken.  The values that it may
 *     take come from the data class linked to the DataField with DataValueDefinition.</li>
 * </ul>
 */
public class FolderLayoutReader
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
    public FolderLayoutReader(OpenMetadataStore openMetadataStore,
                              String            serviceName)
    {
        this.openMetadataStore = openMetadataStore;
        this.serviceName       = serviceName;
    }


    /**
     * Retrieve the layouts that govern a directory.  There is one for each layout specification of each
     * governance definition that governs the directory, in order of the governance definition's qualified name.
     *
     * @param folderGUID unique identifier of the FileFolder for the directory
     * @return list of governed layouts (empty if the directory has none)
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     * @throws IllegalArgumentException one of the path segments has a name pattern that is not valid
     */
    public List<GovernedFolderLayout> getGovernedLayouts(String folderGUID) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        final String methodName = "getGovernedLayouts";

        List<GovernedFolderLayout> governedLayouts = new ArrayList<>();
        Set<String>                definitionGUIDs = new HashSet<>();

        /*
         * The folder is at end 1 of GovernedBy and each governance definition is at end 2.  The same definition
         * may be linked more than once.
         */
        for (RelatedMetadataElement relatedDefinition : this.getRelatedElements(folderGUID,
                                                                                1,
                                                                                OpenMetadataType.GOVERNED_BY_RELATIONSHIP.typeName,
                                                                                OpenMetadataType.GOVERNANCE_DEFINITION.typeName))
        {
            OpenMetadataElement definition = relatedDefinition.getElement();

            if (! definitionGUIDs.add(definition.getElementGUID()))
            {
                continue;
            }

            String definitionQualifiedName = propertyHelper.getStringProperty(serviceName,
                                                                              OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                              definition.getElementProperties(),
                                                                              methodName);
            String enforcementMode = propertyHelper.getStringProperty(serviceName,
                                                                      OpenMetadataProperty.ENFORCEMENT_MODE.name,
                                                                      definition.getElementProperties(),
                                                                      methodName);

            /*
             * The governance definition is at end 1 of DataFolderLayoutDefinition.  A definition with no layout
             * has nothing to check the directory against.
             */
            Set<String> specificationGUIDs = new HashSet<>();

            for (RelatedMetadataElement relatedSpecification : this.getRelatedElements(definition.getElementGUID(),
                                                                                       1,
                                                                                       OpenMetadataType.DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP.typeName,
                                                                                       OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName))
            {
                if (specificationGUIDs.add(relatedSpecification.getElement().getElementGUID()))
                {
                    governedLayouts.add(new GovernedFolderLayout(this.getSpecification(relatedSpecification.getElement()),
                                                                 definition.getElementGUID(),
                                                                 definitionQualifiedName,
                                                                 enforcementMode));
                }
            }
        }

        governedLayouts.sort(Comparator.comparing(GovernedFolderLayout::ruleQualifiedName, Comparator.nullsLast(Comparator.naturalOrder()))
                                       .thenComparing(GovernedFolderLayout::ruleGUID)
                                       .thenComparing(governedLayout -> governedLayout.specification().getQualifiedName(),
                                                      Comparator.nullsLast(Comparator.naturalOrder())));

        return governedLayouts;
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

            if ((pathName == null) || (pathName.isBlank()))
            {
                pathName = propertyHelper.getStringProperty(serviceName,
                                                            OpenMetadataProperty.RESOURCE_NAME.name,
                                                            folder.getElementProperties(),
                                                            methodName);
            }

            String name = getLastSegment(pathName);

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
     * Return the last segment of a path name.
     *
     * @param pathName path name, which may end with a separator
     * @return name of the file or directory, or null if the path name has none
     */
    private static String getLastSegment(String pathName)
    {
        if (pathName == null)
        {
            return null;
        }

        String trimmedPathName = pathName.trim().replace('\\', '/');

        while (trimmedPathName.endsWith("/"))
        {
            trimmedPathName = trimmedPathName.substring(0, trimmedPathName.length() - 1);
        }

        String name = trimmedPathName.substring(trimmedPathName.lastIndexOf('/') + 1);

        return name.isEmpty() ? null : name;
    }


    /**
     * Retrieve a layout specification.
     *
     * @param specificationGUID unique identifier of the DataFolderLayoutSpecification
     * @return the specification, with the rules of the specifications that it extends, or null if it is not known
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     * @throws IllegalArgumentException one of the path segments has a name pattern that is not valid
     */
    public FolderLayoutSpecification getSpecification(String specificationGUID) throws InvalidParameterException,
                                                                                       PropertyServerException,
                                                                                       UserNotAuthorizedException
    {
        OpenMetadataElement specificationElement = openMetadataStore.getMetadataElementByGUID(specificationGUID);

        if (specificationElement == null)
        {
            return null;
        }

        return this.getSpecification(specificationElement);
    }


    /**
     * Build a layout specification from its DataFolderLayoutSpecification.
     *
     * @param specificationElement the DataFolderLayoutSpecification
     * @return the specification, with the rules of the specifications that it extends
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     * @throws IllegalArgumentException one of the path segments has a name pattern that is not valid
     */
    private FolderLayoutSpecification getSpecification(OpenMetadataElement specificationElement) throws InvalidParameterException,
                                                                                                        PropertyServerException,
                                                                                                        UserNotAuthorizedException
    {
        final String methodName = "getSpecification";

        FolderLayoutSpecification specification = new FolderLayoutSpecification(specificationElement.getElementGUID(),
                                                                                propertyHelper.getStringProperty(serviceName,
                                                                                                                 OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                                                 specificationElement.getElementProperties(),
                                                                                                                 methodName),
                                                                                propertyHelper.getStringProperty(serviceName,
                                                                                                                 OpenMetadataProperty.DISPLAY_NAME.name,
                                                                                                                 specificationElement.getElementProperties(),
                                                                                                                 methodName));

        /*
         * The specification comes first, followed by the specifications that it extends.
         */
        List<String> specificationGUIDs = new ArrayList<>();

        this.addExtendedSpecifications(specificationElement.getElementGUID(), specificationGUIDs);

        /*
         * The path segments that the specifications declare.  One path segment is one LayoutSegment however
         * many rules use it, because the rules are compared by the segment that they name.
         */
        Map<String, LayoutSegment> segments = new LinkedHashMap<>();
        Map<String, LayoutToken>   tokens   = new LinkedHashMap<>();

        for (String specificationGUID : specificationGUIDs)
        {
            /*
             * The specification is at end 1 of PathGrammar.
             */
            for (RelatedMetadataElement relatedSegment : this.getRelatedElements(specificationGUID,
                                                                                 1,
                                                                                 OpenMetadataType.PATH_GRAMMAR_RELATIONSHIP.typeName,
                                                                                 OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName))
            {
                OpenMetadataElement segmentElement = relatedSegment.getElement();

                if (! segments.containsKey(segmentElement.getElementGUID()))
                {
                    segments.put(segmentElement.getElementGUID(), this.getSegment(segmentElement, tokens));
                }
            }
        }

        /*
         * The rules of each folder: the top-level folder of each specification, and each path segment.
         */
        for (String specificationGUID : specificationGUIDs)
        {
            this.addRules(specificationGUID, specification.getRules(), segments);
        }

        for (Map.Entry<String, LayoutSegment> segment : segments.entrySet())
        {
            if (segment.getValue().isDirectory())
            {
                this.addRules(segment.getKey(), segment.getValue().getRules(), segments);
            }
        }

        return specification;
    }


    /**
     * Add a specification, and the specifications that it extends, to a list.
     *
     * @param specificationGUID unique identifier of the DataFolderLayoutSpecification
     * @param specificationGUIDs the list - a specification that is already in it is not added again, so a loop in
     *                           the metadata ends
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private void addExtendedSpecifications(String       specificationGUID,
                                           List<String> specificationGUIDs) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        if (specificationGUIDs.contains(specificationGUID))
        {
            return;
        }

        specificationGUIDs.add(specificationGUID);

        /*
         * The extension is at end 1 of DataFolderLayoutExtension and the specification that it extends is at end 2.
         */
        for (RelatedMetadataElement relatedSpecification : this.getRelatedElements(specificationGUID,
                                                                                   1,
                                                                                   OpenMetadataType.DATA_FOLDER_LAYOUT_EXTENSION_RELATIONSHIP.typeName,
                                                                                   OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName))
        {
            this.addExtendedSpecifications(relatedSpecification.getElement().getElementGUID(), specificationGUIDs);
        }
    }


    /**
     * Build a path segment from its PathSegmentSpecification.
     *
     * @param segmentElement the PathSegmentSpecification
     * @param tokens the tokens already retrieved, by the unique identifier of the PathSegmentToken's DataField
     *               and the token name
     * @return path segment
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     * @throws IllegalArgumentException the path segment has a name pattern that is not valid
     */
    private LayoutSegment getSegment(OpenMetadataElement      segmentElement,
                                     Map<String, LayoutToken> tokens) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        final String methodName = "getSegment";

        String namePattern = propertyHelper.getStringProperty(serviceName,
                                                              OpenMetadataProperty.NAME_PATTERN.name,
                                                              segmentElement.getElementProperties(),
                                                              methodName);
        String displayName = propertyHelper.getStringProperty(serviceName,
                                                              OpenMetadataProperty.DISPLAY_NAME.name,
                                                              segmentElement.getElementProperties(),
                                                              methodName);

        if ((namePattern == null) || (namePattern.isBlank()))
        {
            /*
             * A segment with no pattern describes a file or directory with its display name.
             */
            namePattern = displayName;
        }

        try
        {
            LayoutSegment segment = new LayoutSegment(segmentElement.getElementGUID(),
                                                      propertyHelper.getStringProperty(serviceName,
                                                                                       OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                       segmentElement.getElementProperties(),
                                                                                       methodName),
                                                      propertyHelper.getStringProperty(serviceName,
                                                                                       OpenMetadataProperty.SEGMENT_TYPE.name,
                                                                                       segmentElement.getElementProperties(),
                                                                                       methodName),
                                                      namePattern);

            segment.setArtifactRole(propertyHelper.getStringProperty(serviceName,
                                                                     OpenMetadataProperty.ARTIFACT_ROLE.name,
                                                                     segmentElement.getElementProperties(),
                                                                     methodName));
            segment.setCategory(propertyHelper.getStringProperty(serviceName,
                                                                 OpenMetadataProperty.CATEGORY.name,
                                                                 segmentElement.getElementProperties(),
                                                                 methodName));
            segment.setNameGrammar(propertyHelper.getStringProperty(serviceName,
                                                                    OpenMetadataProperty.TOKEN_SEPARATOR.name,
                                                                    segmentElement.getElementProperties(),
                                                                    methodName),
                                   propertyHelper.getStringProperty(serviceName,
                                                                    OpenMetadataProperty.KEY_SEPARATOR.name,
                                                                    segmentElement.getElementProperties(),
                                                                    methodName));

            /*
             * The path segment is at end 1 of PathSegmentToken.
             */
            for (RelatedMetadataElement relatedDataField : this.getRelatedElements(segmentElement.getElementGUID(),
                                                                                   1,
                                                                                   OpenMetadataType.PATH_SEGMENT_TOKEN_RELATIONSHIP.typeName,
                                                                                   OpenMetadataType.DATA_FIELD.typeName))
            {
                String tokenName = propertyHelper.getStringProperty(serviceName,
                                                                    OpenMetadataProperty.TOKEN_NAME.name,
                                                                    relatedDataField.getRelationshipProperties(),
                                                                    methodName);

                if ((tokenName != null) && (! tokenName.isBlank()))
                {
                    LayoutToken token = this.getToken(tokenName, relatedDataField, tokens);

                    if (segment.getTokenSeparator() != null)
                    {
                        segment.addGrammarToken(this.getGrammarToken(token, relatedDataField));
                    }
                    else
                    {
                        segment.addToken(token);
                    }
                }
            }

            if (! segment.isDirectory())
            {
                this.addContentRules(segment, tokens);
            }

            segment.validatePattern();

            return segment;
        }
        catch (IllegalArgumentException error)
        {
            throw new IllegalArgumentException("Path segment " + displayName + " (" + segmentElement.getElementGUID() + "): " + error.getMessage(), error);
        }
    }


    /**
     * Build a token from its PathSegmentToken relationship and DataField.
     *
     * @param tokenName name of the token
     * @param relatedDataField the PathSegmentToken relationship and the DataField
     * @param tokens the tokens already retrieved - the same DataField is used by many path segments
     * @return token
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private LayoutToken getToken(String                   tokenName,
                                 RelatedMetadataElement   relatedDataField,
                                 Map<String, LayoutToken> tokens) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        final String methodName = "getToken";

        OpenMetadataElement dataField = relatedDataField.getElement();

        int position = propertyHelper.getIntProperty(serviceName,
                                                     OpenMetadataProperty.POSITION.name,
                                                     relatedDataField.getRelationshipProperties(),
                                                     methodName);
        Boolean recordValue = propertyHelper.getNullableBooleanProperty(serviceName,
                                                                        OpenMetadataProperty.RECORD_VALUE.name,
                                                                        relatedDataField.getRelationshipProperties(),
                                                                        methodName);

        /*
         * The values that the token may take belong to the DataField, so they are retrieved once.
         */
        String      dataFieldKey  = dataField.getElementGUID() + "::" + tokenName;
        LayoutToken existingToken = tokens.get(dataFieldKey);

        String       dataClassGUID;
        List<String> valuePatterns;
        List<String> validValues;

        if (existingToken != null)
        {
            dataClassGUID = existingToken.dataClassGUID();
            valuePatterns = existingToken.valuePatterns();
            validValues   = existingToken.validValues();
        }
        else
        {
            OpenMetadataElement dataClass = this.getDataClass(dataField.getElementGUID());

            if (dataClass != null)
            {
                dataClassGUID = dataClass.getElementGUID();
                valuePatterns = propertyHelper.getStringArrayProperty(serviceName,
                                                                      OpenMetadataProperty.DATA_PATTERNS.name,
                                                                      dataClass.getElementProperties(),
                                                                      methodName);
                validValues   = propertyHelper.getStringArrayProperty(serviceName,
                                                                      OpenMetadataProperty.VALUE_LIST.name,
                                                                      dataClass.getElementProperties(),
                                                                      methodName);
            }
            else
            {
                dataClassGUID = null;
                valuePatterns = null;
                validValues   = null;
            }
        }

        LayoutToken token = new LayoutToken(tokenName,
                                            position,
                                            Boolean.TRUE.equals(recordValue),
                                            dataField.getElementGUID(),
                                            propertyHelper.getStringProperty(serviceName,
                                                                             OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                             dataField.getElementProperties(),
                                                                             methodName),
                                            propertyHelper.getStringProperty(serviceName,
                                                                             OpenMetadataProperty.DISPLAY_NAME.name,
                                                                             dataField.getElementProperties(),
                                                                             methodName),
                                            propertyHelper.getStringProperty(serviceName,
                                                                             OpenMetadataProperty.DATA_TYPE.name,
                                                                             dataField.getElementProperties(),
                                                                             methodName),
                                            dataClassGUID,
                                            valuePatterns,
                                            validValues);

        tokens.putIfAbsent(dataFieldKey, token);

        return token;
    }


    /**
     * Return the data class that describes the values of a data field.
     *
     * @param dataFieldGUID unique identifier of the DataField
     * @return the data class, or null if the DataField has none
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private OpenMetadataElement getDataClass(String dataFieldGUID) throws InvalidParameterException,
                                                                          PropertyServerException,
                                                                          UserNotAuthorizedException
    {
        /*
         * The DataField is at end 1 of DataValueDefinition.
         */
        List<RelatedMetadataElement> dataClasses = this.getRelatedElements(dataFieldGUID,
                                                                           1,
                                                                           OpenMetadataType.DATA_VALUE_DEFINITION_RELATIONSHIP.typeName,
                                                                           OpenMetadataType.DATA_CLASS.typeName);

        if (dataClasses.isEmpty())
        {
            return null;
        }

        /*
         * The data classes come back in no particular order, so the choice is made by unique identifier.
         */
        dataClasses.sort(Comparator.comparing(dataClass -> dataClass.getElement().getElementGUID()));

        return dataClasses.get(0).getElement();
    }


    /**
     * Build the use of a token in a name that is made up of an ordered list of tokens.
     *
     * @param token the token
     * @param relatedDataField the PathSegmentToken relationship and the DataField
     * @return the use of the token
     */
    private LayoutGrammarToken getGrammarToken(LayoutToken            token,
                                               RelatedMetadataElement relatedDataField)
    {
        final String methodName = "getGrammarToken";

        Boolean optional = propertyHelper.getNullableBooleanProperty(serviceName,
                                                                     OpenMetadataProperty.OPTIONAL.name,
                                                                     relatedDataField.getRelationshipProperties(),
                                                                     methodName);

        return new LayoutGrammarToken(token,
                                      propertyHelper.getStringProperty(serviceName,
                                                                       OpenMetadataProperty.TOKEN_KEY.name,
                                                                       relatedDataField.getRelationshipProperties(),
                                                                       methodName),
                                      Boolean.TRUE.equals(optional),
                                      propertyHelper.getStringProperty(serviceName,
                                                                       OpenMetadataProperty.WHEN_TOKEN_NAME.name,
                                                                       relatedDataField.getRelationshipProperties(),
                                                                       methodName),
                                      propertyHelper.getStringArrayProperty(serviceName,
                                                                            OpenMetadataProperty.WHEN_VALUES.name,
                                                                            relatedDataField.getRelationshipProperties(),
                                                                            methodName),
                                      propertyHelper.getStringProperty(serviceName,
                                                                       OpenMetadataProperty.REQUIRED_WHEN_TOKEN_NAME.name,
                                                                       relatedDataField.getRelationshipProperties(),
                                                                       methodName),
                                      propertyHelper.getStringArrayProperty(serviceName,
                                                                            OpenMetadataProperty.REQUIRED_WHEN_VALUES.name,
                                                                            relatedDataField.getRelationshipProperties(),
                                                                            methodName));
    }


    /**
     * Add the descriptions of the fields that the content of a file must have.
     *
     * @param segment the path segment for the file
     * @param tokens the tokens already retrieved
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private void addContentRules(LayoutSegment            segment,
                                 Map<String, LayoutToken> tokens) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        final String methodName = "addContentRules";

        /*
         * The path segment is at end 1 of PathSegmentContent.
         */
        List<RelatedMetadataElement> dataStructures = this.getRelatedElements(segment.getGUID(),
                                                                              1,
                                                                              OpenMetadataType.PATH_SEGMENT_CONTENT_RELATIONSHIP.typeName,
                                                                              OpenMetadataType.DATA_STRUCTURE.typeName);

        dataStructures.sort(Comparator.comparing(dataStructure -> dataStructure.getElement().getElementGUID()));

        for (RelatedMetadataElement relatedDataStructure : dataStructures)
        {
            OpenMetadataElement      dataStructure = relatedDataStructure.getElement();
            List<LayoutContentField> fields        = new ArrayList<>();

            /*
             * The DataStructure is at end 1 of MemberDataField.
             */
            List<RelatedMetadataElement> dataFields = this.getRelatedElements(dataStructure.getElementGUID(),
                                                                              1,
                                                                              OpenMetadataType.MEMBER_DATA_FIELD_RELATIONSHIP.typeName,
                                                                              OpenMetadataType.DATA_FIELD.typeName);

            for (RelatedMetadataElement relatedDataField : dataFields)
            {
                OpenMetadataElement dataField = relatedDataField.getElement();

                String fieldName = propertyHelper.getStringProperty(serviceName,
                                                                    OpenMetadataProperty.DISPLAY_NAME.name,
                                                                    dataField.getElementProperties(),
                                                                    methodName);

                if ((fieldName == null) || (fieldName.isBlank()))
                {
                    continue;
                }

                Boolean isNullable = propertyHelper.getNullableBooleanProperty(serviceName,
                                                                               OpenMetadataProperty.IS_NULLABLE.name,
                                                                               dataField.getElementProperties(),
                                                                               methodName);
                int minimumLength = propertyHelper.getIntProperty(serviceName,
                                                                  OpenMetadataProperty.MINIMUM_LENGTH.name,
                                                                  dataField.getElementProperties(),
                                                                  methodName);

                List<String>        valuePatterns = null;
                List<String>        validValues   = null;
                OpenMetadataElement dataClass     = this.getDataClass(dataField.getElementGUID());

                if (dataClass != null)
                {
                    valuePatterns = propertyHelper.getStringArrayProperty(serviceName,
                                                                          OpenMetadataProperty.DATA_PATTERNS.name,
                                                                          dataClass.getElementProperties(),
                                                                          methodName);
                    validValues   = propertyHelper.getStringArrayProperty(serviceName,
                                                                          OpenMetadataProperty.VALUE_LIST.name,
                                                                          dataClass.getElementProperties(),
                                                                          methodName);
                }

                /*
                 * A field must be present unless it accepts null values, which is the default.
                 */
                fields.add(new LayoutContentField(fieldName,
                                                  dataField.getElementGUID(),
                                                  (Boolean.FALSE.equals(isNullable)) || (minimumLength > 0),
                                                  Math.max(minimumLength, 0),
                                                  valuePatterns,
                                                  validValues));
            }

            fields.sort(Comparator.comparing(LayoutContentField::fieldName));

            if (! fields.isEmpty())
            {
                segment.getContentRules().add(new LayoutContentRule(this.getRuleId(relatedDataStructure),
                                                                    dataStructure.getElementGUID(),
                                                                    propertyHelper.getStringProperty(serviceName,
                                                                                                     OpenMetadataProperty.DISPLAY_NAME.name,
                                                                                                     dataStructure.getElementProperties(),
                                                                                                     methodName),
                                                                    fields));
            }
        }
    }


    /**
     * Add the rules for a folder.
     *
     * @param folderGUID unique identifier of the DataFolderLayoutSpecification (for the top-level folder) or of
     *                   the directory PathSegmentSpecification
     * @param rules the rules to add to
     * @param segments the path segments declared by the specification and the specifications that it extends
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private void addRules(String                     folderGUID,
                          LayoutFolderRules          rules,
                          Map<String, LayoutSegment> segments) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException
    {
        final String methodName = "addRules";

        /*
         * The folder is at end 1 of each of the relationships.
         */
        for (RelatedMetadataElement relatedSegment : this.getRuleSegments(folderGUID, OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName, segments))
        {
            Boolean multiple = propertyHelper.getNullableBooleanProperty(serviceName,
                                                                         OpenMetadataProperty.MULTIPLE.name,
                                                                         relatedSegment.getRelationshipProperties(),
                                                                         methodName);

            /*
             * More than one file or directory may match unless the rule says otherwise.
             */
            rules.getAllowedSegments().add(new AllowedSegmentRule(this.getRuleId(relatedSegment),
                                                                  segments.get(relatedSegment.getElement().getElementGUID()),
                                                                  ! Boolean.FALSE.equals(multiple)));
        }

        for (RelatedMetadataElement relatedSegment : this.getRuleSegments(folderGUID, OpenMetadataType.REQUIRED_PATH_SEGMENT_RELATIONSHIP.typeName, segments))
        {
            rules.getRequiredSegments().add(new RequiredSegmentRule(this.getRuleId(relatedSegment),
                                                                    segments.get(relatedSegment.getElement().getElementGUID()),
                                                                    propertyHelper.getStringArrayProperty(serviceName,
                                                                                                          OpenMetadataProperty.FOR_EACH_TOKENS.name,
                                                                                                          relatedSegment.getRelationshipProperties(),
                                                                                                          methodName),
                                                                    propertyHelper.getStringProperty(serviceName,
                                                                                                     OpenMetadataProperty.WHEN_PRESENT.name,
                                                                                                     relatedSegment.getRelationshipProperties(),
                                                                                                     methodName),
                                                                    propertyHelper.getStringArrayProperty(serviceName,
                                                                                                          OpenMetadataProperty.WHEN_ABSENT.name,
                                                                                                          relatedSegment.getRelationshipProperties(),
                                                                                                          methodName),
                                                                    propertyHelper.getStringProperty(serviceName,
                                                                                                     OpenMetadataProperty.CATEGORY.name,
                                                                                                     relatedSegment.getRelationshipProperties(),
                                                                                                     methodName)));
        }

        for (RelatedMetadataElement relatedSegment : this.getRuleSegments(folderGUID, OpenMetadataType.UNCHECKED_PATH_SEGMENT_RELATIONSHIP.typeName, segments))
        {
            rules.getUncheckedSegments().add(new UncheckedSegmentRule(this.getRuleId(relatedSegment),
                                                                      segments.get(relatedSegment.getElement().getElementGUID())));
        }
    }


    /**
     * Return the identifier of a rule, which is the label of its relationship.
     *
     * @param relatedSegment the relationship and the path segment
     * @return identifier or null
     */
    private String getRuleId(RelatedMetadataElement relatedSegment)
    {
        final String methodName = "getRuleId";

        return propertyHelper.getStringProperty(serviceName,
                                                OpenMetadataProperty.LABEL.name,
                                                relatedSegment.getRelationshipProperties(),
                                                methodName);
    }


    /**
     * Return the declared path segments that are linked to a folder by one kind of rule.  The repository returns
     * them in no particular order.  They are put in order of the rule's identifier, and then by name, so that
     * the same specification always reads the same.
     *
     * @param folderGUID unique identifier of the DataFolderLayoutSpecification or directory PathSegmentSpecification
     * @param relationshipTypeName the type of relationship for the rule
     * @param segments the path segments declared by the specification and the specifications that it extends
     * @return the relationships and their path segments
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private List<RelatedMetadataElement> getRuleSegments(String                     folderGUID,
                                                         String                     relationshipTypeName,
                                                         Map<String, LayoutSegment> segments) throws InvalidParameterException,
                                                                                                     PropertyServerException,
                                                                                                     UserNotAuthorizedException
    {
        List<RelatedMetadataElement> ruleSegments = new ArrayList<>();
        Set<String>                  segmentGUIDs = new HashSet<>();

        for (RelatedMetadataElement relatedSegment : this.getRelatedElements(folderGUID,
                                                                             1,
                                                                             relationshipTypeName,
                                                                             OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName))
        {
            String segmentGUID = relatedSegment.getElement().getElementGUID();

            if ((segments.containsKey(segmentGUID)) && (segmentGUIDs.add(segmentGUID)))
            {
                ruleSegments.add(relatedSegment);
            }
        }

        ruleSegments.sort(Comparator.comparing((RelatedMetadataElement relatedSegment) -> this.getRuleId(relatedSegment),
                                               Comparator.nullsLast(Comparator.naturalOrder()))
                                    .thenComparing(relatedSegment -> segments.get(relatedSegment.getElement().getElementGUID()).getSegmentType())
                                    .thenComparing(relatedSegment -> segments.get(relatedSegment.getElement().getElementGUID()).getNamePattern())
                                    .thenComparing(relatedSegment -> relatedSegment.getElement().getElementGUID()));

        return ruleSegments;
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
