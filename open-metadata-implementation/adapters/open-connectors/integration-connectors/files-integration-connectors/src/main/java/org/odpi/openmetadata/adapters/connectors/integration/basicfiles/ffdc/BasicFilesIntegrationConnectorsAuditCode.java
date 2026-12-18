/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.basicfiles.ffdc;

import org.odpi.openmetadata.frameworks.auditlog.AuditLogRecordSeverityLevel;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageSet;


/**
 * The BasicFilesIntegrationConnectorsAuditCode is used to define the message content for the OMRS Audit Log.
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
public enum BasicFilesIntegrationConnectorsAuditCode implements AuditLogMessageSet
{
    /**
     * The {0} integration connector has been initialized with directoryToMonitor={1}, waitForDirectory={2}, toDoTemplateQualifiedName={3}, incidentReportTemplateQualifiedName={4}, fileSystemName={5}, localMountPoint={6}, canonicalMountPoint={7}
     */
    CONNECTOR_CONFIGURATION("BASIC-FILES-INTEGRATION-CONNECTORS-0001",
                            AuditLogRecordSeverityLevel.INFO,
                            "The {0} integration connector has been initialized with directoryToMonitor={1}, waitForDirectory={2}, toDoTemplateQualifiedName={3}, incidentReportTemplateQualifiedName={4}, fileSystemName={5}, localMountPoint={6}, canonicalMountPoint={7}",
                            "The connector is designed to monitor changes to the content of directories (folders).  The directoryToMonitor is an initial directory to monitor that is supplied in the connector's endpoint.  It is optional, and can be supplemented with catalog targets associated " +
                                    "with the connector.  By default, if any of the directories to monitor do not exist, the connector fails.  The waitForDirectory flag overrides this behaviour, so directories that do not exist are skipped.  " +
                                    "If the toDoTemplateQualifiedName is set, the connector will create ToDos using the named template if there are any problems in cataloguing a file.  " +
                                    "Similarly, if the incidentReportTemplateQualifiedName is set, the connector will create IncidentReports using the named template if there are any problems in cataloguing a file.",
                            "No specific action is required.  This message is to confirm the configuration for the integration connector.",
                            "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * The {0} integration connector encountered an {1} exception when opening directory {2} sourced from {3} during the {4} method.  The exception message included was {5}
     */
    BAD_CONFIGURATION("BASIC-FILES-INTEGRATION-CONNECTORS-0002",
                      AuditLogRecordSeverityLevel.ERROR,
                          "The {0} integration connector encountered an {1} exception when opening directory {2} sourced from {3} during the {4} method.  The exception message included was {5}",
                          "The exception is passed back to the integration daemon that is hosting " +
                                  "this connector to enable it to perform error handling.  More messages are likely to follow describing the " +
                                  "error handling that was performed.  These can help to determine how to recover from this error.",
                          "This message contains the exception that was the original cause of the problem. Use the information from the " +
                                  "exception stack trace to determine why the connector is not able to access the directory and resolve that issue.  " +
                                  "Use the messages that where subsequently logged during the error handling to discover how to restart the " +
                                  "connector in the integration daemon once the original cause of the error has been corrected.",
                                  "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0004 - An unexpected {0} exception was returned to the {1} integration connector by the
     * {2} method when trying to retrieve the FileFolder asset for
     * directory {3} (absolute path {4}).  The error message was {5}
     */
    UNEXPECTED_EXC_RETRIEVING_FOLDER_BY_PATH_NAME("BASIC-FILES-INTEGRATION-CONNECTORS-0004",
                                                  AuditLogRecordSeverityLevel.ERROR,
                                                  "An unexpected {0} exception was returned to the {1} integration connector by the " +
                                                          "Integration context {2} method when trying to retrieve the FileFolder asset for " +
                                                          "directory {3} (absolute path {4}).  The error message was {5}",
                                                  "The exception is returned to the integration daemon that is hosting this connector to enable it to perform error handling.",
                                                  "Use the message in the nested exception to determine the root cause of the error. Once this is " +
                                             "resolved, follow the instructions in the messages produced by the integration daemon to restart this connector.",
                                             "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0009 - The {0} integration connector has stopped its file monitoring and is shutting down
     */
    CONNECTOR_STOPPING("BASIC-FILES-INTEGRATION-CONNECTORS-0009",
                       AuditLogRecordSeverityLevel.INFO,
                                  "The {0} integration connector has stopped its file monitoring and is shutting down",
                                  "The connector is disconnecting.",
                                  "No action is required unless there are errors that follow indicating that there were problems shutting down.",
                                  "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0011 - The {0} integration connector has updated the last updated time in the DataFolder {1} to {2} because of changes to file {3}
     */
    DATA_FOLDER_UPDATED_FOR_FILE("BASIC-FILES-INTEGRATION-CONNECTORS-0011",
                                 AuditLogRecordSeverityLevel.INFO,
                        "The {0} integration connector has updated the last updated time in the DataFolder {1} to {2} because of changes to file {3}",
                        "The connector updated the DataFolder as part of its monitoring of the files in the file directory.",
                        "No action is required.  This message is to record the reason why the DataFolder was updated.",
                        "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0012 - An unexpected {0} exception was returned to the {1} integration
     * connector when it tried to update the DataFolder {2} in the metadata repositories for directory {3}.  The error message was {4}
     */
    UNEXPECTED_EXC_FOLDER_UPDATE("BASIC-FILES-INTEGRATION-CONNECTORS-0012",
                                 AuditLogRecordSeverityLevel.ERROR,
                                "An unexpected {0} exception was returned to the {1} integration connector when it tried to update the " +
                                        "DataFolder {2} in the metadata repositories for directory {3}.  The error message was {4}",
                                "The exception is logged and the integration connector continues to synchronize metadata.",
                                "Use the message in the unexpected exception to determine the root cause of the error and restart " +
                                        "the connector once it is resolved.",
                                        "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0013 - The {0} integration connector retrieved an incomplete DataFile asset: {1}
     */
    BAD_FILE_ELEMENT("BASIC-FILES-INTEGRATION-CONNECTORS-0013",
                     AuditLogRecordSeverityLevel.ERROR,
                       "The {0} integration connector retrieved an incomplete DataFile asset: {1}",
                       "The metadata element for the file that was retrieved from the open metadata repositories has missing " +
                               "information.  This is likely to be a logic error in the Open Integration Framework or Open Metadata Store.",
                       "Look for errors in the audit logs for the integration daemon where the connector is " +
                               "running and the metadata access server where the Open Metadata Store is running.  Collect these diagnostics and " +
                               "ask the Egeria community for help to determine why the DataFile element is incomplete.",
                               "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0014 - An unexpected {0} exception was returned to the {1}
     * integration connector when it tried to update the DataFile in the metadata repositories for file {2}.
     * The error message was {3}
     */
    UNEXPECTED_EXC_DATA_FILE_UPDATE("BASIC-FILES-INTEGRATION-CONNECTORS-0014",
                                    AuditLogRecordSeverityLevel.ERROR,
                                 "An unexpected {0} exception was returned to the {1} integration connector when it tried to update the " +
                                         "DataFile in the metadata repositories for file {2}.  The error message was {3}",
                                 "The exception is logged and the integration connector continues to synchronize metadata.  " +
                                         "This file is not catalogued at this time but may succeed later.",
                                 "Use the message in the unexpected exception to determine the root cause of the error and fix it.",
                                 "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0016 - The {0} integration connector created the DataFile {1} ({2}) for a new real-world file
     */
    DATA_FILE_CREATED("BASIC-FILES-INTEGRATION-CONNECTORS-0016",
                      AuditLogRecordSeverityLevel.INFO,
                     "The {0} integration connector created the DataFile {1} ({2}) for a new real-world file",
                     "The connector created the DataFile as part of its monitoring of the files in the file directory.",
                     "No action is required.  This message is to record the reason why the DataFolder was created.",
                     "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0017 - The {0} integration connector created the DataFile {1} ({2}) for a new real-world file using template {3} ({4})
     */
    DATA_FILE_CREATED_FROM_TEMPLATE("BASIC-FILES-INTEGRATION-CONNECTORS-0017",
                                    AuditLogRecordSeverityLevel.INFO,
                      "The {0} integration connector created the DataFile {1} ({2}) for a new real-world file using template {3} ({4})",
                      "The connector created the DataFile as part of its monitoring of the files in the file directory.  " +
                              "The template provides details of additional metadata that should also be attached to the new DataFile element.  " +
                              "It was specified in the templateQualifiedName configuration property of the connector.",
                      "No action is required.  This message is to record the reason why the DataFile was created with the template.",
                      "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0018 - The {0} integration connector has updated the DataFile {1} ({2}) because the real-world file changed
     */
    DATA_FILE_UPDATED("BASIC-FILES-INTEGRATION-CONNECTORS-0018",
                      AuditLogRecordSeverityLevel.INFO,
                      "The {0} integration connector has updated the DataFile {1} ({2}) because the real-world file changed",
                      "The connector updated the DataFile as part of its monitoring of the files in the file directory.",
                      "No action is required.  This message is to record the reason why the DataFile was updated.",
                      "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * The {0} integration connector has deleted the DataFile {1} ({2}) because the real-world file is no longer stored in the directory
     */
    DATA_FILE_DELETED("BASIC-FILES-INTEGRATION-CONNECTORS-0019",
                      AuditLogRecordSeverityLevel.INFO,
                      "The {0} integration connector has deleted the DataFile {1} ({2}) because the real-world file is no longer stored in the directory",
                      "The connector removed the DataFile as part of its monitoring of the files in the file directory.",
                      "No action is required.  This message is to record the reason why the DataFile was removed.",
                      "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0020 - The {0} integration connector has archived the DataFile {1} ({2}) because the real-world file is no longer stored in the directory
     */
    DATA_FILE_ARCHIVED("BASIC-FILES-INTEGRATION-CONNECTORS-0020",
                       AuditLogRecordSeverityLevel.INFO,
                      "The {0} integration connector has archived the DataFile {1} ({2}) because the real-world file is no longer stored in the directory",
                      "The connector updated the DataFile to reflect that is is now just a placeholder for an asset that no longer exists.  " +
                              "Its presence is still needed in the metadata repository for lineage reporting.",
                      "No action is required.  This message is to record the reason why the DataFile was archived.",
                      "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0021 - An unexpected {0} exception was returned to the {1} integration
     * connector by the {2} method when trying to retrieve the FileFolder asset {3}.  The error message was {4}
     */
    UNEXPECTED_EXC_RETRIEVING_FOLDER_BY_GUID("BASIC-FILES-INTEGRATION-CONNECTORS-0021",
                                                  AuditLogRecordSeverityLevel.ERROR,
                                                  "An unexpected {0} exception was returned to the {1} integration connector by the " +
                                                          "{2} method when trying to retrieve the FileFolder asset {3}.  The error message was {4}",
                                                  "The exception is returned to the integration daemon that is hosting this connector to enable it to " +
                                                          "perform error handling since this is likely to be a logic error.",
                                                  "Use the message in the nested exception to determine the root cause of the error. Report the situation to the Egeria community.",
                                                  "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0022 - An unexpected {0} exception was returned to the {1} integration
     * connector by the {2} method when trying to retrieve the catalog targets for connector {3}.  The error message was {4}
     */
    UNEXPECTED_EXC_RETRIEVING_CATALOG_TARGETS("BASIC-FILES-INTEGRATION-CONNECTORS-0022",
                                              AuditLogRecordSeverityLevel.ERROR,
                                              "An unexpected {0} exception was returned to the {1} integration connector by the " +
                                                      "{2} method when trying to retrieve the catalog targets for connector {3}.  The error message was {4}",
                                              "The exception is returned to the integration daemon that is hosting this connector to enable it to " +
                                                      "perform error handling since this is likely to be a set up error. This exception is not expected if there are no catalog targets.",
                                              "Use the message in the nested exception to determine the root cause of the error. Fix the configuration error and restart the connector.",
                                              "https://egeria-project.org/concepts/integration-connector/"),

    FILES_LOCATION_NOT_FOUND( "BASIC-FILES-INTEGRATION-CONNECTORS-0023",
                              AuditLogRecordSeverityLevel.ERROR,
                              "The directory named {0} does not exist.  Connector {1} retrieved this path name from source {2}",
                             "The connector cannot locate the directory (folder) it has been asked to work with.",
                             "Ensure that the path name of the folder matches the location of the directory that the connector is to monitor.  Correct it if necessary, otherwise, once the directory has been created, the connector will start monitoring it on the next refresh.",
                             "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0024 - The {0} connector received an unexpected {1} exception during method {2}; the error message was: {3}
     */
    UNEXPECTED_EXCEPTION("BASIC-FILES-INTEGRATION-CONNECTORS-0024",
                         AuditLogRecordSeverityLevel.EXCEPTION,
                         "The {0} connector received an unexpected {1} exception during method {2}; the error message was: {3}",
                         "The connector cannot process the current request.",
                         "Use the details from the error message to determine the cause of the error and retry the request once it is resolved.",
                         "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0025 - The {0} connector detected an unknown list name {1} nested in list {2} in secrets collection {3} ({4}); the associated security list element is: {5}
     */
    UNKNOWN_LIST_NAME("BASIC-FILES-INTEGRATION-CONNECTORS-0025",
                         AuditLogRecordSeverityLevel.SECURITY,
                         "The {0} connector detected an unknown list name {1} nested in list {2} in secrets collection {3} ({4}); the associated security list element is: {5}",
                         "The connector skips the unknown name in the list and continues processing the list.",
                         "Use the details from the error message to either remove, or define the named list.",
                         "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0026 - The {0} connector detected that catalog target {1} has a metadataSourceQualifiedName {2} that is either unknown, or not of type FileSystem.  This value should be providing details of the file system where the files are located.
     */
    BAD_METADATA_SOURCE("BASIC-FILES-INTEGRATION-CONNECTORS-0026",
                      AuditLogRecordSeverityLevel.SECURITY,
                      "The {0} connector detected that catalog target {1} has a metadataSourceQualifiedName {2} that is either unknown, or not of type FileSystem.  This value should be providing details of the file system where the files are located.",
                      "The connector skips the unknown name continues processing.",
                      "Update the catalog target properties so it is identifying a correct metadata source.",
                      "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0027 - The {0} integration connector is cataloguing {1} in governance zones {2}, which are the zones of its nearest catalogued parent folder {3} ({4})
     */
    ZONES_FROM_PARENT_FOLDER("BASIC-FILES-INTEGRATION-CONNECTORS-0027",
                             AuditLogRecordSeverityLevel.INFO,
                             "The {0} integration connector is cataloguing {1} in governance zones {2}, which are the zones of its nearest catalogued parent folder {3} ({4})",
                             "The new element is created with exactly these zones, so it is visible to the same people as the parent folder from the moment it is catalogued.  The connector's fallbackZones configuration property is not used.",
                             "No action is required.  If the new element needs different zones from its parent folder, change them once it is catalogued.",
                             "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0028 - The {0} integration connector is cataloguing {1} in governance zones {2} from its fallbackZones configuration property because it has no catalogued parent folder with zones
     */
    ZONES_FROM_FALLBACK("BASIC-FILES-INTEGRATION-CONNECTORS-0028",
                       AuditLogRecordSeverityLevel.INFO,
                       "The {0} integration connector is cataloguing {1} in governance zones {2} from its fallbackZones configuration property because it has no catalogued parent folder with zones",
                       "The new element is created with the zones from the connector's configuration.",
                       "No action is required if these are the right zones for the new element.  If it belongs with the contents of a particular folder, catalogue that folder, give it the zones that its contents need and then change the zones of this element.",
                       "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0029 - The {0} integration connector has linked {1} ({2}) to its parent folder {3} ({4}) with a {5} relationship
     */
    LINKED_TO_PARENT_FOLDER("BASIC-FILES-INTEGRATION-CONNECTORS-0029",
                            AuditLogRecordSeverityLevel.INFO,
                            "The {0} integration connector has linked {1} ({2}) to its parent folder {3} ({4}) with a {5} relationship",
                            "The new element can be found by navigating from the folder that holds it.",
                            "No action is required.  This message records the relationship that the connector created.",
                            "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0030 - The {0} integration connector created the FileFolder {1} ({2}) for a directory that holds files it is cataloguing
     */
    FOLDER_CREATED("BASIC-FILES-INTEGRATION-CONNECTORS-0030",
                   AuditLogRecordSeverityLevel.INFO,
                   "The {0} integration connector created the FileFolder {1} ({2}) for a directory that holds files it is cataloguing",
                   "The connector catalogues each directory between the directory it is monitoring and a new file, so that the file can be linked to the folder that holds it.",
                   "No action is required.  This message records why the FileFolder was created.",
                   "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0031 - The {0} integration connector has removed the FileFolder {1} ({2}) because the real-world directory no longer exists
     */
    FOLDER_REMOVED("BASIC-FILES-INTEGRATION-CONNECTORS-0031",
                   AuditLogRecordSeverityLevel.INFO,
                   "The {0} integration connector has removed the FileFolder {1} ({2}) because the real-world directory no longer exists",
                   "The connector archived or deleted the FileFolder, depending on its delete method, as part of its monitoring of the file directory.",
                   "No action is required.  This message records why the FileFolder was removed.",
                   "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0032 - The {0} integration connector has catalogued {1} as a single DataFileCollection ({2}) because it matches the compound asset rule {3}: {4}
     */
    COMPOUND_ASSET_CATALOGUED("BASIC-FILES-INTEGRATION-CONNECTORS-0032",
                              AuditLogRecordSeverityLevel.INFO,
                              "The {0} integration connector has catalogued {1} as a single DataFileCollection ({2}) because it matches the compound asset rule {3}: {4}",
                              "The connector created one DataFileCollection for the compound asset.  The files inside it are counted in its additional properties and are not catalogued individually.",
                              "No action is required.  If these files should be catalogued individually, change or remove the compound asset rule, or set the compoundAssetFolding configuration property to NONE.",
                              "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0033 - The {0} integration connector has updated the DataFileCollection {1} ({2}) because the files in the compound asset have changed
     */
    COMPOUND_ASSET_UPDATED("BASIC-FILES-INTEGRATION-CONNECTORS-0033",
                           AuditLogRecordSeverityLevel.INFO,
                           "The {0} integration connector has updated the DataFileCollection {1} ({2}) because the files in the compound asset have changed",
                           "The connector updated the counts, total size and last modification time in the additional properties of the DataFileCollection.",
                           "No action is required.  This message records that the content of the compound asset changed.",
                           "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0034 - The {0} integration connector has removed the DataFileCollection {1} ({2}) because the real-world compound asset no longer exists
     */
    COMPOUND_ASSET_REMOVED("BASIC-FILES-INTEGRATION-CONNECTORS-0034",
                           AuditLogRecordSeverityLevel.INFO,
                           "The {0} integration connector has removed the DataFileCollection {1} ({2}) because the real-world compound asset no longer exists",
                           "The connector archived or deleted the DataFileCollection, depending on its delete method, as part of its monitoring of the file directory.",
                           "No action is required.  This message records why the DataFileCollection was removed.",
                           "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0035 - The {0} integration connector is ignoring a compound asset rule from the open metadata reference data because it is not valid: {1}
     */
    INVALID_COMPOUND_ASSET_RULE("BASIC-FILES-INTEGRATION-CONNECTORS-0035",
                                AuditLogRecordSeverityLevel.ERROR,
                                "The {0} integration connector is ignoring a compound asset rule from the open metadata reference data because it is not valid: {1}",
                                "The connector continues with the other rules.  The files in a directory that this rule was intended to recognize are catalogued individually.",
                                "Correct the additional properties of the valid metadata value for the compoundAssetRule property that is named in the message.  The corrected rule is used at the next refresh.",
                                "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0036 - The {0} integration connector is unable to set up the compound asset rules for directory {1}; the {2} exception had message: {3}
     */
    COMPOUND_ASSET_RULES_NOT_SET_UP("BASIC-FILES-INTEGRATION-CONNECTORS-0036",
                                    AuditLogRecordSeverityLevel.EXCEPTION,
                                    "The {0} integration connector is unable to set up the compound asset rules for directory {1}; the {2} exception had message: {3}",
                                    "The connector does not catalogue anything in this directory until the rules can be set up, so that the files of a compound asset are not catalogued individually by mistake.",
                                    "Use the exception message to correct the compoundAssetRules configuration property, or the access to the open metadata reference data.  The connector tries again at the next refresh.",
                                    "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0037 - The {0} integration connector has set the OpenLineage identity of {1} ({2}) to namespace {3} and name {4}
     */
    OPEN_LINEAGE_IDENTITY_SET("BASIC-FILES-INTEGRATION-CONNECTORS-0037",
                              AuditLogRecordSeverityLevel.INFO,
                              "The {0} integration connector has set the OpenLineage identity of {1} ({2}) to namespace {3} and name {4}",
                              "The element was catalogued with a different resourceName or namespacePath.  The connector has updated these two properties so that lineage reported for the canonical path name in this namespace is attached to the element, whichever machine reports it.",
                              "No action is required.  If the namespace is not the one that your OpenLineage producers report, set the openLineageNamespace configuration property.",
                              "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0038 - The {0} integration connector can not find {1}, which is catalogued as {2} {3}; it has recorded a Missing Resource request for action and kept the catalog entry
     */
    MISSING_RESOURCE_RECORDED("BASIC-FILES-INTEGRATION-CONNECTORS-0038",
                              AuditLogRecordSeverityLevel.ACTION,
                              "The {0} integration connector can not find {1}, which is catalogued as {2} {3}; it has recorded a Missing Resource request for action and kept the catalog entry",
                              "One absence is not reliable evidence that a resource has gone, particularly on network storage.  The catalog entry, and for a directory everything catalogued beneath it, is left as it is.  It is archived or deleted if the resource is still missing at the next refresh, and the request for action is removed if the resource is back.",
                              "Find out whether the resource has been removed, moved or is temporarily unavailable.  To remove the catalog entry straight away, or to keep it whatever the connector finds, resolve the request for action.  Set the missingResourceConfirmation configuration property to IMMEDIATE if catalog entries are to be removed the first time that a resource is missing.",
                              "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0039 - The {0} integration connector has found {1} again; the Missing Resource request for action on {2} {3} has been removed
     */
    MISSING_RESOURCE_FOUND("BASIC-FILES-INTEGRATION-CONNECTORS-0039",
                           AuditLogRecordSeverityLevel.INFO,
                           "The {0} integration connector has found {1} again; the Missing Resource request for action on {2} {3} has been removed",
                           "The resource could not be found at an earlier refresh and is there now.  The catalog entry was never changed.",
                           "No action is required.  If this happens regularly, look at the availability of the storage that the resource is on.",
                           "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0040 - The {0} integration connector has removed the catalog entries beneath {1} {2} because directory {3} is confirmed as missing
     */
    MISSING_DIRECTORY_CONFIRMED("BASIC-FILES-INTEGRATION-CONNECTORS-0040",
                                AuditLogRecordSeverityLevel.INFO,
                                "The {0} integration connector has removed the catalog entries beneath {1} {2} because directory {3} is confirmed as missing",
                                "The directory was missing at an earlier refresh, or a steward has confirmed that it has gone, and it is still missing.  The files, compound assets and directories catalogued beneath it are archived or deleted.",
                                "No action is required.  This message is to record the reason why the catalog entries were removed.",
                                "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0041 - The {0} integration connector is ignoring a content relevance rule because it is not valid: {1}
     */
    INVALID_CONTENT_RELEVANCE_RULE("BASIC-FILES-INTEGRATION-CONNECTORS-0041",
                                   AuditLogRecordSeverityLevel.ERROR,
                                   "The {0} integration connector is ignoring a content relevance rule because it is not valid: {1}",
                                   "The connector continues with the other rules.  The files that this rule was intended to recognize are not given a ContentRelevance classification by it.",
                                   "Correct the additional properties of the valid metadata value for the contentRelevanceRule property that is named in the message, or the contentRelevanceRules configuration property.  The corrected rule is used at the next refresh.",
                                   "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0042 - The {0} integration connector is unable to set up the content relevance rules for directory {1}; the {2} exception had message: {3}
     */
    CONTENT_RELEVANCE_RULES_NOT_SET_UP("BASIC-FILES-INTEGRATION-CONNECTORS-0042",
                                       AuditLogRecordSeverityLevel.EXCEPTION,
                                       "The {0} integration connector is unable to set up the content relevance rules for directory {1}; the {2} exception had message: {3}",
                                       "The connector catalogues the files in this directory without adding ContentRelevance classifications.  A file that is catalogued without one is classified at a later refresh, once the rules can be set up.",
                                       "Use the exception message to correct the contentRelevanceRules configuration property, or the access to the open metadata reference data.  The connector tries again at the next refresh.",
                                       "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0043 - The {0} integration connector has classified {1} ({2}) with content relevance class {3}; the basis is: {4}
     */
    CONTENT_RELEVANCE_ASSIGNED("BASIC-FILES-INTEGRATION-CONNECTORS-0043",
                               AuditLogRecordSeverityLevel.INFO,
                               "The {0} integration connector has classified {1} ({2}) with content relevance class {3}; the basis is: {4}",
                               "The connector has added a ContentRelevance classification to the catalog entry for the file.  Searches and lineage graphs can leave out the files with this relevance class.",
                               "No action is required.  If the relevance class is wrong, update the classification on the catalog entry - the connector does not change a ContentRelevance classification that is already there - and correct the rule named in the basis.",
                               "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0044 - The {0} integration connector is unable to add the content relevance classification to {1} ({2}); the {3} exception had message: {4}
     */
    CONTENT_RELEVANCE_NOT_ASSIGNED("BASIC-FILES-INTEGRATION-CONNECTORS-0044",
                                   AuditLogRecordSeverityLevel.EXCEPTION,
                                   "The {0} integration connector is unable to add the content relevance classification to {1} ({2}); the {3} exception had message: {4}",
                                   "The file is catalogued without a ContentRelevance classification.  The connector tries again at the next refresh.",
                                   "Use the exception message to resolve the problem.",
                                   "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0045 - The {0} integration connector is matching the files and directories in {1} against {2} layout specifications: {3}
     */
    FOLDER_LAYOUTS_IN_USE("BASIC-FILES-INTEGRATION-CONNECTORS-0045",
                          AuditLogRecordSeverityLevel.INFO,
                          "The {0} integration connector is matching the files and directories in {1} against {2} layout specifications: {3}",
                          "The directory is governed by these layout specifications.  The connector records the path names that it finds in the DirectorySchemaType of the directory, linked to the path segment specifications that they match, and records the values of the tokens that the specifications ask for.",
                          "No action is required.  Run the folder survey to find out where the directory does not follow its layout specifications.",
                          "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0046 - The {0} integration connector is unable to use the layout specifications that govern directory {1}; the {2} exception had message: {3}
     */
    FOLDER_LAYOUTS_NOT_SET_UP("BASIC-FILES-INTEGRATION-CONNECTORS-0046",
                              AuditLogRecordSeverityLevel.EXCEPTION,
                              "The {0} integration connector is unable to use the layout specifications that govern directory {1}; the {2} exception had message: {3}",
                              "The files are catalogued, but they are not matched against the layout specifications.  The connector tries again at the next refresh.",
                              "Use the exception message to resolve the problem.  An IllegalArgumentException names a path segment specification whose name pattern is not valid.",
                              "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0047 - The {0} integration connector has recorded the path names found in directory {1} in directory schema type {2}; {3} path segments and {4} data values were added, {6} catalogued files and folders were linked to their path segment, and {5} path segments that are no longer found were removed
     */
    FOLDER_LAYOUT_RECORDED("BASIC-FILES-INTEGRATION-CONNECTORS-0047",
                           AuditLogRecordSeverityLevel.INFO,
                           "The {0} integration connector has recorded the path names found in directory {1} in directory schema type {2}; {3} path segments and {4} data values were added, {6} catalogued files and folders were linked to their path segment, and {5} path segments that are no longer found were removed",
                           "The DirectorySchemaType of the directory describes the files and directories that were found.  Each path segment is linked to the path segment specification that it matches.  A path segment with no link is a file or directory that the layout specification does not allow.  Each catalogued file and folder is linked to the path segment for its path with a LineageMapping relationship.  A path segment is removed when none of the files or directories that matched it are found.",
                           "No action is required.",
                           "https://egeria-project.org/concepts/integration-connector/"),

    /**
     * BASIC-FILES-INTEGRATION-CONNECTORS-0048 - The {0} integration connector is unable to record what it found for {1} against its layout specifications; the {2} exception had message: {3}
     */
    FOLDER_LAYOUT_NOT_RECORDED("BASIC-FILES-INTEGRATION-CONNECTORS-0048",
                               AuditLogRecordSeverityLevel.EXCEPTION,
                               "The {0} integration connector is unable to record what it found for {1} against its layout specifications; the {2} exception had message: {3}",
                               "The files are catalogued.  The path names or token values for the named file or directory are not recorded.  The connector tries again at the next refresh.",
                               "Use the exception message to resolve the problem.  The userId of the connector needs to be able to create schema elements for the directory and data values, and to link them to the layout specification.",
                               "https://egeria-project.org/concepts/integration-connector/"),
    ;

    private final String                      logMessageId;
    private final AuditLogRecordSeverityLevel severity;
    private final String                      logMessage;
    private final String                      systemAction;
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
    BasicFilesIntegrationConnectorsAuditCode(String                      messageId,
                                             AuditLogRecordSeverityLevel severity,
                                             String                      message,
                                             String                      systemAction,
                                             String                      userAction)
    {
        this(messageId, severity, message, systemAction, userAction, null);
    }


    /**
     * The constructor for BasicFilesIntegrationConnectorsAuditCode expects to be passed one of the enumeration rows defined in
     * BasicFilesIntegrationConnectorsAuditCode above.   For example:
     *     BasicFilesIntegrationConnectorsAuditCode   auditCode = BasicFilesIntegrationConnectorsAuditCode.SERVER_NOT_AVAILABLE;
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
    BasicFilesIntegrationConnectorsAuditCode(String                      messageId,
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
        return "BasicFilesIntegrationConnectorsAuditCode{" +
                "logMessageId='" + logMessageId + '\'' +
                ", severity=" + severity +
                ", logMessage='" + logMessage + '\'' +
                ", systemAction='" + systemAction + '\'' +
                ", userAction='" + userAction + '\'' +
                ", url='" + url + '\'' +
                '}';
    }
}
