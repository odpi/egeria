/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.repositoryservices.archiveconnector.file;

import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Endpoint;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.properties.OpenMetadataArchive;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.properties.OpenMetadataArchiveProperties;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Date;
import java.util.stream.Stream;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Archives are written gzip-compressed, so the content packs stay below the file size limits of source
 * repositories, and archives written as plain JSON - by earlier releases, by hand or by scripts - can still be read.
 */
public class ArchiveFileCompressionTest
{
    private static final String ARCHIVE_NAME = "Recipe Archive";

    private Path workingDirectory;


    @BeforeMethod
    public void createWorkingDirectory() throws Exception
    {
        workingDirectory = Files.createTempDirectory("archive-file-compression");
    }


    @AfterMethod
    public void removeWorkingDirectory() throws Exception
    {
        try (Stream<Path> paths = Files.walk(workingDirectory))
        {
            paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
        }
    }


    @Test
    public void testArchiveIsWrittenCompressedAndReadBack() throws Exception
    {
        Path archiveFile = workingDirectory.resolve("recipes.omarchive");

        this.getConnector(archiveFile).setArchiveContents(this.getArchive());

        byte[] contents = Files.readAllBytes(archiveFile);

        assertEquals(contents[0], (byte) 0x1f, "archive is not gzip-compressed");
        assertEquals(contents[1], (byte) 0x8b, "archive is not gzip-compressed");

        OpenMetadataArchive archive = this.getConnector(archiveFile).getArchiveContents();

        assertEquals(archive.getArchiveProperties().getArchiveName(), ARCHIVE_NAME);
    }


    @Test
    public void testPlainJSONArchiveIsStillRead() throws Exception
    {
        Path archiveFile = workingDirectory.resolve("plain.omarchive");

        Files.writeString(archiveFile,
                          FileBasedOpenMetadataArchiveStoreConnector.getArchiveFileContents(this.getArchive()),
                          StandardCharsets.UTF_8);

        OpenMetadataArchive archive = this.getConnector(archiveFile).getArchiveContents();

        assertEquals(archive.getArchiveProperties().getArchiveName(), ARCHIVE_NAME);
    }


    @Test
    public void testSameContentsProduceTheSameFile() throws Exception
    {
        Path firstFile  = workingDirectory.resolve("first.omarchive");
        Path secondFile = workingDirectory.resolve("second.omarchive");

        this.getConnector(firstFile).setArchiveContents(this.getArchive());
        Thread.sleep(1100);
        this.getConnector(secondFile).setArchiveContents(this.getArchive());

        assertEquals(Files.readAllBytes(secondFile), Files.readAllBytes(firstFile),
                     "a rebuilt archive with unchanged contents must not show as changed");
    }


    @Test
    public void testMissingParentDirectoryIsCreated() throws Exception
    {
        Path archiveFile = workingDirectory.resolve("packs").resolve("recipes.omarchive");

        this.getConnector(archiveFile).setArchiveContents(this.getArchive());

        assertTrue(Files.isRegularFile(archiveFile));
    }


    /**
     * Return a connector for the supplied archive file.
     *
     * @param archiveFile file to read or write
     * @return initialized connector
     * @throws Exception the connector could not be initialized
     */
    private FileBasedOpenMetadataArchiveStoreConnector getConnector(Path archiveFile) throws Exception
    {
        Endpoint endpoint = new Endpoint();

        endpoint.setNetworkAddress(archiveFile.toString());

        Connection connection = new Connection();

        connection.setEndpoint(endpoint);

        FileBasedOpenMetadataArchiveStoreConnector connector = new FileBasedOpenMetadataArchiveStoreConnector();

        connector.initialize("test-connector-instance", connection);

        return connector;
    }


    /**
     * Return a small archive.
     *
     * @return archive
     */
    private OpenMetadataArchive getArchive()
    {
        OpenMetadataArchiveProperties properties = new OpenMetadataArchiveProperties();

        properties.setArchiveGUID("recipe-archive-guid");
        properties.setArchiveName(ARCHIVE_NAME);
        properties.setArchiveDescription("Recipes for testing archive compression.");
        properties.setCreationDate(new Date(0));

        OpenMetadataArchive archive = new OpenMetadataArchive();

        archive.setArchiveProperties(properties);

        return archive;
    }
}
