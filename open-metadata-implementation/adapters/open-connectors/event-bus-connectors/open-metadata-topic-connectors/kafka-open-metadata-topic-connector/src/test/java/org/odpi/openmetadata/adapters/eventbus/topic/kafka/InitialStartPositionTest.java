/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.eventbus.topic.kafka;

import org.apache.kafka.clients.consumer.CloseOptions;
import org.apache.kafka.clients.consumer.ConsumerRebalanceListener;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.consumer.OffsetAndMetadata;
import org.apache.kafka.clients.consumer.OffsetAndTimestamp;
import org.apache.kafka.common.TopicPartition;
import org.testng.annotations.Test;

import java.lang.reflect.Field;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Verify, without a broker, where a consumer starts reading when it is first given its partitions.  A consumer
 * group that has committed an offset must carry on from it, so that events published while the server was down
 * are read after a restart.  Only a group with nothing committed starts from the moment the connector started.
 */
public class InitialStartPositionTest
{
    private static final TopicPartition PARTITION = new TopicPartition("test-topic", 0);
    private static final TopicPartition SECOND    = new TopicPartition("test-topic", 1);


    /**
     * A restarted server resumes from the committed offset, even though later events exist, and the
     * connector's start-time query is not used.
     *
     * @throws Exception not expected
     */
    @Test(timeOut = 10000)
    public void testExistingGroupResumesFromCommittedOffset() throws Exception
    {
        Fixture fixture = new Fixture();
        fixture.consumer.committed.put(PARTITION, new OffsetAndMetadata(42));
        fixture.consumer.beginning.put(PARTITION, 0L);
        fixture.consumer.end.put(PARTITION, 100L);
        fixture.consumer.byTime.put(PARTITION, new OffsetAndTimestamp(90, 0L));

        fixture.callback.onPartitionsAssigned(List.of(PARTITION));

        assertEquals(fixture.consumer.seeks, Map.of(PARTITION, 42L));
        assertTrue(fixture.consumer.commits.isEmpty(), "an existing group's saved position must not be overwritten");
        assertEquals(fixture.consumer.timeQueries, 0, "the start time is irrelevant to a group with a saved position");
    }


    /**
     * A committed offset the broker has already deleted from the log falls back to the oldest event still held.
     *
     * @throws Exception not expected
     */
    @Test(timeOut = 10000)
    public void testCommittedOffsetRemovedByRetention() throws Exception
    {
        Fixture fixture = new Fixture();
        fixture.consumer.committed.put(PARTITION, new OffsetAndMetadata(5));
        fixture.consumer.beginning.put(PARTITION, 20L);

        fixture.callback.onPartitionsAssigned(List.of(PARTITION));

        assertEquals(fixture.consumer.seeks, Map.of(PARTITION, 20L));
    }


    /**
     * A new group with events published since the connector started rewinds to the first of them and commits it.
     *
     * @throws Exception not expected
     */
    @Test(timeOut = 10000)
    public void testNewGroupStartsFromConnectorStartTime() throws Exception
    {
        Fixture fixture = new Fixture();
        fixture.consumer.end.put(PARTITION, 100L);
        fixture.consumer.byTime.put(PARTITION, new OffsetAndTimestamp(90, 0L));

        fixture.callback.onPartitionsAssigned(List.of(PARTITION));

        assertEquals(fixture.consumer.seeks, Map.of(PARTITION, 90L));
        assertEquals(fixture.consumer.commits.size(), 1);
        assertEquals(fixture.consumer.commits.get(0).get(PARTITION).offset(), 90L);
    }


    /**
     * A new group with nothing published since the connector started pins the end of the log and commits it,
     * so a restart before any event is processed still finds a saved position.
     *
     * @throws Exception not expected
     */
    @Test(timeOut = 10000)
    public void testNewGroupWithNoNewEventsStartsAtEnd() throws Exception
    {
        Fixture fixture = new Fixture();
        fixture.consumer.end.put(PARTITION, 100L);

        fixture.callback.onPartitionsAssigned(List.of(PARTITION));

        assertEquals(fixture.consumer.seeks, Map.of(PARTITION, 100L));
        assertEquals(fixture.consumer.commits.size(), 1);
        assertEquals(fixture.consumer.commits.get(0).get(PARTITION).offset(), 100L);
    }


    /**
     * Each partition is positioned by its own state, and later assignments are left to Apache Kafka.
     *
     * @throws Exception not expected
     */
    @Test(timeOut = 10000)
    public void testPartitionsPositionedIndependentlyAndOnlyOnce() throws Exception
    {
        Fixture fixture = new Fixture();
        fixture.consumer.committed.put(PARTITION, new OffsetAndMetadata(42));
        fixture.consumer.beginning.put(PARTITION, 0L);
        fixture.consumer.end.put(SECOND, 7L);

        fixture.callback.onPartitionsAssigned(List.of(PARTITION, SECOND));

        assertEquals(fixture.consumer.seeks, Map.of(PARTITION, 42L, SECOND, 7L));

        fixture.consumer.seeks.clear();
        fixture.callback.onPartitionsAssigned(List.of(PARTITION, SECOND));

        assertTrue(fixture.consumer.seeks.isEmpty(), "a later assignment carries on from the committed offsets");
    }


    /**
     * A client that answers the position queries from maps and records seeks and commits, without a broker.
     */
    private static class ScriptedConsumer extends KafkaConsumer<String, String>
    {
        private final Map<TopicPartition, OffsetAndMetadata>  committed = new HashMap<>();
        private final Map<TopicPartition, Long>               beginning = new HashMap<>();
        private final Map<TopicPartition, Long>               end       = new HashMap<>();
        private final Map<TopicPartition, OffsetAndTimestamp> byTime    = new HashMap<>();

        private final Map<TopicPartition, Long>                    seeks       = new HashMap<>();
        private final List<Map<TopicPartition, OffsetAndMetadata>> commits     = new ArrayList<>();
        private int                                                timeQueries = 0;

        ScriptedConsumer(Properties properties)
        {
            super(properties);
            super.close(CloseOptions.timeout(Duration.ZERO));
        }

        @Override
        public Map<TopicPartition, OffsetAndMetadata> committed(Set<TopicPartition> partitions)
        {
            Map<TopicPartition, OffsetAndMetadata> result = new HashMap<>();
            for (TopicPartition partition : partitions)
            {
                result.put(partition, committed.get(partition));
            }
            return result;
        }

        @Override
        public Map<TopicPartition, Long> beginningOffsets(Collection<TopicPartition> partitions)
        {
            return answer(beginning, partitions);
        }

        @Override
        public Map<TopicPartition, Long> endOffsets(Collection<TopicPartition> partitions)
        {
            return answer(end, partitions);
        }

        @Override
        public Map<TopicPartition, OffsetAndTimestamp> offsetsForTimes(Map<TopicPartition, Long> timestampsToSearch)
        {
            timeQueries++;
            Map<TopicPartition, OffsetAndTimestamp> result = new HashMap<>();
            for (TopicPartition partition : timestampsToSearch.keySet())
            {
                result.put(partition, byTime.get(partition));
            }
            return result;
        }

        @Override
        public void seek(TopicPartition partition, long offset)
        {
            seeks.put(partition, offset);
        }

        @Override
        public void commitSync(Map<TopicPartition, OffsetAndMetadata> offsets)
        {
            commits.add(new HashMap<>(offsets));
        }

        private static Map<TopicPartition, Long> answer(Map<TopicPartition, Long> source, Collection<TopicPartition> partitions)
        {
            Map<TopicPartition, Long> result = new HashMap<>();
            for (TopicPartition partition : partitions)
            {
                result.put(partition, source.getOrDefault(partition, 0L));
            }
            return result;
        }
    }


    private static class Fixture
    {
        private final ScriptedConsumer          consumer;
        private final ConsumerRebalanceListener callback;

        Fixture() throws Exception
        {
            Properties properties = new Properties();
            properties.setProperty("bootstrap.servers", "127.0.0.1:1");
            properties.setProperty("group.id", "initial-start-position-test");
            properties.setProperty("enable.auto.commit", "false");
            properties.setProperty("key.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");
            properties.setProperty("value.deserializer", "org.apache.kafka.common.serialization.StringDeserializer");

            KafkaOpenMetadataEventConsumer component = new KafkaOpenMetadataEventConsumer("test-topic", "test-server",
                    new KafkaOpenMetadataEventConsumerConfiguration(new Properties(), null),
                    properties, new KafkaOpenMetadataTopicConnector(), null);

            Field consumerField = KafkaOpenMetadataEventConsumer.class.getDeclaredField("consumer");
            consumerField.setAccessible(true);
            ((KafkaConsumer<?, ?>) consumerField.get(component)).close(CloseOptions.timeout(Duration.ZERO));
            consumer = new ScriptedConsumer(properties);
            consumerField.set(component, consumer);

            Class<?> callbackClass = Class.forName(KafkaOpenMetadataEventConsumer.class.getName() + "$HandleRebalance");
            var constructor = callbackClass.getDeclaredConstructor(KafkaOpenMetadataEventConsumer.class);
            constructor.setAccessible(true);
            callback = (ConsumerRebalanceListener) constructor.newInstance(component);
        }
    }
}
