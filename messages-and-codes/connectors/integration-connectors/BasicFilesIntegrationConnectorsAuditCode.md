<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the Egeria project. -->


# BasicFilesIntegrationConnectorsAuditCode

The BasicFilesIntegrationConnectorsAuditCode is used to define the message content for the OMRS Audit Log.

|  |  |
|---|---|
| **Type of message** | Audit log messages |
| **Number of messages** | 41 |
| **Message identifiers begin** | `BASIC-FILES-INTEGRATION-CONNECTORS-` |
| **Java class** | `org.odpi.openmetadata.adapters.connectors.integration.basicfiles.ffdc.BasicFilesIntegrationConnectorsAuditCode` |
| **Module** | [open-metadata-implementation/adapters/open-connectors/integration-connectors/files-integration-connectors](../../../open-metadata-implementation/adapters/open-connectors/integration-connectors/files-integration-connectors) |
| **Source** | [BasicFilesIntegrationConnectorsAuditCode.java](../../../open-metadata-implementation/adapters/open-connectors/integration-connectors/files-integration-connectors/src/main/java/org/odpi/openmetadata/adapters/connectors/integration/basicfiles/ffdc/BasicFilesIntegrationConnectorsAuditCode.java) |
| **Further reading** | <https://egeria-project.org/concepts/integration-connector/> |


## Messages

| Message Id | Severity | Message |
|---|---|---|
| [BASIC-FILES-INTEGRATION-CONNECTORS-0001](#basic-files-integration-connectors-0001) | INFO | The {0} integration connector has been initialized with directoryToMonitor={1}, waitForDirectory={2}, toDoTemplateQualifiedName={3}, incidentReportTemplateQualifiedName={4}, fileSystemName={5}, localMountPoint={6}, canonicalMountPoint={7} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0002](#basic-files-integration-connectors-0002) | ERROR | The {0} integration connector encountered an {1} exception when opening directory {2} sourced from {3} during the {4} method.  The exception message included was {5} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0004](#basic-files-integration-connectors-0004) | ERROR | An unexpected {0} exception was returned to the {1} integration connector by the Integration context {2} method when trying to retrieve the FileFolder asset for directory {3} (absolute path {4}).  The error message was {5} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0009](#basic-files-integration-connectors-0009) | INFO | The {0} integration connector has stopped its file monitoring and is shutting down |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0011](#basic-files-integration-connectors-0011) | INFO | The {0} integration connector has updated the last updated time in the DataFolder {1} to {2} because of changes to file {3} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0012](#basic-files-integration-connectors-0012) | ERROR | An unexpected {0} exception was returned to the {1} integration connector when it tried to update the DataFolder {2} in the metadata repositories for directory {3}.  The error message was {4} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0013](#basic-files-integration-connectors-0013) | ERROR | The {0} integration connector retrieved an incomplete DataFile asset: {1} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0014](#basic-files-integration-connectors-0014) | ERROR | An unexpected {0} exception was returned to the {1} integration connector when it tried to update the DataFile in the metadata repositories for file {2}.  The error message was {3} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0016](#basic-files-integration-connectors-0016) | INFO | The {0} integration connector created the DataFile {1} ({2}) for a new real-world file |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0017](#basic-files-integration-connectors-0017) | INFO | The {0} integration connector created the DataFile {1} ({2}) for a new real-world file using template {3} ({4}) |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0018](#basic-files-integration-connectors-0018) | INFO | The {0} integration connector has updated the DataFile {1} ({2}) because the real-world file changed |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0019](#basic-files-integration-connectors-0019) | INFO | The {0} integration connector has deleted the DataFile {1} ({2}) because the real-world file is no longer stored in the directory |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0020](#basic-files-integration-connectors-0020) | INFO | The {0} integration connector has archived the DataFile {1} ({2}) because the real-world file is no longer stored in the directory |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0021](#basic-files-integration-connectors-0021) | ERROR | An unexpected {0} exception was returned to the {1} integration connector by the {2} method when trying to retrieve the FileFolder asset {3}.  The error message was {4} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0022](#basic-files-integration-connectors-0022) | ERROR | An unexpected {0} exception was returned to the {1} integration connector by the {2} method when trying to retrieve the catalog targets for connector {3}.  The error message was {4} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0023](#basic-files-integration-connectors-0023) | ERROR | The directory named {0} does not exist.  Connector {1} retrieved this path name from source {2} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0024](#basic-files-integration-connectors-0024) | EXCEPTION | The {0} connector received an unexpected {1} exception during method {2}; the error message was: {3} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0025](#basic-files-integration-connectors-0025) | SECURITY | The {0} connector detected an unknown list name {1} nested in list {2} in secrets collection {3} ({4}); the associated security list element is: {5} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0026](#basic-files-integration-connectors-0026) | SECURITY | The {0} connector detected that catalog target {1} has a metadataSourceQualifiedName {2} that is either unknown, or not of type FileSystem.  This value should be providing details of the file system where the files are located. |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0027](#basic-files-integration-connectors-0027) | INFO | The {0} integration connector is cataloguing {1} in governance zones {2}, which are the zones of its nearest catalogued parent folder {3} ({4}) |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0028](#basic-files-integration-connectors-0028) | INFO | The {0} integration connector is cataloguing {1} in governance zones {2} from its fallbackZones configuration property because it has no catalogued parent folder with zones |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0029](#basic-files-integration-connectors-0029) | INFO | The {0} integration connector has linked {1} ({2}) to its parent folder {3} ({4}) with a {5} relationship |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0030](#basic-files-integration-connectors-0030) | INFO | The {0} integration connector created the FileFolder {1} ({2}) for a directory that holds files it is cataloguing |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0031](#basic-files-integration-connectors-0031) | INFO | The {0} integration connector has removed the FileFolder {1} ({2}) because the real-world directory no longer exists |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0032](#basic-files-integration-connectors-0032) | INFO | The {0} integration connector has catalogued {1} as a single DataFileCollection ({2}) because it matches the compound asset rule {3}: {4} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0033](#basic-files-integration-connectors-0033) | INFO | The {0} integration connector has updated the DataFileCollection {1} ({2}) because the files in the compound asset have changed |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0034](#basic-files-integration-connectors-0034) | INFO | The {0} integration connector has removed the DataFileCollection {1} ({2}) because the real-world compound asset no longer exists |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0035](#basic-files-integration-connectors-0035) | ERROR | The {0} integration connector is ignoring a compound asset rule from the open metadata reference data because it is not valid: {1} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0036](#basic-files-integration-connectors-0036) | EXCEPTION | The {0} integration connector is unable to set up the compound asset rules for directory {1}; the {2} exception had message: {3} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0037](#basic-files-integration-connectors-0037) | INFO | The {0} integration connector has set the OpenLineage identity of {1} ({2}) to namespace {3} and name {4} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0038](#basic-files-integration-connectors-0038) | ACTION | The {0} integration connector can not find {1}, which is catalogued as {2} {3}; it has recorded a Missing Resource request for action and kept the catalog entry |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0039](#basic-files-integration-connectors-0039) | INFO | The {0} integration connector has found {1} again; the Missing Resource request for action on {2} {3} has been removed |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0040](#basic-files-integration-connectors-0040) | INFO | The {0} integration connector has removed the catalog entries beneath {1} {2} because directory {3} is confirmed as missing |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0041](#basic-files-integration-connectors-0041) | ERROR | The {0} integration connector is ignoring a content relevance rule because it is not valid: {1} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0042](#basic-files-integration-connectors-0042) | EXCEPTION | The {0} integration connector is unable to set up the content relevance rules for directory {1}; the {2} exception had message: {3} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0043](#basic-files-integration-connectors-0043) | INFO | The {0} integration connector has classified {1} ({2}) with content relevance class {3}; the basis is: {4} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0044](#basic-files-integration-connectors-0044) | EXCEPTION | The {0} integration connector is unable to add the content relevance classification to {1} ({2}); the {3} exception had message: {4} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0045](#basic-files-integration-connectors-0045) | INFO | The {0} integration connector is matching the files and directories in {1} against {2} layout specifications: {3} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0046](#basic-files-integration-connectors-0046) | EXCEPTION | The {0} integration connector is unable to use the layout specifications that govern directory {1}; the {2} exception had message: {3} |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0047](#basic-files-integration-connectors-0047) | INFO | The {0} integration connector has recorded the path names found in directory {1} in directory schema type {2}; {3} path segments and {4} data values were added, {6} catalogued files and folders were linked to their path segment, and {5} path segments that are no longer found were removed |
| [BASIC-FILES-INTEGRATION-CONNECTORS-0048](#basic-files-integration-connectors-0048) | EXCEPTION | The {0} integration connector is unable to record what it found for {1} against its layout specifications; the {2} exception had message: {3} |

----

### BASIC-FILES-INTEGRATION-CONNECTORS-0001

> The {0} integration connector has been initialized with directoryToMonitor={1}, waitForDirectory={2}, toDoTemplateQualifiedName={3}, incidentReportTemplateQualifiedName={4}, fileSystemName={5}, localMountPoint={6}, canonicalMountPoint={7}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.CONNECTOR_CONFIGURATION` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}`, `{6}`, `{7}` |

**System action**

The connector is designed to monitor changes to the content of directories (folders).  The directoryToMonitor is an initial directory to monitor that is supplied in the connector's endpoint.  It is optional, and can be supplemented with catalog targets associated with the connector.  By default, if any of the directories to monitor do not exist, the connector fails.  The waitForDirectory flag overrides this behaviour, so directories that do not exist are skipped.  If the toDoTemplateQualifiedName is set, the connector will create ToDos using the named template if there are any problems in cataloguing a file.  Similarly, if the incidentReportTemplateQualifiedName is set, the connector will create IncidentReports using the named template if there are any problems in cataloguing a file.

**User action**

No specific action is required.  This message is to confirm the configuration for the integration connector.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0002

> The {0} integration connector encountered an {1} exception when opening directory {2} sourced from {3} during the {4} method.  The exception message included was {5}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.BAD_CONFIGURATION` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}` |

**System action**

The exception is passed back to the integration daemon that is hosting this connector to enable it to perform error handling.  More messages are likely to follow describing the error handling that was performed.  These can help to determine how to recover from this error.

**User action**

This message contains the exception that was the original cause of the problem. Use the information from the exception stack trace to determine why the connector is not able to access the directory and resolve that issue.  Use the messages that where subsequently logged during the error handling to discover how to restart the connector in the integration daemon once the original cause of the error has been corrected.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0004

> An unexpected {0} exception was returned to the {1} integration connector by the Integration context {2} method when trying to retrieve the FileFolder asset for directory {3} (absolute path {4}).  The error message was {5}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.UNEXPECTED_EXC_RETRIEVING_FOLDER_BY_PATH_NAME` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}` |

**System action**

The exception is returned to the integration daemon that is hosting this connector to enable it to perform error handling.

**User action**

Use the message in the nested exception to determine the root cause of the error. Once this is resolved, follow the instructions in the messages produced by the integration daemon to restart this connector.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0009

> The {0} integration connector has stopped its file monitoring and is shutting down

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.CONNECTOR_STOPPING` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}` |

**System action**

The connector is disconnecting.

**User action**

No action is required unless there are errors that follow indicating that there were problems shutting down.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0011

> The {0} integration connector has updated the last updated time in the DataFolder {1} to {2} because of changes to file {3}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.DATA_FOLDER_UPDATED_FOR_FILE` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

The connector updated the DataFolder as part of its monitoring of the files in the file directory.

**User action**

No action is required.  This message is to record the reason why the DataFolder was updated.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0012

> An unexpected {0} exception was returned to the {1} integration connector when it tried to update the DataFolder {2} in the metadata repositories for directory {3}.  The error message was {4}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.UNEXPECTED_EXC_FOLDER_UPDATE` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |

**System action**

The exception is logged and the integration connector continues to synchronize metadata.

**User action**

Use the message in the unexpected exception to determine the root cause of the error and restart the connector once it is resolved.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0013

> The {0} integration connector retrieved an incomplete DataFile asset: {1}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.BAD_FILE_ELEMENT` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}` |

**System action**

The metadata element for the file that was retrieved from the open metadata repositories has missing information.  This is likely to be a logic error in the Open Integration Framework or Open Metadata Store.

**User action**

Look for errors in the audit logs for the integration daemon where the connector is running and the metadata access server where the Open Metadata Store is running.  Collect these diagnostics and ask the Egeria community for help to determine why the DataFile element is incomplete.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0014

> An unexpected {0} exception was returned to the {1} integration connector when it tried to update the DataFile in the metadata repositories for file {2}.  The error message was {3}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.UNEXPECTED_EXC_DATA_FILE_UPDATE` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

The exception is logged and the integration connector continues to synchronize metadata.  This file is not catalogued at this time but may succeed later.

**User action**

Use the message in the unexpected exception to determine the root cause of the error and fix it.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0016

> The {0} integration connector created the DataFile {1} ({2}) for a new real-world file

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.DATA_FILE_CREATED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The connector created the DataFile as part of its monitoring of the files in the file directory.

**User action**

No action is required.  This message is to record the reason why the DataFolder was created.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0017

> The {0} integration connector created the DataFile {1} ({2}) for a new real-world file using template {3} ({4})

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.DATA_FILE_CREATED_FROM_TEMPLATE` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |

**System action**

The connector created the DataFile as part of its monitoring of the files in the file directory.  The template provides details of additional metadata that should also be attached to the new DataFile element.  It was specified in the templateQualifiedName configuration property of the connector.

**User action**

No action is required.  This message is to record the reason why the DataFile was created with the template.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0018

> The {0} integration connector has updated the DataFile {1} ({2}) because the real-world file changed

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.DATA_FILE_UPDATED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The connector updated the DataFile as part of its monitoring of the files in the file directory.

**User action**

No action is required.  This message is to record the reason why the DataFile was updated.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0019

> The {0} integration connector has deleted the DataFile {1} ({2}) because the real-world file is no longer stored in the directory

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.DATA_FILE_DELETED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The connector removed the DataFile as part of its monitoring of the files in the file directory.

**User action**

No action is required.  This message is to record the reason why the DataFile was removed.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0020

> The {0} integration connector has archived the DataFile {1} ({2}) because the real-world file is no longer stored in the directory

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.DATA_FILE_ARCHIVED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The connector updated the DataFile to reflect that is is now just a placeholder for an asset that no longer exists.  Its presence is still needed in the metadata repository for lineage reporting.

**User action**

No action is required.  This message is to record the reason why the DataFile was archived.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0021

> An unexpected {0} exception was returned to the {1} integration connector by the {2} method when trying to retrieve the FileFolder asset {3}.  The error message was {4}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.UNEXPECTED_EXC_RETRIEVING_FOLDER_BY_GUID` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |

**System action**

The exception is returned to the integration daemon that is hosting this connector to enable it to perform error handling since this is likely to be a logic error.

**User action**

Use the message in the nested exception to determine the root cause of the error. Report the situation to the Egeria community.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0022

> An unexpected {0} exception was returned to the {1} integration connector by the {2} method when trying to retrieve the catalog targets for connector {3}.  The error message was {4}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.UNEXPECTED_EXC_RETRIEVING_CATALOG_TARGETS` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |

**System action**

The exception is returned to the integration daemon that is hosting this connector to enable it to perform error handling since this is likely to be a set up error. This exception is not expected if there are no catalog targets.

**User action**

Use the message in the nested exception to determine the root cause of the error. Fix the configuration error and restart the connector.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0023

> The directory named {0} does not exist.  Connector {1} retrieved this path name from source {2}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.FILES_LOCATION_NOT_FOUND` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The connector cannot locate the directory (folder) it has been asked to work with.

**User action**

Ensure that the path name of the folder matches the location of the directory that the connector is to monitor.  Correct it if necessary, otherwise, once the directory has been created, the connector will start monitoring it on the next refresh.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0024

> The {0} connector received an unexpected {1} exception during method {2}; the error message was: {3}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.UNEXPECTED_EXCEPTION` |
| **Severity** | EXCEPTION - An unexpected exception occurred. Details of the exception and stack trace are included in the log record. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

The connector cannot process the current request.

**User action**

Use the details from the error message to determine the cause of the error and retry the request once it is resolved.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0025

> The {0} connector detected an unknown list name {1} nested in list {2} in secrets collection {3} ({4}); the associated security list element is: {5}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.UNKNOWN_LIST_NAME` |
| **Severity** | SECURITY - Unauthorized access to a service or metadata instance has been attempted. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}` |

**System action**

The connector skips the unknown name in the list and continues processing the list.

**User action**

Use the details from the error message to either remove, or define the named list.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0026

> The {0} connector detected that catalog target {1} has a metadataSourceQualifiedName {2} that is either unknown, or not of type FileSystem.  This value should be providing details of the file system where the files are located.

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.BAD_METADATA_SOURCE` |
| **Severity** | SECURITY - Unauthorized access to a service or metadata instance has been attempted. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The connector skips the unknown name continues processing.

**User action**

Update the catalog target properties so it is identifying a correct metadata source.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0027

> The {0} integration connector is cataloguing {1} in governance zones {2}, which are the zones of its nearest catalogued parent folder {3} ({4})

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.ZONES_FROM_PARENT_FOLDER` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |

**System action**

The new element is created with exactly these zones, so it is visible to the same people as the parent folder from the moment it is catalogued.  The connector's fallbackZones configuration property is not used.

**User action**

No action is required.  If the new element needs different zones from its parent folder, change them once it is catalogued.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0028

> The {0} integration connector is cataloguing {1} in governance zones {2} from its fallbackZones configuration property because it has no catalogued parent folder with zones

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.ZONES_FROM_FALLBACK` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The new element is created with the zones from the connector's configuration.

**User action**

No action is required if these are the right zones for the new element.  If it belongs with the contents of a particular folder, catalogue that folder, give it the zones that its contents need and then change the zones of this element.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0029

> The {0} integration connector has linked {1} ({2}) to its parent folder {3} ({4}) with a {5} relationship

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.LINKED_TO_PARENT_FOLDER` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}` |

**System action**

The new element can be found by navigating from the folder that holds it.

**User action**

No action is required.  This message records the relationship that the connector created.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0030

> The {0} integration connector created the FileFolder {1} ({2}) for a directory that holds files it is cataloguing

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.FOLDER_CREATED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The connector catalogues each directory between the directory it is monitoring and a new file, so that the file can be linked to the folder that holds it.

**User action**

No action is required.  This message records why the FileFolder was created.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0031

> The {0} integration connector has removed the FileFolder {1} ({2}) because the real-world directory no longer exists

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.FOLDER_REMOVED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The connector archived or deleted the FileFolder, depending on its delete method, as part of its monitoring of the file directory.

**User action**

No action is required.  This message records why the FileFolder was removed.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0032

> The {0} integration connector has catalogued {1} as a single DataFileCollection ({2}) because it matches the compound asset rule {3}: {4}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.COMPOUND_ASSET_CATALOGUED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |

**System action**

The connector created one DataFileCollection for the compound asset.  The files inside it are counted in its additional properties and are not catalogued individually.

**User action**

No action is required.  If these files should be catalogued individually, change or remove the compound asset rule, or set the compoundAssetFolding configuration property to NONE.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0033

> The {0} integration connector has updated the DataFileCollection {1} ({2}) because the files in the compound asset have changed

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.COMPOUND_ASSET_UPDATED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The connector updated the counts, total size and last modification time in the additional properties of the DataFileCollection.

**User action**

No action is required.  This message records that the content of the compound asset changed.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0034

> The {0} integration connector has removed the DataFileCollection {1} ({2}) because the real-world compound asset no longer exists

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.COMPOUND_ASSET_REMOVED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The connector archived or deleted the DataFileCollection, depending on its delete method, as part of its monitoring of the file directory.

**User action**

No action is required.  This message records why the DataFileCollection was removed.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0035

> The {0} integration connector is ignoring a compound asset rule from the open metadata reference data because it is not valid: {1}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.INVALID_COMPOUND_ASSET_RULE` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}` |

**System action**

The connector continues with the other rules.  The files in a directory that this rule was intended to recognize are catalogued individually.

**User action**

Correct the additional properties of the valid metadata value for the compoundAssetRule property that is named in the message.  The corrected rule is used at the next refresh.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0036

> The {0} integration connector is unable to set up the compound asset rules for directory {1}; the {2} exception had message: {3}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.COMPOUND_ASSET_RULES_NOT_SET_UP` |
| **Severity** | EXCEPTION - An unexpected exception occurred. Details of the exception and stack trace are included in the log record. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

The connector does not catalogue anything in this directory until the rules can be set up, so that the files of a compound asset are not catalogued individually by mistake.

**User action**

Use the exception message to correct the compoundAssetRules configuration property, or the access to the open metadata reference data.  The connector tries again at the next refresh.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0037

> The {0} integration connector has set the OpenLineage identity of {1} ({2}) to namespace {3} and name {4}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.OPEN_LINEAGE_IDENTITY_SET` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |

**System action**

The element was catalogued with a different resourceName or namespacePath.  The connector has updated these two properties so that lineage reported for the canonical path name in this namespace is attached to the element, whichever machine reports it.

**User action**

No action is required.  If the namespace is not the one that your OpenLineage producers report, set the openLineageNamespace configuration property.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0038

> The {0} integration connector can not find {1}, which is catalogued as {2} {3}; it has recorded a Missing Resource request for action and kept the catalog entry

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.MISSING_RESOURCE_RECORDED` |
| **Severity** | ACTION - Action is required by the administrator. At a minimum, the situation needs to be investigated and if necessary, corrective action taken. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

One absence is not reliable evidence that a resource has gone, particularly on network storage.  The catalog entry, and for a directory everything catalogued beneath it, is left as it is.  It is archived or deleted if the resource is still missing at the next refresh, and the request for action is removed if the resource is back.

**User action**

Find out whether the resource has been removed, moved or is temporarily unavailable.  To remove the catalog entry straight away, or to keep it whatever the connector finds, resolve the request for action.  Set the missingResourceConfirmation configuration property to IMMEDIATE if catalog entries are to be removed the first time that a resource is missing.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0039

> The {0} integration connector has found {1} again; the Missing Resource request for action on {2} {3} has been removed

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.MISSING_RESOURCE_FOUND` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

The resource could not be found at an earlier refresh and is there now.  The catalog entry was never changed.

**User action**

No action is required.  If this happens regularly, look at the availability of the storage that the resource is on.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0040

> The {0} integration connector has removed the catalog entries beneath {1} {2} because directory {3} is confirmed as missing

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.MISSING_DIRECTORY_CONFIRMED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

The directory was missing at an earlier refresh, or a steward has confirmed that it has gone, and it is still missing.  The files, compound assets and directories catalogued beneath it are archived or deleted.

**User action**

No action is required.  This message is to record the reason why the catalog entries were removed.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0041

> The {0} integration connector is ignoring a content relevance rule because it is not valid: {1}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.INVALID_CONTENT_RELEVANCE_RULE` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}` |

**System action**

The connector continues with the other rules.  The files that this rule was intended to recognize are not given a ContentRelevance classification by it.

**User action**

Correct the additional properties of the valid metadata value for the contentRelevanceRule property that is named in the message, or the contentRelevanceRules configuration property.  The corrected rule is used at the next refresh.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0042

> The {0} integration connector is unable to set up the content relevance rules for directory {1}; the {2} exception had message: {3}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.CONTENT_RELEVANCE_RULES_NOT_SET_UP` |
| **Severity** | EXCEPTION - An unexpected exception occurred. Details of the exception and stack trace are included in the log record. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

The connector catalogues the files in this directory without adding ContentRelevance classifications.  A file that is catalogued without one is classified at a later refresh, once the rules can be set up.

**User action**

Use the exception message to correct the contentRelevanceRules configuration property, or the access to the open metadata reference data.  The connector tries again at the next refresh.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0043

> The {0} integration connector has classified {1} ({2}) with content relevance class {3}; the basis is: {4}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.CONTENT_RELEVANCE_ASSIGNED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |

**System action**

The connector has added a ContentRelevance classification to the catalog entry for the file.  Searches and lineage graphs can leave out the files with this relevance class.

**User action**

No action is required.  If the relevance class is wrong, update the classification on the catalog entry - the connector does not change a ContentRelevance classification that is already there - and correct the rule named in the basis.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0044

> The {0} integration connector is unable to add the content relevance classification to {1} ({2}); the {3} exception had message: {4}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.CONTENT_RELEVANCE_NOT_ASSIGNED` |
| **Severity** | EXCEPTION - An unexpected exception occurred. Details of the exception and stack trace are included in the log record. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |

**System action**

The file is catalogued without a ContentRelevance classification.  The connector tries again at the next refresh.

**User action**

Use the exception message to resolve the problem.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0045

> The {0} integration connector is matching the files and directories in {1} against {2} layout specifications: {3}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.FOLDER_LAYOUTS_IN_USE` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

The directory is governed by these layout specifications.  The connector records the path names that it finds in the DirectorySchemaType of the directory, linked to the path segment specifications that they match, and records the values of the tokens that the specifications ask for.

**User action**

No action is required.  Run the folder survey to find out where the directory does not follow its layout specifications.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0046

> The {0} integration connector is unable to use the layout specifications that govern directory {1}; the {2} exception had message: {3}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.FOLDER_LAYOUTS_NOT_SET_UP` |
| **Severity** | EXCEPTION - An unexpected exception occurred. Details of the exception and stack trace are included in the log record. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

The files are catalogued, but they are not matched against the layout specifications.  The connector tries again at the next refresh.

**User action**

Use the exception message to resolve the problem.  An IllegalArgumentException names a path segment specification whose name pattern is not valid.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0047

> The {0} integration connector has recorded the path names found in directory {1} in directory schema type {2}; {3} path segments and {4} data values were added, {6} catalogued files and folders were linked to their path segment, and {5} path segments that are no longer found were removed

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.FOLDER_LAYOUT_RECORDED` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}`, `{5}`, `{6}` |

**System action**

The DirectorySchemaType of the directory describes the files and directories that were found.  Each path segment is linked to the path segment specification that it matches.  A path segment with no link is a file or directory that the layout specification does not allow.  Each catalogued file and folder is linked to the path segment for its path with a LineageMapping relationship.  A path segment is removed when none of the files or directories that matched it are found.

**User action**

No action is required.


----

### BASIC-FILES-INTEGRATION-CONNECTORS-0048

> The {0} integration connector is unable to record what it found for {1} against its layout specifications; the {2} exception had message: {3}

|  |  |
|---|---|
| **Java constant** | `BasicFilesIntegrationConnectorsAuditCode.FOLDER_LAYOUT_NOT_RECORDED` |
| **Severity** | EXCEPTION - An unexpected exception occurred. Details of the exception and stack trace are included in the log record. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

The files are catalogued.  The path names or token values for the named file or directory are not recorded.  The connector tries again at the next refresh.

**User action**

Use the exception message to resolve the problem.  The userId of the connector needs to be able to create schema elements for the directory and data values, and to link them to the layout specification.


----

*This page is generated from the message set definitions in the Egeria source by the [messages-and-codes](../../../open-metadata-resources/open-metadata-dev-utilities/messages-and-codes) utility.  Do not edit it by hand - change the message set and rebuild.*

License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the Egeria project.
