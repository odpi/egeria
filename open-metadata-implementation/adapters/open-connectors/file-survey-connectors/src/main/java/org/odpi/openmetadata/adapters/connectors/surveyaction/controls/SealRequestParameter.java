/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.controls;


import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.RequestParameterType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * SealRequestParameter details the request parameters that control the sealing of content and the verification
 * of sealed content.  They are supported by the File Survey Service and the Folder Survey Service.
 */
public enum SealRequestParameter
{
    SEAL_ACTION ("sealAction",
                 "Set to 'SEAL' to seal the surveyed file or directory.  The survey reads every member of the content, writes a manifest that lists each one with its size, last modified time and SHA-256 content hash, and attaches a Sealed classification to the catalog entry.  Content that is already sealed is not sealed again; it is given a full verification instead.  The default value is 'NONE'.",
                 "string",
                 "SEAL"),

    SEAL_VERIFICATION ("sealVerification",
                       "Determines how sealed content is compared with its manifest.  The default value is 'QUICK', which compares the names, sizes and last modified times of the members without opening any file.  'FULL' also hashes the content of every member and compares it with the hash in the manifest.  'NONE' leaves sealed content unverified.",
                       "string",
                       "FULL"),

    SEAL_MANIFEST_DIRECTORY ("sealManifestDirectory",
                             "The directory where the manifest is written when content is sealed.  It must be outside the content being sealed, and should be somewhere that the engine host running later surveys can read.  The default value is 'seals', beneath the working directory of the engine host.  The location of each manifest is recorded in the Sealed classification, so this value is only used when sealing.",
                             "string",
                             "/mnt/governance/seals"),

    SEAL_ELEMENT_GUID ("sealElementGUID",
                       "Used with sealAction=SEAL by the Folder Survey Service to seal a catalogued file, directory or compound asset beneath the surveyed directory, rather than the surveyed directory itself.  It is the unique identifier of its catalog entry.",
                       "string",
                       "f1a8f6c8-0b0e-4a43-8f0f-1f4b1c3f8f10"),
    ;

    /**
     * The value of sealAction that seals the content.
     */
    public static final String SEAL = "SEAL";

    /**
     * The default directory for manifests.
     */
    public static final String DEFAULT_MANIFEST_DIRECTORY = "seals";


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
    SealRequestParameter(String name,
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
     * Return the value of this request parameter.
     *
     * @param requestParameters the request parameters supplied to the survey (may be null)
     * @return value, or null if it is not set
     */
    public String getValue(Map<String, String> requestParameters)
    {
        if (requestParameters != null)
        {
            String value = requestParameters.get(name);

            if ((value != null) && (! value.isBlank()))
            {
                return value.trim();
            }
        }

        return null;
    }


    /**
     * Retrieve all the defined request parameters
     *
     * @return list of request parameter types
     */
    public static List<RequestParameterType> getRequestParameterTypes()
    {
        List<RequestParameterType> requestParameterTypes = new ArrayList<>();

        for (SealRequestParameter requestParameter : SealRequestParameter.values())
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
        return "SealRequestParameter{ name=" + name + "}";
    }
}
