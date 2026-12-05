/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.properties;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.enums.SealStatus;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Date;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * SealedProperties provides the bean for the Sealed classification.  It is the evidence that the content
 * described by an element - a file, or the files in a directory - was sealed: recorded as it was at a point in
 * time and not expected to change again.  The members of the sealed content, with the size and content hash of
 * each one, are listed in a manifest; the classification says where the manifest is and holds its hash.
 * It also records when the content was last compared with the manifest, how thoroughly, and what was found.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class SealedProperties extends ClassificationBeanProperties
{
    private Date       sealedTime           = null;
    private String     sealedBy             = null;
    private String     manifestReference    = null;
    private String     manifestFingerprint  = null;
    private String     fingerprintAlgorithm = null;
    private Date       lastVerifiedTime     = null;
    private String     lastVerifiedBy       = null;
    private String     verificationLevel    = null;
    private SealStatus sealStatus           = null;


    /**
     * Default constructor
     */
    public SealedProperties()
    {
        super();
        super.typeName = OpenMetadataType.SEALED_CLASSIFICATION.typeName;
    }


    /**
     * Copy/clone constructor.
     *
     * @param template object to copy
     */
    public SealedProperties(SealedProperties template)
    {
        super(template);

        if (template != null)
        {
            sealedTime           = template.getSealedTime();
            sealedBy             = template.getSealedBy();
            manifestReference    = template.getManifestReference();
            manifestFingerprint  = template.getManifestFingerprint();
            fingerprintAlgorithm = template.getFingerprintAlgorithm();
            lastVerifiedTime     = template.getLastVerifiedTime();
            lastVerifiedBy       = template.getLastVerifiedBy();
            verificationLevel    = template.getVerificationLevel();
            sealStatus           = template.getSealStatus();
        }
    }


    /**
     * Return the time when the content was sealed.
     *
     * @return date
     */
    public Date getSealedTime()
    {
        return sealedTime;
    }


    /**
     * Set up the time when the content was sealed.
     *
     * @param sealedTime date
     */
    public void setSealedTime(Date sealedTime)
    {
        this.sealedTime = sealedTime;
    }


    /**
     * Return who, or what, sealed the content.
     *
     * @return string
     */
    public String getSealedBy()
    {
        return sealedBy;
    }


    /**
     * Set up who, or what, sealed the content.
     *
     * @param sealedBy string
     */
    public void setSealedBy(String sealedBy)
    {
        this.sealedBy = sealedBy;
    }


    /**
     * Return where to find the manifest that lists the members of the sealed content.
     *
     * @return string
     */
    public String getManifestReference()
    {
        return manifestReference;
    }


    /**
     * Set up where to find the manifest that lists the members of the sealed content.
     *
     * @param manifestReference string
     */
    public void setManifestReference(String manifestReference)
    {
        this.manifestReference = manifestReference;
    }


    /**
     * Return the hash of the manifest.
     *
     * @return string
     */
    public String getManifestFingerprint()
    {
        return manifestFingerprint;
    }


    /**
     * Set up the hash of the manifest.
     *
     * @param manifestFingerprint string
     */
    public void setManifestFingerprint(String manifestFingerprint)
    {
        this.manifestFingerprint = manifestFingerprint;
    }


    /**
     * Return the algorithm used to calculate the manifest fingerprint and the content hashes in the manifest.
     *
     * @return string
     */
    public String getFingerprintAlgorithm()
    {
        return fingerprintAlgorithm;
    }


    /**
     * Set up the algorithm used to calculate the manifest fingerprint and the content hashes in the manifest.
     *
     * @param fingerprintAlgorithm string
     */
    public void setFingerprintAlgorithm(String fingerprintAlgorithm)
    {
        this.fingerprintAlgorithm = fingerprintAlgorithm;
    }


    /**
     * Return the time when the content was last compared with its manifest.
     *
     * @return date
     */
    public Date getLastVerifiedTime()
    {
        return lastVerifiedTime;
    }


    /**
     * Set up the time when the content was last compared with its manifest.
     *
     * @param lastVerifiedTime date
     */
    public void setLastVerifiedTime(Date lastVerifiedTime)
    {
        this.lastVerifiedTime = lastVerifiedTime;
    }


    /**
     * Return who, or what, last compared the content with its manifest.
     *
     * @return string
     */
    public String getLastVerifiedBy()
    {
        return lastVerifiedBy;
    }


    /**
     * Set up who, or what, last compared the content with its manifest.
     *
     * @param lastVerifiedBy string
     */
    public void setLastVerifiedBy(String lastVerifiedBy)
    {
        this.lastVerifiedBy = lastVerifiedBy;
    }


    /**
     * Return how thorough the last verification was (QUICK or FULL).
     *
     * @return string
     */
    public String getVerificationLevel()
    {
        return verificationLevel;
    }


    /**
     * Set up how thorough the last verification was (QUICK or FULL).
     *
     * @param verificationLevel string
     */
    public void setVerificationLevel(String verificationLevel)
    {
        this.verificationLevel = verificationLevel;
    }


    /**
     * Return what the last verification found.
     *
     * @return enum
     */
    public SealStatus getSealStatus()
    {
        return sealStatus;
    }


    /**
     * Set up what the last verification found.
     *
     * @param sealStatus enum
     */
    public void setSealStatus(SealStatus sealStatus)
    {
        this.sealStatus = sealStatus;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "SealedProperties{" +
                "sealedTime=" + sealedTime +
                ", sealedBy='" + sealedBy + '\'' +
                ", manifestReference='" + manifestReference + '\'' +
                ", manifestFingerprint='" + manifestFingerprint + '\'' +
                ", fingerprintAlgorithm='" + fingerprintAlgorithm + '\'' +
                ", lastVerifiedTime=" + lastVerifiedTime +
                ", lastVerifiedBy='" + lastVerifiedBy + '\'' +
                ", verificationLevel='" + verificationLevel + '\'' +
                ", sealStatus=" + sealStatus +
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
        SealedProperties that = (SealedProperties) objectToCompare;
        return Objects.equals(sealedTime, that.sealedTime) &&
                Objects.equals(sealedBy, that.sealedBy) &&
                Objects.equals(manifestReference, that.manifestReference) &&
                Objects.equals(manifestFingerprint, that.manifestFingerprint) &&
                Objects.equals(fingerprintAlgorithm, that.fingerprintAlgorithm) &&
                Objects.equals(lastVerifiedTime, that.lastVerifiedTime) &&
                Objects.equals(lastVerifiedBy, that.lastVerifiedBy) &&
                Objects.equals(verificationLevel, that.verificationLevel) &&
                sealStatus == that.sealStatus;
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), sealedTime, sealedBy, manifestReference, manifestFingerprint, fingerprintAlgorithm, lastVerifiedTime, lastVerifiedBy, verificationLevel, sealStatus);
    }
}
