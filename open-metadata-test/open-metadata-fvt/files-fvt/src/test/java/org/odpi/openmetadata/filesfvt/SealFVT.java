/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.filesfvt;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.adapters.connectors.surveyaction.controls.SealRequestParameter;
import org.odpi.openmetadata.adapters.connectors.surveyaction.seal.SealProcessor;
import org.odpi.openmetadata.contentpacks.core.RequestTypeDefinition;
import org.odpi.openmetadata.frameworks.opengovernance.controls.ActionTarget;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ClassificationExplorerClient;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.ConnectorContextBase;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.enums.DeleteMethod;
import org.odpi.openmetadata.frameworks.openmetadata.enums.SealStatus;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.ElementClassification;
import org.odpi.openmetadata.frameworks.openmetadata.metadataelements.OpenMetadataRootElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.properties.SealedProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.AnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.RequestForActionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.ResourceMeasureAnnotationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.frameworks.opensurvey.controls.SurveyFolderAnnotationType;

import java.io.File;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * SealFVT seals a directory through the Folder Survey Service and then damages it in the ways that sealed
 * content can be damaged, checking that each survey afterwards says what happened: in the Sealed
 * classification on the directory's catalog entry, and in a Broken Seal request for action.
 * <br><br>
 * The first test seals the surveyed directory itself.  The second seals a directory beneath the surveyed one,
 * which is how results are sealed inside a campaign that goes on being surveyed as a whole.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class SealFVT
{
    private static final RequestTypeDefinition CREATE_FILE_FOLDER = RequestTypeDefinition.CREATE_FILE_FOLDER;
    private static final RequestTypeDefinition SURVEY_FOLDER      = RequestTypeDefinition.SURVEY_FOLDER;
    private static final RequestTypeDefinition SEAL_FOLDER        = RequestTypeDefinition.SEAL_FOLDER;

    private static final PropertyHelper propertyHelper = new PropertyHelper();
    private static final ObjectMapper   objectMapper   = new ObjectMapper();


    @Test
    @DisplayName("A sealed directory is verified by each survey, and a change to it is an integrity finding")
    public void testSealAndVerifyDirectory() throws Exception
    {
        File folder = FilesFvtTestSupport.folderUnderTest("seal");

        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();

        String folderAssetGUID = null;

        try
        {
            folderAssetGUID = catalogueFolder(openMetadataStore, folder);

            /*
             * A survey of a directory that is not sealed says nothing about seals.
             */
            assertTrue(getSealAnnotations(context, survey(openMetadataStore, SURVEY_FOLDER, folderAssetGUID, new HashMap<>())).isEmpty(),
                       "A directory that is not sealed has seal annotations.");
            assertNull(getSealedProperties(context, folderAssetGUID));

            /*
             * Seal it.  The manifest lists the four files with their hashes, and the classification holds
             * the hash of the manifest.
             */
            List<OpenMetadataRootElement> sealAnnotations = getSealAnnotations(context,
                                                                                survey(openMetadataStore, SEAL_FOLDER, folderAssetGUID, sealParameters(null)));

            SealedProperties sealed = getSealedProperties(context, folderAssetGUID);

            assertNotNull(sealed, "The directory was not given the Sealed classification.");
            assertEquals(SealStatus.INTACT, sealed.getSealStatus());
            assertEquals("FULL", sealed.getVerificationLevel());
            assertEquals("SHA-256", sealed.getFingerprintAlgorithm());
            assertNotNull(sealed.getSealedTime());
            assertNotNull(sealed.getSealedBy());
            assertEquals(sealed.getSealedTime(), sealed.getLastVerifiedTime());

            File manifestFile = new File(sealed.getManifestReference());

            assertTrue(manifestFile.isFile(), "There is no manifest at " + sealed.getManifestReference());
            assertTrue(manifestFile.getParentFile().equals(manifestDirectory().getCanonicalFile()), "The manifest is not in the directory asked for: " + manifestFile);
            assertFalse(manifestFile.toPath().startsWith(folder.getCanonicalFile().toPath()), "The manifest is inside the sealed directory.");

            byte[] manifestBytes = Files.readAllBytes(manifestFile.toPath());

            assertEquals(HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(manifestBytes)), sealed.getManifestFingerprint());

            JsonNode manifest = objectMapper.readTree(manifestBytes);

            assertEquals(folderAssetGUID, manifest.get("sealedElementGUID").asText());
            assertEquals(FilesFvtTestSupport.FILES_IN_FOLDER + FilesFvtTestSupport.FILES_IN_NESTED_FOLDER, manifest.get("memberCount").asInt());

            List<String> memberPaths = new ArrayList<>();

            for (JsonNode member : manifest.get("members"))
            {
                memberPaths.add(member.get("path").asText());

                assertEquals(64, member.get("hash").asText().length());
            }

            assertEquals(List.of("measurements.csv", FilesFvtTestSupport.NESTED_FOLDER_NAME + "/archive.txt", "notes.txt", "settings.json"), memberPaths);

            assertEquals(1, sealAnnotations.size(), "Sealing reports one Seal Verification and nothing else.");
            assertVerification(sealAnnotations.get(0), SealStatus.INTACT, "FULL");

            /*
             * An ordinary survey verifies the seal without being asked, at the QUICK level.
             */
            sealAnnotations = getSealAnnotations(context, survey(openMetadataStore, SURVEY_FOLDER, folderAssetGUID, new HashMap<>()));

            assertEquals(1, sealAnnotations.size());
            assertVerification(sealAnnotations.get(0), SealStatus.INTACT, "QUICK");

            SealedProperties verified = getSealedProperties(context, folderAssetGUID);

            assertEquals(SealStatus.INTACT, verified.getSealStatus());
            assertEquals("QUICK", verified.getVerificationLevel());
            assertEquals(sealed.getSealedTime(), verified.getSealedTime());
            assertTrue(verified.getLastVerifiedTime().after(sealed.getLastVerifiedTime()));

            /*
             * Rewrite a member with content of the same length and put its modification time back.  The
             * quick verification can not see this; the full one can.
             */
            File   member       = new File(folder, "notes.txt");
            long   sealedMTime  = member.lastModified();
            String content      = Files.readString(member.toPath());

            Files.writeString(member.toPath(), content.replace("Notes", "Lies!"));
            assertEquals(content.length(), Files.readString(member.toPath()).length());
            assertTrue(member.setLastModified(sealedMTime));

            sealAnnotations = getSealAnnotations(context, survey(openMetadataStore, SURVEY_FOLDER, folderAssetGUID, new HashMap<>()));

            assertEquals(1, sealAnnotations.size());
            assertVerification(sealAnnotations.get(0), SealStatus.INTACT, "QUICK");

            Map<String, String> fullVerification = new HashMap<>();

            fullVerification.put(SealRequestParameter.SEAL_VERIFICATION.getName(), "FULL");

            sealAnnotations = getSealAnnotations(context, survey(openMetadataStore, SURVEY_FOLDER, folderAssetGUID, fullVerification));

            assertEquals(2, sealAnnotations.size(), "A broken seal is reported as a verification and a request for action.");

            OpenMetadataRootElement brokenSeal = getAnnotation(sealAnnotations, SurveyFolderAnnotationType.BROKEN_SEAL.getName());

            assertVerification(getAnnotation(sealAnnotations, SurveyFolderAnnotationType.SEAL_VERIFICATION.getName()), SealStatus.CHANGED, "FULL");
            assertBrokenSeal(openMetadataStore, brokenSeal, folderAssetGUID, SealStatus.CHANGED, "FULL", "changedMembers", "notes.txt");

            verified = getSealedProperties(context, folderAssetGUID);

            assertEquals(SealStatus.CHANGED, verified.getSealStatus());
            assertEquals("FULL", verified.getVerificationLevel());
            assertEquals(sealed.getManifestReference(), verified.getManifestReference());

            /*
             * Remove a member.  Nothing needs opening to see that.
             */
            Files.delete(new File(folder, FilesFvtTestSupport.NESTED_FOLDER_NAME + "/archive.txt").toPath());

            sealAnnotations = getSealAnnotations(context, survey(openMetadataStore, SURVEY_FOLDER, folderAssetGUID, new HashMap<>()));

            assertEquals(2, sealAnnotations.size());
            assertBrokenSeal(openMetadataStore,
                             getAnnotation(sealAnnotations, SurveyFolderAnnotationType.BROKEN_SEAL.getName()),
                             folderAssetGUID,
                             SealStatus.MISSING_MEMBERS,
                             "QUICK",
                             "missingMembers",
                             FilesFvtTestSupport.NESTED_FOLDER_NAME + "/archive.txt");
            assertEquals(SealStatus.MISSING_MEMBERS, getSealedProperties(context, folderAssetGUID).getSealStatus());

            /*
             * Asking to seal it again does not replace the evidence: the seal is the one made at the start,
             * and it is still broken.
             */
            survey(openMetadataStore, SEAL_FOLDER, folderAssetGUID, sealParameters(null));

            SealedProperties resealed = getSealedProperties(context, folderAssetGUID);

            assertEquals(sealed.getSealedTime(), resealed.getSealedTime());
            assertEquals(sealed.getManifestReference(), resealed.getManifestReference());
            assertEquals(sealed.getManifestFingerprint(), resealed.getManifestFingerprint());
            assertEquals(SealStatus.MISSING_MEMBERS, resealed.getSealStatus());
            assertEquals("FULL", resealed.getVerificationLevel());

            /*
             * With verification turned off, the survey leaves the seal alone.
             */
            Map<String, String> noVerification = new HashMap<>();

            noVerification.put(SealRequestParameter.SEAL_VERIFICATION.getName(), "NONE");

            assertTrue(getSealAnnotations(context, survey(openMetadataStore, SURVEY_FOLDER, folderAssetGUID, noVerification)).isEmpty());
            assertEquals(resealed.getLastVerifiedTime(), getSealedProperties(context, folderAssetGUID).getLastVerifiedTime());
        }
        finally
        {
            purge(openMetadataStore, folderAssetGUID);
        }
    }


    @Test
    @DisplayName("Sealed content beneath a surveyed directory is verified when that directory is surveyed")
    public void testSealedContentBeneathSurveyedDirectory() throws Exception
    {
        File folder       = FilesFvtTestSupport.folderUnderTest("sealbeneath");
        File nestedFolder = new File(folder, FilesFvtTestSupport.NESTED_FOLDER_NAME);

        ConnectorContextBase context           = ConnectorContextFactory.newContext(DeleteMethod.PURGE);
        OpenMetadataStore    openMetadataStore = context.getOpenMetadataStore();

        String folderAssetGUID = null;
        String nestedAssetGUID = null;

        try
        {
            folderAssetGUID = catalogueFolder(openMetadataStore, folder);
            nestedAssetGUID = catalogueFolder(openMetadataStore, nestedFolder);

            /*
             * Seal the nested directory through a survey of the directory above it.
             */
            List<OpenMetadataRootElement> sealAnnotations = getSealAnnotations(context,
                                                                                survey(openMetadataStore, SEAL_FOLDER, folderAssetGUID, sealParameters(nestedAssetGUID)));

            assertEquals(1, sealAnnotations.size());
            assertVerification(sealAnnotations.get(0), SealStatus.INTACT, "FULL");

            SealedProperties sealed = getSealedProperties(context, nestedAssetGUID);

            assertNotNull(sealed, "The nested directory was not sealed.");
            assertEquals(SealStatus.INTACT, sealed.getSealStatus());
            assertNull(getSealedProperties(context, folderAssetGUID), "The surveyed directory was sealed instead of the one named.");

            JsonNode manifest = objectMapper.readTree(new File(sealed.getManifestReference()));

            assertEquals(nestedAssetGUID, manifest.get("sealedElementGUID").asText());
            assertEquals(FilesFvtTestSupport.FILES_IN_NESTED_FOLDER, manifest.get("memberCount").asInt());

            /*
             * A file added above the sealed directory is none of the seal's business.
             */
            Files.writeString(new File(folder, "later.txt").toPath(), "Written after the nested directory was sealed.\n");

            sealAnnotations = getSealAnnotations(context, survey(openMetadataStore, SURVEY_FOLDER, folderAssetGUID, new HashMap<>()));

            assertEquals(1, sealAnnotations.size());
            assertVerification(sealAnnotations.get(0), SealStatus.INTACT, "QUICK");

            /*
             * A file added inside it breaks the seal, and the survey of the directory above reports it against
             * the nested directory.
             */
            Files.writeString(new File(nestedFolder, "extra.txt").toPath(), "Written into a sealed directory.\n");

            sealAnnotations = getSealAnnotations(context, survey(openMetadataStore, SURVEY_FOLDER, folderAssetGUID, new HashMap<>()));

            assertEquals(2, sealAnnotations.size());
            assertBrokenSeal(openMetadataStore,
                             getAnnotation(sealAnnotations, SurveyFolderAnnotationType.BROKEN_SEAL.getName()),
                             nestedAssetGUID,
                             SealStatus.CHANGED,
                             "QUICK",
                             "addedMembers",
                             "extra.txt");
            assertEquals(SealStatus.CHANGED, getSealedProperties(context, nestedAssetGUID).getSealStatus());
        }
        finally
        {
            purge(openMetadataStore, nestedAssetGUID);
            purge(openMetadataStore, folderAssetGUID);
        }
    }


    /**
     * Return where this suite keeps its manifests: beside the tree under test, not inside it.
     *
     * @return directory
     */
    private static File manifestDirectory()
    {
        return new File(FilesFvtTestSupport.getDataDirectory().getParentFile(), "seals");
    }


    /**
     * Return the request parameters for sealing.
     *
     * @param sealElementGUID element beneath the surveyed directory to seal (null for the surveyed directory)
     * @return request parameters
     */
    private static Map<String, String> sealParameters(String sealElementGUID)
    {
        Map<String, String> requestParameters = new HashMap<>();

        requestParameters.put(SealRequestParameter.SEAL_MANIFEST_DIRECTORY.getName(), manifestDirectory().getAbsolutePath());

        if (sealElementGUID != null)
        {
            requestParameters.put(SealRequestParameter.SEAL_ELEMENT_GUID.getName(), sealElementGUID);
        }

        return requestParameters;
    }


    /**
     * Return the Sealed classification of an element.
     *
     * @param context access to open metadata
     * @param elementGUID element to read
     * @return properties, or null if the element is not sealed
     * @throws Exception problem reading the element
     */
    private SealedProperties getSealedProperties(ConnectorContextBase context,
                                                 String               elementGUID) throws Exception
    {
        ClassificationExplorerClient client  = context.getClassificationExplorerClient();
        OpenMetadataRootElement      element = client.getRootElementByGUID(elementGUID, client.getGetOptions());

        assertNotNull(element, "Element " + elementGUID + " can not be read.");

        ElementClassification classification = propertyHelper.getClassification(element.getElementHeader(),
                                                                                OpenMetadataType.SEALED_CLASSIFICATION.typeName);

        if (classification == null)
        {
            return null;
        }

        return assertInstanceOf(SealedProperties.class, classification.getClassificationProperties());
    }


    /**
     * Check a Seal Verification annotation.
     *
     * @param annotation the annotation
     * @param sealStatus the status it should report
     * @param verificationLevel the level it should report
     */
    private void assertVerification(OpenMetadataRootElement annotation,
                                    SealStatus              sealStatus,
                                    String                  verificationLevel)
    {
        ResourceMeasureAnnotationProperties properties = assertInstanceOf(ResourceMeasureAnnotationProperties.class, annotation.getProperties());

        assertEquals(SurveyFolderAnnotationType.SEAL_VERIFICATION.getName(), properties.getAnnotationType());
        assertEquals(sealStatus.name(), properties.getResourceProperties().get("sealStatus"));
        assertEquals(verificationLevel, properties.getResourceProperties().get("verificationLevel"));
    }


    /**
     * Check a Broken Seal request for action: what it says, and that it points at the sealed element.
     *
     * @param openMetadataStore store to read through
     * @param annotation the annotation
     * @param sealedElementGUID the element whose seal is broken
     * @param sealStatus the status it should report
     * @param verificationLevel the level it should report
     * @param memberListName the list in the jsonProperties that should name the member
     * @param memberPath the member that should be named
     * @throws Exception problem reading the annotation
     */
    private void assertBrokenSeal(OpenMetadataStore       openMetadataStore,
                                  OpenMetadataRootElement annotation,
                                  String                  sealedElementGUID,
                                  SealStatus              sealStatus,
                                  String                  verificationLevel,
                                  String                  memberListName,
                                  String                  memberPath) throws Exception
    {
        assertNotNull(annotation, "The survey did not report a Broken Seal.");

        RequestForActionProperties properties = assertInstanceOf(RequestForActionProperties.class, annotation.getProperties());

        assertEquals(sealStatus.name(), properties.getActionProperties().get("sealStatus"));
        assertEquals(verificationLevel, properties.getActionProperties().get("verificationLevel"));
        assertEquals("high", properties.getActionProperties().get("severity"));
        assertEquals("integrity", properties.getActionProperties().get("findingType"));
        assertEquals("Investigate broken seal", properties.getActionRequested());

        JsonNode members = objectMapper.readTree(properties.getJsonProperties()).get(memberListName);

        assertEquals(1, members.size(), memberListName + " in " + properties.getJsonProperties());
        assertEquals(memberPath, members.get(0).asText());

        RelatedMetadataElementList targets = openMetadataStore.getRelatedMetadataElements(annotation.getElementHeader().getGUID(),
                                                                                          1,
                                                                                          OpenMetadataType.REQUEST_FOR_ACTION_TARGET_RELATIONSHIP.typeName,
                                                                                          0,
                                                                                          FilesFvtTestSupport.MAX_PAGE_SIZE);

        assertNotNull(targets, "The Broken Seal has no action target.");
        assertEquals(1, targets.getElementList().size());
        assertEquals(sealedElementGUID, targets.getElementList().get(0).getElement().getElementGUID());
        assertEquals(SealProcessor.SEALED_ELEMENT_ACTION_TARGET,
                     propertyHelper.getStringProperty("SealFVT",
                                                      org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty.ACTION_TARGET_NAME.name,
                                                      targets.getElementList().get(0).getRelationshipProperties(),
                                                      "assertBrokenSeal"));
    }


    /**
     * Return the annotations about seals from a survey's annotations.
     *
     * @param context access to open metadata
     * @param annotations annotations reported by a survey
     * @return the Seal Verification and Broken Seal annotations
     * @throws Exception problem reading an annotation
     */
    private List<OpenMetadataRootElement> getSealAnnotations(ConnectorContextBase      context,
                                                             List<OpenMetadataElement> annotations) throws Exception
    {
        List<OpenMetadataRootElement> sealAnnotations = new ArrayList<>();

        for (OpenMetadataElement annotation : annotations)
        {
            OpenMetadataRootElement element = context.getAnnotationClient().getAnnotationByGUID(annotation.getElementGUID(),
                                                                                                context.getAnnotationClient().getGetOptions());

            if (element.getProperties() instanceof AnnotationProperties annotationProperties)
            {
                if ((SurveyFolderAnnotationType.SEAL_VERIFICATION.getName().equals(annotationProperties.getAnnotationType())) ||
                    (SurveyFolderAnnotationType.BROKEN_SEAL.getName().equals(annotationProperties.getAnnotationType())))
                {
                    sealAnnotations.add(element);
                }
            }
        }

        return sealAnnotations;
    }


    /**
     * Return the one annotation of an annotation type.
     *
     * @param annotations annotations to look through
     * @param annotationType annotation type wanted
     * @return annotation or null
     */
    private OpenMetadataRootElement getAnnotation(List<OpenMetadataRootElement> annotations,
                                                  String                        annotationType)
    {
        OpenMetadataRootElement found = null;

        for (OpenMetadataRootElement annotation : annotations)
        {
            if (annotationType.equals(((AnnotationProperties) annotation.getProperties()).getAnnotationType()))
            {
                assertNull(found, "The survey reported more than one " + annotationType);
                found = annotation;
            }
        }

        return found;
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
     * Run a folder survey request type and return the annotations that its survey report links to.
     *
     * @param openMetadataStore store to read through
     * @param requestType survey-folder or seal-folder
     * @param folderAssetGUID folder to survey
     * @param requestParameters request parameters for the survey
     * @return annotations reported by the survey
     * @throws Exception problem running the survey
     */
    private List<OpenMetadataElement> survey(OpenMetadataStore     openMetadataStore,
                                             RequestTypeDefinition requestType,
                                             String                folderAssetGUID,
                                             Map<String, String>   requestParameters) throws Exception
    {
        String actionName = FilesFvtTestSupport.governanceActionTypeQualifiedName(requestType);

        String surveyActionGUID = new AutomatedCurationClient().initiateGovernanceActionType(actionName,
                                                                                              requestParameters,
                                                                                              List.of(FilesFvtTestSupport.newActionTarget(ActionTarget.ANY_ASSET.getName(), folderAssetGUID)));

        new EngineActionWaiter().waitForCompletion(surveyActionGUID, actionName);

        String surveyReportGUID = FilesFvtTestSupport.getRelatedGUID(openMetadataStore, surveyActionGUID, OpenMetadataType.REPORT_ORIGINATOR_RELATIONSHIP.typeName);

        assertNotNull(surveyReportGUID, "The survey completed but no survey report is linked to its engine action.");

        List<OpenMetadataElement> annotations = new ArrayList<>();
        int                       startFrom   = 0;

        RelatedMetadataElementList page = openMetadataStore.getRelatedMetadataElements(surveyReportGUID,
                                                                                       1,
                                                                                       OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName,
                                                                                       startFrom,
                                                                                       FilesFvtTestSupport.MAX_PAGE_SIZE);

        while ((page != null) && (page.getElementList() != null) && (! page.getElementList().isEmpty()))
        {
            for (RelatedMetadataElement annotation : page.getElementList())
            {
                annotations.add(annotation.getElement());
            }

            if (page.getElementList().size() < FilesFvtTestSupport.MAX_PAGE_SIZE)
            {
                break;
            }

            startFrom = startFrom + FilesFvtTestSupport.MAX_PAGE_SIZE;
            page      = openMetadataStore.getRelatedMetadataElements(surveyReportGUID,
                                                                     1,
                                                                     OpenMetadataType.REPORTED_ANNOTATION_RELATIONSHIP.typeName,
                                                                     startFrom,
                                                                     FilesFvtTestSupport.MAX_PAGE_SIZE);
        }

        return annotations;
    }


    /**
     * Purge an element if it was created.
     *
     * @param openMetadataStore store to delete through
     * @param elementGUID element to purge (may be null)
     */
    private void purge(OpenMetadataStore openMetadataStore,
                       String            elementGUID)
    {
        if (elementGUID != null)
        {
            FilesFvtTestSupport.purgeElement(openMetadataStore, elementGUID);
        }
    }
}
