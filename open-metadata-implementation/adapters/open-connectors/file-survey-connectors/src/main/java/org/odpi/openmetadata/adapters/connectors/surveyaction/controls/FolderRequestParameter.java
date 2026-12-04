/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.controls;


import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.RequestParameterType;

import java.util.ArrayList;
import java.util.List;

/**
 * FolderRequestParameter details the request parameter supported by the Folder Surveyor.
 */
public enum FolderRequestParameter
{
    ANALYSIS_LEVEL ("analysisLevel",
                    "Determines the level of analysis to perform.  The default value is 'TOP_LEVEL_ONLY' which produces summary statistics for the top-level directory only. If it is set to 'ALL_FOLDERS' then there are statistics created for the top level directory, and all subdirectories.  If it set to 'TOP_LEVEL_AND_FILES' then statistics are created for the top-level directory and all files that are encountered.  Finally, if it is set to 'ALL_FOLDERS_AND_FILES' then statistics are created for all directories and files encountered.", "string", "ALL_FOLDERS"),

    LAYOUT_ANALYSIS ("layoutAnalysis",
                     "Determines how the layout of the files and directories under the surveyed directory is analysed.  The default value is 'VALIDATE', which checks the directory against its layout standard if it has one.  If it is set to 'VALIDATE_OR_PROPOSE' then a directory with no layout standard has a layout proposed for it.  If it is set to 'NONE' the layout is not analysed.", "string", "VALIDATE_OR_PROPOSE"),

    MAX_PATH_VIOLATIONS ("maxPathViolations",
                         "The maximum number of path violation annotations to create when the layout standard of the surveyed directory is enforced.  All of the violations are counted in the conformance score.  The default value is 100.", "int", "250"),

    COMPOUND_ASSET_FOLDING ("compoundAssetFolding",
                            "Determines whether compound assets are recognized.  A compound asset is a single data set that is stored as many files, such as an OpenFOAM case or a Zarr store.  The default value is 'FOLD', which reports each compound asset as one data set, with measurements that summarize the files inside it, and does not survey those files individually.  If it is set to 'NONE' then every file is surveyed individually.", "string", "FOLD"),

    COMPOUND_ASSET_RULES ("compoundAssetRules",
                          "Additional rules for recognizing compound assets.  They are added to the rules stored in the open metadata reference data, and a rule with the same name as a stored rule replaces it.  There is one rule per line (or separated by '|'), written as the rule's name, a colon and then its conditions separated by semicolons.", "string", "mesh-case: ruleType=directorySignature; requiredDirectories=mesh,results; deployedImplementationType=Mesh Case"),

    CHANGE_DETECTION ("changeDetection",
                      "Determines how the survey uses the change fingerprints recorded by earlier surveys of the same directory.  The default value is 'SKIP_UNCHANGED': a directory whose change fingerprint is the same as in an earlier survey is not profiled again - its figures are taken from that survey.  If it is set to 'FULL_RESCAN' then every directory is profiled again and new change fingerprints are recorded.  If it is set to 'NONE' then change fingerprints are neither used nor recorded.  Nothing is skipped when the analysisLevel asks for measurements of every folder or file.", "string", "FULL_RESCAN"),

    CHANGE_DETECTION_DEPTH ("changeDetectionDepth",
                            "The number of levels of directory, beneath the surveyed directory, that a change fingerprint is recorded for.  The default value is 2: the surveyed directory, the directories in it and the directories in those.  A larger value allows smaller parts of a changed directory tree to be skipped, at the cost of more annotations.", "int", "3"),

    CONTENT_FINGERPRINTS ("contentFingerprints",
                          "Determines whether the survey records content fingerprints.  The default value is 'NONE'.  If it is set to 'RECORD', the survey reads every file beneath the surveyed directory and records the SHA-256 hash of its content in the fingerprint property of the element that describes it, and records a fingerprint for the surveyed directory, and for each directory and compound asset catalogued beneath it, that is a hash of the relative paths and content of the files beneath it.  Two directories with the same fingerprint hold the same files with the same content.  The Mendel duplicate manager compares the fingerprints to find the directories that are copies of one another.",
                          "string",
                          "RECORD"),

    CANONICAL_PATH_NAME ("canonicalPathName",
                         "The path name of the surveyed directory that is used in the survey's results.  Every path name that the survey records is this value followed by the path beneath the surveyed directory, so that surveys run on machines that mount the files in different places describe the same files.  The default value is the pathName of the asset being surveyed.", "string", "/shared/cae/campaigns"),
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
    FolderRequestParameter(String name,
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
     * Retrieve all the defined request parameters
     *
     * @return list of request parameter types
     */
    public static List<RequestParameterType> getRequestParameterTypes()
    {
        List<RequestParameterType> requestParameterTypes = new ArrayList<>();

        for (FolderRequestParameter requestParameter : FolderRequestParameter.values())
        {
            requestParameterTypes.add(requestParameter.getRequestParameterType());
        }

        return requestParameterTypes;
    }



    /**
     * Return a summary of this enum to use in a service provider.
     *
     * @return request parameter type
     */
    public RequestParameterType getRequestParameterType()
    {
        RequestParameterType requestParameterType = new RequestParameterType();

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
        return "FolderRequestParameter{ name=" + name + "}";
    }
}
