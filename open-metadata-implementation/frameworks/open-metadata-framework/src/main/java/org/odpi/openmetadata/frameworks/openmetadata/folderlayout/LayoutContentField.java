/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

import java.util.List;

/**
 * LayoutContentField describes one of the fields that the content of a file must have.  It is the in-memory form
 * of a DataField that is a member of the DataStructure linked to a path segment, and the data class of that
 * DataField.
 *
 * @param fieldName name of the field in the file (the display name of the DataField)
 * @param dataFieldGUID unique identifier of the DataField (may be null)
 * @param required must the field be present with a value?
 * @param minimumLength the shortest value allowed (zero for no limit)
 * @param valuePatterns regular expressions from the data class - a value must match one of them in full (may be null)
 * @param validValues values from the data class - a value must be one of them (may be null)
 */
public record LayoutContentField(String       fieldName,
                                 String       dataFieldGUID,
                                 boolean      required,
                                 int          minimumLength,
                                 List<String> valuePatterns,
                                 List<String> validValues)
{
    /**
     * Describe what is expected of the field, for a violation.
     *
     * @return text
     */
    public String getExpectation()
    {
        StringBuilder expectation = new StringBuilder("the field ").append(fieldName);

        if ((valuePatterns != null) && (! valuePatterns.isEmpty()))
        {
            expectation.append(" matching ").append(String.join(" or ", valuePatterns));
        }

        if ((validValues != null) && (! validValues.isEmpty()))
        {
            expectation.append(((valuePatterns != null) && (! valuePatterns.isEmpty())) ? " or one of " : " with one of ").append(String.join(", ", validValues));
        }

        if (minimumLength > 0)
        {
            expectation.append(" of at least ").append(minimumLength).append((minimumLength == 1) ? " character" : " characters");
        }
        else if ((required) && ((valuePatterns == null) || (valuePatterns.isEmpty())) && ((validValues == null) || (validValues.isEmpty())))
        {
            expectation.append(" with a value");
        }

        return expectation.toString();
    }
}
