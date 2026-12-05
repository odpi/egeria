/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.adapters.connectors.governanceactions.remediation;

import org.odpi.openmetadata.adapters.connectors.governanceactions.ffdc.GovernanceActionConnectorsAuditCode;
import org.odpi.openmetadata.adapters.connectors.governanceactions.ffdc.GovernanceActionConnectorsErrorCode;
import org.odpi.openmetadata.frameworks.auditlog.messagesets.AuditLogMessageDefinition;
import org.odpi.openmetadata.frameworks.connectors.ffdc.ConnectorCheckedException;
import org.odpi.openmetadata.frameworks.opengovernance.GeneralGovernanceActionService;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.OMFCheckedExceptionBase;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opengovernance.properties.ActionTargetElement;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompletionStatus;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.*;

/**
 * ZonePublisherGovernanceActionConnector sets the supplied governance zone names into the elements supplied as
 * newAsset (or "*") action targets.  The zones come from the publishZones configuration property of the service's
 * connection, and the publishZones request parameter overrides it.  Either may be a comma separated list, and the
 * configuration property may also be a list of zone names.
 * If at least one element is updated, the output guard is zones-assigned.
 * If no zones are supplied, the AssetZoneMembership classification is removed from the elements and the output
 * guard is no-zones-detected.
 * The zones that the action targets were in beforehand are passed on in the previousZones request parameter.
 * <br><br>
 * When the cascade request parameter is true, the change is also made to the elements beneath each action target:
 * the folders and files in a folder (FolderHierarchy, NestedFile) and the members of a collection
 * (CollectionMembership), all the way down.  An element beneath the action target that is in one of the
 * protectedZones (quarantine by default) is left as it is, and so is everything beneath it, unless the zones
 * being published include that protected zone.  The whole change is made by this one engine action and is
 * summarized in a single audit log record.
 * If there are no newAsset (or "*") action targets, the output guard is no-targets-detected.
 * If an element can not be updated, the output guard is zone-publishing-failed.
 */
public class ZonePublisherGovernanceActionConnector extends GeneralGovernanceActionService
{
    /**
     * An element in this zone is not changed by a cascade, unless the protectedZones parameter says otherwise.
     */
    static final String DEFAULT_PROTECTED_ZONE = "quarantine";

    private static final int DEFAULT_PAGE_SIZE = 100;

    /*
     * The relationships that a cascade follows, from end 1 to end 2.
     */
    private static final List<String> CASCADE_RELATIONSHIP_TYPE_NAMES = List.of(OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName,
                                                                                OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName,
                                                                                OpenMetadataType.COLLECTION_MEMBERSHIP_RELATIONSHIP.typeName);

    /**
     * Indicates that the governance action service is completely configured and can begin processing.
     * This is a standard method from the Open Connector Framework (OCF) so
     * be sure to call super.start() at the start of your overriding version.
     *
     * @throws ConnectorCheckedException a problem within the governance action service.
     * @throws UserNotAuthorizedException the connector was disconnected before/during start
     */
    @Override
    public void start() throws ConnectorCheckedException, UserNotAuthorizedException
    {
        final String methodName = "start";

        super.start();

        List<String>              outputGuards  = new ArrayList<>();
        List<String>              previousZones = new ArrayList<>();
        boolean                   zonesChanged  = false;
        CompletionStatus          completionStatus;
        AuditLogMessageDefinition messageDefinition = null;

        try
        {
            List<String>              publishZones   = this.getPublishZones();
            List<OpenMetadataElement> elements       = this.getTargetElements(governanceContext.getActionTargetElements());
            boolean                   cascade        = super.getBooleanRequestParameter(ZonePublisherRequestParameter.CASCADE.getName(),
                                                                                        governanceContext.getRequestParameters());
            List<String>              protectedZones = this.getProtectedZones(publishZones);
            CascadeResults            cascadeResults = new CascadeResults();

            if (elements.isEmpty())
            {
                messageDefinition = GovernanceActionConnectorsAuditCode.NO_TARGETS.getMessageDefinition(governanceServiceName);

                completionStatus = ZonePublisherGuard.NO_TARGETS.getCompletionStatus();
                outputGuards.add(ZonePublisherGuard.NO_TARGETS.getName());
            }
            else if (publishZones == null)
            {
                for (OpenMetadataElement element : elements)
                {
                    this.addPreviousZones(element, previousZones);
                    zonesChanged = true;

                    logRecord(methodName,
                              GovernanceActionConnectorsAuditCode.SETTING_ZONES.getMessageDefinition(governanceServiceName,
                                                                                                     element.getElementGUID(),
                                                                                                     "<null>"));

                    governanceContext.getOpenMetadataStore().declassifyMetadataElementInStore(element.getElementGUID(),
                                                                                              OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                                                                              governanceContext.getOpenMetadataStore().getMetadataSourceOptions());

                    if (cascade)
                    {
                        this.cascadeZones(element, null, protectedZones, cascadeResults);
                    }
                }

                messageDefinition = GovernanceActionConnectorsAuditCode.NO_ZONES.getMessageDefinition(governanceServiceName);

                completionStatus = ZonePublisherGuard.NO_ZONES_DETECTED.getCompletionStatus();
                outputGuards.add(ZonePublisherGuard.NO_ZONES_DETECTED.getName());
            }
            else
            {
                ElementProperties properties = this.getZoneProperties(publishZones);

                for (OpenMetadataElement element : elements)
                {
                    this.addPreviousZones(element, previousZones);
                    zonesChanged = true;

                    logRecord(methodName,
                              GovernanceActionConnectorsAuditCode.SETTING_ZONES.getMessageDefinition(governanceServiceName,
                                                                                                     element.getElementGUID(),
                                                                                                     publishZones.toString()));

                    governanceContext.getOpenMetadataStore().classifyMetadataElementInStore(element.getElementGUID(),
                                                                                            OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                                                                            governanceContext.getOpenMetadataStore().getMetadataSourceOptions(),
                                                                                            new NewElementProperties(properties));

                    if (cascade)
                    {
                        this.cascadeZones(element, publishZones, protectedZones, cascadeResults);
                    }
                }

                completionStatus = ZonePublisherGuard.ZONE_ASSIGNED.getCompletionStatus();
                outputGuards.add(ZonePublisherGuard.ZONE_ASSIGNED.getName());
            }

            if (messageDefinition != null)
            {
                logRecord(methodName, messageDefinition);
            }

            if ((cascade) && (! elements.isEmpty()))
            {
                /*
                 * One record of everything that the cascade did.
                 */
                logRecord(methodName,
                          GovernanceActionConnectorsAuditCode.ZONES_CASCADED.getMessageDefinition(governanceServiceName,
                                                                                                  (publishZones == null) ? "<null>" : publishZones.toString(),
                                                                                                  Integer.toString(elements.size()),
                                                                                                  Integer.toString(cascadeResults.changedGUIDs.size()),
                                                                                                  Integer.toString(cascadeResults.unchangedCount),
                                                                                                  Integer.toString(cascadeResults.protectedGUIDs.size()),
                                                                                                  cascadeResults.protectedGUIDs.toString()));
            }

            governanceContext.recordCompletionStatus(completionStatus,
                                                     outputGuards,
                                                     this.getPreviousZonesParameter(zonesChanged, previousZones),
                                                     null,
                                                     messageDefinition);
        }
        catch (OMFCheckedExceptionBase error)
        {
            this.recordFailure(error);

            throw new ConnectorCheckedException(error.getReportedErrorMessage(), error);
        }
        catch (Exception error)
        {
            this.recordFailure(error);

            throw new ConnectorCheckedException(GovernanceActionConnectorsErrorCode.UNEXPECTED_EXCEPTION.getMessageDefinition(governanceServiceName,
                                                                                                                              error.getClass().getName(),
                                                                                                                              error.getMessage()),
                                                error.getClass().getName(),
                                                methodName,
                                                error);
        }
    }


    /**
     * Return the zones to publish from the request parameters or, if they are not set there, the configuration
     * properties.  The value may be a comma separated list or, in the configuration properties, a list of values.
     * A request parameter that is present overrides the configuration property, even if it is empty.
     *
     * @return list of zone names or null if no zones are supplied
     */
    private List<String> getPublishZones()
    {
        final String propertyName = ZonePublisherRequestParameter.PUBLISH_ZONES.getName();

        Map<String, String> requestParameters       = governanceContext.getRequestParameters();
        Map<String, Object> configurationProperties = connectionBean.getConfigurationProperties();

        List<String> publishZones = null;

        if ((requestParameters != null) && (requestParameters.get(propertyName) != null))
        {
            publishZones = getArrayValue(requestParameters.get(propertyName));
        }
        else if (configurationProperties != null)
        {
            publishZones = getArrayValue(configurationProperties.get(propertyName));
        }

        if ((publishZones == null) || (publishZones.isEmpty()))
        {
            return null;
        }

        return publishZones;
    }


    /**
     * Return the elements supplied as newAsset or "*" action targets.  These are the elements to update.
     *
     * @param actionTargets action targets passed to the service
     * @return list of elements (may be empty)
     */
    private List<OpenMetadataElement> getTargetElements(List<ActionTargetElement> actionTargets)
    {
        List<OpenMetadataElement> elements = new ArrayList<>();

        if (actionTargets != null)
        {
            for (ActionTargetElement actionTarget : actionTargets)
            {
                if ((actionTarget != null) &&
                        (actionTarget.getTargetElement() != null) &&
                        ((ActionTarget.NEW_ASSET.getName().equals(actionTarget.getActionTargetName())) ||
                                (ActionTarget.ANY_ELEMENT.getName().equals(actionTarget.getActionTargetName()))) &&
                        (propertyHelper.isTypeOf(actionTarget.getTargetElement(), OpenMetadataType.OPEN_METADATA_ROOT.typeName)))
                {
                    elements.add(actionTarget.getTargetElement());
                }
            }
        }

        return elements;
    }


    /**
     * Return the zones that protect an element beneath an action target from a cascaded change.  They come from
     * the protectedZones request parameter, then the configuration property of the same name, and are the
     * quarantine zone if neither is set.  A protected zone that is one of the zones being published protects
     * nothing, since the element is being moved into it.
     *
     * @param publishZones zones being published
     * @return list of zone names (may be empty)
     */
    private List<String> getProtectedZones(List<String> publishZones)
    {
        final String propertyName = ZonePublisherRequestParameter.PROTECTED_ZONES.getName();

        Map<String, String> requestParameters       = governanceContext.getRequestParameters();
        Map<String, Object> configurationProperties = connectionBean.getConfigurationProperties();

        List<String> suppliedZones = null;

        if ((requestParameters != null) && (requestParameters.get(propertyName) != null))
        {
            suppliedZones = getArrayValue(requestParameters.get(propertyName));
        }
        else if ((configurationProperties != null) && (configurationProperties.get(propertyName) != null))
        {
            suppliedZones = getArrayValue(configurationProperties.get(propertyName));
        }
        else
        {
            suppliedZones = List.of(DEFAULT_PROTECTED_ZONE);
        }

        List<String> protectedZones = new ArrayList<>();

        if (suppliedZones != null)
        {
            for (String zone : suppliedZones)
            {
                if ((zone != null) && (! zone.isBlank()) && ((publishZones == null) || (! publishZones.contains(zone))))
                {
                    protectedZones.add(zone);
                }
            }
        }

        return protectedZones;
    }


    /**
     * Make the zones of the elements beneath the starting element the same as the zones just given to it.
     * The folders and files in a folder, and the members of a collection, are followed all the way down.  An
     * element in a protected zone is left alone, along with everything beneath it.
     *
     * @param startingElement element whose zones have just been changed
     * @param publishZones new zones - null to remove the zones
     * @param protectedZones zones that stop the change
     * @param cascadeResults what has been done so far
     * @throws InvalidParameterException a problem with a parameter
     * @throws PropertyServerException a problem in the metadata store
     * @throws UserNotAuthorizedException the service is not allowed to make the change
     */
    private void cascadeZones(OpenMetadataElement startingElement,
                              List<String>        publishZones,
                              List<String>        protectedZones,
                              CascadeResults      cascadeResults) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        OpenMetadataStore store = governanceContext.getOpenMetadataStore();

        Deque<String> parentGUIDs = new ArrayDeque<>();

        cascadeResults.visitedGUIDs.add(startingElement.getElementGUID());
        parentGUIDs.add(startingElement.getElementGUID());

        while (! parentGUIDs.isEmpty())
        {
            String parentGUID = parentGUIDs.remove();

            for (String relationshipTypeName : CASCADE_RELATIONSHIP_TYPE_NAMES)
            {
                for (OpenMetadataElement child : this.getChildren(store, parentGUID, relationshipTypeName))
                {
                    if (! cascadeResults.visitedGUIDs.add(child.getElementGUID()))
                    {
                        continue;
                    }

                    List<String> currentZones = this.getZones(child);

                    if (this.inProtectedZone(currentZones, protectedZones))
                    {
                        cascadeResults.protectedGUIDs.add(child.getElementGUID());
                        continue;
                    }

                    if (this.sameZones(currentZones, publishZones))
                    {
                        cascadeResults.unchangedCount++;
                    }
                    else if (publishZones == null)
                    {
                        store.declassifyMetadataElementInStore(child.getElementGUID(),
                                                               OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                                               store.getMetadataSourceOptions());

                        cascadeResults.changedGUIDs.add(child.getElementGUID());
                    }
                    else
                    {
                        store.classifyMetadataElementInStore(child.getElementGUID(),
                                                             OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName,
                                                             store.getMetadataSourceOptions(),
                                                             new NewElementProperties(this.getZoneProperties(publishZones)));

                        cascadeResults.changedGUIDs.add(child.getElementGUID());
                    }

                    parentGUIDs.add(child.getElementGUID());
                }
            }
        }
    }


    /**
     * Return the elements at end 2 of the relationships of a particular type that start at the parent.
     *
     * @param store open metadata store
     * @param parentGUID unique identifier of the element at end 1
     * @param relationshipTypeName type of relationship to follow
     * @return list of elements (may be empty)
     * @throws InvalidParameterException a problem with a parameter
     * @throws PropertyServerException a problem in the metadata store
     * @throws UserNotAuthorizedException the service is not allowed to read the elements
     */
    private List<OpenMetadataElement> getChildren(OpenMetadataStore store,
                                                  String            parentGUID,
                                                  String            relationshipTypeName) throws InvalidParameterException,
                                                                                                 PropertyServerException,
                                                                                                 UserNotAuthorizedException
    {
        List<OpenMetadataElement> children = new ArrayList<>();

        int pageSize  = (governanceContext.getMaxPageSize() > 0) ? governanceContext.getMaxPageSize() : DEFAULT_PAGE_SIZE;
        int startFrom = 0;

        while (true)
        {
            RelatedMetadataElementList relatedElements = store.getRelatedMetadataElements(parentGUID, 1, relationshipTypeName, startFrom, pageSize);

            if ((relatedElements == null) || (relatedElements.getElementList() == null) || (relatedElements.getElementList().isEmpty()))
            {
                return children;
            }

            for (RelatedMetadataElement relatedElement : relatedElements.getElementList())
            {
                if ((relatedElement != null) && (relatedElement.getElement() != null))
                {
                    children.add(relatedElement.getElement());
                }
            }

            if (relatedElements.getElementList().size() < pageSize)
            {
                return children;
            }

            startFrom = startFrom + pageSize;
        }
    }


    /**
     * Return the zones that an element is in.
     *
     * @param element element to query
     * @return list of zones or null
     */
    private List<String> getZones(OpenMetadataElement element)
    {
        final String methodName = "getZones";

        AttachedClassification zoneMembership = propertyHelper.getClassification(element, OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName);

        if (zoneMembership != null)
        {
            List<String> zones = propertyHelper.getStringArrayProperty(governanceServiceName,
                                                                       OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                       zoneMembership.getClassificationProperties(),
                                                                       methodName);

            if ((zones != null) && (! zones.isEmpty()))
            {
                return zones;
            }
        }

        return null;
    }


    /**
     * Is the element in one of the protected zones?
     *
     * @param currentZones zones of the element
     * @param protectedZones zones that stop a cascaded change
     * @return boolean
     */
    private boolean inProtectedZone(List<String> currentZones,
                                    List<String> protectedZones)
    {
        if (currentZones != null)
        {
            for (String zone : currentZones)
            {
                if (protectedZones.contains(zone))
                {
                    return true;
                }
            }
        }

        return false;
    }


    /**
     * Are these the same zones, whatever order they are in?
     *
     * @param currentZones zones of the element
     * @param publishZones zones to set
     * @return boolean
     */
    private boolean sameZones(List<String> currentZones,
                              List<String> publishZones)
    {
        if ((currentZones == null) || (publishZones == null))
        {
            return (currentZones == null) && (publishZones == null);
        }

        return (currentZones.size() == publishZones.size()) && (currentZones.containsAll(publishZones)) && (publishZones.containsAll(currentZones));
    }


    /**
     * Add the zones that an element is in to the list of previous zones.
     *
     * @param element element whose zones are about to change
     * @param previousZones zones found so far
     */
    private void addPreviousZones(OpenMetadataElement element,
                                  List<String>        previousZones)
    {
        List<String> zones = this.getZones(element);

        if (zones != null)
        {
            for (String zone : zones)
            {
                if ((zone != null) && (! previousZones.contains(zone)))
                {
                    previousZones.add(zone);
                }
            }
        }
    }


    /**
     * Return the request parameter that tells the steps that follow which zones the assets were in before
     * this service changed them.  When the assets were in no zones, the parameter is only passed on if it
     * is needed to replace a value from an earlier step.
     *
     * @param zonesChanged did this service change the zones of any element?
     * @param previousZones the zones that the elements were in
     * @return new request parameters or null
     */
    private Map<String, String> getPreviousZonesParameter(boolean      zonesChanged,
                                                          List<String> previousZones)
    {
        final String parameterName = ZonePublisherRequestParameter.PREVIOUS_ZONES.getName();

        if (! zonesChanged)
        {
            return null;
        }

        if ((previousZones.isEmpty()) &&
            ((governanceContext.getRequestParameters() == null) || (! governanceContext.getRequestParameters().containsKey(parameterName))))
        {
            return null;
        }

        Map<String, String> newRequestParameters = new HashMap<>();

        newRequestParameters.put(parameterName, String.join(",", previousZones));

        return newRequestParameters;
    }


    /**
     * What a cascade has done.
     */
    private static class CascadeResults
    {
        private final Set<String>  visitedGUIDs   = new HashSet<>();
        private final List<String> changedGUIDs   = new ArrayList<>();
        private final List<String> protectedGUIDs = new ArrayList<>();
        private int                unchangedCount = 0;
    }


    /**
     * Return the new zones in a property.
     *
     * @param publishZones zones to set
     * @return element properties for the AssetZoneMembership classification
     */
    private ElementProperties getZoneProperties(List<String> publishZones)
    {
        return propertyHelper.addStringArrayProperty(null, OpenMetadataProperty.ZONE_MEMBERSHIP.name, publishZones);
    }


    /**
     * Record that the service failed, so that a governance action process can follow the failure guard.
     *
     * @param error the exception that stopped the service
     */
    private void recordFailure(Exception error)
    {
        try
        {
            List<String> outputGuards = new ArrayList<>();

            outputGuards.add(ZonePublisherGuard.ZONE_PUBLISHING_FAILED.getName());

            governanceContext.recordCompletionStatus(ZonePublisherGuard.ZONE_PUBLISHING_FAILED.getCompletionStatus(),
                                                     outputGuards,
                                                     null,
                                                     null,
                                                     error.getMessage());
        }
        catch (Exception recordError)
        {
            /*
             * The exception from the service is more important, and is thrown by the caller.
             */
        }
    }
}
