/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.openlineage;

import org.odpi.openmetadata.adapters.connectors.integration.openlineage.controls.OpenLineageCataloguerConfigurationProperty;
import org.odpi.openmetadata.adapters.connectors.integration.openlineage.controls.OpenLineageParameterMaterialization;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageEgeriaParametricSweepRunFacet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageEgeriaRunRetryRunFacet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageEgeriaRunRetryRunFacetSupersededDataSet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageExecutionParametersRunFacet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageExecutionParametersRunFacetParameter;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageJob;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageRunFacets;
import org.odpi.openmetadata.frameworks.openmetadata.properties.SupersededProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.collections.CollectionMembershipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.lineage.ControlFlowProperties;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;

/**
 * The cataloguer links a run to the run that retried it, marks the datasets that the retry replaced as
 * superseded, groups runs into parametric sweeps and records their parameter values.  These tests check the
 * names and properties that it gives to the metadata.
 */
public class OpenLineageRetrySweepParameterTest
{
    private final OpenLineageCataloguerIntegrationConnector connector = new OpenLineageCataloguerIntegrationConnector();


    /**
     * Default constructor
     */
    public OpenLineageRetrySweepParameterTest()
    {
    }


    /**
     * Build a job.
     *
     * @return job
     */
    private OpenLineageJob job()
    {
        OpenLineageJob job = new OpenLineageJob();

        job.setNamespace("prefect://cae");
        job.setName("compaction.solve");

        return job;
    }


    /**
     * The materialization option accepts the configuration name and the constant name, and is per parameter
     * unless configured otherwise.
     */
    @Test public void testParameterMaterializationNames()
    {
        assertEquals(OpenLineageParameterMaterialization.getDefault(), OpenLineageParameterMaterialization.PER_PARAMETER);
        assertEquals(OpenLineageParameterMaterialization.fromName("perParameter"), OpenLineageParameterMaterialization.PER_PARAMETER);
        assertEquals(OpenLineageParameterMaterialization.fromName("PER_PARAMETER"), OpenLineageParameterMaterialization.PER_PARAMETER);
        assertEquals(OpenLineageParameterMaterialization.fromName(" Composite "), OpenLineageParameterMaterialization.COMPOSITE);
        assertEquals(OpenLineageParameterMaterialization.fromName("none"), OpenLineageParameterMaterialization.NONE);
        assertNull(OpenLineageParameterMaterialization.fromName("everything"));
        assertNull(OpenLineageParameterMaterialization.fromName(" "));
        assertNull(OpenLineageParameterMaterialization.fromName(null));
        assertEquals(OpenLineageCataloguerConfigurationProperty.PARAMETER_MATERIALIZATION.getExample(), OpenLineageParameterMaterialization.getDefault().getName());
    }


    /**
     * The earlier run is a run of the same job unless the facet names another job.
     */
    @Test public void testPriorJob()
    {
        OpenLineageEgeriaRunRetryRunFacet runRetry = new OpenLineageEgeriaRunRetryRunFacet();
        OpenLineageJob                    job      = job();

        assertSame(OpenLineageCataloguerIntegrationConnector.getPriorJob(job, runRetry), job);

        runRetry.setPriorJobName("compaction.mesh");

        OpenLineageJob priorJob = OpenLineageCataloguerIntegrationConnector.getPriorJob(job, runRetry);

        assertEquals(priorJob.getNamespace(), "prefect://cae");
        assertEquals(priorJob.getName(), "compaction.mesh");

        runRetry.setPriorJobNamespace("prefect://mesh");

        assertEquals(OpenLineageCataloguerIntegrationConnector.getPriorJob(job, runRetry).getNamespace(), "prefect://mesh");
    }


    /**
     * The link from the earlier run to its retry is a control flow guarded by RETRY.
     */
    @Test public void testRetryControlFlow()
    {
        OpenLineageEgeriaRunRetryRunFacet runRetry = new OpenLineageEgeriaRunRetryRunFacet();

        ControlFlowProperties properties = OpenLineageCataloguerIntegrationConnector.getRetryControlFlow(runRetry);

        assertEquals(properties.getGuard(), "RETRY");
        assertEquals(properties.getLabel(), "retry");
        assertNull(properties.getDescription());

        runRetry.setAttempt(3);
        runRetry.setReason("non-convergence");

        properties = OpenLineageCataloguerIntegrationConnector.getRetryControlFlow(runRetry);

        assertEquals(properties.getGuard(), "RETRY");
        assertEquals(properties.getLabel(), "attempt 3");
        assertEquals(properties.getDescription(), "non-convergence");
    }


    /**
     * A dataset is superseded from the time of the event, by the run, for the reason given for the dataset or,
     * failing that, for the retry.
     */
    @Test public void testSupersededProperties()
    {
        OpenLineageEgeriaRunRetryRunFacet                  runRetry = new OpenLineageEgeriaRunRetryRunFacet();
        OpenLineageEgeriaRunRetryRunFacetSupersededDataSet dataSet  = new OpenLineageEgeriaRunRetryRunFacetSupersededDataSet();
        Date                                               now      = new Date();
        Date                                               earlier  = new Date(now.getTime() - 60000);
        Date                                               later    = new Date(now.getTime() + 60000);

        runRetry.setReason("mesh refined");

        SupersededProperties properties = OpenLineageCataloguerIntegrationConnector.getSupersededProperties(dataSet, runRetry, "run-guid", earlier, now);

        assertEquals(properties.getSupersededBy(), "run-guid");
        assertEquals(properties.getReason(), "mesh refined");
        assertEquals(properties.getEffectiveFrom(), earlier);

        dataSet.setReason("diverged result");

        assertEquals(OpenLineageCataloguerIntegrationConnector.getSupersededProperties(dataSet, runRetry, "run-guid", earlier, now).getReason(), "diverged result");

        /*
         * A classification that starts in the future would not be visible, so neither a future time nor a
         * missing time is used.
         */
        assertNull(OpenLineageCataloguerIntegrationConnector.getSupersededProperties(dataSet, runRetry, "run-guid", later, now).getEffectiveFrom());
        assertNull(OpenLineageCataloguerIntegrationConnector.getSupersededProperties(dataSet, runRetry, "run-guid", null, now).getEffectiveFrom());
    }


    /**
     * Runs in the same namespace that name the same sweep share a collection.
     */
    @Test public void testSweepQualifiedName()
    {
        assertEquals(OpenLineageCataloguerIntegrationConnector.getSweepQualifiedName(job(), "thickness study"),
                     "ParametricSweep::prefect://cae::thickness study");
        assertTrue(OpenLineageCataloguerIntegrationConnector.getSweepQualifiedName(null, "thickness study").endsWith("::thickness study"));
    }


    /**
     * A run is a member of its sweep as a design point; a job is a member for all of its design points.
     */
    @Test public void testSweepMembership()
    {
        OpenLineageEgeriaParametricSweepRunFacet sweep = new OpenLineageEgeriaParametricSweepRunFacet();

        sweep.setSweepName("thickness study");
        sweep.setDesignPoint("17");

        CollectionMembershipProperties runMembership = connector.getSweepMembership(sweep, true);

        assertEquals(runMembership.getMembershipType(), "design point");
        assertTrue(runMembership.getMembershipRationale().contains("design point 17"));

        CollectionMembershipProperties jobMembership = connector.getSweepMembership(sweep, false);

        assertEquals(jobMembership.getMembershipType(), "job");
        assertTrue(! jobMembership.getMembershipRationale().contains("17"));

        sweep.setDesignPoint(null);

        assertEquals(connector.getSweepMembership(sweep, true).getMembershipRationale(), "A run of the parametric sweep.");
    }


    /**
     * The parameters of a run come from both facets, in name order, and the sweep's value wins.
     */
    @Test public void testRunParameters()
    {
        assertTrue(OpenLineageCataloguerIntegrationConnector.getRunParameters(null, null).isEmpty());
        assertTrue(OpenLineageCataloguerIntegrationConnector.getRunParameters(new OpenLineageRunFacets(), null).isEmpty());

        OpenLineageRunFacets                                  facets              = new OpenLineageRunFacets();
        OpenLineageExecutionParametersRunFacet                executionParameters = new OpenLineageExecutionParametersRunFacet();
        List<OpenLineageExecutionParametersRunFacetParameter> parameterList       = new ArrayList<>();

        parameterList.add(parameter("solver", "implicit"));
        parameterList.add(parameter("thickness", "1.0"));
        parameterList.add(parameter("unset", null));
        parameterList.add(null);
        executionParameters.setParameters(parameterList);
        facets.setExecutionParameters(executionParameters);

        OpenLineageEgeriaParametricSweepRunFacet sweep           = new OpenLineageEgeriaParametricSweepRunFacet();
        Map<String, String>                      sweepParameters = new HashMap<>();

        sweepParameters.put("thickness", "1.2");
        sweepParameters.put("angle", "45");
        sweep.setParameters(sweepParameters);

        Map<String, String> parameters = OpenLineageCataloguerIntegrationConnector.getRunParameters(facets, sweep);

        assertEquals(new ArrayList<>(parameters.keySet()), List.of("angle", "solver", "thickness"));
        assertEquals(parameters.get("thickness"), "1.2");
        assertEquals(parameters.get("solver"), "implicit");
        assertEquals(parameters.get("angle"), "45");
    }


    /**
     * A parameter value has one data value for each namespace, parameter and value.  A long value is cut short
     * in the name, and two long values that start the same way still have different names.
     */
    @Test public void testParameterQualifiedName()
    {
        assertEquals(OpenLineageCataloguerIntegrationConnector.getParameterQualifiedName(job(), "thickness", "1.2"),
                     "OpenLineageParameter::prefect://cae::thickness=1.2");

        String longValue      = "x".repeat(OpenLineageCataloguerIntegrationConnector.MAX_PARAMETER_VALUE_IN_NAME + 100);
        String otherLongValue = longValue + "y";

        String name      = OpenLineageCataloguerIntegrationConnector.getParameterQualifiedName(job(), "deck", longValue);
        String otherName = OpenLineageCataloguerIntegrationConnector.getParameterQualifiedName(job(), "deck", otherLongValue);

        assertTrue(name.length() < longValue.length());
        assertNotEquals(name, otherName);
        assertEquals(name, OpenLineageCataloguerIntegrationConnector.getParameterQualifiedName(job(), "deck", longValue));
    }


    /**
     * Build a parameter for the executionParameters facet.
     *
     * @param key name of the parameter
     * @param value value of the parameter
     * @return parameter
     */
    private OpenLineageExecutionParametersRunFacetParameter parameter(String key,
                                                                      String value)
    {
        OpenLineageExecutionParametersRunFacetParameter parameter = new OpenLineageExecutionParametersRunFacetParameter();

        parameter.setKey(key);
        parameter.setValue(value);

        return parameter;
    }
}
