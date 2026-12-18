/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.integration.basicfiles;


import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.ConfigurationPropertyType;

import java.util.ArrayList;
import java.util.List;

/**
 * BasicFilesMonitoringConfigurationProperty provides some standard definitions for configuration properties used to
 * pass properties
 * to connectors when they run.  Using standard names for request parameters wherever possible
 * helps to simplify the integration of governance services.
 */
public enum BasicFilesMonitoringConfigurationProperty
{
    NEW_FILE_PROCESS_NAME  ("newFileProcessName",
                            "Qualified name of the process to run each time a new file is detected and catalogued.",
                            "string",
                            "Coco:GovernanceActionProcess:ClinicalTrials:WeeklyMeasurements:Onboarding"),

    /**
     * The governance zones for a new file or folder that has no catalogued parent folder with zones of its own.
     */
    FALLBACK_ZONES ("fallbackZones",
                    "Comma-separated list of the governance zones for a new file or folder that has no catalogued parent folder with zones of its own.  When the nearest catalogued parent folder has zones, the new element is given exactly those zones and this property is not used.",
                    "array<string>",
                    "quarantine,landing-area"),

    /**
     * Controls whether a compound asset is catalogued as a single data set.
     */
    COMPOUND_ASSET_FOLDING ("compoundAssetFolding",
                            "Controls how compound assets are catalogued.  A compound asset is a single data set that is stored as many files, such as an OpenFOAM case or a Zarr store.  The default value is 'FOLD': each compound asset is catalogued as one DataFileCollection and the files inside it are not catalogued.  If it is set to 'NONE' then every file is catalogued individually.",
                            "string",
                            "NONE"),

    /**
     * Additional rules for recognizing compound assets.
     */
    COMPOUND_ASSET_RULES ("compoundAssetRules",
                          "Additional rules for recognizing compound assets.  They are added to the rules stored in the open metadata reference data, and a rule with the same name as a stored rule replaces it.  There is one rule per line (or separated by '|'), written as the rule's name, a colon and then its conditions separated by semicolons.",
                          "string",
                          "mesh-case: ruleType=directorySignature; requiredDirectories=mesh,results; deployedImplementationType=Mesh Case"),

    /**
     * Controls whether the connector works out the content relevance of each file that it catalogues.
     */
    CONTENT_RELEVANCE_ASSIGNMENT ("contentRelevanceAssignment",
                                  "Controls whether the connector works out the part that each file plays in the content that it belongs to (scratch, intermediate, backup and so on) and records it in a ContentRelevance classification on the file's catalog entry.  The default value is 'RULES': the content relevance rules in the open metadata reference data, plus any in the contentRelevanceRules configuration property, are tested against the file's name and the directories that it is in, and the first rule that matches decides the relevance class.  A file that no rule matches is not classified, and a ContentRelevance classification that is already on a catalog entry is never changed.  If it is set to 'NONE' then the connector does not add ContentRelevance classifications.",
                                  "string",
                                  "NONE"),

    /**
     * Controls whether the connector matches the files and directories that it finds against the layout
     * specifications that govern the monitored directory.
     */
    FOLDER_LAYOUT_MATCHING ("folderLayoutMatching",
                            "Controls whether the connector matches the files and directories that it finds against the layout specifications that govern the monitored directory.  The default value is 'SPECIFICATIONS': the connector reads the DataFolderLayoutSpecification of each governance definition (typically a LayoutStandardRule) that governs the directory's FileFolder.  It records the path names that it finds in the DirectorySchemaType attached to the FileFolder, with each PathSegmentAttribute linked to the PathSegmentSpecification that it matches, and it records the values of the tokens that the specification asks for as LiteralDataValues linked to the catalogued files.  It does not report violations - that is done by the folder survey.  If it is set to 'NONE' then the connector does not use the layout specifications.",
                            "string",
                            "NONE"),

    /**
     * Additional rules for working out the content relevance of a file.
     */
    CONTENT_RELEVANCE_RULES ("contentRelevanceRules",
                             "Additional rules for working out the content relevance of a file.  They are added to the rules stored in the open metadata reference data, and a rule with the same name as a stored rule replaces it.  The rules are used in the order of their names.  There is one rule per line (or separated by '|'), written as the rule's name, a colon and then its conditions separated by semicolons.  The conditions are relevanceClass, fileNames and directoryNames (comma-separated lists of names that may include * and ?) and confidence (1-100).",
                             "string",
                             "08-solver-scratch: relevanceClass=scratch; fileNames=*.dat; directoryNames=work; confidence=90"),

    /**
     * The OpenLineage namespace recorded with each catalogued file, folder and compound asset.
     */
    OPEN_LINEAGE_NAMESPACE ("openLineageNamespace",
                            "The OpenLineage namespace that the files in this directory are reported in.  It is stored in the namespacePath property of each file, folder and compound asset that the connector catalogues, alongside the canonical path name in the resourceName property.  Together they are the OpenLineage identity of the element, so that lineage from any machine that reports this namespace and the canonical path name is attached to it.  The default value is 'file'.",
                            "string",
                            "file"),

    /**
     * Controls what happens to a catalog entry when its file, directory or compound asset can not be found.
     */
    MISSING_RESOURCE_CONFIRMATION ("missingResourceConfirmation",
                                   "Controls what happens to the catalog entry for a file, directory or compound asset that can not be found.  The default value is 'SECOND_ABSENCE': the first time the resource is missing, the connector records a 'Missing Resource' request for action against the catalog entry and leaves it alone; the catalog entry is archived or deleted if the resource is still missing at the next refresh, and the request for action is removed if the resource is back.  One absence is not reliable evidence that a resource has gone, particularly on network storage.  If it is set to 'IMMEDIATE' then the catalog entry is archived or deleted the first time that the resource is missing.",
                                   "string",
                                   "IMMEDIATE"),
    ;

    public final String           name;
    public final String           description;
    public final String           dataType;
    public final String           example;


    /**
     * Create a specific Enum constant.
     *
     * @param name name of the request parameter
     * @param description description of the request parameter
     * @param dataType type of value of the request parameter
     * @param example example of the request parameter
     */
    BasicFilesMonitoringConfigurationProperty(String name,
                                              String description,
                                              String dataType,
                                              String example)
    {
        this.name        = name;
        this.description = description;
        this.dataType    = dataType;
        this.example     = example;
    }


    /**
     * Return the name of the request parameter.
     *
     * @return string name
     */
    public String getName()
    {
        return name;
    }


    /**
     * Return the description of the request parameter.
     *
     * @return text
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Return the data type for the request parameter.
     *
     * @return data type name
     */
    public String getDataType()
    {
        return dataType;
    }


    /**
     * Return an example of the request parameter to help users understand how to set it up.
     *
     * @return example
     */
    public String getExample()
    {
        return example;
    }


    /**
     * Retrieve all the defined configuration properties
     *
     * @return list
     */
    public static List<ConfigurationPropertyType> getConfigurationPropertyTypes()
    {
        List<ConfigurationPropertyType> configurationPropertyTypes = new ArrayList<>();

        for (BasicFilesMonitoringConfigurationProperty configurationProperty : BasicFilesMonitoringConfigurationProperty.values())
        {
            configurationPropertyTypes.add(configurationProperty.getConfigurationPropertyType());
        }

        return configurationPropertyTypes;
    }



    /**
     * Return a summary of this enum to use in a service provider.
     *
     * @return request parameter type
     */
    public ConfigurationPropertyType getConfigurationPropertyType()
    {
        ConfigurationPropertyType requestParameterType = new ConfigurationPropertyType();

        requestParameterType.setName(name);
        requestParameterType.setDescription(description);
        requestParameterType.setDataType(dataType);
        requestParameterType.setExample(example);

        return requestParameterType;
    }

    /**
     * Output of this enum class and main value.
     *
     * @return string showing enum value
     */
    @Override
    public String toString()
    {
        return "BasicFilesMonitoringConfigurationProperty{ name=" + name + "}";
    }
}
