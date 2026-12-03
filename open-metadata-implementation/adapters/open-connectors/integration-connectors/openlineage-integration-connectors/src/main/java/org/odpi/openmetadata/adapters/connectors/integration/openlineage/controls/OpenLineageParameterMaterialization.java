/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.openlineage.controls;

/**
 * OpenLineageParameterMaterialization describes how the Open Lineage Cataloguer records the parameter values
 * of a run (from the executionParameters and egeria_parametricSweep run facets) as metadata elements.  Every
 * element and relationship costs a version and an event, so this lets the operator choose the cost.
 * The parameter values are always recorded in the additional properties of the run element.
 */
public enum OpenLineageParameterMaterialization
{
    /**
     * One LiteralDataValue for each parameter value, shared by the runs that use the value.
     */
    PER_PARAMETER("perParameter",
                  "One LiteralDataValue for each distinct value of each parameter in a job namespace, linked to each run that used the value with a ProcessingVariable relationship.  The runs that used a value are found by navigating from the data value."),

    /**
     * One LiteralDataValue for each run, holding all of its parameter values.
     */
    COMPOSITE("composite",
              "One LiteralDataValue for each run, holding all of the run's parameter values in its dataValueMap property and linked to the run with a ProcessingVariable relationship."),

    /**
     * No data values.
     */
    NONE("none",
         "No data values are created.  The parameter values are only recorded in the additional properties of the run element."),

    ;

    private final String name;
    private final String description;


    /**
     * Constructor
     *
     * @param name name used in the configuration property
     * @param description description of the behaviour
     */
    OpenLineageParameterMaterialization(String name,
                                        String description)
    {
        this.name        = name;
        this.description = description;
    }


    /**
     * Return the name used in the configuration property.
     *
     * @return string
     */
    public String getName()
    {
        return name;
    }


    /**
     * Return the description of the behaviour.
     *
     * @return string
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Return the value used when none is configured.
     *
     * @return default
     */
    public static OpenLineageParameterMaterialization getDefault()
    {
        return PER_PARAMETER;
    }


    /**
     * Return the value for a configured name.  The name used in the configuration property (perParameter) and
     * the name of the constant (PER_PARAMETER) are both recognized, ignoring case.
     *
     * @param value configured value
     * @return matching value or null if it is not recognized
     */
    public static OpenLineageParameterMaterialization fromName(String value)
    {
        if ((value == null) || (value.isBlank()))
        {
            return null;
        }

        for (OpenLineageParameterMaterialization materialization : OpenLineageParameterMaterialization.values())
        {
            if ((materialization.name.equalsIgnoreCase(value.trim())) || (materialization.name().equalsIgnoreCase(value.trim())))
            {
                return materialization;
            }
        }

        return null;
    }


    /**
     * Output of this enum class and main value.
     *
     * @return string showing enum value
     */
    @Override
    public String toString()
    {
        return "OpenLineageParameterMaterialization{" + name + "}";
    }
}
