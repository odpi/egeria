/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.refdata;

import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.CompoundAssetRuleDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.CompoundAssetRuleType;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CompoundAssetRule is the starter set of rules for recognizing compound assets: single logical data sets that
 * are stored as many files.  The rules are loaded into open metadata as valid metadata values for the
 * compoundAssetRule property, where more can be added.
 */
public enum CompoundAssetRule
{
    /**
     * An OpenFOAM case: a directory with constant and system directories and at least one time directory.
     */
    OPENFOAM_CASE("openfoam-case",
                  "OpenFOAM Case",
                  "An OpenFOAM simulation case.  The directory holds the constant and system directories and at least one time directory, such as 0.",
                  CompoundAssetRuleType.DIRECTORY_SIGNATURE,
                  null,
                  "constant,system",
                  "[0-9]*",
                  null,
                  null,
                  null,
                  null,
                  DeployedImplementationType.OPENFOAM_CASE.getDeployedImplementationType()),

    /**
     * A Zarr store identified by its version 3 metadata file.
     */
    ZARR_V3_STORE("zarr-v3-store",
                  "Zarr Store (version 3)",
                  "A Zarr version 3 store.  The directory holds a zarr.json metadata file; the arrays and their chunks are in the directories beneath it.",
                  CompoundAssetRuleType.MARKER,
                  null,
                  null,
                  null,
                  "zarr.json",
                  null,
                  null,
                  null,
                  DeployedImplementationType.ZARR_STORE.getDeployedImplementationType()),

    /**
     * A Zarr store identified by its version 2 metadata files.
     */
    ZARR_V2_STORE("zarr-v2-store",
                  "Zarr Store (version 2)",
                  "A Zarr version 2 store.  The directory holds a .zgroup, .zarray or .zmetadata file; the arrays and their chunks are in the directories beneath it.",
                  CompoundAssetRuleType.MARKER,
                  null,
                  null,
                  null,
                  null,
                  ".zgroup,.zarray,.zmetadata",
                  null,
                  null,
                  DeployedImplementationType.ZARR_STORE.getDeployedImplementationType()),

    /**
     * A Zarr store identified by the suffix of its directory name.
     */
    ZARR_DIRECTORY("zarr-directory",
                   "Zarr Store (by name)",
                   "A directory whose name ends in .zarr is a Zarr store.",
                   CompoundAssetRuleType.SUFFIX,
                   "*.zarr",
                   null,
                   null,
                   null,
                   null,
                   null,
                   null,
                   DeployedImplementationType.ZARR_STORE.getDeployedImplementationType()),

    /**
     * A Delta Lake table.
     */
    DELTA_LAKE_TABLE("delta-lake-table",
                     "Delta Lake Table",
                     "A Delta Lake table.  The directory holds the _delta_log directory; the data files are beside it.",
                     CompoundAssetRuleType.DIRECTORY_SIGNATURE,
                     null,
                     "_delta_log",
                     null,
                     null,
                     null,
                     null,
                     null,
                     DeployedImplementationType.DELTA_LAKE_TABLE.getDeployedImplementationType()),

    /**
     * An RO-Crate research object.
     */
    RO_CRATE("ro-crate",
             "RO-Crate",
             "A research object packaged as an RO-Crate.  The directory holds the ro-crate-metadata.json manifest that describes the files packaged with it.",
             CompoundAssetRuleType.MANIFEST,
             null,
             null,
             null,
             "ro-crate-metadata.json",
             null,
             null,
             null,
             DeployedImplementationType.RO_CRATE.getDeployedImplementationType()),

    /**
     * A Frictionless data package.
     */
    FRICTIONLESS_DATA_PACKAGE("frictionless-data-package",
                              "Frictionless Data Package",
                              "A Frictionless data package.  The directory holds the datapackage.json manifest that describes the data files packaged with it.",
                              CompoundAssetRuleType.MANIFEST,
                              null,
                              null,
                              null,
                              "datapackage.json",
                              null,
                              null,
                              null,
                              DeployedImplementationType.FRICTIONLESS_DATA_PACKAGE.getDeployedImplementationType()),

    /**
     * An XDMF file with the HDF5 file that holds its data.
     */
    XDMF_HDF5_PAIR("xdmf-hdf5-pair",
                   "XDMF with HDF5 data",
                   "An XDMF file describes the structure of the data held in an HDF5 file of the same name in the same directory.  Together they are one data set.",
                   CompoundAssetRuleType.SIBLING_PAIRING,
                   null,
                   null,
                   null,
                   null,
                   null,
                   "xdmf",
                   "h5,hdf5",
                   DeployedImplementationType.XDMF_DATA_SET.getDeployedImplementationType()),
    ;

    private final String                ruleName;
    private final String                displayName;
    private final String                description;
    private final CompoundAssetRuleType ruleType;
    private final String                directoryNamePattern;
    private final String                requiredDirectories;
    private final String                anyOfDirectories;
    private final String                requiredFiles;
    private final String                anyOfFiles;
    private final String                primaryExtension;
    private final String                companionExtensions;
    private final String                deployedImplementationType;


    /**
     * Constructor.
     *
     * @param ruleName unique name of the rule
     * @param displayName display name
     * @param description description
     * @param ruleType type of rule
     * @param directoryNamePattern glob pattern for the directory name
     * @param requiredDirectories comma-separated glob patterns, all of which must match a nested directory
     * @param anyOfDirectories comma-separated glob patterns, one of which must match a nested directory
     * @param requiredFiles comma-separated glob patterns, all of which must match a nested file
     * @param anyOfFiles comma-separated glob patterns, one of which must match a nested file
     * @param primaryExtension file extension of the file that leads a group of sibling files
     * @param companionExtensions comma-separated file extensions of the files that accompany it
     * @param deployedImplementationType deployed implementation type for the data set
     */
    CompoundAssetRule(String                ruleName,
                      String                displayName,
                      String                description,
                      CompoundAssetRuleType ruleType,
                      String                directoryNamePattern,
                      String                requiredDirectories,
                      String                anyOfDirectories,
                      String                requiredFiles,
                      String                anyOfFiles,
                      String                primaryExtension,
                      String                companionExtensions,
                      String                deployedImplementationType)
    {
        this.ruleName                   = ruleName;
        this.displayName                = displayName;
        this.description                = description;
        this.ruleType                   = ruleType;
        this.directoryNamePattern       = directoryNamePattern;
        this.requiredDirectories        = requiredDirectories;
        this.anyOfDirectories           = anyOfDirectories;
        this.requiredFiles              = requiredFiles;
        this.anyOfFiles                 = anyOfFiles;
        this.primaryExtension           = primaryExtension;
        this.companionExtensions        = companionExtensions;
        this.deployedImplementationType = deployedImplementationType;
    }


    /**
     * Return the unique name of the rule.
     *
     * @return string
     */
    public String getRuleName()
    {
        return ruleName;
    }


    /**
     * Return the display name of the rule.
     *
     * @return string
     */
    public String getDisplayName()
    {
        return displayName;
    }


    /**
     * Return the description of the rule.
     *
     * @return string
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Return the conditions of the rule, in the form used for the additional properties of its valid
     * metadata value.
     *
     * @return map of property name to value
     */
    public Map<String, String> getConditions()
    {
        Map<String, String> conditions = new HashMap<>();

        conditions.put(CompoundAssetRuleDefinition.RULE_TYPE, ruleType.getName());

        putValue(conditions, CompoundAssetRuleDefinition.DIRECTORY_NAME_PATTERN, directoryNamePattern);
        putValue(conditions, CompoundAssetRuleDefinition.REQUIRED_DIRECTORIES, requiredDirectories);
        putValue(conditions, CompoundAssetRuleDefinition.ANY_OF_DIRECTORIES, anyOfDirectories);
        putValue(conditions, CompoundAssetRuleDefinition.REQUIRED_FILES, requiredFiles);
        putValue(conditions, CompoundAssetRuleDefinition.ANY_OF_FILES, anyOfFiles);
        putValue(conditions, CompoundAssetRuleDefinition.PRIMARY_EXTENSION, primaryExtension);
        putValue(conditions, CompoundAssetRuleDefinition.COMPANION_EXTENSIONS, companionExtensions);
        putValue(conditions, CompoundAssetRuleDefinition.DEPLOYED_IMPLEMENTATION_TYPE, deployedImplementationType);

        return conditions;
    }


    /**
     * Add a value to a map if it is set.
     *
     * @param conditions map
     * @param propertyName name
     * @param value value
     */
    private void putValue(Map<String, String> conditions,
                          String              propertyName,
                          String              value)
    {
        if (value != null)
        {
            conditions.put(propertyName, value);
        }
    }


    /**
     * Return this rule in the form used by the compound asset detector.
     *
     * @return rule definition
     */
    public CompoundAssetRuleDefinition getRuleDefinition()
    {
        return new CompoundAssetRuleDefinition(ruleName, displayName, description, this.getConditions());
    }


    /**
     * Return all the starter rules in the form used by the compound asset detector.
     *
     * @return list of rule definitions
     */
    public static List<CompoundAssetRuleDefinition> getRuleDefinitions()
    {
        List<CompoundAssetRuleDefinition> ruleDefinitions = new ArrayList<>();

        for (CompoundAssetRule rule : CompoundAssetRule.values())
        {
            ruleDefinitions.add(rule.getRuleDefinition());
        }

        return ruleDefinitions;
    }


    /**
     * Output of this enum class and main value.
     *
     * @return string showing enum value
     */
    @Override
    public String toString()
    {
        return "CompoundAssetRule{" + ruleName + '}';
    }
}
