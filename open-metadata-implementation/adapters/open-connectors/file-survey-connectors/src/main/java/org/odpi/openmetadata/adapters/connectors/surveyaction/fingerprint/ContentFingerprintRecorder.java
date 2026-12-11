/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.surveyaction.fingerprint;

import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.FolderRequestParameter;
import org.odpi.openmetadata.adapters.connectors.surveyaction.ffdc.SurveyServiceAuditCode;
import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.auditlog.AuditLogRecorder;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourceMeasureAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyComparisonOperator;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.SearchProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyActionServiceConnector;
import org.odpi.openmetadata.frameworks.opensurvey.SurveyContext;
import org.odpi.openmetadata.frameworks.opensurvey.controls.AnnotationType;

import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * ContentFingerprintRecorder records the content fingerprints of the surveyed directory, and of the files,
 * directories and compound assets that are catalogued beneath it, in the fingerprint property of the elements
 * that describe them.  It runs when the contentFingerprints request parameter is RECORD, because it reads every
 * file beneath the surveyed directory.
 * <br><br>
 * The fingerprints are what a duplicate manager compares to find the directories that are copies of one
 * another.  This class does not compare anything.
 */
public class ContentFingerprintRecorder
{
    /**
     * The value of the contentFingerprints request parameter that records the fingerprints.
     */
    public static final String RECORD = "RECORD";

    private static final PropertyHelper propertyHelper = new PropertyHelper();

    private final SurveyActionServiceConnector surveyService;
    private final SurveyContext                surveyContext;
    private final AuditLog                     auditLog;
    private final String                       surveyServiceName;
    private final AnnotationType               annotationType;


    /**
     * Constructor.
     *
     * @param surveyService the survey action service
     * @param surveyContext the survey's context
     * @param auditLog destination for audit log messages
     * @param surveyServiceName name of the survey action service
     * @param annotationType the annotation type for the Content Fingerprint annotation
     */
    public ContentFingerprintRecorder(SurveyActionServiceConnector surveyService,
                                      SurveyContext                surveyContext,
                                      AuditLog                     auditLog,
                                      String                       surveyServiceName,
                                      AnnotationType               annotationType)
    {
        this.surveyService     = surveyService;
        this.surveyContext     = surveyContext;
        this.auditLog          = auditLog;
        this.surveyServiceName = surveyServiceName;
        this.annotationType    = annotationType;
    }


    /**
     * Record the content fingerprints, if that is requested.  A failure is logged and does not stop the survey.
     *
     * @param surveyedElementGUID unique identifier of the surveyed asset
     * @param localRoot the surveyed directory on this machine
     * @param canonicalRootPathName the path name of the surveyed directory, as it is catalogued
     * @return the annotation that describes what was recorded, or null if nothing was
     * @throws UserNotAuthorizedException the survey action service has been disconnected
     */
    public ResourceMeasureAnnotationProperties record(String surveyedElementGUID,
                                                      File   localRoot,
                                                      String canonicalRootPathName) throws UserNotAuthorizedException
    {
        final String methodName = "record";

        Map<String, String> requestParameters = surveyContext.getRequestParameters();

        if ((requestParameters == null) ||
            (requestParameters.get(FolderRequestParameter.CONTENT_FINGERPRINTS.getName()) == null) ||
            (! RECORD.equalsIgnoreCase(requestParameters.get(FolderRequestParameter.CONTENT_FINGERPRINTS.getName()).trim())))
        {
            return null;
        }

        try
        {
            ContentFingerprints fingerprints = new ContentFingerprints(localRoot);

            OpenMetadataStore openMetadataStore = surveyContext.getOpenMetadataStore();
            Set<String>       processedGUIDs    = new HashSet<>();
            int               elementsUpdated   = 0;

            OpenMetadataElement surveyedElement = openMetadataStore.getMetadataElementByGUID(surveyedElementGUID);

            if (surveyedElement != null)
            {
                processedGUIDs.add(surveyedElementGUID);

                if (this.recordFingerprint(openMetadataStore, surveyedElement, fingerprints.getFingerprint("")))
                {
                    elementsUpdated++;
                }
            }

            /*
             * The files and directories that are linked beneath the surveyed directory in the catalog.  Each
             * is located by its name beneath its parent, so it does not matter whether its path name is the
             * one this machine uses.
             */
            if (surveyedElement != null)
            {
                elementsUpdated = elementsUpdated + this.recordBeneath(openMetadataStore, surveyedElementGUID, "", fingerprints, processedGUIDs);
            }

            /*
             * Anything else that is catalogued with a path name beneath the surveyed directory.  Files and
             * directories record where they are in pathName; a compound asset records it in resourceName.
             */
            for (String[] search : new String[][]{{OpenMetadataType.DATA_STORE.typeName, OpenMetadataProperty.PATH_NAME.name},
                                                  {OpenMetadataType.DATA_SET.typeName, OpenMetadataProperty.RESOURCE_NAME.name}})
            {
                int startFrom = 0;
                int pageSize  = surveyContext.getMaxPageSize();

                if (pageSize <= 0)
                {
                    pageSize = 100;
                }

                while (true)
                {
                    SearchProperties searchProperties = new SearchProperties();

                    searchProperties.setConditions(propertyHelper.addStringProperty(null,
                                                                                    search[1],
                                                                                    canonicalRootPathName,
                                                                                    PropertyComparisonOperator.LIKE));

                    QueryOptions queryOptions = new QueryOptions();

                    queryOptions.setMetadataElementTypeName(search[0]);
                    queryOptions.setStartFrom(startFrom);
                    queryOptions.setPageSize(pageSize);

                    java.util.List<OpenMetadataElement> page = openMetadataStore.findMetadataElements(searchProperties, null, queryOptions);

                    /*
                     * An empty page is one whose elements were all filtered out; a null page is the end.
                     */
                    if (page == null)
                    {
                        break;
                    }

                    for (OpenMetadataElement element : page)
                    {
                        if ((element != null) && (processedGUIDs.add(element.getElementGUID())))
                        {
                            String relativePath = getRelativePath(propertyHelper.getStringProperty(surveyServiceName,
                                                                                                   search[1],
                                                                                                   element.getElementProperties(),
                                                                                                   methodName),
                                                                  canonicalRootPathName);

                            if ((relativePath != null) &&
                                (this.recordFingerprint(openMetadataStore, element, fingerprints.getFingerprint(relativePath))))
                            {
                                elementsUpdated++;
                            }
                        }
                    }

                    startFrom = startFrom + pageSize;
                }
            }

            AuditLogRecorder.logRecord(auditLog,
                                       methodName,
                                       SurveyServiceAuditCode.CONTENT_FINGERPRINTS_RECORDED.getMessageDefinition(surveyServiceName,
                                                                                                                 canonicalRootPathName,
                                                                                                                 Integer.toString(fingerprints.getFileFingerprints().size()),
                                                                                                                 Integer.toString(fingerprints.getDirectoryFingerprints().size()),
                                                                                                                 Integer.toString(elementsUpdated),
                                                                                                                 Integer.toString(fingerprints.getUnreadableFiles().size()),
                                                                                                                 Integer.toString(processedGUIDs.size())));

            ResourceMeasureAnnotationProperties annotation = new ResourceMeasureAnnotationProperties();

            surveyService.setUpAnnotation(annotation, annotationType, surveyedElementGUID);

            /*
             * The annotation measures the surveyed directory, so its path name is the subject.
             */
            annotation.setAnnotationSubject(canonicalRootPathName);

            Map<String, String> resourceProperties = new HashMap<>();

            if (fingerprints.getFingerprint("") != null)
            {
                resourceProperties.put(OpenMetadataProperty.FINGERPRINT.name, fingerprints.getFingerprint(""));
            }

            resourceProperties.put(OpenMetadataProperty.FINGERPRINT_ALGORITHM.name, ContentFingerprints.ALGORITHM);
            resourceProperties.put("filesRead", Integer.toString(fingerprints.getFileFingerprints().size()));
            resourceProperties.put("bytesRead", Long.toString(fingerprints.getBytesRead()));
            resourceProperties.put("directoriesFingerprinted", Integer.toString(fingerprints.getDirectoryFingerprints().size()));
            resourceProperties.put("filesUnreadable", Integer.toString(fingerprints.getUnreadableFiles().size()));
            resourceProperties.put("elementsUpdated", Integer.toString(elementsUpdated));

            annotation.setResourceProperties(resourceProperties);

            return annotation;
        }
        catch (UserNotAuthorizedException error)
        {
            throw error;
        }
        catch (Exception error)
        {
            AuditLogRecorder.logExceptionRecord(auditLog,
                                                methodName,
                                                SurveyServiceAuditCode.CONTENT_FINGERPRINTS_NOT_RECORDED.getMessageDefinition(surveyServiceName,
                                                                                                                              canonicalRootPathName,
                                                                                                                              error.getClass().getName(),
                                                                                                                              error.getMessage()),
                                                error);
        }

        return null;
    }


    /**
     * Record the content fingerprints of the files, directories and compound assets that are linked beneath a
     * directory in the catalog, and of everything beneath them.
     *
     * @param openMetadataStore open metadata store
     * @param parentGUID unique identifier of the element that describes the directory
     * @param parentRelativePath path of the directory relative to the surveyed directory (the empty string for
     *                           the surveyed directory itself)
     * @param fingerprints the content fingerprints
     * @param processedGUIDs the elements already dealt with
     * @return the number of elements updated
     * @throws Exception a retrieval or update failed
     */
    private int recordBeneath(OpenMetadataStore   openMetadataStore,
                              String              parentGUID,
                              String              parentRelativePath,
                              ContentFingerprints fingerprints,
                              Set<String>         processedGUIDs) throws Exception
    {
        final String methodName = "recordBeneath";

        int elementsUpdated = 0;
        int pageSize        = surveyContext.getMaxPageSize();

        if (pageSize <= 0)
        {
            pageSize = 100;
        }

        for (String relationshipTypeName : new String[]{OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName,
                                                        OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName})
        {
            int startFrom = 0;

            while (true)
            {
                RelatedMetadataElementList page = openMetadataStore.getRelatedMetadataElements(parentGUID,
                                                                                               1,
                                                                                               relationshipTypeName,
                                                                                               startFrom,
                                                                                               pageSize);

                if ((page == null) || (page.getElementList() == null) || (page.getElementList().isEmpty()))
                {
                    break;
                }

                for (RelatedMetadataElement related : page.getElementList())
                {
                    OpenMetadataElement element = related.getElement();

                    if ((element != null) && (processedGUIDs.add(element.getElementGUID())))
                    {
                        String pathName = propertyHelper.getStringProperty(surveyServiceName, OpenMetadataProperty.PATH_NAME.name, element.getElementProperties(), methodName);

                        if (pathName == null)
                        {
                            pathName = propertyHelper.getStringProperty(surveyServiceName, OpenMetadataProperty.RESOURCE_NAME.name, element.getElementProperties(), methodName);
                        }

                        String name = getLastSegment(pathName);

                        if (name != null)
                        {
                            String relativePath = parentRelativePath.isEmpty() ? name : parentRelativePath + "/" + name;

                            if (this.recordFingerprint(openMetadataStore, element, fingerprints.getFingerprint(relativePath)))
                            {
                                elementsUpdated++;
                            }

                            elementsUpdated = elementsUpdated + this.recordBeneath(openMetadataStore, element.getElementGUID(), relativePath, fingerprints, processedGUIDs);
                        }
                    }
                }

                startFrom = startFrom + pageSize;
            }
        }

        return elementsUpdated;
    }


    /**
     * Return the name of a file or directory from its path name.
     *
     * @param pathName path name
     * @return the last segment of the path name, or null if there is none
     */
    public static String getLastSegment(String pathName)
    {
        if (pathName == null)
        {
            return null;
        }

        String path = pathName;

        while ((path.length() > 1) && (path.endsWith("/")))
        {
            path = path.substring(0, path.length() - 1);
        }

        String name = path.substring(path.lastIndexOf('/') + 1);

        return name.isBlank() ? null : name;
    }


    /**
     * Record the content fingerprint of an element, if it is not the one already recorded.  An element that had
     * a fingerprint and has none now - because a file beneath it can not be read - loses it, so that a stale
     * fingerprint is not taken as evidence.
     *
     * @param openMetadataStore open metadata store
     * @param element element that describes the file, directory or compound asset
     * @param fingerprint its content fingerprint (null if there is none)
     * @return whether the element was updated
     * @throws Exception the update failed
     */
    private boolean recordFingerprint(OpenMetadataStore   openMetadataStore,
                                      OpenMetadataElement element,
                                      String              fingerprint) throws Exception
    {
        final String methodName = "recordFingerprint";

        String recordedFingerprint = propertyHelper.getStringProperty(surveyServiceName,
                                                                      OpenMetadataProperty.FINGERPRINT.name,
                                                                      element.getElementProperties(),
                                                                      methodName);
        String recordedAlgorithm   = propertyHelper.getStringProperty(surveyServiceName,
                                                                      OpenMetadataProperty.FINGERPRINT_ALGORITHM.name,
                                                                      element.getElementProperties(),
                                                                      methodName);

        if (fingerprint == null)
        {
            /*
             * Only a fingerprint that this kind of survey could have recorded is withdrawn.
             */
            if ((recordedFingerprint == null) || (! ContentFingerprints.ALGORITHM.equals(recordedAlgorithm)))
            {
                return false;
            }

            ElementProperties properties = new ElementProperties(element.getElementProperties());

            properties.getPropertyValueMap().remove(OpenMetadataProperty.FINGERPRINT.name);
            properties.getPropertyValueMap().remove(OpenMetadataProperty.FINGERPRINT_ALGORITHM.name);

            openMetadataStore.updateMetadataElementInStore(element.getElementGUID(), true, properties);

            return true;
        }

        if ((fingerprint.equals(recordedFingerprint)) && (ContentFingerprints.ALGORITHM.equals(recordedAlgorithm)))
        {
            return false;
        }

        ElementProperties properties = propertyHelper.addStringProperty(null, OpenMetadataProperty.FINGERPRINT.name, fingerprint);

        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.FINGERPRINT_ALGORITHM.name, ContentFingerprints.ALGORITHM);

        openMetadataStore.updateMetadataElementInStore(element.getElementGUID(), false, properties);

        return true;
    }


    /**
     * Return the path of catalogued content relative to the surveyed directory.
     *
     * @param pathName the path name that the content is catalogued with
     * @param canonicalRootPathName the path name that the surveyed directory is catalogued with
     * @return relative path (the empty string for the surveyed directory itself), or null if the content is not
     * in the surveyed directory
     */
    static String getRelativePath(String pathName,
                                  String canonicalRootPathName)
    {
        if ((pathName == null) || (canonicalRootPathName == null))
        {
            return null;
        }

        String root = canonicalRootPathName;

        while ((root.length() > 1) && (root.endsWith("/")))
        {
            root = root.substring(0, root.length() - 1);
        }

        if (pathName.equals(root))
        {
            return "";
        }

        String prefix = root.endsWith("/") ? root : root + "/";

        if (pathName.startsWith(prefix))
        {
            return pathName.substring(prefix.length());
        }

        return null;
    }
}
