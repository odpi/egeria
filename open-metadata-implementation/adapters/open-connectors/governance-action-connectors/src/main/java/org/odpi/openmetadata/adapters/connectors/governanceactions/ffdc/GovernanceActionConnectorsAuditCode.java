/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.governanceactions.ffdc;

import org.odpi.openmetadata.frameworks.auditlog.AuditLogRecordSeverityLevel;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageSet;


/**
 * The GovernanceActionConnectorsAuditCode is used to define the message content for the OMRS Audit Log.
 * The 5 fields in the enum are:
 * <ul>
 *     <li>Log Message Id - to uniquely identify the message</li>
 *     <li>Severity - is this an event, decision, action, error or exception</li>
 *     <li>Log Message Text - includes placeholder to allow additional values to be captured</li>
 *     <li>Additional Information - further parameters and data relating to the audit message (optional)</li>
 *     <li>SystemAction - describes the result of the situation</li>
 *     <li>UserAction - describes how a user should correct the situation</li>
 * </ul>
 */
public enum GovernanceActionConnectorsAuditCode implements AuditLogMessageSet
{
    /**
     * GOVERNANCE-ACTION-CONNECTORS-0001 - The {0} governance action service is copying source file {1} to destination file {2}
     */
    COPY_FILE("GOVERNANCE-ACTION-CONNECTORS-0001",
              AuditLogRecordSeverityLevel.INFO,
              "The {0} governance action service is copying source file {1} to destination file {2}",
              "The provisioning governance action service connector is designed to deploy files on request.  " +
                                  "This message confirms that a file has been copied.",
              "No specific action is required.  This message is to log that a copy provisioning action has taken place.",
              "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0002 - The {0} governance action service is moving source file {1} to destination file {2}
     */
    MOVE_FILE("GOVERNANCE-ACTION-CONNECTORS-0002",
              AuditLogRecordSeverityLevel.INFO,
              "The {0} governance action service is moving source file {1} to destination file {2}",
              "The provisioning governance action service connector is designed to deploy files on request.  " +
                      "This message confirms that a file has been moved.",
              "No specific action is required.  This message is to log that a move provisioning action has taken place.",
              "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0004 - The {0} governance action service has created lineage from source {1} to process {2} to destination {3}
     */
    CREATED_LINEAGE("GOVERNANCE-ACTION-CONNECTORS-0004",
                    AuditLogRecordSeverityLevel.INFO,
                        "The {0} governance action service has created lineage from source {1} to process {2} to destination {3}",
                        "The provisioning governance action service connector has created lineage to cover the data movement it has just performed.",
                        "Validate that the lineage is being created between the correct metadata elements.",
                        "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0005 - The {0} governance action service has been called without a source file name to work with
     */
    NO_SOURCE_FILE_NAME("GOVERNANCE-ACTION-CONNECTORS-0005",
                        AuditLogRecordSeverityLevel.ERROR,
                "The {0} governance action service has been called without a source file name to work with",
                "The provisioning governance action service connector is designed to manage files on request.  " +
                        "It cannot operate without the name of the source file and so it terminates with a FAILED completion status.",
                "The source file is passed to the governance action service through the request parameters or via the TargetForAction " +
                        "relationship.  Correct the information passed to the governance service and rerun the request.",
                        "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0006 - The {0} governance action service cannot provision file {1} 
     * to {2} destination folder using {3} file pattern
     */
    FILE_PATTERN_FULL("GOVERNANCE-ACTION-CONNECTORS-0006",
                      AuditLogRecordSeverityLevel.ERROR,
                      "The {0} governance action service cannot provision file {1} to {2} destination folder using {3} file pattern",
                      "This message is logged and the governance action is marked as failed",
                      "Since no exception occurred it means that there are currently files already occupying all the possible file names allowed by the file pattern.  " +
                                      "Files in the destination folder need to be deleted or this connector needs to be reconfigured with a new destination folder or file pattern.",
                                      "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0007 - The {0} governance action service encountered an {1} exception when provisioning file {2} to {3}
     * destination folder using the {4} file pattern.  The exception message included was {5}
     */
    FILE_PROVISIONING_EXCEPTION("GOVERNANCE-ACTION-CONNECTORS-0007",
                                AuditLogRecordSeverityLevel.EXCEPTION,
                                "The {0} governance action service encountered an {1} exception when provisioning file {2} to {3} destination folder using the {4} file pattern.  The exception message included was {5}",
                                "The exception is logged.  More messages may follow if follow on attempts are made to provision the file.  These can help to determine how to recover from this error.",
                                "This message contains the exception that was the original cause of the problem. Use the information from the " +
                                  "exception stack trace to determine why the connector is not able to access the directory and resolve that issue.  " +
                                  "Use the messages that were subsequently logged during the error handling to discover how to re-run the " +
                                  "file provisioning service once the original cause of the error has been corrected.",
                                  "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0008 - The {0} governance action service encountered an {1} exception when attempting to retrieve the file 
     * path name from the attached endpoint.  The exception message included was {5}
     */
    ENDPOINT_EXCEPTION("GOVERNANCE-ACTION-CONNECTORS-0008",
                       AuditLogRecordSeverityLevel.EXCEPTION,
                           "The {0} governance action service encountered an {1} exception when attempting to retrieve the file path name from the attached endpoint.  The exception message included was {5}",
                           "The governance action connector will use the qualified name of the asset as the path name to work with",
                           "This message contains the exception that was the original cause of the problem. If using the qualified name is not " +
                                   "working, use the information from the " +
                                   "exception stack trace to determine why the connector is not able to access the endpoint and resolve that issue.  " +
                                   "Use the messages that were subsequently logged during the error handling to discover how to re-run the " +
                                   "governance action service once the file path name on the attached endpoint has been corrected.",
                                   "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0009 - The {0} governance action service is using the qualified name from the Folder asset as the path name: {1}
     */
    QUALIFIED_NAME_PATH_NAME("GOVERNANCE-ACTION-CONNECTORS-0009",
                             AuditLogRecordSeverityLevel.INFO,
                       "The {0} governance action service is using the qualified name from the Folder asset as the path name: {1}",
                       "The governance action connector will use the qualified name of the asset as the path name to work with.",
                       "Validate that the qualified name is a good choice for the path name.  If it is not, add a connection " +
                               "with an endpoint that has the desired path in its networkAddress property.",
                               "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0010 - The {0} governance action service detected that asset {1} has no linked connection
     */
    NO_LINKED_CONNECTION("GOVERNANCE-ACTION-CONNECTORS-0010",
                         AuditLogRecordSeverityLevel.INFO,
                             "The {0} governance action service detected that asset {1} has no linked connection",
                             "Since the asset has no connection, the governance action connector will use the qualified name of the " +
                                     "asset as the path name to work with.",
                             "The governance action service will next produce the GOVERNANCE-ACTION-CONNECTORS-0006 message with the " +
                                     "qualified name.  Follow the instructions for this message.",
                                     "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0011 - The {0} governance action service detected that asset {1} has {2} linked connections for 
     * asset {3} and is not sure which one to use since they have inconsistent networkAddress properties in their endpoint
     */
    TOO_MANY_CONNECTIONS("GOVERNANCE-ACTION-CONNECTORS-0011",
                         AuditLogRecordSeverityLevel.INFO,
                         "The {0} governance action service detected that asset {1} has {2} linked connections for asset {3} and is not sure " +
                                 "which one to use since they have inconsistent networkAddress properties in their endpoint",
                         "Since the governance action service cannot choose an appropriate endpoint, it " +
                                 "will use the qualified name of the asset as the path name to work with.",
                         "The governance action service will next produce the GOVERNANCE-ACTION-CONNECTORS-0006 message with the " +
                                 "qualified name embedded in it.  Follow the instructions for this message.",
                                 "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0012 - The context for {0} governance action service returned a RelatedMetadataElement with a
     * null related element: {1}
     */
    NO_RELATED_ASSET("GOVERNANCE-ACTION-CONNECTORS-0012",
                     AuditLogRecordSeverityLevel.ERROR,
                     "The context for {0} governance action service returned a RelatedMetadataElement with a null related element: {1}",
                     "The governance action service stops attempting extract the path name from the connection and " +
                                 "will use the qualified name of the asset as the path name to work with.",
                     "The governance action service will write the GOVERNANCE-ACTION-CONNECTORS-0006 message with the " +
                                 "qualified name embedded in it.  Follow the instructions for this message.  Also investigate why the related " +
                                 "element returned a null related element.  This is a logic error in the context or one of its " +
                                 "underlying services.",
                                 "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0013 - The {0} governance action service detected that asset {1} has no endpoint linked to connection {2}
     */
    NO_LINKED_ENDPOINT("GOVERNANCE-ACTION-CONNECTORS-0013",
                       AuditLogRecordSeverityLevel.INFO,
                         "The {0} governance action service detected that asset {1} has no endpoint linked to connection {2}",
                         "Since the asset's connection has no endpoint, the governance action connector will use the qualified name of the " +
                                 "asset as the path name to work with.",
                         "The governance action service will next write out the GOVERNANCE-ACTION-CONNECTORS-0006 message with the " +
                                 "qualified name.  Follow the instructions for this message.",
                                 "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0014 - The {0} governance action service detected that asset {1} has a linked connection {2} with {3} linked
     * endpoints which is not valid: {4}
     */
    TOO_MANY_ENDPOINTS("GOVERNANCE-ACTION-CONNECTORS-0014",
                       AuditLogRecordSeverityLevel.ERROR,
                         "The {0} governance action service detected that asset {1} has a linked connection {2} with {3} linked " +
                                 "endpoints which is not valid: {4}",
                         "The governance action service ignores this connection.",
                         "The governance action service will search for additional connections.",
                         "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0015 - The {0} governance action service detected that the endpoint {1} linked to connection {2}
     * for asset {3} has no networkAddressProperty
     */
    NO_NETWORK_ADDRESS("GOVERNANCE-ACTION-CONNECTORS-0015",
                       AuditLogRecordSeverityLevel.INFO,
                       "The {0} governance action service detected that the endpoint {1} linked to connection {2} for asset {3} has no networkAddressProperty",
                       "Since the asset's connection has no networkAddress in its endpoint, the governance action connector will use the qualified name of the " +
                               "asset as the path name to work with.",
                       "The governance action service will log the GOVERNANCE-ACTION-CONNECTORS-0006 message with the " +
                               "qualified name.  Follow the instructions for this message.",
                               "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0016 - The {0} governance action service received a {1} exception when it registered its completion status.  
     * The exception message is: {2}
     * <br>
     * Note the absence of an apostrophe in "exception message".  An audit log message is formatted by
     * MessageFormat, where a single quote starts a quoted section and everything after it is taken literally -
     * so "the exception's message is: {2}" reports "the exceptions message is: {2}", losing the one thing the
     * message exists to say.
     */
    UNABLE_TO_SET_COMPLETION_STATUS("GOVERNANCE-ACTION-CONNECTORS-0016",
                                    AuditLogRecordSeverityLevel.INFO,
                       "The {0} governance action service received a {1} exception when it registered its completion status.  The exception message is: {2}",
                       "The governance action throws a GovernanceServiceException in the hope that the hosting server is able to clean up.",
                       "Review the exception messages that are logged about the same time as one of them will point to the root cause of the error.",
                       "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0017 - The {0} governance action service received a {1} exception when it registered a listener with the 
     * governance context.  The exception message is: {2}
     */
    UNABLE_TO_REGISTER_LISTENER("GOVERNANCE-ACTION-CONNECTORS-0017",
                                AuditLogRecordSeverityLevel.INFO,
                                    "The {0} governance action service received a {1} exception when it registered a listener with the governance context.  The exception message is: {2}",
                                    "The governance action service throws a GovernanceServiceException.",
                                    "This is likely to be a configuration error.  Review the description of the exception's message to understand what is not set up correctly and " +
                                            "and follow its instructions.",
                                            "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0018 - The {0} governance action service has no targets to operate on
     */
    NO_TARGETS("GOVERNANCE-ACTION-CONNECTORS-0018",
               AuditLogRecordSeverityLevel.ERROR,
               "The {0} governance action service has no targets to operate on",
               "The governance action service returns an INVALID completion status because it has nothing to work on.",
               "This is an error in the way that the governance action service has been called." +
                                        "Identify the way it was called which could be a direct invocation through the initiateGovernanceAction() method," +
                                        "or as part of a governance action process.  Then correct this approach so that an action target is set up.",
                                        "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0019 - The {0} governance action service has publishZones set to null
     */
    NO_ZONES("GOVERNANCE-ACTION-CONNECTORS-0019",
             AuditLogRecordSeverityLevel.INFO,
                                "The {0} governance action service has publishZones set to null",
                                "The governance action service will remove the AssetZoneMembership classification from the action target elements so that they are visible to all.",
                                "Verify that this is the intended behaviour.  If zones are needed, the zone names are passed as a configuration property or as a " +
                                        "request parameter.  Either method can provide a valid list of zone names expressed as a comma separated list " +
                                        "(for example: zone1,zone2) that will control the visibility of the asset.",
                                        "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0020 - The {0} governance action service is publishing asset {1} to the following zones: {2}
     */
    SETTING_ZONES("GOVERNANCE-ACTION-CONNECTORS-0020",
                  AuditLogRecordSeverityLevel.INFO,
                                "The {0} governance action service is publishing asset {1} to the following zones: {2}",
                                "This governance action service completes normally.",
                                "Validate that these are the intended zones.",
                                "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0021 - The {0} governance action service is initiating governance action process {1} with request parameters 
     * {2} for action targets {3}
     */
    INITIATE_PROCESS("GOVERNANCE-ACTION-CONNECTORS-0021",
                     AuditLogRecordSeverityLevel.INFO,
                     "The {0} governance action service is initiating governance action process {1} with request parameters {2} for action targets {3}",
                     "The request is sent to the partner metadata server and executed.  This results in governance services running on one or more engine host servers.",
                     "Validate that the call to the process has the expected parameters and executes successfully.",
                     "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0022 - The {0} governance action service encountered an {1} exception initiating governance action process {2}
     * with request parameters {3} for action targets {4}.  The exception message included was {5}
     */
    INITIATE_PROCESS_EXCEPTION("GOVERNANCE-ACTION-CONNECTORS-0022",
                               AuditLogRecordSeverityLevel.EXCEPTION,
                           "The {0} governance action service encountered an {1} exception initiating governance action process {2} with request parameters {3} for action targets {4}.  The exception message included was {5}",
                           "The exception is logged.  More messages may follow if follow on attempts are made to initiate the process.  These can help to determine how to recover from this error.",
                           "This message contains the exception that was the original cause of the problem. Use the information from the " +
                                   "exception stack trace to determine why the connector is not able to initiate the process and resolve that issue.  " +
                                   "Use the messages that were subsequently logged during the error handling to discover how to re-run the " +
                                   "governance action process once the original cause of the error has been corrected.",
                                   "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0023 - The {0} governance action service cannot retrieve the template {1} configured in property {2}.  
     * The asset {3} was created without a template
     */
    MISSING_TEMPLATE("GOVERNANCE-ACTION-CONNECTORS-0023",
                     AuditLogRecordSeverityLevel.ERROR,
                               "The {0} governance action service cannot retrieve the template {1} configured in property {2}.",
                               "The asset is created with the supplied parameters.",
                               "Determine whether the template name is specified incorrectly, or if the name is correct, why it is not accessible to governance service.  Once the situation has been corrected, future assets will be created with the right template.  However this asset may need some remediation to add the values that would have been added by the template.",
                               "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0024 - {0}
     */
    BLANK_INFO_LOG_MESSAGE("GOVERNANCE-ACTION-CONNECTORS-0024",
                     AuditLogRecordSeverityLevel.INFO,
                     "{0}",
                     "The message is supplied by the caller.",
                     "Look at the message text to understand any actions.",
                     "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0025 - The {0} governance action service is attaching the retention classification to asset {1} with an archive time of {2} and a delete time of {3}
     */
    SETTING_RETENTION("GOVERNANCE-ACTION-CONNECTORS-0025",
                  AuditLogRecordSeverityLevel.INFO,
                  "The {0} governance action service is attaching the retention classification to asset {1} with an archive time of {2} and a delete time of {3}",
                  "This governance action service completes normally once the retention classification is attached.",
                  "Validate that these are the intended retention dates.",
                  "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0026 - The {0} governance action service has not been passed a steward as an action target
     */
    NO_STEWARD("GOVERNANCE-ACTION-CONNECTORS-0026",
             AuditLogRecordSeverityLevel.ERROR,
             "The {0} governance action service has not been passed a steward as an action target",
             "The governance action service will stop with a completion status of INVALID.",
             "Rerun the request, but this time add a steward action target.",
             "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0027 - The {0} governance action service has not been passed a survey report as an action target
     */
    NO_SURVEY_REPORT("GOVERNANCE-ACTION-CONNECTORS-0027",
               AuditLogRecordSeverityLevel.ERROR,
               "The {0} governance action service has not been passed a survey report as an action target",
               "The governance action service will end with a completion status of INVALID.",
               "Rerun the request, but this time add a survey report action target.",
               "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0028 - No request for action annotations detected in survey report {0}
     */
    NO_RFAS("GOVERNANCE-ACTION-CONNECTORS-0028",
               AuditLogRecordSeverityLevel.INFO,
               "No request for action annotations detected in survey report {0}",
               "The governance action service will stop with a completion status of ACTIONED.",
               "No action is required since the survey completed successfully.",
               "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0029 - {0} request for action annotations detected in survey report {1}
     */
    RFAS_DETECTED("GOVERNANCE-ACTION-CONNECTORS-0029",
            AuditLogRecordSeverityLevel.INFO,
            "{0} request for action annotations detected in survey report {1}",
            "The governance action service will stop with a completion status of ACTIONED. A ToDo has been created for each Request for Action annotation to notify the appropriate steward.",
            "Instructions for the action to take are in the Todos and the attached requests for action.",
            "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0030 - The {0} governance action service has not been passed the unique identifier of the server's template as a request parameter
     */
    NO_TEMPLATE_GUID("GOVERNANCE-ACTION-CONNECTORS-0030",
                     AuditLogRecordSeverityLevel.ERROR,
                     "The {0} governance action service has not been passed the unique identifier of the server's template as a request parameter",
                     "The governance action service will terminate with a completion status of INVALID.",
                     "Rerun the request, but this time add a templateGUID request parameter.",
                     "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-00301- The {0} governance action service has not been passed the unique identifier of an integration connector as an action target
     */
    NO_CONNECTOR("GOVERNANCE-ACTION-CONNECTORS-0031",
                     AuditLogRecordSeverityLevel.ERROR,
                     "The {0} governance action service has not been passed the unique identifier of an integration connector as an action target",
                     "The governance action service will immediately end with a completion status of INVALID.",
                     "Rerun the request, but this time add an integrationConnector action target.",
                     "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0032 - Integration connector {0} is now cataloging {1} server at {2}
     */
    CONNECTOR_CONFIGURED("GOVERNANCE-ACTION-CONNECTORS-0032",
                  AuditLogRecordSeverityLevel.INFO,
                  "Integration connector {0} is now cataloging {1} server {2}",
                  "The governance action service has completed the setup of the integration connector.  It will exit with a completion status of ACTIONED.",
                  "Check that the integration connector is able to contact the server and the cataloguing is operating as expected.",
                  "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0033 - The {0} governance action service has not been passed a {1} action target
     */
    MISSING_ACTION_TARGET("GOVERNANCE-ACTION-CONNECTORS-0033",
               AuditLogRecordSeverityLevel.ERROR,
               "The {0} governance action service has not been passed a {1} action target",
               "The governance action service returns an INVALID completion status because a required action target is missing.",
               "This is an error in the way that the governance action service has been called since a vital piece of information is missing." +
                       "Identify the way it was called which could be a direct invocation through the initiateGovernanceAction() method," +
                       "or as part of a governance action process.  Then correct this approach so that this action target is set up.",
                       "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0034 - The {0} governance action service has created a new {1} asset called {2} ({3})
     */
    NEW_ASSET_CREATED("GOVERNANCE-ACTION-CONNECTORS-0034",
                          AuditLogRecordSeverityLevel.INFO,
                          "The {0} governance action service has created a new {1} asset called {2} ({3})",
                          "The governance action service returns an ACTIONED completion status once the new asset is catalogued.",
                          "Ensure follow-on uses of the asset are successful.",
                          "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0035 - The {0} governance action service has deleted the {1} asset called {2} ({3})
     */
    NEW_ASSET_DELETED("GOVERNANCE-ACTION-CONNECTORS-0035",
                      AuditLogRecordSeverityLevel.INFO,
                      "The {0} governance action service has deleted the {1} asset called {2} ({3})",
                      "The governance action service returns an ACTIONED completion status once the asset has been removed from the catalog.",
                      "Ensure follow-on uses of the asset GUID are successful.",
                      "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0036 - The {0} governance action service has determined that today is {1}
     */
    DAY_OF_THE_WEEK("GOVERNANCE-ACTION-CONNECTORS-0036",
                      AuditLogRecordSeverityLevel.INFO,
                      "The {0} governance action service has determined that today is {1}",
                      "The governance action service has completed successfully.",
                      "Ensure follow-on uses of the day of the week are successful.",
                      "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0037 - The governance action service {0} received an unexpected {1} exception during method {2}; the error message was: {3}
     */
    UNEXPECTED_EXCEPTION("GOVERNANCE-ACTION-CONNECTORS-0037",
                         AuditLogRecordSeverityLevel.EXCEPTION,
                         "The governance service {0} received an unexpected {1} exception during method {2}; the error message was: {3}",
                         "The service cannot process the current request.",
                         "Use the details from the error message to determine the cause of the error and retry the request once it is resolved.",
                         "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0038 - The governance action service {0} completed successfully
     */
    SERVICE_COMPLETED_SUCCESSFULLY("GOVERNANCE-ACTION-CONNECTORS-0038",
                         AuditLogRecordSeverityLevel.INFO,
                         "The governance service {0} has completed successfully",
                         "The service is shutting down.",
                         "No action is required except to validate that the shutdown is occurring at an appropriate time.",
                         "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0039 - The {0} governance action service has not been passed a {1} request parameter
     */
    MISSING_REQUEST_PARAMETER("GOVERNANCE-ACTION-CONNECTORS-0039",
                          AuditLogRecordSeverityLevel.ERROR,
                          "The {0} governance action service has not been passed a {1} request parameter",
                          "The governance action service returns an INVALID completion status with this message.",
                          "This is an error in the way that the governance action service has been called since a vital piece of information is missing." +
                                  "Identify the way it was called which could be a direct invocation through the initiateGovernanceAction() method," +
                                  "or as part of a governance action process.  Then correct this approach so that this request parameter is set up.",
                                  "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0040 - The {0} governance action service has created a new {1} digital subscription {2} for {3} {4} ({5}) requested by {6} {7} ({8})
     */
    NEW_SUBSCRIPTION_CREATED("GOVERNANCE-ACTION-CONNECTORS-0040",
                      AuditLogRecordSeverityLevel.INFO,
                      "The {0} governance action service has created a new {1} digital subscription {2} for {3} {4} ({5}) requested by {6} {7} ({8})",
                      "The governance action service returns an ACTIONED completion status with this subscription as a new action target.",
                      "Ensure follow-on uses of the subscription are successful.",
                      "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0041 - The {0} governance action service has delivered {1} record(s) of table {2} from {3} to {4}, of which {5} were new or changed
     */
    TABLE_PROVISIONED("GOVERNANCE-ACTION-CONNECTORS-0041",
                      AuditLogRecordSeverityLevel.INFO,
                      "The {0} governance action service has delivered {1} record(s) of table {2} from {3} to {4}, of which {5} were new or changed",
                      "The destination now holds exactly the table's records.  When the destination can be read back, only the records that are new or differ from the earlier delivery are written, so delivering a table that has not changed writes nothing.",
                      "No action is required.  This message records what was delivered.",
                      "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0042 - The {0} governance action service was unable to deliver table {1} from {2} to {3}: {4} exception with message {5}
     */
    TABLE_PROVISIONING_FAILED("GOVERNANCE-ACTION-CONNECTORS-0042",
                              AuditLogRecordSeverityLevel.EXCEPTION,
                              "The {0} governance action service was unable to deliver table {1} from {2} to {3}: {4} exception with message {5}",
                              "The table is left as it was.  Where the source is a collection of tables, the service carries on with the remaining tables and reports the failure in its completion status.",
                              "Use the details from the error message to determine why the table could not be delivered and correct the problem.  The next delivery will try again.",
                              "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0043 - The {0} governance action service has delivered all {1} table(s) of collection {2} to {3}
     */
    COLLECTION_PROVISIONED("GOVERNANCE-ACTION-CONNECTORS-0043",
                           AuditLogRecordSeverityLevel.INFO,
                           "The {0} governance action service has delivered all {1} table(s) of collection {2} to {3}",
                           "Every table the source collection offers has been delivered.",
                           "No action is required.  This message records that the whole collection was delivered; the tables themselves are listed in the preceding messages.",
                           "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0044 - The {0} governance action service delivered {1} of the {2} table(s) of collection {3} to {4}; the table(s) it could not deliver are: {5}
     */
    COLLECTION_PARTIALLY_PROVISIONED("GOVERNANCE-ACTION-CONNECTORS-0044",
                                     AuditLogRecordSeverityLevel.ERROR,
                                     "The {0} governance action service delivered {1} of the {2} table(s) of collection {3} to {4}; the table(s) it could not deliver are: {5}",
                                     "The tables that could be delivered have been.  The service completes with a failed status so that the shortfall is visible.",
                                     "Each table that could not be delivered has its own exception message in the audit log.  Correct the problems and the next delivery will try again.",
                                     "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0045 - The {0} governance action service has recorded the lineage of its delivery from {1} through process {2} to {3}, with {4} column mapping(s)
     */
    PROVISIONING_LINEAGE_CREATED("GOVERNANCE-ACTION-CONNECTORS-0045",
                                 AuditLogRecordSeverityLevel.INFO,
                                 "The {0} governance action service has recorded the lineage of its delivery from {1} through process {2} to {3}, with {4} column mapping(s)",
                                 "The data flows from the source through the process to the destination are in place, along with a data mapping for each delivered column that is catalogued in both the source and the destination.  Relationships left by earlier deliveries are reused rather than repeated.",
                                 "No action is required.  If column mappings were expected and there are none, check that the schemas of both data sets are catalogued.",
                                 "https://egeria-project.org/features/lineage-management/overview/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0046 - The {0} governance action service delivered the data from {1} to {2} but was unable to record its lineage: {3} exception with message {4}
     */
    PROVISIONING_LINEAGE_FAILED("GOVERNANCE-ACTION-CONNECTORS-0046",
                                AuditLogRecordSeverityLevel.EXCEPTION,
                                "The {0} governance action service delivered the data from {1} to {2} but was unable to record its lineage: {3} exception with message {4}",
                                "The delivery stands and the service completes with the status of the delivery.  The lineage for this delivery is missing or incomplete.",
                                "Use the details from the error message to determine why the lineage could not be recorded and correct the problem.  The next delivery records the lineage again.",
                                "https://egeria-project.org/features/lineage-management/overview/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0047 - The {0} governance action service has not been supplied with an owner in either its configuration properties or its request parameters
     */
    NO_OWNER("GOVERNANCE-ACTION-CONNECTORS-0047",
             AuditLogRecordSeverityLevel.ERROR,
             "The {0} governance action service has not been supplied with an owner in either its configuration properties or its request parameters",
             "The governance action service returns an INVALID completion status without setting the Ownership classification on any of its action targets.",
             "Set the owner property in the configuration properties of the governance action service's connection, or pass it as a " +
                     "request parameter, and then rerun the request.",
             "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0048 - The {0} governance action service is setting the owner of element {1} to {2} (ownerTypeName={3}, ownerPropertyName={4}, userIds={5})
     */
    SETTING_OWNER("GOVERNANCE-ACTION-CONNECTORS-0048",
                  AuditLogRecordSeverityLevel.INFO,
                  "The {0} governance action service is setting the owner of element {1} to {2} (ownerTypeName={3}, ownerPropertyName={4}, userIds={5})",
                  "The governance action service replaces any existing Ownership classification on the element with one holding these values.",
                  "Validate that this is the intended owner.",
                  "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0049 - The {0} governance action service has not been supplied with an organization or a business capability in either its configuration properties or its request parameters
     */
    NO_ORIGIN("GOVERNANCE-ACTION-CONNECTORS-0049",
              AuditLogRecordSeverityLevel.ERROR,
              "The {0} governance action service has not been supplied with an organization or a business capability in either its configuration properties or its request parameters",
              "The governance action service returns an INVALID completion status without setting the DigitalResourceOrigin classification on any of its action targets.",
              "Set the organization and/or businessCapability property in the configuration properties of the governance action service's " +
                      "connection, or pass them as request parameters, and then rerun the request.",
              "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0050 - The {0} governance action service is setting the origin of element {1} to organization {2} (organizationPropertyName={3}) and business capability {4} (businessCapabilityPropertyName={5})
     */
    SETTING_ORIGIN("GOVERNANCE-ACTION-CONNECTORS-0050",
                   AuditLogRecordSeverityLevel.INFO,
                   "The {0} governance action service is setting the origin of element {1} to organization {2} (organizationPropertyName={3}) and business capability {4} (businessCapabilityPropertyName={5})",
                   "The governance action service replaces any existing DigitalResourceOrigin classification on the element with one holding these values.",
                   "Validate that this is the intended origin.",
                   "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0051 - The {0} governance action service has not been supplied with any acceptable type names in either its configuration properties or its request parameters
     */
    NO_ACCEPTABLE_TYPE_NAMES("GOVERNANCE-ACTION-CONNECTORS-0051",
                             AuditLogRecordSeverityLevel.ERROR,
                             "The {0} governance action service has not been supplied with any acceptable type names in either its configuration properties or its request parameters",
                             "The governance action service returns an INVALID completion status without checking the type of its action targets.",
                             "Set the acceptableTypeNames property in the configuration properties of the governance action service's connection, or pass it as a " +
                                     "request parameter, and then rerun the request.",
                             "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0052 - The {0} governance action service has detected action targets that are not of an acceptable type: {1}.  The acceptable types are {2}
     */
    UNACCEPTABLE_TYPE("GOVERNANCE-ACTION-CONNECTORS-0052",
                      AuditLogRecordSeverityLevel.INFO,
                      "The {0} governance action service has detected action targets that are not of an acceptable type: {1}.  The acceptable types are {2}",
                      "The governance action service returns an ACTIONED completion status with the type-not-detected guard.",
                      "Validate that the governance action process is responding to the guard as expected.",
                      "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0053 - The {0} governance action service is checking the governance zones and anchor ownership held in the Anchors classifications of {1}
     */
    CHECKING_ANCHORS_ZONES("GOVERNANCE-ACTION-CONNECTORS-0053",
                           AuditLogRecordSeverityLevel.INFO,
                           "The {0} governance action service is checking the governance zones and anchor ownership held in the Anchors classifications of {1}",
                           "The governance action service asks the metadata access server to compare the zones and ownership held in each Anchors classification with the zones that govern its element and the ownership of its anchor, and to correct those that differ.",
                           "No action is required.  Checking the whole repository reads every anchored element, so it may take some time.",
                           "https://egeria-project.org/features/governance-zoning/overview/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0054 - The {0} governance action service has corrected the governance zones in {1} Anchors classifications
     */
    ANCHORS_ZONES_CORRECTED("GOVERNANCE-ACTION-CONNECTORS-0054",
                            AuditLogRecordSeverityLevel.INFO,
                            "The {0} governance action service has corrected the governance zones in {1} Anchors classifications",
                            "The Anchors classifications that were checked now hold the zones that govern their elements.",
                            "Run the service again until it corrects none, so that searches filtered by governance zone return every element each user may read.",
                            "https://egeria-project.org/features/governance-zoning/overview/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0055 - The {0} governance action service could not check or correct every Anchors classification of {1}: {2}
     */
    ANCHORS_ZONES_NOT_CORRECTED("GOVERNANCE-ACTION-CONNECTORS-0055",
                                AuditLogRecordSeverityLevel.ERROR,
                                "The {0} governance action service could not check or correct every Anchors classification of {1}: {2}",
                                "The service carries on with any remaining action targets, and completes with the anchors-zones-resync-failed guard.  The corrections that could be made have been saved.  Elements that were not corrected still have out-of-date zones, so a search filtered by governance zone may leave them out.",
                                "The metadata access server's audit log has an OMAG-GENERIC-HANDLERS-0001 message for each element it could not correct, with the cause.  Correct each cause, for example by connecting the cohort member that owns the classification, then run the service again.",
                                "https://egeria-project.org/features/governance-zoning/overview/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0056 - The {0} watchdog action service is waiting for {1} to dos to finish: {2}
     */
    WAITING_FOR_TO_DOS("GOVERNANCE-ACTION-CONNECTORS-0056",
                       AuditLogRecordSeverityLevel.INFO,
                       "The {0} watchdog action service is waiting for {1} to dos to finish: {2}",
                       "The watchdog action service listens for changes to these to dos.  It completes when each of them has a finished activity status or has been deleted.",
                       "No action is required.  The stewards assigned to the to dos need to complete them.",
                       "https://egeria-project.org/concepts/to-do/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0057 - The {0} watchdog action service has detected that every to do it was waiting for has been completed: {1}
     */
    TO_DOS_COMPLETED("GOVERNANCE-ACTION-CONNECTORS-0057",
                     AuditLogRecordSeverityLevel.INFO,
                     "The {0} watchdog action service has detected that every to do it was waiting for has been completed: {1}",
                     "The watchdog action service returns an ACTIONED completion status with the to-dos-completed guard.",
                     "No action is required.",
                     "https://egeria-project.org/concepts/to-do/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0058 - The {0} watchdog action service has detected that every to do it was waiting for has finished, but these were not completed: {1}
     */
    TO_DOS_NOT_COMPLETED("GOVERNANCE-ACTION-CONNECTORS-0058",
                         AuditLogRecordSeverityLevel.INFO,
                         "The {0} watchdog action service has detected that every to do it was waiting for has finished, but these were not completed: {1}",
                         "The watchdog action service returns an ACTIONED completion status with the to-dos-not-completed guard.  A to do that was abandoned, cancelled, ignored, failed, marked invalid or deleted is not completed.",
                         "Review the to dos that were not completed to understand why the stewards did not complete them, and validate that the governance action process is responding to the to-dos-not-completed guard as expected.",
                         "https://egeria-project.org/concepts/to-do/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0059 - The {0} watchdog action service has not been supplied with any to dos to wait for
     */
    NO_TO_DOS("GOVERNANCE-ACTION-CONNECTORS-0059",
              AuditLogRecordSeverityLevel.INFO,
              "The {0} watchdog action service has not been supplied with any to dos to wait for",
              "The watchdog action service returns an ACTIONED completion status with the no-to-dos guard.  The to dos are the action targets named stewardAction and any other action targets that are ToDo elements.",
              "If to dos were expected, check that the previous step in the governance action process passed them on as action targets.",
              "https://egeria-project.org/concepts/to-do/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0060 - The {0} governance action service can not look for duplicates of action target {1} because it does not have a qualified name
     */
    NO_QUALIFIED_NAME("GOVERNANCE-ACTION-CONNECTORS-0060",
                      AuditLogRecordSeverityLevel.ERROR,
                      "The {0} governance action service can not look for duplicates of action target {1} because it does not have a qualified name",
                      "The governance action service returns an INVALID completion status with the invalid-action-target-type guard without searching for duplicates.",
                      "Check that the action target passed to the governance action service is a Referenceable element with a qualified name, and then rerun the request.",
                      "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0061 - The {0} governance action service has linked element {1} to its peer duplicate {2} because they both have the qualified name {3}
     */
    PEER_DUPLICATE_LINKED("GOVERNANCE-ACTION-CONNECTORS-0061",
                          AuditLogRecordSeverityLevel.INFO,
                          "The {0} governance action service has linked element {1} to its peer duplicate {2} because they both have the qualified name {3}",
                          "The governance action service has created a PeerDuplicateLink relationship between the elements and has set the KnownDuplicate classification on both of them.",
                          "Validate that the elements describe the same thing, and remove the PeerDuplicateLink relationship if they do not.",
                          "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0062 - The {0} governance action service has output the {1} guard for action target {2} of type {3}
     */
    TYPE_CAST("GOVERNANCE-ACTION-CONNECTORS-0062",
              AuditLogRecordSeverityLevel.INFO,
              "The {0} governance action service has output the {1} guard for action target {2} of type {3}",
              "The governance action service returns an ACTIONED completion status with the type name as its guard.",
              "No action is required.  If this type of element is expected, validate that the governance action process has a next step for this guard.",
              "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0063 - The {0} governance action service has detected that action target {1} of type {2} does not match any of the candidate types {3}
     */
    TYPE_NOT_LISTED("GOVERNANCE-ACTION-CONNECTORS-0063",
                    AuditLogRecordSeverityLevel.INFO,
                    "The {0} governance action service has detected that action target {1} of type {2} does not match any of the candidate types {3}",
                    "The governance action service returns an ACTIONED completion status with the type-not-listed guard.",
                    "Validate that the governance action process is responding to the guard as expected, or add the type, or one of its super types, to the candidateTypeNames property.",
                    "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0064 - The {0} governance action service has been passed {1} action targets but can only work with one: {2}
     */
    MULTIPLE_TARGETS("GOVERNANCE-ACTION-CONNECTORS-0064",
                     AuditLogRecordSeverityLevel.ERROR,
                     "The {0} governance action service has been passed {1} action targets but can only work with one: {2}",
                     "The governance action service returns an INVALID completion status with the multiple-targets-detected guard without choosing a guard for any of the action targets.",
                     "Change the governance action process, or the call to initiate the governance action, so that the service is passed a single action target, and then rerun the request.",
                     "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0065 - The {0} governance action service has recorded decision {1} ({2}) with disposition {3}; it is about {4} element(s) and {5} element(s) were assessed in making it
     */
    DECISION_RECORDED("GOVERNANCE-ACTION-CONNECTORS-0065",
                      AuditLogRecordSeverityLevel.INFO,
                      "The {0} governance action service has recorded decision {1} ({2}) with disposition {3}; it is about {4} element(s) and {5} element(s) were assessed in making it",
                      "The governance action service returns an ACTIONED completion status with the decision-recorded guard, and passes the decision on as the decision action target.",
                      "No specific action is required.  The decision can be found from any of the elements that it is linked to.",
                      "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0066 - The {0} governance action service has cascaded zones {1} down from {2} action target(s): {3} element(s) beneath them were changed, {4} already had these zones and {5} were left alone, with everything beneath them, because they are in a protected zone: {6}
     */
    ZONES_CASCADED("GOVERNANCE-ACTION-CONNECTORS-0066",
                   AuditLogRecordSeverityLevel.INFO,
                   "The {0} governance action service has cascaded zones {1} down from {2} action target(s): {3} element(s) beneath them were changed, {4} already had these zones and {5} were left alone, with everything beneath them, because they are in a protected zone: {6}",
                   "The folders and files in each folder, and the members of each collection, that the service was given have been moved to the same zones as the action target, all the way down.  The elements in a protected zone, such as quarantine, keep their zones.",
                   "Validate that these are the intended zones.  The elements that were left alone need their own request once the reason that they are in a protected zone has been dealt with.",
                   "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0067 - The {0} governance action service has resolved {1} missing resource request(s) for action as {2} on behalf of {3}; {4} element(s) were archived
     */
    MISSING_RESOURCE_RESOLVED("GOVERNANCE-ACTION-CONNECTORS-0067",
                              AuditLogRecordSeverityLevel.INFO,
                              "The {0} governance action service has resolved {1} missing resource request(s) for action as {2} on behalf of {3}; {4} element(s) were archived",
                              "The resolution, who made it and when are recorded in each request for action.  When the resolution is confirmed, the element whose resource has gone, and the folders, files and data sets catalogued beneath it, are archived.  When it is dismissed, nothing else changes and the connector that reported the missing resource leaves the element alone.",
                              "No specific action is required.",
                              "https://egeria-project.org/concepts/governance-action-service/"),

    /**
     * GOVERNANCE-ACTION-CONNECTORS-0068 - The {0} governance action service has assessed {1} element(s): {2} can be regenerated, {3} can not, {4} are not established, {5} are not derived and {6} were left with the assessment that a steward made
     */
    REGENERABILITY_ASSESSED("GOVERNANCE-ACTION-CONNECTORS-0068",
                            AuditLogRecordSeverityLevel.INFO,
                            "The {0} governance action service has assessed {1} element(s): {2} can be regenerated, {3} can not, {4} are not established, {5} are not derived and {6} were left with the assessment that a steward made",
                            "For each element, the service looked in the lineage for the process that produces it, and counted the inputs to that process by whether their real-world resource is present, has gone, or has not been measured.  The result is recorded in the DerivedData classification of each element that a process produces.",
                            "No specific action is required.  Content that can not be regenerated needs to be retained and backed up if it is still needed.  Where the result is not established, complete the lineage, or arrange for the inputs to be monitored or surveyed, and run the service again.",
                            "https://egeria-project.org/concepts/governance-action-service/"),

    ;

    private final String                      logMessageId;
    private final AuditLogRecordSeverityLevel severity;
    private final String                      logMessage;
    private final String                      systemAction;
    private final String                      userAction;
    private final String                      url;


    /**
     * Constructor for the message definitions that have no page to link to.
     *
     * @param messageId - unique id for the message
     * @param severity - severity of the message
     * @param message - text for the message
     * @param systemAction - description of the action taken by the system when the condition happened
     * @param userAction - instructions for resolving the situation, if any
     */
    GovernanceActionConnectorsAuditCode(String                      messageId,
                                        AuditLogRecordSeverityLevel severity,
                                        String                      message,
                                        String                      systemAction,
                                        String                      userAction)
    {
        this(messageId, severity, message, systemAction, userAction, null);
    }


    /**
     * The constructor for GovernanceActionConnectorsAuditCode expects to be passed one of the enumeration rows defined in
     * GovernanceActionConnectorsAuditCode above.   For example:
     *     GovernanceActionConnectorsAuditCode   auditCode = GovernanceActionConnectorsAuditCode.SERVER_NOT_AVAILABLE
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
    GovernanceActionConnectorsAuditCode(String                      messageId,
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
        return "GovernanceActionConnectorsAuditCode{" +
                "logMessageId='" + logMessageId + '\'' +
                ", severity=" + severity +
                ", logMessage='" + logMessage + '\'' +
                ", systemAction='" + systemAction + '\'' +
                ", userAction='" + userAction + '\'' +
                ", url='" + url + '\'' +
                '}';
    }
}
