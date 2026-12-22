/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.filesfvt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.ParentFolder;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.controls.FilesTemplateType;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.FolderRequestParameter;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.FormatExtractionRequestParameter;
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
import org.odpi.openmetadata.frameworks.openmetadata.refdata.CompoundAssetRule;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.DeployedImplementationType;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyComparisonOperator;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.SearchProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.TemplateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyFolderAnnotationType;
import org.odpi.openmetadata.frameworks.opensurvey.measurements.FileDirectoryMetric;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * CompoundAssetFVT checks that a compound asset - a single data set that is stored as many files - is treated
 * as one thing, and that a survey does not profile again what has not changed.
 * <br>
 * The folder under test holds an OpenFOAM case (with a Zarr store inside it), a Zarr store, and an XDMF file
 * with its HDF5 data file, alongside ordinary files.  The rules that recognize them come from the Files
 * content pack.
 * <ul>
 *     <li>The folder survey reports each compound asset once, with the rule that recognized it and a summary
 *     of the files inside it.  It records a change fingerprint for each directory; a second survey of the
 *     unchanged folder profiles nothing, and a survey after a change profiles only the part that changed.</li>
 *     <li>The folder cataloguer catalogues each compound asset as one DataFileCollection, in the zones of the
 *     folder above it, and does not catalogue the files inside it.</li>
 * </ul>
 */
@ExtendWith(OMAGPlatformExtension.class)
public class CompoundAssetFVT
{
    private static final RequestTypeDefinition CREATE_FILE_FOLDER  = RequestTypeDefinition.CREATE_FILE_FOLDER;
    private static final RequestTypeDefinition SURVEY_FOLDER       = RequestTypeDefinition.SURVEY_FOLDER;
    private static final RequestTypeDefinition CATALOG_FILE_FOLDER = RequestTypeDefinition.CATALOG_FILE_FOLDER;

    private static final List<String> RESTRICTED_ZONES = List.of(FilesFvtTestSupport.TEST_MARKER + "-simulation");

    private static final String CASE_PATH  = "sims/case1";
    private static final String ZARR_PATH  = "arrays/store.zarr";
    private static final String XDMF_PATH  = "results/flow.xdmf";

    /*
     * The files in the folder under test: the ones every folder has, the ones in the compound assets, and
     * the ordinary file beside the XDMF pair.
     */
    private static final int STANDARD_FILES = FilesFvtTestSupport.FILES_IN_FOLDER + FilesFvtTestSupport.FILES_IN_NESTED_FOLDER;
    private static final int CASE_FILES     = 6;
    private static final int ZARR_FILES     = 4;
    private static final int XDMF_FILES     = 2;
    private static final int RESULTS_FILES  = XDMF_FILES + 1;
    private static final int TOTAL_FILES    = STANDARD_FILES + CASE_FILES + ZARR_FILES + RESULTS_FILES;

    private final PropertyHelper propertyHelper = new PropertyHelper();


    @Test
    @DisplayName("A folder survey reports each compound asset once and does not profile unchanged directories again")
    public void testSurveyFoldsCompoundAssetsAndSkipsUnchangedDirectories() throws Exception
    {
        File folder = FilesFvtTestSupport.folderUnderTest("compoundsurvey");

        createCompoundAssets(folder);

        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();

        String folderAssetGUID = null;

        try
        {
            folderAssetGUID = catalogueFolder(openMetadataStore, folder);

            /*
             * First survey: nothing to compare with, so everything is profiled.
             */
            List<OpenMetadataElement> firstSurvey = survey(openMetadataStore, folderAssetGUID, new HashMap<>());

            Map<String, OpenMetadataElement> compoundAssets = getAnnotationsByPath(firstSurvey, SurveyFolderAnnotationType.COMPOUND_ASSET);

            assertEquals(3, compoundAssets.size(),
                         "The survey should report the OpenFOAM case, the Zarr store and the XDMF pair, and nothing inside them: " + compoundAssets.keySet());

            Map<String, String> caseProperties = getResourceProperties(compoundAssets.get(CASE_PATH));

            assertEquals(CompoundAssetRule.OPENFOAM_CASE.getRuleName(), caseProperties.get("compoundAssetRule"));
            assertEquals(Integer.toString(CASE_FILES), caseProperties.get(FileDirectoryMetric.FILE_COUNT.getDisplayName()),
                         "The files inside the case, including the Zarr store nested in it, are counted in the case.");
            assertTrue(caseProperties.get("foldEvidence").contains("constant"),
                       "The fold evidence should say what identified the case: " + caseProperties.get("foldEvidence"));
            assertEquals(DeployedImplementationType.OPENFOAM_CASE.getDeployedImplementationType(),
                         caseProperties.get(OpenMetadataProperty.DEPLOYED_IMPLEMENTATION_TYPE.name));

            assertTrue(getResourceProperties(compoundAssets.get(ZARR_PATH)).get("compoundAssetRule").startsWith("zarr-"));
            assertEquals(Integer.toString(ZARR_FILES),
                         getResourceProperties(compoundAssets.get(ZARR_PATH)).get(FileDirectoryMetric.FILE_COUNT.getDisplayName()));
            assertEquals(CompoundAssetRule.XDMF_HDF5_PAIR.getRuleName(),
                         getResourceProperties(compoundAssets.get(XDMF_PATH)).get("compoundAssetRule"));

            /*
             * Each compound asset is described from the manifest and header files inside it.  The case has a
             * dictionary and a Zarr store inside it; the Zarr store and the XDMF file also declare fields.  The
             * file called flow.h5 is not an HDF5 file, so nothing is reported for it.
             */
            Map<String, OpenMetadataElement> formatMetadata = getFormatAnnotations(firstSurvey, SurveyFolderAnnotationType.FORMAT_METADATA);

            assertEquals(Set.of(CASE_PATH + "/system/controlDict", CASE_PATH + "/postProcessing/fields.zarr/.zgroup", ZARR_PATH + "/.zgroup", XDMF_PATH),
                         formatMetadata.keySet(),
                         "The survey should describe the dictionary and the nested store in the case, the Zarr store and the XDMF file.");

            Map<String, String> dictionaryProperties = getResourceProperties(formatMetadata.get(CASE_PATH + "/system/controlDict"));

            assertEquals("OpenFOAM Dictionary", dictionaryProperties.get("format"));
            assertEquals("simpleFoam", dictionaryProperties.get("application"));
            assertEquals("2.0", dictionaryProperties.get("formatVersion"));
            assertEquals(CASE_PATH, dictionaryProperties.get("relativePath"));
            assertEquals(CompoundAssetRule.OPENFOAM_CASE.getRuleName(), dictionaryProperties.get("compoundAssetRule"));
            assertEquals("false", dictionaryProperties.get("truncated"));

            assertEquals("Zarr", getResourceProperties(formatMetadata.get(ZARR_PATH + "/.zgroup")).get("format"));
            assertEquals("1", getResourceProperties(formatMetadata.get(ZARR_PATH + "/.zgroup")).get("fieldCount"));
            assertEquals("XDMF", getResourceProperties(formatMetadata.get(XDMF_PATH)).get("format"));
            assertEquals("3.0", getResourceProperties(formatMetadata.get(XDMF_PATH)).get("formatVersion"));

            Map<String, OpenMetadataElement> declaredSchemas = getFormatAnnotations(firstSurvey, SurveyFolderAnnotationType.DECLARED_SCHEMA);

            assertEquals(Set.of(ZARR_PATH + "/.zgroup", XDMF_PATH), declaredSchemas.keySet(),
                         "Only the Zarr store and the XDMF file declare fields.");
            assertEquals("Zarr", FilesFvtTestSupport.getStringProperty(declaredSchemas.get(ZARR_PATH + "/.zgroup"), OpenMetadataProperty.SCHEMA_TYPE.name));

            String zarrSchema = FilesFvtTestSupport.getStringProperty(declaredSchemas.get(ZARR_PATH + "/.zgroup"), OpenMetadataProperty.JSON_PROPERTIES.name);

            assertTrue(zarrSchema.contains("\"temperature\"") && zarrSchema.contains("<f8"),
                       "The declared schema should list the temperature array and its data type: " + zarrSchema);
            assertTrue(FilesFvtTestSupport.getStringProperty(declaredSchemas.get(XDMF_PATH), OpenMetadataProperty.JSON_PROPERTIES.name).contains("\"pressure\""));

            Map<String, String> measurements = getResourceProperties(getAnnotation(firstSurvey, SurveyFolderAnnotationType.MEASUREMENTS));

            assertEquals(Integer.toString(TOTAL_FILES), measurements.get(FileDirectoryMetric.FILE_COUNT.getDisplayName()),
                         "The files inside the compound assets are part of the total for the folder.");
            assertEquals("3", measurements.get("Number of compound assets"));
            assertEquals(Integer.toString(CASE_FILES + ZARR_FILES + XDMF_FILES), measurements.get("Number of files in compound assets"));

            /*
             * A change fingerprint for the folder and each directory that was profiled: nested, sims, arrays
             * and results.  The compound assets are not profiled, so they have none.
             */
            Map<String, OpenMetadataElement> fingerprints = getAnnotationsByPath(firstSurvey, SurveyFolderAnnotationType.CHANGE_FINGERPRINT);

            assertEquals(5, fingerprints.size(), "Change fingerprints were recorded for " + fingerprints.keySet());

            for (OpenMetadataElement fingerprint : fingerprints.values())
            {
                assertEquals(OpenMetadataType.FINGERPRINT_ANNOTATION.typeName, fingerprint.getType().getTypeName());
                assertNotNull(FilesFvtTestSupport.getStringProperty(fingerprint, OpenMetadataProperty.CHANGE_FINGERPRINT.name),
                              "A change fingerprint annotation has no changeFingerprint.");
                assertNotNull(FilesFvtTestSupport.getStringProperty(fingerprint, OpenMetadataProperty.CHANGE_FINGERPRINT_ALGORITHM.name),
                              "A change fingerprint annotation does not say how the fingerprint was calculated.");
            }

            Map<String, String> changeDetection = getChangeDetectionResult(folder, 1);

            assertEquals("0", changeDetection.get("unchangedDirectoriesNotProfiled"), "There was no earlier survey to compare with.");
            assertEquals("5", changeDetection.get("directoriesCheckedForChange"));

            /*
             * Second survey, nothing changed: the whole folder is unchanged, so nothing is profiled and the
             * annotations that describe it are the same ones.
             */
            List<OpenMetadataElement> secondSurvey = survey(openMetadataStore, folderAssetGUID, new HashMap<>());

            changeDetection = getChangeDetectionResult(folder, 2);

            assertEquals("1", changeDetection.get("unchangedDirectoriesNotProfiled"),
                         "The surveyed folder is unchanged, so it is the one directory that is checked and skipped.");
            assertEquals(Integer.toString(TOTAL_FILES), changeDetection.get("filesInUnchangedDirectories"));

            /*
             * The interval between scheduled surveys grows while a folder is unchanged, and a folder is
             * unchanged if its survey reports the same annotations.
             */
            assertEquals(getGUIDs(firstSurvey), getGUIDs(secondSurvey),
                         "Two surveys of an unchanged folder should report exactly the same annotations.");

            assertEquals(getAnnotation(firstSurvey, SurveyFolderAnnotationType.MEASUREMENTS).getElementGUID(),
                         getAnnotation(secondSurvey, SurveyFolderAnnotationType.MEASUREMENTS).getElementGUID(),
                         "The measurements taken from the earlier survey should be identical, so the annotation is reused.");

            Map<String, OpenMetadataElement> secondCompoundAssets = getAnnotationsByPath(secondSurvey, SurveyFolderAnnotationType.COMPOUND_ASSET);

            assertEquals(compoundAssets.keySet(), secondCompoundAssets.keySet());
            assertEquals(compoundAssets.get(CASE_PATH).getElementGUID(), secondCompoundAssets.get(CASE_PATH).getElementGUID());

            /*
             * A new time directory appears in the case.  The folder and the sims directory have changed; the
             * nested, arrays and results directories have not, and are not profiled again.
             */
            createFile(folder, CASE_PATH + "/1/U");

            List<OpenMetadataElement> thirdSurvey = survey(openMetadataStore, folderAssetGUID, new HashMap<>());

            changeDetection = getChangeDetectionResult(folder, 3);

            assertEquals("5", changeDetection.get("directoriesCheckedForChange"));
            assertEquals("3", changeDetection.get("unchangedDirectoriesNotProfiled"));
            assertEquals(Integer.toString(FilesFvtTestSupport.FILES_IN_NESTED_FOLDER + ZARR_FILES + RESULTS_FILES),
                         changeDetection.get("filesInUnchangedDirectories"));

            measurements = getResourceProperties(getAnnotation(thirdSurvey, SurveyFolderAnnotationType.MEASUREMENTS));

            assertEquals(Integer.toString(TOTAL_FILES + 1), measurements.get(FileDirectoryMetric.FILE_COUNT.getDisplayName()),
                         "The total combines the directories that were profiled with the ones taken from the earlier survey.");
            assertEquals("3", measurements.get("Number of compound assets"));

            Map<String, OpenMetadataElement> thirdCompoundAssets = getAnnotationsByPath(thirdSurvey, SurveyFolderAnnotationType.COMPOUND_ASSET);

            assertEquals(Integer.toString(CASE_FILES + 1),
                         getResourceProperties(thirdCompoundAssets.get(CASE_PATH)).get(FileDirectoryMetric.FILE_COUNT.getDisplayName()));
            assertEquals(compoundAssets.get(CASE_PATH).getElementGUID(), thirdCompoundAssets.get(CASE_PATH).getElementGUID(),
                         "The case has changed, so the annotation that describes it is updated.");
            assertEquals(compoundAssets.get(ZARR_PATH).getElementGUID(), thirdCompoundAssets.get(ZARR_PATH).getElementGUID(),
                         "The Zarr store has not changed, so its annotation is reused.");

            Map<String, OpenMetadataElement> thirdFingerprints = getAnnotationsByPath(thirdSurvey, SurveyFolderAnnotationType.CHANGE_FINGERPRINT);

            assertNotEquals(FilesFvtTestSupport.getStringProperty(fingerprints.get("sims"), OpenMetadataProperty.CHANGE_FINGERPRINT.name),
                            FilesFvtTestSupport.getStringProperty(thirdFingerprints.get("sims"), OpenMetadataProperty.CHANGE_FINGERPRINT.name),
                            "A change inside a compound asset changes the fingerprint of the directory above it.");
            assertEquals(FilesFvtTestSupport.getStringProperty(fingerprints.get("arrays"), OpenMetadataProperty.CHANGE_FINGERPRINT.name),
                         FilesFvtTestSupport.getStringProperty(thirdFingerprints.get("arrays"), OpenMetadataProperty.CHANGE_FINGERPRINT.name));

            /*
             * A full rescan profiles everything, and gets the same answer.
             */
            Map<String, String> requestParameters = new HashMap<>();

            requestParameters.put(FolderRequestParameter.CHANGE_DETECTION.getName(), "FULL_RESCAN");

            List<OpenMetadataElement> fourthSurvey = survey(openMetadataStore, folderAssetGUID, requestParameters);

            changeDetection = getChangeDetectionResult(folder, 4);

            assertEquals("0", changeDetection.get("unchangedDirectoriesNotProfiled"));
            assertEquals(getAnnotation(thirdSurvey, SurveyFolderAnnotationType.MEASUREMENTS).getElementGUID(),
                         getAnnotation(fourthSurvey, SurveyFolderAnnotationType.MEASUREMENTS).getElementGUID(),
                         "Profiling every directory again should give the same measurements as the survey that skipped the unchanged ones.");

            /*
             * With folding turned off, the files inside the compound assets are profiled individually.
             */
            requestParameters = new HashMap<>();

            requestParameters.put(FolderRequestParameter.COMPOUND_ASSET_FOLDING.getName(), "NONE");

            List<OpenMetadataElement> fifthSurvey = survey(openMetadataStore, folderAssetGUID, requestParameters);

            assertTrue(getAnnotationsByPath(fifthSurvey, SurveyFolderAnnotationType.COMPOUND_ASSET).isEmpty(),
                       "No compound assets should be reported when folding is turned off.");

            measurements = getResourceProperties(getAnnotation(fifthSurvey, SurveyFolderAnnotationType.MEASUREMENTS));

            assertEquals(Integer.toString(TOTAL_FILES + 1), measurements.get(FileDirectoryMetric.FILE_COUNT.getDisplayName()));
            assertFalse(measurements.containsKey("Number of compound assets"));
            assertTrue(getFormatAnnotations(fifthSurvey, SurveyFolderAnnotationType.FORMAT_METADATA).isEmpty(),
                       "The folder survey describes the formats of compound assets only.");

            /*
             * With format extraction turned off, the compound assets are reported but no file is opened.
             */
            requestParameters = new HashMap<>();

            requestParameters.put(FormatExtractionRequestParameter.FORMAT_EXTRACTION.getName(), FormatExtractionRequestParameter.NONE);

            List<OpenMetadataElement> sixthSurvey = survey(openMetadataStore, folderAssetGUID, requestParameters);

            assertEquals(3, getAnnotationsByPath(sixthSurvey, SurveyFolderAnnotationType.COMPOUND_ASSET).size());
            assertTrue(getFormatAnnotations(sixthSurvey, SurveyFolderAnnotationType.FORMAT_METADATA).isEmpty(),
                       "No format metadata should be reported when format extraction is turned off.");
            assertTrue(getFormatAnnotations(sixthSurvey, SurveyFolderAnnotationType.DECLARED_SCHEMA).isEmpty(),
                       "No declared schema should be reported when format extraction is turned off.");
        }
        finally
        {
            if (folderAssetGUID != null)
            {
                FilesFvtTestSupport.purgeElement(openMetadataStore, folderAssetGUID);
            }
        }
    }


    @Test
    @DisplayName("The folder cataloguer catalogues each compound asset as one data set, in the zones of its folder")
    public void testCataloguerFoldsCompoundAssets() throws Exception
    {
        File folder = FilesFvtTestSupport.folderUnderTest("compoundcatalog");

        createCompoundAssets(folder);

        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();

        String folderAssetGUID = null;

        try
        {
            AssetClient     folderClient    = context.getAssetClient(OpenMetadataType.FILE_FOLDER.typeName);
            TemplateOptions templateOptions = new TemplateOptions(folderClient.getMetadataSourceOptions());

            templateOptions.setIsOwnAnchor(true);

            folderAssetGUID = folderClient.createAssetFromTemplate(templateOptions,
                                                                   FilesTemplateType.FILE_FOLDER_TEMPLATE.getTemplateGUID(),
                                                                   null,
                                                                   ParentFolder.addZoneMembership(null, RESTRICTED_ZONES),
                                                                   new HashMap<>(FilesFvtTestSupport.folderTemplatePlaceholders(folder)),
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
             * The ordinary files are catalogued; so is each compound asset, once.
             */
            int expectedFiles = STANDARD_FILES + 1;

            FilesFvtTestSupport.waitFor("the folder cataloguer to catalogue the files and compound assets in " + folder.getName(),
                                         "files.fvt.refresh.timeout.seconds",
                                         180,
                                         () -> (getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE.typeName).size() >= expectedFiles) &&
                                               (getLinkedCollectionCount(openMetadataStore, folder) >= 3));

            List<OpenMetadataElement> files = getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE.typeName);

            assertEquals(expectedFiles, files.size(),
                         "Only the files outside the compound assets should be catalogued as files.");

            for (OpenMetadataElement file : files)
            {
                String pathName = FilesFvtTestSupport.getStringProperty(file, OpenMetadataProperty.PATH_NAME.name);

                assertFalse(pathName.contains("/case1/") || pathName.contains(".zarr") || pathName.contains("flow."),
                            pathName + " is inside a compound asset and should not be catalogued as a file.");
            }

            List<OpenMetadataElement> collections = getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE_COLLECTION.typeName);

            assertEquals(3, collections.size(), "Each compound asset should be catalogued as one DataFileCollection.");

            OpenMetadataElement caseCollection = null;
            OpenMetadataElement zarrCollection = null;

            for (OpenMetadataElement collection : collections)
            {
                String              resourceName         = FilesFvtTestSupport.getStringProperty(collection, OpenMetadataProperty.RESOURCE_NAME.name);
                Map<String, String> additionalProperties = getAdditionalProperties(collection);

                assertNotNull(resourceName, "A compound asset was catalogued without the path of its files.");
                assertNotNull(additionalProperties.get("compoundAssetRule"), resourceName + " does not record the rule that recognized it.");
                assertNotNull(additionalProperties.get("foldEvidence"), resourceName + " does not record the fold evidence.");

                /*
                 * A compound asset in a restricted folder is restricted from the moment it is catalogued.
                 */
                assertEquals(RESTRICTED_ZONES, getZones(collection),
                             resourceName + " was not created in the zones of the catalogued folder above it.");

                assertEquals("file", FilesFvtTestSupport.getStringProperty(collection, OpenMetadataProperty.NAMESPACE_PATH.name),
                             resourceName + " does not record the file namespace as its namespacePath.");

                /*
                 * It is linked to the folder for its directory, which the cataloguer created.
                 */
                RelatedMetadataElementList folders = openMetadataStore.getRelatedMetadataElements(collection.getElementGUID(),
                                                                                                  1,
                                                                                                  OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName,
                                                                                                  0,
                                                                                                  FilesFvtTestSupport.MAX_PAGE_SIZE);

                assertTrue((folders != null) && (folders.getElementList() != null) && (folders.getElementList().size() == 1),
                           resourceName + " should be linked to the folder for the directory that holds it.");

                RelatedMetadataElement parentFolder = folders.getElementList().get(0);

                assertEquals(OpenMetadataType.FILE_FOLDER.typeName, parentFolder.getElement().getType().getTypeName());
                assertEquals(RESTRICTED_ZONES, getZones(parentFolder.getElement()));

                if (resourceName.endsWith(CASE_PATH))
                {
                    caseCollection = collection;

                    assertEquals(CompoundAssetRule.OPENFOAM_CASE.getRuleName(), additionalProperties.get("compoundAssetRule"));
                    assertEquals(Integer.toString(CASE_FILES), additionalProperties.get("fileCount"));
                    assertEquals(DeployedImplementationType.OPENFOAM_CASE.getDeployedImplementationType(),
                                 FilesFvtTestSupport.getStringProperty(collection, OpenMetadataProperty.DEPLOYED_IMPLEMENTATION_TYPE.name));
                }
                else if (resourceName.endsWith(ZARR_PATH))
                {
                    zarrCollection = collection;

                    assertEquals(Integer.toString(ZARR_FILES), additionalProperties.get("fileCount"));
                }
                else
                {
                    assertTrue(resourceName.endsWith(XDMF_PATH), "Unexpected compound asset " + resourceName);
                    assertEquals(CompoundAssetRule.XDMF_HDF5_PAIR.getRuleName(), additionalProperties.get("compoundAssetRule"));
                    assertEquals("flow.xdmf,flow.h5", additionalProperties.get("memberFiles"));
                }
            }

            assertNotNull(caseCollection, "The OpenFOAM case was not catalogued.");
            assertNotNull(zarrCollection, "The Zarr store was not catalogued.");

            /*
             * The case gains a time directory and the Zarr store is removed.  On the next refresh the case's
             * data set is updated and the Zarr store is reported as missing.  One absence is not enough to remove
             * a catalog entry, so the Zarr store's data set leaves the catalogue on the refresh after that.
             * Nothing else changes.
             */
            createFile(folder, CASE_PATH + "/1/U");
            deleteRecursively(new File(folder, ZARR_PATH));

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            String caseCollectionGUID = caseCollection.getElementGUID();
            String zarrCollectionGUID = zarrCollection.getElementGUID();

            FilesFvtTestSupport.waitFor("the folder cataloguer to report that the Zarr store is missing",
                                         "files.fvt.refresh.timeout.seconds",
                                         180,
                                         () ->
                                         {
                                             RelatedMetadataElementList reports = openMetadataStore.getRelatedMetadataElements(zarrCollectionGUID,
                                                                                                                                2,
                                                                                                                                OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName,
                                                                                                                                0,
                                                                                                                                FilesFvtTestSupport.MAX_PAGE_SIZE);

                                             return (reports != null) && (reports.getElementList() != null) && (! reports.getElementList().isEmpty());
                                         });

            assertEquals(3, getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE_COLLECTION.typeName).size(),
                         "The Zarr store was removed from the catalogue the first time it was missing.");

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            FilesFvtTestSupport.waitFor("the folder cataloguer to update the case and remove the Zarr store",
                                         "files.fvt.refresh.timeout.seconds",
                                         180,
                                         () -> (getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE_COLLECTION.typeName).size() == 2) &&
                                               (Integer.toString(CASE_FILES + 1).equals(getAdditionalProperties(openMetadataStore.getMetadataElementByGUID(caseCollectionGUID)).get("fileCount"))));

            assertEquals(expectedFiles, getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE.typeName).size(),
                         "A new file inside a compound asset is not catalogued as a file.");

            for (OpenMetadataElement collection : getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE_COLLECTION.typeName))
            {
                assertNotEquals(zarrCollection.getElementGUID(), collection.getElementGUID(),
                                "The Zarr store no longer exists but is still catalogued.");
            }
        }
        finally
        {
            for (String typeName : List.of(OpenMetadataType.DATA_FILE.typeName,
                                           OpenMetadataType.DATA_FILE_COLLECTION.typeName,
                                           OpenMetadataType.FILE_FOLDER.typeName))
            {
                for (OpenMetadataElement element : getCatalogued(openMetadataStore, folder, typeName))
                {
                    FilesFvtTestSupport.purgeElement(openMetadataStore, element.getElementGUID());
                }
            }

            if (folderAssetGUID != null)
            {
                FilesFvtTestSupport.purgeElement(openMetadataStore, folderAssetGUID);
            }
        }
    }


    /**
     * Catalogue a folder from the FileFolder template, so that it has the connection a survey needs.
     *
     * @param openMetadataStore store to read through
     * @param folder folder to catalogue
     * @return unique identifier of the folder asset
     * @throws Exception problem cataloguing the folder
     */
    private String catalogueFolder(OpenMetadataStore openMetadataStore,
                                   File              folder) throws Exception
    {
        String createActionGUID = new AutomatedCurationClient().initiateGovernanceActionType(FilesFvtTestSupport.governanceActionTypeQualifiedName(CREATE_FILE_FOLDER),
                                                                                              new HashMap<>(FilesFvtTestSupport.folderTemplatePlaceholders(folder)),
                                                                                              null);

        new EngineActionWaiter().waitForCompletion(createActionGUID, FilesFvtTestSupport.governanceActionTypeQualifiedName(CREATE_FILE_FOLDER));

        OpenMetadataElement folderAsset = FilesFvtTestSupport.waitForElement(openMetadataStore,
                                                                             FilesFvtTestSupport.folderAssetQualifiedName(folder),
                                                                             "the folder asset for " + folder.getName());

        assertNotNull(folderAsset, "No asset was catalogued for " + folder.getAbsolutePath());

        return folderAsset.getElementGUID();
    }


    /**
     * Survey a folder and return the annotations that the survey report links to.
     *
     * @param openMetadataStore store to read through
     * @param folderAssetGUID folder to survey
     * @param requestParameters request parameters for the survey
     * @return annotations reported by the survey
     * @throws Exception problem running the survey
     */
    private List<OpenMetadataElement> survey(OpenMetadataStore   openMetadataStore,
                                             String              folderAssetGUID,
                                             Map<String, String> requestParameters) throws Exception
    {
        String surveyActionGUID = new AutomatedCurationClient().initiateGovernanceActionType(FilesFvtTestSupport.governanceActionTypeQualifiedName(SURVEY_FOLDER),
                                                                                              requestParameters,
                                                                                              List.of(FilesFvtTestSupport.newActionTarget(ActionTarget.ANY_ASSET.getName(), folderAssetGUID)));

        new EngineActionWaiter().waitForCompletion(surveyActionGUID, FilesFvtTestSupport.governanceActionTypeQualifiedName(SURVEY_FOLDER));

        String surveyReportGUID = FilesFvtTestSupport.getRelatedGUID(openMetadataStore, surveyActionGUID, OpenMetadataType.REPORT_ORIGINATOR_RELATIONSHIP.typeName);

        assertNotNull(surveyReportGUID, "The survey completed but no survey report is linked to its engine action.");

        List<OpenMetadataElement> annotations = new ArrayList<>();

        RelatedMetadataElementList page = openMetadataStore.getRelatedMetadataElements(surveyReportGUID,
                                                                                       1,
                                                                                       OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName,
                                                                                       0,
                                                                                       FilesFvtTestSupport.MAX_PAGE_SIZE);

        if ((page != null) && (page.getElementList() != null))
        {
            for (RelatedMetadataElement annotation : page.getElementList())
            {
                annotations.add(annotation.getElement());
            }
        }

        assertFalse(annotations.isEmpty(), "The folder survey reported no annotations.");

        return annotations;
    }


    /**
     * Return the unique identifiers of the annotations reported by a survey.
     *
     * @param annotations annotations reported by a survey
     * @return set of unique identifiers
     */
    private Set<String> getGUIDs(List<OpenMetadataElement> annotations)
    {
        Set<String> guids = new HashSet<>();

        for (OpenMetadataElement annotation : annotations)
        {
            guids.add(annotation.getElementGUID());
        }

        return guids;
    }


    /**
     * Return what a survey of the folder under test said about change detection.  This describes the survey
     * rather than the folder, so it is in the audit log (message SURVEY-ACTION-SERVICE-0019) and not in an
     * annotation.
     *
     * @param folder folder under test
     * @param surveyNumber which survey of the folder, counting from 1
     * @return the directories checked, the directories that were unchanged and the files in them
     * @throws Exception the message was not logged
     */
    private Map<String, String> getChangeDetectionResult(File folder,
                                                         int  surveyNumber) throws Exception
    {
        File    auditLog = new File(FilesFvtTestSupport.getDataDirectory().getParentFile(), "logs/audit.log");
        Pattern pattern  = Pattern.compile("SURVEY-ACTION-SERVICE-0019 .* in directory " + Pattern.quote(folder.getCanonicalPath()) +
                                           "; of the (\\d+) directories checked for change, (\\d+) were unchanged since an earlier survey and their (\\d+) files");

        List<Map<String, String>> results = new ArrayList<>();

        FilesFvtTestSupport.waitFor("the audit log to record change detection for survey " + surveyNumber + " of " + folder.getName(),
                                     "files.fvt.refresh.timeout.seconds",
                                     60,
                                     () ->
                                     {
                                         results.clear();

                                         for (String line : Files.readAllLines(auditLog.toPath()))
                                         {
                                             Matcher matcher = pattern.matcher(line);

                                             if (matcher.find())
                                             {
                                                 Map<String, String> result = new HashMap<>();

                                                 result.put("directoriesCheckedForChange", matcher.group(1));
                                                 result.put("unchangedDirectoriesNotProfiled", matcher.group(2));
                                                 result.put("filesInUnchangedDirectories", matcher.group(3));

                                                 results.add(result);
                                             }
                                         }

                                         return results.size() >= surveyNumber;
                                     });

        return results.get(surveyNumber - 1);
    }


    /**
     * Return the one annotation of an annotation type.
     *
     * @param annotations annotations reported by a survey
     * @param annotationType type of annotation
     * @return annotation
     */
    private OpenMetadataElement getAnnotation(List<OpenMetadataElement>  annotations,
                                              SurveyFolderAnnotationType annotationType)
    {
        OpenMetadataElement found = null;

        for (OpenMetadataElement annotation : annotations)
        {
            if (annotationType.getName().equals(FilesFvtTestSupport.getStringProperty(annotation, OpenMetadataProperty.ANNOTATION_TYPE.name)))
            {
                assertTrue(found == null, "The survey reported more than one " + annotationType.getName() + " annotation.");
                found = annotation;
            }
        }

        assertNotNull(found, "The survey did not report a " + annotationType.getName() + " annotation.");

        return found;
    }


    /**
     * Return the annotations of an annotation type that occurs once for each directory or compound asset,
     * keyed by the path that each is about.  The surveyed folder itself is ".".
     *
     * @param annotations annotations reported by a survey
     * @param annotationType type of annotation
     * @return map of relative path to annotation
     */
    private Map<String, OpenMetadataElement> getAnnotationsByPath(List<OpenMetadataElement>  annotations,
                                                                  SurveyFolderAnnotationType annotationType)
    {
        Map<String, OpenMetadataElement> found = new HashMap<>();

        for (OpenMetadataElement annotation : annotations)
        {
            if (annotationType.getName().equals(FilesFvtTestSupport.getStringProperty(annotation, OpenMetadataProperty.ANNOTATION_TYPE.name)))
            {
                String relativePath = getResourceProperties(annotation).get("relativePath");

                if (relativePath == null)
                {
                    relativePath = getAdditionalProperties(annotation).get("relativePath");
                }

                assertNotNull(relativePath, "A " + annotationType.getName() + " annotation does not say which path it is about.");
                assertTrue(found.put(relativePath, annotation) == null,
                           "The survey reported two " + annotationType.getName() + " annotations for " + relativePath);
            }
        }

        return found;
    }


    /**
     * Return the annotations that describe the format of the files inside compound assets, keyed by the path
     * of the file that each one was read from, relative to the surveyed folder.
     *
     * @param annotations annotations reported by a survey
     * @param annotationType type of annotation: the format metadata or the declared schema
     * @return map of relative path to annotation
     */
    private Map<String, OpenMetadataElement> getFormatAnnotations(List<OpenMetadataElement>  annotations,
                                                                  SurveyFolderAnnotationType annotationType)
    {
        Map<String, OpenMetadataElement> found = new HashMap<>();

        for (OpenMetadataElement annotation : annotations)
        {
            if (annotationType.getName().equals(FilesFvtTestSupport.getStringProperty(annotation, OpenMetadataProperty.ANNOTATION_TYPE.name)))
            {
                /*
                 * The qualified name is the asset, the annotation type, the path of the file and the time.
                 */
                String[] nameParts = FilesFvtTestSupport.getStringProperty(annotation, OpenMetadataProperty.QUALIFIED_NAME.name).split("::");

                assertTrue(nameParts.length >= 4, "A " + annotationType.getName() + " annotation does not name the file it describes.");
                assertTrue(found.put(nameParts[2], annotation) == null,
                           "The survey reported two " + annotationType.getName() + " annotations for " + nameParts[2]);
            }
        }

        return found;
    }


    /**
     * Return the resource properties of a measurement annotation.
     *
     * @param annotation annotation
     * @return map, which is empty if there are none
     */
    private Map<String, String> getResourceProperties(OpenMetadataElement annotation)
    {
        return getStringMap(annotation, OpenMetadataProperty.RESOURCE_PROPERTIES.name);
    }


    /**
     * Return the additional properties of an element.
     *
     * @param element element
     * @return map, which is empty if there are none
     */
    private Map<String, String> getAdditionalProperties(OpenMetadataElement element)
    {
        return getStringMap(element, OpenMetadataProperty.ADDITIONAL_PROPERTIES.name);
    }


    /**
     * Return a map property of an element.
     *
     * @param element element
     * @param propertyName name of the property
     * @return map, which is empty if the property is not set
     */
    private Map<String, String> getStringMap(OpenMetadataElement element,
                                             String              propertyName)
    {
        Map<String, String> map = null;

        if (element != null)
        {
            map = propertyHelper.getStringMapFromProperty(FilesFvtTestSupport.TEST_MARKER,
                                                          propertyName,
                                                          element.getElementProperties(),
                                                          "getStringMap");
        }

        return (map == null) ? new HashMap<>() : map;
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
                    List<String> zones = propertyHelper.getStringArrayProperty(FilesFvtTestSupport.TEST_MARKER,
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
     * Return the elements of a type that are catalogued for the folder under test, or beneath it.
     *
     * @param openMetadataStore store to read through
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
             * Read while the cataloguer is working, so a failure here is ordinary - the caller is polling and
             * will ask again.
             */
        }

        return new ArrayList<>();
    }


    /**
     * Return the number of compound assets catalogued beneath the folder under test that have been linked to
     * a folder.  The cataloguer creates the data set and then links it, so a data set that has only just been
     * created may not have its link yet.
     *
     * @param openMetadataStore store to read through
     * @param folder folder under test
     * @return count
     * @throws Exception problem reading from the repository
     */
    private int getLinkedCollectionCount(OpenMetadataStore openMetadataStore,
                                         File              folder) throws Exception
    {
        int linkedCount = 0;

        for (OpenMetadataElement collection : getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE_COLLECTION.typeName))
        {
            RelatedMetadataElementList folders = openMetadataStore.getRelatedMetadataElements(collection.getElementGUID(),
                                                                                              1,
                                                                                              OpenMetadataType.DATA_SET_CONTENT_RELATIONSHIP.typeName,
                                                                                              0,
                                                                                              FilesFvtTestSupport.MAX_PAGE_SIZE);

            if ((folders != null) && (folders.getElementList() != null) && (! folders.getElementList().isEmpty()))
            {
                linkedCount++;
            }
        }

        return linkedCount;
    }


    /**
     * Create a file, and the directories above it.
     *
     * @param root root of the tree
     * @param relativePath path of the file
     * @throws Exception unable to create the file
     */
    private static void createFile(File root, String relativePath) throws Exception
    {
        createFile(root, relativePath, relativePath);
    }


    /**
     * Create a file with the content that its format needs.
     *
     * @param root root of the tree
     * @param relativePath path of the file
     * @param content content of the file
     * @throws Exception unable to create the file
     */
    private static void createFile(File root, String relativePath, String content) throws Exception
    {
        File file = new File(root, relativePath);

        Files.createDirectories(file.getParentFile().toPath());
        Files.writeString(file.toPath(), content);
    }


    /**
     * Remove a directory and everything in it.
     *
     * @param directory directory to remove
     */
    private static void deleteRecursively(File directory)
    {
        File[] nestedFiles = directory.listFiles();

        if (nestedFiles != null)
        {
            for (File nestedFile : nestedFiles)
            {
                deleteRecursively(nestedFile);
            }
        }

        assertTrue(directory.delete(), "Could not remove " + directory.getAbsolutePath());
    }


    /**
     * Add the compound assets to the folder under test: an OpenFOAM case with a Zarr store inside it, a Zarr
     * store, and an XDMF file with its HDF5 data file beside an ordinary file.
     *
     * @param root folder under test
     * @throws Exception unable to create the files
     */
    private static void createCompoundAssets(File root) throws Exception
    {
        createFile(root, CASE_PATH + "/constant/polyMesh/points");
        createFile(root, CASE_PATH + "/system/controlDict", """
                FoamFile
                {
                    version     2.0;
                    format      ascii;
                    class       dictionary;
                    object      controlDict;
                }

                application     simpleFoam;
                endTime         500;
                """);
        createFile(root, CASE_PATH + "/0/U");
        createFile(root, CASE_PATH + "/0/p");
        createFile(root, CASE_PATH + "/postProcessing/fields.zarr/.zgroup", "{\"zarr_format\": 2}");
        createFile(root, CASE_PATH + "/postProcessing/fields.zarr/0.0");

        createFile(root, ZARR_PATH + "/.zgroup", "{\"zarr_format\": 2}");
        createFile(root, ZARR_PATH + "/temperature/.zarray",
                   "{\"zarr_format\": 2, \"shape\": [2, 2], \"chunks\": [1, 2], \"dtype\": \"<f8\", \"compressor\": null, \"fill_value\": 0, \"order\": \"C\"}");
        createFile(root, ZARR_PATH + "/temperature/0.0");
        createFile(root, ZARR_PATH + "/temperature/0.1");

        createFile(root, XDMF_PATH, """
                <?xml version="1.0" ?>
                <Xdmf Version="3.0">
                  <Domain>
                    <Grid Name="mesh" GridType="Uniform">
                      <Topology TopologyType="Tetrahedron" NumberOfElements="12">
                        <DataItem Dimensions="12 4" Format="HDF">flow.h5:/mesh/topology</DataItem>
                      </Topology>
                      <Attribute Name="pressure" AttributeType="Scalar" Center="Node">
                        <DataItem Dimensions="8" Format="HDF">flow.h5:/pressure</DataItem>
                      </Attribute>
                    </Grid>
                  </Domain>
                </Xdmf>
                """);
        createFile(root, "results/flow.h5");
        createFile(root, "results/notes.txt");
    }
}
