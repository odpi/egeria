/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.remediation;


import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.RequestParameterType;

import java.util.ArrayList;
import java.util.List;

/**
 * RequestParameter provides definitions for request parameters used to pass properties
 * to governance actions when they run.  Using standard names for request parameters wherever necessary
 * helps to simplify the integration of governance services.
 */
public enum ZonePublisherRequestParameter
{
    PUBLISH_ZONES ("publishZones", "The list of governance zones that defines the asset's zone membership.  These zones replace any zones that were previously set up.", "array<string>", "zone1,zone2"),
    CASCADE ("cascade", "Set to true to make the same change to the elements beneath each action target: the folders and files in a folder, and the members of a collection, all the way down.", "boolean", "true"),
    PROTECTED_ZONES ("protectedZones", "The governance zones that protect an element beneath an action target from a cascaded change.  An element in one of these zones keeps its zones, and so does everything beneath it, unless the zones being published include that zone.  The default is quarantine.", "array<string>", "quarantine"),
    PREVIOUS_ZONES ("previousZones", "The governance zones that the asset was in before its zones were changed.  The service passes this on to the steps that follow it in a governance action process, so that a later step can put the asset back in the zones that it came from.", "array<string>", "zone1,zone2"),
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
    ZonePublisherRequestParameter(String name,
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

        requestParameterTypes.add(PUBLISH_ZONES.getRequestParameterType());
        requestParameterTypes.add(CASCADE.getRequestParameterType());
        requestParameterTypes.add(PROTECTED_ZONES.getRequestParameterType());

        return requestParameterTypes;
    }


    /**
     * Retrieve the request parameters that the service passes on to the steps that follow it.
     *
     * @return list of request parameter types
     */
    public static List<RequestParameterType> getProducedRequestParameterTypes()
    {
        List<RequestParameterType> requestParameterTypes = new ArrayList<>();

        requestParameterTypes.add(PREVIOUS_ZONES.getRequestParameterType());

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
        return "ZonePublisherRequestParameter{ name=" + name + "}";
    }
}
