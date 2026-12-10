/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.eventbus.topic.kafka;

import org.testng.annotations.Test;

import java.lang.reflect.Field;
import java.util.Properties;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;

/**
 * Verify the consumer defaults that decide whether events survive a crash.
 */
public class ConsumerDefaultsTest
{
    /**
     * Offsets are committed by the connector after processing, not by Apache Kafka's auto-commit at the next poll,
     * which would lose the events still queued for processing when a server crashes.
     *
     * @throws Exception not expected
     */
    @Test
    public void testAutoCommitIsOffByDefault() throws Exception
    {
        Field field = KafkaOpenMetadataTopicConnector.class.getDeclaredField("consumerProperties");
        field.setAccessible(true);
        Properties consumerProperties = (Properties) field.get(new KafkaOpenMetadataTopicConnector());

        assertEquals(consumerProperties.get(KafkaOpenMetadataTopicConnector.ENABLE_AUTO_COMMIT_PROPERTY), "false");
        assertFalse(consumerProperties.containsKey("auto.commit.interval.ms"));
    }
}
