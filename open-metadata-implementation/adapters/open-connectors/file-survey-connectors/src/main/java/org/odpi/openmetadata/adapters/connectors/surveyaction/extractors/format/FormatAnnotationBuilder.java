/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.format;

import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourceMeasureAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.SchemaAnalysisAnnotationProperties;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyActionServiceConnector;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnnotationType;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * FormatAnnotationBuilder turns the description of a file from a format extractor into annotations: a
 * resource measurement that holds what the file says about the data and, if the file declares fields, a
 * schema analysis that lists them.
 */
public class FormatAnnotationBuilder
{
    /**
     * The longest JSON document stored in an annotation.  The lists in the description are shortened until it fits.
     */
    public static final int MAX_JSON_SIZE = 40000;

    /**
     * The most characters stored in the resource properties of an annotation.
     */
    public static final int MAX_RESOURCE_PROPERTIES_SIZE = 20000;

    /*
     * Names of the resource properties that every format metadata annotation has.
     */
    public static final String FORMAT_PROPERTY         = "format";
    public static final String FORMAT_VERSION_PROPERTY = "formatVersion";
    public static final String SOURCE_FILE_PROPERTY    = "sourceFile";
    public static final String TITLE_PROPERTY          = "title";
    public static final String DESCRIPTION_PROPERTY    = "description";
    public static final String MEMBER_COUNT_PROPERTY   = "memberCount";
    public static final String FIELD_COUNT_PROPERTY    = "fieldCount";
    public static final String TRUNCATED_PROPERTY      = "truncated";
    public static final String BYTES_READ_PROPERTY     = "bytesRead";


    /**
     * The list of fields that is stored in a declared schema annotation.
     */
    public static class DeclaredSchema
    {
        public String                     formatName = null;
        public String                     sourceFile = null;
        public long                       fieldCount = 0L;
        public List<FormatMetadata.Field> fields     = new ArrayList<>();

        /**
         * Default constructor
         */
        public DeclaredSchema()
        {
        }
    }


    /**
     * Private constructor - the methods are static.
     */
    private FormatAnnotationBuilder()
    {
    }


    /**
     * Build the annotations that describe a file.
     *
     * @param surveyService survey action service that is making the annotations
     * @param metadata description of the file from a format extractor
     * @param sourcePathName path name of the file to record in the annotations
     * @param subjectName what the annotations are about, or null if the survey describes only one file
     * @param extraResourceProperties resource properties to add to the format metadata annotation (may be null)
     * @param formatMetadataType annotation type for the format metadata
     * @param declaredSchemaType annotation type for the declared schema
     * @return annotations: the format metadata and, if fields are declared, the declared schema
     * @throws PropertyServerException problem writing the JSON properties
     * @throws UserNotAuthorizedException the service has been disconnected
     */
    public static List<AnnotationProperties> getAnnotations(SurveyActionServiceConnector surveyService,
                                                            FormatMetadata               metadata,
                                                            String                       sourcePathName,
                                                            String                       subjectName,
                                                            Map<String, String>          extraResourceProperties,
                                                            AnnotationType               formatMetadataType,
                                                            AnnotationType               declaredSchemaType) throws PropertyServerException,
                                                                                                                    UserNotAuthorizedException
    {
        List<AnnotationProperties> annotations = new ArrayList<>();

        if (metadata == null)
        {
            return annotations;
        }

        List<FormatMetadata.Field> fields = metadata.fields;

        /*
         * The fields are reported in the declared schema, so they are left out of the format metadata.
         */
        metadata.sourceFile = sourcePathName;
        metadata.fields     = new ArrayList<>();

        ResourceMeasureAnnotationProperties formatAnnotation = new ResourceMeasureAnnotationProperties();

        surveyService.setUpAnnotation(formatAnnotation, formatMetadataType, subjectName);

        /*
         * The annotation describes the file that was read.  A survey of one file has no subject name, so the
         * file's own name is used.
         */
        formatAnnotation.setAnnotationSubject((subjectName != null) ? subjectName : sourcePathName);

        formatAnnotation.setResourceProperties(getResourceProperties(metadata, extraResourceProperties));

        String json = surveyService.getJSONProperties(metadata);

        while ((json.length() > MAX_JSON_SIZE) && (! metadata.members.isEmpty()))
        {
            metadata.members = new ArrayList<>(metadata.members.subList(0, metadata.members.size() / 2));
            json             = surveyService.getJSONProperties(metadata);
        }

        while ((json.length() > MAX_JSON_SIZE) && (! metadata.properties.isEmpty()))
        {
            String lastName = null;

            for (String name : metadata.properties.keySet())
            {
                lastName = name;
            }

            metadata.properties.remove(lastName);
            json = surveyService.getJSONProperties(metadata);
        }

        formatAnnotation.setJsonProperties(json);
        annotations.add(formatAnnotation);

        metadata.fields = fields;

        if ((fields != null) && (! fields.isEmpty()))
        {
            SchemaAnalysisAnnotationProperties schemaAnnotation = new SchemaAnalysisAnnotationProperties();

            surveyService.setUpAnnotation(schemaAnnotation, declaredSchemaType, subjectName);

            String schemaName = (metadata.title != null) ? metadata.title : sourcePathName;

            /*
             * The subject of a schema analysis is the schema name.  Two files surveyed together can declare
             * schemas with the same title, so the file they are declared in is part of the subject.
             */
            schemaAnnotation.setAnnotationSubject((subjectName != null) ? subjectName + "::" + schemaName : schemaName);
            schemaAnnotation.setSchemaName(schemaName);
            schemaAnnotation.setSchemaType(metadata.formatName);

            DeclaredSchema declaredSchema = new DeclaredSchema();

            declaredSchema.formatName = metadata.formatName;
            declaredSchema.sourceFile = sourcePathName;
            declaredSchema.fieldCount = metadata.fieldCount;
            declaredSchema.fields     = new ArrayList<>(fields);

            json = surveyService.getJSONProperties(declaredSchema);

            while ((json.length() > MAX_JSON_SIZE) && (declaredSchema.fields.size() > 1))
            {
                declaredSchema.fields = new ArrayList<>(declaredSchema.fields.subList(0, declaredSchema.fields.size() / 2));
                json                  = surveyService.getJSONProperties(declaredSchema);
            }

            schemaAnnotation.setJsonProperties(json);
            annotations.add(schemaAnnotation);
        }

        return annotations;
    }


    /**
     * Return the resource properties for the format metadata: the values that every description has, then the
     * properties that the file declares, up to a maximum size.
     *
     * @param metadata description of the file
     * @param extraResourceProperties resource properties from the caller (may be null)
     * @return resource properties
     */
    static Map<String, String> getResourceProperties(FormatMetadata      metadata,
                                                     Map<String, String> extraResourceProperties)
    {
        Map<String, String> resourceProperties = new LinkedHashMap<>();

        if (extraResourceProperties != null)
        {
            resourceProperties.putAll(extraResourceProperties);
        }

        resourceProperties.put(FORMAT_PROPERTY, metadata.formatName);
        resourceProperties.put(SOURCE_FILE_PROPERTY, metadata.sourceFile);
        resourceProperties.put(MEMBER_COUNT_PROPERTY, Long.toString(metadata.memberCount));
        resourceProperties.put(FIELD_COUNT_PROPERTY, Long.toString(metadata.fieldCount));
        resourceProperties.put(TRUNCATED_PROPERTY, Boolean.toString(metadata.truncated));
        resourceProperties.put(BYTES_READ_PROPERTY, Long.toString(metadata.bytesRead));

        if (metadata.formatVersion != null)
        {
            resourceProperties.put(FORMAT_VERSION_PROPERTY, metadata.formatVersion);
        }

        if (metadata.title != null)
        {
            resourceProperties.put(TITLE_PROPERTY, metadata.title);
        }

        if (metadata.description != null)
        {
            resourceProperties.put(DESCRIPTION_PROPERTY, metadata.description);
        }

        int size = 0;

        for (Map.Entry<String, String> resourceProperty : resourceProperties.entrySet())
        {
            size = size + resourceProperty.getKey().length() + ((resourceProperty.getValue() == null) ? 0 : resourceProperty.getValue().length());
        }

        for (Map.Entry<String, String> property : metadata.properties.entrySet())
        {
            size = size + property.getKey().length() + property.getValue().length();

            if (size > MAX_RESOURCE_PROPERTIES_SIZE)
            {
                break;
            }

            resourceProperties.putIfAbsent(property.getKey(), property.getValue());
        }

        return resourceProperties;
    }
}
