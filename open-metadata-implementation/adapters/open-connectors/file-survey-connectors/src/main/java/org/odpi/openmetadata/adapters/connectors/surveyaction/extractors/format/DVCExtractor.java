/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * DVCExtractor reads the files that DVC (Data Version Control) keeps beside the data: dvc.yaml (the stages
 * of a pipeline, with their commands, dependencies and outputs), dvc.lock (the same with the hash of each
 * file) and the .dvc file written for a file or directory that DVC tracks.
 */
public class DVCExtractor extends FormatExtractor
{
    /**
     * Default constructor
     */
    public DVCExtractor()
    {
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public String getFormatName()
    {
        return "DVC";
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

        return (name.equals("dvc.yaml")) || (name.equals("dvc.lock")) || ((name.endsWith(".dvc")) && (name.length() > 4));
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

        metadata.addProperty("schema", root.get("schema"));

        /*
         * A .dvc file lists the tracked outputs (and, for an import, where they came from) at the top level.
         */
        addEntries(metadata, root.get("outs"), "output", null);
        addEntries(metadata, root.get("deps"), "dependency", null);

        if (root.get("stages") instanceof Map<?, ?> stages)
        {
            metadata.addProperty("stageCount", stages.size());

            for (Map.Entry<?, ?> stageEntry : stages.entrySet())
            {
                String stageName = String.valueOf(stageEntry.getKey());

                if (stageEntry.getValue() instanceof Map<?, ?> stage)
                {
                    metadata.addProperty("stage." + stageName + ".cmd", describe(stage.get("cmd")));
                    metadata.addProperty("stage." + stageName + ".wdir", stage.get("wdir"));

                    addEntries(metadata, stage.get("deps"), "dependency", stageName);
                    addEntries(metadata, stage.get("outs"), "output", stageName);
                    addEntries(metadata, stage.get("metrics"), "metrics", stageName);
                    addEntries(metadata, stage.get("plots"), "plots", stageName);

                    if (stage.get("params") instanceof List<?> params)
                    {
                        metadata.addProperty("stage." + stageName + ".params", describe(params));
                    }
                    else if (stage.get("params") instanceof Map<?, ?> params)
                    {
                        metadata.addProperty("stage." + stageName + ".params", String.join(", ", params.keySet().stream().map(String::valueOf).toList()));
                    }
                }
            }
        }

        return metadata;
    }


    /**
     * Record the files listed for a stage.  Each entry is a path, or a mapping with a path (and in dvc.lock and
     * .dvc files, a hash and size), or a mapping from a path to its options.
     *
     * @param metadata description of the file
     * @param entries list from the file
     * @param type kind of entry
     * @param stageName name of the stage (null for a .dvc file)
     */
    private void addEntries(FormatMetadata metadata,
                            Object         entries,
                            String         type,
                            String         stageName)
    {
        if (! (entries instanceof List<?> list))
        {
            return;
        }

        String description = (stageName == null) ? null : "stage " + stageName;

        for (Object entry : list)
        {
            if (entry instanceof Map<?, ?> entryMap)
            {
                if (entryMap.get("path") != null)
                {
                    StringBuilder details = new StringBuilder((description == null) ? "" : description);

                    for (String key : List.of("md5", "hash", "size", "nfiles"))
                    {
                        if (entryMap.get(key) != null)
                        {
                            details.append(details.isEmpty() ? "" : "; ").append(key).append("=").append(entryMap.get(key));
                        }
                    }

                    metadata.addMember(String.valueOf(entryMap.get("path")), type, details.isEmpty() ? null : details.toString());
                }
                else
                {
                    for (Object path : entryMap.keySet())
                    {
                        metadata.addMember(String.valueOf(path), type, description);
                    }
                }
            }
            else if (entry != null)
            {
                metadata.addMember(entry.toString(), type, description);
            }
        }
    }


    /**
     * Describe a value that may be a string or a list of strings.
     *
     * @param value value
     * @return text
     */
    private String describe(Object value)
    {
        if (value instanceof List<?> list)
        {
            return String.join("; ", list.stream().map(String::valueOf).toList());
        }

        return (value == null) ? null : value.toString();
    }
}
