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
