/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.integration.openlineage;

/**
 * OpenLineageFileMatching describes how a dataset in the OpenLineage file namespace is matched to the files,
 * folders and data sets in open metadata.  The namespace is either "file" or names the host that the producer
 * read or wrote the file on ("file://{host}"), and the dataset name is the path name of the file on that host.
 * The catalogued elements record a path name (the pathName of a data store or the resourceName of a data set)
 * but not a host, and the same files are often seen from many hosts - each, possibly, through a different mount
 * point.  The choice is therefore between precision and finding the file whichever host reported it.
 */
public enum OpenLineageFileMatching
{
    /**
     * The host name is significant.  A dataset in the "file" namespace is matched to the elements with its path
     * name.  A dataset in a "file://{host}" namespace is only matched to an element that records that namespace
     * and name as its OpenLineage identity (namespacePath and resourceName), so files with the same path name on
     * different hosts are kept apart.
     */
    HOST_NAME("hostName",
              "The host name is significant: a dataset in a file://{host} namespace only matches an element that records that namespace and the dataset name in its namespacePath and resourceName properties.  A dataset in the file namespace (no host) is matched by its path name."),

    /**
     * The host name is ignored, and the path name is also mapped through the mount points of the catalogued file
     * systems, so that a file is found when its producer sees it beneath a different mount point to the one
     * recorded in the catalog.
     */
    FILE_SYSTEM("fileSystem",
                "The host name is ignored and the dataset is matched by its path name.  The path name is also tried with the localMountPoint at its start replaced by the canonicalMountPoint (and the reverse) of each catalogued FileSystem that has both properties set."),

    /**
     * The host name is ignored.  A dataset is matched to the elements with its path name, whichever host it was
     * reported from.
     */
    IGNORE_HOST("ignoreHost",
                "The host name is ignored and the dataset is matched by its path name exactly as the producer reported it."),
    ;

    private final String name;
    private final String description;


    /**
     * Constructor.
     *
     * @param name value used in configuration
     * @param description description of the matching
     */
    OpenLineageFileMatching(String name,
                            String description)
    {
        this.name        = name;
        this.description = description;
    }


    /**
     * Return the value used in configuration properties and request parameters.
     *
     * @return string
     */
    public String getName()
    {
        return name;
    }


    /**
     * Return the description of the matching.
     *
     * @return string
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Return the matching to use when none is configured.
     *
     * @return ignore host
     */
    public static OpenLineageFileMatching getDefault()
    {
        return IGNORE_HOST;
    }


    /**
     * Convert a configured value into the matching.  The comparison ignores case and accepts either the
     * configuration value (for example fileSystem) or the name of the enum constant (FILE_SYSTEM).
     *
     * @param value configured value
     * @return matching, or null if the value is null, blank or not recognized
     */
    public static OpenLineageFileMatching fromName(String value)
    {
        if ((value == null) || (value.isBlank()))
        {
            return null;
        }

        for (OpenLineageFileMatching fileMatching : OpenLineageFileMatching.values())
        {
            if ((fileMatching.name.equalsIgnoreCase(value.trim())) || (fileMatching.name().equalsIgnoreCase(value.trim())))
            {
                return fileMatching;
            }
        }

        return null;
    }


    /**
     * Standard toString method.
     *
     * @return print out of variables in a JSON-style
     */
    @Override
    public String toString()
    {
        return "OpenLineageFileMatching{" + name + "}";
    }
}
