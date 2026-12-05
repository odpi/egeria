/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

/**
 * Tests the reader for the subset of YAML used by DVC and Kedro files.
 */
public class SimpleYamlReaderTest
{
    @Test
    @SuppressWarnings("unchecked")
    public void testMappingsListsAndScalars()
    {
        Object parsed = SimpleYamlReader.parse("""
                # comment
                name: example   # trailing comment
                quoted: "a: b # not a comment"
                single: 'it''s'
                empty:
                nested:
                  inner: 1
                  list:
                    - one
                    - two
                compact:
                - a
                - b
                maps:
                  - path: x
                    size: 3
                  - path: y
                flow: [p, q, r]
                url: http://example.com/a#b
                """);

        assertTrue(parsed instanceof Map);

        Map<String, Object> root = (Map<String, Object>) parsed;

        assertEquals(root.get("name"), "example");
        assertEquals(root.get("quoted"), "a: b # not a comment");
        assertEquals(root.get("single"), "it's");
        assertEquals(((Map<String, Object>) root.get("nested")).get("inner"), "1");
        assertEquals(((Map<String, Object>) root.get("nested")).get("list"), List.of("one", "two"));
        assertEquals(root.get("compact"), List.of("a", "b"));

        List<Object> maps = (List<Object>) root.get("maps");

        assertEquals(maps.size(), 2);
        assertEquals(((Map<String, Object>) maps.get(0)).get("path"), "x");
        assertEquals(((Map<String, Object>) maps.get(0)).get("size"), "3");
        assertEquals(((Map<String, Object>) maps.get(1)).get("path"), "y");
        assertEquals(root.get("flow"), List.of("p", "q", "r"));
        assertEquals(root.get("url"), "http://example.com/a#b");
    }


    @Test
    public void testTextThatIsNotAMapping()
    {
        assertTrue(SimpleYamlReader.parse("") == null || SimpleYamlReader.parse("") instanceof Map);
        assertTrue(SimpleYamlReader.parse("- a\n- b\n") instanceof List);
    }
}
