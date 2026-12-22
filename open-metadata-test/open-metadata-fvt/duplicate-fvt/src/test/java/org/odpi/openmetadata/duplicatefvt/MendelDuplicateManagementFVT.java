/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.duplicatefvt;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.odpi.openmetadata.frameworks.openmetadata.connectorcontext.OpenMetadataStore;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.OpenMetadataRelationship;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElement;
import org.odpi.openmetadata.frameworks.openmetadata.properties.RelatedMetadataElementList;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.StatusIdentifier;
import org.odpi.openmetadata.frameworks.openmetadata.search.PropertyHelper;
import org.odpi.openmetadata.frameworks.openmetadata.search.SearchOptions;
import org.odpi.openmetadata.frameworks.openmetadata.search.QueryOptions;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MendelDuplicateManagementFVT drives the Mendel Automated Duplicate Manager and checks each of the four
 * things it does with the duplicate links it finds.
 * <br>
 * Mendel's refresh is triggered explicitly rather than waited for: its configured interval is 24 hours, and
 * a suite that waited for it would never finish.  The refresh is synchronous, so by the time the call
 * returns the connector has completed all four of its passes over the fixture.
 * <br>
 * One refresh is enough for most of the assertions here, so it is done once for the class.  The two tests
 * that check what happens when a decision stops holding change the fixture first and then refresh again;
 * each of them changes only its own set, so they do not disturb what the other tests read, whatever order
 * the tests run in.
 */
@ExtendWith(OMAGPlatformExtension.class)
public class MendelDuplicateManagementFVT
{
    /**
     * Run Mendel once before the assertions.  Everything this class checks is a consequence of that one
     * refresh.
     *
     * @throws Exception a failure to refresh is fatal to every test in this class
     */
    @BeforeAll
    public static void refreshMendel() throws Exception
    {
        OMAGPlatformExtension.refreshMendel();
    }


    /**
     * Two elements of the same type with the same qualified name are a close match, so Mendel confirms them
     * on its own authority: it moves the link to VALIDATED and classifies both elements as KnownDuplicate.
     * That combination is what makes the repository handler start combining them.
     *
     * @throws Exception any failure is a test failure
     */
    @Test
    @DisplayName("Mendel validates a close match and classifies both elements")
    public void testCloseMatchIsValidated() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        OpenMetadataRelationship duplicateLink = DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore,
                                                                                           DuplicateFvtTestSupport.CLOSE_MATCH_GUID_ONE,
                                                                                           DuplicateFvtTestSupport.CLOSE_MATCH_GUID_TWO);

        assertNotNull(duplicateLink, "The close match pair's duplicate link has disappeared");

        assertEquals(StatusIdentifier.VALIDATED.getOrdinal(),
                      DuplicateFvtTestSupport.getStatusIdentifier(duplicateLink),
                      "Mendel should have validated the close match pair - the two elements are the same type with the same"
                              + " qualified name");

        for (String elementGUID : List.of(DuplicateFvtTestSupport.CLOSE_MATCH_GUID_ONE,
                                           DuplicateFvtTestSupport.CLOSE_MATCH_GUID_TWO))
        {
            OpenMetadataElement element = openMetadataStore.getMetadataElementByGUID(elementGUID,
                                                                                      DuplicateFvtTestSupport.getForDuplicateProcessing());

            assertNotNull(element, "Close match element " + elementGUID + " could not be retrieved");
            assertTrue(DuplicateFvtTestSupport.hasClassification(element, OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName),
                        "Mendel validated the close match pair's link but did not classify " + elementGUID + " as a KnownDuplicate."
                                + "  Both are needed before the elements are combined on retrieval.");
        }
    }


    /**
     * Two elements that do not share a qualified name are not a close match, whatever linked them.  Mendel
     * leaves the link alone and asks a steward instead - and creates the role to ask, if it is not there.
     *
     * @throws Exception any failure is a test failure
     */
    @Test
    @DisplayName("Mendel refers a distant match to a steward")
    public void testDistantMatchIsReferredToASteward() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        OpenMetadataRelationship duplicateLink = DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore,
                                                                                           DuplicateFvtTestSupport.DISTANT_MATCH_GUID_ONE,
                                                                                           DuplicateFvtTestSupport.DISTANT_MATCH_GUID_TWO);

        assertNotNull(duplicateLink, "The distant match pair's duplicate link has disappeared");

        assertEquals(StatusIdentifier.DISCOVERED.getOrdinal(),
                      DuplicateFvtTestSupport.getStatusIdentifier(duplicateLink),
                      "Mendel should have left the distant match pair's link as DISCOVERED - the two elements do not share a"
                              + " qualified name, so combining them is a steward's decision");

        for (String elementGUID : List.of(DuplicateFvtTestSupport.DISTANT_MATCH_GUID_ONE,
                                           DuplicateFvtTestSupport.DISTANT_MATCH_GUID_TWO))
        {
            OpenMetadataElement element = openMetadataStore.getMetadataElementByGUID(elementGUID,
                                                                                      DuplicateFvtTestSupport.getForDuplicateProcessing());

            assertNotNull(element, "Distant match element " + elementGUID + " could not be retrieved");
            assertFalse(DuplicateFvtTestSupport.hasClassification(element, OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName),
                         "Mendel classified " + elementGUID + " as a KnownDuplicate even though it referred the decision to a steward");
        }

        /*
         * The decision is passed on as a to do, and the to dos are assigned to a role that Mendel creates
         * the first time it needs one.
         */
        assertNotNull(findElementByQualifiedName(openMetadataStore,
                                                  OpenMetadataType.PERSON_ROLE.typeName,
                                                  OpenMetadataType.PERSON_ROLE.typeName + "::DuplicateMetadataSteward"),
                       "Mendel did not create the DuplicateMetadataSteward person role to assign its to dos to");

        assertTrue(countToDos(openMetadataStore) > 0,
                    "Mendel did not raise a to do for the duplicates it could not decide about");
    }


    /**
     * Two files with the same path name describe the same file, whatever their qualified names say and even
     * if one of them is a more specific type of file than the other.  Mendel confirms them on its own
     * authority, and records that the path name was the reason.
     *
     * @throws Exception any failure is a test failure
     */
    @Test
    @DisplayName("Mendel validates files that have the same path name")
    public void testPathNameMatchIsValidated() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        OpenMetadataRelationship duplicateLink = DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore,
                                                                                           DuplicateFvtTestSupport.PATH_MATCH_GUID_ONE,
                                                                                           DuplicateFvtTestSupport.PATH_MATCH_GUID_TWO);

        assertNotNull(duplicateLink, "The path name match pair's duplicate link has disappeared");

        assertEquals(StatusIdentifier.VALIDATED.getOrdinal(),
                      DuplicateFvtTestSupport.getStatusIdentifier(duplicateLink),
                      "Mendel should have validated the path name match pair - the two elements are both files and have the"
                              + " same path name");

        String notes = duplicateLink.getRelationshipProperties().getPropertiesAsStrings().get(OpenMetadataProperty.NOTES.name);

        assertTrue((notes != null) && (notes.contains("pathName")),
                    "Mendel validated the path name match pair but did not record the path name as its grounds: " + notes);

        for (String elementGUID : List.of(DuplicateFvtTestSupport.PATH_MATCH_GUID_ONE,
                                           DuplicateFvtTestSupport.PATH_MATCH_GUID_TWO))
        {
            OpenMetadataElement element = openMetadataStore.getMetadataElementByGUID(elementGUID,
                                                                                      DuplicateFvtTestSupport.getForDuplicateProcessing());

            assertNotNull(element, "Path name match element " + elementGUID + " could not be retrieved");
            assertTrue(DuplicateFvtTestSupport.hasClassification(element, OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName),
                        "Mendel validated the path name match pair's link but did not classify " + elementGUID + " as a KnownDuplicate.");
        }
    }


    /**
     * A folder and the Unity Catalog volume located there describe the same folder.  Mendel confirms them, and
     * from then on a caller sees one element, whether it asks by path name or specifically for a data folder.
     *
     * @throws Exception any failure is a test failure
     */
    @Test
    @DisplayName("Mendel validates a folder and a volume with the same path name, and they are combined")
    public void testFolderAndVolumeAreCombined() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        OpenMetadataRelationship duplicateLink = DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore,
                                                                                           DuplicateFvtTestSupport.VOLUME_MATCH_GUID_ONE,
                                                                                           DuplicateFvtTestSupport.VOLUME_MATCH_GUID_TWO);

        assertNotNull(duplicateLink, "The folder and volume pair's duplicate link has disappeared");

        assertEquals(StatusIdentifier.VALIDATED.getOrdinal(),
                      DuplicateFvtTestSupport.getStatusIdentifier(duplicateLink),
                      "Mendel should have validated the folder and volume pair - a data folder is a type of folder and they have"
                              + " the same path name");

        /*
         * This call fails if it finds more than one element.
         */
        OpenMetadataElement combinedElement = openMetadataStore.getMetadataElementByUniqueName(DuplicateFvtTestSupport.VOLUME_MATCH_PATH_NAME,
                                                                                                OpenMetadataProperty.PATH_NAME.name);

        assertNotNull(combinedElement, "Nothing was returned for the path name that the folder and the volume share");

        /*
         * The classification is on the folder, so it is only seen here if the volume is combined with its peer
         * even though the peer is not a data folder.
         */
        QueryOptions queryOptions = new QueryOptions();

        queryOptions.setMetadataElementTypeName(OpenMetadataType.DATA_FOLDER.typeName);
        queryOptions.setPageSize(DuplicateFvtTestSupport.MAX_PAGE_SIZE);

        List<OpenMetadataElement> volumes = ConnectorContextFactory.newOpenMetadataClient().getMetadataElementsByPropertyValue(OMAGPlatformExtension.USER_ID,
                                                                                                                               List.of(OpenMetadataProperty.PATH_NAME.name),
                                                                                                                               DuplicateFvtTestSupport.VOLUME_MATCH_PATH_NAME,
                                                                                                                               queryOptions);

        assertNotNull(volumes, "The volume was not returned by a request for data folders");
        assertEquals(1, volumes.size(), "A request for data folders should return just the volume");
        assertEquals(DuplicateFvtTestSupport.VOLUME_MATCH_GUID_TWO, volumes.get(0).getElementGUID());
        assertEquals(OpenMetadataType.DATA_FOLDER.typeName, volumes.get(0).getType().getTypeName());
        assertTrue(DuplicateFvtTestSupport.hasClassification(volumes.get(0), OpenMetadataType.CONFIDENTIALITY_CLASSIFICATION.typeName),
                    "The volume was returned without the Confidentiality classification from the folder that it is combined with");
    }


    /**
     * When a cluster contains both folders and a volume, the consolidated element is a data folder.  A plain
     * folder would not be returned to a caller that is looking for the volume.
     *
     * @throws Exception any failure is a test failure
     */
    @Test
    @DisplayName("Mendel consolidates folders and a volume into a data folder")
    public void testFolderAndVolumeClusterKeepsMostSpecificType() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        for (String memberGUID : List.of(DuplicateFvtTestSupport.VOLUME_CLUSTER_GUID_ONE,
                                          DuplicateFvtTestSupport.VOLUME_CLUSTER_GUID_TWO,
                                          DuplicateFvtTestSupport.VOLUME_CLUSTER_GUID_THREE))
        {
            RelatedMetadataElementList consolidatedLinks =
                    openMetadataStore.getRelatedMetadataElements(memberGUID,
                                                                  1,
                                                                  OpenMetadataType.CONSOLIDATED_DUPLICATE_LINK.typeName,
                                                                  DuplicateFvtTestSupport.forDuplicateProcessing());

            assertTrue((consolidatedLinks != null) && (consolidatedLinks.getElementList() != null) && (consolidatedLinks.getElementList().size() == 1),
                        "Cluster member " + memberGUID + " should be linked to exactly one consolidated element");

            OpenMetadataElement consolidatedElement = consolidatedLinks.getElementList().get(0).getElement();

            assertEquals(OpenMetadataType.DATA_FOLDER.typeName,
                          consolidatedElement.getType().getTypeName(),
                          "The consolidated element has lost the type of the volume");

            /*
             * An ordinary request for any of the members returns the consolidated element.
             */
            assertEquals(consolidatedElement.getElementGUID(),
                          openMetadataStore.getMetadataElementByGUID(memberGUID).getElementGUID(),
                          "Cluster member " + memberGUID + " is not represented by the consolidated element");
        }
    }


    /**
     * A folder and a file with the same path name are not two descriptions of one thing - one of them is
     * wrong.  Mendel leaves the link alone for a steward.
     *
     * @throws Exception any failure is a test failure
     */
    @Test
    @DisplayName("Mendel refers a folder and a file with the same path name to a steward")
    public void testPathNameClashIsReferredToASteward() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        OpenMetadataRelationship duplicateLink = DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore,
                                                                                           DuplicateFvtTestSupport.PATH_CLASH_GUID_ONE,
                                                                                           DuplicateFvtTestSupport.PATH_CLASH_GUID_TWO);

        assertNotNull(duplicateLink, "The path name clash pair's duplicate link has disappeared");

        assertEquals(StatusIdentifier.DISCOVERED.getOrdinal(),
                      DuplicateFvtTestSupport.getStatusIdentifier(duplicateLink),
                      "Mendel should have left the path name clash pair's link as DISCOVERED - a folder and a file are not"
                              + " the same thing, even with the same path name");

        for (String elementGUID : List.of(DuplicateFvtTestSupport.PATH_CLASH_GUID_ONE,
                                           DuplicateFvtTestSupport.PATH_CLASH_GUID_TWO))
        {
            OpenMetadataElement element = openMetadataStore.getMetadataElementByGUID(elementGUID,
                                                                                      DuplicateFvtTestSupport.getForDuplicateProcessing());

            assertNotNull(element, "Path name clash element " + elementGUID + " could not be retrieved");
            assertFalse(DuplicateFvtTestSupport.hasClassification(element, OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName),
                         "Mendel classified " + elementGUID + " as a KnownDuplicate even though it referred the decision to a steward");
        }
    }


    /**
     * When a steward retires the last live duplicate link on an element, the element should stop being
     * treated as a duplicate.  Mendel takes the KnownDuplicate classification off.
     *
     * @throws Exception any failure is a test failure
     */
    @Test
    @DisplayName("Mendel retires the classifications of separated duplicates")
    public void testRetiredDuplicatesAreDeclassified() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        for (String elementGUID : List.of(DuplicateFvtTestSupport.RETIRED_GUID_ONE,
                                           DuplicateFvtTestSupport.RETIRED_GUID_TWO))
        {
            OpenMetadataElement element = openMetadataStore.getMetadataElementByGUID(elementGUID,
                                                                                      DuplicateFvtTestSupport.getForDuplicateProcessing());

            assertNotNull(element, "Retired duplicate " + elementGUID + " could not be retrieved");
            assertFalse(DuplicateFvtTestSupport.hasClassification(element, OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName),
                         "Mendel should have removed the KnownDuplicate classification from " + elementGUID + " - its only duplicate"
                                 + " link has been DEPRECATED by a steward, so there is nothing left for it to be combined with");
        }
    }


    /**
     * A cluster of validated duplicates that reaches the configured size is consolidated into a single
     * element, which is linked back to each of its members and carries a validated ConsolidatedDuplicate
     * classification - the combination the repository handler looks for when it returns the consolidated
     * element in place of the members.
     *
     * @throws Exception any failure is a test failure
     */
    @Test
    @DisplayName("Mendel consolidates a validated cluster")
    public void testValidatedClusterIsConsolidated() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        String consolidatedElementGUID = null;

        for (String memberGUID : List.of(DuplicateFvtTestSupport.CLUSTER_GUID_ONE,
                                          DuplicateFvtTestSupport.CLUSTER_GUID_TWO,
                                          DuplicateFvtTestSupport.CLUSTER_GUID_THREE))
        {
            /*
             * Read as stored, not combined: a consolidated member is returned as the consolidated element
             * with every member's relationships merged onto it, so a combined view would report each member
             * as having one link per member.
             */
            RelatedMetadataElementList consolidatedLinks =
                    openMetadataStore.getRelatedMetadataElements(memberGUID,
                                                                  1,
                                                                  OpenMetadataType.CONSOLIDATED_DUPLICATE_LINK.typeName,
                                                                  DuplicateFvtTestSupport.forDuplicateProcessing());

            assertNotNull(consolidatedLinks, "Cluster member " + memberGUID + " is not linked to a consolidated element");
            assertNotNull(consolidatedLinks.getElementList(), "Cluster member " + memberGUID + " is not linked to a consolidated element");
            assertEquals(1,
                          consolidatedLinks.getElementList().size(),
                          "Cluster member " + memberGUID + " should be linked to exactly one consolidated element");

            RelatedMetadataElement consolidatedLink = consolidatedLinks.getElementList().get(0);

            if (consolidatedElementGUID == null)
            {
                consolidatedElementGUID = consolidatedLink.getElement().getElementGUID();
            }
            else
            {
                assertEquals(consolidatedElementGUID,
                              consolidatedLink.getElement().getElementGUID(),
                              "The members of the cluster were consolidated into more than one element");
            }
        }

        assertNotNull(consolidatedElementGUID, "The validated cluster was not consolidated");

        OpenMetadataElement consolidatedElement = openMetadataStore.getMetadataElementByGUID(consolidatedElementGUID,
                                                                                              DuplicateFvtTestSupport.getForDuplicateProcessing());

        assertNotNull(consolidatedElement, "The consolidated element " + consolidatedElementGUID + " could not be retrieved");

        assertTrue(DuplicateFvtTestSupport.hasClassification(consolidatedElement,
                                                              OpenMetadataType.CONSOLIDATED_DUPLICATE_CLASSIFICATION.typeName),
                    "The consolidated element is missing its ConsolidatedDuplicate classification, so the retrieval processing will"
                            + " ignore it and go on returning the members separately");

        /*
         * Only one of the members carried the Confidentiality classification.  Once the cluster is consolidated
         * that member is no longer returned, so a consolidated element without the classification means the
         * steward's decision has been silently dropped.
         */
        assertTrue(DuplicateFvtTestSupport.hasClassification(consolidatedElement,
                                                              OpenMetadataType.CONFIDENTIALITY_CLASSIFICATION.typeName),
                    "The consolidated element did not pick up the Confidentiality classification that cluster member "
                            + DuplicateFvtTestSupport.CLUSTER_GUID_THREE + " carries");

        /*
         * The duplicate management classifications belong to the members, not to the element that replaces
         * them - a consolidated element that claims to be a KnownDuplicate has nothing to be a duplicate of.
         */
        assertFalse(DuplicateFvtTestSupport.hasClassification(consolidatedElement,
                                                               OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName),
                     "The consolidated element picked up the KnownDuplicate classification from its members");
    }


    /**
     * A cluster with fewer members than the configured cluster size is left alone.  This is the other half
     * of the consolidation rule, and the reason the retrieval tests have a stable fixture to work from.
     *
     * @throws Exception any failure is a test failure
     */
    @Test
    @DisplayName("Mendel leaves a cluster below the configured size alone")
    public void testSmallClusterIsNotConsolidated() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        for (String memberGUID : List.of(DuplicateFvtTestSupport.SMALL_CLUSTER_GUID_ONE,
                                          DuplicateFvtTestSupport.SMALL_CLUSTER_GUID_TWO))
        {
            RelatedMetadataElementList consolidatedLinks =
                    openMetadataStore.getRelatedMetadataElements(memberGUID,
                                                                  1,
                                                                  OpenMetadataType.CONSOLIDATED_DUPLICATE_LINK.typeName,
                                                                  DuplicateFvtTestSupport.forDuplicateProcessing());

            boolean consolidated = (consolidatedLinks != null)
                                           && (consolidatedLinks.getElementList() != null)
                                           && (! consolidatedLinks.getElementList().isEmpty());

            assertFalse(consolidated,
                         "The small cluster has only two members, which is fewer than the configured cluster size, so Mendel should"
                                 + " not have consolidated it - but " + memberGUID + " is linked to a consolidated element");
        }
    }


    /**
     * Mendel validated this pair itself, on the grounds that the two elements were the same type with the same
     * qualified name.  Correcting one of the names takes those grounds away - which is what a pair that only
     * ever shared a name by mistake looks like once the mistake is fixed.  Nothing else in the ecosystem
     * revisits a validated link, so without this the two elements would stay combined for ever on the strength
     * of a match that no longer exists.
     * <br>
     * The link is retired rather than deleted, so the decision stays visible and a steward can put it back.
     *
     * @throws Exception any failure is a test failure
     */
    @Test
    @DisplayName("Mendel withdraws its own validation once the grounds have gone")
    public void testOwnValidationIsWithdrawn() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        /*
         * The first refresh - the one in @BeforeAll - validated the pair, because at that point the two
         * elements did share a qualified name.  If that has not happened the rest of this test proves nothing.
         */
        OpenMetadataRelationship duplicateLink = DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore,
                                                                                           DuplicateFvtTestSupport.WITHDRAWN_GUID_ONE,
                                                                                           DuplicateFvtTestSupport.WITHDRAWN_GUID_TWO);

        assertNotNull(duplicateLink, "The withdrawn pair's duplicate link has disappeared");
        assertEquals(StatusIdentifier.VALIDATED.getOrdinal(),
                      DuplicateFvtTestSupport.getStatusIdentifier(duplicateLink),
                      "Mendel should have validated the withdrawn pair before this test changes it - without that there is no"
                              + " decision of its own for it to reconsider");

        /*
         * Correct the name on one of them.  This is the steward action that removes the grounds.
         */
        PropertyHelper propertyHelper = new PropertyHelper();

        openMetadataStore.updateMetadataElementInStore(DuplicateFvtTestSupport.WITHDRAWN_GUID_TWO,
                                                        DuplicateFvtTestSupport.archiveOwnedUpdateOptions(),
                                                        propertyHelper.addStringProperty(null,
                                                                                          OpenMetadataProperty.QUALIFIED_NAME.name,
                                                                                          DuplicateFvtTestSupport.WITHDRAWN_CORRECTED_NAME));

        OMAGPlatformExtension.refreshMendel();

        duplicateLink = DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore,
                                                                  DuplicateFvtTestSupport.WITHDRAWN_GUID_ONE,
                                                                  DuplicateFvtTestSupport.WITHDRAWN_GUID_TWO);

        assertNotNull(duplicateLink, "Mendel deleted the duplicate link instead of retiring it - a withdrawn decision has to stay"
                                             + " visible so that a steward can see it and put it back");

        assertEquals(StatusIdentifier.DEPRECATED.getOrdinal(),
                      DuplicateFvtTestSupport.getStatusIdentifier(duplicateLink),
                      "Mendel validated this link itself and the elements no longer share a qualified name, so it should have"
                              + " retired it");

        /*
         * With the link retired and nothing else linking them, neither element is a duplicate of anything, so
         * the classification that makes the retrieval processing combine them has to come off as well.
         */
        for (String elementGUID : List.of(DuplicateFvtTestSupport.WITHDRAWN_GUID_ONE,
                                           DuplicateFvtTestSupport.WITHDRAWN_GUID_TWO))
        {
            OpenMetadataElement element = openMetadataStore.getMetadataElementByGUID(elementGUID,
                                                                                      DuplicateFvtTestSupport.getForDuplicateProcessing());

            assertNotNull(element, "Withdrawn pair element " + elementGUID + " could not be retrieved");
            assertFalse(DuplicateFvtTestSupport.hasClassification(element, OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName),
                         "Mendel retired the only link " + elementGUID + " had, so it should have removed the KnownDuplicate"
                                 + " classification - while it is there the element is still combined on retrieval");
        }
    }


    /**
     * A member of a consolidated cluster whose last live peer link is retired keeps its KnownDuplicate
     * classification.
     * <br>
     * The classification is what the retrieval processing gates all of its deduplication on, including the
     * redirect that returns the consolidated element in place of a member.  Taking it off this one member
     * would leave it returning itself while the rest of the cluster still returned the consolidated element -
     * which goes on carrying the content merged from it.  Breaking up a cluster is a steward's decision, made
     * by removing the consolidation; it is not a side effect of retiring the pairwise evidence behind it.
     *
     * @throws Exception any failure is a test failure
     */
    @Test
    @DisplayName("A consolidated member keeps its classification when its last peer link is retired")
    public void testConsolidatedMemberKeepsItsClassification() throws Exception
    {
        OpenMetadataStore openMetadataStore = ConnectorContextFactory.newContext().getOpenMetadataStore();

        /*
         * The first refresh consolidated the cluster.  Member three is the one this test strands, so it is the
         * one whose consolidation has to be in place first.
         */
        String consolidatedElementGUID = getConsolidatedElementGUID(openMetadataStore, DuplicateFvtTestSupport.HELD_CLUSTER_GUID_THREE);

        assertNotNull(consolidatedElementGUID,
                       "The held cluster was not consolidated by the first refresh, so this test cannot show what happens to a"
                               + " consolidated member");

        /*
         * Retire the link that holds member three on - the steward action that leaves it with no live peer
         * link.  Members one and two still have each other.
         */
        PropertyHelper propertyHelper = new PropertyHelper();

        OpenMetadataRelationship heldLink = DuplicateFvtTestSupport.getDuplicateLink(openMetadataStore,
                                                                                      DuplicateFvtTestSupport.HELD_CLUSTER_GUID_TWO,
                                                                                      DuplicateFvtTestSupport.HELD_CLUSTER_GUID_THREE);

        assertNotNull(heldLink, "The held cluster's second duplicate link has disappeared");

        openMetadataStore.updateRelatedElementsInStore(heldLink.getRelationshipGUID(),
                                                        DuplicateFvtTestSupport.archiveOwnedUpdateOptions(),
                                                        propertyHelper.addIntProperty(null,
                                                                                       OpenMetadataProperty.STATUS_IDENTIFIER.name,
                                                                                       StatusIdentifier.DEPRECATED.getOrdinal()));

        OMAGPlatformExtension.refreshMendel();

        OpenMetadataElement strandedMember = openMetadataStore.getMetadataElementByGUID(DuplicateFvtTestSupport.HELD_CLUSTER_GUID_THREE,
                                                                                         DuplicateFvtTestSupport.getForDuplicateProcessing());

        assertNotNull(strandedMember, "Held cluster member three could not be retrieved");

        assertTrue(DuplicateFvtTestSupport.hasClassification(strandedMember, OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName),
                    "Held cluster member three has no live peer link left, but it is still part of a consolidated cluster, so its"
                            + " KnownDuplicate classification must stay - without it the member stops resolving to the consolidated"
                            + " element while the rest of the cluster still does");

        assertEquals(consolidatedElementGUID,
                      getConsolidatedElementGUID(openMetadataStore, DuplicateFvtTestSupport.HELD_CLUSTER_GUID_THREE),
                      "Held cluster member three is no longer linked to the element that was consolidated from its cluster");

        /*
         * The point of keeping the classification: a plain read still resolves the member to the element that
         * replaced its cluster.
         */
        OpenMetadataElement combinedMember = openMetadataStore.getMetadataElementByGUID(DuplicateFvtTestSupport.HELD_CLUSTER_GUID_THREE);

        assertNotNull(combinedMember, "Held cluster member three could not be retrieved without forDuplicateProcessing");
        assertEquals(consolidatedElementGUID,
                      combinedMember.getElementGUID(),
                      "Retrieving held cluster member three should still return the consolidated element that stands in for its"
                              + " cluster");
    }


    /**
     * Return the element that a cluster member was consolidated into, or null if it has not been consolidated.
     *
     * @param openMetadataStore store to read through
     * @param memberGUID cluster member to follow
     * @return unique identifier of the consolidated element, or null
     * @throws Exception the retrieval failed
     */
    private String getConsolidatedElementGUID(OpenMetadataStore openMetadataStore,
                                              String            memberGUID) throws Exception
    {
        RelatedMetadataElementList consolidatedLinks =
                openMetadataStore.getRelatedMetadataElements(memberGUID,
                                                              1,
                                                              OpenMetadataType.CONSOLIDATED_DUPLICATE_LINK.typeName,
                                                              DuplicateFvtTestSupport.forDuplicateProcessing());

        if ((consolidatedLinks == null) || (consolidatedLinks.getElementList() == null) || (consolidatedLinks.getElementList().isEmpty()))
        {
            return null;
        }

        return consolidatedLinks.getElementList().get(0).getElement().getElementGUID();
    }


    /**
     * Find an element by its exact qualified name, with the deduplication switched off.
     *
     * @param openMetadataStore store to read through
     * @param typeName type to search within
     * @param qualifiedName qualified name to look for
     * @return the element, or null if it is not there
     * @throws Exception the retrieval failed
     */
    private OpenMetadataElement findElementByQualifiedName(OpenMetadataStore openMetadataStore,
                                                           String            typeName,
                                                           String            qualifiedName) throws Exception
    {
        SearchOptions searchOptions = DuplicateFvtTestSupport.searchForDuplicateProcessing();

        searchOptions.setMetadataElementTypeName(typeName);

        List<OpenMetadataElement> elements = openMetadataStore.findMetadataElementsWithString(qualifiedName, searchOptions);

        if ((elements != null) && (! elements.isEmpty()))
        {
            return elements.get(0);
        }

        return null;
    }


    /**
     * Count the to dos that Mendel has raised.  They are recognisable by the qualified name it gives them,
     * which starts with the connector's name.
     *
     * @param openMetadataStore store to read through
     * @return number of to dos
     * @throws Exception the retrieval failed
     */
    private int countToDos(OpenMetadataStore openMetadataStore) throws Exception
    {
        SearchOptions searchOptions = DuplicateFvtTestSupport.searchForDuplicateProcessing();

        searchOptions.setMetadataElementTypeName(OpenMetadataType.TO_DO.typeName);

        List<OpenMetadataElement> toDos = openMetadataStore.findMetadataElementsWithString(OMAGPlatformExtension.MENDEL_CONNECTOR_NAME,
                                                                                            searchOptions);

        if (toDos == null)
        {
            return 0;
        }

        return toDos.size();
    }
}
