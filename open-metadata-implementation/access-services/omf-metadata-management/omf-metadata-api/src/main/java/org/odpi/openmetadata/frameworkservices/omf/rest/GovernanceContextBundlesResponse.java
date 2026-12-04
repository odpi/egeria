/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworkservices.omf.rest;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.governancecontext.GovernanceContextBundle;

import java.util.List;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * The response object for passing back the governance context bundles of one or more elements,
 * or an exception if the request failed.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class GovernanceContextBundlesResponse extends OMAGOMFAPIResponse
{
    private List<GovernanceContextBundle> bundles = null;


    /**
     * Default constructor
     */
    public GovernanceContextBundlesResponse()
    {
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public GovernanceContextBundlesResponse(GovernanceContextBundlesResponse template)
    {
        super(template);

        if (template != null)
        {
            bundles = template.getBundles();
        }
    }


    /**
     * Return the governance context bundles, one for each element.
     *
     * @return List&lt;GovernanceContextBundle&gt;
     */
    public List<GovernanceContextBundle> getBundles()
    {
        return bundles;
    }


    /**
     * Set up the governance context bundles, one for each element.
     *
     * @param bundles value
     */
    public void setBundles(List<GovernanceContextBundle> bundles)
    {
        this.bundles = bundles;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "GovernanceContextBundlesResponse{" +
                "bundles=" + bundles +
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
        GovernanceContextBundlesResponse that = (GovernanceContextBundlesResponse) objectToCompare;
        return Objects.equals(bundles, that.bundles);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), bundles);
    }
}
