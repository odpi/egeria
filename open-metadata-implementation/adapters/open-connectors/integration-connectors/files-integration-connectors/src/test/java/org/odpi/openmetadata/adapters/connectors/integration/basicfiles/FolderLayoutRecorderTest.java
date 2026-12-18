/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.integration.basicfiles;

import org.mockito.ArgumentCaptor;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ConnectorContextBase;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.DataValueClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.DataValueSpecificationClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.FolderLayoutClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.LineageClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.SchemaAttributeClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.SchemaTypeClient;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.LiteralDataValueProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.ProcessingVariableProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.lineage.LineageMappingProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.lineage.LineageRelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.PathSegmentAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;

/**
 * FolderLayoutRecorderTest checks that the files and directories found by a monitor are matched against the
 * layout specifications that govern the monitored directory, and that the path names and token values are
 * recorded in open metadata.  It runs over a mocked connector context.
 */
public class FolderLayoutRecorderTest
{
    private static final String FOLDER_GUID = "folder-guid";
    private static final String RULE_GUID   = "rule-guid";
    private static final String SPEC_GUID   = "specification-guid";
    private static final String SCHEMA_GUID = "schema-guid";

    private final PropertyHelper propertyHelper = new PropertyHelper();

    /*
     * The mocked metadata: related elements by "startingGUID:end:relationshipTypeName".
     */
    private final Map<String, List<RelatedMetadataElement>> relatedElements = new HashMap<>();

    private Path                         rootFolder;
    private ConnectorContextBase         connectorContext;
    private OpenMetadataStore            openMetadataStore;
    private FolderLayoutClient           folderLayoutClient;
    private SchemaTypeClient             schemaTypeClient;
    private SchemaAttributeClient        schemaAttributeClient;
    private DataValueClient              dataValueClient;
    private DataValueSpecificationClient dataValueSpecificationClient;
    private LineageClient                lineageClient;


    /**
     * Default constructor
     */
    public FolderLayoutRecorderTest()
    {
    }


    /**
     * Set up the directory, the mocked context and the layout specification: campaign directories that hold
     * design point directories, each with a deck and any number of result files.
     *
     * @throws Exception not expected
     */
    @BeforeMethod public void setUp() throws Exception
    {
        rootFolder = Files.createTempDirectory("folder-layout-recorder-test");
        relatedElements.clear();

        connectorContext             = mock(ConnectorContextBase.class);
        openMetadataStore            = mock(OpenMetadataStore.class);
        folderLayoutClient           = mock(FolderLayoutClient.class);
        schemaTypeClient             = mock(SchemaTypeClient.class);
        schemaAttributeClient        = mock(SchemaAttributeClient.class);
        dataValueClient              = mock(DataValueClient.class);
        dataValueSpecificationClient = mock(DataValueSpecificationClient.class);
        lineageClient                = mock(LineageClient.class);

        when(connectorContext.getOpenMetadataStore()).thenReturn(openMetadataStore);
        when(connectorContext.getFolderLayoutClient()).thenReturn(folderLayoutClient);
        when(connectorContext.getSchemaTypeClient(OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName)).thenReturn(schemaTypeClient);
        when(connectorContext.getSchemaAttributeClient(OpenMetadataType.PATH_SEGMENT_ATTRIBUTE.typeName)).thenReturn(schemaAttributeClient);
        when(connectorContext.getDataValueClient()).thenReturn(dataValueClient);
        when(connectorContext.getDataValueSpecificationClient()).thenReturn(dataValueSpecificationClient);
        when(connectorContext.getLineageClient()).thenReturn(lineageClient);

        when(openMetadataStore.getMaxPagingSize()).thenReturn(100);
        when(openMetadataStore.getRelatedMetadataElements(anyString(), anyInt(), anyString(), anyInt(), anyInt())).thenAnswer(invocation ->
        {
            List<RelatedMetadataElement> related = relatedElements.get(invocation.getArgument(0) + ":" + invocation.getArgument(1) + ":" + invocation.getArgument(2));

            if ((related == null) || ((int) invocation.getArgument(3) > 0))
            {
                return null;
            }

            RelatedMetadataElementList list = new RelatedMetadataElementList();

            list.setElementList(related);

            return list;
        });

        when(schemaTypeClient.createSchemaType(any(), any(), any(), any())).thenReturn(SCHEMA_GUID);
        when(schemaAttributeClient.createSchemaAttribute(any(), any(), any(), any())).thenAnswer(invocation ->
            "attribute:" + ((PathSegmentAttributeProperties) invocation.getArgument(2)).getQualifiedName());
        when(dataValueClient.createDataValue(any(), any(), any(), any())).thenAnswer(invocation ->
            "value:" + ((LiteralDataValueProperties) invocation.getArgument(2)).getDataValue());

        /*
         * The folder is governed by a rule that has a layout specification.
         */
        OpenMetadataElement rule = this.getElement(RULE_GUID, OpenMetadataType.LAYOUT_STANDARD_RULE.typeName, List.of(OpenMetadataType.GOVERNANCE_RULE.typeName, OpenMetadataType.GOVERNANCE_DEFINITION.typeName), "LayoutStandardRule::campaigns");
        OpenMetadataElement specification = this.getElement(SPEC_GUID, OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName, List.of(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName), "DataFolderLayoutSpecification::campaigns");

        this.relate(FOLDER_GUID, OpenMetadataType.GOVERNED_BY_RELATIONSHIP.typeName, rule, null);
        this.relate(RULE_GUID, OpenMetadataType.DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP.typeName, specification, null);

        this.addSegment("campaign-segment", SPEC_GUID, "directory", "campaign={id}", null);
        this.addSegment("design-segment", "campaign-segment", "directory", "dp={n}_pressure={p}", null);
        this.addSegment("deck-segment", "design-segment", "file", "deck.inp", "input deck");
        this.addSegment("results-segment", "design-segment", "file", "{name}.csv", null);

        /*
         * The pressure is to be recorded.  It is a data field with a data class.  The design point number is a
         * data field whose value is not recorded.
         */
        OpenMetadataElement pressureField = this.getElement("pressure-field", OpenMetadataType.DATA_FIELD.typeName, List.of(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName), "DataField::pressure");
        OpenMetadataElement numberField   = this.getElement("number-field", OpenMetadataType.DATA_FIELD.typeName, List.of(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName), "DataField::design-point");
        OpenMetadataElement pressureClass = this.getElement("pressure-class", OpenMetadataType.DATA_CLASS.typeName, List.of(OpenMetadataType.DATA_VALUE_SPECIFICATION.typeName), "DataClass::pressure");

        pressureClass.setElementProperties(propertyHelper.addStringArrayProperty(pressureClass.getElementProperties(), OpenMetadataProperty.DATA_PATTERNS.name, List.of("\\d+")));

        ElementProperties pressureToken = propertyHelper.addStringProperty(null, OpenMetadataProperty.TOKEN_NAME.name, "p");

        pressureToken = propertyHelper.addBooleanProperty(pressureToken, OpenMetadataProperty.RECORD_VALUE.name, true);

        this.relate("design-segment", OpenMetadataType.PATH_SEGMENT_TOKEN_RELATIONSHIP.typeName, pressureField, pressureToken);
        this.relate("design-segment", OpenMetadataType.PATH_SEGMENT_TOKEN_RELATIONSHIP.typeName, numberField, propertyHelper.addStringProperty(null, OpenMetadataProperty.TOKEN_NAME.name, "n"));
        this.relate("pressure-field", OpenMetadataType.DATA_VALUE_DEFINITION_RELATIONSHIP.typeName, pressureClass, null);
    }


    /**
     * Remove the tree.
     *
     * @throws Exception not expected
     */
    @AfterMethod public void deleteFolder() throws Exception
    {
        try (Stream<Path> paths = Files.walk(rootFolder))
        {
            paths.sorted(Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);
        }
    }


    /**
     * The path names that match the specification are recorded once for each path segment specification, linked
     * to it.  A file that the specification does not allow is recorded by name with no link.  The pressure of
     * each design point is recorded as a data value that the files of the design points with that pressure share.
     *
     * @throws Exception not expected
     */
    @Test public void testRecordLayout() throws Exception
    {
        List<File> files = new ArrayList<>();

        files.add(this.createDirectory("campaign=7"));
        files.add(this.createDirectory("campaign=7/dp=001_pressure=150"));
        files.add(this.createFile("campaign=7/dp=001_pressure=150/deck.inp"));
        files.add(this.createFile("campaign=7/dp=001_pressure=150/kpis.csv"));
        files.add(this.createFile("campaign=7/dp=001_pressure=150/forces.csv"));
        files.add(this.createDirectory("campaign=7/dp=002_pressure=150"));
        files.add(this.createFile("campaign=7/dp=002_pressure=150/deck.inp"));
        files.add(this.createFile("campaign=7/dp=002_pressure=150/debug.tmp"));
        files.add(this.createDirectory("campaign=7/dp=003_pressure=high"));
        files.add(this.createFile("campaign=7/dp=003_pressure=high/deck.inp"));

        FolderLayoutRecorder recorder = new FolderLayoutRecorder(connectorContext, "test", rootFolder.toFile(), FOLDER_GUID);

        assertEquals(recorder.loadLayouts(), List.of("DataFolderLayoutSpecification::campaigns"));
        assertTrue(recorder.hasLayouts());

        Map<String, String> artifactRoles = new HashMap<>();

        for (File file : files)
        {
            artifactRoles.put(rootFolder.relativize(file.toPath()).toString(), recorder.observe(file));

            if (file.isFile())
            {
                recorder.recordTokenValues(file, "asset:" + rootFolder.relativize(file.toPath()));
            }

            recorder.rememberCatalogEntry(file, "asset:" + rootFolder.relativize(file.toPath()));
        }

        assertEquals(artifactRoles.get("campaign=7/dp=001_pressure=150/deck.inp"), "input deck");
        assertNull(artifactRoles.get("campaign=7/dp=001_pressure=150/kpis.csv"));
        assertNull(artifactRoles.get("campaign=7/dp=003_pressure=high/deck.inp"));

        /*
         * One data value for the pressure of 150, shared by the four files of the two design points.  The
         * design point number is not recorded, and "high" is not a pressure, so that directory does not match.
         */
        ArgumentCaptor<LiteralDataValueProperties> dataValue = ArgumentCaptor.forClass(LiteralDataValueProperties.class);

        verify(dataValueClient, times(1)).createDataValue(any(), any(), dataValue.capture(), any());

        assertEquals(dataValue.getValue().getDataValue(), "150");
        assertEquals(dataValue.getValue().getQualifiedName(), "LiteralDataValue::DataField::pressure::150");

        verify(folderLayoutClient).linkDataFieldValue(eq("pressure-field"), eq("value:150"), any(), any());
        verify(dataValueSpecificationClient).linkDataValueAssignment(eq("value:150"), eq("pressure-class"), any(), any());

        ArgumentCaptor<ProcessingVariableProperties> variable = ArgumentCaptor.forClass(ProcessingVariableProperties.class);

        verify(dataValueClient, times(5)).linkProcessingVariable(anyString(), eq("value:150"), any(), variable.capture());
        verify(dataValueClient).linkProcessingVariable(eq("asset:campaign=7/dp=001_pressure=150/kpis.csv"), eq("value:150"), any(), any());
        verify(dataValueClient).linkProcessingVariable(eq("asset:campaign=7/dp=002_pressure=150/debug.tmp"), eq("value:150"), any(), any());
        verify(dataValueClient, never()).linkProcessingVariable(eq("asset:campaign=7/dp=003_pressure=high/deck.inp"), anyString(), any(), any());

        assertEquals(variable.getValue().getLabel(), "p");

        /*
         * The directory schema type is created for the folder and linked to the specification.
         */
        assertEquals(recorder.recordObservedPaths(), SCHEMA_GUID);

        ArgumentCaptor<NewElementOptions> schemaOptions = ArgumentCaptor.forClass(NewElementOptions.class);

        verify(schemaTypeClient).createSchemaType(schemaOptions.capture(), any(), any(), any());

        assertEquals(schemaOptions.getValue().getParentGUID(), FOLDER_GUID);
        assertEquals(schemaOptions.getValue().getAnchorGUID(), FOLDER_GUID);
        assertEquals(schemaOptions.getValue().getParentRelationshipTypeName(), OpenMetadataType.SCHEMA_RELATIONSHIP.typeName);

        verify(folderLayoutClient).linkDirectorySchemaTypeDefinition(eq(SPEC_GUID), eq(SCHEMA_GUID), any(), any());

        /*
         * One path segment for each specification that was matched in a directory, however many matched it,
         * and one for each file or directory that is not allowed.
         */
        ArgumentCaptor<PathSegmentAttributeProperties> segments = ArgumentCaptor.forClass(PathSegmentAttributeProperties.class);

        verify(schemaAttributeClient, times(6)).createSchemaAttribute(any(), any(), segments.capture(), any());

        Map<String, PathSegmentAttributeProperties> recorded = new HashMap<>();

        for (PathSegmentAttributeProperties segment : segments.getAllValues())
        {
            recorded.put(segment.getQualifiedName().substring(("DirectorySchemaType::" + FOLDER_GUID + "::").length()), segment);
        }

        assertEquals(recorded.keySet(), java.util.Set.of("campaign={id}/",
                                                         "campaign={id}/dp={n}_pressure={p}/",
                                                         "campaign={id}/dp={n}_pressure={p}/deck.inp",
                                                         "campaign={id}/dp={n}_pressure={p}/{name}.csv",
                                                         "campaign={id}/dp={n}_pressure={p}/debug.tmp",
                                                         "campaign={id}/dp=003_pressure=high/"));

        assertFalse(recorded.get("campaign={id}/").getMultiple());
        assertTrue(recorded.get("campaign={id}/dp={n}_pressure={p}/").getMultiple());
        assertTrue(recorded.get("campaign={id}/dp={n}_pressure={p}/{name}.csv").getMultiple());
        assertEquals(recorded.get("campaign={id}/dp={n}_pressure={p}/deck.inp").getArtifactRole(), "input deck");
        assertEquals(recorded.get("campaign={id}/dp={n}_pressure={p}/deck.inp").getSegmentType(), "file");

        verify(folderLayoutClient).linkPathSegmentDefinition(eq("campaign-segment"), eq("attribute:DirectorySchemaType::" + FOLDER_GUID + "::campaign={id}/"), any(), any());
        verify(folderLayoutClient).linkPathSegmentDefinition(eq("results-segment"), eq("attribute:DirectorySchemaType::" + FOLDER_GUID + "::campaign={id}/dp={n}_pressure={p}/{name}.csv"), any(), any());
        verify(folderLayoutClient, times(4)).linkPathSegmentDefinition(anyString(), anyString(), any(), any());

        /*
         * Each catalogued file is the source of a lineage mapping to the path segment for its path.  A file
         * that is not allowed is linked to the path segment that records its name.  The file in the directory
         * that is not allowed has no path segment.
         */
        String attributePrefix = "attribute:DirectorySchemaType::" + FOLDER_GUID + "::campaign={id}/dp={n}_pressure={p}/";

        ArgumentCaptor<LineageRelationshipProperties> mapping = ArgumentCaptor.forClass(LineageRelationshipProperties.class);

        verify(lineageClient, times(9)).linkLineage(anyString(), anyString(), eq(OpenMetadataType.LINEAGE_MAPPING_RELATIONSHIP.typeName), any(), mapping.capture());
        verify(lineageClient).linkLineage(eq("asset:campaign=7/dp=001_pressure=150/deck.inp"), eq(attributePrefix + "deck.inp"), anyString(), any(), any());
        verify(lineageClient).linkLineage(eq("asset:campaign=7/dp=002_pressure=150/deck.inp"), eq(attributePrefix + "deck.inp"), anyString(), any(), any());
        verify(lineageClient).linkLineage(eq("asset:campaign=7/dp=001_pressure=150/kpis.csv"), eq(attributePrefix + "{name}.csv"), anyString(), any(), any());
        verify(lineageClient).linkLineage(eq("asset:campaign=7/dp=001_pressure=150/forces.csv"), eq(attributePrefix + "{name}.csv"), anyString(), any(), any());
        verify(lineageClient).linkLineage(eq("asset:campaign=7/dp=002_pressure=150/debug.tmp"), eq(attributePrefix + "debug.tmp"), anyString(), any(), any());

        /*
         * The folders for the directories are linked in the same way.
         */
        String campaignAttribute = "attribute:DirectorySchemaType::" + FOLDER_GUID + "::campaign={id}/";

        verify(lineageClient).linkLineage(eq("asset:campaign=7"), eq(campaignAttribute), anyString(), any(), any());
        verify(lineageClient).linkLineage(eq("asset:campaign=7/dp=001_pressure=150"), eq(campaignAttribute + "dp={n}_pressure={p}/"), anyString(), any(), any());
        verify(lineageClient).linkLineage(eq("asset:campaign=7/dp=002_pressure=150"), eq(campaignAttribute + "dp={n}_pressure={p}/"), anyString(), any(), any());
        verify(lineageClient).linkLineage(eq("asset:campaign=7/dp=003_pressure=high"), eq(campaignAttribute + "dp=003_pressure=high/"), anyString(), any(), any());

        assertTrue(mapping.getValue() instanceof LineageMappingProperties);
        assertEquals(mapping.getAllValues().get(0).getLabel(), "path segment");

        assertEquals(recorder.getNewSegmentCount(), 6);
        assertEquals(recorder.getRemovedSegmentCount(), 0);
        assertEquals(recorder.getNewDataValueCount(), 1);
        assertEquals(recorder.getNewPathLinkCount(), 9);

        verify(schemaAttributeClient, never()).deleteSchemaAttribute(anyString(), any());
    }


    /**
     * A path segment that was recorded by an earlier refresh is deleted when its files and directories are no
     * longer found, along with the path segments nested in it.  The path segments that are still found are kept.
     *
     * @throws Exception not expected
     */
    @Test public void testRemoveMissingPathSegments() throws Exception
    {
        List<File> files = new ArrayList<>();

        files.add(this.createDirectory("campaign=7"));
        files.add(this.createDirectory("campaign=7/dp=001_pressure=150"));
        files.add(this.createFile("campaign=7/dp=001_pressure=150/deck.inp"));

        /*
         * The earlier refresh found result files in the design points, and a scratch directory with a file in
         * it beside the campaigns.  They have all gone.
         */
        OpenMetadataElement schemaType = this.getElement(SCHEMA_GUID, OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName, List.of(OpenMetadataType.SCHEMA_TYPE.typeName), "DirectorySchemaType::campaigns");

        this.relate(FOLDER_GUID, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName, schemaType, null);

        this.addRecordedSegment("campaign-attribute", SCHEMA_GUID, OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName, "directory", "campaign={id}");
        this.addRecordedSegment("design-attribute", "campaign-attribute", OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName, "directory", "dp={n}_pressure={p}");
        this.addRecordedSegment("deck-attribute", "design-attribute", OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName, "file", "deck.inp");
        this.addRecordedSegment("results-attribute", "design-attribute", OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName, "file", "{name}.csv");
        this.addRecordedSegment("scratch-attribute", SCHEMA_GUID, OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName, "directory", "scratch");
        this.addRecordedSegment("scratch-file-attribute", "scratch-attribute", OpenMetadataType.NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP.typeName, "file", "notes.txt");

        FolderLayoutRecorder recorder = new FolderLayoutRecorder(connectorContext, "test", rootFolder.toFile(), FOLDER_GUID);

        recorder.loadLayouts();

        /*
         * The deck is already linked to its path segment.  It is also part of a group that is not.
         */
        RelatedMetadataElement linkedDeck = new RelatedMetadataElement();

        linkedDeck.setElement(this.getElement("asset:deck", OpenMetadataType.DATA_FILE.typeName, List.of(OpenMetadataType.DATA_STORE.typeName, OpenMetadataType.DATA_ASSET.typeName, OpenMetadataType.ASSET.typeName), "DataFile::deck"));

        relatedElements.put("deck-attribute:2:" + OpenMetadataType.LINEAGE_MAPPING_RELATIONSHIP.typeName, List.of(linkedDeck));

        for (File file : files)
        {
            recorder.observe(file);

            if (file.isFile())
            {
                recorder.rememberCatalogEntry(file, "asset:deck");
                recorder.rememberCatalogEntry(file, "asset:group");
            }
        }

        assertEquals(recorder.recordObservedPaths(), SCHEMA_GUID);

        verify(lineageClient, times(1)).linkLineage(anyString(), anyString(), anyString(), any(), any());
        verify(lineageClient).linkLineage(eq("asset:group"), eq("deck-attribute"), eq(OpenMetadataType.LINEAGE_MAPPING_RELATIONSHIP.typeName), any(), any());

        assertEquals(recorder.getNewPathLinkCount(), 1);

        /*
         * The schema and the path segments that are still found are reused.
         */
        verify(schemaTypeClient, never()).createSchemaType(any(), any(), any(), any());
        verify(schemaAttributeClient, never()).createSchemaAttribute(any(), any(), any(), any());

        /*
         * The nested path segment is deleted before the one it is nested in.
         */
        org.mockito.InOrder deleteOrder = org.mockito.Mockito.inOrder(schemaAttributeClient);

        deleteOrder.verify(schemaAttributeClient).deleteSchemaAttribute(eq("scratch-file-attribute"), any());
        deleteOrder.verify(schemaAttributeClient).deleteSchemaAttribute(eq("scratch-attribute"), any());

        verify(schemaAttributeClient).deleteSchemaAttribute(eq("results-attribute"), any());
        verify(schemaAttributeClient, times(3)).deleteSchemaAttribute(anyString(), any());

        assertEquals(recorder.getNewSegmentCount(), 0);
        assertEquals(recorder.getRemovedSegmentCount(), 3);
    }


    /**
     * Nothing is deleted when nothing that the layout describes is found - the directory may be unavailable.
     *
     * @throws Exception not expected
     */
    @Test public void testNothingRemovedFromEmptyDirectory() throws Exception
    {
        OpenMetadataElement schemaType = this.getElement(SCHEMA_GUID, OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName, List.of(OpenMetadataType.SCHEMA_TYPE.typeName), "DirectorySchemaType::campaigns");

        this.relate(FOLDER_GUID, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName, schemaType, null);
        this.addRecordedSegment("campaign-attribute", SCHEMA_GUID, OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName, "directory", "campaign={id}");

        FolderLayoutRecorder recorder = new FolderLayoutRecorder(connectorContext, "test", rootFolder.toFile(), FOLDER_GUID);

        recorder.loadLayouts();

        assertNull(recorder.recordObservedPaths());

        verify(schemaAttributeClient, never()).deleteSchemaAttribute(anyString(), any());
    }


    /**
     * Catalog a path segment attribute that an earlier refresh recorded.
     *
     * @param attributeGUID unique identifier of the path segment attribute
     * @param parentGUID the directory schema type or the path segment attribute of the directory
     * @param relationshipTypeName AttributeForSchema or NestedSchemaAttribute
     * @param segmentType directory or file
     * @param namePattern name pattern
     */
    private void addRecordedSegment(String attributeGUID,
                                    String parentGUID,
                                    String relationshipTypeName,
                                    String segmentType,
                                    String namePattern)
    {
        OpenMetadataElement attribute = this.getElement(attributeGUID, OpenMetadataType.PATH_SEGMENT_ATTRIBUTE.typeName, List.of(OpenMetadataType.SCHEMA_ATTRIBUTE.typeName), "PathSegmentAttribute::" + attributeGUID);

        ElementProperties properties = attribute.getElementProperties();

        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.SEGMENT_TYPE.name, segmentType);
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.NAME_PATTERN.name, namePattern);

        attribute.setElementProperties(properties);

        this.relate(parentGUID, relationshipTypeName, attribute, null);
    }


    /**
     * A folder that is not governed by a layout specification has nothing recorded.
     *
     * @throws Exception not expected
     */
    @Test public void testNoLayout() throws Exception
    {
        relatedElements.remove(FOLDER_GUID + ":1:" + OpenMetadataType.GOVERNED_BY_RELATIONSHIP.typeName);

        File file = this.createFile("campaign=7/dp=001_pressure=150/deck.inp");

        FolderLayoutRecorder recorder = new FolderLayoutRecorder(connectorContext, "test", rootFolder.toFile(), FOLDER_GUID);

        assertTrue(recorder.loadLayouts().isEmpty());
        assertFalse(recorder.hasLayouts());
        assertNull(recorder.observe(file));

        recorder.recordTokenValues(file, "asset-guid");

        assertNull(recorder.recordObservedPaths());

        verify(schemaTypeClient, never()).createSchemaType(any(), any(), any(), any());
        verify(dataValueClient, never()).createDataValue(any(), any(), any(), any());
    }


    /**
     * Catalog a path segment specification that is allowed, any number of times, in a folder.
     *
     * @param segmentGUID unique identifier of the path segment specification
     * @param folderGUID the specification or the path segment specification of the folder
     * @param segmentType directory or file
     * @param namePattern name pattern
     * @param artifactRole role of the files or directories
     */
    private void addSegment(String segmentGUID,
                            String folderGUID,
                            String segmentType,
                            String namePattern,
                            String artifactRole)
    {
        OpenMetadataElement segment = this.getElement(segmentGUID, OpenMetadataType.PATH_SEGMENT_SPECIFICATION.typeName, List.of(OpenMetadataType.AUTHORED_REFERENCEABLE.typeName), "PathSegmentSpecification::" + segmentGUID);

        ElementProperties properties = segment.getElementProperties();

        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.SEGMENT_TYPE.name, segmentType);
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.NAME_PATTERN.name, namePattern);
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.ARTIFACT_ROLE.name, artifactRole);

        segment.setElementProperties(properties);

        this.relate(SPEC_GUID, OpenMetadataType.PATH_GRAMMAR_RELATIONSHIP.typeName, segment, null);
        this.relate(folderGUID, OpenMetadataType.ALLOWED_PATH_SEGMENT_RELATIONSHIP.typeName, segment, propertyHelper.addStringProperty(null, OpenMetadataProperty.LABEL.name, "AO-" + segmentGUID));
    }


    /**
     * Build an element.
     *
     * @param guid unique identifier
     * @param typeName type name
     * @param superTypeNames super types
     * @param qualifiedName qualified name
     * @return element
     */
    private OpenMetadataElement getElement(String       guid,
                                           String       typeName,
                                           List<String> superTypeNames,
                                           String       qualifiedName)
    {
        ElementType elementType = new ElementType();

        elementType.setTypeName(typeName);
        elementType.setSuperTypeNames(superTypeNames);

        OpenMetadataElement element = new OpenMetadataElement();

        element.setElementGUID(guid);
        element.setType(elementType);
        element.setElementProperties(propertyHelper.addStringProperty(null, OpenMetadataProperty.QUALIFIED_NAME.name, qualifiedName));

        return element;
    }


    /**
     * Record that an element is at end 2 of a relationship from a starting element.
     *
     * @param startingGUID starting element
     * @param relationshipTypeName type of relationship
     * @param element related element
     * @param relationshipProperties properties of the relationship
     */
    private void relate(String              startingGUID,
                        String              relationshipTypeName,
                        OpenMetadataElement element,
                        ElementProperties   relationshipProperties)
    {
        RelatedMetadataElement relatedElement = new RelatedMetadataElement();

        relatedElement.setElement(element);
        relatedElement.setRelationshipProperties(relationshipProperties);

        relatedElements.computeIfAbsent(startingGUID + ":1:" + relationshipTypeName, key -> new ArrayList<>()).add(relatedElement);
    }


    private File createDirectory(String relativePath) throws Exception
    {
        return Files.createDirectories(rootFolder.resolve(relativePath)).toFile();
    }


    private File createFile(String relativePath) throws Exception
    {
        Path path = rootFolder.resolve(relativePath);

        Files.createDirectories(path.getParent());

        return Files.createFile(path).toFile();
    }
}
