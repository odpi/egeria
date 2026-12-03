/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.filesfvt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.controls.FilesTemplateType;
import org.odpi.openmetadata.contentpacks.core.RequestTypeDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ConnectorContextBase;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.controls.MissingResourceRequest;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.opengovernance.properties.EngineActionElement;
import org.odpi.openmetadata.frameworks.opengovernance.properties.RelatedEngineActionElement;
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
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MissingResourceFVT checks what happens to the catalog when the files it describes change underneath it.
 * <br><br>
 * Zones: a change to the zones of a catalogued folder is cascaded to the folders and files beneath it in a
 * single governance action, leaving alone anything that sits in a protected zone.
 * <br><br>
 * Physical decay: a catalogued file that can not be found is not removed from the catalog straight away,
 * because one absence is unreliable evidence - a network mount that is briefly unavailable looks exactly like
 * a deleted directory.  The folder cataloguer reports the missing file with a Missing Resource request for
 * action and keeps the catalog entry.  The entry is removed when the next refresh also finds the file missing,
 * or when a steward confirms that it has gone.  The report is withdrawn if the file returns, and a steward may
 * dismiss the report to keep the catalog entry.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class MissingResourceFVT
{
    private static final RequestTypeDefinition CATALOG_FILE_FOLDER = RequestTypeDefinition.CATALOG_FILE_FOLDER;

    private static final String PUBLISHED_ZONE = FilesFvtTestSupport.TEST_MARKER + "-restricted";
    private static final String PROTECTED_ZONE = FilesFvtTestSupport.TEST_MARKER + "-project";

    /*
     * The request parameters of the Zone Publisher and the guards of the Missing Resource Resolver, as a caller
     * of the governance action types sees them.
     */
    private static final String PUBLISH_ZONES_PARAMETER   = "publishZones";
    private static final String CASCADE_PARAMETER         = "cascade";
    private static final String PROTECTED_ZONES_PARAMETER = "protectedZones";
    private static final String DISMISSED_GUARD           = "missing-resource-dismissed";
    private static final String CONFIRMED_GUARD           = "missing-resource-confirmed";

    private final PropertyHelper propertyHelper = new PropertyHelper();


    /**
     * Catalogue a folder, cascade a zone change through it and then take its files away.
     *
     * @throws Exception the test failed
     */
    @Test
    @DisplayName("Zones cascade through a catalogued folder, and a missing file is reported before it is removed")
    public void testZoneCascadeAndMissingResources() throws Exception
    {
        File folder           = FilesFvtTestSupport.folderUnderTest("missing");
        File nestedFolder     = new File(folder, FilesFvtTestSupport.NESTED_FOLDER_NAME);
        File measurementsFile = new File(folder, "measurements.csv");
        File notesFile        = new File(folder, "notes.txt");
        File settingsFile     = new File(folder, "settings.json");
        File archiveFile      = new File(nestedFolder, "archive.txt");

        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();

        String              folderAssetGUID = null;
        Map<String, String> elementGUIDs    = new LinkedHashMap<>();

        try
        {
            assertTrue(nestedFolder.isDirectory(), "The folder under test was not built: " + nestedFolder.getAbsolutePath());

            /*
             * Catalogue the folder and everything in it.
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

            this.runAction(CATALOG_FILE_FOLDER, new HashMap<>(), ActionTarget.NEW_ASSET.getName(), folderAssetGUID);

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            int expectedFiles = FilesFvtTestSupport.FILES_IN_FOLDER + FilesFvtTestSupport.FILES_IN_NESTED_FOLDER;

            FilesFvtTestSupport.waitFor("the folder cataloguer to catalogue the files in " + folder.getName(),
                                         "files.fvt.refresh.timeout.seconds",
                                         180,
                                         () -> getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE.typeName).size() >= expectedFiles);

            for (OpenMetadataElement file : getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE.typeName))
            {
                elementGUIDs.put(FilesFvtTestSupport.getStringProperty(file, OpenMetadataProperty.PATH_NAME.name), file.getElementGUID());
            }

            for (OpenMetadataElement catalogFolder : getCatalogued(openMetadataStore, folder, OpenMetadataType.FILE_FOLDER.typeName))
            {
                if (! catalogFolder.getElementGUID().equals(folderAssetGUID))
                {
                    elementGUIDs.put(FilesFvtTestSupport.getStringProperty(catalogFolder, OpenMetadataProperty.PATH_NAME.name), catalogFolder.getElementGUID());
                }
            }

            String measurementsGUID = getGUID(elementGUIDs, measurementsFile);
            String notesGUID        = getGUID(elementGUIDs, notesFile);
            String settingsGUID     = getGUID(elementGUIDs, settingsFile);
            String archiveGUID      = getGUID(elementGUIDs, archiveFile);
            String nestedFolderGUID = getGUID(elementGUIDs, nestedFolder);

            /*
             * ZONE CASCADE
             * One file is put in a protected zone.  Then the zones of the top-level folder are changed, with the
             * change cascaded.  Everything beneath the folder follows it, apart from the protected file.
             */
            Map<String, String> requestParameters = new HashMap<>();

            requestParameters.put(PUBLISH_ZONES_PARAMETER, PROTECTED_ZONE);

            this.runAction(RequestTypeDefinition.ZONE_MEMBER, requestParameters, ActionTarget.NEW_ASSET.getName(), notesGUID);

            assertEquals(List.of(PROTECTED_ZONE), getZones(openMetadataStore, notesGUID), "The protected file was not put in its zone.");
            assertEquals(List.of(), getZones(openMetadataStore, measurementsGUID), "Without the cascade option, a zone change must stay on its action target.");

            requestParameters.put(PUBLISH_ZONES_PARAMETER, PUBLISHED_ZONE);
            requestParameters.put(CASCADE_PARAMETER, "true");
            requestParameters.put(PROTECTED_ZONES_PARAMETER, PROTECTED_ZONE);

            this.runAction(RequestTypeDefinition.ZONE_MEMBER, requestParameters, ActionTarget.NEW_ASSET.getName(), folderAssetGUID);

            assertEquals(List.of(PUBLISHED_ZONE), getZones(openMetadataStore, folderAssetGUID), "The folder was not put in the new zone.");
            assertEquals(List.of(PUBLISHED_ZONE), getZones(openMetadataStore, measurementsGUID), "The zone change did not cascade to a file in the folder.");
            assertEquals(List.of(PUBLISHED_ZONE), getZones(openMetadataStore, settingsGUID), "The zone change did not cascade to a file in the folder.");
            assertEquals(List.of(PUBLISHED_ZONE), getZones(openMetadataStore, nestedFolderGUID), "The zone change did not cascade to the nested folder.");
            assertEquals(List.of(PUBLISHED_ZONE), getZones(openMetadataStore, archiveGUID), "The zone change did not cascade to the file in the nested folder.");
            assertEquals(List.of(PROTECTED_ZONE), getZones(openMetadataStore, notesGUID), "The cascade overrode the zones of a file in a protected zone.");

            /*
             * A FILE THAT COMES BACK
             * The first refresh after a file disappears reports it and keeps the catalog entry.  When the file is
             * back for the next refresh, the report is withdrawn.
             */
            String measurementsContent = Files.readString(measurementsFile.toPath());

            assertTrue(measurementsFile.delete(), "Could not remove " + measurementsFile.getAbsolutePath());

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            OpenMetadataElement request = this.waitForMissingResourceRequest(openMetadataStore, measurementsGUID, measurementsFile);

            assertNotNull(openMetadataStore.getMetadataElementByGUID(measurementsGUID),
                          measurementsFile.getName() + " was removed from the catalogue the first time it was missing.");
            String missingPathName = this.getActionProperties(request).get(MissingResourceRequest.PATH_NAME_PROPERTY);

            assertTrue((missingPathName != null) && (missingPathName.endsWith(this.getPathInTree(measurementsFile))),
                       "The request for action does not say which resource is missing; it says " + missingPathName);
            assertNotNull(this.getActionProperties(request).get(MissingResourceRequest.FIRST_MISSING_TIME_PROPERTY),
                          "The request for action does not say when the resource was first found to be missing.");

            Files.writeString(measurementsFile.toPath(), measurementsContent);

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            FilesFvtTestSupport.waitFor("the folder cataloguer to withdraw its report that " + measurementsFile.getName() + " is missing",
                                         "files.fvt.refresh.timeout.seconds",
                                         180,
                                         () -> getMissingResourceRequests(openMetadataStore, measurementsGUID).isEmpty());

            assertNotNull(openMetadataStore.getMetadataElementByGUID(measurementsGUID),
                          measurementsFile.getName() + " came back but its catalogue entry has gone.");

            /*
             * A FILE THAT STAYS AWAY, AND A DISMISSED REPORT
             * Two files disappear and are reported.  The steward dismisses one of the reports.  The next refresh
             * removes the other file from the catalogue and leaves the dismissed one alone.
             */
            assertTrue(measurementsFile.delete(), "Could not remove " + measurementsFile.getAbsolutePath());
            assertTrue(settingsFile.delete(), "Could not remove " + settingsFile.getAbsolutePath());

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            this.waitForMissingResourceRequest(openMetadataStore, measurementsGUID, measurementsFile);
            this.waitForMissingResourceRequest(openMetadataStore, settingsGUID, settingsFile);

            EngineActionElement dismissal = this.runAction(RequestTypeDefinition.DISMISS_MISSING_RESOURCE,
                                                           new HashMap<>(),
                                                           MissingResourceRequest.ACTION_TARGET_NAME,
                                                           settingsGUID);

            assertEquals(List.of(DISMISSED_GUARD), dismissal.getCompletionGuards(), dismissal.getCompletionMessage());

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            FilesFvtTestSupport.waitFor("the folder cataloguer to remove " + measurementsFile.getName() + " from the catalogue",
                                         "files.fvt.refresh.timeout.seconds",
                                         180,
                                         () -> ! isCatalogued(openMetadataStore, folder, measurementsGUID));

            assertTrue(isCatalogued(openMetadataStore, folder, settingsGUID),
                       settingsFile.getName() + " was removed from the catalogue even though the report that it is missing was dismissed.");

            List<OpenMetadataElement> dismissedRequests = getMissingResourceRequests(openMetadataStore, settingsGUID);

            assertEquals(1, dismissedRequests.size(), "The dismissed request for action should stay with " + settingsFile.getName() + ".");
            assertEquals(MissingResourceRequest.RESOLUTION_DISMISSED,
                         this.getActionProperties(dismissedRequests.get(0)).get(MissingResourceRequest.RESOLUTION_PROPERTY),
                         "The request for action does not record that it was dismissed.");
            assertNotNull(this.getActionProperties(dismissedRequests.get(0)).get(MissingResourceRequest.RESOLVED_BY_PROPERTY),
                          "The request for action does not record who dismissed it.");

            /*
             * A DIRECTORY THAT THE STEWARD CONFIRMS HAS GONE
             * The nested directory disappears and is reported once, on its folder.  The steward confirms that it
             * has gone, which removes the folder and the file in it without waiting for another refresh.
             */
            assertTrue(archiveFile.delete(), "Could not remove " + archiveFile.getAbsolutePath());
            assertTrue(nestedFolder.delete(), "Could not remove " + nestedFolder.getAbsolutePath());

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            OpenMetadataElement folderRequest = this.waitForMissingResourceRequest(openMetadataStore, nestedFolderGUID, nestedFolder);

            assertTrue(getMissingResourceRequests(openMetadataStore, archiveGUID).isEmpty(),
                       "A missing directory should be reported once, on its folder, rather than once for each file in it.");
            assertTrue(isCatalogued(openMetadataStore, folder, archiveGUID),
                       archiveFile.getName() + " was removed from the catalogue the first time its directory was missing.");

            EngineActionElement confirmation = this.runAction(RequestTypeDefinition.CONFIRM_MISSING_RESOURCE,
                                                              new HashMap<>(),
                                                              MissingResourceRequest.ACTION_TARGET_NAME,
                                                              folderRequest.getElementGUID());

            assertEquals(List.of(CONFIRMED_GUARD), confirmation.getCompletionGuards(), confirmation.getCompletionMessage());

            assertFalse(isCatalogued(openMetadataStore, folder, nestedFolderGUID),
                        "The folder for the nested directory is still in the catalogue after the steward confirmed that it has gone.");
            assertFalse(isCatalogued(openMetadataStore, folder, archiveGUID),
                        archiveFile.getName() + " is still in the catalogue after the steward confirmed that its directory has gone.");
            assertTrue(isCatalogued(openMetadataStore, folder, notesGUID),
                       notesFile.getName() + " still exists and must stay in the catalogue.");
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


    /**
     * Run a governance action type from the core content pack and wait for it to complete.
     *
     * @param requestType request type that the governance action type was built from
     * @param requestParameters request parameters
     * @param actionTargetName name of the action target
     * @param actionTargetGUID unique identifier of the action target
     * @return the completed engine action
     * @throws Exception the action did not complete
     */
    private EngineActionElement runAction(RequestTypeDefinition requestType,
                                          Map<String, String>   requestParameters,
                                          String                actionTargetName,
                                          String                actionTargetGUID) throws Exception
    {
        String qualifiedName = FilesFvtTestSupport.governanceActionTypeQualifiedName(requestType);

        String engineActionGUID = new AutomatedCurationClient().initiateGovernanceActionType(qualifiedName,
                                                                                             new HashMap<>(requestParameters),
                                                                                             List.of(FilesFvtTestSupport.newActionTarget(actionTargetName, actionTargetGUID)));

        return new EngineActionWaiter().waitForCompletion(engineActionGUID, qualifiedName);
    }


    /**
     * Wait for the folder cataloguer to report that a resource is missing.
     *
     * @param openMetadataStore open metadata store
     * @param elementGUID unique identifier of the element that describes the resource
     * @param resource the missing file or directory
     * @return the request for action
     * @throws Exception no report was made
     */
    private OpenMetadataElement waitForMissingResourceRequest(OpenMetadataStore openMetadataStore,
                                                              String            elementGUID,
                                                              File              resource) throws Exception
    {
        List<OpenMetadataElement> requests = new ArrayList<>();

        FilesFvtTestSupport.waitFor("the folder cataloguer to report that " + resource.getName() + " is missing",
                                     "files.fvt.refresh.timeout.seconds",
                                     180,
                                     () ->
                                     {
                                         requests.clear();
                                         requests.addAll(getMissingResourceRequests(openMetadataStore, elementGUID));
                                         return ! requests.isEmpty();
                                     });

        assertEquals(1, requests.size(), "There should be one request for action for " + resource.getName() + ".");

        return requests.get(0);
    }


    /**
     * Return the Missing Resource requests for action that are linked to an element.
     *
     * @param openMetadataStore open metadata store
     * @param elementGUID unique identifier of the element
     * @return requests for action
     */
    private List<OpenMetadataElement> getMissingResourceRequests(OpenMetadataStore openMetadataStore,
                                                                 String            elementGUID)
    {
        List<OpenMetadataElement> requests = new ArrayList<>();

        try
        {
            RelatedMetadataElementList related = openMetadataStore.getRelatedMetadataElements(elementGUID,
                                                                                              2,
                                                                                              OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName,
                                                                                              0,
                                                                                              FilesFvtTestSupport.MAX_PAGE_SIZE);

            if ((related != null) && (related.getElementList() != null))
            {
                for (RelatedMetadataElement relatedElement : related.getElementList())
                {
                    if (MissingResourceRequest.ANNOTATION_TYPE.equals(FilesFvtTestSupport.getStringProperty(relatedElement.getElement(),
                                                                                                            OpenMetadataProperty.ANNOTATION_TYPE.name)))
                    {
                        requests.add(relatedElement.getElement());
                    }
                }
            }
        }
        catch (Exception error)
        {
            /*
             * The element has gone, so it has no requests.
             */
        }

        return requests;
    }


    /**
     * Return the action properties of a request for action.
     *
     * @param request request for action
     * @return action properties
     */
    private Map<String, String> getActionProperties(OpenMetadataElement request)
    {
        Map<String, String> actionProperties = propertyHelper.getStringMapFromProperty("files-fvt",
                                                                                       OpenMetadataProperty.ACTION_PROPERTIES.name,
                                                                                       request.getElementProperties(),
                                                                                       "getActionProperties");

        return (actionProperties == null) ? new HashMap<>() : actionProperties;
    }


    /**
     * Return the unique identifier of the element catalogued for a file or directory.  The platform may see the
     * tree under test at a different path from this test, so the path names are matched from the tree downwards.
     *
     * @param elementGUIDs map of path name to unique identifier
     * @param resource file or directory
     * @return unique identifier
     */
    private String getGUID(Map<String, String> elementGUIDs,
                           File                resource)
    {
        String pathInTree = this.getPathInTree(resource);

        for (Map.Entry<String, String> element : elementGUIDs.entrySet())
        {
            if (element.getKey().endsWith(pathInTree))
            {
                return element.getValue();
            }
        }

        throw new AssertionError(resource.getAbsolutePath() + " was not catalogued; the catalogue holds " + elementGUIDs.keySet());
    }


    /**
     * Return the path of a file or directory from the top of the tree under test.
     *
     * @param resource file or directory
     * @return path beginning with a separator
     */
    private String getPathInTree(File resource)
    {
        return resource.getAbsolutePath().substring(FilesFvtTestSupport.getDataDirectory().getAbsolutePath().length());
    }


    /**
     * Return the governance zones of an element.
     *
     * @param openMetadataStore open metadata store
     * @param elementGUID unique identifier of the element
     * @return zone names
     * @throws Exception the element could not be retrieved
     */
    private List<String> getZones(OpenMetadataStore openMetadataStore,
                                  String            elementGUID) throws Exception
    {
        OpenMetadataElement element = openMetadataStore.getMetadataElementByGUID(elementGUID);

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
     * Is an element still one of the folders and files catalogued for the folder under test?  An element that
     * has been archived or deleted is not.
     *
     * @param openMetadataStore open metadata store
     * @param folder folder under test
     * @param elementGUID unique identifier of the element
     * @return boolean
     */
    private boolean isCatalogued(OpenMetadataStore openMetadataStore,
                                 File              folder,
                                 String            elementGUID)
    {
        for (String typeName : List.of(OpenMetadataType.DATA_FILE.typeName, OpenMetadataType.FILE_FOLDER.typeName))
        {
            for (OpenMetadataElement element : getCatalogued(openMetadataStore, folder, typeName))
            {
                if (elementGUID.equals(element.getElementGUID()))
                {
                    return true;
                }
            }
        }

        return false;
    }


    /**
     * Return the elements of a type that are catalogued for the folder under test.
     *
     * @param openMetadataStore open metadata store
     * @param folder folder under test
     * @param typeName type of element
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
             * Nothing found yet.
             */
        }

        return new ArrayList<>();
    }
}
