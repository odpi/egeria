/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * STEPExtractor reads the header section of a STEP physical file (ISO 10303-21: .step, .stp or .p21).  It
 * reports the file description, the name, time stamp, author, organization and originating system, and the
 * schema named in FILE_SCHEMA with the application protocol that it identifies.  The data section is not read.
 */
public class STEPExtractor extends FormatExtractor
{
    private static final long MAX_HEADER_BYTES = 256 * 1024L;


    /**
     * Default constructor
     */
    public STEPExtractor()
    {
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public String getFormatName()
    {
        return "STEP";
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isManifest()
    {
        return false;
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public boolean accepts(File file)
    {
        String name = lowerCaseName(file);

        return (name.endsWith(".step")) || (name.endsWith(".stp")) || (name.endsWith(".p21"));
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public FormatMetadata extract(File file,
                                  long byteBudget) throws IOException
    {
        FormatMetadata metadata  = newMetadata(file);
        boolean        wholeFile = file.length() <= Math.min(byteBudget, MAX_HEADER_BYTES);
        String         text      = readText(file, Math.min(byteBudget, MAX_HEADER_BYTES), metadata).text();

        /*
         * Only the header is wanted, so stopping before the end of the file is not a truncation.
         */
        metadata.truncated = false;

        if (! text.stripLeading().startsWith("ISO-10303-21"))
        {
            return null;
        }

        int headerStart = text.indexOf("HEADER;");
        int headerEnd   = text.indexOf("ENDSEC;", Math.max(headerStart, 0));

        if (headerStart < 0)
        {
            metadata.addNote("The file has no HEADER section.");
            return metadata;
        }

        if (headerEnd < 0)
        {
            headerEnd = text.length();

            if (! wholeFile)
            {
                metadata.truncated = true;
                metadata.addNote("The HEADER section is longer than the " + Math.min(byteBudget, MAX_HEADER_BYTES) + " bytes read.");
            }
        }

        String header = removeComments(text.substring(headerStart + "HEADER;".length(), headerEnd));

        List<String> description = getParameters(header, "FILE_DESCRIPTION");
        List<String> fileName    = getParameters(header, "FILE_NAME");
        List<String> schema      = getParameters(header, "FILE_SCHEMA");

        if (! description.isEmpty())
        {
            metadata.description = FormatMetadata.shorten(description.get(0));
        }

        if (description.size() > 1)
        {
            metadata.addProperty("implementationLevel", description.get(1));
        }

        String[] fileNameProperties = {"name", "timeStamp", "author", "organization", "preprocessorVersion", "originatingSystem", "authorization"};

        for (int i = 0; (i < fileName.size()) && (i < fileNameProperties.length); i++)
        {
            metadata.addProperty(fileNameProperties[i], fileName.get(i));
        }

        if (! fileName.isEmpty())
        {
            metadata.title = fileName.get(0).isEmpty() ? null : fileName.get(0);
        }

        if (! schema.isEmpty())
        {
            metadata.formatVersion = schema.get(0);

            metadata.addProperty("fileSchema", schema.get(0));
            metadata.addProperty("applicationProtocol", getApplicationProtocol(schema.get(0)));
        }
        else
        {
            metadata.addNote("The header has no FILE_SCHEMA.");
        }

        return metadata;
    }


    /**
     * Return the application protocol that a schema name identifies.
     *
     * @param schemaNames the schema names from FILE_SCHEMA
     * @return application protocol, or null if the schema is not recognized
     */
    static String getApplicationProtocol(String schemaNames)
    {
        String schema = schemaNames.toUpperCase(Locale.ROOT);

        if (schema.contains("AP242") || schema.contains("MANAGED_MODEL_BASED_3D_ENGINEERING"))
        {
            return "AP242";
        }

        if (schema.contains("AP214") || schema.contains("AUTOMOTIVE_DESIGN"))
        {
            return "AP214";
        }

        if (schema.contains("AP209") || schema.contains("STRUCTURAL_ANALYSIS_DESIGN") || schema.contains("MULTIDISCIPLINARY_ANALYSIS_AND_DESIGN"))
        {
            return "AP209";
        }

        if (schema.contains("AP203") || schema.contains("CONFIG_CONTROL_DESIGN") || schema.contains("CONFIGURATION_CONTROLLED_3D_DESIGN"))
        {
            return "AP203";
        }

        if (schema.contains("AP238") || schema.contains("INTEGRATED_CNC_SCHEMA"))
        {
            return "AP238";
        }

        if (schema.contains("AP239") || schema.contains("PRODUCT_LIFE_CYCLE_SUPPORT"))
        {
            return "AP239";
        }

        if (schema.startsWith("IFC"))
        {
            return "IFC";
        }

        return null;
    }


    /**
     * Remove the comments from a header.
     *
     * @param header header text
     * @return header without comments
     */
    private static String removeComments(String header)
    {
        StringBuilder result = new StringBuilder();
        int           from   = 0;

        while (from < header.length())
        {
            int start = header.indexOf("/*", from);

            if (start < 0)
            {
                result.append(header.substring(from));
                break;
            }

            result.append(header, from, start);

            int end = header.indexOf("*/", start + 2);

            from = (end < 0) ? header.length() : end + 2;
        }

        return result.toString();
    }


    /**
     * Return the parameters of a header entity.  A parameter that is a list is returned as its values separated
     * by commas.
     *
     * @param header header text
     * @param entityName name of the entity
     * @return parameters
     */
    static List<String> getParameters(String header,
                                      String entityName)
    {
        List<String> parameters = new ArrayList<>();
        int          start      = header.indexOf(entityName);

        if (start < 0)
        {
            return parameters;
        }

        int position = header.indexOf('(', start);

        if (position < 0)
        {
            return parameters;
        }

        StringBuilder current  = new StringBuilder();
        int           depth    = 0;
        boolean       inString = false;

        for (int i = position; i < header.length(); i++)
        {
            char character = header.charAt(i);

            if (inString)
            {
                if (character == '\'')
                {
                    if ((i + 1 < header.length()) && (header.charAt(i + 1) == '\''))
                    {
                        current.append('\'');
                        i++;
                    }
                    else
                    {
                        inString = false;
                    }
                }
                else
                {
                    current.append(character);
                }
            }
            else if (character == '\'')
            {
                inString = true;
            }
            else if (character == '(')
            {
                depth++;
            }
            else if (character == ')')
            {
                depth--;

                if (depth == 0)
                {
                    parameters.add(current.toString().trim());
                    break;
                }
            }
            else if (character == ',')
            {
                if (depth == 1)
                {
                    parameters.add(current.toString().trim());
                    current.setLength(0);
                }
                else
                {
                    current.append(", ");
                }
            }
            else if ((! Character.isWhitespace(character)) && (character != '$'))
            {
                current.append(character);
            }
        }

        return parameters;
    }
}
