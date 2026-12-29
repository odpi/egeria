<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the ODPi Egeria project. -->

# The OpenAPI Integration Connector

The OpenAPI integration connector catalogs APIs by extracting their OpenAPISpecification from the swagger endpoint.

## Deployment and configuration

The Open API integration connector is included in the main Egeria assembly.
It runs in the [Integration Daemon](https://egeria-project.org/concepts/integration-daemon).

The Open API monitor integration connector connects to an endpoint and extracts the open API specification through the `GET {{serverURL}}/v3/api-docs` request.  It creates one [DeployedAPI](https://egeria-project.org/types/2/0212-Deployed-APIs) asset for the specification (the API's tags are recorded in its additional properties), with an APISchemaType beneath it. A new [APIOperation](https://egeria-project.org/types/5/0536-API-Schemas) is created for each combination of path name and operation (GET, POST, PUT, DELETE).

When no endpoint is configured, the connector monitors every catalogued Endpoint whose network address starts with `http`.  It looks for these endpoints when it starts, and picks up new and updated ones from Endpoint events.

### The endpoint of an API

The DeployedAPI asset is linked to an Endpoint for the URL.  If an Endpoint with that URL is already catalogued and attached to its server (for example, the endpoint of an OMAG Server Platform), it is the one used.  Otherwise the connector creates an Endpoint called `ServerEndpoint:{{serverURL}}`.  An endpoint that the connector created before the server was catalogued is attached to the server (with the ServerEndpoint relationship) once another endpoint with the same URL shows which server that is; this is reported with `OPEN-API-INTEGRATION-CONNECTOR-0014`.

### Choosing which endpoints are monitored

When no endpoint is configured, two configuration properties narrow the endpoints that are monitored, according to the `deployedImplementationType` of the server that each Endpoint is attached to (through the ServerEndpoint relationship).  Each is a comma-separated list of deployed implementation types, compared ignoring case.

* `includeDeployedImplementationTypes` - only the endpoints of servers with one of these types are monitored.  An endpoint that is not attached to a server, or whose server has no deployed implementation type, is not monitored.
* `excludeDeployedImplementationTypes` - the endpoints of servers with one of these types are not monitored.  Every other endpoint is, including one that is not attached to a server.

If both are set, `includeDeployedImplementationTypes` is used and `excludeDeployedImplementationTypes` is ignored.  For example, `"excludeDeployedImplementationTypes" : "Unity Catalog Server,PostgreSQL Server"` stops the connector calling servers that are catalogued for other purposes and publish no Open API specification.

An endpoint that is left out is reported once, at information level, with `OPEN-API-INTEGRATION-CONNECTOR-0013`.  Many Endpoint elements can share a network address (each connection to a server may have its own); the address is monitored if any one of them qualifies.  These properties are ignored when the connector is configured with a specific endpoint.

### Where the specification is found

`/v3/api-docs` is where services built with springdoc publish their specification.  A service that publishes it somewhere else is described in one of two ways:

* The `openAPISpecPath` configuration property of the connector changes the path for every endpoint.
* The `openAPISpecPath` additional property of an Endpoint element sets the path for that endpoint, and takes precedence.

In both cases the value is the path that follows the endpoint's network address, for example `/openapi.json`.

Many catalogued `http` endpoints belong to services that publish no Open API specification.  When a server replies that there is nothing at the specification's address (HTTP status 404), the connector logs `OPEN-API-INTEGRATION-CONNECTOR-0012` once, at information level, and catalogues nothing for that endpoint.  It does not give up on the endpoint, because a service may publish a specification later: it asks again after an hour, and then at lengthening intervals up to once a day, without repeating the message.  It asks at the next refresh if the Endpoint element is updated.  An endpoint that the connector was explicitly configured with is asked, and reported, at every refresh.  Any other failure (the server cannot be reached, the request is refused, the specification cannot be parsed) is still reported as an exception at each refresh.

### Parameters and reusable beans

Each operation has up to three APIParameterLists - *Request* (URL parameters and the request body), *Response* (one APIParameter per status code) and *Header* (header parameters and security schemes).  Each APIParameter carries a TypeEmbeddedAttribute classification describing its type.

The beans in the specification's `components/schemas` section are catalogued once per API, rather than once for every place they are used:

* Each bean (a component schema with fields of its own, or a subclass of a bean) becomes a StructSchemaType called `DeployedAPI:{{serverURL}}::Bean::{{beanName}}`, anchored to the DeployedAPI asset.  Its fields are APIParameters attached to it with the AttributeForSchema relationship.
* A parameter or field whose type is a bean, or an array of a bean, has a TypeEmbeddedAttribute with `schemaTypeName` set to `ExternalSchemaType`, and is linked to the bean's StructSchemaType with the [LinkedExternalSchemaType](https://egeria-project.org/types/5/0507-External-Schema-Type) relationship.  Arrays set `maxCardinality` to -1 on the relationship to their parent.
* Schema attributes can only have one parent, so the bean's fields belong to its StructSchemaType alone and are shared through the link.  A bean that refers to itself (such as `OMAGConnectorProperties.nestedConnectors` or `TechnologyTypeHierarchy.subTypes`) simply links back to its own schema type.
* A subclass bean (written as `allOf` its superclass's `$ref` and its own fields) holds only the fields it declares, and its StructSchemaType is linked to its superclass's StructSchemaType with LinkedExternalSchemaType.  Inherited fields are found by following that chain, so each field is catalogued once, on the bean that declares it.
* A parameter or field that may hold any one of several beans (`oneOf` or `anyOf`, used for polymorphic values such as a `Connection` or a `VirtualConnection`) is linked with LinkedExternalSchemaType to a [SchemaTypeChoice](https://egeria-project.org/types/5/0501-Schema-Elements) whose SchemaTypeOption relationships point to each alternative bean's StructSchemaType.  One choice is catalogued per distinct set of alternatives, called `DeployedAPI:{{serverURL}}::Choice::{{name}}::{{hash}}`, where the name is the nearest superclass that every alternative inherits from (or `OneOf` if they share none) and the hash identifies the full set.
* Enums, primitive types and objects with no fields are described inline by the TypeEmbeddedAttribute, and inline objects (those without a `$ref`) are catalogued as nested attributes.

Elements are matched by qualified name, so a refresh only adds what is missing and corrects data types; it does not otherwise update or remove elements for operations or beans that have changed (missing fields, superclass links and choice options are added).  An API catalogued by an earlier version of this connector, which copied every bean's fields under each use, keeps that structure until its DeployedAPI asset is deleted and the API is catalogued again.

### Parameter data types

The data type is recorded in the *dataType* property of the parameter's [*TypeEmbeddedAttribute*](https://egeria-project.org/types/5/0505-Schema-Attributes) classification.  It is the canonical name from the Open Metadata Framework's `DataType` enumeration, so the same kind of value has the same data type wherever it came from.  The original type name is kept in the *nativeDataType* additional property of the classification.

| OpenAPI type | Format | Canonical data type |
|---|---|---|
| `string` | none, or any format not listed below | `string` |
| `string` | `date` | `localdate` |
| `string` | `date-time` | `date` |
| `string` | `byte`, `binary` | `Other` |
| `integer` | `int32` | `int` |
| `integer` | `int64` | `long` |
| `integer` | none, or any other format | `biginteger` |
| `number` | `float` | `float` |
| `number` | `double` | `double` |
| `number` | none, or any other format | `bigdecimal` |
| `boolean` | any | `boolean` |
| any other type | any | `Other` |

The canonical type can hold every value of the native type.  `date` is a point in time, `localdate` is a calendar date, and `localdatetime` is a date and time with no time zone.  `Other` is used where there is no close match.

An array of simple values has the data type of its elements, and *maxCardinality* is -1 on the relationship to its parent.  The format is recorded in *encodingStandard*.  No data type is recorded for an object or a bean, or when the specification does not give a type.

The data types of parameters that are already in the catalog are corrected the next time the connector refreshes.

![Figure 1](docs/open-api-monitor-integration-connector.png)
> **Figure 1:** Operation of the Open API monitor integration connector


## Configuration

This connector runs in the [Integration Daemon](https://egeria-project.org/concepts/integration-daemon).

This is its connection definition to use on the [administration commands that configure the integration daemon](https://egeria-project.org/guides/admin/servers/by-server-type/configuring-an-integration-daemon).

```json linenums="1" hl_lines="15"
{
   "connection" : 
                { 
                    "class" : "Connection",
                    "qualifiedName" : "APIMonitorConnection",
                    "connectorType" : 
                    {
                        "class" : "ConnectorType",
                        "connectorProviderClassName" : "org.odpi.openmetadata.adapters.connectors.integration.openapis.OpenAPIMonitorIntegrationProvider"
                    },
                    "endpoint" :
                    {
                        "class" : "Endpoint",
                        "address" : "{{serverURL}}"
                    }
                }
}
```

- Replace `{{serverURL}}` with the network address of the process where the API is hosted (for example, `localhost:7443`).


----
* Return to [Integration Connectors module](..)

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.