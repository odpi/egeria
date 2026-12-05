/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.eventbus.topic.kafka;

import org.apache.kafka.clients.consumer.CloseOptions;
import org.apache.kafka.clients.consumer.ConsumerRebalanceListener;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.common.TopicPartition;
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
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertSame;
import static org.testng.Assert.assertTrue;

/**
 * Verify partition-loss handling without a broker. A lost partition may already belong to another consumer;
 * neither its saved offset nor a late completion of its queued work should trigger another commit.
 */
public class PartitionLossTest
{
    private static final TopicPartition LOST     = new TopicPartition("test-topic", 0);
    private static final TopicPartition RETAINED = new TopicPartition("test-topic", 1);


    /**
     * Stop tracking lost partitions, preserve other partitions, and do not try to commit after losing ownership.
     *
     * @throws Exception not expected
     */
    @Test(timeOut = 10000)
    public void testLostPartitionStateIsDiscarded() throws Exception
    {
        Fixture fixture = new Fixture();

        fixture.callback.onPartitionsLost(List.of(LOST));

        assertTrue(fixture.recorder.commits.isEmpty(), "lost partitions must not be committed");
        assertFalse(fixture.offsets.containsKey(LOST));
        assertFalse(fixture.queues.containsKey(LOST));
        assertEquals(fixture.offsets.get(RETAINED).offset(), 8L);
        assertSame(fixture.queues.get(RETAINED), fixture.retainedQueue);
    }


    /**
     * Listeners may finish work received before ownership was lost. That work must no longer advance offsets.
     *
     * @throws Exception not expected
     */
    @Test(timeOut = 10000)
    public void testLateCompletionDoesNotCommitLostPartition() throws Exception
    {
        Fixture fixture = new Fixture();
        fixture.callback.onPartitionsLost(List.of(LOST));
        int commitsBeforeCompletion = fixture.recorder.commits.size();

        fixture.lostEvent.setState(IncomingEventState.DISTRIBUTED_TO_ALL_TOPIC_LISTENERS);
        Method check = KafkaOpenMetadataEventConsumer.class.getDeclaredMethod("checkForFullyProcessedMessages");
        check.setAccessible(true);
        check.invoke(fixture.component);

        assertEquals(fixture.recorder.commits.size(), commitsBeforeCompletion,
                     "completing work for a lost partition must not trigger another commit");
        assertFalse(fixture.offsets.containsKey(LOST));
    }


    /**
     * A graceful revocation still saves progress while the consumer has an opportunity to commit it.
     *
     * @throws Exception not expected
     */
    @Test(timeOut = 10000)
    public void testGracefulRevocationStillCommits() throws Exception
    {
        Fixture fixture = new Fixture();

        fixture.callback.onPartitionsRevoked(List.of(LOST, RETAINED));

        assertEquals(fixture.recorder.commits.size(), 1);
        assertEquals(fixture.recorder.commits.get(0).get(LOST).offset(), 100L);
        assertEquals(fixture.recorder.commits.get(0).get(RETAINED).offset(), 8L);
    }


    private static Field field(String name) throws Exception
    {
        Field field = KafkaOpenMetadataEventConsumer.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }


    /**
     * A recording client captures commit attempts without talking to Kafka. Its real client resources are
     * closed immediately because the tests invoke callbacks directly and never poll a broker.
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
        private final KafkaOpenMetadataEventConsumer component;
        private final RecordingConsumer recorder;
        private final ConsumerRebalanceListener callback;
        private final Map<TopicPartition, OffsetAndMetadata> offsets;
        private final Map<TopicPartition, BlockingDeque<KafkaIncomingEvent>> queues;
        private final KafkaIncomingEvent lostEvent = new KafkaIncomingEvent("lost event", 104);
        private final BlockingDeque<KafkaIncomingEvent> retainedQueue = new LinkedBlockingDeque<>();

        @SuppressWarnings("unchecked")
        Fixture() throws Exception
        {
            Properties properties = new Properties();
            properties.setProperty("bootstrap.servers", "127.0.0.1:1");
            properties.setProperty("group.id", "partition-loss-test");
            properties.setProperty("enable.auto.commit", "false");
            properties.setProperty("key.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
            properties.setProperty("value.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");

            component = new KafkaOpenMetadataEventConsumer("test-topic", "test-server",
                    new KafkaOpenMetadataEventConsumerConfiguration(new Properties(), null),
                    properties, new KafkaOpenMetadataTopicConnector(), null);
            ((KafkaConsumer<?, ?>) field("consumer").get(component)).close(CloseOptions.timeout(Duration.ZERO));
            recorder = new RecordingConsumer(properties);
            field("consumer").set(component, recorder);

            Class<?> callbackClass = Class.forName(KafkaOpenMetadataEventConsumer.class.getName() + "$HandleRebalance");
            var constructor = callbackClass.getDeclaredConstructor(KafkaOpenMetadataEventConsumer.class);
            constructor.setAccessible(true);
            callback = (ConsumerRebalanceListener) constructor.newInstance(component);

            offsets = (Map<TopicPartition, OffsetAndMetadata>) field("currentOffsets").get(component);
            queues = (Map<TopicPartition, BlockingDeque<KafkaIncomingEvent>>) field("unprocessedEventQueues").get(component);
            offsets.put(LOST, new OffsetAndMetadata(100));
            offsets.put(RETAINED, new OffsetAndMetadata(8));
            BlockingDeque<KafkaIncomingEvent> lostQueue = new LinkedBlockingDeque<>();
            lostQueue.add(lostEvent);
            queues.put(LOST, lostQueue);
            queues.put(RETAINED, retainedQueue);
        }
    }
}
