/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.openlineagefvt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adapters.connectors.integration.openlineage.OpenLineageCataloguerIntegrationConnector;
import org.odpi.openmetadata.adapters.connectors.integration.openlineage.controls.OpenLineageCataloguerConfigurationProperty;
import org.odpi.openmetadata.contentpacks.core.IntegrationConnectorDefinition;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageEgeriaParametricSweepRunFacet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageEgeriaRunRetryRunFacet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageEgeriaRunRetryRunFacetSupersededDataSet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageErrorMessageRunFacet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageOutputDataSet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageRunEvent;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.governanceservers.integrationdaemonservices.client.IntegrationDaemon;
import org.odpi.openmetadata.governanceservers.integrationdaemonservices.properties.IntegrationConnectorReport;
import org.odpi.openmetadata.governanceservers.integrationdaemonservices.properties.IntegrationConnectorStatus;
import org.odpi.openmetadata.governanceservers.integrationdaemonservices.properties.IntegrationGroupSummary;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;


/**
 * Verifies what the Open Lineage Cataloguer makes of a run that fails and is retried within a parameter study.
 * The first run of a design point writes its results and fails.  The second run names the first in its
 * egeria_runRetry facet, lists the first run's results as superseded, and completes.  Both carry the
 * egeria_parametricSweep facet.  The test checks the request for action raised for the failure, the retry link
 * between the runs, the Superseded classification on the first results, the sweep and its members, and the data
 * values for the parameters.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class OpenLineageRetryAndSweepFVT
{
    private static final String JOB_NAME       = "retry_and_sweep_job";
    private static final String DATA_NAMESPACE = "retry://openlineage-fvt";
    private static final String FIRST_RESULTS  = "attempt_1_results";
    private static final String SECOND_RESULTS = "attempt_2_results";
    private static final String SWEEP_NAME     = "thickness study";

    private static final PropertyHelper propertyHelper = new PropertyHelper();


    @Test
    @DisplayName("A failed run is escalated; its retry is linked to it, supersedes its results and shares its sweep and parameter values")
    void failedRunIsRetriedWithinASweep() throws Exception
    {
        setCatalogRunLineage(true);

        try
        {
            UUID firstRunId  = UUID.randomUUID();
            UUID secondRunId = UUID.randomUUID();

            /*
             * The first attempt writes its results and fails.
             */
            OpenLineageFvtTestSupport.publish(runEvent("START", firstRunId, FIRST_RESULTS, null, Map.of("thickness", "1.2")));

            OpenMetadataRootElement firstRun = OpenLineageFvtTestSupport.waitForAsset(runQualifiedName(firstRunId), "the first run");

            OpenLineageRunEvent failEvent = runEvent("FAIL", firstRunId, FIRST_RESULTS, null, Map.of("thickness", "1.2"));

            OpenLineageErrorMessageRunFacet errorMessage = new OpenLineageErrorMessageRunFacet();
            errorMessage.set_producer(OpenLineageEventFactory.PRODUCER);
            errorMessage.setMessage("non-convergence after 500 iterations");
            errorMessage.setProgrammingLanguage("python");
            failEvent.getRun().getFacets().setErrorMessage(errorMessage);

            OpenLineageFvtTestSupport.publish(failEvent);

            OpenMetadataRootElement job          = OpenLineageFvtTestSupport.waitForAsset(OpenLineageFvtTestSupport.processQualifiedName(OpenLineageEventFactory.JOB_NAMESPACE, JOB_NAME), "the job");
            OpenMetadataRootElement firstResults = OpenLineageFvtTestSupport.waitForAsset(dataSetQualifiedName(FIRST_RESULTS), "the first results");

            String jobGUID          = job.getElementHeader().getGUID();
            String firstRunGUID     = firstRun.getElementHeader().getGUID();
            String firstResultsGUID = firstResults.getElementHeader().getGUID();

            /*
             * The failure is escalated as a request for action that targets the job and the run.
             */
            OpenLineageFvtTestSupport.waitFor("the request for action for the failed run",
                                              () -> ! OpenLineageFvtTestSupport.getRelatedElements(firstRunGUID, 0, OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName).isEmpty());

            RelatedMetadataElement requestForAction = OpenLineageFvtTestSupport.getRelatedElements(firstRunGUID, 0, OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName).get(0);

            assertEquals(OpenLineageCataloguerIntegrationConnector.FAILED_RUN_ACTION_TARGET,
                         propertyHelper.getStringProperty("fvt", OpenMetadataProperty.ACTION_TARGET_NAME.name, requestForAction.getRelationshipProperties(), "fvt"));
            assertEquals(OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName, requestForAction.getElement().getType().getTypeName());
            assertTrue(propertyHelper.getStringProperty("fvt", OpenMetadataProperty.SUMMARY.name, requestForAction.getElement().getElementProperties(), "fvt").contains("non-convergence after 500 iterations"),
                       "The request for action should carry the error message");
            assertTrue(OpenLineageFvtTestSupport.areLinked(jobGUID, requestForAction.getElement().getElementGUID(), OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName),
                       "The request for action should target the job");

            /*
             * The second attempt retries the first and replaces its results.  Nothing is superseded until it completes.
             */
            OpenLineageFvtTestSupport.publish(runEvent("START", secondRunId, SECOND_RESULTS, firstRunId, Map.of("thickness", "1.2", "angle", "45")));

            OpenMetadataRootElement secondRun     = OpenLineageFvtTestSupport.waitForAsset(runQualifiedName(secondRunId), "the second run");
            String                  secondRunGUID = secondRun.getElementHeader().getGUID();

            OpenLineageFvtTestSupport.waitFor("the retry link between the runs",
                                              () -> OpenLineageFvtTestSupport.areLinked(firstRunGUID, secondRunGUID, OpenMetadataType.CONTROL_FLOW_RELATIONSHIP.typeName));

            for (RelatedMetadataElement retry : OpenLineageFvtTestSupport.getRelatedElements(firstRunGUID, 1, OpenMetadataType.CONTROL_FLOW_RELATIONSHIP.typeName))
            {
                if (secondRunGUID.equals(retry.getElement().getElementGUID()))
                {
                    assertEquals(OpenLineageCataloguerIntegrationConnector.RETRY_GUARD,
                                 propertyHelper.getStringProperty("fvt", OpenMetadataProperty.GUARD.name, retry.getRelationshipProperties(), "fvt"));
                    assertEquals("attempt 2",
                                 propertyHelper.getStringProperty("fvt", OpenMetadataProperty.LABEL.name, retry.getRelationshipProperties(), "fvt"));
                }
            }

            assertNull(superseded(firstResultsGUID), "The first results should not be superseded before the retry completes");

            OpenLineageFvtTestSupport.publish(runEvent("COMPLETE", secondRunId, SECOND_RESULTS, firstRunId, Map.of("thickness", "1.2", "angle", "45")));

            OpenLineageFvtTestSupport.waitFor("the first results to be superseded", () -> superseded(firstResultsGUID) != null);

            AttachedClassification superseded = superseded(firstResultsGUID);

            assertEquals(secondRunGUID,
                         propertyHelper.getStringProperty("fvt", OpenMetadataProperty.SUPERSEDED_BY.name, superseded.getClassificationProperties(), "fvt"));
            assertEquals("diverged",
                         propertyHelper.getStringProperty("fvt", OpenMetadataProperty.REASON.name, superseded.getClassificationProperties(), "fvt"));

            OpenMetadataRootElement secondResults = OpenLineageFvtTestSupport.waitForAsset(dataSetQualifiedName(SECOND_RESULTS), "the second results");

            assertNull(superseded(secondResults.getElementHeader().getGUID()), "The second results are current");

            /*
             * Both runs are members of the sweep.
             */
            OpenMetadataStore   openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();
            OpenMetadataElement sweep             = openMetadataStore.getMetadataElementByUniqueName("ParametricSweep::" + OpenLineageEventFactory.JOB_NAMESPACE + "::" + SWEEP_NAME,
                                                                                                    OpenMetadataProperty.QUALIFIED_NAME.name);

            assertNotNull(sweep, "The parametric sweep should be catalogued");
            assertEquals(OpenMetadataType.PARAMETRIC_SWEEP.typeName, sweep.getType().getTypeName());

            OpenLineageFvtTestSupport.waitFor("the second run to join the sweep",
                                              () -> OpenLineageFvtTestSupport.areLinked(sweep.getElementGUID(), secondRunGUID, OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName));
            assertTrue(OpenLineageFvtTestSupport.areLinked(sweep.getElementGUID(), firstRunGUID, OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName),
                       "The first run should be a member of the sweep");

            /*
             * The two runs share the data value for the thickness they both used; only the second has an angle.
             */
            OpenLineageFvtTestSupport.waitFor("the parameters of the second run",
                                              () -> OpenLineageFvtTestSupport.getRelatedElements(secondRunGUID, 1, OpenMetadataType.PROCESSING_VARIABLE_RELATIONSHIP.typeName).size() == 2);

            OpenMetadataElement thickness = openMetadataStore.getMetadataElementByUniqueName("OpenLineageParameter::" + OpenLineageEventFactory.JOB_NAMESPACE + "::thickness=1.2",
                                                                                            OpenMetadataProperty.QUALIFIED_NAME.name);
            OpenMetadataElement angle     = openMetadataStore.getMetadataElementByUniqueName("OpenLineageParameter::" + OpenLineageEventFactory.JOB_NAMESPACE + "::angle=45",
                                                                                            OpenMetadataProperty.QUALIFIED_NAME.name);

            assertNotNull(thickness, "The thickness value should be catalogued");
            assertNotNull(angle, "The angle value should be catalogued");
            assertEquals(OpenMetadataType.LITERAL_DATA_VALUE.typeName, thickness.getType().getTypeName());
            assertEquals("1.2", propertyHelper.getStringProperty("fvt", OpenMetadataProperty.DATA_VALUE.name, thickness.getElementProperties(), "fvt"));

            assertTrue(OpenLineageFvtTestSupport.areLinked(firstRunGUID, thickness.getElementGUID(), OpenMetadataType.PROCESSING_VARIABLE_RELATIONSHIP.typeName), "The first run used the thickness");
            assertTrue(OpenLineageFvtTestSupport.areLinked(secondRunGUID, thickness.getElementGUID(), OpenMetadataType.PROCESSING_VARIABLE_RELATIONSHIP.typeName), "The second run used the thickness");
            assertTrue(OpenLineageFvtTestSupport.areLinked(secondRunGUID, angle.getElementGUID(), OpenMetadataType.PROCESSING_VARIABLE_RELATIONSHIP.typeName), "The second run used the angle");
            assertFalse(OpenLineageFvtTestSupport.areLinked(firstRunGUID, angle.getElementGUID(), OpenMetadataType.PROCESSING_VARIABLE_RELATIONSHIP.typeName), "The first run had no angle");
        }
        finally
        {
            /*
             * The other tests in the suite expect the cataloguer's default behaviour.
             */
            setCatalogRunLineage(false);
        }
    }


    /**
     * Return the Superseded classification of an element, if it has one.
     *
     * @param elementGUID unique identifier of the element
     * @return classification or null
     * @throws Exception repository problem
     */
    private static AttachedClassification superseded(String elementGUID) throws Exception
    {
        OpenMetadataElement element = ConnectorContextFactory.newContext().getOpenMetadataStore().getMetadataElementByGUID(elementGUID);

        if ((element != null) && (element.getClassifications() != null))
        {
            for (AttachedClassification classification : element.getClassifications())
            {
                if (OpenMetadataType.SUPERSEDED_CLASSIFICATION.typeName.equals(classification.getClassificationName()))
                {
                    return classification;
                }
            }
        }

        return null;
    }


    /**
     * Turn the cataloguer's catalogRunLineage option on or off.  The integration daemon restarts the connector
     * with the new configuration properties.
     *
     * @param catalogRunLineage new value
     * @throws Exception problem calling the integration daemon
     */
    private static void setCatalogRunLineage(boolean catalogRunLineage) throws Exception
    {
        Map<String, Object> configurationProperties = new HashMap<>();

        configurationProperties.put(OpenLineageCataloguerConfigurationProperty.CATALOG_RUN_LINEAGE.getName(), Boolean.toString(catalogRunLineage));

        IntegrationDaemon integrationDaemon = OMAGPlatformExtension.getIntegrationDaemonClient();
        String            connectorName     = IntegrationConnectorDefinition.OPEN_LINEAGE_CATALOGUER.getConnectorName();

        integrationDaemon.updateConfigurationProperties(connectorName, true, configurationProperties);

        /*
         * The new instance of the connector registers for events when the daemon's refresh thread starts it.  An
         * event published before then is not delivered to it.
         */
        OpenLineageFvtTestSupport.waitFor("the cataloguer to restart", () ->
        {
            IntegrationGroupSummary summary = integrationDaemon.getIntegrationGroupSummary(OMAGPlatformExtension.INTEGRATION_GROUP.getQualifiedName());

            if ((summary != null) && (summary.getIntegrationConnectorReports() != null))
            {
                for (IntegrationConnectorReport connectorReport : summary.getIntegrationConnectorReports())
                {
                    if (connectorName.equals(connectorReport.getConnectorName()))
                    {
                        return connectorReport.getConnectorStatus() == IntegrationConnectorStatus.WAITING;
                    }
                }
            }

            return false;
        });
    }


    /**
     * Build an event for a run of a design point of the sweep that writes its results.
     *
     * @param eventType START, COMPLETE or FAIL
     * @param runId run identifier
     * @param resultsName name of the dataset the run writes
     * @param priorRunId the run that this run retries (null for a first attempt)
     * @param parameters the parameter values of the design point
     * @return event
     */
    private static OpenLineageRunEvent runEvent(String              eventType,
                                                UUID                runId,
                                                String              resultsName,
                                                UUID                priorRunId,
                                                Map<String, String> parameters)
    {
        OpenLineageRunEvent event = OpenLineageEventFactory.runEvent(eventType, Instant.now(), runId, JOB_NAME);

        OpenLineageOutputDataSet output = new OpenLineageOutputDataSet();

        output.setNamespace(DATA_NAMESPACE);
        output.setName(resultsName);

        event.setOutputs(List.of(output));

        OpenLineageEgeriaParametricSweepRunFacet sweep = new OpenLineageEgeriaParametricSweepRunFacet();

        sweep.set_producer(OpenLineageEventFactory.PRODUCER);
        sweep.setSweepName(SWEEP_NAME);
        sweep.setSweepDescription("Runs of the FVT job for a range of thicknesses.");
        sweep.setDesignPoint("17");
        sweep.setParameters(parameters);

        event.getRun().getFacets().setEgeriaParametricSweep(sweep);

        if (priorRunId != null)
        {
            OpenLineageEgeriaRunRetryRunFacetSupersededDataSet supersededDataSet = new OpenLineageEgeriaRunRetryRunFacetSupersededDataSet();

            supersededDataSet.setNamespace(DATA_NAMESPACE);
            supersededDataSet.setName(FIRST_RESULTS);
            supersededDataSet.setReason("diverged");

            OpenLineageEgeriaRunRetryRunFacet runRetry = new OpenLineageEgeriaRunRetryRunFacet();

            runRetry.set_producer(OpenLineageEventFactory.PRODUCER);
            runRetry.setPriorRunId(priorRunId.toString());
            runRetry.setAttempt(2);
            runRetry.setReason("non-convergence after 500 iterations");
            runRetry.setSupersededDatasets(List.of(supersededDataSet));

            event.getRun().getFacets().setEgeriaRunRetry(runRetry);
        }

        return event;
    }


    /**
     * Build the qualified name the cataloguer uses for a run.
     *
     * @param runId run identifier
     * @return qualified name
     */
    private static String runQualifiedName(UUID runId)
    {
        return "OpenLineageRun::" + OpenLineageEventFactory.JOB_NAMESPACE + "::" + JOB_NAME + "::" + runId;
    }


    /**
     * Build the qualified name the cataloguer uses for one of this test's datasets (a generic DataStore, since the
     * namespace does not name a known technology).
     *
     * @param name dataset name
     * @return qualified name
     */
    private static String dataSetQualifiedName(String name)
    {
        return OpenLineageFvtTestSupport.assetQualifiedName(OpenMetadataType.DATA_STORE.typeName, DATA_NAMESPACE, name);
    }
}
