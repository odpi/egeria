/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.postgres.survey;

import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourceMeasureAnnotationProperties;
import org.odpi.openmetadata.frameworks.opensurvey.DatabaseElementAnnotation;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyActionServiceConnector;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyDatabaseAnnotationType;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.DatabaseAccessStatus;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.RelationalDataManagerMeasurement;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.RelationalDatabaseMetric;
import org.testng.annotations.Test;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertNotNull;
import static org.testng.Assert.assertNull;
import static org.testng.Assert.assertTrue;


/**
 * Verify that PostgresDatabaseStatsExtractor correctly converts PostgreSQL's raw pg_stats.n_distinct
 * catalog value into an actual number-of-distinct-values estimate, per PostgreSQL's documented semantics
 * (see https://www.postgresql.org/docs/current/view-pg-stats.html), and that it surveys only the schemas
 * that the includeSchemaNames and excludeSchemaNames properties allow.
 */
public class PostgresDatabaseStatsExtractorTest
{
    /**
     * A non-negative n_distinct is already an absolute count and should pass through unchanged
     * (allowing for rounding of the underlying real/float4 value).
     */
    @Test public void testNonNegativeNDistinctIsUsedDirectly()
    {
        assertEquals(PostgresDatabaseStatsExtractor.calculateNumberOfDistinctValues(42.0, 1_000_000L), 42L);
        assertEquals(PostgresDatabaseStatsExtractor.calculateNumberOfDistinctValues(0.0, 1_000_000L), 0L);
    }


    /**
     * A negative n_distinct is the negative of the distinct-to-row ratio, and must be scaled by the
     * table's row count to recover an actual distinct-value estimate - not used as a count directly.
     */
    @Test public void testNegativeNDistinctIsScaledByRowCount()
    {
        // A primary-key-like column: every value distinct (ratio -1.0) in a 1,000-row table.
        assertEquals(PostgresDatabaseStatsExtractor.calculateNumberOfDistinctValues(-1.0, 1000L), 1000L);

        // A column where 25% of values are distinct (ratio -0.25) in a 2,000-row table.
        assertEquals(PostgresDatabaseStatsExtractor.calculateNumberOfDistinctValues(-0.25, 2000L), 500L);
    }


    /**
     * Before this fix, a fractional negative ratio read via ResultSet.getLong() would truncate to zero -
     * silently hiding the fact that PostgreSQL was reporting a ratio at all. Confirm the fix does not
     * collapse a genuinely near-unique, low-row-count column down to zero.
     */
    @Test public void testSmallFractionalNegativeNDistinctDoesNotTruncateToZero()
    {
        assertEquals(PostgresDatabaseStatsExtractor.calculateNumberOfDistinctValues(-0.95, 100L), 95L);
    }


    /**
     * A table with no tracked row-count statistics yet (n_live_tup is 0, e.g. an unanalyzed or empty
     * table) must not produce a negative distinct-value estimate.
     */
    @Test public void testZeroRowCountWithNegativeRatioYieldsZero()
    {
        assertEquals(PostgresDatabaseStatsExtractor.calculateNumberOfDistinctValues(-1.0, 0L), 0L);
    }


    /**
     * With neither list set, every user schema is surveyed - but never PostgreSQL's own catalog schemas.
     */
    @Test public void testUnfilteredSurveyCoversUserSchemasOnly()
    {
        PostgresDatabaseStatsExtractor extractor = new PostgresDatabaseStatsExtractor(List.of("db"), null);

        assertTrue(extractor.schemaShouldBeSurveyed("public"));
        assertTrue(extractor.schemaShouldBeSurveyed("repository_qs_metadata_store"));
        assertFalse(extractor.schemaShouldBeSurveyed("pg_catalog"));
        assertFalse(extractor.schemaShouldBeSurveyed("information_schema"));
        assertFalse(extractor.schemaShouldBeSurveyed(null));
    }


    /**
     * The exclude list removes the schemas it names and nothing else.
     */
    @Test public void testExcludedSchemasAreSkipped()
    {
        PostgresDatabaseStatsExtractor extractor = new PostgresDatabaseStatsExtractor(List.of("db"),
                                                                                      List.of("repository_qs_metadata_store"),
                                                                                      null,
                                                                                      null,
                                                                                      null,
                                                                                      null);

        assertFalse(extractor.schemaShouldBeSurveyed("repository_qs_metadata_store"));
        assertTrue(extractor.schemaShouldBeSurveyed("public"));
    }


    /**
     * The include list names the only schemas surveyed, and wins over the exclude list - but it cannot bring
     * the catalog schemas back in.
     */
    @Test public void testIncludedSchemasTakePrecedence()
    {
        PostgresDatabaseStatsExtractor extractor = new PostgresDatabaseStatsExtractor(List.of("db"),
                                                                                      List.of("postgres_fvt_schema"),
                                                                                      List.of("postgres_fvt_schema", "pg_catalog"),
                                                                                      null,
                                                                                      null,
                                                                                      null);

        assertTrue(extractor.schemaShouldBeSurveyed("postgres_fvt_schema"));
        assertFalse(extractor.schemaShouldBeSurveyed("public"));
        assertFalse(extractor.schemaShouldBeSurveyed("pg_catalog"));
    }


    /**
     * A column's size is estimated from its average width and the table's row count, since PostgreSQL has no
     * catalog value for it.  Missing statistics give zero rather than a negative number.
     */
    @Test public void testColumnSizeEstimate()
    {
        assertEquals(PostgresDatabaseStatsExtractor.estimateColumnSize(8, 1000L), 8000L);
        assertEquals(PostgresDatabaseStatsExtractor.estimateColumnSize(0, 1000L), 0L);
        assertEquals(PostgresDatabaseStatsExtractor.estimateColumnSize(8, 0L), 0L);
        assertEquals(PostgresDatabaseStatsExtractor.estimateColumnSize(8, -1L), 0L);

        // Wide columns in large tables must not overflow an int.
        assertEquals(PostgresDatabaseStatsExtractor.estimateColumnSize(1000, 10_000_000L), 10_000_000_000L);
    }


    /**
     * The database counts are the sums over all schemas, with tables, views and materialized views each
     * counted separately.
     */
    @Test public void testDatabaseCounts()
    {
        RelationalDataManagerMeasurement measurement = new RelationalDataManagerMeasurement();
        measurement.setResourceName("db");

        PostgresDatabaseStatsExtractor.DatabaseDetails databaseDetails = new PostgresDatabaseStatsExtractor.DatabaseDetails(measurement);

        PostgresDatabaseStatsExtractor.SchemaDetails schema1 = databaseDetails.getSchemaDetails("s1");
        schema1.getTableDetails("t1").getColumnDetails("c1");
        schema1.getTableDetails("t1").getColumnDetails("c2");
        schema1.getTableDetails("t2").getColumnDetails("c1");
        schema1.getTableDetails("v1").setViewDetails("owner", "select 1");

        PostgresDatabaseStatsExtractor.SchemaDetails schema2 = databaseDetails.getSchemaDetails("s2");
        schema2.getTableDetails("t3").getColumnDetails("c1");
        schema2.getTableDetails("m1").setMaterializedViewDetails("owner", false, true, "select 1");
        schema2.getTableDetails("m1").getColumnDetails("c1");

        databaseDetails.setUpCounts();

        assertEquals(measurement.getSchemaCount(), 2L);
        assertEquals(measurement.getTableCount(), 3L);
        assertEquals(measurement.getViewCount(), 1L);
        assertEquals(measurement.getMaterializedViewCount(), 1L);
        assertEquals(measurement.getColumnCount(), 5L);
        assertEquals(schema1.getSchemaMeasurement().getColumnCount(), 3L);
    }


    /**
     * Each annotation carries the fully-qualified name of the database, schema, table or column that it
     * measures as its subject.  An annotation is reused when a later survey adds one with the same type,
     * annotation type and subject to the same element - and annotations for uncatalogued elements all
     * fall back to the surveyed asset - so the subjects of annotations with the same annotation type must
     * never collide, even when the same table name appears in two schemas.
     *
     * @throws Exception unexpected failure
     */
    @Test public void testAnnotationSubjectsAreQualifiedNames() throws Exception
    {
        SurveyActionServiceConnector surveyActionService = new SurveyActionServiceConnector()
        {
            @Override
            public synchronized boolean isActive()
            {
                return true;
            }
        };

        Connection connection = fakeConnection(Map.of("pg_namespace",  List.of(Map.of("nspname", "s1"),
                                                                               Map.of("nspname", "s2")),
                                                      "pg_stats.tablename", List.of(Map.of("tablename", "t1", "attname", "c1")),
                                                      "pg_statio_user_tables.relname", List.of(Map.of("relname", "t1"))));

        PostgresDatabaseStatsExtractor extractor = new PostgresDatabaseStatsExtractor(List.of("db"), surveyActionService);

        extractor.getDatabaseStatistics(connection);
        extractor.getSchemaStatistics("db", connection);

        List<DatabaseElementAnnotation> annotations = extractor.getAnnotations("db");

        assertNotNull(annotations);

        Set<String> typesAndSubjects = new HashSet<>();

        for (DatabaseElementAnnotation annotation : annotations)
        {
            String annotationType = annotation.annotationProperties().getAnnotationType();
            String subject        = annotation.annotationProperties().getAnnotationSubject();

            if (SurveyDatabaseAnnotationType.DATABASE_MEASUREMENTS.getName().equals(annotationType))
            {
                assertEquals(subject, "db");
            }
            else if (SurveyDatabaseAnnotationType.SCHEMA_MEASUREMENTS.getName().equals(annotationType))
            {
                assertEquals(subject, "db." + annotation.schemaName());
            }
            else if (SurveyDatabaseAnnotationType.TABLE_MEASUREMENTS.getName().equals(annotationType))
            {
                assertEquals(subject, "db." + annotation.schemaName() + "." + annotation.tableName());
            }
            else if (SurveyDatabaseAnnotationType.COLUMN_MEASUREMENTS.getName().equals(annotationType))
            {
                assertEquals(subject, "db." + annotation.schemaName() + "." + annotation.tableName() + "." + annotation.columnName());
            }

            assertTrue(typesAndSubjects.add(annotationType + "::" + subject), "Duplicate subject " + subject);
        }

        /*
         * One database, two schemas, a table in each and a column in each table.
         */
        assertEquals(typesAndSubjects.size(), 7);
    }


    /**
     * An asterisk in the include list means every schema, so the exclude list still applies.
     */
    @Test public void testWildcardIncludesEverySchema()
    {
        PostgresDatabaseStatsExtractor extractor = new PostgresDatabaseStatsExtractor(List.of("db"), List.of("private"), List.of("*"), null, null, null);

        assertTrue(extractor.schemaShouldBeSurveyed("sales"));
        assertFalse(extractor.schemaShouldBeSurveyed("private"));
    }


    /**
     * A database that the survey cannot look inside is still reported.  Its annotation has the reason, but no
     * measurements, because nothing could be read - a zero would look like a real measurement.
     *
     * @throws Exception unexpected failure
     */
    @Test public void testInaccessibleDatabaseIsReported() throws Exception
    {
        SurveyActionServiceConnector surveyActionService = new SurveyActionServiceConnector()
        {
            @Override
            public synchronized boolean isActive()
            {
                return true;
            }
        };

        PostgresDatabaseStatsExtractor extractor = new PostgresDatabaseStatsExtractor(List.of("db1"), surveyActionService);

        extractor.getDatabaseStatistics(fakeConnection(Map.of()));
        extractor.setAccessStatus("db1", DatabaseAccessStatus.NO_ACCESS);

        List<DatabaseElementAnnotation> annotations = extractor.getAnnotations("db1");

        assertNotNull(annotations);
        assertEquals(annotations.size(), 1);

        Map<String, String> properties = ((ResourceMeasureAnnotationProperties)annotations.get(0).annotationProperties()).getResourceProperties();

        assertEquals(properties.get(RelationalDatabaseMetric.ACCESS_STATUS.getDisplayName()), DatabaseAccessStatus.NO_ACCESS.getDisplayName());
        assertFalse(properties.containsKey(RelationalDatabaseMetric.DATA_SIZE.getDisplayName()));
        assertFalse(properties.containsKey(RelationalDatabaseMetric.TABLE_COUNT.getDisplayName()));
        assertFalse(properties.containsKey(RelationalDatabaseMetric.ROWS_FETCHED.getDisplayName()));
    }


    /**
     * The database size query returns null, rather than failing, for a database that the userId cannot
     * connect to.  The size is left out of the annotation in that case, and present otherwise.
     *
     * @throws Exception unexpected failure
     */
    @Test public void testDatabaseSizeIsOnlyReportedWhenKnown() throws Exception
    {
        assertEquals(this.getReportedSize(Map.of("database_size", "8192")), "8192");
        assertNull(this.getReportedSize(Map.of()));
    }


    /**
     * Return the database size in the annotation for a database.
     *
     * @param databaseSizeRow row returned by the database size query
     * @return size - null if it is not in the annotation
     * @throws Exception unexpected failure
     */
    private String getReportedSize(Map<String, String> databaseSizeRow) throws Exception
    {
        PostgresDatabaseStatsExtractor extractor = new PostgresDatabaseStatsExtractor(List.of("db"), new SurveyActionServiceConnector()
        {
            @Override
            public synchronized boolean isActive()
            {
                return true;
            }
        });

        extractor.getDatabaseStatistics(fakeConnection(Map.of("pg_database_size", List.of(databaseSizeRow))));

        ResourceMeasureAnnotationProperties annotation = (ResourceMeasureAnnotationProperties)extractor.getAnnotations("db").get(0).annotationProperties();

        return annotation.getResourceProperties().get(RelationalDatabaseMetric.DATA_SIZE.getDisplayName());
    }


    /**
     * The status shows whether everything in the database was read.
     */
    @Test public void testAccessStatusShowsWhetherSurveyIsComplete()
    {
        RelationalDataManagerMeasurement completeMeasurement = new RelationalDataManagerMeasurement();
        RelationalDataManagerMeasurement partialMeasurement  = new RelationalDataManagerMeasurement();

        PostgresDatabaseStatsExtractor.DatabaseDetails completeDetails = new PostgresDatabaseStatsExtractor.DatabaseDetails(completeMeasurement);
        PostgresDatabaseStatsExtractor.DatabaseDetails partialDetails  = new PostgresDatabaseStatsExtractor.DatabaseDetails(partialMeasurement);

        completeDetails.setSurveyed();
        partialDetails.setIncomplete();
        partialDetails.setSurveyed();

        assertEquals(completeMeasurement.getAccessStatus(), DatabaseAccessStatus.SURVEYED.getDisplayName());
        assertEquals(completeMeasurement.getSchemaCount(), 0L);
        assertEquals(partialMeasurement.getAccessStatus(), DatabaseAccessStatus.PARTIALLY_SURVEYED.getDisplayName());
        assertNull(partialMeasurement.getSchemaCount());
    }


    /**
     * Return a JDBC connection where every query fails except those whose SQL contains one of the supplied
     * fragments, which return the matching rows.
     *
     * @param rowsByQuery rows for queries matching these fragments
     * @return fake connection
     */
    private static Connection fakeConnection(Map<String, List<Map<String, String>>> rowsByQuery)
    {
        return (Connection) Proxy.newProxyInstance(PostgresDatabaseStatsExtractorTest.class.getClassLoader(),
                                                   new Class<?>[]{Connection.class},
                                                   (proxy, method, args) ->
        {
            if ("prepareStatement".equals(method.getName()))
            {
                String sql = (String)args[0];

                List<Map<String, String>> rows = null;

                for (Map.Entry<String, List<Map<String, String>>> entry : rowsByQuery.entrySet())
                {
                    if (sql.contains(entry.getKey()))
                    {
                        rows = entry.getValue();
                    }
                }

                return fakeStatement(rows);
            }

            return null;
        });
    }


    /**
     * Return a prepared statement that returns the supplied rows, or fails when executed if there are none.
     *
     * @param rows rows to return (null means fail)
     * @return fake statement
     */
    private static PreparedStatement fakeStatement(List<Map<String, String>> rows)
    {
        return (PreparedStatement) Proxy.newProxyInstance(PostgresDatabaseStatsExtractorTest.class.getClassLoader(),
                                                          new Class<?>[]{PreparedStatement.class},
                                                          (proxy, method, args) ->
        {
            if ("executeQuery".equals(method.getName()))
            {
                if (rows == null)
                {
                    throw new SQLException("permission denied");
                }

                return fakeResultSet(rows.iterator());
            }

            return null;
        });
    }


    /**
     * Return a result set over the supplied rows.  Missing columns read as null, zero or false.
     *
     * @param rows rows to return
     * @return fake result set
     */
    private static ResultSet fakeResultSet(Iterator<Map<String, String>> rows)
    {
        final List<Map<String, String>> currentRow = new ArrayList<>();
        final String[]                  lastColumn = new String[1];

        return (ResultSet) Proxy.newProxyInstance(PostgresDatabaseStatsExtractorTest.class.getClassLoader(),
                                                  new Class<?>[]{ResultSet.class},
                                                  (proxy, method, args) ->
        {
            switch (method.getName())
            {
                case "next":
                    currentRow.clear();
                    if (rows.hasNext())
                    {
                        currentRow.add(rows.next());
                        return true;
                    }
                    return false;
                case "getString":
                    return currentRow.get(0).get((String)args[0]);
                case "getInt":
                    return 0;
                case "getLong":
                    lastColumn[0] = (String)args[0];
                    return (currentRow.get(0).get(lastColumn[0]) == null) ? 0L : Long.parseLong(currentRow.get(0).get(lastColumn[0]));
                case "wasNull":
                    return (lastColumn[0] == null) || (currentRow.get(0).get(lastColumn[0]) == null);
                case "getDouble":
                    return 0.0;
                case "getBoolean":
                    return false;
                default:
                    return null;
            }
        });
    }
}
