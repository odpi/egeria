<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the ODPi Egeria project. -->

## ODPi Egeria Site organization

The Egeria core repository is organized as follows:

### Egeria Core repository

The Egeria core repository contains the core Egeria functionality, and is organized into the following modules:

* **[bom](bom)** - declares the versions of the third-party libraries used by the build.

* **[content-packs](content-packs)** - [open metadata archives](https://egeria-project.org/concepts/open-metadata-archive/) that distribute standard metadata to different organizations.

* **[developer-resources](developer-resources)** - contains useful files and documentation for an Egeria developer.

* **[messages-and-codes](messages-and-codes)** - documentation of the audit log messages and error codes that Egeria can produce.

* **[open-metadata-conformance-suite](open-metadata-conformance-suite)** - implementation of the tests that determine if a vendor or open source technology is compliant with the open metadata and governance standards.

* **[open-metadata-distribution](open-metadata-distribution)** - contains scripts to extract the completed artifacts from the other modules and stores them together to make it easy to find them.

* **[open-metadata-implementation](open-metadata-implementation)** - implementation of standards, frameworks and connectors.

  * **[access-services](open-metadata-implementation/access-services)** - REST API support for the [frameworks](open-metadata-implementation/frameworks)
    * **[ocf-metadata-management](open-metadata-implementation/access-services/ocf-metadata-management)** - provides metadata management for the [Open Connector Framework (OCF)](open-metadata-implementation/frameworks/open-connector-framework) properties and APIs.
    * **[omf-metadata-management](open-metadata-implementation/access-services/omf-metadata-management)** - provides metadata management for the [Open Metadata Framework (OMF)](open-metadata-implementation/frameworks/open-metadata-framework) properties and APIs.
    * **[gaf-metadata-management](open-metadata-implementation/access-services/gaf-metadata-management)** - provides metadata management for the [Open Governance Framework (OGF)](open-metadata-implementation/frameworks/open-governance-framework) properties and APIs.

  * **[adapters](open-metadata-implementation/adapters)** - pluggable component implementations.
    * **[authentication-plugins](open-metadata-implementation/adapters/authentication-plugins)** support extensions to technology such as LDAP that are used to verify the identity of an individual or service requesting access to data/metadata.
    * **[open-connectors](open-metadata-implementation/adapters/open-connectors)** are connectors that support the Open Connector Framework (OCF).
      * **[configuration-store-connectors](open-metadata-implementation/adapters/open-connectors/configuration-store-connectors)** contains the connectors that manage the open metadata configuration.
      * **[connector-configuration-factory](open-metadata-implementation/adapters/open-connectors/connector-configuration-factory)** creates **Connection** objects to configure the open connectors.
      * **[data-manager-connectors](open-metadata-implementation/adapters/open-connectors/data-manager-connectors)** contain connectors to data management platforms that use metadata to describe and control access to data.
      * **[data-store-connectors](open-metadata-implementation/adapters/open-connectors/data-store-connectors)** contain OCF connectors to data stores on different data platforms.
      * **[dynamic-archiver-connectors](open-metadata-implementation/adapters/open-connectors/dynamic-archiver-connectors)** contains dynamic archiver services implementations.
      * **[event-bus-connectors](open-metadata-implementation/adapters/open-connectors/event-bus-connectors)** supports different event/messaging infrastructures.  They can be plugged into the topic connectors from the access-services and repository-services-connectors.
      * **[governance-action-connectors](open-metadata-implementation/adapters/open-connectors/governance-action-connectors)** contains governance action implementations.
      * **[integration-connectors](open-metadata-implementation/adapters/open-connectors/integration-connectors)** contains connectors synchronously exchanging between different third party technologies.
      * **[lovelace-insights](open-metadata-implementation/adapters/open-connectors/lovelace-insights)** contains the watchdog action services that monitor the changing open metadata ecosystem and add classifications summarising its state.
      * **[metadata-security-connectors](open-metadata-implementation/adapters/open-connectors/metadata-security-connectors)** contains the connectors that authorize requests to the open metadata and governance services.
      * **[nanny-connectors](open-metadata-implementation/adapters/open-connectors/nanny-connectors)** contains the connectors that observe, analyse and improve an existing metadata catalog deployment - including the automated duplicate manager.
      * **[report-generating-connectors](open-metadata-implementation/adapters/open-connectors/report-generating-connectors)** contains governance action services that create and publish reports on different types of elements.
      * **[repository-services-connectors](open-metadata-implementation/adapters/open-connectors/repository-services-connectors)** contains connector implementations for each type of connector supported by the Open Metadata Repository Services (OMRS).
        * **[audit-log-connectors](open-metadata-implementation/adapters/open-connectors/repository-services-connectors/audit-log-connectors)** supports different destinations for audit log messages.
        * **[cohort-registry-store-connectors](open-metadata-implementation/adapters/open-connectors/repository-services-connectors/cohort-registry-store-connectors)** contains connectors that store the cohort membership details used and maintained by the cohort registry.
        * **[open-metadata-archive-connectors](open-metadata-implementation/adapters/open-connectors/repository-services-connectors/open-metadata-archive-connectors)** contains connectors that can read and write open metadata archives.
        * **[open-metadata-collection-store-connectors](open-metadata-implementation/adapters/open-connectors/repository-services-connectors/open-metadata-collection-store-connectors)** contains connectors that support mappings to different vendors' metadata repositories.
          * **[inmemory-repository-connector](open-metadata-implementation/adapters/open-connectors/repository-services-connectors/open-metadata-collection-store-connectors/inmemory-repository-connector)** - provides a local repository that is entirely in memory.  It is useful for testing/developing OMASs and demos.
          * **[postgres-repository-connector](open-metadata-implementation/adapters/open-connectors/repository-services-connectors/open-metadata-collection-store-connectors/postgres-repository-connector)** - provides a local repository that is storing its metadata in a postgres database.  Each server/repository has its own database schema.
          * **[omrs-rest-repository-connector](open-metadata-implementation/adapters/open-connectors/repository-services-connectors/open-metadata-collection-store-connectors/omrs-rest-repository-connector)** - calls the open metadata repository services of another server, which is how a federated query reaches the other repositories in a cohort.
      * **[rest-client-connectors](open-metadata-implementation/adapters/open-connectors/rest-client-connectors)** contains connector implementations for issuing REST calls.
      * **[secrets-store-connectors](open-metadata-implementation/adapters/open-connectors/secrets-store-connectors)** contains connector implementations for retrieving secrets from external sources.
      * **[file-survey-connectors](open-metadata-implementation/adapters/open-connectors/file-survey-connectors)** contains connector implementations for survey action services.
      * **[system-connectors](open-metadata-implementation/adapters/open-connectors/system-connectors)** contains connector implementations for issuing REST calls to different types of systems.
  
  * **[admin-services](open-metadata-implementation/admin-services)** - supports the configuration of the OMAG Server Platform.  This configuration determines which of the open metadata and governance services are active.
  
  * **[common-services](open-metadata-implementation/common-services)** - support modules that are reused by other services.
    * **[ffdc-services](open-metadata-implementation/common-services/ffdc-services)** - provides base classes and validation for First Failure Data Capture (FFDC).
    * **[generic-handlers](open-metadata-implementation/common-services/generic-handlers)** - provides support for metadata management for open metadata types including visibility and authorization checking, anchor management and provenance recording.
    * **[metadata-observability](open-metadata-implementation/common-services/metadata-observability)** - provides message definitions to enable the collection of activity data.
    * **[metadata-security](open-metadata-implementation/common-services/metadata-security)** - provides integration points for fine-grained security for metadata.
    * **[multi-tenant](open-metadata-implementation/common-services/multi-tenant)** - provides management of server instances within the OMAG Server Platform.
    * **[repository-handler](open-metadata-implementation/common-services/repository-handler)** - provides an enhanced set of services for accessing metadata from the [repository services](open-metadata-implementation/repository-services).
  
  * **[engine-services](open-metadata-implementation/engine-services)** - services that host data management and governance engines.  These run in the [Engine Host](https://egeria-project.org/concepts/engine-host) OMAG Server.
    * **[governance-action](open-metadata-implementation/engine-services/governance-action)** - services that host [Open Governance Framework (OGF)](open-metadata-implementation/frameworks/open-governance-framework) governance action services.
    * **[survey-action](open-metadata-implementation/engine-services/survey-action)** - services that host [Open Survey Framework (OSF)](open-metadata-implementation/frameworks/open-survey-framework) services.
    * **[watchdog-action](open-metadata-implementation/engine-services/watchdog-action)** - services that host [Open Watchdog Framework (OWF)](open-metadata-implementation/frameworks/open-watchdog-framework) services.
    * **[repository-governance](open-metadata-implementation/engine-services/repository-governance)** - services that host dynamic governance services for open metadata repositories.

  * **[frameworks](open-metadata-implementation/frameworks)** - frameworks that support pluggable components.
    * **[audit-log-framework](open-metadata-implementation/frameworks/audit-log-framework)** provides the interfaces for diagnostics and exceptions.
    * **[open-connector-framework](open-metadata-implementation/frameworks/open-connector-framework)** provides the interfaces and base implementations for components (called connectors) that access data-related assets. OCF connectors also provide detailed metadata about the assets they access.
    * **[open-governance-framework](open-metadata-implementation/frameworks/open-governance-framework)** provides the interfaces and base implementations for components (called governance actions) that take action to correct a situation that is harmful the data, or the organization in some way.
    * **[open-integration-framework](open-metadata-implementation/frameworks/open-integration-framework)** provides the interfaces and base implementations for components (called integration connectors) that exchange metadata with third party technologies.
    * **[open-metadata-framework](open-metadata-implementation/frameworks/open-metadata-framework)** provides the base definitions for the open metadata type system and the client-side classes used to create, retrieve, update and search for open metadata.
    * **[open-survey-framework](open-metadata-implementation/frameworks/open-survey-framework)** provides the interfaces and base implementations for components (called survey action services) that access data-related assets and extract characteristics about the data that can be stored in an open metadata repository.
    * **[open-watchdog-framework](open-metadata-implementation/frameworks/open-watchdog-framework)** provides the interfaces and base implementations for components (called watchdog action services) that monitor for events and issue notification/actions to subscribers.
 
  * **[governance-server-services](open-metadata-implementation/governance-server-services)** - servers and daemons to run open metadata and governance function.
    * **[engine-host-services](open-metadata-implementation/governance-server-services/engine-host-services)** - supports the core function of the [Engine Host](https://egeria-project.org/concepts/engine-host) OMAG Server.
    * **[integration-daemon-services](open-metadata-implementation/governance-server-services/integration-daemon-services)** - supports the core function of the [Integration Daemon](https://egeria-project.org/concepts/integration-daemon) OMAG Server.

  * **[repository-services](open-metadata-implementation/repository-services)** - metadata exchange and federation - aka the Open Metadata Repository Services (OMRS).

  * **[platform-chassis](open-metadata-implementation/platform-chassis)** - the platform chassis provides the runtime framework for the OMAG Server Platform.
  * **[platform-services](open-metadata-implementation/platform-services)** - the services for querying the status of the OMAG Server Platform that can run multiple OMAG Servers simultaneously.
  * **[server-operations](open-metadata-implementation/server-operations)** - the services to start and stop OMAG Servers in either the OMAG Server Runtime or OMAG Server Platform.

  * **[user-security](open-metadata-implementation/user-security)** - support for authenticating users calling through the UIs.
 
  * **[view-server-generic-services](open-metadata-implementation/view-server-generic-services)** - services for third parties and UIs that are automatically configured in all [View Servers](https://egeria-project.org/concepts/view-server).

  * **[view-services](open-metadata-implementation/view-services)** - services for third parties and UIs that are selectively configured in each [View Server](https://egeria-project.org/concepts/view-server).

* **[open-metadata-resources](open-metadata-resources)** - contains the open metadata demos and samples.
  * **[open-metadata-archives](open-metadata-resources/open-metadata-archives)** - contains pre-canned collections of metadata for loading into an open metadata server.
  * **[open-metadata-deployment](open-metadata-resources/open-metadata-deployment)** - contains resources for deploying Egeria and related technology.
  * **[open-metadata-dev-utilities](open-metadata-resources/open-metadata-dev-utilities)** - contains small standalone utilities that answer questions about a deployment or about the content shipped with Egeria.
  * **[open-metadata-samples](open-metadata-resources/open-metadata-samples)** - contains coding samples for Egeria APIs.

* **[open-metadata-test](open-metadata-test)** - supports additional test cases beyond unit test.

* **[release-notes](release-notes)** - points to the release notes on the Egeria website.

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.
