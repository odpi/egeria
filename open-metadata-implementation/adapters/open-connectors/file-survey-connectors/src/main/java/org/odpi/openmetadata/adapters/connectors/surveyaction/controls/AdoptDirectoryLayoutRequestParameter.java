/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.controls;

import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.RequestParameterType;

import java.util.ArrayList;
import java.util.List;

/**
 * AdoptDirectoryLayoutRequestParameter describes the request parameters used by the Adopt Directory Layout
 * governance action service.
 */
public enum AdoptDirectoryLayoutRequestParameter
{
    /**
     * The layout to adopt, if it is not the layout proposed by the folder survey.
     */
    LAYOUT_TEMPLATE ("layoutTemplate",
                     "The layout to adopt, written as a template with one path on each line.  A path that ends in / is a directory.  If this is not set, the layout most recently proposed for the directory by the folder survey is adopted.  Set it to adopt a proposal that has been corrected by a steward.",
                     "string",
                     "run_{n:\\d+}/ [multiple]\nrun_{n:\\d+}/report.pdf"),

    /**
     * How violations of the layout are handled: enforced or advisory.
     */
    ENFORCEMENT_MODE ("enforcementMode",
                      "The enforcement mode ('enforced' or 'advisory') of the LayoutStandardRule that is created for the layout and governs the directory.  Other directories can then be linked to the same rule.  If it is not set, the rule is advisory.",
                      "string",
                      "enforced"),

    /**
     * The version of the layout.
     */
    VERSION_IDENTIFIER ("versionIdentifier",
                        "The version identifier of the DataFolderLayoutSpecification that is created for the layout.  It is part of the unique name of the specification, and of its path segments, so that more than one version of a layout can be in use at one time.  If it is not set, the version identifier is 1.0.",
                        "string",
                        "1.0"),

    /**
     * The lowest homogeneity of a proposal that may be adopted.
     */
    MINIMUM_HOMOGENEITY ("minimumHomogeneity",
                         "The lowest homogeneity (0-100) that a proposed layout must have to be adopted.  The default value is 0, which adopts any proposal.  It is not used when the layoutTemplate request parameter supplies the layout.",
                         "int",
                         "75"),
    ;

    public final String name;
    public final String description;
    public final String dataType;
    public final String example;


    /**
     * Create a specific Enum constant.
     *
     * @param name name of the request parameter
     * @param description description of the request parameter
     * @param dataType type of value of the request parameter
     * @param example example of the request parameter
     */
    AdoptDirectoryLayoutRequestParameter(String name,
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

        for (AdoptDirectoryLayoutRequestParameter requestParameter : AdoptDirectoryLayoutRequestParameter.values())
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
        return "AdoptDirectoryLayoutRequestParameter{ name=" + name + "}";
    }
}
