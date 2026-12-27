/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.opensurvey;

import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyActionGuard;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.DatabaseAccessStatus;
import org.testng.annotations.Test;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;


/**
 * Verify how a survey selects databases, and how it reports those that it could not survey when it completes.
 */
public class DatabaseAccessStatusReportingTest
{
    /**
     * An asterisk in the include list means everything, so the exclude list still applies.
     */
    @Test public void testWildcardInIncludeList()
    {
        SurveyContext surveyContext = Mockito.mock(SurveyContext.class, Mockito.CALLS_REAL_METHODS);

        assertTrue(surveyContext.elementShouldBeSurveyed("sales", null, List.of("*")));
        assertFalse(surveyContext.elementShouldBeSurveyed("sales", List.of("sales"), List.of("*")));
        assertFalse(surveyContext.elementShouldBeSurveyed("sales", null, List.of("hr")));
        assertTrue(surveyContext.elementShouldBeSurveyed("sales", List.of("sales"), List.of("sales")));
    }


    /**
     * The survey completes successfully, with a message that counts the databases it could not survey.
     *
     * @throws Exception unexpected failure
     */
    @Test public void testCompletionMessageCountsDatabasesNotSurveyed() throws Exception
    {
        Map<String, DatabaseAccessStatus> databaseStatuses = new LinkedHashMap<>();

        databaseStatuses.put("db1", DatabaseAccessStatus.SURVEYED);
        databaseStatuses.put("db2", DatabaseAccessStatus.NO_ACCESS);
        databaseStatuses.put("db3", DatabaseAccessStatus.NO_ACCESS);
        databaseStatuses.put("db4", DatabaseAccessStatus.NOT_OPEN);
        databaseStatuses.put("db5", DatabaseAccessStatus.FAILED);

        SurveyContext surveyContext = this.getSurveyContext();

        this.getSurveyService(surveyContext).recordDatabasesNotSurveyed(databaseStatuses, "databases");

        ArgumentCaptor<AuditLogMessageDefinition> message = ArgumentCaptor.forClass(AuditLogMessageDefinition.class);

        Mockito.verify(surveyContext).recordCompletionStatus(Mockito.eq(SurveyActionGuard.SURVEY_COMPLETED.getCompletionStatus()),
                                                             Mockito.eq(List.of(SurveyActionGuard.SURVEY_COMPLETED.getName())),
                                                             Mockito.isNull(),
                                                             Mockito.isNull(),
                                                             message.capture());

        assertEquals(Arrays.asList(message.getValue().getMessageParams()).subList(2, 8), List.of("4", "5", "databases", "2", "1", "1"));
    }


    /**
     * The default completion message is used if every database was surveyed.
     *
     * @throws Exception unexpected failure
     */
    @Test public void testDefaultCompletionMessageWhenAllSurveyed() throws Exception
    {
        SurveyContext surveyContext = this.getSurveyContext();

        this.getSurveyService(surveyContext).recordDatabasesNotSurveyed(Map.of("db1", DatabaseAccessStatus.SURVEYED), "databases");

        Mockito.verify(surveyContext, Mockito.never()).recordCompletionStatus(Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(), Mockito.any(AuditLogMessageDefinition.class));
    }


    /**
     * Create a context for a survey.
     *
     * @return mock context
     * @throws Exception unexpected failure
     */
    private SurveyContext getSurveyContext() throws Exception
    {
        SurveyContext   surveyContext   = Mockito.mock(SurveyContext.class);
        AnnotationStore annotationStore = Mockito.mock(AnnotationStore.class);

        Mockito.when(surveyContext.getAnnotationStore()).thenReturn(annotationStore);

        return surveyContext;
    }


    /**
     * Create a running survey.
     *
     * @param surveyContext context for the survey
     * @return survey
     */
    private SurveyActionServiceConnector getSurveyService(SurveyContext surveyContext)
    {
        SurveyActionServiceConnector surveyService = new SurveyActionServiceConnector()
        {
            @Override
            public synchronized boolean isActive()
            {
                return true;
            }
        };

        surveyService.surveyContext = surveyContext;

        return surveyService;
    }
}
