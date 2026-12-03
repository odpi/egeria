/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * Tests the format extractors for manifests and for the scientific formats that are text.
 */
public class FormatExtractorsTest
{
    private static final long BUDGET = 1024L * 1024L;

    private File directory;


    @BeforeClass
    public void setUp() throws IOException
    {
        directory = Files.createTempDirectory("format-extractors-test").toFile();
    }


    private File write(String relativePath,
                       String content) throws IOException
    {
        File file = new File(directory, relativePath);

        Files.createDirectories(file.getParentFile().toPath());
        Files.writeString(file.toPath(), content, StandardCharsets.UTF_8);

        return file;
    }


    private FormatMetadata extract(String relativePath,
                                   String content) throws IOException
    {
        FormatMetadata metadata = FormatExtractors.extract(write(relativePath, content), BUDGET);

        if (System.getProperty("showFormatMetadata") != null)
        {
            System.out.println(new ObjectMapper().writerWithDefaultPrettyPrinter().writeValueAsString(metadata));
        }

        return metadata;
    }


    private FormatMetadata.Field getField(FormatMetadata metadata,
                                          String         container,
                                          String         name)
    {
        for (FormatMetadata.Field field : metadata.fields)
        {
            if ((name.equals(field.name)) && ((container == null) || (container.equals(field.container))))
            {
                return field;
            }
        }

        return null;
    }


    private FormatMetadata.Member getMember(FormatMetadata metadata,
                                            String         path)
    {
        for (FormatMetadata.Member member : metadata.members)
        {
            if (path.equals(member.path))
            {
                return member;
            }
        }

        return null;
    }


    @Test
    public void testROCrate() throws IOException
    {
        FormatMetadata metadata = extract("crate/ro-crate-metadata.json", """
                {
                  "@context": "https://w3id.org/ro/crate/1.1/context",
                  "@graph": [
                    {"@id": "ro-crate-metadata.json", "@type": "CreativeWork",
                     "conformsTo": {"@id": "https://w3id.org/ro/crate/1.1"}, "about": {"@id": "./"}},
                    {"@id": "./", "@type": "Dataset", "name": "Wing loads campaign",
                     "description": "Loads for the wing at cruise.", "datePublished": "2026-11-01",
                     "license": {"@id": "https://creativecommons.org/licenses/by/4.0/"},
                     "author": [{"@id": "#alice"}], "keywords": ["CFD", "wing"],
                     "hasPart": [{"@id": "loads.csv"}, {"@id": "mesh/"}]},
                    {"@id": "loads.csv", "@type": "File", "name": "Loads table", "encodingFormat": "text/csv"},
                    {"@id": "mesh/", "@type": "Dataset", "name": "Mesh"},
                    {"@id": "#alice", "@type": "Person", "name": "Alice Example"}
                  ]
                }
                """);

        assertNotNull(metadata);
        assertEquals(metadata.formatName, "RO-Crate");
        assertEquals(metadata.formatVersion, "https://w3id.org/ro/crate/1.1");
        assertEquals(metadata.title, "Wing loads campaign");
        assertEquals(metadata.description, "Loads for the wing at cruise.");
        assertEquals(metadata.properties.get("author"), "Alice Example");
        assertEquals(metadata.properties.get("keywords"), "CFD, wing");
        assertEquals(metadata.properties.get("license"), "https://creativecommons.org/licenses/by/4.0/");
        assertEquals(metadata.properties.get("entityCount.Dataset"), "2");
        assertEquals(metadata.memberCount, 2L);
        assertEquals(getMember(metadata, "loads.csv").description, "Loads table");
        assertTrue(getMember(metadata, "loads.csv").type.contains("text/csv"));
        assertTrue(metadata.notes.isEmpty(), metadata.notes.toString());
    }


    @Test
    public void testFrictionlessDataPackage() throws IOException
    {
        FormatMetadata metadata = extract("package/datapackage.json", """
                {
                  "name": "tensile-tests", "title": "Tensile tests", "version": "1.2.0",
                  "licenses": [{"name": "CC-BY-4.0"}],
                  "resources": [
                    {"name": "specimens", "path": "specimens.csv", "format": "csv",
                     "schema": {"primaryKey": "specimen_id",
                                "fields": [{"name": "specimen_id", "type": "string", "description": "Specimen"},
                                           {"name": "yield_strength", "type": "number"}]}},
                    {"name": "curves", "path": "curves.parquet"}
                  ]
                }
                """);

        assertNotNull(metadata);
        assertEquals(metadata.formatName, "Frictionless Data Package");
        assertEquals(metadata.title, "Tensile tests");
        assertEquals(metadata.properties.get("version"), "1.2.0");
        assertEquals(metadata.properties.get("license"), "CC-BY-4.0");
        assertEquals(metadata.properties.get("primaryKey.specimens"), "specimen_id");
        assertEquals(metadata.memberCount, 2L);
        assertNotNull(getMember(metadata, "specimens.csv"));
        assertEquals(metadata.fieldCount, 2L);
        assertEquals(getField(metadata, "specimens", "yield_strength").dataType, "number");
        assertEquals(getField(metadata, "specimens", "specimen_id").description, "Specimen");
    }


    @Test
    public void testDVCPipeline() throws IOException
    {
        FormatMetadata metadata = extract("dvc/dvc.yaml", """
                stages:
                  mesh:
                    cmd: python mesh.py --size 0.1
                    deps:
                      - geometry/wing.step
                      - mesh.py
                    outs:
                      - mesh/wing.msh
                  solve:
                    cmd: ccx wing
                    deps:
                      - mesh/wing.msh
                    params:
                      - solver.tolerance
                    outs:
                      - results/wing.frd
                    metrics:
                      - results/metrics.json:
                          cache: false
                """);

        assertNotNull(metadata);
        assertEquals(metadata.formatName, "DVC");
        assertEquals(metadata.properties.get("stageCount"), "2");
        assertEquals(metadata.properties.get("stage.mesh.cmd"), "python mesh.py --size 0.1");
        assertEquals(metadata.properties.get("stage.solve.params"), "solver.tolerance");
        assertNotNull(getMember(metadata, "geometry/wing.step"));
        assertNotNull(getMember(metadata, "results/wing.frd"));
        assertNotNull(getMember(metadata, "results/metrics.json"));
        assertTrue(metadata.notes.isEmpty(), metadata.notes.toString());
    }


    @Test
    public void testDVCLockAndPointerFiles() throws IOException
    {
        FormatMetadata lock = extract("dvc/dvc.lock", """
                schema: '2.0'
                stages:
                  mesh:
                    cmd: python mesh.py
                    outs:
                    - path: mesh/wing.msh
                      hash: md5
                      md5: 0123456789abcdef0123456789abcdef
                      size: 1048576
                """);

        assertNotNull(lock);
        assertEquals(lock.properties.get("schema"), "2.0");
        assertNotNull(getMember(lock, "mesh/wing.msh"));
        assertTrue(getMember(lock, "mesh/wing.msh").description.contains("0123456789abcdef0123456789abcdef"));

        FormatMetadata pointer = extract("dvc/raw.dvc", """
                outs:
                - md5: fedcba9876543210fedcba9876543210.dir
                  size: 2048
                  nfiles: 12
                  path: raw
                """);

        assertNotNull(pointer);
        assertNotNull(getMember(pointer, "raw"));
        assertTrue(getMember(pointer, "raw").description.contains("nfiles=12"), getMember(pointer, "raw").description);
    }


    @Test
    public void testKedroCatalog() throws IOException
    {
        FormatMetadata metadata = extract("kedro/conf/base/catalog.yml", """
                # the data sets of the project
                _csv: &csv
                  type: pandas.CSVDataset

                loads:
                  type: pandas.CSVDataset
                  filepath: data/01_raw/loads.csv
                  load_args:
                    sep: ";"

                model:
                  type: pickle.PickleDataset
                  filepath: data/06_models/model.pkl
                  versioned: true

                "{name}_report":
                  type: json.JSONDataset
                  filepath: data/08_reporting/{name}.json
                """);

        assertNotNull(metadata);
        assertEquals(metadata.formatName, "Kedro Data Catalog");
        assertNotNull(getMember(metadata, "data/01_raw/loads.csv"));
        assertNotNull(getMember(metadata, "data/06_models/model.pkl"));
        assertTrue(Integer.parseInt(metadata.properties.get("dataSetCount")) >= 2);
        assertEquals(metadata.properties.get("templateCount"), "1");

        /*
         * A YAML file called catalog that does not declare data sets is not a Kedro catalog.
         */
        assertNull(extract("other/catalog.yaml", """
                products:
                  - name: widget
                    price: 3
                """));
    }


    @Test
    public void testDefineXML() throws IOException
    {
        FormatMetadata metadata = extract("cdisc/define.xml", """
                <?xml version="1.0" encoding="UTF-8"?>
                <ODM xmlns="http://www.cdisc.org/ns/odm/v1.3" xmlns:def="http://www.cdisc.org/ns/def/v2.0"
                     xmlns:xlink="http://www.w3.org/1999/xlink" ODMVersion="1.3.2" FileOID="DEF.STUDY1"
                     CreationDateTime="2026-10-01T09:00:00" Originator="Example CRO">
                  <Study OID="STUDY1">
                    <GlobalVariables>
                      <StudyName>STUDY1</StudyName>
                      <StudyDescription>A study of something</StudyDescription>
                      <ProtocolName>PROT-1</ProtocolName>
                    </GlobalVariables>
                    <MetaDataVersion OID="MDV.1" Name="Study 1 SDTM" def:DefineVersion="2.0.0"
                                     def:StandardName="SDTM-IG" def:StandardVersion="3.2">
                      <ItemGroupDef OID="IG.DM" Name="DM" Repeating="No" Purpose="Tabulation" def:Structure="One record per subject">
                        <Description><TranslatedText>Demographics</TranslatedText></Description>
                        <ItemRef ItemOID="IT.DM.USUBJID" OrderNumber="1" Mandatory="Yes" KeySequence="1"/>
                        <ItemRef ItemOID="IT.DM.AGE" OrderNumber="2" Mandatory="No"/>
                        <def:leaf ID="LF.DM" xlink:href="dm.xpt"><def:title>dm.xpt</def:title></def:leaf>
                      </ItemGroupDef>
                      <ItemDef OID="IT.DM.USUBJID" Name="USUBJID" DataType="text" Length="20">
                        <Description><TranslatedText>Unique Subject Identifier</TranslatedText></Description>
                      </ItemDef>
                      <ItemDef OID="IT.DM.AGE" Name="AGE" DataType="integer" Length="3">
                        <Description><TranslatedText>Age</TranslatedText></Description>
                      </ItemDef>
                    </MetaDataVersion>
                  </Study>
                </ODM>
                """);

        assertNotNull(metadata);
        assertEquals(metadata.formatName, "CDISC Define-XML");
        assertEquals(metadata.formatVersion, "2.0.0");
        assertEquals(metadata.title, "STUDY1");
        assertEquals(metadata.properties.get("standardName"), "SDTM-IG");
        assertEquals(metadata.properties.get("originator"), "Example CRO");
        assertEquals(metadata.memberCount, 1L);
        assertNotNull(getMember(metadata, "dm.xpt"));
        assertEquals(metadata.fieldCount, 2L);
        assertEquals(getField(metadata, "DM", "AGE").dataType, "integer");
        assertTrue(getField(metadata, "DM", "USUBJID").description.contains("Unique Subject Identifier"));

        /*
         * An XML file called define that is not an ODM document is not Define-XML.
         */
        assertNull(extract("other/define-things.xml", "<things><thing/></things>"));
    }


    @Test
    public void testXMLEntitiesAreNotResolved() throws IOException
    {
        File secret = write("cdisc2/secret.txt", "TOP-SECRET");

        FormatMetadata metadata = extract("cdisc2/define.xml",
                                          "<?xml version=\"1.0\"?>\n" +
                                          "<!DOCTYPE ODM [<!ENTITY leak SYSTEM \"" + secret.toURI() + "\">]>\n" +
                                          "<ODM xmlns=\"http://www.cdisc.org/ns/odm/v1.3\" Originator=\"x\"><Study OID=\"S\"><GlobalVariables>" +
                                          "<StudyName>&leak;</StudyName></GlobalVariables></Study></ODM>");

        assertTrue((metadata == null) || (metadata.title == null) || (! metadata.title.contains("TOP-SECRET")));
    }


    @Test
    public void testZarrVersion2Store() throws IOException
    {
        write("store.zarr/.zgroup", "{\"zarr_format\": 2}");
        write("store.zarr/.zattrs", "{\"title\": \"Sea surface temperature\", \"Conventions\": \"CF-1.8\"}");
        write("store.zarr/sst/.zarray", """
                {"zarr_format": 2, "shape": [365, 180, 360], "chunks": [30, 180, 360], "dtype": "<f4",
                 "compressor": {"id": "blosc", "cname": "zstd"}, "fill_value": "NaN", "order": "C", "filters": null}
                """);
        write("store.zarr/time/.zarray", """
                {"zarr_format": 2, "shape": [365], "chunks": [365], "dtype": "<i8", "compressor": null, "fill_value": 0, "order": "C"}
                """);

        /*
         * Whichever metadata file is supplied, the whole store is described.
         */
        for (String fileName : List.of(".zgroup", ".zattrs"))
        {
            FormatMetadata metadata = FormatExtractors.extract(new File(directory, "store.zarr/" + fileName), BUDGET);

            assertNotNull(metadata);
            assertEquals(metadata.formatName, "Zarr");
            assertEquals(metadata.formatVersion, "2");
            assertEquals(metadata.sourceFile, ".zgroup");
            assertEquals(metadata.properties.get("attribute.title"), "Sea surface temperature");
            assertEquals(metadata.fieldCount, 2L);
            assertEquals(getField(metadata, null, "sst").dataType, "<f4");
            assertTrue(getField(metadata, null, "sst").shape.contains("365"), getField(metadata, null, "sst").shape);
            assertNotNull(getField(metadata, null, "time"));
        }

        List<File> files = FormatExtractors.findFiles(new File(directory, "store.zarr"), 2, 12);

        assertEquals(files.size(), 1, files.toString());
    }


    @Test
    public void testZarrConsolidatedAndVersion3() throws IOException
    {
        FormatMetadata consolidated = extract("consolidated.zarr/.zmetadata", """
                {"zarr_consolidated_format": 1,
                 "metadata": {
                   ".zgroup": {"zarr_format": 2},
                   ".zattrs": {"title": "Consolidated"},
                   "a/b/.zarray": {"shape": [10, 20], "chunks": [10, 20], "dtype": "<f8", "compressor": null}
                 }}
                """);

        assertNotNull(consolidated);
        assertEquals(consolidated.formatVersion, "2");
        assertEquals(consolidated.properties.get("attribute.title"), "Consolidated");
        assertEquals(consolidated.properties.get("consolidatedMetadata"), "true");
        assertEquals(getField(consolidated, "a", "b").dataType, "<f8");

        FormatMetadata versionThree = extract("v3.zarr/pressure/zarr.json", """
                {"zarr_format": 3, "node_type": "array", "shape": [100, 3], "data_type": "float32",
                 "chunk_grid": {"name": "regular", "configuration": {"chunk_shape": [50, 3]}},
                 "codecs": [{"name": "bytes"}, {"name": "zstd"}],
                 "attributes": {"units": "Pa"}}
                """);

        assertNotNull(versionThree);
        assertEquals(versionThree.formatVersion, "3");
        assertEquals(versionThree.properties.get("attribute.units"), "Pa");
        assertEquals(getField(versionThree, null, "pressure").dataType, "float32");
        assertTrue(getField(versionThree, null, "pressure").shape.contains("100"));
    }


    @Test
    public void testXDMF() throws IOException
    {
        FormatMetadata metadata = extract("xdmf/flow.xdmf", """
                <?xml version="1.0" ?>
                <!DOCTYPE Xdmf SYSTEM "Xdmf.dtd" []>
                <Xdmf Version="3.0">
                  <Domain>
                    <Grid Name="mesh" GridType="Uniform">
                      <Topology TopologyType="Tetrahedron" NumberOfElements="1200">
                        <DataItem Dimensions="1200 4" Format="HDF">flow.h5:/mesh/topology</DataItem>
                      </Topology>
                      <Geometry GeometryType="XYZ">
                        <DataItem Dimensions="400 3" Format="HDF">flow.h5:/mesh/geometry</DataItem>
                      </Geometry>
                      <Attribute Name="pressure" AttributeType="Scalar" Center="Node">
                        <DataItem Dimensions="400" Format="HDF">flow.h5:/pressure</DataItem>
                      </Attribute>
                    </Grid>
                  </Domain>
                </Xdmf>
                """);

        assertNotNull(metadata);
        assertEquals(metadata.formatName, "XDMF");
        assertEquals(metadata.formatVersion, "3.0");
        assertEquals(metadata.title, "mesh");
        assertEquals(metadata.properties.get("gridCount"), "1");
        assertEquals(getField(metadata, "mesh", "topology").dataType, "Tetrahedron");
        assertNotNull(getField(metadata, "mesh", "pressure"));
        assertNotNull(getMember(metadata, "flow.h5"));
    }


    @Test
    public void testSTEPHeader() throws IOException
    {
        FormatMetadata metadata = extract("cad/bracket.stp", """
                ISO-10303-21;
                HEADER;
                /* a comment with a ; in it */
                FILE_DESCRIPTION(('Bracket assembly; rev B'),'2;1');
                FILE_NAME('bracket.stp','2026-11-30T10:00:00',('A. Engineer'),('Coco Pharmaceuticals'),
                          'preprocessor 1.0','CAD system 5','');
                FILE_SCHEMA(('AP242_MANAGED_MODEL_BASED_3D_ENGINEERING_MIM_LF { 1 0 10303 442 1 1 4 }'));
                ENDSEC;
                DATA;
                #1=CARTESIAN_POINT('',(0.,0.,0.));
                ENDSEC;
                END-ISO-10303-21;
                """);

        assertNotNull(metadata);
        assertEquals(metadata.formatName, "STEP");
        assertEquals(metadata.title, "bracket.stp");
        assertEquals(metadata.description, "Bracket assembly; rev B");
        assertEquals(metadata.properties.get("implementationLevel"), "2;1");
        assertTrue(metadata.properties.get("fileSchema").startsWith("AP242_MANAGED_MODEL_BASED_3D_ENGINEERING_MIM_LF"));
        assertEquals(metadata.properties.get("applicationProtocol"), "AP242");
        assertTrue(metadata.notes.isEmpty(), metadata.notes.toString());

        assertEquals(STEPExtractor.getApplicationProtocol("AUTOMOTIVE_DESIGN { 1 0 10303 214 1 1 1 1 }"), "AP214");
        assertEquals(STEPExtractor.getApplicationProtocol("CONFIG_CONTROL_DESIGN"), "AP203");
        assertEquals(STEPExtractor.getApplicationProtocol("IFC4"), "IFC");

        assertNull(extract("cad/notstep.step", "solid cube\n facet normal 0 0 0\n"));
    }


    @Test
    public void testOpenFOAMDictionary() throws IOException
    {
        FormatMetadata metadata = extract("case/system/controlDict", """
                /*--------------------------------*- C++ -*----------------------------------*\\
                | OpenFOAM: The Open Source CFD Toolbox                                       |
                \\*---------------------------------------------------------------------------*/
                FoamFile
                {
                    version     2.0;
                    format      ascii;
                    class       dictionary;
                    object      controlDict;
                }
                // * * * * * * * //

                application     simpleFoam;
                startFrom       latestTime;
                endTime         500;  // iterations
                deltaT          1;
                writeFormat     "binary";

                functions
                {
                    forces
                    {
                        type    forces;
                        patches (wing);
                    }
                }

                libs ("libOpenFOAM.so");
                """);

        assertNotNull(metadata);
        assertEquals(metadata.formatName, "OpenFOAM Dictionary");
        assertEquals(metadata.formatVersion, "2.0");
        assertEquals(metadata.properties.get("FoamFile.class"), "dictionary");
        assertEquals(metadata.properties.get("FoamFile.object"), "controlDict");
        assertEquals(metadata.properties.get("application"), "simpleFoam");
        assertEquals(metadata.properties.get("endTime"), "500");
        assertEquals(metadata.properties.get("writeFormat"), "binary");
        assertEquals(metadata.properties.get("libs"), "(list)");
        assertFalse(metadata.properties.containsKey("functions.type"));

        FormatMetadata schemes = extract("case/system/fvSchemes", """
                FoamFile { version 2.0; format ascii; class dictionary; object fvSchemes; }
                ddtSchemes { default steadyState; }
                gradSchemes { default Gauss linear; }
                divSchemes
                {
                    default         none;
                    div(phi,U)      bounded Gauss linearUpwind grad(U);
                }
                """);

        assertNotNull(schemes);
        assertEquals(schemes.properties.get("ddtSchemes.default"), "steadyState");
        assertEquals(schemes.properties.get("gradSchemes.default"), "Gauss linear");

        assertNull(extract("notfoam/controlDict", "some other file\n"));
    }


    @Test
    public void testCalculiXDeck() throws IOException
    {
        FormatMetadata metadata = extract("ccx/beam.inp", """
                ** a cantilever beam
                *HEADING
                Cantilever beam under tip load
                *INCLUDE, INPUT=mesh.inp
                *NODE, NSET=Nall
                1, 0.0, 0.0, 0.0
                2, 1.0, 0.0, 0.0
                *ELEMENT, TYPE=C3D20R, ELSET=Eall
                1, 1, 2
                *MATERIAL, NAME=STEEL
                *ELASTIC
                210000., 0.3
                *SOLID SECTION, ELSET=Eall, MATERIAL=STEEL
                *STEP
                *STATIC
                *CLOAD
                2, 2, -100.
                *END STEP
                *STEP
                *FREQUENCY
                10
                *END STEP
                """);

        assertNotNull(metadata);
        assertEquals(metadata.formatName, "CalculiX Input Deck");
        assertEquals(metadata.title, "Cantilever beam under tip load");
        assertEquals(metadata.properties.get("materials"), "STEEL");
        assertEquals(metadata.properties.get("elementTypes"), "C3D20R");
        assertEquals(metadata.properties.get("procedures"), "STATIC, FREQUENCY");
        assertEquals(metadata.properties.get("keywordCount.STEP"), "2");
        assertEquals(metadata.properties.get("keywordCount.NODE"), "1");
        assertNotNull(getMember(metadata, "mesh.inp"));
        assertFalse(metadata.truncated);

        FormatMetadata limited = FormatExtractors.extract(new File(directory, "ccx/beam.inp"), 120L);

        assertNotNull(limited);
        assertTrue(limited.truncated);
        assertTrue(limited.bytesRead <= 120L);

        assertNull(extract("ccx/notes.inp", "just some text\nwith no keywords\n"));
    }


    @Test
    public void testFindFilesIsOrderedAndBounded() throws IOException
    {
        String foamHeader = "FoamFile { version 2.0; format ascii; class dictionary; }\n";

        write("foam/system/fvSolution", foamHeader);
        write("foam/system/controlDict", foamHeader);
        write("foam/constant/transportProperties", foamHeader);
        write("foam/0/U", foamHeader);
        write("foam/deep/a/b/c/controlDict", foamHeader);
        write("foam/dvc.yaml", "stages:\n");

        List<String> names = new ArrayList<>();

        for (File file : FormatExtractors.findFiles(new File(directory, "foam"), 2, 12))
        {
            names.add(new File(directory, "foam").toPath().relativize(file.toPath()).toString().replace(File.separatorChar, '/'));
        }

        assertEquals(names, List.of("dvc.yaml", "constant/transportProperties", "system/controlDict", "system/fvSolution"));

        assertEquals(FormatExtractors.findFiles(new File(directory, "foam"), 2, 2).size(), 2);
        assertTrue(FormatExtractors.findFiles(new File(directory, "missing"), 2, 12).isEmpty());
    }


    @Test
    public void testKPIValues() throws IOException
    {
        FormatMetadata metadata = extract("run7/kpis.json", """
                {
                  "title": "Run 7",
                  "description": "Key results of run 7",
                  "peak_stress": {"value": 212.5, "unit": "MPa", "description": "Peak von Mises stress"},
                  "iterations": 1200,
                  "converged": true,
                  "inlet": {"pressure": {"value": 101325, "units": "Pa"}, "label": "main"},
                  "metrics": [
                    {"name": "max_shear", "value": 12.2, "unit": "Pa"},
                    {"name": "no_value"}
                  ],
                  "history": [1, 2, 3]
                }
                """);

        assertNotNull(metadata);
        assertEquals(metadata.formatName, "KPI Values");
        assertEquals(metadata.title, "Run 7");
        assertEquals(metadata.properties.get("value.peak_stress"), "212.5");
        assertEquals(metadata.properties.get("unit.peak_stress"), "MPa");
        assertEquals(metadata.properties.get("value.iterations"), "1200");
        assertNull(metadata.properties.get("unit.iterations"));
        assertEquals(metadata.properties.get("value.converged"), "true");
        assertEquals(metadata.properties.get("value.inlet.pressure"), "101325");
        assertEquals(metadata.properties.get("unit.inlet.pressure"), "Pa");
        assertEquals(metadata.properties.get("value.inlet.label"), "main");
        assertEquals(metadata.properties.get("value.max_shear"), "12.2");
        assertEquals(metadata.properties.get("unit.max_shear"), "Pa");
        assertNull(metadata.properties.get("value.title"));
        assertNull(metadata.properties.get("value.no_value"));
        assertEquals(metadata.fieldCount, 6L);
        assertEquals(getField(metadata, null, "peak_stress").dataType, "number");
        assertEquals(getField(metadata, null, "iterations").dataType, "integer");
        assertEquals(getField(metadata, null, "converged").dataType, "boolean");

        /*
         * The values keep their names in the annotation, which is where the data contract evaluator reads them.
         */
        Map<String, String> resourceProperties = FormatAnnotationBuilder.getResourceProperties(metadata, null);

        assertEquals(resourceProperties.get("value.max_shear"), "12.2");
        assertEquals(resourceProperties.get("unit.max_shear"), "Pa");

        FormatMetadata listed = extract("run8/case.kpis.json", "[{\"kpi\": \"yield\", \"value\": 0.93}, {\"id\": \"mass\", \"value\": 4, \"uom\": \"kg\"}]");

        assertEquals(listed.properties.get("value.yield"), "0.93");
        assertEquals(listed.properties.get("unit.mass"), "kg");

        FormatMetadata empty = extract("run9/kpi.json", "{\"history\": [1, 2, 3]}");

        assertEquals(empty.fieldCount, 0L);
        assertFalse(empty.notes.isEmpty());

        assertTrue(FormatExtractors.accepts(new File(directory, "KPIs.json")));
        assertFalse(FormatExtractors.accepts(new File(directory, "results.json")));
    }


    @Test
    public void testUnknownAndUnreadableFiles()
    {
        assertNull(FormatExtractors.extract(new File(directory, "does-not-exist.h5"), BUDGET));
        assertNull(FormatExtractors.extract(null, BUDGET));
        assertFalse(FormatExtractors.accepts(new File(directory, "readme.txt")));
        assertTrue(FormatExtractors.accepts(new File(directory, "DataPackage.JSON")));
    }


    @Test
    public void testMalformedManifestIsReportedNotThrown() throws IOException
    {
        FormatMetadata metadata = extract("broken/datapackage.json", "{ \"name\": \"broken\", ");

        assertNotNull(metadata);
        assertFalse(metadata.notes.isEmpty());
        assertEquals(metadata.fieldCount, 0L);
    }


    @Test
    public void testResourcePropertiesAreBounded()
    {
        FormatMetadata metadata = new FormatMetadata();

        metadata.formatName = "Test";
        metadata.sourceFile = "/data/test.h5";
        metadata.title      = "A title";

        for (int i = 0; i < 500; i++)
        {
            metadata.addProperty("property" + i, "x".repeat(1000));
        }

        assertTrue(metadata.properties.size() <= 120);

        Map<String, String> resourceProperties = FormatAnnotationBuilder.getResourceProperties(metadata, Map.of("relativePath", "runs/1", "format", "overridden"));

        int size = 0;

        for (Map.Entry<String, String> resourceProperty : resourceProperties.entrySet())
        {
            size = size + resourceProperty.getKey().length() + resourceProperty.getValue().length();
        }

        assertTrue(size <= FormatAnnotationBuilder.MAX_RESOURCE_PROPERTIES_SIZE, "size is " + size);
        assertEquals(resourceProperties.get(FormatAnnotationBuilder.FORMAT_PROPERTY), "Test");
        assertEquals(resourceProperties.get(FormatAnnotationBuilder.SOURCE_FILE_PROPERTY), "/data/test.h5");
        assertEquals(resourceProperties.get(FormatAnnotationBuilder.TITLE_PROPERTY), "A title");
        assertEquals(resourceProperties.get("relativePath"), "runs/1");
    }
}
