/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworkservices.omf.rest;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Date;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * MetadataChangesRequestBody carries the watermark for a request for the changes made to open metadata.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class MetadataChangesRequestBody
{
    private Date watermark  = null;
    private Date toTime     = null;
    private int  maxChanges = 0;


    /**
     * Default constructor
     */
    public MetadataChangesRequestBody()
    {
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public MetadataChangesRequestBody(MetadataChangesRequestBody template)
    {
        if (template != null)
        {
            watermark  = template.getWatermark();
            toTime     = template.getToTime();
            maxChanges = template.getMaxChanges();
        }
    }


    /**
     * Return the nextWatermark returned by the previous request - null to start from the earliest change.
     *
     * @return Date
     */
    public Date getWatermark()
    {
        return watermark;
    }


    /**
     * Set up the nextWatermark returned by the previous request - null to start from the earliest change.
     *
     * @param watermark value
     */
    public void setWatermark(Date watermark)
    {
        this.watermark = watermark;
    }


    /**
     * Return the time to stop at - null for all the changes that have settled.
     *
     * @return Date
     */
    public Date getToTime()
    {
        return toTime;
    }


    /**
     * Set up the time to stop at - null for all the changes that have settled.
     *
     * @param toTime value
     */
    public void setToTime(Date toTime)
    {
        this.toTime = toTime;
    }


    /**
     * Return the number of changes wanted - 0 for the default.  More are returned if more changes than this were made at the same time.
     *
     * @return int
     */
    public int getMaxChanges()
    {
        return maxChanges;
    }


    /**
     * Set up the number of changes wanted - 0 for the default.  More are returned if more changes than this were made at the same time.
     *
     * @param maxChanges value
     */
    public void setMaxChanges(int maxChanges)
    {
        this.maxChanges = maxChanges;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "MetadataChangesRequestBody{" +
                "watermark=" + watermark +
                ", toTime=" + toTime +
                ", maxChanges=" + maxChanges +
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
        MetadataChangesRequestBody that = (MetadataChangesRequestBody) objectToCompare;
        return Objects.equals(watermark, that.watermark) &&
                Objects.equals(toTime, that.toTime) &&
                maxChanges == that.maxChanges;
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(watermark, toTime, maxChanges);
    }
}
