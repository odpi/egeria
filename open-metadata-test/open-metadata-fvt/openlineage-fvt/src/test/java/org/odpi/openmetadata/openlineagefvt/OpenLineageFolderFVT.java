/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.openlineagefvt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adapters.connectors.controls.FileStoreDeployedImplementationType;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageDataSetFacets;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageInputDataSet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageLifecycleStateChangeDataSetFacet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageLifecycleStateChangeDataSetFacetPreviousIdentifier;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageOutputDataSet;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageRunEvent;
import org.odpi.openmetadata.frameworks.integration.openlineage.OpenLineageStorageDataSetFacet;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.AssetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;


/**
 * Verifies how datasets in a file store are recognized as folders.  OpenLineage's Java library removes the slash
 * from the end of a folder's name, so the cataloguer also uses the dataset's storage layer and whether its name has a
 * file extension - and treats the name with and without the slash as the same folder.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class OpenLineageFolderFVT
{
    private static final String NAMESPACE = "s3://openlineage-fvt-folders";


    @Test
    @DisplayName("Folders are recognized from a trailing slash, a table format or a name with no file extension")
    void foldersAreRecognized() throws Exception
    {
        OpenLineageOutputDataSet table = output("tables/orders.v2");

        OpenLineageStorageDataSetFacet storage = new OpenLineageStorageDataSetFacet();

        storage.setStorageLayer("delta");
        storage.setFileFormat("parquet");

        table.setFacets(new OpenLineageDataSetFacets());
        table.getFacets().setStorage(storage);

        publishRun("folders.recognize", null, List.of(output("landing/slash/"), output("landing/noslash"), table, output("landing/orders.csv")));

        for (String folderName : List.of("landing/slash/", "landing/noslash", "tables/orders.v2"))
        {
            assertEquals(FileStoreDeployedImplementationType.AMAZON_S3_FOLDER.getDeployedImplementationType(),
                         technologyType(waitForAsset(OpenMetadataType.DATA_FOLDER.typeName, folderName)),
                         folderName + " should be an Amazon S3 folder");
        }

        assertEquals(FileStoreDeployedImplementationType.AMAZON_S3_OBJECT.getDeployedImplementationType(),
                     technologyType(waitForAsset(OpenMetadataType.DATA_FILE.typeName, "landing/orders.csv")),
                     "A name with a file extension should be an Amazon S3 object");
    }


    @Test
    @DisplayName("A folder named with and without the trailing slash is catalogued once")
    void trailingSlashDoesNotDuplicateTheFolder() throws Exception
    {
        checkSameFolder("folders.slash_first", "landing/returns/", "landing/returns");
        checkSameFolder("folders.slash_second", "landing/refunds", "landing/refunds/");
    }


    @Test
    @DisplayName("A rename that takes a file's extension away updates the existing asset")
    void renameKeepsTheAsset() throws Exception
    {
        publishRun("folders.before_rename", null, List.of(output("landing/stock.csv")));

        String guid = waitForAsset(OpenMetadataType.DATA_FILE.typeName, "landing/stock.csv").getElementHeader().getGUID();

        OpenLineageLifecycleStateChangeDataSetFacetPreviousIdentifier previousIdentifier = new OpenLineageLifecycleStateChangeDataSetFacetPreviousIdentifier();

        previousIdentifier.setNamespace(NAMESPACE);
        previousIdentifier.setName("landing/stock.csv");

        OpenLineageLifecycleStateChangeDataSetFacet change = new OpenLineageLifecycleStateChangeDataSetFacet();

        change.setLifecycleStateChange("RENAME");
        change.setPreviousIdentifier(previousIdentifier);

        OpenLineageOutputDataSet renamed = output("landing/stock");

        renamed.setFacets(new OpenLineageDataSetFacets());
        renamed.getFacets().setLifecycleStateChange(change);

        publishRun("folders.rename", null, List.of(renamed));

        assertEquals(guid, waitForAsset(OpenMetadataType.DATA_FILE.typeName, "landing/stock").getElementHeader().getGUID(),
                     "The rename should update the existing asset");
        assertNull(getAsset(OpenMetadataType.DATA_FILE.typeName, "landing/stock.csv"), "The old name should be gone");
        assertNull(getAsset(OpenMetadataType.DATA_FOLDER.typeName, "landing/stock"), "The rename should not create a second asset");
    }


    /**
     * Write a folder using one spelling of its name, read it using the other, and check that both runs are linked to
     * the same asset.
     *
     * @param jobName start of the job names
     * @param firstName name when the folder is written
     * @param secondName name when the folder is read
     * @throws Exception test failure
     */
    private static void checkSameFolder(String jobName,
                                        String firstName,
                                        String secondName) throws Exception
    {
        publishRun(jobName + ".write", null, List.of(output(firstName)));

        String folderGUID = waitForAsset(OpenMetadataType.DATA_FOLDER.typeName, firstName).getElementHeader().getGUID();

        OpenLineageInputDataSet input = new OpenLineageInputDataSet();

        input.setNamespace(NAMESPACE);
        input.setName(secondName);

        publishRun(jobName + ".read", List.of(input), null);

        String processGUID = OpenLineageFvtTestSupport.waitForAsset(OpenLineageFvtTestSupport.processQualifiedName(OpenLineageEventFactory.JOB_NAMESPACE, jobName + ".read"),
                                                                    "the job that reads " + secondName).getElementHeader().getGUID();

        OpenLineageFvtTestSupport.waitFor("the folder written as " + firstName + " to flow into the job that reads " + secondName,
                                          () -> OpenLineageFvtTestSupport.areLinked(folderGUID, processGUID, OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName));

        assertNull(getAsset(OpenMetadataType.DATA_FOLDER.typeName, secondName), "There should be no second folder for " + secondName);
        assertNull(getAsset(OpenMetadataType.DATA_FILE.typeName, secondName), "There should be no file for " + secondName);
    }


    private static OpenLineageOutputDataSet output(String name)
    {
        OpenLineageOutputDataSet output = new OpenLineageOutputDataSet();

        output.setNamespace(NAMESPACE);
        output.setName(name);

        return output;
    }


    private static void publishRun(String                         jobName,
                                   List<OpenLineageInputDataSet>  inputs,
                                   List<OpenLineageOutputDataSet> outputs) throws Exception
    {
        OpenLineageRunEvent event = OpenLineageEventFactory.runEvent("COMPLETE", Instant.now(), UUID.randomUUID(), jobName);

        event.setInputs(inputs);
        event.setOutputs(outputs);

        OpenLineageFvtTestSupport.publish(event);
    }


    private static OpenMetadataRootElement waitForAsset(String typeName,
                                                        String name) throws Exception
    {
        return OpenLineageFvtTestSupport.waitForAsset(OpenLineageFvtTestSupport.assetQualifiedName(typeName, NAMESPACE, name), typeName + " " + name + " to be catalogued");
    }


    private static OpenMetadataRootElement getAsset(String typeName,
                                                    String name) throws Exception
    {
        return OpenLineageFvtTestSupport.getAsset(OpenLineageFvtTestSupport.assetQualifiedName(typeName, NAMESPACE, name));
    }


    private static String technologyType(OpenMetadataRootElement asset)
    {
        return ((AssetProperties) asset.getProperties()).getDeployedImplementationType();
    }
}
