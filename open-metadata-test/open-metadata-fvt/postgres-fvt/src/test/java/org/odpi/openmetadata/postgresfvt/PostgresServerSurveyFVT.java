/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.postgresfvt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adapters.connectors.postgres.controls.PostgresConfigurationProperty;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opengovernance.properties.EngineActionElement;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnalysisStep;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyActionTarget;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyDatabaseAnnotationType;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyRequestParameter;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.DatabaseAccessStatus;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.RelationalDatabaseMetric;

import java.io.File;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs the PostgreSQL content pack's "create and survey" governance action process against a real PostgreSQL
 * server, through the Automated Curation API, and checks what came back.
 * <br>
 * This is the suite's longest chain, and every link in it is a different component:
 * <ol>
 *     <li>the <b>view server</b> accepts the request and records an engine action;</li>
 *     <li>the <b>engine host</b> hears about it on the Open Governance out topic and claims it;</li>
 *     <li><b>step 1</b> runs the Core content pack's create-asset service, which builds a PostgreSQL server
 *     asset from the PostgreSQL catalog template, substituting the placeholder values supplied as request
 *     parameters;</li>
 *     <li><b>step 2</b> runs the <b>PostgreSQL server survey action service</b> - the connector this suite
 *     exists to test - which uses the asset's own connection to reach the database server, reads its
 *     catalogue, and writes what it found as annotations on a new survey report;</li>
 *     <li><b>step 3</b> writes that report out as a markdown document.</li>
 * </ol>
 * So a passing run says the connector works <em>and</em> that everything needed to reach it is wired up.  A
 * failing one is diagnosable because the process is followed step by step: the failure names the step, the
 * request type and the governance engine, and the completion message the service itself recorded.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class PostgresServerSurveyFVT
{
    private static final PropertyHelper propertyHelper = new PropertyHelper();

    /**
     * The governance action process under test.  Also referenced by {@link AutomatedCurationFVT}, which checks
     * that a curator would be offered it in the first place.
     */
    static final String CREATE_AND_SURVEY_PROCESS = "PostgreSQLServer:CreateAndSurveyGovernanceActionProcess";

    /**
     * Where the third step is asked to write its markdown report.  Under {@code build} so that a run leaves
     * nothing behind in the source tree, and so that the file can be checked for.
     */
    private static final String REPORT_DIRECTORY = "build/postgres-fvt-data/survey-reports";

    /**
     * Where the report writer puts its reports when it is not told otherwise.  Relative to this module's
     * directory, and outside {@code build}, which is why the suite asks for somewhere else.  Only used to
     * make the failure message useful when the report turns up here rather than where it was asked for.
     */
    private static final String SURVEY_REPORT_DEFAULT_DIRECTORY = "surveys/survey-reports";


    /**
     * Create a PostgreSQL server asset, survey the server it points at, and check the survey produced a report
     * with annotations in it.
     * <br>
     * The survey is scoped to this suite's own database with {@code includeDatabaseList}.  That is not just to
     * keep the run short: a survey of a shared development server would produce a different report every time
     * it ran, and there would be nothing specific to assert about it.
     *
     * @throws Exception the process failed, or produced something other than what was asked for
     */
    @Test
    @DisplayName("The create-and-survey process catalogues a PostgreSQL server and surveys it")
    public void testCreateAndSurveyProcess() throws Exception
    {
        String serverName    = PostgresFvtTestSupport.serverUnderTestName("survey");
        String qualifiedName = PostgresFvtTestSupport.serverAssetQualifiedName(serverName);

        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext(DeleteMethod.PURGE).getOpenMetadataStore();

        String newAssetGUID     = null;
        String surveyReportGUID = null;

        try
        {
            Map<String, String> requestParameters = new HashMap<>(PostgresFvtTestSupport.serverTemplatePlaceholders(serverName));

            /*
             * These are passed to every step of the process.  Step 1 ignores them, step 2 uses the database
             * and schema lists to scope the survey, and step 3 uses the report directory.  A process's request
             * parameters are shared by all of its steps, which is why a name that means nothing to one step
             * does no harm.
             *
             * The schema list matters as much as the database list.  The suite's database is, by default, the
             * shared one that every FVT suite's repository lives in - and a local quickstart's too - so an
             * unscoped survey writes an annotation for every column of a dozen repository schemas and cannot
             * finish inside the wait.  Only the schema this suite builds is surveyed.
             */
            requestParameters.put(PostgresConfigurationProperty.INCLUDE_DATABASE_LIST.getName(),
                                  PostgresFvtTestSupport.getDatabaseName());
            requestParameters.put(PostgresConfigurationProperty.INCLUDE_SCHEMA_NAMES.getName(),
                                  PostgresFvtTestSupport.getSchemaName());
            requestParameters.put("reportDirectory", REPORT_DIRECTORY);

            String processInstanceGUID = new AutomatedCurationClient().initiateGovernanceActionProcess(CREATE_AND_SURVEY_PROCESS,
                                                                                                         requestParameters,
                                                                                                         null);

            assertNotNull(processInstanceGUID,
                          "The Automated Curation service accepted the request to run " + CREATE_AND_SURVEY_PROCESS
                                  + " but returned no process instance to follow.");

            List<EngineActionElement> steps = new EngineActionWaiter().waitForProcess(processInstanceGUID,
                                                                                       CREATE_AND_SURVEY_PROCESS);

            assertTrue(steps.size() >= 2,
                       "The create-and-survey process ran " + steps.size() + " step(s).  It is defined with three - create the"
                               + " asset, survey it, then write the report - so a run that stops earlier means a step's completion"
                               + " guard did not trigger the next one.");

            /*
             * The asset.  Its GUID comes from the action target the create service recorded when it completed,
             * which is also how the process hands the asset to the survey step - so reading it back checks the
             * hand-off as well as the creation.  The whole process is searched rather than one step, because a
             * completion action target is attached to the step that follows the one that produced it.
             */
            newAssetGUID = EngineActionWaiter.getActionTargetGUID(steps, ActionTarget.NEW_ASSET.getName());

            assertNotNull(newAssetGUID,
                          "No step of " + CREATE_AND_SURVEY_PROCESS + " recorded a '" + ActionTarget.NEW_ASSET.getName()
                                  + "' action target, so the survey step had nothing to survey.");

            OpenMetadataElement newAsset = openMetadataStore.getMetadataElementByGUID(newAssetGUID);

            assertNotNull(newAsset, "The asset the process created cannot be read back from the repository.");

            assertEquals(qualifiedName,
                         PostgresFvtTestSupport.getStringProperty(newAsset, OpenMetadataProperty.QUALIFIED_NAME.name),
                         "The process created an asset with an unexpected qualified name.");

            List<String> survivingPlaceholders = PostgresFvtTestSupport.findPlaceholders("the catalogued PostgreSQL server",
                                                                                          newAsset.getElementProperties());

            assertTrue(survivingPlaceholders.isEmpty(),
                       "The asset the process created still carries unsubstituted placeholders: " + survivingPlaceholders);

            /*
             * Step 2 - the survey report.  The survey action service records it as an action target when it
             * completes, which is the only place its GUID is published.
             */
            surveyReportGUID = EngineActionWaiter.getActionTargetGUID(steps, SurveyActionTarget.SURVEY_REPORT.getName());

            assertNotNull(surveyReportGUID,
                          "No step of " + CREATE_AND_SURVEY_PROCESS + " recorded a '"
                                  + SurveyActionTarget.SURVEY_REPORT.getName() + "' action target, so the survey did not"
                                  + " produce a report.");

            OpenMetadataElement surveyReport = openMetadataStore.getMetadataElementByGUID(surveyReportGUID);

            assertNotNull(surveyReport, "The survey report cannot be read back from the repository.");

            assertTrue(surveyReport.getType().getTypeName().contains(OpenMetadataType.SURVEY_REPORT.typeName)
                               || OpenMetadataType.SURVEY_REPORT.typeName.equals(surveyReport.getType().getTypeName()),
                       "The element the survey recorded as its report is a " + surveyReport.getType().getTypeName()
                               + " rather than a " + OpenMetadataType.SURVEY_REPORT.typeName + ".");

            /*
             * The annotations are the survey's actual findings.  A report with none means the service ran,
             * connected, and found nothing to say - which for a server that this suite has just created a
             * database on would be a defect in the connector rather than an empty server.
             */
            List<String> annotationTypes = getAnnotationTypes(openMetadataStore, surveyReportGUID);

            assertFalse(annotationTypes.isEmpty(),
                        "The survey of " + serverName + " produced a report with no annotations on it.  The PostgreSQL server"
                                + " survey service records what it found as annotations, so an empty report means it reached the"
                                + " server and extracted nothing - check the audit log for what it saw.");

            /*
             * Summarised by type rather than listed.  A survey of a real server produces hundreds of
             * annotations, and printing them one by one put a single unreadable line of several thousand
             * words into the log - which is where this suite's failures have to be diagnosed from.
             */
            Map<String, Integer> annotationTypeCounts = new TreeMap<>();

            for (String annotationType : annotationTypes)
            {
                annotationTypeCounts.put(annotationType, annotationTypeCounts.getOrDefault(annotationType, 0) + 1);
            }

            System.out.println("postgres-fvt: survey of " + serverName + " produced " + annotationTypes.size()
                                       + " annotation(s) of " + annotationTypeCounts.size() + " type(s): " + annotationTypeCounts);

            /*
             * Step 3 - the markdown report.  Checking for the file is what shows the last step really ran,
             * rather than merely being reported as complete.
             */
            if (steps.size() >= 3)
            {
                /*
                 * Checked in the directory the process asked for, not just anywhere.  The reportDirectory
                 * request parameter is given to the process, and the report is written by its last step - so
                 * a report that turns up in the report writer's own default location instead means the
                 * parameter was lost somewhere between the two, which is worth failing for.
                 */
                File requestedDirectory = new File(REPORT_DIRECTORY);

                assertTrue(containsMarkdownReport(requestedDirectory),
                           "The final step of " + CREATE_AND_SURVEY_PROCESS + " completed but wrote no markdown report into "
                                   + requestedDirectory.getAbsolutePath()
                                   + (containsMarkdownReport(new File(SURVEY_REPORT_DEFAULT_DIRECTORY))
                                              ? " - it wrote one into " + new File(SURVEY_REPORT_DEFAULT_DIRECTORY).getAbsolutePath()
                                                        + " instead, so the reportDirectory request parameter did not reach the step"
                                                        + " that writes the report."
                                              : "."));
            }
        }
        finally
        {
            /*
             * The report is purged first: it is anchored to the asset, so deleting the asset first would take
             * it with it and leave this call deleting something that is already gone.  Both are best-effort.
             */
            if (surveyReportGUID != null)
            {
                PostgresFvtTestSupport.purgeElement(openMetadataStore, surveyReportGUID);
            }

            if (newAssetGUID != null)
            {
                PostgresFvtTestSupport.purgeElement(openMetadataStore, newAssetGUID);
            }
        }
    }


    /**
     * Survey an asset and then delete it, and check that the survey report and every annotation on it went too.
     * <br>
     * A survey leaves a subgraph behind it, all of it anchored to the asset: the report, and each annotation
     * the report reports.  Annotations are anchored to the asset rather than to a report because one annotation
     * is reused by every survey run that finds the same thing, so it can belong to many reports.  Deleting the
     * asset must therefore take the report and every annotation with it.
     * <br>
     * This is worth its own test because getting it wrong is invisible.  The asset goes, the report goes, the
     * delete reports success, and the annotations simply stay - orphaned, anchored to an asset that no longer
     * exists, and unreachable by any search that goes through an anchor, so nothing tidies them up afterwards
     * either.  They accumulate silently until a later survey of the same asset trips over one of them: the
     * report printer walks a soft-deleted annotation, that step fails, and the failure surfaces as "the survey
     * produced no report" on a completely different test.  This suite had 17,000 such annotations in its
     * repository, spanning a month, before anyone noticed.
     * <br>
     * The delete is done the way an operator would do it - through the content pack's delete process - rather
     * than by calling the repository directly, so a passing run says the whole operator path cascades, not just
     * the handler underneath it.
     *
     * @throws Exception the process failed, or left part of the survey behind
     */
    @Test
    @DisplayName("Deleting a surveyed asset removes its survey report and the report's annotations")
    public void testDeletingSurveyedAssetRemovesItsAnnotations() throws Exception
    {
        String serverName    = PostgresFvtTestSupport.serverUnderTestName("survey-delete");
        String qualifiedName = PostgresFvtTestSupport.serverAssetQualifiedName(serverName);

        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext(DeleteMethod.PURGE).getOpenMetadataStore();

        String       newAssetGUID     = null;
        String       surveyReportGUID = null;
        List<String> annotationGUIDs  = new ArrayList<>();

        try
        {
            Map<String, String> requestParameters = new HashMap<>(PostgresFvtTestSupport.serverTemplatePlaceholders(serverName));

            requestParameters.put(PostgresConfigurationProperty.INCLUDE_DATABASE_LIST.getName(),
                                  PostgresFvtTestSupport.getDatabaseName());
            requestParameters.put(PostgresConfigurationProperty.INCLUDE_SCHEMA_NAMES.getName(),
                                  PostgresFvtTestSupport.getSchemaName());
            requestParameters.put("reportDirectory", REPORT_DIRECTORY);

            String processInstanceGUID = new AutomatedCurationClient().initiateGovernanceActionProcess(CREATE_AND_SURVEY_PROCESS,
                                                                                                         requestParameters,
                                                                                                         null);

            assertNotNull(processInstanceGUID,
                          "The Automated Curation service accepted the request to run " + CREATE_AND_SURVEY_PROCESS
                                  + " but returned no process instance to follow.");

            List<EngineActionElement> steps = new EngineActionWaiter().waitForProcess(processInstanceGUID,
                                                                                       CREATE_AND_SURVEY_PROCESS);

            newAssetGUID     = EngineActionWaiter.getActionTargetGUID(steps, ActionTarget.NEW_ASSET.getName());
            surveyReportGUID = EngineActionWaiter.getActionTargetGUID(steps, SurveyActionTarget.SURVEY_REPORT.getName());

            assertNotNull(newAssetGUID, "The survey process created no asset, so there is nothing to delete.");
            assertNotNull(surveyReportGUID, "The survey process produced no report, so there is no subgraph to check.");

            annotationGUIDs = getAnnotationGUIDs(openMetadataStore, surveyReportGUID);

            assertFalse(annotationGUIDs.isEmpty(),
                        "The survey of " + serverName + " produced a report with no annotations, so this test would pass"
                                + " without checking anything.  The cascade it exists to verify needs a report that has"
                                + " something anchored to it.");

            System.out.println("postgres-fvt: surveyed " + serverName + " - report " + surveyReportGUID + " has "
                                       + annotationGUIDs.size() + " annotation(s); deleting the asset");

            /*
             * Delete the asset, the way an operator would.
             */
            String deleteInstanceGUID = new AutomatedCurationClient().initiateGovernanceActionProcess(PostgresServerCatalogFVT.DELETE_ASSET_PROCESS,
                                                                                                        requestParameters,
                                                                                                        null);

            assertNotNull(deleteInstanceGUID,
                          "The Automated Curation service accepted the request to run "
                                  + PostgresServerCatalogFVT.DELETE_ASSET_PROCESS + " but returned no process instance to follow.");

            new EngineActionWaiter().waitForProcess(deleteInstanceGUID, PostgresServerCatalogFVT.DELETE_ASSET_PROCESS);

            /*
             * The asset itself.
             */
            OpenMetadataElement deletedAsset = openMetadataStore.getMetadataElementByUniqueName(qualifiedName,
                                                                                                 OpenMetadataProperty.QUALIFIED_NAME.name);

            assertNull(deletedAsset,
                       "The delete process completed but " + qualifiedName + " is still in the repository.");

            /*
             * The report, which is anchored to the asset.
             */
            assertTrue(isGone(openMetadataStore, surveyReportGUID),
                       "The asset was deleted but its survey report " + surveyReportGUID + " is still retrievable."
                               + "  The report is anchored to the asset, so a cascading delete should have taken it.");

            /*
             * The point of the test: the annotations, which are anchored to the asset too.
             */
            List<String> survivors = new ArrayList<>();

            for (String annotationGUID : annotationGUIDs)
            {
                if (! isGone(openMetadataStore, annotationGUID))
                {
                    survivors.add(annotationGUID);
                }
            }

            assertTrue(survivors.isEmpty(),
                       survivors.size() + " of the " + annotationGUIDs.size() + " annotation(s) on survey report "
                               + surveyReportGUID + " survived the delete of the asset they belong to: " + survivors
                               + ".  Each annotation is anchored to the asset, so a cascading delete should have taken it."
                               + "  Survivors are anchored to an element that no longer exists, and nothing will ever find"
                               + " them again.");

            System.out.println("postgres-fvt: delete of " + serverName + " removed the asset, its report and all "
                                       + annotationGUIDs.size() + " annotation(s)");

            assertFalse(steps.isEmpty(), "The survey process ran no steps.");
        }
        finally
        {
            /*
             * Best-effort, and harmless when the delete process did its job.  The annotations and the report go
             * before the asset because they are anchored to it - so a partial failure above still leaves nothing
             * for the next run.
             */
            for (String annotationGUID : annotationGUIDs)
            {
                PostgresFvtTestSupport.purgeElement(openMetadataStore, annotationGUID);
            }

            if (surveyReportGUID != null)
            {
                PostgresFvtTestSupport.purgeElement(openMetadataStore, surveyReportGUID);
            }

            if (newAssetGUID != null)
            {
                PostgresFvtTestSupport.purgeElement(openMetadataStore, newAssetGUID);
            }
        }
    }


    /**
     * Ask the survey to stop after its database-level step, and check that it did: the report holds the
     * measurements of the database and nothing from the schemas, and records Profiling Associated Resources as
     * the last analysis step it ran.
     * <br>
     * finalAnalysisStep is a standard control for every survey, and the server survey advertises the values it
     * accepts in its specification.  A survey that ignored it would run to completion and write table and column
     * annotations, which is what this test looks for.
     *
     * @throws Exception the process failed, or the survey ran past the requested step
     */
    @Test
    @DisplayName("A server survey stops after the final analysis step requested")
    public void testSurveyStopsAfterFinalAnalysisStep() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext(DeleteMethod.PURGE).getOpenMetadataStore();
        String[]          guids             = new String[2];

        try
        {
            String surveyReportGUID = this.runSurveyToFinalAnalysisStep("stopdb",
                                                                        AnalysisStep.PROFILING_ASSOCIATED_RESOURCES,
                                                                        guids);

            List<String> annotationTypes = getAnnotationTypes(openMetadataStore, surveyReportGUID);

            assertFalse(annotationTypes.isEmpty(),
                        "The survey stopped after " + AnalysisStep.PROFILING_ASSOCIATED_RESOURCES.getName()
                                + " but recorded nothing.  It should record the measurements of each database it reached.");

            for (String annotationType : annotationTypes)
            {
                assertEquals(SurveyDatabaseAnnotationType.DATABASE_MEASUREMENTS.getName(),
                             annotationType,
                             "The survey was asked to stop after " + AnalysisStep.PROFILING_ASSOCIATED_RESOURCES.getName()
                                     + " but recorded a '" + annotationType + "' annotation, so it went on to survey the schemas.");
            }

            assertEquals(AnalysisStep.PROFILING_ASSOCIATED_RESOURCES.getName(),
                         PostgresFvtTestSupport.getStringProperty(openMetadataStore.getMetadataElementByGUID(surveyReportGUID),
                                                                  OpenMetadataProperty.ANALYSIS_STEP.name),
                         "The survey report does not record the step the survey stopped after.");
        }
        finally
        {
            this.purgeSurvey(openMetadataStore, guids);
        }
    }


    /**
     * Ask the survey to stop after checking its asset.  It still produces a report, but with no annotations,
     * because no step that measures anything has run.
     *
     * @throws Exception the process failed, or the survey ran past the requested step
     */
    @Test
    @DisplayName("A server survey asked to stop after checking its asset records nothing")
    public void testSurveyStopsAfterCheckAsset() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext(DeleteMethod.PURGE).getOpenMetadataStore();
        String[]          guids             = new String[2];

        try
        {
            String surveyReportGUID = this.runSurveyToFinalAnalysisStep("stopcheck", AnalysisStep.CHECK_ASSET, guids);

            List<String> annotationTypes = getAnnotationTypes(openMetadataStore, surveyReportGUID);

            assertTrue(annotationTypes.isEmpty(),
                       "The survey was asked to stop after " + AnalysisStep.CHECK_ASSET.getName() + " but recorded "
                               + annotationTypes.size() + " annotation(s): " + new TreeMap<>(this.countTypes(annotationTypes)));

            assertEquals(AnalysisStep.CHECK_ASSET.getName(),
                         PostgresFvtTestSupport.getStringProperty(openMetadataStore.getMetadataElementByGUID(surveyReportGUID),
                                                                  OpenMetadataProperty.ANALYSIS_STEP.name),
                         "The survey report does not record the step the survey stopped after.");
        }
        finally
        {
            this.purgeSurvey(openMetadataStore, guids);
        }
    }


    /**
     * Survey a server with a database that the survey cannot connect to, and one that is not accepting
     * connections, and check that the survey says so: both have an annotation giving the reason, the survey still
     * completes successfully, and its completion message counts them.
     * <br>
     * The databases are created for this test and dropped afterwards, which needs the CREATEDB privilege.  The
     * test is skipped if the suite's userId does not have it.
     *
     * @throws Exception the process failed, or the databases were not reported
     */
    @Test
    @DisplayName("A server survey reports the databases that it cannot access")
    public void testInaccessibleDatabasesAreReported() throws Exception
    {
        final String noAccessDatabase = "postgres_fvt_no_access";
        final String notOpenDatabase  = "postgres_fvt_not_open";

        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext(DeleteMethod.PURGE).getOpenMetadataStore();
        String[]          guids             = new String[2];

        try (Connection connection = PostgresFvtTestSupport.getServerUnderTestConnection(PostgresFvtTestSupport.getDatabaseName());
             Statement statement = connection.createStatement())
        {
            PostgresFvtTestSupport.assumeCanCreateInaccessibleDatabase(statement);

            try
            {
                statement.execute("drop database if exists " + noAccessDatabase);
                statement.execute("drop database if exists " + notOpenDatabase);
                statement.execute("create database " + noAccessDatabase);
                statement.execute("revoke connect on database " + noAccessDatabase + " from public, current_user");
                statement.execute("create database " + notOpenDatabase + " allow_connections false");

                String serverName = PostgresFvtTestSupport.serverUnderTestName("no-access");

                Map<String, String> requestParameters = new HashMap<>(PostgresFvtTestSupport.serverTemplatePlaceholders(serverName));

                requestParameters.put(PostgresConfigurationProperty.INCLUDE_DATABASE_LIST.getName(),
                                      PostgresFvtTestSupport.getDatabaseName() + "," + noAccessDatabase + "," + notOpenDatabase);
                requestParameters.put(PostgresConfigurationProperty.INCLUDE_SCHEMA_NAMES.getName(),
                                      PostgresFvtTestSupport.getSchemaName());
                requestParameters.put("reportDirectory", REPORT_DIRECTORY);

                String processInstanceGUID = new AutomatedCurationClient().initiateGovernanceActionProcess(CREATE_AND_SURVEY_PROCESS,
                                                                                                             requestParameters,
                                                                                                             null);

                assertNotNull(processInstanceGUID, "The Automated Curation service returned no process instance to follow.");

                List<EngineActionElement> steps = new EngineActionWaiter().waitForProcess(processInstanceGUID, CREATE_AND_SURVEY_PROCESS);

                guids[0] = EngineActionWaiter.getActionTargetGUID(steps, ActionTarget.NEW_ASSET.getName());
                guids[1] = EngineActionWaiter.getActionTargetGUID(steps, SurveyActionTarget.SURVEY_REPORT.getName());

                assertNotNull(guids[1], "The survey produced no report.");

                Map<String, String> accessStatuses = new HashMap<>();

                for (RelatedMetadataElement annotation : getAnnotations(openMetadataStore, guids[1]))
                {
                    if (SurveyDatabaseAnnotationType.DATABASE_MEASUREMENTS.getName().equals(PostgresFvtTestSupport.getStringProperty(annotation.getElement(), OpenMetadataProperty.ANNOTATION_TYPE.name)))
                    {
                        Map<String, String> resourceProperties = propertyHelper.getStringMapFromProperty("postgres-fvt",
                                                                                                         OpenMetadataProperty.RESOURCE_PROPERTIES.name,
                                                                                                         annotation.getElement().getElementProperties(),
                                                                                                         "testInaccessibleDatabasesAreReported");

                        accessStatuses.put(PostgresFvtTestSupport.getStringProperty(annotation.getElement(), OpenMetadataProperty.ANNOTATION_SUBJECT.name),
                                           resourceProperties.get(RelationalDatabaseMetric.ACCESS_STATUS.getDisplayName()));
                    }
                }

                assertEquals(Map.of(PostgresFvtTestSupport.getDatabaseName(), DatabaseAccessStatus.SURVEYED.getDisplayName(),
                                    noAccessDatabase, DatabaseAccessStatus.NO_ACCESS.getDisplayName(),
                                    notOpenDatabase, DatabaseAccessStatus.NOT_OPEN.getDisplayName()),
                             accessStatuses,
                             "The survey report does not show which of the databases could be surveyed.");

                boolean messageFound = false;

                for (EngineActionElement step : steps)
                {
                    String completionMessage = step.getCompletionMessage();

                    if ((completionMessage != null) && (completionMessage.contains("2 of the 3 databases")))
                    {
                        messageFound = true;
                    }
                }

                assertTrue(messageFound, "The survey's completion message does not count the databases that it could not survey.");
            }
            finally
            {
                this.purgeSurvey(openMetadataStore, guids);

                statement.execute("drop database if exists " + noAccessDatabase);
                statement.execute("drop database if exists " + notOpenDatabase);
            }
        }
    }


    /**
     * Run the create-and-survey process against this suite's database with a final analysis step, and return
     * the survey report.
     *
     * @param serverNameSuffix distinguishes the server asset this test creates
     * @param finalAnalysisStep step the survey is to stop after
     * @param guids receives the asset's GUID [0] and the survey report's GUID [1] for clean-up
     * @return unique identifier of the survey report
     * @throws Exception the process failed
     */
    private String runSurveyToFinalAnalysisStep(String       serverNameSuffix,
                                                AnalysisStep finalAnalysisStep,
                                                String[]     guids) throws Exception
    {
        String serverName = PostgresFvtTestSupport.serverUnderTestName(serverNameSuffix);

        Map<String, String> requestParameters = new HashMap<>(PostgresFvtTestSupport.serverTemplatePlaceholders(serverName));

        requestParameters.put(PostgresConfigurationProperty.INCLUDE_DATABASE_LIST.getName(),
                              PostgresFvtTestSupport.getDatabaseName());
        requestParameters.put(PostgresConfigurationProperty.INCLUDE_SCHEMA_NAMES.getName(),
                              PostgresFvtTestSupport.getSchemaName());
        requestParameters.put(SurveyRequestParameter.FINAL_ANALYSIS_STEP.getName(), finalAnalysisStep.getName());
        requestParameters.put("reportDirectory", REPORT_DIRECTORY);

        String processInstanceGUID = new AutomatedCurationClient().initiateGovernanceActionProcess(CREATE_AND_SURVEY_PROCESS,
                                                                                                     requestParameters,
                                                                                                     null);

        assertNotNull(processInstanceGUID, "The Automated Curation service returned no process instance to follow.");

        List<EngineActionElement> steps = new EngineActionWaiter().waitForProcess(processInstanceGUID, CREATE_AND_SURVEY_PROCESS);

        guids[0] = EngineActionWaiter.getActionTargetGUID(steps, ActionTarget.NEW_ASSET.getName());
        guids[1] = EngineActionWaiter.getActionTargetGUID(steps, SurveyActionTarget.SURVEY_REPORT.getName());

        assertNotNull(guids[1],
                      "A survey asked to stop after " + finalAnalysisStep.getName() + " produced no survey report.  Stopping"
                              + " early should end the survey normally, with a report of what it did.");

        return guids[1];
    }


    /**
     * Remove the survey report and the asset a test created.  The report first, since it is anchored to the asset.
     *
     * @param openMetadataStore store to purge from
     * @param guids the asset's GUID [0] and the survey report's GUID [1] (either may be null)
     */
    private void purgeSurvey(OpenMetadataStore openMetadataStore,
                             String[]          guids)
    {
        if (guids[1] != null)
        {
            PostgresFvtTestSupport.purgeElement(openMetadataStore, guids[1]);
        }

        if (guids[0] != null)
        {
            PostgresFvtTestSupport.purgeElement(openMetadataStore, guids[0]);
        }
    }


    /**
     * Count annotations by type, for a readable failure message.
     *
     * @param annotationTypes one entry per annotation
     * @return map from type to count
     */
    private Map<String, Integer> countTypes(List<String> annotationTypes)
    {
        Map<String, Integer> counts = new HashMap<>();

        for (String annotationType : annotationTypes)
        {
            counts.put(annotationType, counts.getOrDefault(annotationType, 0) + 1);
        }

        return counts;
    }


    /**
     * Is this element no longer retrievable?
     * <br>
     * "Gone" is judged the way a consumer would see it: an ordinary read of the element finds nothing.  A
     * soft-deleted element answers either with null or by refusing the read, and both mean the same thing here.
     *
     * @param openMetadataStore store to read from
     * @param elementGUID element to look for
     * @return true if the element cannot be read
     */
    private boolean isGone(OpenMetadataStore openMetadataStore,
                           String            elementGUID)
    {
        try
        {
            return openMetadataStore.getMetadataElementByGUID(elementGUID) == null;
        }
        catch (Exception notRetrievable)
        {
            return true;
        }
    }


    /**
     * Return the unique identifiers of every annotation recorded on one survey report.
     *
     * @param openMetadataStore store to read from
     * @param surveyReportGUID report to read
     * @return annotation guids, empty if the report has none
     * @throws Exception the repository could not be read
     */
    private List<String> getAnnotationGUIDs(OpenMetadataStore openMetadataStore,
                                            String            surveyReportGUID) throws Exception
    {
        List<String> annotationGUIDs = new ArrayList<>();

        for (RelatedMetadataElement annotation : getAnnotations(openMetadataStore, surveyReportGUID))
        {
            annotationGUIDs.add(annotation.getElement().getElementGUID());
        }

        return annotationGUIDs;
    }


    /**
     * Does this directory hold at least one markdown report?
     *
     * @param directory directory to look in
     * @return true if it exists and holds a .md file
     */
    private boolean containsMarkdownReport(File directory)
    {
        File[] reportFiles = directory.listFiles((parent, name) -> name.endsWith(".md"));

        return (reportFiles != null) && (reportFiles.length > 0);
    }


    /**
     * Return the annotation types recorded on one survey report, one entry per annotation.
     *
     * @param openMetadataStore store to read from
     * @param surveyReportGUID report to read
     * @return annotation types, empty if the report has no annotations
     * @throws Exception the repository could not be read
     */
    private List<String> getAnnotationTypes(OpenMetadataStore openMetadataStore,
                                            String            surveyReportGUID) throws Exception
    {
        List<String> annotationTypes = new ArrayList<>();

        for (RelatedMetadataElement annotation : getAnnotations(openMetadataStore, surveyReportGUID))
        {
            String annotationType = PostgresFvtTestSupport.getStringProperty(annotation.getElement(),
                                                                             OpenMetadataProperty.ANNOTATION_TYPE.name);

            annotationTypes.add((annotationType == null) ? annotation.getElement().getType().getTypeName() : annotationType);
        }

        return annotationTypes;
    }


    /**
     * Return <b>every</b> annotation recorded on one survey report, paging to the end of the list.
     * <br>
     * Taking the first page is not good enough for either caller.  A survey of a real database produces more
     * annotations than one page holds, so a single read reports the page size where a count belongs - and the
     * defect this suite exists to catch was a delete cascade that discovered only the first page of an
     * anchor's members and left the rest anchored to an element it had deleted.  An assertion over one page
     * would have passed against exactly that bug, because the annotations it happened to check were the ones
     * the cascade did remove.
     *
     * @param openMetadataStore store to read from
     * @param surveyReportGUID report to read
     * @return the report's annotations, empty if it has none
     * @throws Exception the repository could not be read
     */
    private List<RelatedMetadataElement> getAnnotations(OpenMetadataStore openMetadataStore,
                                                        String            surveyReportGUID) throws Exception
    {
        List<RelatedMetadataElement> annotations = new ArrayList<>();
        Set<String>                  seenGUIDs   = new HashSet<>();
        int                          startFrom   = 0;

        while (true)
        {
            RelatedMetadataElementList page =
                    openMetadataStore.getRelatedMetadataElements(surveyReportGUID,
                                                                 1,
                                                                 OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName,
                                                                 startFrom,
                                                                 PostgresFvtTestSupport.MAX_PAGE_SIZE);

            if ((page == null) || (page.getElementList() == null) || (page.getElementList().isEmpty()))
            {
                break;
            }

            int pageSize   = page.getElementList().size();
            int addedCount = 0;

            for (RelatedMetadataElement annotation : page.getElementList())
            {
                if ((annotation != null) && (annotation.getElement() != null))
                {
                    if (seenGUIDs.add(annotation.getElement().getElementGUID()))
                    {
                        annotations.add(annotation);
                        addedCount = addedCount + 1;
                    }
                }
            }

            if (addedCount == 0)
            {
                /*
                 * The page held nothing new, so the offset is not moving the result set on.  Reading further
                 * would loop for ever - which is how the cascade's own paging failed - so stop instead.
                 */
                break;
            }

            startFrom = startFrom + pageSize;
        }

        return annotations;
    }
}
