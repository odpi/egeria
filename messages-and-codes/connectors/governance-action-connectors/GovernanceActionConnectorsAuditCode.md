<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the Egeria project. -->


# GovernanceActionConnectorsAuditCode

The GovernanceActionConnectorsAuditCode is used to define the message content for the OMRS Audit Log.

|  |  |
|---|---|
| **Type of message** | Audit log messages |
| **Number of messages** | 67 |
| **Message identifiers begin** | `GOVERNANCE-ACTION-CONNECTORS-` |
| **Java class** | `org.odpi.openmetadata.adapters.connectors.governanceactions.ffdc.GovernanceActionConnectorsAuditCode` |
| **Module** | [open-metadata-implementation/adapters/open-connectors/governance-action-connectors](../../../open-metadata-implementation/adapters/open-connectors/governance-action-connectors) |
| **Source** | [GovernanceActionConnectorsAuditCode.java](../../../open-metadata-implementation/adapters/open-connectors/governance-action-connectors/src/main/java/org/odpi/openmetadata/adapters/connectors/governanceactions/ffdc/GovernanceActionConnectorsAuditCode.java) |


## Messages

| Message Id | Severity | Message |
|---|---|---|
| [GOVERNANCE-ACTION-CONNECTORS-0001](#governance-action-connectors-0001) | INFO | The {0} governance action service is copying source file {1} to destination file {2} |
| [GOVERNANCE-ACTION-CONNECTORS-0002](#governance-action-connectors-0002) | INFO | The {0} governance action service is moving source file {1} to destination file {2} |
| [GOVERNANCE-ACTION-CONNECTORS-0004](#governance-action-connectors-0004) | INFO | The {0} governance action service has created lineage from source {1} to process {2} to destination {3} |
| [GOVERNANCE-ACTION-CONNECTORS-0005](#governance-action-connectors-0005) | ERROR | The {0} governance action service has been called without a source file name to work with |
| [GOVERNANCE-ACTION-CONNECTORS-0006](#governance-action-connectors-0006) | ERROR | The {0} governance action service cannot provision file {1} to {2} destination folder using {3} file pattern |
| [GOVERNANCE-ACTION-CONNECTORS-0007](#governance-action-connectors-0007) | EXCEPTION | The {0} governance action service encountered an {1} exception when provisioning file {2} to {3} destination folder using the {4} file pattern.  The exception message included was {5} |
| [GOVERNANCE-ACTION-CONNECTORS-0008](#governance-action-connectors-0008) | EXCEPTION | The {0} governance action service encountered an {1} exception when attempting to retrieve the file path name from the attached endpoint.  The exception message included was {5} |
| [GOVERNANCE-ACTION-CONNECTORS-0009](#governance-action-connectors-0009) | INFO | The {0} governance action service is using the qualified name from the Folder asset as the path name: {1} |
| [GOVERNANCE-ACTION-CONNECTORS-0010](#governance-action-connectors-0010) | INFO | The {0} governance action service detected that asset {1} has no linked connection |
| [GOVERNANCE-ACTION-CONNECTORS-0011](#governance-action-connectors-0011) | INFO | The {0} governance action service detected that asset {1} has {2} linked connections for asset {3} and is not sure which one to use since they have inconsistent networkAddress properties in their endpoint |
| [GOVERNANCE-ACTION-CONNECTORS-0012](#governance-action-connectors-0012) | ERROR | The context for {0} governance action service returned a RelatedMetadataElement with a null related element: {1} |
| [GOVERNANCE-ACTION-CONNECTORS-0013](#governance-action-connectors-0013) | INFO | The {0} governance action service detected that asset {1} has no endpoint linked to connection {2} |
| [GOVERNANCE-ACTION-CONNECTORS-0014](#governance-action-connectors-0014) | ERROR | The {0} governance action service detected that asset {1} has a linked connection {2} with {3} linked endpoints which is not valid: {4} |
| [GOVERNANCE-ACTION-CONNECTORS-0015](#governance-action-connectors-0015) | INFO | The {0} governance action service detected that the endpoint {1} linked to connection {2} for asset {3} has no networkAddressProperty |
| [GOVERNANCE-ACTION-CONNECTORS-0016](#governance-action-connectors-0016) | INFO | The {0} governance action service received a {1} exception when it registered its completion status.  The exception message is: {2} |
| [GOVERNANCE-ACTION-CONNECTORS-0017](#governance-action-connectors-0017) | INFO | The {0} governance action service received a {1} exception when it registered a listener with the governance context.  The exception message is: {2} |
| [GOVERNANCE-ACTION-CONNECTORS-0018](#governance-action-connectors-0018) | ERROR | The {0} governance action service has no targets to operate on |
| [GOVERNANCE-ACTION-CONNECTORS-0019](#governance-action-connectors-0019) | INFO | The {0} governance action service has publishZones set to null |
| [GOVERNANCE-ACTION-CONNECTORS-0020](#governance-action-connectors-0020) | INFO | The {0} governance action service is publishing asset {1} to the following zones: {2} |
| [GOVERNANCE-ACTION-CONNECTORS-0021](#governance-action-connectors-0021) | INFO | The {0} governance action service is initiating governance action process {1} with request parameters {2} for action targets {3} |
| [GOVERNANCE-ACTION-CONNECTORS-0022](#governance-action-connectors-0022) | EXCEPTION | The {0} governance action service encountered an {1} exception initiating governance action process {2} with request parameters {3} for action targets {4}.  The exception message included was {5} |
| [GOVERNANCE-ACTION-CONNECTORS-0023](#governance-action-connectors-0023) | ERROR | The {0} governance action service cannot retrieve the template {1} configured in property {2}. |
| [GOVERNANCE-ACTION-CONNECTORS-0024](#governance-action-connectors-0024) | INFO | {0} |
| [GOVERNANCE-ACTION-CONNECTORS-0025](#governance-action-connectors-0025) | INFO | The {0} governance action service is attaching the retention classification to asset {1} with an archive time of {2} and a delete time of {3} |
| [GOVERNANCE-ACTION-CONNECTORS-0026](#governance-action-connectors-0026) | ERROR | The {0} governance action service has not been passed a steward as an action target |
| [GOVERNANCE-ACTION-CONNECTORS-0027](#governance-action-connectors-0027) | ERROR | The {0} governance action service has not been passed a survey report as an action target |
| [GOVERNANCE-ACTION-CONNECTORS-0028](#governance-action-connectors-0028) | INFO | No request for action annotations detected in survey report {0} |
| [GOVERNANCE-ACTION-CONNECTORS-0029](#governance-action-connectors-0029) | INFO | {0} request for action annotations detected in survey report {1} |
| [GOVERNANCE-ACTION-CONNECTORS-0030](#governance-action-connectors-0030) | ERROR | The {0} governance action service has not been passed the unique identifier of the server's template as a request parameter |
| [GOVERNANCE-ACTION-CONNECTORS-0031](#governance-action-connectors-0031) | ERROR | The {0} governance action service has not been passed the unique identifier of an integration connector as an action target |
| [GOVERNANCE-ACTION-CONNECTORS-0032](#governance-action-connectors-0032) | INFO | Integration connector {0} is now cataloging {1} server {2} |
| [GOVERNANCE-ACTION-CONNECTORS-0033](#governance-action-connectors-0033) | ERROR | The {0} governance action service has not been passed a {1} action target |
| [GOVERNANCE-ACTION-CONNECTORS-0034](#governance-action-connectors-0034) | INFO | The {0} governance action service has created a new {1} asset called {2} ({3}) |
| [GOVERNANCE-ACTION-CONNECTORS-0035](#governance-action-connectors-0035) | INFO | The {0} governance action service has deleted the {1} asset called {2} ({3}) |
| [GOVERNANCE-ACTION-CONNECTORS-0036](#governance-action-connectors-0036) | INFO | The {0} governance action service has determined that today is {1} |
| [GOVERNANCE-ACTION-CONNECTORS-0037](#governance-action-connectors-0037) | EXCEPTION | The governance service {0} received an unexpected {1} exception during method {2}; the error message was: {3} |
| [GOVERNANCE-ACTION-CONNECTORS-0038](#governance-action-connectors-0038) | INFO | The governance service {0} has completed successfully |
| [GOVERNANCE-ACTION-CONNECTORS-0039](#governance-action-connectors-0039) | ERROR | The {0} governance action service has not been passed a {1} request parameter |
| [GOVERNANCE-ACTION-CONNECTORS-0040](#governance-action-connectors-0040) | INFO | The {0} governance action service has created a new {1} digital subscription {2} for {3} {4} ({5}) requested by {6} {7} ({8}) |
| [GOVERNANCE-ACTION-CONNECTORS-0041](#governance-action-connectors-0041) | INFO | The {0} governance action service has delivered {1} record(s) of table {2} from {3} to {4}, of which {5} were new or changed |
| [GOVERNANCE-ACTION-CONNECTORS-0042](#governance-action-connectors-0042) | EXCEPTION | The {0} governance action service was unable to deliver table {1} from {2} to {3}: {4} exception with message {5} |
| [GOVERNANCE-ACTION-CONNECTORS-0043](#governance-action-connectors-0043) | INFO | The {0} governance action service has delivered all {1} table(s) of collection {2} to {3} |
| [GOVERNANCE-ACTION-CONNECTORS-0044](#governance-action-connectors-0044) | ERROR | The {0} governance action service delivered {1} of the {2} table(s) of collection {3} to {4}; the table(s) it could not deliver are: {5} |
| [GOVERNANCE-ACTION-CONNECTORS-0045](#governance-action-connectors-0045) | INFO | The {0} governance action service has recorded the lineage of its delivery from {1} through process {2} to {3}, with {4} column mapping(s) |
| [GOVERNANCE-ACTION-CONNECTORS-0046](#governance-action-connectors-0046) | EXCEPTION | The {0} governance action service delivered the data from {1} to {2} but was unable to record its lineage: {3} exception with message {4} |
| [GOVERNANCE-ACTION-CONNECTORS-0047](#governance-action-connectors-0047) | ERROR | The {0} governance action service has not been supplied with an owner in either its configuration properties or its request parameters |
| [GOVERNANCE-ACTION-CONNECTORS-0048](#governance-action-connectors-0048) | INFO | The {0} governance action service is setting the owner of element {1} to {2} (ownerTypeName={3}, ownerPropertyName={4}, userIds={5}) |
| [GOVERNANCE-ACTION-CONNECTORS-0049](#governance-action-connectors-0049) | ERROR | The {0} governance action service has not been supplied with an organization or a business capability in either its configuration properties or its request parameters |
| [GOVERNANCE-ACTION-CONNECTORS-0050](#governance-action-connectors-0050) | INFO | The {0} governance action service is setting the origin of element {1} to organization {2} (organizationPropertyName={3}) and business capability {4} (businessCapabilityPropertyName={5}) |
| [GOVERNANCE-ACTION-CONNECTORS-0051](#governance-action-connectors-0051) | ERROR | The {0} governance action service has not been supplied with any acceptable type names in either its configuration properties or its request parameters |
| [GOVERNANCE-ACTION-CONNECTORS-0052](#governance-action-connectors-0052) | INFO | The {0} governance action service has detected action targets that are not of an acceptable type: {1}.  The acceptable types are {2} |
| [GOVERNANCE-ACTION-CONNECTORS-0053](#governance-action-connectors-0053) | INFO | The {0} governance action service is checking the governance zones and anchor ownership held in the Anchors classifications of {1} |
| [GOVERNANCE-ACTION-CONNECTORS-0054](#governance-action-connectors-0054) | INFO | The {0} governance action service has corrected the governance zones in {1} Anchors classifications |
| [GOVERNANCE-ACTION-CONNECTORS-0055](#governance-action-connectors-0055) | ERROR | The {0} governance action service could not check or correct every Anchors classification of {1}: {2} |
| [GOVERNANCE-ACTION-CONNECTORS-0056](#governance-action-connectors-0056) | INFO | The {0} watchdog action service is waiting for {1} to dos to finish: {2} |
| [GOVERNANCE-ACTION-CONNECTORS-0057](#governance-action-connectors-0057) | INFO | The {0} watchdog action service has detected that every to do it was waiting for has been completed: {1} |
| [GOVERNANCE-ACTION-CONNECTORS-0058](#governance-action-connectors-0058) | INFO | The {0} watchdog action service has detected that every to do it was waiting for has finished, but these were not completed: {1} |
| [GOVERNANCE-ACTION-CONNECTORS-0059](#governance-action-connectors-0059) | INFO | The {0} watchdog action service has not been supplied with any to dos to wait for |
| [GOVERNANCE-ACTION-CONNECTORS-0060](#governance-action-connectors-0060) | ERROR | The {0} governance action service can not look for duplicates of action target {1} because it does not have a qualified name |
| [GOVERNANCE-ACTION-CONNECTORS-0061](#governance-action-connectors-0061) | INFO | The {0} governance action service has linked element {1} to its peer duplicate {2} because they both have the qualified name {3} |
| [GOVERNANCE-ACTION-CONNECTORS-0062](#governance-action-connectors-0062) | INFO | The {0} governance action service has output the {1} guard for action target {2} of type {3} |
| [GOVERNANCE-ACTION-CONNECTORS-0063](#governance-action-connectors-0063) | INFO | The {0} governance action service has detected that action target {1} of type {2} does not match any of the candidate types {3} |
| [GOVERNANCE-ACTION-CONNECTORS-0064](#governance-action-connectors-0064) | ERROR | The {0} governance action service has been passed {1} action targets but can only work with one: {2} |
| [GOVERNANCE-ACTION-CONNECTORS-0065](#governance-action-connectors-0065) | INFO | The {0} governance action service has recorded decision {1} ({2}) with disposition {3}; it is about {4} element(s) and {5} element(s) were assessed in making it |
| [GOVERNANCE-ACTION-CONNECTORS-0066](#governance-action-connectors-0066) | INFO | The {0} governance action service has cascaded zones {1} down from {2} action target(s): {3} element(s) beneath them were changed, {4} already had these zones and {5} were left alone, with everything beneath them, because they are in a protected zone: {6} |
| [GOVERNANCE-ACTION-CONNECTORS-0067](#governance-action-connectors-0067) | INFO | The {0} governance action service has resolved {1} missing resource request(s) for action as {2} on behalf of {3}; {4} element(s) were archived |
| [GOVERNANCE-ACTION-CONNECTORS-0068](#governance-action-connectors-0068) | INFO | The {0} governance action service has assessed {1} element(s): {2} can be regenerated, {3} can not, {4} are not established, {5} are not derived and {6} were left with the assessment that a steward made |

----

### GOVERNANCE-ACTION-CONNECTORS-0001

> The {0} governance action service is copying source file {1} to destination file {2}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.COPY_FILE` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The provisioning governance action service connector is designed to deploy files on request.  This message confirms that a file has been copied.

**User action**

No specific action is required.  This message is to log that a copy provisioning action has taken place.


----

### GOVERNANCE-ACTION-CONNECTORS-0002

> The {0} governance action service is moving source file {1} to destination file {2}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.MOVE_FILE` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The provisioning governance action service connector is designed to deploy files on request.  This message confirms that a file has been moved.

**User action**

No specific action is required.  This message is to log that a move provisioning action has taken place.


----

### GOVERNANCE-ACTION-CONNECTORS-0004

> The {0} governance action service has created lineage from source {1} to process {2} to destination {3}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.CREATED_LINEAGE` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The provisioning governance action service connector has created lineage to cover the data movement it has just performed.

**User action**

Validate that the lineage is being created between the correct metadata elements.


----

### GOVERNANCE-ACTION-CONNECTORS-0005

> The {0} governance action service has been called without a source file name to work with

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_SOURCE_FILE_NAME` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The provisioning governance action service connector is designed to manage files on request.  It cannot operate without the name of the source file and so it terminates with a FAILED completion status.

**User action**

The source file is passed to the governance action service through the request parameters or via the TargetForAction relationship.  Correct the information passed to the governance service and rerun the request.


----

### GOVERNANCE-ACTION-CONNECTORS-0006

> The {0} governance action service cannot provision file {1} to {2} destination folder using {3} file pattern

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.FILE_PATTERN_FULL` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

This message is logged and the governance action is marked as failed

**User action**

Since no exception occurred it means that there are currently files already occupying all the possible file names allowed by the file pattern.  Files in the destination folder need to be deleted or this connector needs to be reconfigured with a new destination folder or file pattern.


----

### GOVERNANCE-ACTION-CONNECTORS-0007

> The {0} governance action service encountered an {1} exception when provisioning file {2} to {3} destination folder using the {4} file pattern.  The exception message included was {5}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.FILE_PROVISIONING_EXCEPTION` |
| **Severity** | EXCEPTION - An unexpected exception occurred. Details of the exception and stack trace are included in the log record. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The exception is logged.  More messages may follow if follow on attempts are made to provision the file.  These can help to determine how to recover from this error.

**User action**

This message contains the exception that was the original cause of the problem. Use the information from the exception stack trace to determine why the connector is not able to access the directory and resolve that issue.  Use the messages that were subsequently logged during the error handling to discover how to re-run the file provisioning service once the original cause of the error has been corrected.


----

### GOVERNANCE-ACTION-CONNECTORS-0008

> The {0} governance action service encountered an {1} exception when attempting to retrieve the file path name from the attached endpoint.  The exception message included was {5}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.ENDPOINT_EXCEPTION` |
| **Severity** | EXCEPTION - An unexpected exception occurred. Details of the exception and stack trace are included in the log record. |
| **Message inserts** | `{0}`, `{1}`, `{5}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action connector will use the qualified name of the asset as the path name to work with

**User action**

This message contains the exception that was the original cause of the problem. If using the qualified name is not working, use the information from the exception stack trace to determine why the connector is not able to access the endpoint and resolve that issue.  Use the messages that were subsequently logged during the error handling to discover how to re-run the governance action service once the file path name on the attached endpoint has been corrected.


----

### GOVERNANCE-ACTION-CONNECTORS-0009

> The {0} governance action service is using the qualified name from the Folder asset as the path name: {1}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.QUALIFIED_NAME_PATH_NAME` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action connector will use the qualified name of the asset as the path name to work with.

**User action**

Validate that the qualified name is a good choice for the path name.  If it is not, add a connection with an endpoint that has the desired path in its networkAddress property.


----

### GOVERNANCE-ACTION-CONNECTORS-0010

> The {0} governance action service detected that asset {1} has no linked connection

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_LINKED_CONNECTION` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

Since the asset has no connection, the governance action connector will use the qualified name of the asset as the path name to work with.

**User action**

The governance action service will next produce the GOVERNANCE-ACTION-CONNECTORS-0006 message with the qualified name.  Follow the instructions for this message.


----

### GOVERNANCE-ACTION-CONNECTORS-0011

> The {0} governance action service detected that asset {1} has {2} linked connections for asset {3} and is not sure which one to use since they have inconsistent networkAddress properties in their endpoint

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.TOO_MANY_CONNECTIONS` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

Since the governance action service cannot choose an appropriate endpoint, it will use the qualified name of the asset as the path name to work with.

**User action**

The governance action service will next produce the GOVERNANCE-ACTION-CONNECTORS-0006 message with the qualified name embedded in it.  Follow the instructions for this message.


----

### GOVERNANCE-ACTION-CONNECTORS-0012

> The context for {0} governance action service returned a RelatedMetadataElement with a null related element: {1}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_RELATED_ASSET` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service stops attempting extract the path name from the connection and will use the qualified name of the asset as the path name to work with.

**User action**

The governance action service will write the GOVERNANCE-ACTION-CONNECTORS-0006 message with the qualified name embedded in it.  Follow the instructions for this message.  Also investigate why the related element returned a null related element.  This is a logic error in the context or one of its underlying services.


----

### GOVERNANCE-ACTION-CONNECTORS-0013

> The {0} governance action service detected that asset {1} has no endpoint linked to connection {2}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_LINKED_ENDPOINT` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

Since the asset's connection has no endpoint, the governance action connector will use the qualified name of the asset as the path name to work with.

**User action**

The governance action service will next write out the GOVERNANCE-ACTION-CONNECTORS-0006 message with the qualified name.  Follow the instructions for this message.


----

### GOVERNANCE-ACTION-CONNECTORS-0014

> The {0} governance action service detected that asset {1} has a linked connection {2} with {3} linked endpoints which is not valid: {4}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.TOO_MANY_ENDPOINTS` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service ignores this connection.

**User action**

The governance action service will search for additional connections.


----

### GOVERNANCE-ACTION-CONNECTORS-0015

> The {0} governance action service detected that the endpoint {1} linked to connection {2} for asset {3} has no networkAddressProperty

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_NETWORK_ADDRESS` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

Since the asset's connection has no networkAddress in its endpoint, the governance action connector will use the qualified name of the asset as the path name to work with.

**User action**

The governance action service will log the GOVERNANCE-ACTION-CONNECTORS-0006 message with the qualified name.  Follow the instructions for this message.


----

### GOVERNANCE-ACTION-CONNECTORS-0016

> The {0} governance action service received a {1} exception when it registered its completion status.  The exception message is: {2}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.UNABLE_TO_SET_COMPLETION_STATUS` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action throws a GovernanceServiceException in the hope that the hosting server is able to clean up.

**User action**

Review the exception messages that are logged about the same time as one of them will point to the root cause of the error.


----

### GOVERNANCE-ACTION-CONNECTORS-0017

> The {0} governance action service received a {1} exception when it registered a listener with the governance context.  The exception message is: {2}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.UNABLE_TO_REGISTER_LISTENER` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service throws a GovernanceServiceException.

**User action**

This is likely to be a configuration error.  Review the description of the exception's message to understand what is not set up correctly and and follow its instructions.


----

### GOVERNANCE-ACTION-CONNECTORS-0018

> The {0} governance action service has no targets to operate on

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_TARGETS` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service returns an INVALID completion status because it has nothing to work on.

**User action**

This is an error in the way that the governance action service has been called.Identify the way it was called which could be a direct invocation through the initiateGovernanceAction() method,or as part of a governance action process.  Then correct this approach so that an action target is set up.


----

### GOVERNANCE-ACTION-CONNECTORS-0019

> The {0} governance action service has publishZones set to null

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_ZONES` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service will remove the AssetZoneMembership classification from the action target elements so that they are visible to all.

**User action**

Verify that this is the intended behaviour.  If zones are needed, the zone names are passed as a configuration property or as a request parameter.  Either method can provide a valid list of zone names expressed as a comma separated list (for example: zone1,zone2) that will control the visibility of the asset.


----

### GOVERNANCE-ACTION-CONNECTORS-0020

> The {0} governance action service is publishing asset {1} to the following zones: {2}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.SETTING_ZONES` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

This governance action service completes normally.

**User action**

Validate that these are the intended zones.


----

### GOVERNANCE-ACTION-CONNECTORS-0021

> The {0} governance action service is initiating governance action process {1} with request parameters {2} for action targets {3}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.INITIATE_PROCESS` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The request is sent to the partner metadata server and executed.  This results in governance services running on one or more engine host servers.

**User action**

Validate that the call to the process has the expected parameters and executes successfully.


----

### GOVERNANCE-ACTION-CONNECTORS-0022

> The {0} governance action service encountered an {1} exception initiating governance action process {2} with request parameters {3} for action targets {4}.  The exception message included was {5}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.INITIATE_PROCESS_EXCEPTION` |
| **Severity** | EXCEPTION - An unexpected exception occurred. Details of the exception and stack trace are included in the log record. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The exception is logged.  More messages may follow if follow on attempts are made to initiate the process.  These can help to determine how to recover from this error.

**User action**

This message contains the exception that was the original cause of the problem. Use the information from the exception stack trace to determine why the connector is not able to initiate the process and resolve that issue.  Use the messages that were subsequently logged during the error handling to discover how to re-run the governance action process once the original cause of the error has been corrected.


----

### GOVERNANCE-ACTION-CONNECTORS-0023

> The {0} governance action service cannot retrieve the template {1} configured in property {2}.

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.MISSING_TEMPLATE` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The asset is created with the supplied parameters.

**User action**

Determine whether the template name is specified incorrectly, or if the name is correct, why it is not accessible to governance service.  Once the situation has been corrected, future assets will be created with the right template.  However this asset may need some remediation to add the values that would have been added by the template.


----

### GOVERNANCE-ACTION-CONNECTORS-0024

> {0}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.BLANK_INFO_LOG_MESSAGE` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The message is supplied by the caller.

**User action**

Look at the message text to understand any actions.


----

### GOVERNANCE-ACTION-CONNECTORS-0025

> The {0} governance action service is attaching the retention classification to asset {1} with an archive time of {2} and a delete time of {3}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.SETTING_RETENTION` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

This governance action service completes normally once the retention classification is attached.

**User action**

Validate that these are the intended retention dates.


----

### GOVERNANCE-ACTION-CONNECTORS-0026

> The {0} governance action service has not been passed a steward as an action target

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_STEWARD` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service will stop with a completion status of INVALID.

**User action**

Rerun the request, but this time add a steward action target.


----

### GOVERNANCE-ACTION-CONNECTORS-0027

> The {0} governance action service has not been passed a survey report as an action target

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_SURVEY_REPORT` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service will end with a completion status of INVALID.

**User action**

Rerun the request, but this time add a survey report action target.


----

### GOVERNANCE-ACTION-CONNECTORS-0028

> No request for action annotations detected in survey report {0}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_RFAS` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service will stop with a completion status of ACTIONED.

**User action**

No action is required since the survey completed successfully.


----

### GOVERNANCE-ACTION-CONNECTORS-0029

> {0} request for action annotations detected in survey report {1}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.RFAS_DETECTED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service will stop with a completion status of ACTIONED. A ToDo has been created for each Request for Action annotation to notify the appropriate steward.

**User action**

Instructions for the action to take are in the Todos and the attached requests for action.


----

### GOVERNANCE-ACTION-CONNECTORS-0030

> The {0} governance action service has not been passed the unique identifier of the server's template as a request parameter

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_TEMPLATE_GUID` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service will terminate with a completion status of INVALID.

**User action**

Rerun the request, but this time add a templateGUID request parameter.


----

### GOVERNANCE-ACTION-CONNECTORS-0031

> The {0} governance action service has not been passed the unique identifier of an integration connector as an action target

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_CONNECTOR` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service will immediately end with a completion status of INVALID.

**User action**

Rerun the request, but this time add an integrationConnector action target.


----

### GOVERNANCE-ACTION-CONNECTORS-0032

> Integration connector {0} is now cataloging {1} server {2}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.CONNECTOR_CONFIGURED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service has completed the setup of the integration connector.  It will exit with a completion status of ACTIONED.

**User action**

Check that the integration connector is able to contact the server and the cataloguing is operating as expected.


----

### GOVERNANCE-ACTION-CONNECTORS-0033

> The {0} governance action service has not been passed a {1} action target

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.MISSING_ACTION_TARGET` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service returns an INVALID completion status because a required action target is missing.

**User action**

This is an error in the way that the governance action service has been called since a vital piece of information is missing.Identify the way it was called which could be a direct invocation through the initiateGovernanceAction() method,or as part of a governance action process.  Then correct this approach so that this action target is set up.


----

### GOVERNANCE-ACTION-CONNECTORS-0034

> The {0} governance action service has created a new {1} asset called {2} ({3})

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NEW_ASSET_CREATED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service returns an ACTIONED completion status once the new asset is catalogued.

**User action**

Ensure follow-on uses of the asset are successful.


----

### GOVERNANCE-ACTION-CONNECTORS-0035

> The {0} governance action service has deleted the {1} asset called {2} ({3})

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NEW_ASSET_DELETED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service returns an ACTIONED completion status once the asset has been removed from the catalog.

**User action**

Ensure follow-on uses of the asset GUID are successful.


----

### GOVERNANCE-ACTION-CONNECTORS-0036

> The {0} governance action service has determined that today is {1}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.DAY_OF_THE_WEEK` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service has completed successfully.

**User action**

Ensure follow-on uses of the day of the week are successful.


----

### GOVERNANCE-ACTION-CONNECTORS-0037

> The governance service {0} received an unexpected {1} exception during method {2}; the error message was: {3}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.UNEXPECTED_EXCEPTION` |
| **Severity** | EXCEPTION - An unexpected exception occurred. Details of the exception and stack trace are included in the log record. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The service cannot process the current request.

**User action**

Use the details from the error message to determine the cause of the error and retry the request once it is resolved.


----

### GOVERNANCE-ACTION-CONNECTORS-0038

> The governance service {0} has completed successfully

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.SERVICE_COMPLETED_SUCCESSFULLY` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The service is shutting down.

**User action**

No action is required except to validate that the shutdown is occurring at an appropriate time.


----

### GOVERNANCE-ACTION-CONNECTORS-0039

> The {0} governance action service has not been passed a {1} request parameter

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.MISSING_REQUEST_PARAMETER` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service returns an INVALID completion status with this message.

**User action**

This is an error in the way that the governance action service has been called since a vital piece of information is missing.Identify the way it was called which could be a direct invocation through the initiateGovernanceAction() method,or as part of a governance action process.  Then correct this approach so that this request parameter is set up.


----

### GOVERNANCE-ACTION-CONNECTORS-0040

> The {0} governance action service has created a new {1} digital subscription {2} for {3} {4} ({5}) requested by {6} {7} ({8})

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NEW_SUBSCRIPTION_CREATED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}`, `{6}`, `{7}`, `{8}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service returns an ACTIONED completion status with this subscription as a new action target.

**User action**

Ensure follow-on uses of the subscription are successful.


----

### GOVERNANCE-ACTION-CONNECTORS-0041

> The {0} governance action service has delivered {1} record(s) of table {2} from {3} to {4}, of which {5} were new or changed

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.TABLE_PROVISIONED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The destination now holds exactly the table's records.  When the destination can be read back, only the records that are new or differ from the earlier delivery are written, so delivering a table that has not changed writes nothing.

**User action**

No action is required.  This message records what was delivered.


----

### GOVERNANCE-ACTION-CONNECTORS-0042

> The {0} governance action service was unable to deliver table {1} from {2} to {3}: {4} exception with message {5}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.TABLE_PROVISIONING_FAILED` |
| **Severity** | EXCEPTION - An unexpected exception occurred. Details of the exception and stack trace are included in the log record. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The table is left as it was.  Where the source is a collection of tables, the service carries on with the remaining tables and reports the failure in its completion status.

**User action**

Use the details from the error message to determine why the table could not be delivered and correct the problem.  The next delivery will try again.


----

### GOVERNANCE-ACTION-CONNECTORS-0043

> The {0} governance action service has delivered all {1} table(s) of collection {2} to {3}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.COLLECTION_PROVISIONED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

Every table the source collection offers has been delivered.

**User action**

No action is required.  This message records that the whole collection was delivered; the tables themselves are listed in the preceding messages.


----

### GOVERNANCE-ACTION-CONNECTORS-0044

> The {0} governance action service delivered {1} of the {2} table(s) of collection {3} to {4}; the table(s) it could not deliver are: {5}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.COLLECTION_PARTIALLY_PROVISIONED` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The tables that could be delivered have been.  The service completes with a failed status so that the shortfall is visible.

**User action**

Each table that could not be delivered has its own exception message in the audit log.  Correct the problems and the next delivery will try again.


----

### GOVERNANCE-ACTION-CONNECTORS-0045

> The {0} governance action service has recorded the lineage of its delivery from {1} through process {2} to {3}, with {4} column mapping(s)

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.PROVISIONING_LINEAGE_CREATED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |
| **Further reading** | <https://egeria-project.org/features/lineage-management/overview/> |

**System action**

The data flows from the source through the process to the destination are in place, along with a data mapping for each delivered column that is catalogued in both the source and the destination.  Relationships left by earlier deliveries are reused rather than repeated.

**User action**

No action is required.  If column mappings were expected and there are none, check that the schemas of both data sets are catalogued.


----

### GOVERNANCE-ACTION-CONNECTORS-0046

> The {0} governance action service delivered the data from {1} to {2} but was unable to record its lineage: {3} exception with message {4}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.PROVISIONING_LINEAGE_FAILED` |
| **Severity** | EXCEPTION - An unexpected exception occurred. Details of the exception and stack trace are included in the log record. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |
| **Further reading** | <https://egeria-project.org/features/lineage-management/overview/> |

**System action**

The delivery stands and the service completes with the status of the delivery.  The lineage for this delivery is missing or incomplete.

**User action**

Use the details from the error message to determine why the lineage could not be recorded and correct the problem.  The next delivery records the lineage again.


----

### GOVERNANCE-ACTION-CONNECTORS-0047

> The {0} governance action service has not been supplied with an owner in either its configuration properties or its request parameters

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_OWNER` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service returns an INVALID completion status without setting the Ownership classification on any of its action targets.

**User action**

Set the owner property in the configuration properties of the governance action service's connection, or pass it as a request parameter, and then rerun the request.


----

### GOVERNANCE-ACTION-CONNECTORS-0048

> The {0} governance action service is setting the owner of element {1} to {2} (ownerTypeName={3}, ownerPropertyName={4}, userIds={5})

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.SETTING_OWNER` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service replaces any existing Ownership classification on the element with one holding these values.

**User action**

Validate that this is the intended owner.


----

### GOVERNANCE-ACTION-CONNECTORS-0049

> The {0} governance action service has not been supplied with an organization or a business capability in either its configuration properties or its request parameters

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_ORIGIN` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service returns an INVALID completion status without setting the DigitalResourceOrigin classification on any of its action targets.

**User action**

Set the organization and/or businessCapability property in the configuration properties of the governance action service's connection, or pass them as request parameters, and then rerun the request.


----

### GOVERNANCE-ACTION-CONNECTORS-0050

> The {0} governance action service is setting the origin of element {1} to organization {2} (organizationPropertyName={3}) and business capability {4} (businessCapabilityPropertyName={5})

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.SETTING_ORIGIN` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service replaces any existing DigitalResourceOrigin classification on the element with one holding these values.

**User action**

Validate that this is the intended origin.


----

### GOVERNANCE-ACTION-CONNECTORS-0051

> The {0} governance action service has not been supplied with any acceptable type names in either its configuration properties or its request parameters

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_ACCEPTABLE_TYPE_NAMES` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service returns an INVALID completion status without checking the type of its action targets.

**User action**

Set the acceptableTypeNames property in the configuration properties of the governance action service's connection, or pass it as a request parameter, and then rerun the request.


----

### GOVERNANCE-ACTION-CONNECTORS-0052

> The {0} governance action service has detected action targets that are not of an acceptable type: {1}.  The acceptable types are {2}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.UNACCEPTABLE_TYPE` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service returns an ACTIONED completion status with the type-not-detected guard.

**User action**

Validate that the governance action process is responding to the guard as expected.


----

### GOVERNANCE-ACTION-CONNECTORS-0053

> The {0} governance action service is checking the governance zones and anchor ownership held in the Anchors classifications of {1}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.CHECKING_ANCHORS_ZONES` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}` |
| **Further reading** | <https://egeria-project.org/features/governance-zoning/overview/> |

**System action**

The governance action service asks the metadata access server to compare the zones and ownership held in each Anchors classification with the zones that govern its element and the ownership of its anchor, and to correct those that differ.

**User action**

No action is required.  Checking the whole repository reads every anchored element, so it may take some time.


----

### GOVERNANCE-ACTION-CONNECTORS-0054

> The {0} governance action service has corrected the governance zones in {1} Anchors classifications

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.ANCHORS_ZONES_CORRECTED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}` |
| **Further reading** | <https://egeria-project.org/features/governance-zoning/overview/> |

**System action**

The Anchors classifications that were checked now hold the zones that govern their elements.

**User action**

Run the service again until it corrects none, so that searches filtered by governance zone return every element each user may read.


----

### GOVERNANCE-ACTION-CONNECTORS-0055

> The {0} governance action service could not check or correct every Anchors classification of {1}: {2}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.ANCHORS_ZONES_NOT_CORRECTED` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |
| **Further reading** | <https://egeria-project.org/features/governance-zoning/overview/> |

**System action**

The service carries on with any remaining action targets, and completes with the anchors-zones-resync-failed guard.  The corrections that could be made have been saved.  Elements that were not corrected still have out-of-date zones, so a search filtered by governance zone may leave them out.

**User action**

The metadata access server's audit log has an OMAG-GENERIC-HANDLERS-0001 message for each element it could not correct, with the cause.  Correct each cause, for example by connecting the cohort member that owns the classification, then run the service again.


----

### GOVERNANCE-ACTION-CONNECTORS-0056

> The {0} watchdog action service is waiting for {1} to dos to finish: {2}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.WAITING_FOR_TO_DOS` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |
| **Further reading** | <https://egeria-project.org/concepts/to-do/> |

**System action**

The watchdog action service listens for changes to these to dos.  It completes when each of them has a finished activity status or has been deleted.

**User action**

No action is required.  The stewards assigned to the to dos need to complete them.


----

### GOVERNANCE-ACTION-CONNECTORS-0057

> The {0} watchdog action service has detected that every to do it was waiting for has been completed: {1}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.TO_DOS_COMPLETED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}` |
| **Further reading** | <https://egeria-project.org/concepts/to-do/> |

**System action**

The watchdog action service returns an ACTIONED completion status with the to-dos-completed guard.

**User action**

No action is required.


----

### GOVERNANCE-ACTION-CONNECTORS-0058

> The {0} watchdog action service has detected that every to do it was waiting for has finished, but these were not completed: {1}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.TO_DOS_NOT_COMPLETED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}` |
| **Further reading** | <https://egeria-project.org/concepts/to-do/> |

**System action**

The watchdog action service returns an ACTIONED completion status with the to-dos-not-completed guard.  A to do that was abandoned, cancelled, ignored, failed, marked invalid or deleted is not completed.

**User action**

Review the to dos that were not completed to understand why the stewards did not complete them, and validate that the governance action process is responding to the to-dos-not-completed guard as expected.


----

### GOVERNANCE-ACTION-CONNECTORS-0059

> The {0} watchdog action service has not been supplied with any to dos to wait for

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_TO_DOS` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}` |
| **Further reading** | <https://egeria-project.org/concepts/to-do/> |

**System action**

The watchdog action service returns an ACTIONED completion status with the no-to-dos guard.  The to dos are the action targets named stewardAction and any other action targets that are ToDo elements.

**User action**

If to dos were expected, check that the previous step in the governance action process passed them on as action targets.


----

### GOVERNANCE-ACTION-CONNECTORS-0060

> The {0} governance action service can not look for duplicates of action target {1} because it does not have a qualified name

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.NO_QUALIFIED_NAME` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service returns an INVALID completion status with the invalid-action-target-type guard without searching for duplicates.

**User action**

Check that the action target passed to the governance action service is a Referenceable element with a qualified name, and then rerun the request.


----

### GOVERNANCE-ACTION-CONNECTORS-0061

> The {0} governance action service has linked element {1} to its peer duplicate {2} because they both have the qualified name {3}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.PEER_DUPLICATE_LINKED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service has created a PeerDuplicateLink relationship between the elements and has set the KnownDuplicate classification on both of them.

**User action**

Validate that the elements describe the same thing, and remove the PeerDuplicateLink relationship if they do not.


----

### GOVERNANCE-ACTION-CONNECTORS-0062

> The {0} governance action service has output the {1} guard for action target {2} of type {3}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.TYPE_CAST` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service returns an ACTIONED completion status with the type name as its guard.

**User action**

No action is required.  If this type of element is expected, validate that the governance action process has a next step for this guard.


----

### GOVERNANCE-ACTION-CONNECTORS-0063

> The {0} governance action service has detected that action target {1} of type {2} does not match any of the candidate types {3}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.TYPE_NOT_LISTED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service returns an ACTIONED completion status with the type-not-listed guard.

**User action**

Validate that the governance action process is responding to the guard as expected, or add the type, or one of its super types, to the candidateTypeNames property.


----

### GOVERNANCE-ACTION-CONNECTORS-0064

> The {0} governance action service has been passed {1} action targets but can only work with one: {2}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.MULTIPLE_TARGETS` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service returns an INVALID completion status with the multiple-targets-detected guard without choosing a guard for any of the action targets.

**User action**

Change the governance action process, or the call to initiate the governance action, so that the service is passed a single action target, and then rerun the request.


----

### GOVERNANCE-ACTION-CONNECTORS-0065

> The {0} governance action service has recorded decision {1} ({2}) with disposition {3}; it is about {4} element(s) and {5} element(s) were assessed in making it

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.DECISION_RECORDED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The governance action service returns an ACTIONED completion status with the decision-recorded guard, and passes the decision on as the decision action target.

**User action**

No specific action is required.  The decision can be found from any of the elements that it is linked to.


----

### GOVERNANCE-ACTION-CONNECTORS-0066

> The {0} governance action service has cascaded zones {1} down from {2} action target(s): {3} element(s) beneath them were changed, {4} already had these zones and {5} were left alone, with everything beneath them, because they are in a protected zone: {6}

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.ZONES_CASCADED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}`, `{6}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The folders and files in each folder, and the members of each collection, that the service was given have been moved to the same zones as the action target, all the way down.  The elements in a protected zone, such as quarantine, keep their zones.

**User action**

Validate that these are the intended zones.  The elements that were left alone need their own request once the reason that they are in a protected zone has been dealt with.


----

### GOVERNANCE-ACTION-CONNECTORS-0067

> The {0} governance action service has resolved {1} missing resource request(s) for action as {2} on behalf of {3}; {4} element(s) were archived

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.MISSING_RESOURCE_RESOLVED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

The resolution, who made it and when are recorded in each request for action.  When the resolution is confirmed, the element whose resource has gone, and the folders, files and data sets catalogued beneath it, are archived.  When it is dismissed, nothing else changes and the connector that reported the missing resource leaves the element alone.

**User action**

No specific action is required.


----

### GOVERNANCE-ACTION-CONNECTORS-0068

> The {0} governance action service has assessed {1} element(s): {2} can be regenerated, {3} can not, {4} are not established, {5} are not derived and {6} were left with the assessment that a steward made

|  |  |
|---|---|
| **Java constant** | `GovernanceActionConnectorsAuditCode.REGENERABILITY_ASSESSED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}`, `{6}` |
| **Further reading** | <https://egeria-project.org/concepts/governance-action-service/> |

**System action**

For each element, the service looked in the lineage for the process that produces it, and counted the inputs to that process by whether their real-world resource is present, has gone, or has not been measured.  The result is recorded in the DerivedData classification of each element that a process produces.

**User action**

No specific action is required.  Content that can not be regenerated needs to be retained and backed up if it is still needed.  Where the result is not established, complete the lineage, or arrange for the inputs to be monitored or surveyed, and run the service again.


----

*This page is generated from the message set definitions in the Egeria source by the [messages-and-codes](../../../open-metadata-resources/open-metadata-dev-utilities/messages-and-codes) utility.  Do not edit it by hand - change the message set and rebuild.*

License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the Egeria project.
