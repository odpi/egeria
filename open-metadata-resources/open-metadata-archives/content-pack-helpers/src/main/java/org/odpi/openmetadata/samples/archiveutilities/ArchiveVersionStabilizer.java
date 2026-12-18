/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.samples.archiveutilities;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.properties.OpenMetadataArchive;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.properties.OpenMetadataArchiveInstanceStore;
import org.odpi.openmetadata.repositoryservices.connectors.stores.archivestore.properties.OpenMetadataArchiveTypeStore;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.ClassificationEntityExtension;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.EntityDetail;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceHeader;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.InstanceStatus;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.instances.Relationship;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.AttributeTypeDef;
import org.odpi.openmetadata.repositoryservices.connectors.stores.metadatacollectionstore.properties.typedefs.TypeDef;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.UnaryOperator;

/**
 * Carries the version numbers of unchanged elements over from the previous edition of an archive.
 * <br>
 * An archive writer stamps every element with the same new version number (see
 * EgeriaBaseArchiveWriter.getVersionNumber()), which tells a repository that the element is newer than the copy it
 * already holds.  That is right for an element whose content has changed, but stamping the unchanged ones as well
 * meant that every rebuild changed every element: the archive could not be reproduced, a review of a content change
 * was buried in thousands of version changes, and a repository reloading the archive rewrote every element in it.
 * <br>
 * This class compares each element and type in the new archive with the one of the same unique identifier in the
 * previous edition.  If they are identical apart from version numbers - their own and those of the classifications,
 * entity proxies and attribute types they carry - the previous edition's copy is used, so it keeps its previous
 * versions.  New and changed elements keep the new version.  An entity is compared together with its
 * classifications, so it keeps its previous version only if none of them has changed.
 * <br>
 * It also adds a deleted version of each entity and relationship that has been removed since the previous edition
 * (see addDeletedVersions()), so that loading the new edition soft-deletes them from a repository that loaded an
 * earlier one.
 */
public class ArchiveVersionStabilizer
{
    private static final String      VERSION_FIELD       = "version";
    private static final Set<String> PROPERTY_MAP_FIELDS = Set.of("instanceProperties", "mappingProperties", "additionalProperties");

    private final ObjectMapper objectMapper = new ObjectMapper();


    /**
     * Give each element and type of the new archive that is unchanged from the previous edition its previous version
     * numbers.  An unchanged element is replaced by its copy from the previous edition, so its version - and the
     * versions of the classifications and entity proxies it carries - are exactly as they were.
     *
     * @param newArchive archive about to be written - updated in place
     * @param previousArchive previous edition of the archive, or null if there is none
     * @return number of elements and types whose previous version was kept
     */
    public int stabilizeVersions(OpenMetadataArchive newArchive,
                                 OpenMetadataArchive previousArchive)
    {
        if ((newArchive == null) || (previousArchive == null))
        {
            return 0;
        }

        int keptCount = 0;

        /*
         * The getters of the archive and its stores return copies - of the store, of its lists and of the elements
         * in them - so the lists are updated and then set back.
         */
        OpenMetadataArchiveInstanceStore newStore      = newArchive.getArchiveInstanceStore();
        OpenMetadataArchiveInstanceStore previousStore = previousArchive.getArchiveInstanceStore();

        if ((newStore != null) && (previousStore != null))
        {
            List<EntityDetail> entities = newStore.getEntities();
            keptCount += this.keepUnchanged(entities, previousStore.getEntities(), EntityDetail::getGUID);
            newStore.setEntities(entities);

            List<Relationship> relationships = newStore.getRelationships();
            keptCount += this.keepUnchanged(relationships, previousStore.getRelationships(), Relationship::getGUID);
            newStore.setRelationships(relationships);

            List<ClassificationEntityExtension> extensions = newStore.getClassifications();
            keptCount += this.keepUnchanged(extensions, previousStore.getClassifications(), this::getExtensionKey);
            newStore.setClassifications(extensions);

            newArchive.setArchiveInstanceStore(newStore);
        }

        OpenMetadataArchiveTypeStore newTypeStore      = newArchive.getArchiveTypeStore();
        OpenMetadataArchiveTypeStore previousTypeStore = previousArchive.getArchiveTypeStore();

        if ((newTypeStore != null) && (previousTypeStore != null))
        {
            List<AttributeTypeDef> attributeTypeDefs = newTypeStore.getAttributeTypeDefs();
            keptCount += this.keepUnchanged(attributeTypeDefs, previousTypeStore.getAttributeTypeDefs(), AttributeTypeDef::getGUID);
            newTypeStore.setAttributeTypeDefs(attributeTypeDefs);

            List<TypeDef> typeDefs = newTypeStore.getNewTypeDefs();
            keptCount += this.keepUnchanged(typeDefs, previousTypeStore.getNewTypeDefs(), TypeDef::getGUID);
            newTypeStore.setNewTypeDefs(typeDefs);

            newArchive.setArchiveTypeStore(newTypeStore);
        }

        return keptCount;
    }


    /**
     * Add a deleted version of each entity and relationship of the previous edition that is not in the new archive.
     * Without it, an element removed from an archive stays in every repository that loaded an earlier edition, since
     * loading an archive only ever adds or updates elements.  The deleted version is the previous edition's copy with
     * its status set to DELETED (keeping the status it had as its statusOnDelete) and its version moved on by one, so
     * a repository holding that copy soft-deletes it, just as it would on receiving the deletion from another member
     * of its cohort.  A repository that holds a later version of the element - from a later release - ignores it.
     * <br>
     * The deleted versions are carried forward unchanged into each later edition (they are in the previous edition
     * but not in the new archive), so a repository that skips an edition still learns of the deletion.  An element
     * that is added back is simply in the new archive again, with the new archive's version, which restores it.
     * <br>
     * Nothing is added if the new archive shares no element with the previous edition.  That is not the deliberate
     * removal of the whole content of the archive: the writer has allocated new unique identifiers for everything,
     * typically because it was run from a directory where it could not find its GUID map, and deleting the previous
     * content would wipe it out.  Classification extensions are not covered - a deleted entity takes its
     * classifications with it.
     *
     * @param newArchive archive about to be written - updated in place
     * @param previousArchive previous edition of the archive, or null if there is none
     * @return number of deleted versions added, including those carried forward
     */
    public int addDeletedVersions(OpenMetadataArchive newArchive,
                                  OpenMetadataArchive previousArchive)
    {
        return this.addDeletedVersions(newArchive, previousArchive, null);
    }


    /**
     * Add a deleted version of each entity and relationship of the previous edition that is not in the new archive
     * (see {@link #addDeletedVersions(OpenMetadataArchive, OpenMetadataArchive)}), unless it is now defined by
     * another archive.
     * <br>
     * An element that has moved to another archive has not been removed.  A repository that loaded it from this
     * archive would refuse the copy from its new archive, because the two copies have different home metadata
     * collections, and then delete its own copy when it loaded the deleted version: the element would be gone.
     * So no deleted version is written for such an element, and one written by an earlier edition is not carried
     * forward.  The repository keeps the copy that it has.
     *
     * @param newArchive archive about to be written - updated in place
     * @param previousArchive previous edition of the archive, or null if there is none
     * @param definedElsewhere unique identifiers of the entities and relationships defined by other archives
     *                         (may be null)
     * @return number of deleted versions added, including those carried forward
     */
    public int addDeletedVersions(OpenMetadataArchive newArchive,
                                  OpenMetadataArchive previousArchive,
                                  Set<String>         definedElsewhere)
    {
        if ((newArchive == null) || (previousArchive == null))
        {
            return 0;
        }

        OpenMetadataArchiveInstanceStore newStore      = newArchive.getArchiveInstanceStore();
        OpenMetadataArchiveInstanceStore previousStore = previousArchive.getArchiveInstanceStore();

        if ((newStore == null) || (previousStore == null))
        {
            return 0;
        }

        /*
         * The getters return copies, so the lists are updated and then set back.
         */
        List<EntityDetail> entities         = this.getList(newStore.getEntities());
        List<EntityDetail> previousEntities = this.getList(previousStore.getEntities());

        if (this.noSharedGUIDs(entities, previousEntities))
        {
            return 0;
        }

        List<Relationship> relationships = this.getList(newStore.getRelationships());

        Set<String> keptGUIDs = (definedElsewhere == null) ? new HashSet<>() : definedElsewhere;

        int deletedCount = this.addDeletedVersions(entities, previousEntities, EntityDetail::new, keptGUIDs);
        deletedCount += this.addDeletedVersions(relationships, this.getList(previousStore.getRelationships()), Relationship::new, keptGUIDs);

        newStore.setEntities(entities);
        newStore.setRelationships(relationships);
        newArchive.setArchiveInstanceStore(newStore);

        return deletedCount;
    }


    /**
     * Return the list, or an empty list if it is null.
     *
     * @param list list from an archive store (may be null)
     * @param <T> type of item
     * @return list that can be updated
     */
    private <T> List<T> getList(List<T> list)
    {
        if (list == null)
        {
            return new ArrayList<>();
        }

        return list;
    }


    /**
     * Return whether two lists of entities have no unique identifier in common, when the previous one has entities.
     *
     * @param newEntities entities in the new archive
     * @param previousEntities entities in the previous edition
     * @return boolean
     */
    private boolean noSharedGUIDs(List<EntityDetail> newEntities,
                                  List<EntityDetail> previousEntities)
    {
        if (previousEntities.isEmpty())
        {
            return false;
        }

        Set<String> newGUIDs = new HashSet<>();

        for (EntityDetail entity : newEntities)
        {
            newGUIDs.add(entity.getGUID());
        }

        for (EntityDetail previousEntity : previousEntities)
        {
            if (newGUIDs.contains(previousEntity.getGUID()))
            {
                return false;
            }
        }

        return true;
    }


    /**
     * Add to the new list a deleted version of each item of the previous list whose unique identifier is not in it.
     * An item that is already deleted in the previous edition is carried forward as it is.  Nothing is added for
     * an item that is defined elsewhere.
     *
     * @param newItems items about to be written - updated in place
     * @param previousItems items from the previous edition
     * @param copier makes a copy of an item
     * @param definedElsewhere unique identifiers of the items that other archives define
     * @param <T> type of item
     * @return number of deleted versions added
     */
    private <T extends InstanceHeader> int addDeletedVersions(List<T>          newItems,
                                                              List<T>          previousItems,
                                                              UnaryOperator<T> copier,
                                                              Set<String>      definedElsewhere)
    {
        Set<String> newGUIDs = new HashSet<>();

        for (T newItem : newItems)
        {
            newGUIDs.add(newItem.getGUID());
        }

        int deletedCount = 0;

        for (T previousItem : previousItems)
        {
            if ((! newGUIDs.contains(previousItem.getGUID())) && (! definedElsewhere.contains(previousItem.getGUID())))
            {
                if (previousItem.getStatus() == InstanceStatus.DELETED)
                {
                    newItems.add(previousItem);
                }
                else
                {
                    T deletedItem = copier.apply(previousItem);

                    deletedItem.setStatusOnDelete(previousItem.getStatus());
                    deletedItem.setStatus(InstanceStatus.DELETED);
                    deletedItem.setVersion(previousItem.getVersion() + 1);

                    newItems.add(deletedItem);
                }

                deletedCount++;
            }
        }

        return deletedCount;
    }


    /**
     * Replace each item of the new list that is unchanged from the item with the same key in the previous list by
     * that previous item.
     *
     * @param newItems items about to be written - updated in place (may be null)
     * @param previousItems items from the previous edition (may be null)
     * @param keyFunction returns the key that matches an item to its previous edition
     * @param <T> type of item
     * @return number of items replaced
     */
    private <T> int keepUnchanged(List<T>             newItems,
                                  List<T>             previousItems,
                                  Function<T, String> keyFunction)
    {
        if ((newItems == null) || (previousItems == null))
        {
            return 0;
        }

        Map<String, T> previousByKey = new HashMap<>();

        for (T previousItem : previousItems)
        {
            previousByKey.put(keyFunction.apply(previousItem), previousItem);
        }

        int keptCount = 0;

        for (int i = 0; i < newItems.size(); i++)
        {
            T previousItem = previousByKey.get(keyFunction.apply(newItems.get(i)));

            if ((previousItem != null) && (this.isUnchanged(newItems.get(i), previousItem)))
            {
                newItems.set(i, previousItem);
                keptCount++;
            }
        }

        return keptCount;
    }


    /**
     * Return the highest version number of any element in an archive, or zero if it has none.  Once versions are
     * carried over from one edition to the next, the elements of an archive no longer all share one version.
     *
     * @param archive archive to examine
     * @return highest version number, or zero
     */
    public long getHighestVersion(OpenMetadataArchive archive)
    {
        long highestVersion = 0L;

        if ((archive != null) && (archive.getArchiveInstanceStore() != null))
        {
            OpenMetadataArchiveInstanceStore store = archive.getArchiveInstanceStore();

            if (store.getEntities() != null)
            {
                for (EntityDetail entity : store.getEntities())
                {
                    highestVersion = Math.max(highestVersion, entity.getVersion());
                }
            }

            if (store.getRelationships() != null)
            {
                for (Relationship relationship : store.getRelationships())
                {
                    highestVersion = Math.max(highestVersion, relationship.getVersion());
                }
            }

            if (store.getClassifications() != null)
            {
                for (ClassificationEntityExtension extension : store.getClassifications())
                {
                    if (extension.getClassification() != null)
                    {
                        highestVersion = Math.max(highestVersion, extension.getClassification().getVersion());
                    }
                }
            }
        }

        return highestVersion;
    }


    /**
     * Return whether two instances are identical apart from their version numbers.  Both are compared as JSON,
     * written out and read back, so that a value read from the previous archive file and the same value built in
     * memory compare equal even where their Java types differ (an Integer read back for a Long, for example).
     *
     * @param newInstance instance from the new archive
     * @param previousInstance instance from the previous edition
     * @return boolean
     */
    private boolean isUnchanged(Object newInstance,
                                Object previousInstance)
    {
        try
        {
            return this.getComparableTree(newInstance).equals(this.getComparableTree(previousInstance));
        }
        catch (JsonProcessingException error)
        {
            /*
             * An instance that cannot be compared is treated as changed, which is always safe: it is given the new
             * version and so replaces the stored copy.
             */
            return false;
        }
    }


    /**
     * Return the instance as a JSON tree with its version numbers removed - see removeVersions().
     *
     * @param instance instance to convert
     * @return JSON tree
     * @throws JsonProcessingException the instance could not be converted
     */
    private JsonNode getComparableTree(Object instance) throws JsonProcessingException
    {
        JsonNode tree = objectMapper.readTree(objectMapper.writeValueAsString(instance));

        this.removeVersions(tree);

        return tree;
    }


    /**
     * Remove every version field from a tree - the element's own and those of the classifications, entity proxies
     * and attribute types it carries - except within property maps, where "version" may be the name of a property.
     *
     * @param tree tree to update
     */
    private void removeVersions(JsonNode tree)
    {
        if (tree instanceof ObjectNode objectNode)
        {
            objectNode.remove(VERSION_FIELD);

            Iterator<Map.Entry<String, JsonNode>> fields = objectNode.fields();

            while (fields.hasNext())
            {
                Map.Entry<String, JsonNode> field = fields.next();

                if (! PROPERTY_MAP_FIELDS.contains(field.getKey()))
                {
                    this.removeVersions(field.getValue());
                }
            }
        }
        else if (tree instanceof ArrayNode arrayNode)
        {
            for (JsonNode element : arrayNode)
            {
                this.removeVersions(element);
            }
        }
    }


    /**
     * Return the key that identifies a classification extension: the entity it classifies and the classification's
     * name.
     *
     * @param extension classification extension
     * @return key
     */
    private String getExtensionKey(ClassificationEntityExtension extension)
    {
        String entityGUID         = extension.getEntityToClassify() == null ? null : extension.getEntityToClassify().getGUID();
        String classificationName = extension.getClassification() == null ? null : extension.getClassification().getName();

        return entityGUID + ":" + classificationName;
    }
}
