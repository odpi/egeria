/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.openlineagefvt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageInputDataSet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageOutputDataSet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageRunEvent;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.AssetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.DataFileCollectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.DataFileProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks that lineage for files is attached to the assets that the files connectors catalogue, whichever machine
 * reports it.  The files connectors record a file's canonical path name in resourceName and its OpenLineage
 * namespace in namespacePath.  The tests catalogue assets as those connectors do and then publish events:
 * <ul>
 *     <li>the same file reported in the "file" namespace and in a "file://{host}" namespace is one asset;</li>
 *     <li>a file inside a compound asset (a chunk of a Zarr store, which is not catalogued itself) is bound to
 *     the DataFileCollection for the store, and the lineage relationship records the paths of the chunks.</li>
 * </ul>
 */
@ExtendWith(OMAGPlatformExtension.class)
public class OpenLineageFileIdentityFVT
{
    private static final String ROOT          = "/shared/" + OpenLineageFvtTestSupport.TEST_MARKER + "/identity";
    private static final String KPI_FILE      = ROOT + "/run=7/kpi.csv";
    private static final String ZARR_STORE    = ROOT + "/run=7/fields.zarr";
    private static final String HOST_NAMESPACE = "file://hpc-login-01";

    private final PropertyHelper propertyHelper = new PropertyHelper();


    @Test
    @DisplayName("A catalogued file reported from two hosts is one asset with the lineage of both")
    void aFileReportedFromTwoHostsIsOneAsset() throws Exception
    {
        AssetClient assetClient = ConnectorContextFactory.newContext().getAssetClient();

        DataFileProperties fileProperties = new DataFileProperties();

        fileProperties.setQualifiedName(OpenMetadataType.DATA_FILE.typeName + "::shared:" + KPI_FILE);
        fileProperties.setDisplayName("kpi.csv");
        fileProperties.setPathName(KPI_FILE);
        fileProperties.setResourceName(KPI_FILE);
        fileProperties.setNamespacePath(OpenLineageEventFactory.FILE_NAMESPACE);

        String fileGUID = createAsset(assetClient, fileProperties);

        publishRun("identity.read_kpi_on_catalog_host", OpenLineageEventFactory.FILE_NAMESPACE, KPI_FILE, null, null);
        publishRun("identity.read_kpi_on_login_node", HOST_NAMESPACE, KPI_FILE, null, null);

        OpenMetadataRootElement firstProcess  = waitForProcess("identity.read_kpi_on_catalog_host");
        OpenMetadataRootElement secondProcess = waitForProcess("identity.read_kpi_on_login_node");

        OpenLineageFvtTestSupport.waitFor("the file to flow into the job that named it in the file namespace",
                                          () -> OpenLineageFvtTestSupport.areLinked(fileGUID, firstProcess.getElementHeader().getGUID(), OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName));
        OpenLineageFvtTestSupport.waitFor("the file to flow into the job that named it in a namespace with a host",
                                          () -> OpenLineageFvtTestSupport.areLinked(fileGUID, secondProcess.getElementHeader().getGUID(), OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName));

        assertNull(OpenLineageFvtTestSupport.getAsset(OpenLineageFvtTestSupport.assetQualifiedName(OpenMetadataType.DATA_FILE.typeName, OpenLineageEventFactory.FILE_NAMESPACE, KPI_FILE)),
                   "No second asset should be catalogued for a file that is already catalogued");
        assertNull(OpenLineageFvtTestSupport.getAsset(OpenLineageFvtTestSupport.assetQualifiedName(OpenMetadataType.DATA_FILE.typeName, HOST_NAMESPACE, KPI_FILE)),
                   "No second asset should be catalogued for a file reported from another host");

        /*
         * The identity recorded by the files connector is not replaced by what a producer reports.
         */
        OpenMetadataRootElement file = assetClient.getAssetByGUID(fileGUID, assetClient.getGetOptions());

        assertEquals(KPI_FILE, ((AssetProperties) file.getProperties()).getResourceName(), "The file's resourceName should be unchanged");
        assertEquals(OpenLineageEventFactory.FILE_NAMESPACE, ((AssetProperties) file.getProperties()).getNamespacePath(), "The file's namespacePath should be unchanged");
    }


    @Test
    @DisplayName("A file inside a compound asset is bound to the compound asset and its path is recorded on the lineage")
    void aFileInsideACompoundAssetIsBoundToIt() throws Exception
    {
        AssetClient assetClient = ConnectorContextFactory.newContext().getAssetClient();

        DataFileCollectionProperties storeProperties = new DataFileCollectionProperties();

        storeProperties.setQualifiedName(OpenMetadataType.DATA_FILE_COLLECTION.typeName + "::shared:" + ZARR_STORE);
        storeProperties.setDisplayName("fields.zarr");
        storeProperties.setResourceName(ZARR_STORE);
        storeProperties.setNamespacePath(OpenLineageEventFactory.FILE_NAMESPACE);

        String storeGUID = createAsset(assetClient, storeProperties);

        final String jobName = "identity.write_fields";

        publishRun(jobName, null, null, OpenLineageEventFactory.FILE_NAMESPACE, ZARR_STORE + "/c/0/0");

        OpenMetadataRootElement process = waitForProcess(jobName);

        OpenLineageFvtTestSupport.waitFor("the job to flow into the Zarr store",
                                          () -> getInnerPaths(process.getElementHeader().getGUID(), storeGUID).contains("c/0/0"));

        /*
         * A second run writes another chunk: the path is added to the same relationship.
         */
        publishRun(jobName, null, null, HOST_NAMESPACE, ZARR_STORE + "/c/0/1");

        OpenLineageFvtTestSupport.waitFor("the second chunk to be added to the lineage relationship",
                                          () -> getInnerPaths(process.getElementHeader().getGUID(), storeGUID).contains("c/0/1"));

        assertEquals(List.of("c/0/0", "c/0/1"), getInnerPaths(process.getElementHeader().getGUID(), storeGUID), "The lineage relationship should name both chunks, once each");

        int dataFlowCount = 0;

        for (RelatedMetadataElement related : OpenLineageFvtTestSupport.getRelatedElements(process.getElementHeader().getGUID(), 1, OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName))
        {
            if ((related.getElement() != null) && (storeGUID.equals(related.getElement().getElementGUID())))
            {
                dataFlowCount++;
            }
        }

        assertEquals(1, dataFlowCount, "There should be one DataFlow from the job to the Zarr store");

        assertNull(OpenLineageFvtTestSupport.getAsset(OpenLineageFvtTestSupport.assetQualifiedName(OpenMetadataType.DATA_FILE.typeName, OpenLineageEventFactory.FILE_NAMESPACE, ZARR_STORE + "/c/0/0")),
                   "A chunk of a compound asset should not be catalogued as a file");
        assertNull(OpenLineageFvtTestSupport.getAsset(OpenLineageFvtTestSupport.assetQualifiedName(OpenMetadataType.DATA_FILE.typeName, HOST_NAMESPACE, ZARR_STORE + "/c/0/1")),
                   "A chunk of a compound asset reported from another host should not be catalogued as a file");

        OpenMetadataRootElement store = assetClient.getAssetByGUID(storeGUID, assetClient.getGetOptions());

        assertEquals(ZARR_STORE, ((AssetProperties) store.getProperties()).getResourceName(), "The store's resourceName should not be replaced by the name of a chunk");
    }


    /**
     * Return the innerPaths of the DataFlow from the process to the data set.
     *
     * @param processGUID process at end 1
     * @param dataSetGUID data set at end 2
     * @return inner paths (empty if there is no relationship, or it has none)
     * @throws Exception repository problem
     */
    private List<String> getInnerPaths(String processGUID,
                                       String dataSetGUID) throws Exception
    {
        for (RelatedMetadataElement related : OpenLineageFvtTestSupport.getRelatedElements(processGUID, 1, OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName))
        {
            if ((related.getElement() != null) && (dataSetGUID.equals(related.getElement().getElementGUID())))
            {
                List<String> innerPaths = propertyHelper.getStringArrayProperty("openlineage-fvt",
                                                                                OpenMetadataProperty.INNER_PATHS.name,
                                                                                related.getRelationshipProperties(),
                                                                                "getInnerPaths");

                return (innerPaths == null) ? new ArrayList<>() : innerPaths;
            }
        }

        return new ArrayList<>();
    }


    /**
     * Wait for the process of a job.
     *
     * @param jobName job name
     * @return process
     * @throws Exception timed out or repository problem
     */
    private static OpenMetadataRootElement waitForProcess(String jobName) throws Exception
    {
        return OpenLineageFvtTestSupport.waitForAsset(OpenLineageFvtTestSupport.processQualifiedName(OpenLineageEventFactory.JOB_NAMESPACE, jobName),
                                                      "the process for job " + jobName + " to be catalogued");
    }


    /**
     * Publish the START and COMPLETE events of a run that reads and/or writes one file.
     *
     * @param jobName job name
     * @param inputNamespace namespace of the file read (null for none)
     * @param inputName path name of the file read
     * @param outputNamespace namespace of the file written (null for none)
     * @param outputName path name of the file written
     * @throws Exception unable to publish
     */
    private static void publishRun(String jobName,
                                   String inputNamespace,
                                   String inputName,
                                   String outputNamespace,
                                   String outputName) throws Exception
    {
        UUID    runId = UUID.randomUUID();
        Instant now   = Instant.now();

        for (String eventType : List.of("START", "COMPLETE"))
        {
            OpenLineageRunEvent event = OpenLineageEventFactory.runEvent(eventType, "START".equals(eventType) ? now.minusSeconds(30) : now, runId, jobName);

            if (inputNamespace != null)
            {
                OpenLineageInputDataSet input = new OpenLineageInputDataSet();

                input.setNamespace(inputNamespace);
                input.setName(inputName);

                event.setInputs(List.of(input));
            }

            if (outputNamespace != null)
            {
                OpenLineageOutputDataSet output = new OpenLineageOutputDataSet();

                output.setNamespace(outputNamespace);
                output.setName(outputName);

                event.setOutputs(List.of(output));
            }

            OpenLineageFvtTestSupport.publish(event);
        }
    }


    /**
     * Create and publish an asset that is its own anchor.
     *
     * @param assetClient client
     * @param properties properties of the asset
     * @return guid
     * @throws Exception repository problem
     */
    private static String createAsset(AssetClient     assetClient,
                                      AssetProperties properties) throws Exception
    {
        NewElementOptions newElementOptions = new NewElementOptions(assetClient.getMetadataSourceOptions());

        newElementOptions.setIsOwnAnchor(true);

        String guid = assetClient.createAsset(newElementOptions, null, properties, null);

        assetClient.publishElement(guid);

        return guid;
    }
}
