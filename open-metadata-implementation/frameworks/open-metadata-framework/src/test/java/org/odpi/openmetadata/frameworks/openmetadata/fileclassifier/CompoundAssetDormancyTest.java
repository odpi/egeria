/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.fileclassifier;

import org.testng.annotations.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNull;

/**
 * CompoundAssetDormancyTest checks the modification times that a compound asset reports for judging how long
 * it has been dormant.  A file whose modification time is the epoch is one where the file system did not supply
 * the time, so it is ignored rather than making the compound asset look decades old.
 */
public class CompoundAssetDormancyTest
{
    private static final long DAY = 24L * 60L * 60L * 1000L;


    /**
     * The newest and oldest measured times are reported; an epoch time is ignored.
     *
     * @throws Exception not expected
     */
    @Test public void testNewestAndOldestTimes() throws Exception
    {
        long now    = (System.currentTimeMillis() / 1000L) * 1000L;
        long newest = now - (180 * DAY);
        long oldest = now - (400 * DAY);

        Path folder = Files.createTempDirectory("compound-asset-dormancy-test");

        try
        {
            File newestFile  = this.createFile(folder, "part-0.parquet", newest);
            File oldestFile  = this.createFile(folder, "part-1.parquet", oldest);
            File unknownFile = this.createFile(folder, "part-2.parquet", 0L);

            CompoundAsset compoundAsset = new CompoundAsset(null, folder.toFile(), List.of(newestFile, oldestFile, unknownFile), "test");

            assertEquals(compoundAsset.getLastModifiedTime().getTime(), newest);
            assertEquals(compoundAsset.getOldestModifiedTime().getTime(), oldest);

            CompoundAsset unmeasuredAsset = new CompoundAsset(null, folder.toFile(), List.of(unknownFile), "test");

            assertNull(unmeasuredAsset.getLastModifiedTime());
            assertNull(unmeasuredAsset.getOldestModifiedTime());
        }
        finally
        {
            try (Stream<Path> paths = Files.walk(folder))
            {
                paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
            }
        }
    }


    /**
     * Create an empty file with a specific modification time.
     *
     * @param folder folder for the file
     * @param fileName name of the file
     * @param modificationTime time in milliseconds
     * @return file
     * @throws Exception not expected
     */
    private File createFile(Path   folder,
                            String fileName,
                            long   modificationTime) throws Exception
    {
        Path file = Files.createFile(folder.resolve(fileName));

        Files.setLastModifiedTime(file, FileTime.fromMillis(modificationTime));

        return file.toFile();
    }
}
