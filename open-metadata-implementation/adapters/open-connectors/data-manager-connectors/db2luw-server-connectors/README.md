# Db2 for Linux, UNIX and Windows (LUW) Server Connectors

Connectors that catalog and survey an IBM Db2 for Linux, UNIX and Windows (LUW) database server and its databases.
Db2 for LUW was formerly known as Db2 UDB (Universal Database) - this connector suite covers that
distributed/open-systems implementation of Db2, not the Db2 for z/OS mainframe implementation, which has a
different system catalog and is out of scope here.

* The **DB2LUWServerIntegrationConnector** catalogs the databases hosted by a Db2 LUW server, creating the
  corresponding data assets, server capabilities and connections.  A friendship connector (typically the
  [JDBC Integration Connector](../../integration-connectors/jdbc-integration-connector)) can be attached to
  catalog inside each database - its schemas, tables and columns.
* The **DB2LUWDatabaseSurveyActionService** and **DB2LUWServerSurveyActionService** survey the databases, schemas,
  tables and columns found in a Db2 LUW server, extracting statistics via `DB2LUWDatabaseStatsExtractor`.

Its Jar file includes the IBM Data Server Driver for JDBC and SQLJ (`jcc`) client driver.

See [](https://egeria-project.org/connectors/databases/db2luw-database-server-survey-action-service/) for documentation.

## Column data types

Columns are catalogued by the [JDBC Integration Connector](../../integration-connectors/jdbc-integration-connector/README.md#column-data-types), which records the canonical name of each column's data type, and keeps the original type name.

| Db2 type | Canonical data type |
|---|---|
| `CHAR(n)`, `GRAPHIC(n)`, `VARCHAR`, `VARGRAPHIC`, `CLOB`, `DBCLOB`, `XML`, `TIME` | `string` |
| `INTEGER` | `int` |
| `BIGINT` | `long` |
| `BOOLEAN` | `boolean` |
| `CHAR(1)`, `GRAPHIC(1)` | `char` |
| `REAL` | `float` |
| `DOUBLE` | `double` |
| `DECIMAL`, `DECFLOAT` | `bigdecimal` |
| `SMALLINT` | `short` |
| `DATE` | `localdate` |
| `TIMESTAMP` | `localdatetime` |
| `CHAR FOR BIT DATA`, `VARCHAR FOR BIT DATA`, `BINARY`, `VARBINARY`, `BLOB` | `Other` |

The canonical type can hold every value of the native type.  `date` is a point in time, `localdate` is a calendar date, and `localdatetime` is a date and time with no time zone.  `Other` is used where there is no close match.

----
Return to [data-manager-connectors](..)

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.
