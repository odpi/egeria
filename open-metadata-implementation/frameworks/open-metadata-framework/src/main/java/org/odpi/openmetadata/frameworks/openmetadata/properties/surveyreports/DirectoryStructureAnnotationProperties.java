/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * DirectoryStructureAnnotationProperties describes the layout of the files and directories found beneath a directory.
 * When the directory has a layout standard, it records how well the contents conform to it.  When it has none, it
 * records the layout that the survey proposes, for a steward to confirm.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class DirectoryStructureAnnotationProperties extends AnnotationProperties
{
    private String  proposedTemplate = null;
    private Integer homogeneity      = null;
    private Integer conformanceScore = null;


    /**
     * Default constructor
     */
    public DirectoryStructureAnnotationProperties()
    {
        super();
        super.typeName = OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName;
    }


    /**
     * Copy/clone constructor.
     *
     * @param template object to copy
     */
    public DirectoryStructureAnnotationProperties(DirectoryStructureAnnotationProperties template)
    {
        super(template);

        if (template != null)
        {
            this.proposedTemplate = template.getProposedTemplate();
            this.homogeneity      = template.getHomogeneity();
            this.conformanceScore = template.getConformanceScore();
        }
    }


    /**
     * Return the layout proposed for the directory tree, as one path pattern per line.
     *
     * @return string
     */
    public String getProposedTemplate()
    {
        return proposedTemplate;
    }


    /**
     * Set up the layout proposed for the directory tree, as one path pattern per line.
     *
     * @param proposedTemplate string
     */
    public void setProposedTemplate(String proposedTemplate)
    {
        this.proposedTemplate = proposedTemplate;
    }


    /**
     * Return the percentage of sibling directories that share the most common structure.
     *
     * @return integer
     */
    public Integer getHomogeneity()
    {
        return homogeneity;
    }


    /**
     * Set up the percentage of sibling directories that share the most common structure.
     *
     * @param homogeneity integer
     */
    public void setHomogeneity(Integer homogeneity)
    {
        this.homogeneity = homogeneity;
    }


    /**
     * Return the percentage of the files and directories checked that conform to the layout standard.
     *
     * @return integer
     */
    public Integer getConformanceScore()
    {
        return conformanceScore;
    }


    /**
     * Set up the percentage of the files and directories checked that conform to the layout standard.
     *
     * @param conformanceScore integer
     */
    public void setConformanceScore(Integer conformanceScore)
    {
        this.conformanceScore = conformanceScore;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "DirectoryStructureAnnotationProperties{" +
                "proposedTemplate='" + proposedTemplate + '\'' +
                ", homogeneity=" + homogeneity +
                ", conformanceScore=" + conformanceScore +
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
        if (!super.equals(objectToCompare))
        {
            return false;
        }
        DirectoryStructureAnnotationProperties that = (DirectoryStructureAnnotationProperties) objectToCompare;
        return Objects.equals(proposedTemplate, that.proposedTemplate) &&
                Objects.equals(homogeneity, that.homogeneity) &&
                Objects.equals(conformanceScore, that.conformanceScore);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), proposedTemplate, homogeneity, conformanceScore);
    }
}
