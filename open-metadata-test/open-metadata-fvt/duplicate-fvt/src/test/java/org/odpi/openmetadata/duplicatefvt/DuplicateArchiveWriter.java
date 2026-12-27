/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.duplicatefvt;

import org.odpi.openmetadata.opentypes.OpenMetadataTypesArchive;
import org.odpi.openmetadata.frameworks.openmetadata.refdata.StatusIdentifier;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataProperty;
import org.odpi.openmetadata.frameworks.openmetadata.types.OpenMetadataType;
import org.odpi.openmetadata.repositoryservices.archiveutilities.OMRSArchiveBuilder;
import org.odpi.openmetadata.repositoryservices.archiveutilities.OMRSArchiveHelper;
import org.odpi.openmetadata.repositoryservices.archiveutilities.OMRSArchiveWriter;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Classification;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.ClassificationOrigin;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityProxy;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceProperties;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceStatus;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.PrimitivePropertyValue;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.PrimitiveDefCategory;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.properties.OpenMetadataArchive;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.properties.OpenMetadataArchiveType;

import java.io.File;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * DuplicateArchiveWriter builds the open metadata archive that seeds this suite's duplicates.
 * <p>
 * Duplicates cannot be created through the access services - they exist precisely because something got past
 * them - so they are introduced the way they arrive in the wild: through the repository layer, by loading an
 * archive whose entities deliberately share a qualified name.  This is the same shape of problem as the one
 * that arises when two releases of a content pack give the same element different unique identifiers (see
 * the content-pack-duplicate-report utility measures that population), but small, deterministic and self-contained, so the assertions in this
 * suite can be exact.
 * <p>
 * The archive contains a number of sets, each exercising a different part of duplicate management.  Every element it
 * creates has a qualified name starting with {@link DuplicateFvtTestSupport#QUALIFIED_NAME_PREFIX}, so the
 * suite's debris can always be found and purged.
 * <ul>
 *     <li><b>Set 1 - undetected</b>: two elements sharing a qualified name and nothing else.  Looking one up
 *     by that name is ambiguous, which is what makes the generic handler record the duplicate.</li>
 *     <li><b>Set 7 - untouched</b>: the same, but never looked up by any test, so nothing starts managing
 *     them.  This is what shows that duplicates are combined only once something confirms them.</li>
 *     <li><b>Set 2 - close match</b>: the same, plus a DISCOVERED PeerDuplicateLink between them.  Mendel
 *     validates this one on its own authority because the two elements are the same type with the same
 *     qualified name.</li>
 *     <li><b>Set 3 - not a close match</b>: two elements with <em>different</em> qualified names and a
 *     DISCOVERED link between them.  Mendel raises a to do rather than deciding.</li>
 *     <li><b>Set 4 - validated cluster</b>: three elements sharing a qualified name, already linked with
 *     VALIDATED links and classified as KnownDuplicate.  The repository handler combines these on retrieval,
 *     and Mendel consolidates them once the cluster reaches its configured size.</li>
 *     <li><b>Set 8 - withdrawn</b>: two elements sharing a qualified name with a DISCOVERED link, like set 2.
 *     The test corrects one of the names after Mendel has validated the pair, so that the grounds for the
 *     connector's own decision disappear and it has to withdraw it.</li>
 *     <li><b>Set 9 - held cluster</b>: three elements already validated, so the first refresh consolidates
 *     them.  The test then retires the link holding the third member on, which leaves a consolidated member
 *     with no live peer link - the case where the KnownDuplicate classification has to stay put.</li>
 *     <li><b>Set 5 - retired</b>: two elements classified as KnownDuplicate whose only link has been
 *     DEPRECATED by a steward.  Mendel removes the classifications.</li>
 *     <li><b>Set 12 - folder and volume</b>: a folder and a data folder with the same path name and a
 *     DISCOVERED link.  Mendel validates them.</li>
 *     <li><b>Set 13 - folder and volume cluster</b>: two folders and a data folder, already validated.  Mendel
 *     consolidates them into a data folder.</li>
 * </ul>
 */
class DuplicateArchiveWriter extends OMRSArchiveWriter
{
    /*
     * Package visible: the fixture instances are owned by this archive, so a test that changes one has to name
     * it as the external source of the change.  See DuplicateFvtTestSupport.archiveOwnedUpdateOptions().
     */
    static final String ARCHIVE_GUID        = "e4d5a5da-9d3b-4a5b-9e08-6de5e42f5f5e";
    static final String ARCHIVE_NAME        = "DuplicateFvtArchive";
    private static final String ARCHIVE_DESCRIPTION = "Elements that deliberately share a qualified name, used by the duplicate-fvt test suite.";
    private static final String ORIGINATOR_NAME     = "Egeria duplicate-fvt";
    private static final String ARCHIVE_VERSION     = "1.0";

    /**
     * The type used for every element in the fixture.  Collection is a convenient choice: it is a
     * Referenceable (so it has a qualified name, which is what makes an element a candidate for Mendel's
     * close match rule), it is simple to create, and nothing else in the content packs uses these names.
     */
    private static final String ELEMENT_TYPE_NAME = OpenMetadataType.COLLECTION.typeName;

    private final OMRSArchiveBuilder archiveBuilder;
    private final OMRSArchiveHelper  archiveHelper;


    /**
     * Constructor - sets up the archive to build.  The open metadata types archive is a dependency because
     * the entities and relationships below are all of types it defines.
     */
    DuplicateArchiveWriter()
    {
        List<OpenMetadataArchive> dependentArchives = new ArrayList<>();

        dependentArchives.add(new OpenMetadataTypesArchive().getOpenMetadataArchive());

        Date creationDate = new Date();

        this.archiveBuilder = new OMRSArchiveBuilder(ARCHIVE_GUID,
                                                      ARCHIVE_NAME,
                                                      ARCHIVE_DESCRIPTION,
                                                      OpenMetadataArchiveType.CONTENT_PACK,
                                                      ARCHIVE_VERSION,
                                                      ORIGINATOR_NAME,
                                                      null,
                                                      creationDate,
                                                      dependentArchives);

        /*
         * The instances keep the archive's own provenance - they are owned by the content pack that supplied
         * them, not by the repository that loaded them.  That is deliberate: it is how real duplicates
         * arrive, including the ones created when successive releases of a content pack give the same
         * element different unique identifiers, and an instance owned elsewhere can only be changed on
         * behalf of its owner.  Mendel names the owning metadata collection on each update for exactly this
         * reason, so a fixture that was locally owned would leave that untested.
         */
        this.archiveHelper = new OMRSArchiveHelper(archiveBuilder,
                                                    ARCHIVE_GUID,
                                                    ORIGINATOR_NAME,
                                                    creationDate,
                                                    1L,
                                                    ARCHIVE_VERSION);
    }


    /**
     * Build the archive and write it to the supplied file.
     *
     * @param archiveFile file to write to - its parent directory is created if it does not exist
     * @throws Exception the archive could not be written, which is fatal to the whole run
     */
    void writeArchive(File archiveFile) throws Exception
    {
        this.addUndetectedPair();
        this.addUntouchedPair();
        this.addCloseMatchPair();
        this.addDistantMatchPair();
        this.addValidatedCluster();
        this.addSmallValidatedCluster();
        this.addRetiredPair();
        this.addWithdrawnPair();
        this.addConsolidatedRetirementCluster();
        this.addPathNameMatchPair();
        this.addPathNameClashPair();
        this.addVolumeMatchPair();
        this.addVolumeCluster();

        File parentDirectory = archiveFile.getParentFile();

        if ((parentDirectory != null) && (! parentDirectory.exists()) && (! parentDirectory.mkdirs()))
        {
            throw new IllegalStateException("Could not create the directory for " + archiveFile.getAbsolutePath());
        }

        super.writeOpenMetadataArchive(archiveFile.getAbsolutePath(), archiveBuilder.getOpenMetadataArchive());
    }


    /**
     * Set 1 - two elements sharing a qualified name, with nothing linking them.  Nothing knows they are
     * duplicates until something looks one of them up by name.
     */
    private void addUndetectedPair()
    {
        this.addElement(DuplicateFvtTestSupport.UNDETECTED_GUID_ONE, DuplicateFvtTestSupport.UNDETECTED_QUALIFIED_NAME, "Undetected duplicate 1", false);
        this.addElement(DuplicateFvtTestSupport.UNDETECTED_GUID_TWO, DuplicateFvtTestSupport.UNDETECTED_QUALIFIED_NAME, "Undetected duplicate 2", false);
    }


    /**
     * Set 7 - two elements sharing a qualified name that nothing ever looks up, so nothing ever starts
     * managing them.  This is the pair used to check that duplicates are only combined once something has
     * confirmed they are the same thing.
     */
    private void addUntouchedPair()
    {
        this.addElement(DuplicateFvtTestSupport.UNTOUCHED_GUID_ONE, DuplicateFvtTestSupport.UNTOUCHED_QUALIFIED_NAME, "Untouched duplicate 1", false);
        this.addElement(DuplicateFvtTestSupport.UNTOUCHED_GUID_TWO, DuplicateFvtTestSupport.UNTOUCHED_QUALIFIED_NAME, "Untouched duplicate 2", false);
    }


    /**
     * Set 2 - two elements sharing a qualified name, already linked as discovered duplicates.  This is the
     * state the generic handler leaves a newly detected duplicate in, and the state Mendel picks up.
     */
    private void addCloseMatchPair()
    {
        EntityDetail elementOne = this.addElement(DuplicateFvtTestSupport.CLOSE_MATCH_GUID_ONE, DuplicateFvtTestSupport.CLOSE_MATCH_QUALIFIED_NAME, "Close match 1", false);
        EntityDetail elementTwo = this.addElement(DuplicateFvtTestSupport.CLOSE_MATCH_GUID_TWO, DuplicateFvtTestSupport.CLOSE_MATCH_QUALIFIED_NAME, "Close match 2", false);

        this.addDuplicateLink(DuplicateFvtTestSupport.CLOSE_MATCH_LINK_GUID, elementOne, elementTwo, StatusIdentifier.DISCOVERED.getOrdinal());
    }


    /**
     * Set 3 - two elements that something has linked as possible duplicates, but which do not share a
     * qualified name.  Mendel is not entitled to combine these on its own.
     */
    private void addDistantMatchPair()
    {
        EntityDetail elementOne = this.addElement(DuplicateFvtTestSupport.DISTANT_MATCH_GUID_ONE, DuplicateFvtTestSupport.DISTANT_MATCH_QUALIFIED_NAME_ONE, "Distant match 1", false);
        EntityDetail elementTwo = this.addElement(DuplicateFvtTestSupport.DISTANT_MATCH_GUID_TWO, DuplicateFvtTestSupport.DISTANT_MATCH_QUALIFIED_NAME_TWO, "Distant match 2", false);

        this.addDuplicateLink(DuplicateFvtTestSupport.DISTANT_MATCH_LINK_GUID, elementOne, elementTwo, StatusIdentifier.DISCOVERED.getOrdinal());
    }


    /**
     * Set 4 - three elements that a steward has already confirmed are the same thing.  This is the state the
     * repository handler combines on retrieval, and the cluster Mendel consolidates.
     */
    private void addValidatedCluster()
    {
        EntityDetail elementOne   = this.addElement(DuplicateFvtTestSupport.CLUSTER_GUID_ONE, DuplicateFvtTestSupport.CLUSTER_QUALIFIED_NAME, "Cluster member 1", true);
        EntityDetail elementTwo   = this.addElement(DuplicateFvtTestSupport.CLUSTER_GUID_TWO, DuplicateFvtTestSupport.CLUSTER_QUALIFIED_NAME, "Cluster member 2", true);

        /*
         * Only the third member is classified.  A governance classification is something a steward attached to
         * one of the duplicates and not to the others, so it has to survive the consolidation: the consolidated
         * element stands in for every member, and a classification that only one member carried would otherwise
         * be lost the moment the retrieval processing stopped returning that member.
         */
        EntityDetail elementThree = this.addElement(DuplicateFvtTestSupport.CLUSTER_GUID_THREE,
                                                     DuplicateFvtTestSupport.CLUSTER_QUALIFIED_NAME,
                                                     "Cluster member 3",
                                                     true,
                                                     this.getConfidentialityClassification());

        /*
         * A chain rather than a mesh - the cluster is the set of elements reachable through the validated
         * links, so two links are enough to put all three in one cluster.
         */
        this.addDuplicateLink(DuplicateFvtTestSupport.CLUSTER_LINK_GUID_ONE, elementOne, elementTwo, StatusIdentifier.VALIDATED.getOrdinal());
        this.addDuplicateLink(DuplicateFvtTestSupport.CLUSTER_LINK_GUID_TWO, elementTwo, elementThree, StatusIdentifier.VALIDATED.getOrdinal());
    }


    /**
     * Set 6 - two elements that a steward has confirmed are the same thing, but too few of them to reach the
     * consolidation cluster size.  The repository handler combines them on retrieval; Mendel leaves them be.
     */
    private void addSmallValidatedCluster()
    {
        EntityDetail elementOne = this.addElement(DuplicateFvtTestSupport.SMALL_CLUSTER_GUID_ONE, DuplicateFvtTestSupport.SMALL_CLUSTER_QUALIFIED_NAME, "Small cluster member 1", true);
        EntityDetail elementTwo = this.addElement(DuplicateFvtTestSupport.SMALL_CLUSTER_GUID_TWO, DuplicateFvtTestSupport.SMALL_CLUSTER_QUALIFIED_NAME, "Small cluster member 2", true);

        this.addDuplicateLink(DuplicateFvtTestSupport.SMALL_CLUSTER_LINK_GUID, elementOne, elementTwo, StatusIdentifier.VALIDATED.getOrdinal());
    }


    /**
     * Set 5 - two elements that were treated as duplicates until a steward decided otherwise and retired the
     * link.  The classifications are still there, and it is Mendel's job to take them off.
     */
    private void addRetiredPair()
    {
        EntityDetail elementOne = this.addElement(DuplicateFvtTestSupport.RETIRED_GUID_ONE, DuplicateFvtTestSupport.RETIRED_QUALIFIED_NAME_ONE, "Retired duplicate 1", true);
        EntityDetail elementTwo = this.addElement(DuplicateFvtTestSupport.RETIRED_GUID_TWO, DuplicateFvtTestSupport.RETIRED_QUALIFIED_NAME_TWO, "Retired duplicate 2", true);

        this.addDuplicateLink(DuplicateFvtTestSupport.RETIRED_LINK_GUID, elementOne, elementTwo, StatusIdentifier.DEPRECATED.getOrdinal());
    }


    /**
     * Set 8 - two elements sharing a qualified name, linked as discovered duplicates.  Identical to set 2 in
     * the archive, and it starts the same way: Mendel validates the pair on the first refresh.  What makes it
     * a different fixture is what the test then does to it - one of the names is corrected, which takes away
     * the grounds Mendel decided on, and the connector has to notice on its next refresh.
     * <p>
     * It is a separate set from the close match pair because that one has to stay validated for the test that
     * checks validation, and because two elements cannot both keep and lose a shared name.
     */
    private void addWithdrawnPair()
    {
        EntityDetail elementOne = this.addElement(DuplicateFvtTestSupport.WITHDRAWN_GUID_ONE, DuplicateFvtTestSupport.WITHDRAWN_QUALIFIED_NAME, "Withdrawn match 1", false);
        EntityDetail elementTwo = this.addElement(DuplicateFvtTestSupport.WITHDRAWN_GUID_TWO, DuplicateFvtTestSupport.WITHDRAWN_QUALIFIED_NAME, "Withdrawn match 2", false);

        this.addDuplicateLink(DuplicateFvtTestSupport.WITHDRAWN_LINK_GUID, elementOne, elementTwo, StatusIdentifier.DISCOVERED.getOrdinal());
    }


    /**
     * Set 9 - three elements that a steward has already confirmed are the same thing, so that the first
     * refresh consolidates them.  The test then retires the link that holds the third member on, leaving that
     * member with no live peer link but still part of a consolidated cluster.
     * <p>
     * That is the state in which the KnownDuplicate classification must stay put: it is what the retrieval
     * processing gates on before it follows the ConsolidatedDuplicateLink, so taking it off would detach this
     * one member from a cluster the other members are still in.  A separate set from set 4, because breaking
     * a link in that one would stop it being the stable consolidated cluster the other tests read.
     */
    private void addConsolidatedRetirementCluster()
    {
        EntityDetail elementOne   = this.addElement(DuplicateFvtTestSupport.HELD_CLUSTER_GUID_ONE, DuplicateFvtTestSupport.HELD_CLUSTER_QUALIFIED_NAME, "Held cluster member 1", true);
        EntityDetail elementTwo   = this.addElement(DuplicateFvtTestSupport.HELD_CLUSTER_GUID_TWO, DuplicateFvtTestSupport.HELD_CLUSTER_QUALIFIED_NAME, "Held cluster member 2", true);
        EntityDetail elementThree = this.addElement(DuplicateFvtTestSupport.HELD_CLUSTER_GUID_THREE, DuplicateFvtTestSupport.HELD_CLUSTER_QUALIFIED_NAME, "Held cluster member 3", true);

        /*
         * A chain, so that retiring the second link is enough to leave member three with no live peer link
         * while members one and two still have each other.
         */
        this.addDuplicateLink(DuplicateFvtTestSupport.HELD_CLUSTER_LINK_GUID_ONE, elementOne, elementTwo, StatusIdentifier.VALIDATED.getOrdinal());
        this.addDuplicateLink(DuplicateFvtTestSupport.HELD_CLUSTER_LINK_GUID_TWO, elementTwo, elementThree, StatusIdentifier.VALIDATED.getOrdinal());
    }


    /**
     * Set 10 - a data file and a CSV file that have different qualified names and the same path name, linked
     * as discovered duplicates.  Mendel validates these because a path name identifies one file.
     */
    private void addPathNameMatchPair()
    {
        EntityDetail elementOne = this.addFileSystemElement(OpenMetadataType.DATA_FILE.typeName, DuplicateFvtTestSupport.PATH_MATCH_GUID_ONE, DuplicateFvtTestSupport.PATH_MATCH_QUALIFIED_NAME_ONE, "Path match 1", DuplicateFvtTestSupport.PATH_MATCH_PATH_NAME);
        EntityDetail elementTwo = this.addFileSystemElement(OpenMetadataType.CSV_FILE.typeName, DuplicateFvtTestSupport.PATH_MATCH_GUID_TWO, DuplicateFvtTestSupport.PATH_MATCH_QUALIFIED_NAME_TWO, "Path match 2", DuplicateFvtTestSupport.PATH_MATCH_PATH_NAME);

        this.addDuplicateLink(DuplicateFvtTestSupport.PATH_MATCH_LINK_GUID, elementOne, elementTwo, StatusIdentifier.DISCOVERED.getOrdinal());
    }


    /**
     * Set 11 - a folder and a file that have the same path name, linked as discovered duplicates.  One of
     * them is wrong, and Mendel is not entitled to decide which.
     */
    private void addPathNameClashPair()
    {
        EntityDetail elementOne = this.addFileSystemElement(OpenMetadataType.FILE_FOLDER.typeName, DuplicateFvtTestSupport.PATH_CLASH_GUID_ONE, DuplicateFvtTestSupport.PATH_CLASH_QUALIFIED_NAME_ONE, "Path clash 1", DuplicateFvtTestSupport.PATH_CLASH_PATH_NAME);
        EntityDetail elementTwo = this.addFileSystemElement(OpenMetadataType.DATA_FILE.typeName, DuplicateFvtTestSupport.PATH_CLASH_GUID_TWO, DuplicateFvtTestSupport.PATH_CLASH_QUALIFIED_NAME_TWO, "Path clash 2", DuplicateFvtTestSupport.PATH_CLASH_PATH_NAME);

        this.addDuplicateLink(DuplicateFvtTestSupport.PATH_CLASH_LINK_GUID, elementOne, elementTwo, StatusIdentifier.DISCOVERED.getOrdinal());
    }


    /**
     * Set 12 - a folder and a data folder that have the same path name, linked as discovered duplicates.  A
     * Unity Catalog volume is catalogued as a data folder, which is a type of folder, so Mendel validates these
     * in the same way as two folders.  The Confidentiality classification is only on the folder, so that a test
     * can tell whether a request for the volume has been given the combined view.
     */
    private void addVolumeMatchPair()
    {
        EntityDetail elementOne = this.addFileSystemElement(OpenMetadataType.FILE_FOLDER.typeName, DuplicateFvtTestSupport.VOLUME_MATCH_GUID_ONE, DuplicateFvtTestSupport.VOLUME_MATCH_QUALIFIED_NAME_ONE, "Volume match 1", DuplicateFvtTestSupport.VOLUME_MATCH_PATH_NAME, List.of(this.getConfidentialityClassification()));
        EntityDetail elementTwo = this.addFileSystemElement(OpenMetadataType.DATA_FOLDER.typeName, DuplicateFvtTestSupport.VOLUME_MATCH_GUID_TWO, DuplicateFvtTestSupport.VOLUME_MATCH_QUALIFIED_NAME_TWO, "Volume match 2", DuplicateFvtTestSupport.VOLUME_MATCH_PATH_NAME, null);

        this.addDuplicateLink(DuplicateFvtTestSupport.VOLUME_MATCH_LINK_GUID, elementOne, elementTwo, StatusIdentifier.DISCOVERED.getOrdinal());
    }


    /**
     * Set 13 - two folders and a data folder that have already been confirmed as the same thing, so that the
     * first refresh consolidates them.  The consolidated element has to be a data folder, or the volume is no
     * longer found by a request for data folders.
     */
    private void addVolumeCluster()
    {
        EntityDetail elementOne   = this.addFileSystemElement(OpenMetadataType.FILE_FOLDER.typeName, DuplicateFvtTestSupport.VOLUME_CLUSTER_GUID_ONE, DuplicateFvtTestSupport.VOLUME_CLUSTER_QUALIFIED_NAME + ":one", "Volume cluster member 1", DuplicateFvtTestSupport.VOLUME_CLUSTER_PATH_NAME, List.of(this.getKnownDuplicateClassification()));
        EntityDetail elementTwo   = this.addFileSystemElement(OpenMetadataType.FILE_FOLDER.typeName, DuplicateFvtTestSupport.VOLUME_CLUSTER_GUID_TWO, DuplicateFvtTestSupport.VOLUME_CLUSTER_QUALIFIED_NAME + ":two", "Volume cluster member 2", DuplicateFvtTestSupport.VOLUME_CLUSTER_PATH_NAME, List.of(this.getKnownDuplicateClassification()));
        EntityDetail elementThree = this.addFileSystemElement(OpenMetadataType.DATA_FOLDER.typeName, DuplicateFvtTestSupport.VOLUME_CLUSTER_GUID_THREE, DuplicateFvtTestSupport.VOLUME_CLUSTER_QUALIFIED_NAME + ":three", "Volume cluster member 3", DuplicateFvtTestSupport.VOLUME_CLUSTER_PATH_NAME, List.of(this.getKnownDuplicateClassification()));

        this.addDuplicateLink(DuplicateFvtTestSupport.VOLUME_CLUSTER_LINK_GUID_ONE, elementOne, elementTwo, StatusIdentifier.VALIDATED.getOrdinal());
        this.addDuplicateLink(DuplicateFvtTestSupport.VOLUME_CLUSTER_LINK_GUID_TWO, elementTwo, elementThree, StatusIdentifier.VALIDATED.getOrdinal());
    }


    /**
     * Build the classification that marks an element as a member of a set of duplicates.
     *
     * @return classification ready to attach to an entity
     */
    private Classification getKnownDuplicateClassification()
    {
        return archiveHelper.getClassification(OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName, null, InstanceStatus.ACTIVE);
    }


    /**
     * Add an unclassified file or folder to the archive.
     *
     * @param typeName open metadata type of the element
     * @param guid unique identifier
     * @param qualifiedName unique name
     * @param displayName display name
     * @param pathName path name in the file system
     * @return the entity
     */
    private EntityDetail addFileSystemElement(String typeName,
                                              String guid,
                                              String qualifiedName,
                                              String displayName,
                                              String pathName)
    {
        return this.addFileSystemElement(typeName, guid, qualifiedName, displayName, pathName, null);
    }


    /**
     * Add a file or a folder to the archive.
     *
     * @param typeName open metadata type of the element
     * @param guid unique identifier
     * @param qualifiedName unique name
     * @param displayName display name
     * @param pathName path name in the file system
     * @param classifications classifications to attach, or null for none
     * @return the entity
     */
    private EntityDetail addFileSystemElement(String               typeName,
                                              String               guid,
                                              String               qualifiedName,
                                              String               displayName,
                                              String               pathName,
                                              List<Classification> classifications)
    {
        InstanceProperties properties = this.addStringProperty(null, OpenMetadataProperty.QUALIFIED_NAME.name, qualifiedName);

        properties = this.addStringProperty(properties, OpenMetadataProperty.DISPLAY_NAME.name, displayName);
        properties = this.addStringProperty(properties, OpenMetadataProperty.PATH_NAME.name, pathName);

        EntityDetail entity = archiveHelper.getEntityDetail(typeName, guid, properties, InstanceStatus.ACTIVE, classifications);

        archiveBuilder.addEntity(entity);

        return entity;
    }


    /**
     * Add one element to the archive.
     *
     * @param guid unique identifier to give it - fixed, so that the tests can refer to it directly
     * @param qualifiedName qualified name - deliberately shared with another element in most of the sets
     * @param displayName something to tell the elements apart by in a failure message
     * @param knownDuplicate should the KnownDuplicate classification be attached?
     * @return the new entity, for use as the end of a duplicate link
     */
    private EntityDetail addElement(String  guid,
                                    String  qualifiedName,
                                    String  displayName,
                                    boolean knownDuplicate)
    {
        return this.addElement(guid, qualifiedName, displayName, knownDuplicate, null);
    }


    /**
     * Add one element to the archive, with a classification of its own on top of the duplicate management.
     *
     * @param guid unique identifier to give it - fixed, so that the tests can refer to it directly
     * @param qualifiedName qualified name - deliberately shared with another element in most of the sets
     * @param displayName something to tell the elements apart by in a failure message
     * @param knownDuplicate should the KnownDuplicate classification be attached?
     * @param extraClassification a classification of the element's own, or null if it has none
     * @return the new entity, for use as the end of a duplicate link
     */
    private EntityDetail addElement(String         guid,
                                    String         qualifiedName,
                                    String         displayName,
                                    boolean        knownDuplicate,
                                    Classification extraClassification)
    {
        InstanceProperties properties = this.addStringProperty(null, OpenMetadataProperty.QUALIFIED_NAME.name, qualifiedName);

        properties = this.addStringProperty(properties, OpenMetadataProperty.DISPLAY_NAME.name, displayName);

        List<Classification> classifications = null;

        if (knownDuplicate)
        {
            classifications = new ArrayList<>();

            classifications.add(archiveHelper.getClassification(OpenMetadataType.KNOWN_DUPLICATE_CLASSIFICATION.typeName,
                                                                 null,
                                                                 InstanceStatus.ACTIVE));
        }

        if (extraClassification != null)
        {
            if (classifications == null)
            {
                classifications = new ArrayList<>();
            }

            classifications.add(extraClassification);
        }

        EntityDetail entity = archiveHelper.getEntityDetail(ELEMENT_TYPE_NAME,
                                                             guid,
                                                             properties,
                                                             InstanceStatus.ACTIVE,
                                                             classifications);

        archiveBuilder.addEntity(entity);

        return entity;
    }


    /**
     * Build the governance classification that one of the cluster's members carries.
     *
     * @return classification ready to attach to an entity
     */
    private Classification getConfidentialityClassification()
    {
        InstanceProperties properties = new InstanceProperties();

        PrimitivePropertyValue levelValue = new PrimitivePropertyValue();

        levelValue.setPrimitiveDefCategory(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_INT);
        levelValue.setPrimitiveValue(DuplicateFvtTestSupport.CLUSTER_CONFIDENTIALITY_LEVEL);
        levelValue.setTypeName(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_INT.getName());
        levelValue.setTypeGUID(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_INT.getGUID());

        properties.setProperty(OpenMetadataProperty.CONFIDENTIALITY_LEVEL.name, levelValue);

        return archiveHelper.getClassification(OpenMetadataType.CONFIDENTIALITY_CLASSIFICATION.typeName,
                                                properties,
                                                InstanceStatus.ACTIVE);
    }


    /**
     * Add a PeerDuplicateLink between two of the elements.
     *
     * @param guid unique identifier to give the relationship - fixed, so that the tests can refer to it
     * @param endOne element at end one (the older of the two, by the type's definition)
     * @param endTwo element at end two
     * @param statusIdentifier the status to record on the link - this is what decides who acts on it
     */
    private void addDuplicateLink(String       guid,
                                  EntityDetail endOne,
                                  EntityDetail endTwo,
                                  int          statusIdentifier)
    {
        InstanceProperties properties = new InstanceProperties();

        PrimitivePropertyValue statusValue = new PrimitivePropertyValue();

        statusValue.setPrimitiveDefCategory(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_INT);
        statusValue.setPrimitiveValue(statusIdentifier);
        statusValue.setTypeName(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_INT.getName());
        statusValue.setTypeGUID(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_INT.getGUID());

        properties.setProperty(OpenMetadataProperty.STATUS_IDENTIFIER.name, statusValue);

        properties = this.addStringProperty(properties, OpenMetadataProperty.SOURCE.name, ORIGINATOR_NAME);

        EntityProxy endOneProxy = archiveHelper.getEntityProxy(endOne);
        EntityProxy endTwoProxy = archiveHelper.getEntityProxy(endTwo);

        archiveBuilder.addRelationship(archiveHelper.getRelationship(OpenMetadataType.PEER_DUPLICATE_LINK.typeName,
                                                                      guid,
                                                                      properties,
                                                                      InstanceStatus.ACTIVE,
                                                                      endOneProxy,
                                                                      endTwoProxy));
    }


    /**
     * Add a string property to a set of instance properties, creating the set if it does not exist yet.
     *
     * @param properties properties to add to - null to start a new set
     * @param propertyName name of the property
     * @param propertyValue value of the property
     * @return the properties, with the new value in them
     */
    private InstanceProperties addStringProperty(InstanceProperties properties,
                                                 String             propertyName,
                                                 String             propertyValue)
    {
        InstanceProperties resultingProperties = properties;

        if (resultingProperties == null)
        {
            resultingProperties = new InstanceProperties();
        }

        PrimitivePropertyValue primitivePropertyValue = new PrimitivePropertyValue();

        primitivePropertyValue.setPrimitiveDefCategory(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING);
        primitivePropertyValue.setPrimitiveValue(propertyValue);
        primitivePropertyValue.setTypeName(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING.getName());
        primitivePropertyValue.setTypeGUID(PrimitiveDefCategory.OM_PRIMITIVE_TYPE_STRING.getGUID());

        resultingProperties.setProperty(propertyName, primitivePropertyValue);

        return resultingProperties;
    }
}
