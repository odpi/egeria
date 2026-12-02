/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.integration.openlineage;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.net.URI;
import java.util.List;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * This class represents Egeria's custom egeria_runRetry run facet.  A run includes it to say that it is another
 * attempt at the work of an earlier run - a retry after a failure, a restart from a checkpoint or a restatement
 * of results - and, optionally, which datasets written by earlier runs it supersedes.  Egeria links the earlier
 * run to this run with a ControlFlow relationship (guard RETRY) when runs are catalogued, and classifies the
 * superseded datasets as Superseded when this run completes.  Any OpenLineage producer can add it to its run events.
 * It follows the facet schema at {@value #SCHEMA_URL}.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class OpenLineageEgeriaRunRetryRunFacet extends OpenLineageRunFacet
{
    /**
     * Key of the facet in the run's facets.
     */
    public static final String FACET_NAME = "egeria_runRetry";

    /**
     * Location of the facet's schema.
     */
    public static final String SCHEMA_URL = "https://egeria-project.org/openlineage/facets/1-0-0/EgeriaRunRetryRunFacet.json#/$defs/EgeriaRunRetryRunFacet";

    private String                                                   priorRunId = null;
    private String                                                   priorJobNamespace = null;
    private String                                                   priorJobName = null;
    private Integer                                                  attempt = null;
    private String                                                   reason = null;
    private List<OpenLineageEgeriaRunRetryRunFacetSupersededDataSet> supersededDatasets = null;


    /**
     * Default constructor
     */
    public OpenLineageEgeriaRunRetryRunFacet()
    {
        super(URI.create(SCHEMA_URL));
    }


    /**
     * Return the run id of the earlier run that this run is another attempt at.
     *
     * @return string
     */
    public String getPriorRunId()
    {
        return priorRunId;
    }


    /**
     * Set up the run id of the earlier run that this run is another attempt at.
     *
     * @param priorRunId string
     */
    public void setPriorRunId(String priorRunId)
    {
        this.priorRunId = priorRunId;
    }


    /**
     * Return the namespace of the job of the earlier run, when it is not the job of this run.
     *
     * @return string
     */
    public String getPriorJobNamespace()
    {
        return priorJobNamespace;
    }


    /**
     * Set up the namespace of the job of the earlier run, when it is not the job of this run.
     *
     * @param priorJobNamespace string
     */
    public void setPriorJobNamespace(String priorJobNamespace)
    {
        this.priorJobNamespace = priorJobNamespace;
    }


    /**
     * Return the name of the job of the earlier run, when it is not the job of this run.
     *
     * @return string
     */
    public String getPriorJobName()
    {
        return priorJobName;
    }


    /**
     * Set up the name of the job of the earlier run, when it is not the job of this run.
     *
     * @param priorJobName string
     */
    public void setPriorJobName(String priorJobName)
    {
        this.priorJobName = priorJobName;
    }


    /**
     * Return the number of this attempt (the first attempt is 1, so the first retry is 2).
     *
     * @return integer
     */
    public Integer getAttempt()
    {
        return attempt;
    }


    /**
     * Set up the number of this attempt (the first attempt is 1, so the first retry is 2).
     *
     * @param attempt integer
     */
    public void setAttempt(Integer attempt)
    {
        this.attempt = attempt;
    }


    /**
     * Return the reason for the new attempt.
     *
     * @return string
     */
    public String getReason()
    {
        return reason;
    }


    /**
     * Set up the reason for the new attempt.
     *
     * @param reason string
     */
    public void setReason(String reason)
    {
        this.reason = reason;
    }


    /**
     * Return the datasets, written by earlier runs, that are superseded when this run completes.
     *
     * @return list of datasets
     */
    public List<OpenLineageEgeriaRunRetryRunFacetSupersededDataSet> getSupersededDatasets()
    {
        return supersededDatasets;
    }


    /**
     * Set up the datasets, written by earlier runs, that are superseded when this run completes.
     *
     * @param supersededDatasets list of datasets
     */
    public void setSupersededDatasets(List<OpenLineageEgeriaRunRetryRunFacetSupersededDataSet> supersededDatasets)
    {
        this.supersededDatasets = supersededDatasets;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "OpenLineageEgeriaRunRetryRunFacet{" +
                       "priorRunId='" + priorRunId + '\'' +
                       ", priorJobNamespace='" + priorJobNamespace + '\'' +
                       ", priorJobName='" + priorJobName + '\'' +
                       ", attempt=" + attempt +
                       ", reason='" + reason + '\'' +
                       ", supersededDatasets=" + supersededDatasets +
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
        OpenLineageEgeriaRunRetryRunFacet that = (OpenLineageEgeriaRunRetryRunFacet) objectToCompare;
        return Objects.equals(priorRunId, that.priorRunId) &&
                       Objects.equals(priorJobNamespace, that.priorJobNamespace) &&
                       Objects.equals(priorJobName, that.priorJobName) &&
                       Objects.equals(attempt, that.attempt) &&
                       Objects.equals(reason, that.reason) &&
                       Objects.equals(supersededDatasets, that.supersededDatasets);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), priorRunId, priorJobNamespace, priorJobName, attempt, reason, supersededDatasets);
    }
}
