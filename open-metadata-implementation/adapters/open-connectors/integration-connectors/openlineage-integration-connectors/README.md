<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the ODPi Egeria project. -->

# The Open Lineage Connectors

The [Open Lineage](https://openlineage.io) standard describes the runs of jobs, and the data sets they read and write,
as *run events*.  The connectors in this module acquire, create, process and distribute those events.  They are divided
into two groups:

- the integration connectors that are acquiring or creating the Open Lineage events (the *event receiver* and the
  *governance action publisher*);
- the integration connectors that are processing or distributing them (the *cataloguer* and the three *log stores*).

They are connected to each other by the integration daemon rather than by direct calls, which is what allows a new
source or a new destination of events to be added without changing the others.  The same layering is used for the
[Bitol connectors](../bitol-integration-connectors), which exchange data contract and data product documents.

## How the Open Lineage support is wired

The support is spread over the Open Integration Framework (OIF), the integration daemon, its clients and the view
services.  File references are relative to the repository root.

1. **Beans** - `open-metadata-implementation/frameworks/open-integration-framework/src/main/java/org/odpi/openmetadata/frameworks/integration/openlineage/`.
   `OpenLineageRunEvent` is the root; `OpenLineageFacet` is the abstract base for the facets and carries `_producer`,
   `_schemaURL` and an `additionalProperties` map for extensions.  The beans use Jackson's `PUBLIC_ONLY` visibility,
   `NON_NULL` inclusion and `ignoreUnknown`, so unknown facets are tolerated and round trip through the
   `additionalProperties`.
2. **Interfaces** - `OpenLineageEventListener` has one method that receives both the parsed bean and the raw event
   string; `OpenLineageListenerManager` registers listeners and publishes an event as a raw string or as a bean.
3. **Context manager** - `contextmanager/IntegrationContextManager` implements the listener manager for the whole
   integration daemon.  It parses the raw event with a Jackson `ObjectReader`, logs `OIF-CONNECTOR-0005` on a parse
   failure but still passes the raw string to the listeners with a null bean, and then fans the event out to every
   registered listener, catching and logging `OIF-CONNECTOR-0006` for each one so that one failing connector cannot
   stop the others receiving the event.
4. **Context** - `context/IntegrationContext` exposes `registerOpenLineageListener()` and two
   `publishOpenLineageRunEvent()` overloads to the connectors.  A connector never talks to the context manager
   directly.
5. **REST** - `IntegrationDaemonResource.publishOpenLineageEvent()` (in `integration-daemon-services-spring`) accepts a
   raw event body and publishes it into the daemon.  Above it is a chain that lets a view service reach any daemon by
   the GUID of its software server asset: the `IntegrationDaemon` client (`integration-daemon-services-client`) has
   `publishOpenLineageEvent(String)` and `publishOpenLineageEvent(OpenLineage.RunEvent)`, both posting to the same
   endpoint; `IntegrationDaemonConnector` in `egeria-system-connectors` wraps that client behind an OCF connector; and
   the **Runtime Manager** view service exposes `POST .../integration-daemons/{serverGUID}/open-lineage-events/publish-event-string`
   (raw body) and `.../publish-event` (typed body).  `RuntimeManagerRESTServices.publishOpenLineageEvent()` obtains the
   connector with `ConnectedAssetClient.getConnectorForAsset()`, checks that it is an `IntegrationDaemonConnector`,
   sets the delegating user, starts it, publishes and disconnects.  The typed path uses the official
   `io.openlineage:openlineage-java` client (`OpenLineage.RunEvent`) rather than the OIF beans; the OIF beans are only
   used inside the daemon.
6. **Connectors** - this module:
   * `OpenLineageEventReceiverIntegrationConnector` is a dynamic connector: each Kafka `Topic` catalog target becomes
     an `OpenLineageEventReceiverCatalogTargetProcessor` whose topic listener calls `publishOpenLineageRunEvent(rawEvent)`.
   * `OpenLineageCataloguerIntegrationConnector` registers as a listener and creates `Process` assets for jobs that are
     not yet catalogued.
   * `GovernanceActionOpenLineageIntegrationConnector` is the outbound direction: it listens to the Open Metadata
     OutTopic for `EngineAction` changes and publishes the run events it generates from them.
   * `PostgresOpenLineageLogStoreConnector` (in the `postgres` package), `FileBasedOpenLineageLogStoreConnector` and
     `APIBasedOpenLineageLogStoreConnector` are listeners that persist or forward every event they receive.  The
     PostgreSQL log store is the one the Lovelace OpenLineage analysis services read.
7. **Content pack** - `ContentPackDefinition.OPEN_LINEAGE_CONTENT_PACK`, `IntegrationGroupDefinition.OPEN_LINEAGE`, the
   `IntegrationConnectorDefinition` entries in that group, `OpenLineageArchiveWriter` (all in `core-content-pack`).
   The file-based log store's registration is in its own `OpenLineageFileStoreContentPack`
   (`OpenLineageFileStoreArchiveWriter`), which only the default runtime built from this repository loads - it writes
   one file per event, which soon becomes millions of files on a busy platform.  Also part of the support is the
   `logs/openlineage` directory of the platform distribution, described in
   `open-metadata-distribution/omag-server-platform/docs/logs/openlineage/README.md`.

The sections that follow describe each connector and how to configure it.

## Open Lineage Event Receiver Integration Connector

The Open Lineage Event Receiver integration connector receives open lineage events from an event topic and publishes them to the lineage integration connectors with OpenLineage listeners registered in the same integration daemon instance.

![Figure 1](docs/open-lineage-event-receiver-integration-connector.svg)
> **Figure 1:** Operation of the Open Lineage event receiver integration connector

It uses an embedded [Open Metadata Topic Connector](https://egeria-project.org/concepts/open-metadata-topic-connector) to receive events from the topic.

### Configuration

This connector runs in the [Integration Daemon](https://egeria-project.org/concepts/integration-daemon).

The connection definition to use on the [administration commands that configure the integration daemon](https://egeria-project.org/guides/admin/servers/by-server-type/configuring-an-integration-daemon) is a *VirtualConnection* with an embedded [OpenMetadataTopicConnection](https://egeria-project.org/concepts/open-metadata-topic-connector).

```json linenums="1" hl_lines="11"
{
   "connection" : 
                { 
                    "class" : "VirtualConnection",
                    "qualifiedName" : "Egeria:IntegrationConnector:Lineage:OpenLineageEventReceiver Connection",
                    "connectorType" : 
                    {
                        "class" : "ConnectorType",
                        "connectorProviderClassName" : "org.odpi.openmetadata.adapters.connectors.integration.openlineage.OpenLineageEventReceiverIntegrationProvider"
                    },
                    "embeddedConnections" : [ {{topicConnection}} ]
                }
}
```
- Add the connection for the open metadata topic connector in the `embeddedConnections` section replacing {{topicConnection}}.  This will have the topic name in the endpoint's `networkAddress`.  The example below shows the connection for the [Kafka open metadata topic connector](https://egeria-project.org/connectors/resource/kafka-open-metadata-topic-connector) which supports events from [Apache Kafka](https://kafka.apache.org/).

```json linenums="1" hl_lines="11-40"
{
   "connection" : 
                { 
                    "class" : "VirtualConnection",
                    "qualifiedName" : "Egeria:IntegrationConnector:Lineage:OpenLineageEventReceiver Connection",
                    "connectorType" : 
                    {
                        "class" : "ConnectorType",
                        "connectorProviderClassName" : "org.odpi.openmetadata.adapters.connectors.integration.openlineage.OpenLineageEventReceiverIntegrationProvider"
                    },
                    "embeddedConnections" : [
                    {
                        "class": "EmbeddedConnection",
                        "embeddedConnection" : 
                        {
                            "class": "Connection",
                            "qualifiedName": "Kafka Open Metadata Topic Connector",
                            "connectorType":
                            {
                                "class": "ConnectorType",
                                "connectorProviderClassName": "org.odpi.openmetadata.adapters.eventbus.topic.kafka.KafkaOpenMetadataTopicProvider"      
                            },
                            "endpoint":
                            {
                                "class": "Endpoint",
                                "address": {{openLineageTopicName}}
                            },
                            "configurationProperties": 
                            {
                                "producer": 
                                {
                                    "bootstrap.servers": {{kafkaEndpoint}}
                                },
                                "local.server.id": "{{localServerId}}",
                                "consumer":
                                {
                                    "bootstrap.servers": {{kafkaEndpoint}}
                                }
                            }
                        }
                    }]
                }
}
```

- Add the name of the topic in {{openLineageTopicName}}; the integration daemon's server id in {{localServerId}} and the endpoint for Apache Kafka (for example localhost:9092) in {{kafkaEndpoint}}.


## Open Lineage Cataloguer Integration Connector

The Open Lineage Cataloguer integration connector registers an OpenLineage listener with the integration daemon context and catalogues what the OpenLineage events describe: jobs become processes, and the inputs and outputs of each run are linked to the process with lineage relationships (DataFlow between assets, DataMapping whenever a table or column is at either end - with a DataFlow repeated at the level of the table's asset - and ControlFlow/ProcessHierarchy for job dependencies and parent jobs).  The lineage is attached to the elements that describe the physical landscape - the tables, topics and files catalogued by Egeria's technology connectors - and a new data asset (with its schema) is only created for a dataset that nothing else describes.  Tabular data sets and tabular data set collections (such as the data sets of digital products) are linked above the physical elements with DataSetContent.  Lineage is tagged with the information supply chains named in the run's `egeria_informationSupplyChain` or `egeria_governanceAction` facet, with one relationship for each chain.  Each lineage relationship also records, in its `derivation`, the part of the event it was derived from (for example `derived from OpenLineage columnLineage facet`), and each `DataSetContent` link records how the data set was matched (for example `matched by endpoint and table name`).  It always keeps run metrics (counts, timings, data volumes) in the `RunMetrics` classification of the processes.  Optionally it also catalogues each run as an element, captures the statistics and data quality results carried in the events as annotations in a survey report, and maintains the DataScope classification on the data assets written by the runs.  The mapping, and an assessment of what is better derived from a historical log store, is described in [docs/open-lineage-cataloguing.md](docs/open-lineage-cataloguing.md).

The beans used to parse the events (in the Open Integration Framework) follow OpenLineage spec 2-0-2 and the current versions of all the standard facets; custom facets are retained as generic facets.

![Figure 2](docs/open-lineage-cataloguer-integration-connector.svg)
> **Figure 2:** Operation of the Open Lineage cataloguer integration connector


### Configuration

This connector runs in the [Integration Daemon](https://egeria-project.org/concepts/integration-daemon).

This is its connection definition to use on the [administration commands that configure the integration daemon](https://egeria-project.org/guides/admin/servers/configuring-an-integration-daemon).

```json linenums="1" hl_lines="14"
{
   "connection" : 
                { 
                    "class" : "Connection",
                    "qualifiedName" : "Egeria:IntegrationConnector:Lineage:OpenLineageCataloguer Connection",
                    "connectorType" : 
                    {
                        "class" : "ConnectorType",
                        "connectorProviderClassName" : "org.odpi.openmetadata.adapters.connectors.integration.openlineage.OpenLineageCataloguerIntegrationProvider"
                    },
                    "configurationProperties" :
                    {
                        "catalogRuns" : "false",
                        "catalogRunLineage" : "false",
                        "catalogSchemas" : "true",
                        "captureStatistics" : "true",
                        "captureDataQuality" : "true",
                        "updateDataScope" : "true",
                        "escalateFailures" : "true",
                        "fileMatching" : "ignoreHost",
                        "fileSystemName" : "egeria-deployment",
                        "bindToCompoundAssets" : "true",
                        "parameterMaterialization" : "perParameter",
                        "runRetryFacetNames" : "",
                        "parametricSweepFacetNames" : ""
                    }
                }
}
```

The configuration properties are all optional.  The boolean properties default to `true` except `catalogRuns` and `catalogRunLineage`, which default to `false`:

| Property | Controls |
|----------|----------|
| `catalogRuns` | A `TransientEmbeddedProcess` per run, owned by the job's process (default `false`).  The run has no lineage of its own. |
| `catalogRunLineage` | A `TransientEmbeddedProcess` per run (as for `catalogRuns`) that is also linked to the datasets the run read and wrote, with the same lineage relationships that link them to the job's process (default `false`).  The lineage on the job's process is still maintained. |
| `catalogSchemas` | A `TabularSchemaType` and `TabularColumn`s from the schema facet (needed for column-level lineage). |
| `captureStatistics` | `ResourceProfileAnnotation`s from the inputStatistics, outputStatistics and dataQualityMetrics facets. |
| `captureDataQuality` | `QualityAnnotation`s from the dataQualityAssertions and test facets. |
| `updateDataScope` | The `DataScope` classification on the data assets read and written by each run. |
| `escalateFailures` | A `RequestForActionAnnotation` for each `FAIL` or `ABORT` event, in a `SurveyReport` created for the run.  It records the error message and is linked to the job's process (and to the run, if runs are catalogued) as the elements that need attention.  Runs of governance action processes are not escalated. |
| `fileMatching` | How a dataset in the `file` namespace is matched to the catalogued files, folders and data sets.  `ignoreHost` (the default) ignores the host in a `file://{host}` namespace and matches on the path name.  `fileSystem` does the same, and also maps the path name through the `localMountPoint` and `canonicalMountPoint` of each catalogued `FileSystem`, so a file is found whichever mount point its producer sees it through.  `hostName` treats the host as significant: a dataset in a `file://{host}` namespace only matches an element that records that namespace and name in its `namespacePath` and `resourceName`. |
| `fileSystemName` | The file system name used in the qualified name of a file or folder created for a dataset in the `file` namespace: `{typeName}::{fileSystemName}:{pathName}`, the same as the files integration connectors and the Files content pack templates (default `egeria-deployment`).  Give it the same value as the `fileSystemName` of the files integration connectors that catalogue the same files. |
| `bindToCompoundAssets` | What happens to a dataset in the `file` namespace that is not catalogued itself but is a file inside a compound asset (a data set stored as many files, such as a Zarr store, catalogued as one `DataFileCollection` by the Data Files Monitor).  If `true` (the default), the lineage is attached to the `DataFileCollection` whose `resourceName` is the nearest directory above the file, and the path of the file inside it is added to the `innerPaths` property of the lineage relationship (up to 100 paths for each relationship).  The `DataFileCollection` is not changed.  If `false`, a new asset is catalogued for the file. |
| `parameterMaterialization` | How the parameter values of a run (from the `executionParameters` and `egeria_parametricSweep` run facets) are recorded when runs are catalogued.  `perParameter` (the default) creates one `LiteralDataValue` for each distinct value of each parameter in a job namespace and links it to each run that used it with a `ProcessingVariable` relationship, so the runs that used a value are found from the value.  `composite` creates one `LiteralDataValue` for each run, holding all of its parameter values in `dataValueMap`.  `none` creates no data values.  The parameter values are always recorded in the run's `additionalProperties`. |
| `runRetryFacetNames` | A comma-separated list of the names of a producer's own run facets that have the same fields as Egeria's `egeria_runRetry` facet.  One of these is used when a run has no `egeria_runRetry` facet. |
| `parametricSweepFacetNames` | A comma-separated list of the names of a producer's own run facets that have the same fields as Egeria's `egeria_parametricSweep` facet.  One of these is used when a run has no `egeria_parametricSweep` facet. |

Switch the last three off for high-frequency jobs and derive the equivalent metadata from a log store instead (see the design note).

A job or dataset that is not catalogued yet is created from a catalog template.  The template is chosen through a template name built from the values in the event, such as `job:AIRFLOW:DAG` or `dataset:snowflake`.  `OpenLineageCataloguerTemplateType` defines the names and the default template for each.  The `templates` property (template name to template GUID) of a `CatalogTarget` relationship attached to the connector replaces the default for a name, or supplies a template for a name with no default.  The element that the catalog target points to is not used.  A file created for a dataset in the `file` namespace is given the open metadata type for its format, such as `CSVFile`, rather than the template's `DataFile`.  See the design note for the names and rules.

A dataset reported with a `lifecycleStateChange` of `RENAME` has its asset's names updated in place; one reported with `DROP` has its asset archived or deleted according to the connector's configured delete method.

## Governance Action Open Lineage Integration Connector

The Governance Action Open Lineage integration connector listens for governance actions executing in the open metadata ecosystem and generates open lineage events for them and publish them to any integration connector running in the same integration daemon instance.

![Figure 3](docs/governance-action-open-lineage-integration-connector.svg)
> **Figure 3:** Operation of the File-based Open Lineage log store integration connector

### Contents of the events

An event is published each time an engine action starts (`START`), completes (`COMPLETE`), fails (`FAIL`) or is found to be invalid (`ABORT`).
The names follow the [OpenLineage naming conventions](https://openlineage.io/docs/spec/naming/):

| OpenLineage | Value |
|-------------|-------|
| `job.namespace` | the `namespace` configuration property (default `GovernanceActions`) |
| `job.name` | the process step name, or `{governance engine name}::{request type}` |
| `run.runId` | the engine action's unique identifier |
| `inputs` | one dataset for each action target that is a data asset (see below), except the destinations; other action targets are not datasets |
| `outputs` | one dataset for each data asset action target whose name starts with `destination` or `output` (for example the provisioning services' `destinationFolder` and `destinationDataSet`) |
| `executionParameters` run facet | the request parameters (keyed by name), each action target (`actionTarget:{action target name}` = its qualified name), `receivedGuards` and, on completion, `completionGuards` |
| `egeria_governanceAction` run facet | Egeria's custom facet: the information supply chain (`iscQualifiedName`), engine action GUID, governance engine, request type, governance action type, process and process step.  Its schema is [EgeriaGovernanceActionRunFacet.json](../../../../frameworks/open-integration-framework/src/main/resources/openlineage/facets/1-0-0/EgeriaGovernanceActionRunFacet.json). |

Governance services that write to an action target should name it with a `destination` or `output` prefix so that it is reported as an output.

An action target's dataset namespace and name are taken from, in order of preference:

1. the asset's `namespacePath` and `resourceName`, which hold the OpenLineage namespace and name when the asset was catalogued from OpenLineage events or by a connector that follows the naming conventions (a `namespacePath` that is not shaped like an OpenLineage namespace, such as a Unity Catalog `catalog.schema` prefix, is ignored);
2. the data store's `pathName`: `s3://bucket/key` becomes namespace `s3://bucket` and name `key`, and a plain path becomes namespace `file` and the path as the name;
3. otherwise the namespace `egeria` and the asset's qualified name.  The OpenLineage cataloguer resolves these datasets back to the asset.


### Configuration

This connector runs in the [Integration Daemon](https://egeria-project.org/concepts/integration-daemon).

This is its connection definition to use on the [administration commands that configure the Lintegration daemon](https://egeria-project.org/guides/admin/servers/by-server-type/configuring-an-integration-daemon).

```json linenums="1" hl_lines="14"
{
   "connection" : 
                { 
                    "class" : "Connection",
                    "qualifiedName" : "Egeria:IntegrationConnector:Lineage:GovernanceActionOpenLineage Connection",
                    "connectorType" : 
                    {
                        "class" : "ConnectorType",
                        "connectorProviderClassName" : "org.odpi.openmetadata.adapters.connectors.integration.openlineage.GovernanceActionOpenLineageIntegrationProvider"
                    }
                }
}
```

## PostgreSQL Open Lineage Log Store Integration Connector

The PostgreSQL Open Lineage Log Store integration connector (`PostgresOpenLineageLogStoreConnector`, known in the
content pack as the *Open Lineage Postgres Publisher*) stores the open lineage events published to the integration
daemon in PostgreSQL.  Each PostgreSQL database schema linked to the connector by a `CatalogTarget` relationship
(technology type *JDBC Relational Database Schema*) receives every event.  The schema and its tables are created when
the catalog target starts if they do not exist; if that fails, each refresh tries again.

Each event is kept twice, in one transaction:

| Table | Contents |
|-------|----------|
| `ol_event` | The event exactly as it was received, as JSONB, for analysis that is not anticipated by the digest.  The key is (run_id, event_time, event_type, event_hash), so an event delivered twice - for example when a Kafka topic is replayed - is stored once, and only its first delivery updates the digest. |
| `ol_run` | One row per run: its job, status, start and end time, and the `egeria_governanceAction` facet. |
| `ol_run_dataset` | One row per run per input (`I`) or output (`O`) dataset, with the statistics reported for it. |
| `ol_assertion` | Each data quality assertion reported on an input dataset. |
| `ol_test` | Each test reported in a run's test facet. |

The digest is what the [Lovelace OpenLineage analysis services](../../lovelace-insights) read
(`OpenLineageDatabaseLogStoreReader`).  Reading a time window from it is a few indexed range scans returning one row
per run, rather than a parse of every event, so the cost of an analysis follows the number of runs, not the number
of events.  The table definitions and SQL live in `PostgresOpenLineageLogStoreSchema`, shared by the writer and the
reader.

### Configuration

This connector runs in the [Integration Daemon](https://egeria-project.org/concepts/integration-daemon) and is
registered by the OpenLineage content pack.  The schemas are attached as catalog targets; each catalog target's
connection (a JDBC resource connector) supplies the database URL and credentials, and the database user needs
permission to create the schema, or to create tables in it if the schema already exists.  The Egeria workspaces set
this up with the `store-open-lineage-events-in-postgres` notebook (the *OpenLineage Log Store* batch in the
`loading-bay/dr-egeria-inbox` of the quickstart and freshstart exchanges), using the same database user as the
PostgreSQL repository.

| Configuration property | Description |
|------------------------|-------------|
| `daysToCleanUp` | The number of days that events, and their digest, are kept.  Each refresh deletes the events, assertions and tests recorded before this many days ago, and the runs whose last event was before then (with the datasets they read and wrote).  If it is not set, nothing is deleted; zero deletes everything stored before the refresh.  The Lovelace services can only look back this far, so it should be at least as long as their analysis window. |
| `runRetryFacetNames` | A comma-separated list of the names of a producer's own run facets that have the same fields as Egeria's `egeria_runRetry` facet.  The run that a run retries, and the number of the attempt, are stored with the run so that the Lovelace run profiler can report on retries.  Use the same value as the Open Lineage Cataloguer. |
| `parametricSweepFacetNames` | A comma-separated list of the names of a producer's own run facets that have the same fields as Egeria's `egeria_parametricSweep` facet.  The sweep and design point are stored with the run.  Use the same value as the Open Lineage Cataloguer. |

!!! example "Connection configuration"
```json linenums="1"
{
   "connection" : 
                { 
                    "class" : "Connection",
                    "qualifiedName" : "Egeria:IntegrationConnector:Lineage:PostgresOpenLineageLogStore Connection",
                    "connectorType" : 
                    {
                        "class" : "ConnectorType",
                        "connectorProviderClassName" : "org.odpi.openmetadata.adapters.connectors.integration.openlineage.postgres.PostgresOpenLineageLogStoreProvider"
                    },
                    "configurationProperties" :
                    {
                        "daysToCleanUp" : 30
                    }
                }
}
```

## File-based Open Lineage Log Store Integration Connector

The File-based Open Lineage Log Store integration connector stores open lineage events to the file system, one file
per event.  It is registered by the `OpenLineageFileStoreContentPack`, which only the default runtime built from this
repository loads; elsewhere the PostgreSQL log store above is used.

![Figure 4](docs/file-based-open-lineage-log-store-integration-connector.svg)
> **Figure 4:** Operation of the File-based Open Lineage log store integration connector


### Configuration

This connector runs in the [Integration Daemon](https://egeria-project.org/concepts/integration-daemon).

This is its connection definition to use on the [administration commands that configure the integration daemon](https://egeria-project.org/guides/admin/server/configuring-an-integration-daemon/).

```json linenums="1" hl_lines="14"
{
   "connection" : 
                { 
                    "class" : "Connection",
                    "qualifiedName" : "Egeria:IntegrationConnector:Lineage:FileBasedOpenLineageLogStore Connection",
                    "connectorType" : 
                    {
                        "class" : "ConnectorType",
                        "connectorProviderClassName" : "org.odpi.openmetadata.adapters.connectors.integration.openlineage.FileBasedOpenLineageLogStoreProvider"
                    },
                    "endpoint" :
                    {
                        "class" : "Endpoint",
                        "address" : "{{folderName}}"
                    }
                }
}
```

- Replace `{{folderName}}` with the path name of the folder where the files will be located.

## API-based Open Lineage Log Store Integration Connector


The API-based Open Lineage Log Store integration connector calls an OpenLineage compliant API to store open lineage events that have been published to the integration daemon instance where this connector is running.

![Figure 5](docs/api-based-open-lineage-log-store-integration-connector.svg)
> **Figure 5:** Operation of the API-based Open Lineage log store integration connector


### Configuration

This connector runs in the [Integration Daemon](https://egeria-project.org/concepts/integration-daemon).

This is its connection definition to use on the [administration commands that configure the integration daemon](https://egeria-project.org/guides/admin/configuring-an-integration-daemon/).

!!! example "Connection configuration"
```json linenums="1" hl_lines="14"
{
   "connection" : 
                { 
                    "class" : "Connection",
                    "qualifiedName" : "Egeria:IntegrationConnector:Lineage:APIBasedOpenLineageLogStore Connection",
                    "connectorType" : 
                    {
                        "class" : "ConnectorType",
                        "connectorProviderClassName" : "org.odpi.openmetadata.adapters.connectors.integration.openlineage.APIBasedOpenLineageLogStoreProvider"
                    },
                    "endpoint" :
                    {
                        "class" : "Endpoint",
                        "address" : "{{logStoreURL}}"
                    }
                }
}
```

    - Replace `{{logStoreURL}}` with the URL of the destination API.


----
* Return to [Integration Connectors module](..)

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.