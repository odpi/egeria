/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.lineageinsight.openlineage;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.odpi.openmetadata.adapters.connectors.integration.openlineage.postgres.PostgresOpenLineageLogStoreSchema;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageEgeriaGovernanceActionRunFacet;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Date;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;


/**
 * OpenLineageDatabaseLogStoreReader builds the OpenLineage run history for an analysis window from the digest
 * tables of a PostgreSQL OpenLineage log store (written by the PostgreSQL OpenLineage log store integration
 * connector).  Rather than parsing every event, it reads one row per run, one per dataset each run read or wrote,
 * and the assertions and tests reported in the window - each an indexed range scan.
 * <p>
 * The history differs from the one built by OpenLineageLogStoreReader in one respect: a run that had an event in
 * the window is read whole, so a run that started before the window and finished inside it has its start time,
 * and so its duration.
 * </p>
 * <p>
 * A log store can hold millions of these rows, for a few hundred jobs and datasets.  The caller says which parts of
 * the history it needs, and only the tables that hold those parts are read; the rows of a job or dataset share one
 * key.  When the runs or the dataset activity are not read, the history holds only the jobs and datasets that the
 * other parts mention, and the number of jobs and datasets in the window is counted by the database instead.
 * </p>
 * <p>
 * An analysis that works on one job at a time need not hold every run at once.  readSummary reads the counts and
 * the retried runs for the window, and readRunsByJob then passes each job's runs, with the volumes they read and
 * wrote, to the caller in turn as the database returns them.  Only one job's runs are held at a time, whatever the
 * size of the window.  readActivityByDataset does the same for the reads and writes of each dataset,
 * readAssertionsByDataset for the assertions against each dataset and readTestsByJob for the tests of each job.
 * </p>
 */
public class OpenLineageDatabaseLogStoreReader
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    private static final Timestamp    EARLIEST      = new Timestamp(0L);
    private static final Timestamp    LATEST        = Timestamp.valueOf("9999-12-31 23:59:59");


    /**
     * Receives the runs of one job at a time from readRunsByJob.
     */
    public interface JobHistoryConsumer
    {
        /**
         * Process the runs of a job.  The job history is not kept once this returns.
         *
         * @param jobHistory runs of the job that had an event in the window, oldest first, with their volumes
         * @throws Exception problem processing the job, which stops the read
         */
        void accept(OpenLineageRunHistory.JobHistory jobHistory) throws Exception;
    }


    /**
     * Receives the reads and writes of one dataset at a time from readActivityByDataset.
     */
    public interface DataSetHistoryConsumer
    {
        /**
         * Process the reads and writes of a dataset.  The dataset history is not kept once this returns.
         *
         * @param dataSetHistory reads and writes of the dataset by the runs that had an event in the window, oldest first
         * @throws Exception problem processing the dataset, which stops the read
         */
        void accept(OpenLineageRunHistory.DataSetHistory dataSetHistory) throws Exception;
    }


    /**
     * Build the history for a window.
     *
     * @param dataSource source of database connections
     * @param schemaName name of the database schema holding the log store
     * @param windowStart start of the window (null for no lower bound)
     * @param windowEnd end of the window (null for no upper bound)
     * @return history
     * @throws SQLException problem reading the database
     */
    public OpenLineageRunHistory read(DataSource dataSource,
                                      String     schemaName,
                                      Date       windowStart,
                                      Date       windowEnd) throws SQLException
    {
        return read(dataSource, schemaName, windowStart, windowEnd, EnumSet.allOf(OpenLineageRunHistory.Content.class));
    }


    /**
     * Build the parts of the history for a window that an analysis needs.
     *
     * @param dataSource source of database connections
     * @param schemaName name of the database schema holding the log store
     * @param windowStart start of the window (null for no lower bound)
     * @param windowEnd end of the window (null for no upper bound)
     * @param content parts of the history to keep
     * @return history
     * @throws SQLException problem reading the database
     */
    public OpenLineageRunHistory read(DataSource                         dataSource,
                                      String                             schemaName,
                                      Date                               windowStart,
                                      Date                               windowEnd,
                                      Set<OpenLineageRunHistory.Content> content) throws SQLException
    {
        PostgresOpenLineageLogStoreSchema schema  = new PostgresOpenLineageLogStoreSchema(schemaName);
        OpenLineageRunHistory             history = new OpenLineageRunHistory();
        Timestamp                         start   = toTimestamp(windowStart, EARLIEST);
        Timestamp                         end     = toTimestamp(windowEnd, LATEST);

        /*
         * Only reads are issued.  The connection runs with auto-commit disabled, so the read-only transaction is
         * rolled back when the connection is returned to the pool.
         */
        try (Connection connection = dataSource.getConnection())
        {
            connection.setReadOnly(true);

            readEventSummary(connection, schema, start, end, history);
            boolean keepRuns     = content.contains(OpenLineageRunHistory.Content.RUNS);
            boolean keepActivity = content.contains(OpenLineageRunHistory.Content.DATASET_ACTIVITY);

            if (keepRuns)
            {
                readRuns(connection, schema, start, end, history);
            }

            if ((keepRuns) || (keepActivity))
            {
                readRunDatasets(connection, schema, start, end, history, keepRuns, keepActivity);
            }

            if (content.contains(OpenLineageRunHistory.Content.ASSERTIONS))
            {
                readAssertions(connection, schema, start, end, history);
            }

            if (content.contains(OpenLineageRunHistory.Content.TESTS))
            {
                readTests(connection, schema, start, end, history);
            }

            /*
             * Without the runs, the history holds only the jobs that the other parts mention.  They still need
             * their governance action facet, and the number of jobs in the window comes from a count.  The same
             * goes for the number of datasets when no run's datasets were read.
             */
            if (! keepRuns)
            {
                readJobGovernanceActions(connection, schema, start, end, history);

                history.recordJobCount(readCount(connection, schema.getJobCountInWindowSQL(), start, end));

                if (! keepActivity)
                {
                    history.recordDataSetCount(readCount(connection, schema.getDatasetCountInWindowSQL(), start, end));
                }
            }

            connection.rollback();
        }

        return history;
    }


    /**
     * Read the summary of a window for an analysis that goes through the runs one job at a time: the number of
     * events and the times of the first and last, the number of jobs and datasets, and the runs that a run in the
     * window retried.  The history holds no jobs, datasets or runs.  Pass it to readRunsByJob, which uses its keys.
     *
     * @param dataSource source of database connections
     * @param schemaName name of the database schema holding the log store
     * @param windowStart start of the window (null for no lower bound)
     * @param windowEnd end of the window (null for no upper bound)
     * @return summary history
     * @throws SQLException problem reading the database
     */
    public OpenLineageRunHistory readSummary(DataSource dataSource,
                                             String     schemaName,
                                             Date       windowStart,
                                             Date       windowEnd) throws SQLException
    {
        PostgresOpenLineageLogStoreSchema schema  = new PostgresOpenLineageLogStoreSchema(schemaName);
        OpenLineageRunHistory             summary = new OpenLineageRunHistory();
        Timestamp                         start   = toTimestamp(windowStart, EARLIEST);
        Timestamp                         end     = toTimestamp(windowEnd, LATEST);

        try (Connection connection = dataSource.getConnection())
        {
            connection.setReadOnly(true);

            readEventSummary(connection, schema, start, end, summary);

            summary.recordJobCount(readCount(connection, schema.getJobCountInWindowSQL(), start, end));
            summary.recordDataSetCount(readCount(connection, schema.getDatasetCountInWindowSQL(), start, end));

            Set<String> retriedRunIds = new HashSet<>();

            try (PreparedStatement statement = prepare(connection, schema.getRetriedRunIdsInWindowSQL(), start, end);
                 ResultSet         resultSet = statement.executeQuery())
            {
                while (resultSet.next())
                {
                    retriedRunIds.add(resultSet.getString(1));
                }
            }

            summary.recordRetriedRunIds(retriedRunIds);

            connection.rollback();
        }

        return summary;
    }


    /**
     * Pass the runs of each job that had an event in the window to the consumer, one job at a time.  Each job's
     * runs are read with the volumes of the datasets they read and wrote, as read() does for the runs, and are
     * dropped once the consumer returns.  The runs and the volumes are each read with one query, grouped by job,
     * and taken a job at a time as the database returns them; the connections are held until the last job has
     * been passed to the consumer.
     *
     * @param dataSource source of database connections
     * @param schemaName name of the database schema holding the log store
     * @param windowStart start of the window (null for no lower bound)
     * @param windowEnd end of the window (null for no upper bound)
     * @param summary history from readSummary, which supplies the shared keys and strings
     * @param consumer receives the runs of each job
     * @return number of jobs passed to the consumer
     * @throws Exception problem reading the database, or from the consumer
     */
    public int readRunsByJob(DataSource            dataSource,
                             String                schemaName,
                             Date                  windowStart,
                             Date                  windowEnd,
                             OpenLineageRunHistory summary,
                             JobHistoryConsumer    consumer) throws Exception
    {
        PostgresOpenLineageLogStoreSchema schema = new PostgresOpenLineageLogStoreSchema(schemaName);
        Timestamp                         start  = toTimestamp(windowStart, EARLIEST);
        Timestamp                         end    = toTimestamp(windowEnd, LATEST);
        int                               jobs   = 0;

        /*
         * The two queries return the jobs in the same order, so the volumes of a job's runs are the rows of the
         * volume query that follow the previous job's, up to the first row for a different job.  They run on
         * separate connections so that each can be read a page at a time.
         */
        try (Connection        runConnection    = dataSource.getConnection();
             Connection        volumeConnection = dataSource.getConnection())
        {
            runConnection.setReadOnly(true);
            volumeConnection.setReadOnly(true);

            try (PreparedStatement runStatement    = prepare(runConnection, schema.getRunsByJobInWindowSQL(), start, end);
                 ResultSet         runs            = runStatement.executeQuery();
                 PreparedStatement volumeStatement = prepare(volumeConnection, schema.getRunVolumesByJobInWindowSQL(), start, end);
                 ResultSet         volumes         = volumeStatement.executeQuery())
            {
                boolean moreRuns    = runs.next();
                boolean moreVolumes = volumes.next();

                while (moreRuns)
                {
                    String                           storedNamespace = runs.getString("job_namespace");
                    String                           jobName         = runs.getString("job_name");
                    OpenLineageRunHistory.JobHistory jobHistory      = new OpenLineageRunHistory.JobHistory(
                            summary.key(PostgresOpenLineageLogStoreSchema.fromStoredNamespace(storedNamespace), jobName));

                    while ((moreRuns) && (sameItem(runs, "job_namespace", "job_name", storedNamespace, jobName)))
                    {
                        addRun(runs, summary, jobHistory);
                        moreRuns = runs.next();
                    }

                    while ((moreVolumes) && (sameItem(volumes, "job_namespace", "job_name", storedNamespace, jobName)))
                    {
                        OpenLineageRunHistory.RunRecord run = jobHistory.runs.get(volumes.getString("run_id"));

                        if (run != null)
                        {
                            addVolume(run,
                                      key(summary, volumes, "dataset_namespace", "dataset_name"),
                                      PostgresOpenLineageLogStoreSchema.INPUT_DIRECTION.equals(volumes.getString("direction")),
                                      getLong(volumes, "row_count"),
                                      getLong(volumes, "size_bytes"));
                        }

                        moreVolumes = volumes.next();
                    }

                    consumer.accept(jobHistory);
                    jobs++;
                }
            }
            finally
            {
                runConnection.rollback();
                volumeConnection.rollback();
            }
        }

        return jobs;
    }


    /**
     * Pass the reads and writes of each dataset used by the runs that had an event in the window to the consumer,
     * one dataset at a time.  They are read as read() does for the dataset activity, and are dropped once the
     * consumer returns.  They are read with one query, grouped by dataset, and taken a dataset at a time as the
     * database returns them; the connection is held until the last dataset has been passed to the consumer.
     *
     * @param dataSource source of database connections
     * @param schemaName name of the database schema holding the log store
     * @param windowStart start of the window (null for no lower bound)
     * @param windowEnd end of the window (null for no upper bound)
     * @param summary history from readSummary, which supplies the shared keys and strings
     * @param consumer receives the reads and writes of each dataset
     * @return number of datasets passed to the consumer
     * @throws Exception problem reading the database, or from the consumer
     */
    public int readActivityByDataset(DataSource             dataSource,
                                     String                 schemaName,
                                     Date                   windowStart,
                                     Date                   windowEnd,
                                     OpenLineageRunHistory  summary,
                                     DataSetHistoryConsumer consumer) throws Exception
    {
        PostgresOpenLineageLogStoreSchema schema   = new PostgresOpenLineageLogStoreSchema(schemaName);
        Timestamp                         start    = toTimestamp(windowStart, EARLIEST);
        Timestamp                         end      = toTimestamp(windowEnd, LATEST);
        int                               datasets = 0;

        try (Connection connection = dataSource.getConnection())
        {
            connection.setReadOnly(true);

            try (PreparedStatement statement = prepare(connection, schema.getRunDatasetsByDatasetInWindowSQL(), start, end);
                 ResultSet         resultSet = statement.executeQuery())
            {
                boolean moreRows = resultSet.next();

                while (moreRows)
                {
                    String                               storedNamespace = resultSet.getString("dataset_namespace");
                    String                               datasetName     = resultSet.getString("dataset_name");
                    OpenLineageRunHistory.DataSetHistory dataSetHistory  = new OpenLineageRunHistory.DataSetHistory(
                            summary.key(PostgresOpenLineageLogStoreSchema.fromStoredNamespace(storedNamespace), datasetName));

                    while ((moreRows) && (sameItem(resultSet, "dataset_namespace", "dataset_name", storedNamespace, datasetName)))
                    {
                        addActivity(resultSet,
                                    summary,
                                    dataSetHistory,
                                    key(summary, resultSet, "job_namespace", "job_name"),
                                    resultSet.getString("run_id"));

                        moreRows = resultSet.next();
                    }

                    consumer.accept(dataSetHistory);
                    datasets++;
                }
            }
            finally
            {
                connection.rollback();
            }
        }

        return datasets;
    }


    /**
     * Pass the assertions reported in the window against each dataset to the consumer, one dataset at a time.  They
     * are read with one query, grouped by dataset, and taken a dataset at a time as the database returns them.
     *
     * @param dataSource source of database connections
     * @param schemaName name of the database schema holding the log store
     * @param windowStart start of the window (null for no lower bound)
     * @param windowEnd end of the window (null for no upper bound)
     * @param summary history from readSummary, which supplies the shared keys
     * @param consumer receives the assertions against each dataset
     * @return number of datasets passed to the consumer
     * @throws Exception problem reading the database, or from the consumer
     */
    public int readAssertionsByDataset(DataSource             dataSource,
                                       String                 schemaName,
                                       Date                   windowStart,
                                       Date                   windowEnd,
                                       OpenLineageRunHistory  summary,
                                       DataSetHistoryConsumer consumer) throws Exception
    {
        PostgresOpenLineageLogStoreSchema schema   = new PostgresOpenLineageLogStoreSchema(schemaName);
        Timestamp                         start    = toTimestamp(windowStart, EARLIEST);
        Timestamp                         end      = toTimestamp(windowEnd, LATEST);
        int                               datasets = 0;

        try (Connection connection = dataSource.getConnection())
        {
            connection.setReadOnly(true);

            try (PreparedStatement statement = prepare(connection, schema.getAssertionsByDatasetInWindowSQL(), start, end);
                 ResultSet         resultSet = statement.executeQuery())
            {
                boolean moreRows = resultSet.next();

                while (moreRows)
                {
                    String                               storedNamespace = resultSet.getString("dataset_namespace");
                    String                               datasetName     = resultSet.getString("dataset_name");
                    OpenLineageRunHistory.DataSetHistory dataSetHistory  = new OpenLineageRunHistory.DataSetHistory(
                            summary.key(PostgresOpenLineageLogStoreSchema.fromStoredNamespace(storedNamespace), datasetName));

                    while ((moreRows) && (sameItem(resultSet, "dataset_namespace", "dataset_name", storedNamespace, datasetName)))
                    {
                        addAssertion(resultSet, summary, dataSetHistory);

                        moreRows = resultSet.next();
                    }

                    consumer.accept(dataSetHistory);
                    datasets++;
                }
            }
            finally
            {
                connection.rollback();
            }
        }

        return datasets;
    }


    /**
     * Pass the tests reported in the window by each job to the consumer, one job at a time.  Each job carries the
     * governance action facet of its latest run that has one, as read() gives the jobs when it does not read the
     * runs.  The tests are read with one query, grouped by job, and taken a job at a time as the database returns them.
     *
     * @param dataSource source of database connections
     * @param schemaName name of the database schema holding the log store
     * @param windowStart start of the window (null for no lower bound)
     * @param windowEnd end of the window (null for no upper bound)
     * @param summary history from readSummary, which supplies the shared keys
     * @param consumer receives the tests of each job
     * @return number of jobs passed to the consumer
     * @throws Exception problem reading the database, or from the consumer
     */
    public int readTestsByJob(DataSource            dataSource,
                              String                schemaName,
                              Date                  windowStart,
                              Date                  windowEnd,
                              OpenLineageRunHistory summary,
                              JobHistoryConsumer    consumer) throws Exception
    {
        PostgresOpenLineageLogStoreSchema schema = new PostgresOpenLineageLogStoreSchema(schemaName);
        Timestamp                         start  = toTimestamp(windowStart, EARLIEST);
        Timestamp                         end    = toTimestamp(windowEnd, LATEST);
        int                               jobs   = 0;

        try (Connection connection = dataSource.getConnection())
        {
            connection.setReadOnly(true);

            try
            {
                /*
                 * One row for each job that is a step of a governance action process, so few enough to hold.
                 */
                Map<OpenLineageRunHistory.Key, OpenLineageEgeriaGovernanceActionRunFacet> governanceActions = new HashMap<>();

                try (PreparedStatement statement = prepare(connection, schema.getJobGovernanceActionsInWindowSQL(), start, end);
                     ResultSet         resultSet = statement.executeQuery())
                {
                    while (resultSet.next())
                    {
                        governanceActions.put(key(summary, resultSet, "job_namespace", "job_name"), toGovernanceAction(resultSet.getString("governance_action")));
                    }
                }

                try (PreparedStatement statement = prepare(connection, schema.getTestsByJobInWindowSQL(), start, end);
                     ResultSet         resultSet = statement.executeQuery())
                {
                    boolean moreRows = resultSet.next();

                    while (moreRows)
                    {
                        String                           storedNamespace = resultSet.getString("job_namespace");
                        String                           jobName         = resultSet.getString("job_name");
                        OpenLineageRunHistory.JobHistory jobHistory      = new OpenLineageRunHistory.JobHistory(
                                summary.key(PostgresOpenLineageLogStoreSchema.fromStoredNamespace(storedNamespace), jobName));

                        jobHistory.governanceAction = governanceActions.get(jobHistory.job);

                        while ((moreRows) && (sameItem(resultSet, "job_namespace", "job_name", storedNamespace, jobName)))
                        {
                            addTest(resultSet, jobHistory);

                            moreRows = resultSet.next();
                        }

                        consumer.accept(jobHistory);
                        jobs++;
                    }
                }
            }
            finally
            {
                connection.rollback();
            }
        }

        return jobs;
    }


    /**
     * Add the assertion in the current row to the dataset's history.
     *
     * @param resultSet current row of an assertions query
     * @param history history that holds the shared keys
     * @param datasetHistory history of the dataset
     * @throws SQLException problem reading the row
     */
    private static void addAssertion(ResultSet                            resultSet,
                                     OpenLineageRunHistory                history,
                                     OpenLineageRunHistory.DataSetHistory datasetHistory) throws SQLException
    {
        datasetHistory.assertions.add(new OpenLineageRunHistory.AssertionRecord(toDate(resultSet.getTimestamp("event_time")),
                                                                                resultSet.getString("run_id"),
                                                                                key(history, resultSet, "job_namespace", "job_name"),
                                                                                resultSet.getString("assertion"),
                                                                                resultSet.getString("column_name"),
                                                                                resultSet.getBoolean("success"),
                                                                                resultSet.getString("severity"),
                                                                                resultSet.getString("assertion_name")));
    }


    /**
     * Add the test in the current row to the job's history.
     *
     * @param resultSet current row of a tests query
     * @param jobHistory history of the job
     * @throws SQLException problem reading the row
     */
    private static void addTest(ResultSet                        resultSet,
                                OpenLineageRunHistory.JobHistory jobHistory) throws SQLException
    {
        jobHistory.tests.add(new OpenLineageRunHistory.TestRecord(toDate(resultSet.getTimestamp("event_time")),
                                                                  resultSet.getString("run_id"),
                                                                  resultSet.getString("test_name"),
                                                                  resultSet.getString("status"),
                                                                  resultSet.getString("test_type"),
                                                                  resultSet.getString("severity")));
    }


    /**
     * Return whether the current row belongs to the given job or dataset.
     *
     * @param resultSet current row
     * @param namespaceColumn namespace column
     * @param nameColumn name column
     * @param storedNamespace namespace of the job or dataset, as stored
     * @param name name of the job or dataset
     * @return whether the row belongs to it
     * @throws SQLException problem reading the row
     */
    private static boolean sameItem(ResultSet resultSet,
                                    String    namespaceColumn,
                                    String    nameColumn,
                                    String    storedNamespace,
                                    String    name) throws SQLException
    {
        return storedNamespace.equals(resultSet.getString(namespaceColumn)) && name.equals(resultSet.getString(nameColumn));
    }


    /**
     * Count the events in the window.
     *
     * @param connection database connection
     * @param schema log store definitions
     * @param start window start
     * @param end window end
     * @param history history to update
     * @throws SQLException problem reading the database
     */
    private void readEventSummary(Connection                        connection,
                                  PostgresOpenLineageLogStoreSchema schema,
                                  Timestamp                         start,
                                  Timestamp                         end,
                                  OpenLineageRunHistory             history) throws SQLException
    {
        try (PreparedStatement statement = prepare(connection, schema.getEventSummaryInWindowSQL(), start, end);
             ResultSet         resultSet = statement.executeQuery())
        {
            if (resultSet.next())
            {
                history.recordEventSummary(resultSet.getInt(1), toDate(resultSet.getTimestamp(2)), toDate(resultSet.getTimestamp(3)));
            }
        }
    }


    /**
     * Read the runs with an event in the window.
     *
     * @param connection database connection
     * @param schema log store definitions
     * @param start window start
     * @param end window end
     * @param history history to update
     * @throws SQLException problem reading the database
     */
    private void readRuns(Connection                        connection,
                          PostgresOpenLineageLogStoreSchema schema,
                          Timestamp                         start,
                          Timestamp                         end,
                          OpenLineageRunHistory             history) throws SQLException
    {
        try (PreparedStatement statement = prepare(connection, schema.getRunsInWindowSQL(), start, end);
             ResultSet         resultSet = statement.executeQuery())
        {
            while (resultSet.next())
            {
                addRun(resultSet, history, history.getJob(key(history, resultSet, "job_namespace", "job_name")));
            }
        }
    }


    /**
     * Add the run in the current row to its job.
     *
     * @param resultSet current row of a runs query
     * @param history history that holds the shared keys and strings
     * @param jobHistory history of the run's job
     * @throws SQLException problem reading the row
     */
    private static void addRun(ResultSet                        resultSet,
                               OpenLineageRunHistory            history,
                               OpenLineageRunHistory.JobHistory jobHistory) throws SQLException
    {
        String                          runId = resultSet.getString("run_id");
        OpenLineageRunHistory.RunRecord run   = new OpenLineageRunHistory.RunRecord(runId, jobHistory.job);

        run.status         = history.shared(resultSet.getString("status"));
        run.startTime      = toDate(resultSet.getTimestamp("start_time"));
        run.endTime        = toDate(resultSet.getTimestamp("end_time"));
        run.firstEventTime = toDate(resultSet.getTimestamp("first_event_time"));
        run.lastEventTime  = toDate(resultSet.getTimestamp("last_event_time"));
        run.priorRunId     = resultSet.getString("prior_run_id");
        run.sweepName      = history.shared(resultSet.getString("sweep_name"));
        run.designPoint    = resultSet.getString("design_point");

        int retryAttempt = resultSet.getInt("retry_attempt");

        if (! resultSet.wasNull())
        {
            run.retryAttempt = retryAttempt;
        }

        jobHistory.runs.put(runId, run);

        /*
         * The runs are in time order, so the job keeps the facet of its latest run that has one.
         */
        OpenLineageEgeriaGovernanceActionRunFacet governanceAction = toGovernanceAction(resultSet.getString("governance_action"));

        if (governanceAction != null)
        {
            jobHistory.governanceAction = governanceAction;
        }
    }


    /**
     * Add the read or write of a dataset in the current row to the dataset's history.
     *
     * @param resultSet current row of a dataset activity query
     * @param history history that holds the shared strings
     * @param datasetHistory history of the dataset
     * @param jobKey job of the run that read or wrote the dataset
     * @param runId run that read or wrote the dataset
     * @throws SQLException problem reading the row
     */
    private static void addActivity(ResultSet                            resultSet,
                                    OpenLineageRunHistory                history,
                                    OpenLineageRunHistory.DataSetHistory datasetHistory,
                                    OpenLineageRunHistory.Key            jobKey,
                                    String                               runId) throws SQLException
    {
        Date eventTime = toDate(resultSet.getTimestamp("event_time"));
        Long rowCount  = getLong(resultSet, "row_count");
        Long size      = getLong(resultSet, "size_bytes");

        if (PostgresOpenLineageLogStoreSchema.INPUT_DIRECTION.equals(resultSet.getString("direction")))
        {
            datasetHistory.reads.add(new OpenLineageRunHistory.ReadRecord(eventTime, runId, jobKey, rowCount, size));
        }
        else
        {
            datasetHistory.writes.add(new OpenLineageRunHistory.WriteRecord(eventTime,
                                                                            runId,
                                                                            jobKey,
                                                                            history.shared(resultSet.getString("event_type")),
                                                                            rowCount,
                                                                            size,
                                                                            getLong(resultSet, "file_count"),
                                                                            history.shared(resultSet.getString("lifecycle_state_change")),
                                                                            history.shared(resultSet.getString("subset_type")),
                                                                            resultSet.getString("dataset_version")));
        }
    }


    /**
     * Record the volume of a dataset that a run read or wrote.
     *
     * @param run run
     * @param datasetKey dataset
     * @param input whether the run read (true) or wrote (false) the dataset
     * @param rowCount rows or null
     * @param size bytes or null
     */
    private static void addVolume(OpenLineageRunHistory.RunRecord run,
                                  OpenLineageRunHistory.Key       datasetKey,
                                  boolean                         input,
                                  Long                            rowCount,
                                  Long                            size)
    {
        long[] volume = new long[]{(rowCount == null) ? 0 : rowCount, (size == null) ? 0 : size};

        if (input)
        {
            run.inputVolumes.put(datasetKey, volume);
        }
        else
        {
            run.outputVolumes.put(datasetKey, volume);
        }
    }


    /**
     * Read the datasets read and written by the runs with an event in the window.
     *
     * @param connection database connection
     * @param schema log store definitions
     * @param start window start
     * @param end window end
     * @param history history to update
     * @param keepVolumes whether to record the volumes on each run (the runs must have been read)
     * @param keepActivity whether to keep each read and write of a dataset
     * @throws SQLException problem reading the database
     */
    private void readRunDatasets(Connection                        connection,
                                 PostgresOpenLineageLogStoreSchema schema,
                                 Timestamp                         start,
                                 Timestamp                         end,
                                 OpenLineageRunHistory             history,
                                 boolean                           keepVolumes,
                                 boolean                           keepActivity) throws SQLException
    {
        try (PreparedStatement statement = prepare(connection, schema.getRunDatasetsInWindowSQL(), start, end);
             ResultSet         resultSet = statement.executeQuery())
        {
            while (resultSet.next())
            {
                OpenLineageRunHistory.Key            jobKey         = key(history, resultSet, "job_namespace", "job_name");
                OpenLineageRunHistory.Key            datasetKey     = key(history, resultSet, "dataset_namespace", "dataset_name");
                OpenLineageRunHistory.DataSetHistory datasetHistory = history.getDataSet(datasetKey);
                OpenLineageRunHistory.JobHistory     jobHistory     = history.getJob(jobKey);

                String                          storedRunId = resultSet.getString("run_id");
                OpenLineageRunHistory.RunRecord run         = keepVolumes ? jobHistory.runs.get(storedRunId) : null;
                String                          runId       = (run != null) ? run.runId : storedRunId;
                Long                            rowCount    = getLong(resultSet, "row_count");
                Long                            size        = getLong(resultSet, "size_bytes");
                boolean                         input       = PostgresOpenLineageLogStoreSchema.INPUT_DIRECTION.equals(resultSet.getString("direction"));

                if (run != null)
                {
                    addVolume(run, datasetKey, input, rowCount, size);
                }

                if (keepActivity)
                {
                    addActivity(resultSet, history, datasetHistory, jobKey, runId);
                }
            }
        }
    }


    /**
     * Read the assertions reported in the window.
     *
     * @param connection database connection
     * @param schema log store definitions
     * @param start window start
     * @param end window end
     * @param history history to update
     * @throws SQLException problem reading the database
     */
    private void readAssertions(Connection                        connection,
                                PostgresOpenLineageLogStoreSchema schema,
                                Timestamp                         start,
                                Timestamp                         end,
                                OpenLineageRunHistory             history) throws SQLException
    {
        try (PreparedStatement statement = prepare(connection, schema.getAssertionsInWindowSQL(), start, end);
             ResultSet         resultSet = statement.executeQuery())
        {
            while (resultSet.next())
            {
                addAssertion(resultSet, history, history.getDataSet(key(history, resultSet, "dataset_namespace", "dataset_name")));
            }
        }
    }


    /**
     * Read the tests reported in the window.
     *
     * @param connection database connection
     * @param schema log store definitions
     * @param start window start
     * @param end window end
     * @param history history to update
     * @throws SQLException problem reading the database
     */
    private void readTests(Connection                        connection,
                           PostgresOpenLineageLogStoreSchema schema,
                           Timestamp                         start,
                           Timestamp                         end,
                           OpenLineageRunHistory             history) throws SQLException
    {
        try (PreparedStatement statement = prepare(connection, schema.getTestsInWindowSQL(), start, end);
             ResultSet         resultSet = statement.executeQuery())
        {
            while (resultSet.next())
            {
                addTest(resultSet, history.getJob(key(history, resultSet, "job_namespace", "job_name")));
            }
        }
    }


    /**
     * Give each job already in the history the governance action facet of its latest run that has one.  It is used
     * when the runs are not read, so that the jobs of a governance action process are still recognised.
     *
     * @param connection database connection
     * @param schema log store definitions
     * @param start window start
     * @param end window end
     * @param history history to update
     * @throws SQLException problem reading the database
     */
    private void readJobGovernanceActions(Connection                        connection,
                                          PostgresOpenLineageLogStoreSchema schema,
                                          Timestamp                         start,
                                          Timestamp                         end,
                                          OpenLineageRunHistory             history) throws SQLException
    {
        if (history.getJobs().isEmpty())
        {
            return;
        }

        try (PreparedStatement statement = prepare(connection, schema.getJobGovernanceActionsInWindowSQL(), start, end);
             ResultSet         resultSet = statement.executeQuery())
        {
            while (resultSet.next())
            {
                OpenLineageRunHistory.JobHistory jobHistory = history.getJobs().get(key(history, resultSet, "job_namespace", "job_name"));

                if (jobHistory != null)
                {
                    jobHistory.governanceAction = toGovernanceAction(resultSet.getString("governance_action"));
                }
            }
        }
    }


    /**
     * Run a window query that returns a single count.
     *
     * @param connection database connection
     * @param sql query with window start and end parameters
     * @param start window start
     * @param end window end
     * @return count
     * @throws SQLException problem reading the database
     */
    private int readCount(Connection connection,
                          String     sql,
                          Timestamp  start,
                          Timestamp  end) throws SQLException
    {
        try (PreparedStatement statement = prepare(connection, sql, start, end);
             ResultSet         resultSet = statement.executeQuery())
        {
            return resultSet.next() ? resultSet.getInt(1) : 0;
        }
    }


    /**
     * Prepare a window query.
     *
     * @param connection database connection
     * @param sql query with window start and end parameters
     * @param start window start
     * @param end window end
     * @return statement
     * @throws SQLException problem with the statement
     */
    private PreparedStatement prepare(Connection connection,
                                      String     sql,
                                      Timestamp  start,
                                      Timestamp  end) throws SQLException
    {
        PreparedStatement statement = connection.prepareStatement(sql);

        statement.setFetchSize(1000);
        statement.setTimestamp(1, start);
        statement.setTimestamp(2, end);

        return statement;
    }


    /**
     * Convert a window bound to a timestamp.
     *
     * @param date bound or null
     * @param unbounded timestamp to use when there is no bound
     * @return timestamp
     */
    private static Timestamp toTimestamp(Date      date,
                                         Timestamp unbounded)
    {
        return (date == null) ? unbounded : new Timestamp(date.getTime());
    }


    /**
     * Return the history's key for a namespace and name column.
     *
     * @param history history that holds the keys
     * @param resultSet current row
     * @param namespaceColumn namespace column
     * @param nameColumn name column
     * @return key shared by every record of the job or dataset
     * @throws SQLException problem reading the row
     */
    private static OpenLineageRunHistory.Key key(OpenLineageRunHistory history,
                                                 ResultSet             resultSet,
                                                 String                namespaceColumn,
                                                 String                nameColumn) throws SQLException
    {
        return history.key(PostgresOpenLineageLogStoreSchema.fromStoredNamespace(resultSet.getString(namespaceColumn)),
                           resultSet.getString(nameColumn));
    }


    /**
     * Read a nullable long column.
     *
     * @param resultSet current row
     * @param column column name
     * @return value or null
     * @throws SQLException problem reading the row
     */
    private static Long getLong(ResultSet resultSet,
                                String    column) throws SQLException
    {
        long value = resultSet.getLong(column);

        return resultSet.wasNull() ? null : value;
    }


    /**
     * Turn the stored facet back into a bean.  A facet that can not be read is ignored.
     *
     * @param json stored facet or null
     * @return facet or null
     */
    static OpenLineageEgeriaGovernanceActionRunFacet toGovernanceAction(String json)
    {
        if (json != null)
        {
            try
            {
                return OBJECT_MAPPER.readValue(json, OpenLineageEgeriaGovernanceActionRunFacet.class);
            }
            catch (Exception unreadable)
            {
                return null;
            }
        }

        return null;
    }


    /**
     * Convert a timestamp to a date.
     *
     * @param timestamp timestamp or null
     * @return date or null
     */
    private static Date toDate(Timestamp timestamp)
    {
        return (timestamp == null) ? null : new Date(timestamp.getTime());
    }
}
