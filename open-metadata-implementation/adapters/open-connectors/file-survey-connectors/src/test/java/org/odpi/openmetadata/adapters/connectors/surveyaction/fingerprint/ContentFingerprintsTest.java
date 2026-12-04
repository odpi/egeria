/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.fingerprint;

import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;

/**
 * ContentFingerprintsTest checks that the content fingerprint of a directory depends on the relative paths and
 * content of the files beneath it, and on nothing else.
 */
public class ContentFingerprintsTest
{
    private Path workDirectory;


    @BeforeMethod
    public void setUp() throws IOException
    {
        workDirectory = Files.createTempDirectory("content-fingerprints-test");
    }


    @AfterMethod
    public void tearDown() throws IOException
    {
        try (Stream<Path> paths = Files.walk(workDirectory))
        {
            paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
        }
    }


    private void write(String relativePath, String content) throws IOException
    {
        Path file = workDirectory.resolve(relativePath);

        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }


    private void writeDesignPoint(String directory) throws IOException
    {
        write(directory + "/input.deck", "pressure=150");
        write(directory + "/results/kpis.json", "{\"lift\": 1.2}");
        write(directory + "/results/solver.log", "converged");
    }


    @Test
    public void testACopyHasTheSameFingerprint() throws IOException
    {
        writeDesignPoint("dp=003");
        writeDesignPoint("backups/copy_of_dp003");

        ContentFingerprints fingerprints = new ContentFingerprints(workDirectory.toFile());

        assertNotNull(fingerprints.getFingerprint("dp=003"));
        assertEquals(fingerprints.getFingerprint("backups/copy_of_dp003"), fingerprints.getFingerprint("dp=003"));
        assertEquals(fingerprints.getFingerprint("backups/copy_of_dp003/results"), fingerprints.getFingerprint("dp=003/results"));
        assertEquals(fingerprints.getFingerprint("backups/copy_of_dp003/input.deck"), fingerprints.getFingerprint("dp=003/input.deck"));
        assertEquals(fingerprints.getFileCount("dp=003"), 3);
        assertEquals(fingerprints.getFileCount(""), 6);
        assertEquals(fingerprints.getFileFingerprints().size(), 6);

        /*
         * A directory that holds only another directory is not the same as that directory: the paths differ.
         */
        assertNotEquals(fingerprints.getFingerprint("backups"), fingerprints.getFingerprint("backups/copy_of_dp003"));
    }


    @Test
    public void testTheFingerprintDoesNotDependOnWhereTheDirectoryIs() throws IOException
    {
        writeDesignPoint("dp=003");

        String surveyedFromAbove = new ContentFingerprints(workDirectory.toFile()).getFingerprint("dp=003");
        String surveyedDirectly  = new ContentFingerprints(workDirectory.resolve("dp=003").toFile()).getFingerprint("");

        assertEquals(surveyedDirectly, surveyedFromAbove);
    }


    @Test
    public void testContentNamesAndMembershipAllMatter() throws IOException
    {
        writeDesignPoint("original");
        writeDesignPoint("edited");
        writeDesignPoint("renamed");
        writeDesignPoint("extended");
        writeDesignPoint("reduced");

        write("edited/results/kpis.json", "{\"lift\": 1.3}");
        Files.move(workDirectory.resolve("renamed/input.deck"), workDirectory.resolve("renamed/input.dck"));
        write("extended/notes.txt", "");
        Files.delete(workDirectory.resolve("reduced/results/solver.log"));

        ContentFingerprints fingerprints = new ContentFingerprints(workDirectory.toFile());

        for (String changed : new String[]{"edited", "renamed", "extended", "reduced"})
        {
            assertNotEquals(fingerprints.getFingerprint(changed), fingerprints.getFingerprint("original"), changed);
        }

        /*
         * The part that was not touched still matches.
         */
        assertEquals(fingerprints.getFingerprint("renamed/results"), fingerprints.getFingerprint("original/results"));
        assertNotEquals(fingerprints.getFingerprint("edited/results"), fingerprints.getFingerprint("original/results"));
    }


    @Test
    public void testEmptyDirectoriesHaveNoFingerprint() throws IOException
    {
        Files.createDirectories(workDirectory.resolve("empty/inside"));

        ContentFingerprints fingerprints = new ContentFingerprints(workDirectory.toFile());

        assertNull(fingerprints.getFingerprint(""));
        assertNull(fingerprints.getFingerprint("empty"));
        assertEquals(fingerprints.getFileCount("empty"), 0);
    }


    @Test
    public void testADirectoryWithAnUnreadableFileHasNoFingerprint()
    {
        ContentFingerprints fingerprints = new ContentFingerprints(Map.of("a/one.txt", "1111",
                                                                          "a/b/two.txt", "2222",
                                                                          "c/three.txt", "3333"),
                                                                   Set.of("a/b/locked.bin"));

        assertNull(fingerprints.getFingerprint(""), "the content of the root is not completely known");
        assertNull(fingerprints.getFingerprint("a"));
        assertNull(fingerprints.getFingerprint("a/b"));
        assertNotNull(fingerprints.getFingerprint("c"));
        assertEquals(fingerprints.getFingerprint("a/one.txt"), "1111");
    }
}
