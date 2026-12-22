/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.lineageinsight.openlineage;

import org.odpi.openmetadata.adapters.connectors.datastore.basicfile.BasicFileStoreConnector;
import org.odpi.openmetadata.adapters.connectors.integration.openlineage.postgres.PostgresOpenLineageLogStoreSchema;
import org.odpi.openmetadata.adapters.connectors.resource.jdbc.JDBCResourceConnector;
import org.odpi.openmetadata.adapters.connectors.resource.jdbc.controls.JDBCConfigurationProperty;
import org.odpi.openmetadata.adapters.connectors.lovelaceinsight.ffdc.LovelaceInsightAuditCode;
import org.odpi.openmetadata.adapters.connectors.lovelaceinsight.ffdc.LovelaceInsightErrorCode;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.Connector;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.opengovernance.GeneralGovernanceActionService;
import org.odpi.openmetadata.frameworks.opengovernance.controls.Guard;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageDataSetResolver;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageEgeriaFacetReader;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageFileMatching;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageGovernanceActionResolver;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ClassificationExplorerClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.SchemaAttributeClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.AssetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompletionStatus;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.search.GetOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import javax.sql.DataSource;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TimeZone;
import java.util.concurrent.locks.ReentrantLock;

/**
 * LovelaceOpenLineageAnalysisServiceBase is the common base for the Lovelace services that analyse a historical
 * OpenLineage log store.  It locates the log store (from the openLineageLogStore action target, or the
 * logStoreDirectory request parameter), reads the events in the analysis window into an OpenLineageRunHistory,
 * hands the history to the subclass and records the completion status.  It also provides the lookup of the
 * processes and data assets that the OpenLineage cataloguer created (or matched) for the jobs and datasets,
 * using the same identity rules as the cataloguer - a job is a DeployedSoftwareComponent and a dataset is a
 * DataAsset whose resourceName and namespacePath are the OpenLineage name and namespace.
 */
public abstract class LovelaceOpenLineageAnalysisServiceBase extends GeneralGovernanceActionService
{
    private static final String LEGACY_JOB_QUALIFIED_NAME_PREFIX = "OpenLineageJob:";
    private static final String QUALIFIED_NAME_SEPARATOR         = "::";
    private static final String UNKNOWN_NAMESPACE                = "default";
    private static final int    DEFAULT_ANALYSIS_WINDOW_DAYS     = 30;

    protected static final String ANALYSIS_TIME_PROPERTY         = "analysisTime";
    protected static final String ANALYSIS_WINDOW_START_PROPERTY = "analysisWindowStart";
    protected static final String ANALYSIS_WINDOW_END_PROPERTY   = "analysisWindowEnd";
    protected static final String ANALYSIS_SERVICE_PROPERTY      = "analysisService";

    /*
     * A history can be large, and the analysis services are typically started together against the same log
     * store.  Only one of them holds a history at a time, so that the memory needed is that of the largest
     * history rather than the sum of them all.
     */
    private static final ReentrantLock HISTORY_LOCK = new ReentrantLock(true);

    protected Date windowStart  = null;
    protected Date windowEnd    = null;
    protected Date analysisTime = null;

    private final Map<OpenLineageRunHistory.Key, OpenMetadataRootElement> processCache = new HashMap<>();
    private final Map<OpenLineageRunHistory.Key, OpenMetadataRootElement> assetCache   = new HashMap<>();
    private       OpenLineageDataSetResolver                              dataSetResolver = null;
    private       OpenLineageGovernanceActionResolver                     governanceActionResolver = null;


    /**
     * Perform the analysis on the history read from the log store.
     *
     * @param history events in the analysis window, grouped by job and dataset
     * @return number of elements updated
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    protected abstract int analyse(OpenLineageRunHistory history) throws InvalidParameterException,
                                                                          PropertyServerException,
                                                                          UserNotAuthorizedException;


    /**
     * Return the parts of the history that the analysis uses.  A log store in a database holds a row for every run
     * and for every dataset each run read or wrote, so a service that names only the parts it uses avoids holding
     * the rest in memory.  The default is the whole history.
     *
     * @return parts of the history to read
     */
    protected Set<OpenLineageRunHistory.Content> getRequiredContent()
    {
        return EnumSet.allOf(OpenLineageRunHistory.Content.class);
    }


    /**
     * Read a log store held in a database and run the analysis.  The default reads the parts of the history that
     * the analysis needs (see getRequiredContent) and passes them to analyse().  A service whose analysis works on
     * one job at a time can override this so that it does not hold every run in the window at once.
     *
     * @param dataSource source of database connections
     * @param databaseSchema schema that holds the log store
     * @return number of elements updated
     * @throws Exception problem reading the log store or updating the elements
     */
    protected int analyseDatabaseLogStore(DataSource dataSource,
                                          String     databaseSchema) throws Exception
    {
        OpenLineageRunHistory history = new OpenLineageDatabaseLogStoreReader().read(dataSource, databaseSchema, windowStart, windowEnd, getRequiredContent());

        logEventsRead(history);

        return analyse(history);
    }


    /**
     * Log how much of the log store the analysis covers.
     *
     * @param history history, or the summary of one, for the analysis window
     */
    protected void logEventsRead(OpenLineageRunHistory history)
    {
        final String methodName = "logEventsRead";

        logRecord(methodName, LovelaceInsightAuditCode.OPEN_LINEAGE_EVENTS_READ.getMessageDefinition(governanceServiceName,
                                                                                                    Integer.toString(history.getEventCount()),
                                                                                                    Integer.toString(history.getJobCount()),
                                                                                                    Integer.toString(history.getDataSetCount()),
                                                                                                    Integer.toString(history.getUnreadableEvents())));
    }


    /**
     * Return a short description of what the service produces, for the completion message.
     *
     * @return description
     */
    protected abstract String getAnalysisDescription();


    /**
     * Read the log store and run the analysis.
     *
     * @throws ConnectorCheckedException there is a problem within the governance action service.
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        super.start();

        final String methodName = "start";

        Connector logStoreConnector = null;

        /*
         * Wait for any other analysis service that is working with a history to finish.  The analysis time,
         * and so the analysis window, is set once the wait is over, so that the window ends when the log store
         * is read rather than when the service was started.
         */
        try
        {
            HISTORY_LOCK.lockInterruptibly();
        }
        catch (InterruptedException error)
        {
            /*
             * The engine is shutting the service down.  The interrupt is passed on to the caller's thread.
             */
            Thread.currentThread().interrupt();

            throw new ConnectorCheckedException(LovelaceInsightErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(governanceServiceName,
                                                                                                                   error.getClass().getName(),
                                                                                                                   error.getMessage()),
                                                this.getClass().getName(),
                                                methodName,
                                                error);
        }

        try
        {
            analysisTime = new Date();

            /*
             * Work out the analysis window.
             */
            int windowDays = DEFAULT_ANALYSIS_WINDOW_DAYS;

            Map<String, String> requestParameters = governanceContext.getRequestParameters();

            if ((requestParameters != null) && (requestParameters.get(OpenLineageAnalysisRequestParameter.ANALYSIS_WINDOW_DAYS.getName()) != null))
            {
                try
                {
                    windowDays = Integer.parseInt(requestParameters.get(OpenLineageAnalysisRequestParameter.ANALYSIS_WINDOW_DAYS.getName()).trim());
                }
                catch (NumberFormatException error)
                {
                    windowDays = DEFAULT_ANALYSIS_WINDOW_DAYS;
                }
            }

            windowEnd   = analysisTime;
            windowStart = (windowDays > 0) ? new Date(analysisTime.getTime() - (windowDays * 24L * 60L * 60L * 1000L)) : null;

            /*
             * Locate the log store: the action target first - a PostgreSQL database schema written by the
             * PostgreSQL OpenLineage log store, or a folder written by the file-based one - then the request
             * parameter naming a folder.
             */
            File                  logStoreDirectory = null;
            JDBCResourceConnector databaseLogStore  = null;
            String                databaseSchema    = null;
            String                logStoreName      = null;

            ActionTargetElement logStoreTarget = getActionTarget(OpenLineageAnalysisActionTarget.OPEN_LINEAGE_LOG_STORE.getName());

            if ((logStoreTarget != null) && (logStoreTarget.getTargetElement() != null))
            {
                logStoreConnector = governanceContext.getConnectorForAsset(logStoreTarget.getTargetElement().getElementGUID());

                if (logStoreConnector instanceof JDBCResourceConnector jdbcResourceConnector)
                {
                    jdbcResourceConnector.start();

                    databaseSchema = getDatabaseSchema(jdbcResourceConnector);

                    if (PostgresOpenLineageLogStoreSchema.isValidSchemaName(databaseSchema))
                    {
                        databaseLogStore = jdbcResourceConnector;
                        logStoreName     = jdbcResourceConnector.getDatabaseName() + "." + databaseSchema + " (" + logStoreTarget.getTargetElement().getElementGUID() + ")";
                    }
                    else
                    {
                        AuditLogMessageDefinition messageDefinition = LovelaceInsightAuditCode.OPEN_LINEAGE_NO_LOG_STORE.getMessageDefinition(governanceServiceName,
                                                                                                                                              logStoreTarget.getTargetElement().getElementGUID() + " (no valid databaseSchema)");
                        logRecord(methodName, messageDefinition);

                        List<String> outputGuards = new ArrayList<>();
                        outputGuards.add(Guard.SERVICE_FAILED.getName());

                        governanceContext.recordCompletionStatus(CompletionStatus.FAILED, outputGuards, null, null, messageDefinition);
                        return;
                    }
                }
                else if (logStoreConnector instanceof BasicFileStoreConnector fileStoreConnector)
                {
                    fileStoreConnector.start();

                    logStoreDirectory = fileStoreConnector.getFile();
                    logStoreName      = logStoreTarget.getTargetElement().getElementGUID();
                }
            }

            int elementsUpdated;

            if (databaseLogStore != null)
            {
                logRecord(methodName, LovelaceInsightAuditCode.OPEN_LINEAGE_ANALYSIS_STARTED.getMessageDefinition(governanceServiceName,
                                                                                                                 logStoreName,
                                                                                                                 formatDate(windowStart),
                                                                                                                 formatDate(windowEnd)));

                elementsUpdated = analyseDatabaseLogStore(databaseLogStore.getDataSource(), databaseSchema);
            }
            else
            {
                if (logStoreDirectory == null)
                {
                    logStoreDirectory = getLogStoreDirectory(requestParameters);

                    logStoreName = logStoreDirectory.getAbsolutePath();
                }

                if (! logStoreDirectory.isDirectory())
                {
                    AuditLogMessageDefinition messageDefinition = LovelaceInsightAuditCode.OPEN_LINEAGE_NO_LOG_STORE.getMessageDefinition(governanceServiceName,
                                                                                                                                          logStoreDirectory.getAbsolutePath());
                    logRecord(methodName, messageDefinition);

                    List<String> outputGuards = new ArrayList<>();
                    outputGuards.add(Guard.SERVICE_FAILED.getName());

                    governanceContext.recordCompletionStatus(CompletionStatus.FAILED, outputGuards, null, null, messageDefinition);
                    return;
                }

                logRecord(methodName, LovelaceInsightAuditCode.OPEN_LINEAGE_ANALYSIS_STARTED.getMessageDefinition(governanceServiceName,
                                                                                                                 logStoreDirectory.getAbsolutePath(),
                                                                                                                 formatDate(windowStart),
                                                                                                                 formatDate(windowEnd)));

                OpenLineageLogStoreReader logStoreReader = new OpenLineageLogStoreReader();

                if (requestParameters != null)
                {
                    logStoreReader.setAlternativeFacetNames(OpenLineageEgeriaFacetReader.parseFacetNames(requestParameters.get(OpenLineageAnalysisRequestParameter.RUN_RETRY_FACET_NAMES.getName())),
                                                            OpenLineageEgeriaFacetReader.parseFacetNames(requestParameters.get(OpenLineageAnalysisRequestParameter.PARAMETRIC_SWEEP_FACET_NAMES.getName())));
                }

                OpenLineageRunHistory history = logStoreReader.read(logStoreDirectory, windowStart, windowEnd);

                logEventsRead(history);

                elementsUpdated = analyse(history);
            }

            AuditLogMessageDefinition messageDefinition = LovelaceInsightAuditCode.OPEN_LINEAGE_ANALYSIS_COMPLETED.getMessageDefinition(governanceServiceName,
                                                                                                                                         Integer.toString(elementsUpdated),
                                                                                                                                         getAnalysisDescription(),
                                                                                                                                         logStoreName);
            logRecord(methodName, messageDefinition);

            List<String> outputGuards = new ArrayList<>();
            outputGuards.add(Guard.SERVICE_COMPLETED.getName());

            governanceContext.recordCompletionStatus(CompletionStatus.ACTIONED, outputGuards, null, null, messageDefinition);
        }
        catch (Exception error)
        {
            throw new ConnectorCheckedException(LovelaceInsightErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(governanceServiceName,
                                                                                                                   error.getClass().getName(),
                                                                                                                   error.getMessage()),
                                                this.getClass().getName(),
                                                methodName,
                                                error);
        }
        finally
        {
            HISTORY_LOCK.unlock();

            if (logStoreConnector != null)
            {
                try
                {
                    logStoreConnector.disconnect();
                }
                catch (Exception error)
                {
                    /* ignore */
                }
            }
        }
    }


    /* ==========================================================================
     * Locating the catalogued elements
     */

    /**
     * Stop a read returning the relationships of each element it finds.  The elements found by findProcess,
     * findDataAsset and findUniqueMatch are only used for their header (GUID and classifications such as
     * RunMetrics and DataScope) and properties.
     *
     * @param options options from the client
     * @param <T> type of options
     * @return the same options, set not to return relationships
     */
    protected static <T extends GetOptions> T withoutRelationships(T options)
    {
        options.setGraphQueryDepth(0);

        return options;
    }


    /**
     * Find the element that holds the run metrics of an OpenLineage job, using the same rules as the cataloguer.
     * For a step of a governance action process (reported by the governance action publisher) this is the
     * GovernanceActionProcessStep, since each step runs separately (see OpenLineageGovernanceActionResolver).
     * Otherwise it is the job's process: the DeployedSoftwareComponent the cataloguer created, the process named by
     * the legacy job naming, or the single process whose resourceName and namespacePath are the job's name and
     * namespace.
     *
     * @param jobHistory history of the job
     * @return element or null if there is no unique element for the job
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    protected OpenMetadataRootElement findProcess(OpenLineageRunHistory.JobHistory jobHistory) throws InvalidParameterException,
                                                                                                     PropertyServerException,
                                                                                                     UserNotAuthorizedException
    {
        final String methodName = "findProcess";

        OpenLineageRunHistory.Key job = jobHistory.job;

        if (processCache.containsKey(job))
        {
            return processCache.get(job);
        }

        if (jobHistory.governanceAction != null)
        {
            if (governanceActionResolver == null)
            {
                governanceActionResolver = new OpenLineageGovernanceActionResolver(governanceContext, governanceServiceName);
            }

            OpenLineageGovernanceActionResolver.GovernanceActionElements governanceAction = governanceActionResolver.resolve(jobHistory.governanceAction);

            if (governanceAction != null)
            {
                OpenMetadataRootElement processStep = null;

                if (governanceAction.processStepGUID() != null)
                {
                    ClassificationExplorerClient classificationClient = governanceContext.getClassificationExplorerClient();

                    processStep = classificationClient.getRootElementByGUID(governanceAction.processStepGUID(), withoutRelationships(classificationClient.getGetOptions()));
                }

                processCache.put(job, processStep);

                return processStep;
            }
        }

        AssetClient processClient = governanceContext.getAssetClient(OpenMetadataType.PROCESS.typeName);

        String qualifiedName = OpenMetadataType.DEPLOYED_SOFTWARE_COMPONENT.typeName + QUALIFIED_NAME_SEPARATOR +
                ((job.namespace() == null) ? UNKNOWN_NAMESPACE : job.namespace()) + QUALIFIED_NAME_SEPARATOR + job.name();

        OpenMetadataRootElement process = processClient.getAssetByUniqueName(qualifiedName, OpenMetadataProperty.QUALIFIED_NAME.name, withoutRelationships(processClient.getGetOptions()));

        if (process == null)
        {
            process = processClient.getAssetByUniqueName(LEGACY_JOB_QUALIFIED_NAME_PREFIX + job.name(), OpenMetadataProperty.QUALIFIED_NAME.name, withoutRelationships(processClient.getGetOptions()));
        }

        if (process == null)
        {
            process = findUniqueMatch(job, OpenMetadataType.PROCESS.typeName, methodName);
        }

        processCache.put(job, process);

        return process;
    }


    /**
     * Find the element that represents an OpenLineage dataset, using the same rules as the cataloguer (see
     * OpenLineageDataSetResolver): the first of the physical elements that describe the dataset - an asset, or a
     * schema attribute such as a relational table - or, if there are none, an abstraction (tabular data set or
     * collection) that is the dataset itself.
     *
     * @param dataset dataset identity
     * @return element or null if there is no element for the dataset
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    protected OpenMetadataRootElement findDataAsset(OpenLineageRunHistory.Key dataset) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        if (assetCache.containsKey(dataset))
        {
            return assetCache.get(dataset);
        }

        if (dataSetResolver == null)
        {
            dataSetResolver = new OpenLineageDataSetResolver(governanceContext, governanceServiceName);

            /*
             * A value that is not recognized results in the default matching.
             */
            Map<String, String> requestParameters = governanceContext.getRequestParameters();

            if (requestParameters != null)
            {
                dataSetResolver.setFileMatching(OpenLineageFileMatching.fromName(requestParameters.get(OpenLineageAnalysisRequestParameter.FILE_MATCHING.getName())));
            }
        }

        OpenLineageDataSetResolver.ResolvedDataSet resolvedDataSet = dataSetResolver.resolve(dataset.namespace(), dataset.name());
        OpenLineageDataSetResolver.MatchedElement  primary         = resolvedDataSet.primary();

        if (primary == null)
        {
            for (OpenLineageDataSetResolver.MatchedElement abstraction : resolvedDataSet.abstractions())
            {
                if (! abstraction.coversParent())
                {
                    primary = abstraction;
                    break;
                }
            }
        }

        OpenMetadataRootElement asset = null;

        if ((primary != null) && (primary.schemaAttribute()))
        {
            SchemaAttributeClient schemaAttributeClient = governanceContext.getSchemaAttributeClient();

            asset = schemaAttributeClient.getSchemaAttributeByGUID(primary.guid(), withoutRelationships(schemaAttributeClient.getGetOptions()));
        }
        else if (primary != null)
        {
            AssetClient assetClient = governanceContext.getAssetClient();

            asset = assetClient.getAssetByGUID(primary.guid(), withoutRelationships(assetClient.getGetOptions()));
        }

        assetCache.put(dataset, asset);

        return asset;
    }


    /**
     * Find the single asset of a type whose resourceName and namespacePath match an OpenLineage identity.
     *
     * @param key identity
     * @param typeName expected type (or supertype)
     * @param methodName calling method
     * @return asset or null (ambiguity and absence are both logged)
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository problem
     * @throws UserNotAuthorizedException security problem
     */
    private OpenMetadataRootElement findUniqueMatch(OpenLineageRunHistory.Key key,
                                                    String                    typeName,
                                                    String                    methodName) throws InvalidParameterException,
                                                                                                 PropertyServerException,
                                                                                                 UserNotAuthorizedException
    {
        AssetClient assetClient = governanceContext.getAssetClient();

        List<OpenMetadataRootElement> matches   = new ArrayList<>();
        int                           pageSize  = governanceContext.getMaxPageSize();
        int                           startFrom = 0;

        List<OpenMetadataRootElement> candidates = assetClient.getAssetsByName(key.name(), withoutRelationships(assetClient.getQueryOptions(startFrom, pageSize)));

        while ((candidates != null) && (! candidates.isEmpty()))
        {
            for (OpenMetadataRootElement candidate : candidates)
            {
                if ((candidate != null) && (candidate.getElementHeader() != null) && (candidate.getProperties() instanceof AssetProperties candidateProperties))
                {
                    if ((key.name().equals(candidateProperties.getResourceName())) &&
                        (Objects.equals(key.namespace(), candidateProperties.getNamespacePath())) &&
                        (propertyHelper.isTypeOf(candidate.getElementHeader(), typeName)))
                    {
                        matches.add(candidate);
                    }
                }
            }

            if (candidates.size() < pageSize)
            {
                break;
            }

            startFrom  = startFrom + pageSize;
            candidates = assetClient.getAssetsByName(key.name(), withoutRelationships(assetClient.getQueryOptions(startFrom, pageSize)));
        }

        if (matches.size() == 1)
        {
            return matches.get(0);
        }

        logRecord(methodName, LovelaceInsightAuditCode.OPEN_LINEAGE_ELEMENT_NOT_FOUND.getMessageDefinition(governanceServiceName,
                                                                                                          typeName,
                                                                                                          key.display(),
                                                                                                          Integer.toString(matches.size())));
        return null;
    }


    /* ==========================================================================
     * Helpers
     */

    /**
     * Format a date for messages and properties (ISO-8601, UTC).
     *
     * @param date date (may be null)
     * @return string
     */
    protected String formatDate(Date date)
    {
        if (date == null)
        {
            return "<none>";
        }

        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'");

        format.setTimeZone(TimeZone.getTimeZone("UTC"));

        return format.format(date);
    }


    /**
     * Describe a duration in milliseconds in human terms.
     *
     * @param millis milliseconds
     * @return string such as "2 hours 5 minutes"
     */
    protected String formatDuration(long millis)
    {
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        long hours   = minutes / 60;
        long days    = hours / 24;

        if (days > 0)
        {
            return days + " days " + (hours % 24) + " hours";
        }
        if (hours > 0)
        {
            return hours + " hours " + (minutes % 60) + " minutes";
        }
        if (minutes > 0)
        {
            return minutes + " minutes " + (seconds % 60) + " seconds";
        }

        return seconds + " seconds";
    }


    /**
     * Add the standard analysis properties to a map.
     *
     * @param properties map to fill
     */
    protected void addAnalysisProperties(Map<String, String> properties)
    {
        properties.put(ANALYSIS_TIME_PROPERTY, formatDate(analysisTime));
        properties.put(ANALYSIS_WINDOW_START_PROPERTY, formatDate(windowStart));
        properties.put(ANALYSIS_WINDOW_END_PROPERTY, formatDate(windowEnd));
        properties.put(ANALYSIS_SERVICE_PROPERTY, governanceServiceName);
    }


    /**
     * Return the length of the analysis window in days, bounded by the events actually seen.
     *
     * @param history history
     * @return days (at least 1)
     */
    protected double getWindowDays(OpenLineageRunHistory history)
    {
        Date start = windowStart;

        if ((start == null) || ((history.getEarliestEvent() != null) && (history.getEarliestEvent().after(start))))
        {
            start = history.getEarliestEvent();
        }

        if ((start == null) || (windowEnd == null))
        {
            return 1;
        }

        double days = (windowEnd.getTime() - start.getTime()) / (24.0 * 60 * 60 * 1000);

        return Math.max(days, 1);
    }


    /**
     * Add a long value to a string map.
     *
     * @param map map
     * @param key key
     * @param value value
     */
    protected void put(Map<String, String> map, String key, long value)
    {
        map.put(key, Long.toString(value));
    }


    /**
     * Add a double value to a string map, rounded to two decimal places.
     *
     * @param map map
     * @param key key
     * @param value value
     */
    protected void put(Map<String, String> map, String key, double value)
    {
        map.put(key, String.format("%.2f", value));
    }


    /**
     * Return the name of the database schema holding a PostgreSQL OpenLineage log store, from the configuration
     * of the schema asset's connection.
     *
     * @param jdbcResourceConnector connector to the database
     * @return schema name or null
     */
    static String getDatabaseSchema(JDBCResourceConnector jdbcResourceConnector)
    {
        final String propertyName = JDBCConfigurationProperty.DATABASE_SCHEMA.getName();

        if ((jdbcResourceConnector.getConnection() != null) &&
                (jdbcResourceConnector.getConnection().getConfigurationProperties() != null) &&
                (jdbcResourceConnector.getConnection().getConfigurationProperties().get(propertyName) != null))
        {
            return jdbcResourceConnector.getConnection().getConfigurationProperties().get(propertyName).toString();
        }

        return null;
    }


    /**
     * Return the log store directory to use when no log store action target is supplied: the directory named in the
     * logStoreDirectory request parameter, or else the directory the file-based OpenLineage log store publisher
     * writes to by default (logs/openlineage, relative to the platform's working directory).
     *
     * @param requestParameters request parameters for this run (may be null)
     * @return log store directory
     */
    static File getLogStoreDirectory(Map<String, String> requestParameters)
    {
        String name = OpenLineageAnalysisRequestParameter.LOG_STORE_DIRECTORY.getExample();

        if ((requestParameters != null) && (requestParameters.get(OpenLineageAnalysisRequestParameter.LOG_STORE_DIRECTORY.getName()) != null))
        {
            name = requestParameters.get(OpenLineageAnalysisRequestParameter.LOG_STORE_DIRECTORY.getName());
        }

        return new File(name);
    }
}
