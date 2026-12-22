/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.refdata;

/**
 * ReportedAnnotationOutcome defines the values for the label of the ReportedAnnotation relationship between a
 * survey report and an annotation.  They say what the survey found when it made the finding that the annotation
 * records: something it had not found before, something different from last time, or the same as last time.
 */
public enum ReportedAnnotationOutcome
{
    /**
     * The survey made a finding that had not been made before, so the annotation was created.
     */
    NEW("new",
        "The survey made a finding that had not been made before, so the annotation was created."),

    /**
     * The finding had been made before, and this survey found something different, so the annotation was updated.
     */
    CHANGED("changed",
            "The finding had been made before, and this survey found something different, so the annotation was updated."),

    /**
     * The finding had been made before, and this survey found the same thing.
     */
    UNCHANGED("unchanged",
              "The finding had been made before, and this survey found the same thing."),

    ;

    private final String name;
    private final String description;


    /**
     * Constructor for the enum.
     *
     * @param name value stored in the label property
     * @param description description of the value
     */
    ReportedAnnotationOutcome(String name,
                              String description)
    {
        this.name        = name;
        this.description = description;
    }


    /**
     * Return the value stored in the label property.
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
     * Output of this enum class and main value.
     *
     * @return string showing enum value
     */
    @Override
    public String toString()
    {
        return "ReportedAnnotationOutcome{" + name + '}';
    }
}
