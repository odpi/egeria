<!-- SPDX-License-Identifier: CC-BY-4.0 -->
<!-- Copyright Contributors to the ODPi Egeria project. -->
  

# Open Metadata View Services (OMVS)

The Open Metadata View Services (OMVS) provide task oriented, domain-specific services for user interfaces to integrate with open metadata.  They provide REST APIs.

The view services are as follows:

* **[Action Author](action-author)** - define governance actions.

  The Action Author OMVS is used to create and maintain governance actions: governance action types and governance action processes.

* **[Asset Catalog](asset-catalog)** - search for assets.

  The Asset Catalog OMVS provides search and query capabilities for tools and applications to support an asset catalog function. It supports search requests for assets with specific characteristics and returns summaries of the matching assets, plus methods to allow drill-down into the details of a specific asset to related metadata.

* **[Community Matters](community-matters)** - manage digital communities.

  The Community Matters OMVS is a REST API designed to support user interfaces (UIs) for building and supporting digital communities.

* **[Data Designer](data-designer)** - create schema definitions to describe the structure of data.

  The Data Designer OMVS is a REST API designed to support user interfaces (UIs) for building schemas for new data assets.

* **[Data Discovery](data-discovery)** - record and explore the results of analysing digital resources.

  The Data Discovery OMVS is a REST API designed to support user interfaces (UIs) and analysis engines that maintain the annotations in survey reports describing digital resources and their data.

* **[Data Engineer](data-engineer)** - define and search for new data pipelines and reference data.

  The Data Engineer OMVS is a REST API designed to support user interfaces (UIs) for managing data pipelines and reference data.

* **[Data Officer](data-officer)** - manage the governance of data.

  The Data Officer OMVS is a REST API designed to support user interfaces (UIs) for supporting a Data Officer as they lead the data governance program.  This builds on the capabilities of the Governance Officer OMVS.

* **[Devops Pipeline](devops-pipeline)** - maintain the metadata about the assets managed by a devops pipeline

  The Devops Pipeline OMVS is a REST API designed to support user interfaces (UIs) for supporting a devops engineer to maintain the metadata about the changing digital resources being deployed through devops pipelines.

* **[Digital Business](digital-business)** - search, maintain and view the contents of business capabilities.

  The Digital Business OMVS is for user interfaces supporting the creation and editing of information about the capabilities of an organization and how they relate to one another.

* **[Glossary Manager](glossary-manager)** - search, maintain and view the contents of specific glossary terms.

  The Glossary Manager OMVS is for user interfaces supporting the creation and editing of glossary terms.

* **[Governance Engine](governance-engine)** - run engine actions in a governance engine outside of Egeria.

  The Governance Engine OMVS is a REST API for governance engines that run engine actions outside of Egeria.  The governance engine claims the engine actions that are approved to run on it, reports their progress and records their completion.  Egeria coordinates the engine actions, for example by starting the next steps in a governance action process.

* **[Location Arena](location-arena)** - locate, retrieve and update information relating to locations.

  The Location Arena OMVS is for user interfaces that maintain information about locations and link them to the elements situated there.

* **[My Profile](my-profile)** - locate, retrieve and update information relating to the calling user's profile.

  The My Profile OMVS is for user interfaces supporting a personalized experience.  A registered user is able to maintain information about themselves and their network as well as set up and use personalized collections of metadata elements.

* **[Notification Manager](notification-manager)** - manages the definitions of notifications.

  The Notification Manager OMVS is for user interfaces supporting a personalized notification service.  This includes the definition of the trigger for the notification, the style of notification and the recipient.

* **[People Organizer](people-organizer)** - describe teams, roles and organizational structure.

  The People Organizer OMVS provides the REST APIs used to maintain information about an organization.  This includes the definitions of teams, roles and organization structures.

* **[Privacy Officer](privacy-officer)** - manage the governance of privacy.

  The Privacy Officer OMVS is a REST API designed to support user interfaces (UIs) for supporting a Privacy Officer as they lead the data privacy governance program.  This builds on the capabilities of the Governance Officer OMVS.

* **[Product Catalog](product-catalog)** - search the product catalog and manage product subscriptions.

  The Product Catalog OMVS is a REST API designed to support user interfaces (UIs) for a product catalog or marketplace.

* **[Product Manager](product-manager)** - manage the definition of digital products.

  The Product Manager OMVS is a REST API designed to support user interfaces (UIs) for supporting a product manager as they lead digital product definition and management.

* **[Project Manager](project-manager)** - manage projects and related elements.

  The Project Manager OMVS provides the REST APIs to create projects and related elements such as project manager roles.  The projects can be nested and they can be classified to describe the type of project.  For example, one type of classification for a project is *Campaign*, another is *Task*.

* **[Reference Data](reference-data)** - manage reference data.

  The Reference Data OMVS is a REST API designed to support user interfaces (UIs) that maintain reference data values and their mappings.

* **[Runtime Manager](runtime-manager)** - manage Egeria runtime instances.

  The Runtime Manager OMVS is a REST API designed to support user interfaces (UIs) that maintain and monitor the distributed Egeria infrastructure such as the OMAG Server Platforms and the OMAG Servers they host.

* **[Security Officer](security-officer)** - manage the governance of security.

  The Security Officer OMVS is a REST API designed to support user interfaces (UIs) for supporting a Security Officer as they lead the security governance program.  This builds on the capabilities of the Governance Officer OMVS.

* **[Solution Architect](solution-architect)** - maintain the metadata about information supply chains and solution components.

  The Solution Architect OMVS is a REST API designed to support user interfaces (UIs) relating to the definition and display of solution blueprints and their supporting solution components along with the relevant information supply chains.

* **[Subject Area](subject-area)** - maintain the metadata about subject area definitions.

  The Subject Area OMVS is a REST API designed to support user interfaces (UIs) relating to the definition and display of subject areas.

* **[Template Manager](template-manager)** - locate and maintain templates.

  The Template Manager OMVS is a REST API designed to support user interfaces (UIs) that support the management of templates that are used when creating new metadata.


----
Return to [open-metadata-implementation](..).



----
License: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/),
Copyright Contributors to the ODPi Egeria project.
