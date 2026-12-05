/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.enums;

/**
 * RestatementReason explains why a change in the open metadata change feed alters what was previously understood to be true,
 * rather than recording something new.
 */
public enum RestatementReason
{
    /**
     * The element was marked as superseded: it has been replaced and is no longer the one to use.
     */
    SUPERSEDED("Superseded", "The element was marked as superseded: it has been replaced and is no longer the one to use."),

    /**
     * A deleted element, relationship or classification was restored, so readers who saw the delete need to bring it back.
     */
    RESTORED("Restored", "A deleted element, relationship or classification was restored, so readers who saw the delete need to bring it back."),

    /**
     * The effectivity dates were set to a time before the change was made, so the change alters what was in effect in the past.
     */
    BACK_DATED_EFFECTIVITY("Back-dated effectivity", "The effectivity dates were set to a time before the change was made, so the change alters what was in effect in the past.");

    private final String name;
    private final String description;


    /**
     * Constructor
     *
     * @param name display name
     * @param description description
     */
    RestatementReason(String name, String description)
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
        return "RestatementReason{" + name + "}";
    }
}
