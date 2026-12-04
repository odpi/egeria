/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworkservices.omf.rest;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataChangeList;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * The response object for passing back a page of changes to open metadata and the next watermark,
 * or an exception if the request failed.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class MetadataChangesResponse extends OMAGOMFAPIResponse
{
    private OpenMetadataChangeList changeList = null;


    /**
     * Default constructor
     */
    public MetadataChangesResponse()
    {
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public MetadataChangesResponse(MetadataChangesResponse template)
    {
        super(template);

        if (template != null)
        {
            changeList = template.getChangeList();
        }
    }


    /**
     * Return the page of changes and the next watermark.
     *
     * @return OpenMetadataChangeList
     */
    public OpenMetadataChangeList getChangeList()
    {
        return changeList;
    }


    /**
     * Set up the page of changes and the next watermark.
     *
     * @param changeList value
     */
    public void setChangeList(OpenMetadataChangeList changeList)
    {
        this.changeList = changeList;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "MetadataChangesResponse{" +
                "changeList=" + changeList +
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
        MetadataChangesResponse that = (MetadataChangesResponse) objectToCompare;
        return Objects.equals(changeList, that.changeList);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), changeList);
    }
}
