/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.opensurvey.controls;

import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.AnnotationTypeType;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.FileDirectoryMetric;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.SurveyMetric;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;


/**
 * The SurveyFolderAnnotationType enum describes the annotation types used by the folder survey action service.
 */
public enum SurveyFolderAnnotationType implements AnnotationType
{
    MEASUREMENTS("Capture File Counts",
                 OpenMetadataType.RESOURCE_MEASURE_ANNOTATION.typeName,
                 AnalysisStep.PROFILING_ASSOCIATED_RESOURCES,
                 "Count up the number of files and directories under the surveyed directory that have specific characteristics.",
                 "Count the number of directories and files under the starting directory.",
                 FileDirectoryMetric.getMetrics()),

    PROFILE_FILE_EXTENSIONS("Profile File Extensions",
                 OpenMetadataType.RESOURCE_PROFILE_ANNOTATION.typeName,
                            AnalysisStep.PROFILING_ASSOCIATED_RESOURCES,
                            "Iterate through files under a directory (folder) and count the occurrences of each file extension.",
                 "The file extension often provides a hint as to the type of file.",
                 null),

    PROFILE_FILE_NAMES("Profile File Names to External Log",
                            OpenMetadataType.RESOURCE_PROFILE_LOG_ANNOTATION.typeName,
                            AnalysisStep.PRODUCE_INVENTORY,
                            "Iterate through files under a directory (folder) and count the occurrences of each file name.",
                            "Some file names indicate a file of special type/use.  This profile information is likely to be large so it is logged to a CSV File.",
                            null),

    PROFILE_FILE_TYPES("Profile File Types",
                       OpenMetadataType.RESOURCE_PROFILE_ANNOTATION.typeName,
                       AnalysisStep.PROFILING_ASSOCIATED_RESOURCES,
                       "Iterate through files under a directory (folder) and count the occurrences of each file type.",
                       "The file type is a category of file that describes its use.  The file types are defined as reference data in Egeria.",
                       null),

    PROFILE_ASSET_TYPES("Profile Asset Types",
                       OpenMetadataType.RESOURCE_PROFILE_ANNOTATION.typeName,
                        AnalysisStep.PROFILING_ASSOCIATED_RESOURCES,
                        "Iterate through files under a directory (folder) and count each potential asset type if they were to be catalogued in open metadata.",
                       "The asset type is an open metadata type.  This annotation identifies the numbers of each type of asset that will be created if the files were catalogued in the open metadata ecosystem.",
                       null),

    PROFILE_DEP_IMPL_TYPES("Profile Deployed Implementation Types",
                        OpenMetadataType.RESOURCE_PROFILE_ANNOTATION.typeName,
                           AnalysisStep.PROFILING_ASSOCIATED_RESOURCES,
                           "Iterate through files under a directory (folder) and count each potential deployed implementation type if they were to be catalogued in open metadata.",
                        "The deployed implementation type reflects the technology employed within this resource.  The deployed implementation type is defined as reference data in Egeria.",
                        null),

    MISSING_REF_DATA("Missing File Reference Data",
                       OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName,
                       AnalysisStep.PRODUCE_ACTIONS,
                       "List of files that could not be classified using the file reference data.",
                       "The survey service uses reference data to classify the purpose of files based on their file name.  This annotation captures all of the file names that could not be matched to the reference data. If any of these reveal files that are important to your organization then the reference data should be enhanced to include these files.",
                       null),

    INACCESSIBLE_FILES("Inaccessible files",
                     OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName,
                     AnalysisStep.PRODUCE_ACTIONS,
                     "List of files that the survey service was unable to retrieve the basic attributes for.",
                     "The survey service retrieves the basic attributes of a file as part of its profiling effort.  A file I/O error uses reference data to classify the purpose of files based on their file name.  This annotation captures all of the file names that could not be matched to the reference data. If any of these reveal files that are important to your organization then the reference data should be enhanced to include these files.",
                     null),

    DIRECTORY_LAYOUT_CONFORMANCE("Directory Layout Conformance",
                                 OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName,
                                 AnalysisStep.PROFILING_ASSOCIATED_RESOURCES,
                                 "How well the files and directories under the surveyed directory conform to its layout standard.",
                                 "The surveyed directory is governed by a layout standard: a governance definition (typically a LayoutStandardRule) with a DataFolderLayoutSpecification that describes the files and directories expected beneath it.  This annotation records the conformance score, which is the percentage of the files and directories checked that conform to it, and lists the violations.  There is one annotation for each layout standard that governs the directory.",
                                 null),

    PROPOSED_DIRECTORY_LAYOUT("Proposed Directory Layout",
                              OpenMetadataType.DIRECTORY_STRUCTURE_ANNOTATION.typeName,
                              AnalysisStep.PROFILING_ASSOCIATED_RESOURCES,
                              "The layout that the files and directories under the surveyed directory appear to follow.",
                              "The surveyed directory has no layout standard.  This annotation proposes one, based on the structure shared by most of the directories that sit in the same place in the directory tree.  The homogeneity is the percentage of those directories that share the structure.  The proposal is for a steward to review - nothing is checked until it is adopted as a layout specification that governs the directory.",
                              null),

    MISSING_REQUIRED_PATH("Missing Required Path",
                          OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName,
                          AnalysisStep.PRODUCE_ACTIONS,
                          "A file or directory that the layout standard of the surveyed directory requires is missing.",
                          "The layout standard of the surveyed directory is enforced.  This annotation requests action on a directory where nothing matches a file or directory that the layout standard requires.  The offendingPath is the directory where it is missing and the expectedPattern is the name pattern of the file or directory that is missing.",
                          null),

    UNEXPECTED_FILE("Unexpected File",
                    OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName,
                    AnalysisStep.PRODUCE_ACTIONS,
                    "A file whose name matches none of the files that the layout standard of the surveyed directory expects in its directory.",
                    "The layout standard of the surveyed directory is enforced.  This annotation requests action on one file that is not expected where it is.  A file whose name has the form of an expected name pattern is reported as a misnamed path instead.  The offendingPath is the file and the expectedPattern lists the name patterns of the files expected in its directory.",
                    null),

    UNEXPECTED_DIRECTORY("Unexpected Directory",
                         OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName,
                         AnalysisStep.PRODUCE_ACTIONS,
                         "A directory whose name matches none of the directories that the layout standard of the surveyed directory expects in its parent directory.",
                         "The layout standard of the surveyed directory is enforced.  This annotation requests action on one directory that is not expected where it is.  A file whose name has the form of an expected name pattern is reported as a misnamed path instead.  The offendingPath is the directory and the expectedPattern lists the name patterns of the directories expected in its parent directory.",
                         null),

    MISNAMED_PATH("Misnamed Path",
                  OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName,
                  AnalysisStep.PRODUCE_ACTIONS,
                  "A file or directory whose name has the form that the layout of the surveyed directory expects, but with a value that is not allowed.",
                  "The layout of the surveyed directory is enforced.  This annotation requests action on one file or directory whose name has the fixed text of an expected name pattern but does not match it - for example the value of one of its tokens is not valid, differs from the value of the same token in the directories above, or the name is in the wrong case.  The offendingPath is the file or directory and the expectedPattern is the name pattern that it resembles.",
                  null),

    TOO_MANY_PATH_MATCHES("Too Many Path Matches",
                          OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName,
                          AnalysisStep.PRODUCE_ACTIONS,
                          "An extra file or directory matches a name pattern that the layout standard of the surveyed directory allows only once.",
                          "The layout standard of the surveyed directory is enforced.  This annotation requests action on one file or directory that matches a name pattern that allows only one match, when another file or directory already matches it.  The offendingPath is the extra file or directory and the expectedPattern is the name pattern.",
                          null),

    MISSING_FILE_FIELD("Missing File Field",
                       OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName,
                       AnalysisStep.PRODUCE_ACTIONS,
                       "A file whose content does not have a field that the layout of the surveyed directory says it must have.",
                       "The layout of the surveyed directory is enforced.  This annotation requests action on one file that is missing a required field.  The fields that a file must have are described by the data structure linked to its path segment specification.  The offendingPath is the file and the expectedPattern describes the field.",
                       null),

    INVALID_FILE_FIELD("Invalid File Field",
                       OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName,
                       AnalysisStep.PRODUCE_ACTIONS,
                       "A file whose content has a field with a value that the layout of the surveyed directory does not allow.",
                       "The layout of the surveyed directory is enforced.  This annotation requests action on one file that has a field whose value is empty, too short, or does not match the patterns or values of the data class of the field.  The offendingPath is the file and the expectedPattern describes the field and the values that it may have.",
                       null),

    UNREADABLE_FILE_CONTENT("Unreadable File Content",
                            OpenMetadataType.PATH_VIOLATION_ANNOTATION.typeName,
                            AnalysisStep.PRODUCE_ACTIONS,
                            "A file whose content the layout of the surveyed directory describes, but which could not be read.",
                            "The layout of the surveyed directory is enforced.  This annotation requests action on one file whose content must have particular fields, but the file is too big to read, cannot be parsed, or is not a JSON object.  The offendingPath is the file.",
                            null),

    COMPOUND_ASSET("Compound Asset",
                   OpenMetadataType.RESOURCE_MEASURE_ANNOTATION.typeName,
                   AnalysisStep.PROFILING_ASSOCIATED_RESOURCES,
                   "A directory, or group of files, under the surveyed directory that is a single data set.",
                   "A compound asset is a single data set that is stored as many files, such as an OpenFOAM case or a Zarr store.  It is recognized by a compound asset rule.  This annotation names the rule, records what the rule found (the fold evidence) and summarizes the files inside the compound asset.  Those files are not surveyed individually.",
                   null),

    CHANGE_FINGERPRINT("Change Fingerprint",
                       OpenMetadataType.FINGERPRINT_ANNOTATION.typeName,
                       AnalysisStep.PROFILING_ASSOCIATED_RESOURCES,
                       "A fingerprint of the names, sizes and last modified times of the files and directories under a directory.",
                       "The change fingerprint of a directory is the same in two surveys if nothing beneath it has been added, removed, renamed, resized or rewritten.  A later survey uses it to skip a directory that has not changed.  The files are not opened: it is a change detector, not a hash of the content of the files, and it is not evidence that the content is unaltered.",
                       null),

    FORMAT_METADATA("Compound Asset Format Metadata",
                    OpenMetadataType.RESOURCE_MEASURE_ANNOTATION.typeName,
                    AnalysisStep.PROFILING_ASSOCIATED_RESOURCES,
                    "The description of the data that a manifest or header file inside a compound asset holds.",
                    "A compound asset often carries its own description: the manifest of an RO-Crate or data package, the metadata files of a Zarr store, the dictionaries of an OpenFOAM case or the header of an HDF5 file.  A format extractor has read that description: its title, the properties it declares and the files or groups it names.  Only the manifest or header is read, up to a byte budget; the data is not read.  The resourceProperties name the compound asset and the file that was read and hold the main values; the jsonProperties hold the whole description, including any notes on what could not be read.",
                    null),

    DECLARED_SCHEMA("Compound Asset Declared Schema",
                    OpenMetadataType.SCHEMA_ANALYSIS_ANNOTATION.typeName,
                    AnalysisStep.PROFILING_ASSOCIATED_RESOURCES,
                    "The fields, variables or data sets declared by a manifest or header file inside a compound asset.",
                    "The manifest or header names the fields in the data of the compound asset: the columns of the tables in a data package, the arrays of a Zarr store or the data sets of an HDF5 file.  The jsonProperties list each field with its container, data type and shape.  The schema is what the file declares; the data is not read to check it.",
                    null),

    CONTENT_FINGERPRINT("Content Fingerprint",
                        OpenMetadataType.RESOURCE_MEASURE_ANNOTATION.typeName,
                        AnalysisStep.PROFILING_ASSOCIATED_RESOURCES,
                        "A fingerprint of the content of the files under the surveyed directory.",
                        "The content fingerprint of a file is the SHA-256 hash of its content.  The content fingerprint of a directory is a hash of the relative paths and content fingerprints of the files beneath it, so two directories with the same fingerprint hold the same files with the same content, wherever they are and whenever they were written.  This annotation records the fingerprint of the surveyed directory, how many files were read and how many elements had their fingerprint property updated.  It is created when the contentFingerprints request parameter is RECORD.",
                        null),

    SEAL_VERIFICATION("Seal Verification",
                      OpenMetadataType.RESOURCE_MEASURE_ANNOTATION.typeName,
                      AnalysisStep.PROFILING_ASSOCIATED_RESOURCES,
                      "The result of comparing sealed content in, or beneath, the surveyed directory with the manifest written when it was sealed.",
                      "Sealed content is content that is not meant to change again.  Its members are listed in a manifest, with the size, last modified time and SHA-256 content hash of each one.  This annotation records what the survey found when it compared the content with the manifest: the status of the seal, how thorough the comparison was (QUICK compares names, sizes and last modified times; FULL also compares the content hashes) and how many members were checked, changed, missing or added.",
                      null),

    BROKEN_SEAL("Broken Seal",
                OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName,
                AnalysisStep.PRODUCE_ACTIONS,
                "Sealed content is not as it was when it was sealed, or its seal can not be verified.",
                "A member of the sealed content has changed or is missing, a file has been added to it, or its manifest has been altered - or the comparison could not be made because the manifest, or a member, can not be read.  Sealed content is evidence that was not meant to change, so this is a high severity integrity finding rather than routine change.  The actionProperties give the status, the verification level and the counts; the jsonProperties name the members affected.  If the verification level is QUICK, the comparison used sizes and last modified times only: run a FULL verification to find out whether the content itself is different.",
                null),
    ;


    public final String                    name;
    public final String                    openMetadataTypeName;
    public final AnalysisStep              analysisStep;
    public final String                    summary;
    public final String                    explanation;
    public final List<FileDirectoryMetric> metrics;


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
    SurveyFolderAnnotationType(String              name,
                               String              openMetadataTypeName,
                               AnalysisStep        analysisStep,
                               String              summary,
                               String              explanation,
                               List<FileDirectoryMetric>  metrics)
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
    public static List<AnnotationTypeType> getAnnotationTypeTypes()
    {
        List<AnnotationTypeType> annotationTypeTypes = new ArrayList<>();

        for (SurveyFolderAnnotationType atlasAnnotationType : SurveyFolderAnnotationType.values())
        {
            annotationTypeTypes.add(atlasAnnotationType.getAnnotationTypeType());
        }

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
        annotationTypeType.setAnalysisStepName(AnalysisStep.PROFILING_ASSOCIATED_RESOURCES.getName());
        annotationTypeType.setDescription(summary);
        annotationTypeType.setExplanation(explanation);

        if (metrics != null)
        {
            Map<String, String> metricsMap = new HashMap<>();

            for (FileDirectoryMetric fileDirectoryMetric : metrics)
            {
                metricsMap.put(fileDirectoryMetric.getDisplayName(), fileDirectoryMetric.getDescription());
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
        return "SurveyFolderAnnotationType{ name='" + name + "}";
    }
}
