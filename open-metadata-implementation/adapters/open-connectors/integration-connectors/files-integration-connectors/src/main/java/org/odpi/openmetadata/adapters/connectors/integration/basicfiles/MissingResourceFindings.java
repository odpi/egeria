/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.integration.basicfiles;

import org.odpi.openmetadata.frameworks.integration.context.IntegrationContext;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AnnotationClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.controls.MissingResourceRequest;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.RelatedMetadataElementSummary;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.SurveyReportProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.RequestForActionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.RequestForActionTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.MakeAnchorOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * MissingResourceFindings keeps track of the catalogued files, folders and compound assets whose real-world
 * resource could not be found.  One absence is not reliable evidence that a resource has gone - network storage
 * comes and goes - so the first time a resource is missing, the connector records a finding rather than
 * removing the element from the catalog.  The finding is a request for action annotation, of annotation type
 * "Missing Resource", in a survey report attached to the element.  The element is only removed when the
 * resource is still missing the next time the connector looks, or a steward confirms that it has gone.
 * If the resource is back, the finding is removed.
 * <br><br>
 * A steward records their conclusion in the "resolution" action property of the annotation: "confirmed" means
 * that the resource has gone (and the steward's governance action removes the element); "dismissed" means that
 * the element is to stay in the catalog even though its resource can not be found.
 */
class MissingResourceFindings
{
    static final String ANNOTATION_TYPE             = MissingResourceRequest.ANNOTATION_TYPE;
    static final String ACTION_TARGET_NAME          = MissingResourceRequest.ACTION_TARGET_NAME;
    static final String ANALYSIS_STEP               = MissingResourceRequest.ANALYSIS_STEP;
    static final String RESOLUTION_PROPERTY         = MissingResourceRequest.RESOLUTION_PROPERTY;
    static final String RESOLUTION_DISMISSED        = MissingResourceRequest.RESOLUTION_DISMISSED;
    static final String PATH_NAME_PROPERTY          = MissingResourceRequest.PATH_NAME_PROPERTY;
    static final String FIRST_MISSING_TIME_PROPERTY = MissingResourceRequest.FIRST_MISSING_TIME_PROPERTY;

    private static final String REPORT_QUALIFIED_NAME_PREFIX = "MissingResourceReport::";


    /**
     * What an absence means for the element in the catalog.
     */
    enum Outcome
    {
        /**
         * This is the first time that the resource has been missing.  A finding has been recorded.
         */
        FIRST_ABSENCE,

        /**
         * The resource was missing before and is still missing.  The element can be removed.
         */
        CONFIRMED,

        /**
         * A steward has decided that the element stays in the catalog.
         */
        DISMISSED
    }


    /**
     * A finding that is already in open metadata.
     *
     * @param annotationGUID unique identifier of the request for action annotation
     * @param resolution the steward's conclusion, or null
     */
    private record Finding(String annotationGUID,
                           String resolution)
    {
    }


    private final IntegrationContext   integrationContext;
    private final String               connectorName;
    private final Map<String, Finding> findings = new HashMap<>();


    /**
     * Constructor.
     *
     * @param integrationContext context of the integration connector
     * @param connectorName name of the integration connector
     */
    MissingResourceFindings(IntegrationContext integrationContext,
                            String             connectorName)
    {
        this.integrationContext = integrationContext;
        this.connectorName      = connectorName;
    }


    /**
     * Retrieve all the missing resource findings in open metadata.
     *
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException unable to communicate with the repository
     * @throws UserNotAuthorizedException access problem for userId
     */
    void load() throws InvalidParameterException,
                       PropertyServerException,
                       UserNotAuthorizedException
    {
        AnnotationClient annotationClient = integrationContext.getAnnotationClient();
        int              pageSize         = 100;
        int              startFrom        = 0;

        List<OpenMetadataRootElement> page = annotationClient.getAnnotationsByAnnotationType(ANNOTATION_TYPE, annotationClient.getQueryOptions(startFrom, pageSize));

        while ((page != null) && (! page.isEmpty()))
        {
            for (OpenMetadataRootElement annotation : page)
            {
                this.addFinding(annotation);
            }

            if (page.size() < pageSize)
            {
                return;
            }

            startFrom = startFrom + pageSize;
            page      = annotationClient.getAnnotationsByAnnotationType(ANNOTATION_TYPE, annotationClient.getQueryOptions(startFrom, pageSize));
        }
    }


    /**
     * Remember a finding retrieved from open metadata.
     *
     * @param annotation retrieved annotation
     */
    private void addFinding(OpenMetadataRootElement annotation)
    {
        if ((annotation != null) &&
            (annotation.getElementHeader() != null) &&
            (annotation.getProperties() instanceof RequestForActionProperties requestForActionProperties) &&
            (ANNOTATION_TYPE.equals(requestForActionProperties.getAnnotationType())))
        {
            String resolution = null;

            if (requestForActionProperties.getActionProperties() != null)
            {
                resolution = requestForActionProperties.getActionProperties().get(RESOLUTION_PROPERTY);
            }

            Finding finding = new Finding(annotation.getElementHeader().getGUID(), resolution);

            if (annotation.getRequestForActionTargets() != null)
            {
                for (RelatedMetadataElementSummary actionTarget : annotation.getRequestForActionTargets())
                {
                    if ((actionTarget != null) &&
                        (actionTarget.getRelatedElement() != null) &&
                        (actionTarget.getRelatedElement().getElementHeader() != null))
                    {
                        findings.put(actionTarget.getRelatedElement().getElementHeader().getGUID(), finding);
                    }
                }
            }
        }
    }


    /**
     * The resource for an element can not be found.  Work out what that means for the element, recording a
     * finding if this is the first time.
     *
     * @param elementGUID unique identifier of the file, folder or compound asset
     * @param elementTypeName type of the element
     * @param pathName path name of the resource that the element describes
     * @return what to do with the element
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException unable to communicate with the repository
     * @throws UserNotAuthorizedException access problem for userId
     */
    Outcome recordAbsence(String elementGUID,
                          String elementTypeName,
                          String pathName) throws InvalidParameterException,
                                                  PropertyServerException,
                                                  UserNotAuthorizedException
    {
        Finding finding = findings.get(elementGUID);

        if (finding != null)
        {
            if (RESOLUTION_DISMISSED.equalsIgnoreCase(finding.resolution()))
            {
                return Outcome.DISMISSED;
            }

            return Outcome.CONFIRMED;
        }

        Date now = new Date();

        /*
         * The survey report describes the element, and is anchored to it so that it is removed with it.
         */
        AssetClient reportClient = integrationContext.getAssetClient(OpenMetadataType.SURVEY_REPORT.typeName);

        SurveyReportProperties reportProperties = new SurveyReportProperties();

        reportProperties.setTypeName(OpenMetadataType.SURVEY_REPORT.typeName);
        reportProperties.setQualifiedName(REPORT_QUALIFIED_NAME_PREFIX + elementGUID + "::" + now.getTime());
        reportProperties.setDisplayName("Missing resource " + pathName);
        reportProperties.setDescription("The resource described by this " + elementTypeName + " could not be found by " + connectorName + ".");
        reportProperties.setPurpose("Record that a catalogued resource could not be found, so that the catalog entry is only removed once its absence is confirmed.");
        reportProperties.setAnalysisStep(ANALYSIS_STEP);
        reportProperties.setStartTime(now);
        reportProperties.setCompletionTime(now);

        Map<String, String> analysisParameters = new HashMap<>();

        analysisParameters.put(PATH_NAME_PROPERTY, pathName);
        reportProperties.setAnalysisParameters(analysisParameters);

        NewElementOptions newElementOptions = new NewElementOptions(reportClient.getMetadataSourceOptions());

        newElementOptions.setAnchorGUID(elementGUID);
        newElementOptions.setIsOwnAnchor(false);

        String reportGUID = reportClient.createAsset(newElementOptions, null, reportProperties, null);

        reportClient.linkReportSubject(elementGUID, reportGUID, new MakeAnchorOptions(reportClient.getMetadataSourceOptions()), null);

        /*
         * The finding itself.
         */
        AnnotationClient annotationClient = integrationContext.getAnnotationClient();

        RequestForActionProperties annotationProperties = new RequestForActionProperties();

        annotationProperties.setTypeName(OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName);
        annotationProperties.setQualifiedName(reportProperties.getQualifiedName() + "::" + ANNOTATION_TYPE);
        annotationProperties.setAnnotationType(ANNOTATION_TYPE);
        annotationProperties.setAnnotationSubject(((pathName != null) && (! pathName.isBlank())) ? pathName : elementGUID);
        annotationProperties.setAnalysisStep(ANALYSIS_STEP);
        annotationProperties.setSummary("The resource " + pathName + " could not be found.");
        annotationProperties.setExplanation("The " + connectorName + " integration connector looked for the resource at " + now + " and it was not there.  " +
                                                    "One absence is not reliable evidence that a resource has gone, particularly on network storage, so the catalog entry has been kept.  " +
                                                    "It is removed if the resource is still missing the next time that the connector looks.");
        annotationProperties.setActionSourceName(connectorName);
        annotationProperties.setActionRequested("Find out whether the resource has been removed, moved or is temporarily unavailable.  " +
                                                        "Confirm that it has gone to remove the catalog entry straight away, or dismiss this request to keep the catalog entry.");

        Map<String, String> actionProperties = new HashMap<>();

        actionProperties.put(PATH_NAME_PROPERTY, pathName);
        actionProperties.put(FIRST_MISSING_TIME_PROPERTY, now.toInstant().toString());
        annotationProperties.setActionProperties(actionProperties);

        String annotationGUID = annotationClient.addAnnotationToReport(elementGUID, reportGUID, null, annotationProperties);

        if (annotationGUID != null)
        {
            RequestForActionTargetProperties targetProperties = new RequestForActionTargetProperties();

            targetProperties.setActionTargetName(ACTION_TARGET_NAME);

            annotationClient.linkRequestForActionTarget(annotationGUID,
                                                        elementGUID,
                                                        new MakeAnchorOptions(annotationClient.getMetadataSourceOptions()),
                                                        targetProperties);

            findings.put(elementGUID, new Finding(annotationGUID, null));
        }

        return Outcome.FIRST_ABSENCE;
    }


    /**
     * The resource for an element is there.  If it was missing before, the finding is removed.
     *
     * @param elementGUID unique identifier of the file, folder or compound asset
     * @return true if a finding was removed
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException unable to communicate with the repository
     * @throws UserNotAuthorizedException access problem for userId
     */
    boolean recordPresence(String elementGUID) throws InvalidParameterException,
                                                      PropertyServerException,
                                                      UserNotAuthorizedException
    {
        Finding finding = findings.remove(elementGUID);

        if (finding == null)
        {
            return false;
        }

        AnnotationClient annotationClient = integrationContext.getAnnotationClient();

        annotationClient.deleteAnnotation(finding.annotationGUID(), annotationClient.getDeleteOptions(true));

        return true;
    }
}
