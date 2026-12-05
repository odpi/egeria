/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * CalculiXDeckExtractor reads the keywords of a CalculiX (or Abaqus) input deck (.inp).  It reports the
 * heading, how many times each keyword is used, the materials, element types and analysis procedures, and the
 * files that the deck includes.  The lines of data beneath each keyword (nodes, elements and so on) are not
 * interpreted.
 */
public class CalculiXDeckExtractor extends FormatExtractor
{
    private static final Set<String> PROCEDURES = Set.of("STATIC", "DYNAMIC", "FREQUENCY", "BUCKLE", "HEAT TRANSFER",
                                                         "COUPLED TEMPERATURE-DISPLACEMENT", "UNCOUPLED TEMPERATURE-DISPLACEMENT",
                                                         "MODAL DYNAMIC", "STEADY STATE DYNAMICS", "COMPLEX FREQUENCY",
                                                         "VISCO", "ELECTROMAGNETICS", "CFD", "GREEN", "SENSITIVITY");


    /**
     * Default constructor
     */
    public CalculiXDeckExtractor()
    {
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public String getFormatName()
    {
        return "CalculiX Input Deck";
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
        return lowerCaseName(file).endsWith(".inp");
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public FormatMetadata extract(File file,
                                  long byteBudget) throws IOException
    {
        FormatMetadata       metadata      = newMetadata(file);
        Map<String, Integer> keywordCounts = new TreeMap<>();
        Set<String>          materials     = new LinkedHashSet<>();
        Set<String>          elementTypes  = new LinkedHashSet<>();
        Set<String>          procedures    = new LinkedHashSet<>();

        boolean headingNext = false;
        long    bytesRead   = 0L;

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.ISO_8859_1)))
        {
            String line = reader.readLine();

            while (line != null)
            {
                if (bytesRead + line.length() + 1 > byteBudget)
                {
                    metadata.truncated = true;
                    metadata.addNote(file.getName() + " is larger than the byte budget; the keyword counts cover only the start of it.");
                    break;
                }

                if ((line.startsWith("*")) && (! line.startsWith("**")))
                {
                    headingNext = false;

                    String[] parts   = line.substring(1).split(",");
                    String   keyword = parts[0].trim().toUpperCase(Locale.ROOT);

                    if (! keyword.isEmpty())
                    {
                        keywordCounts.merge(keyword, 1, Integer::sum);

                        switch (keyword)
                        {
                            case "HEADING"  -> headingNext = true;
                            case "MATERIAL" -> addParameter(parts, "NAME", materials);
                            case "ELEMENT"  -> addParameter(parts, "TYPE", elementTypes);
                            case "INCLUDE"  ->
                            {
                                Set<String> included = new LinkedHashSet<>();

                                addParameter(parts, "INPUT", included);

                                for (String includedFile : included)
                                {
                                    metadata.addMember(includedFile, "include", null);
                                }
                            }
                            default ->
                            {
                                if (PROCEDURES.contains(keyword))
                                {
                                    procedures.add(keyword);
                                }
                            }
                        }
                    }
                }
                else if ((headingNext) && (! line.startsWith("**")) && (! line.isBlank()))
                {
                    metadata.title = FormatMetadata.shorten(line);
                    headingNext    = false;
                }

                bytesRead = bytesRead + line.length() + 1;
                line      = reader.readLine();
            }
        }

        metadata.bytesRead = Math.min(bytesRead, file.length());

        if (keywordCounts.isEmpty())
        {
            return null;
        }

        metadata.addProperty("materials", String.join(", ", materials));
        metadata.addProperty("elementTypes", String.join(", ", elementTypes));
        metadata.addProperty("procedures", String.join(", ", procedures));

        for (Map.Entry<String, Integer> keywordCount : keywordCounts.entrySet())
        {
            metadata.addProperty("keywordCount." + keywordCount.getKey(), keywordCount.getValue());
        }

        return metadata;
    }


    /**
     * Add the value of a parameter on a keyword line.
     *
     * @param parts keyword line split at its commas
     * @param parameterName name of the parameter
     * @param values values found so far
     */
    private void addParameter(String[]    parts,
                              String      parameterName,
                              Set<String> values)
    {
        for (int i = 1; i < parts.length; i++)
        {
            int separator = parts[i].indexOf('=');

            if ((separator > 0) && (parts[i].substring(0, separator).trim().equalsIgnoreCase(parameterName)))
            {
                String value = parts[i].substring(separator + 1).trim();

                if (! value.isEmpty())
                {
                    values.add(value);
                }
            }
        }
    }
}
