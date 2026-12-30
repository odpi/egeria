/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.surveycsv;

import org.odpi.openmetadata.adapters.connectors.datastore.csvfile.CSVFileStoreConnector;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.RelatedMetadataElementSummary;
import org.odpi.openmetadata.frameworks.openmetadata.properties.PartOfRelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.AssetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.SchemaAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourceProfileAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.*;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyFileAnnotationType;
import org.odpi.openmetadata.adapters.connectors.surveyaction.extractors.FileStatsExtractor;
import org.odpi.openmetadata.adapters.connectors.surveyaction.ffdc.SurveyServiceAuditCode;
import org.odpi.openmetadata.frameworks.connectors.Connector;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.AnnotationStore;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyActionServiceConnector;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyAssetStore;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnalysisStep;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.SchemaAnalysisAnnotationProperties;

import java.io.File;
import java.util.*;


/**
 * CSVSurveyService is a survey action service implementation for analysing CSV Files to
 * columns and profile the data in them.
 */
public class CSVSurveyService extends SurveyActionServiceConnector
{
    private final static String STRING_TYPE_NAME  = "string";
    private final static String CHAR_TYPE_NAME    = "char";
    private final static String DATE_TYPE_NAME    = "date";
    private final static String INT_TYPE_NAME     = "int";
    private final static String LONG_TYPE_NAME    = "long";
    private final static String BOOLEAN_TYPE_NAME = "boolean";
    private final static String FLOAT_TYPE_NAME   = "float";
    private final static String BOOLEAN_UC_TRUE   = "TRUE";
    private final static String BOOLEAN_LC_TRUE   = "true";
    private final static String BOOLEAN_UC_FALSE  = "FALSE";
    private final static String BOOLEAN_LC_FALSE  = "false";
    private final static String schemaType  = OpenMetadataType.TABULAR_SCHEMA_TYPE.typeName;
    private final static String schemaName  = "CSV";

    private final PropertyHelper propertyHelper = new PropertyHelper();

    private Connector connector = null;


    /**
     * Return the best guess for the data field type.
     *
     * @param existingType current type guess
     * @param newFieldValue next field value to process
     * @return new best guess
     */
    private String getDataFieldType(String  existingType, String newFieldValue)
    {
        if (STRING_TYPE_NAME.equals(existingType))
        {
            return STRING_TYPE_NAME;
        }

        if (newFieldValue == null)
        {
            return existingType;
        }

        if ((BOOLEAN_LC_TRUE.equals(newFieldValue)) ||
            (BOOLEAN_UC_TRUE.equals(newFieldValue)) ||
            (BOOLEAN_LC_FALSE.equals(newFieldValue)) ||
            (BOOLEAN_UC_FALSE.equals(newFieldValue)))

        {
            if ((existingType == null) || (existingType.equals(BOOLEAN_TYPE_NAME)))
            {
                return BOOLEAN_TYPE_NAME;
            }
            else
            {
                return STRING_TYPE_NAME;
            }
        }

        return STRING_TYPE_NAME;
    }


    /**
     * Return the updated value count for this column.
     *
     * @param existingValueCount current value count
     * @param newFieldValue next field value to process
     * @return new value count
     */
    private Map<String, Integer> getValueCount(Map<String, Integer> existingValueCount, String newFieldValue)
    {
        if (existingValueCount == null)
        {
            Map<String, Integer> newValueCount = new HashMap<>();

            newValueCount.put(newFieldValue, 1);

            return newValueCount;
        }

        Integer   countForValue = existingValueCount.get(newFieldValue);

        if (countForValue == null)
        {
            existingValueCount.put(newFieldValue, 1);
        }
        else
        {
            existingValueCount.put(newFieldValue, countForValue + 1);
        }

        return existingValueCount;
    }


    /**
     * Return the updated value list.
     *
     * @param existingValueList existing value list
     * @param newFieldValue next field value to process
     * @return updated value list
     */
    private List<String> getValueList(List<String> existingValueList, String newFieldValue)
    {
        if (existingValueList == null)
        {
            List<String> newValueList = new ArrayList<>();

            newValueList.add(newFieldValue);

            return newValueList;
        }

        if (! existingValueList.contains(newFieldValue))
        {
            existingValueList.add(newFieldValue);
        }

        return existingValueList;
    }


    /**
     * Indicates that the survey action service is completely configured and can begin processing.
     *
     * @throws ConnectorCheckedException a problem within the discovery service.
     * @throws UserNotAuthorizedException the service was disconnected before/during start
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        final String  methodName = "start";

        super.start();

        try
        {
            AnnotationStore    annotationStore   = surveyContext.getAnnotationStore();
            OpenMetadataStore  openMetadataStore = surveyContext.getOpenMetadataStore();
            SurveyAssetStore   assetStore        = surveyContext.getAssetStore();

            /*
             * The asset should have a special connector for CSV files.  If the connector is wrong,
             * the cast will fail.
             */
            connector = super.performCheckAssetAnalysisStep(CSVFileStoreConnector.class,
                                                            OpenMetadataType.CSV_FILE.typeName);

            if (super.isFinalAnalysisStep())
            {
                return;
            }

            OpenMetadataRootElement          assetElement   = assetStore.getAssetProperties();
            CSVFileStoreConnector assetConnector = (CSVFileStoreConnector)connector;
            long                  recordCount    = assetConnector.getRecordCount();

            File file = assetConnector.getFile();

            annotationStore.setAnalysisStep(AnalysisStep.MEASURE_RESOURCE.getName());

            FileStatsExtractor fileStatsExtractor = new FileStatsExtractor(file,
                                                                           surveyContext.getFileClassifier(null, null, null),
                                                                           this);

            AnnotationProperties measurementAnnotation = fileStatsExtractor.getAnnotation();

            if (measurementAnnotation != null)
            {
                annotationStore.addAnnotation(measurementAnnotation, surveyContext.getAssetGUID());
            }

            /*
             * Stopping here records the file measurements without examining the file's contents.
             */
            if (super.isFinalAnalysisStep())
            {
                return;
            }

            /*
             * If a schema type is attached, it must be of the correct type so that information from the asset can
             * be matched to it.
             */
            annotationStore.setAnalysisStep(AnalysisStep.SCHEMA_EXTRACTION.getName());

            String                              schemaTypeGUID;
            List<RelatedMetadataElementSummary> schemaAttributes;
            OpenMetadataRootElement             nestedSchemaType = super.getRootSchemaType(assetElement, schemaType);

            if (nestedSchemaType == null)
            {
                /*
                 * Set up a new schema type.
                 */
                schemaTypeGUID   = createSchemaType(openMetadataStore, assetElement);
                schemaAttributes = null;
            }
            else
            {
                schemaTypeGUID   = nestedSchemaType.getElementHeader().getGUID();
                schemaAttributes = nestedSchemaType.getSchemaAttributes();
            }

            List<String>             columnNames     = assetConnector.getColumnNames();

            /*
             * Store the key dimensions of the schema.
             */
            SchemaAnalysisAnnotationProperties schemaAnnotation = new SchemaAnalysisAnnotationProperties();

            super.setUpAnnotation(schemaAnnotation, SurveyFileAnnotationType.DERIVE_SCHEMA_FROM_DATA);
            schemaAnnotation.setAnnotationSubject(schemaName);
            schemaAnnotation.setSchemaName(schemaName);
            schemaAnnotation.setSchemaType(schemaType);

            Map<String, String> additionalProperties = new HashMap<>();

            if (columnNames != null)
            {
                additionalProperties.put("Column Count", Integer.toString(columnNames.size()));
                additionalProperties.put("Column Names", columnNames.toString());
            }
            else
            {
                additionalProperties.put("Column Count", "0");
                additionalProperties.put("Column Names", "[]");
            }

            schemaAnnotation.setAdditionalProperties(additionalProperties);

            annotationStore.addAnnotation(schemaAnnotation, schemaTypeGUID);

            /*
             * Stopping here records the columns found in the file.  The schema attributes are only created
             * (or matched) when the data is profiled since their data types come from the values in each column.
             */
            if (super.isFinalAnalysisStep())
            {
                return;
            }

            annotationStore.setAnalysisStep(AnalysisStep.PROFILE_DATA.getName());

            /*
             * Perform the analysis on the store.
             */
            Map<Integer, DataField> dataFields  = new HashMap<>();

            if (columnNames != null)
            {
                int position = 0;

                for (String  columnName : columnNames)
                {
                    if (columnName != null)
                    {
                        DataField  dataField = new DataField();

                        dataField.setDataFieldPosition(position);
                        dataField.setDataFieldName(columnName);

                        ResourceProfileAnnotationProperties dataProfile = dataField.getDataProfileAnnotation();

                        /*
                         * One of these per column.  Several columns may have the same name, so the column's
                         * position is needed as well to give each annotation a different qualified name - see
                         * setUpAnnotation(annotation, type, subjectName).  The subject is still the column name,
                         * because each annotation is attached to its own column, and a later survey uses the
                         * subject to find the annotation to update.
                         */
                        super.setUpAnnotation(dataProfile, "InspectDataValues", columnName + "::" + position);
                        dataProfile.setAnnotationSubject(columnName);
                        dataProfile.setSummary("Iterate through values to determine values present and how often they appear.");

                        dataFields.put(position, dataField);
                        position++;
                    }
                }

                long longRecordCount       = 0;
                long firstLongRecordNumber = 0;

                for (long recordNumber=0; recordNumber < recordCount ; recordNumber++)
                {
                    List<String>  recordValues = assetConnector.readRecord(recordNumber);

                    if ((recordValues != null) && (! recordValues.isEmpty()))
                    {
                        /*
                         * The record may have more values than there are column names.  There is nothing to attach
                         * a profile of the extra values to, so they are counted and ignored.
                         */
                        if (recordValues.size() > dataFields.size())
                        {
                            if (longRecordCount == 0)
                            {
                                firstLongRecordNumber = recordNumber + 1;
                            }

                            longRecordCount++;
                        }

                        int columnPosition = 0;
                        int recordLength = 0;

                        for (String fieldValue : recordValues)
                        {
                            if (columnPosition >= dataFields.size())
                            {
                                break;
                            }

                            DataField                           dataField   = dataFields.get(columnPosition);
                            ResourceProfileAnnotationProperties dataProfile = dataField.getDataProfileAnnotation();

                            dataField.setDataFieldType(this.getDataFieldType(dataField.getDataFieldType(), fieldValue));

                            dataProfile.setValueCount(this.getValueCount(dataProfile.getValueCount(), fieldValue));
                            dataProfile.setValueList(this.getValueList(dataProfile.getValueList(), fieldValue));

                            recordLength = recordLength + fieldValue.length();

                            columnPosition++;
                        }
                    }
                }

                if (longRecordCount > 0)
                {
                    logRecord(methodName, SurveyServiceAuditCode.CSV_RECORDS_TOO_LONG.getMessageDefinition(surveyActionServiceName,
                                                                                                           Long.toString(longRecordCount),
                                                                                                           file.getAbsolutePath(),
                                                                                                           Integer.toString(dataFields.size()),
                                                                                                           Long.toString(firstLongRecordNumber)));
                }

                /*
                 * Match the schema attributes and the annotations
                 */
                if (schemaAttributes == null)
                {
                    /*
                     * Add a completely new schema based on the discovered columns.
                     */
                    for (int columnNumber=0 ; columnNumber < columnNames.size(); columnNumber++)
                    {
                        String  schemaAttributeGUID = this.addSchemaAttributeToSchemaType(openMetadataStore,
                                                                                          assetElement,
                                                                                          schemaTypeGUID,
                                                                                          dataFields.get(columnNumber));

                        annotationStore.addAnnotation(dataFields.get(columnNumber).getDataProfileAnnotation(), schemaAttributeGUID);
                    }
                }
                else
                {
                    /*
                     * Need to match the discovered data fields with the existing schema attributes.
                     * The aim is to have the open metadata schema exactly match the columns found in the
                     * CSV file.  We also want to preserve schema attributes that do match so previous annotations
                     * and lineage relationships are not lost.
                     *
                     * CSV files are positional.  They may have multiple columns with the same names,
                     * so we can only cater for small changes to the schema, such as adding/deleting columns.
                     * A comprehensive reorganization of the columns will result in a new schema.
                     */
                    this.matchSchemaAttributes(schemaAttributes, dataFields);

                    for (RelatedMetadataElementSummary schemaAttribute : schemaAttributes)
                    {
                        String schemaAttributeGUID = schemaAttribute.getRelatedElement().getElementHeader().getGUID();

                        if (! this.isMatched(schemaAttributeGUID, dataFields))
                        {
                            DeleteOptions deleteOptions = new DeleteOptions();

                            deleteOptions.setDeleteMethod(DeleteMethod.ARCHIVE);
                            deleteOptions.setArchiveDate(new Date());
                            deleteOptions.setArchiveProcess(surveyActionServiceName);
                            openMetadataStore.deleteMetadataElementInStore(schemaAttributeGUID, deleteOptions);
                        }
                    }

                    /*
                     * At this point, all the excess schema attributes have been archived.
                     * Just need to update the schema with the new values from the data fields.
                     */
                    for (int i=0; i<columnNames.size(); i++)
                    {
                        DataField dataField = dataFields.get(i);

                        if (dataField.getMatchingSchemaAttributeGUID() == null)
                        {
                            String schemaAttributeGUID = addSchemaAttributeToSchemaType(openMetadataStore,
                                                                                        assetElement,
                                                                                        schemaTypeGUID,
                                                                                        dataField);
                            dataField.setMatchingSchemaAttributeGUID(schemaAttributeGUID);
                        }
                        else
                        {
                            updateSchemaAttribute(openMetadataStore,
                                                  dataField.getMatchingSchemaAttributeGUID(),
                                                  dataField.getMatchingRelationshipGUID(),
                                                  dataField);
                        }

                        annotationStore.addAnnotation(dataField.getDataProfileAnnotation(),
                                                      dataField.getMatchingSchemaAttributeGUID());
                    }
                }
            }
        }
        catch (ConnectorCheckedException error)
        {
            throw error;
        }
        catch (Exception error)
        {
            super.handleUnexpectedException(methodName, error);
        }
    }


    /**
     * Match the schema attributes from an earlier survey to the columns found in the file.  Each column is matched to
     * at most one schema attribute, so that columns with the same name keep a schema attribute each.  The schema
     * attributes that are still in the same position are matched first, and then those that have moved.
     *
     * @param schemaAttributes schema attributes currently attached to the schema type
     * @param dataFields columns found in the file, by position - updated with the matching schema attributes
     */
    private void matchSchemaAttributes(List<RelatedMetadataElementSummary> schemaAttributes,
                                       Map<Integer, DataField>             dataFields)
    {
        for (RelatedMetadataElementSummary schemaAttribute : schemaAttributes)
        {
            if ((schemaAttribute.getRelationshipProperties() instanceof PartOfRelationshipProperties partOfRelationshipProperties) &&
                (partOfRelationshipProperties.getPosition() != null))
            {
                this.matchSchemaAttribute(schemaAttribute, dataFields.get(partOfRelationshipProperties.getPosition()));
            }
        }

        for (RelatedMetadataElementSummary schemaAttribute : schemaAttributes)
        {
            boolean matched = this.isMatched(schemaAttribute.getRelatedElement().getElementHeader().getGUID(), dataFields);

            for (int i = 0; (i < dataFields.size()) && (! matched); i++)
            {
                matched = this.matchSchemaAttribute(schemaAttribute, dataFields.get(i));
            }
        }
    }


    /**
     * Match a schema attribute to a column if they have the same name and the column is not already matched.
     *
     * @param schemaAttribute schema attribute from an earlier survey
     * @param dataField column found in the file (may be null)
     * @return true if they have been matched
     */
    private boolean matchSchemaAttribute(RelatedMetadataElementSummary schemaAttribute,
                                         DataField                     dataField)
    {
        if ((dataField != null) &&
            (dataField.getMatchingSchemaAttributeGUID() == null) &&
            (schemaAttribute.getRelatedElement().getProperties() instanceof SchemaAttributeProperties schemaAttributeProperties) &&
            (dataField.getDataFieldName().equals(schemaAttributeProperties.getDisplayName())))
        {
            dataField.setMatchingSchemaAttributeGUID(schemaAttribute.getRelatedElement().getElementHeader().getGUID());
            dataField.setMatchingRelationshipGUID(schemaAttribute.getRelationshipHeader().getGUID());

            return true;
        }

        return false;
    }


    /**
     * Has the schema attribute been matched to one of the columns?
     *
     * @param schemaAttributeGUID unique identifier of the schema attribute
     * @param dataFields columns found in the file
     * @return boolean
     */
    private boolean isMatched(String                  schemaAttributeGUID,
                              Map<Integer, DataField> dataFields)
    {
        for (DataField dataField : dataFields.values())
        {
            if (schemaAttributeGUID.equals(dataField.getMatchingSchemaAttributeGUID()))
            {
                return true;
            }
        }

        return false;
    }


    /**
     * Return the unique identifier of a new root schema type for the CSV file.
     *
     * @param openMetadataStore the client to the open metadata store
     * @param assetElement unique identifier of the asset.
     * @return string guid
     *
     * @throws InvalidParameterException invalid property
     * @throws PropertyServerException no working metadata repository
     * @throws UserNotAuthorizedException insufficient security
     */
    private String createSchemaType(OpenMetadataStore       openMetadataStore,
                                    OpenMetadataRootElement assetElement) throws InvalidParameterException,
                                                                                  PropertyServerException,
                                                                                  UserNotAuthorizedException
    {
        if (assetElement.getProperties() instanceof AssetProperties assetProperties)
        {
            ElementProperties elementProperties = propertyHelper.addStringProperty(null,
                                                                                   OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                   assetProperties.getQualifiedName() + "_rootSchemaType");

            /*
             * The schema type is anchored to the file and created already attached to it, so that it is
             * removed with the file.  A schema type that was its own anchor outlived the file, and its
             * qualified name then stopped a later file with the same path name from being surveyed.
             */
            NewElementOptions newElementOptions = new NewElementOptions(openMetadataStore.getMetadataSourceOptions());

            newElementOptions.setAnchorGUID(assetElement.getElementHeader().getGUID());
            newElementOptions.setIsOwnAnchor(false);
            newElementOptions.setAnchorScopeGUIDs(null);
            newElementOptions.setParentGUID(assetElement.getElementHeader().getGUID());
            newElementOptions.setParentAtEnd1(true);
            newElementOptions.setParentRelationshipTypeName(OpenMetadataType.SCHEMA_RELATIONSHIP.typeName);

            return openMetadataStore.createMetadataElementInStore(schemaType,
                                                                  newElementOptions,
                                                                  null,
                                                                  new NewElementProperties(elementProperties),
                                                                  null);
        }
        
        return null;
    }



    /**
     * Create a new schema attribute.
     *
     * @param openMetadataStore client to access the open metadata repositories
     * @param assetElement details of the asset
     * @param schemaTypeGUID unique identifier of the schema type to link to
     * @param dataField details of the latest retrieved values
     * @return unique identifier of the schema attribute
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository not working
     * @throws UserNotAuthorizedException insufficient security
     */
    private String addSchemaAttributeToSchemaType(OpenMetadataStore       openMetadataStore,
                                                  OpenMetadataRootElement assetElement,
                                                  String                  schemaTypeGUID,
                                                  DataField               dataField) throws InvalidParameterException, 
                                                                                            PropertyServerException, 
                                                                                            UserNotAuthorizedException
    {
        if (assetElement.getProperties() instanceof AssetProperties assetProperties)
        {
            ElementProperties elementProperties = propertyHelper.addStringProperty(null,
                                                                                   OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                   assetProperties.getQualifiedName() + "_column_" + dataField.dataFieldPosition + "_" + dataField.dataFieldName);

            elementProperties = propertyHelper.addStringProperty(elementProperties,
                                                                 OpenMetadataProperty.DISPLAY_NAME.name,
                                                                 dataField.getDataFieldName());

            /*
             * The column's position goes on the AttributeForSchema relationship below, not on the column
             * itself.  "position" is defined by that relationship - and by the other relationships that order
             * one element inside another - not by SchemaAttribute or any of its subtypes, so setting it here
             * is refused by the repository with OMRS-REPOSITORY-400-028 and fails the whole survey.
             */
            ElementProperties relationshipProperties = propertyHelper.addIntProperty(null,
                                                                                     OpenMetadataProperty.POSITION.name,
                                                                                     dataField.getDataFieldPosition());

            Map<String, NewElementProperties> initialClassifications = new HashMap<>();

            ElementProperties classificationProperties = propertyHelper.addStringProperty(null,
                                                                                          OpenMetadataProperty.SCHEMA_TYPE_NAME.name,
                                                                                          OpenMetadataType.PRIMITIVE_SCHEMA_TYPE.typeName);
            classificationProperties = propertyHelper.addStringProperty(classificationProperties,
                                                                        OpenMetadataProperty.DATA_TYPE.name,
                                                                        dataField.getDataFieldType());

            initialClassifications.put(OpenMetadataType.TYPE_EMBEDDED_ATTRIBUTE_CLASSIFICATION.typeName,
                                       new NewElementProperties(classificationProperties));

            NewElementOptions newElementOptions = new NewElementOptions(openMetadataStore.getMetadataSourceOptions());

            newElementOptions.setAnchorGUID(assetElement.getElementHeader().getGUID());
            newElementOptions.setIsOwnAnchor(false);
            newElementOptions.setAnchorScopeGUIDs(null);
            newElementOptions.setParentGUID(schemaTypeGUID);
            newElementOptions.setParentAtEnd1(true);
            newElementOptions.setParentRelationshipTypeName(OpenMetadataType.ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP.typeName);

            return openMetadataStore.createMetadataElementInStore(OpenMetadataType.TABULAR_COLUMN.typeName,
                                                                  newElementOptions,
                                                                  initialClassifications,
                                                                  new NewElementProperties(elementProperties),
                                                                  new NewElementProperties(relationshipProperties));
        }

        return null;
    }


    /**
     * Update the values in an existing schema attribute.
     *
     * @param openMetadataStore client to access the open metadata repositories
     * @param schemaAttributeGUID unique identifier of the schema attribute to update
     * @param attributeForSchemaGUID unique identifier of the AttributeForSchema relationship that links the schema
     *                               attribute to its schema type - it holds the column's position
     * @param dataField details of the latest retrieved values
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException repository not working
     * @throws UserNotAuthorizedException insufficient security
     */
    private void updateSchemaAttribute(OpenMetadataStore openMetadataStore,
                                       String            schemaAttributeGUID,
                                       String            attributeForSchemaGUID,
                                       DataField         dataField) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        ElementProperties elementProperties = propertyHelper.addStringProperty(null,
                                                             OpenMetadataProperty.DISPLAY_NAME.name,
                                                             dataField.getDataFieldName());

        openMetadataStore.updateMetadataElementInStore(schemaAttributeGUID, false, elementProperties);

        /*
         * As in addSchemaAttributeToSchemaType, the position belongs on the AttributeForSchema relationship.
         * Setting it on the column is refused with OMRS-REPOSITORY-400-028, which failed every survey after
         * the first.
         */
        if (attributeForSchemaGUID != null)
        {
            ElementProperties relationshipProperties = propertyHelper.addIntProperty(null,
                                                                                     OpenMetadataProperty.POSITION.name,
                                                                                     dataField.getDataFieldPosition());

            openMetadataStore.updateRelatedElementsInStore(attributeForSchemaGUID,
                                                           openMetadataStore.getUpdateOptions(true),
                                                           relationshipProperties);
        }

        ElementProperties classificationProperties = propertyHelper.addStringProperty(null,
                                                                                      OpenMetadataProperty.SCHEMA_TYPE_NAME.name,
                                                                                      OpenMetadataType.PRIMITIVE_SCHEMA_TYPE.typeName);
        classificationProperties = propertyHelper.addStringProperty(classificationProperties,
                                                                    OpenMetadataProperty.DATA_TYPE.name,
                                                                    dataField.getDataFieldType());

        openMetadataStore.reclassifyMetadataElementInStore(schemaAttributeGUID,
                                                           OpenMetadataType.TYPE_EMBEDDED_ATTRIBUTE_CLASSIFICATION.typeName,
                                                           false,
                                                           classificationProperties);
    }


    /**
     * DataField acts as a cache of information about a single column in the CSV File
     */
    private static class DataField
    {
        private       String                    dataFieldName               = null;
        private       String                    dataFieldType               = null;
        private       int                                 dataFieldPosition           = 0;
        private final ResourceProfileAnnotationProperties resourceProfileAnnotation   = new ResourceProfileAnnotationProperties();
        private       String                              matchingSchemaAttributeGUID = null;
        private       String                              matchingRelationshipGUID    = null;


        /**
         * Return the name of the column.
         *
         * @return string
         */
        public String getDataFieldName()
        {
            return dataFieldName;
        }

        /**
         * Set up the name of the column.
         *
         * @param dataFieldName string
         */
        public void setDataFieldName(String dataFieldName)
        {
            this.dataFieldName = dataFieldName;
        }


        /**
         * Return the type of the column as best that can be determined.
         *
         * @return string
         */
        public String getDataFieldType()
        {
            return dataFieldType;
        }


        /**
         * Set up the type of the column.
         *
         * @param dataFieldType string
         */
        public void setDataFieldType(String dataFieldType)
        {
            this.dataFieldType = dataFieldType;
        }


        /**
         * Return the position of the column in the file.
         *
         * @return int
         */
        public int getDataFieldPosition()
        {
            return dataFieldPosition;
        }


        /**
         * Set up the position of the column in the file.
         *
         * @param dataFieldPosition int
         */
        public void setDataFieldPosition(int dataFieldPosition)
        {
            this.dataFieldPosition = dataFieldPosition;
        }


        /**
         * Return the matching unique identifier for the schema attribute (if any).
         *
         * @return string guid
         */
        public String getMatchingSchemaAttributeGUID()
        {
            return matchingSchemaAttributeGUID;
        }


        /**
         * Set up the matching unique identifier for the schema attribute.
         *
         * @param matchingSchemaAttributeGUID string guid
         */
        public void setMatchingSchemaAttributeGUID(String matchingSchemaAttributeGUID)
        {
            this.matchingSchemaAttributeGUID = matchingSchemaAttributeGUID;
        }


        /**
         * Return the unique identifier of the AttributeForSchema relationship for the matching schema attribute.
         *
         * @return string guid
         */
        public String getMatchingRelationshipGUID()
        {
            return matchingRelationshipGUID;
        }


        /**
         * Set up the unique identifier of the AttributeForSchema relationship for the matching schema attribute.
         *
         * @param matchingRelationshipGUID string guid
         */
        public void setMatchingRelationshipGUID(String matchingRelationshipGUID)
        {
            this.matchingRelationshipGUID = matchingRelationshipGUID;
        }


        /**
         * Return the data profile annotation for this data field.
         *
         * @return data profile annotation
         */
        public ResourceProfileAnnotationProperties getDataProfileAnnotation()
        {
            return resourceProfileAnnotation;
        }
    }


    /**
     * Free up any resources held since the connector is no longer needed.
     *
     * @throws ConnectorCheckedException the connector detected a problem.
     */
    @Override
    public  void disconnect() throws ConnectorCheckedException
    {
        if (connector != null)
        {
            connector.disconnect();
        }

        super.disconnect();
    }
}
