/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * Tests the reading of the structure of an HDF5 file.  The files are written by HDF5FixtureBuilder.
 */
public class HDF5ExtractorTest
{
    private static final long BUDGET = 1024L * 1024L;


    /**
     * Write a file in the original layout: /temperature (float64, 4 x 3, units=K) and /results/pressure
     * (int32, 10), with the attribute title on the root group.
     *
     * @return bytes
     */
    private byte[] originalLayoutFile()
    {
        HDF5FixtureBuilder builder = new HDF5FixtureBuilder(0, 96);

        long temperature = builder.objectHeaderV1(List.of(
                HDF5FixtureBuilder.messageV1(0x01, HDF5FixtureBuilder.dataspaceV1(4, 3)),
                HDF5FixtureBuilder.messageV1(0x03, HDF5FixtureBuilder.floatType(8)),
                HDF5FixtureBuilder.messageV1(0x0C, HDF5FixtureBuilder.attributeV1("units",
                                                                                 HDF5FixtureBuilder.stringType(2),
                                                                                 HDF5FixtureBuilder.dataspaceV1(),
                                                                                 "K\0".getBytes(StandardCharsets.US_ASCII)))));

        long pressure = builder.objectHeaderV1(List.of(
                HDF5FixtureBuilder.messageV1(0x01, HDF5FixtureBuilder.dataspaceV1(10)),
                HDF5FixtureBuilder.messageV1(0x03, HDF5FixtureBuilder.integerType(4, true))));

        Map<String, Long> resultsChildren = new LinkedHashMap<>();

        resultsChildren.put("pressure", pressure);

        long results = builder.objectHeaderV1(List.of(
                HDF5FixtureBuilder.messageV1(0x11, builder.symbolTable(resultsChildren)),
                HDF5FixtureBuilder.messageV1(0x0C, HDF5FixtureBuilder.attributeV1("iterations",
                                                                                 HDF5FixtureBuilder.integerType(4, true),
                                                                                 HDF5FixtureBuilder.dataspaceV1(2),
                                                                                 ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putInt(100).putInt(250).array()))));

        Map<String, Long> rootChildren = new LinkedHashMap<>();

        rootChildren.put("results", results);
        rootChildren.put("temperature", temperature);

        long root = builder.objectHeaderV1(List.of(
                HDF5FixtureBuilder.messageV1(0x11, builder.symbolTable(rootChildren)),
                HDF5FixtureBuilder.messageV1(0x0C, HDF5FixtureBuilder.attributeV1("title",
                                                                                 HDF5FixtureBuilder.stringType(12),
                                                                                 HDF5FixtureBuilder.dataspaceV1(),
                                                                                 "Cavity flow\0".getBytes(StandardCharsets.US_ASCII)))));

        builder.writeSuperblockV0(root);

        return builder.getBytes();
    }


    /**
     * Write a file in the later layout, after a 512 byte user block: /velocity (float32, 100 x 3, with the
     * attribute step = 7), a soft link /latest to it, and the attribute solver on the root group.  The links
     * of the root group are in a continuation block.
     *
     * @return bytes
     */
    private byte[] laterLayoutFile()
    {
        HDF5FixtureBuilder builder = new HDF5FixtureBuilder(512, 48);

        long velocity = builder.objectHeaderV2(List.of(
                HDF5FixtureBuilder.messageV2(0x01, HDF5FixtureBuilder.dataspaceV2(100, 3)),
                HDF5FixtureBuilder.messageV2(0x03, HDF5FixtureBuilder.floatType(4)),
                HDF5FixtureBuilder.messageV2(0x0C, HDF5FixtureBuilder.attributeV3("step",
                                                                                 HDF5FixtureBuilder.integerType(8, false),
                                                                                 HDF5FixtureBuilder.dataspaceV2(),
                                                                                 ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN).putLong(7L).array()))));

        byte[] continuation = builder.continuationV2(List.of(
                HDF5FixtureBuilder.messageV2(0x06, HDF5FixtureBuilder.hardLink("velocity", velocity)),
                HDF5FixtureBuilder.messageV2(0x06, HDF5FixtureBuilder.softLink("latest", "/velocity"))));

        long root = builder.objectHeaderV2(List.of(
                HDF5FixtureBuilder.messageV2(0x0C, HDF5FixtureBuilder.attributeV3("solver",
                                                                                 HDF5FixtureBuilder.stringType(8),
                                                                                 HDF5FixtureBuilder.dataspaceV2(),
                                                                                 "simpleFo".getBytes(StandardCharsets.US_ASCII))),
                continuation));

        builder.writeSuperblockV2(root);

        return builder.getBytes();
    }


    private File writeFile(String name,
                           byte[] content) throws IOException
    {
        File directory = Files.createTempDirectory("hdf5-test").toFile();
        File file      = new File(directory, name);

        Files.write(file.toPath(), content);

        directory.deleteOnExit();
        file.deleteOnExit();

        return file;
    }


    private FormatMetadata.Field getField(FormatMetadata metadata,
                                          String         name)
    {
        for (FormatMetadata.Field field : metadata.fields)
        {
            if (name.equals(field.name))
            {
                return field;
            }
        }

        return null;
    }


    @Test
    public void testOriginalLayout() throws IOException
    {
        FormatMetadata metadata = new HDF5Extractor().extract(writeFile("cavity.h5", originalLayoutFile()), BUDGET);

        assertNotNull(metadata);
        assertEquals(metadata.formatName, "HDF5");
        assertEquals(metadata.formatVersion, "superblock version 0");
        assertTrue(metadata.notes.isEmpty(), metadata.notes.toString());
        assertFalse(metadata.truncated);
        assertEquals(metadata.properties.get("attribute.title"), "Cavity flow");
        assertEquals(metadata.properties.get("groupCount"), "2");
        assertEquals(metadata.properties.get("dataSetCount"), "2");

        assertEquals(metadata.fieldCount, 2L);

        FormatMetadata.Field temperature = getField(metadata, "temperature");

        assertNotNull(temperature);
        assertEquals(temperature.container, "/");
        assertEquals(temperature.dataType, "float64");
        assertEquals(temperature.shape, "(4, 3)");
        assertEquals(temperature.description, "units=K");

        FormatMetadata.Field pressure = getField(metadata, "pressure");

        assertNotNull(pressure);
        assertEquals(pressure.container, "/results");
        assertEquals(pressure.dataType, "int32");
        assertEquals(pressure.shape, "(10)");
        assertNull(pressure.description);

        assertEquals(metadata.memberCount, 1L);
        assertEquals(metadata.members.get(0).path, "/results");
        assertEquals(metadata.members.get(0).type, "group");
        assertEquals(metadata.members.get(0).description, "iterations=[100, 250]");
        assertTrue(metadata.bytesRead > 0L);
    }


    @Test
    public void testLaterLayoutWithUserBlock() throws IOException
    {
        FormatMetadata metadata = new HDF5Extractor().extract(writeFile("flow.hdf5", laterLayoutFile()), BUDGET);

        assertNotNull(metadata);
        assertEquals(metadata.formatVersion, "superblock version 2");
        assertTrue(metadata.notes.isEmpty(), metadata.notes.toString());
        assertEquals(metadata.properties.get("attribute.solver"), "simpleFo");
        assertEquals(metadata.properties.get("groupCount"), "1");
        assertEquals(metadata.properties.get("dataSetCount"), "1");

        FormatMetadata.Field velocity = getField(metadata, "velocity");

        assertNotNull(velocity);
        assertEquals(velocity.container, "/");
        assertEquals(velocity.dataType, "float32");
        assertEquals(velocity.shape, "(100, 3)");
        assertEquals(velocity.description, "step=7");

        assertEquals(metadata.memberCount, 1L);
        assertEquals(metadata.members.get(0).path, "/latest");
        assertEquals(metadata.members.get(0).type, "soft link");
        assertEquals(metadata.members.get(0).description, "/velocity");
    }


    @Test
    public void testByteBudgetStopsTheRead() throws IOException
    {
        File           file     = writeFile("cavity.h5", originalLayoutFile());
        FormatMetadata metadata = new HDF5Extractor().extract(file, 400L);

        assertNotNull(metadata);
        assertTrue(metadata.truncated);
        assertEquals(metadata.notes.size(), 1);
        assertTrue(metadata.notes.get(0).contains("byte budget"), metadata.notes.get(0));
        assertTrue(metadata.bytesRead <= 400L);
        assertTrue(metadata.fieldCount < 2L);
    }


    @Test
    public void testFileThatIsNotHDF5() throws IOException
    {
        assertNull(new HDF5Extractor().extract(writeFile("flow.h5", "This is not an HDF5 file.".getBytes(StandardCharsets.US_ASCII)), BUDGET));
        assertNull(new HDF5Extractor().extract(writeFile("empty.h5", new byte[0]), BUDGET));
    }


    @Test
    public void testDamagedFileIsReportedNotThrown() throws IOException
    {
        byte[] content = originalLayoutFile();

        /*
         * Cut the file short, so that the root group points beyond the end of the file.
         */
        byte[] damaged = new byte[200];

        System.arraycopy(content, 0, damaged, 0, damaged.length);

        FormatMetadata metadata = FormatExtractors.extract(writeFile("damaged.h5", damaged), BUDGET);

        assertNotNull(metadata);
        assertTrue(metadata.truncated);
        assertEquals(metadata.notes.size(), 1);
        assertTrue(metadata.notes.get(0).contains("was not read as HDF5"), metadata.notes.get(0));
    }
}
