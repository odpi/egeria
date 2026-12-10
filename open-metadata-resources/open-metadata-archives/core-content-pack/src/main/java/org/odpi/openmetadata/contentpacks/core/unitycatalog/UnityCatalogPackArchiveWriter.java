/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.contentpacks.core.unitycatalog;

import org.odpi.openmetadata.adapters.connectors.EgeriaRoleDefinition;
import org.odpi.openmetadata.adapters.connectors.datastore.datafolder.DataFolderProvider;
import org.odpi.openmetadata.adapters.connectors.controls.UnityCatalogDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.controls.UnityCatalogAnnotationType;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.controls.UnityCatalogPlaceholderProperty;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.controls.UnityCatalogTemplateType;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.provision.ProvisionUnityCatalogRequestParameter;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.resource.OSSUnityCatalogResourceProvider;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.sync.OSSUnityCatalogInsideCatalogSyncProvider;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.sync.OSSUnityCatalogServerSyncProvider;
import org.odpi.openmetadata.contentpacks.core.ContentPackDefinition;
import org.odpi.openmetadata.contentpacks.core.RequestTypeDefinition;
import org.odpi.openmetadata.contentpacks.core.SoftwareServerTemplateDefinition;
import org.odpi.openmetadata.contentpacks.core.base.ContentPackBaseArchiveWriter;
import org.odpi.openmetadata.contentpacks.core.core.CorePackArchiveWriter;
import org.odpi.openmetadata.contentpacks.core.files.FilesArchiveWriter;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ActivityStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ContentStatus;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.SolutionComponentType;
import org.odpi.openmetadata.frameworks.openmetadata.specificationproperties.RequestParameterType;
import org.odpi.openmetadata.frameworks.openmetadata.controls.PlaceholderProperty;
import org.odpi.openmetadata.frameworks.openmetadata.controls.TemplateDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.mapper.PropertyFacetValidValues;
import org.odpi.openmetadata.frameworks.openmetadata.definitions.DeployedImplementationTypeDefinition;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.ResourceUse;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.properties.OpenMetadataArchive;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;

import java.util.*;

/**
 * UnityCatalogPackArchiveWriter creates an open metadata archive that includes the connector type
 * information for all Unity Catalog connectors supplied by the egeria project.
 */
public class UnityCatalogPackArchiveWriter extends ContentPackBaseArchiveWriter
{
    /**
     * Default constructor initializes the archive.
     */
    public UnityCatalogPackArchiveWriter()
    {
        super(ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK.getArchiveGUID(),
              ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK.getArchiveName(),
              ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK.getArchiveDescription(),
              ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK.getArchiveFileName(),
              new OpenMetadataArchive[]{new CorePackArchiveWriter().getOpenMetadataArchive(),
              new FilesArchiveWriter().getOpenMetadataArchive()});
    }


    /**
     * Implemented by subclass to add the content.
     */
    @Override
    public void getArchiveContent()
    {
        /*
         * Add valid metadata values for deployedImplementationType.  The GUIDs are saved in a look-up map
         * to make it easy to link other elements to these valid values later.
         */
        for (UnityCatalogDeployedImplementationType deployedImplementationType : UnityCatalogDeployedImplementationType.values())
        {
            this.addDeployedImplementationType(deployedImplementationType);
        }

        /*
         * Add valid metadata values for the Survey Action Framework standard controls.
         */
        for (UnityCatalogAnnotationType annotationType : UnityCatalogAnnotationType.values())
        {
            this.addAnnotationType(annotationType);
        }

        /*
         * Integration Connector Types may need to link to deployedImplementationType valid value element.
         * This information is in the connector provider.
         */
        archiveHelper.addConnectorType(new OSSUnityCatalogResourceProvider());
        archiveHelper.addConnectorType(new OSSUnityCatalogServerSyncProvider());
        archiveHelper.addConnectorType(new OSSUnityCatalogInsideCatalogSyncProvider());

        /*
         * Add catalog templates
         */
        this.addSoftwareServerCatalogTemplates(ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK);
        this.addResourceCatalogTemplates(ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK);
        this.addOSSUCCatalogCatalogTemplate();
        this.addUCSchemaCatalogTemplate();
        this.addUCVolumeCatalogTemplate();
        this.addUCTableCatalogTemplate();
        this.addUCFunctionCatalogTemplate();
        this.addUCRegisteredModelCatalogTemplate();
        this.addUCModelVersionCatalogTemplate();

        /*
         * Create the default integration group.
         */
        super.addIntegrationGroups(ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK);
        super.addIntegrationConnectors(ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK);

        /*
         * Create the default governance engines
         */
        super.createGovernanceEngines(ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK);

        /*
         * Register the governance services that are going to be in the default governance engines.
         */
        super.createGovernanceServices(ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK);

        /*
         * Connect the governance engines to the governance services using the request types.
         */
        super.createRequestTypes(ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK);

        /*
         * Create helper processes
         */
        List<String> additionalSolutionComponents = new ArrayList<>();

        String solutionComponentGUID = this.createAndSurveyServerGovernanceActionProcess("UnityCatalogServer",
                                                                                         UnityCatalogDeployedImplementationType.OSS_UNITY_CATALOG_SERVER,
                                                                                         "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/",
                                                                                         RequestTypeDefinition.CREATE_UC_SERVER,
                                                                                         SoftwareServerTemplateDefinition.UNITY_CATALOG_SERVER_TEMPLATE,
                                                                                         RequestTypeDefinition.SURVEY_UC_SERVER);
        additionalSolutionComponents.add(solutionComponentGUID);

        solutionComponentGUID = this.createAndCatalogServerGovernanceActionProcess("UnityCatalogServer",
                                                                                   UnityCatalogDeployedImplementationType.OSS_UNITY_CATALOG_SERVER,
                                                                                   "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/",
                                                                                   RequestTypeDefinition.CREATE_UC_SERVER,
                                                                                   SoftwareServerTemplateDefinition.UNITY_CATALOG_SERVER_TEMPLATE,
                                                                                   RequestTypeDefinition.CATALOG_UC_SERVER);
        additionalSolutionComponents.add(solutionComponentGUID);

        solutionComponentGUID = this.deleteAsCatalogTargetGovernanceActionProcess("UnityCatalogServer",
                                                                                  UnityCatalogDeployedImplementationType.OSS_UNITY_CATALOG_SERVER,
                                                                                  "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/",
                                                                                  RequestTypeDefinition.DELETE_UC_SERVER);

        additionalSolutionComponents.add(solutionComponentGUID);

        solutionComponentGUID = this.createAndSurveyServerGovernanceActionProcess("DatabricksUnityCatalogServer",
                                                                                  UnityCatalogDeployedImplementationType.DB_UNITY_CATALOG_SERVER,
                                                                                  "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/",
                                                                                  RequestTypeDefinition.CREATE_DB_UC_SERVER,
                                                                                  SoftwareServerTemplateDefinition.DATABRICKS_UC_SERVER_TEMPLATE,
                                                                                  RequestTypeDefinition.SURVEY_UC_SERVER);
        additionalSolutionComponents.add(solutionComponentGUID);

        solutionComponentGUID = this.createAndCatalogServerGovernanceActionProcess("DatabricksUnityCatalogServer",
                                                                                   UnityCatalogDeployedImplementationType.DB_UNITY_CATALOG_SERVER,
                                                                                   "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/",
                                                                                   RequestTypeDefinition.CREATE_DB_UC_SERVER,
                                                                                   SoftwareServerTemplateDefinition.DATABRICKS_UC_SERVER_TEMPLATE,
                                                                                   RequestTypeDefinition.CATALOG_UC_SERVER);
        additionalSolutionComponents.add(solutionComponentGUID);

        solutionComponentGUID = this.deleteAsCatalogTargetGovernanceActionProcess("DatabricksUnityCatalogServer",
                                                                                  UnityCatalogDeployedImplementationType.DB_UNITY_CATALOG_SERVER,
                                                                                  "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/",
                                                                                  RequestTypeDefinition.DELETE_DB_UC_SERVER);

        additionalSolutionComponents.add(solutionComponentGUID);

        solutionComponentGUID = this.createProvisionUnityCatalogGovernanceActionProcess("UnityCatalogCatalog",
                                                                                        UnityCatalogDeployedImplementationType.OSS_UC_CATALOG,
                                                                                        "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/",
                                                                                        RequestTypeDefinition.PROVISION_UC,
                                                                                        UnityCatalogTemplateType.OSS_UC_CATALOG_TEMPLATE);
        additionalSolutionComponents.add(solutionComponentGUID);

        solutionComponentGUID = this.createProvisionUnityCatalogGovernanceActionProcess("UnityCatalogSchema",
                                                                                        UnityCatalogDeployedImplementationType.OSS_UC_SCHEMA,
                                                                                        "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/",
                                                                                        RequestTypeDefinition.PROVISION_UC,
                                                                                        UnityCatalogTemplateType.OSS_UC_SCHEMA_TEMPLATE);
        additionalSolutionComponents.add(solutionComponentGUID);

        solutionComponentGUID = this.createProvisionUnityCatalogGovernanceActionProcess("UnityCatalogVolume",
                                                                                        UnityCatalogDeployedImplementationType.OSS_UC_VOLUME,
                                                                                        "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/",
                                                                                        RequestTypeDefinition.PROVISION_UC,
                                                                                        UnityCatalogTemplateType.OSS_UC_VOLUME_TEMPLATE);
        additionalSolutionComponents.add(solutionComponentGUID);

        solutionComponentGUID = this.createProvisionUnityCatalogGovernanceActionProcess("UnityCatalogTable",
                                                                                        UnityCatalogDeployedImplementationType.OSS_UC_TABLE,
                                                                                        "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/",
                                                                                        RequestTypeDefinition.PROVISION_UC,
                                                                                        UnityCatalogTemplateType.OSS_UC_TABLE_TEMPLATE);
        additionalSolutionComponents.add(solutionComponentGUID);

        solutionComponentGUID = this.createProvisionUnityCatalogGovernanceActionProcess("UnityCatalogFunction",
                                                                                        UnityCatalogDeployedImplementationType.OSS_UC_FUNCTION,
                                                                                        "https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/",
                                                                                        RequestTypeDefinition.PROVISION_UC,
                                                                                        UnityCatalogTemplateType.OSS_UC_FUNCTION_TEMPLATE);
        additionalSolutionComponents.add(solutionComponentGUID);

        /*
         * Define the solution components for this solution.
         */
        this.addSolutionBlueprints(ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK, additionalSolutionComponents);
        this.addSolutionLinkingWires(ContentPackDefinition.UNITY_CATALOG_CONTENT_PACK);

        /*
         * Saving the GUIDs means that the guids in the archive are stable between runs of the archive writer.
         */
        archiveHelper.saveGUIDs();
        archiveHelper.saveUsedGUIDs();
    }

    /**
     * Create a two-step governance action process that creates a metadata element for a particular type of server
     * and then adds it as a catalog target for an appropriate integration connector.
     *
     * @param technologyName name of technology
     * @param technologyType value for deployed implementation type
     * @param provisionRequestType request type used to create the server's metadata element
     * @param createTemplate template to use in the creation step
     * @return unique identifier for the solution component for the new governance action process
     */
    protected String createProvisionUnityCatalogGovernanceActionProcess(String                               technologyName,
                                                                        DeployedImplementationTypeDefinition technologyType,
                                                                        String                               url,
                                                                        RequestTypeDefinition                provisionRequestType,
                                                                        TemplateDefinition                   createTemplate)
    {
        final String qualifiedName = "Provision::" + technologyName + "::GovernanceActionProcess";
        final String displayName = "Provision Governance Action Process for " + technologyName;
        final String summary = "Create a " + technologyType.getDeployedImplementationType() + " element in the correct metadata collection so that it is provisioned into unity catalog.";

        String processGUID = archiveHelper.addGovernanceDefinition(OpenMetadataType.PROVISIONING_ACTION_PROCESS.typeName,
                                                                   qualifiedName,
                                                                   null,
                                                                   displayName,
                                                                   summary,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   0,
                                                                   url,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null,
                                                                   null);


        List<RequestParameterType> supportedRequestParameters = null;

        if (createTemplate != null)
        {
            supportedRequestParameters = this.getRequestTypeDefinition(createTemplate.getPlaceholders());
        }

        String processComponentGUID = archiveHelper.addSolutionComponent(OpenMetadataType.SOLUTION_COMPONENT.typeName,
                                                                         OpenMetadataType.SOLUTION_COMPONENT.typeName + "::" + qualifiedName,
                                                                         "PROVISION-" + technologyName.toUpperCase(),
                                                                         displayName,
                                                                         summary,
                                                                         versionName,
                                                                         SolutionComponentType.MULTI_STEP_PROCESS.getSolutionComponentType(),
                                                                         DeployedImplementationType.GOVERNANCE_ACTION_PROCESS.getDeployedImplementationType(),
                                                                         url,
                                                                         null,
                                                                         null);

        archiveHelper.addSolutionComponentActorRelationship(EgeriaRoleDefinition.OPEN_METADATA_USER.getGUID(),
                                                            processComponentGUID,
                                                            "provision asset",
                                                            "A user wishing to provision a " + technologyName + " resource to this technology can request that a provisioning action is run against the server.");

        String step1GUID = archiveHelper.addGovernanceActionProcessStep(OpenMetadataType.GOVERNANCE_ACTION_PROCESS_STEP.typeName,
                                                                        processGUID,
                                                                        OpenMetadataType.PROVISIONING_ACTION_PROCESS.typeName,
                                                                        OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                                                        null,
                                                                        qualifiedName + "::Step1",
                                                                        "Create the new element",
                                                                        "Create a " + technologyType.getDeployedImplementationType() + " element in the correct metadata collection so that it is provisioned into unity catalog.",
                                                                        0,
                                                                        supportedRequestParameters,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        null,
                                                                        0,
                                                                        true,
                                                                        null,
                                                                        null,
                                                                        null);

        if (step1GUID != null)
        {
            super.addStepExecutor(step1GUID, provisionRequestType, provisionRequestType.getGovernanceEngine());

            Map<String, String> requestParameters = new HashMap<>();

            requestParameters.put(ProvisionUnityCatalogRequestParameter.TECHNOLOGY_TYPE.getName(), technologyType.getDeployedImplementationType());

            archiveHelper.addGovernanceActionProcessFlow(processGUID, null, requestParameters, step1GUID);
        }

        archiveHelper.addSolutionLinkingWireRelationship(processComponentGUID,
                                                         provisionRequestType.getSolutionComponentGUID(),
                                                         "step 1", "Provision the asset.", null);

        if (technologyType.getGUID() != null)
        {
            archiveHelper.addResourceListRelationshipByGUID(technologyType.getGUID(),
                                                            processGUID,
                                                            ResourceUse.PROVISION_RESOURCE.getResourceUse(),
                                                            summary,
                                                            provisionRequestType.getRequestParameters());
        }
        else
        {
            System.out.println("WARNING: No GUID found for " + technologyType.getDeployedImplementationType());
        }

        return processComponentGUID;
    }


    private void addOSSUCCatalogCatalogTemplate()
    {
        final String methodName = "addOSSUCCatalogCatalogTemplate";
        final String guid       = UnityCatalogTemplateType.OSS_UC_CATALOG_TEMPLATE.getTemplateGUID();

        DeployedImplementationTypeDefinition deployedImplementationType = UnityCatalogDeployedImplementationType.OSS_UC_CATALOG;

        String               qualifiedName      = deployedImplementationType.getDeployedImplementationType() + "::" + PlaceholderProperty.SERVER_NETWORK_ADDRESS.getPlaceholder() + "::" + UnityCatalogPlaceholderProperty.CATALOG_NAME.getPlaceholder();

        Map<String,String>   additionalProperties = new HashMap<>();
        additionalProperties.put(PlaceholderProperty.SERVER_NETWORK_ADDRESS.getName(), PlaceholderProperty.SERVER_NETWORK_ADDRESS.getPlaceholder());

        List<Classification> classifications    = new ArrayList<>();

        classifications.add(archiveHelper.getTemplateClassification(deployedImplementationType.getDeployedImplementationType() + " template",
                                                                    UnityCatalogTemplateType.OSS_UC_CATALOG_TEMPLATE.getTemplateDescription(),
                                                                    "6.4-SNAPSHOT",
                                                                    null, methodName));

        archiveHelper.setGUID(qualifiedName, guid);
        String assetGUID = archiveHelper.addCollection(deployedImplementationType.getAssociatedTypeName(),
                                                      null,
                                                      null,
                                                      null,
                                                      null,
                                                      null,
                                                      qualifiedName,
                                                      UnityCatalogPlaceholderProperty.CATALOG_NAME.getPlaceholder(),
                                                      PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                                                      null,
                                                      additionalProperties,
                                                      classifications,
                                                       null);
        assert(guid.equals(assetGUID));

        String deployedImplementationTypeGUID = archiveHelper.getGUID(deployedImplementationType.getQualifiedName());

        archiveHelper.addCatalogTemplateRelationship(deployedImplementationTypeGUID, assetGUID);

        archiveHelper.addPlaceholderProperties(assetGUID,
                                               deployedImplementationType.getAssociatedTypeName(),
                                               assetGUID,
                                               deployedImplementationType.getAssociatedTypeName(),
                                               OpenMetadataType.AUTHORED_REFERENCEABLE.typeName,
                                               null,
                                               UnityCatalogPlaceholderProperty.getCatalogPlaceholderPropertyTypes());
    }


    private void addUCSchemaCatalogTemplate()
    {
        final String methodName = "addUCSchemaCatalogTemplate";
        final String guid       = UnityCatalogTemplateType.OSS_UC_SCHEMA_TEMPLATE.getTemplateGUID();

        DeployedImplementationTypeDefinition deployedImplementationType = UnityCatalogDeployedImplementationType.OSS_UC_SCHEMA;
        String                               fullName                   = UnityCatalogPlaceholderProperty.CATALOG_NAME.getPlaceholder() + "."
                                                                        + UnityCatalogPlaceholderProperty.SCHEMA_NAME.getPlaceholder();
        String                               qualifiedName              = deployedImplementationType.getDeployedImplementationType() + "::"
                                                                        + PlaceholderProperty.SERVER_NETWORK_ADDRESS.getPlaceholder() + "::"
                                                                        + fullName;

        Map<String,String> additionalProperties = new HashMap<>();
        additionalProperties.put(PlaceholderProperty.SERVER_NETWORK_ADDRESS.getName(), PlaceholderProperty.SERVER_NETWORK_ADDRESS.getPlaceholder());

        List<Classification> classifications    = new ArrayList<>();

        classifications.add(archiveHelper.getTemplateClassification(deployedImplementationType.getDeployedImplementationType() + " template",
                                                                    UnityCatalogTemplateType.OSS_UC_SCHEMA_TEMPLATE.getTemplateDescription(),
                                                                    "6.4-SNAPSHOT",
                                                                    null,
                                                                    methodName));

        archiveHelper.setGUID(qualifiedName, guid);
        String assetGUID = archiveHelper.addDataAsset(deployedImplementationType.getAssociatedTypeName(),
                                                      qualifiedName,
                                                      UnityCatalogPlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                                                      fullName,
                                                      UnityCatalogPlaceholderProperty.CATALOG_NAME.getPlaceholder(),
                                                      null,
                                                      deployedImplementationType.getDeployedImplementationType(),
                                                      PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholder(),
                                                      PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                                                      ContentStatus.ACTIVE,
                                                      additionalProperties,
                                                      null,
                                                      classifications);
        assert(guid.equals(assetGUID));

        String deployedImplementationTypeGUID = archiveHelper.getGUID(deployedImplementationType.getQualifiedName());

        archiveHelper.addCatalogTemplateRelationship(deployedImplementationTypeGUID, assetGUID);

        archiveHelper.addPlaceholderProperties(assetGUID,
                                               deployedImplementationType.getAssociatedTypeName(),
                                               assetGUID,
                                               deployedImplementationType.getAssociatedTypeName(),
                                               OpenMetadataType.ASSET.typeName,
                                               null,
                                               UnityCatalogPlaceholderProperty.getSchemaPlaceholderPropertyTypes());
    }


    private void addUCVolumeCatalogTemplate()
    {
        final String methodName = "addUCVolumeCatalogTemplate";
        final String guid       = UnityCatalogTemplateType.OSS_UC_VOLUME_TEMPLATE.getTemplateGUID();

        DeployedImplementationTypeDefinition deployedImplementationType = UnityCatalogDeployedImplementationType.OSS_UC_VOLUME;
        String                     fullName                             = UnityCatalogPlaceholderProperty.CATALOG_NAME.getPlaceholder() + "."
                                                                        + UnityCatalogPlaceholderProperty.SCHEMA_NAME.getPlaceholder() + "."
                                                                        + UnityCatalogPlaceholderProperty.VOLUME_NAME.getPlaceholder();
        String                     qualifiedName                        = deployedImplementationType.getDeployedImplementationType() + "::"
                                                                        + PlaceholderProperty.SERVER_NETWORK_ADDRESS.getPlaceholder() + "::"
                                                                        + fullName;
        Map<String,String> additionalProperties = new HashMap<>();
        additionalProperties.put(PlaceholderProperty.SERVER_NETWORK_ADDRESS.getName(), PlaceholderProperty.SERVER_NETWORK_ADDRESS.getPlaceholder());


        String connectorTypeGUID = new DataFolderProvider().getConnectorType().getGUID();

        Map<String, String>  facetProperties      = new HashMap<>();
        Map<String, Object>  extendedProperties   = new HashMap<>();
        List<Classification> classifications      = new ArrayList<>();

        /*
         * The volume's directory is its path name.  Like the schema and table templates, the volume is named
         * within its parent's namespace (catalog.schema).
         */
        extendedProperties.put(OpenMetadataProperty.PATH_NAME.name, PlaceholderProperty.DIRECTORY_PATH_NAME.getPlaceholder());

        facetProperties.put(UnityCatalogPlaceholderProperty.VOLUME_TYPE.getName(), UnityCatalogPlaceholderProperty.VOLUME_TYPE.getPlaceholder());
        facetProperties.put(UnityCatalogPlaceholderProperty.STORAGE_LOCATION.getName(), UnityCatalogPlaceholderProperty.STORAGE_LOCATION.getPlaceholder());

        classifications.add(archiveHelper.getTemplateClassification(deployedImplementationType.getDeployedImplementationType() + " template",
                                                                    UnityCatalogTemplateType.OSS_UC_VOLUME_TEMPLATE.getTemplateDescription(),
                                                                    "6.4-SNAPSHOT",
                                                                    null,
                                                                    methodName));

        archiveHelper.setGUID(qualifiedName, guid);
        String assetGUID = archiveHelper.addDataAsset(deployedImplementationType.getAssociatedTypeName(),
                                                      qualifiedName,
                                                      UnityCatalogPlaceholderProperty.VOLUME_NAME.getPlaceholder(),
                                                      fullName,
                                                      UnityCatalogPlaceholderProperty.CATALOG_NAME.getPlaceholder() + "."
                                                              + UnityCatalogPlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                                                      null,
                                                      deployedImplementationType.getDeployedImplementationType(),
                                                      PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholder(),
                                                      PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                                                      ContentStatus.ACTIVE,
                                                      additionalProperties,
                                                      extendedProperties,
                                                      classifications);
        assert(guid.equals(assetGUID));

        archiveHelper.addPropertyFacet(assetGUID,
                                       deployedImplementationType.getAssociatedTypeName(),
                                       OpenMetadataType.ASSET.typeName,
                                       null,
                                       qualifiedName,
                                       PropertyFacetValidValues.UNITY_CATALOG_SOURCE_VALUE,
                                       PropertyFacetValidValues.UNITY_CATALOG_SCHEMA_VERSION_VALUE,
                                       PropertyFacetValidValues.VENDOR_PROPERTIES_DESCRIPTION_VALUE,
                                       facetProperties);

        String endpointGUID = archiveHelper.addEndpoint(assetGUID,
                                                        deployedImplementationType.getAssociatedTypeName(),
                                                        OpenMetadataType.ASSET.typeName,
                                                        null,
                                                        qualifiedName + "::Endpoint",
                                                        fullName + " endpoint",
                                                        null,
                                                        UnityCatalogPlaceholderProperty.LOCAL_STORAGE_LOCATION.getPlaceholder(),
                                                        null,
                                                        null);

        String connectionGUID = archiveHelper.addConnection(qualifiedName + "::Connection",
                                                            fullName + " connection",
                                                            null,
                                                            null,
                                                            null,
                                                            null,
                                                            null,
                                                            null,
                                                            null,
                                                            connectorTypeGUID,
                                                            endpointGUID,
                                                            assetGUID,
                                                            deployedImplementationType.getAssociatedTypeName(),
                                                            OpenMetadataType.ASSET.typeName,
                                                            null);

        archiveHelper.addConnectionForAsset(assetGUID, connectionGUID);

        String deployedImplementationTypeGUID = archiveHelper.getGUID(deployedImplementationType.getQualifiedName());

        archiveHelper.addCatalogTemplateRelationship(deployedImplementationTypeGUID, assetGUID);

        archiveHelper.addPlaceholderProperties(assetGUID,
                                               deployedImplementationType.getAssociatedTypeName(),
                                               assetGUID,
                                               deployedImplementationType.getAssociatedTypeName(),
                                               OpenMetadataType.ASSET.typeName,
                                               null,
                                               UnityCatalogPlaceholderProperty.getVolumePlaceholderPropertyTypes());
    }


    private void addUCTableCatalogTemplate()
    {
        final String methodName = "addUCTableCatalogTemplate";
        final String guid       = UnityCatalogTemplateType.OSS_UC_TABLE_TEMPLATE.getTemplateGUID();

        DeployedImplementationTypeDefinition deployedImplementationType = UnityCatalogDeployedImplementationType.OSS_UC_TABLE;
        String                               fullName                   = UnityCatalogPlaceholderProperty.CATALOG_NAME.getPlaceholder() + "."
                                                                        + UnityCatalogPlaceholderProperty.SCHEMA_NAME.getPlaceholder() + "."
                                                                        + UnityCatalogPlaceholderProperty.TABLE_NAME.getPlaceholder();
        String                               qualifiedName              = deployedImplementationType.getDeployedImplementationType() + "::"
                                                                        + PlaceholderProperty.SERVER_NETWORK_ADDRESS.getPlaceholder() + "::"
                                                                        + fullName;
        Map<String,String> additionalProperties = new HashMap<>();
        additionalProperties.put(PlaceholderProperty.SERVER_NETWORK_ADDRESS.getName(), PlaceholderProperty.SERVER_NETWORK_ADDRESS.getPlaceholder());

        Map<String, String>  facetProperties      = new HashMap<>();
        List<Classification> classifications      = new ArrayList<>();

        facetProperties.put(UnityCatalogPlaceholderProperty.STORAGE_LOCATION.getName(), UnityCatalogPlaceholderProperty.STORAGE_LOCATION.getPlaceholder());
        facetProperties.put(UnityCatalogPlaceholderProperty.TABLE_TYPE.getName(), UnityCatalogPlaceholderProperty.TABLE_TYPE.getPlaceholder());

        classifications.add(archiveHelper.getTemplateClassification(deployedImplementationType.getDeployedImplementationType() + " template",
                                                                    UnityCatalogTemplateType.OSS_UC_TABLE_TEMPLATE.getTemplateDescription(), "6.4-SNAPSHOT",
                                                                    null,
                                                                    methodName));

        classifications.add(archiveHelper.getDataAssetEncodingClassification(UnityCatalogPlaceholderProperty.DATA_SOURCE_FORMAT.getPlaceholder(),
                                                                             null,
                                                                             null,
                                                                             null));

        archiveHelper.setGUID(qualifiedName, guid);
        String assetGUID = archiveHelper.addDataAsset(deployedImplementationType.getAssociatedTypeName(),
                                                      qualifiedName,
                                                      UnityCatalogPlaceholderProperty.TABLE_NAME.getPlaceholder(),
                                                      fullName,
                                                      UnityCatalogPlaceholderProperty.CATALOG_NAME.getPlaceholder() + "."
                                                              + UnityCatalogPlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                                                      null,
                                                      deployedImplementationType.getDeployedImplementationType(),
                                                      PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholder(),
                                                      PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                                                      ContentStatus.ACTIVE,
                                                      additionalProperties,
                                                      null,
                                                      classifications);
        assert(guid.equals(assetGUID));

        Map<String, Object> folderProperties     = new HashMap<>();

        folderProperties.put(OpenMetadataProperty.PATH_NAME.name, UnityCatalogPlaceholderProperty.STORAGE_LOCATION.getPlaceholder());
        folderProperties.put(OpenMetadataProperty.RESOURCE_NAME.name, UnityCatalogPlaceholderProperty.STORAGE_LOCATION.getPlaceholder());

        /*
         * The storage location folder is an anchored part of the table template, not a template in its own right, so it
         * receives the encoding classification but not the Template classification.  If it were classified as a template
         * it would be offered to callers as something they could create from, even though its placeholder specification
         * (and its anchor) belong to the table above it.
         */
        List<Classification> folderClassifications = new ArrayList<>();

        folderClassifications.add(archiveHelper.getDataAssetEncodingClassification(UnityCatalogPlaceholderProperty.DATA_SOURCE_FORMAT.getPlaceholder(),
                                                                                    null,
                                                                                    null,
                                                                                    null));

        String folderGUID = archiveHelper.addAnchoredAsset(OpenMetadataType.DATA_FOLDER.typeName,
                                                           assetGUID,
                                                           deployedImplementationType.getAssociatedTypeName(),
                                                           OpenMetadataType.ASSET.typeName,
                                                           null,
                                                           qualifiedName + "_storageLocation",
                                                           fullName + "_storageLocation",
                                                           PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholder(),
                                                           "Location of files for table " + fullName,
                                                           additionalProperties,
                                                           folderProperties,
                                                           folderClassifications);

        archiveHelper.addDataContentForDataSet(folderGUID, assetGUID);

        archiveHelper.addPropertyFacet(assetGUID,
                                       deployedImplementationType.getAssociatedTypeName(),
                                       OpenMetadataType.ASSET.typeName,
                                       null,
                                       qualifiedName,
                                       PropertyFacetValidValues.UNITY_CATALOG_SOURCE_VALUE,
                                       PropertyFacetValidValues.UNITY_CATALOG_SCHEMA_VERSION_VALUE,
                                       PropertyFacetValidValues.VENDOR_PROPERTIES_DESCRIPTION_VALUE,
                                       facetProperties);

        String deployedImplementationTypeGUID = archiveHelper.getGUID(deployedImplementationType.getQualifiedName());

        archiveHelper.addCatalogTemplateRelationship(deployedImplementationTypeGUID, assetGUID);

        archiveHelper.addPlaceholderProperties(assetGUID,
                                               deployedImplementationType.getAssociatedTypeName(),
                                               assetGUID,
                                               deployedImplementationType.getAssociatedTypeName(),
                                               OpenMetadataType.ASSET.typeName,
                                               null,
                                               UnityCatalogPlaceholderProperty.getTablePlaceholderPropertyTypes());
    }


    private void addUCFunctionCatalogTemplate()
    {
        final String methodName = "addUCFunctionCatalogTemplate";
        final String guid       = UnityCatalogTemplateType.OSS_UC_FUNCTION_TEMPLATE.getTemplateGUID();

        DeployedImplementationTypeDefinition deployedImplementationType = UnityCatalogDeployedImplementationType.OSS_UC_FUNCTION;
        String                     fullName                             = UnityCatalogPlaceholderProperty.CATALOG_NAME.getPlaceholder() + "."
                                                                        + UnityCatalogPlaceholderProperty.SCHEMA_NAME.getPlaceholder() + "."
                                                                        + UnityCatalogPlaceholderProperty.FUNCTION_NAME.getPlaceholder();
        String                     qualifiedName                        = deployedImplementationType.getDeployedImplementationType() + "::"
                                                                        + PlaceholderProperty.SERVER_NETWORK_ADDRESS.getPlaceholder() + "::"
                                                                        + fullName;

        Map<String,String> additionalProperties = new HashMap<>();
        additionalProperties.put(PlaceholderProperty.SERVER_NETWORK_ADDRESS.getName(), PlaceholderProperty.SERVER_NETWORK_ADDRESS.getPlaceholder());


        List<Classification> classifications    = new ArrayList<>();

        classifications.add(archiveHelper.getTemplateClassification(deployedImplementationType.getDeployedImplementationType() + " template",
                                                                    UnityCatalogTemplateType.OSS_UC_FUNCTION_TEMPLATE.getTemplateDescription(),
                                                                    "6.4-SNAPSHOT",
                                                                    null,
                                                                    methodName));

        archiveHelper.setGUID(qualifiedName, guid);
        String assetGUID = archiveHelper.addProcessAsset(deployedImplementationType.getAssociatedTypeName(),
                                                         qualifiedName,
                                                         UnityCatalogPlaceholderProperty.FUNCTION_NAME.getPlaceholder(),
                                                         fullName,
                                                         UnityCatalogPlaceholderProperty.CATALOG_NAME.getPlaceholder() + "." + UnityCatalogPlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                                                         null,
                                                         deployedImplementationType.getDeployedImplementationType(),
                                                         PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholder(),
                                                         PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                                                         null,
                                                         null,
                                                         ActivityStatus.APPROVED,
                                                         additionalProperties,
                                                         null,
                                                         classifications);
        assert(guid.equals(assetGUID));

        String deployedImplementationTypeGUID = archiveHelper.getGUID(deployedImplementationType.getQualifiedName());

        archiveHelper.addCatalogTemplateRelationship(deployedImplementationTypeGUID, assetGUID);

        archiveHelper.addPlaceholderProperties(assetGUID,
                                               deployedImplementationType.getAssociatedTypeName(),
                                               assetGUID,
                                               deployedImplementationType.getAssociatedTypeName(),
                                               OpenMetadataType.ASSET.typeName,
                                               null,
                                               UnityCatalogPlaceholderProperty.getFunctionPlaceholderPropertyTypes());
    }


    private void addUCRegisteredModelCatalogTemplate()
    {
        final String methodName = "addUCRegisteredModelCatalogTemplate";
        final String guid       = UnityCatalogTemplateType.OSS_UC_REGISTERED_MODEL_TEMPLATE.getTemplateGUID();

        DeployedImplementationTypeDefinition deployedImplementationType = UnityCatalogDeployedImplementationType.OSS_UC_REGISTERED_MODEL;
        String                     fullName                             = UnityCatalogPlaceholderProperty.CATALOG_NAME.getPlaceholder() + "."
                + UnityCatalogPlaceholderProperty.SCHEMA_NAME.getPlaceholder() + "."
                + UnityCatalogPlaceholderProperty.MODEL_NAME.getPlaceholder();
        String                     qualifiedName                        = deployedImplementationType.getDeployedImplementationType() + "::"
                + PlaceholderProperty.SERVER_NETWORK_ADDRESS.getPlaceholder() + "::"
                + fullName;

        Map<String,String> additionalProperties = new HashMap<>();
        additionalProperties.put(PlaceholderProperty.SERVER_NETWORK_ADDRESS.getName(), PlaceholderProperty.SERVER_NETWORK_ADDRESS.getPlaceholder());


        List<Classification> classifications    = new ArrayList<>();

        classifications.add(archiveHelper.getTemplateClassification(deployedImplementationType.getDeployedImplementationType() + " template",
                                                                    UnityCatalogTemplateType.OSS_UC_REGISTERED_MODEL_TEMPLATE.getTemplateDescription(),
                                                                    "6.4-SNAPSHOT",
                                                                    null,
                                                                    methodName));

        archiveHelper.setGUID(qualifiedName, guid);
        String assetGUID = archiveHelper.addProcessAsset(deployedImplementationType.getAssociatedTypeName(),
                                                         qualifiedName,
                                                         UnityCatalogPlaceholderProperty.MODEL_NAME.getPlaceholder(),
                                                         fullName,
                                                         UnityCatalogPlaceholderProperty.CATALOG_NAME.getPlaceholder() + "." + UnityCatalogPlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                                                         null,
                                                         deployedImplementationType.getDeployedImplementationType(),
                                                         PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholder(),
                                                         PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                                                         null,
                                                         null,
                                                         ActivityStatus.APPROVED,
                                                         additionalProperties,
                                                         null,
                                                         classifications);
        assert(guid.equals(assetGUID));

        String deployedImplementationTypeGUID = archiveHelper.getGUID(deployedImplementationType.getQualifiedName());

        archiveHelper.addCatalogTemplateRelationship(deployedImplementationTypeGUID, assetGUID);

        archiveHelper.addPlaceholderProperties(assetGUID,
                                               deployedImplementationType.getAssociatedTypeName(),
                                               assetGUID,
                                               deployedImplementationType.getAssociatedTypeName(),
                                               OpenMetadataType.ASSET.typeName,
                                               null,
                                               UnityCatalogPlaceholderProperty.getRegisteredModelPlaceholderPropertyTypes());
    }


    private void addUCModelVersionCatalogTemplate()
    {
        final String methodName = "addUCModelVersionCatalogTemplate";
        final String guid       = UnityCatalogTemplateType.OSS_UC_MODEL_VERSION_TEMPLATE.getTemplateGUID();

        DeployedImplementationTypeDefinition deployedImplementationType = UnityCatalogDeployedImplementationType.OSS_UC_REGISTERED_MODEL_VERSION;
        String                     fullName                             = UnityCatalogPlaceholderProperty.CATALOG_NAME.getPlaceholder() + "."
                + UnityCatalogPlaceholderProperty.SCHEMA_NAME.getPlaceholder() + "."
                + UnityCatalogPlaceholderProperty.MODEL_NAME.getPlaceholder();
        String                     qualifiedName                        = deployedImplementationType.getDeployedImplementationType() + "::"
                + PlaceholderProperty.SERVER_NETWORK_ADDRESS.getPlaceholder() + "::"
                + fullName + "::" + UnityCatalogPlaceholderProperty.MODEL_VERSION.getPlaceholder();

        Map<String,String> additionalProperties = new HashMap<>();
        additionalProperties.put(PlaceholderProperty.SERVER_NETWORK_ADDRESS.getName(), PlaceholderProperty.SERVER_NETWORK_ADDRESS.getPlaceholder());
        additionalProperties.put(UnityCatalogPlaceholderProperty.MODEL_VERSION_STATUS.getName(), UnityCatalogPlaceholderProperty.MODEL_VERSION_STATUS.getPlaceholder());
        additionalProperties.put(UnityCatalogPlaceholderProperty.MODEL_VERSION_SOURCE.getName(), UnityCatalogPlaceholderProperty.MODEL_VERSION_SOURCE.getPlaceholder());
        additionalProperties.put(UnityCatalogPlaceholderProperty.MODEL_VERSION_RUN_ID.getName(), UnityCatalogPlaceholderProperty.MODEL_VERSION_RUN_ID.getPlaceholder());
        additionalProperties.put(UnityCatalogPlaceholderProperty.STORAGE_LOCATION.getName(), UnityCatalogPlaceholderProperty.STORAGE_LOCATION.getPlaceholder());

        List<Classification> classifications    = new ArrayList<>();

        classifications.add(archiveHelper.getTemplateClassification(deployedImplementationType.getDeployedImplementationType() + " template",
                                                                    UnityCatalogTemplateType.OSS_UC_MODEL_VERSION_TEMPLATE.getTemplateDescription(),
                                                                    "6.4-SNAPSHOT",
                                                                    null,
                                                                    methodName));

        archiveHelper.setGUID(qualifiedName, guid);
        String assetGUID = archiveHelper.addProcessAsset(deployedImplementationType.getAssociatedTypeName(),
                                                         qualifiedName,
                                                         UnityCatalogPlaceholderProperty.MODEL_NAME.getPlaceholder() + "::" + UnityCatalogPlaceholderProperty.MODEL_VERSION.getPlaceholder(),
                                                         fullName,
                                                         UnityCatalogPlaceholderProperty.CATALOG_NAME.getPlaceholder() + "." + UnityCatalogPlaceholderProperty.SCHEMA_NAME.getPlaceholder(),
                                                         null,
                                                         deployedImplementationType.getDeployedImplementationType(),
                                                         PlaceholderProperty.VERSION_IDENTIFIER.getPlaceholder(),
                                                         PlaceholderProperty.DESCRIPTION.getPlaceholder(),
                                                         null,
                                                         null,
                                                         ActivityStatus.APPROVED,
                                                         additionalProperties,
                                                         null,
                                                         classifications);
        assert(guid.equals(assetGUID));

        String deployedImplementationTypeGUID = archiveHelper.getGUID(deployedImplementationType.getQualifiedName());

        archiveHelper.addCatalogTemplateRelationship(deployedImplementationTypeGUID, assetGUID);

        archiveHelper.addPlaceholderProperties(assetGUID,
                                               deployedImplementationType.getAssociatedTypeName(),
                                               assetGUID,
                                               deployedImplementationType.getAssociatedTypeName(),
                                               OpenMetadataType.ASSET.typeName,
                                               null,
                                               UnityCatalogPlaceholderProperty.getModelVersionPlaceholderPropertyTypes());
    }



    /**
     * Main program to initiate the archive writer for the connector types for data store connectors supported by
     * the Egeria project.
     *
     * @param args ignored
     */
    public static void main(String[] args)
    {
        try
        {
            UnityCatalogPackArchiveWriter archiveWriter = new UnityCatalogPackArchiveWriter();
            archiveWriter.writeOpenMetadataArchive();
        }
        catch (Exception error)
        {
            System.err.println("Exception: " + error);
            System.exit(-1);
        }
    }
}