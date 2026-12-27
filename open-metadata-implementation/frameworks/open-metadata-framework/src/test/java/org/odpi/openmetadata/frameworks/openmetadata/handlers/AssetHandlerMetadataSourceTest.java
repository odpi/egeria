/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.handlers;

import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementHeader;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.AssetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementOriginCategory;
import org.testng.annotations.Test;

import java.util.HashMap;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotEquals;

/**
 * A metadata source always uses the same metadata collection, since it is the home metadata collection of the
 * elements created for that source, and only a request that names it is able to change them.
 */
public class AssetHandlerMetadataSourceTest
{
    private static final String SOURCE_NAME = "Server::DBMS";

    private final Map<String, String> repository = new HashMap<>();


    private String setUp(AssetHandler handler, String sourceName, String ownerGUID) throws Exception
    {
        return handler.setUpMetadataSource("user", sourceName, ownerGUID, "Cataloguer", "npa", ElementOriginCategory.EXTERNAL_SOURCE);
    }


    /**
     * Return a handler that has just started, over the shared repository.
     */
    private AssetHandler newHandler() throws Exception
    {
        AssetHandler handler = spy(new AssetHandler("testServer", null, "testService", mock(OpenMetadataClient.class)));

        doAnswer(invocation ->
        {
            String guid = repository.get(invocation.<String>getArgument(1));

            if (guid == null)
            {
                return null;
            }

            OpenMetadataRootElement element = new OpenMetadataRootElement();
            ElementHeader           header  = new ElementHeader();

            header.setGUID(guid);
            element.setElementHeader(header);

            return element;
        }).when(handler).getAssetByUniqueName(any(), any(), any(), any());

        doAnswer(invocation ->
        {
            String qualifiedName = invocation.<AssetProperties>getArgument(3).getQualifiedName();
            String guid          = "guid-" + repository.size();

            assertEquals(repository.put(qualifiedName, guid), null, qualifiedName + " is already in use");

            return guid;
        }).when(handler).createAsset(any(), any(), any(), any(), any());

        return handler;
    }


    /**
     * The same metadata collection is found after a restart, and for another ownerGUID such as that of a second database.
     *
     * @throws Exception not expected
     */
    @Test public void testSameSource() throws Exception
    {
        repository.clear();

        String guid = setUp(newHandler(), SOURCE_NAME, "database-1");

        assertEquals(setUp(newHandler(), SOURCE_NAME, "database-1"), guid);
        assertEquals(setUp(newHandler(), SOURCE_NAME, "database-2"), guid);
        assertNotEquals(setUp(newHandler(), "Another server::DBMS", "database-3"), guid);
    }


    /**
     * A metadata collection that was named from its ownerName and ownerGUID by an earlier release is still used.
     *
     * @throws Exception not expected
     */
    @Test public void testEarlierRelease() throws Exception
    {
        repository.clear();
        repository.put("MetadataCollection::Cataloguer [database-1]", "earlier-guid");

        assertEquals(setUp(newHandler(), SOURCE_NAME, "database-1"), "earlier-guid");
    }


    /**
     * The name of the metadata source may be the name of the metadata collection itself.
     *
     * @throws Exception not expected
     */
    @Test public void testExplicitCollection() throws Exception
    {
        repository.clear();
        repository.put(SOURCE_NAME, "explicit-guid");

        assertEquals(setUp(newHandler(), SOURCE_NAME, "database-1"), "explicit-guid");
    }
}
