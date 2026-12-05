/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.properties;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * ContentRelevanceProperties provides the bean for the ContentRelevance classification.  It records the part
 * that an element plays in the content that it belongs to - for example, whether a file is a primary result,
 * supporting material, an intermediate, scratch, or a backup - together with the basis for that judgement and
 * the confidence in it.  Searches and lineage graphs can leave out the relevance classes that the caller is
 * not interested in, and report how many elements were hidden as a result.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class ContentRelevanceProperties extends ClassificationBeanProperties
{
    private String  relevanceClass = null;
    private String  basis          = null;
    private Integer confidence     = null;


    /**
     * Default constructor
     */
    public ContentRelevanceProperties()
    {
        super();
        super.typeName = OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION.typeName;
    }


    /**
     * Copy/clone constructor.
     *
     * @param template object to copy
     */
    public ContentRelevanceProperties(ContentRelevanceProperties template)
    {
        super(template);

        if (template != null)
        {
            relevanceClass = template.getRelevanceClass();
            basis          = template.getBasis();
            confidence     = template.getConfidence();
        }
    }


    /**
     * Return the part that the element plays in the content that it belongs to.  The standard values are
     * defined in the ContentRelevanceClass enum and are available as valid metadata values.
     *
     * @return string
     */
    public String getRelevanceClass()
    {
        return relevanceClass;
    }


    /**
     * Set up the part that the element plays in the content that it belongs to.
     *
     * @param relevanceClass string
     */
    public void setRelevanceClass(String relevanceClass)
    {
        this.relevanceClass = relevanceClass;
    }


    /**
     * Return the evidence, rule or decision that the relevance class is based on.
     *
     * @return string
     */
    public String getBasis()
    {
        return basis;
    }


    /**
     * Set up the evidence, rule or decision that the relevance class is based on.
     *
     * @param basis string
     */
    public void setBasis(String basis)
    {
        this.basis = basis;
    }


    /**
     * Return the level of confidence in the relevance class: 0=unknown; 1=low confidence; 100=total confidence.
     *
     * @return int or null
     */
    public Integer getConfidence()
    {
        return confidence;
    }


    /**
     * Set up the level of confidence in the relevance class: 0=unknown; 1=low confidence; 100=total confidence.
     *
     * @param confidence int or null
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
        return "ContentRelevanceProperties{" +
                "relevanceClass='" + relevanceClass + '\'' +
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
        if (this == objectToCompare)
        {
            return true;
        }
        if (objectToCompare == null || getClass() != objectToCompare.getClass())
        {
            return false;
        }
        if (! super.equals(objectToCompare))
        {
            return false;
        }
        ContentRelevanceProperties that = (ContentRelevanceProperties) objectToCompare;
        return Objects.equals(relevanceClass, that.relevanceClass) &&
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
        return Objects.hash(super.hashCode(), relevanceClass, basis, confidence);
    }
}
