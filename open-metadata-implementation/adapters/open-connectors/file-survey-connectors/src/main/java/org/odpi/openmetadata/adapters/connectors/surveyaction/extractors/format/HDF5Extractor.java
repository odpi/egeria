/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.Set;

/**
 * HDF5Extractor reads the structure of an HDF5 file: its groups, its data sets with their datatype and shape,
 * and the simple attributes.  The data is never read.  HDF5 is the container for many scientific formats, so
 * this extractor also accepts NetCDF-4 (.nc), CGNS (.cgns), MED (.med) and MOAB (.h5m) files; a file with one
 * of these extensions that is not an HDF5 file is ignored.
 */
public class HDF5Extractor extends FormatExtractor
{
    private static final Set<String> EXTENSIONS = Set.of(".h5", ".hdf5", ".hdf", ".he5", ".nc", ".nc4", ".cgns", ".med", ".h5m");


    /**
     * Default constructor
     */
    public HDF5Extractor()
    {
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public String getFormatName()
    {
        return "HDF5";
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
        int    dot  = name.lastIndexOf('.');

        return (dot >= 0) && (EXTENSIONS.contains(name.substring(dot)));
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public FormatMetadata extract(File file,
                                  long byteBudget) throws IOException
    {
        FormatMetadata metadata = newMetadata(file);

        try (RandomAccessFile randomAccessFile = new RandomAccessFile(file, "r"))
        {
            HDF5HeaderReader reader = new HDF5HeaderReader(randomAccessFile, byteBudget, metadata);

            if (! reader.read())
            {
                return null;
            }
        }

        metadata.title = file.getName();

        return metadata;
    }
}
