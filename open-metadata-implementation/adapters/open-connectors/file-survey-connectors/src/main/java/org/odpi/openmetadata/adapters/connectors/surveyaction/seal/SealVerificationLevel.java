/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.seal;

/**
 * SealVerificationLevel describes how thoroughly sealed content is compared with its manifest.
 */
public enum SealVerificationLevel
{
    /**
     * The sealed content is not verified.
     */
    NONE,

    /**
     * The names, sizes and last modified times of the members are compared with the manifest.  No file is opened.
     */
    QUICK,

    /**
     * The names and sizes of the members are compared with the manifest, and the content of each member is
     * hashed and compared with the hash in the manifest.
     */
    FULL;


    /**
     * Return the level that a request parameter value asks for.
     *
     * @param value value of the request parameter (may be null)
     * @return level - QUICK if the value is null, blank or not recognized
     */
    public static SealVerificationLevel fromRequestParameter(String value)
    {
        if (value != null)
        {
            for (SealVerificationLevel level : SealVerificationLevel.values())
            {
                if (level.name().equalsIgnoreCase(value.trim()))
                {
                    return level;
                }
            }
        }

        return QUICK;
    }
}
