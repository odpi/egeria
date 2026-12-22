/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

import java.util.List;

/**
 * LayoutToken describes one of the tokens in the name pattern of a path segment.  It is the in-memory form of
 * a PathSegmentToken relationship, the DataField that it links to and the data class of that DataField.
 *
 * @param tokenName name of the token in the name pattern
 * @param position position of the token in the name, starting from 1 (zero if it is not set)
 * @param recordValue is the value of the token recorded as a data value for each catalogued file or directory?
 * @param dataFieldGUID unique identifier of the DataField that describes the token (null if there is none)
 * @param dataFieldQualifiedName qualified name of the DataField
 * @param dataFieldDisplayName display name of the DataField
 * @param dataType data type of the DataField
 * @param dataClassGUID unique identifier of the data class that describes the values of the token (null if there is none)
 * @param valuePatterns regular expressions from the data class - a value must match one of them in full (may be null)
 * @param validValues values from the data class - a value must be one of them (may be null)
 */
public record LayoutToken(String       tokenName,
                          int          position,
                          boolean      recordValue,
                          String       dataFieldGUID,
                          String       dataFieldQualifiedName,
                          String       dataFieldDisplayName,
                          String       dataType,
                          String       dataClassGUID,
                          List<String> valuePatterns,
                          List<String> validValues)
{
    /**
     * Create a token that is not described by a DataField.
     *
     * @param tokenName name of the token in the name pattern
     * @param valuePatterns regular expressions - a value must match one of them in full (may be null)
     * @param validValues a value must be one of these (may be null)
     */
    public LayoutToken(String       tokenName,
                       List<String> valuePatterns,
                       List<String> validValues)
    {
        this(tokenName, 0, false, null, null, null, null, null, valuePatterns, validValues);
    }


    /**
     * Return the name used to recognize the same token in another path segment.  Two tokens are the same if they
     * are described by the same DataField and have the same name.
     *
     * @return key, or null if the token is not described by a DataField, and so is not shared
     */
    public String getSharedKey()
    {
        if (dataFieldGUID == null)
        {
            return null;
        }

        return dataFieldGUID + "::" + tokenName;
    }
}
