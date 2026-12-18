/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.properties.schema;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * DirectorySchemaTypeProperties describes the path names of the files and directories found beneath a directory.
 * Each name pattern that was found is described by a PathSegmentAttribute.  The layout that the directory is
 * expected to follow is described by a DataFolderLayoutSpecification.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class DirectorySchemaTypeProperties extends RootSchemaTypeProperties
{
    /**
     * Default constructor
     */
    public DirectorySchemaTypeProperties()
    {
        super();
        super.typeName = OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName;
    }


    /**
     * Copy/clone constructor.
     *
     * @param template object to copy
     */
    public DirectorySchemaTypeProperties(DirectorySchemaTypeProperties template)
    {
        super(template);
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "DirectorySchemaTypeProperties{" +
                "} " + super.toString();
    }
}
