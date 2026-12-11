<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the ODPi Egeria project. -->

# Conformance Suite Harness for the Egeria Repositories (cts-fvt)

This module runs the [Open Metadata Conformance Suite](https://egeria-project.org/guides/cts/) against one
of Egeria's own repositories. Unlike its sibling suites it does not test an API surface itself: it stands up
the environment the conformance suite needs, lets the suite do the testing, and reports what the suite found.

Which repository is certified is chosen by which property starts the run:

```bash
./gradlew :open-metadata-test:open-metadata-fvt:cts-fvt:test -PrunCtsFvtPostgres
```

```bash
./gradlew :open-metadata-test:open-metadata-fvt:cts-fvt:test -PrunCtsFvtInMemory
```

The PostgreSQL run needs a reachable PostgreSQL server as well as Kafka. The in-memory run needs only
Kafka, starts from an empty repository every time, and is considerably quicker — which makes it the one to
reach for when checking a change to repository services code that both repositories sit beneath, and the
way to tell a defect in shared code apart from a defect in one connector.

Asking for both at once is refused rather than resolved to one of them.

## What it stands up

Two servers on one in-process platform, joined by a real cohort. Each kind of run uses its own servers and
its own cohort, so running one never meets anything left behind by the other — a cohort registry store
outlives the run that created it, and a server registered but not running is something the enterprise
connector would keep trying to reach:

| | PostgreSQL run | In-memory run |
| --- | --- | --- |
| Technology under test | `ctsFvtTutMetadataStore` | `ctsFvtTutInMemoryStore` |
| Conformance test server | `ctsFvtConformanceServer` | `ctsFvtInMemoryConformanceServer` |
| Cohort | `ctsFvtCohort` | `ctsFvtInMemoryCohort` |
| Results | `build/cts-fvt-report/postgres` | `build/cts-fvt-report/inmemory` |

The cohort is the part worth being explicit about, and it is why this harness needs Kafka when
`query-fvt`, `type-fvt` and `templates-fvt` do not. **The workbench never calls the technology under test
directly.** It waits for it to register in the cohort, picks it up through the enterprise
connector manager, and drives it from there. So a run exercises cohort registration and the OMRS event
exchange as much as it exercises the repository — if the cohort does not form, the workbench simply waits
and reports nothing, which is why "the workbench never completed" is reported as a cohort problem rather
than a timeout.

The conformance test server is configured and started **first**, so its workbench is already listening when
the technology under test registers.

Two things are deliberately *not* configured:

* **No access services on the technology under test.** The workbench drives the repository services
  directly through the enterprise connector, so access services would add start-up time and moving parts
  without adding anything the workbench looks at.
* **No content packs.** Only `OpenMetadataTypes.omarchive` is loaded, because the repository needs the
  types before the workbench can ask it to create instances of them. The workbench builds its own test
  instances; the content packs would add a large amount of unrelated metadata to work around.

The conformance test server gets an in-memory local repository and its enterprise access configuration
automatically — `enableRepositoryConformanceSuiteWorkbench` sets both up as a side effect, along with the
server type — so neither is configured here.

One thing that *is* configured, and matters more here than it looks: both servers are given a **secrets
store** of their own, `src/test/resources/cts-fvt.omsecrets`, named by the `ctsFvtSecretsStore` placeholder.
The sibling suites name a file that does not exist, because `setBasicServerProperties` insists on a fully
specified secrets store connection and nothing ever reads it. This suite is the exception. A server that has
a secrets store gets one built into a connection for the `REST_BEARER_TOKEN` purpose and embedded in *every*
remote cohort member's connection by `OMRSEnterpriseConnectorManager` before the connector broker is asked
for a connector — which puts it squarely on the path the workbench takes to reach the technology under test,
and is the path the first defect below was found on. Naming a file that is not there leaves that path only
half-exercised, and logs `YAML-SECRETS-STORE-CONNECTOR-0001` once per registration attempt.

The collection it names supplies no token and no `tokenAPI`, deliberately. This platform has no user
directory and `CtsFvtSecurityConfig` installs a permit-all filter chain, so there is nothing to authenticate
to; with no token to find, the REST client connector sets no authorization header and calls the other server
unauthenticated, which is what this platform expects. What the file changes is that the store *resolves* —
the connection is built and read rather than failing on a missing file.

Both servers also have their **local server id** pinned, alongside the metadata collection ids. It is worth
knowing what that does now, because it is less than it once had to be.

A server's cohort consumers are identified to Apache Kafka by a caller id that becomes the `group.id`, and a
consumer group Kafka has never seen starts at `auto.offset.reset=latest`. That mattered here more than
anywhere else: the conformance test server starts first and asks the cohort for registration information
exactly once (`OMRS-AUDIT-0062`), so a registration published before its consumer is reading is stepped over
and never asked for again. The workbench then waits for a member that, as far as it is concerned, never
registered, and the run fails at the start-up timeout having recorded no test cases at all.

Two defects behind that are now fixed in the product rather than worked around here:

* **The cohort topics drew a new consumer group on every configuration.** `ConnectorConfigurationFactory`
  built the registration and types connections with a freshly generated UUID, and stamped whichever id it
  generated first into the properties map all three cohort connections were built from - so the instances
  topic inherited it too. A cohort topic's caller id is now `<server>.<cohort>.<category>`: the same on every
  restart, different for every member, and different for each of the three topics. This harness felt it far
  more than a deployed server does, because it clears its configuration at the start of every run and so was
  reconfigured - and given a new group - every time, where a server configured once keeps its id for good.
* **A consumer that found nothing to rewind to left its position unset.**
  `KafkaOpenMetadataEventConsumer` rewinds to the connector's start time on first partition assignment, but
  only when `offsetsForTimes` finds a message there; when it returned null it did nothing, so
  `auto.offset.reset` settled the position at the first fetch instead - at wherever the end of the log had
  moved to by then, stepping over anything published in between. It now pins the end as it stands at
  assignment.

So the ids pinned here no longer decide anything about the cohort: the cohort topics derive their own from
the server and cohort names. What the pinning still gives is a stable identity in the configuration document
and on the enterprise topic connection, and a server that rejoins as itself. **It has to happen before the
cohort is added** - `addCohortRegistration` builds the cohort's connections at the point it is called, from
the configuration document as it stands then.

If a run does fail this way, the harness says so precisely - no test cases recorded, rather than a timeout -
and the check worth making is whether the server that saw nothing logged any `OMRS-AUDIT-8006` at all. None
means it never received a cohort event, and the next question is whether its consumers were ever assigned a
partition: **a healthy run logs one `Querying for offset by timestamp` line per server per cohort topic, six
in all**, and the topic named on the line that is missing is the one that is deaf. `logback-test.xml` turns
the Kafka consumer's logging up to `INFO` so that trail exists at all - the two outcomes that matter, a
rewind having been needed and the correction having failed, are reported at `warn` by the connector itself,
but the branch that was taken is only visible at `INFO`.

`theCohortExchangedEvents` counts events **per server and per direction** rather than in total, and prints
the flow next to the result on every run:

```
cts-fvt: cohort event flow
  server                                     received       sent
  ctsFvtInMemoryConformanceServer                   0        151
  ctsFvtTutInMemoryStore                           74       4811
  incoming event types:
    NewEntityEvent                                   30
    ...
```

A total cannot tell a cohort that is exchanging nothing from one that is exchanging in one direction only,
and the one-way case is the one that actually happens - so a total of several thousand can look healthy
while half the cohort is deaf. The incoming event types are printed for the same reason: a cohort carrying
nothing but `NewEntityEvent` is a cohort whose refresh round trip is not working, and that does not show up
in a count.

## What it asserts

The suite produces the results; this module decides what counts as a pass.

* **Every mandatory profile is conformant.** These are the requirements a repository has to meet to avoid
  doing harm to the other repositories it shares metadata with. `CONFORMANT_NO_SUPPORT` still counts as
  conformant — it means the repository does not offer the capability but does not misbehave when asked.
* **No test case failed.**
* **Optional profiles are reported, not asserted.** A repository that does not implement an optional
  capability is still conformant, and failing the run for that would make the harness useless for
  measuring where the repository actually stands.
* **The changes to instances can be followed.** This is the one optional profile that is asserted: *Follow
  the changes to instances* must be `CONFORMANT_FULL_SUPPORT`. Both repositories this module runs against
  keep the versions of their instances and the metadata change feed is read from them, so "no support"
  here means `getInstanceChanges()` did not get through the OMRS REST API and client - which the suite
  itself would accept without comment.

Both servers send their audit log to the console and, through the SLF4J destination, to a single
`build/cts-fvt-data/logs/audit.log`. That file is what makes a run diagnosable: a conformance run is mostly
waiting, and when it waits forever the reason is always in the audit log - whether the cohort connected,
whether the remote member's registration arrived, and whether a connector could be built for it. Gradle
buffers a test JVM's console output until the task ends, so on a hung run the console alone tells you nothing
until it is too late to be useful. (The file-based audit log destination is deliberately not used: it writes
one file per record - hundreds during start-up alone.)

The full results are written to the run's own report directory — `conformance-summary.json` (profile by profile)
and `failed-test-cases.json` (every failed assertion, with the properties involved). Assertion messages
have room for the headline; a run that takes an hour deserves somewhere to put the rest.

## What it found

Standing this up was the test. Three defects had to be fixed before the workbench could run at all, and the
first of them broke cohort federation generally - not just the conformance suite. Running it repeatedly then
found four more, described after those, which is the point of a harness that can be run again and again.

### A broker whose group coordinator cannot commit, and what it looks like from here

Not an Egeria defect, and worth describing because it cost a day: everything about the cohort read as
healthy while one server heard nothing at all.

The symptom was that the conformance test server consumed no instance events. The technology under test
published some 4800 of them to the cohort's instances topic and the conformance test server processed none,
so `repository-entity-reference-copy-lifecycle-12` - *"reference entity refreshed"* - failed for every
entity type it ran against. Refresh is a round trip: the workbench asks the technology under test to
refresh a reference copy, it publishes a `RefreshEntityRequest`, and the home repository is supposed to
answer. The request was published and never consumed, so the workbench polled until `POLLING_OVERFLOW` and
the assertion failed on a timeout rather than a wrong answer.

`assertCondition` aborts the case it fails, and assertions `-18` *"reference entity re-homed"*, `-19` and
`-20` come after `-12` - so **`UPDATE_INSTANCE_HOME` was not being exercised at all** while the profile
still reported as conformant. That is the expensive part: not fourteen visible failures, but three
assertions that quietly stopped running.

The cause was in Apache Kafka, not in Egeria. Partition 31 of `__consumer_offsets` could not complete
coordinator writes, so every `SyncGroup` for a group whose id hashed to that partition failed with
`COORDINATOR_NOT_AVAILABLE`, rebalanced, and tried again for ever. Exactly one of the cohort's six consumer
groups landed on partition 31, which is why precisely one consumer on one topic on one server was deaf,
deterministically, run after run. The broker said so plainly once anyone looked:

```
[GroupCoordinator id=1 topic=__consumer_offsets partition=31] The write event
Timeout(tp=__consumer_offsets-31, key=group-size-counter) ... timed out after 5000ms. Rescheduling it.
```

Restarting the broker cleared it.

**What made it hard to see, and what to check first next time.** Everything upstream was correct and looked
it: three topics with the right names, the cohort event listener registered on all three by
`OMRSCohortManager`, and six distinct `<server>.<cohort>.<category>` consumer group ids. The cohort formed,
the workbench found the technology under test, and 7590 test cases passed. The partition on
`__consumer_offsets` had a leader and was in ISR, so `kafka-topics.sh --describe` and
`--unavailable-partitions` both reported it healthy.

In order of cost, the checks that settle it:

1. **The event flow printed by `theCohortExchangedEvents`** - a server with `received` at zero and `sent` in
   the hundreds is the whole diagnosis in one line.
2. **`kafka-consumer-groups.sh --describe --state`** for each cohort group. A working group is `Stable` with
   one member; the broken one did not exist at all (`GroupIdNotFoundException`), because it had never
   finished forming.
3. **The broker's own log**, for `group-size-counter ... timed out` and `COORDINATOR_NOT_AVAILABLE`. Other
   long-running consumers on the same partition are the giveaway that it is the broker rather than this
   suite - two integration daemons were on partition 31 at generation ~35,000, rebalancing every five
   seconds, and had been for days.
4. **The Kafka client's own logging**, `-Dcts.fvt.kafka.client.log.level=info`. `ConsumerConfig` prints the
   `group.id` each consumer was built with and `ConsumerCoordinator` prints the join and the assignment,
   which is what separates a consumer that never subscribed from one stuck in a rejoin loop. Egeria's own
   logging cannot tell those apart - both are a consumer that logs `Main loop started` and then goes quiet.

Two things that are *not* worth trying, both of which were: clearing the cohort registry stores, which
changes nothing because the servers do register successfully; and reverting `Improve Kafka rejoin logic`,
which is the only recent commit to touch this code and is not implicated - its changes are inside
`onPartitionsAssigned`, which never runs for a consumer that is never assigned anything.

**No server with a secrets store could call any remote cohort member.** When a server has a secrets store
configured, `OMRSEnterpriseConnectorManager` builds a secrets-store connection and attaches it to the remote
member's connection so it can authenticate. If the remote connection is already a `VirtualConnection` it adds
the secrets store to the existing embedded list; otherwise it wraps the plain connection in a new
`VirtualConnection` - and that branch never added the secrets store it had just built, setting an empty list
instead. The connector broker then rejected it: *"Virtual connection Local Repository Remote Connection has no
embedded connections"*. A remote member's connection always arrives from the cohort as a plain `Connection`,
so the wrapping branch is the normal path, not the edge case.

What made it hard to see is that everything *looked* healthy. Registration succeeded, the Kafka cohort topics
were created, both servers listed each other as remote members, and `connectionStatus` read `CONNECTED`. Only
the audit log said otherwise, once per registration attempt. The conformance workbench simply waited forever
for a technology under test that had, as far as the cohort was concerned, already joined.

**A restarted conformance server could not rejoin its own cohort.** Its local repository is in-memory and was
given a freshly generated metadata collection id on every start, while its cohort registry store is a file
that outlives the run - and lives under `data/servers`, outside `build`, so even a clean build leaves it in
place. The second run failed to start: *"the local metadata collection id has been changed ... since this
server registered with the cohort"*. Both servers now pin their ids through the administration services call
for it.

**The metadata collection id could not be set through the Java client.** That call sent the id as a
JSON-quoted string, and the endpoint - which binds it as an opaque `@RequestBody String` - stored it with the
quotation marks attached, answering 200 as it did so. The REST client connector now sends a string request
body as `text/plain`.

**A cohort member could be starved of every event it should have received.** Two servers joined the same
cohort and one of them received nothing at all for the whole run - no `OMRS-AUDIT-8006`, ever - while the
other worked normally. Its three cohort consumers never reached a partition assignment. The cohort topics
took a freshly generated UUID as their caller id on every configuration, so a reconfigured server drew a new
Kafka consumer group each time, and the factory stamped whichever id it generated first into the properties
map all three connections were built from. Caller ids are now `<server>.<cohort>.<category>` and the map is
copied per connection. This is invisible in a deployed server, which is configured once and keeps its id;
it took a harness that reconfigures every run to show it.

**A consumer with nothing to rewind to left its position unset.** The rewind on first partition assignment
only acted when `offsetsForTimes` found a message at or after the connector's start time. When it returned
null - the ordinary case - nothing was set, so `auto.offset.reset` resolved the position at the first fetch
rather than at assignment, stepping over whatever arrived in between. On a registration topic that is a
member's registration, sent once. Every branch of that decision, including the handler that swallowed a
failure, logged at `INFO` while Egeria's default root level is `warn`, so the whole mechanism was invisible
and a missed registration looked exactly like one that was never sent. Two of those messages are now `warn`.

**`findEntities` returned entity proxies as though they were entities.** The guard meant to drop them tested
`getEntityDetail() != null`, which is never false for a proxy - it builds an `EntityDetail` from any row it
is given. A proxy carries only the mandatory attributes, so returning one as an entity is wrong on its own
terms; it also made `findEntities` disagree with `countEntities`, which counts only what the repository is
answerable for.

**`countEntities` meant different things in different repositories.** The PostgreSQL repository counted the
instances it homes or replicates; the default implementation counted everything the equivalent `findEntities`
returned. The default is the one that was wrong: a federated count is the sum of what every member reports,
and an instance held as a reference copy by three members would be counted three times, with no way to undo
it afterwards because a count carries no GUIDs. The default now follows the same rule, and the conformance
suite's own assertions - which compared a count against a whole result set - now compare it against the part
the repository is answerable for.

## Prerequisites

* A reachable **PostgreSQL** server — `egeria-shared-postgres` by default.
* A reachable **Apache Kafka** broker — `egeria-shared-kafka` by default. It must be the broker's EXTERNAL
  listener (`localhost:9194`), not the internal one: this harness runs on the host rather than
  inside the docker network, and a client connecting on the internal listener is handed back an address it
  cannot resolve.

Both, along with how long the harness waits for the workbench, are set in
`src/test/resources/application.properties`.

## Timing and scope

A full repository workbench run works through every open metadata type against a real database, and it is
slow. A measured run was still working steadily after **95 minutes**, having recorded over **5000 test
cases** across 19 profiles — not stalled, just not finished. A later run against PostgreSQL was still going
when it hit the **6 hour** limit (`cts.fvt.workbench.timeout.seconds`), having recorded **7923 test cases
without a single failure** — so six hours is not enough to certify a repository outright, and a run that ends
that way is out of time rather than non-conformant.

Because of that, the suite does **not** run every type by default. `cts.fvt.workbench.entity.types` ships
scoped to a small set of types, which makes an ordinary run a quick check of a change rather than an
overnight job:

```
cts.fvt.workbench.entity.types=Process,LicenseType,GovernanceZone,ResourceProfileAnnotation
```

Those four are not an arbitrary sample. Between them they cover **every attribute type in the model** — the
primitives, the enumerations, the arrays and the maps — so a short run still exercises each way a value can
be stored, retrieved and matched, rather than being fast because it skips things.

That coverage is the point, and it is what decides how much of the model a run needs to cover:

* A repository that **maps open metadata onto a different schema of its own** has to be tested against every
  type, because each type is a separate piece of mapping and a type that has never been exercised has never
  been shown to map. Nothing short of the full model certifies one.
* A **native** repository — the in-memory and PostgreSQL repositories here — stores every type the same way.
  What varies between types is the *pattern*: the attribute types, and whether the value sits on an entity, a
  relationship or a classification. Covering the patterns therefore gives the same assurance as covering the
  types, at a fraction of the cost.

So the default is aimed at the native repositories this repository ships. Reach for the full model when
certifying a repository that maps to a foreign schema.

The relationship and classification types are named separately, in `cts.fvt.workbench.relationship.types`
(`License,AnnotationMatch,LabeledRelationship,MoreInformation`) and `cts.fvt.workbench.classification.types`
(`Anchors,ZoneMembershipProfile`). Left empty, they follow from the entity types:

* the named types are matched, and so is every **supertype** of each of them;
* a **relationship** type is tested when **both** of its ends are in that matched set;
* a **classification** type is tested when **any** of its valid entity types is in it.

That derived set is much larger than it looks: because the supertypes come too, naming a type low in the
hierarchy pulls `Referenceable` into the matched set, and with it every relationship whose two ends are both
`Referenceable`. Naming the relationship and classification types is what keeps a scoped run short. A type
named there still needs its entity types in the run.

Widen it, or empty it, for a fuller answer — any `cts.fvt.*` setting can be overridden for a single run from
the command line:

```
./gradlew :open-metadata-test:open-metadata-fvt:cts-fvt:test -PrunCtsFvtPostgres \
    -Dcts.fvt.workbench.entity.types=Process,LicenseType,GovernanceZone,ResourceProfileAnnotation,Asset
```

Emptying it tests every entity type in the model. That is what certifying a repository means, and it is the
only setting that certifies one — but give it an overnight window and raise the timeout to match:

```
./gradlew :open-metadata-test:open-metadata-fvt:cts-fvt:test -PrunCtsFvtPostgres \
    -Dcts.fvt.workbench.entity.types= -Dcts.fvt.workbench.timeout.seconds=86400
```

The run prints which types it was scoped to, so a report is never ambiguous about what it covered.

The harness prints the number of test cases recorded each time it checks, so a long run visibly moves. If it
does hit the limit, the failure distinguishes the two cases, because they have nothing to do with each other:

* **test cases recorded** — the workbench was working and ran out of time. Raise the limit.
* **no test cases at all** — the workbench never started, so it never got hold of the technology under test
  through the cohort. The audit log is where the cause is; `OMRS-AUDIT-0114` reports a remote member whose
  connection could not be used.

## Cleaning up

The cohort registry stores live in `data/servers/<server>/cohorts/`, **outside `build`** — a clean build does
not remove them. The harness removes both servers' registry stores at the start of every run, so that the
servers join the cohort afresh and exchange their type definitions, which some workbench test cases exist to
observe.

The technology under test stores metadata in the PostgreSQL schema `repository_ctsFvtTutMetadataStore`,
which persists between runs. The workbench expects to start from an empty repository, so the harness drops
that schema at the start of every PostgreSQL run.

Set `cts.fvt.repository.clear.down=false` to keep both the registry stores and the schema for inspection.

The cohort's Kafka topics are named under `egeria.omag.cts-fvt`, so they cannot be confused with, or
consumed by, anything else using the same broker.
