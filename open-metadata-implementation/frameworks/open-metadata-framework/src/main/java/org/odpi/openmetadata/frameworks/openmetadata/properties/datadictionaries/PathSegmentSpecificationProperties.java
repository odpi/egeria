/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AuthoredReferenceableProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * PathSegmentSpecificationProperties describes a specification of the name of one kind of file or directory in a data folder layout.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class PathSegmentSpecificationProperties extends AuthoredReferenceableProperties
{
    private String segmentType  = null;
    private String namePattern  = null;
    private String artifactRole = null;
    private String tokenSeparator = null;
    private String keySeparator = null;


    /**
     * Default constructor
     */
    public PathSegmentSpecificationProperties()
    {
        super();
        super.typeName = OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName;
    }


    /**
     * Copy/clone constructor.
     *
     * @param template object to copy
     */
    public PathSegmentSpecificationProperties(PathSegmentSpecificationProperties template)
    {
        super(template);

        if (template != null)
        {
            segmentType  = template.getSegmentType();
            namePattern  = template.getNamePattern();
            artifactRole = template.getArtifactRole();
            tokenSeparator = template.getTokenSeparator();
            keySeparator = template.getKeySeparator();
        }
    }


    /**
     * Return whether this segment is a directory or a file.
     *
     * @return string
     */
    public String getSegmentType()
    {
        return segmentType;
    }


    /**
     * Set up whether this segment is a directory or a file.
     *
     * @param segmentType string
     */
    public void setSegmentType(String segmentType)
    {
        this.segmentType = segmentType;
    }


    /**
     * Return the pattern that the name of the file or directory must match.  Literal text matches itself;
     * {name} is a token and {name:regex} is a token that must also match the regular expression.
     *
     * @return string
     */
    public String getNamePattern()
    {
        return namePattern;
    }


    /**
     * Set up the pattern that the name of the file or directory must match.  Literal text matches itself;
     * {name} is a token and {name:regex} is a token that must also match the regular expression.
     *
     * @param namePattern string
     */
    public void setNamePattern(String namePattern)
    {
        this.namePattern = namePattern;
    }


    /**
     * Return the role that a matching file or directory plays, for example input deck or solver log.
     *
     * @return string
     */
    public String getArtifactRole()
    {
        return artifactRole;
    }


    /**
     * Set up the role that a matching file or directory plays, for example input deck or solver log.
     *
     * @param artifactRole string
     */
    public void setArtifactRole(String artifactRole)
    {
        this.artifactRole = artifactRole;
    }


    /**
     * Return the text that separates the tokens in the name of a file or directory.  When it is set, the name is made up of the tokens of the path segment rather than being described by the name pattern.
     *
     * @return string
     */
    public String getTokenSeparator()
    {
        return tokenSeparator;
    }


    /**
     * Set up the text that separates the tokens in the name of a file or directory.  When it is set, the name is made up of the tokens of the path segment rather than being described by the name pattern.
     *
     * @param tokenSeparator string
     */
    public void setTokenSeparator(String tokenSeparator)
    {
        this.tokenSeparator = tokenSeparator;
    }


    /**
     * Return the text that separates the key of a token from its value in the name of a file or directory.
     *
     * @return string
     */
    public String getKeySeparator()
    {
        return keySeparator;
    }


    /**
     * Set up the text that separates the key of a token from its value in the name of a file or directory.
     *
     * @param keySeparator string
     */
    public void setKeySeparator(String keySeparator)
    {
        this.keySeparator = keySeparator;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "PathSegmentSpecificationProperties{" +
                "segmentType='" + segmentType + '\'' +
                ", namePattern='" + namePattern + '\'' +
                ", artifactRole='" + artifactRole + '\'' +
                ", tokenSeparator=" + tokenSeparator +
                ", keySeparator=" + keySeparator +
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
        if (this == objectToCompare) return true;
        if (objectToCompare == null || getClass() != objectToCompare.getClass()) return false;
        if (!super.equals(objectToCompare)) return false;
        PathSegmentSpecificationProperties that = (PathSegmentSpecificationProperties) objectToCompare;
        return Objects.equals(segmentType, that.segmentType) &&
                Objects.equals(namePattern, that.namePattern) &&
                Objects.equals(artifactRole, that.artifactRole) &&
                Objects.equals(tokenSeparator, that.tokenSeparator) &&
                Objects.equals(keySeparator, that.keySeparator);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), segmentType, namePattern, artifactRole, tokenSeparator, keySeparator);
    }
}
