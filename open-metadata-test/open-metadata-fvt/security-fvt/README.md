<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the ODPi Egeria project. -->

# Open Metadata Security FVT (security-fvt)

This suite exercises the **metadata-security** module: the authorization decisions that the OMAG Server
Platform, the servers on it and the generic handlers delegate to the open metadata security connectors.
It is [auth-fvt](../auth-fvt)'s companion. That suite asks *who are you?* - logging on, tokens, passwords.
This one asks *what may you do?* - and the two questions are answered by different code.

## Why it exists

The module is a chain, and the suite tests the chain rather than any one link in it:

* `OpenMetadataPlatformSecurityVerifier` and `OpenMetadataServerSecurityVerifier` in
  `metadata-security-server` are what the admin services, platform services, multi-tenant services and
  generic handlers actually call. They are always present, and permit everything when no connector is
  configured.
* When a connector is configured they delegate to it. The base classes in `metadata-security-connectors`
  refuse everything, and an implementation overrides what it wants to permit.
* The implementation under test is the one shipped with the platform, the
  [Open Metadata Access Security Connector](../../../open-metadata-implementation/adapters/open-connectors/metadata-security-connectors/open-metadata-access-security-connector),
  which reads its user directory and access controls from a YAML secrets store.

None of this had a functional test. The interfaces have unit tests for their message sets, and the other
suites either exclude the connector or install it with a directory containing only their own
administrator - so "the connector recognises the user" was the only decision ever exercised. Which lists a
user has to be on to configure a server, whether a governance zone really hides an element from a search,
whether an operation-specific list overrides the `DEFAULT` one, and whether the dynamic groups built from
account type, ownership and maintenance history admit the users they should, were all untested.

## Running it

```
./gradlew :open-metadata-test:open-metadata-fvt:security-fvt:test -PrunSecurityFvt
```

It needs no database, no broker and no content packs: an in-memory repository and a generated user
directory. It runs in about a minute. Like the other FVT suites it is opt-in and does not run as part of a
normal build.

The same tests can be run against a PostgreSQL repository, which applies the zone filter that searches add
in SQL rather than in memory:

```
./gradlew :open-metadata-test:open-metadata-fvt:security-fvt:test -PrunSecurityFvtPostgres
```

This uses the shared PostgreSQL server on `jdbc:postgresql://localhost:5442/egeria` (override it with
`-Dsecurity.fvt.database.url=...`) and the credentials in the `PostgreSQLRepository` collection of
`egeria-servers.omsecrets`. The suite drops and recreates its own schema, `repository_secfvtmetadatastore`,
at the start of each run. The two flags can not be given together.

## How it is set up

[OMAGPlatformExtension](src/test/java/org/odpi/openmetadata/securityfvt/OMAGPlatformExtension.java) starts
one platform in-process on a free port, with authentication switched on and the access security connector
installed as the **platform** security connector. It then configures one in-memory metadata access store,
running only the Open Metadata Store service, with the same connector as its **server** security connector,
and starts it. Both connectors read the same secrets collection, so one directory answers "may this user
configure a server?" and "may this user read this element?" alike.

### The user directory is generated, and it is the fixture

Every decision the connector makes comes from one YAML file, written fresh by the extension on each run:
the accounts and their types, the security roles and groups each carries, and the access controls. The
tests are written against what `writeUserDirectory` defines, so that method is the first thing to read when
a test is unclear. In outline:

| User | Type | Roles / groups | Purpose |
|---|---|---|---|
| `secfvtadmin` | employee | administrator, operator, investigator | configures servers; also this suite's own administrator |
| `secfvtoperator` | employee | operator, investigator | may start servers but not configure them |
| `secfvtinvestigator` | employee | investigator | may look but not change |
| `secfvtsteward` | employee | stewards group | the zones grant their `DEFAULT` operations to this group |
| `secfvtcurator` | employee | stewards group, plus `defaultZones` and `publishZones` settings | shows default zones being applied, and publish/withdraw moving an element between zones |
| `secfvtreleaser` | employee | stewards group, `defaultZones` set and `publishZones: []` | shows an empty publish zones list removing all zones |
| `secfvtopener` | employee | stewards group, `defaultZones` and `publishZones` with no value | shows a null setting removing all zones |
| `secfvtemployee` | employee | none | an ordinary user; also has a personal zone named after it |
| `secfvtnpa` | digital | none | admitted like the employee, but a different account type |
| `secfvtcontractor` | contractor | none | admitted to the server, refused the store service |
| `secfvtexternal` | external | none | refused at the server |
| `secfvtdisabled` | employee, disabled | none | refused as unknown |
| `secfvtservernpa` | digital | none | the metadata access store's own userId |

The platform-level controls are at the connector's default names - `admin-services`, `platform-services`
and `server-operations` - because the connector's configuration is left at its defaults. The server control
is named after the server and the service control after the service, because that is how the connector
looks them up. The zones each have a control except one, `secfvt-unlisted`, which deliberately does not.

Each account that logs on has its own token collection in the same file, and every client in the suite
names the collection of the user it acts as. The connector never sees the token - it sees a userId - but
building the clients this way means the userId a test passes is one the platform actually authenticated.
The two exceptions are the disabled and unknown identities, which cannot obtain a token and reach the
server the way any userId does: as the path parameter of the store's REST API.

## What it covers

[PlatformSecurityFVT](src/test/java/org/odpi/openmetadata/securityfvt/PlatformSecurityFVT.java) -
`OpenMetadataPlatformSecurity`, and the administrator/operator checks of `OpenMetadataServerSecurity`.

* the administrator can create a server configuration; the operator and the investigator cannot
* the investigator can list servers and read the configuration of a server with no connector of its own
* the investigator cannot change a configuration or start a server; the operator can look at a running server
* once a server has its own connector, reading its configuration is put to that connector too, as the same
  investigator check, and changing it as an administrator check - so the operator, admitted by the platform,
  is refused a change by the store's connector, and the investigator is admitted a read by both
* a valid account with no platform role is refused even the investigator's view

[ServerAndServiceSecurityFVT](src/test/java/org/odpi/openmetadata/securityfvt/ServerAndServiceSecurityFVT.java) -
`validateUserForServer` and `validateUserForService`, the two doors every request passes.

* employees and digital accounts are admitted to both
* an external user is refused at the server (`403-002`)
* a contractor is admitted to the server and refused the service (`403-003`), and the refusal names the
  service and the server
* a disabled account, and an identity not in the directory, are refused as unknown (`403-017`) before
  either control is consulted

[ElementSecurityFVT](src/test/java/org/odpi/openmetadata/securityfvt/ElementSecurityFVT.java) -
`OpenMetadataElementSecurity`, as the connector implements it with governance zones. Every call goes
through the generic handlers, so what is tested is the decision as a user meets it.

* an element with no zones, or in a zone with no access control, is visible to every admitted user
* a restricted zone refuses an explicit read (`403-020`) and silently leaves the element out of a search;
  the same element is found by a search from a user who may see it
* creating in a zone the user is not permitted `CREATE` in is refused (`403-008`)
* an operation-specific list overrides `DEFAULT` for that operation only: `READ` open to all, update and
  delete refused, and the refusal names the operation
* the `employeeUsers` dynamic group admits by account type
* the `instanceOwner` dynamic group admits the users listed in the element's Ownership classification, no-one if there
  is no such classification, and everyone if it does not list any userIds
* any one of an element's zones is enough to permit
* a zone named after a user is that user's own
* the `newMaintainer` group follows the element's `maintainedBy` history: the creator is refused an update,
  a new user is permitted once and refused the second time
* an account's `defaultZones` are applied to what it creates, and are added to the zones it asks for

[LinkSecurityFVT](src/test/java/org/odpi/openmetadata/securityfvt/LinkSecurityFVT.java) -
who may link two elements together. `ATTACH` is checked on the element being changed, and `ATTACH_TO` on the other one.

* a zone with no `ATTACH_TO` list uses its `READ` list, so a reader can add its elements to their own collection
* an `ATTACH_TO` list refuses readers that are not on it, for the zone's elements and for members anchored to them
* a reader cannot add to a read-only collection by linking to it, or by creating an element (directly or from a
  template) with it as the parent, and a refused create leaves nothing behind
* a parent at end 2 of the relationship is only being linked to, and so needs `ATTACH_TO` rather than `ATTACH`

[PublishWithdrawFVT](src/test/java/org/odpi/openmetadata/securityfvt/PublishWithdrawFVT.java) -
`publishMetadataElement` and `withdrawMetadataElement`, whose zones come from the caller's account.

* publishing replaces the element's zones with the account's `publishZones`; withdrawing replaces them with
  its `defaultZones`
* an empty list, or a property with no value, removes all of the element's zones
* an account that does not define the property is refused (`OPEN-METADATA-SECURITY-403-027`) and the element
  is left as it was

[AccessControlManagementFVT](src/test/java/org/odpi/openmetadata/securityfvt/AccessControlManagementFVT.java) -
the management half of `OpenMetadataUserSecurity`, through the platform.

* an operator can create, read and delete an access control, and it is persisted to the directory file
* an existing control is returned with each of its operation lists; the investigator is refused
* the user list is filtered by status and type; an account is returned without its secrets

[AnchorsOwnershipFVT](src/test/java/org/odpi/openmetadata/securityfvt/AnchorsOwnershipFVT.java) -
the ownership of an element's anchor, which is recorded in the element's Anchors classification.

* it is set when an element is created, including from a template, and follows changes to the anchor's owner
  through every level of anchoring
* an element with an owner of its own still records its anchor's, and passes its own to its members
* once the anchor has been purged, it decides who can read a kept memento or promise in a zone for owners
* ownership that lists no userIds (everyone is an owner) is recorded as an empty list, and so is not confused with an
  anchor that has no ownership (there are no owners)

[AnchorsZonesFVT](src/test/java/org/odpi/openmetadata/securityfvt/AnchorsZonesFVT.java) -
the zones in an element's *Anchors* classification are always its anchor's, and the element's own zones override them:

* A member that is given zones of its own can be more, or less, visible than its anchor, both to reads and to searches.
* The elements anchored to that member take its zones, whether they exist already or are created afterwards.
* When the member loses its zones, it and its members are governed by its anchor's zones again.

[SingleOperationFVT](src/test/java/org/odpi/openmetadata/securityfvt/SingleOperationFVT.java) -
each type of request needs one operation, as well as `READ`. There is a zone for each operation that permits an employee to
perform just that operation. The employee makes every type of request in every zone, on an anchor and on an element anchored to it:

* only the requests that need the zone's operation are permitted
* an update that changes the status and other properties needs both `UPDATE_STATUS` and `UPDATE_PROPERTIES`
* archiving needs the same operation as deleting, and a member with zones of its own that refuse it is left as it is while the rest are archived
* the history of a relationship needs `HISTORY_READ` for the elements at both ends
* anchoring an existing element needs `ADD_TO_ANCHOR`, and nothing is linked if it is refused

[StrictDeleteFVT](src/test/java/org/odpi/openmetadata/securityfvt/StrictDeleteFVT.java) -
what a soft delete, an archive and a purge do when they reach an element that the user is not permitted to
delete, whether it is anchored to the requested element or nested in it: the request fails with *strictDelete*
set, and otherwise leaves the element in place.  It also checks that the element is still protected once its anchor
has gone, and that a restore leaves out the elements that the user is not permitted to delete.

[GoverningZonesFVT](src/test/java/org/odpi/openmetadata/securityfvt/GoverningZonesFVT.java) -
every check on an anchored element uses its own zones and ownership if it has them, and otherwise those it inherits, through any number of
levels of anchor:

* a member's own zones can permit or refuse changes, whatever its anchor's zones say
* inherited zones refuse an update, a change of zones, a new member, a new identifier, a delete and a restore
* each member in a list is checked, even if another member of the same anchor has already been checked
* a member with zones of its own, but no ownership, belongs to the owner of its anchor

[AnchorsZoneResyncFVT](src/test/java/org/odpi/openmetadata/securityfvt/AnchorsZoneResyncFVT.java) -
the governance zone search filter and the resynchronization of the Anchors classification's zones and ownership that
keeps it correct, using an archive of elements whose Anchors zones are out of date.

* stale Anchors zones hide readable elements from searches, unless the element has zones of its own
* resynchronizing an anchor corrects it and its members, and a second pass finds nothing to correct
* a caller can only resynchronize an element it can read

Not covered: `OpenMetadataRepositorySecurity` (the shipped connector permits every repository operation,
so there is no decision to test), `OpenMetadataEventsSecurity` (needs a cohort), `selectConnection` (see
`SelectConnectionTest` in the open metadata access security connector's module, and `NamedConnectionFVT` in
`view-services-fvt` for a server without a security connector), and most of the anchor-based methods (nearly every element here is
its own anchor).

## What it has found

### Fixed: the instance owner group admitted everyone

`theInstanceOwnerGroupAdmitsOnlyTheElementsOwners` asserts that a zone granting its operations to the
`instanceOwner` group admits the users named as owners and refuses the rest. When first run it failed: the
digital account, which is neither an owner nor a steward, could read the element.

`OpenMetadataAccessSecurityConnector.isUserAnOwner` read the Ownership classification's owners through
`OpenMetadataProperty.USER_ID` - the property named `userId`. The classification, as defined in
`OpenMetadataTypesArchive2_10`, carries `owner`, `ownerTypeName`, `ownerPropertyName` and
`OpenMetadataProperty.USER_IDS` - `userIds`. The lookup could never find anything, the owner list came
back null, and the method treats a null list as "everyone is an owner" - so every zone that relied on the
group was open to every admitted user. The connector now reads `USER_IDS`, and the test passes.

An element with no Ownership classification was still treated as owned by everyone. It now has no owners, which
`anElementWithNoOwnershipHasNoOwners` checks.

### Fixed: the administration client dropped the userId from a refusal

Every refusal in the suite is checked for the user it names. The ones that went through the
administration API failed that check on the first run: `AdminClientRESTExceptionHandler` rebuilt the
`UserNotAuthorizedException` with `null` for the userId, where the common client handler in `ffdc-services`
reads it from the response's exception properties. The server sent it; the client discarded it. The
administration client now reads it the same way, and the tests assert the userId directly on every
refusal, whichever API it came through.

### Fixed: a server's own connector asked for an operator on a read of its configuration document

The platform asks for an investigator to read a configuration document. The admin store, once the document
named a security connection, then asked the server's own connector for an *operator* on the same read - so
an investigator who could read a plain server's configuration was refused the store's. `getServerConfig`
now asks the server's connector for an investigator, matching the platform. The three roles now line up
the same way through both verifiers: investigator to read the document, administrator to change it,
operator for the start-up read that activates the server - which is why an activation by the investigator
is still refused, by the store's connector, before the platform's operator check is reached.

### Fixed: a service-level refusal did not name the service

The `403-003` message named only the operation, which for a whole-service refusal was `any`, so a
contractor refused the store service could be told apart from an external user refused the server only by
the message identifier. There are now two messages: `403-003` for a user who may not use the service at
all, naming the service and the server, and `403-006` for a user who may use the service but not the
requested operation, naming the operation as well. The audit log records were split the same way
(`0007` and `0010`). The server administrator, operator and investigator checks that a server's own
connector makes report through the second message, naming the administration service.

### Fixed: the PostgreSQL repository could not start without a metadata collection id

The PostgreSQL repository connector creates or reads the metadata collection id in its control table, but
only did so if one had been supplied in the server's configuration, so a server configured without one
failed to start with `OMRS-METADATA-COLLECTION-500-006`. It now uses the id in the control table, or
creates one for a new repository.

### Fixed: the zone filter had no effect on PostgreSQL

A search condition on the properties of one classification was matched against the properties of every
classification of the element. The zone filter asks for elements whose *Anchors* classification lists
zones the user may not read, and it also matched the zones in the element's *ZoneMembership*
classification, so on PostgreSQL elements the user could not read were still returned by the repository
(and only removed later by the per-element check). The classification attribute rows are now joined on
the classification name as well.

### Correct, but worth knowing
* **A search never reports a refusal.** An element the user may not see is left out of the results, and
  the audit log records it as a filtered element. The tests pair the empty result with a search by a user
  who can see the element, so that "not found" is shown to be the security connector's doing.

----
Return to [open-metadata-fvt](..) module.

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.
