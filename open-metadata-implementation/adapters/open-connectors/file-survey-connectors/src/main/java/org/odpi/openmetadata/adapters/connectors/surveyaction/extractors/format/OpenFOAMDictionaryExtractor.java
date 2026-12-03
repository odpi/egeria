/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * OpenFOAMDictionaryExtractor reads an OpenFOAM dictionary: one of the well-known files in the system and
 * constant directories of a case (controlDict, fvSchemes, fvSolution, blockMeshDict, decomposeParDict and the
 * property files).  It reports the FoamFile header, the top-level settings and the settings one level inside
 * each sub-dictionary.  Lists (such as the vertices of a mesh) are not reported.
 */
public class OpenFOAMDictionaryExtractor extends FormatExtractor
{
    private static final Set<String> DICTIONARY_NAMES = Set.of("controldict", "fvschemes", "fvsolution", "blockmeshdict",
                                                               "decomposepardict", "snappyhexmeshdict", "setfieldsdict",
                                                               "transportproperties", "turbulenceproperties",
                                                               "thermophysicalproperties", "momentumtransport",
                                                               "physicalproperties", "g");

    private record Token(String text, boolean quoted) {}


    /**
     * Default constructor
     */
    public OpenFOAMDictionaryExtractor()
    {
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public String getFormatName()
    {
        return "OpenFOAM Dictionary";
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
        return DICTIONARY_NAMES.contains(lowerCaseName(file));
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public FormatMetadata extract(File file,
                                  long byteBudget) throws IOException
    {
        FormatMetadata metadata = newMetadata(file);
        BudgetedText   text     = readText(file, byteBudget, metadata);

        if (! text.text().contains("FoamFile"))
        {
            return null;
        }

        if (text.truncated())
        {
            metadata.addNote(file.getName() + " is larger than the byte budget; only the start of it was read.");
        }

        List<Token> tokens = tokenize(text.text());

        metadata.title = file.getName();

        readEntries(tokens, 0, "", 0, metadata);

        metadata.formatVersion = metadata.properties.remove("FoamFile.version");

        return metadata;
    }


    /**
     * Read the entries of a dictionary.  An entry is a keyword followed by a value and a semicolon, or a
     * keyword followed by a sub-dictionary in braces.
     *
     * @param tokens tokens of the file
     * @param start position of the first token of the dictionary
     * @param prefix name of the dictionary, with a dot, or an empty string at the top level
     * @param depth depth of the dictionary
     * @param metadata description being built
     * @return position after the dictionary
     */
    private int readEntries(List<Token>    tokens,
                            int            start,
                            String         prefix,
                            int            depth,
                            FormatMetadata metadata)
    {
        int position = start;

        while (position < tokens.size())
        {
            Token keyword = tokens.get(position);

            if ((! keyword.quoted()) && (keyword.text().equals("}")))
            {
                return position + 1;
            }

            if ((! keyword.quoted()) && ((keyword.text().equals(";")) || (keyword.text().equals("{")) || (keyword.text().equals("(")) || (keyword.text().equals(")"))))
            {
                position++;
                continue;
            }

            position++;

            if (position >= tokens.size())
            {
                break;
            }

            Token next = tokens.get(position);

            if ((! next.quoted()) && (next.text().equals("{")))
            {
                if (depth == 0)
                {
                    position = readEntries(tokens, position + 1, prefix + keyword.text() + ".", depth + 1, metadata);
                }
                else
                {
                    position = skipBlock(tokens, position + 1, "{", "}");
                }

                continue;
            }

            /*
             * Gather the value up to the semicolon.  A list in parentheses is counted but not reported.
             */
            List<String> values   = new ArrayList<>();
            boolean      hasList  = false;

            while (position < tokens.size())
            {
                Token value = tokens.get(position);

                if ((! value.quoted()) && (value.text().equals(";")))
                {
                    position++;
                    break;
                }

                if ((! value.quoted()) && (value.text().equals("}")))
                {
                    break;
                }

                if ((! value.quoted()) && (value.text().equals("(")))
                {
                    hasList  = true;
                    position = skipBlock(tokens, position + 1, "(", ")");
                    continue;
                }

                if ((! value.quoted()) && (value.text().equals("{")))
                {
                    position = skipBlock(tokens, position + 1, "{", "}");
                    continue;
                }

                values.add(value.text());
                position++;
            }

            if ((! values.isEmpty()) && (! hasList))
            {
                metadata.addProperty(prefix + keyword.text(), String.join(" ", values));
            }
            else if (hasList)
            {
                metadata.addProperty(prefix + keyword.text(), values.isEmpty() ? "(list)" : String.join(" ", values) + " (list)");
            }
        }

        return position;
    }


    /**
     * Step over a block.
     *
     * @param tokens tokens of the file
     * @param start position after the opening token
     * @param open opening token
     * @param close closing token
     * @return position after the closing token
     */
    private int skipBlock(List<Token> tokens,
                          int         start,
                          String      open,
                          String      close)
    {
        int depth    = 1;
        int position = start;

        while ((position < tokens.size()) && (depth > 0))
        {
            Token token = tokens.get(position);

            if (! token.quoted())
            {
                if (token.text().equals(open))
                {
                    depth++;
                }
                else if (token.text().equals(close))
                {
                    depth--;
                }
            }

            position++;
        }

        return position;
    }


    /**
     * Split a dictionary into words, quoted strings and punctuation, without its comments.
     *
     * @param text text of the file
     * @return tokens
     */
    private List<Token> tokenize(String text)
    {
        List<Token>   tokens  = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int           i       = 0;

        while (i < text.length())
        {
            char character = text.charAt(i);

            if ((character == '/') && (i + 1 < text.length()) && (text.charAt(i + 1) == '/'))
            {
                flush(tokens, current);

                while ((i < text.length()) && (text.charAt(i) != '\n'))
                {
                    i++;
                }
            }
            else if ((character == '/') && (i + 1 < text.length()) && (text.charAt(i + 1) == '*'))
            {
                flush(tokens, current);

                int end = text.indexOf("*/", i + 2);

                i = (end < 0) ? text.length() : end + 2;
            }
            else if (character == '"')
            {
                flush(tokens, current);

                int end = text.indexOf('"', i + 1);

                if (end < 0)
                {
                    end = text.length();
                }

                tokens.add(new Token(text.substring(i + 1, end), true));

                i = end + 1;
            }
            else if ((character == '{') || (character == '}') || (character == '(') || (character == ')') || (character == ';'))
            {
                flush(tokens, current);
                tokens.add(new Token(String.valueOf(character), false));
                i++;
            }
            else if (Character.isWhitespace(character))
            {
                flush(tokens, current);
                i++;
            }
            else
            {
                current.append(character);
                i++;
            }
        }

        flush(tokens, current);

        return tokens;
    }


    /**
     * Add the word being built to the tokens.
     *
     * @param tokens tokens
     * @param current word being built
     */
    private void flush(List<Token>   tokens,
                       StringBuilder current)
    {
        if (! current.isEmpty())
        {
            tokens.add(new Token(current.toString(), false));
            current.setLength(0);
        }
    }
}
