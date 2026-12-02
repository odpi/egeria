/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.integration.openlineage;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.net.URI;
import java.util.Map;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * This class represents Egeria's custom egeria_parametricSweep run facet.  A run includes it to say that it is
 * one design point of a parametric sweep (a campaign of runs of the same work with different parameter values),
 * and to give the values of the parameters for this design point.  Egeria records the sweep as a ParametricSweep
 * collection with the run (or, when runs are not catalogued, the job's process) as a member, and records the
 * parameter values according to the cataloguer's parameterMaterialization option.  Any OpenLineage producer can
 * add it to its run events.
 * It follows the facet schema at {@value #SCHEMA_URL}.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class OpenLineageEgeriaParametricSweepRunFacet extends OpenLineageRunFacet
{
    /**
     * Key of the facet in the run's facets.
     */
    public static final String FACET_NAME = "egeria_parametricSweep";

    /**
     * Location of the facet's schema.
     */
    public static final String SCHEMA_URL = "https://egeria-project.org/openlineage/facets/1-0-0/EgeriaParametricSweepRunFacet.json#/$defs/EgeriaParametricSweepRunFacet";

    private String              sweepName = null;
    private String              sweepDescription = null;
    private String              designPoint = null;
    private Map<String, String> parameters = null;


    /**
     * Default constructor
     */
    public OpenLineageEgeriaParametricSweepRunFacet()
    {
        super(URI.create(SCHEMA_URL));
    }


    /**
     * Return the name of the parametric sweep.  Runs with the same sweep name, in the same job namespace, belong to the same sweep.
     *
     * @return string
     */
    public String getSweepName()
    {
        return sweepName;
    }


    /**
     * Set up the name of the parametric sweep.  Runs with the same sweep name, in the same job namespace, belong to the same sweep.
     *
     * @param sweepName string
     */
    public void setSweepName(String sweepName)
    {
        this.sweepName = sweepName;
    }


    /**
     * Return the description of the parametric sweep.
     *
     * @return string
     */
    public String getSweepDescription()
    {
        return sweepDescription;
    }


    /**
     * Set up the description of the parametric sweep.
     *
     * @param sweepDescription string
     */
    public void setSweepDescription(String sweepDescription)
    {
        this.sweepDescription = sweepDescription;
    }


    /**
     * Return the identifier of this run's design point within the sweep.
     *
     * @return string
     */
    public String getDesignPoint()
    {
        return designPoint;
    }


    /**
     * Set up the identifier of this run's design point within the sweep.
     *
     * @param designPoint string
     */
    public void setDesignPoint(String designPoint)
    {
        this.designPoint = designPoint;
    }


    /**
     * Return the parameter values for this design point (parameter name to value).
     *
     * @return map of parameter name to value
     */
    public Map<String, String> getParameters()
    {
        return parameters;
    }


    /**
     * Set up the parameter values for this design point (parameter name to value).
     *
     * @param parameters map of parameter name to value
     */
    public void setParameters(Map<String, String> parameters)
    {
        this.parameters = parameters;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "OpenLineageEgeriaParametricSweepRunFacet{" +
                       "sweepName='" + sweepName + '\'' +
                       ", sweepDescription='" + sweepDescription + '\'' +
                       ", designPoint='" + designPoint + '\'' +
                       ", parameters=" + parameters +
                       ", _producer=" + get_producer() +
                       ", _schemaURL=" + get_schemaURL() +
                       ", additionalProperties=" + getAdditionalProperties() +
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
        if (! super.equals(objectToCompare))
        {
            return false;
        }
        OpenLineageEgeriaParametricSweepRunFacet that = (OpenLineageEgeriaParametricSweepRunFacet) objectToCompare;
        return Objects.equals(sweepName, that.sweepName) &&
                       Objects.equals(sweepDescription, that.sweepDescription) &&
                       Objects.equals(designPoint, that.designPoint) &&
                       Objects.equals(parameters, that.parameters);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), sweepName, sweepDescription, designPoint, parameters);
    }
}
