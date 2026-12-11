<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the Egeria project. -->


# Simple catalogs

This utility creates four open metadata archives used to demonstrate the
behavior of an open metadata repository cohort to link together
metadata from different repositories.  The metadata archives
are as follows:

* SimpleEventCatalog - contains topics and event types
* SimpleAPICatalog - contains definitions of APIs
* SimpleDataCatalog - contains definitions of data sources
* SimpleGovernanceCatalog - contains the governance definitions and linkage between the elements in the other catalog

It also creates `SimpleCatalog`, a single archive with sample metadata showing different types of asset.  This is the
archive loaded by the *simple-metadata-store* server in the default configuration.

Each archive is loaded into its own Egeria Metadata Server and these servers are
connected together through a cohort.  The servers can be queried through scripts or the UIs.

----

* Return to [sample metadata](..)

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the Egeria project.