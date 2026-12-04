/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.seal;

import org.odpi.openmetadata.frameworks.openmetadata.enums.SealStatus;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.stream.Stream;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertThrows;
import static org.testng.Assert.assertTrue;

/**
 * ContentSealTest checks that a manifest describes the content it seals, and that each way the content can
 * stop matching its manifest is recognized for what it is.
 */
public class ContentSealTest
{
    private Path workDirectory;
    private File sealedDirectory;
    private File manifestFile;


    @BeforeMethod
    public void setUp() throws IOException
    {
        workDirectory   = Files.createTempDirectory("content-seal-test");
        sealedDirectory = workDirectory.resolve("results").toFile();
        manifestFile    = workDirectory.resolve("seals").resolve("results.seal.json").toFile();

        Files.createDirectories(sealedDirectory.toPath().resolve("run1"));
        Files.writeString(sealedDirectory.toPath().resolve("summary.csv"), "case,pressure\n1,101.3\n");
        Files.writeString(sealedDirectory.toPath().resolve("run1").resolve("output.dat"), "0.1 0.2 0.3\n");
        Files.writeString(sealedDirectory.toPath().resolve("run1").resolve("log.txt"), "converged\n");
    }


    @AfterMethod
    public void tearDown() throws IOException
    {
        try (Stream<Path> paths = Files.walk(workDirectory))
        {
            paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
        }
    }


    private String seal() throws IOException
    {
        SealManifest manifest = ContentSeal.createManifest(sealedDirectory, "guid-1", "/data/results", "tester", new Date());

        return ContentSeal.writeManifest(manifest, manifestFile, sealedDirectory);
    }


    @Test
    public void manifestListsEveryMemberInPathOrder() throws IOException
    {
        SealManifest manifest = ContentSeal.createManifest(sealedDirectory, "guid-1", "/data/results", "tester", new Date(0));

        List<String> paths = new ArrayList<>();

        for (SealManifestMember member : manifest.members())
        {
            paths.add(member.path());
        }

        assertEquals(paths, List.of("run1/log.txt", "run1/output.dat", "summary.csv"));
        assertEquals(manifest.memberCount(), 3L);
        assertEquals(manifest.totalSize(), 22L + 12L + 10L);
        assertEquals(manifest.algorithm(), "SHA-256");
        assertEquals(manifest.sealedTime(), "1970-01-01T00:00:00Z");
        assertEquals(manifest.sealedElementGUID(), "guid-1");

        /*
         * SHA-256 of "converged\n", worked out independently.
         */
        assertEquals(manifest.members().get(0).hash(), ContentSeal.hashBytes("converged\n".getBytes(StandardCharsets.UTF_8)));
        assertEquals(manifest.members().get(0).hash().length(), 64);
        assertEquals(ContentSeal.hashBytes(new byte[0]), "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855");
    }


    @Test
    public void untouchedContentIsIntactAtBothLevels() throws IOException
    {
        String fingerprint = seal();

        SealVerification quick = ContentSeal.verify(sealedDirectory, manifestFile, fingerprint, SealVerificationLevel.QUICK);
        SealVerification full  = ContentSeal.verify(sealedDirectory, manifestFile, fingerprint, SealVerificationLevel.FULL);

        assertEquals(quick.getStatus(), SealStatus.INTACT);
        assertEquals(full.getStatus(), SealStatus.INTACT);
        assertEquals(quick.getCheckedCount(), 3L);
        assertFalse(full.isBroken());
        assertNull(full.getManifestProblem());
    }


    @Test
    public void rewrittenContentWithRestoredTimeIsOnlyCaughtByFullVerification() throws IOException
    {
        String fingerprint = seal();
        File   member      = new File(sealedDirectory, "run1/output.dat");
        long   sealedTime  = member.lastModified();

        Files.writeString(member.toPath(), "9.9 9.9 9.9\n");
        assertTrue(member.setLastModified(sealedTime));

        SealVerification quick = ContentSeal.verify(sealedDirectory, manifestFile, fingerprint, SealVerificationLevel.QUICK);
        SealVerification full  = ContentSeal.verify(sealedDirectory, manifestFile, fingerprint, SealVerificationLevel.FULL);

        assertEquals(quick.getStatus(), SealStatus.INTACT);
        assertEquals(full.getStatus(), SealStatus.CHANGED);
        assertEquals(full.getChangedMembers(), List.of("run1/output.dat"));
        assertTrue(full.isBroken());
    }


    @Test
    public void touchedMemberIsChangedForQuickAndIntactForFull() throws IOException
    {
        String fingerprint = seal();
        File   member      = new File(sealedDirectory, "summary.csv");

        assertTrue(member.setLastModified(member.lastModified() + 60000L));

        SealVerification quick = ContentSeal.verify(sealedDirectory, manifestFile, fingerprint, SealVerificationLevel.QUICK);
        SealVerification full  = ContentSeal.verify(sealedDirectory, manifestFile, fingerprint, SealVerificationLevel.FULL);

        assertEquals(quick.getStatus(), SealStatus.CHANGED);
        assertEquals(quick.getChangedMembers(), List.of("summary.csv"));
        assertEquals(full.getStatus(), SealStatus.INTACT);
    }


    @Test
    public void resizedMemberIsChanged() throws IOException
    {
        String fingerprint = seal();

        Files.writeString(sealedDirectory.toPath().resolve("summary.csv"), "case,pressure\n1,101.3\n2,99.8\n");

        SealVerification quick = ContentSeal.verify(sealedDirectory, manifestFile, fingerprint, SealVerificationLevel.QUICK);

        assertEquals(quick.getStatus(), SealStatus.CHANGED);
        assertEquals(quick.getChangedMembers(), List.of("summary.csv"));
        assertTrue(quick.getMissingMembers().isEmpty());
    }


    @Test
    public void missingMemberTakesPrecedenceOverChangedMember() throws IOException
    {
        String fingerprint = seal();

        Files.delete(sealedDirectory.toPath().resolve("run1").resolve("log.txt"));
        Files.writeString(sealedDirectory.toPath().resolve("summary.csv"), "longer than it was before\n");

        SealVerification quick = ContentSeal.verify(sealedDirectory, manifestFile, fingerprint, SealVerificationLevel.QUICK);

        assertEquals(quick.getStatus(), SealStatus.MISSING_MEMBERS);
        assertEquals(quick.getMissingMembers(), List.of("run1/log.txt"));
        assertEquals(quick.getChangedMembers(), List.of("summary.csv"));
        assertTrue(quick.isBroken());
    }


    @Test
    public void addedFileBreaksTheSeal() throws IOException
    {
        String fingerprint = seal();

        Files.writeString(sealedDirectory.toPath().resolve("run1").resolve("extra.dat"), "not sealed\n");

        SealVerification quick = ContentSeal.verify(sealedDirectory, manifestFile, fingerprint, SealVerificationLevel.QUICK);

        assertEquals(quick.getStatus(), SealStatus.CHANGED);
        assertEquals(quick.getAddedMembers(), List.of("run1/extra.dat"));
        assertTrue(quick.getChangedMembers().isEmpty());
    }


    @Test
    public void wholeDirectoryMissingIsMissingMembers() throws IOException
    {
        String fingerprint = seal();

        SealVerification quick = ContentSeal.verify(new File(workDirectory.toFile(), "gone"), manifestFile, fingerprint, SealVerificationLevel.QUICK);

        assertEquals(quick.getStatus(), SealStatus.MISSING_MEMBERS);
        assertEquals(quick.getMissingMembers().size(), 3);
    }


    @Test
    public void alteredManifestIsABrokenSeal() throws IOException
    {
        String fingerprint = seal();

        /*
         * Someone changes a member and then edits the manifest to match.
         */
        Files.writeString(manifestFile.toPath(), Files.readString(manifestFile.toPath()).replace("tester", "someone"));

        SealVerification full = ContentSeal.verify(sealedDirectory, manifestFile, fingerprint, SealVerificationLevel.FULL);

        assertEquals(full.getStatus(), SealStatus.CHANGED);
        assertTrue(full.isManifestAltered());
        assertTrue(full.isBroken());
        assertNotNull(full.getManifestProblem());
        assertEquals(full.getCheckedCount(), 0L);
    }


    @Test
    public void missingManifestIsNotVerifiedRatherThanIntact() throws IOException
    {
        String fingerprint = seal();

        Files.delete(manifestFile.toPath());

        SealVerification quick = ContentSeal.verify(sealedDirectory, manifestFile, fingerprint, SealVerificationLevel.QUICK);

        assertEquals(quick.getStatus(), SealStatus.NOT_VERIFIED);
        assertFalse(quick.isManifestAltered());
        assertFalse(quick.isBroken());
        assertNotNull(quick.getManifestProblem());
    }


    @Test
    public void manifestWithNoRecordedFingerprintIsNotTrusted() throws IOException
    {
        seal();

        SealVerification quick = ContentSeal.verify(sealedDirectory, manifestFile, null, SealVerificationLevel.QUICK);

        assertEquals(quick.getStatus(), SealStatus.CHANGED);
        assertTrue(quick.isManifestAltered());
    }


    @Test
    public void manifestIsNeverWrittenInsideTheSealedContentOrOverAnother() throws IOException
    {
        SealManifest manifest = ContentSeal.createManifest(sealedDirectory, "guid-1", "/data/results", "tester", new Date());

        assertThrows(IOException.class, () -> ContentSeal.writeManifest(manifest, new File(sealedDirectory, "run1/seal.json"), sealedDirectory));
        assertFalse(new File(sealedDirectory, "run1/seal.json").exists());

        ContentSeal.writeManifest(manifest, manifestFile, sealedDirectory);

        assertThrows(IOException.class, () -> ContentSeal.writeManifest(manifest, manifestFile, sealedDirectory));
    }


    @Test
    public void sealedFileIsVerifiedWhereItIs() throws IOException
    {
        File         file        = new File(sealedDirectory, "summary.csv");
        File         fileSeal    = workDirectory.resolve("seals").resolve("summary.seal.json").toFile();
        SealManifest manifest    = ContentSeal.createManifest(file, "guid-2", "/data/results/summary.csv", "tester", new Date());
        String       fingerprint = ContentSeal.writeManifest(manifest, fileSeal, file);

        assertEquals(manifest.memberCount(), 1L);
        assertEquals(manifest.members().get(0).path(), "summary.csv");
        assertEquals(ContentSeal.verify(file, fileSeal, fingerprint, SealVerificationLevel.FULL).getStatus(), SealStatus.INTACT);

        Files.writeString(file.toPath(), "case,pressure\n1,555.5\n");

        SealVerification full = ContentSeal.verify(file, fileSeal, fingerprint, SealVerificationLevel.FULL);

        assertEquals(full.getStatus(), SealStatus.CHANGED);
        assertEquals(full.getChangedMembers(), List.of("summary.csv"));
        assertTrue(full.getAddedMembers().isEmpty());

        Files.delete(file.toPath());

        assertEquals(ContentSeal.verify(file, fileSeal, fingerprint, SealVerificationLevel.QUICK).getStatus(), SealStatus.MISSING_MEMBERS);
    }


    @Test
    public void verificationLevelComesFromTheRequestParameter()
    {
        assertEquals(SealVerificationLevel.fromRequestParameter(null), SealVerificationLevel.QUICK);
        assertEquals(SealVerificationLevel.fromRequestParameter(" full "), SealVerificationLevel.FULL);
        assertEquals(SealVerificationLevel.fromRequestParameter("NONE"), SealVerificationLevel.NONE);
        assertEquals(SealVerificationLevel.fromRequestParameter("thorough"), SealVerificationLevel.QUICK);
    }


    @Test
    public void sealedContentIsLocatedBeneathTheSurveyedDirectory()
    {
        File localRoot = new File("/mnt/site-a/campaign");

        assertEquals(SealProcessor.getLocalFile("/data/campaign", localRoot, "/data/campaign"), localRoot);
        assertEquals(SealProcessor.getLocalFile("/data/campaign/run1/results", localRoot, "/data/campaign/"), new File(localRoot, "run1/results"));
        assertNull(SealProcessor.getLocalFile("/data/campaign-2/run1", localRoot, "/data/campaign"));
        assertNull(SealProcessor.getLocalFile("/data/campaign/../other", localRoot, "/data/campaign"));
        assertNull(SealProcessor.getLocalFile("/elsewhere/run1", localRoot, "/data/campaign"));
        assertNull(SealProcessor.getLocalFile(null, localRoot, "/data/campaign"));
    }


    @Test
    public void onlyTheFirstMembersAreNamed()
    {
        List<String> members = new ArrayList<>();

        for (int i = 0; i < SealProcessor.MAX_MEMBERS_NAMED + 50; i++)
        {
            members.add("file" + i + ".dat");
        }

        StringBuilder json = new StringBuilder("{\"a\":1");

        SealProcessor.appendMembers(json, "changedMembers", members);
        SealProcessor.appendMembers(json, "quoted", List.of("odd\"name\\here"));

        String text = json.append("}").toString();

        assertTrue(text.contains("\"file" + (SealProcessor.MAX_MEMBERS_NAMED - 1) + ".dat\""));
        assertFalse(text.contains("\"file" + SealProcessor.MAX_MEMBERS_NAMED + ".dat\""));
        assertTrue(text.contains("\"quoted\":[\"odd\\\"name\\\\here\"]"));
    }
}
