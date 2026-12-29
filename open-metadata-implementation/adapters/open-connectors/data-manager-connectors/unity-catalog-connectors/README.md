<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the Egeria project. -->


# Unity Catalog Connectors

[Unity Catalog](https://www.unitycatalog.io/) is a data manager catalog that governs access to data.  It is typically managing data from data lakes and lakehouses where much of the data is in a parquet format, with a table abstraction over the top.  Unity catalog also supports folders of files (called Volumes), functions and registered machine learning models, each with one or more versions.  Unity catalog is able to provide access to the data in its catalogs, and run the functions.
The connectors in this module support interaction with the open source unity catalog.  

See [https://github.com/unitycatalog/unitycatalog](https://github.com/unitycatalog/unitycatalog).  For information on how Unity Catalog manages registered models and their versions, see [https://unitycatalog.io/docs/how-to/manage-models/](https://unitycatalog.io/docs/how-to/manage-models/).

Unity Catalog is an operational metadata catalog that supports controlled access to data managed through a data 
platform.  It provides metadata to describe the organization of the data.  This can be used to overlay a security model to control access.

These connectors form the core implementations for Egeria's [*Leveraging your Unity Catalog Estate* solution](https://egeria-project.org/egeria-solutions/leveraging-unity-catalog/overview/).

## OSS Unity Catalog Resource Connector

The *OSS Unity Catalog resource connector* provides a client wrapper to the Open Source version of Unity Catalog.  It aims to provide a buffer to the integration connector and the survey service to protect them from changes to the unity catalog API (which are expected).

![Connector Operation](docs/resource-connector.svg)

## OSS Unity Catalog Server Survey Service

The Server Survey Service extracts information about the catalogs, schemas, tables, functions, volumes, registered models and model versions managed within an OSS Unity Catalog Server.

![Connector Operation](docs/server-survey-service.svg)

## OSS Unity Catalog Inside Catalog Survey Service

The Catalog Survey Service extracts information about the schemas, tables, functions, volumes, registered models and model versions managed in a specific catalog within an OSS Unity Catalog Server.

![Connector Operation](docs/catalog-survey-service.svg)


## OSS Unity Catalog Schema Survey Service

The Schema Survey Service extracts information about the tables, functions, volumes, registered models and model versions managed in a specific schema within an OSS Unity Catalog Server.

![Connector Operation](docs/schema-survey-service.svg)

## OSS Unity Catalog Inside Volume Survey Service

The Volume Survey Service surveys the files in a Unity Catalog volume.  It uses the
[Folder Survey Service](../../file-survey-connectors) to survey the directory that holds the volume's files.

# OSS Unity Catalog (UC) Server Synchronizing Connector

The *Unity Catalog OSS Synchronization Connector* is an [integration connector](https://egeria-project.org/concepts/integration-connector) that exchanges metadata between the open-source version of Unity Catalog and the Open Metadata Ecosystem.

Its work is scoped by the metadata collection that represents Unity Catalog.  This is identified by the *metadataSourceQualifiedName* property in the connector's configuration.
It performs two passes each time it is called.

![Connector Operation](docs/sync-server-connector.svg)

## OSS Unity Catalog (UC) Inside a Catalog Synchronizing Connector

The Unity Catalog Inside Catalog Synchronizer Connector is an [integration connector](https://egeria-project.org/concepts/integration-connector) that synchronizes metadata between catalogs in Unity Catalog and the open metadata ecosystem.  If an element originates in Unity Catalog, the copy in open metadata is kept in sync with the unity catalog version and vice versa.

![Connector Operation](docs/sync-catalog-connector.svg)

### Column data types

The data type is recorded in the *dataType* property of the column's [*TypeEmbeddedAttribute*](https://egeria-project.org/types/5/0505-Schema-Attributes) classification.  It is the canonical name from the Open Metadata Framework's `DataType` enumeration, so the same kind of column has the same data type wherever it came from.  The original type name is kept in the *nativeDataType* additional property of the classification.  The same mapping is used for the parameters of functions.

| Unity Catalog type | Canonical data type |
|---|---|
| `STRING`, `INTERVAL`, `CHAR` longer than one character | `string` |
| `INT` | `int` |
| `LONG` | `long` |
| `TIMESTAMP` (a point in time) | `date` |
| `BOOLEAN` | `boolean` |
| `CHAR` of one character | `char` |
| `BYTE` | `byte` |
| `FLOAT` | `float` |
| `DOUBLE` | `double` |
| `DECIMAL` | `bigdecimal` |
| `ARRAY` of strings | `array<string>` |
| `ARRAY` of BYTE, SHORT or INT | `array<int>` |
| `MAP` from string to string | `map<string,string>` |
| `MAP` from string to BOOLEAN | `map<string,boolean>` |
| `MAP` from string to BYTE, SHORT or INT | `map<string,int>` |
| `MAP` from string to LONG | `map<string,long>` |
| `MAP` from string to FLOAT or DOUBLE | `map<string,double>` |
| `MAP` from string to TIMESTAMP | `map<string,date>` |
| `MAP` from string to any other type | `map<string,object>` |
| `SHORT` | `short` |
| `MAP` from string to an array of strings | `map<string, array<string>>` |
| `DATE` | `localdate` |
| `TIMESTAMP_NTZ` | `localdatetime` |
| `BINARY`, `STRUCT`, `NULL`, `USER_DEFINED_TYPE`, `TABLE_TYPE`, other arrays, other maps | `Other` |

The canonical type can hold every value of the native type.  `date` is a point in time, `localdate` is a calendar date, and `localdatetime` is a date and time with no time zone.  `Other` is used where there is no close match.

The data types of columns that are already in the catalog are added, or corrected, the next time the connector refreshes.

### Registered models and their versions

A registered model is catalogued as a [DeployedAnalyticsModel](https://egeria-project.org/types/2/0265-Analytics-Assets) asset attached to its schema.  Each version of the model is also a DeployedAnalyticsModel asset.  It is linked to the asset for its registered model with a ProcessHierarchy relationship and, like the other contents of a schema, it is anchored to the schema.

Unity Catalog identifies a version by the full name of its registered model and a version number, so the asset for a version has the model's full name as its *resourceName* and the version number as its *versionIdentifier*.  The version's status (`PENDING_REGISTRATION`, `READY` or `FAILED_REGISTRATION`), source, run identifier and storage location are in its additional properties (`ucModelVersionStatus`, `ucModelVersionSource`, `ucModelVersionRunId` and `ucStorageLocation`).

When metadata flows to Unity Catalog, a model version created in open metadata needs the `ucModelVersionSource` additional property, since Unity Catalog will not create a version without knowing where its files come from.  Unity Catalog allocates the version number, and the connector copies it back to the asset.  The new version stays in `PENDING_REGISTRATION` status until its files are loaded and it is finalized in Unity Catalog.

See [https://unitycatalog.io/docs/how-to/manage-models/](https://unitycatalog.io/docs/how-to/manage-models/) for more information.

## Provision Unity Catalog Governance Action Service

The *ProvisionUnityCatalogGovernanceActionConnector* is a governance action service that creates a server and attaches
it to an appropriate integration connector (passed as an action target).

----
Return to [data-manager-connectors](..)

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.

