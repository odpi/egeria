<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the ODPi Egeria project. -->

# The Basic Files Integration Connectors

The basic files integration connectors monitor changes in a file directory (folder) and update the open metadata
repository/repositories to reflect the changes to both the files and folders underneath it.

## Data Files Monitor Integration Connector

The **DataFilesMonitorIntegrationConnector** maintains a DataFile asset for each file in the directory (or any subdirectory).
When a new file is created, a new DataFile asset is created.  If a file is modified, the lastModified property
of the corresponding DataFile asset is updated.  When a file is deleted, its corresponding DataFile asset is removed,
once its [absence is confirmed](#missing-files-and-directories).

Specifically:

- A [`DataFile`](https://egeria-project.org/types/2/0220-files-and-folders/#datafile) asset is created and then maintained for each file in the folder (or any sub-folder).
- When a new file is created, a new `DataFile` asset is created.
- If a file is modified, the `lastModified` property of the corresponding `DataFile` asset is updated.
- When a file is deleted, its corresponding `DataFile` asset is either:
    - Archived: this means the asset is no longer returned on standard metadata searches, but it is still visible in [lineage graphs](https://egeria-project.org/concepts/lineage). This is the default behavior.
    - Deleted: this means that all metadata associated with the data file is removed. Only use this option if lineage is not important for these file.
- A [`FileFolder`](https://egeria-project.org/types/2/0220-files-and-folders) metadata asset for the monitored folder is created when the first file is catalogued, if it does not already exist.
- A `FileFolder` asset is created for each directory beneath the monitored folder that holds a file, and for the directories between them.  It is archived or deleted when the directory is removed.

![Figure 1](docs/data-files-monitor-integration-connector.png)
> **Figure 1:** Operation of the data files monitor integration connector

This connector runs in the [integration daemon](https://egeria-project.org/concepts/integration-daemon).

### Governance zones and parent folders for new files

A new file is visible to the people who can see the folder that it sits in.  The connector does this by
giving the new `DataFile` asset the [governance zones](https://egeria-project.org/features/governance-zoning/overview)
of the nearest catalogued folder above the file:

- The connector looks for the folder for the directory that holds the file.  If that directory is not
  catalogued, it looks at the directory above, and so on up the directory tree.  The folder that is the
  connector's catalog target is the folder for the directory being monitored.  Other folders are found by
  their `pathName`.
- If the folder has governance zones, the new file is given exactly those zones.
- A directory beneath the monitored directory that is not yet catalogued is catalogued first, as a
  `FileFolder` with the zones of the folder above it.  For example, when a job writes
  `results/postproc_attempt=02/summary.csv` beneath the restricted `results` folder, the connector creates a
  folder for `postproc_attempt=02` in the zones of `results`, and then the file in the zones of that new
  folder.  Directories that hold no files are not catalogued.
- If there is no catalogued folder above the file, or the nearest one has no zones, the new file is given the
  zones from the connector's `fallbackZones` configuration property.  This is a comma-separated list of zone
  names.  It may be set on the connector, or on a catalog target.  It is not used when the folder has zones.
- If neither supplies any zones, none are requested.

The zones are part of the request that creates the asset, so there is no time when the file is catalogued but
not yet in its zones.  The audit log messages `BASIC-FILES-INTEGRATION-CONNECTORS-0027` and `-0028` record
which zones were used and where they came from.

Points to note:

- The metadata access store adds the `defaultZones` from the connector's user account in the user directory
  to the zones on any request to create an element.  Leave these unset for the connector's userId if new files
  are to have only the zones of their folder.
- The connector's userId must be able to see the folder, and must be allowed to create elements in its zones.
  A folder that the connector is not able to see is treated as if it is not catalogued.
- If more than one folder is catalogued with the same `pathName`, the file is not catalogued and the error is
  logged.  The connector does not guess which zones to use.
- The zones are set when the file is catalogued.  Changing the zones of a folder later does not change the
  zones of the files that are already catalogued.
- The same rule applies to the `FileFolder` asset that the connector creates for a monitored directory that is
  not yet catalogued.  The connector does not catalogue the directories above the monitored directory.

Each new file is linked to the folder for the directory that holds it with a
[`NestedFile`](https://egeria-project.org/types/2/0220-files-and-folders) relationship, and each new folder is
linked to its parent folder with `FolderHierarchy`.  (If the monitored directory itself has no folder, the
files directly in it are not linked.)  Each time the connector refreshes, it follows these links from the
monitored folder and checks that every file and directory still exists.  It archives (or deletes) the asset
for any that has gone.  The audit log messages `BASIC-FILES-INTEGRATION-CONNECTORS-0029` to `-0031` record
the links, and the folders created and removed.


### Missing files and directories

One absence is not reliable evidence that a file has gone.  A network mount that is briefly unavailable looks
exactly like a deleted directory, and removing the catalog entries for everything in it would lose their
governance metadata.  So the connector removes a catalog entry only when two successive refreshes find its file missing:

- The first refresh that finds a catalogued file, directory or compound asset missing keeps the catalog entry and
  reports the absence.  The report is a `RequestForActionAnnotation` with the annotation type *Missing Resource*,
  in a survey report attached to the catalog entry.  A `RequestForActionTarget` relationship links the
  annotation to the catalog entry.  Its `actionProperties` hold the `pathName` and the `firstMissingTime`.
- If the next refresh also finds it missing, the catalog entry is archived or deleted as described above.
- If it is back, the report is withdrawn.
- A missing directory is reported once, on its folder, rather than once for each file in it.  When its absence is
  confirmed, the folder and the entries for its contents are removed together.  The monitored directory itself is
  reported if it is missing, but its folder is never removed by the connector.
- A file system event saying that a file was deleted is a single observation, so it is left to the refreshes.

A steward does not have to wait for the second refresh.  The *Missing Resource Resolver* governance action service
(request types `confirm-missing-resource` and `dismiss-missing-resource` in the core content pack) records the
steward's decision on the annotation: `confirmed` archives the catalog entry and the entries beneath it
straight away; `dismissed` keeps the catalog entry, and the connector leaves it alone until the file returns.

Set the `missingResourceConfirmation` configuration property to `IMMEDIATE` to remove a catalog entry the first
time its file is missing (including when the file system reports the deletion), without a report.  The default is `SECOND_ABSENCE`.

The audit log messages `BASIC-FILES-INTEGRATION-CONNECTORS-0038` to `-0040` record a missing resource being
reported, a report being withdrawn and the removal of a directory whose absence is confirmed.

### Content relevance

The connector attaches a `ContentRelevance` classification to the files that it recognizes as clutter - scratch
files, logs, checkpoints, backups and the like - so that queries can leave them out using the
`skipContentRelevanceClasses` query option (the response counts what was left out in `hiddenElementCounts`).

- The rules are the valid metadata values for the property name `contentRelevanceRule`.  A starter set is
  supplied in the Files Content Pack (see `ContentRelevanceRule` in the Open Metadata Framework).  Each rule has
  a `relevanceClass`, a `confidence` and one or both of `fileNames` and `directoryNames` (comma-separated
  patterns).  The rules are used in name order and the first match wins.
- `directoryNames` is tested against the directories between the monitored directory and the file only.
- The `contentRelevanceRules` configuration property (for the connector or a catalog target) adds or replaces
  rules: one rule per line, or separated by `|`, for example
  `12-solver-scratch: relevanceClass=scratch; directoryNames=processor*; confidence=75`.
- The classification's `basis` is `contentRelevanceRule: <rule name>` and its `confidence` is the rule's.
- The classification is only added to a file that does not have one, both for new files and for files that are
  already catalogued.  A value set by a steward, or by an earlier version of the rules, is never replaced.
- A file that no rule matches is not classified.  No starter rule assigns `primary`.
- Set the `contentRelevanceAssignment` configuration property to `NONE` to turn this off.  The default is `RULES`.
  The OMArchive and secrets file monitors do not assign content relevance.

The audit log messages `BASIC-FILES-INTEGRATION-CONNECTORS-0041` to `-0044` record a rule that is not valid, rules that
could not be set up, each classification assigned and a classification that could not be added.

### Compound assets

A compound asset is a single data set that is stored as many files: an OpenFOAM case, a Zarr store, or an XDMF
file with its HDF5 data file.  The connector catalogues each one as a single `DataFileCollection` and does not
catalogue the files inside it.

- Compound assets are recognized by the `CompoundAssetDetector` from the Open Metadata Framework (OMF), which
  the Folder Survey Service also uses.  The rules are the valid metadata values for the property name
  `compoundAssetRule` (the Files Content Pack supplies 8), plus any in the connector's `compoundAssetRules`
  configuration property.  This holds one rule per line, or rules separated by `|`.  A rule with the same name
  as a stored rule replaces it.  Both configuration properties can be set for one catalog target.
- The rules are read at the start of each refresh.  If they cannot be read, the connector catalogues nothing in
  that refresh, so that the files of a compound asset are not catalogued individually by mistake.
- The data set's `qualifiedName` is `DataFileCollection::{fileSystemName}:{pathName}`, its `resourceName` is the
  path name, and its `deployedImplementationType` comes from the rule.  Its `additionalProperties` hold
  `compoundAssetRule`, `ruleType`, `foldEvidence`, `fileCount`, `directoryCount`, `totalFileSize`,
  `lastFileModificationTime` and, for a group of files, `memberFiles`.
- It is given the governance zones of the nearest catalogued folder above it, as a file is, and is linked to
  the folder for its directory with a `DataSetContent` relationship.
- On each refresh, the additional properties are updated if the files have changed, and the data set is
  archived (or deleted) if the compound asset no longer exists.
- A compound asset inside another is part of the outer one.  The monitored directory is never treated as a
  compound asset.
- Set `compoundAssetFolding` to `NONE` to catalogue every file individually.  `DataFile` assets that already
  exist for files inside a compound asset are not removed.
- The Open Metadata Archive and Secrets Store monitors do not fold compound assets.

The audit log messages `BASIC-FILES-INTEGRATION-CONNECTORS-0032` to `-0036` record the compound assets
catalogued, updated and removed, and any problem with the rules.

### OpenLineage identity

Each file, folder and compound asset that the connector catalogues records its OpenLineage identity, so that
lineage reported for the file is attached to its asset, whichever machine reports it:

- `resourceName` is the canonical path name of the file or directory (the same value as `pathName` for a file
  or folder).  This is the path name with the local mount point replaced by the canonical mount point of the
  file system, so it does not depend on where this machine mounts the files.
- `namespacePath` is the OpenLineage namespace.  The default is `file`.  Set the `openLineageNamespace`
  configuration property, for the connector or for one catalog target, if your producers report the files in
  another namespace, such as `file://hpc-store`.

Producers that report a file in this namespace with its canonical path name are matched on these two
properties.  Producers that report the path name that their own machine sees are matched through the
`fileMatching` configuration property of the Open Lineage Cataloguer.

In earlier releases, `resourceName` was the file system name, a colon and the path name, and `namespacePath`
was not set.  When the connector next meets an element that it catalogued in this way, it updates the two
properties and writes audit log message `BASIC-FILES-INTEGRATION-CONNECTORS-0037`.  No other property changes.

## Data Folder Monitor Integration Connector


The **DataFolderMonitorIntegrationConnector** maintains a DataFolder asset for the directory.  The files and directories
underneath it are assumed to be elements/records in the DataFolder asset, and so each time there is a change to the
files and directories under the monitored directory, it results in an update to the lastModified property
of the corresponding DataFolder asset.

![Figure 2](docs/data-folder-monitor-integration-connector.png)
> **Figure 2:** Operation of the data folder monitor integration connector

This connector runs in the [integration daemon](https://egeria-project.org/concepts/integration-daemon).

## Open Metadata Archive (OMARCHIVE) Files Monitor Integration Connector

The **OMArchiveFilesMonitorIntegrationConnector** monitors the changes to omarchive files in a file directory (folder)
and updates the open metadata repository/repositories to reflect the changes these files.
The connector extends the DataFilesMonitorIntegrationConnector to extract information from the archive's header to
augment the information used to catalog the file.

![Figure 3](docs/omarchive-files-monitor-integration-connector.png)
> **Figure 3:** Operation of the open metadata archive files monitor integration connector

## Secrets Store Files Monitor Integration Connector

The **SecretsStoreFilesMonitorIntegrationConnector** monitors the changes to secrets store files in a file directory (folder)
and updates the open metadata repository/repositories to reflect the changes these files.
The connector extends the DataFilesMonitorIntegrationConnector to extract information from the secrets store to
augment the information used to catalog the file.  This includes the embedded secrets collections, user accounts,
security lists, and security access controls.

## Deployment and configuration

The jar files for the basic files integration connectors are included in the main Egeria assembly.
They are 


----
* Return to [Integration Connectors module](..)

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.