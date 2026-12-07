/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.unitycatalog.survey;

import org.odpi.openmetadata.adapters.connectors.unitycatalog.controls.UnityCatalogSurveyRequestParameter;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.properties.CatalogInfo;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.properties.FunctionInfo;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.properties.ModelVersionInfo;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.properties.RegisteredModelInfo;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.properties.SchemaInfo;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.properties.TableInfo;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.properties.VolumeInfo;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.resource.OSSUnityCatalogResourceConnector;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementHeader;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.AnnotationStore;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyActionServiceConnector;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyAssetStore;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyContext;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnalysisStep;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyRequestParameter;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;


/**
 * Verify the annotationSubject of the annotations the Unity Catalog surveys record.
 * <br><br>
 * The server, catalog and schema surveys all run against the Unity Catalog server's asset and attach every
 * annotation to it.  An existing annotation is reused when it has the same type, annotationType and annotationSubject
 * and describes the same element, so the annotationSubject is all that keeps the findings of one survey from
 * overwriting those of another: the server's from a catalog's, one catalog's from another's, a catalog's from a
 * schema's.
 */
public class OSSUnityCatalogSurveyAnnotationSubjectTest
{
    private static final String ASSET_GUID           = "uc-server-asset-guid";
    private static final String SERVER_QUALIFIED_NAME = "UnityCatalogServer::test-server";


    /**
     * Resource connector serving two catalogs, each with one schema holding one table, model and function.
     */
    private static class FakeResourceConnector extends OSSUnityCatalogResourceConnector
    {
        @Override
        public void start()
        {
        }


        @Override
        public List<CatalogInfo> listCatalogs()
        {
            List<CatalogInfo> catalogs = new ArrayList<>();

            for (String catalogName : List.of("cat1", "cat2"))
            {
                CatalogInfo catalogInfo = new CatalogInfo();
                catalogInfo.setName(catalogName);
                catalogs.add(catalogInfo);
            }

            return catalogs;
        }


        @Override
        public List<SchemaInfo> listSchemas(String catalogName)
        {
            SchemaInfo schemaInfo = new SchemaInfo();

            schemaInfo.setName("sch");
            schemaInfo.setFull_name(catalogName + ".sch");

            return List.of(schemaInfo);
        }


        @Override
        public List<VolumeInfo> listVolumes(String catalogName,
                                            String schemaName)
        {
            return new ArrayList<>();
        }


        @Override
        public List<TableInfo> listTables(String catalogName,
                                          String schemaName)
        {
            TableInfo tableInfo = new TableInfo();

            tableInfo.setCatalog_name(catalogName);
            tableInfo.setSchema_name(schemaName);
            tableInfo.setName("t1");

            return List.of(tableInfo);
        }


        @Override
        public List<RegisteredModelInfo> listRegisteredModels(String catalogName,
                                                              String schemaName)
        {
            return new ArrayList<>();
        }


        @Override
        public List<ModelVersionInfo> listModelVersions(String fullName)
        {
            return new ArrayList<>();
        }


        @Override
        public List<FunctionInfo> listFunctions(String catalogName,
                                                String schemaName)
        {
            return new ArrayList<>();
        }
    }


    /**
     * The server survey's annotations describe the server, so their subject is the server asset's qualified name.
     *
     * @throws Exception not expected
     */
    @Test public void testServerSurveySubject() throws Exception
    {
        List<AnnotationProperties> annotations = this.runSurvey(new OSSUnityCatalogServerSurveyService(), Map.of());

        assertEquals(annotations.size(), 9, annotations.toString());
        assertAllSubjects(annotations, SERVER_QUALIFIED_NAME);
    }


    /**
     * The catalog survey's annotations describe the catalog, so their subject is the catalog name - and the
     * annotations of two catalogs do not collide.
     *
     * @throws Exception not expected
     */
    @Test public void testCatalogSurveySubject() throws Exception
    {
        List<AnnotationProperties> cat1Annotations = this.runSurvey(new OSSUnityCatalogInsideCatalogSurveyService(),
                                                                    Map.of(UnityCatalogSurveyRequestParameter.CATALOG_NAME.getName(), "cat1"));
        List<AnnotationProperties> cat2Annotations = this.runSurvey(new OSSUnityCatalogInsideCatalogSurveyService(),
                                                                    Map.of(UnityCatalogSurveyRequestParameter.CATALOG_NAME.getName(), "cat2"));

        assertEquals(cat1Annotations.size(), 8, cat1Annotations.toString());
        assertAllSubjects(cat1Annotations, "cat1");
        assertAllSubjects(cat2Annotations, "cat2");
    }


    /**
     * The schema survey's annotations describe the schema, so their subject is the two-part schema name.  Together
     * with the other surveys, no two annotations would be taken for the same finding.
     *
     * @throws Exception not expected
     */
    @Test public void testSchemaSurveySubjectAndNoCollisions() throws Exception
    {
        List<AnnotationProperties> schemaAnnotations = this.runSurvey(new OSSUnityCatalogInsideSchemaSurveyService(),
                                                                      Map.of(UnityCatalogSurveyRequestParameter.CATALOG_NAME.getName(), "cat1",
                                                                             UnityCatalogSurveyRequestParameter.SCHEMA_NAME.getName(), "sch"));

        assertEquals(schemaAnnotations.size(), 7, schemaAnnotations.toString());
        assertAllSubjects(schemaAnnotations, "cat1.sch");

        List<AnnotationProperties> allAnnotations = new ArrayList<>(schemaAnnotations);

        allAnnotations.addAll(this.runSurvey(new OSSUnityCatalogServerSurveyService(), Map.of()));
        allAnnotations.addAll(this.runSurvey(new OSSUnityCatalogInsideCatalogSurveyService(),
                                             Map.of(UnityCatalogSurveyRequestParameter.CATALOG_NAME.getName(), "cat1")));
        allAnnotations.addAll(this.runSurvey(new OSSUnityCatalogInsideCatalogSurveyService(),
                                             Map.of(UnityCatalogSurveyRequestParameter.CATALOG_NAME.getName(), "cat2")));

        Set<String> findings = new HashSet<>();

        for (AnnotationProperties annotation : allAnnotations)
        {
            String finding = annotation.getClass().getSimpleName() + "|" + annotation.getAnnotationType() + "|" + annotation.getAnnotationSubject();

            assertTrue(findings.add(finding), "Two annotations would be taken for the same finding: " + finding);
        }
    }


    /**
     * Check every annotation has the expected subject.
     *
     * @param annotations annotations stored
     * @param expectedSubject subject they should all have
     */
    private static void assertAllSubjects(List<AnnotationProperties> annotations,
                                          String                     expectedSubject)
    {
        assertFalse(annotations.isEmpty());

        for (AnnotationProperties annotation : annotations)
        {
            assertEquals(annotation.getAnnotationSubject(), expectedSubject, annotation.getAnnotationType());
        }
    }


    /**
     * Run a survey against the fake server, stopping before the inventory is written.
     *
     * @param survey survey service
     * @param requestParameters request parameters for the survey
     * @return annotations it stored, in order
     * @throws Exception not expected
     */
    private List<AnnotationProperties> runSurvey(SurveyActionServiceConnector survey,
                                                 Map<String, String>          requestParameters) throws Exception
    {
        List<AnnotationProperties> annotations = new ArrayList<>();

        survey.initialize("uc-survey", new Connection());
        survey.setAuditLog(mock(AuditLog.class));
        survey.setSurveyContext(this.getSurveyContext(requestParameters, annotations));
        survey.start();

        return annotations;
    }


    /**
     * A mocked survey context for the server asset.  The annotation store records each annotation it is asked to store.
     *
     * @param suppliedRequestParameters request parameters for the survey
     * @param annotations receives the stored annotations
     * @return survey context
     * @throws Exception not expected
     */
    private SurveyContext getSurveyContext(Map<String, String>        suppliedRequestParameters,
                                           List<AnnotationProperties> annotations) throws Exception
    {
        SurveyContext   surveyContext   = mock(SurveyContext.class);
        AnnotationStore annotationStore = mock(AnnotationStore.class);
        String[]        currentStep     = new String[1];

        doAnswer(invocation -> { currentStep[0] = invocation.getArgument(0); return null; }).when(annotationStore).setAnalysisStep(anyString());
        doAnswer(invocation -> currentStep[0]).when(annotationStore).getAnalysisStep();
        doAnswer(invocation ->
                 {
                     annotations.add(invocation.getArgument(0));
                     return "annotation-guid-" + annotations.size();
                 }).when(annotationStore).addAnnotation(any(AnnotationProperties.class), isNull());
        when(annotationStore.getSurveyReportGUID()).thenReturn("survey-report-guid");

        Map<String, String> requestParameters = new HashMap<>(suppliedRequestParameters);

        requestParameters.put(SurveyRequestParameter.FINAL_ANALYSIS_STEP.getName(), AnalysisStep.PROFILING_ASSOCIATED_RESOURCES.getName());

        ElementType elementType = new ElementType();

        elementType.setTypeName(OpenMetadataType.SOFTWARE_SERVER.typeName);

        ElementHeader elementHeader = new ElementHeader();

        elementHeader.setGUID(ASSET_GUID);
        elementHeader.setType(elementType);

        OpenMetadataRootElement assetElement = new OpenMetadataRootElement();

        assetElement.setElementHeader(elementHeader);

        AssetClient assetClient = mock(AssetClient.class);

        when(assetClient.getAssetByGUID(anyString(), any())).thenReturn(assetElement);

        SurveyAssetStore assetStore = mock(SurveyAssetStore.class);

        when(assetStore.getAssetProperties()).thenReturn(assetElement);
        when(assetStore.getConnectorToAsset()).thenReturn(new FakeResourceConnector());
        when(assetStore.getAssetGUID()).thenReturn(ASSET_GUID);
        when(assetStore.getQualifiedName()).thenReturn(SERVER_QUALIFIED_NAME);

        when(surveyContext.getAnnotationStore()).thenReturn(annotationStore);
        when(surveyContext.getAssetStore()).thenReturn(assetStore);
        when(surveyContext.getAssetClient(anyString())).thenReturn(assetClient);
        when(surveyContext.getRequestParameters()).thenReturn(requestParameters);
        when(surveyContext.getAssetGUID()).thenReturn(ASSET_GUID);

        return surveyContext;
    }
}
