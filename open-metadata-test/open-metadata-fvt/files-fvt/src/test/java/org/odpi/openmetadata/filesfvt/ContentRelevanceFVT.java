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
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ClassificationExplorerClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ConnectorContextBase;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.ContentRelevanceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.ContentRelevanceClass;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.ContentRelevanceRule;
import org.odpi.openmetadata.frameworks.openmetadata.search.FilteredElementList;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyComparisonOperator;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.SearchProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.TemplateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.UpdateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The folder cataloguer works out the part that each file plays in the content that it belongs to, from the
 * content relevance rules in the Files content pack, and records it in a ContentRelevance classification.
 * A search can then leave out the relevance classes that the caller is not interested in, and it says how many
 * files it hid.  A relevance class that a steward has set is not changed by the cataloguer.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class ContentRelevanceFVT
{
    private static final RequestTypeDefinition CATALOG_FILE_FOLDER = RequestTypeDefinition.CATALOG_FILE_FOLDER;

    /*
     * The cataloguer only catalogues files of a type that it recognizes, so a file called debug.tmp never
     * reaches the catalogue.  The scratch files in this test are data files in a scratch directory.
     */
    private static final String SCRATCH_FOLDER = "tmp";
    private static final String SCRATCH_FILE = SCRATCH_FOLDER + File.separator + "working.csv";
    private static final String LOG_FILE     = "solver.log";
    private static final String COPY_FOLDER  = "copy_of_dp003";
    private static final String COPIED_FILE  = "kpis.json";
    private static final String LATE_FILE    = SCRATCH_FOLDER + File.separator + "late_arrival.csv";
    private static final String PLAIN_FILE   = "notes.txt";

    private final PropertyHelper propertyHelper = new PropertyHelper();


    @Test
    @DisplayName("Catalogued files are given a content relevance class, and a search that leaves classes out says how many files it hid")
    public void testContentRelevanceAssignedAndCounted() throws Exception
    {
        File folder     = FilesFvtTestSupport.folderUnderTest("relevance");
        File copyFolder = new File(folder, COPY_FOLDER);

        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();

        String folderAssetGUID = null;

        try
        {
            assertTrue(new File(folder, PLAIN_FILE).isFile(), "The folder under test was not built: " + folder.getAbsolutePath());

            File scratchFolder = new File(folder, SCRATCH_FOLDER);

            assertTrue(scratchFolder.mkdir() || scratchFolder.isDirectory(), "Could not create " + scratchFolder.getAbsolutePath());
            Files.writeString(new File(folder, SCRATCH_FILE).toPath(), "a,b\n1,2\n");
            Files.writeString(new File(folder, LOG_FILE).toPath(), "iteration 1\n");
            assertTrue(copyFolder.mkdir() || copyFolder.isDirectory(), "Could not create " + copyFolder.getAbsolutePath());
            Files.writeString(new File(copyFolder, COPIED_FILE).toPath(), "{}\n");

            Map<String, String> placeholders = new HashMap<>(FilesFvtTestSupport.folderTemplatePlaceholders(folder));

            AssetClient     folderClient    = context.getAssetClient(OpenMetadataType.FILE_FOLDER.typeName);
            TemplateOptions templateOptions = new TemplateOptions(folderClient.getMetadataSourceOptions());

            templateOptions.setIsOwnAnchor(true);

            folderAssetGUID = folderClient.createAssetFromTemplate(templateOptions,
                                                                   FilesTemplateType.FILE_FOLDER_TEMPLATE.getTemplateGUID(),
                                                                   null,
                                                                   null,
                                                                   placeholders,
                                                                   null);

            assertNotNull(folderAssetGUID, "The folder was not catalogued.");

            String catalogActionGUID = new AutomatedCurationClient().initiateGovernanceActionType(
                    FilesFvtTestSupport.governanceActionTypeQualifiedName(CATALOG_FILE_FOLDER),
                    new HashMap<>(),
                    List.of(FilesFvtTestSupport.newActionTarget(ActionTarget.NEW_ASSET.getName(), folderAssetGUID)));

            new EngineActionWaiter().waitForCompletion(catalogActionGUID,
                                                        FilesFvtTestSupport.governanceActionTypeQualifiedName(CATALOG_FILE_FOLDER));

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            /*
             * The classification is added just after the file is catalogued, so wait for the last of them.
             */
            FilesFvtTestSupport.waitFor("the folder cataloguer to catalogue and classify the files in " + folder.getName(),
                                         "files.fvt.refresh.timeout.seconds",
                                         180,
                                         () -> (getRelevanceClass(getFile(openMetadataStore, folder, SCRATCH_FILE)) != null) &&
                                               (getRelevanceClass(getFile(openMetadataStore, folder, LOG_FILE)) != null) &&
                                               (getRelevanceClass(getFile(openMetadataStore, folder, COPY_FOLDER + File.separator + COPIED_FILE)) != null) &&
                                               (getFile(openMetadataStore, folder, PLAIN_FILE) != null));

            OpenMetadataElement scratchFile = getFile(openMetadataStore, folder, SCRATCH_FILE);

            assertEquals(ContentRelevanceClass.SCRATCH.getName(), getRelevanceClass(scratchFile),
                         SCRATCH_FILE + " should be recognized as scratch from the directory that it is in.");
            assertEquals("contentRelevanceRule: " + ContentRelevanceRule.SCRATCH_DIRECTORIES.getRuleName(),
                         getRelevanceProperty(scratchFile, OpenMetadataProperty.BASIS.name),
                         "The basis should name the rule that decided the relevance class.");
            assertEquals(ContentRelevanceClass.GENERATED.getName(), getRelevanceClass(getFile(openMetadataStore, folder, LOG_FILE)),
                         LOG_FILE + " should be recognized as generated from its name.");
            assertEquals(ContentRelevanceClass.ARCHIVE.getName(),
                         getRelevanceClass(getFile(openMetadataStore, folder, COPY_FOLDER + File.separator + COPIED_FILE)),
                         COPIED_FILE + " should be recognized as an archive copy from the directory that it is in.");
            assertNull(getRelevanceClass(getFile(openMetadataStore, folder, PLAIN_FILE)),
                       PLAIN_FILE + " matches no rule and so should not be classified.");

            /*
             * A steward decides that the scratch file is a primary result.  The next refresh classifies a new
             * scratch file and leaves the steward's decision alone.
             */
            ClassificationExplorerClient classificationClient = context.getClassificationExplorerClient();

            ContentRelevanceProperties stewardDecision = new ContentRelevanceProperties();

            stewardDecision.setRelevanceClass(ContentRelevanceClass.PRIMARY.getName());
            stewardDecision.setBasis("steward decision");
            stewardDecision.setConfidence(100);

            UpdateOptions updateOptions = new UpdateOptions(classificationClient.getMetadataSourceOptions());

            updateOptions.setMergeUpdate(true);

            classificationClient.updateContentRelevanceClassification(scratchFile.getElementGUID(), stewardDecision, updateOptions);

            Files.writeString(new File(folder, LATE_FILE).toPath(), "a,b\n3,4\n");

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            FilesFvtTestSupport.waitFor("the folder cataloguer to catalogue and classify " + LATE_FILE,
                                         "files.fvt.refresh.timeout.seconds",
                                         180,
                                         () -> getRelevanceClass(getFile(openMetadataStore, folder, LATE_FILE)) != null);

            scratchFile = getFile(openMetadataStore, folder, SCRATCH_FILE);

            assertEquals(ContentRelevanceClass.PRIMARY.getName(), getRelevanceClass(scratchFile),
                         "The cataloguer has replaced the relevance class that the steward set.");
            assertEquals("steward decision", getRelevanceProperty(scratchFile, OpenMetadataProperty.BASIS.name),
                         "The cataloguer has replaced the basis that the steward set.");

            /*
             * A search that leaves out scratch and archive files does not return them, and says how many it hid.
             */
            List<OpenMetadataElement> allFiles = getCatalogued(openMetadataStore, folder, null);

            assertNull(FilteredElementList.getHiddenElementCounts(allFiles),
                       "A search that hides nothing should not report hidden element counts.");

            List<OpenMetadataElement> relevantFiles = getCatalogued(openMetadataStore,
                                                                     folder,
                                                                     List.of(ContentRelevanceClass.SCRATCH.getName(),
                                                                             ContentRelevanceClass.ARCHIVE.getName(),
                                                                             ContentRelevanceClass.AUDIT.getName()));

            assertEquals(allFiles.size() - 2, relevantFiles.size(),
                         "The search should have left out one scratch file and one archive file.");

            for (OpenMetadataElement file : relevantFiles)
            {
                String pathName = FilesFvtTestSupport.getStringProperty(file, OpenMetadataProperty.PATH_NAME.name);

                assertFalse(pathName.endsWith(LATE_FILE), LATE_FILE + " is scratch and should have been left out.");
                assertFalse(pathName.endsWith(COPIED_FILE), COPIED_FILE + " is an archive copy and should have been left out.");
            }

            Map<String, Long> hiddenElementCounts = FilteredElementList.getHiddenElementCounts(relevantFiles);

            assertNotNull(hiddenElementCounts, "The search hid files without saying so.");
            assertEquals(Map.of(ContentRelevanceClass.SCRATCH.getName(), 1L,
                                ContentRelevanceClass.ARCHIVE.getName(), 1L,
                                ContentRelevanceClass.AUDIT.getName(), 0L),
                         hiddenElementCounts,
                         "The search should report one hidden scratch file, one hidden archive file and no audit files.");
        }
        finally
        {
            for (String typeName : List.of(OpenMetadataType.DATA_FILE.typeName, OpenMetadataType.FILE_FOLDER.typeName))
            {
                QueryOptions queryOptions = new QueryOptions();

                queryOptions.setMetadataElementTypeName(typeName);

                for (OpenMetadataElement element : getCatalogued(openMetadataStore, folder, null, queryOptions))
                {
                    if (! element.getElementGUID().equals(folderAssetGUID))
                    {
                        FilesFvtTestSupport.purgeElement(openMetadataStore, element.getElementGUID());
                    }
                }
            }

            if (folderAssetGUID != null)
            {
                FilesFvtTestSupport.purgeElement(openMetadataStore, folderAssetGUID);
            }
        }
    }


    /**
     * Return the relevance class from an element's ContentRelevance classification.
     *
     * @param element element retrieved from the repository
     * @return relevance class, or null if the element is not classified
     */
    private String getRelevanceClass(OpenMetadataElement element)
    {
        return getRelevanceProperty(element, OpenMetadataProperty.RELEVANCE_CLASS.name);
    }


    /**
     * Return a property from an element's ContentRelevance classification.
     *
     * @param element element retrieved from the repository
     * @param propertyName name of the property
     * @return property value, or null if the element is not classified
     */
    private String getRelevanceProperty(OpenMetadataElement element,
                                        String              propertyName)
    {
        if ((element != null) && (element.getClassifications() != null))
        {
            for (AttachedClassification classification : element.getClassifications())
            {
                if (OpenMetadataType.CONTENT_RELEVANCE_CLASSIFICATION.typeName.equals(classification.getClassificationName()))
                {
                    return propertyHelper.getStringProperty("files-fvt",
                                                            propertyName,
                                                            classification.getClassificationProperties(),
                                                            "getRelevanceProperty");
                }
            }
        }

        return null;
    }


    /**
     * Return the catalogue entry for a file.  The platform may see the folder at a different path, so the file
     * is matched on the end of its path name.
     *
     * @param openMetadataStore client for the open metadata store
     * @param folder folder under test
     * @param relativePath path of the file beneath the folder
     * @return the file's element, or null if it is not catalogued
     */
    private OpenMetadataElement getFile(OpenMetadataStore openMetadataStore,
                                        File              folder,
                                        String            relativePath)
    {
        String pathEnd = File.separator + folder.getName() + File.separator + relativePath;

        for (OpenMetadataElement file : getCatalogued(openMetadataStore, folder, null))
        {
            String pathName = FilesFvtTestSupport.getStringProperty(file, OpenMetadataProperty.PATH_NAME.name);

            if ((pathName != null) && (pathName.endsWith(pathEnd)))
            {
                return file;
            }
        }

        return null;
    }


    /**
     * Return the files catalogued beneath the folder under test.
     *
     * @param openMetadataStore client for the open metadata store
     * @param folder folder under test
     * @param skipContentRelevanceClasses relevance classes to leave out, or null
     * @return list of elements, which carries the hidden element counts if any classes were left out
     */
    private List<OpenMetadataElement> getCatalogued(OpenMetadataStore openMetadataStore,
                                                    File              folder,
                                                    List<String>      skipContentRelevanceClasses)
    {
        QueryOptions queryOptions = new QueryOptions();

        queryOptions.setMetadataElementTypeName(OpenMetadataType.DATA_FILE.typeName);
        queryOptions.setSkipContentRelevanceClasses(skipContentRelevanceClasses);

        return getCatalogued(openMetadataStore, folder, skipContentRelevanceClasses, queryOptions);
    }


    /**
     * Return the elements catalogued beneath the folder under test.
     *
     * @param openMetadataStore client for the open metadata store
     * @param folder folder under test
     * @param skipContentRelevanceClasses relevance classes to leave out, or null
     * @param queryOptions options for the search
     * @return list of elements
     */
    private List<OpenMetadataElement> getCatalogued(OpenMetadataStore openMetadataStore,
                                                    File              folder,
                                                    List<String>      skipContentRelevanceClasses,
                                                    QueryOptions      queryOptions)
    {
        try
        {
            SearchProperties searchProperties = new SearchProperties();

            searchProperties.setConditions(propertyHelper.addStringProperty(null,
                                                                            OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                            folder.getName(),
                                                                            PropertyComparisonOperator.LIKE));

            queryOptions.setPageSize(FilesFvtTestSupport.MAX_PAGE_SIZE);

            List<OpenMetadataElement> found = openMetadataStore.findMetadataElements(searchProperties, null, queryOptions);

            if (found != null)
            {
                return found;
            }
        }
        catch (Exception error)
        {
            if (skipContentRelevanceClasses != null)
            {
                throw new IllegalStateException("The search that leaves out content relevance classes failed", error);
            }
        }

        return new ArrayList<>();
    }
}
