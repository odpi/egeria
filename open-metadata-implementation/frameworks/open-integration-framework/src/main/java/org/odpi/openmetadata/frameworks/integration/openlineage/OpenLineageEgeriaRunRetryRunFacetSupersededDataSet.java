/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.integration.openlineage;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * This class represents a dataset that a run supersedes, as listed in Egeria's custom egeria_runRetry run facet.
 * The dataset is identified by its OpenLineage namespace and name.  When the run completes, Egeria classifies the
 * element that describes the dataset as Superseded.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class OpenLineageEgeriaRunRetryRunFacetSupersededDataSet
{
    private String namespace = null;
    private String name = null;
    private String reason = null;


    /**
     * Default constructor
     */
    public OpenLineageEgeriaRunRetryRunFacetSupersededDataSet()
    {
    }


    /**
     * Return the OpenLineage namespace of the superseded dataset.
     *
     * @return string
     */
    public String getNamespace()
    {
        return namespace;
    }


    /**
     * Set up the OpenLineage namespace of the superseded dataset.
     *
     * @param namespace string
     */
    public void setNamespace(String namespace)
    {
        this.namespace = namespace;
    }


    /**
     * Return the OpenLineage name of the superseded dataset.
     *
     * @return string
     */
    public String getName()
    {
        return name;
    }


    /**
     * Set up the OpenLineage name of the superseded dataset.
     *
     * @param name string
     */
    public void setName(String name)
    {
        this.name = name;
    }


    /**
     * Return the reason why the dataset is superseded.
     *
     * @return string
     */
    public String getReason()
    {
        return reason;
    }


    /**
     * Set up the reason why the dataset is superseded.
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
        return "OpenLineageEgeriaRunRetryRunFacetSupersededDataSet{" +
                       "namespace='" + namespace + '\'' +
                       ", name='" + name + '\'' +
                       ", reason='" + reason + '\'' +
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
        if (this == objectToCompare)
        {
            return true;
        }
        if (objectToCompare == null || getClass() != objectToCompare.getClass())
        {
            return false;
        }
        OpenLineageEgeriaRunRetryRunFacetSupersededDataSet that = (OpenLineageEgeriaRunRetryRunFacetSupersededDataSet) objectToCompare;
        return Objects.equals(namespace, that.namespace) &&
                       Objects.equals(name, that.name) &&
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
        return Objects.hash(namespace, name, reason);
    }
}
