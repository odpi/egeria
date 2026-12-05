/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.properties;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.OpenMetadataChangeCategory;
import org.odpi.openmetadata.frameworks.openmetadata.enums.OpenMetadataChangeType;
import org.odpi.openmetadata.frameworks.openmetadata.enums.RestatementReason;

import java.util.Date;
import java.util.List;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * OpenMetadataChange describes one change to open metadata: a new version of an element, relationship or
 * classification.  It identifies what changed, when, and how - the properties are retrieved by reading the
 * element as of the change time.  A change that alters what was previously understood to be true is marked as
 * a restatement.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class OpenMetadataChange
{
    private OpenMetadataChangeCategory changeCategory       = null;
    private OpenMetadataChangeType     changeType           = null;
    private String                     elementGUID          = null;
    private String                     relationshipGUID     = null;
    private String                     classificationName   = null;
    private String                     typeName             = null;
    private long                       version              = 0L;
    private Date                       changeTime           = null;
    private ElementStatus              status               = null;
    private ElementStatus              previousStatus       = null;
    private Date                       effectiveFromTime    = null;
    private Date                       effectiveToTime      = null;
    private String                     updatedBy            = null;
    private String                     elementGUIDAtEnd1    = null;
    private String                     elementGUIDAtEnd2    = null;
    private String                     lastOperationId      = null;
    private String                     metadataCollectionId = null;
    private boolean                    restatement          = false;
    private List<RestatementReason>    restatementReasons   = null;


    /**
     * Default constructor
     */
    public OpenMetadataChange()
    {
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public OpenMetadataChange(OpenMetadataChange template)
    {
        if (template != null)
        {
            changeCategory       = template.getChangeCategory();
            changeType           = template.getChangeType();
            elementGUID          = template.getElementGUID();
            relationshipGUID     = template.getRelationshipGUID();
            classificationName   = template.getClassificationName();
            typeName             = template.getTypeName();
            version              = template.getVersion();
            changeTime           = template.getChangeTime();
            status               = template.getStatus();
            previousStatus       = template.getPreviousStatus();
            effectiveFromTime    = template.getEffectiveFromTime();
            effectiveToTime      = template.getEffectiveToTime();
            updatedBy            = template.getUpdatedBy();
            elementGUIDAtEnd1    = template.getElementGUIDAtEnd1();
            elementGUIDAtEnd2    = template.getElementGUIDAtEnd2();
            lastOperationId      = template.getLastOperationId();
            metadataCollectionId = template.getMetadataCollectionId();
            restatement          = template.isRestatement();
            restatementReasons   = template.getRestatementReasons();
        }
    }


    /**
     * Return whether the change is to an element, a relationship or a classification.
     *
     * @return OpenMetadataChangeCategory
     */
    public OpenMetadataChangeCategory getChangeCategory()
    {
        return changeCategory;
    }


    /**
     * Set up whether the change is to an element, a relationship or a classification.
     *
     * @param changeCategory value
     */
    public void setChangeCategory(OpenMetadataChangeCategory changeCategory)
    {
        this.changeCategory = changeCategory;
    }


    /**
     * Return whether the change created, updated, deleted or restored the instance.
     *
     * @return OpenMetadataChangeType
     */
    public OpenMetadataChangeType getChangeType()
    {
        return changeType;
    }


    /**
     * Set up whether the change created, updated, deleted or restored the instance.
     *
     * @param changeType value
     */
    public void setChangeType(OpenMetadataChangeType changeType)
    {
        this.changeType = changeType;
    }


    /**
     * Return the unique identifier of the element that changed.  For a classification, it is the element that the classification is attached to.  It is null for a relationship.
     *
     * @return String
     */
    public String getElementGUID()
    {
        return elementGUID;
    }


    /**
     * Set up the unique identifier of the element that changed.  For a classification, it is the element that the classification is attached to.  It is null for a relationship.
     *
     * @param elementGUID value
     */
    public void setElementGUID(String elementGUID)
    {
        this.elementGUID = elementGUID;
    }


    /**
     * Return the unique identifier of the relationship that changed - null for an element or classification.
     *
     * @return String
     */
    public String getRelationshipGUID()
    {
        return relationshipGUID;
    }


    /**
     * Set up the unique identifier of the relationship that changed - null for an element or classification.
     *
     * @param relationshipGUID value
     */
    public void setRelationshipGUID(String relationshipGUID)
    {
        this.relationshipGUID = relationshipGUID;
    }


    /**
     * Return the name of the classification that changed - null for an element or relationship.
     *
     * @return String
     */
    public String getClassificationName()
    {
        return classificationName;
    }


    /**
     * Set up the name of the classification that changed - null for an element or relationship.
     *
     * @param classificationName value
     */
    public void setClassificationName(String classificationName)
    {
        this.classificationName = classificationName;
    }


    /**
     * Return the name of the open metadata type of the element, relationship or classification.
     *
     * @return String
     */
    public String getTypeName()
    {
        return typeName;
    }


    /**
     * Set up the name of the open metadata type of the element, relationship or classification.
     *
     * @param typeName value
     */
    public void setTypeName(String typeName)
    {
        this.typeName = typeName;
    }


    /**
     * Return the version of the element, relationship or classification that this change created.
     *
     * @return long
     */
    public long getVersion()
    {
        return version;
    }


    /**
     * Set up the version of the element, relationship or classification that this change created.
     *
     * @param version value
     */
    public void setVersion(long version)
    {
        this.version = version;
    }


    /**
     * Return the time that the change was made.  Reading the element with this time as the asOfTime returns it as the change left it.
     *
     * @return Date
     */
    public Date getChangeTime()
    {
        return changeTime;
    }


    /**
     * Set up the time that the change was made.  Reading the element with this time as the asOfTime returns it as the change left it.
     *
     * @param changeTime value
     */
    public void setChangeTime(Date changeTime)
    {
        this.changeTime = changeTime;
    }


    /**
     * Return the status of the element, relationship or classification after the change.
     *
     * @return ElementStatus
     */
    public ElementStatus getStatus()
    {
        return status;
    }


    /**
     * Set up the status of the element, relationship or classification after the change.
     *
     * @param status value
     */
    public void setStatus(ElementStatus status)
    {
        this.status = status;
    }


    /**
     * Return the status of the element, relationship or classification before the change - null if there is no earlier version.
     *
     * @return ElementStatus
     */
    public ElementStatus getPreviousStatus()
    {
        return previousStatus;
    }


    /**
     * Set up the status of the element, relationship or classification before the change - null if there is no earlier version.
     *
     * @param previousStatus value
     */
    public void setPreviousStatus(ElementStatus previousStatus)
    {
        this.previousStatus = previousStatus;
    }


    /**
     * Return the time that this version is effective from - null means it has always been effective.
     *
     * @return Date
     */
    public Date getEffectiveFromTime()
    {
        return effectiveFromTime;
    }


    /**
     * Set up the time that this version is effective from - null means it has always been effective.
     *
     * @param effectiveFromTime value
     */
    public void setEffectiveFromTime(Date effectiveFromTime)
    {
        this.effectiveFromTime = effectiveFromTime;
    }


    /**
     * Return the time that this version is effective to - null means it does not expire.
     *
     * @return Date
     */
    public Date getEffectiveToTime()
    {
        return effectiveToTime;
    }


    /**
     * Set up the time that this version is effective to - null means it does not expire.
     *
     * @param effectiveToTime value
     */
    public void setEffectiveToTime(Date effectiveToTime)
    {
        this.effectiveToTime = effectiveToTime;
    }


    /**
     * Return the user that made the change.
     *
     * @return String
     */
    public String getUpdatedBy()
    {
        return updatedBy;
    }


    /**
     * Set up the user that made the change.
     *
     * @param updatedBy value
     */
    public void setUpdatedBy(String updatedBy)
    {
        this.updatedBy = updatedBy;
    }


    /**
     * Return the unique identifier of the element at end 1 of a relationship - null for an element or classification.
     *
     * @return String
     */
    public String getElementGUIDAtEnd1()
    {
        return elementGUIDAtEnd1;
    }


    /**
     * Set up the unique identifier of the element at end 1 of a relationship - null for an element or classification.
     *
     * @param elementGUIDAtEnd1 value
     */
    public void setElementGUIDAtEnd1(String elementGUIDAtEnd1)
    {
        this.elementGUIDAtEnd1 = elementGUIDAtEnd1;
    }


    /**
     * Return the unique identifier of the element at end 2 of a relationship - null for an element or classification.
     *
     * @return String
     */
    public String getElementGUIDAtEnd2()
    {
        return elementGUIDAtEnd2;
    }


    /**
     * Set up the unique identifier of the element at end 2 of a relationship - null for an element or classification.
     *
     * @param elementGUIDAtEnd2 value
     */
    public void setElementGUIDAtEnd2(String elementGUIDAtEnd2)
    {
        this.elementGUIDAtEnd2 = elementGUIDAtEnd2;
    }


    /**
     * Return the unique identifier of the operation that made the change.  The changes made by one command share it.
     *
     * @return String
     */
    public String getLastOperationId()
    {
        return lastOperationId;
    }


    /**
     * Set up the unique identifier of the operation that made the change.  The changes made by one command share it.
     *
     * @param lastOperationId value
     */
    public void setLastOperationId(String lastOperationId)
    {
        this.lastOperationId = lastOperationId;
    }


    /**
     * Return the unique identifier of the metadata collection that is the home of the element, relationship or classification.
     *
     * @return String
     */
    public String getMetadataCollectionId()
    {
        return metadataCollectionId;
    }


    /**
     * Set up the unique identifier of the metadata collection that is the home of the element, relationship or classification.
     *
     * @param metadataCollectionId value
     */
    public void setMetadataCollectionId(String metadataCollectionId)
    {
        this.metadataCollectionId = metadataCollectionId;
    }


    /**
     * Return whether the change restates what was previously understood to be true.
     *
     * @return boolean
     */
    public boolean isRestatement()
    {
        return restatement;
    }


    /**
     * Set up whether the change restates what was previously understood to be true.
     *
     * @param restatement value
     */
    public void setRestatement(boolean restatement)
    {
        this.restatement = restatement;
    }


    /**
     * Return the reasons why the change is a restatement - null if it is not.
     *
     * @return List&lt;RestatementReason&gt;
     */
    public List<RestatementReason> getRestatementReasons()
    {
        return restatementReasons;
    }


    /**
     * Set up the reasons why the change is a restatement - null if it is not.
     *
     * @param restatementReasons value
     */
    public void setRestatementReasons(List<RestatementReason> restatementReasons)
    {
        this.restatementReasons = restatementReasons;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "OpenMetadataChange{" +
                "changeCategory=" + changeCategory +
                ", changeType=" + changeType +
                ", elementGUID=" + elementGUID +
                ", relationshipGUID=" + relationshipGUID +
                ", classificationName=" + classificationName +
                ", typeName=" + typeName +
                ", version=" + version +
                ", changeTime=" + changeTime +
                ", status=" + status +
                ", previousStatus=" + previousStatus +
                ", effectiveFromTime=" + effectiveFromTime +
                ", effectiveToTime=" + effectiveToTime +
                ", updatedBy=" + updatedBy +
                ", elementGUIDAtEnd1=" + elementGUIDAtEnd1 +
                ", elementGUIDAtEnd2=" + elementGUIDAtEnd2 +
                ", lastOperationId=" + lastOperationId +
                ", metadataCollectionId=" + metadataCollectionId +
                ", restatement=" + restatement +
                ", restatementReasons=" + restatementReasons +
                '}';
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
        OpenMetadataChange that = (OpenMetadataChange) objectToCompare;
        return Objects.equals(changeCategory, that.changeCategory) &&
                Objects.equals(changeType, that.changeType) &&
                Objects.equals(elementGUID, that.elementGUID) &&
                Objects.equals(relationshipGUID, that.relationshipGUID) &&
                Objects.equals(classificationName, that.classificationName) &&
                Objects.equals(typeName, that.typeName) &&
                version == that.version &&
                Objects.equals(changeTime, that.changeTime) &&
                Objects.equals(status, that.status) &&
                Objects.equals(previousStatus, that.previousStatus) &&
                Objects.equals(effectiveFromTime, that.effectiveFromTime) &&
                Objects.equals(effectiveToTime, that.effectiveToTime) &&
                Objects.equals(updatedBy, that.updatedBy) &&
                Objects.equals(elementGUIDAtEnd1, that.elementGUIDAtEnd1) &&
                Objects.equals(elementGUIDAtEnd2, that.elementGUIDAtEnd2) &&
                Objects.equals(lastOperationId, that.lastOperationId) &&
                Objects.equals(metadataCollectionId, that.metadataCollectionId) &&
                restatement == that.restatement &&
                Objects.equals(restatementReasons, that.restatementReasons);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(changeCategory, changeType, elementGUID, relationshipGUID, classificationName, typeName, version, changeTime, status, previousStatus, effectiveFromTime, effectiveToTime, updatedBy, elementGUIDAtEnd1, elementGUIDAtEnd2, lastOperationId, metadataCollectionId, restatement, restatementReasons);
    }
}
