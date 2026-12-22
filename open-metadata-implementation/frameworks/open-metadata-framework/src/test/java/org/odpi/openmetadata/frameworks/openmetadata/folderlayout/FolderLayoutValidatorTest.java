/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * Tests the checking of a directory tree, and of the path of one file or directory, against a layout
 * specification.
 */
public class FolderLayoutValidatorTest
{
    private Path root;


    /**
     * Default constructor
     */
    public FolderLayoutValidatorTest()
    {
    }


    @BeforeMethod public void createRoot() throws IOException
    {
        root = Files.createTempDirectory("folder-layout-test");
    }


    @AfterMethod public void deleteRoot() throws IOException
    {
        try (Stream<Path> paths = Files.walk(root))
        {
            paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
        }
    }


    private void file(String relativePath) throws IOException
    {
        Path path = root.resolve(relativePath);

        Files.createDirectories(path.getParent());
        Files.createFile(path);
    }


    private void directory(String relativePath) throws IOException
    {
        Files.createDirectories(root.resolve(relativePath));
    }


    private List<String> describe(LayoutValidation validation)
    {
        List<String> descriptions = new ArrayList<>();

        for (PathViolation violation : validation.getViolations())
        {
            descriptions.add(violation.violationType() + " " + violation.offendingPath() + " " + violation.expectedPattern());
        }

        return descriptions;
    }


    /**
     * A warehouse of tables with key=value partition folders: a date key with a typed value, described by a
     * data field, and any other key.
     */
    private FolderLayoutSpecification lakehouse()
    {
        FolderLayoutSpecification specification = new FolderLayoutSpecification();

        LayoutSegment table = new LayoutSegment(LayoutSegment.DIRECTORY, "{t:[a-z][a-z0-9_]*}").setCategory("table");
        LayoutSegment datePartition = new LayoutSegment(LayoutSegment.DIRECTORY, "dt={d}").setCategory("partition");
        LayoutSegment success = new LayoutSegment(LayoutSegment.FILE, "_SUCCESS");
        LayoutSegment dataFile = new LayoutSegment(LayoutSegment.FILE, "{name}.parquet");
        LayoutSegment marker = new LayoutSegment(LayoutSegment.FILE, "{name:_.*}");

        datePartition.addToken(new LayoutToken("d", 1, true, "date-field-guid", "DataField::date", "Partition date", "date", "date-class-guid",
                                               List.of("[0-9]{4}-[0-9]{2}-[0-9]{2}"), List.of("__HIVE_DEFAULT_PARTITION__")));

        specification.getRules().allow(table);

        table.getRules().allow(datePartition);
        table.getRules().allow(success);
        table.getRules().getUncheckedSegments().add(new UncheckedSegmentRule("AO-table", dataFile));

        datePartition.getRules().allow(success);
        datePartition.getRules().getUncheckedSegments().add(new UncheckedSegmentRule("AO-L1", dataFile));
        datePartition.getRules().getUncheckedSegments().add(new UncheckedSegmentRule("AO-L1", marker));

        return specification;
    }


    @Test public void testConformingTree() throws IOException
    {
        file("orders/dt=2026-12-01/part-0.parquet");
        file("orders/dt=2026-12-01/_SUCCESS");
        file("orders/dt=__HIVE_DEFAULT_PARTITION__/part-0.parquet");
        file("orders/dt=2026-12-02/_committed_1");
        file("orders/dt=2026-12-02/.part-0.parquet.crc");

        LayoutValidation validation = new FolderLayoutValidator(lakehouse()).validate(root.toFile());

        assertTrue(validation.getViolations().isEmpty(), describe(validation).toString());
        assertEquals(validation.getConformanceScore(), 100);

        /*
         * The table, three partitions and one marker are checked.  The data files and the other marker are not,
         * and the hidden checksum file is ignored.
         */
        assertEquals(validation.getCheckedCount(), 5);
        assertEquals(validation.getUncheckedCount(), 3);

        /*
         * One observed segment for the tables, with one for all of the partitions inside it.
         */
        assertEquals(validation.getObservedSegments().size(), 1);

        ObservedSegment tables = validation.getObservedSegments().get(0);

        assertEquals(tables.getMatchCount(), 1);
        assertEquals(tables.getSpecificationSegment().getCategory(), "table");

        ObservedSegment partitions = null;

        for (ObservedSegment child : tables.getChildren())
        {
            if ("dt={d}".equals(child.getNamePattern()))
            {
                partitions = child;
            }
        }

        assertNotNull(partitions);
        assertEquals(partitions.getMatchCount(), 3);
    }


    @Test public void testMisnamedAndUnexpected() throws IOException
    {
        directory("orders/dt=yesterday");
        directory("orders/DT=2026-12-01");
        directory("orders/tmp");
        file("orders/notes.txt");
        directory("Bad-Table");

        /*
         * Nothing is checked inside a misnamed directory.
         */
        file("orders/dt=yesterday/anything.txt");

        LayoutValidation validation = new FolderLayoutValidator(lakehouse()).validate(root.toFile());

        List<String> descriptions = describe(validation);

        assertEquals(descriptions.size(), 5, descriptions.toString());
        assertTrue(descriptions.contains("MISNAMED orders/dt=yesterday dt={d}/"), descriptions.toString());
        assertTrue(descriptions.contains("MISNAMED orders/DT=2026-12-01 dt={d}/"), descriptions.toString());
        assertTrue(descriptions.contains("UNEXPECTED_DIRECTORY orders/tmp dt={d}/"), descriptions.toString());
        assertTrue(descriptions.contains("UNEXPECTED_FILE orders/notes.txt _SUCCESS"), descriptions.toString());

        /*
         * The table segment is nothing but a token, so a name that does not match it is unexpected, not misnamed.
         */
        assertTrue(descriptions.contains("UNEXPECTED_DIRECTORY Bad-Table {t:[a-z][a-z0-9_]*}/"), descriptions.toString());
        assertTrue(validation.getConformanceScore() < 100);
    }


    @Test public void testOpenFolderAndRequired() throws IOException
    {
        /*
         * The top-level folder is open: only the required file is looked for.  The case directory is closed.
         */
        FolderLayoutSpecification specification = new FolderLayoutSpecification();

        LayoutSegment readme     = new LayoutSegment(LayoutSegment.FILE, "README.md");
        LayoutSegment caseFolder = new LayoutSegment(LayoutSegment.DIRECTORY, "case_{n:\\d+}");
        LayoutSegment deck       = new LayoutSegment(LayoutSegment.FILE, "deck.inp").setArtifactRole("input deck");
        LayoutSegment log        = new LayoutSegment(LayoutSegment.FILE, "solver.log");
        LayoutSegment attempt    = new LayoutSegment(LayoutSegment.DIRECTORY, "attempt={a}");

        specification.getRules().require(readme);
        specification.getRules().require(caseFolder);

        caseFolder.getRules().allow(deck);
        caseFolder.getRules().allow(log);
        caseFolder.getRules().getAllowedSegments().add(new AllowedSegmentRule("AO-case", attempt, false));
        caseFolder.getRules().getRequiredSegments().add(new RequiredSegmentRule("RQ-deck", deck));
        caseFolder.getRules().getRequiredSegments().add(new RequiredSegmentRule("RQ-log", log, null, null, List.of("attempt=*"), null));

        file("anything/at/all.txt");
        file("case_1/deck.inp");
        file("case_1/solver.log");
        file("case_2/solver.log");
        file("case_3/deck.inp");
        directory("case_3/attempt=1");
        file("case_4/deck.inp");
        directory("case_5/attempt=1");
        directory("case_5/attempt=2");
        file("case_5/deck.inp");

        LayoutValidation validation = new FolderLayoutValidator(specification).validate(root.toFile());

        List<String> descriptions = describe(validation);

        assertEquals(descriptions.size(), 4, descriptions.toString());
        assertTrue(descriptions.contains("MISSING_REQUIRED  README.md"), descriptions.toString());
        assertTrue(descriptions.contains("MISSING_REQUIRED case_2 deck.inp"), descriptions.toString());

        /*
         * case_3 has an attempt directory, so its solver log is not required.  case_4 has none, so it is.
         */
        assertTrue(descriptions.contains("MISSING_REQUIRED case_4 solver.log"), descriptions.toString());
        assertTrue(descriptions.contains("TOO_MANY case_5/attempt=2 attempt={a}/"), descriptions.toString());


        for (PathViolation violation : validation.getViolations())
        {
            if (violation.violationType() == PathViolationType.TOO_MANY)
            {
                assertEquals(violation.ruleId(), "AO-case");
            }
        }

        /*
         * The attempt directories have no rules, so the specification says nothing about what is inside them.
         */
        FolderLayoutValidator validator = new FolderLayoutValidator(specification);

        assertEquals(validator.matchPath(List.of("case_1", "attempt=1", "anything.txt"), false).status(), PathMatchStatus.NOT_DESCRIBED);
        assertEquals(validator.matchPath(List.of("case_1", "deck.inp"), false).segment().getArtifactRole(), "input deck");
        assertEquals(validator.matchPath(List.of("anything", "at", "all.txt"), false).status(), PathMatchStatus.NOT_DESCRIBED);
    }


    @Test public void testForEachRequirementAndSharedToken() throws IOException
    {
        /*
         * Every subject must have every session seen in the study, and the files of a session carry the
         * subject's label.
         */
        FolderLayoutSpecification specification = new FolderLayoutSpecification();

        LayoutToken subjectToken = new LayoutToken("sub", 1, true, "subject-field-guid", "DataField::subject", "Subject", "string", null,
                                                   List.of("[a-zA-Z0-9]+"), null);

        LayoutSegment subject = new LayoutSegment(LayoutSegment.DIRECTORY, "sub-{sub}").addToken(subjectToken);
        LayoutSegment session = new LayoutSegment(LayoutSegment.DIRECTORY, "ses-{ses}");
        LayoutSegment scan    = new LayoutSegment(LayoutSegment.FILE, "sub-{sub}_T1w.nii").addToken(subjectToken);

        specification.getRules().allow(subject);
        subject.getRules().allow(session);
        subject.getRules().getRequiredSegments().add(new RequiredSegmentRule("RQ-session", session, List.of("ses"), null, null, "study-consistency"));
        session.getRules().allow(scan);

        file("sub-01/ses-pre/sub-01_T1w.nii");
        file("sub-01/ses-post/sub-01_T1w.nii");
        file("sub-02/ses-pre/sub-01_T1w.nii");

        FolderLayoutValidator validator  = new FolderLayoutValidator(specification);
        LayoutValidation      validation = validator.validate(root.toFile());

        List<String> descriptions = describe(validation);

        assertEquals(descriptions.size(), 2, descriptions.toString());
        assertTrue(descriptions.contains("MISNAMED sub-02/ses-pre/sub-01_T1w.nii sub-{sub}_T1w.nii"), descriptions.toString());
        assertTrue(descriptions.contains("MISSING_REQUIRED sub-02 ses-post/"), descriptions.toString());

        /*
         * Matching one path gives the segment and the values of its tokens.
         */
        PathMatch match = validator.matchPath(List.of("sub-01", "ses-pre", "sub-01_T1w.nii"), false);

        assertTrue(match.isMatched());
        assertEquals(match.segment(), scan);
        assertEquals(match.tokenValues().get("sub"), "01");
        assertEquals(match.matchedSegments().size(), 3);

        match = validator.matchPath(List.of("sub-02"), true);

        assertTrue(match.isMatched());
        assertEquals(match.segment(), subject);
        assertEquals(match.tokenValues().get("sub"), "02");

        assertEquals(validator.matchPath(List.of("sub-02", "ses-pre", "sub-01_T1w.nii"), false).status(), PathMatchStatus.UNEXPECTED);
        assertEquals(validator.matchPath(List.of("README"), false).status(), PathMatchStatus.UNEXPECTED);
        assertNull(validator.matchPath(List.of("README"), false).segment());
    }


    @Test public void testUncheckedPath() throws IOException
    {
        FolderLayoutValidator validator = new FolderLayoutValidator(lakehouse());

        assertEquals(validator.matchPath(List.of("orders", "part-0.parquet"), false).status(), PathMatchStatus.UNCHECKED);
        assertEquals(validator.matchPath(List.of("orders", "dt=2026-12-01"), true).status(), PathMatchStatus.MATCHED);
        assertEquals(validator.matchPath(List.of("orders", "dt=2026-12-01"), true).tokenValues().get("d"), "2026-12-01");
        assertEquals(validator.matchPath(List.of("orders", "dt=2026-12-01", "_SUCCESS"), false).status(), PathMatchStatus.MATCHED);
        assertEquals(validator.matchPath(List.of("orders", "dt=2026-12-01", "deep", "file.txt"), false).status(), PathMatchStatus.UNEXPECTED);
    }


    @Test public void testNamePatterns()
    {
        LayoutSegment segment = new LayoutSegment(LayoutSegment.FILE, "run_{n:\\d{3}}.log");

        assertNotNull(segment.match("run_012.log"));
        assertEquals(segment.match("run_012.log").get("n"), "012");
        assertNull(segment.match("run_12.log"));
        assertTrue(segment.hasShapeOf("RUN_final.log"));
        assertFalse(segment.hasShapeOf("deck.inp"));
        assertEquals(segment.getDisplayPattern(), "run_{n:\\d{3}}.log");

        try
        {
            new LayoutSegment(LayoutSegment.FILE, "run_{n.log").validatePattern();
            assertTrue(false, "an unclosed token was accepted");
        }
        catch (IllegalArgumentException expected)
        {
            assertTrue(expected.getMessage().contains("not closed"));
        }
    }


    private LayoutToken token(String tokenName, int position, String dataFieldGUID, List<String> valuePatterns, List<String> validValues)
    {
        return new LayoutToken(tokenName, position, true, dataFieldGUID, "DataField::" + dataFieldGUID, tokenName, "string", null, valuePatterns, validValues);
    }


    /**
     * A scan file whose name is a list of tokens: sub-<label>[_ses-<label>][_task-<label>][_run-<index>]_<suffix><extension>.
     * The suffixes depend on the directory that the file is in, the extensions depend on the suffix, and a task
     * is needed for some suffixes.
     */
    private LayoutSegment scanFile(LayoutToken subjectToken)
    {
        List<String> label = List.of("[a-zA-Z0-9]+");

        LayoutSegment scan = new LayoutSegment(LayoutSegment.FILE, "sub-{sub}[_ses-{ses}][_task-{task}][_run-{run}]_{suffix}{extension}").setNameGrammar("_", "-");

        scan.addGrammarToken(new LayoutGrammarToken(subjectToken, "sub"));
        scan.addGrammarToken(new LayoutGrammarToken(token("ses", 2, "session-field-guid", label, null), "ses", true, null, null, null, null));
        scan.addGrammarToken(new LayoutGrammarToken(token("task", 3, "task-field-guid", label, null), "task", true, null, null, "suffix", List.of("bold", "events")));
        scan.addGrammarToken(new LayoutGrammarToken(token("run", 4, "run-field-guid", List.of("[0-9]+"), null), "run", true, null, null, null, null));
        scan.addGrammarToken(new LayoutGrammarToken(token("suffix", 5, "anat-suffix-field-guid", null, List.of("T1w", "T2w")), null, false, "datatype", List.of("anat"), null, null));
        scan.addGrammarToken(new LayoutGrammarToken(token("suffix", 5, "func-suffix-field-guid", null, List.of("bold", "events")), null, false, "datatype", List.of("func"), null, null));
        scan.addGrammarToken(new LayoutGrammarToken(token("extension", 6, "extension-field-guid", null, List.of(".nii.gz", ".nii", ".json")), null));
        scan.addGrammarToken(new LayoutGrammarToken(token("extension", 6, "events-extension-field-guid", null, List.of(".tsv", ".json")), null, false, "suffix", List.of("events"), null, null));

        scan.validatePattern();

        return scan;
    }


    @Test public void testNameGrammar()
    {
        LayoutSegment scan = scanFile(token("sub", 1, "subject-field-guid", List.of("[a-zA-Z0-9]+"), null));

        Map<String, String> anat = Map.of("datatype", "anat");
        Map<String, String> func = Map.of("datatype", "func");

        assertTrue(scan.isNameGrammar());
        assertTrue(scan.isVariable());

        LayoutNameMatch match = scan.matchName("sub-01_ses-02_task-rest_run-1_bold.nii.gz", func);

        assertNotNull(match);
        assertEquals(match.tokenValues().toString(), "{sub=01, ses=02, task=rest, run=1, suffix=bold, extension=.nii.gz}");
        assertEquals(match.tokens().get("suffix").dataFieldGUID(), "func-suffix-field-guid");
        assertEquals(match.tokens().get("extension").dataFieldGUID(), "extension-field-guid");

        /*
         * The optional tokens may be left out, but the order is fixed.
         */
        assertNotNull(scan.matchName("sub-01_T1w.nii.gz", anat));
        assertEquals(scan.matchName("sub-01_T1w.nii.gz", anat).tokens().get("suffix").dataFieldGUID(), "anat-suffix-field-guid");
        assertNotNull(scan.matchName("sub-01_run-2_T2w.json", anat));
        assertNull(scan.matchName("ses-02_sub-01_T1w.nii", anat));
        assertNull(scan.matchName("sub-01_run-2_ses-02_T1w.nii", anat));
        assertNull(scan.matchName("T1w.nii", anat));

        /*
         * The values of the tokens are checked.
         */
        assertNull(scan.matchName("sub-01_run-x_T1w.nii", anat));
        assertNull(scan.matchName("sub-0.1_T1w.nii", anat));
        assertNull(scan.matchName("sub-01_T1w.txt", anat));
        assertNull(scan.matchName("sub-01_T1w", anat));
        assertNull(scan.matchName("sub-01_T1w_.nii", anat));
        assertNull(scan.matchName("sub-01T1w.nii", anat));

        /*
         * The suffix depends on the directory, and the extension on the suffix.
         */
        assertNull(scan.matchName("sub-01_task-rest_bold.nii.gz", anat));
        assertNull(scan.matchName("sub-01_T1w.nii.gz", func));
        assertNull(scan.matchName("sub-01_T1w.nii.gz", null));
        assertNull(scan.match("sub-01_T1w.nii.gz"));
        assertNotNull(scan.matchName("sub-01_task-rest_events.tsv", func));
        assertEquals(scan.matchName("sub-01_task-rest_events.tsv", func).tokens().get("extension").dataFieldGUID(), "events-extension-field-guid");
        assertNull(scan.matchName("sub-01_task-rest_events.nii", func));
        assertNull(scan.matchName("sub-01_task-rest_bold.tsv", func));

        /*
         * A task is needed for some suffixes.
         */
        assertNull(scan.matchName("sub-01_bold.nii.gz", func));
        assertNull(scan.matchName("sub-01_ses-02_events.tsv", func));

        /*
         * A name that uses a key, or ends with a suffix, is an attempt at the grammar.
         */
        assertTrue(scan.hasShapeOf("sub-01_bold.nii.gz"));
        assertTrue(scan.hasShapeOf("SUB-01_anything.txt"));
        assertTrue(scan.hasShapeOf("scan_run-2.nii"));
        assertTrue(scan.hasShapeOf("subject1_t1w.nii"));
        assertFalse(scan.hasShapeOf("notes.txt"));
        assertFalse(scan.hasShapeOf("subject.nii"));
    }


    @Test public void testNameGrammarInTree() throws IOException
    {
        FolderLayoutSpecification specification = new FolderLayoutSpecification();

        LayoutToken subjectToken = token("sub", 1, "subject-field-guid", List.of("[a-zA-Z0-9]+"), null);

        LayoutSegment subject  = new LayoutSegment(LayoutSegment.DIRECTORY, "sub-{sub}").addToken(subjectToken);
        LayoutSegment datatype = new LayoutSegment(LayoutSegment.DIRECTORY, "{datatype}").addToken(token("datatype", 1, "datatype-field-guid", null, List.of("anat", "func")));
        LayoutSegment scan     = scanFile(subjectToken);

        specification.getRules().allow(subject);
        subject.getRules().allow(datatype);
        datatype.getRules().allow(scan);

        file("sub-01/anat/sub-01_T1w.nii.gz");
        file("sub-01/func/sub-01_task-rest_bold.nii.gz");
        file("sub-01/func/sub-01_task-rest_events.tsv");
        file("sub-01/func/sub-02_task-rest_bold.nii.gz");
        file("sub-01/func/sub-01_bold.nii.gz");
        file("sub-01/anat/sub-01_task-rest_bold.nii.gz");
        file("sub-01/anat/notes.txt");

        FolderLayoutValidator validator    = new FolderLayoutValidator(specification);
        List<String>          descriptions = describe(validator.validate(root.toFile()));
        String                pattern      = scan.getNamePattern();

        assertEquals(descriptions.size(), 4, descriptions.toString());
        assertTrue(descriptions.contains("MISNAMED sub-01/func/sub-02_task-rest_bold.nii.gz " + pattern), descriptions.toString());
        assertTrue(descriptions.contains("MISNAMED sub-01/func/sub-01_bold.nii.gz " + pattern), descriptions.toString());
        assertTrue(descriptions.contains("MISNAMED sub-01/anat/sub-01_task-rest_bold.nii.gz " + pattern), descriptions.toString());
        assertTrue(descriptions.contains("UNEXPECTED_FILE sub-01/anat/notes.txt " + pattern), descriptions.toString());

        /*
         * Matching one path gives the description of each token that applies to it.
         */
        PathMatch match = validator.matchPath(List.of("sub-01", "func", "sub-01_task-rest_events.tsv"), false);

        assertTrue(match.isMatched());
        assertEquals(match.tokenValues().get("task"), "rest");
        assertEquals(match.matchedNames().size(), 3);
        assertEquals(match.matchedNames().get(1).tokenValues().get("datatype"), "func");
        assertEquals(match.matchedNames().get(2).tokens().get("suffix").dataFieldGUID(), "func-suffix-field-guid");
        assertEquals(validator.matchPath(List.of("sub-01", "anat", "sub-01_task-rest_events.tsv"), false).status(), PathMatchStatus.UNEXPECTED);
    }


    @Test public void testContentChecks() throws IOException
    {
        FolderLayoutSpecification specification = new FolderLayoutSpecification();

        LayoutSegment description = new LayoutSegment(LayoutSegment.FILE, "dataset_description.json");
        LayoutSegment readme      = new LayoutSegment(LayoutSegment.FILE, "README");

        List<LayoutContentField> fields = List.of(new LayoutContentField("BIDSVersion", null, true, 0, List.of("\\d+\\.\\d+\\.\\d+"), null),
                                                  new LayoutContentField("Name", null, true, 0, null, null),
                                                  new LayoutContentField("License", null, true, 2, null, null),
                                                  new LayoutContentField("DatasetType", null, false, 0, null, List.of("raw", "derivative")),
                                                  new LayoutContentField("Authors", null, true, 0, null, null));

        description.getContentRules().add(new LayoutContentRule("CT-description", null, "Dataset description", fields));
        readme.getContentRules().add(new LayoutContentRule("CT-readme", null, "Read me", fields));

        specification.getRules().allow(description);
        specification.getRules().allow(readme);

        Path descriptionFile = root.resolve("dataset_description.json");

        Files.writeString(root.resolve("README"), "This is not JSON, and is not checked.");
        Files.writeString(descriptionFile, "{\"Name\":\"Study\",\"BIDSVersion\":\"1.8.0\",\"License\":\"CC0\",\"Authors\":[\"A. Person\"],\"Other\":1}");

        FolderLayoutValidator validator = new FolderLayoutValidator(specification, true);
        LayoutValidation      validation = validator.validate(root.toFile());

        assertEquals(describe(validation).size(), 0, describe(validation).toString());
        assertEquals(validation.getCheckedCount(), 7L);

        Files.writeString(descriptionFile, "{\"Name\":\"  \",\"BIDSVersion\":\"1.8\",\"DatasetType\":\"study\",\"Authors\":[]}");

        List<String> descriptions = describe(validator.validate(root.toFile()));

        assertEquals(descriptions.size(), 5, descriptions.toString());
        assertTrue(descriptions.contains("INVALID_CONTENT_VALUE dataset_description.json the field BIDSVersion matching \\d+\\.\\d+\\.\\d+"), descriptions.toString());
        assertTrue(descriptions.contains("INVALID_CONTENT_VALUE dataset_description.json the field Name with a value"), descriptions.toString());
        assertTrue(descriptions.contains("MISSING_CONTENT_FIELD dataset_description.json the field License of at least 2 characters"), descriptions.toString());
        assertTrue(descriptions.contains("INVALID_CONTENT_VALUE dataset_description.json the field DatasetType with one of raw, derivative"), descriptions.toString());
        assertTrue(descriptions.contains("INVALID_CONTENT_VALUE dataset_description.json the field Authors with a value"), descriptions.toString());

        /*
         * The content is only checked when it is asked for.
         */
        assertEquals(describe(new FolderLayoutValidator(specification).validate(root.toFile())).size(), 0);

        Files.writeString(descriptionFile, "{\"Name\": ");

        descriptions = describe(validator.validate(root.toFile()));

        assertEquals(descriptions.size(), 1, descriptions.toString());
        assertTrue(descriptions.get(0).startsWith("UNREADABLE_CONTENT dataset_description.json "), descriptions.toString());

        Files.writeString(descriptionFile, "[1, 2]");

        assertEquals(validator.validate(root.toFile()).getViolations().get(0).violationType(), PathViolationType.UNREADABLE_CONTENT);
        assertEquals(validator.validate(root.toFile()).getViolations().get(0).ruleId(), "CT-description");
    }
}
