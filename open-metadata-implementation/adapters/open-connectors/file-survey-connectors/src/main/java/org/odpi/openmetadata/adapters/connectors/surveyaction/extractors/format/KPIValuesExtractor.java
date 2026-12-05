/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * KPIValuesExtractor reads a JSON file of key performance indicators - the handful of named results that a
 * simulation run, experiment or pipeline writes beside its data.  Each value is reported as the property
 * <code>value.NAME</code> and its unit, if the file gives one, as <code>unit.NAME</code>, so that the values
 * can be checked against a data contract without opening the file again.
 * <p>
 * The file may give each value directly (<code>"maxShear": 12.2</code>), as an object with a value and a unit
 * (<code>"maxShear": {"value": 12.2, "unit": "Pa"}</code>), or as a list of objects that each have a name, a
 * value and a unit.  Values nested in other objects are named with the path to them (<code>inlet.pressure</code>).
 */
public class KPIValuesExtractor extends FormatExtractor
{
    /**
     * Prefix of the property that holds a value.
     */
    public static final String VALUE_PREFIX = "value.";

    /**
     * Prefix of the property that holds the unit of a value.
     */
    public static final String UNIT_PREFIX = "unit.";

    private static final List<String> LIST_NAMES  = List.of("kpis", "kpi", "metrics", "values", "results");
    private static final List<String> NAME_NAMES  = List.of("name", "id", "key", "kpi", "metric");
    private static final List<String> UNIT_NAMES  = List.of("unit", "units", "uom");

    private static final int MAX_VALUES = 50;
    private static final int MAX_DEPTH  = 4;


    /**
     * Default constructor
     */
    public KPIValuesExtractor()
    {
    }


    /**
     * {@inheritDoc}
     */
    @Override
    public String getFormatName()
    {
        return "KPI Values";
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

        return (name.equals("kpis.json")) || (name.equals("kpi.json")) || (name.endsWith(".kpis.json")) || (name.endsWith(".kpi.json"));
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

        int[] valueCount = new int[]{0};

        if (root.isArray())
        {
            this.addListedValues(root, metadata, valueCount);
        }
        else if (root.isObject())
        {
            metadata.title       = text(root, "title");
            metadata.description = FormatMetadata.shorten(text(root, "description"));

            this.addValues(null, root, 1, metadata, valueCount);
        }

        if (valueCount[0] == 0)
        {
            metadata.addNote("The file does not give any values.");
        }
        else if (valueCount[0] > MAX_VALUES)
        {
            metadata.addNote("Only the first " + MAX_VALUES + " of the " + valueCount[0] + " values are reported.");
        }

        return metadata;
    }


    /**
     * Report the values in a JSON object.
     *
     * @param prefix path to the object, or null for the root of the file
     * @param object JSON object
     * @param depth depth of the object
     * @param metadata description being built
     * @param valueCount count of the values found
     */
    private void addValues(String         prefix,
                           JsonNode       object,
                           int            depth,
                           FormatMetadata metadata,
                           int[]          valueCount)
    {
        for (Map.Entry<String, JsonNode> entry : object.properties())
        {
            String   name  = (prefix == null) ? entry.getKey() : prefix + "." + entry.getKey();
            JsonNode value = entry.getValue();

            if ((value == null) || (value.isNull()))
            {
                continue;
            }

            if (value.isValueNode())
            {
                if ((prefix == null) && ((entry.getKey().equals("title")) || (entry.getKey().equals("description"))))
                {
                    continue;
                }

                this.addValue(name, value, null, null, metadata, valueCount);
            }
            else if ((value.isArray()) && (LIST_NAMES.contains(entry.getKey().toLowerCase())) && (this.isListOfValues(value)))
            {
                this.addListedValues(value, metadata, valueCount);
            }
            else if ((value.isObject()) && (value.get("value") != null) && (value.get("value").isValueNode()))
            {
                this.addValue(name, value.get("value"), this.firstText(value, UNIT_NAMES), text(value, "description"), metadata, valueCount);
            }
            else if ((value.isObject()) && (depth < MAX_DEPTH))
            {
                this.addValues(name, value, depth + 1, metadata, valueCount);
            }
        }
    }


    /**
     * Is this a list of objects that each name a value?
     *
     * @param list JSON array
     * @return boolean
     */
    private boolean isListOfValues(JsonNode list)
    {
        for (JsonNode item : list)
        {
            if ((item.isObject()) && (this.firstText(item, NAME_NAMES) != null) && (item.get("value") != null))
            {
                return true;
            }
        }

        return false;
    }


    /**
     * Report the values in a list of objects that each have a name, a value and, perhaps, a unit.
     *
     * @param list JSON array
     * @param metadata description being built
     * @param valueCount count of the values found
     */
    private void addListedValues(JsonNode       list,
                                 FormatMetadata metadata,
                                 int[]          valueCount)
    {
        for (JsonNode item : list)
        {
            if (item.isObject())
            {
                String   name  = this.firstText(item, NAME_NAMES);
                JsonNode value = item.get("value");

                if ((name != null) && (value != null) && (value.isValueNode()) && (! value.isNull()))
                {
                    this.addValue(name, value, this.firstText(item, UNIT_NAMES), text(item, "description"), metadata, valueCount);
                }
            }
        }
    }


    /**
     * Report one value.
     *
     * @param name name of the value
     * @param value the value
     * @param unit its unit, or null
     * @param description its description, or null
     * @param metadata description being built
     * @param valueCount count of the values found
     */
    private void addValue(String         name,
                          JsonNode       value,
                          String         unit,
                          String         description,
                          FormatMetadata metadata,
                          int[]          valueCount)
    {
        valueCount[0]++;

        if (valueCount[0] > MAX_VALUES)
        {
            return;
        }

        String dataType = "string";

        if (value.isIntegralNumber())
        {
            dataType = "integer";
        }
        else if (value.isNumber())
        {
            dataType = "number";
        }
        else if (value.isBoolean())
        {
            dataType = "boolean";
        }

        metadata.addProperty(VALUE_PREFIX + name, value.asText());
        metadata.addProperty(UNIT_PREFIX + name, unit);
        metadata.addField(null, name, dataType, (unit == null) ? null : "unit=" + unit, description);
    }


    /**
     * Return the first of several named text values that an object has.
     *
     * @param object JSON object
     * @param names names to look for
     * @return text or null
     */
    private String firstText(JsonNode     object,
                             List<String> names)
    {
        for (String name : names)
        {
            if (text(object, name) != null)
            {
                return text(object, name);
            }
        }

        return null;
    }
}
