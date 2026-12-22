/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.handlers;

import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementClassification;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementHeader;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementVersions;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.MetadataElementSummary;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.RelatedMetadataElementSummary;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AnchorsProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ClassificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.ConfidentialityProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ReportedAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.MeasurementState;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.ReportedAnnotationOutcome;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourceMeasureAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.UpdateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.mockito.ArgumentCaptor;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.expectThrows;

/**
 * AnnotationHandlerCreateOrReuseTest covers createOrReuseAnnotation: the createAnnotation request of the Data
 * Discovery API.  A survey engine running outside the platform calls it to add annotations to its survey reports,
 * and it must follow the same rules as a survey running in the Open Survey Framework, or the two engines would
 * duplicate each other's annotations instead of building one picture of the resource between them.
 * <br><br>
 * The handler is a spy over a mocked metadata store, with the methods that write to the store stubbed.
 */
public class AnnotationHandlerCreateOrReuseTest
{
    private static final String USER_ID      = "testUser";
    private static final String ASSET_GUID   = "asset-guid";
    private static final String COLUMN_GUID  = "column-guid";
    private static final String REPORT_1     = "report-1";
    private static final String REPORT_2     = "report-2";

    private final PropertyHelper propertyHelper = new PropertyHelper();

    private OpenMetadataClient openMetadataClient;
    private AnnotationHandler  handler;


    /**
     * Create the spy, with the store-writing methods stubbed.
     *
     * @throws Exception not expected
     */
    @BeforeMethod
    public void setUp() throws Exception
    {
        openMetadataClient = mock(OpenMetadataClient.class);

        handler = spy(new AnnotationHandler("testServer", null, "testService", openMetadataClient));

        doNothing().when(handler).linkAnnotationToDescribedElement(anyString(), anyString(), anyString(), any(), any());
        doNothing().when(handler).deleteAnnotation(anyString(), anyString(), any());
        doNothing().when(handler).attachAnnotationToReport(anyString(), anyString(), anyString(), any(), any());
        doReturn(true).when(handler).updateAnnotation(anyString(), anyString(), any(), any());
        doReturn(null).when(handler).getAnnotationByGUID(anyString(), anyString(), any());
        doReturn(null).when(handler).getAnnotationsForElement(anyString(), anyString(), any());
    }


    /**
     * A new annotation under a survey report that a survey created - anchored to the asset - is anchored to the
     * asset, linked to the report and linked to the asset as the element it describes.  The anchor in the
     * request (here the report, as an earlier client set it) is not used.
     *
     * @throws Exception not expected
     */
    @Test public void testNewAnnotationIsAnchoredToReportSubject() throws Exception
    {
        this.surveyReport(REPORT_1, ASSET_GUID);
        doReturn("new-annotation").when(handler).createAnnotation(anyString(), any(), any(), any(), any());

        NewElementOptions options = this.reportedAnnotationOptions(REPORT_1);

        options.setAnchorGUID(REPORT_1);

        AnnotationHandler.AnnotationResult result = handler.createOrReuseAnnotation(USER_ID, options, null, this.getProperties("orders"), null, null, true);

        assertTrue(result.created());
        assertEquals(result.annotationGUID(), "new-annotation");

        ArgumentCaptor<NewElementOptions> createOptions = ArgumentCaptor.forClass(NewElementOptions.class);

        verify(handler).createAnnotation(anyString(), createOptions.capture(), any(), any(), any());
        assertEquals(createOptions.getValue().getAnchorGUID(), ASSET_GUID);
        assertFalse(createOptions.getValue().getIsOwnAnchor());
        assertEquals(createOptions.getValue().getParentGUID(), REPORT_1);
        assertEquals(createOptions.getValue().getParentRelationshipTypeName(), OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName);
        assertTrue(createOptions.getValue().getParentAtEnd1());

        verify(handler).linkAnnotationToDescribedElement(anyString(), eq(ASSET_GUID), eq("new-annotation"), any(), any());
        verify(openMetadataClient, never()).getRelatedMetadataElements(anyString(), anyString(), anyInt(), anyString(), any());
    }


    /**
     * A survey report created through the API is often its own anchor, linked to the element it describes only
     * through ReportSubject.  The annotation is then anchored to that element.
     *
     * @throws Exception not expected
     */
    @Test public void testOwnAnchorReportFollowsReportSubject() throws Exception
    {
        this.surveyReport(REPORT_1, REPORT_1);
        this.reportSubject(REPORT_1, ASSET_GUID);
        doReturn("new-annotation").when(handler).createAnnotation(anyString(), any(), any(), any(), any());

        handler.createOrReuseAnnotation(USER_ID, this.reportedAnnotationOptions(REPORT_1), null, this.getProperties("orders"), null, null, true);

        ArgumentCaptor<NewElementOptions> createOptions = ArgumentCaptor.forClass(NewElementOptions.class);

        verify(handler).createAnnotation(anyString(), createOptions.capture(), any(), any(), any());
        assertEquals(createOptions.getValue().getAnchorGUID(), ASSET_GUID);
        verify(handler).linkAnnotationToDescribedElement(anyString(), eq(ASSET_GUID), eq("new-annotation"), any(), any());
    }


    /**
     * A report that describes nothing leaves the anchor in the request to be used.
     *
     * @throws Exception not expected
     */
    @Test public void testReportWithNoSubjectUsesRequestedAnchor() throws Exception
    {
        this.surveyReport(REPORT_1, null);
        doReturn("new-annotation").when(handler).createAnnotation(anyString(), any(), any(), any(), any());

        NewElementOptions options = this.reportedAnnotationOptions(REPORT_1);

        options.setAnchorGUID(ASSET_GUID);

        handler.createOrReuseAnnotation(USER_ID, options, null, this.getProperties("orders"), null, null, true);

        ArgumentCaptor<NewElementOptions> createOptions = ArgumentCaptor.forClass(NewElementOptions.class);

        verify(handler).createAnnotation(anyString(), createOptions.capture(), any(), any(), any());
        assertEquals(createOptions.getValue().getAnchorGUID(), ASSET_GUID);
    }


    /**
     * The same annotation from a later survey - only its names differ - is reused: linked to the new report,
     * with the relationship properties from the request, rather than created again.  The label of the link says
     * that the survey found the same as before, whatever label was requested.
     *
     * @throws Exception not expected
     */
    @Test public void testMatchingAnnotationIsReused() throws Exception
    {
        this.surveyReport(REPORT_2, ASSET_GUID);
        this.candidates(ASSET_GUID, this.getAnnotation("orders-annotation", REPORT_1, "orders"));

        ReportedAnnotationProperties reportedAnnotationProperties = new ReportedAnnotationProperties();

        reportedAnnotationProperties.setLabel("from the python survey");
        reportedAnnotationProperties.setDescription("made by the python survey");

        AnnotationHandler.AnnotationResult result = handler.createOrReuseAnnotation(USER_ID,
                                                                                    this.reportedAnnotationOptions(REPORT_2),
                                                                                    null,
                                                                                    this.getProperties("orders"),
                                                                                    reportedAnnotationProperties,
                                                                                    null, true);

        assertFalse(result.created());
        assertEquals(result.annotationGUID(), "orders-annotation");
        verify(handler, never()).createAnnotation(anyString(), any(), any(), any(), any());

        ArgumentCaptor<ReportedAnnotationProperties> linkProperties = ArgumentCaptor.forClass(ReportedAnnotationProperties.class);

        verify(handler, times(1)).attachAnnotationToReport(anyString(), eq(REPORT_2), eq("orders-annotation"), any(), linkProperties.capture());

        assertEquals(linkProperties.getValue().getLabel(), ReportedAnnotationOutcome.UNCHANGED.getName());
        assertEquals(linkProperties.getValue().getDescription(), "made by the python survey");
        assertEquals(reportedAnnotationProperties.getLabel(), "from the python survey", "the caller's properties should be left as they were");
    }


    /**
     * A later survey that finds something different reuses the annotation, and the label of the link to its
     * report says that the finding changed.  A different measurement time is not a change.
     *
     * @throws Exception not expected
     */
    @Test public void testChangedFindingIsLabelled() throws Exception
    {
        for (boolean mergeUpdate : new boolean[]{ true, false })
        {
            this.surveyReport(REPORT_2, ASSET_GUID);
            this.candidates(ASSET_GUID, this.getAnnotation("orders-annotation", REPORT_1, "orders"));

            ResourceMeasureAnnotationProperties sameFinding = this.getProperties("orders");

            sameFinding.setMeasurementTime(new Date(99000L));

            ResourceMeasureAnnotationProperties differentFinding = this.getProperties("orders");

            differentFinding.setResourceProperties(Map.of("rowCount", "43"));

            ArgumentCaptor<ReportedAnnotationProperties> linkProperties = ArgumentCaptor.forClass(ReportedAnnotationProperties.class);

            handler.createOrReuseAnnotation(USER_ID, this.reportedAnnotationOptions(REPORT_2), null, sameFinding, null, null, mergeUpdate);

            verify(handler, atLeastOnce()).attachAnnotationToReport(anyString(), eq(REPORT_2), eq("orders-annotation"), any(), linkProperties.capture());
            assertEquals(linkProperties.getValue().getLabel(), ReportedAnnotationOutcome.UNCHANGED.getName(), "mergeUpdate " + mergeUpdate);

            this.candidates(ASSET_GUID, this.getAnnotation("orders-annotation", REPORT_1, "orders"));

            handler.createOrReuseAnnotation(USER_ID, this.reportedAnnotationOptions(REPORT_2), null, differentFinding, null, null, mergeUpdate);

            verify(handler, atLeastOnce()).attachAnnotationToReport(anyString(), eq(REPORT_2), eq("orders-annotation"), any(), linkProperties.capture());
            assertEquals(linkProperties.getValue().getLabel(), ReportedAnnotationOutcome.CHANGED.getName(), "mergeUpdate " + mergeUpdate);
        }
    }


    /**
     * With mergeUpdate true, the supplied properties are merged into the reused annotation, and its qualifiedName
     * is left out of the update so it is unchanged.
     *
     * @throws Exception not expected
     */
    @Test public void testMergeUpdateIsPassedToTheUpdate() throws Exception
    {
        this.surveyReport(REPORT_2, ASSET_GUID);
        this.candidates(ASSET_GUID, this.getAnnotation("orders-annotation", REPORT_1, "orders"));

        ArgumentCaptor<UpdateOptions> updateOptions             = ArgumentCaptor.forClass(UpdateOptions.class);
        List<String>                  qualifiedNamesSentToStore = new ArrayList<>();

        doAnswer(invocation ->
                 {
                     qualifiedNamesSentToStore.add(((AnnotationProperties)invocation.getArgument(3)).getQualifiedName());
                     return true;
                 }).when(handler).updateAnnotation(anyString(), eq("orders-annotation"), updateOptions.capture(), any());

        ResourceMeasureAnnotationProperties properties    = this.getProperties("orders");
        String                              qualifiedName = properties.getQualifiedName();

        handler.createOrReuseAnnotation(USER_ID, this.reportedAnnotationOptions(REPORT_2), null, properties, null, null, true);

        assertTrue(updateOptions.getValue().getMergeUpdate());
        assertEquals(qualifiedNamesSentToStore, Collections.singletonList(null));
        assertEquals(properties.getQualifiedName(), qualifiedName, "the caller's properties should be left as they were");
    }


    /**
     * With mergeUpdate false, the supplied properties replace those of the reused annotation.  A replacement would
     * clear the qualifiedName, so the existing annotation's qualifiedName is sent instead of the supplied one.
     *
     * @throws Exception not expected
     */
    @Test public void testReplaceUpdateKeepsExistingQualifiedName() throws Exception
    {
        OpenMetadataRootElement existingAnnotation = this.getAnnotation("orders-annotation", REPORT_1, "orders");
        String                  existingQualifiedName = ((ResourceMeasureAnnotationProperties)existingAnnotation.getProperties()).getQualifiedName();

        this.surveyReport(REPORT_2, ASSET_GUID);
        this.candidates(ASSET_GUID, existingAnnotation);

        ArgumentCaptor<UpdateOptions> updateOptions             = ArgumentCaptor.forClass(UpdateOptions.class);
        List<String>                  qualifiedNamesSentToStore = new ArrayList<>();

        doAnswer(invocation ->
                 {
                     qualifiedNamesSentToStore.add(((AnnotationProperties)invocation.getArgument(3)).getQualifiedName());
                     return true;
                 }).when(handler).updateAnnotation(anyString(), eq("orders-annotation"), updateOptions.capture(), any());

        ResourceMeasureAnnotationProperties properties    = this.getProperties("orders");
        String                              qualifiedName = properties.getQualifiedName();

        AnnotationHandler.AnnotationResult result = handler.createOrReuseAnnotation(USER_ID, this.reportedAnnotationOptions(REPORT_2), null, properties, null, null, false);

        assertFalse(result.created());
        assertEquals(result.annotationGUID(), "orders-annotation");
        assertFalse(updateOptions.getValue().getMergeUpdate());
        assertEquals(qualifiedNamesSentToStore, List.of(existingQualifiedName));
        assertEquals(properties.getQualifiedName(), qualifiedName, "the caller's properties should be left as they were");
    }


    /**
     * The candidates are the annotations that describe the element named in the request, not the asset, so an
     * annotation about a column matches an earlier one about that column.
     *
     * @throws Exception not expected
     */
    @Test public void testDescribedElementSuppliesCandidates() throws Exception
    {
        this.surveyReport(REPORT_2, ASSET_GUID);
        this.candidates(COLUMN_GUID, this.getAnnotation("column-annotation", REPORT_1, "orders"));

        AnnotationHandler.AnnotationResult result = handler.createOrReuseAnnotation(USER_ID,
                                                                                    this.reportedAnnotationOptions(REPORT_2),
                                                                                    null,
                                                                                    this.getProperties("orders"),
                                                                                    null,
                                                                                    COLUMN_GUID, true);

        assertFalse(result.created());
        assertEquals(result.annotationGUID(), "column-annotation");
        verify(handler, never()).getAnnotationsForElement(anyString(), eq(ASSET_GUID), any());
    }


    /**
     * A new annotation describing a column is linked to the column, and still anchored to the asset.
     *
     * @throws Exception not expected
     */
    @Test public void testNewAnnotationLinkedToDescribedElement() throws Exception
    {
        this.surveyReport(REPORT_1, ASSET_GUID);
        this.candidates(ASSET_GUID, this.getAnnotation("orders-annotation", REPORT_1, "orders"));
        doReturn("column-annotation").when(handler).createAnnotation(anyString(), any(), any(), any(), any());

        AnnotationHandler.AnnotationResult result = handler.createOrReuseAnnotation(USER_ID,
                                                                                    this.reportedAnnotationOptions(REPORT_1),
                                                                                    null,
                                                                                    this.getProperties("orders"),
                                                                                    null,
                                                                                    COLUMN_GUID, true);

        assertTrue(result.created());

        ArgumentCaptor<NewElementOptions> createOptions = ArgumentCaptor.forClass(NewElementOptions.class);

        verify(handler).createAnnotation(anyString(), createOptions.capture(), any(), any(), any());
        assertEquals(createOptions.getValue().getAnchorGUID(), ASSET_GUID);
        verify(handler).linkAnnotationToDescribedElement(anyString(), eq(COLUMN_GUID), eq("column-annotation"), any(), any());
        verify(handler, never()).linkAnnotationToDescribedElement(anyString(), eq(ASSET_GUID), anyString(), any(), any());
    }


    /**
     * The initial classifications and parent relationship properties in the request are used for a new
     * annotation.
     *
     * @throws Exception not expected
     */
    @Test public void testNewAnnotationKeepsClassificationsAndRelationshipProperties() throws Exception
    {
        this.surveyReport(REPORT_1, ASSET_GUID);
        doReturn("new-annotation").when(handler).createAnnotation(anyString(), any(), any(), any(), any());

        Map<String, ClassificationProperties> classifications = Map.of(OpenMetadataType.CONFIDENTIALITY_CLASSIFICATION.typeName,
                                                                       new ConfidentialityProperties());
        ReportedAnnotationProperties reportedAnnotationProperties = new ReportedAnnotationProperties();

        reportedAnnotationProperties.setDescription("made by the python survey");

        handler.createOrReuseAnnotation(USER_ID,
                                        this.reportedAnnotationOptions(REPORT_1),
                                        classifications,
                                        this.getProperties("orders"),
                                        reportedAnnotationProperties,
                                        null, true);

        ArgumentCaptor<RelationshipProperties> linkProperties = ArgumentCaptor.forClass(RelationshipProperties.class);

        verify(handler).createAnnotation(anyString(), any(), eq(classifications), any(), linkProperties.capture());

        assertTrue(linkProperties.getValue() instanceof ReportedAnnotationProperties);
        assertEquals(((ReportedAnnotationProperties)linkProperties.getValue()).getLabel(), ReportedAnnotationOutcome.NEW.getName());
        assertEquals(((ReportedAnnotationProperties)linkProperties.getValue()).getDescription(), "made by the python survey");
    }


    /**
     * An annotation that is not being added to a survey report is created as requested, with no matching, and
     * linked to the described element only if one is named.
     *
     * @throws Exception not expected
     */
    @Test public void testAnnotationOutsideSurveyReportIsCreated() throws Exception
    {
        doReturn("new-annotation").when(handler).createAnnotation(anyString(), any(), any(), any(), any());

        NewElementOptions options = new NewElementOptions();

        options.setAnchorGUID(ASSET_GUID);
        options.setIsOwnAnchor(false);

        AnnotationHandler.AnnotationResult result = handler.createOrReuseAnnotation(USER_ID, options, null, this.getProperties("orders"), null, null, true);

        assertTrue(result.created());

        ArgumentCaptor<NewElementOptions> createOptions = ArgumentCaptor.forClass(NewElementOptions.class);

        verify(handler).createAnnotation(anyString(), createOptions.capture(), isNull(), any(), isNull());
        assertSame(createOptions.getValue(), options);
        verify(handler, never()).getAnnotationsForElement(anyString(), anyString(), any());
        verify(handler, never()).linkAnnotationToDescribedElement(anyString(), anyString(), anyString(), any(), any());
        verify(openMetadataClient, never()).getMetadataElementByGUID(anyString(), anyString(), any());

        handler.createOrReuseAnnotation(USER_ID, options, null, this.getProperties("orders"), null, COLUMN_GUID, true);

        verify(handler).linkAnnotationToDescribedElement(anyString(), eq(COLUMN_GUID), eq("new-annotation"), any(), any());
    }


    /**
     * A ReportedAnnotation parent that is not a survey report is rejected before anything is created.
     *
     * @throws Exception not expected
     */
    @Test public void testParentThatIsNotSurveyReportIsRejected() throws Exception
    {
        OpenMetadataElement dataSet = new OpenMetadataElement();

        dataSet.setElementGUID(ASSET_GUID);
        dataSet.setType(this.getType(OpenMetadataType.DATA_SET.typeName));

        when(openMetadataClient.getMetadataElementByGUID(anyString(), eq(ASSET_GUID), any())).thenReturn(dataSet);

        expectThrows(InvalidParameterException.class,
                     () -> handler.createOrReuseAnnotation(USER_ID, this.reportedAnnotationOptions(ASSET_GUID), null, this.getProperties("orders"), null, null, true));

        verify(handler, never()).createAnnotation(anyString(), any(), any(), any(), any());
    }


    /**
     * Every page of candidates is retrieved, so an annotation beyond the first page is still found.
     *
     * @throws Exception not expected
     */
    @Test public void testAllPagesOfCandidatesAreRetrieved() throws Exception
    {
        when(openMetadataClient.getMaxPagingSize()).thenReturn(2);

        List<OpenMetadataRootElement> firstPage  = new ArrayList<>(List.of(this.getAnnotation("a", REPORT_1, "a"),
                                                                           this.getAnnotation("b", REPORT_1, "b")));
        List<OpenMetadataRootElement> secondPage = new ArrayList<>(List.of(this.getAnnotation("c", REPORT_1, "c"),
                                                                           this.getAnnotation("d", REPORT_1, "d")));
        List<OpenMetadataRootElement> thirdPage  = new ArrayList<>(List.of(this.getAnnotation("e", REPORT_1, "e")));

        doReturn(firstPage, secondPage, thirdPage).when(handler).getAnnotationsForElement(anyString(), eq(ASSET_GUID), any());

        List<OpenMetadataRootElement> annotations = handler.getAllAnnotationsForElement(USER_ID, ASSET_GUID, new QueryOptions());

        assertEquals(annotations.size(), 5);

        ArgumentCaptor<QueryOptions> queryOptions = ArgumentCaptor.forClass(QueryOptions.class);

        verify(handler, times(3)).getAnnotationsForElement(anyString(), eq(ASSET_GUID), queryOptions.capture());
        assertEquals(queryOptions.getAllValues().get(0).getStartFrom(), 0);
        assertEquals(queryOptions.getAllValues().get(1).getStartFrom(), 2);
        assertEquals(queryOptions.getAllValues().get(2).getStartFrom(), 4);
        assertEquals(queryOptions.getAllValues().get(2).getPageSize(), 2);
    }


    /**
     * Set up a survey report in the mocked store.
     *
     * @param reportGUID unique identifier of the report
     * @param anchorGUID its anchor (null for no Anchors classification)
     * @throws Exception not expected
     */
    private void surveyReport(String reportGUID,
                              String anchorGUID) throws Exception
    {
        OpenMetadataElement report = new OpenMetadataElement();

        report.setElementGUID(reportGUID);
        report.setType(this.getType(OpenMetadataType.SURVEY_REPORT.typeName));

        if (anchorGUID != null)
        {
            AttachedClassification anchors = new AttachedClassification();

            anchors.setClassificationName(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName);
            anchors.setClassificationProperties(propertyHelper.addStringProperty(null, OpenMetadataProperty.ANCHOR_GUID.name, anchorGUID));

            report.setClassifications(List.of(anchors));
        }

        when(openMetadataClient.getMetadataElementByGUID(anyString(), eq(reportGUID), any())).thenReturn(report);
    }


    /**
     * Link a survey report to the element it describes (ReportSubject) in the mocked store.
     *
     * @param reportGUID unique identifier of the report
     * @param subjectGUID unique identifier of the element it describes
     * @throws Exception not expected
     */
    private void reportSubject(String reportGUID,
                               String subjectGUID) throws Exception
    {
        OpenMetadataElement subject = new OpenMetadataElement();

        subject.setElementGUID(subjectGUID);
        subject.setType(this.getType(OpenMetadataType.DATA_SET.typeName));

        RelatedMetadataElement relatedElement = new RelatedMetadataElement();

        relatedElement.setElement(subject);
        relatedElement.setElementAtEnd1(true);

        RelatedMetadataElementList relatedElements = new RelatedMetadataElementList();

        relatedElements.setElementList(List.of(relatedElement));

        when(openMetadataClient.getRelatedMetadataElements(anyString(),
                                                           eq(reportGUID),
                                                           eq(2),
                                                           eq(OpenMetadataType.REPORT_SUBJECT_RELATIONSHIP.typeName),
                                                           any())).thenReturn(relatedElements);
    }


    /**
     * Set up the annotations that already describe an element.
     *
     * @param elementGUID described element
     * @param annotation the annotation that describes it
     * @throws Exception not expected
     */
    private void candidates(String                  elementGUID,
                            OpenMetadataRootElement annotation) throws Exception
    {
        doReturn(new ArrayList<>(List.of(annotation))).when(handler).getAnnotationsForElement(anyString(), eq(elementGUID), any());
    }


    /**
     * The options a survey engine sends to add an annotation to a survey report.
     *
     * @param reportGUID survey report
     * @return options
     */
    private NewElementOptions reportedAnnotationOptions(String reportGUID)
    {
        NewElementOptions options = new NewElementOptions();

        options.setIsOwnAnchor(false);
        options.setParentGUID(reportGUID);
        options.setParentRelationshipTypeName(OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName);
        options.setParentAtEnd1(true);

        return options;
    }


    /**
     * Return an element type.
     *
     * @param typeName name of the type
     * @return type
     */
    private ElementType getType(String typeName)
    {
        ElementType type = new ElementType();

        type.setTypeName(typeName);

        return type;
    }


    /**
     * Annotation properties as a survey would build them; the qualified name is unique each time.
     *
     * @param tableName distinguishes one annotation from another
     * @return properties
     */
    private ResourceMeasureAnnotationProperties getProperties(String tableName)
    {
        ResourceMeasureAnnotationProperties properties = new ResourceMeasureAnnotationProperties();

        properties.setQualifiedName("Annotation::" + tableName + "::" + Math.random());
        properties.setAnnotationType("Table Measurements");
        properties.setAnnotationSubject(tableName);
        properties.setResourceProperties(Map.of("tableName", tableName, "rowCount", "42"));

        return properties;
    }


    /**
     * An annotation as it is retrieved from the store: anchored to the asset and linked to one report.
     *
     * @param guid unique identifier
     * @param reportGUID the report it is linked to
     * @param tableName distinguishes one annotation from another
     * @return annotation
     */
    private OpenMetadataRootElement getAnnotation(String guid,
                                                  String reportGUID,
                                                  String tableName)
    {
        ElementHeader elementHeader = new ElementHeader();
        elementHeader.setGUID(guid);

        ElementType elementType = new ElementType();
        elementType.setTypeName(OpenMetadataType.RESOURCE_MEASURE_ANNOTATION.typeName);
        elementHeader.setType(elementType);

        ElementVersions versions = new ElementVersions();
        versions.setCreateTime(new Date(1000L));
        elementHeader.setVersions(versions);

        AnchorsProperties anchorsProperties = new AnchorsProperties();
        anchorsProperties.setAnchorGUID(ASSET_GUID);

        ElementClassification anchor = new ElementClassification();
        anchor.setClassificationProperties(anchorsProperties);
        elementHeader.setAnchor(anchor);

        ElementHeader reportHeader = new ElementHeader();
        reportHeader.setGUID(reportGUID);

        MetadataElementSummary report = new MetadataElementSummary();
        report.setElementHeader(reportHeader);

        RelatedMetadataElementSummary reportedAnnotation = new RelatedMetadataElementSummary();
        reportedAnnotation.setRelatedElement(report);

        OpenMetadataRootElement annotation = new OpenMetadataRootElement();
        annotation.setElementHeader(elementHeader);

        /*
         * A stored annotation has the measurement properties that are set when it is added to a report.
         */
        ResourceMeasureAnnotationProperties properties = this.getProperties(tableName);

        properties.setMeasurementTime(new Date(2000L));
        properties.setMeasurementState(MeasurementState.MEASURED.getName());

        annotation.setProperties(properties);
        annotation.setFromSurveyReports(List.of(reportedAnnotation));

        return annotation;
    }
}
