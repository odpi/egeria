/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.eventbus.topic.kafka;

import org.apache.kafka.clients.consumer.CloseOptions;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.ComponentDevelopmentStatus;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.repositoryservices.connectors.openmetadatatopic.IncomingEventState;
import org.testng.annotations.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.BlockingDeque;
import java.util.concurrent.LinkedBlockingDeque;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Verify, without a broker, that an event whose processing exceeds the timeout is committed past and reported in
 * the audit log, so an operator learns that the server will not receive it again.
 */
public class ProcessingTimeoutTest
{
    private static final String         TOPIC     = "test-topic";
    private static final String         GROUP     = "processing-timeout-test";
    private static final TopicPartition PARTITION = new TopicPartition(TOPIC, 3);

    private static final String TIMED_OUT_ID = KafkaOpenMetadataTopicConnectorAuditCode.EVENT_PROCESSING_TIMED_OUT.getMessageDefinition().getMessageId();


    /**
     * An unfinished event past the timeout is committed past and reported once in the audit log.
     *
     * @throws Exception not expected
     */
    @Test(timeOut = 10000)
    public void testTimedOutEventIsReported() throws Exception
    {
        Fixture fixture = new Fixture();
        fixture.queue.add(new KafkaIncomingEvent("stuck event", 104));

        fixture.checkForFullyProcessedMessages();

        List<AuditLogMessageDefinition> timeouts = fixture.auditLog.recordsWithId(TIMED_OUT_ID);
        assertEquals(timeouts.size(), 1);
        assertEquals(timeouts.get(0).getMessageParams(), new String[]{ TOPIC, "104", "3", "0", GROUP });

        assertEquals(fixture.consumer.commits.size(), 1);
        assertEquals(fixture.consumer.commits.get(0).get(PARTITION).offset(), 105L);

        fixture.checkForFullyProcessedMessages();
        assertEquals(fixture.auditLog.recordsWithId(TIMED_OUT_ID).size(), 1, "the event is reported once, not on every check");
    }


    /**
     * An event that finished processing is not reported, even when it is older than the timeout.
     *
     * @throws Exception not expected
     */
    @Test(timeOut = 10000)
    public void testProcessedEventIsNotReported() throws Exception
    {
        Fixture fixture = new Fixture();
        KafkaIncomingEvent event = new KafkaIncomingEvent("finished event", 104);
        event.setState(IncomingEventState.DISTRIBUTED_TO_ALL_TOPIC_LISTENERS);
        fixture.queue.add(event);

        fixture.checkForFullyProcessedMessages();

        assertTrue(fixture.auditLog.recordsWithId(TIMED_OUT_ID).isEmpty());
        assertEquals(fixture.consumer.commits.get(0).get(PARTITION).offset(), 105L);
    }


    /**
     * An audit log that keeps the message definitions it is given.
     */
    private static class RecordingAuditLog extends AuditLog
    {
        private final List<AuditLogMessageDefinition> records = new ArrayList<>();

        RecordingAuditLog()
        {
            super(null, 0, ComponentDevelopmentStatus.STABLE, "test", "test", null);
        }

        @Override
        public void logMessage(String actionDescription, AuditLogMessageDefinition messageDefinition)
        {
            records.add(messageDefinition);
        }

        @Override
        public void logMessage(String actionDescription, AuditLogMessageDefinition messageDefinition, String additionalInformation)
        {
            records.add(messageDefinition);
        }

        List<AuditLogMessageDefinition> recordsWithId(String messageId)
        {
            List<AuditLogMessageDefinition> result = new ArrayList<>();
            for (AuditLogMessageDefinition record : records)
            {
                if (messageId.equals(record.getMessageId()))
                {
                    result.add(record);
                }
            }
            return result;
        }
    }


    /**
     * A client that records commits without talking to Kafka.
     */
    private static class RecordingConsumer extends KafkaConsumer<String, String>
    {
        private final List<Map<TopicPartition, OffsetAndMetadata>> commits = new ArrayList<>();

        RecordingConsumer(Properties properties)
        {
            super(properties);
            super.close(CloseOptions.timeout(Duration.ZERO));
        }

        @Override
        public void commitSync(Map<TopicPartition, OffsetAndMetadata> offsets)
        {
            commits.add(new HashMap<>(offsets));
        }
    }


    private static class Fixture
    {
        private final KafkaOpenMetadataEventConsumer    component;
        private final RecordingConsumer                 consumer;
        private final RecordingAuditLog                 auditLog = new RecordingAuditLog();
        private final BlockingDeque<KafkaIncomingEvent> queue    = new LinkedBlockingDeque<>();

        @SuppressWarnings("unchecked")
        Fixture() throws Exception
        {
            Properties properties = new Properties();
            properties.setProperty("bootstrap.servers", "127.0.0.1:1");
            properties.setProperty("group.id", GROUP);
            properties.setProperty("enable.auto.commit", "false");
            properties.setProperty("key.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
            properties.setProperty("value.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");

            /*
             * A timeout of zero minutes means every unfinished event has already timed out.
             */
            Properties egeriaProperties = new Properties();
            egeriaProperties.setProperty(KafkaOpenMetadataEventConsumerProperty.CONSUMER_EVENT_PROCESSING_TIMEOUT_MINS.getPropertyName(), "0");

            component = new KafkaOpenMetadataEventConsumer(TOPIC, "test-server",
                    new KafkaOpenMetadataEventConsumerConfiguration(egeriaProperties, auditLog),
                    properties, new KafkaOpenMetadataTopicConnector(), auditLog);

            Field consumerField = KafkaOpenMetadataEventConsumer.class.getDeclaredField("consumer");
            consumerField.setAccessible(true);
            ((KafkaConsumer<?, ?>) consumerField.get(component)).close(CloseOptions.timeout(Duration.ZERO));
            consumer = new RecordingConsumer(properties);
            consumerField.set(component, consumer);

            Field queuesField = KafkaOpenMetadataEventConsumer.class.getDeclaredField("unprocessedEventQueues");
            queuesField.setAccessible(true);
            ((Map<TopicPartition, BlockingDeque<KafkaIncomingEvent>>) queuesField.get(component)).put(PARTITION, queue);
        }

        void checkForFullyProcessedMessages() throws Exception
        {
            Method check = KafkaOpenMetadataEventConsumer.class.getDeclaredMethod("checkForFullyProcessedMessages");
            check.setAccessible(true);
            check.invoke(component);
        }
    }
}
