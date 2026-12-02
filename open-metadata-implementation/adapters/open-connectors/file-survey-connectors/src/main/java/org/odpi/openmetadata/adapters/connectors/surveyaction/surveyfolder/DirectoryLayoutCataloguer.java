/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.DirectoryLayout;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.PathSegment;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ConnectorContextBase;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.SchemaAttributeClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.SchemaTypeClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.PartOfRelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.AttributeForSchemaProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.DirectorySchemaTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.NestedSchemaAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.PathSegmentAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.List;

/**
 * DirectoryLayoutCataloguer stores a directory layout in open metadata as a DirectorySchemaType with a
 * PathSegmentAttribute for each expected file and directory.  It is how a layout proposed by the folder
 * survey - or one written by hand as a template - becomes the layout standard for a directory.
 */
public class DirectoryLayoutCataloguer
{
    private final SchemaTypeClient      schemaTypeClient;
    private final SchemaAttributeClient schemaAttributeClient;


    /**
     * Constructor.
     *
     * @param connectorContext access to open metadata
     */
    public DirectoryLayoutCataloguer(ConnectorContextBase connectorContext)
    {
        this.schemaTypeClient      = connectorContext.getSchemaTypeClient(OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName);
        this.schemaAttributeClient = connectorContext.getSchemaAttributeClient(OpenMetadataType.PATH_SEGMENT_ATTRIBUTE.typeName);
    }


    /**
     * Create a DirectorySchemaType for a layout.
     * <ul>
     *     <li>If a folder is supplied, the DirectorySchemaType is attached to it with the Schema relationship
     *     and anchored to it, so it is the layout for that directory alone and is deleted with it.</li>
     *     <li>If no folder is supplied, the DirectorySchemaType is its own anchor.  Link a LayoutStandardRule
     *     to it with ImplementedBy, and the rule to each directory with GovernedBy, to share the layout.</li>
     * </ul>
     *
     * @param qualifiedName unique name for the DirectorySchemaType
     * @param displayName display name for the DirectorySchemaType
     * @param description description of the layout
     * @param layout the layout
     * @param folderGUID unique identifier of the FileFolder to attach the layout to (may be null)
     * @return unique identifier of the DirectorySchemaType
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    public String catalogLayout(String          qualifiedName,
                                String          displayName,
                                String          description,
                                DirectoryLayout layout,
                                String          folderGUID) throws InvalidParameterException,
                                                                   PropertyServerException,
                                                                   UserNotAuthorizedException
    {
        NewElementOptions newElementOptions = new NewElementOptions(schemaTypeClient.getMetadataSourceOptions());

        if (folderGUID != null)
        {
            newElementOptions.setAnchorGUID(folderGUID);
            newElementOptions.setIsOwnAnchor(false);
            newElementOptions.setParentGUID(folderGUID);
            newElementOptions.setParentAtEnd1(true);
            newElementOptions.setParentRelationshipTypeName(OpenMetadataType.SCHEMA_RELATIONSHIP.typeName);
        }
        else
        {
            newElementOptions.setIsOwnAnchor(true);
        }

        DirectorySchemaTypeProperties schemaTypeProperties = new DirectorySchemaTypeProperties();

        schemaTypeProperties.setQualifiedName(qualifiedName);
        schemaTypeProperties.setDisplayName(displayName);
        schemaTypeProperties.setDescription(description);

        String schemaTypeGUID = schemaTypeClient.createSchemaType(newElementOptions, null, schemaTypeProperties, null);

        this.catalogSegments(qualifiedName,
                             "",
                             (folderGUID != null) ? folderGUID : schemaTypeGUID,
                             schemaTypeGUID,
                             OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName,
                             layout.getSegments());

        return schemaTypeGUID;
    }


    /**
     * Create the PathSegmentAttributes for a list of segments, and the segments nested in them.
     *
     * @param schemaTypeQualifiedName unique name of the DirectorySchemaType
     * @param parentPath path pattern of the parent directory, ending in / unless it is empty
     * @param anchorGUID unique identifier of the anchor for the new elements
     * @param parentGUID unique identifier of the DirectorySchemaType or the parent PathSegmentAttribute
     * @param relationshipTypeName AttributeForSchema or NestedSchemaAttribute
     * @param segments segments to store
     * @throws InvalidParameterException one of the parameters is invalid
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    private void catalogSegments(String            schemaTypeQualifiedName,
                                 String            parentPath,
                                 String            anchorGUID,
                                 String            parentGUID,
                                 String            relationshipTypeName,
                                 List<PathSegment> segments) throws InvalidParameterException,
                                                                    PropertyServerException,
                                                                    UserNotAuthorizedException
    {
        int position = 0;

        for (PathSegment segment : segments)
        {
            String path = parentPath + segment.getNamePattern() + (segment.isDirectory() ? "/" : "");

            /*
             * The position keeps the segments in the order they were written in.
             */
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

            newElementOptions.setAnchorGUID(anchorGUID);
            newElementOptions.setIsOwnAnchor(false);
            newElementOptions.setParentGUID(parentGUID);
            newElementOptions.setParentAtEnd1(true);
            newElementOptions.setParentRelationshipTypeName(relationshipTypeName);

            PathSegmentAttributeProperties attributeProperties = new PathSegmentAttributeProperties();

            attributeProperties.setQualifiedName(schemaTypeQualifiedName + "::" + path);
            attributeProperties.setDisplayName(segment.getNamePattern());
            attributeProperties.setSegmentType(segment.getSegmentType());
            attributeProperties.setNamePattern(segment.getNamePattern());
            attributeProperties.setRequired(segment.isRequired());
            attributeProperties.setMultiple(segment.isMultiple());
            attributeProperties.setArtifactRole(segment.getArtifactRole());

            String attributeGUID = schemaAttributeClient.createSchemaAttribute(newElementOptions, null, attributeProperties, relationshipProperties);

            if (segment.isDirectory())
            {
                this.catalogSegments(schemaTypeQualifiedName,
                                     path,
                                     anchorGUID,
                                     attributeGUID,
                                     OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName,
                                     segment.getChildren());
            }
        }
    }
}
