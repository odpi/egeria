/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.folderlayout;

/**
 * PathViolationType describes the ways that a directory tree can break its layout specification.
 */
public enum PathViolationType
{
    /**
     * A required file or directory is missing.
     */
    MISSING_REQUIRED("Required file or directory is missing"),

    /**
     * A file is present whose name matches none of the files allowed in its directory.
     */
    UNEXPECTED_FILE("Unexpected file"),

    /**
     * A directory is present whose name matches none of the directories allowed in its parent directory.
     */
    UNEXPECTED_DIRECTORY("Unexpected directory"),

    /**
     * A file or directory has the shape of an allowed name, but one of its values is not valid, its case is
     * wrong, or one of its values is different from the value in the path above it.
     */
    MISNAMED("Badly named file or directory"),

    /**
     * More than one file or directory matches a segment that allows only one.
     */
    TOO_MANY("Too many matching files or directories"),

    /**
     * The content of a file does not have a field that it must have.
     */
    MISSING_CONTENT_FIELD("Required field is missing from file"),

    /**
     * A field in the content of a file has a value that is not valid.
     */
    INVALID_CONTENT_VALUE("Field in file has a value that is not valid"),

    /**
     * The content of a file must have particular fields, but the file is too big to read or cannot be parsed.
     */
    UNREADABLE_CONTENT("File content cannot be read");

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
