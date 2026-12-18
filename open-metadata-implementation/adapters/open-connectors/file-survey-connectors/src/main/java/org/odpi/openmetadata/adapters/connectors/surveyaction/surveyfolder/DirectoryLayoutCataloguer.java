/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.DirectoryLayout;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.PathSegment;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ConnectorContextBase;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.FolderLayoutClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.AllowedPathSegmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataFolderLayoutSpecificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.PathGrammarProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.PathSegmentSpecificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.RequiredPathSegmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.List;

/**
 * DirectoryLayoutCataloguer stores a directory layout in open metadata as a DataFolderLayoutSpecification.
 * <ul>
 *     <li>Each segment of the layout is a PathSegmentSpecification that is declared by the specification with
 *     PathGrammar and anchored to it.</li>
 *     <li>Each segment is linked to the folder that it is expected in with AllowedPathSegment: the specification
 *     for a segment at the top of the layout, and the PathSegmentSpecification of its parent directory for the
 *     others.  The relationship says whether more than one file or directory may match it.</li>
 *     <li>A segment that is not optional is also linked to its folder with RequiredPathSegment.</li>
 * </ul>
 */
public class DirectoryLayoutCataloguer
{
    private final FolderLayoutClient folderLayoutClient;


    /**
     * Constructor.
     *
     * @param connectorContext access to open metadata
     */
    public DirectoryLayoutCataloguer(ConnectorContextBase connectorContext)
    {
        this.folderLayoutClient = connectorContext.getFolderLayoutClient();
    }


    /**
     * Create a DataFolderLayoutSpecification for a layout.  The specification is its own anchor.  Link a
     * governance definition (typically a LayoutStandardRule) to it with DataFolderLayoutDefinition, and the
     * governance definition to each directory with GovernedBy, to have the directories checked against it.
     *
     * More than one version of a layout can be in use at one time, so the version identifier is part of the
     * unique name of the specification, and of each of its path segments.
     *
     * @param name unique name for the layout, without its version
     * @param versionIdentifier version of the layout (null if it is not versioned)
     * @param displayName display name for the DataFolderLayoutSpecification
     * @param description description of the layout
     * @param layout layout to store
     * @return unique identifier of the DataFolderLayoutSpecification
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    public String catalogLayout(String          name,
                                String          versionIdentifier,
                                String          displayName,
                                String          description,
                                DirectoryLayout layout) throws InvalidParameterException,
                                                               PropertyServerException,
                                                               UserNotAuthorizedException
    {
        NewElementOptions newElementOptions = new NewElementOptions(folderLayoutClient.getMetadataSourceOptions());

        newElementOptions.setIsOwnAnchor(true);

        String qualifiedName = getVersionedQualifiedName(name, versionIdentifier);

        DataFolderLayoutSpecificationProperties specificationProperties = new DataFolderLayoutSpecificationProperties();

        specificationProperties.setQualifiedName(qualifiedName);
        specificationProperties.setVersionIdentifier(versionIdentifier);
        specificationProperties.setDisplayName(displayName);
        specificationProperties.setDescription(description);

        String specificationGUID = folderLayoutClient.createDataFolderLayoutSpecification(newElementOptions, null, specificationProperties, null);

        this.catalogSegments(qualifiedName, versionIdentifier, "", specificationGUID, specificationGUID, layout.getSegments());

        return specificationGUID;
    }


    /**
     * Return the unique name of a version of a layout.  The path segments of the layout add their path to it.
     *
     * @param name unique name for the layout, without its version
     * @param versionIdentifier version of the layout (null if it is not versioned)
     * @return qualified name
     */
    public static String getVersionedQualifiedName(String name,
                                                   String versionIdentifier)
    {
        if ((versionIdentifier == null) || (versionIdentifier.isBlank()))
        {
            return name;
        }

        return name + "::" + versionIdentifier;
    }


    /**
     * Create the PathSegmentSpecifications for the segments expected in a folder, and the segments nested in them.
     *
     * @param specificationQualifiedName unique name of the DataFolderLayoutSpecification, including its version
     * @param versionIdentifier version of the layout (null if it is not versioned)
     * @param parentPath path pattern of the folder, ending in / unless it is empty
     * @param specificationGUID unique identifier of the DataFolderLayoutSpecification
     * @param folderGUID unique identifier of the DataFolderLayoutSpecification (for the top-level folder) or of
     *                   the PathSegmentSpecification of the folder
     * @param segments segments to store
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private void catalogSegments(String            specificationQualifiedName,
                                 String            versionIdentifier,
                                 String            parentPath,
                                 String            specificationGUID,
                                 String            folderGUID,
                                 List<PathSegment> segments) throws InvalidParameterException,
                                                                    PropertyServerException,
                                                                    UserNotAuthorizedException
    {
        for (PathSegment segment : segments)
        {
            String path = parentPath + segment.getNamePattern() + (segment.isDirectory() ? "/" : "");

            /*
             * The specification declares the segment, and is its anchor.
             */
            NewElementOptions newElementOptions = new NewElementOptions(folderLayoutClient.getMetadataSourceOptions());

            newElementOptions.setAnchorGUID(specificationGUID);
            newElementOptions.setIsOwnAnchor(false);
            newElementOptions.setParentGUID(specificationGUID);
            newElementOptions.setParentAtEnd1(true);
            newElementOptions.setParentRelationshipTypeName(OpenMetadataType.PATH_GRAMMAR_RELATIONSHIP.typeName);

            PathSegmentSpecificationProperties segmentProperties = new PathSegmentSpecificationProperties();

            segmentProperties.setQualifiedName(specificationQualifiedName + "::" + path);
            segmentProperties.setVersionIdentifier(versionIdentifier);
            segmentProperties.setDisplayName(segment.getNamePattern());
            segmentProperties.setSegmentType(segment.getSegmentType());
            segmentProperties.setNamePattern(segment.getNamePattern());
            segmentProperties.setArtifactRole(segment.getArtifactRole());

            String segmentGUID = folderLayoutClient.createPathSegmentSpecification(newElementOptions, null, segmentProperties, new PathGrammarProperties());

            /*
             * The rules for the folder that the segment is expected in.
             */
            AllowedPathSegmentProperties allowedProperties = new AllowedPathSegmentProperties();

            allowedProperties.setLabel(DirectoryLayout.getAllowedRuleId(path));
            allowedProperties.setMultiple(segment.isMultiple());

            folderLayoutClient.linkAllowedPathSegment(folderGUID, segmentGUID, folderLayoutClient.getMakeAnchorOptions(false), allowedProperties);

            if (segment.isRequired())
            {
                RequiredPathSegmentProperties requiredProperties = new RequiredPathSegmentProperties();

                requiredProperties.setLabel(DirectoryLayout.getRequiredRuleId(path));

                folderLayoutClient.linkRequiredPathSegment(folderGUID, segmentGUID, folderLayoutClient.getMakeAnchorOptions(false), requiredProperties);
            }

            if (segment.isDirectory())
            {
                this.catalogSegments(specificationQualifiedName, versionIdentifier, path, specificationGUID, segmentGUID, segment.getChildren());
            }
        }
    }
}
