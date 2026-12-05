/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.search;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;


/**
 * The UpdateWithTemplateOptions class provides the additional options when updating elements using templates.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class UpdateWithTemplateOptions extends UpdateOptions
{
    private boolean             mergeClassifications      = true;
    private Map<String, String> placeholderPropertyValues = null;


    /**
     * Typical constructor
     */
    public UpdateWithTemplateOptions()
    {
        super();
    }


    /**
     * Copy/clone constructor.
     *
     * @param template template object to copy.
     */
    public UpdateWithTemplateOptions(UpdateWithTemplateOptions template)
    {
        super(template);

        if (template != null)
        {
            mergeClassifications = template.getMergeClassifications();

            if (template.getPlaceholderPropertyValues() != null)
            {
                placeholderPropertyValues = new HashMap<>(template.getPlaceholderPropertyValues());
            }
        }
    }


    /**
     * Copy/clone constructor.
     *
     * @param template template object to copy.
     */
    public UpdateWithTemplateOptions(MetadataSourceOptions template)
    {
        super(template);
    }


    /**
     * Copy/clone constructor.
     *
     * @param template template object to copy.
     */
    public UpdateWithTemplateOptions(UpdateOptions template)
    {
        super(template);
    }


    /**
     * Return whether the classifications from the template are merged with the target element's classifications
     * (true), or replace them (false).  When false, classifications that the target element has but the template does
     * not are removed.  The Anchors, Template, TemplateSubstitute and Memento classifications are never changed.
     * The default is true.
     *
     * @return boolean
     */
    public boolean getMergeClassifications()
    {
        return mergeClassifications;
    }


    /**
     * Set up whether the classifications from the template are merged with the target element's classifications
     * (true), or replace them (false).  When false, classifications that the target element has but the template does
     * not are removed.  The Anchors, Template, TemplateSubstitute and Memento classifications are never changed.
     * The default is true.
     *
     * @param mergeClassifications boolean
     */
    public void setMergeClassifications(boolean mergeClassifications)
    {
        this.mergeClassifications = mergeClassifications;
    }


    /**
     * Return the values for the template's placeholder properties.  Placeholders in the template's properties and
     * classification properties are replaced by these values before they are copied to the element.  A string
     * property that still contains a placeholder after the replacement is not copied, so the element keeps its own
     * value (or has none when mergeUpdate is false).  To clear a property, supply its placeholder with a null
     * value: a template property that is just that placeholder is then removed from the element, even when
     * mergeUpdate is true.  Within a longer string a null value is replaced by nothing.
     *
     * @return map of placeholder name to value
     */
    public Map<String, String> getPlaceholderPropertyValues()
    {
        return placeholderPropertyValues;
    }


    /**
     * Set up the values for the template's placeholder properties.  Placeholders in the template's properties and
     * classification properties are replaced by these values before they are copied to the element.  A string
     * property that still contains a placeholder after the replacement is not copied, so the element keeps its own
     * value (or has none when mergeUpdate is false).  To clear a property, supply its placeholder with a null
     * value: a template property that is just that placeholder is then removed from the element, even when
     * mergeUpdate is true.  Within a longer string a null value is replaced by nothing.
     *
     * @param placeholderPropertyValues map of placeholder name to value
     */
    public void setPlaceholderPropertyValues(Map<String, String> placeholderPropertyValues)
    {
        this.placeholderPropertyValues = placeholderPropertyValues;
    }


    /**
     * Standard toString method.
     *
     * @return JSON style description of variables.
     */
    @Override
    public String toString()
    {
        return "UpdateWithTemplateOptions{" +
                "mergeClassifications=" + mergeClassifications +
                ", placeholderPropertyValues=" + placeholderPropertyValues +
                "} " + super.toString();
    }


    /**
     * Validate that an object is equal depending on their stored values.
     *
     * @param objectToCompare object
     * @return boolean result
     */
    @Override
    public boolean equals(Object objectToCompare)
    {
        if (this == objectToCompare) return true;
        if (objectToCompare == null || getClass() != objectToCompare.getClass()) return false;
        if (!super.equals(objectToCompare)) return false;
        UpdateWithTemplateOptions that = (UpdateWithTemplateOptions) objectToCompare;
        return mergeClassifications == that.mergeClassifications &&
                Objects.equals(placeholderPropertyValues, that.placeholderPropertyValues);
    }


    /**
     * Return a hash code based on the values of this object.
     *
     * @return in hash code
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), mergeClassifications, placeholderPropertyValues);
    }
}

