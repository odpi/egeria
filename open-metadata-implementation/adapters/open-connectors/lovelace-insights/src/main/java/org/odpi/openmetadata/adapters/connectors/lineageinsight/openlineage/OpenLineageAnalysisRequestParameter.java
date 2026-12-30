/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.lineageinsight.openlineage;

import org.odpi.openmetadata.frameworks.opengovernance.controls.RequestParameter;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.RequestParameterType;

import java.util.ArrayList;
import java.util.List;

/**
 * OpenLineageAnalysisRequestParameter provides the request parameters supported by the OpenLineage analysis
 * Lovelace services.
 */
public enum OpenLineageAnalysisRequestParameter
{
    /**
     * Directory holding the OpenLineage log store.
     */
    LOG_STORE_DIRECTORY("logStoreDirectory",
                        "Directory holding the OpenLineage log store written by the file-based OpenLineage log store integration connector.  " +
                                "Used when no log store action target is supplied.",
                        "string",
                        "logs/openlineage"),

    /**
     * Number of days of history to analyse.
     */
    ANALYSIS_WINDOW_DAYS("analysisWindowDays",
                         "Number of days of history (ending now) to include in the analysis.  Events older than this are ignored.  " +
                                 "Set to 0 to analyse the whole log store.",
                         "integer",
                         "30"),

    /**
     * How datasets in the file namespace are matched to the catalogued files, folders and data sets.
     */
    FILE_MATCHING("fileMatching",
                  "How a dataset in the OpenLineage file namespace is matched to the files, folders and data sets in open metadata: " +
                          "ignoreHost (the default), fileSystem or hostName.  Use the same value as the fileMatching configuration property " +
                          "of the Open Lineage Cataloguer so that the analysis is attached to the assets that the cataloguer used.",
                  "string",
                  "ignoreHost"),

    /**
     * Other facet names that carry the content of the egeria_runRetry run facet.
     */
    RUN_RETRY_FACET_NAMES("runRetryFacetNames",
                          "A comma-separated list of the names of run facets that have the same fields as Egeria's egeria_runRetry facet.  " +
                                  "It is used when the log store is a directory of event files; a database log store resolves the facet names when it stores each event.",
                          "string",
                          "acme_retry"),

    /**
     * Other facet names that carry the content of the egeria_parametricSweep run facet.
     */
    PARAMETRIC_SWEEP_FACET_NAMES("parametricSweepFacetNames",
                                 "A comma-separated list of the names of run facets that have the same fields as Egeria's egeria_parametricSweep facet.  " +
                                         "It is used when the log store is a directory of event files; a database log store resolves the facet names when it stores each event.",
                                 "string",
                                 "acme_sweep"),

    /**
     * Name of the connection to use when an asset has more than one.
     */
    CONNECTION_NAME (RequestParameter.CONNECTION_NAME.name,
                     RequestParameter.CONNECTION_NAME.description,
                     RequestParameter.CONNECTION_NAME.dataType,
                     RequestParameter.CONNECTION_NAME.example),

    /**
     * Should the service fail if the named connection is not available?
     */
    STRICT_CONNECTION_NAME (RequestParameter.STRICT_CONNECTION_NAME.name,
                            RequestParameter.STRICT_CONNECTION_NAME.description,
                            RequestParameter.STRICT_CONNECTION_NAME.dataType,
                            RequestParameter.STRICT_CONNECTION_NAME.example),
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
    OpenLineageAnalysisRequestParameter(String name,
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

        for (OpenLineageAnalysisRequestParameter requestParameter : OpenLineageAnalysisRequestParameter.values())
        {
            requestParameterTypes.add(requestParameter.getRequestParameterType());
        }

        return requestParameterTypes;
    }


    /**
     * Return the request parameter type for this parameter.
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
        requestParameterType.setRequired(false);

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
        return "OpenLineageAnalysisRequestParameter{ name=" + name + "}";
    }
}
