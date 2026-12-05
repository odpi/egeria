/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors;

import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationProperties;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyFileAnnotationType;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassification;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassifier;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyActionServiceConnector;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.DormancyEvidence;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.FileMeasurement;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.FileMetric;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourcePhysicalStatusAnnotationProperties;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * FileStatsExtractor uses the FileClassifier to extract the stats about a file and then convert them into a list of
 * annotation.
 */
public class FileStatsExtractor
{
    final private File file;
    final private SurveyActionServiceConnector surveyActionServiceConnector;
    final private FileClassifier fileClassifier;
    final private String subjectName;


    /**
     * Constructor captures the file that is to be analysed - where it is the asset being surveyed.
     *
     * @param file file to analyse
     */
    public FileStatsExtractor(File                         file,
                              FileClassifier               fileClassifier,
                              SurveyActionServiceConnector surveyActionServiceConnector)
    {
        this(file, fileClassifier, surveyActionServiceConnector, null);
    }


    /**
     * Constructor captures the file that is to be analysed - where it is one of several files measured in the
     * same survey, such as the files in a surveyed folder.  The measurements are all attached to the survey's
     * asset, so the subject name is what tells their qualified names apart.
     *
     * @param file file to analyse
     * @param subjectName what the annotation is about - the file's path within the surveyed folder
     */
    public FileStatsExtractor(File                         file,
                              FileClassifier               fileClassifier,
                              SurveyActionServiceConnector surveyActionServiceConnector,
                              String                       subjectName)
    {
        this.file = file;
        this.fileClassifier = fileClassifier;
        this.surveyActionServiceConnector = surveyActionServiceConnector;
        this.subjectName = subjectName;
    }


    public AnnotationProperties getAnnotation() throws InvalidParameterException,
                                                       PropertyServerException,
                                                       UserNotAuthorizedException,
                                                       IOException
    {
        FileClassification fileClassification = fileClassifier.classifyFile(file);

        ResourcePhysicalStatusAnnotationProperties measurementAnnotation = new ResourcePhysicalStatusAnnotationProperties();

        /*
         * setUpAnnotation() rather than the individual setters: it fills out the annotation's identity - the
         * qualified name above all - as well as the descriptive fields.  Setting the descriptive fields alone
         * leaves the annotation with no qualified name, and the annotation store refuses it with
         * OPEN-METADATA-400-004, which fails the whole survey after the file has already been read.
         */
        surveyActionServiceConnector.setUpAnnotation(measurementAnnotation, SurveyFileAnnotationType.MEASUREMENTS, subjectName);
        measurementAnnotation.setResourceCreateTime(fileClassification.getCreationTime());
        measurementAnnotation.setResourceUpdateTime(fileClassification.getLastModifiedTime());

        /*
         * The time the file was last accessed is deliberately left out.  Reading a file - by this survey, a
         * backup, an indexer such as Spotlight - changes it, so it would make every survey of an unchanged file
         * look different, which defeats the reuse of annotations and the adaptive survey schedule.
         */
        measurementAnnotation.setSize(fileClassification.getFileSize());

        Map<String, String> dataSourceProperties = new HashMap<>();

        dataSourceProperties.put(FileMetric.FILE_NAME.displayName, fileClassification.getFileName());
        dataSourceProperties.put(FileMetric.PATH_NAME.displayName, fileClassification.getCanonicalPathName());
        dataSourceProperties.put(FileMetric.FILE_EXTENSION.displayName, fileClassification.getFileExtension());
        dataSourceProperties.put(FileMetric.FILE_TYPE.displayName, fileClassification.getFileType());
        dataSourceProperties.put(FileMetric.DEPLOYED_IMPLEMENTATION_TYPE.displayName, fileClassification.getDeployedImplementationType());
        dataSourceProperties.put(FileMetric.ENCODING.displayName, fileClassification.getEncoding());
        dataSourceProperties.put(FileMetric.ASSET_TYPE_NAME.displayName, fileClassification.getAssetTypeName());
        dataSourceProperties.put(FileMetric.CAN_READ.displayName, Boolean.toString(fileClassification.isCanRead()));
        dataSourceProperties.put(FileMetric.CAN_WRITE.displayName, Boolean.toString(fileClassification.isCanWrite()));
        dataSourceProperties.put(FileMetric.CAN_EXECUTE.displayName, Boolean.toString(fileClassification.isCanExecute()));
        dataSourceProperties.put(FileMetric.IS_SYM_LINK.displayName, Boolean.toString(fileClassification.isSymLink()));
        dataSourceProperties.put(FileMetric.IS_HIDDEN.displayName, Boolean.toString(fileClassification.isHidden()));
        dataSourceProperties.put(FileMetric.FILE_SIZE.displayName, Long.toString(fileClassification.getFileSize()));
        if (fileClassification.getCreationTime() != null)
        {
            dataSourceProperties.put(FileMetric.CREATION_TIME.displayName, fileClassification.getCreationTime().toString());
        }
        if (fileClassification.getLastModifiedTime() != null)
        {
            dataSourceProperties.put(FileMetric.LAST_MODIFIED_TIME.displayName, fileClassification.getLastModifiedTime().toString());
        }

        /*
         * If the file system did not supply a modification time, the dormancy of the file is explicitly
         * not established - no substitute value (such as zero or the survey time) is reported.
         */
        String dormancyEvidence = DormancyEvidence.getEvidence(fileClassification.getLastModifiedTime());

        dataSourceProperties.put(FileMetric.DORMANCY_EVIDENCE.displayName, dormancyEvidence);

        measurementAnnotation.setResourceProperties(dataSourceProperties);

        FileMeasurement fileMeasurement = new FileMeasurement();

        fileMeasurement.setFileName(fileClassification.getFileName());
        fileMeasurement.setPathName(fileClassification.getCanonicalPathName());
        fileMeasurement.setFileExtension(fileClassification.getFileExtension());
        fileMeasurement.setFileType(fileClassification.getFileType());
        fileMeasurement.setDeployedImplementationType(fileClassification.getDeployedImplementationType());
        fileMeasurement.setEncoding(fileClassification.getEncoding());
        fileMeasurement.setFileName(fileClassification.getFileName());
        fileMeasurement.setAssetTypeName(fileClassification.getAssetTypeName());
        fileMeasurement.setCanRead(fileClassification.isCanRead());
        fileMeasurement.setCanWrite(fileClassification.isCanWrite());
        fileMeasurement.setCanExecute(fileClassification.isCanExecute());
        fileMeasurement.setSymLink(fileClassification.isSymLink());
        fileMeasurement.setHidden(fileClassification.isHidden());
        fileMeasurement.setCreationTime(fileClassification.getCreationTime());
        fileMeasurement.setLastModifiedTime(fileClassification.getLastModifiedTime());
        fileMeasurement.setDormancyEvidence(dormancyEvidence);
        fileMeasurement.setFileSize(fileClassification.getFileSize());

        measurementAnnotation.setJsonProperties(surveyActionServiceConnector.getJSONProperties(fileMeasurement));

        return measurementAnnotation;
    }
}
