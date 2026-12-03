/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * ROCrateExtractor reads an RO-Crate metadata file (ro-crate-metadata.json).  It reports the root data set's
 * name, description, licence, publication date and authors, the parts that the crate declares, and the number
 * of entities of each type.
 */
public class ROCrateExtractor extends FormatExtractor
{
    /**
     * Default constructor
     */
    public ROCrateExtractor()
    {
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public String getFormatName()
    {
        return "RO-Crate";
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

        return (name.equals("ro-crate-metadata.json")) || (name.equals("ro-crate-metadata.jsonld"));
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public FormatMetadata extract(File file,
                                  long byteBudget) throws IOException
    {
        FormatMetadata metadata = newMetadata(file);
        JsonNode       root     = readJSON(file, byteBudget, metadata);

        if (root == null)
        {
            return metadata;
        }

        JsonNode graph = root.get("@graph");

        if ((graph == null) || (! graph.isArray()))
        {
            metadata.addNote("The file has no @graph, so it is not an RO-Crate metadata file.");
            return metadata;
        }

        Map<String, JsonNode> entities   = new HashMap<>();
        Map<String, Integer>  typeCounts = new TreeMap<>();

        for (JsonNode entity : graph)
        {
            String id = text(entity, "@id");

            if (id != null)
            {
                entities.put(id, entity);
            }

            for (String type : getValues(entity.get("@type")))
            {
                typeCounts.merge(type, 1, Integer::sum);
            }
        }

        for (Map.Entry<String, Integer> typeCount : typeCounts.entrySet())
        {
            metadata.addProperty("entityCount." + typeCount.getKey(), typeCount.getValue());
        }

        /*
         * The metadata descriptor is the entity for this file.  It names the root data set and the version of
         * the RO-Crate specification.
         */
        String   rootId     = "./";
        JsonNode descriptor = entities.get(file.getName());

        if (descriptor == null)
        {
            descriptor = entities.get("ro-crate-metadata.json");
        }

        if (descriptor != null)
        {
            List<String> about = getReferences(descriptor.get("about"));

            if (! about.isEmpty())
            {
                rootId = about.get(0);
            }

            List<String> conformsTo = getReferences(descriptor.get("conformsTo"));

            if (! conformsTo.isEmpty())
            {
                metadata.formatVersion = conformsTo.get(0);
            }
        }

        JsonNode rootDataSet = entities.get(rootId);

        if (rootDataSet == null)
        {
            metadata.addNote("The root data set " + rootId + " is not described in the file.");
            return metadata;
        }

        metadata.title       = text(rootDataSet, "name");
        metadata.description = FormatMetadata.shorten(text(rootDataSet, "description"));

        metadata.addProperty("datePublished", text(rootDataSet, "datePublished"));
        metadata.addProperty("identifier", text(rootDataSet, "identifier"));
        metadata.addProperty("version", text(rootDataSet, "version"));
        metadata.addProperty("license", String.join(", ", getNames(rootDataSet.get("license"), entities)));
        metadata.addProperty("author", String.join(", ", getNames(rootDataSet.get("author"), entities)));
        metadata.addProperty("publisher", String.join(", ", getNames(rootDataSet.get("publisher"), entities)));
        metadata.addProperty("keywords", String.join(", ", getValues(rootDataSet.get("keywords"))));

        for (String partId : getReferences(rootDataSet.get("hasPart")))
        {
            JsonNode part = entities.get(partId);

            if (part == null)
            {
                metadata.addMember(partId, null, null);
            }
            else
            {
                String type   = String.join(", ", getValues(part.get("@type")));
                String format = text(part, "encodingFormat");

                metadata.addMember(partId, (format == null) ? type : type + " (" + format + ")", (text(part, "name") != null) ? text(part, "name") : text(part, "description"));
            }
        }

        return metadata;
    }


    /**
     * Return the string values of a node that is a string or an array of strings.
     *
     * @param node node
     * @return values
     */
    private List<String> getValues(JsonNode node)
    {
        List<String> values = new ArrayList<>();

        if (node == null)
        {
            return values;
        }

        if (node.isArray())
        {
            for (JsonNode item : node)
            {
                if (item.isValueNode())
                {
                    values.add(item.asText());
                }
            }
        }
        else if (node.isValueNode())
        {
            values.add(node.asText());
        }

        return values;
    }


    /**
     * Return the identifiers that a node refers to.  A reference is an object with an @id, or a string.
     *
     * @param node node
     * @return identifiers
     */
    private List<String> getReferences(JsonNode node)
    {
        List<String> references = new ArrayList<>();

        if (node == null)
        {
            return references;
        }

        if (node.isArray())
        {
            for (JsonNode item : node)
            {
                references.addAll(getReferences(item));
            }
        }
        else if (node.isObject())
        {
            String id = text(node, "@id");

            if (id != null)
            {
                references.add(id);
            }
        }
        else if (node.isValueNode())
        {
            references.add(node.asText());
        }

        return references;
    }


    /**
     * Return the names of the entities that a node refers to.  The identifier is used when the entity is not
     * described in the file or has no name.
     *
     * @param node node
     * @param entities entities in the file, by identifier
     * @return names
     */
    private List<String> getNames(JsonNode              node,
                                  Map<String, JsonNode> entities)
    {
        List<String> names = new ArrayList<>();

        for (String reference : getReferences(node))
        {
            JsonNode entity = entities.get(reference);
            String   name   = (entity == null) ? null : text(entity, "name");

            names.add((name == null) ? reference : name);
        }

        return names;
    }
}
