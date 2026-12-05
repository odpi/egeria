/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.conformance.workbenches.repository;

/**
 * RepositoryConformanceProfileRequirement documents the different requirements for each open
 * metadata repository conformance profile.  The Open Metadata Repository Tests
 * report their findings for each requirement
 */
public enum RepositoryConformanceProfileRequirement
{
    /**
     * The technology under test is able to register with a cohort.
     */
    COHORT_REGISTRATION                    (0, "Cohort registration",
                                            "The technology under test is able to register with a cohort.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/metadata-sharing/#cohort-registration",
                                            RepositoryConformanceProfile.METADATA_SHARING),

    /**
     * The technology under test provides a connection to a valid repository connector.
     */
    REPOSITORY_CONNECTOR                   (1, "Repository connector",
                                            "The technology under test provides a connection to a valid repository connector.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/metadata-sharing/#repository-connector",
                                            RepositoryConformanceProfile.METADATA_SHARING),

    /**
     * The technology under test broadcasts a unique metadata collection identifier.
     */
    METADATA_COLLECTION_ID                 (2, "Metadata collection id",
                                            "The technology under test broadcasts a unique metadata collection identifier.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/metadata-sharing/#metadata-collection-id",
                                            RepositoryConformanceProfile.METADATA_SHARING),

    /**
     * The technology under test is able to respond appropriately to queries about its supported types.
     */
    SUPPORTED_TYPE_QUERIES                 (3, "Supported type queries",
                                            "The technology under test is able to respond appropriately to queries about its supported types.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/metadata-sharing/#supported-type-queries",
                                            RepositoryConformanceProfile.METADATA_SHARING),

    /**
     * The technology under test is able to send out notifications for its supported types.
     */
    SUPPORTED_TYPE_NOTIFICATIONS           (4, "Supported type notifications",
                                            "The technology under test is able to send out notifications for its supported types.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/metadata-sharing/#supported-type-notifications",
                                            RepositoryConformanceProfile.METADATA_SHARING),

    /**
     * The technology under test supports entity, relationship and classification types that link together.
     */
    CONSISTENT_TYPES                       (5, "Support for consistent types",
                                            "The technology under test supports entity, relationship and classification types that link together.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/metadata-sharing/#consistent-types",
                                            RepositoryConformanceProfile.METADATA_SHARING),

    /**
     * The technology under test supports the retrieval of the current state of specific metadata instances from its repository.
     */
    METADATA_INSTANCE_ACCESS               (6, "Metadata instance access",
                                            "The technology under test supports the retrieval of the current state of specific metadata instances from its repository.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/metadata-sharing/#metadata-instance-access",
                                            RepositoryConformanceProfile.METADATA_SHARING),

    /**
     * The technology under test supports the search and retrieval of current metadata instances from its repository based on matching specific property values.
     */
    ENTITY_PROPERTY_SEARCH                 (7, "Entity property search",
                                            "The technology under test supports the search and retrieval of current metadata instances from its repository based on matching specific property values.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/entity-search/#entity-property-search",
                                            RepositoryConformanceProfile.ENTITY_SEARCH),

    /**
     * The technology under test supports the search and retrieval of current metadata instances from its repository based on matching any values.
     */
    ENTITY_VALUE_SEARCH                    (8, "Entity value search",
                                            "The technology under test supports the search and retrieval of current metadata instances from its repository based on matching any values.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/entity-search/#entity-value-search",
                                            RepositoryConformanceProfile.ENTITY_SEARCH),

    /**
     * The technology under test supports the search and retrieval of current metadata instances from its repository based on matching logical combinations of property conditions.
     */
    ENTITY_CONDITION_SEARCH                 (9, "Entity condition search",
                                            "The technology under test supports the search and retrieval of current metadata instances from its repository based on matching logical combinations of property conditions.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/entity-search/#entity-condition-search",
                                            RepositoryConformanceProfile.ENTITY_SEARCH),

    /**
     * The technology under test sends out events when metadata changes in its repository.
     */
    INSTANCE_NOTIFICATIONS                 (10, "Instance notifications",
                                            "The technology under test sends out events when metadata changes in its repository.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/metadata-sharing/#instance-notifications",
                                            RepositoryConformanceProfile.METADATA_SHARING),

    /**
     * The technology under test supports incrementing version numbers within metadata instances as they change.
     */
    INSTANCE_VERSIONING                    (11, "Instance versioning",
                                            "The technology under test supports incrementing version numbers within metadata instances as they change.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/metadata-sharing/#instance-versioning",
                                            RepositoryConformanceProfile.METADATA_SHARING),

    /**
     * The technology under test ensures metadata instances conform to their type definition.
     */
    TYPE_ENFORCEMENT                       (12, "Type enforcement",
                                            "The technology under test ensures metadata instances conform to their type definition.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/metadata-sharing/#type-enforcement",
                                            RepositoryConformanceProfile.METADATA_SHARING),

    /**
     * The technology under test will not create metadata instances for unsupported types.
     */
    UNSUPPORTED_TYPE_ERRORS                (13, "Unsupported type errors",
                                            "The technology under test will not create metadata instances for unsupported types.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/metadata-sharing/#unsupported-type-errors",
                                            RepositoryConformanceProfile.METADATA_SHARING),

    /**
     * The technology under test receives/handles and sends type conflict events when type errors are detected.
     */
    TYPEDEF_CONFLICT_MANAGEMENT            (14, "Type conflict management",
                                            "The technology under test receives/handles and sends type conflict events when type errors are detected.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/metadata-sharing/#type-conflict-management",
                                            RepositoryConformanceProfile.METADATA_SHARING),

    /**
     * The technology under test supports the storage of metadata instances from other repositories in the cohort.
     */
    REFERENCE_COPY_STORAGE                 (15, "Reference copy storage",
                                            "The technology under test supports the storage of metadata instances from other repositories in the cohort.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/reference-copies/#reference-copy-storage",
                                            RepositoryConformanceProfile.REFERENCE_COPIES),

    /**
     * The technology under test ensures metadata instances from other repositories can not be updated.
     */
    REFERENCE_COPY_LOCKING                 (16, "Reference copy locking",
                                            "The technology under test ensures metadata instances from other repositories can not be updated.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/reference-copies/#reference-copy-locking",
                                            RepositoryConformanceProfile.REFERENCE_COPIES),

    /**
     * The technology under test ensures that references copies are removed from its repository with integrity when the master copy is deleted.
     */
    REFERENCE_COPY_DELETE                  (17, "Reference copy delete",
                                            "The technology under test ensures that references copies are removed from its repository with integrity when the master copy is deleted.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/reference-copies/#reference-copy-delete",
                                            RepositoryConformanceProfile.REFERENCE_COPIES),

    /**
     * The technology under test supports requests to create, update and purge entity instances.
     */
    ENTITY_LIFECYCLE                       (18, "Entity lifecycle",
                                            "The technology under test supports requests to create, update and purge entity instances.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/metadata-maintenance/#entity-lifecycle",
                                            RepositoryConformanceProfile.METADATA_MAINTENANCE),

    /**
     * The technology under test supports requests to create, update and purge classification instances.
     */
    CLASSIFICATION_LIFECYCLE               (19, "Classification lifecycle",
                                            "The technology under test supports requests to create, update and purge classification instances.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/metadata-maintenance/#classification-lifecycle",
                                            RepositoryConformanceProfile.METADATA_MAINTENANCE),

    /**
     * The technology under test supports requests to create, update and purge relationship instances.
     */
    RELATIONSHIP_LIFECYCLE                 (20, "Relationship lifecycle",
                                            "The technology under test supports requests to create, update and purge relationship instances.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/metadata-maintenance/#relationship-lifecycle",
                                            RepositoryConformanceProfile.METADATA_MAINTENANCE),

    /**
     * The technology under test supports the addition of new type definitions.
     */
    TYPEDEF_ADD                            (21, "TypeDef add",
                                            "The technology under test supports the addition of new type definitions.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/dynamic-types/#typedef-add",
                                            RepositoryConformanceProfile.DYNAMIC_TYPES),

    /**
     * The technology under test supports the commands to change a type definition.
     */
    TYPEDEF_MAINTENANCE                    (22, "TypeDef maintenance",
                                            "The technology under test supports the commands to change a type definition.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/dynamic-types/#type-def-maintenance",
                                            RepositoryConformanceProfile.DYNAMIC_TYPES),

    /**
     * The technology under test supports the point in time search and retrieval of metadata instances from its repository based on specific property values.
     */
    HISTORICAL_PROPERTY_SEARCH             (26, "Historical property queries",
                                            "The technology under test supports the point in time search and retrieval of metadata instances from its repository based on specific property values.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/historical-search/#historical-property-queries",
                                            RepositoryConformanceProfile.HISTORICAL_SEARCH),

    /**
     * The technology under test supports the point in time search and retrieval of metadata instances from its repository based on arbitrary values.
     */
    HISTORICAL_VALUE_SEARCH                (27, "Historical value queries",
                                            "The technology under test supports the point in time search and retrieval of metadata instances from its repository based on arbitrary values.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/historical-search/#historical-value-queries",
                                            RepositoryConformanceProfile.HISTORICAL_SEARCH),

    /**
     * The technology under test supports the storage of metadata instances that are proxies for instances from other repositories in the cohort.
     */
    STORE_ENTITY_PROXIES                   (28, "Store entity proxies",
                                            "The technology under test supports the storage of metadata instances that are proxies for instances from other repositories in the cohort.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/entity-proxies/#store-entity-proxies",
                                            RepositoryConformanceProfile.ENTITY_PROXIES),

    /**
     * The technology under test supports the command to retrieve a proxy instance of a metadata instance.
     */
    RETRIEVE_ENTITY_PROXIES                (29, "Retrieve entity proxies",
                                            "The technology under test supports the command to retrieve a proxy instance of a metadata instance.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/entity-proxies/#retrieve-entity-proxies",
                                            RepositoryConformanceProfile.ENTITY_PROXIES),

    /**
     * The technology under test ensures metadata instances that are proxies for instances from other repositories can not be updated.
     */
    ENTITY_PROXY_LOCKING                   (30, "Entity proxy locking",
                                            "The technology under test ensures metadata instances that are proxies for instances from other repositories can not be updated.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/entity-proxies/#entity-proxy-locking",
                                            RepositoryConformanceProfile.ENTITY_PROXIES),

    /**
     * The technology under test ensures that proxy instances are removed from its repository with integrity when the master copy is deleted.
     */
    ENTITY_PROXY_DELETE                    (31, "Retrieve entity proxies",
                                            "The technology under test ensures that proxy instances are removed from its repository with integrity when the master copy is deleted.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/entity-proxies/#entity-proxy-delete",
                                            RepositoryConformanceProfile.ENTITY_PROXIES),

    /**
     * The technology under test supports the command to change the type of a metadata instance to either its super type or a subtype.
     */
    SOFT_DELETE_INSTANCE                   (32, "Soft-delete instance",
                                            "The technology under test supports the command to change the type of a metadata instance to either its super type or a subtype.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/soft-delete-restore/#soft-delete-instance",
                                            RepositoryConformanceProfile.SOFT_DELETE_RESTORE),

    /**
     * The technology under test supports the command to change the type of a metadata instance to either its super type or a subtype.
     */
    UNDELETE_INSTANCE                      (33, "Undelete instance",
                                            "The technology under test supports the command to change the type of a metadata instance to either its super type or a subtype.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/soft-delete-restore/#undelete-instance",
                                            RepositoryConformanceProfile.SOFT_DELETE_RESTORE),

    /**
     * The technology under test ensures a restored instance has an incremented version number.
     */
    NEW_VERSION_NUMBER_ON_RESTORE          (34, "Incremented version number on restore",
                                            "The technology under test ensures a restored instance has an incremented version number.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/soft-delete-restore/#incremented-version-number-on-restore",
                                            RepositoryConformanceProfile.SOFT_DELETE_RESTORE),

    /**
     * The technology under test supports the command to restore the previous version of an instance.
     */
    RETURN_PREVIOUS_VERSION                (35, "Return previous version",
                                            "The technology under test supports the command to restore the previous version of an instance.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/undo-update/#return-previous-version",
                                            RepositoryConformanceProfile.UNDO_UPDATE),

    /**
     * The technology under test ensures a restored instance has an incremented version number.
     */
    NEW_VERSION_NUMBER_ON_UNDO             (36, "New version number on undo",
                                            "The technology under test ensures a restored instance has an incremented version number.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/undo-update/#new-version-number-on-undo",
                                            RepositoryConformanceProfile.UNDO_UPDATE),

    /**
     * The technology under test supports the command to change the unique identifier (guid) of a metadata instance mastered in its repository.
     */
    UPDATE_INSTANCE_IDENTIFIER             (37, "Update instance identifier",
                                            "The technology under test supports the command to change the unique identifier (guid) of a metadata instance mastered in its repository.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/reidentify-instance/#update-instance-identifier",
                                            RepositoryConformanceProfile.REIDENTIFY_INSTANCE),

    /**
     * The technology under test supports the broadcasting of instance re-identified events to other members of the cohort.
     */
    SEND_REIDENTIFIED_EVENT                (38, "Send reidentified event",
                                            "The technology under test supports the broadcasting of instance re-identified events to other members of the cohort.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/reidentify-instance/#send-reidentified-event",
                                            RepositoryConformanceProfile.REIDENTIFY_INSTANCE),

    /**
     * The technology under test supports the receipt/processing of instance re-identified events from other members of the cohort.
     */
    PROCESS_REIDENTIFIED_EVENT             (39, "Process reidentified event",
                                            "The technology under test supports the receipt/processing of instance re-identified events from other members of the cohort.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/reidentify-instance/#process-reidentified-event",
                                            RepositoryConformanceProfile.REIDENTIFY_INSTANCE),

    /**
     * The technology under test supports the command to change the type of a metadata instance mastered in its repository to either its super type or a subtype.
     */
    UPDATE_INSTANCE_TYPE                   (40, "Update instance type",
                                            "The technology under test supports the command to change the type of a metadata instance mastered in its repository to either its super type or a subtype.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/retype-instance/#update-instance-type",
                                            RepositoryConformanceProfile.RETYPE_INSTANCE),

    /**
     * The technology under test supports the broadcasting of instance re-typed events to other members of the cohort.
     */
    SEND_RETYPED_EVENT                     (41, "Send retyped event",
                                            "The technology under test supports the broadcasting of instance re-typed events to other members of the cohort.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/retype-instance/#send-retyped-event",
                                            RepositoryConformanceProfile.RETYPE_INSTANCE),

    /**
     * The technology under test supports the receipt/processing of instance re-typed events from other members of the cohort.
     */
    PROCESS_RETYPED_EVENT                  (42, "Process retyped event",
                                            "The technology under test supports the receipt/processing of instance re-typed events from other members of the cohort.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/retype-instance/#process-retyped-event",
                                            RepositoryConformanceProfile.RETYPE_INSTANCE),

    /**
     * The technology under test supports the command to update the metadata collection id for a metadata instance.
     */
    UPDATE_INSTANCE_HOME                   (43, "Update instance home",
                                            "The technology under test supports the command to update the metadata collection id for a metadata instance.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/rehome-instance/#update-instance-home",
                                            RepositoryConformanceProfile.REHOME_INSTANCE),

    /**
     * The technology under test supports the broadcasting of instance re-homed events to other members of the cohort.
     */
    SEND_REHOMED_EVENT                     (44, "Send re-homed event",
                                            "The technology under test supports the broadcasting of instance re-homed events to other members of the cohort.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/rehome-instance/#send-re-homed-event",
                                            RepositoryConformanceProfile.REHOME_INSTANCE),

    /**
     * The technology under test supports the receipt/processing of instance re-homed events from other members of the cohort.
     */
    PROCESS_REHOMED_EVENT                  (45, "Process re-homed event",
                                            "The technology under test supports the receipt/processing of instance re-homed events from other members of the cohort.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/rehome-instance/#process-re-homed-event",
                                            RepositoryConformanceProfile.REHOME_INSTANCE),

    /**
     * The technology under test supports the search and retrieval of current relationship instances from its repository based on matching specific property values.
     */
    RELATIONSHIP_PROPERTY_SEARCH           (46, "Relationship property search",
                                            "The technology under test supports the search and retrieval of current relationship instances from its repository based on matching specific property values.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/relationship-search/#relationship-property-search",
                                            RepositoryConformanceProfile.RELATIONSHIP_SEARCH),

    /**
     * The technology under test supports the search and retrieval of current relationship instances from its repository based on matching any values.
     */
    RELATIONSHIP_VALUE_SEARCH              (47, "Relationship value search",
                                            "The technology under test supports the search and retrieval of current relationship instances from its repository based on matching any values.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/relationship-search/#relationship-value-search",
                                            RepositoryConformanceProfile.RELATIONSHIP_SEARCH),

    /**
     * The technology under test supports the search and retrieval of current metadata instances from its repository based on matching logical combinations of property conditions.
     */
    RELATIONSHIP_CONDITION_SEARCH          (48, "Relationship condition search",
                                             "The technology under test supports the search and retrieval of current metadata instances from its repository based on matching logical combinations of property conditions.",
                                             "https://egeria-project.org/guides/cts/repository-workbench/profiles/relationship-search/#relationship-condition-search",
                                             RepositoryConformanceProfile.RELATIONSHIP_SEARCH),

    /**
     * The technology under test supports the use of regular expressions within match properties to search for entity instances.
     */
    ENTITY_ADVANCED_PROPERTY_SEARCH        (49, "Advanced property search",
                                            "The technology under test supports the use of regular expressions within match properties to search for entity instances.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/entity-advanced-search/#advanced-property-search",
                                            RepositoryConformanceProfile.ENTITY_ADVANCED_SEARCH),

    /**
     * The technology under test supports the use of regular expressions within value search criteria to search for entity instances.
     */
    ENTITY_ADVANCED_VALUE_SEARCH           (50, "Advanced value search",
                                            "The technology under test supports the use of regular expressions within value search criteria to search for entity instances.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/entity-advanced-search/#advanced-value-search",
                                            RepositoryConformanceProfile.ENTITY_ADVANCED_SEARCH),

    /**
     * The technology under test supports the use of regular expressions within match properties to search for relationship instances.
     */
    RELATIONSHIP_ADVANCED_PROPERTY_SEARCH  (51, "Relationship advanced property search",
                                            "The technology under test supports the use of regular expressions within match properties to search for relationship instances.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/relationship-advanced-search/#advanced-property-search",
                                            RepositoryConformanceProfile.RELATIONSHIP_ADVANCED_SEARCH),

    /**
     * The technology under test supports the use of regular expressions within value search criteria to search for relationship instances.
     */
    RELATIONSHIP_ADVANCED_VALUE_SEARCH     (52, "Relationship advanced value search",
                                            "The technology under test supports the use of regular expressions within value search criteria to search for relationship instances.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/relationship-advanced-search/#advanced-value-search",
                                            RepositoryConformanceProfile.RELATIONSHIP_ADVANCED_SEARCH),

    /**
     * The technology under test supports the command to retrieve stored versions of an entity.
     */
    GET_ENTITY_VERSIONS                    (53, "Get entity versions",
                                            "The technology under test supports the command to retrieve stored versions of an entity.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/instance-versions/#get-entity-versions",
                                            RepositoryConformanceProfile.INSTANCE_VERSIONS),

    /**
     * The technology under test supports the command to retrieve stored versions of a relationship.
     */
    GET_RELATIONSHIP_VERSIONS              (54, "Get relationship versions",
                                            "The technology under test supports the command to retrieve stored versions of a relationship.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/instance-versions/#get-relationship-versions",
                                            RepositoryConformanceProfile.INSTANCE_VERSIONS),

    /**
     * The technology under test supports the command to create external entities and retrieve them with the correct provenance.
     */
    STORE_EXTERNAL_ENTITIES               (55, "Store external entities",
                                            "The technology under test supports the command to create external entities and retrieve them with the correct provenance.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/external-instances/#store-external-entities",
                                            RepositoryConformanceProfile.EXTERNAL_INSTANCES),

    /**
     * The technology under test supports the command to create external relationships and retrieve them with the correct provenance.
     */
    STORE_EXTERNAL_RELATIONSHIPS          (56, "Store external relationships",
                                           "The technology under test supports the command to create external relationships and retrieve them with the correct provenance.",
                                           "https://egeria-project.org/guides/cts/repository-workbench/profiles/external-instances/#store-external-relationships",
                                           RepositoryConformanceProfile.EXTERNAL_INSTANCES),

    /**
     * The technology under test supports the command to create external classifications and retrieve them with the correct provenance.
     */
    STORE_EXTERNAL_CLASSIFICATIONS        (57, "Store external classifications",
                                           "The technology under test supports the command to create external classifications and retrieve them with the correct provenance.",
                                           "https://egeria-project.org/guides/cts/repository-workbench/profiles/external-instances/#store-external-classifications",
                                           RepositoryConformanceProfile.EXTERNAL_INSTANCES),

    /**
     * The technology under test returns each version of an entity - its creation, updates, soft-delete and restore - as a change.
     */
    GET_ENTITY_CHANGES                     (58, "Get entity changes",
                                            "The technology under test returns each version of an entity - its creation, updates, soft-delete and restore - as a change.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/instance-changes/#get-entity-changes",
                                            RepositoryConformanceProfile.INSTANCE_CHANGES),

    /**
     * The technology under test returns each version of a classification as a change that identifies the entity it is attached to.
     */
    GET_CLASSIFICATION_CHANGES             (59, "Get classification changes",
                                            "The technology under test returns each version of a classification as a change that identifies the entity it is attached to.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/instance-changes/#get-classification-changes",
                                            RepositoryConformanceProfile.INSTANCE_CHANGES),

    /**
     * The technology under test returns each version of a relationship as a change that identifies the entities at its ends.
     */
    GET_RELATIONSHIP_CHANGES               (60, "Get relationship changes",
                                            "The technology under test returns each version of a relationship as a change that identifies the entities at its ends.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/instance-changes/#get-relationship-changes",
                                            RepositoryConformanceProfile.INSTANCE_CHANGES),

    /**
     * The technology under test returns changes oldest first with a watermark for the next request, so that no change is missed or repeated.
     */
    FOLLOW_CHANGES_BY_WATERMARK            (61, "Follow changes by watermark",
                                            "The technology under test returns changes oldest first with a watermark for the next request, so that no change is missed or repeated.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/instance-changes/#follow-changes-by-watermark",
                                            RepositoryConformanceProfile.INSTANCE_CHANGES),

    /**
     * The technology under test returns no changes for an instance that has been purged.
     */
    PURGE_REMOVES_CHANGES                  (62, "Purge removes changes",
                                            "The technology under test returns no changes for an instance that has been purged.",
                                            "https://egeria-project.org/guides/cts/repository-workbench/profiles/instance-changes/#purge-removes-changes",
                                            RepositoryConformanceProfile.INSTANCE_CHANGES);

    private final int                          ordinal;
    private final String                       name;
    private final String                       description;
    private final String                       documentationURL;
    private final RepositoryConformanceProfile profile;

    /**
     * Default constructor sets up the values for this enum instance.
     *
     * @param ordinal int identifier for the enum, used for indexing arrays etc. with the enum.
     * @param name String name for the enum, used for message content.
     * @param description String default description for the enum, used when there is no natural
     *                             language resource bundle available.
     * @param documentationURL link to more information
     * @param profile parent profile
     */
    RepositoryConformanceProfileRequirement(int                           ordinal,
                                            String                        name,
                                            String                        description,
                                            String                        documentationURL,
                                            RepositoryConformanceProfile  profile)
    {
        this.ordinal = ordinal;
        this.name = name;
        this.description = description;
        this.documentationURL = documentationURL;
        this.profile = profile;
    }

    /**
     * Return the identifier for the enum, used for indexing arrays etc. with the enum.
     *
     * @return int identifier
     */
    public int getOrdinal()
    {
        return ordinal;
    }

    /**
     * Return the name for the enum, used for message content.
     *
     * @return String name
     */
    public String getName()
    {
        return name;
    }

    /**
     * Return the default description for the enum, used when there is no natural
     * language resource bundle available.
     *
     * @return String default description
     */
    public String getDescription()
    {
        return description;
    }

    /**
     * Return the URL to link to more documentation about this profile.
     *
     * @return url
     */
    public String getDocumentationURL()
    {
        return documentationURL;
    }

    /**
     * Return the profile that this requirement belongs to.
     *
     * @return priority enum
     */
    public RepositoryConformanceProfile getProfile()
    {
        return profile;
    }

    /**
     * Return the profile identifier that this requirement belongs to.
     *
     * @return profile id
     */
    public Integer getProfileId()
    {
        return profile.getProfileId();
    }

    /**
     * Return the requirement identifier as an Integer.
     *
     * @return requirement id
     */
    public Integer getRequirementId()
    {
        return ordinal;
    }

    /**
     * toString() JSON-style
     *
     * @return string description
     */
    @Override
    public String toString()
    {
        return "RepositoryConformanceProfileRequirement{" +
                "ordinal=" + ordinal +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                ", documentationURL='" + documentationURL + '\'' +
                ", profile=" + profile +
                ", profileId=" + getProfileId() +
                ", requirementId=" + getRequirementId() +
                '}';
    }
}
