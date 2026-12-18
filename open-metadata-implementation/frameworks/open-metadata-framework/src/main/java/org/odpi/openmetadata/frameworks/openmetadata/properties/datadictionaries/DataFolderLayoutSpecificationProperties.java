/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AuthoredReferenceableProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.List;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * DataFolderLayoutSpecificationProperties describes a specification of a standard layout for the files and directories beneath a data folder.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class DataFolderLayoutSpecificationProperties extends AuthoredReferenceableProperties
{
    private List<String> appliesTo = null;


    /**
     * Default constructor
     */
    public DataFolderLayoutSpecificationProperties()
    {
        super();
        super.typeName = OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName;
    }


    /**
     * Copy/clone constructor.
     *
     * @param template object to copy
     */
    public DataFolderLayoutSpecificationProperties(DataFolderLayoutSpecificationProperties template)
    {
        super(template);

        if (template != null)
        {
            appliesTo = template.getAppliesTo();
        }
    }


    /**
     * Return the kinds of folder that the specification is written for.  Null means any folder.
     *
     * @return list of strings
     */
    public List<String> getAppliesTo()
    {
        return appliesTo;
    }


    /**
     * Set up the kinds of folder that the specification is written for.  Null means any folder.
     *
     * @param appliesTo list of strings
     */
    public void setAppliesTo(List<String> appliesTo)
    {
        this.appliesTo = appliesTo;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "DataFolderLayoutSpecificationProperties{" +
                "appliesTo=" + appliesTo +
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
        DataFolderLayoutSpecificationProperties that = (DataFolderLayoutSpecificationProperties) objectToCompare;
        return Objects.equals(appliesTo, that.appliesTo);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), appliesTo);
    }
}
