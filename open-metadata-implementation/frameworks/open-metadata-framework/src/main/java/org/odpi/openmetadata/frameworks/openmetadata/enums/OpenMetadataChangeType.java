/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.enums;

/**
 * OpenMetadataChangeType describes what a change in the open metadata change feed did.
 */
public enum OpenMetadataChangeType
{
    /**
     * The first version that the repository has of the element, relationship or classification.
     */
    CREATED("Created", "The first version that the repository has of the element, relationship or classification."),

    /**
     * A new version of the element, relationship or classification.
     */
    UPDATED("Updated", "A new version of the element, relationship or classification."),

    /**
     * The element or relationship was soft-deleted, or the classification was removed.
     */
    DELETED("Deleted", "The element or relationship was soft-deleted, or the classification was removed."),

    /**
     * A deleted element, relationship or classification was brought back.
     */
    RESTORED("Restored", "A deleted element, relationship or classification was brought back.");

    private final String name;
    private final String description;


    /**
     * Constructor
     *
     * @param name display name
     * @param description description
     */
    OpenMetadataChangeType(String name, String description)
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
        return "OpenMetadataChangeType{" + name + "}";
    }
}
