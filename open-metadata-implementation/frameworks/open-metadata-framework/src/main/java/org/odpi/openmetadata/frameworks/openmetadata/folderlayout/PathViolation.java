/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

/**
 * PathViolation describes one place where a directory tree breaks its layout specification.
 *
 * @param violationType the kind of violation
 * @param offendingPath path of the file or directory that breaks the layout, relative to the directory that was
 *                      checked.  For a missing file or directory, this is the directory where it is missing
 *                      (an empty string for the checked directory itself).
 * @param expectedPattern the name pattern (or patterns) expected at the offending path.  For a violation in the
 *                        content of a file, this describes the field that is expected.
 * @param ruleId identifier of the rule in the specification that was broken (null if the rule has none)
 */
public record PathViolation(PathViolationType violationType,
                            String            offendingPath,
                            String            expectedPattern,
                            String            ruleId)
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
            case MISNAMED             -> location + " is badly named.  It has the form of " + expectedPattern + " but does not match it.";
            case TOO_MANY             -> location + " is an extra match for " + expectedPattern + ", which allows only one.";
            case MISSING_CONTENT_FIELD -> "The file " + location + " does not have " + expectedPattern + ".";
            case INVALID_CONTENT_VALUE -> "The file " + location + " has a value that is not valid.  Expected: " + expectedPattern + ".";
            case UNREADABLE_CONTENT    -> "The content of the file " + location + " cannot be checked.  Expected: " + expectedPattern + ".";
        };
    }
}
