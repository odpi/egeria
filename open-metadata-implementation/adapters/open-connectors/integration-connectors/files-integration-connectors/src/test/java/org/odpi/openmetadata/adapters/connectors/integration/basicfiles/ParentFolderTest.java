/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.basicfiles;

import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementClassification;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementHeader;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ClassificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataAssetEncodingProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.ZoneMembershipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.DataFileProperties;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;


/**
 * A new file takes its governance zones from the nearest catalogued folder above it.  These tests check which
 * zones are chosen and how they are passed on the request to create the file.
 */
public class ParentFolderTest
{
    private static final List<String> RESTRICTED = List.of("restricted", "project-x");
    private static final List<String> FALLBACK   = List.of("quarantine");


    /**
     * Default constructor
     */
    public ParentFolderTest()
    {
    }


    /**
     * Build a folder element with the supplied zones.
     *
     * @param zones zones, or null for a folder with no ZoneMembership classification
     * @return element
     */
    private OpenMetadataRootElement folder(List<String> zones)
    {
        OpenMetadataRootElement folder = new OpenMetadataRootElement();
        ElementHeader           header = new ElementHeader();

        header.setGUID("folder-guid");

        if (zones != null)
        {
            ElementClassification    zoneMembership = new ElementClassification();
            ZoneMembershipProperties properties     = new ZoneMembershipProperties();

            properties.setZoneMembership(zones);
            zoneMembership.setClassificationProperties(properties);
            header.setZoneMembership(zoneMembership);
        }

        folder.setElementHeader(header);

        return folder;
    }


    /**
     * The zones of a catalogued folder are read from its ZoneMembership classification.
     */
    @Test public void testZonesOfFolder()
    {
        assertEquals(ParentFolder.getZones(folder(RESTRICTED)), RESTRICTED);
        assertNull(ParentFolder.getZones(folder(null)));
        assertNull(ParentFolder.getZones(folder(new ArrayList<>())));
        assertNull(ParentFolder.getZones(null));
        assertNull(ParentFolder.getZones(new OpenMetadataRootElement()));
    }


    /**
     * The zones of the parent folder are used exactly as they are - the fallback zones are not added.
     */
    @Test public void testParentZonesReplaceFallback()
    {
        ParentFolder parentFolder = new ParentFolder("folder-guid", "/data/restricted", RESTRICTED, true);

        assertEquals(ParentFolder.getNewElementZones(parentFolder, FALLBACK), RESTRICTED);
        assertEquals(ParentFolder.getNewElementZones(parentFolder, null), RESTRICTED);
    }


    /**
     * The fallback zones are used when there is no catalogued parent folder, or it has no zones.
     */
    @Test public void testFallbackZonesWhenParentHasNone()
    {
        assertEquals(ParentFolder.getNewElementZones(null, FALLBACK), FALLBACK);
        assertEquals(ParentFolder.getNewElementZones(new ParentFolder("folder-guid", "/data/open", null, true), FALLBACK), FALLBACK);
        assertEquals(ParentFolder.getNewElementZones(new ParentFolder("folder-guid", "/data/open", new ArrayList<>(), true), FALLBACK), FALLBACK);
    }


    /**
     * No zones are requested when neither the parent folder nor the connector supplies any.  The file is
     * then created as it was before this support was added.
     */
    @Test public void testNoZones()
    {
        assertNull(ParentFolder.getNewElementZones(null, null));
        assertNull(ParentFolder.getNewElementZones(new ParentFolder("folder-guid", "/data/open", null, true), new ArrayList<>()));
    }


    /**
     * A folder found further up the directory tree supplies its zones but is not linked to the new file.
     */
    @Test public void testAncestorFolder()
    {
        ParentFolder parentFolder = new ParentFolder("folder-guid", "/data/restricted", RESTRICTED, true);
        ParentFolder ancestor     = parentFolder.asAncestor();

        assertTrue(parentFolder.isDirectParent());
        assertFalse(ancestor.isDirectParent());
        assertEquals(ancestor.getGUID(), "folder-guid");
        assertEquals(ancestor.getPathName(), "/data/restricted");
        assertEquals(ancestor.getZones(), RESTRICTED);
        assertSame(ancestor.asAncestor(), ancestor);
        assertSame(ParentFolder.NONE.asAncestor(), ParentFolder.NONE);
    }


    /**
     * The fallbackZones configuration property may be a comma-separated string or a list.
     */
    @Test public void testZoneNamesFromConfiguration()
    {
        assertEquals(ParentFolder.getZoneNames("quarantine, landing-area"), Arrays.asList("quarantine", "landing-area"));
        assertEquals(ParentFolder.getZoneNames("quarantine"), List.of("quarantine"));
        assertEquals(ParentFolder.getZoneNames(Arrays.asList("quarantine", " landing-area ", "", null)), Arrays.asList("quarantine", "landing-area"));
        assertNull(ParentFolder.getZoneNames(null));
        assertNull(ParentFolder.getZoneNames(""));
        assertNull(ParentFolder.getZoneNames(" , "));
        assertNull(ParentFolder.getZoneNames(new ArrayList<>()));
    }


    /**
     * The zones are passed as a ZoneMembership classification on the request to create the element, next to
     * any other initial classifications.
     */
    @Test public void testZoneMembershipClassification()
    {
        assertNull(ParentFolder.addZoneMembership(null, null));
        assertNull(ParentFolder.addZoneMembership(null, new ArrayList<>()));

        Map<String, ClassificationProperties> classifications = ParentFolder.addZoneMembership(null, RESTRICTED);

        assertEquals(classifications.size(), 1);
        assertTrue(classifications.get(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName) instanceof ZoneMembershipProperties);
        assertEquals(((ZoneMembershipProperties) classifications.get(OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName)).getZoneMembership(), RESTRICTED);

        Map<String, ClassificationProperties> existing = new HashMap<>();

        existing.put(OpenMetadataType.DATA_ASSET_ENCODING_CLASSIFICATION.typeName, new DataAssetEncodingProperties());

        classifications = ParentFolder.addZoneMembership(existing, RESTRICTED);

        assertSame(classifications, existing);
        assertEquals(classifications.size(), 2);

        assertSame(ParentFolder.addZoneMembership(existing, null), existing);
    }


    /**
     * A path name from the catalog starts at the canonical mount point.  It is converted back to the path on
     * this machine before the connector checks whether a catalogued file still exists.
     *
     * @throws IOException unable to resolve the local mount point
     */
    @Test public void testLocalPathName() throws IOException
    {
        String localMountPoint = new File(".").getCanonicalPath();

        assertEquals(DirectoryToMonitor.getLocalPathName("/deployments/data/results.csv", "/deployments", "."), localMountPoint + "/data/results.csv");
        assertEquals(DirectoryToMonitor.getLocalPathName("/deployments", "/deployments", "."), localMountPoint);
        assertEquals(DirectoryToMonitor.getLocalPathName("/deployments/data/results.csv", "/deployments/", "."), localMountPoint + "data/results.csv");

        /*
         * Path names that are not beneath the canonical mount point are used as they are.
         */
        assertEquals(DirectoryToMonitor.getLocalPathName("/deployments2/data/results.csv", "/deployments", "."), "/deployments2/data/results.csv");
        assertEquals(DirectoryToMonitor.getLocalPathName("/data/results.csv", "/deployments", "."), "/data/results.csv");
        assertEquals(DirectoryToMonitor.getLocalPathName("/data/results.csv", null, "."), "/data/results.csv");
        assertEquals(DirectoryToMonitor.getLocalPathName("/data/results.csv", "", "."), "/data/results.csv");
        assertEquals(DirectoryToMonitor.getLocalPathName("/data/results.csv", "/data", null), "/data/results.csv");
        assertNull(DirectoryToMonitor.getLocalPathName(null, "/deployments", "."));
    }


    /**
     * Only the directories beneath the monitored directory are catalogued by the connector.
     */
    @Test public void testBelowMonitoredDirectory()
    {
        assertTrue(DirectoryToMonitor.isBelow("/data/results/postproc_attempt=02", "/data/results"));
        assertTrue(DirectoryToMonitor.isBelow("/data/results/a/b", "/data/results/"));
        assertFalse(DirectoryToMonitor.isBelow("/data/results", "/data/results"));
        assertFalse(DirectoryToMonitor.isBelow("/data/results2/a", "/data/results"));
        assertFalse(DirectoryToMonitor.isBelow("/data", "/data/results"));
        assertFalse(DirectoryToMonitor.isBelow(null, "/data/results"));
        assertFalse(DirectoryToMonitor.isBelow("/data/results/a", null));
    }


    /**
     * The configuration property is described to the connector's users.
     */
    @Test public void testConfigurationProperty()
    {
        assertEquals(BasicFilesMonitoringConfigurationProperty.FALLBACK_ZONES.getName(), "fallbackZones");
        assertEquals(ParentFolder.getZoneNames(BasicFilesMonitoringConfigurationProperty.FALLBACK_ZONES.getExample()), Arrays.asList("quarantine", "landing-area"));
    }


    /**
     * The OpenLineage identity of a file is its canonical path name and the configured namespace.
     */
    @Test
    public void testOpenLineageIdentity()
    {
        assertEquals(BasicFilesMonitoringConfigurationProperty.OPEN_LINEAGE_NAMESPACE.getName(), "openLineageNamespace");
        assertEquals(OpenLineageIdentity.getOpenLineageNamespace(null), "file");
        assertEquals(OpenLineageIdentity.getOpenLineageNamespace(new HashMap<>()), "file");

        Map<String, Object> configurationProperties = new HashMap<>();

        configurationProperties.put("openLineageNamespace", " file://hpc-store ");
        assertEquals(OpenLineageIdentity.getOpenLineageNamespace(configurationProperties), "file://hpc-store");

        configurationProperties.put("openLineageNamespace", "  ");
        assertEquals(OpenLineageIdentity.getOpenLineageNamespace(configurationProperties), "file");

        DataFileProperties properties = new DataFileProperties();

        /*
         * The identity recorded by earlier releases: the file system name before the path name, and no namespace.
         */
        properties.setResourceName("shared:/data/run=7/kpi.csv");
        assertTrue(OpenLineageIdentity.needsOpenLineageIdentity(properties, "/data/run=7/kpi.csv", "file"));

        properties.setResourceName("/data/run=7/kpi.csv");
        assertTrue(OpenLineageIdentity.needsOpenLineageIdentity(properties, "/data/run=7/kpi.csv", "file"));

        properties.setNamespacePath("file");
        assertFalse(OpenLineageIdentity.needsOpenLineageIdentity(properties, "/data/run=7/kpi.csv", "file"));
        assertTrue(OpenLineageIdentity.needsOpenLineageIdentity(properties, "/data/run=7/kpi.csv", "file://hpc-store"));

        assertFalse(OpenLineageIdentity.needsOpenLineageIdentity(null, "/data/run=7/kpi.csv", "file"));
        assertFalse(OpenLineageIdentity.needsOpenLineageIdentity(properties, null, "file"));
    }
}
