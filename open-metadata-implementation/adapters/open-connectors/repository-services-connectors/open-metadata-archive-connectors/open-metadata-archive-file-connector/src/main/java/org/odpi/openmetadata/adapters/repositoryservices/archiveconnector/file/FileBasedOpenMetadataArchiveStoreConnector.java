/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.repositoryservices.archiveconnector.file;

import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.ObjectReader;
import com.fasterxml.jackson.databind.ObjectWriter;
import org.odpi.openmetadata.adapters.repositoryservices.archiveconnector.file.ffdc.FileBasedOpenMetadataArchiveStoreConnectorAuditCode;
import org.odpi.openmetadata.adapters.repositoryservices.archiveconnector.file.ffdc.FileBasedOpenMetadataArchiveStoreConnectorErrorCode;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.apache.commons.io.FileUtils;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Endpoint;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.OpenMetadataArchiveStoreConnector;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.properties.OpenMetadataArchive;
import org.odpi.openmetadata.repositoryservices.ffdc.exception.RepositoryErrorException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * FileBasedOpenMetadataArchiveStoreConnector provides a connector that can read and write an Open Metadata Archive
 * file coded in JSON.  The archive is written gzip-compressed, which keeps the content packs far below the file size
 * limits of source repositories such as GitHub.  When reading, it checks the first bytes of the file for the gzip
 * signature, so archives written as plain JSON (by older releases, or by hand or by scripts) are still read.
 */
public class FileBasedOpenMetadataArchiveStoreConnector extends OpenMetadataArchiveStoreConnector
{
    /**
     * This is the default name of the open metadata archive file that is used if there is no file name in the connection.
     */
    private static final String defaultFilename = "open.metadata.omarchive";

    /**
     * Variables used in writing to the file.
     */
    private String archiveStoreName = null;

    /**
     * Variables used for logging and debug.
     */
    private static final Logger log = LoggerFactory.getLogger(FileBasedOpenMetadataArchiveStoreConnector.class);
    /*
     * Properties are written in alphabetical order, and map entries in key order, so that writing the same archive
     * contents always produces the same file.  Without this, Jackson takes the order of properties found through
     * getters (such as TypeDefAttribute.isIndexable()) from Java reflection, which may differ from one run of the
     * JVM to the next, and a content pack rebuilt with no changes could still come out different.
     */
    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builder()
                                                                .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
                                                                .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                                                                .build();
    private static final ObjectWriter OBJECT_WRITER = OBJECT_MAPPER.writer();
    private static final ObjectReader OBJECT_READER = OBJECT_MAPPER.reader();


    /**
     * Default constructor
     */
    public FileBasedOpenMetadataArchiveStoreConnector()
    {
    }


    /**
     * Retrieve the archive store information from the endpoint.
     *
     * @param connectorInstanceId   unique id for the connector instance   useful for messages etc
     * @param connectionDetails   POJO for the configuration used to create the connector.
     * @throws ConnectorCheckedException  a problem within the connector.
     */
    @Override
    public void initialize(String     connectorInstanceId,
                           Connection connectionDetails) throws ConnectorCheckedException
    {
        super.initialize(connectorInstanceId, connectionDetails);

        Endpoint endpoint = connectionDetails.getEndpoint();

        if (endpoint != null)
        {
            archiveStoreName = endpoint.getNetworkAddress();
        }

        if (archiveStoreName == null)
        {
            archiveStoreName = defaultFilename;
        }
    }


    /**
     * Return the contents of the archive.
     *
     * @return OpenMetadataArchive object
     * @throws RepositoryErrorException a problem accessing the archive
     */
    @Override
    public OpenMetadataArchive getArchiveContents() throws RepositoryErrorException
    {
        final String methodName = "getArchiveContents";

        File                archiveStoreFile     = new File(archiveStoreName);
        OpenMetadataArchive newOpenMetadataArchive;

        try
        {
            log.debug("Retrieving open metadata archive from file");

            final String actionDescription = "Opening open metadata archive";

            logRecord(actionDescription,
                      FileBasedOpenMetadataArchiveStoreConnectorAuditCode.OPENING_FILE.getMessageDefinition(archiveStoreName));

            try (InputStream archiveStream = openArchiveFile(archiveStoreFile))
            {
                newOpenMetadataArchive = OBJECT_READER.readValue(archiveStream, OpenMetadataArchive.class);
            }
        }
        catch (IOException ioException)
        {
            /*
             * The archive file is not found, create an empty one ...
             */
            logExceptionRecord(methodName,
                               FileBasedOpenMetadataArchiveStoreConnectorAuditCode.BAD_FILE.getMessageDefinition(archiveStoreName,
                                                                                                                 ioException.getClass().getName(),
                                                                                                                 ioException.getMessage()),
                               ioException);


            log.error("Error opening archive", ioException);

            throw new RepositoryErrorException(FileBasedOpenMetadataArchiveStoreConnectorErrorCode.BAD_FILE.getMessageDefinition(archiveStoreName,
                                                                                                                                 ioException.getClass().getName(),
                                                                                                                                 ioException.getMessage()),
                                               this.getClass().getName(),
                                               methodName);
        }

        return newOpenMetadataArchive;
    }


    /**
     * Set new contents into the archive.  This overrides any content previously stored.
     *
     * @param archiveContents   OpenMetadataArchive object
     */
    @Override
    public void setArchiveContents(OpenMetadataArchive   archiveContents)
    {
        File    archiveStoreFile = new File(archiveStoreName);

        try
        {
            log.debug("Writing open metadata archive store properties: " + archiveContents);

            if (archiveContents == null)
            {
                archiveStoreFile.delete();
            }
            else
            {
                /*
                 * GZIPOutputStream writes a zero modification time into the gzip header, so the same contents
                 * always produce the same file.
                 */
                try (OutputStream archiveStream = new GZIPOutputStream(FileUtils.openOutputStream(archiveStoreFile)))
                {
                    OBJECT_WRITER.writeValue(archiveStream, archiveContents);
                }
            }
        }
        catch (IOException   ioException)
        {
            log.error("Unable to write open metadata archive " + archiveStoreName, ioException);
        }
    }


    /**
     * Open an archive file for reading.  A gzip-compressed archive is decompressed as it is read; any other file
     * is returned as it is, so archives stored as plain JSON can still be read.
     *
     * @param archiveFile archive file
     * @return stream of the archive's JSON
     * @throws IOException the file could not be opened
     */
    public static InputStream openArchiveFile(File archiveFile) throws IOException
    {
        InputStream archiveStream = new BufferedInputStream(Files.newInputStream(archiveFile.toPath()));

        try
        {
            archiveStream.mark(2);

            int firstByte  = archiveStream.read();
            int secondByte = archiveStream.read();

            archiveStream.reset();

            if ((firstByte == (GZIPInputStream.GZIP_MAGIC & 0xff)) && (secondByte == (GZIPInputStream.GZIP_MAGIC >> 8)))
            {
                return new GZIPInputStream(archiveStream);
            }

            return archiveStream;
        }
        catch (IOException ioException)
        {
            archiveStream.close();
            throw ioException;
        }
    }


    /**
     * Return the JSON contents of an archive as they are written to its file, before compression.
     *
     * @param archiveContents archive
     * @return JSON
     * @throws IOException the archive could not be converted
     */
    static String getArchiveFileContents(OpenMetadataArchive archiveContents) throws IOException
    {
        return OBJECT_WRITER.writeValueAsString(archiveContents);
    }


    /**
     * Indicates that the connector is completely configured and can begin processing.
     *
     * @throws ConnectorCheckedException the connector detected a problem.
     * @throws UserNotAuthorizedException the connector was disconnected before/during start
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        super.start();
    }


    /**
     * Free up any resources held since the connector is no longer needed.
     *
     * @throws ConnectorCheckedException the connector detected a problem.
     */
    @Override
    public  void disconnect() throws ConnectorCheckedException
    {
        super.disconnect();

        log.debug("Closing Config Store.");
    }
}
