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
 * FingerprintAnnotationProperties describes properties that describe a fingerprint that captures the characteristics
 * of a data source in a single value.   The aim is to be able to quickly identify if the data has changed since the
 * last survey.  The fingerprint, fingerprintAlgorithm, hash and hashAlgorithm properties are inherited from
 * ReferenceableProperties and are calculated from content.  The changeFingerprint is calculated from the names, sizes
 * and modification times of files: it detects change cheaply but is not evidence that content is unaltered.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class FingerprintAnnotationProperties extends DataFieldAnnotationProperties
{
    private String changeFingerprint          = null;
    private String changeFingerprintAlgorithm = null;


    /**
     * Default constructor
     */
    public FingerprintAnnotationProperties()
    {
        super();
        super.typeName = OpenMetadataType.FINGERPRINT_ANNOTATION.typeName;
    }


    /**
     * Copy clone constructor
     *
     * @param template object to copy
     */
    public FingerprintAnnotationProperties(FingerprintAnnotationProperties template)
    {
        super(template);

        if (template != null)
        {
            changeFingerprint          = template.getChangeFingerprint();
            changeFingerprintAlgorithm = template.getChangeFingerprintAlgorithm();
        }
    }


    /**
     * Return the value that changes when the names, sizes or modification times of the files beneath a
     * directory change.  It is not calculated from the content of the files - that is the role of the
     * fingerprint and hash properties.
     *
     * @return string
     */
    public String getChangeFingerprint()
    {
        return changeFingerprint;
    }


    /**
     * Set up the value that changes when the names, sizes or modification times of the files beneath a
     * directory change.
     *
     * @param changeFingerprint string
     */
    public void setChangeFingerprint(String changeFingerprint)
    {
        this.changeFingerprint = changeFingerprint;
    }


    /**
     * Return the algorithm used to calculate the change fingerprint.
     *
     * @return string
     */
    public String getChangeFingerprintAlgorithm()
    {
        return changeFingerprintAlgorithm;
    }


    /**
     * Set up the algorithm used to calculate the change fingerprint.
     *
     * @param changeFingerprintAlgorithm string
     */
    public void setChangeFingerprintAlgorithm(String changeFingerprintAlgorithm)
    {
        this.changeFingerprintAlgorithm = changeFingerprintAlgorithm;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "FingerprintAnnotationProperties{" +
                "changeFingerprint='" + changeFingerprint + '\'' +
                ", changeFingerprintAlgorithm='" + changeFingerprintAlgorithm + '\'' +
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
        FingerprintAnnotationProperties that = (FingerprintAnnotationProperties) objectToCompare;
        return Objects.equals(changeFingerprint, that.changeFingerprint) &&
                Objects.equals(changeFingerprintAlgorithm, that.changeFingerprintAlgorithm);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(super.hashCode(), changeFingerprint, changeFingerprintAlgorithm);
    }
}
