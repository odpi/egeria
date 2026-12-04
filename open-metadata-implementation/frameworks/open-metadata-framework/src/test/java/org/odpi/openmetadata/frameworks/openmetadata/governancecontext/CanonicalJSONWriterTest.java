/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.governancecontext;

import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TimeZone;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotEquals;

/**
 * The canonical text must depend only on the values written, so these tests write the same values in
 * different ways and expect the same bytes.
 */
public class CanonicalJSONWriterTest
{
    private final CanonicalJSONWriter writer = new CanonicalJSONWriter();


    @Test
    public void membersAreWrittenInNameOrderWhateverOrderTheyWereAdded()
    {
        Map<String, Object> forwards = new LinkedHashMap<>();
        forwards.put("alpha", "1");
        forwards.put("beta", 2L);
        forwards.put("gamma", true);

        Map<String, Object> backwards = new LinkedHashMap<>();
        backwards.put("gamma", true);
        backwards.put("beta", 2L);
        backwards.put("alpha", "1");

        assertEquals(writer.getCanonicalText(forwards), "{\"alpha\":\"1\",\"beta\":2,\"gamma\":true}");
        assertEquals(writer.getCanonicalText(backwards), writer.getCanonicalText(forwards));
    }


    @Test
    public void nestedMapsAreSortedToo()
    {
        Map<String, Object> inner = new HashMap<>();
        inner.put("z", "last");
        inner.put("a", "first");

        Map<String, Object> outer = new HashMap<>();
        outer.put("inner", inner);

        assertEquals(writer.getCanonicalText(outer), "{\"inner\":{\"a\":\"first\",\"z\":\"last\"}}");
    }


    @Test
    public void nullsAndEmptyCollectionsAreLeftOut()
    {
        Map<String, Object> content = new HashMap<>();
        content.put("present", "yes");
        content.put("missing", null);
        content.put("emptyList", new ArrayList<>());
        content.put("emptyMap", new HashMap<>());

        List<Object> listWithNull = new ArrayList<>();
        listWithNull.add(null);
        listWithNull.add("kept");
        content.put("list", listWithNull);

        assertEquals(writer.getCanonicalText(content), "{\"list\":[\"kept\"],\"present\":\"yes\"}");
    }


    @Test
    public void nothingToWriteIsAnEmptyObject()
    {
        assertEquals(writer.getCanonicalText(new HashMap<>()), "{}");
        assertEquals(writer.getCanonicalText(null), "{}");
    }


    @Test
    public void datesAreWrittenInUTCWhateverTheDefaultTimeZone()
    {
        Map<String, Object> content = new HashMap<>();
        content.put("when", new Date(1796292930123L));

        TimeZone original = TimeZone.getDefault();

        try
        {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"));
            String inTokyo = writer.getCanonicalText(content);

            TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
            String inNewYork = writer.getCanonicalText(content);

            assertEquals(inTokyo, "{\"when\":\"2026-12-03T10:15:30.123Z\"}");
            assertEquals(inNewYork, inTokyo);
        }
        finally
        {
            TimeZone.setDefault(original);
        }
    }


    @Test
    public void floatingPointNumbersAreWrittenAsStrings()
    {
        Map<String, Object> content = new HashMap<>();
        content.put("ratio", 0.1d);
        content.put("count", 3);

        assertEquals(writer.getCanonicalText(content), "{\"count\":3,\"ratio\":\"0.1\"}");
    }


    @Test
    public void charactersOutsideASCIIAreWrittenAsThemselves()
    {
        Map<String, Object> content = new HashMap<>();
        content.put("name", "Größe \"quoted\"");

        assertEquals(writer.getCanonicalText(content), "{\"name\":\"Größe \\\"quoted\\\"\"}");
    }


    @Test
    public void fingerprintIsSHA256OfTheUTF8Bytes()
    {
        /*
         * The well-known SHA-256 digests of the empty object and of "abc".
         */
        assertEquals(writer.getFingerprint("{}"), "44136fa355b3678a1146ad16f7e8649e94fb4fc21fe77e8310c060f61caaff8a");
        assertEquals(writer.getFingerprint("abc"), "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
        assertNotEquals(writer.getFingerprint("Größe"), writer.getFingerprint("Grosse"));
    }
}
