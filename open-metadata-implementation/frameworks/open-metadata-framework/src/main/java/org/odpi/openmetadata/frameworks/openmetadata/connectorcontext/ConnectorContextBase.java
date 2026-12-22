/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.frameworks.openmetadata.connectorcontext;

import org.odpi.openmetadata.frameworks.auditlog.AuditLog;
import org.odpi.openmetadata.frameworks.openmetadata.client.ConnectorActivityReportClient;
import org.odpi.openmetadata.frameworks.openmetadata.client.OpenMetadataClient;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.ffdc.*;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.CompoundAssetDetector;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.ContentRelevanceClassifier;
import org.odpi.openmetadata.frameworks.openmetadata.fileclassifier.FileClassifier;
import org.odpi.openmetadata.frameworks.openmetadata.filelistener.FileDirectoryListenerInterface;
import org.odpi.openmetadata.frameworks.openmetadata.filelistener.FilesListenerManager;
import org.odpi.openmetadata.frameworks.openmetadata.handlers.AssetHandler;
import org.odpi.openmetadata.frameworks.openmetadata.handlers.ContextEventHandler;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementClassification;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementHeader;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementType;
import org.odpi.openmetadata.frameworks.openmetadata.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.actions.ActionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.actions.ToDoProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.ImpactedResourceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.IncidentReportProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.ReportDependencyProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.contextevents.ContextEventImpactProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.contextevents.ContextEventProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.contextevents.DependentContextEventProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.contextevents.RelatedContextEventProperties;
import org.odpi.openmetadata.frameworks.openmetadata.reports.ConnectorActivityReportWriter;
import org.odpi.openmetadata.frameworks.auditlog.requestid.RequestId;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.io.File;
import java.io.FileFilter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * This is the base class for a connector context.  The connector context provides access to open metadata for
 * connectors.  Other frameworks extend this class to provide additional services.
 */
public class ConnectorContextBase
{
    protected final PropertyHelper          propertyHelper = new PropertyHelper();
    protected final String                  egeriaRelease  = "6.4-SNAPSHOT";

    protected final OpenMetadataClient      openMetadataClient;
    private   final DefaultZoneOpenMetadataClient defaultZoneClient;
    protected final AssetHandler            assetHandler;
    protected final ContextEventHandler     contextEventHandler;

    protected final String                        localServerName;
    protected       String                        localServerURL = null;
    protected final String                        localServiceName;
    protected final String                        externalSourceGUID;
    protected final String                        externalSourceName;
    protected final String                        connectorInstanceId;
    protected final String                        connectorName;
    protected final String                        connectorGUID;
    protected final String                        connectorUserId;
    protected final AuditLog                      auditLog;
    protected final int                           maxPageSize;
    protected final DeleteMethod                  defaultDeleteMethod;
    protected final boolean                       generateIntegrationReport;
    protected final ConnectorActivityReportWriter connectorActivityReportWriter;

    private final FilesListenerManager fileListenerManager;
    private final RequestId            requestId = new RequestId();


    protected final OpenMetadataStore              openMetadataStore;
    protected final OpenMetadataTypesClient        openMetadataTypesClient;
    private final   ActorProfileClient             actorProfileClient;
    private final   ActorRoleClient                actorRoleClient;
    private final   AnnotationClient               annotationClient;
    protected final AssetClient                    assetClient;
    private final   ClassificationExplorerClient   classificationExplorerClient;
    private final   CollectionClient               collectionClient;
    private final   CommentClient                  commentClient;
    private final   CommunityClient                communityClient;
    private final   ConceptModelElementClient      conceptModelElementClient;
    private final   ConnectionClient               connectionClient;
    private final   ConnectorTypeClient            connectorTypeClient;
    private final   ContactDetailsClient           contactDetailsClient;
    private final   ContextEventClient             contextEventClient;
    private final   ContributionRecordClient       contributionRecordClient;
    private final   DataValueSpecificationClient   dataValueSpecificationClient;
    private final   DataFieldClient                dataFieldClient;
    private final   FolderLayoutClient             folderLayoutClient;
    private final   DataStructureClient            dataStructureClient;
    private final   DataValueClient                dataValueClient;
    private final   DecisionClient                 decisionClient;
    private final   DesignPatternClient            designPatternClient;
    private final   EndpointClient                 endpointClient;
    private final   ExternalIdClient               externalIdClient;
    private final   ExternalReferenceClient        externalReferenceClient;
    private final   GlossaryTermClient             glossaryTermClient;
    protected final GovernanceDefinitionClient     governanceDefinitionClient;
    private final   InformalTagClient              informalTagClient;
    private final   InformationSupplyChainClient   informationSupplyChainClient;
    private final   LikeClient                     likeClient;
    private final   LineageClient                  lineageClient;
    private final   LocationClient                 locationClient;
    private final   MetadataRepositoryCohortClient metadataRepositoryCohortClient;
    private final   NetworkClient                  networkClient;
    private final   OperatingPlatformClient        operatingPlatformClient;
    private final   MultiLanguageClient            multiLanguageClient;
    private final   NoteLogClient                  noteLogClient;
    private final   PerspectiveClient              perspectiveClient;
    private final   ProductManagerClient           productManagerClient;
    private final   ProjectClient                  projectClient;
    private final   PropertyFacetClient            propertyFacetClient;
    private final   RatingClient                   ratingClient;
    private final   SchemaAttributeClient          schemaAttributeClient;
    private final   SchemaTypeClient               schemaTypeClient;
    private final   SearchKeywordClient            searchKeywordClient;
    private final   SoftwareCapabilityClient       softwareCapabilityClient;
    private final   SolutionComponentClient        solutionComponentClient;
    private final   SolutionPortClient             solutionPortClient;
    private final   SpecificationPropertyClient    specificationPropertyClient;
    private final   StorageVolumeClient            storageVolumeClient;
    private final   SkillClient                    skillClient;
    private final   TemplateClient                 templateClient;
    private final   UserIdentityClient             userIdentityClient;
    private final   ValidMetadataValuesClient      validMetadataValuesClient;
    private final   ValidValueDefinitionClient     validValueDefinitionClient;


    private boolean isActive = true;



    /**
     * Constructor.
     *
     * @param localServerName name of local server
     * @param localServiceName name of the service to call
     * @param externalSourceGUID metadata collection unique id
     * @param externalSourceName metadata collection unique name
     * @param connectorId id of this connector instance
     * @param connectorName name of this connector instance
     * @param connectorUserId userId to use when issuing open metadata requests
     * @param connectorGUID unique identifier of the connector element that describes this connector in the open metadata store(s)
     * @param generateIntegrationReport should the context generate an integration report?
     * @param openMetadataClient client to access open metadata store
     * @param auditLog logging destination
     * @param maxPageSize max number of results
     * @param deleteMethod default delete method
     */
    public ConnectorContextBase(String                   localServerName,
                                String                   localServiceName,
                                String                   externalSourceGUID,
                                String                   externalSourceName,
                                String                   connectorId,
                                String                   connectorName,
                                String                   connectorUserId,
                                String                   connectorGUID,
                                boolean                  generateIntegrationReport,
                                OpenMetadataClient       openMetadataClient,
                                AuditLog                 auditLog,
                                int                      maxPageSize,
                                DeleteMethod             deleteMethod)
    {
        this.localServerName     = localServerName;
        this.localServiceName    = localServiceName;
        this.externalSourceGUID  = externalSourceGUID;
        this.externalSourceName  = externalSourceName;
        this.connectorInstanceId = connectorId;
        this.connectorName       = connectorName;
        this.connectorGUID       = connectorGUID;
        this.connectorUserId     = connectorUserId;
        this.auditLog            = auditLog;
        this.maxPageSize         = maxPageSize;
        this.defaultDeleteMethod = deleteMethod;

        this.generateIntegrationReport = generateIntegrationReport;

        /*
         * Every request from the connector goes through this client so that the elements it creates are
         * placed in the connector's default zones.
         */
        this.defaultZoneClient         = DefaultZoneOpenMetadataClient.getDefaultZoneOpenMetadataClient(openMetadataClient);
        this.openMetadataClient        = defaultZoneClient;
        this.assetHandler              = new AssetHandler(localServerName, auditLog,localServiceName, this.openMetadataClient);
        this.contextEventHandler       = new ContextEventHandler(localServerName, auditLog,localServiceName, this.openMetadataClient);

        this.openMetadataStore = new OpenMetadataStore(this,
                                                       localServerName,
                                                       localServiceName,
                                                       connectorUserId,
                                                       connectorGUID,
                                                       externalSourceGUID,
                                                       externalSourceName,
                                                       this.openMetadataClient,
                                                       auditLog,
                                                       maxPageSize);

        this.openMetadataTypesClient = new OpenMetadataTypesClient(this,
                                                                   localServerName,
                                                                   localServiceName,
                                                                   connectorUserId,
                                                                   connectorGUID,
                                                                   externalSourceGUID,
                                                                   externalSourceName,
                                                                   this.openMetadataClient,
                                                                   auditLog,
                                                                   maxPageSize);

        this.actorProfileClient = new ActorProfileClient(this,
                                                         localServerName,
                                                         localServiceName,
                                                         connectorUserId,
                                                         connectorGUID,
                                                         externalSourceGUID,
                                                         externalSourceName,
                                                         this.openMetadataClient,
                                                         auditLog,
                                                         maxPageSize);

        this.actorRoleClient = new ActorRoleClient(this,
                                                   localServerName,
                                                   localServiceName,
                                                   connectorUserId,
                                                   connectorGUID,
                                                   externalSourceGUID,
                                                   externalSourceName,
                                                   this.openMetadataClient,
                                                   auditLog,
                                                   maxPageSize);

        this.annotationClient = new AnnotationClient(this,
                                                     localServerName,
                                                     localServiceName,
                                                     connectorUserId,
                                                     connectorGUID,
                                                     externalSourceGUID,
                                                     externalSourceName,
                                                     this.openMetadataClient,
                                                     auditLog,
                                                     maxPageSize);

        this.assetClient = new AssetClient(this,
                                           localServerName,
                                           localServiceName,
                                           connectorUserId,
                                           connectorGUID,
                                           externalSourceGUID,
                                           externalSourceName,
                                           this.openMetadataClient,
                                           auditLog,
                                           maxPageSize);

        this.classificationExplorerClient = new ClassificationExplorerClient(this,
                                                                             localServerName,
                                                                             localServiceName,
                                                                             connectorUserId,
                                                                             connectorGUID,
                                                                             externalSourceGUID,
                                                                             externalSourceName,
                                                                             this.openMetadataClient,
                                                                             auditLog,
                                                                             maxPageSize);

        this.collectionClient = new CollectionClient(this,
                                                     localServerName,
                                                     localServiceName,
                                                     connectorUserId,
                                                     connectorGUID,
                                                     externalSourceGUID,
                                                     externalSourceName,
                                                     this.openMetadataClient,
                                                     auditLog,
                                                     maxPageSize);

        this.commentClient = new CommentClient(this,
                                               localServerName,
                                               localServiceName,
                                               connectorUserId,
                                               connectorGUID,
                                               externalSourceGUID,
                                               externalSourceName,
                                               this.openMetadataClient,
                                               auditLog,
                                               maxPageSize);

        this.communityClient = new CommunityClient(this,
                                                   localServerName,
                                                   localServiceName,
                                                   connectorUserId,
                                                   connectorGUID,
                                                   externalSourceGUID,
                                                   externalSourceName,
                                                   this.openMetadataClient,
                                                   auditLog,
                                                   maxPageSize);

        this.conceptModelElementClient = new ConceptModelElementClient(this,
                                                                       localServerName,
                                                                       localServiceName,
                                                                       connectorUserId,
                                                                       connectorGUID,
                                                                       externalSourceGUID,
                                                                       externalSourceName,
                                                                       this.openMetadataClient,
                                                                       auditLog,
                                                                       maxPageSize);

        this.connectionClient = new ConnectionClient(this,
                                                     localServerName,
                                                     localServiceName,
                                                     connectorUserId,
                                                     connectorGUID,
                                                     externalSourceGUID,
                                                     externalSourceName,
                                                     this.openMetadataClient,
                                                     auditLog,
                                                     maxPageSize);

        this.connectorTypeClient = new ConnectorTypeClient(this,
                                                           localServerName,
                                                           localServiceName,
                                                           connectorUserId,
                                                           connectorGUID,
                                                           externalSourceGUID,
                                                           externalSourceName,
                                                           this.openMetadataClient,
                                                           auditLog,
                                                           maxPageSize);

        this.contactDetailsClient = new ContactDetailsClient(this,
                                                             localServerName,
                                                             localServiceName,
                                                             connectorUserId,
                                                             connectorGUID,
                                                             externalSourceGUID,
                                                             externalSourceName,
                                                             this.openMetadataClient,
                                                             auditLog,
                                                             maxPageSize);

        this.contextEventClient = new ContextEventClient(this,
                                                         localServerName,
                                                         localServiceName,
                                                         connectorUserId,
                                                         connectorGUID,
                                                         externalSourceGUID,
                                                         externalSourceName,
                                                         this.openMetadataClient,
                                                         auditLog,
                                                         maxPageSize);

        this.contributionRecordClient = new ContributionRecordClient(this,
                                                                     localServerName,
                                                                     localServiceName,
                                                                     connectorUserId,
                                                                     connectorGUID,
                                                                     externalSourceGUID,
                                                                     externalSourceName,
                                                                     this.openMetadataClient,
                                                                     auditLog,
                                                                     maxPageSize);

        this.dataValueSpecificationClient = new DataValueSpecificationClient(this,
                                                                             localServerName,
                                                                             localServiceName,
                                                                             connectorUserId,
                                                                             connectorGUID,
                                                                             externalSourceGUID,
                                                                             externalSourceName,
                                                                             this.openMetadataClient,
                                                                             auditLog,
                                                                             maxPageSize);

        this.dataFieldClient = new DataFieldClient(this,
                                                   localServerName,
                                                   localServiceName,
                                                   connectorUserId,
                                                   connectorGUID,
                                                   externalSourceGUID,
                                                   externalSourceName,
                                                   this.openMetadataClient,
                                                   auditLog,
                                                   maxPageSize);

        this.folderLayoutClient = new FolderLayoutClient(this,
                                                         localServerName,
                                                         localServiceName,
                                                         connectorUserId,
                                                         connectorGUID,
                                                         externalSourceGUID,
                                                         externalSourceName,
                                                         this.openMetadataClient,
                                                         auditLog,
                                                         maxPageSize);

        this.dataStructureClient = new DataStructureClient(this,
                                                           localServerName,
                                                           localServiceName,
                                                           connectorUserId,
                                                           connectorGUID,
                                                           externalSourceGUID,
                                                           externalSourceName,
                                                           this.openMetadataClient,
                                                           auditLog,
                                                           maxPageSize);

        this.dataValueClient = new DataValueClient(this,
                                                   localServerName,
                                                   localServiceName,
                                                   connectorUserId,
                                                   connectorGUID,
                                                   externalSourceGUID,
                                                   externalSourceName,
                                                   this.openMetadataClient,
                                                   auditLog,
                                                   maxPageSize);

        this.decisionClient = new DecisionClient(this,
                                                 localServerName,
                                                 localServiceName,
                                                 connectorUserId,
                                                 connectorGUID,
                                                 externalSourceGUID,
                                                 externalSourceName,
                                                 this.openMetadataClient,
                                                 auditLog,
                                                 maxPageSize);

        this.designPatternClient = new DesignPatternClient(this,
                                                           localServerName,
                                                           localServiceName,
                                                           connectorUserId,
                                                           connectorGUID,
                                                           externalSourceGUID,
                                                           externalSourceName,
                                                           this.openMetadataClient,
                                                           auditLog,
                                                           maxPageSize);

        this.endpointClient = new EndpointClient(this,
                                                 localServerName,
                                                 localServiceName,
                                                 connectorUserId,
                                                 connectorGUID,
                                                 externalSourceGUID,
                                                 externalSourceName,
                                                 this.openMetadataClient,
                                                 auditLog,
                                                 maxPageSize);

        this.externalIdClient = new ExternalIdClient(this,
                                                     localServerName,
                                                     localServiceName,
                                                     connectorUserId,
                                                     connectorGUID,
                                                     externalSourceGUID,
                                                     externalSourceName,
                                                     this.openMetadataClient,
                                                     auditLog,
                                                     maxPageSize);

        this.externalReferenceClient = new ExternalReferenceClient(this,
                                                                   localServerName,
                                                                   localServiceName,
                                                                   connectorUserId,
                                                                   connectorGUID,
                                                                   externalSourceGUID,
                                                                   externalSourceName,
                                                                   this.openMetadataClient,
                                                                   auditLog,
                                                                   maxPageSize);

        this.glossaryTermClient = new GlossaryTermClient(this,
                                                         localServerName,
                                                         localServiceName,
                                                         connectorUserId,
                                                         connectorGUID,
                                                         externalSourceGUID,
                                                         externalSourceName,
                                                         this.openMetadataClient,
                                                         auditLog,
                                                         maxPageSize);

        this.governanceDefinitionClient = new GovernanceDefinitionClient(this,
                                                                         localServerName,
                                                                         localServiceName,
                                                                         connectorUserId,
                                                                         connectorGUID,
                                                                         externalSourceGUID,
                                                                         externalSourceName,
                                                                         this.openMetadataClient,
                                                                         auditLog,
                                                                         maxPageSize);

        this.informalTagClient = new InformalTagClient(this,
                                                       localServerName,
                                                       localServiceName,
                                                       connectorUserId,
                                                       connectorGUID,
                                                       externalSourceGUID,
                                                       externalSourceName,
                                                       this.openMetadataClient,
                                                       auditLog,
                                                       maxPageSize);

        this.informationSupplyChainClient = new InformationSupplyChainClient(this,
                                                                             localServerName,
                                                                             localServiceName,
                                                                             connectorUserId,
                                                                             connectorGUID,
                                                                             externalSourceGUID,
                                                                             externalSourceName,
                                                                             this.openMetadataClient,
                                                                             auditLog,
                                                                             maxPageSize);

        this.likeClient = new LikeClient(this,
                                         localServerName,
                                         localServiceName,
                                         connectorUserId,
                                         connectorGUID,
                                         externalSourceGUID,
                                         externalSourceName,
                                         this.openMetadataClient,
                                         auditLog,
                                         maxPageSize);

        this.lineageClient = new LineageClient(this,
                                               localServerName,
                                               localServiceName,
                                               connectorUserId,
                                               connectorGUID,
                                               externalSourceGUID,
                                               externalSourceName,
                                               this.openMetadataClient,
                                               auditLog,
                                               maxPageSize);

        this.locationClient = new LocationClient(this,
                                                 localServerName,
                                                 localServiceName,
                                                 connectorUserId,
                                                 connectorGUID,
                                                 externalSourceGUID,
                                                 externalSourceName,
                                                 this.openMetadataClient,
                                                 auditLog,
                                                 maxPageSize);

        this.metadataRepositoryCohortClient = new MetadataRepositoryCohortClient(this,
                                                                                 localServerName,
                                                                                 localServiceName,
                                                                                 connectorUserId,
                                                                                 connectorGUID,
                                                                                 externalSourceGUID,
                                                                                 externalSourceName,
                                                                                 this.openMetadataClient,
                                                                                 auditLog,
                                                                                 maxPageSize);

        this.multiLanguageClient = new MultiLanguageClient(this,
                                                           localServerName,
                                                           localServiceName,
                                                           connectorUserId,
                                                           connectorGUID,
                                                           externalSourceGUID,
                                                           externalSourceName,
                                                           this.openMetadataClient,
                                                           auditLog,
                                                           maxPageSize);

        this.networkClient = new NetworkClient(this,
                                               localServerName,
                                               localServiceName,
                                               connectorUserId,
                                               connectorGUID,
                                               externalSourceGUID,
                                               externalSourceName,
                                               this.openMetadataClient,
                                               auditLog,
                                               maxPageSize);

        this.operatingPlatformClient = new OperatingPlatformClient(this,
                                                                   localServerName,
                                                                   localServiceName,
                                                                   connectorUserId,
                                                                   connectorGUID,
                                                                   externalSourceGUID,
                                                                   externalSourceName,
                                                                   this.openMetadataClient,
                                                                   auditLog,
                                                                   maxPageSize);

        this.noteLogClient = new NoteLogClient(this,
                                               localServerName,
                                               localServiceName,
                                               connectorUserId,
                                               connectorGUID,
                                               externalSourceGUID,
                                               externalSourceName,
                                               this.openMetadataClient,
                                               auditLog,
                                               maxPageSize);

        this.projectClient = new ProjectClient(this,
                                               localServerName,
                                               localServiceName,
                                               connectorUserId,
                                               connectorGUID,
                                               externalSourceGUID,
                                               externalSourceName,
                                               this.openMetadataClient,
                                               auditLog,
                                               maxPageSize);

        this.perspectiveClient = new PerspectiveClient(this,
                                                       localServerName,
                                                       localServiceName,
                                                       connectorUserId,
                                                       connectorGUID,
                                                       externalSourceGUID,
                                                       externalSourceName,
                                                       this.openMetadataClient,
                                                       auditLog,
                                                       maxPageSize);

        this.propertyFacetClient = new PropertyFacetClient(this,
                                                           localServerName,
                                                           localServiceName,
                                                           connectorUserId,
                                                           connectorGUID,
                                                           externalSourceGUID,
                                                           externalSourceName,
                                                           this.openMetadataClient,
                                                           auditLog,
                                                           maxPageSize);

        this.ratingClient = new RatingClient(this,
                                             localServerName,
                                             localServiceName,
                                             connectorUserId,
                                             connectorGUID,
                                             externalSourceGUID,
                                             externalSourceName,
                                             this.openMetadataClient,
                                             auditLog,
                                             maxPageSize);

        this.schemaTypeClient = new SchemaTypeClient(this,
                                                     localServerName,
                                                     localServiceName,
                                                     connectorUserId,
                                                     connectorGUID,
                                                     externalSourceGUID,
                                                     externalSourceName,
                                                     this.openMetadataClient,
                                                     auditLog,
                                                     maxPageSize);

        this.schemaAttributeClient = new SchemaAttributeClient(this,
                                                               localServerName,
                                                               localServiceName,
                                                               connectorUserId,
                                                               connectorGUID,
                                                               externalSourceGUID,
                                                               externalSourceName,
                                                               this.openMetadataClient,
                                                               auditLog,
                                                               maxPageSize);

        this.searchKeywordClient = new SearchKeywordClient(this,
                                                           localServerName,
                                                           localServiceName,
                                                           connectorUserId,
                                                           connectorGUID,
                                                           externalSourceGUID,
                                                           externalSourceName,
                                                           this.openMetadataClient,
                                                           auditLog,
                                                           maxPageSize);

        this.skillClient = new SkillClient(this,
                                           localServerName,
                                           localServiceName,
                                           connectorUserId,
                                           connectorGUID,
                                           externalSourceGUID,
                                           externalSourceName,
                                           this.openMetadataClient,
                                           auditLog,
                                           maxPageSize);

        this.softwareCapabilityClient = new SoftwareCapabilityClient(this,
                                                                     localServerName,
                                                                     localServiceName,
                                                                     connectorUserId,
                                                                     connectorGUID,
                                                                     externalSourceGUID,
                                                                     externalSourceName,
                                                                     this.openMetadataClient,
                                                                     auditLog,
                                                                     maxPageSize);

        this.solutionComponentClient = new SolutionComponentClient(this,
                                                                   localServerName,
                                                                   localServiceName,
                                                                   connectorUserId,
                                                                   connectorGUID,
                                                                   externalSourceGUID,
                                                                   externalSourceName,
                                                                   this.openMetadataClient,
                                                                   auditLog,
                                                                   maxPageSize);

        this.solutionPortClient = new SolutionPortClient(this,
                                                         localServerName,
                                                         localServiceName,
                                                         connectorUserId,
                                                         connectorGUID,
                                                         externalSourceGUID,
                                                         externalSourceName,
                                                         this.openMetadataClient,
                                                         auditLog,
                                                         maxPageSize);

        this.productManagerClient = new ProductManagerClient(this,
                                                             localServerName,
                                                             localServiceName,
                                                             connectorUserId,
                                                             connectorGUID,
                                                             externalSourceGUID,
                                                             externalSourceName,
                                                             this.openMetadataClient,
                                                             auditLog,
                                                             maxPageSize);

        this.specificationPropertyClient = new SpecificationPropertyClient(this,
                                                                           localServerName,
                                                                           localServiceName,
                                                                           connectorUserId,
                                                                           connectorGUID,
                                                                           externalSourceGUID,
                                                                           externalSourceName,
                                                                           this.openMetadataClient,
                                                                           auditLog,
                                                                           maxPageSize);

        this.storageVolumeClient = new StorageVolumeClient(this,
                                                           localServerName,
                                                           localServiceName,
                                                           connectorUserId,
                                                           connectorGUID,
                                                           externalSourceGUID,
                                                           externalSourceName,
                                                           this.openMetadataClient,
                                                           auditLog,
                                                           maxPageSize);

        this.templateClient = new TemplateClient(this,
                                                 localServerName,
                                                 localServiceName,
                                                 connectorUserId,
                                                 connectorGUID,
                                                 externalSourceGUID,
                                                 externalSourceName,
                                                 this.openMetadataClient,
                                                 auditLog,
                                                 maxPageSize);

        this.userIdentityClient = new UserIdentityClient(this,
                                                         localServerName,
                                                         localServiceName,
                                                         connectorUserId,
                                                         connectorGUID,
                                                         externalSourceGUID,
                                                         externalSourceName,
                                                         this.openMetadataClient,
                                                         auditLog,
                                                         maxPageSize);

        this.validValueDefinitionClient = new ValidValueDefinitionClient(this,
                                                                         localServerName,
                                                                         localServiceName,
                                                                         connectorUserId,
                                                                         connectorGUID,
                                                                         externalSourceGUID,
                                                                         externalSourceName,
                                                                         this.openMetadataClient,
                                                                         auditLog,
                                                                         maxPageSize);



        this.validMetadataValuesClient = new ValidMetadataValuesClient(this,
                                                                       localServerName,
                                                                       localServiceName,
                                                                       connectorUserId,
                                                                       connectorGUID,
                                                                       externalSourceGUID,
                                                                       externalSourceName,
                                                                       this.openMetadataClient,
                                                                       auditLog,
                                                                       maxPageSize);

        this.fileListenerManager = new FilesListenerManager(auditLog, connectorName);

        if (generateIntegrationReport)
        {
            this.connectorActivityReportWriter = new ConnectorActivityReportWriter(localServerName,
                                                                                   connectorId,
                                                                                   connectorGUID,
                                                                                   connectorName,
                                                                                   connectorUserId,
                                                                                   new ConnectorActivityReportClient(localServerName,
                                                                                                                     auditLog,
                                                                                                                     localServiceName,
                                                                                                                     this.openMetadataClient));
        }
        else
        {
            this.connectorActivityReportWriter = null;
        }
    }

    /* ========================================================
     * Return the current Egeria release
     */

    /**
     * Return the current release of egeria that is running.  This can be used to set up the versionIdentifier attribute
     * or other release-related values.
     *
     * @return string release name
     */
    public String getEgeriaRelease()
    {
        return egeriaRelease;
    }



    /* ========================================================
     * Return the current requestId for this thread
     */

    /**
     * Return the current request id for this thread.
     *
     * @return string GUID
     */
    public String getRequestId()
    {
        return requestId.getRequestId();
    }



    /* ========================================================
     * Return the connectorGUID for setting up lineage relationships
     */

    /**
     * Return the unique identifier of this connector.
     *
     * @return string guid
     */
    public String getConnectorGUID()
    {
        return connectorGUID;
    }


    /*=========================
     * Return details of the metadata store that this connector is talking to
     */


    /**
     * Return the name of the server that this client is connected to.
     *
     * @return string name
     */
    public String getMetadataAccessServer()
    {
        return openMetadataClient.getServerName();
    }


    /**
     * Return the url root for the metadata access server's platform.
     *
     * @return string url root
     */
    public String getMetadataAccessServerPlatformURLRoot() { return openMetadataClient.getServerPlatformURLRoot(); }


    /**
     * Return the network address of the OMAG Server Platform that the server running this connector is
     * itself deployed on.
     * <br>
     * This is not the same thing as {@link #getMetadataAccessServerPlatformURLRoot()}, which is the address
     * of the platform hosting the metadata access server this connector writes to.  The two are the same in
     * the ordinary deployment, where a connector and the metadata store it uses are on one platform, and
     * different whenever they are split - and a connector that catalogs, surveys or monitors "the local
     * platform" needs this one rather than that one.
     * <br>
     * It comes from the local server's configured localServerURL, so it is null when the server has been
     * configured without one.
     *
     * @return URL root, or null if the local server does not know its own address
     */
    public String getLocalServerURL()
    {
        return localServerURL;
    }


    /**
     * Set up the network address of the OMAG Server Platform that the server running this connector is
     * deployed on.  This is called by the governance server's context manager as it builds the context; it
     * is not part of the constructor because a context is built in a good many places that have no local
     * server to speak of, notably the test suites.
     *
     * @param localServerURL URL root of the local server's platform
     */
    public void setLocalServerURL(String localServerURL)
    {
        this.localServerURL = localServerURL;
    }



    /* ========================================================
     * Return the different types of context clients. Each serves a particular type of metadata.
     */

    /**
     * Return the client for retrieving the open metadata types.
     *
     * @return connector context client
     * @throws UserNotAuthorizedException connector is disconnected
     */
    public OpenMetadataTypesClient getOpenMetadataTypesClient() throws UserNotAuthorizedException
    {
        final String methodName = "getOpenMetadataTypesClient";

        validateIsActive(methodName);

        return openMetadataTypesClient;
    }


    /**
     * Return the client for managing all types of metadata.
     *
     * @return connector context client
     * @throws UserNotAuthorizedException this connector is disconnected
     */
    public OpenMetadataStore getOpenMetadataStore() throws UserNotAuthorizedException
    {
        final String methodName = "getOpenMetadataStore";

        validateIsActive(methodName);

        return openMetadataStore;
    }


    /**
     * Return the client for managing actor profiles.
     *
     * @return connector context client
     */
    public ActorProfileClient getActorProfileClient()
    {
        return actorProfileClient;
    }


    /**
     * Return the client for managing profiles of a specific subtype.
     *
     * @param specificTypeName override type name
     * @return connector context client
     */
    public ActorProfileClient getActorProfileClient(String specificTypeName)
    {
        return new ActorProfileClient(actorProfileClient, specificTypeName);
    }


    /**
     * Return the client for managing actor roles.
     *
     * @return connector context client
     */
    public ActorRoleClient getActorRoleClient()
    {
        return actorRoleClient;
    }


    /**
     * Return the client for managing roles of a specific subtype.
     *
     * @param specificTypeName override type name
     * @return connector context client
     */
    public ActorRoleClient getActorRoleClient(String specificTypeName)
    {
        return new ActorRoleClient(actorRoleClient, specificTypeName);
    }


    /**
     * Return the client for managing annotations for survey reports.
     *
     * @return connector context client
     */
    public AnnotationClient getAnnotationClient()
    {
        return annotationClient;
    }


    /**
     * Return the client for managing annotations of a specific subtype.
     *
     * @param specificTypeName override type name
     * @return connector context client
     */
    public AnnotationClient getAnnotationClient(String specificTypeName)
    {
        return new AnnotationClient(annotationClient, specificTypeName);
    }


    /**
     * Return the client for managing assets.
     *
     * @return connector context client
     */
    public AssetClient getAssetClient()
    {
        return assetClient;
    }


    /**
     * Return the client for managing assets of a specific subtype.
     *
     * @param specificTypeName override type name
     * @return connector context client
     */
    public AssetClient getAssetClient(String specificTypeName)
    {
        return new AssetClient(assetClient, specificTypeName);
    }


    /**
     * Return the client for managing classifications of a specific subtype.
     *
     * @param specificTypeName override type name
     * @return connector context client
     */
    public ClassificationExplorerClient getClassificationExplorerClient(String specificTypeName)
    {
        return new ClassificationExplorerClient(classificationExplorerClient, specificTypeName);
    }


    /**
     * Return the client for managing classifications.
     *
     * @return connector context client
     */
    public ClassificationExplorerClient getClassificationExplorerClient()
    {
        return classificationExplorerClient;
    }


    /**
     * Return the client for managing collection of a specific subtype.
     *
     * @param specificTypeName override type name
     * @return connector context client
     */
    public CollectionClient getCollectionClient(String specificTypeName)
    {
        return new CollectionClient(collectionClient, specificTypeName);
    }


    /**
     * Return the client for managing collection.
     *
     * @return connector context client
     */
    public CollectionClient getCollectionClient()
    {
        return collectionClient;
    }


    /**
     * Return the client for managing comments.
     *
     * @return connector context client
     */
    public CommentClient getCommentClient()
    {
        return commentClient;
    }


    /**
     * Return the client for managing communities.
     *
     * @return connector context client
     */
    public CommunityClient getCommunityClient() { return communityClient; }


    /**
     * Return the client for managing the elements of a concept model.
     *
     * @return connector context client
     */
    public ConceptModelElementClient getConceptModelElementClient()
    {
        return conceptModelElementClient;
    }


    /**
     * Return the client for managing connections.
     *
     * @return connector context client
     */
    public ConnectionClient getConnectionClient()
    {
        return connectionClient;
    }


    /**
     * Return the client for managing connector types.
     *
     * @return connector context client
     */
    public ConnectorTypeClient getConnectorTypeClient()
    {
        return connectorTypeClient;
    }

    /**
     * Return the client for managing an actor's contact details.
     *
     * @return connector context client
     */
    public ContactDetailsClient getContactDetailsClient()
    {
        return contactDetailsClient;
    }


    /**
     * Return the client for managing context events.
     *
     * @return connector context client
     */
    public ContextEventClient getContextEventClient()
    {
        return contextEventClient;
    }


    /**
     * Return the client for managing contribution record.
     *
     * @return connector context client
     */
    public ContributionRecordClient getContributionRecordClient()
    {
        return contributionRecordClient;
    }


    /**
     * Return the client for managing data classes.
     *
     * @return connector context client
     */
    public DataValueSpecificationClient getDataValueSpecificationClient()
    {
        return dataValueSpecificationClient;
    }


    /**
     * Return the client for managing data fields.
     *
     * @return connector context client
     */
    public DataFieldClient getDataFieldClient()
    {
        return dataFieldClient;
    }


    /**
     * Return the client for managing the specification of a standard layout for the files and directories
     * beneath a data folder.
     *
     * @return connector context client
     */
    public FolderLayoutClient getFolderLayoutClient()
    {
        return folderLayoutClient;
    }


    /**
     * Return the client for managing data structures.
     *
     * @return connector context client
     */
    public DataStructureClient getDataStructureClient()
    {
        return dataStructureClient;
    }


    /**
     * Return the client for managing data values.
     *
     * @return connector context client
     */
    public DataValueClient getDataValueClient()
    {
        return dataValueClient;
    }


    /**
     * Return the client for managing decisions.
     *
     * @return connector context client
     */
    public DecisionClient getDecisionClient()
    {
        return decisionClient;
    }


    /**
     * Return the client for managing design patterns.
     *
     * @return connector context client
     */
    public DesignPatternClient getDesignPatternClient()
    {
        return designPatternClient;
    }


    /**
     * Return the client for managing endpoints.
     *
     * @return connector context client
     */
    public EndpointClient getEndpointClient()
    {
        return endpointClient;
    }


    /**
     * Return the client for managing external ids.
     *
     * @return connector context client
     */
    public ExternalIdClient getExternalIdClient()
    {
        return externalIdClient;
    }


    /**
     * Return the client for managing external references.
     *
     * @return connector context client
     */
    public ExternalReferenceClient getExternalReferenceClient()
    {
        return externalReferenceClient;
    }


    /**
     * Return the client for managing glossary terms.
     *
     * @return connector context client
     */
    public GlossaryTermClient getGlossaryTermClient()
    {
        return glossaryTermClient;
    }


    /**
     * Return the client for managing governance definitions of a specific subtype.
     *
     * @param specificTypeName override type name
     * @return connector context client
     */
    public GovernanceDefinitionClient getGovernanceDefinitionClient(String specificTypeName)
    {
        return new GovernanceDefinitionClient(governanceDefinitionClient, specificTypeName);
    }


    /**
     * Return the client for managing governance definitions.
     *
     * @return connector context client
     */
    public GovernanceDefinitionClient getGovernanceDefinitionClient()
    {
        return governanceDefinitionClient;
    }


    /**
     * Return the client for managing informal tags.
     *
     * @return connector context client
     */
    public InformalTagClient getInformalTagClient()
    {
        return informalTagClient;
    }


    /**
     * Return the client for managing information supply chaine.
     *
     * @return connector context client
     */
    public InformationSupplyChainClient getInformationSupplyChainClient()
    {
        return informationSupplyChainClient;
    }


    /**
     * Return the client for managing likes.
     *
     * @return connector context client
     */
    public LikeClient getLikeClient()
    {
        return likeClient;
    }



    /**
     * Return the client for managing lineage relationships.
     *
     * @return connector context client
     */
    public LineageClient getLineageClient()
    {
        return lineageClient;
    }


    /**
     * Return the client for managing locations.
     *
     * @return connector context client
     */
    public LocationClient getLocationClient()
    {
        return locationClient;
    }


    /**
     * Return the client for managing properties about cohorts.
     *
     * @return connector context client
     */
    public MetadataRepositoryCohortClient getMetadataRepositoryCohortClient()
    {
        return metadataRepositoryCohortClient;
    }


    /**
     * Return the client for managing translations for properties of open metadata elements.
     *
     * @return connector context client
     */
    public MultiLanguageClient getMultiLanguageClient()
    {
        return multiLanguageClient;
    }


    /**
     * Return the client for managing note logs.
     *
     * @return connector context client
     */
    public NoteLogClient getNoteLogClient()
    {
        return noteLogClient;
    }



    /**
     * Return the client for managing projects.
     *
     * @return connector context client
     */
    public ProjectClient getProjectClient()
    {
        return projectClient;
    }


    /**
     * Return the client for managing perspectives
     *
     * @return connector context client
     */
    public PerspectiveClient getPerspectiveClient()
    {
        return perspectiveClient;
    }

    /**
     * Return the client for managing property facets.
     *
     * @return connector context client
     */
    public PropertyFacetClient getPropertyFacetClient()
    {
        return propertyFacetClient;
    }


    /**
     * Return the client for managing ratings.
     *
     * @return connector context client
     */
    public RatingClient getRatingClient()
    {
        return ratingClient;
    }


    /**
     * Return the client for managing schema types of a specific subtype.
     *
     * @param specificTypeName override type name
     * @return connector context client
     */
    public SchemaTypeClient getSchemaTypeClient(String specificTypeName)
    {
        return new SchemaTypeClient(schemaTypeClient, specificTypeName);
    }


    /**
     * Return the client for managing schema types.
     *
     * @return connector context client
     */
    public SchemaTypeClient getSchemaTypeClient()
    {
        return schemaTypeClient;
    }


    /**
     * Return the client for managing schema attributes of a specific subtype.
     *
     * @param specialistTypeName override type name
     * @return connector context client
     */
    public SchemaAttributeClient getSchemaAttributeClient(String specialistTypeName)
    {
        return new SchemaAttributeClient(schemaAttributeClient, specialistTypeName);
    }


    /**
     * Return the client for managing schema attributes.
     *
     * @return connector context client
     */
    public SchemaAttributeClient getSchemaAttributeClient()
    {
        return schemaAttributeClient;
    }


    /**
     * Return the client for managing search keywords.
     *
     * @return connector context client
     */
    public SearchKeywordClient getSearchKeywordClient()
    {
        return searchKeywordClient;
    }


    /**
     * Return the client for managing skills
     *
     * @return connector context client
     */
    public SkillClient getSkillClient()
    {
        return skillClient;
    }


    /**
     * Return the client for managing software capabilities of a specific subtype.
     *
     * @param specificTypeName override type name
     * @return connector context client
     */
    public SoftwareCapabilityClient getSoftwareCapabilityClient(String specificTypeName)
    {
        return new SoftwareCapabilityClient(softwareCapabilityClient, specificTypeName);
    }


    /**
     * Return the client for managing software capabilities.
     *
     * @return connector context client
     */
    public SoftwareCapabilityClient getSoftwareCapabilityClient()
    {
        return softwareCapabilityClient;
    }


    /**
     * Return the client for managing solution components.
     *
     * @return connector context client
     */
    public SolutionComponentClient getSolutionComponentClient()
    {
        return solutionComponentClient;
    }


    /**
     * Return the client for working with solution ports.  This client is from the Open Metadata Framework (OMF) and is for
     * defining the ports of solution components and the delegations between them.
     *
     * @return client
     */
    public SolutionPortClient getSolutionPortClient()
    {
        return solutionPortClient;
    }


    /**
     * Return the client for building digital products and their subscription types.  This client is from the
     * Open Metadata Framework (OMF) and creates a digital product together with the elements around it, and adds
     * the notification type and governance action process that make up a subscription type.
     *
     * @return client
     */
    public ProductManagerClient getProductManagerClient()
    {
        return productManagerClient;
    }


    /**
     * Return the client for managing specification properties.
     *
     * @return connector context client
     */
    public SpecificationPropertyClient getSpecificationPropertyClient()
    {
        return specificationPropertyClient;
    }


    /**
     * Return the client for managing storage volumes.
     *
     * @return connector context client
     */
    public StorageVolumeClient getStorageVolumeClient()
    {
        return storageVolumeClient;
    }


    /**
     * Return the client for managing networks and network gateways.
     *
     * @return connector context client
     */
    public NetworkClient getNetworkClient()
    {
        return networkClient;
    }


    /**
     * Return the client for managing operating platforms and software packages.
     *
     * @return connector context client
     */
    public OperatingPlatformClient getOperatingPlatformClient()
    {
        return operatingPlatformClient;
    }


    /**
     * Return the template client for managing special classifications and relationships
     * associated with building templates.
     *
     * @return connector context client
     */
    public TemplateClient getTemplateClient() { return templateClient; }


    /**
     * Return the client for managing user identities.
     *
     * @return connector context client
     */
    public UserIdentityClient getUserIdentityClient()
    {
        return userIdentityClient;
    }


    /**
     * Return the client for managing valid value definitions.
     *
     * @return connector context client
     */
    public ValidValueDefinitionClient getValidValueDefinitionClient()
    {
        return validValueDefinitionClient;
    }


    /**
     * Return the client for managing valid value definitions.
     *
     * @param specialistTypeName override type name
     * @return connector context client
     */
    public ValidValueDefinitionClient getValidValueDefinitionClient(String specialistTypeName)
    {
        return new ValidValueDefinitionClient(validValueDefinitionClient, specialistTypeName);
    }


    /**
     * Return the client for managing valid values for open metadata properties.
     *
     * @return connector context client
     */
    public ValidMetadataValuesClient getValidMetadataValuesClient()
    {
        return validMetadataValuesClient;
    }


    /**
     * Return the name of the server where this connector is running
     *
     * @return string name
     */
    public String getLocalServerName()
    {
        return localServerName;
    }


    /**
     * Return the name of the service supporting this connector
     *
     * @return string name
     */
    public String getLocalServiceName()
    {
        return localServiceName;
    }


    /**
     * Return the id of this connector instance
     *
     * @return string name
     */
    public String getConnectorInstanceId()
    {
        return connectorInstanceId;
    }


    /**
     * Return the name of this connector
     *
     * @return string name
     */
    public String getConnectorName()
    {
        return connectorName;
    }


    /**
     * Return the governance zones that the elements created by the connector are placed in.  They come from the
     * engine action that started a governance service, or the catalog target that an integration connector is
     * working on.  Anchored elements are placed in these zones too, so they can be hidden even when their anchor is visible.
     *
     * @return list of zone names, or null for none
     */
    public List<String> getDefaultZoneMembership()
    {
        if (defaultZoneClient != null)
        {
            return defaultZoneClient.getDefaultZoneMembership();
        }

        return null;
    }


    /**
     * Set up the governance zones that the elements created by the connector are placed in.  Anchored elements are
     * placed in these zones too, so they can be hidden even when their anchor is visible.  Zones that the connector sets
     * in the ZoneMembership classification of a create request are kept, and these zones are added to them.
     *
     * @param defaultZoneMembership list of zone names, or null for none
     */
    public void setDefaultZoneMembership(List<String> defaultZoneMembership)
    {
        if (defaultZoneClient != null)
        {
            defaultZoneClient.setDefaultZoneMembership(defaultZoneMembership);
        }
    }


    /**
     * Return the userId for this connector.  It is used to determine if changes where made by this connector.
     * It should not be needed to issue calls to open metadata.
     *
     * @return string
     */
    public String getMyUserId()
    {
        return connectorUserId;
    }


    /**
     * Provide the report writer to the connector context clients.
     *
     * @return report writer or null
     */
    ConnectorActivityReportWriter getActivityReportWriter()
    {
        return connectorActivityReportWriter;
    }


    /**
     * Set whether an integration report should be assembled and published.
     * This allows the integration connector to turn off/on integration report writing.
     * It only has an effect if the connector is configured to allow report writing
     *
     * @param flag required behaviour
     */
    public void setActiveReportPublishing(boolean flag)
    {
        if (connectorActivityReportWriter != null)
        {
            connectorActivityReportWriter.setActiveReportPublishing(flag);
        }
    }


    /**
     * Clear the report properties ready for a new report.  This is not
     * normally needed by the integration connector since it is called by the
     * connector handler just before refresh.  It is also called by publish report.
     */
    public void startRecording()
    {
        if (connectorActivityReportWriter != null)
        {
            connectorActivityReportWriter.startRecording();
        }
    }


    /**
     * Save information about a newly created element.
     *
     * @param elementGUID unique identifier of the element
     */
    protected void reportElementCreation(String elementGUID)
    {
        if (connectorActivityReportWriter != null)
        {
            connectorActivityReportWriter.reportElementCreation(elementGUID);
        }
    }


    /**
     * Save information about a newly updated element.
     *
     * @param elementGUID unique identifier of the element
     */
    protected void reportElementUpdate(String elementGUID)
    {
        if (connectorActivityReportWriter != null)
        {
            connectorActivityReportWriter.reportElementUpdate(elementGUID);
        }
    }


    /**
     * Save information about a newly archived or deleted element.
     *
     * @param elementGUID unique identifier of the element
     */
    protected void reportElementDelete(String elementGUID)
    {
        if (connectorActivityReportWriter != null)
        {
            connectorActivityReportWriter.reportElementDelete(elementGUID);
        }
    }


    /**
     * Assemble the data collected and write out a report (if configured).
     *
     * @throws InvalidParameterException an invalid property has been passed
     * @throws UserNotAuthorizedException the user is not authorized or the connector is not active
     * @throws PropertyServerException a problem communicating with the metadata server (or it has a logic error).
     */
    public void publishReport() throws InvalidParameterException,
                                       UserNotAuthorizedException,
                                       PropertyServerException
    {
        if (connectorActivityReportWriter != null)
        {
            connectorActivityReportWriter.publishReport();
        }
    }


    /**
     * Retrieve the anchorGUID from the Anchors classification.
     *
     * @param elementHeader element header where the classifications reside
     * @return anchorGUID or null
     */
    public String getAnchorGUID(ElementHeader elementHeader)
    {
        if (elementHeader != null)
        {
            ElementClassification anchorClassification = elementHeader.getAnchor();

            if (anchorClassification != null)
            {
                if (anchorClassification.getClassificationProperties() instanceof AnchorsProperties anchorsProperties)
                {
                    return anchorsProperties.getAnchorGUID();
                }
            }
        }

        return null;
    }


    /**
     * Retrieve the anchorGUID from the Anchors classification.
     *
     * @param openMetadataElement element header where the classifications reside
     * @return anchorGUID or null
     */
    public String getAnchorGUID(OpenMetadataElement openMetadataElement)
    {
        final String methodName = "getAnchorGUID";

        if (openMetadataElement.getClassifications() != null)
        {
            for (AttachedClassification classification : openMetadataElement.getClassifications())
            {
                if (classification.getClassificationName().equals(OpenMetadataType.ANCHORS_CLASSIFICATION.typeName))
                {
                    return propertyHelper.getStringProperty(connectorName,
                                                            OpenMetadataProperty.ANCHOR_GUID.name,
                                                            classification.getClassificationProperties(),
                                                            methodName);
                }
            }
        }

        return null;
    }


    /**
     * Return the file classifier that uses reference data to describe a file.
     *
     * @param fileSystemName      name of the file system
     * @param canonicalMountPoint name of the canonical mount point
     * @param localMountPoint     name of the local mount point
     * @return file classifier utility
     */
    public FileClassifier getFileClassifier(String fileSystemName,
                                            String canonicalMountPoint,
                                            String localMountPoint)
    {
        return new FileClassifier(this, fileSystemName, canonicalMountPoint, localMountPoint);
    }


    /**
     * Return the detector that recognizes compound assets in a directory tree.  A compound asset is a single
     * logical data set that is stored as many files.  The detector uses the rules stored in open metadata as
     * valid metadata values for the compoundAssetRule property, plus any additional rules supplied.
     *
     * @param additionalRules rules written as text, one per line (may be null).  A rule with the same name as
     *                        a stored rule replaces it.
     * @return compound asset detector
     * @throws IllegalArgumentException the additional rules are not valid
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException problem connecting to the open metadata repositories
     * @throws UserNotAuthorizedException insufficient access
     */
    public CompoundAssetDetector getCompoundAssetDetector(String additionalRules) throws InvalidParameterException,
                                                                                         PropertyServerException,
                                                                                         UserNotAuthorizedException
    {
        return new CompoundAssetDetector(this.validMetadataValuesClient, additionalRules);
    }


    /**
     * Return the classifier that works out the part that a file plays in the content that it belongs to
     * (primary result, scratch, backup and so on).  Its rules come from the open metadata reference data
     * (valid metadata values for the property name contentRelevanceRule) plus any additional rules.
     *
     * @param additionalRules additional rules written as text (may be null).  A rule with the same name
     *                        as a stored rule replaces it.
     * @return classifier
     * @throws InvalidParameterException invalid parameter
     * @throws PropertyServerException problem accessing the metadata store
     * @throws UserNotAuthorizedException the connector is not allowed to read the rules
     */
    public ContentRelevanceClassifier getContentRelevanceClassifier(String additionalRules) throws InvalidParameterException,
                                                                                                   PropertyServerException,
                                                                                                   UserNotAuthorizedException
    {
        return new ContentRelevanceClassifier(this.validMetadataValuesClient, additionalRules);
    }


    /* ========================================================
     * Register/unregister for inbound events from the file system
     */


    /**
     * Register a listener object that will be called each time a file is created, changed or deleted in a specific root directory.
     * The file filter lets you request that only certain types of files are returned.
     *
     * @param listener           listener object
     * @param directoryToMonitor details of the file directory to monitor
     * @param fileFilter         a file filter implementation that restricts the files/directories that will be returned to the listener
     *
     * @return flag to indicate whether the listener was registered or not; it does not register if the directory does not exist.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     */
    public boolean registerDirectoryListener(FileDirectoryListenerInterface listener,
                                             File                           directoryToMonitor,
                                             FileFilter                     fileFilter) throws InvalidParameterException
    {
        return fileListenerManager.registerDirectoryListener(listener, directoryToMonitor, fileFilter);
    }


    /**
     * Unregister a listener object for the directory.
     *
     * @param listener           listener object
     * @param directoryToMonitor details of the file directory unregister
     *
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     */
    public void unregisterDirectoryListener(FileDirectoryListenerInterface listener,
                                            File                           directoryToMonitor) throws InvalidParameterException
    {
        fileListenerManager.unregisterDirectoryListener(listener, directoryToMonitor);
    }


    /**
     * Register a listener object that will be called each time a file is created, changed or deleted in a specific root directory
     * and any of its subdirectories.  The file filter lets you request that only certain types of files and/or directories are returned.
     *
     * @param listener           listener object
     * @param directoryToMonitor details of the root file directory to monitor from
     * @param fileFilter         a file filter implementation that restricts the files/directories that will be returned to the listener
     *
     * @return flag to indicate whether the listener was registered or not; it does not register if the directory does not exist.
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     */
    public boolean registerDirectoryTreeListener(FileDirectoryListenerInterface listener,
                                                 File                           directoryToMonitor,
                                                 FileFilter                     fileFilter) throws InvalidParameterException
    {
        return fileListenerManager.registerDirectoryTreeListener(listener, directoryToMonitor, fileFilter);
    }


    /**
     * Unregister a listener object for the directory.
     *
     * @param listener           listener object
     * @param directoryToMonitor details of the root file directory to unregister
     *
     * @throws InvalidParameterException  one of the parameters is null or invalid.
     */
    public void unregisterDirectoryTreeListener(FileDirectoryListenerInterface listener,
                                                File                           directoryToMonitor) throws InvalidParameterException
    {
        fileListenerManager.unregisterDirectoryTreeListener(listener, directoryToMonitor);
    }


    /* ==============================================================
     * Controlling paging
     */

    /**
     * Returns the server configuration for the maximum number of elements that can be returned on a request.  It is used to control
     * paging.
     *
     * @return integer
     */
    public int getMaxPageSize()
    {
        return maxPageSize;
    }


    /* =============================
     * Working with types
     */


    /**
     * Understand the type of element.  It checks the type and super types.
     *
     * @param elementHeader element to validate
     * @param typeName type to test
     * @return boolean flag
     */
    public boolean isTypeOf(ElementHeader  elementHeader,
                            String         typeName)
    {
        return isTypeOf(elementHeader.getType(), typeName);
    }


    /**
     * Understand the type of element.  It checks the type and super types.
     *
     * @param elementType element to validate
     * @param typeName type to test
     * @return boolean flag
     */
    public boolean isTypeOf(ElementType elementType,
                            String       typeName)
    {
        if (elementType != null)
        {
            List<String> elementTypeNames = new ArrayList<>();

            elementTypeNames.add(elementType.getTypeName());
            if (elementType.getSuperTypeNames() != null)
            {
                elementTypeNames.addAll(elementType.getSuperTypeNames());
            }

            return elementTypeNames.contains(typeName);
        }

        return false;
    }


    /**
     * Create an incident report to capture the situation detected by this governance action service.
     * This incident report will be processed by other governance activities.
     *
     * @param properties             unique identifier to give this new incident report and description of the situation
     * @param initialClassifications classification to add to the action
     * @param impactedResources      details of the resources impacted by this situation
     * @param previousIncidents      links to previous incident reports covering this situation
     * @return unique identifier of the resulting incident report
     * @throws InvalidParameterException  null or non-unique qualified name for the incident report
     * @throws UserNotAuthorizedException this connector is not authorized to create an incident report
     * @throws PropertyServerException    a problem with the metadata store
     */
    public String createIncidentReport(IncidentReportProperties                properties,
                                       Map<String, ClassificationProperties>   initialClassifications,
                                       Map<String, ImpactedResourceProperties> impactedResources,
                                       Map<String, ReportDependencyProperties> previousIncidents) throws InvalidParameterException,
                                                                                                         UserNotAuthorizedException,
                                                                                                         PropertyServerException
    {
        return assetHandler.createIncidentReport(connectorUserId,
                                                 initialClassifications,
                                                 properties,
                                                 impactedResources,
                                                 previousIncidents,
                                                 connectorGUID);
    }



    /**
     * Create a To-Do request for someone to work on.
     *
     * @param toDoQualifiedName unique name for the to do.  (Could be the engine name and a guid?)
     * @param title short meaningful phrase for the person receiving the request
     * @param instructions further details on what to do
     * @param priority priority value (based on organization's scale)
     * @param dueDate date/time this needs to be completed
     * @param assignToGUID unique identifier for the recipient actor
     * @param actionTargetGUID unique identifier of the element to work on.
     * @param actionTargetName name of the element to work on.
     * @return unique identifier of new to do element
     * @throws InvalidParameterException either todoQualifiedName or assignedTo are null or not recognized
     * @throws UserNotAuthorizedException the governance action service is not authorized to create a to-do
     * @throws PropertyServerException a problem connecting to (or inside) the metadata store
     */
    public String openToDo(String toDoQualifiedName,
                           String title,
                           String instructions,
                           String toDoType,
                           int    priority,
                           Date   dueDate,
                           String assignToGUID,
                           String actionTargetGUID,
                           String actionTargetName) throws InvalidParameterException,
                                                           UserNotAuthorizedException,
                                                           PropertyServerException
    {
        final String methodName = "openToDo";

        final String toDoQualifiedNameParameterName = "toDoQualifiedName";
        final String assignToParameterName          = "assignToGUID";

        propertyHelper.validateMandatoryName(toDoQualifiedName, toDoQualifiedNameParameterName, methodName);
        propertyHelper.validateMandatoryName(assignToGUID, assignToParameterName, methodName);

        /*
         * Create the to do entity
         */
        NewActionTarget actionTarget = new NewActionTarget();
        actionTarget.setActionTargetGUID(actionTargetGUID);
        actionTarget.setActionTargetName(actionTargetName);

        List<NewActionTarget> actionTargets = new ArrayList<>();
        actionTargets.add(actionTarget);

        ToDoProperties toDoProperties = new ToDoProperties();

        toDoProperties.setQualifiedName(toDoQualifiedName);
        toDoProperties.setDisplayName(title);
        toDoProperties.setDescription(instructions);
        toDoProperties.setCategory(toDoType);
        toDoProperties.setPriority(priority);
        toDoProperties.setDueTime(dueDate);

        return this.openToDo(null,
                             toDoProperties,
                             assignToGUID,
                             null,
                             actionTargets);
    }


    /**
     * Create a "To-Do" request for someone to work on.
     *
     * @param initialClassifications classification to add to the action
     * @param properties unique name for the to-do plus other properties
     * @param assignToGUID unique identifier of the Actor element for the recipient
     * @param sponsorGUID unique identifier of the element that describes the rule, project that this is on behalf of
     * @param actionTargets the list of elements that should be acted upon
     *
     * @return unique identifier of the new to-do element
     *
     * @throws InvalidParameterException either todoQualifiedName or assignedTo are null or not recognized
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem connecting to (or inside) the metadata store
     */
    public String openToDo(Map<String, ClassificationProperties> initialClassifications,
                           ToDoProperties                        properties,
                           String                                assignToGUID,
                           String                                sponsorGUID,
                           List<NewActionTarget>                 actionTargets) throws InvalidParameterException,
                                                                                       UserNotAuthorizedException,
                                                                                       PropertyServerException
    {
        return assetHandler.openToDo(connectorUserId, initialClassifications, properties, assignToGUID, sponsorGUID, connectorGUID, actionTargets);
    }


    /**
     * Create an entry in a note log.
     *
     * @param initialClassifications classification to add to the action
     * @param properties properties of the action
     * @param actionSourceGUID unique identifier of the source of the action
     * @param iscQualifiedName qualified name of the supply chain making the request
     * @param actionCauseGUIDs unique identifiers of the cause for the action to be raised
     * @param noteLogGUID unique identifier of the note log
     * @param actionTargets the list of elements that should be acted upon
     *
     * @return unique identifier of new action element
     *
     * @throws InvalidParameterException either todoQualifiedName or assignedTo are null or not recognized
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem connecting to (or inside) the metadata store
     */
    public String createNoteLogEntry(Map<String, ClassificationProperties> initialClassifications,
                                     ActionProperties                      properties,
                                     String                                actionSourceGUID,
                                     String                                iscQualifiedName,
                                     List<String>                          actionCauseGUIDs,
                                     String                                noteLogGUID,
                                     List<NewActionTarget>                 actionTargets) throws InvalidParameterException,
                                                                                                 UserNotAuthorizedException,
                                                                                                 PropertyServerException
    {
        return assetHandler.createNoteLogEntry(connectorUserId, initialClassifications, properties, actionSourceGUID, iscQualifiedName, actionCauseGUIDs, noteLogGUID, actionTargets);
    }


    /**
     * Create a new context event
     *
     * @param anchorGUID unique identifier for the context event's anchor element
     * @param parentContextEvents which context events should be linked as parents (guid->relationship properties)
     * @param childContextEvents which context events should be linked as children (guid->relationship properties)
     * @param relatedContextEvents which context events should be linked as related (guid->relationship properties)
     * @param impactedElements which elements are impacted by this context event (guid->relationship properties)
     * @param effectedDataResourceGUIDs which data resources are effected by this context event (asset guid->effectivity dates)
     * @param contextEventEvidenceGUIDs which elements provide evidence that the context event is happening (element GUIDs-> effectivity dates)
     * @param contextEventProperties properties for the context event itself
     * @param initialClassifications map of classification names to classification properties to include in the entity creation request
     * @return guid of the new context event
     * @throws InvalidParameterException one of the properties are invalid
     * @throws UserNotAuthorizedException the userId is not permitted to perform this operation
     * @throws PropertyServerException a problem connecting to (or inside) the metadata store
     */
    public String registerContextEvent(String                                       anchorGUID,
                                       Map<String, ClassificationProperties>        initialClassifications,
                                       ContextEventProperties                       contextEventProperties,
                                       Map<String, DependentContextEventProperties> parentContextEvents,
                                       Map<String, DependentContextEventProperties> childContextEvents,
                                       Map<String, RelatedContextEventProperties>   relatedContextEvents,
                                       Map<String, ContextEventImpactProperties>    impactedElements,
                                       Map<String, RelationshipProperties>          effectedDataResourceGUIDs,
                                       Map<String, RelationshipProperties>          contextEventEvidenceGUIDs) throws InvalidParameterException,
                                                                                                                      UserNotAuthorizedException,
                                                                                                                      PropertyServerException
    {
        return contextEventHandler.registerContextEvent(connectorUserId,
                                                        anchorGUID,
                                                        initialClassifications,
                                                        contextEventProperties,
                                                        parentContextEvents,
                                                        childContextEvents,
                                                        relatedContextEvents,
                                                        impactedElements,
                                                        effectedDataResourceGUIDs,
                                                        contextEventEvidenceGUIDs);
    }


    /**
     * Create a specific governance action process from a generic governance action type.
     *
     * @param processType type of the process
     * @param processQualifiedName new qualified name for the process
     * @param processName new name for the process
     * @param processDescription new description for the process
     * @param domainIdentifier governance domain
     * @param governanceActionTypeGUID the unique identifier of the governance action type
     * @param additionalRequestParameters the additional, predefined request parameters to add to the
     *                                   GovernanceActionProcessFlow relationship
     * @param anchorGUID unique identifier of the anchor
     * @param anchorScopeGUIDs unique identifier for the top level project - used as a search scope
     * @return unique identifier of new governance action process
     * @throws InvalidParameterException parameter error
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException authorization error
     */
    public String createProcessFromGovernanceActionType(String              processType,
                                                        String              processQualifiedName,
                                                        String              processName,
                                                        String              processDescription,
                                                        int                 domainIdentifier,
                                                        String              governanceActionTypeGUID,
                                                        Map<String, String> additionalRequestParameters,
                                                        String              anchorGUID,
                                                        List<String>        anchorScopeGUIDs) throws InvalidParameterException,
                                                                                                     PropertyServerException,
                                                                                                     UserNotAuthorizedException
    {
        String processGUID = this.createGovernanceActionProcess(processType, processQualifiedName, processName, processDescription, anchorGUID, anchorScopeGUIDs);

        OpenMetadataElement governanceActionType = openMetadataStore.getMetadataElementByGUID(governanceActionTypeGUID);

        if (governanceActionType != null)
        {
            RelatedMetadataElement governanceActionExecutorRelationship = openMetadataStore.getRelatedMetadataElement(governanceActionTypeGUID,
                                                                                                                      1,
                                                                                                                      OpenMetadataType.GOVERNANCE_ACTION_EXECUTOR_RELATIONSHIP.typeName,
                                                                                                                      null);

            if (governanceActionExecutorRelationship != null)
            {
                String governanceEngineGUID = governanceActionExecutorRelationship.getElement().getElementGUID();

                ElementProperties processStepProperties = propertyHelper.addStringProperty(governanceActionType.getElementProperties(),
                                                                                           OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                           processQualifiedName + ":processStep1");

                processStepProperties = propertyHelper.addIntProperty(processStepProperties,
                                                                      OpenMetadataProperty.DOMAIN_IDENTIFIER.name,
                                                                      domainIdentifier);

                ElementProperties processFlowProperties = propertyHelper.addStringMapProperty(null,
                                                                                              OpenMetadataProperty.REQUEST_PARAMETERS.name,
                                                                                              additionalRequestParameters);

                String processStep1GUID = openMetadataStore.createMetadataElementInStore(OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName,
                                                                                         null,
                                                                                         processGUID,
                                                                                         false,
                                                                                         anchorScopeGUIDs,
                                                                                         new NewElementProperties(processStepProperties),
                                                                                         processGUID,
                                                                                         OpenMetadataType.GOVERNANCE_ACTION_PROCESS_FLOW_RELATIONSHIP.typeName,
                                                                                         new NewElementProperties(processFlowProperties),
                                                                                         true);

                openMetadataStore.createRelatedElementsInStore(OpenMetadataType.GOVERNANCE_ACTION_EXECUTOR_RELATIONSHIP.typeName,
                                                               processStep1GUID,
                                                               governanceEngineGUID,
                                                               null,
                                                               null,
                                                               governanceActionExecutorRelationship.getRelationshipProperties());


                /*
                 * Copy the pre-populated governance action targets to the new process.
                 */
                RelatedMetadataElementList actionTargets = openMetadataStore.getRelatedMetadataElements(governanceActionTypeGUID,
                                                                                                        1,
                                                                                                        OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeName,
                                                                                                        0,
                                                                                                        0);

                if ((actionTargets != null) && (actionTargets.getElementList() != null))
                {
                    for (RelatedMetadataElement actionTarget : actionTargets.getElementList())
                    {
                        if (actionTarget != null)
                        {
                            openMetadataStore.createRelatedElementsInStore(OpenMetadataType.TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP.typeName,
                                                                           processGUID,
                                                                           actionTarget.getElement().getElementGUID(),
                                                                           null,
                                                                           null,
                                                                           actionTarget.getRelationshipProperties());
                        }
                    }
                }


                RelatedMetadataElementList specifications = openMetadataStore.getRelatedMetadataElements(governanceActionTypeGUID,
                                                                                                         1,
                                                                                                         OpenMetadataType.SPECIFICATION_PROPERTY_ASSIGNMENT_RELATIONSHIP.typeName,
                                                                                                         0,
                                                                                                         0);

                if ((specifications != null) && (specifications.getElementList() != null))
                {
                    for (RelatedMetadataElement specification : specifications.getElementList())
                    {
                        if (specification != null)
                        {
                            openMetadataStore.createRelatedElementsInStore(OpenMetadataType.SPECIFICATION_PROPERTY_ASSIGNMENT_RELATIONSHIP.typeName,
                                                                           processGUID,
                                                                           specification.getElement().getElementGUID(),
                                                                           null,
                                                                           null,
                                                                           specification.getRelationshipProperties());
                        }
                    }
                }
            }
        }

        return processGUID;
    }


    /**
     * Create the governance action process asset.
     *
     * @param processType type of the process
     * @param processQualifiedName new qualified name for the process
     * @param processName new name for the process
     * @param processDescription new description for the process
     * @param anchorGUID unique identifier for the anchor = may be null
     * @param anchorScopeGUIDs unique identifiers for the top level folders - used as a search scope
     * @return unique identifier of new governance action process
     * @throws InvalidParameterException parameter error
     * @throws PropertyServerException repository error
     * @throws UserNotAuthorizedException authorization error
     */
    public String createGovernanceActionProcess(String       processType,
                                                String       processQualifiedName,
                                                String       processName,
                                                String       processDescription,
                                                String       anchorGUID,
                                                List<String> anchorScopeGUIDs) throws InvalidParameterException,
                                                                                      PropertyServerException,
                                                                                      UserNotAuthorizedException
    {

        ElementProperties processProperties = propertyHelper.addStringProperty(null,
                                                                               OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                               processQualifiedName);

        processProperties = propertyHelper.addStringProperty(processProperties,
                                                             OpenMetadataProperty.DISPLAY_NAME.name,
                                                             processName);

        processProperties = propertyHelper.addStringProperty(processProperties,
                                                             OpenMetadataProperty.DESCRIPTION.name,
                                                             processDescription);

        return openMetadataStore.createMetadataElementInStore(processType,
                                                              null,
                                                              anchorGUID,
                                                              (anchorGUID == null),
                                                              anchorScopeGUIDs,
                                                              new NewElementProperties(processProperties),
                                                              null,
                                                              null,
                                                              null,
                                                              false);
    }




    /**
     * Disconnect the file listener.
     */
    public void disconnect()
    {
        fileListenerManager.disconnect();
        // todo - disconnect for event client

        isActive = false;
    }


    /**
     * Verify that the connector is still active.
     *
     * @param methodName calling method
     * @throws UserNotAuthorizedException exception thrown if no longer active
     */
    public void validateIsActive(String methodName) throws UserNotAuthorizedException
    {
        if (! isActive)
        {
            if (auditLog != null)
            {
                auditLog.logMessage(methodName,
                                    OMFAuditCode.DISCONNECT_DETECTED.getMessageDefinition(connectorName));
            }

            throw new UserNotAuthorizedException(OMFErrorCode.DISCONNECT_DETECTED.getMessageDefinition(connectorName),
                                                 this.getClass().getName(),
                                                 methodName,
                                                 connectorUserId);
        }
    }
}
