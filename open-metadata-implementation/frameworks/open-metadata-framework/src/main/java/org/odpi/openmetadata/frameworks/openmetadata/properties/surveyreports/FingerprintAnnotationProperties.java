/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.NONE;
import static com.fasterxml.jackson.annotation.JsonAutoDetect.Visibility.PUBLIC_ONLY;

/**
 * FingerprintAnnotationProperties describes properties that describe a fingerprint that captures the characteristics
 * of a data source in a single value.   The aim is to be able to quickly identify if the data has changed since the
 * last survey.  The fingerprint, fingerprintAlgorithm, hash and hashAlgorithm properties are inherited from
 * ReferenceableProperties.
 */
@JsonAutoDetect(getterVisibility=PUBLIC_ONLY, setterVisibility=PUBLIC_ONLY, fieldVisibility=NONE)
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown=true)
public class FingerprintAnnotationProperties extends DataFieldAnnotationProperties
{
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
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "FingerprintAnnotationProperties{} " + super.toString();
    }
}
