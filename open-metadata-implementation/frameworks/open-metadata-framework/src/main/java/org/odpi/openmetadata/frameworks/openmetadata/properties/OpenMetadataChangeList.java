/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.properties;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Date;
import java.util.List;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * OpenMetadataChangeList is a page of the changes made to open metadata, in the order that they were made.
 * The nextWatermark is passed on the next request to continue from where this page ends: every change earlier
 * than it has been returned, and no change at, or later than, it has.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class OpenMetadataChangeList
{
    private Date                     fromWatermark = null;
    private Date                     nextWatermark = null;
    private List<OpenMetadataChange> changes       = null;
    private boolean                  caughtUp      = false;


    /**
     * Default constructor
     */
    public OpenMetadataChangeList()
    {
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public OpenMetadataChangeList(OpenMetadataChangeList template)
    {
        if (template != null)
        {
            fromWatermark = template.getFromWatermark();
            nextWatermark = template.getNextWatermark();
            changes       = template.getChanges();
            caughtUp      = template.isCaughtUp();
        }
    }


    /**
     * Return the watermark supplied on the request - null means the changes start from the earliest change.
     *
     * @return Date
     */
    public Date getFromWatermark()
    {
        return fromWatermark;
    }


    /**
     * Set up the watermark supplied on the request - null means the changes start from the earliest change.
     *
     * @param fromWatermark value
     */
    public void setFromWatermark(Date fromWatermark)
    {
        this.fromWatermark = fromWatermark;
    }


    /**
     * Return the watermark to supply on the next request.
     *
     * @return Date
     */
    public Date getNextWatermark()
    {
        return nextWatermark;
    }


    /**
     * Set up the watermark to supply on the next request.
     *
     * @param nextWatermark value
     */
    public void setNextWatermark(Date nextWatermark)
    {
        this.nextWatermark = nextWatermark;
    }


    /**
     * Return the changes, oldest first - null if there were no changes that the caller is able to see.
     *
     * @return List&lt;OpenMetadataChange&gt;
     */
    public List<OpenMetadataChange> getChanges()
    {
        return changes;
    }


    /**
     * Set up the changes, oldest first - null if there were no changes that the caller is able to see.
     *
     * @param changes value
     */
    public void setChanges(List<OpenMetadataChange> changes)
    {
        this.changes = changes;
    }


    /**
     * Return whether the nextWatermark has reached the latest settled change.  When false, there are more changes to retrieve now - even if this page is empty because the caller is not able to see the elements that changed.
     *
     * @return boolean
     */
    public boolean isCaughtUp()
    {
        return caughtUp;
    }


    /**
     * Set up whether the nextWatermark has reached the latest settled change.  When false, there are more changes to retrieve now - even if this page is empty because the caller is not able to see the elements that changed.
     *
     * @param caughtUp value
     */
    public void setCaughtUp(boolean caughtUp)
    {
        this.caughtUp = caughtUp;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "OpenMetadataChangeList{" +
                "fromWatermark=" + fromWatermark +
                ", nextWatermark=" + nextWatermark +
                ", changes=" + changes +
                ", caughtUp=" + caughtUp +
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
        OpenMetadataChangeList that = (OpenMetadataChangeList) objectToCompare;
        return Objects.equals(fromWatermark, that.fromWatermark) &&
                Objects.equals(nextWatermark, that.nextWatermark) &&
                Objects.equals(changes, that.changes) &&
                caughtUp == that.caughtUp;
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(fromWatermark, nextWatermark, changes, caughtUp);
    }
}
