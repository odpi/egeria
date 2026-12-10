/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.openlineage.controls;

import org.odpi.openmetadata.frameworks.openmetadata.controls.FileSystemConfigurationProperty;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.ConfigurationPropertyType;

import java.util.ArrayList;
import java.util.List;

/**
 * OpenLineageCataloguerConfigurationProperty provides some standard definitions for configuration properties used to
 * control the amount of metadata that the Open Lineage Cataloguer integration connector creates as it receives
 * OpenLineage events.  Each property is a boolean that switches a class of metadata on or off.  The lineage
 * (processes, data assets and the data flows between them) and the run metrics on the processes are always catalogued.
 * The catalog templates used for new processes and data assets are described in {@link OpenLineageCataloguerTemplateType}.
 * The connector also recognizes the standard fileSystemName property: the logical name of the file system for the
 * files in an OpenLineage file namespace, which is part of their qualified names (as it is for the files connectors).
 */
public enum OpenLineageCataloguerConfigurationProperty
{
    /**
     * Create a TransientEmbeddedProcess element for each run of a job (linked to the job's process via ProcessHierarchy).
     */
    CATALOG_RUNS("catalogRuns",
                 "Create a TransientEmbeddedProcess element for each run of a job, owned by the job's process via a ProcessHierarchy relationship.  " +
                         "The run element records the status and timing of the run and the details of the run facets.  " +
                         "This is off by default because it creates a metadata element for every run; the run metrics are always " +
                         "maintained on the job's process regardless of this setting.",
                 "boolean",
                 "false",
                 false),

    /**
     * Link each run element to the datasets that the run read and wrote, as well as linking them to the job's process.
     */
    CATALOG_RUN_LINEAGE("catalogRunLineage",
                        "Create a TransientEmbeddedProcess element for each run of a job (as for catalogRuns) and link it to the datasets that the run " +
                                "read and wrote with the same lineage relationships that link the datasets to the job's process.  " +
                                "The lineage is still maintained on the job's process, so the job shows every dataset that any of its runs has used, " +
                                "and each run shows the datasets that it used.  This is off by default because it creates a metadata element, " +
                                "and a set of lineage relationships, for every run.",
                        "boolean",
                        "false",
                        false),

    /**
     * Whether a file inside a compound asset is bound to the compound asset's data set.
     */
    BIND_TO_COMPOUND_ASSETS("bindToCompoundAssets",
                            "Controls the lineage for a file that is not catalogued itself but is stored inside a compound asset (a data set stored as many files, " +
                                    "such as a Zarr store, that is catalogued as a single DataFileCollection).  If true (the default), the lineage is attached to the " +
                                    "DataFileCollection and the path of the file inside it is added to the innerPaths property of the lineage relationship.  " +
                                    "If false, a new asset is catalogued for the file.",
                            "boolean",
                            "true",
                            false),

    /**
     * How datasets in the file namespace are matched to the catalogued files, folders and data sets.
     */
    FILE_MATCHING("fileMatching",
                  "How a dataset in the OpenLineage file namespace is matched to the files, folders and data sets in open metadata.  " +
                          "The values are: ignoreHost (the default) - the host name in the namespace is ignored and the dataset is matched by its path name; " +
                          "fileSystem - as ignoreHost, and the path name is also mapped through the localMountPoint and canonicalMountPoint of each catalogued FileSystem; " +
                          "hostName - the host name is significant, so a dataset in a file://{host} namespace only matches an element that records " +
                          "that namespace and the dataset name in its namespacePath and resourceName properties.",
                  "string",
                  "ignoreHost",
                  false),

    /**
     * Create a schema (TabularSchemaType and TabularColumns) for a data asset from the schema dataset facet.
     */
    CATALOG_SCHEMAS("catalogSchemas",
                    "Create a schema (TabularSchemaType and TabularColumns) for a data asset from the schema dataset facet when the data asset has no schema.  " +
                            "The columns are needed for column-level lineage (DataMapping relationships) to be catalogued.",
                    "boolean",
                    "true",
                    false),

    /**
     * Capture input/output statistics and data quality metrics as annotations in a survey report.
     */
    CAPTURE_STATISTICS("captureStatistics",
                       "Capture the inputStatistics, outputStatistics and dataQualityMetrics facets as ResourceProfileAnnotations in a SurveyReport " +
                               "created for the run and linked to the data asset.",
                       "boolean",
                       "true",
                       false),

    /**
     * Capture data quality assertions and test results as quality annotations in a survey report.
     */
    CAPTURE_DATA_QUALITY("captureDataQuality",
                         "Capture the dataQualityAssertions input facet and the test run facet as QualityAnnotations in a SurveyReport " +
                                 "created for the run and linked to the data asset (or the process for the test run facet).",
                         "boolean",
                         "true",
                         false),

    /**
     * Maintain the DataScope classification on data assets written by the runs.
     */
    UPDATE_DATA_SCOPE("updateDataScope",
                      "Maintain the DataScope classification on the data assets written by each run.  The data collection start time is the " +
                              "first known write (restarted when the store is created, overwritten or truncated), the end time is the last known write, " +
                              "and the latest write statistics are recorded in the additional properties.",
                      "boolean",
                      "true",
                      false),

    /**
     * Create a request for action annotation when a run fails or is aborted.
     */
    ESCALATE_FAILURES("escalateFailures",
                      "Create a RequestForActionAnnotation, in a SurveyReport created for the run, when a FAIL or ABORT event is received.  " +
                              "The annotation records the error message and is linked to the job's process (and to the run, if runs are catalogued) " +
                              "as the elements that need attention.  Runs of governance action processes are not escalated because " +
                              "their failures are already recorded by the engine action.",
                      "boolean",
                      "true",
                      false),

    /**
     * How the parameter values of a run are recorded as data values.
     */
    PARAMETER_MATERIALIZATION("parameterMaterialization",
                              "How the parameter values of a run (from the executionParameters and egeria_parametricSweep run facets) are recorded as metadata elements when runs are catalogued.  " +
                                      "The values are: perParameter (the default) - one LiteralDataValue for each distinct value of each parameter in a job namespace, " +
                                      "linked to each run that used it with a ProcessingVariable relationship; " +
                                      "composite - one LiteralDataValue for each run, holding all of its parameter values in dataValueMap; " +
                                      "none - no data values are created.  The parameter values are always recorded in the additional properties of the run element.",
                              "string",
                              "perParameter",
                              false),

    /**
     * Other facet names that carry the content of the egeria_runRetry run facet.
     */
    RUN_RETRY_FACET_NAMES("runRetryFacetNames",
                          "A comma-separated list of the names of run facets that have the same fields as Egeria's egeria_runRetry facet " +
                                  "(priorRunId, attempt, reason, supersededDatasets).  A facet with one of these names is used when a run has no egeria_runRetry facet.",
                          "string",
                          "acme_retry",
                          false),

    /**
     * Other facet names that carry the content of the egeria_parametricSweep run facet.
     */
    PARAMETRIC_SWEEP_FACET_NAMES("parametricSweepFacetNames",
                                 "A comma-separated list of the names of run facets that have the same fields as Egeria's egeria_parametricSweep facet " +
                                         "(sweepName, sweepDescription, designPoint, parameters).  A facet with one of these names is used when a run has no egeria_parametricSweep facet.",
                                 "string",
                                 "acme_sweep",
                                 false),

    ;

    public final String  name;
    public final String  description;
    public final String  dataType;
    public final String  example;
    public final boolean isPlaceholder;


    /**
     * Create a specific Enum constant.
     *
     * @param name name of the request parameter
     * @param description description of the request parameter
     * @param dataType type of value of the request parameter
     * @param example example of the request parameter
     * @param isPlaceholder is this also used as a placeholder property?
     */
    OpenLineageCataloguerConfigurationProperty(String  name,
                                               String  description,
                                               String  dataType,
                                               String  example,
                                               boolean isPlaceholder)
    {
        this.name          = name;
        this.description   = description;
        this.dataType      = dataType;
        this.example       = example;
        this.isPlaceholder = isPlaceholder;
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
     * Return the description of the configuration property.
     *
     * @return text
     */
    public String getDescription()
    {
        return description;
    }


    /**
     * Return the data type for the configuration property.
     *
     * @return data type name
     */
    public String getDataType()
    {
        return dataType;
    }


    /**
     * Return an example of the configuration property to help users understand how to set it up.
     *
     * @return example
     */
    public String getExample()
    {
        return example;
    }


    /**
     * Return whether this value is also used as a placeholder property.
     *
     * @return boolean
     */
    public boolean isPlaceholder()
    {
        return isPlaceholder;
    }


    /**
     * Retrieve all the defined configuration properties
     *
     * @return list of configuration property types
     */
    public static List<ConfigurationPropertyType> getConfigurationPropertyTypes()
    {
        List<ConfigurationPropertyType> configurationPropertyTypes = new ArrayList<>();

        for (OpenLineageCataloguerConfigurationProperty configurationProperty : OpenLineageCataloguerConfigurationProperty.values())
        {
            configurationPropertyTypes.add(configurationProperty.getConfigurationPropertyType());
        }

        /*
         * The logical name of the file system for the files in an OpenLineage file namespace.
         */
        configurationPropertyTypes.add(FileSystemConfigurationProperty.FILE_SYSTEM_NAME.getConfigurationPropertyType());

        return configurationPropertyTypes;
    }


    /**
     * Return the names of the defined configuration properties.
     *
     * @return list of names
     */
    public static List<String> getRecognizedConfigurationProperties()
    {
        List<String> recognizedConfigurationProperties = new ArrayList<>();

        for (OpenLineageCataloguerConfigurationProperty configurationProperty : OpenLineageCataloguerConfigurationProperty.values())
        {
            recognizedConfigurationProperties.add(configurationProperty.getName());
        }

        recognizedConfigurationProperties.add(FileSystemConfigurationProperty.FILE_SYSTEM_NAME.getName());

        return recognizedConfigurationProperties;
    }


    /**
     * Return the configuration property type for this property.
     *
     * @return configuration property type
     */
    public ConfigurationPropertyType getConfigurationPropertyType()
    {
        ConfigurationPropertyType configurationPropertyType = new ConfigurationPropertyType();

        configurationPropertyType.setName(name);
        configurationPropertyType.setDescription(description);
        configurationPropertyType.setDataType(dataType);
        configurationPropertyType.setExample(example);
        configurationPropertyType.setRequired(isPlaceholder);

        return configurationPropertyType;
    }


    /**
     * Output of this enum class and main value.
     *
     * @return string showing enum value
     */
    @Override
    public String toString()
    {
        return "OpenLineageCataloguerConfigurationProperty{ name=" + name + "}";
    }
}
