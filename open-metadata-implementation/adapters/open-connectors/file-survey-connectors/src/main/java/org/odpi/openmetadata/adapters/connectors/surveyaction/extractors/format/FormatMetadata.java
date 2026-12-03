/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * FormatMetadata holds what an extractor read from a manifest or from the header of a file.  It is written to
 * the jsonProperties of the annotation that reports it, so it uses public fields and keeps its lists to a size
 * that fits in an annotation: the counts record how many members and fields the file declares, and the lists
 * hold the first of them.
 */
public class FormatMetadata
{
    /**
     * The most members and fields that are listed.
     */
    public static final int MAX_LISTED_MEMBERS = 200;
    public static final int MAX_LISTED_FIELDS  = 400;

    private static final int MAX_PROPERTIES   = 120;
    private static final int MAX_VALUE_LENGTH = 400;
    private static final int MAX_NOTES        = 20;

    /**
     * Name of the format, for example "RO-Crate".
     */
    public String formatName = null;

    /**
     * Version of the format or specification that the file says it follows.
     */
    public String formatVersion = null;

    /**
     * Name of the file that was read.
     */
    public String sourceFile = null;

    /**
     * The name or title that the file gives to what it describes.
     */
    public String title = null;

    /**
     * The description that the file gives of what it describes.
     */
    public String description = null;

    /**
     * Facts stated by the file, by name.
     */
    public Map<String, String> properties = new TreeMap<>();

    /**
     * The files, directories and data sets that the file declares.
     */
    public List<Member> members = new ArrayList<>();

    /**
     * The number of members declared (the list may be shorter).
     */
    public long memberCount = 0L;

    /**
     * The fields, variables, arrays and data sets declared, with their types.
     */
    public List<Field> fields = new ArrayList<>();

    /**
     * The number of fields declared (the list may be shorter).
     */
    public long fieldCount = 0L;

    /**
     * Anything that could not be read, and why.
     */
    public List<String> notes = new ArrayList<>();

    /**
     * True if the extractor stopped at its byte budget before it had read everything.
     */
    public boolean truncated = false;

    /**
     * The number of bytes read.
     */
    public long bytesRead = 0L;


    /**
     * Something that the file declares: a file, directory, data set or stage output.
     */
    public static class Member
    {
        public String path        = null;
        public String type        = null;
        public String description = null;

        /**
         * Default constructor
         */
        public Member()
        {
        }
    }


    /**
     * A field, variable, array or data set, with its type.
     */
    public static class Field
    {
        public String container   = null;
        public String name        = null;
        public String dataType    = null;
        public String shape       = null;
        public String description = null;

        /**
         * Default constructor
         */
        public Field()
        {
        }
    }


    /**
     * Default constructor
     */
    public FormatMetadata()
    {
    }


    /**
     * Shorten a value that is too long for an annotation.
     *
     * @param value value
     * @return value to store
     */
    static String shorten(String value)
    {
        if (value == null)
        {
            return null;
        }

        String trimmed = value.trim();

        if (trimmed.length() > MAX_VALUE_LENGTH)
        {
            return trimmed.substring(0, MAX_VALUE_LENGTH - 3) + "...";
        }

        return trimmed;
    }


    /**
     * Record a fact.  Null and empty values are ignored.
     *
     * @param name name of the fact
     * @param value value
     */
    public void addProperty(String name,
                            Object value)
    {
        if ((name == null) || (value == null))
        {
            return;
        }

        String stringValue = shorten(value.toString());

        if ((stringValue.isEmpty()) || ((properties.size() >= MAX_PROPERTIES) && (! properties.containsKey(name))))
        {
            return;
        }

        properties.put(name, stringValue);
    }


    /**
     * Record a declared member.
     *
     * @param path path or name of the member
     * @param type type of member
     * @param description description
     */
    public void addMember(String path,
                          String type,
                          String description)
    {
        if (path == null)
        {
            return;
        }

        memberCount++;

        if (members.size() < MAX_LISTED_MEMBERS)
        {
            Member member = new Member();

            member.path        = shorten(path);
            member.type        = shorten(type);
            member.description = shorten(description);

            members.add(member);
        }
    }


    /**
     * Record a declared field.
     *
     * @param container the table, group or data set that the field belongs to
     * @param name name of the field
     * @param dataType data type
     * @param shape dimensions or length
     * @param description description
     */
    public void addField(String container,
                         String name,
                         String dataType,
                         String shape,
                         String description)
    {
        if (name == null)
        {
            return;
        }

        fieldCount++;

        if (fields.size() < MAX_LISTED_FIELDS)
        {
            Field field = new Field();

            field.container   = shorten(container);
            field.name        = shorten(name);
            field.dataType    = shorten(dataType);
            field.shape       = shorten(shape);
            field.description = shorten(description);

            fields.add(field);
        }
    }


    /**
     * Record something that could not be read.
     *
     * @param note explanation
     */
    public void addNote(String note)
    {
        if ((note != null) && (notes.size() < MAX_NOTES) && (! notes.contains(note)))
        {
            notes.add(shorten(note));
        }
    }
}
