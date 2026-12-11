<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the Egeria project. -->

![Egeria Logo](assets/img/ODPi_Egeria_Logo_color.png)

[![GitHub](https://img.shields.io/github/license/odpi/egeria)](LICENSE)
[![CII Best Practices](https://bestpractices.coreinfrastructure.org/projects/3044/badge)](https://bestpractices.coreinfrastructure.org/projects/3044)
[![Maven Central](https://img.shields.io/maven-central/v/org.odpi.egeria/egeria)](https://mvnrepository.com/artifact/org.odpi.egeria)

<!-- [![Azure](https://dev.azure.com/odpi/egeria/_apis/build/status/odpi.egeria)](https://dev.azure.com/odpi/Egeria/_build) -->
<!-- [![Quality Gate Status](https://sonarcloud.io/api/project_badges/measure?project=odpi_egeria&metric=alert_status)](https://sonarcloud.io/dashboard?id=odpi_egeria) -->


# Egeria - Open Metadata and Governance
  
Egeria provides the Apache-2.0 licensed [open metadata and governance](https://egeria-project.org)
type system, frameworks, APIs, event payloads and interchange protocols to enable tools,
engines and platforms to exchange metadata and context to get the best
value from data, whilst ensuring it is properly governed.

## Building and running Egeria

This git repository contains the core Egeria [code and resources](Content-Organization.md).  This includes the build for Egeria's runtimes.
The project is built using `gradle`.  [Clone or download](https://egeria-project.org/education/tutorials/git-and-git-hub-tutorial/overview/) the contents of this repository.
You will also need the [Java 21 SDK installed](https://adoptium.net/).
Then run the following gradle command from the top-level directory to build the code and run the tests.

```bash
./gradlew clean build
```

Once you see the "Build Successful" message, go to the `open-metadata-distribution/omag-server-platform/build` directory.

```bash
cd ./open-metadata-distribution/omag-server-platform/build
```
when you list the directory, you will see four subdirectories, two of which are interesting: 

```bash
ls
```

* `distributions` contains the zipped and compressed distribution file for Egeria's platform.  This file provides a convenient package to copy Egeria onto a specific machine to run. See [Installing Egeria](https://egeria-project.org/education/tutorials/building-egeria-tutorial/overview/#installing-egeria) for information on how to unpack this file.
* `unpacked` contains an unzipped copy of the distribution file, useful for running Egeria on the machine where it is built.

To run Egeria on the machine you used to run gradle, change directory as follows:

```bash
cd unpacked/egeria*gz
```

There you will see another `README.md` with further information.

```bash
cat README.md
```

### Software bills of materials

The build also produces [CycloneDX](https://cyclonedx.org/) software bills of materials (SBOMs).  These list the
components that Egeria is built from, with their versions and hashes and the licenses that their POMs declare, so
that tools that read SBOMs can check them for known vulnerabilities and license obligations.

* `./gradlew cyclonedxDirectBom` writes an SBOM for each module to `build/reports/cyclonedx-direct/bom.json`
  and `bom.xml` in the module's directory.  It describes the module's runtime classpath.
* `./gradlew cyclonedxBom` combines these into one SBOM for the whole repository, in `build/reports/cyclonedx`.

Each module's SBOM is published to Maven Central with the module, as `<artifactId>-<version>-cyclonedx.json`
and `<artifactId>-<version>-cyclonedx.xml`.  The distribution file includes the SBOM of the OMAG Server Platform
as `assembly/platform/omag-server-platform-<version>.cdx.json`, and so does the `egeria-platform` container image.

### Further documentation

For full documentation on Egeria, visit [the Egeria website](https://egeria-project.org/).

## Egeria governance

This project aims to operate in a transparent, accessible way for the benefit of the Egeria community.
All participation in this project is open and not bound to any corporate affiliation.

To understand how to join and contribute, see the [Community Guide](https://egeria-project.org/guides/community/).  This includes the call schedule.

All participants are bound to the Egeria's [Code of Conduct](CODE_OF_CONDUCT.md). The governance of the project is described in more detail in the [Egeria Operations Guide](https://egeria-project.org/guides/project-operations/).

## Acknowledgements

The Egeria project is proudly a part of the [Linux Foundation AI and Data Foundation (LF AI & Data)](https://lfaidata.foundation/) foundation.  This foundation is focused on the development of open source software that supports the proper assembly, management, governance and delivery of context to advanced systems, particularly those using AI.

### Thank you to the open source projects we build on

Egeria is built on the work of many other open source communities.  We would like to thank the
contributors to the following projects in particular, whose software is at the heart of Egeria's
runtimes, connectors and build:

* [OpenJDK](https://openjdk.org/) and [Eclipse Adoptium](https://adoptium.net/) - the Java platform that Egeria runs on.
* [Gradle](https://gradle.org/) - the build tool for Egeria.
* [Spring](https://spring.io/) - Spring Boot, Spring Framework and Spring Security provide the foundation of the OMAG Server Platform.
* [Apache Tomcat](https://tomcat.apache.org/) - the embedded web server that receives Egeria's REST API requests.
* [Jackson](https://github.com/FasterXML/jackson) - JSON serialization for Egeria's REST APIs and events.
* [SLF4J](https://www.slf4j.org/) and [Logback](https://logback.qos.ch/) - logging.
* [Apache Kafka](https://kafka.apache.org/) - the event bus behind Egeria's open metadata topics and cohorts.
* [Apache Commons](https://commons.apache.org/) - utility libraries used throughout the code.
* [Swagger](https://swagger.io/) and [springdoc-openapi](https://springdoc.org/) - documentation of Egeria's REST APIs.
* [Nimbus JOSE + JWT](https://connect2id.com/products/nimbus-jose-jwt) - token-based security.
* [PostgreSQL](https://www.postgresql.org/) - the database behind Egeria's PostgreSQL repository and connectors.
* [DuckDB](https://duckdb.org/) - the embedded analytical database used by Egeria's DuckDB connectors.
* [OpenLineage](https://openlineage.io/) - the open standard for lineage events that Egeria captures and distributes.
* [Bitol](https://bitol.io/) - the Open Data Contract Standard (ODCS) and Open Data Product Standard (ODPS) that Egeria's Bitol connectors exchange.
* [Mermaid](https://mermaid.js.org/) - the diagramming language Egeria uses to render graphs of open metadata.
* [TestNG](https://testng.org/) and [JUnit](https://junit.org/) - testing.

Thank you for all of your hard work and for sharing it with the world.

----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the Egeria project.
