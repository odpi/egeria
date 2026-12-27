/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.oracle.ffdc;

import org.odpi.openmetadata.frameworks.auditlog.AuditLogRecordSeverityLevel;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageSet;


/**
 * The OracleAuditCode is used to define the message content for the OMRS Audit Log.
 * The 5 fields in the enum are:
 * <ul>
 *     <li>Log Message Identifier - to uniquely identify the message</li>
 *     <li>Severity - is this an event, decision, action, error or exception</li>
 *     <li>Log Message Text - includes placeholder to allow additional values to be captured</li>
 *     <li>Additional Information - further parameters and data relating to the audit message (optional)</li>
 *     <li>SystemAction - describes the result of the situation</li>
 *     <li>UserAction - describes how a user should correct the situation</li>
 * </ul>
 */
public enum OracleAuditCode implements AuditLogMessageSet
{
    /**
     * ORACLE-CONNECTOR-0001 - The Oracle Database connector {0} received an unexpected {1} exception during method {2}; the error message was: {3}
     */
    UNEXPECTED_EXCEPTION("ORACLE-CONNECTOR-0001",
                         AuditLogRecordSeverityLevel.EXCEPTION,
                         "The Oracle Database connector {0} received an unexpected {1} exception during method {2}; the error message was: {3}",
                         "The connector cannot process the current request.",
                         "Use the details from the error message to determine the cause of the error and retry the request once it is resolved.",
                         "https://egeria-project.org/egeria-solutions/leveraging-oracle/overview/"),

    /**
     * ORACLE-CONNECTOR-0002 - The {0} survey action service cannot retrieve details of any pluggable databases for Oracle Database Server {1}
     */
    NO_DATABASES( "ORACLE-CONNECTOR-0002",
                       AuditLogRecordSeverityLevel.INFO,
                       "The {0} survey action service cannot retrieve details of any pluggable databases for Oracle Database Server {1} ({2})",
                       "The survey terminates.",
                       "This may not be an error if there are no user pluggable databases on the database server.  If there are, check the permissions associated with the database userId.",
                       "https://egeria-project.org/egeria-solutions/leveraging-oracle/overview/"),

    /**
     * ORACLE-CONNECTOR-0003 - The {0} integration connector has catalogued Oracle Pluggable Database {1} ({2})
     */
    CATALOGED_DATABASE( "ORACLE-CONNECTOR-0003",
                  AuditLogRecordSeverityLevel.INFO,
                  "The {0} integration connector has catalogued Oracle Pluggable Database {1} ({2})",
                  "The integration connector looks for another pluggable database.",
                  "This is an information message showing that the integration connector has found a new pluggable database.",
                  "https://egeria-project.org/egeria-solutions/leveraging-oracle/overview/"),


    /**
     * ORACLE-CONNECTOR-0004 - The {0} integration connector is skipping Oracle Pluggable Database {1} ({2}) because it is already catalogued
     */
    SKIPPING_DATABASE( "ORACLE-CONNECTOR-0004",
                        AuditLogRecordSeverityLevel.INFO,
                        "The {0} integration connector is skipping Oracle Pluggable Database {1} ({2}) because it is already catalogued",
                        "The integration connector continues, looking for another pluggable database.",
                        "This is an information message showing that the integration connector is working, but does not need to do any processing on this pluggable database.",
                        "https://egeria-project.org/egeria-solutions/leveraging-oracle/overview/"),


    /**
     * ORACLE-CONNECTOR-0007 - The {0} Oracle Database Connector has been supplied with a friendship connector with GUID {1}
     */
    FRIENDSHIP_GUID("ORACLE-CONNECTOR-0007",
                    AuditLogRecordSeverityLevel.INFO,
                    "The {0} Oracle Database Connector has been supplied with a friendship connector with GUID {1}",
                    "The friendship connector is an integration connector that is able to catalog a JDBC database.  Therefore, they will cooperate to synchronize the contents of the Oracle Database Server with the open metadata ecosystem.",
                    "No action is required, this message is just to acknowledge that that the two integration connectors are going to collaborate to catalog the entire contents of the Oracle Database Server.",
                    "https://egeria-project.org/egeria-solutions/leveraging-oracle/overview/"),

    /**
     * ORACLE-CONNECTOR-0009 - The {0} Connector has added a catalog target relationship {1} from friendship connector {2} to Oracle Pluggable Database Asset {3} for Database {4}
     */
    NEW_CATALOG_TARGET("ORACLE-CONNECTOR-0009",
                       AuditLogRecordSeverityLevel.INFO,
                       "The {0} Connector has added a catalog target relationship {1} from friendship connector {2} to Oracle Pluggable Database Asset {3} for Database {4}",
                       "The connector has requested that its friendship connector starts to catalog a new Oracle Pluggable Database.",
                       "Verify that the cataloguing starts the next time that the friendship connector refreshes.",
                       "https://egeria-project.org/egeria-solutions/leveraging-oracle/overview/"),

    /**
     * ORACLE-CONNECTOR-0010 - The {0} survey action service is unable to survey pluggable database {1} because of a {2} exception with message: {3}
     */
    DATABASE_NOT_SURVEYED("ORACLE-CONNECTOR-0010",
                          AuditLogRecordSeverityLevel.ERROR,
                          "The {0} survey action service is unable to survey pluggable database {1} because of a {2} exception with message: {3}",
                          "The survey report shows that the survey of this pluggable database failed, along with any statistics that have already been gathered.  The survey continues with the remaining pluggable databases.",
                          "Use the exception message to determine the cause of the error; it is often a missing CREATE SESSION privilege for the survey's userId in the pluggable database, or a pluggable database whose service is not registered with the listener.  Once it is resolved, rerun the survey.",
                          "https://egeria-project.org/egeria-solutions/leveraging-oracle/overview/"),

    /**
     * ORACLE-CONNECTOR-0011 - The {0} survey action service is unable to retrieve the {1} for {2} because of a {3} exception with message: {4}
     */
    SURVEY_QUERY_FAILED("ORACLE-CONNECTOR-0011",
                        AuditLogRecordSeverityLevel.ERROR,
                        "The {0} survey action service is unable to retrieve the {1} for {2} because of a {3} exception with message: {4}",
                        "The survey continues, but its results for this element are incomplete.",
                        "Use the exception message to determine the cause of the error; it is often a missing privilege for the survey's userId (such as SELECT on DBA_SEGMENTS or CDB_DATA_FILES), a snapshot too old (ORA-01555) error, or a table that was dropped while the survey was running.  Once it is resolved, rerun the survey.",
                        "https://egeria-project.org/egeria-solutions/leveraging-oracle/overview/"),

    /**
     * ORACLE-CONNECTOR-0012 - The {0} survey action service is skipping pluggable database {1} on Oracle Database Server {2} because its userId {3} does not have access to it
     */
    NO_DATABASE_ACCESS("ORACLE-CONNECTOR-0012",
                       AuditLogRecordSeverityLevel.INFO,
                       "The {0} survey action service is skipping pluggable database {1} on Oracle Database Server {2} because its userId {3} does not have access to it",
                       "The survey report shows that the pluggable database is not accessible.  The survey continues with the remaining pluggable databases.",
                       "This is expected if the pluggable database is deliberately out of reach of this userId.  Otherwise, grant the userId CREATE SESSION in the pluggable database, or add the pluggable database to the excludeDatabaseList configuration property to stop this message.",
                       "https://egeria-project.org/egeria-solutions/leveraging-oracle/overview/"),

    /**
     * ORACLE-CONNECTOR-0013 - The {0} integration connector is not cataloguing pluggable database {1} on Oracle Database Server {2} because its userId {3} does not have access to it
     */
    NOT_CATALOGING_DATABASE("ORACLE-CONNECTOR-0013",
                            AuditLogRecordSeverityLevel.INFO,
                            "The {0} integration connector is not cataloguing pluggable database {1} on Oracle Database Server {2} because its userId {3} does not have access to it",
                            "No metadata is created for this pluggable database.  The integration connector continues with the remaining pluggable databases, and tries this one again on its next refresh.",
                            "This is expected if the pluggable database is deliberately out of reach of this userId.  Otherwise, grant the userId CREATE SESSION in the pluggable database, and it is catalogued on the next refresh.  Alternatively, add the pluggable database to the excludeDatabaseList configuration property to stop this message.",
                            "https://egeria-project.org/egeria-solutions/leveraging-oracle/overview/"),

    /**
     * ORACLE-CONNECTOR-0014 - The {0} integration connector is not cataloguing pluggable database {1} on Oracle Database Server {2} because connecting to it resulted in a {3} exception with message: {4}
     */
    DATABASE_NOT_REACHED("ORACLE-CONNECTOR-0014",
                         AuditLogRecordSeverityLevel.ERROR,
                         "The {0} integration connector is not cataloguing pluggable database {1} on Oracle Database Server {2} because connecting to it resulted in a {3} exception with message: {4}",
                         "The failure is confined to this pluggable database, and no metadata is created for it.  The integration connector continues with the remaining pluggable databases, and tries this one again on its next refresh.",
                         "Use the exception message to determine the cause of the error; it may be a pluggable database whose service is not registered with the listener, or a pluggable database that is not accepting connections.  Once it is resolved, the pluggable database is catalogued on the next refresh.",
                         "https://egeria-project.org/egeria-solutions/leveraging-oracle/overview/"),

    /**
     * ORACLE-CONNECTOR-0015 - The {0} connector cannot see any pluggable databases on Oracle Database Server {1} using userId {2}
     */
    DATABASES_NOT_VISIBLE("ORACLE-CONNECTOR-0015",
                          AuditLogRecordSeverityLevel.ACTION,
                          "The {0} connector cannot see any pluggable databases on Oracle Database Server {1} using userId {2}",
                          "No pluggable databases are surveyed or catalogued for this server.",
                          "Oracle only lists the pluggable databases that the userId is permitted to see.  Check that the CONTAINER_DATA attribute of the userId is set to ALL in the CDB root (ALTER USER userId SET CONTAINER_DATA=ALL CONTAINER=CURRENT), and that the connection is to the CDB root rather than to a pluggable database.  Then rerun the survey, or wait for the next refresh of the integration connector.  No action is needed if the server does not have any pluggable databases.",
                          "https://egeria-project.org/egeria-solutions/leveraging-oracle/overview/"),

    ;

    private final String                     logMessageId;
    private final AuditLogRecordSeverityLevel severity;
    private final String                     logMessage;
    private final String                     systemAction;
    private final String                     userAction;
    private final String                     url;


    /**
     * Constructor for the message definitions that have no page to link to.
     *
     * @param messageId - unique id for the message
     * @param severity - severity of the message
     * @param message - text for the message
     * @param systemAction - description of the action taken by the system when the condition happened
     * @param userAction - instructions for resolving the situation, if any
     */
    OracleAuditCode(String                      messageId,
                    AuditLogRecordSeverityLevel severity,
                    String                      message,
                    String                      systemAction,
                    String                      userAction)
    {
        this(messageId, severity, message, systemAction, userAction, null);
    }


    /**
     * Constructor
     *
     * @param messageId - unique id for the message
     * @param severity - severity of the message
     * @param message - text for the message
     * @param systemAction - description of the action taken by the system when the condition happened
     * @param userAction - instructions for resolving the situation, if any
     * @param url link to a page that describes the component or concept behind
     *            this message - null if there is no suitable page
     */
    OracleAuditCode(String                      messageId,
                    AuditLogRecordSeverityLevel severity,
                    String                      message,
                    String                      systemAction,
                    String                      userAction,
                    String                      url)
    {
        this.logMessageId = messageId;
        this.severity = severity;
        this.logMessage = message;
        this.systemAction = systemAction;
        this.userAction = userAction;
        this.url        = url;
    }


    /**
     * Retrieve a message definition object for logging.  This method is used when there are no message inserts.
     *
     * @return message definition object.
     */
    @Override
    public AuditLogMessageDefinition getMessageDefinition()
    {
        return new AuditLogMessageDefinition(logMessageId,
                                             severity,
                                             logMessage,
                                             systemAction,
                                             userAction,
                                             url);
    }


    /**
     * Retrieve a message definition object for logging.  This method is used when there are values to be inserted into the message.
     *
     * @param params array of parameters (all strings).  They are inserted into the message according to the numbering in the message text.
     * @return message definition object.
     */
    @Override
    public AuditLogMessageDefinition getMessageDefinition(String ...params)
    {
        AuditLogMessageDefinition messageDefinition = new AuditLogMessageDefinition(logMessageId,
                                                                                    severity,
                                                                                    logMessage,
                                                                                    systemAction,
                                                                                    userAction,
                                                                                    url);
        messageDefinition.setMessageParameters(params);
        return messageDefinition;
    }


    /**
     * JSON-style toString
     *
     * @return string of property names and values for this enum
     */
    @Override
    public String toString()
    {
        return "OracleAuditCode{" +
                "logMessageId='" + logMessageId + '\'' +
                ", severity=" + severity +
                ", logMessage='" + logMessage + '\'' +
                ", systemAction='" + systemAction + '\'' +
                ", userAction='" + userAction + '\'' +
                ", url='" + url + '\'' +
                '}';
    }
}
