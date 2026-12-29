# Oracle Server Connectors

Connectors that catalog and survey an Oracle Database Server and its pluggable databases.

* The **OracleServerIntegrationConnector** catalogs the pluggable databases hosted by an Oracle Database Server,
  creating the corresponding data assets, server capabilities and connections.  A friendship connector (typically
  the [JDBC Integration Connector](../../integration-connectors/jdbc-integration-connector)) can be attached to
  catalog inside each database - its schemas, tables and columns.
* The **OracleDatabaseSurveyActionService** and **OracleServerSurveyActionService** survey the pluggable
  databases, schemas, tables and columns found in an Oracle Database Server, extracting statistics via
  `OracleDatabaseStatsExtractor`.

Its Jar file includes the Oracle JDBC (ojdbc) client driver.

See [](https://egeria-project.org/connectors/databases/oracle-database-server-survey-action-service/) for documentation.

## Column data types

Columns are catalogued by the [JDBC Integration Connector](../../integration-connectors/jdbc-integration-connector/README.md#column-data-types), which records the canonical name of each column's data type, and keeps the original type name.

| Oracle type | Canonical data type |
|---|---|
| `CHAR(n)`, `NCHAR(n)`, `VARCHAR2`, `NVARCHAR2`, `LONG`, `CLOB`, `NCLOB`, `ROWID`, `UROWID`, `JSON`, `XMLTYPE`, `INTERVAL YEAR TO MONTH`, `INTERVAL DAY TO SECOND` | `string` |
| `TIMESTAMP WITH TIME ZONE`, `TIMESTAMP WITH LOCAL TIME ZONE` | `date` |
| `BOOLEAN` | `boolean` |
| `CHAR(1)`, `NCHAR(1)` | `char` |
| `BINARY_FLOAT` | `float` |
| `BINARY_DOUBLE`, `FLOAT`, `REAL` | `double` |
| `NUMBER` | `bigdecimal` |
| `DATE` (includes the time of day), `TIMESTAMP` | `localdatetime` |
| `RAW`, `LONG RAW`, `BLOB`, `BFILE`, `VECTOR`, object types | `Other` |

`NUMBER` is always `bigdecimal`, whatever its precision and scale.

The canonical type can hold every value of the native type.  `date` is a point in time, `localdate` is a calendar date, and `localdatetime` is a date and time with no time zone.  `Other` is used where there is no close match.

----
Return to [data-manager-connectors](..)

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.


