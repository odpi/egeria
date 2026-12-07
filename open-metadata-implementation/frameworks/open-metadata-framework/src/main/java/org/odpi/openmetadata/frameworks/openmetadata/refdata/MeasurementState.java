/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.refdata;

import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;

import static org.odpi.openmetadata.frameworks.openmetadata.mapper.OpenMetadataValidValues.constructValidValueQualifiedName;

/**
 * MeasurementState defines the standard values for the measurementState property of an annotation.  They say
 * whether the measurement that the annotation records was made, and whether it found anything.  The values
 * are published as valid metadata values.
 */
public enum MeasurementState
{
    /**
     * The measurement was made, and the annotation records its result.
     */
    MEASURED("measured",
             "The measurement was made, and the annotation records its result.",
             "bc8a4ac2-d605-4b47-8678-b2b85f5959c9"),

    /**
     * The measurement was made, but found nothing to record - for example, no values matched the data class.
     */
    NOTHING_FOUND("nothing found",
                  "The measurement was made, but found nothing to record - for example, no values matched the data class.",
                  "eaf8dc31-a4b7-4708-a691-9787653402f9"),

    /**
     * The measurement was not attempted, for example, because the analysis step that makes it was not run.
     */
    NOT_MEASURED("not measured",
                 "The measurement was not attempted, for example, because the analysis step that makes it was not run.",
                 "87f6d3eb-f11b-42c3-b142-ddb484d5b281"),

    /**
     * The measurement does not apply to what was surveyed - for example, a row count for a file that holds no rows.
     */
    NOT_APPLICABLE("not applicable",
                   "The measurement does not apply to what was surveyed - for example, a row count for a file that holds no rows.",
                   "bfc55e48-5a0e-4dee-8c64-6fc2ac369410"),

    /**
     * The measurement was attempted and failed, so the annotation does not hold a result.
     */
    FAILED("failed",
           "The measurement was attempted and failed, so the annotation does not hold a result.",
           "08049e3e-591a-4fbd-9fdb-c014a3ad45a7"),

    ;

    private final String name;
    private final String description;
    private final String guid;


    /**
     * Constructor for the enum.
     *
     * @param name value stored in the measurementState property
     * @param description description of the value
     * @param guid unique identifier of the valid metadata value
     */
    MeasurementState(String name,
                     String description,
                     String guid)
    {
        this.name        = name;
        this.description = description;
        this.guid        = guid;
    }


    /**
     * Return the value stored in the measurementState property.
     *
     * @return string
     */
    public String getName()
    {
        return name;
    }


    /**
     * Return the description of the value.
     *
     * @return string
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Return the unique identifier of the valid metadata value.
     *
     * @return guid
     */
    public String getGUID()
    {
        return guid;
    }


    /**
     * Return the qualified name of the valid metadata value.
     *
     * @return string
     */
    public String getQualifiedName()
    {
        return constructValidValueQualifiedName(null,
                                                OpenMetadataProperty.MEASUREMENT_STATE.name,
                                                null,
                                                name);
    }


    /**
     * Output of this enum class and main value.
     *
     * @return string showing enum value
     */
    @Override
    public String toString()
    {
        return "MeasurementState{" + name + '}';
    }
}
