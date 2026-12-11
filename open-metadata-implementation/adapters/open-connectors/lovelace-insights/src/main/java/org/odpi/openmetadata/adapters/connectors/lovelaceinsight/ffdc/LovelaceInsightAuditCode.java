/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.lovelaceinsight.ffdc;

import org.odpi.openmetadata.frameworks.auditlog.AuditLogRecordSeverityLevel;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageSet;


/**
 * The LovelaceInsightAuditCode is used to define the message content for the Audit Log.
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
public enum LovelaceInsightAuditCode implements AuditLogMessageSet
{
    /**
     * LOVELACE-INSIGHTS-0018 - The {0} governance action service has processed the {1} governance zone ({2})
     */
    GOVERNANCE_ZONE_PROCESSED("LOVELACE-INSIGHTS-0018",
                              AuditLogRecordSeverityLevel.INFO,
                              "The {0} governance service has processed the {1} governance zone ({2})",
                              "The service will move on to the next governance zone until all have been processed.",
                              "No action is required except to validate that each of the governance zones have been processed.",
                              "https://egeria-project.org/egeria-solutions/organization-insight/overview/"),


    /**
     * LOVELACE-INSIGHTS-0038 - The {0} governance action service {0} completed successfully
     */
    SERVICE_COMPLETED_SUCCESSFULLY("LOVELACE-INSIGHTS-0038",
                                   AuditLogRecordSeverityLevel.INFO,
                                   "The {0} governance action service has completed successfully",
                                   "The service is shutting down.",
                                   "No action is required except to validate that the shutdown is occurring at an appropriate time.",
                                   "https://egeria-project.org/egeria-solutions/organization-insight/overview/"),


    /**
     * LOVELACE-INSIGHTS-0039 - The {0} governance action service is analysing OpenLineage log store {1} for events between {2} and {3}
     */
    OPEN_LINEAGE_ANALYSIS_STARTED("LOVELACE-INSIGHTS-0039",
                                  AuditLogRecordSeverityLevel.INFO,
                                  "The {0} governance action service is analysing OpenLineage log store {1} for events between {2} and {3}",
                                  "The service is reading the OpenLineage events in the log store that fall within its analysis window.",
                                  "No action is required.  This message records the log store and window being analysed.",
                                  "https://egeria-project.org/egeria-solutions/leveraging-open-lineage/overview/"),

    /**
     * LOVELACE-INSIGHTS-0040 - The {0} governance action service read {1} OpenLineage events covering {2} jobs and {3} datasets; {4} stored events could not be read
     */
    OPEN_LINEAGE_EVENTS_READ("LOVELACE-INSIGHTS-0040",
                             AuditLogRecordSeverityLevel.INFO,
                             "The {0} governance action service read {1} OpenLineage events covering {2} jobs and {3} datasets; {4} stored events could not be read",
                             "The service has built the run history from the log store and is starting its analysis.",
                             "If stored events could not be read, check the log store for entries that are not OpenLineage run events in JSON.",
                             "https://egeria-project.org/egeria-solutions/leveraging-open-lineage/overview/"),

    /**
     * LOVELACE-INSIGHTS-0041 - The {0} governance action service has completed, updating {1} elements with {2} from OpenLineage log store {3}
     */
    OPEN_LINEAGE_ANALYSIS_COMPLETED("LOVELACE-INSIGHTS-0041",
                                    AuditLogRecordSeverityLevel.INFO,
                                    "The {0} governance action service has completed, updating {1} elements with {2} from OpenLineage log store {3}",
                                    "The service has finished its analysis of the log store.",
                                    "No action is required.  This message records how many elements were updated.",
                                    "https://egeria-project.org/egeria-solutions/leveraging-open-lineage/overview/"),

    /**
     * LOVELACE-INSIGHTS-0042 - The {0} governance action service found {3} elements of type {1} for OpenLineage element {2} so it is skipped
     */
    OPEN_LINEAGE_ELEMENT_NOT_FOUND("LOVELACE-INSIGHTS-0042",
                                   AuditLogRecordSeverityLevel.INFO,
                                   "The {0} governance action service found {3} elements of type {1} for OpenLineage element {2} so it is skipped",
                                   "The service only updates elements that it can identify uniquely by namespace and resource name.  Either the element has not been catalogued by the OpenLineage cataloguer, or there are duplicates awaiting resolution.",
                                   "Ensure the OpenLineage cataloguer is running against the same events, and resolve any duplicate elements.",
                                   "https://egeria-project.org/egeria-solutions/leveraging-open-lineage/overview/"),

    /**
     * LOVELACE-INSIGHTS-0043 - The {0} governance action service has profiled {3} runs of job {1} into process {2}; the inferred schedule is {4}
     */
    OPEN_LINEAGE_PROCESS_PROFILED("LOVELACE-INSIGHTS-0043",
                                  AuditLogRecordSeverityLevel.INFO,
                                  "The {0} governance action service has profiled {3} runs of job {1} into process {2}; the inferred schedule is {4}",
                                  "The RunMetrics classification of the process has been updated with the run profile.",
                                  "No action is required.  This message records the process that was updated.",
                                  "https://egeria-project.org/egeria-solutions/leveraging-open-lineage/overview/"),

    /**
     * LOVELACE-INSIGHTS-0044 - The {0} governance action service has updated the data scope of dataset {1} (asset {2}); the write pattern is {3} and the data collection window is {4} to {5}
     */
    OPEN_LINEAGE_DATA_SCOPE_UPDATED("LOVELACE-INSIGHTS-0044",
                                    AuditLogRecordSeverityLevel.INFO,
                                    "The {0} governance action service has updated the data scope of dataset {1} (asset {2}); the write pattern is {3} and the data collection window is {4} to {5}",
                                    "The DataScope classification of the asset has been updated from the series of writes and reads in the log store.",
                                    "No action is required.  This message records the asset that was updated.",
                                    "https://egeria-project.org/egeria-solutions/leveraging-open-lineage/overview/"),

    /**
     * LOVELACE-INSIGHTS-0045 - The {0} governance action service has summarised the data quality of {1} {2} (element {3}) across {4} dimensions with an overall pass rate of {5}%
     */
    OPEN_LINEAGE_DATA_QUALITY_SUMMARISED("LOVELACE-INSIGHTS-0045",
                                         AuditLogRecordSeverityLevel.INFO,
                                         "The {0} governance action service has summarised the data quality of {1} {2} (element {3}) across {4} dimensions with an overall pass rate of {5}%",
                                         "A survey report with a quality annotation per dimension has been attached to the element.",
                                         "Review the survey report for dimensions with low pass rates.",
                                         "https://egeria-project.org/egeria-solutions/leveraging-open-lineage/overview/"),

    /**
     * LOVELACE-INSIGHTS-0046 - The {0} governance action service cannot find an OpenLineage log store to analyse (directory: {1})
     */
    OPEN_LINEAGE_NO_LOG_STORE("LOVELACE-INSIGHTS-0046",
                              AuditLogRecordSeverityLevel.ERROR,
                              "The {0} governance action service cannot find an OpenLineage log store to analyse (directory: {1})",
                              "The service needs either an openLineageLogStore action target that is a folder asset, or a logStoreDirectory request parameter naming an existing directory.  It has stopped without performing any analysis.",
                              "Add the log store folder as an action target of the governance action type, or set the logStoreDirectory request parameter, and rerun the service.",
                              "https://egeria-project.org/egeria-solutions/leveraging-open-lineage/overview/"),

    /**
     * LOVELACE-INSIGHTS-0047 - The {0} governance action service has profiled the member popularity of {1} collections, creating or updating the MemberPopularityProfile of {2} of them; {3} could not be stored
     */
    MEMBER_POPULARITY_PROFILED("LOVELACE-INSIGHTS-0047",
                               AuditLogRecordSeverityLevel.INFO,
                               "The {0} governance action service has profiled the member popularity of {1} collections, creating or updating the MemberPopularityProfile of {2} of them; {3} could not be stored",
                               "Each root collection, glossary, data sharing hub, collection folder and digital product catalog has had the usage activity of its members totalled.  Nested collections are profiled first, so the activity of the leaf members ripples up through each level to the top.  Profiles whose counts have not changed are left alone.",
                               "No action is required.  This message is for monitoring the progress of the popularity profiler.",
                               "https://egeria-project.org/types/7/0795-Usage-Activity/"),

    /**
     * LOVELACE-INSIGHTS-0048 - The {0} governance action service is unable to store the MemberPopularityProfile of {1} {2} because of exception {3} with message {4}
     */
    MEMBER_POPULARITY_PROFILE_NOT_STORED("LOVELACE-INSIGHTS-0048",
                                         AuditLogRecordSeverityLevel.ERROR,
                                         "The {0} governance action service is unable to store the MemberPopularityProfile of {1} {2} because of exception {3} with message {4}",
                                         "The collection is skipped and the service moves on to the next one.  Its members' activity is still added to the profiles of the collections that contain it.",
                                         "If the exception is a UserNotAuthorizedException, grant the governance engine's user permission to classify elements in the collection's governance zones.  Otherwise, use the exception to determine why the metadata access server could not be updated.",
                                         "https://egeria-project.org/types/7/0795-Usage-Activity/"),

    /**
     * LOVELACE-INSIGHTS-0049 - The {0} governance action service is unable to update the data scope of dataset {1} (asset {2}) because of exception {3} with message {4}
     */
    OPEN_LINEAGE_DATA_SCOPE_NOT_UPDATED("LOVELACE-INSIGHTS-0049",
                                        AuditLogRecordSeverityLevel.ERROR,
                                        "The {0} governance action service is unable to update the data scope of dataset {1} (asset {2}) because of exception {3} with message {4}",
                                        "The asset is skipped and the service moves on to the next dataset.  The asset's DataScope classification is unchanged.",
                                        "If the exception is a UserNotAuthorizedException, grant the governance engine's user permission to classify the asset.  Otherwise, use the exception to determine why the metadata access server could not be updated.  The asset is retried on the next run.",
                                        "https://egeria-project.org/egeria-solutions/leveraging-open-lineage/overview/"),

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
    LovelaceInsightAuditCode(String                      messageId,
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
    LovelaceInsightAuditCode(String                      messageId,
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
        return "LovelaceInsightAuditCode{" +
                "logMessageId='" + logMessageId + '\'' +
                ", severity=" + severity +
                ", logMessage='" + logMessage + '\'' +
                ", systemAction='" + systemAction + '\'' +
                ", userAction='" + userAction + '\'' +
                ", url='" + url + '\'' +
                '}';
    }
}
