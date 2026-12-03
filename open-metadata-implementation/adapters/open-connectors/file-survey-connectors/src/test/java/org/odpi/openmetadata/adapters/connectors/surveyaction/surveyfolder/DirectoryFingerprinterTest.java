/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * Tests that the change fingerprint of a directory changes when, and only when, something beneath it does.
 */
public class DirectoryFingerprinterTest
{
    private Path root;


    /**
     * Create a directory tree to work in.
     *
     * @throws IOException unable to create it
     */
    @BeforeMethod
    public void setUp() throws IOException
    {
        root = Files.createTempDirectory("fingerprint-test");

        file("v0/run1/results.csv", "a,b,c");
        file("v0/run1/log.txt", "started");
        file("v0/run2/results.csv", "d,e,f");
        file("v1/run1/results.csv", "g,h,i");
        file("readme.md", "campaign");
    }


    /**
     * Remove the working directory.
     *
     * @throws IOException unable to remove it
     */
    @AfterMethod
    public void tearDown() throws IOException
    {
        try (Stream<Path> paths = Files.walk(root))
        {
            paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
        }
    }


    /**
     * Create or replace a file.
     *
     * @param relativePath path beneath the working directory
     * @param content content
     * @return the file
     * @throws IOException unable to write it
     */
    private File file(String relativePath,
                      String content) throws IOException
    {
        Path path = root.resolve(relativePath);

        Files.createDirectories(path.getParent());
        Files.writeString(path, content, StandardCharsets.UTF_8);

        /*
         * A fixed time, so that the tests do not depend on how precisely the file system records it.
         */
        assertTrue(path.toFile().setLastModified(1700000000000L));

        return path.toFile();
    }


    /**
     * Two calculations over an unchanged tree give the same fingerprints, to the depth requested.
     */
    @Test
    public void testStableFingerprints()
    {
        DirectoryFingerprinter first  = new DirectoryFingerprinter(root.toFile(), 1);
        DirectoryFingerprinter second = new DirectoryFingerprinter(root.toFile(), 1);

        assertEquals(first.getFingerprintCount(), 3);
        assertNotNull(first.getFingerprint(""));
        assertEquals(first.getFingerprint("").length(), 64);
        assertEquals(first.getFingerprint(null), first.getFingerprint(""));
        assertNotNull(first.getFingerprint("v0"));
        assertNotNull(first.getFingerprint("v1"));
        assertNull(first.getFingerprint("v0/run1"));

        assertEquals(second.getFingerprint(""), first.getFingerprint(""));
        assertEquals(second.getFingerprint("v0"), first.getFingerprint("v0"));
        assertEquals(second.getFingerprint("v1"), first.getFingerprint("v1"));
        assertNotEquals(first.getFingerprint("v0"), first.getFingerprint("v1"));

        assertEquals(new DirectoryFingerprinter(root.toFile(), 2).getFingerprintCount(), 6);
        assertEquals(new DirectoryFingerprinter(root.toFile(), 0).getFingerprintCount(), 1);
        assertEquals(new DirectoryFingerprinter(root.toFile(), 0).getFingerprint(""), first.getFingerprint(""));
    }


    /**
     * A change deep in one part of the tree changes the fingerprints above it and no others.
     *
     * @throws IOException unable to change the files
     */
    @Test
    public void testChangeIsLocalized() throws IOException
    {
        DirectoryFingerprinter before = new DirectoryFingerprinter(root.toFile(), 2);

        /*
         * A new file.
         */
        file("v1/run1/extra.csv", "x");

        DirectoryFingerprinter after = new DirectoryFingerprinter(root.toFile(), 2);

        assertNotEquals(after.getFingerprint(""), before.getFingerprint(""));
        assertNotEquals(after.getFingerprint("v1"), before.getFingerprint("v1"));
        assertNotEquals(after.getFingerprint("v1/run1"), before.getFingerprint("v1/run1"));
        assertEquals(after.getFingerprint("v0"), before.getFingerprint("v0"));
        assertEquals(after.getFingerprint("v0/run1"), before.getFingerprint("v0/run1"));
        assertEquals(after.getFingerprint("v0/run2"), before.getFingerprint("v0/run2"));
    }


    /**
     * A file that is resized, rewritten, renamed or removed changes the fingerprint.
     *
     * @throws IOException unable to change the files
     */
    @Test
    public void testKindsOfChange() throws IOException
    {
        String original = new DirectoryFingerprinter(root.toFile(), 0).getFingerprint("");

        file("v0/run1/log.txt", "started and finished");
        String resized = new DirectoryFingerprinter(root.toFile(), 0).getFingerprint("");
        assertNotEquals(resized, original);

        file("v0/run1/log.txt", "started");
        assertEquals(new DirectoryFingerprinter(root.toFile(), 0).getFingerprint(""), original);

        assertTrue(root.resolve("v0/run1/log.txt").toFile().setLastModified(1700000005000L));
        assertNotEquals(new DirectoryFingerprinter(root.toFile(), 0).getFingerprint(""), original);
        assertTrue(root.resolve("v0/run1/log.txt").toFile().setLastModified(1700000000000L));

        Files.move(root.resolve("v0/run1/log.txt"), root.resolve("v0/run1/log2.txt"));
        assertNotEquals(new DirectoryFingerprinter(root.toFile(), 0).getFingerprint(""), original);
        Files.move(root.resolve("v0/run1/log2.txt"), root.resolve("v0/run1/log.txt"));
        assertEquals(new DirectoryFingerprinter(root.toFile(), 0).getFingerprint(""), original);

        Files.delete(root.resolve("v0/run2/results.csv"));
        assertNotEquals(new DirectoryFingerprinter(root.toFile(), 0).getFingerprint(""), original);

        /*
         * An empty directory is a change too.
         */
        file("v0/run2/results.csv", "d,e,f");
        assertEquals(new DirectoryFingerprinter(root.toFile(), 0).getFingerprint(""), original);
        Files.createDirectory(root.resolve("v2"));
        assertNotEquals(new DirectoryFingerprinter(root.toFile(), 0).getFingerprint(""), original);
    }


    /**
     * The profile that is stored with a fingerprint survives being written as JSON, including the counts of
     * files that have no value for a property.
     *
     * @throws IOException unable to write or read the JSON
     */
    @Test
    public void testProfileCacheRoundTrip() throws IOException
    {
        Map<String, Integer> counts = new HashMap<>();

        counts.put("csv", 3);
        counts.put(null, 2);

        FolderProfileCache cache = new FolderProfileCache();

        cache.options              = "rules";
        cache.relativePath         = "v0";
        cache.fileCount            = 5L;
        cache.totalSize            = 1234D;
        cache.lastFileCreationTime = 1700000000000L;
        cache.fileTypeCounts       = FolderProfileCache.toCachedCounts(counts);
        cache.missingReferenceData.add("a,b,c");

        FolderProfileCache.CompoundAssetSummary summary = new FolderProfileCache.CompoundAssetSummary();

        summary.relativePath = "v0/case1";
        summary.ruleName     = "openfoam-case";
        summary.fileCount    = 40L;

        cache.compoundAssets.add(summary);

        ObjectMapper objectMapper = new ObjectMapper();
        String       json         = objectMapper.writeValueAsString(cache);

        assertEquals(objectMapper.writeValueAsString(cache), json);

        FolderProfileCache restored = objectMapper.readValue(json, FolderProfileCache.class);

        assertEquals(restored.options, "rules");
        assertEquals(restored.relativePath, "v0");
        assertEquals(restored.fileCount, 5L);
        assertEquals(restored.totalSize, 1234D);
        assertEquals(restored.lastFileCreationTime, Long.valueOf(1700000000000L));
        assertNull(restored.lastFileModificationTime);
        assertEquals(restored.missingReferenceData.size(), 1);
        assertEquals(restored.compoundAssets.size(), 1);
        assertEquals(restored.compoundAssets.get(0).ruleName, "openfoam-case");
        assertEquals(restored.compoundAssets.get(0).fileCount, 40L);

        Map<String, Integer> restoredCounts = new HashMap<>();

        FolderProfileCache.fromCachedCounts(restored.fileTypeCounts, restoredCounts);

        assertEquals(restoredCounts, counts);
        assertEquals(objectMapper.writeValueAsString(restored), json);
    }
}
