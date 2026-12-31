/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.integration.openlineage;

import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * A file is often seen from many machines, each through its own mount point, and the catalog may record either
 * the path name that one machine sees or a canonical path name.  The dataset resolver therefore looks for a file
 * dataset under each path name that the catalogued file systems map its name to.
 */
public class OpenLineageFilePathNamesTest
{
    private static final List<OpenLineageDataSetResolver.MountPoint> MOUNT_POINTS =
            List.of(new OpenLineageDataSetResolver.MountPoint("/srv/hpc", "/data"),
                    new OpenLineageDataSetResolver.MountPoint("/mnt/hpc/", "/data"),
                    new OpenLineageDataSetResolver.MountPoint("/Users/alice/landing", "/deployments/landing"));


    private List<String> pathNames(String name)
    {
        return new ArrayList<>(OpenLineageDataSetResolver.getFilePathNames(name, MOUNT_POINTS));
    }


    @Test
    public void theDatasetNameIsAlwaysTriedFirst()
    {
        assertEquals(pathNames("/tmp/scratch.csv"), List.of("/tmp/scratch.csv"));
        assertEquals(new ArrayList<>(OpenLineageDataSetResolver.getFilePathNames("/tmp/scratch.csv", null)), List.of("/tmp/scratch.csv"));
        assertEquals(pathNames("/srv/hpc/campaign=v1/dp=001").get(0), "/srv/hpc/campaign=v1/dp=001");
    }


    @Test
    public void aLocalPathNameIsMappedToItsCanonicalPathName()
    {
        assertEquals(pathNames("/srv/hpc/campaign=v1/dp=001"), List.of("/srv/hpc/campaign=v1/dp=001", "/data/campaign=v1/dp=001"));
        assertEquals(pathNames("/mnt/hpc/campaign=v1/dp=001"), List.of("/mnt/hpc/campaign=v1/dp=001", "/data/campaign=v1/dp=001"));
        assertEquals(pathNames("/Users/alice/landing/week1.csv"), List.of("/Users/alice/landing/week1.csv", "/deployments/landing/week1.csv"));
    }


    @Test
    public void aCanonicalPathNameIsMappedToEachLocalPathName()
    {
        assertEquals(pathNames("/data/campaign=v1/dp=001"),
                     List.of("/data/campaign=v1/dp=001", "/srv/hpc/campaign=v1/dp=001", "/mnt/hpc/campaign=v1/dp=001"));
    }


    @Test
    public void theMountPointItselfIsMapped()
    {
        assertEquals(pathNames("/srv/hpc"), List.of("/srv/hpc", "/data"));
    }


    @Test
    public void aMountPointOnlyMatchesWholeDirectoryNames()
    {
        /*
         * /srv/hpc-archive is not beneath /srv/hpc and /database is not beneath /data.
         */
        assertEquals(pathNames("/srv/hpc-archive/old.csv"), List.of("/srv/hpc-archive/old.csv"));
        assertEquals(pathNames("/database/sales.db"), List.of("/database/sales.db"));
    }


    @Test
    public void incompleteMountPointsAreIgnored()
    {
        List<OpenLineageDataSetResolver.MountPoint> mountPoints = new ArrayList<>();

        mountPoints.add(null);
        mountPoints.add(new OpenLineageDataSetResolver.MountPoint("/srv/hpc", null));
        mountPoints.add(new OpenLineageDataSetResolver.MountPoint(" ", "/data"));
        mountPoints.add(new OpenLineageDataSetResolver.MountPoint("/same", "/same/"));

        assertEquals(new ArrayList<>(OpenLineageDataSetResolver.getFilePathNames("/srv/hpc/file.csv", mountPoints)), List.of("/srv/hpc/file.csv"));
        assertEquals(new ArrayList<>(OpenLineageDataSetResolver.getFilePathNames("/same/file.csv", mountPoints)), List.of("/same/file.csv"));
        assertTrue(OpenLineageDataSetResolver.getFilePathNames(null, mountPoints).isEmpty());
        assertTrue(OpenLineageDataSetResolver.getFilePathNames(" ", mountPoints).isEmpty());
    }


    @Test
    public void aFileNamespaceWithAHostIsStillAFileNamespace()
    {
        assertEquals(OpenLineageNamespace.fromNamespace("file").scheme(), "file");
        assertEquals(OpenLineageNamespace.fromNamespace("file://hpc-login-01").scheme(), "file");
        assertEquals(OpenLineageNamespace.fromNamespace("file://hpc-login-01").host(), "hpc-login-01");
    }


    @Test
    public void fileMatchingIsReadFromConfiguredValues()
    {
        assertEquals(OpenLineageFileMatching.getDefault(), OpenLineageFileMatching.IGNORE_HOST);

        assertEquals(OpenLineageFileMatching.fromName("ignoreHost"), OpenLineageFileMatching.IGNORE_HOST);
        assertEquals(OpenLineageFileMatching.fromName("fileSystem"), OpenLineageFileMatching.FILE_SYSTEM);
        assertEquals(OpenLineageFileMatching.fromName("hostName"), OpenLineageFileMatching.HOST_NAME);
        assertEquals(OpenLineageFileMatching.fromName(" HOSTNAME "), OpenLineageFileMatching.HOST_NAME);
        assertEquals(OpenLineageFileMatching.fromName("FILE_SYSTEM"), OpenLineageFileMatching.FILE_SYSTEM);

        assertNull(OpenLineageFileMatching.fromName(null));
        assertNull(OpenLineageFileMatching.fromName(" "));
        assertNull(OpenLineageFileMatching.fromName("strict"));
    }


    @Test
    public void theResolverIgnoresTheHostByDefault()
    {
        OpenLineageDataSetResolver resolver = new OpenLineageDataSetResolver(null, "test");

        assertEquals(resolver.getFileMatching(), OpenLineageFileMatching.IGNORE_HOST);

        resolver.setFileMatching(OpenLineageFileMatching.HOST_NAME);
        assertEquals(resolver.getFileMatching(), OpenLineageFileMatching.HOST_NAME);

        resolver.setFileMatching(null);
        assertEquals(resolver.getFileMatching(), OpenLineageFileMatching.IGNORE_HOST);
    }


    @Test
    public void theDirectoriesAboveAFileAreTriedNearestFirst()
    {
        assertEquals(OpenLineageDataSetResolver.getEnclosingDirectories("/data/run=7/fields.zarr/c/0/1"),
                     List.of("/data/run=7/fields.zarr/c/0", "/data/run=7/fields.zarr/c", "/data/run=7/fields.zarr", "/data/run=7", "/data"));
        assertEquals(OpenLineageDataSetResolver.getEnclosingDirectories("/data/store.zarr/"), List.of("/data"));
        assertTrue(OpenLineageDataSetResolver.getEnclosingDirectories("/scratch.csv").isEmpty());
        assertTrue(OpenLineageDataSetResolver.getEnclosingDirectories("scratch.csv").isEmpty());
        assertTrue(OpenLineageDataSetResolver.getEnclosingDirectories(null).isEmpty());
    }


    @Test
    public void aFolderMayBeNamedWithOrWithoutATrailingSlash()
    {
        assertEquals(OpenLineageDataSetResolver.getAlternativeFolderName("s3://bucket", "landing/orders/"), "landing/orders");
        assertEquals(OpenLineageDataSetResolver.getAlternativeFolderName("s3a://bucket", "landing/orders"), "landing/orders/");
        assertEquals(OpenLineageDataSetResolver.getAlternativeFolderName("file", "/data/orders//"), "/data/orders");
        assertNull(OpenLineageDataSetResolver.getAlternativeFolderName("file", "/"));
        assertNull(OpenLineageDataSetResolver.getAlternativeFolderName("file", null));
        assertNull(OpenLineageDataSetResolver.getAlternativeFolderName(null, "landing/orders"));
        assertNull(OpenLineageDataSetResolver.getAlternativeFolderName("postgres://host:5432", "db.schema.orders"));
    }
}
