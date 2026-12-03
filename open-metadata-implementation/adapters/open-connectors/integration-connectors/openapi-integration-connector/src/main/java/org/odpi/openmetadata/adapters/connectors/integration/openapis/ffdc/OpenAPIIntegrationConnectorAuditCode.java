/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.openapis.ffdc;

import org.odpi.openmetadata.frameworks.auditlog.AuditLogRecordSeverityLevel;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageSet;


/**
 * The OpenAPIIntegrationConnectorAuditCode is used to define the message content for the OMRS Audit Log.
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
public enum OpenAPIIntegrationConnectorAuditCode implements AuditLogMessageSet
{
    CONNECTOR_CONFIGURATION_WITH_ENDPOINT("OPEN-API-INTEGRATION-CONNECTOR-0001",
                                          AuditLogRecordSeverityLevel.INFO,
                                          "The {0} integration connector has been initialized to monitor URL {1} with templateQualifiedName={2} and openAPISpecPath={3}",
                                          "The connector is designed to monitor changes to the Open API Specification located at the URL.  " +
                                                  "If the templateQualifiedName is set, it identifies a template entity to use when cataloging APIs.",
                                          "No specific action is required.  This message is to confirm the configuration for the integration connector.",
                                          "https://egeria-project.org/concepts/integration-connector/"),

    CONNECTOR_CONFIGURATION_NO_ENDPOINT("OPEN-API-INTEGRATION-CONNECTOR-0002",
                                          AuditLogRecordSeverityLevel.INFO,
                                          "The {0} integration connector has been initialized to monitor all Http(s) Endpoints with templateQualifiedName={1} and openAPISpecPath={2}",
                                          "The connector is designed to monitor changes to the Open API Specification located at specific URLs.  " +
                                                  "These URLs will be retrieved by querying Endpoints with a protocol of 'Http(s)' from the open metadata repositories." +
                                                  "If the templateQualifiedName is set, it identifies a template entity to use when cataloging APIs",
                                          "No specific action is required.  This message is to confirm that the missing endpoint in the configuration is correct for the integration connector.",
                                          "https://egeria-project.org/concepts/integration-connector/"),

    CONNECTOR_REFRESH_WITH_ENDPOINT("OPEN-API-INTEGRATION-CONNECTOR-0003",
                                          AuditLogRecordSeverityLevel.INFO,
                                          "The {0} integration connector has been refreshed to monitor URL {1}",
                                          "The connector will retrieve the API Specification for the URL",
                                          "Look to see if the spec is retrieved.",
                                          "https://egeria-project.org/concepts/integration-connector/"),

    CONNECTOR_REFRESH_ALL_ENDPOINTS("OPEN-API-INTEGRATION-CONNECTOR-0004",
                                        AuditLogRecordSeverityLevel.INFO,
                                        "The {0} integration connector has been refreshed to monitor all Http(s) Endpoints.  Currently {1} are known.",
                                        "The connector will attempt to retrieve the specifications for each of the endpoints.",
                                        "Look to see if the right specs are retrieved.",
                                        "https://egeria-project.org/concepts/integration-connector/"),

    NEW_ENDPOINT("OPEN-API-INTEGRATION-CONNECTOR-0005",
                                    AuditLogRecordSeverityLevel.INFO,
                                    "The {0} integration connector has retrieved a new endpoint {1} at URL {2}.",
                                    "The connector will attempt to retrieve the specification for this endpoint if supported.",
                                    "Look to see if an Open API Specification is retrieved where it is expected.",
                                    "https://egeria-project.org/concepts/integration-connector/"),

    RETRIEVED_OPEN_API_SPEC("OPEN-API-INTEGRATION-CONNECTOR-0006",
                          AuditLogRecordSeverityLevel.INFO,
                          "The {0} integration connector retrieved the Open API Specification from URL {1}.  The API retrieved was {2}",
                          "The exception is passed back to the integration daemon that is hosting " +
                                  "this connector to enable it to perform error handling.  More messages are likely to follow describing the " +
                                  "error handling that was performed.  These can help to determine how to recover from this error",
                          "This message contains the exception that was the original cause of the problem. Use the information from the " +
                                  "exception stack trace to determine why the connector is not able to access the directory and resolve that issue.  " +
                                  "Use the messages that where subsequently logged during the error handling to discover how to restart the " +
                                  "connector in the integration daemon once the original cause of the error has been corrected.",
                                  "https://egeria-project.org/concepts/integration-connector/"),

    CATALOGUED_OPEN_API_SPEC("OPEN-API-INTEGRATION-CONNECTOR-0007",
                            AuditLogRecordSeverityLevel.INFO,
                            "The {0} integration connector retrieved the Open API Specification from URL {1} ({2} ({3})) and catalogued {4} APIs with a total of {5} operations.",
                            "The connector extracted the content of the Open API, retrieved/created the endpoint for it and created a DeployedAPI asset for each 'tag' linked to an APIOperation for each 'path/operation' pair",
                            "Validate that the connector is extracting all the required information for your use case.",
                            "https://egeria-project.org/concepts/integration-connector/"),

    UNABLE_TO_RETRIEVE_OPEN_API_SPEC("OPEN-API-INTEGRATION-CONNECTOR-0008",
                            AuditLogRecordSeverityLevel.EXCEPTION,
                            "An unexpected {0} exception was returned to the {1} integration connector {2} " +
                                    "method when trying to retrieve the Open API Spec for URL {3}.  The error message was {4}",
                                     "The exception is returned to the integration daemon that is hosting this connector to enable it to perform error handling.",
                                     "Use the message in the nested exception to determine the root cause of the error. Once this is " +
                                             "resolved, follow the instructions in the messages produced by the integration daemon to restart this connector.",
                                             "https://egeria-project.org/concepts/integration-connector/"),

    CONNECTOR_STOPPING("OPEN-API-INTEGRATION-CONNECTOR-0009",
                                  AuditLogRecordSeverityLevel.INFO,
                                  "The {0} integration connector has stopped its monitoring and is shutting down",
                                  "The connector is disconnecting.",
                                  "No action is required unless there are errors that follow indicating that there were problems shutting down.",
                                  "https://egeria-project.org/concepts/integration-connector/"),

    NEW_DEPLOYED_API("OPEN-API-INTEGRATION-CONNECTOR-0010",
                                  AuditLogRecordSeverityLevel.INFO,
                                  "The {0} integration connector created a new DeployedAPI asset {1} ({2}) for the Open API Specification retrieved from URL {3}",
                                  "The connector has catalogued a new DeployedAPI asset to represent the API described by this specification.",
                                  "No specific action is required.  This message confirms that a new API has been catalogued.",
                                  "https://egeria-project.org/concepts/integration-connector/"),

    NEW_API_OPERATION("OPEN-API-INTEGRATION-CONNECTOR-0011",
                                  AuditLogRecordSeverityLevel.INFO,
                                  "The {0} integration connector created a new APIOperation {1} ({2}) for path {3} and command {4} under DeployedAPI {5}",
                                  "The connector has catalogued a new APIOperation schema type to represent this path/command combination from the Open API Specification.",
                                  "No specific action is required.  This message confirms that a new API operation has been catalogued.",
                                  "https://egeria-project.org/concepts/integration-connector/"),

    NO_OPEN_API_SPEC("OPEN-API-INTEGRATION-CONNECTOR-0012",
                     AuditLogRecordSeverityLevel.INFO,
                     "The {0} integration connector found no Open API Specification at {1}; the server at URL {2} replied that there is nothing at that address (HTTP status 404)",
                     "The connector has nothing to catalogue for this endpoint.  An endpoint that the connector discovered in open metadata is asked again " +
                             "after an hour, and then at lengthening intervals up to once a day, without repeating this message; it is asked at the next refresh if its Endpoint element is updated.  " +
                             "An endpoint that the connector was configured with is asked at every refresh.",
                     "No action is required if this service does not publish an Open API Specification.  If it publishes one at a different address, " +
                             "add the openAPISpecPath additional property to its Endpoint element (or, to change the path for every endpoint, the openAPISpecPath configuration property to the connector), " +
                             "set to the path that follows the endpoint's network address.",
                     "https://egeria-project.org/concepts/integration-connector/"),

    ENDPOINT_NOT_MONITORED("OPEN-API-INTEGRATION-CONNECTOR-0013",
                           AuditLogRecordSeverityLevel.INFO,
                           "The {0} integration connector is not monitoring endpoint {1} at URL {2} because the deployed implementation type of its server is {3}; the connector is configured with includeDeployedImplementationTypes={4} and excludeDeployedImplementationTypes={5}",
                           "The connector does not ask this endpoint for an Open API Specification, unless another endpoint with the same URL belongs to a server that is monitored.  This message is logged once for the URL.",
                           "No action is required if this is intended.  To have this endpoint monitored, change the includeDeployedImplementationTypes or excludeDeployedImplementationTypes configuration property of the connector and restart it, " +
                                   "or link the endpoint to a server with a different deployed implementation type.",
                           "https://egeria-project.org/concepts/integration-connector/"),

    ENDPOINT_LINKED_TO_SERVER("OPEN-API-INTEGRATION-CONNECTOR-0014",
                              AuditLogRecordSeverityLevel.INFO,
                              "The {0} integration connector has attached its endpoint {1} for URL {2} to server {3}",
                              "Another endpoint with the same URL is attached to this server, so the connector has attached the endpoint it uses for the API to the same server.  " +
                                      "The API can now be traced to the server that provides it.",
                              "No action is required.",
                              "https://egeria-project.org/concepts/integration-connector/"),

    BAD_ENDPOINT("OPEN-API-INTEGRATION-CONNECTOR-0016",
                 AuditLogRecordSeverityLevel.ERROR,
                 "The {0} integration connector retrieved an invalid {1} element in method {2}.  Element guid is: {3}",
                 "The metadata element is ignored.",
                 "Investigate why this element is incomplete.",
                 "https://egeria-project.org/concepts/integration-connector/"),

    UNEXPECTED_EXCEPTION( "OPEN-API-INTEGRATION-CONNECTOR-0029",
                          AuditLogRecordSeverityLevel.EXCEPTION,
                          "The {0} integration connector received an unexpected exception {1} in method {2}; the error message was: {3}",
                         "The connector cannot catalog one or more APIs.",
                         "Use the details from the error message to determine the cause of the error and retry the request once it is resolved.",
                         "https://egeria-project.org/concepts/integration-connector/"),

    CLIENT_SIDE_REST_API_ERROR( "OPEN-API-INTEGRATION-CONNECTOR-0030",
                                AuditLogRecordSeverityLevel.EXCEPTION,
                                "A client-side exception was received from API call {0} to OMAG Server {1} at {2}.  The error message was {3}",
                                "The server has issued a call to the open metadata access service REST API in a remote server and has received an exception from the local client libraries.",
                                "Look for errors in the local server's console to understand and correct the source of the error.",
                                "https://egeria-project.org/concepts/integration-connector/")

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
     * @param messageId - unique identifier for the message
     * @param severity - severity of the message
     * @param message - text for the message
     * @param systemAction - description of the action taken by the system when the condition happened
     * @param userAction - instructions for resolving the situation, if any
     */
    OpenAPIIntegrationConnectorAuditCode(String                      messageId,
                                         AuditLogRecordSeverityLevel severity,
                                         String                      message,
                                         String                      systemAction,
                                         String                      userAction)
    {
        this(messageId, severity, message, systemAction, userAction, null);
    }


    /**
     * The constructor for OpenAPIIntegrationConnectorAuditCode expects to be passed one of the enumeration rows defined in
     * OpenAPIIntegrationConnectorAuditCode above.   For example:
     *     OpenAPIIntegrationConnectorAuditCode   auditCode = OpenAPIIntegrationConnectorAuditCode.SERVER_NOT_AVAILABLE;
     * This will expand out to the 5 parameters shown below.
     *
     * @param messageId - unique identifier for the message
     * @param severity - severity of the message
     * @param message - text for the message
     * @param systemAction - description of the action taken by the system when the condition happened
     * @param userAction - instructions for resolving the situation, if any
     * @param url link to a page that describes the component or concept behind
     *            this message - null if there is no suitable page
     */
    OpenAPIIntegrationConnectorAuditCode(String                      messageId,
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
        return "OpenAPIIntegrationConnectorAuditCode{" +
                "logMessageId='" + logMessageId + '\'' +
                ", severity=" + severity +
                ", logMessage='" + logMessage + '\'' +
                ", systemAction='" + systemAction + '\'' +
                ", userAction='" + userAction + '\'' +
                ", url='" + url + '\'' +
                '}';
    }
}
