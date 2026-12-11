<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the ODPi Egeria project. -->

# Open Metadata Governance Server Services

The open metadata governance server services provide the primary function for 
Egeria's [governance servers](https://egeria-project.org/concepts/governance-server).
They add services that either help to integrate third party technology, or
make use of open metadata to create new services.

The table below shows the different types of governance servers and the metadata management services they use.

| Governance Server        | Description                                                              | Supported by subsystem                                        | Uses metadata management services |
|:-------------------------|:-------------------------------------------------------------------------|:--------------------------------------------------------------|:----------------------------------|
| Integration Daemon       | Manages the capture of metadata through configured integration services. | [Integration Daemon Services](integration-daemon-services) | [GAF Metadata Management](../access-services/gaf-metadata-management) provides support for retrieving integration group and integration connector definitions. |
| Engine Host              | Manages governance engines.                                              | [Engine Host Services](engine-host-services)               | [GAF Metadata Management](../access-services/gaf-metadata-management) provides support for retrieving governance engine definitions. The [engine services](../engine-services) each support a type of governance engine. |


More information about Governance Servers in general can be found in the [Administration Guide](https://egeria-project.org/guides/admin/servers).


----
Return to [open-metadata-implementation](..).

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.