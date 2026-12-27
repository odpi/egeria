/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.oracle.survey;

import org.odpi.openmetadata.adapters.connectors.oracle.controls.OracleConfigurationProperty;
import org.odpi.openmetadata.adapters.connectors.oracle.ffdc.OracleAuditCode;
import org.odpi.openmetadata.adapters.connectors.oracle.utilities.OracleUtils;
import org.odpi.openmetadata.adapters.connectors.resource.jdbc.JDBCResourceConnector;
import org.odpi.openmetadata.frameworks.connectors.ConnectorBroker;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.AnnotationStore;
import org.odpi.openmetadata.frameworks.opensurvey.DatabaseElementAnnotation;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyDatabaseElementResolver;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyActionServiceConnector;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyAssetStore;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnalysisStep;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyActionGuard;
import org.odpi.openmetadata.frameworks.opensurvey.ffdc.OSFAuditCode;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.DatabaseAccessStatus;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * OracleServerSurveyActionService surveys each of the pluggable databases (PDBs) hosted by a multitenant
 * Oracle Database Server.
 */
public class OracleServerSurveyActionService extends SurveyActionServiceConnector
{
    private final List<JDBCResourceConnector> jdbcResourceConnectors = new CopyOnWriteArrayList<>();
    private       SurveyDatabaseElementResolver elementResolver      = null;

    /**
     * Indicates that the survey action service is completely configured and can begin processing.
     * <br><br>
     * The survey is broken into short units of work so that it does not hold a database transaction open for
     * its whole duration (which would pin undo for its read-consistent snapshot and risk ORA-01555): every
     * query runs in auto-commit mode, the connection to the CDB root is released before the individual
     * pluggable databases are surveyed, and each pluggable database is surveyed through its own connection,
     * which is released before the next one starts.  A pluggable database that cannot be surveyed is logged
     * and skipped, and the annotations for each pluggable database are stored as soon as it is complete, so a
     * problem late in a large survey does not discard the work done before it.
     *
     * @throws ConnectorCheckedException a problem within the discovery service.
     * @throws UserNotAuthorizedException the connector was disconnected before/during start
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        final String  methodName = "start";

        super.start();

        try
        {
            AnnotationStore  annotationStore = surveyContext.getAnnotationStore();
            SurveyAssetStore assetStore      = surveyContext.getAssetStore();

            /*
             * The asset should have a special connector for databases.  If the connector is wrong the cast will fail.
             */
            connector = super.performCheckAssetAnalysisStep(JDBCResourceConnector.class, OpenMetadataType.SOFTWARE_SERVER.typeName);
            JDBCResourceConnector assetConnector = (JDBCResourceConnector)connector;
            assetConnector.start();

            if (super.isFinalAnalysisStep())
            {
                return;
            }

            annotationStore.setAnalysisStep(AnalysisStep.PROFILING_ASSOCIATED_RESOURCES.getName());

            /*
             * The asset connection is expected to be to the CDB root of a multitenant Oracle Database Server.
             * v$pdbs lists the pluggable databases (PDBs) hosted in the CDB, excluding the seed PDB used as
             * a template for creating new PDBs - the direct equivalent of PostgreSQL's datistemplate/datallowconn
             * filters on pg_database.  Oracle JDBC rejects a trailing ';' on a plain SQL statement.
             */
            final String sqlCommand1 = "SELECT name, open_mode FROM v$pdbs WHERE name != 'PDB$SEED'";

            List<String> excludedDatabases = super.getArrayRequestOrConfigurationProperty(OracleConfigurationProperty.EXCLUDE_DATABASE_LIST.getName(),
                                                                                          Collections.emptyList());

            List<String> includedDatabases = super.getArrayRequestOrConfigurationProperty(OracleConfigurationProperty.INCLUDE_DATABASE_LIST.getName(),
                                                                                          null);

            /*
             * Every database that the survey should cover is listed here with its status, whether or not the
             * survey is able to connect to it.
             */
            Map<String, DatabaseAccessStatus> databaseStatuses = new LinkedHashMap<>();
            boolean                           databasesFound   = false;

            OracleDatabaseStatsExtractor statsExtractor = null;

            DataSource jdbcDataSource = assetConnector.getDataSource();
            try (Connection jdbcConnection = jdbcDataSource.getConnection())
            {
                /*
                 * The survey only reads, so each query can be its own transaction.  The pool restores
                 * auto-commit to off when the connection is returned.
                 */
                jdbcConnection.setAutoCommit(true);

                try (PreparedStatement preparedStatement = jdbcConnection.prepareStatement(sqlCommand1);
                     ResultSet         resultSet         = preparedStatement.executeQuery())
                {
                    while (resultSet.next())
                    {
                        String databaseName = resultSet.getString("name");
                        String openMode     = resultSet.getString("open_mode");

                        databasesFound = true;

                        if (surveyContext.elementShouldBeSurveyed(databaseName, excludedDatabases, includedDatabases))
                        {
                            /*
                             * The survey only reads, so a PDB that is open READ ONLY can be surveyed as well as one
                             * that is READ WRITE.  Whether the userId has access to the PDB is not known until
                             * the survey tries to connect to it.
                             */
                            if (OracleUtils.isOpen(openMode))
                            {
                                databaseStatuses.put(databaseName, DatabaseAccessStatus.MEASURED);
                            }
                            else
                            {
                                databaseStatuses.put(databaseName, DatabaseAccessStatus.NOT_OPEN);

                                logRecord(methodName, OSFAuditCode.DATABASE_NOT_OPEN.getMessageDefinition(surveyActionServiceName,
                                                                                                          databaseName,
                                                                                                          assetStore.getQualifiedName(),
                                                                                                          openMode));
                            }
                        }
                    }
                }

                if (! databasesFound)
                {
                    /*
                     * The survey has worked correctly, but its report is empty.  The completion message, which is
                     * also written to the audit log, explains the likely cause.
                     */
                    surveyContext.recordCompletionStatus(SurveyActionGuard.SURVEY_COMPLETED.getCompletionStatus(),
                                                         Collections.singletonList(SurveyActionGuard.SURVEY_COMPLETED.getName()),
                                                         null,
                                                         null,
                                                         OracleAuditCode.DATABASES_NOT_VISIBLE.getMessageDefinition(surveyActionServiceName,
                                                                                                                    assetStore.getQualifiedName(),
                                                                                                                    assetConnector.getConnection().getUserId()));
                }
                else
                {
                    List<String> excludedSchemas = super.getArrayRequestOrConfigurationProperty(OracleConfigurationProperty.EXCLUDE_SCHEMA_NAMES.getName(),
                                                                                                null);

                    List<String> includedSchemas = super.getArrayRequestOrConfigurationProperty(OracleConfigurationProperty.INCLUDE_SCHEMA_NAMES.getName(),
                                                                                                null);

                    statsExtractor = new OracleDatabaseStatsExtractor(new ArrayList<>(databaseStatuses.keySet()),
                                                                      excludedSchemas,
                                                                      includedSchemas,
                                                                      this,
                                                                      auditLog,
                                                                      surveyActionServiceName);

                    statsExtractor.getDatabaseStatistics(jdbcConnection);

                    for (String databaseName : databaseStatuses.keySet())
                    {
                        statsExtractor.setAccessStatus(databaseName, databaseStatuses.get(databaseName));
                    }
                }
            }

            if (statsExtractor != null)
            {
                /*
                 * Stopping here records the server-level statistics for each pluggable database, without surveying
                 * the pluggable databases' schemas.
                 */
                if (super.isFinalAnalysisStep())
                {
                    this.addAnnotations(statsExtractor.getDatabaseAnnotations(), annotationStore);
                    super.recordDatabasesNotSurveyed(databaseStatuses, "databases");
                    return;
                }

                annotationStore.setAnalysisStep(AnalysisStep.PRODUCE_INVENTORY.getName());

                for (String databaseName : databaseStatuses.keySet())
                {
                    if (! super.isActive())
                    {
                        break;
                    }

                    if (databaseStatuses.get(databaseName) == DatabaseAccessStatus.MEASURED)
                    {
                        databaseStatuses.put(databaseName, this.surveyDatabase(assetConnector, databaseName, statsExtractor, annotationStore));
                    }
                    else
                    {
                        /*
                         * The survey report shows why the database was not surveyed.
                         */
                        this.addAnnotations(statsExtractor.getAnnotations(databaseName), annotationStore);
                    }
                }

                super.recordDatabasesNotSurveyed(databaseStatuses, "databases");
            }
        }
        catch (ConnectorCheckedException error)
        {
            throw error;
        }
        catch (Exception error)
        {
            super.handleUnexpectedException(methodName, error);
        }
    }


    /**
     * Survey the schemas in a single pluggable database and store the resulting annotations.  Any failure is
     * logged and confined to this pluggable database.  The connector for the pluggable database is
     * disconnected afterwards, so that a server with many pluggable databases does not accumulate an open
     * connection pool for each of them.
     *
     * @param serverConnector connector to the server's CDB root
     * @param databaseName name of the pluggable database to survey
     * @param statsExtractor extractor holding the server-level statistics for the pluggable database
     * @param annotationStore destination for the annotations
     * @return SURVEYED; or the reason why the database could not be surveyed
     */
    private DatabaseAccessStatus surveyDatabase(JDBCResourceConnector        serverConnector,
                                                String                       databaseName,
                                                OracleDatabaseStatsExtractor statsExtractor,
                                                AnnotationStore              annotationStore)
    {
        JDBCResourceConnector databaseConnector = null;

        try
        {
            databaseConnector = this.getDatabaseConnector(serverConnector, databaseName);

            try (Connection databaseSpecificConnection = databaseConnector.getDataSource().getConnection())
            {
                databaseSpecificConnection.setAutoCommit(true);

                statsExtractor.getSchemaStatistics(databaseName, databaseSpecificConnection);
            }

            this.addAnnotations(statsExtractor.getAnnotations(databaseName), annotationStore);

            return DatabaseAccessStatus.SURVEYED;
        }
        catch (Exception error)
        {
            return this.recordFailure(serverConnector, databaseName, statsExtractor, annotationStore, error);
        }
        finally
        {
            if (databaseConnector != null)
            {
                jdbcResourceConnectors.remove(databaseConnector);

                try
                {
                    databaseConnector.disconnect();
                }
                catch (Exception error)
                {
                    // Already reported by the connector; nothing more to release
                }
            }
        }
    }


    /**
     * Log that a pluggable database could not be surveyed, and record the reason in the pluggable database's results.
     *
     * @param serverConnector connector to the server
     * @param databaseName name of the pluggable database
     * @param statsExtractor extractor holding the statistics for the pluggable database
     * @param error exception that stopped the survey of the pluggable database
     * @return reason why the pluggable database could not be surveyed
     */
    private DatabaseAccessStatus logFailure(JDBCResourceConnector        serverConnector,
                                            String                       databaseName,
                                            OracleDatabaseStatsExtractor statsExtractor,
                                            Exception                    error)
    {
        final String methodName = "logFailure";

        DatabaseAccessStatus accessStatus;

        if (OracleUtils.isAccessDenied(error))
        {
            accessStatus = DatabaseAccessStatus.NO_ACCESS;

            logRecord(methodName, OracleAuditCode.NO_DATABASE_ACCESS.getMessageDefinition(surveyActionServiceName,
                                                                                          databaseName,
                                                                                          serverConnector.getConnection().getEndpoint().getNetworkAddress(),
                                                                                          serverConnector.getConnection().getUserId()));
        }
        else
        {
            accessStatus = DatabaseAccessStatus.FAILED;

            logRecord(methodName, OracleAuditCode.DATABASE_NOT_SURVEYED.getMessageDefinition(surveyActionServiceName,
                                                                                             databaseName,
                                                                                             error.getClass().getName(),
                                                                                             error.getMessage()));
        }

        statsExtractor.setAccessStatus(databaseName, accessStatus);

        return accessStatus;
    }


    /**
     * Record that a pluggable database could not be surveyed, both in the audit log and in the survey report.  The report
     * includes any statistics about the pluggable database that have already been gathered.
     *
     * @param serverConnector connector to the server
     * @param databaseName name of the pluggable database
     * @param statsExtractor extractor holding the statistics for the pluggable database
     * @param annotationStore destination for the annotation
     * @param error exception that stopped the survey of the pluggable database
     * @return reason why the pluggable database could not be surveyed
     */
    private DatabaseAccessStatus recordFailure(JDBCResourceConnector        serverConnector,
                                               String                       databaseName,
                                               OracleDatabaseStatsExtractor statsExtractor,
                                               AnnotationStore              annotationStore,
                                               Exception                    error)
    {
        final String methodName = "recordFailure";

        DatabaseAccessStatus accessStatus = this.logFailure(serverConnector, databaseName, statsExtractor, error);

        try
        {
            this.addAnnotations(statsExtractor.getAnnotations(databaseName), annotationStore);
        }
        catch (Exception annotationError)
        {
            logRecord(methodName, OracleAuditCode.DATABASE_NOT_SURVEYED.getMessageDefinition(surveyActionServiceName,
                                                                                             databaseName,
                                                                                             annotationError.getClass().getName(),
                                                                                             annotationError.getMessage()));
        }

        return accessStatus;
    }


    /**
     * Store annotations, linking each to the catalogued database, schema, table or column that it describes -
     * or to the surveyed server if that element has not been catalogued.
     *
     * @param annotations annotations to store (may be null)
     * @param annotationStore destination for the annotations
     * @throws Exception problem storing an annotation
     */
    private void addAnnotations(List<DatabaseElementAnnotation> annotations,
                                AnnotationStore                 annotationStore) throws Exception
    {
        if (annotations != null)
        {
            if (elementResolver == null)
            {
                elementResolver = SurveyDatabaseElementResolver.forServer(surveyContext.getOpenMetadataStore(),
                                                                          surveyContext.getAssetGUID());
            }

            for (DatabaseElementAnnotation annotation : annotations)
            {
                if (super.isActive())
                {
                    annotationStore.addAnnotation(annotation.annotationProperties(),
                                                  elementResolver.getDescribedElementGUID(annotation));
                }
            }
        }
    }


    /**
     * Return a started connector for a specific pluggable database (PDB).  This code is needed
     * because the PDBs are not catalogued at this time so we are creating connections to
     * each PDB based on the name of the PDB (used as its service name in an EZCONNECT URL) and the
     * databaseURL used to connect to the CDB root.
     *
     * @param serverConnector connector to the server's CDB root
     * @param databaseName name of the pluggable database
     * @return started connector
     * @throws Exception the connector could not be created or started
     */
    private JDBCResourceConnector getDatabaseConnector(JDBCResourceConnector serverConnector,
                                                       String                databaseName) throws Exception
    {
        ConnectorBroker connectorBroker = new ConnectorBroker(auditLog);

        JDBCResourceConnector newConnector = (JDBCResourceConnector) connectorBroker.getConnector(OracleUtils.getDatabaseConnection(serverConnector.getConnection(), databaseName));

        /*
         * Track the connector before it is started so that a connector whose start() fails is still released
         * by disconnect().
         */
        jdbcResourceConnectors.add(newConnector);

        newConnector.start();

        return newConnector;
    }


    /**
     * Free up any resources held since the connector is no longer needed.
     *
     * @throws ConnectorCheckedException the connector detected a problem.
     */
    @Override
    public synchronized void disconnect() throws ConnectorCheckedException
    {
        super.disconnect();

        for (JDBCResourceConnector resourceConnector: jdbcResourceConnectors)
        {
            if ((resourceConnector != null) && (resourceConnector.isActive()))
            {
                resourceConnector.disconnect();
            }
        }
    }
}
