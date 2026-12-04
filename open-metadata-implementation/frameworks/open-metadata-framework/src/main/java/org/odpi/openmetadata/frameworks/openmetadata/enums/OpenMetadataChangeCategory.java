/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.enums;

/**
 * OpenMetadataChangeCategory identifies what a change in the open metadata change feed was made to.
 */
public enum OpenMetadataChangeCategory
{
    /**
     * A version of an open metadata element.
     */
    ELEMENT("Element", "A version of an open metadata element."),

    /**
     * A version of a relationship between two open metadata elements.
     */
    RELATIONSHIP("Relationship", "A version of a relationship between two open metadata elements."),

    /**
     * A version of a classification attached to an open metadata element.
     */
    CLASSIFICATION("Classification", "A version of a classification attached to an open metadata element.");

    private final String name;
    private final String description;


    /**
     * Constructor
     *
     * @param name display name
     * @param description description
     */
    OpenMetadataChangeCategory(String name, String description)
    {
        this.name        = name;
        this.description = description;
    }


    /**
     * Return the display name.
     *
     * @return string
     */
    public String getName()
    {
        return name;
    }


    /**
     * Return the description.
     *
     * @return string
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "OpenMetadataChangeCategory{" + name + "}";
    }
}
