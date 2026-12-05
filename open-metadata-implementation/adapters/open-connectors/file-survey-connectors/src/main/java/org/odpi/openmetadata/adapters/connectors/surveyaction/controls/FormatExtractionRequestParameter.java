/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.controls;


import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.RequestParameterType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * FormatExtractionRequestParameter details the request parameters that control the format extractors.  They are
 * supported by the File Survey Service and the Folder Survey Service.
 */
public enum FormatExtractionRequestParameter
{
    FORMAT_EXTRACTION ("formatExtraction",
                       "Determines whether the format extractors are used.  A format extractor reads the description that a manifest (such as an RO-Crate, a Frictionless data package or a DVC pipeline) or the header of a scientific file (such as HDF5, Zarr, STEP, an OpenFOAM dictionary or a CalculiX input deck) holds.  The default value is 'EXTRACT'.  If it is set to 'NONE' then no file is opened to read its format.", "string", "NONE"),

    FORMAT_BYTE_BUDGET ("formatByteBudget",
                        "The maximum number of bytes that a format extractor reads from one file.  A file that needs more is described as far as it was read, with a note that says so.  The default value is 1048576 (1 MiB).", "long", "262144"),
    ;

    /**
     * The value of formatExtraction that turns the format extractors on.
     */
    public static final String EXTRACT = "EXTRACT";

    /**
     * The value of formatExtraction that turns the format extractors off.
     */
    public static final String NONE = "NONE";

    /**
     * The default number of bytes read from one file.
     */
    public static final long DEFAULT_BYTE_BUDGET = 1024L * 1024L;

    /**
     * The smallest byte budget.  A smaller value is replaced by this one.
     */
    public static final long MIN_BYTE_BUDGET = 1024L;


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
    FormatExtractionRequestParameter(String name,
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
     * Are the format extractors turned on?  They are unless formatExtraction is NONE.
     *
     * @param requestParameters request parameters of the survey (may be null)
     * @return boolean
     */
    public static boolean isExtractionRequested(Map<String, String> requestParameters)
    {
        if ((requestParameters == null) || (requestParameters.get(FORMAT_EXTRACTION.name) == null))
        {
            return true;
        }

        return ! NONE.equalsIgnoreCase(requestParameters.get(FORMAT_EXTRACTION.name).trim());
    }


    /**
     * Return the number of bytes that a format extractor may read from one file.
     *
     * @param requestParameters request parameters of the survey (may be null)
     * @return byte budget
     */
    public static long getByteBudget(Map<String, String> requestParameters)
    {
        if ((requestParameters != null) && (requestParameters.get(FORMAT_BYTE_BUDGET.name) != null))
        {
            try
            {
                long byteBudget = Long.parseLong(requestParameters.get(FORMAT_BYTE_BUDGET.name).trim());

                if (byteBudget > 0)
                {
                    return Math.max(byteBudget, MIN_BYTE_BUDGET);
                }
            }
            catch (NumberFormatException notANumber)
            {
                /*
                 * The default is used.
                 */
            }
        }

        return DEFAULT_BYTE_BUDGET;
    }


    /**
     * Retrieve all the defined request parameters
     *
     * @return list of request parameter types
     */
    public static List<RequestParameterType> getRequestParameterTypes()
    {
        List<RequestParameterType> requestParameterTypes = new ArrayList<>();

        for (FormatExtractionRequestParameter requestParameter : FormatExtractionRequestParameter.values())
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
        return "FormatExtractionRequestParameter{ name=" + name + "}";
    }
}
