<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the ODPi Egeria project. -->

![Stable](../../../images/egeria-content-status-released.png#pagewidth)

# Open Connector Framework (OCF)

The OCF, as the name suggests, is an open framework for supporting connectors.
Connectors provide client-side access to remote digital [Assets](https://egeria-project.org/concepts/asset)
such as data sets, APIs and software components.
OCF Connectors may call
the [Open Governance Framework (OGF)](https://egeria-project.org/frameworks/ogf/overview) to log audit messages and execute
appropriate governance actions related to the use of these assets
in real-time.

## Benefits of the OCF

Applications and tools benefit from using OCF connectors because:

* Network and security parameters for accessing the data resources are managed in the metadata repository as part of a named connection.
The application need only supply the identifier of the connection and provided they have the appropriate security credentials then a connector is returned to them for use. 
 
  * There is no need to hard code user ids and passwords in the application code - nor manage key stores for this sensitive information since the metadata repository handles this.
  * If the location of the data changes, then the named connection configuration is changed in the metadata repository and the application will be connected to the new location the next time they request a connector.

* OCF connectors are not limited to representing Assets as they are physically implemented.
An OCF connector can represent a simplified logical (virtual) data resource that is designed for the needs of a specific application or tool.
This type of connector delegates the requests it receives to one or more physical data resources.  

Organizations benefit from advocating the use of OCF connectors for their systems because the OCF
connectors provide a consistent approach to governance enforcement and audit logging.
This is particularly important in data-rich environments where individuals are able to combine data
from different Assets creating new potentially sensitive insight.
The common approach to auditing, and the linkage between the data accessed and the metadata that describes its characteristics help to detect and prevent such actions

## Design rationale

The following factors influenced the design of the OCF.

* There are many existing connectors and connector framework in the industry today.
It is important that these existing connectors can be incorporated into the OCF.
Thus the OCF includes placeholders for adapters to external connector providers and connectors.

* Application developers will only adopt a connector framework if it is easy to use.
Thus the connector interfaces allow for the use of native data APIs to minimize the effort an application developer
has to take in order to use the OCF connectors.

* Governance enforcement is a complex topic, typically managed externally to the application development team.
As a result, a separate framework called the open governance framework (OGF) manages governance enforcement.
The role of the OCF is to bridge from the Asset access requests to the OGF where necessary.

* The connection for an Asset should be retrievable from the open metadata repositories so that the consumers of
the Asset can request a connector by naming the connection or the asset.
Therefore the OCF provides a standard client interface (`ConnectedAssetClient`) for retrieving connections and creating connectors.
Egeria provides an implementation of this interface to retrieve connections stored in open metadata repositories
in the [OCF Metadata Management modules](../../access-services/ocf-metadata-management) service.

## Terminology

There are a number of key components within the OCF:

* **Connector** -  this is a Java object for accessing an asset and its
related metadata and governance functions. See [docs](docs/concepts/connector.md) for more information.

* **Connection** - this is a Java object containing the properties needed to
create a connector instance. See [docs](docs/concepts/connection.md) for more information.

* **Connector Broker** - this is a generic factory for all OCF connectors.
See [docs](docs/concepts/connector-broker.md) for more information.

* **Connector Provider** - this is a factory for a specific type of connector.
It is used by the Connector Broker. See [docs](docs/concepts/connector-provider.md) for more information.

## Implementation scenarios

For further information on implementing can be found in the
[Developer's Guide](https://egeria-project.org/guides/developer).


## Open Metadata Types

Open metadata repositories are able to store information needed to use OCF connectors.  Details of the types involved are as follows:

* [Model 0040](https://egeria-project.org/types/0/0040-Software-Servers) defines the structure of an Endpoint.
* [Model 0201](https://egeria-project.org/types/2/0201-Connectors-and-Connections) defines the structures for Connections and Connector Types.
* [Model 0205](https://egeria-project.org/types/2/0205-Connection-Linkage) defines the linkage between the connection and the connected asset.

## Java Implementation

The OCF provides the interface schema and base class implementation for these components.
The Java implementation is located in packages `org.odpi.openmetadata.frameworks.connectors.*`:

* **org.odpi.openmetadata.frameworks.connectors** - Java interface and base classes for Connector and Connector Provider
plus the implementation of the Connector Broker.

* **org.odpi.openmetadata.frameworks.connectors.ffdc** - Implementation of the OCF's error codes and exceptions.

* **org.odpi.openmetadata.frameworks.connectors.properties.beans** - Implementation of the properties for connections,
connector types and endpoints.  These are simple POJO objects.

* **org.odpi.openmetadata.frameworks.connectors.properties.users** - Beans describing user accounts, secrets
collections and security access controls retrieved through secrets store connectors.

* **org.odpi.openmetadata.frameworks.connectors.client** - The `ConnectedAssetClient` base class for clients that
retrieve connections from a metadata repository and create connectors from them.

* **org.odpi.openmetadata.frameworks.connectors.tabulardatasets** - Interfaces for connectors that present their
resource as tabular data.

## Related Modules

The [OCF Metadata Management](https://egeria-project.org/services/ocf-metadata-management) supports the retrieval
of connections from the open metadata
repository/repositories.

The [Open Metadata Repository Services (OMRS)](https://egeria-project.org/services/omrs)
makes extensive use of OCF connectors for accessing open metadata repository servers and other resources.
These connectors are collectively called the [OMRS Connectors](../../repository-services/docs/component-descriptions/connectors).

Many of the [Open Metadata Governance Servers](https://egeria-project.org/concepts/governance-server) make use of OCF connectors to
loosely-couple integration with a variety of underlying technologies.

The [Developer Guide](https://egeria-project.org/guides/developer/overview) provides more
information on writing connectors for Egeria.

The [Connector Catalog](https://egeria-project.org/connectors) lists the
pre-built connectors supplied by Egeria.


----
Return to [frameworks](..).

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.