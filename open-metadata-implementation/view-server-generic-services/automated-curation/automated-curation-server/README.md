<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the ODPi Egeria project. -->

# Automated Curation Open Metadata View Service (OMVS) server-side implementation

The Automated Curation OMVS server-side support is organized in the following top level packages 

* admin -  AutomatedCurationAdmin controls this OMVS's lifecycle. It is initialised here receiving the view service configuration. It is shutdown here.
* converters - converts open metadata elements into the technology type beans.
* ffdc - defines the exceptions and audit log messages.
* handlers - TechnologyTypeHandler retrieves information about technology types.
* mermaid - builds mermaid graphs for technology type reports.
* properties - defines the technology type beans returned on the REST API.
* rest - defines the payloads used on the REST API.
* server - implementation of the view service

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.