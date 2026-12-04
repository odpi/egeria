/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.enums;

import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataWikiPages;

/**
 * Regenerability records whether content can be produced again from its inputs.  It is used in the DerivedData classification.
 */
public enum Regenerability implements OpenMetadataEnum
{
    /**
     * The process that produces the content is known, and all of its inputs were looked for and found.
     */
    YES("d42dbd7a-3b10-416b-9db7-7489da41968b", 0, "Yes", "The process that produces the content is known, and all of its inputs were looked for and found.", false),

    /**
     * The content can not be produced again: the process that produced it, or one or more of its inputs, has gone.
     */
    NO("3eb06450-fe77-4c75-83b0-8112d5943c23", 1, "No", "The content can not be produced again: the process that produced it, or one or more of its inputs, has gone.", false),

    /**
     * It is not known whether the content can be produced again: either the process that produces it is not known, or it is not known whether all of its inputs are present.
     */
    NOT_ESTABLISHED("9620819c-c863-415a-9a2e-9b04aca827a7", 99, "NotEstablished", "It is not known whether the content can be produced again: either the process that produces it is not known, or it is not known whether all of its inputs are present.", true),
    ;

    private static final String ENUM_TYPE_GUID  = "695022fc-8c82-43a2-a4d4-ad5108e32e4b";
    private static final String ENUM_TYPE_NAME  = "Regenerability";

    private static final String ENUM_DESCRIPTION = "Whether content can be produced again from its inputs.";
    private static final String ENUM_DESCRIPTION_GUID = "c2fbcaf1-ab4e-4c68-aa63-858c39a64c77";
    private static final String ENUM_DESCRIPTION_WIKI = OpenMetadataWikiPages.MODEL_0265_ANALYTIC_ASSETS;

    private final String  descriptionGUID;
    private final int     ordinal;
    private final String  name;
    private final String  description;
    private final boolean isDefault;


    /**
     * Default constructor for the enumeration.
     *
     * @param ordinal numerical representation of the enumeration
     * @param descriptionGUID identifier for valid value
     * @param name default string name of the enumeration
     * @param description default string description of the enumeration
     * @param isDefault is this the default value for the enum?
     */
    Regenerability(String  descriptionGUID,
                     int     ordinal,
                     String  name,
                     String  description,
                     boolean isDefault)
    {
        this.ordinal         = ordinal;
        this.name            = name;
        this.descriptionGUID = descriptionGUID;
        this.description     = description;
        this.isDefault       = isDefault;
    }



    /**
     * Return the numeric representation of the enumeration.
     *
     * @return int ordinal
     */
    @Override
    public int getOrdinal() { return ordinal; }


    /**
     * Return the default name of the enumeration.
     *
     * @return String name
     */
    @Override
    public String getDisplayName() { return name; }


    /**
     * Return the default description of the enumeration.
     *
     * @return String description
     */
    @Override
    public String getDescription() { return description; }


    /**
     * Return the unique identifier for the valid value that represents the enum value.
     *
     * @return  guid
     */
    @Override
    public  String getDescriptionGUID()
    {
        return descriptionGUID;
    }


    /**
     * Return whether the enum is the default value or not.
     *
     * @return boolean
     */
    @Override
    public boolean isDefault()
    {
        return isDefault;
    }

    /**
     * Return the unique identifier for the open metadata enum type that this enum class represents.
     *
     * @return string guid
     */
    public static String getOpenTypeGUID() { return ENUM_TYPE_GUID; }


    /**
     * Return the unique name for the open metadata enum type that this enum class represents.
     *
     * @return string name
     */
    public static String getOpenTypeName() { return ENUM_TYPE_NAME; }


    /**
     * Return the description for the open metadata enum type that this enum class represents.
     *
     * @return string description
     */
    public static String getOpenTypeDescription()
    {
        return ENUM_DESCRIPTION;
    }


    /**
     * Return the unique identifier for the valid value element for the open metadata enum type that this enum class represents.
     *
     * @return string guid
     */
    public static String getOpenTypeDescriptionGUID()
    {
        return ENUM_DESCRIPTION_GUID;
    }


    /**
     * Return the unique identifier for the valid value element for the open metadata enum type that this enum class represents.
     *
     * @return string guid
     */
    public static String getOpenTypeDescriptionWiki()
    {
        return ENUM_DESCRIPTION_WIKI;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "Regenerability{name='" + name + '}';
    }
}
