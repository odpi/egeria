/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.opensurvey;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.commons.io.FileUtils;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.AuditLoggingComponent;
import org.odpi.openmetadata.frameworks.auditlog.ComponentDescription;
import org.odpi.openmetadata.frameworks.connectors.Connector;
import org.odpi.openmetadata.frameworks.connectors.ConnectorBase;
import org.odpi.openmetadata.frameworks.connectors.ffdc.*;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.RelatedMetadataElementSummary;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourceProfileLogAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnalysisStep;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnnotationType;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyActionGuard;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyRequestParameter;
import org.odpi.openmetadata.frameworks.opensurvey.ffdc.OSFAuditCode;
import org.odpi.openmetadata.frameworks.opensurvey.ffdc.OSFErrorCode;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationProperties;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.DatabaseAccessStatus;

import java.io.File;
import java.io.IOException;
import java.util.*;


/**
 * SurveyActionServiceConnector describes a specific type of connector that is responsible for analyzing the content
 * of a specific asset.  Information about the asset to analyze is passed in the survey context.
 * The returned discovery context also contains the results.
 * Some discovery services manage the invocation of other discovery services.  These discovery services are called
 * discovery pipelines.
 */
public abstract class SurveyActionServiceConnector extends ConnectorBase implements SurveyActionService,
                                                                                    AuditLoggingComponent
{
    protected final PropertyHelper propertyHelper = new PropertyHelper();

    protected Connector connector = null;

    protected static ObjectMapper objectMapper = new ObjectMapper();

    protected String          surveyActionServiceName  = "<Unknown>";
    protected SurveyContext   surveyContext            = null;
    protected List<Connector> embeddedConnectors       = null;
    protected String          csvFileConnectorTypeGUID = null;

    /*
     * The name of the last analysis step to run, from the finalAnalysisStep request parameter or configuration
     * property.  Null means the whole survey runs.
     */
    private   String          finalAnalysisStep          = null;
    private   boolean         finalAnalysisStepReached   = false;


    /**
     * Receive an audit log object that can be used to record audit log messages.  The caller has initialized it
     * with the correct component description and log destinations.
     *
     * @param auditLog audit log object
     */
    @Override
    public void setAuditLog(AuditLog auditLog)
    {
        this.auditLog = auditLog;
    }


    /**
     * Return the component description that is used by this connector in the audit log.
     *
     * @return id, name, description, wiki page URL.
     */
    @Override
    public ComponentDescription getConnectorComponentDescription()
    {
        if ((this.auditLog != null) && (this.auditLog.getReport() != null))
        {
            return auditLog.getReport().getReportingComponent();
        }

        return null;
    }


    /**
     * Convert the supplied properties object to a JSON String.
     *
     * @param properties properties object
     * @return properties as a JSON String
     * @throws PropertyServerException parsing error
     */
    public String getJSONProperties(Object properties) throws PropertyServerException
    {
        final String methodName = "getJSONProperties";

        try
        {
            return objectMapper.writeValueAsString(properties);
        }
        catch (JsonProcessingException parsingError)
        {
            throw new PropertyServerException(OSFErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(surveyActionServiceName,
                                                                                                     parsingError.getClass().getName(),
                                                                                                     methodName,
                                                                                                     parsingError.getMessage()),
                                              this.getClass().getName(),
                                              methodName,
                                              parsingError);
        }
    }


    /**
     * Convert a JSON String, typically from the jsonProperties of an annotation, into a properties object.
     *
     * @param jsonProperties JSON String
     * @param propertiesClass class of the properties object
     * @return properties object, or null if there is no JSON String or it does not describe this type of object
     * @param <T> class of the properties object
     */
    public <T> T getPropertiesFromJSON(String   jsonProperties,
                                       Class<T> propertiesClass)
    {
        if ((jsonProperties == null) || (jsonProperties.isBlank()))
        {
            return null;
        }

        try
        {
            return objectMapper.readValue(jsonProperties, propertiesClass);
        }
        catch (JsonProcessingException parsingError)
        {
            /*
             * The annotation was written by something else, or by a different release.
             */
            return null;
        }
    }


    /**
     * Set up details of the asset to analyze and the results of any previous analysis.
     *
     * @param surveyContext information about the asset to analyze and the results of analysis of
     *                      other survey action service request.  Partial results from other survey action
     *                      services run as part of the same survey action service request may also be
     *                      stored in the newAnnotations list.
     */
    public void setSurveyContext(SurveyContext surveyContext)
    {
        this.surveyContext = surveyContext;
    }


    /**
     * Set up the survey action service name.  This is used in error messages.
     *
     * @param surveyActionServiceName name of the survey action service
     */
    public void setSurveyActionServiceName(String surveyActionServiceName)
    {
        this.surveyActionServiceName = surveyActionServiceName;
    }


    /**
     * Set up the default connector type for CSV files created by the survey action service.
     *
     * @param csvFileConnectorTypeGUID string
     */
    public void setCSVFileConnectorTypeGUID(String csvFileConnectorTypeGUID)
    {
        this.csvFileConnectorTypeGUID = csvFileConnectorTypeGUID;
    }


    /**
     * This is the typical first analysis step of a survey action service.
     *
     * @param expectedConnectorClass the class of the desired connector
     * @param expectedAssetType      the type of asset that this survey service works on
     * @param <T>                    type of connector
     * @return the started connector which is of the correct type
     * @throws ConnectorCheckedException  problem with the connector
     * @throws InvalidParameterException  invalid property
     * @throws PropertyServerException    problem with repositories
     * @throws UserNotAuthorizedException security problem
     * @throws ConnectionCheckedException problem with connection
     */
    protected <T> Connector performCheckAssetAnalysisStep(Class<T> expectedConnectorClass,
                                                          String expectedAssetType) throws ConnectorCheckedException,
                                                                                           InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException,
                                                                                           ConnectionCheckedException
    {
        final String methodName = "performCheckAssetAnalysisStep";

        performCheckAssetAnalysisStep(expectedAssetType);

        SurveyAssetStore assetStore = surveyContext.getAssetStore();

        /*
         * The asset should have a special connector for files.  If the connector is wrong,
         * the cast will fail.
         */
        Connector connector = assetStore.getConnectorToAsset();

        if (connector == null)
        {
            /*
             * Checked before the cast below, which would otherwise succeed on a null and leave the null to
             * surface as a NullPointerException the first time the survey used the connector - naming a
             * connector class the caller has never heard of, a long way from the asset that is actually
             * the problem.
             */
            throwNoAssetConnector(assetStore, methodName);
        }

        if (expectedConnectorClass.isInstance(connector))
        {
            connector.start();

            return connector;
        }

        surveyContext.recordCompletionStatus(SurveyActionGuard.SURVEY_INVALID.getCompletionStatus(),
                                             Collections.singletonList(SurveyActionGuard.SURVEY_INVALID.getName()),
                                             null,
                                             null,
                                             OSFAuditCode.WRONG_TYPE_OF_CONNECTOR.getMessageDefinition(surveyActionServiceName,
                                                                                                       connector.getClass().getName(),
                                                                                                       expectedConnectorClass.getName(),
                                                                                                       assetStore.getAssetGUID()));

        throw new ConnectorCheckedException(OSFErrorCode.WRONG_TYPE_OF_CONNECTOR.getMessageDefinition(surveyActionServiceName,
                                                                                                      connector.getClass().getName(),
                                                                                                      expectedConnectorClass.getName(),
                                                                                                      assetStore.getAssetGUID()),
                                            this.getClass().getName(),
                                            methodName);
    }


    /**
     * Report that the asset being surveyed has no connection, and stop the survey.
     * <br><br>
     * getConnectorToAsset() returns null - by contract - when the asset has no connection at all, rather than
     * failing.  A survey has no way to continue from there: the connector is how it reaches the resource the
     * asset describes.  Reporting it here, naming the asset, keeps the failure at the point where the cause is
     * still visible.  An asset can arrive in this state by being catalogued without a connection, or by being
     * created from a template whose connection was not copied with it.
     *
     * @param assetStore the asset store that could not supply a connector
     * @param methodName calling method
     * @throws ConnectorCheckedException always - this method does not return
     * @throws InvalidParameterException invalid property
     * @throws PropertyServerException problem with repositories
     * @throws UserNotAuthorizedException security problem
     */
    protected void throwNoAssetConnector(SurveyAssetStore assetStore,
                                         String           methodName) throws ConnectorCheckedException,
                                                                             InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        surveyContext.recordCompletionStatus(SurveyActionGuard.SURVEY_INVALID.getCompletionStatus(),
                                             Collections.singletonList(SurveyActionGuard.SURVEY_INVALID.getName()),
                                             null,
                                             null,
                                             OSFAuditCode.NO_ASSET_CONNECTOR.getMessageDefinition(surveyActionServiceName,
                                                                                                   assetStore.getAssetGUID()));

        throw new ConnectorCheckedException(OSFErrorCode.NO_ASSET_CONNECTOR.getMessageDefinition(surveyActionServiceName,
                                                                                                  assetStore.getAssetGUID()),
                                            this.getClass().getName(),
                                            methodName);
    }


    /**
     * This is the typical first analysis step of a survey action service.
     * It is used by survey action services that do not use the asset connector.
     *
     * @param expectedAssetType the type of asset that this survey service works on
     * @throws ConnectorCheckedException  problem with the connector
     * @throws InvalidParameterException  invalid property
     * @throws PropertyServerException    problem with repositories
     * @throws UserNotAuthorizedException security problem
     */
    protected void performCheckAssetAnalysisStep(String expectedAssetType) throws ConnectorCheckedException,
                                                                                  InvalidParameterException,
                                                                                  PropertyServerException,
                                                                                  UserNotAuthorizedException
    {
        final String methodName = "performCheckAssetAnalysisStep";

        AnnotationStore annotationStore = surveyContext.getAnnotationStore();
        AssetClient     assetClient     = surveyContext.getAssetClient(expectedAssetType);

        annotationStore.setAnalysisStep(AnalysisStep.CHECK_ASSET.getName());

        /*
         * Before performing any real work, check the type of the asset.
         */
        OpenMetadataRootElement assetElement = assetClient.getAssetByGUID(surveyContext.getAssetGUID(), assetClient.getGetOptions());

        if (assetElement == null)
        {
            surveyContext.recordCompletionStatus(SurveyActionGuard.SURVEY_INVALID.getCompletionStatus(),
                                                 Collections.singletonList(SurveyActionGuard.SURVEY_INVALID.getName()),
                                                 null,
                                                 null,
                                                 OSFAuditCode.NO_ASSET.getMessageDefinition(surveyContext.getAssetGUID(), surveyActionServiceName));

            super.throwNoAsset(surveyContext.getAssetGUID(),
                               surveyActionServiceName,
                               methodName);
        }
        else if (!propertyHelper.isTypeOf(assetElement.getElementHeader(), expectedAssetType))
        {
            surveyContext.recordCompletionStatus(SurveyActionGuard.SURVEY_INVALID.getCompletionStatus(),
                                                 Collections.singletonList(SurveyActionGuard.SURVEY_INVALID.getName()),
                                                 null,
                                                 null,
                                                 OSFAuditCode.WRONG_TYPE_OF_ASSET.getMessageDefinition(assetElement.getElementHeader().getGUID(),
                                                                                                       assetElement.getElementHeader().getType().getTypeName(),
                                                                                                       surveyActionServiceName,
                                                                                                       expectedAssetType));

            throw new ConnectorCheckedException(OSFErrorCode.INVALID_ASSET_TYPE.getMessageDefinition(assetElement.getElementHeader().getGUID(),
                                                                                                     assetElement.getElementHeader().getType().getTypeName(),
                                                                                                     surveyActionServiceName,
                                                                                                     expectedAssetType),
                                                this.getClass().getName(),
                                                methodName);
        }
    }


    /**
     * Return the nested schema type associated with the asset
     *
     * @param assetElement details of asset
     * @param schemaTypeName name of type for schema
     * @return nested schema type or null
     * @throws ConnectorCheckedException  problem with the connector
     * @throws InvalidParameterException  invalid property
     * @throws PropertyServerException    problem with repositories
     * @throws UserNotAuthorizedException security problem
     */
    protected OpenMetadataRootElement getRootSchemaType(OpenMetadataRootElement assetElement,
                                                        String                  schemaTypeName) throws InvalidParameterException,
                                                                                                       PropertyServerException,
                                                                                                       UserNotAuthorizedException,
                                                                                                       ConnectorCheckedException
    {
        final String methodName = "getRootSchemaType";

        if (assetElement != null)
        {
            RelatedMetadataElementSummary rootSchemaType = assetElement.getSchemaType();

            if (rootSchemaType == null)
            {
                /*
                 * The asset has no schema type yet, which is the ordinary state of a data file that has been
                 * catalogued but not yet surveyed - deriving the schema is what the caller is about to do.
                 * Null is what this method returns for "there is not one", and every caller already handles
                 * it by creating one; without this check the same situation arrives as a NullPointerException
                 * on the next line instead, and fails the survey.
                 */
                return null;
            }

            if (propertyHelper.isTypeOf(rootSchemaType.getRelatedElement().getElementHeader(), schemaTypeName))
            {
                return surveyContext.getSchemaTypeClient(schemaTypeName).getSchemaTypeByGUID(rootSchemaType.getRelatedElement().getElementHeader().getGUID(), null);
            }
            else
            {
                surveyContext.recordCompletionStatus(SurveyActionGuard.SURVEY_INVALID.getCompletionStatus(),
                                                     Collections.singletonList(SurveyActionGuard.SURVEY_INVALID.getName()),
                                                     null,
                                                     null,
                                                     OSFAuditCode.INVALID_ROOT_SCHEMA_TYPE.getMessageDefinition(assetElement.getElementHeader().getGUID(),
                                                                                                                assetElement.getElementHeader().getType().getTypeName(),
                                                                                                                surveyActionServiceName,
                                                                                                                schemaTypeName));

                super.throwWrongTypeOfRootSchema(assetElement.getElementHeader().getGUID(),
                                                 rootSchemaType.getRelatedElement().getElementHeader().getType().getTypeName(),
                                                 schemaTypeName,
                                                 surveyActionServiceName,
                                                 methodName);
            }
        }

        return null;
    }


    /**
     * Record that an asset does not have a schema.
     *
     * @param assetGUID unique identifier of the asset
     * @throws ConnectorCheckedException  problem with the connector
     * @throws InvalidParameterException  invalid property
     * @throws PropertyServerException    problem with repositories
     * @throws UserNotAuthorizedException security problem
     */
    protected void throwMissingSchemaType(String assetGUID) throws ConnectorCheckedException,
                                                                   InvalidParameterException,
                                                                   PropertyServerException,
                                                                   UserNotAuthorizedException
    {
        final String methodName = "throwMissingSchemaType";

        surveyContext.recordCompletionStatus(SurveyActionGuard.SURVEY_INVALID.getCompletionStatus(),
                                             Collections.singletonList(SurveyActionGuard.SURVEY_INVALID.getName()),
                                             null,
                                             null,
                                             OSFAuditCode.NO_SCHEMA.getMessageDefinition(surveyActionServiceName, assetGUID));

        throw new ConnectorCheckedException(OSFErrorCode.NO_SCHEMA.getMessageDefinition(surveyActionServiceName, assetGUID),
                                            this.getClass().getName(),
                                            methodName);
    }


    /**
     * Return the survey context for this survey action service.  This is typically called after the disconnect()
     * method is called.  If called before disconnect(), it may only contain partial results.
     *
     * @return survey context containing the results discovered (so far) by the survey action service.
     * @throws UserNotAuthorizedException the service is no longer active
     */
    protected SurveyContext getSurveyContext() throws UserNotAuthorizedException
    {
        final String methodName = "getSurveyContext";

        surveyContext.validateIsActive(methodName);
        return surveyContext;
    }


    /**
     * Retrieve a comma-separated list of strings that controls the survey.  It may be supplied as a request
     * parameter on the request that started this survey, or as a configuration property of this service's
     * connection.  The request parameter takes precedence, so that a single survey can be scoped differently
     * from the service's standing configuration.
     * <br>
     * Survey services must look in both places: the request parameters reach the service through the survey
     * context, not through its connection, so reading only the configuration properties silently ignores
     * anything the requester asked for.
     *
     * @param propertyName name of the request parameter / configuration property
     * @param defaultValue value to use if neither is set (may be null)
     * @return list of strings, or the default value if the property is not set
     * @throws UserNotAuthorizedException the service is no longer active
     */
    protected List<String> getArrayRequestOrConfigurationProperty(String       propertyName,
                                                                  List<String> defaultValue) throws UserNotAuthorizedException
    {
        if (surveyContext != null)
        {
            Map<String, String> requestParameters = surveyContext.getRequestParameters();

            if ((requestParameters != null) && (requestParameters.get(propertyName) != null))
            {
                String[] options = requestParameters.get(propertyName).split(",");

                return new ArrayList<>(Arrays.asList(options));
            }
        }

        return super.getArrayConfigurationProperty(propertyName, connectionBean.getConfigurationProperties(), defaultValue);
    }


    /**
     * Transfer common properties into an annotation.
     *
     * @param annotation       output annotation
     * @param annotationType   annotation type definition
     */
    public void setUpAnnotation(AnnotationProperties annotation,
                                AnnotationType       annotationType) throws UserNotAuthorizedException
    {
        this.setUpAnnotation(annotation, annotationType, null);
    }


    /**
     * Transfer common properties into one of several annotations of the same type in a single survey -
     * the measurements of each nested folder or file in a folder survey, say.  See
     * setUpAnnotation(annotation, annotationTypeName, subjectName) for why the subject is needed.
     *
     * @param annotation       output annotation
     * @param annotationType   annotation type definition
     * @param subjectName      what this annotation is about, or null where the type occurs once in a report
     * @throws UserNotAuthorizedException the service is not authorized to access the survey report
     */
    public void setUpAnnotation(AnnotationProperties annotation,
                                AnnotationType       annotationType,
                                String               subjectName) throws UserNotAuthorizedException
    {
        this.setUpAnnotation(annotation, annotationType.getName(), subjectName);

        annotation.setAnalysisStep(annotationType.getAnalysisStep());
        annotation.setSummary(annotationType.getSummary());
        annotation.setExplanation(annotationType.getExplanation());
        annotation.setExpression(annotationType.getExpression());
    }


    /**
     * Set up the identity of an annotation whose type is not one of the AnnotationType constants.
     * <br><br>
     * This is the part of an annotation that a survey service cannot skip: an annotation with no qualified
     * name is refused by the annotation store with OPEN-METADATA-400-004, and the survey then fails as a
     * whole - after it has opened the resource and done the work.  Setting it in one place is what keeps that
     * from depending on each survey service remembering to.
     *
     * @param annotation annotation to fill out
     * @param annotationTypeName name of the type of annotation
     * @throws UserNotAuthorizedException the service is not authorized to access the survey report
     */
    public void setUpAnnotation(AnnotationProperties annotation,
                                String               annotationTypeName) throws UserNotAuthorizedException
    {
        this.setUpAnnotation(annotation, annotationTypeName, null);
    }


    /**
     * Set up the identity of one of several annotations of the same type in a single survey.
     * <br><br>
     * qualifiedName is a unique property, so two annotations cannot share one.  The report GUID and the
     * annotation type are not enough to tell apart several annotations of the same type in one report - and
     * the timestamp that follows them does not settle it either, since it is only accurate to the second and
     * a survey writes its annotations far faster than that.  A survey that profiles each column of a file
     * produces exactly that shape, and without something to tell the annotations apart the second one is
     * refused with OMAG-COMMON-409-001 and the survey fails.
     * <br><br>
     * subjectName is what the annotation is about - the column being profiled, say.  It belongs in the name
     * on its own merits: "InspectDataValues" repeated once per column says nothing about which column, where
     * "InspectDataValues::customer_id" does.
     * <br><br>
     * subjectName also becomes the annotationSubject.  With the annotationType and the element the annotation
     * describes, it decides whether a later survey that makes the same finding updates this annotation rather
     * than creating a new one.  A survey service that has a more specific subject for the annotation's type -
     * the classification name of a classification annotation, say - sets annotationSubject after calling this.
     *
     * @param annotation annotation to fill out
     * @param annotationTypeName name of the type of annotation
     * @param subjectName what this annotation is about, or null where the type occurs once in a report
     * @throws UserNotAuthorizedException the service is not authorized to access the survey report
     */
    public void setUpAnnotation(AnnotationProperties annotation,
                                String               annotationTypeName,
                                String               subjectName) throws UserNotAuthorizedException
    {
        String assetGUID = surveyContext.getAssetGUID();
        String qualifier = (subjectName == null) ? "" : "::" + subjectName;
        String typeName  = (annotation.getAnnotationType() == null) ? annotationTypeName :  annotation.getAnnotationType();
        String name      = (subjectName == null) ? "" : " (" + subjectName + ") ";

        Date   discoveryDate = new Date();

        annotation.setQualifiedName(assetGUID + "::" + annotationTypeName + qualifier + "::" + discoveryDate.getTime());
        annotation.setDisplayName(typeName + name);
        annotation.setDescription("First discovered " + discoveryDate + " in survey report " + surveyContext.getAnnotationStore().getSurveyReportGUID());
        annotation.setAnnotationType(annotationTypeName);
        annotation.setAnnotationSubject(subjectName);
    }


    /**
     * Create an inventory in a CSV File.
     * @param annotationType details about the annotation
     * @param inventoryName name of the inventory (needs to be unique within the report
     * @param propertyNames list of properties names in order they should appear in the file
     * @param propertyList list of property maps
     * @param surveyReportGUID unique identifier of the report to connect the log file to
     * @return inventory annotation
     * @throws IOException problem writing file
     * @throws InvalidParameterException problem creating CSV file asset
     * @throws PropertyServerException repository problem creating CSV file asset
     * @throws UserNotAuthorizedException authorization problem creating CSV file asset
     * @throws ConnectorCheckedException survey has been asked to stop
     */
    protected ResourceProfileLogAnnotationProperties writePropertyListInventory(AnnotationType            annotationType,
                                                                                String                    inventoryName,
                                                                                List<String>              propertyNames,
                                                                                List<Map<String, String>> propertyList,
                                                                                String                    surveyReportGUID) throws InvalidParameterException,
                                                                                                                         PropertyServerException,
                                                                                                                         UserNotAuthorizedException,
                                                                                                                         IOException,
                                                                                                                         ConnectorCheckedException
    {
        ResourceProfileLogAnnotationProperties inventoryLog = new ResourceProfileLogAnnotationProperties();

        setUpAnnotation(inventoryLog, annotationType);

        List<String> dataProfileDataGUIDs = new ArrayList<>();
        dataProfileDataGUIDs.add(setUpExternalPropertyListLogFile(surveyReportGUID, inventoryName, propertyNames, propertyList));
        inventoryLog.setResourceProfileLogGUIDs(dataProfileDataGUIDs);

        return inventoryLog;
    }


    /**
     * Create and catalog a CSV file to store data about the list of names and the number of time they occur.
     *
     * @param surveyReportGUID identifier of the survey report
     * @param inventoryName name of the inventory (needs to be unique within the report
     * @param propertyNames list of properties names in order they should appear in the file
     * @param propertyList list of property maps
     * @return unique identifier of the GUID for the CSV asset
     * @throws IOException problem writing file
     * @throws InvalidParameterException problem creating CSV file asset
     * @throws PropertyServerException repository problem creating CSV file asset
     * @throws UserNotAuthorizedException authorization problem creating CSV file asset
     * @throws ConnectorCheckedException survey has been asked to stop
     */
    private String setUpExternalPropertyListLogFile(String                    surveyReportGUID,
                                                    String                    inventoryName,
                                                    List<String>              propertyNames,
                                                    List<Map<String, String>> propertyList) throws IOException,
                                                                                                   InvalidParameterException,
                                                                                                   PropertyServerException,
                                                                                                   UserNotAuthorizedException,
                                                                                                   ConnectorCheckedException
    {
        final String methodName = "setUpExternalNamePropertiesLogFile";

        String  logFileName = "surveys/report-" + surveyReportGUID + "-" + inventoryName + ".csv";
        File    logFile     = new File(logFileName);
        boolean newLogFile  = false;

        if (propertyList != null)
        {
            try
            {
                FileUtils.sizeOf(logFile);
            }
            catch (IllegalArgumentException notFound)
            {
                newLogFile = true;
            }


            List<String>  columnList = new ArrayList<>(propertyNames);
            StringBuilder fileHeader = new StringBuilder();
            boolean       isFirstElement = true;

            for (String columnName : columnList)
            {
                if (isFirstElement)
                {
                    isFirstElement = false;
                    fileHeader.append(columnName);
                }
                else
                {
                    fileHeader.append(",").append(columnName);
                }
            }

            fileHeader.append("\n");

            FileUtils.writeStringToFile(logFile, fileHeader.toString(), (String) null, false);

            SurveyAssetStore surveyAssetStore = surveyContext.getAssetStore();

            String assetGUID = surveyAssetStore.addCSVFileToCatalog(inventoryName + " for survey report " + surveyReportGUID,
                                                                    "Provides an inventory of the resources discovered during the survey.",
                                                                    logFile.getCanonicalPath(),
                                                                    null,
                                                                    ',',
                                                                    '"',
                                                                    surveyContext.getEgeriaRelease(),
                                                                    csvFileConnectorTypeGUID,
                                                                    null);

            if (newLogFile)
            {
                logRecord(methodName,
                          OSFAuditCode.CREATING_LOG_FILE.getMessageDefinition(surveyActionServiceName,
                                                                              logFileName,
                                                                              assetGUID));
            }
            else
            {
                logRecord(methodName,
                          OSFAuditCode.REUSING_LOG_FILE.getMessageDefinition(surveyActionServiceName,
                                                                             logFileName));
            }

            for (Map<String, String> properties : propertyList)
            {
                StringBuilder row = new StringBuilder();

                isFirstElement = true;

                for (String columnName : columnList)
                {
                    if (isFirstElement)
                    {
                        isFirstElement = false;
                        row.append(properties.get(columnName));
                    }
                    else
                    {
                        row.append(",").append(properties.get(columnName));
                    }
                }
                row.append("\n");

                FileUtils.writeStringToFile(logFile, row.toString(), (String) null, true);
            }

            return assetGUID;
        }

        return null;
    }



    /**
     * Create an inventory in a CSV File.
     * @param annotationType details about the annotation
     * @param inventoryName name of the inventory (needs to be unique within the report
     * @param names list of  names
     * @param surveyReportGUID unique identifier of the report to connect the log file to
     * @return inventory annotation
     * @throws IOException problem writing file
     * @throws InvalidParameterException problem creating CSV file asset
     * @throws PropertyServerException repository problem creating CSV file asset
     * @throws UserNotAuthorizedException authorization problem creating CSV file asset
     * @throws ConnectorCheckedException survey has been asked to stop
     */
    protected ResourceProfileLogAnnotationProperties writeNameListInventory(AnnotationType annotationType,
                                                                            String         inventoryName,
                                                                            List<String>   names,
                                                                            String        surveyReportGUID) throws InvalidParameterException,
                                                                                                          PropertyServerException,
                                                                                                          UserNotAuthorizedException,
                                                                                                          IOException,
                                                                                                          ConnectorCheckedException
    {
        ResourceProfileLogAnnotationProperties inventoryLog = new ResourceProfileLogAnnotationProperties();

        setUpAnnotation(inventoryLog, annotationType);

        List<String> dataProfileDataGUIDs = new ArrayList<>();
        dataProfileDataGUIDs.add(setUpExternalNamesLogFile(surveyReportGUID, inventoryName, names));
        inventoryLog.setResourceProfileLogGUIDs(dataProfileDataGUIDs);

        return inventoryLog;
    }



    /**
     * Create and catalog a CSV file to store data about the list of names and the number of time they occur.
     *
     * @param surveyReportGUID identifier of the survey report
     * @param inventoryName name of the inventory (needs to be unique within the report
     * @param names list of names
     * @return unique identifier of the GUID for the CSV asset
     * @throws IOException problem writing file
     * @throws InvalidParameterException problem creating CSV file asset
     * @throws PropertyServerException repository problem creating CSV file asset
     * @throws UserNotAuthorizedException authorization problem creating CSV file asset
     * @throws ConnectorCheckedException survey has been asked to stop
     */
    private String setUpExternalNamesLogFile(String       surveyReportGUID,
                                             String       inventoryName,
                                             List<String> names) throws IOException,
                                                                        InvalidParameterException,
                                                                        PropertyServerException,
                                                                        UserNotAuthorizedException,
                                                                        ConnectorCheckedException
    {
        final String methodName = "setUpExternalNamesLogFile";

        String  logFileName = "surveys/report-" + surveyReportGUID + "-" + inventoryName + ".csv";
        File    logFile     = new File(logFileName);
        boolean newLogFile  = false;

        try
        {
            FileUtils.sizeOf(logFile);
        }
        catch (IllegalArgumentException notFound)
        {
            newLogFile = true;
            FileUtils.writeStringToFile(logFile, "Name\n", (String)null, false);
        }

        SurveyAssetStore surveyAssetStore = surveyContext.getAssetStore();

        NewElementOptions newElementOptions = new NewElementOptions();

        newElementOptions.setIsOwnAnchor(true);
        newElementOptions.setParentGUID(surveyContext.getConnectorGUID());
        newElementOptions.setParentAtEnd1(true);
        newElementOptions.setParentRelationshipTypeName(OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName);

        String assetGUID = surveyAssetStore.addCSVFileToCatalog(inventoryName + " for survey report " + surveyReportGUID,
                                                                "Provides an inventory of the resources discovered during the survey.",
                                                                logFile.getCanonicalPath(),
                                                                null,
                                                                ',',
                                                                '"',
                                                                surveyContext.getEgeriaRelease(),
                                                                csvFileConnectorTypeGUID,
                                                                newElementOptions);

        if (newLogFile)
        {
            logRecord(methodName,
                      OSFAuditCode.CREATING_LOG_FILE.getMessageDefinition(surveyActionServiceName,
                                                                          logFileName,
                                                                          assetGUID));
        }
        else
        {
            logRecord(methodName,
                      OSFAuditCode.REUSING_LOG_FILE.getMessageDefinition(surveyActionServiceName,
                                                                         logFileName));
        }

        for (String name : names)
        {
            String row = name + "\n";

            FileUtils.writeStringToFile(logFile, row, (String)null, true);
        }

        return assetGUID;
    }


    /**
     * Create an inventory in a CSV File.
     * @param annotationType details about the annotation
     * @param inventoryName name of the inventory (needs to be unique within the report
     * @param nameCounts map of  names and how many times they appear
     * @param surveyReportGUID unique identifier of the report to connect the log file to
     * @return inventory annotation
     * @throws IOException problem writing file
     * @throws InvalidParameterException problem creating CSV file asset
     * @throws PropertyServerException repository problem creating CSV file asset
     * @throws UserNotAuthorizedException authorization problem creating CSV file asset
     * @throws ConnectorCheckedException survey has been asked to stop
     */
    protected ResourceProfileLogAnnotationProperties writeNameCountInventory(AnnotationType       annotationType,
                                                                             String               inventoryName,
                                                                             Map<String, Integer> nameCounts,
                                                                             String               surveyReportGUID) throws InvalidParameterException,
                                                                                                                 PropertyServerException,
                                                                                                                 UserNotAuthorizedException,
                                                                                                                 IOException,
                                                                                                                 ConnectorCheckedException
    {
        ResourceProfileLogAnnotationProperties inventoryLog = new ResourceProfileLogAnnotationProperties();

        setUpAnnotation(inventoryLog, annotationType);

        List<String> dataProfileDataGUIDs = new ArrayList<>();
        dataProfileDataGUIDs.add(setUpExternalNameCountLogFile(surveyReportGUID, inventoryName, nameCounts));
        inventoryLog.setResourceProfileLogGUIDs(dataProfileDataGUIDs);

        return inventoryLog;
    }


    /**
     * Create and catalog a CSV file to store data about the list of names and the number of time they occur.
     *
     * @param surveyReportGUID identifier of the survey report
     * @param inventoryName name of the inventory (needs to be unique within the report
     * @param nameCounts map of  names and how many times they appear
     * @return unique identifier of the GUID for the CSV asset
     * @throws IOException problem writing file
     * @throws InvalidParameterException problem creating CSV file asset
     * @throws PropertyServerException repository problem creating CSV file asset
     * @throws UserNotAuthorizedException authorization problem creating CSV file asset
     * @throws ConnectorCheckedException survey has been asked to stop
     */
    private String setUpExternalNameCountLogFile(String               surveyReportGUID,
                                                 String               inventoryName,
                                                 Map<String, Integer> nameCounts) throws IOException,
                                                                                         InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException,
                                                                                         ConnectorCheckedException
    {
        final String methodName = "setUpExternalNameCountLogFile";

        String  logFileName = "surveys/report-" + surveyReportGUID + "-" + inventoryName + ".csv";
        File    logFile     = new File(logFileName);
        boolean newLogFile  = false;

        try
        {
            FileUtils.sizeOf(logFile);
        }
        catch (IllegalArgumentException notFound)
        {
            newLogFile = true;
            FileUtils.writeStringToFile(logFile, "Name, Number of Occurrences\n", (String)null, false);
        }

        SurveyAssetStore surveyAssetStore = surveyContext.getAssetStore();

        NewElementOptions newElementOptions = new NewElementOptions();

        newElementOptions.setIsOwnAnchor(true);
        newElementOptions.setParentGUID(surveyContext.getConnectorGUID());
        newElementOptions.setParentAtEnd1(true);
        newElementOptions.setParentRelationshipTypeName(OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName);

        String assetGUID = surveyAssetStore.addCSVFileToCatalog(inventoryName + " for survey report " + surveyReportGUID,
                                                                "Provides an inventory of the resources discovered during the survey.",
                                                                logFile.getCanonicalPath(),
                                                                null,
                                                                ',',
                                                                '"',
                                                                surveyContext.getEgeriaRelease(),
                                                                csvFileConnectorTypeGUID,
                                                                newElementOptions);

        if (newLogFile)
        {
            logRecord(methodName,
                      OSFAuditCode.CREATING_LOG_FILE.getMessageDefinition(surveyActionServiceName,
                                                                          logFileName,
                                                                          assetGUID));
        }
        else
        {
            logRecord(methodName,
                      OSFAuditCode.REUSING_LOG_FILE.getMessageDefinition(surveyActionServiceName,
                                                                         logFileName));
        }

        for (String fileName : nameCounts.keySet())
        {
            String row = fileName + "," + nameCounts.get(fileName) + "\n";

            FileUtils.writeStringToFile(logFile, row, (String)null, true);
        }

        return assetGUID;
    }


    /**
     * Create an inventory in a CSV File.
     * @param annotationType details about the annotation
     * @param inventoryName name of the inventory (needs to be unique within the report
     * @param nameDescriptions map of  names and how many times they appear
     * @param surveyReportGUID unique identifier of the report to connect the log file to
     * @return inventory annotation
     * @throws IOException problem writing file
     * @throws InvalidParameterException problem creating CSV file asset
     * @throws PropertyServerException repository problem creating CSV file asset
     * @throws UserNotAuthorizedException authorization problem creating CSV file asset
     * @throws ConnectorCheckedException survey has been asked to stop
     */
    protected ResourceProfileLogAnnotationProperties writeNameDescriptionInventory(AnnotationType       annotationType,
                                                                                   String               inventoryName,
                                                                                   Map<String, String>  nameDescriptions,
                                                                                   String               surveyReportGUID) throws InvalidParameterException,
                                                                                                                       PropertyServerException,
                                                                                                                       UserNotAuthorizedException,
                                                                                                                       IOException,
                                                                                                                       ConnectorCheckedException
    {
        ResourceProfileLogAnnotationProperties inventoryLog = new ResourceProfileLogAnnotationProperties();

        setUpAnnotation(inventoryLog, annotationType);

        List<String> dataProfileDataGUIDs = new ArrayList<>();
        dataProfileDataGUIDs.add(setUpExternalNameDescriptionLogFile(surveyReportGUID, inventoryName, nameDescriptions));
        inventoryLog.setResourceProfileLogGUIDs(dataProfileDataGUIDs);

        return inventoryLog;
    }


    /**
     * Create and catalog a CSV file to store data about the list of names and the number of time they occur.
     *
     * @param surveyReportGUID identifier of the survey report
     * @param inventoryName name of the inventory (needs to be unique within the report
     * @param nameDescriptions map of  names and how many times they appear
     * @return unique identifier of the GUID for the CSV asset
     * @throws IOException problem writing file
     * @throws InvalidParameterException problem creating CSV file asset
     * @throws PropertyServerException repository problem creating CSV file asset
     * @throws UserNotAuthorizedException authorization problem creating CSV file asset
     * @throws ConnectorCheckedException survey has been asked to stop
     */
    private String setUpExternalNameDescriptionLogFile(String               surveyReportGUID,
                                                       String               inventoryName,
                                                       Map<String, String>  nameDescriptions) throws IOException,
                                                                                                     InvalidParameterException,
                                                                                                     PropertyServerException,
                                                                                                     UserNotAuthorizedException,
                                                                                                     ConnectorCheckedException
    {
        final String methodName = "setUpExternalNameDescriptionLogFile";

        String  logFileName = "surveys/report-" + surveyReportGUID + "-" + inventoryName + ".csv";
        File    logFile     = new File(logFileName);
        boolean newLogFile  = false;

        try
        {
            FileUtils.sizeOf(logFile);
        }
        catch (IllegalArgumentException notFound)
        {
            newLogFile = true;
            FileUtils.writeStringToFile(logFile, "Name, Description\n", (String)null, false);
        }

        SurveyAssetStore surveyAssetStore = surveyContext.getAssetStore();

        NewElementOptions newElementOptions = new NewElementOptions();

        newElementOptions.setIsOwnAnchor(true);
        newElementOptions.setParentGUID(surveyContext.getConnectorGUID());
        newElementOptions.setParentAtEnd1(true);
        newElementOptions.setParentRelationshipTypeName(OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName);

        String assetGUID = surveyAssetStore.addCSVFileToCatalog(inventoryName + " for survey report " + surveyReportGUID,
                                                                "Provides an inventory of the resources discovered during the survey.",
                                                                logFile.getCanonicalPath(),
                                                                null,
                                                                ',',
                                                                '"',
                                                                surveyContext.getEgeriaRelease(),
                                                                csvFileConnectorTypeGUID,
                                                                newElementOptions);

        if (newLogFile)
        {
            logRecord(methodName,
                      OSFAuditCode.CREATING_LOG_FILE.getMessageDefinition(surveyActionServiceName,
                                                                          logFileName,
                                                                          assetGUID));
        }
        else
        {
            logRecord(methodName,
                      OSFAuditCode.REUSING_LOG_FILE.getMessageDefinition(surveyActionServiceName,
                                                                         logFileName));
        }

        for (String fileName : nameDescriptions.keySet())
        {
            String row = fileName + "," + nameDescriptions.get(fileName) + "\n";

            FileUtils.writeStringToFile(logFile, row, (String)null, true);
        }

        return assetGUID;
    }


    /**
     * Retrieve and validate the list of embedded connectors and cast them to survey action service connector.
     * This is used by SurveyPipelines and SurveyScanningServices.
     *
     * @return list of survey action service connectors
     *
     * @throws ConnectorCheckedException one of the embedded connectors is not a survey action service
     */
    protected List<SurveyActionServiceConnector> getEmbeddedSurveyActionServices() throws ConnectorCheckedException
    {
        final String methodName = "getEmbeddedSurveyActionServices";
        
        List<SurveyActionServiceConnector> surveyActionServiceConnectors = null;

        if (embeddedConnectors != null)
        {
            surveyActionServiceConnectors = new ArrayList<>();

            for (Connector embeddedConnector : embeddedConnectors)
            {
                if (embeddedConnector != null)
                {
                    if (embeddedConnector instanceof SurveyActionServiceConnector)
                    {
                        surveyActionServiceConnectors.add((SurveyActionServiceConnector)embeddedConnector);
                    }
                    else
                    {
                        throw new ConnectorCheckedException(OSFErrorCode.INVALID_EMBEDDED_SURVEY_ACTION_SERVICE.getMessageDefinition(surveyActionServiceName),
                                                            this.getClass().getName(),
                                                            methodName);
                    }
                }
            }

            if (surveyActionServiceConnectors.isEmpty())
            {
                surveyActionServiceConnectors = null;
            }
        }

        return surveyActionServiceConnectors;
    }


    /**
     * Indicates that the survey action service is completely configured and can begin processing.
     * This is where the function of the survey action service is implemented.
     * This is a standard method from the Open Connector Framework (OCF) so
     * be sure to call super.start() in your version.
     *
     * @throws ConnectorCheckedException a problem within the survey action service.
     * @throws UserNotAuthorizedException the service was disconnected before/during start
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        super.start();

        final String methodName = "start";

        if (surveyContext == null)
        {
            throw new ConnectorCheckedException(OSFErrorCode.NULL_SURVEY_CONTEXT.getMessageDefinition(surveyActionServiceName),
                                                this.getClass().getName(),
                                                methodName);
        }

        finalAnalysisStep = this.getStringRequestOrConfigurationProperty(SurveyRequestParameter.FINAL_ANALYSIS_STEP.getName());
    }


    /**
     * Return the value of a string property that may be supplied either as a request parameter or as a configuration
     * property.  The request parameter takes precedence.
     *
     * @param propertyName name of the request parameter / configuration property
     * @return value, or null if the property is not set
     * @throws UserNotAuthorizedException the service is no longer active
     */
    private String getStringRequestOrConfigurationProperty(String propertyName) throws UserNotAuthorizedException
    {
        Map<String, String> requestParameters = surveyContext.getRequestParameters();

        if ((requestParameters != null) && (requestParameters.get(propertyName) != null))
        {
            return requestParameters.get(propertyName);
        }

        if ((connectionBean != null) &&
                (connectionBean.getConfigurationProperties() != null) &&
                (connectionBean.getConfigurationProperties().get(propertyName) != null))
        {
            return connectionBean.getConfigurationProperties().get(propertyName).toString();
        }

        return null;
    }


    /**
     * Test whether the survey should stop because the analysis step that has just completed is the final one
     * requested by the finalAnalysisStep request parameter (or configuration property).  A survey action service
     * calls this at the end of each analysis step, once it has stored the results of the step, and stops if it
     * returns true.  A survey that never reaches the requested step runs to completion.
     * <br><br>
     * The current analysis step is the one most recently set in the annotation store.
     *
     * @return true if the survey should stop
     * @throws UserNotAuthorizedException the service is no longer active
     */
    protected boolean isFinalAnalysisStep() throws UserNotAuthorizedException
    {
        final String methodName = "isFinalAnalysisStep";

        if (finalAnalysisStepReached)
        {
            return true;
        }

        if (finalAnalysisStep != null)
        {
            String currentAnalysisStep = surveyContext.getAnnotationStore().getAnalysisStep();

            if (finalAnalysisStep.equals(currentAnalysisStep))
            {
                finalAnalysisStepReached = true;

                logRecord(methodName, OSFAuditCode.FINAL_ANALYSIS_STEP_REACHED.getMessageDefinition(surveyActionServiceName,
                                                                                                     currentAnalysisStep,
                                                                                                     surveyContext.getAssetGUID()));
            }
        }

        return finalAnalysisStepReached;
    }


    /**
     * Return whether this survey stopped because it completed the final analysis step requested.  A survey
     * pipeline uses this to stop running the survey action services that follow.
     *
     * @return flag
     */
    protected boolean hasReachedFinalAnalysisStep()
    {
        return finalAnalysisStepReached;
    }


    /**
     * Set up the survey's completion message if some of the databases that it found could not be surveyed.  The
     * survey has still completed successfully.  The default completion message is used if they were all surveyed.
     *
     * @param databaseStatuses status of each database that the survey was asked to cover
     * @param collectionName plural name to use for the databases in the message
     * @throws InvalidParameterException invalid completion status
     * @throws PropertyServerException problem with repositories
     * @throws UserNotAuthorizedException the service is no longer active
     */
    protected void recordDatabasesNotSurveyed(Map<String, DatabaseAccessStatus> databaseStatuses,
                                              String                            collectionName) throws InvalidParameterException,
                                                                                                      PropertyServerException,
                                                                                                      UserNotAuthorizedException
    {
        int noAccessCount = 0;
        int notOpenCount  = 0;
        int failedCount   = 0;

        for (DatabaseAccessStatus databaseStatus : databaseStatuses.values())
        {
            if (databaseStatus == DatabaseAccessStatus.NO_ACCESS)
            {
                noAccessCount++;
            }
            else if (databaseStatus == DatabaseAccessStatus.NOT_OPEN)
            {
                notOpenCount++;
            }
            else if (databaseStatus == DatabaseAccessStatus.FAILED)
            {
                failedCount++;
            }
        }

        int notSurveyedCount = noAccessCount + notOpenCount + failedCount;

        if ((notSurveyedCount > 0) && (this.isActive()))
        {
            surveyContext.recordCompletionStatus(SurveyActionGuard.SURVEY_COMPLETED.getCompletionStatus(),
                                                 Collections.singletonList(SurveyActionGuard.SURVEY_COMPLETED.getName()),
                                                 null,
                                                 null,
                                                 OSFAuditCode.DATABASES_NOT_SURVEYED.getMessageDefinition(surveyActionServiceName,
                                                                                                          surveyContext.getAssetGUID(),
                                                                                                          Integer.toString(notSurveyedCount),
                                                                                                          Integer.toString(databaseStatuses.size()),
                                                                                                          collectionName,
                                                                                                          Integer.toString(noAccessCount),
                                                                                                          Integer.toString(notOpenCount),
                                                                                                          Integer.toString(failedCount),
                                                                                                          surveyContext.getAnnotationStore().getSurveyReportGUID()));
        }
    }


    /**
     * Provide a common exception for unexpected errors.
     *
     * @param methodName calling method
     * @param error caught exception
     * @throws ConnectorCheckedException wrapped exception
     */
    protected void handleUnexpectedException(String      methodName,
                                             Exception   error) throws ConnectorCheckedException
    {
        throw new ConnectorCheckedException(OSFErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(surveyActionServiceName,
                                                                                                   error.getClass().getName(),
                                                                                                   methodName,
                                                                                                   error.getMessage()),
                                            this.getClass().getName(),
                                            methodName);
    }


    /**
     * Free up any resources held since the connector is no longer needed.
     *
     * @throws ConnectorCheckedException the connector detected a problem.
     */
    @Override
    public  synchronized void disconnect() throws ConnectorCheckedException
    {
        if (connector != null)
        {
            connector.disconnect();
        }

        if (surveyContext != null)
        {
            surveyContext.disconnect();
        }

        super.disconnect();
    }
}
