/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.eventbus.topic.kafka;

import org.odpi.openmetadata.frameworks.auditlog.AuditLogRecordSeverityLevel;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageSet;


/**
 * The KafkaOpenMetadataTopicConnectorAuditCode is used to define the message content for the Audit Log.
 * The 5 fields in the enum are:
 * <ul>
 *     <li>Log Message Identifier - to uniquely identify the message</li>
 *     <li>Severity - is this an event, decision, action, error or exception</li>
 *     <li>Log Message Text - includes placeholder to allow additional values to be captured</li>
 *     <li>SystemAction - describes the result of the situation</li>
 *     <li>UserAction - describes how a user should correct the situation</li>
 * </ul>
 */
public enum KafkaOpenMetadataTopicConnectorAuditCode implements AuditLogMessageSet
{
    SERVICE_INITIALIZING("OCF-KAFKA-TOPIC-CONNECTOR-0001",
                         AuditLogRecordSeverityLevel.STARTUP,
                         "Connecting to Apache Kafka Topic {0} with a server identifier of {1} and bootstrap server location of {2}",
                         "The local server has started up the Apache Kafka connector.",
                         "No action is required.  This is part of the normal operation of the server.",
                         "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    SERVICE_PRODUCER_PROPERTIES("OCF-KAFKA-TOPIC-CONNECTOR-0002",
                                AuditLogRecordSeverityLevel.STARTUP,
                                "{0} properties passed to the Apache Kafka Producer for topic {1}",
                                "The server is configuring its Apache Kafka producer using the properties associated with this log record.",
                                "No action is required, but these properties are useful when diagnosing problems sending events to this topic.",
                                "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    SERVICE_CONSUMER_PROPERTIES("OCF-KAFKA-TOPIC-CONNECTOR-0003",
                                AuditLogRecordSeverityLevel.STARTUP,
                                "{0} properties passed to the Apache Kafka Consumer for topic {1}",
                                "The server is registering to receive events from Apache Kafka using the properties associated with this log record.",
                                "No action is required, but these properties are useful when diagnosing problems receiving events from this topic.",
                                "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    SERVICE_SHUTDOWN("OCF-KAFKA-TOPIC-CONNECTOR-0004",
                     AuditLogRecordSeverityLevel.SHUTDOWN,
                     "The Apache Kafka connector for topic {0} is shutting down",
                     "The local server has requested shut down of the Apache Kafka connector.",
                     "No action is required.  This is part of the normal shut down of the server.",
                     "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    NULL_ADDITIONAL_PROPERTIES("OCF-KAFKA-TOPIC-CONNECTOR-0005",
                               AuditLogRecordSeverityLevel.ERROR,
                               "The Apache Kafka connector for topic {0} has been set up with no additional properties",
                               "Without these properties, the server is not able to send and receive events on the topic.",
                               "This problem must be fixed before the server can exchange metadata.  The properties are supplied on the event bus admin command.",
                               "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    UNABLE_TO_PARSE_CONFIG_PROPERTIES("OCF-KAFKA-TOPIC-CONNECTOR-0006",
                                      AuditLogRecordSeverityLevel.ERROR,
                                      "The Apache Kafka connector for topic {0} has been set up with configuration properties that produced the {1} exception when read.  This is the error message: {2}",
                                      "An exception occurred reading the configuration properties.  This means that the server is not able to send and receive events on the topic.",
                                      "Use the exception message to correct the configuration properties supplied on the event bus admin command.  This problem must be fixed before the server can exchange metadata.",
                                      "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    NO_TOPIC_NAME("OCF-KAFKA-TOPIC-CONNECTOR-0007",
                  AuditLogRecordSeverityLevel.ERROR,
                  "The Apache Kafka connector has been set up with no topic name",
                  "Without the name of the topic, the server is not able to send and receive events.",
                  "This problem must be fixed before the server can exchange metadata.  The topic name is supplied in the endpoint object of the connector's connection.",
                  "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    EXCEPTION_RECEIVING_EVENT("OCF-KAFKA-TOPIC-CONNECTOR-0008",
                              AuditLogRecordSeverityLevel.ERROR,
                              "The connector listening on topic {0} received an unexpected exception {1} from Apache Kafka.  The message in the exception was {2}",
                              "A call to receive events from Apache Kafka failed with an exception.",
                              "Use the exception message, along with the Apache Kafka logs, to determine why the topic could not be read.",
                              "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    EXCEPTION_DISTRIBUTING_EVENT("OCF-KAFKA-TOPIC-CONNECTOR-0009",
                                 AuditLogRecordSeverityLevel.ERROR,
                                 "The Apache Kafka connector listening on topic {0} received an unexpected exception {1} distributing an event to components within the server.  The event was {2} and the message in the exception was {3}",
                                 "An incoming event could not be processed by one or more components in the server.",
                                 "Use the information in the event and the exception message, along with other messages to determine the source of the error.",
                                 "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    KAFKA_PRODUCER_START("OCF-KAFKA-TOPIC-CONNECTOR-0010",
                         AuditLogRecordSeverityLevel.STARTUP,
                         "The Apache Kafka producer for topic {0} is starting up with {1} buffered messages",
                         "The local server has started the Apache Kafka connector.",
                         "No action is required, but a non-zero count of buffered messages shows events that were still waiting to be sent when the connector last stopped.",
                         "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    KAFKA_PRODUCER_SHUTDOWN("OCF-KAFKA-TOPIC-CONNECTOR-0011",
                            AuditLogRecordSeverityLevel.SHUTDOWN,
                            "The Apache Kafka producer for topic {0} is shutting down after sending {2} messages and with {1} unsent messages",
                            "The Apache Kafka connector is closing its producer.  The counts of sent and unsent messages are in this message.",
                            "No action is required if the count of unsent messages is zero.  If it is not, check this audit log for send failures on this topic.",
                            "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    EVENT_SEND_IN_ERROR_LOOP("OCF-KAFKA-TOPIC-CONNECTOR-0012",
                             AuditLogRecordSeverityLevel.ERROR,
                             "Unable to send event on topic {0}.  {1} events successfully sent; {2} events buffered. Error {3} returned with message {4}",
                             "There is a reoccurring error being returned by the Apache Kafka event bus.  Outbound events are being buffered, up to the limit set by the egeria.max.buffered.events producer property.",
                             "Review the operational status of Apache Kafka to ensure it is running and the topic is defined.  " +
                                     "If no events have been send, then it may be a configuration error, either in this " +
                                     "server or in the event bus itself. Once the error is corrected, " +
                                     "the server will send the buffered events.  ",
                                     "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    MISSING_PROPERTY( "OCF-KAFKA-TOPIC-CONNECTOR-0013",
                      AuditLogRecordSeverityLevel.ERROR,
                      "Property {0} is missing from the Kafka Event Bus configuration",
                      "The system cannot connect to the event bus.",
                      "Add the missing property to the event bus properties in the server configuration.",
                      "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    SERVICE_FAILED_INITIALIZING( "OCF-KAFKA-TOPIC-CONNECTOR-0014",
                                 AuditLogRecordSeverityLevel.ERROR,
                                 "Connecting to bootstrap Apache Kafka Broker {0}",
                                 "The local server has failed to started up the Apache Kafka connector, Kafka Broker is unavailable",
                                 "Ensure Kafka is running and restart the local Egeria Server",
                                 "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    KAFKA_CONNECTION_RETRY( "OCF-KAFKA-TOPIC-CONNECTOR-0015",
                            AuditLogRecordSeverityLevel.STARTUP,
                            "The local server is attempting to connect to Kafka brokers at {0} [ attempt {1} of {2} ]",
                            "The system retries the connection after a short wait.",
                            "Ensure the Kafka Cluster has started",
                            "https://egeria-project.org/concepts/open-metadata-topic-connector/"),
    UNEXPECTED_SHUTDOWN_EXCEPTION( "OCF-KAFKA-TOPIC-CONNECTOR-0016",
                                   AuditLogRecordSeverityLevel.SHUTDOWN,
                                   "An unexpected error {0} was encountered while closing the kafka topic connector for {1}: action {2} and error message {3}",
                                   "The connector continues to shutdown.  Some resources may not be released properly.",
                                   "Check the OMAG Server's audit log and Kafka error logs for related messages that may indicate " +
                                           "if there are any unreleased resources.",
                                           "https://egeria-project.org/concepts/open-metadata-topic-connector/"),
    EXCEPTION_COMMITTING_OFFSETS("OCF-KAFKA-TOPIC-CONNECTOR-0017",
                                 AuditLogRecordSeverityLevel.EXCEPTION,
                                 "An unexpected error {0} was encountered while committing consumed event offsets to topic {1}: error message is {2}",
                                 "Depending on the nature of the error, events may no longer be exchanged with the topic.",
                                 "Check the OMAG Server's audit log and Kafka error logs for related messages that " +
                                         "indicate the cause of this error.  Work to clear the underlying error.  " +
                                         "Once fixed, it may be necessary to restart the server to cause a reconnect to Kafka.",
                                         "https://egeria-project.org/concepts/open-metadata-topic-connector/"),
    FAILED_TO_COMMIT_CONSUMED_EVENTS("OCF-KAFKA-TOPIC-CONNECTOR-0018",
                                     AuditLogRecordSeverityLevel.INFO,
                                     "The Egeria client was rebalanced by Kafka and failed to commit already consumed events",
                                     "If this was experienced in a production environment check the kafka heartbeat and batch processing settings.",
                                     "Some events may be delivered to the server more than once.  If this happens regularly, review the Kafka heartbeat and batch processing settings so that this consumer is not rebalanced part way through a batch.",
                                     "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    ERROR_CONNECTING_KAFKA_PRODUCER("OCF-KAFKA-TOPIC-CONNECTOR-0019",
                                    AuditLogRecordSeverityLevel.EXCEPTION,
                                    "Egeria encountered an exception when attempting to connect the message producer to the kafka topic {0}",
                                    "Resolve the kafka service is available and that the kafka producer connection properties are correct",
                                    "Check the  Kafka error logs for related messages that could " +
                                            "indicate the cause of this error.  Work to clear the underlying error.  " +
                                            "Once fixed, it may be necessary to restart the server to cause a reconnect to Kafka.",
                                            "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    EVENT_BUFFER_FULL("OCF-KAFKA-TOPIC-CONNECTOR-0020",
                      AuditLogRecordSeverityLevel.ERROR,
                      "The send buffer for topic {0} is full with {1} events; {2} events have been discarded so far and {3} events have been sent",
                      "Events are being produced faster than Apache Kafka is accepting them, or Kafka is unavailable.  " +
                              "New events are discarded while the buffer is full so that the server does not run out of memory.  " +
                              "This message is repeated every 10000 discarded events.",
                      "Check that Apache Kafka is running and keeping up with this topic.  If the volume of events is the cause, " +
                              "either reduce it (for example, by lowering the severities sent to an audit log destination), " +
                              "or raise the egeria.max.buffered.events producer property and the server's heap size together.",
                      "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    EVENT_DELIVERY_FAILED("OCF-KAFKA-TOPIC-CONNECTOR-0021",
                          AuditLogRecordSeverityLevel.EXCEPTION,
                          "Apache Kafka failed to deliver an event on topic {0}; {1} events have failed and {2} have been sent.  Error {3} returned with message {4}",
                          "The Kafka client gave up on the event after its own retries (bounded by the delivery.timeout.ms producer property) and the event is lost.  " +
                                  "This message is repeated every 10000 failed events.",
                          "Review the operational status of Apache Kafka and the error message to determine the cause.  " +
                                  "Check that the topic exists and that this server is authorized to write to it.",
                          "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    NO_PARTITION_ASSIGNED("OCF-KAFKA-TOPIC-CONNECTOR-0022",
                          AuditLogRecordSeverityLevel.ERROR,
                          "The Apache Kafka consumer for topic {0} has been waiting {1} seconds for Apache Kafka to assign it a partition; it is in consumer group {2} and is not receiving any events",
                          "The consumer has asked to join its consumer group but the Apache Kafka broker has not given it a partition of the topic to read, so no events are being received from this topic.  " +
                                  "This server keeps polling, and events published in the meantime are read once a partition is assigned.  " +
                                  "This message is repeated while the consumer has no partition.",
                          "This is normally a problem at the Apache Kafka broker rather than in this server.  Check the broker's log for errors that name the consumer group - " +
                                  "for example, a group coordinator that reports COORDINATOR_NOT_AVAILABLE, or that it is repeatedly preparing to rebalance the group, cannot store the group's assignment and needs the broker to be restarted.  " +
                                  "Also check that no other running server uses the same consumer group for this topic, since only one member of a group is given each partition, " +
                                  "and that the topic exists.",
                          "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    PARTITION_ASSIGNED_AFTER_WAIT("OCF-KAFKA-TOPIC-CONNECTOR-0023",
                                  AuditLogRecordSeverityLevel.INFO,
                                  "The Apache Kafka consumer for topic {0} in consumer group {1} has now been assigned a partition and is receiving events again",
                                  "The consumer was reported as waiting for a partition and Apache Kafka has now assigned it one.  It reads the events from where the consumer group last committed.",
                                  "No action is required unless the wait keeps recurring, in which case check the health of the Apache Kafka broker.",
                                  "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    TEMPORARY_CONSUMER_GROUP("OCF-KAFKA-TOPIC-CONNECTOR-0024",
                             AuditLogRecordSeverityLevel.INFO,
                             "The Apache Kafka consumer for topic {0} has not been given a consumer group, so it is using the temporary consumer group {1}",
                             "The connection for this topic has neither the local.server.id configuration property nor a group.id in its consumer properties, so the connector has made up a consumer group for this run.  " +
                                     "It receives the events published from now on.  The next time it starts it uses a different consumer group, so it does not receive the events published while it was not running, " +
                                     "and this consumer group stays in Apache Kafka with no members and a growing lag.",
                             "If this reader needs every event, or the topic is read by a server that is restarted, add the local.server.id configuration property to the connection, " +
                                     "set to a name that identifies this reader and is the same each time it starts.  A temporary consumer group that is no longer in use can be deleted from Apache Kafka.",
                             "https://egeria-project.org/concepts/open-metadata-topic-connector/"),

    EVENT_PROCESSING_TIMED_OUT("OCF-KAFKA-TOPIC-CONNECTOR-0025",
                               AuditLogRecordSeverityLevel.ERROR,
                               "The listeners for topic {0} have not finished processing the event at offset {1} of partition {2} after {3} minutes, so consumer group {4} is committing past it",
                               "The connector commits an event's offset only once every listener has finished processing it, and no later offset can be committed until then.  " +
                                       "This event has exceeded the processing timeout, so it is treated as processed and the committed offset moves past it.  " +
                                       "If this server restarts, it does not receive this event again, even if a listener never completed it.  " +
                                       "A listener that is still working on the event is not interrupted.",
                               "Look in this server's audit log and console for errors from the listeners of this topic around the time the event was received, " +
                                       "and check whether a listener's thread is blocked - for example, waiting on a slow or unavailable repository or remote server.  " +
                                       "If the listeners are healthy but slow, the timeout is set by the consumer_message_processing_timeout_mins property in the connection's egeria_kafka_consumer properties.",
                               "https://egeria-project.org/concepts/open-metadata-topic-connector/"),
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
     * @param messageId unique identifier for the message
     * @param severity severity of the message
     * @param message text for the message
     * @param systemAction description of the action taken by the system when the condition happened
     * @param userAction instructions for resolving the situation, if any
     */
    KafkaOpenMetadataTopicConnectorAuditCode(String                      messageId,
                                             AuditLogRecordSeverityLevel severity,
                                             String                      message,
                                             String                      systemAction,
                                             String                      userAction)
    {
        this(messageId, severity, message, systemAction, userAction, null);
    }


    /**
     * The constructor for KafkaOpenMetadataTopicConnectorAuditCode expects to be passed one of the enumeration rows defined in
     * KafkaOpenMetadataTopicConnectorAuditCode above.   For example:
     *     KafkaOpenMetadataTopicConnectorAuditCode   auditCode = KafkaOpenMetadataTopicConnectorAuditCode.EXCEPTION_COMMITTING_OFFSETS;
     * This will expand out to the 5 parameters shown below.
     *
     * @param messageId unique identifier for the message
     * @param severity severity of the message
     * @param message text for the message
     * @param systemAction description of the action taken by the system when the condition happened
     * @param userAction instructions for resolving the situation, if any
     * @param url link to a page that describes the component or concept behind
     *            this message - null if there is no suitable page
     */
    KafkaOpenMetadataTopicConnectorAuditCode(String                      messageId,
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
    public AuditLogMessageDefinition getMessageDefinition(String... params)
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
        return "KafkaOpenMetadataTopicConnectorAuditCode{" +
                       "logMessageId='" + logMessageId + '\'' +
                       ", severity=" + severity +
                       ", logMessage='" + logMessage + '\'' +
                       ", systemAction='" + systemAction + '\'' +
                       ", userAction='" + userAction + '\'' +
                       ", url='" + url + '\'' +
                       '}';
    }
}
