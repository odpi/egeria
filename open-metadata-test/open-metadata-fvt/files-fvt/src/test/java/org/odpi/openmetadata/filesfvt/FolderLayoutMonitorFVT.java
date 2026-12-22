/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */

package org.odpi.openmetadata.filesfvt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.controls.FilesTemplateType;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.DirectoryLayoutCataloguer;
import org.odpi.openmetadata.adapters.connectors.surveyaction.surveyfolder.layout.DirectoryLayout;
import org.odpi.openmetadata.contentpacks.core.RequestTypeDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ConnectorContextBase;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.DataFieldClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.FolderLayoutClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.GovernanceDefinitionClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.DataFieldProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.PathSegmentTokenProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.LayoutStandardRuleProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.NewElementOptions;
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
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The folder cataloguer matches the files and directories that it catalogues against the layout specifications
 * of the folder.  It records the path names that it finds in a DirectorySchemaType attached to the folder, with
 * a PathSegmentAttribute for each kind of path that is linked to the PathSegmentSpecification that it matches.
 * It gives each file and folder the artifact role of its path segment, links it to its PathSegmentAttribute with
 * LineageMapping, and records the values of the tokens that the specification asks for as data values.  A path
 * segment that is no longer found is removed by the next refresh.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class FolderLayoutMonitorFVT
{
    private static final RequestTypeDefinition CATALOG_FILE_FOLDER = RequestTypeDefinition.CATALOG_FILE_FOLDER;

    private static final String LAYOUT_VERSION = "1.0";
    private static final String RESULTS_ROLE   = "results summary";

    /**
     * The first four lines describe what every folder under test is given by the suite; the rest describe the
     * runs.  The folder is closed, so a file that the layout does not describe is unexpected.
     */
    private static final String RUNS_TEMPLATE = """
            measurements.csv
            notes.txt
            settings.json
            nested/
            run_{n}/ [multiple]
            run_{n}/results.csv [role=results summary]
            """;

    private static final String RUN_SEGMENT     = "run_{n}/";
    private static final String RESULTS_SEGMENT = "run_{n}/results.csv";
    private static final String STRAY_SEGMENT   = "run_{n}/scratch.csv";

    private static final String FIRST_RESULTS  = "run_001" + File.separator + "results.csv";
    private static final String SECOND_RESULTS = "run_002" + File.separator + "results.csv";
    private static final String STRAY_FILE     = "run_002" + File.separator + "scratch.csv";

    private final PropertyHelper propertyHelper = new PropertyHelper();


    @Test
    @DisplayName("The folder cataloguer records the path names it finds against the layout of the folder")
    public void testLayoutRecordedByCataloguer() throws Exception
    {
        File folder = FilesFvtTestSupport.folderUnderTest("layoutmonitor");

        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();

        String specificationName  = OpenMetadataType.DATA_FOLDER_LAYOUT_SPECIFICATION.typeName + "::" + FilesFvtTestSupport.TEST_MARKER + "-monitor-runs";
        String specificationQName = DirectoryLayoutCataloguer.getVersionedQualifiedName(specificationName, LAYOUT_VERSION);
        String ruleName           = OpenMetadataType.LAYOUT_STANDARD_RULE.typeName + "::" + FilesFvtTestSupport.TEST_MARKER + "-monitor-runs";
        String dataFieldName      = OpenMetadataType.DATA_FIELD.typeName + "::" + FilesFvtTestSupport.TEST_MARKER + "-monitor-run-number";

        String       folderAssetGUID   = null;
        String       specificationGUID = null;
        String       ruleGUID          = null;
        String       dataFieldGUID     = null;
        List<String> dataValueNames    = List.of(OpenMetadataType.LITERAL_DATA_VALUE.typeName + "::" + dataFieldName + "::001",
                                                 OpenMetadataType.LITERAL_DATA_VALUE.typeName + "::" + dataFieldName + "::002");

        try
        {
            assertTrue(new File(folder, "notes.txt").isFile(), "The folder under test was not built: " + folder.getAbsolutePath());

            createFile(folder, FIRST_RESULTS);
            createFile(folder, SECOND_RESULTS);
            createFile(folder, STRAY_FILE);

            /*
             * The folder is catalogued and given its layout before the cataloguer first looks at it.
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

            specificationGUID = new DirectoryLayoutCataloguer(context).catalogLayout(specificationName,
                                                                                     LAYOUT_VERSION,
                                                                                     "Runs layout",
                                                                                     "Layout used by the files-fvt suite.",
                                                                                     DirectoryLayout.fromTemplate(RUNS_TEMPLATE));

            OpenMetadataElement runSegment     = getByName(openMetadataStore, specificationQName + "::" + RUN_SEGMENT);
            OpenMetadataElement resultsSegment = getByName(openMetadataStore, specificationQName + "::" + RESULTS_SEGMENT);

            assertNotNull(runSegment, "No path segment specification for " + RUN_SEGMENT);
            assertNotNull(resultsSegment, "No path segment specification for " + RESULTS_SEGMENT);

            /*
             * The run number is a data field, and its value is recorded for each run.
             */
            DataFieldClient   dataFieldClient   = context.getDataFieldClient();
            NewElementOptions newElementOptions = new NewElementOptions(dataFieldClient.getMetadataSourceOptions());

            newElementOptions.setIsOwnAnchor(true);

            DataFieldProperties dataFieldProperties = new DataFieldProperties();

            dataFieldProperties.setQualifiedName(dataFieldName);
            dataFieldProperties.setDisplayName("Run number");

            dataFieldGUID = dataFieldClient.createDataField(newElementOptions, null, dataFieldProperties, null);

            FolderLayoutClient folderLayoutClient = context.getFolderLayoutClient();

            PathSegmentTokenProperties tokenProperties = new PathSegmentTokenProperties();

            tokenProperties.setTokenName("n");
            tokenProperties.setPosition(1);
            tokenProperties.setRecordValue(true);

            folderLayoutClient.linkPathSegmentToken(runSegment.getElementGUID(), dataFieldGUID, folderLayoutClient.getMakeAnchorOptions(false), tokenProperties);

            GovernanceDefinitionClient ruleClient = context.getGovernanceDefinitionClient(OpenMetadataType.LAYOUT_STANDARD_RULE.typeName);

            newElementOptions = new NewElementOptions(ruleClient.getMetadataSourceOptions());

            newElementOptions.setIsOwnAnchor(true);

            LayoutStandardRuleProperties ruleProperties = new LayoutStandardRuleProperties();

            ruleProperties.setQualifiedName(ruleName);
            ruleProperties.setDisplayName(ruleName);
            ruleProperties.setEnforcementMode("advisory");

            ruleGUID = ruleClient.createGovernanceDefinition(newElementOptions, null, ruleProperties, null);

            folderLayoutClient.linkDataFolderLayoutDefinition(ruleGUID, specificationGUID, folderLayoutClient.getMakeAnchorOptions(false), null);
            ruleClient.addGovernanceDefinitionToElement(folderAssetGUID, ruleGUID, ruleClient.getMakeAnchorOptions(false), null);

            String catalogActionGUID = new AutomatedCurationClient().initiateGovernanceActionType(
                    FilesFvtTestSupport.governanceActionTypeQualifiedName(CATALOG_FILE_FOLDER),
                    new HashMap<>(),
                    List.of(FilesFvtTestSupport.newActionTarget(ActionTarget.NEW_ASSET.getName(), folderAssetGUID)));

            new EngineActionWaiter().waitForCompletion(catalogActionGUID,
                                                        FilesFvtTestSupport.governanceActionTypeQualifiedName(CATALOG_FILE_FOLDER));

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            /*
             * The path names are recorded once the whole folder has been catalogued, and the files are linked
             * to them last of all.
             */
            String schemaTypeName = OpenMetadataType.DIRECTORY_SCHEMA_TYPE.typeName + "::" +
                    FilesFvtTestSupport.getStringProperty(openMetadataStore.getMetadataElementByGUID(folderAssetGUID), OpenMetadataProperty.QUALIFIED_NAME.name);

            String resultsAttributeName = schemaTypeName + "::" + RESULTS_SEGMENT;

            FilesFvtTestSupport.waitFor("the folder cataloguer to record the layout of " + folder.getName(),
                                         "files.fvt.refresh.timeout.seconds",
                                         180,
                                         () ->
                                         {
                                             OpenMetadataElement resultsAttribute = getByName(openMetadataStore, resultsAttributeName);
                                             OpenMetadataElement secondResults    = getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE.typeName, SECOND_RESULTS);

                                             return (resultsAttribute != null) && (secondResults != null) &&
                                                    (getRelatedGUIDs(openMetadataStore, secondResults.getElementGUID(), 1, OpenMetadataType.LINEAGE_MAPPING_RELATIONSHIP.typeName).contains(resultsAttribute.getElementGUID()));
                                         });

            /*
             * The folder has a directory schema that is linked to the layout specification.
             */
            String schemaTypeGUID = FilesFvtTestSupport.getRelatedGUID(openMetadataStore, folderAssetGUID, OpenMetadataType.SCHEMA_RELATIONSHIP.typeName);

            assertNotNull(schemaTypeGUID, "The folder has no schema.");
            assertEquals(schemaTypeName, FilesFvtTestSupport.getStringProperty(openMetadataStore.getMetadataElementByGUID(schemaTypeGUID), OpenMetadataProperty.QUALIFIED_NAME.name));
            assertEquals(List.of(specificationGUID),
                         getRelatedGUIDs(openMetadataStore, schemaTypeGUID, 2, OpenMetadataType.DIRECTORY_SCHEMA_TYPE_DEFINITION_RELATIONSHIP.typeName),
                         "The directory schema should be linked to the layout specification that it was matched against.");

            /*
             * Each kind of path has a path segment attribute, linked to the specification that it matches.
             */
            OpenMetadataElement runAttribute     = getByName(openMetadataStore, schemaTypeName + "::" + RUN_SEGMENT);
            OpenMetadataElement resultsAttribute = getByName(openMetadataStore, resultsAttributeName);
            OpenMetadataElement strayAttribute   = getByName(openMetadataStore, schemaTypeName + "::" + STRAY_SEGMENT);

            assertNotNull(runAttribute, "No path segment attribute for " + RUN_SEGMENT);
            assertNotNull(strayAttribute, "No path segment attribute for the file that the layout does not describe.");
            assertNotNull(getByName(openMetadataStore, schemaTypeName + "::notes.txt"), "No path segment attribute for notes.txt");

            assertEquals("true", FilesFvtTestSupport.getStringProperty(runAttribute, OpenMetadataProperty.MULTIPLE.name),
                         "Two directories match " + RUN_SEGMENT);
            assertEquals(RESULTS_ROLE, FilesFvtTestSupport.getStringProperty(resultsAttribute, OpenMetadataProperty.ARTIFACT_ROLE.name));
            assertEquals(List.of(runSegment.getElementGUID()),
                         getRelatedGUIDs(openMetadataStore, runAttribute.getElementGUID(), 2, OpenMetadataType.PATH_SEGMENT_DEFINITION_RELATIONSHIP.typeName));
            assertEquals(List.of(resultsSegment.getElementGUID()),
                         getRelatedGUIDs(openMetadataStore, resultsAttribute.getElementGUID(), 2, OpenMetadataType.PATH_SEGMENT_DEFINITION_RELATIONSHIP.typeName));
            assertEquals(List.of(),
                         getRelatedGUIDs(openMetadataStore, strayAttribute.getElementGUID(), 2, OpenMetadataType.PATH_SEGMENT_DEFINITION_RELATIONSHIP.typeName),
                         "A file that the layout does not describe has no definition.");

            /*
             * Each file has the role of its path segment and is linked to its path segment attribute.
             */
            for (String resultsFile : List.of(FIRST_RESULTS, SECOND_RESULTS))
            {
                OpenMetadataElement file = getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE.typeName, resultsFile);

                assertNotNull(file, resultsFile + " was not catalogued.");
                assertEquals(RESULTS_ROLE, FilesFvtTestSupport.getStringProperty(file, OpenMetadataProperty.ARTIFACT_ROLE.name),
                             resultsFile + " should have the artifact role of its path segment.");
                assertEquals(List.of(resultsAttribute.getElementGUID()),
                             getRelatedGUIDs(openMetadataStore, file.getElementGUID(), 1, OpenMetadataType.LINEAGE_MAPPING_RELATIONSHIP.typeName),
                             resultsFile + " should be linked to its path segment attribute.");
            }

            OpenMetadataElement strayFile = getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE.typeName, STRAY_FILE);

            assertNotNull(strayFile, STRAY_FILE + " was not catalogued.");
            assertNull(FilesFvtTestSupport.getStringProperty(strayFile, OpenMetadataProperty.ARTIFACT_ROLE.name));
            assertEquals(List.of(strayAttribute.getElementGUID()),
                         getRelatedGUIDs(openMetadataStore, strayFile.getElementGUID(), 1, OpenMetadataType.LINEAGE_MAPPING_RELATIONSHIP.typeName));

            /*
             * So do the folders for the runs.
             */
            OpenMetadataElement firstRunFolder = getCatalogued(openMetadataStore, folder, OpenMetadataType.FILE_FOLDER.typeName, "run_001");

            assertNotNull(firstRunFolder, "The folder for run_001 was not catalogued.");
            assertEquals(List.of(runAttribute.getElementGUID()),
                         getRelatedGUIDs(openMetadataStore, firstRunFolder.getElementGUID(), 1, OpenMetadataType.LINEAGE_MAPPING_RELATIONSHIP.typeName),
                         "The folder for run_001 should be linked to its path segment attribute.");

            /*
             * The run number of each file is a data value, linked to the data field that describes it.
             */
            OpenMetadataElement firstValue  = getByName(openMetadataStore, dataValueNames.get(0));
            OpenMetadataElement secondValue = getByName(openMetadataStore, dataValueNames.get(1));

            assertNotNull(firstValue, "No data value for run 001.");
            assertNotNull(secondValue, "No data value for run 002.");

            assertEquals(List.of(firstValue.getElementGUID()),
                         getRelatedGUIDs(openMetadataStore,
                                         getCatalogued(openMetadataStore, folder, OpenMetadataType.DATA_FILE.typeName, FIRST_RESULTS).getElementGUID(),
                                         1,
                                         OpenMetadataType.PROCESSING_VARIABLE_RELATIONSHIP.typeName),
                         FIRST_RESULTS + " should be linked to the value of its run number.");

            List<String> dataFieldValues = getRelatedGUIDs(openMetadataStore, dataFieldGUID, 1, OpenMetadataType.DATA_FIELD_VALUE_RELATIONSHIP.typeName);

            assertTrue(dataFieldValues.contains(firstValue.getElementGUID()) && dataFieldValues.contains(secondValue.getElementGUID()),
                       "The data field should be linked to both of its values: " + dataFieldValues);

            /*
             * When the stray file goes, the next refresh removes its path segment attribute, and leaves the rest.
             */
            assertTrue(new File(folder, STRAY_FILE).delete(), "Could not delete " + STRAY_FILE);

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            FilesFvtTestSupport.waitFor("the folder cataloguer to remove the path segment attribute for " + STRAY_FILE,
                                         "files.fvt.refresh.timeout.seconds",
                                         180,
                                         () -> getByName(openMetadataStore, schemaTypeName + "::" + STRAY_SEGMENT) == null);

            assertNotNull(getByName(openMetadataStore, resultsAttributeName), "The path segment attribute for the results files was removed.");
            assertFalse(getRelatedGUIDs(openMetadataStore, resultsAttribute.getElementGUID(), 2, OpenMetadataType.LINEAGE_MAPPING_RELATIONSHIP.typeName).isEmpty(),
                        "The results files are no longer linked to their path segment attribute.");
        }
        finally
        {
            for (String typeName : List.of(OpenMetadataType.DATA_FILE.typeName, OpenMetadataType.FILE_FOLDER.typeName))
            {
                for (OpenMetadataElement element : getCatalogued(openMetadataStore, folder, typeName))
                {
                    if (! element.getElementGUID().equals(folderAssetGUID))
                    {
                        FilesFvtTestSupport.purgeElement(openMetadataStore, element.getElementGUID());
                    }
                }
            }

            for (String dataValueName : dataValueNames)
            {
                OpenMetadataElement dataValue = getByName(openMetadataStore, dataValueName);

                if (dataValue != null)
                {
                    FilesFvtTestSupport.purgeElement(openMetadataStore, dataValue.getElementGUID());
                }
            }

            for (String elementGUID : new String[]{folderAssetGUID, ruleGUID, specificationGUID, dataFieldGUID})
            {
                if (elementGUID != null)
                {
                    FilesFvtTestSupport.purgeElement(openMetadataStore, elementGUID);
                }
            }
        }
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
        File file = new File(root, relativePath);

        Files.createDirectories(file.getParentFile().toPath());
        Files.writeString(file.toPath(), "run,value\n1,2\n");
    }


    /**
     * Return the element with a qualified name.
     *
     * @param openMetadataStore client for the open metadata store
     * @param qualifiedName qualified name
     * @return element or null
     */
    private static OpenMetadataElement getByName(OpenMetadataStore openMetadataStore,
                                                 String            qualifiedName)
    {
        try
        {
            return openMetadataStore.getMetadataElementByUniqueName(qualifiedName, OpenMetadataProperty.QUALIFIED_NAME.name);
        }
        catch (Exception error)
        {
            return null;
        }
    }


    /**
     * Return the unique identifiers of the elements related to an element.
     *
     * @param openMetadataStore client for the open metadata store
     * @param elementGUID element to start from
     * @param startingAtEnd which end of the relationship the starting element is at
     * @param relationshipTypeName relationship to follow
     * @return list of unique identifiers
     * @throws Exception problem reading from the repository
     */
    private static List<String> getRelatedGUIDs(OpenMetadataStore openMetadataStore,
                                                String            elementGUID,
                                                int               startingAtEnd,
                                                String            relationshipTypeName) throws Exception
    {
        List<String> relatedGUIDs = new ArrayList<>();

        RelatedMetadataElementList related = openMetadataStore.getRelatedMetadataElements(elementGUID,
                                                                                           startingAtEnd,
                                                                                           relationshipTypeName,
                                                                                           0,
                                                                                           FilesFvtTestSupport.MAX_PAGE_SIZE);

        if ((related != null) && (related.getElementList() != null))
        {
            for (RelatedMetadataElement relatedElement : related.getElementList())
            {
                if ((relatedElement != null) && (relatedElement.getElement() != null))
                {
                    relatedGUIDs.add(relatedElement.getElement().getElementGUID());
                }
            }
        }

        return relatedGUIDs;
    }


    /**
     * Return the catalogue entry for a file or directory beneath the folder under test.  The platform may see
     * the folder at a different path, so it is matched on the end of its path name.
     *
     * @param openMetadataStore client for the open metadata store
     * @param folder folder under test
     * @param typeName type of element
     * @param relativePath path beneath the folder
     * @return the element, or null if it is not catalogued
     */
    private OpenMetadataElement getCatalogued(OpenMetadataStore openMetadataStore,
                                              File              folder,
                                              String            typeName,
                                              String            relativePath)
    {
        String pathEnd = File.separator + folder.getName() + File.separator + relativePath;

        for (OpenMetadataElement element : getCatalogued(openMetadataStore, folder, typeName))
        {
            String pathName = FilesFvtTestSupport.getStringProperty(element, OpenMetadataProperty.PATH_NAME.name);

            if ((pathName != null) && (pathName.endsWith(pathEnd)))
            {
                return element;
            }
        }

        return null;
    }


    /**
     * Return the elements of a type that are catalogued beneath the folder under test.
     *
     * @param openMetadataStore client for the open metadata store
     * @param folder folder under test
     * @param typeName type of element
     * @return list of elements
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
             * The caller treats a failed search as nothing found, and tries again.
             */
        }

        return new ArrayList<>();
    }
}
