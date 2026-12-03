/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.connectorcontext;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ActivityStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ContentStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeploymentStatus;
import org.odpi.openmetadata.frameworks.openmetadata.properties.actors.AssignmentScopeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.actions.ActionTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.ImpactedResourceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.ReportDependencyProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.ReportOriginatorProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.ReportSubjectProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.ReportTypeInstanceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.collections.ReportRunOfProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementOriginCategory;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.InvalidParameterException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.PropertyServerException;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.UserNotAuthorizedException;
import org.odpi.openmetadata.frameworks.openmetadata.handlers.AssetHandler;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.AssetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataSetContentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.apis.APIEndpointProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.FolderHierarchyProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.LinkedFileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.NestedFileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.infrastructure.HostClusterMemberProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.infrastructure.DeployedOnProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.ProcessHierarchyProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.actions.ActionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.connectors.CatalogTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwarecapabilities.SupportedSoftwareCapabilityProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.*;

import java.util.List;
import java.util.Map;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.topics.AssociatedLogProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.SampleDataProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.ProcessPortProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.ArchiveContentsProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.LinkedMediaProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.ResourcePermissionsProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.SecretsCollectionSecurityListProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.UserAccountProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.AuditLogProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.LineageLogProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.MeteringLogProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.SecurityLogProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.ExceptionBacklogProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.LogAnalysisProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.apis.ListenerInterfaceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.apis.PublisherInterfaceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.apis.RequestResponseInterfaceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.DataAssetEncodingProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.operatingplatforms.CloudPlatformProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.operatingplatforms.CloudProviderProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.operatingplatforms.CloudTenantProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.UserAccountProfileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.PortDelegationProperties;

/**
 * Provides services for connectors to work with Asset objects: Data Assets, Processes and Infrastructure.
 */
public class AssetClient extends ConnectorContextClientBase
{
    private final AssetHandler   assetHandler;


    /**
     * Constructor for connector context client.
     *
     * @param parentContext connector's context
     * @param localServerName local server where this client is running - used for error handling
     * @param localServiceName local service that his connector is hosted by - used for error handling
     * @param connectorUserId the userId to use with all requests for open metadata
     * @param connectorGUID the unique identifier that represents this connector in open metadata
     * @param externalSourceGUID unique identifier of the software server capability for the source of metadata
     * @param externalSourceName unique name of the software server capability for the source of metadata
     * @param openMetadataClient client to access the open metadata store
     * @param auditLog logging destination
     * @param maxPageSize max number of elements that can be returned on a query
     */
    public AssetClient(ConnectorContextBase     parentContext,
                       String                   localServerName,
                       String                   localServiceName,
                       String                   connectorUserId,
                       String                   connectorGUID,
                       String                   externalSourceGUID,
                       String                   externalSourceName,
                       OpenMetadataClient       openMetadataClient,
                       AuditLog                 auditLog,
                       int                      maxPageSize)
    {
        super(parentContext, localServerName, localServiceName, connectorUserId, connectorGUID, externalSourceGUID, externalSourceName, auditLog, maxPageSize);

        this.assetHandler = new AssetHandler(localServerName, auditLog, localServiceName, openMetadataClient);
    }


    /**
     * Copy/clone constructor.
     *
     * @param template client to copy
     * @param specificTypeName type name override
     */
    public AssetClient(AssetClient template,
                       String      specificTypeName)
    {
        super(template);

        this.assetHandler = new AssetHandler(template.assetHandler, specificTypeName);
    }


    /**
     * Create a new asset.
     *
     * @param newElementOptions details of the element to create
     * @param initialClassifications map of classification names to classification properties to include in the entity creation request
     * @param properties                   properties for the new element.
     * @param parentRelationshipProperties properties to include in parent relationship
     * @return unique identifier of the newly created element
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String createAsset(NewElementOptions                     newElementOptions,
                              Map<String, ClassificationProperties> initialClassifications,
                              AssetProperties                       properties,
                              RelationshipProperties                parentRelationshipProperties) throws InvalidParameterException,
                                                                                                         PropertyServerException,
                                                                                                         UserNotAuthorizedException
    {
        String assetGUID = assetHandler.createAsset(connectorUserId, newElementOptions, initialClassifications, properties, parentRelationshipProperties);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementCreation(assetGUID);
        }

        return assetGUID;
    }


    /**
     * Create a new action and link it to the supplied role and targets (if applicable).
     *
     * @param originatorGUID            optional originator element (such as a person or Governance Service)
     * @param actionSponsorGUID         optional element that maintains the action on their list
     * @param assignToActorGUID         optional actor to assign the action to
     * @param anchorOptions             how should the new action be anchored?
     * @param initialClassifications    map of classifications to add to the new action
     * @param newActionTargets optional list of elements that the action is to target
     * @param properties                properties of the  action
     * @return unique identifier of the action
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public String createAction(Map<String, ClassificationProperties> initialClassifications,
                               ActionProperties                      properties,
                               String                                originatorGUID,
                               String                                actionSponsorGUID,
                               String                                assignToActorGUID,
                               AnchorOptions                         anchorOptions,
                               List<NewActionTarget>                 newActionTargets) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        return assetHandler.createAction(connectorUserId, initialClassifications, properties, originatorGUID, actionSponsorGUID, assignToActorGUID, anchorOptions, newActionTargets);
    }


    /**
     * Create a new metadata element to represent an asset using an existing element as a template.
     * The template defines additional classifications and relationships that should be added to the new asset.
     *
     * @param templateOptions details of the element to create
     * @param templateGUID the unique identifier of the existing element to copy
     * @param replacementProperties properties of the new metadata element.  These override the template values
     * @param replacementClassifications map of classification names to classification properties to include in the entity creation request. These override the template values.
     * @param placeholderProperties property name-to-property value map to replace any placeholder values in the
     *                              template element - and their anchored elements, which are also copied as part of this operation.
     * @param parentRelationshipProperties properties to include in parent relationship
     * @return unique identifier of the new metadata element
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public String createAssetFromTemplate(TemplateOptions                       templateOptions,
                                          String                                templateGUID,
                                          EntityProperties                      replacementProperties,
                                          Map<String, ClassificationProperties> replacementClassifications,
                                          Map<String, String>                   placeholderProperties,
                                          RelationshipProperties                parentRelationshipProperties) throws InvalidParameterException,
                                                                                                                     UserNotAuthorizedException,
                                                                                                                     PropertyServerException
    {
        String assetGUID = assetHandler.createAssetFromTemplate(connectorUserId, templateOptions, templateGUID, replacementProperties, replacementClassifications, placeholderProperties, parentRelationshipProperties);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementCreation(assetGUID);
        }

        return assetGUID;
    }


    /**
     * Retrieve the metadata source's unique identifier (GUID) or if it is not defined, create the software server capability
     * for this service.
     *
     * @param metadataSourceQualifiedName unique name of the software capability that represents this integration service
     * @param ownerGUID unique identifier of the owner of the metadata collection
     * @param ownerName name of owner from config
     * @param ownerUserId userId for the owner
     *
     * @return unique identifier of the metadata source
     *
     * @throws InvalidParameterException one of the parameters passed (probably on initialize) is invalid
     * @throws UserNotAuthorizedException the integration daemon's userId does not have access to the partner OMAS
     * @throws PropertyServerException a problem in the remote server running the partner OMAS
     */
    public String setUpMetadataSource(String                metadataSourceQualifiedName,
                                      String                ownerGUID,
                                      String                ownerName,
                                      String                ownerUserId,
                                      ElementOriginCategory originCategory) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        return assetHandler.setUpMetadataSource(connectorUserId, metadataSourceQualifiedName, ownerGUID, ownerName, ownerUserId, originCategory);
    }


    /**
     * Update the properties of an asset.
     *
     * @param assetGUID       unique identifier of the asset (returned from create)
     * @param updateOptions provides a structure for the additional options when updating an element.
     * @param properties             properties for the element.
     * @return boolean - true if an update occurred
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public boolean updateAsset(String          assetGUID,
                               UpdateOptions   updateOptions,
                               AssetProperties properties) throws InvalidParameterException,
                                                                  PropertyServerException,
                                                                  UserNotAuthorizedException
    {
        boolean updateOccurred = assetHandler.updateAsset(connectorUserId, assetGUID, updateOptions, properties);

        if ((updateOccurred) && (parentContext.getActivityReportWriter() != null))
        {
            parentContext.getActivityReportWriter().reportElementUpdate(assetGUID);
        }

        return updateOccurred;
    }



    /*
     * Reports
     */

    /**
     * Create a relationship that identifies the originator of a report.
     *
     * @param originatorGUID       unique identifier of the originator
     * @param reportGUID           unique identifier of the report
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkReportOriginator(String                     originatorGUID,
                                     String                     reportGUID,
                                     MakeAnchorOptions          makeAnchorOptions,
                                     ReportOriginatorProperties relationshipProperties) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        assetHandler.linkReportOriginator(connectorUserId, originatorGUID, reportGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Remove a ReportOriginator relationship.
     *
     * @param originatorGUID       unique identifier of the originator
     * @param reportGUID           unique identifier of the report
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void unlinkReportOriginator(String        originatorGUID,
                                       String        reportGUID,
                                       DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        assetHandler.unlinkReportOriginator(connectorUserId, originatorGUID, reportGUID, deleteOptions);
    }


    /**
     * Create a relationship that identifies the prior publishing of a report.
     *
     * @param priorReportGUID       unique identifier of the earlier report
     * @param reportGUID           unique identifier of the new report
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkReportDependency(String                     priorReportGUID,
                                     String                     reportGUID,
                                     MakeAnchorOptions          makeAnchorOptions,
                                     ReportDependencyProperties relationshipProperties) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        assetHandler.linkReportDependency(connectorUserId, priorReportGUID, reportGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Remove a ReportDependency relationship.
     *
     * @param priorReportGUID       unique identifier of the prior report
     * @param reportGUID           unique identifier of the new report
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void unlinkReportDependency(String        priorReportGUID,
                                       String        reportGUID,
                                       DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        assetHandler.unlinkReportDependency(connectorUserId, priorReportGUID, reportGUID, deleteOptions);
    }


    /**
     * Create a relationship that identifies the subject of a report.
     *
     * @param subjectGUID       unique identifier of the subject
     * @param reportGUID           unique identifier of the report
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkReportSubject(String                  subjectGUID,
                                  String                  reportGUID,
                                  MakeAnchorOptions       makeAnchorOptions,
                                  ReportSubjectProperties relationshipProperties) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        assetHandler.linkReportSubject(connectorUserId, subjectGUID, reportGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Remove a ReportSubject relationship.
     *
     * @param subjectGUID       unique identifier of the subject
     * @param reportGUID           unique identifier of the report
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void unlinkReportSubject(String        subjectGUID,
                                    String        reportGUID,
                                    DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                        PropertyServerException,
                                                                        UserNotAuthorizedException
    {
        assetHandler.unlinkReportSubject(connectorUserId, subjectGUID, reportGUID, deleteOptions);
    }


    /**
     * Create a relationship that identifies a resource that is impacted by an incident report.
     *
     * @param resourceGUID           unique identifier of the impacted resource
     * @param incidentReportGUID     unique identifier of the incident report
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkImpactedResource(String                     resourceGUID,
                                     String                     incidentReportGUID,
                                     MakeAnchorOptions          makeAnchorOptions,
                                     ImpactedResourceProperties relationshipProperties) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        assetHandler.linkImpactedResource(connectorUserId, resourceGUID, incidentReportGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Remove an ImpactedResource relationship.
     *
     * @param resourceGUID           unique identifier of the impacted resource
     * @param incidentReportGUID     unique identifier of the incident report
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachImpactedResource(String        resourceGUID,
                                       String        incidentReportGUID,
                                       DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        assetHandler.detachImpactedResource(connectorUserId, resourceGUID, incidentReportGUID, deleteOptions);
    }


    /**
     * Create a relationship that identifies a host as a member of a host cluster.
     *
     * @param hostClusterGUID        unique identifier of the host cluster
     * @param hostGUID               unique identifier of the host that is managed by the cluster
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkHostClusterMember(String                      hostClusterGUID,
                                      String                      hostGUID,
                                      MakeAnchorOptions           makeAnchorOptions,
                                      HostClusterMemberProperties relationshipProperties) throws InvalidParameterException,
                                                                                                 PropertyServerException,
                                                                                                 UserNotAuthorizedException
    {
        assetHandler.linkHostClusterMember(connectorUserId, hostClusterGUID, hostGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Remove a HostClusterMember relationship.
     *
     * @param hostClusterGUID        unique identifier of the host cluster
     * @param hostGUID               unique identifier of the host that was managed by the cluster
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachHostClusterMember(String        hostClusterGUID,
                                        String        hostGUID,
                                        DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                            PropertyServerException,
                                                                            UserNotAuthorizedException
    {
        assetHandler.detachHostClusterMember(connectorUserId, hostClusterGUID, hostGUID, deleteOptions);
    }


    /*
     * IT Assets and Software capabilities
     */


    /**
     * Create a relationship that represents the deployment of an IT infrastructure asset to a specific deployment destination (another asset).
     *
     * @param assetGUID       unique identifier of the asset
     * @param destinationGUID           unique identifier of the destination asset
     * @param metadataSourceOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void deployITAsset(String                assetGUID,
                              String                destinationGUID,
                              MakeAnchorOptions     metadataSourceOptions,
                              DeployedOnProperties  relationshipProperties) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        assetHandler.deployITAsset(connectorUserId, assetGUID, destinationGUID, metadataSourceOptions, relationshipProperties);
    }


    /**
     * Remove a DeployedOn relationship.
     *
     * @param assetGUID       unique identifier of the asset
     * @param destinationGUID           unique identifier of the destination asset
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void unDeployITAsset(String        assetGUID,
                                String        destinationGUID,
                                DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                    PropertyServerException,
                                                                    UserNotAuthorizedException
    {
        assetHandler.unDeployITAsset(connectorUserId, assetGUID, destinationGUID, deleteOptions);
    }


    /**
     * Create a relationship that links a software capability to an infrastructure asset like a software server.
     *
     * @param assetGUID       unique identifier of the asset
     * @param capabilityGUID           unique identifier of the destination asset
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkSoftwareCapability(String                                assetGUID,
                                       String                                capabilityGUID,
                                       MakeAnchorOptions                     makeAnchorOptions,
                                       SupportedSoftwareCapabilityProperties relationshipProperties) throws InvalidParameterException,
                                                                                                            PropertyServerException,
                                                                                                            UserNotAuthorizedException
    {
        assetHandler.linkSoftwareCapability(connectorUserId, assetGUID, capabilityGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Remove a relationship that links a software capability to an infrastructure asset like a software server.
     *
     * @param assetGUID       unique identifier of the asset
     * @param capabilityGUID           unique identifier of the destination asset
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachSoftwareCapability(String        assetGUID,
                                         String        capabilityGUID,
                                         DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        assetHandler.detachSoftwareCapability(connectorUserId, assetGUID, capabilityGUID, deleteOptions);
    }


    /**
     * Attach a data set to another asset (typically a data store) that is supplying the data.
     *
     * @param dataSetGUID          unique identifier of the first person profile
     * @param dataContentAssetGUID          unique identifier of the second person profile
     * @param metadataSourceOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @return unique identifier of the new relationship
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String linkDataSetContent(String                   dataSetGUID,
                                   String                   dataContentAssetGUID,
                                   MakeAnchorOptions        metadataSourceOptions,
                                   DataSetContentProperties relationshipProperties) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        return assetHandler.linkDataSetContent(connectorUserId, dataSetGUID, dataContentAssetGUID, metadataSourceOptions, relationshipProperties);
    }


    /**
     * Detach a data set from another asset that was supplying the data and is no more.  Every DataSetContent
     * relationship between the two elements is removed.
     *
     * @param dataSetGUID          unique identifier of the first person profile
     * @param dataContentAssetGUID          unique identifier of the second person profile
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachDataSetContent(String        dataSetGUID,
                                     String        dataContentAssetGUID,
                                     DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                         PropertyServerException,
                                                                         UserNotAuthorizedException
    {
        assetHandler.detachDataSetContent(connectorUserId, dataSetGUID, dataContentAssetGUID, deleteOptions);
    }


    /**
     * Update the properties of one DataSetContent relationship.
     *
     * @param relationshipGUID       unique identifier of the relationship
     * @param updateOptions          options for the request
     * @param relationshipProperties properties of the relationship
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void updateDataSetContent(String                   relationshipGUID,
                                     UpdateOptions            updateOptions,
                                     DataSetContentProperties relationshipProperties) throws InvalidParameterException,
                                                                                             PropertyServerException,
                                                                                             UserNotAuthorizedException
    {
        assetHandler.updateDataSetContent(connectorUserId, relationshipGUID, updateOptions, relationshipProperties);
    }


    /**
     * Remove one DataSetContent relationship, leaving any others between the same elements in place.
     *
     * @param relationshipGUID unique identifier of the relationship
     * @param deleteOptions    options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachDataSetContentRelationship(String        relationshipGUID,
                                                 DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        assetHandler.detachDataSetContentRelationship(connectorUserId, relationshipGUID, deleteOptions);
    }


    /**
     * Attach an API to an endpoint
     *
     * @param deployedAPIGUID          unique identifier of the super team
     * @param endpointGUID            unique identifier of the subteam
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkAPIEndpoint(String                deployedAPIGUID,
                                String                endpointGUID,
                                MakeAnchorOptions     makeAnchorOptions,
                                APIEndpointProperties relationshipProperties) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        assetHandler.linkAPIEndpoint(connectorUserId, deployedAPIGUID, endpointGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach an API from an endpoint
     *
     * @param deployedAPIGUID          unique identifier of the API
     * @param endpointGUID            unique identifier of the endpoint
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachAPIEndpoint(String        deployedAPIGUID,
                                  String        endpointGUID,
                                  DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                      PropertyServerException,
                                                                      UserNotAuthorizedException
    {
        assetHandler.detachAPIEndpoint(connectorUserId, deployedAPIGUID, endpointGUID, deleteOptions);
    }


    /**
     * Attach a child process to its parent.
     *
     * @param parentProcessGUID       unique identifier of the parent process
     * @param childProcessGUID            unique identifier of the child process
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkProcessHierarchy(String                     parentProcessGUID,
                                     String                     childProcessGUID,
                                     MakeAnchorOptions          makeAnchorOptions,
                                     ProcessHierarchyProperties relationshipProperties) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        assetHandler.linkProcessHierarchy(connectorUserId, parentProcessGUID, childProcessGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a child process from its parent.
     *
     * @param parentProcessGUID              unique identifier of the parent process
     * @param childProcessGUID          unique identifier of the child process
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachProcessHierarchy(String        parentProcessGUID,
                                       String        childProcessGUID,
                                       DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        assetHandler.detachProcessHierarchy(connectorUserId, parentProcessGUID, childProcessGUID, deleteOptions);
    }


    /**
     * Attach a file to a folder.
     *
     * @param folderGUID               unique identifier of the folder
     * @param fileGUID         unique identifier of the associated file
     * @param metadataSourceOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkNestedFiles(String                folderGUID,
                                String                fileGUID,
                                MakeAnchorOptions     metadataSourceOptions,
                                NestedFileProperties relationshipProperties) throws InvalidParameterException,
                                                                                    PropertyServerException,
                                                                                    UserNotAuthorizedException
    {
        assetHandler.linkNestedFiles(connectorUserId, folderGUID, fileGUID, metadataSourceOptions, relationshipProperties);
    }


    /**
     * Detach a file from its folder.
     *
     * @param folderGUID               unique identifier of the folder
     * @param fileGUID         unique identifier of the associated file
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachNestedFile(String        folderGUID,
                                 String        fileGUID,
                                 DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        assetHandler.detachNestedFile(connectorUserId, folderGUID, fileGUID, deleteOptions);
    }



    /**
     * Attach a file to a folder.
     *
     * @param folderGUID               unique identifier of the folder
     * @param fileGUID         unique identifier of the associated file
     * @param metadataSourceOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkLinkedFiles(String                folderGUID,
                                String                fileGUID,
                                MakeAnchorOptions     metadataSourceOptions,
                                LinkedFileProperties  relationshipProperties) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        assetHandler.linkLinkedFiles(connectorUserId, folderGUID, fileGUID, metadataSourceOptions, relationshipProperties);
    }


    /**
     * Detach a file from its folder.
     *
     * @param folderGUID               unique identifier of the folder
     * @param fileGUID         unique identifier of the associated file
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachLinkedFile(String        folderGUID,
                                 String        fileGUID,
                                 DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        assetHandler.detachLinkedFile(connectorUserId, folderGUID, fileGUID, deleteOptions);
    }


    /**
     * Attach folders in a hierarchy.
     *
     * @param parentFolderGUID               unique identifier of the parent folder
     * @param childFolderGUID         unique identifier of the associated child folder
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkFolderHierarchy(String                    parentFolderGUID,
                                    String                    childFolderGUID,
                                    MakeAnchorOptions         makeAnchorOptions,
                                    FolderHierarchyProperties relationshipProperties) throws InvalidParameterException,
                                                                                             PropertyServerException,
                                                                                             UserNotAuthorizedException
    {
        assetHandler.linkFolderHierarchy(connectorUserId, parentFolderGUID, childFolderGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a child folder from its parent.
     *
     * @param parentFolderGUID               unique identifier of the parent folder
     * @param childFolderGUID         unique identifier of the associated child folder
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachFolderHierarchy(String        parentFolderGUID,
                                      String        childFolderGUID,
                                      DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                          PropertyServerException,
                                                                          UserNotAuthorizedException
    {
        assetHandler.detachFolderHierarchy(connectorUserId, parentFolderGUID, childFolderGUID, deleteOptions);
    }




    /**
     * Add an element to an action's workload.
     *
     * @param actionGUID        unique identifier of the integration connector.
     * @param makeAnchorOptions options to control access to open metadata
     * @param actionTargetProperties  properties describing the relationship characteristics.
     * @param elementGUID           unique identifier of the target element.
     * @return relationship GUID
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem updating information in the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String addActionTarget(String                 actionGUID,
                                  String                 elementGUID,
                                  MakeAnchorOptions      makeAnchorOptions,
                                  ActionTargetProperties actionTargetProperties) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        return assetHandler.addActionTarget(connectorUserId, actionGUID, elementGUID, makeAnchorOptions, actionTargetProperties);
    }


    /**
     * Update the properties associated with an Action Target.
     *
     * @param actionTargetGUID       unique identifier of the action target relationship
     * @param updateOptions provides a structure for the additional options when updating an element.
     * @param actionTargetProperties properties to change
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public void updateActionTargetProperties(String                 actionTargetGUID,
                                             UpdateOptions          updateOptions,
                                             ActionTargetProperties actionTargetProperties) throws InvalidParameterException,
                                                                                                   PropertyServerException,
                                                                                                   UserNotAuthorizedException
    {
        assetHandler.updateActionTargetProperties(connectorUserId, actionTargetGUID, updateOptions, actionTargetProperties);
    }


    /**
     * Retrieve a specific action target associated with an action.
     *
     * @param relationshipGUID unique identifier of the relationship.
     * @param getOptions options to control the retrieve
     *
     * @return details of the integration connector and the elements it is to catalog
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the integration connector definition.
     */
    public OpenMetadataRelationship getActionTarget(String     relationshipGUID,
                                                    GetOptions getOptions) throws InvalidParameterException,
                                                                                  UserNotAuthorizedException,
                                                                                  PropertyServerException
    {
        return assetHandler.getActionTarget(connectorUserId, relationshipGUID, getOptions);
    }


    /**
     * Return a list of elements that are target elements for an action.
     *
     * @param actionGUID unique identifier of the integration connector.
     * @param queryOptions   options for query
     * @return list of member details
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getActionTargets(String               actionGUID,
                                                          List<ActivityStatus> activityStatusList,
                                                          QueryOptions         queryOptions) throws InvalidParameterException,
                                                                                                    PropertyServerException,
                                                                                                    UserNotAuthorizedException
    {
        return assetHandler.getActionTargets(connectorUserId, actionGUID, activityStatusList, queryOptions);
    }


    /**
     * Retrieve the actions that are chained from an action target element.
     *
     * @param elementGUID unique identifier of the element to start with
     * @param activityStatusList  optional activity status list
     * @param queryOptions           multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getActionsForActionTarget(String               elementGUID,
                                                                   List<ActivityStatus> activityStatusList,
                                                                   QueryOptions         queryOptions) throws InvalidParameterException,
                                                                                                             PropertyServerException,
                                                                                                             UserNotAuthorizedException
    {
        return assetHandler.getActionsForActionTarget(connectorUserId, elementGUID, activityStatusList, queryOptions);
    }


    /**
     * Assign an action to an actor.
     *
     * @param actionGUID  unique identifier of the action
     * @param actorGUID actor to assign the action to
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties the properties of the relationship
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public void assignAction(String                    actionGUID,
                             String                    actorGUID,
                             MakeAnchorOptions         makeAnchorOptions,
                             AssignmentScopeProperties relationshipProperties) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        assetHandler.assignAction(connectorUserId, actionGUID, actorGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Assign an action to a new actor - removing all other assignees.
     *
     * @param actionGUID  unique identifier of the action
     * @param actorGUID actor to assign the action to
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties the properties of the relationship
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public void reassignAction(String                    actionGUID,
                               String                    actorGUID,
                               MakeAnchorOptions         makeAnchorOptions,
                               AssignmentScopeProperties relationshipProperties) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        assetHandler.reassignAction(connectorUserId, actionGUID, actorGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Remove an action from an actor.
     *
     * @param actionGUID  unique identifier of the action
     * @param actorGUID actor to assign the action to
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public void unassignAction(String        actionGUID,
                               String        actorGUID,
                               DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                   PropertyServerException,
                                                                   UserNotAuthorizedException
    {
        assetHandler.unassignAction(connectorUserId, actionGUID, actorGUID, deleteOptions);
    }




    /**
     * Delete a asset.
     *
     * @param assetGUID       unique identifier of the element
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void deleteAsset(String        assetGUID,
                            DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                PropertyServerException,
                                                                UserNotAuthorizedException
    {
        assetHandler.deleteAsset(connectorUserId, assetGUID, deleteOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementDelete(assetGUID);
        }
    }


    /**
     * Returns the list of assets with a particular name.
     *
     * @param name                   name of the element to return - match is full text match in qualifiedName, resourceName or displayName
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getAssetsByName(String       name,
                                                         QueryOptions queryOptions) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        return assetHandler.getAssetsByName(connectorUserId, name, queryOptions);
    }


    /**
     * Returns the list of assets with a particular deployedImplementationType.
     *
     * @param name                   deployedImplementationType of the element to return - match is full text match
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getAssetsByDeployedImplementationType(String       name,
                                                                               QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                                 PropertyServerException,
                                                                                                                 UserNotAuthorizedException
    {
        return assetHandler.getAssetsByDeployedImplementationType(connectorUserId, name, queryOptions);
    }


    /**
     * Return a list of assets with the requested name.  The name must match exactly.
     *
     * @param metadataCollectionId unique identifier of the metadata collection to search for
     * @param queryOptions options to control the query
     *
     * @return list of unique identifiers of assets with matching name.
     *
     * @throws InvalidParameterException the name is invalid
     * @throws PropertyServerException a problem in the property server
     * @throws UserNotAuthorizedException the user does not have access to the properties
     */
    public List<OpenMetadataRootElement> getAssetsByMetadataCollectionId(String       metadataCollectionId,
                                                                         QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                           PropertyServerException,
                                                                                                           UserNotAuthorizedException
    {
        return assetHandler.getAssetsByMetadataCollectionId(connectorUserId, metadataCollectionId, queryOptions);
    }


    /**
     * Retrieve the actions that are chained off a sponsor's element.
     *
     * @param sponsorGUID unique identifier of the element to start with
     * @param activityStatusList  optional activity status list
     * @param queryOptions           multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getActionsForSponsor(String               sponsorGUID,
                                                              List<ActivityStatus> activityStatusList,
                                                              QueryOptions         queryOptions) throws InvalidParameterException,
                                                                                                        PropertyServerException,
                                                                                                        UserNotAuthorizedException
    {
        return assetHandler.getActionsForSponsor(connectorUserId, sponsorGUID, activityStatusList, queryOptions);
    }


    /**
     * Retrieve the actions that are chained off a sponsor's element.
     *
     * @param requesterGUID unique identifier of the element to start with
     * @param activityStatusList  optional activity status list
     * @param queryOptions           multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getActionsFromRequester(String               requesterGUID,
                                                                 List<ActivityStatus> activityStatusList,
                                                                 QueryOptions         queryOptions) throws InvalidParameterException,
                                                                                                           PropertyServerException,
                                                                                                           UserNotAuthorizedException
    {
        return assetHandler.getActionsFromRequester(connectorUserId, requesterGUID, activityStatusList, queryOptions);
    }


    /**
     * Retrieve the actions for a particular actor.
     *
     * @param actorGUID  unique identifier of the role
     * @param activityStatusList optional activity status list
     * @param requestedQueryOptions           multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getAssignedActions(String               actorGUID,
                                                            List<ActivityStatus> activityStatusList,
                                                            QueryOptions         requestedQueryOptions) throws InvalidParameterException,
                                                                                                               PropertyServerException,
                                                                                                               UserNotAuthorizedException
    {
        return assetHandler.getAssignedActions(connectorUserId, actorGUID, activityStatusList, requestedQueryOptions);
    }


    /**
     * Retrieve the Processes that match the search string.
     *
     * @param searchString string to search for
     * @param activityStatus   optional status list
     * @param suppliedSearchOptions           multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> findProcesses(String               searchString,
                                                       List<ActivityStatus> activityStatus,
                                                       SearchOptions        suppliedSearchOptions) throws InvalidParameterException,
                                                                                                          PropertyServerException,
                                                                                                          UserNotAuthorizedException
    {
        return assetHandler.findProcesses(connectorUserId, searchString, activityStatus, suppliedSearchOptions);
    }


    /**
     * Retrieve the processes that match the category name and status.
     *
     * @param category   type to search for
     * @param activityStatus optional status list
     * @param suppliedQueryOptions multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getProcessesByCategory(String               category,
                                                                List<ActivityStatus> activityStatus,
                                                                QueryOptions         suppliedQueryOptions) throws InvalidParameterException,
                                                                                                                  PropertyServerException,
                                                                                                                  UserNotAuthorizedException
    {
        return assetHandler.getProcessesByCategory(connectorUserId, category, activityStatus, suppliedQueryOptions);
    }


    /**
     * Retrieve the data assets that match the search string and optional content status.
     *
     * @param searchString string to search for
     * @param contentStatusList   optional status list
     * @param searchOptions   multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> findDataAssets(String              searchString,
                                                        List<ContentStatus> contentStatusList,
                                                        SearchOptions       searchOptions) throws InvalidParameterException,
                                                                                                  PropertyServerException,
                                                                                                  UserNotAuthorizedException
    {
        return assetHandler.findDataAssets(connectorUserId, searchString, contentStatusList, searchOptions);
    }


    /**
     * Retrieve the data sets that match the category name and status.
     *
     * @param category   type to search for
     * @param contentStatusList optional status list
     * @param queryOptions multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getDataAssetsByCategory(String              category,
                                                                 List<ContentStatus> contentStatusList,
                                                                 QueryOptions        queryOptions) throws InvalidParameterException,
                                                                                                          PropertyServerException,
                                                                                                          UserNotAuthorizedException
    {
        return assetHandler.getDataAssetsByCategory(connectorUserId, category, contentStatusList, queryOptions);
    }


    /**
     * Retrieve the data sets that match the search string and optional content status.
     *
     * @param searchString string to search for
     * @param deploymentStatusList   optional status list
     * @param searchOptions   multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> findInfrastructure(String                 searchString,
                                                            List<DeploymentStatus> deploymentStatusList,
                                                            SearchOptions          searchOptions) throws InvalidParameterException,
                                                                                                         PropertyServerException,
                                                                                                         UserNotAuthorizedException
    {
        return assetHandler.findInfrastructure(connectorUserId, searchString, deploymentStatusList, searchOptions);
    }


    /**
     * Retrieve the infrastructure elements that match the category name and status.
     *
     * @param category   type to search for
     * @param deploymentStatusList optional status list
     * @param queryOptions multiple options to control the query
     * @return list of action beans
     * @throws InvalidParameterException  a parameter is invalid
     * @throws PropertyServerException    the server is not available
     * @throws UserNotAuthorizedException the calling user is not authorized to issue the call
     */
    public List<OpenMetadataRootElement> getInfrastructureByCategory(String                 category,
                                                                     List<DeploymentStatus> deploymentStatusList,
                                                                     QueryOptions           queryOptions) throws InvalidParameterException,
                                                                                                                 PropertyServerException,
                                                                                                                 UserNotAuthorizedException
    {
        return assetHandler.getInfrastructureByCategory(connectorUserId, category, deploymentStatusList, queryOptions);
    }


    /**
     * Returns the list of assets deployed on a particular infrastructure destination.
     *
     * @param assetGUID    unique identifier of the starting element
     * @param queryOptions multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getDeployedITAssets(String assetGUID,
                                                             QueryOptions queryOptions) throws InvalidParameterException,
                                                                                               PropertyServerException,
                                                                                               UserNotAuthorizedException
    {
        return assetHandler.getDeployedITAssets(connectorUserId, assetGUID, queryOptions);
    }


    /**
     * Returns the list of elements providing data to the data set.
     *
     * @param dataSetGUID              unique identifier of the starting element
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getDataSetContents(String       dataSetGUID,
                                                            QueryOptions queryOptions) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        return assetHandler.getDataSetContents(connectorUserId, dataSetGUID, queryOptions);
    }


    /**
     * Returns the list of assets providing data to the data set.
     *
     * @param assetGUID              unique identifier of the starting element
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getSupportedDataSets(String       assetGUID,
                                                              QueryOptions queryOptions) throws InvalidParameterException,
                                                                                                PropertyServerException,
                                                                                                UserNotAuthorizedException
    {
        return assetHandler.getSupportedDataSets(connectorUserId, assetGUID, queryOptions);
    }


    /**
     * Returns the list of file assets catalogued under the folder asset.
     *
     * @param folderGUID              unique identifier of the starting element
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getFilesInFolder(String       folderGUID,
                                                          QueryOptions queryOptions) throws InvalidParameterException,
                                                                                            PropertyServerException,
                                                                                            UserNotAuthorizedException
    {
        return assetHandler.getFilesInFolder(connectorUserId, folderGUID, queryOptions);
    }


    /**
     * Returns the list of folder assets catalogued directly under the folder asset.
     *
     * @param folderGUID              unique identifier of the starting element
     * @param queryOptions           multiple options to control the query
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getNestedFolders(String       folderGUID,
                                                          QueryOptions queryOptions) throws InvalidParameterException,
                                                                                            PropertyServerException,
                                                                                            UserNotAuthorizedException
    {
        return assetHandler.getNestedFolders(connectorUserId, folderGUID, queryOptions);
    }



    /**
     * Returns the list of file assets catalogued under the folder asset.
     *
     * @param folderGUID              unique identifier of the starting element
     * @param startFrom paging start point
     * @param pageSize maximum results that can be returned
     * @return a list of elements
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getFilesInFolder(String folderGUID,
                                                          int    startFrom,
                                                          int    pageSize) throws InvalidParameterException,
                                                                                  PropertyServerException,
                                                                                  UserNotAuthorizedException
    {
        return assetHandler.getFilesInFolder(connectorUserId, folderGUID, this.getQueryOptions(startFrom, pageSize));
    }



    /**
     * Return the properties of a specific asset.
     *
     * @param assetGUID       unique identifier of the required element
     * @param getOptions multiple options to control the query
     * @return retrieved properties
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElement getAssetByGUID(String     assetGUID,
                                                  GetOptions getOptions) throws InvalidParameterException,
                                                                                PropertyServerException,
                                                                                UserNotAuthorizedException
    {
        return assetHandler.getAssetByGUID(connectorUserId, assetGUID, getOptions);
    }


    /**
     * Return the properties of a specific governance definition.
     *
     * @param name unique name of the required element
     * @param propertyName name of the property to query (default is qualifiedName)
     * @param getOptions  multiple options to control the query
     * @return retrieved properties
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public OpenMetadataRootElement getAssetByUniqueName(String       name,
                                                        String       propertyName,
                                                        GetOptions   getOptions) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        return assetHandler.getAssetByUniqueName(connectorUserId, name, propertyName, getOptions);
    }


    /**
     * Retrieve the list of assets metadata elements that contain the search string and show which solution components (if any) are attached to it.
     * The returned assets include a list of the components that are associated with it.
     * The search string is treated as a regular expression.
     *
     * @param searchString           string to find in the properties
     * @param searchOptions multiple options to control the query
     * @return list of matching metadata elements
     * @throws InvalidParameterException  one of the parameters is invalid
     * @throws UserNotAuthorizedException the user is not authorized to issue this request
     * @throws PropertyServerException    a problem reported in the open metadata server(s)
     */
    public List<OpenMetadataRootElement> findAssets(String        searchString,
                                                    SearchOptions searchOptions) throws InvalidParameterException,
                                                                                        UserNotAuthorizedException,
                                                                                        PropertyServerException
    {
        return assetHandler.findAssets(connectorUserId, searchString, searchOptions);
    }



    /**
     * Add an element to an integration connector's workload.
     *
     * @param integrationConnectorGUID        unique identifier of the integration connector.
     * @param makeAnchorOptions options to control access to open metadata
     * @param catalogTargetProperties  properties describing the relationship characteristics.
     * @param elementGUID           unique identifier of the target element.
     * @return relationship GUID
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem updating information in the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public String addCatalogTarget(String                  integrationConnectorGUID,
                                   String                  elementGUID,
                                   MakeAnchorOptions       makeAnchorOptions,
                                   CatalogTargetProperties catalogTargetProperties) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        return assetHandler.addCatalogTarget(connectorUserId,
                                             integrationConnectorGUID,
                                             elementGUID,
                                             makeAnchorOptions,
                                             catalogTargetProperties);
    }


    /**
     * Update the properties of a catalog target relationship.
     *
     * @param relationshipGUID     unique identifier of the relationship
     * @param updateOptions        provides a structure for the additional options when updating a relationship.
     * @param catalogTargetProperties properties describing the catalog target processing characteristics.
     */
    public void updateCatalogTarget(String                  relationshipGUID,
                                    UpdateOptions           updateOptions,
                                    CatalogTargetProperties catalogTargetProperties) throws InvalidParameterException,
                                                                                            PropertyServerException,
                                                                                            UserNotAuthorizedException
    {
        assetHandler.updateCatalogTarget(connectorUserId, relationshipGUID, updateOptions, catalogTargetProperties);
    }


    /**
     * Retrieve a specific catalog target associated with an integration connector.
     *
     * @param relationshipGUID unique identifier of the relationship.
     * @param getOptions options to control the retrieve
     *
     * @return details of the integration connector and the elements it is to catalog
     * @throws InvalidParameterException one of the parameters is null or invalid.
     * @throws UserNotAuthorizedException the user is not authorized to issue this request.
     * @throws PropertyServerException problem retrieving the integration connector definition.
     */
    public OpenMetadataRelationship getCatalogTarget(String     relationshipGUID,
                                                     GetOptions getOptions) throws InvalidParameterException,
                                                                                   UserNotAuthorizedException,
                                                                                   PropertyServerException
    {
        return assetHandler.getCatalogTarget(connectorUserId, relationshipGUID, getOptions);
    }


    /**
     * Return a list of elements that are target elements for an integration connector.
     *
     * @param integrationConnectorGUID unique identifier of the integration connector.
     * @param queryOptions   options for query
     * @return list of member details
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public List<OpenMetadataRootElement> getCatalogTargets(String       integrationConnectorGUID,
                                                           QueryOptions queryOptions) throws InvalidParameterException,
                                                                                             PropertyServerException,
                                                                                             UserNotAuthorizedException
    {
        return assetHandler.getCatalogTargets(connectorUserId, integrationConnectorGUID, queryOptions);
    }


    /**
     * Remove an element from an integration connector's workload.
     *
     * @param integrationConnectorGUID unique identifier of the integration connector.
     * @param elementGUID    unique identifier of the element.
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem updating information in the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void removeCatalogTarget(String        integrationConnectorGUID,
                                    String        elementGUID,
                                    DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                        PropertyServerException,
                                                                        UserNotAuthorizedException
    {
        assetHandler.removeCatalogTarget(connectorUserId, integrationConnectorGUID, elementGUID, deleteOptions);
    }


    /**
     * Remove an element from an integration connector's workload.
     *
     * @param relationshipGUID unique identifier of the relationship.
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is invalid.
     * @throws PropertyServerException    a problem updating information in the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void removeCatalogTarget(String        relationshipGUID,
                                    DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                        PropertyServerException,
                                                                        UserNotAuthorizedException
    {
        assetHandler.removeCatalogTarget(connectorUserId, relationshipGUID, deleteOptions);
    }


    /**
     * Attach an asset that holds a log to the element that the log is about.
     *
     * @param elementGUID unique identifier of the element that the log is about
     * @param logAssetGUID unique identifier of the asset that holds the log
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkAssociatedLog(String                   elementGUID,
                             String                   logAssetGUID,
                             MakeAnchorOptions        makeAnchorOptions,
                             AssociatedLogProperties  relationshipProperties) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        assetHandler.linkAssociatedLog(connectorUserId, elementGUID, logAssetGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach an asset that holds a log from the element that the log was about.
     *
     * @param elementGUID unique identifier of the element that the log is about
     * @param logAssetGUID unique identifier of the asset that holds the log
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachAssociatedLog(String        elementGUID,
                               String        logAssetGUID,
                               DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                             PropertyServerException,
                                                                             UserNotAuthorizedException
    {
        assetHandler.detachAssociatedLog(connectorUserId, elementGUID, logAssetGUID, deleteOptions);
    }


    /**
     * Attach an asset holding sample data to the element that the sample was taken from.
     *
     * @param elementGUID unique identifier of the element that the sample was taken from
     * @param sampleDataGUID unique identifier of the asset holding the sample data
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkSampleData(String                elementGUID,
                          String                sampleDataGUID,
                          MakeAnchorOptions     makeAnchorOptions,
                          SampleDataProperties  relationshipProperties) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        assetHandler.linkSampleData(connectorUserId, elementGUID, sampleDataGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach an asset holding sample data from the element that the sample was taken from.
     *
     * @param elementGUID unique identifier of the element that the sample was taken from
     * @param sampleDataGUID unique identifier of the asset holding the sample data
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachSampleData(String        elementGUID,
                            String        sampleDataGUID,
                            DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                          PropertyServerException,
                                                                          UserNotAuthorizedException
    {
        assetHandler.detachSampleData(connectorUserId, elementGUID, sampleDataGUID, deleteOptions);
    }


    /**
     * Attach a port to the process that owns it.
     *
     * @param processGUID unique identifier of the process that owns the port
     * @param portGUID unique identifier of the port
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkProcessPort(String                 processGUID,
                           String                 portGUID,
                           MakeAnchorOptions      makeAnchorOptions,
                           ProcessPortProperties  relationshipProperties) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException
    {
        assetHandler.linkProcessPort(connectorUserId, processGUID, portGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a port from the process that owned it.
     *
     * @param processGUID unique identifier of the process that owns the port
     * @param portGUID unique identifier of the port
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachProcessPort(String        processGUID,
                             String        portGUID,
                             DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        assetHandler.detachProcessPort(connectorUserId, processGUID, portGUID, deleteOptions);
    }


    /**
     * Attach an archive file to the collection that describes its contents.
     *
     * @param archiveFileGUID unique identifier of the archive file
     * @param collectionGUID unique identifier of the collection describing the archive's contents
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkArchiveContents(String                     archiveFileGUID,
                               String                     collectionGUID,
                               MakeAnchorOptions          makeAnchorOptions,
                               ArchiveContentsProperties  relationshipProperties) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        assetHandler.linkArchiveContents(connectorUserId, archiveFileGUID, collectionGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach an archive file from the collection that described its contents.
     *
     * @param archiveFileGUID unique identifier of the archive file
     * @param collectionGUID unique identifier of the collection describing the archive's contents
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachArchiveContents(String        archiveFileGUID,
                                 String        collectionGUID,
                                 DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                               PropertyServerException,
                                                                               UserNotAuthorizedException
    {
        assetHandler.detachArchiveContents(connectorUserId, archiveFileGUID, collectionGUID, deleteOptions);
    }


    /**
     * Attach a media file to another media file that is related to it.
     *
     * @param mediaFileGUID unique identifier of the media file
     * @param linkedMediaFileGUID unique identifier of the related media file
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkLinkedMedia(String                 mediaFileGUID,
                           String                 linkedMediaFileGUID,
                           MakeAnchorOptions      makeAnchorOptions,
                           LinkedMediaProperties  relationshipProperties) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException
    {
        assetHandler.linkLinkedMedia(connectorUserId, mediaFileGUID, linkedMediaFileGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a media file from another media file that was related to it.
     *
     * @param mediaFileGUID unique identifier of the media file
     * @param linkedMediaFileGUID unique identifier of the related media file
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachLinkedMedia(String        mediaFileGUID,
                             String        linkedMediaFileGUID,
                             DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        assetHandler.detachLinkedMedia(connectorUserId, mediaFileGUID, linkedMediaFileGUID, deleteOptions);
    }


    /**
     * Attach a security access control to the secrets collection that defines it.
     *
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param securityAccessControlGUID unique identifier of the security access control
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkResourcePermissions(String                         secretsCollectionGUID,
                                   String                         securityAccessControlGUID,
                                   MakeAnchorOptions              makeAnchorOptions,
                                   ResourcePermissionsProperties  relationshipProperties) throws InvalidParameterException,
                                                                                                 PropertyServerException,
                                                                                                 UserNotAuthorizedException
    {
        assetHandler.linkResourcePermissions(connectorUserId, secretsCollectionGUID, securityAccessControlGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a security access control from the secrets collection that defined it.
     *
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param securityAccessControlGUID unique identifier of the security access control
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachResourcePermissions(String        secretsCollectionGUID,
                                     String        securityAccessControlGUID,
                                     DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        assetHandler.detachResourcePermissions(connectorUserId, secretsCollectionGUID, securityAccessControlGUID, deleteOptions);
    }


    /**
     * Attach a security list to the secrets collection that lists it.
     *
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param securityListGUID unique identifier of the security list
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkSecretsCollectionSecurityList(String                                   secretsCollectionGUID,
                                             String                                   securityListGUID,
                                             MakeAnchorOptions                        makeAnchorOptions,
                                             SecretsCollectionSecurityListProperties  relationshipProperties) throws InvalidParameterException,
                                                                                                                     PropertyServerException,
                                                                                                                     UserNotAuthorizedException
    {
        assetHandler.linkSecretsCollectionSecurityList(connectorUserId, secretsCollectionGUID, securityListGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a security list from the secrets collection that listed it.
     *
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param securityListGUID unique identifier of the security list
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachSecretsCollectionSecurityList(String        secretsCollectionGUID,
                                               String        securityListGUID,
                                               DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                                             PropertyServerException,
                                                                                             UserNotAuthorizedException
    {
        assetHandler.detachSecretsCollectionSecurityList(connectorUserId, secretsCollectionGUID, securityListGUID, deleteOptions);
    }


    /**
     * Attach a user identity to the secrets collection that configures its account.
     *
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param userIdentityGUID unique identifier of the user identity
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkUserAccount(String                 secretsCollectionGUID,
                           String                 userIdentityGUID,
                           MakeAnchorOptions      makeAnchorOptions,
                           UserAccountProperties  relationshipProperties) throws InvalidParameterException,
                                                                                 PropertyServerException,
                                                                                 UserNotAuthorizedException
    {
        assetHandler.linkUserAccount(connectorUserId, secretsCollectionGUID, userIdentityGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a user identity from the secrets collection that configured its account.
     *
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param userIdentityGUID unique identifier of the user identity
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachUserAccount(String        secretsCollectionGUID,
                             String        userIdentityGUID,
                             DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                           PropertyServerException,
                                                                           UserNotAuthorizedException
    {
        assetHandler.detachUserAccount(connectorUserId, secretsCollectionGUID, userIdentityGUID, deleteOptions);
    }


    /*
     * =====================================================================================================================
     * Asset log classifications
     */


    /**
     * Classify an asset to say that it holds an audit log.
     *
     * @param assetGUID unique identifier of the asset
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAssetAsAuditLog(String                 assetGUID,
                              AuditLogProperties     properties,
                              MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                   PropertyServerException,
                                                                                   UserNotAuthorizedException
    {
        assetHandler.setAssetAsAuditLog(connectorUserId, assetGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(assetGUID);
        }
    }


    /**
     * Remove the audit log designation from an asset.
     *
     * @param assetGUID unique identifier of the asset
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAssetAsAuditLog(String                assetGUID,
                                MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        assetHandler.clearAssetAsAuditLog(connectorUserId, assetGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(assetGUID);
        }
    }


    /**
     * Classify an asset to say that it holds a lineage log.
     *
     * @param assetGUID unique identifier of the asset
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAssetAsLineageLog(String                 assetGUID,
                                LineageLogProperties   properties,
                                MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        assetHandler.setAssetAsLineageLog(connectorUserId, assetGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(assetGUID);
        }
    }


    /**
     * Remove the lineage log designation from an asset.
     *
     * @param assetGUID unique identifier of the asset
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAssetAsLineageLog(String                assetGUID,
                                  MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        assetHandler.clearAssetAsLineageLog(connectorUserId, assetGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(assetGUID);
        }
    }


    /**
     * Classify an asset to say that it holds a metering log.
     *
     * @param assetGUID unique identifier of the asset
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAssetAsMeteringLog(String                 assetGUID,
                                 MeteringLogProperties  properties,
                                 MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        assetHandler.setAssetAsMeteringLog(connectorUserId, assetGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(assetGUID);
        }
    }


    /**
     * Remove the metering log designation from an asset.
     *
     * @param assetGUID unique identifier of the asset
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAssetAsMeteringLog(String                assetGUID,
                                   MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        assetHandler.clearAssetAsMeteringLog(connectorUserId, assetGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(assetGUID);
        }
    }


    /**
     * Classify an asset to say that it holds a security log.
     *
     * @param assetGUID unique identifier of the asset
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAssetAsSecurityLog(String                 assetGUID,
                                 SecurityLogProperties  properties,
                                 MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        assetHandler.setAssetAsSecurityLog(connectorUserId, assetGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(assetGUID);
        }
    }


    /**
     * Remove the security log designation from an asset.
     *
     * @param assetGUID unique identifier of the asset
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAssetAsSecurityLog(String                assetGUID,
                                   MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        assetHandler.clearAssetAsSecurityLog(connectorUserId, assetGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(assetGUID);
        }
    }


    /**
     * Classify an asset to say that it holds a backlog of exceptions that need to be resolved.
     *
     * @param assetGUID unique identifier of the asset
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAssetAsExceptionBacklog(String                      assetGUID,
                                      ExceptionBacklogProperties  properties,
                                      MetadataSourceOptions       metadataSourceOptions) throws InvalidParameterException,
                                                                                                PropertyServerException,
                                                                                                UserNotAuthorizedException
    {
        assetHandler.setAssetAsExceptionBacklog(connectorUserId, assetGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(assetGUID);
        }
    }


    /**
     * Remove the exception backlog designation from an asset.
     *
     * @param assetGUID unique identifier of the asset
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAssetAsExceptionBacklog(String                assetGUID,
                                        MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        assetHandler.clearAssetAsExceptionBacklog(connectorUserId, assetGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(assetGUID);
        }
    }


    /**
     * Classify an asset to say that it holds the results of analysing a log.
     *
     * @param assetGUID unique identifier of the asset
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAssetAsLogAnalysis(String                 assetGUID,
                                 LogAnalysisProperties  properties,
                                 MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        assetHandler.setAssetAsLogAnalysis(connectorUserId, assetGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(assetGUID);
        }
    }


    /**
     * Remove the log analysis designation from an asset.
     *
     * @param assetGUID unique identifier of the asset
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAssetAsLogAnalysis(String                assetGUID,
                                   MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        assetHandler.clearAssetAsLogAnalysis(connectorUserId, assetGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(assetGUID);
        }
    }


    /*
     * =====================================================================================================================
     * Deployed API classifications
     */


    /**
     * Classify a deployed API to say that it provides a listener interface.
     *
     * @param deployedAPIGUID unique identifier of the deployed API
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAPIAsListenerInterface(String                       deployedAPIGUID,
                                     ListenerInterfaceProperties  properties,
                                     MetadataSourceOptions        metadataSourceOptions) throws InvalidParameterException,
                                                                                                PropertyServerException,
                                                                                                UserNotAuthorizedException
    {
        assetHandler.setAPIAsListenerInterface(connectorUserId, deployedAPIGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(deployedAPIGUID);
        }
    }


    /**
     * Remove the listener interface designation from a deployed API.
     *
     * @param deployedAPIGUID unique identifier of the deployed API
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAPIAsListenerInterface(String                deployedAPIGUID,
                                       MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                             PropertyServerException,
                                                                                             UserNotAuthorizedException
    {
        assetHandler.clearAPIAsListenerInterface(connectorUserId, deployedAPIGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(deployedAPIGUID);
        }
    }


    /**
     * Classify a deployed API to say that it provides a publisher interface.
     *
     * @param deployedAPIGUID unique identifier of the deployed API
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAPIAsPublisherInterface(String                        deployedAPIGUID,
                                      PublisherInterfaceProperties  properties,
                                      MetadataSourceOptions         metadataSourceOptions) throws InvalidParameterException,
                                                                                                  PropertyServerException,
                                                                                                  UserNotAuthorizedException
    {
        assetHandler.setAPIAsPublisherInterface(connectorUserId, deployedAPIGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(deployedAPIGUID);
        }
    }


    /**
     * Remove the publisher interface designation from a deployed API.
     *
     * @param deployedAPIGUID unique identifier of the deployed API
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAPIAsPublisherInterface(String                deployedAPIGUID,
                                        MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                              PropertyServerException,
                                                                                              UserNotAuthorizedException
    {
        assetHandler.clearAPIAsPublisherInterface(connectorUserId, deployedAPIGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(deployedAPIGUID);
        }
    }


    /**
     * Classify a deployed API to say that it provides a request-response interface.
     *
     * @param deployedAPIGUID unique identifier of the deployed API
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAPIAsRequestResponseInterface(String                              deployedAPIGUID,
                                            RequestResponseInterfaceProperties  properties,
                                            MetadataSourceOptions               metadataSourceOptions) throws InvalidParameterException,
                                                                                                              PropertyServerException,
                                                                                                              UserNotAuthorizedException
    {
        assetHandler.setAPIAsRequestResponseInterface(connectorUserId, deployedAPIGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(deployedAPIGUID);
        }
    }


    /**
     * Remove the request-response interface designation from a deployed API.
     *
     * @param deployedAPIGUID unique identifier of the deployed API
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAPIAsRequestResponseInterface(String                deployedAPIGUID,
                                              MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                                    PropertyServerException,
                                                                                                    UserNotAuthorizedException
    {
        assetHandler.clearAPIAsRequestResponseInterface(connectorUserId, deployedAPIGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(deployedAPIGUID);
        }
    }


    /*
     * =====================================================================================================================
     * Data asset encoding classification
     */


    /**
     * Classify a data asset to describe how its data is encoded.
     *
     * @param dataAssetGUID unique identifier of the data asset
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setDataAssetEncoding(String                       dataAssetGUID,
                                DataAssetEncodingProperties  properties,
                                MetadataSourceOptions        metadataSourceOptions) throws InvalidParameterException,
                                                                                           PropertyServerException,
                                                                                           UserNotAuthorizedException
    {
        assetHandler.setDataAssetEncoding(connectorUserId, dataAssetGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(dataAssetGUID);
        }
    }


    /**
     * Remove the encoding description from a data asset.
     *
     * @param dataAssetGUID unique identifier of the data asset
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearDataAssetEncoding(String                dataAssetGUID,
                                  MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                        PropertyServerException,
                                                                                        UserNotAuthorizedException
    {
        assetHandler.clearDataAssetEncoding(connectorUserId, dataAssetGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(dataAssetGUID);
        }
    }


    /*
     * =====================================================================================================================
     * Cloud platform classification
     */


    /**
     * Classify a software server platform to say that it is a cloud platform.
     *
     * @param softwareServerPlatformGUID unique identifier of the software server platform
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setAsCloudPlatform(String                   softwareServerPlatformGUID,
                              CloudPlatformProperties  properties,
                              MetadataSourceOptions    metadataSourceOptions) throws InvalidParameterException,
                                                                                     PropertyServerException,
                                                                                     UserNotAuthorizedException
    {
        assetHandler.setAsCloudPlatform(connectorUserId, softwareServerPlatformGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(softwareServerPlatformGUID);
        }
    }


    /**
     * Remove the cloud platform designation from a software server platform.
     *
     * @param softwareServerPlatformGUID unique identifier of the software server platform
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearAsCloudPlatform(String                softwareServerPlatformGUID,
                                MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {
        assetHandler.clearAsCloudPlatform(connectorUserId, softwareServerPlatformGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(softwareServerPlatformGUID);
        }
    }


    /*
     * =====================================================================================================================
     * Cloud provider classification
     */


    /**
     * Classify a host to say that it is a cloud provider.
     *
     * @param hostGUID unique identifier of the host
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setHostAsCloudProvider(String                   hostGUID,
                                  CloudProviderProperties  properties,
                                  MetadataSourceOptions    metadataSourceOptions) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        assetHandler.setHostAsCloudProvider(connectorUserId, hostGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(hostGUID);
        }
    }


    /**
     * Remove the cloud provider designation from a host.
     *
     * @param hostGUID unique identifier of the host
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearHostAsCloudProvider(String                hostGUID,
                                    MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        assetHandler.clearHostAsCloudProvider(connectorUserId, hostGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(hostGUID);
        }
    }


    /*
     * =====================================================================================================================
     * Cloud tenant classification
     */


    /**
     * Classify a software server to say that it is hosting a cloud tenant.
     *
     * @param softwareServerGUID unique identifier of the software server
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setServerAsCloudTenant(String                 softwareServerGUID,
                                  CloudTenantProperties  properties,
                                  MetadataSourceOptions  metadataSourceOptions) throws InvalidParameterException,
                                                                                       PropertyServerException,
                                                                                       UserNotAuthorizedException
    {
        assetHandler.setServerAsCloudTenant(connectorUserId, softwareServerGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(softwareServerGUID);
        }
    }


    /**
     * Remove the cloud tenant designation from a software server.
     *
     * @param softwareServerGUID unique identifier of the software server
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearServerAsCloudTenant(String                softwareServerGUID,
                                    MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                          PropertyServerException,
                                                                                          UserNotAuthorizedException
    {
        assetHandler.clearServerAsCloudTenant(connectorUserId, softwareServerGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(softwareServerGUID);
        }
    }


    /*
     * =====================================================================================================================
     * Secrets collection profile classification
     */


    /**
     * Classify a secrets collection with a profile of the user accounts that it holds.
     *
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param properties             properties for the classification
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void setUserAccountProfile(String                        secretsCollectionGUID,
                                 UserAccountProfileProperties  properties,
                                 MetadataSourceOptions         metadataSourceOptions) throws InvalidParameterException,
                                                                                             PropertyServerException,
                                                                                             UserNotAuthorizedException
    {
        assetHandler.setUserAccountProfile(connectorUserId, secretsCollectionGUID, properties, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(secretsCollectionGUID);
        }
    }


    /**
     * Remove the user account profile from a secrets collection.
     *
     * @param secretsCollectionGUID unique identifier of the secrets collection
     * @param metadataSourceOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void clearUserAccountProfile(String                secretsCollectionGUID,
                                   MetadataSourceOptions metadataSourceOptions) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        assetHandler.clearUserAccountProfile(connectorUserId, secretsCollectionGUID, metadataSourceOptions);

        if (parentContext.getActivityReportWriter() != null)
        {
            parentContext.getActivityReportWriter().reportElementUpdate(secretsCollectionGUID);
        }
    }


    /*
     * =====================================================================================================================
     * Port delegation relationship
     */


    /**
     * Attach a port to the port that it delegates to.
     *
     * @param delegatingFromPortGUID unique identifier of the port that delegates
     * @param delegatingToPortGUID unique identifier of the port that is delegated to
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkPortDelegation(String                    delegatingFromPortGUID,
                              String                    delegatingToPortGUID,
                              MakeAnchorOptions         makeAnchorOptions,
                              PortDelegationProperties  relationshipProperties) throws InvalidParameterException,
                                                                                       PropertyServerException,
                                                                                       UserNotAuthorizedException
    {
        assetHandler.linkPortDelegation(connectorUserId, delegatingFromPortGUID, delegatingToPortGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a port from the port that it delegated to.
     *
     * @param delegatingFromPortGUID unique identifier of the port that delegates
     * @param delegatingToPortGUID unique identifier of the port that is delegated to
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachPortDelegation(String        delegatingFromPortGUID,
                                String        delegatingToPortGUID,
                                DeleteOptions deleteOptions) throws InvalidParameterException,
                                                                              PropertyServerException,
                                                                              UserNotAuthorizedException
    {
        assetHandler.detachPortDelegation(connectorUserId, delegatingFromPortGUID, delegatingToPortGUID, deleteOptions);
    }


    /**
     * Attach a report type to a report that was generated using this type.
     *
     * @param reportTypeGUID unique identifier of the report type
     * @param reportGUID unique identifier of the report
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkReportTypeInstance(String            reportTypeGUID,
                        String            reportGUID,
                        MakeAnchorOptions makeAnchorOptions,
                        ReportTypeInstanceProperties relationshipProperties) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        assetHandler.linkReportTypeInstance(connectorUserId, reportTypeGUID, reportGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a report type from a report that was generated using this type.
     *
     * @param reportTypeGUID unique identifier of the report type
     * @param reportGUID unique identifier of the report
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachReportTypeInstance(String        reportTypeGUID,
                          String        reportGUID,
                          DeleteOptions deleteOptions) throws InvalidParameterException,
                                                              PropertyServerException,
                                                              UserNotAuthorizedException
    {
        assetHandler.detachReportTypeInstance(connectorUserId, reportTypeGUID, reportGUID, deleteOptions);
    }


    /**
     * Attach a results set to a report that was generated from it.
     *
     * @param resultsSetGUID unique identifier of the results set
     * @param reportGUID unique identifier of the report
     * @param makeAnchorOptions  options to control access to open metadata
     * @param relationshipProperties description of the relationship.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void linkReportRunOf(String            resultsSetGUID,
                        String            reportGUID,
                        MakeAnchorOptions makeAnchorOptions,
                        ReportRunOfProperties relationshipProperties) throws InvalidParameterException,
                                                                     PropertyServerException,
                                                                     UserNotAuthorizedException
    {
        assetHandler.linkReportRunOf(connectorUserId, resultsSetGUID, reportGUID, makeAnchorOptions, relationshipProperties);
    }


    /**
     * Detach a results set from a report that was generated from it.
     *
     * @param resultsSetGUID unique identifier of the results set
     * @param reportGUID unique identifier of the report
     * @param deleteOptions  options to control access to open metadata
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     * @throws PropertyServerException    a problem retrieving information from the property server(s).
     * @throws UserNotAuthorizedException the requesting user is not authorized to issue this request.
     */
    public void detachReportRunOf(String        resultsSetGUID,
                          String        reportGUID,
                          DeleteOptions deleteOptions) throws InvalidParameterException,
                                                              PropertyServerException,
                                                              UserNotAuthorizedException
    {
        assetHandler.detachReportRunOf(connectorUserId, resultsSetGUID, reportGUID, deleteOptions);
    }
}
