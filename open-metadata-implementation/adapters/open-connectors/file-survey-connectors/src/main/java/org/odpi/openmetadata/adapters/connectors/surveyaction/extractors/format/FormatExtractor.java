/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * FormatExtractor is the base class for an extractor that reads a manifest, or the header of a file in a
 * particular format.  An extractor is chosen by the name of the file.  It reads no more than its byte budget
 * and reports what the file states - it does not read the data.
 */
public abstract class FormatExtractor
{
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();


    /**
     * Text read from a file, and whether the byte budget cut it short.
     *
     * @param text text read
     * @param truncated the file is longer than the text
     */
    protected record BudgetedText(String  text,
                                  boolean truncated) {}


    /**
     * Return the name of the format.
     *
     * @return name
     */
    public abstract String getFormatName();


    /**
     * Is this a manifest (a file that describes a set of files) rather than a file with a header?
     *
     * @return boolean
     */
    public abstract boolean isManifest();


    /**
     * Is this file one that the extractor reads?  The decision is made from the file's name alone.
     *
     * @param file file
     * @return boolean
     */
    public abstract boolean accepts(File file);


    /**
     * Read the file.
     *
     * @param file file to read
     * @param byteBudget the most bytes to read
     * @return what the file states, or null if the file turns out not to be in this format
     * @throws IOException the file could not be read
     */
    public abstract FormatMetadata extract(File file,
                                           long byteBudget) throws IOException;


    /**
     * Return the name of a file in lower case.
     *
     * @param file file
     * @return name
     */
    protected static String lowerCaseName(File file)
    {
        return file.getName().toLowerCase(Locale.ROOT);
    }


    /**
     * Does this extractor describe the whole directory that the file is in, rather than the file alone?  If it
     * does, one file is enough to describe the directory and the directories beneath it.
     *
     * @return boolean
     */
    public boolean describesDirectory()
    {
        return false;
    }


    /**
     * Start the description of a file.
     *
     * @param file file being read
     * @return metadata with the format and file name set
     */
    protected FormatMetadata newMetadata(File file)
    {
        FormatMetadata metadata = new FormatMetadata();

        metadata.formatName = getFormatName();
        metadata.sourceFile = file.getName();

        return metadata;
    }


    /**
     * Read the start of a file as UTF-8 text, up to the byte budget.
     *
     * @param file file to read
     * @param byteBudget the most bytes to read
     * @param metadata description of the file, updated with the number of bytes read
     * @return text
     * @throws IOException the file could not be read
     */
    protected static BudgetedText readText(File           file,
                                           long           byteBudget,
                                           FormatMetadata metadata) throws IOException
    {
        long fileLength = file.length();
        int  toRead     = (int) Math.max(0L, Math.min(Math.min(fileLength, byteBudget), Integer.MAX_VALUE - 16));

        try (InputStream input = new FileInputStream(file))
        {
            byte[] bytes = input.readNBytes(toRead);

            metadata.bytesRead = metadata.bytesRead + bytes.length;

            boolean truncated = fileLength > bytes.length;

            if (truncated)
            {
                metadata.truncated = true;
            }

            String text = new String(bytes, StandardCharsets.UTF_8);

            if (text.startsWith("﻿"))
            {
                text = text.substring(1);
            }

            return new BudgetedText(text, truncated);
        }
    }


    /**
     * Read a whole JSON file.  A file that is larger than the byte budget is not read, because part of a JSON
     * document cannot be parsed.
     *
     * @param file file to read
     * @param byteBudget the most bytes to read
     * @param metadata description of the file, updated with the bytes read and any problem
     * @return root of the document, or null if it was not read
     * @throws IOException the file could not be read
     */
    protected static JsonNode readJSON(File           file,
                                       long           byteBudget,
                                       FormatMetadata metadata) throws IOException
    {
        if (file.length() > byteBudget)
        {
            metadata.truncated = true;
            metadata.addNote(file.getName() + " is " + file.length() + " bytes, which is more than the byte budget of " + byteBudget + ", so it was not read.");

            return null;
        }

        BudgetedText text = readText(file, byteBudget, metadata);

        try
        {
            return OBJECT_MAPPER.readTree(text.text());
        }
        catch (IOException notJSON)
        {
            metadata.addNote(file.getName() + " is not valid JSON: " + firstLine(notJSON.getMessage()));

            return null;
        }
    }


    /**
     * Return the text of a JSON value, or null if it is missing.
     *
     * @param node parent node
     * @param fieldName name of the value
     * @return text
     */
    protected static String text(JsonNode node,
                                 String   fieldName)
    {
        if ((node == null) || (! node.has(fieldName)) || (node.get(fieldName).isNull()))
        {
            return null;
        }

        JsonNode value = node.get(fieldName);

        return value.isValueNode() ? value.asText() : value.toString();
    }


    /**
     * Return the first line of a message.
     *
     * @param message message
     * @return first line
     */
    protected static String firstLine(String message)
    {
        if (message == null)
        {
            return "";
        }

        int newLine = message.indexOf('\n');

        return (newLine < 0) ? message : message.substring(0, newLine);
    }
}
