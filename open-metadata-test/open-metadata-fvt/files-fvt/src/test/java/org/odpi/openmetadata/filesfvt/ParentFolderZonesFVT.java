/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.filesfvt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.ParentFolder;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.controls.FilesTemplateType;
import org.odpi.openmetadata.contentpacks.core.RequestTypeDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ConnectorContextBase;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyComparisonOperator;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.SearchProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.TemplateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * ParentFolderZonesFVT catalogues a folder in restricted governance zones, hands it to the General Folder
 * Cataloguer and checks that every file the cataloguer finds beneath it is created in the same zones.
 * <br>
 * The folder holds files directly, and a nested directory with a file of its own.  The nested directory is
 * not catalogued when the test starts - it stands for a directory that a job creates inside a restricted one,
 * such as <code>postproc_attempt=02/</code>.  The cataloguer catalogues it as a folder in the zones of the
 * folder above, links it to that folder, and then catalogues its file in the same zones, linked to the new
 * folder.
 * <br>
 * When a file, or a whole directory, is removed from disk the cataloguer removes it from the catalogue.
 * <br>
 * This suite runs without a metadata security connector, so it checks the zones that each file is given
 * rather than who is able to see it.  The zones are set by the request that creates the file, which is what
 * makes the file invisible outside of its zones from the start.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class ParentFolderZonesFVT
{
    private static final RequestTypeDefinition CATALOG_FILE_FOLDER = RequestTypeDefinition.CATALOG_FILE_FOLDER;

    private static final List<String> RESTRICTED_ZONES = List.of(FilesFvtTestSupport.TEST_MARKER + "-restricted",
                                                                 FilesFvtTestSupport.TEST_MARKER + "-project");

    private final PropertyHelper propertyHelper = new PropertyHelper();


    @Test
    @DisplayName("Files catalogued beneath a zoned folder are created in the folder's zones")
    public void testFilesTakeZonesFromParentFolder() throws Exception
    {
        File folder       = FilesFvtTestSupport.folderUnderTest("zones");
        File nestedFolder = new File(folder, FilesFvtTestSupport.NESTED_FOLDER_NAME);

        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();

        String       folderAssetGUID  = null;
        String       nestedFolderGUID = null;
        List<String> fileGUIDs        = new ArrayList<>();

        try
        {
            assertTrue(nestedFolder.isDirectory(),
                       "The folder under test was not built: " + nestedFolder.getAbsolutePath());

            /*
             * Catalogue the folder in the restricted zones.  It is catalogued with its path on this machine,
             * which is not the path the cataloguer records for the files (that one starts at the cataloguer's
             * canonical mount point).  The cataloguer still knows this is the folder for the directory
             * because it is its catalog target.
             */
            Map<String, String> placeholders = new HashMap<>(FilesFvtTestSupport.folderTemplatePlaceholders(folder));

            AssetClient     folderClient    = context.getAssetClient(OpenMetadataType.FILE_FOLDER.typeName);
            TemplateOptions templateOptions = new TemplateOptions(folderClient.getMetadataSourceOptions());

            templateOptions.setIsOwnAnchor(true);

            folderAssetGUID = folderClient.createAssetFromTemplate(templateOptions,
                                                                   FilesTemplateType.FILE_FOLDER_TEMPLATE.getTemplateGUID(),
                                                                   null,
                                                                   ParentFolder.addZoneMembership(null, RESTRICTED_ZONES),
                                                                   placeholders,
                                                                   null);

            assertNotNull(folderAssetGUID, "The restricted folder was not catalogued.");

            assertEquals(RESTRICTED_ZONES,
                         getZones(openMetadataStore.getMetadataElementByGUID(folderAssetGUID)),
                         "The folder was not created in the zones the test asked for, so it cannot pass them on.");

            /*
             * Hand it to the cataloguer and make the integration daemon run it.
             */
            String catalogActionGUID = new AutomatedCurationClient().initiateGovernanceActionType(
                    FilesFvtTestSupport.governanceActionTypeQualifiedName(CATALOG_FILE_FOLDER),
                    new HashMap<>(),
                    List.of(FilesFvtTestSupport.newActionTarget(ActionTarget.NEW_ASSET.getName(), folderAssetGUID)));

            new EngineActionWaiter().waitForCompletion(catalogActionGUID,
                                                        FilesFvtTestSupport.governanceActionTypeQualifiedName(CATALOG_FILE_FOLDER));

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            int expectedFiles = FilesFvtTestSupport.FILES_IN_FOLDER + FilesFvtTestSupport.FILES_IN_NESTED_FOLDER;

            List<OpenMetadataElement> catalogued = new ArrayList<>();

            FilesFvtTestSupport.waitFor("the folder cataloguer to catalogue the files in " + folder.getName(),
                                         "files.fvt.refresh.timeout.seconds",
                                         180,
                                         () ->
                                         {
                                             catalogued.clear();
                                             catalogued.addAll(getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE.typeName));

                                             return catalogued.size() >= expectedFiles;
                                         });

            assertEquals(expectedFiles, catalogued.size(),
                         "The folder cataloguer should have catalogued " + expectedFiles + " files beneath " + folder.getName() + ".");

            int nestedFiles = 0;

            for (OpenMetadataElement file : catalogued)
            {
                fileGUIDs.add(file.getElementGUID());

                String pathName = FilesFvtTestSupport.getStringProperty(file, OpenMetadataProperty.PATH_NAME.name);

                /*
                 * Every file is in exactly the folder's zones, however far beneath the folder it is.
                 */
                assertEquals(RESTRICTED_ZONES, getZones(file),
                             pathName + " was not created in the zones of the catalogued folder above it.");

                /*
                 * The file's OpenLineage identity is its path name in the file namespace, so that lineage
                 * reported for the file from any machine is attached to it.
                 */
                assertEquals(pathName, FilesFvtTestSupport.getStringProperty(file, OpenMetadataProperty.RESOURCE_NAME.name),
                             pathName + " does not record its path name as its resourceName.");
                assertEquals("file", FilesFvtTestSupport.getStringProperty(file, OpenMetadataProperty.NAMESPACE_PATH.name),
                             pathName + " does not record the file namespace as its namespacePath.");

                List<String> parentFolderGUIDs = getLinkedFolderGUIDs(openMetadataStore, file.getElementGUID(), OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName);

                /*
                 * The cataloguer records the path beneath its canonical mount point, so the nested directory
                 * is recognised by its name rather than by its path on this machine.
                 */
                if (pathName.contains(File.separator + FilesFvtTestSupport.NESTED_FOLDER_NAME + File.separator))
                {
                    nestedFiles++;

                    /*
                     * The nested directory was not catalogued, so the cataloguer created a folder for it - in
                     * the zones of the folder above, and linked to it - and linked the file to the new folder.
                     */
                    assertEquals(1, parentFolderGUIDs.size(),
                                 pathName + " should be linked to the folder that the cataloguer created for its directory; it is linked to " + parentFolderGUIDs);

                    nestedFolderGUID = parentFolderGUIDs.get(0);

                    assertFalse(folderAssetGUID.equals(nestedFolderGUID),
                                pathName + " is linked to the top-level folder rather than to a folder for its own directory.");

                    OpenMetadataElement nestedFolderElement = openMetadataStore.getMetadataElementByGUID(nestedFolderGUID);

                    assertEquals(RESTRICTED_ZONES, getZones(nestedFolderElement),
                                 "The folder created for the nested directory was not created in the zones of the folder above it.");

                    assertEquals(FilesFvtTestSupport.getStringProperty(nestedFolderElement, OpenMetadataProperty.PATH_NAME.name),
                                 FilesFvtTestSupport.getStringProperty(nestedFolderElement, OpenMetadataProperty.RESOURCE_NAME.name),
                                 "The folder created for the nested directory does not record its path name as its resourceName.");
                    assertEquals("file", FilesFvtTestSupport.getStringProperty(nestedFolderElement, OpenMetadataProperty.NAMESPACE_PATH.name),
                                 "The folder created for the nested directory does not record the file namespace as its namespacePath.");

                    assertEquals(List.of(folderAssetGUID),
                                 getLinkedFolderGUIDs(openMetadataStore, nestedFolderGUID, OpenMetadataType.FOLDER_HIERARCHY_RELATIONSHIP.typeName),
                                 "The folder created for the nested directory should be linked to the folder above it with a FolderHierarchy relationship.");
                }
                else
                {
                    assertEquals(List.of(folderAssetGUID), parentFolderGUIDs,
                                 pathName + " sits directly in the catalogued folder and should be linked to it with a NestedFile relationship.");
                }
            }

            assertEquals(FilesFvtTestSupport.FILES_IN_NESTED_FOLDER, nestedFiles,
                         "The file in the nested directory was not found, so the case of a new directory inside a restricted one was not tested.");

            /*
             * Linking the files and folders together is what lets the cataloguer notice that something has
             * gone: on each refresh it checks that everything linked beneath the monitored folder still
             * exists.  Remove one file, and the whole nested directory, and refresh.  They leave the
             * catalogue; the files that still exist stay, with a single link to their folder.  (The files are
             * recorded beneath the cataloguer's canonical mount point, so this also checks that it looks for
             * them where they really are.)
             */
            File removedFile = new File(folder, "notes.txt");

            assertTrue(removedFile.delete(), "Could not remove " + removedFile.getAbsolutePath());

            File[] nestedFilesOnDisk = nestedFolder.listFiles();

            assertNotNull(nestedFilesOnDisk, "Could not list " + nestedFolder.getAbsolutePath());

            for (File nestedFile : nestedFilesOnDisk)
            {
                assertTrue(nestedFile.delete(), "Could not remove " + nestedFile.getAbsolutePath());
            }

            assertTrue(nestedFolder.delete(), "Could not remove " + nestedFolder.getAbsolutePath());

            /*
             * One absence is not enough for the cataloguer to remove a catalog entry: the first refresh reports the
             * missing file and directory, and the second one removes them.  MissingResourceFVT covers the report.
             */
            final String reportedFolderGUID = nestedFolderGUID;

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            FilesFvtTestSupport.waitFor("the folder cataloguer to report that " + nestedFolder.getName() + " is missing",
                                         "files.fvt.refresh.timeout.seconds",
                                         180,
                                         () ->
                                         {
                                             RelatedMetadataElementList reports = openMetadataStore.getRelatedMetadataElements(reportedFolderGUID,
                                                                                                                                2,
                                                                                                                                OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName,
                                                                                                                                0,
                                                                                                                                FilesFvtTestSupport.MAX_PAGE_SIZE);

                                             return (reports != null) && (reports.getElementList() != null) && (! reports.getElementList().isEmpty());
                                         });

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            int expectedRemaining = FilesFvtTestSupport.FILES_IN_FOLDER - 1;

            List<OpenMetadataElement> remaining = new ArrayList<>();

            FilesFvtTestSupport.waitFor("the folder cataloguer to remove " + removedFile.getName() + " and " + nestedFolder.getName() + " from the catalogue",
                                         "files.fvt.refresh.timeout.seconds",
                                         180,
                                         () ->
                                         {
                                             remaining.clear();
                                             remaining.addAll(getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE.typeName));

                                             return (remaining.size() == expectedRemaining) &&
                                                    (getCatalogued(openMetadataStore, folder, OpenMetadataType.FILE_FOLDER.typeName).size() == 1);
                                         });

            assertEquals(expectedRemaining, remaining.size(),
                         "Removing a file and a directory holding one file should remove two files; the files that still exist must stay catalogued.");

            assertEquals(1, getCatalogued(openMetadataStore, folder, OpenMetadataType.FILE_FOLDER.typeName).size(),
                         "The folder for the nested directory should have left the catalogue with its directory, leaving only the top-level folder.");

            for (OpenMetadataElement file : remaining)
            {
                String pathName = FilesFvtTestSupport.getStringProperty(file, OpenMetadataProperty.PATH_NAME.name);

                assertFalse(pathName.endsWith(removedFile.getName()),
                            removedFile.getName() + " no longer exists but is still catalogued.");

                assertEquals(List.of(folderAssetGUID),
                             getLinkedFolderGUIDs(openMetadataStore, file.getElementGUID(), OpenMetadataType.NESTED_FILE_RELATIONSHIP.typeName),
                             "After a second refresh " + pathName + " should still have one link, to the top-level folder.");
            }
        }
        finally
        {
            for (String fileGUID : fileGUIDs)
            {
                FilesFvtTestSupport.purgeElement(openMetadataStore, fileGUID);
            }

            if (nestedFolderGUID != null)
            {
                FilesFvtTestSupport.purgeElement(openMetadataStore, nestedFolderGUID);
            }

            if (folderAssetGUID != null)
            {
                FilesFvtTestSupport.purgeElement(openMetadataStore, folderAssetGUID);
            }
        }
    }


    /**
     * Return the governance zones of an element.
     *
     * @param element element retrieved from the repository
     * @return zones from its ZoneMembership classification, or an empty list
     */
    private List<String> getZones(OpenMetadataElement element)
    {
        if ((element != null) && (element.getClassifications() != null))
        {
            for (AttachedClassification classification : element.getClassifications())
            {
                if (OpenMetadataType.ZONE_MEMBERSHIP_CLASSIFICATION.typeName.equals(classification.getClassificationName()))
                {
                    List<String> zones = propertyHelper.getStringArrayProperty("files-fvt",
                                                                               OpenMetadataProperty.ZONE_MEMBERSHIP.name,
                                                                               classification.getClassificationProperties(),
                                                                               "getZones");

                    if (zones != null)
                    {
                        return zones;
                    }
                }
            }
        }

        return new ArrayList<>();
    }


    /**
     * Return the folders that a file or folder sits in.
     *
     * @param openMetadataStore store to read through
     * @param elementGUID file or folder to look at
     * @param relationshipTypeName NestedFile for a file; FolderHierarchy for a folder
     * @return unique identifiers of the folders
     * @throws Exception problem reading from the repository
     */
    private List<String> getLinkedFolderGUIDs(OpenMetadataStore openMetadataStore,
                                              String            elementGUID,
                                              String            relationshipTypeName) throws Exception
    {
        List<String> folderGUIDs = new ArrayList<>();

        RelatedMetadataElementList folders = openMetadataStore.getRelatedMetadataElements(elementGUID,
                                                                                          2,
                                                                                          relationshipTypeName,
                                                                                          0,
                                                                                          FilesFvtTestSupport.MAX_PAGE_SIZE);

        if ((folders != null) && (folders.getElementList() != null))
        {
            for (RelatedMetadataElement relatedFolder : folders.getElementList())
            {
                folderGUIDs.add(relatedFolder.getElement().getElementGUID());
            }
        }

        return folderGUIDs;
    }


    /**
     * Return the elements of a type that are catalogued for the folder under test, or beneath it.
     *
     * @param openMetadataStore store to read through
     * @param folder folder under test
     * @param typeName DataFile or FileFolder
     * @return the elements found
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
             * Read while the cataloguer is working, so a failure here is ordinary - the caller is polling and
             * will ask again.
             */
        }

        return new ArrayList<>();
    }
}
