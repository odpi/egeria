<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the Egeria project. -->

![Stable](../../../images/egeria-content-status-released.png#pagewidth)

# Governance Officer OMVS

The Governance Officer Open Metadata View Service (OMVS) provides the ability to define and maintain
governance definitions, regulations, metrics, decisions and exceptions for metadata elements.
It also supports the tracking of implementation resources back to their design elements and exploring
governance action processes.

## Key features

* **Governance Definition Management**: Support for creating, updating, and deleting governance definitions, including the ability to create definitions from templates.
* **Relationship Management**: Capabilities for linking and detaching peer and supporting governance definitions, and associating definitions with metadata elements using the *GovernedBy* relationship.
* **Regulatory Compliance**: Linking regulator organizations to regulation governance definitions.
* **Governance Results Tracking**: Associating governance metrics with the data stores where measurements are located.
* **Certification Types**: Linking certification types to the regulations that require them.
* **Decisions and Assessments**: Creating and maintaining decisions, linking them to their outcomes and to the elements they assess.
* **Governance Exceptions**: Linking elements to the exception types that exclude them from a governance requirement.
* **Governance Points**: Classifying elements as control, verification, enforcement or execution points, or as policy administration, decision, enforcement, information, management or retrieval points.
* **Approved Purposes**: Linking elements to the data processing purposes they are approved for.
* **Governance Action Process Exploration**: Visualizing and exploring the structure of governance action processes through process graphs.
* **Implementation and Design Tracking**: Linking design elements to implementation resources and implementation elements to track how governance requirements are realized.

## Further information

* [Governance Officer API Overview](https://egeria-project.org/services/omvs/governance-officer/overview/)
* [Governance Definition Concept](https://egeria-project.org/concepts/governance-definition/)
* [Governance Action Concept](https://egeria-project.org/concepts/governance-action/)

----
Sample REST API requests can be found in [Egeria-api-governance-officer.http](Egeria-api-governance-officer.http).

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the Egeria project.