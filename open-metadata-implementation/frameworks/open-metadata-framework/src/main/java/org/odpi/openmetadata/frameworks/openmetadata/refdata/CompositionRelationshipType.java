/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.refdata;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * CompositionRelationshipType provides the valid values for the compositionRelationshipType property of the
 * LinkedExternalSchemaType relationship.  It describes how a schema element is composed with the reusable schema
 * type it links to.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public enum CompositionRelationshipType implements OpenMetadataRefData
{
    /**
     * The schema element extends the external schema type, inheriting its attributes, such as a subclass and its superclass.
     */
    EXTENDS (0, "extends", "The schema element extends the external schema type, inheriting its attributes, such as a subclass and its superclass.", "8e87f48f-c9e1-4f61-983d-ac921715b068", false),

    /**
     * The schema element includes the external schema type, which describes its structure, such as an attribute whose type is a reusable structure.
     */
    INCLUDES (1, "includes", "The schema element includes the external schema type, which describes its structure, such as an attribute whose type is a reusable structure.", "2c7a7a67-870d-4d6c-aa50-7da41b111877", false),

    ;

    private final int     ordinal;
    private final String  name;
    private final String  description;
    private final String  descriptionGUID;
    private final boolean isDefault;


    /**
     * Default constructor for the enum.
     *
     * @param ordinal numerical representation of the enumeration
     * @param name default string name of the enumeration
     * @param description default string description of the enumeration
     * @param descriptionGUID identifier for valid value
     * @param isDefault is this the default value for the enum?
     */
    CompositionRelationshipType(int     ordinal,
                                String  name,
                                String  description,
                                           String  descriptionGUID,
                                boolean isDefault)
    {
        this.ordinal = ordinal;
        this.name = name;
        this.description = description;
        this.descriptionGUID = descriptionGUID;
        this.isDefault = isDefault;
    }


    /**
     * Return the numeric representation of the enum value.
     *
     * @return int ordinal
     */
    @Override
    public int getOrdinal() { return ordinal; }


    /**
     * Return the default name of the enum value.
     *
     * @return String name
     */
    @Override
    public String getDisplayName() { return name; }


    /**
     * Return the default description of the enum value.
     *
     * @return String description
     */
    @Override
    public String getDescription() { return description; }


    /**
     * Return the unique identifier for the valid value that represents the enum value.
     *
     * @return guid
     */
    @Override
    public String getDescriptionGUID()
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
     * toString() JSON-style
     *
     * @return string description
     */
    @Override
    public String toString()
    {
        return "CompositionRelationshipType{name='" + name + '\'' + "}" ;
    }
}
