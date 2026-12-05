/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import java.io.File;
import java.io.IOException;
import java.util.Map;

/**
 * KedroCatalogExtractor reads a Kedro data catalog (catalog.yml).  Each entry in the catalog names a data set,
 * the kind of data set and where it is stored.  Entries whose names start with an underscore are templates
 * for other entries and are only counted.
 */
public class KedroCatalogExtractor extends FormatExtractor
{
    /**
     * Default constructor
     */
    public KedroCatalogExtractor()
    {
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public String getFormatName()
    {
        return "Kedro Data Catalog";
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public boolean isManifest()
    {
        return true;
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public boolean accepts(File file)
    {
        String name = lowerCaseName(file);

        return (name.startsWith("catalog")) && ((name.endsWith(".yml")) || (name.endsWith(".yaml")));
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

        if (text.truncated())
        {
            metadata.addNote(file.getName() + " is larger than the byte budget; only the start of it was read.");
        }

        Object document = SimpleYamlReader.parse(text.text());

        if (! (document instanceof Map<?, ?> root))
        {
            metadata.addNote(file.getName() + " does not hold a YAML mapping.");
            return metadata;
        }

        int templateCount = 0;
        int dataSetCount  = 0;

        for (Map.Entry<?, ?> entry : root.entrySet())
        {
            String entryName = String.valueOf(entry.getKey());

            if (entryName.startsWith("_"))
            {
                templateCount++;
                continue;
            }

            if (entry.getValue() instanceof Map<?, ?> dataSet)
            {
                /*
                 * A catalog entry has a type.  A file with entries that have none is some other YAML file
                 * whose name starts with "catalog".
                 */
                if (dataSet.get("type") == null)
                {
                    continue;
                }

                dataSetCount++;

                Object location = dataSet.get("filepath");

                if (location == null)
                {
                    location = (dataSet.get("path") != null) ? dataSet.get("path") : dataSet.get("table_name");
                }

                metadata.addMember((location == null) ? entryName : location.toString(),
                                   String.valueOf(dataSet.get("type")),
                                   entryName);
            }
        }

        if (dataSetCount == 0)
        {
            return null;
        }

        metadata.addProperty("dataSetCount", dataSetCount);
        metadata.addProperty("templateCount", templateCount);

        return metadata;
    }
}
