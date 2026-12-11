<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the ODPi Egeria project 2020. -->

![Stable](../../../../images/egeria-content-status-released.png#pagewidth)

# Governance Action Connectors

This module contains the implementation of the [governance action services](https://egeria-project.org/concepts/governance-action-service/) that run in the
[Governance Action Open Metadata Engine Service (OMES)](../../../engine-services/governance-action)
hosted by the [Engine Host OMAG Server](https://egeria-project.org/concepts/engine-host).

It also contains three [watchdog action services](https://egeria-project.org/concepts/watchdog-action-service/) that run in the
[Watchdog Action OMES](../../../engine-services/watchdog-action) and are registered in the EgeriaWatchdog engine:

* [Generic Element Watchdog Action Service](docs/generic-element-watchdog-governance-action-service.md)
* [Generic Folder Watchdog Action Service](docs/generic-folder-watchdog-governance-action-service.md)
* [Wait For Steward Watchdog Action Service](docs/wait-for-steward-watchdog-action-service.md)

The governance action services with detailed documentation are:

* [Move Copy File Provisioning Governance Action Service](docs/move-copy-file-provisioning-governance-action-service.md)
* [Origin Seeker Remediation Governance Action Service](docs/origin-seeker-remediation-governance-action-service.md)
* [Zone Publisher Governance Action Service](docs/zone-publisher-governance-action-service.md)

The remaining governance action services, grouped by category, are:

* **Provisioning**
  * **ProvisionTabularDataSetGovernanceActionConnector** - copies data from one tabular data set to another.
* **Remediation**
  * **AnchorsZoneResynchronizerGovernanceActionConnector** - corrects the governance zones held in Anchors
    classifications, either for the elements supplied as action targets (and the members of any that are anchors)
    or, without action targets, for every element in the repository.
  * **OriginSetterGovernanceActionConnector** - sets a DigitalResourceOrigin classification on the elements supplied
    as action targets, using the organization and/or business capability from its configuration properties and
    request parameters.
  * **OwnerSetterGovernanceActionConnector** - sets an Ownership classification on the elements supplied
    as action targets, using the owner from its configuration properties and request parameters.
  * **QualifiedNamePeerDuplicateGovernanceActionConnector** - checks the qualified name of the entity passed as
    an action target to determine its duplicates.  Each element of the same type with the same qualified name is
    linked to the action target with a PeerDuplicateLink relationship, and both are given the KnownDuplicate
    classification.  Duplicates that are already linked are not linked again, so the service can be rerun safely.
  * **RetentionClassifierGovernanceActionConnector** - sets a Retention classification on the assets supplied
    as `newAsset` action targets, recording the steward supplied as the `steward` action target.  The
    `statusIdentifier`, `basisIdentifier`, `timeToArchive` and `timeToDelete` values come from its configuration
    properties and request parameters, and default to a validated, regulated lifetime that archives the data
    after five years and deletes it after fifteen.
* **Stewardship**
  * **CatalogTargetAssetGovernanceActionConnector** - creates a catalog target between the supplied integration
    connector and the supplied asset.
  * **CreateAssetGovernanceActionConnector** - creates an asset and passes its GUID as an action target for
    follow-on work.
  * **DaysOfWeekGovernanceActionConnector** - uses the current time to output the day of the week as a guard.
  * **MissingResourceResolverGovernanceActionConnector** - records a steward's decision about a resource that the [Data Files Monitor](../integration-connectors/files-integration-connectors/README.md) has reported as missing.  The action target (`missingResource`) is either the *Missing Resource* `RequestForAction` or the element that it describes.  The `resolution` request parameter is `confirmed` (the element, and the folders, files and data set contents beneath it, are archived straight away) or `dismissed` (the element is kept, and the monitor leaves it alone while the resource is absent).  The resolution, who made it and when are recorded in the annotation's `actionProperties`.  The guards are `missing-resource-confirmed`, `missing-resource-dismissed`, `no-missing-resource-request`, `invalid-request-parameter` and `no-targets`.  The core content pack supplies the `confirm-missing-resource` and `dismiss-missing-resource` request types on the Stewardship engine.
  * **DecisionRecorderGovernanceActionConnector** - records a decision.  The decision is linked as an `Outcome` to each
    element that it is about (the `newAsset` and `*` action targets, unless `outcomeActionTargetNames` says otherwise).
    Every other action target, except the steward and sponsor, is evidence: it is linked to the decision with an
    `Assessment` relationship that names the steward as the assessor.  The `decisionTitle`, `decisionSummary`,
    `decisionDisposition` (default `approved`) and `decisionNotes` request parameters describe the decision, and the
    request parameters named in `recordedRequestParameters` are kept in its additional properties.  Where a regulated
    electronic signature is needed, the signature stays in the validated system: `signatureRecordReference` records
    where to find it.  The decision is not the signature.  The decision is passed on as the `decision` action target
    with the guard `decision-recorded`.
  * **DeleteAssetGovernanceActionConnector** - deletes an asset and passes its GUID as an action target for
    follow-on work.
  * **IncidentReporterGovernanceActionConnector** - creates an incident report using the configured template.  The request
    parameters fill out the template and the action targets are linked to the report as impacted resources.
  * **EvaluateAnnotationsGovernanceActionConnector** - looks through the annotations from the survey report supplied
    as the `surveyReport` action target and opens a to do for the `steward` action target for each request for action
    annotation, including subtypes such as `PathViolationAnnotation`.  The to do is linked to its request for action,
    and to the `sponsor` action target if there is one.  The to dos are passed on as `stewardAction` action targets
    with the guard `actions-actioned`, which is also used when there are no requests for action.  The other guards
    are `no-survey-report`, `missing-steward` and `evaluation-failed`.  The unique name of each to do is made from the
    engine action and the request for action, so a restarted engine action reuses the to dos that it has already opened.
  * **RegenerabilityAssessorGovernanceActionConnector** - works out whether the content described by each action
    target (and, by default, the folders, files, data set content and collection members beneath it) can be produced
    again from its lineage, and records what it finds in the DerivedData classification.
  * **StewardInformerGovernanceActionConnector** - creates a to do for the steward supplied as an action target using
    the configured template.  The request parameters fill out the template and the other action targets are attached to the to do.
    The to do is passed on as the `newAsset` action target, or under the name given in the `toDoActionTargetName` request
    parameter - use `stewardAction` when the steps that follow must not treat the to do as the asset.
  * **WriteAuditLogMessageGovernanceActionConnector** - writes requested messages to the audit log.
* **Verification**
  * **TypeCasterGovernanceActionConnector** - outputs the type of its single action target as its guard, so that a
    governance action process can branch down different paths depending on the type of the element.  If the
    `candidateTypeNames` property is set in its configuration properties or request parameters, the guard is the first
    of these types that the element's type, or one of its super types, matches, or `type-not-listed` if there is none.
  * **TypeDetectorGovernanceActionConnector** - checks that the elements supplied as action targets are of an
    acceptable type, and outputs a guard so that a governance action process can filter out the wrong types.
  * **VerifyAssetGovernanceActionConnector** - evaluates an asset to be sure it has zones, an origin and an owner.
    It works on a single action target and outputs a guard for each check: `zones-assigned` or `no-zones`,
    `owner-assigned` or `no-owner`, and `origin-assigned` or `no-origin`.


----
Return to [open-connectors](..) module.

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.