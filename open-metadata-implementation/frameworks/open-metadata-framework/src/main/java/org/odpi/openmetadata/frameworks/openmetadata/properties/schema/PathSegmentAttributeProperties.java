/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.properties.schema;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * PathSegmentAttributeProperties describes a file or directory that is expected at one level of a directory layout.
 * The segments for the next level down are nested inside it.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class PathSegmentAttributeProperties extends SchemaAttributeProperties
{
    private String  segmentType  = null;
    private String  namePattern  = null;
    private Boolean required     = null;
    private Boolean multiple     = null;
    private String  artifactRole = null;


    /**
     * Default constructor
     */
    public PathSegmentAttributeProperties()
    {
        super();
        super.typeName = OpenMetadataType.PATH_SEGMENT_ATTRIBUTE.typeName;
    }


    /**
     * Copy/clone constructor.
     *
     * @param template object to copy
     */
    public PathSegmentAttributeProperties(PathSegmentAttributeProperties template)
    {
        super(template);

        if (template != null)
        {
            this.segmentType  = template.getSegmentType();
            this.namePattern  = template.getNamePattern();
            this.required     = template.getRequired();
            this.multiple     = template.getMultiple();
            this.artifactRole = template.getArtifactRole();
        }
    }


    /**
     * Return whether the segment is a directory or a file.
     *
     * @return string
     */
    public String getSegmentType()
    {
        return segmentType;
    }


    /**
     * Set up whether the segment is a directory or a file.
     *
     * @param segmentType string
     */
    public void setSegmentType(String segmentType)
    {
        this.segmentType = segmentType;
    }


    /**
     * Return the pattern that the name of the file or directory must match.  Literal text matches itself, {name} matches a variable value and {name:regex} matches a variable value that also matches the regular expression.
     *
     * @return string
     */
    public String getNamePattern()
    {
        return namePattern;
    }


    /**
     * Set up the pattern that the name of the file or directory must match.  Literal text matches itself, {name} matches a variable value and {name:regex} matches a variable value that also matches the regular expression.
     *
     * @param namePattern string
     */
    public void setNamePattern(String namePattern)
    {
        this.namePattern = namePattern;
    }


    /**
     * Return whether a file or directory matching this segment must be present.
     *
     * @return boolean
     */
    public Boolean getRequired()
    {
        return required;
    }


    /**
     * Set up whether a file or directory matching this segment must be present.
     *
     * @param required boolean
     */
    public void setRequired(Boolean required)
    {
        this.required = required;
    }


    /**
     * Return whether more than one file or directory in the same parent directory may match this segment.
     *
     * @return boolean
     */
    public Boolean getMultiple()
    {
        return multiple;
    }


    /**
     * Set up whether more than one file or directory in the same parent directory may match this segment.
     *
     * @param multiple boolean
     */
    public void setMultiple(Boolean multiple)
    {
        this.multiple = multiple;
    }


    /**
     * Return the role that the matching file or directory plays, such as input deck, solver log or results summary.
     *
     * @return string
     */
    public String getArtifactRole()
    {
        return artifactRole;
    }


    /**
     * Set up the role that the matching file or directory plays, such as input deck, solver log or results summary.
     *
     * @param artifactRole string
     */
    public void setArtifactRole(String artifactRole)
    {
        this.artifactRole = artifactRole;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "PathSegmentAttributeProperties{" +
                "segmentType='" + segmentType + '\'' +
                ", namePattern='" + namePattern + '\'' +
                ", required=" + required +
                ", multiple=" + multiple +
                ", artifactRole='" + artifactRole + '\'' +
                "} " + super.toString();
    }


    /**
     * Compare the values of the supplied object with those stored in the current object.
     *
     * @param objectToCompare supplied object
     * @return boolean result of comparison
     */
    @Override
    public boolean equals(Object objectToCompare)
    {
        if (this == objectToCompare)
        {
            return true;
        }
        if (objectToCompare == null || getClass() != objectToCompare.getClass())
        {
            return false;
        }
        if (!super.equals(objectToCompare))
        {
            return false;
        }
        PathSegmentAttributeProperties that = (PathSegmentAttributeProperties) objectToCompare;
        return Objects.equals(segmentType, that.segmentType) &&
                Objects.equals(namePattern, that.namePattern) &&
                Objects.equals(required, that.required) &&
                Objects.equals(multiple, that.multiple) &&
                Objects.equals(artifactRole, that.artifactRole);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), segmentType, namePattern, required, multiple, artifactRole);
    }
}
