# Microsoft SQL Server Connectors

Connectors that catalog and survey a Microsoft SQL Server database server and its databases.

* The **MSSQLServerIntegrationConnector** catalogs the databases hosted by a SQL Server, creating the
  corresponding data assets, server capabilities and connections.  A friendship connector (typically the
  [JDBC Integration Connector](../../integration-connectors/jdbc-integration-connector)) can be attached to
  catalog inside each database - its schemas, tables and columns.
* The **MSSQLDatabaseSurveyActionService** and **MSSQLServerSurveyActionService** survey the databases, tables
  and columns found in a Microsoft SQL Server, extracting statistics via `MSSQLDatabaseStatsExtractor`.

Its Jar file includes the Microsoft SQL Server (mssql-jdbc) client driver.

See [](https://egeria-project.org/connectors/databases/mssql-database-server-survey-action-service/) for documentation.

## Column data types

Columns are catalogued by the [JDBC Integration Connector](../../integration-connectors/jdbc-integration-connector/README.md#column-data-types), which records the canonical name of each column's data type, and keeps the original type name.

| Microsoft SQL Server type | Canonical data type |
|---|---|
| `char(n)`, `nchar(n)`, `varchar`, `nvarchar`, `text`, `ntext`, `xml`, `uniqueidentifier`, `time` | `string` |
| `int` | `int` |
| `bigint` | `long` |
| `datetimeoffset` | `date` |
| `bit` | `boolean` |
| `char(1)`, `nchar(1)` | `char` |
| `real` | `float` |
| `float` | `double` |
| `decimal`, `numeric`, `money`, `smallmoney` | `bigdecimal` |
| `tinyint`, `smallint` | `short` |
| `date` | `localdate` |
| `datetime`, `datetime2`, `smalldatetime` | `localdatetime` |
| `binary`, `varbinary`, `image`, `timestamp`, `rowversion`, `hierarchyid`, `sql_variant`, `geography`, `geometry` | `Other` |

Microsoft SQL Server's `timestamp` is another name for `rowversion`.  It is a binary value, not a time.

The canonical type can hold every value of the native type.  `date` is a point in time, `localdate` is a calendar date, and `localdatetime` is a date and time with no time zone.  `Other` is used where there is no close match.

----
Return to [data-manager-connectors](..)

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.


