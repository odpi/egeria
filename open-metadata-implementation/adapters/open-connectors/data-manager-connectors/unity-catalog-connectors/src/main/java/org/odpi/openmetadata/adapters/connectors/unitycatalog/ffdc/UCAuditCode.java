/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.unitycatalog.ffdc;

import org.odpi.openmetadata.frameworks.auditlog.AuditLogRecordSeverityLevel;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageSet;


/**
 * The UCAuditCode is used to define the message content for the OMRS Audit Log.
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
public enum UCAuditCode implements AuditLogMessageSet
{
    /**
     * UNITY-CATALOG-CONNECTOR-0001 - The Unity Catalog connector {0} received an unexpected {1} exception during method {2}; the error message was: {3}
     */
    UNEXPECTED_EXCEPTION("UNITY-CATALOG-CONNECTOR-0001",
                         AuditLogRecordSeverityLevel.EXCEPTION,
                         "The Unity Catalog connector {0} received an unexpected {1} exception during method {2}; the error message was: {3}",
                         "The connector cannot process the current request.",
                         "Use the details from the error message to determine the cause of the error and retry the request once it is resolved.",
                         "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0005 - A client-side exception was received from API call {0} to server {1} at {2}.  The error message was {3}
     */
    CLIENT_SIDE_REST_API_ERROR( "UNITY-CATALOG-CONNECTOR-0005",
                                AuditLogRecordSeverityLevel.EXCEPTION,
                                "A client-side exception was received from API call {0} to server {1} at {2}.  The error message was {3}",
                                "The server has issued a call to the open metadata access service REST API in a remote server and has received an exception from the local client libraries.",
                                "Look for errors in the local server's console to understand and correct the source of the error.",
                                "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0007 - The {0} OSS Unity Catalog Connector has been supplied with a friendship connector with GUID {1}
     */
    FRIENDSHIP_GUID("UNITY-CATALOG-CONNECTOR-0007",
                    AuditLogRecordSeverityLevel.INFO,
                    "The {0} Unity Catalog Connector has been supplied with a friendship connector with GUID {1}",
                    "The friendship connector is an integration connector that is able to synchronize the contents inside a Unity Catalog (UC) connector.  Therefore, they will cooperate to synchronize the contents of the Unity Catalog with the open metadata ecosystem.",
                    "No action is required, this message is just to acknowledge that that the two integration connectors are going to collaborate to catalog the entire contents of Unity Catalog.",
                    "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0008 - The {0} OSS Unity Inside Catalog Synchronizer Connector only works with catalog targets
     */
    IGNORING_ENDPOINT("UNITY-CATALOG-CONNECTOR-0008",
                    AuditLogRecordSeverityLevel.INFO,
                    "The {0} OSS Unity Inside Catalog Synchronizer Connector only works with catalog targets",
                    "The connector is ignoring the Unity Catalog (UC) server instance that are configured directly through its connection.",
                    "Update the integration connector's configuration to use catalog targets.",
                    "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0009 - The {0} Connector has added a catalog target relationship {1} from friendship connector {2} to Unity Catalog Server Asset {3} for Unity Catalog (UC) {4}
     */
    NEW_CATALOG_TARGET("UNITY-CATALOG-CONNECTOR-0009",
                      AuditLogRecordSeverityLevel.INFO,
                      "The {0} Connector has added a catalog target relationship {1} from friendship connector {2} to Unity Catalog Server Asset {3} for Unity Catalog (UC) {4}",
                      "The connector has requested that its friendship connector starts to catalog a new Unity Catalog (UC) catalog.",
                      "Verify that the cataloguing starts the next time that the friendship connector refreshes.",
                      "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0010 - The {0} Connector has detected a change in the identity of element {1}.  The original id was from {2} and now it is {3} in Unity Catalog (UC) {4}
     */
    IDENTITY_MISMATCH("UNITY-CATALOG-CONNECTOR-0010",
                       AuditLogRecordSeverityLevel.ACTION,
                       "The {0} Connector has detected a change in the identity of element {1}.  The original id was from {2} and now it is {3} in Unity Catalog (UC) {4}",
                       "The connector will continue to synchronize metadata with Unity Catalog (UC).  This element will not be updated in with system and will remain out of sync.",
                       "Verify that the element is being correctly synchronized.  It is possible that there are two different elements with the same name. Also investigate why this element changed in Unity Catalog when it is owned by the open metadata ecosystem.  It may be that the structure of the element was changed and the UC element was replaced to reflect the new data structure.  If this is a planned change then all is ok, if it is unexpected then take steps to repair the data source and prevent it happening again.",
                       "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0011 - The {0} Connector has detected a change in the open metadata that controls the definition of catalog {1} but cannot update the catalog in Unity Catalog (UC) at {2}
     */
    CATALOG_UPDATE("UNITY-CATALOG-CONNECTOR-0011",
                 AuditLogRecordSeverityLevel.ACTION,
                 "The {0} Connector has detected a change in the open metadata that controls the definition of catalog {1} but cannot update the catalog in Unity Catalog (UC) at {2}",
                 "The connector will continue to synchronize metadata with Unity Catalog (UC).  However, this catalog's properties will remain unchanged and out of sync with the open metadata ecosystem because Unity Catalog uses the PATCH request which is not supported by Java.",
                 "Validate that the change in the open metadata ecosystem is intended.  If it is, manually update the catalog in Unity Catalog using the CLI.  There may also need to be some data migration in the underlying data source.",
                 "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0012 - The {0} Connector has detected a change in the open metadata that controls the definition of schema {1} but cannot update the schema in Unity Catalog (UC) at {2}
     */
    SCHEMA_UPDATE("UNITY-CATALOG-CONNECTOR-0012",
                 AuditLogRecordSeverityLevel.ACTION,
                 "The {0} Connector has detected a change in the open metadata that controls the definition of schema {1} but cannot update the schema in Unity Catalog (UC) at {2}",
                 "The connector will continue to synchronize metadata with Unity Catalog (UC).  However, this schema's properties will remain unchanged and out of sync with the open metadata ecosystem because Unity Catalog uses the PATCH request which is not supported by Java.",
                 "Validate that the change in the open metadata ecosystem is intended.  If it is, manually update the schema in Unity Catalog using the CLI.  There may also need to be some data migration in the underlying data source.",
                 "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0013 - The {0} Connector has detected a change in the open metadata that controls the definition of table {1} but cannot update the table in Unity Catalog (UC) at {2}
     */
    TABLE_UPDATE("UNITY-CATALOG-CONNECTOR-0013",
                 AuditLogRecordSeverityLevel.ACTION,
                 "The {0} Connector has detected a change in the open metadata that controls the definition of table {1} but cannot update the table in Unity Catalog (UC) at {2}",
                 "The connector will continue to synchronize metadata with Unity Catalog (UC) catalog.  However, this table's properties will remain unchanged and out of sync with the open metadata ecosystem because Unity Catalog does not support an update request.",
                 "Validate that the change in the open metadata ecosystem is intended.  If it is, manually update the table in Unity Catalog using the CLI.  There may also need to be some data migration in the underlying data source.",
                 "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0014 - The {0} Connector has detected a change in the open metadata element {1} that controls the definition of volume {2} but cannot update the volume in Unity Catalog (UC) at {3}
     */
    VOLUME_UPDATE("UNITY-CATALOG-CONNECTOR-0014",
                 AuditLogRecordSeverityLevel.ACTION,
                 "The {0} Connector has detected a change in the open metadata element {1} that controls the definition of volume {2} but cannot update the volume in Unity Catalog (UC) at {3}",
                 "The connector will continue to synchronize metadata with Unity Catalog (UC) catalog.  However, this volume's properties will remain unchanged and out of sync with the open metadata ecosystem because Unity Catalog does not support a full update request.",
                 "Validate that the change in the open metadata ecosystem is intended.  If it is, manually update the volume in Unity Catalog using the CLI.  There may also need to be some data migration in the underlying data source.",
                 "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0015 - The {0} Connector has detected a change in the open metadata element {1} that controls the definition of function {2} but cannot update the function in Unity Catalog (UC) at {3}
     */
    FUNCTION_UPDATE("UNITY-CATALOG-CONNECTOR-0015",
                  AuditLogRecordSeverityLevel.ACTION,
                  "The {0} Connector has detected a change in the open metadata element {1} that controls the definition of function {2} but cannot update the function in Unity Catalog (UC) at {3}",
                  "The connector will continue to synchronize metadata with Unity Catalog (UC) catalog.  However, this function's properties will remain unchanged and out of sync with the open metadata ecosystem because Unity Catalog does not support a full update request.",
                  "Validate that the change in the open metadata ecosystem is intended.  If it is, manually update the volume in Unity Catalog using the CLI.  There may also need to be some data migration in the underlying called data sources.",
                  "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0016 - The {0} Connector has detected that the open metadata element that controls the definition of element {1} in Unity Catalog (UC) at {2} has been deleted
     */
    UC_ELEMENT_DELETE("UNITY-CATALOG-CONNECTOR-0016",
                  AuditLogRecordSeverityLevel.INFO,
                  "The {0} Connector has detected that the open metadata element that controls the definition of element {1} in Unity Catalog (UC) at {2} has been deleted",
                  "The connector will delete the element in Unity Catalog (UC) catalog.",
                  "Validate that the change in the open metadata ecosystem is intended.  If it is, no additional action is required.  If the element is still required, investigate what happened to the element in the open metadata ecosystem.   It may have moved zones or metadata collections or its security controls changed, making it invisible to the connector.  Or it may have been soft-deleted which means it can be restored.",
                  "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0019 - The {0} governance action service has created a new {1} element called {2} ({3})
     */
    NEW_ELEMENT_CREATED("UNITY-CATALOG-CONNECTOR-0019",
                         AuditLogRecordSeverityLevel.INFO,
                        "The {0} governance action service has created a new {1} element called {2} ({3})",
                        "The governance action service returns an ACTIONED completion status.",
                        "Ensure follow-on uses of the asset are successful.",
                        "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0020 - The {0} governance action service has no technology type to work with
     */
    NO_TECHNOLOGY_TYPE("UNITY-CATALOG-CONNECTOR-0020",
                       AuditLogRecordSeverityLevel.ERROR,
                       "The {0} governance action service has no technology type to work with",
                       "The governance action service returns an INVALID completion status.",
                       "This is an error in the way that the governance action service has been called." +
                               "Identify the way it was called which could be a direct invocation through the initiateGovernanceAction() method," +
                               "or as part of a governance action process.  Then correct this approach so that a technology type is set up in the request parameters.",
                               "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0021 - The {0} governance action service has been passed a technology type of {1} which is not supported
     */
    INVALID_TECHNOLOGY_TYPE("UNITY-CATALOG-CONNECTOR-0021",
                       AuditLogRecordSeverityLevel.ERROR,
                       "The {0} governance action service has been passed a technology type of {1} which is not supported",
                       "The governance action service ends with an INVALID completion status.",
                       "This is an error in the way that the governance action service has been called." +
                               "Identify the way it was called which could be a direct invocation through the initiateGovernanceAction() method," +
                               "or as part of a governance action process.  Then correct this approach so that a supported technology type is set up in the request parameters.",
                               "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0022 - The {0} governance action service has not been passed all the placeholder variables needed to create an element for technology type {1}; the missing placeholder variables are: {2}
     */
    MISSING_PLACEHOLDER_VALUES("UNITY-CATALOG-CONNECTOR-0022",
                               AuditLogRecordSeverityLevel.ERROR,
                               "The {0} governance action service has not been passed all the placeholder variables needed to create an element for technology type {1}; the missing placeholder variables are: {2}",
                               "The governance action service ends with an INVALID completion status and this message.",
                               "This is an error in the way that the governance action service has been called." +
                                    "Identify the way it was called which could be a direct invocation through the initiateGovernanceAction() method," +
                                    "or as part of a governance action process.  Then correct this approach so that the required placeholder properties are set up in the request parameters.",
                                    "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0023 - The {0} connector has detected a missing or invalid {1} property in method {2} - element is: {3}
     */
    BAD_OM_VALUE("UNITY-CATALOG-CONNECTOR-0023",
                 AuditLogRecordSeverityLevel.ERROR,
                 "The {0} connector has detected a missing or invalid {1} property in method {2} - element is: {3}",
                 "The connector throws an exception to indicate that it should not continue.",
                 "Check the templates that where used to create the element to be sure they include the correct value.  If the template is correct then check the element's history to discover which processing cleared the value, since this is where the problem was introduced.  Now decide if the test in the connector is incorrect, or the .",
                 "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0024 - The {0} connector has detected that element {1} which should be of type {2} has bean properties of {3} rather than {4} in method {5} - element is {6}
     */
    BAD_OM_PROPERTY_TYPE( "UNITY-CATALOG-CONNECTOR-0024",
                          AuditLogRecordSeverityLevel.ERROR,
                          "The {0} connector has detected that element {1} which should be of type {2} has bean properties of {3} rather than {4} in method {5} - element is {6}",
                          "The connector throws an exception to indicate that it should not continue since something has gone very wrong with the connector or Open Metadata Framework since the connector is expecting an element of a certain type, with bean properties that match that type, but the OMF has returned something different.",
                          "Check that the type of element is that which was expected.  If not, this may be a connector logic problem, or another process may have created additional metadata that has confused the connector. Compare the element retrieved through the OMF with its stored value.  If the stored value is correct, then the problem is in the OMF converters.  If the stored value is not correct then look at the element's history to understand which processing caused the problem.",
                          "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0025 - The {0} survey action service is unable to retrieve the {1} for {2} because of a {3} exception with message: {4}
     */
    SURVEY_RETRIEVAL_FAILED("UNITY-CATALOG-CONNECTOR-0025",
                            AuditLogRecordSeverityLevel.ERROR,
                            "The {0} survey action service is unable to retrieve the {1} for {2} because of a {3} exception with message: {4}",
                            "The survey continues, but its results for this element are incomplete.",
                            "Use the exception message to determine the cause of the error; it is often a missing privilege for the survey's userId in Unity Catalog, or an element that was deleted while the survey was running.  Once it is resolved, rerun the survey.",
                            "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0026 - The {0} Connector is unable to create a version of registered model {2} in Unity Catalog (UC) at {4} for open metadata element {1} because the element does not have a {3} additional property
     */
    MODEL_VERSION_NO_SOURCE("UNITY-CATALOG-CONNECTOR-0026",
                            AuditLogRecordSeverityLevel.ACTION,
                            "The {0} Connector is unable to create a version of registered model {2} in Unity Catalog (UC) at {4} for open metadata element {1} because the element does not have a {3} additional property",
                            "The connector continues to synchronize metadata with Unity Catalog (UC).  This model version stays in the open metadata ecosystem only, since Unity Catalog needs to know where the files for a new model version come from.",
                            "Add the additional property to the open metadata element, set to the location (URI) of the model's files, such as the artifact location of the run that produced it.  The model version is created in Unity Catalog at the next refresh.",
                            "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

    /**
     * UNITY-CATALOG-CONNECTOR-0027 - The {0} Connector has detected a change in the open metadata element {1} and is updating the comment of {2} in Unity Catalog (UC) at {3}
     */
    UC_ELEMENT_UPDATE("UNITY-CATALOG-CONNECTOR-0027",
                      AuditLogRecordSeverityLevel.INFO,
                      "The {0} Connector has detected a change in the open metadata element {1} and is updating the comment of {2} in Unity Catalog (UC) at {3}",
                      "The description from the open metadata element is copied to the comment of the element in Unity Catalog.  Its other properties cannot be changed once it is created.",
                      "No action is required.  This message records a change made to Unity Catalog.",
                      "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/"),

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
    UCAuditCode(String                      messageId,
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
    UCAuditCode(String                      messageId,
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
        return "UCAuditCode{" +
                "logMessageId='" + logMessageId + '\'' +
                ", severity=" + severity +
                ", logMessage='" + logMessage + '\'' +
                ", systemAction='" + systemAction + '\'' +
                ", userAction='" + userAction + '\'' +
                ", url='" + url + '\'' +
                '}';
    }
}
