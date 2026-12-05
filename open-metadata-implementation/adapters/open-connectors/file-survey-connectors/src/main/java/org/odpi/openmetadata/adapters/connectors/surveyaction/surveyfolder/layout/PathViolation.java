/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout;

/**
 * PathViolation describes one place where a directory tree breaks its layout.
 *
 * @param violationType the kind of violation
 * @param offendingPath path of the file or directory that breaks the layout, relative to the directory that was
 *                      checked.  For a missing file or directory, this is the directory where it is missing
 *                      (an empty string for the checked directory itself).
 * @param expectedPattern the name pattern (or patterns) expected at the offending path
 */
public record PathViolation(PathViolationType violationType,
                            String            offendingPath,
                            String            expectedPattern)
{
    /**
     * Return a description of the violation.
     *
     * @return text
     */
    public String getDescription()
    {
        String location = offendingPath.isEmpty() ? "the surveyed directory" : offendingPath;

        return switch (violationType)
        {
            case MISSING_REQUIRED     -> "Nothing in " + location + " matches the required " + expectedPattern + ".";
            case UNEXPECTED_FILE      -> "The file " + location + " is not expected here.  Expected: " + expectedPattern + ".";
            case UNEXPECTED_DIRECTORY -> "The directory " + location + " is not expected here.  Expected: " + expectedPattern + ".";
            case TOO_MANY             -> location + " is an extra match for " + expectedPattern + ", which allows only one.";
        };
    }
}
