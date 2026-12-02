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
 * SupersededProperties provides the bean for the Superseded classification.  It marks an element that describes
 * something that has been replaced by a later version, a restatement or a correction - for example, the results
 * of a run that were restated by a later run.  The element is kept, so that what was known at the time can still
 * be shown; the classification says that it should no longer be relied on, why, and what replaced it.
 * The time from which the element is superseded is the classification's effectiveFrom time.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class SupersededProperties extends ClassificationBeanProperties
{
    private String supersededBy = null;
    private String reason       = null;


    /**
     * Default constructor
     */
    public SupersededProperties()
    {
        super();
        super.typeName = OpenMetadataType.SUPERSEDED_CLASSIFICATION.typeName;
    }


    /**
     * Copy/clone constructor.
     *
     * @param template object to copy
     */
    public SupersededProperties(SupersededProperties template)
    {
        super(template);

        if (template != null)
        {
            supersededBy = template.getSupersededBy();
            reason       = template.getReason();
        }
    }


    /**
     * Return the unique identifier (GUID) of the element that supersedes this element.
     *
     * @return string
     */
    public String getSupersededBy()
    {
        return supersededBy;
    }


    /**
     * Set up the unique identifier (GUID) of the element that supersedes this element.
     *
     * @param supersededBy string
     */
    public void setSupersededBy(String supersededBy)
    {
        this.supersededBy = supersededBy;
    }


    /**
     * Return the reason why the element is superseded.
     *
     * @return string
     */
    public String getReason()
    {
        return reason;
    }


    /**
     * Set up the reason why the element is superseded.
     *
     * @param reason string
     */
    public void setReason(String reason)
    {
        this.reason = reason;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "SupersededProperties{" +
                "supersededBy='" + supersededBy + '\'' +
                ", reason='" + reason + '\'' +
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
        SupersededProperties that = (SupersededProperties) objectToCompare;
        return Objects.equals(supersededBy, that.supersededBy) &&
                Objects.equals(reason, that.reason);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), supersededBy, reason);
    }
}
