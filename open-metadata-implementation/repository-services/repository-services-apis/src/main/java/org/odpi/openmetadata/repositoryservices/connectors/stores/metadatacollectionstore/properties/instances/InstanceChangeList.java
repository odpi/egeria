/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Date;
import java.util.List;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * InstanceChangeList is a page of the changes that a repository has stored, in the order that they were made.
 * The nextWatermark is the fromTime to use on the next request: every change earlier than it has been returned,
 * and no change at, or later than, it has.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class InstanceChangeList
{
    private Date                 fromTime      = null;
    private Date                 nextWatermark = null;
    private List<InstanceChange> changes       = null;


    /**
     * Default constructor
     */
    public InstanceChangeList()
    {
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public InstanceChangeList(InstanceChangeList template)
    {
        if (template != null)
        {
            fromTime      = template.getFromTime();
            nextWatermark = template.getNextWatermark();
            changes       = template.getChanges();
        }
    }


    /**
     * Return the start of the period that was searched (inclusive) - null means from the earliest change.
     *
     * @return Date
     */
    public Date getFromTime()
    {
        return fromTime;
    }


    /**
     * Set up the start of the period that was searched (inclusive) - null means from the earliest change.
     *
     * @param fromTime value
     */
    public void setFromTime(Date fromTime)
    {
        this.fromTime = fromTime;
    }


    /**
     * Return the end of the period that the changes cover (exclusive).  It is the fromTime to use on the next request.
     *
     * @return Date
     */
    public Date getNextWatermark()
    {
        return nextWatermark;
    }


    /**
     * Set up the end of the period that the changes cover (exclusive).  It is the fromTime to use on the next request.
     *
     * @param nextWatermark value
     */
    public void setNextWatermark(Date nextWatermark)
    {
        this.nextWatermark = nextWatermark;
    }


    /**
     * Return the changes made in the period, oldest first - null if there are none.
     *
     * @return List&lt;InstanceChange&gt;
     */
    public List<InstanceChange> getChanges()
    {
        return changes;
    }


    /**
     * Set up the changes made in the period, oldest first - null if there are none.
     *
     * @param changes value
     */
    public void setChanges(List<InstanceChange> changes)
    {
        this.changes = changes;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "InstanceChangeList{" +
                "fromTime=" + fromTime +
                ", nextWatermark=" + nextWatermark +
                ", changes=" + changes +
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
        InstanceChangeList that = (InstanceChangeList) objectToCompare;
        return Objects.equals(fromTime, that.fromTime) &&
                Objects.equals(nextWatermark, that.nextWatermark) &&
                Objects.equals(changes, that.changes);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(fromTime, nextWatermark, changes);
    }
}
