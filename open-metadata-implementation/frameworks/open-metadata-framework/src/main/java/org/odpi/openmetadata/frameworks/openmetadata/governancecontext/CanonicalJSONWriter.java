/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.governancecontext;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * CanonicalJSONWriter turns a tree of maps, lists and simple values into a single JSON text that depends only
 * on the values in the tree - not on the order they were added, nor on the locale, time zone or platform of the
 * server that wrote it.  The rules follow the style of RFC 8785 (JSON Canonicalization Scheme):
 * <ul>
 *     <li>The members of an object are written in ascending order of their names (compared as UTF-16 code units).</li>
 *     <li>There is no whitespace between tokens.</li>
 *     <li>The text is encoded in UTF-8 when it is hashed.  Characters outside ASCII are written as themselves.</li>
 *     <li>Members with a null value, and empty objects and lists, are left out.</li>
 *     <li>Dates are written as ISO 8601 strings in UTC with millisecond precision, for example
 *     2026-12-03T10:15:30.000Z.</li>
 *     <li>Whole numbers are written as digits.  Floating point numbers are written as strings holding the
 *     shortest decimal that round-trips, so that their text does not depend on a JSON library.</li>
 * </ul>
 * The order of a list is significant to JSON, so the caller sorts each list before it is written.
 */
public class CanonicalJSONWriter
{
    /**
     * The algorithm used to fingerprint a canonical text.
     */
    public static final String FINGERPRINT_ALGORITHM = "SHA-256";

    private static final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("uuuu-MM-dd'T'HH:mm:ss.SSS'Z'")
                                                                            .withZone(ZoneOffset.UTC);

    private static final ObjectMapper objectMapper = JsonMapper.builder()
                                                               .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true)
                                                               .configure(SerializationFeature.INDENT_OUTPUT, false)
                                                               .build();


    /**
     * Default constructor
     */
    public CanonicalJSONWriter()
    {
    }


    /**
     * Write a date in the canonical form.
     *
     * @param date date to write
     * @return ISO 8601 string in UTC, or null
     */
    public String getCanonicalDate(Date date)
    {
        if (date == null)
        {
            return null;
        }

        return dateFormatter.format(Instant.ofEpochMilli(date.getTime()));
    }


    /**
     * Convert a value into the form it has in the canonical text: maps become sorted maps without their null
     * or empty members, collections become lists without their null or empty members, dates and floating point
     * numbers become strings.
     *
     * @param value value to convert
     * @return canonical value, or null if there is nothing to write
     */
    public Object getCanonicalValue(Object value)
    {
        if (value == null)
        {
            return null;
        }
        else if (value instanceof Map<?, ?> map)
        {
            Map<String, Object> canonicalMap = new TreeMap<>();

            for (Map.Entry<?, ?> entry : map.entrySet())
            {
                Object canonicalValue = this.getCanonicalValue(entry.getValue());

                if ((entry.getKey() != null) && (canonicalValue != null))
                {
                    canonicalMap.put(entry.getKey().toString(), canonicalValue);
                }
            }

            return canonicalMap.isEmpty() ? null : canonicalMap;
        }
        else if (value instanceof Collection<?> collection)
        {
            List<Object> canonicalList = new ArrayList<>();

            for (Object member : collection)
            {
                Object canonicalValue = this.getCanonicalValue(member);

                if (canonicalValue != null)
                {
                    canonicalList.add(canonicalValue);
                }
            }

            return canonicalList.isEmpty() ? null : canonicalList;
        }
        else if (value instanceof Date date)
        {
            return this.getCanonicalDate(date);
        }
        else if ((value instanceof Float) || (value instanceof Double))
        {
            return value.toString();
        }
        else if ((value instanceof Number) || (value instanceof Boolean) || (value instanceof String))
        {
            return value;
        }

        return value.toString();
    }


    /**
     * Write the canonical text for a tree of values.
     *
     * @param content tree of maps, lists and simple values
     * @return canonical JSON text - an empty object if there is nothing to write
     */
    public String getCanonicalText(Map<String, Object> content)
    {
        Object canonicalContent = this.getCanonicalValue(content);

        if (canonicalContent == null)
        {
            return "{}";
        }

        try
        {
            return objectMapper.writeValueAsString(canonicalContent);
        }
        catch (JsonProcessingException error)
        {
            /*
             * The canonical content only holds maps, lists, strings, whole numbers and booleans.
             */
            throw new IllegalStateException(error);
        }
    }


    /**
     * Return the fingerprint of a canonical text: the SHA-256 digest of its UTF-8 bytes in lowercase hexadecimal.
     *
     * @param canonicalText text to fingerprint
     * @return fingerprint
     */
    public String getFingerprint(String canonicalText)
    {
        try
        {
            MessageDigest digest = MessageDigest.getInstance(FINGERPRINT_ALGORITHM);

            return HexFormat.of().formatHex(digest.digest(canonicalText.getBytes(StandardCharsets.UTF_8)));
        }
        catch (NoSuchAlgorithmException error)
        {
            /*
             * Every Java platform is required to supply SHA-256.
             */
            throw new IllegalStateException(error);
        }
    }
}
