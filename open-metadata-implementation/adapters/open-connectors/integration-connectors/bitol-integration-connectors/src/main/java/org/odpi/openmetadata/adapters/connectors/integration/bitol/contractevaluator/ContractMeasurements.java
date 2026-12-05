/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.bitol.contractevaluator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * ContractMeasurements turns the properties recorded by the surveys into measurements that a contract can be
 * checked against.
 * <p>
 * In the resource properties of a measurement annotation, a property called <code>value.NAME</code> is the
 * value of NAME and <code>unit.NAME</code> is its unit.  Any other property is a measurement in its own right,
 * with no unit.  The JSON properties of a declared schema annotation list the fields that a file declares,
 * which shows that a field is present, and its type, without giving a value.
 */
public class ContractMeasurements
{
    /**
     * Prefix of a resource property that holds the value of a named measurement.
     */
    public static final String VALUE_PREFIX = "value.";

    /**
     * Prefix of a resource property that holds the unit of a named measurement.
     */
    public static final String UNIT_PREFIX = "unit.";

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();


    /**
     * Private constructor - the methods are static.
     */
    private ContractMeasurements()
    {
    }


    /**
     * Return the measurements held in the resource properties of an annotation.
     *
     * @param resourceProperties resource properties (may be null)
     * @param source description of the annotation
     * @return measurements, in name order
     */
    public static List<ContractMeasurement> fromResourceProperties(Map<String, String> resourceProperties,
                                                                   String              source)
    {
        List<ContractMeasurement> measurements = new ArrayList<>();

        if (resourceProperties == null)
        {
            return measurements;
        }

        Map<String, String> sortedProperties = new TreeMap<>(resourceProperties);

        for (Map.Entry<String, String> property : sortedProperties.entrySet())
        {
            String name = property.getKey();

            if ((name == null) || (property.getValue() == null))
            {
                continue;
            }

            if (name.startsWith(VALUE_PREFIX))
            {
                String measurementName = name.substring(VALUE_PREFIX.length());

                if (! measurementName.isEmpty())
                {
                    measurements.add(new ContractMeasurement(measurementName,
                                                             property.getValue(),
                                                             sortedProperties.get(UNIT_PREFIX + measurementName),
                                                             null,
                                                             source));
                }
            }
            else if (! name.startsWith(UNIT_PREFIX))
            {
                measurements.add(new ContractMeasurement(name, property.getValue(), null, null, source));
            }
        }

        return measurements;
    }


    /**
     * Return the fields listed in the JSON properties of a declared schema annotation.  They have a type but
     * no value.
     *
     * @param jsonProperties JSON properties (may be null)
     * @param source description of the annotation
     * @return measurements - empty if the JSON does not list any fields
     */
    public static List<ContractMeasurement> fromDeclaredSchema(String jsonProperties,
                                                               String source)
    {
        List<ContractMeasurement> measurements = new ArrayList<>();

        if ((jsonProperties == null) || (jsonProperties.isBlank()))
        {
            return measurements;
        }

        try
        {
            JsonNode fields = OBJECT_MAPPER.readTree(jsonProperties).get("fields");

            if ((fields != null) && (fields.isArray()))
            {
                for (JsonNode field : fields)
                {
                    String name      = text(field, "name");
                    String container = text(field, "container");
                    String dataType  = text(field, "dataType");

                    if (name != null)
                    {
                        measurements.add(new ContractMeasurement(name, null, null, dataType, source));

                        if (container != null)
                        {
                            measurements.add(new ContractMeasurement(container + "." + name, null, null, dataType, source));
                        }
                    }
                }
            }
        }
        catch (Exception notJSON)
        {
            /*
             * The annotation does not hold a declared schema.
             */
            return new ArrayList<>();
        }

        return measurements;
    }


    /**
     * Return a text value from a JSON object.
     *
     * @param node JSON object
     * @param name name of the value
     * @return text or null
     */
    private static String text(JsonNode node,
                               String   name)
    {
        JsonNode value = node.get(name);

        if ((value == null) || (value.isNull()) || (value.asText().isBlank()))
        {
            return null;
        }

        return value.asText();
    }
}
