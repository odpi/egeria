/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * FrictionlessExtractor reads a Frictionless data package descriptor (datapackage.json).  It reports the
 * package's name, title, version and licences, each resource, and the fields in the schema of each resource.
 */
public class FrictionlessExtractor extends FormatExtractor
{
    /**
     * Default constructor
     */
    public FrictionlessExtractor()
    {
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public String getFormatName()
    {
        return "Frictionless Data Package";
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
        return lowerCaseName(file).equals("datapackage.json");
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

        metadata.title         = (text(root, "title") != null) ? text(root, "title") : text(root, "name");
        metadata.description   = FormatMetadata.shorten(text(root, "description"));
        metadata.formatVersion = (text(root, "$schema") != null) ? text(root, "$schema") : text(root, "profile");

        metadata.addProperty("name", text(root, "name"));
        metadata.addProperty("id", text(root, "id"));
        metadata.addProperty("version", text(root, "version"));
        metadata.addProperty("created", text(root, "created"));
        metadata.addProperty("homepage", text(root, "homepage"));

        List<String> licenses = new ArrayList<>();

        if ((root.get("licenses") != null) && (root.get("licenses").isArray()))
        {
            for (JsonNode license : root.get("licenses"))
            {
                String name = (text(license, "name") != null) ? text(license, "name") : text(license, "title");

                if (name != null)
                {
                    licenses.add(name);
                }
            }
        }

        metadata.addProperty("license", String.join(", ", licenses));

        JsonNode resources = root.get("resources");

        if ((resources == null) || (! resources.isArray()))
        {
            metadata.addNote("The data package declares no resources.");
            return metadata;
        }

        for (JsonNode resource : resources)
        {
            String resourceName = text(resource, "name");
            String path         = text(resource, "path");
            String format       = (text(resource, "format") != null) ? text(resource, "format") : text(resource, "mediatype");

            metadata.addMember((path == null) ? resourceName : path,
                               format,
                               (text(resource, "title") != null) ? text(resource, "title") : resourceName);

            JsonNode schema = resource.get("schema");

            if ((schema != null) && (schema.isObject()))
            {
                if ((schema.get("fields") != null) && (schema.get("fields").isArray()))
                {
                    for (JsonNode field : schema.get("fields"))
                    {
                        metadata.addField(resourceName,
                                          text(field, "name"),
                                          text(field, "type"),
                                          text(field, "format"),
                                          (text(field, "description") != null) ? text(field, "description") : text(field, "title"));
                    }
                }

                if (resourceName != null)
                {
                    metadata.addProperty("primaryKey." + resourceName, text(schema, "primaryKey"));
                }
            }
            else if ((schema != null) && (schema.isTextual()) && (resourceName != null))
            {
                metadata.addProperty("schema." + resourceName, schema.asText());
            }
        }

        return metadata;
    }
}
