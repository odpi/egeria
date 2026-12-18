/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.handlers;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.builders.OpenMetadataClassificationBuilder;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.OMFErrorCode;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.RelatedMetadataElementSummary;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AnchorsProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ClassificationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.EntityProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelationshipProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ReferenceableProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.*;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.MeasurementState;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.ReportedAnnotationOutcome;
import org.odpi.openmetadata.frameworks.openmetadata.search.*;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * AnnotationHandler provides methods to define all types of annotations and their relationships
 */
public class AnnotationHandler extends OpenMetadataHandlerBase
{
    /**
     * Create a new handler.
     *
     * @param localServerName        name of this server (view server)
     * @param auditLog               logging destination
     * @param localServiceName       local service name
     * @param openMetadataClient     access to open metadata
     */
    public AnnotationHandler(String             localServerName,
                             AuditLog           auditLog,
                             String             localServiceName,
                             OpenMetadataClient openMetadataClient)
    {
        super(localServerName,
              auditLog,
              localServiceName,
              openMetadataClient,
              OpenMetadataType.ANNOTATION.typeName);
    }


    /**
     * Create a new handler.
     *
     * @param template        properties to copy
     * @param specificTypeName   subtype to control handler
     */
    public AnnotationHandler(AnnotationHandler template,
                             String            specificTypeName)
    {
        super(template, specificTypeName);
    }


    /**
     * Create a new annotation.
     *
     * @param userId                       userId of the user making the request.
     * @param newElementOptions details of the element to create
     * @param initialClassifications map of classification names to classification properties to include in the entity creation request
     * @param properties                   properties for the new element.
     * @param parentRelationshipProperties properties to include in parent relationship
     * @return unique identifier of the newly created element
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String createAnnotation(String                                userId,
                                   NewElementOptions                     newElementOptions,
                                   Map<String, ClassificationProperties> initialClassifications,
                                   AnnotationProperties                  properties,
                                   RelationshipProperties                parentRelationshipProperties) throws InvalidParameterException,
                                                                                                              PropertyServerException,
                                                                                                              UserNotAuthorizedException
    {
        final String methodName = "createAnnotation";

        return super.createNewElement(userId,
                                      newElementOptions,
                                      initialClassifications,
                                      properties,
                                      parentRelationshipProperties,
                                      methodName);
    }


    /**
     * Create a new metadata element to represent an annotation using an existing element as a template.
     * The template defines additional classifications and relationships that should be added to the new annotation.
     *
     * @param userId                       calling user
     * @param templateOptions details of the element to create
     * @param templateGUID the unique identifier of the existing element to copy
     * @param replacementProperties properties of the new metadata element.  These override the template values
     * @param replacementClassifications map of classification names to classification properties to include in the entity creation request. These override the template values.
     * @param placeholderProperties property name-to-property value map to replace any placeholder values in the
     *                              template element - and their anchored elements, which are also copied as part of this operation.
     * @param parentRelationshipProperties properties to include in parent relationship
     *
     * @return unique identifier of the new metadata element
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public String createAnnotationFromTemplate(String                                userId,
                                               TemplateOptions                       templateOptions,
                                               String                                templateGUID,
                                               EntityProperties                      replacementProperties,
                                               Map<String, ClassificationProperties> replacementClassifications,
                                               Map<String, String>                   placeholderProperties,
                                               RelationshipProperties                parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                          UserNotAuthorizedException,
                                                                                                                          PropertyServerException
    {
        return super.createElementFromTemplate(userId,
                                               templateOptions,
                                               templateGUID,
                                               replacementProperties,
                                               replacementClassifications,
                                               placeholderProperties,
                                               parentRelationshipProperties);
    }


    /**
     * The outcome of adding an annotation to a survey report: the annotation's unique identifier and whether
     * it was created by the call or was an existing annotation that has been reused.
     *
     * @param annotationGUID unique identifier of the annotation
     * @param created was the annotation created by this call
     */
    public record AnnotationResult(String  annotationGUID,
                                   boolean created) { }


    /**
     * Create an annotation, applying the same rules as a survey running in the Open Survey Framework when the
     * annotation is being added to a survey report.  This lets a survey engine running outside the platform -
     * calling through the Data Discovery API - build up the same picture of a resource as the platform's own
     * survey services, so the two complement each other rather than duplicating annotations.
     * <br>
     * The annotation is being added to a survey report when the parent is set and the parent relationship is
     * ReportedAnnotation.  The parent is then the survey report and the request is passed to
     * {@link #addAnnotationToReport(String, String, String, String, AnnotationProperties, MetadataSourceOptions, List, GetOptions)},
     * so a matching annotation that already describes the element is updated and reused rather than a
     * duplicate created:
     * <ul>
     *     <li>The annotation is anchored to the survey report's anchor - the element the report describes - rather
     *     than to the report, because one annotation can be reported by many reports.  A report that is its own
     *     anchor is followed through ReportSubject to the element it describes.  The anchor in the options is
     *     only used when the report describes no element.</li>
     *     <li>The described element defaults to that anchor, as it does for a survey.</li>
     *     <li>Initial classifications and parent relationship properties are used when the annotation is created.
     *     A reused annotation keeps its classifications, and the parent relationship properties are placed on the
     *     ReportedAnnotation relationship that links it to the new report.</li>
     *     <li>A reused annotation is updated with the supplied properties.  If mergeUpdate is true, they are merged
     *     into its existing properties; otherwise they replace them.  Either way, it keeps its qualifiedName.</li>
     * </ul>
     * Any other annotation is created as requested, and linked to the described element if one is supplied.
     *
     * @param userId calling user
     * @param newElementOptions details of the element to create
     * @param initialClassifications map of classification names to classification properties to include in the entity creation request
     * @param properties properties for the new annotation
     * @param parentRelationshipProperties properties to include in parent relationship
     * @param describedElementGUID unique identifier of the element the annotation describes (null for the
     *                             survey report's anchor, or for no AssociatedAnnotation outside a survey report)
     * @param mergeUpdate when a matching annotation is reused, should the supplied properties be merged into its
     *                    existing properties (true) or replace them (false)
     * @return unique identifier of the annotation - new or reused - and whether it was created
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    there is a problem with the metadata store
     */
    public AnnotationResult createOrReuseAnnotation(String                                userId,
                                                    NewElementOptions                     newElementOptions,
                                                    Map<String, ClassificationProperties> initialClassifications,
                                                    AnnotationProperties                  properties,
                                                    RelationshipProperties                parentRelationshipProperties,
                                                    String                                describedElementGUID,
                                                    boolean                               mergeUpdate) throws InvalidParameterException,
                                                                                                              UserNotAuthorizedException,
                                                                                                              PropertyServerException
    {
        final String methodName = "createOrReuseAnnotation";
        final String propertiesParameterName = "properties";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateObject(properties, propertiesParameterName, methodName);

        if ((newElementOptions != null) &&
            (newElementOptions.getParentGUID() != null) &&
            (OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName.equals(newElementOptions.getParentRelationshipTypeName())))
        {
            String surveyReportGUID = newElementOptions.getParentGUID();
            String anchorGUID       = this.getSurveyReportAnchorGUID(userId, surveyReportGUID, newElementOptions);

            if (anchorGUID == null)
            {
                anchorGUID = newElementOptions.getAnchorGUID();
            }

            if (anchorGUID == null)
            {
                anchorGUID = surveyReportGUID;
            }

            String elementGUID = describedElementGUID;

            if (elementGUID == null)
            {
                elementGUID = anchorGUID;
            }

            return this.addAnnotationToReport(userId,
                                              anchorGUID,
                                              surveyReportGUID,
                                              elementGUID,
                                              properties,
                                              newElementOptions,
                                              this.getAllAnnotationsForElement(userId, elementGUID, new QueryOptions(newElementOptions)),
                                              null,
                                              initialClassifications,
                                              parentRelationshipProperties,
                                              mergeUpdate);
        }

        String annotationGUID = this.createAnnotation(userId, newElementOptions, initialClassifications, properties, parentRelationshipProperties);

        if ((annotationGUID != null) && (describedElementGUID != null))
        {
            this.linkAnnotationToDescribedElement(userId,
                                                  describedElementGUID,
                                                  annotationGUID,
                                                  new MakeAnchorOptions(newElementOptions),
                                                  null);
        }

        return new AnnotationResult(annotationGUID, true);
    }


    /**
     * Return the element a survey report describes, which is the anchor for the report's annotations.  This
     * is the report's own anchor.  A report that is its own anchor (or has none) - one created through the
     * API rather than by a survey - is followed through ReportSubject to the element it describes.
     *
     * @param userId calling user
     * @param surveyReportGUID unique identifier of the survey report
     * @param metadataSourceOptions effective time and lineage options for the requests
     * @return unique identifier of the described element, or null if the report describes no element
     * @throws InvalidParameterException  the survey report is not known, or is not a survey report
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    there is a problem with the metadata store
     */
    private String getSurveyReportAnchorGUID(String                userId,
                                             String                surveyReportGUID,
                                             MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        final String methodName = "getSurveyReportAnchorGUID";
        final String guidParameterName = "parentGUID";

        GetOptions getOptions = new GetOptions(metadataSourceOptions);

        OpenMetadataElement surveyReport = openMetadataClient.getMetadataElementByGUID(userId, surveyReportGUID, getOptions);

        if ((surveyReport == null) || (! propertyHelper.isTypeOf(surveyReport, OpenMetadataType.SURVEY_REPORT.typeName)))
        {
            throw new InvalidParameterException(OMFErrorCode.WRONG_TYPE_FOR_ELEMENT.getMessageDefinition(surveyReportGUID,
                                                                                                         ((surveyReport == null) || (surveyReport.getType() == null)) ? "<unknown>" : surveyReport.getType().getTypeName(),
                                                                                                         OpenMetadataType.SURVEY_REPORT.typeName),
                                                this.getClass().getName(),
                                                methodName,
                                                guidParameterName);
        }

        String anchorGUID = propertyHelper.getStringPropertyFromClassification(surveyReport,
                                                                               OpenMetadataType.ANCHORS_CLASSIFICATION.typeName,
                                                                               OpenMetadataProperty.ANCHOR_GUID.name,
                                                                               methodName);

        if ((anchorGUID != null) && (! surveyReportGUID.equals(anchorGUID)))
        {
            return anchorGUID;
        }

        QueryOptions queryOptions = new QueryOptions(getOptions);

        queryOptions.setStartFrom(0);
        queryOptions.setPageSize(0);

        RelatedMetadataElementList reportSubjects = openMetadataClient.getRelatedMetadataElements(userId,
                                                                                                  surveyReportGUID,
                                                                                                  2,
                                                                                                  OpenMetadataType.REPORT_SUBJECT_RELATIONSHIP.typeName,
                                                                                                  queryOptions);

        if ((reportSubjects != null) && (reportSubjects.getElementList() != null))
        {
            for (RelatedMetadataElement reportSubject : reportSubjects.getElementList())
            {
                if ((reportSubject != null) && (reportSubject.getElement() != null))
                {
                    return reportSubject.getElement().getElementGUID();
                }
            }
        }

        return null;
    }


    /**
     * Return every annotation that describes an element (AssociatedAnnotation), retrieving all the pages.
     * These are the candidates for reuse when an annotation is added to a survey report: matching against
     * only the first page would create a duplicate of any annotation beyond it.  The paging values in the
     * supplied options are ignored.
     *
     * @param userId calling user
     * @param elementGUID unique identifier of the described element
     * @param queryOptions effective time, lineage and other options for the query
     * @return modifiable list of annotations (empty if there are none)
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    there is a problem with the metadata store
     */
    public List<OpenMetadataRootElement> getAllAnnotationsForElement(String       userId,
                                                                     String       elementGUID,
                                                                     QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                       UserNotAuthorizedException,
                                                                                                       PropertyServerException
    {
        List<OpenMetadataRootElement> annotations = new ArrayList<>();

        int pageSize  = openMetadataClient.getMaxPagingSize();
        int startFrom = 0;

        List<OpenMetadataRootElement> page = this.getAnnotationsForElement(userId, elementGUID, this.getPageQueryOptions(queryOptions, startFrom, pageSize));

        while (page != null)
        {
            annotations.addAll(page);

            if ((pageSize <= 0) || (page.size() < pageSize))
            {
                break;
            }

            startFrom = startFrom + pageSize;
            page      = this.getAnnotationsForElement(userId, elementGUID, this.getPageQueryOptions(queryOptions, startFrom, pageSize));
        }

        return annotations;
    }


    /**
     * Return a copy of the supplied query options for one page of results.
     *
     * @param queryOptions options to copy (may be null)
     * @param startFrom index of the first result
     * @param pageSize maximum number of results
     * @return query options
     */
    private QueryOptions getPageQueryOptions(QueryOptions queryOptions,
                                             int          startFrom,
                                             int          pageSize)
    {
        QueryOptions pageQueryOptions = new QueryOptions(queryOptions);

        pageQueryOptions.setStartFrom(startFrom);
        pageQueryOptions.setPageSize(pageSize);

        return pageQueryOptions;
    }


    /**
     * Add an annotation to a survey report, reusing a matching annotation from an earlier survey if there is
     * one, so that repeated surveys of a resource that has not changed add no new annotations.
     * <br>
     * Annotations are anchored to the element the survey report describes - the report's own anchor - rather
     * than to a report, because one annotation can be reported by many survey reports.  Each report links the
     * annotations it reported through ReportedAnnotation, and each annotation is linked to the element it
     * describes through AssociatedAnnotation.
     * <br>
     * The candidates for reuse are the annotations linked to the described element through
     * AssociatedAnnotation.  One matches when it has the same open metadata type, annotationType and
     * annotationSubject - see {@link #annotationMatches(AnnotationProperties, OpenMetadataRootElement, boolean)}.
     * The supplied properties are merged into the matching annotation (its qualifiedName is kept, so it still
     * records the survey that first made the finding), and it is linked to the survey report.
     * <br>
     * Of several matches the oldest is kept.  The others are duplicates, typically left over from before
     * annotations were reused, when each was created for, and anchored to, a single survey report.  Their
     * reports are linked to the oldest annotation instead and they are deleted - along with any relationships of
     * their own - so this migration happens once for each annotation.
     * <br>
     * When nothing matches and the new annotation has an annotationSubject, an annotation of the same type and
     * annotationType that has no annotationSubject is adopted instead (the oldest, if there are several).
     * These were created before annotations recorded their subject; adopting one gives it the subject.
     * <br>
     * An annotation added to a survey report records when it was measured: a measurementTime that is not supplied
     * is set to now, and a measurementState that is not supplied is set to measured.  These defaults are set in
     * the supplied properties.
     *
     * @param userId calling user
     * @param anchorGUID unique identifier of the element the survey report describes - the annotation's anchor
     * @param surveyReportGUID unique identifier of the survey report
     * @param describedElementGUID unique identifier of the element the annotation describes (null for the anchor)
     * @param annotationProperties properties of the annotation
     * @param metadataSourceOptions external source, effective time and lineage options for the requests
     * @param queryOptions options for retrieving the existing annotations - every page is retrieved, so the
     *                     paging values are ignored
     * @return unique identifier of the annotation - new or reused - and whether it was created
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    there is a problem with the metadata store
     */
    public AnnotationResult addAnnotationToReport(String                userId,
                                                  String                anchorGUID,
                                                  String                surveyReportGUID,
                                                  String                describedElementGUID,
                                                  AnnotationProperties  annotationProperties,
                                                  MetadataSourceOptions metadataSourceOptions,
                                                  QueryOptions          queryOptions) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        String elementGUID = describedElementGUID;

        if (elementGUID == null)
        {
            elementGUID = anchorGUID;
        }

        return this.addAnnotationToReport(userId,
                                          anchorGUID,
                                          surveyReportGUID,
                                          elementGUID,
                                          annotationProperties,
                                          metadataSourceOptions,
                                          this.getAllAnnotationsForElement(userId, elementGUID, queryOptions),
                                          null);
    }


    /**
     * Add an annotation to a survey report, reusing a matching annotation from the supplied candidates.  This
     * is the same as {@link #addAnnotationToReport(String, String, String, String, AnnotationProperties, MetadataSourceOptions, QueryOptions)}
     * except that the caller supplies the annotations that already describe the element, rather than them being
     * retrieved on every call.  A caller adding many annotations to the same element - a survey describing
     * every database, table and column of a server against the server's asset - retrieves the candidates once
     * and passes the same list each time.  Retrieving them on every call makes the cost of a survey grow with
     * the square of its number of annotations.
     * <br>
     * When getOptions is supplied, the list is kept up to date for the next call: a new annotation is added to
     * it, a reused one is replaced by its updated version, and any duplicates that are deleted are removed from
     * it.  So an annotation created earlier in the same survey is reused, just as it would be if the
     * candidates were retrieved each time.
     *
     * @param userId calling user
     * @param anchorGUID unique identifier of the element the survey report describes - the annotation's anchor
     * @param surveyReportGUID unique identifier of the survey report
     * @param describedElementGUID unique identifier of the element the annotation describes (not null)
     * @param annotationProperties properties of the annotation
     * @param metadataSourceOptions external source, effective time and lineage options for the requests
     * @param existingAnnotations annotations already linked to the described element through AssociatedAnnotation
     * @param getOptions options for retrieving the annotation once it is added, to keep existingAnnotations up to
     *                   date; null leaves the list unchanged
     * @return unique identifier of the annotation - new or reused - and whether it was created
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    there is a problem with the metadata store
     */
    public AnnotationResult addAnnotationToReport(String                        userId,
                                                  String                        anchorGUID,
                                                  String                        surveyReportGUID,
                                                  String                        describedElementGUID,
                                                  AnnotationProperties          annotationProperties,
                                                  MetadataSourceOptions         metadataSourceOptions,
                                                  List<OpenMetadataRootElement> existingAnnotations,
                                                  GetOptions                    getOptions) throws InvalidParameterException,
                                                                                                   UserNotAuthorizedException,
                                                                                                   PropertyServerException
    {
        return this.addAnnotationToReport(userId,
                                          anchorGUID,
                                          surveyReportGUID,
                                          describedElementGUID,
                                          annotationProperties,
                                          metadataSourceOptions,
                                          existingAnnotations,
                                          getOptions,
                                          null,
                                          null,
                                          true);
    }


    /**
     * Add an annotation to a survey report, reusing a matching annotation from the supplied candidates, with
     * the classifications to give a new annotation and the properties for its ReportedAnnotation relationship.
     *
     * @param userId calling user
     * @param anchorGUID unique identifier of the element the survey report describes - the annotation's anchor
     * @param surveyReportGUID unique identifier of the survey report
     * @param describedElementGUID unique identifier of the element the annotation describes (not null)
     * @param annotationProperties properties of the annotation
     * @param metadataSourceOptions external source, effective time and lineage options for the requests
     * @param existingAnnotations annotations already linked to the described element through AssociatedAnnotation
     * @param getOptions options for retrieving the annotation once it is added, to keep existingAnnotations up to
     *                   date; null leaves the list unchanged
     * @param initialClassifications classifications for a new annotation (null for none)
     * @param reportedAnnotationProperties properties for the ReportedAnnotation relationship to this survey
     *                                     report (null for none)
     * @param mergeUpdate should the properties of a reused annotation be merged with the supplied properties
     *                    (true) or replaced by them (false)
     * @return unique identifier of the annotation - new or reused - and whether it was created
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    there is a problem with the metadata store
     */
    private AnnotationResult addAnnotationToReport(String                                userId,
                                                   String                                anchorGUID,
                                                   String                                surveyReportGUID,
                                                   String                                describedElementGUID,
                                                   AnnotationProperties                  annotationProperties,
                                                   MetadataSourceOptions                 metadataSourceOptions,
                                                   List<OpenMetadataRootElement>         existingAnnotations,
                                                   GetOptions                            getOptions,
                                                   Map<String, ClassificationProperties> initialClassifications,
                                                   RelationshipProperties                reportedAnnotationProperties,
                                                   boolean                               mergeUpdate) throws InvalidParameterException,
                                                                                                             UserNotAuthorizedException,
                                                                                                             PropertyServerException
    {
        final String elementGUID = describedElementGUID;

        this.setMeasurementDefaults(annotationProperties);

        /*
         * Find the existing annotations that record the same finding, and the oldest of them.
         */
        List<OpenMetadataRootElement> matchingAnnotations = this.getMatchingAnnotations(annotationProperties, existingAnnotations, false);

        if ((matchingAnnotations.isEmpty()) && (annotationProperties != null) && (annotationProperties.getAnnotationSubject() != null))
        {
            /*
             * An annotation created before annotations recorded their subject is adopted - but only one of them,
             * since the others may record the findings for other subjects.
             */
            OpenMetadataRootElement adoptedAnnotation = this.getOldestAnnotation(this.getMatchingAnnotations(annotationProperties, existingAnnotations, true));

            if (adoptedAnnotation != null)
            {
                matchingAnnotations.add(adoptedAnnotation);
            }
        }

        OpenMetadataRootElement oldestAnnotation = this.getOldestAnnotation(matchingAnnotations);

        if (oldestAnnotation == null)
        {
            NewElementOptions newElementOptions = new NewElementOptions(metadataSourceOptions);

            newElementOptions.setAnchorGUID(anchorGUID);
            newElementOptions.setIsOwnAnchor(false);

            newElementOptions.setParentGUID(surveyReportGUID);
            newElementOptions.setParentAtEnd1(true);
            newElementOptions.setParentRelationshipTypeName(OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName);

            String annotationGUID = this.createAnnotation(userId,
                                                          newElementOptions,
                                                          initialClassifications,
                                                          annotationProperties,
                                                          this.getReportedAnnotationProperties(reportedAnnotationProperties, ReportedAnnotationOutcome.NEW));

            if (annotationGUID != null)
            {
                this.linkAnnotationToDescribedElement(userId, elementGUID, annotationGUID, new MakeAnchorOptions(metadataSourceOptions), null);
                this.linkResourceProfileLogs(userId, annotationGUID, annotationProperties, metadataSourceOptions);

                this.refreshCandidate(userId, existingAnnotations, annotationGUID, getOptions);
            }

            return new AnnotationResult(annotationGUID, true);
        }

        String oldestAnnotationGUID = oldestAnnotation.getElementHeader().getGUID();

        /*
         * The link to this report records whether the survey found the same thing as before.  This is worked
         * out before the oldest annotation is updated with the new properties.
         */
        ReportedAnnotationOutcome outcome = this.annotationChanged(annotationProperties, oldestAnnotation, mergeUpdate) ?
                                                    ReportedAnnotationOutcome.CHANGED : ReportedAnnotationOutcome.UNCHANGED;

        this.updateMatchingAnnotation(userId, oldestAnnotation, annotationProperties, mergeUpdate, metadataSourceOptions);

        /*
         * The oldest annotation is anchored to the report's subject and linked to this report.  An annotation
         * from before annotations were reused is anchored to the report that created it.
         */
        this.anchorAnnotation(userId, oldestAnnotation, anchorGUID, metadataSourceOptions);

        Set<String> oldestAnnotationReportGUIDs = this.getSurveyReportGUIDs(oldestAnnotation);

        if (! oldestAnnotationReportGUIDs.contains(surveyReportGUID))
        {
            this.attachAnnotationToReport(userId, surveyReportGUID, oldestAnnotationGUID, new MakeAnchorOptions(metadataSourceOptions),
                                          this.getReportedAnnotationProperties(reportedAnnotationProperties, outcome));
            oldestAnnotationReportGUIDs.add(surveyReportGUID);
        }

        /*
         * Every other match is a duplicate.  Its reports are linked to the oldest annotation, and it is deleted.
         */
        for (OpenMetadataRootElement duplicateAnnotation : matchingAnnotations)
        {
            String duplicateAnnotationGUID = duplicateAnnotation.getElementHeader().getGUID();

            if (! oldestAnnotationGUID.equals(duplicateAnnotationGUID))
            {
                for (String duplicateReportGUID : this.getSurveyReportGUIDs(duplicateAnnotation))
                {
                    if (! oldestAnnotationReportGUIDs.contains(duplicateReportGUID))
                    {
                        this.attachAnnotationToReport(userId, duplicateReportGUID, oldestAnnotationGUID, new MakeAnchorOptions(metadataSourceOptions), null);
                        oldestAnnotationReportGUIDs.add(duplicateReportGUID);
                    }
                }

                try
                {
                    this.deleteAnnotation(userId, duplicateAnnotationGUID, new DeleteOptions(metadataSourceOptions));
                }
                catch (InvalidParameterException notFound)
                {
                    /*
                     * Surveys of the same asset can run at the same time (Liskov starts every survey request type
                     * for an asset together).  Each may create the same annotation, and whichever finds the pair
                     * first deletes the newer one.  The other survey's list of candidates still holds it, so the
                     * duplicate may already be gone - which is the outcome wanted.
                     */
                    if (notFound.getReportedHTTPCode() != 404)
                    {
                        throw notFound;
                    }
                }
            }
        }

        this.linkResourceProfileLogs(userId, oldestAnnotationGUID, annotationProperties, metadataSourceOptions);

        /*
         * The matches have all changed: the oldest has a new report (and perhaps a new anchor), and the others
         * have gone.  The matches came from existingAnnotations, so it is not null here.
         */
        if (getOptions != null)
        {
            existingAnnotations.removeAll(matchingAnnotations);
            this.refreshCandidate(userId, existingAnnotations, oldestAnnotationGUID, getOptions);
        }

        return new AnnotationResult(oldestAnnotationGUID, false);
    }


    /**
     * The properties that do not say what a survey found: those that identify the survey that first made the
     * finding (the qualified name, display name and description), when the finding was last made, the effective
     * dates and extended properties (an annotation read back from the repository carries them differently from
     * one that has just been built) and a resource profile log annotation's log files (each survey writes a new
     * one).
     */
    private static final Set<String> PROPERTIES_NOT_COMPARED = Set.of("class",
                                                                      "typeName",
                                                                      OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                      OpenMetadataProperty.DISPLAY_NAME.name,
                                                                      OpenMetadataProperty.DESCRIPTION.name,
                                                                      OpenMetadataProperty.MEASUREMENT_TIME.name,
                                                                      "effectiveFrom",
                                                                      "effectiveTo",
                                                                      "extendedProperties",
                                                                      "resourceProfileLogGUIDs");

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();


    /**
     * Return the properties for the ReportedAnnotation relationship between a survey report and an annotation.
     * Its label records what the survey found, whatever label the caller supplied; the caller's other properties
     * are kept.
     *
     * @param suppliedProperties properties supplied by the caller (may be null, and is not changed)
     * @param outcome what the survey found
     * @return properties for the relationship
     */
    private ReportedAnnotationProperties getReportedAnnotationProperties(RelationshipProperties    suppliedProperties,
                                                                         ReportedAnnotationOutcome outcome)
    {
        ReportedAnnotationProperties properties;

        if (suppliedProperties instanceof ReportedAnnotationProperties reportedAnnotationProperties)
        {
            properties = new ReportedAnnotationProperties(reportedAnnotationProperties);
        }
        else
        {
            properties = new ReportedAnnotationProperties();

            if (suppliedProperties != null)
            {
                properties.setEffectiveFrom(suppliedProperties.getEffectiveFrom());
                properties.setEffectiveTo(suppliedProperties.getEffectiveTo());
            }
        }

        properties.setLabel(outcome.getName());

        return properties;
    }


    /**
     * Will updating an existing annotation with the properties of a new one change what it says was found?
     * The properties that only say which survey made the finding, and when, are not compared.  With a merge
     * update, a property that is not supplied keeps its value, so only the supplied properties are compared.
     *
     * @param annotationProperties properties of the new annotation
     * @param existingAnnotation the existing annotation
     * @param mergeUpdate are the supplied properties merged into the existing ones (true) or do they replace
     *                    them (false)
     * @return true if the finding is different, or it is not possible to tell
     */
    private boolean annotationChanged(AnnotationProperties    annotationProperties,
                                      OpenMetadataRootElement existingAnnotation,
                                      boolean                 mergeUpdate)
    {
        if (annotationProperties == null)
        {
            return false;
        }

        if (! (existingAnnotation.getProperties() instanceof AnnotationProperties existingProperties) ||
                    (existingProperties.getClass() != annotationProperties.getClass()))
        {
            return true;
        }

        try
        {
            Map<?, ?> newValues      = OBJECT_MAPPER.convertValue(annotationProperties, Map.class);
            Map<?, ?> existingValues = OBJECT_MAPPER.convertValue(existingProperties, Map.class);

            Set<Object> propertyNames = new HashSet<>(newValues.keySet());

            if (! mergeUpdate)
            {
                propertyNames.addAll(existingValues.keySet());
            }

            for (Object propertyName : propertyNames)
            {
                if (PROPERTIES_NOT_COMPARED.contains(propertyName))
                {
                    continue;
                }

                Object newValue = newValues.get(propertyName);

                if ((mergeUpdate) && (newValue == null))
                {
                    continue;
                }

                if (! Objects.equals(newValue, existingValues.get(propertyName)))
                {
                    return true;
                }
            }

            return false;
        }
        catch (IllegalArgumentException notComparable)
        {
            return true;
        }
    }


    /**
     * Add the current version of an annotation to a caller's list of reuse candidates.
     *
     * @param userId calling user
     * @param existingAnnotations the caller's candidates (may be null)
     * @param annotationGUID unique identifier of the annotation
     * @param getOptions options for retrieving the annotation; null means the caller is not keeping a list
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    there is a problem with the metadata store
     */
    private void refreshCandidate(String                        userId,
                                  List<OpenMetadataRootElement> existingAnnotations,
                                  String                        annotationGUID,
                                  GetOptions                    getOptions) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        if ((getOptions != null) && (existingAnnotations != null) && (annotationGUID != null))
        {
            OpenMetadataRootElement annotation = this.getAnnotationByGUID(userId, annotationGUID, getOptions);

            if (annotation != null)
            {
                existingAnnotations.add(annotation);
            }
        }
    }


    /**
     * Link a resource profile log annotation to the log files that hold its detail (ResourceProfileData).
     * A survey writes a new log file each time it runs and names it in resourceProfileLogGUIDs.  That property
     * is carried by these relationships rather than stored with the annotation, so without them the log files
     * are only reachable from the survey report.  When an annotation is reused, the new survey's log file is
     * linked alongside the earlier ones, so the annotation keeps a log from each survey that reported it.
     *
     * @param userId calling user
     * @param annotationGUID unique identifier of the annotation
     * @param annotationProperties properties supplied by the survey
     * @param metadataSourceOptions external source, effective time and lineage options for the requests
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    there is a problem with the metadata store
     */
    private void linkResourceProfileLogs(String                userId,
                                         String                annotationGUID,
                                         AnnotationProperties  annotationProperties,
                                         MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        if ((annotationGUID != null) &&
                (annotationProperties instanceof ResourceProfileLogAnnotationProperties resourceProfileLogAnnotationProperties) &&
                (resourceProfileLogAnnotationProperties.getResourceProfileLogGUIDs() != null))
        {
            for (String resourceProfileLogGUID : resourceProfileLogAnnotationProperties.getResourceProfileLogGUIDs())
            {
                if (resourceProfileLogGUID != null)
                {
                    this.linkResourceProfileData(userId,
                                                 annotationGUID,
                                                 resourceProfileLogGUID,
                                                 new MakeAnchorOptions(metadataSourceOptions),
                                                 null);
                }
            }
        }
    }


    /**
     * Set the measurement properties that record when an annotation was measured, if they are not supplied:
     * the measurementTime defaults to now and the measurementState to measured.
     *
     * @param annotationProperties properties of the new annotation (updated)
     */
    private void setMeasurementDefaults(AnnotationProperties annotationProperties)
    {
        if (annotationProperties != null)
        {
            if (annotationProperties.getMeasurementTime() == null)
            {
                annotationProperties.setMeasurementTime(new Date());
            }

            if (annotationProperties.getMeasurementState() == null)
            {
                annotationProperties.setMeasurementState(MeasurementState.MEASURED.getName());
            }
        }
    }


    /**
     * Return the existing annotations that record the same finding as a new one.
     *
     * @param annotationProperties properties of the new annotation
     * @param existingAnnotations annotations already linked to the described element (may be null)
     * @param adopt true to return the annotations with no annotationSubject that could be adopted, rather than
     *              those that match exactly
     * @return list of matching annotations (empty if none)
     */
    private List<OpenMetadataRootElement> getMatchingAnnotations(AnnotationProperties          annotationProperties,
                                                                 List<OpenMetadataRootElement> existingAnnotations,
                                                                 boolean                       adopt)
    {
        List<OpenMetadataRootElement> matchingAnnotations = new ArrayList<>();

        if (existingAnnotations != null)
        {
            for (OpenMetadataRootElement existingAnnotation : existingAnnotations)
            {
                if ((existingAnnotation != null) && (this.annotationMatches(annotationProperties, existingAnnotation, adopt)))
                {
                    matchingAnnotations.add(existingAnnotation);
                }
            }
        }

        return matchingAnnotations;
    }


    /**
     * Return the oldest of a list of annotations.
     *
     * @param annotations list of annotations
     * @return oldest annotation, or null if the list is empty
     */
    private OpenMetadataRootElement getOldestAnnotation(List<OpenMetadataRootElement> annotations)
    {
        OpenMetadataRootElement oldestAnnotation = null;

        for (OpenMetadataRootElement annotation : annotations)
        {
            if ((oldestAnnotation == null) || (this.getCreateTime(annotation).before(this.getCreateTime(oldestAnnotation))))
            {
                oldestAnnotation = annotation;
            }
        }

        return oldestAnnotation;
    }


    /**
     * Determine whether an existing annotation records the same finding as a new one.  It must have the same open
     * metadata type, the same annotationType and the same annotationSubject.  (Both lists of candidates are
     * annotations of the same described element.)  The other properties are not compared: they record the
     * result of the measurement, which is merged into the existing annotation.
     * <br>
     * When adopting, the existing annotation must instead have no annotationSubject.  It was created before
     * annotations recorded their subject.
     *
     * @param annotationProperties properties of the new annotation
     * @param existingAnnotation existing annotation
     * @param adopt true to look for an annotation with no annotationSubject
     * @return true if they match
     */
    private boolean annotationMatches(AnnotationProperties    annotationProperties,
                                      OpenMetadataRootElement existingAnnotation,
                                      boolean                 adopt)
    {
        if ((annotationProperties != null) &&
            (existingAnnotation.getElementHeader() != null) &&
            (existingAnnotation.getElementHeader().getType() != null) &&
            (existingAnnotation.getProperties() instanceof AnnotationProperties existingProperties) &&
            (Objects.equals(annotationProperties.getTypeName(), existingAnnotation.getElementHeader().getType().getTypeName())) &&
            (Objects.equals(annotationProperties.getAnnotationType(), existingProperties.getAnnotationType())))
        {
            if (adopt)
            {
                return existingProperties.getAnnotationSubject() == null;
            }

            return Objects.equals(annotationProperties.getAnnotationSubject(), existingProperties.getAnnotationSubject());
        }

        return false;
    }


    /**
     * Update the existing annotation that records the same finding with the properties of a new annotation.  With
     * a merge update, only the supplied properties change; otherwise the supplied properties replace the existing
     * ones.  Either way, the qualifiedName is kept, so the annotation still records the survey that first made
     * the finding.
     *
     * @param userId calling user
     * @param existingAnnotation the existing annotation
     * @param annotationProperties properties of the new annotation
     * @param mergeUpdate should the supplied properties be merged into the existing ones (true) or replace them
     *                    (false)
     * @param metadataSourceOptions external source, effective time and lineage options for the requests
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    there is a problem with the metadata store
     */
    private void updateMatchingAnnotation(String                  userId,
                                          OpenMetadataRootElement existingAnnotation,
                                          AnnotationProperties    annotationProperties,
                                          boolean                 mergeUpdate,
                                          MetadataSourceOptions   metadataSourceOptions) throws InvalidParameterException,
                                                                                                UserNotAuthorizedException,
                                                                                                PropertyServerException
    {
        if (annotationProperties != null)
        {
            UpdateOptions updateOptions = new UpdateOptions(metadataSourceOptions);

            updateOptions.setMergeUpdate(mergeUpdate);

            String qualifiedName = annotationProperties.getQualifiedName();

            try
            {
                /*
                 * A merge update leaves out the qualifiedName so the existing one is unchanged.  A replacement
                 * would clear it, so the existing qualifiedName is supplied instead.
                 */
                String existingQualifiedName = null;

                if ((! mergeUpdate) && (existingAnnotation.getProperties() instanceof ReferenceableProperties existingProperties))
                {
                    existingQualifiedName = existingProperties.getQualifiedName();
                }

                annotationProperties.setQualifiedName(existingQualifiedName);

                this.updateAnnotation(userId, existingAnnotation.getElementHeader().getGUID(), updateOptions, annotationProperties);
            }
            finally
            {
                annotationProperties.setQualifiedName(qualifiedName);
            }
        }
    }


    /**
     * Return the time an annotation was created, so the oldest of several can be chosen.
     *
     * @param annotation annotation
     * @return creation time (the epoch if it is not known, so an annotation with no time is treated as the oldest)
     */
    private Date getCreateTime(OpenMetadataRootElement annotation)
    {
        if ((annotation.getElementHeader().getVersions() != null) && (annotation.getElementHeader().getVersions().getCreateTime() != null))
        {
            return annotation.getElementHeader().getVersions().getCreateTime();
        }

        return new Date(0L);
    }


    /**
     * Return the unique identifiers of the survey reports that an annotation is linked to.
     *
     * @param annotation annotation
     * @return set of survey report GUIDs (may be empty)
     */
    private Set<String> getSurveyReportGUIDs(OpenMetadataRootElement annotation)
    {
        Set<String> surveyReportGUIDs = new HashSet<>();

        if (annotation.getFromSurveyReports() != null)
        {
            for (RelatedMetadataElementSummary surveyReport : annotation.getFromSurveyReports())
            {
                if ((surveyReport != null) && (surveyReport.getRelatedElement() != null) && (surveyReport.getRelatedElement().getElementHeader() != null))
                {
                    surveyReportGUIDs.add(surveyReport.getRelatedElement().getElementHeader().getGUID());
                }
            }
        }

        return surveyReportGUIDs;
    }


    /**
     * Make sure an existing annotation is anchored to the supplied anchor.  An annotation created before
     * annotations were reused is anchored to the survey report that created it.
     *
     * @param userId calling user
     * @param annotation annotation
     * @param anchorGUID unique identifier of the anchor
     * @param metadataSourceOptions external source, effective time and lineage options for the requests
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    there is a problem with the metadata store
     */
    private void anchorAnnotation(String                  userId,
                                  OpenMetadataRootElement annotation,
                                  String                  anchorGUID,
                                  MetadataSourceOptions   metadataSourceOptions) throws InvalidParameterException,
                                                                                         UserNotAuthorizedException,
                                                                                         PropertyServerException
    {
        if ((annotation.getElementHeader().getAnchor() != null) &&
            (annotation.getElementHeader().getAnchor().getClassificationProperties() instanceof AnchorsProperties currentAnchor) &&
            (anchorGUID.equals(currentAnchor.getAnchorGUID())))
        {
            return;
        }

        OpenMetadataElement anchor = openMetadataClient.getMetadataElementByGUID(userId, anchorGUID, new GetOptions(metadataSourceOptions));

        AnchorsProperties anchorsProperties = new AnchorsProperties();

        anchorsProperties.setAnchorGUID(anchorGUID);

        if ((anchor != null) && (anchor.getType() != null))
        {
            anchorsProperties.setAnchorTypeName(anchor.getType().getTypeName());
            anchorsProperties.setAnchorDomainName(this.getAnchorDomainName(anchor.getType()));
        }

        UpdateOptions updateOptions = new UpdateOptions(metadataSourceOptions);

        updateOptions.setMergeUpdate(true);

        openMetadataClient.reclassifyMetadataElementInStore(userId,
                                                            annotation.getElementHeader().getGUID(),
                                                            OpenMetadataType.ANCHORS_CLASSIFICATION.typeName,
                                                            updateOptions,
                                                            new OpenMetadataClassificationBuilder().getElementProperties(anchorsProperties));
    }


    /**
     * Return the domain of an anchor's type: the most general type below Referenceable and OpenMetadataRoot,
     * for example Asset for a DataSet.
     *
     * @param anchorType type of the anchor
     * @return domain name
     */
    private String getAnchorDomainName(ElementType anchorType)
    {
        String domainName = anchorType.getTypeName();

        if (anchorType.getSuperTypeNames() != null)
        {
            for (String superTypeName : anchorType.getSuperTypeNames())
            {
                if ((! OpenMetadataType.OPEN_METADATA_ROOT.typeName.equals(superTypeName)) &&
                    (! OpenMetadataType.REFERENCEABLE.typeName.equals(superTypeName)))
                {
                    domainName = superTypeName;
                }
            }
        }

        return domainName;
    }


    /**
     * Update the properties of an annotation.
     *
     * @param userId                 userId of the user making the request.
     * @param annotationGUID       unique identifier of the annotation (returned from create)
     * @param updateOptions provides a structure for the additional options when updating an element.
     * @param properties             properties for the element.
     * @return boolean - true if an update occurred
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public boolean updateAnnotation(String               userId,
                                    String               annotationGUID,
                                    UpdateOptions        updateOptions,
                                    AnnotationProperties properties) throws InvalidParameterException,
                                                                            PropertyServerException,
                                                                            UserNotAuthorizedException
    {
        final String methodName        = "updateAnnotation";
        final String guidParameterName = "annotationGUID";

        return super.updateElement(userId,
                                   annotationGUID,
                                   guidParameterName,
                                   updateOptions,
                                   properties,
                                   methodName);
    }


    /**
     * Create a relationship that links a new annotation to its survey report.  This relationship is typically
     * established during the createAnnotation as the parent relationship.  It is included for completeness.
     *
     * @param userId                 userId of the user making the request
     * @param surveyReportGUID       unique identifier of the report
     * @param newAnnotationGUID           unique identifier of the  annotation
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void attachAnnotationToReport(String                       userId,
                                         String                       surveyReportGUID,
                                         String                       newAnnotationGUID,
                                         MakeAnchorOptions            makeAnchorOptions,
                                         ReportedAnnotationProperties relationshipProperties) throws InvalidParameterException,
                                                                                                     PropertyServerException,
                                                                                                     UserNotAuthorizedException
    {
        final String methodName            = "attachAnnotationToReport";
        final String end1GUIDParameterName = "surveyReportGUID";
        final String end2GUIDParameterName = "newAnnotationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(surveyReportGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(newAnnotationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName,
                                                        surveyReportGUID,
                                                        newAnnotationGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach an annotation from its report (ReportedAnnotation relationship).
     *
     * @param userId                 userId of the user making the request.
     * @param surveyReportGUID       unique identifier of the report
     * @param annotationGUID           unique identifier of the annotation
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachAnnotationFromReport(String        userId,
                                           String        surveyReportGUID,
                                           String        annotationGUID,
                                           DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        final String methodName = "detachAnnotationFromReport";

        final String end1GUIDParameterName = "surveyReportGUID";
        final String end2GUIDParameterName = "annotationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(surveyReportGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(annotationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName,
                                                        surveyReportGUID,
                                                        annotationGUID,
                                                        deleteOptions);
    }


    /**
     * Attach an annotation to the element that it is describing (via AssociatedAnnotation relationship).
     *
     * @param userId                 userId of the user making the request
     * @param elementGUID          unique identifier of the described element
     * @param annotationGUID          unique identifier of the annotation
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkAnnotationToDescribedElement(String                         userId,
                                                 String                         elementGUID,
                                                 String                         annotationGUID,
                                                 MakeAnchorOptions              makeAnchorOptions,
                                                 AssociatedAnnotationProperties relationshipProperties) throws InvalidParameterException,
                                                                                                               PropertyServerException,
                                                                                                               UserNotAuthorizedException
    {
        final String methodName            = "linkAnnotationToDescribedElement";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "annotationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(annotationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.ASSOCIATED_ANNOTATION_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        annotationGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach an annotation from the element that it is describing (via AssociatedAnnotation relationship).
     *
     * @param userId                 userId of the user making the request.
     * @param elementGUID          unique identifier of the described element
     * @param annotationGUID          unique identifier of the annotation
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachAnnotationFromDescribedElement(String        userId,
                                                     String        elementGUID,
                                                     String        annotationGUID,
                                                     DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        final String methodName = "detachDataSetContent";
        final String end1GUIDParameterName = "elementGUID";
        final String end2GUIDParameterName = "annotationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(elementGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(annotationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.ASSOCIATED_ANNOTATION_RELATIONSHIP.typeName,
                                                        elementGUID,
                                                        annotationGUID,
                                                        deleteOptions);
    }


    /**
     * Attach an annotation to the equivalent annotation from the previous run of the survey.
     *
     * @param userId                 userId of the user making the request
     * @param previousAnnotationGUID          unique identifier of the annotation from the previous run of the survey
     * @param newAnnotationGUID            unique identifier of the annotation from this run of the survey
     * @param metadataSourceOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkAnnotationToItsPredecessor(String                        userId,
                                               String                        previousAnnotationGUID,
                                               String                        newAnnotationGUID,
                                               MakeAnchorOptions             metadataSourceOptions,
                                               AnnotationExtensionProperties relationshipProperties) throws InvalidParameterException,
                                                                                                            PropertyServerException,
                                                                                                            UserNotAuthorizedException
    {
        final String methodName            = "linkAnnotationToItsPredecessor";
        final String end1GUIDParameterName = "previousAnnotationGUID";
        final String end2GUIDParameterName = "newAnnotationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(previousAnnotationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(newAnnotationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.ANNOTATION_EXTENSION_RELATIONSHIP.typeName,
                                                        previousAnnotationGUID,
                                                        newAnnotationGUID,
                                                        metadataSourceOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, metadataSourceOptions));
    }


    /**
     * Detach an annotation from an annotation from the previous run of the survey.
     *
     * @param userId                 userId of the user making the request.
     * @param previousAnnotationGUID          unique identifier of the annotation from the previous run of the survey
     * @param newAnnotationGUID            unique identifier of the annotation from this run of the survey
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachAnnotationFromItsPredecessor(String        userId,
                                                   String        previousAnnotationGUID,
                                                   String        newAnnotationGUID,
                                                   DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                       PropertyServerException,
                                                                                       UserNotAuthorizedException
    {
        final String methodName = "detachAnnotationFromItsPredecessor";
        final String end1GUIDParameterName = "previousAnnotationGUID";
        final String end2GUIDParameterName = "newAnnotationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(previousAnnotationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(newAnnotationGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.ANNOTATION_EXTENSION_RELATIONSHIP.typeName,
                                                        previousAnnotationGUID,
                                                        newAnnotationGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a resource profile log annotation to an asset where the profile data is stored.
     *
     * @param userId                 userId of the user making the request
     * @param annotationGUID               unique identifier of the annotation
     * @param assetGUID         unique identifier of the associated asset
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkResourceProfileData(String                        userId,
                                        String                        annotationGUID,
                                        String                        assetGUID,
                                        MakeAnchorOptions             makeAnchorOptions,
                                        ResourceProfileDataProperties relationshipProperties) throws InvalidParameterException,
                                                                                                     PropertyServerException,
                                                                                                     UserNotAuthorizedException
    {
        final String methodName            = "linkResourceProfileData";
        final String end1GUIDParameterName = "annotationGUID";
        final String end2GUIDParameterName = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(annotationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(assetGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.RESOURCE_PROFILE_DATA_RELATIONSHIP.typeName,
                                                        annotationGUID,
                                                        assetGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a resource profile log annotation from an asset where the profile data is stored.
     *
     * @param userId                 userId of the user making the request.
     * @param annotationGUID               unique identifier of the annotation
     * @param assetGUID         unique identifier of the associated asset
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachResourceProfileData(String        userId,
                                          String        annotationGUID,
                                          String        assetGUID,
                                          DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                              PropertyServerException,
                                                                              UserNotAuthorizedException
    {
        final String methodName = "detachResourceProfileData";
        final String end1GUIDParameterName = "annotationGUID";
        final String end2GUIDParameterName = "assetGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(annotationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(assetGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.RESOURCE_PROFILE_DATA_RELATIONSHIP.typeName,
                                                        annotationGUID,
                                                        assetGUID,
                                                        deleteOptions);
    }


    /**
     * Attach an annotation to an element that has been matched with the subject of the survey.
     *
     * @param userId                 userId of the user making the request
     * @param annotationGUID               unique identifier of the annotation
     * @param elementGUID         unique identifier of the associated element such as data class, data grain, and glossary term
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkAnnotationMatch(String                   userId,
                                    String                   annotationGUID,
                                    String                   elementGUID,
                                    MakeAnchorOptions        makeAnchorOptions,
                                    AnnotationMatchProperties relationshipProperties) throws InvalidParameterException,
                                                                                            PropertyServerException,
                                                                                            UserNotAuthorizedException
    {
        final String methodName            = "linkAnnotationMatch";
        final String end1GUIDParameterName = "annotationGUID";
        final String end2GUIDParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(annotationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(elementGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.ANNOTATION_MATCH_RELATIONSHIP.typeName,
                                                        annotationGUID,
                                                        elementGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Remove an AnnotationMatch relationship.
     *
     * @param userId                 userId of the user making the request.
     * @param annotationGUID               unique identifier of the annotation
     * @param elementGUID         unique identifier of the associated element such as data class, data grain, and glossary term
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachAnnotationMatch(String        userId,
                                      String        annotationGUID,
                                      String        elementGUID,
                                      DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        final String methodName = "detachAnnotationMatch";
        final String end1GUIDParameterName = "annotationGUID";
        final String end2GUIDParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(annotationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(elementGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.ANNOTATION_MATCH_RELATIONSHIP.typeName,
                                                        annotationGUID,
                                                        elementGUID,
                                                        deleteOptions);
    }


    /**
     * Attach a request for action annotation to the element that needs attention.
     *
     * @param userId                 userId of the user making the request
     * @param annotationGUID               unique identifier of the annotation
     * @param elementGUID         unique identifier of the associated element
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkRequestForActionTarget(String                           userId,
                                           String                           annotationGUID,
                                           String                           elementGUID,
                                           MakeAnchorOptions                makeAnchorOptions,
                                           RequestForActionTargetProperties relationshipProperties) throws InvalidParameterException,
                                                                                                           PropertyServerException,
                                                                                                           UserNotAuthorizedException
    {
        final String methodName            = "linkRequestForActionTarget";
        final String end1GUIDParameterName = "annotationGUID";
        final String end2GUIDParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(annotationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(elementGUID, end2GUIDParameterName, methodName);

        openMetadataClient.createRelatedElementsInStore(userId,
                                                        OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName,
                                                        annotationGUID,
                                                        elementGUID,
                                                        makeAnchorOptions,
                                                        relationshipBuilder.getNewElementProperties(relationshipProperties, makeAnchorOptions));
    }


    /**
     * Detach a request for action annotation from its intended target element.
     *
     * @param userId                 userId of the user making the request.
     * @param annotationGUID               unique identifier of the annotation
     * @param elementGUID         unique identifier of the associated element
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachRequestForActionTarget(String        userId,
                                             String        annotationGUID,
                                             String        elementGUID,
                                             DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException
    {
        final String methodName = "detachRequestForActionTarget";
        final String end1GUIDParameterName = "annotationGUID";
        final String end2GUIDParameterName = "elementGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(annotationGUID, end1GUIDParameterName, methodName);
        propertyHelper.validateGUID(elementGUID, end2GUIDParameterName, methodName);

        openMetadataClient.detachRelatedElementsInStore(userId,
                                                        OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName,
                                                        annotationGUID,
                                                        elementGUID,
                                                        deleteOptions);
    }


    /**
     * Delete a annotation.
     *
     * @param userId                 userId of the user making the request.
     * @param annotationGUID       unique identifier of the element
     * @param deleteOptions options for a delete request
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void deleteAnnotation(String        userId,
                                 String        annotationGUID,
                                 DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        final String methodName        = "deleteAnnotation";
        final String guidParameterName = "annotationGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(annotationGUID, guidParameterName, methodName);

        openMetadataClient.deleteMetadataElementInStore(userId, annotationGUID, deleteOptions);
    }


    /**
     * Returns the list of annotations with a particular annotation type, or summary, or expression, or analysis step.
     *
     * @param userId                 userId of the user making the request
     * @param name                   name of the element to return - match is full text match in qualifiedName, resourceName or displayName
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getAnnotationsByName(String       userId,
                                                              String       name,
                                                              QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                PropertyServerException,
                                                                                                UserNotAuthorizedException
    {
        final String methodName = "getAnnotationsByName";

        List<String> propertyNames = Arrays.asList(OpenMetadataProperty.ANNOTATION_TYPE.name,
                                                   OpenMetadataProperty.SUMMARY.name,
                                                   OpenMetadataProperty.EXPRESSION.name,
                                                   OpenMetadataProperty.ANALYSIS_STEP.name);

        return super.getRootElementsByName(userId,
                                           name,
                                           propertyNames,
                                           queryOptions,
                                           methodName);
    }


    /**
     * Returns the list of annotations associated with a particular analysis step.
     *
     * @param userId                 userId of the user making the request
     * @param name                   deployedImplementationType name of the element to return - match is full text match
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getAnnotationsByAnalysisStep(String       userId,
                                                                      String       name,
                                                                      QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                        PropertyServerException,
                                                                                                        UserNotAuthorizedException
    {
        final String methodName = "getAnnotationsByAnalysisStep";

        List<String> propertyNames = Collections.singletonList(OpenMetadataProperty.ANALYSIS_STEP.name);

        return super.getRootElementsByName(userId,
                                           name,
                                           propertyNames,
                                           queryOptions,
                                           methodName);
    }


    /**
     * Returns the list of annotations with a particular annotation type property.
     *
     * @param userId                 userId of the user making the request
     * @param name                   deployedImplementationType name of the element to return - match is full text match
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getAnnotationsByAnnotationType(String       userId,
                                                                        String       name,
                                                                        QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                          PropertyServerException,
                                                                                                          UserNotAuthorizedException
    {
        final String methodName = "getAnnotationsByAnnotationType";

        List<String> propertyNames = Collections.singletonList(OpenMetadataProperty.ANNOTATION_TYPE.name);

        return super.getRootElementsByName(userId,
                                           name,
                                           propertyNames,
                                           queryOptions,
                                           methodName);
    }



    /**
     * Returns the annotations created under the supplied survey report.
     *
     * @param userId                 userId of the user making the request
     * @param surveyReportGUID              unique identifier of the starting element
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getNewAnnotations(String       userId,
                                                           String       surveyReportGUID,
                                                           QueryOptions queryOptions) throws InvalidParameterException,
                                                                                             PropertyServerException,
                                                                                             UserNotAuthorizedException
    {
        final String methodName = "getNewAnnotations";
        final String guidPropertyName = "surveyReportGUID";

        return super.getRelatedRootElements(userId,
                                            surveyReportGUID,
                                            guidPropertyName,
                                            1,
                                            OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName,
                                            OpenMetadataType.ANNOTATION.typeName,
                                            queryOptions,
                                            methodName);
    }


    /**
     * Return the number of annotations reported by a survey report (ReportedAnnotation relationship).  The
     * repository counts the relationships itself, so this is far cheaper than retrieving the annotations when
     * only the number is wanted.
     *
     * @param userId                 userId of the user making the request
     * @param surveyReportGUID       unique identifier of the survey report
     * @param queryOptions           multiple options to control the query
     * @return number of annotations
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public long countReportedAnnotations(String       userId,
                                         String       surveyReportGUID,
                                         QueryOptions queryOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        final String methodName = "countReportedAnnotations";
        final String guidPropertyName = "surveyReportGUID";

        propertyHelper.validateUserId(userId, methodName);
        propertyHelper.validateGUID(surveyReportGUID, guidPropertyName, methodName);

        return openMetadataClient.countRelationshipsBetweenMetadataElements(userId,
                                                                            OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName,
                                                                            null,
                                                                            Collections.singletonList(surveyReportGUID),
                                                                            null,
                                                                            null,
                                                                            OpenMetadataType.ANNOTATION.typeName,
                                                                            EndMatchCriteria.BOTH,
                                                                            null,
                                                                            new QueryOptions(queryOptions));
    }


    /**
     * Returns the survey reports that describe the supplied element (ReportSubject relationship), most recently
     * created first, so a caller interested in the latest surveys can retrieve a small first page rather than
     * every report the element has accumulated.
     *
     * @param userId                 userId of the user making the request
     * @param elementGUID            unique identifier of the element that the reports describe
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getSurveyReportsForElement(String       userId,
                                                                    String       elementGUID,
                                                                    QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                      PropertyServerException,
                                                                                                      UserNotAuthorizedException
    {
        final String methodName = "getSurveyReportsForElement";
        final String guidPropertyName = "elementGUID";

        QueryOptions workingQueryOptions = new QueryOptions(queryOptions);

        workingQueryOptions.setMetadataElementTypeName(OpenMetadataType.SURVEY_REPORT.typeName);
        workingQueryOptions.setSequencingOrder(SequencingOrder.CREATION_DATE_RECENT);
        workingQueryOptions.setSequencingProperty(null);

        return super.getRelatedRootElements(userId,
                                            elementGUID,
                                            guidPropertyName,
                                            1,
                                            OpenMetadataType.REPORT_SUBJECT_RELATIONSHIP.typeName,
                                            OpenMetadataType.SURVEY_REPORT.typeName,
                                            workingQueryOptions,
                                            methodName);
    }


    /**
     * Returns the list of annotations that describe the supplied element (AssociatedAnnotation relationship).
     *
     * @param userId                 userId of the user making the request
     * @param elementGUID              unique identifier of the starting element
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getAnnotationsForElement(String       userId,
                                                                  String       elementGUID,
                                                                  QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                    PropertyServerException,
                                                                                                    UserNotAuthorizedException
    {
        final String methodName = "getAnnotationsForElement";
        final String guidPropertyName = "elementGUID";

        return super.getRelatedRootElements(userId,
                                            elementGUID,
                                            guidPropertyName,
                                            1,
                                            OpenMetadataType.ASSOCIATED_ANNOTATION_RELATIONSHIP.typeName,
                                            OpenMetadataType.ANNOTATION.typeName,
                                            queryOptions,
                                            methodName);
    }


    /**
     * Returns the list of annotations that extend the supplied annotation (AnnotationExtension relationship).
     *
     * @param userId                 userId of the user making the request
     * @param annotationGUID              unique identifier of the starting element
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getAnnotationExtensions(String       userId,
                                                                 String       annotationGUID,
                                                                 QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                   PropertyServerException,
                                                                                                   UserNotAuthorizedException
    {
        final String methodName = "getAnnotationExtensions";
        final String guidPropertyName = "annotationGUID";

        return super.getRelatedRootElements(userId,
                                            annotationGUID,
                                            guidPropertyName,
                                            1,
                                            OpenMetadataType.ANNOTATION_EXTENSION_RELATIONSHIP.typeName,
                                            OpenMetadataType.ANNOTATION.typeName,
                                            queryOptions,
                                            methodName);
    }


    /**
     * Returns the list of annotations that are extended by the supplied annotation (AnnotationExtension relationship).
     *
     * @param userId                 userId of the user making the request
     * @param annotationGUID              unique identifier of the starting element
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getPreviousAnnotations(String       userId,
                                                                String       annotationGUID,
                                                                QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                  PropertyServerException,
                                                                                                  UserNotAuthorizedException
    {
        final String methodName = "getPreviousAnnotations";
        final String guidPropertyName = "annotationGUID";

        return super.getRelatedRootElements(userId,
                                            annotationGUID,
                                            guidPropertyName,
                                            2,
                                            OpenMetadataType.ANNOTATION_EXTENSION_RELATIONSHIP.typeName,
                                            OpenMetadataType.ANNOTATION.typeName,
                                            queryOptions,
                                            methodName);
    }


    /**
     * Return the properties of a specific annotation.
     *
     * @param userId                 userId of the user making the request
     * @param annotationGUID       unique identifier of the required element
     * @param getOptions multiple options to control the query
     * @return retrieved properties
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElement getAnnotationByGUID(String     userId,
                                                       String     annotationGUID,
                                                       GetOptions getOptions) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        final String methodName = "getAnnotationByGUID";

        return super.getRootElementByGUID(userId, annotationGUID, getOptions, methodName);
    }


    /**
     * Retrieve the list of annotations metadata elements that contain the search string.
     *
     * @param userId                 calling user
     * @param searchString           string to find in the properties
     * @param searchOptions multiple options to control the query
     * @return list of matching metadata elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> findAnnotations(String        userId,
                                                         String        searchString,
                                                         SearchOptions searchOptions) throws InvalidParameterException,
                                                                                             UserNotAuthorizedException,
                                                                                             PropertyServerException
    {
        final String methodName = "findAnnotations";

        return super.findRootElements(userId, searchString, searchOptions, methodName);
    }
}
