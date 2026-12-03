/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.opensurvey.controls;

import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.AnnotationTypeType;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.FileMetric;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.SurveyMetric;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * The SurveyFileAnnotationType enum describes the annotation types used by the File survey action service.
 */
public enum SurveyFileAnnotationType implements AnnotationType
{
    MEASUREMENTS("Extract File Properties",
                 OpenMetadataType.RESOURCE_MEASURE_ANNOTATION.typeName,
                 AnalysisStep.MEASURE_RESOURCE,
                 "Extract properties from the file.",
                 "Extract the properties that visible through the standard File interface and classify the file using reference data.",
                 FileMetric.getMetrics()),

    DERIVE_SCHEMA_FROM_DATA("Derive Schema From Data",
                 OpenMetadataType.SCHEMA_ANALYSIS_ANNOTATION.typeName,
                 AnalysisStep.SCHEMA_EXTRACTION,
                 "Extract schema from column names and values.",
                 "The schema is built using the values in the first line of the CSV file.  The survey action service will attempt to derive the type of data in each column based on the values stored. If this is not possible the type of the column is assumed to be string.",
                 null),

    FORMAT_METADATA("Format Metadata",
                 OpenMetadataType.RESOURCE_MEASURE_ANNOTATION.typeName,
                 AnalysisStep.MEASURE_RESOURCE,
                 "The description of the data that a manifest, or the header of a scientific file, holds.",
                 "The file is a manifest (such as an RO-Crate, a Frictionless data package or a DVC pipeline) or is in a scientific format (such as HDF5, Zarr, STEP, an OpenFOAM dictionary or a CalculiX input deck).  A format extractor has read the description it carries: its title, the properties it declares and the files or groups it names.  Only the manifest or header is read, up to a byte budget; the data is not read.  The resourceProperties hold the main values and the jsonProperties hold the whole description, including any notes on what could not be read.",
                 null),

    DECLARED_SCHEMA("Declared Schema",
                 OpenMetadataType.SCHEMA_ANALYSIS_ANNOTATION.typeName,
                 AnalysisStep.MEASURE_RESOURCE,
                 "The fields, variables or data sets that a manifest, or the header of a scientific file, declares.",
                 "The manifest or header names the fields in the data: the columns of the tables in a data package, the variables of a clinical data set, the arrays of a Zarr store or the data sets of an HDF5 file.  The jsonProperties list each field with its container, data type and shape.  The schema is what the file declares; the data is not read to check it.",
                 null),

    SEAL_VERIFICATION("Seal Verification",
                      OpenMetadataType.RESOURCE_MEASURE_ANNOTATION.typeName,
                      AnalysisStep.MEASURE_RESOURCE,
                      "The result of comparing the sealed file with the manifest written when it was sealed.",
                      "Sealed content is content that is not meant to change again.  Its members are listed in a manifest, with the size, last modified time and SHA-256 content hash of each one.  This annotation records what the survey found when it compared the content with the manifest: the status of the seal, how thorough the comparison was (QUICK compares names, sizes and last modified times; FULL also compares the content hashes) and how many members were checked, changed, missing or added.",
                      null),

    BROKEN_SEAL("Broken Seal",
                OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName,
                AnalysisStep.PRODUCE_ACTIONS,
                "Sealed content is not as it was when it was sealed, or its seal can not be verified.",
                "A member of the sealed content has changed or is missing, a file has been added to it, or its manifest has been altered - or the comparison could not be made because the manifest, or a member, can not be read.  Sealed content is evidence that was not meant to change, so this is a high severity integrity finding rather than routine change.  The actionProperties give the status, the verification level and the counts; the jsonProperties name the members affected.  If the verification level is QUICK, the comparison used sizes and last modified times only: run a FULL verification to find out whether the content itself is different.",
                null),
    ;


    public final String             name;
    public final String             openMetadataTypeName;
    public final AnalysisStep       analysisStep;
    public final String             summary;
    public final String             explanation;
    public final List<SurveyMetric> metrics;


    /**
     * Create a specific Enum constant.
     *
     * @param name name of the annotation type
     * @param openMetadataTypeName the open metadata type used for this annotation type
     * @param analysisStep analysis step where this annotation is produced
     * @param summary short explanation of the annotation type
     * @param explanation explanation of the annotation type
     * @param metrics optional metrics
     */
    SurveyFileAnnotationType(String              name,
                             String              openMetadataTypeName,
                             AnalysisStep        analysisStep,
                             String              summary,
                             String              explanation,
                             List<SurveyMetric>  metrics)
    {
        this.name                 = name;
        this.openMetadataTypeName = openMetadataTypeName;
        this.analysisStep         = analysisStep;
        this.summary              = summary;
        this.explanation          = explanation;
        this.metrics              = metrics;
    }

    /**
     * Return the defined annotation types as a list of annotation type types.
     *
     * @return list
     */
    public static List<AnnotationTypeType> getCSVSurveyAnnotationTypeTypes()
    {
        List<AnnotationTypeType> annotationTypeTypes = new ArrayList<>();

        annotationTypeTypes.add(MEASUREMENTS.getAnnotationTypeType());
        annotationTypeTypes.add(DERIVE_SCHEMA_FROM_DATA.getAnnotationTypeType());

        return annotationTypeTypes;
    }


    /**
     * Return the defined annotation types as a list of annotation type types.
     *
     * @return list
     */
    public static List<AnnotationTypeType> getFileSurveyAnnotationTypeTypes()
    {
        List<AnnotationTypeType> annotationTypeTypes = new ArrayList<>();

        annotationTypeTypes.add(MEASUREMENTS.getAnnotationTypeType());
        annotationTypeTypes.add(FORMAT_METADATA.getAnnotationTypeType());
        annotationTypeTypes.add(DECLARED_SCHEMA.getAnnotationTypeType());

        return annotationTypeTypes;
    }

    /**
     * Return the name of the annotation type.
     *
     * @return string name
     */
    @Override
    public String getName()
    {
        return name;
    }


    /**
     * Return the analysis step that produces this type of annotation.
     *
     * @return analysis step name
     */
    @Override
    public String getAnalysisStep()
    {
        return analysisStep.getName();
    }


    /**
     * Return the name of the open metadata type used for this type of annotation.
     *
     * @return type name
     */
    @Override
    public String getOpenMetadataTypeName()
    {
        return openMetadataTypeName;
    }


    /**
     * Return the short description of the annotation type.
     *
     * @return text
     */
    @Override
    public String getSummary()
    {
        return summary;
    }


    /**
     * Return the description of the annotation type.
     *
     * @return text
     */
    @Override
    public String getExplanation()
    {
        return explanation;
    }


    /**
     * Return the expression used in the annotation type processing.
     *
     * @return string
     */
    @Override
    public String getExpression()
    {
        return null;
    }


    /**
     * Return the metrics created in the survey processing.
     *
     * @return metrics
     */
    @Override
    public Map<String,String> getMetrics()
    {
        if (metrics != null)
        {
            Map<String, String> metricsMap = new HashMap<>();
            for (SurveyMetric surveyMetric : metrics)
            {
                metricsMap.put(surveyMetric.getDisplayName(), surveyMetric.getDescription());
            }
            return metricsMap;
        }

        return null;
    }


    /**
     * Return the description of this annotation type that can be used in a Connector Provider for a
     * Survey Action Service.
     *
     * @return annotationType type
     */
    public AnnotationTypeType getAnnotationTypeType()
    {
        AnnotationTypeType annotationTypeType = new AnnotationTypeType();

        annotationTypeType.setName(name);
        annotationTypeType.setOpenMetadataTypeName(openMetadataTypeName);
        annotationTypeType.setAnalysisStepName(analysisStep.getName());
        annotationTypeType.setDescription(summary);
        annotationTypeType.setExplanation(explanation);

        if (metrics != null)
        {
            Map<String, String> metricsMap = new HashMap<>();

            for (SurveyMetric folderMetric : metrics)
            {
                metricsMap.put(folderMetric.getDisplayName(), folderMetric.getDescription());
            }

            annotationTypeType.setOtherPropertyValues(metricsMap);
        }

        return annotationTypeType;
    }


    /**
     * Output of this enum class and main value.
     *
     * @return string showing enum value
     */
    @Override
    public String toString()
    {
        return "SurveyFileAnnotationType{ name='" + name + "}";
    }
}
