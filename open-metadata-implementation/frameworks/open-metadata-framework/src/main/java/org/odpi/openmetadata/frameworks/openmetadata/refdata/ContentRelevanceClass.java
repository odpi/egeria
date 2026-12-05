/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.refdata;

import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;

import static org.odpi.openmetadata.frameworks.openmetadata.mapper.OpenMetadataValidValues.constructValidValueQualifiedName;

/**
 * ContentRelevanceClass defines the standard values for the relevanceClass property of the ContentRelevance
 * classification.  They describe the part that an element plays in the content that it belongs to, so that
 * scratch, intermediate and backup content can be told apart from the results.  The values are published as
 * valid metadata values, and so an organization can add its own.
 */
public enum ContentRelevanceClass
{
    /**
     * The content that the collection exists to hold - for example, the results of a simulation run, or the data that is published.
     */
    PRIMARY("primary",
            "The content that the collection exists to hold - for example, the results of a simulation run, or the data that is published.",
            "85dafa2d-713d-4e64-993e-31260420d5fc"),

    /**
     * Content that explains, configures or accompanies the primary content - for example, input decks, configuration, documentation and manifests.
     */
    SUPPORTING("supporting",
               "Content that explains, configures or accompanies the primary content - for example, input decks, configuration, documentation and manifests.",
               "b5d04d8c-e20c-488d-9066-f2c1fa72b828"),

    /**
     * Content produced on the way to the primary content that may be needed to restart or reproduce the work - for example, checkpoints and partial results.
     */
    INTERMEDIATE("intermediate",
                 "Content produced on the way to the primary content that may be needed to restart or reproduce the work - for example, checkpoints and partial results.",
                 "d48041e8-7821-4047-94b9-0648d49cad70"),

    /**
     * Temporary working content that has no lasting value - for example, temporary files, lock files, editor backups and debug output.
     */
    SCRATCH("scratch",
            "Temporary working content that has no lasting value - for example, temporary files, lock files, editor backups and debug output.",
            "16c03c19-93d2-41dc-8539-1e1c3821b553"),

    /**
     * Content calculated from the primary content that can be recreated from it - for example, summaries, plots, thumbnails and indexes.
     */
    DERIVED("derived",
            "Content calculated from the primary content that can be recreated from it - for example, summaries, plots, thumbnails and indexes.",
            "f9a6d0e3-3ab9-4114-88d9-224c2a8c878c"),

    /**
     * Content produced mechanically by a tool as a by-product - for example, build outputs, compiled code, caches and logs.
     */
    GENERATED("generated",
              "Content produced mechanically by a tool as a by-product - for example, build outputs, compiled code, caches and logs.",
              "b50e90de-45da-4e06-8c8c-cd28bfb9908a"),

    /**
     * An archive or backup copy of other content - for example, a compressed archive of a directory, or a dated copy of a file.
     */
    ARCHIVE("archive",
            "An archive or backup copy of other content - for example, a compressed archive of a directory, or a dated copy of a file.",
            "7ede681f-68e6-4c2e-872c-a2515478c61a"),

    /**
     * Write-once content that records what happened and must not change - for example, audit trails, signed manifests and sealed results.
     */
    AUDIT("audit",
          "Write-once content that records what happened and must not change - for example, audit trails, signed manifests and sealed results.",
          "7c403337-b414-4694-8bf7-9f7532040445"),

    /**
     * The content has been assessed and the part that it plays could not be established.
     */
    UNKNOWN("unknown",
            "The content has been assessed and the part that it plays could not be established.",
            "e26e5f5a-99b6-4e89-8098-53f8e270aa51"),

    ;

    private final String name;
    private final String description;
    private final String guid;


    /**
     * Constructor for individual enum value.
     *
     * @param name the name of the relevance class
     * @param description the description of the relevance class
     * @param guid the unique identifier of the valid value
     */
    ContentRelevanceClass(String name,
                          String description,
                          String guid)
    {
        this.name        = name;
        this.description = description;
        this.guid        = guid;
    }


    /**
     * Return the name of the value.
     *
     * @return string
     */
    public String getName()
    {
        return name;
    }


    /**
     * Return the description for this value.
     *
     * @return string
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Return the unique identifier for this value - used in ValidMetadataDefinition.
     *
     * @return string
     */
    public String getGUID()
    {
        return guid;
    }


    /**
     * Return the qualified name for this value.
     *
     * @return string
     */
    public String getQualifiedName()
    {
        return constructValidValueQualifiedName(null,
                                                OpenMetadataProperty.RELEVANCE_CLASS.name,
                                                null,
                                                name);
    }


    /**
     * Output of this enum class and main value.
     *
     * @return string showing enum value
     */
    @Override
    public String toString()
    {
        return "ContentRelevanceClass{" + name + '}';
    }
}
