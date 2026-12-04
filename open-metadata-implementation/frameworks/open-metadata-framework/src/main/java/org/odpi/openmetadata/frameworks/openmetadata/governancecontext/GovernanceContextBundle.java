/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.governancecontext;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.Date;
import java.util.Objects;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * GovernanceContextBundle is the governance context of one element at a point in time, written in a canonical
 * form and identified by the fingerprint of that form.  Two bundles with the same fingerprint describe the same
 * governance context, whenever and wherever they were produced.  The times the bundle was requested for are
 * returned alongside the canonical bundle and are not part of it, so the fingerprint only changes when the
 * governance context does.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class GovernanceContextBundle
{
    private String elementGUID          = null;
    private Date   asOfTime             = null;
    private Date   effectiveTime        = null;
    private String bundleFormat         = null;
    private String fingerprintAlgorithm = null;
    private String fingerprint          = null;
    private String canonicalBundle      = null;


    /**
     * Default constructor
     */
    public GovernanceContextBundle()
    {
    }


    /**
     * Copy/clone constructor
     *
     * @param template object to copy
     */
    public GovernanceContextBundle(GovernanceContextBundle template)
    {
        if (template != null)
        {
            elementGUID          = template.getElementGUID();
            asOfTime             = template.getAsOfTime();
            effectiveTime        = template.getEffectiveTime();
            bundleFormat         = template.getBundleFormat();
            fingerprintAlgorithm = template.getFingerprintAlgorithm();
            fingerprint          = template.getFingerprint();
            canonicalBundle      = template.getCanonicalBundle();
        }
    }


    /**
     * Return the unique identifier of the element that the bundle describes.
     *
     * @return guid
     */
    public String getElementGUID()
    {
        return elementGUID;
    }


    /**
     * Set up the unique identifier of the element that the bundle describes.
     *
     * @param elementGUID guid
     */
    public void setElementGUID(String elementGUID)
    {
        this.elementGUID = elementGUID;
    }


    /**
     * Return the time that the repository was read as of.  This is the time supplied on the request, or the time
     * that the request was received if none was supplied.
     *
     * @return date/time
     */
    public Date getAsOfTime()
    {
        return asOfTime;
    }


    /**
     * Set up the time that the repository was read as of.
     *
     * @param asOfTime date/time
     */
    public void setAsOfTime(Date asOfTime)
    {
        this.asOfTime = asOfTime;
    }


    /**
     * Return the time used to select the elements, classifications and relationships that were effective.
     *
     * @return date/time
     */
    public Date getEffectiveTime()
    {
        return effectiveTime;
    }


    /**
     * Set up the time used to select the elements, classifications and relationships that were effective.
     *
     * @param effectiveTime date/time
     */
    public void setEffectiveTime(Date effectiveTime)
    {
        this.effectiveTime = effectiveTime;
    }


    /**
     * Return the name and version of the layout of the canonical bundle.
     *
     * @return string
     */
    public String getBundleFormat()
    {
        return bundleFormat;
    }


    /**
     * Set up the name and version of the layout of the canonical bundle.
     *
     * @param bundleFormat string
     */
    public void setBundleFormat(String bundleFormat)
    {
        this.bundleFormat = bundleFormat;
    }


    /**
     * Return the algorithm used to calculate the fingerprint.
     *
     * @return name
     */
    public String getFingerprintAlgorithm()
    {
        return fingerprintAlgorithm;
    }


    /**
     * Set up the algorithm used to calculate the fingerprint.
     *
     * @param fingerprintAlgorithm name
     */
    public void setFingerprintAlgorithm(String fingerprintAlgorithm)
    {
        this.fingerprintAlgorithm = fingerprintAlgorithm;
    }


    /**
     * Return the digest of the UTF-8 bytes of the canonical bundle, in lowercase hexadecimal.
     *
     * @return fingerprint
     */
    public String getFingerprint()
    {
        return fingerprint;
    }


    /**
     * Set up the digest of the UTF-8 bytes of the canonical bundle.
     *
     * @param fingerprint fingerprint
     */
    public void setFingerprint(String fingerprint)
    {
        this.fingerprint = fingerprint;
    }


    /**
     * Return the governance context as canonical JSON text.
     *
     * @return JSON text
     */
    public String getCanonicalBundle()
    {
        return canonicalBundle;
    }


    /**
     * Set up the governance context as canonical JSON text.
     *
     * @param canonicalBundle JSON text
     */
    public void setCanonicalBundle(String canonicalBundle)
    {
        this.canonicalBundle = canonicalBundle;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "GovernanceContextBundle{" +
                "elementGUID='" + elementGUID + '\'' +
                ", asOfTime=" + asOfTime +
                ", effectiveTime=" + effectiveTime +
                ", bundleFormat='" + bundleFormat + '\'' +
                ", fingerprintAlgorithm='" + fingerprintAlgorithm + '\'' +
                ", fingerprint='" + fingerprint + '\'' +
                ", canonicalBundle='" + canonicalBundle + '\'' +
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
        GovernanceContextBundle that = (GovernanceContextBundle) objectToCompare;
        return Objects.equals(elementGUID, that.elementGUID) &&
                Objects.equals(asOfTime, that.asOfTime) &&
                Objects.equals(effectiveTime, that.effectiveTime) &&
                Objects.equals(bundleFormat, that.bundleFormat) &&
                Objects.equals(fingerprintAlgorithm, that.fingerprintAlgorithm) &&
                Objects.equals(fingerprint, that.fingerprint) &&
                Objects.equals(canonicalBundle, that.canonicalBundle);
    }


    /**
     * Return hash code based on properties.
     *
     * @return int
     */
    @Override
    public int hashCode()
    {
        return Objects.hash(elementGUID, asOfTime, effectiveTime, bundleFormat, fingerprintAlgorithm, fingerprint, canonicalBundle);
    }
}
