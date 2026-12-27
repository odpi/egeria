/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.duckdb.survey;

import org.odpi.openmetadata.adapters.connectors.duckdb.ffdc.DuckDBAuditCode;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.AuditLoggingBase;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourceMeasureAnnotationProperties;
import org.odpi.openmetadata.frameworks.opensurvey.DatabaseElementAnnotation;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyActionServiceConnector;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyDatabaseAnnotationType;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.*;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * DuckDBDatabaseStatsExtractor gathers statistics about the schemas, tables and columns of a DuckDB database
 * using DuckDB's own catalog metadata table functions (duckdb_schemas(), duckdb_tables() and duckdb_columns())
 * and converts them into the same vendor-neutral measurement beans used by the other database connector suites
 * (RelationalDataManagerMeasurement, RelationalSchemaMeasurement, RelationalTableMeasurement and
 * RelationalColumnMeasurement), tagged with the reused SurveyDatabaseAnnotationType constants.
 * <br>
 * DuckDB, being embedded, does not expose the same workload statistics as a client/server database (there is no
 * equivalent of Postgres's pg_stat_database/pg_table_size/pg_column_size).  Where DuckDB does not provide an
 * equivalent measurement, the corresponding field is simply left at its default value.
 * <br><br>
 * The connections passed to it are expected to be in auto-commit mode, so that every query is its own short
 * transaction.  Each schema is surveyed with its own set of queries, and a query that fails is logged and
 * skipped, so one problem schema leaves a gap in the results rather than ending the survey.
 */
public class DuckDBDatabaseStatsExtractor extends AuditLoggingBase
{
    private final List<String>                 validDatabases;
    private final List<String>                 excludedSchemas;
    private final List<String>                 includedSchemas;
    private final SurveyActionServiceConnector surveyActionServiceConnector;
    private final String                       surveyActionServiceName;
    private final Map<String, DatabaseDetails> databaseResults = new HashMap<>();


    /**
     * Constructor sets up the list of databases to process and the connection to the database.  Every schema
     * in those databases is surveyed.
     *
     * @param validDatabases               list of database names
     * @param surveyActionServiceConnector calling connector
     */
    public DuckDBDatabaseStatsExtractor(List<String>                 validDatabases,
                                        SurveyActionServiceConnector surveyActionServiceConnector)
    {
        this(validDatabases, null, null, surveyActionServiceConnector, null, null);
    }


    /**
     * Constructor sets up the list of databases to process, the schemas within them to survey, and the
     * connection to the database.
     *
     * @param validDatabases               list of database names
     * @param excludedSchemas              schemas to leave out (null means none are excluded)
     * @param includedSchemas              the only schemas to survey (null means all that are not excluded);
     *                                     takes precedence over excludedSchemas
     * @param surveyActionServiceConnector calling connector
     * @param auditLog                     logging destination for queries that fail (may be null)
     * @param surveyActionServiceName      name of the calling survey action service, for the audit log
     */
    public DuckDBDatabaseStatsExtractor(List<String>                 validDatabases,
                                        List<String>                 excludedSchemas,
                                        List<String>                 includedSchemas,
                                        SurveyActionServiceConnector surveyActionServiceConnector,
                                        AuditLog                     auditLog,
                                        String                       surveyActionServiceName)
    {
        super(auditLog);

        this.validDatabases               = validDatabases;
        this.excludedSchemas              = excludedSchemas;
        this.includedSchemas              = includedSchemas;
        this.surveyActionServiceConnector = surveyActionServiceConnector;
        this.surveyActionServiceName      = surveyActionServiceName;
    }


    /**
     * Determine whether a schema should be surveyed.  Only the caller's lists decide: the include list, if
     * there is one, and failing that the exclude list.  No schema is left out by name otherwise - DuckDB's
     * own catalog schemas belong to its "system" database, which the queries never look at.  This follows
     * SurveyContext.elementShouldBeSurveyed, which applies the same rule to database names.
     *
     * @param schemaName name of the schema
     * @return flag indicating whether to gather statistics for the schema
     */
    boolean schemaShouldBeSurveyed(String schemaName)
    {
        if (schemaName == null)
        {
            return false;
        }

        if ((includedSchemas != null) && (! includedSchemas.contains("*")))
        {
            return includedSchemas.contains(schemaName);
        }
        else if (excludedSchemas != null)
        {
            return ! excludedSchemas.contains(schemaName);
        }

        return true;
    }


    /**
     * Retrieve statistics about each requested database using DuckDB's pragma_database_size() table function.
     * Every requested database gets an entry in the results, even if its size cannot be read, so that its
     * schemas can still be surveyed.
     *
     * @param databaseJDBCConnection connection to the DuckDB database
     */
    void getDatabaseStatistics(java.sql.Connection databaseJDBCConnection)
    {
        for (String databaseName : validDatabases)
        {
            databaseResults.put(databaseName, new DatabaseDetails(databaseName));
        }

        /*
         * DuckDB names each database after its file, which need not match the name Egeria has for the asset,
         * so the surveyed database's row is found with current_database().  The databases ATTACH-ed to it
         * have rows too, and are reported separately by the federation extractor.
         */
        final String databaseSizeSQLCommand = "SELECT * FROM pragma_database_size() WHERE database_name = current_database();";

        try (PreparedStatement preparedStatement = databaseJDBCConnection.prepareStatement(databaseSizeSQLCommand);
             ResultSet         resultSet         = preparedStatement.executeQuery())
        {
            while (resultSet.next())
            {
                String databaseName = resultSet.getString("database_name");

                DatabaseDetails currentDatabase = databaseResults.get(databaseName);

                if ((currentDatabase == null) && (validDatabases.size() == 1))
                {
                    currentDatabase = databaseResults.get(validDatabases.get(0));
                }

                if (currentDatabase != null)
                {
                    long totalBlocks = resultSet.getLong("total_blocks");
                    long blockSize   = resultSet.getLong("block_size");

                    currentDatabase.setSize(totalBlocks * blockSize);
                }
            }
        }
        catch (SQLException sqlException)
        {
            /*
             * pragma_database_size() may not be available on every DuckDB version.  This is not fatal to the
             * survey - the size measurement is simply left unset.
             */
            logQueryFailure("database size", "database " + validDatabases, sqlException);
        }
    }


    /**
     * Extract detailed information about the schemas, tables and columns in a database using DuckDB's own
     * catalog metadata table functions.
     * <br><br>
     * Those functions list every database the connection can see, including those ATTACH-ed to it, so each
     * query is limited to current_database().  Otherwise a table in an attached database would be counted in
     * the surveyed database's schema of the same name - and every attached database has a "main" schema.
     * <br><br>
     * Each schema is surveyed with its own queries, so a failure is confined to the schema (or the part of the
     * schema) where it occurred.
     *
     * @param databaseName          name of database that is connected to
     * @param databaseSQLConnection connection to the named database
     * @throws SQLException the schemas in the database could not be listed
     */
    void getSchemaStatistics(String              databaseName,
                             java.sql.Connection databaseSQLConnection) throws SQLException
    {
        /*
         * DuckDB flags each database's default "main" schema as internal, so the internal flag cannot be used to
         * filter the list - doing so would drop "main" and every table in it.  DuckDB's own catalog schemas
         * (information_schema and pg_catalog) belong to its "system" database, which the current_database()
         * condition already leaves out.
         */
        final String duckdbSchemasSQLCommand = "SELECT schema_name FROM duckdb_schemas() WHERE database_name = current_database() ORDER BY schema_name;";

        DatabaseDetails databaseDetails = databaseResults.get(databaseName);

        if (databaseDetails == null)
        {
            databaseDetails = new DatabaseDetails(databaseName);
            databaseResults.put(databaseName, databaseDetails);
        }

        /*
         * Ensure every schema that is to be surveyed is represented, even if it has no tables or views.
         */
        List<String> schemaNames = new ArrayList<>();

        try (PreparedStatement preparedStatement = databaseSQLConnection.prepareStatement(duckdbSchemasSQLCommand);
             ResultSet         resultSet         = preparedStatement.executeQuery())
        {
            while (resultSet.next())
            {
                String schemaName = resultSet.getString("schema_name");

                if (schemaShouldBeSurveyed(schemaName))
                {
                    schemaNames.add(schemaName);
                }
            }
        }

        for (String schemaName : schemaNames)
        {
            if ((surveyActionServiceConnector != null) && (! surveyActionServiceConnector.isActive()))
            {
                return;
            }

            databaseDetails.getSchemaDetails(schemaName);

            this.getSchemaStatistics(databaseDetails, schemaName, databaseSQLConnection);
        }

        /*
         * Count up instances of schema, tables and columns in database.
         */
        databaseDetails.setSurveyed();
    }


    /**
     * Extract detailed information about the tables, views and columns in a single schema.  Each query is
     * independent: if one fails, it is logged and the others still contribute their results.
     *
     * @param databaseDetails       results for the database that is connected to
     * @param schemaName            name of the schema to survey
     * @param databaseSQLConnection connection to the database
     */
    private void getSchemaStatistics(DatabaseDetails     databaseDetails,
                                     String              schemaName,
                                     java.sql.Connection databaseSQLConnection)
    {
        final String duckdbTablesSQLCommand  = "SELECT table_name, index_count, column_count, sql FROM duckdb_tables() WHERE database_name = current_database() AND schema_name = ?;";
        final String duckdbViewsSQLCommand   = "SELECT view_name, column_count, sql FROM duckdb_views() WHERE database_name = current_database() AND schema_name = ? AND NOT internal;";
        final String duckdbColumnsSQLCommand = "SELECT table_name, column_name, data_type, is_nullable FROM duckdb_columns() WHERE database_name = current_database() AND schema_name = ?;";

        final String qualifiedSchemaName = databaseDetails.getDatabaseMeasurements().getResourceName() + "." + schemaName;

        SchemaDetails schemaDetails = databaseDetails.getSchemaDetails(schemaName);

        /*
         * Extract core information about the tables.
         */
        try (PreparedStatement preparedStatement = databaseSQLConnection.prepareStatement(duckdbTablesSQLCommand))
        {
            preparedStatement.setString(1, schemaName);

            try (ResultSet resultSet = preparedStatement.executeQuery())
            {
                while (resultSet.next())
                {
                    String tableName = resultSet.getString("table_name");

                    if (tableName != null)
                    {
                        TableDetails tableDetails = schemaDetails.getTableDetails(tableName);

                        boolean hasIndexes  = resultSet.getLong("index_count") > 0;
                        long    columnCount = resultSet.getLong("column_count");
                        String  sql         = resultSet.getString("sql");

                        tableDetails.setTableMeasurements("Table", hasIndexes, columnCount, sql);
                    }
                }
            }
        }
        catch (SQLException sqlException)
        {
            databaseDetails.setIncomplete();
            logQueryFailure("table details", "schema " + qualifiedSchemaName, sqlException);
        }

        /*
         * Extract core information about the views.
         */
        try (PreparedStatement preparedStatement = databaseSQLConnection.prepareStatement(duckdbViewsSQLCommand))
        {
            preparedStatement.setString(1, schemaName);

            try (ResultSet resultSet = preparedStatement.executeQuery())
            {
                while (resultSet.next())
                {
                    String viewName = resultSet.getString("view_name");

                    if (viewName != null)
                    {
                        TableDetails tableDetails = schemaDetails.getTableDetails(viewName);

                        long   columnCount = resultSet.getLong("column_count");
                        String sql         = resultSet.getString("sql");

                        tableDetails.setTableMeasurements("View", false, columnCount, sql);
                    }
                }
            }
        }
        catch (SQLException sqlException)
        {
            databaseDetails.setIncomplete();
            logQueryFailure("view definitions", "schema " + qualifiedSchemaName, sqlException);
        }

        /*
         * Extract key stats about each column in each table and view found above.
         */
        try (PreparedStatement preparedStatement = databaseSQLConnection.prepareStatement(duckdbColumnsSQLCommand))
        {
            preparedStatement.setString(1, schemaName);

            try (ResultSet resultSet = preparedStatement.executeQuery())
            {
                while (resultSet.next())
                {
                    String tableName = resultSet.getString("table_name");

                    if ((tableName != null) && (schemaDetails.hasTable(tableName)))
                    {
                        String  columnName   = resultSet.getString("column_name");
                        String  columnType   = resultSet.getString("data_type");
                        boolean columnIsNull = "YES".equalsIgnoreCase(resultSet.getString("is_nullable"));

                        TableDetails  tableDetails  = schemaDetails.getTableDetails(tableName);
                        ColumnDetails columnDetails = tableDetails.getColumnDetails(columnName);

                        columnDetails.setColumnMeasurement(columnType, !columnIsNull);
                    }
                }
            }
        }
        catch (SQLException sqlException)
        {
            databaseDetails.setIncomplete();
            logQueryFailure("column details", "schema " + qualifiedSchemaName, sqlException);
        }
    }


    /**
     * Record that a query failed.  The survey carries on without its results.
     *
     * @param informationSought description of the information the query was retrieving
     * @param elementName       description of the element the query was about
     * @param sqlException      the failure
     */
    private void logQueryFailure(String       informationSought,
                                 String       elementName,
                                 SQLException sqlException)
    {
        final String methodName = "logQueryFailure";

        logRecord(methodName,
                  DuckDBAuditCode.SURVEY_QUERY_FAILED.getMessageDefinition(surveyActionServiceName,
                                                                           informationSought,
                                                                           elementName,
                                                                           sqlException.getClass().getName(),
                                                                           sqlException.getMessage()));
    }


    /**
     * Return the information gathered about a database.
     *
     * @param databaseName name of the database
     * @return details, or null if nothing has been gathered for it
     */
    DatabaseDetails getDatabaseDetails(String databaseName)
    {
        return databaseResults.get(databaseName);
    }


    /**
     * Return the database-level annotations for every database whose results have not yet been released, and
     * release them.  This is used when the survey stops after the database statistics have been gathered,
     * before the schemas are surveyed - so the annotations have no schema, table or column counts.
     *
     * @return list of annotations, or null if there are no results
     * @throws PropertyServerException problem formatting JSON string
     */
    List<DatabaseElementAnnotation> getDatabaseAnnotations() throws PropertyServerException
    {
        List<DatabaseElementAnnotation> annotations = new ArrayList<>();

        for (String databaseName : new ArrayList<>(databaseResults.keySet()))
        {
            DatabaseDetails databaseDetails = databaseResults.remove(databaseName);

            if (databaseDetails != null)
            {
                annotations.add(this.getDatabaseAnnotation(databaseName, databaseDetails));
            }
        }

        if (! annotations.isEmpty())
        {
            return annotations;
        }

        return null;
    }


    /**
     * Build the annotation that holds the measurements for a database.
     *
     * @param databaseName name of the database
     * @param databaseDetails results for the database
     * @return annotation
     * @throws PropertyServerException problem formatting JSON string
     */
    private DatabaseElementAnnotation getDatabaseAnnotation(String          databaseName,
                                                       DatabaseDetails databaseDetails) throws PropertyServerException
    {
        ResourceMeasureAnnotationProperties databaseAnnotation = new ResourceMeasureAnnotationProperties();

        databaseAnnotation.setQualifiedName("Annotation::" + SurveyDatabaseAnnotationType.DATABASE_MEASUREMENTS.getName() + "::" + databaseName + "::" + UUID.randomUUID());
        databaseAnnotation.setAnnotationType(SurveyDatabaseAnnotationType.DATABASE_MEASUREMENTS.getName());
        databaseAnnotation.setAnnotationSubject(databaseName);
        databaseAnnotation.setSummary(SurveyDatabaseAnnotationType.DATABASE_MEASUREMENTS.getSummary());
        databaseAnnotation.setExplanation(SurveyDatabaseAnnotationType.DATABASE_MEASUREMENTS.getExplanation());
        databaseAnnotation.setAnalysisStep(SurveyDatabaseAnnotationType.DATABASE_MEASUREMENTS.getAnalysisStep());

        databaseAnnotation.setJsonProperties(surveyActionServiceConnector.getJSONProperties(databaseDetails.getDatabaseMeasurements()));

        databaseAnnotation.setResourceProperties(databaseDetails.getDatabaseResourceProperties());

        return new DatabaseElementAnnotation(databaseAnnotation, databaseName, null, null, null);
    }


    /**
     * Convert the information retrieved from the database into annotations recognized by the survey action
     * framework.  The results for the database are released once the annotations are created.
     *
     * @param databaseName name of the database
     * @return list of annotations, or null if there are no results for the database
     * @throws PropertyServerException problem formatting JSON string
     */
    List<DatabaseElementAnnotation> getAnnotations(String databaseName) throws PropertyServerException
    {
        List<DatabaseElementAnnotation> annotations = new ArrayList<>();

        DatabaseDetails databaseDetails = databaseResults.remove(databaseName);

        if (databaseDetails != null)
        {
            List<String> schemaNames = databaseDetails.getSchemaNames();

            annotations.add(this.getDatabaseAnnotation(databaseName, databaseDetails));

            for (String schemaName : schemaNames)
            {
                SchemaDetails currentSchema = databaseDetails.getSchemaDetails(schemaName);

                if (currentSchema != null)
                {
                    ResourceMeasureAnnotationProperties schemaAnnotation = new ResourceMeasureAnnotationProperties();

                    schemaAnnotation.setQualifiedName("Annotation::" + SurveyDatabaseAnnotationType.SCHEMA_MEASUREMENTS.getName() + "::" + currentSchema.getQualifiedSchemaName() + "::" + UUID.randomUUID());
                    schemaAnnotation.setAnnotationType(SurveyDatabaseAnnotationType.SCHEMA_MEASUREMENTS.getName());
                    schemaAnnotation.setAnnotationSubject(currentSchema.getQualifiedSchemaName());
                    schemaAnnotation.setSummary(SurveyDatabaseAnnotationType.SCHEMA_MEASUREMENTS.getSummary());
                    schemaAnnotation.setExplanation(SurveyDatabaseAnnotationType.SCHEMA_MEASUREMENTS.getExplanation());
                    schemaAnnotation.setAnalysisStep(SurveyDatabaseAnnotationType.SCHEMA_MEASUREMENTS.getAnalysisStep());

                    schemaAnnotation.setJsonProperties(surveyActionServiceConnector.getJSONProperties(currentSchema.getSchemaMeasurement()));

                    schemaAnnotation.setResourceProperties(currentSchema.getSchemaResourceProperties());

                    annotations.add(new DatabaseElementAnnotation(schemaAnnotation, databaseName, schemaName, null, null));

                    List<String> tableNames = currentSchema.getTableNames();

                    if (tableNames != null)
                    {
                        for (String tableName : tableNames)
                        {
                            TableDetails currentTable = currentSchema.getTableDetails(tableName);

                            if (currentTable != null)
                            {
                                ResourceMeasureAnnotationProperties tableAnnotation = new ResourceMeasureAnnotationProperties();

                                tableAnnotation.setQualifiedName("Annotation::" + SurveyDatabaseAnnotationType.TABLE_MEASUREMENTS.getName() + "::" + currentTable.getQualifiedTableName() + "::" + UUID.randomUUID());
                                tableAnnotation.setAnnotationType(SurveyDatabaseAnnotationType.TABLE_MEASUREMENTS.getName());
                                tableAnnotation.setAnnotationSubject(currentTable.getQualifiedTableName());
                                tableAnnotation.setSummary(SurveyDatabaseAnnotationType.TABLE_MEASUREMENTS.getSummary());
                                tableAnnotation.setExplanation(SurveyDatabaseAnnotationType.TABLE_MEASUREMENTS.getExplanation());
                                tableAnnotation.setAnalysisStep(SurveyDatabaseAnnotationType.TABLE_MEASUREMENTS.getAnalysisStep());

                                tableAnnotation.setJsonProperties(surveyActionServiceConnector.getJSONProperties(currentTable.getTableMeasurements()));

                                tableAnnotation.setResourceProperties(currentTable.getTableResourceProperties());

                                annotations.add(new DatabaseElementAnnotation(tableAnnotation, databaseName, schemaName, tableName, null));

                                List<String> columnNames = currentTable.getColumnNames();

                                if (columnNames != null)
                                {
                                    for (String columnName : columnNames)
                                    {
                                        ColumnDetails currentColumn = currentTable.getColumnDetails(columnName);

                                        ResourceMeasureAnnotationProperties columnAnnotation = new ResourceMeasureAnnotationProperties();

                                        columnAnnotation.setQualifiedName("Annotation::" + SurveyDatabaseAnnotationType.COLUMN_MEASUREMENTS.getName() + "::" + currentColumn.getQualifiedColumnName() + "::" + UUID.randomUUID());
                                        columnAnnotation.setAnnotationType(SurveyDatabaseAnnotationType.COLUMN_MEASUREMENTS.getName());
                                        columnAnnotation.setAnnotationSubject(currentColumn.getQualifiedColumnName());
                                        columnAnnotation.setSummary(SurveyDatabaseAnnotationType.COLUMN_MEASUREMENTS.getSummary());
                                        columnAnnotation.setExplanation(SurveyDatabaseAnnotationType.COLUMN_MEASUREMENTS.getExplanation());
                                        columnAnnotation.setAnalysisStep(SurveyDatabaseAnnotationType.COLUMN_MEASUREMENTS.getAnalysisStep());

                                        columnAnnotation.setJsonProperties(surveyActionServiceConnector.getJSONProperties(currentColumn.getColumnMeasurements()));

                                        columnAnnotation.setResourceProperties(currentColumn.getColumnResourceProperties());

                                        annotations.add(new DatabaseElementAnnotation(columnAnnotation, databaseName, schemaName, tableName, columnName));
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (!annotations.isEmpty())
        {
            return annotations;
        }

        /*
         * Empty or uncontactable database
         */
        return null;
    }


    /**
     * Manages consolidated information about a database.
     */
    static class DatabaseDetails
    {
        private final RelationalDataManagerMeasurement databaseMeasurements;
        private final Map<String, SchemaDetails>        schemas = new HashMap<>();

        private boolean incomplete = false;


        DatabaseDetails(String databaseName)
        {
            this.databaseMeasurements = new RelationalDataManagerMeasurement();
            this.databaseMeasurements.setResourceName(databaseName);
            this.setAccessStatus(DatabaseAccessStatus.MEASURED);
        }


        /**
         * Record whether the survey was able to look inside the database.
         *
         * @param accessStatus status
         */
        void setAccessStatus(DatabaseAccessStatus accessStatus)
        {
            databaseMeasurements.setAccessStatus(accessStatus.getDisplayName());
        }


        /**
         * Record that some of the information about the database's schemas could not be read.
         */
        void setIncomplete()
        {
            incomplete = true;
        }


        /**
         * Record that the survey of the database's schemas has finished.
         */
        void setSurveyed()
        {
            this.setUpCounts();

            if (incomplete)
            {
                this.setAccessStatus(DatabaseAccessStatus.PARTIALLY_SURVEYED);
            }
            else
            {
                this.setAccessStatus(DatabaseAccessStatus.SURVEYED);
            }
        }


        /**
         * Add the size of the database.
         *
         * @param size number of bytes
         */
        void setSize(long size)
        {
            databaseMeasurements.setSize(size);
        }


        /**
         * Return the counts for the database structure.
         */
        void setUpCounts()
        {
            /*
             * If nothing was found and some of the queries failed, it is not known whether the database is empty.
             */
            if ((! schemas.isEmpty()) || (! incomplete))
            {
                databaseMeasurements.setSchemaCount((long) schemas.size());

                long tableCount  = 0L;
                long viewCount   = 0L;
                long columnCount = 0L;

                for (SchemaDetails schemaDetails : schemas.values())
                {
                    if (schemaDetails != null)
                    {
                        tableCount  = tableCount + schemaDetails.getTableCount();
                        viewCount   = viewCount + schemaDetails.getViewCount();
                        columnCount = columnCount + schemaDetails.getColumnCount();
                    }
                }

                databaseMeasurements.setTableCount(tableCount);
                databaseMeasurements.setViewCount(viewCount);
                databaseMeasurements.setColumnCount(columnCount);
            }
        }


        /**
         * Return a map of properties about the database.
         *
         * @return map
         */
        Map<String, String> getDatabaseResourceProperties()
        {
            Map<String, String> resourceProperties = new HashMap<>();

            resourceProperties.put(RelationalDatabaseMetric.DATABASE_NAME.getDisplayName(), databaseMeasurements.getResourceName());
            RelationalDatabaseMetric.ACCESS_STATUS.addValue(resourceProperties, databaseMeasurements.getAccessStatus());
            RelationalDatabaseMetric.DATA_SIZE.addValue(resourceProperties, databaseMeasurements.getSize());
            RelationalDatabaseMetric.SCHEMA_COUNT.addValue(resourceProperties, databaseMeasurements.getSchemaCount());
            RelationalDatabaseMetric.TABLE_COUNT.addValue(resourceProperties, databaseMeasurements.getTableCount());
            RelationalDatabaseMetric.VIEW_COUNT.addValue(resourceProperties, databaseMeasurements.getViewCount());
            RelationalDatabaseMetric.COLUMN_COUNT.addValue(resourceProperties, databaseMeasurements.getColumnCount());

            return resourceProperties;
        }


        /**
         * Return the set of database measurements collected.
         *
         * @return measurements object
         */
        public RelationalDataManagerMeasurement getDatabaseMeasurements()
        {
            return databaseMeasurements;
        }


        /**
         * Retrieve the schema details for the named schema.
         *
         * @param schemaName name of schema
         * @return corresponding schema details object
         */
        SchemaDetails getSchemaDetails(String schemaName)
        {
            SchemaDetails schemaDetails = schemas.get(schemaName);

            if (schemaDetails == null)
            {
                schemaDetails = new SchemaDetails(databaseMeasurements.getResourceName(), schemaName);

                schemas.put(schemaName, schemaDetails);
            }

            return schemaDetails;
        }


        /**
         * Determine whether a table (or view) has already been recorded for the named schema.  Unlike
         * getSchemaDetails, this never creates a schema entry, so asking about a schema that is not being
         * surveyed leaves no trace in the results.
         *
         * @param schemaName name of schema
         * @param tableName  name of table or view
         * @return flag indicating whether the table is known
         */
        boolean hasTable(String schemaName,
                         String tableName)
        {
            SchemaDetails schemaDetails = schemas.get(schemaName);

            return (schemaDetails != null) && (schemaDetails.hasTable(tableName));
        }


        /**
         * Return the list of schema names.
         *
         * @return list
         */
        List<String> getSchemaNames()
        {
            return new ArrayList<>(schemas.keySet());
        }
    }


    /**
     * Manages consolidated information about a schema.
     */
    static class SchemaDetails
    {
        private final RelationalSchemaMeasurement schemaMeasurement = new RelationalSchemaMeasurement();
        private final Map<String, TableDetails>   tables            = new HashMap<>();


        /**
         * Create a schema details object.
         *
         * @param databaseName name of database
         * @param schemaName   name of schema
         */
        SchemaDetails(String databaseName,
                     String schemaName)
        {
            this.schemaMeasurement.setQualifiedSchemaName(databaseName + "." + schemaName);
            this.schemaMeasurement.setSchemaName(schemaName);
        }


        /**
         * Return whether a table/view with this name has already been recorded for this schema.
         *
         * @param tableName name of table
         * @return boolean
         */
        boolean hasTable(String tableName)
        {
            return tables.containsKey(tableName);
        }


        /**
         * Return the number of tables.
         *
         * @return table count
         */
        long getTableCount()
        {
            long tableCount = 0L;

            for (TableDetails tableDetails : tables.values())
            {
                if ((tableDetails != null) && ("Table".equals(tableDetails.getTableMeasurements().getTableType())))
                {
                    tableCount++;
                }
            }

            schemaMeasurement.setTableCount(tableCount);
            return schemaMeasurement.getTableCount();
        }


        /**
         * Return the number of views.
         *
         * @return view count
         */
        long getViewCount()
        {
            long viewCount = 0L;

            for (TableDetails tableDetails : tables.values())
            {
                if ((tableDetails != null) && ("View".equals(tableDetails.getTableMeasurements().getTableType())))
                {
                    viewCount++;
                }
            }

            schemaMeasurement.setViewCount(viewCount);

            return schemaMeasurement.getViewCount();
        }


        /**
         * Return the number of columns summed from all of the tables.
         *
         * @return column count (from all tables)
         */
        long getColumnCount()
        {
            long columnCount = 0L;

            for (TableDetails tableDetails : tables.values())
            {
                if (tableDetails != null)
                {
                    columnCount = columnCount + tableDetails.getColumnCount();
                }
            }

            schemaMeasurement.setColumnCount(columnCount);
            return schemaMeasurement.getColumnCount();
        }


        /**
         * Retrieve the qualified schema name.
         *
         * @return string
         */
        public String getQualifiedSchemaName()
        {
            return schemaMeasurement.getQualifiedSchemaName();
        }


        /**
         * Retrieve the table details for the named table.
         *
         * @param tableName name of table
         * @return corresponding table details object
         */
        TableDetails getTableDetails(String tableName)
        {
            TableDetails tableDetails = tables.get(tableName);

            if (tableDetails == null)
            {
                tableDetails = new TableDetails(this.getQualifiedSchemaName(), tableName);

                tables.put(tableName, tableDetails);
            }

            return tableDetails;
        }


        /**
         * Return the list of table names for this schema.
         *
         * @return list
         */
        List<String> getTableNames()
        {
            return new ArrayList<>(tables.keySet());
        }


        /**
         * Return a map of properties about the schema.
         *
         * @return map
         */
        Map<String, String> getSchemaResourceProperties()
        {
            Map<String, String> resourceProperties = new HashMap<>();

            resourceProperties.put(RelationalSchemaMetric.QUALIFIED_SCHEMA_NAME.getDisplayName(), schemaMeasurement.getQualifiedSchemaName());
            resourceProperties.put(RelationalSchemaMetric.SCHEMA_NAME.getDisplayName(), schemaMeasurement.getSchemaName());
            RelationalSchemaMetric.TABLE_COUNT.addValue(resourceProperties, schemaMeasurement.getTableCount());
            RelationalSchemaMetric.VIEW_COUNT.addValue(resourceProperties, schemaMeasurement.getViewCount());
            RelationalSchemaMetric.COLUMN_COUNT.addValue(resourceProperties, schemaMeasurement.getColumnCount());

            return resourceProperties;
        }


        /**
         * Return the set of schema measurements collected.
         *
         * @return measurements object
         */
        public RelationalSchemaMeasurement getSchemaMeasurement()
        {
            return schemaMeasurement;
        }
    }


    /**
     * Manages consolidated information about a table or view.
     */
    static class TableDetails
    {
        private final RelationalTableMeasurement tableMeasurement = new RelationalTableMeasurement();
        private final Map<String, ColumnDetails> columns = new HashMap<>();

        TableDetails(String qualifiedSchemaName,
                    String tableName)
        {
            this.tableMeasurement.setQualifiedTableName(qualifiedSchemaName + "." + tableName);
            this.tableMeasurement.setTableName(tableName);
        }


        /**
         * Set up key values describing a table or view.
         *
         * @param tableType "Table" or "View"
         * @param hasIndexes does the table have indexes
         * @param columnCount number of columns reported by DuckDB's catalog
         * @param queryDefinition the SQL used to define the table/view (as reported by DuckDB)
         */
        void setTableMeasurements(String  tableType,
                                  boolean hasIndexes,
                                  long    columnCount,
                                  String  queryDefinition)
        {
            this.tableMeasurement.setTableType(tableType);
            this.tableMeasurement.setHasIndexes(hasIndexes);
            this.tableMeasurement.setColumnCount(columnCount);
            this.tableMeasurement.setQueryDefinition(queryDefinition);
        }


        /**
         * Return the number of columns in this table.  This is the number of columns recorded for it, unless
         * none were (for example because the column query failed), in which case the count that DuckDB's
         * catalog reported for the table is kept.
         *
         * @return long
         */
        long getColumnCount()
        {
            if (! columns.isEmpty())
            {
                tableMeasurement.setColumnCount(columns.size());
            }

            return tableMeasurement.getColumnCount();
        }


        /**
         * Retrieve the qualified table name.
         *
         * @return string
         */
        public String getQualifiedTableName()
        {
            return tableMeasurement.getQualifiedTableName();
        }


        /**
         * Return the list of column names for this table.
         *
         * @return list
         */
        List<String> getColumnNames()
        {
            return new ArrayList<>(columns.keySet());
        }


        /**
         * Retrieve the column details for the named column.
         *
         * @param columnName name of column
         * @return corresponding column details object
         */
        ColumnDetails getColumnDetails(String columnName)
        {
            ColumnDetails columnDetails = columns.get(columnName);

            if (columnDetails == null)
            {
                columnDetails = new ColumnDetails(this.getQualifiedTableName(), columnName);

                columns.put(columnName, columnDetails);
            }

            return columnDetails;
        }


        /**
         * Return a map of properties about the table.
         *
         * @return map
         */
        Map<String, String> getTableResourceProperties()
        {
            Map<String, String> resourceProperties = new HashMap<>();

            resourceProperties.put(RelationalTableMetric.TABLE_QNAME.getDisplayName(), tableMeasurement.getQualifiedTableName());
            resourceProperties.put(RelationalTableMetric.TABLE_NAME.getDisplayName(), tableMeasurement.getTableName());
            resourceProperties.put(RelationalTableMetric.TABLE_TYPE.getDisplayName(), tableMeasurement.getTableType());
            RelationalTableMetric.COLUMN_COUNT.addValue(resourceProperties, tableMeasurement.getColumnCount());
            resourceProperties.put(RelationalTableMetric.HAS_INDEXES.getDisplayName(), Boolean.toString(tableMeasurement.getHasIndexes()));
            resourceProperties.put(RelationalTableMetric.QUERY_DEFINITION.getDisplayName(), tableMeasurement.getQueryDefinition());

            return resourceProperties;
        }


        /**
         * Return the set of table measurements collected.
         *
         * @return measurements object
         */
        public RelationalTableMeasurement getTableMeasurements()
        {
            return tableMeasurement;
        }
    }


    /**
     * Manages consolidated information about a column.
     */
    static class ColumnDetails
    {
        private final RelationalColumnMeasurement columnMeasurement = new RelationalColumnMeasurement();

        /**
         * Construct the column details.
         *
         * @param qualifiedTableName name of the owning table
         * @param columnName column name
         */
        ColumnDetails(String qualifiedTableName,
                     String columnName)
        {
            this.columnMeasurement.setQualifiedColumnName(qualifiedTableName + "." + columnName);
            this.columnMeasurement.setColumnName(columnName);
        }

        /**
         * Retrieve the qualified column name.
         *
         * @return string
         */
        public String getQualifiedColumnName()
        {
            return columnMeasurement.getQualifiedColumnName();
        }


        /**
         * Record the type and nullability of the column, as reported by DuckDB's catalog.
         *
         * @param columnTypeName DuckDB logical type name
         * @param columnNotNull  true if the column is declared NOT NULL
         */
        void setColumnMeasurement(String  columnTypeName,
                                  boolean columnNotNull)
        {
            this.columnMeasurement.setColumnDataType(columnTypeName);
            this.columnMeasurement.setColumnNotNull(columnNotNull);
        }


        /**
         * Return a map of properties about the column.
         *
         * @return map
         */
        Map<String, String> getColumnResourceProperties()
        {
            Map<String, String> resourceProperties = new HashMap<>();

            resourceProperties.put(RelationalColumnMetric.COLUMN_QNAME.getDisplayName(), columnMeasurement.getQualifiedColumnName());
            resourceProperties.put(RelationalColumnMetric.COLUMN_NAME.getDisplayName(), columnMeasurement.getColumnName());
            resourceProperties.put(RelationalColumnMetric.COLUMN_TYPE.getDisplayName(), columnMeasurement.getColumnDataType());
            resourceProperties.put(RelationalColumnMetric.COLUMN_NOT_NULL.getDisplayName(), Boolean.toString(columnMeasurement.getColumnNotNull()));

            return resourceProperties;
        }


        /**
         * Return the set of column measurements collected.
         *
         * @return measurements object
         */
        public RelationalColumnMeasurement getColumnMeasurements()
        {
            return columnMeasurement;
        }
    }
}
