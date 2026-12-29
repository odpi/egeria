/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.governanceactions.stewardship;

import org.odpi.openmetadata.adapters.connectors.governanceactions.ffdc.GovernanceActionConnectorsAuditCode;
import org.odpi.openmetadata.adapters.connectors.governanceactions.ffdc.GovernanceActionConnectorsErrorCode;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.opengovernance.GeneralGovernanceActionService;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.controls.MissingResourceRequest;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.OMFCheckedExceptionBase;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * MissingResourceResolverGovernanceActionConnector records what a steward has concluded about a resource that
 * could not be found.  A connector that can not find the real-world resource for a catalogued element - a file,
 * say - does not remove the element straight away, because one absence is not reliable evidence that the
 * resource has gone.  It records a "Missing Resource" request for action against the element instead.
 * <br><br>
 * Each action target is either one of these requests for action, or an element that has one.  The resolution
 * request parameter (or configuration property) says what to do:
 * <ul>
 *     <li>confirmed - the resource has gone.  The element, and the folders, files and data sets catalogued
 *     beneath it, are archived (given the Memento classification), so that they are kept for lineage.</li>
 *     <li>dismissed - the element stays in the catalog.  The connector that reported it leaves it alone until
 *     the resource is back.</li>
 * </ul>
 * The resolution is written to the request for action along with who made it and when.
 */
public class MissingResourceResolverGovernanceActionConnector extends GeneralGovernanceActionService
{
    private static final int DEFAULT_PAGE_SIZE = 100;

    /*
     * The relationships from an element to the elements beneath it (end 1 to end 2) that are archived with it.
     */
    private static final List<String> CONTENT_RELATIONSHIP_TYPE_NAMES = List.of(OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName,
                                                                                OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName,
                                                                                OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName);


    /**
     * A request for action and the element that it is about.
     *
     * @param annotation the request for action annotation
     * @param elementGUID unique identifier of the element whose resource is missing
     */
    private record MissingResource(OpenMetadataElement annotation,
                                   String              elementGUID)
    {
    }


    /**
     * Indicates that the governance action service is completely configured and can begin processing.
     *
     * @throws ConnectorCheckedException a problem within the governance action service.
     * @throws UserNotAuthorizedException the connector was disconnected before/during start
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        final String methodName = "start";

        super.start();

        try
        {
            OpenMetadataStore         store         = governanceContext.getOpenMetadataStore();
            List<ActionTargetElement> actionTargets = governanceContext.getActionTargetElements();
            String                    resolution    = this.getResolution();

            MissingResourceResolverGuard guard;
            AuditLogMessageDefinition    messageDefinition = null;

            if ((actionTargets == null) || (actionTargets.isEmpty()))
            {
                guard = MissingResourceResolverGuard.NO_TARGETS;
            }
            else if (resolution == null)
            {
                guard = MissingResourceResolverGuard.INVALID_REQUEST_PARAMETER;
            }
            else
            {
                List<MissingResource> missingResources = this.getMissingResources(store, actionTargets);

                if (missingResources.isEmpty())
                {
                    guard = MissingResourceResolverGuard.NO_MISSING_RESOURCE_REQUEST;
                }
                else
                {
                    int archivedCount = 0;

                    for (MissingResource missingResource : missingResources)
                    {
                        this.recordResolution(store, missingResource.annotation(), resolution);

                        if (MissingResourceRequest.RESOLUTION_CONFIRMED.equals(resolution))
                        {
                            archivedCount = archivedCount + this.archiveElement(store, missingResource.elementGUID());
                        }
                    }

                    guard = MissingResourceRequest.RESOLUTION_CONFIRMED.equals(resolution) ? MissingResourceResolverGuard.MISSING_RESOURCE_CONFIRMED
                                                                                           : MissingResourceResolverGuard.MISSING_RESOURCE_DISMISSED;

                    messageDefinition = GovernanceActionConnectorsAuditCode.MISSING_RESOURCE_RESOLVED.getMessageDefinition(governanceServiceName,
                                                                                                                           Integer.toString(missingResources.size()),
                                                                                                                           resolution,
                                                                                                                           governanceContext.getRequesterUserId(),
                                                                                                                           Integer.toString(archivedCount));
                    logRecord(methodName, messageDefinition);
                }
            }

            List<String> outputGuards = new ArrayList<>();

            outputGuards.add(guard.getName());

            governanceContext.recordCompletionStatus(guard.getCompletionStatus(), outputGuards, null, null, messageDefinition);
        }
        catch (OMFCheckedExceptionBase error)
        {
            throw new ConnectorCheckedException(error.getReportedErrorMessage(), error);
        }
        catch (Exception error)
        {
            throw new ConnectorCheckedException(GovernanceActionConnectorsErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(governanceServiceName,
                                                                                                                              error.getClass().getName(),
                                                                                                                              error.getMessage()),
                                                error.getClass().getName(),
                                                methodName,
                                                error);
        }
    }


    /**
     * Return the resolution from the request parameters or, if it is not there, the configuration properties.
     *
     * @return confirmed, dismissed or null if the value is missing or not understood
     */
    private String getResolution()
    {
        final String propertyName = MissingResourceResolverRequestParameter.RESOLUTION.getName();

        Map<String, String> requestParameters       = governanceContext.getRequestParameters();
        Map<String, Object> configurationProperties = connectionBean.getConfigurationProperties();

        Object resolution = null;

        if ((requestParameters != null) && (requestParameters.get(propertyName) != null))
        {
            resolution = requestParameters.get(propertyName);
        }
        else if (configurationProperties != null)
        {
            resolution = configurationProperties.get(propertyName);
        }

        if (resolution != null)
        {
            String resolutionValue = resolution.toString().trim();

            if (MissingResourceRequest.RESOLUTION_CONFIRMED.equalsIgnoreCase(resolutionValue))
            {
                return MissingResourceRequest.RESOLUTION_CONFIRMED;
            }

            if (MissingResourceRequest.RESOLUTION_DISMISSED.equalsIgnoreCase(resolutionValue))
            {
                return MissingResourceRequest.RESOLUTION_DISMISSED;
            }
        }

        return null;
    }


    /**
     * Find the missing resource requests for action that the action targets identify.  An action target is
     * either the request for action itself or an element that has one.
     *
     * @param store open metadata store
     * @param actionTargets action targets passed to the service
     * @return list of requests (may be empty)
     * @throws InvalidParameterException a problem with a parameter
     * @throws PropertyServerException a problem in the metadata store
     * @throws UserNotAuthorizedException the service is not allowed to read the elements
     */
    private List<MissingResource> getMissingResources(OpenMetadataStore         store,
                                                      List<ActionTargetElement> actionTargets) throws InvalidParameterException,
                                                                                                      PropertyServerException,
                                                                                                      UserNotAuthorizedException
    {
        Map<String, MissingResource> missingResources = new LinkedHashMap<>();

        for (ActionTargetElement actionTarget : actionTargets)
        {
            if ((actionTarget != null) && (actionTarget.getTargetElement() != null))
            {
                OpenMetadataElement targetElement = actionTarget.getTargetElement();

                if (this.isMissingResourceRequest(targetElement))
                {
                    /*
                     * The element whose resource is missing is at end 2 of the request for action target.
                     */
                    for (OpenMetadataElement element : this.getRelatedElements(store, targetElement.getElementGUID(), 1, OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName))
                    {
                        missingResources.putIfAbsent(targetElement.getElementGUID() + ":" + element.getElementGUID(),
                                                     new MissingResource(targetElement, element.getElementGUID()));
                    }
                }
                else
                {
                    for (OpenMetadataElement annotation : this.getRelatedElements(store, targetElement.getElementGUID(), 2, OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName))
                    {
                        if (this.isMissingResourceRequest(annotation))
                        {
                            missingResources.putIfAbsent(annotation.getElementGUID() + ":" + targetElement.getElementGUID(),
                                                         new MissingResource(annotation, targetElement.getElementGUID()));
                        }
                    }
                }
            }
        }

        return new ArrayList<>(missingResources.values());
    }


    /**
     * Is this element a missing resource request for action?
     *
     * @param element element to test
     * @return boolean
     */
    private boolean isMissingResourceRequest(OpenMetadataElement element)
    {
        final String methodName = "isMissingResourceRequest";

        if (propertyHelper.isTypeOf(element, OpenMetadataType.REQUEST_FOR_ACTION_ANNOTATION.typeName))
        {
            String annotationType = propertyHelper.getStringProperty(governanceServiceName,
                                                                     OpenMetadataProperty.ANNOTATION_TYPE.name,
                                                                     element.getElementProperties(),
                                                                     methodName);

            return MissingResourceRequest.ANNOTATION_TYPE.equals(annotationType);
        }

        return false;
    }


    /**
     * Write the resolution to the request for action, with who made it and when.
     *
     * @param store open metadata store
     * @param annotation request for action
     * @param resolution confirmed or dismissed
     * @throws InvalidParameterException a problem with a parameter
     * @throws PropertyServerException a problem in the metadata store
     * @throws UserNotAuthorizedException the service is not allowed to update the element
     */
    private void recordResolution(OpenMetadataStore   store,
                                  OpenMetadataElement annotation,
                                  String              resolution) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        final String methodName = "recordResolution";

        Map<String, String> actionProperties = propertyHelper.getStringMapFromProperty(governanceServiceName,
                                                                                       OpenMetadataProperty.ACTION_PROPERTIES.name,
                                                                                       annotation.getElementProperties(),
                                                                                       methodName);

        Map<String, String> newActionProperties = (actionProperties == null) ? new HashMap<>() : new HashMap<>(actionProperties);

        newActionProperties.put(MissingResourceRequest.RESOLUTION_PROPERTY, resolution);
        newActionProperties.put(MissingResourceRequest.RESOLVED_TIME_PROPERTY, Instant.now().toString());

        if (governanceContext.getRequesterUserId() != null)
        {
            newActionProperties.put(MissingResourceRequest.RESOLVED_BY_PROPERTY, governanceContext.getRequesterUserId());
        }

        ElementProperties properties = propertyHelper.addStringMapProperty(null, OpenMetadataProperty.ACTION_PROPERTIES.name, newActionProperties);

        store.updateMetadataElementInStore(annotation.getElementGUID(), false, properties);
    }


    /**
     * Archive an element, and the folders, files and data sets catalogued beneath it.  The elements beneath
     * are archived first.
     *
     * @param store open metadata store
     * @param elementGUID unique identifier of the element whose resource has gone
     * @return number of elements archived
     * @throws InvalidParameterException a problem with a parameter
     * @throws PropertyServerException a problem in the metadata store
     * @throws UserNotAuthorizedException the service is not allowed to archive the elements
     */
    private int archiveElement(OpenMetadataStore store,
                               String            elementGUID) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        Set<String> elementGUIDs = new LinkedHashSet<>();

        this.addContents(store, elementGUID, new HashSet<>(), elementGUIDs);

        for (String nextElementGUID : elementGUIDs)
        {
            /*
             * The contents have already been archived.  The cascade is needed because a file can not otherwise be archived if it is
             * part of a data set.
             */
            store.archiveMetadataElementInStore(nextElementGUID, store.getDeleteOptions(true));
        }

        return elementGUIDs.size();
    }


    /**
     * Walk down from an element, and list the elements beneath it, followed by the element itself.  This means that an element is always
     * after all of its contents, even if some of them are also linked to another element.
     *
     * @param store open metadata store
     * @param elementGUID unique identifier of the element to start from
     * @param visitedGUIDs elements already reached
     * @param elementGUIDs list to add to
     * @throws InvalidParameterException a problem with a parameter
     * @throws PropertyServerException a problem in the metadata store
     * @throws UserNotAuthorizedException the service is not allowed to read the elements
     */
    private void addContents(OpenMetadataStore store,
                             String            elementGUID,
                             Set<String>       visitedGUIDs,
                             Set<String>       elementGUIDs) throws InvalidParameterException,
                                                                    PropertyServerException,
                                                                    UserNotAuthorizedException
    {
        if (visitedGUIDs.add(elementGUID))
        {
            for (String relationshipTypeName : CONTENT_RELATIONSHIP_TYPE_NAMES)
            {
                for (OpenMetadataElement child : this.getRelatedElements(store, elementGUID, 1, relationshipTypeName))
                {
                    this.addContents(store, child.getElementGUID(), visitedGUIDs, elementGUIDs);
                }
            }

            elementGUIDs.add(elementGUID);
        }
    }


    /**
     * Return the elements at the other end of the relationships of a particular type.
     *
     * @param store open metadata store
     * @param startingGUID unique identifier of the starting element
     * @param startingAtEnd which end of the relationship the starting element is at
     * @param relationshipTypeName type of relationship to follow
     * @return list of elements (may be empty)
     * @throws InvalidParameterException a problem with a parameter
     * @throws PropertyServerException a problem in the metadata store
     * @throws UserNotAuthorizedException the service is not allowed to read the elements
     */
    private List<OpenMetadataElement> getRelatedElements(OpenMetadataStore store,
                                                         String            startingGUID,
                                                         int               startingAtEnd,
                                                         String            relationshipTypeName) throws InvalidParameterException,
                                                                                                        PropertyServerException,
                                                                                                        UserNotAuthorizedException
    {
        List<OpenMetadataElement> elements = new ArrayList<>();

        int pageSize  = (governanceContext.getMaxPageSize() > 0) ? governanceContext.getMaxPageSize() : DEFAULT_PAGE_SIZE;
        int startFrom = 0;

        while (true)
        {
            RelatedMetadataElementList relatedElements = store.getRelatedMetadataElements(startingGUID, startingAtEnd, relationshipTypeName, startFrom, pageSize);

            if ((relatedElements == null) || (relatedElements.getElementList() == null) || (relatedElements.getElementList().isEmpty()))
            {
                return elements;
            }

            for (RelatedMetadataElement relatedElement : relatedElements.getElementList())
            {
                if ((relatedElement != null) && (relatedElement.getElement() != null))
                {
                    elements.add(relatedElement.getElement());
                }
            }

            if (relatedElements.getElementList().size() < pageSize)
            {
                return elements;
            }

            startFrom = startFrom + pageSize;
        }
    }
}
