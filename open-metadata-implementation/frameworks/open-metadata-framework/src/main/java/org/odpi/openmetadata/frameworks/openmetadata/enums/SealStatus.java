/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.enums;

import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataWikiPages;

/**
 * SealStatus records what the last verification of sealed content found.  It is used in the Sealed classification.
 */
public enum SealStatus implements OpenMetadataEnum
{
    /**
     * The members of the sealed content are all present and are as they were when the content was sealed.
     */
    INTACT("8a65d8dd-f931-4fea-a603-b86d3eedc2d4", 0, "Intact", "The members of the sealed content are all present and are as they were when the content was sealed.", false),

    /**
     * A member of the sealed content, or the manifest that describes it, is different from when the content was sealed, or a member has been added.
     */
    CHANGED("1d60be7c-0007-46c7-a72b-f245c00026bc", 1, "Changed", "A member of the sealed content, or the manifest that describes it, is different from when the content was sealed, or a member has been added.", false),

    /**
     * One or more of the members of the sealed content can not be found.
     */
    MISSING_MEMBERS("3b9eb0f1-b19b-4e0f-b2c9-82113e6151c2", 2, "MissingMembers", "One or more of the members of the sealed content can not be found.", false),

    /**
     * The sealed content has not been compared with its manifest, or the comparison could not be completed.
     */
    NOT_VERIFIED("dbab6f51-8215-4f81-a8ac-2d768e222334", 99, "NotVerified", "The sealed content has not been compared with its manifest, or the comparison could not be completed.", true),
    ;

    private static final String ENUM_TYPE_GUID  = "e9382e00-9e4d-4c69-856c-c896b3635f47";
    private static final String ENUM_TYPE_NAME  = "SealStatus";

    private static final String ENUM_DESCRIPTION = "What the last verification of sealed content found.";
    private static final String ENUM_DESCRIPTION_GUID = "15ad2473-197d-4fe2-908a-d7910d5be3a9";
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
    SealStatus(String  descriptionGUID,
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
        return "SealStatus{name='" + name + '}';
    }
}
