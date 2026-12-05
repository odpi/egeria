/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.repositoryservices.rest.properties;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceChangeList;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * InstanceChangeListResponse is the response structure used on the OMRS REST API call that returns the changes
 * a metadata collection stored in a period of time.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class InstanceChangeListResponse extends OMRSAPIResponse
{
    private InstanceChangeList instanceChanges = null;


    /**
     * Default constructor
     */
    public InstanceChangeListResponse()
    {
        super();
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public InstanceChangeListResponse(InstanceChangeListResponse template)
    {
        super(template);

        if (template != null)
        {
            instanceChanges = template.getInstanceChanges();
        }
    }


    /**
     * Return the changes and the next watermark.
     *
     * @return list of changes
     */
    public InstanceChangeList getInstanceChanges()
    {
        return instanceChanges;
    }


    /**
     * Set up the changes and the next watermark.
     *
     * @param instanceChanges list of changes
     */
    public void setInstanceChanges(InstanceChangeList instanceChanges)
    {
        this.instanceChanges = instanceChanges;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "InstanceChangeListResponse{" +
                "instanceChanges=" + instanceChanges +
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
        if (!(objectToCompare instanceof InstanceChangeListResponse that))
        {
            return false;
        }
        if (!super.equals(objectToCompare))
        {
            return false;
        }
        return Objects.equals(instanceChanges, that.instanceChanges);
    }


    /**
     * Create a hash code for this element type.
     *
     * @return int hash code
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), instanceChanges);
    }
}
