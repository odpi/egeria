/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.openapis;

import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;


/**
 * Checks where the connector looks for an endpoint's Open API specification, and how often it goes back to an
 * endpoint that has none.
 */
public class MonitoredEndpointTest
{
    private static final long HOUR = 60 * 60 * 1000L;


    /**
     * The specification's URL is the endpoint's URL followed by the path, whichever of them supplies the slash.
     */
    @Test
    public void testSpecificationURL()
    {
        assertEquals(new MonitoredEndpoint(null, "/v3/api-docs").getSpecificationURL("https://localhost:9443"),
                     "https://localhost:9443/v3/api-docs");
        assertEquals(new MonitoredEndpoint(null, "/v3/api-docs").getSpecificationURL("https://localhost:9443/"),
                     "https://localhost:9443/v3/api-docs");
        assertEquals(new MonitoredEndpoint(null, "openapi.json").getSpecificationURL("http://host:8087"),
                     "http://host:8087/openapi.json");
        assertEquals(new MonitoredEndpoint(null, "/api/openapi.json").getSpecificationURL("http://host:8087/root//"),
                     "http://host:8087/root/api/openapi.json");
    }


    /**
     * An endpoint with no specification is reported once, then asked again after an hour, two hours, four hours ...
     * and never less often than once a day.
     */
    @Test
    public void testMissingSpecificationBacksOff()
    {
        MonitoredEndpoint endpoint = new MonitoredEndpoint(null, "/v3/api-docs");
        long              now      = 1000000L;

        assertTrue(endpoint.isProbeDue(now), "a new endpoint is asked at the first refresh");
        assertTrue(endpoint.specificationMissing(now), "the first miss is reported");

        assertFalse(endpoint.isProbeDue(now + HOUR - 1));
        assertTrue(endpoint.isProbeDue(now + HOUR));

        now = now + HOUR;
        assertFalse(endpoint.specificationMissing(now), "later misses are not reported");
        assertFalse(endpoint.isProbeDue(now + (2 * HOUR) - 1));
        assertTrue(endpoint.isProbeDue(now + (2 * HOUR)));

        for (int i = 0; i < 10; i++)
        {
            now = now + (24 * HOUR);
            assertFalse(endpoint.specificationMissing(now));
        }

        assertFalse(endpoint.isProbeDue(now + (24 * HOUR) - 1));
        assertTrue(endpoint.isProbeDue(now + (24 * HOUR)), "the wait is capped at a day");
    }


    /**
     * Finding a specification, or an update to the Endpoint element, puts the endpoint back to being asked at
     * every refresh, and a later miss is reported again.
     */
    @Test
    public void testBackOffIsReset()
    {
        MonitoredEndpoint endpoint = new MonitoredEndpoint(null, "/v3/api-docs");
        long              now      = 1000000L;

        endpoint.specificationMissing(now);
        endpoint.specificationMissing(now + HOUR);
        endpoint.specificationFound();

        assertTrue(endpoint.isProbeDue(now + HOUR + 1));
        assertTrue(endpoint.specificationMissing(now + HOUR + 1), "a miss after a success is reported again");

        endpoint.endpointUpdated("/openapi.json");

        assertTrue(endpoint.isProbeDue(now + HOUR + 2), "an updated endpoint is asked at the next refresh");
        assertEquals(endpoint.getSpecificationPath(), "/openapi.json");
        assertEquals(endpoint.getSpecificationURL("http://host:8087"), "http://host:8087/openapi.json");
    }


    /**
     * With no lists every endpoint is monitored.  An include list names the only types of server whose endpoints
     * are monitored, and wins over an exclude list.  An exclude list leaves out just the types it names.
     */
    @Test
    public void testDeployedImplementationTypeLists()
    {
        List<String> include = List.of("OMAG Server Platform", " Apache Airflow Server ");
        List<String> exclude = List.of("Unity Catalog Server");

        assertTrue(MonitoredEndpoint.isTypeMonitored("Unity Catalog Server", null, null));
        assertTrue(MonitoredEndpoint.isTypeMonitored(null, null, new ArrayList<>()));

        assertTrue(MonitoredEndpoint.isTypeMonitored("OMAG Server Platform", include, null));
        assertTrue(MonitoredEndpoint.isTypeMonitored("apache airflow server", include, null), "case and spaces are ignored");
        assertFalse(MonitoredEndpoint.isTypeMonitored("Unity Catalog Server", include, null));
        assertFalse(MonitoredEndpoint.isTypeMonitored(null, include, null), "an endpoint with no known server type is not in an include list");

        assertFalse(MonitoredEndpoint.isTypeMonitored("Unity Catalog Server", null, exclude));
        assertFalse(MonitoredEndpoint.isTypeMonitored("unity catalog server ", null, exclude));
        assertTrue(MonitoredEndpoint.isTypeMonitored("OMAG Server Platform", null, exclude));
        assertTrue(MonitoredEndpoint.isTypeMonitored(null, null, exclude), "an endpoint with no known server type is not excluded");

        assertTrue(MonitoredEndpoint.isTypeMonitored("OMAG Server Platform", include, List.of("OMAG Server Platform")), "include wins over exclude");
        assertFalse(MonitoredEndpoint.isTypeMonitored("Unity Catalog Server", include, exclude));
    }


    /**
     * Only an HTTP 404 from the server means "no specification here".  It is recognized wherever it is in the
     * chain of exceptions; other failures are not mistaken for it.
     */
    @Test
    public void testNotFoundDetection()
    {
        Exception notFound = new Exception("CLIENT-SIDE-REST-API-CONNECTOR-503-004 REST API call refresh to server OpenAPICataloguer on platform http://host:8087 returned an unsuccessful HTTP status 404.  The response body was: ");

        assertTrue(RESTClient.isNotFound(notFound));
        assertTrue(RESTClient.isNotFound(new RuntimeException("wrapper", notFound)));
        assertFalse(RESTClient.isNotFound(new Exception("returned an unsuccessful HTTP status 401.  The response body was: ")));
        assertFalse(RESTClient.isNotFound(new Exception("returned an unsuccessful HTTP status 500.  The response body was: order 404")));
        assertFalse(RESTClient.isNotFound(new java.net.ConnectException("Connection refused")));
        assertFalse(RESTClient.isNotFound(new Exception((String) null)));
    }
}
