/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.properties.lineage;

import com.fasterxml.jackson.annotation.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.StampedRelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataSetContentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.actions.ActionRequesterProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.DigitalProductDependencyProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.DerivedSchemaTypeQueryTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.List;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * LineageRelationshipProperties describe the common properties for a lineage relationship.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "class")
@JsonSubTypes(
        {
                @JsonSubTypes.Type(value = ActionRequesterProperties.class, name = "ActionRequesterProperties"),
                @JsonSubTypes.Type(value = ControlFlowProperties.class, name = "ControlFlowProperties"),
                @JsonSubTypes.Type(value = DataMappingProperties.class, name = "DataMappingProperties"),
                @JsonSubTypes.Type(value = DataLineageRelationshipProperties.class, name = "DataLineageRelationshipProperties"),
                @JsonSubTypes.Type(value = DataSetContentProperties.class, name = "DataSetContentProperties"),
                @JsonSubTypes.Type(value = DerivedSchemaTypeQueryTargetProperties.class, name = "DerivedSchemaTypeQueryTargetProperties"),
                @JsonSubTypes.Type(value = DigitalProductDependencyProperties.class, name = "DigitalProductDependencyProperties"),
        })
public class LineageRelationshipProperties extends StampedRelationshipProperties
{
    private String iscQualifiedName = null;
    private String derivation       = null;
    private List<String> innerPaths = null;


    /**
     * Default constructor
     */
    public LineageRelationshipProperties()
    {
        super();
        super.typeName = OpenMetadataType.LINEAGE_RELATIONSHIP.typeName;
    }


    /**
     * Copy/clone constructor.  Retrieves values from the supplied template
     *
     * @param template element to copy
     */
    public LineageRelationshipProperties(LineageRelationshipProperties template)
    {
        super(template);

        if (template != null)
        {
            iscQualifiedName = template.getISCQualifiedName();
            derivation       = template.getDerivation();
            innerPaths       = template.getInnerPaths();
        }
    }


    /**
     * Set up the fully qualified name of the associated information supply chain.
     *
     * @param iscQualifiedName String name
     */
    @JsonProperty("iscQualifiedName")
    public void setISCQualifiedName(String iscQualifiedName)
    {
        this.iscQualifiedName = iscQualifiedName;
    }


    /**
     * Returns the stored qualified name of the associated information supply chain.
     *
     * @return qualifiedName
     */
    @JsonProperty("iscQualifiedName")
    public String getISCQualifiedName()
    {
        return iscQualifiedName;
    }


    /**
     * Set up the rule or process that derived this relationship from other lineage.  It is set by the tool that
     * derived the relationship.  The label summarizes the data that flows.
     *
     * @param derivation String
     */
    public void setDerivation(String derivation)
    {
        this.derivation = derivation;
    }


    /**
     * Return the rule or process that derived this relationship from other lineage.  It is set by the tool that
     * derived the relationship.  The label summarizes the data that flows.
     *
     * @return String
     */
    public String getDerivation()
    {
        return derivation;
    }


    /**
     * Set up the paths of the files, inside a data set that is stored as many files, that this relationship is
     * about.  Each path is relative to the location of the data set.
     *
     * @param innerPaths list of relative paths
     */
    public void setInnerPaths(List<String> innerPaths)
    {
        this.innerPaths = innerPaths;
    }


    /**
     * Return the paths of the files, inside a data set that is stored as many files, that this relationship is
     * about.  Each path is relative to the location of the data set.
     *
     * @return list of relative paths
     */
    public List<String> getInnerPaths()
    {
        return innerPaths;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "LineageRelationshipProperties{" +
                "iscQualifiedName='" + iscQualifiedName + '\'' +
                ", derivation='" + derivation + '\'' +
                ", innerPaths=" + innerPaths +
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
        if (!super.equals(objectToCompare)) return false;
        LineageRelationshipProperties that = (LineageRelationshipProperties) objectToCompare;
        return Objects.equals(getISCQualifiedName(), that.getISCQualifiedName()) &&
                Objects.equals(getDerivation(), that.getDerivation()) &&
                Objects.equals(getInnerPaths(), that.getInnerPaths());
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), iscQualifiedName, derivation, innerPaths);
    }
}