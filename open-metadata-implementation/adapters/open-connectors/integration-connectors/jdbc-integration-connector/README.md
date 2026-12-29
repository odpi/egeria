<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the ODPi Egeria project. -->

# JDBC Integration Connector

Catalogs a database via JDBC, extracting catalogs, schemas and the following table types: "TABLE", "VIEW", "FOREIGN TABLE" and "MATERIALIZED VIEW". 
It will mark the primary key columns and extract the foreign key relationships.


The JDBC integration connector connects to a relational database and extracts its database schema information and catalogs it as open metadata.

![Figure 1](docs/jdbc-integration-connector.png)
> **Figure 1:** JDBC integration connector accessing a database and cataloguing its schemas in a metadata access server

It uses an embedded [JDBC Digital Resource Connector](../../data-store-connectors/jdbc-resource-connector) to access the database.

## Catalogued elements

The JDBC integration connector catalogs a database asset, database schema assets, tables, views, columns, primary and foreign keys.
(See [Open metadata types used to catalog a database](https://egeria-project.org/types/5/database) for more information)

If the endpoint information is available, it will also attach the connection information to access the database through the [JDBC Digital Resource Connector](https://egeria-project.org/connectors/resource/jdbc-resource-connector).

![Figure 2](docs/jdbc-integration-connector-connection-structure.png)
> **Figure 2:** Connection information attached to catalogued database enables consumers of the database to get access to the database contents

## Column data types

The data type is recorded in the *dataType* property of the column's [*TypeEmbeddedAttribute*](https://egeria-project.org/types/5/0505-Schema-Attributes) classification.  It is the canonical name from the Open Metadata Framework's `DataType` enumeration, so the same kind of column has the same data type wherever it came from.  The original type name is kept in the *nativeDataType* additional property of the classification.

The canonical type can hold every value of the native type.  `date` is a point in time, `localdate` is a calendar date, and `localdatetime` is a date and time with no time zone.  `Other` is used where there is no close match.

| JDBC type reported by the driver | Canonical data type |
|---|---|
| `CHAR` (longer), `NCHAR` (longer), `VARCHAR`, `NVARCHAR`, `LONGVARCHAR`, `LONGNVARCHAR`, `CLOB`, `NCLOB`, `SQLXML`, `ROWID`, `DATALINK`, `TIME`, `TIME_WITH_TIMEZONE`, `BIT` (more than one bit) | `string` |
| `INTEGER` | `int` |
| `BIGINT` | `long` |
| `TIMESTAMP_WITH_TIMEZONE` | `date` |
| `BOOLEAN`, `BIT` (one bit) | `boolean` |
| `CHAR` (one character), `NCHAR` (one character) | `char` |
| `REAL`, `FLOAT` (up to 24 binary digits) | `float` |
| `FLOAT` (over 24 binary digits, or size not reported), `DOUBLE` | `double` |
| `NUMERIC`, `DECIMAL` | `bigdecimal` |
| `TINYINT`, `SMALLINT` | `short` |
| `DATE` | `localdate` |
| `TIMESTAMP` | `localdatetime` |
| `BINARY`, `VARBINARY`, `LONGVARBINARY`, `BLOB`, `STRUCT`, `REF` | `Other` |

A type that the driver reports in another way, for example as `OTHER` or `ARRAY`, is matched on the database's own name for the type.  This is how `jsonb` becomes `string`, and `_int4` becomes `array<int>`.  A column of a user-defined type takes the data type that the type is based on if the driver supplies it.  Otherwise, a type name that is not recognized becomes `Other`.

The README for each database shows the mapping for its own types: [PostgreSQL](../../data-manager-connectors/postgres-server-connectors/README.md#column-data-types), [Microsoft SQL Server](../../data-manager-connectors/mssql-server-connectors/README.md#column-data-types), [Oracle](../../data-manager-connectors/oracle-server-connectors/README.md#column-data-types), [Db2](../../data-manager-connectors/db2luw-server-connectors/README.md#column-data-types) and [DuckDB](../../data-manager-connectors/duckdb-connectors/README.md#column-data-types).

These properties of the column are also set from the values that the driver reports:

| Property | Value |
|---|---|
| *description* | The comment on the column. |
| *isNullable* | Whether the column can be null.  It is not set if the driver does not know. |
| *length* | The maximum number of characters or bytes for text and binary columns (0 means no limit), or the total number of digits for `NUMERIC` and `DECIMAL` columns. |
| *precision* | The number of digits after the decimal point for `NUMERIC` and `DECIMAL` columns. |

*length* and *precision* are not set for a `NUMERIC` or `DECIMAL` column that was declared without them.

The data types of columns that are already in the catalog are added, or corrected, the next time the connector refreshes.

## Configuration

This connector runs in the [Integration Daemon](https://egeria-project.org/concepts/integration-daemon).

This is its connection definition to use on the [administration commands that configure the integration daemon](https://egeria-project.org/guides/admin/servers/by-server-type/configuring-an-integration-daemon).

```json linenums="1" hl_lines="14"
{
    "connection" : 
    {
        "class": "VirtualConnection",
        "connectorType" : 
        {
            "class": "ConnectorType",
            "connectorProviderClassName": "org.odpi.openmetadata.adapters.connectors.integration.jdbc.JDBCIntegrationConnectorProvider"
        },
        "embeddedConnections":
        [
            {
                "class" : "EmbeddedConnection",
                "embeddedConnection" :
                {
                    "class" : "Connection",
                    "userId" : " ... ",
                    "clearPassword" : " ... ",
                    "connectorType" : 
                    {
                        "class": "ConnectorType",
                        "connectorProviderClassName": "org.odpi.openmetadata.adapters.connectors.resource.jdbc.JDBCResourceConnectorProvider"
                    },
                    "endpoint":
                    {
                        "class": "Endpoint",
                        "address" : " ... "
                    }
                }
            }
        ],
        "configurationProperties": 
        {
            "catalog" : " ... ",
            "includeSchemaNames": [],
            "excludeSchemaNames": [],
            "includeTableNames": [],
            "excludeTableNames": [],
            "includeViewNames": [],
            "excludeViewNames": [],
            "includeColumnNames": [],
            "excludeColumnNames": []
        }
    }
}
```

- `userId`: user
- `clearPassword`: password
- `address`: jdbc format address
- `catalog` (optional): null or missing means catalog will not be used during querying, empty string means objects that belong to no catalog will be queried, actual value means objects belonging to specified catalog will be queried
- `include/exclude` (optional): lists with database object names to filter out the import, no wildcards supported


## Implementation Notes

This connector aims to maximise the compatibility with as many JDBC supporting databases as possible, although most testing is done on PostgreSQL.

The use of null as a wildcard (or "no-filter") for catalog, schemaPattern, and tableNamePattern parameters in JDBC DatabaseMetaData methods is the standard behavior defined by the JDBC specification, and it is correct for almost all compliant JDBC drivers, not just PostgreSQL.

1. JDBC Specification Rules
   According to the JDBC API documentation for DatabaseMetaData:
   - null: Means that the parameter's value should not be used to narrow the search. It acts as a wildcard, returning all available results regardless of that attribute.
   - "" (Empty String): Specifically matches those items that have no catalog/schema. In many databases, an empty string literal search will return nothing because objects are almost always associated with some schema or catalog (even if it's "public", "dbo", or the user's name).
2. Why PostgreSQL was failing with ""
   In PostgreSQL:
   - Databases are mapped to JDBC catalogs.
   - Schemas (like public) are mapped to JDBC schemas.
   - If you pass schemaPattern = "" to getTables(), the driver looks for tables with literally no schema. Since all tables in PostgreSQL reside in a schema, it returns an empty result set.
   - Passing null tells the driver "return tables from all schemas."
3. Behavior in Other Databases
   Most enterprise databases follow the same logic:
   - Oracle: Uses null to see all schemas. Using "" will typically return nothing because every object belongs to a schema (user).
   - SQL Server: Catalogs map to databases and schemas map to owners (like dbo). null is the correct way to ignore these filters.
   - MySQL: Note that MySQL is a slight outlier—it often treats catalogs and schemas as synonymous. However, even in MySQL, null is the safest way to indicate "any".
4. Summary of Changes in Egeria
   The recent changes to JDBCIntegrationConnector aligned the implementation with the JDBC standard:
   - Initializing catalog to null instead of "" allows the connector to browse all catalogs (databases) available on the connection.
   - Passing null for schemaName when no schema is specified ensures that tables are retrieved from all schemas rather than searching for "schema-less" tables.
   
### Conclusion
Using null is the correct and portable approach for generic JDBC metadata retrieval. It ensures the widest compatibility across different database vendors by following the specification's definition of a non-narrowing parameter.
