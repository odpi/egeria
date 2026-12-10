/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.properties.schema;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelationshipBeanProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * LinkedExternalSchemaTypeProperties describes the properties for the LinkedExternalSchemaType relationship
 * between a schema element and a reusable schema type that is defined outside of its schema.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class LinkedExternalSchemaTypeProperties extends RelationshipBeanProperties
{
    private String compositionRelationshipType = null;


    /**
     * Default constructor
     */
    public LinkedExternalSchemaTypeProperties()
    {
        super();
        super.typeName = OpenMetadataType.LINKED_EXTERNAL_SCHEMA_TYPE_RELATIONSHIP.typeName;
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public LinkedExternalSchemaTypeProperties(LinkedExternalSchemaTypeProperties template)
    {
        super(template);

        if (template != null)
        {
            compositionRelationshipType = template.getCompositionRelationshipType();
        }
    }


    /**
     * Return how the schema element is composed with the linked external schema type.
     * The valid values are "extends" and "includes" (see CompositionRelationshipType).
     *
     * @return string
     */
    public String getCompositionRelationshipType()
    {
        return compositionRelationshipType;
    }


    /**
     * Set up how the schema element is composed with the linked external schema type.
     * The valid values are "extends" and "includes" (see CompositionRelationshipType).
     *
     * @param compositionRelationshipType string
     */
    public void setCompositionRelationshipType(String compositionRelationshipType)
    {
        this.compositionRelationshipType = compositionRelationshipType;
    }


    /**
     * JSON-style toString.
     *
     * @return list of properties and their values.
     */
    @Override
    public String toString()
    {
        return "LinkedExternalSchemaTypeProperties{" +
                "compositionRelationshipType='" + compositionRelationshipType + '\'' +
                "} " + super.toString();
    }


    /**
     * Compare the values of the supplied object with those stored in the current object.
     *
     * @param objectToCompare supplied object
     * @return boolean result of comparison
     */
    @Override
    public boolean equals(Object objectToCompare)
    {
        if (this == objectToCompare)
        {
            return true;
        }
        if (objectToCompare == null || getClass() != objectToCompare.getClass())
        {
            return false;
        }
        if (! super.equals(objectToCompare))
        {
            return false;
        }
        LinkedExternalSchemaTypeProperties that = (LinkedExternalSchemaTypeProperties) objectToCompare;
        return Objects.equals(compositionRelationshipType, that.compositionRelationshipType);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), compositionRelationshipType);
    }
}
