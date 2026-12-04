/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.filesfvt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adapters.connectors.integration.basicfiles.controls.FilesTemplateType;
import org.odpi.openmetadata.contentpacks.core.RequestTypeDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.opengovernance.properties.EngineActionElement;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.AssetClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ClassificationExplorerClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ConnectorContextBase;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.controls.MissingResourceRequest;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ActivityStatus;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.enums.Regenerability;
import org.odpi.openmetadata.frameworks.openmetadata.properties.AttachedClassification;
import org.odpi.openmetadata.frameworks.openmetadata.properties.DerivedDataProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyComparisonOperator;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.SearchProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.TemplateOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * RegenerabilityFVT checks that the catalog can say whether derived content can be produced again.
 * <br><br>
 * A folder of files is catalogued and monitored by the folder cataloguer.  Lineage is added to say that a job
 * read two of the files and wrote a third, and that a second job read a file that nothing monitors and wrote a
 * fourth.  The Assess Regenerability governance action then records, in the DerivedData classification of each
 * derived file, the job that produces it, how many of the job's inputs were looked for and found, and how long
 * the job's last successful run took.
 * <br><br>
 * The assessment follows the evidence: when an input disappears, the first report that it is missing is not
 * reliable, so regenerability is no longer established; once a steward confirms that the input has gone, the
 * derived file can not be regenerated.  An assessment that a steward made is never overwritten.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class RegenerabilityFVT
{
    private static final RequestTypeDefinition CATALOG_FILE_FOLDER = RequestTypeDefinition.CATALOG_FILE_FOLDER;

    /*
     * The guards of the Regenerability Assessor, as a caller of the governance action type sees them.
     */
    private static final String REGENERABLE_GUARD     = "regenerable";
    private static final String NOT_REGENERABLE_GUARD = "not-regenerable";
    private static final String NOT_ESTABLISHED_GUARD = "regenerability-not-established";
    private static final String STEWARD_GUARD         = "steward-assessment-kept";

    private static final long RUN_ELAPSED_TIME = 5400000L;

    private final PropertyHelper propertyHelper = new PropertyHelper();


    /**
     * Catalogue a folder, describe how some of its files were derived, and assess whether they can be
     * regenerated as the inputs come and go.
     *
     * @throws Exception the test failed
     */
    @Test
    @DisplayName("Derived files are classified by whether their recipe and its inputs are still there")
    public void testRegenerability() throws Exception
    {
        File folder           = FilesFvtTestSupport.folderUnderTest("regenerability");
        File nestedFolder     = new File(folder, FilesFvtTestSupport.NESTED_FOLDER_NAME);
        File measurementsFile = new File(folder, "measurements.csv");
        File notesFile        = new File(folder, "notes.txt");
        File settingsFile     = new File(folder, "settings.json");
        File archiveFile      = new File(nestedFolder, "archive.txt");

        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();

        String              folderAssetGUID = null;
        Map<String, String> elementGUIDs    = new LinkedHashMap<>();
        List<String>        createdGUIDs    = new ArrayList<>();

        try
        {
            assertTrue(nestedFolder.isDirectory(), "The folder under test was not built: " + nestedFolder.getAbsolutePath());

            /*
             * Catalogue the folder and everything in it.  The folder becomes a catalog target of the folder
             * cataloguer, so the files beneath it are monitored.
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

            String measurementsGUID = getGUID(elementGUIDs, measurementsFile);
            String notesGUID        = getGUID(elementGUIDs, notesFile);
            String settingsGUID     = getGUID(elementGUIDs, settingsFile);
            String archiveGUID      = getGUID(elementGUIDs, archiveFile);

            /*
             * THE LINEAGE
             * The report job read measurements.csv and settings.json and wrote notes.txt; its last successful
             * run took an hour and a half.  The archive job read a file that is in the catalog, but that
             * nothing monitors, and wrote archive.txt.
             */
            String reportJobGUID = this.createElement(openMetadataStore, createdGUIDs, OpenMetadataType.DEPLOYED_SOFTWARE_COMPONENT.typeName, folder, "report-job", null);

            Date runStart = new Date(System.currentTimeMillis() - (2 * RUN_ELAPSED_TIME));

            ElementProperties runProperties = propertyHelper.addEnumProperty(null, OpenMetadataProperty.ACTIVITY_STATUS.name, ActivityStatus.getOpenTypeName(), ActivityStatus.COMPLETED.name());

            runProperties = propertyHelper.addDateProperty(runProperties, OpenMetadataProperty.START_TIME.name, runStart);
            runProperties = propertyHelper.addDateProperty(runProperties, OpenMetadataProperty.COMPLETION_TIME.name, new Date(runStart.getTime() + RUN_ELAPSED_TIME));

            String reportRunGUID = this.createElement(openMetadataStore, createdGUIDs, OpenMetadataType.TRANSIENT_EMBEDDED_PROCESS.typeName, folder, "report-job-run", runProperties);

            openMetadataStore.createRelatedElementsInStore(OpenMetadataType.PROCESS_HIERARCHY_RELATIONSHIP.typeName, reportJobGUID, reportRunGUID, null, null, null);
            openMetadataStore.createRelatedElementsInStore(OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName, measurementsGUID, reportJobGUID, null, null, null);
            openMetadataStore.createRelatedElementsInStore(OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName, settingsGUID, reportJobGUID, null, null, null);
            openMetadataStore.createRelatedElementsInStore(OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName, reportJobGUID, notesGUID, null, null, null);

            String archiveJobGUID  = this.createElement(openMetadataStore, createdGUIDs, OpenMetadataType.DEPLOYED_SOFTWARE_COMPONENT.typeName, folder, "archive-job", null);
            String unmonitoredGUID = this.createElement(openMetadataStore, createdGUIDs, OpenMetadataType.DATA_FILE.typeName, folder, "unmonitored-input", null);

            openMetadataStore.createRelatedElementsInStore(OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName, unmonitoredGUID, archiveJobGUID, null, null, null);
            openMetadataStore.createRelatedElementsInStore(OpenMetadataType.DATA_FLOW_RELATIONSHIP.typeName, archiveJobGUID, archiveGUID, null, null, null);

            /*
             * ALL THE INPUTS ARE THERE
             * Assessing the folder assesses the files beneath it.  notes.txt can be regenerated.  It is not
             * known whether archive.txt can be, because nobody has looked for its input.  The files that no
             * process produces are not classified.
             */
            EngineActionElement assessment = this.runAction(RequestTypeDefinition.ASSESS_REGENERABILITY, new HashMap<>(), ActionTarget.NEW_ASSET.getName(), folderAssetGUID);

            assertEquals(List.of(REGENERABLE_GUARD, NOT_ESTABLISHED_GUARD), assessment.getCompletionGuards(), assessment.getCompletionMessage());

            ElementProperties notesAssessment = this.getDerivedData(openMetadataStore, notesGUID);

            assertNotNull(notesAssessment, notesFile.getName() + " was not classified as derived data.");
            assertEquals(Regenerability.YES.name(), this.getRegenerable(notesAssessment), notesFile.getName() + " has a recipe and both of its inputs are monitored.");
            assertEquals(reportJobGUID, this.getString(notesAssessment, OpenMetadataProperty.RECIPE_PROCESS_GUID), "The recipe is the job, not the run or the file.");
            assertEquals(2, this.getInt(notesAssessment, OpenMetadataProperty.INPUT_COUNT));
            assertEquals(2, this.getInt(notesAssessment, OpenMetadataProperty.INPUTS_PRESENT));
            assertEquals(0, this.getInt(notesAssessment, OpenMetadataProperty.INPUTS_MISSING));
            assertEquals(0, this.getInt(notesAssessment, OpenMetadataProperty.INPUTS_NOT_MEASURED));
            assertEquals(RUN_ELAPSED_TIME,
                         propertyHelper.getNullableLongProperty("files-fvt", OpenMetadataProperty.REGENERATION_COST_HINT.name, notesAssessment, "testRegenerability"),
                         "The cost hint is the elapsed time of the last successful run of the recipe.");
            assertNotNull(this.getString(notesAssessment, OpenMetadataProperty.COST_HINT_BASIS), "The classification does not say where the cost hint came from.");
            assertNotNull(this.getString(notesAssessment, OpenMetadataProperty.BASIS), "The classification does not say what the assessment is based on.");

            ElementProperties archiveAssessment = this.getDerivedData(openMetadataStore, archiveGUID);

            assertNotNull(archiveAssessment, archiveFile.getName() + " was not classified as derived data.");
            assertEquals(Regenerability.NOT_ESTABLISHED.name(), this.getRegenerable(archiveAssessment), "The input to the archive job is not monitored and has not been surveyed.");
            assertEquals(archiveJobGUID, this.getString(archiveAssessment, OpenMetadataProperty.RECIPE_PROCESS_GUID));
            assertEquals(1, this.getInt(archiveAssessment, OpenMetadataProperty.INPUT_COUNT));
            assertEquals(0, this.getInt(archiveAssessment, OpenMetadataProperty.INPUTS_PRESENT));
            assertEquals(1, this.getInt(archiveAssessment, OpenMetadataProperty.INPUTS_NOT_MEASURED));
            assertNull(propertyHelper.getNullableLongProperty("files-fvt", OpenMetadataProperty.REGENERATION_COST_HINT.name, archiveAssessment, "testRegenerability"),
                       "The archive job has never run, so there is no cost hint.");

            assertNull(this.getDerivedData(openMetadataStore, measurementsGUID), measurementsFile.getName() + " is not produced by a process and must not be classified.");
            assertNull(this.getDerivedData(openMetadataStore, folderAssetGUID), "The folder is not produced by a process and must not be classified.");

            /*
             * A STEWARD'S ASSESSMENT IS KEPT
             * The steward knows something that the lineage does not say.
             */
            ClassificationExplorerClient classificationClient = context.getClassificationExplorerClient();

            DerivedDataProperties stewardAssessment = new DerivedDataProperties();

            stewardAssessment.setRegenerable(Regenerability.NO);
            stewardAssessment.setBasis("The archive job needs a licence that has lapsed");

            classificationClient.updateDerivedDataClassification(archiveGUID, stewardAssessment, classificationClient.getUpdateOptions(false));

            assessment = this.runAction(RequestTypeDefinition.ASSESS_REGENERABILITY, new HashMap<>(), ActionTarget.NEW_ASSET.getName(), archiveGUID);

            assertEquals(List.of(STEWARD_GUARD), assessment.getCompletionGuards(), assessment.getCompletionMessage());

            archiveAssessment = this.getDerivedData(openMetadataStore, archiveGUID);

            assertEquals(Regenerability.NO.name(), this.getRegenerable(archiveAssessment), "The steward's assessment was overwritten.");
            assertEquals("The archive job needs a licence that has lapsed", this.getString(archiveAssessment, OpenMetadataProperty.BASIS));

            /*
             * AN INPUT DISAPPEARS
             * The first report that settings.json is missing is not reliable evidence, so it is no longer
             * established that notes.txt can be regenerated.
             */
            assertTrue(settingsFile.delete(), "Could not remove " + settingsFile.getAbsolutePath());

            OMAGPlatformExtension.getIntegrationDaemonClient().refreshConnectors();

            OpenMetadataElement missingRequest = this.waitForMissingResourceRequest(openMetadataStore, settingsGUID, settingsFile);

            assessment = this.runAction(RequestTypeDefinition.ASSESS_REGENERABILITY, new HashMap<>(), ActionTarget.NEW_ASSET.getName(), notesGUID);

            assertEquals(List.of(NOT_ESTABLISHED_GUARD), assessment.getCompletionGuards(), assessment.getCompletionMessage());

            notesAssessment = this.getDerivedData(openMetadataStore, notesGUID);

            assertEquals(Regenerability.NOT_ESTABLISHED.name(), this.getRegenerable(notesAssessment), "One report that an input is missing is not enough to say that it has gone.");
            assertEquals(1, this.getInt(notesAssessment, OpenMetadataProperty.INPUTS_PRESENT));
            assertEquals(0, this.getInt(notesAssessment, OpenMetadataProperty.INPUTS_MISSING));
            assertEquals(1, this.getInt(notesAssessment, OpenMetadataProperty.INPUTS_NOT_MEASURED));

            /*
             * THE STEWARD CONFIRMS THAT IT HAS GONE
             * settings.json is archived.  notes.txt can not be regenerated, and the lineage that says why is
             * still there.
             */
            this.runAction(RequestTypeDefinition.CONFIRM_MISSING_RESOURCE, new HashMap<>(), MissingResourceRequest.ACTION_TARGET_NAME, missingRequest.getElementGUID());

            assessment = this.runAction(RequestTypeDefinition.ASSESS_REGENERABILITY, new HashMap<>(), ActionTarget.NEW_ASSET.getName(), notesGUID);

            assertEquals(List.of(NOT_REGENERABLE_GUARD), assessment.getCompletionGuards(), assessment.getCompletionMessage());

            notesAssessment = this.getDerivedData(openMetadataStore, notesGUID);

            assertEquals(Regenerability.NO.name(), this.getRegenerable(notesAssessment), "An input has gone, so the content can not be regenerated.");
            assertEquals(2, this.getInt(notesAssessment, OpenMetadataProperty.INPUT_COUNT), "The archived input is still an input.");
            assertEquals(1, this.getInt(notesAssessment, OpenMetadataProperty.INPUTS_PRESENT));
            assertEquals(1, this.getInt(notesAssessment, OpenMetadataProperty.INPUTS_MISSING));
            assertEquals(0, this.getInt(notesAssessment, OpenMetadataProperty.INPUTS_NOT_MEASURED));
            assertEquals(reportJobGUID, this.getString(notesAssessment, OpenMetadataProperty.RECIPE_PROCESS_GUID));
        }
        finally
        {
            for (String elementGUID : createdGUIDs)
            {
                FilesFvtTestSupport.purgeElement(openMetadataStore, elementGUID);
            }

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
     * Create an element for the lineage.
     *
     * @param openMetadataStore open metadata store
     * @param createdGUIDs where to record the unique identifier so that the element is removed afterwards
     * @param typeName type of element
     * @param folder folder under test
     * @param name name of the element
     * @param properties other properties
     * @return unique identifier
     * @throws Exception the element was not created
     */
    private String createElement(OpenMetadataStore openMetadataStore,
                                 List<String>      createdGUIDs,
                                 String            typeName,
                                 File              folder,
                                 String            name,
                                 ElementProperties properties) throws Exception
    {
        ElementProperties elementProperties = propertyHelper.addStringProperty(properties,
                                                                               OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                               typeName + "::" + FilesFvtTestSupport.TEST_MARKER + "::" + folder.getName() + "::" + name);

        elementProperties = propertyHelper.addStringProperty(elementProperties, OpenMetadataProperty.DISPLAY_NAME.name, name);

        String elementGUID = openMetadataStore.createMetadataElementInStore(typeName, null, null, elementProperties);

        assertNotNull(elementGUID, name + " was not created.");

        createdGUIDs.add(elementGUID);

        return elementGUID;
    }


    /**
     * Return the properties of the DerivedData classification of an element.
     *
     * @param openMetadataStore open metadata store
     * @param elementGUID unique identifier of the element
     * @return properties, or null if the element is not classified
     * @throws Exception the element could not be retrieved
     */
    private ElementProperties getDerivedData(OpenMetadataStore openMetadataStore,
                                             String            elementGUID) throws Exception
    {
        OpenMetadataElement element = openMetadataStore.getMetadataElementByGUID(elementGUID);

        if ((element != null) && (element.getClassifications() != null))
        {
            for (AttachedClassification classification : element.getClassifications())
            {
                if (OpenMetadataType.DERIVED_DATA_CLASSIFICATION.typeName.equals(classification.getClassificationName()))
                {
                    return (classification.getClassificationProperties() == null) ? new ElementProperties() : classification.getClassificationProperties();
                }
            }
        }

        return null;
    }


    private String getRegenerable(ElementProperties properties)
    {
        return propertyHelper.getEnumPropertySymbolicName("files-fvt", OpenMetadataProperty.REGENERABLE.name, properties, "getRegenerable");
    }


    private String getString(ElementProperties properties, OpenMetadataProperty property)
    {
        return propertyHelper.getStringProperty("files-fvt", property.name, properties, "getString");
    }


    private Integer getInt(ElementProperties properties, OpenMetadataProperty property)
    {
        return propertyHelper.getNullableIntProperty("files-fvt", property.name, properties, "getInt");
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
     * @param resource the missing file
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
                                             /* not there yet */
                                         }

                                         return ! requests.isEmpty();
                                     });

        return requests.get(0);
    }


    /**
     * Return the unique identifier of the element catalogued for a file.  The platform may see the tree under
     * test at a different path from this test, so the path names are matched from the tree downwards.
     *
     * @param elementGUIDs map of path name to unique identifier
     * @param resource file
     * @return unique identifier
     */
    private String getGUID(Map<String, String> elementGUIDs,
                           File                resource)
    {
        String pathInTree = resource.getAbsolutePath().substring(FilesFvtTestSupport.getDataDirectory().getAbsolutePath().length());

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
