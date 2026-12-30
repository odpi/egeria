/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.surveycsv;

import org.odpi.openmetadata.adapters.connectors.datastore.csvfile.CSVFileStoreConnector;
import org.odpi.openmetadata.adapters.connectors.surveyaction.ffdc.SurveyServiceAuditCode;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Endpoint;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.SchemaTypeClient;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassification;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassifier;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementHeader;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.MetadataElementSummary;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.RelatedMetadataElementSummary;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.CSVFileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.AttributeForSchemaProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.tabular.TabularColumnProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourceProfileAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.DeleteOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.AnnotationStore;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyAssetStore;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyContext;
import org.mockito.invocation.Invocation;
import org.testng.annotations.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;


/**
 * Run the CSV survey over real CSV files, with the open metadata repository mocked, to check that files with several
 * columns of the same name can be surveyed - both the first time and when the survey is repeated.
 */
public class CSVSurveyServiceTest
{
    private static final String ASSET_GUID       = "csv-asset-guid";
    private static final String SCHEMA_TYPE_GUID = "schema-type-guid";

    private final PropertyHelper propertyHelper = new PropertyHelper();

    /*
     * What the survey stored - set up by each call to getSurveyContext().
     */
    private List<AnnotationProperties> annotations;
    private List<String>               annotatedElementGUIDs;
    private List<NewElementProperties> newColumnProperties;
    private OpenMetadataStore          openMetadataStore;
    private AuditLog                   auditLog;


    /**
     * Each column has its own profile, with a different qualified name, even if the columns have the same name.  The
     * time at the end of the qualified name is ignored because annotations are often created in the same millisecond.
     *
     * @throws Exception not expected
     */
    @Test public void testColumnsWithTheSameName() throws Exception
    {
        this.surveyFile("id,amount,amount\n1,10,20\n2,11,21\n", null);

        List<ResourceProfileAnnotationProperties> profiles = this.getProfiles();

        assertEquals(profiles.size(), 3);

        Set<String> qualifiedNames = new HashSet<>();

        for (ResourceProfileAnnotationProperties profile : profiles)
        {
            assertTrue(qualifiedNames.add(profile.getQualifiedName().replaceAll("::\\d+$", "")), profile.getQualifiedName());
        }

        /*
         * The subject is the name of the column, as it was in earlier releases, so that a repeated survey still
         * finds the annotations that it created before.
         */
        assertEquals(profiles.get(0).getAnnotationSubject(), "id");
        assertEquals(profiles.get(1).getAnnotationSubject(), "amount");
        assertEquals(profiles.get(2).getAnnotationSubject(), "amount");

        assertEquals(profiles.get(1).getValueCount(), Map.of("10", 1, "11", 1));
        assertEquals(profiles.get(2).getValueCount(), Map.of("20", 1, "21", 1));

        assertEquals(newColumnProperties.size(), 3);
        assertEquals(annotatedElementGUIDs.subList(annotatedElementGUIDs.size() - 3, annotatedElementGUIDs.size()),
                     List.of("column-guid-0", "column-guid-1", "column-guid-2"));
    }


    /**
     * A repeated survey matches each column to its own schema attribute, whatever order they are returned in, so
     * nothing is created or archived.
     *
     * @throws Exception not expected
     */
    @Test public void testRepeatedSurveyOfColumnsWithTheSameName() throws Exception
    {
        this.surveyFile("id,amount,amount\n1,10,20\n",
                        List.of(getExistingColumn("amount", "amount-2-guid", "amount-2-link", 2),
                                getExistingColumn("id", "id-guid", "id-link", 0),
                                getExistingColumn("amount", "amount-1-guid", "amount-1-link", 1)));

        assertTrue(newColumnProperties.isEmpty());
        verify(openMetadataStore, never()).deleteMetadataElementInStore(anyString(), any(DeleteOptions.class));

        assertEquals(annotatedElementGUIDs.subList(annotatedElementGUIDs.size() - 3, annotatedElementGUIDs.size()),
                     List.of("id-guid", "amount-1-guid", "amount-2-guid"));
    }


    /**
     * A column that has moved keeps its schema attribute, a new column is given one and the schema attribute of a
     * column that has gone is archived.
     *
     * @throws Exception not expected
     */
    @Test public void testChangedColumns() throws Exception
    {
        this.surveyFile("id,currency,amount\n1,GBP,20\n",
                        List.of(getExistingColumn("id", "id-guid", "id-link", 0),
                                getExistingColumn("amount", "amount-1-guid", "amount-1-link", 1),
                                getExistingColumn("amount", "amount-2-guid", "amount-2-link", 2)));

        assertEquals(newColumnProperties.size(), 1);
        assertEquals(propertyHelper.getStringProperty("test", OpenMetadataProperty.DISPLAY_NAME.name, newColumnProperties.get(0), "testChangedColumns"), "currency");

        verify(openMetadataStore, times(1)).deleteMetadataElementInStore(anyString(), any(DeleteOptions.class));
        verify(openMetadataStore, times(1)).deleteMetadataElementInStore(eq("amount-1-guid"), any(DeleteOptions.class));

        assertEquals(annotatedElementGUIDs.subList(annotatedElementGUIDs.size() - 3, annotatedElementGUIDs.size()),
                     List.of("id-guid", "column-guid-0", "amount-2-guid"));

        /*
         * If a column is inserted in front of it, the column keeps its schema attribute.
         */
        this.surveyFile("id,currency,amount\n1,GBP,20\n",
                        List.of(getExistingColumn("id", "id-guid", "id-link", 0),
                                getExistingColumn("amount", "amount-guid", "amount-link", 1)));

        verify(openMetadataStore, never()).deleteMetadataElementInStore(anyString(), any(DeleteOptions.class));
        assertEquals(annotatedElementGUIDs.subList(annotatedElementGUIDs.size() - 3, annotatedElementGUIDs.size()),
                     List.of("id-guid", "column-guid-0", "amount-guid"));
    }


    /**
     * A record with more values than there are column names does not stop the survey.  The values that have a column
     * are profiled, as are the records that follow it, and no columns are created for the extra values.  One message
     * reports how many of these records there are, and where the first one is.
     *
     * @throws Exception not expected
     */
    @Test public void testRecordsLongerThanTheHeader() throws Exception
    {
        this.surveyFile("id,amount\n1,10\n2,11,extra,more\n3,12,\n4,10\n", null);

        List<ResourceProfileAnnotationProperties> profiles = this.getProfiles();

        assertEquals(profiles.size(), 2);
        assertEquals(profiles.get(0).getValueCount(), Map.of("1", 1, "2", 1, "3", 1, "4", 1));
        assertEquals(profiles.get(1).getValueCount(), Map.of("10", 2, "11", 1, "12", 1));
        assertEquals(newColumnProperties.size(), 2);

        List<AuditLogMessageDefinition> messages = this.getLongRecordMessages();

        assertEquals(messages.size(), 1);
        assertEquals(messages.get(0).getMessageParams()[1], "2");
        assertEquals(messages.get(0).getMessageParams()[3], "2");
        assertEquals(messages.get(0).getMessageParams()[4], "2");
    }


    /**
     * A record with fewer values than there are column names only adds to the profiles of the columns that it has.
     *
     * @throws Exception not expected
     */
    @Test public void testRecordsShorterThanTheHeader() throws Exception
    {
        this.surveyFile("id,amount\n1,10\n2\n", null);

        List<ResourceProfileAnnotationProperties> profiles = this.getProfiles();

        assertEquals(profiles.size(), 2);
        assertEquals(profiles.get(0).getValueCount(), Map.of("1", 1, "2", 1));
        assertEquals(profiles.get(1).getValueCount(), Map.of("10", 1));
        assertEquals(newColumnProperties.size(), 2);
        assertTrue(this.getLongRecordMessages().isEmpty());
    }


    /**
     * Return the messages that the survey logged about records with too many values.
     *
     * @return messages
     */
    private List<AuditLogMessageDefinition> getLongRecordMessages()
    {
        String messageId = SurveyServiceAuditCode.CSV_RECORDS_TOO_LONG.getMessageDefinition().getMessageId();

        List<AuditLogMessageDefinition> messages = new ArrayList<>();

        for (Invocation invocation : mockingDetails(auditLog).getInvocations())
        {
            for (Object argument : invocation.getArguments())
            {
                if ((argument instanceof AuditLogMessageDefinition message) && (messageId.equals(message.getMessageId())))
                {
                    messages.add(message);
                }
            }
        }

        return messages;
    }


    /**
     * Return the profiles of the columns in the order that they were stored.
     *
     * @return annotations
     */
    private List<ResourceProfileAnnotationProperties> getProfiles()
    {
        List<ResourceProfileAnnotationProperties> profiles = new ArrayList<>();

        for (AnnotationProperties annotation : annotations)
        {
            if (annotation instanceof ResourceProfileAnnotationProperties profile)
            {
                profiles.add(profile);
            }
        }

        return profiles;
    }


    /**
     * Write a CSV file and survey it.
     *
     * @param content content of the file
     * @param existingColumns the schema attributes already attached to the asset - or null if it has no schema
     * @throws Exception not expected
     */
    private void surveyFile(String                              content,
                            List<RelatedMetadataElementSummary> existingColumns) throws Exception
    {
        File file = File.createTempFile("csv-survey", ".csv");

        try
        {
            Files.writeString(file.toPath(), content, StandardCharsets.UTF_8);

            this.runSurvey(file.getAbsolutePath(), existingColumns);
        }
        finally
        {
            Files.deleteIfExists(file.toPath());
        }
    }


    /**
     * Return the description of a column that is already attached to the file's schema.
     *
     * @param name display name of the column
     * @param guid unique identifier of the schema attribute
     * @param relationshipGUID unique identifier of the relationship to the schema type
     * @param position position of the column recorded by the earlier survey
     * @return related element
     */
    private RelatedMetadataElementSummary getExistingColumn(String name,
                                                            String guid,
                                                            String relationshipGUID,
                                                            int    position)
    {
        TabularColumnProperties properties = new TabularColumnProperties();

        properties.setDisplayName(name);

        MetadataElementSummary relatedElement = new MetadataElementSummary();

        relatedElement.setElementHeader(getElementHeader(guid, OpenMetadataType.TABULAR_COLUMN.typeName));
        relatedElement.setProperties(properties);

        RelatedMetadataElementSummary existingColumn = new RelatedMetadataElementSummary();

        existingColumn.setRelatedElement(relatedElement);
        existingColumn.setRelationshipHeader(getElementHeader(relationshipGUID, OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName));

        AttributeForSchemaProperties relationshipProperties = new AttributeForSchemaProperties();

        relationshipProperties.setPosition(position);
        existingColumn.setRelationshipProperties(relationshipProperties);

        return existingColumn;
    }


    /**
     * Return an element header.
     *
     * @param guid unique identifier of the element
     * @param typeName type of the element
     * @return header
     */
    private ElementHeader getElementHeader(String guid,
                                           String typeName)
    {
        ElementType elementType = new ElementType();

        elementType.setTypeName(typeName);

        ElementHeader elementHeader = new ElementHeader();

        elementHeader.setGUID(guid);
        elementHeader.setType(elementType);

        return elementHeader;
    }


    /**
     * Run the CSV survey.
     *
     * @param fileName the file to survey
     * @param existingColumns the schema attributes already attached to the asset - or null if it has no schema
     * @throws Exception the survey failed
     */
    private void runSurvey(String                              fileName,
                           List<RelatedMetadataElementSummary> existingColumns) throws Exception
    {
        CSVSurveyService survey = new CSVSurveyService();

        survey.initialize("csv-survey", new Connection());
        auditLog = mock(AuditLog.class);
        survey.setAuditLog(auditLog);
        survey.setSurveyActionServiceName("csv-survey");
        survey.setSurveyContext(this.getSurveyContext(fileName, existingColumns));

        try
        {
            survey.start();
        }
        finally
        {
            survey.disconnect();
        }
    }


    /**
     * A mocked survey context for the CSV file asset.  The annotations, and the schema attributes, that
     * the survey stores are recorded.
     *
     * @param fileName the file to survey
     * @param existingColumns the schema attributes already attached to the asset - or null if it has no schema
     * @return survey context
     * @throws Exception not expected
     */
    @SuppressWarnings("unchecked")
    private SurveyContext getSurveyContext(String                              fileName,
                                           List<RelatedMetadataElementSummary> existingColumns) throws Exception
    {
        annotations              = new ArrayList<>();
        annotatedElementGUIDs    = new ArrayList<>();
        newColumnProperties      = new ArrayList<>();
        openMetadataStore        = mock(OpenMetadataStore.class);

        SurveyContext   surveyContext   = mock(SurveyContext.class);
        AnnotationStore annotationStore = mock(AnnotationStore.class);
        String[]        currentStep     = new String[1];

        doAnswer(invocation -> { currentStep[0] = invocation.getArgument(0); return null; }).when(annotationStore).setAnalysisStep(anyString());
        doAnswer(invocation -> currentStep[0]).when(annotationStore).getAnalysisStep();
        doAnswer(invocation ->
                 {
                     annotations.add(invocation.getArgument(0));
                     annotatedElementGUIDs.add(invocation.getArgument(1));
                     return "annotation-guid-" + annotations.size();
                 }).when(annotationStore).addAnnotation(any(AnnotationProperties.class), anyString());
        when(annotationStore.getSurveyReportGUID()).thenReturn("survey-report-guid");

        Map<String, String> requestParameters = new HashMap<>();

        CSVFileProperties assetProperties = new CSVFileProperties();

        assetProperties.setQualifiedName("CSVFile::test");

        OpenMetadataRootElement assetElement = new OpenMetadataRootElement();

        assetElement.setElementHeader(getElementHeader(ASSET_GUID, OpenMetadataType.CSV_FILE.typeName));
        assetElement.setProperties(assetProperties);

        if (existingColumns != null)
        {
            MetadataElementSummary schemaTypeSummary = new MetadataElementSummary();

            schemaTypeSummary.setElementHeader(getElementHeader(SCHEMA_TYPE_GUID, OpenMetadataType.TABULAR_SCHEMA_TYPE.typeName));

            RelatedMetadataElementSummary schemaTypeLink = new RelatedMetadataElementSummary();

            schemaTypeLink.setRelatedElement(schemaTypeSummary);

            assetElement.setSchemaType(schemaTypeLink);

            OpenMetadataRootElement schemaTypeElement = new OpenMetadataRootElement();

            schemaTypeElement.setElementHeader(getElementHeader(SCHEMA_TYPE_GUID, OpenMetadataType.TABULAR_SCHEMA_TYPE.typeName));
            schemaTypeElement.setSchemaAttributes(existingColumns);

            SchemaTypeClient schemaTypeClient = mock(SchemaTypeClient.class);

            when(schemaTypeClient.getSchemaTypeByGUID(eq(SCHEMA_TYPE_GUID), any())).thenReturn(schemaTypeElement);
            when(surveyContext.getSchemaTypeClient(anyString())).thenReturn(schemaTypeClient);
        }

        AssetClient assetClient = mock(AssetClient.class);

        when(assetClient.getAssetByGUID(anyString(), any())).thenReturn(assetElement);

        Endpoint endpoint = new Endpoint();

        endpoint.setNetworkAddress(fileName);

        Connection connection = new Connection();

        connection.setEndpoint(endpoint);

        CSVFileStoreConnector fileConnector = new CSVFileStoreConnector();

        fileConnector.initialize("csv-file", connection);

        SurveyAssetStore assetStore = mock(SurveyAssetStore.class);

        when(assetStore.getAssetProperties()).thenReturn(assetElement);
        when(assetStore.getConnectorToAsset()).thenReturn(fileConnector);
        when(assetStore.getAssetGUID()).thenReturn(ASSET_GUID);

        FileClassifier fileClassifier = mock(FileClassifier.class);

        when(fileClassifier.classifyFile(any(File.class))).thenAnswer(invocation -> getFileClassification(invocation.getArgument(0)));

        when(openMetadataStore.createMetadataElementInStore(eq(OpenMetadataType.TABULAR_SCHEMA_TYPE.typeName), any(NewElementOptions.class), isNull(), any(NewElementProperties.class), isNull())).thenReturn(SCHEMA_TYPE_GUID);
        when(openMetadataStore.createMetadataElementInStore(eq(OpenMetadataType.TABULAR_COLUMN.typeName),
                                                            any(NewElementOptions.class),
                                                            any(Map.class),
                                                            any(NewElementProperties.class),
                                                            any(NewElementProperties.class))).thenAnswer(invocation ->
                 {
                     newColumnProperties.add(invocation.getArgument(3));

                     return "column-guid-" + (newColumnProperties.size() - 1);
                 });

        when(surveyContext.getAnnotationStore()).thenReturn(annotationStore);
        when(surveyContext.getAssetStore()).thenReturn(assetStore);
        when(surveyContext.getOpenMetadataStore()).thenReturn(openMetadataStore);
        when(surveyContext.getAssetClient(anyString())).thenReturn(assetClient);
        when(surveyContext.getFileClassifier(any(), any(), any())).thenReturn(fileClassifier);
        when(surveyContext.getRequestParameters()).thenReturn(requestParameters);
        when(surveyContext.getAssetGUID()).thenReturn(ASSET_GUID);

        return surveyContext;
    }


    /**
     * The classification of the test file.
     *
     * @param file test file
     * @return classification
     */
    private static FileClassification getFileClassification(File file)
    {
        return new FileClassification("test-file-system",
                                      file.getName(),
                                      file.getAbsolutePath(),
                                      "csv",
                                      file.getAbsolutePath(),
                                      null,
                                      null,
                                      null,
                                      true,
                                      true,
                                      false,
                                      false,
                                      false,
                                      "CSV File",
                                      "CSV Data File",
                                      null,
                                      "CSVFile",
                                      file.length());
    }
}
