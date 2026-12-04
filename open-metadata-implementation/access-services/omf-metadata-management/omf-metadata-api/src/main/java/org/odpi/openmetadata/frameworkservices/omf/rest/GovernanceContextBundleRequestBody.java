/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworkservices.omf.rest;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Date;
import java.util.List;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * GovernanceContextBundleRequestBody carries the times for a request for the governance context of one or more elements.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class GovernanceContextBundleRequestBody
{
    private List<String> elementGUIDs  = null;
    private Date         asOfTime      = null;
    private Date         effectiveTime = null;


    /**
     * Default constructor
     */
    public GovernanceContextBundleRequestBody()
    {
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public GovernanceContextBundleRequestBody(GovernanceContextBundleRequestBody template)
    {
        if (template != null)
        {
            elementGUIDs  = template.getElementGUIDs();
            asOfTime      = template.getAsOfTime();
            effectiveTime = template.getEffectiveTime();
        }
    }


    /**
     * Return the unique identifiers of the elements when bundles are requested for a list of elements.
     *
     * @return List&lt;String&gt;
     */
    public List<String> getElementGUIDs()
    {
        return elementGUIDs;
    }


    /**
     * Set up the unique identifiers of the elements when bundles are requested for a list of elements.
     *
     * @param elementGUIDs value
     */
    public void setElementGUIDs(List<String> elementGUIDs)
    {
        this.elementGUIDs = elementGUIDs;
    }


    /**
     * Return the time to read the repository as of - null for now.  Supply a time to get a bundle that can be reproduced later.
     *
     * @return Date
     */
    public Date getAsOfTime()
    {
        return asOfTime;
    }


    /**
     * Set up the time to read the repository as of - null for now.  Supply a time to get a bundle that can be reproduced later.
     *
     * @param asOfTime value
     */
    public void setAsOfTime(Date asOfTime)
    {
        this.asOfTime = asOfTime;
    }


    /**
     * Return the time that the classifications and relationships must be effective at - null to use the asOfTime.
     *
     * @return Date
     */
    public Date getEffectiveTime()
    {
        return effectiveTime;
    }


    /**
     * Set up the time that the classifications and relationships must be effective at - null to use the asOfTime.
     *
     * @param effectiveTime value
     */
    public void setEffectiveTime(Date effectiveTime)
    {
        this.effectiveTime = effectiveTime;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "GovernanceContextBundleRequestBody{" +
                "elementGUIDs=" + elementGUIDs +
                ", asOfTime=" + asOfTime +
                ", effectiveTime=" + effectiveTime +
                '}';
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
        GovernanceContextBundleRequestBody that = (GovernanceContextBundleRequestBody) objectToCompare;
        return Objects.equals(elementGUIDs, that.elementGUIDs) &&
                Objects.equals(asOfTime, that.asOfTime) &&
                Objects.equals(effectiveTime, that.effectiveTime);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(elementGUIDs, asOfTime, effectiveTime);
    }
}
