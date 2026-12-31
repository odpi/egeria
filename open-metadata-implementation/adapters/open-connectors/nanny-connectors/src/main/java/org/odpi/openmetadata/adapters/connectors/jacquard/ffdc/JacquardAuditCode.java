/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.jacquard.ffdc;

import org.odpi.openmetadata.frameworks.auditlog.AuditLogRecordSeverityLevel;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageSet;


/**
 * The JacquardAuditCode is used to define the message content for the Audit Log.
 * The 5 fields in the enum are:
 * <ul>
 *     <li>Log Message Identifier - to uniquely identify the message</li>
 *     <li>Severity - is this an event, decision, action, error, or exception</li>
 *     <li>Log Message Text - includes placeholder to allow additional values to be captured</li>
 *     <li>Additional Information - further parameters and data for the audit message (optional)</li>
 *     <li>SystemAction - describes the result of the situation</li>
 *     <li>UserAction - describes how a user should correct the situation</li>
 * </ul>
 */
public enum JacquardAuditCode implements AuditLogMessageSet
{
    /**
     * JACQUARD-HARVESTER-0001 - The {0} integration connector received an unexpected exception {1} during method {2}; the error message was: {3}
     */
    UNEXPECTED_EXCEPTION("JACQUARD-HARVESTER-0001",
                         AuditLogRecordSeverityLevel.EXCEPTION,
                         "The {0} integration connector received an unexpected exception {1} during method {2}; the error message was: {3}",
                         "The connector cannot catalog one or more metadata elements in the metadata repository.",
                         "Use the details from the error message to determine the cause of the error and retry the request once it is resolved.",
                         "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0002 - Integration connector {0} cannot determine if tabular data source {1} has changed since it has no last update time column
     */
    NO_LAST_UPDATE_DATE( "JACQUARD-HARVESTER-0002",
                         AuditLogRecordSeverityLevel.ERROR,
                         "Integration connector {0} cannot determine if tabular data source {1} has changed since it has no last update time column",
                         "The integration connector skips this data source.",
                         "Update the data source to ensure it has a column called 'updateTime'.",
                         "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0003 - Integration connector {0} cannot determine if tabular data source {1} has changed since it has no createTime column
     */
    NO_CREATION_DATE( "JACQUARD-HARVESTER-0003",
                         AuditLogRecordSeverityLevel.ERROR,
                         "Integration connector {0} cannot determine if tabular data source {1} has changed since it has no createTime column",
                         "The integration connector skips this data source because of the missing create time column.",
                         "Update the data source to ensure it has a column called 'createTime'.",
                         "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0006 - The {0} integration connector has no subscription manager configured: configuration property {1} is not set, so the products' notification types will not be handed to a subscription manager and their subscribers will not be notified
     */
    NO_SUBSCRIPTION_MANAGER("JACQUARD-HARVESTER-0006",
                            AuditLogRecordSeverityLevel.INFO,
                            "The {0} integration connector has no subscription manager configured: configuration property {1} is not set, so the products'' notification types are handed to the default subscription manager, the Baudot Subscription Manager defined by the Open Metadata Digital Products content pack with unique identifier {2}",
                            "The connector builds the products and their notification types, and hands each notification type to the default subscription manager.  If that connector is not defined in open metadata, the notification types are not handed on and their subscribers are not notified.",
                            "No action is required if the default is intended.  Otherwise set the configuration property to the unique identifier of the subscription manager integration connector to use.  The Open Metadata Digital Products content pack sets it when it defines this connector; a connector defined by hand needs it added.",
                            "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0009 - The {0} integration connector has stopped its monitoring of open metadata from server {1} on platform {2} and is shutting down
     */
    CONNECTOR_STOPPING("JACQUARD-HARVESTER-0009",
                       AuditLogRecordSeverityLevel.INFO,
                       "The {0} integration connector has stopped its monitoring of open metadata from server {1} on platform {2} and is shutting down",
                       "The connector is disconnecting.",
                       "No action is required unless there are errors that follow indicating that there were problems shutting down.",
                       "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0010 - The {0} integration connector has created a new {1} supporting definition with GUID {2}
     */
    CREATED_SUPPORTING_DEFINITION("JACQUARD-HARVESTER-0010",
                                  AuditLogRecordSeverityLevel.TRACE,
                                  "The {0} integration connector has created a new {1} supporting definition called {2} with GUID {3}",
                                  "The connector is creating the metadata elements that supports the definition of the Open Metadata Digital Product Catalog.",
                                  "No action is required.  This message is used to show the progress of the setup.",
                                  "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0011 - The {0} integration connector is starting its harvesting of open metadata from server {1} on platform {2} into digital products
     */
    STARTING_CONNECTOR("JACQUARD-HARVESTER-0011",
                       AuditLogRecordSeverityLevel.INFO,
                       "The {0} integration connector is starting its harvesting of open metadata from server {1} on platform {2} into digital products",
                       "The connector is initializing the definitions for the Open Metadata Digital Product Catalog.",
                       "Monitor the set up of the catalog and the switch over to monitoring.",
                       "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0012 - The {0} integration connector has created a new digital product {1} called {2}
     */
    NEW_OPEN_METADATA_PRODUCT("JACQUARD-HARVESTER-0012",
                              AuditLogRecordSeverityLevel.INFO,
                              "The {0} integration connector has created a new digital product {1} called {2}",
                              "The connector is setting up the fixed open metadata digital products.",
                              "No action is required.  This message is for monitoring the set up of the fixed digital products.",
                              "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0027 - The {0} integration connector removed {1} duplicate catalog target relationship(s) from its own catalog targets, leaving one for each of its {2} product asset(s)
     */
    DUPLICATE_CATALOG_TARGETS_REMOVED("JACQUARD-HARVESTER-0027",
                                      AuditLogRecordSeverityLevel.INFO,
                                      "The {0} integration connector removed {1} duplicate catalog target relationship(s) from its own catalog targets, leaving one for each of its {2} product asset(s)",
                                      "Earlier versions of this connector added a product's asset as a catalog target on every refresh, so each product accumulated one relationship per run and the connector started one processor per relationship.  The duplicates are removed and a product is now added once.",
                                      "No action is required.  This message appears once for a repository built by an earlier version of the connector, and not again.",
                                      "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0025 - The {0} integration connector has updated the {1} supporting definition called {2} with GUID {3}
     */
    UPDATED_SUPPORTING_DEFINITION("JACQUARD-HARVESTER-0025",
                                  AuditLogRecordSeverityLevel.TRACE,
                                  "The {0} integration connector has updated the {1} supporting definition called {2} with GUID {3}",
                                  "The connector found a definition in the Open Metadata Digital Product Catalog that no longer described the deployment it is running in, and corrected it.",
                                  "No action is required.  This message records that the catalog has been brought back into line with the metadata access server that supplies it.",
                                  "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0026 - The {0} integration connector is unlinking {1} element {2} from {3} element {4} to remove relationship {5}
     */
    UNLINKING_ELEMENTS("JACQUARD-HARVESTER-0026",
                       AuditLogRecordSeverityLevel.TRACE,
                       "The {0} integration connector is unlinking {1} element {2} from {3} element {4} to remove relationship {5}",
                       "The connector is removing a link that no longer describes the deployment it is running in, so that the corrected link can take its place.",
                       "No action is required.  This message is for monitoring the maintenance of the Open Metadata Digital Product Catalog.",
                       "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0014 - The {0} integration connector is linking {1} element {2} to {3} element {4} using relationship {5}
     */
    LINKING_ELEMENTS("JACQUARD-HARVESTER-0014",
                     AuditLogRecordSeverityLevel.TRACE,
                     "The {0} integration connector is linking {1} element {2} to {3} element {4} using relationship {5}",
                     "The connector is linking product catalog elements together.",
                     "No action is required.  This message is for monitoring the set up of the Open Metadata Digital Product Catalog.",
                     "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0015 - The {0} integration connector has retrieved a new {1} supporting definition with GUID {2}
     */
    RETRIEVING_SUPPORTING_DEFINITION("JACQUARD-HARVESTER-0015",
                                     AuditLogRecordSeverityLevel.TRACE,
                                     "The {0} integration connector has retrieved a new {1} supporting definition called {2} with GUID {3}",
                                     "The connector is retrieving the metadata elements that supports the definition of the Open Metadata Digital Product Catalog.",
                                     "No action is required.  This message is used to show progress during the setup.",
                                     "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0016 - The {0} integration connector has retrieved an existing digital product {1} called {2}
     */
    RETRIEVING_OPEN_METADATA_PRODUCT("JACQUARD-HARVESTER-0016",
                                     AuditLogRecordSeverityLevel.INFO,
                                     "The {0} integration connector has retrieved an existing digital product {1} called {2}",
                                     "The connector is retrieving the fixed open metadata digital products.",
                                     "No action is required.  This message is for monitoring the retrieval of the fixed digital products.",
                                     "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0018 - The {0} integration connector has updated an existing digital product {1} called {2}
     */
    UPDATED_OPEN_METADATA_PRODUCT("JACQUARD-HARVESTER-0018",
                                  AuditLogRecordSeverityLevel.INFO,
                                  "The {0} integration connector has updated an existing digital product {1} called {2}",
                                  "The connector is maintaining the fixed open metadata digital products.",
                                  "No action is required.  This message is for monitoring the updates to the fixed digital products.",
                                  "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0019 - The {0} integration connector is refreshing the {1} data set for digital product {2}
     */
    REFRESH_CATALOG_TARGET("JACQUARD-HARVESTER-0019",
                                  AuditLogRecordSeverityLevel.INFO,
                                  "The {0} integration connector is refreshing the {1} data set for digital product {2}",
                                  "The connector is reviewing whether a particular digital product has changed since it was last refreshed. Details of its review are attached to the data asset for the product using the DataScope classification.",
                                  "No action is required.  This message is for monitoring the refresh progress of the digital products.",
                                  "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0020 - The {0} integration connector is maintaining the DataScope classification for the {1} data set for digital product {2}
     */
    MAINTAINED_DATA_SCOPE("JACQUARD-HARVESTER-0020",
                          AuditLogRecordSeverityLevel.INFO,
                          "The {0} integration connector is maintaining the DataScope classification for the {1} data set for digital product {2}",
                          "The connector is maintaining the change record for a particular digital product. Details of its review are attached to the data asset for the product using the DataScope classification.",
                          "No action is required.  This message is for monitoring the refresh activity of the digital products.",
                          "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0021 - The {0} integration connector is harvesting valid values
     */
    HARVESTING_VALID_VALUES("JACQUARD-HARVESTER-0021",
                          AuditLogRecordSeverityLevel.INFO,
                          "The {0} integration connector is harvesting valid metadata values - this may take some time ...",
                          "The connector is reviewing the valid metadata sets in the open metadata ecosystem to discover if any new ones have been created.  If there are, it creates a new digital product for this set.",
                          "No action is required beyond patience as this process can take 10+ minutes depending on how many valid metadata sets you have.  This message is to indicate that Jacquard has embarked on a potentially large piece of work.",
                          "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0022 - The {0} integration connector is harvesting reference data sets
     */
    HARVESTING_REFERENCE_DATA_SETS("JACQUARD-HARVESTER-0022",
                            AuditLogRecordSeverityLevel.INFO,
                            "The {0} integration connector is harvesting reference data sets - this may take some time ...",
                            "The connector is reviewing the reference data sets in the open metadata ecosystem to discover if any new ones have been created.  If there are, it creates a new digital product for this set.",
                            "No action is required beyond patience as this process can take 10+ minutes depending on how many reference data sets you have.  This message is to indicate that Jacquard has embarked on a potentially large piece of work.",
                            "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0023 - The {0} integration connector is creating connectors to existing products
     */
    HARVESTING_CATALOG_TARGETS("JACQUARD-HARVESTER-0023",
                                   AuditLogRecordSeverityLevel.INFO,
                                   "The {0} integration connector is creating connectors to access the data in existing products - this may take some time ...",
                                   "The connector is creating connectors to each of the existing digital products in the open metadata ecosystem so they can be processed.",
                                   "No action is required beyond patience as this process can take 10+ minutes depending on how many digital products you have.  This message is to indicate that Jacquard has embarked on a potentially large piece of work.",
                                   "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0024 - The {0} integration connector has linked its solution component {1} ({2}) to the equivalent solution component {3} as a validated duplicate
     */
    LINKING_DUPLICATE_SOLUTION_COMPONENTS("JACQUARD-HARVESTER-0024",
                                          AuditLogRecordSeverityLevel.INFO,
                                          "The {0} integration connector has linked its solution component {1} ({2}) to the equivalent solution component {3} as a validated duplicate",
                                          "The connector has found another solution component with the same display name as one of its own solution components.  The two components are linked with a validated PeerDuplicateLink relationship and both are classified as KnownDuplicate so that the retrieval processing combines them.",
                                          "No action is required.  This message is for monitoring the alignment of the Open Metadata Digital Product Catalog's solution blueprint with the solution components supplied by the content packs.",
                                          "https://egeria-project.org/features/duplicate-management/overview/"),

    /**
     * JACQUARD-HARVESTER-0029 - The {0} integration connector found more than one element with the qualified name of {1} while cataloguing {2}; the copies have been linked as peer duplicates for the duplicate manager and {2} is skipped until they are resolved
     */
    DUPLICATE_ELEMENT_DETECTED("JACQUARD-HARVESTER-0029",
                               AuditLogRecordSeverityLevel.ERROR,
                               "The {0} integration connector found more than one element with the qualified name of {1} while cataloguing {2}; the copies have been linked as peer duplicates for the duplicate manager and {2} is skipped until they are resolved",
                               "Two writers created the same element at the same time - uniqueness of a qualified name cannot be guaranteed in a federated environment.  The metadata server has linked the copies with PeerDuplicateLink relationships in DISCOVERED status.  The connector leaves them to the Mendel Automated Duplicate Manager, which confirms close matches, refers the rest to a steward and consolidates them, and carries on with the rest of the catalogue.",
                               "No action is required if the duplicate manager is deployed; the product is catalogued again once the copies have been combined.  If it is not deployed, a steward should review the peer duplicate links and remove or consolidate the copies.",
                               "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0028 - The {0} integration connector cannot read {1} as a date at record {2}, column {3} of the {4} data set for digital product {5}; values that are not dates are ignored when working out when the data set was created and last updated
     */
    UNREADABLE_DATE_VALUE("JACQUARD-HARVESTER-0028",
                          AuditLogRecordSeverityLevel.ERROR,
                          "The {0} integration connector cannot read {1} as a date at record {2}, column {3} of the {4} data set for digital product {5}; values that are not dates are ignored when working out when the data set was created and last updated",
                          "The connector expects a date column to hold an ISO-8601 instant, or a count of milliseconds since the epoch.  It skips the value and carries on with the rest of the data set, so the product's DataScope classification may be maintained from fewer records than it has.",
                          "Check how the product's data set connector writes its date columns and correct it to write ISO-8601 instants.",
                          "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0031 - The {0} integration connector has found product {1} under its earlier qualified name of {2} and is renaming it to {3}
     */
    PRODUCT_RENAMED("JACQUARD-HARVESTER-0031",
                    AuditLogRecordSeverityLevel.INFO,
                    "The {0} integration connector has found product {1} under its earlier qualified name of {2} and is renaming it to {3}",
                    "The product's display name has changed in its definition, which changes its qualified name.  The existing product is updated in place, so it keeps its subscription processes, notification types and subscribers, rather than a second product being created beside it.",
                    "No action is required.  This message appears once for each product whose display name has been corrected.",
                    "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0032 - The {0} integration connector has removed digital product {1} called {2} from product catalog folder {3} because its definition no longer places it there
     */
    PRODUCT_REMOVED_FROM_FOLDER("JACQUARD-HARVESTER-0032",
                                AuditLogRecordSeverityLevel.INFO,
                                "The {0} integration connector has removed digital product {1} called {2} from product catalog folder {3} because its definition no longer places it there",
                                "The product's definition has moved it to a different folder, or into a product family.  The product itself is unchanged, so it keeps its subscription processes, notification types and subscribers; only its link to the folder it used to be in has been removed.",
                                "No action is required.  This message appears once for each folder a product has been moved out of.",
                                "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0030 - The {0} integration connector has changed the type of the asset {1} for digital product {2} from {3} to {4}
     */
    PRODUCT_ASSET_RETYPED("JACQUARD-HARVESTER-0030",
                          AuditLogRecordSeverityLevel.INFO,
                          "The {0} integration connector has changed the type of the asset {1} for digital product {2} from {3} to {4}",
                          "The product's definition now asks for a different type of asset from the one an earlier version of the connector created.  The asset is found by its qualified name, so without this correction it would keep its old type for ever.  The asset keeps its unique identifier, relationships and classifications.",
                          "No action is required.  This message appears once for each asset created by an earlier version of the connector.",
                          "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

    /**
     * JACQUARD-HARVESTER-0033 - The {0} integration connector is not creating a digital product for reference data set {1} because the reference data set has no identifier
     */
    REFERENCE_DATA_SET_WITHOUT_IDENTIFIER("JACQUARD-HARVESTER-0033",
                                          AuditLogRecordSeverityLevel.INFO,
                                          "The {0} integration connector is not creating a digital product for reference data set {1} because the reference data set has no identifier",
                                          "The product for a reference data set is named after the reference data set's identifier, which also gives the product its unique name and its table name.  Without one, every such reference data set would share a single product, each overwriting the others.  The reference data set is skipped; the other reference data sets are still harvested.",
                                          "Add a value to the identifier property of the reference data set.  Its product is created on the connector's next refresh.",
                                          "https://egeria-project.org/patterns/harvest-and-publish/overview/"),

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
    JacquardAuditCode(String                      messageId,
                      AuditLogRecordSeverityLevel severity,
                      String                      message,
                      String                      systemAction,
                      String                      userAction)
    {
        this(messageId, severity, message, systemAction, userAction, null);
    }


    /**
     * The constructor for DistributeKafkaAuditCode expects to be passed one of the enumeration rows defined in
     * DistributeKafkaAuditCode above.   For example:
     * <br>
     *     DistributeKafkaAuditCode   auditCode = DistributeKafkaAuditCode.SERVER_NOT_AVAILABLE;
     * <br>
     * This will expand out to the 4 parameters shown below.
     *
     * @param messageId - unique id for the message
     * @param severity - severity of the message
     * @param message - text for the message
     * @param systemAction - description of the action taken by the system when the condition happened
     * @param userAction - instructions for resolving the situation, if any
     * @param url link to a page that describes the component or concept behind
     *            this message - null if there is no suitable page
     */
    JacquardAuditCode(String                      messageId,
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
        return "JacquardAuditCode{" +
                "logMessageId='" + logMessageId + '\'' +
                ", severity=" + severity +
                ", logMessage='" + logMessage + '\'' +
                ", systemAction='" + systemAction + '\'' +
                ", userAction='" + userAction + '\'' +
                ", url='" + url + '\'' +
                '}';
    }
}
