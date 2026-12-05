/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout;

/**
 * PathViolationType lists the ways that a directory tree can break its layout.
 */
public enum PathViolationType
{
    /**
     * A required file or directory is missing.
     */
    MISSING_REQUIRED("Required file or directory is missing"),

    /**
     * A file is present whose name matches none of the files expected in its directory.
     */
    UNEXPECTED_FILE("Unexpected or badly named file"),

    /**
     * A directory is present whose name matches none of the directories expected in its parent directory.
     */
    UNEXPECTED_DIRECTORY("Unexpected or badly named directory"),

    /**
     * More than one file or directory matches a segment that allows only one.
     */
    TOO_MANY("Too many matching files or directories");

    private final String displayName;


    /**
     * Constructor.
     *
     * @param displayName name to show to people
     */
    PathViolationType(String displayName)
    {
        this.displayName = displayName;
    }


    /**
     * Return the name to show to people.
     *
     * @return name
     */
    public String getDisplayName()
    {
        return displayName;
    }
}
