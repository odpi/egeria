/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.postgres.survey;

import org.odpi.openmetadata.adapters.connectors.postgres.controls.PostgresConfigurationProperty;
import org.odpi.openmetadata.adapters.connectors.postgres.ffdc.PostgresAuditCode;
import org.odpi.openmetadata.adapters.connectors.postgres.utilities.PostgresUtils;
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
 * PostgresServerSurveyActionService surveys each of the databases hosted by a PostgreSQL Database Server.
 */
public class PostgresServerSurveyActionService extends SurveyActionServiceConnector
{
    private final List<JDBCResourceConnector> jdbcResourceConnectors = new CopyOnWriteArrayList<>();
    private       SurveyDatabaseElementResolver elementResolver      = null;

    /**
     * Indicates that the survey action service is completely configured and can begin processing.
     * <br><br>
     * The survey is broken into short units of work so that it does not hold a database transaction open for
     * its whole duration: every query runs in auto-commit mode, the connection to the server's postgres
     * database is released before the individual databases are surveyed, and each database is surveyed
     * through its own connection, which is released before the next database starts.  A database that cannot
     * be surveyed is logged and skipped, and the annotations for each database are stored as soon as that
     * database is complete, so a problem late in a large survey does not discard the work done before it.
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

            final String sqlCommand1 = "SELECT datname, datistemplate, datallowconn, has_database_privilege(datname, 'CONNECT') AS canconnect FROM pg_catalog.pg_database;";

            List<String> excludedDatabases = super.getArrayRequestOrConfigurationProperty(PostgresConfigurationProperty.EXCLUDE_DATABASE_LIST.getName(),
                                                                                          Collections.singletonList("postgres"));

            List<String> includedDatabases = super.getArrayRequestOrConfigurationProperty(PostgresConfigurationProperty.INCLUDE_DATABASE_LIST.getName(),
                                                                                          null);

            /*
             * Every database that the survey should cover is listed here with its status, whether or not the
             * survey is able to connect to it.
             */
            Map<String, DatabaseAccessStatus> databaseStatuses = new LinkedHashMap<>();
            boolean                           databasesFound   = false;

            PostgresDatabaseStatsExtractor statsExtractor = null;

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
                        /*
                         * Template databases are not user databases, so they are left out of the survey report.
                         */
                        if (! resultSet.getBoolean("datistemplate"))
                        {
                            String databaseName = resultSet.getString("datname");

                            databasesFound = true;

                            if (surveyContext.elementShouldBeSurveyed(databaseName, excludedDatabases, includedDatabases))
                            {
                                if (! resultSet.getBoolean("datallowconn"))
                                {
                                    databaseStatuses.put(databaseName, DatabaseAccessStatus.NOT_OPEN);

                                    logRecord(methodName, OSFAuditCode.DATABASE_NOT_OPEN.getMessageDefinition(surveyActionServiceName,
                                                                                                              databaseName,
                                                                                                              assetStore.getQualifiedName(),
                                                                                                              "datallowconn=false"));
                                }
                                else if (! resultSet.getBoolean("canconnect"))
                                {
                                    databaseStatuses.put(databaseName, DatabaseAccessStatus.NO_ACCESS);

                                    logRecord(methodName, PostgresAuditCode.NO_CONNECT_PRIVILEGE.getMessageDefinition(surveyActionServiceName,
                                                                                                                      databaseName,
                                                                                                                      assetStore.getQualifiedName(),
                                                                                                                      assetConnector.getConnection().getUserId()));
                                }
                                else
                                {
                                    databaseStatuses.put(databaseName, DatabaseAccessStatus.MEASURED);
                                }
                            }
                        }
                    }
                }

                if (! databasesFound)
                {
                    logRecord(methodName, PostgresAuditCode.NO_DATABASES.getMessageDefinition(surveyActionServiceName,
                                                                                              assetStore.getQualifiedName(),
                                                                                              assetStore.getAssetGUID()));
                }
                else
                {
                    List<String> excludedSchemas = super.getArrayRequestOrConfigurationProperty(PostgresConfigurationProperty.EXCLUDE_SCHEMA_NAMES.getName(),
                                                                                                null);

                    List<String> includedSchemas = super.getArrayRequestOrConfigurationProperty(PostgresConfigurationProperty.INCLUDE_SCHEMA_NAMES.getName(),
                                                                                                null);

                    statsExtractor = new PostgresDatabaseStatsExtractor(new ArrayList<>(databaseStatuses.keySet()),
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
                 * Stopping here records the server-level statistics for each database, without surveying
                 * the databases' schemas.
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
     * Survey the schemas in a single database and store the resulting annotations.  Any failure is logged and
     * confined to this database.  The connector for the database is disconnected afterwards, so that a server
     * with many databases does not accumulate an open connection pool for each of them.
     *
     * @param serverConnector connector to the server's postgres database
     * @param databaseName name of the database to survey
     * @param statsExtractor extractor holding the server-level statistics for the database
     * @param annotationStore destination for the annotations
     * @return SURVEYED; or the reason why the database could not be surveyed
     */
    private DatabaseAccessStatus surveyDatabase(JDBCResourceConnector          serverConnector,
                                                String                         databaseName,
                                                PostgresDatabaseStatsExtractor statsExtractor,
                                                AnnotationStore                annotationStore)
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
            return this.recordFailure(databaseName, statsExtractor, annotationStore, error);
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
     * Record that a database could not be surveyed, both in the audit log and in the survey report.  The report
     * includes any statistics about the database that have already been gathered.
     *
     * @param databaseName name of the database
     * @param statsExtractor extractor holding the statistics for the database
     * @param annotationStore destination for the annotation
     * @param error exception that stopped the survey of the database
     * @return reason why the database could not be surveyed
     */
    private DatabaseAccessStatus recordFailure(String                         databaseName,
                                               PostgresDatabaseStatsExtractor statsExtractor,
                                               AnnotationStore                annotationStore,
                                               Exception                      error)
    {
        final String methodName = "recordFailure";

        logRecord(methodName, PostgresAuditCode.DATABASE_NOT_SURVEYED.getMessageDefinition(surveyActionServiceName,
                                                                                           databaseName,
                                                                                           error.getClass().getName(),
                                                                                           error.getMessage()));

        statsExtractor.setAccessStatus(databaseName, DatabaseAccessStatus.FAILED);

        try
        {
            this.addAnnotations(statsExtractor.getAnnotations(databaseName), annotationStore);
        }
        catch (Exception annotationError)
        {
            logRecord(methodName, PostgresAuditCode.DATABASE_NOT_SURVEYED.getMessageDefinition(surveyActionServiceName,
                                                                                               databaseName,
                                                                                               annotationError.getClass().getName(),
                                                                                               annotationError.getMessage()));
        }

        return DatabaseAccessStatus.FAILED;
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
     * Return a started connector for a specific database.  This code is needed
     * because the databases are not catalogued at this time so we are creating connections to
     * each database based on the name of the database and the databaseURL used to connect to the
     * "postgres" database which describes the whole server.
     *
     * @param serverConnector connector to the server's postgres database
     * @param databaseName name of the database
     * @return started connector
     * @throws Exception the connector could not be created or started
     */
    private JDBCResourceConnector getDatabaseConnector(JDBCResourceConnector serverConnector,
                                                       String                databaseName) throws Exception
    {
        String serverNetworkAddress = serverConnector.getConnection().getEndpoint().getNetworkAddress();
        String databaseSpecificURL  = PostgresUtils.getDatabaseURL(serverNetworkAddress, databaseName);

        org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection databaseConnectionDetails =
                new org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection(serverConnector.getConnection());

        /*
         * The Connection copy constructor only takes a shallow copy of the endpoint, so mutating
         * databaseConnectionDetails.getEndpoint() in place would also corrupt the endpoint shared with
         * serverConnector's own connection - and every survey after the first would then be built from an
         * already-substituted URL instead of the original server URL.  Taking an explicit copy of the
         * endpoint avoids that.
         */
        org.odpi.openmetadata.frameworks.connectors.properties.beans.Endpoint databaseEndpoint =
                new org.odpi.openmetadata.frameworks.connectors.properties.beans.Endpoint(databaseConnectionDetails.getEndpoint());

        databaseEndpoint.setNetworkAddress(databaseSpecificURL);
        databaseConnectionDetails.setEndpoint(databaseEndpoint);

        ConnectorBroker connectorBroker = new ConnectorBroker(auditLog);

        JDBCResourceConnector newConnector = (JDBCResourceConnector) connectorBroker.getConnector(databaseConnectionDetails);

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
