/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.properties.LabeledRelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.List;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * PathSegmentTokenProperties describes the relationship that links a path segment specification to the data field that describes one of the tokens in its name pattern.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class PathSegmentTokenProperties extends LabeledRelationshipProperties
{
    private String  tokenName   = null;
    private Integer position    = null;
    private Boolean recordValue = null;
    private String tokenKey = null;
    private Boolean optional = null;
    private String whenTokenName = null;
    private List<String> whenValues = null;
    private String requiredWhenTokenName = null;
    private List<String> requiredWhenValues = null;


    /**
     * Default constructor
     */
    public PathSegmentTokenProperties()
    {
        super();
        super.typeName = OpenMetadataType.PATH_SEGMENT_TOKEN_RELATIONSHIP.typeName;
    }


    /**
     * Copy/clone constructor.
     *
     * @param template object to copy
     */
    public PathSegmentTokenProperties(PathSegmentTokenProperties template)
    {
        super(template);

        if (template != null)
        {
            tokenName   = template.getTokenName();
            position    = template.getPosition();
            recordValue = template.getRecordValue();
            tokenKey = template.getTokenKey();
            optional = template.getOptional();
            whenTokenName = template.getWhenTokenName();
            whenValues = template.getWhenValues();
            requiredWhenTokenName = template.getRequiredWhenTokenName();
            requiredWhenValues = template.getRequiredWhenValues();
        }
    }


    /**
     * Return the name of the token in the name pattern.
     *
     * @return string
     */
    public String getTokenName()
    {
        return tokenName;
    }


    /**
     * Set up the name of the token in the name pattern.
     *
     * @param tokenName string
     */
    public void setTokenName(String tokenName)
    {
        this.tokenName = tokenName;
    }


    /**
     * Return the position of the token in the name, starting from 1.  Zero means no position set.
     *
     * @return integer
     */
    public Integer getPosition()
    {
        return position;
    }


    /**
     * Set up the position of the token in the name, starting from 1.  Zero means no position set.
     *
     * @param position integer
     */
    public void setPosition(Integer position)
    {
        this.position = position;
    }


    /**
     * Return whether the value of the token is recorded as a data value for each matching file or directory
     * that is catalogued.
     *
     * @return boolean
     */
    public Boolean getRecordValue()
    {
        return recordValue;
    }


    /**
     * Set up whether the value of the token is recorded as a data value for each matching file or directory
     * that is catalogued.
     *
     * @param recordValue boolean
     */
    public void setRecordValue(Boolean recordValue)
    {
        this.recordValue = recordValue;
    }


    /**
     * Return the literal text that introduces the value of the token in the name.  A token with no key is written as its value alone.
     *
     * @return string
     */
    public String getTokenKey()
    {
        return tokenKey;
    }


    /**
     * Set up the literal text that introduces the value of the token in the name.  A token with no key is written as its value alone.
     *
     * @param tokenKey string
     */
    public void setTokenKey(String tokenKey)
    {
        this.tokenKey = tokenKey;
    }


    /**
     * Return whether the token may be left out of the name.
     *
     * @return boolean
     */
    public Boolean getOptional()
    {
        return optional;
    }


    /**
     * Set up whether the token may be left out of the name.
     *
     * @param optional boolean
     */
    public void setOptional(Boolean optional)
    {
        this.optional = optional;
    }


    /**
     * Return the name of the token whose value decides whether this description of the token applies.
     *
     * @return string
     */
    public String getWhenTokenName()
    {
        return whenTokenName;
    }


    /**
     * Set up the name of the token whose value decides whether this description of the token applies.
     *
     * @param whenTokenName string
     */
    public void setWhenTokenName(String whenTokenName)
    {
        this.whenTokenName = whenTokenName;
    }


    /**
     * Return the values of the token named in whenTokenName for which this description of the token applies.
     *
     * @return list
     */
    public List<String> getWhenValues()
    {
        return whenValues;
    }


    /**
     * Set up the values of the token named in whenTokenName for which this description of the token applies.
     *
     * @param whenValues list
     */
    public void setWhenValues(List<String> whenValues)
    {
        this.whenValues = whenValues;
    }


    /**
     * Return the name of the token whose value decides whether this optional token is required.
     *
     * @return string
     */
    public String getRequiredWhenTokenName()
    {
        return requiredWhenTokenName;
    }


    /**
     * Set up the name of the token whose value decides whether this optional token is required.
     *
     * @param requiredWhenTokenName string
     */
    public void setRequiredWhenTokenName(String requiredWhenTokenName)
    {
        this.requiredWhenTokenName = requiredWhenTokenName;
    }


    /**
     * Return the values of the token named in requiredWhenTokenName for which this optional token is required.
     *
     * @return list
     */
    public List<String> getRequiredWhenValues()
    {
        return requiredWhenValues;
    }


    /**
     * Set up the values of the token named in requiredWhenTokenName for which this optional token is required.
     *
     * @param requiredWhenValues list
     */
    public void setRequiredWhenValues(List<String> requiredWhenValues)
    {
        this.requiredWhenValues = requiredWhenValues;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "PathSegmentTokenProperties{" +
                "tokenName='" + tokenName + '\'' +
                ", position=" + position +
                ", recordValue=" + recordValue +
                ", tokenKey=" + tokenKey +
                ", optional=" + optional +
                ", whenTokenName=" + whenTokenName +
                ", whenValues=" + whenValues +
                ", requiredWhenTokenName=" + requiredWhenTokenName +
                ", requiredWhenValues=" + requiredWhenValues +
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
        PathSegmentTokenProperties that = (PathSegmentTokenProperties) objectToCompare;
        return Objects.equals(tokenName, that.tokenName) &&
                Objects.equals(position, that.position) &&
                Objects.equals(recordValue, that.recordValue) &&
                Objects.equals(tokenKey, that.tokenKey) &&
                Objects.equals(optional, that.optional) &&
                Objects.equals(whenTokenName, that.whenTokenName) &&
                Objects.equals(whenValues, that.whenValues) &&
                Objects.equals(requiredWhenTokenName, that.requiredWhenTokenName) &&
                Objects.equals(requiredWhenValues, that.requiredWhenValues);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), tokenName, position, recordValue, tokenKey, optional, whenTokenName, whenValues, requiredWhenTokenName, requiredWhenValues);
    }
}
