/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.openapis;

import java.util.List;

/**
 * MonitoredEndpoint describes one of the URLs that the connector asks for an Open API specification.
 * It remembers where the specification is published and, when there is no specification there, how long
 * to wait before asking again.
 * <br>
 * Many catalogued endpoints belong to services that publish no Open API specification - databases with an HTTP
 * console, user interfaces, REST proxies.  Such an endpoint is not skipped for good, since a service may start
 * publishing a specification, but it is asked less and less often: after an hour, then two, four and so on up to
 * once a day.  The refresh thread and the thread delivering Endpoint events both use it.
 */
class MonitoredEndpoint
{
    static final long INITIAL_RETRY_INTERVAL = 60 * 60 * 1000L;
    static final long MAXIMUM_RETRY_INTERVAL = 24 * 60 * 60 * 1000L;

    private final RESTClient restClient;
    private       String     specificationPath;
    private       long       retryInterval = 0L;
    private       long       nextProbeTime = 0L;


    /**
     * Constructor
     *
     * @param restClient client for calling the endpoint
     * @param specificationPath path of the Open API specification, added to the endpoint's URL
     */
    MonitoredEndpoint(RESTClient restClient,
                      String     specificationPath)
    {
        this.restClient        = restClient;
        this.specificationPath = specificationPath;
    }


    /**
     * Return the client for calling the endpoint.
     *
     * @return client
     */
    RESTClient getRESTClient()
    {
        return restClient;
    }


    /**
     * Return the path of the Open API specification.
     *
     * @return path
     */
    synchronized String getSpecificationPath()
    {
        return specificationPath;
    }


    /**
     * The description of the endpoint has been retrieved again (because it changed).  Whether or not the path
     * is different, the endpoint is asked for its specification at the next refresh.
     *
     * @param specificationPath path of the Open API specification
     */
    synchronized void endpointUpdated(String specificationPath)
    {
        this.specificationPath = specificationPath;
        this.specificationFound();
    }


    /**
     * Is it time to ask this endpoint for its specification?
     *
     * @param now current time
     * @return boolean
     */
    synchronized boolean isProbeDue(long now)
    {
        return now >= nextProbeTime;
    }


    /**
     * The endpoint returned a specification, so it is asked again at every refresh.
     */
    synchronized void specificationFound()
    {
        retryInterval = 0L;
        nextProbeTime = 0L;
    }


    /**
     * The endpoint has no specification at the path.  Work out when to ask again.
     *
     * @param now current time
     * @return true if this is the first time in a row that the specification was missing - which is the
     * time to report it
     */
    synchronized boolean specificationMissing(long now)
    {
        boolean firstTime = (retryInterval == 0L);

        if (firstTime)
        {
            retryInterval = INITIAL_RETRY_INTERVAL;
        }
        else
        {
            retryInterval = Math.min(retryInterval * 2, MAXIMUM_RETRY_INTERVAL);
        }

        nextProbeTime = now + retryInterval;

        return firstTime;
    }


    /**
     * Should the endpoints of a server with this deployed implementation type be monitored?  An include list
     * names the only types to monitor, and takes precedence over an exclude list.  With an include list, an
     * endpoint whose server is not known (or has no deployed implementation type) is not monitored; with only
     * an exclude list, it is.  Names are compared ignoring case and surrounding spaces.
     *
     * @param deployedImplementationType deployed implementation type of the endpoint's server (may be null)
     * @param includeTypes types to include (null or empty for no list)
     * @param excludeTypes types to exclude (null or empty for no list)
     * @return boolean
     */
    static boolean isTypeMonitored(String       deployedImplementationType,
                                   List<String> includeTypes,
                                   List<String> excludeTypes)
    {
        if ((includeTypes != null) && (! includeTypes.isEmpty()))
        {
            return isInList(deployedImplementationType, includeTypes);
        }

        if ((excludeTypes != null) && (! excludeTypes.isEmpty()))
        {
            return ! isInList(deployedImplementationType, excludeTypes);
        }

        return true;
    }


    /**
     * Is the value in the list, ignoring case and surrounding spaces?
     *
     * @param value value to look for (may be null)
     * @param list list of values
     * @return boolean
     */
    private static boolean isInList(String       value,
                                    List<String> list)
    {
        if (value != null)
        {
            for (String listValue : list)
            {
                if ((listValue != null) && (listValue.trim().equalsIgnoreCase(value.trim())))
                {
                    return true;
                }
            }
        }

        return false;
    }


    /**
     * Return the URL of the Open API specification, with exactly one slash between the endpoint's URL and the path.
     *
     * @param url URL of the endpoint
     * @return URL of the specification
     */
    synchronized String getSpecificationURL(String url)
    {
        String root = url;

        while (root.endsWith("/"))
        {
            root = root.substring(0, root.length() - 1);
        }

        if (specificationPath.startsWith("/"))
        {
            return root + specificationPath;
        }

        return root + "/" + specificationPath;
    }
}
