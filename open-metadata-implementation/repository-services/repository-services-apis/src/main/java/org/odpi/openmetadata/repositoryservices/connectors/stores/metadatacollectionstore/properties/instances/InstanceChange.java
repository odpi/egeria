/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDefCategory;

import java.util.Date;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * InstanceChange describes one version of an entity, relationship or classification that a repository has stored.
 * Each version is a change: the first version is the creation of the instance, a version with a status of DELETED
 * is its soft-delete and so on.  The change does not include the properties of the instance - they are retrieved
 * by reading the instance as of the change time.  A purge removes every version of an instance and so there is
 * no change that records it.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class InstanceChange
{
    private TypeDefCategory instanceCategory          = null;
    private String          instanceGUID              = null;
    private String          classificationName        = null;
    private String          typeName                  = null;
    private long            version                   = 0L;
    private Date            changeTime                = null;
    private InstanceStatus  status                    = null;
    private InstanceStatus  previousStatus            = null;
    private Date            effectiveFromTime         = null;
    private Date            effectiveToTime           = null;
    private Date            previousEffectiveFromTime = null;
    private Date            previousEffectiveToTime   = null;
    private String          updatedBy                 = null;
    private String          metadataCollectionId      = null;
    private String          entityOneGUID             = null;
    private String          entityTwoGUID             = null;
    private String          lastOperationId           = null;


    /**
     * Default constructor
     */
    public InstanceChange()
    {
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public InstanceChange(InstanceChange template)
    {
        if (template != null)
        {
            instanceCategory          = template.getInstanceCategory();
            instanceGUID              = template.getInstanceGUID();
            classificationName        = template.getClassificationName();
            typeName                  = template.getTypeName();
            version                   = template.getVersion();
            changeTime                = template.getChangeTime();
            status                    = template.getStatus();
            previousStatus            = template.getPreviousStatus();
            effectiveFromTime         = template.getEffectiveFromTime();
            effectiveToTime           = template.getEffectiveToTime();
            previousEffectiveFromTime = template.getPreviousEffectiveFromTime();
            previousEffectiveToTime   = template.getPreviousEffectiveToTime();
            updatedBy                 = template.getUpdatedBy();
            metadataCollectionId      = template.getMetadataCollectionId();
            entityOneGUID             = template.getEntityOneGUID();
            entityTwoGUID             = template.getEntityTwoGUID();
            lastOperationId           = template.getLastOperationId();
        }
    }


    /**
     * Return whether the instance is an entity, relationship or classification.
     *
     * @return TypeDefCategory
     */
    public TypeDefCategory getInstanceCategory()
    {
        return instanceCategory;
    }


    /**
     * Set up whether the instance is an entity, relationship or classification.
     *
     * @param instanceCategory value
     */
    public void setInstanceCategory(TypeDefCategory instanceCategory)
    {
        this.instanceCategory = instanceCategory;
    }


    /**
     * Return the unique identifier of the entity or relationship.  For a classification, it is the unique identifier of the entity that the classification is attached to.
     *
     * @return String
     */
    public String getInstanceGUID()
    {
        return instanceGUID;
    }


    /**
     * Set up the unique identifier of the entity or relationship.  For a classification, it is the unique identifier of the entity that the classification is attached to.
     *
     * @param instanceGUID value
     */
    public void setInstanceGUID(String instanceGUID)
    {
        this.instanceGUID = instanceGUID;
    }


    /**
     * Return the name of the classification - null for an entity or relationship.
     *
     * @return String
     */
    public String getClassificationName()
    {
        return classificationName;
    }


    /**
     * Set up the name of the classification - null for an entity or relationship.
     *
     * @param classificationName value
     */
    public void setClassificationName(String classificationName)
    {
        this.classificationName = classificationName;
    }


    /**
     * Return the name of the type of the instance.
     *
     * @return String
     */
    public String getTypeName()
    {
        return typeName;
    }


    /**
     * Set up the name of the type of the instance.
     *
     * @param typeName value
     */
    public void setTypeName(String typeName)
    {
        this.typeName = typeName;
    }


    /**
     * Return the version of the instance that this change created.
     *
     * @return long
     */
    public long getVersion()
    {
        return version;
    }


    /**
     * Set up the version of the instance that this change created.
     *
     * @param version value
     */
    public void setVersion(long version)
    {
        this.version = version;
    }


    /**
     * Return the time that this version of the instance became the latest version.
     *
     * @return Date
     */
    public Date getChangeTime()
    {
        return changeTime;
    }


    /**
     * Set up the time that this version of the instance became the latest version.
     *
     * @param changeTime value
     */
    public void setChangeTime(Date changeTime)
    {
        this.changeTime = changeTime;
    }


    /**
     * Return the status of this version of the instance.
     *
     * @return InstanceStatus
     */
    public InstanceStatus getStatus()
    {
        return status;
    }


    /**
     * Set up the status of this version of the instance.
     *
     * @param status value
     */
    public void setStatus(InstanceStatus status)
    {
        this.status = status;
    }


    /**
     * Return the status of the version of the instance that this version replaced - null if the repository has no earlier version.
     *
     * @return InstanceStatus
     */
    public InstanceStatus getPreviousStatus()
    {
        return previousStatus;
    }


    /**
     * Set up the status of the version of the instance that this version replaced - null if the repository has no earlier version.
     *
     * @param previousStatus value
     */
    public void setPreviousStatus(InstanceStatus previousStatus)
    {
        this.previousStatus = previousStatus;
    }


    /**
     * Return the time that this version of the instance is effective from - null means it has always been effective.
     *
     * @return Date
     */
    public Date getEffectiveFromTime()
    {
        return effectiveFromTime;
    }


    /**
     * Set up the time that this version of the instance is effective from - null means it has always been effective.
     *
     * @param effectiveFromTime value
     */
    public void setEffectiveFromTime(Date effectiveFromTime)
    {
        this.effectiveFromTime = effectiveFromTime;
    }


    /**
     * Return the time that this version of the instance is effective to - null means it does not expire.
     *
     * @return Date
     */
    public Date getEffectiveToTime()
    {
        return effectiveToTime;
    }


    /**
     * Set up the time that this version of the instance is effective to - null means it does not expire.
     *
     * @param effectiveToTime value
     */
    public void setEffectiveToTime(Date effectiveToTime)
    {
        this.effectiveToTime = effectiveToTime;
    }


    /**
     * Return the time that the version of the instance that this version replaced was effective from.
     *
     * @return Date
     */
    public Date getPreviousEffectiveFromTime()
    {
        return previousEffectiveFromTime;
    }


    /**
     * Set up the time that the version of the instance that this version replaced was effective from.
     *
     * @param previousEffectiveFromTime value
     */
    public void setPreviousEffectiveFromTime(Date previousEffectiveFromTime)
    {
        this.previousEffectiveFromTime = previousEffectiveFromTime;
    }


    /**
     * Return the time that the version of the instance that this version replaced was effective to.
     *
     * @return Date
     */
    public Date getPreviousEffectiveToTime()
    {
        return previousEffectiveToTime;
    }


    /**
     * Set up the time that the version of the instance that this version replaced was effective to.
     *
     * @param previousEffectiveToTime value
     */
    public void setPreviousEffectiveToTime(Date previousEffectiveToTime)
    {
        this.previousEffectiveToTime = previousEffectiveToTime;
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
     * Return the unique identifier of the metadata collection that is the home of the instance.
     *
     * @return String
     */
    public String getMetadataCollectionId()
    {
        return metadataCollectionId;
    }


    /**
     * Set up the unique identifier of the metadata collection that is the home of the instance.
     *
     * @param metadataCollectionId value
     */
    public void setMetadataCollectionId(String metadataCollectionId)
    {
        this.metadataCollectionId = metadataCollectionId;
    }


    /**
     * Return the unique identifier of the entity at end one of a relationship - null for an entity or classification.
     *
     * @return String
     */
    public String getEntityOneGUID()
    {
        return entityOneGUID;
    }


    /**
     * Set up the unique identifier of the entity at end one of a relationship - null for an entity or classification.
     *
     * @param entityOneGUID value
     */
    public void setEntityOneGUID(String entityOneGUID)
    {
        this.entityOneGUID = entityOneGUID;
    }


    /**
     * Return the unique identifier of the entity at end two of a relationship - null for an entity or classification.
     *
     * @return String
     */
    public String getEntityTwoGUID()
    {
        return entityTwoGUID;
    }


    /**
     * Set up the unique identifier of the entity at end two of a relationship - null for an entity or classification.
     *
     * @param entityTwoGUID value
     */
    public void setEntityTwoGUID(String entityTwoGUID)
    {
        this.entityTwoGUID = entityTwoGUID;
    }


    /**
     * Return the unique identifier of the operation that made the change - the changes made by one command share it.
     *
     * @return String
     */
    public String getLastOperationId()
    {
        return lastOperationId;
    }


    /**
     * Set up the unique identifier of the operation that made the change - the changes made by one command share it.
     *
     * @param lastOperationId value
     */
    public void setLastOperationId(String lastOperationId)
    {
        this.lastOperationId = lastOperationId;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "InstanceChange{" +
                "instanceCategory=" + instanceCategory +
                ", instanceGUID=" + instanceGUID +
                ", classificationName=" + classificationName +
                ", typeName=" + typeName +
                ", version=" + version +
                ", changeTime=" + changeTime +
                ", status=" + status +
                ", previousStatus=" + previousStatus +
                ", effectiveFromTime=" + effectiveFromTime +
                ", effectiveToTime=" + effectiveToTime +
                ", previousEffectiveFromTime=" + previousEffectiveFromTime +
                ", previousEffectiveToTime=" + previousEffectiveToTime +
                ", updatedBy=" + updatedBy +
                ", metadataCollectionId=" + metadataCollectionId +
                ", entityOneGUID=" + entityOneGUID +
                ", entityTwoGUID=" + entityTwoGUID +
                ", lastOperationId=" + lastOperationId +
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
        InstanceChange that = (InstanceChange) objectToCompare;
        return Objects.equals(instanceCategory, that.instanceCategory) &&
                Objects.equals(instanceGUID, that.instanceGUID) &&
                Objects.equals(classificationName, that.classificationName) &&
                Objects.equals(typeName, that.typeName) &&
                version == that.version &&
                Objects.equals(changeTime, that.changeTime) &&
                Objects.equals(status, that.status) &&
                Objects.equals(previousStatus, that.previousStatus) &&
                Objects.equals(effectiveFromTime, that.effectiveFromTime) &&
                Objects.equals(effectiveToTime, that.effectiveToTime) &&
                Objects.equals(previousEffectiveFromTime, that.previousEffectiveFromTime) &&
                Objects.equals(previousEffectiveToTime, that.previousEffectiveToTime) &&
                Objects.equals(updatedBy, that.updatedBy) &&
                Objects.equals(metadataCollectionId, that.metadataCollectionId) &&
                Objects.equals(entityOneGUID, that.entityOneGUID) &&
                Objects.equals(entityTwoGUID, that.entityTwoGUID) &&
                Objects.equals(lastOperationId, that.lastOperationId);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(instanceCategory, instanceGUID, classificationName, typeName, version, changeTime, status, previousStatus, effectiveFromTime, effectiveToTime, previousEffectiveFromTime, previousEffectiveToTime, updatedBy, metadataCollectionId, entityOneGUID, entityTwoGUID, lastOperationId);
    }
}
