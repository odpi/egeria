/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.commonservices.ffdc.rest;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * NewAnnotationRequestBody provides a structure used when creating a new annotation.  As well as the usual
 * properties of a new element, it names the element that the annotation describes.  When the annotation is
 * being added to a survey report (the parent relationship is ReportedAnnotation), the annotations that already
 * describe this element are checked for one of the same type with the same annotationType and annotationSubject,
 * which is updated and reused rather than a duplicate created.
 * If it is null, the annotation describes the element that the survey report describes.
 * The mergeUpdate flag says whether the properties of a reused annotation are merged with the supplied properties
 * (true - the default) or replaced by them (false).  A reused annotation keeps its qualifiedName either way.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class NewAnnotationRequestBody extends NewElementRequestBody
{
    private String  describedElementGUID = null;
    private boolean mergeUpdate          = true;


    /**
     * Default constructor
     */
    public NewAnnotationRequestBody()
    {
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public NewAnnotationRequestBody(NewElementRequestBody template)
    {
        super(template);

        if (template instanceof NewAnnotationRequestBody newAnnotationRequestBody)
        {
            this.describedElementGUID = newAnnotationRequestBody.getDescribedElementGUID();
            this.mergeUpdate          = newAnnotationRequestBody.getMergeUpdate();
        }
    }


    /**
     * Return the unique identifier of the element that the annotation describes (linked through
     * AssociatedAnnotation).
     *
     * @return guid
     */
    public String getDescribedElementGUID()
    {
        return describedElementGUID;
    }


    /**
     * Set up the unique identifier of the element that the annotation describes (linked through
     * AssociatedAnnotation).
     *
     * @param describedElementGUID guid
     */
    public void setDescribedElementGUID(String describedElementGUID)
    {
        this.describedElementGUID = describedElementGUID;
    }


    /**
     * Return whether the properties of a reused annotation are merged with the supplied properties (true) or
     * replaced by them (false).
     *
     * @return boolean
     */
    public boolean getMergeUpdate()
    {
        return mergeUpdate;
    }


    /**
     * Set up whether the properties of a reused annotation are merged with the supplied properties (true) or
     * replaced by them (false).
     *
     * @param mergeUpdate boolean
     */
    public void setMergeUpdate(boolean mergeUpdate)
    {
        this.mergeUpdate = mergeUpdate;
    }


    /**
     * JSON-style toString.
     *
     * @return list of properties and their values.
     */
    @Override
    public String toString()
    {
        return "NewAnnotationRequestBody{" +
                "describedElementGUID='" + describedElementGUID + '\'' +
                ", mergeUpdate=" + mergeUpdate +
                "} " + super.toString();
    }


    /**
     * Equals method that returns true if containing properties are the same.
     *
     * @param objectToCompare object to compare
     * @return boolean result of comparison
     */
    @Override
    public boolean equals(Object objectToCompare)
    {
        if (this == objectToCompare)
        {
            return true;
        }
        if (! (objectToCompare instanceof NewAnnotationRequestBody that))
        {
            return false;
        }
        if (! super.equals(objectToCompare))
        {
            return false;
        }
        return mergeUpdate == that.mergeUpdate &&
                Objects.equals(describedElementGUID, that.describedElementGUID);
    }


    /**
     * Return hash code for this object
     *
     * @return int hash code
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), describedElementGUID, mergeUpdate);
    }
}
