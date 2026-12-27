/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.opensurvey.measurements;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Date;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * RelationalDataManagerMeasurement captures statistics about a single database/catalog.  A measurement is null
 * if the survey could not read it, or the type of database does not supply it.  Zero means it was measured
 * as zero.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class RelationalDataManagerMeasurement
{
    private String resourceName          = null;
    private String accessStatus          = null;
    private Long   schemaCount           = null;
    private Long   tableCount            = null;
    private Long   viewCount             = null;
    private Long   columnCount           = null;
    private Long   materializedViewCount = null;
    private Long   size                  = null;
    private Long   rowsFetched           = null;
    private Long   rowsInserted          = null;
    private Long   rowsUpdated           = null;
    private Long   rowsDeleted           = null;
    private Double sessionTime           = null;
    private Double activeTime            = null;
    private Date   statsReset            = null;


    /**
     * Default Constructor
     */
    public RelationalDataManagerMeasurement()
    {
    }


    public String getResourceName()
    {
        return resourceName;
    }

    public void setResourceName(String resourceName)
    {
        this.resourceName = resourceName;
    }


    /**
     * Return whether the survey was able to look inside the database.
     *
     * @return display name of a DatabaseAccessStatus value
     */
    public String getAccessStatus()
    {
        return accessStatus;
    }


    /**
     * Set up whether the survey was able to look inside the database.
     *
     * @param accessStatus display name of a DatabaseAccessStatus value
     */
    public void setAccessStatus(String accessStatus)
    {
        this.accessStatus = accessStatus;
    }


    public Long getSchemaCount()
    {
        return schemaCount;
    }

    public void setSchemaCount(Long schemaCount)
    {
        this.schemaCount = schemaCount;
    }


    /**
     * Return the number of tables discovered.
     *
     * @return long
     */
    public Long getTableCount()
    {
        return tableCount;
    }


    /**
     * Set up the number of tables discovered.
     *
     * @param tableCount long
     */
    public void setTableCount(Long tableCount)
    {
        this.tableCount = tableCount;
    }


    /**
     * Return the number of views discovered.
     *
     * @return long
     */
    public Long getViewCount()
    {
        return viewCount;
    }


    /**
     * Set up the number of views discovered.
     *
     * @param viewCount long
     */
    public void setViewCount(Long viewCount)
    {
        this.viewCount = viewCount;
    }


    /**
     * Return the number of materialized views discovered.
     *
     * @return long
     */
    public Long getMaterializedViewCount()
    {
        return materializedViewCount;
    }


    /**
     * Set up the number of materialized views discovered.
     *
     * @param materializedViewCount long
     */
    public void setMaterializedViewCount(Long materializedViewCount)
    {
        this.materializedViewCount = materializedViewCount;
    }


    /**
     * Return the  number of columns discovered.
     *
     * @return long
     */
    public Long getColumnCount()
    {
        return columnCount;
    }


    /**
     *  Set up the number of columns discovered.
     *
     * @param columnCount long
     */
    public void setColumnCount(Long columnCount)
    {
        this.columnCount = columnCount;
    }


    public Long getSize()
    {
        return size;
    }

    public void setSize(Long size)
    {
        this.size = size;
    }

    public Long getRowsFetched()
    {
        return rowsFetched;
    }

    public void setRowsFetched(Long rowsFetched)
    {
        this.rowsFetched = rowsFetched;
    }

    public Long getRowsInserted()
    {
        return rowsInserted;
    }

    public void setRowsInserted(Long rowsInserted)
    {
        this.rowsInserted = rowsInserted;
    }

    public Long getRowsUpdated()
    {
        return rowsUpdated;
    }

    public void setRowsUpdated(Long rowsUpdated)
    {
        this.rowsUpdated = rowsUpdated;
    }

    public Long getRowsDeleted()
    {
        return rowsDeleted;
    }

    public void setRowsDeleted(Long rowsDeleted)
    {
        this.rowsDeleted = rowsDeleted;
    }

    public Double getSessionTime()
    {
        return sessionTime;
    }

    public void setSessionTime(Double sessionTime)
    {
        this.sessionTime = sessionTime;
    }

    public Double getActiveTime()
    {
        return activeTime;
    }

    public void setActiveTime(Double activeTime)
    {
        this.activeTime = activeTime;
    }

    public Date getStatsReset()
    {
        return statsReset;
    }

    public void setStatsReset(Date statsReset)
    {
        this.statsReset = statsReset;
    }
}
