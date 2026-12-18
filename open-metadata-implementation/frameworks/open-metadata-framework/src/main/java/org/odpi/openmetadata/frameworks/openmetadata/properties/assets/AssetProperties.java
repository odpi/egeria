/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.properties.assets;

import org.odpi.openmetadata.frameworks.openmetadata.properties.softwaredevelopment.RunnableSoftwareComponentProperties;
import com.fasterxml.jackson.annotation.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ReferenceableProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.ProcessProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * AssetProperties describes an asset.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
@JsonTypeInfo(
        use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "class")
@JsonSubTypes({
        @JsonSubTypes.Type(value = DataAssetProperties.class, name = "DataAssetProperties"),
        @JsonSubTypes.Type(value = ProcessProperties.class, name = "ProcessProperties"),
        @JsonSubTypes.Type(value = InfrastructureProperties.class, name = "InfrastructureProperties"),
        @JsonSubTypes.Type(value = RunnableSoftwareComponentProperties.class, name = "RunnableSoftwareComponentProperties"),
})
public class AssetProperties extends ReferenceableProperties
{
    private String resourceName               = null;
    private String namespacePath              = null;
    private String deployedImplementationType = null;
    private String source                     = null;
    private String artifactRole               = null;

    /**
     * Default constructor
     */
    public AssetProperties()
    {
        super();
        super.typeName = OpenMetadataType.ASSET.typeName;
    }


    /**
     * Copy/clone constructor.  Note, this is a deep copy
     *
     * @param template object to copy
     */
    public AssetProperties(AssetProperties template)
    {
        super(template);

        if (template != null)
        {
            resourceName               = template.getResourceName();
            namespacePath              = template.getNamespacePath();
            deployedImplementationType = template.getDeployedImplementationType();
            source                     = template.getSource();
            artifactRole               = template.getArtifactRole();
        }
    }

    /**
     * Return the full name of the resource as it is known in its owning technology.
     *
     * @return string
     */
    public String getResourceName()
    {
        return resourceName;
    }

    /**
     * Set up the full name of the resource as it is known in its owning technology.
     *
     * @param resourceName string
     */
    public void setResourceName(String resourceName)
    {
        this.resourceName = resourceName;
    }


    /**
     * Return the name of the namespace that this type belongs to.
     *
     * @return string name
     */
    public String getNamespacePath()
    {
        return namespacePath;
    }


    /**
     * Set up the name of the namespace that this type belongs to.
     *
     * @param namespacePath string name
     */
    public void setNamespacePath(String namespacePath)
    {
        this.namespacePath = namespacePath;
    }


    /**
     * Retrieve the name of the technology used for this data asset.
     *
     * @return string name
     */
    public String getDeployedImplementationType()
    {
        return deployedImplementationType;
    }


    /**
     * Set up the name of the technology used for this data asset.
     *
     * @param deployedImplementationType string name
     */
    public void setDeployedImplementationType(String deployedImplementationType)
    {
        this.deployedImplementationType = deployedImplementationType;
    }



    /**
     * Return the source (such as author, vendor or operator) of the asset.
     *
     * @return string name
     */
    public String getSource()
    {
        return source;
    }


    /**
     * Set up the source (such as author, vendor or operator) of the asset.
     *
     * @param source string name
     */
    public void setSource(String source)
    {
        this.source = source;
    }


    /**
     * Return the role that the asset plays in the work that it is part of, for example input deck, solver log
     * or results summary.
     *
     * @return string name
     */
    public String getArtifactRole()
    {
        return artifactRole;
    }


    /**
     * Set up the role that the asset plays in the work that it is part of, for example input deck, solver log
     * or results summary.
     *
     * @param artifactRole string name
     */
    public void setArtifactRole(String artifactRole)
    {
        this.artifactRole = artifactRole;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "AssetProperties{" +
                "resourceName='" + resourceName + '\'' +
                ", namespacePath='" + namespacePath + '\'' +
                ", deployedImplementationType='" + deployedImplementationType + '\'' +
                ", source='" + source + '\'' +
                ", artifactRole='" + artifactRole + '\'' +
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
        if (this == objectToCompare) return true;
        if (objectToCompare == null || getClass() != objectToCompare.getClass()) return false;
        if (!super.equals(objectToCompare)) return false;
        AssetProperties that = (AssetProperties) objectToCompare;
        return Objects.equals(namespacePath, that.namespacePath) &&
                Objects.equals(resourceName, that.resourceName) &&
                Objects.equals(deployedImplementationType, that.deployedImplementationType) &&
                Objects.equals(source, that.source) &&
                Objects.equals(artifactRole, that.artifactRole);
    }

    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), namespacePath, resourceName, deployedImplementationType, source, artifactRole);
    }
}