/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.integration.basicfiles;

import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ConnectorContextBase;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.DataValueClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.DataValueSpecificationClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.FolderLayoutClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.LineageClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.SchemaAttributeClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.SchemaTypeClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.FolderLayoutReader;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.FolderLayoutSpecification;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.FolderLayoutValidator;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.GovernedFolderLayout;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.LayoutNameMatch;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.LayoutSegment;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.LayoutToken;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.PathMatch;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.PathMatchStatus;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.PartOfRelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.LiteralDataValueProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.ProcessingVariableProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.lineage.LineageMappingProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.AttributeForSchemaProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.DirectorySchemaTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.NestedSchemaAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.PathSegmentAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * FolderLayoutRecorder matches the files and directories that a monitor finds against the layout specifications
 * that govern the monitored directory, and records what it finds in open metadata.
 * <ul>
 *     <li>The layout specifications are those of the governance definitions (typically LayoutStandardRules) that
 *     govern the directory's FileFolder.</li>
 *     <li>The path names that were found are recorded in the DirectorySchemaType attached to the FileFolder.
 *     There is one PathSegmentAttribute for each path segment specification that was matched in a directory,
 *     however many files or directories matched it, linked to the specification with PathSegmentDefinition.  A
 *     file or directory that a specification does not allow has a PathSegmentAttribute of its own, with no link -
 *     up to a limit for each directory.</li>
 *     <li>The value of a token whose PathSegmentToken relationship asks for it to be recorded is stored as a
 *     LiteralDataValue.  There is one for each value of each data field.  It is linked to its data field with
 *     DataFieldValue, to the data field's data class with DataValueAssignment and to each catalogued file (or
 *     compound asset) whose path includes the value with ProcessingVariable.</li>
 *     <li>Each catalogued file, folder or compound asset is linked to the PathSegmentAttribute for its path with a
 *     LineageMapping relationship.  The catalogued element is the source element and the PathSegmentAttribute
 *     is the target element.</li>
 * </ul>
 * Nothing is reported as a violation: that is the job of the folder survey.  A PathSegmentAttribute whose files
 * and directories are no longer found is deleted, along with the path segments nested in it.  Nothing is deleted
 * if no files or directories were found that the layout specifications describe, since that is what a directory
 * that is temporarily unavailable looks like.
 */
public class FolderLayoutRecorder
{
    private static final int    MAX_UNEXPECTED_SEGMENTS = 25;
    private static final String PATH_SEGMENT_LABEL      = "path segment";

    private final ConnectorContextBase connectorContext;
    private final String               serviceName;
    private final File                 rootDirectory;
    private final String               folderGUID;
    private final PropertyHelper       propertyHelper = new PropertyHelper();

    private final List<GovernedFolderLayout>  governedLayouts = new ArrayList<>();
    private final List<FolderLayoutValidator> validators      = new ArrayList<>();
    private final ObservedPath                observedRoot    = new ObservedPath(null, null, null);
    private final Map<String, String>         dataValueGUIDs  = new HashMap<>();

    private int newSegmentCount     = 0;
    private int removedSegmentCount = 0;
    private int newDataValueCount   = 0;
    private int newPathLinkCount    = 0;


    /**
     * A path segment that was found, with the path segments found inside it.
     */
    private static class ObservedPath
    {
        private final String                    segmentType;
        private final String                    namePattern;
        private final String                    artifactRole;
        private final Set<LayoutSegment>        definitions    = new LinkedHashSet<>();
        private final Map<String, ObservedPath> children       = new LinkedHashMap<>();
        private final Set<String>               unrecordedKeys = new HashSet<>();
        private final Set<String>               catalogEntryGUIDs = new LinkedHashSet<>();
        private       int                       matchCount     = 0;
        private       int                       unexpectedCount = 0;


        /**
         * Constructor.
         *
         * @param segmentType directory or file
         * @param namePattern name pattern of the matched specification, or the name of an unexpected file or directory
         * @param artifactRole role of the files or directories
         */
        ObservedPath(String segmentType,
                     String namePattern,
                     String artifactRole)
        {
            this.segmentType  = segmentType;
            this.namePattern  = namePattern;
            this.artifactRole = artifactRole;
        }
    }


    /**
     * Constructor.
     *
     * @param connectorContext access to open metadata
     * @param serviceName name of the calling connector, for messages
     * @param rootDirectory the monitored directory
     * @param folderGUID unique identifier of the FileFolder for the monitored directory
     */
    public FolderLayoutRecorder(ConnectorContextBase connectorContext,
                                String               serviceName,
                                File                 rootDirectory,
                                String               folderGUID)
    {
        this.connectorContext = connectorContext;
        this.serviceName      = serviceName;
        this.rootDirectory    = rootDirectory;
        this.folderGUID       = folderGUID;
    }


    /**
     * Retrieve the layout specifications that govern the monitored directory.
     *
     * @return the names of the layout specifications (empty if there are none)
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     * @throws IllegalArgumentException one of the path segments has a name pattern that is not valid
     */
    public List<String> loadLayouts() throws InvalidParameterException,
                                             PropertyServerException,
                                             UserNotAuthorizedException
    {
        List<String> specificationNames = new ArrayList<>();
        Set<String>  specificationGUIDs = new HashSet<>();

        FolderLayoutReader reader = new FolderLayoutReader(connectorContext.getOpenMetadataStore(), serviceName);

        for (GovernedFolderLayout governedLayout : reader.getGovernedLayouts(folderGUID))
        {
            /*
             * The same specification may be required by more than one governance definition.
             */
            FolderLayoutSpecification specification = governedLayout.specification();

            if ((! specification.isEmpty()) && (specificationGUIDs.add(specification.getGUID())))
            {
                governedLayouts.add(governedLayout);
                validators.add(new FolderLayoutValidator(specification));
                specificationNames.add((specification.getQualifiedName() != null) ? specification.getQualifiedName() : specification.getGUID());
            }
        }

        return specificationNames;
    }


    /**
     * Is the monitored directory governed by any layout specifications?
     *
     * @return boolean
     */
    public boolean hasLayouts()
    {
        return ! validators.isEmpty();
    }


    /**
     * Return the number of PathSegmentAttributes created since the recorder was set up.
     *
     * @return count
     */
    public int getNewSegmentCount()
    {
        return newSegmentCount;
    }


    /**
     * Return the number of catalogued files, directories and compound assets linked to their
     * PathSegmentAttribute since the recorder was set up.
     *
     * @return count
     */
    public int getNewPathLinkCount()
    {
        return newPathLinkCount;
    }


    /**
     * Return the number of PathSegmentAttributes deleted since the recorder was set up, because the files and
     * directories that they describe are no longer found.
     *
     * @return count
     */
    public int getRemovedSegmentCount()
    {
        return removedSegmentCount;
    }


    /**
     * Return the number of LiteralDataValues created since the recorder was set up.
     *
     * @return count
     */
    public int getNewDataValueCount()
    {
        return newDataValueCount;
    }


    /**
     * Return the names of the directories from the monitored directory down to a file or directory, ending with
     * its own name.
     *
     * @param file the file or directory
     * @return list of names, or null if it is not beneath the monitored directory
     */
    private List<String> getRelativeNames(File file)
    {
        Path rootPath = rootDirectory.toPath().toAbsolutePath().normalize();
        Path filePath = file.toPath().toAbsolutePath().normalize();

        if ((! filePath.startsWith(rootPath)) || (filePath.equals(rootPath)))
        {
            return null;
        }

        List<String> names = new ArrayList<>();

        for (Path name : rootPath.relativize(filePath))
        {
            names.add(name.toString());
        }

        return names;
    }


    /**
     * Return the artifact role for a group of files that are catalogued as one element.  There is only a
     * role for the group if the layout gives every one of its files the same role.
     *
     * @param memberFiles the files in the group
     * @param artifactRoles the artifact roles of the files in the directory that have one
     * @return artifact role or null
     */
    static String getSharedArtifactRole(List<File>        memberFiles,
                                        Map<File, String> artifactRoles)
    {
        if ((memberFiles == null) || (memberFiles.isEmpty()))
        {
            return null;
        }

        String sharedArtifactRole = artifactRoles.get(memberFiles.get(0));

        for (File memberFile : memberFiles)
        {
            if ((sharedArtifactRole == null) || (! sharedArtifactRole.equals(artifactRoles.get(memberFile))))
            {
                return null;
            }
        }

        return sharedArtifactRole;
    }


    /**
     * Match a file or directory against the layout specifications and remember what was found, ready to be
     * recorded when the monitored directory has been swept.
     *
     * @param file the file or directory
     * @return the artifact role of the path segment specification that it matches, or null
     * @throws IllegalArgumentException one of the path segments has a name pattern that is not valid
     */
    public String observe(File file)
    {
        List<String> names = this.getRelativeNames(file);

        if ((names == null) || (validators.isEmpty()))
        {
            return null;
        }

        String          artifactRole = null;
        boolean         matched      = false;
        List<PathMatch> unexpected   = new ArrayList<>();

        for (FolderLayoutValidator validator : validators)
        {
            PathMatch pathMatch = validator.matchPath(names, file.isDirectory());

            if (pathMatch.isMatched())
            {
                matched = true;

                this.rememberMatch(pathMatch.matchedSegments(), null);

                if (artifactRole == null)
                {
                    artifactRole = pathMatch.segment().getArtifactRole();
                }
            }
            else if (pathMatch.status() == PathMatchStatus.UNEXPECTED)
            {
                unexpected.add(pathMatch);
            }
        }

        /*
         * A file or directory that no specification matches, and at least one does not allow, is remembered by
         * name - but only where it is itself the one that is not allowed, not for everything beneath it.
         */
        if (! matched)
        {
            for (PathMatch pathMatch : unexpected)
            {
                if (pathMatch.matchedSegments().size() == names.size() - 1)
                {
                    this.rememberMatch(pathMatch.matchedSegments(), new ObservedPath(file.isDirectory() ? LayoutSegment.DIRECTORY : LayoutSegment.FILE,
                                                                                     names.get(names.size() - 1),
                                                                                     null));
                    break;
                }
            }
        }

        return artifactRole;
    }


    /**
     * Remember the path segments that a file or directory matched.
     *
     * @param matchedSegments the path segment specifications that were matched, from the monitored directory down
     * @param unexpectedPath the file or directory, if it is not allowed in the last of the matched directories
     */
    private void rememberMatch(List<LayoutSegment> matchedSegments,
                               ObservedPath        unexpectedPath)
    {
        ObservedPath parent = observedRoot;

        for (int i = 0; i < matchedSegments.size(); i++)
        {
            LayoutSegment segment = matchedSegments.get(i);
            String        key     = segment.getSegmentType() + ":" + segment.getNamePattern();
            ObservedPath  child   = parent.children.get(key);

            if (child == null)
            {
                child = new ObservedPath(segment.getSegmentType(), segment.getNamePattern(), segment.getArtifactRole());

                parent.children.put(key, child);
            }

            child.definitions.add(segment);

            /*
             * Each file or directory is observed once, so it is the last segment that has a new match.
             */
            if ((unexpectedPath == null) && (i == matchedSegments.size() - 1))
            {
                child.matchCount++;
            }

            parent = child;
        }

        if (unexpectedPath != null)
        {
            String key = unexpectedPath.segmentType + ":" + unexpectedPath.namePattern;

            if (! parent.children.containsKey(key))
            {
                if (parent.unexpectedCount < MAX_UNEXPECTED_SEGMENTS)
                {
                    unexpectedPath.matchCount = 1;
                    parent.unexpectedCount++;
                    parent.children.put(key, unexpectedPath);
                }
                else
                {
                    /*
                     * It is over the limit, so it is not added to the schema.  It is remembered so that, if it
                     * is in the schema already, it is not taken for a file or directory that has gone.
                     */
                    parent.unrecordedKeys.add(key);
                }
            }
        }
    }


    /**
     * Remember the catalog entry of a file or directory that has been observed, so that it is linked to the
     * PathSegmentAttribute for its path when the path names are recorded.  A compound asset that is a group of
     * files is remembered for each of its files.
     *
     * @param file the file or directory
     * @param elementGUID unique identifier of its catalog entry
     * @throws IllegalArgumentException one of the path segments has a name pattern that is not valid
     */
    public void rememberCatalogEntry(File   file,
                                     String elementGUID)
    {
        List<String> names = this.getRelativeNames(file);

        if ((names == null) || (elementGUID == null) || (validators.isEmpty()))
        {
            return;
        }

        String segmentType = file.isDirectory() ? LayoutSegment.DIRECTORY : LayoutSegment.FILE;

        for (FolderLayoutValidator validator : validators)
        {
            PathMatch    pathMatch    = validator.matchPath(names, file.isDirectory());
            ObservedPath observedPath = observedRoot;

            for (LayoutSegment segment : pathMatch.matchedSegments())
            {
                if (observedPath != null)
                {
                    observedPath = observedPath.children.get(segment.getSegmentType() + ":" + segment.getNamePattern());
                }
            }

            /*
             * A file or directory that is not allowed is recorded by name in the directory that it was found in.
             */
            if ((observedPath != null) &&
                (pathMatch.status() == PathMatchStatus.UNEXPECTED) &&
                (pathMatch.matchedSegments().size() == names.size() - 1))
            {
                observedPath = observedPath.children.get(segmentType + ":" + names.get(names.size() - 1));
            }
            else if (! pathMatch.isMatched())
            {
                observedPath = null;
            }

            if (observedPath != null)
            {
                observedPath.catalogEntryGUIDs.add(elementGUID);
            }
        }
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     * Token values
     */

    /**
     * Record the values of the tokens in the path of a catalogued file, directory or compound asset.  Only the
     * tokens whose PathSegmentToken relationship asks for the value to be recorded are used.
     *
     * @param file the file or directory
     * @param elementGUID unique identifier of its catalog entry
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     * @throws IllegalArgumentException one of the path segments has a name pattern that is not valid
     */
    public void recordTokenValues(File   file,
                                  String elementGUID) throws InvalidParameterException,
                                                             PropertyServerException,
                                                             UserNotAuthorizedException
    {
        List<String> names = this.getRelativeNames(file);

        if ((names == null) || (elementGUID == null) || (validators.isEmpty()))
        {
            return;
        }

        /*
         * The values by data value qualified name, with the token that each came from.  The tokens of the
         * directories above the file apply to it, even if the specification says nothing about the file itself.
         */
        Map<String, LayoutToken> tokens = new LinkedHashMap<>();
        Map<String, String>      values = new HashMap<>();

        for (FolderLayoutValidator validator : validators)
        {
            /*
             * Where a token has several descriptions, the matched name gives the one that applies.
             */
            for (LayoutNameMatch matchedName : validator.matchPath(names, file.isDirectory()).matchedNames())
            {
                for (LayoutToken token : matchedName.tokens().values())
                {
                    String value = matchedName.tokenValues().get(token.tokenName());

                    if ((token.recordValue()) && (token.dataFieldGUID() != null) && (value != null) && (! value.isEmpty()))
                    {
                        String qualifiedName = getDataValueQualifiedName(token, value);

                        tokens.putIfAbsent(qualifiedName, token);
                        values.put(qualifiedName, value);
                    }
                }
            }
        }

        if (tokens.isEmpty())
        {
            return;
        }

        /*
         * The catalog entry is at end 1 of ProcessingVariable.
         */
        Set<String> linkedDataValueGUIDs = new HashSet<>();

        for (RelatedMetadataElement relatedDataValue : this.getRelatedElements(elementGUID,
                                                                               1,
                                                                               OpenMetadataType.PROCESSING_VARIABLE_RELATIONSHIP.typeName,
                                                                               OpenMetadataType.DATA_VALUE.typeName))
        {
            linkedDataValueGUIDs.add(relatedDataValue.getElement().getElementGUID());
        }

        DataValueClient dataValueClient = connectorContext.getDataValueClient();
        int             position        = 0;

        for (Map.Entry<String, LayoutToken> token : tokens.entrySet())
        {
            String dataValueGUID = this.getDataValueGUID(token.getKey(), token.getValue(), values.get(token.getKey()));

            position++;

            if (! linkedDataValueGUIDs.contains(dataValueGUID))
            {
                ProcessingVariableProperties relationshipProperties = new ProcessingVariableProperties();

                relationshipProperties.setLabel(token.getValue().tokenName());
                relationshipProperties.setPosition(position);

                dataValueClient.linkProcessingVariable(elementGUID, dataValueGUID, dataValueClient.getMakeAnchorOptions(false), relationshipProperties);
            }
        }
    }


    /**
     * Return the qualified name of the data value for a value of a token.  Every file and directory with the same
     * value of the same data field shares a data value.
     *
     * @param token the token
     * @param value its value
     * @return qualified name
     */
    static String getDataValueQualifiedName(LayoutToken token,
                                            String      value)
    {
        String dataFieldName = (token.dataFieldQualifiedName() != null) ? token.dataFieldQualifiedName() : token.dataFieldGUID();

        return OpenMetadataType.LITERAL_DATA_VALUE.typeName + "::" + dataFieldName + "::" + value;
    }


    /**
     * Find or create the LiteralDataValue for a value of a token.
     *
     * @param qualifiedName qualified name of the data value
     * @param token the token
     * @param value its value
     * @return unique identifier of the data value
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private String getDataValueGUID(String      qualifiedName,
                                    LayoutToken token,
                                    String      value) throws InvalidParameterException,
                                                              PropertyServerException,
                                                              UserNotAuthorizedException
    {
        String dataValueGUID = dataValueGUIDs.get(qualifiedName);

        if (dataValueGUID != null)
        {
            return dataValueGUID;
        }

        OpenMetadataStore openMetadataStore = connectorContext.getOpenMetadataStore();

        dataValueGUID = openMetadataStore.getMetadataElementGUIDByUniqueName(qualifiedName, OpenMetadataProperty.QUALIFIED_NAME.name);

        if (dataValueGUID == null)
        {
            DataValueClient dataValueClient = connectorContext.getDataValueClient();
            String          fieldName       = (token.dataFieldDisplayName() != null) ? token.dataFieldDisplayName() : token.tokenName();

            LiteralDataValueProperties dataValueProperties = new LiteralDataValueProperties();

            dataValueProperties.setQualifiedName(qualifiedName);
            dataValueProperties.setDisplayName(fieldName + " = " + value);
            dataValueProperties.setDescription("A value of " + fieldName + " found in the name of a file or directory.");
            dataValueProperties.setDataType((token.dataType() != null) ? token.dataType() : "string");
            dataValueProperties.setDataValue(value);

            NewElementOptions newElementOptions = new NewElementOptions(dataValueClient.getMetadataSourceOptions());

            newElementOptions.setIsOwnAnchor(true);

            dataValueGUID = dataValueClient.createDataValue(newElementOptions, null, dataValueProperties, null);

            newDataValueCount++;

            /*
             * The data value belongs to its data field, and was checked against the data field's data class when
             * the name of the file or directory was matched.
             */
            FolderLayoutClient folderLayoutClient = connectorContext.getFolderLayoutClient();

            folderLayoutClient.linkDataFieldValue(token.dataFieldGUID(), dataValueGUID, folderLayoutClient.getMakeAnchorOptions(false), null);

            if (token.dataClassGUID() != null)
            {
                DataValueSpecificationClient dataValueSpecificationClient = connectorContext.getDataValueSpecificationClient();

                dataValueSpecificationClient.linkDataValueAssignment(dataValueGUID,
                                                                     token.dataClassGUID(),
                                                                     dataValueSpecificationClient.getMakeAnchorOptions(false),
                                                                     null);
            }
        }

        dataValueGUIDs.put(qualifiedName, dataValueGUID);

        return dataValueGUID;
    }


    /*
     * -------------------------------------------------------------------------------------------------------
     * Directory schema
     */

    /**
     * Record the path segments that were found in the DirectorySchemaType of the monitored directory's
     * FileFolder.  The DirectorySchemaType is created if the FileFolder has no schema.  Nothing is recorded if
     * the FileFolder has a schema of another type.
     *
     * @return unique identifier of the DirectorySchemaType, or null if nothing was recorded
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    public String recordObservedPaths() throws InvalidParameterException,
                                               PropertyServerException,
                                               UserNotAuthorizedException
    {
        final String methodName = "recordObservedPaths";

        if (observedRoot.children.isEmpty())
        {
            return null;
        }

        OpenMetadataStore openMetadataStore = connectorContext.getOpenMetadataStore();

        /*
         * The FileFolder is at end 1 of the Schema relationship.
         */
        String schemaTypeGUID          = null;
        String schemaTypeQualifiedName = null;

        List<RelatedMetadataElement> schemaTypes = this.getRelatedElements(folderGUID,
                                                                           1,
                                                                           OpenMetadataType.SCHEMA_RELATIONSHIP.typeName,
                                                                           OpenMetadataType.SCHEMA_TYPE.typeName);

        for (RelatedMetadataElement schemaType : schemaTypes)
        {
            if (propertyHelper.isTypeOf(schemaType.getElement(), OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName))
            {
                schemaTypeGUID          = schemaType.getElement().getElementGUID();
                schemaTypeQualifiedName = propertyHelper.getStringProperty(serviceName,
                                                                           OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                           schemaType.getElement().getElementProperties(),
                                                                           methodName);
                break;
            }
        }

        if (schemaTypeGUID == null)
        {
            if (! schemaTypes.isEmpty())
            {
                return null;
            }

            OpenMetadataElement folder = openMetadataStore.getMetadataElementByGUID(folderGUID);

            String folderQualifiedName = (folder == null) ? null : propertyHelper.getStringProperty(serviceName,
                                                                                                    OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                                    folder.getElementProperties(),
                                                                                                    methodName);

            schemaTypeQualifiedName = OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName + "::" + ((folderQualifiedName != null) ? folderQualifiedName : folderGUID);

            SchemaTypeClient schemaTypeClient = connectorContext.getSchemaTypeClient(OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName);

            NewElementOptions newElementOptions = new NewElementOptions(schemaTypeClient.getMetadataSourceOptions());

            newElementOptions.setAnchorGUID(folderGUID);
            newElementOptions.setIsOwnAnchor(false);
            newElementOptions.setParentGUID(folderGUID);
            newElementOptions.setParentAtEnd1(true);
            newElementOptions.setParentRelationshipTypeName(OpenMetadataType.SCHEMA_RELATIONSHIP.typeName);

            DirectorySchemaTypeProperties schemaTypeProperties = new DirectorySchemaTypeProperties();

            schemaTypeProperties.setQualifiedName(schemaTypeQualifiedName);
            schemaTypeProperties.setDisplayName("Path names found in " + rootDirectory.getName());
            schemaTypeProperties.setDescription("The files and directories found beneath " + rootDirectory.getName() + " that match the layout specifications that govern it.");

            schemaTypeGUID = schemaTypeClient.createSchemaType(newElementOptions, null, schemaTypeProperties, null);
        }

        /*
         * The DirectorySchemaType is at end 2 of DirectorySchemaTypeDefinition.
         */
        Set<String> linkedSpecificationGUIDs = new HashSet<>();

        for (RelatedMetadataElement relatedSpecification : this.getRelatedElements(schemaTypeGUID,
                                                                                   2,
                                                                                   OpenMetadataType.DIRECTORY_SCHEMA_TYPE_DEFINITION_RELATIONSHIP.typeName,
                                                                                   OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName))
        {
            linkedSpecificationGUIDs.add(relatedSpecification.getElement().getElementGUID());
        }

        FolderLayoutClient folderLayoutClient = connectorContext.getFolderLayoutClient();

        for (GovernedFolderLayout governedLayout : governedLayouts)
        {
            String specificationGUID = governedLayout.specification().getGUID();

            if ((specificationGUID != null) && (linkedSpecificationGUIDs.add(specificationGUID)))
            {
                folderLayoutClient.linkDirectorySchemaTypeDefinition(specificationGUID, schemaTypeGUID, folderLayoutClient.getMakeAnchorOptions(false), null);
            }
        }

        this.recordObservedPaths(schemaTypeQualifiedName,
                                 "",
                                 schemaTypeGUID,
                                 OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName,
                                 observedRoot);

        return schemaTypeGUID;
    }


    /**
     * Record the path segments found in a directory, and those found inside them.
     *
     * @param schemaTypeQualifiedName unique name of the DirectorySchemaType
     * @param parentPath path pattern of the directory, ending in / unless it is empty
     * @param parentGUID unique identifier of the DirectorySchemaType or the PathSegmentAttribute of the directory
     * @param relationshipTypeName AttributeForSchema or NestedSchemaAttribute
     * @param observedDirectory the path segments found in the directory
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private void recordObservedPaths(String       schemaTypeQualifiedName,
                                     String       parentPath,
                                     String       parentGUID,
                                     String       relationshipTypeName,
                                     ObservedPath observedDirectory) throws InvalidParameterException,
                                                                            PropertyServerException,
                                                                            UserNotAuthorizedException
    {
        final String methodName = "recordObservedPaths";

        /*
         * The path segments already recorded for the directory.  The parent is at end 1 of both relationships.
         */
        Map<String, OpenMetadataElement> recordedSegments = new HashMap<>();

        for (RelatedMetadataElement relatedSegment : this.getRelatedElements(parentGUID,
                                                                             1,
                                                                             relationshipTypeName,
                                                                             OpenMetadataType.PATH_SEGMENT_ATTRIBUTE.typeName))
        {
            String segmentType = propertyHelper.getStringProperty(serviceName,
                                                                  OpenMetadataProperty.SEGMENT_TYPE.name,
                                                                  relatedSegment.getElement().getElementProperties(),
                                                                  methodName);
            String namePattern = propertyHelper.getStringProperty(serviceName,
                                                                  OpenMetadataProperty.NAME_PATTERN.name,
                                                                  relatedSegment.getElement().getElementProperties(),
                                                                  methodName);

            recordedSegments.putIfAbsent(segmentType + ":" + namePattern, relatedSegment.getElement());
        }

        SchemaAttributeClient schemaAttributeClient = connectorContext.getSchemaAttributeClient(OpenMetadataType.PATH_SEGMENT_ATTRIBUTE.typeName);
        FolderLayoutClient    folderLayoutClient    = connectorContext.getFolderLayoutClient();
        int                   position              = recordedSegments.size();

        for (Map.Entry<String, ObservedPath> observedEntry : observedDirectory.children.entrySet())
        {
            ObservedPath        observedPath  = observedEntry.getValue();
            String              path          = parentPath + observedPath.namePattern + (LayoutSegment.DIRECTORY.equals(observedPath.segmentType) ? "/" : "");
            boolean             multiple      = observedPath.matchCount > 1;
            OpenMetadataElement recorded      = recordedSegments.get(observedEntry.getKey());
            String              attributeGUID;

            if (recorded == null)
            {
                position++;

                PartOfRelationshipProperties relationshipProperties;

                if (OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName.equals(relationshipTypeName))
                {
                    relationshipProperties = new AttributeForSchemaProperties();
                }
                else
                {
                    relationshipProperties = new NestedSchemaAttributeProperties();
                }

                relationshipProperties.setPosition(position);

                NewElementOptions newElementOptions = new NewElementOptions(schemaAttributeClient.getMetadataSourceOptions());

                newElementOptions.setAnchorGUID(folderGUID);
                newElementOptions.setIsOwnAnchor(false);
                newElementOptions.setParentGUID(parentGUID);
                newElementOptions.setParentAtEnd1(true);
                newElementOptions.setParentRelationshipTypeName(relationshipTypeName);

                PathSegmentAttributeProperties attributeProperties = new PathSegmentAttributeProperties();

                attributeProperties.setQualifiedName(schemaTypeQualifiedName + "::" + path);
                attributeProperties.setDisplayName(observedPath.namePattern);
                attributeProperties.setSegmentType(observedPath.segmentType);
                attributeProperties.setNamePattern(observedPath.namePattern);
                attributeProperties.setMultiple(multiple);
                attributeProperties.setArtifactRole(observedPath.artifactRole);

                attributeGUID = schemaAttributeClient.createSchemaAttribute(newElementOptions, null, attributeProperties, relationshipProperties);

                newSegmentCount++;
            }
            else
            {
                attributeGUID = recorded.getElementGUID();

                /*
                 * More than one file or directory may match now, when only one did before.  The reverse is
                 * not recorded: a file that has gone may have been one of many.
                 */
                Boolean recordedMultiple = propertyHelper.getNullableBooleanProperty(serviceName,
                                                                                     OpenMetadataProperty.MULTIPLE.name,
                                                                                     recorded.getElementProperties(),
                                                                                     methodName);

                if ((multiple) && (! Boolean.TRUE.equals(recordedMultiple)))
                {
                    PathSegmentAttributeProperties attributeProperties = new PathSegmentAttributeProperties();

                    attributeProperties.setMultiple(true);

                    schemaAttributeClient.updateSchemaAttribute(attributeGUID, schemaAttributeClient.getUpdateOptions(true), attributeProperties);
                }
            }

            /*
             * The PathSegmentAttribute is at end 2 of PathSegmentDefinition.
             */
            if (! observedPath.definitions.isEmpty())
            {
                Set<String> linkedSegmentGUIDs = new HashSet<>();

                if (recorded != null)
                {
                    for (RelatedMetadataElement relatedSpecification : this.getRelatedElements(attributeGUID,
                                                                                               2,
                                                                                               OpenMetadataType.PATH_SEGMENT_DEFINITION_RELATIONSHIP.typeName,
                                                                                               OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName))
                    {
                        linkedSegmentGUIDs.add(relatedSpecification.getElement().getElementGUID());
                    }
                }

                for (LayoutSegment definition : observedPath.definitions)
                {
                    if ((definition.getGUID() != null) && (linkedSegmentGUIDs.add(definition.getGUID())))
                    {
                        folderLayoutClient.linkPathSegmentDefinition(definition.getGUID(), attributeGUID, folderLayoutClient.getMakeAnchorOptions(false), null);
                    }
                }
            }

            this.linkCatalogEntries(attributeGUID, observedPath, recorded != null);

            /*
             * A path segment that was already recorded is visited even if nothing was found inside it this time,
             * so that the path segments nested in it that are no longer found are removed.
             */
            if ((! observedPath.children.isEmpty()) || (recorded != null))
            {
                this.recordObservedPaths(schemaTypeQualifiedName,
                                         path,
                                         attributeGUID,
                                         OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName,
                                         observedPath);
            }
        }

        /*
         * Remove the path segments whose files and directories are no longer found.
         */
        for (Map.Entry<String, OpenMetadataElement> recordedEntry : recordedSegments.entrySet())
        {
            if ((! observedDirectory.children.containsKey(recordedEntry.getKey())) &&
                (! observedDirectory.unrecordedKeys.contains(recordedEntry.getKey())))
            {
                this.removePathSegment(recordedEntry.getValue().getElementGUID());
            }
        }
    }


    /**
     * Link the catalog entries of the files and directories that were found for a path segment to its
     * PathSegmentAttribute.  The catalog entry is the source element of the LineageMapping relationship and
     * the PathSegmentAttribute is the target element.
     *
     * @param attributeGUID unique identifier of the PathSegmentAttribute
     * @param observedPath the path segment that was found
     * @param alreadyRecorded was the PathSegmentAttribute recorded by an earlier sweep?
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private void linkCatalogEntries(String       attributeGUID,
                                    ObservedPath observedPath,
                                    boolean      alreadyRecorded) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        if (observedPath.catalogEntryGUIDs.isEmpty())
        {
            return;
        }

        /*
         * The PathSegmentAttribute is at end 2 of LineageMapping.
         */
        Set<String> linkedCatalogEntryGUIDs = new HashSet<>();

        if (alreadyRecorded)
        {
            for (RelatedMetadataElement relatedCatalogEntry : this.getRelatedElements(attributeGUID,
                                                                                      2,
                                                                                      OpenMetadataType.LINEAGE_MAPPING_RELATIONSHIP.typeName,
                                                                                      OpenMetadataType.ASSET.typeName))
            {
                linkedCatalogEntryGUIDs.add(relatedCatalogEntry.getElement().getElementGUID());
            }
        }

        LineageClient lineageClient = connectorContext.getLineageClient();

        for (String catalogEntryGUID : observedPath.catalogEntryGUIDs)
        {
            if (linkedCatalogEntryGUIDs.add(catalogEntryGUID))
            {
                LineageMappingProperties relationshipProperties = new LineageMappingProperties();

                relationshipProperties.setLabel(PATH_SEGMENT_LABEL);
                relationshipProperties.setDescription("The path name of the " + observedPath.segmentType + " matches " + observedPath.namePattern + ".");

                lineageClient.linkLineage(catalogEntryGUID,
                                          attributeGUID,
                                          OpenMetadataType.LINEAGE_MAPPING_RELATIONSHIP.typeName,
                                          lineageClient.getMakeAnchorOptions(false),
                                          relationshipProperties);

                newPathLinkCount++;
            }
        }
    }


    /**
     * Delete a PathSegmentAttribute, and the PathSegmentAttributes nested in it.  The nested ones are deleted
     * first so that none is left behind.
     *
     * @param attributeGUID unique identifier of the PathSegmentAttribute
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private void removePathSegment(String attributeGUID) throws InvalidParameterException,
                                                                 PropertyServerException,
                                                                 UserNotAuthorizedException
    {
        for (RelatedMetadataElement nestedSegment : this.getRelatedElements(attributeGUID,
                                                                            1,
                                                                            OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName,
                                                                            OpenMetadataType.PATH_SEGMENT_ATTRIBUTE.typeName))
        {
            this.removePathSegment(nestedSegment.getElement().getElementGUID());
        }

        SchemaAttributeClient schemaAttributeClient = connectorContext.getSchemaAttributeClient(OpenMetadataType.PATH_SEGMENT_ATTRIBUTE.typeName);

        schemaAttributeClient.deleteSchemaAttribute(attributeGUID, schemaAttributeClient.getDeleteOptions(false));

        removedSegmentCount++;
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
        OpenMetadataStore            openMetadataStore = connectorContext.getOpenMetadataStore();
        List<RelatedMetadataElement> elements          = new ArrayList<>();
        int                          pageSize          = openMetadataStore.getMaxPagingSize();
        int                          startFrom         = 0;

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
