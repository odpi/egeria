/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.RequestParameterType;

import java.util.ArrayList;
import java.util.List;

/**
 * DecisionRecorderRequestParameter describes the request parameters used by the Decision Recorder governance action service.
 */
public enum DecisionRecorderRequestParameter
{
    /**
     * The name of the decision.
     */
    DECISION_TITLE ("decisionTitle",
                    "The display name of the decision.  The default names the governance action service that recorded it.",
                    "string",
                    "Release from quarantine"),

    /**
     * What was decided.
     */
    DECISION_SUMMARY ("decisionSummary",
                      "A summary of what was decided.",
                      "string",
                      "The data now meets its contract and has been returned to the zones that it came from."),

    /**
     * The state of the decision.
     */
    DECISION_DISPOSITION ("decisionDisposition",
                          "The disposition of the decision, such as approved or rejected.  The default is approved.",
                          "string",
                          "approved"),

    /**
     * Notes on the decision.
     */
    DECISION_NOTES ("decisionNotes",
                    "Notes to record with the decision.",
                    "string",
                    "Reviewed with the data owner."),

    /**
     * Where the signature for the decision is held.
     */
    SIGNATURE_RECORD_REFERENCE ("signatureRecordReference",
                                "A reference to the signature record for this decision in the system that holds it.  Where a regulated electronic signature is needed, the signature is made and kept in the validated system; the decision records where to find it and is not itself the signature.",
                                "string",
                                "eQMS:SIG-2026-004517"),

    /**
     * The action targets that the decision is about.
     */
    OUTCOME_ACTION_TARGET_NAMES ("outcomeActionTargetNames",
                                 "The names of the action targets that the decision is about (comma separated).  The decision is linked to each of them as an outcome.  The default is newAsset,*.  The other action targets - apart from the steward and sponsor - are linked to the decision as the elements that were assessed in making it.",
                                 "string",
                                 "newAsset"),

    /**
     * The request parameters to keep with the decision.
     */
    RECORDED_REQUEST_PARAMETERS ("recordedRequestParameters",
                                 "The names of the request parameters whose values are kept in the additional properties of the decision (comma separated).  In a governance action process this records what the earlier steps found.",
                                 "string",
                                 "contractName,contractResult,contractFindings"),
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
    DecisionRecorderRequestParameter(String name,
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

        for (DecisionRecorderRequestParameter requestParameter : DecisionRecorderRequestParameter.values())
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
        return "DecisionRecorderRequestParameter{ name=" + name + "}";
    }
}
