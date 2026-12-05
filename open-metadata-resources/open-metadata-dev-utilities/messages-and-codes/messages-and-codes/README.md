<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the Egeria project. -->


# Egeria Messages and Codes

Egeria practises *first failure data capture* (FFDC).  When something notable happens - whether it is a failure, a decision, or a step in a long-running process - the component involved raises a message that carries enough information to understand and act on the situation without having to reproduce it.

These pages document every message that Egeria can produce.  They are generated from the message set definitions in the Egeria source, so they always describe the messages of the release they are shipped with.


## The anatomy of a message

Every Egeria message is defined once, as a constant in a *message set*.  A message set is a java enum that implements one of the interfaces in the audit log framework's `org.odpi.openmetadata.frameworks.auditlog.messagesets` package.  Each message definition supplies the following fields.

| Field | Description |
|---|---|
| Message identifier | Uniquely identifies the message.  It is the value to search for in these pages when a message appears in a log or an error response.  The identifier never changes, even when the wording of the message is improved. |
| Message text | Describes what happened.  The `{0}`, `{1}` ... markers in the text show where the *message inserts* are placed.  The inserts carry the values - server names, element identifiers, exception messages - that are only known at the moment the message is raised. |
| System action | Describes what Egeria did as a result of the situation.  This is how to tell whether the request was abandoned, retried, or carried on regardless. |
| User action | Describes what the reader should do next.  For an informational message this is often "nothing"; for a failure it explains how to investigate and correct the problem. |
| Further reading | An optional link to the page on this site, or in the Egeria repository, that describes the component or concept the message is about.  Not every message has one.  Where a message does have a link, it travels with the message: it is written to the audit log record, and it is carried on the exception and in the error response of a REST API call. |
| Severity or HTTP error code | An audit log message carries a *severity* that says what kind of activity is being reported.  An exception message carries an *HTTP error code* so that the exception survives a REST API call. |


## Types of message

| Type | Message sets | Messages | Description |
|---|---|---|---|
| Exception messages | 0 | 0 | These messages are used to fill out the exceptions thrown by Egeria.  Each message carries an HTTP error code so that the exception can be faithfully passed across a REST API call and rebuilt by the client. |
| Audit log messages | 0 | 0 | These messages are written to the audit log destinations configured for the OMAG Server Platform.  Each message carries a severity that describes the type of activity being reported and is used to route the message to the appropriate audit log destinations. |
| Notification messages | 0 | 0 | These messages are the general purpose message sets.  They are used for message content that is neither an exception nor an audit log record - such as the notifications sent to a subscriber. |


## HTTP error codes

An exception message carries an HTTP error code so that an exception raised deep inside a server can be returned over a REST API call and rebuilt as the equivalent exception in the client.  The code also indicates who is best placed to fix the problem: the 4xx codes point at the caller's request, the 5xx codes at the server.

| Code | Meaning |
|---|---|
| 400 | Bad Request - the caller has supplied invalid parameters |
| 401 | Unauthorized - the caller is not authenticated |
| 403 | Forbidden - the caller is not authorized to perform this request |
| 404 | Not Found - the requested element does not exist |
| 405 | Method Not Allowed - this operation is not supported for this element |
| 409 | Conflict - the request clashes with the current state of the metadata |
| 410 | Gone - the requested element has been deleted |
| 422 | Unprocessable Content - the request is understood but cannot be carried out |
| 500 | Internal Server Error - an unexpected error occurred inside Egeria |
| 501 | Not Implemented - this function is not implemented by the called component |
| 503 | Service Unavailable - the service needed to process the request is not running |


## Where the messages come from

The message sets are grouped to match the part of Egeria that defines them.

| Area | Message sets | Messages | Description |
|---|---|---|---|


## Finding a message identifier

Every message identifier begins with a prefix that names the component that raised it.  Find the prefix in the table below to reach the page that documents the message.

| Message identifiers | Type | Messages | Message set |
|---|---|---|---|


----

*This page is generated from the message set definitions in the Egeria source by the [messages-and-codes](../open-metadata-resources/open-metadata-dev-utilities/messages-and-codes) utility.  Do not edit it by hand - change the message set and rebuild.*

License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the Egeria project.
