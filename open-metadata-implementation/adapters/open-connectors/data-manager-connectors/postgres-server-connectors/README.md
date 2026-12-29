<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the Egeria project. -->

# PostgreSQL Server Connectors

Connectors that catalog and survey a PostgreSQL database server and its databases.

* The **PostgresServerIntegrationConnector** catalogs the databases hosted by a PostgreSQL server, creating the
  corresponding data assets, server capabilities and connections.  A friendship connector (typically the
  [JDBC Integration Connector](../../integration-connectors/jdbc-integration-connector)) can be attached to
  catalog inside each database - its schemas, tables and columns.
* The **PostgresDatabaseSurveyActionService** and **PostgresServerSurveyActionService** survey the databases,
  tables and columns found in a PostgreSQL database server, extracting statistics via `PostgresDatabaseStatsExtractor`.

Its Jar file includes the PostgreSQL client driver.

See [](https://egeria-project.org/connectors/databases/postgres-database-server-survey-action-service/) for documentation.

Sample REST API requests can be found in [Postgres-cataloguing.http](Postgres-cataloguing.http).

## Column data types

Columns are catalogued by the [JDBC Integration Connector](../../integration-connectors/jdbc-integration-connector/README.md#column-data-types), which records the canonical name of each column's data type, and keeps the original type name.

| PostgreSQL type | Canonical data type |
|---|---|
| `char(n)`, `varchar`, `text`, `uuid`, `json`, `jsonb`, `xml`, `time`, `timetz`, `interval`, `bit(n)`, `bit varying`, `inet`, `cidr`, `macaddr`, enumerated types | `string` |
| `integer`, `serial` | `int` |
| `bigint`, `bigserial` | `long` |
| `timestamptz` | `date` |
| `boolean` | `boolean` |
| `char(1)` | `char` |
| `real` | `float` |
| `double precision` | `double` |
| `numeric`, `money` | `bigdecimal` |
| `text[]`, `varchar[]` | `array<string>` |
| `integer[]`, `smallint[]` | `array<int>` |
| `smallint` | `short` |
| `date` | `localdate` |
| `timestamp` | `localdatetime` |
| `bytea`, arrays of other types, composite types, other types, such as `point` | `Other` |

A domain has the data type that it is based on.

The canonical type can hold every value of the native type.  `date` is a point in time, `localdate` is a calendar date, and `localdatetime` is a date and time with no time zone.  `Other` is used where there is no close match.

----
Return to [data-manager-connectors](..)

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.

