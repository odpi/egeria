/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.opensurvey;

import org.odpi.openmetadata.frameworks.connectors.properties.beans.Connection;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.handlers.AnnotationHandler;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.RequestForActionTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.*;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The AnnotationStore provides the interface used by a survey action service to
 * store annotations in the open metadata repositories.
 */
public class AnnotationStore
{
    /**
     * Name of the additional property in the survey report that holds the unique identifier of the connection used to
     * reach the asset.
     */
    public static final String CONNECTION_GUID_PROPERTY = "connectionGUID";

    /**
     * Name of the additional property in the survey report that holds the qualified name of the connection used to reach
     * the asset.
     */
    public static final String CONNECTION_QUALIFIED_NAME_PROPERTY = "connectionQualifiedName";

    private final OpenMetadataClient openMetadataStore;
    private final String             userId;
    private final String             assetGUID;
    private final String             externalSourceGUID;
    private final String             externalSourceName;
    private       boolean            forLineage              = false;
    private       boolean            forDuplicateProcessing  = false;
    private       boolean            useCurrentEffectiveTime = false;

    private String surveyReportGUID;
    private String reportQualifiedName;
    private String reportDisplayName;
    private String surveyDescription;
    private String surveyPurpose;
    private String analysisStep = null;

    private final AnnotationHandler annotationHandler;

    /*
     * The annotations that already describe each element, retrieved the first time an annotation is added for
     * the element and kept up to date by the annotation handler for the rest of the survey.  Map from the
     * described element's unique identifier to its annotations.
     */
    private final Map<String, List<OpenMetadataRootElement>> reuseCandidates = new HashMap<>();

    /*
     * The connections used to reach the surveyed asset, in the order they were used.  Map from unique identifier to
     * qualified name.  There is typically one, but a pipeline of surveys may use more.
     */
    private final Map<String, String> assetConnections = new LinkedHashMap<>();

    private static final PropertyHelper propertyHelper = new PropertyHelper();


    /**
     * Constructor sets up the key parameters for accessing the annotations store and creates
     * a survey report.  This constructor is used by the engine service running a survey action service.
     *
     * @param userId              calling user
     * @param assetGUID           unique of the asset that describes the resource being surveyed
     * @param openMetadataStore   access to the open metadata repositories
     * @param annotationHandler   client capable of managing annotation
     * @param externalSourceGUID  unique identifier of the external source that is supplying the survey data
     * @param externalSourceName  unique name of the external source that is supplying the survey data
     * @param reportQualifiedName qualified name of report
     * @param reportDisplayName   display name of report
     * @param surveyDescription   description of report
     * @param surveyPurpose       purpose of the survey
     * @param engineActionGUID    unique identifier of the engine action that started this report
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem retrieving annotations from the annotation store.
     */
    public AnnotationStore(String             userId,
                           String             assetGUID,
                           OpenMetadataClient openMetadataStore,
                           AnnotationHandler  annotationHandler,
                           String             externalSourceGUID,
                           String             externalSourceName,
                           String             reportQualifiedName,
                           String             reportDisplayName,
                           String             surveyDescription,
                           String             surveyPurpose,
                           String             engineActionGUID) throws InvalidParameterException,
                                                                       UserNotAuthorizedException,
                                                                       PropertyServerException
    {
        this.userId              = userId;
        this.annotationHandler   = annotationHandler;
        this.assetGUID           = assetGUID;
        this.openMetadataStore   = openMetadataStore;
        this.externalSourceGUID  = externalSourceGUID;
        this.externalSourceName  = externalSourceName;
        this.reportQualifiedName = reportQualifiedName;
        this.reportDisplayName   = reportDisplayName;
        this.surveyDescription   = surveyDescription;
        this.surveyPurpose       = surveyPurpose;


        ElementProperties properties = propertyHelper.addStringProperty(null,
                                                                        OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                        reportQualifiedName);
        properties = propertyHelper.addStringProperty(properties,
                                                      OpenMetadataProperty.DISPLAY_NAME.name,
                                                      reportDisplayName);

        properties = propertyHelper.addStringArrayProperty(properties,
                                                           OpenMetadataProperty.AUTHORS.name,
                                                           Collections.singletonList(userId));

        properties = propertyHelper.addStringProperty(properties,
                                                      OpenMetadataProperty.DESCRIPTION.name,
                                                      surveyDescription);

        properties = propertyHelper.addStringProperty(properties,
                                                      OpenMetadataProperty.PURPOSE.name,
                                                      surveyPurpose);

        Date startDate = new Date();
        properties = propertyHelper.addDateProperty(properties,
                                                    OpenMetadataProperty.START_TIME.name,
                                                    startDate);

        properties = propertyHelper.addDateProperty(properties,
                                                    OpenMetadataProperty.CREATED_TIME.name,
                                                    startDate);

        NewElementOptions newElementOptions = new NewElementOptions();

        newElementOptions.setExternalSourceGUID(externalSourceGUID);
        newElementOptions.setExternalSourceName(externalSourceName);

        newElementOptions.setAnchorGUID(assetGUID);
        newElementOptions.setIsOwnAnchor(false);

        newElementOptions.setParentGUID(assetGUID);
        newElementOptions.setParentAtEnd1(true);
        newElementOptions.setParentRelationshipTypeName(OpenMetadataType.REPORT_SUBJECT_RELATIONSHIP.typeName);


        this.surveyReportGUID = openMetadataStore.createMetadataElementInStore(userId,
                                                                               OpenMetadataType.SURVEY_REPORT.typeName,
                                                                               newElementOptions,
                                                                               null,
                                                                               new NewElementProperties(properties),
                                                                               null);

        if ((surveyReportGUID != null) && (engineActionGUID != null))
        {
            openMetadataStore.createRelatedElementsInStore(userId,
                                                           OpenMetadataType.REPORT_ORIGINATOR_RELATIONSHIP.typeName,
                                                           engineActionGUID,
                                                           surveyReportGUID,
                                                           new MakeAnchorOptions(newElementOptions),
                                                           null);
        }
    }


    /**
     * Allow a subclass to override the survey report GUID.
     *
     * @param surveyReportGUID unique identifier of the survey report.
     */
    protected void setSurveyReportGUID(String surveyReportGUID)
    {
        this.surveyReportGUID = surveyReportGUID;
    }


    /*
     * Methods to control how methods to the open metadata store are called.
     */

    /**
     * Return the forLineage setting.
     *
     * @return boolean
     */
    public boolean isForLineage()
    {
        return forLineage;
    }


    /**
     * Set up the forLineage setting.
     *
     * @param forLineage boolean
     */
    public void setForLineage(boolean forLineage)
    {
        this.forLineage = forLineage;
    }


    /**
     * Return the forDuplicateProcessing setting.
     *
     * @return boolean
     */
    public boolean isForDuplicateProcessing()
    {
        return forDuplicateProcessing;
    }


    /**
     * Set up the forDuplicateProcessing setting.
     *
     * @param forDuplicateProcessing boolean
     */
    public void setForDuplicateProcessing(boolean forDuplicateProcessing)
    {
        this.forDuplicateProcessing = forDuplicateProcessing;
    }


    /**
     * Return the boolean setting for whether the current time for requests or null.
     *
     * @return boolean
     */
    public boolean isUseCurrentEffectiveTime()
    {
        return useCurrentEffectiveTime;
    }


    /**
     * Set up the boolean setting for whether the current time for requests or null.
     *
     * @param useCurrentEffectiveTime boolean
     */
    public void setUseCurrentEffectiveTime(boolean useCurrentEffectiveTime)
    {
        this.useCurrentEffectiveTime = useCurrentEffectiveTime;
    }


    /**
     * Return the appropriate effectiveTime for a request.
     *
     * @return date
     */
    private Date getEffectiveTime()
    {
        if (useCurrentEffectiveTime)
        {
            return new Date();
        }

        return null;
    }


    /*
     * Managing the survey report
     */

    /**
     * Return the report identifier for this survey context.  Any new annotations added to this survey context
     * will be linked to this report.
     *
     * @return unique identifier (guid) of the new survey report.
     */
    public String getSurveyReportGUID()
    {
        return surveyReportGUID;
    }


    /**
     * Return the locally defined analysis step.  This value is used in annotations generated in this phase.
     *
     * @return name of analysis step
     */
    public String getAnalysisStep()
    {
        return analysisStep;
    }


    /**
     * Set up the name of the current analysis step.
     *
     * @param analysisStep name
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem updating the survey report
     */
    public void setAnalysisStep(String analysisStep) throws InvalidParameterException,
                                                            PropertyServerException,
                                                            UserNotAuthorizedException
    {
        this.analysisStep = analysisStep;

        ElementProperties properties = propertyHelper.addStringProperty(null,
                                                                        OpenMetadataProperty.ANALYSIS_STEP.name,
                                                                        analysisStep);

        UpdateOptions updateOptions = new UpdateOptions();

        updateOptions.setExternalSourceGUID(externalSourceGUID);
        updateOptions.setExternalSourceName(externalSourceName);
        updateOptions.setMergeUpdate(true);

        openMetadataStore.updateMetadataElementInStore(userId,
                                                       surveyReportGUID,
                                                       updateOptions,
                                                       properties);
    }


    /**
     * Return the unique name of the survey report that will result from this survey request.
     *
     * @return String report name
     */
    public String getReportQualifiedName()
    {
        return reportQualifiedName;
    }


    /**
     * Set up the unique name of the survey report that will result from this survey request.
     * The survey action engine will set up a default fully-qualified name.  This method enables it to be overridden.
     *
     * @param reportName String report name
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem updating the survey report
     */
    public void setReportQualifiedName(String reportName) throws InvalidParameterException,
                                                                 PropertyServerException,
                                                                 UserNotAuthorizedException
    {
        this.reportQualifiedName = reportName;

        ElementProperties properties = propertyHelper.addStringProperty(null,
                                                                        OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                        reportQualifiedName);
        UpdateOptions updateOptions = new UpdateOptions();

        updateOptions.setExternalSourceGUID(externalSourceGUID);
        updateOptions.setExternalSourceName(externalSourceName);
        updateOptions.setMergeUpdate(true);

        openMetadataStore.updateMetadataElementInStore(userId,
                                                       surveyReportGUID,
                                                       updateOptions,
                                                       properties);
    }


    /**
     * Return the display name of the survey report that will result from this survey request.
     *
     * @return String report name
     */
    public String getReportDisplayName()
    {
        return reportDisplayName;
    }


    /**
     * Set up the display name of the survey report that will result from this survey request.
     * The default name is null.
     *
     * @param reportName String report name
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem updating the survey report
     */
    public void setReportDisplayName(String reportName) throws InvalidParameterException,
                                                               PropertyServerException,
                                                               UserNotAuthorizedException
    {
        this.reportDisplayName = reportName;

        ElementProperties properties = propertyHelper.addStringProperty(null,
                                                                        OpenMetadataProperty.DISPLAY_NAME.name,
                                                                        reportDisplayName);
        UpdateOptions updateOptions = new UpdateOptions();

        updateOptions.setExternalSourceGUID(externalSourceGUID);
        updateOptions.setExternalSourceName(externalSourceName);
        updateOptions.setMergeUpdate(true);

        openMetadataStore.updateMetadataElementInStore(userId,
                                                       surveyReportGUID,
                                                       updateOptions,
                                                       properties);
    }


    /**
     * Return the description for the survey report that will result from this survey request.
     * The default value is null.
     *
     * @return String report description
     */
    public String getSurveyDescription()
    {
        return surveyDescription;
    }


    /**
     * Set up the description for the survey report that will result from this survey request.
     *
     * @param surveyDescription String report description
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem updating the survey report
     */
    public void setSurveyDescription(String surveyDescription) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException
    {
        this.surveyDescription = surveyDescription;

        ElementProperties properties = propertyHelper.addStringProperty(null,
                                                                        OpenMetadataProperty.DESCRIPTION.name,
                                                                        surveyDescription);
        UpdateOptions updateOptions = new UpdateOptions();

        updateOptions.setExternalSourceGUID(externalSourceGUID);
        updateOptions.setExternalSourceName(externalSourceName);
        updateOptions.setMergeUpdate(true);

        openMetadataStore.updateMetadataElementInStore(userId,
                                                       surveyReportGUID,
                                                       updateOptions,
                                                       properties);
    }


    /**
     * Return the purpose of the survey.
     *
     * @return string
     */
    public String getSurveyPurpose()
    {
        return surveyPurpose;
    }


    /**
     * Set up the purpose of the survey.
     *
     * @param surveyPurpose string
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem updating the survey report
     */
    public void setSurveyPurpose(String surveyPurpose) throws InvalidParameterException,
                                                              PropertyServerException,
                                                              UserNotAuthorizedException
    {
        this.surveyPurpose = surveyPurpose;

        ElementProperties properties = propertyHelper.addStringProperty(null,
                                                                        OpenMetadataProperty.PURPOSE.name,
                                                                        surveyPurpose);
        UpdateOptions updateOptions = new UpdateOptions();

        updateOptions.setExternalSourceGUID(externalSourceGUID);
        updateOptions.setExternalSourceName(externalSourceName);
        updateOptions.setMergeUpdate(true);

        openMetadataStore.updateMetadataElementInStore(userId,
                                                       surveyReportGUID,
                                                       updateOptions,
                                                       properties);
    }


    /**
     * Set up the completion message,
     *
     * @param completionMessage new completion message
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem updating the survey report
     */
    public void setCompletionMessage(String completionMessage) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException
    {
        ElementProperties properties = propertyHelper.addStringProperty(null,
                                                                        OpenMetadataProperty.COMPLETION_MESSAGE.name,
                                                                        completionMessage);
        properties = propertyHelper.addDateProperty(properties,
                                                    OpenMetadataProperty.COMPLETION_TIME.name,
                                                    new Date());

        UpdateOptions updateOptions = new UpdateOptions();

        updateOptions.setExternalSourceGUID(externalSourceGUID);
        updateOptions.setExternalSourceName(externalSourceName);
        updateOptions.setMergeUpdate(true);

        openMetadataStore.updateMetadataElementInStore(userId,
                                                       surveyReportGUID,
                                                       updateOptions,
                                                       properties);
    }


    /**
     * Record the connection that the survey used to reach the asset in the additional properties of the survey report.
     * If the survey uses more than one connection, the values are comma-separated lists in the order that the
     * connections were first used.  Only the identifiers of the connection are recorded: its credentials are not.
     *
     * @param connection connection used to create the connector to the asset
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem updating the survey report
     */
    public void recordAssetConnection(Connection connection) throws InvalidParameterException,
                                                                    PropertyServerException,
                                                                    UserNotAuthorizedException
    {
        if ((connection == null) || (connection.getGUID() == null) || (assetConnections.containsKey(connection.getGUID())))
        {
            return;
        }

        assetConnections.put(connection.getGUID(), (connection.getQualifiedName() == null) ? "" : connection.getQualifiedName());

        Map<String, String> additionalProperties = new HashMap<>();

        additionalProperties.put(CONNECTION_GUID_PROPERTY, String.join(",", assetConnections.keySet()));
        additionalProperties.put(CONNECTION_QUALIFIED_NAME_PROPERTY, String.join(",", assetConnections.values()));

        UpdateOptions updateOptions = new UpdateOptions();

        updateOptions.setExternalSourceGUID(externalSourceGUID);
        updateOptions.setExternalSourceName(externalSourceName);
        updateOptions.setMergeUpdate(true);

        openMetadataStore.updateMetadataElementInStore(userId,
                                                       surveyReportGUID,
                                                       updateOptions,
                                                       propertyHelper.addStringMapProperty(null,
                                                                                           OpenMetadataProperty.ADDITIONAL_PROPERTIES.name,
                                                                                           additionalProperties));
    }


    /*
     * Managing the annotations for the survey report.
     */

    /**
     * Return the list of Annotations created for the element by previous runs of the survey action service.
     * This method follows the AssociatedAnnotation relationship from the supplied element to the
     *
     * @param elementGUID unique identifier of the element to query
     * @return list of annotation (or null if none are registered)
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem retrieving annotations from the annotation store.
     */
    public List<OpenMetadataRootElement> getAnnotationsForElement(String elementGUID) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        return annotationHandler.getAnnotationsForElement(userId, elementGUID, this.getQueryOptions());
    }


    /**
     * Return the current list of annotations created by this survey run.
     * This method is used by survey pipeline steps to pick up the annotations
     *
     * @param startFrom starting position in the list.
     * @param pageSize  maximum number of elements that can be returned
     * @return list of annotation (or null if none are registered)
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem retrieving annotations from the annotation store.
     */
    public List<OpenMetadataRootElement> getNewAnnotations(int startFrom,
                                                           int pageSize) throws InvalidParameterException,
                                                                                UserNotAuthorizedException,
                                                                                PropertyServerException
    {
        return annotationHandler.getNewAnnotations(userId, surveyReportGUID, this.getQueryOptions(startFrom, pageSize));
    }


    /**
     * Return any annotations attached to this annotation.
     *
     * @param annotationGUID parent annotation
     * @return list of AnnotationProperties objects
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException    there was a problem that occurred within the property server.
     */
    public List<OpenMetadataRootElement> getExtendedAnnotations(String annotationGUID) throws InvalidParameterException,
                                                                                              UserNotAuthorizedException,
                                                                                              PropertyServerException
    {
        return annotationHandler.getAnnotationExtensions(userId, annotationGUID, this.getQueryOptions());
    }


    /**
     * Return a specific annotation stored in the annotation store (previous or new).
     *
     * @param annotationGUID unique identifier of the annotation
     * @return annotation object
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem retrieving the annotation from the annotation store.
     */
    public OpenMetadataRootElement getAnnotation(String annotationGUID) throws InvalidParameterException,
                                                                               UserNotAuthorizedException,
                                                                               PropertyServerException
    {
        return annotationHandler.getAnnotationByGUID(userId, annotationGUID, this.getGetOptions());
    }


    /**
     * Add an annotation to this survey report.  If an earlier survey run recorded the same finding about the
     * same element - an annotation of the same type, with the same annotationType and annotationSubject - that
     * annotation is updated with the new properties and reused - linked to this report as well - rather than a
     * duplicate being created, so repeated surveys of a resource add no new annotations.
     * <br>
     * Annotations are anchored to the surveyed asset rather than to a survey report, because one annotation
     * can be reported by many survey reports.  Each report links the annotations it reported through
     * ReportedAnnotation, and each annotation is linked to the element it describes through
     * AssociatedAnnotation.
     *
     * @param annotationProperties  annotation object
     * @param associatedElementGUID unique identifier of the element that the annotation describes.  If this
     *                              is null, the annotation describes the surveyed asset.
     * @return unique identifier of the annotation - new or reused
     * @throws InvalidParameterException  the annotation is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem adding the annotation to the annotation store.
     */
    public String addAnnotation(AnnotationProperties annotationProperties,
                                String               associatedElementGUID) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        AnnotationHandler.AnnotationResult annotationResult = this.addOrReuseAnnotation(annotationProperties, associatedElementGUID);

        if (annotationResult != null)
        {
            return annotationResult.annotationGUID();
        }

        return null;
    }


    /**
     * Add an annotation to this survey report, reusing a matching annotation from an earlier survey run if
     * there is one.  The matching, reuse and migration rules are described on
     * AnnotationHandler.addAnnotationToReport.
     *
     * @param annotationProperties  annotation object
     * @param associatedElementGUID unique identifier of the element that the annotation describes (null for the asset)
     * @return unique identifier of the annotation, and whether it was created
     * @throws InvalidParameterException  the annotation is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem adding the annotation to the annotation store.
     */
    private synchronized AnnotationHandler.AnnotationResult addOrReuseAnnotation(AnnotationProperties annotationProperties,
                                                                                 String               associatedElementGUID) throws InvalidParameterException,
                                                                                                                                    UserNotAuthorizedException,
                                                                                                                                    PropertyServerException
    {
        String describedElementGUID = associatedElementGUID;

        if (describedElementGUID == null)
        {
            describedElementGUID = assetGUID;
        }

        return annotationHandler.addAnnotationToReport(userId,
                                                       assetGUID,
                                                       surveyReportGUID,
                                                       describedElementGUID,
                                                       annotationProperties,
                                                       this.getMakeAnchorOptions(),
                                                       this.getReuseCandidates(describedElementGUID),
                                                       this.getGetOptions());
    }


    /**
     * Return the annotations that already describe an element, as candidates for reuse.  They are retrieved
     * - every page of them - the first time an annotation is added for the element, and the annotation handler
     * keeps the list up to date as this survey adds annotations.  Retrieving them for every annotation instead
     * makes the cost of a survey grow with the square of its number of annotations, because a survey typically
     * describes everything it finds against its asset.
     * <br>
     * Annotations that another survey adds to the same element while this one is running are not seen, so the
     * two may record the same annotation.  The next survey to report it merges them, as it does for annotations
     * from before reuse was introduced.
     *
     * @param describedElementGUID unique identifier of the described element
     * @return modifiable list of annotations
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    there is a problem with the metadata store
     */
    private List<OpenMetadataRootElement> getReuseCandidates(String describedElementGUID) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        List<OpenMetadataRootElement> candidates = reuseCandidates.get(describedElementGUID);

        if (candidates == null)
        {
            candidates = annotationHandler.getAllAnnotationsForElement(userId, describedElementGUID, this.getQueryOptions());

            reuseCandidates.put(describedElementGUID, candidates);
        }

        return candidates;
    }


    /**
     * Add an annotation and link it to an existing annotation that it extends.  An annotation reused from an
     * earlier survey run is already linked to the annotation it extends, so the link is only made for a new one.
     *
     * @param parentAnnotationGUID unique identifier of the annotation that this new one is to be attached to
     * @param annotationProperties annotation object
     * @return unique identifier of the annotation - new or reused
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem saving annotations in the annotation store.
     */
    public String addAnnotationExtension(String               parentAnnotationGUID,
                                         AnnotationProperties annotationProperties) throws InvalidParameterException,
                                                                                           UserNotAuthorizedException,
                                                                                           PropertyServerException
    {
        AnnotationHandler.AnnotationResult annotationResult = this.addOrReuseAnnotation(annotationProperties, null);

        if (annotationResult == null)
        {
            return null;
        }

        if ((annotationResult.created()) && (annotationResult.annotationGUID() != null) && (parentAnnotationGUID != null))
        {
            annotationHandler.linkAnnotationToItsPredecessor(userId,
                                                             parentAnnotationGUID,
                                                             annotationResult.annotationGUID(),
                                                             getMakeAnchorOptions(),
                                                             null);
        }

        return annotationResult.annotationGUID();
    }


    /**
     * Replace the current properties of an annotation.
     *
     * @param annotationProperties new properties
     * @return boolean - true if an update occurred
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem updating the annotation in the annotation store.
     */
    public boolean updateAnnotation(String               annotationGUID,
                                    AnnotationProperties annotationProperties) throws InvalidParameterException,
                                                                                      UserNotAuthorizedException,
                                                                                      PropertyServerException
    {
        UpdateOptions updateOptions = new UpdateOptions(this.getMakeAnchorOptions());
        updateOptions.setMergeUpdate(true);

        this.forgetReuseCandidates(annotationGUID);

        return annotationHandler.updateAnnotation(userId,
                                                  annotationGUID,
                                                  updateOptions,
                                                  annotationProperties);
    }


    /**
     * Attach a request for action annotation to the element that needs attention.
     *
     * @param annotationGUID               unique identifier of the annotation
     * @param elementGUID         unique identifier of the associated element
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkRequestForActionTarget(String                           annotationGUID,
                                           String                           elementGUID,
                                           RequestForActionTargetProperties relationshipProperties) throws InvalidParameterException,
                                                                                                           PropertyServerException,
                                                                                                           UserNotAuthorizedException
    {
        annotationHandler.linkRequestForActionTarget(userId, annotationGUID, elementGUID, getMakeAnchorOptions(), relationshipProperties);
    }


    /**
     * Detach a request for action annotation from its intended target element.
     *
     * @param annotationGUID               unique identifier of the annotation
     * @param elementGUID         unique identifier of the associated element
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachRequestForActionTarget(String        annotationGUID,
                                             String        elementGUID) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException
    {
        annotationHandler.detachRequestForActionTarget(userId, annotationGUID, elementGUID, new DeleteOptions(getMakeAnchorOptions()));
    }


    /**
     * Remove an annotation from the annotation store.
     *
     * @param annotationGUID unique identifier of the annotation
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user id not authorized to issue this request
     * @throws PropertyServerException    there was a problem deleting the annotation from the annotation store.
     */
    public void deleteAnnotation(String annotationGUID) throws InvalidParameterException,
                                                               UserNotAuthorizedException,
                                                               PropertyServerException
    {
        DeleteOptions deleteOptions = new DeleteOptions(this.getMakeAnchorOptions());

        this.forgetReuseCandidates(annotationGUID);

        annotationHandler.deleteAnnotation(userId, annotationGUID, deleteOptions);
    }


    /**
     * Discard the cached reuse candidates for any element that an annotation describes, because the annotation
     * is being changed or removed.  They are retrieved again the next time an annotation is added for the
     * element.
     *
     * @param annotationGUID unique identifier of the annotation
     */
    private synchronized void forgetReuseCandidates(String annotationGUID)
    {
        if (annotationGUID != null)
        {
            List<String> staleElementGUIDs = new ArrayList<>();

            for (Map.Entry<String, List<OpenMetadataRootElement>> entry : reuseCandidates.entrySet())
            {
                for (OpenMetadataRootElement candidate : entry.getValue())
                {
                    if ((candidate != null) &&
                            (candidate.getElementHeader() != null) &&
                            (annotationGUID.equals(candidate.getElementHeader().getGUID())))
                    {
                        staleElementGUIDs.add(entry.getKey());
                        break;
                    }
                }
            }

            for (String staleElementGUID : staleElementGUIDs)
            {
                reuseCandidates.remove(staleElementGUID);
            }
        }
    }


    /**
     * Return the default get options.
     *
     * @return default values
     */
    protected GetOptions getGetOptions()
    {
        GetOptions getOptions = new GetOptions();

        getOptions.setForLineage(forLineage);
        getOptions.setForDuplicateProcessing(forDuplicateProcessing);
        getOptions.setEffectiveTime(getEffectiveTime());

        return getOptions;
    }


    /**
     * Return the default get options.
     *
     * @return default values
     */
    protected QueryOptions getQueryOptions()
    {
        return new QueryOptions(getGetOptions());
    }


    /**
     * Return the default get options.
     *
     * @return default values
     */
    protected QueryOptions getQueryOptions(int startFrom,
                                           int pageSize)
    {
        QueryOptions queryOptions = new QueryOptions(getGetOptions());

        queryOptions.setStartFrom(startFrom);
        queryOptions.setPageSize(pageSize);

        return queryOptions;
    }


    /**
     * Return the default metadata source options.
     *
     * @return default values
     */
    protected MakeAnchorOptions getMakeAnchorOptions()
    {
        MakeAnchorOptions makeAnchorOptions = new MakeAnchorOptions();

        makeAnchorOptions.setForLineage(forLineage);
        makeAnchorOptions.setForDuplicateProcessing(forDuplicateProcessing);
        makeAnchorOptions.setEffectiveTime(getEffectiveTime());

        makeAnchorOptions.setExternalSourceGUID(externalSourceGUID);
        makeAnchorOptions.setExternalSourceName(externalSourceName);

        return makeAnchorOptions;
    }
}
