/* SPDX-License-Identifier: Apache-2.0 */
/* Copyright Contributors to the ODPi Egeria project. */
package org.odpi.openmetadata.frameworks.openmetadata.types;


import org.odpi.openmetadata.frameworks.openmetadata.properties.decisions.DecisionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.decisions.OutcomeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.decisions.AssessmentProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.DataValueProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.LiteralDataValueProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.DataValueSourceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.ProcessingVariableProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datavalues.EmbeddedDataValueProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.projects.ProjectTargetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwaredevelopment.BranchProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.SupportedVariableTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.enums.OpenMetadataClassificationPurpose;
import org.odpi.openmetadata.frameworks.openmetadata.enums.OpenMetadataRelationshipPurpose;
import org.odpi.openmetadata.frameworks.openmetadata.properties.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.actors.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.analytics.AnalyticsModelRunProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.analytics.ParametricSweepProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.analytics.DeployedAnalyticsModelProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.apis.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.databases.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.filesandfolders.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.infrastructure.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.metadatarepositories.CohortRegistryStoreProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.metadatarepositories.MetadataCollectionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.metadatarepositories.MetadataRepositoryProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.actions.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.processes.connectors.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.referencedata.ReferenceCodeMappingTableProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.referencedata.ReferenceCodeTableProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.referencedata.ReferenceDataProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.reports.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.topics.AssociatedLogProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.assets.topics.TopicProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.collections.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.communities.CommunityProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.communities.CrowdSourcingContributionProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.connections.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.contextevents.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.datadictionaries.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.dataprocessing.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.designmodels.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.designpatterns.DesignPatternProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.designpatterns.NestedDesignPatternProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.designpatterns.RelatedDesignPatternProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.designpatterns.SpecializedDesignPatternProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.digitalbusiness.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.externalidentifiers.ExternalIdLinkProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.externalidentifiers.ExternalIdProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.externalreferences.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.feedback.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.glossaries.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.governance.governanceactions.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.implementations.ImplementationResourceProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.implementations.ImplementationSnippetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.implementations.ImplementedByProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.informationsupplychains.InformationSupplyChainLinkProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.informationsupplychains.InformationSupplyChainProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.lineage.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.locations.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.operatingplatforms.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.projects.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.propertyfacets.PropertyFacetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.propertyfacets.ReferenceableFacetProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.resources.MoreInformationProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.resources.ResourceListProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwaredevelopment.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.apis.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.databases.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.display.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.events.EventSchemaAttributeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.events.EventTypeListProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.events.EventTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.tabular.TabularColumnProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.tabular.TabularFileColumnProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.schema.tabular.TabularSchemaTypeProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.security.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.softwarecapabilities.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.solutions.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.surveyreports.*;
import org.odpi.openmetadata.frameworks.openmetadata.properties.templates.CatalogTemplateProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.templates.TemplateProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.templates.TemplateSubstituteProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.translations.TranslationDetailProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.translations.TranslationLinkProperties;
import org.odpi.openmetadata.frameworks.openmetadata.properties.validvalues.*;

/**
 * OpenMetadataType provides property name mapping for the open metadata types.
 * It includes identifiers for all the types.
 */
public enum OpenMetadataType
{
    /* ============================================================================================================================*/
    /* Area 0 - Basic definitions and Infrastructure                                                                               */
    /* ============================================================================================================================*/

    /* Model 0010 Base Model */

    /**
     * Common root for all open metadata entity types.
     */
    OPEN_METADATA_ROOT("4e7761e8-3969-4627-8f40-bfe3cde85a1d",
                       "OpenMetadataRoot",
                       OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
                       "9f665566-2144-4c6c-95db-b1d1f86c412f",
                       "Common root for all open metadata entity types.",
                       OpenMetadataRootProperties.class),

    /**
     * Common root for relationships that have a label and a description.
     */
    LABELED_RELATIONSHIP("d2214e68-86c2-41fb-b835-b37163f5d762",
                         "LabeledRelationship",
                         OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
                         "fc2f1b34-d77b-4f2f-b97d-b188fe2f6d22",
                         "Common root for relationships that have a label and a description.",
                         LabeledRelationshipProperties.class,
                         OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Common root for labeled relationships that can carry a fingerprint and/or hash representing their content.
     */
    STAMPED_RELATIONSHIP("4485b390-53af-4979-b5ff-160e632e643b",
                         "StampedRelationship",
                         OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
                         "291fa565-6dad-47d2-808f-338f7507d4c2",
                         "Common root for labeled relationships that can carry a fingerprint and/or hash representing their content.",
                         StampedRelationshipProperties.class,
                         OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Common root for relationships that have a role and a description.
     */
    ROLED_RELATIONSHIP("a5681154-c45d-4c10-a6ab-7b4f54f68f70",
                       "RoledRelationship",
                       OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
                       "1a1fa3e4-0a87-40d4-b346-ee8f06a6dcf8",
                       "Common root for relationships that have a role and a description.",
                       RoledRelationshipProperties.class,
                       OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Common root for lineage relationships.
     */
    LINEAGE_RELATIONSHIP("a6b24b82-fa2a-4ac6-9a04-6f0e438920f0",
                         "LineageRelationship",
                         OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
                         "35485031-7dff-43d5-915e-eea508c25d09",
                         "Common root for lineage relationships.",
                         LineageRelationshipProperties.class,
                         OpenMetadataRelationshipPurpose.DESIGN_LINEAGE),

    /**
     * Common root for data lineage relationships.
     */
    DATA_LINEAGE_RELATIONSHIP("72323bcd-ddd2-46e3-a99e-0247f7bb9008",
                         "DataLineageRelationship",
                         OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
                         "604a91bd-0c78-44b5-8ea0-d9c7e50aea18",
                         "Common root for data lineage relationships.",
                         DataLineageRelationshipProperties.class,
                              OpenMetadataRelationshipPurpose.DESIGN_LINEAGE),

    /**
     * An element whose real-world counterpart has been deleted or moved to offline archived.
     */
    MEMENTO_CLASSIFICATION("ecdcd472-6701-4303-8dec-267bcb54feb9",
                           "Memento",
                           OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
                           "7332d853-1c43-4518-ab96-44f374b9966d",
                           "An element whose real-world counterpart has been deleted or moved to offline archived.",
                           MementoProperties.class,
                           OpenMetadataClassificationPurpose.MANAGEMENT),

    /**
     * A promise to deliver a real-world digital resource/artifact.  It is only visible in lineage requests (forLineage=true).
     */
    PROMISE_CLASSIFICATION("bb8da6cc-7868-4f13-808e-faf78e77ec40",
                           "Promise",
                           OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
                           "a54fea36-344d-4afb-81ad-df8eda75f409",
                           "A promise to deliver a real-world digital resource/artifact.  It is only visible in lineage requests (forLineage=true).",
                           PromiseProperties.class,
                           OpenMetadataClassificationPurpose.MANAGEMENT),

    /**
     * Identifies the anchor entity for an element that is part of a large composite object such as an asset.
     */
    ANCHORS_CLASSIFICATION("aa44f302-2e43-4669-a1e7-edaae414fc6e",
                           "Anchors",
                           OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
                           "09708101-5b38-4c3c-b1e5-983f9c731e5c",
                           "Identifies the anchor entity for an element that is part of a large composite object such as an asset.",
                           AnchorsProperties.class,
                           OpenMetadataClassificationPurpose.MANAGEMENT),

    /**
     * An open metadata entity that has a unique identifier.
     */
    REFERENCEABLE("a32316b8-dc8c-48c5-b12b-71c1b2a080bf",
                  "Referenceable",
                  OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
                  "d9a26761-40ba-441d-9981-cc8f137fe379",
                  "An open metadata entity that has a unique identifier.",
                  ReferenceableProperties.class),

    /**
     * An open metadata entity that has lifecycle states to support an authoring workflow..
     */
    AUTHORED_REFERENCEABLE("136c2bef-29bd-4f1d-b320-7ef679bbb99d",
                           "AuthoredReferenceable",
                           OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
                           "97ed3470-dfaa-449c-b205-c22e203512b6",
                           "An open metadata entity that has lifecycle states to support an authoring workflow.",
                           AuthoredReferenceableProperties.class),

    /**
     * The description of an asset that needs to be catalogued and governed.
     */
    ASSET("896d14c2-7522-4f6c-8519-757711943fe6",
          "Asset",
          OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
          "11b20cb3-2149-47f9-ad0a-058332a3cb5f",
          "The description of a resource that needs to be catalogued and governed.",
          AssetProperties.class),

    /**
     * The description of a collection of data.
     */
    DATA_ASSET("ca826f9e-7fb1-4005-921a-fee1c4cd221b",
               "DataAsset",
               OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
               "8661a98b-1a2e-4a33-bb71-078f48532385",
               "The description of a collection of data.",
               DataAssetProperties.class),

    /**
     * Well-defined sequence of activities performed by digital resources.
     */
    PROCESS("d8f33bd7-afa9-4a11-a8c7-07dcec83c050",
            "Process",
            OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
            "f1fecd94-215c-4e42-9cd9-a945156af2a8",
            "Well-defined sequence of activities performed by digital resources.",
            ProcessProperties.class),

    /**
     * Physical infrastructure or software platform.
     */
    INFRASTRUCTURE("c19746ac-b3ec-49ce-af4b-83348fc55e07",
                   "Infrastructure",
                   OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
                   "002a59fc-9ee8-4e7c-b18f-39e035128127",
                   "Physical infrastructure or software platform.",
                   InfrastructureProperties.class),

    /**
     * Links an Asset entity describing a collection of sample data that originates from the resource represented by the Referenceable entity.
     */
    SAMPLE_DATA_RELATIONSHIP("0ee9c0f1-a89b-4806-8276-7c74f07fe190",
                             "SampleData",
                             OpenMetadataWikiPages.MODEL_0010_BASE_MODEL,
                             "bfb3a740-756d-45d7-9f49-8194b52a5cb0",
                             "Links an Asset entity describing a collection of sample data that originates from the resource represented by the Referenceable entity.",
                             SampleDataProperties.class,
                             OpenMetadataRelationshipPurpose.ASSOCIATION),

    /* Model 0011 Templates */

    /**
     * Marks the referenceable as a template for creating new objects.
     */
    TEMPLATE_CLASSIFICATION("25fad4a2-c2d6-440d-a5b1-e537881f84ee",
                            "Template",
                            OpenMetadataWikiPages.MODEL_0011_TEMPLATES,
                            "8982fa20-41a8-4ad2-a72a-519bba6e3f82",
                            "Marks the referenceable as a template for creating new objects.",
                            TemplateProperties.class,
                            OpenMetadataClassificationPurpose.MANAGEMENT),

    /**
     * Provides the template for creating a metadata representation of the linked from valid value.
     */
    CATALOG_TEMPLATE_RELATIONSHIP("e0a32163-00d3-4748-afdb-478a1dfbba23",
                                  "CatalogTemplate",
                                  OpenMetadataWikiPages.MODEL_0011_TEMPLATES,
                                  "fc9af2cd-851b-46a7-9198-b9f95ad64811",
                                  "Provides the template for creating a metadata representation of the linked from valid value.",
                                  CatalogTemplateProperties.class,
                                  OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * An element that has been introduced in a template to provide an end to a relationship that is part of the template but should not be visible outside the template use.
     */
    TEMPLATE_SUBSTITUTE_CLASSIFICATION("93b293c3-1185-4921-aa1c-237d3f0a5d5c",
                                       "TemplateSubstitute",
                                       OpenMetadataWikiPages.MODEL_0011_TEMPLATES,
                                       "29d921c0-d0fa-4047-97c0-81d6f9e87573",
                                       "An element that has been introduced in a template to provide an end to a relationship that is part of the template but should not be visible outside the template use.",
                                       TemplateSubstituteProperties.class,
                                       OpenMetadataClassificationPurpose.MANAGEMENT),

    /**
     * Defines the source of the information for a referenceable that was created by copying from a template.
     */
    SOURCED_FROM_RELATIONSHIP("87b7371e-e311-460f-8849-08646d0d6ad3",
                              "SourcedFrom",
                              OpenMetadataWikiPages.MODEL_0011_TEMPLATES,
                              "e5794f9e-adf0-461d-bee2-7ba807dc1511",
                              "Defines the source of the information for a referenceable that was created by copying from a template.",
                              SourcedFromProperties.class,
                              OpenMetadataRelationshipPurpose.ACTIVITY),

    /* Model 0012 Search Keywords */

    /**
     * A shareable keyword to help locating relevant assets.
     */
    SEARCH_KEYWORD("0134c9ae-0fe6-4224-bb3b-e18b78a90b1e",
                   "SearchKeyword",
                   OpenMetadataWikiPages.MODEL_0012_SEARCH_KEYWORDS,
                   "26707bea-f65c-43bc-9576-5991d9bafc24",
                   "A shareable keyword to help locating relevant assets.",
                   SearchKeywordProperties.class),

    /**
     * Provides a link to a keyword that helps to identify specific elements in a search.
     */
    SEARCH_KEYWORD_LINK_RELATIONSHIP("d2f8df24-6905-49b8-b389-31b2da156ece",
                                     "SearchKeywordLink",
                                     OpenMetadataWikiPages.MODEL_0012_SEARCH_KEYWORDS,
                                     "17f7fc3d-3b4d-4216-9546-256af94c9c99",
                                     "Provides a link to a keyword that helps to identify specific elements in a search.",
                                     SearchKeywordLinkProperties.class,
                                     OpenMetadataRelationshipPurpose.ATTACHMENT),

    /* Model 0013 Actions */

    /**
     * An action that has been identified to support the development, improvement, or remedy of an object or situation.
     */
    ACTION("95261f26-8fe0-4723-b953-4ae5789ec639",
           "Action",
           OpenMetadataWikiPages.MODEL_0013_ACTIONS,
           "d1df6cb0-80af-473f-aacf-f29972fd4c34",
           "An action that has been identified to support the development, improvement, or remedy of an object or situation.",
           ActionProperties.class),

    /**
     * The source of the action, such as a person, meeting, or a governance action.
     */
    ACTION_REQUESTER_RELATIONSHIP("a0b7ba50-4c97-4b76-9a7d-c6a00e1be646",
                                  "ActionRequester",
                                  OpenMetadataWikiPages.MODEL_0013_ACTIONS,
                                  "4b7c5d49-cef0-495e-8710-23c293828575",
                                  "The source of the action, such as a person, meeting or a governance action.",
                                  ActionRequesterProperties.class,
                                  OpenMetadataRelationshipPurpose.ACTIVITY),

    /**
     * Identifies the cause/sponsor that requires the action to be performed.
     */
    ACTIONS_RELATIONSHIP("aba0e7e5-c3c6-40ad-8a46-fc4793d76906",
                         "Actions",
                         OpenMetadataWikiPages.MODEL_0013_ACTIONS,
                         "91071319-9737-423b-8e26-6e133e082045",
                         "Identifies the cause/sponsor that requires the action to be performed.",
                         ActionsProperties.class,
                         OpenMetadataRelationshipPurpose.ACTIVITY),

    /**
     * Associates an action with one or more elements to work on.
     */
    ACTION_TARGET_RELATIONSHIP("207e2594-e3e4-4be8-a12c-4c401656e241",
                               "ActionTarget",
                               OpenMetadataWikiPages.MODEL_0013_ACTIONS,
                               "e087a192-707d-41fb-97c6-84861383e4b5",
                               "Associates an action with one or more elements to work on.",
                               ActionTargetProperties.class,
                               OpenMetadataRelationshipPurpose.ACTIVITY),

    /* Model 0014 External References */

    /**
     * Link to external information.
     */
    EXTERNAL_REFERENCE_LINK_RELATIONSHIP("7d818a67-ab45-481c-bc28-f6b1caf12f06",
                                         "ExternalReferenceLink",
                                         OpenMetadataWikiPages.MODEL_0014_EXTERNAL_REFERENCES,
                                         "906ea4d6-1825-40c8-b5cb-07ecca6b848e",
                                         "Link to external information.",
                                         ExternalReferenceLinkProperties.class,
                                         OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * A link to an external reference source such as a web page, article, or book.
     */
    EXTERNAL_REFERENCE("af536f20-062b-48ef-9c31-1ddd05b04c56",
                       "ExternalReference",
                       OpenMetadataWikiPages.MODEL_0014_EXTERNAL_REFERENCES,
                       "cd59edf8-ef6d-4436-bfc5-e93403238df4",
                       "A link to an external reference source such as a web page, article, or book.",
                       ExternalReferenceProperties.class),

    /**
     * A link to an externally published standard.
     */
    EXTERNAL_STANDARD("b8e2299b-fadb-4f94-8035-fc74dcb76711",
                       "ExternalStandard",
                       OpenMetadataWikiPages.MODEL_0014_EXTERNAL_REFERENCES,
                       "fd1f668a-6bec-40d2-9e30-3fc9ef3384c2",
                       "A link to an externally published standard.",
                       ExternalStandardProperties.class),

    /**
     * A link to the source code used to build the implementation of the linked element.
     */
    EXTERNAL_SOURCE_CODE("2f0c5b22-b66f-44a1-b008-74c71fb45bc0",
                         "ExternalSourceCode",
                         OpenMetadataWikiPages.MODEL_0014_EXTERNAL_REFERENCES,
                         "838ca64b-3839-43c6-8a19-0c4250de528e",
                         "A link to the source code used to build the implementation of the linked element.",
                         ExternalSourceCodeProperties.class),

    /**
     * A link to a data set on an external site.
     */
    EXTERNAL_DATA_SOURCE("fc1de197-7e65-4828-9f3e-43dc12b70c6b",
                         "ExternalDataSource",
                         OpenMetadataWikiPages.MODEL_0014_EXTERNAL_REFERENCES,
                         "4aa0042e-5391-414d-952c-fe1ee0e29ccf",
                         "A link to a data set on an external site.",
                         ExternalDataSourceProperties.class),

    /**
     * A link to a model on an external site.
     */
    EXTERNAL_MODEL_SOURCE("43cc04b8-9afd-4ddc-b868-e0f0e141ffa6",
                          "ExternalModelSource",
                          OpenMetadataWikiPages.MODEL_0014_EXTERNAL_REFERENCES,
                          "ffa65091-ebc3-4722-b1bb-f038bff0def6",
                          "A link to a data set on an external site.",
                          ExternalModelSourceProperties.class),

    /* Model 0015 Linked Media Types */

    /**
     * Images, video, or sound media.
     */
    RELATED_MEDIA("747f8b86-fe7c-4c9b-ba75-979e093cc307",
                  "RelatedMedia",
                  OpenMetadataWikiPages.MODEL_0015_LINKED_MEDIA_TYPES,
                  "4b4f379f-0d69-46ae-b5cd-0b6c08dffb21",
                  "Images, video or sound media.",
                  RelatedMediaProperties.class),

    /**
     * Link to related media such as images, videos, and audio.
     */
    MEDIA_REFERENCE_RELATIONSHIP("1353400f-b0ab-4ab9-ab09-3045dd8a7140",
                                 "MediaReference",
                                 OpenMetadataWikiPages.MODEL_0015_LINKED_MEDIA_TYPES,
                                 "3e7b1513-f7df-4de2-ba32-0b1cc82e2946",
                                 "Link to related media such as images, videos, and audio.",
                                 MediaReferenceProperties.class,
                                 OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0016 Cited Documents */

    /**
     * Images, video, or sound media.
     */
    CITED_DOCUMENT("a52fb0d9-35aa-4483-9ccd-3c0795b07a8e",
                   "CitedDocument",
                   OpenMetadataWikiPages.MODEL_0016_CITED_DOCUMENTS,
                   "895d9504-3354-4639-9852-acf3aa2e42a6",
                   "Images, video, or sound media.",
                   CitedDocumentProperties.class),

    /**
     * Link to related documents.
     */
    CITED_DOCUMENT_LINK_RELATIONSHIP("31964635-67f6-42a1-844d-9c1065ebe3fc",
                                     "CitedDocumentLink",
                                     OpenMetadataWikiPages.MODEL_0016_CITED_DOCUMENTS,
                                     "53e8af0e-87bc-4e28-ac10-37b3e86f3a9e",
                                     "Link to related documents.",
                                     CitedDocumentLinkProperties.class,
                                     OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0017 External Identifiers */

    /**
     * Alternative identifier used in another system.
     */
    EXTERNAL_ID("7c8f8c2c-cc48-429e-8a21-a1f1851ccdb0",
                "ExternalId",
                OpenMetadataWikiPages.MODEL_0017_EXTERNAL_IDENTIFIERS,
                null,
                "Alternative identifier used in another system.",
                ExternalIdProperties.class),

    /**
     * Link between an external identifier and an asset or related item.
     */
    EXTERNAL_ID_LINK_RELATIONSHIP("28ab0381-c662-4b6d-b787-5d77208de126",
                                  "ExternalIdLink",
                                  OpenMetadataWikiPages.MODEL_0017_EXTERNAL_IDENTIFIERS,
                                  "4c97ac83-5c1f-4d15-90d8-39b28290c898",
                                  "Link between an external identifier and an asset or related item.",
                                  ExternalIdLinkProperties.class,
                                  OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0018 Decisions */

    /**
     * Documents a decision that has been made.
     */
    DECISION("8b7ef083-9dc5-4486-a9a4-2305b5f60ebb",
             "Decision",
             OpenMetadataWikiPages.MODEL_0018_DECISIONS,
             "b4437df6-6b36-4c8c-b7c2-9173dba51471",
             "Documents a decision that has been made.",
             DecisionProperties.class),

    /**
     * Links a decision to an element that represents an outcome of the decision.
     */
    OUTCOME_RELATIONSHIP("133a8d2d-476c-4b42-b5f8-3a4f2cdf5348",
                         "Outcome",
                         OpenMetadataWikiPages.MODEL_0018_DECISIONS,
                         "deab210a-2800-46fe-93c8-2d548ddcd30c",
                         "Links a decision to an element that represents an outcome of the decision.",
                         OutcomeProperties.class,
                         OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Links an element that was assessed to the decision that the assessment contributed to.
     */
    ASSESSMENT_RELATIONSHIP("512b845c-7440-4d26-a725-d5f0215f0e94",
                            "Assessment",
                            OpenMetadataWikiPages.MODEL_0018_DECISIONS,
                            "bcc272b6-dbe9-4b8f-a40e-d7252ac4d7a8",
                            "Links an element that was assessed to the decision that the assessment contributed to.",
                            AssessmentProperties.class,
                            OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0019 More Information */

    /**
     * Link to indicate that a referenceable provides additional information about another referenceable.
     */
    MORE_INFORMATION_RELATIONSHIP("1cbf059e-2c11-4e0c-8aae-1da42c1ee73f",
                                  "MoreInformation",
                                  OpenMetadataWikiPages.MODEL_0019_MORE_INFORMATION,
                                  "2d3f4815-d8e7-44c3-88cc-f587cfe26e70",
                                  "Link to indicate that a referenceable provides additional information about another referenceable.",
                                  MoreInformationProperties.class,
                                  OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * Links supporting resources to a referenceable (typically an Actor Profile, Connector, Governance Domain, Project, Meeting or Community).
     */
    RESOURCE_LIST_RELATIONSHIP("73cf5658-6a73-4ebc-8f4d-44fdfac0b437",
                               "ResourceList",
                               OpenMetadataWikiPages.MODEL_0019_MORE_INFORMATION,
                               "cb027494-8de7-43cc-845c-57d4f0bbf6d5",
                               "Links supporting resources to a referenceable (typically an Actor Profile, Connector, Governance Domain, Project, Meeting or Community).",
                               ResourceListProperties.class,
                               OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0020 Property Facets */

    /**
     * Additional properties that support a particular vendor or service.
     */
    PROPERTY_FACET("6403a704-aad6-41c2-8e08-b9525c006f85",
                   "PropertyFacet",
                   OpenMetadataWikiPages.MODEL_0020_PROPERTY_FACETS,
                   "ff8c80af-5eb2-43a4-ae1c-1920d4a1a619",
                   "Additional properties that support a particular vendor or service.",
                   PropertyFacetProperties.class),

    /**
     * Link between a property facet and the element it relates to.
     */
    REFERENCEABLE_FACET_RELATIONSHIP("58c87647-ada9-4c90-a3c3-a40ace46b1f7",
                                     "ReferenceableFacet",
                                     OpenMetadataWikiPages.MODEL_0020_PROPERTY_FACETS,
                                     "2393b97a-436a-44f6-a5ef-45ad8b16b5d4",
                                     "Link between a property facet and the element it relates to.",
                                     ReferenceableFacetProperties.class,
                                     OpenMetadataRelationshipPurpose.ATTACHMENT),

    /* Model 0021 Collections */

    /**
     * A group of related items.
     */
    COLLECTION("347005ba-2b35-4670-b5a7-12c9ebed0cf7",
               "Collection",
               OpenMetadataWikiPages.MODEL_0021_COLLECTIONS,
               "b5ff9f14-e7eb-465b-8803-b1ba6ea3a8afe",
               "A group of related items.",
               CollectionProperties.class),

    /**
     * Identifies a member of a collection.
     */
    COLLECTION_MEMBERSHIP_RELATIONSHIP("5cabb76a-e25b-4bb5-8b93-768bbac005af",
                                       "CollectionMembership",
                                       OpenMetadataWikiPages.MODEL_0021_COLLECTIONS,
                                       "5fdfa2b1-7511-4700-aa27-e87458b93446",
                                       "Identifies a member of a collection.",
                                       CollectionMembershipProperties.class,
                                       OpenMetadataRelationshipPurpose.MEMBERSHIP),

    /**
     * This collection is the root collection in a collection hierarchy.
     */
    ROOT_COLLECTION("128753c9-9518-47ba-9576-e88a8466e895",
                    "RootCollection",
                    OpenMetadataWikiPages.MODEL_0021_COLLECTIONS,
                    "d7ea11e7-fc49-4ab1-9482-f088328e052e",
                    "This collection is the root collection in a collection hierarchy.",
                    RootCollectionProperties.class),

    /**
     * Defines that a collection should be treated like a folder.
     */
    COLLECTION_FOLDER("fecc7c33-274a-4413-9f32-d3d9e255c157",
                      "CollectionFolder",
                      OpenMetadataWikiPages.MODEL_0021_COLLECTIONS,
                      "06af0148-0fc4-4bb0-a972-3af64592e080",
                      "Defines that a collection should be treated like a folder.",
                      CollectionFolderProperties.class),

    /**
     * A collection of IT systems and related equipment supporting a key function of the business.
     */
    IT_SUBSYSTEM("f814d981-913c-4a3c-8204-398e6d772853",
                      "ITSubsystem",
                      OpenMetadataWikiPages.MODEL_0021_COLLECTIONS,
                      "1c9ede84-88ad-4635-af7b-ea8088871a3f",
                      "A collection of IT systems and related equipment supporting a key function of the business.",
                      ITSubsystemProperties.class),

    /**
     * This collection identifies a set of elements that are part of a folio of work or responsibility.
     */
    FOLIO_COLLECTION("69edc84c-e3d2-4f13-b746-bf6eaffd26bb",
                     "Folio",
                     OpenMetadataWikiPages.MODEL_0021_COLLECTIONS,
                     "0b904bcf-796f-40e1-b562-87bdbcff11e6",
                     "This collection identifies a set of elements that are part of a folio of work or responsibility.",
                     FolioProperties.class),

    /**
     * This collection is the home collection for a referenceable.
     */
    HOME_COLLECTION("16274db0-ebd8-4a2b-b8ba-134a3f4d6130",
                    "HomeCollection",
                    OpenMetadataWikiPages.MODEL_0021_COLLECTIONS,
                    "e1138106-f222-4847-ba1e-c6f014de7b4a",
                    "This collection is the home collection for a referenceable.",
                    HomeCollectionProperties.class),

    /**
     * Defines that a collection is a set of external references such as external data/model sources, links to media, or cited documents.
     */
    REFERENCE_LIST_COLLECTION("f78e6fd3-0e76-42b4-9404-67dc458708ba",
                              "ReferenceList",
                              OpenMetadataWikiPages.MODEL_0021_COLLECTIONS,
                              "31e8779d-226a-48f3-ba24-a75f61620d7c",
                              "Defines that a collection is a set of external references such as external data/model sources, links to media, or cited documents.",
                              ReferenceListProperties.class),

    /**
     * A collection that lists elements that have been part of recent activity.
     */
    RECENT_ACCESS_COLLECTION("e68d7cdf-08bc-4eee-844b-502f5940082",
                             "RecentAccess",
                             OpenMetadataWikiPages.MODEL_0021_COLLECTIONS,
                             "e3c0d70e-8d9c-4575-a21d-dcc7a2bb5dcc",
                             "A collection that lists elements that have been part of recent activity.",
                             RecentAccessProperties.class),

    /**
     * Defines how the collection is being used.
     */
    COLLECTION_KIND_CLASSIFICATION("a68bae73-40c7-4a93-8e07-a1247baaae3d",
                                   "CollectionKind",
                                   OpenMetadataWikiPages.MODEL_0021_COLLECTIONS,
                                   "db68722e-39a3-49b3-ba6f-ad00a880c91c",
                                   "Defines how the collection is being used.",
                                   CollectionKindProperties.class,
                                   OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * Defines a list of activities such as ToDos, Tasks, etc...
     */
    WORK_ITEM_LIST_COLLECTION("9d958a7c-5fca-4acc-83b3-f59b70e73f54",
                              "WorkItemList",
                              OpenMetadataWikiPages.MODEL_0021_COLLECTIONS,
                              "2ee49f29-da72-490f-a6c4-e7525516e6f0",
                              "Defines a list of activities such as ToDos, Tasks, etc...",
                              WorkItemListProperties.class),

    /**
     * Defines a list of elements that are being worked on by a process or by a group of people.
     */
    WORKING_SET_COLLECTION("2964faac-2716-4b77-ae20-4793391357e6",
                              "WorkingSet",
                              OpenMetadataWikiPages.MODEL_0021_COLLECTIONS,
                              "415dd715-9013-421e-8fc3-5429449e8024",
                              "Defines a list of elements that are being worked on by a process or by a group of people.",
                              WorkingSetProperties.class),

    /**
     * Defines a list of elements that are grouped under a particular namespace.
     */
    NAMESPACE_COLLECTION("1a0849e0-c97b-4d99-adda-e22cdbb99ff9",
                         "Namespace",
                         OpenMetadataWikiPages.MODEL_0021_COLLECTIONS,
                         "34b65dcd-de83-463c-9be6-30d765b42a6c",
                         "Defines a set of elements that are grouped under a particular namespace.",
                         NamespaceProperties.class),

    /* Model 0022 Translations */

    /**
     * A collection of translated properties.
     */
    TRANSLATION_DETAIL("d7df0579-8671-48f0-a8aa-38a487d418c8",
                       "TranslationDetail",
                       OpenMetadataWikiPages.MODEL_0022_TRANSLATIONS,
                       "953e0048-e4da-4056-8dd1-2cb5caa5336a",
                       "A collection of translated properties.",
                       TranslationDetailProperties.class),

    /**
     * Links an entity to a collection of translated properties.
     */
    TRANSLATION_LINK_RELATIONSHIP("576228af-33ec-4588-ba4e-6a864a097e10",
                                  "TranslationLink",
                                  OpenMetadataWikiPages.MODEL_0022_TRANSLATIONS,
                                  "8baaef81-c7f8-4537-9ba7-36c629998343",
                                  "Links an entity to a collection of translated properties.",
                                  TranslationLinkProperties.class,
                                  OpenMetadataRelationshipPurpose.ATTACHMENT),

    /* Model 0025 Locations */

    /**
     * A physical place, digital location or area.
     */
    LOCATION("3e09cb2b-5f15-4fd2-b004-fe0146ad8628",
             "Location",
             OpenMetadataWikiPages.MODEL_0025_LOCATIONS,
             "b9ab8933-9453-4cfd-9fa7-61c8dd99934a",
             "A physical place, digital location or area.",
             LocationProperties.class),

    /**
     * A location linked to a physical place.
     */
    FIXED_LOCATION_CLASSIFICATION("bc111963-80c7-444f-9715-946c03142dd2",
                                  "FixedLocation",
                                  OpenMetadataWikiPages.MODEL_0025_LOCATIONS,
                                  "6c543c13-890e-4df5-968e-d06a38f11bf5",
                                  "A location linked to a physical place.",
                                  FixedLocationProperties.class,
                                  OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * A location that protects the assets in its care.
     */
    SECURE_LOCATION_CLASSIFICATION("e7b563c0-fcdd-4ba7-a046-eecf5c4638b8",
                                   "SecureLocation",
                                   OpenMetadataWikiPages.MODEL_0025_LOCATIONS,
                                   "efdc3472-bb97-4340-aefe-b954b64aba4d",
                                   "A location that protects the assets in its care.",
                                   SecureLocationProperties.class,
                                   OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * A digital location.
     */
    CYBER_LOCATION_CLASSIFICATION("f9ec3633-8ac8-480b-aa6d-5e674b9e1b17",
                                  "CyberLocation",
                                  OpenMetadataWikiPages.MODEL_0025_LOCATIONS,
                                  "51be87f3-f16e-4ff7-bce1-9d91d6f26959",
                                  "A digital location.",
                                  CyberLocationProperties.class,
                                  OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * A resource that is not restricted to a single physical location.
     */
    MOBILE_RESOURCE_CLASSIFICATION("b25fb90d-8fa2-4aa9-b884-ff0a6351a697",
                                   "MobileResource",
                                   OpenMetadataWikiPages.MODEL_0025_LOCATIONS,
                                   "ccc9a6f2-f6dc-4236-8a9b-e122a2988bc3",
                                   "A resource that is not restricted to a single physical location.",
                                   MobileResourceProperties.class,
                                   OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * Location of a person or object represented by the linked to element.
     */
    KNOWN_LOCATION_RELATIONSHIP("bc236b62-d0e6-4c5c-93a1-3a35c3dba7b1",
                                "KnownLocation",
                                OpenMetadataWikiPages.MODEL_0025_LOCATIONS,
                                "1879264f-938b-457a-9e4a-cd8960195868",
                                "Location of a person or object represented by the linked to element.",
                                KnownLocationProperties.class,
                                OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * Link between two locations to show one is nested inside another.
     */
    NESTED_LOCATION_RELATIONSHIP("f82a96c2-95a3-4223-88c0-9cbf2882b772",
                                 "NestedLocation",
                                 OpenMetadataWikiPages.MODEL_0025_LOCATIONS,
                                 "de4a6f41-55ff-4532-8810-c70c0e5253ed",
                                 "Link between two locations to show one is nested inside another.",
                                 NestedLocationProperties.class,
                                 OpenMetadataRelationshipPurpose.MEMBERSHIP),

    /**
     * Link between two locations that are next to one another.
     */
    ADJACENT_LOCATION_RELATIONSHIP("017d0518-fc25-4e5e-985e-491d91e61e17",
                                   "AdjacentLocation",
                                   OpenMetadataWikiPages.MODEL_0025_LOCATIONS,
                                   "ec37be06-e8ed-48e6-9e94-40da18c7366b",
                                   "Link between two locations that are next to one another.",
                                   AdjacentLocationProperties.class,
                                   OpenMetadataRelationshipPurpose.PEER),

    /* Model 0026 Endpoints */

    /**
     * Defines an endpoint associated with a server.
     */
    SERVER_ENDPOINT_RELATIONSHIP("2b8bfab4-8023-4611-9833-82a0dc95f187",
                                 "ServerEndpoint",
                                 OpenMetadataWikiPages.MODEL_0026_ENDPOINTS,
                                 "18dc6138-5745-4a66-b162-11e75d6b514e",
                                 "Defines an endpoint associated with a server.",
                                 ServerEndpointProperties.class,
                                 OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /**
     * Description of the network address and related information needed to call a software service.
     */
    ENDPOINT("dbc20663-d705-4ff0-8424-80c262c6b8e7",
             "Endpoint",
             OpenMetadataWikiPages.MODEL_0026_ENDPOINTS,
             "86da5332-80cf-4bef-8881-646eb410c53c",
             "Description of the network address and related information needed to call a software service.",
             EndpointProperties.class),

    /* Model 0030 Operating Platforms */

    /**
     * Hardware and base software that supports an IT system.
     */
    IT_INFRASTRUCTURE("151e6dd1-54a0-4b7f-a072-85caa09d1dda",
                      "ITInfrastructure",
                      OpenMetadataWikiPages.MODEL_0030_OPERATING_PLATFORMS,
                      "6da11871-b04e-4973-beb5-4b1aac37e164",
                      "Hardware and base software that supports an IT system.",
                      ITInfrastructureProperties.class),

    /**
     * Characteristics of the operating system in use within a host.
     */
    OPERATING_PLATFORM("bd96a997-8d78-42f6-adf7-8239bc98501c",
                       "OperatingPlatform",
                       OpenMetadataWikiPages.MODEL_0030_OPERATING_PLATFORMS,
                       "b1dc416d-7750-4ec5-88ce-b5125ebf4497",
                       "Characteristics of the operating system in use within a host.",
                       OperatingPlatformProperties.class),

    /**
     * Identifies the operating platform installed on the IT Infrastructure asset.
     */
    OPERATING_PLATFORM_USE_RELATIONSHIP("0943e0ba-73ac-476b-8ebe-2ef30ba44976",
                                        "OperatingPlatformUse",
                                        OpenMetadataWikiPages.MODEL_0030_OPERATING_PLATFORMS,
                                        "8030885a-6639-40a6-8b02-277553ab6041",
                                        "Identifies the operating platform installed on the IT Infrastructure asset.",
                                        OperatingPlatformUseProperties.class,
                                        OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /**
     * Shows the software packages being used within a digital resource.
     */
    SOFTWARE_PACKAGE_DEPENDENCY_RELATIONSHIP("2c05beaf-e313-47f8-ac18-2298140b2ad9",
                                             "SoftwarePackageDependency",
                                             OpenMetadataWikiPages.MODEL_0030_OPERATING_PLATFORMS,
                                             "3e483839-d163-49b5-9c63-9f47ece44af9",
                                             "Shows the software packages being used within a digital resource.",
                                             SoftwarePackageDependencyProperties.class,
                                             OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * A collection of runnable software components.
     */
    SOFTWARE_ARCHIVE("4c4bfc3f-1374-4e4c-a76d-c8e82b2cafaa",
                     "SoftwareArchive",
                     OpenMetadataWikiPages.MODEL_0030_OPERATING_PLATFORMS,
                     "1119fa39-2097-40f1-971b-80ae11dbe436",
                     "A collection of runnable software components.",
                     SoftwareArchiveProperties.class),

    /**
     * Defines the base software installed on the operating platform.
     */
    OPERATING_PLATFORM_MANIFEST_RELATIONSHIP("e5bd6acf-932c-4d9c-85ff-941a8e4451db",
                                             "OperatingPlatformManifest",
                                             OpenMetadataWikiPages.MODEL_0030_OPERATING_PLATFORMS,
                                             "7f9da435-57dd-41ac-a57a-a8a0a2993358",
                                             "Defines the base software installed on the operating platform.",
                                             OperatingPlatformManifestProperties.class,
                                             OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /**
     * Identifies a collection of software packages.
     */
    SOFTWARE_PACKAGE_MANIFEST_CLASSIFICATION("e328ae6e-0b16-4490-9883-c953b4258841",
                                             "SoftwarePackageManifest",
                                             OpenMetadataWikiPages.MODEL_0030_OPERATING_PLATFORMS,
                                             "6c6fc06b-73c7-46b1-8e4e-068559f04bac",
                                             "Identifies a collection of software packages.",
                                             SoftwarePackageManifestProperties.class,
                                             OpenMetadataClassificationPurpose.CATEGORY),

    /* Model 0035 Complex Hosts */

    /**
     * Named IT infrastructure system that supports multiple software platforms and servers.
     */
    HOST("1abd16db-5b8a-4fd9-aee5-205db3febe99",
         "Host",
         OpenMetadataWikiPages.MODEL_0035_HOSTS,
         "2f97b8f6-a136-4e30-8fc2-4fc129a4f272",
         "Named IT infrastructure system that supports multiple software platforms and servers.",
         HostProperties.class),

    /**
     * Identifies an IT Infrastructure asset that is deployed to a specific destination.
     */
    DEPLOYED_ON_RELATIONSHIP("6932ba75-9522-4a06-a4a4-ee60a4df6aab",
                             "DeployedOn",
                             OpenMetadataWikiPages.MODEL_0035_HOSTS,
                             "d727b3ce-d58b-45d5-8abc-55b1394e030a",
                             "Identifies an IT Infrastructure asset that is deployed to a specific destination.",
                             DeployedOnProperties.class,
                             OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /**
     * A group of hosts operating together to provide a scalable platform.
     */
    HOST_CLUSTER("9794f42f-4c9f-4fe6-be84-261f0a7de890",
                 "HostCluster",
                 OpenMetadataWikiPages.MODEL_0035_HOSTS,
                 "cfa602ae-5109-4ae0-8e8c-d066f8f3fe2d",
                 "A group of hosts operating together to provide a scalable platform.",
                 HostClusterProperties.class),

    /**
     * Identifies a host as a member of a host cluster.
     */
    HOST_CLUSTER_MEMBER_RELATIONSHIP("1a1c3933-a583-4b0c-9e42-c3691296a8e0",
                                     "HostClusterMember",
                                     OpenMetadataWikiPages.MODEL_0035_HOSTS,
                                     "0381865a-4230-4689-ba10-7f8d511bc3b0",
                                     "Identifies a host as a member of a host cluster.",
                                     HostClusterMemberProperties.class,
                                     OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /**
     * A computer that is hosting software directly on its operating system.
     */
    BARE_METAL_COMPUTER("8ef355d4-5cd7-4038-8337-62671b088920",
                        "BareMetalComputer",
                        OpenMetadataWikiPages.MODEL_0035_HOSTS,
                        "05e43e67-63c6-4133-af07-a19f5c5b33d6",
                        "A computer that is hosting software directly on its operating system.",
                        BareMetalComputerProperties.class),

    /**
     * A virtual machine that uses a hypervisor to virtualize hardware.
     */
    VIRTUAL_MACHINE("28452091-6b27-4f40-8e31-47ce34f58387",
                    "VirtualMachine",
                    OpenMetadataWikiPages.MODEL_0035_HOSTS,
                    "d8eef565-11b0-4e0c-8700-c80641405b8d",
                    "A virtual machine that uses a hypervisor to virtualize hardware.",
                    VirtualMachineProperties.class),

    /**
     * Container-based virtual host that mimics a cut-down operating system.
     */
    VIRTUAL_CONTAINER("e2393236-100f-4ac0-a5e6-ce4e96c521e7",
                      "VirtualContainer",
                      OpenMetadataWikiPages.MODEL_0035_HOSTS,
                      "af2ae526-9f7b-4244-9bfc-819b7a902cb6",
                      "Container-based virtual host that mimics a cut-down operating system.",
                      VirtualContainerProperties.class),

    /* Model 0036 Storage */

    /**
     * A persistent storage volume.
     */
    STORAGE_VOLUME("14145458-f0d0-4955-8899-b8a2874708c9",
                   "StorageVolume",
                   OpenMetadataWikiPages.MODEL_0036_STORAGE,
                   "d644ca65-53a6-40c1-9925-4c7c55d138d9",
                   "A persistent storage volume.",
                   StorageVolumeProperties.class),

    /**
     * Links infrastructure to a persistent storage volume.
     */
    ATTACHED_STORAGE_RELATIONSHIP("2cf1e949-7189-4bf2-8ee4-e1318e59abd7",
                                  "AttachedStorage",
                                  OpenMetadataWikiPages.MODEL_0036_STORAGE,
                                  "380e749e-a406-4359-89b4-e6a96646819c",
                                  "Links infrastructure to a persistent storage volume.",
                                  AttachedStorageProperties.class,
                                  OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /* Model 0037 Software Server Platforms */

    /**
     * Software services packaged as an operating system process to support a runtime environment for a virtual software server.
     */
    SOFTWARE_SERVER_PLATFORM("ba7c7884-32ce-4991-9c41-9778f1fec6aa",
                             "SoftwareServerPlatform",
                             OpenMetadataWikiPages.MODEL_0037_SOFTWARE_SERVER_PLATFORMS,
                             "a69951e5-feab-4964-a23f-02d40a8f8938",
                             "Software services packaged as an operating system process to support a runtime environment for a virtual software server.",
                             SoftwareServerPlatformProperties.class),

    /* Model 0040 Software Servers */

    /**
     * Software services to support a runtime environment for applications and data stores.
     */
    SOFTWARE_SERVER("aa7c7884-32ce-4991-9c41-9778f1fec6aa",
                    "SoftwareServer",
                    OpenMetadataWikiPages.MODEL_0040_SOFTWARE_SERVERS,
                    "8cf6cb11-4a8d-4c1f-a246-8c8079a0319d",
                    "Software services to support a runtime environment for applications and data stores.",
                    SoftwareServerProperties.class),

    /* Model 0042 Software Capabilities */

    /**
     * A software implemented function such as a software service or engine.
     */
    SOFTWARE_CAPABILITY("54055c38-b9ad-4a66-a75b-14dc643d4c69",
                        "SoftwareCapability",
                        OpenMetadataWikiPages.MODEL_0042_SOFTWARE_CAPABILITIES,
                        "7fb02c7c-4a41-455b-ab7e-73e0afe7789f",
                        "A software implemented function such as a software service or engine.",
                        SoftwareCapabilityProperties.class),

    /**
     * Identifies a software capability that is deployed to an instance of IT infrastructure.
     */
    SUPPORTED_SOFTWARE_CAPABILITY_RELATIONSHIP("2480aa71-44c5-414d-8b32-9c4340786d77",
                                               "SupportedSoftwareCapability",
                                               OpenMetadataWikiPages.MODEL_0042_SOFTWARE_CAPABILITIES,
                                               "47fc8ae9-5f6b-42e8-bb9d-c261cc9371f3",
                                               "Identifies a software capability that is deployed to an instance of IT infrastructure.",
                                               SupportedSoftwareCapabilityProperties.class,
                                               OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /* Model 0045 Servers and Assets */

    /**
     * Defines that a server capability is associated with an asset.
     */
    CAPABILITY_ASSET_USE_RELATIONSHIP("56315447-88a6-4235-ba91-fead86524ebf",
                                      "CapabilityAssetUse",
                                      OpenMetadataWikiPages.MODEL_0045_SERVERS_AND_ASSETS,
                                      "fb79cb7f-fcec-4798-a165-ebf4649c8513",
                                      "Defines that a server capability is associated with an asset.",
                                      CapabilityAssetUseProperties.class,
                                      OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /* Model 0050 Applications and Processes */

    /**
     * A server capability supporting a specific business function.
     */
    APPLICATION("58280f3c-9d63-4eae-9509-3f223872fb25",
                "Application",
                OpenMetadataWikiPages.MODEL_0050_APPS_AND_PROCESSES,
                "920182b0-bf3c-4558-ad4b-a23804f00221",
                "A server capability supporting a specific business function.",
                ApplicationProperties.class),

    /**
     * A capability that manages callable APIs.
     */
    API_MANAGER("283a127d-3acd-4d64-b558-1fce9db9a35b",
                "APIManager",
                OpenMetadataWikiPages.MODEL_0050_APPS_AND_PROCESSES,
                "dfbbb1d9-6c9c-4cfb-bc07-e48e07936ebf",
                "A capability that manages callable APIs.",
                APIManagerProperties.class),

    /**
     * A capability that supports REST APIs in a server.
     */
    REST_API_MANAGER("cb337e45-929d-48a2-89c7-a25b8de578c6",
                     "RESTAPIManager",
                     OpenMetadataWikiPages.MODEL_0050_APPS_AND_PROCESSES,
                     "86f6504a-f7e1-441e-9143-38d67c52ff40",
                     "A capability that supports REST APIs in a server.",
                     RESTAPIManagerProperties.class),

    /**
     * A capability that supports the authorization of requests.
     */
    AUTHORIZATION_MANAGER("f862880f-222d-4827-8412-9013cd1f85c2",
                          "AuthorizationManager",
                          OpenMetadataWikiPages.MODEL_0050_APPS_AND_PROCESSES,
                          "6a33c5e9-39d7-4f0d-a81a-92faeda756d6",
                          "A capability that supports the authorization of requests.",
                          AuthorizationManagerProperties.class),

    /**
     * A capability that supports the identification/authentication of users.
     */
    USER_AUTHENTICATION_MANAGER("2de822e6-dad2-4df0-b5d8-13f82ffc33c1",
                                "UserAuthenticationManager",
                                OpenMetadataWikiPages.MODEL_0050_APPS_AND_PROCESSES,
                                "4a8d9d89-7936-4ae8-ae1d-5d327e0e7cad",
                                "A capability that supports the identification/authentication of users.",
                                UserAuthenticationManagerProperties.class),

    /**
     * A capability that ends and/or receives events as part of its software function.
     */
    EVENT_MANAGER("98383304-ca78-492a-b0a2-1bd46d690ed3",
                  "EventManager",
                  OpenMetadataWikiPages.MODEL_0050_APPS_AND_PROCESSES,
                  "1d4324e9-0696-4bab-bbf8-6f4c7c0643d4",
                  "A capability that ends and/or receives events as part of its software function.",
                  EventManagerProperties.class),

    /**
     * A capability that supports event-based services, typically around topics.
     */
    EVENT_BROKER("309dfc3c-663b-4732-957b-e4a084436314",
                 "EventBroker",
                 OpenMetadataWikiPages.MODEL_0050_APPS_AND_PROCESSES,
                 "5cde95af-6bb8-4c83-9178-b05a995e32cb",
                 "A capability that supports event-based services, typically around topics.",
                 EventBrokerProperties.class),

    /**
     * A capability that manages collections of stored data.
     */
    DATA_MANAGER("82efa1fa-501f-4ac7-942c-6536c4a1cd61",
                 "DataManager",
                 OpenMetadataWikiPages.MODEL_0050_APPS_AND_PROCESSES,
                 "b2151b29-e115-417f-a711-521a9d66f99b",
                 "A capability that manages collections of stored data.  It typically maintains a schema to describe how data is formatted and that schema is used in the query and maintenance APIs by the caller to work with the data they desire.",
                 DataManagerProperties.class),

    /**
     * Defines a capability that manages data organized as relational schemas.
     */
    DATABASE_MANAGER("68b35c1e-6c28-4ac3-94f9-2c3dbcbb79e9",
                     "DatabaseManager",
                     OpenMetadataWikiPages.MODEL_0050_APPS_AND_PROCESSES,
                     "b41f74bf-a633-49c4-9fda-3d4d5f82b066",
                     "Defines a capability that manages data organized as relational schemas.  It is also responsible for managing the data including maintaining query indexes, statistics and backups.",
                     DatabaseManagerProperties.class),

    /**
     * Defines a capability that manages data organized as relational schemas.
     */
    DATA_ACCESS_MANAGER("c7e4008e-779e-4586-85f1-ab6264eb54e9",
                        "DataAccessManager",
                        OpenMetadataWikiPages.MODEL_0050_APPS_AND_PROCESSES,
                        "d54ad0a0-5254-4bf6-903c-82c1337eb209",
                        "Defines a capability that manages data organized as structured schemas (typically relational tables and columns).  It does this by linking the schemas to data sources that are external to its own storage.",
                        DataAccessManagerProperties.class),

    /**
     * A capability that manages collections of descriptions about people, places, digital assets, things, ...
     */
    INVENTORY_CATALOG("f4fffcc0-d9eb-4bb9-8aff-0718932f689e",
                      "InventoryCatalog",
                      OpenMetadataWikiPages.MODEL_0050_APPS_AND_PROCESSES,
                      "df539ee4-fb5a-4555-8697-c391e244557d",
                      "A capability that manages collections of descriptions about people, places, digital assets, things, ...",
                      InventoryCatalogProperties.class),

    /* Model 0055 Data Processing Engines */

    /**
     * A programmable engine for running automated processes.
     */
    ENGINE("3566527f-b1bd-4e7a-873e-a3e04d5f2a14",
           "Engine",
           OpenMetadataWikiPages.MODEL_0055_DATA_PROCESSING_ENGINES,
           "8742ae9e-6ce4-48f1-baaf-8c7cae123092",
           "A programmable engine for running automated processes.",
           EngineProperties.class),

    /**
     * An engine capable of running a mixture of human and automated tasks as part of a workflow process.
     */
    WORKFLOW_ENGINE("37a6d212-7c4a-4a82-b4e2-601d4358381c",
                    "WorkflowEngine",
                    OpenMetadataWikiPages.MODEL_0055_DATA_PROCESSING_ENGINES,
                    "c980f0ad-c7f1-492b-96c3-ea85327f56de",
                    "An engine capable of running a mixture of human and automated tasks as part of a workflow process.",
                    WorkflowEngineProperties.class),

    /**
     * An engine capable of creating reports by combining information from multiple data sets.
     */
    REPORTING_ENGINE("e07eefaa-16e0-46cf-ad54-bed47fb15812",
                     "ReportingEngine",
                     OpenMetadataWikiPages.MODEL_0055_DATA_PROCESSING_ENGINES,
                     "04051763-2945-47c0-856c-dbe9278d7cb9",
                     "An engine capable of creating reports by combining information from multiple data sets.",
                     ReportingEngineProperties.class),

    /**
     * An engine capable of running analytics models using data from one or more data sets.
     */
    ANALYTICS_ENGINE("1a0dc6f6-7980-42f5-98bd-51e56543a07e",
                     "AnalyticsEngine",
                     OpenMetadataWikiPages.MODEL_0055_DATA_PROCESSING_ENGINES,
                     "a1db5c5b-c7c9-41b1-9b37-7f1f3eb40dea",
                     "An engine capable of running analytics models using data from one or more data sets.",
                     AnalyticsEngineProperties.class),

    /**
     * An engine capable of copying data from one data store to another.
     */
    DATA_MOVEMENT_ENGINE("d2ed6621-9d99-4fe8-843a-b28d816cf888",
                         "DataMovementEngine",
                         OpenMetadataWikiPages.MODEL_0055_DATA_PROCESSING_ENGINES,
                         "b4df7850-45a5-4ba0-8216-3828480dc2c1",
                         "An engine capable of copying data from one data store to another.",
                         DataMovementEngineProperties.class),

    /**
     * An engine capable of creating new data sets by dynamically combining data from one or more data stores or data sets.
     */
    DATA_VIRTUALIZATION_ENGINE("03e25cd0-03d7-4d96-b28b-eed671824ed6",
                               "DataVirtualizationEngine",
                               OpenMetadataWikiPages.MODEL_0055_DATA_PROCESSING_ENGINES,
                               "faa47e2b-4987-4ad8-bc39-5a4f91f9658c",
                               "An engine capable of creating new data sets by dynamically combining data from one or more data stores or data sets.",
                               DataVirtualizationEngineProperties.class),

    /* Model 0056 Resource Managers */

    /**
     * Defines a manager of resources.  Typically, a software capability or an asset.
     */
    RESOURCE_MANAGER("bb6568e6-a2d8-4dfe-b9d6-6bd0119aa70e",
                     "ResourceManager",
                     OpenMetadataWikiPages.MODEL_0056_RESOURCE_MANAGERS,
                     "5116814c-5745-4b53-9a44-b68e4a07b045",
                     "Defines a manager of resources.  Typically, a software capability or an asset.",
                     ResourceManagerProperties.class),

    /**
     * Defines a software source code library that provides version control.
     */
    SOURCE_CONTROL_LIBRARY("0ef3c90d-20d7-4259-8d66-9c8bb109f2ae",
                           "SourceControlLibrary",
                           OpenMetadataWikiPages.MODEL_0056_RESOURCE_MANAGERS,
                           "0caee5fd-b64b-4b38-97c6-38816cc4015c",
                           "Defines a software source code library that provides version control.",
                           SourceControlLibraryProperties.class),

    /**
     * Defines a managed collection of requirements, defects and proposed changes to a project.
     */
    CHANGE_MANAGEMENT_LIBRARY("4e236548-b802-4a1d-a329-4abdeaae5323",
                              "ChangeManagementLibrary",
                              OpenMetadataWikiPages.MODEL_0056_RESOURCE_MANAGERS,
                              "cd17363a-7b57-4ca5-9ed3-d07a7ddfa497",
                              "Defines a managed collection of requirements, defects and proposed changes to a project.",
                              ChangeManagementLibraryProperties.class),

    /**
     * Defines a collection of software modules.  Also known as the definitive software library.
     */
    SOFTWARE_LIBRARY("5708fa1a-2b64-4706-8e14-a020e4567db3",
                     "SoftwareLibrary",
                     OpenMetadataWikiPages.MODEL_0056_RESOURCE_MANAGERS,
                     "db77d01b-11ba-44cf-bab3-0a9c5e980843",
                     "Defines a collection of software modules.  Also known as the definitive software library.",
                     SoftwareLibraryProperties.class),

    /**
     * A capability that supports a store of files organized into a hierarchy of file folders.
     */
    FILE_SYSTEM("cab5ba1d-cfd3-4fca-857d-c07711fc4157",
                "FileSystem",
                OpenMetadataWikiPages.MODEL_0056_RESOURCE_MANAGERS,
                "5a2077a7-6ff3-46b0-8799-93082e8a43b3",
                "A capability that supports a store of files organized into a hierarchy of file folders.",
                FileSystemProperties.class),

    /**
     * Identifies a software server capability as a manager of a collection of files and folders.
     */
    FILE_MANAGER("eadec807-02f0-4d6f-911c-261eddd0c2f5",
                 "FileManager",
                 OpenMetadataWikiPages.MODEL_0056_RESOURCE_MANAGERS,
                 "f126a519-bbae-4b2a-9e88-0c9ebf4494a9",
                 "Identifies a software server capability as a manager of a collection of files and folders.",
                 FileManagerProperties.class),

    /**
     * A system that stores descriptions of individuals and their roles/interests in an organization.
     */
    USER_PROFILE_MANAGER("53ef4062-9e0a-4892-9824-8d51d4ad59d3",
                         "UserProfileManager",
                         OpenMetadataWikiPages.MODEL_0056_RESOURCE_MANAGERS,
                         "c62b9be8-c01e-4750-9ef6-4687077614a2",
                         "A system that stores descriptions of individuals and their roles/interests in an organization.",
                         UserProfileManagerProperties.class),

    /**
     * A system that stores the access rights and groups for users (people and automated processes).
     */
    USER_ACCESS_DIRECTORY("29c98cf7-32b3-47d2-a411-48c1c9967e6d",
                          "UserAccessDirectory",
                          OpenMetadataWikiPages.MODEL_0056_RESOURCE_MANAGERS,
                          "e8f1cd26-31db-4663-9cd6-67e9e6a4ac19",
                          "A system that stores the access rights and groups for users (people and automated processes).",
                          UserAccessDirectoryProperties.class),

    /**
     * A system that manages the consolidation and reconciliation of master data - typically people, organizations, products and accounts.
     */
    MASTER_DATA_MANAGER("5bdad12e-57e7-4ff9-b7be-5d869e77d30b",
                        "MasterDataManager",
                        OpenMetadataWikiPages.MODEL_0056_RESOURCE_MANAGERS,
                        "5e9d07f7-977c-4f60-a3c1-1e1107db6df1",
                        "A system that manages the consolidation and reconciliation of master data - typically people, organizations, products and accounts.",
                        MasterDataManagerProperties.class),

    /**
     * Identifies a server capability that is distributing events from a topic to its subscriber list.
     */
    NOTIFICATION_MANAGER("3e7502a7-396a-4737-a106-378c9c94c105",
                         "NotificationManager",
                         OpenMetadataWikiPages.MODEL_0056_RESOURCE_MANAGERS,
                         "6a6ce1e2-7d09-47c7-a996-6ac839ca4ae8",
                         "Identifies a server capability that is distributing events from a topic to its subscriber list.",
                         NotificationManagerProperties.class),

    /**
     * Identifies a software capability as a manager of controlled documents and related media.
     */
    CONTENT_COLLECTION_MANAGER("dbde6a5b-fc89-4b04-969a-9dc09a60ebd7",
                               "ContentCollectionManager",
                               OpenMetadataWikiPages.MODEL_0056_RESOURCE_MANAGERS,
                               "8cb201bf-4213-48cd-bf13-412b1a14e1fc",
                               "Identifies a software capability as a manager of controlled documents and related media.",
                               ContentCollectionManagerProperties.class),

    /* Model 0057 Software Services */

    /**
     * Defines a capability that provides externally callable functions to other services.
     */
    SOFTWARE_SERVICE("f3f69251-adb1-4042-9d95-70082f95a028",
                     "SoftwareService",
                     OpenMetadataWikiPages.MODEL_0057_SOFTWARE_SERVICES,
                     "b3c83676-88a3-49a5-84d0-15c735dfcd91",
                     "Defines a capability that provides externally callable functions to other services.",
                     SoftwareServiceProperties.class),

    /**
     * A capability enabling a server to access an open metadata repository cohort.
     */
    COHORT_MEMBER("42063797-a78a-4720-9353-52026c75f667",
                  "CohortMember",
                  OpenMetadataWikiPages.MODEL_0057_SOFTWARE_SERVICES,
                  "02a99f36-8a58-4c40-834e-47df456bae31",
                  "A capability enabling a server to access an open metadata repository cohort.",
                  CohortMemberProperties.class),

    /**
     * A group of collaborating open metadata repositories.
     */
    METADATA_REPOSITORY_COHORT("43e7dca2-c7b4-4cdf-a1ea-c9d4f7093893",
                               "MetadataRepositoryCohort",
                               OpenMetadataWikiPages.MODEL_0057_SOFTWARE_SERVICES,
                               "d14c995b-95f0-4ab1-99d7-5cc1b417123d",
                               "A group of collaborating open metadata repositories.",
                               MetadataRepositoryCohortProperties.class),

    /**
     * A metadata repository's registration with an open metadata cohort.
     */
    METADATA_COHORT_PEER_RELATIONSHIP("954cdba1-3d69-4db1-bf0e-d59fd2c25a27",
                                      "MetadataCohortPeer",
                                      OpenMetadataWikiPages.MODEL_0057_SOFTWARE_SERVICES,
                                      "e962cc4c-d673-46c7-b17d-8fa009cebd85",
                                      "A metadata repository's registration with an open metadata cohort.",
                                      MetadataCohortPeerProperties.class,
                                      OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /* Model 0070 Networks and Gateways */

    /**
     * Interconnectivity for systems.
     */
    NETWORK("e0430f59-f021-411a-9d81-883e1ff3f6f6",
            "Network",
            OpenMetadataWikiPages.MODEL_0070_NETWORKS_AND_GATEWAYS,
            "48cecd57-b223-4d23-af15-0efe65f74639",
            "Interconnectivity for systems.",
            NetworkProperties.class),

    /**
     * A connection point enabling network traffic to pass between two networks.
     */
    NETWORK_GATEWAY("9bbae94d-e109-4c96-b072-4f97123f04fd",
                    "NetworkGateway",
                    OpenMetadataWikiPages.MODEL_0070_NETWORKS_AND_GATEWAYS,
                    "7e665e17-f0bc-4c20-95e3-be1fec37bc52",
                    "A connection point enabling network traffic to pass between two networks.",
                    NetworkGatewayProperties.class),

    /**
     * Link from a network to one of its network gateways.
     */
    NETWORK_GATEWAY_LINK_RELATIONSHIP("5bece460-1fa6-41fb-a29f-fdaf65ec8ce3",
                                      "NetworkGatewayLink",
                                      OpenMetadataWikiPages.MODEL_0070_NETWORKS_AND_GATEWAYS,
                                      "c8f17969-ee97-41cf-b5dc-80353a864220",
                                      "Link from a network to one of its network gateways.",
                                      NetworkGatewayLinkProperties.class,
                                      OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /**
     * Shows that network that an endpoint is visible through.
     */
    VISIBLE_ENDPOINT("5e1722c7-0167-49a0-bd77-fbf9dc5eb5bb",
                     "VisibleEndpoint",
                     OpenMetadataWikiPages.MODEL_0070_NETWORKS_AND_GATEWAYS,
                     "fc2a05a1-69bd-437f-bef7-20940a97f052",
                     "Shows that network that an endpoint is visible through.",
                     VisibleEndpointProperties.class,
                     OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /* Model 0090 Cloud Platforms and Services */

    /**
     * A host supporting cloud services.
     */
    CLOUD_PROVIDER_CLASSIFICATION("a2bfdd08-d0a8-49db-bc97-7f240628104",
                                  "CloudProvider",
                                  OpenMetadataWikiPages.MODEL_0090_CLOUD_PLATFORMS,
                                  "0ef5ffaa-6497-40be-8781-5e7e9d74e890",
                                  "A host supporting cloud services.",
                                  CloudProviderProperties.class,
                                  OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * A software server platform supporting cloud services.
     */
    CLOUD_PLATFORM_CLASSIFICATION("1b8f8511-e606-4f65-86d3-84891706ad12",
                                  "CloudPlatform",
                                  OpenMetadataWikiPages.MODEL_0090_CLOUD_PLATFORMS,
                                  "4cf8cae4-e9e1-4ab2-8aeb-ffb393a1c7ff",
                                  "A software server platform supporting cloud services.",
                                  CloudPlatformProperties.class,
                                  OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * A software server supporting cloud services.
     */
    CLOUD_TENANT_CLASSIFICATION("1b8f8522-e606-4f65-86d3-84891706ad12",
                                "CloudTenant",
                                OpenMetadataWikiPages.MODEL_0090_CLOUD_PLATFORMS,
                                "5516ce5f-df5c-485d-90ca-7ab5647e2371",
                                "A software server supporting cloud services.",
                                CloudTenantProperties.class,
                                OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * A service running on a cloud platform.
     */
    CLOUD_SERVICE_CLASSIFICATION("337e7b1a-ad4b-4818-aa3e-0ff3307b2fbe6",
                                 "CloudService",
                                 OpenMetadataWikiPages.MODEL_0090_CLOUD_PLATFORMS,
                                 "78ad50d9-8d7a-4dc3-ac87-697614d7c417",
                                 "A service running on a cloud platform.",
                                 CloudServiceProperties.class,
                                 OpenMetadataClassificationPurpose.CATEGORY),

    /* Model 0110 Actors */

    /**
     * The representation of a person or group of people that are identified to perform an action or take on a responsibility.
     */
    ACTOR("16d2c34a-43db-476b-93ae-6a2996f514ec",
          "Actor",
          OpenMetadataWikiPages.MODEL_0110_ACTORS,
          "93583bce-636d-4981-90db-729aafa6a76f",
          "The representation of a person or group of people that are identified to perform an action or take on a responsibility.",
          ActorProperties.class),

    /**
     * Description of a person, team or automated process that is working with data.
     */
    ACTOR_PROFILE("5a2f38dc-d69d-4a6f-ad26-ac86f118fa35",
                  "ActorProfile",
                  OpenMetadataWikiPages.MODEL_0110_ACTORS,
                  "5669141f-816d-45b4-899d-379674f0bcf3",
                  "Description of a person, team or automated process that is working with data.",
                  ActorProfileProperties.class),

    /**
     * Name of the security account for a person or automated process.
     */
    USER_IDENTITY("fbe95779-1f3c-4ac6-aa9d-24963ff16282",
                  "UserIdentity",
                  OpenMetadataWikiPages.MODEL_0110_ACTORS,
                  "d1313986-d512-49bf-bc1c-a3a529316978",
                  "Name of the security account for a person or automated process.",
                  UserIdentityProperties.class),

    /**
     * Correlates a user identity with an actor profile.
     */
    PROFILE_IDENTITY_RELATIONSHIP("01664609-e777-4079-b543-6baffe910ff1",
                                  "ProfileIdentity",
                                  OpenMetadataWikiPages.MODEL_0110_ACTORS,
                                  "f8ef0a3c-aa8d-4de3-8baf-2577365afa67",
                                  "Correlates a user identity with an actor profile.",
                                  ProfileIdentityProperties.class,
                                  OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0111 Contact Details */

    /**
     * Information on how to send a message to an individual or automated process.
     */
    CONTACT_DETAILS("79296df8-645a-4ef7-a011-912d1cdcf75a",
                    "ContactDetails",
                    OpenMetadataWikiPages.MODEL_0111_CONTACT_DETAILS,
                    "d3966e27-bed1-47df-830a-99b1e4d056d9",
                    "Information on how to send a message to an individual or automated process.",
                    ContactDetailsProperties.class),

    /**
     * The contact details associated with an actor profile.
     */
    CONTACT_THROUGH_RELATIONSHIP("6cb9af43-184e-4dfa-854a-1572bcf0fe75",
                                 "ContactThrough",
                                 OpenMetadataWikiPages.MODEL_0111_CONTACT_DETAILS,
                                 "e192b0fc-f483-4555-a09d-13f71c3829db",
                                 "he contact details associated with an actor profile.",
                                 ContactThroughProperties.class,
                                 OpenMetadataRelationshipPurpose.ATTACHMENT),

    /* Model 0112 People */

    /**
     * An individual.
     */
    PERSON("ac406bf8-e53e-49f1-9088-2af28bbbd285",
           "Person",
           OpenMetadataWikiPages.MODEL_0112_PEOPLE,
           "dc55b455-b2ea-4065-a972-6bbdc52ca688",
           "An individual.",
           PersonProperties.class),

    /**
     * Relationship identifying a person's peer network.
     */
    PEER_RELATIONSHIP("4a316abe-bccd-4d11-ad5a-4bfb4079b80b",
                      "Peer",
                      OpenMetadataWikiPages.MODEL_0112_PEOPLE,
                      "1d21a0e8-a80b-455f-9e5e-475026a6b8f4",
                      "Relationship identifying a person's peer network.",
                      PeerProperties.class,
                      OpenMetadataRelationshipPurpose.PEER),

    /* Model 0115 Teams */

    /**
     * Group of people working together.
     */
    TEAM("36db26d5-aba2-439b-bc15-d62d373c5db6",
         "Team",
         OpenMetadataWikiPages.MODEL_0115_TEAMS,
         "1e008894-4221-4409-838b-e78125da060b",
         "Group of people working together.",
         TeamProperties.class),

    /**
     * Describes a specific organization.
     */
    ORGANIZATION("50a61105-35be-4ee3-8b99-bdd958ed0685",
                 "Organization",
                 OpenMetadataWikiPages.MODEL_0115_TEAMS,
                 "1f885654-26a4-43bd-bb7b-62fbd8acdae9",
                 "Describes a specific organization.",
                 OrganizationProperties.class),

    /**
     * Relationship identifying a team reporting hierarchy.
     */
    TEAM_STRUCTURE_RELATIONSHIP("5ebc4fb2-b62a-4269-8f18-e9237a2229ca",
                                "TeamStructure",
                                OpenMetadataWikiPages.MODEL_0115_TEAMS,
                                "51a4a318-d9d9-4833-a55b-b3f7948a1a37",
                                "Relationship identifying a team reporting hierarchy.",
                                TeamStructureProperties.class,
                                OpenMetadataRelationshipPurpose.MEMBERSHIP),

    /**
     * Person assigned to a team.
     */
    TEAM_MEMBER("46db26d5-abb2-538b-bc15-d62d373c5db6",
                "TeamMember",
                OpenMetadataWikiPages.MODEL_0115_TEAMS,
                "69b06feb-3880-4796-ae15-f85fcce35900",
                "Person assigned to a team."),

    /**
     * Person leading a team.
     */
    TEAM_LEADER("36db26d5-abb2-439b-bc15-d62d373c5db6",
                "TeamLeader",
                OpenMetadataWikiPages.MODEL_0115_TEAMS,
                "021c3a71-c912-49e1-a099-1866746e4825",
                "Person leading a team."),

    /* Model 0117 IT Profiles */

    /**
     * Descriptive details about a processing engine or other IT infrastructure.
     */
    IT_PROFILE("81394f85-6008-465b-926e-b3fae4668937",
               "ITProfile",
               OpenMetadataWikiPages.MODEL_0117_IT_PROFILES,
               "c4fcd82e-24c8-40ef-8d80-e787841a6f92",
               "Descriptive details about a processing engine or other IT infrastructure.",
               ITProfileProperties.class),

    /**
     * Link between an ITProfile and the asset for the piece of infrastructure it describes.
     */
    IT_INFRASTRUCTURE_PROFILE_RELATIONSHIP("4c579e3d-a4ff-41c1-9931-33e6fc992f2b",
                                           "ITInfrastructureProfile",
                                           OpenMetadataWikiPages.MODEL_0117_IT_PROFILES,
                                           "f52f4e19-f148-495b-84df-8ec2f2b02263",
                                           "Link between an ITProfile and the asset for the piece of infrastructure it describes.",
                                           ITInfrastructureProfileProperties.class,
                                           OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0118 Actor Roles */

    /**
     * A collection of related responsibilities.
     */
    ACTOR_ROLE("8f87b861-4d11-43ab-8212-c6fc0a0caccd",
               "ActorRole",
               OpenMetadataWikiPages.MODEL_0118_ACTOR_ROLES,
               "5919c473-3769-4637-a638-45ef17bd0585",
               "A collection of related responsibilities.",
               ActorRoleProperties.class),

    /**
     * A role performed by one or more individuals.
     */
    PERSON_ROLE("ac406bf8-e53e-49f1-9088-2af28bcbd285",
                "PersonRole",
                OpenMetadataWikiPages.MODEL_0118_ACTOR_ROLES,
                "6259c839-f310-4b73-87dc-28e60a119e1a",
                "A role performed by one or more individuals.",
                PersonRoleProperties.class),

    /**
     * Relationship identifying a person's roles.
     */
    PERSON_ROLE_APPOINTMENT_RELATIONSHIP("4a316abe-bcce-4d11-ad5a-4bfb4079b80b",
                                         "PersonRoleAppointment",
                                         OpenMetadataWikiPages.MODEL_0118_ACTOR_ROLES,
                                         "41282fe0-3d45-403f-97bc-c9c80c5081de",
                                         "Relationship identifying a person's roles.",
                                         PersonRoleAppointmentProperties.class,
                                         OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * A role performed by a team.
     */
    TEAM_ROLE("2dfe3f58-ff31-4933-a0d3-cf8c242400f2",
              "TeamRole",
              OpenMetadataWikiPages.MODEL_0118_ACTOR_ROLES,
              "455fdae7-3f36-4adb-a402-af0ddaa59c25",
              "A role performed by a team.",
              TeamRoleProperties.class),

    /**
     * Relationship identifying a team's roles.
     */
    TEAM_ROLE_APPOINTMENT_RELATIONSHIP("2c474468-e5f8-48bf-8140-854d516af3f3",
                                       "TeamRoleAppointment",
                                       OpenMetadataWikiPages.MODEL_0118_ACTOR_ROLES,
                                       "e8b9570f-2eba-4a97-87a0-cb5300a65a62",
                                       "Relationship identifying a team's roles.",
                                       TeamRoleAppointmentProperties.class,
                                       OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * A role performed by some software automation.
     */
    IT_PROFILE_ROLE("3fe208fc-cff4-4fcf-8e74-b12267b154bb",
                    "ITProfileRole",
                    OpenMetadataWikiPages.MODEL_0118_ACTOR_ROLES,
                    "9cd02fe0-4926-401f-859d-0ccddd444510",
                    "A role performed by some software automation.",
                    ITProfileRoleProperties.class),

    /**
     * Relationship identifying a software automation executable's roles.
     */
    IT_PROFILE_ROLE_APPOINTMENT_RELATIONSHIP("ebf49c54-319d-4c5e-80e4-d3084d4ff9f1",
                                             "ITProfileRoleAppointment",
                                             OpenMetadataWikiPages.MODEL_0118_ACTOR_ROLES,
                                             "6166a902-bd0d-42de-821a-f062f69b6e61",
                                             "Relationship identifying a software automation executable's roles.",
                                             ITProfileRoleAppointmentProperties.class,
                                             OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0120 Assignment Scopes */

    /**
     * Links a profile, role, or project to the elements that they are responsible for managing.
     */
    ASSIGNMENT_SCOPE_RELATIONSHIP("e3fdafe3-692a-46c6-a595-c538cc189dd9",
                                  "AssignmentScope",
                                  OpenMetadataWikiPages.MODEL_0120_ASSIGNMENT_SCOPES,
                                  "d2f5cbd5-36f7-4471-83fb-b1aec78d39df",
                                  "Links a profile, role, or project to the elements that they are responsible for managing.",
                                  AssignmentScopeProperties.class,
                                  OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * Link between a scope - such as a digital product, infrastructure element, or organization - and an element restricted the scope.
     */
    SCOPED_BY_RELATIONSHIP("3845b5cc-8c85-462f-b7e6-47472a568793",
                           "ScopedBy",
                           OpenMetadataWikiPages.MODEL_0120_ASSIGNMENT_SCOPES,
                           "ffe8adb8-58bd-469c-9077-f4c4088ca1d1",
                           "Link between a scope - such as a digital product, infrastructure element, or organization - and an element restricted the scope, such as a governance definition.",
                           ScopedByProperties.class,
                           OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0125 Contribution */

    /**
     * Relationship identifying an actor's contribution record.
     */
    CONTRIBUTION_RELATIONSHIP("4a383961-fa82-45b7-9018-d02233c80754",
                              "Contribution",
                              OpenMetadataWikiPages.MODEL_0125_CONTRIBUTION,
                              "47acc23d-a5d3-4ce3-acbd-0bb50433037b",
                              "Relationship identifying an actor's contribution record.",
                              ContributionProperties.class,
                              OpenMetadataRelationshipPurpose.ATTACHMENT),

    /**
     * A record of the contribution of an actor profile.
     */
    CONTRIBUTION_RECORD("6aaa1cea-d55f-4dcc-8c28-63a44132d1d7",
                        "ContributionRecord",
                        OpenMetadataWikiPages.MODEL_0125_CONTRIBUTION,
                        "84ac1aa6-f82c-4723-9c57-2b064d3c8418",
                        "A record of the contribution of an actor profile.",
                        ContributionRecordProperties.class),

    /* Model 0130 Projects */

    /**
     * An organized activity, typically to achieve a well-defined goal.
     */
    PROJECT("0799569f-0c16-4a1f-86d9-e2e89568f7fd",
            "Project",
            OpenMetadataWikiPages.MODEL_0130_PROJECTS,
            "1d8eed39-17e2-400c-adac-4d0c8f3063ad",
            "An organized activity, typically to achieve a well-defined goal.",
            ProjectProperties.class),

    /**
     * A person with overall responsibility for one or more project.
     */
    PROJECT_MANAGER("0798569f-0c16-4a1f-86d9-e2e89568f7fd",
                    "ProjectManager",
                    OpenMetadataWikiPages.MODEL_0130_PROJECTS,
                    "fbc22a33-8a07-45a3-afdf-839717be9f05",
                    "A person with overall responsibility for one or more projects."),

    /**
     * A nesting relationship between projects.
     */
    PROJECT_HIERARCHY_RELATIONSHIP("8f1134f6-b9fe-4971-bc57-6e1b8b302b55",
                                   "ProjectHierarchy",
                                   OpenMetadataWikiPages.MODEL_0130_PROJECTS,
                                   "d061fb2c-0315-4dcc-9f49-5dcf22f562f3",
                                   "A nesting relationship between projects.",
                                   ProjectHierarchyProperties.class,
                                   OpenMetadataRelationshipPurpose.MEMBERSHIP),

    /**
     * A dependency relationship between projects.
     */
    PROJECT_DEPENDENCY_RELATIONSHIP("5b6a56f1-68e2-4e10-85f0-fda47a4263fd",
                                    "ProjectDependency",
                                    OpenMetadataWikiPages.MODEL_0130_PROJECTS,
                                    "ee7973dc-022b-4d49-bb5d-5231ad64630b",
                                    "A dependency relationship between projects.",
                                    ProjectDependencyProperties.class,
                                    OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Identifies an element that the project is to work on.
     */
    PROJECT_TARGET_RELATIONSHIP("06e9625c-d015-4f56-9bee-09a5355463a2",
                                "ProjectTarget",
                                OpenMetadataWikiPages.MODEL_0130_PROJECTS,
                                "fc8b0a9f-3a09-4568-9388-23f7c829e5ce",
                                "Identifies an element that the project is to work on.",
                                ProjectTargetProperties.class,
                                OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * A superclass for the project classifications that identify the role that the project is playing.
     */
    PROJECT_KIND_CLASSIFICATION("42621da6-3001-479d-be1d-90f47b1fcb7f",
                                "ProjectKind",
                                OpenMetadataWikiPages.MODEL_0130_PROJECTS,
                                "bac56f15-e51f-4b53-9b95-a49fd1b2aa0f",
                                "A superclass for the project classifications that identify the role that the project is playing.",
                                ProjectKindProperties.class,
                                OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * A long-term strategic initiative that is implemented through multiple related projects.
     */
    CAMPAIGN_CLASSIFICATION("41437629-8609-49ef-8930-8c435c912572",
                            "Campaign",
                            OpenMetadataWikiPages.MODEL_0130_PROJECTS,
                            "5414bc9b-ff73-4eeb-a8a7-3cbb5beae166",
                            "A long-term strategic initiative that is implemented through multiple related projects.",
                            CampaignProperties.class,
                            OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * A self-contained, short activity, typically for one or two people.
     */
    TASK_CLASSIFICATION("2312b668-3670-4845-a140-ef88d5a6db0c",
                        "Task",
                        OpenMetadataWikiPages.MODEL_0130_PROJECTS,
                        "0b00b39b-4079-475e-b598-f31003078831",
                        "A self-contained, short activity, typically for one or two people.",
                        TaskProperties.class,
                        OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * Capturing the description of a project's governance and the expectation of how the results will be used.
     */
    PROJECT_CLASSIFICATION_CLASSIFICATION("0a40aa24-aebc-42a9-8b49-2299a9e1f628",
                                          "ProjectClassification",
                                          OpenMetadataWikiPages.MODEL_0130_PROJECTS,
                                          "f2feb0b5-90da-45b4-8638-4af786b448e1",
                                          "Capturing the description of a project's governance and the expectation of how the results will be used.",
                                          ProjectClassificationProperties.class,
                                          OpenMetadataClassificationPurpose.GOVERNANCE),

    /**
     * This is an informal project that has been created by an individual to help them organize their work.
     */
    PERSONAL_PROJECT_CLASSIFICATION("3d7b8500-cebd-4f18-b85c-a459bec3e3ef",
                                    "PersonalProject",
                                    OpenMetadataWikiPages.MODEL_0130_PROJECTS,
                                    "da65ba96-b9d8-45e7-b16f-24342b6695c0",
                                    "This is an informal project that has been created by an individual to help them organize their work.",
                                    PersonalProjectProperties.class,
                                    OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * A focused analysis of a topic, person, object, or situation.
     */
    STUDY_PROJECT_CLASSIFICATION("e68ae56a-7567-4c6a-9bff-04076bcc0b3b",
                                 "StudyProject",
                                 OpenMetadataWikiPages.MODEL_0130_PROJECTS,
                                 "04b9427e-b6cc-45d4-b880-6eaa9a47f063",
                                 "A focused analysis of a topic, person, object, or situation.",
                                 StudyProjectProperties.class,
                                 OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * A project conducting an experiment that is testing a hypothesis (documented in the hypothesis attribute). This hypothesis is typically based on a research question.
     */
    EXPERIMENT_CLASSIFICATION("2528c28c-55ab-40f2-b76d-d5bd6185a64f",
                              "Experiment",
                              OpenMetadataWikiPages.MODEL_0130_PROJECTS,
                              "0b409e21-9c99-4a44-b4df-f34ecd011014",
                              "A project conducting an experiment that is testing a hypothesis (documented in the hypothesis attribute). This hypothesis is typically based on a research question.",
                              ExperimentProperties.class,
                              OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * An investigation that is being conducted to answer a question or to seek out information.
     */
    INVESTIGATION_CLASSIFICATION("23e81a69-147f-43b8-adbb-e63f3e9d4aef",
                                 "Investigation",
                                 OpenMetadataWikiPages.MODEL_0130_PROJECTS,
                                 "4dbc7776-fcd4-472b-a0b6-a5e43ad91da3",
                                 "An investigation that is being conducted to answer a question or to seek out information.",
                                 InvestigationProperties.class,
                                 OpenMetadataClassificationPurpose.CATEGORY),

    /* Model 0135 Actions For People */

    /**
     * Two or more people come together to discuss a topic, agree and action or exchange information.
     */
    MEETING("6bf90c79-32f4-47ad-959c-8fff723fe744",
            "Meeting",
            OpenMetadataWikiPages.MODEL_0135_ACTIONS_FOR_PEOPLE,
            "dd75c9f3-8e17-4307-9729-c391bd7981bd",
            "Two or more people come together to discuss a topic, agree and action or exchange information.",
            MeetingProperties.class),

    /**
     * A request for an individual to perform an action.
     */
    TO_DO("93dbc58d-c826-4bc2-b36f-195148d46f86",
          "ToDo",
          OpenMetadataWikiPages.MODEL_0135_ACTIONS_FOR_PEOPLE,
          "12780d85-66e8-45b3-9d0e-ef4bebbf1ed9",
          "A request for an individual to perform an action.",
          ToDoProperties.class),

    /**
     * A review of the suitability, quality or correctness of the elements linked as action targets.
     */
    REVIEW("ef804efa-06e4-49f5-9872-90be280ae223",
           "Review",
           OpenMetadataWikiPages.MODEL_0135_ACTIONS_FOR_PEOPLE,
           "4e6d19b3-0d9a-404d-9fa1-915bdbf0b04d",
           "A review of the suitability, quality or correctness of the elements linked as action targets.",
           ReviewProperties.class),

    /**
     * Information for an actor.
     */
    NOTIFICATION("96d104b6-4dbe-45c2-b21a-3f3a4545dabe",
                 "Notification",
                 OpenMetadataWikiPages.MODEL_0135_ACTIONS_FOR_PEOPLE,
                 "78af3743-fd24-4e94-b2d8-d3e70f1d32b7",
                 "Information for an actor.",
                 NotificationProperties.class),

    /**
     * Details of an activity performed by an actor.
     */
    ACTIVITY_ENTRY("37a7ab1b-b27d-4266-9cc2-63943611edd6",
                   "ActivityEntry",
                   OpenMetadataWikiPages.MODEL_0135_ACTIONS_FOR_PEOPLE,
                   "e459f3ba-2a7d-4bf3-9073-7c7088d417ad",
                   "Details of an activity performed by an actor.",
                   ActivityEntryProperties.class),

    /**
     * Entry in a blog published by an actor.
     */
    BLOG_ENTRY("1b138a3b-5c47-4986-ad2e-55864424ae41",
               "BlogEntry",
               OpenMetadataWikiPages.MODEL_0135_ACTIONS_FOR_PEOPLE,
               "2ced5011-0c8c-40ca-ad6d-1779367b1b91",
               "Entry in a blog published by an actor.",
               BlogEntryProperties.class),

    /**
     * Private journal entry by an actor.
     */
    JOURNAL_ENTRY("7a1ff0f4-500c-4801-b8eb-e8432ff755d2",
                  "JournalEntry",
                  OpenMetadataWikiPages.MODEL_0135_ACTIONS_FOR_PEOPLE,
                  "4c691c54-46d5-4b21-adc5-8b4afab0696f",
                  "Private journal entry by an actor.",
                  JournalEntryProperties.class),

    /* Model 0140 Communities */

    /**
     * A group of people with a common interest or skill.
     */
    COMMUNITY("fbd42379-f6c3-4f08-b6f7-378565cda993",
              "Community",
              OpenMetadataWikiPages.MODEL_0140_COMMUNITIES,
              "e7300c49-b5ad-4808-aaa8-64ee81f40df6",
              "A group of people with a common interest or skill.",
              CommunityProperties.class),

    /**
     * A person who has joined a community.
     */
    COMMUNITY_MEMBER("fbd42379-f6c3-4f09-b6f7-378565cda993",
                     "CommunityMember",
                     OpenMetadataWikiPages.MODEL_0140_COMMUNITIES,
                     "38833f01-dbad-4cf7-b825-54a9a97d6d78",
                     "A person who has joined a community."),

    /* Model 0145 Perspectives */

    /**
     * A context for an actor and how they are likely to process information based on their skills, current context, and background.
     */
    PERSPECTIVE("79cb9e7a-80f3-4bf6-9973-84517f951bd4",
                "Perspective",
                OpenMetadataWikiPages.MODEL_0145_PERSPECTIVES,
                "d049b8f2-bd37-4cec-b0e8-b03694303ae4",
                "A context for an actor and how they are likely to process information based on their skills, current context, and background.",
                PerspectiveProperties.class),

    /**
     * A skill description.
     */
    SKILL("798725f4-d9be-4651-9d96-c32ce2478283",
          "Skill",
          OpenMetadataWikiPages.MODEL_0145_PERSPECTIVES,
          "1dd46f75-e248-488c-90c0-0546ea04739d",
          "A skill description.",
          SkillProperties.class),

    /**
     * A collection of skills.
     */
    SKILL_SET("13d2ceb1-706f-4d7b-a0a3-987cc452a163",
              "SkillSet",
              OpenMetadataWikiPages.MODEL_0145_PERSPECTIVES,
              "6f2e14ff-81cc-49de-ad7e-8efed057a065",
              "A collection of skills.",
              SkillSetProperties.class),

    /**
     * A link between an actor and its skill set.
     */
    ASSOCIATED_SKILL_SET_RELATIONSHIP("7b9b4c2d-9174-415c-a08d-d3347cd2907c",
                                      "AssociatedSkillSet",
                                      OpenMetadataWikiPages.MODEL_0145_PERSPECTIVES,
                                      "7a1d7fe4-db29-42fb-9149-c6ce6a76792b",
                                      "A link between an actor and its skill set.",
                                      AssociatedSkillSetProperties.class,
                                      OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0150 Feedback */

    /**
     * Quantitative feedback related to an item.
     */
    RATING("7299d721-d17f-4562-8286-bcd451814478",
           "Rating",
           OpenMetadataWikiPages.MODEL_0150_FEEDBACK,
           "bd05b809-b094-431d-905d-dad65bbe6484",
           "Quantitative feedback related to an item.",
           RatingProperties.class),

    /**
     * Links a rating to an item.
     */
    ATTACHED_RATING_RELATIONSHIP("0aaad9e9-9cc5-4ad8-bc2e-c1099bab6344",
                                 "AttachedRating",
                                 OpenMetadataWikiPages.MODEL_0150_FEEDBACK,
                                 "87ea2c02-dae5-4d7d-8bc8-c4f2589026b0",
                                 "Links a rating to an item.",
                                 AttachedRatingProperties.class,
                                 OpenMetadataRelationshipPurpose.ATTACHMENT),

    /**
     * Descriptive feedback or discussion related to the attached element.
     */
    COMMENT("1a226073-9c84-40e4-a422-fbddb9b84278",
            "Comment",
            OpenMetadataWikiPages.MODEL_0150_FEEDBACK,
            "af656cd2-a73c-421f-9429-4b6749cb6f09",
            "Descriptive feedback or discussion related to the attached element.",
            CommentProperties.class),

    /**
     * Links a comment to an item, or another comment.
     */
    ATTACHED_COMMENT_RELATIONSHIP("0d90501b-bf29-4621-a207-0c8c953bdac9",
                                  "AttachedComment",
                                  OpenMetadataWikiPages.MODEL_0150_FEEDBACK,
                                  "7025c1a3-2026-422e-92f3-cf7d65832713",
                                  "Links a comment to an item, or another comment.",
                                  AttachedCommentProperties.class,
                                  OpenMetadataRelationshipPurpose.ATTACHMENT),

    /**
     * Identifies a comment as answering a question asked in another comment.
     */
    ACCEPTED_ANSWER_RELATIONSHIP("ecf1a3ca-adc5-4747-82cf-10ec590c5c69",
                                 "AcceptedAnswer",
                                 OpenMetadataWikiPages.MODEL_0150_FEEDBACK,
                                 "2f207a82-e7e2-4fd6-9a91-c6055f287f66",
                                 "Identifies a comment as answering a question asked in another comment.",
                                 AcceptedAnswerProperties.class,
                                 OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Boolean type of rating expressing a favorable impression.
     */
    LIKE("deaa5ca0-47a0-483d-b943-d91c76744e01",
         "Like",
         OpenMetadataWikiPages.MODEL_0150_FEEDBACK,
         "b2bbaacb-c547-41b9-9bb2-e11d55bf74f7",
         "Boolean type of rating expressing a favorable impression.",
         LikeProperties.class),

    /**
     * Links a like to an item.
     */
    ATTACHED_LIKE_RELATIONSHIP("e2509715-a606-415d-a995-61d00503dad4",
                               "AttachedLike",
                               OpenMetadataWikiPages.MODEL_0150_FEEDBACK,
                               "727783d2-de50-44f9-b5bc-d21a23b1a203",
                               "Links a like to an item.",
                               AttachedLikeProperties.class,
                               OpenMetadataRelationshipPurpose.ATTACHMENT),

    /**
     * A descriptive tag for an item.
     */
    INFORMAL_TAG("ba846a7b-2955-40bf-952b-2793ceca090a",
                 "InformalTag",
                 OpenMetadataWikiPages.MODEL_0150_FEEDBACK,
                 "74bf2e98-b334-4cc8-b89f-a03239a7b574",
                 "A descriptive tag for an item.",
                 InformalTagProperties.class),

    /**
     * Links an informal tag to an item.
     */
    ATTACHED_TAG_RELATIONSHIP("4b1641c4-3d1a-4213-86b2-d6968b6c65ab",
                              "AttachedTag",
                              OpenMetadataWikiPages.MODEL_0150_FEEDBACK,
                              "f5f7ed7d-bebe-454f-94aa-1029ff37ac6a",
                              "Links an informal tag to an item.",
                              AttachedTagProperties.class,
                              OpenMetadataRelationshipPurpose.ATTACHMENT),

    /* Model 0155 Crowd Sourcing */

    /**
     * Person contributing new content.
     */
    CROWD_SOURCING_CONTRIBUTOR("3a84c94c-ac6f-4be1-a72a-07dcec7b1fe3",
                               "CrowdSourcingContributor",
                               OpenMetadataWikiPages.MODEL_0155_CROWD_SOURCING,
                               "ee2046c9-aadd-4519-a76d-43e6cfce03a8",
                               "Person contributing new content."),

    /**
     * Defines one of the actors contributing content to a new description or asset.
     */
    CROWD_SOURCING_CONTRIBUTION_RELATIONSHIP("4db83564-b200-4956-94a4-c95a5c30e65a",
                                             "CrowdSourcingContribution",
                                             OpenMetadataWikiPages.MODEL_0155_CROWD_SOURCING,
                                             "715c667a-7a9b-45f0-b44e-06c1c0401929",
                                             "Defines one of the actors contributing content to a new description or asset.",
                                             CrowdSourcingContributionProperties.class,
                                             OpenMetadataRelationshipPurpose.ACTIVITY),

    /* Model 0160 Notes */

    /**
     * An ordered list of related notes.
     */
    NOTE_LOG("646727c7-9ad4-46fa-b660-265489ad96c6",
             "NoteLog",
             OpenMetadataWikiPages.MODEL_0160_NOTES,
             "cd8b86b2-115d-4a74-a6f3-8f3001a03c58",
             "An ordered list of related notes.",
             NoteLogProperties.class),

    /**
     * A description or opinion relating to an element.
     */
    NOTE("391f73ff-c184-41b6-8620-310b4284039f",
             "Note",
             OpenMetadataWikiPages.MODEL_0160_NOTES,
             "7e3b261e-23d4-455a-b213-546a3cc2961b",
             "A description or opinion relating to an element.",
             NoteProperties.class),

    /**
     * Links a note log to an item.
     */
    ATTACHED_NOTE_LOG_RELATIONSHIP("4f798c0c-6769-4a2d-b489-d2714d89e0a4",
                                   "AttachedNoteLog",
                                   OpenMetadataWikiPages.MODEL_0160_NOTES,
                                   "6ea034cf-f669-480b-ab7e-5be658420a4e",
                                   "Links a note log to an item.",
                                   AttachedNoteLogProperties.class,
                                   OpenMetadataRelationshipPurpose.ATTACHMENT),

    /**
     * Link between a note log and one of its note log entries.
     */
    ATTACHED_NOTE_LOG_ENTRY_RELATIONSHIP("38edecc6-f385-4574-8144-524a44e3e712",
                                         "AttachedNoteLogEntry",
                                         OpenMetadataWikiPages.MODEL_0160_NOTES,
                                         "b91a2d26-566b-4795-baea-78097556c227",
                                         "Link between a note log and one of its note log entries.",
                                         AttachedNoteLogEntryProperties.class,
                                         OpenMetadataRelationshipPurpose.ATTACHMENT),

    /**
     * A person adding notes to a note log.
     */
    NOTE_LOG_AUTHOR("3a84d94c-ac6f-4be1-a72a-07dbec7b1fe3",
                    "NoteLogAuthor",
                    OpenMetadataWikiPages.MODEL_0160_NOTES,
                    "58213b72-68b7-4259-938c-f0f5c59396b0",
                    "A person adding notes to a note log."),

    /* Model 0201 Connectors and Connections */

    CONNECTION("114e9f8f-5ff3-4c32-bd37-a7eb42712253",
               "Connection",
               OpenMetadataWikiPages.MODEL_0201_CONNECTIONS,
               "6c57f5f6-e692-4688-8a16-e81e5eb985f6",
               "A set of properties to identify and configure a connector instance.",
               ConnectionProperties.class),

    /**
     * A set of properties describing a type of connector.
     */
    CONNECTOR_TYPE("954421eb-33a6-462d-a8ca-b5709a1bd0d4",
                   "ConnectorType",
                   OpenMetadataWikiPages.MODEL_0201_CONNECTIONS,
                   "83d59e58-8f1d-4554-8a93-3c3b9c9808d1",
                   "A set of properties describing a type of connector.",
                   ConnectorTypeProperties.class),

    /**
     * A link between a connection and the endpoint of the associated digital resource.
     */
    CONNECT_TO_ENDPOINT_RELATIONSHIP("e2b62ebb-7f7d-4d48-be70-b0859416bc95",
                                     "ConnectToEndpoint",
                                     OpenMetadataWikiPages.MODEL_0201_CONNECTIONS,
                                     "8ee90e09-b0c6-4c5f-be82-03b03d8f4809",
                                     "A link between a connection and the endpoint of the associated digital resource.",
                                     ConnectToEndpointProperties.class,
                                     OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * A link between a connection and the connector type that should be used.
     */
    CONNECTION_CONNECTOR_TYPE_RELATIONSHIP("e542cfc1-0b4b-42b9-9921-f0a5a88aaf96",
                                           "ConnectionConnectorType",
                                           OpenMetadataWikiPages.MODEL_0201_CONNECTIONS,
                                           "3ee0cc02-f058-4d88-a510-d463f448b4ac",
                                           "A link between a connection and the connector type that should be used.",
                                           ConnectionConnectorTypeProperties.class,
                                           OpenMetadataRelationshipPurpose.DEFINITION),

    /* Model 0205 Connection Linkage */

    /**
     * A connector for a virtual resource that needs to retrieve data from multiple places.
     */
    VIRTUAL_CONNECTION("82f9c664-e59d-484c-a8f3-17088c23a2f3",
                       "VirtualConnection",
                       OpenMetadataWikiPages.MODEL_0205_CONNECTION_LINKAGE,
                       "04928167-1a20-4137-bbd8-b42151a38d8c",
                       "A connector for a virtual resource that needs to retrieve data from multiple places.",
                       VirtualConnectionProperties.class),

    /**
     * A link between a virtual connection and one of the connections it depends on.
     */
    EMBEDDED_CONNECTION_RELATIONSHIP("eb6dfdd2-8c6f-4f0d-a17d-f6ce4799f64f",
                                     "EmbeddedConnection",
                                     OpenMetadataWikiPages.MODEL_0205_CONNECTION_LINKAGE,
                                     "c05c1143-3ac4-4044-a0aa-eed71e949097",
                                     "A link between a virtual connection and one of the connections it depends on.",
                                     EmbeddedConnectionProperties.class,
                                     OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Link between a metadata element and the connection to its digital resource.
     */
    RESOURCE_CONNECTION_RELATIONSHIP("b5ec1608-7415-4b06-b9fb-7a10591a3cd1",
                                     "ResourceConnection",
                                     OpenMetadataWikiPages.MODEL_0205_CONNECTION_LINKAGE,
                                     "afb2db7e-a626-4339-998d-5af1b61b9d43",
                                     "Link between a metadata element and the connection that describes how to create a connector to access its digital resource.",
                                     ResourceConnectionProperties.class,
                                     OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Link between an asset and the connection to its digital resource.
     */
    ASSET_CONNECTION_RELATIONSHIP("c96593a5-9f42-41c8-82a0-16acafc77c44",
                                  "AssetConnection",
                                  OpenMetadataWikiPages.MODEL_0205_CONNECTION_LINKAGE,
                                  "e09cf717-af6f-4daf-8469-bf21af4ecf29",
                                  "Link between an asset and the connection to its digital resource.",
                                  AssetConnectionProperties.class,
                                  OpenMetadataRelationshipPurpose.STRUCTURAL),

    /* Model 0208 Data Values */

    /**
     * Describes a particular data value, which may be a primitive value or a complex value such as an array, map, nested structure, multidimensional cube, or graph.
     */
    DATA_VALUE("84c7485f-956c-4848-b7b7-bfa8381a041b",
               "DataValue",
               OpenMetadataWikiPages.MODEL_0208_DATA_VALUES,
               "32f13c0f-2a73-4810-8082-d227745016c1",
               "Describes a particular data value, which may be a primitive value or a complex value such as an array, map, nested structure, multidimensional cube, or graph.",
               DataValueProperties.class),

    /**
     * A data value where the data is stored in the open metadata element.
     */
    LITERAL_DATA_VALUE("63f8548c-fe4e-4181-b605-3e653e8e922b",
                       "LiteralDataValue",
                       OpenMetadataWikiPages.MODEL_0208_DATA_VALUES,
                       "61bf832b-00ae-49f3-8185-7381a6f17df2",
                       "A data value where the data is stored in the open metadata element.",
                       LiteralDataValueProperties.class),

    /**
     * Links a data value to the asset for the digital resource where the data is stored.
     */
    DATA_VALUE_SOURCE_RELATIONSHIP("7cefb9cc-6d33-4bb1-94a1-b32519155fca",
                                   "DataValueSource",
                                   OpenMetadataWikiPages.MODEL_0208_DATA_VALUES,
                                   "892dc307-9bef-4dcc-ad1b-95f1d1f4315a",
                                   "Links a data value to the asset for the digital resource where the data is stored.",
                                   DataValueSourceProperties.class,
                                   OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /**
     * Links an element to a data value used to configure its processing.
     */
    PROCESSING_VARIABLE_RELATIONSHIP("77a0c605-061e-4dca-8884-4d01c199f1c4",
                                     "ProcessingVariable",
                                     OpenMetadataWikiPages.MODEL_0208_DATA_VALUES,
                                     "5c092c8f-9cff-4d55-a114-9922726fb7fc",
                                     "Links an element to a data value used to configure its processing.",
                                     ProcessingVariableProperties.class,
                                     OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Links a data value to another data value that is embedded in it.
     */
    EMBEDDED_DATA_VALUE_RELATIONSHIP("576b5d64-21a9-4c77-8fab-2597bdf99bf7",
                                     "EmbeddedDataValue",
                                     OpenMetadataWikiPages.MODEL_0208_DATA_VALUES,
                                     "d7e59996-8814-4f44-96aa-57fd9e18269b",
                                     "Links a data value to another data value that is embedded in it.",
                                     EmbeddedDataValueProperties.class,
                                     OpenMetadataRelationshipPurpose.STRUCTURAL),

    /* Model 0210 Data Stores */

    /**
     * Collection of related data, not necessarily stored together.
     */
    DATA_SET("1449911c-4f44-4c22-abc0-7540154feefb",
             "DataSet",
             OpenMetadataWikiPages.MODEL_0210_DATA_STORES,
             "353a074a-079b-47ad-914f-c27a6174a8ed",
             "Collection of related data, not necessarily stored together.",
             DataSetProperties.class),

    /**
     * A physical store of data
     */
    DATA_STORE("30756d0b-362b-4bfa-a0de-fce6a8f47b47",
               "DataStore",
               OpenMetadataWikiPages.MODEL_0210_DATA_STORES,
               "186e8199-1987-4578-9799-c13a8eaa08b6",
               "A physical store of data.",
               DataStoreProperties.class),

    /**
     * Links a data store to a persistent storage volume.
     */
    STORED_ON_RELATIONSHIP("d0abacc0-98dd-4706-83c7-6ba9aad5d9df",
                           "StoredOn",
                           OpenMetadataWikiPages.MODEL_0210_DATA_STORES,
                           "78f5613c-0a98-440c-a589-d4550e7fe72e",
                           "Links a data store to a persistent storage volume.",
                           StoredOnProperties.class,
                           OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /**
     * Identifies the scope of the data stored in the digital resource(s).
     */
    DATA_SCOPE_CLASSIFICATION("22f996d0-c4b7-433a-af0b-6a3e9478e488",
                              "DataScope",
                              OpenMetadataWikiPages.MODEL_0210_DATA_STORES,
                              "b734ba5c-ce2c-4b02-b54d-9232db2f1c51",
                              "Identifies the scope of the data stored in the digital resource(s).",
                              DataScopeProperties.class,
                              OpenMetadataClassificationPurpose.GOVERNANCE),

    /**
     * Description for how data is organized and represented in a data asset.
     */
    DATA_ASSET_ENCODING_CLASSIFICATION("3f6a1513-d3ea-4666-b5fd-c76477b0245e",
                                       "DataAssetEncoding",
                                       OpenMetadataWikiPages.MODEL_0210_DATA_STORES,
                                       "6899c5aa-e815-4404-948c-52fc0188cf1e",
                                       "Description for how data is organized and represented in a data asset.",
                                       DataAssetEncodingProperties.class,
                                       OpenMetadataClassificationPurpose.DESCRIPTIVE),

    /**
     * A data source that provides a constant stream of data, such as a sensor monitoring the environment.
     */
    DATA_FEED("e87836ad-f8bd-4c52-aecd-0f1872c692e5",
              "DataFeed",
              OpenMetadataWikiPages.MODEL_0210_DATA_STORES,
              "26776fcd-0f7c-49c6-874e-729898ec2193",
              "A data source that provides a constant stream of data, such as a sensor monitoring the environment.",
              DataFeedProperties.class),

    /**
     * The assets that provide data for a data set.
     */
    DATA_SET_CONTENT_RELATIONSHIP("202e583b-40cf-4b04-93f0-84e3ddbb83ce",
                                  "DataSetContent",
                                  OpenMetadataWikiPages.MODEL_0210_DATA_STORES,
                                  "373a03e2-3a3c-407e-8f98-24fc7ff0dfde",
                                  "The assets that provide data for a data set.",
                                  DataSetContentProperties.class,
                                  OpenMetadataRelationshipPurpose.DESIGN_LINEAGE),

    /* Model 0211 Tabular Data Sets */

    /**
     * Collection of related data, not necessarily stored together.
     */
    TABULAR_DATA_SET("3b6a6cda-8721-47ba-afc6-1a2786e04f77",
                     "TabularDataSet",
                     OpenMetadataWikiPages.MODEL_0211_TABULAR_DATA_SETS,
                     "d0417daa-2839-4acd-aaaf-28e6ca49e992",
                     "A collection of data organized as tabular data.",
                     TabularDataSetProperties.class),

    /**
     * Collection of related tabular data sets, not necessarily stored together.
     */
    TABULAR_DATA_SET_COLLECTION("8f5614c5-1777-4760-a500-07e60ba29746",
                                "TabularDataSetCollection",
                                OpenMetadataWikiPages.MODEL_0211_TABULAR_DATA_SETS,
                                "67eadc07-e623-43bc-802e-fd465a3e12ac",
                                "Collection of related tabular data sets, not necessarily stored together.",
                                TabularDataSetCollectionProperties.class),

    /* Model 0212 Deployed APIs */

    /**
     * A callable interface running at an endpoint.
     */
    DEPLOYED_API("7dbb3e63-138f-49f1-97b4-66313871fc14",
                 "DeployedAPI",
                 OpenMetadataWikiPages.MODEL_0212_DEPLOYED_APIS,
                 "ce967655-024b-446d-a5b8-3fdf2a1b6f56",
                 "A callable interface running at an endpoint.",
                 DeployedAPIProperties.class),

    /**
     * The endpoint for a deployed API.
     */
    API_ENDPOINT_RELATIONSHIP("de5b9501-3ad4-4803-a8b2-e311c72a4336",
                              "APIEndpoint",
                              OpenMetadataWikiPages.MODEL_0212_DEPLOYED_APIS,
                              "481182e8-90cf-47b2-ae1e-6247bf89698b",
                              "The endpoint for a deployed API.",
                              APIEndpointProperties.class,
                              OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /**
     * Identifies an API that supports a request response interaction style.
     */
    REQUEST_RESPONSE_INTERFACE_CLASSIFICATION("14a29330-e830-4343-a41e-d57e2cec82f8",
                                              "RequestResponseInterface",
                                              OpenMetadataWikiPages.MODEL_0212_DEPLOYED_APIS,
                                              "343d4892-1f13-4a68-a9fc-32719cecb4a3",
                                              "Identifies an API that supports a request response interaction style.",
                                              RequestResponseInterfaceProperties.class,
                                              OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * Identifies an API that listens for incoming events and processes them.
     */
    LISTENER_INTERFACE_CLASSIFICATION("4099d2ed-2a5e-4c44-8443-9de4e378a4ba",
                                      "ListenerInterface",
                                      OpenMetadataWikiPages.MODEL_0212_DEPLOYED_APIS,
                                      "39e5a428-663e-4fff-a4dd-e6d5e627c143",
                                      "Identifies an API that listens for incoming events and processes them.",
                                      ListenerInterfaceProperties.class,
                                      OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * Identifies an API that sends out events to other listening components.
     */
    PUBLISHER_INTERFACE_CLASSIFICATION("4fdedcd5-b186-4bee-887a-02fa29a10750",
                                       "PublisherInterface",
                                       OpenMetadataWikiPages.MODEL_0212_DEPLOYED_APIS,
                                       "7c7d9e1c-72cd-4d64-89bf-be898edad980",
                                       "Identifies an API that sends out events to other listening components.",
                                       PublisherInterfaceProperties.class,
                                       OpenMetadataClassificationPurpose.CATEGORY),

    /* Model 0215 Software Components */

    /**
     * Statistics about the runs of a process, maintained as its runs are observed.
     */
    RUN_METRICS_CLASSIFICATION("93cb37c2-df62-44d9-a142-7c41bee70798",
                               "RunMetrics",
                               OpenMetadataWikiPages.MODEL_0215_SOFTWARE_COMPONENTS,
                               "3b73ed6a-944f-4603-85ca-7319100ba2ff",
                               "Statistics about the runs of a process, maintained as its runs are observed: how many times it has run, when, for how long and how much data it handled.",
                               RunMetricsProperties.class,
                               OpenMetadataClassificationPurpose.ANALYTICAL),

    /**
     * A packaged and deployed software component supporting a well-defined function.
     */
    DEPLOYED_SOFTWARE_COMPONENT("486af62c-dcfd-4859-ab24-eab2e380ecfd",
                                "DeployedSoftwareComponent",
                                OpenMetadataWikiPages.MODEL_0215_SOFTWARE_COMPONENTS,
                                "37c211f4-80e3-40a7-b12b-8fdb7ad7af86",
                                "A packaged and deployed software component supporting a well-defined function.",
                                DeployedSoftwareComponentProperties.class),

    /**
     * A connector that is configured and deployed to run in a specific software server capability.
     */
    DEPLOYED_CONNECTOR("c9a183ab-67f4-46a4-8836-16fa041769b7",
                       "DeployedConnector",
                       OpenMetadataWikiPages.MODEL_0215_SOFTWARE_COMPONENTS,
                       "98bb02cd-a05c-4b06-b723-e295213ec9b0",
                       "A connector that is configured and deployed to run in a specific software server capability.",
                       DeployedConnectorProperties.class),

    /**
     * A child process.
     */
    EMBEDDED_PROCESS("8145967e-bb83-44b2-bc8c-68112c6a5a06",
                     "EmbeddedProcess",
                     OpenMetadataWikiPages.MODEL_0215_SOFTWARE_COMPONENTS,
                     "0a1e7e7b-ce2e-4371-b9fa-8a37d9c0ce3e",
                     "A child process.",
                     EmbeddedProcessProperties.class),

    /**
     * A child process that runs for a short period of time.
     */
    TRANSIENT_EMBEDDED_PROCESS("9bd9d37a-b2ae-48ec-9776-080f667e91c5",
                               "TransientEmbeddedProcess",
                               OpenMetadataWikiPages.MODEL_0215_SOFTWARE_COMPONENTS,
                               "ab03dfea-cfa7-4ab2-96db-ac6cb894f242",
                               "A child process that runs for a short period of time compared to its parent process.",
                               TransientEmbeddedProcessProperties.class),

    /**
     * A child process that runs for a short period of time.
     */
    FUNCTION_CALL("71bc6a93-bce2-4854-a070-b23dbbf3ba49",
                  "FunctionCall",
                  OpenMetadataWikiPages.MODEL_0215_SOFTWARE_COMPONENTS,
                  "e7ca17b5-745b-45ec-aa83-df9d663afe10",
                  "A child process that runs for a short period of time and calls a specific function.",
                  FunctionCallProperties.class),

    /**
     * A hierarchical relationship between processes.
     */
    PROCESS_HIERARCHY_RELATIONSHIP("70dbbda3-903f-49f7-9782-32b503c43e0e",
                                   "ProcessHierarchy",
                                   OpenMetadataWikiPages.MODEL_0215_SOFTWARE_COMPONENTS,
                                   "bc7ee6c0-8130-42c4-a27f-476ebea2c108",
                                   "A hierarchical relationship between processes.",
                                   ProcessHierarchyProperties.class,
                                   OpenMetadataRelationshipPurpose.STRUCTURAL),

    /* Model 0217 Ports */

    /**
     * An interface where data flows in and/or out of a process.
     */
    PORT("e3d9FD9F-d5eD-2aed-CC98-0bc21aB6f71C",
         "Port",
         OpenMetadataWikiPages.MODEL_0217_PORTS,
         "e4abcf2e-62c5-4370-b7e3-c6478900312b",
         "An interface where data flows in and/or out of a process.",
         PortProperties.class),

    /**
     * A port for a composed process whose implementation comes from the port linked via a port delegation relationship.
     */
    PORT_ALIAS("DFa5aEb1-bAb4-c25B-bDBD-B95Ce6fAB7F5",
               "PortAlias",
               OpenMetadataWikiPages.MODEL_0217_PORTS,
               "bbb9d111-01f9-4a28-974d-80ac22985fdf",
               "A port for a composed process whose implementation comes from the port linked via a port delegation relationship.",
               PortAliasProperties.class),

    /**
     * A port with a concrete implementation.
     */
    PORT_IMPLEMENTATION("ADbbdF06-a6A3-4D5F-7fA3-DB4Cb0eDeC0E",
                        "PortImplementation",
                        OpenMetadataWikiPages.MODEL_0217_PORTS,
                        "1415862a-bcde-42f7-b9ad-44be29ae8c60",
                        "A port with a concrete implementation.",
                        PortImplementationProperties.class),

    /**
     * A link between a process and one of its ports.
     */
    PROCESS_PORT_RELATIONSHIP("fB4E00CF-37e4-88CE-4a94-233BAdB84DA2",
                              "ProcessPort",
                              OpenMetadataWikiPages.MODEL_0217_PORTS,
                              "9584078c-8a28-4852-bd9b-699d20385b6f",
                              "A link between a process and one of its ports.",
                              ProcessPortProperties.class,
                              OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * A relationship between a parent (composed) process port and a port from a more granular process.  The relationship shows where data passed to the parent process is directed.
     */
    PORT_DELEGATION_RELATIONSHIP("98bB8BA1-dc6A-eb9D-32Cf-F837bEbCbb8E",
                                 "PortDelegation",
                                 OpenMetadataWikiPages.MODEL_0217_PORTS,
                                 "7a820388-49f6-4843-aa68-a2eda5501386",
                                 "A relationship between a parent (composed) process port and a port from a more granular process.  The relationship shows where data passed to the parent process is directed.",
                                 PortDelegationProperties.class,
                                 OpenMetadataRelationshipPurpose.STRUCTURAL),

    /* Model 0220 Files and Folders */

    /**
     * A description of a folder (directory) in a file system.
     */
    FILE_FOLDER("229ed5cc-de31-45fc-beb4-9919fd247398",
                "FileFolder",
                OpenMetadataWikiPages.MODEL_0220_FILE_AND_FOLDERS,
                "4a4d75eb-9098-4e06-8873-47d026f5867f",
                "A description of a folder (directory) in a file system.",
                FileFolderProperties.class),

    /**
     * A folder (directory) in a file system that contains a collection of data.
     */
    DATA_FOLDER("9f1fb984-db15-43ee-85fb-f8b0353bfb8b",
                "DataFolder",
                OpenMetadataWikiPages.MODEL_0220_FILE_AND_FOLDERS,
                "0432df9c-d04d-4a41-8a27-599e0331d167",
                "A folder (directory) in a file system that contains a collection of data stored in individual files.",
                DataFolderProperties.class),

    /**
     * A description of a file stored in a file system.
     */
    DATA_FILE("10752b4a-4b5d-4519-9eae-fdd6d162122f",
              "DataFile",
              OpenMetadataWikiPages.MODEL_0220_FILE_AND_FOLDERS,
              "9805da73-c308-44ee-979c-86b1ef018dad",
              "A description of a file stored in a file system.",
              DataFileProperties.class),

    /**
     * A description of a comma separated value (CSV) file.
     */
    CSV_FILE("2ccb2117-9cee-47ca-8150-9b3a543adcec",
             "CSVFile",
             OpenMetadataWikiPages.MODEL_0220_FILE_AND_FOLDERS,
             "4072c15f-9792-45a3-a4c9-d0602f4ffe87",
             "A file containing comma-separated (or similar delimited) data.",
             CSVFileProperties.class),

    /**
     * A description of a file that follows the Apache Avro specification.
     */
    AVRO_FILE("75293260-3373-4777-af7d-7274d5c0b9a5",
              "AvroFile",
              OpenMetadataWikiPages.MODEL_0220_FILE_AND_FOLDERS,
              "ac017c45-d167-424a-b0db-501d1dbe7096",
              "A description of a file that follows the Apache Avro specification.",
              AvroFileProperties.class),

    /**
     * A description of a file that follows the JavaScript Object Notation specification.
     */
    JSON_FILE("baa608fa-510e-42d7-95cd-7c12fa37bb35",
              "JSONFile",
              OpenMetadataWikiPages.MODEL_0220_FILE_AND_FOLDERS,
              "8fc52dce-17fe-426a-b504-c15d5df35524",
              "A description of a file that follows the JavaScript Object Notation specification.",
              JSONFileProperties.class),

    /**
     * A file containing tabular data with formula.
     */
    SPREADSHEET_FILE("2f38d248-8633-402b-b085-c88fcbc33fa8",
                     "SpreadsheetFile",
                     OpenMetadataWikiPages.MODEL_0220_FILE_AND_FOLDERS,
                     "777064c4-756e-4c78-84d7-268316481b9d",
                     "A file containing tabular data with formula.",
                     SpreadsheetFileProperties.class),

    /**
     * A file containing an XML structure.
     */
    XML_FILE("e1d8d6f1-3e75-41c7-a038-6e25ab985b44",
             "XMLFile",
             OpenMetadataWikiPages.MODEL_0220_FILE_AND_FOLDERS,
             "0dbaed30-1cd5-4259-a0b2-f586966890ee",
             "A file containing an XML structure.",
             XMLFileProperties.class),

    /**
     * A data file which is formatted using the Apache Parquet format.
     */
    PARQUET_FILE("97cba3a0-1dfd-4129-82b6-798de3eec0a4",
                 "ParquetFile",
                 OpenMetadataWikiPages.MODEL_0220_FILE_AND_FOLDERS,
                 "b472c4a1-708d-4787-b0c3-730052cf19f4",
                 "A data file which is formatted using the Apache Parquet format.",
                 ParquetFileProperties.class),

    /**
     * A nested relationship between two file folders.
     */
    FOLDER_HIERARCHY_RELATIONSHIP("48ac9028-45dd-495d-b3e1-622685b54a01",
                                  "FolderHierarchy",
                                  OpenMetadataWikiPages.MODEL_0220_FILE_AND_FOLDERS,
                                  "1c35e932-a116-486c-891a-32c3300db62d",
                                  "A nested relationship between two file folders.",
                                  FolderHierarchyProperties.class,
                                  OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /**
     * The link between a data file and its containing folder.
     */
    NESTED_FILE_RELATIONSHIP("4cb88900-1446-4eb6-acea-29cd9da45e63",
                             "NestedFile",
                             OpenMetadataWikiPages.MODEL_0220_FILE_AND_FOLDERS,
                             "25f5b1b2-3ed4-452c-8e67-9dae915195ef",
                             "The link between a data file and its containing folder.",
                             NestedFileProperties.class,
                             OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /**
     * A data file that is linked to a file folder (rather than stored in it).
     */
    LINKED_FILE_RELATIONSHIP("970a3405-fde1-4039-8249-9aa5f56d5151",
                             "LinkedFile",
                             OpenMetadataWikiPages.MODEL_0220_FILE_AND_FOLDERS,
                             "214c7af3-89e7-4ff1-9642-68af6b9fa12d",
                             "A data file that is linked to a file folder (rather than stored in it).",
                             LinkedFileProperties.class,
                             OpenMetadataRelationshipPurpose.DEPLOYMENT),

    /**
     * A data set that consists of a collection files (do not need to be co-located).
     */
    DATA_FILE_COLLECTION("962de053-ab51-40eb-b843-85b98013f5ca",
                         "DataFileCollection",
                         OpenMetadataWikiPages.MODEL_0220_FILE_AND_FOLDERS,
                         "c2833bb5-5508-4328-a81d-f9b5971be095",
                         "A data set that consists of a collection files (do not need to be co-located).",
                         DataFileCollectionProperties.class),

    /* Model 0221 Document Stores */

    /**
     * A group of related media files.
     */
    MEDIA_COLLECTION("0075d603-1627-41c5-8cae-f5458d1247fe",
                     "MediaCollection",
                     OpenMetadataWikiPages.MODEL_0221_DOCUMENT_STORES,
                     "5d968079-c51d-4168-8208-d6dabeab2105",
                     "A group of related media files.",
                     MediaCollectionProperties.class),

    /**
     * Identifies a data store as one that contains documents.
     */
    DOCUMENT_STORE("37156790-feac-4e1a-a42e-88858ae6f8e1",
                   "DocumentStore",
                   OpenMetadataWikiPages.MODEL_0221_DOCUMENT_STORES,
                   "a39cc327-bd4f-4cb7-9355-b7dbf55fa5c2",
                   "Identifies a data store as one that contains documents.",
                   DocumentStoreProperties.class),

    /**
     * Links a media file to another media file and describes relationship.
     */
    LINKED_MEDIA_RELATIONSHIP("cee3a190-fc8d-4e53-908a-f1b9689581e0",
                              "LinkedMedia",
                              OpenMetadataWikiPages.MODEL_0221_DOCUMENT_STORES,
                              "7eabb4c2-017e-4215-8ca0-5596ad4880d6",
                              "Links a media file to another media file and describes relationship.",
                              LinkedMediaProperties.class,
                              OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * A data file containing formatted media such as images, audio or video.
     */
    MEDIA_FILE("c5ce5499-9582-42ea-936c-9771fbd475f8",
               "MediaFile",
               OpenMetadataWikiPages.MODEL_0221_DOCUMENT_STORES,
               "6e9220c4-6f47-417a-93b5-18f365e19ade",
               "A data file containing formatted media such as images, audio or video.",
               MediaFileProperties.class),

    /**
     * A data file containing formatted text.
     */
    DOCUMENT("b463827c-c0a0-4cfb-a2b2-ddc63746ded4",
             "Document",
             OpenMetadataWikiPages.MODEL_0221_DOCUMENT_STORES,
             "d5f2b2eb-9fc9-4088-b64e-539ec5a70f2a",
             "A data file containing formatted text.",
             DocumentProperties.class),

    /**
     * A file containing an audio recording.
     */
    AUDIO_FILE("713c26b6-7158-4cd7-918b-7d6f9d216893",
               "AudioFile",
               OpenMetadataWikiPages.MODEL_0221_DOCUMENT_STORES,
               "a064efd8-eff6-44ae-8608-4580691a3fb0",
               "A file containing an audio recording.",
               AudioFileProperties.class),

    /**
     * A file containing a video recording.
     */
    VIDEO_FILE("68f06c88-083e-42f0-8268-f4f822aeab0e",
               "VideoFile",
               OpenMetadataWikiPages.MODEL_0221_DOCUMENT_STORES,
               "adc363ff-49ba-449c-9e0b-8e1705dcd436",
               "A file containing a video recording.",
               VideoFileProperties.class),

    /**
     * A file containing a three-dimensional image.
     */
    THREE_D_IMAGE_FILE("b2d56d90-ef55-4fa4-b1d6-a6049fd49466",
                       "ThreeDImageFile",
                       OpenMetadataWikiPages.MODEL_0221_DOCUMENT_STORES,
                       "a37ea95a-4e43-499b-b2c6-a73ac99abbf8",
                       "A file containing a three-dimensional image.",
                       ThreeDImageFileProperties.class),

    /**
     * A file containing an image as a matrix of pixels.
     */
    RASTER_FILE("6703bfd6-3f0f-4e35-a3e7-b94e2b5c9147",
                "RasterFile",
                OpenMetadataWikiPages.MODEL_0221_DOCUMENT_STORES,
                "b92af812-05c4-4764-a8f0-d898277f69c1",
                "A file containing an image as a matrix of pixels.",
                RasterFileProperties.class),

    /**
     * A file containing an image described using mathematical formulas.
     */
    VECTOR_FILE("007620a2-960e-4c3b-b625-cbefebefc737",
                "VectorFile",
                OpenMetadataWikiPages.MODEL_0221_DOCUMENT_STORES,
                "35d56124-280c-4434-9206-84eff153f73b",
                "A file containing an image described using mathematical formulas.",
                VectorFileProperties.class),

    /* Model 0222 Graph Stores */

    /**
     * Identifies a data store as one that contains one or more graphs.
     */
    GRAPH_STORE("86de3633-eec8-4bf9-aad1-e92df1ca2024",
                "GraphStore",
                OpenMetadataWikiPages.MODEL_0222_GRAPH_STORES,
                "ca06f2ea-ba2d-4538-9deb-76240bb616d2",
                "Identifies a data store as one that contains one or more graphs.",
                GraphStoreProperties.class),

    /* Model 0223 Events and Logs */

    /**
     * A location for storing and distributing related events.
     */
    TOPIC("29100f49-338e-4361-b05d-7e4e8e818325",
          "Topic",
          OpenMetadataWikiPages.MODEL_0223_EVENTS_AND_LOGS,
          "a724d481-625b-4855-bc29-76f90983311f",
          "A location for storing and distributing related events.",
          TopicProperties.class),

    /**
     * "Identifies a data file as one containing log records."
     */
    LOG_FILE("ff4c8484-9127-464a-97fc-99579d5bc429",
             "LogFile",
             OpenMetadataWikiPages.MODEL_0223_EVENTS_AND_LOGS,
             "4ee71abb-c5b0-4b40-ac0e-63d6c4dad9dd",
             "Identifies a data file as one containing log records.",
             LogFileProperties.class),

    /**
     * Defines destination information for the log of activity associated with an element.
     */
    ASSOCIATED_LOG_RELATIONSHIP("0999e2b9-45d6-42c4-9767-4b74b0b48b89",
                                "AssociatedLog",
                                OpenMetadataWikiPages.MODEL_0223_EVENTS_AND_LOGS,
                                "b6a17f72-2add-4db8-bf4d-9c6460386318",
                                "Defines destination information for the log of activity associated with an element.",
                                AssociatedLogProperties.class,
                                OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0224 Databases */

    /**
     * A data store.
     */
    DATABASE("0921c83f-b2db-4086-a52c-0d10e52ca078",
             "Database",
             OpenMetadataWikiPages.MODEL_0224_DATABASES,
             "735bb7f4-342c-4830-a8e9-6c56ec5f9e50",
             "A data store.",
             DatabaseProperties.class),

    /**
     * A data store organized to facilitate a relational data model.
     */
    RELATIONAL_DATABASE("6a28e242-4eca-4664-81cb-e2096d769568",
                        "RelationalDatabase",
                        OpenMetadataWikiPages.MODEL_0224_DATABASES,
                        "36e696b2-6795-4f53-9867-baaa4d50800e",
                        "A data store organized to facilitate a relational data model.",
                        RelationalDatabaseProperties.class),

    /**
     * A collection of database tables and views running in a database server.
     */
    DEPLOYED_DATABASE_SCHEMA("eab811ec-556a-45f1-9091-bc7ac8face0f",
                             "DeployedDatabaseSchema",
                             OpenMetadataWikiPages.MODEL_0224_DATABASES,
                             "85fcc8e5-01ec-4898-aac7-e7ca97326b94",
                             "A collection of database tables and views running in a database server.",
                             DeployedDatabaseSchemaProperties.class),

    /* Model 0225 Metadata Repositories */

    /**
     * A data store containing metadata.
     */
    METADATA_REPOSITORY("c40397bd-eab0-4b2e-bffb-e7fa0f93a5a9",
                        "MetadataRepository",
                        OpenMetadataWikiPages.MODEL_0225_METADATA_REPOSITORIES,
                        "6e816783-17d2-43cf-88c9-2aef7aafc62e",
                        "A data store containing metadata.",
                        MetadataRepositoryProperties.class),

    /**
     * A data store containing cohort membership registration details.
     */
    COHORT_REGISTRY_STORE("2bfdcd0d-68bb-42c3-ae75-e9fb6c3dff70",
                          "CohortRegistryStore",
                          OpenMetadataWikiPages.MODEL_0225_METADATA_REPOSITORIES,
                          "5f3920a6-32db-4ddf-a81b-08a62b981f62",
                          "A data store containing cohort membership registration details.",
                          CohortRegistryStoreProperties.class),

    /**
     * A data set containing metadata.
     */
    METADATA_COLLECTION("ea3b15af-ed0e-44f7-91e4-bdb299dd4976",
                        "MetadataCollection",
                        OpenMetadataWikiPages.MODEL_0225_METADATA_REPOSITORIES,
                        "84d14b66-1c9b-4dd9-92c1-07c31ed4cbc7",
                        "A data set containing metadata.",
                        MetadataCollectionProperties.class),

    /* Model 0226 Archive Files */

    /**
     * A file containing compressed files.  These files may be organized into a directory (folder) structure.
     */
    ARCHIVE_FILE("ba5111df-3878-4694-82d7-0b0e47565523",
                 "ArchiveFile",
                 OpenMetadataWikiPages.MODEL_0226_ARCHIVE_FILES,
                 "de153806-44cd-465f-981b-4b703536018b",
                 "A file containing compressed files.  These files may be organized into a directory (folder) structure.",
                 ArchiveFileProperties.class),

    /**
     * Links an archive to a collection that has a description of the archive's contents as its members.
     */
    ARCHIVE_CONTENTS_RELATIONSHIP("51e59b71-013b-4f77-9a51-2d6fbb3dfeeb",
                                  "ArchiveContents",
                                  OpenMetadataWikiPages.MODEL_0226_ARCHIVE_FILES,
                                  "01341540-1132-4412-adb1-e5725d55ab6f",
                                  "Links an archive to a collection that has a description of the archive's contents as its members.",
                                  ArchiveContentsProperties.class,
                                  OpenMetadataRelationshipPurpose.STRUCTURAL),

    /* Model 0227 Keystores */

    /**
     * An encrypted data store containing authentication and related security information.
     */
    KEY_STORE_FILE("17bee904-5b35-4c81-ac63-871c615424a2",
                   "KeyStoreFile",
                   OpenMetadataWikiPages.MODEL_0227_KEYSTORES,
                   "8b628220-8c35-4ca7-814f-7f391ab0466e",
                   "An encrypted data store containing authentication and related security information.",
                   KeyStoreFileProperties.class),

    /**
     * A data set containing authentication and related security information.
     */
    SECRETS_COLLECTION("979d97dd-6782-4648-8e2a-8982994533e6",
                       "SecretsCollection",
                       OpenMetadataWikiPages.MODEL_0227_KEYSTORES,
                       "4aa6aae8-a0d6-4e05-8b93-6bab1962c3a6",
                       "A data set containing authentication and related security information.",
                       SecretsCollectionProperties.class),

    /**
     * A description of the types of user accounts and their status found in the attached secrets collection.
     */
    USER_ACCOUNT_PROFILE_CLASSIFICATION("131d849f-f3c4-4ec8-b130-47a5e32affa8",
                                        "UserAccountProfile",
                                        OpenMetadataWikiPages.MODEL_0227_KEYSTORES,
                                        "22ab9862-1a53-4893-888e-39bab3be839e",
                                        "A description of the types of user accounts and their status found in the attached secrets collection.",
                                        UserAccountProfileProperties.class,
                                        OpenMetadataClassificationPurpose.ANALYTICAL),

    /* Model 0230 Code Tables */

    /**
     * A data set containing code values and their translations.
     */
    REFERENCE_CODE_TABLE("201f48c5-4e4b-41dc-9c5f-0bc9742190cf",
                         "ReferenceCodeTable",
                         OpenMetadataWikiPages.MODEL_0230_CODE_TABLES,
                         "6b3023b5-0795-4346-b950-cfeaee9a7334",
                         "A data set containing code values and their translations.",
                         ReferenceCodeTableProperties.class),

    /**
     * A data set containing mappings between code values from different data sets.
     */
    REFERENCE_CODE_MAPPING_TABLE("9c6ec0c6-0b26-4414-bffe-089144323213",
                                 "ReferenceCodeMappingTable",
                                 OpenMetadataWikiPages.MODEL_0230_CODE_TABLES,
                                 "0f16856a-7be3-404e-bf01-282b0ce122a4",
                                 "A data set containing mappings between code values from different data sets.",
                                 ReferenceCodeMappingTableProperties.class),

    /* Model 0235 Information View */

    /**
     * An asset supported by data virtualization technology.
     */
    INFORMATION_VIEW("68d7b905-6438-43be-88cf-5de027b4aaaf",
                     "InformationView",
                     OpenMetadataWikiPages.MODEL_0235_INFORMATION_VIEW,
                     "c0709c9e-8ff8-4af3-8b5d-85d89355bf64",
                     "An asset supported by data virtualization technology.",
                     InformationViewProperties.class),

    /**
     * A virtual asset that can be called as a table through a SQL-like API.
     */
    VIRTUAL_RELATIONAL_TABLE("fd166582-8ff5-46ad-978e-7770e7339949",
                             "VirtualRelationalTable",
                             OpenMetadataWikiPages.MODEL_0235_INFORMATION_VIEW,
                             "b6a9209c-de82-4357-8e03-447f904814e0",
                             "A virtual asset that can be called as a table through a SQL-like API.",
                             VirtualRelationalTableProperties.class),

    /* Model 0239 Reports */

    /**
     * A collection of data items that describe a situation.  This is an instance of a report.
     */
    REPORT("e9077f4f-955b-4d7b-b1f7-12ee769ff0c3",
           "Report",
           OpenMetadataWikiPages.MODEL_0239_REPORTS,
           "c01207de-0f57-491a-9377-84b80317c81e",
           "A collection of data items that describe a situation.  This is an instance of a report.",
           ReportProperties.class),

    /**
     * A collection of reports with the layout information needed to display them together.
     */
    DASHBOARD("2cfdc8f6-4ca6-4609-a4f9-af78012b71c4",
              "Dashboard",
              OpenMetadataWikiPages.MODEL_0239_REPORTS,
              "4ac9627f-5d5a-46eb-80f6-791d779b8108",
              "A collection of reports with the layout information needed to display them together.",
              DashboardProperties.class),

    /**
     * Links a report to the element (typically a process) that created the report.
     */
    REPORT_ORIGINATOR_RELATIONSHIP("6d38cf1f-44ba-44f7-8ec9-029535544d0b",
                                   "ReportOriginator",
                                   OpenMetadataWikiPages.MODEL_0239_REPORTS,
                                   "c5fcbd04-4ba4-4d5a-abda-7c1b680e2b32",
                                   "Links a report to the element (typically a process) that created the report.",
                                   ReportOriginatorProperties.class,
                                   OpenMetadataRelationshipPurpose.ACTIVITY),

    /**
     * Links a report to the element that the report is about.
     */
    REPORT_SUBJECT_RELATIONSHIP("559211a7-ddd2-4f31-9f2f-2bf3021124c8",
                                "ReportSubject",
                                OpenMetadataWikiPages.MODEL_0239_REPORTS,
                                "cba2f1ce-d3fa-4619-8310-382d8161aa5a",
                                "Links a report to the element that the report is about.",
                                ReportSubjectProperties.class,
                                OpenMetadataRelationshipPurpose.ACTIVITY),

    /**
     * Links a report to another related report.  There is a sense of time in this relationship.
     */
    REPORT_DEPENDENCY_RELATIONSHIP("67015095-61d5-45bb-82a1-f802dc01b071",
                                   "ReportDependency",
                                   OpenMetadataWikiPages.MODEL_0239_REPORTS,
                                   "7f6fdb6a-afa3-46de-a257-be2b4bc3a148",
                                   "Links a report to another related report.  There is a sense of time in this relationship.",
                                   ReportDependencyProperties.class,
                                   OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * A structure used to request new data.
     */
    FORM("8078e3d1-0c63-4ace-aafa-68498b39ccd6",
         "Form",
         OpenMetadataWikiPages.MODEL_0239_REPORTS,
         "18ae6f80-98de-4f05-8684-426a90523834",
         "A structure used to request new data.",
         FormProperties.class),

    /* Model 0265 Analytics Assets */

    /**
     * A packaged and deployed analytics model.
     */
    DEPLOYED_ANALYTICS_MODEL("ddace5d7-3f4d-4ff8-a23e-d4992b2e874f",
                             "DeployedAnalyticsModel",
                             OpenMetadataWikiPages.MODEL_0265_ANALYTIC_ASSETS,
                             "0172e405-3500-42de-9d0b-cf9f851628e7",
                             "A packaged and deployed analytics model.",
                             DeployedAnalyticsModelProperties.class),

    /**
     * An execution (run) of a deployed analytics model.
     */
    ANALYTICS_MODEL_RUN("8178e11b-abad-49c1-b24a-a868d760d603",
                        "AnalyticsModelRun",
                        OpenMetadataWikiPages.MODEL_0265_ANALYTIC_ASSETS,
                        "52e73acc-fa40-4def-9df5-b5911ba0418b",
                        "An execution (run) of a deployed analytics model.",
                        AnalyticsModelRunProperties.class),

    /**
     * A collection of runs of the same processing, such as an analytics model, where each run uses a different combination of parameter values.
     */
    PARAMETRIC_SWEEP("1cb8786d-d798-4c59-8ca2-5c7548f17e94",
                     "ParametricSweep",
                     OpenMetadataWikiPages.MODEL_0265_ANALYTIC_ASSETS,
                     "05fff493-11b0-4abd-bc9d-5967a84cd533",
                     "A collection of runs of the same processing, such as an analytics model, where each run uses a different combination of parameter values.",
                     ParametricSweepProperties.class),

    /**
     * An element that describes something that has been replaced by a later version, a restatement or a correction.
     */
    SUPERSEDED_CLASSIFICATION("70b071cf-be18-4f81-900f-6e9ab5602137",
                              "Superseded",
                              OpenMetadataWikiPages.MODEL_0265_ANALYTIC_ASSETS,
                              "0d6e80e0-6a27-4b7f-9ab1-98c835d9b92e",
                              "An element that describes something that has been replaced by a later version, a restatement or a correction.",
                              SupersededProperties.class,
                              OpenMetadataClassificationPurpose.MANAGEMENT),

    /**
     * The part that an element plays in the content that it belongs to, so that scratch, intermediate and backup content can be told apart from the results.
     */
    CONTENT_RELEVANCE_CLASSIFICATION("1bf1e2e0-3f47-42f7-8bdc-97d040da6f0d",
                                     "ContentRelevance",
                                     OpenMetadataWikiPages.MODEL_0265_ANALYTIC_ASSETS,
                                     "62279b40-d0e2-4577-86a7-40f3cca699a1",
                                     "The part that an element plays in the content that it belongs to, so that scratch, intermediate and backup content can be told apart from the results.",
                                     ContentRelevanceProperties.class,
                                     OpenMetadataClassificationPurpose.DESCRIPTIVE),

    /**
     * Evidence that the content described by an element was sealed - recorded as it was at a point in time and not expected to change again - and whether it was still as sealed when last verified.
     */
    SEALED_CLASSIFICATION("323b12a1-0913-4a45-a597-b905100ca7c4",
                          "Sealed",
                          OpenMetadataWikiPages.MODEL_0265_ANALYTIC_ASSETS,
                          "6721bd2d-9ca8-49a6-a9a5-6dd2d1a1a015",
                          "Evidence that the content described by an element was sealed - recorded as it was at a point in time and not expected to change again - and whether it was still as sealed when last verified.",
                          SealedProperties.class,
                          OpenMetadataClassificationPurpose.GOVERNANCE),

    /**
     * Whether the content described by an element can be produced again from its inputs, which process produces it, how many of that process's inputs were found to be present, and an indication of what it costs to run.
     */
    DERIVED_DATA_CLASSIFICATION("86806233-2462-4680-b8ac-a859efb60e4a",
                                "DerivedData",
                                OpenMetadataWikiPages.MODEL_0265_ANALYTIC_ASSETS,
                                "94f9675b-a06b-4db4-8f08-e9ce77876dd8",
                                "Whether the content described by an element can be produced again from its inputs, which process produces it, how many of that process's inputs were found to be present, and an indication of what it costs to run.",
                                DerivedDataProperties.class,
                                OpenMetadataClassificationPurpose.DESCRIPTIVE),

    /* Model 0280 Software Development Assets */

    /**
     * A text file containing a program written in a language that needs to be complied into an executable form before it can run.
     */
    SOURCE_CODE_FILE("5b26a2d2-3159-4e8e-bf28-e71904113fc8",
                     "SourceCodeFile",
                     OpenMetadataWikiPages.MODEL_0280_SOFTWARE_DEVELOPMENT_ASSETS,
                     "e241c208-9055-476f-bf56-38c627d98848",
                     "A text file containing a program written in a language that needs to be complied into an executable form before it can run.",
                     SourceCodeFileProperties.class),

    /**
     * A file containing instructions to run a build of a software artifact or system.
     */
    BUILD_INSTRUCTION_FILE("b1697a55-c731-4ef8-a9ff-d29c143cc1c3",
                           "BuildInstructionFile",
                           OpenMetadataWikiPages.MODEL_0280_SOFTWARE_DEVELOPMENT_ASSETS,
                           "e26b1579-2397-4a42-ad1a-55fa351117d8",
                           "A file containing instructions to run a build of a software artifact or system.",
                           BuildInstructionFileProperties.class),

    /**
     * A file containing compiled code that can be executed.
     */
    EXECUTABLE_FILE("314219ed-4b81-4e1d-b66b-22958a05f0c9",
                    "ExecutableFile",
                    OpenMetadataWikiPages.MODEL_0280_SOFTWARE_DEVELOPMENT_ASSETS,
                    "b1ed127d-c5c7-41aa-b295-d3a13053e24f",
                    "A file containing compiled code that can be executed.",
                    ExecutableFileProperties.class),

    /**
     * A file containing code that is interpreted when it is run.
     */
    SCRIPT_FILE("cae5d609-16b0-4812-8582-adb742bbef89",
                "ScriptFile",
                OpenMetadataWikiPages.MODEL_0280_SOFTWARE_DEVELOPMENT_ASSETS,
                "b03e1bcd-6451-4e9c-b8ec-0e686c2ed18b",
                "A file containing code that is interpreted when it is run.",
                ScriptFileProperties.class),

    /**
     * A file containing a list of properties, typically used for configuration of some software.
     */
    PROPERTIES_FILE("febdb5b9-92cc-4eb1-b058-86934f2ec18b",
                    "PropertiesFile",
                    OpenMetadataWikiPages.MODEL_0280_SOFTWARE_DEVELOPMENT_ASSETS,
                    "b09718ca-f956-41a7-9528-a0976b87a5ea",
                    "A file containing a list of properties, typically used for configuration of some software.",
                    PropertiesFileProperties.class),

    /**
     * A file containing properties in YAML format.  This it typically used for configuration.
     */
    YAML_FILE("2bd6feb5-1b79-417a-b430-4e8e1e0a63dd",
              "YAMLFile",
              OpenMetadataWikiPages.MODEL_0280_SOFTWARE_DEVELOPMENT_ASSETS,
              "5e0ea8d1-bb58-4a85-931d-886f8388b9d2",
              "A file containing properties in YAML format.  This it typically used for configuration.",
              YAMLFileProperties.class),

    /**
     * Identifies the element that holds the files for a specific branch of a source code repository.
     */
    BRANCH_CLASSIFICATION("82c18672-2ec0-4f72-8319-5cf3c93db4eb",
                          "Branch",
                          OpenMetadataWikiPages.MODEL_0280_SOFTWARE_DEVELOPMENT_ASSETS,
                          "5e3bbd48-0a15-4384-b72d-79d98049725e",
                          "Identifies the element that holds the files for a specific branch of a source code repository.",
                          BranchProperties.class,
                          OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * The element that is the generated output from a build program or script.
     */
    GENERATED_TARGET_CLASSIFICATION("945331c2-94a4-4d7a-8432-7d27fdf074a0",
                                    "GeneratedTarget",
                                    OpenMetadataWikiPages.MODEL_0280_SOFTWARE_DEVELOPMENT_ASSETS,
                                    "37dca7fa-6509-497e-af8f-1ae18c870e46",
                                    "The element that is the generated output from a build program or script.  It can be reproduced at will and does not need backing up.",
                                    GeneratedTargetProperties.class,
                                    OpenMetadataClassificationPurpose.GOVERNANCE),

    /**
     * A process, script or technique that can be reused in multiple contexts.
     */
    REUSABLE_TECHNIQUE_CLASSIFICATION("0d5614c2-dc06-4087-8113-f47b4d8548ee",
                                      "ReusableTechnique",
                                      OpenMetadataWikiPages.MODEL_0280_SOFTWARE_DEVELOPMENT_ASSETS,
                                      "b79dbbc9-949e-4350-bc2e-9f6d65fa95b4",
                                      "A process, script or technique that can be reused in multiple contexts.  It is a collection of steps that can be executed to achieve a specific goal.",
                                      ReusableTechniqueProperties.class,
                                      OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * Identifies where a reusable technique has been used.
     */
    REUSABLE_TECHNIQUE_USE_RELATIONSHIP("21bd0979-f50f-4caa-a4ca-4b0f49f352c3",
                                        "ReusableTechniqueUse",
                                        OpenMetadataWikiPages.MODEL_0280_SOFTWARE_DEVELOPMENT_ASSETS,
                                        "318c89dc-efd9-4903-b7e6-1695ccb081f5",
                                        "Identifies where a reusable technique has been used.",
                                        ReusableTechniqueUseProperties.class,
                                        OpenMetadataRelationshipPurpose.DEFINITION),

    /* Model 0281 Software Modules */

    /**
     * A collection of artifacts that together can be used to create a runnable software component.
     */
    SOFTWARE_COMPONENT("7baaf7a8-fd10-44ae-a096-754aa15dabaf",
                       "SoftwareComponent",
                       OpenMetadataWikiPages.MODEL_0281_SOFTWARE_MODULES,
                       "c1d8de81-1776-4995-8c06-c33eafed1860",
                       "A collection of artifacts that together can be used to create a useful, and potentially reusable, runnable software component.",
                       SoftwareComponentProperties.class),

    /**
     * A collection of software components that together can be used to create a larger software component.
     */
    SOFTWARE_MODULE("d4f3a64c-f480-4486-8327-2ceea141fa01",
                    "SoftwareModule",
                    OpenMetadataWikiPages.MODEL_0281_SOFTWARE_MODULES,
                    "5df5953b-d43d-4979-bac2-fb77cf5ef7b8",
                    "A collection of software components that together can be used to create a useful, and potentially reusable, software component.",
                    SoftwareModuleProperties.class),

    /* Model 0282 Released Software Components */

    /**
     * A software component that is released and available for use.
     */
    RUNNABLE_SOFTWARE_COMPONENT("c232a299-f352-4c9e-80c7-323d4f14aa92",
                                "RunnableSoftwareComponent",
                                OpenMetadataWikiPages.MODEL_0282_RELEASED_SOFTWARE_COMPONENTS,
                                "524c5655-32dc-4bc5-a75e-cf43ebcd3c99",
                                "A software component that is released and available for use.  It is executable but may have external dependencies that require additional assets to be available before it will execute successfully.",
                                RunnableSoftwareComponentProperties.class),

    /**
     * A dependency between runnable software components.
     */
    DEPENDENT_SOFTWARE_COMPONENT_RELATIONSHIP("d57f55e7-394d-4403-bac4-357e262b01e6",
                                              "DependentSoftwareComponent",
                                              OpenMetadataWikiPages.MODEL_0282_RELEASED_SOFTWARE_COMPONENTS,
                                              "2e722f35-68a9-4075-a990-32de209343fc",
                                              "A dependency between runnable software components.",
                                              DependentSoftwareComponentProperties.class,
                                              OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Links a software component to the software asset that derives from it.
     */
    SOFTWARE_SOURCE_RELATIONSHIP("0fecae73-6082-4876-b49b-34eeeaa14c24",
                                 "SoftwareSource",
                                 OpenMetadataWikiPages.MODEL_0282_RELEASED_SOFTWARE_COMPONENTS,
                                 "d156443a-9f4f-4843-8353-1a9d9dd98714",
                                 "Links a software component to the software asset that derives from it.",
                                 SoftwareSourceProperties.class,
                                 OpenMetadataRelationshipPurpose.DEFINITION),

    /* Model 0310 Glossary */

    /**
     * A collection of related glossary terms.
     */
    GLOSSARY("36f66863-9726-4b41-97ee-714fd0dc6fe4",
             "Glossary",
             OpenMetadataWikiPages.MODEL_0310_GLOSSARY,
             "a4b5347b-f9af-4669-bcc9-67eeb70fa6ed",
             "A collection of related glossary terms.",
             GlossaryProperties.class),

    /**
     * Identifies a glossary organized as a taxonomy.
     */
    TAXONOMY_CLASSIFICATION("37116c51-e6c9-4c37-942e-35d48c8c69a0",
                            "Taxonomy",
                            OpenMetadataWikiPages.MODEL_0310_GLOSSARY,
                            "9a0562c5-7654-46c7-a216-0c85e7027562",
                            "Identifies a glossary organized as a taxonomy.",
                            TaxonomyProperties.class,
                            OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * Identifies a glossary that contains unique terms with consistent granularity.
     */
    CANONICAL_VOCABULARY_CLASSIFICATION("33ad3da2-0910-47be-83f1-daee018a4c05",
                                        "CanonicalVocabulary",
                                        OpenMetadataWikiPages.MODEL_0310_GLOSSARY,
                                        "dd3c036e-e254-4337-9b71-b0db08b287b8",
                                        "Identifies a glossary that contains unique terms with consistent granularity.",
                                        CanonicalVocabularyProperties.class,
                                        OpenMetadataClassificationPurpose.CATEGORY),

    /* Model 0330 Terms */

    /**
     * A semantic description of something, such as a concept, object, asset, technology, role or group.
     */
    GLOSSARY_TERM("0db3e6ec-f5ef-4d75-ae38-b7ee6fd6ec0a",
                  "GlossaryTerm",
                  OpenMetadataWikiPages.MODEL_0330_TERMS,
                  "a1286149-2dae-414b-8913-462da900d395",
                  "A semantic description of something, such as a concept, object, asset, technology, role or group.",
                  GlossaryTermProperties.class),

    /* Model 0340 Dictionary */

    /**
     * Identifies that this glossary term describes an activity.
     */
    ACTIVITY_DESCRIPTION_CLASSIFICATION("317f0e52-1548-41e6-b90c-6ae5e6c53fed",
                                        "ActivityDescription",
                                        OpenMetadataWikiPages.MODEL_0340_DICTIONARY,
                                        "1e2296b4-f7c5-45d0-9fa4-de5f27e68bef",
                                        "Identifies that this glossary term describes an activity.",
                                        ActivityDescriptionProperties.class,
                                        OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * Identifies that this glossary term describes an abstract concept.
     */
    ABSTRACT_CONCEPT_CLASSIFICATION("9d725a07-4abf-4939-a268-419d200b69c2",
                                    "AbstractConcept",
                                    OpenMetadataWikiPages.MODEL_0340_DICTIONARY,
                                    "a47a2a76-9212-47fd-ae4a-a8043eb5c417",
                                    "Identifies that this glossary term describes an abstract concept.",
                                    AbstractConceptProperties.class,
                                    OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * Identifies that this glossary term describes a data value.
     */
    DATA_VALUE_MEANING_CLASSIFICATION("ab253e31-3d8a-45a7-8592-24329a189b9e",
                                      "DataValueMeaning",
                                      OpenMetadataWikiPages.MODEL_0340_DICTIONARY,
                                      "1f9cefee-9987-437c-accf-0786821d6c27",
                                      "Identifies that this glossary term describes a data value.",
                                      DataValueMeaningProperties.class,
                                      OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * Identifies that this glossary term describes a question that a particular actor might ask.
     */
    QUESTION_CLASSIFICATION("eaa4f8ea-0cd5-4b55-8684-dd918f4e33e5",
                            "Question",
                            OpenMetadataWikiPages.MODEL_0340_DICTIONARY,
                            "feab548d-1328-42b5-ad31-8ba4f901ceee",
                            "Identifies that this glossary term describes a question that a particular actor might ask.",
                            QuestionProperties.class,
                            OpenMetadataClassificationPurpose.CATEGORY),

    /* Model 0350 Related Terms */

    /**
     * Link between similar glossary terms.
     */
    RELATED_TERM_RELATIONSHIP("b1161696-e563-4cf9-9fd9-c0c76e47d063",
                              "RelatedTerm",
                              OpenMetadataWikiPages.MODEL_0350_RELATED_TERMS,
                              "6721cfb0-d45a-4cd4-bcb7-ac350b756535",
                              "Link between similar glossary terms.",
                              RelatedTermProperties.class,
                              OpenMetadataRelationshipPurpose.PEER),

    /**
     * Link between glossary terms that have the same meaning.
     */
    SYNONYM_RELATIONSHIP("74f4094d-dba2-4ad9-874e-d422b69947e2",
                         "Synonym",
                         OpenMetadataWikiPages.MODEL_0350_RELATED_TERMS,
                         "3b30e0bb-8eb4-4c50-bd51-f0c2d8981d2f",
                         "Link between glossary terms that have the same meaning.",
                         SynonymProperties.class,
                         OpenMetadataRelationshipPurpose.PEER),

    /**
     * Link between glossary terms that have the opposite meaning.
     */
    ANTONYM_RELATIONSHIP("ea5e126a-a8fa-4a43-bcfa-309a98aa0185",
                         "Antonym",
                         OpenMetadataWikiPages.MODEL_0350_RELATED_TERMS,
                         "8b041d5f-062b-4107-995e-e13a90025c4e",
                         "Link between glossary terms that have the opposite meaning.",
                         AntonymProperties.class,
                         OpenMetadataRelationshipPurpose.PEER),

    /**
     * Link to an alternative term that the organization prefers to use.
     */
    PREFERRED_TERM_RELATIONSHIP("8ac8f9de-9cdd-4103-8a33-4cb204b78c2a",
                                "PreferredTerm",
                                OpenMetadataWikiPages.MODEL_0350_RELATED_TERMS,
                                "c75dc30a-165c-4c87-99f2-424fe4f1cc36",
                                "Link to an alternative term that the organization prefers to use.",
                                PreferredTermProperties.class,
                                OpenMetadataRelationshipPurpose.PEER),

    /**
     * Link to a glossary term that is replacing an obsolete glossary term.
     */
    REPLACEMENT_TERM_RELATIONSHIP("3bac5f35-328b-4bbd-bfc9-3b3c9ba5e0ed",
                                  "ReplacementTerm",
                                  OpenMetadataWikiPages.MODEL_0350_RELATED_TERMS,
                                  "0f75a805-bce8-4f98-8225-c6c4321eaf50",
                                  "Link to a glossary term that is replacing an obsolete glossary term.",
                                  ReplacementTermProperties.class,
                                  OpenMetadataRelationshipPurpose.PEER),

    /**
     * Link between a more general glossary term and a more specific definition.
     */
    ISA_RELATIONSHIP("50fab7c7-68bc-452f-b8eb-ec76829cac85",
                     "ISARelationship",
                     OpenMetadataWikiPages.MODEL_0350_RELATED_TERMS,
                     "603144c6-03bc-4ce1-b557-7161e4807161",
                     "Link between a more general glossary term and a more specific definition.",
                     ISARelationshipProperties.class,
                     OpenMetadataRelationshipPurpose.PEER),

    /**
     * A link to a glossary term that describes a more detailed concept than the parent term.
     */
    MORE_DETAIL_RELATIONSHIP("5058e45b-1116-46c7-8201-e5811b47a1f3",
                             "MoreDetail",
                             OpenMetadataWikiPages.MODEL_0350_RELATED_TERMS,
                             "93db9ce9-1f6b-41c9-a3e8-c44dac0e52f6",
                             "A link to a glossary term that describes a more detailed concept than the parent term.",
                             MoreDetailProperties.class,
                             OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * A link to a glossary term that describes a related topic that may be of interest if the parent term is interesting.
     */
    FOLLOW_ON_RELATIONSHIP("455bbbe5-24d2-4461-aa4e-ec1d66cf8032",
                           "FollowOn",
                           OpenMetadataWikiPages.MODEL_0350_RELATED_TERMS,
                           "82769f16-b0d9-441d-8d16-0db30e027427",
                           "A link to a glossary term that describes a related topic that may be of interest if the parent term is interesting.",
                           FollowOnProperties.class,
                           OpenMetadataRelationshipPurpose.ASSOCIATION),

    /* Model 0360 Contexts */

    /**
     * Link between glossary terms where on describes the context where the other one is valid to use.
     */
    USED_IN_CONTEXT_RELATIONSHIP("2dc524d2-e29f-4186-9081-72ea956c75de",
                                 "UsedInContext",
                                 OpenMetadataWikiPages.MODEL_0360_CONTEXTS,
                                 "27226e7d-c7b3-4eaf-b1ff-bf38445a857f",
                                 "Link between glossary terms where on describes the context where the other one is valid to use.",
                                 UsedInContextProperties.class,
                                 OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Identifies a glossary term that describes a context where processing or decisions occur.
     */
    CONTEXT_DEFINITION_CLASSIFICATION("54f9f41a-3871-4650-825d-59a41de01330",
                                      "ContextDefinition",
                                      OpenMetadataWikiPages.MODEL_0360_CONTEXTS,
                                      "1d798f81-3d29-465b-9dc3-aaca6aa5b3f7",
                                      "Identifies a glossary term that describes a context where processing or decisions occur.",
                                      ContextDefinitionProperties.class,
                                      OpenMetadataClassificationPurpose.CATEGORY),

    /* Model 0370 Semantic Assignment */

    /**
     * Links a glossary term to another element such as an asset or schema element to indicate that the data stored in the corresponding part of the digital resource has this meaning.
     */
    SEMANTIC_ASSIGNMENT_RELATIONSHIP("e6670973-645f-441a-bec7-6f5570345b92",
                                     "SemanticAssignment",
                                     OpenMetadataWikiPages.MODEL_0370_SEMANTIC_ASSIGNMENT,
                                     "6b98085b-b70b-49cd-98e2-e87474d27e69",
                                     "Links a glossary term to another element such as an asset or schema element to indicate that the data stored in the corresponding part of the digital resource has this meaning.",
                                     SemanticAssignmentProperties.class,
                                     OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * Provides the semantic meaning of a definition by linking it to an appropriate glossary term.
     */
    SEMANTIC_DEFINITION_RELATIONSHIP("2f63598f-f2da-48ad-bb45-f160f388a2df",
                                     "SemanticDefinition",
                                     OpenMetadataWikiPages.MODEL_0370_SEMANTIC_ASSIGNMENT,
                                     "320c8f3b-2f2c-41b1-801e-7d5dd7e399c8",
                                     "Provides the semantic meaning of a definition by linking it to an appropriate glossary term.",
                                     SemanticDefinitionProperties.class,
                                     OpenMetadataRelationshipPurpose.DEFINITION),

    /* Model 0385 Controlled Glossary Development */

    /**
     * A glossary holding copies of elements that are being edited.  The content is typically sourced from another collection.
     */
    EDITING_COLLECTION_CLASSIFICATION("173614ba-c582-4ecc-8fcc-cde5fb664548",
                                      "EditingCollection",
                                      OpenMetadataWikiPages.MODEL_0385_CONTROLLED_GLOSSARY,
                                      "b324d53e-382a-41c7-bc7d-a71693242d1b",
                                      "A collection holding copies of elements that are being edited.  This content is typically sourced from another collection.",
                                      EditingCollectionProperties.class,
                                      OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * A collection that is acting as a temporary home for elements that are being introduced into another collection.
     */
    STAGING_COLLECTION_CLASSIFICATION("361fa044-e703-404c-bb83-9402f9221f54",
                                      "StagingCollection",
                                      OpenMetadataWikiPages.MODEL_0385_CONTROLLED_GLOSSARY,
                                      "cc0e0ed5-70cb-4228-abff-eddd93dd15c6",
                                      "A collection that is acting as a temporary home for elements that are being introduced into another collection.",
                                      StagingCollectionProperties.class,
                                      OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * A collection that is acting as a grouping mechanism for elements that are being selected for a project or similar venture.
     */
    SCOPING_COLLECTION_CLASSIFICATION("57824198-9b6c-4877-bb26-48cdce82c609",
                                      "ScopingCollection",
                                      OpenMetadataWikiPages.MODEL_0385_CONTROLLED_GLOSSARY,
                                      "f460b722-add2-4ae6-acdc-784a227c09fe",
                                      "A collection that is acting as a grouping mechanism for elements that are being selected for a project or similar venture.",
                                      ScopingCollectionProperties.class,
                                      OpenMetadataClassificationPurpose.CATEGORY),

    /* Model 0390 Glossary Projects */

    /**
     * Identifies a project that is defining new glossary terms and categories or maintaining an existing glossary.
     */
    GLOSSARY_PROJECT_CLASSIFICATION("43be51a9-2d19-4044-b399-3ba36af10929",
                                    "GlossaryProject",
                                    OpenMetadataWikiPages.MODEL_0390_GLOSSARY_PROJECTS,
                                    "f2503fdb-6386-4497-8140-663e985e0f2d",
                                    "Identifies a project that is defining new glossary terms and categories or maintaining an existing glossary.",
                                    GlossaryProjectProperties.class,
                                    OpenMetadataClassificationPurpose.CATEGORY),

    /* Model 0395 Supplementary Properties */

    /**
     * Identifies a glossary term that is being used to supplement asset descriptions.
     */
    ELEMENT_SUPPLEMENT_CLASSIFICATION("58520015-ce6e-47b7-a1fd-864030544819",
                                      "ElementSupplement",
                                      OpenMetadataWikiPages.MODEL_0395_SUPPLEMENTARY_PROPERTIES,
                                      "559c4dd2-0d75-4246-8084-329f08916be8",
                                      "Identifies a glossary term that is being used to supplement asset descriptions.",
                                      ElementSupplementProperties.class,
                                      OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * Provides additional descriptive properties to augment technical metadata extracted from a third party technology.
     */
    SUPPLEMENTARY_PROPERTIES_RELATIONSHIP("2bb10ba5-7aa2-456a-8b3a-8fdbd75c95cd",
                                          "SupplementaryProperties",
                                          OpenMetadataWikiPages.MODEL_0395_SUPPLEMENTARY_PROPERTIES,
                                          "812387e7-de78-47b4-bcbd-c5886dbcbe25",
                                          "Provides additional descriptive properties to augment technical metadata extracted from a third party technology.",
                                          SupplementaryPropertiesProperties.class,
                                          OpenMetadataRelationshipPurpose.ATTACHMENT),

    /* Model 0401 Governance Definitions */

    /**
     * Defines an aspect of the governance program.
     */
    GOVERNANCE_DEFINITION("578a3500-9ad3-45fe-8ada-e4e9572c37c8",
                          "GovernanceDefinition",
                          OpenMetadataWikiPages.MODEL_0401_GOVERNANCE_DEFINITIONS,
                          "8f4f3146-0c21-4754-b2d3-41e04c519226",
                          "Defines an aspect of the governance program.",
                          GovernanceDefinitionProperties.class),

    /**
     * Shows the resources that are governed by a specific governance definition.
     */
    GOVERNED_BY_RELATIONSHIP("89c3c695-9e8d-4660-9f44-ed971fd55f89",
                             "GovernedBy",
                             OpenMetadataWikiPages.MODEL_0401_GOVERNANCE_DEFINITIONS,
                             "136ebb05-eedf-4c1e-ac93-1a415a4973bd",
                             "Shows the resources that are governed by a specific governance definition.",
                             GovernedByProperties.class,
                             OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0405 Governance Drivers */

    /**
     * Defines a reason for having the governance program.
     */
    GOVERNANCE_DRIVER("c403c109-7b6b-48cd-8eee-df445b258b33",
                      "GovernanceDriver",
                      OpenMetadataWikiPages.MODEL_0405_GOVERNANCE_DRIVERS,
                      "7dec9d4e-109c-42bc-b33d-5d3656dafccc",
                      "Defines a reason for having the governance program.",
                      GovernanceDriverProperties.class),

    /**
     * Link between a two governance drivers.
     */
    GOVERNANCE_DRIVER_LINK_RELATIONSHIP("c5e6fada-2c12-46ee-afa9-b71dd1bd8179",
                                        "GovernanceDriverLink",
                                        OpenMetadataWikiPages.MODEL_0405_GOVERNANCE_DRIVERS,
                                        "51cd807e-1db7-4a35-abe5-fc9652448a77",
                                        "Link between a two governance drivers.",
                                        GovernanceDriverLinkProperties.class,
                                        OpenMetadataRelationshipPurpose.PEER),

    /**
     * Defines how the governance program and the supporting capabilities are supporting the business strategy.
     * DEPRECATED.
     */
    GOVERNANCE_STRATEGY("3c34f121-07a6-4e95-a07d-9b0ef17b7bbf",
                        "GovernanceStrategy",
                        OpenMetadataWikiPages.MODEL_0405_GOVERNANCE_DRIVERS,
                        "69c22d42-eed6-4b92-8b07-9a8d1ed916eb",
                        "Defines how the governance program and the supporting capabilities are supporting the business strategy.",
                        GovernanceStrategyProperties.class),

    /**
     * A mandatory goal that must be met by the business for it to be successful.
     */
    BUSINESS_IMPERATIVE("bb094b5e-0934-4d8b-8727-48eb5d241a46",
                        "BusinessImperative",
                        OpenMetadataWikiPages.MODEL_0405_GOVERNANCE_DRIVERS,
                        "e1386858-118d-4995-94ed-dc43dc64a154",
                        "A mandatory goal that must be met by the business for it to be successful.",
                        BusinessImperativeProperties.class),

    /**
     * Identifies a regulation related that must be supported.
     */
    REGULATION("e3c4293d-8846-4500-b0c0-197d73aba8b0",
               "Regulation",
               OpenMetadataWikiPages.MODEL_0405_GOVERNANCE_DRIVERS,
               "4c00dcc9-cf73-4c1f-bd7c-2f365bfb5aec",
               "Identifies a regulation that must be supported.",
               RegulationProperties.class),

    /**
     * Links a regulator organization to the regulation it enforces.
     */
    REGULATOR_RELATIONSHIP("a2ecbfdf-595c-4342-8de4-04cf5dd28a17",
                           "Regulator",
                           OpenMetadataWikiPages.MODEL_0405_GOVERNANCE_DRIVERS,
                           "9d969156-b330-4773-a239-5cbf888fd934",
                           "Links a regulator organization to the regulation it enforces.",
                           RegulatorProperties.class,
                           OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * An specific requirement in a regulation.
     */
    REGULATION_ARTICLE("829a648d-f249-455d-8127-aeafa021f832",
                       "RegulationArticle",
                       OpenMetadataWikiPages.MODEL_0405_GOVERNANCE_DRIVERS,
                       "cfd6cbed-8a19-4c37-8740-ba5524648b83",
                       "An specific requirement in a regulation.",
                       RegulationArticleProperties.class),

    /**
     * A description of a specific threat.
     */
    THREAT("4ca51fdf-9b70-46b1-bdf6-8860429e78d8",
           "Threat",
           OpenMetadataWikiPages.MODEL_0405_GOVERNANCE_DRIVERS,
           "feddfc70-7111-4d9e-b66a-8330cf3af946",
           "A description of a specific threat.",
           ThreatProperties.class),

    /* Model 0415 Governance Responses */

    /**
     * Defines a goal or outcome expected from the organization.
     */
    GOVERNANCE_POLICY("a7defa41-9cfa-4be5-9059-359022bb016d",
                      "GovernancePolicy",
                      OpenMetadataWikiPages.MODEL_0415_GOVERNANCE_RESPONSES,
                      "411dbd24-cb9a-4137-9f7a-625704722e7c",
                      "Defines a goal or outcome expected from the organization.",
                      GovernancePolicyProperties.class),

    /**
     * Defines a principle related to how data is managed or used that the organization should ensure remains true.
     */
    GOVERNANCE_PRINCIPLE("3b7d1325-ec2c-44cb-8db0-ce207beb78cf",
                         "GovernancePrinciple",
                         OpenMetadataWikiPages.MODEL_0415_GOVERNANCE_RESPONSES,
                         "dc33a7e5-103d-49b0-92c6-8070d2781b88",
                         "Defines a principle related to how data is managed or used that the organization should ensure remains true.",
                         GovernancePrincipleProperties.class),

    /**
     * Defines a capability, rule or action that is required by a regulation or external party.
     */
    GOVERNANCE_OBLIGATION("0cec20d3-aa29-41b7-96ea-1c544ed32537",
                          "GovernanceObligation",
                          OpenMetadataWikiPages.MODEL_0415_GOVERNANCE_RESPONSES,
                          "78a2e0a8-4bc9-4e45-9eed-945e5753f303",
                          "Defines a capability, rule or action that is required by a regulation or external party.",
                          GovernanceObligationProperties.class),

    /**
     * Defines a preferred approach to managing or using data.
     */
    GOVERNANCE_APPROACH("2d03ec9d-bd6b-4be9-8e17-95a7ecdbaa67",
                        "GovernanceApproach",
                        OpenMetadataWikiPages.MODEL_0415_GOVERNANCE_RESPONSES,
                        "9417c20e-e440-40a6-8265-d39a77d7916b",
                        "Defines a preferred approach to managing or using data.",
                        GovernanceApproachProperties.class),

    /**
     * Defines a preferred approach to managing or using data.
     */
    RISK("e214d7d8-e4e4-4f67-841d-702b4c6c3d0a",
         "Risk",
         OpenMetadataWikiPages.MODEL_0415_GOVERNANCE_RESPONSES,
         "c0cac30b-9e05-488a-a478-33103502006b",
         "A risk is the probability that a threat will materialize and the potential consequences if it does.",
         RiskProperties.class),

    /**
     * Links related governance policies together.
     */
    GOVERNANCE_POLICY_LINK_RELATIONSHIP("0c42c999-4cac-4da4-afab-0e381f3a818e",
                                        "GovernancePolicyLink",
                                        OpenMetadataWikiPages.MODEL_0415_GOVERNANCE_RESPONSES,
                                        "3999b68b-9e66-425c-b1a3-0c76b2196c47",
                                        "Links related governance policies together.",
                                        GovernancePolicyLinkProperties.class,
                                        OpenMetadataRelationshipPurpose.PEER),

    /**
     * Links a governance policy to a governance driver that it is supporting.
     */
    GOVERNANCE_RESPONSE_RELATIONSHIP("8845990e-7fd9-4b79-a19d-6c4730dadd6b",
                                     "GovernanceResponse",
                                     OpenMetadataWikiPages.MODEL_0415_GOVERNANCE_RESPONSES,
                                     "269e802d-bc79-4211-a4f4-3a68d6063097",
                                     "Links a governance policy to a governance driver that it is supporting.",
                                     GovernanceResponseProperties.class,
                                     OpenMetadataRelationshipPurpose.ASSOCIATION),

    /* Model 0417 Governance Projects */

    /**
     * Identifies that a project is rolling out new capability to support the governance program.
     */
    GOVERNANCE_PROJECT_CLASSIFICATION("37142317-4125-4046-9514-71dc5031563f",
                                      "GovernanceProject",
                                      OpenMetadataWikiPages.MODEL_0417_GOVERNANCE_PROJECTS,
                                      "b35e995c-94b5-46eb-bd29-99d51ab294be",
                                      "Identifies that a project is rolling out new capability to support the governance program.",
                                      GovernanceProjectProperties.class,
                                      OpenMetadataClassificationPurpose.CATEGORY),

    /* Model 0420 Governance Controls */

    /**
     * An implementation of a governance capability.
     */
    GOVERNANCE_CONTROL("c794985e-a10b-4b6c-9dc2-6b2e0a2901d3",
                       "GovernanceControl",
                       OpenMetadataWikiPages.MODEL_0420_GOVERNANCE_CONTROLS,
                       "e4de161c-7403-424a-a618-5f06bbf08a2c",
                       "An implementation of a governance capability.",
                       GovernanceControlProperties.class),

    /**
     * A link between a governance control and the governance policy it is supporting.
     */
    GOVERNANCE_MECHANISM_RELATIONSHIP("787eaf46-7cf2-4096-8d6e-671a0819d57e",
                                      "GovernanceMechanism",
                                      OpenMetadataWikiPages.MODEL_0420_GOVERNANCE_CONTROLS,
                                      "3fa34b67-02a7-429c-bde5-9b7a3e8dce28",
                                      "A link between a governance control and the governance policy it is supporting.",
                                      GovernanceMechanismProperties.class,
                                      OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * A link between two related governance controls.
     */
    GOVERNANCE_CONTROL_LINK_RELATIONSHIP("806933fb-7925-439b-9876-922a960d2ba1",
                                         "GovernanceControlLink",
                                         OpenMetadataWikiPages.MODEL_0420_GOVERNANCE_CONTROLS,
                                         "2a19beb6-4c30-4f1c-a7ea-75f7f47e37b1",
                                         "A link between two related governance controls.",
                                         GovernanceControlLinkProperties.class,
                                         OpenMetadataRelationshipPurpose.PEER),

    /* Model 0422 Governed Data Classifications */

    /**
     * Defines the level of confidentiality of related data items.
     */
    CONFIDENTIALITY_CLASSIFICATION("742ddb7d-9a4a-4eb5-8ac2-1d69953bd2b6",
                                   "Confidentiality",
                                   OpenMetadataWikiPages.MODEL_0422_GOVERNED_DATA_CLASSIFICATION,
                                   "0d791cad-bac5-4df3-8e0b-9bf326b4faf1",
                                   "Defines the level of confidentiality of related data items.",
                                   ConfidentialityProperties.class,
                                   OpenMetadataClassificationPurpose.GOVERNANCE),

    /**
     * Defines the level of confidence that should be placed in the accuracy of related data items.
     */
    CONFIDENCE_CLASSIFICATION("25d8f8d5-2998-4983-b9ef-265f58732965",
                              "Confidence",
                              OpenMetadataWikiPages.MODEL_0422_GOVERNED_DATA_CLASSIFICATION,
                              "50c33566-ec2d-488c-91f3-87c66648857a",
                              "Defines the level of confidence that should be placed in the accuracy of related data items.",
                              ConfidenceProperties.class,
                              OpenMetadataClassificationPurpose.GOVERNANCE),

    /**
     * Defines the retention requirements for related data items.
     */
    RETENTION_CLASSIFICATION("83dbcdf2-9445-45d7-bb24-9fa661726553",
                             "Retention",
                             OpenMetadataWikiPages.MODEL_0422_GOVERNED_DATA_CLASSIFICATION,
                             "6615bfa4-ed4f-40f8-8ab9-3fd9fd3600ac",
                             "Defines the retention requirements for related data items.",
                             RetentionProperties.class,
                             OpenMetadataClassificationPurpose.GOVERNANCE),

    /**
     * Defines how critical the related data items are to the organization.
     */
    CRITICALITY_CLASSIFICATION("d46d211a-bd22-40d5-b642-87b4954a167e",
                               "Criticality",
                               OpenMetadataWikiPages.MODEL_0422_GOVERNED_DATA_CLASSIFICATION,
                               "12f769eb-f0a1-4d21-8afb-e005cc6ca2c5",
                               "Defines how critical the related data items are to the organization.",
                               CriticalityProperties.class,
                               OpenMetadataClassificationPurpose.GOVERNANCE),

    /**
     * Defines the severity of a situation described in the attached entity.
     */
    IMPACT_CLASSIFICATION("3a6c4ba7-3cc5-48cd-8952-a50a92da016d",
                          "Impact",
                          OpenMetadataWikiPages.MODEL_0422_GOVERNED_DATA_CLASSIFICATION,
                          "f6993c33-ccf6-4a7d-b089-d7608079ce01",
                          "Defines the severity of a situation described in the attached entity.",
                          ImpactProperties.class,
                          OpenMetadataClassificationPurpose.GOVERNANCE),

    /* Model 0423 Security Definitions */

    /**
     * A collection of users.
     */
    SECURITY_LIST("c0a59a52-8bb4-45b7-a386-96f8e3ef70c3",
                  "SecurityList",
                  OpenMetadataWikiPages.MODEL_0423_SECURITY_DEFINITIONS,
                  "48b080bc-5d65-4557-9c8f-99f1cf77d47d",
                  "A collection of users.",
                  SecurityListProperties.class),

    /**
     * A collection of users that are similar.
     */
    SECURITY_GROUP("042d9b5c-677e-477b-811f-1c39bf716759",
                   "SecurityGroup",
                   OpenMetadataWikiPages.MODEL_0423_SECURITY_DEFINITIONS,
                   "711e2a43-e7f0-4124-8f91-abc2a86d7a0b",
                   "A collection of users that are similar.",
                   SecurityGroupProperties.class),

    /**
     * A collection of users that should be given the same, specific security privileges.
     */
    SECURITY_ROLE("0aba2e71-a15f-438f-afcb-e08349427760",
                  "SecurityRole",
                  OpenMetadataWikiPages.MODEL_0423_SECURITY_DEFINITIONS,
                  "ee6e17fc-3e98-4a70-91a6-86b7ce328ed0",
                  "A collection of users that need the same permissions to perform one of their roles.",
                  SecurityRoleProperties.class),

    /**
     * Identifies the set of user groups/roles that this user identity is a member of.
     */
    SECURITY_LIST_MEMBERSHIP_CLASSIFICATION("21a16f1e-9231-4983-b371-a0686d555273",
                                            "SecurityListMembership",
                                            OpenMetadataWikiPages.MODEL_0423_SECURITY_DEFINITIONS,
                                            "74509737-6fe9-4c9b-90f7-8abf16f7ed59",
                                            "Identifies the set of user roles/groups that this user identity is a member of.",
                                            SecurityListMembershipProperties.class,
                                            OpenMetadataClassificationPurpose.GOVERNANCE),

    /**
     * Defines labels and properties used by a security engine.
     */
    SECURITY_TAGS_CLASSIFICATION("a0b07a86-9fd3-40ca-bb9b-fe83c6981deb",
                                 "SecurityTags",
                                 OpenMetadataWikiPages.MODEL_0423_SECURITY_DEFINITIONS,
                                 "01a03f5d-027c-462f-bf30-a11b755b168e",
                                 "Defines labels and properties used by a security engine.",
                                 SecurityTagsProperties.class,
                                 OpenMetadataClassificationPurpose.GOVERNANCE),

    /**
     * A technical control that defines who has access to the attached element.
     */
    SECURITY_ACCESS_CONTROL("f53bd594-5f75-4cf9-9f77-f5c35396590e",
                            "SecurityAccessControl",
                            OpenMetadataWikiPages.MODEL_0423_SECURITY_DEFINITIONS,
                            "bf14cd7b-9417-4904-9a91-528d6ad6b7ba",
                            "A technical control that defines who has access to the attached element.",
                            SecurityAccessControlProperties.class),

    /**
     * Defines the security access controls for a particular callable service.
     */
    SERVICE_ACCESS_CONTROL("82a3d128-2ab8-4177-9fd3-4ff2803f5f90",
                           "ServiceAccessControl",
                           OpenMetadataWikiPages.MODEL_0423_SECURITY_DEFINITIONS,
                           "df040e62-b6b0-4516-a6ce-a69a51e45798",
                           "Defines the security access controls for a particular callable service.",
                           ServiceAccessControlProperties.class),

    /**
     * Links a security access control to a security list.
     */
    ASSOCIATED_SECURITY_LIST_RELATIONSHIP("e47a19d0-7e12-4cf7-9ad7-50856da7faa2",
                                          "AssociatedSecurityList",
                                          OpenMetadataWikiPages.MODEL_0423_SECURITY_DEFINITIONS,
                                          "de70d92a-ac47-4221-914b-bdb52bf1a161",
                                          "Links a security access control to a security list.",
                                          AssociatedSecurityListProperties.class,
                                          OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * Links a secrets collection to a security list.
     */
    SECRETS_COLLECTION_SECURITY_LIST_RELATIONSHIP("da48a31b-cbdf-42f7-9062-e9c0a68d256e",
                                                  "SecretsCollectionSecurityList",
                                                  OpenMetadataWikiPages.MODEL_0423_SECURITY_DEFINITIONS,
                                                  "6b60904a-9f15-41ad-82f0-7c136445346d",
                                                  "Links a security access control to a security list.",
                                                  SecretsCollectionSecurityListProperties.class,
                                                  OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * Links a secrets collection to a security access control.
     */
    RESOURCE_PERMISSIONS_RELATIONSHIP("f7416148-c8ca-42e4-bbf0-2e536b7ecd21",
                                      "ResourcePermissions",
                                      OpenMetadataWikiPages.MODEL_0423_SECURITY_DEFINITIONS,
                                      "cc1e20d2-7801-4962-8e01-d1e6d9fee468",
                                      "Links a secrets collection to a security access control.",
                                      ResourcePermissionsProperties.class,
                                      OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * Links a user identity to a secrets collection that includes a user account for this userId.
     */
    USER_ACCOUNT_RELATIONSHIP("d64a07e4-688a-448a-a66f-6891bb341c88",
                              "UserAccount",
                              OpenMetadataWikiPages.MODEL_0423_SECURITY_DEFINITIONS,
                              "84aa7a82-46d6-41c3-a947-46f4c0de8d3a",
                              "Links a user identity to a secrets collection that includes a user account for this userId.",
                              UserAccountProperties.class,
                              OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * A statement of which controls from a standard apply to an organization, why, and how far each one has been implemented.
     */
    STATEMENT_OF_APPLICABILITY("57f60046-aa59-4f0e-bc09-08714d40d4f5",
                               "StatementOfApplicability",
                               OpenMetadataWikiPages.MODEL_0423_SECURITY_DEFINITIONS,
                               "aab8ed40-0220-441f-b2e5-5a683e368579",
                               "A statement of which controls from a standard apply to an organization, why, and how far each one has been implemented.",
                               StatementOfApplicabilityProperties.class),

    /**
     * Records whether a control from a standard applies within the scope of a statement of applicability, and how far it has been implemented.
     */
    CONTROL_APPLICABILITY_RELATIONSHIP("92562d3e-1838-4a86-9295-8b39d80c3773",
                                       "ControlApplicability",
                                       OpenMetadataWikiPages.MODEL_0423_SECURITY_DEFINITIONS,
                                       "fb68b45d-0c3e-4222-ac08-4cbc94232519",
                                       "Records whether a control from a standard applies within the scope of a statement of applicability, and how far it has been implemented.",
                                       ControlApplicabilityProperties.class,
                                       OpenMetadataRelationshipPurpose.ASSOCIATION),

    /* Model 0424 Governance Zones */

    /**
     * Defines the element's membership of the governance zones.
     */
    ZONE_MEMBERSHIP_CLASSIFICATION("52993f4b-d853-47ae-a2e6-f22b96863533",
                                   "ZoneMembership",
                                   OpenMetadataWikiPages.MODEL_0424_GOVERNANCE_ZONES,
                                   "1d3983a0-a237-46fd-a07d-027a2a0cb5b1",
                                   "Defines the element's membership of the governance zones.",
                                   ZoneMembershipProperties.class,
                                   OpenMetadataClassificationPurpose.MANAGEMENT),

    /**
     * Statistics covering the membership of the governance zone.
     */
    ZONE_MEMBERSHIP_PROFILE_CLASSIFICATION("b01d574f-5987-4849-a6b3-1f27b79e8ed5",
                                           "ZoneMembershipProfile",
                                           OpenMetadataWikiPages.MODEL_0424_GOVERNANCE_ZONES,
                                           "a992f9e9-5f75-4dae-9959-34ab4b2f70f5",
                                           "Statistics covering the membership of the governance zone.",
                                           ZoneMembershipProfileProperties.class,
                                           OpenMetadataClassificationPurpose.ANALYTICAL),

    /**
     * Defines a collection of elements that are suitable for a particular usage or are governed by a particular process.
     */
    GOVERNANCE_ZONE("290a192b-42a7-449a-935a-269ca62cfdac",
                    "GovernanceZone",
                    OpenMetadataWikiPages.MODEL_0424_GOVERNANCE_ZONES,
                    "d748483f-7f63-46c2-ba08-765c0b1f82e4",
                    "Defines a collection of elements that are suitable for a particular usage or are governed by a particular process.",
                    GovernanceZoneProperties.class),

    /**
     * Creates a controlling hierarchy for governance zones.
     */
    ZONE_HIERARCHY_RELATIONSHIP("ee6cf469-cb4d-4c3b-a4c7-e2da1236d139",
                                "ZoneHierarchy",
                                OpenMetadataWikiPages.MODEL_0424_GOVERNANCE_ZONES,
                                "d1fb3e10-53ec-49b9-99f9-b786450bf76d",
                                "Creates a controlling hierarchy for governance zones.",
                                ZoneHierarchyProperties.class,
                                OpenMetadataRelationshipPurpose.MEMBERSHIP),

    /* Model 0425 Subject Areas */

    /**
     * Defines a collection of glossary elements that are related to a topic.
     */
    SUBJECT_AREA("a7e80da0-1e38-43d3-a63b-1051529f1c07",
                 "SubjectArea",
                 OpenMetadataWikiPages.MODEL_0425_SUBJECT_AREAS,
                 "6b14dde0-b55f-4f33-9ac0-c270b30215b3",
                 "Defines a collection of elements that are related to a topic.",
                 SubjectAreaProperties.class),

    /**
     * Creates a controlling hierarchy for subject areas.
     */
    SUBJECT_AREA_HIERARCHY_RELATIONSHIP("fd3b7eaf-969c-4c26-9e1e-f31c4c2d1e4b",
                                        "SubjectAreaHierarchy",
                                        OpenMetadataWikiPages.MODEL_0425_SUBJECT_AREAS,
                                        "b5fd6a99-8a4f-44cb-87e9-359b14b75e4b",
                                        "Creates a controlling hierarchy for subject areas.",
                                        SubjectAreaHierarchyProperties.class,
                                        OpenMetadataRelationshipPurpose.MEMBERSHIP),

    /* Model 0430 Development Controls */

    /**
     * Identifies the scope of data for a particular type of processing. The attributes of this governance definition identify the scope of the data in space and time.
     */
    DATA_LENS("bd9a8c9b-5434-46be-bbd7-71081475a36d",
              "DataLens",
              OpenMetadataWikiPages.MODEL_0430_DEVELOPMENT_CONTROLS,
              "c46593aa-692d-4315-953b-6765b9152a3b",
              "Identifies the scope of data for a particular type of processing. The attributes of this governance definition identify the scope of the data in space and time.",
              DataLensProperties.class),

    /**
     * Defines a requirement of the organization.
     */
    REQUIREMENT("089c8d12-a296-497b-b43b-49f7aeba49d8",
                "Requirement",
                OpenMetadataWikiPages.MODEL_0430_DEVELOPMENT_CONTROLS,
                "927dd0dc-5c18-43c0-ad91-0d795a8c9f3a",
                "Defines a requirement of the organization.",
                RequirementProperties.class),

    /**
     * Defines a research question of the organization.
     */
    RESEARCH_QUESTION("8d98f08c-f6db-41a8-87ae-3a81d796605d",
                      "ResearchQuestion",
                      OpenMetadataWikiPages.MODEL_0430_DEVELOPMENT_CONTROLS,
                      "07279fef-02aa-4ba5-b94f-5dc1335ee6e4",
                      ".",
                      ResearchQuestionProperties.class),

    /* Model 0435 Policy Management Capabilities */

    /**
     * Describes the capability where policies are managed.
     */
    POLICY_MANAGEMENT_POINT_CLASSIFICATION("7e2c5cd3-637b-4258-965a-2ba65786acde",
                                           "PolicyManagementPoint",
                                           OpenMetadataWikiPages.MODEL_0435_POLICY_MANAGEMENT,
                                           "b121e1f1-3d61-4402-8157-e1744196eef6",
                                           "Describes the capability where policies are managed.",
                                           PolicyManagementPointProperties.class,
                                           OpenMetadataClassificationPurpose.GOVERNANCE_IMPLEMENTATION),

    /**
     * Describes the capability where policies are maintained.
     */
    POLICY_ADMINISTRATION_POINT_CLASSIFICATION("4f13baa3-31b3-4a85-985e-2abc784900b8",
                                               "PolicyAdministrationPoint",
                                               OpenMetadataWikiPages.MODEL_0435_POLICY_MANAGEMENT,
                                               "4d06cd0b-f809-4752-be3a-b9b8cf186726",
                                               "Describes the capability where policies are maintained.",
                                               PolicyAdministrationPointProperties.class,
                                               OpenMetadataClassificationPurpose.GOVERNANCE_IMPLEMENTATION),

    /**
     * Describes the capability where policies are evaluated for a specific situation.
     */
    POLICY_DECISION_POINT_CLASSIFICATION("bf521975-bfec-4115-a8e3-ed0fee7d4a43",
                                         "PolicyDecisionPoint",
                                         OpenMetadataWikiPages.MODEL_0435_POLICY_MANAGEMENT,
                                         "0d22d4c2-31c3-4609-8a04-3fbae47aad56",
                                         "Describes the capability where policies are evaluated for a specific situation.",
                                         PolicyDecisionPointProperties.class,
                                         OpenMetadataClassificationPurpose.GOVERNANCE_IMPLEMENTATION),

    /**
     * Describes the capability where the result of a policy decision are enforced.
     */
    POLICY_ENFORCEMENT_POINT_CLASSIFICATION("9a68b20b-3f84-4d7d-bc9e-790c4b27e685",
                                            "PolicyEnforcementPoint",
                                            OpenMetadataWikiPages.MODEL_0435_POLICY_MANAGEMENT,
                                            "35831bed-0e90-4bd8-afce-3a88317f78d8",
                                            "Describes the capability where the result of a policy decision are enforced.",
                                            PolicyEnforcementPointProperties.class,
                                            OpenMetadataClassificationPurpose.GOVERNANCE_IMPLEMENTATION),

    /**
     * Describes the capability where additional information used in a policy decision are stored.
     */
    POLICY_INFORMATION_POINT_CLASSIFICATION("2058ab6f-ddbf-45f9-9136-47354544e282",
                                            "PolicyInformationPoint",
                                            OpenMetadataWikiPages.MODEL_0435_POLICY_MANAGEMENT,
                                            "333e1ec1-0ebe-4efa-82d0-a4bdce17eb67",
                                            "Describes the capability where additional information used in a policy decision are stored.",
                                            PolicyInformationPointProperties.class,
                                            OpenMetadataClassificationPurpose.GOVERNANCE_IMPLEMENTATION),

    /**
     * Describes the capability where policies are retrieved.
     */
    POLICY_RETRIEVAL_POINT_CLASSIFICATION("d7367412-7ba6-409f-84db-42b51e859367",
                                          "PolicyRetrievalPoint",
                                          OpenMetadataWikiPages.MODEL_0435_POLICY_MANAGEMENT,
                                          "b53cb0a6-5585-4c01-9b4d-4904618fe6a2",
                                          "Describes the capability where policies are retrieved.",
                                          PolicyRetrievalPointProperties.class,
                                          OpenMetadataClassificationPurpose.GOVERNANCE_IMPLEMENTATION),

    /* Model 0438 Naming Standards */

    /**
     * Describes a parsing rule used to create compliant names.
     */
    NAMING_STANDARD_RULE("52505b06-98a5-481f-8a32-db9b02afabfc",
                         "NamingStandardRule",
                         OpenMetadataWikiPages.MODEL_0438_NAMING_STANDARDS,
                         "bf547932-cfaf-483a-a3c9-facac1aa50e6",
                         "Describes a parsing rule used to create compliant names.",
                         NamingStandardRuleProperties.class),

    /**
     * A rule that requires the files and directories beneath a directory to follow a defined layout.
     */
    LAYOUT_STANDARD_RULE("b5b771b6-791e-4f2e-998d-0d8a9d009b3c",
                         "LayoutStandardRule",
                         OpenMetadataWikiPages.MODEL_0438_NAMING_STANDARDS,
                         "6091f501-63ca-4d5f-89e7-d82a567a71e2",
                         "A rule that requires the files and directories beneath a directory to follow a defined layout.",
                         LayoutStandardRuleProperties.class),

    /**
     * Describes a collection of related naming standard rules.
     */
    NAMING_STANDARD_RULE_SET_COLLECTION("ba70f506-1f81-4890-bb4f-1cb1d99c939e",
                                        "NamingStandardRuleSet",
                                        OpenMetadataWikiPages.MODEL_0438_NAMING_STANDARDS,
                                        "44d13d19-e98d-4b8b-a1cb-1a540afe69e6",
                                        "Describes a collection of related naming standard rules.",
                                        NamingStandardRuleSetProperties.class),

    /**
     * Describes a primary noun, used in naming standards.
     */
    PRIME_WORD_CLASSIFICATION("3ea1ea66-8923-4662-8628-0bacef3e9c5f",
                              "PrimeWord",
                              OpenMetadataWikiPages.MODEL_0438_NAMING_STANDARDS,
                              "52c3d97c-04d6-4cd7-bfce-5f4f68cbf122",
                              "Describes a primary noun, used in naming standards.",
                              PrimeWordProperties.class,
                              OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * Describes classifying or grouping noun, used in naming standards.
     */
    CLASS_WORD_CLASSIFICATION("feac4bd9-37d9-4437-82f6-618ce3e2793e",
                              "ClassWord",
                              OpenMetadataWikiPages.MODEL_0438_NAMING_STANDARDS,
                              "3a56cfb6-db5c-4201-ba69-d33a2e016a04",
                              "Describes classifying or grouping noun, used in naming standards.",
                              ClassWordProperties.class,
                              OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * Describes modifying noun or adverb, used in naming standards.
     */
    MODIFIER_CLASSIFICATION("f662c95a-ae3f-4f71-b442-78ab70f2ee47",
                            "Modifier",
                            OpenMetadataWikiPages.MODEL_0438_NAMING_STANDARDS,
                            "f0c88ead-509d-4f78-b5ce-04416798ec5e",
                            "Describes modifying noun or adverb, used in naming standards.",
                            ModifierProperties.class,
                            OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * A glossary that describes the terms used in naming standards.
     */
    NAMING_STANDARDS_VOCABULARY_CLASSIFICATION("291e831f-cb52-492c-b7a3-e1828dbe8d13",
                                               "NamingStandardsVocabulary",
                                               OpenMetadataWikiPages.MODEL_0438_NAMING_STANDARDS,
                                               "8ab7c617-1a6d-4c77-a907-680a35f32ab6",
                                               "A glossary that describes the terms used in naming standards.",
                                               NamingStandardsVocabularyProperties.class,
                                               OpenMetadataClassificationPurpose.CATEGORY),

    /* Model 0440 Organizational Controls */

    /**
     * Describes a responsibility of a person, team or organization that supports the implementation of a governance driver.
     */
    GOVERNANCE_RESPONSIBILITY("89a76b24-deb8-45bf-9304-a578a610326f",
                              "GovernanceResponsibility",
                              OpenMetadataWikiPages.MODEL_0440_ORG_CONTROLS,
                              "c6e947b0-13a6-4e2e-a410-17c0794db5a8",
                              "Describes a responsibility of a person, team or organization that supports the implementation of a governance driver.",
                              GovernanceResponsibilityProperties.class),

    /**
     * Describes a set of tasks that a person, team or organization performs to support the implementation of a governance driver.
     */
    GOVERNANCE_PROCEDURE("69055d10-51dc-4c2b-b21f-d76fad3f8ef3",
                         "GovernanceProcedure",
                         OpenMetadataWikiPages.MODEL_0440_ORG_CONTROLS,
                         "09d402ba-d4bc-40f2-bdff-eba8ed7f79f1",
                         "Describes a set of tasks that a person, team or organization performs to support the implementation of a governance driver.",
                         GovernanceProcedureProperties.class),

    /**
     * Describes a set of tasks that a person, team or organization performs to support the implementation of a governance driver.
     */
    METHODOLOGY("173a4c2f-016b-4dd2-950a-6ab25bb48887",
                "Methodology",
                OpenMetadataWikiPages.MODEL_0440_ORG_CONTROLS,
                "94a9c08c-f636-4ef0-baec-2c4920da6a60",
                "Describes a system of ways of doing, teaching, or studying something.",
                MethodologyProperties.class),

    /**
     * The set of behaviour-related objectives that an asset or capability seeks to achieve.
     */
    SERVICE_LEVEL_OBJECTIVE("22c4e433-1b87-4446-840a-03f83d2dc113",
                            "ServiceLevelObjective",
                            OpenMetadataWikiPages.MODEL_0440_ORG_CONTROLS,
                            "6eac0c8f-1265-43b2-8307-c270053bc800",
                            "The set of behaviour-related objectives that an asset or capability seeks to achieve.",
                            ServiceLevelObjectiveProperties.class),

    /**
     * The set of entitlements, restrictions, and obligations associated with an agreement, license etc.
     */
    TERMS_AND_CONDITIONS("2ddc42d3-7791-4b4e-a064-91df9300290a",
                         "TermsAndConditions",
                         OpenMetadataWikiPages.MODEL_0440_ORG_CONTROLS,
                         "d8aca540-2868-4c9f-a1b3-899f822f3127",
                         "The set of entitlements, restrictions, and obligations associated with an agreement, license etc.",
                         TermsAndConditionsProperties.class),

    /**
     * A type of license that sets out specific terms and conditions for the use of a resource.
     */
    LICENSE_TYPE("046a049d-5f80-4e5b-b0ae-f3cf6009b513",
                 "LicenseType",
                 OpenMetadataWikiPages.MODEL_0440_ORG_CONTROLS,
                 "5e54973c-6a71-44b3-9570-1df85b905e73",
                 "A type of license that sets out specific terms and conditions for the use of a resource.",
                 LicenseTypeProperties.class),

    /**
     * A specific type of certification required by a regulation or governance process.
     */
    CERTIFICATION_TYPE("97f9ffc9-e2f7-4557-ac12-925257345eea",
                       "CertificationType",
                       OpenMetadataWikiPages.MODEL_0440_ORG_CONTROLS,
                       "10dd155f-14f0-4bd4-90e4-eae761a652e8",
                       "A specific type of certification required by a regulation or governance process.",
                       CertificationTypeProperties.class),

    /* Model 0445 Governance Roles */

    /**
     * Who is responsible for making decisions on the management and governance of this element.
     */
    OWNERSHIP_CLASSIFICATION("8139a911-a4bd-432b-a9f4-f6d11c511abe",
                             "Ownership",
                             OpenMetadataWikiPages.MODEL_0445_GOVERNANCE_ROLES,
                             "a2825a97-ba55-4fd9-bc04-4d7adbd66f57",
                             "Who is responsible for making decisions on the management and governance of this element.",
                             OwnershipProperties.class,
                             OpenMetadataClassificationPurpose.GOVERNANCE),

    /**
     * Describes a set of goals, tasks and skills that can be assigned a person and contribute to the governance of a resource.
     */
    GOVERNANCE_ROLE("de2d7f2e-1759-44e3-b8a6-8af53e8fb0ee",
                    "GovernanceRole",
                    OpenMetadataWikiPages.MODEL_0445_GOVERNANCE_ROLES,
                    "f8bfd5eb-2dea-4c41-8c7e-1c6965108944",
                    "Describes a set of goals, tasks and skills that can be assigned a person and contribute to the governance of a resource.",
                    GovernanceRoleProperties.class),

    /**
     * Person responsible for a governance domain.
     */
    GOVERNANCE_OFFICER("578a3510-9ad3-45fe-8ada-e4e9572c37c8",
                       "GovernanceOfficer",
                       OpenMetadataWikiPages.MODEL_0445_GOVERNANCE_ROLES,
                       "be460431-d42b-40a8-a4dd-616082c51c88",
                       "Person responsible for a governance domain."),

    /**
     * A role defining a responsibility to contribute to the operation of a governance activity.  Often represents the views of one or more interested parties.
     */
    GOVERNANCE_REPRESENTATIVE("6046bdf8-a37e-4bc4-b51d-325d8c31a96c",
                              "GovernanceRepresentative",
                              OpenMetadataWikiPages.MODEL_0445_GOVERNANCE_ROLES,
                              "d22a5441-3470-4bf9-9412-12c9a7864955",
                              "A role defining a responsibility to contribute to the operation of a governance activity.  Often represents the views of one or more interested parties."),

    /**
     * A role defining a responsibility for activity at a particular location.
     */
    LOCATION_OWNER("3437fd1d-5098-426c-9b55-c94d1fc5dc0e",
                   "LocationOwner",
                   OpenMetadataWikiPages.MODEL_0445_GOVERNANCE_ROLES,
                   "4fea5fc9-eb6e-412e-a68f-f3041dda47ad",
                   "A role defining a responsibility for activity at a particular location."),

    /**
     * A role defining a responsibility to manage a part of the organization's business.  Often responsible for profit and loss.
     */
    BUSINESS_OWNER("0e83bb5f-f2f5-4a85-92eb-f71e92a181f5",
                   "BusinessOwner",
                   OpenMetadataWikiPages.MODEL_0445_GOVERNANCE_ROLES,
                   "5707d6ff-2db5-431f-9e21-a92a9a20a62c",
                   "A role defining a responsibility to manage a part of the organization's business.  Often responsible for profit and loss."),

    /**
     * A role defining a responsibility for an IT solution.
     */
    SOLUTION_OWNER("e44d5019-37e5-4965-8b89-2bef412833bf",
                   "SolutionOwner",
                   OpenMetadataWikiPages.MODEL_0445_GOVERNANCE_ROLES,
                   "eef70090-0ac9-4b9c-8de1-611660ca4387",
                   "A role defining a responsibility for an IT solution."),

    /**
     * A role defining a responsibility to manage an asset.
     */
    ASSET_OWNER("ac406bf8-e53e-49f1-9088-2af28eeee285",
                "AssetOwner",
                OpenMetadataWikiPages.MODEL_0445_GOVERNANCE_ROLES,
                "5042920d-859f-4a7c-af3c-008a5ef1e388",
                "A role defining a responsibility to manage an asset."),

    /**
     * A role defining a responsibility to manage the development and maintenance of a subject area.
     */
    SUBJECT_AREA_OWNER("c6fe40af-cdd6-4ca7-98c4-353d2612921f",
                       "SubjectAreaOwner",
                       OpenMetadataWikiPages.MODEL_0445_GOVERNANCE_ROLES,
                       "f8ee2921-90e1-4d12-aa7b-bedb8f2ee545",
                       "A role defining a responsibility to manage the development and maintenance of a subject area."),

    /**
     * An ownership role for a component - typically part of an asset.
     */
    COMPONENT_OWNER("21756af1-06c9-4b06-87d2-3ef911f0a58a",
                    "ComponentOwner",
                    OpenMetadataWikiPages.MODEL_0445_GOVERNANCE_ROLES,
                    "d19d94eb-f53d-4eed-a87c-d6b026d96aa6",
                    "An ownership role for a component - typically part of an asset."),

    /**
     * An ownership role for a particular type of data value.  This may be stored as data fields in multiple assets and this person typically owns the end-to-end validation of the values as they move from asset to asset.
     */
    DATA_ITEM_OWNER("69836cfd-39b8-460b-8727-b04e19210069",
                    "DataItemOwner",
                    OpenMetadataWikiPages.MODEL_0445_GOVERNANCE_ROLES,
                    "13a43ee5-acad-4e67-a4d2-4f4d87e1abea",
                    "An ownership role for a particular type of data value.  This may be stored as data fields in multiple assets and this person typically owns the end-to-end validation of the values as they move from asset to asset."),

    /* Model 0450 Governance Rollout */

    /**
     * Technical control expressed as a logic expression.
     */
    GOVERNANCE_RULE("8f954380-12ce-4a2d-97c6-9ebe250fecf8",
                    "GovernanceRule",
                    OpenMetadataWikiPages.MODEL_0450_GOVERNANCE_ROLLOUT,
                    "d9ed4134-cad6-4d47-9613-68325fca3430",
                    "Technical control expressed as a logic expression.",
                    GovernanceRuleProperties.class),

    /**
     * A rule that checks the quality of data, for example that a data field has no null values or that a data set has an expected number of rows.
     */
    DATA_QUALITY_RULE("b0546c6b-c364-47d7-9efa-4b07d542594a",
                      "DataQualityRule",
                      OpenMetadataWikiPages.MODEL_0450_GOVERNANCE_ROLLOUT,
                      "dc0bb1c0-0a9f-4f0f-946b-905d56032ead",
                      "A rule that checks the quality of data, for example that a data field has no null values or that a data set has an expected number of rows.",
                      DataQualityRuleProperties.class),

    /**
     * A definition for how the effectiveness of the governance program is measured.
     */
    GOVERNANCE_METRIC("9ada8e7b-823c-40f7-adf8-f164aabda77e",
                      "GovernanceMetric",
                      OpenMetadataWikiPages.MODEL_0450_GOVERNANCE_ROLLOUT,
                      "c6e37924-a550-46ba-b8e6-92891bdf4178",
                      "A definition for how the effectiveness of the governance program is measured.",
                      GovernanceMetricProperties.class),

    /**
     * Link between a governance metric and a data set used to gather measurements from the landscape.
     */
    GOVERNANCE_RESULTS_RELATIONSHIP("89c3c695-9e8d-4660-9f44-ed971fd55f88",
                                    "GovernanceResults",
                                    OpenMetadataWikiPages.MODEL_0450_GOVERNANCE_ROLLOUT,
                                    "e8da6c0f-bbc5-4fb1-bdb1-487cd71eafcf",
                                    "Link between a governance metric and a data set used to gather measurements from the landscape.",
                                    GovernanceResultsProperties.class,
                                    OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * A set of measurements on the performance and use of the connected resource.
     */
    GOVERNANCE_MEASUREMENTS_CLASSIFICATION("9d99d962-0214-49ba-83f7-c9b1f9f5bed4",
                                           "GovernanceMeasurements",
                                           OpenMetadataWikiPages.MODEL_0450_GOVERNANCE_ROLLOUT,
                                           "380b61ea-68b8-4ec1-b24a-831d76d12b97",
                                           "A set of measurements on the performance and use of the connected resource.",
                                           GovernanceMeasurementsProperties.class,
                                           OpenMetadataClassificationPurpose.ANALYTICAL),

    /**
     * A set of expected values on the performance and use of the connected resource.
     */
    GOVERNANCE_EXPECTATIONS_CLASSIFICATION("fcda7261-865d-464d-b279-7d9880aaab39",
                                           "GovernanceExpectations",
                                           OpenMetadataWikiPages.MODEL_0450_GOVERNANCE_ROLLOUT,
                                           "b8c6554d-48fa-4ef4-9f6c-166a56b819ea",
                                           "A set of expected values on the performance and use of the connected resource.",
                                           GovernanceExpectationsProperties.class,
                                           OpenMetadataClassificationPurpose.GOVERNANCE),

    /* Model 0451 Notifications */

    /**
     * A definition of a situation that should be detected and acted upon.
     */
    NOTIFICATION_TYPE("7eac2b07-9942-4d9b-9c5c-899289b0b1a5",
                      "NotificationType",
                      OpenMetadataWikiPages.MODEL_0451_NOTIFICATIONS,
                      "44440e36-3fc0-4b27-81a7-2baa89eb93a3",
                      "A definition of a situation that should be detected and acted upon.",
                      NotificationTypeProperties.class),

    /**
     * An element that will act on the instance of notification.
     */
    NOTIFICATION_SUBSCRIBER_RELATIONSHIP("9ba4b190-43ff-484e-b5f5-322dce3760d6",
                                         "NotificationSubscriber",
                                         OpenMetadataWikiPages.MODEL_0451_NOTIFICATIONS,
                                         "8ca8e5e9-0e09-4448-a739-fc5c8430a087",
                                         "An element that will act on the instance of notification.",
                                         NotificationSubscriberProperties.class,
                                         OpenMetadataRelationshipPurpose.ACTION),

    /**
     * An element that needs to be monitored to support a notification type.
     */
    MONITORED_RESOURCE_RELATIONSHIP("5c3b0f7a-60ab-431b-a041-52094aaf63d4",
                                    "MonitoredResource",
                                    OpenMetadataWikiPages.MODEL_0451_NOTIFICATIONS,
                                    "605fdf3c-655a-499a-a495-8fe39aa93b67",
                                    "An element that needs to be monitored to support a notification type.",
                                    MonitoredResourceProperties.class,
                                    OpenMetadataRelationshipPurpose.ACTION),

    /* Model 0455 Exception Management */

    /**
     * An expected type of exception (non-compliance with a policy) identified in the governance program.  A linked element may be given exemption from a policy, or it is in a state of non-compliance that will be corrected at a future date.
     */
    EXCEPTION_TYPE("f0549a7c-2705-4c6e-a523-a9d811b12082",
                   "ExceptionType",
                   OpenMetadataWikiPages.MODEL_0455_EXCEPTION_MANAGEMENT,
                   "d4fed87c-9abd-493e-811d-b761fb6fc11f",
                   "An expected type of exception (non-compliance with a policy) identified in the governance program. A linked element may be given exemption from a policy, or it is in a state of non-compliance that will be corrected at a future date",
                   ExceptionTypeProperties.class),

    /**
     * A relationship between an element and an appropriate exception type to show that the element is known to be non-compliant with the associated policy.  The properties of the relationship describe that actions being taken to resolve the exception, or acknowledge an exemption.
     */
    EXCEPTION_RELATIONSHIP("d59ba447-588c-4bed-9e77-980ee157cb56",
                           "Exception",
                           OpenMetadataWikiPages.MODEL_0455_EXCEPTION_MANAGEMENT,
                           "345b6787-2385-4eae-a3a9-b0d5fefd0915",
                           "A relationship between an element and an appropriate exception type to show that the element is known to be non-compliant with the associated policy.  The properties of the relationship describe that actions being taken to resolve the exception, or acknowledge an exemption.",
                           ExceptionProperties.class,
                           OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * An asset containing details of exceptions found in data that need to be resolved.
     */
    EXCEPTION_BACKLOG_CLASSIFICATION("b3eceea3-aa02-4d84-8f11-da4953e64b5f",
                                     "ExceptionBacklog",
                                     OpenMetadataWikiPages.MODEL_0455_EXCEPTION_MANAGEMENT,
                                     "67daf8f5-9237-4fbb-8d98-7887251717db",
                                     "An asset containing details of exceptions found in data that need to be resolved.",
                                     ExceptionBacklogProperties.class,
                                     OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * An asset holding related audit log records.
     */
    AUDIT_LOG_CLASSIFICATION("449be034-6cc8-4f1b-859f-a8b9ff8ee7a1",
                             "AuditLog",
                             OpenMetadataWikiPages.MODEL_0455_EXCEPTION_MANAGEMENT,
                             "4ca7fea0-faeb-4c30-9a94-308bbe5f3c99",
                             "An asset holding related audit log records.",
                             AuditLogProperties.class,
                             OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * An asset containing records that can be used to identify usage of resources.
     */
    METERING_LOG_CLASSIFICATION("161b37c9-1d51-433b-94ce-5a760a198236",
                                "MeteringLog",
                                OpenMetadataWikiPages.MODEL_0455_EXCEPTION_MANAGEMENT,
                                "1d510f64-d8cb-42ab-918b-849cd74cc8a3",
                                "An asset containing records that can be used to identify usage of resources.",
                                MeteringLogProperties.class,
                                OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * A set of results from the analysis of a log record - or collection of log records.
     */
    LOG_ANALYSIS_CLASSIFICATION("38cf214c-244d-435c-a328-251026356e6b",
                                "LogAnalysis",
                                OpenMetadataWikiPages.MODEL_0455_EXCEPTION_MANAGEMENT,
                                "7e4fe202-75a8-4cb7-a1af-3b1651c369ba",
                                "A set of results from the analysis of a log record - or collection of log records.",
                                LogAnalysisProperties.class,
                                OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * A collection of related operational lineage log records.
     */
    LINEAGE_LOG_CLASSIFICATION("876e55db-27b9-4132-ad00-bbf882ea8e8a",
                               "LineageLog",
                               OpenMetadataWikiPages.MODEL_0455_EXCEPTION_MANAGEMENT,
                               "a4b92966-46cf-45df-801d-f506b78b508b",
                               "A collection of related operational lineage log records.",
                               LineageLogProperties.class,
                               OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * An asset holding related security log records.
     */
    SECURITY_LOG_CLASSIFICATION("99a12819-f2e8-42e8-8996-ff6dc393c3e5",
                                "SecurityLog",
                                OpenMetadataWikiPages.MODEL_0455_EXCEPTION_MANAGEMENT,
                                "277736d4-c2a7-44cf-ad42-d08b284be111",
                                "An asset holding related security log records.",
                                SecurityLogProperties.class,
                                OpenMetadataClassificationPurpose.CATEGORY),

    /* Model 0457 Connector Activity Reports */

    /**
     * Details of the metadata changes made by the execution of the refresh() method by an integration connector or governance service.
     */
    CONNECTOR_ACTIVITY_REPORT("b8703d3f-8668-4e6a-bf26-27db1607220d",
                              "ConnectorActivityReport",
                              OpenMetadataWikiPages.MODEL_0457_CONNECTOR_ACTIVITY_REPORTS,
                              "56c76116-1b1c-447c-b74d-ff860a2e41c6",
                              "Details of the metadata changes made by the execution of the refresh() method by an integration connector/governance service.",
                              ConnectorActivityReportProperties.class),

    /* Model 0460 Governance Execution Points */

    /**
     * A task that is execution the requirement described in a governance definition.
     */
    EXECUTION_POINT_CLASSIFICATION("395491a2-476e-4b91-af6b-f54fbffe0826",
                                   "ExecutionPoint",
                                   OpenMetadataWikiPages.MODEL_0460_EXECUTION_POINTS,
                                   "2bf67e2b-6e24-4582-a6a6-db8111686ab3",
                                   "A task that is execution the requirement described in a governance definition.",
                                   ExecutionPointProperties.class,
                                   OpenMetadataClassificationPurpose.GOVERNANCE_IMPLEMENTATION),

    /**
     * A task in a process where a person must make a decision on the right action to take.
     */
    CONTROL_POINT_CLASSIFICATION("acf8b73e-3545-435d-ba16-fbfae060dd28",
                                 "ControlPoint",
                                 OpenMetadataWikiPages.MODEL_0460_EXECUTION_POINTS,
                                 "2db376f2-ccaf-4bb6-a579-7502ce42d419",
                                 "A task in a process where a person must make a decision on the right action to take.",
                                 ControlPointProperties.class,
                                 OpenMetadataClassificationPurpose.GOVERNANCE_IMPLEMENTATION),

    /**
     * A rule that tests if a required condition is true or raises an exception if not.
     */
    VERIFICATION_POINT_CLASSIFICATION("12d78c95-3879-466d-883f-b71f6477a741",
                                      "VerificationPoint",
                                      OpenMetadataWikiPages.MODEL_0460_EXECUTION_POINTS,
                                      "38df5f22-a06a-4fbf-b42a-41c782a7855a",
                                      "A rule that tests if a required condition is true or raises an exception if not.",
                                      VerificationPointProperties.class,
                                      OpenMetadataClassificationPurpose.GOVERNANCE_IMPLEMENTATION),

    /**
     * A rule that ensures a required condition is true.
     */
    ENFORCEMENT_POINT_CLASSIFICATION("f4ce104e-7430-4c30-863d-60f6af6394d9",
                                     "EnforcementPoint",
                                     OpenMetadataWikiPages.MODEL_0460_EXECUTION_POINTS,
                                     "e38fda50-b405-48c2-a466-123e2c42b446",
                                     "A rule that ensures a required condition is true.",
                                     EnforcementPointProperties.class,
                                     OpenMetadataClassificationPurpose.GOVERNANCE_IMPLEMENTATION),

    /* Model 0461 Governance Engines */

    /**
     * A collection of related governance services of the same type.
     */
    GOVERNANCE_ENGINE("3fa23d4a-aceb-422f-9301-04ed474c6f74",
                      "GovernanceEngine",
                      OpenMetadataWikiPages.MODEL_0461_GOVERNANCE_ENGINES,
                      "11b96995-f6f1-46e6-abee-846a2f77f2a8",
                      "A collection of related governance services of the same type.",
                      GovernanceEngineProperties.class),

    /**
     * A connector that performs some governance operation.
     */
    GOVERNANCE_SERVICE("191d870c-26f4-4310-a021-b8ca8772719d",
                       "GovernanceService",
                       OpenMetadataWikiPages.MODEL_0461_GOVERNANCE_ENGINES,
                       "e091225c-1092-4f28-b7e1-bf53456f9705",
                       "A connector that performs some governance operation.",
                       GovernanceServiceProperties.class),

    /**
     * A collection of related governance services of the same type from the Open Governance Framework (OGF).
     */
    GOVERNANCE_ACTION_ENGINE("5d74250a-57ca-4197-9475-8911f620a94e",
                             "GovernanceActionEngine",
                             OpenMetadataWikiPages.MODEL_0461_GOVERNANCE_ENGINES,
                             "a8f14964-5028-4269-81be-5d23757c9caa",
                             "A collection of related governance services of the same type from the Open Governance Framework (OGF).",
                             GovernanceActionEngineProperties.class),

    /**
     * A governance service that conforms to the Open Governance Framework (OGF).
     */
    GOVERNANCE_ACTION_SERVICE("ececb378-31ac-4cc3-99b4-1c44e5fbc4d9",
                              "GovernanceActionService",
                              OpenMetadataWikiPages.MODEL_0461_GOVERNANCE_ENGINES,
                              "c927dcac-3481-4246-98ec-e0662e5e3a77",
                              "A governance service that conforms to the Open Governance Framework (OGF).",
                              GovernanceActionServiceProperties.class),

    /**
     * A governance engine for managing the surveying of real-world resources and capturing the results in survey report attached to the associated asset.
     */
    SURVEY_ACTION_ENGINE("9a6f3982-ebc0-4002-8762-21d415a0c21d",
                         "SurveyActionEngine",
                         OpenMetadataWikiPages.MODEL_0461_GOVERNANCE_ENGINES,
                         "325b61dd-4d43-4bd7-bcf9-af5f20b77d05",
                         "A governance engine for managing the surveying of real-world resources and capturing the results in survey report attached to the associated asset.",
                         SurveyActionEngineProperties.class),

    /**
     * A governance service for managing the surveying of real-world resources and capturing the results in survey report attached to the associated asset.
     */
    SURVEY_ACTION_SERVICE("f387389b-77c0-4386-b169-fc701919460a",
                          "SurveyActionService",
                          OpenMetadataWikiPages.MODEL_0461_GOVERNANCE_ENGINES,
                          "16009219-1913-466c-994b-853e0c5c961b",
                          "A governance service for managing the surveying of real-world resources and capturing the results in survey report attached to the associated asset.",
                          SurveyActionServiceProperties.class),

    /**
     * A governance engine for managing the monitoring of resources and situations/events and then notifying subscribers when they occur.
     */
    WATCHDOG_ACTION_ENGINE("61428b3b-d291-42a1-8b73-23109d6aef60",
                           "WatchdogActionEngine",
                           OpenMetadataWikiPages.MODEL_0461_GOVERNANCE_ENGINES,
                           "4303ed44-2795-4702-8d87-19dc5cc05507",
                           "A governance engine for managing the monitoring of resources and situations/events and then notifying subscribers when they occur.",
                           WatchdogActionEngineProperties.class),

    /**
     * A governance service for managing the monitoring of resources and situations/events and then notifying subscribers when they occur.
     */
    WATCHDOG_ACTION_SERVICE("15cfcb2c-530b-40e0-aef7-cf7490d33a29",
                            "WatchdogActionService",
                            OpenMetadataWikiPages.MODEL_0461_GOVERNANCE_ENGINES,
                            "b349e24c-e686-451d-8865-7a6b755b1c34",
                            "A governance service for managing the monitoring of resources and situations/events and then notifying subscribers when they occur.",
                            WatchdogActionServiceProperties.class),

    /**
     * A governance engine that is supported by tools such as the Resource Explorer.
     */
    EXPLORER_ACTION_ENGINE("594db30b-a767-493b-af75-ab9ce9d86408",
                           "ExplorerActionEngine",
                           OpenMetadataWikiPages.MODEL_0461_GOVERNANCE_ENGINES,
                           "0cbcd128-1642-4006-b746-01423ea8c892",
                           "A governance engine that is supported by tools such as the Resource Explorer.  It is typically part of a process to scout, discover and select digital resources for a particular purpose.",
                           ExplorerActionEngineProperties.class),

    /**
     * A governance service representing an action that can be executed by Resource Explorer.
     */
    EXPLORER_ACTION_SERVICE("fe4ccfbc-a581-4135-80e6-f06479ba7c15",
                            "ExplorerActionService",
                            OpenMetadataWikiPages.MODEL_0461_GOVERNANCE_ENGINES,
                            "43aa9fe2-5043-45e9-bf3a-d1212d32d66e",
                            "A governance service representing an action that can be executed by Resource Explorer.",
                            ExplorerActionServiceProperties.class),

    /**
     * A governance engine for open metadata repositories.
     */
    REPOSITORY_GOVERNANCE_ENGINE("2b3bed05-c227-47d7-87a3-139ab0568361",
                                 "RepositoryGovernanceEngine",
                                 OpenMetadataWikiPages.MODEL_0461_GOVERNANCE_ENGINES,
                                 "c283bb2c-f007-485c-b90f-cb81194d4c25",
                                 "A governance engine for open metadata repositories.",
                                 RepositoryGovernanceEngineProperties.class),

    /**
     * A governance service for open metadata repositories.
     */
    REPOSITORY_GOVERNANCE_SERVICE("978e7674-8231-4158-a4e3-a5ccdbcad60e",
                                  "RepositoryGovernanceService",
                                  OpenMetadataWikiPages.MODEL_0461_GOVERNANCE_ENGINES,
                                  "30671690-f94e-440b-abdb-2384ed36d8bf",
                                  "A governance service for open metadata repositories.",
                                  RepositoryGovernanceServiceProperties.class),

    /**
     * Link between a governance engine and one of its services.
     */
    SUPPORTED_GOVERNANCE_SERVICE_RELATIONSHIP("2726df0e-4f3a-44e1-8433-4ca5301457fd",
                                              "SupportedGovernanceService",
                                              OpenMetadataWikiPages.MODEL_0461_GOVERNANCE_ENGINES,
                                              "346ca38f-287d-401f-bbe9-375ecd2b938f",
                                              "Link between a governance engine and one of its services.",
                                              SupportedGovernanceServiceProperties.class,
                                              OpenMetadataRelationshipPurpose.MEMBERSHIP),

    /* Model 0462 Governance Action Processes */

    /**
     * Technical control expressed as one or more actions.
     */
    GOVERNANCE_ACTION("b68b5d9d-6b79-4f3a-887f-ec0f81c54aea",
                      "GovernanceAction",
                      OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                      "2e184032-436b-48ff-b5a2-93cc1bec250b",
                      "Technical control expressed as one or more actions.",
                      GovernanceActionProperties.class),

    /**
     * A process implemented by chained engine actions that call governance services.
     */
    GOVERNANCE_ACTION_PROCESS("4d3a2b8d-9e2e-4832-b338-21c74e45b238",
                              "GovernanceActionProcess",
                              OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                              "839f6d58-5804-4d22-a7eb-7594fefc98d6",
                              "A process implemented by chained engine actions that call governance services.",
                              GovernanceActionProcessProperties.class),

    /**
     * A governance action process that drives an analytical engine.
     */
    ANALYTICAL_ACTION_PROCESS("eeadc662-4dc8-4954-ac42-8b84b298ccf7",
                              "AnalyticalActionProcess",
                              OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                              "4da68d78-0028-498c-b6ea-557481a044bc",
                              "A governance action process that is used to drive an analytical engine to produce a report or other output.",
                              AnalyticalActionProcessProperties.class),

    /**
     * A governance action process that catalogs metadata from an external source.
     */
    CATALOGUING_ACTION_PROCESS("d2bc1437-26da-49a5-9eab-1b0984b911bd",
                               "CataloguingActionProcess",
                               OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                               "cb0e7ee1-f409-4e4c-897e-ce1607018535",
                               "A governance action process that is used to extract metadata from an external source and catalog it in the open metadata repository.",
                               CataloguingActionProcessProperties.class),

    /**
     * A governance action process that explores a digital resource.
     */
    EXPLORING_ACTION_PROCESS("d50102d3-05b4-48f1-8441-a995dfa31c5c",
                             "ExploringActionProcess",
                             OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                             "063005b5-ef49-433c-9ad1-e8d590dd91f6",
                             "A governance action process that is used to explore a digital resource to understand an overview of its content and context.",
                             ExploringActionProcessProperties.class),

    /**
     * A governance action process that provisions a digital resource.
     */
    PROVISIONING_ACTION_PROCESS("c010a7df-ac08-4ad6-ac86-c9292fae2961",
                                "ProvisioningActionProcess",
                                OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                                "dfb1c8ea-e7ac-4720-8a39-1c111ff47845",
                                "A governance action process that is used to provision a digital resource to a target environment.",
                                ProvisioningActionProcessProperties.class),

    /**
     * A governance action process that surveys a digital resource.
     */
    SURVEYING_ACTION_PROCESS("b84b118e-7ca9-496c-9d4f-74b3a9630fad",
                             "SurveyingActionProcess",
                             OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                             "71b48b95-de28-4986-be9e-e33bdf4a4637",
                             "A governance action process that is used to survey a digital resource to deeply understand its content and context.",
                             SurveyingActionProcessProperties.class),

    /**
     * A governance action process that deletes metadata elements.
     */
    DELETING_ACTION_PROCESS("c4b4d207-70be-4fd0-b78e-a84d5bf58391",
                            "DeletingActionProcess",
                            OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                            "49dfe212-e862-4ef2-9971-a6400f7f7a77",
                            "A governance action process that is used to delete requested metadata elements.",
                            DeletingActionProcessProperties.class),

    /**
     * A governance action process that creates a subscription.
     */
    SUBSCRIBING_ACTION_PROCESS("d3847402-c3ad-493e-946a-506205b765f8",
                               "SubscribingActionProcess",
                               OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                               "2771d39d-1b12-448d-b5ab-0adf8b078322",
                               "A governance action process that is used to create a subscription to a digital resource.",
                               SubscribingActionProcessProperties.class),

    /**
     * A description of a call to a governance engine that acts as a template when creating the appropriate engine action instance.
     */
    GOVERNANCE_ACTION_TYPE("92e20083-0393-40c0-a95b-090724a91ddc",
                           "GovernanceActionType",
                           OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                           "b74fe70f-e59c-4703-a1a6-4ef0a28cd829",
                           "A description of a call to a governance engine that acts as a template when creating the appropriate engine action instance.",
                           GovernanceActionTypeProperties.class),

    /**
     * A description of a call to perform a step in a governance action process. This acts as a template when creating the appropriate engine action instance.
     */
    GOVERNANCE_ACTION_PROCESS_STEP("7ae66fcc-09be-4d16-b39f-b5e299473586",
                                   "GovernanceActionProcessStep",
                                   OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                                   "fa551b44-7929-4a2e-9008-4fc89df4c851",
                                   "A description of a call to perform a step in a governance action process.  This acts as a template when creating the appropriate engine action instance.",
                                   GovernanceActionProcessStepProperties.class),

    /**
     * A link between a governance action process and its first process step.
     */
    GOVERNANCE_ACTION_PROCESS_FLOW_RELATIONSHIP("5f6ddee5-31ea-4d4f-9c3f-00ad2fcb2aa0",
                                                "GovernanceActionProcessFlow",
                                                OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                                                "89c8634e-7401-4bb3-87b5-93889278d0d7",
                                                "A link between a governance action process and its first process step.",
                                                GovernanceActionProcessFlowProperties.class,
                                                OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Link between two process steps in a governance action process flow.
     */
    NEXT_GOVERNANCE_ACTION_PROCESS_STEP_RELATIONSHIP("d9567840-9904-43a5-990b-4585c0446e00",
                                                     "NextGovernanceActionProcessStep",
                                                     OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                                                     "ed6a2f15-3c93-4742-943b-3c0ca1fb446a",
                                                     "Link between two process steps in a governance action process flow.",
                                                     NextGovernanceActionProcessStepProperties.class,
                                                     OpenMetadataRelationshipPurpose.ACTION),

    /**
     * Link between a governance action type, or process step, and the governance engine that will execute it.
     */
    GOVERNANCE_ACTION_EXECUTOR_RELATIONSHIP("f672245f-35b5-4ca7-b645-014cf61d5b75",
                                            "GovernanceActionExecutor",
                                            OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                                            "1c514213-bcd0-4c99-9ff7-b3f91c684501",
                                            "Link between a governance action type, or process step, and the governance engine that will execute it.",
                                            GovernanceActionExecutorProperties.class,
                                            OpenMetadataRelationshipPurpose.ACTION),

    /**
     * The element(s) that form the initial list of targets for action that are passed to the engine action as part of a request to run this governance action.  Additional targets for action can be supplied by the caller.
     */
    TARGET_FOR_GOVERNANCE_ACTION_RELATIONSHIP("059ed11f-f8dd-45cc-991e-2cf9ad3be4a7",
                                              "TargetForGovernanceAction",
                                              OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                                              "433f34f5-572e-44cf-888d-653bed1bce54",
                                              "The element(s) that form the initial list of targets for action that are passed to the engine action as part of a request to run this governance action.  Additional targets for action can be supplied by the caller.",
                                              TargetForGovernanceActionProperties.class,
                                              OpenMetadataRelationshipPurpose.ACTION),

    /**
     * Represents a single run of a governance action process.  It is linked to the parent governance action process using the GovernedBy relationship.
     */
    GOVERNANCE_ACTION_PROCESS_INSTANCE("206a6e44-ffe7-408b-8e59-79842d362776",
                                       "GovernanceActionProcessInstance",
                                       OpenMetadataWikiPages.MODEL_0462_GOVERNANCE_ACTION_PROCESSES,
                                       "6fcfbc4c-f08d-4946-a311-e76237fa1263",
                                       "Represents a single run of a governance action process.  It is linked to the parent governance action process using the GovernedBy relationship.",
                                       GovernanceActionProcessInstanceProperties.class),

    /* Model 0463 Engine Actions */

    /**
     * An engine action that has been created to support the active governance of the open metadata ecosystem and/or digital landscape.
     */
    ENGINE_ACTION("c976d88a-2b11-4b40-b972-c38d41bfc6be",
                  "EngineAction",
                  OpenMetadataWikiPages.MODEL_0463_ENGINE_ACTIONS,
                  "c002430c-ca96-4680-b930-1fc258747c39",
                  "An engine action that has been created to support the active governance of the open metadata ecosystem and/or digital landscape.",
                  EngineActionProperties.class),

    /* Model 0464 Dynamic Integration Groups */

    /**
     * A collection of integration connectors to run together.
     */
    INTEGRATION_GROUP("4d7c43ec-983b-40e4-af78-6fb66c4f5136",
                      "IntegrationGroup",
                      OpenMetadataWikiPages.MODEL_0464_INTEGRATION_GROUPS,
                      "1c5e6f3c-96ff-4e3d-876d-26c8905add7b",
                      "A collection of integration connectors to run together.",
                      IntegrationGroupProperties.class),

    /**
     * A definition to control the execution of an integration connector.
     */
    INTEGRATION_CONNECTOR("759da11b-ebb6-4382-bdc9-72adc7c922db",
                          "IntegrationConnector",
                          OpenMetadataWikiPages.MODEL_0464_INTEGRATION_GROUPS,
                          "fe907752-40e5-4bbc-9984-5a363bfd0241",
                          "A definition to control the execution of an integration connector.",
                          IntegrationConnectorProperties.class),

    /**
     * A link between an integration group and an integration connector that is part of the group.
     */
    REGISTERED_INTEGRATION_CONNECTOR_RELATIONSHIP("7528bcd4-ae4c-47d0-a33f-4aeebbaa92c2",
                                                  "RegisteredIntegrationConnector",
                                                  OpenMetadataWikiPages.MODEL_0464_INTEGRATION_GROUPS,
                                                  "8abc960c-af48-4e4e-91ae-df43481b8bb0",
                                                  "A link between an integration group and an integration connector that is part of the group.",
                                                  RegisteredIntegrationConnectorProperties.class,
                                                  OpenMetadataRelationshipPurpose.MEMBERSHIP),

    /**
     * Identifies an element that an integration connector is to work with.
     */
    CATALOG_TARGET_RELATIONSHIP("bc5a5eb1-881b-4055-aa2c-78f314282ac2",
                                "CatalogTarget",
                                OpenMetadataWikiPages.MODEL_0464_INTEGRATION_GROUPS,
                                "0e976ec0-1a01-49a4-85f2-49b96b4203df",
                                "Identifies an element that an integration connector is to work with.",
                                CatalogTargetProperties.class,
                                OpenMetadataRelationshipPurpose.ACTION),

    /* Model 0465 Duplicate Processing */

    /**
     * Defines that duplicate resolution processing is required.
     */
    KNOWN_DUPLICATE_CLASSIFICATION("e55062b2-907f-44bd-9831-255642285731",
                                   "KnownDuplicate",
                                   OpenMetadataWikiPages.MODEL_0465_DUPLICATE_PROCESSING,
                                   "f415574b-8083-44ae-b349-46111f0a8b27",
                                   "Defines that duplicate resolution processing is required.",
                                   KnownDuplicateProperties.class,
                                   OpenMetadataClassificationPurpose.MANAGEMENT),

    /**
     * Link between detected duplicate entities.
     */
    PEER_DUPLICATE_LINK("a94b2929-9e62-4b12-98ab-8ac45691e5bd",
                        "PeerDuplicateLink",
                        OpenMetadataWikiPages.MODEL_0465_DUPLICATE_PROCESSING,
                        "6347bfe3-38f5-458b-bf58-5628b0cf4677",
                        "Link between detected duplicate entities.",
                        PeerDuplicateLinkProperties.class,
                        OpenMetadataRelationshipPurpose.PEER),

    /**
     * An element that has be formed by combining the properties, classifications, and relationships from multiple duplicate entities.
     */
    CONSOLIDATED_DUPLICATE_CLASSIFICATION("e40e80d7-5a29-482c-9a88-0dc7251f08de",
                                          "ConsolidatedDuplicate",
                                          OpenMetadataWikiPages.MODEL_0465_DUPLICATE_PROCESSING,
                                          "d4aa1713-46db-4a37-90c2-d443cca67b56",
                                          "An element that has be formed by combining the properties, classifications, and relationships from multiple duplicate entities.",
                                          ConsolidatedDuplicateProperties.class,
                                          OpenMetadataClassificationPurpose.MANAGEMENT),

    /**
     * Link between a detected duplicate entity and an entity that contains the combined values of this entity and its other duplicates.
     */
    CONSOLIDATED_DUPLICATE_LINK("a1fabffd-d6ec-4b2d-bfe4-646f27c07c82",
                                "ConsolidatedDuplicateLink",
                                OpenMetadataWikiPages.MODEL_0465_DUPLICATE_PROCESSING,
                                "31141b33-46aa-4ee1-8d1e-15f19c562875",
                                "Link between a detected duplicate entity and an entity that contains the combined values of this entity and its other duplicates.",
                                ConsolidatedDuplicateLinkProperties.class,
                                OpenMetadataRelationshipPurpose.ASSOCIATION),

    /* Model 0470 Incident Reporting */

    /**
     * A description of an adverse situation or activity.
     */
    INCIDENT_REPORT("072f252b-dea7-4b88-bb2e-8f741c9ca7f6e",
                    "IncidentReport",
                    OpenMetadataWikiPages.MODEL_0470_INCIDENT_REPORTING,
                    "5cbce410-6f34-4744-8cbb-b0b4b1636815",
                    "A description of an adverse situation or activity.",
                    IncidentReportProperties.class),

    /**
     * Link between an impacted referenceable and an incident report.
     */
    IMPACTED_RESOURCE_RELATIONSHIP("0908e153-e0fd-499c-8a30-5ea8b81395cd",
                                   "ImpactedResource",
                                   OpenMetadataWikiPages.MODEL_0470_INCIDENT_REPORTING,
                                   "5bab8c09-1a03-4706-9e59-fd7ac5083a1a",
                                   "Link between an impacted referenceable and an incident report.",
                                   ImpactedResourceProperties.class,
                                   OpenMetadataRelationshipPurpose.ACTIVITY),

    /* Model 0475 Context Events */

    /**
     * A description of an event that impacts users, data, services, etcetera.  It is used to describe what was happening during a named time period.
     */
    CONTEXT_EVENT("63d2e056-2f39-40ad-b13b-fe5d8a82d6c6",
                  "ContextEvent",
                  OpenMetadataWikiPages.MODEL_0475_CONTEXT_EVENTS,
                  "a4d2329e-3fa0-4165-a784-e9fcc32e646f",
                  "A description of an event that impacts users, data, services, etcetera.  It is used to describe what was happening during a named time period.",
                  ContextEventProperties.class),

    /**
     * Link to evidence that the context event has occurred, started or is expected can appear as alerts/notification or incidents that people have raised.
     */
    CONTEXT_EVENT_EVIDENCE_RELATIONSHIP("410ab118-a880-4b6a-950d-dada0363c50e",
                                        "ContextEventEvidence",
                                        OpenMetadataWikiPages.MODEL_0475_CONTEXT_EVENTS,
                                        "8a52bd3a-172e-46db-b362-038e4ff0edbf",
                                        "Link to evidence that the context event has occurred, started or is expected can appear as alerts/notification or incidents that people have raised.",
                                        ContextEventEvidenceProperties.class,
                                        OpenMetadataRelationshipPurpose.ACTIVITY),

    /**
     * Link between a parent context event and its children.
     */
    DEPENDENT_CONTEXT_EVENT_RELATIONSHIP("3ad9d182-f0d5-4216-abe3-8dd641d0e37b",
                                         "DependentContextEvent",
                                         OpenMetadataWikiPages.MODEL_0475_CONTEXT_EVENTS,
                                         "20aa9631-0ea3-4692-b464-a214495ecfd9",
                                         "Link between a parent context event and its children.",
                                         DependentContextEventProperties.class,
                                         OpenMetadataRelationshipPurpose.MEMBERSHIP),

    /**
     * Link between context events that are impacting one another in some way.
     */
    RELATED_CONTEXT_EVENT_RELATIONSHIP("a94db527-7e1c-4f45-914e-a49dc009a305",
                                       "RelatedContextEvent",
                                       OpenMetadataWikiPages.MODEL_0475_CONTEXT_EVENTS,
                                       "f54937ff-7062-47d9-be68-a030461d7eaa",
                                       "Link between context events that are impacting one another in some way.",
                                       RelatedContextEventProperties.class,
                                       OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Defines a collection of related context events.
     */
    CONTEXT_EVENT_COLLECTION("a4f037c6-abad-4957-bd3d-1adb3279f274",
                             "ContextEventCollection",
                             OpenMetadataWikiPages.MODEL_0475_CONTEXT_EVENTS,
                             "61a8ff8a-9425-4aaf-bea9-9ac5129d9be1",
                             "Defines a collection of related context events.",
                             ContextEventCollectionProperties.class),

    /**
     * Links a ContextEvent entity to Referenceable entities that describe resources that are impacted by the event.
     */
    CONTEXT_EVENT_IMPACT_RELATIONSHIP("335f421f-357a-41dd-a365-1c0aa1226ed9",
                                      "ContextEventImpact",
                                      OpenMetadataWikiPages.MODEL_0475_CONTEXT_EVENTS,
                                      "006f5649-b20e-4de2-a2f6-a8fc061d8285",
                                      "Links a ContextEvent entity to Referenceable entities that describe resources that are impacted by the event.",
                                      ContextEventImpactProperties.class,
                                      OpenMetadataRelationshipPurpose.ACTIVITY),

    /**
     * Associates a ContextEvent to a Referenceable (typically and Asset or DigitalProduct) whose data is effected by the event.
     */
    CONTEXT_EVENT_FOR_TIMELINE_EFFECTS_RELATIONSHIP("f1f407cc-9047-487d-9ce3-aa892cf39711",
                                                    "ContextEventForTimelineEffects",
                                                    OpenMetadataWikiPages.MODEL_0475_CONTEXT_EVENTS,
                                                    "e13e03a3-4421-464c-829b-1aba11a119b9",
                                                    "Associates a ContextEvent to a Referenceable (typically and Asset or DigitalProduct) whose data is effected by the event.",
                                                    ContextEventForTimelineEffectsProperties.class,
                                                    OpenMetadataRelationshipPurpose.ACTIVITY),

    /* Model 0481 Licenses */

    /**
     * Link between a resource description and its license.
     */
    LICENSE_RELATIONSHIP("35e53b7f-2312-4d66-ae90-2d4cb47901ee",
                         "License",
                         OpenMetadataWikiPages.MODEL_0481_LICENSES,
                         "84ff8464-aa51-4a64-8422-5439a34b9908",
                         "Link between a resource description and its license.",
                         LicenseProperties.class,
                         OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0482 Certifications */

    /**
     * An awarded certification of a specific type.
     */
    CERTIFICATION_RELATIONSHIP("390559eb-6a0c-4dd7-bc95-b9074caffa7f",
                               "Certification",
                               OpenMetadataWikiPages.MODEL_0482_CERTIFICATIONS,
                               "23fb4a8e-b86a-40be-86c9-f68ae0e37f24",
                               "An awarded certification of a specific type.",
                               CertificationProperties.class,
                               OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * Identifies a certification required by a regulation.
     */
    REGULATION_CERTIFICATION_TYPE("be12ff15-0721-4a7e-8c98-334eaa884bdf",
                                  "RegulationCertificationType",
                                  OpenMetadataWikiPages.MODEL_0482_CERTIFICATIONS,
                                  "c7fb5690-b8c8-4db2-8f18-c441c77fb014",
                                  "Identifies a certification required by a regulation.",
                                  RegulationCertificationTypeProperties.class,
                                  OpenMetadataRelationshipPurpose.DEFINITION),

    /* Model 0485 Data Processing Purposes */

    /**
     * A detailed description of the effect of some data processing.
     */
    DATA_PROCESSING_DESCRIPTION("685f91fb-c74b-437b-a9b6-c5e557c6d3b2",
                                "DataProcessingDescription",
                                OpenMetadataWikiPages.MODEL_0485_DATA_PROCESSING_PURPOSES,
                                "3c1d6681-5ef6-404a-8876-4ad6d9b48e37",
                                "A detailed description of the effect of some data processing.",
                                DataProcessingDescriptionProperties.class),

    /**
     * Expected outcome, service or value from processing.
     */
    DATA_PROCESSING_PURPOSE("9062df4c-9f4a-4012-a67a-968d7a3f4bcf",
                            "DataProcessingPurpose",
                            OpenMetadataWikiPages.MODEL_0485_DATA_PROCESSING_PURPOSES,
                            "596481bd-0771-406b-8dd2-bac9487bf565",
                            "Expected outcome, service or value from processing.",
                            DataProcessingPurposeProperties.class),

    /**
     * Description of the processing on a single target item.
     */
    DATA_PROCESSING_ACTION("7f53928f-9148-4710-ad37-47633f33cb08",
                           "DataProcessingAction",
                           OpenMetadataWikiPages.MODEL_0485_DATA_PROCESSING_PURPOSES,
                           "85954b5a-ef3e-4bf7-94a6-ce7a24153ef6",
                           "Description of the processing on a single target item.",
                           DataProcessingActionProperties.class),

    /**
     * Relationship relates data processing descriptions with purposes (outcomes).
     */
    PERMITTED_PROCESSING_RELATIONSHIP("b472a2ec-f419-4d3f-86fb-e9d97365f961",
                                      "PermittedProcessing",
                                      OpenMetadataWikiPages.MODEL_0485_DATA_PROCESSING_PURPOSES,
                                      "0cf13128-42c3-4d22-a3c6-c3ab70f7ae43",
                                      "Relationship relates data processing descriptions with purposes (outcomes).",
                                      PermittedProcessingProperties.class,
                                      OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Relationship identifying the purposes that processes/people have permission to process data for.
     */
    APPROVED_PURPOSE_RELATIONSHIP("33ec3aaa-dfb6-4f58-8d5d-c42d077be1b3",
                                  "ApprovedPurpose",
                                  OpenMetadataWikiPages.MODEL_0485_DATA_PROCESSING_PURPOSES,
                                  "f39090c4-c4bb-4594-8a9d-e9d43f3bdb1a",
                                  "Relationship identifying the purposes that processes/people have permission to process data for.",
                                  ApprovedPurposeProperties.class,
                                  OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * Relationship identifying the individual actions in a data processing description.
     */
    DETAILED_PROCESSING_ACTION_RELATIONSHIP("0ac0e793-6727-45d2-9403-06bd19d9ce2e",
                                            "DetailedProcessingAction",
                                            OpenMetadataWikiPages.MODEL_0485_DATA_PROCESSING_PURPOSES,
                                            "11d4a348-15ab-4520-b5cc-ddfe9c88559d",
                                            "Relationship identifying the individual actions in a data processing description.",
                                            DetailedProcessingActionProperties.class,
                                            OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Relationship identifying the processing being performed by processes or people.
     */
    DATA_PROCESSING_SPECIFICATION_RELATIONSHIP("1dfdec0f-f206-4db7-bac8-ec344205fb3c",
                                               "DataProcessingSpecification",
                                               OpenMetadataWikiPages.MODEL_0485_DATA_PROCESSING_PURPOSES,
                                               "21ba7de7-62ff-442c-aa97-84b8ac4d6291",
                                               "Relationship identifying the processing being performed by processes or people.",
                                               DataProcessingSpecificationProperties.class,
                                               OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * Relationship identifying the actions being performed on data.
     */
    DATA_PROCESSING_TARGET_RELATIONSHIP("6ad18aa4-f5fc-47e7-99e1-80acfc536c9a",
                                        "DataProcessingTarget",
                                        OpenMetadataWikiPages.MODEL_0485_DATA_PROCESSING_PURPOSES,
                                        "bb2dfb94-fa8e-4e01-83a2-8a8558fa8515",
                                        "Relationship identifying the actions being performed on data.",
                                        DataProcessingTargetProperties.class,
                                        OpenMetadataRelationshipPurpose.ASSOCIATION),

    /* Model 0501 Schema Elements */

    /**
     * An element that is part of a schema definition.
     */
    SCHEMA_ELEMENT("718d4244-8559-49ed-ad5a-10e5c305a656",
                   "SchemaElement",
                   OpenMetadataWikiPages.MODEL_0501_SCHEMA_ELEMENTS,
                   "e134ce59-0252-4876-b6cd-196a56713deb",
                   "An element that is part of a schema definition.",
                   SchemaElementProperties.class),

    /**
     * A specific type description.
     */
    SCHEMA_TYPE("5bd4a3e7-d22d-4a3d-a115-066ee8e0754f",
                "SchemaType",
                OpenMetadataWikiPages.MODEL_0501_SCHEMA_ELEMENTS,
                "e1eaec90-41e9-4816-802d-3069663790f5",
                "A specific type description.",
                SchemaTypeProperties.class),

    /**
     * A fixed simple value.
     */
    LITERAL_SCHEMA_TYPE("520ebb91-c4eb-4d46-a3b1-974875cdcf0d",
                        "LiteralSchemaType",
                        OpenMetadataWikiPages.MODEL_0501_SCHEMA_ELEMENTS,
                        "61686e00-ed01-4462-a665-151d20340946",
                        "A fixed simple value.",
                        LiteralSchemaTypeProperties.class),

    /**
     * A single valued data item.
     */
    SIMPLE_SCHEMA_TYPE("b5ec6e07-6419-4225-9dc4-fb55aba255c6",
                       "SimpleSchemaType",
                       OpenMetadataWikiPages.MODEL_0501_SCHEMA_ELEMENTS,
                       "571cf586-6d31-4b69-ba3f-22f6db250765",
                       "A single valued data item.",
                       SimpleSchemaTypeProperties.class),

    /**
     * A specific primitive type.
     */
    PRIMITIVE_SCHEMA_TYPE("f0f75fba-9136-4082-8352-0ad74f3c36ed",
                          "PrimitiveSchemaType",
                          OpenMetadataWikiPages.MODEL_0501_SCHEMA_ELEMENTS,
                          "ed8d01c9-d413-4fb1-affd-56d1fa523558",
                          "A specific primitive type.",
                          PrimitiveSchemaTypeProperties.class),

    /**
     * A single valued type with a fixed list of valid values.
     */
    ENUM_SCHEMA_TYPE("24b092ac-42e9-43dc-aeca-eb034ce307d9",
                     "EnumSchemaType",
                     OpenMetadataWikiPages.MODEL_0501_SCHEMA_ELEMENTS,
                     "794b3c89-a2ab-49ea-b77f-14c491518cfa",
                     "A single valued type with a fixed list of valid values.",
                     EnumSchemaTypeProperties.class),

    /**
     * A list of alternative schema types for attribute.
     */
    SCHEMA_TYPE_CHOICE("5caf954a-3e33-4cbd-b17d-8b8613bd2db8",
                       "SchemaTypeChoice",
                       OpenMetadataWikiPages.MODEL_0501_SCHEMA_ELEMENTS,
                       "72cfe678-3160-4ed6-9f90-e04ced0aa98f",
                       "A list of alternative schema types for attribute.",
                       SchemaTypeChoiceProperties.class),

    /**
     * The list of alternative schema types.
     */
    SCHEMA_TYPE_OPTION_RELATIONSHIP("eb4f1f98-c649-4560-8a46-da17c02764a9",
                                    "SchemaTypeOption",
                                    OpenMetadataWikiPages.MODEL_0501_SCHEMA_ELEMENTS,
                                    "e3a332ff-cbf2-4d2b-bb74-cb04b002690d",
                                    "The list of alternative schema types.",
                                    SchemaTypeOptionProperties.class,
                                    OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * A schema type that has a list of attributes, typically of different types.
     */
    STRUCT_SCHEMA_TYPE("a13b409f-fd67-4506-8d94-14dfafd250a4",
                       "StructSchemaType",
                       OpenMetadataWikiPages.MODEL_0501_SCHEMA_ELEMENTS,
                       "26d86816-e8b0-4a17-9250-fed94f47ea5b",
                       "A schema type that has a list of attributes, typically of different types.",
                       StructSchemaTypeProperties.class),

    /* Model 0503 Asset Schema */

    /**
     * The structure of the data stored in a digital resource described by the attached asset/port.
     */
    SCHEMA_RELATIONSHIP("815b004d-73c6-4728-9dd9-536f4fe803cd",
                        "Schema",
                        OpenMetadataWikiPages.MODEL_0503_ASSET_SCHEMA,
                        "ea278feb-8073-49a3-8acf-006124ef0959",
                        "The structure of the data stored in a digital resource described by the attached asset or port.",
                        SchemaProperties.class,
                        OpenMetadataRelationshipPurpose.STRUCTURAL),

    /* Model 0504 Implementation Snippets */

    /**
     * A concrete implementation example for a schema element.
     */
    IMPLEMENTATION_SNIPPET("49990755-2faa-4a62-a1f3-9124b9c73df4",
                           "ImplementationSnippet",
                           OpenMetadataWikiPages.MODEL_0504_SNIPPETS,
                           "1c085070-8d26-4488-b973-f46a4c49498d",
                           "A concrete implementation example for a schema element.",
                           ImplementationSnippetProperties.class),

    /* Model 0505 Schema Attributes */

    /**
     * A schema type that has a complex structure of nested attributes and types.
     */
    COMPLEX_SCHEMA_TYPE("786a6199-0ce8-47bf-b006-9ace1c5510e4",
                        "ComplexSchemaType",
                        OpenMetadataWikiPages.MODEL_0505_SCHEMA_ATTRIBUTES,
                        "d4d92678-4b22-410b-8563-5d2b0d107c6b",
                        "A schema type that has a complex structure of nested attributes and types.",
                        ComplexSchemaTypeProperties.class),

    /**
     * Link between a complex schema type and its attributes.
     */
    ATTRIBUTE_FOR_SCHEMA_RELATIONSHIP("86b176a2-015c-44a6-8106-54d5d69ba661",
                                      "AttributeForSchema",
                                      OpenMetadataWikiPages.MODEL_0505_SCHEMA_ATTRIBUTES,
                                      "40ed8943-c33f-4d55-912c-4bc0b97cb509",
                                      "Link between a complex schema type and its attributes.",
                                      AttributeForSchemaProperties.class,
                                      OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * A schema element that nests another schema type in its parent.
     */
    SCHEMA_ATTRIBUTE("1a5e159b-913a-43b1-95fe-04433b25fca9",
                     "SchemaAttribute",
                     OpenMetadataWikiPages.MODEL_0505_SCHEMA_ATTRIBUTES,
                     "473366bc-c474-439d-b7c8-8a36af5a523b",
                     "A schema element that nests another schema type in its parent.",
                     SchemaAttributeProperties.class),

    /**
     * Type information embedded within an attribute.
     */
    TYPE_EMBEDDED_ATTRIBUTE_CLASSIFICATION("e2bb76bb-774a-43ff-9045-3a05f663d5d9",
                                           "TypeEmbeddedAttribute",
                                           OpenMetadataWikiPages.MODEL_0505_SCHEMA_ATTRIBUTES,
                                           "b7daca27-d524-4f04-9c01-788a1306a651",
                                           "Type information embedded within an attribute.",
                                           TypeEmbeddedAttributeProperties.class,
                                           OpenMetadataClassificationPurpose.DESCRIPTIVE),

    /**
     * The direct parent-child relationship between attributes with an embedded type.
     */
    NESTED_SCHEMA_ATTRIBUTE_RELATIONSHIP("0ffb9d87-7074-45da-a9b0-ae0859611133",
                                         "NestedSchemaAttribute",
                                         OpenMetadataWikiPages.MODEL_0505_SCHEMA_ATTRIBUTES,
                                         "31b00f9b-a5c8-4408-800a-e7238e663a37",
                                         "The direct parent-child relationship between attributes with an embedded type.",
                                         NestedSchemaAttributeProperties.class,
                                         OpenMetadataRelationshipPurpose.STRUCTURAL),

    /* Model 0507 External Schema Type */

    /**
     * The schema type is defined using an external schema.
     */
    EXTERNAL_SCHEMA_TYPE("78de00ea-3d69-47ff-a6d6-767587526624",
                         "ExternalSchemaType",
                         OpenMetadataWikiPages.MODEL_0507_EXTERNAL_SCHEMA_TYPE,
                         "63e90343-b22a-4b10-b311-a936d0b419a3",
                         "The schema type is defined using an external schema.",
                         ExternalSchemaTypeProperties.class),

    /**
     * Links to a reusable schema type that is external to this schema.
     */
    LINKED_EXTERNAL_SCHEMA_TYPE_RELATIONSHIP("9a5d78c2-1716-4783-bfc6-c300a9e2d092",
                                             "LinkedExternalSchemaType",
                                             OpenMetadataWikiPages.MODEL_0507_EXTERNAL_SCHEMA_TYPE,
                                             "a3e17d0f-ec0d-40ff-9d60-12cb48b240b9",
                                             "Links to a reusable schema type that is external to this schema.",
                                             LinkedExternalSchemaTypeProperties.class,
                                             OpenMetadataRelationshipPurpose.STRUCTURAL),

    /* Model 0511 Map Schema Elements */

    /**
     * A schema type for a map between a key and value.
     */
    MAP_SCHEMA_TYPE("bd4c85d0-d471-4cd2-a193-33b0387a19fd",
                    "MapSchemaType",
                    OpenMetadataWikiPages.MODEL_0511_MAP_SCHEMA_TYPE,
                    "9012cd30-4164-49a8-9faa-fa5affd2965b",
                    "A schema type for a map between a key and value.",
                    MapSchemaTypeProperties.class),

    /**
     * Defines the type of the key for a map schema type.
     */
    MAP_FROM_ELEMENT_TYPE_RELATIONSHIP("6189d444-2da4-4cd7-9332-e48a1c340b44",
                                       "MapFromElementType",
                                       OpenMetadataWikiPages.MODEL_0511_MAP_SCHEMA_TYPE,
                                       "3df5b152-d786-4fb6-8e74-3be9448f44ac",
                                       "Defines the type of the key for a map schema type.",
                                       MapFromElementTypeProperties.class,
                                       OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Defines the type of value for a map schema type.
     */
    MAP_TO_ELEMENT_TYPE_RELATIONSHIP("8b9856b3-451e-45fc-afc7-fddefd81a73a",
                                     "MapToElementType",
                                     OpenMetadataWikiPages.MODEL_0511_MAP_SCHEMA_TYPE,
                                     "edb0b0fc-6acb-408a-8a3a-24ce0f6dc6a0",
                                     "Defines the type of value for a map schema type.",
                                     MapToElementTypeProperties.class,
                                     OpenMetadataRelationshipPurpose.STRUCTURAL),

    /* Model 0512 Derived Schema Elements */

    /**
     * A field within a schema that is calculated via the formula and query targets rather than stored.
     */
    CALCULATED_VALUE_CLASSIFICATION("4814bec8-482d-463d-8376-160b0358e139",
                                    "CalculatedValue",
                                    OpenMetadataWikiPages.MODEL_0512_DERIVED_SCHEMA_TYPE,
                                    "2a55428f-2bfe-40bd-83dd-10eaae19a8f9",
                                    "A field within a schema that is calculated via the formula and query targets rather than stored.",
                                    CalculatedValueProperties.class,
                                    OpenMetadataClassificationPurpose.DESCRIPTIVE),

    /**
     * Details of how a derived schema element is calculated.
     */
    DERIVED_SCHEMA_TYPE_QUERY_TARGET_RELATIONSHIP("1c2622b7-ac21-413c-89e1-6f61f348cd19",
                                                  "DerivedSchemaTypeQueryTarget",
                                                  OpenMetadataWikiPages.MODEL_0512_DERIVED_SCHEMA_TYPE,
                                                  "ecf0f3e5-11ec-4eec-a61f-67ec888384ca",
                                                  "Details of how a derived schema element is calculated.",
                                                  DerivedSchemaTypeQueryTargetProperties.class,
                                                  OpenMetadataRelationshipPurpose.DESIGN_LINEAGE),

    /* Model 0520 Process Schemas */

    /**
     * Describes a type of data value that is used to initialize/configure an element such as a process.
     */
    SUPPORTED_VARIABLE_TYPE_RELATIONSHIP("42f759d2-99e2-4fcc-8a56-abc0a06fae6b",
                                         "SupportedVariableType",
                                         OpenMetadataWikiPages.MODEL_0520_PROCESS_SCHEMAS,
                                         "aea4198e-a30c-4b6e-9638-a953fa51d1f8",
                                         "Describes a type of data value that is used to initialize/configure an element such as a process.",
                                         SupportedVariableTypeProperties.class,
                                         OpenMetadataRelationshipPurpose.DEFINITION),

    /* Model 0530 Tabular Schemas */

    /**
     * The root of a complex schema - normally attaches to an asset or port.
     */
    ROOT_SCHEMA_TYPE("126962bf-dd26-4fcf-97d8-d0ad1fdd2d50",
                     "RootSchemaType",
                     OpenMetadataWikiPages.MODEL_0530_TABULAR_SCHEMAS,
                     "3e788ad5-4cad-4790-8744-0ad6674cb7b4",
                     "The root of a complex schema - normally attaches to an asset or port.",
                     RootSchemaTypeProperties.class),

    /**
     * A schema type for a table oriented data structure.
     */
    TABULAR_SCHEMA_TYPE("248975ec-8019-4b8a-9caf-084c8b724233",
                        "TabularSchemaType",
                        OpenMetadataWikiPages.MODEL_0530_TABULAR_SCHEMAS,
                        "62230df6-9d05-416d-9015-da428e5cd0e1",
                        "A schema type for a table oriented data structure.",
                        TabularSchemaTypeProperties.class),

    /**
     * A column attribute for a table oriented data structure.
     */
    TABULAR_COLUMN("d81a0425-4e9b-4f31-bc1c-e18c3566da10",
                   "TabularColumn",
                   OpenMetadataWikiPages.MODEL_0530_TABULAR_SCHEMAS,
                   "f1eae42e-50ff-44dc-8fd4-4954915fb09c",
                   "A column attribute for a table oriented data structure.",
                   TabularColumnProperties.class),

    /**
     * A column in a tabular file.
     */
    TABULAR_FILE_COLUMN("af6265e7-5f58-4a9c-9ae7-8d4284be62bd",
                        "TabularFileColumn",
                        OpenMetadataWikiPages.MODEL_0530_TABULAR_SCHEMAS,
                        "ebe8d246-9c59-415b-b920-ea251a02185f",
                        "A column in a tabular file.",
                        TabularFileColumnProperties.class),

    /* Model 0531 Document Schemas */

    /**
     * A schema type for a document.
     */
    DOCUMENT_SCHEMA_TYPE("33da99cd-8d04-490c-9457-c58908da7794",
                         "DocumentSchemaType",
                         OpenMetadataWikiPages.MODEL_0531_DOCUMENT_SCHEMAS,
                         "6db7db38-4622-479a-a35e-ef65818eaa7a",
                         "A schema type for a structured document.",
                         DocumentSchemaTypeProperties.class),

    /**
     * A schema attribute for a structured document.
     */
    DOCUMENT_SCHEMA_ATTRIBUTE("b5cefb7e-b198-485f-a1d7-8e661012499b",
                              "DocumentSchemaAttribute",
                              OpenMetadataWikiPages.MODEL_0531_DOCUMENT_SCHEMAS,
                              "41040ff7-1114-471a-948d-ea93fcf57773",
                              "A schema attribute for a structured document.",
                              DocumentSchemaAttributeProperties.class),

    /* Model 0532 Object Schemas */

    /**
     * A schema root for an object.
     */
    OBJECT_SCHEMA_TYPE("6920fda1-7c07-47c7-84f1-9fb044ae153e",
                       "ObjectSchemaType",
                       OpenMetadataWikiPages.MODEL_0532_OBJECT_SCHEMAS,
                       "9e4f83bed-5ff0-4665-9fea-9cf435a14698",
                       "A schema root for an object.",
                       ObjectSchemaTypeProperties.class),

    /**
     * An attribute in an object schema type.
     */
    OBJECT_ATTRIBUTE("ccb408c0-582e-4a3a-a926-7082d53bb669",
                     "ObjectAttribute",
                     OpenMetadataWikiPages.MODEL_0532_OBJECT_SCHEMAS,
                     "4c55dd4f-d28d-4074-b946-5776b966cc18",
                     "An attribute in an object schema type.",
                     ObjectAttributeProperties.class),

    /* Model 0533 Graph Schemas */

    /**
     * A schema type for a graph data structure.
     */
    GRAPH_SCHEMA_TYPE("983c5e72-801b-4e42-bc51-f109527f2317",
                      "GraphSchemaType",
                      OpenMetadataWikiPages.MODEL_0533_GRAPH_SCHEMAS,
                      "f5200884-ff02-4f25-bf3b-2f7ca24a074d",
                      "A schema type for a graph data structure.",
                      GraphSchemaTypeProperties.class),

    /**
     * A schema attribute for a node in a graph data structure.
     */
    GRAPH_VERTEX("1252ce12-540c-4724-ad70-f70940956de0",
                 "GraphVertex",
                 OpenMetadataWikiPages.MODEL_0533_GRAPH_SCHEMAS,
                 "f5a74d2d-7d8e-4e42-9187-7e10d0979256",
                 "A schema attribute for a node in a graph data structure.",
                 GraphVertexProperties.class),

    /**
     * A schema attribute for a relationship in graph data structure.
     */
    GRAPH_EDGE("d4104eb3-4f2d-4d83-aca7-e58dd8d5e0b1",
               "GraphEdge",
               OpenMetadataWikiPages.MODEL_0533_GRAPH_SCHEMAS,
               "b39112b8-e22d-4510-9420-1ef72f84b8e9",
               "A schema attribute for a relationship in graph data structure.",
               GraphEdgeProperties.class),

    /**
     * A link between a graph edge and a vertex.   Each edge should have two of these relationships.
     */
    GRAPH_EDGE_LINK_RELATIONSHIP("503b4221-71c8-4ba9-8f3d-6a035b27971c",
                                 "GraphEdgeLink",
                                 OpenMetadataWikiPages.MODEL_0533_GRAPH_SCHEMAS,
                                 "15c806cf-c51e-4ab8-991b-0bf45bd0a96a",
                                 "A link between a graph edge and a vertex.   Each edge should have two of these relationships.",
                                 GraphEdgeLinkProperties.class,
                                 OpenMetadataRelationshipPurpose.ASSOCIATION),

    /* Model 0534 Relational Schemas */

    /**
     * A schema type for a relational database.
     */
    RELATIONAL_DB_SCHEMA_TYPE_LIST("8104dc9c-31ed-40c9-b8de-d0e2e7d1f269",
                              "RelationalDBSchemaTypeList",
                              OpenMetadataWikiPages.MODEL_0534_RELATIONAL_SCHEMAS,
                              "fb32ce38-2aa0-4339-b5dd-e0fb6f8971ad",
                              "A schema type for a relational database.",
                              RelationalDBSchemaTypeListProperties.class),

    /**
     * A link between a relational database schema list for a relational database schema's schema type.
     */
    RELATIONAL_DB_SCHEMA("f0bbd2ef-9dbe-42b4-9797-a35d1bd59d1d",
                              "RelationalDBSchema",
                              OpenMetadataWikiPages.MODEL_0534_RELATIONAL_SCHEMAS,
                              "75494963-67b7-4288-a430-b71c9c40ef6e",
                              "A link between a relational database schema list for a relational database schema's schema type.",
                              RelationalDBSchemaProperties.class,
                         OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * A schema type for a relational database schema.
     */
    RELATIONAL_DB_SCHEMA_TYPE("f20f5f45-1afb-41c1-9a09-34d8812626a4",
                              "RelationalDBSchemaType",
                              OpenMetadataWikiPages.MODEL_0534_RELATIONAL_SCHEMAS,
                              "35e655b6-019d-411c-bd6b-a0a01f542d74",
                              "A schema type for a relational database schema.",
                              RelationalDBSchemaTypeProperties.class),

    /**
     * A table type for a relational database.
     */
    RELATIONAL_TABLE_TYPE("1321bcc0-dc6a-48ed-9ca6-0c6f934b0b98",
                          "RelationalTableType",
                          OpenMetadataWikiPages.MODEL_0534_RELATIONAL_SCHEMAS,
                          "079d4ea2-4441-403e-95fe-ffdc5c3350f5",
                          "A table type for a relational database.",
                          RelationalTableTypeProperties.class),

    /**
     * A table within a relational database schema type.
     */
    RELATIONAL_TABLE("ce7e72b8-396a-4013-8688-f9d973067425",
                     "RelationalTable",
                     OpenMetadataWikiPages.MODEL_0534_RELATIONAL_SCHEMAS,
                     "b4368f5d-2aec-4987-9592-9b28dba2da82",
                     "A table within a relational database schema type.",
                     RelationalTableProperties.class),

    /**
     * A column within a relational table.
     */
    RELATIONAL_COLUMN("aa8d5470-6dbc-4648-9e2f-045e5df9d2f9",
                      "RelationalColumn",
                      OpenMetadataWikiPages.MODEL_0534_RELATIONAL_SCHEMAS,
                      "59c6cdd5-cef0-40b0-9cef-2bce66df6268",
                      "A column within a relational table.",
                      RelationalColumnProperties.class),

    /**
     * A uniquely identifying relational column.
     */
    PRIMARY_KEY_CLASSIFICATION("b239d832-50bd-471b-b17a-15a335fc7f40",
                               "PrimaryKey",
                               OpenMetadataWikiPages.MODEL_0534_RELATIONAL_SCHEMAS,
                               "b3298706-52de-40d3-8c70-9f4ed2c55ffe",
                               "A uniquely identifying relational column.",
                               PrimaryKeyProperties.class,
                               OpenMetadataClassificationPurpose.DESCRIPTIVE),

    /**
     * The primary key for another column is stored in a relational column from another table to enable them to be joined.
     */
    FOREIGN_KEY_RELATIONSHIP("3cd4e0e7-fdbf-47a6-ae88-d4b3205e0c07",
                             "ForeignKey",
                             OpenMetadataWikiPages.MODEL_0534_RELATIONAL_SCHEMAS,
                             "1386c460-d28e-4c19-ba32-b61ba11c8038",
                             "The primary key for another column is stored in a relational column from another table to enable them to be joined.",
                             ForeignKeyProperties.class,
                             OpenMetadataRelationshipPurpose.ASSOCIATION),

    /* Model 0535 Event Schemas */

    /**
     * A collection of related event types.
     */
    EVENT_SET_COLLECTION("bead9aa4-214a-4596-8036-aa78395bbfb1",
                         "EventSet",
                         OpenMetadataWikiPages.MODEL_0535_EVENT_SCHEMAS,
                         "b1eeb73c-d7dd-4edb-b0fb-b0ffc1bc04ff",
                         "A collection of related event types.",
                         EventSetProperties.class),

    /**
     * A description of an event (message)
     */
    EVENT_TYPE("8bc88aba-d7e4-4334-957f-cfe8e8eadc32",
               "EventType",
               OpenMetadataWikiPages.MODEL_0535_EVENT_SCHEMAS,
               "a5d39be9-588f-41ec-b960-d00153c93146",
               "A description of an event (message)",
               EventTypeProperties.class),

    /**
     * A list of event types that flow on a topic.
     */
    EVENT_TYPE_LIST("77ccda3d-c4c6-464c-a424-4b2cb27ac06c",
                    "EventTypeList",
                    OpenMetadataWikiPages.MODEL_0535_EVENT_SCHEMAS,
                    "9467fd10-c15c-4f77-930e-1abce358c689",
                    "A list of event types that flow on a topic.",
                    EventTypeListProperties.class),

    /**
     * A data field in an event type.
     */
    EVENT_SCHEMA_ATTRIBUTE("5be4ee8f-4d0c-45cd-a411-22a468950342",
                           "EventSchemaAttribute",
                           OpenMetadataWikiPages.MODEL_0535_EVENT_SCHEMAS,
                           "2c666443-3bab-4651-ae14-e75ebe784bf1",
                           "A data field in an event type.",
                           EventSchemaAttributeProperties.class),

    /* Model 0536 API Schemas */

    /**
     * Description of an API.
     */
    API_SCHEMA_TYPE("b46cddb3-9864-4c5d-8a49-266b3fc95cb8",
                    "APISchemaType",
                    OpenMetadataWikiPages.MODEL_0536_API_SCHEMAS,
                    "d5d878cc-7ab1-4ae7-bc4b-e8bb7b241338",
                    "Description of an API.",
                    APISchemaTypeProperties.class),

    /**
     * Description of an API operation.
     */
    API_OPERATION("f1c0af19-2729-4fac-996e-a7badff3c21c",
                  "APIOperation",
                  OpenMetadataWikiPages.MODEL_0536_API_SCHEMAS,
                  "9c4c7d66-bb43-4da3-9b39-71e50e4ebf8e",
                  "Description of an API operation.",
                  APIOperationProperties.class),

    /**
     * A data value that is part of an API definition.
     */
    API_PARAMETER("10277b13-509c-480e-9829-bc16d0eafc53",
                  "APIParameter",
                  OpenMetadataWikiPages.MODEL_0536_API_SCHEMAS,
                  "abd1f9d3-1389-43d8-882e-ece7bea79265",
                  "A data value that is part of an API definition.",
                  APIParameterProperties.class),

    /**
     * A list of parameters for an API operation.
     */
    API_PARAMETER_LIST("ba167b12-969f-49d3-8bea-d04228d9a44b",
                       "APIParameterList",
                       OpenMetadataWikiPages.MODEL_0536_API_SCHEMAS,
                       "5af7494f-fe21-4ecb-9710-311d442a16af",
                       "A list of parameters for an API operation.",
                       APIParameterListProperties.class),

    /**
     * Link between an API and its operations.
     */
    API_OPERATIONS_RELATIONSHIP("03737169-ceb5-45f0-84f0-21c5929945af",
                                "APIOperations",
                                OpenMetadataWikiPages.MODEL_0536_API_SCHEMAS,
                                "93668e51-5e0f-4222-ae3b-bc374e1a4830",
                                "Link between an API and its operations.",
                                APIOperationsProperties.class,
                                OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Link between an API operation and its header.
     */
    API_HEADER_RELATIONSHIP("e8fb46d1-5f75-481b-aa66-f43ad44e2cc6",
                            "APIHeader",
                            OpenMetadataWikiPages.MODEL_0536_API_SCHEMAS,
                            "2cef3335-92c8-44f4-b7fa-9917c63e4e7a",
                            "Link between an API operation and its header.",
                            APIHeaderProperties.class,
                            OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Link between an API operation and its request structure.
     */
    API_REQUEST_RELATIONSHIP("4ab3b466-31bd-48ea-8aa2-75623476f2e2",
                             "APIRequest",
                             OpenMetadataWikiPages.MODEL_0536_API_SCHEMAS,
                             "4bba3fce-7e9b-4832-82d2-5e25b012742c",
                             "Link between an API operation and its request structure.",
                             APIRequestProperties.class,
                             OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Link between an API operation and its response structure.
     */
    API_RESPONSE_RELATIONSHIP("e8001de2-1bb1-442b-a66f-9addc3641eae",
                              "APIResponse",
                              OpenMetadataWikiPages.MODEL_0536_API_SCHEMAS,
                              "fce4bae7-4676-475e-988e-c376ace05068",
                              "Link between an API operation and its response structure.",
                              APIResponseProperties.class,
                              OpenMetadataRelationshipPurpose.STRUCTURAL),

    /* Model 0537 Display Schemas */

    /**
     * A structure describing data that is to be displayed.
     */
    DISPLAY_DATA_SCHEMA_TYPE("2f5796f5-3fac-4501-9d0d-207aa8620d16",
                             "DisplayDataSchemaType",
                             OpenMetadataWikiPages.MODEL_0537_DISPLAY_SCHEMAS,
                             "87506009-60b9-4eda-9f5d-3697191b27a1",
                             "A structure describing data that is to be displayed.",
                             DisplayDataSchemaTypeProperties.class),

    /**
     * A grouping of display data fields (and nested containers) for a report, form or similar data display asset.
     */
    DISPLAY_DATA_CONTAINER("f2a4ff99-1954-48c0-8081-92d1a4dfd910",
                           "DisplayDataContainer",
                           OpenMetadataWikiPages.MODEL_0537_DISPLAY_SCHEMAS,
                           "e8d17c1e-c354-4c5f-a82e-38c8330b4e5b",
                           "A grouping of display data fields (and nested containers) for a report, form or similar data display asset.",
                           DisplayDataContainerProperties.class),

    /**
     * A data display field.
     */
    DISPLAY_DATA_FIELD("46f9ea33-996e-4c62-a67d-803df75ef9d4",
                       "DisplayDataField",
                       OpenMetadataWikiPages.MODEL_0537_DISPLAY_SCHEMAS,
                       "052d7f6d-2ebd-43b9-9573-0677bb743ee3",
                       "A data display field.",
                       DisplayDataFieldProperties.class),

    /**
     * A structure describing data that being queried and formatted to support a user display or report.
     */
    QUERY_SCHEMA_TYPE("4d11bdbb-5d4a-488b-9f16-bf1e34d34dd9",
                      "QuerySchemaType",
                      OpenMetadataWikiPages.MODEL_0537_DISPLAY_SCHEMAS,
                      "ba7d043d-6a3f-48be-abd2-16f8e3ea5172",
                      "A structure describing data that being queried and formatted to support a user display or report.",
                      QuerySchemaTypeProperties.class),

    /**
     * A grouping of display data fields (and nested containers) for a query.
     */
    QUERY_DATA_CONTAINER("b55c2740-2d41-4433-a099-596c8e9b7bf6",
                         "QueryDataContainer",
                         OpenMetadataWikiPages.MODEL_0537_DISPLAY_SCHEMAS,
                         "4ac83b37-c556-446f-bebd-13c448a45d3e",
                         "A grouping of display data fields (and nested containers) for a query.",
                         QueryDataContainerProperties.class),

    /**
     * A data field that is returned by a query.
     */
    QUERY_DATA_FIELD("0eb92215-52b1-4fac-92e7-ff02ff385a68",
                     "QueryDataField",
                     OpenMetadataWikiPages.MODEL_0537_DISPLAY_SCHEMAS,
                     "adf6f8ea-d5df-463f-af6e-6744c93522e3",
                     "A data field that is returned by a query.",
                     QueryDataFieldProperties.class),

    /* Model 0538 Directory Schemas */

    /**
     * A schema type that describes the path names of the files and directories found beneath a directory.
     */
    DIRECTORY_SCHEMA_TYPE("1a202572-ce39-43bf-b06f-64f27905614c",
                          "DirectorySchemaType",
                          OpenMetadataWikiPages.MODEL_0538_DIRECTORY_SCHEMAS,
                          "5a7570d4-3477-48f6-8051-6f2f9287c5e7",
                          "A schema type that describes the path names of the files and directories found beneath a directory.",
                          DirectorySchemaTypeProperties.class),

    /**
     * A schema attribute that describes the files or directories of one kind found at one place beneath a directory.
     */
    PATH_SEGMENT_ATTRIBUTE("0a0e8be7-335a-4b62-83e6-dff30b6117e2",
                           "PathSegmentAttribute",
                           OpenMetadataWikiPages.MODEL_0538_DIRECTORY_SCHEMAS,
                           "d4e24b9d-e953-45c6-8928-c0edca25f611",
                           "A schema attribute that describes the files or directories of one kind found at one place beneath a directory.",
                           PathSegmentAttributeProperties.class),

    /* Model 0540 Data Value Specifications */

    /**
     * A specification for a data value.
     */
    DATA_VALUE_SPECIFICATION("62ff0f4c-ddd8-4f77-b015-da700a57f08f",
                             "DataValueSpecification",
                             OpenMetadataWikiPages.MODEL_0540_DATA_VALUE_SPECIFICATION,
                             "9cbe6b63-b160-4d5e-a54d-ffcebf4fe44c",
                             "A specification for a data value.",
                             DataValueSpecificationProperties.class),

    /**
     * Links a data class to an asset or schema element to define its logical data type.
     */
    DATA_VALUE_ASSIGNMENT_RELATIONSHIP("4df37335-7f0c-4ced-82df-3b2fd07be1bd",
                                       "DataValueAssignment",
                                       OpenMetadataWikiPages.MODEL_0540_DATA_VALUE_SPECIFICATION,
                                       "296c55bc-0d5e-4a84-bb58-c5484d363ec2",
                                       "Links a data value to an element describing a data source to define its logical data type.",
                                       DataValueAssignmentProperties.class,
                                       OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * Links a referencable with its data value specifications.
     */
    DATA_VALUE_DEFINITION_RELATIONSHIP("6fa9eec1-e5b0-44da-ace9-09e4de91c8ca",
                                       "DataValueDefinition",
                                       OpenMetadataWikiPages.MODEL_0540_DATA_VALUE_SPECIFICATION,
                                       "e83f0ff2-b8f9-4dd6-8d2d-7cce39345953",
                                       "Links a referencable with its data value specifications.",
                                       DataValueDefinitionProperties.class,
                                       OpenMetadataRelationshipPurpose.DEFINITION),

    /**
     * Links a data class to another in a parent child hierarchy.
     */
    DATA_VALUE_HIERARCHY_RELATIONSHIP("6b947ccc-1a70-4785-9ca3-d6326bc51291",
                                      "DataValueHierarchy",
                                      OpenMetadataWikiPages.MODEL_0540_DATA_VALUE_SPECIFICATION,
                                      "1949ace2-59c2-4f8f-9f3b-62def8b3d029",
                                      "Links a data value to another in a parent-child hierarchy.",
                                      DataValueHierarchyProperties.class,
                                      OpenMetadataRelationshipPurpose.MEMBERSHIP),

    /* Model 0541 Data Classes and Data Grains */

    /**
     * A logical data type specification.
     */
    DATA_CLASS("6bc727dc-e855-4979-8736-78ac3cfcd32f",
               "DataClass",
               OpenMetadataWikiPages.MODEL_0541_DATA_CLASSES_AND_GRAINS,
               "b5ee2d50-c30f-4cf1-869b-d83294fab681",
               "A logical data type specification.",
               DataClassProperties.class),

    /**
     * Links a data class to another in a part of a structural hierarchy.
     */
    DATA_CLASS_COMPOSITION_RELATIONSHIP("767fb343-4699-49c1-a0f8-af6da78505f8",
                                        "DataClassComposition",
                                        OpenMetadataWikiPages.MODEL_0541_DATA_CLASSES_AND_GRAINS,
                                        "e11693b6-f2f7-4693-aac7-a7a98c6c1c49",
                                        "Links a data class to another in a part of a structural hierarchy.",
                                        DataClassCompositionProperties.class,
                                        OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * A characterization of the granularity of data - usually expressed per row/object in a data source.
     */
    DATA_GRAIN("79cfda44-ba86-41e7-bba3-0c5c7f9050e8",
               "DataGrain",
               OpenMetadataWikiPages.MODEL_0541_DATA_CLASSES_AND_GRAINS,
               "dd7027ec-04da-4d59-9d9b-679507255e0f",
               "A characterization of the granularity of data - usually expressed per row/object in a data source.",
               DataGrainProperties.class),

    /* Model 0545 Reference Data */

    /**
     * A single valid value for a referenceable.
     */
    VALID_VALUE_DEFINITION("09b2133a-f045-42cc-bb00-ee602b74c618",
                           "ValidValueDefinition",
                           OpenMetadataWikiPages.MODEL_0545_REFERENCE_DATA,
                           "7aebb099-27f7-4aad-9e22-d7b97d450b56",
                           "A single valid value for a referenceable.",
                           ValidValueDefinitionProperties.class),

    /**
     * A reference data value defined by a valid value definition.
     */
    REFERENCE_DATA_VALUE("b1350a71-6192-4fd4-9159-c3b799875626",
                         "ReferenceDataValue",
                         OpenMetadataWikiPages.MODEL_0545_REFERENCE_DATA,
                         "f98b8166-c23e-4280-b1b5-2365baa32099",
                         "A reference data value defined by a valid value definition.",
                         ReferenceDataValueProperties.class),

    /**
     * A reference data value defined by a valid value definition.
     */
    REFERENCE_DATA_SET("7e269621-5dee-41be-9f04-e57c52b60221",
                       "ReferenceDataSet",
                       OpenMetadataWikiPages.MODEL_0545_REFERENCE_DATA,
                       "98eec679-b279-4aae-acdc-a85afee48883",
                       "A reference data set defined by a valid value definition.",
                       ReferenceDataSetProperties.class),

    /**
     * A valid metadata value defined by a valid value definition.
     */
    VALID_METADATA_VALUE("dd9f0e3a-5f11-4de4-9dad-704fc65bb275",
                         "ValidMetadataValue",
                         OpenMetadataWikiPages.MODEL_0545_REFERENCE_DATA,
                         "0cce70a2-d9a5-4c4c-8ae8-12844f2d6b8a",
                         "A valid metadata value defined by a valid value definition.",
                         ValidMetadataValueProperties.class),

    /**
     * A valid metadata value defined by a valid value definition.
     */
    TECHNOLOGY_TYPE("43b849bf-771d-429a-8663-fbfce5361025",
                    "TechnologyType",
                    OpenMetadataWikiPages.MODEL_0545_REFERENCE_DATA,
                    "772a900b-cc0a-4da3-ae73-48cc98888a2f",
                    "A valid metadata value describing a technology type stored in the deployedImplementationType attribute.",
                    TechnologyTypeProperties.class),

    /**
     * A valid metadata value defined by a valid value definition.
     */
    SPECIFICATION_PROPERTY_VALUE("707222c6-4f26-4b87-b481-5a5ac003ea99",
                                 "SpecificationPropertyValue",
                                 OpenMetadataWikiPages.MODEL_0545_REFERENCE_DATA,
                                 "26670cc5-ad39-40e3-87f4-6f265ccf084a",
                                 "A description of a property that can be supplied to the linked element to control its operation.",
                                 SpecificationPropertyValueProperties.class),

    /**
     * An asset that contains trusted values for use as reference data.
     */
    REFERENCE_DATA_CLASSIFICATION("55e5ae33-39c6-4834-9d05-ef0ae4e0163b",
                                  "ReferenceData",
                                  OpenMetadataWikiPages.MODEL_0545_REFERENCE_DATA,
                                  "2d88a635-81ee-4ad8-9e1b-7cccea448776",
                                  "An asset that contains trusted values for use as reference data.",
                                  ReferenceDataProperties.class,
                                  OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * Links a referenceable to its valid values.
     */
    VALID_VALUES_ASSIGNMENT_RELATIONSHIP("c5d48b73-eadd-47db-ab64-3be99b2fb32d",
                                         "ValidValuesAssignment",
                                         OpenMetadataWikiPages.MODEL_0545_REFERENCE_DATA,
                                         "5b4a2eb8-e959-4360-b4f0-298c504aeba7",
                                         "Links a referenceable to its valid values.",
                                         ValidValuesAssignmentProperties.class,
                                         OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * Enables valid values to be used as tags to help group and locate referenceables.
     */
    REFERENCE_VALUE_ASSIGNMENT_RELATIONSHIP("111e6d2e-94e9-43ed-b4ed-f0d220668cbf",
                                            "ReferenceValueAssignment",
                                            OpenMetadataWikiPages.MODEL_0545_REFERENCE_DATA,
                                            "94376fc4-7ca6-4650-8505-24d1127840e1",
                                            "Enables valid values to be used as tags to help group and locate referenceables.",
                                            ReferenceValueAssignmentProperties.class,
                                            OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * A link between a valid value representing a specification property and the element representing the implementation.
     */
    SPECIFICATION_PROPERTY_ASSIGNMENT_RELATIONSHIP("ae9118b0-b898-4f5b-968a-be3c17025580",
                                                   "SpecificationPropertyAssignment",
                                                   OpenMetadataWikiPages.MODEL_0545_REFERENCE_DATA,
                                                   "a161504d-861a-4eed-a7c6-4954c8ae837d",
                                                   "A link between a valid value representing a specification property and the element representing the implementation.",
                                                   SpecificationPropertyAssignmentProperties.class,
                                                   OpenMetadataRelationshipPurpose.ATTACHMENT),

    /**
     * Represents an association between two valid values.
     */
    VALID_VALUE_ASSOCIATION_RELATIONSHIP("364cabe6-a983-4a2b-81ba-190b8e7b8390",
                                         "ValidValueAssociation",
                                         OpenMetadataWikiPages.MODEL_0545_REFERENCE_DATA,
                                         "3543498a-3afe-410e-bf8c-c7dc5ab03c0f",
                                         "Represents an association between two valid values.",
                                         ValidValueAssociationProperties.class,
                                         OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Links valid value set to its child values.
     */
    VALID_VALUE_MEMBER_RELATIONSHIP("6337c9cd-8e5a-461b-97f9-5151bcb97a9e",
                                    "ValidValueMember",
                                    OpenMetadataWikiPages.MODEL_0545_REFERENCE_DATA,
                                    "4974410c-952d-4c27-bc7a-172e195f1c6b",
                                    "Links valid value definition to the child values it manages.  The parent valid value definition is then referred to as a valid values set.",
                                    ValidValueMemberProperties.class,
                                    OpenMetadataRelationshipPurpose.MEMBERSHIP),

    /**
     * Identifies two valid values from different valid value sets (properties) that should be used together when in the same element for consistency.
     */
    CONSISTENT_VALID_VALUES_RELATIONSHIP("16f08074-1f66-4394-98f0-f81a2fb65f18",
                                         "ConsistentValidValues",
                                         OpenMetadataWikiPages.MODEL_0545_REFERENCE_DATA,
                                         "c82c3bbd-3ef4-46ed-9153-ca2ae56e1113",
                                         "Identifies two valid values from different valid value sets (properties) that should be used together when in the same element for consistency.",
                                         ConsistentValidValuesProperties.class,
                                         OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Link to an asset that implements the list of valid values.
     */
    VALID_VALUES_IMPL_RELATIONSHIP("d9a39553-6a47-4477-a217-844300c07cf2",
                                   "ValidValuesImplementation",
                                   OpenMetadataWikiPages.MODEL_0545_REFERENCE_DATA,
                                   "4dc65e59-c376-464e-80bb-88783399e454",
                                   "Link to an asset that implements the list of valid values.",
                                   ValidValuesImplementationProperties.class,
                                   OpenMetadataRelationshipPurpose.DEFINITION),

    /**
     * A link between two valid values from different valid value sets that have equivalent meanings and can be used to translate values from one set to another.
     */
    VALID_VALUES_MAPPING_RELATIONSHIP("203ce62c-3cbf-4542-bf82-81820cba718f",
                                      "ValidValuesMapping",
                                      OpenMetadataWikiPages.MODEL_0545_REFERENCE_DATA,
                                      "b1e75f5d-0c80-49ee-8550-8e1a54b91cb6",
                                      "A link between two valid values from different valid value sets that have equivalent meanings and can be used to translate values from one set to another.",
                                      ValidValuesMappingProperties.class,
                                      OpenMetadataRelationshipPurpose.ASSOCIATION),

    /* Model 0550 Instance Metadata */

    /**
     * Defines a data field that contains metadata for the row/record/object.
     */
    INSTANCE_METADATA_CLASSIFICATION("e6d5c097-a5e9-4bc4-a614-2506276059af",
                                     "InstanceMetadata",
                                     OpenMetadataWikiPages.MODEL_0550_INSTANCE_METADATA,
                                     "2045991b-e043-42b7-9424-a0b81d1b29ff",
                                     "Defines a data field that contains metadata for the row/record/object.",
                                     InstanceMetadataProperties.class,
                                     OpenMetadataClassificationPurpose.DESCRIPTIVE),

    /* Model 0565 Design Models */

    /**
     * An abstract, but well-formed representation of a concept, activity, architecture or other design element.
     */
    DESIGN_MODEL_ELEMENT("492e343f-2516-43b8-94b0-5bae0760dda6",
                         "DesignModelElement",
                         OpenMetadataWikiPages.MODEL_0565_DESIGN_MODELS,
                         "ba357440-145c-4325-a33c-01e648513c23",
                         "An abstract, but well-formed representation of a concept, activity, architecture or other design element.",
                         DesignModelElementProperties.class),

    /**
     * A curated collection of design model elements.
     */
    DESIGN_MODEL("bf17143d-8605-48c2-ba80-64c2ac8f8379",
                 "DesignModel",
                 OpenMetadataWikiPages.MODEL_0565_DESIGN_MODELS,
                 "dc91fec8-3ef1-47f3-acdf-7c6ce51f4351",
                 "A curated collection of design model elements.",
                 DesignModelProperties.class),

    /**
     * A collection of design model boundaries and design model elements that organizes a design model into a hierarchical structure.
     */
    DESIGN_MODEL_BOUNDARY("7c732860-9d80-4fc6-8203-73be1a862fb9",
                          "DesignModelBoundary",
                          OpenMetadataWikiPages.MODEL_0565_DESIGN_MODELS,
                          "455b00e2-2e3c-4aa1-b60f-177555b96f57",
                          "A collection of design model boundaries and design model elements that organizes a design model into a hierarchical structure.",
                          DesignModelBoundaryProperties.class),

    /* Model 0570 Metamodels */

    /**
     * Identifies the element from a metadata model that this element embodies.
     */
    METAMODEL_INSTANCE_CLASSIFICATION("07bd0820-6b14-43b0-a625-2c89f2beb93a",
                                      "MetamodelInstance",
                                      OpenMetadataWikiPages.MODEL_0570_METAMODELS,
                                      "ea796922-2a2c-411f-af5c-b60e9963d320",
                                      "Identifies the element from a metadata model that this element embodies.",
                                      MetamodelInstanceProperties.class,
                                      OpenMetadataClassificationPurpose.MANAGEMENT),

    /* Model 0571 Concept Models */

    /**
     * An abstract, but well-formed representation of a concept.
     */
    CONCEPT_MODEL_ELEMENT("06659195-3111-4c91-8931-a65f655378d9",
                          "ConceptModelElement",
                          OpenMetadataWikiPages.MODEL_0571_CONCEPT_MODELS,
                          "bab09390-1aaf-47cf-8a5e-19363d4244e0",
                          "An abstract, but well-formed representation of a concept.",
                          ConceptModelElementProperties.class),

    /**
     * A collection of concept model elements that describes the concepts for a design or implementation.
     */
    CONCEPT_MODEL("7834d6a6-46aa-4537-be1a-b51ba8213f53",
                  "ConceptModel",
                  OpenMetadataWikiPages.MODEL_0571_CONCEPT_MODELS,
                  "c50d1493-03d8-4fbc-a7bc-5a7e556b9d43",
                  "A collection of concept model elements that describes the concepts for a design or implementation.",
                  ConceptModelProperties.class),

    /**
     * An abstract, but well-formed representation of a person, place or object.
     */
    CONCEPT_BEAD("f7feb509-bce6-4989-a340-5dc7e3eec313",
                 "ConceptBead",
                 OpenMetadataWikiPages.MODEL_0571_CONCEPT_MODELS,
                 "f3d8f1e9-22c4-4ca9-b7a7-01a43f5e64f7",
                 "An abstract, but well-formed representation of a person, place or object.",
                 ConceptBeadProperties.class),

    /**
     * An abstract, but well-formed fact about a concept bead.
     */
    CONCEPT_BEAD_ATTRIBUTE("d804d406-ac74-4f92-9bde-2ba0793680ea",
                           "ConceptBeadAttribute",
                           OpenMetadataWikiPages.MODEL_0571_CONCEPT_MODELS,
                           "298c47b9-f843-4b62-b017-e345b8300ed8",
                           "An abstract, but well-formed fact about a concept bead.",
                           ConceptBeadAttributeProperties.class),

    /**
     * Links one end of a concept bead link relationship to a concept bead.
     */
    CONCEPT_BEAD_RELATIONSHIP_END_RELATIONSHIP("1a379e55-a4c0-4289-a1a4-b89d257611d1",
                                               "ConceptBeadRelationshipEnd",
                                               OpenMetadataWikiPages.MODEL_0571_CONCEPT_MODELS,
                                               "29e4ec95-1ab3-4a97-9157-1d7628ec664b",
                                               "Links one end of a concept bead link relationship to a concept bead.",
                                               ConceptBeadRelationshipEndProperties.class,
                                               OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Links a concept bead to its attributes.
     */
    CONCEPT_BEAD_ATTRIBUTE_LINK_RELATIONSHIP("5bad1df2-664b-407b-8036-2855e2ede92f",
                                             "ConceptBeadAttributeLink",
                                             OpenMetadataWikiPages.MODEL_0571_CONCEPT_MODELS,
                                             "1b6f0ca0-d9e1-4804-8f95-48e525e7f6d4",
                                             "Links a concept bead to its attributes.",
                                             ConceptBeadAttributeLinkProperties.class,
                                             OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * A relationship between concept beads.
     */
    CONCEPT_BEAD_RELATIONSHIP("13defd95-6452-4398-8382-e47f1a271eff",
                              "ConceptBeadRelationship",
                              OpenMetadataWikiPages.MODEL_0571_CONCEPT_MODELS,
                              "2b6315a9-d40d-43d7-bed9-ca1639cd826f",
                              "A relationship between concept beads.",
                              ConceptBeadRelationshipProperties.class),

    /**
     * Creates an inheritance relationship between 2 concept beads.
     */
    IS_A_CONCEPT_BEAD_RELATIONSHIP("4455d9f3-f6a8-4999-8160-18d950db6285",
                                   "IsAConceptBead",
                                   OpenMetadataWikiPages.MODEL_0571_CONCEPT_MODELS,
                                   "addd48da-30c7-4454-8cdd-e2aec54658e5",
                                   "Creates an inheritance relationship between 2 concept beads.",
                                   IsAConceptBeadProperties.class,
                                   OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Links a concept bead to another concept bean that describes its type - this is where the type is complex, such as Address.
     */
    TYPED_BY_CONCEPT_BEAD_RELATIONSHIP("e2443b42-e969-4a83-82df-9aba3513dd4a",
                                       "TypedByConceptBead",
                                       OpenMetadataWikiPages.MODEL_0571_CONCEPT_MODELS,
                                       "cd7596dc-e632-4a4c-b100-1efd112af2aa",
                                       "Links a concept bead to another concept bean that describes its type - this is where the type is complex, such as Address.",
                                       TypedByConceptBeadProperties.class,
                                       OpenMetadataRelationshipPurpose.DEFINITION),

    /**
     * Links a concept bead to another concept bead that provides attributes that are only valid in certain situations.
     */
    CONCEPT_BEAD_EXTENSION_RELATIONSHIP("b41fd13c-7f9b-4f29-a284-e994daf1b013",
                                        "ConceptBeadExtension",
                                        OpenMetadataWikiPages.MODEL_0571_CONCEPT_MODELS,
                                        "20048c0e-6101-49b2-b125-c39c8eed3edc",
                                        "Links a concept bead to another concept bead that provides attributes that are only valid in certain situations.",
                                        ConceptBeadExtensionProperties.class,
                                        OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Links an element to its concept model.
     */
    CONCEPT_DESIGN_RELATIONSHIP("75043479-3775-4195-b45a-154ccd308f93",
                                "ConceptDesign",
                                OpenMetadataWikiPages.MODEL_0571_CONCEPT_MODELS,
                                "f8ad95eb-5c6f-4eaf-83d5-ca65831c1b32",
                                "Links an element to its concept model.",
                                ConceptDesignProperties.class,
                                OpenMetadataRelationshipPurpose.DEFINITION),

    /* Model 0580 Data Dictionaries */

    /**
     * This is a collection that describes the data requirements for a project or initiative.
     */
    DATA_SPEC_COLLECTION("781c5319-af83-4195-ada7-a44914f3e63a",
                         "DataSpec",
                         OpenMetadataWikiPages.MODEL_0580_DATA_DICTIONARIES,
                         "3d80f3ea-86d9-4a76-9531-d0ffd0650116",
                         "This is a collection that describes the data requirements for a project or initiative.",
                         DataSpecProperties.class),

    /**
     * This is an organized collection of defined data fields that can be used in a data specification to describe some desired data.
     */
    DATA_DICTIONARY_COLLECTION("7eec329e-e2de-481a-bd00-b1f6a5009dc9",
                               "DataDictionary",
                               OpenMetadataWikiPages.MODEL_0580_DATA_DICTIONARIES,
                               "88f2cf3d-5c6f-4b7a-b93e-8f14ea232bda",
                               "This is an organized collection of defined data fields that can be used in a data specification to describe some desired data.",
                               DataDictionaryProperties.class),

    /**
     * Represents an association between a referenceable, such as a digital product, and a collection of data fields that describes some data.
     */
    DATA_DESCRIPTION_RELATIONSHIP("c0708d78-20a6-4d07-8c80-09e87eccb93f",
                                  "DataDescription",
                                  OpenMetadataWikiPages.MODEL_0580_DATA_DICTIONARIES,
                                  "3c1fb940-78d3-4216-8a3c-7bc80d3c167b",
                                  "Represents an association between a referenceable, such as a digital product, and a collection of data fields that describes some data.",
                                  DataDescriptionProperties.class,
                                  OpenMetadataRelationshipPurpose.DEFINITION),

    /**
     * A list of data fields that describe the structure of a data source.
     */
    DATA_STRUCTURE("99fbb751-853e-442f-ba7c-530bea17db9c",
                   "DataStructure",
                   OpenMetadataWikiPages.MODEL_0580_DATA_DICTIONARIES,
                   "4bd1faa7-90b5-409b-8f5e-5458d1075fea",
                   "A list of data fields that describe the structure of a data source.",
                   DataStructureProperties.class),

    /**
     * A description of a data field.
     */
    DATA_FIELD("3c5bbc8b-d562-4b04-b189-c7b7f0bf2cea",
               "DataField",
               OpenMetadataWikiPages.MODEL_0580_DATA_DICTIONARIES,
               "3ae9c615-b214-46e2-b8d6-2f5eae14e0a3",
               "A description of a data field.",
               DataFieldProperties.class),

    /**
     * Identifies a data item that describes an attribute that can be used to identify an instance.
     */
    OBJECT_IDENTIFIER_CLASSIFICATION("3d1e4389-27de-44fa-8df4-d57bfaf809ea",
                                     "ObjectIdentifier",
                                     OpenMetadataWikiPages.MODEL_0580_DATA_DICTIONARIES,
                                     "b5de9a9d-f4d9-4248-ba2f-24bcb817a6d2",
                                     "Identifies a data item that describes an attribute that can be used to identify an instance.",
                                     ObjectIdentifierProperties.class,
                                     OpenMetadataClassificationPurpose.DESCRIPTIVE),

    /**
     * Represents an association between a data structure and one of its data fields.
     */
    MEMBER_DATA_FIELD_RELATIONSHIP("f72284df-3347-4c62-8195-1f02ba2e5ddb",
                                   "MemberDataField",
                                   OpenMetadataWikiPages.MODEL_0580_DATA_DICTIONARIES,
                                   "604abf7a-4456-447f-8232-a3e5782dba36",
                                   "Represents an association between a data structure and one of its data fields.",
                                   MemberDataFieldProperties.class,
                                   OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Represents an association between a data structure that describes a data source and a certification type that indicates that certified elements conform to the data structure and associated definitions (such as glossary term and data class).
     */
    DATA_STRUCTURE_DEFINITION_RELATIONSHIP("f36d5dda-10dd-4b2d-ba4c-a0b10cced0a6",
                                           "DataStructureDefinition",
                                           OpenMetadataWikiPages.MODEL_0580_DATA_DICTIONARIES,
                                           "d495bec1-5aef-47ed-99df-7a22ee98d107",
                                           "Represents an association between a data structure that describes a data source and a certification type that indicates that certified elements conform to the data structure and associated definitions (such as glossary term and data class).",
                                           DataStructureDefinitionProperties.class,
                                           OpenMetadataRelationshipPurpose.DEFINITION),

    /* Model 0581 Data Field Implementation */

    /**
     * Represents an association between two data fields in a schema.  This may describe a full relationship in the schema (for example, in a relational schema) or a relationship end (for example, in a graph schema).
     */
    LINKED_DATA_FIELD_RELATIONSHIP("cca4b116-4490-44c4-84e1-535231ae46a1",
                                   "LinkedDataField",
                                   OpenMetadataWikiPages.MODEL_0581_DATA_FIELD_IMPLEMENTATION,
                                   "ade3a815-ab55-472e-b7e3-dbe1d68f29d3",
                                   "Represents an association between two data fields in a schema.  This may describe a full relationship in the schema (for example, in a relational schema) or a relationship end (for example, in a graph schema).",
                                   LinkedDataFieldProperties.class,
                                   OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Data field nested under a single parent data field.
     */
    NESTED_DATA_FIELD_RELATIONSHIP("60f2d263-e24d-4f20-8c0d-b5e12356cd54",
                                   "NestedDataField",
                                   OpenMetadataWikiPages.MODEL_0581_DATA_FIELD_IMPLEMENTATION,
                                   "9d5e3850-6f11-4a10-b912-c23a3d5dd663",
                                   "Data field nested under a single parent data field.",
                                   NestedDataFieldProperties.class,
                                   OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Link between a data field and the identified schema attribute definition.
     */
    SCHEMA_ATTRIBUTE_DEFINITION_RELATIONSHIP("60f1e263-e24d-4f20-8c0d-b5e21232cd54",
                                             "SchemaAttributeDefinition",
                                             OpenMetadataWikiPages.MODEL_0581_DATA_FIELD_IMPLEMENTATION,
                                             "d21adefa-7721-4820-8f40-228647e6cbe8",
                                             "Link between a data field and the identified schema attributes that it describes.",
                                             SchemaAttributeDefinitionProperties.class,
                                             OpenMetadataRelationshipPurpose.DEFINITION),

    /**
     * Link between a data structure and an equivalent schema type.
     */
    SCHEMA_TYPE_DEFINITION_RELATIONSHIP("51a2d263-e24d-4f20-8c0d-b5e12356cd54",
                                        "SchemaTypeDefinition",
                                        OpenMetadataWikiPages.MODEL_0581_DATA_FIELD_IMPLEMENTATION,
                                        "d59f28e7-fdd4-4310-a0fb-dfc20cae5b49",
                                        "Link between a data structure and equivalent schema types.",
                                        SchemaTypeDefinitionProperties.class,
                                        OpenMetadataRelationshipPurpose.DEFINITION),

    /**
     * Links a data field to a data value that is a value of the data field.
     */
    DATA_FIELD_VALUE_RELATIONSHIP("be066448-e8cc-4d1a-a370-b22639130faf",
                                  "DataFieldValue",
                                  OpenMetadataWikiPages.MODEL_0581_DATA_FIELD_IMPLEMENTATION,
                                  "a5ecbe03-dc97-4494-ab96-2ca4d73eef57",
                                  "Links a data field to a data value that is a value of the data field.",
                                  DataFieldValueProperties.class,
                                  OpenMetadataRelationshipPurpose.ASSOCIATION),

    /* Model 0582 Report Specifications */

    /**
     * A template for generating a report.
     */
    REPORT_TYPE("ed53a480-e6d4-44f1-aac7-3fac60bbb00e",
                "ReportType",
                OpenMetadataWikiPages.MODEL_0582_REPORT_SPECIFICATIONS,
                "b7ba1739-bf1d-4c12-aa3f-dd5ef8dc7674",
                "A template for generating a report.",
                ReportTypeProperties.class),

    /**
     * A report type for reports about open lineage and related data.
     */
    REPORT_SPEC("6181f932-3606-4486-9c3f-51a3d75ca3c8",
                "ReportSpec",
                OpenMetadataWikiPages.MODEL_0582_REPORT_SPECIFICATIONS,
                "4bc9e8e6-c0e5-4b31-8136-ee995c199939",
                "A report type for reports about open lineage and related data.",
                ReportSpecProperties.class),

    /**
     * Links a report type to a report that was generated using this type.
     */
    REPORT_TYPE_INSTANCE_RELATIONSHIP("e2c1f80e-4093-4993-824d-24b5d10c27cc",
                                      "ReportTypeInstance",
                                      OpenMetadataWikiPages.MODEL_0582_REPORT_SPECIFICATIONS,
                                      "9700165d-8dc9-4645-b474-21918a6067ec",
                                      "Links a report type to a report that was generated using this type.",
                                      ReportTypeInstanceProperties.class,
                                      OpenMetadataRelationshipPurpose.DEFINITION),

    /**
     * The description of a measurement that is part of a report.
     */
    MEASUREMENT_SPECIFICATION("633dc34e-27da-406d-8cd9-145224c7dea3",
                              "MeasurementSpecification",
                              OpenMetadataWikiPages.MODEL_0582_REPORT_SPECIFICATIONS,
                              "be819891-dec3-4cb4-b7ad-5783c0459fc5",
                              "The description of a measurement that is part of a report.",
                              MeasurementSpecificationProperties.class),

    /**
     * Links a measurement specification to the data field that describes the basis for the measurement.
     */
    BASIS_DATA_FIELD_RELATIONSHIP("8e12a8b9-014f-4072-a593-75e1493d2f47",
                                  "BasisDataField",
                                  OpenMetadataWikiPages.MODEL_0582_REPORT_SPECIFICATIONS,
                                  "830095b1-4070-4af8-bc6d-380bd4c594fa",
                                  "Links a measurement specification to the data field that describes the basis for the measurement.  For example, the denominator for a percentage or the total a share is taken from.",
                                  BasisDataFieldProperties.class,
                                  OpenMetadataRelationshipPurpose.DEFINITION),

    /**
     * Links a measurement specification to the data field that describes the time of the measurement.
     */
    AS_OF_DATA_FIELD_RELATIONSHIP("111165e5-b8e2-49fa-aa17-98a83eecf2e5",
                                  "AsOfDataField",
                                  OpenMetadataWikiPages.MODEL_0582_REPORT_SPECIFICATIONS,
                                  "44f49651-4cf1-4ae0-a67c-78d464df1690",
                                  "Links a measurement specification to the data field that describes the time of the measurement.",
                                  AsOfDataFieldProperties.class,
                                  OpenMetadataRelationshipPurpose.DEFINITION),

    /* Model 0583 Folder Layout Semantics */

    /**
     * A specification of a standard layout for the files and directories beneath a data folder.
     */
    DATA_FOLDER_LAYOUT_SPECIFICATION("76283882-7123-4035-bfae-6d0fbdf51b8c",
                                     "DataFolderLayoutSpecification",
                                     OpenMetadataWikiPages.MODEL_0583_FOLDER_LAYOUT_SEMANTICS,
                                     "ce902273-69bc-4a2b-a062-c76722284fef",
                                     "A specification of a standard layout for the files and directories beneath a data folder.",
                                     DataFolderLayoutSpecificationProperties.class),

    /**
     * A specification of the name of one kind of file or directory in a data folder layout.
     */
    PATH_SEGMENT_SPECIFICATION("16407f2c-695e-4a4c-bad1-1d689418d6cf",
                               "PathSegmentSpecification",
                               OpenMetadataWikiPages.MODEL_0583_FOLDER_LAYOUT_SEMANTICS,
                               "f86b4294-0ccb-4e65-a16d-b943f4354f28",
                               "A specification of the name of one kind of file or directory in a data folder layout.",
                               PathSegmentSpecificationProperties.class),

    /**
     * Links a data folder layout specification to a path segment specification that it declares.
     */
    PATH_GRAMMAR_RELATIONSHIP("255bed78-d7e9-49c1-a9ce-290c65dce440",
                              "PathGrammar",
                              OpenMetadataWikiPages.MODEL_0583_FOLDER_LAYOUT_SEMANTICS,
                              "5b72d638-9b36-47d7-b9e2-5c5c0b8a3aa5",
                              "Links a data folder layout specification to a path segment specification that it declares.",
                              PathGrammarProperties.class,
                              OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Links a folder in a data folder layout to a path segment specification for the files or directories that are allowed directly inside it.
     */
    ALLOWED_PATH_SEGMENT_RELATIONSHIP("7f4da0e2-4bca-4448-a211-50f8ba13ab91",
                                      "AllowedPathSegment",
                                      OpenMetadataWikiPages.MODEL_0583_FOLDER_LAYOUT_SEMANTICS,
                                      "b349e93f-bf4e-4082-b8e2-90fea9c8f8c8",
                                      "Links a folder in a data folder layout to a path segment specification for the files or directories that are allowed directly inside it.",
                                      AllowedPathSegmentProperties.class,
                                      OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Links a folder in a data folder layout to a path segment specification for the files or directories that must be present directly inside it.
     */
    REQUIRED_PATH_SEGMENT_RELATIONSHIP("b0ff0276-bb47-4b1e-a3f5-3a97dacb7ebd",
                                       "RequiredPathSegment",
                                       OpenMetadataWikiPages.MODEL_0583_FOLDER_LAYOUT_SEMANTICS,
                                       "57170ca7-49a3-4d53-a528-6fa3db1d8521",
                                       "Links a folder in a data folder layout to a path segment specification for the files or directories that must be present directly inside it.",
                                       RequiredPathSegmentProperties.class,
                                       OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Links a folder in a data folder layout to a path segment specification for the files or directories that may be present directly inside it and are not checked.
     */
    UNCHECKED_PATH_SEGMENT_RELATIONSHIP("00023cda-94fd-4b45-9ba0-54ec8040048a",
                                        "UncheckedPathSegment",
                                        OpenMetadataWikiPages.MODEL_0583_FOLDER_LAYOUT_SEMANTICS,
                                        "0b06e73c-1e6c-4da9-b8ba-ea874d1e0478",
                                        "Links a folder in a data folder layout to a path segment specification for the files or directories that may be present directly inside it and are not checked.",
                                        UncheckedPathSegmentProperties.class,
                                        OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Links a path segment specification to the data field that describes one of the tokens in its name pattern.
     */
    PATH_SEGMENT_TOKEN_RELATIONSHIP("25726f84-0e09-4f32-b798-1ef893a0ba1e",
                                    "PathSegmentToken",
                                    OpenMetadataWikiPages.MODEL_0583_FOLDER_LAYOUT_SEMANTICS,
                                    "411e7995-c432-4d2c-b2e2-ad95e0830d5a",
                                    "Links a path segment specification to the data field that describes one of the tokens in its name pattern.",
                                    PathSegmentTokenProperties.class,
                                    OpenMetadataRelationshipPurpose.DEFINITION),

    /**
     * Links a path segment specification for a file to the data structure that describes the fields that the content of the file must have.
     */
    PATH_SEGMENT_CONTENT_RELATIONSHIP("d3b0a7c5-4e19-4f6a-9c82-5a7e1f0b6d34",
                                      "PathSegmentContent",
                                      OpenMetadataWikiPages.MODEL_0583_FOLDER_LAYOUT_SEMANTICS,
                                      "6c8f2e1a-9b47-4d03-a5f6-e0d3c7b291a8",
                                      "Links a path segment specification for a file to the data structure that describes the fields that the content of the file must have.",
                                      PathSegmentContentProperties.class,
                                      OpenMetadataRelationshipPurpose.DEFINITION),

    /**
     * Links a data folder layout specification to a data folder layout specification that it extends.
     */
    DATA_FOLDER_LAYOUT_EXTENSION_RELATIONSHIP("b7565904-78fd-4d40-aed2-b281292c98ca",
                                              "DataFolderLayoutExtension",
                                              OpenMetadataWikiPages.MODEL_0583_FOLDER_LAYOUT_SEMANTICS,
                                              "9e511d36-9e3a-4c3b-8461-bbb8fed62fe6",
                                              "Links a data folder layout specification to a data folder layout specification that it extends.",
                                              DataFolderLayoutExtensionProperties.class,
                                              OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Links a governance definition, such as a layout standard rule, to the data folder layout specification that it requires.
     */
    DATA_FOLDER_LAYOUT_DEFINITION_RELATIONSHIP("8ffec726-42fa-4dce-8fcf-6cef8dc42b0c",
                                               "DataFolderLayoutDefinition",
                                               OpenMetadataWikiPages.MODEL_0583_FOLDER_LAYOUT_SEMANTICS,
                                               "ad2e1652-1287-49af-988c-b54c50da9f8a",
                                               "Links a governance definition, such as a layout standard rule, to the data folder layout specification that it requires.",
                                               DataFolderLayoutDefinitionProperties.class,
                                               OpenMetadataRelationshipPurpose.DEFINITION),

    /**
     * Links a data folder layout specification to a directory schema type whose path names were matched against it.
     */
    DIRECTORY_SCHEMA_TYPE_DEFINITION_RELATIONSHIP("c4089a04-9175-4718-abbe-cf3263bce60c",
                                                  "DirectorySchemaTypeDefinition",
                                                  OpenMetadataWikiPages.MODEL_0583_FOLDER_LAYOUT_SEMANTICS,
                                                  "b1858e94-72c7-40e2-ae26-35ba23c95188",
                                                  "Links a data folder layout specification to a directory schema type whose path names were matched against it.",
                                                  DirectorySchemaTypeDefinitionProperties.class,
                                                  OpenMetadataRelationshipPurpose.DEFINITION),

    /**
     * Links a path segment specification to a path segment attribute that describes files or directories that match it.
     */
    PATH_SEGMENT_DEFINITION_RELATIONSHIP("920e45cb-f895-4805-90a9-2d86d654c960",
                                         "PathSegmentDefinition",
                                         OpenMetadataWikiPages.MODEL_0583_FOLDER_LAYOUT_SEMANTICS,
                                         "f7a705f1-b2d5-4db6-8edd-ed1a90265f3e",
                                         "Links a path segment specification to a path segment attribute that describes files or directories that match it.",
                                         PathSegmentDefinitionProperties.class,
                                         OpenMetadataRelationshipPurpose.DEFINITION),

    /* Model 0595 Design Patterns */

    /**
     * A description of a common solution with details of the problems it solves and its pros and cons.
     */
    DESIGN_PATTERN("6b60a73e-47bc-4096-9073-f94cab975958",
                   "DesignPattern",
                   OpenMetadataWikiPages.MODEL_0595_DESIGN_PATTERNS,
                   "8ad69576-a9a5-41e9-a09a-9e49f65aaad8",
                   "A description of a common solution with details of the problems it solves and its pros and cons.",
                   DesignPatternProperties.class),

    /**
     * Links design patterns together.
     */
    RELATED_DESIGN_PATTERN_RELATIONSHIP("6447c9cd-8e5a-461b-97f9-5151bcb97a9e",
                                        "RelatedDesignPattern",
                                        OpenMetadataWikiPages.MODEL_0595_DESIGN_PATTERNS,
                                        "89c2f489-dfd5-4313-995e-95bfc81b8dcd",
                                        "Links design patterns together.",
                                        RelatedDesignPatternProperties.class,
                                        OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Links a design pattern to elements in its solution that are also design patterns.
     */
    NESTED_DESIGN_PATTERN_RELATIONSHIP("884dcc48-be3d-46fb-b48d-f946db07e434",
                                        "NestedDesignPattern",
                                        OpenMetadataWikiPages.MODEL_0595_DESIGN_PATTERNS,
                                        "ce25cf15-f172-4308-90da-27c2bc0cfe5a",
                                        "Links a design pattern to elements in its solution that are also design patterns.",
                                        NestedDesignPatternProperties.class,
                                       OpenMetadataRelationshipPurpose.MEMBERSHIP),

    /**
     * Links a design pattern to a specialized version of the pattern.
     */
    SPECIALIZED_DESIGN_PATTERN_RELATIONSHIP("c756e395-d3dc-463b-8a0d-e10384133c8d",
                                        "SpecializedDesignPattern",
                                        OpenMetadataWikiPages.MODEL_0595_DESIGN_PATTERNS,
                                        "a4847caf-73fb-4df0-8042-74e774da431d",
                                        "Links a design pattern to a specialized version of the pattern..",
                                        SpecializedDesignPatternProperties.class,
                                            OpenMetadataRelationshipPurpose.DEFINITION),

    /* Model 0603 Survey Reports */

    /**
     * A set of results describing the analysis from the execution of a survey action service.
     */
    SURVEY_REPORT("db9d02a6-11f1-4b6e-86ce-95df2352c3a2",
                  "SurveyReport",
                  OpenMetadataWikiPages.MODEL_0603_SURVEY_REPORTS,
                  "97b45655-4393-499b-a997-589015342284",
                  "A set of results describing the analysis from the execution of a survey action service.",
                  SurveyReportProperties.class),

    /* Model 0610 Annotations */

    /**
     * Link between a SurveyReport and an Annotation generated from the same run of a survey action service.
     */
    REPORTED_ANNOTATION_RELATIONSHIP("3af278ed-f4e8-4afc-851b-a5b0908ba06f",
                                     "ReportedAnnotation",
                                     OpenMetadataWikiPages.MODEL_0610_ANNOTATIONS,
                                     "69b91341-3f40-4e0a-a78d-cc6ff0aa524a",
                                     "Link between a SurveyReport and an Annotation generated from the same run of a survey action service.",
                                     ReportedAnnotationProperties.class,
                                     OpenMetadataRelationshipPurpose.ACTIVITY),

    /**
     * Link between an element and an Annotation that describes a characteristic of its associated real-world counterpart.
     */
    ASSOCIATED_ANNOTATION_RELATIONSHIP("5d4ec403-7417-4146-99da-dd9ea34d4f0a",
                                       "AssociatedAnnotation",
                                       OpenMetadataWikiPages.MODEL_0610_ANNOTATIONS,
                                       "09b7622e-e0ea-4197-8f82-83fe69fb70de",
                                       "Link between an element and an Annotation that describes a characteristic of its associated real-world counterpart.",
                                       AssociatedAnnotationProperties.class,
                                       OpenMetadataRelationshipPurpose.ATTACHMENT),

    /**
     * A set of results from specific analysis of a resource by a survey action service.
     */
    ANNOTATION("6cea5b53-558c-48f1-8191-11d48db29fb4",
               "Annotation",
               OpenMetadataWikiPages.MODEL_0610_ANNOTATIONS,
               "42de3ec5-b76f-45b7-98b3-7b09d3d4e76a",
               "A set of results from specific analysis of a resource by a survey action service.",
               AnnotationProperties.class),

    /**
     * A collection of properties about a data field, or number of data fields, in an Asset.
     */
    DATA_FIELD_ANNOTATION("72ed6de6-79d9-4e7d-aefc-b969382fc4b0",
                          "DataFieldAnnotation",
                          OpenMetadataWikiPages.MODEL_0610_ANNOTATIONS,
                          "772b7c96-0838-4b96-8547-6e581b93e8d2",
                          "A collection of properties about a data field, or number of data fields, in an Asset.",
                          DataFieldAnnotationProperties.class),

    /**
     * The link between an annotation and the matching element, such as a data class, data grain, or glossary term.
     */
    ANNOTATION_MATCH_RELATIONSHIP("30173b58-d0ab-4e9c-beba-72adc820d696",
                                  "AnnotationMatch",
                                  OpenMetadataWikiPages.MODEL_0610_ANNOTATIONS,
                                  "f9727e59-ad9e-4d56-8510-38d8910825c9",
                                  "The link between an annotation and the matching element, such as a data class, data grain, or glossary term.",
                                  AnnotationMatchProperties.class,
                                  OpenMetadataRelationshipPurpose.ASSOCIATION),

    /**
     * Additional information to augment an annotation.
     */
    ANNOTATION_EXTENSION_RELATIONSHIP("605aaa6d-682e-405c-964b-ca6aaa94be1b",
                                      "AnnotationExtension",
                                      OpenMetadataWikiPages.MODEL_0610_ANNOTATIONS,
                                      "8b4fd712-505a-4d9c-a39d-3e23e0cbcd0e",
                                      "Additional information to augment an annotation.",
                                      AnnotationExtensionProperties.class,
                                      OpenMetadataRelationshipPurpose.ATTACHMENT),

    /* Model 0612 Annotation Reviews */

    /**
     * The results of a stewardship review of an annotation.
     */
    ANNOTATION_REVIEW("b893d6fc-642a-454b-beaf-809ee4dd876a",
                      "AnnotationReview",
                      OpenMetadataWikiPages.MODEL_0612_ANNOTATION_REVIEWS,
                      "0b625826-4663-44a0-b524-b04e1eddd7d0",
                      "The results of a stewardship review of an annotation.",
                      AnnotationReviewProperties.class),

    /* Model 0615 Schema Extraction */

    /**
     * A description of the internal structure of an Asset.
     */
    SCHEMA_ANALYSIS_ANNOTATION("3c5aa68b-d562-4b04-b189-c7b7f0bf2ced",
                               "SchemaAnalysisAnnotation",
                               OpenMetadataWikiPages.MODEL_0615_SCHEMA_EXTRACTION,
                               "32dde7be-5c68-41ea-89f4-31b53fa2e9f2",
                               "A description of the internal structure of an Asset.",
                               SchemaAnalysisAnnotationProperties.class),

    /**
     * A description of the layout of the files and directories found beneath a directory, and how well they conform to its layout standard.
     */
    DIRECTORY_STRUCTURE_ANNOTATION("3317c49f-eb5e-439f-8914-cd68c7864cb6",
                                   "DirectoryStructureAnnotation",
                                   OpenMetadataWikiPages.MODEL_0615_SCHEMA_EXTRACTION,
                                   "984dbc78-4dad-4ae3-8796-4adc530f82cf",
                                   "A description of the layout of the files and directories found beneath a directory, and how well they conform to its layout standard.",
                                   DirectoryStructureAnnotationProperties.class),

    /* Model 0620 Resource Profiling */

    /**
     * A collection of properties that characterize an aspect of a resource.
     */
    RESOURCE_PROFILE_ANNOTATION("bff1f694-afd0-4829-ab11-50a9fbaf2f5f",
                                "ResourceProfileAnnotation",
                                OpenMetadataWikiPages.MODEL_0620_RESOURCE_PROFILING,
                                "e1ba2eb5-bf03-4dc0-ab7e-0d99ba6ece55",
                                "A collection of properties that characterize an aspect of a resource.",
                                ResourceProfileAnnotationProperties.class),

    /**
     * A link to a log file containing profile measures for a resource.
     */
    RESOURCE_PROFILE_LOG_ANNOTATION("368e6fb3-7323-4f81-a723-5182491594bd",
                                    "ResourceProfileLogAnnotation",
                                    OpenMetadataWikiPages.MODEL_0620_RESOURCE_PROFILING,
                                    "016944a4-5a11-4351-9b09-b4e4056d4816",
                                    "A link to a log file containing profile measures for a resource.",
                                    ResourceProfileLogAnnotationProperties.class),

    /**
     * An annotation capturing digital resource fingerprint information.
     */
    FINGERPRINT_ANNOTATION("b3adca2a-ce66-4b29-bf2e-7406ada8ab49",
                           "FingerprintAnnotation",
                           OpenMetadataWikiPages.MODEL_0620_RESOURCE_PROFILING,
                           "dde4798b-0a23-4fe1-bdf6-ab91655c55c2",
                           "An annotation capturing digital resource fingerprint information.",
                           FingerprintAnnotationProperties.class),

    /**
     * Link to the external data resource containing the surveyed resource's profile data.
     */
    RESOURCE_PROFILE_DATA_RELATIONSHIP("2ebf2c09-b272-42a1-8fc0-e3eb44df296d",
                                       "ResourceProfileData",
                                       OpenMetadataWikiPages.MODEL_0620_RESOURCE_PROFILING,
                                       "11050162-ed05-4e5a-8a72-872c50001b5b",
                                       "Link to the external data resource containing the surveyed resource's profile data.",
                                       ResourceProfileDataProperties.class,
                                       OpenMetadataRelationshipPurpose.ASSOCIATION),

    /* Model 0625 Data Class Discovery */

    /**
     * An assessment of the match between a data class and the values stored in a data field, or multiple data fields, in a resource.
     */
    DATA_CLASS_ANNOTATION("0c8a3673-04ef-406f-899d-e88de67f6176",
                          "DataClassAnnotation",
                          OpenMetadataWikiPages.MODEL_0625_DATA_CLASS_DISCOVERY,
                          "d0c467cf-6be0-4bf0-9260-6a5aeeee1e52",
                          "An assessment of the match between a data class and the values stored in a data field, or multiple data fields, in a resource.",
                          DataClassAnnotationProperties.class),

    /* Model 0626 Data Grain Discovery */

    /**
     * An assessment of the match between a data grain and the values stored in a data row or object of a resource.
     */
    DATA_GRAIN_ANNOTATION("1f49ab97-5d0e-429c-82b8-c147b2fd1508",
                          "DataGrainAnnotation",
                          OpenMetadataWikiPages.MODEL_0626_DATA_GRAIN_DISCOVERY,
                          "b8432a15-942c-456f-9e29-3540a14d5410",
                          "An assessment of the match between a data grain and the values stored in a data row or object of a resource.",
                          DataGrainAnnotationProperties.class),

    /* Model 0630 Semantic Discovery */

    /**
     * A recommendation of likely mappings to Glossary Terms for all or part of an Asset.
     */
    SEMANTIC_ANNOTATION("0b494819-28be-4604-b238-3af20963eea6",
                        "SemanticAnnotation",
                        OpenMetadataWikiPages.MODEL_0630_SEMANTIC_DISCOVERY,
                        "231f71f9-300c-453b-aa65-02a155ec5804",
                        "A recommendation of likely mappings to Glossary Terms for all or part of an Asset.",
                        SemanticAnnotationProperties.class),

    /* Model 0635 Classification Discovery */

    /**
     * Attached data field level annotations.
     */
    CLASSIFICATION_ANNOTATION("23e8287f-5c7e-4e03-8bd3-471fc7fc029c",
                              "ClassificationAnnotation",
                              OpenMetadataWikiPages.MODEL_0635_CLASSIFICATION_DISCOVERY,
                              "6a2b2805-5e59-48d9-af11-92472a3650d4",
                              "Attached data field level annotations.",
                              ClassificationAnnotationProperties.class),

    /* Model 0640 Quality Scores */

    /**
     * A calculation of the level of quality found in the values associated with a resource.
     */
    QUALITY_ANNOTATION("72e6473d-4ce0-4609-80a4-e6e949a7f520",
                       "QualityAnnotation",
                       OpenMetadataWikiPages.MODEL_0640_QUALITY_SCORES,
                       "b9a28f99-3f10-480f-9e00-81a552de69ca",
                       "A calculation of the level of quality found in the values associated with a resource.",
                       QualityAnnotationProperties.class),

    /* Model 0650 Relationship Discovery */

    /**
     * A recommendation of the relationships that could be added to all or part of an asset.
     */
    RELATIONSHIP_ADVICE_ANNOTATION("740f07dc-4ee8-4c2a-baba-efb55c73eb68",
                                   "RelationshipAdviceAnnotation",
                                   OpenMetadataWikiPages.MODEL_0650_RELATIONSHIP_DISCOVERY,
                                   "b38ac277-4279-4c6a-bfd6-12b3aeaa0a1e",
                                   "A recommendation of the relationships that could be added to all or part of an Asset.",
                                   RelationshipAdviceAnnotationProperties.class),

    /* Model 0660 Resource Measures */

    /**
     * A summary set of measurements for a resource.
     */
    RESOURCE_MEASURE_ANNOTATION("c85bea73-d7af-46d7-8a7e-cb745910b1d",
                                "ResourceMeasureAnnotation",
                                OpenMetadataWikiPages.MODEL_0660_MEASUREMENTS,
                                "dbb4a6af-67af-449d-a5a6-b12bf6933955",
                                "A summary set of measurements for a resource.",
                                ResourceMeasureAnnotationProperties.class),

    /**
     * A set of summary properties about the physical status of a resource.
     */
    RESOURCE_PHYSICAL_STATUS_ANNOTATION("e9ba276e-6d9f-4999-a5a9-9ddaaabfae23",
                                        "ResourcePhysicalStatusAnnotation",
                                        OpenMetadataWikiPages.MODEL_0660_MEASUREMENTS,
                                        "109a8865-2ead-452e-b72f-9d9e09b2763f",
                                        "A set of summary properties about the physical status of a resource.",
                                        ResourcePhysicalStatusAnnotationProperties.class),

    /* Model 0665 Security Annotations */

    /**
     * A weakness found in a resource by a security test, such as a vulnerability scan or a penetration test.
     */
    SECURITY_FINDING_ANNOTATION("6a9ac809-aee9-4785-a3b0-4be237f81c08",
                                "SecurityFindingAnnotation",
                                OpenMetadataWikiPages.MODEL_0665_SECURITY_ANNOTATIONS,
                                "334467eb-d970-49ed-9b4e-b6b4a61a6039",
                                "A weakness found in a resource by a security test, such as a vulnerability scan or a penetration test.",
                                SecurityFindingAnnotationProperties.class),

    /**
     * A known vulnerability in the software used by a resource, typically found by a vulnerability scan.
     */
    VULNERABILITY_ANNOTATION("e743e3a7-6848-4e4d-bc05-aace812aa21e",
                             "VulnerabilityAnnotation",
                             OpenMetadataWikiPages.MODEL_0665_SECURITY_ANNOTATIONS,
                             "4e936e7c-1538-40e7-bce1-3556bfed80ff",
                             "A known vulnerability in the software used by a resource, typically found by a vulnerability scan.",
                             VulnerabilityAnnotationProperties.class),

    /**
     * A weakness that a penetration test was able to exploit, with how it was exploited and what was gained.
     */
    PENETRATION_TEST_FINDING_ANNOTATION("33b327e5-4afa-4445-8b42-5e3c36cd97a6",
                                        "PenetrationTestFindingAnnotation",
                                        OpenMetadataWikiPages.MODEL_0665_SECURITY_ANNOTATIONS,
                                        "4cdd6473-827d-4742-b141-814307797cf1",
                                        "A weakness that a penetration test was able to exploit, with how it was exploited and what was gained.",
                                        PenetrationTestFindingAnnotationProperties.class),

    /**
     * A summary of the findings and coverage of one run of a security test.
     */
    SECURITY_POSTURE_ANNOTATION("3ef4ffc5-af73-444f-82b0-403fa2cce4ee",
                                "SecurityPostureAnnotation",
                                OpenMetadataWikiPages.MODEL_0665_SECURITY_ANNOTATIONS,
                                "9a61d403-2338-47cd-a967-7966359b466d",
                                "A summary of the findings and coverage of one run of a security test.",
                                SecurityPostureAnnotationProperties.class),

    /* Model 0680 Code Analysis */

    /**
     * A set of properties describing the level of activity around a code repository like GitHub.
     */
    CONTRIBUTOR_ANALYSIS_ANNOTATION("9cd23886-02e3-4e8d-bf45-0d72e2dd944d",
                                    "ContributorAnalysisAnnotation",
                                    OpenMetadataWikiPages.MODEL_0680_CODE_ANALYSIS,
                                    "0cd374d8-ae62-4172-b790-9844a6906f49",
                                    "A set of properties describing the level of activity around a code repository like GitHub.",
                                    ContributorAnalysisAnnotationProperties.class),

    /**
     * A set of properties describing the content of the code in a code repository like GitHub.
     */
    CODE_ANALYSIS_ANNOTATION("cc4bcbc1-e3c6-4dec-b91f-6cd8a3111af8",
                             "CodeAnalysisAnnotation",
                             OpenMetadataWikiPages.MODEL_0680_CODE_ANALYSIS,
                             "cfd02960-9d5e-4d57-938a-8a7a393698da",
                             "A set of properties describing the content of the code in a code repository like GitHub.",
                             CodeAnalysisAnnotationProperties.class),

    /* Model 0690 Request For Action */

    /**
     * A request for a stewardship action to be initiated against an element.
     */
    REQUEST_FOR_ACTION_ANNOTATION("f45765a9-f3ae-4686-983f-602c348e020d",
                                  "RequestForAction",
                                  OpenMetadataWikiPages.MODEL_0690_REQUEST_FOR_ACTION,
                                  "2a94d1d6-ead8-4d57-a419-90c8704a27a2",
                                  "A request for a stewardship action to be initiated against an element.",
                                  RequestForActionProperties.class),

    /**
     * A request for action on a file or directory that breaks the layout standard for its parent directory.
     */
    PATH_VIOLATION_ANNOTATION("d93db46c-d925-4320-83e8-828bca0bb794",
                              "PathViolationAnnotation",
                              OpenMetadataWikiPages.MODEL_0690_REQUEST_FOR_ACTION,
                              "f2df6de5-3487-428c-acf5-03b7f901539b",
                              "A request for action on a file or directory that breaks the layout standard for its parent directory.",
                              PathViolationAnnotationProperties.class),

    /**
     * A link to the element that should be acted upon by the resulting action.
     */
    REQUEST_FOR_ACTION_TARGET_RELATIONSHIP("b6943670-93aa-4ce5-a00a-a50581de997d",
                                           "RequestForActionTarget",
                                           OpenMetadataWikiPages.MODEL_0690_REQUEST_FOR_ACTION,
                                           "c2d0f01b-25f8-412f-abb1-2e88c9fba1e4",
                                           "A link to the element that should be acted upon by the resulting action.",
                                           RequestForActionTargetProperties.class,
                                           OpenMetadataRelationshipPurpose.ACTION),

    /* Model 0705 Data Sharing */

    /**
     * The DataSharingHub entity describes a collection of data assets that are available for sharing, as long as the requester satisfies the requirements laid down by the data owner.
     */
    DATA_SHARING_HUB("563b3b2c-74f8-428e-8f0c-d0ea1d229294",
                     "DataSharingHub",
                     OpenMetadataWikiPages.MODEL_0705_DATA_SHARING,
                     "3f24933c-94b1-40de-b908-2328a0e28b2f",
                     "The DataSharingHub entity describes a collection of data assets that are available for sharing, as long as the requester satisfies the requirements laid down by the data owner.",
                     DataSharingHubProperties.class),

    /**
     * The DataSharingRequest entity describes a request for data sharing.  It is used to track the status of the request and gather the details of the request (such as the requested data specification) and the data sharing agreement and related resources.
     */
    DATA_SHARING_REQUEST("36c2fe16-9e55-44d2-9951-90f34571bd3a",
                         "DataSharingRequest",
                         OpenMetadataWikiPages.MODEL_0705_DATA_SHARING,
                         "e1134630-341a-4c82-9136-01fbe5d90b9c",
                         "The DataSharingRequest entity describes a request for data sharing.  It is used to track the status of the request and gather the details of the request (such as the requested data specification) and the data sharing agreement and related resources.",
                         DataSharingRequestProperties.class),

    /* Model 0710 Digital Products */

    /**
     * Relationship identifying dependencies between digital products.
     */
    DIGITAL_PRODUCT_DEPENDENCY_RELATIONSHIP("e8303911-ba1c-4640-974e-c4d57ee1b310",
                                            "DigitalProductDependency",
                                            OpenMetadataWikiPages.MODEL_0710_DIGITAL_PRODUCT,
                                            "db671b3f-3468-4b6c-bdde-23244f5f001a",
                                            "Relationship identifying dependencies between digital products.",
                                            DigitalProductDependencyProperties.class,
                                            OpenMetadataRelationshipPurpose.DESIGN_LINEAGE),

    /**
     * A digital product is a collection of digital resources that have been designed to meet a specific consumer need.
     */
    DIGITAL_PRODUCT("4aaaa7ca-6b4b-4c4b-997f-d5dfd42917b0",
                    "DigitalProduct",
                    OpenMetadataWikiPages.MODEL_0710_DIGITAL_PRODUCT,
                    "6751673f-a4e7-4b64-84e4-4c59163d0102",
                    "A digital product is a collection of digital resources that have been designed to meet a specific consumer need.",
                    DigitalProductProperties.class),

    /**
     * A collection of digital products designed to be used together.
     */
    DIGITAL_PRODUCT_FAMILY("e6a382aa-c89e-41ac-89a9-fe86db03143a",
                           "DigitalProductFamily",
                           OpenMetadataWikiPages.MODEL_0710_DIGITAL_PRODUCT,
                           "e4f983fe-800d-4d4c-bcd4-0ed5b467d36d",
                           "A collection of digital products designed to be used together.",
                           DigitalProductFamilyProperties.class),

    /**
     * Role responsible for managing a digital product.
     */
    DIGITAL_PRODUCT_MANAGER("6dfba6ce-e925-4281-880d-d04100c5b991",
                            "DigitalProductManager",
                            OpenMetadataWikiPages.MODEL_0710_DIGITAL_PRODUCT,
                            "6057d7a8-4b7f-4d37-95dd-513c131c7381",
                            "Role responsible for managing a digital product."),

    /**
     * A collection of digital products.
     */
    DIGITAL_PRODUCT_CATALOG("e2c351b9-0f52-4200-bbc5-19d1fe1e3781",
                            "DigitalProductCatalog",
                            OpenMetadataWikiPages.MODEL_0710_DIGITAL_PRODUCT,
                            "f2ee3ae0-773d-4a9e-ba0a-248950aa1d74",
                            "A collection of digital products.",
                            DigitalProductCatalogProperties.class),

    /* Model 0711 Agreements */

    /**
     * An agreement between parties.
     */
    AGREEMENT("88886b53-c839-48fa-bcfa-83ebcf8abbb5",
              "Agreement",
              OpenMetadataWikiPages.MODEL_0711_AGREEMENTS,
              "58fe2ef2-bbab-4bb1-8327-8325fb4f213c",
              "An agreement between parties.",
              AgreementProperties.class),

    /**
     * Defines an agreement concerned with the sharing of data between parties.
     */
    DATA_SHARING_AGREEMENT_CLASSIFICATION("bcaca488-9f71-42e8-b79c-11f321bb780a",
                                          "DataSharingAgreement",
                                          OpenMetadataWikiPages.MODEL_0711_AGREEMENTS,
                                          "a2b65ea2-6dde-4271-84b9-e1094d2c5adc",
                                          "Defines an agreement concerned with the sharing of data between parties.",
                                          DataSharingAgreementProperties.class,
                                          OpenMetadataClassificationPurpose.CATEGORY),

    /**
     * An actor identified in an agreement.
     */
    AGREEMENT_ACTOR_RELATIONSHIP("1c811d0b-e9ce-44af-b6ed-133e73322e32",
                                 "AgreementActor",
                                 OpenMetadataWikiPages.MODEL_0711_AGREEMENTS,
                                 "0a124f2b-ce46-4138-bccd-e298fda475e4",
                                 "An actor identified in an agreement.",
                                 AgreementActorProperties.class,
                                 OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * An identified item in an agreement.
     */
    AGREEMENT_ITEM_RELATIONSHIP("a540c361-0ed1-45d6-b525-007592ae806d",
                                "AgreementItem",
                                OpenMetadataWikiPages.MODEL_0711_AGREEMENTS,
                                "b467985d-4e68-4c9c-9f81-cfe62fc70ddc",
                                "An identified item in an agreement.",
                                AgreementItemProperties.class,
                                OpenMetadataRelationshipPurpose.MEMBERSHIP),

    /**
     * Link to the contract document.
     */
    CONTRACT_LINK_RELATIONSHIP("33937ece-5ab6-4cd3-a348-b8196ffc3b4e",
                               "ContractLink",
                               OpenMetadataWikiPages.MODEL_0711_AGREEMENTS,
                               "cea41a7f-8fac-41f4-8426-d715e79d4b16",
                               "Link to the contract document.",
                               ContractLinkProperties.class,
                               OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0712 Digital Subscription */

    /**
     * A specialized agreement that represents a subscription to a digital service such as a digital product.
     */
    DIGITAL_SUBSCRIPTION("ad6ed361-af14-458f-8fb7-d4c11baa45d2",
                         "DigitalSubscription",
                         OpenMetadataWikiPages.MODEL_0712_DIGITAL_SUBSCRIPTION,
                         "71fe7c8b-d1de-4090-8b18-1855cb8f89b3",
                         "A specialized agreement that represents a subscription to a digital service such as a digital product.",
                         DigitalSubscriptionProperties.class),

    /**
     * The link between a digital subscriber and the subscription details.
     */
    DIGITAL_SUBSCRIBER_RELATIONSHIP("567cc4e7-ef89-4d36-af0d-3cb4fe9b8cf4",
                                    "DigitalSubscriber",
                                    OpenMetadataWikiPages.MODEL_0712_DIGITAL_SUBSCRIPTION,
                                    "60dac0a2-8326-4321-ad88-92b343ef89d2",
                                    "The link between a digital subscriber and the subscription details.",
                                    DigitalSubscriberProperties.class,
                                    OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0715 Digital Business */

    /**
     * Relationship identifying the digital services supporting each business capability.
     */
    DIGITAL_SUPPORT_RELATIONSHIP("9e187e1e-2547-46bd-b0ee-c33ac6df4a1f",
                                 "DigitalSupport",
                                 OpenMetadataWikiPages.MODEL_0715_DIGITAL_BUSINESS,
                                 "79f27291-ed2f-4012-a603-3e3aca5bcbe7",
                                 "Relationship identifying the digital services supporting each business capability.",
                                 DigitalSupportProperties.class,
                                 OpenMetadataRelationshipPurpose.DEFINITION),

    /**
     * Describes a function, capability, or skill set.
     */
    BUSINESS_CAPABILITY("7cc6bcb2-b573-4719-9412-cf6c3f4bbb15",
                        "BusinessCapability",
                        OpenMetadataWikiPages.MODEL_0715_DIGITAL_BUSINESS,
                        "102f73be-7baf-4a10-997e-41e6eb42d66b",
                        "Describes a function, capability, or skill set.",
                        BusinessCapabilityProperties.class),

    /**
     * Describes the accounting codes associated with an element.  These codes are used to track the financial aspects of the element. Some organization have complex accounting structures and so the *AccountingCodes* classification has multiple options for expressing one or more codes.
     */
    ACCOUNTING_CODES_CLASSIFICATION("c01da3a5-0c1c-4667-8237-9e3b3daa7b19",
                                    "AccountingCodes",
                                    OpenMetadataWikiPages.MODEL_0715_DIGITAL_BUSINESS,
                                    "44927598-835b-4eb0-a578-8bd049465344",
                                    "Describes the accounting codes associated with an element.  These codes are used to track the financial aspects of the element. Some organization have complex accounting structures and so the *AccountingCodes* classification has multiple options for expressing one or more codes.",
                                    AccountingCodesProperties.class,
                                    OpenMetadataClassificationPurpose.GOVERNANCE),

    /**
     * Describes the dependency relationship between business capabilities.
     */
    BUSINESS_CAPABILITY_DEPENDENCY_RELATIONSHIP("d3959ca9-24ef-4d3f-b524-0cc5956370c4",
                                                "BusinessCapabilityDependency",
                                                OpenMetadataWikiPages.MODEL_0715_DIGITAL_BUSINESS,
                                                "2673f14b-30bb-4a53-8ca8-30806bf7a6e9",
                                                "Describes the dependency relationship between business capabilities.",
                                                BusinessCapabilityDependencyProperties.class,
                                                OpenMetadataRelationshipPurpose.ASSOCIATION),

    /* Model 0720 Information Supply Chains */

    /**
     * A description of a managed flow of information between multiple systems.
     */
    INFORMATION_SUPPLY_CHAIN("fa6de61d-98cb-48c4-b21f-ab7186235fd4",
                             "InformationSupplyChain",
                             OpenMetadataWikiPages.MODEL_0720_INFORMATION_SUPPLY_CHAINS,
                             "aebbe57c-ebe6-48ff-bfd1-ce76f16f86b2",
                             "A description of a managed flow of information between multiple systems.",
                             InformationSupplyChainProperties.class),

    /**
     * Relationship identifying the flow between segments in an information supply chain.
     */
    INFORMATION_SUPPLY_CHAIN_LINK_RELATIONSHIP("207e5130-ab7c-4048-9249-a63a43c13d60",
                                               "InformationSupplyChainLink",
                                               OpenMetadataWikiPages.MODEL_0720_INFORMATION_SUPPLY_CHAINS,
                                               "cbac3fcc-b685-4e99-abb3-d1a14061ffee",
                                               "Relationship identifying the flow between segments in an information supply chain.",
                                               InformationSupplyChainLinkProperties.class,
                                               OpenMetadataRelationshipPurpose.DESIGN_LINEAGE),

    /* Model 0725 Smart Collections */

    /**
     * Defines that a collection is a set of results from an activity, query, ...
     */
    RESULTS_SET("3947f08d-7412-4022-81fc-344a20dfbb26",
                "ResultsSet",
                OpenMetadataWikiPages.MODEL_0725_SMART_COLLECTIONS,
                "883529d0-f230-4fd1-93d3-13820090f320",
                "Defines that a collection is a set of results from an activity, query, ...",
                ResultsSetProperties.class),

    /**
     * A DataSet that provides the definition of a RESTful query to Egeria that returns Open Metadata Elements.
     */
    SAVED_QUERY("7888e2b6-602d-4fea-9642-e97e001fd647",
                "SavedQuery",
                OpenMetadataWikiPages.MODEL_0725_SMART_COLLECTIONS,
                "4fb8468e-f871-4bc4-99b6-e2c845ac5604",
                "A DataSet that provides the definition of a RESTful query to Egeria that returns Open Metadata Elements.",
                SavedQueryProperties.class),

    /**
     * Connects a SavedQuery entity to a ResultSet entity. This indicates that the result set is populated by the saved query.
     */
    SMART_QUERY_RELATIONSHIP("36616b8f-d561-4c43-9ef4-6b1412a356a5",
                "SmartQuery",
                OpenMetadataWikiPages.MODEL_0725_SMART_COLLECTIONS,
                "35198506-606c-44b3-91cc-4b30027327d7",
                "Connects a SavedQuery entity to a ResultSet entity. This indicates that the result set is populated by the saved query.",
                SmartQueryProperties.class,
                             OpenMetadataRelationshipPurpose.DEFINITION),

    /**
     * Links a results set to a report that was generated from it.
     */
    REPORT_RUN_OF_RELATIONSHIP("5476bed9-c39c-4979-bdfe-62346790273a",
                               "ReportRunOf",
                               OpenMetadataWikiPages.MODEL_0725_SMART_COLLECTIONS,
                               "993a426a-04d3-484e-8bec-72d059c3fef9",
                               "Links a results set to a report that was generated from it.",
                               ReportRunOfProperties.class,
                               OpenMetadataRelationshipPurpose.ACTIVITY),

    /* Model 0730 Solution Components */

    /**
     * Description of a well-defined capability within a solution.
     */
    SOLUTION_COMPONENT("b83f3d42-f3f7-4155-ae65-58fb44ea7644",
                       "SolutionComponent",
                       OpenMetadataWikiPages.MODEL_0730_SOLUTION_COMPONENTS,
                       "ff30e402-2f52-4dbf-85af-9d7ba0267fa8",
                       "Description of a well-defined capability within a solution.",
                       SolutionComponentProperties.class),

    /**
     * Relationship showing the nesting structure of solution components.
     */
    SOLUTION_COMPOSITION_RELATIONSHIP("2a9e56c3-bcf6-41de-bbe9-1e63b81d3114",
                                      "SolutionComposition",
                                      OpenMetadataWikiPages.MODEL_0730_SOLUTION_COMPONENTS,
                                      "13594adb-47c6-49f2-80ac-565641588772",
                                      "Relationship showing the nesting structure of solution components.",
                                      SolutionCompositionProperties.class,
                                      OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * An actor role that is designed for interacting with a solution.
     */
    SOLUTION_ACTOR_ROLE("cb3e6866-9ab5-4d95-9921-ff1b9fbe4d29",
                        "SolutionActorRole",
                        OpenMetadataWikiPages.MODEL_0730_SOLUTION_COMPONENTS,
                        "44582ded-a6a2-4750-b428-c0a3bd021c7a",
                        "An actor role that is designed for interacting with a solution.",
                        SolutionActorRoleProperties.class),

    /**
     * An actor that is interacting with the solution component.
     */
    SOLUTION_COMPONENT_ACTOR_RELATIONSHIP("b6722d63-9924-4877-82b0-f9207cd78174",
                                          "SolutionComponentActor",
                                          OpenMetadataWikiPages.MODEL_0730_SOLUTION_COMPONENTS,
                                          "a148f1d4-adcf-4a6b-934f-d5c74b91c8f0",
                                          "An actor that is interacting with the solution component.",
                                          SolutionComponentActorProperties.class,
                                          OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /* Model 0735 Solution Ports and Wires */

    /**
     * Connection between two solution components/ports that shows how data flows.
     */
    SOLUTION_LINKING_WIRE_RELATIONSHIP("892a3d1c-cfb8-431d-bd59-c4d38833bfb0",
                                       "SolutionLinkingWire",
                                       OpenMetadataWikiPages.MODEL_0735_SOLUTION_PORTS_AND_WIRES,
                                       "9a207086-ce67-4419-a6c0-bcdd478648c3",
                                       "Connection between two solution components/ports that shows how data flows.",
                                       SolutionLinkingWireProperties.class,
                                       OpenMetadataRelationshipPurpose.DESIGN_LINEAGE),

    /**
     * An external endpoint for a solution component.
     */
    SOLUTION_PORT("62ef448c-d4c1-4c94-a565-5e5625f6a57b",
                  "SolutionPort",
                  OpenMetadataWikiPages.MODEL_0735_SOLUTION_PORTS_AND_WIRES,
                  "7cef363f-9ea0-4f0b-9a86-145eb280be09",
                  "An external endpoint for a solution component.",
                  SolutionPortProperties.class),

    /**
     * Link between a solution component and its ports.
     */
    SOLUTION_COMPONENT_PORT_RELATIONSHIP("5652d03a-f6c9-411a-a3e4-f490d3856b64",
                                         "SolutionComponentPort",
                                         OpenMetadataWikiPages.MODEL_0735_SOLUTION_PORTS_AND_WIRES,
                                         "f92d07cf-5c73-455d-890e-d2e856ea8467",
                                         "Link between a solution component and its ports.",
                                         SolutionComponentPortProperties.class,
                                         OpenMetadataRelationshipPurpose.STRUCTURAL),

    /**
     * Aligns ports from nested components with the parent's.
     */
    SOLUTION_PORT_DELEGATION_RELATIONSHIP("8335e6ed-fd86-4000-9bc5-5203062f28ba",
                                          "SolutionPortDelegation",
                                          OpenMetadataWikiPages.MODEL_0735_SOLUTION_PORTS_AND_WIRES,
                                          "eb2de5b6-bf82-43cc-a50c-fc6588cd2a46",
                                          "Aligns ports from nested components with the parent's.",
                                          SolutionPortDelegationProperties.class,
                                          OpenMetadataRelationshipPurpose.STRUCTURAL),

    /* Model 0737 Solution Implementation */

    /**
     * Identifies a useful component for creating an implementation of the parent.
     */
    IMPLEMENTATION_RESOURCE_RELATIONSHIP("c254256e-ca56-4155-96d1-93cf52e68d41",
                                         "ImplementationResource",
                                         OpenMetadataWikiPages.MODEL_0737_SOLUTION_IMPLEMENTATION,
                                         "0802f7f8-ad1a-449b-9a57-611a668f5bde",
                                         "Identifies a useful component for creating an implementation of the parent.",
                                         ImplementationResourceProperties.class,
                                         OpenMetadataRelationshipPurpose.ASSIGNMENT),

    /**
     * Identifies a step in the refinement of digital components and artifacts from design to concrete implementation.
     */
    IMPLEMENTED_BY_RELATIONSHIP("28f63c94-aaef-4c84-98f7-d77aa605272e",
                                "ImplementedBy",
                                OpenMetadataWikiPages.MODEL_0737_SOLUTION_IMPLEMENTATION,
                                "0aaa89b5-e05a-4b63-ba13-e05e91bd339b",
                                "Identifies a step in the refinement of digital components and artifacts from design to concrete implementation.",
                                ImplementedByProperties.class,
                                OpenMetadataRelationshipPurpose.DEFINITION),

    /* Model 0740 Solution Blueprints */

    /**
     * Collection of solution components that make up a solution for digital services such as digital products.
     */
    SOLUTION_BLUEPRINT("4aa47799-5128-4eeb-bd72-e357b49f8bfe",
                       "SolutionBlueprint",
                       OpenMetadataWikiPages.MODEL_0740_SOLUTION_BLUEPRINTS,
                       "92042d1e-3717-4343-b111-72a0aaa7f63e",
                       "Collection of solution components that make up a solution for digital services such as digital products.",
                       SolutionBlueprintProperties.class),

    /**
     * Collection of solution components and roles that are grouped together within a solution blueprint to help understanding.
     */
    SOLUTION_BOUNDARY("54ede817-8583-4e17-9df1-1956a381a378",
                      "SolutionBoundary",
                      OpenMetadataWikiPages.MODEL_0740_SOLUTION_BLUEPRINTS,
                      "841c3c77-78b6-4df7-b384-01624e267bb9",
                      "Collection of solution components and roles that are grouped together within a solution blueprint to help understanding.",
                      SolutionBoundaryProperties.class),

    /**
     * Relationship identifying the solution blueprint for a digital service such as a digital product.
     */
    SOLUTION_DESIGN_RELATIONSHIP("a43b4c9c-52c2-4819-b3cc-9d07d49a11f2",
                                 "SolutionDesign",
                                 OpenMetadataWikiPages.MODEL_0740_SOLUTION_BLUEPRINTS,
                                 "490e2745-247c-4053-b50c-fff1548908e1",
                                 "Relationship identifying the solution blueprint for a digital service such as a digital product.",
                                 SolutionDesignProperties.class,
                                 OpenMetadataRelationshipPurpose.DEFINITION),

    /* Model 0750 Data Passing */

    /**
     * Shows that data flows in one direction from one element to another.
     */
    DATA_FLOW_RELATIONSHIP("d2490c0c-06cc-458a-add2-33cf2f5dd724",
                           "DataFlow",
                           OpenMetadataWikiPages.MODEL_0750_DATA_PASSING,
                           "e965ab1e-5c04-44a9-b301-3b359e6f169f",
                           "Shows that data flows in one direction from one element to another.",
                           DataFlowProperties.class,
                           OpenMetadataRelationshipPurpose.DESIGN_LINEAGE),

    /**
     * Shows that when one element completes processing, control passes to the next element.
     */
    CONTROL_FLOW_RELATIONSHIP("35450726-1c32-4d41-b928-22db6d1ae2f4",
                              "ControlFlow",
                              OpenMetadataWikiPages.MODEL_0750_DATA_PASSING,
                              "ce664de9-b65e-443e-bf58-15e8e44503d3",
                              "Shows that when one element completes processing, control passes to the next element.",
                              ControlFlowProperties.class,
                              OpenMetadataRelationshipPurpose.DESIGN_LINEAGE),

    /**
     * Shows a request-response call between two elements.
     */
    PROCESS_CALL_RELATIONSHIP("af904501-6347-4f52-8378-da50e8d74828",
                              "ProcessCall",
                              OpenMetadataWikiPages.MODEL_0750_DATA_PASSING,
                              "e5892596-1be2-4a22-9fb0-2aae6627f127",
                              "Shows a request-response call between two elements.",
                              ProcessCallProperties.class,
                              OpenMetadataRelationshipPurpose.DESIGN_LINEAGE),

    /* Model 0755 Ultimate Source Destination */

    /**
     * Links a node in the lineage graph to its ultimate source - ie the node at the start of the lineage data flow.
     */
    ULTIMATE_SOURCE_RELATIONSHIP("e5649e7a-4d97-4a41-a91d-20f521f961aa",
                                 "UltimateSource",
                                 OpenMetadataWikiPages.MODEL_0755_ULTIMATE_SOURCE_DESTINATION,
                                 "f85c52e9-cbfa-4e8c-9a54-17c0e0576cef",
                                 "Links a node in the lineage graph to its ultimate source - ie the node at the start of the lineage data flow.",
                                 UltimateSourceProperties.class,
                                 OpenMetadataRelationshipPurpose.DESIGN_LINEAGE),

    /**
     * Links a node in the lineage graph to its ultimate destination - ie the node at the end of the lineage data flow.
     */
    ULTIMATE_DESTINATION_RELATIONSHIP("27d48f4a-a5bd-4320-a4ba-55f03adbb27b",
                                      "UltimateDestination",
                                      OpenMetadataWikiPages.MODEL_0755_ULTIMATE_SOURCE_DESTINATION,
                                      "f8e24bca-3fe7-48f6-af28-48a1cc9f18e7",
                                      "Links a node in the lineage graph to its ultimate destination - ie the node at the end of the lineage data flow.",
                                      UltimateDestinationProperties.class,
                                      OpenMetadataRelationshipPurpose.DESIGN_LINEAGE),

    /**
     * Describes the origin of a digital resource, or a collection of digital resources.
     */
    DIGITAL_RESOURCE_ORIGIN_CLASSIFICATION("5842941d-91a3-40e0-8ca8-f29c300f1af1",
                                           "DigitalResourceOrigin",
                                           OpenMetadataWikiPages.MODEL_0755_ULTIMATE_SOURCE_DESTINATION,
                                           "55349176-4812-475b-abd4-34cd92e4a9d0",
                                           "Describes the origin of a digital resource, or a collection of digital resources.",
                                           DigitalResourceOriginProperties.class,
                                           OpenMetadataClassificationPurpose.GOVERNANCE),

    /* Model 0760 Business Lineage */

    /**
     * A referenceable item that is meaningful to business users.
     */
    BUSINESS_SIGNIFICANT_CLASSIFICATION("085febdd-f129-4f4b-99aa-01f3e6294e9f",
                                        "BusinessSignificant",
                                        OpenMetadataWikiPages.MODEL_0760_BUSINESS_LINEAGE,
                                        "a2699e90-eaa2-42aa-84a9-081b33e0ea70",
                                        "A referenceable item that is meaningful to business users.",
                                        BusinessSignificantProperties.class,
                                        OpenMetadataClassificationPurpose.GOVERNANCE),

    /* Model 0770 Lineage Mapping */

    /**
     * A lineage stitching link between two equivalent elements.
     */
    LINEAGE_MAPPING_RELATIONSHIP("a5991bB2-660D-A3a1-2955-fAcDA2d5F4Ff",
                                 "LineageMapping",
                                 OpenMetadataWikiPages.MODEL_0770_LINEAGE_MAPPING,
                                 "a1c53199-2c7c-4709-8e64-6ba1b303d5e3",
                                 "A lineage stitching link between two equivalent elements.",
                                 LineageMappingProperties.class,
                                 OpenMetadataRelationshipPurpose.DESIGN_LINEAGE),

    /**
     * A mapping relationship between schema attributes from different assets showing that data is copied from one to the other.
     */
    DATA_MAPPING_RELATIONSHIP("3264af28-d81b-42f3-b1c7-fdc774a4d179",
                              "DataMapping",
                              OpenMetadataWikiPages.MODEL_0770_LINEAGE_MAPPING,
                              "9021c6bc-7214-4580-849a-8583b11a3f2b",
                              "A mapping relationship between data values from different assets showing how data is copied/transformed from one to the other.",
                              DataMappingProperties.class,
                              OpenMetadataRelationshipPurpose.DESIGN_LINEAGE),

    /* Model 0790 Incomplete */

    /**
     * Accompanies a partial, incomplete Referenceable.
     */
    INCOMPLETE_CLASSIFICATION("078432fb-a889-4a51-8ebe-9797becea9f1",
                              "Incomplete",
                              OpenMetadataWikiPages.MODEL_0790_INCOMPLETE,
                              "2c65c624-0e27-4e9d-a27d-3c342e44928a",
                              "Accompanies a partial, incomplete Referenceable.",
                              IncompleteProperties.class,
                              OpenMetadataClassificationPurpose.MANAGEMENT),

    /* Model 0795 Usage Activity */

    /**
     * Describes the usage activity around an anchor element and its anchored elements.
     */
    USAGE_ACTIVITY_CLASSIFICATION("cfae23a1-8020-431f-a603-1f1bb0e01cb3",
                                  "UsageActivity",
                                  OpenMetadataWikiPages.MODEL_0795_USAGE_ACTIVITY,
                                  "8762e743-d139-4f05-bd8f-2bfadb59f919",
                                  "Describes the usage activity around an anchor element and its anchored elements: how often it is explicitly retrieved, found through searches, has its properties updated, and has its attachments and feedback updated or deleted.",
                                  UsageActivityProperties.class,
                                  OpenMetadataClassificationPurpose.ANALYTICAL),

    /**
     * Summarizes the usage activity around the members of an element.
     */
    MEMBER_POPULARITY_PROFILE_CLASSIFICATION("e1abafb4-5b4b-4038-8c36-a3a62cd22750",
                                             "MemberPopularityProfile",
                                             OpenMetadataWikiPages.MODEL_0795_USAGE_ACTIVITY,
                                             "50e18edf-4c9a-4c9d-9046-ecd14024269e",
                                             "Summarizes the usage activity around the members of an element, both in total and member by member, for each kind of activity.",
                                             MemberPopularityProfileProperties.class,
                                             OpenMetadataClassificationPurpose.ANALYTICAL),

    ;


    public final String   typeGUID;
    public final String   typeName;
    public final String   wikiURL;
    public final String   descriptionGUID;
    public final String   description;
    public final Class<?> beanClass;
    public final OpenMetadataRelationshipPurpose   relationshipPurpose;
    public final OpenMetadataClassificationPurpose classificationPurpose;


    /**
     * Create an enum for a type without a declared bean class.
     *
     * @param typeGUID        unique identifier of the type
     * @param typeName        unique name of the type
     * @param wikiURL         link to the documentation
     * @param descriptionGUID unique identifier of the valid value for this type
     * @param description     description of this type
     */
    OpenMetadataType(String typeGUID,
                     String typeName,
                     String wikiURL,
                     String descriptionGUID,
                     String description)
    {
        this.typeGUID        = typeGUID;
        this.typeName        = typeName;
        this.wikiURL         = wikiURL;
        this.descriptionGUID = descriptionGUID;
        this.description     = description;
        this.beanClass       = null;
        this.relationshipPurpose = null;
        this.classificationPurpose = null;
    }


    /**
     * Create an enum for a type without a declared bean class.
     *
     * @param typeGUID        unique identifier of the type
     * @param typeName        unique name of the type
     * @param wikiURL         link to the documentation
     * @param descriptionGUID unique identifier of the valid value for this type
     * @param description     description of this type
     * @param beanClass       class of the bean that maps the attributes of the type
     */
    OpenMetadataType(String typeGUID,
                     String typeName,
                     String wikiURL,
                     String descriptionGUID,
                     String description,
                     Class<?> beanClass)
    {
        this.typeGUID        = typeGUID;
        this.typeName        = typeName;
        this.wikiURL         = wikiURL;
        this.descriptionGUID = descriptionGUID;
        this.description     = description;
        this.beanClass       = beanClass;
        this.relationshipPurpose = null;
        this.classificationPurpose = null;
    }


    /**
     * Create an enum for a relationship type without a declared bean class.
     *
     * @param typeGUID            unique identifier of the type
     * @param typeName            unique name of the type
     * @param wikiURL             link to the documentation
     * @param descriptionGUID     unique identifier of the valid value for this type
     * @param description         description of this type
     * @param relationshipPurpose why the relationship type exists
     */
    OpenMetadataType(String                          typeGUID,
                     String                          typeName,
                     String                          wikiURL,
                     String                          descriptionGUID,
                     String                          description,
                     OpenMetadataRelationshipPurpose relationshipPurpose)
    {
        this.typeGUID            = typeGUID;
        this.typeName            = typeName;
        this.wikiURL             = wikiURL;
        this.descriptionGUID     = descriptionGUID;
        this.description         = description;
        this.beanClass           = null;
        this.relationshipPurpose = relationshipPurpose;
        this.classificationPurpose = null;
    }


    /**
     * Create an enum for a relationship type with a declared bean class.
     *
     * @param typeGUID            unique identifier of the type
     * @param typeName            unique name of the type
     * @param wikiURL             link to the documentation
     * @param descriptionGUID     unique identifier of the valid value for this type
     * @param description         description of this type
     * @param beanClass           class of the bean that maps the attributes of the type
     * @param relationshipPurpose why the relationship type exists
     */
    OpenMetadataType(String                          typeGUID,
                     String                          typeName,
                     String                          wikiURL,
                     String                          descriptionGUID,
                     String                          description,
                     Class<?>                        beanClass,
                     OpenMetadataRelationshipPurpose relationshipPurpose)
    {
        this.typeGUID            = typeGUID;
        this.typeName            = typeName;
        this.wikiURL             = wikiURL;
        this.descriptionGUID     = descriptionGUID;
        this.description         = description;
        this.beanClass           = beanClass;
        this.relationshipPurpose = relationshipPurpose;
        this.classificationPurpose = null;
    }


    /**
     * Create an enum for a classification type with a declared bean class.
     *
     * @param typeGUID              unique identifier of the type
     * @param typeName              unique name of the type
     * @param wikiURL               link to the documentation
     * @param descriptionGUID       unique identifier of the valid value for this type
     * @param description           description of this type
     * @param beanClass             class of the bean that maps the attributes of the type
     * @param classificationPurpose why the classification type exists
     */
    OpenMetadataType(String                            typeGUID,
                     String                            typeName,
                     String                            wikiURL,
                     String                            descriptionGUID,
                     String                            description,
                     Class<?>                          beanClass,
                     OpenMetadataClassificationPurpose classificationPurpose)
    {
        this.typeGUID              = typeGUID;
        this.typeName              = typeName;
        this.wikiURL               = wikiURL;
        this.descriptionGUID       = descriptionGUID;
        this.description           = description;
        this.beanClass             = beanClass;
        this.relationshipPurpose   = null;
        this.classificationPurpose = classificationPurpose;
    }
}
