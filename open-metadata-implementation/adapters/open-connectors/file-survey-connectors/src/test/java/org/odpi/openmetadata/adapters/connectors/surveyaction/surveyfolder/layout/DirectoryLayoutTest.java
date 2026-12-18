/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout;

import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.FolderLayoutValidator;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.LayoutValidation;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.PathViolation;
import org.odpi.openmetadata.frameworks.openmetadata.folderlayout.PathViolationType;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertThrows;
import static org.testng.Assert.assertTrue;

/**
 * Checks that a directory tree is validated against its layout, and that a layout is proposed for a tree that
 * has none.  The two directory trees are the acceptance cases for directory layouts: a campaign of design
 * points with four known violations, and a vendor archive where 9 of 12 runs have the same structure.
 */
public class DirectoryLayoutTest
{
    public static final String CAMPAIGN_TEMPLATE = """
            # Simulation campaign
            campaign={id}/ [multiple]
            campaign={id}/dp={n}_pressure={p}/ [multiple]
            campaign={id}/dp={n}_pressure={p}/deck.inp [role=input deck]
            campaign={id}/dp={n}_pressure={p}/solver.log [role=solver log]
            campaign={id}/dp={n}_pressure={p}/kpis.json [role=results summary]
            campaign={id}/dp={n}_pressure={p}/restart_{step:\\d+}.bin [optional] [multiple]
            """;

    private Path workingDirectory;


    /**
     * Default constructor
     */
    public DirectoryLayoutTest()
    {
    }


    /**
     * Create the directory for the test trees.
     *
     * @throws IOException unable to create it
     */
    @BeforeClass
    public void setUp() throws IOException
    {
        workingDirectory = Files.createTempDirectory("directory-layout-test");
    }


    /**
     * Remove the test trees.
     *
     * @throws IOException unable to remove them
     */
    @AfterClass(alwaysRun = true)
    public void tearDown() throws IOException
    {
        if (workingDirectory != null)
        {
            try (Stream<Path> paths = Files.walk(workingDirectory))
            {
                paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
            }
        }
    }


    /**
     * Create a file, and the directories above it.
     *
     * @param root root of the tree
     * @param relativePath path of the file
     * @throws IOException unable to create the file
     */
    static void createFile(Path root, String relativePath) throws IOException
    {
        Path file = root.resolve(relativePath);

        Files.createDirectories(file.getParent());
        Files.writeString(file, relativePath);
    }


    /**
     * Create a design point directory with its three standard files.
     *
     * @param root root of the tree
     * @param designPointPath path of the design point directory
     * @throws IOException unable to create the files
     */
    static void createDesignPoint(Path root, String designPointPath) throws IOException
    {
        createFile(root, designPointPath + "/deck.inp");
        createFile(root, designPointPath + "/solver.log");
        createFile(root, designPointPath + "/kpis.json");
    }


    /**
     * Create the campaign with its four violations: dp=004 has no kpis.json, dp_006_pressure152 is badly
     * named, debug_scratch.tmp is a stray file and copy_of_dp003 is a stray directory.
     *
     * @param root directory to create the tree in
     * @throws IOException unable to create the files
     */
    public static void createCampaignTree(Path root) throws IOException
    {
        createDesignPoint(root, "campaign=7/dp=001_pressure=150");
        createDesignPoint(root, "campaign=7/dp=002_pressure=151");
        createDesignPoint(root, "campaign=7/dp=003_pressure=152");
        createFile(root, "campaign=7/dp=003_pressure=152/restart_100.bin");
        createFile(root, "campaign=7/dp=003_pressure=152/restart_200.bin");

        createFile(root, "campaign=7/dp=004_pressure=153/deck.inp");
        createFile(root, "campaign=7/dp=004_pressure=153/solver.log");

        createDesignPoint(root, "campaign=7/dp=005_pressure=154");
        createFile(root, "campaign=7/dp=005_pressure=154/debug_scratch.tmp");

        createDesignPoint(root, "campaign=7/dp_006_pressure152");
        createDesignPoint(root, "campaign=7/copy_of_dp003");

        /*
         * Hidden files are not part of the layout.
         */
        createFile(root, "campaign=7/.DS_Store");
    }


    /**
     * Create a vendor archive of 12 runs: 9 have the same three files, 2 have no report and 1 has an
     * extra directory.
     *
     * @param root directory to create the tree in
     * @throws IOException unable to create the files
     */
    public static void createVendorArchive(Path root) throws IOException
    {
        for (int run = 1; run <= 12; run++)
        {
            String runPath = String.format("run_%03d", run);

            createFile(root, runPath + "/model.dat");
            createFile(root, runPath + "/" + String.format("output_%03d.csv", run));

            if ((run != 4) && (run != 9))
            {
                createFile(root, runPath + "/report.pdf");
            }

            if (run == 11)
            {
                createFile(root, runPath + "/scratch/notes.txt");
            }
        }

        createFile(root, "README.txt");
    }


    /**
     * A name pattern matches literal text and variables.
     */
    @Test
    public void testNamePatterns()
    {
        PathSegment designPoint = new PathSegment(PathSegment.DIRECTORY, "dp={n}_pressure={p}");

        assertTrue(designPoint.isVariable());
        assertTrue(designPoint.isDirectory());
        assertTrue(designPoint.matches("dp=004_pressure=150"));
        assertTrue(designPoint.matches("dp=4_pressure=1.5e3"));
        assertFalse(designPoint.matches("dp_006_pressure152"));
        assertFalse(designPoint.matches("copy_of_dp003"));
        assertFalse(designPoint.matches("dp=_pressure="));
        assertFalse(designPoint.matches(null));

        PathSegment results = new PathSegment(PathSegment.FILE, "kpis.json");

        assertFalse(results.isVariable());
        assertTrue(results.matches("kpis.json"));
        assertFalse(results.matches("kpisXjson"));
        assertFalse(results.matches("kpis.json.bak"));

        PathSegment restart = new PathSegment("file", "restart_{step:\\d{3}}.bin");

        assertTrue(restart.matches("restart_100.bin"));
        assertFalse(restart.matches("restart_1000.bin"));
        assertFalse(restart.matches("restart_abc.bin"));

        assertThrows(IllegalArgumentException.class, () -> new PathSegment(PathSegment.FILE, "run_{n"));
        assertThrows(IllegalArgumentException.class, () -> new PathSegment(PathSegment.FILE, "run_{n:[}"));
        assertThrows(IllegalArgumentException.class, () -> new PathSegment(PathSegment.FILE, " "));
        assertThrows(IllegalArgumentException.class, () -> new PathSegment(PathSegment.FILE, null));
    }


    /**
     * A layout can be written as a template and read back.
     */
    @Test
    public void testTemplate()
    {
        DirectoryLayout layout = DirectoryLayout.fromTemplate(CAMPAIGN_TEMPLATE);

        assertEquals(layout.getSegments().size(), 1);

        PathSegment campaign = layout.getSegments().get(0);

        assertEquals(campaign.getNamePattern(), "campaign={id}");
        assertTrue(campaign.isDirectory());
        assertTrue(campaign.isRequired());
        assertTrue(campaign.isMultiple());
        assertEquals(campaign.getChildren().size(), 1);

        PathSegment designPoint = campaign.getChildren().get(0);

        assertEquals(designPoint.getNamePattern(), "dp={n}_pressure={p}");
        assertEquals(designPoint.getChildren().size(), 4);

        PathSegment results = designPoint.getChildren().get(2);

        assertEquals(results.getNamePattern(), "kpis.json");
        assertEquals(results.getSegmentType(), PathSegment.FILE);
        assertEquals(results.getArtifactRole(), "results summary");
        assertTrue(results.isRequired());
        assertFalse(results.isMultiple());

        PathSegment restart = designPoint.getChildren().get(3);

        assertEquals(restart.getNamePattern(), "restart_{step:\\d+}.bin");
        assertFalse(restart.isRequired());
        assertTrue(restart.isMultiple());
        assertNull(restart.getArtifactRole());

        /*
         * Round trip.
         */
        String template = layout.toTemplate();

        assertEquals(DirectoryLayout.fromTemplate(template).toTemplate(), template);
        assertTrue(template.contains("campaign={id}/dp={n}_pressure={p}/kpis.json [role=results summary]\n"), template);
        assertTrue(template.contains("campaign={id}/dp={n}_pressure={p}/restart_{step:\\d+}.bin [optional] [multiple]\n"), template);

        assertTrue(DirectoryLayout.fromTemplate(null).isEmpty());
        assertTrue(DirectoryLayout.fromTemplate("\n# nothing\n").isEmpty());

        /*
         * A directory that is only named as part of a longer path is created as a required directory.
         */
        DirectoryLayout shortLayout = DirectoryLayout.fromTemplate("results/summary.csv");

        assertTrue(shortLayout.getSegments().get(0).isDirectory());
        assertEquals(shortLayout.getSegments().get(0).getChildren().get(0).getSegmentType(), PathSegment.FILE);
    }


    /**
     * The campaign has exactly the four expected violations.
     *
     * @throws IOException unable to create the files
     */
    @Test
    public void testCampaignViolations() throws IOException
    {
        Path root = workingDirectory.resolve("tier4");

        createCampaignTree(root);

        LayoutValidation validation = validate(DirectoryLayout.fromTemplate(CAMPAIGN_TEMPLATE), root.toFile());

        List<String> found = new ArrayList<>();

        for (PathViolation violation : validation.getViolations())
        {
            found.add(violation.violationType() + " " + violation.offendingPath() + " expected " + violation.expectedPattern());
            assertFalse(violation.getDescription().isBlank());
        }

        assertEquals(found.size(), 4, found.toString());
        assertTrue(found.contains("UNEXPECTED_DIRECTORY campaign=7/copy_of_dp003 expected dp={n}_pressure={p}/"), found.toString());
        assertTrue(found.contains("MISSING_REQUIRED campaign=7/dp=004_pressure=153 expected kpis.json"), found.toString());
        assertTrue(found.contains("UNEXPECTED_FILE campaign=7/dp=005_pressure=154/debug_scratch.tmp expected deck.inp | solver.log | kpis.json | restart_{step:\\d+}.bin"), found.toString());
        assertTrue(found.contains("UNEXPECTED_DIRECTORY campaign=7/dp_006_pressure152 expected dp={n}_pressure={p}/"), found.toString());

        /*
         * 1 campaign + 7 directories in it + the files in the 5 well-named design points (3+3+5+2+4)
         * + the missing kpis.json = 26 checks, 4 violations.
         */
        assertEquals(validation.getCheckedCount(), 26);
        assertEquals(validation.getConformanceScore(), 84);
    }


    /**
     * A tree with no violations scores 100; one with nothing right scores 0.
     *
     * @throws IOException unable to create the files
     */
    @Test
    public void testConformanceScoreLimits() throws IOException
    {
        Path clean = workingDirectory.resolve("clean");

        createDesignPoint(clean, "campaign=1/dp=001_pressure=150");
        createDesignPoint(clean, "campaign=2/dp=001_pressure=150");

        LayoutValidation validation = validate(DirectoryLayout.fromTemplate(CAMPAIGN_TEMPLATE), clean.toFile());

        assertTrue(validation.getViolations().isEmpty(), validation.getViolations().toString());
        assertEquals(validation.getConformanceScore(), 100);

        Path wrong = workingDirectory.resolve("wrong");

        createFile(wrong, "stray.txt");

        validation = validate(DirectoryLayout.fromTemplate(CAMPAIGN_TEMPLATE), wrong.toFile());

        /*
         * The stray file and the missing campaign directory.
         */
        assertEquals(validation.getViolations().size(), 2);
        assertEquals(validation.getConformanceScore(), 0);
        assertEquals(validation.getViolations().get(0).expectedPattern(), "no files");
        assertEquals(validation.getViolations().get(1).offendingPath(), "");

        /*
         * An empty layout checks nothing.
         */
        validation = validate(new DirectoryLayout(), wrong.toFile());

        assertTrue(validation.getViolations().isEmpty());
        assertEquals(validation.getConformanceScore(), 100);
    }


    /**
     * A segment that is not multiple may be matched only once, and a fixed name is preferred to a variable.
     *
     * @throws IOException unable to create the files
     */
    @Test
    public void testTooManyAndLiteralPreference() throws IOException
    {
        Path root = workingDirectory.resolve("toomany");

        createFile(root, "kpis.json");
        createFile(root, "extra.json");
        createFile(root, "other.json");
        createFile(root, "unchecked/anything/at/all.txt");

        LayoutValidation validation = validate(DirectoryLayout.fromTemplate("""
                                                                            kpis.json
                                                                            {name}.json [optional]
                                                                            unchecked/
                                                                            """), root.toFile());

        assertEquals(validation.getViolations().size(), 1, validation.getViolations().toString());
        assertEquals(validation.getViolations().get(0).violationType(), PathViolationType.TOO_MANY);
        assertEquals(validation.getViolations().get(0).offendingPath(), "other.json");
    }


    /**
     * Names are generalized by replacing the parts that vary.
     */
    @Test
    public void testGeneralize()
    {
        assertEquals(LayoutInference.generalize("dp=004_pressure=150", false), "dp={dp}_pressure={pressure}");
        assertEquals(LayoutInference.generalize("campaign=7", false), "campaign={campaign}");
        assertEquals(LayoutInference.generalize("run_012", false), "run_{n:\\d+}");
        assertEquals(LayoutInference.generalize("output_012.csv", true), "output_{n:\\d+}.csv");
        assertEquals(LayoutInference.generalize("part=3.csv", true), "part={part}.csv");
        assertEquals(LayoutInference.generalize("kpis.json", true), "kpis.json");
        assertEquals(LayoutInference.generalize("model.h5", true), "model.h5");
        assertEquals(LayoutInference.generalize("odd{name}", false), "odd{name}");
        assertTrue(LayoutInference.generalize("3f2c1a9e-8b7d-4c6f-9a1b-0123456789ab", false).startsWith("{uuid:"));
        assertTrue(new PathSegment(PathSegment.DIRECTORY, LayoutInference.generalize("3f2c1a9e-8b7d-4c6f-9a1b-0123456789ab", false)).matches("00000000-1111-2222-3333-444444444444"));
        assertTrue(new PathSegment(PathSegment.DIRECTORY, LayoutInference.generalize("dp=004_pressure=150", false)).matches("dp=9_pressure=2"));
    }


    /**
     * 9 of the 12 runs in the vendor archive have the same structure.
     *
     * @throws IOException unable to create the files
     */
    @Test
    public void testVendorArchiveInference() throws IOException
    {
        Path root = workingDirectory.resolve("vendor");

        createVendorArchive(root);

        ProposedLayout proposal = new LayoutInference().infer(root.toFile());

        assertEquals(proposal.getSiblingGroups().size(), 1, proposal.getSiblingGroups().toString());

        ProposedLayout.SiblingGroup runs = proposal.getSiblingGroups().get(0);

        assertEquals(runs.pathPattern(), "run_{n:\\d+}/");
        assertEquals(runs.memberCount(), 12);
        assertEquals(runs.matchingCount(), 9);
        assertEquals(runs.outliers(), List.of("run_004", "run_009", "run_011"));

        assertEquals(proposal.getHomogeneity(), 75);
        assertEquals(proposal.getConfidence(), 75);

        assertEquals(proposal.getProposedTemplate(),
                     """
                     run_{n:\\d+}/ [multiple]
                     run_{n:\\d+}/model.dat
                     run_{n:\\d+}/output_{n:\\d+}.csv
                     run_{n:\\d+}/report.pdf
                     README.txt
                     """);

        /*
         * The proposal can be used as a layout: the three outliers are then its violations.
         */
        LayoutValidation validation = validate(DirectoryLayout.fromTemplate(proposal.getProposedTemplate()), root.toFile());

        assertEquals(validation.getViolations().size(), 3, validation.getViolations().toString());
    }


    /**
     * The layout of the campaign is proposed from its well-formed design points.
     *
     * @throws IOException unable to create the files
     */
    @Test
    public void testCampaignInference() throws IOException
    {
        Path root = workingDirectory.resolve("campaign-inference");

        for (int designPoint = 1; designPoint <= 6; designPoint++)
        {
            createDesignPoint(root, "campaign=7/dp=00" + designPoint + "_pressure=15" + designPoint);
        }

        ProposedLayout proposal = new LayoutInference().infer(root.toFile());

        assertEquals(proposal.getProposedTemplate(),
                     """
                     campaign=7/
                     campaign=7/dp={dp}_pressure={pressure}/ [multiple]
                     campaign=7/dp={dp}_pressure={pressure}/deck.inp
                     campaign=7/dp={dp}_pressure={pressure}/kpis.json
                     campaign=7/dp={dp}_pressure={pressure}/solver.log
                     """);
        assertEquals(proposal.getHomogeneity(), 100);
        assertEquals(proposal.getConfidence(), 100);
    }


    /**
     * A tree with no sibling directories gives a layout with no evidence behind it.
     *
     * @throws IOException unable to create the files
     */
    @Test
    public void testNoSiblings() throws IOException
    {
        Path root = workingDirectory.resolve("nosiblings");

        createFile(root, "docs/readme.txt");
        createFile(root, "data/values.csv");

        ProposedLayout proposal = new LayoutInference().infer(root.toFile());

        assertTrue(proposal.getSiblingGroups().isEmpty());
        assertEquals(proposal.getHomogeneity(), 0);
        assertEquals(proposal.getConfidence(), 0);
        assertEquals(proposal.getProposedTemplate(), "data/\ndata/values.csv\ndocs/\ndocs/readme.txt\n");

        /*
         * Two matching siblings are weak evidence.
         */
        createFile(root, "data/run_1/out.csv");
        createFile(root, "data/run_2/out.csv");

        proposal = new LayoutInference().infer(root.toFile());

        assertEquals(proposal.getHomogeneity(), 100);
        assertEquals(proposal.getConfidence(), 40);

        assertTrue(new LayoutInference().infer(null).getLayout().isEmpty());
    }


    /**
     * Check a directory tree against a layout.
     *
     * @param layout the layout
     * @param rootDirectory the directory to check
     * @return the violations found
     */
    private static LayoutValidation validate(DirectoryLayout layout,
                                             File            rootDirectory)
    {
        return new FolderLayoutValidator(layout.toSpecification()).validate(rootDirectory);
    }
}
