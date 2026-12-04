/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.enums;

import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataWikiPages;

/**
 * ContentMatch records how the content of two elements compares.  It is used in the PeerDuplicateLink relationship
 * when one element appears to be a copy of the other.
 */
public enum ContentMatch implements OpenMetadataEnum
{
    /**
     * The two elements have the same members and each member has the same content.
     */
    IDENTICAL("02b690f7-c92e-4c9c-9272-639a59fd5c04", 0, "Identical", "The two elements have the same members and each member has the same content.", false),

    /**
     * Every member of one element is in the other with the same content, and the other has more members.
     */
    SUBSET("0d204351-8863-404c-94ec-dcc0da0ea9a8", 1, "Subset", "Every member of one element is in the other with the same content, and the other has more members.", false),

    /**
     * The two elements share members with the same content, and each also has members that are different from, or missing from, the other.
     */
    DIVERGED("22daffce-9d44-4af7-9272-e6e0a2112bc4", 2, "Diverged", "The two elements share members with the same content, and each also has members that are different from, or missing from, the other.", false),

    /**
     * The content of the two elements has not been compared, or compares in another way.  This is the default.
     */
    OTHER("c0b0da94-d742-4216-b6c5-62b97e360784", 99, "Other", "The content of the two elements has not been compared, or compares in another way.  This is the default.", true),
    ;

    private static final String ENUM_TYPE_GUID  = "5f629386-38be-4609-b99a-39d902a2a2fb";
    private static final String ENUM_TYPE_NAME  = "ContentMatch";

    private static final String ENUM_DESCRIPTION = "How the content of two elements compares.";
    private static final String ENUM_DESCRIPTION_GUID = "58709ab7-197a-4dd5-8c37-e31cf0a04800";
    private static final String ENUM_DESCRIPTION_WIKI = OpenMetadataWikiPages.MODEL_0465_DUPLICATE_PROCESSING;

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
    ContentMatch(String  descriptionGUID,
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
        return "ContentMatch{name='" + name + '}';
    }
}
