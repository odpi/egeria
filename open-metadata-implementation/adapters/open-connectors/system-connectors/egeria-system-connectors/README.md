<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the Egeria project. -->

# Egeria System Connectors

The connectors in this module are used to work with Egeria's own runtime: the
[OMAG Server Platform](https://egeria-project.org/concepts/omag-server-platform) and the
[OMAG Servers](https://egeria-project.org/concepts/omag-server) that it hosts.  There are two kinds of connector:

* **Resource connectors** that call the REST APIs of a platform or server to retrieve its configuration and status, and to
  operate it.  These are used by the [Runtime Manager API](https://egeria-project.org/services/omvs/runtime-manager/overview/#egerias-resource-connectors).
* **The OMAG Server Platform Cataloguer** - an [integration connector](https://egeria-project.org/concepts/integration-connector)
  that uses the resource connectors to maintain an open metadata description of the platforms and their servers.
  How it fits into the operation of Egeria is described in
  [Leveraging Egeria's runtime](https://egeria-project.org/egeria-solutions/leveraging-egeria/overview/).

The connectors are registered in `EgeriaOpenConnectorDefinition` (in the `open-connectors` module).

## Resource connectors

Each resource connector wraps the REST clients for one type of Egeria runtime.  It is not configured directly.
Instead, it is created from the [connection](https://egeria-project.org/concepts/connection) attached to the
catalog entry for the platform or server: a `SoftwareServerPlatform` or `SoftwareServer` element.
The connection names the connector's provider class, and its endpoint holds the platform's network address.
The `EgeriaSoftwareServerTemplateDefinition` enum (in the `control` package) defines the
[templates](https://egeria-project.org/concepts/template) for the platform and for each type of server,
so that each catalog entry is created with the right connection.

The Runtime Manager view service asks for the connector for a catalog entry, using its unique identifier (GUID),
and then calls the connector's methods.  This means a user can work with any platform or server that is catalogued
and reachable through REST.  They don't need to know its network address, and the platforms' endpoints don't
need to be exposed to administrative users.

The server connectors recognize these configuration properties (`OMAGServerPlatformConfigurationProperty`).
The platform connector has no configuration properties of its own.

* `serverName` - the name of the OMAG Server to work with.
* `secretsStore` and `secretsCollectionName` - where to find the credentials that the connector uses when
  calling the platform.

| Connector | Provider class | Works with |
|:----------|:---------------|:-----------|
| OMAG Server Platform Connector | `platform.OMAGServerPlatformProvider` | An OMAG Server Platform. |
| OMAG Server Connector | `servers.OMAGServerProvider` | Any type of OMAG Server. |
| Metadata Access Server Connector | `servers.MetadataAccessServerProvider` | A [metadata access server or store](https://egeria-project.org/concepts/metadata-access-server). |
| Engine Host Connector | `servers.EngineHostProvider` | An [engine host](https://egeria-project.org/concepts/engine-host). |
| Integration Daemon Connector | `servers.IntegrationDaemonProvider` | An [integration daemon](https://egeria-project.org/concepts/integration-daemon). |
| View Server Connector | `servers.ViewServerProvider` | A [view server](https://egeria-project.org/concepts/view-server). |

The provider classes are in the `org.odpi.openmetadata.adapters.connectors.egeriainfrastructure` package.

### OMAG Server Platform Connector

`OMAGServerPlatformConnector` calls the platform services, admin services and server operations of an
OMAG Server Platform.  It can:

* Produce a report of the platform's configuration and status (`getPlatformReport`), which includes the servers
  known to it.  The `EgeriaExtractor` class (in the `extractor` package) builds these reports.
* List the registered access, engine and view services.
* Retrieve all server configurations held on the platform, deploy a configuration document, and retrieve a
  server's stored or resolved configuration.
* Activate a server, shut down one or all servers, and shut down and unregister one or all servers.
* Maintain the user accounts and security access controls in the platform's user directory.

### OMAG Server connectors

`OMAGServerConnectorBase` provides the operations common to every type of OMAG Server:

* A report of the server's configuration and status (`getServerReport`).
* The server's stored, resolved and active configuration.
* The server's status, the status of its services, and the list of active services.
* Activating, shutting down, and shutting down and unregistering the server.

`OMAGServerConnector` adds nothing to the base, and so can be used for a server of any type.
Each of the other connectors adds the operations specific to its type of server:

* **`MetadataAccessServerConnector`**:
  * Lists the server's access services.
  * Connects the server to, disconnects it from, and unregisters it from a
    [cohort](https://egeria-project.org/concepts/cohort-member).
  * Loads an [open metadata archive](https://egeria-project.org/concepts/open-metadata-archive), either from a file
    or passed as an archive or as its content.
* **`EngineHostConnector`**:
  * Lists the engine services.
  * Refreshes the configuration of one or all
    [governance engines](https://egeria-project.org/concepts/governance-engine) from the metadata access server.
* **`IntegrationDaemonConnector`**:
  * Reads and temporarily updates the configuration properties, endpoint network address and connection of its
    [integration connectors](https://egeria-project.org/concepts/integration-connector).
  * Refreshes and restarts one or all of its integration connectors.
  * Refreshes the configuration of an integration group from the metadata access server.
  * Publishes the following to the integration connectors that process them:
    * [OpenLineage](https://openlineage.io/) events;
    * data contracts in the Open Data Contract Standard (ODCS);
    * data products in the Open Data Product Standard (ODPS);
    * DCAT documents.
* **`ViewServerConnector`**: lists the view services.

## OMAG Server Platform Cataloguer

`OMAGServerPlatformCatalogConnector` (provider `platform.catalog.OMAGServerPlatformCatalogProvider`) is an
integration connector that runs in an [Integration Daemon](https://egeria-project.org/concepts/integration-daemon).
The core content pack defines an instance of it called *OMAGServerPlatformCataloguer*.  When the content pack is
loaded into a metadata access store, the cataloguer starts in a connected integration daemon.

![Figure 1](docs/egeria-infrastructure-cataloguer-integration-connector.png)
> **Figure 1:** Operation of the OMAG Server Platform Cataloguer

### Choosing the platforms to catalog

Each platform that the cataloguer works with is one of its [catalog targets](https://egeria-project.org/concepts/catalog-target).

* **When it starts**, the cataloguer catalogs the platform that hosts its metadata access store and registers it as a
  catalog target.  If the metadata access store isn't available yet, it tries again on each refresh.
* **Other platforms** can be added by creating a `SoftwareServerPlatform` element for them from the platform
  template, and attaching it as a catalog target.  Deleting a platform's element stops it being catalogued.
* **Duplicates:** `PlatformAliasCheck` compares each platform's origin and start time, so a platform that can be
  reached at more than one address is only catalogued once.
* **Elements from earlier releases** that were catalogued under an older naming scheme are found by their recorded
  address and renamed, rather than duplicated.

### What is catalogued

The work for each platform is done by `OMAGServerPlatformCatalogTargetProcessor`.  On each refresh it uses an
`OMAGServerPlatformConnector` to retrieve the live configuration and status of the platform and its servers.
This is the ground truth, and the open metadata is brought into line with it:

* **The platform element** is updated, including its user authentication and authorization managers
  (linked through `SupportedSoftwareCapability`), and the secrets collection that holds the platform's users.
* **The platform's users** from its security connector are catalogued as user accounts, along with their
  security list memberships.
* **Governance zones** that have no security access control in the platform's user directory are flagged.  An
  `Exception` relationship is raised on the zone's element, because without that control every user is locked out
  of the elements that are only in the zone.  The exception is removed once the control is defined.
* **Servers:**
  * Each server known to the platform is catalogued as a `SoftwareServer`, created from the template for its
    server type, and linked to the platform with `DeployedOn`.
  * A server that was catalogued earlier, possibly on a different platform, is updated and relinked rather than
    duplicated.
  * Servers that the platform no longer knows about are not deleted, since servers are dynamic and may come
    back.  A server that is permanently removed from the platform should be removed from open metadata by hand.
* **Each server's details:**
  * its endpoints;
  * its integration groups (integration daemons) or governance engines (engine hosts);
  * the [cohorts](https://egeria-project.org/concepts/cohort-member) it belongs to.
* **Audit log topics:**
  * The Apache Kafka topics that servers send their audit logs to are catalogued and linked to each server with
    `DataFlow` lineage relationships.
  * Each topic is also added as a catalog target of the integration connector named in the `friendshipGUID`
    configuration property.  The content pack sets this to the *Pepys Activity Observer*, which uses the audit
    log events to record the activity on each element.
  * A topic that no server writes to any more is removed from that connector's catalog targets.

A failure to catalog one server is reported in the audit log, and the remaining servers are still processed.

### Configuration

The cataloguer is normally configured by the core content pack.  To configure it by hand, use this connection
with the [administration commands that configure the integration daemon](https://egeria-project.org/guides/admin/servers/by-server-type/configuring-an-integration-daemon):

```json linenums="1"
{
   "connection" : 
                { 
                    "class" : "Connection",
                    "qualifiedName" : "OMAGServerPlatformCataloguerConnection",
                    "connectorType" : 
                    {
                        "class" : "ConnectorType",
                        "connectorProviderClassName" : "org.odpi.openmetadata.adapters.connectors.egeriainfrastructure.platform.catalog.OMAGServerPlatformCatalogProvider"
                    },
                    "configurationProperties" :
                    {
                        "friendshipGUID" : "{{GUID of the integration connector that processes the audit log topics}}"
                    }
                }
}
```

The `friendshipGUID` property is optional.  If it is not set, the audit log topics are catalogued but not passed on.


----
* Return to [System Connectors](..)

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the Egeria project.
