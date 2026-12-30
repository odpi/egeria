/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.governanceservers.integrationdaemonservices.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import io.openlineage.client.OpenLineageClientUtils;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.util.HashMap;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * Verify that an event passed to the client as a bean from the OpenLineage library reaches the integration daemon as
 * OpenLineage JSON.  The times used to be sent as numbers, which the connectors could not read as times: the
 * PostgreSQL log store did not store the event and the cataloguer did not record when the run started.
 */
public class IntegrationDaemonOpenLineageTest
{
    private static final String EVENT_TIME         = "2026-12-30T10:00:00.123Z";
    private static final String NOMINAL_START_TIME = "2026-12-30T09:00:00Z";
    private static final String EVENT              = """
            {
              "eventType": "START",
              "eventTime": "%s",
              "producer": "https://example.com/producer",
              "schemaURL": "https://openlineage.io/spec/2-0-2/OpenLineage.json#/$defs/RunEvent",
              "run": {
                "runId": "3f5e83fa-3480-44ff-99c5-ff943904e5e8",
                "facets": {
                  "nominalTime": {
                    "_producer": "https://example.com/producer",
                    "_schemaURL": "https://openlineage.io/spec/facets/1-0-1/NominalTimeRunFacet.json",
                    "nominalStartTime": "%s"
                  },
                  "example_facet": {
                    "_producer": "https://example.com/producer",
                    "_schemaURL": "https://example.com/facet.json",
                    "attempt": 2
                  }
                }
              },
              "job": {"namespace": "example", "name": "count_orders"},
              "inputs": [],
              "outputs": []
            }
            """.formatted(EVENT_TIME, NOMINAL_START_TIME);

    private          HttpServer server;
    private volatile String     receivedBody = null;


    @BeforeClass
    public void startServer() throws Exception
    {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);

        server.createContext("/", exchange ->
        {
            receivedBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);

            byte[] response = "{\"class\":\"VoidResponse\",\"relatedHTTPCode\":200}".getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, response.length);
            exchange.getResponseBody().write(response);
            exchange.close();
        });

        server.start();
    }


    @AfterClass
    public void stopServer()
    {
        server.stop(0);
    }


    /**
     * The times are sent as ISO-8601 strings, the producer's own facets are kept and unused facets are left out.
     *
     * @throws Exception not expected
     */
    @Test
    public void testRunEventIsSentAsOpenLineageJSON() throws Exception
    {
        IntegrationDaemon client = new IntegrationDaemon("integration-daemon",
                                                         "http://127.0.0.1:" + server.getAddress().getPort(),
                                                         new HashMap<>(),
                                                         "test-user",
                                                         null);

        client.publishOpenLineageEvent(OpenLineageClientUtils.runEventFromJson(EVENT));

        JsonNode event = new ObjectMapper().readTree(receivedBody);

        assertTrue(event.get("eventTime").isTextual(), receivedBody);
        assertEquals(OffsetDateTime.parse(event.get("eventTime").asText()).toInstant(), OffsetDateTime.parse(EVENT_TIME).toInstant());
        assertEquals(event.get("eventType").asText(), "START");
        assertEquals(event.get("job").get("name").asText(), "count_orders");

        JsonNode runFacets = event.get("run").get("facets");

        assertTrue(runFacets.get("nominalTime").get("nominalStartTime").isTextual(), receivedBody);
        assertEquals(OffsetDateTime.parse(runFacets.get("nominalTime").get("nominalStartTime").asText()).toInstant(),
                     OffsetDateTime.parse(NOMINAL_START_TIME).toInstant());
        assertEquals(runFacets.get("example_facet").get("attempt").asInt(), 2);
        assertFalse(runFacets.has("parent"), receivedBody);
    }
}
