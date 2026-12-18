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
 * RequiredPathSegmentProperties describes the relationship that links a folder in a data folder layout to a path segment specification for the files or directories that must be present directly inside it.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class RequiredPathSegmentProperties extends LabeledRelationshipProperties
{
    private List<String> forEachTokens = null;
    private String       whenPresent   = null;
    private List<String> whenAbsent    = null;
    private String       category      = null;
    private String       basis         = null;
    private Integer      confidence    = null;


    /**
     * Default constructor
     */
    public RequiredPathSegmentProperties()
    {
        super();
        super.typeName = OpenMetadataType.REQUIRED_PATH_SEGMENT_RELATIONSHIP.typeName;
    }


    /**
     * Copy/clone constructor.
     *
     * @param template object to copy
     */
    public RequiredPathSegmentProperties(RequiredPathSegmentProperties template)
    {
        super(template);

        if (template != null)
        {
            forEachTokens = template.getForEachTokens();
            whenPresent   = template.getWhenPresent();
            whenAbsent    = template.getWhenAbsent();
            category      = template.getCategory();
            basis         = template.getBasis();
            confidence    = template.getConfidence();
        }
    }


    /**
     * Return the names of the tokens that the requirement is repeated for.  Every value seen for these
     * tokens must have a matching file or directory.
     *
     * @return list of strings
     */
    public List<String> getForEachTokens()
    {
        return forEachTokens;
    }


    /**
     * Set up the names of the tokens that the requirement is repeated for.  Every value seen for these
     * tokens must have a matching file or directory.
     *
     * @param forEachTokens list of strings
     */
    public void setForEachTokens(List<String> forEachTokens)
    {
        this.forEachTokens = forEachTokens;
    }


    /**
     * Return the name of the file or directory that must be in a folder for the requirement to apply to it.
     *
     * @return string
     */
    public String getWhenPresent()
    {
        return whenPresent;
    }


    /**
     * Set up the name of the file or directory that must be in a folder for the requirement to apply to it.
     *
     * @param whenPresent string
     */
    public void setWhenPresent(String whenPresent)
    {
        this.whenPresent = whenPresent;
    }


    /**
     * Return the names (which may include * and ?) that must match nothing in a folder for the requirement
     * to apply to it.
     *
     * @return list of strings
     */
    public List<String> getWhenAbsent()
    {
        return whenAbsent;
    }


    /**
     * Set up the names (which may include * and ?) that must match nothing in a folder for the requirement
     * to apply to it.
     *
     * @param whenAbsent list of strings
     */
    public void setWhenAbsent(List<String> whenAbsent)
    {
        this.whenAbsent = whenAbsent;
    }


    /**
     * Return the kind of requirement, for example standard or study-consistency.
     *
     * @return string
     */
    public String getCategory()
    {
        return category;
    }


    /**
     * Set up the kind of requirement, for example standard or study-consistency.
     *
     * @param category string
     */
    public void setCategory(String category)
    {
        this.category = category;
    }


    /**
     * Return what the rule is based on, for example convention or judgement.
     *
     * @return string
     */
    public String getBasis()
    {
        return basis;
    }


    /**
     * Set up what the rule is based on, for example convention or judgement.
     *
     * @param basis string
     */
    public void setBasis(String basis)
    {
        this.basis = basis;
    }


    /**
     * Return the level of confidence in the rule.  0=unknown; 1=low confidence; 100=total confidence.
     *
     * @return integer
     */
    public Integer getConfidence()
    {
        return confidence;
    }


    /**
     * Set up the level of confidence in the rule.  0=unknown; 1=low confidence; 100=total confidence.
     *
     * @param confidence integer
     */
    public void setConfidence(Integer confidence)
    {
        this.confidence = confidence;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "RequiredPathSegmentProperties{" +
                "forEachTokens=" + forEachTokens +
                ", whenPresent='" + whenPresent + '\'' +
                ", whenAbsent=" + whenAbsent +
                ", category='" + category + '\'' +
                ", basis='" + basis + '\'' +
                ", confidence=" + confidence +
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
        RequiredPathSegmentProperties that = (RequiredPathSegmentProperties) objectToCompare;
        return Objects.equals(forEachTokens, that.forEachTokens) &&
                Objects.equals(whenPresent, that.whenPresent) &&
                Objects.equals(whenAbsent, that.whenAbsent) &&
                Objects.equals(category, that.category) &&
                Objects.equals(basis, that.basis) &&
                Objects.equals(confidence, that.confidence);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), forEachTokens, whenPresent, whenAbsent, category, basis, confidence);
    }
}
