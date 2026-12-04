/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.filesfvt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.controls.FilesTemplateType;
import org.odpi.openmetadata.adapters.connectors.mendel.MendelFolderCopyDetector;
import org.odpi.openmetadata.contentpacks.core.RequestTypeDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ConnectorContextBase;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ContentMatch;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataRelationship;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataRelationshipList;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.StatusIdentifier;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyComparisonOperator;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.SearchProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.TemplateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * FolderCopyFVT checks that a copy of a directory can be found from the content of its files.
 * <br><br>
 * A directory holds a design point, a complete copy of it made a little later, and a second copy in which one
 * result has been edited and a note added.  The directory is catalogued, and the fingerprint-folder request
 * type has the Folder Survey Service read every file and record the content fingerprints in the catalog.  The
 * comparison that the Mendel duplicate manager makes on each refresh is then run over the catalog: it links
 * the design point to each copy with a PeerDuplicateLink that says which is likely to be the original and
 * whether the copy is identical or has diverged.
 * <br><br>
 * The comparison is run directly, rather than by refreshing Mendel, because this suite's integration daemon
 * does not run Mendel.  The duplicate-fvt suite checks Mendel itself.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class FolderCopyFVT
{
    private static final String DETECTOR_NAME = "files-fvt-copy-detector";

    private final PropertyHelper propertyHelper = new PropertyHelper();


    /**
     * Catalogue a directory with copies in it, record the content fingerprints, and link the copies.
     *
     * @throws Exception the test failed
     */
    @Test
    @DisplayName("The copies of a directory are found from the content of their files")
    public void testFolderCopies() throws Exception
    {
        File folder   = FilesFvtTestSupport.folderUnderTest("foldercopy");
        File original = new File(folder, "dp003");
        File copy     = new File(folder, "copy_of_dp003");
        File edited   = new File(folder, "dp003_rerun");

        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();

        String              folderAssetGUID = null;
        Map<String, String> elementGUIDs    = new LinkedHashMap<>();

        try
        {
            /*
             * The design point, then - later, so that the file system records later creation times - its
             * copies.
             */
            this.writeDesignPoint(original, "{\"lift\": 1.2}");

            Thread.sleep(2000);

            this.writeDesignPoint(copy, "{\"lift\": 1.2}");
            this.writeDesignPoint(edited, "{\"lift\": 1.3}");

            Files.writeString(new File(edited, "notes.txt").toPath(), "rerun with a finer mesh", StandardCharsets.UTF_8);

            /*
             * Catalogue the directory and everything in it.
             */
            AssetClient     folderClient    = context.getAssetClient(OpenMetadataType.FILE_FOLDER.typeName);
            TemplateOptions templateOptions = new TemplateOptions(folderClient.getMetadataSourceOptions());

            templateOptions.setIsOwnAnchor(true);

            folderAssetGUID = folderClient.createAssetFromTemplate(templateOptions,
                                                                   FilesTemplateType.FILE_FOLDER_TEMPLATE.getTemplateGUID(),
                                                                   null,
                                                                   null,
                                                                   new HashMap<>(FilesFvtTestSupport.folderTemplatePlaceholders(folder)),
                                                                   null);

            assertNotNull(folderAssetGUID, "The folder was not catalogued.");

            this.runAction(RequestTypeDefinition.CATALOG_FILE_FOLDER, ActionTarget.NEW_ASSET.getName(), folderAssetGUID);

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            int expectedFiles = FilesFvtTestSupport.FILES_IN_FOLDER + FilesFvtTestSupport.FILES_IN_NESTED_FOLDER + 10;

            FilesFvtTestSupport.waitFor("the folder cataloguer to catalogue the files in " + folder.getName(),
                                         "files.fvt.refresh.timeout.seconds",
                                         180,
                                         () -> getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE.typeName).size() >= expectedFiles);

            /*
             * RECORD THE CONTENT FINGERPRINTS
             */
            this.runAction(RequestTypeDefinition.FINGERPRINT_FOLDER, ActionTarget.ANY_ASSET.getName(), folderAssetGUID);

            Map<String, OpenMetadataElement> catalogued = new HashMap<>();

            for (String typeName : List.of(OpenMetadataType.DATA_FILE.typeName, OpenMetadataType.FILE_FOLDER.typeName))
            {
                for (OpenMetadataElement element : getCatalogued(openMetadataStore, folder, typeName))
                {
                    String pathName = FilesFvtTestSupport.getStringProperty(element, OpenMetadataProperty.PATH_NAME.name);

                    if (pathName != null)
                    {
                        catalogued.put(pathName, element);
                        elementGUIDs.put(pathName, element.getElementGUID());
                    }
                }
            }

            OpenMetadataElement originalFolder = this.getElement(catalogued, original);
            OpenMetadataElement copyFolder     = this.getElement(catalogued, copy);
            OpenMetadataElement editedFolder   = this.getElement(catalogued, edited);

            String originalFingerprint = this.getFingerprint(originalFolder);

            assertNotNull(originalFingerprint, "The survey did not record a content fingerprint for " + original.getName());
            assertEquals(64, originalFingerprint.length(), "The fingerprint is a SHA-256 hash");
            assertEquals("SHA-256", FilesFvtTestSupport.getStringProperty(originalFolder, OpenMetadataProperty.FINGERPRINT_ALGORITHM.name));
            assertEquals(originalFingerprint, this.getFingerprint(copyFolder), "A complete copy has the same content fingerprint as the original");
            assertNotEquals(originalFingerprint, this.getFingerprint(editedFolder), "A copy that has been edited has a different content fingerprint");

            assertEquals(this.getFingerprint(this.getElement(catalogued, new File(original, "results"))),
                         this.getFingerprint(this.getElement(catalogued, new File(copy, "results"))),
                         "The directories beneath a copy have the same fingerprints as those beneath the original");
            assertEquals(this.getFingerprint(this.getElement(catalogued, new File(original, "input.csv"))),
                         this.getFingerprint(this.getElement(catalogued, new File(edited, "input.csv"))),
                         "A file that was not edited has the same fingerprint in both");
            assertNotEquals(this.getFingerprint(this.getElement(catalogued, new File(original, "results/kpis.json"))),
                            this.getFingerprint(this.getElement(catalogued, new File(edited, "results/kpis.json"))));
            assertNotNull(this.getFingerprint(openMetadataStore.getMetadataElementByGUID(folderAssetGUID)), "The surveyed directory has a fingerprint too");

            /*
             * COMPARE THE FINGERPRINTS
             * This is what Mendel does on each refresh.
             */
            MendelFolderCopyDetector detector = new MendelFolderCopyDetector(openMetadataStore, FilesFvtTestSupport.MAX_PAGE_SIZE, propertyHelper, DETECTOR_NAME, 50, null);

            detector.detectCopies(this.getDuplicateLinks(openMetadataStore));

            OpenMetadataRelationship copyLink = this.getDuplicateLink(openMetadataStore, originalFolder.getElementGUID(), copyFolder.getElementGUID());

            assertNotNull(copyLink, "The directory was not linked to its copy");
            assertEquals(ContentMatch.IDENTICAL.name(), this.getContentMatch(copyLink));
            assertEquals(originalFolder.getElementGUID(), this.getString(copyLink, OpenMetadataProperty.LIKELY_SOURCE_GUID), "The directory whose files were created first is the likely source");
            assertEquals(3, this.getInt(copyLink, OpenMetadataProperty.MEMBERS_MATCHED));
            assertEquals(StatusIdentifier.DISCOVERED.getOrdinal(), this.getInt(copyLink, OpenMetadataProperty.STATUS_IDENTIFIER));

            OpenMetadataRelationship editedLink = this.getDuplicateLink(openMetadataStore, originalFolder.getElementGUID(), editedFolder.getElementGUID());

            assertNotNull(editedLink, "The directory was not linked to the copy that was edited");
            assertEquals(ContentMatch.DIVERGED.name(), this.getContentMatch(editedLink));
            assertEquals(originalFolder.getElementGUID(), this.getString(editedLink, OpenMetadataProperty.LIKELY_SOURCE_GUID));
            assertEquals(2, this.getInt(editedLink, OpenMetadataProperty.MEMBERS_MATCHED));
            assertEquals(1, this.getInt(editedLink, OpenMetadataProperty.MEMBERS_DIFFERING));
            assertEquals(0, this.getInt(editedLink, OpenMetadataProperty.MEMBERS_ONLY_AT_END1));
            assertEquals(1, this.getInt(editedLink, OpenMetadataProperty.MEMBERS_ONLY_AT_END2));

            assertNull(this.getDuplicateLink(openMetadataStore,
                                             this.getElement(catalogued, new File(original, "results")).getElementGUID(),
                                             this.getElement(catalogued, new File(copy, "results")).getElementGUID()),
                       "The directories beneath two linked directories must not be linked as well");
            assertNull(this.getDuplicateLink(openMetadataStore, copyFolder.getElementGUID(), editedFolder.getElementGUID()),
                       "The edited copy is linked to the original, which stands for its identical copy");

            /*
             * THE COPY IS CHANGED
             * A second survey records what the copy holds now, and the link follows.
             */
            Files.writeString(new File(copy, "results/kpis.json").toPath(), "{\"lift\": 9.9}", StandardCharsets.UTF_8);

            this.runAction(RequestTypeDefinition.FINGERPRINT_FOLDER, ActionTarget.ANY_ASSET.getName(), folderAssetGUID);

            assertNotEquals(originalFingerprint, this.getFingerprint(openMetadataStore.getMetadataElementByGUID(copyFolder.getElementGUID())));
            assertEquals(originalFingerprint, this.getFingerprint(openMetadataStore.getMetadataElementByGUID(originalFolder.getElementGUID())));

            detector.detectCopies(this.getDuplicateLinks(openMetadataStore));

            copyLink = this.getDuplicateLink(openMetadataStore, originalFolder.getElementGUID(), copyFolder.getElementGUID());

            assertNotNull(copyLink);
            assertEquals(ContentMatch.DIVERGED.name(), this.getContentMatch(copyLink), "The link did not follow the change to the copy");
            assertEquals(2, this.getInt(copyLink, OpenMetadataProperty.MEMBERS_MATCHED));
            assertEquals(1, this.getInt(copyLink, OpenMetadataProperty.MEMBERS_DIFFERING));
        }
        finally
        {
            for (String elementGUID : elementGUIDs.values())
            {
                FilesFvtTestSupport.purgeElement(openMetadataStore, elementGUID);
            }

            if (folderAssetGUID != null)
            {
                FilesFvtTestSupport.purgeElement(openMetadataStore, folderAssetGUID);
            }
        }
    }


    private void writeDesignPoint(File directory, String kpis) throws Exception
    {
        File results = new File(directory, "results");

        assertTrue(results.mkdirs(), "Could not create " + results.getAbsolutePath());

        Files.writeString(new File(directory, "input.csv").toPath(), "parameter,value\npressure,150\n", StandardCharsets.UTF_8);
        Files.writeString(new File(results, "kpis.json").toPath(), kpis, StandardCharsets.UTF_8);
        Files.writeString(new File(results, "solver.txt").toPath(), "converged after 412 iterations", StandardCharsets.UTF_8);
    }


    private String getFingerprint(OpenMetadataElement element)
    {
        return FilesFvtTestSupport.getStringProperty(element, OpenMetadataProperty.FINGERPRINT.name);
    }


    private String getContentMatch(OpenMetadataRelationship duplicateLink)
    {
        return propertyHelper.getEnumPropertySymbolicName("files-fvt", OpenMetadataProperty.CONTENT_MATCH.name, duplicateLink.getRelationshipProperties(), "getContentMatch");
    }


    private String getString(OpenMetadataRelationship duplicateLink, OpenMetadataProperty property)
    {
        return propertyHelper.getStringProperty("files-fvt", property.name, duplicateLink.getRelationshipProperties(), "getString");
    }


    private int getInt(OpenMetadataRelationship duplicateLink, OpenMetadataProperty property)
    {
        return propertyHelper.getIntProperty("files-fvt", property.name, duplicateLink.getRelationshipProperties(), "getInt");
    }


    /**
     * Return the duplicate links in the catalog.
     *
     * @param openMetadataStore open metadata store
     * @return list of relationships
     * @throws Exception the retrieval failed
     */
    private List<OpenMetadataRelationship> getDuplicateLinks(OpenMetadataStore openMetadataStore) throws Exception
    {
        List<OpenMetadataRelationship> duplicateLinks = new ArrayList<>();
        int                            startFrom      = 0;

        while (true)
        {
            QueryOptions queryOptions = new QueryOptions();

            queryOptions.setForDuplicateProcessing(true);
            queryOptions.setStartFrom(startFrom);
            queryOptions.setPageSize(FilesFvtTestSupport.MAX_PAGE_SIZE);

            OpenMetadataRelationshipList page = openMetadataStore.findRelationshipsBetweenMetadataElements(OpenMetadataType.PEER_DUPLICATE_LINK.typeName,
                                                                                                           null,
                                                                                                           null,
                                                                                                           null,
                                                                                                           null,
                                                                                                           null,
                                                                                                           queryOptions);

            if ((page == null) || (page.getRelationships() == null) || (page.getRelationships().isEmpty()))
            {
                break;
            }

            duplicateLinks.addAll(page.getRelationships());

            startFrom = startFrom + FilesFvtTestSupport.MAX_PAGE_SIZE;
        }

        return duplicateLinks;
    }


    private OpenMetadataRelationship getDuplicateLink(OpenMetadataStore openMetadataStore,
                                                      String            firstGUID,
                                                      String            secondGUID) throws Exception
    {
        for (OpenMetadataRelationship duplicateLink : this.getDuplicateLinks(openMetadataStore))
        {
            String end1GUID = duplicateLink.getElementAtEnd1().getGUID();
            String end2GUID = duplicateLink.getElementAtEnd2().getGUID();

            if ((end1GUID.equals(firstGUID) && end2GUID.equals(secondGUID)) || (end1GUID.equals(secondGUID) && end2GUID.equals(firstGUID)))
            {
                return duplicateLink;
            }
        }

        return null;
    }


    /**
     * Run a governance action type from the content packs and wait for it to complete.
     *
     * @param requestType request type that the governance action type was built from
     * @param actionTargetName name of the action target
     * @param actionTargetGUID unique identifier of the action target
     * @throws Exception the action did not complete
     */
    private void runAction(RequestTypeDefinition requestType,
                           String                actionTargetName,
                           String                actionTargetGUID) throws Exception
    {
        String qualifiedName = FilesFvtTestSupport.governanceActionTypeQualifiedName(requestType);

        String engineActionGUID = new AutomatedCurationClient().initiateGovernanceActionType(qualifiedName,
                                                                                             new HashMap<>(),
                                                                                             List.of(FilesFvtTestSupport.newActionTarget(actionTargetName, actionTargetGUID)));

        new EngineActionWaiter().waitForCompletion(engineActionGUID, qualifiedName);
    }


    /**
     * Return the element catalogued for a file or directory.  The platform may see the tree under test at a
     * different path from this test, so the path names are matched from the tree downwards.
     *
     * @param catalogued map of path name to element
     * @param resource file or directory
     * @return element
     */
    private OpenMetadataElement getElement(Map<String, OpenMetadataElement> catalogued,
                                           File                             resource)
    {
        String pathInTree = resource.getAbsolutePath().substring(FilesFvtTestSupport.getDataDirectory().getAbsolutePath().length());

        for (Map.Entry<String, OpenMetadataElement> element : catalogued.entrySet())
        {
            if (element.getKey().endsWith(pathInTree))
            {
                return element.getValue();
            }
        }

        throw new AssertionError(resource.getAbsolutePath() + " was not catalogued; the catalogue holds " + catalogued.keySet());
    }


    /**
     * Return the elements of a type that are catalogued for the folder under test.
     *
     * @param openMetadataStore open metadata store
     * @param folder folder under test
     * @param typeName type of element
     * @return elements
     */
    private List<OpenMetadataElement> getCatalogued(OpenMetadataStore openMetadataStore,
                                                    File              folder,
                                                    String            typeName)
    {
        try
        {
            SearchProperties searchProperties = new SearchProperties();

            searchProperties.setConditions(propertyHelper.addStringProperty(null,
                                                                            OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                            folder.getName(),
                                                                            PropertyComparisonOperator.LIKE));

            QueryOptions queryOptions = new QueryOptions();

            queryOptions.setMetadataElementTypeName(typeName);
            queryOptions.setPageSize(FilesFvtTestSupport.MAX_PAGE_SIZE);

            List<OpenMetadataElement> found = openMetadataStore.findMetadataElements(searchProperties, null, queryOptions);

            if (found != null)
            {
                return found;
            }
        }
        catch (Exception error)
        {
            /*
             * Nothing found yet.
             */
        }

        return new ArrayList<>();
    }
}
