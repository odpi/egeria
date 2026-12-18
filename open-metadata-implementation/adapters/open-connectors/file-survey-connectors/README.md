<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the ODPi Egeria project 2019. -->

![Stable](../../../../images/egeria-content-status-released.png#pagewidth)

# File Survey Connectors

The file survey connectors contain the implementation of four
[survey action services](https://egeria-project.org/concepts/survey-action-service) that extract and report on files and folders.
The connectors are provided by the Egeria community.

----

Return to [open-connectors](..) module.

----

## Folder Survey Service

*FolderSurveyService* is a survey action service implementation for analysing the files nested in a folder. The depth of the survey is controlled by the analysisLevel request parameter.

    * The default value is 'TOP_LEVEL_ONLY' which produces summary statistics for the top-level directory only.
    * If it is set to 'ALL_FOLDERS' then there are statistics created for the top level directory, and all subdirectories.
    * If it set to 'TOP_LEVEL_AND_FILES' then statistics are created for the top-level directory and all files that are encountered.
    * Finally, if it is set to 'ALL_FOLDERS_AND_FILES' then statistics are created for all directories and files encountered.

### Path names

The path names in a survey report are written beneath the catalogued path name of the surveyed folder (the
`pathName` of its asset), not the place where the survey's machine mounts the files.  Surveys of the same
files run on different machines therefore record the same path names, and they match the path names of the
catalogued files.

- Set the `canonicalPathName` request parameter to use a different path name for the surveyed folder.
- If the asset has no `pathName` and the request parameter is not set, the local path names are recorded.
- Audit log message `SURVEY-ACTION-SERVICE-0020` records the mapping when the two path names differ.
- The relative paths in the compound asset, change fingerprint and path violation annotations are not affected.

### Compound assets

A compound asset is a single data set that is stored as many files: an OpenFOAM case, a Zarr store, or an XDMF file with its HDF5 data file.  The service recognizes them with the `CompoundAssetDetector` from the Open Metadata Framework (OMF), which the Data Files Monitor Integration Connector also uses.

* The rules are the valid metadata values for the property name `compoundAssetRule` (the Files Content Pack supplies 8), plus any in the `compoundAssetRules` request parameter.  This holds one rule per line, or rules separated by `|`, for example `mesh-case: ruleType=directorySignature; requiredDirectories=mesh,results; deployedImplementationType=Mesh Case`.  A rule with the same name as a stored rule replaces it.
* Each compound asset is reported in a `ResourceMeasureAnnotation` (annotation type *Compound Asset*).  Its `resourceProperties` hold the `relativePath`, `compoundAssetRule`, `ruleType`, `foldEvidence`, the counts of files and directories, the total file size and the last modification time.  The counts for each file extension are in `jsonProperties`.
* The survey goes no further into a compound asset, so a compound asset inside another is not reported.  The files inside it are added to the file count and total size of the surveyed folder but are not classified.  The folder's measurements also give `Number of compound assets` and `Number of files in compound assets`.
* Set the `compoundAssetFolding` request parameter to `NONE` to survey every file individually.

### Format metadata for compound assets

The service uses the [format extractors](#format-extractors) to read what each compound asset says about itself.

* For a compound asset that is a directory, it reads the files that an extractor recognizes in the directory and in the two levels of directory beneath it, in name order, up to 12 files.  For a group of sibling files, it reads the files in the group.
* Each file read is reported in a `ResourceMeasureAnnotation` (annotation type *Compound Asset Format Metadata*).  Its `resourceProperties` hold the `relativePath` and `compoundAssetRule` of the compound asset, the `format`, `formatVersion`, `sourceFile`, `title`, `memberCount`, `fieldCount`, `truncated` and `bytesRead`, and the properties that the file declares.  The whole description is in `jsonProperties`.
* If the file declares fields, they are listed in the `jsonProperties` of a `SchemaAnalysisAnnotation` (annotation type *Compound Asset Declared Schema*).
* The files are read on every survey, including a survey that skips the directory because it has not changed, so the annotations for an unchanged compound asset are the same each time.
* Files that are not in a compound asset are not read.  Use the File Survey Service for those.
* Set the `formatExtraction` request parameter to `NONE` to turn this off.  `formatByteBudget` sets the most bytes read from each file (default 1048576).

### Change detection

The service records a change fingerprint for the surveyed folder and for each directory in the levels beneath it (`changeDetectionDepth`, default 2).  The fingerprint of a directory is a SHA-256 hash of the names, sizes and last modified times of its files and the names and fingerprints of its directories.  The files are not opened.  It is a change detector: it is not a hash of the content of the files and it is not evidence that they are unaltered.

* Each fingerprint is recorded in a `FingerprintAnnotation` (annotation type *Change Fingerprint*) with `changeFingerprint`, `changeFingerprintAlgorithm`, the `relativePath` in `additionalProperties` and the directory's profile in `jsonProperties`.
* With `changeDetection` set to `SKIP_UNCHANGED` (the default), a directory whose fingerprint matches one from an earlier survey is not profiled again.  Its profile is taken from the earlier annotation.
* `FULL_RESCAN` profiles everything and records new fingerprints.  Use it after changing the file reference data.  `NONE` neither uses nor records fingerprints.
* When a directory is skipped, the fingerprint annotations of the directories beneath it are reported again, so two surveys of an unchanged folder report exactly the same annotations.  (The Liskov Data Sharing Hub Manager uses this to decide how often to survey.)  How much of a survey was skipped describes the survey, not the folder, so it is in audit log message `SURVEY-ACTION-SERVICE-0019` and not in an annotation.
* Nothing is skipped when `analysisLevel` asks for measurements of every folder or file.  A profile is not kept if it is larger than 40,000 characters or if it includes files that could not be read; that directory is profiled by each survey.  A profile is only used by a survey that folds with the same compound asset rules.

Audit log messages `SURVEY-ACTION-SERVICE-0017` to `-0019` record the rules in use, any rule that is not valid, and how much of the survey was skipped.

### Dormancy evidence

The measurements of a folder (annotation type *Capture File Counts*) and of a compound asset include the evidence needed to judge how long it has been dormant.  It is in the annotation's `resourceProperties` and in the `jsonProperties`:

* `lastFileModificationTime` is the modification time of the file changed most recently, in the folder or any folder beneath it.
* `oldestFileModificationTime` is the modification time of the file that has been left unchanged for the longest.
* `dormancyEvidence` is `measured` when both times were read from the file system.  It is `notEstablished` when the file system did not supply modification times, or there are no files to measure.  Then neither time is reported.
* A time is never invented.  Some file systems, particularly network and object stores, return zero (1 January 1970) for a modification time they do not have.  Such a time is ignored rather than reported, and the time of the survey is never used in its place - the first would make the folder look decades old and the second would make it look freshly changed.
* The evidence does not include a count of the days since the last change.  That would be different in every survey, and two surveys of an unchanged folder report exactly the same annotations (see [change detection](#change-detection)).  Work it out from `lastFileModificationTime` when it is needed.
* A folder profile kept by an earlier release does not hold the oldest time, so the first survey after an upgrade profiles every directory again.

The File Survey Service reports `dormancyEvidence` for a single file in the same way, alongside its `lastModifiedTime`.

### Directory layout standards

The service also analyses the layout of the files and directories beneath the folder.  This is controlled by the `layoutAnalysis` request parameter:

* `VALIDATE` (the default) checks the folder against its layout standard, if it has one.
* `VALIDATE_OR_PROPOSE` also proposes a layout for a folder that has none.
* `NONE` turns the analysis off.

A layout standard is a governance definition (typically a `LayoutStandardRule`) that the folder is linked to with `GovernedBy`, and that is linked to one or more `DataFolderLayoutSpecification` elements with `DataFolderLayoutDefinition`.  Every specification of every governance definition that governs the folder is checked.  The folders catalogued beneath it (linked with `FolderHierarchy`) are checked against their own layout standards in the same way.

A specification declares its `PathSegmentSpecification` elements with `PathGrammar`.  Each has a `segmentType` (`directory` or `file`) and a `namePattern`: literal text, `{name}` for any text, or `{name:regex}`.  A token may instead be described by a `DataField`, linked with `PathSegmentToken`; the `DataClass` of the data field supplies the patterns and values that the token may take.  A specification that is linked to another with `DataFolderLayoutExtension` adds to it.

The rules for a directory are relationships from the specification (for the governed directory itself) or from the directory's path segment specification (for a directory nested in it) to the segments found there:

* `AllowedPathSegment` - the directory may contain files or directories that match the segment.  A directory with at least one allowed segment is *closed*: anything else in it is a violation.  A directory with none is *open*.  Only one file or directory may match the segment if `multiple` is false.
* `RequiredPathSegment` - the directory must contain a match for the segment.  `forEachTokens` asks for one for each combination of token values found, `whenPresent` and `whenAbsent` make the requirement conditional.
* `UncheckedPathSegment` - matching files and directories in a closed directory are counted but not checked.

A path segment with a `tokenSeparator` describes a name that is an ordered list of tokens, such as `sub-01_ses-02_task-rest_bold.nii.gz`.  Each `PathSegmentToken` gives the `tokenKey` of a token, whether it is `optional`, and the values of another token for which it applies (`whenTokenName`, `whenValues`) or is required (`requiredWhenTokenName`, `requiredWhenValues`).

A file path segment linked to a `DataStructure` with `PathSegmentContent` has its content checked: the survey opens each matching JSON file of up to 1 MB and looks for the top-level field named by each member `DataField`.  A field is required if its `isNullable` is false or its `minimumLength` is more than zero, and its value must match the `dataPatterns` or `valueList` of its data class.  Files in other formats are not opened.

The `label` of each rule relationship is its rule identifier.  It is reported with each violation.

The DirectorySchemaType that may be attached to a folder is not a layout standard.  It records the path names that the [Data Files Monitor](../integration-connectors/files-integration-connectors) found, linked to the path segment specifications that they match.

* The result is a `DirectoryStructureAnnotation` (annotation type *Directory Layout Conformance*) with the `conformanceScore`, the layout as a template in `expression`, and the violations in `jsonProperties`.  The violation types are `MISSING_REQUIRED`, `UNEXPECTED_FILE`, `UNEXPECTED_DIRECTORY`, `MISNAMED`, `TOO_MANY`, `MISSING_CONTENT_FIELD`, `INVALID_CONTENT_VALUE` and `UNREADABLE_CONTENT`.  A file or directory is `MISNAMED` when its name has the fixed text of a segment but a token value that is not valid.
* If the `enforcementMode` of the governance definition is not `advisory`, the service also creates a `PathViolationAnnotation` for each violation, up to `maxPathViolations` (default 100).  Its annotation type names the kind of violation: *Missing Required Path*, *Unexpected File*, *Unexpected Directory*, *Misnamed Path*, *Too Many Path Matches*, *Missing File Field*, *Invalid File Field* or *Unreadable File Content*.  Its annotation subject is the path name of the offending file or directory (with the expected pattern for a missing one, and the description of the field for a field that is missing or not valid), so the same violation found by a later survey updates the same annotation.  Each is a request for action whose target is the surveyed folder.
* A proposal is a `DirectoryStructureAnnotation` (*Proposed Directory Layout*) with the `proposedTemplate` and the `homogeneity`: the percentage of sibling directories that share the proposed structure.  The outliers are listed in `jsonProperties`.

`DirectoryLayout.fromTemplate()` reads a layout from a template with one path per line, and `DirectoryLayoutCataloguer` stores a layout in open metadata as a `DataFolderLayoutSpecification` with its path segment specifications and rules.  The classes that read a specification and match a directory against it (`FolderLayoutReader` and `FolderLayoutValidator`) are in the Open Metadata Framework, in the `folderlayout` package, so that other connectors can use them.

### Adopt Directory Layout Governance Action Service

*AdoptDirectoryLayoutGovernanceActionConnector* is a governance action service (not a survey action service) that turns a proposed layout into the layout standard for a folder.  It is in this module because it shares the layout classes with the folder survey.  The Files content pack registers it with the *FileGovernance* engine as the `adopt-directory-layout` request type.

* The action target is the `FileFolder` (its most recent proposal is used) or the `DirectoryStructureAnnotation` that holds the proposal.
* Request parameters: `enforcementMode` (`enforced` or `advisory`, which is the default), `versionIdentifier` (default `1.0`), `minimumHomogeneity` (default 0) and `layoutTemplate` (a layout to use in place of the proposal).
* More than one version of a layout can be in use at one time, so the version identifier is part of the qualified name of the specification (`DataFolderLayoutSpecification::<folder>::<versionIdentifier>`) and of each of its path segments (the specification's qualified name followed by `::` and the path).
* Guards: `layout-adopted`, `no-proposed-layout`, `homogeneity-too-low`, `layout-already-defined`, `invalid-request-parameter`, `invalid-action-target-type` and `no-targets-detected`.
* The service creates a `DataFolderLayoutSpecification` from the layout and a `LayoutStandardRule` with the enforcement mode.  The rule is linked to the specification with `DataFolderLayoutDefinition` and to the folder with `GovernedBy`.
* Produced action targets: `directoryLayout` (the new `DataFolderLayoutSpecification`) and `layoutStandardRule` (the new rule).
* A folder that already has a layout standard is not changed.

![Architecture](docs/folder-survey-action-service.png)
> Figure 1: Folder Survey Service

![Report Structure](docs/folder-survey-action-survey-report.png)
> Figure 2: report structure for Folder Survey Service

## File Survey Service

*File Survey Service* extracts properties about a file.  It then maps these properties to Egeria's file reference data to enable summary statistics to be calculated.

![Architecture](docs/any-file-survey-action-service.png)
> Figure 3: File Survey Service

![Report Structure](docs/any-file-survey-action-survey-report.png)
> Figure 4: report structure for File Survey Service

If the file is a manifest, or is in a scientific format that describes itself, the service also uses a [format extractor](#format-extractors) to report what the file says.

* The description is in a `ResourceMeasureAnnotation` (annotation type *Format Metadata*).
* If the file declares fields, they are in a `SchemaAnalysisAnnotation` (annotation type *Declared Schema*).
* Set the `formatExtraction` request parameter to `NONE` to turn this off.  `formatByteBudget` sets the most bytes read from the file (default 1048576).

## Sealing and seal verification

Both the Folder Survey Service and the File Survey Service can seal content, and both verify the sealed content
that they cover.  The code is in the `seal` package: `ContentSeal` creates and checks manifests, and
`SealProcessor` drives it for a survey.

**Sealing** happens when the `sealAction` request parameter is `SEAL` (the `seal-folder` and `seal-file` request
types in the Files Content Pack set this).

- Every regular file in the directory, and the directories beneath it, is read.  Symbolic links are not followed
  and are not members.
- The manifest is written to `<sealManifestDirectory>/<elementGUID>-<yyyyMMddTHHmmssZ>.seal.json`.  The default
  directory is `seals` beneath the working directory of the engine host.  The manifest is never written inside
  the sealed content, and never over an existing file.
- The catalog entry is given the `Sealed` classification with the manifest's path, its SHA-256 hash and a
  status of `INTACT`.
- `sealElementGUID` (folder survey) seals a catalogued element beneath the surveyed directory instead.  Its
  `pathName` (or `resourceName`, for a compound asset) must be beneath the path name of the surveyed directory.
- Content that is already sealed is not sealed again: it is given a `FULL` verification.
- Content with no files, content that can not be read, and a manifest directory inside the content are refused
  (`SURVEY-ACTION-SERVICE-0022`).

**Verification** happens in every survey unless `sealVerification` is `NONE`.

- The surveyed asset is verified if it is sealed.  The folder survey also verifies every `Asset` with the
  `Sealed` classification whose path name is beneath the surveyed directory.
- `QUICK` (default) compares member names, sizes and last modified times.  `FULL` compares names, sizes and
  content hashes.  Both report files that have been added, and both check the manifest against the
  `manifestFingerprint` first.
- The `Sealed` classification is updated with `sealStatus`, `lastVerifiedTime`, `lastVerifiedBy` and
  `verificationLevel`.
- A `ResourceMeasureAnnotation` (annotation type *Seal Verification*) is added for each seal, associated with
  the sealed element.
- If the status is not `INTACT`, a `RequestForAction` (annotation type *Broken Seal*) is added in the
  *Produce Actions* step, with a `RequestForActionTarget` relationship named `sealedElement` to the sealed
  element.  Its `actionProperties` include `severity=high` and `findingType=integrity`; its `jsonProperties`
  name up to 100 members of each kind.

| Status | When |
|---|---|
| `INTACT` | Every member matches. |
| `CHANGED` | A member differs, a file was added, or the manifest's hash is not the one recorded. |
| `MISSING_MEMBERS` | A member is not there (reported in preference to `CHANGED`). |
| `NOT_VERIFIED` | The manifest, or (full verification) a member, can not be read. |

The audit log messages `SURVEY-ACTION-SERVICE-0021` to `-0028` record sealing and each verification.

## Format extractors

A format extractor reads the description that a file carries about the data: a manifest, or the header of a scientific file.  It reads only the manifest or header, up to the byte budget, and never the data.  The extractors are in the `extractors.format` package and are used by the File Survey Service and the Folder Survey Service.  They need no extra libraries.

| Format | Files recognized | What is reported |
|---|---|---|
| RO-Crate | `ro-crate-metadata.json` | Name, description, license, author, publisher and keywords of the root data set; its parts; the number of entities of each type. |
| Frictionless Data Package | `datapackage.json` | Title, version and licenses; each resource; the fields of each table schema. |
| DVC | `dvc.yaml`, `dvc.lock`, `*.dvc` | Each stage with its command, dependencies, outputs, metrics and parameters. |
| Kedro Data Catalog | `catalog*.yml`, `catalog*.yaml` | Each data set with its type and location. |
| CDISC Define-XML | `define*.xml` | Study, standard, each data set and its variables. |
| Zarr | `.zgroup`, `.zarray`, `.zattrs`, `.zmetadata`, `zarr.json` | Format version, attributes, and each array with its data type, shape and compressor.  Any one of the files describes the whole store. |
| HDF5 | `.h5`, `.hdf5`, `.hdf`, `.he5`, `.nc`, `.nc4`, `.cgns`, `.med`, `.h5m` | Each group; each data set with its datatype and shape; the simple attributes. |
| XDMF | `.xdmf`, `.xmf` | Each grid with its topology, geometry and attributes; the data files it names. |
| STEP | `.step`, `.stp`, `.p21` | `FILE_DESCRIPTION`, `FILE_NAME` and `FILE_SCHEMA` from the header, and the application protocol (such as AP242) that the schema names. |
| OpenFOAM Dictionary | `controlDict`, `fvSchemes`, `fvSolution`, `blockMeshDict`, `decomposeParDict` and the property files | The `FoamFile` header, the top-level settings and the settings in each sub-dictionary. |
| CalculiX Input Deck | `.inp` | Heading, the number of times each keyword is used, materials, element types, analysis procedures and included files. |
| KPI Values | `kpis.json`, `kpi.json`, `*.kpis.json`, `*.kpi.json` | Each named value, with its unit if the file gives one. |

* A file is matched by its name, then by its content.  A file with a matching name that is not in the format is ignored.
* A file that cannot be read, or is malformed, is reported with a note that says why.  The survey does not fail.
* If the byte budget is used up, the description holds what was read so far, `truncated` is `true` and a note says so.
* The HDF5 extractor is written in Java from the HDF5 file format specification.  It reads superblock versions 0 to 3, both versions of object header, groups held as symbol tables and groups whose links are in the object header.  It does not read groups or attributes held in a fractal heap (dense storage); it reports them in a note.
* The lists in a description are bounded: 200 members, 400 fields and 120 properties are listed, and the counts give the totals.
* The KPI Values extractor reads the few named results that a simulation run, experiment or pipeline writes beside its data.  A value may be given directly (`"maxShear": 12.2`), as an object with a value and a unit (`"maxShear": {"value": 12.2, "unit": "Pa"}`), or in a list of objects that each have a name, a value and a unit.  A value nested in other objects is named with the path to it (`inlet.pressure`).  The first 50 values are reported.
* A measured value is reported in the resource properties as `value.NAME`, and its unit as `unit.NAME`.  The [ODCS Contract Evaluator](../integration-connectors/bitol-integration-connectors/README.md#odcs-contract-evaluator-governance-action-service) reads these properties to check an asset against its data contract, without opening the file again.

## CSV File Survey Service

*CSV File Survey* analyses the internals of a CSV file to determine the schema (column structure) and to profile the data in each column.
![Architecture](docs/csv-file-survey-action-service.png)
> Figure 5: CSV File Survey Service

![Report Structure](docs/csv-file-survey-action-survey-report.png)
> Figure 6: report structure for CSV File Survey Service

## Parquet File Survey Service

*Parquet File Survey* analyses the footer of an [Apache Parquet](https://parquet.apache.org/) file to determine the
schema (column structure) and to profile the data in each column.  It uses the
[Parquet File Connector](../data-store-connectors/file-connectors/parquet-file-connector) to read the file.

The schema, the measurements and the range of values in each column come from the file's footer.  This part of the survey
takes the same time whatever the size of the file, and it works with all versions of the Parquet format, whichever
encodings and compression algorithms are used.  The last step of the survey also reads the values in the file,
to count how many times each value occurs.  This relies on the DuckDB JDBC driver, which is included in the OMAG Server Platform.

The survey has four analysis steps.  The `finalAnalysisStep` request parameter is used to stop the survey early.

| Analysis Step | Annotation | Attached to | Description |
|---------------|------------|-------------|-------------|
| Check Asset | | | Check that the asset is a `ParquetFile` and that it has a connection to the Parquet File Connector. |
| Measure Resource | *Extract File Properties* | Asset | The properties of the file that are visible through the file system - this is the same annotation that the File Survey Service produces. |
| Measure Resource | *Extract Parquet File Properties* | Asset | The characteristics of the Parquet file: the number of rows, row groups and columns; the compressed and uncompressed size of the data; the software that wrote the file; and the features of the Parquet format that the file uses (declared format version, data page versions, encodings, compression algorithms and the style of type annotation).  These show what a reader needs to support in order to read the file. |
| Schema Extraction | *Extract Schema From Footer* | Schema type | The number of columns and their names.  In addition, a `TabularColumn` is attached to the asset's schema type for each top-level column in the file.  It records the column's name, position, data type and whether it is nullable.  A column that contains nested data is described using `array`, `map` and `struct` in its data type.  If the asset already has a schema, the columns are matched by name: matching columns are updated, new columns are added and the columns that are no longer in the file are archived. |
| Profile Data | *Profile Column From Statistics* | Column | One annotation for each column that holds values (so there are several for a column that contains nested data).  It records the smallest and largest values, the number of values, nulls and (if the writer recorded it) distinct values, the compressed and uncompressed size, and how the values are stored.  These are calculated by combining the statistics that the writer saved for each row group.  In addition, the values of each top-level column that holds a single value are read, and how many times each value occurs is recorded if there are no more than 100 different values.  This is intended for columns that hold codes or categories. |

The profile of a column is only as good as the statistics that the writer of the file chose to save.
The smallest and largest values are omitted if they are missing from any of the row groups,
or if they were written by an older writer for a type of column where the values are known to be unreliable.

The counts of each value need the DuckDB JDBC driver.  If it is not available, the survey logs
message `SURVEY-ACTION-SERVICE-0007` and completes without them.  Stopping the survey at an earlier step, using
`finalAnalysisStep`, avoids reading the values in a very large file.

The survey fails with message `PARQUET-FILE-CONNECTOR-400-001` if the file is not a Parquet file.

----
----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.