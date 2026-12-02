/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.fileclassifier;

/**
 * CompoundAssetRuleType describes the kind of evidence that a compound asset rule looks for.  A compound asset
 * is a single logical data set that is stored as many files - for example a Zarr store or an OpenFOAM case.
 */
public enum CompoundAssetRuleType
{
    /**
     * The directory holds a particular combination of sub-directories and files.
     */
    DIRECTORY_SIGNATURE("directorySignature", "The directory holds a particular combination of sub-directories and files."),

    /**
     * The directory holds a marker file that identifies its format.
     */
    MARKER("marker", "The directory holds a marker file that identifies its format."),

    /**
     * The name of the directory identifies its format, typically through its suffix.
     */
    SUFFIX("suffix", "The name of the directory identifies its format, typically through its suffix."),

    /**
     * The directory holds a manifest file that lists and describes its content.
     */
    MANIFEST("manifest", "The directory holds a manifest file that lists and describes its content."),

    /**
     * Files in the same directory with the same base name and different file extensions form one data set.
     */
    SIBLING_PAIRING("siblingPairing", "Files in the same directory with the same base name and different file extensions form one data set."),
    ;

    private final String name;
    private final String description;


    /**
     * Constructor.
     *
     * @param name name used in rule definitions
     * @param description description
     */
    CompoundAssetRuleType(String name, String description)
    {
        this.name        = name;
        this.description = description;
    }


    /**
     * Return the name used in rule definitions.
     *
     * @return string
     */
    public String getName()
    {
        return name;
    }


    /**
     * Return the description of this type of rule.
     *
     * @return string
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Return the rule type with the supplied name.
     *
     * @param name name used in a rule definition
     * @return rule type, or null if the name is not recognized
     */
    public static CompoundAssetRuleType fromName(String name)
    {
        if (name != null)
        {
            for (CompoundAssetRuleType ruleType : CompoundAssetRuleType.values())
            {
                if (ruleType.name.equalsIgnoreCase(name.trim()))
                {
                    return ruleType;
                }
            }
        }

        return null;
    }


    /**
     * Output of this enum class and main value.
     *
     * @return string showing enum value
     */
    @Override
    public String toString()
    {
        return "CompoundAssetRuleType{" + name + '}';
    }
}
