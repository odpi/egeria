<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the Egeria project. -->


# OracleAuditCode

The OracleAuditCode is used to define the message content for the OMRS Audit Log.

|  |  |
|---|---|
| **Type of message** | Audit log messages |
| **Number of messages** | 12 |
| **Message identifiers begin** | `ORACLE-CONNECTOR-` |
| **Java class** | `org.odpi.openmetadata.adapters.connectors.oracle.ffdc.OracleAuditCode` |
| **Module** | [open-metadata-implementation/adapters/open-connectors/data-manager-connectors/oracle-server-connectors](../../../open-metadata-implementation/adapters/open-connectors/data-manager-connectors/oracle-server-connectors) |
| **Source** | [OracleAuditCode.java](../../../open-metadata-implementation/adapters/open-connectors/data-manager-connectors/oracle-server-connectors/src/main/java/org/odpi/openmetadata/adapters/connectors/oracle/ffdc/OracleAuditCode.java) |
| **Further reading** | <https://egeria-project.org/egeria-solutions/leveraging-oracle/overview/> |


## Messages

| Message Id | Severity | Message |
|---|---|---|
| [ORACLE-CONNECTOR-0001](#oracle-connector-0001) | EXCEPTION | The Oracle Database connector {0} received an unexpected {1} exception during method {2}; the error message was: {3} |
| [ORACLE-CONNECTOR-0002](#oracle-connector-0002) | INFO | The {0} survey action service cannot retrieve details of any pluggable databases for Oracle Database Server {1} ({2}) |
| [ORACLE-CONNECTOR-0003](#oracle-connector-0003) | INFO | The {0} integration connector has catalogued Oracle Pluggable Database {1} ({2}) |
| [ORACLE-CONNECTOR-0004](#oracle-connector-0004) | INFO | The {0} integration connector is skipping Oracle Pluggable Database {1} ({2}) because it is already catalogued |
| [ORACLE-CONNECTOR-0007](#oracle-connector-0007) | INFO | The {0} Oracle Database Connector has been supplied with a friendship connector with GUID {1} |
| [ORACLE-CONNECTOR-0009](#oracle-connector-0009) | INFO | The {0} Connector has added a catalog target relationship {1} from friendship connector {2} to Oracle Pluggable Database Asset {3} for Database {4} |
| [ORACLE-CONNECTOR-0010](#oracle-connector-0010) | ERROR | The {0} survey action service is unable to survey pluggable database {1} because of a {2} exception with message: {3} |
| [ORACLE-CONNECTOR-0011](#oracle-connector-0011) | ERROR | The {0} survey action service is unable to retrieve the {1} for {2} because of a {3} exception with message: {4} |
| [ORACLE-CONNECTOR-0012](#oracle-connector-0012) | INFO | The {0} survey action service is skipping pluggable database {1} on Oracle Database Server {2} because its userId {3} does not have access to it |
| [ORACLE-CONNECTOR-0013](#oracle-connector-0013) | INFO | The {0} integration connector is not cataloguing pluggable database {1} on Oracle Database Server {2} because its userId {3} does not have access to it |
| [ORACLE-CONNECTOR-0014](#oracle-connector-0014) | ERROR | The {0} integration connector is not cataloguing pluggable database {1} on Oracle Database Server {2} because connecting to it resulted in a {3} exception with message: {4} |
| [ORACLE-CONNECTOR-0015](#oracle-connector-0015) | ACTION | The {0} connector cannot see any pluggable databases on Oracle Database Server {1} using userId {2} |

----

### ORACLE-CONNECTOR-0001

> The Oracle Database connector {0} received an unexpected {1} exception during method {2}; the error message was: {3}

|  |  |
|---|---|
| **Java constant** | `OracleAuditCode.UNEXPECTED_EXCEPTION` |
| **Severity** | EXCEPTION - An unexpected exception occurred. Details of the exception and stack trace are included in the log record. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

The connector cannot process the current request.

**User action**

Use the details from the error message to determine the cause of the error and retry the request once it is resolved.


----

### ORACLE-CONNECTOR-0002

> The {0} survey action service cannot retrieve details of any pluggable databases for Oracle Database Server {1} ({2})

|  |  |
|---|---|
| **Java constant** | `OracleAuditCode.NO_DATABASES` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The survey terminates.

**User action**

This may not be an error if there are no user pluggable databases on the database server.  If there are, check the permissions associated with the database userId.


----

### ORACLE-CONNECTOR-0003

> The {0} integration connector has catalogued Oracle Pluggable Database {1} ({2})

|  |  |
|---|---|
| **Java constant** | `OracleAuditCode.CATALOGED_DATABASE` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The integration connector looks for another pluggable database.

**User action**

This is an information message showing that the integration connector has found a new pluggable database.


----

### ORACLE-CONNECTOR-0004

> The {0} integration connector is skipping Oracle Pluggable Database {1} ({2}) because it is already catalogued

|  |  |
|---|---|
| **Java constant** | `OracleAuditCode.SKIPPING_DATABASE` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

The integration connector continues, looking for another pluggable database.

**User action**

This is an information message showing that the integration connector is working, but does not need to do any processing on this pluggable database.


----

### ORACLE-CONNECTOR-0007

> The {0} Oracle Database Connector has been supplied with a friendship connector with GUID {1}

|  |  |
|---|---|
| **Java constant** | `OracleAuditCode.FRIENDSHIP_GUID` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}` |

**System action**

The friendship connector is an integration connector that is able to catalog a JDBC database.  Therefore, they will cooperate to synchronize the contents of the Oracle Database Server with the open metadata ecosystem.

**User action**

No action is required, this message is just to acknowledge that that the two integration connectors are going to collaborate to catalog the entire contents of the Oracle Database Server.


----

### ORACLE-CONNECTOR-0009

> The {0} Connector has added a catalog target relationship {1} from friendship connector {2} to Oracle Pluggable Database Asset {3} for Database {4}

|  |  |
|---|---|
| **Java constant** | `OracleAuditCode.NEW_CATALOG_TARGET` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |

**System action**

The connector has requested that its friendship connector starts to catalog a new Oracle Pluggable Database.

**User action**

Verify that the cataloguing starts the next time that the friendship connector refreshes.


----

### ORACLE-CONNECTOR-0010

> The {0} survey action service is unable to survey pluggable database {1} because of a {2} exception with message: {3}

|  |  |
|---|---|
| **Java constant** | `OracleAuditCode.DATABASE_NOT_SURVEYED` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

The survey report shows that the survey of this pluggable database failed, along with any statistics that have already been gathered.  The survey continues with the remaining pluggable databases.

**User action**

Use the exception message to determine the cause of the error; it is often a missing CREATE SESSION privilege for the survey's userId in the pluggable database, or a pluggable database whose service is not registered with the listener.  Once it is resolved, rerun the survey.


----

### ORACLE-CONNECTOR-0011

> The {0} survey action service is unable to retrieve the {1} for {2} because of a {3} exception with message: {4}

|  |  |
|---|---|
| **Java constant** | `OracleAuditCode.SURVEY_QUERY_FAILED` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |

**System action**

The survey continues, but its results for this element are incomplete.

**User action**

Use the exception message to determine the cause of the error; it is often a missing privilege for the survey's userId (such as SELECT on DBA\_SEGMENTS or CDB\_DATA\_FILES), a snapshot too old (ORA-01555) error, or a table that was dropped while the survey was running.  Once it is resolved, rerun the survey.


----

### ORACLE-CONNECTOR-0012

> The {0} survey action service is skipping pluggable database {1} on Oracle Database Server {2} because its userId {3} does not have access to it

|  |  |
|---|---|
| **Java constant** | `OracleAuditCode.NO_DATABASE_ACCESS` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

The survey report shows that the pluggable database is not accessible.  The survey continues with the remaining pluggable databases.

**User action**

This is expected if the pluggable database is deliberately out of reach of this userId.  Otherwise, grant the userId CREATE SESSION in the pluggable database, or add the pluggable database to the excludeDatabaseList configuration property to stop this message.


----

### ORACLE-CONNECTOR-0013

> The {0} integration connector is not cataloguing pluggable database {1} on Oracle Database Server {2} because its userId {3} does not have access to it

|  |  |
|---|---|
| **Java constant** | `OracleAuditCode.NOT_CATALOGING_DATABASE` |
| **Severity** | INFO - The server is providing information about its normal operation. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}` |

**System action**

No metadata is created for this pluggable database.  The integration connector continues with the remaining pluggable databases, and tries this one again on its next refresh.

**User action**

This is expected if the pluggable database is deliberately out of reach of this userId.  Otherwise, grant the userId CREATE SESSION in the pluggable database, and it is catalogued on the next refresh.  Alternatively, add the pluggable database to the excludeDatabaseList configuration property to stop this message.


----

### ORACLE-CONNECTOR-0014

> The {0} integration connector is not cataloguing pluggable database {1} on Oracle Database Server {2} because connecting to it resulted in a {3} exception with message: {4}

|  |  |
|---|---|
| **Java constant** | `OracleAuditCode.DATABASE_NOT_REACHED` |
| **Severity** | ERROR - An error occurred. This may restrict some of the server's operations. |
| **Message inserts** | `{0}`, `{1}`, `{2}`, `{3}`, `{4}` |

**System action**

The failure is confined to this pluggable database, and no metadata is created for it.  The integration connector continues with the remaining pluggable databases, and tries this one again on its next refresh.

**User action**

Use the exception message to determine the cause of the error; it may be a pluggable database whose service is not registered with the listener, or a pluggable database that is not accepting connections.  Once it is resolved, the pluggable database is catalogued on the next refresh.


----

### ORACLE-CONNECTOR-0015

> The {0} connector cannot see any pluggable databases on Oracle Database Server {1} using userId {2}

|  |  |
|---|---|
| **Java constant** | `OracleAuditCode.DATABASES_NOT_VISIBLE` |
| **Severity** | ACTION - Action is required by the administrator. At a minimum, the situation needs to be investigated and if necessary, corrective action taken. |
| **Message inserts** | `{0}`, `{1}`, `{2}` |

**System action**

No pluggable databases are surveyed or catalogued for this server.

**User action**

Oracle only lists the pluggable databases that the userId is permitted to see.  Check that the CONTAINER\_DATA attribute of the userId is set to ALL in the CDB root (ALTER USER userId SET CONTAINER\_DATA=ALL CONTAINER=CURRENT), and that the connection is to the CDB root rather than to a pluggable database.  Then rerun the survey, or wait for the next refresh of the integration connector.  No action is needed if the server does not have any pluggable databases.


----

*This page is generated from the message set definitions in the Egeria source by the [messages-and-codes](../../../open-metadata-resources/open-metadata-dev-utilities/messages-and-codes) utility.  Do not edit it by hand - change the message set and rebuild.*

License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the Egeria project.
