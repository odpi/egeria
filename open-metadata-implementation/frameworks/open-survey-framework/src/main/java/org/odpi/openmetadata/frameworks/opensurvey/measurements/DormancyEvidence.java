/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.opensurvey.measurements;

/**
 * DormancyEvidence describes the basis for the modification times that a survey reports for a file or directory.
 * These times are used to judge how long the resource has been dormant (unchanged).  A file system does not always
 * supply them - for example, some network and object stores return the epoch (zero) - and a survey must never
 * substitute a value such as zero or the time of the survey because that would make the resource look either
 * ancient or freshly changed.  Instead, the survey leaves the times out and records that the dormancy is not established.
 */
public enum DormancyEvidence
{
    /**
     * The modification times were read from the file system.
     */
    MEASURED("measured", "The modification times were read from the file system."),

    /**
     * The file system did not supply modification times (or there are no files to measure), so no times are reported.
     */
    NOT_ESTABLISHED("notEstablished", "The file system did not supply modification times (or there are no files to measure), so no times are reported."),
    ;

    private final String name;
    private final String description;


    DormancyEvidence(String name, String description)
    {
        this.name        = name;
        this.description = description;
    }


    /**
     * Return the value stored in the annotation.
     *
     * @return string
     */
    public String getName()
    {
        return name;
    }


    /**
     * Return the description of the value.
     *
     * @return string
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Return the evidence value for a set of modification times.  The dormancy is measured only if every one
     * of the times is known.
     *
     * @param modificationTimes the times (Date or Long milliseconds) to be reported; null means not known
     * @return evidence value for the annotation
     */
    public static String getEvidence(Object... modificationTimes)
    {
        if ((modificationTimes == null) || (modificationTimes.length == 0))
        {
            return NOT_ESTABLISHED.getName();
        }

        for (Object modificationTime : modificationTimes)
        {
            if (modificationTime == null)
            {
                return NOT_ESTABLISHED.getName();
            }
        }

        return MEASURED.getName();
    }


    /**
     * JSON-style toString
     *
     * @return string
     */
    @Override
    public String toString()
    {
        return "DormancyEvidence{" + name + "}";
    }
}
