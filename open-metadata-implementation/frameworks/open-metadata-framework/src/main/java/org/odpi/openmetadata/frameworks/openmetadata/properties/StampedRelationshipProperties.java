/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.properties;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.CertificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.ExceptionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.LicenseProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.lineage.LineageRelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * StampedRelationshipProperties describes a labeled relationship that can carry a fingerprint and/or hash that
 * represents the content of the relationship, or of the resources that it describes.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME,
        include = JsonTypeInfo.As.PROPERTY,
        property = "class")
@JsonSubTypes(
        {
                @JsonSubTypes.Type(value = CertificationProperties.class, name = "CertificationProperties"),
                @JsonSubTypes.Type(value = ExceptionProperties.class, name = "ExceptionProperties"),
                @JsonSubTypes.Type(value = LicenseProperties.class, name = "LicenseProperties"),
                @JsonSubTypes.Type(value = LineageRelationshipProperties.class, name = "LineageRelationshipProperties"),
        })
public class StampedRelationshipProperties extends LabeledRelationshipProperties
{
    private String fingerprint          = null;
    private String fingerprintAlgorithm = null;
    private Long   hash                 = null;
    private String hashAlgorithm        = null;


    /**
     * Default constructor
     */
    public StampedRelationshipProperties()
    {
        super();
        super.typeName = OpenMetadataType.STAMPED_RELATIONSHIP.typeName;
    }


    /**
     * Copy/clone constructor.  Retrieves values from the supplied template
     *
     * @param template element to copy
     */
    public StampedRelationshipProperties(StampedRelationshipProperties template)
    {
        super(template);

        if (template != null)
        {
            fingerprint          = template.getFingerprint();
            fingerprintAlgorithm = template.getFingerprintAlgorithm();
            hash                 = template.getHash();
            hashAlgorithm        = template.getHashAlgorithm();
        }
    }


    /**
     * Return the string value that represents the content of the relationship, or of the resources that it describes.
     *
     * @return string
     */
    public String getFingerprint()
    {
        return fingerprint;
    }


    /**
     * Set up the string value that represents the content of the relationship, or of the resources that it describes.
     *
     * @param fingerprint string
     */
    public void setFingerprint(String fingerprint)
    {
        this.fingerprint = fingerprint;
    }


    /**
     * Return the algorithm used to generate the fingerprint.
     *
     * @return string
     */
    public String getFingerprintAlgorithm()
    {
        return fingerprintAlgorithm;
    }


    /**
     * Set up the algorithm used to generate the fingerprint.
     *
     * @param fingerprintAlgorithm string
     */
    public void setFingerprintAlgorithm(String fingerprintAlgorithm)
    {
        this.fingerprintAlgorithm = fingerprintAlgorithm;
    }


    /**
     * Return the long value that represents the content of the relationship, or of the resources that it describes.
     *
     * @return long
     */
    public Long getHash()
    {
        return hash;
    }


    /**
     * Set up the long value that represents the content of the relationship, or of the resources that it describes.
     *
     * @param hash long
     */
    public void setHash(Long hash)
    {
        this.hash = hash;
    }


    /**
     * Return the algorithm used to generate the hash.
     *
     * @return string
     */
    public String getHashAlgorithm()
    {
        return hashAlgorithm;
    }


    /**
     * Set up the algorithm used to generate the hash.
     *
     * @param hashAlgorithm string
     */
    public void setHashAlgorithm(String hashAlgorithm)
    {
        this.hashAlgorithm = hashAlgorithm;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "StampedRelationshipProperties{" +
                "fingerprint='" + fingerprint + '\'' +
                ", fingerprintAlgorithm='" + fingerprintAlgorithm + '\'' +
                ", hash=" + hash +
                ", hashAlgorithm='" + hashAlgorithm + '\'' +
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
        StampedRelationshipProperties that = (StampedRelationshipProperties) objectToCompare;
        return Objects.equals(fingerprint, that.fingerprint) &&
                Objects.equals(fingerprintAlgorithm, that.fingerprintAlgorithm) &&
                Objects.equals(hash, that.hash) &&
                Objects.equals(hashAlgorithm, that.hashAlgorithm);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), fingerprint, fingerprintAlgorithm, hash, hashAlgorithm);
    }
}
