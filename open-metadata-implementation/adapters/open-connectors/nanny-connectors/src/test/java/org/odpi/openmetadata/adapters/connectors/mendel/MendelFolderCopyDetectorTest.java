/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.mendel;

import org.odpi.openmetadata.frameworks.openmetadata.enums.ContentMatch;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;


/**
 * Checks how the content of two folders is compared, which pairs of folders are compared at all, and which
 * of a pair is taken to be the original.
 */
public class MendelFolderCopyDetectorTest
{
    private static final int threshold = 50;


    private MendelFolderCopyDetector.Folder folder(String pathName, String fingerprint, String... members)
    {
        MendelFolderCopyDetector.Folder folder = new MendelFolderCopyDetector.Folder("guid:" + pathName, pathName, fingerprint, null);

        for (int i = 0; i < members.length; i = i + 2)
        {
            folder.members.put(members[i], members[i + 1]);
        }

        return folder;
    }


    @Test
    public void testIdentical()
    {
        MendelFolderCopyDetector.Comparison comparison =
                MendelFolderCopyDetector.compare(folder("/data/dp003", "F1", "a", "1", "b", "2"),
                                                 folder("/data/copy_of_dp003", "F1", "a", "1", "b", "2"),
                                                 threshold);

        assertNotNull(comparison);
        assertEquals(comparison.contentMatch(), ContentMatch.IDENTICAL);
        assertEquals(comparison.matched(), 2);
        assertEquals(comparison.differing(), 0);
        assertEquals(comparison.onlyInFirst(), 0);
        assertEquals(comparison.onlyInSecond(), 0);
    }


    @Test
    public void testIdenticalFingerprintsNeedNoCataloguedFiles()
    {
        MendelFolderCopyDetector.Comparison comparison =
                MendelFolderCopyDetector.compare(folder("/data/dp003", "F1"), folder("/data/copy_of_dp003", "F1"), threshold);

        assertNotNull(comparison);
        assertEquals(comparison.contentMatch(), ContentMatch.IDENTICAL);
        assertEquals(comparison.matched(), 0);
    }


    @Test
    public void testSubset()
    {
        MendelFolderCopyDetector.Comparison comparison =
                MendelFolderCopyDetector.compare(folder("/data/partial", "F1", "a", "1", "b", "2"),
                                                 folder("/data/full", "F2", "a", "1", "b", "2", "c", "3"),
                                                 threshold);

        assertNotNull(comparison);
        assertEquals(comparison.contentMatch(), ContentMatch.SUBSET);
        assertEquals(comparison.matched(), 2);
        assertEquals(comparison.onlyInFirst(), 0);
        assertEquals(comparison.onlyInSecond(), 1);

        comparison = MendelFolderCopyDetector.compare(folder("/data/full", "F2", "a", "1", "b", "2", "c", "3"),
                                                      folder("/data/partial", "F1", "a", "1", "b", "2"),
                                                      threshold);

        assertNotNull(comparison);
        assertEquals(comparison.contentMatch(), ContentMatch.SUBSET);
        assertEquals(comparison.onlyInFirst(), 1);
        assertEquals(comparison.onlyInSecond(), 0);
    }


    @Test
    public void testDiverged()
    {
        MendelFolderCopyDetector.Comparison comparison =
                MendelFolderCopyDetector.compare(folder("/data/dp003", "F1", "a", "1", "b", "2", "c", "3", "d", "4"),
                                                 folder("/data/copy_of_dp003", "F2", "a", "1", "b", "2", "c", "changed", "e", "5"),
                                                 threshold);

        assertNotNull(comparison);
        assertEquals(comparison.contentMatch(), ContentMatch.DIVERGED);
        assertEquals(comparison.matched(), 2);
        assertEquals(comparison.differing(), 1);
        assertEquals(comparison.onlyInFirst(), 1);
        assertEquals(comparison.onlyInSecond(), 1);
    }


    @Test
    public void testDifferencesInFilesThatAreNotCatalogued()
    {
        MendelFolderCopyDetector.Comparison comparison =
                MendelFolderCopyDetector.compare(folder("/data/dp003", "F1", "a", "1", "b", "2"),
                                                 folder("/data/copy_of_dp003", "F2", "a", "1", "b", "2"),
                                                 threshold);

        assertNotNull(comparison);
        assertEquals(comparison.contentMatch(), ContentMatch.DIVERGED, "the fingerprints differ, so something that is not catalogued differs");
    }


    @Test
    public void testNotCopies()
    {
        /*
         * One shared file is not enough.
         */
        assertNull(MendelFolderCopyDetector.compare(folder("/data/one", "F1", "LICENSE", "1", "b", "2"),
                                                    folder("/data/two", "F2", "LICENSE", "1", "c", "3"),
                                                    threshold));
        assertNull(MendelFolderCopyDetector.compare(folder("/data/one", "F1", "LICENSE", "1"),
                                                    folder("/data/two", "F2", "LICENSE", "1", "c", "3"),
                                                    threshold));

        /*
         * Two shared files out of ten is beneath the threshold.
         */
        MendelFolderCopyDetector.Folder one = folder("/data/one", "F1");
        MendelFolderCopyDetector.Folder two = folder("/data/two", "F2");

        for (int i = 0; i < 10; i++)
        {
            one.members.put("file" + i, (i < 2) ? "same" + i : "one" + i);
            two.members.put("file" + i, (i < 2) ? "same" + i : "two" + i);
        }

        assertNull(MendelFolderCopyDetector.compare(one, two, threshold));
        assertNotNull(MendelFolderCopyDetector.compare(one, two, 20));

        /*
         * No evidence at all.
         */
        assertNull(MendelFolderCopyDetector.compare(folder("/data/one", "F1"), folder("/data/two", "F2"), threshold));
    }


    @Test
    public void testMembersAndLikelySource()
    {
        MendelFolderCopyDetector.Folder original = folder("/data/dp003", "F1");
        MendelFolderCopyDetector.Folder copy     = folder("/data/backups/copy_of_dp003", "F1");
        MendelFolderCopyDetector.Folder results  = folder("/data/dp003/results", "F3");

        Map<String, List<MendelFolderCopyDetector.Folder>> folders = new HashMap<>();

        for (MendelFolderCopyDetector.Folder folder : List.of(original, copy, results))
        {
            folders.computeIfAbsent(folder.pathName, key -> new ArrayList<>()).add(folder);
        }

        MendelFolderCopyDetector.addMember(folders, "/data/dp003/input.deck", "1", new Date(2000L));
        MendelFolderCopyDetector.addMember(folders, "/data/dp003/results/kpis.json", "2", new Date(1000L));
        MendelFolderCopyDetector.addMember(folders, "/data/backups/copy_of_dp003/input.deck", "1", new Date(9000L));
        MendelFolderCopyDetector.addMember(folders, "/data/backups/copy_of_dp003/results/kpis.json", "2", new Date(8000L));

        assertEquals(original.members, Map.of("input.deck", "1", "results/kpis.json", "2"));
        assertEquals(results.members, Map.of("kpis.json", "2"));
        assertEquals(copy.members, original.members);
        assertEquals(original.contentTime, new Date(1000L));
        assertEquals(copy.contentTime, new Date(8000L));

        assertSame(MendelFolderCopyDetector.getLikelySource(original, copy), original);
        assertSame(MendelFolderCopyDetector.getLikelySource(copy, original), original);
        assertNull(MendelFolderCopyDetector.getLikelySource(original, folder("/data/unknown", "F1")));
    }


    @Test
    public void testNestedAndCoveredPairs()
    {
        assertTrue(MendelFolderCopyDetector.isSameOrNested("/data/dp003", "/data/dp003/results"));
        assertTrue(MendelFolderCopyDetector.isSameOrNested("/data/dp003/results", "/data/dp003"));
        assertTrue(MendelFolderCopyDetector.isSameOrNested("/data/dp003", "/data/dp003"));
        assertFalse(MendelFolderCopyDetector.isSameOrNested("/data/dp003", "/data/dp0031"));

        Set<String> linked = new HashSet<>();

        linked.add(MendelFolderCopyDetector.getPairKey("/data/backups/copy_of_dp003", "/data/dp003"));

        assertTrue(MendelFolderCopyDetector.isCovered("/data/dp003/results", "/data/backups/copy_of_dp003/results", linked));
        assertTrue(MendelFolderCopyDetector.isCovered("/data/backups/copy_of_dp003/results/plots", "/data/dp003/results/plots", linked));
        assertFalse(MendelFolderCopyDetector.isCovered("/data/dp003/results", "/data/backups/copy_of_dp003/mesh", linked));
        assertFalse(MendelFolderCopyDetector.isCovered("/data/dp003", "/data/backups/copy_of_dp003", linked), "the pair itself is not beneath a linked pair");
        assertFalse(MendelFolderCopyDetector.isCovered("/data/dp004/results", "/data/backups/copy_of_dp003/results", linked));
    }


    @Test
    public void testCandidates()
    {
        MendelFolderCopyDetector.Folder original        = folder("/data/dp003", "F1", "a", "1", "results/k", "2");
        MendelFolderCopyDetector.Folder originalResults = folder("/data/dp003/results", "F3", "k", "2");
        MendelFolderCopyDetector.Folder copy            = folder("/data/copy_of_dp003", "F1", "a", "1", "results/k", "2");
        MendelFolderCopyDetector.Folder copyResults     = folder("/data/copy_of_dp003/results", "F3", "k", "2");
        MendelFolderCopyDetector.Folder edited          = folder("/data/edited", "F4", "a", "1", "results/k", "changed");
        MendelFolderCopyDetector.Folder unrelated       = folder("/data/other", "F5", "z", "9");

        original.contentTime = new Date(1000L);
        copy.contentTime     = new Date(5000L);

        List<MendelFolderCopyDetector.Folder[]> candidates =
                MendelFolderCopyDetector.getCandidates(List.of(copyResults, unrelated, edited, copy, originalResults, original));

        Set<String> pairs = new HashSet<>();

        for (MendelFolderCopyDetector.Folder[] candidate : candidates)
        {
            pairs.add(MendelFolderCopyDetector.getPairKey(candidate[0].pathName, candidate[1].pathName));
        }

        assertTrue(pairs.contains(MendelFolderCopyDetector.getPairKey("/data/dp003", "/data/copy_of_dp003")));
        assertTrue(pairs.contains(MendelFolderCopyDetector.getPairKey("/data/dp003/results", "/data/copy_of_dp003/results")));
        assertTrue(pairs.contains(MendelFolderCopyDetector.getPairKey("/data/dp003", "/data/edited")));
        assertFalse(pairs.stream().anyMatch(pair -> pair.contains("/data/other")));

        /*
         * The parents come before the folders beneath them, and the likely original is first in an identical pair.
         */
        assertEquals(candidates.get(0)[0].pathName.split("/").length, 3);
        assertEquals(candidates.get(candidates.size() - 1)[0].pathName.split("/").length, 4);

        for (MendelFolderCopyDetector.Folder[] candidate : candidates)
        {
            if ((candidate[0] == copy) || (candidate[1] == copy))
            {
                if ((candidate[0] == original) || (candidate[1] == original))
                {
                    assertSame(candidate[0], original);
                }
            }
        }
    }


    @Test
    public void testNotes()
    {
        MendelFolderCopyDetector.Folder small = folder("/data/partial", "F1", "a", "1", "b", "2");
        MendelFolderCopyDetector.Folder large = folder("/data/full", "F2", "a", "1", "b", "2", "c", "3");

        String notes = MendelFolderCopyDetector.getNotes(large, small, MendelFolderCopyDetector.compare(large, small, threshold), large);

        assertTrue(notes.contains("each of the 2 catalogued files in /data/partial is at the same place in /data/full"), notes);
        assertTrue(notes.contains("/data/full has 1 more"), notes);
        assertTrue(notes.contains("/data/full is likely to be the original"), notes);
        assertTrue(notes.contains("not validated automatically"), notes);
    }
}
