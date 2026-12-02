/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.fileclassifier;

import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompoundAssetRule;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.fail;

/**
 * Tests that the compound asset rules recognize the directories and groups of files that are single data sets.
 */
public class CompoundAssetDetectorTest
{
    private Path root;


    /**
     * Create a directory to work in.
     *
     * @throws IOException unable to create it
     */
    @BeforeMethod
    public void setUp() throws IOException
    {
        root = Files.createTempDirectory("compound-asset-test");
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
     * Create a file, and the directories above it.
     *
     * @param relativePath path of the file beneath the working directory
     * @param content content of the file
     * @return the file
     * @throws IOException unable to create it
     */
    private File file(String relativePath,
                      String content) throws IOException
    {
        Path path = root.resolve(relativePath);

        Files.createDirectories(path.getParent());
        Files.writeString(path, content, StandardCharsets.UTF_8);

        return path.toFile();
    }


    /**
     * Return a detector that uses the starter rules.
     *
     * @return detector
     */
    private CompoundAssetDetector starterDetector()
    {
        return new CompoundAssetDetector(CompoundAssetRule.getRuleDefinitions());
    }


    /**
     * An OpenFOAM case needs its constant and system directories and a time directory.
     *
     * @throws IOException unable to create the files
     */
    @Test
    public void testOpenFOAMCase() throws IOException
    {
        file("case1/constant/polyMesh/points", "1234567890");
        file("case1/system/controlDict", "12345");
        file("case1/0/U", "123");
        file("case1/0.5/U", "1234");

        /*
         * No time directory.
         */
        file("case2/constant/polyMesh/points", "1");
        file("case2/system/controlDict", "1");

        CompoundAsset compoundAsset = starterDetector().matchDirectory(root.resolve("case1").toFile());

        assertNotNull(compoundAsset);
        assertEquals(compoundAsset.getRule().getName(), CompoundAssetRule.OPENFOAM_CASE.getRuleName());
        assertTrue(compoundAsset.isDirectory());
        assertNull(compoundAsset.getMemberFiles());
        assertTrue(compoundAsset.getEvidence().contains("has directory constant"), compoundAsset.getEvidence());
        assertTrue(compoundAsset.getEvidence().contains("has directory system"), compoundAsset.getEvidence());
        assertEquals(compoundAsset.getFileCount(), 4L);
        assertEquals(compoundAsset.getDirectoryCount(), 5L);
        assertEquals(compoundAsset.getTotalSize(), 22L);
        assertNotNull(compoundAsset.getLastModifiedTime());
        assertEquals(compoundAsset.getFileExtensionCounts().get(""), Integer.valueOf(4));

        assertNull(starterDetector().matchDirectory(root.resolve("case2").toFile()));
    }


    /**
     * A Zarr store is recognized from its metadata files or from the name of its directory.
     *
     * @throws IOException unable to create the files
     */
    @Test
    public void testZarrStores() throws IOException
    {
        file("v2/.zgroup", "{}");
        file("v2/temperature/.zarray", "{}");
        file("v2/temperature/0.0", "chunk");
        file("v3/zarr.json", "{}");
        file("v3/c/0/0", "chunk");
        file("named.zarr/0", "chunk");
        file("ordinary/data.csv", "a,b");

        CompoundAssetDetector detector = starterDetector();

        assertEquals(detector.matchDirectory(root.resolve("v2").toFile()).getRule().getName(), CompoundAssetRule.ZARR_V2_STORE.getRuleName());
        assertEquals(detector.matchDirectory(root.resolve("v3").toFile()).getRule().getName(), CompoundAssetRule.ZARR_V3_STORE.getRuleName());
        assertEquals(detector.matchDirectory(root.resolve("named.zarr").toFile()).getRule().getName(), CompoundAssetRule.ZARR_DIRECTORY.getRuleName());
        assertNull(detector.matchDirectory(root.resolve("ordinary").toFile()));

        assertEquals(detector.matchDirectory(root.resolve("v2").toFile()).getFileExtensionCounts().get("0"), Integer.valueOf(1));
    }


    /**
     * The manifest and directory signature rules.
     *
     * @throws IOException unable to create the files
     */
    @Test
    public void testManifestsAndSignatures() throws IOException
    {
        file("crate/ro-crate-metadata.json", "{}");
        file("crate/data/results.csv", "a,b");
        file("package/datapackage.json", "{}");
        file("table/_delta_log/00000.json", "{}");
        file("table/part-0000.parquet", "data");

        CompoundAssetDetector detector = starterDetector();

        assertEquals(detector.matchDirectory(root.resolve("crate").toFile()).getRule().getName(), CompoundAssetRule.RO_CRATE.getRuleName());
        assertEquals(detector.matchDirectory(root.resolve("package").toFile()).getRule().getName(), CompoundAssetRule.FRICTIONLESS_DATA_PACKAGE.getRuleName());
        assertEquals(detector.matchDirectory(root.resolve("table").toFile()).getRule().getName(), CompoundAssetRule.DELTA_LAKE_TABLE.getRuleName());
    }


    /**
     * An XDMF file and the HDF5 file of the same name are one data set.  An XDMF file on its own is not.
     *
     * @throws IOException unable to create the files
     */
    @Test
    public void testSiblingPairing() throws IOException
    {
        File xdmf = file("results/flow.xdmf", "<Xdmf/>");
        File h5   = file("results/flow.h5", "0123456789");

        file("results/alone.xdmf", "<Xdmf/>");
        file("results/other.h5", "0");

        CompoundAssetDetector detector       = starterDetector();
        List<CompoundAsset>   compoundAssets = detector.matchSiblingFiles(root.resolve("results").toFile());

        assertEquals(compoundAssets.size(), 1);

        CompoundAsset compoundAsset = compoundAssets.get(0);

        assertEquals(compoundAsset.getRule().getName(), CompoundAssetRule.XDMF_HDF5_PAIR.getRuleName());
        assertFalse(compoundAsset.isDirectory());
        assertEquals(compoundAsset.getLocation(), xdmf);
        assertEquals(compoundAsset.getMemberFiles(), List.of(xdmf, h5));
        assertEquals(compoundAsset.getFileCount(), 2L);
        assertEquals(compoundAsset.getDirectoryCount(), 0L);
        assertEquals(compoundAsset.getTotalSize(), 17L);
        assertTrue(compoundAsset.getEvidence().contains("flow.h5"), compoundAsset.getEvidence());

        /*
         * The directory that holds the pair is not itself a compound asset.
         */
        assertNull(detector.matchDirectory(root.resolve("results").toFile()));
    }


    /**
     * A file is traced to the outermost compound asset that holds it.
     *
     * @throws IOException unable to create the files
     */
    @Test
    public void testFindCompoundAsset() throws IOException
    {
        file("campaign/case1/constant/polyMesh/points", "1");
        file("campaign/case1/system/controlDict", "1");
        file("campaign/case1/0/U", "1");

        /*
         * A Zarr store inside the OpenFOAM case: the case is the compound asset.
         */
        File chunk  = file("campaign/case1/postProcessing/fields.zarr/0.0", "1");
        File report = file("campaign/report.txt", "1");
        File h5     = file("campaign/flow.h5", "1");

        file("campaign/flow.xdmf", "1");

        CompoundAssetDetector detector = starterDetector();

        CompoundAsset compoundAsset = detector.findCompoundAsset(root.toFile(), chunk);

        assertNotNull(compoundAsset);
        assertEquals(compoundAsset.getRule().getName(), CompoundAssetRule.OPENFOAM_CASE.getRuleName());
        assertEquals(compoundAsset.getLocation(), root.resolve("campaign/case1").toFile());

        assertNull(detector.findCompoundAsset(root.toFile(), report));

        compoundAsset = detector.findCompoundAsset(root.toFile(), h5);

        assertNotNull(compoundAsset);
        assertEquals(compoundAsset.getRule().getName(), CompoundAssetRule.XDMF_HDF5_PAIR.getRuleName());

        /*
         * The directory at the top of the tree is never treated as a compound asset, and a file outside
         * the tree is not part of one.
         */
        assertNull(detector.findCompoundAsset(root.resolve("campaign/case1").toFile(), root.resolve("campaign/case1/0/U").toFile()));
        assertNull(detector.findCompoundAsset(root.resolve("campaign/case1").toFile(), report));
    }


    /**
     * Rules written as text are added to the rules supplied, and replace a rule of the same name.
     *
     * @throws IOException unable to create the files
     */
    @Test
    public void testRulesFromText() throws IOException
    {
        file("mesh1/mesh/nodes.dat", "1");
        file("mesh1/results/out.dat", "1");
        file("store.zarr/0", "1");

        List<CompoundAssetRuleDefinition> rules = CompoundAssetRule.getRuleDefinitions();

        rules.addAll(CompoundAssetRuleDefinition.fromText("""
                # the simulation team's cases
                mesh-case: ruleType=directorySignature; requiredDirectories=mesh,results; deployedImplementationType=Mesh Case
                zarr-directory: ruleType=suffix; directoryNamePattern=*.zarr2"""));

        CompoundAssetDetector detector = new CompoundAssetDetector(rules);

        assertEquals(detector.getRuleNames().size(), CompoundAssetRule.values().length + 1);
        assertTrue(detector.hasRules());

        CompoundAsset compoundAsset = detector.matchDirectory(root.resolve("mesh1").toFile());

        assertNotNull(compoundAsset);
        assertEquals(compoundAsset.getRule().getName(), "mesh-case");
        assertEquals(compoundAsset.getRule().getDeployedImplementationType(), "Mesh Case");

        /*
         * The replacement for the zarr-directory rule no longer matches *.zarr.
         */
        assertNull(detector.matchDirectory(root.resolve("store.zarr").toFile()));

        assertEquals(CompoundAssetRuleDefinition.fromText("a: ruleType=marker; anyOfFiles=x | b: ruleType=marker; requiredFiles=y").size(), 2);
        assertTrue(CompoundAssetRuleDefinition.fromText(null).isEmpty());
        assertFalse(new CompoundAssetDetector((List<CompoundAssetRuleDefinition>) null).hasRules());
        assertFalse(detector.getRuleSignature().equals(starterDetector().getRuleSignature()));
        assertEquals(starterDetector().getRuleSignature(), starterDetector().getRuleSignature());
    }


    /**
     * A rule that could never be used is refused.
     */
    @Test
    public void testInvalidRules()
    {
        for (String invalidRule : new String[]{"no colon",
                                               "x: ruleType=unknown; requiredFiles=a",
                                               "x: ruleType=marker",
                                               "x: requiredFiles=a",
                                               "x: ruleType=marker; requiredFiles",
                                               "x: ruleType=siblingPairing; primaryExtension=xdmf",
                                               "x: ruleType=suffix; directoryNamePattern=[abc"})
        {
            try
            {
                CompoundAssetRuleDefinition.fromText(invalidRule);
                fail("The rule '" + invalidRule + "' was accepted");
            }
            catch (IllegalArgumentException expected)
            {
                assertNotNull(expected.getMessage());
            }
        }
    }


    /**
     * Every starter rule is valid, and its conditions survive being stored as reference data.
     */
    @Test
    public void testStarterRules()
    {
        for (CompoundAssetRule starterRule : CompoundAssetRule.values())
        {
            CompoundAssetRuleDefinition definition = starterRule.getRuleDefinition();
            CompoundAssetRuleDefinition restored   = new CompoundAssetRuleDefinition(definition.getName(),
                                                                                     definition.getDisplayName(),
                                                                                     definition.getDescription(),
                                                                                     definition.getConditions());

            assertEquals(restored.getConditions(), starterRule.getConditions(), starterRule.getRuleName());
            assertNotNull(restored.getDeployedImplementationType(), starterRule.getRuleName());
        }
    }
}
