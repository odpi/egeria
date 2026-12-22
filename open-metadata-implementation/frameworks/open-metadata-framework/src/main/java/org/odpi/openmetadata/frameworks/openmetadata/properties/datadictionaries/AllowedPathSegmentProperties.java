/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.properties.LabeledRelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * AllowedPathSegmentProperties describes the relationship that links a folder in a data folder layout to a path segment specification for the files or directories that are allowed directly inside it.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class AllowedPathSegmentProperties extends LabeledRelationshipProperties
{
    private Boolean multiple   = null;
    private String  basis      = null;
    private Integer confidence = null;


    /**
     * Default constructor
     */
    public AllowedPathSegmentProperties()
    {
        super();
        super.typeName = OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName;
    }


    /**
     * Copy/clone constructor.
     *
     * @param template object to copy
     */
    public AllowedPathSegmentProperties(AllowedPathSegmentProperties template)
    {
        super(template);

        if (template != null)
        {
            multiple   = template.getMultiple();
            basis      = template.getBasis();
            confidence = template.getConfidence();
        }
    }


    /**
     * Return whether more than one file or directory in the folder may match the segment.
     *
     * @return boolean
     */
    public Boolean getMultiple()
    {
        return multiple;
    }


    /**
     * Set up whether more than one file or directory in the folder may match the segment.
     *
     * @param multiple boolean
     */
    public void setMultiple(Boolean multiple)
    {
        this.multiple = multiple;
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
        return "AllowedPathSegmentProperties{" +
                "multiple=" + multiple +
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
        AllowedPathSegmentProperties that = (AllowedPathSegmentProperties) objectToCompare;
        return Objects.equals(multiple, that.multiple) &&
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
        return Objects.hash(super.hashCode(), multiple, basis, confidence);
    }
}
