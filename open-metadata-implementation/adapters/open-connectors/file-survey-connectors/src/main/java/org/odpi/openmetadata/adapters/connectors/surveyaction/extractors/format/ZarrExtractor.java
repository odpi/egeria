/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * ZarrExtractor reads the metadata files of a Zarr store: zarr.json (version 3), and .zgroup, .zarray, .zattrs
 * and .zmetadata (version 2).  It reports the format version, the shape, data type and chunking of each array,
 * and the attributes.  The chunks are not read.  For a group, the arrays in the directories beneath it are
 * listed from their own metadata files.
 */
public class ZarrExtractor extends FormatExtractor
{
    private static final List<String> V2_FILE_PREFERENCE = List.of(".zmetadata", ".zgroup", ".zarray");

    private static final Set<String> METADATA_FILE_NAMES = Set.of("zarr.json", ".zgroup", ".zarray", ".zattrs", ".zmetadata");

    private static final int MAX_NESTED_DEPTH  = 3;
    private static final int MAX_NESTED_ARRAYS = 60;


    /**
     * Default constructor
     */
    public ZarrExtractor()
    {
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public String getFormatName()
    {
        return "Zarr";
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
    public boolean describesDirectory()
    {
        return true;
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public boolean accepts(File file)
    {
        return METADATA_FILE_NAMES.contains(lowerCaseName(file));
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public FormatMetadata extract(File file,
                                  long byteBudget) throws IOException
    {
        /*
         * A version 2 store spreads its description over several files.  Whichever of them is supplied, the
         * directory is described from the one that says the most: the consolidated metadata if there is any,
         * otherwise the group or array file, with the attributes from the .zattrs file beside it.
         */
        File attributesFile = null;

        if (! lowerCaseName(file).equals("zarr.json"))
        {
            for (String preferredName : V2_FILE_PREFERENCE)
            {
                File preferredFile = new File(file.getParentFile(), preferredName);

                if (preferredFile.isFile())
                {
                    file = preferredFile;
                    break;
                }
            }

            if (! lowerCaseName(file).equals(".zmetadata"))
            {
                attributesFile = new File(file.getParentFile(), ".zattrs");
            }
        }

        FormatMetadata metadata = newMetadata(file);
        JsonNode       root     = readJSON(file, byteBudget, metadata);

        if (root == null)
        {
            return metadata;
        }

        String  name    = lowerCaseName(file);
        boolean isGroup = false;

        if ((attributesFile != null) && (attributesFile.isFile()) && (! attributesFile.equals(file)))
        {
            addAttributes(metadata, readJSON(attributesFile, byteBudget, metadata));
        }

        metadata.formatVersion = text(root, "zarr_format");

        switch (name)
        {
            case "zarr.json" ->
            {
                String nodeType = text(root, "node_type");

                metadata.addProperty("nodeType", nodeType);
                addAttributes(metadata, root.get("attributes"));

                if ("array".equals(nodeType))
                {
                    metadata.addField(null, file.getParentFile().getName(), text(root, "data_type"), describeV3Shape(root), describeV3Codecs(root));
                }
                else
                {
                    isGroup = true;
                }

                /*
                 * Consolidated metadata describes every node beneath a group in the group's own file.
                 */
                JsonNode consolidated = (root.get("consolidated_metadata") == null) ? null : root.get("consolidated_metadata").get("metadata");

                if ((consolidated != null) && (consolidated.isObject()))
                {
                    isGroup = false;

                    for (Map.Entry<String, JsonNode> node : consolidated.properties())
                    {
                        if ("array".equals(text(node.getValue(), "node_type")))
                        {
                            metadata.addField(parentOf(node.getKey()), lastOf(node.getKey()), text(node.getValue(), "data_type"), describeV3Shape(node.getValue()), describeV3Codecs(node.getValue()));
                        }
                    }

                    metadata.addProperty("consolidatedMetadata", "true");
                }
            }
            case ".zarray" -> metadata.addField(null, file.getParentFile().getName(), text(root, "dtype"), describeV2Shape(root), describeV2Compressor(root));
            case ".zgroup" -> isGroup = true;
            case ".zattrs" -> addAttributes(metadata, root);
            case ".zmetadata" ->
            {
                metadata.formatVersion = null;
                metadata.addProperty("consolidatedMetadata", "true");
                metadata.addProperty("consolidatedFormat", text(root, "zarr_consolidated_format"));

                JsonNode nodes = root.get("metadata");

                if ((nodes != null) && (nodes.isObject()))
                {
                    for (Map.Entry<String, JsonNode> entry : nodes.properties())
                    {
                        String key = entry.getKey();

                        if (key.endsWith(".zarray"))
                        {
                            String arrayPath = key.equals(".zarray") ? "" : key.substring(0, key.length() - "/.zarray".length());

                            metadata.addField(parentOf(arrayPath), arrayPath.isEmpty() ? file.getParentFile().getName() : lastOf(arrayPath), text(entry.getValue(), "dtype"), describeV2Shape(entry.getValue()), describeV2Compressor(entry.getValue()));
                        }
                        else if (key.equals(".zattrs"))
                        {
                            addAttributes(metadata, entry.getValue());
                        }
                        else if (key.equals(".zgroup"))
                        {
                            metadata.formatVersion = text(entry.getValue(), "zarr_format");
                        }
                    }
                }
            }
            default -> { }
        }

        if (isGroup)
        {
            addNestedArrays(file.getParentFile(), "", 1, byteBudget, metadata);
        }

        return metadata;
    }


    /**
     * List the arrays in the directories beneath a group, from their own metadata files.
     *
     * @param directory directory of the group
     * @param path path of the directory beneath the store
     * @param depth depth of the directory
     * @param byteBudget the most bytes to read from each file
     * @param metadata description being built
     * @throws IOException a file could not be read
     */
    private void addNestedArrays(File           directory,
                                 String         path,
                                 int            depth,
                                 long           byteBudget,
                                 FormatMetadata metadata) throws IOException
    {
        File[] children = directory.listFiles(File::isDirectory);

        if (children == null)
        {
            return;
        }

        Arrays.sort(children);

        for (File child : children)
        {
            if (metadata.fieldCount >= MAX_NESTED_ARRAYS)
            {
                metadata.addNote("Only the first " + MAX_NESTED_ARRAYS + " arrays beneath the group are listed.");
                return;
            }

            String childPath = path.isEmpty() ? child.getName() : path + "/" + child.getName();
            File   v3File    = new File(child, "zarr.json");
            File   v2Array   = new File(child, ".zarray");

            if (v2Array.isFile())
            {
                JsonNode array = readJSON(v2Array, byteBudget, metadata);

                if (array != null)
                {
                    metadata.addField(path.isEmpty() ? null : path, child.getName(), text(array, "dtype"), describeV2Shape(array), describeV2Compressor(array));
                }
            }
            else if (v3File.isFile())
            {
                JsonNode node = readJSON(v3File, byteBudget, metadata);

                if ((node != null) && ("array".equals(text(node, "node_type"))))
                {
                    metadata.addField(path.isEmpty() ? null : path, child.getName(), text(node, "data_type"), describeV3Shape(node), describeV3Codecs(node));
                }
                else if ((node != null) && (depth < MAX_NESTED_DEPTH))
                {
                    addNestedArrays(child, childPath, depth + 1, byteBudget, metadata);
                }
            }
            else if ((new File(child, ".zgroup").isFile()) && (depth < MAX_NESTED_DEPTH))
            {
                addNestedArrays(child, childPath, depth + 1, byteBudget, metadata);
            }
        }
    }


    /**
     * Record the attributes of a group or array.
     *
     * @param metadata description being built
     * @param attributes attributes object
     */
    private void addAttributes(FormatMetadata metadata,
                               JsonNode       attributes)
    {
        if ((attributes == null) || (! attributes.isObject()))
        {
            return;
        }

        for (Map.Entry<String, JsonNode> entry : attributes.properties())
        {
            metadata.addProperty("attribute." + entry.getKey(), entry.getValue().isValueNode() ? entry.getValue().asText() : entry.getValue().toString());
        }
    }


    /**
     * Describe the shape and chunking of a version 3 array.
     *
     * @param array array metadata
     * @return description
     */
    private String describeV3Shape(JsonNode array)
    {
        List<String> parts = new ArrayList<>();

        if (array.get("shape") != null)
        {
            parts.add("shape=" + array.get("shape"));
        }

        JsonNode chunkGrid = array.get("chunk_grid");

        if ((chunkGrid != null) && (chunkGrid.get("configuration") != null) && (chunkGrid.get("configuration").get("chunk_shape") != null))
        {
            parts.add("chunks=" + chunkGrid.get("configuration").get("chunk_shape"));
        }

        if (array.get("dimension_names") != null)
        {
            parts.add("dimensions=" + array.get("dimension_names"));
        }

        return parts.isEmpty() ? null : String.join(" ", parts);
    }


    /**
     * Name the codecs of a version 3 array.
     *
     * @param array array metadata
     * @return description
     */
    private String describeV3Codecs(JsonNode array)
    {
        JsonNode codecs = array.get("codecs");

        if ((codecs == null) || (! codecs.isArray()))
        {
            return null;
        }

        List<String> names = new ArrayList<>();

        for (JsonNode codec : codecs)
        {
            if (text(codec, "name") != null)
            {
                names.add(text(codec, "name"));
            }
        }

        return names.isEmpty() ? null : "codecs=" + String.join(",", names);
    }


    /**
     * Describe the shape and chunking of a version 2 array.
     *
     * @param array array metadata
     * @return description
     */
    private String describeV2Shape(JsonNode array)
    {
        List<String> parts = new ArrayList<>();

        if (array.get("shape") != null)
        {
            parts.add("shape=" + array.get("shape"));
        }

        if (array.get("chunks") != null)
        {
            parts.add("chunks=" + array.get("chunks"));
        }

        if (text(array, "order") != null)
        {
            parts.add("order=" + text(array, "order"));
        }

        return parts.isEmpty() ? null : String.join(" ", parts);
    }


    /**
     * Name the compressor of a version 2 array.
     *
     * @param array array metadata
     * @return description
     */
    private String describeV2Compressor(JsonNode array)
    {
        JsonNode compressor = array.get("compressor");

        if ((compressor == null) || (compressor.isNull()))
        {
            return null;
        }

        return "compressor=" + text(compressor, "id");
    }


    /**
     * Return the path above the last name in a path, or null if there is none.
     *
     * @param path path
     * @return parent path
     */
    private String parentOf(String path)
    {
        int separator = path.lastIndexOf('/');

        return (separator < 0) ? null : path.substring(0, separator);
    }


    /**
     * Return the last name in a path.
     *
     * @param path path
     * @return name
     */
    private String lastOf(String path)
    {
        int separator = path.lastIndexOf('/');

        return (separator < 0) ? path : path.substring(separator + 1);
    }
}
