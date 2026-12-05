/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.fileclassifier;

import org.odpi.openmetadata.frameworks.openmetadata.properties.ContentRelevanceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.ContentRelevanceClass;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.ContentRelevanceRule;
import org.testng.annotations.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * Tests the rules that work out the part that a file plays in the content that it belongs to.
 */
public class ContentRelevanceClassifierTest
{
    /*
     * The root includes a directory called "build" to show that directories above the root are not tested.
     */
    private final File root = new File("/data/build/study");

    private final ContentRelevanceClassifier starterClassifier = new ContentRelevanceClassifier(ContentRelevanceRule.getRuleDefinitions());


    /**
     * Default constructor
     */
    public ContentRelevanceClassifierTest()
    {
    }


    private String relevanceClass(ContentRelevanceClassifier classifier, String relativePath)
    {
        ContentRelevanceProperties properties = classifier.classifyFile(new File(root, relativePath), root);

        return (properties == null) ? null : properties.getRelevanceClass();
    }


    @Test public void testStarterRules()
    {
        assertTrue(starterClassifier.hasRules());
        assertTrue(starterClassifier.getInvalidRules().isEmpty());

        assertEquals(relevanceClass(starterClassifier, "dp=004/debug_scratch.tmp"), ContentRelevanceClass.SCRATCH.getName());
        assertEquals(relevanceClass(starterClassifier, "dp=004/DEBUG.TMP"), ContentRelevanceClass.SCRATCH.getName());
        assertEquals(relevanceClass(starterClassifier, "scratch/dp=004/results.csv"), ContentRelevanceClass.SCRATCH.getName());
        assertEquals(relevanceClass(starterClassifier, "copy_of_dp003/kpis.json"), ContentRelevanceClass.ARCHIVE.getName());
        assertEquals(relevanceClass(starterClassifier, "dp=004/results.csv.bak"), ContentRelevanceClass.ARCHIVE.getName());
        assertEquals(relevanceClass(starterClassifier, "dp=004/solver.chk"), ContentRelevanceClass.INTERMEDIATE.getName());
        assertEquals(relevanceClass(starterClassifier, "dp=004/solver.log"), ContentRelevanceClass.GENERATED.getName());
        assertEquals(relevanceClass(starterClassifier, "dp=004/audit-2026.log"), ContentRelevanceClass.AUDIT.getName());
        assertEquals(relevanceClass(starterClassifier, "dp=004/plots/pressure.png"), ContentRelevanceClass.DERIVED.getName());
        assertEquals(relevanceClass(starterClassifier, "README.md"), ContentRelevanceClass.SUPPORTING.getName());

        /*
         * Nothing in the starter set assigns primary, and the "build" directory above the root is not tested.
         */
        assertNull(relevanceClass(starterClassifier, "dp=004/kpis.json"));
        assertNull(relevanceClass(starterClassifier, "results.csv"));
    }


    @Test public void testBasisAndConfidence()
    {
        ContentRelevanceProperties properties = starterClassifier.classifyFile(new File(root, "a/b.tmp"), root);

        assertNotNull(properties);
        assertEquals(properties.getBasis(), "contentRelevanceRule: " + ContentRelevanceRule.SCRATCH_FILES.getRuleName());
        assertEquals(properties.getConfidence(), Integer.valueOf(90));
    }


    @Test public void testFileOutsideRootOnlyTestsItsOwnDirectory()
    {
        ContentRelevanceProperties properties = starterClassifier.classifyFile(new File("/elsewhere/tmp/deep/results.csv"), root);

        assertNull(properties);

        properties = starterClassifier.classifyFile(new File("/elsewhere/deep/tmp/results.csv"), root);

        assertNotNull(properties);
        assertEquals(properties.getRelevanceClass(), ContentRelevanceClass.SCRATCH.getName());
    }


    @Test public void testAdditionalRulesInNameOrder()
    {
        List<String> invalidRules = new ArrayList<>();

        List<ContentRelevanceRuleDefinition> rules = new ArrayList<>(ContentRelevanceRule.getRuleDefinitions());

        rules.addAll(ContentRelevanceRuleDefinition.fromText("01-results: relevanceClass=primary; fileNames=kpis.json,results.*; confidence=95 | " +
                                                             "99-rest: relevanceClass=unknown; fileNames=*\n" +
                                                             ContentRelevanceRule.SCRATCH_FILES.getRuleName() + ": relevanceClass=scratch; fileNames=*.junk",
                                                             invalidRules));

        ContentRelevanceClassifier classifier = new ContentRelevanceClassifier(rules);

        assertTrue(invalidRules.isEmpty());

        assertEquals(relevanceClass(classifier, "dp=004/kpis.json"), "primary");
        assertEquals(relevanceClass(classifier, "dp=004/results.csv"), "primary");

        /*
         * 01-results comes before the backup rule in name order.
         */
        assertEquals(relevanceClass(classifier, "backup/results.csv"), "primary");
        assertEquals(relevanceClass(classifier, "dp=004/mesh.vtk"), "unknown");

        /*
         * The rule with the same name as a starter rule replaces it.
         */
        assertEquals(relevanceClass(classifier, "dp=004/a.junk"), "scratch");
        assertEquals(relevanceClass(classifier, "dp=004/a.tmp"), "unknown");
    }


    @Test public void testInvalidRules()
    {
        List<String> invalidRules = new ArrayList<>();

        List<ContentRelevanceRuleDefinition> rules = ContentRelevanceRuleDefinition.fromText("no-class: fileNames=*.x | " +
                                                                                             "no-names: relevanceClass=scratch | " +
                                                                                             "bad-confidence: relevanceClass=scratch; fileNames=*.x; confidence=high | " +
                                                                                             "too-confident: relevanceClass=scratch; fileNames=*.x; confidence=101 | " +
                                                                                             "no colon here | " +
                                                                                             "good: relevanceClass=scratch; directoryNames=w?rk",
                                                                                             invalidRules);

        assertEquals(invalidRules.size(), 5);
        assertEquals(rules.size(), 1);
        assertEquals(rules.get(0).getConfidence(), ContentRelevanceRuleDefinition.DEFAULT_CONFIDENCE);
        assertTrue(rules.get(0).matches(new File(root, "work/a.dat"), root));
        assertTrue(rules.get(0).matches(new File(root, "x/WERK/y/a.dat"), root));
        assertFalse(rules.get(0).matches(new File(root, "works/a.dat"), root));
    }
}
