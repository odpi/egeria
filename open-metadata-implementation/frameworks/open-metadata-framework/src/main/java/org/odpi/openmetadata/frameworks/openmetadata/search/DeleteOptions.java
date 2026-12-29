/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.search;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;

import java.util.Date;
import java.util.Map;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * UpdateOptions provides a structure for the additional options when updating an element.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class DeleteOptions extends MetadataSourceOptions
{
    private boolean             cascadedDelete    = false;
    private boolean             strictDelete      = false;
    private DeleteMethod        deleteMethod      = DeleteMethod.LOOK_FOR_LINEAGE;
    private Date                archiveDate       = null;
    private String              archiveProcess    = null;
    private Map<String, String> archiveProperties = null;


    /**
     * Default constructor
     */
    public DeleteOptions()
    {
        super();
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public DeleteOptions(DeleteOptions template)
    {
        super(template);

        if (template != null)
        {
            cascadedDelete = template.getCascadedDelete();
            strictDelete = template.getStrictDelete();
            deleteMethod = template.getDeleteMethod();
            archiveDate = template.getArchiveDate();
            archiveProcess = template.getArchiveProcess();
            archiveProperties = template.getArchiveProperties();
        }
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public DeleteOptions(MetadataSourceOptions template)
    {
        super(template);
    }


    /**
     * Return flag to indicate whether the delete extends to related elements.  True means that the elements nested in the
     * element that are not anchored to it (such as the members of a collection) are deleted, archived or purged too.
     * False (the default) means that a soft delete or an archive fails if there are any of these nested elements.
     * Elements anchored to the element are always deleted or archived with it, whatever this flag's value.  A purge only
     * takes the anchored elements if this flag is true; otherwise only the element itself is purged.
     *
     * @return boolean
     */
    public boolean getCascadedDelete()
    {
        return cascadedDelete;
    }


    /**
     * Set up flag to indicate whether the delete extends to related elements.  True means that the elements nested in the
     * element that are not anchored to it (such as the members of a collection) are deleted, archived or purged too.
     * False (the default) means that a soft delete or an archive fails if there are any of these nested elements.
     * Elements anchored to the element are always deleted or archived with it, whatever this flag's value.  A purge only
     * takes the anchored elements if this flag is true; otherwise only the element itself is purged.
     *
     * @param cascadedDelete boolean
     */
    @JsonAlias("cascadeDelete")
    public void setCascadedDelete(boolean cascadedDelete)
    {
        this.cascadedDelete = cascadedDelete;
    }


    /**
     * Return flag to indicate what happens if the user is not permitted to delete one of the anchored or nested elements that would be
     * deleted, archived or purged along with the element.  False (the default) means that such an element is left in place and the
     * rest are processed.  True means that the request fails and nothing is changed.  The user must always be permitted to delete the
     * element that the request is made on.
     *
     * @return boolean flag
     */
    public boolean getStrictDelete()
    {
        return strictDelete;
    }


    /**
     * Set up flag to indicate what happens if the user is not permitted to delete one of the anchored or nested elements that would be
     * deleted, archived or purged along with the element.  False (the default) means that such an element is left in place and the
     * rest are processed.  True means that the request fails and nothing is changed.  The user must always be permitted to delete the
     * element that the request is made on.
     *
     * @param strictDelete boolean flag
     */
    public void setStrictDelete(boolean strictDelete)
    {
        this.strictDelete = strictDelete;
    }


    /**
     * Return the approach to use to delete the element.
     *
     * @return enum
     */
    public DeleteMethod getDeleteMethod()
    {
        return deleteMethod;
    }


    /**
     * Set up the approach to use to delete the element.
     *
     * @param deleteMethod enum
     */
    public void setDeleteMethod(DeleteMethod deleteMethod)
    {
        this.deleteMethod = deleteMethod;
    }


    /**
     * Returns the date when the element was archived (or discovered missing).  Null means "now".
     * This field is used if the element is archived.  It is stored in the Memento classification.
     *
     * @return date of archive
     */
    public Date getArchiveDate()
    {
        return archiveDate;
    }


    /**
     * Set up the date when the element was archived (or a related item was discovered missing).  Null means "now".
     * This field is used if the element is archived.  It is stored in the Memento classification.
     *
     * @param archiveDate date of archive
     */
    public void setArchiveDate(Date archiveDate)
    {
        this.archiveDate = archiveDate;
    }


    /**
     * Returns the name of the process that requested delete.
     * This field is used if the element is archived.  It is stored in the Memento classification.
     *
     * @return String name
     */
    public String getArchiveProcess()
    {
        return archiveProcess;
    }


    /**
     * Set up the name of the process that requested delete.
     * This field is used if the element is archived.  It is stored in the Memento classification.
     *
     * @param archiveProcess String name
     */
    public void setArchiveProcess(String archiveProcess)
    {
        this.archiveProcess = archiveProcess;
    }


    /**
     * Return the properties that provide additional information related to any associated data - eg
     * details of where the data source was archived to.
     * This field is used if the element is archived.  It is stored in the Memento classification.
     *
     * @return map of name value pairs, all strings
     */
    public Map<String, String> getArchiveProperties()
    {
        return archiveProperties;
    }


    /**
     * Set up the properties that provide additional information related to any associated data - eg
     * details of where the data source was archived to.
     * This field is used if the element is archived.  It is stored in the Memento classification.
     *
     * @param archiveProperties map of name value pairs, all strings
     */
    public void setArchiveProperties(Map<String, String> archiveProperties)
    {
        this.archiveProperties = archiveProperties;
    }


    /**
     * JSON-style toString.
     *
     * @return list of properties and their values.
     */
    @Override
    public String toString()
    {
        return "DeleteOptions{" +
                "cascadedDelete=" + cascadedDelete +
                ", strictDelete=" + strictDelete +
                ", deleteMethod=" + deleteMethod +
                ", archiveDate=" + archiveDate +
                ", archiveProcess='" + archiveProcess + '\'' +
                ", archiveProperties=" + archiveProperties +
                "} " + super.toString();
    }


    /**
     * Equals method that returns true if containing properties are the same.
     *
     * @param objectToCompare object to compare
     * @return boolean result of comparison
     */
    @Override
    public boolean equals(Object objectToCompare)
    {
        if (this == objectToCompare) return true;
        if (objectToCompare == null || getClass() != objectToCompare.getClass()) return false;
        if (!super.equals(objectToCompare)) return false;
        DeleteOptions that = (DeleteOptions) objectToCompare;
        return cascadedDelete == that.cascadedDelete &&
                strictDelete == that.strictDelete &&
                deleteMethod == that.deleteMethod &&
                Objects.equals(archiveDate, that.archiveDate) &&
                Objects.equals(archiveProcess, that.archiveProcess) &&
                Objects.equals(archiveProperties, that.archiveProperties);
    }


    /**
     * Return hash code for this object
     *
     * @return int hash code
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), cascadedDelete, strictDelete, deleteMethod, archiveDate, archiveProcess, archiveProperties);
    }
}
