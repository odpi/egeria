/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.integration.bitol.contractevaluator;

import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.RequestParameterType;

import java.util.ArrayList;
import java.util.List;

/**
 * ODCSContractEvaluatorRequestParameter describes the request parameters used by the ODCS Contract Evaluator governance action service.
 */
public enum ODCSContractEvaluatorRequestParameter
{
    /**
     * The contract to use.
     */
    CONTRACT_GUID ("contractGUID",
                   "The unique identifier of the Agreement that holds the contract to check the asset against.  If this is not set, and no action target called contract is supplied, the contract is found from the contractId request parameter or, failing that, from the agreement items that the asset belongs to.",
                   "string",
                   "f3b2c8a4-6d53-4e0c-9c2a-0a4c1d1f8e11"),

    /**
     * The identifier of the contract in its ODCS document.
     */
    CONTRACT_ID ("contractId",
                 "The id of the contract from its ODCS document.  Each version of a contract is a separate Agreement; the version named in the contractVersion request parameter is used or, if that is not set, the highest version.",
                 "string",
                 "53581432-6c55-4ba2-a65f-72344a91553a"),

    /**
     * The version of the contract.
     */
    CONTRACT_VERSION ("contractVersion",
                      "The version of the contract to use when the contract is named with the contractId request parameter.",
                      "string",
                      "1.1.0"),

    /**
     * The schema object that describes the asset.
     */
    SCHEMA_OBJECT_NAME ("schemaObjectName",
                        "The name of the schema object in the contract that describes the asset.  If this is not set, the agreement item identifier on the link between the contract and the asset is used when it names a schema object; otherwise the asset is checked against every schema object in the contract.",
                        "string",
                        "kpis"),

    /**
     * The steward to pass on.
     */
    STEWARD_GUID ("stewardGUID",
                  "The unique identifier of the person, team or role to pass on as the steward action target, for the steps of a governance action process that follow the evaluation.  It is ignored if a steward action target is supplied.",
                  "string",
                  "a9c1c7b0-0c9d-4f0e-8a52-6f1b9a2c7d10"),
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
    ODCSContractEvaluatorRequestParameter(String name,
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

        for (ODCSContractEvaluatorRequestParameter requestParameter : ODCSContractEvaluatorRequestParameter.values())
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
        return "ODCSContractEvaluatorRequestParameter{ name=" + name + "}";
    }
}
