/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SimpleYamlReader reads the subset of YAML used by pipeline and catalog files: block mappings and sequences,
 * quoted and plain scalars, flow lists and maps on one line, block scalars and comments.  Mappings become a
 * Map, sequences a List and everything else a String.  Anchors, aliases, tags and multiple documents are not
 * interpreted - an alias is returned as its text.
 */
final class SimpleYamlReader
{
    private record Line(int indent, String text) {}

    private final List<Line> lines = new ArrayList<>();
    private int              position = 0;


    /**
     * Split the text into its significant lines.
     *
     * @param text YAML text
     */
    private SimpleYamlReader(String text)
    {
        for (String rawLine : text.split("\n"))
        {
            String line = rawLine.replace("\r", "").replace("\t", "    ");

            int indent = 0;

            while ((indent < line.length()) && (line.charAt(indent) == ' '))
            {
                indent++;
            }

            String content = line.substring(indent).stripTrailing();

            if ((content.isEmpty()) || (content.startsWith("#")) || (content.equals("---")) || (content.equals("...")))
            {
                continue;
            }

            lines.add(new Line(indent, content));
        }
    }


    /**
     * Read a YAML document.
     *
     * @param text YAML text
     * @return Map, List, String or null for an empty document
     */
    static Object parse(String text)
    {
        if (text == null)
        {
            return null;
        }

        SimpleYamlReader reader = new SimpleYamlReader(text);

        if (reader.lines.isEmpty())
        {
            return null;
        }

        return reader.parseBlock(reader.lines.get(0).indent());
    }


    /**
     * Read the block that starts at the current line.
     *
     * @param indent indent of the block
     * @return value
     */
    private Object parseBlock(int indent)
    {
        Line line = lines.get(position);

        if (isSequenceItem(line.text()))
        {
            return parseSequence(indent);
        }

        if (findKeySeparator(line.text()) >= 0)
        {
            return parseMapping(indent);
        }

        position++;

        return parseInline(line.text());
    }


    /**
     * Read a mapping whose keys are at this indent.
     *
     * @param indent indent of the keys
     * @return map
     */
    private Map<String, Object> parseMapping(int indent)
    {
        Map<String, Object> mapping = new LinkedHashMap<>();

        while (position < lines.size())
        {
            Line line = lines.get(position);

            if ((line.indent() != indent) || (isSequenceItem(line.text())))
            {
                break;
            }

            int separator = findKeySeparator(line.text());

            if (separator < 0)
            {
                position++;
                continue;
            }

            String key  = unquote(line.text().substring(0, separator).trim());
            String rest = stripComment(line.text().substring(separator + 1)).trim();

            /*
             * An anchor (&name) or a tag (!name) in front of the value is not part of the value.
             */
            while ((rest.startsWith("&")) || (rest.startsWith("!")))
            {
                int end = rest.indexOf(' ');

                rest = (end < 0) ? "" : rest.substring(end + 1).trim();
            }

            position++;

            if (rest.isEmpty())
            {
                if (position < lines.size())
                {
                    Line next = lines.get(position);

                    if (next.indent() > indent)
                    {
                        mapping.put(key, parseBlock(next.indent()));
                        skipDeeper(indent);
                        continue;
                    }

                    if ((next.indent() == indent) && (isSequenceItem(next.text())))
                    {
                        mapping.put(key, parseSequence(indent));
                        continue;
                    }
                }

                mapping.put(key, null);
            }
            else if ((rest.startsWith("|")) || (rest.startsWith(">")))
            {
                StringBuilder scalar    = new StringBuilder();
                String        separatorText = rest.startsWith("|") ? "\n" : " ";

                while ((position < lines.size()) && (lines.get(position).indent() > indent))
                {
                    if (! scalar.isEmpty())
                    {
                        scalar.append(separatorText);
                    }

                    scalar.append(lines.get(position).text());
                    position++;
                }

                mapping.put(key, scalar.toString());
            }
            else
            {
                mapping.put(key, parseInline(rest));

                /*
                 * A plain scalar may continue on lines that are indented further; they are not read.
                 */
                skipDeeper(indent);
            }
        }

        return mapping;
    }


    /**
     * Step over any lines that are indented further than a block that has been read (lines the reader did
     * not understand).
     *
     * @param indent indent of the enclosing block
     */
    private void skipDeeper(int indent)
    {
        while ((position < lines.size()) && (lines.get(position).indent() > indent))
        {
            position++;
        }
    }


    /**
     * Read a sequence whose items are at this indent.
     *
     * @param indent indent of the items
     * @return list
     */
    private List<Object> parseSequence(int indent)
    {
        List<Object> sequence = new ArrayList<>();

        while (position < lines.size())
        {
            Line line = lines.get(position);

            if ((line.indent() != indent) || (! isSequenceItem(line.text())))
            {
                break;
            }

            String afterDash = line.text().substring(1);
            String item      = afterDash.trim();

            if (item.isEmpty())
            {
                position++;

                if ((position < lines.size()) && (lines.get(position).indent() > indent))
                {
                    sequence.add(parseBlock(lines.get(position).indent()));
                    skipDeeper(indent);
                }
                else
                {
                    sequence.add(null);
                }
            }
            else if ((! item.startsWith("\"")) && (! item.startsWith("'")) && (! item.startsWith("[")) && (! item.startsWith("{")) &&
                     (findKeySeparator(item) >= 0))
            {
                /*
                 * The item is a mapping whose first key is on the same line as the dash.
                 */
                int itemIndent = indent + 1 + (afterDash.length() - afterDash.stripLeading().length());

                lines.set(position, new Line(itemIndent, item));

                sequence.add(parseMapping(itemIndent));
                skipDeeper(indent);
            }
            else
            {
                position++;
                sequence.add(parseInline(item));
            }
        }

        return sequence;
    }


    /**
     * Is this line an item in a sequence?
     *
     * @param text text of the line
     * @return boolean
     */
    private static boolean isSequenceItem(String text)
    {
        return (text.equals("-")) || (text.startsWith("- "));
    }


    /**
     * Find the colon that ends a key: one that is outside quotes and is followed by a space or the end of
     * the line.
     *
     * @param text text of the line
     * @return position of the colon, or -1 if the line is not a key
     */
    private static int findKeySeparator(String text)
    {
        char quote = 0;

        for (int i = 0; i < text.length(); i++)
        {
            char character = text.charAt(i);

            if (quote != 0)
            {
                if (character == quote)
                {
                    quote = 0;
                }
            }
            else if (((character == '"') || (character == '\'')) && (i == 0))
            {
                quote = character;
            }
            else if ((character == '[') || (character == '{'))
            {
                if (i == 0)
                {
                    return -1;
                }
            }
            else if ((character == '#') && (i > 0) && (text.charAt(i - 1) == ' '))
            {
                return -1;
            }
            else if ((character == ':') && ((i == text.length() - 1) || (text.charAt(i + 1) == ' ')))
            {
                return i;
            }
        }

        return -1;
    }


    /**
     * Remove a comment from the end of a value.
     *
     * @param text text
     * @return text without the comment
     */
    private static String stripComment(String text)
    {
        char quote = 0;

        for (int i = 0; i < text.length(); i++)
        {
            char character = text.charAt(i);

            if (quote != 0)
            {
                if (character == quote)
                {
                    quote = 0;
                }
            }
            else if ((character == '"') || (character == '\''))
            {
                quote = character;
            }
            else if ((character == '#') && ((i == 0) || (text.charAt(i - 1) == ' ')))
            {
                return text.substring(0, i);
            }
        }

        return text;
    }


    /**
     * Read a value that is written on one line.
     *
     * @param text text of the value
     * @return String, List or Map
     */
    private static Object parseInline(String text)
    {
        String value = stripComment(text).trim();

        if ((value.startsWith("[")) && (value.endsWith("]")))
        {
            List<Object> list = new ArrayList<>();

            for (String item : splitFlow(value.substring(1, value.length() - 1)))
            {
                list.add(parseInline(item));
            }

            return list;
        }

        if ((value.startsWith("{")) && (value.endsWith("}")))
        {
            Map<String, Object> map = new LinkedHashMap<>();

            for (String item : splitFlow(value.substring(1, value.length() - 1)))
            {
                int separator = item.indexOf(':');

                if (separator > 0)
                {
                    map.put(unquote(item.substring(0, separator).trim()), parseInline(item.substring(separator + 1)));
                }
            }

            return map;
        }

        /*
         * An anchor names the value that follows it.
         */
        if ((value.startsWith("&")) && (value.indexOf(' ') > 0))
        {
            value = value.substring(value.indexOf(' ') + 1).trim();
        }

        if ((value.equals("null")) || (value.equals("~")))
        {
            return null;
        }

        return unquote(value);
    }


    /**
     * Split the content of a flow list or map at its top-level commas.
     *
     * @param text content between the brackets
     * @return items
     */
    private static List<String> splitFlow(String text)
    {
        List<String>  items   = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int           depth   = 0;
        char          quote   = 0;

        for (int i = 0; i < text.length(); i++)
        {
            char character = text.charAt(i);

            if (quote != 0)
            {
                if (character == quote)
                {
                    quote = 0;
                }
            }
            else if ((character == '"') || (character == '\''))
            {
                quote = character;
            }
            else if ((character == '[') || (character == '{'))
            {
                depth++;
            }
            else if ((character == ']') || (character == '}'))
            {
                depth--;
            }
            else if ((character == ',') && (depth == 0))
            {
                if (! current.toString().isBlank())
                {
                    items.add(current.toString().trim());
                }

                current.setLength(0);
                continue;
            }

            current.append(character);
        }

        if (! current.toString().isBlank())
        {
            items.add(current.toString().trim());
        }

        return items;
    }


    /**
     * Remove the quotes from around a scalar.
     *
     * @param text text
     * @return text without its quotes
     */
    private static String unquote(String text)
    {
        if ((text.length() >= 2) &&
            (((text.startsWith("\"")) && (text.endsWith("\""))) || ((text.startsWith("'")) && (text.endsWith("'")))))
        {
            String inner = text.substring(1, text.length() - 1);

            return text.startsWith("'") ? inner.replace("''", "'") : inner.replace("\\\"", "\"").replace("\\\\", "\\");
        }

        return text;
    }
}
