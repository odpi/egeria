/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.lineageinsight.openlineage;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageRunEvent;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

/**
 * Validate that the run retry and parametric sweep facets are read from the events, and that the run profiler
 * works out the retry rate, the time wasted in runs that were retried, and the runs and design points that were
 * abandoned.
 */
public class OpenLineageRetryProfileTest
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static final String RUN_1 = "00000000-0000-0000-0000-000000000001";
    private static final String RUN_2 = "00000000-0000-0000-0000-000000000002";
    private static final String RUN_3 = "00000000-0000-0000-0000-000000000003";
    private static final String RUN_4 = "00000000-0000-0000-0000-000000000004";
    private static final String RUN_5 = "00000000-0000-0000-0000-000000000005";


    /**
     * Default constructor
     */
    public OpenLineageRetryProfileTest()
    {
    }


    /**
     * Build an event.
     *
     * @param eventType START, COMPLETE, FAIL ...
     * @param time time of day (hh:mm)
     * @param runId run identifier
     * @param runFacets JSON for the run facets (may be null)
     * @return event
     * @throws Exception problem parsing the event
     */
    private OpenLineageRunEvent event(String eventType,
                                      String time,
                                      String runId,
                                      String runFacets) throws Exception
    {
        String json = "{\"eventType\":\"" + eventType + "\",\"eventTime\":\"2026-11-20T" + time + ":00Z\"," +
                "\"producer\":\"https://example.com/producer\",\"schemaURL\":\"https://openlineage.io/spec/2-0-2/OpenLineage.json#/$defs/RunEvent\"" +
                ",\"run\":{\"runId\":\"" + runId + "\"" + ((runFacets == null) ? "" : ",\"facets\":" + runFacets) + "}" +
                ",\"job\":{\"namespace\":\"prefect://cae\",\"name\":\"compaction.solve\"},\"inputs\":[],\"outputs\":[]}";

        return OBJECT_MAPPER.readValue(json, OpenLineageRunEvent.class);
    }


    /**
     * Build the run facets for a run of a design point, which may be a retry.
     *
     * @param facetPrefix prefix of the facet names (egeria or the producer's own)
     * @param designPoint design point
     * @param priorRunId run that this run retries (may be null)
     * @param attempt number of this attempt
     * @return JSON
     */
    private String facets(String facetPrefix,
                          String designPoint,
                          String priorRunId,
                          int    attempt)
    {
        String sweep = "\"" + facetPrefix + "_parametricSweep\":{\"_producer\":\"p\",\"_schemaURL\":\"s\",\"sweepName\":\"thickness study\",\"designPoint\":\"" + designPoint + "\"}";

        if (priorRunId == null)
        {
            return "{" + sweep + "}";
        }

        return "{" + sweep + ",\"" + facetPrefix + "_runRetry\":{\"_producer\":\"p\",\"_schemaURL\":\"s\",\"priorRunId\":\"" + priorRunId + "\",\"attempt\":" + attempt + "}}";
    }


    /**
     * Build the history of a sweep with three design points: the first completes at once; the second fails
     * twice (10 and 20 minutes) and then completes; the third fails and is not retried.
     *
     * @param reader reader to add the events with
     * @param facetPrefix prefix of the facet names
     * @return history
     * @throws Exception problem parsing an event
     */
    private OpenLineageRunHistory sweepHistory(OpenLineageLogStoreReader reader,
                                               String                    facetPrefix) throws Exception
    {
        OpenLineageRunHistory history = new OpenLineageRunHistory();

        reader.addEvent(event("START",    "10:00", RUN_1, facets(facetPrefix, "1", null, 1)), null, null, history);
        reader.addEvent(event("COMPLETE", "10:30", RUN_1, null), null, null, history);

        reader.addEvent(event("START",    "11:00", RUN_2, facets(facetPrefix, "2", null, 1)), null, null, history);
        reader.addEvent(event("FAIL",     "11:10", RUN_2, null), null, null, history);
        reader.addEvent(event("START",    "12:00", RUN_3, facets(facetPrefix, "2", RUN_2, 2)), null, null, history);
        reader.addEvent(event("ABORT",    "12:20", RUN_3, null), null, null, history);
        reader.addEvent(event("START",    "13:00", RUN_4, facets(facetPrefix, "2", RUN_3, 3)), null, null, history);
        reader.addEvent(event("COMPLETE", "13:30", RUN_4, null), null, null, history);

        reader.addEvent(event("START",    "14:00", RUN_5, facets(facetPrefix, "3", null, 1)), null, null, history);
        reader.addEvent(event("FAIL",     "14:05", RUN_5, null), null, null, history);

        return history;
    }


    /**
     * Return the runs of the only job in a history.
     *
     * @param history history
     * @return runs
     */
    private List<OpenLineageRunHistory.RunRecord> runs(OpenLineageRunHistory history)
    {
        assertEquals(history.getJobs().size(), 1);

        return new ArrayList<>(history.getJobs().values().iterator().next().runs.values());
    }


    /**
     * The facets are read from whichever event of a run carries them.
     *
     * @throws Exception problem parsing an event
     */
    @Test
    public void testFacetsAreRead() throws Exception
    {
        List<OpenLineageRunHistory.RunRecord> runs = runs(sweepHistory(new OpenLineageLogStoreReader(), "egeria"));

        assertEquals(runs.size(), 5);
        assertNull(runs.get(0).priorRunId);
        assertEquals(runs.get(0).sweepName, "thickness study");
        assertEquals(runs.get(0).designPoint, "1");
        assertEquals(runs.get(2).priorRunId, RUN_2);
        assertEquals(runs.get(2).retryAttempt, Integer.valueOf(2));
        assertEquals(runs.get(2).status, "ABORT");
        assertEquals(runs.get(3).priorRunId, RUN_3);
        assertEquals(runs.get(3).designPoint, "2");
    }


    /**
     * Two of the five runs are retries; the two runs they replaced took 30 of the 95 minutes; one failed run
     * was never retried, and it leaves one of the three design points without a result.
     *
     * @throws Exception problem parsing an event
     */
    @Test
    public void testRetryProfile() throws Exception
    {
        OpenLineageRunHistory history       = sweepHistory(new OpenLineageLogStoreReader(), "egeria");
        Set<String>           retriedRunIds = LovelaceOpenLineageRunProfilerService.getRetriedRunIds(history);

        assertEquals(retriedRunIds, Set.of(RUN_2, RUN_3));

        LovelaceOpenLineageRunProfilerService.RetryProfile profile = LovelaceOpenLineageRunProfilerService.getRetryProfile(runs(history), retriedRunIds);

        assertEquals(profile.retryRuns, 2);
        assertEquals(profile.retriedRuns, 2);
        assertEquals(profile.abandonedRuns, 1);
        assertEquals(profile.wastedDuration, 30L * 60L * 1000L);
        assertEquals(profile.totalDuration, 95L * 60L * 1000L);
        assertEquals(profile.maxAttempt, Integer.valueOf(3));
        assertEquals(profile.designPoints, 3);
        assertEquals(profile.abandonedDesignPoints, 1);
    }


    /**
     * A reader that works one job at a time records the retried runs for the whole window up front.  They are used
     * in place of the runs in the history, which then holds no jobs.
     */
    @Test
    public void testRecordedRetriedRunIds()
    {
        OpenLineageRunHistory summary = new OpenLineageRunHistory();

        assertEquals(LovelaceOpenLineageRunProfilerService.getRetriedRunIds(summary), Set.of());

        summary.recordRetriedRunIds(Set.of(RUN_2, RUN_3));

        assertEquals(LovelaceOpenLineageRunProfilerService.getRetriedRunIds(summary), Set.of(RUN_2, RUN_3));
    }


    /**
     * A producer's own facets are ignored unless the reader is told their names.
     *
     * @throws Exception problem parsing an event
     */
    @Test
    public void testAlternativeFacetNames() throws Exception
    {
        OpenLineageRunHistory history = sweepHistory(new OpenLineageLogStoreReader(), "acme");

        LovelaceOpenLineageRunProfilerService.RetryProfile profile = LovelaceOpenLineageRunProfilerService.getRetryProfile(runs(history), LovelaceOpenLineageRunProfilerService.getRetriedRunIds(history));

        assertEquals(profile.retryRuns, 0);
        assertEquals(profile.retriedRuns, 0);
        assertEquals(profile.designPoints, 0);
        assertEquals(profile.abandonedRuns, 3);
        assertNull(profile.maxAttempt);

        OpenLineageLogStoreReader reader = new OpenLineageLogStoreReader();

        reader.setAlternativeFacetNames(List.of("acme_runRetry"), List.of("acme_parametricSweep"));

        history = sweepHistory(reader, "acme");
        profile = LovelaceOpenLineageRunProfilerService.getRetryProfile(runs(history), LovelaceOpenLineageRunProfilerService.getRetriedRunIds(history));

        assertEquals(profile.retryRuns, 2);
        assertEquals(profile.designPoints, 3);
        assertEquals(profile.abandonedDesignPoints, 1);
    }
}
