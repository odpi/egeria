<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the Egeria project. -->


# YAMLErrorCode

The YAMLErrorCode is used to define first failure data capture (FFDC) for errors that occur when working with the Basic File Connector. It is used in conjunction with both Checked and Runtime (unchecked) exceptions.

|  |  |
|---|---|
| **Type of message** | Exception messages |
| **Number of messages** | 4 |
| **Message identifiers begin** | `YAML-SECRETS-STORE-CONNECTOR-` |
| **Java class** | `org.odpi.openmetadata.adapters.connectors.secretsstore.yaml.ffdc.YAMLErrorCode` |
| **Module** | [open-metadata-implementation/adapters/open-connectors/secrets-store-connectors/yaml-secrets-store-connector](../../../open-metadata-implementation/adapters/open-connectors/secrets-store-connectors/yaml-secrets-store-connector) |
| **Source** | [YAMLErrorCode.java](../../../open-metadata-implementation/adapters/open-connectors/secrets-store-connectors/yaml-secrets-store-connector/src/main/java/org/odpi/openmetadata/adapters/connectors/secretsstore/yaml/ffdc/YAMLErrorCode.java) |
| **Further reading** | <https://egeria-project.org/concepts/secrets-store-connector/> |


## Messages

| Message Id | HTTP Code | Message |
|---|---|---|
| [YAML-SECRETS-STORE-CONNECTOR-400-001](#yaml-secrets-store-connector-400-001) | 400 | The {1} saved for user {0} would be read back as {2} rather than the requested {3} |
| [YAML-SECRETS-STORE-CONNECTOR-400-002](#yaml-secrets-store-connector-400-002) | 400 | User {0} cannot be removed from named list {1} because they are a member through the nested named list(s) {2} |
| [YAML-SECRETS-STORE-CONNECTOR-500-002](#yaml-secrets-store-connector-500-002) | 500 | The connector received an unexpected IO exception when reading the file named {0}; the error message was: {1} |
| [YAML-SECRETS-STORE-CONNECTOR-500-003](#yaml-secrets-store-connector-500-003) | 500 | The connector received an unexpected {1} exception when writing the secrets file named {0}; the error message was: {2} |

----

### YAML-SECRETS-STORE-CONNECTOR-400-001

> The {1} saved for user {0} would be read back as {2} rather than the requested {3}

|  |  |
|---|---|
| **Java constant** | `YAMLErrorCode.UNACHIEVABLE_LIST_MEMBERSHIP` |
| **HTTP error code** | 400 - Bad Request - the caller has supplied invalid parameters |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

The user's account is not changed.  A user's security roles and groups are made up of the lists that name the user directly, plus the lists that contain those lists.  Saving an account can add or remove the user's direct memberships, but it cannot remove a membership the user gains through a nested list, and it cannot give a user a role through a list that is a security group (or a group through a list that is a security role).

**User action**

To remove an inherited role or group, remove the user from the list that it is inherited through, or change the nesting of the named lists in the user directory.  Check that each requested name is a named list of the right type.


----

### YAML-SECRETS-STORE-CONNECTOR-400-002

> User {0} cannot be removed from named list {1} because they are a member through the nested named list(s) {2}

|  |  |
|---|---|
| **Java constant** | `YAMLErrorCode.INHERITED_LIST_MEMBERSHIP` |
| **HTTP error code** | 400 - Bad Request - the caller has supplied invalid parameters |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The user is a member of a named list that is itself a member of the requested list, so they would still be a member after the request.  Nothing has been changed.

**User action**

Remove the user from the nested list(s) named in the message, or remove the nested list from the requested list.


----

### YAML-SECRETS-STORE-CONNECTOR-500-002

> The connector received an unexpected IO exception when reading the file named {0}; the error message was: {1}

|  |  |
|---|---|
| **Java constant** | `YAMLErrorCode.UNEXPECTED_IO_EXCEPTION` |
| **HTTP error code** | 500 - Internal Server Error - an unexpected error occurred inside Egeria |
| **Message inserts** | `{0}`, `{1}` |

**System action**

The connector cannot save secrets to the file.

**User action**

Use the details from the error message to determine the cause of the error and retry the request once it is resolved.


----

### YAML-SECRETS-STORE-CONNECTOR-500-003

> The connector received an unexpected {1} exception when writing the secrets file named {0}; the error message was: {2}

|  |  |
|---|---|
| **Java constant** | `YAMLErrorCode.SECRETS_FILE_NOT_SAVED` |
| **HTTP error code** | 500 - Internal Server Error - an unexpected error occurred inside Egeria |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The change is not saved to the secrets file.  It is only held in memory until the connector next refreshes its secrets from the file, when it is lost.

**User action**

Use the details from the error message to determine why the file could not be written, then retry the request once it is resolved.


----

*This page is generated from the message set definitions in the Egeria source by the [messages-and-codes](../../../open-metadata-resources/open-metadata-dev-utilities/messages-and-codes) utility.  Do not edit it by hand - change the message set and rebuild.*

License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the Egeria project.
