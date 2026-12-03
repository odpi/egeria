/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * FormatExtractors is the list of the format extractors.  It finds the extractor for a file and runs it.
 */
public class FormatExtractors
{
    private static final List<FormatExtractor> EXTRACTORS = List.of(new ROCrateExtractor(),
                                                                    new FrictionlessExtractor(),
                                                                    new DVCExtractor(),
                                                                    new KedroCatalogExtractor(),
                                                                    new DefineXMLExtractor(),
                                                                    new ZarrExtractor(),
                                                                    new HDF5Extractor(),
                                                                    new XDMFExtractor(),
                                                                    new STEPExtractor(),
                                                                    new OpenFOAMDictionaryExtractor(),
                                                                    new CalculiXDeckExtractor(),
                                                                    new KPIValuesExtractor());

    /*
     * The most directories that findFiles looks in.
     */
    private static final int MAX_DIRECTORIES = 100;


    /**
     * Private constructor - the methods are static.
     */
    private FormatExtractors()
    {
    }


    /**
     * Return the extractors.
     *
     * @return list
     */
    public static List<FormatExtractor> getExtractors()
    {
        return EXTRACTORS;
    }


    /**
     * Is there an extractor for a file with this name?  Only the name is looked at.
     *
     * @param file file
     * @return boolean
     */
    public static boolean accepts(File file)
    {
        for (FormatExtractor extractor : EXTRACTORS)
        {
            if (extractor.accepts(file))
            {
                return true;
            }
        }

        return false;
    }


    /**
     * Find the files in a directory that an extractor can describe.  The files in the directory itself come
     * first, then those in the directories beneath it, each in name order, so the same directory always gives
     * the same list.  Where an extractor describes a whole directory (a Zarr store), only its first file is
     * returned.
     *
     * @param directory directory to look in
     * @param maxDepth number of levels of directory beneath it to look in
     * @param maxFiles the most files to return
     * @return files
     */
    public static List<File> findFiles(File directory,
                                       int  maxDepth,
                                       int  maxFiles)
    {
        List<File>  files            = new ArrayList<>();
        Set<String> directoryFormats = new HashSet<>();
        List<File>  level            = new ArrayList<>();
        int         directoryCount   = 0;

        level.add(directory);

        for (int depth = 0; (depth <= maxDepth) && (! level.isEmpty()); depth++)
        {
            List<File> nextLevel = new ArrayList<>();

            for (File levelDirectory : level)
            {
                File[] children = levelDirectory.listFiles();

                directoryCount++;

                if ((children == null) || (directoryCount > MAX_DIRECTORIES))
                {
                    continue;
                }

                Arrays.sort(children, Comparator.comparing(File::getName));

                for (File child : children)
                {
                    if (Files.isSymbolicLink(child.toPath()))
                    {
                        continue;
                    }

                    if (child.isDirectory())
                    {
                        nextLevel.add(child);
                    }
                    else if (child.isFile())
                    {
                        FormatExtractor extractor = find(child);

                        if (extractor == null)
                        {
                            continue;
                        }

                        if ((extractor.describesDirectory()) && (! directoryFormats.add(extractor.getFormatName())))
                        {
                            continue;
                        }

                        files.add(child);

                        if (files.size() >= maxFiles)
                        {
                            return files;
                        }
                    }
                }
            }

            level = nextLevel;
        }

        return files;
    }


    /**
     * Return the first extractor that accepts the name of a file.
     *
     * @param file file
     * @return extractor or null
     */
    public static FormatExtractor find(File file)
    {
        for (FormatExtractor extractor : EXTRACTORS)
        {
            if (extractor.accepts(file))
            {
                return extractor;
            }
        }

        return null;
    }


    /**
     * Describe a file using the first extractor that recognizes it.  A file that cannot be read, or that is
     * malformed, is described with a note that says so: this method does not throw an exception.
     *
     * @param file file
     * @param byteBudget maximum number of bytes to read
     * @return description, or null if the file is not in a format that an extractor knows
     */
    public static FormatMetadata extract(File file,
                                         long byteBudget)
    {
        if ((file == null) || (! file.isFile()) || (! file.canRead()))
        {
            return null;
        }

        for (FormatExtractor extractor : EXTRACTORS)
        {
            if (extractor.accepts(file))
            {
                try
                {
                    FormatMetadata metadata = extractor.extract(file, byteBudget);

                    if (metadata != null)
                    {
                        return metadata;
                    }
                }
                catch (Exception notRead)
                {
                    FormatMetadata metadata = extractor.newMetadata(file);

                    metadata.truncated = true;
                    metadata.addNote(file.getName() + " was not read as " + extractor.getFormatName() + ": " + FormatExtractor.firstLine(notRead.getMessage() == null ? notRead.getClass().getSimpleName() : notRead.getMessage()));

                    return metadata;
                }
            }
        }

        return null;
    }
}
