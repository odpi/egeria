/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.ffdc;

import org.odpi.openmetadata.frameworks.auditlog.AuditLogRecordSeverityLevel;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageSet;


/**
 * The SurveyServiceAuditCode is used to define the message content for the OMRS Audit Log.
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
public enum SurveyServiceAuditCode implements AuditLogMessageSet
{
    /**
     * SURVEY-ACTION-SERVICE-0002 - The survey action service {0} is creating log file {1}
     */
    CREATING_LOG_FILE("SURVEY-ACTION-SERVICE-0002",
                     AuditLogRecordSeverityLevel.INFO,
                     "The survey action service {0} is creating log file {1} which is catalogued as CSVFile asset {2}",
                     "This message tells the survey team that a particular survey log file is being created.",
                     "No specific action is required.  The results are added to the log file and the asset for this log file is catalogued as a CSV file.",
                     "https://egeria-project.org/concepts/survey-action-service/"),

    /**
     * SURVEY-ACTION-SERVICE-0003 - The survey action service {0} is overriding log file {1}
     */
    REUSING_LOG_FILE("SURVEY-ACTION-SERVICE-0003",
                     AuditLogRecordSeverityLevel.INFO,
                     "The survey action service {0} is overriding log file {1}",
                     "This message warns the survey team that a particular survey log file is being reused.",
                     "No specific action is required.  The new results are appended to the existing results.",
                     "https://egeria-project.org/concepts/survey-action-service/"),

    /**
     * SURVEY-ACTION-SERVICE-0004 - The survey action service {0} is surveying the {1} folder (directory) with an analysis level of {2}
     */
    SURVEYING_FOLDER("SURVEY-ACTION-SERVICE-0004",
                     AuditLogRecordSeverityLevel.INFO,
                     "The survey action service {0} is surveying the {1} folder (directory) with an analysis level of {2}",
                     "This message shows that the starting folder to survey.",
                     "No specific action is required.  This message is marking the start of the survey process.",
                     "https://egeria-project.org/concepts/survey-action-service/"),

    /**
     * SURVEY-ACTION-SERVICE-0003 - The survey action service {0} is has surveyed {1} files and folders (directories)
     */
    PROGRESS_REPORT("SURVEY-ACTION-SERVICE-0005",
                     AuditLogRecordSeverityLevel.INFO,
                     "The survey action service {0} is has surveyed {1} files and folders (directories)",
                     "This message shows that the progress of the survey.",
                     "No specific action is required.  This message is marking the progress of the survey process.",
                     "https://egeria-project.org/concepts/survey-action-service/"),

    /**
     * SURVEY-ACTION-SERVICE-0001 - The survey action service received an unexpected exception {0} during method {1}; the error message was: {2}
     */
    FILE_IO_ERROR("SURVEY-ACTION-SERVICE-0006",
                         AuditLogRecordSeverityLevel.ERROR,
                         "The survey action service {0} received an unexpected IO exception {1} when it attempted to access the attributes of file {2}; the error message was: {3}",
                         "The file is skipped and will not appear in the totals for this folder.  However a separate request for action annotation with a log file of all of the inaccessible files is created.",
                         "If this file is of interest and you want it to be included in the survey report, use the details from the error message to determine the cause of the access error; retry the survey once it is resolved.",
                         "https://egeria-project.org/concepts/survey-action-service/"),

    /**
     * SURVEY-ACTION-SERVICE-0007 - The survey action service {0} is not counting the values in the columns of Parquet file {1} because the DuckDB JDBC driver is not available
     */
    PARQUET_VALUES_NOT_READ("SURVEY-ACTION-SERVICE-0007",
                            AuditLogRecordSeverityLevel.INFO,
                            "The survey action service {0} is not counting the values in the columns of Parquet file {1} because the DuckDB JDBC driver is not available",
                            "The survey continues.  The profile of each column is built from the statistics in the file's footer, and so it includes the range of values, and the number of values and nulls, but not how many times each value occurs.",
                            "If the counts of each value are needed, add the DuckDB JDBC driver (org.duckdb:duckdb_jdbc) to the class path of the engine host and rerun the survey.  It is included in the OMAG Server Platform.",
                            "https://egeria-project.org/concepts/survey-action-service/"),

    /**
     * SURVEY-ACTION-SERVICE-0008 - The survey action service {0} was not able to count the values in column {1} of Parquet file {2}; the exception was {3} with message: {4}
     */
    PARQUET_VALUES_READ_FAILED("SURVEY-ACTION-SERVICE-0008",
                               AuditLogRecordSeverityLevel.EXCEPTION,
                               "The survey action service {0} was not able to count the values in column {1} of Parquet file {2}; the exception was {3} with message: {4}",
                               "The survey continues.  The profile of this column is built from the statistics in the file's footer and does not include how many times each value occurs.",
                               "Use the details from the exception to determine why the values could not be read.  The file may have been changed or removed while the survey was running, in which case rerun the survey.",
                               "https://egeria-project.org/concepts/survey-action-service/"),

    /**
     * SURVEY-ACTION-SERVICE-0009 - The survey action service {0} is checking directory {1} against the layout described by {2}; the layout standard rule is {3} and the enforcement mode is {4}
     */
    VALIDATING_LAYOUT("SURVEY-ACTION-SERVICE-0009",
                      AuditLogRecordSeverityLevel.INFO,
                      "The survey action service {0} is checking directory {1} against the layout described by {2}; the layout standard rule is {3} and the enforcement mode is {4}",
                      "The survey compares each file and directory beneath the surveyed directory with the layout.",
                      "No action is required.  This message shows which layout standard applies to the surveyed directory.",
                      "https://egeria-project.org/concepts/survey-action-service/"),

    /**
     * SURVEY-ACTION-SERVICE-0010 - The survey action service {0} has checked directory {1} against its layout: {2} checks were made, {3} violations were found and the conformance score is {4}
     */
    LAYOUT_VALIDATED("SURVEY-ACTION-SERVICE-0010",
                     AuditLogRecordSeverityLevel.INFO,
                     "The survey action service {0} has checked directory {1} against its layout: {2} checks were made, {3} violations were found and the conformance score is {4}",
                     "The conformance score and the violations are recorded in a directory structure annotation.  If the layout standard is enforced, a path violation annotation is created for each violation in the Produce Actions analysis step.",
                     "If there are violations, review the directory structure annotation in the survey report and either correct the files and directories or change the layout.",
                     "https://egeria-project.org/concepts/survey-action-service/"),

    /**
     * SURVEY-ACTION-SERVICE-0011 - The survey action service {0} has proposed a layout for directory {1}: {2} of {3} sibling directories share the most common structure, giving a homogeneity of {4} and a confidence of {5}
     */
    LAYOUT_PROPOSED("SURVEY-ACTION-SERVICE-0011",
                    AuditLogRecordSeverityLevel.INFO,
                    "The survey action service {0} has proposed a layout for directory {1}: {2} of {3} sibling directories share the most common structure, giving a homogeneity of {4} and a confidence of {5}",
                    "The proposed layout is recorded in a directory structure annotation.  Nothing is enforced.",
                    "Review the proposed layout in the survey report.  To adopt it, set it up as a DirectorySchemaType attached to the directory.",
                    "https://egeria-project.org/concepts/survey-action-service/"),

    /**
     * SURVEY-ACTION-SERVICE-0012 - The survey action service {0} found {1} layout violations in directory {2}; path violation annotations are created for the first {3} only
     */
    PATH_VIOLATIONS_CAPPED("SURVEY-ACTION-SERVICE-0012",
                           AuditLogRecordSeverityLevel.INFO,
                           "The survey action service {0} found {1} layout violations in directory {2}; path violation annotations are created for the first {3} only",
                           "The survey continues.  Every violation is counted in the conformance score, but only the first ones each have a path violation annotation.",
                           "Correct the violations and rerun the survey to see the others, or increase the maxPathViolations request parameter.",
                           "https://egeria-project.org/concepts/survey-action-service/"),

    /**
     * SURVEY-ACTION-SERVICE-0013 - The survey action service {0} is not able to use the layout {1} attached to directory {2}; the problem is: {3}
     */
    INVALID_LAYOUT("SURVEY-ACTION-SERVICE-0013",
                   AuditLogRecordSeverityLevel.ERROR,
                   "The survey action service {0} is not able to use the layout {1} attached to directory {2}; the problem is: {3}",
                   "The survey continues without checking the layout of the directory.",
                   "Correct the name pattern of the path segment named in the message and rerun the survey.",
                   "https://egeria-project.org/concepts/survey-action-service/"),

    /**
     * SURVEY-ACTION-SERVICE-0014 - The survey action service {0} was not able to retrieve the layout standard for directory {1}; the exception was {2} with message: {3}
     */
    LAYOUT_NOT_READ("SURVEY-ACTION-SERVICE-0014",
                    AuditLogRecordSeverityLevel.EXCEPTION,
                    "The survey action service {0} was not able to retrieve the layout standard for directory {1}; the exception was {2} with message: {3}",
                    "The survey continues.  No directory structure annotation or path violation annotations are produced for the directory.",
                    "Use the details from the exception to determine why the layout standard could not be retrieved.  The userId of the survey action service may not have access to the layout or its rule.",
                    "https://egeria-project.org/concepts/survey-action-service/"),

    /**
     * SURVEY-ACTION-SERVICE-0015 - The governance action service {0} has adopted layout {1} as the layout standard for directory {2}; the rule is {3} and the enforcement mode is {4}
     */
    LAYOUT_ADOPTED("SURVEY-ACTION-SERVICE-0015",
                   AuditLogRecordSeverityLevel.INFO,
                   "The governance action service {0} has adopted layout {1} as the layout standard for directory {2}; the rule is {3} and the enforcement mode is {4}",
                   "The layout is stored as a DirectorySchemaType.  Either it is attached to the directory, or it is attached to a new LayoutStandardRule that governs the directory.",
                   "No action is required.  The next folder survey checks the directory against this layout.",
                   "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * SURVEY-ACTION-SERVICE-0016 - The governance action service {0} has not adopted a layout for element {1}; the guard is {2} and the reason is: {3}
     */
    LAYOUT_NOT_ADOPTED("SURVEY-ACTION-SERVICE-0016",
                       AuditLogRecordSeverityLevel.INFO,
                       "The governance action service {0} has not adopted a layout for element {1}; the guard is {2} and the reason is: {3}",
                       "The governance action service makes no change for this element and returns the guard.",
                       "Use the reason in the message to decide what to change, then run the governance action again.",
                       "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * SURVEY-ACTION-SERVICE-0017 - The survey action service {0} is using {1} compound asset rules to survey directory {2}: {3}
     */
    COMPOUND_ASSET_RULES("SURVEY-ACTION-SERVICE-0017",
                         AuditLogRecordSeverityLevel.INFO,
                         "The survey action service {0} is using {1} compound asset rules to survey directory {2}: {3}",
                         "A directory, or group of files, that matches one of the rules is reported as a single data set.  The files inside it are counted and measured but are not surveyed individually.",
                         "No action is required.  To survey every file individually, set the compoundAssetFolding request parameter to NONE.  To add a rule, add a valid metadata value for the compoundAssetRule property or use the compoundAssetRules request parameter."),

    /**
     * SURVEY-ACTION-SERVICE-0018 - The survey action service {0} is ignoring a compound asset rule from the open metadata reference data because it is not valid: {1}
     */
    INVALID_COMPOUND_ASSET_RULE("SURVEY-ACTION-SERVICE-0018",
                                AuditLogRecordSeverityLevel.ERROR,
                                "The survey action service {0} is ignoring a compound asset rule from the open metadata reference data because it is not valid: {1}",
                                "The survey continues with the other rules.  Directories that this rule was intended to recognize are surveyed file by file.",
                                "Correct the additional properties of the valid metadata value for the compoundAssetRule property that is named in the message, then run the survey again."),

    /**
     * SURVEY-ACTION-SERVICE-0019 - The survey action service {0} found {1} compound assets in directory {2}; of the {3} directories checked for change, {4} were unchanged since an earlier survey and their {5} files were not profiled again
     */
    CHANGE_DETECTION_RESULT("SURVEY-ACTION-SERVICE-0019",
                            AuditLogRecordSeverityLevel.INFO,
                            "The survey action service {0} found {1} compound assets in directory {2}; of the {3} directories checked for change, {4} were unchanged since an earlier survey and their {5} files were not profiled again",
                            "The figures for an unchanged directory are taken from the change fingerprint annotation recorded by the earlier survey.  A directory is unchanged if the names, sizes and last modified times of everything beneath it are the same.",
                            "No action is required.  To profile every directory again, for example after adding to the file reference data, set the changeDetection request parameter to FULL_RESCAN."),


    /**
     * SURVEY-ACTION-SERVICE-0020 - The {0} survey action service is recording path names beneath {2} for the files it finds in local directory {1}
     */
    CANONICAL_PATH_NAMES("SURVEY-ACTION-SERVICE-0020",
                         AuditLogRecordSeverityLevel.INFO,
                         "The {0} survey action service is recording path names beneath {2} for the files it finds in local directory {1}",
                         "The surveyed directory is catalogued with a path name that is different from the place it is mounted on this machine.  The path names in the survey report use the catalogued path name so that they match the catalogued files, and the results of surveys run on other machines.",
                         "No action is required.  To use a different path name, set the canonicalPathName request parameter.",
                         "https://egeria-project.org/concepts/survey-action-service/")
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
    SurveyServiceAuditCode(String                      messageId,
                           AuditLogRecordSeverityLevel severity,
                           String                      message,
                           String                      systemAction,
                           String                      userAction)
    {
        this(messageId, severity, message, systemAction, userAction, null);
    }


    /**
     * The constructor for SurveyServiceAuditCode expects to be passed one of the enumeration rows defined in
     * SurveyServiceAuditCode above.   For example:
     * <br>
     *     SurveyServiceAuditCode   auditCode = SurveyServiceAuditCode.SERVER_NOT_AVAILABLE;
     * <br>
     * This will expand out to the 5 parameters shown below.
     *
     * @param messageId - unique id for the message
     * @param severity - severity of the message
     * @param message - text for the message
     * @param systemAction - description of the action taken by the system when the condition happened
     * @param userAction - instructions for resolving the situation, if any
     * @param url link to a page that describes the component or concept behind
     *            this message - null if there is no suitable page
     */
    SurveyServiceAuditCode(String                      messageId,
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
        return "SurveyServiceAuditCode{" +
                "logMessageId='" + logMessageId + '\'' +
                ", severity=" + severity +
                ", logMessage='" + logMessage + '\'' +
                ", systemAction='" + systemAction + '\'' +
                ", userAction='" + userAction + '\'' +
                ", url='" + url + '\'' +
                '}';
    }
}
