/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.opensurvey.measurements;

/**
 * DatabaseAccessStatus describes how far a survey was able to look inside a database that it found.
 */
public enum DatabaseAccessStatus
{
    /**
     * The database's schemas were surveyed.
     */
    SURVEYED("Surveyed", "The schemas in the database were surveyed."),

    /**
     * The database's schemas were surveyed, but some of the queries failed.
     */
    PARTIALLY_SURVEYED("Partially Surveyed", "The schemas in the database were surveyed, but some of the information about them could not be read."),

    /**
     * Only the statistics about the database as a whole were gathered.
     */
    MEASURED("Measured", "Only the statistics about the database as a whole were gathered because the survey stopped before surveying its schemas."),

    /**
     * The survey's userId is not allowed to connect to the database.
     */
    NO_ACCESS("No Access", "The userId used by the survey does not have access to the database.  Any statistics shown were supplied by the database server."),

    /**
     * The database is not accepting connections.
     */
    NOT_OPEN("Not Open", "The database is not accepting connections.  Any statistics shown were supplied by the database server."),

    /**
     * The survey of the database failed.
     */
    FAILED("Failed", "An unexpected failure prevented the database from being surveyed.  Any statistics shown were supplied by the database server."),

    ;

    private final String displayName;
    private final String description;


    /**
     * Create a specific Enum constant.
     *
     * @param displayName value shown in the survey report
     * @param description description of the status
     */
    DatabaseAccessStatus(String displayName,
                         String description)
    {
        this.displayName = displayName;
        this.description = description;
    }


    /**
     * Return the value shown in the survey report.
     *
     * @return string name
     */
    public String getDisplayName()
    {
        return displayName;
    }


    /**
     * Return the description of the status.
     *
     * @return text
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Output of this enum class and main value.
     *
     * @return string showing enum value
     */
    @Override
    public String toString()
    {
        return "DatabaseAccessStatus{" + displayName + "}";
    }
}
