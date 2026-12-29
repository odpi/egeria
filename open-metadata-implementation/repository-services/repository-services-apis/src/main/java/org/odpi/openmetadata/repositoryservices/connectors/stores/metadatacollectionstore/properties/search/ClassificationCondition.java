/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.search;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.io.Serial;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * The ClassificationCondition class provides support for searching against a single classification, either based only
 * on its name or also combined with a set of property-based conditions.  It can also name an overriding classification.  If an entity has
 * the overriding classification, the property-based conditions are tested against that classification instead.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class ClassificationCondition
{

    @Serial
    private String name;
    private SearchProperties matchProperties;
    private String overridingClassification;

    /**
     * Typical constructor
     */
    public ClassificationCondition()
    {
        super();
    }

    /**
     * Copy/clone constructor.
     *
     * @param templateProperties template object to copy.
     */
    public ClassificationCondition(ClassificationCondition templateProperties)
    {
        /*
         * An empty properties object is created in the private variable declaration so nothing to do.
         */
        if (templateProperties != null)
        {
            this.name = templateProperties.getName();
            this.matchProperties = new SearchProperties(templateProperties.getMatchProperties());
            this.overridingClassification = templateProperties.getOverridingClassification();
        }
    }

    /**
     * Retrieve the name of the classification.
     *
     * @return String
     */
    public String getName()
    {
        return name;
    }

    /**
     * Set the name of the classification.
     *
     * @param name of the classification
     */
    public void setName(String name)
    {
        this.name = name;
    }

    /**
     * Retrieve the (optional) properties-based conditions for the classification.
     *
     * @return SearchProperties
     */
    public SearchProperties getMatchProperties()
    {
        return matchProperties;
    }

    /**
     * Set the (optional) properties-based conditions for the classification.
     *
     * @param matchProperties for the classification
     */
    public void setMatchProperties(SearchProperties matchProperties)
    {
        this.matchProperties = matchProperties;
    }

    /**
     * Retrieve the (optional) name of the classification that is tested instead of this one if the entity has it.
     *
     * @return name or null
     */
    public String getOverridingClassification()
    {
        return overridingClassification;
    }

    /**
     * Set the (optional) name of the classification that is tested instead of this one if the entity has it.  This is its exact
     * name: subtypes are not matched.
     *
     * @param overridingClassification name or null
     */
    public void setOverridingClassification(String overridingClassification)
    {
        this.overridingClassification = overridingClassification;
    }

    /**
     * Standard toString method.
     *
     * @return JSON style description of variables.
     */
    @Override
    public String toString()
    {
        return "ClassificationCondition{" +
                "name='" + name +
                "', matchProperties=" + matchProperties +
                ", overridingClassification='" + overridingClassification + '\'' +
                '}';
    }

    /**
     * Validate that an object is equal depending on their stored values.
     *
     * @param objectToCompare object
     * @return boolean result
     */
    @Override
    public boolean equals(Object objectToCompare)
    {
        if (this == objectToCompare)
        {
            return true;
        }
        if (!(objectToCompare instanceof ClassificationCondition))
        {
            return false;
        }
        ClassificationCondition that = (ClassificationCondition) objectToCompare;
        return Objects.equals(getName(), that.getName()) &&
                Objects.equals(getMatchProperties(), that.getMatchProperties()) &&
                Objects.equals(getOverridingClassification(), that.getOverridingClassification());
    }

    /**
     * Return a hash code based on the property values
     *
     * @return int hash code
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(getName(), getMatchProperties(), getOverridingClassification());
    }

}
