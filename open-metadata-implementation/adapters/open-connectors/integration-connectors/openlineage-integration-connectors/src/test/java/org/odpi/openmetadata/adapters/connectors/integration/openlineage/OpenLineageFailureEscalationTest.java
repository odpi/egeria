/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.openlineage;

import org.odpi.openmetadata.adapters.connectors.integration.openlineage.controls.OpenLineageCataloguerConfigurationProperty;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageErrorMessageRunFacet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageExtractionErrorRunFacet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageJob;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageRun;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageRunEvent;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageRunFacets;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.RequestForActionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.Test;

import java.net.URI;
import java.util.UUID;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * When a run fails or is aborted, the cataloguer creates a request for action annotation.  These tests check
 * which events are escalated and what the annotation says.
 */
public class OpenLineageFailureEscalationTest
{
    private static final UUID RUN_ID = UUID.fromString("0190a8f2-3c4d-7e5f-8a9b-0c1d2e3f4a5b");

    private final OpenLineageCataloguerIntegrationConnector connector = new OpenLineageCataloguerIntegrationConnector();


    /**
     * Default constructor
     */
    public OpenLineageFailureEscalationTest()
    {
    }


    /**
     * Build a run event for a job.
     *
     * @param eventType FAIL, ABORT ...
     * @param facets run facets (may be null)
     * @return event
     */
    private OpenLineageRunEvent event(String               eventType,
                                      OpenLineageRunFacets facets)
    {
        OpenLineageRunEvent event = new OpenLineageRunEvent();
        OpenLineageRun      run   = new OpenLineageRun();
        OpenLineageJob      job   = new OpenLineageJob();

        run.setRunId(RUN_ID);
        run.setFacets(facets);
        job.setNamespace("prefect://cae");
        job.setName("compaction.solve");

        event.setRun(run);
        event.setJob(job);
        event.setEventType(eventType);
        event.setEventTime("2026-11-20T10:15:00Z");
        event.setProducer(URI.create("https://example.org/solver"));

        return event;
    }


    /**
     * Build the run facets for an error.
     *
     * @param message error message
     * @param stackTrace stack trace (may be null)
     * @return facets
     */
    private OpenLineageRunFacets errorFacets(String message,
                                             String stackTrace)
    {
        OpenLineageRunFacets            facets = new OpenLineageRunFacets();
        OpenLineageErrorMessageRunFacet error  = new OpenLineageErrorMessageRunFacet();

        error.setMessage(message);
        error.setProgrammingLanguage("python");
        error.setStackTrace(stackTrace);
        facets.setErrorMessage(error);

        return facets;
    }


    /**
     * Only the events that end a run without completing it are escalated.
     */
    @Test public void testWhichEventsAreFailures()
    {
        assertTrue(OpenLineageCataloguerIntegrationConnector.isFailedRun("FAIL"));
        assertTrue(OpenLineageCataloguerIntegrationConnector.isFailedRun("ABORT"));
        assertFalse(OpenLineageCataloguerIntegrationConnector.isFailedRun("START"));
        assertFalse(OpenLineageCataloguerIntegrationConnector.isFailedRun("RUNNING"));
        assertFalse(OpenLineageCataloguerIntegrationConnector.isFailedRun("COMPLETE"));
        assertFalse(OpenLineageCataloguerIntegrationConnector.isFailedRun("OTHER"));
        assertFalse(OpenLineageCataloguerIntegrationConnector.isFailedRun(null));
    }


    /**
     * Failures are escalated unless the connector is configured otherwise.
     */
    @Test public void testEscalationIsOnByDefault()
    {
        assertEquals(OpenLineageCataloguerConfigurationProperty.ESCALATE_FAILURES.getName(), "escalateFailures");
        assertEquals(OpenLineageCataloguerConfigurationProperty.ESCALATE_FAILURES.getExample(), "true");
    }


    /**
     * A FAIL event with an error message produces a request for action that carries the message, the run and
     * the job.
     */
    @Test public void testFailedRunAnnotation()
    {
        RequestForActionProperties annotation = connector.getFailureAnnotation(event("FAIL", errorFacets("non-convergence after 500 iterations", "Traceback ...")));

        assertEquals(annotation.getTypeName(), OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName);
        assertEquals(annotation.getAnnotationType(), OpenLineageCataloguerIntegrationConnector.FAILED_RUN_ANNOTATION_TYPE);
        assertEquals(annotation.getAnalysisStep(), "FAIL");
        assertEquals(annotation.getSummary(), "Run " + RUN_ID + " of compaction.solve failed: non-convergence after 500 iterations");
        assertTrue(annotation.getActionSourceName().endsWith("compaction.solve"));
        assertTrue(annotation.getActionSourceName().startsWith("prefect://cae"));
        assertTrue(annotation.getActionRequested().contains("failed"));
        assertEquals(annotation.getActionProperties().get("runId"), RUN_ID.toString());
        assertEquals(annotation.getActionProperties().get("eventType"), "FAIL");
        assertEquals(annotation.getActionProperties().get("eventTime"), "2026-11-20T10:15:00Z");
        assertEquals(annotation.getActionProperties().get("jobNamespace"), "prefect://cae");
        assertEquals(annotation.getActionProperties().get("jobName"), "compaction.solve");
        assertEquals(annotation.getActionProperties().get("errorMessage"), "non-convergence after 500 iterations");
        assertEquals(annotation.getActionProperties().get("errorMessage.programmingLanguage"), "python");
        assertEquals(annotation.getActionProperties().get("errorMessage.stackTrace"), "Traceback ...");
    }


    /**
     * An ABORT event is escalated too, and says that the run was aborted rather than that it failed.
     */
    @Test public void testAbortedRunAnnotation()
    {
        RequestForActionProperties annotation = connector.getFailureAnnotation(event("ABORT", null));

        assertEquals(annotation.getAnnotationType(), OpenLineageCataloguerIntegrationConnector.ABORTED_RUN_ANNOTATION_TYPE);
        assertEquals(annotation.getAnalysisStep(), "ABORT");
        assertEquals(annotation.getSummary(), "Run " + RUN_ID + " of compaction.solve was aborted");
        assertTrue(annotation.getActionRequested().contains("aborted"));
        assertEquals(annotation.getActionProperties().get("eventType"), "ABORT");
        assertNull(annotation.getActionProperties().get("errorMessage"));
    }


    /**
     * A long stack trace is cut short so that the annotation stays a reasonable size.
     */
    @Test public void testLongStackTraceIsTruncated()
    {
        String stackTrace = "x".repeat(OpenLineageCataloguerIntegrationConnector.MAX_STACK_TRACE_LENGTH + 500);

        RequestForActionProperties annotation = connector.getFailureAnnotation(event("FAIL", errorFacets("out of memory", stackTrace)));

        assertEquals(annotation.getActionProperties().get("errorMessage.stackTrace").length(), OpenLineageCataloguerIntegrationConnector.MAX_STACK_TRACE_LENGTH);
    }


    /**
     * The counts of failed extraction tasks are recorded when the event carries them.
     */
    @Test public void testExtractionErrorCounts()
    {
        OpenLineageRunFacets               facets          = new OpenLineageRunFacets();
        OpenLineageExtractionErrorRunFacet extractionError = new OpenLineageExtractionErrorRunFacet();

        extractionError.setTotalTasks(12L);
        extractionError.setFailedTasks(3L);
        facets.setExtractionError(extractionError);

        RequestForActionProperties annotation = connector.getFailureAnnotation(event("FAIL", facets));

        assertEquals(annotation.getActionProperties().get("extractionError.totalTasks"), "12");
        assertEquals(annotation.getActionProperties().get("extractionError.failedTasks"), "3");
        assertEquals(annotation.getSummary(), "Run " + RUN_ID + " of compaction.solve failed");
    }
}
