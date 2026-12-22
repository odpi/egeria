/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.unitycatalogfvt;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adapters.connectors.controls.UnityCatalogDeployedImplementationType;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.controls.UnityCatalogConfigurationProperty;
import org.odpi.openmetadata.adapters.connectors.unitycatalog.controls.UnityCatalogPlaceholderProperty;
import org.odpi.openmetadata.contentpacks.core.IntegrationConnectorDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opengovernance.properties.EngineActionElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.controls.PlaceholderProperty;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Provisions a catalog, then a schema inside it, then a volume inside that, by running the content pack's
 * provisioning processes, and checks that each one reaches the writable Unity Catalog server.
 * <br>
 * A provisioning process only describes the new resource in open metadata.  It is the synchronizers that create
 * it in Unity Catalog, and they find it by following particular relationships.  So a process that completes is
 * not enough: an element linked in the wrong place is never seen by a synchronizer, and nothing reports it.
 */
@ExtendWith(OMAGPlatformExtension.class)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class UnityCatalogProvisionFVT
{
    private static final String PROVISION_CATALOG_PROCESS = "Provision::UnityCatalogCatalog::GovernanceActionProcess";
    private static final String PROVISION_SCHEMA_PROCESS  = "Provision::UnityCatalogSchema::GovernanceActionProcess";
    private static final String PROVISION_VOLUME_PROCESS  = "Provision::UnityCatalogVolume::GovernanceActionProcess";

    private static final String SERVER_NAME     = UnityCatalogFvtTestSupport.serverUnderTestName("provision");
    private static final String NETWORK_ADDRESS = UnityCatalogFvtTestSupport.serverNetworkAddress(UnityCatalogFvtTestSupport.getWritableHostURL(),
                                                                                                  UnityCatalogFvtTestSupport.getWritablePort());

    private static final String CATALOG     = UnityCatalogFvtTestSupport.fixtureCatalogName("provision");
    private static final String SCHEMA      = "new_schema";
    private static final String VOLUME      = "new_volume";
    private static final String DESCRIPTION = "Provisioned from open metadata.";

    private static String serverGUID = null;


    /**
     * Remove any catalog that a killed run left behind.
     *
     * @throws Exception the writable server is not usable, which is fatal to the class
     */
    @BeforeAll
    static void removeLeftovers() throws Exception
    {
        UnityCatalogFvtTestSupport.deleteWritableCatalog(CATALOG);
    }


    /**
     * Remove the provisioned catalog from the writable server and the server asset from open metadata.
     *
     * @throws Exception the catalog could not be removed
     */
    @AfterAll
    static void removeProvisionedCatalog() throws Exception
    {
        if (serverGUID != null)
        {
            UnityCatalogFvtTestSupport.purgeElement(ConnectorContextFactory.newContext(DeleteMethod.PURGE).getOpenMetadataStore(), serverGUID);
        }

        UnityCatalogFvtTestSupport.deleteWritableCatalog(CATALOG);
    }


    /**
     * Catalogue the writable server, provision a catalog for it, and check that the catalog is created in Unity
     * Catalog and handed on to the inside-catalog synchronizer.
     *
     * @throws Exception the catalog was not provisioned
     */
    @Test
    @Order(1)
    @DisplayName("A provisioned catalog is created in Unity Catalog")
    public void testCatalogIsProvisioned() throws Exception
    {
        Map<String, String> serverParameters = new HashMap<>(UnityCatalogFvtTestSupport.serverTemplatePlaceholders(SERVER_NAME,
                                                                                                                 UnityCatalogFvtTestSupport.getWritableHostURL(),
                                                                                                                 UnityCatalogFvtTestSupport.getWritablePort()));

        serverParameters.put(UnityCatalogConfigurationProperty.INCLUDE_CATALOG_NAMES.getName(), CATALOG);

        serverGUID = EngineActionWaiter.getActionTargetGUID(runProcess(UnityCatalogServerCatalogFVT.CREATE_AS_CATALOG_TARGET_PROCESS, serverParameters),
                                                            ActionTarget.NEW_ASSET.getName());

        assertNotNull(serverGUID, "The create-as-catalog-target process recorded no asset.");

        Map<String, String> catalogParameters = getCommonParameters();

        catalogParameters.put(UnityCatalogPlaceholderProperty.SERVER_QUALIFIED_NAME.getName(), UnityCatalogFvtTestSupport.serverAssetQualifiedName(SERVER_NAME));

        runProcess(PROVISION_CATALOG_PROCESS, catalogParameters);

        refresh(IntegrationConnectorDefinition.UC_SERVER_CATALOGUER);

        waitForUnityCatalog("/catalogs/" + CATALOG, "catalog " + CATALOG);

        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        UnityCatalogFvtTestSupport.waitFor("catalog " + CATALOG + " to be handed to " + IntegrationConnectorDefinition.UC_CATALOG_CATALOGUER.getDisplayName(),
                                           () -> UnityCatalogServerCatalogFVT.getCatalogTargetNames(openMetadataStore,
                                                                                                    IntegrationConnectorDefinition.UC_CATALOG_CATALOGUER,
                                                                                                    serverGUID).contains(CATALOG));
    }


    /**
     * Provision a schema in the new catalog and check that it is created in Unity Catalog.
     *
     * @throws Exception the schema was not provisioned
     */
    @Test
    @Order(2)
    @DisplayName("A provisioned schema is created in Unity Catalog")
    public void testSchemaIsProvisioned() throws Exception
    {
        Map<String, String> schemaParameters = getCommonParameters();

        schemaParameters.put(UnityCatalogPlaceholderProperty.SCHEMA_NAME.getName(), SCHEMA);

        runProcess(PROVISION_SCHEMA_PROCESS, schemaParameters);

        refresh(IntegrationConnectorDefinition.UC_CATALOG_CATALOGUER);

        waitForUnityCatalog("/schemas/" + CATALOG + "." + SCHEMA, "schema " + SCHEMA);
    }


    /**
     * Provision a volume in the new schema and check that it is created in Unity Catalog.
     *
     * @throws Exception the volume was not provisioned
     */
    @Test
    @Order(3)
    @DisplayName("A provisioned volume is created in Unity Catalog")
    public void testVolumeIsProvisioned() throws Exception
    {
        String storageLocation = "/tmp/" + CATALOG + "/" + SCHEMA + "/" + VOLUME;

        Map<String, String> volumeParameters = getCommonParameters();

        volumeParameters.put(UnityCatalogPlaceholderProperty.SCHEMA_NAME.getName(), SCHEMA);
        volumeParameters.put(UnityCatalogPlaceholderProperty.VOLUME_NAME.getName(), VOLUME);
        volumeParameters.put(UnityCatalogPlaceholderProperty.VOLUME_TYPE.getName(), "EXTERNAL");
        volumeParameters.put(UnityCatalogPlaceholderProperty.STORAGE_LOCATION.getName(), storageLocation);
        volumeParameters.put(UnityCatalogPlaceholderProperty.LOCAL_STORAGE_LOCATION.getName(), storageLocation);
        volumeParameters.put(PlaceholderProperty.DIRECTORY_PATH_NAME.getName(), storageLocation);

        runProcess(PROVISION_VOLUME_PROCESS, volumeParameters);

        refresh(IntegrationConnectorDefinition.UC_CATALOG_CATALOGUER);

        waitForUnityCatalog("/volumes/" + CATALOG + "." + SCHEMA + "." + VOLUME, "volume " + VOLUME);
    }


    /**
     * A second refresh finds each element in both places.  It must leave them alone rather than remove or repeat them.
     *
     * @throws Exception an element was lost
     */
    @Test
    @Order(4)
    @DisplayName("Provisioned elements survive a further refresh")
    public void testProvisionedElementsSurviveRefresh() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        refresh(IntegrationConnectorDefinition.UC_SERVER_CATALOGUER);
        refresh(IntegrationConnectorDefinition.UC_CATALOG_CATALOGUER);

        waitForUnityCatalog("/volumes/" + CATALOG + "." + SCHEMA + "." + VOLUME, "volume " + VOLUME);

        UnityCatalogFvtTestSupport.waitForElement(openMetadataStore, qualifiedName(UnityCatalogDeployedImplementationType.OSS_UC_CATALOG, CATALOG), "catalog " + CATALOG);
        UnityCatalogFvtTestSupport.waitForElement(openMetadataStore, qualifiedName(UnityCatalogDeployedImplementationType.OSS_UC_SCHEMA, CATALOG + "." + SCHEMA), "schema " + SCHEMA);
        UnityCatalogFvtTestSupport.waitForElement(openMetadataStore, qualifiedName(UnityCatalogDeployedImplementationType.OSS_UC_VOLUME, CATALOG + "." + SCHEMA + "." + VOLUME), "volume " + VOLUME);
    }


    /**
     * The synchronizers work on behalf of the server's metadata collection, and an element can only be changed by
     * its owner.  So the schema and the volume need to belong to that collection, as they would if they had been
     * catalogued from Unity Catalog.
     *
     * @throws Exception an element could not be read
     */
    @Test
    @Order(5)
    @DisplayName("Provisioned elements belong to the server's metadata collection")
    public void testProvisionedElementsBelongToServerCollection() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        OpenMetadataElement metadataCollection = UnityCatalogFvtTestSupport.waitForElement(openMetadataStore,
                                                                                           UnityCatalogFvtTestSupport.serverAssetQualifiedName(SERVER_NAME) + "_metadataCollection",
                                                                                           "the server's metadata collection");

        String metadataCollectionId = UnityCatalogFvtTestSupport.getStringProperty(metadataCollection, OpenMetadataProperty.MANAGED_METADATA_COLLECTION_ID.name);

        assertNotNull(metadataCollectionId, "The server's metadata collection has no identifier.");

        OpenMetadataElement schema = UnityCatalogFvtTestSupport.waitForElement(openMetadataStore,
                                                                               qualifiedName(UnityCatalogDeployedImplementationType.OSS_UC_SCHEMA, CATALOG + "." + SCHEMA),
                                                                               "schema " + SCHEMA);
        OpenMetadataElement volume = UnityCatalogFvtTestSupport.waitForElement(openMetadataStore,
                                                                               qualifiedName(UnityCatalogDeployedImplementationType.OSS_UC_VOLUME, CATALOG + "." + SCHEMA + "." + VOLUME),
                                                                               "volume " + VOLUME);

        assertEquals(metadataCollectionId, schema.getOrigin().getHomeMetadataCollectionId(), "The schema has the wrong owner.");
        assertEquals(metadataCollectionId, volume.getOrigin().getHomeMetadataCollectionId(), "The volume has the wrong owner.");
    }


    /**
     * Open metadata is the master of a provisioned element, so one that is dropped in Unity Catalog is created again.
     *
     * @throws Exception the volume was not restored
     */
    @Test
    @Order(6)
    @DisplayName("A provisioned volume dropped in Unity Catalog is created again")
    public void testDroppedVolumeIsRestored() throws Exception
    {
        UnityCatalogFvtTestSupport.deleteWritableVolume(CATALOG, SCHEMA, VOLUME);

        refresh(IntegrationConnectorDefinition.UC_CATALOG_CATALOGUER);

        waitForUnityCatalog("/volumes/" + CATALOG + "." + SCHEMA + "." + VOLUME, "volume " + VOLUME);
    }


    /**
     * Return the request parameters that every provisioning process needs.
     *
     * @return request parameters
     */
    private static Map<String, String> getCommonParameters()
    {
        Map<String, String> requestParameters = new HashMap<>();

        requestParameters.put(PlaceholderProperty.SERVER_NETWORK_ADDRESS.getName(), NETWORK_ADDRESS);
        requestParameters.put(UnityCatalogPlaceholderProperty.CATALOG_NAME.getName(), CATALOG);
        requestParameters.put(PlaceholderProperty.VERSION_IDENTIFIER.getName(), "0.3");
        requestParameters.put(PlaceholderProperty.DESCRIPTION.getName(), DESCRIPTION);

        return requestParameters;
    }


    /**
     * Run a governance action process to completion.
     *
     * @param processQualifiedName process to run
     * @param requestParameters values for the process
     * @return the steps that ran
     * @throws Exception a step failed or the process did not finish
     */
    private static List<EngineActionElement> runProcess(String              processQualifiedName,
                                                        Map<String, String> requestParameters) throws Exception
    {
        String processInstanceGUID = new AutomatedCurationClient().initiateGovernanceActionProcess(processQualifiedName, requestParameters, null);

        assertNotNull(processInstanceGUID, "The Automated Curation service returned no process instance to follow.");

        return new EngineActionWaiter().waitForProcess(processInstanceGUID, processQualifiedName);
    }


    /**
     * Refresh one of the synchronizers.
     *
     * @param connector synchronizer to refresh
     * @throws Exception the integration daemon could not be reached
     */
    private static void refresh(IntegrationConnectorDefinition connector) throws Exception
    {
        OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnector(connector.getConnectorName());
    }


    /**
     * Wait for a resource to appear on the writable Unity Catalog server, and check its description arrived with it.
     *
     * @param path path of the resource in the Unity Catalog API
     * @param description what the resource is, used in the failure message
     * @throws Exception it was never created
     */
    private static void waitForUnityCatalog(String path,
                                            String description) throws Exception
    {
        UnityCatalogFvtTestSupport.waitFor(description + " to be created in Unity Catalog",
                                           () -> UnityCatalogFvtTestSupport.getWritableResource(path) != null);

        assertEquals(DESCRIPTION, UnityCatalogFvtTestSupport.getWritableResource(path).path("comment").asText());
    }


    /**
     * Build the qualified name the synchronizers give an element on the writable server.
     *
     * @param type deployed implementation type
     * @param fullName Unity Catalog full name
     * @return qualified name
     */
    private static String qualifiedName(UnityCatalogDeployedImplementationType type,
                                        String                                 fullName)
    {
        return UnityCatalogFvtTestSupport.ucElementQualifiedName(type, NETWORK_ADDRESS, fullName);
    }
}
