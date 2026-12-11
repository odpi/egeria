<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the ODPi Egeria project. -->

![Stable](../../../images/egeria-content-status-released.png#pagewidth)

# Survey Action Open Metadata Engine Service (OMES)

The Survey Action Open Metadata Engine services provide support for
[survey action engines](https://egeria-project.org/concepts/survey-action-engine/)
that are part of the [Open Survey Framework (OSF)](https://egeria-project.org/frameworks/osf/overview/).
A survey action engine hosts [automated metadata discovery](https://egeria-project.org/features/discovery-and-stewardship/overview/).

The Survey Action OMES is capable of hosting one or more
[survey action engines](https://egeria-project.org/concepts/survey-action-engine/)
that run [survey action services](https://egeria-project.org/concepts/survey-action-service/)
to analyse an [asset](https://egeria-project.org/concepts/asset/).  Requests to run a survey action service arrive
as engine actions that the engine host receives from the Metadata Access Server, and the results of each
survey are stored as a [survey report](https://egeria-project.org/concepts/survey-report/).
The Survey Action OMES's own REST API supports the validation of survey action service connectors.

The survey action engine services call REST APIs
running in a Metadata Access Server to retrieve information about assets and to
store the results of the survey action services.

Detailed design documentation is found on the [egeria website](https://egeria-project.org/services/omes/survey-action/overview).

----
* Return to [engine services](..).

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.