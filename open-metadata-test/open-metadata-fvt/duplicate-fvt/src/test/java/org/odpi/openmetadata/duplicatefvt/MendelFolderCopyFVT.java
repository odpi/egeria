/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.duplicatefvt;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.enums.ContentMatch;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataRelationship;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.StatusIdentifier;
import org.odpi.openmetadata.frameworks.openmetadata.search.ElementProperties;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.SearchOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MendelFolderCopyFVT checks that Mendel links the folders that are copies of one another, and then leaves
 * those links alone.
 * <br><br>
 * The folders and files are created through the API with the content fingerprints that a survey would have
 * recorded, so this suite needs no file system and no engine host.  The files-fvt suite checks that the Folder
 * Survey Service records fingerprints that Mendel's comparison links.
 * <br><br>
 * A copy is a separate resource, not a second description of the same resource.  So unlike every other
 * duplicate link in this suite, these are never validated, the folders are never classified as KnownDuplicate,
 * and no steward is asked to decide.  The link is evidence - which folder is likely to be the original, and
 * whether the copy is identical, a subset or has diverged - and it follows the evidence as the copy changes.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class MendelFolderCopyFVT
{
    private static final String SOURCE_NAME = "duplicate-fvt";

    private final PropertyHelper propertyHelper = new PropertyHelper();


    /**
     * Follow a copy of a folder from identical, through diverged, to no longer a copy.
     *
     * @throws Exception any failure is a test failure
     */
    @Test
    @DisplayName("Mendel links the copies of a folder with the evidence, and does not validate them")
    public void testFolderCopiesAreLinkedAndLeftForPeople() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        String       root         = "/fvt/folder-copies/" + UUID.randomUUID();
        List<String> createdGUIDs = new ArrayList<>();
        Date         createdFirst = new Date(System.currentTimeMillis() - 7200000L);
        Date         createdLater = new Date(System.currentTimeMillis() - 3600000L);

        try
        {
            /*
             * dp003 is the original.  copy_of_dp003 is a complete copy made an hour later.  partial holds two
             * of its three files.  The results directory beneath each of the first two is catalogued as well.
             */
            String originalGUID        = this.createFolder(openMetadataStore, createdGUIDs, root + "/dp003", "folder-fingerprint-1");
            String originalResultsGUID = this.createFolder(openMetadataStore, createdGUIDs, root + "/dp003/results", "results-fingerprint-1");
            String copyGUID            = this.createFolder(openMetadataStore, createdGUIDs, root + "/backups/copy_of_dp003", "folder-fingerprint-1");
            String copyResultsGUID     = this.createFolder(openMetadataStore, createdGUIDs, root + "/backups/copy_of_dp003/results", "results-fingerprint-1");
            String partialGUID         = this.createFolder(openMetadataStore, createdGUIDs, root + "/partial", "folder-fingerprint-2");
            String unrelatedGUID       = this.createFolder(openMetadataStore, createdGUIDs, root + "/dp004", "folder-fingerprint-3");

            this.createFile(openMetadataStore, createdGUIDs, root + "/dp003/input.deck", "deck-1", createdFirst);
            this.createFile(openMetadataStore, createdGUIDs, root + "/dp003/results/kpis.json", "kpis-1", createdFirst);
            this.createFile(openMetadataStore, createdGUIDs, root + "/dp003/results/solver.log", "log-1", createdFirst);

            this.createFile(openMetadataStore, createdGUIDs, root + "/backups/copy_of_dp003/input.deck", "deck-1", createdLater);
            String copyKPIsGUID = this.createFile(openMetadataStore, createdGUIDs, root + "/backups/copy_of_dp003/results/kpis.json", "kpis-1", createdLater);
            this.createFile(openMetadataStore, createdGUIDs, root + "/backups/copy_of_dp003/results/solver.log", "log-1", createdLater);

            this.createFile(openMetadataStore, createdGUIDs, root + "/partial/input.deck", "deck-1", createdLater);
            this.createFile(openMetadataStore, createdGUIDs, root + "/partial/results/kpis.json", "kpis-1", createdLater);

            this.createFile(openMetadataStore, createdGUIDs, root + "/dp004/input.deck", "deck-4", createdFirst);
            this.createFile(openMetadataStore, createdGUIDs, root + "/dp004/results/kpis.json", "kpis-4", createdFirst);

            int toDosBefore = this.countToDos(openMetadataStore);

            OMAGPlatformExtension.refreshMendel();

            /*
             * THE COMPLETE COPY
             */
            OpenMetadataRelationship copyLink = DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore, originalGUID, copyGUID);

            assertNotNull(copyLink, "Mendel did not link the folder to its identical copy");
            assertEquals(ContentMatch.IDENTICAL.name(), this.getContentMatch(copyLink));
            assertEquals(originalGUID, this.getString(copyLink, OpenMetadataProperty.LIKELY_SOURCE_GUID), "The folder whose files were created first is the likely source");
            assertEquals(originalGUID, copyLink.getElementAtEnd1().getGUID(), "The likely source is at end 1");
            assertEquals(3, this.getInt(copyLink, OpenMetadataProperty.MEMBERS_MATCHED));
            assertEquals(0, this.getInt(copyLink, OpenMetadataProperty.MEMBERS_DIFFERING));
            assertEquals(StatusIdentifier.DISCOVERED.getOrdinal(), DuplicateFvtTestSupport.getStatusIdentifier(copyLink), "A copy is not validated as a duplicate");
            assertEquals(OMAGPlatformExtension.MENDEL_CONNECTOR_NAME, this.getString(copyLink, OpenMetadataProperty.SOURCE));
            assertNotNull(this.getString(copyLink, OpenMetadataProperty.NOTES), "The link does not explain itself");

            /*
             * THE PARTIAL COPY - compared with the original, which stands for its identical copy
             */
            OpenMetadataRelationship partialLink = DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore, originalGUID, partialGUID);

            assertNotNull(partialLink, "Mendel did not link the folder to its partial copy");
            assertEquals(ContentMatch.SUBSET.name(), this.getContentMatch(partialLink));
            assertEquals(2, this.getInt(partialLink, OpenMetadataProperty.MEMBERS_MATCHED));
            assertEquals(originalGUID, this.getString(partialLink, OpenMetadataProperty.LIKELY_SOURCE_GUID));
            assertEquals(1, this.getInt(partialLink, OpenMetadataProperty.MEMBERS_ONLY_AT_END1), "The original, at end 1, has one file that the partial copy does not");
            assertEquals(0, this.getInt(partialLink, OpenMetadataProperty.MEMBERS_ONLY_AT_END2));

            /*
             * WHAT IS NOT LINKED
             * The results directories are explained by the link between their parents.  The partial copy is
             * linked to the original, not to each of its copies.  dp004 has the same layout and none of the
             * content.
             */
            assertNull(DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore, originalResultsGUID, copyResultsGUID),
                       "The directories beneath two linked folders must not be linked as well");
            assertNull(DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore, copyGUID, partialGUID),
                       "The partial copy should be linked to the original only");
            assertNull(DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore, originalGUID, unrelatedGUID));

            /*
             * NOTHING ELSE HAPPENS
             * No to do, no KnownDuplicate classification, and the folders are still retrieved as themselves.
             */
            assertEquals(toDosBefore, this.countToDos(openMetadataStore), "Mendel raised a to do for a copy of a folder");

            for (String folderGUID : List.of(originalGUID, copyGUID, partialGUID))
            {
                OpenMetadataElement folder = openMetadataStore.getMetadataElementByGUID(folderGUID);

                assertNotNull(folder);
                assertEquals(folderGUID, folder.getElementGUID(), "A folder and its copy must not be combined");
                assertFalse(DuplicateFvtTestSupport.hasClassification(folder, OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName),
                            "Mendel classified a copy of a folder as a KnownDuplicate");
            }

            /*
             * A SECOND REFRESH CHANGES NOTHING
             */
            long copyLinkVersion = copyLink.getVersions().getVersion();

            OMAGPlatformExtension.refreshMendel();

            copyLink = DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore, originalGUID, copyGUID);

            assertEquals(copyLinkVersion, copyLink.getVersions().getVersion(), "A link whose evidence has not changed must not be updated");
            assertEquals(StatusIdentifier.DISCOVERED.getOrdinal(), DuplicateFvtTestSupport.getStatusIdentifier(copyLink));
            assertEquals(toDosBefore, this.countToDos(openMetadataStore));

            /*
             * THE COPY DIVERGES
             * Someone edits a file in the copy; the next survey records new fingerprints.
             */
            this.setFingerprint(openMetadataStore, copyKPIsGUID, "kpis-edited");
            this.setFingerprint(openMetadataStore, copyResultsGUID, "results-fingerprint-edited");
            this.setFingerprint(openMetadataStore, copyGUID, "folder-fingerprint-edited");

            OMAGPlatformExtension.refreshMendel();

            copyLink = DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore, originalGUID, copyGUID);

            assertNotNull(copyLink);
            assertEquals(ContentMatch.DIVERGED.name(), this.getContentMatch(copyLink), "The link did not follow the evidence");
            assertEquals(2, this.getInt(copyLink, OpenMetadataProperty.MEMBERS_MATCHED));
            assertEquals(1, this.getInt(copyLink, OpenMetadataProperty.MEMBERS_DIFFERING));
            assertEquals(StatusIdentifier.DISCOVERED.getOrdinal(), DuplicateFvtTestSupport.getStatusIdentifier(copyLink));

            /*
             * THE COPY IS REPLACED BY SOMETHING ELSE
             */
            for (String createdGUID : createdGUIDs)
            {
                OpenMetadataElement element = openMetadataStore.getMetadataElementByGUID(createdGUID);
                String              pathName = propertyHelper.getStringProperty(SOURCE_NAME, OpenMetadataProperty.PATH_NAME.name, element.getElementProperties(), "test");

                if (pathName.startsWith(root + "/backups/copy_of_dp003"))
                {
                    this.setFingerprint(openMetadataStore, createdGUID, "replaced-" + createdGUID);
                }
            }

            OMAGPlatformExtension.refreshMendel();

            copyLink = DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore, originalGUID, copyGUID);

            assertNotNull(copyLink, "A withdrawn link is kept, with its status, as a record");
            assertEquals(StatusIdentifier.DEPRECATED.getOrdinal(), DuplicateFvtTestSupport.getStatusIdentifier(copyLink),
                         "The folders are no longer copies, so the link should have been withdrawn");

            partialLink = DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore, originalGUID, partialGUID);

            assertEquals(StatusIdentifier.DISCOVERED.getOrdinal(), DuplicateFvtTestSupport.getStatusIdentifier(partialLink), "The partial copy has not changed");
        }
        finally
        {
            for (String createdGUID : createdGUIDs)
            {
                DuplicateFvtTestSupport.purgeElement(openMetadataStore, createdGUID);
            }
        }
    }


    private String createFolder(OpenMetadataStore openMetadataStore,
                                List<String>      createdGUIDs,
                                String            pathName,
                                String            fingerprint) throws Exception
    {
        return this.createElement(openMetadataStore, createdGUIDs, OpenMetadataType.FILE_FOLDER.typeName, pathName, fingerprint, null);
    }


    private String createFile(OpenMetadataStore openMetadataStore,
                              List<String>      createdGUIDs,
                              String            pathName,
                              String            fingerprint,
                              Date              createTime) throws Exception
    {
        return this.createElement(openMetadataStore, createdGUIDs, OpenMetadataType.DATA_FILE.typeName, pathName, fingerprint, createTime);
    }


    private String createElement(OpenMetadataStore openMetadataStore,
                                 List<String>      createdGUIDs,
                                 String            typeName,
                                 String            pathName,
                                 String            fingerprint,
                                 Date              createTime) throws Exception
    {
        ElementProperties properties = propertyHelper.addStringProperty(null, OpenMetadataProperty.QUALIFIED_NAME.name, typeName + "::duplicate-fvt::" + pathName);

        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.PATH_NAME.name, pathName);
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.FINGERPRINT.name, fingerprint);
        properties = propertyHelper.addStringProperty(properties, OpenMetadataProperty.FINGERPRINT_ALGORITHM.name, "SHA-256");

        if (createTime != null)
        {
            properties = propertyHelper.addDateProperty(properties, OpenMetadataProperty.STORE_CREATE_TIME.name, createTime);
        }

        String elementGUID = openMetadataStore.createMetadataElementInStore(typeName, null, null, properties);

        assertNotNull(elementGUID);

        createdGUIDs.add(elementGUID);

        return elementGUID;
    }


    private void setFingerprint(OpenMetadataStore openMetadataStore,
                                String            elementGUID,
                                String            fingerprint) throws Exception
    {
        openMetadataStore.updateMetadataElementInStore(elementGUID,
                                                       false,
                                                       propertyHelper.addStringProperty(null, OpenMetadataProperty.FINGERPRINT.name, fingerprint));
    }


    private String getContentMatch(OpenMetadataRelationship duplicateLink)
    {
        return propertyHelper.getEnumPropertySymbolicName(SOURCE_NAME, OpenMetadataProperty.CONTENT_MATCH.name, duplicateLink.getRelationshipProperties(), "getContentMatch");
    }


    private String getString(OpenMetadataRelationship duplicateLink, OpenMetadataProperty property)
    {
        return propertyHelper.getStringProperty(SOURCE_NAME, property.name, duplicateLink.getRelationshipProperties(), "getString");
    }


    private int getInt(OpenMetadataRelationship duplicateLink, OpenMetadataProperty property)
    {
        return propertyHelper.getIntProperty(SOURCE_NAME, property.name, duplicateLink.getRelationshipProperties(), "getInt");
    }


    private int countToDos(OpenMetadataStore openMetadataStore) throws Exception
    {
        SearchOptions searchOptions = DuplicateFvtTestSupport.searchForDuplicateProcessing();

        searchOptions.setMetadataElementTypeName(OpenMetadataType.TO_DO.typeName);

        List<OpenMetadataElement> toDos = openMetadataStore.findMetadataElementsWithString(OMAGPlatformExtension.MENDEL_CONNECTOR_NAME, searchOptions);

        return (toDos == null) ? 0 : toDos.size();
    }
}
